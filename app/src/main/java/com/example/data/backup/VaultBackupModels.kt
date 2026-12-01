package com.example.data.backup

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class VaultSnapshotPayload(
    val schemaVersion: Int = 2,
    val exportedAt: Long,
    val sourceDevice: String,
    val notifications: List<NotificationBackupDto>,
    val excludedApps: List<ExcludedAppBackupDto> = emptyList(),
    val categories: List<AppCategoryBackupDto> = emptyList(),
    val categoryAssignments: List<AppCategoryAssignmentBackupDto> = emptyList(),
    val themeCustomization: ThemeCustomizationBackupDto? = null,
    val eagleNotificationCard: EagleCardBackupDto? = null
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
    val deviceLabel: String = "",
    val senderName: String = "",
    val conversationId: String = "",
    val conversationTitle: String = "",
    val shortcutId: String = "",
    val isGroupConversation: Boolean = false,
    val groupKey: String = "",
    val isRemovedFromShade: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ExcludedAppBackupDto(
    val packageName: String,
    val appName: String,
    val excludedAt: Long
)

@JsonClass(generateAdapter = true)
data class AppCategoryBackupDto(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int,
    val isSystemDefault: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AppCategoryAssignmentBackupDto(
    val packageName: String,
    val categoryId: String,
    val isManualOverride: Boolean = false,
    val updatedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ThemeCustomizationBackupDto(
    val themeMode: String = "DARK",
    val primaryColorHex: Long = 0xFF38BDF8L,
    val secondaryColorHex: Long = 0xFFF5C451L,
    val accentColorHex: Long = 0xFF0284C7L,
    val gradientStartHex: Long = 0xFF0EA5E9L,
    val gradientEndHex: Long = 0xFF2563EBL,
    val fontChoice: String = "eagle_default",
    val fontScale: Float = 1.0f,
    val glassTransparency: Float = 0.14f,
    val blurIntensity: Float = 0.65f,
    val reflectionIntensity: Float = 0.75f,
    val edgeHighlightIntensity: Float = 0.85f,
    val dockStyle: String = "floating_capsule",
    val dockTransparency: Float = 0.14f,
    val cardCornerRadiusDp: Int = 26,
    val cardElevationDepth: Float = 0.75f,
    val wallpaperPreset: String = "eagle_classic",
    val eagleArtworkStyle: String = "classic"
)

@JsonClass(generateAdapter = true)
data class EagleCardBackupDto(
    val enabled: Boolean = false,
    val eaglePosition: String = "left",
    val eagleArtworkStyle: String = "blue_wing_glow",
    val wingGradientDirection: String = "ltr",
    val gradientPrimaryHex: Long = 0xFF0284C7L,
    val gradientSecondaryHex: Long = 0xFF1E40AFL,
    val glassTransparency: Float = 0.24f,
    val blurIntensity: Float = 0.65f,
    val cardSize: String = "standard",
    val selectedAppPackages: List<String> = emptyList(),
    val showCountsAndStats: Boolean = true,
    val showPrivatePreview: Boolean = false
)
