package com.example.service

import android.app.Notification
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.VaultApplication
import com.example.data.local.NotificationEntity
import com.example.security.VaultCrypto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class VaultNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val notification = statusBarNotification.notification ?: return

        // Avoid duplicating Android group summary container notifications
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val appContainer = (applicationContext as? VaultApplication)?.container ?: return
        val packageName = statusBarNotification.packageName ?: return

        serviceScope.launch {
            val settings = appContainer.privacyPreferences.getCurrentSettings()
            if (!settings.isCaptureEnabled) return@launch

            val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
                (notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
            if (settings.ignoreOngoing && isOngoing) return@launch

            if (appContainer.database.notificationDao().isAppExcluded(packageName)) {
                return@launch
            }

            val extras = notification.extras
            val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val rawBigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
            val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            val rawSubText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

            val combinedBody = when {
                rawBigText.isNotEmpty() -> rawBigText
                rawText.isNotEmpty() -> rawText
                else -> ""
            }

            if (rawTitle.isBlank() && combinedBody.isBlank()) return@launch

            var finalTitle = rawTitle.ifBlank { appContainer.repository.resolveAppLabel(packageName) }
            var finalBody = combinedBody
            var wasRedacted = false

            if (settings.redactOtpAndSecrets) {
                val titleRes = VaultCrypto.redactSensitiveContent(finalTitle)
                val bodyRes = VaultCrypto.redactSensitiveContent(finalBody)
                finalTitle = titleRes.text
                finalBody = bodyRes.text
                wasRedacted = titleRes.wasRedacted || bodyRes.wasRedacted
            }

            val postedAt = statusBarNotification.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            val contentHash = VaultCrypto.computeContentHash(
                packageName = packageName,
                title = finalTitle,
                body = finalBody,
                postedAt = postedAt
            )

            val entity = NotificationEntity(
                notificationKey = statusBarNotification.key.orEmpty(),
                packageName = packageName,
                appName = appContainer.repository.resolveAppLabel(packageName),
                title = finalTitle,
                body = finalBody,
                subText = rawSubText,
                category = notification.category.orEmpty(),
                channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    notification.channelId.orEmpty()
                } else {
                    ""
                },
                postedAt = postedAt,
                isStarred = false,
                isRedacted = wasRedacted,
                contentHash = contentHash,
                deviceLabel = settings.deviceSyncName
            )

            appContainer.database.notificationDao().insertNotification(entity)
            appContainer.repository.runRetentionCleanup()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
