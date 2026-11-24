package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Stable
class LiquidBackdropState(
    val backdropLayer: GraphicsLayer
) {
    var sourcePositionInRoot by mutableStateOf(Offset.Zero)
}

val LocalLiquidBackdropState = staticCompositionLocalOf<LiquidBackdropState?> { null }

/**
 * Applies native Android 12+ (API 31+) RenderEffect Gaussian blur directly to a composable's
 * graphics layer, with a graceful no-op fallback on older Android versions.
 */
fun Modifier.android12Blur(radius: Dp): Modifier = composed {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp) {
        val radiusPx = with(LocalDensity.current) { radius.toPx() }
        this.graphicsLayer {
            renderEffect = AndroidRenderEffect
                .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else {
        this
    }
}

/**
 * Custom iOS-inspired Liquid Glass backdrop blur modifier for Android 12+ (API 31+) with
 * automatic translucent frosted fallback on older Android APIs.
 *
 * On Android 12/13+, samples the live recorded backdrop GraphicsLayer behind the element,
 * translates to the exact overlay coordinates, and applies hardware-accelerated
 * RenderEffect.createBlurEffect before compositing frosted glass tint and highlights.
 */
fun Modifier.liquidBackdropBlur(
    shape: Shape = RoundedCornerShape(26.dp),
    blurRadius: Dp = 24.dp,
    tintAlpha: Float? = null,
    elevated: Boolean = false
): Modifier = composed {
    val glass = LocalLiquidGlass.current
    val backdropState = LocalLiquidBackdropState.current
    val effectiveTintColor = if (elevated) glass.glassFillElevated else glass.glassFill
    val resolvedTint = tintAlpha?.let { effectiveTintColor.copy(alpha = it) } ?: effectiveTintColor

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropState != null) {
        val radiusPx = with(LocalDensity.current) { blurRadius.toPx() }
        val blurredSliceLayer = rememberGraphicsLayer()
        var overlayPosition by remember { mutableStateOf(Offset.Zero) }

        val blurEffect = remember(radiusPx) {
            AndroidRenderEffect
                .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.MIRROR)
                .asComposeRenderEffect()
        }

        this
            .clip(shape)
            .onGloballyPositioned { coords ->
                overlayPosition = coords.positionInRoot()
            }
            .drawBehind {
                val sourceLayer = backdropState.backdropLayer
                if (sourceLayer.size.width > 0 && sourceLayer.size.height > 0) {
                    val dx = backdropState.sourcePositionInRoot.x - overlayPosition.x
                    val dy = backdropState.sourcePositionInRoot.y - overlayPosition.y
                    blurredSliceLayer.renderEffect = blurEffect
                    blurredSliceLayer.record {
                        translate(left = dx, top = dy) {
                            drawLayer(sourceLayer)
                        }
                    }
                    drawLayer(blurredSliceLayer)
                }
                drawRect(color = resolvedTint)
            }
    } else {
        this
            .clip(shape)
            .background(resolvedTint)
    }
}

/**
 * Marks a scrollable container or root viewport as the live backdrop blur source so the
 * floating navigation capsule and translucent glass elements refract content behind them.
 */
fun Modifier.liquidBlurSource(): Modifier = composed {
    val backdropState = LocalLiquidBackdropState.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropState != null) {
        this
            .onGloballyPositioned { coords ->
                backdropState.sourcePositionInRoot = coords.positionInRoot()
            }
            .drawWithContent {
                backdropState.backdropLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(backdropState.backdropLayer)
            }
    } else {
        this
    }
}

@Composable
fun LiquidAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val backdropLayer = rememberGraphicsLayer()
    val backdropState = remember(backdropLayer) { LiquidBackdropState(backdropLayer) }

    val infiniteTransition = rememberInfiniteTransition(label = "liquid_aurora")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    CompositionLocalProvider(LocalLiquidBackdropState provides backdropState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(glass.backdropBase, glass.backdropDeep, glass.backdropBase)
                    )
                )
        ) {
            // Atmospheric drifting light caustics diffused by Android 12+ RenderEffect blur
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .android12Blur(42.dp)
            ) {
                val w = size.width
                val h = size.height

                val orb1Center = Offset(
                    x = w * (0.20f + 0.14f * cos(phase)),
                    y = h * (0.16f + 0.08f * sin(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.orbCyan, Color.Transparent),
                        center = orb1Center,
                        radius = w * 0.72f
                    ),
                    center = orb1Center,
                    radius = w * 0.72f
                )

                val orb2Center = Offset(
                    x = w * (0.82f + 0.10f * sin(phase + 1.4f)),
                    y = h * (0.44f + 0.12f * cos(phase + 0.8f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.orbIndigo, Color.Transparent),
                        center = orb2Center,
                        radius = w * 0.68f
                    ),
                    center = orb2Center,
                    radius = w * 0.68f
                )

                val orb3Center = Offset(
                    x = w * (0.36f + 0.15f * sin(phase * 0.7f + 2.6f)),
                    y = h * (0.86f + 0.07f * cos(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.orbViolet, Color.Transparent),
                        center = orb3Center,
                        radius = w * 0.65f
                    ),
                    center = orb3Center,
                    radius = w * 0.65f
                )
            }

            content()
        }
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    elevated: Boolean = false,
    useBackdropBlur: Boolean = false,
    accentBorderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_scale"
    )

    val fill = if (elevated) glass.glassFillElevated else glass.glassFill
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentBorderColor?.copy(alpha = 0.65f) ?: glass.glassBorderHighlight,
            glass.innerSheen,
            accentBorderColor?.copy(alpha = 0.22f) ?: glass.glassBorderShadow
        )
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (useBackdropBlur) {
                    Modifier.liquidBackdropBlur(shape = shape, blurRadius = 22.dp, elevated = elevated)
                } else {
                    Modifier.clip(shape)
                }
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            }
                        )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = if (useBackdropBlur) Color.Transparent else fill,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 0.dp,
        shadowElevation = if (glass.isDark || useBackdropBlur) 0.dp else 6.dp
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        glass.innerSheen,
                        Color.Transparent,
                        if (glass.isDark) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
                    )
                )
            )
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun LiquidGlassPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color? = null
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val activeColor = accentColor ?: glass.accentCyan
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pill_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            activeColor.copy(alpha = if (glass.isDark) 0.24f else 0.18f)
        } else {
            glass.glassFill
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) activeColor.copy(alpha = 0.80f) else glass.glassBorderHighlight.copy(alpha = 0.45f),
        animationSpec = spring(),
        label = "pill_border"
    )
    val contentColor = if (selected) activeColor else glass.textSecondary

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) glass.textPrimary else glass.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class VaultNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Floating iOS-inspired Liquid Glass bottom navigation capsule with real Android 12+ RenderEffect
 * backdrop blur, diagonal specular edge reflection, ambient glow, sliding spring pill indicator,
 * and icon bounce.
 */
@Composable
fun LiquidGlassBottomBar(
    items: List<VaultNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val capsuleShape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        // Subtle floating ambient glow underneath the glass capsule
        Box(
            modifier = Modifier
                .matchParentSize()
                .shadow(
                    elevation = if (glass.isDark) 22.dp else 14.dp,
                    shape = capsuleShape,
                    ambientColor = glass.accentCyan.copy(alpha = 0.35f),
                    spotColor = glass.accentIndigo.copy(alpha = 0.40f)
                )
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .liquidBackdropBlur(
                    shape = capsuleShape,
                    blurRadius = 28.dp,
                    tintAlpha = if (glass.isDark) 0.56f else 0.70f,
                    elevated = true
                )
                .drawBehind {
                    // Top horizontal glass reflection highlight
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (glass.isDark) 0.48f else 0.92f),
                                glass.accentCyan.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.12f, 1.dp.toPx()),
                        end = Offset(size.width * 0.88f, 1.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )
                },
            shape = capsuleShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (glass.isDark) 0.38f else 0.95f),
                        glass.accentCyan.copy(alpha = 0.28f),
                        glass.glassBorderShadow
                    )
                )
            )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val itemWidth = maxWidth / items.size.coerceAtLeast(1)
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = 340f
                    ),
                    label = "floating_capsule_pill_offset"
                )

                // Sliding Liquid Glass Active Pill Indicator
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .height(54.dp)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    glass.accentCyan.copy(alpha = if (glass.isDark) 0.28f else 0.22f),
                                    glass.accentIndigo.copy(alpha = if (glass.isDark) 0.18f else 0.14f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (glass.isDark) 0.40f else 0.88f),
                                    glass.accentCyan.copy(alpha = 0.48f)
                                )
                            ),
                            shape = RoundedCornerShape(26.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val selected = currentRoute == item.route
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.86f
                                selected -> 1.14f
                                else -> 1.0f
                            },
                            animationSpec = spring(
                                dampingRatio = 0.55f,
                                stiffness = 420f
                            ),
                            label = "nav_icon_scale"
                        )

                        val iconTint by animateColorAsState(
                            targetValue = if (selected) glass.accentCyan else glass.textSecondary,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
                            label = "nav_tint"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        if (!selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelect(item.route)
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) glass.textPrimary else glass.textSecondary,
                                    maxLines = 1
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
fun LiquidGlassNavigationRail(
    items: List<VaultNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val railShape = RoundedCornerShape(30.dp)

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .liquidBackdropBlur(
                shape = railShape,
                blurRadius = 26.dp,
                tintAlpha = if (glass.isDark) 0.56f else 0.72f,
                elevated = true
            ),
        shape = railShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.verticalGradient(
                colors = listOf(glass.glassBorderHighlight, glass.glassBorderShadow)
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val pillBg by animateColorAsState(
                    targetValue = if (selected) glass.accentCyan.copy(alpha = 0.24f) else Color.Transparent,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                    label = "rail_pill"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
                    label = "rail_icon_scale"
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) glass.accentCyan else glass.textSecondary,
                    animationSpec = spring(),
                    label = "rail_tint"
                )
                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(pillBg)
                        .clickable {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item.route)
                            }
                        }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) glass.textPrimary else glass.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun AppAvatarBadge(
    packageName: String,
    appName: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val appIconBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = packageName
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val drawable: Drawable = context.packageManager.getApplicationIcon(packageName)
                drawable.toBitmap(width = 96, height = 96).asImageBitmap()
            }.getOrNull()
        }
    }

    val shape = RoundedCornerShape(14.dp)
    val fallbackColors = listOf(
        Color(0xFF06B6D4) to Color(0xFF3B82F6),
        Color(0xFF8B5CF6) to Color(0xFFEC4899),
        Color(0xFF10B981) to Color(0xFF06B6D4),
        Color(0xFFF59E0B) to Color(0xFFEF4444),
        Color(0xFF6366F1) to Color(0xFF8B5CF6)
    )
    val paletteIndex = abs(packageName.hashCode()) % fallbackColors.size
    val (c1, c2) = fallbackColors[paletteIndex]

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (appIconBitmap != null) {
                    Brush.linearGradient(listOf(glass.glassFillElevated, glass.glassFill))
                } else {
                    Brush.linearGradient(listOf(c1.copy(alpha = 0.85f), c2.copy(alpha = 0.85f)))
                }
            )
            .border(1.dp, glass.glassBorderHighlight.copy(alpha = 0.65f), shape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = appIconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = appName,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            val initials = appName
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "?" }
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun GlassStatusBadge(
    label: String,
    color: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Spacer(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
