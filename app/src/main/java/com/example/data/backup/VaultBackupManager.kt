package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.AppCategoryAssignmentEntity
import com.example.data.local.AppCategoryEntity
import com.example.data.local.ExcludedAppEntity
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
import com.example.data.local.NotificationMetadataExtractor
import com.example.data.preferences.DockStyle
import com.example.data.preferences.EagleArtworkStyle
import com.example.data.preferences.EagleCardSize
import com.example.data.preferences.EagleNotificationCardConfig
import com.example.data.preferences.EaglePosition
import com.example.data.preferences.PrivacyPreferences
import com.example.data.preferences.ThemeCustomizationConfig
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.VaultFontChoice
import com.example.data.preferences.WallpaperPreset
import com.example.data.preferences.WingGradientDirection
import com.example.security.VaultCrypto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface BackupOperationResult {
    data class ExportSuccess(val count: Int, val encrypted: Boolean) : BackupOperationResult
    data class ImportSuccess(
        val importedCount: Int,
        val skippedDuplicates: Int,
        val sourceDevice: String
    ) : BackupOperationResult
    data object PassphraseRequired : BackupOperationResult
    data class Error(val message: String) : BackupOperationResult
}

data class BuiltSnapshot(
    val bytes: ByteArray,
    val recordCount: Int,
    val encrypted: Boolean,
    val exportedAt: Long
)

class VaultBackupManager(
    private val context: Context,
    private val dao: NotificationDao,
    private val preferences: PrivacyPreferences
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(VaultSnapshotPayload::class.java)

    suspend fun buildSnapshotBytes(passphrase: String?): BuiltSnapshot = withContext(Dispatchers.IO) {
        val notifications = dao.getAllSnapshot()
        val excludedApps = dao.getExcludedAppsSnapshot()
        val categories = dao.getCategoriesSnapshot()
        val assignments = dao.getCategoryAssignmentsSnapshot()
        val settings = preferences.getCurrentSettings()
        val now = System.currentTimeMillis()
        val theme = settings.themeCustomization
        val card = settings.eagleNotificationCard

        val payload = VaultSnapshotPayload(
            schemaVersion = 2,
            exportedAt = now,
            sourceDevice = settings.deviceSyncName,
            notifications = notifications.map { item ->
                NotificationBackupDto(
                    notificationKey = item.notificationKey,
                    packageName = item.packageName,
                    appName = item.appName,
                    title = item.title,
                    body = item.body,
                    subText = item.subText,
                    category = item.category,
                    channelId = item.channelId,
                    postedAt = item.postedAt,
                    isStarred = item.isStarred,
                    isRedacted = item.isRedacted,
                    contentHash = item.contentHash,
                    deviceLabel = item.deviceLabel.ifBlank { settings.deviceSyncName },
                    senderName = item.senderName,
                    conversationId = item.conversationId,
                    conversationTitle = item.conversationTitle,
                    shortcutId = item.shortcutId,
                    isGroupConversation = item.isGroupConversation,
                    groupKey = item.groupKey,
                    isRemovedFromShade = item.isRemovedFromShade
                )
            },
            excludedApps = excludedApps.map { app ->
                ExcludedAppBackupDto(
                    packageName = app.packageName,
                    appName = app.appName,
                    excludedAt = app.excludedAt
                )
            },
            categories = categories.map { cat ->
                AppCategoryBackupDto(
                    id = cat.id,
                    name = cat.name,
                    iconKey = cat.iconKey,
                    colorHex = cat.colorHex,
                    sortOrder = cat.sortOrder,
                    isSystemDefault = cat.isSystemDefault
                )
            },
            categoryAssignments = assignments.map { assign ->
                AppCategoryAssignmentBackupDto(
                    packageName = assign.packageName,
                    categoryId = assign.categoryId,
                    isManualOverride = assign.isManualOverride,
                    updatedAt = assign.updatedAt
                )
            },
            themeCustomization = ThemeCustomizationBackupDto(
                themeMode = settings.themeMode.name,
                primaryColorHex = theme.primaryColorHex,
                secondaryColorHex = theme.secondaryColorHex,
                accentColorHex = theme.accentColorHex,
                gradientStartHex = theme.gradientStartHex,
                gradientEndHex = theme.gradientEndHex,
                fontChoice = theme.fontChoice.key,
                fontScale = theme.fontScale,
                glassTransparency = theme.glassTransparency,
                blurIntensity = theme.blurIntensity,
                reflectionIntensity = theme.reflectionIntensity,
                edgeHighlightIntensity = theme.edgeHighlightIntensity,
                dockStyle = theme.dockStyle.key,
                dockTransparency = theme.dockTransparency,
                cardCornerRadiusDp = theme.cardCornerRadiusDp,
                cardElevationDepth = theme.cardElevationDepth,
                wallpaperPreset = if (theme.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) {
                    WallpaperPreset.EAGLE_CLASSIC.key
                } else {
                    theme.wallpaperPreset.key
                },
                eagleArtworkStyle = theme.eagleArtworkStyle.key
            ),
            eagleNotificationCard = EagleCardBackupDto(
                enabled = card.enabled,
                eaglePosition = card.eaglePosition.key,
                eagleArtworkStyle = card.eagleArtworkStyle.key,
                wingGradientDirection = card.wingGradientDirection.key,
                gradientPrimaryHex = card.gradientPrimaryHex,
                gradientSecondaryHex = card.gradientSecondaryHex,
                glassTransparency = card.glassTransparency,
                blurIntensity = card.blurIntensity,
                cardSize = card.cardSize.key,
                selectedAppPackages = card.selectedAppPackages,
                showCountsAndStats = card.showCountsAndStats,
                showPrivatePreview = card.showPrivatePreview
            )
        )

        val jsonBytes = adapter.toJson(payload).toByteArray(Charsets.UTF_8)
        val encrypted = !passphrase.isNullOrBlank()
        val outputBytes = if (encrypted) {
            VaultCrypto.encryptSnapshot(jsonBytes, passphrase)
        } else {
            jsonBytes
        }

        BuiltSnapshot(
            bytes = outputBytes,
            recordCount = notifications.size,
            encrypted = encrypted,
            exportedAt = now
        )
    }

    suspend fun exportToUri(
        uri: Uri,
        passphrase: String?
    ): BackupOperationResult = withContext(Dispatchers.IO) {
        runCatching {
            val built = buildSnapshotBytes(passphrase)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(built.bytes)
                stream.flush()
            } ?: error("Unable to open destination document for writing.")

            preferences.recordBackup(timestamp = built.exportedAt, count = built.recordCount)
            BackupOperationResult.ExportSuccess(count = built.recordCount, encrypted = built.encrypted)
        }.getOrElse { throwable ->
            BackupOperationResult.Error(throwable.localizedMessage ?: "Export failed.")
        }
    }

    suspend fun importFromUri(
        uri: Uri,
        passphrase: String?
    ): BackupOperationResult = withContext(Dispatchers.IO) {
        val rawBytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Unable to read selected backup file.")
        }.getOrElse {
            return@withContext BackupOperationResult.Error(it.localizedMessage ?: "Failed to read file.")
        }
        importSnapshotBytes(rawBytes, passphrase)
    }

    suspend fun importSnapshotBytes(
        rawBytes: ByteArray,
        passphrase: String?
    ): BackupOperationResult = withContext(Dispatchers.IO) {
        val isEncrypted = VaultCrypto.isEncryptedVaultPayload(rawBytes)
        if (isEncrypted && passphrase.isNullOrBlank()) {
            return@withContext BackupOperationResult.PassphraseRequired
        }

        runCatching {
            val jsonBytes = if (isEncrypted) {
                VaultCrypto.decryptSnapshot(rawBytes, passphrase!!)
            } else {
                rawBytes
            }

            val payload = adapter.fromJson(jsonBytes.toString(Charsets.UTF_8))
                ?: error("Corrupted or invalid snapshot format.")

            val entities = payload.notifications.map { dto ->
                val hash = dto.contentHash.ifBlank {
                    VaultCrypto.computeContentHash(dto.packageName, dto.title, dto.body, dto.postedAt)
                }
                val base = NotificationEntity(
                    notificationKey = dto.notificationKey,
                    packageName = dto.packageName,
                    appName = dto.appName,
                    title = dto.title,
                    body = dto.body,
                    subText = dto.subText,
                    category = dto.category,
                    channelId = dto.channelId,
                    postedAt = dto.postedAt,
                    isStarred = dto.isStarred,
                    isRedacted = dto.isRedacted,
                    contentHash = hash,
                    deviceLabel = dto.deviceLabel.ifBlank { payload.sourceDevice },
                    hasImageAttachment = false,
                    privateImagePath = null,
                    senderName = dto.senderName,
                    conversationId = dto.conversationId,
                    conversationTitle = dto.conversationTitle,
                    shortcutId = dto.shortcutId,
                    isGroupConversation = dto.isGroupConversation,
                    groupKey = dto.groupKey,
                    isRemovedFromShade = dto.isRemovedFromShade
                )
                NotificationMetadataExtractor.deriveForLegacyEntity(base)
            }

            val insertResults = dao.insertAll(entities)
            val inserted = insertResults.count { it != -1L }
            val skipped = entities.size - inserted

            if (payload.excludedApps.isNotEmpty()) {
                dao.insertExcludedApps(
                    payload.excludedApps.map {
                        ExcludedAppEntity(
                            packageName = it.packageName,
                            appName = it.appName,
                            excludedAt = it.excludedAt
                        )
                    }
                )
            }

            if (payload.categories.isNotEmpty()) {
                dao.insertCategoriesIfAbsent(
                    payload.categories.map {
                        AppCategoryEntity(
                            id = it.id,
                            name = it.name,
                            iconKey = it.iconKey,
                            colorHex = it.colorHex,
                            sortOrder = it.sortOrder,
                            isSystemDefault = it.isSystemDefault
                        )
                    }
                )
            }

            if (payload.categoryAssignments.isNotEmpty()) {
                payload.categoryAssignments.forEach { assign ->
                    if (assign.isManualOverride) {
                        dao.upsertCategoryAssignment(
                            AppCategoryAssignmentEntity(
                                packageName = assign.packageName,
                                categoryId = assign.categoryId,
                                isManualOverride = true,
                                updatedAt = assign.updatedAt
                            )
                        )
                    } else {
                        dao.insertCategoryAssignmentsIfAbsent(
                            listOf(
                                AppCategoryAssignmentEntity(
                                    packageName = assign.packageName,
                                    categoryId = assign.categoryId,
                                    isManualOverride = false,
                                    updatedAt = assign.updatedAt
                                )
                            )
                        )
                    }
                }
            }

            payload.themeCustomization?.let { dto ->
                val current = preferences.getCurrentSettings().themeCustomization
                val restoredMode = runCatching { ThemeMode.valueOf(dto.themeMode) }.getOrNull()
                preferences.saveThemeCustomization(
                    config = ThemeCustomizationConfig(
                        primaryColorHex = dto.primaryColorHex,
                        secondaryColorHex = dto.secondaryColorHex,
                        accentColorHex = dto.accentColorHex,
                        gradientStartHex = dto.gradientStartHex,
                        gradientEndHex = dto.gradientEndHex,
                        fontChoice = VaultFontChoice.fromKey(dto.fontChoice),
                        fontScale = dto.fontScale,
                        glassTransparency = dto.glassTransparency,
                        blurIntensity = dto.blurIntensity,
                        reflectionIntensity = dto.reflectionIntensity,
                        edgeHighlightIntensity = dto.edgeHighlightIntensity,
                        dockStyle = DockStyle.fromKey(dto.dockStyle),
                        dockTransparency = dto.dockTransparency,
                        cardCornerRadiusDp = dto.cardCornerRadiusDp,
                        cardElevationDepth = dto.cardElevationDepth,
                        wallpaperPreset = WallpaperPreset.fromKey(dto.wallpaperPreset),
                        customWallpaperPath = current.customWallpaperPath,
                        eagleArtworkStyle = EagleArtworkStyle.fromKey(dto.eagleArtworkStyle)
                    ),
                    mode = restoredMode
                )
            }

            payload.eagleNotificationCard?.let { dto ->
                preferences.saveEagleNotificationCard(
                    EagleNotificationCardConfig(
                        enabled = dto.enabled,
                        eaglePosition = EaglePosition.fromKey(dto.eaglePosition),
                        eagleArtworkStyle = EagleArtworkStyle.fromKey(dto.eagleArtworkStyle),
                        wingGradientDirection = WingGradientDirection.fromKey(dto.wingGradientDirection),
                        gradientPrimaryHex = dto.gradientPrimaryHex,
                        gradientSecondaryHex = dto.gradientSecondaryHex,
                        glassTransparency = dto.glassTransparency,
                        blurIntensity = dto.blurIntensity,
                        cardSize = EagleCardSize.fromKey(dto.cardSize),
                        selectedAppPackages = dto.selectedAppPackages,
                        showCountsAndStats = dto.showCountsAndStats,
                        showPrivatePreview = dto.showPrivatePreview
                    )
                )
            }

            BackupOperationResult.ImportSuccess(
                importedCount = inserted,
                skippedDuplicates = skipped,
                sourceDevice = payload.sourceDevice
            )
        }.getOrElse { throwable ->
            val msg = if (isEncrypted) {
                "Decryption failed. Verify your vault passphrase."
            } else {
                throwable.localizedMessage ?: "Import failed."
            }
            BackupOperationResult.Error(msg)
        }
    }
}
