package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NotificationEntity
import com.example.ui.components.AppAvatarBadge
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.viewmodel.VaultFilter
import com.example.ui.viewmodel.VaultUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultFeedScreen(
    uiState: VaultUiState,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (VaultFilter) -> Unit,
    onClearPackageFilter: () -> Unit,
    onSelectNotification: (NotificationEntity?) -> Unit,
    onToggleStar: (NotificationEntity) -> Unit,
    onDeleteNotification: (NotificationEntity) -> Unit,
    onTriggerTestNotification: () -> Unit,
    onLockVault: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val clipboard = LocalClipboardManager.current

    val groupedNotifications = remember(uiState.filteredNotifications) {
        groupNotificationsByDay(uiState.filteredNotifications)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = bottomContentPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.vault_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.privacySettings.hasPinConfigured) {
                            LiquidGlassCard(
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                onClick = onLockVault,
                                modifier = Modifier.testTag("lock_vault_button")
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Lock Vault",
                                        tint = glass.accentCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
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
                }
            }

            // Live Listener Status / Onboarding Banner
            item(key = "listener_banner") {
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
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = glass.accentCyan,
                                contentColor = Color(0xFF050A18)
                            ),
                            shape = RoundedCornerShape(14.dp),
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
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassStatusBadge(
                            label = if (uiState.privacySettings.isCaptureEnabled) {
                                stringResource(R.string.listener_active)
                            } else {
                                "Capture Paused"
                            },
                            color = if (uiState.privacySettings.isCaptureEnabled) {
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
                                color = glass.accentViolet,
                                icon = Icons.Filled.Star
                            )
                        }
                    }
                }
            }

            // Liquid Search Bar
            item(key = "search_bar") {
                LiquidGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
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

            // Filter Pills
            item(key = "filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(VaultFilter.entries) { filter ->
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
                                VaultFilter.STARRED -> glass.statusWarning
                                VaultFilter.REDACTED -> glass.accentViolet
                            },
                            onClick = { onSelectFilter(filter) },
                            modifier = Modifier.testTag("filter_pill_${filter.name.lowercase()}")
                        )
                    }

                    if (uiState.selectedPackageFilter != null) {
                        item(key = "pkg_filter") {
                            val appLabel = uiState.appSummaries
                                .firstOrNull { it.packageName == uiState.selectedPackageFilter }
                                ?.appName ?: uiState.selectedPackageFilter
                            LiquidGlassPill(
                                text = "App: $appLabel ✕",
                                selected = true,
                                accentColor = glass.accentIndigo,
                                onClick = onClearPackageFilter
                            )
                        }
                    }
                }
            }

            // Empty State or Grouped Feed
            if (groupedNotifications.isEmpty()) {
                item(key = "empty_state") {
                    LiquidGlassCard(
                        elevated = true,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_vault_hero),
                                contentDescription = "Liquid Glass Vault Illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                glass.backdropBase.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )
                        }
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (uiState.searchQuery.isNotBlank() || uiState.selectedPackageFilter != null) {
                                    "No matching notifications"
                                } else {
                                    stringResource(R.string.empty_vault_title)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = glass.textPrimary
                            )
                            Text(
                                text = if (uiState.searchQuery.isNotBlank() || uiState.selectedPackageFilter != null) {
                                    "Try clearing your search query or switching filter pills."
                                } else {
                                    stringResource(R.string.empty_vault_subtitle)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = onTriggerTestNotification,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("empty_test_capture_button")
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
                                    color = glass.textPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                groupedNotifications.forEach { (sectionLabel, items) ->
                    item(key = "section_$sectionLabel") {
                        Text(
                            text = sectionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accentCyan,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                        )
                    }
                    items(items, key = { it.id }) { notification ->
                        NotificationHistoryCard(
                            item = notification,
                            maskBody = uiState.privacySettings.maskPreviewsInList,
                            onClick = { onSelectNotification(notification) },
                            onToggleStar = { onToggleStar(notification) }
                        )
                    }
                }
            }
        }
    }

    // Glass Detail Bottom Sheet
    val selected = uiState.selectedNotification
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSelectNotification(null) },
            sheetState = sheetState,
            containerColor = if (glass.isDark) Color(0xFF0D1733) else Color(0xFFF6FAFF),
            contentColor = glass.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                            tint = if (selected.isStarred) glass.statusWarning else glass.textSecondary
                        )
                    }
                }

                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassStatusBadge(
                        label = formatFullDateTime(selected.postedAt),
                        color = glass.accentCyan
                    )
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }

                    OutlinedButton(
                        onClick = {
                            val launchIntent = context.packageManager
                                .getLaunchIntentForPackage(selected.packageName)
                            if (launchIntent != null) {
                                context.startActivity(launchIntent)
                            } else {
                                onShowMessage("App cannot be launched on this device.")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open App")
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
    }
}

@Composable
private fun NotificationHistoryCard(
    item: NotificationEntity,
    maskBody: Boolean,
    onClick: () -> Unit,
    onToggleStar: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    LiquidGlassCard(
        onClick = onClick,
        accentBorderColor = if (item.isStarred) glass.statusWarning else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppAvatarBadge(
                packageName = item.packageName,
                appName = item.appName,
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
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accentCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(item.postedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary
                    )
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.body.isNotBlank()) {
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
                            text = item.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (item.isRedacted || item.deviceLabel.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (item.isRedacted) {
                            GlassStatusBadge(
                                label = stringResource(R.string.redacted_badge),
                                color = glass.accentViolet
                            )
                        }
                        if (item.deviceLabel.isNotBlank()) {
                            GlassStatusBadge(
                                label = item.deviceLabel,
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
                    .testTag("star_button_${item.id}")
            ) {
                Icon(
                    imageVector = if (item.isStarred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (item.isStarred) "Unstar" else "Star",
                    tint = if (item.isStarred) glass.statusWarning else glass.textSecondary
                )
            }
        }
    }
}

private fun groupNotificationsByDay(
    items: List<NotificationEntity>
): List<Pair<String, List<NotificationEntity>>> {
    if (items.isEmpty()) return emptyList()
    val today = mutableListOf<NotificationEntity>()
    val yesterday = mutableListOf<NotificationEntity>()
    val earlier = mutableListOf<NotificationEntity>()

    val calNow = Calendar.getInstance()
    val calItem = Calendar.getInstance()

    items.forEach { item ->
        calItem.timeInMillis = item.postedAt
        when {
            DateUtils.isToday(item.postedAt) -> today.add(item)
            calNow.get(Calendar.YEAR) == calItem.get(Calendar.YEAR) &&
                calNow.get(Calendar.DAY_OF_YEAR) - calItem.get(Calendar.DAY_OF_YEAR) == 1 -> yesterday.add(item)
            else -> earlier.add(item)
        }
    }

    return buildList {
        if (today.isNotEmpty()) add("Today" to today)
        if (yesterday.isNotEmpty()) add("Yesterday" to yesterday)
        if (earlier.isNotEmpty()) add("Earlier" to earlier)
    }
}

private fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < DateUtils.MINUTE_IN_MILLIS -> "Just now"
        diff < DateUtils.HOUR_IN_MILLIS -> "${diff / DateUtils.MINUTE_IN_MILLIS}m ago"
        DateUtils.isToday(timestamp) -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
        else -> SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
}

private fun formatFullDateTime(timestamp: Long): String {
    return SimpleDateFormat("MMM d, yyyy • HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
}
