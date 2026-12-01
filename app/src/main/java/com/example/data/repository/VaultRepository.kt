package com.example.data.repository

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.backup.BackupOperationResult
import com.example.data.backup.DriveSnapshotInfo
import com.example.data.backup.GoogleDriveSyncService
import com.example.data.backup.GoogleUserProfile
import com.example.data.backup.VaultBackupManager
import com.example.data.local.AnalyticsRecordTuple
import com.example.data.local.AppCategoryAssignmentEntity
import com.example.data.local.AppCategoryClassifier
import com.example.data.local.AppCategoryEntity
import com.example.data.local.AppNotificationSummary
import com.example.data.local.ConversationSummaryRow
import com.example.data.local.ExcludedAppEntity
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
import com.example.data.local.NotificationMetadataExtractor
import com.example.data.media.PrivateMediaStorage
import com.example.data.preferences.EagleNotificationCardConfig
import com.example.data.preferences.PrivacyPreferences
import com.example.data.preferences.PrivacySettings
import com.example.data.preferences.ThemeCustomizationConfig
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.WallpaperPreset
import com.example.service.EagleLiquidNotificationManager
import com.example.service.LiveNotificationAlert
import com.example.service.LiveNotificationBus
import com.example.service.VaultNotificationListenerService
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

class VaultRepository(
    private val context: Context,
    private val dao: NotificationDao,
    private val preferences: PrivacyPreferences,
    private val backupManager: VaultBackupManager,
    private val driveSyncService: GoogleDriveSyncService,
    private val privateMediaStorage: PrivateMediaStorage,
    private val liveNotificationBus: LiveNotificationBus,
    private val eagleLiquidNotificationManager: EagleLiquidNotificationManager
) {
    val notificationsFlow: Flow<List<NotificationEntity>> =
        dao.observeAllNotifications().distinctUntilChanged()
    val appSummariesFlow: Flow<List<AppNotificationSummary>> =
        dao.observeAppSummaries().distinctUntilChanged()
    val excludedAppsFlow: Flow<List<ExcludedAppEntity>> =
        dao.observeExcludedApps().distinctUntilChanged()
    val totalCountFlow: Flow<Int> =
        dao.observeTotalCount().distinctUntilChanged()
    val starredCountFlow: Flow<Int> =
        dao.observeStarredCount().distinctUntilChanged()
    val categoriesFlow: Flow<List<AppCategoryEntity>> =
        dao.observeCategories().distinctUntilChanged()
    val categoryAssignmentsFlow: Flow<List<AppCategoryAssignmentEntity>> =
        dao.observeCategoryAssignments().distinctUntilChanged()
    val analyticsTuplesFlow: Flow<List<AnalyticsRecordTuple>> =
        dao.observeAnalyticsTuples().distinctUntilChanged()
    val privacySettingsFlow: Flow<PrivacySettings> =
        preferences.settingsFlow.distinctUntilChanged()
    val currentInAppAlertFlow: StateFlow<LiveNotificationAlert?> =
        liveNotificationBus.currentInAppAlert

    private val appLabelCache = ConcurrentHashMap<String, String>(64)
    private val lastRetentionCleanupMs = AtomicLong(0L)
    private val backfillInitialized = AtomicBoolean(false)

    fun observeAppNameForPackage(packageName: String): Flow<String?> =
        dao.observeAppNameForPackage(packageName).distinctUntilChanged()

    fun observeConversationsForApp(packageName: String): Flow<List<ConversationSummaryRow>> =
        dao.observeConversationsForApp(packageName).distinctUntilChanged()

    fun observeConversationTimeline(
        packageName: String,
        conversationId: String
    ): Flow<List<NotificationEntity>> =
        dao.observeConversationTimeline(packageName, conversationId).distinctUntilChanged()

    fun observePagedNotifications(
        onlyStarred: Boolean,
        onlyRedacted: Boolean,
        packageFilter: String?,
        searchQuery: String,
        limit: Int
    ): Flow<List<NotificationEntity>> {
        val pattern = buildLikeSearchPattern(searchQuery)
        return dao.observePagedNotifications(
            onlyStarred = if (onlyStarred) 1 else 0,
            onlyRedacted = if (onlyRedacted) 1 else 0,
            packageFilter = packageFilter,
            searchPattern = pattern,
            limit = limit
        ).distinctUntilChanged()
    }

    fun observeFilteredCount(
        onlyStarred: Boolean,
        onlyRedacted: Boolean,
        packageFilter: String?,
        searchQuery: String
    ): Flow<Int> {
        val pattern = buildLikeSearchPattern(searchQuery)
        return dao.observeFilteredCount(
            onlyStarred = if (onlyStarred) 1 else 0,
            onlyRedacted = if (onlyRedacted) 1 else 0,
            packageFilter = packageFilter,
            searchPattern = pattern
        ).distinctUntilChanged()
    }

    private fun buildLikeSearchPattern(rawQuery: String): String? {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return null
        val escaped = trimmed
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        return "%$escaped%"
    }

    suspend fun ensureCategoriesAndLegacyConversationsBackfilled() = withContext(Dispatchers.IO) {
        if (!backfillInitialized.compareAndSet(false, true)) return@withContext

        dao.insertCategoriesIfAbsent(AppCategoryClassifier.defaultCategories)

        val assigned = dao.getAssignedPackageNames().toHashSet()
        val distinctApps = dao.getDistinctPackagesForClassification()
        val missingAssignments = distinctApps
            .filter { it.packageName !in assigned }
            .map { row ->
                AppCategoryAssignmentEntity(
                    packageName = row.packageName,
                    categoryId = AppCategoryClassifier.classifyPackage(
                        packageName = row.packageName,
                        appName = row.appName,
                        androidCategory = row.category
                    ),
                    isManualOverride = false
                )
            }
        if (missingAssignments.isNotEmpty()) {
            dao.insertCategoryAssignmentsIfAbsent(missingAssignments)
        }

        val legacyRows = dao.getLegacyUnindexedNotifications()
        legacyRows.forEach { entity ->
            val updated = NotificationMetadataExtractor.deriveForLegacyEntity(entity)
            if (updated.conversationId.isNotBlank()) {
                dao.updateConversationMetadata(
                    id = entity.id,
                    senderName = updated.senderName,
                    conversationId = updated.conversationId,
                    conversationTitle = updated.conversationTitle
                )
            }
        }
    }

    suspend fun ensureAppAssignedToCategory(
        packageName: String,
        appName: String,
        androidCategory: String
    ) = withContext(Dispatchers.IO) {
        dao.insertCategoriesIfAbsent(AppCategoryClassifier.defaultCategories)
        val existing = dao.getAssignedPackageNames()
        if (packageName !in existing) {
            dao.insertCategoryAssignmentsIfAbsent(
                listOf(
                    AppCategoryAssignmentEntity(
                        packageName = packageName,
                        categoryId = AppCategoryClassifier.classifyPackage(
                            packageName = packageName,
                            appName = appName,
                            androidCategory = androidCategory
                        ),
                        isManualOverride = false
                    )
                )
            )
        }
    }

    suspend fun createCustomCategory(name: String, colorHex: Long): AppCategoryEntity =
        withContext(Dispatchers.IO) {
            dao.insertCategoriesIfAbsent(AppCategoryClassifier.defaultCategories)
            val current = dao.getCategoriesSnapshot()
            val nextOrder = (current.maxOfOrNull { it.sortOrder } ?: 7) + 1
            val entity = AppCategoryEntity(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = name.trim().take(28),
                iconKey = "custom",
                colorHex = colorHex,
                sortOrder = nextOrder,
                isSystemDefault = false
            )
            dao.upsertCategory(entity)
            entity
        }

    suspend fun renameCategory(categoryId: String, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim().take(28)
        if (clean.isNotBlank()) {
            dao.renameCategory(categoryId, clean)
        }
    }

    suspend fun moveCategoryOrder(categoryId: String, moveUp: Boolean) = withContext(Dispatchers.IO) {
        val list = dao.getCategoriesSnapshot().sortedBy { it.sortOrder }.toMutableList()
        val idx = list.indexOfFirst { it.id == categoryId }
        if (idx == -1) return@withContext
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in list.indices) return@withContext
        val swapped = list[idx]
        list[idx] = list[targetIdx]
        list[targetIdx] = swapped
        list.forEachIndexed { index, item ->
            dao.updateCategorySortOrder(item.id, index)
        }
    }

    suspend fun deleteCustomCategory(categoryId: String) = withContext(Dispatchers.IO) {
        dao.reassignCategoryApps(categoryId, AppCategoryClassifier.ID_OTHER)
        dao.deleteCustomCategory(categoryId)
    }

    suspend fun moveAppToCategory(packageName: String, categoryId: String) =
        withContext(Dispatchers.IO) {
            dao.upsertCategoryAssignment(
                AppCategoryAssignmentEntity(
                    packageName = packageName,
                    categoryId = categoryId,
                    isManualOverride = true
                )
            )
        }

    fun isNotificationListenerEnabled(): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        val enabled = enabledPackages.contains(context.packageName)
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                NotificationListenerService.requestRebind(
                    ComponentName(context, VaultNotificationListenerService::class.java)
                )
            }
        }
        return enabled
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

    fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(context)

    fun dismissCurrentInAppAlert(alertId: Long? = null) {
        liveNotificationBus.dismissCurrentInAppAlert(alertId)
    }

    fun clearInAppAlertQueue() {
        liveNotificationBus.clearInAppQueue()
    }

    suspend fun loadPrivateBitmap(path: String?): Bitmap? =
        privateMediaStorage.loadPrivateBitmap(path)

    suspend fun getNotificationById(id: Long): NotificationEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    fun getAppPackageName(): String = context.packageName

    suspend fun loadSigningFingerprints(): Pair<String?, String?> = withContext(Dispatchers.IO) {
        driveSyncService.getSigningCertificateSha1() to driveSyncService.getSigningCertificateSha256()
    }

    fun getSigningSha1(): String? = driveSyncService.getSigningCertificateSha1()

    fun getSigningSha256(): String? = driveSyncService.getSigningCertificateSha256()

    fun buildDriveAuthorizationRequest(): AuthorizationRequest =
        driveSyncService.buildDriveAuthorizationRequest()

    suspend fun signInWithGoogle(activity: Activity): Result<GoogleUserProfile> {
        val res = driveSyncService.signInWithGoogle(activity)
        res.onSuccess { profile ->
            preferences.setGoogleAccount(profile.email, profile.displayName)
        }
        return res
    }

    suspend fun resolveAndSaveGoogleProfile(accessToken: String): Result<GoogleUserProfile> {
        val res = driveSyncService.fetchUserProfileWithToken(accessToken)
        res.onSuccess { profile ->
            preferences.setGoogleAccount(profile.email, profile.displayName)
        }.onFailure {
            val current = preferences.getCurrentSettings().googleAccountEmail
            if (current.isNullOrBlank()) {
                preferences.setGoogleAccount("Google Drive Connected", null)
            }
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
        val result = backupManager.importSnapshotBytes(bytes, passphrase)
        if (result is BackupOperationResult.ImportSuccess) {
            eagleLiquidNotificationManager.refreshIfEnabled(debounceMs = 0L)
        }
        return result
    }

    fun resolveAppLabel(packageName: String): String {
        appLabelCache[packageName]?.let { return it }
        val resolved = runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrElse {
            packageName.substringAfterLast('.').replaceFirstChar { c -> c.uppercase() }
        }
        if (appLabelCache.size > 256) {
            appLabelCache.clear()
        }
        appLabelCache[packageName] = resolved
        return resolved
    }

    suspend fun toggleStar(id: Long, currentStarred: Boolean) = withContext(Dispatchers.IO) {
        dao.setStarred(id, !currentStarred)
    }

    suspend fun deleteNotification(id: Long) = withContext(Dispatchers.IO) {
        val imagePath = dao.getPrivateImagePathById(id)
        dao.deleteById(id)
        if (!imagePath.isNullOrBlank()) {
            privateMediaStorage.deletePrivateFiles(listOf(imagePath))
        }
        eagleLiquidNotificationManager.refreshIfEnabled(debounceMs = 100L)
    }

    suspend fun deletePrivateImageForNotification(id: Long) = withContext(Dispatchers.IO) {
        val imagePath = dao.getPrivateImagePathById(id)
        dao.clearPrivateImagePath(id)
        if (!imagePath.isNullOrBlank()) {
            privateMediaStorage.deletePrivateFiles(listOf(imagePath))
        }
    }

    suspend fun excludeApp(packageName: String, appName: String) = withContext(Dispatchers.IO) {
        dao.insertExcludedApp(ExcludedAppEntity(packageName = packageName, appName = appName))
    }

    suspend fun includeApp(packageName: String) = withContext(Dispatchers.IO) {
        dao.removeExcludedApp(packageName)
    }

    suspend fun clearNonStarred(): Int = withContext(Dispatchers.IO) {
        val paths = dao.getNonStarredPrivateImagePaths()
        val removed = dao.clearNonStarred()
        if (paths.isNotEmpty()) {
            privateMediaStorage.deletePrivateFiles(paths)
        }
        eagleLiquidNotificationManager.refreshIfEnabled(debounceMs = 0L)
        removed
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        val paths = dao.getAllPrivateImagePaths()
        dao.clearAll()
        if (paths.isNotEmpty()) {
            privateMediaStorage.deletePrivateFiles(paths)
        }
        eagleLiquidNotificationManager.refreshIfEnabled(debounceMs = 0L)
    }

    suspend fun runRetentionCleanup(minIntervalMs: Long = 0L) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (minIntervalMs > 0L) {
            val prev = lastRetentionCleanupMs.get()
            if (now - prev < minIntervalMs) return@withContext
        }
        lastRetentionCleanupMs.set(now)
        val settings = preferences.getCurrentSettings()
        if (settings.retentionDays > 0) {
            val cutoff = now - TimeUnit.DAYS.toMillis(settings.retentionDays.toLong())
            val expiredPaths = dao.getExpiredNonStarredPrivateImagePaths(cutoff)
            dao.deleteOlderThan(cutoff)
            if (expiredPaths.isNotEmpty()) {
                privateMediaStorage.deletePrivateFiles(expiredPaths)
            }
        }
    }

    suspend fun setCaptureEnabled(enabled: Boolean) = preferences.setCaptureEnabled(enabled)
    suspend fun setIgnoreOngoing(ignore: Boolean) = preferences.setIgnoreOngoing(ignore)
    suspend fun setRedactOtpAndSecrets(redact: Boolean) = preferences.setRedactOtpAndSecrets(redact)
    suspend fun setMaskPreviewsInList(mask: Boolean) = preferences.setMaskPreviewsInList(mask)
    suspend fun setInAppAnimationsEnabled(enabled: Boolean) = preferences.setInAppAnimationsEnabled(enabled)
    suspend fun setOutsideGlassBannerEnabled(enabled: Boolean) = preferences.setOutsideGlassBannerEnabled(enabled)
    suspend fun setScreenPrivacyEnabled(enabled: Boolean) = preferences.setScreenPrivacyEnabled(enabled)
    suspend fun setRetentionDays(days: Int) = withContext(Dispatchers.IO) {
        preferences.setRetentionDays(days)
        runRetentionCleanup()
    }
    suspend fun setDeviceSyncName(name: String) = preferences.setDeviceSyncName(name)
    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    suspend fun saveThemeCustomization(config: ThemeCustomizationConfig, mode: ThemeMode? = null) {
        preferences.saveThemeCustomization(config, mode)
    }

    suspend fun resetThemeCustomization() {
        preferences.resetThemeCustomization()
    }

    suspend fun importCustomWallpaper(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sample = 1
            while ((boundsOpts.outWidth / sample) > 1080 || (boundsOpts.outHeight / sample) > 1920) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Unable to read selected wallpaper image.")

            val maxDim = 1440
            val scale = max(decoded.width, decoded.height).let {
                if (it > maxDim) maxDim.toFloat() / it.toFloat() else 1f
            }
            val finalBmp = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { decoded.recycle() }
            } else {
                decoded
            }

            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            val outFile = File(dir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            dir.listFiles()?.forEach { old -> if (old.name != outFile.name) old.delete() }
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            finalBmp.recycle()

            val current = preferences.getCurrentSettings().themeCustomization
            preferences.saveThemeCustomization(
                current.copy(
                    wallpaperPreset = WallpaperPreset.CUSTOM_PHOTO,
                    customWallpaperPath = outFile.absolutePath
                )
            )
            outFile.absolutePath
        }
    }

    suspend fun saveEagleNotificationCard(config: EagleNotificationCardConfig) {
        preferences.saveEagleNotificationCard(config)
        eagleLiquidNotificationManager.syncNow()
    }

    suspend fun syncEagleNotificationCardIfEnabled() {
        eagleLiquidNotificationManager.syncNow()
    }

    suspend fun setVaultPin(pin: String) = withContext(Dispatchers.IO) {
        preferences.setVaultPin(pin)
    }
    suspend fun disableVaultPin() = withContext(Dispatchers.IO) {
        preferences.disableVaultPin()
    }
    suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        preferences.verifyPin(pin)
    }

    suspend fun exportBackup(uri: Uri, passphrase: String?): BackupOperationResult {
        return backupManager.exportToUri(uri, passphrase)
    }

    suspend fun importBackup(uri: Uri, passphrase: String?): BackupOperationResult {
        val result = backupManager.importFromUri(uri, passphrase)
        if (result is BackupOperationResult.ImportSuccess) {
            eagleLiquidNotificationManager.refreshIfEnabled(debounceMs = 0L)
        }
        return result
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
            .setSmallIcon(R.drawable.ic_stat_eaglemira)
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
