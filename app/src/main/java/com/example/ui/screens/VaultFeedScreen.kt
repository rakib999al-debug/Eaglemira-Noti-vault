package com.example.ui.screens

import android.graphics.Bitmap
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NotificationEntity
import com.example.ui.components.AppAvatarBadge
import com.example.ui.components.BrandHeader
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassOutlinedButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.PrivatePhotoViewerDialog
import com.example.ui.components.liquidCardBlur
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.util.NotificationAccessIntents
import com.example.ui.viewmodel.NotificationFeedItem
import com.example.ui.viewmodel.VaultFeedUiState
import com.example.ui.viewmodel.VaultFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultFeedScreen(
    uiState: VaultFeedUiState,
    bottomContentPadding: Dp,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (VaultFilter) -> Unit,
    onClearPackageFilter: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectNotification: (NotificationFeedItem?) -> Unit,
    onToggleStar: (NotificationEntity) -> Unit,
    onDeleteNotification: (NotificationEntity) -> Unit,
    onTriggerTestNotification: () -> Unit,
    onLockVault: () -> Unit,
    onShowMessage: (String) -> Unit,
    onLoadPrivateBitmap: suspend (String?) -> Bitmap? = { null },
    onDeletePrivatePhoto: (NotificationEntity) -> Unit = {},
    onViewingPrivatePhotoChange: (Boolean) -> Unit = {},
    onOpenStudio: () -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val clipboard = LocalClipboardManager.current
    var viewerNotification by remember { mutableStateOf<NotificationEntity?>(null) }

    DisposableEffect(viewerNotification != null) {
        onViewingPrivatePhotoChange(viewerNotification != null)
        onDispose {
            onViewingPrivatePhotoChange(false)
        }
    }

    // Trigger next SQLite page automatically when user scrolls near the end of loaded history
    val shouldLoadMore by remember(uiState.hasMoreNotifications, uiState.loadedCount) {
        derivedStateOf {
            if (!uiState.hasMoreNotifications) return@derivedStateOf false
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            val totalItems = layoutInfo.totalItemsCount
            totalItems > 0 && lastVisible >= totalItems - 10
        }
    }

    LaunchedEffect(shouldLoadMore, uiState.loadedCount) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = bottomContentPadding + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand Header
            item(key = "header", contentType = "header") {
                BrandHeader(
                    subtitleTag = stringResource(R.string.vault_subtitle),
                    trailingContent = {
                        if (uiState.hasPinConfigured) {
                            LiquidGlassCard(
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                onClick = onLockVault,
                                modifier = Modifier.testTag("lock_vault_button")
                            ) {
                                Box(
                                    modifier = Modifier.size(42.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Lock Vault",
                                        tint = glass.accentGold,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        LiquidGlassCard(
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            onClick = onOpenStudio,
                            modifier = Modifier.testTag("open_studio_button")
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = "Open EagleMira Studio",
                                    tint = glass.accentCyan,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        LiquidGlassPill(
                            text = stringResource(R.string.send_test_noti),
                            selected = true,
                            leadingIcon = Icons.Filled.NotificationsActive,
                            accentColor = glass.accentCyan,
                            onClick = onTriggerTestNotification,
                            modifier = Modifier.testTag("test_capture_button")
                        )
                    }
                )
            }

            // Live Listener Status / Onboarding Banner
            item(key = "listener_banner", contentType = "listener_banner") {
                if (!uiState.isListenerEnabled) {
                    LiquidGlassCard(
                        elevated = true,
                        accentBorderColor = glass.statusWarning,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(glass.statusWarning.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = glass.statusWarning
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.listener_inactive),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.listener_inactive_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Android 13 Restricted Settings fix: 1) Tap Grant Access & tap EagleMira Noti-Vault (if greyed out, go back). 2) Tap Open App Info → ⋮ (top right) → Allow restricted settings. 3) Return to turn Notification Access ON.",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentGold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LiquidGlassButton(
                            onClick = {
                                NotificationAccessIntents.openNotificationListenerSettings(context)
                            },
                            accentColor = glass.accentCyan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grant_listener_access_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.grant_access),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LiquidGlassOutlinedButton(
                            onClick = {
                                NotificationAccessIntents.openAppDetailsForRestrictedSettings(context)
                            },
                            accentColor = glass.accentGold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_app_info_restricted_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null,
                                tint = glass.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open App Info (Allow Restricted Settings)",
                                color = glass.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassStatusBadge(
                            label = if (uiState.isCaptureEnabled) {
                                stringResource(R.string.listener_active)
                            } else {
                                "Capture Paused"
                            },
                            color = if (uiState.isCaptureEnabled) {
                                glass.statusSuccess
                            } else {
                                glass.statusWarning
                            }
                        )
                        GlassStatusBadge(
                            label = "${uiState.totalCount} Stored",
                            color = glass.accentCyan
                        )
                        if (uiState.starredCount > 0) {
                            GlassStatusBadge(
                                label = "${uiState.starredCount} Starred",
                                color = glass.accentGold,
                                icon = Icons.Filled.Star
                            )
                        }
                    }
                }
            }

            // iOS 26 Liquid Glass Search Capsule
            item(key = "search_bar", contentType = "search_bar") {
                LiquidGlassCard(
                    shape = CircleShape,
                    elevated = true,
                    accentBorderColor = if (glass.isDark) null else glass.glassBorderHighlight,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = glass.accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                            BasicTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = glass.textPrimary
                                ),
                                cursorBrush = SolidColor(glass.accentCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_search_input")
                            )
                        }
                        AnimatedVisibility(
                            visible = uiState.searchQuery.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = glass.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Filter Pills (lightweight horizontalScroll avoids nested LazyLayout overhead)
            item(key = "filters", contentType = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VaultFilter.entries.forEach { filter ->
                        LiquidGlassPill(
                            text = filter.label,
                            selected = uiState.activeFilter == filter,
                            leadingIcon = when (filter) {
                                VaultFilter.ALL -> Icons.Filled.NotificationsActive
                                VaultFilter.STARRED -> Icons.Filled.Star
                                VaultFilter.REDACTED -> Icons.Filled.Security
                            },
                            accentColor = when (filter) {
                                VaultFilter.ALL -> glass.accentCyan
                                VaultFilter.STARRED -> glass.accentGold
                                VaultFilter.REDACTED -> glass.accentViolet
                            },
                            onClick = { onSelectFilter(filter) },
                            modifier = Modifier.testTag("filter_pill_${filter.name.lowercase()}")
                        )
                    }

                    if (uiState.selectedPackageFilter != null) {
                        val appLabel = uiState.selectedPackageAppName ?: uiState.selectedPackageFilter
                        LiquidGlassPill(
                            text = "App: $appLabel ✕",
                            selected = true,
                            accentColor = glass.accentIndigo,
                            onClick = onClearPackageFilter
                        )
                    }
                }
            }

            // Empty State or Grouped Paged Feed
            if (uiState.groupedSections.isEmpty()) {
                item(key = "empty_state", contentType = "empty_state") {
                    Spacer(modifier = Modifier.height(64.dp))
                    LiquidGlassCard(
                        elevated = false,
                        accentBorderColor = glass.accentGold.copy(alpha = 0.55f),
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .border(
                                        1.dp,
                                        glass.accentGold.copy(alpha = 0.55f),
                                        RoundedCornerShape(15.dp)
                                    )
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_art),
                                    contentDescription = "EagleMira Noti-Vault Crest",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (uiState.searchQuery.isNotBlank() || uiState.selectedPackageFilter != null) {
                                        "No matching notifications"
                                    } else {
                                        stringResource(R.string.empty_vault_title)
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = glass.textPrimary
                                )
                                GlassStatusBadge(
                                    label = "EagleMira Active Shield",
                                    color = glass.accentGold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (uiState.searchQuery.isNotBlank() || uiState.selectedPackageFilter != null) {
                                "Try clearing your search query or switching filter pills."
                            } else {
                                stringResource(R.string.empty_vault_subtitle)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        LiquidGlassOutlinedButton(
                            onClick = onTriggerTestNotification,
                            accentColor = glass.accentCyan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_test_capture_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = glass.accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.send_test_noti),
                                color = glass.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                uiState.groupedSections.forEach { group ->
                    item(key = "section_${group.label}", contentType = "section_header") {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accentGold,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                        )
                    }
                    items(
                        items = group.items,
                        key = { it.entity.id },
                        contentType = { "notification_card" }
                    ) { feedItem ->
                        val onCardClick = remember(feedItem) {
                            { onSelectNotification(feedItem) }
                        }
                        val onStarClick = remember(feedItem.entity) {
                            { onToggleStar(feedItem.entity) }
                        }
                        NotificationHistoryCard(
                            item = feedItem,
                            maskBody = uiState.maskPreviewsInList,
                            onClick = onCardClick,
                            onToggleStar = onStarClick
                        )
                    }
                }

                if (uiState.hasMoreNotifications) {
                    item(key = "load_more_footer", contentType = "load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassPill(
                                text = "Showing ${uiState.loadedCount} of ${uiState.filteredTotalCount} • Load More",
                                selected = false,
                                accentColor = glass.accentCyan,
                                onClick = onLoadMore
                            )
                        }
                    }
                }
            }
        }
    }

    // Glass Detail Bottom Sheet
    val selectedFeedItem = uiState.selectedNotification
    if (selectedFeedItem != null) {
        val selected = selectedFeedItem.entity
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }
        val lightSheetBorder = remember(glass) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    glass.accentCyan.copy(alpha = 0.42f),
                    Color(0xFFBAE6FD).copy(alpha = 0.55f)
                )
            )
        }
        ModalBottomSheet(
            onDismissRequest = { onSelectNotification(null) },
            sheetState = sheetState,
            shape = sheetShape,
            containerColor = if (glass.isDark) {
                Color(0xFF0A1429).copy(alpha = 0.92f)
            } else {
                Color.Transparent
            },
            scrimColor = if (glass.isDark) {
                BottomSheetDefaults.ScrimColor
            } else {
                Color(0xFF061022).copy(alpha = 0.24f)
            },
            dragHandle = if (glass.isDark) {
                { BottomSheetDefaults.DragHandle() }
            } else {
                null
            },
            contentColor = glass.textPrimary
        ) {
            val sheetBody: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = if (glass.isDark) 0.dp else 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!glass.isDark) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(glass.textSecondary.copy(alpha = 0.34f))
                        )
                    }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppAvatarBadge(
                        packageName = selected.packageName,
                        appName = selected.appName,
                        size = 48.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selected.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.textPrimary
                        )
                        Text(
                            text = selected.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onToggleStar(selected) }) {
                        Icon(
                            imageVector = if (selected.isStarred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Toggle star",
                            tint = if (selected.isStarred) glass.accentGold else glass.textSecondary
                        )
                    }
                }

                LiquidGlassCard(
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selected.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    if (selected.body.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = selected.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = glass.textPrimary.copy(alpha = 0.92f)
                        )
                    }
                    if (selected.subText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Subtext: ${selected.subText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary
                        )
                    }
                }

                if (selected.hasImageAttachment) {
                    if (!selected.privateImagePath.isNullOrBlank()) {
                        LiquidGlassCard(
                            elevated = true,
                            accentBorderColor = glass.accentGold,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = glass.accentGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.photo_attached_badge),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = glass.textPrimary
                                    )
                                    Text(
                                        text = "Stored privately inside EagleMira only (never in Gallery or Drive backups).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LiquidGlassButton(
                                onClick = { viewerNotification = selected },
                                accentColor = glass.accentGold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_private_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.open_fullscreen_photo),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        LiquidGlassCard(
                            elevated = false,
                            accentBorderColor = glass.glassBorderShadow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.photo_unavailable_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassStatusBadge(
                        label = selectedFeedItem.fullDateTimeLabel,
                        color = glass.accentCyan
                    )
                    if (selected.hasImageAttachment) {
                        GlassStatusBadge(
                            label = stringResource(R.string.photo_received_neutral),
                            color = glass.accentGold,
                            icon = Icons.Filled.Image
                        )
                    }
                    if (selected.deviceLabel.isNotBlank()) {
                        GlassStatusBadge(
                            label = selected.deviceLabel,
                            color = glass.accentIndigo
                        )
                    }
                    if (selected.isRedacted) {
                        GlassStatusBadge(
                            label = stringResource(R.string.redacted_badge),
                            color = glass.accentViolet
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassOutlinedButton(
                        onClick = {
                            val combined = buildString {
                                append(selected.title)
                                if (selected.body.isNotBlank()) {
                                    append("\n")
                                    append(selected.body)
                                }
                            }
                            clipboard.setText(AnnotatedString(combined))
                            onShowMessage("Notification text copied to clipboard.")
                        },
                        accentColor = glass.accentCyan,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = glass.accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", color = glass.textPrimary)
                    }

                    LiquidGlassOutlinedButton(
                        onClick = {
                            val launchIntent = context.packageManager
                                .getLaunchIntentForPackage(selected.packageName)
                            if (launchIntent != null) {
                                context.startActivity(launchIntent)
                            } else {
                                onShowMessage("App cannot be launched on this device.")
                            }
                        },
                        accentColor = glass.accentIndigo,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = glass.accentIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open App", color = glass.textPrimary)
                    }

                    IconButton(
                        onClick = { onDeleteNotification(selected) }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete notification",
                            tint = glass.statusDanger
                        )
                    }
                }
                }
            }

            if (glass.isDark) {
                sheetBody()
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidCardBlur(
                            shape = sheetShape,
                            tintColor = Color(0xFFEAF5FF).copy(alpha = 0.38f)
                        )
                        .drawBehind {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.96f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(size.width * 0.12f, 1.2.dp.toPx()),
                                end = Offset(size.width * 0.88f, 1.2.dp.toPx()),
                                strokeWidth = 1.1.dp.toPx()
                            )
                        },
                    shape = sheetShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.1.dp, lightSheetBorder)
                ) {
                    sheetBody()
                }
            }
        }
    }

    val activeViewerTarget = viewerNotification
    if (activeViewerTarget != null) {
        PrivatePhotoViewerDialog(
            appName = activeViewerTarget.appName,
            title = activeViewerTarget.title,
            imagePath = activeViewerTarget.privateImagePath,
            onLoadBitmap = onLoadPrivateBitmap,
            onDeletePhoto = {
                onDeletePrivatePhoto(activeViewerTarget)
                viewerNotification = null
            },
            onClose = { viewerNotification = null }
        )
    }
}

@Composable
private fun NotificationHistoryCard(
    item: NotificationFeedItem,
    maskBody: Boolean,
    onClick: () -> Unit,
    onToggleStar: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val entity = item.entity
    LiquidGlassCard(
        onClick = onClick,
        accentBorderColor = if (entity.isStarred) glass.accentGold else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_card_${entity.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppAvatarBadge(
                packageName = entity.packageName,
                appName = entity.appName,
                size = 44.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val senderTag = entity.senderName
                        .takeIf { it.isNotBlank() && !it.equals("Unknown Sender", ignoreCase = true) && !it.equals(entity.title, ignoreCase = true) }
                    Text(
                        text = if (senderTag != null) "${entity.appName} • $senderTag" else entity.appName,
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accentCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.relativeTimeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary
                    )
                }

                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (entity.body.isNotBlank()) {
                    if (maskBody) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = glass.accentViolet,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.incognito_masked_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = entity.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (entity.isRedacted || entity.hasImageAttachment || entity.deviceLabel.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (entity.hasImageAttachment) {
                            GlassStatusBadge(
                                label = stringResource(R.string.photo_attached_badge),
                                color = glass.accentGold,
                                icon = Icons.Filled.Image
                            )
                        }
                        if (entity.isRedacted) {
                            GlassStatusBadge(
                                label = stringResource(R.string.redacted_badge),
                                color = glass.accentViolet
                            )
                        }
                        if (entity.deviceLabel.isNotBlank()) {
                            GlassStatusBadge(
                                label = entity.deviceLabel,
                                color = glass.accentIndigo
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleStar,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("star_button_${entity.id}")
            ) {
                Icon(
                    imageVector = if (entity.isStarred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (entity.isStarred) "Unstar" else "Star",
                    tint = if (entity.isStarred) glass.accentGold else glass.textSecondary
                )
            }
        }
    }
}
