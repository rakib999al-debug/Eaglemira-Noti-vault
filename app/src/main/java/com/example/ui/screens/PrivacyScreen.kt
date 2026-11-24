package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.viewmodel.VaultUiState

@Composable
fun PrivacyScreen(
    uiState: VaultUiState,
    bottomContentPadding: Dp,
    onRequestPostNotificationPermission: () -> Unit,
    onSetCaptureEnabled: (Boolean) -> Unit,
    onSetIgnoreOngoing: (Boolean) -> Unit,
    onSetRedactOtp: (Boolean) -> Unit,
    onSetMaskPreviews: (Boolean) -> Unit,
    onSetRetentionDays: (Int) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onConfigurePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onClearNonStarred: () -> Unit,
    onWipeAll: () -> Unit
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
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = bottomContentPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "privacy_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.privacy_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.privacy_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }
            }

            // Android 13 & Listener Permissions Diagnostics
            item(key = "permissions_card") {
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
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                )
                            }
                        )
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
            item(key = "shield_toggles") {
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
                }
            }

            // Vault PIN Lock Card
            item(key = "pin_lock_card") {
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
                                tint = glass.accentCyan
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiquidGlassPill(
                                    text = "Disable",
                                    selected = false,
                                    accentColor = glass.statusDanger,
                                    onClick = onDisablePin
                                )
                            }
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
            item(key = "retention_theme_card") {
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
                    val retentionOptions = listOf(7 to "7 Days", 30 to "30 Days", 90 to "90 Days", 0 to "Forever")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(retentionOptions) { (days, label) ->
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
                            tint = glass.accentViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Dynamic Liquid Glass Surface",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeMode.entries) { mode ->
                            LiquidGlassPill(
                                text = mode.label,
                                selected = uiState.privacySettings.themeMode == mode,
                                accentColor = glass.accentViolet,
                                onClick = { onSetThemeMode(mode) }
                            )
                        }
                    }
                }
            }

            // Data Hygiene
            item(key = "hygiene_card") {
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
                        OutlinedButton(
                            onClick = onClearNonStarred,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Clear Unstarred",
                                color = glass.textPrimary
                            )
                        }
                        Button(
                            onClick = { showWipeConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = glass.statusDanger,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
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

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("Configure Vault PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a 4 to 6 digit numeric PIN to lock EagleMira Noti-Vault.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                        label = { Text("PIN (4–6 digits)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirm PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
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
                TextButton(onClick = { showPinSetupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            title = { Text("Wipe Entire Local Vault?") },
            text = {
                Text("This permanently deletes all locally stored notifications, including starred items. Export a snapshot first if you want a backup.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onWipeAll()
                        showWipeConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.statusDanger)
                ) {
                    Text("Wipe All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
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
                checkedThumbColor = Color(0xFF050A18),
                checkedTrackColor = glass.accentCyan
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
