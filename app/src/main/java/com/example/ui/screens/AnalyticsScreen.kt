package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.analytics.AnalyticsCategoryBreakdown
import com.example.data.analytics.AnalyticsSnapshot
import com.example.data.analytics.AnalyticsTimeBucket
import com.example.data.analytics.AnalyticsTimeRange
import com.example.ui.components.AppAvatarBadge
import com.example.ui.components.BrandHeader
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    uiState: AnalyticsSnapshot,
    bottomContentPadding: Dp,
    onSelectTimeRange: (AnalyticsTimeRange) -> Unit,
    onOpenApp: (packageName: String) -> Unit,
    onOpenConversation: (packageName: String, conversationId: String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val glass = LocalLiquidGlass.current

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
            item(key = "stats_brand_header", contentType = "header") {
                BrandHeader(
                    subtitleTag = stringResource(R.string.stats_subtitle)
                )
            }

            item(key = "stats_range_pills", contentType = "range_pills") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnalyticsTimeRange.entries.forEach { range ->
                        LiquidGlassPill(
                            text = range.label,
                            selected = uiState.timeRange == range,
                            leadingIcon = Icons.Filled.Analytics,
                            accentColor = glass.accentCyan,
                            onClick = { onSelectTimeRange(range) },
                            modifier = Modifier.testTag("stats_range_${range.name.lowercase()}")
                        )
                    }
                }
            }

            item(key = "stats_kpi_grid", contentType = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyticsKpiCard(
                            icon = Icons.Filled.NotificationsActive,
                            label = "${uiState.timeRange.label} Total",
                            value = uiState.totalNotifications.toString(),
                            accentColor = glass.accentCyan,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsKpiCard(
                            icon = Icons.Filled.Apps,
                            label = "Active Apps",
                            value = uiState.uniqueAppsCount.toString(),
                            accentColor = glass.accentIndigo,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyticsKpiCard(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            label = "Conversations",
                            value = uiState.uniqueConversationsCount.toString(),
                            accentColor = glass.accentViolet,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsKpiCard(
                            icon = Icons.Filled.Star,
                            label = "Starred / Redacted",
                            value = "${uiState.starredCount} / ${uiState.redactedCount}",
                            accentColor = glass.accentGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (uiState.totalNotifications == 0) {
                item(key = "stats_empty", contentType = "empty") {
                    LiquidGlassCard(
                        accentBorderColor = glass.accentGold.copy(alpha = 0.50f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                tint = glass.accentCyan,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "No ${uiState.timeRange.label.lowercase()} notifications archived yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = "Charts, category shares, and active sender rankings compute automatically from your real local Vault notifications.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                // Category Distribution (Canvas Donut + Legend)
                item(key = "stats_category_donut", contentType = "category_donut") {
                    LiquidGlassCard(
                        elevated = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Category,
                                contentDescription = null,
                                tint = glass.accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Category Distribution",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CategoryDonutChart(
                                breakdown = uiState.categoryBreakdown,
                                total = uiState.totalNotifications,
                                trackColor = glass.innerSheen,
                                textPrimary = glass.textPrimary,
                                textSecondary = glass.textSecondary,
                                modifier = Modifier.size(124.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.categoryBreakdown.take(6).forEach { row ->
                                    val dotColor = Color(row.colorHex)
                                    val pct = (row.shareFraction * 100f).roundToInt()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Text(
                                            text = row.categoryName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${row.count} ($pct%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = glass.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Activity Trend Bar Chart
                if (uiState.timeBuckets.isNotEmpty()) {
                    item(key = "stats_activity_trend", contentType = "activity_trend") {
                        LiquidGlassCard(
                            elevated = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BarChart,
                                        contentDescription = null,
                                        tint = glass.accentGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${uiState.timeRange.label} Activity Trend",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.textPrimary
                                    )
                                }
                                GlassStatusBadge(
                                    label = "Peak ${uiState.timeBuckets.maxOfOrNull { it.count } ?: 0}",
                                    color = glass.accentGold
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))

                            ActivityTrendBarChart(
                                buckets = uiState.timeBuckets,
                                barTopColor = glass.accentCyan,
                                barBottomColor = glass.accentIndigo,
                                trackColor = glass.innerSheen,
                                labelColor = glass.textSecondary,
                                valueColor = glass.textPrimary
                            )
                        }
                    }
                }

                // Most Active Apps
                if (uiState.topApps.isNotEmpty()) {
                    item(key = "stats_top_apps_header", contentType = "section_header") {
                        Text(
                            text = "Most Active Apps",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accentGold,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                    items(
                        items = uiState.topApps,
                        key = { "stat_app_${it.packageName}" },
                        contentType = { "stat_app_row" }
                    ) { rank ->
                        LiquidGlassCard(
                            onClick = { onOpenApp(rank.packageName) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AppAvatarBadge(
                                    packageName = rank.packageName,
                                    appName = rank.appName,
                                    size = 42.dp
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
                                            text = rank.appName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = glass.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${rank.count} (${(rank.shareFraction * 100f).roundToInt()}%)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = glass.accentCyan,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(glass.innerSheen)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(rank.shareFraction.coerceIn(0.06f, 1f))
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(glass.accentCyan, glass.accentIndigo)
                                                    )
                                                )
                                        )
                                    }
                                    Text(
                                        text = "${rank.categoryName} • Tap to view threads",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Most Active Senders / Conversations
                if (uiState.topSenders.isNotEmpty()) {
                    item(key = "stats_top_senders_header", contentType = "section_header") {
                        Text(
                            text = "Most Active Conversations & Senders",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accentCyan,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }
                    items(
                        items = uiState.topSenders,
                        key = { "stat_sender_${it.packageName}_${it.conversationId}" },
                        contentType = { "stat_sender_row" }
                    ) { sender ->
                        LiquidGlassCard(
                            onClick = { onOpenConversation(sender.packageName, sender.conversationId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AppAvatarBadge(
                                    packageName = sender.packageName,
                                    appName = sender.appName,
                                    size = 38.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sender.senderOrConversationName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = glass.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sender.appName} • Open archived thread",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                GlassStatusBadge(
                                    label = "${sender.count}",
                                    color = glass.accentGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    LiquidGlassCard(
        elevated = true,
        accentBorderColor = accentColor.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = glass.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = glass.textPrimary
        )
    }
}

@Composable
private fun CategoryDonutChart(
    breakdown: List<AnalyticsCategoryBreakdown>,
    total: Int,
    trackColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier
) {
    val segments = remember(breakdown) {
        breakdown.map { Color(it.colorHex) to it.shareFraction }
    }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val strokePx = 18.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            var startAngle = -90f
            val gapDegrees = if (segments.size > 1) 4f else 0f
            segments.forEach { (color, fraction) ->
                val rawSweep = (fraction * 360f)
                val sweep = (rawSweep - gapDegrees).coerceAtLeast(2f)
                if (rawSweep > 0f) {
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    startAngle += rawSweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = total.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            Text(
                text = "Alerts",
                style = MaterialTheme.typography.labelSmall,
                color = textSecondary
            )
        }
    }
}

@Composable
private fun ActivityTrendBarChart(
    buckets: List<AnalyticsTimeBucket>,
    barTopColor: Color,
    barBottomColor: Color,
    trackColor: Color,
    labelColor: Color,
    valueColor: Color
) {
    val maxVal = remember(buckets) { (buckets.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEach { bucket ->
                val fraction = (bucket.count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = bucket.count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bucket.count > 0) valueColor else labelColor,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val barWidth = (size.width * 0.56f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                        val left = (size.width - barWidth) / 2f
                        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = radius
                        )

                        val barHeight = if (bucket.count == 0) {
                            3.dp.toPx()
                        } else {
                            (size.height * fraction).coerceAtLeast(8.dp.toPx())
                        }
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(barTopColor, barBottomColor)),
                            topLeft = Offset(left, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = radius
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            buckets.forEach { bucket ->
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
