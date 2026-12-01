package com.example.data.preferences

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.VaultCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "notivault_privacy_prefs")

enum class ThemeMode(val label: String) {
    DARK("Liquid Dark"),
    LIGHT("Crystal Light"),
    SYSTEM("Match System")
}

enum class VaultFontChoice(val key: String, val label: String) {
    EAGLE_DEFAULT("eagle_default", "Eagle Signature"),
    OUTFIT("outfit", "Liquid Outfit"),
    PLUS_JAKARTA("plus_jakarta", "Crystal Jakarta"),
    PLAYFAIR("playfair", "Mi.Ra Serif"),
    JETBRAINS_MONO("jetbrains_mono", "Vault Mono");

    companion object {
        fun fromKey(key: String?): VaultFontChoice =
            entries.firstOrNull { it.key == key } ?: EAGLE_DEFAULT
    }
}

enum class WallpaperPreset(val key: String, val label: String) {
    EAGLE_CLASSIC("eagle_classic", "Majestic Eagle"),
    OCEAN_GLASS("ocean_glass", "Ocean Sapphire"),
    SILVER_SKY("silver_sky", "Crystal Silver"),
    MIDNIGHT_AURORA("midnight_aurora", "Midnight Aurora"),
    CUSTOM_PHOTO("custom_photo", "Custom Photo");

    companion object {
        fun fromKey(key: String?): WallpaperPreset =
            entries.firstOrNull { it.key == key } ?: EAGLE_CLASSIC
    }
}

enum class EagleArtworkStyle(val key: String, val label: String) {
    CLASSIC("classic", "Classic Majestic"),
    BLUE_WING_GLOW("blue_wing_glow", "Blue Wing Aura"),
    CRYSTAL_PLATINUM("crystal_platinum", "Crystal Silver"),
    CREST_MINIMAL("crest_minimal", "Minimal Crest");

    companion object {
        fun fromKey(key: String?): EagleArtworkStyle =
            entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}

enum class DockStyle(val key: String, val label: String) {
    FLOATING_CAPSULE("floating_capsule", "Floating Capsule"),
    COMPACT_GLASS("compact_glass", "Compact Pill"),
    EDGE_FROST("edge_frost", "Wide Dock");

    companion object {
        fun fromKey(key: String?): DockStyle =
            entries.firstOrNull { it.key == key } ?: FLOATING_CAPSULE
    }
}

enum class EaglePosition(val key: String, val label: String) {
    LEFT("left", "Left Wing"),
    RIGHT("right", "Right Wing");

    companion object {
        fun fromKey(key: String?): EaglePosition =
            entries.firstOrNull { it.key == key } ?: LEFT
    }
}

enum class WingGradientDirection(val key: String, val label: String) {
    LEFT_TO_RIGHT("ltr", "Left → Right"),
    RIGHT_TO_LEFT("rtl", "Right → Left"),
    RADIAL_GLOW("radial", "Wing Glow");

    companion object {
        fun fromKey(key: String?): WingGradientDirection =
            entries.firstOrNull { it.key == key } ?: LEFT_TO_RIGHT
    }
}

enum class EagleCardSize(val key: String, val label: String) {
    COMPACT("compact", "Compact"),
    STANDARD("standard", "Standard"),
    EXPANDED("expanded", "Expanded");

    companion object {
        fun fromKey(key: String?): EagleCardSize =
            entries.firstOrNull { it.key == key } ?: STANDARD
    }
}

@Immutable
data class ThemeCustomizationConfig(
    val primaryColorHex: Long = 0xFF38BDF8L,
    val secondaryColorHex: Long = 0xFFF5C451L,
    val accentColorHex: Long = 0xFF0284C7L,
    val gradientStartHex: Long = 0xFF0EA5E9L,
    val gradientEndHex: Long = 0xFF2563EBL,
    val fontChoice: VaultFontChoice = VaultFontChoice.EAGLE_DEFAULT,
    val fontScale: Float = 1.0f,
    val glassTransparency: Float = 0.14f,
    val blurIntensity: Float = 0.65f,
    val reflectionIntensity: Float = 0.75f,
    val edgeHighlightIntensity: Float = 0.85f,
    val dockStyle: DockStyle = DockStyle.FLOATING_CAPSULE,
    val dockTransparency: Float = 0.14f,
    val cardCornerRadiusDp: Int = 26,
    val cardElevationDepth: Float = 0.75f,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.EAGLE_CLASSIC,
    val customWallpaperPath: String? = null,
    val eagleArtworkStyle: EagleArtworkStyle = EagleArtworkStyle.CLASSIC
)

@Immutable
data class EagleNotificationCardConfig(
    val enabled: Boolean = false,
    val eaglePosition: EaglePosition = EaglePosition.LEFT,
    val eagleArtworkStyle: EagleArtworkStyle = EagleArtworkStyle.BLUE_WING_GLOW,
    val wingGradientDirection: WingGradientDirection = WingGradientDirection.LEFT_TO_RIGHT,
    val gradientPrimaryHex: Long = 0xFF0284C7L,
    val gradientSecondaryHex: Long = 0xFF1E40AFL,
    val glassTransparency: Float = 0.24f,
    val blurIntensity: Float = 0.65f,
    val cardSize: EagleCardSize = EagleCardSize.STANDARD,
    val selectedAppPackages: List<String> = emptyList(),
    val showCountsAndStats: Boolean = true,
    val showPrivatePreview: Boolean = false
)

@Immutable
data class PrivacySettings(
    val isCaptureEnabled: Boolean = true,
    val ignoreOngoing: Boolean = true,
    val redactOtpAndSecrets: Boolean = false,
    val maskPreviewsInList: Boolean = false,
    val retentionDays: Int = 30,
    val deviceSyncName: String = Build.MODEL.orEmpty().ifBlank { "Android Device" },
    val privacyLockEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val lastBackupTimestamp: Long = 0L,
    val lastBackupCount: Int = 0,
    val googleAccountEmail: String? = null,
    val googleAccountName: String? = null,
    val lastDriveBackupTimestamp: Long = 0L,
    val lastDriveBackupFileName: String? = null,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val inAppAnimationsEnabled: Boolean = true,
    val outsideGlassBannerEnabled: Boolean = false,
    val screenPrivacyEnabled: Boolean = true,
    val themeCustomization: ThemeCustomizationConfig = ThemeCustomizationConfig(),
    val eagleNotificationCard: EagleNotificationCardConfig = EagleNotificationCardConfig()
)

class PrivacyPreferences(private val context: Context) {

    private object Keys {
        val CAPTURE_ENABLED = booleanPreferencesKey("capture_enabled")
        val IGNORE_ONGOING = booleanPreferencesKey("ignore_ongoing")
        val REDACT_OTP = booleanPreferencesKey("redact_otp")
        val MASK_PREVIEWS = booleanPreferencesKey("mask_previews")
        val RETENTION_DAYS = intPreferencesKey("retention_days")
        val DEVICE_SYNC_NAME = stringPreferencesKey("device_sync_name")
        val PRIVACY_LOCK_ENABLED = booleanPreferencesKey("privacy_lock_enabled")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val LAST_BACKUP_COUNT = intPreferencesKey("last_backup_count")
        val GOOGLE_ACCOUNT_EMAIL = stringPreferencesKey("google_account_email")
        val GOOGLE_ACCOUNT_NAME = stringPreferencesKey("google_account_name")
        val LAST_DRIVE_BACKUP_TIMESTAMP = longPreferencesKey("last_drive_backup_timestamp")
        val LAST_DRIVE_BACKUP_FILE = stringPreferencesKey("last_drive_backup_file")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IN_APP_ANIMATIONS_ENABLED = booleanPreferencesKey("in_app_animations_enabled")
        val OUTSIDE_GLASS_BANNER_ENABLED = booleanPreferencesKey("outside_glass_banner_enabled")
        val SCREEN_PRIVACY_ENABLED = booleanPreferencesKey("screen_privacy_enabled")

        // Theme Studio Keys
        val THEME_PRIMARY_HEX = longPreferencesKey("theme_primary_hex")
        val THEME_SECONDARY_HEX = longPreferencesKey("theme_secondary_hex")
        val THEME_ACCENT_HEX = longPreferencesKey("theme_accent_hex")
        val THEME_GRADIENT_START_HEX = longPreferencesKey("theme_gradient_start_hex")
        val THEME_GRADIENT_END_HEX = longPreferencesKey("theme_gradient_end_hex")
        val THEME_FONT_CHOICE = stringPreferencesKey("theme_font_choice")
        val THEME_FONT_SCALE = floatPreferencesKey("theme_font_scale")
        val THEME_GLASS_TRANSPARENCY = floatPreferencesKey("theme_glass_transparency")
        val THEME_BLUR_INTENSITY = floatPreferencesKey("theme_blur_intensity")
        val THEME_REFLECTION_INTENSITY = floatPreferencesKey("theme_reflection_intensity")
        val THEME_EDGE_HIGHLIGHT_INTENSITY = floatPreferencesKey("theme_edge_highlight_intensity")
        val THEME_DOCK_STYLE = stringPreferencesKey("theme_dock_style")
        val THEME_DOCK_TRANSPARENCY = floatPreferencesKey("theme_dock_transparency")
        val THEME_CARD_CORNER_DP = intPreferencesKey("theme_card_corner_dp")
        val THEME_CARD_ELEVATION = floatPreferencesKey("theme_card_elevation")
        val THEME_WALLPAPER_PRESET = stringPreferencesKey("theme_wallpaper_preset")
        val THEME_CUSTOM_WALLPAPER_PATH = stringPreferencesKey("theme_custom_wallpaper_path")
        val THEME_EAGLE_ARTWORK = stringPreferencesKey("theme_eagle_artwork")

        // Eagle Liquid Notification Card Keys
        val CARD_ENABLED = booleanPreferencesKey("eagle_card_enabled")
        val CARD_EAGLE_POSITION = stringPreferencesKey("eagle_card_position")
        val CARD_EAGLE_ARTWORK = stringPreferencesKey("eagle_card_artwork")
        val CARD_WING_DIRECTION = stringPreferencesKey("eagle_card_wing_direction")
        val CARD_GRADIENT_PRIMARY = longPreferencesKey("eagle_card_gradient_primary")
        val CARD_GRADIENT_SECONDARY = longPreferencesKey("eagle_card_gradient_secondary")
        val CARD_GLASS_TRANSPARENCY = floatPreferencesKey("eagle_card_glass_transparency")
        val CARD_BLUR_INTENSITY = floatPreferencesKey("eagle_card_blur_intensity")
        val CARD_SIZE = stringPreferencesKey("eagle_card_size")
        val CARD_SELECTED_PACKAGES = stringPreferencesKey("eagle_card_selected_packages")
        val CARD_SHOW_COUNTS = booleanPreferencesKey("eagle_card_show_counts")
        val CARD_SHOW_PREVIEW = booleanPreferencesKey("eagle_card_show_preview")
    }

    val settingsFlow: Flow<PrivacySettings> = context.vaultDataStore.data.map { prefs ->
        val pinHash = prefs[Keys.VAULT_PIN_HASH]
        val pinSalt = prefs[Keys.VAULT_PIN_SALT]
        val hasPin = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name

        val themeCustomization = ThemeCustomizationConfig(
            primaryColorHex = prefs[Keys.THEME_PRIMARY_HEX] ?: 0xFF38BDF8L,
            secondaryColorHex = prefs[Keys.THEME_SECONDARY_HEX] ?: 0xFFF5C451L,
            accentColorHex = prefs[Keys.THEME_ACCENT_HEX] ?: 0xFF0284C7L,
            gradientStartHex = prefs[Keys.THEME_GRADIENT_START_HEX] ?: 0xFF0EA5E9L,
            gradientEndHex = prefs[Keys.THEME_GRADIENT_END_HEX] ?: 0xFF2563EBL,
            fontChoice = VaultFontChoice.fromKey(prefs[Keys.THEME_FONT_CHOICE]),
            fontScale = (prefs[Keys.THEME_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.20f),
            glassTransparency = (prefs[Keys.THEME_GLASS_TRANSPARENCY] ?: 0.14f).coerceIn(0.06f, 0.45f),
            blurIntensity = (prefs[Keys.THEME_BLUR_INTENSITY] ?: 0.65f).coerceIn(0f, 1f),
            reflectionIntensity = (prefs[Keys.THEME_REFLECTION_INTENSITY] ?: 0.75f).coerceIn(0f, 1f),
            edgeHighlightIntensity = (prefs[Keys.THEME_EDGE_HIGHLIGHT_INTENSITY] ?: 0.85f).coerceIn(0f, 1f),
            dockStyle = DockStyle.fromKey(prefs[Keys.THEME_DOCK_STYLE]),
            dockTransparency = (prefs[Keys.THEME_DOCK_TRANSPARENCY] ?: 0.14f).coerceIn(0.06f, 0.48f),
            cardCornerRadiusDp = (prefs[Keys.THEME_CARD_CORNER_DP] ?: 26).coerceIn(14, 32),
            cardElevationDepth = (prefs[Keys.THEME_CARD_ELEVATION] ?: 0.75f).coerceIn(0f, 1f),
            wallpaperPreset = WallpaperPreset.fromKey(prefs[Keys.THEME_WALLPAPER_PRESET]),
            customWallpaperPath = prefs[Keys.THEME_CUSTOM_WALLPAPER_PATH],
            eagleArtworkStyle = EagleArtworkStyle.fromKey(prefs[Keys.THEME_EAGLE_ARTWORK])
        )

        val selectedPackagesRaw = prefs[Keys.CARD_SELECTED_PACKAGES].orEmpty()
        val selectedPackages = if (selectedPackagesRaw.isBlank()) {
            emptyList()
        } else {
            selectedPackagesRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        }

        val eagleCard = EagleNotificationCardConfig(
            enabled = prefs[Keys.CARD_ENABLED] ?: false,
            eaglePosition = EaglePosition.fromKey(prefs[Keys.CARD_EAGLE_POSITION]),
            eagleArtworkStyle = EagleArtworkStyle.fromKey(prefs[Keys.CARD_EAGLE_ARTWORK] ?: EagleArtworkStyle.BLUE_WING_GLOW.key),
            wingGradientDirection = WingGradientDirection.fromKey(prefs[Keys.CARD_WING_DIRECTION]),
            gradientPrimaryHex = prefs[Keys.CARD_GRADIENT_PRIMARY] ?: 0xFF0284C7L,
            gradientSecondaryHex = prefs[Keys.CARD_GRADIENT_SECONDARY] ?: 0xFF1E40AFL,
            glassTransparency = (prefs[Keys.CARD_GLASS_TRANSPARENCY] ?: 0.24f).coerceIn(0.10f, 0.55f),
            blurIntensity = (prefs[Keys.CARD_BLUR_INTENSITY] ?: 0.65f).coerceIn(0f, 1f),
            cardSize = EagleCardSize.fromKey(prefs[Keys.CARD_SIZE]),
            selectedAppPackages = selectedPackages,
            showCountsAndStats = prefs[Keys.CARD_SHOW_COUNTS] ?: true,
            showPrivatePreview = prefs[Keys.CARD_SHOW_PREVIEW] ?: false
        )

        PrivacySettings(
            isCaptureEnabled = prefs[Keys.CAPTURE_ENABLED] ?: true,
            ignoreOngoing = prefs[Keys.IGNORE_ONGOING] ?: true,
            redactOtpAndSecrets = prefs[Keys.REDACT_OTP] ?: false,
            maskPreviewsInList = prefs[Keys.MASK_PREVIEWS] ?: false,
            retentionDays = prefs[Keys.RETENTION_DAYS] ?: 30,
            deviceSyncName = prefs[Keys.DEVICE_SYNC_NAME] ?: Build.MODEL.orEmpty().ifBlank { "Android Device" },
            privacyLockEnabled = (prefs[Keys.PRIVACY_LOCK_ENABLED] ?: false) && hasPin,
            hasPinConfigured = hasPin,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TIMESTAMP] ?: 0L,
            lastBackupCount = prefs[Keys.LAST_BACKUP_COUNT] ?: 0,
            googleAccountEmail = prefs[Keys.GOOGLE_ACCOUNT_EMAIL],
            googleAccountName = prefs[Keys.GOOGLE_ACCOUNT_NAME],
            lastDriveBackupTimestamp = prefs[Keys.LAST_DRIVE_BACKUP_TIMESTAMP] ?: 0L,
            lastDriveBackupFileName = prefs[Keys.LAST_DRIVE_BACKUP_FILE],
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK),
            inAppAnimationsEnabled = prefs[Keys.IN_APP_ANIMATIONS_ENABLED] ?: true,
            outsideGlassBannerEnabled = prefs[Keys.OUTSIDE_GLASS_BANNER_ENABLED] ?: false,
            screenPrivacyEnabled = prefs[Keys.SCREEN_PRIVACY_ENABLED] ?: true,
            themeCustomization = themeCustomization,
            eagleNotificationCard = eagleCard
        )
    }

    suspend fun getCurrentSettings(): PrivacySettings = settingsFlow.first()

    suspend fun setCaptureEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.CAPTURE_ENABLED] = enabled }
    }

    suspend fun setIgnoreOngoing(ignore: Boolean) {
        context.vaultDataStore.edit { it[Keys.IGNORE_ONGOING] = ignore }
    }

    suspend fun setRedactOtpAndSecrets(redact: Boolean) {
        context.vaultDataStore.edit { it[Keys.REDACT_OTP] = redact }
    }

    suspend fun setMaskPreviewsInList(mask: Boolean) {
        context.vaultDataStore.edit { it[Keys.MASK_PREVIEWS] = mask }
    }

    suspend fun setRetentionDays(days: Int) {
        context.vaultDataStore.edit { it[Keys.RETENTION_DAYS] = days }
    }

    suspend fun setDeviceSyncName(name: String) {
        val sanitized = name.trim().take(40).ifBlank { Build.MODEL.orEmpty().ifBlank { "Android Device" } }
        context.vaultDataStore.edit { it[Keys.DEVICE_SYNC_NAME] = sanitized }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vaultDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setInAppAnimationsEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.IN_APP_ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setOutsideGlassBannerEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.OUTSIDE_GLASS_BANNER_ENABLED] = enabled }
    }

    suspend fun setScreenPrivacyEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.SCREEN_PRIVACY_ENABLED] = enabled }
    }

    suspend fun saveThemeCustomization(config: ThemeCustomizationConfig, mode: ThemeMode? = null) {
        context.vaultDataStore.edit { prefs ->
            if (mode != null) {
                prefs[Keys.THEME_MODE] = mode.name
            }
            prefs[Keys.THEME_PRIMARY_HEX] = config.primaryColorHex
            prefs[Keys.THEME_SECONDARY_HEX] = config.secondaryColorHex
            prefs[Keys.THEME_ACCENT_HEX] = config.accentColorHex
            prefs[Keys.THEME_GRADIENT_START_HEX] = config.gradientStartHex
            prefs[Keys.THEME_GRADIENT_END_HEX] = config.gradientEndHex
            prefs[Keys.THEME_FONT_CHOICE] = config.fontChoice.key
            prefs[Keys.THEME_FONT_SCALE] = config.fontScale.coerceIn(0.85f, 1.20f)
            prefs[Keys.THEME_GLASS_TRANSPARENCY] = config.glassTransparency.coerceIn(0.06f, 0.45f)
            prefs[Keys.THEME_BLUR_INTENSITY] = config.blurIntensity.coerceIn(0f, 1f)
            prefs[Keys.THEME_REFLECTION_INTENSITY] = config.reflectionIntensity.coerceIn(0f, 1f)
            prefs[Keys.THEME_EDGE_HIGHLIGHT_INTENSITY] = config.edgeHighlightIntensity.coerceIn(0f, 1f)
            prefs[Keys.THEME_DOCK_STYLE] = config.dockStyle.key
            prefs[Keys.THEME_DOCK_TRANSPARENCY] = config.dockTransparency.coerceIn(0.06f, 0.48f)
            prefs[Keys.THEME_CARD_CORNER_DP] = config.cardCornerRadiusDp.coerceIn(14, 32)
            prefs[Keys.THEME_CARD_ELEVATION] = config.cardElevationDepth.coerceIn(0f, 1f)
            prefs[Keys.THEME_WALLPAPER_PRESET] = config.wallpaperPreset.key
            if (!config.customWallpaperPath.isNullOrBlank()) {
                prefs[Keys.THEME_CUSTOM_WALLPAPER_PATH] = config.customWallpaperPath
            } else {
                prefs.remove(Keys.THEME_CUSTOM_WALLPAPER_PATH)
            }
            prefs[Keys.THEME_EAGLE_ARTWORK] = config.eagleArtworkStyle.key
        }
    }

    suspend fun resetThemeCustomization() {
        saveThemeCustomization(ThemeCustomizationConfig())
    }

    suspend fun saveEagleNotificationCard(config: EagleNotificationCardConfig) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.CARD_ENABLED] = config.enabled
            prefs[Keys.CARD_EAGLE_POSITION] = config.eaglePosition.key
            prefs[Keys.CARD_EAGLE_ARTWORK] = config.eagleArtworkStyle.key
            prefs[Keys.CARD_WING_DIRECTION] = config.wingGradientDirection.key
            prefs[Keys.CARD_GRADIENT_PRIMARY] = config.gradientPrimaryHex
            prefs[Keys.CARD_GRADIENT_SECONDARY] = config.gradientSecondaryHex
            prefs[Keys.CARD_GLASS_TRANSPARENCY] = config.glassTransparency.coerceIn(0.10f, 0.55f)
            prefs[Keys.CARD_BLUR_INTENSITY] = config.blurIntensity.coerceIn(0f, 1f)
            prefs[Keys.CARD_SIZE] = config.cardSize.key
            prefs[Keys.CARD_SELECTED_PACKAGES] = config.selectedAppPackages.joinToString(",")
            prefs[Keys.CARD_SHOW_COUNTS] = config.showCountsAndStats
            prefs[Keys.CARD_SHOW_PREVIEW] = config.showPrivatePreview
        }
    }

    suspend fun setVaultPin(pin: String) {
        val salt = VaultCrypto.generateSaltBase64()
        val hash = VaultCrypto.hashPin(pin, salt)
        context.vaultDataStore.edit {
            it[Keys.VAULT_PIN_SALT] = salt
            it[Keys.VAULT_PIN_HASH] = hash
            it[Keys.PRIVACY_LOCK_ENABLED] = true
        }
    }

    suspend fun disableVaultPin() {
        context.vaultDataStore.edit {
            it.remove(Keys.VAULT_PIN_SALT)
            it.remove(Keys.VAULT_PIN_HASH)
            it[Keys.PRIVACY_LOCK_ENABLED] = false
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.vaultDataStore.data.first()
        val salt = prefs[Keys.VAULT_PIN_SALT] ?: return false
        val hash = prefs[Keys.VAULT_PIN_HASH] ?: return false
        return VaultCrypto.verifyPin(pin, salt, hash)
    }

    suspend fun recordBackup(timestamp: Long, count: Int) {
        context.vaultDataStore.edit {
            it[Keys.LAST_BACKUP_TIMESTAMP] = timestamp
            it[Keys.LAST_BACKUP_COUNT] = count
        }
    }

    suspend fun setGoogleAccount(email: String, displayName: String?) {
        context.vaultDataStore.edit {
            it[Keys.GOOGLE_ACCOUNT_EMAIL] = email
            if (!displayName.isNullOrBlank()) {
                it[Keys.GOOGLE_ACCOUNT_NAME] = displayName
            } else {
                it.remove(Keys.GOOGLE_ACCOUNT_NAME)
            }
        }
    }

    suspend fun clearGoogleAccount() {
        context.vaultDataStore.edit {
            it.remove(Keys.GOOGLE_ACCOUNT_EMAIL)
            it.remove(Keys.GOOGLE_ACCOUNT_NAME)
        }
    }

    suspend fun recordDriveBackup(timestamp: Long, fileName: String, count: Int) {
        context.vaultDataStore.edit {
            it[Keys.LAST_DRIVE_BACKUP_TIMESTAMP] = timestamp
            it[Keys.LAST_DRIVE_BACKUP_FILE] = fileName
            it[Keys.LAST_BACKUP_TIMESTAMP] = timestamp
            it[Keys.LAST_BACKUP_COUNT] = count
        }
    }
}
