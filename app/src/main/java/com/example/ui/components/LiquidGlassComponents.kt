package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.util.AppIconCache
import kotlin.math.abs

private val AvatarFallbackPalettes = listOf(
    Color(0xFF06B6D4) to Color(0xFF3B82F6),
    Color(0xFF8B5CF6) to Color(0xFFEC4899),
    Color(0xFF10B981) to Color(0xFF06B6D4),
    Color(0xFFF59E0B) to Color(0xFFEF4444),
    Color(0xFF6366F1) to Color(0xFF8B5CF6)
)

private val AvatarBadgeShape = RoundedCornerShape(14.dp)
private val AvatarInnerClipShape = RoundedCornerShape(10.dp)

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    elevated: Boolean = false,
    useBackdropBlur: Boolean = true,
    accentBorderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val resolvedShape = shape ?: remember(glass.cardCornerRadiusDp) {
        RoundedCornerShape(glass.cardCornerRadiusDp.dp)
    }

    val interactiveModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.975f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "glass_card_scale"
        )
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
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

    val fill = if (elevated) glass.glassFillElevated else glass.glassFill
    val reflScale = glass.reflectionIntensity.coerceIn(0f, 1.2f)
    val edgeScale = glass.edgeHighlightIntensity.coerceIn(0f, 1.2f)
    val borderBrush = remember(glass, accentBorderColor, edgeScale) {
        Brush.linearGradient(
            colors = listOf(
                accentBorderColor?.copy(alpha = 0.72f) ?: glass.glassBorderHighlight,
                glass.innerSheen.copy(alpha = (if (glass.isDark) 0.24f else 0.72f) * edgeScale.coerceAtMost(1f)),
                accentBorderColor?.copy(alpha = 0.24f) ?: glass.glassBorderShadow
            )
        )
    }
    val innerGradient = remember(glass.isDark, reflScale) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (if (glass.isDark) 0.11f else 0.10f) * reflScale),
                Color.Transparent,
                if (glass.isDark) Color.Black.copy(alpha = 0.12f) else Color(0xFF7DD3FC).copy(alpha = 0.06f * reflScale)
            )
        )
    }
    val topSheenBrush = remember(glass.isDark, edgeScale) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = (if (glass.isDark) 0.34f else 0.94f) * edgeScale.coerceAtMost(1f)),
                Color.Transparent
            )
        )
    }
    val bottomEdgeSheenBrush = remember(glass.isDark, edgeScale) {
        if (glass.isDark) {
            null
        } else {
            Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF38BDF8).copy(alpha = 0.42f * edgeScale.coerceAtMost(1f)),
                    Color.Transparent
                )
            )
        }
    }

    val elevationDp = if (!glass.isDark && elevated) {
        (8f * glass.cardElevationDepth.coerceIn(0.2f, 1.3f)).dp
    } else {
        0.dp
    }

    Surface(
        modifier = modifier
            .then(
                if (elevationDp > 0.dp) {
                    Modifier.shadow(
                        elevation = elevationDp,
                        shape = resolvedShape,
                        ambientColor = Color(0xFF0F172A).copy(alpha = 0.07f),
                        spotColor = Color(0xFF0284C7).copy(alpha = 0.11f)
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (useBackdropBlur) {
                    Modifier.liquidCardBlur(shape = resolvedShape, tintColor = fill)
                } else {
                    Modifier
                        .clip(resolvedShape)
                        .background(fill)
                }
            )
            .then(interactiveModifier),
        shape = resolvedShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .drawBehind {
                    drawRect(brush = innerGradient)
                    drawLine(
                        brush = topSheenBrush,
                        start = Offset(size.width * 0.10f, 1.dp.toPx()),
                        end = Offset(size.width * 0.90f, 1.dp.toPx()),
                        strokeWidth = 0.95.dp.toPx()
                    )
                    if (bottomEdgeSheenBrush != null) {
                        drawLine(
                            brush = bottomEdgeSheenBrush,
                            start = Offset(size.width * 0.16f, size.height - 1.dp.toPx()),
                            end = Offset(size.width * 0.84f, size.height - 1.dp.toPx()),
                            strokeWidth = 0.75.dp.toPx()
                        )
                    }
                }
                .padding(contentPadding),
            content = content
        )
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
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pill_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            activeColor.copy(alpha = if (glass.isDark) 0.28f else 0.16f)
        } else {
            glass.glassFill
        },
        animationSpec = tween(durationMillis = 120),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            activeColor.copy(alpha = if (glass.isDark) 0.86f else 0.78f)
        } else {
            glass.glassBorderHighlight.copy(alpha = if (glass.isDark) 0.55f else 0.90f)
        },
        animationSpec = tween(durationMillis = 120),
        label = "pill_border"
    )
    val contentColor = if (selected) activeColor else glass.textSecondary
    val sheenBrush = remember(glass.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.12f else 0.10f),
                Color.Transparent
            )
        )
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .liquidCardBlur(shape = CircleShape, tintColor = bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .background(sheenBrush)
                .drawBehind {
                    if (!glass.isDark) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.88f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.16f, 1.dp.toPx()),
                            end = Offset(size.width * 0.84f, 1.dp.toPx()),
                            strokeWidth = 0.85.dp.toPx()
                        )
                    }
                }
                .padding(horizontal = 14.dp, vertical = 9.dp),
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

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val resolvedAccent = accentColor ?: glass.accentCyan
    val resolvedContent = contentColor ?: if (glass.isDark) Color(0xFF040914) else Color.White

    if (glass.isDark) {
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            enabled = enabled,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = resolvedAccent,
                contentColor = resolvedContent,
                disabledContainerColor = resolvedAccent.copy(alpha = 0.38f),
                disabledContentColor = resolvedContent.copy(alpha = 0.55f)
            ),
            border = BorderStroke(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.35f)
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = modifier.minimumInteractiveComponentSize(),
            content = content
        )
    } else {
        // Light Mode: polished tinted transparent crystal glass button
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (enabled && isPressed) 0.965f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "glass_primary_btn_scale"
        )
        val buttonShape = remember { RoundedCornerShape(18.dp) }
        val glassTintBrush = remember(resolvedAccent, enabled) {
            val topAlpha = if (enabled) 0.64f else 0.30f
            val bottomAlpha = if (enabled) 0.78f else 0.38f
            Brush.verticalGradient(
                colors = listOf(
                    resolvedAccent.copy(alpha = topAlpha),
                    resolvedAccent.copy(alpha = bottomAlpha)
                )
            )
        }
        val borderBrush = remember(resolvedAccent) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    resolvedAccent.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.58f)
                )
            )
        }

        Surface(
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .minimumInteractiveComponentSize()
                .shadow(
                    elevation = 8.dp,
                    shape = buttonShape,
                    ambientColor = resolvedAccent.copy(alpha = 0.16f),
                    spotColor = resolvedAccent.copy(alpha = 0.24f)
                )
                .liquidCardBlur(shape = buttonShape, tintColor = Color.Transparent)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                ),
            shape = buttonShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderBrush)
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides if (enabled) resolvedContent else resolvedContent.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .background(glassTintBrush)
                        .drawBehind {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.85f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(size.width * 0.10f, 1.dp.toPx()),
                                end = Offset(size.width * 0.90f, 1.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

@Composable
fun LiquidGlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null,
    content: @Composable RowScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glass_outlined_btn_scale"
    )
    val shape = remember { RoundedCornerShape(16.dp) }
    val borderBrush = remember(glass, accentColor) {
        Brush.linearGradient(
            colors = listOf(
                accentColor?.copy(alpha = 0.72f) ?: glass.glassBorderHighlight,
                glass.glassBorderShadow
            )
        )
    }
    val sheenBrush = remember(glass.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.10f else 0.11f),
                Color.Transparent
            )
        )
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.5f
            }
            .minimumInteractiveComponentSize()
            .liquidCardBlur(
                shape = shape,
                tintColor = if (glass.isDark) glass.glassFillElevated else glass.glassFill
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Row(
            modifier = Modifier
                .background(sheenBrush)
                .drawBehind {
                    if (!glass.isDark) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.88f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.12f, 1.dp.toPx()),
                            end = Offset(size.width * 0.88f, 1.dp.toPx()),
                            strokeWidth = 0.9.dp.toPx()
                        )
                    }
                }
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val dialogShape = remember { RoundedCornerShape(30.dp) }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (glass.isDark) {
                LiquidGlassCard(
                    elevated = true,
                    shape = dialogShape,
                    accentBorderColor = glass.glassBorderHighlight,
                    contentPadding = PaddingValues(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .shadow(
                            elevation = 20.dp,
                            shape = dialogShape,
                            ambientColor = Color.Black.copy(alpha = 0.40f),
                            spotColor = glass.accentCyan.copy(alpha = 0.22f)
                        )
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.textPrimary
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    content()
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissButton != null) {
                            dismissButton()
                        }
                        confirmButton()
                    }
                }
            } else {
                // Light Mode: luminous transparent crystal glass slab with crisp readability
                val dialogBorder = remember(glass) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            glass.accentCyan.copy(alpha = 0.42f),
                            Color(0xFFBAE6FD).copy(alpha = 0.65f)
                        )
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = dialogShape,
                            ambientColor = Color(0xFF0F172A).copy(alpha = 0.14f),
                            spotColor = glass.accentCyan.copy(alpha = 0.20f)
                        )
                        .liquidCardBlur(
                            shape = dialogShape,
                            tintColor = Color(0xFFEAF5FF).copy(alpha = 0.36f)
                        ),
                    shape = dialogShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.15.dp, dialogBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .drawBehind {
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.96f),
                                            Color.Transparent
                                        )
                                    ),
                                    start = Offset(size.width * 0.10f, 1.2.dp.toPx()),
                                    end = Offset(size.width * 0.90f, 1.2.dp.toPx()),
                                    strokeWidth = 1.1.dp.toPx()
                                )
                            }
                            .padding(22.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = glass.textPrimary
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        content()
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (dismissButton != null) {
                                dismissButton()
                            }
                            confirmButton()
                        }
                    }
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
    val cachedIcon = remember(packageName) { AppIconCache.get(packageName) }
    val appIconBitmap by produceState<ImageBitmap?>(
        initialValue = cachedIcon,
        key1 = packageName
    ) {
        if (value == null && !AppIconCache.isKnownMissing(packageName)) {
            value = AppIconCache.getOrLoad(context, packageName)
        }
    }

    val backgroundBrush = remember(packageName, appIconBitmap != null, glass.glassFillElevated, glass.glassFill) {
        if (appIconBitmap != null) {
            Brush.linearGradient(listOf(glass.glassFillElevated, glass.glassFill))
        } else {
            val paletteIndex = abs(packageName.hashCode()) % AvatarFallbackPalettes.size
            val (c1, c2) = AvatarFallbackPalettes[paletteIndex]
            Brush.linearGradient(listOf(c1.copy(alpha = 0.85f), c2.copy(alpha = 0.85f)))
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(AvatarBadgeShape)
            .background(backgroundBrush)
            .border(1.dp, glass.glassBorderHighlight.copy(alpha = 0.65f), AvatarBadgeShape),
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
                    .clip(AvatarInnerClipShape)
            )
        } else {
            val initials = remember(appName) {
                appName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifBlank { "?" }
            }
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
    val glass = LocalLiquidGlass.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = if (glass.isDark) 0.18f else 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.50f))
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
