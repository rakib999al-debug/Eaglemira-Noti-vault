package com.example.ui.overlay

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.ThemeMode
import com.example.service.LiveNotificationAlert
import com.example.ui.components.AppAvatarBadge
import com.example.ui.theme.EagleMiraNotiVaultTheme
import com.example.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.delay

/**
 * Displays an opt-in floating iOS 26 Liquid Glass banner outside EagleMira when
 * Settings.canDrawOverlays(context) is explicitly granted by the user.
 * Never displays private photo thumbnails — image alerts show neutral "Photo received" copy only.
 */
class FloatingLiquidGlassBannerManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var activeView: ComposeView? = null
    private var activeLifecycleOwner: OverlayLifecycleOwner? = null
    private val currentAlertState = mutableStateOf<LiveNotificationAlert?>(null)
    private val currentThemeState = mutableStateOf(ThemeMode.DARK)

    fun showBanner(alert: LiveNotificationAlert, themeMode: ThemeMode) {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (!Settings.canDrawOverlays(context)) return@post
            currentThemeState.value = themeMode
            currentAlertState.value = alert
            if (activeView == null) {
                attachOverlayView()
            }
        }
    }

    fun dismissBanner() {
        mainHandler.post {
            detachOverlayView()
            currentAlertState.value = null
        }
    }

    private fun attachOverlayView() {
        val owner = OverlayLifecycleOwner()
        owner.performCreate()

        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                val alert = currentAlertState.value
                val themeMode = currentThemeState.value
                if (alert != null) {
                    EagleMiraNotiVaultTheme(themeMode = themeMode) {
                        OutsideLiquidGlassBanner(
                            alert = alert,
                            onOpenVault = {
                                dismissBanner()
                                val intent = Intent(context, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    putExtra(EXTRA_NOTIFICATION_ID, alert.entity.id)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            onDismiss = { dismissBanner() }
                        )
                    }
                }
            }
        }

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 18
        }

        val added = runCatching {
            windowManager.addView(composeView, params)
            true
        }.getOrDefault(false)

        if (added) {
            owner.performResume()
            activeView = composeView
            activeLifecycleOwner = owner
        } else {
            owner.performDestroy()
        }
    }

    private fun detachOverlayView() {
        val view = activeView
        val owner = activeLifecycleOwner
        activeView = null
        activeLifecycleOwner = null
        if (view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
        owner?.performDestroy()
    }

    private class OverlayLifecycleOwner :
        SavedStateRegistryOwner,
        ViewModelStoreOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore: ViewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun performCreate() {
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }

        fun performResume() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun performDestroy() {
            if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
            if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
            viewModelStore.clear()
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "extra_open_notification_id"
    }
}

@Composable
private fun OutsideLiquidGlassBanner(
    alert: LiveNotificationAlert,
    onOpenVault: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val entity = alert.entity
    val progress = remember(entity.id, entity.contentHash) { Animatable(0f) }
    var exiting by remember(entity.id, entity.contentHash) { mutableStateOf(false) }

    LaunchedEffect(entity.id, entity.contentHash, alert.simplifiedAnimation) {
        exiting = false
        progress.snapTo(0f)
        if (alert.simplifiedAnimation) {
            progress.animateTo(1f, animationSpec = tween(durationMillis = 160))
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(4000L)
        exiting = true
        progress.animateTo(0f, animationSpec = tween(durationMillis = 220))
        onDismiss()
    }

    val shape = remember { RoundedCornerShape(26.dp) }
    val fillBrush = remember(glass) {
        Brush.verticalGradient(
            colors = if (glass.isDark) {
                listOf(
                    Color(0xFF0E1D3B).copy(alpha = 0.90f),
                    Color(0xFF071124).copy(alpha = 0.92f)
                )
            } else {
                listOf(
                    Color(0xFFF0F8FF).copy(alpha = 0.64f),
                    Color(0xFFE0F0FF).copy(alpha = 0.58f),
                    Color(0xFFD6ECFF).copy(alpha = 0.62f)
                )
            }
        )
    }
    val rimBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.54f else 0.98f),
                glass.accentCyan.copy(alpha = 0.48f),
                glass.accentGold.copy(alpha = 0.28f),
                glass.glassBorderShadow
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .graphicsLayer {
                    val p = progress.value
                    alpha = p.coerceIn(0f, 1f)
                    translationY = (1f - p) * (if (exiting) -40f else -56f)
                    val s = 0.92f + (0.08f * p)
                    scaleX = s
                    scaleY = s
                }
                .shadow(
                    elevation = if (glass.isDark) 18.dp else 12.dp,
                    shape = shape,
                    ambientColor = if (glass.isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF0F172A).copy(alpha = 0.16f),
                    spotColor = glass.accentCyan.copy(alpha = if (glass.isDark) 0.28f else 0.22f)
                )
                .clip(shape)
                .clickable(onClick = onOpenVault),
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.1.dp, rimBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(fillBrush)
                    .drawBehind {
                        if (!glass.isDark) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.18f),
                                        Color.Transparent,
                                        Color(0xFF7DD3FC).copy(alpha = 0.08f)
                                    )
                                )
                            )
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.96f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(size.width * 0.10f, 1.dp.toPx()),
                                end = Offset(size.width * 0.90f, 1.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppAvatarBadge(
                    packageName = entity.packageName,
                    appName = entity.appName,
                    size = 42.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = entity.appName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.accentCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entity.hasImageAttachment) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = stringResource(R.string.photo_received_neutral),
                                tint = glass.accentGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = entity.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (alert.safePreviewText.isNotBlank()) {
                        Text(
                            text = alert.safePreviewText,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (glass.isDark) Color.White.copy(alpha = 0.08f)
                            else Color.Black.copy(alpha = 0.05f)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss floating notification",
                        tint = glass.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
