package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader as AndroidShader
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.EagleArtworkStyle
import com.example.data.preferences.WallpaperPreset
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Stable
class LiquidBackdropState {
    var blurredBackdropBitmap by mutableStateOf<ImageBitmap?>(null)
    var rootOriginInWindow by mutableStateOf(Offset.Zero)
    var viewportWidthPx by mutableStateOf(0)
    var viewportHeightPx by mutableStateOf(0)
}

val LocalLiquidBackdropState = staticCompositionLocalOf<LiquidBackdropState?> { null }

/**
 * High-speed frosted backdrop blur for Layer 3 cards, panels, search bars, and dialogs.
 * Samples the pre-blurred downsampled Eagle ImageBitmap via a single hardware-accelerated
 * textured quad blit (drawImage), completely avoiding expensive per-frame RenderEffect
 * shaders and full-screen GraphicsLayer re-recordings on mid-range GPUs.
 */
fun Modifier.liquidCardBlur(
    shape: Shape = RoundedCornerShape(26.dp),
    tintColor: Color
): Modifier = composed {
    val backdropState = LocalLiquidBackdropState.current
    val glass = LocalLiquidGlass.current
    if (backdropState != null) {
        val cardOrigin = remember { mutableStateOf(Offset.Zero) }
        this
            .clip(shape)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                val prev = cardOrigin.value
                if (abs(pos.x - prev.x) >= 1f || abs(pos.y - prev.y) >= 1f) {
                    cardOrigin.value = pos
                }
            }
            .drawBehind {
                val bmp = backdropState.blurredBackdropBitmap
                val vw = backdropState.viewportWidthPx.toFloat()
                val vh = backdropState.viewportHeightPx.toFloat()
                if (bmp != null && vw > 0f && vh > 0f && size.width > 0f && size.height > 0f) {
                    val cardX = cardOrigin.value.x - backdropState.rootOriginInWindow.x
                    val cardY = cardOrigin.value.y - backdropState.rootOriginInWindow.y
                    val visLeft = cardX.coerceIn(0f, vw)
                    val visRight = (cardX + size.width).coerceIn(0f, vw)
                    val visTop = cardY.coerceIn(0f, vh)
                    val visBottom = (cardY + size.height).coerceIn(0f, vh)

                    if (visRight > visLeft && visBottom > visTop) {
                        val scaleX = bmp.width.toFloat() / vw
                        val scaleY = bmp.height.toFloat() / vh
                        val baseSrcX = visLeft * scaleX
                        val baseSrcY = visTop * scaleY
                        val baseSrcW = (visRight - visLeft) * scaleX
                        val baseSrcH = (visBottom - visTop) * scaleY

                        val zoomFactorX = if (glass.isDark) 0f else 0.022f
                        val zoomFactorY = if (glass.isDark) 0f else 0.032f
                        val insetX = baseSrcW * zoomFactorX
                        val insetY = baseSrcH * zoomFactorY
                        val srcX = (baseSrcX + insetX).toInt().coerceIn(0, bmp.width - 1)
                        val srcY = (baseSrcY + insetY).toInt().coerceIn(0, bmp.height - 1)
                        val srcW = (baseSrcW - insetX * 2f).roundToInt().coerceIn(1, bmp.width - srcX)
                        val srcH = (baseSrcH - insetY * 2f).roundToInt().coerceIn(1, bmp.height - srcY)
                        val dstX = (visLeft - cardX).roundToInt()
                        val dstY = (visTop - cardY).roundToInt()
                        val dstW = (visRight - visLeft).roundToInt().coerceAtLeast(1)
                        val dstH = (visBottom - visTop).roundToInt().coerceAtLeast(1)

                        drawImage(
                            image = bmp,
                            srcOffset = IntOffset(srcX, srcY),
                            srcSize = IntSize(srcW, srcH),
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize(dstW, dstH)
                        )
                    }
                }
                drawRect(color = tintColor)
                if (!glass.isDark && glass.reflectionIntensity > 0.05f) {
                    val refl = glass.reflectionIntensity
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.14f * refl),
                                Color.Transparent,
                                Color(0xFF7DD3FC).copy(alpha = 0.06f * refl),
                                Color.White.copy(alpha = 0.08f * refl)
                            )
                        )
                    )
                }
            }
    } else {
        this
            .clip(shape)
            .background(tintColor)
    }
}

fun Modifier.liquidBackdropBlur(
    shape: Shape = RoundedCornerShape(36.dp),
    @Suppress("UNUSED_PARAMETER") blurRadius: Dp = 28.dp,
    tintAlpha: Float? = null,
    elevated: Boolean = true
): Modifier = composed {
    val glass = LocalLiquidGlass.current
    val effectiveTintColor = if (elevated) glass.navBarFill else glass.glassFill
    val resolvedTint = tintAlpha?.let { effectiveTintColor.copy(alpha = it) } ?: effectiveTintColor
    liquidCardBlur(shape = shape, tintColor = resolvedTint)
}

fun Modifier.liquidDockRefraction(
    shape: Shape = RoundedCornerShape(36.dp),
    tintColor: Color
): Modifier = composed {
    val backdropState = LocalLiquidBackdropState.current
    val glass = LocalLiquidGlass.current
    if (backdropState != null) {
        val dockOrigin = remember { mutableStateOf(Offset.Zero) }
        this
            .clip(shape)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                val prev = dockOrigin.value
                if (abs(pos.x - prev.x) >= 1f || abs(pos.y - prev.y) >= 1f) {
                    dockOrigin.value = pos
                }
            }
            .drawBehind {
                val bmp = backdropState.blurredBackdropBitmap
                val vw = backdropState.viewportWidthPx.toFloat()
                val vh = backdropState.viewportHeightPx.toFloat()
                if (bmp != null && vw > 0f && vh > 0f && size.width > 0f && size.height > 0f) {
                    val cardX = dockOrigin.value.x - backdropState.rootOriginInWindow.x
                    val cardY = dockOrigin.value.y - backdropState.rootOriginInWindow.y
                    val visLeft = cardX.coerceIn(0f, vw)
                    val visRight = (cardX + size.width).coerceIn(0f, vw)
                    val visTop = cardY.coerceIn(0f, vh)
                    val visBottom = (cardY + size.height).coerceIn(0f, vh)

                    if (visRight > visLeft && visBottom > visTop) {
                        val scaleX = bmp.width.toFloat() / vw
                        val scaleY = bmp.height.toFloat() / vh
                        val baseSrcX = (visLeft * scaleX)
                        val baseSrcY = (visTop * scaleY)
                        val baseSrcW = (visRight - visLeft) * scaleX
                        val baseSrcH = (visBottom - visTop) * scaleY

                        val zoomInsetX = baseSrcW * 0.045f
                        val zoomInsetY = baseSrcH * 0.08f
                        val srcX = (baseSrcX + zoomInsetX).toInt().coerceIn(0, bmp.width - 1)
                        val srcY = (baseSrcY + zoomInsetY).toInt().coerceIn(0, bmp.height - 1)
                        val srcW = (baseSrcW - zoomInsetX * 2f).roundToInt().coerceIn(1, bmp.width - srcX)
                        val srcH = (baseSrcH - zoomInsetY * 2f).roundToInt().coerceIn(1, bmp.height - srcY)

                        val dstX = (visLeft - cardX).roundToInt()
                        val dstY = (visTop - cardY).roundToInt()
                        val dstW = (visRight - visLeft).roundToInt().coerceAtLeast(1)
                        val dstH = (visBottom - visTop).roundToInt().coerceAtLeast(1)

                        drawImage(
                            image = bmp,
                            srcOffset = IntOffset(srcX, srcY),
                            srcSize = IntSize(srcW, srcH),
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize(dstW, dstH)
                        )

                        val rimH = 5.dp.toPx().roundToInt().coerceIn(1, dstH / 4)
                        val topRimSrcY = (baseSrcY - 3f * scaleY).toInt().coerceIn(0, bmp.height - 1)
                        val topRimSrcH = (rimH * scaleY).roundToInt().coerceIn(1, bmp.height - topRimSrcY)
                        drawImage(
                            image = bmp,
                            srcOffset = IntOffset(srcX, topRimSrcY),
                            srcSize = IntSize(srcW, topRimSrcH),
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize(dstW, rimH),
                            alpha = if (glass.isDark) 0.52f else 0.64f
                        )

                        val botRimSrcY = (baseSrcY + baseSrcH - 2f * scaleY).toInt().coerceIn(0, bmp.height - 1)
                        val botRimSrcH = (rimH * scaleY).roundToInt().coerceIn(1, bmp.height - botRimSrcY)
                        drawImage(
                            image = bmp,
                            srcOffset = IntOffset(srcX, botRimSrcY),
                            srcSize = IntSize(srcW, botRimSrcH),
                            dstOffset = IntOffset(dstX, (dstY + dstH - rimH).coerceAtLeast(0)),
                            dstSize = IntSize(dstW, rimH),
                            alpha = if (glass.isDark) 0.44f else 0.54f
                        )
                    }
                }
                drawRect(color = tintColor)
                val refl = glass.reflectionIntensity
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (glass.isDark) 0.14f else 0.16f) * refl),
                            Color.Transparent,
                            glass.accentCyan.copy(alpha = (if (glass.isDark) 0.06f else 0.08f) * refl)
                        )
                    )
                )
            }
    } else {
        this
            .clip(shape)
            .background(tintColor)
    }
}

@Composable
fun LiquidEagleBackground(
    modifier: Modifier = Modifier,
    floatingOverlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val backdropState = remember { LiquidBackdropState() }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val customWallpaperBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = glass.wallpaperPreset,
        key2 = glass.customWallpaperPath
    ) {
        value = if (glass.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO && !glass.customWallpaperPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                loadCustomWallpaperImageBitmap(glass.customWallpaperPath)
            }
        } else {
            null
        }
    }

    LaunchedEffect(
        viewportSize,
        glass.isDark,
        glass.blurIntensity,
        glass.wallpaperPreset,
        glass.customWallpaperPath,
        glass.eagleArtworkStyle,
        glass.gradientStartColor,
        glass.gradientEndColor
    ) {
        if (viewportSize.width > 0 && viewportSize.height > 0) {
            backdropState.viewportWidthPx = viewportSize.width
            backdropState.viewportHeightPx = viewportSize.height
            val baked = withContext(Dispatchers.Default) {
                buildBlurredBackdropBitmap(
                    context = context,
                    viewportWidth = viewportSize.width,
                    viewportHeight = viewportSize.height,
                    glass = glass
                )
            }
            if (baked != null) {
                backdropState.blurredBackdropBitmap = baked
            }
        }
    }

    val backdropBrush = remember(
        glass.backdropBase,
        glass.backdropDeep,
        glass.wallpaperPreset,
        glass.gradientStartColor,
        glass.gradientEndColor,
        glass.isDark
    ) {
        when (glass.wallpaperPreset) {
            WallpaperPreset.OCEAN_GLASS -> Brush.verticalGradient(
                colors = if (glass.isDark) {
                    listOf(Color(0xFF031026), glass.gradientStartColor.copy(alpha = 0.55f), Color(0xFF041430))
                } else {
                    listOf(Color(0xFFD6EEFF), Color(0xFFB3DEFE), Color(0xFFE0F2FE))
                }
            )
            WallpaperPreset.SILVER_SKY -> Brush.verticalGradient(
                colors = if (glass.isDark) {
                    listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF0F172A))
                } else {
                    listOf(Color(0xFFF1F5F9), Color(0xFFDBEAFE), Color(0xFFE2E8F0))
                }
            )
            WallpaperPreset.MIDNIGHT_AURORA -> Brush.verticalGradient(
                colors = if (glass.isDark) {
                    listOf(Color(0xFF04091B), Color(0xFF13224A), Color(0xFF061B2E))
                } else {
                    listOf(Color(0xFFE0E7FF), Color(0xFFCFFAFE), Color(0xFFE0F2FE))
                }
            )
            else -> Brush.verticalGradient(
                colors = listOf(glass.backdropBase, glass.backdropDeep, glass.backdropBase)
            )
        }
    }

    val atmosphericBrush = remember(glass.isDark) {
        if (glass.isDark) {
            Brush.verticalGradient(
                0.0f to Color(0xFF020612).copy(alpha = 0.62f),
                0.28f to Color(0xFF040A1A).copy(alpha = 0.16f),
                0.58f to Color.Transparent,
                0.84f to Color(0xFF030816).copy(alpha = 0.42f),
                1.0f to Color(0xFF02050F).copy(alpha = 0.78f)
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color(0xFFEAF3FE).copy(alpha = 0.22f),
                0.28f to Color(0xFFE3EFFC).copy(alpha = 0.04f),
                0.62f to Color(0xFFDFECFA).copy(alpha = 0.04f),
                1.0f to Color(0xFFE8F2FD).copy(alpha = 0.24f)
            )
        }
    }

    val artworkColorFilter = remember(glass.isDark, glass.eagleArtworkStyle) {
        if (glass.eagleArtworkStyle == EagleArtworkStyle.CRYSTAL_PLATINUM) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.25f) })
        } else if (glass.isDark) {
            null
        } else {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.60f, 0f, 0f, 0f, 98f,
                        0f, 0.63f, 0f, 0f, 108f,
                        0f, 0f, 0.68f, 0f, 122f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    CompositionLocalProvider(LocalLiquidBackdropState provides backdropState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(backdropBrush)
                .onSizeChanged { newSize ->
                    if (newSize.width > 0 && newSize.height > 0 && newSize != viewportSize) {
                        viewportSize = newSize
                    }
                }
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    if (pos != backdropState.rootOriginInWindow) {
                        backdropState.rootOriginInWindow = pos
                    }
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val customBmp = customWallpaperBitmap
                val eagleLayerAlpha = when (glass.wallpaperPreset) {
                    WallpaperPreset.EAGLE_CLASSIC -> if (glass.isDark) 0.94f else 0.86f
                    WallpaperPreset.CUSTOM_PHOTO -> if (customBmp != null) 0.26f else 0.88f
                    else -> if (glass.isDark) 0.42f else 0.34f
                }

                if (customBmp != null) {
                    Image(
                        bitmap = customBmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        alpha = if (glass.isDark) 0.90f else 0.82f,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (glass.eagleArtworkStyle == EagleArtworkStyle.CREST_MINIMAL) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_eagle_crest_vector),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(280.dp)
                            .alpha(if (glass.isDark) 0.34f else 0.28f)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_eagle_backdrop),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        alpha = eagleLayerAlpha,
                        colorFilter = artworkColorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(atmosphericBrush)
                        .drawWithCache {
                            val wingAuraBoost = if (glass.eagleArtworkStyle == EagleArtworkStyle.BLUE_WING_GLOW) 0.22f else 0.09f
                            val goldCenter = Offset(size.width * 0.5f, size.height * 0.44f)
                            val goldRadius = size.width * 0.78f
                            val goldBrush = Brush.radialGradient(
                                colors = listOf(
                                    glass.accentGold.copy(alpha = if (glass.isDark) 0.08f else 0.09f),
                                    Color.Transparent
                                ),
                                center = goldCenter,
                                radius = goldRadius.coerceAtLeast(1f)
                            )
                            val cyanCenter = Offset(size.width * 0.5f, size.height * 0.16f)
                            val cyanRadius = size.width * 0.70f
                            val cyanBrush = Brush.radialGradient(
                                colors = listOf(
                                    glass.accentCyan.copy(alpha = wingAuraBoost),
                                    Color.Transparent
                                ),
                                center = cyanCenter,
                                radius = cyanRadius.coerceAtLeast(1f)
                            )
                            onDrawBehind {
                                drawCircle(brush = goldBrush, center = goldCenter, radius = goldRadius)
                                drawCircle(brush = cyanBrush, center = cyanCenter, radius = cyanRadius)
                            }
                        }
                )
            }

            content()
            floatingOverlay()
        }
    }
}

private fun loadCustomWallpaperImageBitmap(path: String): ImageBitmap? {
    return runCatching {
        val file = File(path)
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
    }.getOrNull()
}

private fun buildBlurredBackdropBitmap(
    context: Context,
    viewportWidth: Int,
    viewportHeight: Int,
    glass: LiquidGlassPalette
): ImageBitmap? {
    return runCatching {
        val targetWidth = (viewportWidth / 4).coerceIn(96, 360)
        val targetHeight = (viewportHeight / 4).coerceIn(96, 720)
        val outBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(outBitmap)
        val w = targetWidth.toFloat()
        val h = targetHeight.toFloat()

        val gradientColors = when (glass.wallpaperPreset) {
            WallpaperPreset.OCEAN_GLASS -> if (glass.isDark) {
                intArrayOf(0xFF031026.toInt(), glass.gradientStartColor.toArgb(), 0xFF041430.toInt())
            } else {
                intArrayOf(0xFFD6EEFF.toInt(), 0xFFB3DEFE.toInt(), 0xFFE0F2FE.toInt())
            }
            WallpaperPreset.SILVER_SKY -> if (glass.isDark) {
                intArrayOf(0xFF0F172A.toInt(), 0xFF1E293B.toInt(), 0xFF0F172A.toInt())
            } else {
                intArrayOf(0xFFF1F5F9.toInt(), 0xFFDBEAFE.toInt(), 0xFFE2E8F0.toInt())
            }
            WallpaperPreset.MIDNIGHT_AURORA -> if (glass.isDark) {
                intArrayOf(0xFF04091B.toInt(), 0xFF13224A.toInt(), 0xFF061B2E.toInt())
            } else {
                intArrayOf(0xFFE0E7FF.toInt(), 0xFFCFFAFE.toInt(), 0xFFE0F2FE.toInt())
            }
            else -> intArrayOf(
                glass.backdropBase.toArgb(),
                glass.backdropDeep.toArgb(),
                glass.backdropBase.toArgb()
            )
        }

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, gradientColors, null, AndroidShader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, basePaint)

        // Draw custom photo if selected
        if (glass.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO && !glass.customWallpaperPath.isNullOrBlank()) {
            val file = File(glass.customWallpaperPath)
            if (file.exists()) {
                val customBmp = BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = 4 }
                )
                if (customBmp != null) {
                    val scale = max(w / customBmp.width.toFloat(), h / customBmp.height.toFloat())
                    val drawnW = customBmp.width * scale
                    val drawnH = customBmp.height * scale
                    val left = (w - drawnW) * 0.5f
                    val top = (h - drawnH) * 0.5f
                    canvas.drawBitmap(
                        customBmp,
                        Rect(0, 0, customBmp.width, customBmp.height),
                        RectF(left, top, left + drawnW, top + drawnH),
                        Paint(Paint.FILTER_BITMAP_FLAG)
                    )
                    customBmp.recycle()
                }
            }
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.img_eagle_backdrop, boundsOpts)
        var sampleSize = 1
        while ((boundsOpts.outWidth / sampleSize) > targetWidth * 2 &&
            (boundsOpts.outHeight / sampleSize) > targetHeight * 2
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val eagleBitmap = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.img_eagle_backdrop,
            decodeOpts
        )
        if (eagleBitmap != null && glass.eagleArtworkStyle != EagleArtworkStyle.CREST_MINIMAL) {
            val scale = max(w / eagleBitmap.width.toFloat(), h / eagleBitmap.height.toFloat())
            val drawnW = eagleBitmap.width * scale
            val drawnH = eagleBitmap.height * scale
            val left = (w - drawnW) * 0.5f
            val top = (h - drawnH) * 0.5f

            val eagleAlpha = when (glass.wallpaperPreset) {
                WallpaperPreset.EAGLE_CLASSIC -> if (glass.isDark) 0.94f else 0.86f
                WallpaperPreset.CUSTOM_PHOTO -> 0.26f
                else -> if (glass.isDark) 0.42f else 0.34f
            }

            val eaglePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (eagleAlpha * 255f).roundToInt()
                if (glass.eagleArtworkStyle == EagleArtworkStyle.CRYSTAL_PLATINUM) {
                    val desat = AndroidColorMatrix().apply { setSaturation(0.25f) }
                    colorFilter = ColorMatrixColorFilter(desat)
                } else if (!glass.isDark) {
                    colorFilter = ColorMatrixColorFilter(
                        AndroidColorMatrix(
                            floatArrayOf(
                                0.60f, 0f, 0f, 0f, 98f,
                                0f, 0.63f, 0f, 0f, 108f,
                                0f, 0f, 0.68f, 0f, 122f,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
            }
            canvas.drawBitmap(
                eagleBitmap,
                Rect(0, 0, eagleBitmap.width, eagleBitmap.height),
                RectF(left, top, left + drawnW, top + drawnH),
                eaglePaint
            )
            eagleBitmap.recycle()
        } else {
            eagleBitmap?.recycle()
        }

        val atmosColors = if (glass.isDark) {
            intArrayOf(
                Color(0xFF020612).copy(alpha = 0.62f).toArgb(),
                Color(0xFF040A1A).copy(alpha = 0.16f).toArgb(),
                Color.Transparent.toArgb(),
                Color(0xFF030816).copy(alpha = 0.42f).toArgb(),
                Color(0xFF02050F).copy(alpha = 0.78f).toArgb()
            )
        } else {
            intArrayOf(
                Color(0xFFEAF3FE).copy(alpha = 0.22f).toArgb(),
                Color(0xFFE3EFFC).copy(alpha = 0.04f).toArgb(),
                Color(0xFFDFECFA).copy(alpha = 0.04f).toArgb(),
                Color(0xFFE8F2FD).copy(alpha = 0.24f).toArgb()
            )
        }
        val atmosStops = if (glass.isDark) {
            floatArrayOf(0f, 0.28f, 0.58f, 0.84f, 1f)
        } else {
            floatArrayOf(0f, 0.28f, 0.62f, 1f)
        }
        val atmosPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, atmosColors, atmosStops, AndroidShader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, atmosPaint)

        val goldRadius = (w * 0.78f).coerceAtLeast(1f)
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.44f, goldRadius,
                glass.accentGold.copy(alpha = if (glass.isDark) 0.08f else 0.09f).toArgb(),
                Color.Transparent.toArgb(),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.5f, h * 0.44f, goldRadius, goldPaint)

        val wingBoost = if (glass.eagleArtworkStyle == EagleArtworkStyle.BLUE_WING_GLOW) 0.22f else 0.10f
        val cyanRadius = (w * 0.65f).coerceAtLeast(1f)
        val cyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.16f, cyanRadius,
                glass.accentCyan.copy(alpha = wingBoost).toArgb(),
                Color.Transparent.toArgb(),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.5f, h * 0.16f, cyanRadius, cyanPaint)

        val baseBlur = if (glass.isDark) 8f else 5f
        val effectiveBlurRadius = (baseBlur * (0.25f + glass.blurIntensity * 1.15f)).roundToInt().coerceIn(0, 12)
        stackBlurInPlace(outBitmap, radius = effectiveBlurRadius)
        outBitmap.asImageBitmap()
    }.getOrNull()
}

internal fun stackBlurInPlace(bitmap: Bitmap, radius: Int) {
    if (radius < 1) return
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 1 || h <= 1) return

    val pix = IntArray(w * h)
    bitmap.getPixels(pix, 0, w, 0, 0, w, h)

    val wm = w - 1
    val hm = h - 1
    val wh = w * h
    val div = radius + radius + 1

    val r = IntArray(wh)
    val g = IntArray(wh)
    val b = IntArray(wh)
    val vmin = IntArray(max(w, h))

    var divsum = (div + 1) shr 1
    divsum *= divsum
    val dv = IntArray(256 * divsum)
    for (i in dv.indices) {
        dv[i] = i / divsum
    }

    var yw = 0
    var yi = 0
    val stack = Array(div) { IntArray(3) }
    val r1 = radius + 1

    for (y in 0 until h) {
        var rinsum = 0
        var ginsum = 0
        var binsum = 0
        var routsum = 0
        var goutsum = 0
        var boutsum = 0
        var rsum = 0
        var gsum = 0
        var bsum = 0

        for (i in -radius..radius) {
            val p = pix[yi + i.coerceIn(0, wm)]
            val sir = stack[i + radius]
            sir[0] = (p and 0xff0000) shr 16
            sir[1] = (p and 0x00ff00) shr 8
            sir[2] = p and 0x0000ff
            val rbs = r1 - abs(i)
            rsum += sir[0] * rbs
            gsum += sir[1] * rbs
            bsum += sir[2] * rbs
            if (i > 0) {
                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]
            } else {
                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]
            }
        }
        var stackpointer = radius
        for (x in 0 until w) {
            r[yi] = dv[rsum]
            g[yi] = dv[gsum]
            b[yi] = dv[bsum]
            rsum -= routsum
            gsum -= goutsum
            bsum -= boutsum
            val stackstart = (stackpointer - radius + div) % div
            val sir = stack[stackstart]
            routsum -= sir[0]
            goutsum -= sir[1]
            boutsum -= sir[2]
            if (y == 0) {
                vmin[x] = (x + radius + 1).coerceAtMost(wm)
            }
            val p = pix[yw + vmin[x]]
            sir[0] = (p and 0xff0000) shr 16
            sir[1] = (p and 0x00ff00) shr 8
            sir[2] = p and 0x0000ff
            rinsum += sir[0]
            ginsum += sir[1]
            binsum += sir[2]
            rsum += rinsum
            gsum += ginsum
            bsum += binsum
            stackpointer = (stackpointer + 1) % div
            val sir2 = stack[stackpointer]
            routsum += sir2[0]
            goutsum += sir2[1]
            boutsum += sir2[2]
            rinsum -= sir2[0]
            ginsum -= sir2[1]
            binsum -= sir2[2]
            yi++
        }
        yw += w
    }

    for (x in 0 until w) {
        var rinsum = 0
        var ginsum = 0
        var binsum = 0
        var routsum = 0
        var goutsum = 0
        var boutsum = 0
        var rsum = 0
        var gsum = 0
        var bsum = 0
        var yp = -radius * w
        for (i in -radius..radius) {
            val yiCol = max(0, yp) + x
            val sir = stack[i + radius]
            sir[0] = r[yiCol]
            sir[1] = g[yiCol]
            sir[2] = b[yiCol]
            val rbs = r1 - abs(i)
            rsum += sir[0] * rbs
            gsum += sir[1] * rbs
            bsum += sir[2] * rbs
            if (i > 0) {
                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]
            } else {
                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]
            }
            if (i < hm) {
                yp += w
            }
        }
        var yiCol = x
        var stackpointer = radius
        for (y in 0 until h) {
            pix[yiCol] = (0xff shl 24) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
            rsum -= routsum
            gsum -= goutsum
            bsum -= boutsum
            val stackstart = (stackpointer - radius + div) % div
            val sir = stack[stackstart]
            routsum -= sir[0]
            goutsum -= sir[1]
            boutsum -= sir[2]
            if (x == 0) {
                vmin[y] = (y + r1).coerceAtMost(hm) * w
            }
            val p = x + vmin[y]
            sir[0] = r[p]
            sir[1] = g[p]
            sir[2] = b[p]
            rinsum += sir[0]
            ginsum += sir[1]
            binsum += sir[2]
            rsum += rinsum
            gsum += ginsum
            bsum += binsum
            stackpointer = (stackpointer + 1) % div
            val sir2 = stack[stackpointer]
            routsum += sir2[0]
            goutsum += sir2[1]
            boutsum += sir2[2]
            rinsum -= sir2[0]
            ginsum -= sir2[1]
            binsum -= sir2[2]
            yiCol += w
        }
    }

    bitmap.setPixels(pix, 0, w, 0, 0, w, h)
}
