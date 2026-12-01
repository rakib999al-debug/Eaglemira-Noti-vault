package com.example.service

import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.data.local.NotificationEntity
import com.example.data.preferences.PrivacySettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class LiveNotificationAlert(
    val entity: NotificationEntity,
    val safePreviewText: String,
    val simplifiedAnimation: Boolean
)

/**
 * Controlled live notification router with deduplication and sequential queuing.
 * - Deduplicates recent contentHash values so re-posted/updated alerts do not replay animations
 * - Routes foreground alerts to the sequential Water Drop Reveal queue (if animations enabled)
 * - Routes background alerts to the Floating Liquid Glass Banner (when permitted & enabled)
 * - Never leaks private photo thumbnails outside EagleMira ("Photo received" only)
 */
class LiveNotificationBus(
    private val context: Context,
    private val onShowOutsideBanner: (LiveNotificationAlert) -> Unit
) {
    private val queueLock = Any()
    private val inAppQueue = ArrayDeque<LiveNotificationAlert>(MAX_QUEUE_SIZE)
    private val recentHashes = ArrayDeque<String>(MAX_RECENT_HASHES)

    private val _currentInAppAlert = MutableStateFlow<LiveNotificationAlert?>(null)
    val currentInAppAlert: StateFlow<LiveNotificationAlert?> = _currentInAppAlert.asStateFlow()

    fun dispatchNewNotification(
        entity: NotificationEntity,
        settings: PrivacySettings
    ) {
        synchronized(queueLock) {
            if (recentHashes.contains(entity.contentHash)) return
            if (recentHashes.size >= MAX_RECENT_HASHES) {
                recentHashes.removeFirst()
            }
            recentHashes.addLast(entity.contentHash)
        }

        val neutralPhotoLabel = context.getString(R.string.photo_received_neutral)
        val previewText = when {
            entity.hasImageAttachment -> neutralPhotoLabel
            settings.maskPreviewsInList -> context.getString(R.string.incognito_masked_body)
            entity.body.isNotBlank() -> entity.body
            else -> entity.subText
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isBatterySaver = powerManager?.isPowerSaveMode == true

        val alert = LiveNotificationAlert(
            entity = entity,
            safePreviewText = previewText,
            simplifiedAnimation = isBatterySaver
        )

        if (AppForegroundTracker.isInForeground) {
            if (!settings.inAppAnimationsEnabled) return
            enqueueInAppAlert(alert)
        } else {
            if (settings.outsideGlassBannerEnabled) {
                onShowOutsideBanner(alert)
            }
        }
    }

    private fun enqueueInAppAlert(alert: LiveNotificationAlert) {
        synchronized(queueLock) {
            if (_currentInAppAlert.value == null) {
                _currentInAppAlert.value = alert
            } else {
                if (inAppQueue.size >= MAX_QUEUE_SIZE) {
                    inAppQueue.removeFirst()
                }
                inAppQueue.addLast(alert)
            }
        }
    }

    fun dismissCurrentInAppAlert(alertId: Long? = null) {
        synchronized(queueLock) {
            val active = _currentInAppAlert.value
            if (alertId != null && active != null && active.entity.id != alertId) {
                return
            }
            val next = if (inAppQueue.isNotEmpty()) inAppQueue.removeFirst() else null
            _currentInAppAlert.value = next
        }
    }

    fun clearInAppQueue() {
        synchronized(queueLock) {
            inAppQueue.clear()
            _currentInAppAlert.value = null
        }
    }

    companion object {
        private const val MAX_QUEUE_SIZE = 8
        private const val MAX_RECENT_HASHES = 32
    }
}
