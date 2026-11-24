package com.example.ui.theme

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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.data.preferences.ThemeMode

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
    val accentIndigo: Color,
    val accentViolet: Color,
    val statusSuccess: Color,
    val statusWarning: Color,
    val statusDanger: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

private val DarkLiquidGlassPalette = LiquidGlassPalette(
    isDark = true,
    backdropBase = AbyssVoid,
    backdropDeep = MidnightSapphire,
    orbCyan = LiquidCyan.copy(alpha = 0.22f),
    orbIndigo = ElectricIndigoDeep.copy(alpha = 0.26f),
    orbViolet = IridescentVioletDeep.copy(alpha = 0.20f),
    glassFill = Color(0xFF101D3D).copy(alpha = 0.54f),
    glassFillElevated = Color(0xFF162752).copy(alpha = 0.68f),
    glassBorderHighlight = Color.White.copy(alpha = 0.26f),
    glassBorderShadow = LiquidCyan.copy(alpha = 0.14f),
    innerSheen = Color.White.copy(alpha = 0.08f),
    navBarFill = Color(0xFF0A1228).copy(alpha = 0.84f),
    accentCyan = LiquidCyan,
    accentIndigo = ElectricIndigo,
    accentViolet = IridescentViolet,
    statusSuccess = EmeraldMint,
    statusWarning = AmberGlow,
    statusDanger = CoralRose,
    textPrimary = IceWhite,
    textSecondary = FrostSlate
)

private val LightLiquidGlassPalette = LiquidGlassPalette(
    isDark = false,
    backdropBase = CrystalFrostBg,
    backdropDeep = Color(0xFFDCEBFF),
    orbCyan = Color(0xFF38BDF8).copy(alpha = 0.28f),
    orbIndigo = Color(0xFF818CF8).copy(alpha = 0.22f),
    orbViolet = Color(0xFFC084FC).copy(alpha = 0.20f),
    glassFill = Color.White.copy(alpha = 0.66f),
    glassFillElevated = Color.White.copy(alpha = 0.84f),
    glassBorderHighlight = Color.White.copy(alpha = 0.92f),
    glassBorderShadow = OceanCyan.copy(alpha = 0.18f),
    innerSheen = Color.White.copy(alpha = 0.55f),
    navBarFill = Color.White.copy(alpha = 0.86f),
    accentCyan = OceanCyan,
    accentIndigo = RoyalIndigo,
    accentViolet = Color(0xFF7C3AED),
    statusSuccess = Color(0xFF059669),
    statusWarning = Color(0xFFD97706),
    statusDanger = Color(0xFFE11D48),
    textPrimary = CrystalInk,
    textSecondary = CrystalMutedInk
)

val LocalLiquidGlass = staticCompositionLocalOf { DarkLiquidGlassPalette }

private val DarkColorScheme = darkColorScheme(
    primary = LiquidCyan,
    onPrimary = AbyssVoid,
    primaryContainer = Color(0xFF0E3A5C),
    onPrimaryContainer = IceWhite,
    secondary = ElectricIndigo,
    onSecondary = AbyssVoid,
    secondaryContainer = Color(0xFF1E2959),
    onSecondaryContainer = IceWhite,
    tertiary = IridescentViolet,
    onTertiary = AbyssVoid,
    background = AbyssVoid,
    onBackground = IceWhite,
    surface = DeepGlassSurface,
    onSurface = IceWhite,
    surfaceVariant = MidnightSapphire,
    onSurfaceVariant = FrostSlate,
    outline = Color.White.copy(alpha = 0.20f),
    error = CoralRose
)

private val LightColorScheme = lightColorScheme(
    primary = OceanCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = CrystalInk,
    secondary = RoyalIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = CrystalInk,
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    background = CrystalFrostBg,
    onBackground = CrystalInk,
    surface = CrystalSurface,
    onSurface = CrystalInk,
    surfaceVariant = Color(0xFFE2EEFF),
    onSurfaceVariant = CrystalMutedInk,
    outline = Color(0xFF94A3B8).copy(alpha = 0.4f),
    error = Color(0xFFE11D48)
)

@Composable
fun EagleMiraNotiVaultTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDarkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val liquidPalette = if (useDarkTheme) DarkLiquidGlassPalette else LightLiquidGlassPalette

    CompositionLocalProvider(LocalLiquidGlass provides liquidPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
