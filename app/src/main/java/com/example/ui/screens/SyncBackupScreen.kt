package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.backup.DriveSnapshotInfo
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.viewmodel.VaultUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyncBackupScreen(
    uiState: VaultUiState,
    bottomContentPadding: Dp,
    onConnectGoogleAccount: () -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onDriveBackupEncrypted: (passphrase: String) -> Unit,
    onDriveBackupPlain: () -> Unit,
    onRefreshDriveSnapshots: () -> Unit,
    onRestoreDriveSnapshot: (DriveSnapshotInfo) -> Unit,
    onSubmitDriveRestorePassphrase: (passphrase: String) -> Unit,
    onCancelDriveRestorePassphrase: () -> Unit,
    onExportEncryptedRequested: (passphrase: String) -> Unit,
    onExportPlainJsonRequested: () -> Unit,
    onImportSnapshotRequested: () -> Unit,
    onSubmitImportPassphrase: (passphrase: String) -> Unit,
    onCancelImportPassphrase: () -> Unit,
    onUpdateDeviceLabel: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val clipboard = LocalClipboardManager.current

    var showLocalExportPassphraseDialog by remember { mutableStateOf(false) }
    var showDriveExportPassphraseDialog by remember { mutableStateOf(false) }
    var showDeviceRenameDialog by remember { mutableStateOf(false) }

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
            item(key = "sync_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.sync_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.sync_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }
            }

            // Hero Artwork + Vault Telemetry
            item(key = "vault_hero") {
                LiquidGlassCard(
                    elevated = true,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_vault_hero),
                            contentDescription = "Cross-Device Vault Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            glass.backdropBase.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Local Room Vault",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "${uiState.totalCount} records • ${uiState.appSummaries.size} apps indexed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                            }
                            GlassStatusBadge(
                                label = "AES-256-GCM",
                                color = glass.accentCyan,
                                icon = Icons.Filled.EnhancedEncryption
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Devices,
                                    contentDescription = null,
                                    tint = glass.accentIndigo
                                )
                                Column {
                                    Text(
                                        text = "Device Sync Identity",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = glass.textSecondary
                                    )
                                    Text(
                                        text = uiState.privacySettings.deviceSyncName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.textPrimary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showDeviceRenameDialog = true },
                                modifier = Modifier.testTag("edit_device_label_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit device name",
                                    tint = glass.accentCyan
                                )
                            }
                        }

                        val lastDriveText = if (uiState.privacySettings.lastDriveBackupTimestamp > 0L) {
                            val formatted = SimpleDateFormat(
                                "MMM d, yyyy • HH:mm",
                                Locale.getDefault()
                            ).format(Date(uiState.privacySettings.lastDriveBackupTimestamp))
                            "Last Google Drive sync: $formatted"
                        } else if (uiState.privacySettings.lastBackupTimestamp > 0L) {
                            val formatted = SimpleDateFormat(
                                "MMM d, yyyy • HH:mm",
                                Locale.getDefault()
                            ).format(Date(uiState.privacySettings.lastBackupTimestamp))
                            "Last local snapshot: $formatted (${uiState.privacySettings.lastBackupCount} alerts)"
                        } else {
                            "No cloud or local backup exported yet."
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = glass.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = lastDriveText,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                    }
                }
            }

            // Google Drive OAuth Cloud Sync Card
            item(key = "google_drive_card") {
                val signedInEmail = uiState.privacySettings.googleAccountEmail
                LiquidGlassCard(
                    elevated = true,
                    accentBorderColor = if (signedInEmail != null) glass.accentCyan else glass.accentIndigo,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = null,
                                tint = glass.accentCyan,
                                modifier = Modifier.size(30.dp)
                            )
                            Column {
                                Text(
                                    text = "Google Drive Cloud Backup",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = signedInEmail ?: "Sign in & authorize Drive to sync across devices",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (signedInEmail != null) {
                            LiquidGlassPill(
                                text = "Sign Out",
                                selected = false,
                                accentColor = glass.statusDanger,
                                onClick = onDisconnectGoogleAccount
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (signedInEmail == null) {
                        Button(
                            onClick = onConnectGoogleAccount,
                            enabled = !uiState.isBackupBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = glass.accentCyan,
                                contentColor = Color(0xFF050A18)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("connect_google_drive_button")
                        ) {
                            if (uiState.isBackupBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF050A18)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.drive_connect),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Button(
                            onClick = { showDriveExportPassphraseDialog = true },
                            enabled = !uiState.isBackupBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = glass.accentCyan,
                                contentColor = Color(0xFF050A18)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drive_backup_encrypted_button")
                        ) {
                            if (uiState.isBackupBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF050A18)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Backup,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Encrypted Cloud Backup (.notivault)",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDriveBackupPlain,
                                enabled = !uiState.isBackupBusy,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudUpload,
                                    contentDescription = null,
                                    tint = glass.accentIndigo,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("JSON Sync", color = glass.textPrimary)
                            }

                            OutlinedButton(
                                onClick = onRefreshDriveSnapshots,
                                enabled = !uiState.isBackupBusy,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = glass.accentCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cloud List", color = glass.textPrimary)
                            }
                        }
                    }

                    if (uiState.driveDeveloperErrorHint != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LiquidGlassCard(
                            accentBorderColor = glass.statusWarning,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = glass.statusWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Sideloaded APK OAuth Setup",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = glass.statusWarning
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.driveDeveloperErrorHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Package: ${uiState.appPackageName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textPrimary
                            )
                            val sha1 = uiState.signingSha1
                            if (!sha1.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "SHA-1: $sha1",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accentCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(sha1))
                                            onShowMessage("Signing SHA-1 copied.")
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy SHA-1",
                                            tint = glass.accentCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Cloud Snapshots List (when loaded)
            if (uiState.driveSnapshots.isNotEmpty()) {
                item(key = "drive_snapshots_header") {
                    Text(
                        text = "Google Drive Snapshots",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accentCyan,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                items(uiState.driveSnapshots, key = { it.id }) { snapshot ->
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snapshot.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = glass.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sizeKb = (snapshot.size?.toLongOrNull() ?: 0L) / 1024L
                                Text(
                                    text = "${sizeKb.coerceAtLeast(1)} KB • ${snapshot.modifiedTime?.take(16)?.replace('T', ' ') ?: "Cloud"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            LiquidGlassPill(
                                text = "Restore",
                                selected = true,
                                leadingIcon = Icons.Filled.CloudDownload,
                                accentColor = glass.accentViolet,
                                onClick = { onRestoreDriveSnapshot(snapshot) }
                            )
                        }
                    }
                }
            }

            // Offline Local / Storage Access Framework Companion Card
            item(key = "export_card") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Offline Local & File Picker Backup",
                        style = MaterialTheme.typography.titleLarge,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Export or merge encrypted .notivault or JSON snapshots directly via Android's Storage Access Framework without requiring network connectivity.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = { showLocalExportPassphraseDialog = true },
                        enabled = !uiState.isBackupBusy,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_encrypted_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = glass.accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.export_encrypted),
                            color = glass.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportPlainJsonRequested,
                            enabled = !uiState.isBackupBusy,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Code,
                                contentDescription = null,
                                tint = glass.accentIndigo,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "JSON",
                                color = glass.textPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = onImportSnapshotRequested,
                            enabled = !uiState.isBackupBusy,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_snapshot_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UploadFile,
                                contentDescription = null,
                                tint = glass.accentViolet,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Import File",
                                color = glass.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDriveExportPassphraseDialog) {
        PassphraseSetupDialog(
            title = "Encrypt Google Drive Backup",
            subtitle = "Enter a passphrase (min 6 chars) to encrypt your snapshot with AES-256-GCM before uploading to Google Drive.",
            confirmLabel = "Upload to Drive",
            onConfirm = { pass ->
                showDriveExportPassphraseDialog = false
                onDriveBackupEncrypted(pass)
            },
            onDismiss = { showDriveExportPassphraseDialog = false }
        )
    }

    if (showLocalExportPassphraseDialog) {
        PassphraseSetupDialog(
            title = "Encrypt Local Snapshot",
            subtitle = "Enter a passphrase (min 6 characters) to encrypt this .notivault file with AES-256-GCM.",
            confirmLabel = "Choose Save Location",
            onConfirm = { pass ->
                showLocalExportPassphraseDialog = false
                onExportEncryptedRequested(pass)
            },
            onDismiss = { showLocalExportPassphraseDialog = false }
        )
    }

    if (uiState.pendingEncryptedImportUri != null) {
        PassphrasePromptDialog(
            title = "Decrypt .notivault Snapshot",
            subtitle = "This snapshot is encrypted. Enter the passphrase used when exporting it.",
            onConfirm = onSubmitImportPassphrase,
            onDismiss = onCancelImportPassphrase
        )
    }

    if (uiState.pendingDriveRestoreFile != null) {
        PassphrasePromptDialog(
            title = "Decrypt Drive Backup",
            subtitle = "Enter the passphrase for ${uiState.pendingDriveRestoreFile.name}.",
            onConfirm = onSubmitDriveRestorePassphrase,
            onDismiss = onCancelDriveRestorePassphrase
        )
    }

    if (showDeviceRenameDialog) {
        var deviceName by remember(uiState.privacySettings.deviceSyncName) {
            mutableStateOf(uiState.privacySettings.deviceSyncName)
        }
        AlertDialog(
            onDismissRequest = { showDeviceRenameDialog = false },
            title = { Text("Device Sync Label") },
            text = {
                OutlinedTextField(
                    value = deviceName,
                    onValueChange = { deviceName = it },
                    label = { Text("Label (e.g. Infinix Hot 40 Pro)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDeviceLabel(deviceName)
                        showDeviceRenameDialog = false
                    },
                    enabled = deviceName.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeviceRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PassphraseSetupDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    val valid = passphrase.length >= 6 && passphrase == confirmPassphrase

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassphrase,
                    onValueChange = { confirmPassphrase = it },
                    label = { Text("Confirm Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(passphrase) },
                enabled = valid
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PassphrasePromptDialog(
    title: String,
    subtitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Vault Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(passphrase) },
                enabled = passphrase.isNotBlank()
            ) {
                Text("Decrypt & Merge")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
