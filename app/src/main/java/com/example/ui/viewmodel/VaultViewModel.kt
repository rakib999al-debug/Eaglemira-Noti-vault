package com.example.ui.viewmodel

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import android.text.format.DateUtils
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.analytics.AnalyticsSnapshot
import com.example.data.analytics.AnalyticsTimeRange
import com.example.data.analytics.NotificationAnalyticsEngine
import com.example.data.backup.BackupOperationResult
import com.example.data.backup.DriveSnapshotInfo
import com.example.data.backup.DriveUnauthorizedException
import com.example.data.local.AppCategoryClassifier
import com.example.data.local.AppCategoryEntity
import com.example.data.local.AppNotificationSummary
import com.example.data.local.ConversationSummaryRow
import com.example.data.local.ExcludedAppEntity
import com.example.data.local.NotificationEntity
import com.example.data.preferences.EagleNotificationCardConfig
import com.example.data.preferences.PrivacySettings
import com.example.data.preferences.ThemeCustomizationConfig
import com.example.data.preferences.ThemeMode
import com.example.data.repository.VaultRepository
import com.example.service.LiveNotificationAlert
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

enum class AppsHubViewMode(val label: String) {
    CATEGORIES("Categories"),
    ALL_APPS("All Apps")
}

@Immutable
data class NotificationFeedItem(
    val entity: NotificationEntity,
    val relativeTimeLabel: String,
    val fullDateTimeLabel: String
)

@Immutable
data class NotificationFeedGroup(
    val label: String,
    val items: List<NotificationFeedItem>
)

@Immutable
data class VaultChromeUiState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val themeCustomization: ThemeCustomizationConfig = ThemeCustomizationConfig(),
    val isVaultUnlocked: Boolean = true,
    val screenPrivacyEnabled: Boolean = true,
    val pinError: String? = null,
    val statusMessage: String? = null
)

@Immutable
data class VaultFeedUiState(
    val groupedSections: List<NotificationFeedGroup> = emptyList(),
    val loadedCount: Int = 0,
    val filteredTotalCount: Int = 0,
    val hasMoreNotifications: Boolean = false,
    val totalCount: Int = 0,
    val starredCount: Int = 0,
    val searchQuery: String = "",
    val activeFilter: VaultFilter = VaultFilter.ALL,
    val selectedPackageFilter: String? = null,
    val selectedPackageAppName: String? = null,
    val isListenerEnabled: Boolean = false,
    val isCaptureEnabled: Boolean = true,
    val maskPreviewsInList: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val selectedNotification: NotificationFeedItem? = null
)

@Immutable
data class CategorySummaryItem(
    val category: AppCategoryEntity,
    val appCount: Int,
    val notificationCount: Int,
    val starredCount: Int,
    val previewApps: List<AppNotificationSummary>
)

@Immutable
data class CategorizedAppItem(
    val summary: AppNotificationSummary,
    val categoryId: String,
    val categoryName: String,
    val isExcluded: Boolean
)

@Immutable
data class CategoryHubUiState(
    val viewMode: AppsHubViewMode = AppsHubViewMode.CATEGORIES,
    val categories: List<CategorySummaryItem> = emptyList(),
    val allCategories: List<AppCategoryEntity> = emptyList(),
    val selectedCategory: AppCategoryEntity? = null,
    val appsInSelectedCategory: List<CategorizedAppItem> = emptyList(),
    val allApps: List<CategorizedAppItem> = emptyList(),
    val selectedApp: CategorizedAppItem? = null,
    val conversationsInSelectedApp: List<ConversationSummaryRow> = emptyList(),
    val selectedConversation: ConversationSummaryRow? = null,
    val timelineMessages: List<NotificationEntity> = emptyList(),
    val excludedWithoutHistory: List<ExcludedAppEntity> = emptyList(),
    val maskPreviewsInList: Boolean = false,
    val maxAppCount: Int = 1
)

@Immutable
data class AppsUiState(
    val appSummaries: List<AppNotificationSummary> = emptyList(),
    val excludedApps: List<ExcludedAppEntity> = emptyList(),
    val excludedPackageSet: Set<String> = emptySet(),
    val excludedWithoutHistory: List<ExcludedAppEntity> = emptyList(),
    val maxAppCount: Int = 1
)

@Immutable
data class SyncUiState(
    val totalCount: Int = 0,
    val appSummaryCount: Int = 0,
    val deviceSyncName: String = "",
    val lastBackupTimestamp: Long = 0L,
    val lastBackupCount: Int = 0,
    val lastDriveBackupTimestamp: Long = 0L,
    val googleAccountEmail: String? = null,
    val isBackupBusy: Boolean = false,
    val pendingEncryptedImportUri: Uri? = null,
    val driveSnapshots: List<DriveSnapshotInfo> = emptyList(),
    val driveAccessToken: String? = null,
    val driveDeveloperErrorHint: String? = null,
    val pendingDriveRestoreFile: DriveSnapshotInfo? = null,
    val appPackageName: String = "",
    val signingSha1: String? = null,
    val signingSha256: String? = null
)

@Immutable
data class PrivacyUiState(
    val privacySettings: PrivacySettings = PrivacySettings(),
    val isListenerEnabled: Boolean = false,
    val hasPostNotificationPermission: Boolean = true,
    val hasOverlayPermission: Boolean = false
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class VaultViewModel(
    private val repository: VaultRepository
) : ViewModel() {

    companion object {
        const val PAGE_SIZE = 60

        private val timeFormatToday = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat =
                SimpleDateFormat("HH:mm", Locale.getDefault())
        }

        private val timeFormatRecent = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat =
                SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        }

        private val timeFormatFull = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat =
                SimpleDateFormat("MMM d, yyyy • HH:mm:ss", Locale.getDefault())
        }

        internal fun groupFeedEntities(entities: List<NotificationEntity>): List<NotificationFeedGroup> {
            if (entities.isEmpty()) return emptyList()
            val now = System.currentTimeMillis()
            val calNow = Calendar.getInstance().apply { timeInMillis = now }
            val calYesterday = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -1)
            }
            val calItem = Calendar.getInstance()
            val todayFmt = timeFormatToday.get()!!
            val recentFmt = timeFormatRecent.get()!!
            val fullFmt = timeFormatFull.get()!!

            val today = ArrayList<NotificationFeedItem>()
            val yesterday = ArrayList<NotificationFeedItem>()
            val earlier = ArrayList<NotificationFeedItem>()

            entities.forEach { item ->
                val ts = item.postedAt
                calItem.timeInMillis = ts
                val itemYear = calItem.get(Calendar.YEAR)
                val itemDay = calItem.get(Calendar.DAY_OF_YEAR)
                val isToday = calNow.get(Calendar.YEAR) == itemYear &&
                    calNow.get(Calendar.DAY_OF_YEAR) == itemDay
                val isYesterday = !isToday &&
                    calYesterday.get(Calendar.YEAR) == itemYear &&
                    calYesterday.get(Calendar.DAY_OF_YEAR) == itemDay

                val date = Date(ts)
                val diff = now - ts
                val rel = when {
                    diff < DateUtils.MINUTE_IN_MILLIS -> "Just now"
                    diff < DateUtils.HOUR_IN_MILLIS -> "${diff / DateUtils.MINUTE_IN_MILLIS}m ago"
                    isToday -> todayFmt.format(date)
                    else -> recentFmt.format(date)
                }
                val uiItem = NotificationFeedItem(
                    entity = item,
                    relativeTimeLabel = rel,
                    fullDateTimeLabel = fullFmt.format(date)
                )
                when {
                    isToday -> today.add(uiItem)
                    isYesterday -> yesterday.add(uiItem)
                    else -> earlier.add(uiItem)
                }
            }

            return buildList(3) {
                if (today.isNotEmpty()) add(NotificationFeedGroup("Today", today))
                if (yesterday.isNotEmpty()) add(NotificationFeedGroup("Yesterday", yesterday))
                if (earlier.isNotEmpty()) add(NotificationFeedGroup("Earlier", earlier))
            }
        }
    }

    private val searchQuery = MutableStateFlow("")
    private val activeFilter = MutableStateFlow(VaultFilter.ALL)
    private val selectedPackageFilter = MutableStateFlow<String?>(null)
    private val pageLimit = MutableStateFlow(PAGE_SIZE)

    private val appsHubViewMode = MutableStateFlow(AppsHubViewMode.CATEGORIES)
    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val selectedHubAppPackage = MutableStateFlow<String?>(null)
    private val selectedConversationId = MutableStateFlow<String?>(null)

    private val analyticsTimeRange = MutableStateFlow(AnalyticsTimeRange.WEEKLY)

    private val isListenerEnabled = MutableStateFlow(repository.isNotificationListenerEnabled())
    private val hasPostPermission = MutableStateFlow(repository.hasPostNotificationPermission())
    private val hasOverlayPermission = MutableStateFlow(repository.hasOverlayPermission())
    private val isVaultUnlocked = MutableStateFlow(false)
    val currentInAppAlert: StateFlow<LiveNotificationAlert?> = repository.currentInAppAlertFlow
    private val pinError = MutableStateFlow<String?>(null)
    private val selectedNotification = MutableStateFlow<NotificationFeedItem?>(null)
    private val isBackupBusy = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val pendingEncryptedImportUri = MutableStateFlow<Uri?>(null)
    private val driveSnapshots = MutableStateFlow<List<DriveSnapshotInfo>>(emptyList())
    private val driveAccessToken = MutableStateFlow<String?>(null)
    private val driveDeveloperErrorHint = MutableStateFlow<String?>(null)
    private val pendingDriveRestoreFile = MutableStateFlow<DriveSnapshotInfo?>(null)
    private val signingFingerprints = MutableStateFlow<Pair<String?, String?>>(null to null)

    private var pendingDrivePassphrase: String? = null
    private var pendingDriveFileToRestore: DriveSnapshotInfo? = null

    private data class QueryParams(
        val filter: VaultFilter,
        val packageFilter: String?,
        val debouncedQuery: String,
        val limit: Int
    )

    private val debouncedQueryFlow = searchQuery
        .debounce { query -> if (query.isBlank()) 0L else 120L }
        .distinctUntilChanged()

    private val queryParamsFlow = combine(
        activeFilter,
        selectedPackageFilter,
        debouncedQueryFlow,
        pageLimit
    ) { filter, pkg, query, limit ->
        QueryParams(
            filter = filter,
            packageFilter = pkg,
            debouncedQuery = query,
            limit = limit
        )
    }.distinctUntilChanged()

    private val pagedEntitiesFlow = queryParamsFlow
        .flatMapLatest { params ->
            repository.observePagedNotifications(
                onlyStarred = params.filter == VaultFilter.STARRED,
                onlyRedacted = params.filter == VaultFilter.REDACTED,
                packageFilter = params.packageFilter,
                searchQuery = params.debouncedQuery,
                limit = params.limit
            )
        }

    private val filteredCountFlow = queryParamsFlow
        .map { Triple(it.filter, it.packageFilter, it.debouncedQuery) }
        .distinctUntilChanged()
        .flatMapLatest { (filter, pkg, query) ->
            repository.observeFilteredCount(
                onlyStarred = filter == VaultFilter.STARRED,
                onlyRedacted = filter == VaultFilter.REDACTED,
                packageFilter = pkg,
                searchQuery = query
            )
        }

    private val groupedFeedFlow = combine(
        pagedEntitiesFlow,
        filteredCountFlow
    ) { entities, filteredTotal ->
        val groups = groupFeedEntities(entities)
        Triple(groups, entities.size, filteredTotal)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()

    private data class FeedHeaderSettings(
        val isCaptureEnabled: Boolean,
        val maskPreviewsInList: Boolean,
        val hasPinConfigured: Boolean
    )

    private val feedSettingsFlow = repository.privacySettingsFlow
        .map {
            FeedHeaderSettings(
                isCaptureEnabled = it.isCaptureEnabled,
                maskPreviewsInList = it.maskPreviewsInList,
                hasPinConfigured = it.hasPinConfigured
            )
        }
        .distinctUntilChanged()

    private val feedFiltersFlow = combine(
        searchQuery,
        activeFilter,
        selectedPackageFilter,
        isListenerEnabled,
        selectedNotification
    ) { query, filter, pkg, listener, selected ->
        listOf(query, filter, pkg, listener, selected)
    }

    val chromeUiState: StateFlow<VaultChromeUiState> = combine(
        repository.privacySettingsFlow
            .map {
                listOf(
                    it.themeMode,
                    it.themeCustomization,
                    it.privacyLockEnabled,
                    it.screenPrivacyEnabled
                )
            }
            .distinctUntilChanged(),
        isVaultUnlocked,
        pinError,
        statusMessage
    ) { settingsList, unlocked, err, msg ->
        val themeMode = settingsList[0] as ThemeMode
        val themeCustom = settingsList[1] as ThemeCustomizationConfig
        val lockEnabled = settingsList[2] as Boolean
        val screenPrivacy = settingsList[3] as Boolean
        VaultChromeUiState(
            themeMode = themeMode,
            themeCustomization = themeCustom,
            isVaultUnlocked = !lockEnabled || unlocked,
            screenPrivacyEnabled = screenPrivacy,
            pinError = err,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VaultChromeUiState()
    )

    private val selectedPackageAppNameFlow = selectedPackageFilter
        .flatMapLatest { pkg ->
            if (pkg == null) {
                flowOf(null)
            } else {
                repository.observeAppNameForPackage(pkg).map { it ?: pkg }
            }
        }
        .distinctUntilChanged()

    val feedUiState: StateFlow<VaultFeedUiState> = combine(
        groupedFeedFlow,
        repository.totalCountFlow,
        repository.starredCountFlow,
        selectedPackageAppNameFlow,
        feedSettingsFlow,
        feedFiltersFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val (groups, loadedCount, filteredTotal) = values[0] as Triple<List<NotificationFeedGroup>, Int, Int>
        val totalCount = values[1] as Int
        val starredCount = values[2] as Int
        val selectedAppName = values[3] as String?
        val settings = values[4] as FeedHeaderSettings
        @Suppress("UNCHECKED_CAST")
        val filtersList = values[5] as List<Any?>
        val query = filtersList[0] as String
        val filter = filtersList[1] as VaultFilter
        val pkg = filtersList[2] as String?
        val listenerEnabled = filtersList[3] as Boolean
        val selected = filtersList[4] as NotificationFeedItem?

        VaultFeedUiState(
            groupedSections = groups,
            loadedCount = loadedCount,
            filteredTotalCount = filteredTotal,
            hasMoreNotifications = loadedCount < filteredTotal,
            totalCount = totalCount,
            starredCount = starredCount,
            searchQuery = query,
            activeFilter = filter,
            selectedPackageFilter = pkg,
            selectedPackageAppName = selectedAppName,
            isListenerEnabled = listenerEnabled,
            isCaptureEnabled = settings.isCaptureEnabled,
            maskPreviewsInList = settings.maskPreviewsInList,
            hasPinConfigured = settings.hasPinConfigured,
            selectedNotification = selected
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = VaultFeedUiState()
        )

    val appsUiState: StateFlow<AppsUiState> = combine(
        repository.appSummariesFlow,
        repository.excludedAppsFlow
    ) { summaries, excluded ->
        val excludedSet = excluded.mapTo(HashSet()) { it.packageName }
        val summaryPackages = summaries.mapTo(HashSet()) { it.packageName }
        val excludedWithoutHistory = excluded.filter { !summaryPackages.contains(it.packageName) }
        val maxCount = (summaries.maxOfOrNull { it.totalCount } ?: 1).coerceAtLeast(1)
        AppsUiState(
            appSummaries = summaries,
            excludedApps = excluded,
            excludedPackageSet = excludedSet,
            excludedWithoutHistory = excludedWithoutHistory,
            maxAppCount = maxCount
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppsUiState()
        )

    private val conversationsForSelectedAppFlow = selectedHubAppPackage
        .flatMapLatest { pkg ->
            if (pkg.isNullOrBlank()) flowOf(emptyList())
            else repository.observeConversationsForApp(pkg)
        }
        .distinctUntilChanged()

    private val timelineForSelectedConversationFlow = combine(
        selectedHubAppPackage,
        selectedConversationId
    ) { pkg, convId -> pkg to convId }
        .flatMapLatest { (pkg, convId) ->
            if (pkg.isNullOrBlank() || convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeConversationTimeline(pkg, convId)
        }
        .distinctUntilChanged()

    private val hubSelectionFlow = combine(
        appsHubViewMode,
        selectedCategoryId,
        selectedHubAppPackage,
        selectedConversationId
    ) { mode, catId, appPkg, convId ->
        listOf(mode, catId, appPkg, convId)
    }

    val categoryHubUiState: StateFlow<CategoryHubUiState> = combine(
        repository.categoriesFlow,
        repository.categoryAssignmentsFlow,
        repository.appSummariesFlow,
        repository.excludedAppsFlow,
        conversationsForSelectedAppFlow,
        timelineForSelectedConversationFlow,
        hubSelectionFlow,
        repository.privacySettingsFlow.map { it.maskPreviewsInList }.distinctUntilChanged()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val rawCategories = values[0] as List<AppCategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val assignments = values[1] as List<com.example.data.local.AppCategoryAssignmentEntity>
        @Suppress("UNCHECKED_CAST")
        val summaries = values[2] as List<AppNotificationSummary>
        @Suppress("UNCHECKED_CAST")
        val excluded = values[3] as List<ExcludedAppEntity>
        @Suppress("UNCHECKED_CAST")
        val conversations = values[4] as List<ConversationSummaryRow>
        @Suppress("UNCHECKED_CAST")
        val timeline = values[5] as List<NotificationEntity>
        @Suppress("UNCHECKED_CAST")
        val selection = values[6] as List<Any?>
        val maskPreviews = values[7] as Boolean

        val mode = selection[0] as AppsHubViewMode
        val catId = selection[1] as String?
        val appPkg = selection[2] as String?
        val convId = selection[3] as String?

        val effectiveCategories = rawCategories.ifEmpty { AppCategoryClassifier.defaultCategories }
        val categoryMap = effectiveCategories.associateBy { it.id }
        val assignmentMap = assignments.associateBy { it.packageName }
        val excludedSet = excluded.mapTo(HashSet()) { it.packageName }
        val summaryPackages = summaries.mapTo(HashSet()) { it.packageName }
        val excludedWithoutHistory = excluded.filter { it.packageName !in summaryPackages }

        val categorizedApps = summaries.map { summary ->
            val resolvedCatId = assignmentMap[summary.packageName]?.categoryId
                ?.takeIf { it in categoryMap }
                ?: AppCategoryClassifier.classifyPackage(summary.packageName, summary.appName)
            val catName = categoryMap[resolvedCatId]?.name ?: "Other"
            CategorizedAppItem(
                summary = summary,
                categoryId = resolvedCatId,
                categoryName = catName,
                isExcluded = summary.packageName in excludedSet
            )
        }

        val appsByCat = categorizedApps.groupBy { it.categoryId }
        val categorySummaries = effectiveCategories.map { cat ->
            val items = appsByCat[cat.id].orEmpty()
            CategorySummaryItem(
                category = cat,
                appCount = items.size,
                notificationCount = items.sumOf { it.summary.totalCount },
                starredCount = items.sumOf { it.summary.starredCount },
                previewApps = items.take(5).map { it.summary }
            )
        }

        val selectedCategory = catId?.let { categoryMap[it] }
        val appsInCat = if (selectedCategory != null) {
            appsByCat[selectedCategory.id].orEmpty()
        } else {
            emptyList()
        }
        val selectedApp = appPkg?.let { pkg -> categorizedApps.firstOrNull { it.summary.packageName == pkg } }
        val selectedConv = convId?.let { id -> conversations.firstOrNull { it.conversationId == id } }
        val maxCount = (summaries.maxOfOrNull { it.totalCount } ?: 1).coerceAtLeast(1)

        CategoryHubUiState(
            viewMode = mode,
            categories = categorySummaries,
            allCategories = effectiveCategories,
            selectedCategory = selectedCategory,
            appsInSelectedCategory = appsInCat,
            allApps = categorizedApps,
            selectedApp = selectedApp,
            conversationsInSelectedApp = conversations,
            selectedConversation = selectedConv,
            timelineMessages = timeline,
            excludedWithoutHistory = excludedWithoutHistory,
            maskPreviewsInList = maskPreviews,
            maxAppCount = maxCount
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CategoryHubUiState()
        )

    val analyticsUiState: StateFlow<AnalyticsSnapshot> = combine(
        repository.analyticsTuplesFlow,
        repository.categoriesFlow,
        repository.categoryAssignmentsFlow,
        analyticsTimeRange
    ) { tuples, categories, assignments, range ->
        NotificationAnalyticsEngine.compute(
            records = tuples,
            categories = categories.ifEmpty { AppCategoryClassifier.defaultCategories },
            assignments = assignments,
            timeRange = range
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AnalyticsSnapshot()
        )

    private val driveStateBundleFlow = combine(
        driveSnapshots,
        driveAccessToken,
        driveDeveloperErrorHint,
        pendingDriveRestoreFile
    ) { snapshots, token, hint, pendingRestore ->
        listOf(snapshots, token, hint, pendingRestore)
    }

    val syncUiState: StateFlow<SyncUiState> = combine(
        repository.totalCountFlow,
        repository.appSummariesFlow.map { it.size }.distinctUntilChanged(),
        repository.privacySettingsFlow,
        isBackupBusy,
        pendingEncryptedImportUri,
        driveStateBundleFlow,
        signingFingerprints
    ) { values ->
        val total = values[0] as Int
        val appCount = values[1] as Int
        val settings = values[2] as PrivacySettings
        val busy = values[3] as Boolean
        val pendingUri = values[4] as Uri?
        @Suppress("UNCHECKED_CAST")
        val driveBundle = values[5] as List<Any?>
        @Suppress("UNCHECKED_CAST")
        val snapshots = driveBundle[0] as List<DriveSnapshotInfo>
        val token = driveBundle[1] as String?
        val errorHint = driveBundle[2] as String?
        val pendingRestore = driveBundle[3] as DriveSnapshotInfo?
        @Suppress("UNCHECKED_CAST")
        val (sha1, sha256) = values[6] as Pair<String?, String?>

        SyncUiState(
            totalCount = total,
            appSummaryCount = appCount,
            deviceSyncName = settings.deviceSyncName,
            lastBackupTimestamp = settings.lastBackupTimestamp,
            lastBackupCount = settings.lastBackupCount,
            lastDriveBackupTimestamp = settings.lastDriveBackupTimestamp,
            googleAccountEmail = settings.googleAccountEmail,
            isBackupBusy = busy,
            pendingEncryptedImportUri = pendingUri,
            driveSnapshots = snapshots,
            driveAccessToken = token,
            driveDeveloperErrorHint = errorHint,
            pendingDriveRestoreFile = pendingRestore,
            appPackageName = repository.getAppPackageName(),
            signingSha1 = sha1,
            signingSha256 = sha256
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SyncUiState(appPackageName = repository.getAppPackageName())
        )

    val privacyUiState: StateFlow<PrivacyUiState> = combine(
        repository.privacySettingsFlow,
        isListenerEnabled,
        hasPostPermission,
        hasOverlayPermission
    ) { settings, listener, postPerm, overlayPerm ->
        PrivacyUiState(
            privacySettings = settings,
            isListenerEnabled = listener,
            hasPostNotificationPermission = postPerm,
            hasOverlayPermission = overlayPerm
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PrivacyUiState()
        )

    init {
        viewModelScope.launch {
            repository.ensureCategoriesAndLegacyConversationsBackfilled()
            repository.runRetentionCleanup()
            repository.syncEagleNotificationCardIfEnabled()
        }
        viewModelScope.launch {
            signingFingerprints.value = repository.loadSigningFingerprints()
        }
    }

    fun refreshPermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            isListenerEnabled.value = repository.isNotificationListenerEnabled()
            hasPostPermission.value = repository.hasPostNotificationPermission()
            hasOverlayPermission.value = repository.hasOverlayPermission()
            repository.syncEagleNotificationCardIfEnabled()
        }
    }

    // 3-Level Category / App / Conversation Hub Navigation & Management
    fun setAppsHubViewMode(mode: AppsHubViewMode) {
        appsHubViewMode.value = mode
        if (mode == AppsHubViewMode.ALL_APPS) {
            selectedCategoryId.value = null
            selectedHubAppPackage.value = null
            selectedConversationId.value = null
        }
    }

    fun openCategory(categoryId: String) {
        appsHubViewMode.value = AppsHubViewMode.CATEGORIES
        selectedCategoryId.value = categoryId
        selectedHubAppPackage.value = null
        selectedConversationId.value = null
    }

    fun openAppInHub(packageName: String) {
        selectedHubAppPackage.value = packageName
        selectedConversationId.value = null
    }

    fun openConversationInHub(conversationId: String) {
        selectedConversationId.value = conversationId
    }

    fun openSenderDirectFromAnalytics(packageName: String, conversationId: String) {
        selectedHubAppPackage.value = packageName
        selectedConversationId.value = conversationId
    }

    fun navigateBackInAppsHub(): Boolean {
        return when {
            selectedConversationId.value != null -> {
                selectedConversationId.value = null
                true
            }
            selectedHubAppPackage.value != null -> {
                selectedHubAppPackage.value = null
                true
            }
            selectedCategoryId.value != null -> {
                selectedCategoryId.value = null
                true
            }
            else -> false
        }
    }

    fun createCustomCategory(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCustomCategory(name, colorHex)
            statusMessage.value = "Category \"${name.trim()}\" created."
        }
    }

    fun renameCategory(categoryId: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameCategory(categoryId, newName)
            statusMessage.value = "Category renamed to \"${newName.trim()}\"."
        }
    }

    fun moveCategoryOrder(categoryId: String, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveCategoryOrder(categoryId, moveUp)
        }
    }

    fun deleteCustomCategory(categoryId: String) {
        viewModelScope.launch {
            if (selectedCategoryId.value == categoryId) {
                selectedCategoryId.value = null
            }
            repository.deleteCustomCategory(categoryId)
            statusMessage.value = "Custom category removed (apps moved to Other)."
        }
    }

    fun moveAppToCategory(packageName: String, appName: String, categoryId: String, categoryName: String) {
        viewModelScope.launch {
            repository.moveAppToCategory(packageName, categoryId)
            statusMessage.value = "Moved $appName to $categoryName."
        }
    }

    // Analytics
    fun setAnalyticsTimeRange(range: AnalyticsTimeRange) {
        analyticsTimeRange.value = range
    }

    // Theme Studio & Eagle Liquid Notification Card
    fun saveThemeCustomization(config: ThemeCustomizationConfig, mode: ThemeMode? = null) {
        viewModelScope.launch {
            repository.saveThemeCustomization(config, mode)
            statusMessage.value = "Theme & Liquid Glass studio saved."
        }
    }

    fun resetThemeCustomization() {
        viewModelScope.launch {
            repository.resetThemeCustomization()
            statusMessage.value = "Theme reset to EagleMira defaults."
        }
    }

    fun importCustomWallpaper(uri: Uri, onImported: (String) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.importCustomWallpaper(uri)
            res.onSuccess { path ->
                statusMessage.value = "Custom wallpaper applied."
                onImported(path)
            }.onFailure { err ->
                statusMessage.value = err.localizedMessage ?: "Failed to load selected photo."
            }
        }
    }

    fun saveEagleNotificationCard(config: EagleNotificationCardConfig) {
        viewModelScope.launch {
            repository.saveEagleNotificationCard(config)
            statusMessage.value = if (config.enabled) {
                "Eagle Liquid Notification Card updated."
            } else {
                "Eagle Liquid Notification Card turned off."
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
        pageLimit.value = PAGE_SIZE
    }

    fun setFilter(filter: VaultFilter) {
        activeFilter.value = filter
        pageLimit.value = PAGE_SIZE
    }

    fun selectPackageFilter(packageName: String?) {
        selectedPackageFilter.value = packageName
        pageLimit.value = PAGE_SIZE
    }

    fun loadMoreNotifications() {
        val currentFeed = feedUiState.value
        if (currentFeed.hasMoreNotifications) {
            pageLimit.value += PAGE_SIZE
        }
    }

    fun selectNotification(notification: NotificationFeedItem?) {
        selectedNotification.value = notification
    }

    fun selectNotificationFromEntity(entity: NotificationEntity) {
        val date = Date(entity.postedAt)
        val fullLabel = timeFormatFull.get()?.format(date) ?: ""
        selectedNotification.value = NotificationFeedItem(
            entity = entity,
            relativeTimeLabel = "Just now",
            fullDateTimeLabel = fullLabel
        )
    }

    fun openNotificationById(notificationId: Long) {
        if (notificationId <= 0L) return
        viewModelScope.launch {
            val entity = repository.getNotificationById(notificationId) ?: return@launch
            selectNotificationFromEntity(entity)
        }
    }

    fun dismissInAppAlert(alertId: Long? = null) {
        repository.dismissCurrentInAppAlert(alertId)
    }

    suspend fun loadPrivateBitmap(path: String?): Bitmap? =
        repository.loadPrivateBitmap(path)

    fun deletePrivatePhoto(notification: NotificationEntity) {
        viewModelScope.launch {
            repository.deletePrivateImageForNotification(notification.id)
            val currentSelected = selectedNotification.value
            if (currentSelected?.entity?.id == notification.id) {
                selectedNotification.value = currentSelected.copy(
                    entity = notification.copy(privateImagePath = null)
                )
            }
            statusMessage.value = "Private photo permanently deleted from local storage."
        }
    }

    fun toggleStar(notification: NotificationEntity) {
        viewModelScope.launch {
            repository.toggleStar(notification.id, notification.isStarred)
            val currentSelected = selectedNotification.value
            if (currentSelected?.entity?.id == notification.id) {
                selectedNotification.value = currentSelected.copy(
                    entity = notification.copy(isStarred = !notification.isStarred)
                )
            }
        }
    }

    fun deleteNotification(notification: NotificationEntity) {
        viewModelScope.launch {
            repository.deleteNotification(notification.id)
            if (selectedNotification.value?.entity?.id == notification.id) {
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

    fun setInAppAnimationsEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setInAppAnimationsEnabled(enabled)
        if (!enabled) {
            repository.clearInAppAlertQueue()
        }
    }

    fun setOutsideGlassBannerEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setOutsideGlassBannerEnabled(enabled)
    }

    fun setScreenPrivacyEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.setScreenPrivacyEnabled(enabled)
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
        if (feedUiState.value.hasPinConfigured) {
            repository.clearInAppAlertQueue()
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

    fun onDriveAuthorizationFailed(message: String, statusCode: Int? = null) {
        isBackupBusy.value = false
        val isConfigError = statusCode == 10 || statusCode == 28444 || statusCode == 12500 ||
            message.contains("DEVELOPER_ERROR", ignoreCase = true) ||
            message.contains("10:", ignoreCase = true) ||
            message.contains("28444")
        val isCancelled = statusCode == 16 ||
            message.contains("cancel", ignoreCase = true)

        when {
            isConfigError -> {
                statusMessage.value = "Google OAuth setup incomplete (code ${statusCode ?: "10"}). Check Cloud Console steps below."
                driveDeveloperErrorHint.value =
                    "Register an Android OAuth 2.0 Client ID in Google Cloud Console (Project 661102762168) with the package name and SHA-1 below, enable Google Drive API, and add your Gmail under Test Users."
            }
            isCancelled -> {
                statusMessage.value = "Google authorization was cancelled. If it closed right after picking an account, verify your Android OAuth Client ID & Test Users below."
                driveDeveloperErrorHint.value =
                    "If Google Play Services closed immediately after selecting your account, ensure an Android OAuth Client ID for ${repository.getAppPackageName()} + SHA-1 is saved in Google Cloud Console and your Gmail is added as a Test User."
            }
            else -> {
                statusMessage.value = message
                driveDeveloperErrorHint.value =
                    "Verify internet connectivity, Google Drive API enabled, and your Android OAuth Client ID configuration below."
            }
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
            val profileResult = repository.resolveAndSaveGoogleProfile(accessToken)
            val connectedEmail = profileResult.getOrNull()?.email

            when (action) {
                PendingDriveAction.BACKUP_ENCRYPTED, PendingDriveAction.BACKUP_PLAIN -> {
                    val pass = if (action == PendingDriveAction.BACKUP_ENCRYPTED) pendingDrivePassphrase else null
                    val res = repository.uploadSnapshotToDrive(accessToken, pass)
                    res.onSuccess { (fileName, count) ->
                        statusMessage.value = "Uploaded $count alerts to Google Drive ($fileName)."
                        refreshDriveSnapshotsInternal(accessToken)
                    }.onFailure { err ->
                        handleDriveApiFailure("Drive upload failed", err)
                    }
                    pendingDrivePassphrase = null
                }
                PendingDriveAction.LIST_SNAPSHOTS -> {
                    val loaded = refreshDriveSnapshotsInternal(accessToken)
                    if (loaded && !connectedEmail.isNullOrBlank()) {
                        statusMessage.value = "Connected to Google Drive ($connectedEmail)."
                    }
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

    private suspend fun refreshDriveSnapshotsInternal(accessToken: String): Boolean {
        return repository.listDriveSnapshots(accessToken)
            .onSuccess { files ->
                driveSnapshots.value = files
            }
            .onFailure { err ->
                handleDriveApiFailure("Unable to list Drive backups", err)
            }
            .isSuccess
    }

    private fun handleDriveApiFailure(prefix: String, err: Throwable) {
        if (err is DriveUnauthorizedException) {
            driveAccessToken.value = null
        }
        val detail = err.localizedMessage ?: "Unknown Drive error"
        statusMessage.value = "$prefix: $detail"
        if (detail.contains("Drive API", ignoreCase = true) || detail.contains("403")) {
            driveDeveloperErrorHint.value =
                "Ensure Google Drive API is enabled in Google Cloud Console project 661102762168 and your Gmail is added as a Test User."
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
