package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AppAvatarBadge
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassOutlinedButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.viewmodel.AppsUiState

@Composable
fun AppsScreen(
    uiState: AppsUiState,
    bottomContentPadding: Dp,
    onInspectAppHistory: (String) -> Unit,
    onToggleAppExclusion: (packageName: String, appName: String, currentlyExcluded: Boolean) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val glass = LocalLiquidGlass.current
    val progressBrush = remember(glass.accentCyan, glass.accentGold) {
        Brush.horizontalGradient(
            colors = listOf(glass.accentCyan, glass.accentGold)
        )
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
            item(key = "apps_header", contentType = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.apps_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.apps_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }
            }

            if (uiState.appSummaries.isEmpty() && uiState.excludedWithoutHistory.isEmpty()) {
                item(key = "apps_empty", contentType = "empty") {
                    LiquidGlassCard(
                        elevated = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Apps,
                                contentDescription = null,
                                tint = glass.accentCyan,
                                modifier = Modifier.size(32.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.empty_apps_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.empty_apps_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                items(
                    items = uiState.appSummaries,
                    key = { it.packageName },
                    contentType = { "app_summary" }
                ) { summary ->
                    val isExcluded = uiState.excludedPackageSet.contains(summary.packageName)
                    val ratio = (summary.totalCount.toFloat() / uiState.maxAppCount.toFloat()).coerceIn(0.08f, 1f)

                    LiquidGlassCard(
                        accentBorderColor = if (isExcluded) glass.statusDanger else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_summary_${summary.packageName}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppAvatarBadge(
                                packageName = summary.packageName,
                                appName = summary.appName,
                                size = 46.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = summary.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${summary.totalCount} alerts",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accentCyan
                                    )
                                }
                                Text(
                                    text = summary.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (glass.isDark) glass.innerSheen
                                            else glass.accentCyan.copy(alpha = 0.14f)
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(ratio)
                                            .clip(CircleShape)
                                            .background(progressBrush)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (summary.starredCount > 0) {
                                    GlassStatusBadge(
                                        label = "${summary.starredCount}",
                                        color = glass.accentGold,
                                        icon = Icons.Filled.Star
                                    )
                                }
                                GlassStatusBadge(
                                    label = if (isExcluded) "Excluded" else "Archiving",
                                    color = if (isExcluded) glass.statusDanger else glass.statusSuccess
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val toggleExclusionCallback = remember(summary.packageName, summary.appName, isExcluded) {
                                    {
                                        onToggleAppExclusion(
                                            summary.packageName,
                                            summary.appName,
                                            isExcluded
                                        )
                                    }
                                }
                                val inspectHistoryCallback = remember(summary.packageName) {
                                    { onInspectAppHistory(summary.packageName) }
                                }
                                LiquidGlassPill(
                                    text = if (isExcluded) "Include" else "Exclude",
                                    selected = isExcluded,
                                    leadingIcon = if (isExcluded) {
                                        Icons.Filled.CheckCircleOutline
                                    } else {
                                        Icons.Filled.Block
                                    },
                                    accentColor = if (isExcluded) glass.statusSuccess else glass.statusDanger,
                                    onClick = toggleExclusionCallback
                                )

                                LiquidGlassOutlinedButton(
                                    onClick = inspectHistoryCallback,
                                    accentColor = glass.accentCyan
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FilterList,
                                        contentDescription = null,
                                        tint = glass.accentCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "History",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = glass.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.excludedWithoutHistory.isNotEmpty()) {
                    item(key = "excluded_header", contentType = "header") {
                        Text(
                            text = "Excluded Apps",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.statusDanger,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                        )
                    }
                    items(
                        items = uiState.excludedWithoutHistory,
                        key = { it.packageName },
                        contentType = { "excluded_app" }
                    ) { excluded ->
                        LiquidGlassCard(
                            accentBorderColor = glass.statusDanger,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AppAvatarBadge(
                                        packageName = excluded.packageName,
                                        appName = excluded.appName,
                                        size = 40.dp
                                    )
                                    Column {
                                        Text(
                                            text = excluded.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = glass.textPrimary
                                        )
                                        Text(
                                            text = excluded.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.textSecondary
                                        )
                                    }
                                }
                                val restoreCallback = remember(excluded.packageName, excluded.appName) {
                                    {
                                        onToggleAppExclusion(
                                            excluded.packageName,
                                            excluded.appName,
                                            true
                                        )
                                    }
                                }
                                LiquidGlassPill(
                                    text = "Restore",
                                    selected = true,
                                    accentColor = glass.statusSuccess,
                                    onClick = restoreCallback
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
