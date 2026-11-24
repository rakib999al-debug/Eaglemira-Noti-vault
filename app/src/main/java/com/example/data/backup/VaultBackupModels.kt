package com.example.data.backup

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class VaultSnapshotPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val sourceDevice: String,
    val notifications: List<NotificationBackupDto>,
    val excludedApps: List<ExcludedAppBackupDto>
)

@JsonClass(generateAdapter = true)
data class NotificationBackupDto(
    val notificationKey: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val body: String,
    val subText: String = "",
    val category: String = "",
    val channelId: String = "",
    val postedAt: Long,
    val isStarred: Boolean = false,
    val isRedacted: Boolean = false,
    val contentHash: String,
    val deviceLabel: String = ""
)

@JsonClass(generateAdapter = true)
data class ExcludedAppBackupDto(
    val packageName: String,
    val appName: String,
    val excludedAt: Long
)
