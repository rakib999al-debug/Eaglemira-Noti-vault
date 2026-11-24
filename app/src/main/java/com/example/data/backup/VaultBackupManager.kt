package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.ExcludedAppEntity
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
import com.example.data.preferences.PrivacyPreferences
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
        val settings = preferences.getCurrentSettings()
        val now = System.currentTimeMillis()

        val payload = VaultSnapshotPayload(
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
                    deviceLabel = item.deviceLabel.ifBlank { settings.deviceSyncName }
                )
            },
            excludedApps = excludedApps.map { app ->
                ExcludedAppBackupDto(
                    packageName = app.packageName,
                    appName = app.appName,
                    excludedAt = app.excludedAt
                )
            }
        )

        val jsonBytes = adapter.toJson(payload).toByteArray(Charsets.UTF_8)
        val encrypted = !passphrase.isNullOrBlank()
        val outputBytes = if (encrypted) {
            VaultCrypto.encryptSnapshot(jsonBytes, passphrase!!)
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
                NotificationEntity(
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
                    deviceLabel = dto.deviceLabel.ifBlank { payload.sourceDevice }
                )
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
