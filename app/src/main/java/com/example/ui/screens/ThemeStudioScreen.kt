package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppNotificationSummary
import com.example.data.preferences.DockStyle
import com.example.data.preferences.EagleArtworkStyle
import com.example.data.preferences.EagleCardSize
import com.example.data.preferences.EagleNotificationCardConfig
import com.example.data.preferences.EaglePosition
import com.example.data.preferences.ThemeCustomizationConfig
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.VaultFontChoice
import com.example.data.preferences.WallpaperPreset
import com.example.data.preferences.WingGradientDirection
import com.example.ui.components.AppAvatarBadge
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassOutlinedButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import kotlin.math.roundToInt

private enum class StudioSection(val label: String) {
    THEME("Theme & Glass"),
    EAGLE_CARD("Eagle Notification Card")
}

private val StudioPrimarySwatches = listOf(
    0xFF38BDF8L to "Liquid Cyan",
    0xFF0EA5E9L to "Sapphire",
    0xFF60A5FAL to "Sky Frost",
    0xFF34D399L to "Emerald",
    0xFFA78BFAL to "Iridescent",
    0xFFF5C451L to "Eagle Gold"
)

private val StudioSecondarySwatches = listOf(
    0xFFF5C451L to "Eagle Gold",
    0xFF38BDF8L to "Cyan",
    0xFF818CF8L to "Indigo",
    0xFFFB7185L to "Coral",
    0xFF2DD4BFL to "Teal",
    0xFFE2E8F0L to "Platinum"
)

private data class WingGradientPreset(
    val label: String,
    val startHex: Long,
    val endHex: Long
)

private val WingBlueGradientPresets = listOf(
    WingGradientPreset("Sapphire Cyan", 0xFF0284C7L, 0xFF1E40AFL),
    WingGradientPreset("Royal Cobalt", 0xFF0EA5E9L, 0xFF1D4ED8L),
    WingGradientPreset("Arctic Wing", 0xFF38BDF8L, 0xFF0369A1L),
    WingGradientPreset("Aurora Teal", 0xFF06B6D4L, 0xFF0F766EL),
    WingGradientPreset("Gold Crest", 0xFF0284C7L, 0xFFD97706L)
)

@Composable
fun ThemeStudioScreen(
    currentThemeMode: ThemeMode,
    currentThemeConfig: ThemeCustomizationConfig,
    currentEagleCardConfig: EagleNotificationCardConfig,
    availableApps: List<AppNotificationSummary>,
    hasPostNotificationPermission: Boolean,
    onRequestPostNotificationPermission: () -> Unit,
    onPickCustomWallpaper: ((String) -> Unit) -> Unit,
    onSaveTheme: (ThemeCustomizationConfig, ThemeMode) -> Unit,
    onResetTheme: () -> Unit,
    onSaveEagleCard: (EagleNotificationCardConfig) -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    BackHandler(onBack = onClose)

    var activeSection by remember { mutableStateOf(StudioSection.THEME) }
    var draftMode by remember(currentThemeMode) { mutableStateOf(currentThemeMode) }
    var draftTheme by remember(currentThemeConfig) { mutableStateOf(currentThemeConfig) }
    var draftCard by remember(currentEagleCardConfig) { mutableStateOf(currentEagleCardConfig) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (glass.isDark) Color(0xFF030816).copy(alpha = 0.72f)
                else Color(0xFFEFF6FF).copy(alpha = 0.56f)
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Studio Header
            item(key = "studio_topbar", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassCard(
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        onClick = onClose,
                        modifier = Modifier.testTag("studio_back_button")
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close Studio",
                                tint = glass.textPrimary
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.studio_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = glass.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.studio_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (activeSection == StudioSection.THEME) {
                        LiquidGlassPill(
                            text = "Reset",
                            selected = false,
                            leadingIcon = Icons.Filled.RestartAlt,
                            accentColor = glass.accentGold,
                            onClick = {
                                draftMode = ThemeMode.DARK
                                draftTheme = ThemeCustomizationConfig()
                                onResetTheme()
                            },
                            modifier = Modifier.testTag("studio_reset_theme")
                        )
                    }
                }
            }

            // Section Switch Pills
            item(key = "studio_section_switch", contentType = "pills") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassPill(
                        text = StudioSection.THEME.label,
                        selected = activeSection == StudioSection.THEME,
                        leadingIcon = Icons.Filled.Palette,
                        accentColor = glass.accentCyan,
                        onClick = { activeSection = StudioSection.THEME },
                        modifier = Modifier.testTag("studio_tab_theme")
                    )
                    LiquidGlassPill(
                        text = StudioSection.EAGLE_CARD.label,
                        selected = activeSection == StudioSection.EAGLE_CARD,
                        leadingIcon = Icons.Filled.NotificationsActive,
                        accentColor = glass.accentGold,
                        onClick = { activeSection = StudioSection.EAGLE_CARD },
                        modifier = Modifier.testTag("studio_tab_eagle_card")
                    )
                }
            }

            if (activeSection == StudioSection.THEME) {
                // Live Preview Card
                item(key = "theme_live_preview", contentType = "preview") {
                    ThemeLivePreviewCard(
                        draftMode = draftMode,
                        draft = draftTheme
                    )
                }

                // Theme Mode + Wallpaper + Eagle Style
                item(key = "theme_wallpaper_section", contentType = "card") {
                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        SectionTitleRow(Icons.Filled.Image, "Theme Mode, Wallpaper & Eagle Art")
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                LiquidGlassPill(
                                    text = mode.label,
                                    selected = draftMode == mode,
                                    accentColor = Color(draftTheme.primaryColorHex),
                                    onClick = { draftMode = mode }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Background Wallpaper",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WallpaperPreset.entries.forEach { preset ->
                                LiquidGlassPill(
                                    text = preset.label,
                                    selected = draftTheme.wallpaperPreset == preset,
                                    accentColor = Color(draftTheme.primaryColorHex),
                                    onClick = {
                                        if (preset == WallpaperPreset.CUSTOM_PHOTO && draftTheme.customWallpaperPath.isNullOrBlank()) {
                                            onPickCustomWallpaper { path ->
                                                draftTheme = draftTheme.copy(
                                                    wallpaperPreset = WallpaperPreset.CUSTOM_PHOTO,
                                                    customWallpaperPath = path
                                                )
                                            }
                                        } else {
                                            draftTheme = draftTheme.copy(wallpaperPreset = preset)
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        LiquidGlassOutlinedButton(
                            onClick = {
                                onPickCustomWallpaper { path ->
                                    draftTheme = draftTheme.copy(
                                        wallpaperPreset = WallpaperPreset.CUSTOM_PHOTO,
                                        customWallpaperPath = path
                                    )
                                }
                            },
                            accentColor = Color(draftTheme.primaryColorHex),
                            modifier = Modifier.fillMaxWidth().testTag("pick_custom_wallpaper_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = null,
                                tint = Color(draftTheme.primaryColorHex),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (draftTheme.customWallpaperPath.isNullOrBlank()) {
                                    "Choose Custom Photo Wallpaper"
                                } else {
                                    "Change Custom Photo Wallpaper"
                                },
                                color = glass.textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Eagle Artwork Style",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EagleArtworkStyle.entries.forEach { style ->
                                LiquidGlassPill(
                                    text = style.label,
                                    selected = draftTheme.eagleArtworkStyle == style,
                                    accentColor = Color(draftTheme.secondaryColorHex),
                                    onClick = { draftTheme = draftTheme.copy(eagleArtworkStyle = style) }
                                )
                            }
                        }
                    }
                }

                // Colors & Typography
                item(key = "theme_colors_fonts", contentType = "card") {
                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        SectionTitleRow(Icons.Filled.ColorLens, "Palette & Typography")
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Primary Accent Color",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioPrimarySwatches.forEach { (hex, name) ->
                                ColorSwatchDot(
                                    color = Color(hex),
                                    label = name,
                                    selected = draftTheme.primaryColorHex == hex,
                                    onClick = {
                                        draftTheme = draftTheme.copy(
                                            primaryColorHex = hex,
                                            accentColorHex = hex,
                                            gradientStartHex = hex
                                        )
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Secondary / Gold Highlight",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioSecondarySwatches.forEach { (hex, name) ->
                                ColorSwatchDot(
                                    color = Color(hex),
                                    label = name,
                                    selected = draftTheme.secondaryColorHex == hex,
                                    onClick = {
                                        draftTheme = draftTheme.copy(secondaryColorHex = hex)
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Typography Family",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VaultFontChoice.entries.forEach { choice ->
                                LiquidGlassPill(
                                    text = choice.label,
                                    selected = draftTheme.fontChoice == choice,
                                    accentColor = Color(draftTheme.primaryColorHex),
                                    onClick = { draftTheme = draftTheme.copy(fontChoice = choice) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        StudioSliderRow(
                            label = "Text Size Scale",
                            valueText = "${(draftTheme.fontScale * 100f).roundToInt()}%",
                            value = draftTheme.fontScale,
                            valueRange = 0.85f..1.20f,
                            accentColor = Color(draftTheme.primaryColorHex),
                            onValueChange = { draftTheme = draftTheme.copy(fontScale = it) }
                        )
                    }
                }

                // Liquid Glass & Dock Controls
                item(key = "theme_glass_dock", contentType = "card") {
                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        SectionTitleRow(Icons.Filled.Tune, "Liquid Glass Optics & Dock")
                        Spacer(modifier = Modifier.height(10.dp))

                        val primaryColor = Color(draftTheme.primaryColorHex)
                        StudioSliderRow(
                            label = "Glass Transparency",
                            valueText = "${(draftTheme.glassTransparency * 100f).roundToInt()}%",
                            value = draftTheme.glassTransparency,
                            valueRange = 0.06f..0.42f,
                            accentColor = primaryColor,
                            onValueChange = { draftTheme = draftTheme.copy(glassTransparency = it) }
                        )
                        StudioSliderRow(
                            label = "Blur Softness",
                            valueText = "${(draftTheme.blurIntensity * 100f).roundToInt()}%",
                            value = draftTheme.blurIntensity,
                            valueRange = 0f..1f,
                            accentColor = primaryColor,
                            onValueChange = { draftTheme = draftTheme.copy(blurIntensity = it) }
                        )
                        StudioSliderRow(
                            label = "Glass Reflections",
                            valueText = "${(draftTheme.reflectionIntensity * 100f).roundToInt()}%",
                            value = draftTheme.reflectionIntensity,
                            valueRange = 0f..1f,
                            accentColor = primaryColor,
                            onValueChange = { draftTheme = draftTheme.copy(reflectionIntensity = it) }
                        )
                        StudioSliderRow(
                            label = "Edge Highlights",
                            valueText = "${(draftTheme.edgeHighlightIntensity * 100f).roundToInt()}%",
                            value = draftTheme.edgeHighlightIntensity,
                            valueRange = 0f..1f,
                            accentColor = primaryColor,
                            onValueChange = { draftTheme = draftTheme.copy(edgeHighlightIntensity = it) }
                        )
                        StudioSliderRow(
                            label = "Card Corner Radius",
                            valueText = "${draftTheme.cardCornerRadiusDp} dp",
                            value = draftTheme.cardCornerRadiusDp.toFloat(),
                            valueRange = 14f..32f,
                            accentColor = primaryColor,
                            onValueChange = { draftTheme = draftTheme.copy(cardCornerRadiusDp = it.roundToInt()) }
                        )
                        StudioSliderRow(
                            label = "Card Depth / Elevation",
                            valueText = "${(draftTheme.cardElevationDepth * 100f).roundToInt()}%",
                            value = draftTheme.cardElevationDepth,
                            valueRange = 0f..1f,
                            accentColor = primaryColor,
                            onValueChange = { draftTheme = draftTheme.copy(cardElevationDepth = it) }
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Bottom Dock Style",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DockStyle.entries.forEach { dock ->
                                LiquidGlassPill(
                                    text = dock.label,
                                    selected = draftTheme.dockStyle == dock,
                                    accentColor = primaryColor,
                                    onClick = { draftTheme = draftTheme.copy(dockStyle = dock) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        StudioSliderRow(
                            label = "Dock Glass Tint",
                            valueText = "${(draftTheme.dockTransparency * 100f).roundToInt()}%",
                            value = draftTheme.dockTransparency,
                            valueRange = 0.06f..0.44f,
                            accentColor = primaryColor,
                            onValueChange = { draftTheme = draftTheme.copy(dockTransparency = it) }
                        )
                    }
                }

                // Save Button
                item(key = "theme_save_cta", contentType = "cta") {
                    LiquidGlassButton(
                        onClick = {
                            onSaveTheme(draftTheme, draftMode)
                            onClose()
                        },
                        accentColor = Color(draftTheme.primaryColorHex),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_save_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save & Apply Theme Studio", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                // EAGLE LIQUID NOTIFICATION CARD STUDIO
                item(key = "eagle_card_enable", contentType = "card") {
                    LiquidGlassCard(
                        elevated = true,
                        accentBorderColor = Color(draftCard.gradientPrimaryHex),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Eagle Liquid Notification Card",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = "Posts an ongoing translucent blue Liquid Glass summary card with the Eagle emblem inside your Android notification shade (standard Android RemoteViews card — does not replace your system shade).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                            Switch(
                                checked = draftCard.enabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && !hasPostNotificationPermission) {
                                        onRequestPostNotificationPermission()
                                    }
                                    draftCard = draftCard.copy(enabled = enabled)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = if (glass.isDark) Color(0xFF040914) else Color.White,
                                    checkedTrackColor = Color(draftCard.gradientPrimaryHex)
                                ),
                                modifier = Modifier.testTag("toggle_eagle_card")
                            )
                        }
                        if (!hasPostNotificationPermission) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LiquidGlassOutlinedButton(
                                onClick = onRequestPostNotificationPermission,
                                accentColor = glass.statusWarning,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Allow Android 13 Notification Permission",
                                    color = glass.textPrimary
                                )
                            }
                        }
                    }
                }

                // Live Eagle Card Preview
                item(key = "eagle_card_preview", contentType = "preview") {
                    EagleNotificationCardLivePreview(
                        config = draftCard,
                        availableApps = availableApps
                    )
                }

                // Position, Artwork & Blue Wing Gradient
                item(key = "eagle_card_visuals", contentType = "card") {
                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        SectionTitleRow(Icons.Filled.Palette, "Eagle Placement & Blue Wing Gradient")
                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Eagle Position", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EaglePosition.entries.forEach { pos ->
                                LiquidGlassPill(
                                    text = pos.label,
                                    selected = draftCard.eaglePosition == pos,
                                    accentColor = Color(draftCard.gradientPrimaryHex),
                                    onClick = { draftCard = draftCard.copy(eaglePosition = pos) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Eagle Artwork", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EagleArtworkStyle.entries.forEach { art ->
                                LiquidGlassPill(
                                    text = art.label,
                                    selected = draftCard.eagleArtworkStyle == art,
                                    accentColor = Color(draftCard.gradientPrimaryHex),
                                    onClick = { draftCard = draftCard.copy(eagleArtworkStyle = art) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Blue Wing Gradient Style", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WingBlueGradientPresets.forEach { preset ->
                                val selected = draftCard.gradientPrimaryHex == preset.startHex &&
                                    draftCard.gradientSecondaryHex == preset.endHex
                                LiquidGlassPill(
                                    text = preset.label,
                                    selected = selected,
                                    accentColor = Color(preset.startHex),
                                    onClick = {
                                        draftCard = draftCard.copy(
                                            gradientPrimaryHex = preset.startHex,
                                            gradientSecondaryHex = preset.endHex
                                        )
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Gradient Direction & Card Size", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WingGradientDirection.entries.forEach { dir ->
                                LiquidGlassPill(
                                    text = dir.label,
                                    selected = draftCard.wingGradientDirection == dir,
                                    accentColor = Color(draftCard.gradientPrimaryHex),
                                    onClick = { draftCard = draftCard.copy(wingGradientDirection = dir) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EagleCardSize.entries.forEach { sz ->
                                LiquidGlassPill(
                                    text = sz.label,
                                    selected = draftCard.cardSize == sz,
                                    accentColor = glass.accentGold,
                                    onClick = { draftCard = draftCard.copy(cardSize = sz) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        StudioSliderRow(
                            label = "Card Glass Opacity",
                            valueText = "${(draftCard.glassTransparency * 100f).roundToInt()}%",
                            value = draftCard.glassTransparency,
                            valueRange = 0.12f..0.52f,
                            accentColor = Color(draftCard.gradientPrimaryHex),
                            onValueChange = { draftCard = draftCard.copy(glassTransparency = it) }
                        )
                        StudioSliderRow(
                            label = "Wing Glow Intensity",
                            valueText = "${(draftCard.blurIntensity * 100f).roundToInt()}%",
                            value = draftCard.blurIntensity,
                            valueRange = 0f..1f,
                            accentColor = Color(draftCard.gradientPrimaryHex),
                            onValueChange = { draftCard = draftCard.copy(blurIntensity = it) }
                        )
                    }
                }

                // Selected Apps & Privacy Toggles
                item(key = "eagle_card_apps_privacy", contentType = "card") {
                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        SectionTitleRow(Icons.Filled.Tune, "Tracked Apps & Lock-Screen Privacy")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Select up to 4 apps to pin on the Eagle Notification Card (leave none selected to show your top active apps automatically):",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (availableApps.isEmpty()) {
                            GlassStatusBadge(
                                label = "No captured apps yet — card auto-populates on first alert",
                                color = glass.accentCyan
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableApps.take(16).forEach { app ->
                                    val isPinned = app.packageName in draftCard.selectedAppPackages
                                    LiquidGlassPill(
                                        text = "${app.appName} (${app.totalCount})",
                                        selected = isPinned,
                                        accentColor = Color(draftCard.gradientPrimaryHex),
                                        onClick = {
                                            val next = if (isPinned) {
                                                draftCard.selectedAppPackages - app.packageName
                                            } else if (draftCard.selectedAppPackages.size < 4) {
                                                draftCard.selectedAppPackages + app.packageName
                                            } else {
                                                draftCard.selectedAppPackages.drop(1) + app.packageName
                                            }
                                            draftCard = draftCard.copy(selectedAppPackages = next)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Show Counts & App Stats",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = "Display captured alert counts next to pinned app badges",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                            Switch(
                                checked = draftCard.showCountsAndStats,
                                onCheckedChange = { draftCard = draftCard.copy(showCountsAndStats = it) }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VisibilityOff,
                                        contentDescription = null,
                                        tint = glass.accentGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Show Latest Sender/Title Preview",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = glass.textPrimary
                                    )
                                }
                                Text(
                                    text = "Off by default for lock-screen privacy. When off, only app counts appear.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                            Switch(
                                checked = draftCard.showPrivatePreview,
                                onCheckedChange = { draftCard = draftCard.copy(showPrivatePreview = it) }
                            )
                        }
                    }
                }

                item(key = "eagle_card_save_cta", contentType = "cta") {
                    LiquidGlassButton(
                        onClick = { onSaveEagleCard(draftCard) },
                        accentColor = Color(draftCard.gradientPrimaryHex),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_save_eagle_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (draftCard.enabled) {
                                "Save & Post Eagle Notification Card"
                            } else {
                                "Save Eagle Card Settings"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(
    draftMode: ThemeMode,
    draft: ThemeCustomizationConfig
) {
    val primary = Color(draft.primaryColorHex)
    val secondary = Color(draft.secondaryColorHex)
    val isDarkPreview = draftMode != ThemeMode.LIGHT
    val corner = RoundedCornerShape(draft.cardCornerRadiusDp.dp)
    val fillColor = if (isDarkPreview) {
        Color(0xFF0A1429).copy(alpha = (0.28f + draft.glassTransparency).coerceIn(0.24f, 0.78f))
    } else {
        Color(0xFFEAF5FF).copy(alpha = draft.glassTransparency.coerceIn(0.08f, 0.44f))
    }
    val textMain = if (isDarkPreview) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textSub = if (isDarkPreview) Color(0xFFCBD5E1) else Color(0xFF475569)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(corner)
            .background(
                Brush.linearGradient(
                    listOf(
                        if (isDarkPreview) Color(0xFF040B1A) else Color(0xFFD6EEFF),
                        primary.copy(alpha = 0.34f),
                        secondary.copy(alpha = 0.22f)
                    )
                )
            )
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(corner)
                .background(fillColor)
                .border(
                    width = 1.1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = (0.35f + 0.6f * draft.edgeHighlightIntensity).coerceIn(0.3f, 0.96f)),
                            primary.copy(alpha = 0.55f),
                            secondary.copy(alpha = 0.35f)
                        )
                    ),
                    shape = corner
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Liquid Glass Preview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textMain
                    )
                    GlassStatusBadge(
                        label = "${draft.fontChoice.label} • ${draft.cardCornerRadiusDp}dp",
                        color = primary
                    )
                }
                Text(
                    text = "${draftMode.label} • ${draft.wallpaperPreset.label} • ${draft.dockStyle.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSub
                )
            }
        }
    }
}

@Composable
private fun EagleNotificationCardLivePreview(
    config: EagleNotificationCardConfig,
    availableApps: List<AppNotificationSummary>
) {
    val startColor = Color(config.gradientPrimaryHex)
    val endColor = Color(config.gradientSecondaryHex)
    val bgBrush = when (config.wingGradientDirection) {
        WingGradientDirection.LEFT_TO_RIGHT -> Brush.horizontalGradient(listOf(startColor, endColor))
        WingGradientDirection.RIGHT_TO_LEFT -> Brush.horizontalGradient(listOf(endColor, startColor))
        WingGradientDirection.RADIAL_GLOW -> Brush.linearGradient(listOf(startColor, endColor, startColor.copy(alpha = 0.85f)))
    }
    val chosenApps = remember(config.selectedAppPackages, availableApps) {
        if (config.selectedAppPackages.isNotEmpty()) {
            val map = availableApps.associateBy { it.packageName }
            config.selectedAppPackages.mapNotNull { pkg ->
                map[pkg] ?: AppNotificationSummary(pkg, pkg.substringAfterLast('.'), 0, 0, 0L, 0)
            }
        } else {
            availableApps.take(3)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(bgBrush)
            .border(
                1.2.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.72f), startColor.copy(alpha = 0.5f))),
                RoundedCornerShape(24.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (config.eaglePosition == EaglePosition.LEFT) {
                EaglePreviewCrest(config.eagleArtworkStyle)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (config.showCountsAndStats) {
                        Text(
                            text = "${availableApps.sumOf { it.totalCount }} alerts",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE0F2FE),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (config.cardSize != EagleCardSize.COMPACT) {
                    Text(
                        text = if (config.showPrivatePreview) {
                            "Latest sender & title preview visible on card"
                        } else {
                            "Lock-screen privacy active • Counts only"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (chosenApps.isEmpty()) {
                        Text(
                            text = "Tap to open EagleMira Vault",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    } else {
                        chosenApps.take(if (config.cardSize == EagleCardSize.EXPANDED) 4 else 3).forEach { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                AppAvatarBadge(
                                    packageName = app.packageName,
                                    appName = app.appName,
                                    size = 18.dp
                                )
                                Text(
                                    text = if (config.showCountsAndStats) "${app.appName.take(8)} ${app.totalCount}" else app.appName.take(8),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (config.eaglePosition == EaglePosition.RIGHT) {
                EaglePreviewCrest(config.eagleArtworkStyle)
            }
        }
    }
}

@Composable
private fun EaglePreviewCrest(style: EagleArtworkStyle) {
    val resId = if (style == EagleArtworkStyle.CREST_MINIMAL) {
        R.drawable.ic_eagle_crest_vector
    } else {
        R.drawable.ic_launcher_art
    }
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.1.dp, Color.White.copy(alpha = 0.70f), RoundedCornerShape(16.dp))
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = "Eagle Notification Crest",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun SectionTitleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    val glass = LocalLiquidGlass.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glass.accentCyan,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = glass.textPrimary
        )
    }
}

@Composable
private fun ColorSwatchDot(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.2.dp else 1.dp,
                    color = if (selected) Color.White else glass.glassBorderShadow,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = label,
                    tint = Color(0xFF040914),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) glass.textPrimary else glass.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    onValueChange: (Float) -> Unit
) {
    val glass = LocalLiquidGlass.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = glass.textPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = glass.innerSheen
            )
        )
    }
}
