package com.example.data.preferences

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.VaultCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "notivault_privacy_prefs")

enum class ThemeMode(val label: String) {
    DARK("Liquid Dark"),
    LIGHT("Crystal Light"),
    SYSTEM("Match System")
}

data class PrivacySettings(
    val isCaptureEnabled: Boolean = true,
    val ignoreOngoing: Boolean = true,
    val redactOtpAndSecrets: Boolean = false,
    val maskPreviewsInList: Boolean = false,
    val retentionDays: Int = 30,
    val deviceSyncName: String = Build.MODEL.ifBlank { "Android Device" },
    val privacyLockEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val lastBackupTimestamp: Long = 0L,
    val lastBackupCount: Int = 0,
    val googleAccountEmail: String? = null,
    val googleAccountName: String? = null,
    val lastDriveBackupTimestamp: Long = 0L,
    val lastDriveBackupFileName: String? = null,
    val themeMode: ThemeMode = ThemeMode.DARK
)

class PrivacyPreferences(private val context: Context) {

    private object Keys {
        val CAPTURE_ENABLED = booleanPreferencesKey("capture_enabled")
        val IGNORE_ONGOING = booleanPreferencesKey("ignore_ongoing")
        val REDACT_OTP = booleanPreferencesKey("redact_otp")
        val MASK_PREVIEWS = booleanPreferencesKey("mask_previews")
        val RETENTION_DAYS = intPreferencesKey("retention_days")
        val DEVICE_SYNC_NAME = stringPreferencesKey("device_sync_name")
        val PRIVACY_LOCK_ENABLED = booleanPreferencesKey("privacy_lock_enabled")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val LAST_BACKUP_COUNT = intPreferencesKey("last_backup_count")
        val GOOGLE_ACCOUNT_EMAIL = stringPreferencesKey("google_account_email")
        val GOOGLE_ACCOUNT_NAME = stringPreferencesKey("google_account_name")
        val LAST_DRIVE_BACKUP_TIMESTAMP = longPreferencesKey("last_drive_backup_timestamp")
        val LAST_DRIVE_BACKUP_FILE = stringPreferencesKey("last_drive_backup_file")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settingsFlow: Flow<PrivacySettings> = context.vaultDataStore.data.map { prefs ->
        val pinHash = prefs[Keys.VAULT_PIN_HASH]
        val pinSalt = prefs[Keys.VAULT_PIN_SALT]
        val hasPin = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        PrivacySettings(
            isCaptureEnabled = prefs[Keys.CAPTURE_ENABLED] ?: true,
            ignoreOngoing = prefs[Keys.IGNORE_ONGOING] ?: true,
            redactOtpAndSecrets = prefs[Keys.REDACT_OTP] ?: false,
            maskPreviewsInList = prefs[Keys.MASK_PREVIEWS] ?: false,
            retentionDays = prefs[Keys.RETENTION_DAYS] ?: 30,
            deviceSyncName = prefs[Keys.DEVICE_SYNC_NAME] ?: Build.MODEL.ifBlank { "Android Device" },
            privacyLockEnabled = (prefs[Keys.PRIVACY_LOCK_ENABLED] ?: false) && hasPin,
            hasPinConfigured = hasPin,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TIMESTAMP] ?: 0L,
            lastBackupCount = prefs[Keys.LAST_BACKUP_COUNT] ?: 0,
            googleAccountEmail = prefs[Keys.GOOGLE_ACCOUNT_EMAIL],
            googleAccountName = prefs[Keys.GOOGLE_ACCOUNT_NAME],
            lastDriveBackupTimestamp = prefs[Keys.LAST_DRIVE_BACKUP_TIMESTAMP] ?: 0L,
            lastDriveBackupFileName = prefs[Keys.LAST_DRIVE_BACKUP_FILE],
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK)
        )
    }

    suspend fun getCurrentSettings(): PrivacySettings = settingsFlow.first()

    suspend fun setCaptureEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.CAPTURE_ENABLED] = enabled }
    }

    suspend fun setIgnoreOngoing(ignore: Boolean) {
        context.vaultDataStore.edit { it[Keys.IGNORE_ONGOING] = ignore }
    }

    suspend fun setRedactOtpAndSecrets(redact: Boolean) {
        context.vaultDataStore.edit { it[Keys.REDACT_OTP] = redact }
    }

    suspend fun setMaskPreviewsInList(mask: Boolean) {
        context.vaultDataStore.edit { it[Keys.MASK_PREVIEWS] = mask }
    }

    suspend fun setRetentionDays(days: Int) {
        context.vaultDataStore.edit { it[Keys.RETENTION_DAYS] = days }
    }

    suspend fun setDeviceSyncName(name: String) {
        val sanitized = name.trim().take(40).ifBlank { Build.MODEL.ifBlank { "Android Device" } }
        context.vaultDataStore.edit { it[Keys.DEVICE_SYNC_NAME] = sanitized }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vaultDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setVaultPin(pin: String) {
        val salt = VaultCrypto.generateSaltBase64()
        val hash = VaultCrypto.hashPin(pin, salt)
        context.vaultDataStore.edit {
            it[Keys.VAULT_PIN_SALT] = salt
            it[Keys.VAULT_PIN_HASH] = hash
            it[Keys.PRIVACY_LOCK_ENABLED] = true
        }
    }

    suspend fun disableVaultPin() {
        context.vaultDataStore.edit {
            it.remove(Keys.VAULT_PIN_SALT)
            it.remove(Keys.VAULT_PIN_HASH)
            it[Keys.PRIVACY_LOCK_ENABLED] = false
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.vaultDataStore.data.first()
        val salt = prefs[Keys.VAULT_PIN_SALT] ?: return false
        val hash = prefs[Keys.VAULT_PIN_HASH] ?: return false
        return VaultCrypto.verifyPin(pin, salt, hash)
    }

    suspend fun recordBackup(timestamp: Long, count: Int) {
        context.vaultDataStore.edit {
            it[Keys.LAST_BACKUP_TIMESTAMP] = timestamp
            it[Keys.LAST_BACKUP_COUNT] = count
        }
    }

    suspend fun setGoogleAccount(email: String, displayName: String?) {
        context.vaultDataStore.edit {
            it[Keys.GOOGLE_ACCOUNT_EMAIL] = email
            if (!displayName.isNullOrBlank()) {
                it[Keys.GOOGLE_ACCOUNT_NAME] = displayName
            } else {
                it.remove(Keys.GOOGLE_ACCOUNT_NAME)
            }
        }
    }

    suspend fun clearGoogleAccount() {
        context.vaultDataStore.edit {
            it.remove(Keys.GOOGLE_ACCOUNT_EMAIL)
            it.remove(Keys.GOOGLE_ACCOUNT_NAME)
        }
    }

    suspend fun recordDriveBackup(timestamp: Long, fileName: String, count: Int) {
        context.vaultDataStore.edit {
            it[Keys.LAST_DRIVE_BACKUP_TIMESTAMP] = timestamp
            it[Keys.LAST_DRIVE_BACKUP_FILE] = fileName
            it[Keys.LAST_BACKUP_TIMESTAMP] = timestamp
            it[Keys.LAST_BACKUP_COUNT] = count
        }
    }
}
