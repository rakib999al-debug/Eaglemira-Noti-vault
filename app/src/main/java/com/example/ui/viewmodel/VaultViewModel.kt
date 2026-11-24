package com.example.ui.viewmodel

import android.app.Activity
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupOperationResult
import com.example.data.backup.DriveSnapshotInfo
import com.example.data.local.AppNotificationSummary
import com.example.data.local.ExcludedAppEntity
import com.example.data.local.NotificationEntity
import com.example.data.preferences.PrivacySettings
import com.example.data.preferences.ThemeMode
import com.example.data.repository.VaultRepository
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class VaultFilter(val label: String) {
    ALL("All"),
    STARRED("Starred"),
    REDACTED("Redacted")
}

enum class PendingDriveAction {
    BACKUP_ENCRYPTED,
    BACKUP_PLAIN,
    LIST_SNAPSHOTS,
    RESTORE_SNAPSHOT
}

data class VaultUiState(
    val allNotifications: List<NotificationEntity> = emptyList(),
    val filteredNotifications: List<NotificationEntity> = emptyList(),
    val appSummaries: List<AppNotificationSummary> = emptyList(),
    val excludedApps: List<ExcludedAppEntity> = emptyList(),
    val totalCount: Int = 0,
    val starredCount: Int = 0,
    val privacySettings: PrivacySettings = PrivacySettings(),
    val searchQuery: String = "",
    val activeFilter: VaultFilter = VaultFilter.ALL,
    val selectedPackageFilter: String? = null,
    val isListenerEnabled: Boolean = false,
    val hasPostNotificationPermission: Boolean = true,
    val isVaultUnlocked: Boolean = true,
    val pinError: String? = null,
    val selectedNotification: NotificationEntity? = null,
    val isBackupBusy: Boolean = false,
    val statusMessage: String? = null,
    val pendingEncryptedImportUri: Uri? = null,
    val driveSnapshots: List<DriveSnapshotInfo> = emptyList(),
    val driveAccessToken: String? = null,
    val driveDeveloperErrorHint: String? = null,
    val pendingDriveRestoreFile: DriveSnapshotInfo? = null,
    val appPackageName: String = "",
    val signingSha1: String? = null
)

class VaultViewModel(
    private val repository: VaultRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val activeFilter = MutableStateFlow(VaultFilter.ALL)
    private val selectedPackageFilter = MutableStateFlow<String?>(null)
    private val isListenerEnabled = MutableStateFlow(repository.isNotificationListenerEnabled())
    private val hasPostPermission = MutableStateFlow(repository.hasPostNotificationPermission())
    private val isVaultUnlocked = MutableStateFlow(false)
    private val pinError = MutableStateFlow<String?>(null)
    private val selectedNotification = MutableStateFlow<NotificationEntity?>(null)
    private val isBackupBusy = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val pendingEncryptedImportUri = MutableStateFlow<Uri?>(null)
    private val driveSnapshots = MutableStateFlow<List<DriveSnapshotInfo>>(emptyList())
    private val driveAccessToken = MutableStateFlow<String?>(null)
    private val driveDeveloperErrorHint = MutableStateFlow<String?>(null)
    private val pendingDriveRestoreFile = MutableStateFlow<DriveSnapshotInfo?>(null)

    private var pendingDrivePassphrase: String? = null
    private var pendingDriveFileToRestore: DriveSnapshotInfo? = null

    private data class CoreDataBundle(
        val notifications: List<NotificationEntity>,
        val appSummaries: List<AppNotificationSummary>,
        val excludedApps: List<ExcludedAppEntity>,
        val totalCount: Int,
        val starredCount: Int
    )

    private data class FilterStateBundle(
        val query: String,
        val filter: VaultFilter,
        val packageFilter: String?,
        val listenerEnabled: Boolean,
        val postPerm: Boolean
    )

    private data class SecurityOverlayBundle(
        val unlocked: Boolean,
        val pinErr: String?,
        val selectedItem: NotificationEntity?,
        val backupBusy: Boolean,
        val message: String?,
        val pendingUri: Uri?
    )

    private data class DriveStateBundle(
        val snapshots: List<DriveSnapshotInfo>,
        val token: String?,
        val errorHint: String?,
        val pendingRestore: DriveSnapshotInfo?
    )

    private val coreDataFlow = combine(
        repository.notificationsFlow,
        repository.appSummariesFlow,
        repository.excludedAppsFlow,
        repository.totalCountFlow,
        repository.starredCountFlow
    ) { notifications, summaries, excluded, total, starred ->
        CoreDataBundle(notifications, summaries, excluded, total, starred)
    }

    private val filterStateFlow = combine(
        searchQuery,
        activeFilter,
        selectedPackageFilter,
        isListenerEnabled,
        hasPostPermission
    ) { query, filter, pkg, listener, postPerm ->
        FilterStateBundle(query, filter, pkg, listener, postPerm)
    }

    private val securityOverlayFlow = combine(
        isVaultUnlocked,
        pinError,
        selectedNotification,
        isBackupBusy,
        statusMessage
    ) { unlocked, err, selected, busy, msg ->
        SecurityOverlayBundle(unlocked, err, selected, busy, msg, null)
    }.combine(pendingEncryptedImportUri) { bundle, uri ->
        bundle.copy(pendingUri = uri)
    }

    private val driveStateFlow = combine(
        driveSnapshots,
        driveAccessToken,
        driveDeveloperErrorHint,
        pendingDriveRestoreFile
    ) { snapshots, token, hint, pendingRestore ->
        DriveStateBundle(snapshots, token, hint, pendingRestore)
    }

    val uiState: StateFlow<VaultUiState> = combine(
        coreDataFlow,
        repository.privacySettingsFlow,
        filterStateFlow,
        securityOverlayFlow,
        driveStateFlow
    ) { core, settings, filters, overlay, drive ->
        val queryLower = filters.query.trim().lowercase()
        val filtered = core.notifications.filter { item ->
            val matchesFilter = when (filters.filter) {
                VaultFilter.ALL -> true
                VaultFilter.STARRED -> item.isStarred
                VaultFilter.REDACTED -> item.isRedacted
            }
            val matchesPkg = filters.packageFilter == null || item.packageName == filters.packageFilter
            val matchesQuery = queryLower.isEmpty() ||
                item.appName.lowercase().contains(queryLower) ||
                item.title.lowercase().contains(queryLower) ||
                item.body.lowercase().contains(queryLower) ||
                item.packageName.lowercase().contains(queryLower)
            matchesFilter && matchesPkg && matchesQuery
        }

        val effectivelyUnlocked = !settings.privacyLockEnabled || overlay.unlocked

        VaultUiState(
            allNotifications = core.notifications,
            filteredNotifications = filtered,
            appSummaries = core.appSummaries,
            excludedApps = core.excludedApps,
            totalCount = core.totalCount,
            starredCount = core.starredCount,
            privacySettings = settings,
            searchQuery = filters.query,
            activeFilter = filters.filter,
            selectedPackageFilter = filters.packageFilter,
            isListenerEnabled = filters.listenerEnabled,
            hasPostNotificationPermission = filters.postPerm,
            isVaultUnlocked = effectivelyUnlocked,
            pinError = overlay.pinErr,
            selectedNotification = overlay.selectedItem,
            isBackupBusy = overlay.backupBusy,
            statusMessage = overlay.message,
            pendingEncryptedImportUri = overlay.pendingUri,
            driveSnapshots = drive.snapshots,
            driveAccessToken = drive.token,
            driveDeveloperErrorHint = drive.errorHint,
            pendingDriveRestoreFile = drive.pendingRestore,
            appPackageName = repository.getAppPackageName(),
            signingSha1 = repository.getSigningSha1()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VaultUiState()
    )

    init {
        viewModelScope.launch {
            repository.runRetentionCleanup()
        }
    }

    fun refreshPermissions() {
        isListenerEnabled.value = repository.isNotificationListenerEnabled()
        hasPostPermission.value = repository.hasPostNotificationPermission()
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setFilter(filter: VaultFilter) {
        activeFilter.value = filter
    }

    fun selectPackageFilter(packageName: String?) {
        selectedPackageFilter.value = packageName
    }

    fun selectNotification(notification: NotificationEntity?) {
        selectedNotification.value = notification
    }

    fun toggleStar(notification: NotificationEntity) {
        viewModelScope.launch {
            repository.toggleStar(notification.id, notification.isStarred)
            if (selectedNotification.value?.id == notification.id) {
                selectedNotification.value = notification.copy(isStarred = !notification.isStarred)
            }
        }
    }

    fun deleteNotification(notification: NotificationEntity) {
        viewModelScope.launch {
            repository.deleteNotification(notification.id)
            if (selectedNotification.value?.id == notification.id) {
                selectedNotification.value = null
            }
        }
    }

    fun toggleAppExclusion(packageName: String, appName: String, currentlyExcluded: Boolean) {
        viewModelScope.launch {
            if (currentlyExcluded) {
                repository.includeApp(packageName)
                statusMessage.value = "$appName restored to vault archival."
            } else {
                repository.excludeApp(packageName, appName)
                statusMessage.value = "$appName excluded from future archival."
            }
        }
    }

    fun sendDiagnosticTestNotification() {
        val sent = repository.postDiagnosticTestNotification()
        statusMessage.value = if (sent) {
            if (isListenerEnabled.value) {
                "Diagnostic notification sent — check your Vault stream!"
            } else {
                "Diagnostic alert posted! Grant Notification Access to archive it."
            }
        } else {
            "Allow notification permission first to run the diagnostic test."
        }
    }

    fun setCaptureEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setCaptureEnabled(enabled)
    }

    fun setIgnoreOngoing(ignore: Boolean) = viewModelScope.launch {
        repository.setIgnoreOngoing(ignore)
    }

    fun setRedactOtpAndSecrets(redact: Boolean) = viewModelScope.launch {
        repository.setRedactOtpAndSecrets(redact)
    }

    fun setMaskPreviewsInList(mask: Boolean) = viewModelScope.launch {
        repository.setMaskPreviewsInList(mask)
    }

    fun setRetentionDays(days: Int) = viewModelScope.launch {
        repository.setRetentionDays(days)
        statusMessage.value = if (days == 0) {
            "Retention set to Keep Forever."
        } else {
            "Retention set to $days days (expired non-starred items pruned)."
        }
    }

    fun setDeviceSyncName(name: String) = viewModelScope.launch {
        repository.setDeviceSyncName(name)
        statusMessage.value = "Device sync label updated."
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repository.setThemeMode(mode)
    }

    fun configureVaultPin(pin: String) {
        if (pin.length < 4) return
        viewModelScope.launch {
            repository.setVaultPin(pin)
            isVaultUnlocked.value = true
            pinError.value = null
            statusMessage.value = "Vault PIN lock enabled."
        }
    }

    fun disableVaultPin() = viewModelScope.launch {
        repository.disableVaultPin()
        isVaultUnlocked.value = true
        pinError.value = null
        statusMessage.value = "Vault PIN lock disabled."
    }

    fun lockVaultNow() {
        if (uiState.value.privacySettings.hasPinConfigured) {
            isVaultUnlocked.value = false
            pinError.value = null
        }
    }

    fun verifyAndUnlock(pin: String) {
        viewModelScope.launch {
            val valid = repository.verifyPin(pin)
            if (valid) {
                isVaultUnlocked.value = true
                pinError.value = null
            } else {
                pinError.value = "Incorrect Vault PIN. Try again."
            }
        }
    }

    fun clearNonStarred() = viewModelScope.launch {
        val removed = repository.clearNonStarred()
        statusMessage.value = "Cleared $removed non-starred notifications."
    }

    fun clearAll() = viewModelScope.launch {
        repository.clearAll()
        statusMessage.value = "All archived notifications wiped."
    }

    fun exportBackup(uri: Uri, passphrase: String?) {
        viewModelScope.launch {
            isBackupBusy.value = true
            when (val result = repository.exportBackup(uri, passphrase)) {
                is BackupOperationResult.ExportSuccess -> {
                    val mode = if (result.encrypted) "AES-256 encrypted" else "JSON"
                    statusMessage.value = "Exported ${result.count} records ($mode)."
                }
                is BackupOperationResult.Error -> {
                    statusMessage.value = result.message
                }
                else -> Unit
            }
            isBackupBusy.value = false
        }
    }

    fun importBackup(uri: Uri, passphrase: String? = null) {
        viewModelScope.launch {
            isBackupBusy.value = true
            when (val result = repository.importBackup(uri, passphrase)) {
                is BackupOperationResult.ImportSuccess -> {
                    pendingEncryptedImportUri.value = null
                    statusMessage.value =
                        "Merged ${result.importedCount} new alerts from ${result.sourceDevice} (${result.skippedDuplicates} duplicates skipped)."
                }
                is BackupOperationResult.PassphraseRequired -> {
                    pendingEncryptedImportUri.value = uri
                }
                is BackupOperationResult.Error -> {
                    statusMessage.value = result.message
                }
                else -> Unit
            }
            isBackupBusy.value = false
        }
    }

    fun cancelEncryptedImportPrompt() {
        pendingEncryptedImportUri.value = null
    }

    // --- Google Drive OAuth & Sync ---

    fun buildDriveAuthRequest(): AuthorizationRequest = repository.buildDriveAuthorizationRequest()

    fun signInWithGoogle(activity: Activity, onSignedIn: () -> Unit) {
        viewModelScope.launch {
            isBackupBusy.value = true
            driveDeveloperErrorHint.value = null
            val res = repository.signInWithGoogle(activity)
            res.onSuccess { profile ->
                statusMessage.value = "Connected as ${profile.email}."
                onSignedIn()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Google Sign-In was cancelled or failed."
                statusMessage.value = msg
                if (msg.contains("DEVELOPER_ERROR", ignoreCase = true) || msg.contains("10")) {
                    driveDeveloperErrorHint.value =
                        "Register this app's package name and SHA-1 fingerprint as an Android OAuth client in Google Cloud Console."
                }
            }
            isBackupBusy.value = false
        }
    }

    fun signOutGoogle() {
        viewModelScope.launch {
            repository.signOutGoogle()
            driveAccessToken.value = null
            driveSnapshots.value = emptyList()
            driveDeveloperErrorHint.value = null
            statusMessage.value = "Disconnected Google Drive account."
        }
    }

    fun onDriveAuthorizationFailed(message: String) {
        isBackupBusy.value = false
        statusMessage.value = message
        if (message.contains("DEVELOPER_ERROR", ignoreCase = true) ||
            message.contains("10") ||
            message.contains("28444")
        ) {
            driveDeveloperErrorHint.value =
                "Add an Android OAuth client in Google Cloud Console using the package name and SHA-1 shown below."
        }
    }

    fun prepareDriveAction(
        passphrase: String? = null,
        restoreFile: DriveSnapshotInfo? = null
    ) {
        pendingDrivePassphrase = passphrase
        pendingDriveFileToRestore = restoreFile
    }

    fun executeDriveActionWithToken(
        accessToken: String,
        action: PendingDriveAction
    ) {
        driveAccessToken.value = accessToken
        driveDeveloperErrorHint.value = null
        viewModelScope.launch {
            isBackupBusy.value = true
            when (action) {
                PendingDriveAction.BACKUP_ENCRYPTED, PendingDriveAction.BACKUP_PLAIN -> {
                    val pass = if (action == PendingDriveAction.BACKUP_ENCRYPTED) pendingDrivePassphrase else null
                    val res = repository.uploadSnapshotToDrive(accessToken, pass)
                    res.onSuccess { (fileName, count) ->
                        statusMessage.value = "Uploaded $count alerts to Google Drive ($fileName)."
                        refreshDriveSnapshotsInternal(accessToken)
                    }.onFailure { err ->
                        statusMessage.value = "Drive upload failed: ${err.localizedMessage ?: "Unknown error"}"
                    }
                    pendingDrivePassphrase = null
                }
                PendingDriveAction.LIST_SNAPSHOTS -> {
                    refreshDriveSnapshotsInternal(accessToken)
                }
                PendingDriveAction.RESTORE_SNAPSHOT -> {
                    val target = pendingDriveFileToRestore
                    if (target != null) {
                        when (val result = repository.restoreSnapshotFromDrive(accessToken, target.id, pendingDrivePassphrase)) {
                            is BackupOperationResult.ImportSuccess -> {
                                pendingDriveRestoreFile.value = null
                                pendingDriveFileToRestore = null
                                pendingDrivePassphrase = null
                                statusMessage.value =
                                    "Merged ${result.importedCount} alerts from ${result.sourceDevice} (${result.skippedDuplicates} duplicates skipped)."
                            }
                            is BackupOperationResult.PassphraseRequired -> {
                                pendingDriveRestoreFile.value = target
                            }
                            is BackupOperationResult.Error -> {
                                statusMessage.value = result.message
                            }
                            else -> Unit
                        }
                    }
                }
            }
            isBackupBusy.value = false
        }
    }

    fun cancelDriveRestorePassphrase() {
        pendingDriveRestoreFile.value = null
        pendingDriveFileToRestore = null
        pendingDrivePassphrase = null
    }

    private suspend fun refreshDriveSnapshotsInternal(accessToken: String) {
        repository.listDriveSnapshots(accessToken)
            .onSuccess { files ->
                driveSnapshots.value = files
            }
            .onFailure { err ->
                statusMessage.value = "Unable to list Drive backups: ${err.localizedMessage ?: "Network error"}"
            }
    }

    fun consumeStatusMessage() {
        statusMessage.value = null
    }

    class Factory(private val repository: VaultRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VaultViewModel(repository) as T
        }
    }
}
