package com.example.ui.screens

import android.os.Build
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.ThemeMode
import com.example.ui.components.BrandHeader
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LiquidGlassOutlinedButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.util.NotificationAccessIntents
import com.example.ui.viewmodel.PrivacyUiState

@Composable
fun PrivacyScreen(
    uiState: PrivacyUiState,
    bottomContentPadding: Dp,
    onRequestPostNotificationPermission: () -> Unit,
    onSetCaptureEnabled: (Boolean) -> Unit,
    onSetIgnoreOngoing: (Boolean) -> Unit,
    onSetRedactOtp: (Boolean) -> Unit,
    onSetMaskPreviews: (Boolean) -> Unit,
    onSetInAppAnimationsEnabled: (Boolean) -> Unit = {},
    onSetOutsideGlassBannerEnabled: (Boolean) -> Unit = {},
    onSetScreenPrivacyEnabled: (Boolean) -> Unit = {},
    onSetRetentionDays: (Int) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onConfigurePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onClearNonStarred: () -> Unit,
    onWipeAll: () -> Unit,
    onOpenStudio: () -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = bottomContentPadding + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "privacy_header", contentType = "header") {
                BrandHeader(
                    subtitleTag = stringResource(R.string.privacy_subtitle)
                )
            }

            // EagleMira Theme & Liquid Notification Card Studio Entry
            item(key = "studio_launch_card", contentType = "glass_card") {
                LiquidGlassCard(
                    elevated = true,
                    accentBorderColor = glass.accentCyan.copy(alpha = 0.65f),
                    onClick = onOpenStudio,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_open_studio_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = glass.accentCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.studio_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                            Text(
                                text = "Customize wallpapers, Liquid Glass, fonts & Eagle Liquid Notification Card",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                        LiquidGlassPill(
                            text = "Open Studio",
                            selected = true,
                            accentColor = glass.accentCyan,
                            onClick = onOpenStudio
                        )
                    }
                }
            }

            // Android 13 & Listener Permissions Diagnostics
            item(key = "permissions_card", contentType = "glass_card") {
                LiquidGlassCard(
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "System Permissions (Android 13+ Ready)",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notification Listener Access",
                                style = MaterialTheme.typography.bodyLarge,
                                color = glass.textPrimary
                            )
                            Text(
                                text = if (uiState.isListenerEnabled) {
                                    "Service bound and listening locally"
                                } else {
                                    "Required to archive incoming notifications"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        LiquidGlassPill(
                            text = if (uiState.isListenerEnabled) "Active" else "Enable",
                            selected = !uiState.isListenerEnabled,
                            accentColor = if (uiState.isListenerEnabled) glass.statusSuccess else glass.statusWarning,
                            onClick = {
                                NotificationAccessIntents.openNotificationListenerSettings(context)
                            },
                            modifier = Modifier.testTag("privacy_enable_listener_pill")
                        )
                    }

                    if (!uiState.isListenerEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Android 13 Restricted Settings: If toggle is greyed out after sideloading, tap Enable once, go back, tap Open App Info → ⋮ (top right) → Allow restricted settings, then enable Notification Access.",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentGold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LiquidGlassOutlinedButton(
                            onClick = {
                                NotificationAccessIntents.openAppDetailsForRestrictedSettings(context)
                            },
                            accentColor = glass.accentGold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("privacy_open_app_info_button")
                        ) {
                            Text(
                                text = "Open App Info (Allow Restricted Settings)",
                                color = glass.textPrimary
                            )
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Android 13 Post Notifications",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = if (uiState.hasPostNotificationPermission) {
                                        "Runtime alert permission granted"
                                    } else {
                                        "Needed for diagnostic capture verification"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (uiState.hasPostNotificationPermission) {
                                GlassStatusBadge(
                                    label = "Granted",
                                    color = glass.statusSuccess
                                )
                            } else {
                                LiquidGlassPill(
                                    text = "Allow",
                                    selected = true,
                                    accentColor = glass.accentCyan,
                                    onClick = onRequestPostNotificationPermission
                                )
                            }
                        }
                    }
                }
            }

            // Vault Lock & Privacy Shield Toggles
            item(key = "shield_toggles", contentType = "glass_card") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Privacy Shield",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    PrivacyToggleRow(
                        icon = Icons.Filled.NotificationsActive,
                        title = "All-App Archival Capture",
                        subtitle = "Pause or resume saving new incoming notifications",
                        checked = uiState.privacySettings.isCaptureEnabled,
                        onCheckedChange = onSetCaptureEnabled,
                        testTag = "toggle_capture_enabled"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    PrivacyToggleRow(
                        icon = Icons.Filled.VisibilityOff,
                        title = "Incognito Preview Masking",
                        subtitle = "Hide notification message bodies in the feed until tapped",
                        checked = uiState.privacySettings.maskPreviewsInList,
                        onCheckedChange = onSetMaskPreviews,
                        testTag = "toggle_mask_previews"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    PrivacyToggleRow(
                        icon = Icons.Filled.Security,
                        title = "OTP & Card Auto-Redaction",
                        subtitle = "Mask 4–8 digit verification codes & card numbers before storing",
                        checked = uiState.privacySettings.redactOtpAndSecrets,
                        onCheckedChange = onSetRedactOtp,
                        testTag = "toggle_redact_otp"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    PrivacyToggleRow(
                        icon = Icons.Filled.Shield,
                        title = "Ignore Ongoing Alerts",
                        subtitle = "Skip persistent music controls, calls, and download bars",
                        checked = uiState.privacySettings.ignoreOngoing,
                        onCheckedChange = onSetIgnoreOngoing,
                        testTag = "toggle_ignore_ongoing"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    PrivacyToggleRow(
                        icon = Icons.Filled.Screenshot,
                        title = "Recent Apps & Screenshot Privacy",
                        subtitle = "Enable Android FLAG_SECURE to hide screen previews in Recents and block screenshots",
                        checked = uiState.privacySettings.screenPrivacyEnabled,
                        onCheckedChange = onSetScreenPrivacyEnabled,
                        testTag = "toggle_screen_privacy"
                    )
                }
            }

            // Dual Notification Animation Controls (Inside Water Drop + Outside Glass Banner)
            item(key = "animations_card", contentType = "glass_card") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Live Notification Animations",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    PrivacyToggleRow(
                        icon = Icons.Filled.WaterDrop,
                        title = "In-App Water Drop Reveal",
                        subtitle = "Show droplet ripple into Liquid Glass card inside EagleMira (auto-simplifies on Battery Saver)",
                        checked = uiState.privacySettings.inAppAnimationsEnabled,
                        onCheckedChange = onSetInAppAnimationsEnabled,
                        testTag = "toggle_in_app_animations"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    PrivacyToggleRow(
                        icon = Icons.Filled.Layers,
                        title = "Outside-App Floating Glass Banner",
                        subtitle = "Optional floating Liquid Glass banner outside EagleMira (never displays photo thumbnails)",
                        checked = uiState.privacySettings.outsideGlassBannerEnabled,
                        onCheckedChange = onSetOutsideGlassBannerEnabled,
                        testTag = "toggle_outside_glass_banner"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Display Over Other Apps Permission",
                                style = MaterialTheme.typography.bodyLarge,
                                color = glass.textPrimary
                            )
                            Text(
                                text = if (uiState.hasOverlayPermission) {
                                    "Overlay permission granted for outside banner"
                                } else {
                                    "Required only if you enable the outside floating banner"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (uiState.hasOverlayPermission) {
                            GlassStatusBadge(
                                label = "Granted",
                                color = glass.statusSuccess
                            )
                        } else {
                            LiquidGlassPill(
                                text = "Allow Overlay",
                                selected = uiState.privacySettings.outsideGlassBannerEnabled,
                                accentColor = glass.accentCyan,
                                onClick = {
                                    NotificationAccessIntents.openOverlayPermissionSettings(context)
                                },
                                modifier = Modifier.testTag("grant_overlay_permission_pill")
                            )
                        }
                    }
                }
            }

            // Infinix / XOS Battery & Listener Reliability Guide
            item(key = "battery_guide_card", contentType = "glass_card") {
                LiquidGlassCard(
                    accentBorderColor = glass.accentCyan.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BatteryChargingFull,
                            contentDescription = null,
                            tint = glass.accentCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Infinix / XOS Battery Reliability",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "EagleMira uses Android's event-driven NotificationListenerService (no background polling or wake locks). To prevent XOS 13 from sleeping the listener:\n• Set Battery optimization to Unrestricted / Don't optimize.\n• In Phone Master → Power Marathon / Auto-Start, allow EagleMira Noti-Vault.\n• Lock EagleMira in Recent Apps if XOS clears background tasks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LiquidGlassOutlinedButton(
                        onClick = {
                            NotificationAccessIntents.openBatteryOptimizationSettings(context)
                        },
                        accentColor = glass.accentCyan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_battery_settings_button")
                    ) {
                        Text(
                            text = "Open Battery Optimization Settings",
                            color = glass.textPrimary
                        )
                    }
                }
            }

            // Vault PIN Lock Card
            item(key = "pin_lock_card", contentType = "glass_card") {
                LiquidGlassCard(
                    accentBorderColor = if (uiState.privacySettings.hasPinConfigured) glass.accentCyan else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = glass.accentGold
                            )
                            Column {
                                Text(
                                    text = "Vault PIN Lock",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = if (uiState.privacySettings.hasPinConfigured) {
                                        "PBKDF2-HMAC-SHA256 PIN active"
                                    } else {
                                        "Require a 4–6 digit PIN when opening the vault"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (uiState.privacySettings.hasPinConfigured) {
                            LiquidGlassPill(
                                text = "Disable",
                                selected = false,
                                accentColor = glass.statusDanger,
                                onClick = onDisablePin
                            )
                        } else {
                            LiquidGlassPill(
                                text = "Set PIN",
                                selected = true,
                                accentColor = glass.accentCyan,
                                onClick = { showPinSetupDialog = true },
                                modifier = Modifier.testTag("setup_pin_button")
                            )
                        }
                    }
                }
            }

            // Retention Policy & Liquid Glass Theme
            item(key = "retention_theme_card", contentType = "glass_card") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Auto-Purge Retention Window",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "Starred notifications are always protected from auto-purge.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val retentionOptions = remember {
                        listOf(7 to "7 Days", 30 to "30 Days", 90 to "90 Days", 0 to "Forever")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        retentionOptions.forEach { (days, label) ->
                            LiquidGlassPill(
                                text = label,
                                selected = uiState.privacySettings.retentionDays == days,
                                accentColor = glass.accentIndigo,
                                onClick = { onSetRetentionDays(days) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = glass.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Dynamic Liquid Glass Surface",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                    }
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
                                selected = uiState.privacySettings.themeMode == mode,
                                accentColor = glass.accentGold,
                                onClick = { onSetThemeMode(mode) }
                            )
                        }
                    }
                }
            }

            // Data Hygiene
            item(key = "hygiene_card", contentType = "glass_card") {
                LiquidGlassCard(
                    accentBorderColor = glass.statusDanger,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Local Data Hygiene",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassOutlinedButton(
                            onClick = onClearNonStarred,
                            accentColor = if (glass.isDark) glass.glassBorderHighlight else glass.accentCyan.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Clear Unstarred",
                                color = glass.textPrimary
                            )
                        }
                        LiquidGlassButton(
                            onClick = { showWipeConfirmDialog = true },
                            accentColor = glass.statusDanger,
                            contentColor = Color.White,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wipe Vault")
                        }
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        val isValid = pin.length in 4..6 && pin.all { it.isDigit() } && pin == confirmPin

        LiquidGlassDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = "Configure Vault PIN",
            subtitle = "Choose a 4 to 6 digit numeric PIN to lock EagleMira Noti-Vault.",
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        onConfigurePin(pin)
                        showPinSetupDialog = false
                    },
                    enabled = isValid
                ) {
                    Text("Enable PIN")
                }
            },
            dismissButton = {
                LiquidGlassOutlinedButton(onClick = { showPinSetupDialog = false }) {
                    Text("Cancel", color = glass.textPrimary)
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val fieldBorderUnfocused = if (glass.isDark) glass.glassBorderHighlight else glass.accentCyan.copy(alpha = 0.48f)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("PIN (4–6 digits)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = glass.accentCyan,
                        unfocusedBorderColor = fieldBorderUnfocused,
                        focusedLabelColor = glass.accentCyan,
                        unfocusedLabelColor = glass.textSecondary,
                        cursorColor = glass.accentCyan,
                        focusedTextColor = glass.textPrimary,
                        unfocusedTextColor = glass.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("Confirm PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = glass.accentCyan,
                        unfocusedBorderColor = fieldBorderUnfocused,
                        focusedLabelColor = glass.accentCyan,
                        unfocusedLabelColor = glass.textSecondary,
                        cursorColor = glass.accentCyan,
                        focusedTextColor = glass.textPrimary,
                        unfocusedTextColor = glass.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showWipeConfirmDialog) {
        LiquidGlassDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            title = "Wipe Entire Local Vault?",
            subtitle = "This permanently deletes all locally stored notifications, including starred items. Export a snapshot first if you want a backup.",
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        onWipeAll()
                        showWipeConfirmDialog = false
                    },
                    accentColor = glass.statusDanger,
                    contentColor = Color.White
                ) {
                    Text("Wipe All")
                }
            },
            dismissButton = {
                LiquidGlassOutlinedButton(onClick = { showWipeConfirmDialog = false }) {
                    Text("Cancel", color = glass.textPrimary)
                }
            }
        ) {}
    }
}

@Composable
private fun PrivacyToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) glass.accentCyan else glass.textSecondary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = glass.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = glass.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (glass.isDark) Color(0xFF040914) else Color.White,
                checkedTrackColor = glass.accentCyan
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
