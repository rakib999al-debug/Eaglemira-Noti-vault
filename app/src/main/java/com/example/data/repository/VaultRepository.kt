package com.example.data.repository

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.backup.BackupOperationResult
import com.example.data.backup.DriveSnapshotInfo
import com.example.data.backup.GoogleDriveSyncService
import com.example.data.backup.GoogleUserProfile
import com.example.data.backup.VaultBackupManager
import com.example.data.local.AppNotificationSummary
import com.example.data.local.ExcludedAppEntity
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
import com.example.data.preferences.PrivacyPreferences
import com.example.data.preferences.PrivacySettings
import com.example.data.preferences.ThemeMode
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class VaultRepository(
    private val context: Context,
    private val dao: NotificationDao,
    private val preferences: PrivacyPreferences,
    private val backupManager: VaultBackupManager,
    private val driveSyncService: GoogleDriveSyncService
) {
    val notificationsFlow: Flow<List<NotificationEntity>> = dao.observeAllNotifications()
    val appSummariesFlow: Flow<List<AppNotificationSummary>> = dao.observeAppSummaries()
    val excludedAppsFlow: Flow<List<ExcludedAppEntity>> = dao.observeExcludedApps()
    val totalCountFlow: Flow<Int> = dao.observeTotalCount()
    val starredCountFlow: Flow<Int> = dao.observeStarredCount()
    val privacySettingsFlow: Flow<PrivacySettings> = preferences.settingsFlow

    fun isNotificationListenerEnabled(): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        return enabledPackages.contains(context.packageName)
    }

    fun hasPostNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getAppPackageName(): String = context.packageName

    fun getSigningSha1(): String? = driveSyncService.getSigningCertificateSha1()

    fun buildDriveAuthorizationRequest(): AuthorizationRequest =
        driveSyncService.buildDriveAuthorizationRequest()

    suspend fun signInWithGoogle(activity: Activity): Result<GoogleUserProfile> {
        val res = driveSyncService.signInWithGoogle(activity)
        res.onSuccess { profile ->
            preferences.setGoogleAccount(profile.email, profile.displayName)
        }
        return res
    }

    suspend fun signOutGoogle() {
        driveSyncService.signOut()
        preferences.clearGoogleAccount()
    }

    suspend fun saveGoogleAccount(email: String, displayName: String?) {
        preferences.setGoogleAccount(email, displayName)
    }

    suspend fun listDriveSnapshots(accessToken: String): Result<List<DriveSnapshotInfo>> =
        driveSyncService.listCloudSnapshots(accessToken)

    suspend fun uploadSnapshotToDrive(
        accessToken: String,
        passphrase: String?
    ): Result<Pair<String, Int>> {
        val built = backupManager.buildSnapshotBytes(passphrase)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(built.exportedAt))
        val ext = if (built.encrypted) "notivault" else "json"
        val fileName = "EagleMira_NotiVault_$stamp.$ext"
        return driveSyncService.uploadSnapshotToDrive(
            accessToken = accessToken,
            fileName = fileName,
            bytes = built.bytes,
            isEncrypted = built.encrypted
        ).map { uploaded ->
            preferences.recordDriveBackup(built.exportedAt, uploaded.name, built.recordCount)
            uploaded.name to built.recordCount
        }
    }

    suspend fun restoreSnapshotFromDrive(
        accessToken: String,
        fileId: String,
        passphrase: String?
    ): BackupOperationResult {
        val bytesResult = driveSyncService.downloadSnapshotBytes(accessToken, fileId)
        val bytes = bytesResult.getOrElse {
            return BackupOperationResult.Error(it.localizedMessage ?: "Failed to download backup from Google Drive.")
        }
        return backupManager.importSnapshotBytes(bytes, passphrase)
    }

    fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrElse {
            packageName.substringAfterLast('.').replaceFirstChar { c -> c.uppercase() }
        }
    }

    suspend fun toggleStar(id: Long, currentStarred: Boolean) {
        dao.setStarred(id, !currentStarred)
    }

    suspend fun deleteNotification(id: Long) {
        dao.deleteById(id)
    }

    suspend fun excludeApp(packageName: String, appName: String) {
        dao.insertExcludedApp(ExcludedAppEntity(packageName = packageName, appName = appName))
    }

    suspend fun includeApp(packageName: String) {
        dao.removeExcludedApp(packageName)
    }

    suspend fun clearNonStarred(): Int = dao.clearNonStarred()

    suspend fun clearAll() = dao.clearAll()

    suspend fun runRetentionCleanup() {
        val settings = preferences.getCurrentSettings()
        if (settings.retentionDays > 0) {
            val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(settings.retentionDays.toLong())
            dao.deleteOlderThan(cutoff)
        }
    }

    suspend fun setCaptureEnabled(enabled: Boolean) = preferences.setCaptureEnabled(enabled)
    suspend fun setIgnoreOngoing(ignore: Boolean) = preferences.setIgnoreOngoing(ignore)
    suspend fun setRedactOtpAndSecrets(redact: Boolean) = preferences.setRedactOtpAndSecrets(redact)
    suspend fun setMaskPreviewsInList(mask: Boolean) = preferences.setMaskPreviewsInList(mask)
    suspend fun setRetentionDays(days: Int) {
        preferences.setRetentionDays(days)
        runRetentionCleanup()
    }
    suspend fun setDeviceSyncName(name: String) = preferences.setDeviceSyncName(name)
    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setVaultPin(pin: String) = preferences.setVaultPin(pin)
    suspend fun disableVaultPin() = preferences.disableVaultPin()
    suspend fun verifyPin(pin: String): Boolean = preferences.verifyPin(pin)

    suspend fun exportBackup(uri: Uri, passphrase: String?): BackupOperationResult {
        return backupManager.exportToUri(uri, passphrase)
    }

    suspend fun importBackup(uri: Uri, passphrase: String?): BackupOperationResult {
        return backupManager.importFromUri(uri, passphrase)
    }

    fun postDiagnosticTestNotification(): Boolean {
        if (!hasPostNotificationPermission()) return false
        val channelId = "eaglemira_vault_diagnostics"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(channelId) == null) {
                val channel = NotificationChannel(
                    channelId,
                    context.getString(R.string.test_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.test_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("EagleMira Vault Sync Check")
            .setContentText("Diagnostic alert captured cleanly. OTP sample: 482910")
            .setSubText("Diagnostics")
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % 100000).toInt(), notification)
            true
        }.getOrDefault(false)
    }
}
