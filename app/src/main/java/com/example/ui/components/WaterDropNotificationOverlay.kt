package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.LiveNotificationAlert
import com.example.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Inside-app Water Drop Reveal Notification Animation:
 * 1. Luminous droplet falls smoothly from top center
 * 2. Concentric water ripple expands on impact
 * 3. Ripple morphs into a Liquid Glass surface capsule
 * 4. Notification card & text emerge cleanly (auto-simplified under Battery Saver)
 */
@Composable
fun WaterDropNotificationOverlay(
    alert: LiveNotificationAlert?,
    onOpenAlert: (LiveNotificationAlert) -> Unit,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (alert == null) return

    val glass = LocalLiquidGlass.current
    val entity = alert.entity
    val dropProgress = remember(entity.id, entity.contentHash) { Animatable(0f) }
    val rippleProgress = remember(entity.id, entity.contentHash) { Animatable(0f) }
    val cardMorph = remember(entity.id, entity.contentHash) { Animatable(0f) }
    val textReveal = remember(entity.id, entity.contentHash) { Animatable(0f) }
    val dismissFade = remember(entity.id, entity.contentHash) { Animatable(1f) }
    var dismissedByUser by remember(entity.id, entity.contentHash) { mutableStateOf(false) }

    LaunchedEffect(entity.id, entity.contentHash, alert.simplifiedAnimation) {
        dismissedByUser = false
        dismissFade.snapTo(1f)
        if (alert.simplifiedAnimation) {
            dropProgress.snapTo(1f)
            rippleProgress.snapTo(1f)
            cardMorph.snapTo(0.7f)
            textReveal.snapTo(0f)
            coroutineScope {
                launch { cardMorph.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing)) }
                launch { textReveal.animateTo(1f, tween(durationMillis = 200)) }
            }
        } else {
            dropProgress.snapTo(0f)
            rippleProgress.snapTo(0f)
            cardMorph.snapTo(0f)
            textReveal.snapTo(0f)

            // 1. Droplet falls from top edge to impact point
            dropProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 250, easing = FastOutLinearInEasing)
            )

            // 2-4. Concentric ripple blooms -> morphs into Liquid Glass card -> text reveals
            coroutineScope {
                launch {
                    rippleProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    delay(110L)
                    cardMorph.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                launch {
                    delay(250L)
                    textReveal.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                    )
                }
            }
        }

        delay(3600L)
        if (!dismissedByUser) {
            dismissFade.animateTo(0f, animationSpec = tween(durationMillis = 220))
            onDismiss(entity.id)
        }
    }

    val shape = remember { RoundedCornerShape(26.dp) }
    val cardBorderBrush = remember(glass) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.56f else 0.98f),
                glass.accentCyan.copy(alpha = 0.50f),
                glass.accentGold.copy(alpha = 0.30f),
                glass.glassBorderShadow
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // Droplet & concentric ripple canvas during opening stages
        if (!alert.simplifiedAnimation && (dropProgress.value < 1f || rippleProgress.value < 0.98f)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .graphicsLayer { alpha = dismissFade.value }
            ) {
                val centerX = size.width * 0.5f
                val impactY = size.height * 0.52f

                val dpVal = dropProgress.value
                if (dpVal < 1f) {
                    val dropY = (-8.dp.toPx()) + ((impactY + 8.dp.toPx()) * dpVal)
                    val dropRadius = (5.5f + dpVal * 2.5f).dp.toPx()
                    val tailY = dropY - dropRadius * 2.1f
                    val dropPath = Path().apply {
                        moveTo(centerX, tailY)
                        cubicTo(
                            centerX + dropRadius * 1.1f,
                            dropY - dropRadius * 0.6f,
                            centerX + dropRadius,
                            dropY + dropRadius * 0.4f,
                            centerX,
                            dropY + dropRadius
                        )
                        cubicTo(
                            centerX - dropRadius,
                            dropY + dropRadius * 0.4f,
                            centerX - dropRadius * 1.1f,
                            dropY - dropRadius * 0.6f,
                            centerX,
                            tailY
                        )
                        close()
                    }
                    drawPath(
                        path = dropPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f),
                                glass.accentCyan.copy(alpha = 0.92f)
                            )
                        )
                    )
                }

                val rp = rippleProgress.value
                if (rp > 0f && rp < 1f) {
                    val maxRadius = size.width * 0.44f
                    val ring1R = (10.dp.toPx() + maxRadius * rp)
                    val ring1Alpha = ((1f - rp) * 0.68f).coerceIn(0f, 1f)
                    drawCircle(
                        color = glass.accentCyan.copy(alpha = ring1Alpha),
                        radius = ring1R,
                        center = Offset(centerX, impactY),
                        style = Stroke(width = (2.4f * (1f - rp * 0.6f)).dp.toPx())
                    )

                    val rp2 = ((rp - 0.16f) / 0.84f).coerceIn(0f, 1f)
                    if (rp2 > 0f) {
                        val ring2R = (6.dp.toPx() + maxRadius * 0.78f * rp2)
                        val ring2Alpha = ((1f - rp2) * 0.50f).coerceIn(0f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = ring2Alpha),
                            radius = ring2R,
                            center = Offset(centerX, impactY),
                            style = Stroke(width = (1.6f * (1f - rp2 * 0.5f)).dp.toPx())
                        )
                    }
                }
            }
        }

        // Emerging Liquid Glass Notification Card
        val morph = cardMorph.value
        if (morph > 0.02f) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("water_drop_notification_card")
                    .graphicsLayer {
                        val combinedAlpha = morph.coerceIn(0f, 1f) * dismissFade.value
                        alpha = combinedAlpha
                        scaleX = (0.36f + (0.64f * morph)).coerceIn(0.36f, 1.04f)
                        scaleY = (0.58f + (0.42f * morph)).coerceIn(0.58f, 1.04f)
                        translationY = (1f - morph) * 14f
                    }
                    .shadow(
                        elevation = if (glass.isDark) 16.dp else 10.dp,
                        shape = shape,
                        ambientColor = if (glass.isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFF0F172A).copy(alpha = 0.12f),
                        spotColor = glass.accentCyan.copy(alpha = if (glass.isDark) 0.28f else 0.20f)
                    )
                    .liquidDockRefraction(
                        shape = shape,
                        tintColor = if (glass.isDark) {
                            glass.glassFillElevated.copy(alpha = 0.68f)
                        } else {
                            Color(0xFFEAF5FF).copy(alpha = 0.22f)
                        }
                    )
                    .drawBehind {
                        if (!glass.isDark) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        Color.Transparent,
                                        Color(0xFF7DD3FC).copy(alpha = 0.06f)
                                    )
                                )
                            )
                        }
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (glass.isDark) 0.70f else 0.98f),
                                    glass.accentCyan.copy(alpha = 0.45f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.08f, 1.dp.toPx()),
                            end = Offset(size.width * 0.92f, 1.dp.toPx()),
                            strokeWidth = 1.1.dp.toPx()
                        )
                        if (!glass.isDark) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFF7DD3FC).copy(alpha = 0.50f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(size.width * 0.14f, size.height - 1.dp.toPx()),
                                end = Offset(size.width * 0.86f, size.height - 1.dp.toPx()),
                                strokeWidth = 0.8.dp.toPx()
                            )
                        }
                    }
                    .clickable {
                        dismissedByUser = true
                        onOpenAlert(alert)
                        onDismiss(entity.id)
                    },
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(1.1.dp, cardBorderBrush)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .graphicsLayer {
                            alpha = textReveal.value.coerceIn(0f, 1f)
                            translationY = (1f - textReveal.value) * 8f
                        },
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
                        onClick = {
                            dismissedByUser = true
                            onDismiss(entity.id)
                        },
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
                            contentDescription = "Dismiss notification overlay",
                            tint = glass.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
