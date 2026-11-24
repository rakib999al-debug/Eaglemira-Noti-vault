package com.example

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.LiquidGlassBottomBar
import com.example.ui.components.LiquidGlassNavigationRail
import com.example.ui.components.VaultNavItem
import com.example.ui.components.liquidBlurSource
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.SyncBackupScreen
import com.example.ui.screens.VaultFeedScreen
import com.example.ui.screens.VaultLockScreen
import com.example.ui.theme.EagleMiraNotiVaultTheme
import com.example.ui.viewmodel.PendingDriveAction
import com.example.ui.viewmodel.VaultViewModel
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object VaultRoutes {
    const val FEED = "vault_feed"
    const val APPS = "vault_apps"
    const val SYNC = "vault_sync"
    const val PRIVACY = "vault_privacy"

    val order = listOf(FEED, APPS, SYNC, PRIVACY)
    fun indexOf(route: String?): Int = order.indexOf(route).coerceAtLeast(0)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as VaultApplication).container

        setContent {
            val viewModel: VaultViewModel = viewModel(
                factory = VaultViewModel.Factory(appContainer.repository)
            )
            EagleMiraNotiVaultApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun EagleMiraNotiVaultApp(viewModel: VaultViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingDriveAction by remember { mutableStateOf<PendingDriveAction?>(null) }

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
        viewModel.refreshPermissions()
        if (granted) {
            viewModel.sendDiagnosticTestNotification()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Notification permission denied. Grant it in Privacy or System Settings to run diagnostic alerts.")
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
        runCatching {
            val authResult = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(result.data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                viewModel.executeDriveActionWithToken(token, action)
            } else {
                viewModel.onDriveAuthorizationFailed("Google Drive access token was not returned.")
            }
        }.onFailure { err ->
            viewModel.onDriveAuthorizationFailed(err.localizedMessage ?: "Google Drive authorization cancelled.")
        }
    }

    val authorizeAndRunDriveAction: (PendingDriveAction) -> Unit = { action ->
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
                    viewModel.onDriveAuthorizationFailed(
                        err.localizedMessage ?: "Google Drive authorization failed."
                    )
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

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val navItems = listOf(
        VaultNavItem(
            route = VaultRoutes.FEED,
            label = stringResource(R.string.nav_vault),
            selectedIcon = Icons.Filled.Notifications,
            unselectedIcon = Icons.Outlined.Notifications,
            testTag = "nav_vault"
        ),
        VaultNavItem(
            route = VaultRoutes.APPS,
            label = stringResource(R.string.nav_apps),
            selectedIcon = Icons.Filled.Apps,
            unselectedIcon = Icons.Outlined.Apps,
            testTag = "nav_apps"
        ),
        VaultNavItem(
            route = VaultRoutes.SYNC,
            label = stringResource(R.string.nav_sync),
            selectedIcon = Icons.Filled.CloudSync,
            unselectedIcon = Icons.Outlined.CloudSync,
            testTag = "nav_sync"
        ),
        VaultNavItem(
            route = VaultRoutes.PRIVACY,
            label = stringResource(R.string.nav_privacy),
            selectedIcon = Icons.Filled.Shield,
            unselectedIcon = Icons.Outlined.Shield,
            testTag = "nav_privacy"
        )
    )

    EagleMiraNotiVaultTheme(themeMode = uiState.privacySettings.themeMode) {
        LiquidAuroraBackground {
            if (!uiState.isVaultUnlocked) {
                VaultLockScreen(
                    errorMessage = uiState.pinError,
                    onSubmitPin = viewModel::verifyAndUnlock
                )
            } else {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route

                val navigateToTab: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                val triggerTestNotification: () -> Unit = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !uiState.hasPostNotificationPermission
                    ) {
                        postNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.sendDiagnosticTestNotification()
                    }
                }

                val slideSpring = spring<IntOffset>(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
                val fadeSpring = spring<Float>(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.padding(bottom = if (useNavigationRail) 12.dp else 96.dp)
                            )
                        }
                    ) { _ ->
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useNavigationRail) {
                                LiquidGlassNavigationRail(
                                    items = navItems,
                                    currentRoute = currentRoute,
                                    onSelect = navigateToTab
                                )
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                val bottomPadding = if (useNavigationRail) 12.dp else 96.dp

                                // Haze backdrop source wraps the entire scrolling NavHost content
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .liquidBlurSource()
                                ) {
                                    NavHost(
                                        navController = navController,
                                        startDestination = VaultRoutes.FEED,
                                        enterTransition = {
                                            val fromIdx = VaultRoutes.indexOf(initialState.destination.route)
                                            val toIdx = VaultRoutes.indexOf(targetState.destination.route)
                                            val dir = if (toIdx >= fromIdx) {
                                                AnimatedContentTransitionScope.SlideDirection.Start
                                            } else {
                                                AnimatedContentTransitionScope.SlideDirection.End
                                            }
                                            slideIntoContainer(towards = dir, animationSpec = slideSpring) { it / 5 } +
                                                scaleIn(initialScale = 0.96f, animationSpec = fadeSpring) +
                                                fadeIn(animationSpec = fadeSpring)
                                        },
                                        exitTransition = {
                                            val fromIdx = VaultRoutes.indexOf(initialState.destination.route)
                                            val toIdx = VaultRoutes.indexOf(targetState.destination.route)
                                            val dir = if (toIdx >= fromIdx) {
                                                AnimatedContentTransitionScope.SlideDirection.Start
                                            } else {
                                                AnimatedContentTransitionScope.SlideDirection.End
                                            }
                                            slideOutOfContainer(towards = dir, animationSpec = slideSpring) { it / 6 } +
                                                scaleOut(targetScale = 0.96f, animationSpec = fadeSpring) +
                                                fadeOut(animationSpec = fadeSpring)
                                        }
                                    ) {
                                        composable(VaultRoutes.FEED) {
                                            VaultFeedScreen(
                                                uiState = uiState,
                                                bottomContentPadding = bottomPadding,
                                                onSearchChange = viewModel::updateSearchQuery,
                                                onSelectFilter = viewModel::setFilter,
                                                onClearPackageFilter = { viewModel.selectPackageFilter(null) },
                                                onSelectNotification = viewModel::selectNotification,
                                                onToggleStar = viewModel::toggleStar,
                                                onDeleteNotification = viewModel::deleteNotification,
                                                onTriggerTestNotification = triggerTestNotification,
                                                onLockVault = viewModel::lockVaultNow,
                                                onShowMessage = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                }
                                            )
                                        }

                                        composable(VaultRoutes.APPS) {
                                            AppsScreen(
                                                uiState = uiState,
                                                bottomContentPadding = bottomPadding,
                                                onInspectAppHistory = { pkg ->
                                                    viewModel.selectPackageFilter(pkg)
                                                    navigateToTab(VaultRoutes.FEED)
                                                },
                                                onToggleAppExclusion = viewModel::toggleAppExclusion
                                            )
                                        }

                                        composable(VaultRoutes.SYNC) {
                                            SyncBackupScreen(
                                                uiState = uiState,
                                                bottomContentPadding = bottomPadding,
                                                onConnectGoogleAccount = {
                                                    if (activity != null) {
                                                        viewModel.signInWithGoogle(activity) {
                                                            authorizeAndRunDriveAction(PendingDriveAction.LIST_SNAPSHOTS)
                                                        }
                                                    }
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
                                                onSubmitImportPassphrase = { passphrase ->
                                                    val pendingUri = uiState.pendingEncryptedImportUri
                                                    if (pendingUri != null) {
                                                        viewModel.importBackup(pendingUri, passphrase)
                                                    }
                                                },
                                                onCancelImportPassphrase = viewModel::cancelEncryptedImportPrompt,
                                                onUpdateDeviceLabel = viewModel::setDeviceSyncName,
                                                onShowMessage = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                }
                                            )
                                        }

                                        composable(VaultRoutes.PRIVACY) {
                                            PrivacyScreen(
                                                uiState = uiState,
                                                bottomContentPadding = bottomPadding,
                                                onRequestPostNotificationPermission = {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                        postNotificationPermissionLauncher.launch(
                                                            Manifest.permission.POST_NOTIFICATIONS
                                                        )
                                                    }
                                                },
                                                onSetCaptureEnabled = viewModel::setCaptureEnabled,
                                                onSetIgnoreOngoing = viewModel::setIgnoreOngoing,
                                                onSetRedactOtp = viewModel::setRedactOtpAndSecrets,
                                                onSetMaskPreviews = viewModel::setMaskPreviewsInList,
                                                onSetRetentionDays = viewModel::setRetentionDays,
                                                onSetThemeMode = viewModel::setThemeMode,
                                                onConfigurePin = viewModel::configureVaultPin,
                                                onDisablePin = viewModel::disableVaultPin,
                                                onClearNonStarred = viewModel::clearNonStarred,
                                                onWipeAll = viewModel::clearAll
                                            )
                                        }
                                    }
                                }

                                // Floating Translucent Liquid Glass Bottom Navigation Capsule
                                if (!useNavigationRail) {
                                    LiquidGlassBottomBar(
                                        items = navItems,
                                        currentRoute = currentRoute,
                                        onSelect = navigateToTab,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
