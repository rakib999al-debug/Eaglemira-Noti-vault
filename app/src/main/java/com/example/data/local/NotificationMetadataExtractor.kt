package com.example.data.local

import android.app.Notification
import android.app.Person
import android.os.Build
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

data class MessagingMessageSample(
    val senderName: String,
    val senderKey: String,
    val text: String,
    val timestamp: Long
)

data class ExtractedConversationRecord(
    val title: String,
    val body: String,
    val subText: String,
    val postedAt: Long,
    val senderName: String,
    val conversationId: String,
    val conversationTitle: String,
    val shortcutId: String,
    val isGroupConversation: Boolean,
    val groupKey: String
)

object NotificationMetadataExtractor {

    const val UNKNOWN_SENDER_LABEL = "Unknown Sender"
    private const val MAX_MESSAGING_BATCH = 12

    private val trailingMessageCountRegex = Regex(
        pattern = """\s*\(\d+(?:\s+(?:new|unread))?(?:\s+messages?)?\)\s*$""",
        option = RegexOption.IGNORE_CASE
    )
    private val genericCountTitleRegex = Regex(
        pattern = """^(?:\d+\s+(?:new\s+|unread\s+)?messages?|new\s+messages?|new\s+notifications?)$""",
        option = RegexOption.IGNORE_CASE
    )
    private val genericStatusPhrases = setOf(
        "checking for new messages",
        "checking for messages",
        "backup in progress",
        "restoring media",
        "finished backup",
        "tap for more info",
        "tap to view",
        "notification",
        "notifications",
        "syncing",
        "whatsapp web is currently active"
    )

    fun extractFromStatusBarNotification(
        sbn: StatusBarNotification,
        resolvedAppName: String
    ): List<ExtractedConversationRecord> {
        val notification = sbn.notification ?: return emptyList()
        val extras = notification.extras
        val packageName = sbn.packageName.orEmpty()
        val androidCategory = notification.category.orEmpty()
        val rawTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawBigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val rawText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val rawSubText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val combinedBody = when {
            rawBigText.isNotEmpty() -> rawBigText
            rawText.isNotEmpty() -> rawText
            else -> ""
        }

        val conversationTitleExtra = extras
            ?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString()
            ?.trim()
            .orEmpty()
        val isGroupExtra = extras?.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false) ?: false
        val shortcutId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notification.shortcutId?.trim().orEmpty()
        } else {
            ""
        }
        val groupKey = sbn.groupKey?.trim().orEmpty()

        val peopleNames = extractPeopleNames(notification)
        val messagingMessages = extractMessagingMessages(notification)
        val postTime = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        return extractFromMetadata(
            packageName = packageName,
            appName = resolvedAppName,
            androidCategory = androidCategory,
            rawTitle = rawTitle,
            rawBody = combinedBody,
            rawSubText = rawSubText,
            conversationTitleExtra = conversationTitleExtra,
            isGroupExtra = isGroupExtra,
            shortcutId = shortcutId,
            groupKey = groupKey,
            peopleNames = peopleNames,
            messagingMessages = messagingMessages,
            postTime = postTime
        )
    }

    private fun extractPeopleNames(notification: Notification): List<String> {
        val extras = notification.extras ?: return emptyList()
        val names = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            val people = extras.getParcelableArrayList<Person>(Notification.EXTRA_PEOPLE_LIST)
            people?.forEach { person ->
                val pName = person.name?.toString()?.trim()
                if (!pName.isNullOrBlank()) {
                    names.add(pName)
                }
            }
        }
        return names
    }

    private fun extractMessagingMessages(notification: Notification): List<MessagingMessageSample> {
        val style = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        }.getOrNull() ?: return emptyList()

        return style.messages
            .takeLast(MAX_MESSAGING_BATCH)
            .mapNotNull { msg ->
                val text = msg.text?.toString()?.trim().orEmpty()
                if (text.isBlank()) return@mapNotNull null
                val senderPerson = msg.person
                val senderName = senderPerson?.name?.toString()?.trim().orEmpty()
                val senderKey = senderPerson?.key?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: senderPerson?.uri?.trim()?.takeIf { it.isNotBlank() }
                    ?: ""
                val ts = msg.timestamp.takeIf { it > 0L } ?: notification.`when`.takeIf { it > 0L } ?: 0L
                MessagingMessageSample(
                    senderName = senderName,
                    senderKey = senderKey,
                    text = text,
                    timestamp = ts
                )
            }
    }

    fun extractFromMetadata(
        packageName: String,
        appName: String,
        androidCategory: String,
        rawTitle: String,
        rawBody: String,
        rawSubText: String,
        conversationTitleExtra: String,
        isGroupExtra: Boolean,
        shortcutId: String,
        groupKey: String,
        peopleNames: List<String>,
        messagingMessages: List<MessagingMessageSample>,
        postTime: Long
    ): List<ExtractedConversationRecord> {
        if (messagingMessages.isNotEmpty()) {
            val distinctSenders = messagingMessages
                .mapNotNull { it.senderName.trim().takeIf { s -> s.isNotBlank() && !isGenericText(s, appName) } }
                .distinctBy { it.lowercase() }
            val hasMixedSendersInBundle = distinctSenders.size > 1 && conversationTitleExtra.isBlank()
            val cleanGroupTitle = conversationTitleExtra.takeUnless { isGenericText(it, appName) }.orEmpty()
            val isGroup = isGroupExtra || cleanGroupTitle.isNotBlank()

            return messagingMessages.map { msg ->
                val cleanMsgSender = msg.senderName.trim()
                    .takeUnless { isGenericText(it, appName) }
                    ?: peopleNames.firstOrNull { !isGenericText(it, appName) }
                    ?: if (!hasMixedSendersInBundle && cleanGroupTitle.isBlank()) {
                        cleanTrailingCount(rawTitle).takeUnless { isGenericText(it, appName) }.orEmpty()
                    } else {
                        ""
                    }

                val convTitle = when {
                    cleanGroupTitle.isNotBlank() -> cleanGroupTitle
                    cleanMsgSender.isNotBlank() -> cleanMsgSender
                    else -> UNKNOWN_SENDER_LABEL
                }

                val convId = when {
                    cleanGroupTitle.isNotBlank() -> {
                        if (shortcutId.isNotBlank()) {
                            "sc:$packageName:$shortcutId"
                        } else {
                            "grp:$packageName:${cleanGroupTitle.lowercase()}"
                        }
                    }
                    cleanMsgSender.isNotBlank() -> {
                        when {
                            !hasMixedSendersInBundle && shortcutId.isNotBlank() -> "sc:$packageName:$shortcutId"
                            msg.senderKey.isNotBlank() -> "pk:$packageName:${msg.senderKey}"
                            else -> "snd:$packageName:${cleanMsgSender.lowercase()}"
                        }
                    }
                    else -> "unknown:$packageName"
                }

                val displayTitle = when {
                    cleanGroupTitle.isNotBlank() && cleanMsgSender.isNotBlank() &&
                        !cleanMsgSender.equals(cleanGroupTitle, ignoreCase = true) ->
                        "$cleanGroupTitle: $cleanMsgSender"
                    cleanGroupTitle.isNotBlank() -> cleanGroupTitle
                    cleanMsgSender.isNotBlank() -> cleanMsgSender
                    rawTitle.isNotBlank() -> rawTitle
                    else -> appName
                }

                ExtractedConversationRecord(
                    title = displayTitle,
                    body = msg.text,
                    subText = rawSubText,
                    postedAt = msg.timestamp.takeIf { it > 0L } ?: postTime,
                    senderName = cleanMsgSender,
                    conversationId = convId,
                    conversationTitle = convTitle,
                    shortcutId = if (hasMixedSendersInBundle) "" else shortcutId,
                    isGroupConversation = isGroup,
                    groupKey = groupKey
                )
            }.distinctBy { "${it.conversationId}|${it.body}|${it.postedAt}" }
        }

        if (rawTitle.isBlank() && rawBody.isBlank()) {
            return emptyList()
        }

        val cleanGroupTitle = conversationTitleExtra.takeUnless { isGenericText(it, appName) }.orEmpty()
        val personCandidate = peopleNames.firstOrNull { !isGenericText(it, appName) }.orEmpty()
        val isMessagingApp = AppCategoryClassifier.isMessagingOrSocialPackage(packageName, androidCategory) ||
            shortcutId.isNotBlank() ||
            cleanGroupTitle.isNotBlank() ||
            personCandidate.isNotBlank()

        val titleCandidate = cleanTrailingCount(rawTitle)
        val senderFromTitle = if (isMessagingApp && !isGenericText(titleCandidate, appName)) {
            titleCandidate
        } else {
            ""
        }

        val resolvedSender = personCandidate.ifBlank { senderFromTitle }
        val resolvedConversationTitle = when {
            cleanGroupTitle.isNotBlank() -> cleanGroupTitle
            resolvedSender.isNotBlank() -> resolvedSender
            !isMessagingApp && !isGenericText(titleCandidate, appName) -> titleCandidate
            else -> UNKNOWN_SENDER_LABEL
        }

        val resolvedConversationId = when {
            cleanGroupTitle.isNotBlank() -> {
                if (shortcutId.isNotBlank()) "sc:$packageName:$shortcutId"
                else "grp:$packageName:${cleanGroupTitle.lowercase()}"
            }
            resolvedSender.isNotBlank() -> {
                if (shortcutId.isNotBlank()) "sc:$packageName:$shortcutId"
                else "snd:$packageName:${resolvedSender.lowercase()}"
            }
            !isMessagingApp && !isGenericText(titleCandidate, appName) ->
                "topic:$packageName:${titleCandidate.lowercase()}"
            else -> "unknown:$packageName"
        }

        return listOf(
            ExtractedConversationRecord(
                title = rawTitle.ifBlank { appName },
                body = rawBody,
                subText = rawSubText,
                postedAt = postTime,
                senderName = resolvedSender,
                conversationId = resolvedConversationId,
                conversationTitle = resolvedConversationTitle,
                shortcutId = shortcutId,
                isGroupConversation = isGroupExtra || cleanGroupTitle.isNotBlank(),
                groupKey = groupKey
            )
        )
    }

    /**
     * Derives conversation metadata for legacy stored records or v1 backup imports
     * without fabricating sender identities.
     */
    fun deriveForLegacyEntity(entity: NotificationEntity): NotificationEntity {
        if (entity.conversationId.isNotBlank() && entity.conversationTitle.isNotBlank()) {
            return entity
        }
        val derived = extractFromMetadata(
            packageName = entity.packageName,
            appName = entity.appName,
            androidCategory = entity.category,
            rawTitle = entity.title,
            rawBody = entity.body,
            rawSubText = entity.subText,
            conversationTitleExtra = "",
            isGroupExtra = entity.isGroupConversation,
            shortcutId = entity.shortcutId,
            groupKey = entity.groupKey,
            peopleNames = emptyList(),
            messagingMessages = emptyList(),
            postTime = entity.postedAt
        ).firstOrNull()

        return if (derived != null) {
            entity.copy(
                senderName = derived.senderName,
                conversationId = derived.conversationId,
                conversationTitle = derived.conversationTitle
            )
        } else {
            entity.copy(
                senderName = "",
                conversationId = "unknown:${entity.packageName}",
                conversationTitle = UNKNOWN_SENDER_LABEL
            )
        }
    }

    internal fun cleanTrailingCount(raw: String): String {
        return trailingMessageCountRegex.replace(raw.trim(), "").trim()
    }

    internal fun isGenericText(text: String, appName: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return true
        if (appName.isNotBlank() && trimmed.equals(appName.trim(), ignoreCase = true)) return true
        if (genericCountTitleRegex.matches(trimmed)) return true
        if (trimmed.lowercase() in genericStatusPhrases) return true
        return false
    }
}
