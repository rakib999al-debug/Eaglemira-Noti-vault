package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.LiquidEagleBackground
import com.example.ui.components.LiquidGlassBottomBar
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassNavigationRail
import com.example.ui.components.VaultNavItem
import com.example.ui.components.WaterDropNotificationOverlay
import com.example.ui.overlay.FloatingLiquidGlassBannerManager
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CategoryHubScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.SyncBackupScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.VaultFeedScreen
import com.example.ui.screens.VaultLockScreen
import com.example.ui.theme.EagleMiraNotiVaultTheme
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.viewmodel.PendingDriveAction
import com.example.ui.viewmodel.VaultViewModel
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object VaultRoutes {
    const val FEED = "vault_feed"
    const val APPS = "vault_apps"
    const val STATS = "vault_stats"
    const val SYNC = "vault_sync"
    const val PRIVACY = "vault_privacy"

    val order = listOf(FEED, APPS, STATS, SYNC, PRIVACY)
    fun indexOf(route: String?): Int = order.indexOf(route).coerceAtLeast(0)
}

class MainActivity : ComponentActivity() {

    private var deepLinkNotificationIdState = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)
        val appContainer = (application as VaultApplication).container

        setContent {
            val viewModel: VaultViewModel = viewModel(
                factory = VaultViewModel.Factory(appContainer.repository)
            )
            val deepLinkId by deepLinkNotificationIdState
            EagleMiraNotiVaultApp(
                viewModel = viewModel,
                pendingOpenNotificationId = deepLinkId,
                onConsumedOpenNotificationId = { deepLinkNotificationIdState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val targetId = intent?.getLongExtra(FloatingLiquidGlassBannerManager.EXTRA_NOTIFICATION_ID, -1L) ?: -1L
        if (targetId > 0L) {
            deepLinkNotificationIdState.value = targetId
        }
    }
}

@Composable
private fun EagleMiraNotiVaultApp(
    viewModel: VaultViewModel,
    pendingOpenNotificationId: Long? = null,
    onConsumedOpenNotificationId: () -> Unit = {}
) {
    val chromeState by viewModel.chromeUiState.collectAsStateWithLifecycle()
    val currentInAppAlert by viewModel.currentInAppAlert.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var isViewingPrivatePhoto by remember { mutableStateOf(false) }

    // Enforce FLAG_SECURE when Screen Privacy is enabled, Vault is locked, or Private Photo Viewer is open
    val shouldEnforceSecureScreen = chromeState.screenPrivacyEnabled ||
        !chromeState.isVaultUnlocked ||
        isViewingPrivatePhoto

    DisposableEffect(activity, shouldEnforceSecureScreen) {
        val window = activity?.window
        if (window != null) {
            if (shouldEnforceSecureScreen) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        onDispose {}
    }

    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingDriveAction by remember { mutableStateOf<PendingDriveAction?>(null) }
    var pendingNotificationPermissionReason by remember { mutableStateOf<String?>(null) }
    var pendingWallpaperCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }

    // Zero-permission Photo Picker for custom Studio wallpaper
    val pickWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val callback = pendingWallpaperCallback
        pendingWallpaperCallback = null
        if (uri != null) {
            viewModel.importCustomWallpaper(uri) { savedPath ->
                callback?.invoke(savedPath)
            }
        }
    }

    // Refresh Listener & Android 13 notification permission whenever user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Android 13+ POST_NOTIFICATIONS runtime launcher
    val postNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val reason = pendingNotificationPermissionReason
        pendingNotificationPermissionReason = null
        viewModel.refreshPermissions()
        if (granted) {
            if (reason == "test") {
                viewModel.sendDiagnosticTestNotification()
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Notification permission denied. Grant it in Privacy or System Settings.")
            }
        }
    }

    // Google Drive OAuth AuthorizationClient resolution launcher
    val driveAuthorizationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val action = pendingDriveAction
        pendingDriveAction = null
        if (activity == null || action == null) return@rememberLauncherForActivityResult

        val intentData = result.data
        if (result.resultCode == Activity.RESULT_OK && intentData != null) {
            runCatching {
                val authResult = Identity.getAuthorizationClient(activity)
                    .getAuthorizationResultFromIntent(intentData)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    viewModel.executeDriveActionWithToken(token, action)
                } else {
                    viewModel.onDriveAuthorizationFailed("Google Drive access token was not returned.")
                }
            }.onFailure { err ->
                val apiCode = (err as? ApiException)?.statusCode
                viewModel.onDriveAuthorizationFailed(
                    message = err.localizedMessage ?: "Google Drive authorization failed.",
                    statusCode = apiCode
                )
            }
        } else {
            // Inspect result.data even on non-OK resultCode to surface Play Services status codes (e.g., 10 / 28444)
            var extractedCode: Int? = null
            var extractedMsg: String? = null
            if (intentData != null) {
                runCatching {
                    Identity.getAuthorizationClient(activity)
                        .getAuthorizationResultFromIntent(intentData)
                }.onFailure { err ->
                    extractedCode = (err as? ApiException)?.statusCode
                    extractedMsg = err.localizedMessage
                }
            }
            viewModel.onDriveAuthorizationFailed(
                message = extractedMsg ?: "Google Drive authorization was cancelled.",
                statusCode = extractedCode ?: if (result.resultCode == Activity.RESULT_CANCELED) 16 else null
            )
        }
    }

    val authorizeAndRunDriveAction: (PendingDriveAction) -> Unit = remember(activity, viewModel) {
        { action ->
            if (activity != null) {
                pendingDriveAction = action
                Identity.getAuthorizationClient(activity)
                    .authorize(viewModel.buildDriveAuthRequest())
                    .addOnSuccessListener { authResult ->
                        if (authResult.hasResolution()) {
                            val pendingIntent = authResult.pendingIntent
                            if (pendingIntent != null) {
                                driveAuthorizationLauncher.launch(
                                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                                )
                            } else {
                                pendingDriveAction = null
                                viewModel.onDriveAuthorizationFailed("Unable to launch Drive consent dialog.")
                            }
                        } else {
                            val token = authResult.accessToken
                            pendingDriveAction = null
                            if (!token.isNullOrBlank()) {
                                viewModel.executeDriveActionWithToken(token, action)
                            } else {
                                viewModel.onDriveAuthorizationFailed("Drive authorization missing access token.")
                            }
                        }
                    }
                    .addOnFailureListener { err ->
                        pendingDriveAction = null
                        val apiCode = (err as? ApiException)?.statusCode
                        viewModel.onDriveAuthorizationFailed(
                            message = err.localizedMessage ?: "Google Drive authorization failed.",
                            statusCode = apiCode
                        )
                    }
            }
        }
    }

    // SAF Encrypted .notivault Export
    val createEncryptedBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pass = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri != null && !pass.isNullOrBlank()) {
            viewModel.exportBackup(uri, pass)
        }
    }

    // SAF Plain JSON Export
    val createJsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri, null)
        }
    }

    // SAF Snapshot Import & Cross-Device Merge
    val openSnapshotLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(uri, null)
        }
    }

    LaunchedEffect(chromeState.statusMessage) {
        val msg = chromeState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val vaultLabel = stringResource(R.string.nav_vault)
    val appsLabel = stringResource(R.string.nav_apps)
    val statsLabel = stringResource(R.string.nav_stats)
    val syncLabel = stringResource(R.string.nav_sync)
    val privacyLabel = stringResource(R.string.nav_privacy)

    val navItems = remember(vaultLabel, appsLabel, statsLabel, syncLabel, privacyLabel) {
        listOf(
            VaultNavItem(
                route = VaultRoutes.FEED,
                label = vaultLabel,
                selectedIcon = Icons.Filled.Notifications,
                unselectedIcon = Icons.Outlined.Notifications,
                testTag = "nav_vault"
            ),
            VaultNavItem(
                route = VaultRoutes.APPS,
                label = appsLabel,
                selectedIcon = Icons.Filled.Apps,
                unselectedIcon = Icons.Outlined.Apps,
                testTag = "nav_apps"
            ),
            VaultNavItem(
                route = VaultRoutes.STATS,
                label = statsLabel,
                selectedIcon = Icons.Filled.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                testTag = "nav_stats"
            ),
            VaultNavItem(
                route = VaultRoutes.SYNC,
                label = syncLabel,
                selectedIcon = Icons.Filled.CloudSync,
                unselectedIcon = Icons.Outlined.CloudSync,
                testTag = "nav_sync"
            ),
            VaultNavItem(
                route = VaultRoutes.PRIVACY,
                label = privacyLabel,
                selectedIcon = Icons.Filled.Shield,
                unselectedIcon = Icons.Outlined.Shield,
                testTag = "nav_privacy"
            )
        )
    }

    val showMessageCallback: (String) -> Unit = remember(scope, snackbarHostState) {
        { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
    }

    EagleMiraNotiVaultTheme(
        themeMode = chromeState.themeMode,
        themeConfig = chromeState.themeCustomization
    ) {
        var currentRoute by rememberSaveable { mutableStateOf(VaultRoutes.FEED) }
        var showThemeStudio by rememberSaveable { mutableStateOf(false) }
        var exitingRoute by remember { mutableStateOf<String?>(null) }
        var transitionDirection by remember { mutableFloatStateOf(1f) }
        var visitedTabs by remember { mutableStateOf(setOf(currentRoute)) }

        LaunchedEffect(currentRoute) {
            if (currentRoute !in visitedTabs) {
                visitedTabs = visitedTabs + currentRoute
            }
        }

        val navigateToTab: (String) -> Unit = remember {
            { target ->
                if (target != currentRoute) {
                    val fromIdx = VaultRoutes.indexOf(currentRoute)
                    val toIdx = VaultRoutes.indexOf(target)
                    transitionDirection = if (toIdx >= fromIdx) 1f else -1f
                    exitingRoute = currentRoute
                    if (target !in visitedTabs) {
                        visitedTabs = visitedTabs + target
                    }
                    currentRoute = target
                }
            }
        }

        LaunchedEffect(pendingOpenNotificationId, chromeState.isVaultUnlocked) {
            if (pendingOpenNotificationId != null && chromeState.isVaultUnlocked) {
                viewModel.openNotificationById(pendingOpenNotificationId)
                navigateToTab(VaultRoutes.FEED)
                onConsumedOpenNotificationId()
            }
        }

        BackHandler(enabled = chromeState.isVaultUnlocked && !showThemeStudio && currentRoute != VaultRoutes.FEED) {
            navigateToTab(VaultRoutes.FEED)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            LiquidEagleBackground(
                floatingOverlay = {
                    if (chromeState.isVaultUnlocked) {
                        WaterDropNotificationOverlay(
                            alert = currentInAppAlert,
                            onOpenAlert = { alert ->
                                viewModel.selectNotificationFromEntity(alert.entity)
                                navigateToTab(VaultRoutes.FEED)
                            },
                            onDismiss = { alertId ->
                                viewModel.dismissInAppAlert(alertId)
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .zIndex(10f)
                        )
                    }
                    if (chromeState.isVaultUnlocked && !showThemeStudio && !useNavigationRail) {
                        LiquidGlassBottomBar(
                            items = navItems,
                            currentRoute = currentRoute,
                            onSelect = navigateToTab,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (!chromeState.isVaultUnlocked || showThemeStudio || useNavigationRail) 16.dp else 98.dp),
                        snackbar = { data ->
                            val glass = LocalLiquidGlass.current
                            if (glass.isDark) {
                                Snackbar(snackbarData = data)
                            } else {
                                LiquidGlassCard(
                                    shape = RoundedCornerShape(22.dp),
                                    elevated = true,
                                    accentBorderColor = glass.accentCyan.copy(alpha = 0.50f),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .padding(horizontal = 20.dp)
                                        .fillMaxWidth()
                                        .widthIn(max = 520.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = data.visuals.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glass.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        data.visuals.actionLabel?.let { actionText ->
                                            TextButton(onClick = { data.performAction() }) {
                                                Text(
                                                    text = actionText,
                                                    color = glass.accentCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            ) {
                if (!chromeState.isVaultUnlocked) {
                    VaultLockScreen(
                        errorMessage = chromeState.pinError,
                        onSubmitPin = viewModel::verifyAndUnlock
                    )
                } else {
                    val triggerTestNotification: () -> Unit = remember(context, viewModel) {
                        {
                            val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                            if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingNotificationPermissionReason = "test"
                                postNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.sendDiagnosticTestNotification()
                            }
                        }
                    }

                    val requestPostNotificationPermission: () -> Unit = remember(viewModel) {
                        {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingNotificationPermissionReason = "eagle_card"
                                postNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent
                    ) { _ ->
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useNavigationRail && !showThemeStudio) {
                                LiquidGlassNavigationRail(
                                    items = navItems,
                                    currentRoute = currentRoute,
                                    onSelect = navigateToTab
                                )
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                val bottomPadding = if (useNavigationRail) 16.dp else 98.dp

                                if (VaultRoutes.FEED in visitedTabs) {
                                    VaultTabContainer(
                                        route = VaultRoutes.FEED,
                                        currentRoute = currentRoute,
                                        exitingRoute = exitingRoute,
                                        transitionDirection = transitionDirection
                                    ) {
                                        FeedTabSlot(
                                            viewModel = viewModel,
                                            bottomContentPadding = bottomPadding,
                                            onTriggerTestNotification = triggerTestNotification,
                                            onOpenStudio = { showThemeStudio = true },
                                            onShowMessage = showMessageCallback,
                                            onViewingPrivatePhotoChange = { viewing ->
                                                isViewingPrivatePhoto = viewing
                                            }
                                        )
                                    }
                                }

                                if (VaultRoutes.APPS in visitedTabs) {
                                    VaultTabContainer(
                                        route = VaultRoutes.APPS,
                                        currentRoute = currentRoute,
                                        exitingRoute = exitingRoute,
                                        transitionDirection = transitionDirection
                                    ) {
                                        AppsTabSlot(
                                            viewModel = viewModel,
                                            bottomContentPadding = bottomPadding,
                                            onInspectAppHistory = { pkg ->
                                                viewModel.selectPackageFilter(pkg)
                                                navigateToTab(VaultRoutes.FEED)
                                            },
                                            onInspectNotification = { entity ->
                                                viewModel.selectNotificationFromEntity(entity)
                                                navigateToTab(VaultRoutes.FEED)
                                            },
                                            onShowMessage = showMessageCallback
                                        )
                                    }
                                }

                                if (VaultRoutes.STATS in visitedTabs) {
                                    VaultTabContainer(
                                        route = VaultRoutes.STATS,
                                        currentRoute = currentRoute,
                                        exitingRoute = exitingRoute,
                                        transitionDirection = transitionDirection
                                    ) {
                                        StatsTabSlot(
                                            viewModel = viewModel,
                                            bottomContentPadding = bottomPadding,
                                            onOpenApp = { pkg ->
                                                viewModel.openAppInHub(pkg)
                                                navigateToTab(VaultRoutes.APPS)
                                            },
                                            onOpenConversation = { pkg, convId ->
                                                viewModel.openSenderDirectFromAnalytics(pkg, convId)
                                                navigateToTab(VaultRoutes.APPS)
                                            }
                                        )
                                    }
                                }

                                if (VaultRoutes.SYNC in visitedTabs) {
                                    VaultTabContainer(
                                        route = VaultRoutes.SYNC,
                                        currentRoute = currentRoute,
                                        exitingRoute = exitingRoute,
                                        transitionDirection = transitionDirection
                                    ) {
                                        SyncTabSlot(
                                            viewModel = viewModel,
                                            bottomContentPadding = bottomPadding,
                                            authorizeAndRunDriveAction = authorizeAndRunDriveAction,
                                            onExportEncryptedRequested = { passphrase ->
                                                pendingExportPassphrase = passphrase
                                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                                createEncryptedBackupLauncher.launch("EagleMira_NotiVault_$stamp.notivault")
                                            },
                                            onExportPlainJsonRequested = {
                                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                                createJsonBackupLauncher.launch("EagleMira_NotiVault_$stamp.json")
                                            },
                                            onImportSnapshotRequested = {
                                                openSnapshotLauncher.launch(arrayOf("*/*"))
                                            },
                                            onShowMessage = showMessageCallback
                                        )
                                    }
                                }

                                if (VaultRoutes.PRIVACY in visitedTabs) {
                                    VaultTabContainer(
                                        route = VaultRoutes.PRIVACY,
                                        currentRoute = currentRoute,
                                        exitingRoute = exitingRoute,
                                        transitionDirection = transitionDirection
                                    ) {
                                        PrivacyTabSlot(
                                            viewModel = viewModel,
                                            bottomContentPadding = bottomPadding,
                                            onRequestPostNotificationPermission = requestPostNotificationPermission,
                                            onOpenStudio = { showThemeStudio = true }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showThemeStudio,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(160))
                    ) {
                        val privacyState by viewModel.privacyUiState.collectAsStateWithLifecycle()
                        val appsState by viewModel.appsUiState.collectAsStateWithLifecycle()
                        ThemeStudioScreen(
                            currentThemeMode = privacyState.privacySettings.themeMode,
                            currentThemeConfig = privacyState.privacySettings.themeCustomization,
                            currentEagleCardConfig = privacyState.privacySettings.eagleNotificationCard,
                            availableApps = appsState.appSummaries,
                            hasPostNotificationPermission = privacyState.hasPostNotificationPermission,
                            onRequestPostNotificationPermission = requestPostNotificationPermission,
                            onPickCustomWallpaper = { onImported ->
                                pendingWallpaperCallback = onImported
                                pickWallpaperLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onSaveTheme = viewModel::saveThemeCustomization,
                            onResetTheme = viewModel::resetThemeCustomization,
                            onSaveEagleCard = viewModel::saveEagleNotificationCard,
                            onClose = { showThemeStudio = false }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lightweight GPU-only tab slot wrapper:
 * - Keeps visited tabs alive in memory so LazyListState and scroll position never reset
 * - Animates only RenderNode alpha + translationX (no subtree recreation or layout passes)
 * - Skips drawContent() entirely when invisible and blocks pointer input on inactive tabs
 */
@Composable
private fun VaultTabContainer(
    route: String,
    currentRoute: String,
    exitingRoute: String?,
    transitionDirection: Float,
    content: @Composable () -> Unit
) {
    val isSelected = currentRoute == route
    val isExiting = exitingRoute == route && !isSelected
    val density = LocalDensity.current
    val maxSlidePx = remember(density) { with(density) { 22.dp.toPx() } }

    val tabAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "tabAlpha_$route"
    )
    val slideOffsetFactor = remember { Animatable(0f) }

    LaunchedEffect(currentRoute, isSelected) {
        if (isSelected && exitingRoute != null) {
            slideOffsetFactor.snapTo(transitionDirection)
            slideOffsetFactor.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
        } else if (isExiting) {
            slideOffsetFactor.snapTo(0f)
            slideOffsetFactor.animateTo(
                targetValue = -transitionDirection * 0.65f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        } else if (!isSelected) {
            slideOffsetFactor.snapTo(0f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (isSelected) 1f else 0f)
            .pointerInput(isSelected) {
                if (!isSelected) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .graphicsLayer {
                alpha = tabAlpha
                translationX = slideOffsetFactor.value * maxSlidePx
            }
            .drawWithContent {
                if (tabAlpha > 0.001f) {
                    drawContent()
                }
            }
    ) {
        content()
    }
}

@Composable
private fun FeedTabSlot(
    viewModel: VaultViewModel,
    bottomContentPadding: Dp,
    onTriggerTestNotification: () -> Unit,
    onOpenStudio: () -> Unit,
    onShowMessage: (String) -> Unit,
    onViewingPrivatePhotoChange: (Boolean) -> Unit
) {
    val uiState by viewModel.feedUiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val clearPkgFilter = remember(viewModel) { { viewModel.selectPackageFilter(null) } }

    VaultFeedScreen(
        uiState = uiState,
        bottomContentPadding = bottomContentPadding,
        onSearchChange = viewModel::updateSearchQuery,
        onSelectFilter = viewModel::setFilter,
        onClearPackageFilter = clearPkgFilter,
        onLoadMore = viewModel::loadMoreNotifications,
        onSelectNotification = viewModel::selectNotification,
        onToggleStar = viewModel::toggleStar,
        onDeleteNotification = viewModel::deleteNotification,
        onTriggerTestNotification = onTriggerTestNotification,
        onLockVault = viewModel::lockVaultNow,
        onShowMessage = onShowMessage,
        onLoadPrivateBitmap = viewModel::loadPrivateBitmap,
        onDeletePrivatePhoto = viewModel::deletePrivatePhoto,
        onViewingPrivatePhotoChange = onViewingPrivatePhotoChange,
        onOpenStudio = onOpenStudio,
        listState = listState
    )
}

@Composable
private fun AppsTabSlot(
    viewModel: VaultViewModel,
    bottomContentPadding: Dp,
    onInspectAppHistory: (String) -> Unit,
    onInspectNotification: (com.example.data.local.NotificationEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val uiState by viewModel.categoryHubUiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    CategoryHubScreen(
        uiState = uiState,
        bottomContentPadding = bottomContentPadding,
        onSetViewMode = viewModel::setAppsHubViewMode,
        onOpenCategory = viewModel::openCategory,
        onOpenApp = viewModel::openAppInHub,
        onOpenConversation = viewModel::openConversationInHub,
        onNavigateBack = viewModel::navigateBackInAppsHub,
        onCreateCategory = viewModel::createCustomCategory,
        onRenameCategory = viewModel::renameCategory,
        onMoveCategoryOrder = viewModel::moveCategoryOrder,
        onDeleteCustomCategory = viewModel::deleteCustomCategory,
        onMoveAppToCategory = viewModel::moveAppToCategory,
        onInspectAppHistory = onInspectAppHistory,
        onToggleAppExclusion = viewModel::toggleAppExclusion,
        onInspectNotification = onInspectNotification,
        onToggleStar = viewModel::toggleStar,
        onShowMessage = onShowMessage,
        listState = listState
    )
}

@Composable
private fun StatsTabSlot(
    viewModel: VaultViewModel,
    bottomContentPadding: Dp,
    onOpenApp: (String) -> Unit,
    onOpenConversation: (String, String) -> Unit
) {
    val uiState by viewModel.analyticsUiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    AnalyticsScreen(
        uiState = uiState,
        bottomContentPadding = bottomContentPadding,
        onSelectTimeRange = viewModel::setAnalyticsTimeRange,
        onOpenApp = onOpenApp,
        onOpenConversation = onOpenConversation,
        listState = listState
    )
}

@Composable
private fun SyncTabSlot(
    viewModel: VaultViewModel,
    bottomContentPadding: Dp,
    authorizeAndRunDriveAction: (PendingDriveAction) -> Unit,
    onExportEncryptedRequested: (String) -> Unit,
    onExportPlainJsonRequested: () -> Unit,
    onImportSnapshotRequested: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val uiState by viewModel.syncUiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    SyncBackupScreen(
        uiState = uiState,
        bottomContentPadding = bottomContentPadding,
        onConnectGoogleAccount = {
            authorizeAndRunDriveAction(PendingDriveAction.LIST_SNAPSHOTS)
        },
        onDisconnectGoogleAccount = viewModel::signOutGoogle,
        onDriveBackupEncrypted = { pass ->
            viewModel.prepareDriveAction(passphrase = pass)
            authorizeAndRunDriveAction(PendingDriveAction.BACKUP_ENCRYPTED)
        },
        onDriveBackupPlain = {
            viewModel.prepareDriveAction()
            authorizeAndRunDriveAction(PendingDriveAction.BACKUP_PLAIN)
        },
        onRefreshDriveSnapshots = {
            authorizeAndRunDriveAction(PendingDriveAction.LIST_SNAPSHOTS)
        },
        onRestoreDriveSnapshot = { snapshot ->
            viewModel.prepareDriveAction(restoreFile = snapshot)
            authorizeAndRunDriveAction(PendingDriveAction.RESTORE_SNAPSHOT)
        },
        onSubmitDriveRestorePassphrase = { pass ->
            val target = uiState.pendingDriveRestoreFile
            if (target != null) {
                viewModel.prepareDriveAction(
                    passphrase = pass,
                    restoreFile = target
                )
                val token = uiState.driveAccessToken
                if (!token.isNullOrBlank()) {
                    viewModel.executeDriveActionWithToken(
                        token,
                        PendingDriveAction.RESTORE_SNAPSHOT
                    )
                } else {
                    authorizeAndRunDriveAction(PendingDriveAction.RESTORE_SNAPSHOT)
                }
            }
        },
        onCancelDriveRestorePassphrase = viewModel::cancelDriveRestorePassphrase,
        onExportEncryptedRequested = onExportEncryptedRequested,
        onExportPlainJsonRequested = onExportPlainJsonRequested,
        onImportSnapshotRequested = onImportSnapshotRequested,
        onSubmitImportPassphrase = { passphrase ->
            val pendingUri = uiState.pendingEncryptedImportUri
            if (pendingUri != null) {
                viewModel.importBackup(pendingUri, passphrase)
            }
        },
        onCancelImportPassphrase = viewModel::cancelEncryptedImportPrompt,
        onUpdateDeviceLabel = viewModel::setDeviceSyncName,
        onShowMessage = onShowMessage,
        listState = listState
    )
}

@Composable
private fun PrivacyTabSlot(
    viewModel: VaultViewModel,
    bottomContentPadding: Dp,
    onRequestPostNotificationPermission: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val uiState by viewModel.privacyUiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    PrivacyScreen(
        uiState = uiState,
        bottomContentPadding = bottomContentPadding,
        onRequestPostNotificationPermission = onRequestPostNotificationPermission,
        onSetCaptureEnabled = viewModel::setCaptureEnabled,
        onSetIgnoreOngoing = viewModel::setIgnoreOngoing,
        onSetRedactOtp = viewModel::setRedactOtpAndSecrets,
        onSetMaskPreviews = viewModel::setMaskPreviewsInList,
        onSetInAppAnimationsEnabled = viewModel::setInAppAnimationsEnabled,
        onSetOutsideGlassBannerEnabled = viewModel::setOutsideGlassBannerEnabled,
        onSetScreenPrivacyEnabled = viewModel::setScreenPrivacyEnabled,
        onSetRetentionDays = viewModel::setRetentionDays,
        onSetThemeMode = viewModel::setThemeMode,
        onConfigurePin = viewModel::configureVaultPin,
        onDisablePin = viewModel::disableVaultPin,
        onClearNonStarred = viewModel::clearNonStarred,
        onWipeAll = viewModel::clearAll,
        onOpenStudio = onOpenStudio,
        listState = listState
    )
}
