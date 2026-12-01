package com.example.service

import android.app.Notification
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.VaultApplication
import com.example.data.local.NotificationEntity
import com.example.data.local.NotificationMetadataExtractor
import com.example.security.VaultCrypto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class VaultNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var isListenerConnected: Boolean = false

    override fun onListenerConnected() {
        super.onListenerConnected()
        isListenerConnected = true
    }

    override fun onListenerDisconnected() {
        isListenerConnected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val notification = statusBarNotification.notification ?: return

        // Avoid duplicating Android group summary container notifications
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val appContainer = (applicationContext as? VaultApplication)?.container ?: return
        val packageName = statusBarNotification.packageName ?: return
        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notification.channelId.orEmpty()
        } else {
            ""
        }

        // Prevent self-capture feedback loop from EagleMira's own Eagle Liquid Notification Card
        if (packageName == applicationContext.packageName &&
            channelId == EagleLiquidNotificationManager.CHANNEL_ID
        ) {
            return
        }

        serviceScope.launch {
            val settings = appContainer.privacyPreferences.getCurrentSettings()
            if (!settings.isCaptureEnabled) return@launch

            val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
                (notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
            if (settings.ignoreOngoing && isOngoing) return@launch

            val dao = appContainer.database.notificationDao()
            if (dao.isAppExcluded(packageName)) {
                return@launch
            }

            val resolvedAppName = appContainer.repository.resolveAppLabel(packageName)
            val extractedRecords = NotificationMetadataExtractor.extractFromStatusBarNotification(
                sbn = statusBarNotification,
                resolvedAppName = resolvedAppName
            )
            if (extractedRecords.isEmpty()) return@launch

            val androidCategory = notification.category.orEmpty()
            appContainer.repository.ensureAppAssignedToCategory(
                packageName = packageName,
                appName = resolvedAppName,
                androidCategory = androidCategory
            )

            val notificationKey = statusBarNotification.key.orEmpty()
            val subText = extractedRecords.first().subText
            val basePostedAt = statusBarNotification.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            val baseHash = VaultCrypto.computeContentHash(
                packageName = packageName,
                title = extractedRecords.last().title,
                body = extractedRecords.last().body,
                postedAt = basePostedAt
            )

            // Capture private notification image only when Android / source app exposes it
            val capturedImage = appContainer.privateMediaStorage.captureFromNotification(
                notification = notification,
                contentHash = baseHash
            )

            var anyInserted = false
            var attachedImageUsed = false
            var latestInsertedEntity: NotificationEntity? = null

            extractedRecords.forEachIndexed { idx, record ->
                var finalTitle = record.title.ifBlank { resolvedAppName }
                var finalBody = record.body
                var finalSender = record.senderName
                var finalConvTitle = record.conversationTitle
                var wasRedacted = false

                if (settings.redactOtpAndSecrets) {
                    val titleRes = VaultCrypto.redactSensitiveContent(finalTitle)
                    val bodyRes = VaultCrypto.redactSensitiveContent(finalBody)
                    finalTitle = titleRes.text
                    finalBody = bodyRes.text
                    if (finalSender.isNotBlank()) {
                        finalSender = VaultCrypto.redactSensitiveContent(finalSender).text
                    }
                    if (finalConvTitle.isNotBlank()) {
                        finalConvTitle = VaultCrypto.redactSensitiveContent(finalConvTitle).text
                    }
                    wasRedacted = titleRes.wasRedacted || bodyRes.wasRedacted
                }

                // Deduplicate identical notifications updated/reposted within 15s or sharing the same key+payload
                val isDuplicate = dao.existsRecentDuplicate(
                    notificationKey = notificationKey,
                    packageName = packageName,
                    title = finalTitle,
                    body = finalBody,
                    sinceMs = record.postedAt - 15_000L
                )
                if (isDuplicate) return@forEachIndexed

                val contentHash = VaultCrypto.computeContentHash(
                    packageName = packageName,
                    title = finalTitle,
                    body = finalBody,
                    postedAt = record.postedAt
                )

                val isLastRecord = idx == extractedRecords.lastIndex
                val usePrivateImage = isLastRecord && capturedImage.hasImageAttachment

                val entity = NotificationEntity(
                    notificationKey = notificationKey,
                    packageName = packageName,
                    appName = resolvedAppName,
                    title = finalTitle,
                    body = finalBody,
                    subText = subText,
                    category = androidCategory,
                    channelId = channelId,
                    postedAt = record.postedAt,
                    isStarred = false,
                    isRedacted = wasRedacted,
                    contentHash = contentHash,
                    deviceLabel = settings.deviceSyncName,
                    hasImageAttachment = usePrivateImage,
                    privateImagePath = if (usePrivateImage) capturedImage.privateImagePath else null,
                    senderName = finalSender,
                    conversationId = record.conversationId,
                    conversationTitle = finalConvTitle,
                    shortcutId = record.shortcutId,
                    isGroupConversation = record.isGroupConversation,
                    groupKey = record.groupKey,
                    isRemovedFromShade = false
                )

                val insertedId = dao.insertNotification(entity)
                if (insertedId != -1L) {
                    anyInserted = true
                    if (usePrivateImage && !capturedImage.privateImagePath.isNullOrBlank()) {
                        attachedImageUsed = true
                    }
                    latestInsertedEntity = entity.copy(id = insertedId)
                }
            }

            if (!attachedImageUsed && !capturedImage.privateImagePath.isNullOrBlank()) {
                // Prevent orphaned files if duplicate records were skipped
                appContainer.privateMediaStorage.deletePrivateFiles(listOf(capturedImage.privateImagePath))
            }

            latestInsertedEntity?.let { inserted ->
                appContainer.liveNotificationBus.dispatchNewNotification(
                    entity = inserted,
                    settings = settings
                )
            }

            if (anyInserted) {
                appContainer.eagleLiquidNotificationManager.refreshIfEnabled()
            }

            appContainer.repository.runRetentionCleanup(minIntervalMs = 30L * 60L * 1000L)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val key = statusBarNotification.key?.takeIf { it.isNotBlank() } ?: return
        val appContainer = (applicationContext as? VaultApplication)?.container ?: return
        serviceScope.launch {
            // Preserve archived history in Vault; only reflect shade removal state cleanly
            appContainer.database.notificationDao().markNotificationRemovedFromShade(key)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
