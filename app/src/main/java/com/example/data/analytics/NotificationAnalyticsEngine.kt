package com.example.data.analytics

import androidx.compose.runtime.Immutable
import com.example.data.local.AnalyticsRecordTuple
import com.example.data.local.AppCategoryAssignmentEntity
import com.example.data.local.AppCategoryClassifier
import com.example.data.local.AppCategoryEntity
import com.example.data.local.NotificationMetadataExtractor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AnalyticsTimeRange(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@Immutable
data class AnalyticsTimeBucket(
    val label: String,
    val count: Int
)

@Immutable
data class AnalyticsCategoryBreakdown(
    val categoryId: String,
    val categoryName: String,
    val colorHex: Long,
    val count: Int,
    val shareFraction: Float
)

@Immutable
data class AnalyticsAppRank(
    val packageName: String,
    val appName: String,
    val categoryName: String,
    val count: Int,
    val shareFraction: Float
)

@Immutable
data class AnalyticsSenderRank(
    val packageName: String,
    val appName: String,
    val conversationId: String,
    val senderOrConversationName: String,
    val count: Int
)

@Immutable
data class AnalyticsSnapshot(
    val timeRange: AnalyticsTimeRange = AnalyticsTimeRange.WEEKLY,
    val totalNotifications: Int = 0,
    val starredCount: Int = 0,
    val redactedCount: Int = 0,
    val uniqueAppsCount: Int = 0,
    val uniqueConversationsCount: Int = 0,
    val timeBuckets: List<AnalyticsTimeBucket> = emptyList(),
    val categoryBreakdown: List<AnalyticsCategoryBreakdown> = emptyList(),
    val topApps: List<AnalyticsAppRank> = emptyList(),
    val topSenders: List<AnalyticsSenderRank> = emptyList()
)

object NotificationAnalyticsEngine {

    fun compute(
        records: List<AnalyticsRecordTuple>,
        categories: List<AppCategoryEntity>,
        assignments: List<AppCategoryAssignmentEntity>,
        timeRange: AnalyticsTimeRange,
        nowMs: Long = System.currentTimeMillis()
    ): AnalyticsSnapshot {
        val windowDurationMs = when (timeRange) {
            AnalyticsTimeRange.DAILY -> TimeUnit.HOURS.toMillis(24)
            AnalyticsTimeRange.WEEKLY -> TimeUnit.DAYS.toMillis(7)
            AnalyticsTimeRange.MONTHLY -> TimeUnit.DAYS.toMillis(30)
        }
        val windowStart = nowMs - windowDurationMs
        val filtered = records.filter { it.postedAt in windowStart..nowMs + 60_000L }

        val categoryById = categories.associateBy { it.id }
        val assignmentByPkg = assignments.associateBy { it.packageName }

        val total = filtered.size
        val starred = filtered.count { it.isStarred }
        val redacted = filtered.count { it.isRedacted }
        val uniqueApps = filtered.mapTo(HashSet()) { it.packageName }.size
        val uniqueConvs = filtered
            .mapTo(HashSet()) { "${it.packageName}|${it.conversationId.ifBlank { it.packageName }}" }
            .size

        // Category breakdown
        val catCounts = HashMap<String, Int>()
        filtered.forEach { rec ->
            val catId = assignmentByPkg[rec.packageName]?.categoryId
                ?: AppCategoryClassifier.classifyPackage(rec.packageName, rec.appName)
            catCounts[catId] = (catCounts[catId] ?: 0) + 1
        }
        val breakdown = catCounts.entries
            .sortedByDescending { it.value }
            .map { (catId, count) ->
                val cat = categoryById[catId]
                    ?: AppCategoryClassifier.defaultCategories.firstOrNull { it.id == catId }
                AnalyticsCategoryBreakdown(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Other",
                    colorHex = cat?.colorHex ?: 0xFFF5C451L,
                    count = count,
                    shareFraction = if (total > 0) count.toFloat() / total.toFloat() else 0f
                )
            }

        // Top apps
        val appGroups = filtered.groupBy { it.packageName }
        val topApps = appGroups.entries
            .map { (pkg, list) ->
                val sample = list.first()
                val catId = assignmentByPkg[pkg]?.categoryId
                    ?: AppCategoryClassifier.classifyPackage(pkg, sample.appName)
                val catName = categoryById[catId]?.name ?: "Other"
                AnalyticsAppRank(
                    packageName = pkg,
                    appName = sample.appName,
                    categoryName = catName,
                    count = list.size,
                    shareFraction = if (total > 0) list.size.toFloat() / total.toFloat() else 0f
                )
            }
            .sortedByDescending { it.count }
            .take(8)

        // Top identifiable senders / conversations (exclude Unknown Sender from ranked senders)
        val senderGroups = filtered
            .filter { rec ->
                val label = rec.conversationTitle.ifBlank { rec.senderName }
                label.isNotBlank() &&
                    !label.equals(NotificationMetadataExtractor.UNKNOWN_SENDER_LABEL, ignoreCase = true) &&
                    !rec.conversationId.startsWith("unknown:")
            }
            .groupBy { rec -> "${rec.packageName}|${rec.conversationId}" }

        val topSenders = senderGroups.entries
            .map { (_, list) ->
                val first = list.first()
                AnalyticsSenderRank(
                    packageName = first.packageName,
                    appName = first.appName,
                    conversationId = first.conversationId,
                    senderOrConversationName = first.conversationTitle.ifBlank { first.senderName },
                    count = list.size
                )
            }
            .sortedByDescending { it.count }
            .take(8)

        val timeBuckets = buildTimeBuckets(filtered, timeRange, nowMs)

        return AnalyticsSnapshot(
            timeRange = timeRange,
            totalNotifications = total,
            starredCount = starred,
            redactedCount = redacted,
            uniqueAppsCount = uniqueApps,
            uniqueConversationsCount = uniqueConvs,
            timeBuckets = timeBuckets,
            categoryBreakdown = breakdown,
            topApps = topApps,
            topSenders = topSenders
        )
    }

    private fun buildTimeBuckets(
        records: List<AnalyticsRecordTuple>,
        range: AnalyticsTimeRange,
        nowMs: Long
    ): List<AnalyticsTimeBucket> {
        return when (range) {
            AnalyticsTimeRange.DAILY -> {
                // 6 rolling 4-hour buckets covering the last 24h
                val bucketMs = TimeUnit.HOURS.toMillis(4)
                val fmt = SimpleDateFormat("HH", Locale.getDefault())
                val startMs = nowMs - TimeUnit.HOURS.toMillis(24)
                (0 until 6).map { idx ->
                    val bStart = startMs + idx * bucketMs
                    val bEnd = if (idx == 5) nowMs + 60_000L else bStart + bucketMs
                    val count = records.count { it.postedAt >= bStart && it.postedAt < bEnd }
                    val label = "${fmt.format(Date(bStart))}h"
                    AnalyticsTimeBucket(label = label, count = count)
                }
            }
            AnalyticsTimeRange.WEEKLY -> {
                // 7 calendar days ending today
                val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
                val cal = Calendar.getInstance().apply {
                    timeInMillis = nowMs
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.DAY_OF_YEAR, -6)
                }
                (0 until 7).map { idx ->
                    val dStart = cal.timeInMillis
                    val label = dayFmt.format(Date(dStart))
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    val dEnd = if (idx == 6) nowMs + 60_000L else cal.timeInMillis
                    val count = records.count { it.postedAt >= dStart && it.postedAt < dEnd }
                    AnalyticsTimeBucket(label = label, count = count)
                }
            }
            AnalyticsTimeRange.MONTHLY -> {
                // 6 rolling 5-day buckets covering 30 days
                val bucketMs = TimeUnit.DAYS.toMillis(5)
                val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
                val startMs = nowMs - TimeUnit.DAYS.toMillis(30)
                (0 until 6).map { idx ->
                    val bStart = startMs + idx * bucketMs
                    val bEnd = if (idx == 5) nowMs + 60_000L else bStart + bucketMs
                    val count = records.count { it.postedAt >= bStart && it.postedAt < bEnd }
                    AnalyticsTimeBucket(label = fmt.format(Date(bStart)), count = count)
                }
            }
        }
    }
}
