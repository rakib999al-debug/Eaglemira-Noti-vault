package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.preferences.DockStyle
import com.example.data.preferences.EagleArtworkStyle
import com.example.data.preferences.ThemeCustomizationConfig
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.WallpaperPreset

@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val backdropBase: Color,
    val backdropDeep: Color,
    val orbCyan: Color,
    val orbIndigo: Color,
    val orbViolet: Color,
    val glassFill: Color,
    val glassFillElevated: Color,
    val glassBorderHighlight: Color,
    val glassBorderShadow: Color,
    val innerSheen: Color,
    val navBarFill: Color,
    val accentCyan: Color,
    val accentGold: Color,
    val accentIndigo: Color,
    val accentViolet: Color,
    val statusSuccess: Color,
    val statusWarning: Color,
    val statusDanger: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val blurIntensity: Float = 0.65f,
    val reflectionIntensity: Float = 0.75f,
    val edgeHighlightIntensity: Float = 0.85f,
    val dockStyle: DockStyle = DockStyle.FLOATING_CAPSULE,
    val dockTransparency: Float = 0.14f,
    val cardCornerRadiusDp: Int = 26,
    val cardElevationDepth: Float = 0.75f,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.EAGLE_CLASSIC,
    val customWallpaperPath: String? = null,
    val eagleArtworkStyle: EagleArtworkStyle = EagleArtworkStyle.CLASSIC,
    val gradientStartColor: Color = Color(0xFF0EA5E9),
    val gradientEndColor: Color = Color(0xFF2563EB)
)

private val DarkLiquidGlassPalette = LiquidGlassPalette(
    isDark = true,
    backdropBase = AbyssVoid,
    backdropDeep = MidnightSapphire,
    orbCyan = LiquidCyan.copy(alpha = 0.16f),
    orbIndigo = ElectricIndigoDeep.copy(alpha = 0.20f),
    orbViolet = EagleGold.copy(alpha = 0.14f),
    glassFill = Color(0xFF0A1429).copy(alpha = 0.44f),
    glassFillElevated = Color(0xFF0F1D3A).copy(alpha = 0.56f),
    glassBorderHighlight = Color.White.copy(alpha = 0.34f),
    glassBorderShadow = Color(0xFF94A3B8).copy(alpha = 0.18f),
    innerSheen = Color.White.copy(alpha = 0.10f),
    navBarFill = Color(0xFF0A1428).copy(alpha = 0.38f),
    accentCyan = LiquidCyan,
    accentGold = EagleGold,
    accentIndigo = ElectricIndigo,
    accentViolet = IridescentViolet,
    statusSuccess = EmeraldMint,
    statusWarning = EagleGold,
    statusDanger = CoralRose,
    textPrimary = IceWhite,
    textSecondary = FrostSlate
)

private val LightLiquidGlassPalette = LiquidGlassPalette(
    isDark = false,
    backdropBase = CrystalFrostBg,
    backdropDeep = Color(0xFFCDE2F8),
    orbCyan = Color(0xFF38BDF8).copy(alpha = 0.22f),
    orbIndigo = Color(0xFF818CF8).copy(alpha = 0.14f),
    orbViolet = EagleGoldSoft.copy(alpha = 0.16f),
    glassFill = Color(0xFFEBF5FF).copy(alpha = 0.12f),
    glassFillElevated = Color(0xFFF4FAFF).copy(alpha = 0.18f),
    glassBorderHighlight = Color.White.copy(alpha = 0.94f),
    glassBorderShadow = Color(0xFF38BDF8).copy(alpha = 0.36f),
    innerSheen = Color.White.copy(alpha = 0.22f),
    navBarFill = Color(0xFFEAF5FF).copy(alpha = 0.14f),
    accentCyan = OceanCyan,
    accentGold = BurnishedGold,
    accentIndigo = RoyalIndigo,
    accentViolet = Color(0xFF6D28D9),
    statusSuccess = Color(0xFF047857),
    statusWarning = Color(0xFFB45309),
    statusDanger = Color(0xFFBE123C),
    textPrimary = CrystalInk,
    textSecondary = CrystalMutedInk
)

fun buildLiquidGlassPalette(
    useDarkTheme: Boolean,
    config: ThemeCustomizationConfig
): LiquidGlassPalette {
    val defaultConfig = ThemeCustomizationConfig()
    val base = if (useDarkTheme) DarkLiquidGlassPalette else LightLiquidGlassPalette

    val customPrimary = if (config.primaryColorHex == defaultConfig.primaryColorHex) {
        base.accentCyan
    } else {
        Color(config.primaryColorHex)
    }
    val customSecondary = if (config.secondaryColorHex == defaultConfig.secondaryColorHex) {
        base.accentGold
    } else {
        Color(config.secondaryColorHex)
    }
    val customAccent = if (config.accentColorHex == defaultConfig.accentColorHex) {
        base.accentIndigo
    } else {
        Color(config.accentColorHex)
    }

    val isDefaultGlassAlpha = config.glassTransparency == defaultConfig.glassTransparency
    val resolvedFillAlpha = if (isDefaultGlassAlpha) {
        base.glassFill.alpha
    } else if (useDarkTheme) {
        (0.22f + config.glassTransparency * 1.15f).coerceIn(0.20f, 0.72f)
    } else {
        config.glassTransparency.coerceIn(0.06f, 0.42f)
    }

    val resolvedElevatedAlpha = if (isDefaultGlassAlpha) {
        base.glassFillElevated.alpha
    } else if (useDarkTheme) {
        (resolvedFillAlpha + 0.12f).coerceIn(0.28f, 0.80f)
    } else {
        (resolvedFillAlpha + 0.06f).coerceIn(0.10f, 0.48f)
    }

    val resolvedNavAlpha = if (config.dockTransparency == defaultConfig.dockTransparency) {
        base.navBarFill.alpha
    } else if (useDarkTheme) {
        (0.20f + config.dockTransparency * 1.2f).coerceIn(0.20f, 0.72f)
    } else {
        config.dockTransparency.coerceIn(0.06f, 0.46f)
    }

    val edgeScale = config.edgeHighlightIntensity.coerceIn(0.2f, 1.0f)

    return base.copy(
        glassFill = base.glassFill.copy(alpha = resolvedFillAlpha),
        glassFillElevated = base.glassFillElevated.copy(alpha = resolvedElevatedAlpha),
        glassBorderHighlight = base.glassBorderHighlight.copy(
            alpha = (base.glassBorderHighlight.alpha * (0.55f + 0.45f * edgeScale)).coerceIn(0.20f, 0.98f)
        ),
        navBarFill = base.navBarFill.copy(alpha = resolvedNavAlpha),
        accentCyan = customPrimary,
        accentGold = customSecondary,
        accentIndigo = customAccent,
        blurIntensity = config.blurIntensity.coerceIn(0f, 1f),
        reflectionIntensity = config.reflectionIntensity.coerceIn(0f, 1f),
        edgeHighlightIntensity = config.edgeHighlightIntensity.coerceIn(0f, 1f),
        dockStyle = config.dockStyle,
        dockTransparency = resolvedNavAlpha,
        cardCornerRadiusDp = config.cardCornerRadiusDp.coerceIn(14, 32),
        cardElevationDepth = config.cardElevationDepth.coerceIn(0f, 1f),
        wallpaperPreset = config.wallpaperPreset,
        customWallpaperPath = config.customWallpaperPath,
        eagleArtworkStyle = config.eagleArtworkStyle,
        gradientStartColor = Color(config.gradientStartHex),
        gradientEndColor = Color(config.gradientEndHex)
    )
}

val LocalLiquidGlass = staticCompositionLocalOf { DarkLiquidGlassPalette }

private val DarkColorScheme = darkColorScheme(
    primary = LiquidCyan,
    onPrimary = AbyssVoid,
    primaryContainer = Color(0xFF0E3A5C),
    onPrimaryContainer = IceWhite,
    secondary = EagleGold,
    onSecondary = AbyssVoid,
    secondaryContainer = Color(0xFF2B2412),
    onSecondaryContainer = IceWhite,
    tertiary = ElectricIndigo,
    onTertiary = AbyssVoid,
    background = AbyssVoid,
    onBackground = IceWhite,
    surface = DeepGlassSurface,
    onSurface = IceWhite,
    surfaceVariant = MidnightSapphire,
    onSurfaceVariant = FrostSlate,
    outline = Color.White.copy(alpha = 0.24f),
    error = CoralRose
)

private val LightColorScheme = lightColorScheme(
    primary = OceanCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = CrystalInk,
    secondary = BurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = CrystalInk,
    tertiary = RoyalIndigo,
    onTertiary = Color.White,
    background = CrystalFrostBg,
    onBackground = CrystalInk,
    surface = CrystalSurface,
    onSurface = CrystalInk,
    surfaceVariant = Color(0xFFE2EEFF),
    onSurfaceVariant = CrystalMutedInk,
    outline = Color(0xFF64748B).copy(alpha = 0.35f),
    error = Color(0xFFE11D48)
)

@Composable
fun EagleMiraNotiVaultTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    themeConfig: ThemeCustomizationConfig = ThemeCustomizationConfig(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val liquidPalette = remember(useDarkTheme, themeConfig) {
        buildLiquidGlassPalette(useDarkTheme = useDarkTheme, config = themeConfig)
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDarkTheme -> DarkColorScheme.copy(
            primary = liquidPalette.accentCyan,
            secondary = liquidPalette.accentGold,
            tertiary = liquidPalette.accentIndigo
        )
        else -> LightColorScheme.copy(
            primary = liquidPalette.accentCyan,
            secondary = liquidPalette.accentGold,
            tertiary = liquidPalette.accentIndigo
        )
    }

    val typography = remember(themeConfig.fontChoice, themeConfig.fontScale) {
        buildAppTypography(
            fontChoice = themeConfig.fontChoice,
            fontScale = themeConfig.fontScale
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalLiquidGlass provides liquidPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
