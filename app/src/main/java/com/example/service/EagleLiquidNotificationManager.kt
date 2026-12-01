package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppNotificationSummary
import com.example.data.local.NotificationDao
import com.example.data.preferences.EagleArtworkStyle
import com.example.data.preferences.EagleCardSize
import com.example.data.preferences.EagleNotificationCardConfig
import com.example.data.preferences.EaglePosition
import com.example.data.preferences.PrivacyPreferences
import com.example.data.preferences.WingGradientDirection
import com.example.ui.components.stackBlurInPlace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class EagleLiquidNotificationManager(
    private val context: Context,
    private val dao: NotificationDao,
    private val preferences: PrivacyPreferences
) {
    companion object {
        const val CHANNEL_ID = "eaglemira_liquid_card"
        const val NOTIFICATION_ID = 7701
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var refreshJob: Job? = null

    fun refreshIfEnabled(debounceMs: Long = 220L) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            syncNowInternal()
        }
    }

    suspend fun syncNow() {
        withContext(Dispatchers.Default) {
            syncNowInternal()
        }
    }

    fun cancelCard() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    private suspend fun syncNowInternal() {
        val settings = preferences.getCurrentSettings()
        val config = settings.eagleNotificationCard
        if (!config.enabled) {
            cancelCard()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            cancelCard()
            return
        }

        ensureChannel()

        val allSummaries = dao.getAppSummariesSnapshot()
        val totalCount = dao.getTotalCountSnapshot()
        val latest = dao.getLatestNotificationSnapshot()

        val chosenSummaries: List<AppNotificationSummary> = if (config.selectedAppPackages.isNotEmpty()) {
            val byPkg = allSummaries.associateBy { it.packageName }
            config.selectedAppPackages.mapNotNull { pkg ->
                byPkg[pkg] ?: AppNotificationSummary(
                    packageName = pkg,
                    appName = resolveAppLabel(pkg),
                    totalCount = 0,
                    starredCount = 0,
                    lastPostedAt = 0L,
                    conversationCount = 0
                )
            }
        } else {
            allSummaries.take(4)
        }

        val maxSlots = when (config.cardSize) {
            EagleCardSize.COMPACT -> 3
            EagleCardSize.STANDARD -> 3
            EagleCardSize.EXPANDED -> 4
        }
        val visibleApps = chosenSummaries.take(maxSlots)

        val layoutRes = when (config.cardSize) {
            EagleCardSize.COMPACT -> R.layout.notification_eagle_liquid_compact
            EagleCardSize.STANDARD -> R.layout.notification_eagle_liquid_standard
            EagleCardSize.EXPANDED -> R.layout.notification_eagle_liquid_expanded
        }

        val remoteViews = RemoteViews(context.packageName, layoutRes)

        val cardHeightPx = when (config.cardSize) {
            EagleCardSize.COMPACT -> 196
            EagleCardSize.STANDARD -> 280
            EagleCardSize.EXPANDED -> 420
        }
        val bgBitmap = renderGlassCardBackground(widthPx = 960, heightPx = cardHeightPx, config = config)
        remoteViews.setImageViewBitmap(R.id.card_bg_bitmap, bgBitmap)

        val eagleBitmap = renderEagleBadgeBitmap(config = config)
        if (config.eaglePosition == EaglePosition.LEFT) {
            remoteViews.setViewVisibility(R.id.eagle_left_slot, View.VISIBLE)
            remoteViews.setViewVisibility(R.id.eagle_right_slot, View.GONE)
            remoteViews.setImageViewBitmap(R.id.eagle_left_slot, eagleBitmap)
        } else {
            remoteViews.setViewVisibility(R.id.eagle_left_slot, View.GONE)
            remoteViews.setViewVisibility(R.id.eagle_right_slot, View.VISIBLE)
            remoteViews.setImageViewBitmap(R.id.eagle_right_slot, eagleBitmap)
        }

        remoteViews.setTextViewText(R.id.card_title, context.getString(R.string.app_name))
        if (config.showCountsAndStats) {
            remoteViews.setViewVisibility(R.id.card_stats_badge, View.VISIBLE)
            remoteViews.setTextViewText(
                R.id.card_stats_badge,
                "$totalCount alerts • ${allSummaries.size} apps"
            )
        } else {
            remoteViews.setViewVisibility(R.id.card_stats_badge, View.GONE)
        }

        val chipIds = listOf(R.id.app_chip_1, R.id.app_chip_2, R.id.app_chip_3, R.id.app_chip_4)
        val iconIds = listOf(R.id.app_icon_1, R.id.app_icon_2, R.id.app_icon_3, R.id.app_icon_4)
        val nameIds = listOf(R.id.app_name_1, R.id.app_name_2, R.id.app_name_3, R.id.app_name_4)
        val countIds = listOf(R.id.app_count_1, R.id.app_count_2, R.id.app_count_3, R.id.app_count_4)

        if (visibleApps.isEmpty()) {
            remoteViews.setViewVisibility(R.id.app_row_container, View.GONE)
            remoteViews.setViewVisibility(R.id.card_empty_hint, View.VISIBLE)
            remoteViews.setTextViewText(
                R.id.card_empty_hint,
                "Listening quietly • Waiting for incoming notifications"
            )
        } else {
            remoteViews.setViewVisibility(R.id.app_row_container, View.VISIBLE)
            remoteViews.setViewVisibility(R.id.card_empty_hint, View.GONE)

            chipIds.forEachIndexed { idx, chipId ->
                if (idx < visibleApps.size) {
                    val summary = visibleApps[idx]
                    remoteViews.setViewVisibility(chipId, View.VISIBLE)
                    remoteViews.setTextViewText(nameIds[idx], summary.appName)
                    if (config.showCountsAndStats) {
                        remoteViews.setViewVisibility(countIds[idx], View.VISIBLE)
                        remoteViews.setTextViewText(countIds[idx], "(${summary.totalCount})")
                    } else {
                        remoteViews.setViewVisibility(countIds[idx], View.GONE)
                    }
                    val appBitmap = loadAppIconBitmap(summary.packageName)
                    if (appBitmap != null) {
                        remoteViews.setImageViewBitmap(iconIds[idx], appBitmap)
                    } else {
                        remoteViews.setImageViewResource(iconIds[idx], R.drawable.ic_stat_eaglemira)
                    }
                } else {
                    if (idx < 3 || config.cardSize == EagleCardSize.EXPANDED) {
                        remoteViews.setViewVisibility(chipId, View.GONE)
                    }
                }
            }
        }

        if (config.cardSize == EagleCardSize.EXPANDED) {
            val footerText = if (config.showPrivatePreview && latest != null && !settings.maskPreviewsInList) {
                val senderOrTitle = latest.conversationTitle.ifBlank { latest.title }
                "${latest.appName} • $senderOrTitle"
            } else {
                "Private local vault • Tap to inspect categories & conversations"
            }
            remoteViews.setTextViewText(R.id.card_footer, footerText)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_eaglemira)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText("$totalCount notifications archived")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(contentPendingIntent)
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Eagle Liquid Notification Card",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ongoing customizable Liquid Glass summary card in your notification shade."
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrElse {
            packageName.substringAfterLast('.').replaceFirstChar { c -> c.uppercase() }
        }
    }

    private fun loadAppIconBitmap(packageName: String): Bitmap? {
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = 48, height = 48, config = Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }

    private fun renderEagleBadgeBitmap(config: EagleNotificationCardConfig): Bitmap {
        val size = 144
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = size / 2f
        val cy = size / 2f

        val primary = config.gradientPrimaryHex.toInt()
        val secondary = config.gradientSecondaryHex.toInt()

        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.49f,
                intArrayOf(
                    withAlpha(primary, 185),
                    withAlpha(secondary, 110),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, size * 0.49f, auraPaint)

        when (config.eagleArtworkStyle) {
            EagleArtworkStyle.CREST_MINIMAL,
            EagleArtworkStyle.BLUE_WING_GLOW -> {
                val drawable = ResourcesCompat.getDrawable(
                    context.resources,
                    R.drawable.ic_eagle_crest_vector,
                    null
                )
                drawable?.setBounds(14, 14, size - 14, size - 14)
                drawable?.draw(canvas)
            }
            EagleArtworkStyle.CLASSIC,
            EagleArtworkStyle.CRYSTAL_PLATINUM -> {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                val raw = BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_art, opts)
                if (raw != null) {
                    val badge = Bitmap.createScaledBitmap(raw, size - 24, size - 24, true)
                    raw.recycle()
                    val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = BitmapShader(badge, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                    }
                    canvas.save()
                    canvas.translate(12f, 12f)
                    val r = (size - 24) / 2f
                    canvas.drawCircle(r, r, r, circlePaint)
                    canvas.restore()
                    badge.recycle()
                }
            }
        }

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(
                    Color.argb(220, 255, 255, 255),
                    withAlpha(primary, 190),
                    Color.argb(140, 245, 196, 81)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, size * 0.42f, rimPaint)
        return out
    }

    private fun renderGlassCardBackground(
        widthPx: Int,
        heightPx: Int,
        config: EagleNotificationCardConfig
    ): Bitmap {
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val corner = 44f
        val rect = RectF(2f, 2f, w - 2f, h - 2f)

        val clipPath = Path().apply {
            addRoundRect(rect, corner, corner, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val primary = config.gradientPrimaryHex.toInt()
        val secondary = config.gradientSecondaryHex.toInt()
        val baseAlpha = (config.glassTransparency.coerceIn(0.12f, 0.55f) * 255f).roundToInt()

        // Deep glass base + blue wing gradient
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = when (config.wingGradientDirection) {
                WingGradientDirection.LEFT_TO_RIGHT -> LinearGradient(
                    0f, 0f, w, h * 0.45f,
                    intArrayOf(
                        blendDarkGlass(primary, alpha = (baseAlpha + 125).coerceAtMost(240)),
                        blendDarkGlass(secondary, alpha = (baseAlpha + 95).coerceAtMost(220)),
                        Color.argb((baseAlpha + 85).coerceAtMost(215), 8, 22, 48)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                WingGradientDirection.RIGHT_TO_LEFT -> LinearGradient(
                    w, 0f, 0f, h * 0.45f,
                    intArrayOf(
                        blendDarkGlass(primary, alpha = (baseAlpha + 125).coerceAtMost(240)),
                        blendDarkGlass(secondary, alpha = (baseAlpha + 95).coerceAtMost(220)),
                        Color.argb((baseAlpha + 85).coerceAtMost(215), 8, 22, 48)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                WingGradientDirection.RADIAL_GLOW -> {
                    val anchorX = if (config.eaglePosition == EaglePosition.LEFT) w * 0.14f else w * 0.86f
                    RadialGradient(
                        anchorX, h * 0.5f, w * 0.85f,
                        intArrayOf(
                            blendDarkGlass(primary, alpha = (baseAlpha + 135).coerceAtMost(242)),
                            blendDarkGlass(secondary, alpha = (baseAlpha + 100).coerceAtMost(225)),
                            Color.argb((baseAlpha + 80).coerceAtMost(210), 6, 17, 38)
                        ),
                        floatArrayOf(0f, 0.48f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            }
        }
        canvas.drawRect(0f, 0f, w, h, basePaint)

        // Subtle wing glow waves from the Eagle side
        val anchorX = if (config.eaglePosition == EaglePosition.LEFT) w * 0.10f else w * 0.90f
        val wingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                anchorX, h * 0.50f, w * 0.58f,
                intArrayOf(
                    withAlpha(primary, 130),
                    withAlpha(secondary, 65),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(anchorX, h * 0.50f, w * 0.58f, wingPaint)

        // Apply optional soft stack blur to wing aurora on a downsampled pass for speed
        val blurRadius = (config.blurIntensity * 8f).roundToInt()
        if (blurRadius >= 2) {
            val smallW = (widthPx / 4).coerceAtLeast(32)
            val smallH = (heightPx / 4).coerceAtLeast(16)
            val down = Bitmap.createScaledBitmap(out, smallW, smallH, true)
            stackBlurInPlace(down, radius = blurRadius.coerceIn(1, 6))
            canvas.drawBitmap(down, Rect(0, 0, smallW, smallH), RectF(0f, 0f, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
            down.recycle()
        }

        // Top specular liquid glass reflection band
        val reflectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h * 0.5f,
                intArrayOf(
                    Color.argb(68, 255, 255, 255),
                    Color.argb(14, 186, 230, 253),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h * 0.55f, reflectionPaint)
        canvas.restore()

        // Luminous glass rim border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(
                    Color.argb(215, 255, 255, 255),
                    withAlpha(primary, 190),
                    Color.argb(145, 245, 196, 81)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)

        return out
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun blendDarkGlass(color: Int, alpha: Int): Int {
        val r = (Color.red(color) * 0.55f + 8f).roundToInt().coerceIn(0, 255)
        val g = (Color.green(color) * 0.55f + 20f).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(color) * 0.72f + 36f).roundToInt().coerceIn(0, 255)
        return Color.argb(alpha.coerceIn(0, 255), r, g, b)
    }
}
