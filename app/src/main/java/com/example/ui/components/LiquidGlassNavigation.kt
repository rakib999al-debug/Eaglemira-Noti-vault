package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLiquidGlass
import kotlin.math.roundToInt

data class VaultNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NavCapsuleShape = RoundedCornerShape(36.dp)
private val ActiveTabCapsuleShape = RoundedCornerShape(28.dp)
private val NavRailShape = RoundedCornerShape(32.dp)
private val NavRailItemShape = RoundedCornerShape(22.dp)

/**
 * Authentic iOS 26-inspired Liquid Glass floating pill bottom navigation bar:
 * - Optical glass meniscus refraction over the live Eagle backdrop
 * - Dynamic specular caustic reflections tracking the spring-gliding active capsule
 * - Luminous chromatic rim borders and crisp touch-responsive ripples
 * - Placement & draw-phase only animations (zero Row recompositions during tab glide)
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

    val diagonalReflectionBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.16f else 0.14f),
                Color.Transparent,
                if (glass.isDark) glass.accentGold.copy(alpha = 0.06f) else Color(0xFF7DD3FC).copy(alpha = 0.08f),
                Color.White.copy(alpha = if (glass.isDark) 0.10f else 0.09f)
            )
        )
    }
    val topSpecularBrush = remember(glass) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = if (glass.isDark) 0.72f else 0.96f),
                glass.accentCyan.copy(alpha = if (glass.isDark) 0.44f else 0.34f),
                glass.accentGold.copy(alpha = if (glass.isDark) 0.38f else 0.18f),
                Color.White.copy(alpha = if (glass.isDark) 0.56f else 0.92f),
                Color.Transparent
            )
        )
    }
    val bottomSpecularBrush = remember(glass.isDark) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                if (glass.isDark) Color.White.copy(alpha = 0.20f) else Color(0xFF7DD3FC).copy(alpha = 0.58f),
                Color.Transparent
            )
        )
    }
    val outerBorderBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.58f else 0.96f),
                glass.accentCyan.copy(alpha = if (glass.isDark) 0.34f else 0.38f),
                if (glass.isDark) glass.accentGold.copy(alpha = 0.24f) else Color(0xFFCBD5E1).copy(alpha = 0.48f),
                glass.glassBorderShadow
            )
        )
    }
    val activeCapsuleFillBrush = remember(glass) {
        Brush.verticalGradient(
            colors = if (glass.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.28f),
                    glass.accentCyan.copy(alpha = 0.22f),
                    glass.accentGold.copy(alpha = 0.14f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.26f),
                    Color(0xFFBAE6FD).copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.10f)
                )
            }
        )
    }
    val activeCapsuleBorderBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.68f else 0.96f),
                glass.accentCyan.copy(alpha = if (glass.isDark) 0.52f else 0.48f),
                if (glass.isDark) glass.accentGold.copy(alpha = 0.30f) else Color(0xFF94A3B8).copy(alpha = 0.30f),
                Color.White.copy(alpha = if (glass.isDark) 0.20f else 0.62f)
            )
        )
    }

    val indicatorOffsetState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 340f
        ),
        label = "liquid_glass_pill_index"
    )

    val dockHorizontalPad = when (glass.dockStyle) {
        com.example.data.preferences.DockStyle.FLOATING_CAPSULE -> 14.dp
        com.example.data.preferences.DockStyle.COMPACT_GLASS -> 22.dp
        com.example.data.preferences.DockStyle.EDGE_FROST -> 6.dp
    }
    val dockCorner = when (glass.dockStyle) {
        com.example.data.preferences.DockStyle.FLOATING_CAPSULE -> RoundedCornerShape(36.dp)
        com.example.data.preferences.DockStyle.COMPACT_GLASS -> RoundedCornerShape(30.dp)
        com.example.data.preferences.DockStyle.EDGE_FROST -> RoundedCornerShape(24.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = dockHorizontalPad, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (glass.isDark) 18.dp else 10.dp,
                    shape = dockCorner,
                    ambientColor = if (glass.isDark) Color.Black.copy(alpha = 0.62f) else Color(0xFF0F172A).copy(alpha = 0.10f),
                    spotColor = if (glass.isDark) glass.accentCyan.copy(alpha = 0.30f) else Color(0xFF0284C7).copy(alpha = 0.18f)
                )
                .liquidDockRefraction(
                    shape = dockCorner,
                    tintColor = glass.navBarFill.copy(alpha = glass.dockTransparency)
                )
                .drawBehind {
                    drawRect(brush = diagonalReflectionBrush)

                    // Dynamic specular caustic bloom tracking the animated active pill
                    val itemCount = items.size.coerceAtLeast(1).toFloat()
                    val normCenter = (indicatorOffsetState.value + 0.5f) / itemCount
                    val causticX = (size.width * normCenter).coerceIn(0f, size.width)
                    val causticRadius = (size.width / itemCount) * 0.92f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.accentCyan.copy(alpha = if (glass.isDark) 0.22f else 0.16f),
                                glass.accentGold.copy(alpha = if (glass.isDark) 0.10f else 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(causticX, size.height * 0.5f),
                            radius = causticRadius.coerceAtLeast(1f)
                        ),
                        center = Offset(causticX, size.height * 0.5f),
                        radius = causticRadius.coerceAtLeast(1f)
                    )

                    drawLine(
                        brush = topSpecularBrush,
                        start = Offset(size.width * 0.06f, 1.2.dp.toPx()),
                        end = Offset(size.width * 0.94f, 1.2.dp.toPx()),
                        strokeWidth = 1.3.dp.toPx()
                    )
                    drawLine(
                        brush = bottomSpecularBrush,
                        start = Offset(size.width * 0.16f, size.height - 1.dp.toPx()),
                        end = Offset(size.width * 0.84f, size.height - 1.dp.toPx()),
                        strokeWidth = 0.9.dp.toPx()
                    )
                },
            shape = dockCorner,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, outerBorderBrush)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = 5.dp)
            ) {
                val itemWidth = maxWidth / items.size.coerceAtLeast(1)

                // Placement-only sliding fluid glass capsule (elastic stretch while gliding)
                Box(
                    modifier = Modifier
                        .offset {
                            val itemPx = itemWidth.toPx()
                            IntOffset(x = (indicatorOffsetState.value * itemPx).roundToInt(), y = 0)
                        }
                        .width(itemWidth)
                        .height(54.dp)
                        .padding(horizontal = 2.dp)
                        .graphicsLayer {
                            val travelFrac = kotlin.math.abs(
                                indicatorOffsetState.value - selectedIndex.toFloat()
                            ).coerceIn(0f, 1f)
                            scaleX = 1f + (travelFrac * 0.08f)
                            scaleY = 1f - (travelFrac * 0.04f)
                        }
                        .clip(ActiveTabCapsuleShape)
                        .background(activeCapsuleFillBrush)
                        .drawBehind {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (glass.isDark) 0.55f else 0.95f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(size.width * 0.18f, 1.dp.toPx()),
                                end = Offset(size.width * 0.82f, 1.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        .border(
                            width = 1.05.dp,
                            brush = activeCapsuleBorderBrush,
                            shape = ActiveTabCapsuleShape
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
                                selected -> 1.16f
                                else -> 1.0f
                            },
                            animationSpec = spring(
                                dampingRatio = 0.56f,
                                stiffness = 420f
                            ),
                            label = "nav_icon_scale"
                        )

                        val iconLiftY by animateDpAsState(
                            targetValue = if (selected) (-2).dp else 0.dp,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 400f),
                            label = "nav_icon_lift"
                        )

                        val iconTint by animateColorAsState(
                            targetValue = when {
                                selected && glass.isDark -> Color.White
                                selected && !glass.isDark -> glass.accentCyan
                                else -> glass.textSecondary
                            },
                            animationSpec = tween(durationMillis = 140),
                            label = "nav_tint"
                        )

                        val labelTint by animateColorAsState(
                            targetValue = if (selected) glass.textPrimary else glass.textSecondary,
                            animationSpec = tween(durationMillis = 140),
                            label = "nav_label_tint"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag(item.testTag)
                                .minimumInteractiveComponentSize()
                                .clip(ActiveTabCapsuleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = androidx.compose.material3.ripple(
                                        bounded = true,
                                        color = glass.accentCyan
                                    ),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (!selected) {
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
                                        .size(21.dp)
                                        .graphicsLayer {
                                            translationY = iconLiftY.toPx()
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp)),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = labelTint,
                                    maxLines = 1,
                                    softWrap = false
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
    val railBorderBrush = remember(glass) {
        Brush.verticalGradient(
            colors = listOf(glass.glassBorderHighlight, glass.glassBorderShadow)
        )
    }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .liquidDockRefraction(
                shape = NavRailShape,
                tintColor = glass.navBarFill.copy(alpha = if (glass.isDark) 0.42f else 0.14f)
            ),
        shape = NavRailShape,
        color = Color.Transparent,
        border = BorderStroke(1.15.dp, railBorderBrush)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val pillBg by animateColorAsState(
                    targetValue = if (selected) {
                        if (glass.isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.26f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                    label = "rail_pill"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.14f else 1f,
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
                        .testTag(item.testTag)
                        .minimumInteractiveComponentSize()
                        .clip(NavRailItemShape)
                        .background(pillBg)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    1.dp,
                                    Color.White.copy(alpha = if (glass.isDark) 0.45f else 0.95f),
                                    NavRailItemShape
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!selected) {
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
