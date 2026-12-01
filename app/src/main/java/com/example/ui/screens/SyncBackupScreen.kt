package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.BrandHeader
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LiquidGlassOutlinedButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.viewmodel.SyncUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyncBackupScreen(
    uiState: SyncUiState,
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
    onShowMessage: (String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val glass = LocalLiquidGlass.current
    val clipboard = LocalClipboardManager.current

    var showLocalExportPassphraseDialog by remember { mutableStateOf(false) }
    var showDriveExportPassphraseDialog by remember { mutableStateOf(false) }
    var showDeviceRenameDialog by remember { mutableStateOf(false) }
    var showSetupGuideExpanded by remember { mutableStateOf(false) }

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
            item(key = "sync_header", contentType = "header") {
                BrandHeader(
                    subtitleTag = stringResource(R.string.sync_subtitle)
                )
            }

            // Frosted Glass Vault Telemetry Card (keeps the majestic eagle visible underneath)
            item(key = "vault_hero", contentType = "vault_hero") {
                LiquidGlassCard(
                    elevated = true,
                    accentBorderColor = glass.accentGold.copy(alpha = 0.55f),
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
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        1.dp,
                                        glass.accentGold.copy(alpha = 0.6f),
                                        RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_art),
                                    contentDescription = "EagleMira Vault Emblem",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column {
                                Text(
                                    text = "Local Room Vault",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = "${uiState.totalCount} records • ${uiState.appSummaryCount} apps indexed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                        }
                        GlassStatusBadge(
                            label = "AES-256-GCM",
                            color = glass.accentCyan,
                            icon = Icons.Filled.EnhancedEncryption
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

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
                                tint = glass.accentGold
                            )
                            Column {
                                Text(
                                    text = "Device Sync Identity",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = glass.textSecondary
                                )
                                Text(
                                    text = uiState.deviceSyncName,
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

                    Spacer(modifier = Modifier.height(8.dp))

                    val lastDriveText = remember(
                        uiState.lastDriveBackupTimestamp,
                        uiState.lastBackupTimestamp,
                        uiState.lastBackupCount
                    ) {
                        if (uiState.lastDriveBackupTimestamp > 0L) {
                            val formatted = SimpleDateFormat(
                                "MMM d, yyyy • HH:mm",
                                Locale.getDefault()
                            ).format(Date(uiState.lastDriveBackupTimestamp))
                            "Last Google Drive sync: $formatted"
                        } else if (uiState.lastBackupTimestamp > 0L) {
                            val formatted = SimpleDateFormat(
                                "MMM d, yyyy • HH:mm",
                                Locale.getDefault()
                            ).format(Date(uiState.lastBackupTimestamp))
                            "Last local snapshot: $formatted (${uiState.lastBackupCount} alerts)"
                        } else {
                            "No cloud or local backup exported yet."
                        }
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

            // Google Drive OAuth Cloud Sync Card
            item(key = "google_drive_card", contentType = "drive_card") {
                val signedInEmail = uiState.googleAccountEmail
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
                                    text = signedInEmail ?: "Authorize Drive to back up & restore across devices",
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
                        } else {
                            LiquidGlassPill(
                                text = "OAuth Info",
                                selected = showSetupGuideExpanded,
                                leadingIcon = Icons.Filled.Info,
                                accentColor = glass.accentGold,
                                onClick = { showSetupGuideExpanded = !showSetupGuideExpanded }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (signedInEmail == null) {
                        LiquidGlassButton(
                            onClick = onConnectGoogleAccount,
                            enabled = !uiState.isBackupBusy,
                            accentColor = glass.accentCyan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("connect_google_drive_button")
                        ) {
                            if (uiState.isBackupBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = if (glass.isDark) Color(0xFF040914) else Color.White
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
                        LiquidGlassButton(
                            onClick = { showDriveExportPassphraseDialog = true },
                            enabled = !uiState.isBackupBusy,
                            accentColor = glass.accentCyan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drive_backup_encrypted_button")
                        ) {
                            if (uiState.isBackupBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = if (glass.isDark) Color(0xFF040914) else Color.White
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
                            LiquidGlassOutlinedButton(
                                onClick = onDriveBackupPlain,
                                enabled = !uiState.isBackupBusy,
                                accentColor = glass.accentIndigo,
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

                            LiquidGlassOutlinedButton(
                                onClick = onRefreshDriveSnapshots,
                                enabled = !uiState.isBackupBusy,
                                accentColor = glass.accentCyan,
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

                    AnimatedVisibility(
                        visible = uiState.driveDeveloperErrorHint != null || showSetupGuideExpanded
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            LiquidGlassCard(
                                accentBorderColor = if (uiState.driveDeveloperErrorHint != null) {
                                    glass.statusWarning
                                } else {
                                    glass.accentCyan
                                },
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.driveDeveloperErrorHint != null) {
                                            Icons.Filled.WarningAmber
                                        } else {
                                            Icons.Filled.Info
                                        },
                                        contentDescription = null,
                                        tint = if (uiState.driveDeveloperErrorHint != null) {
                                            glass.statusWarning
                                        } else {
                                            glass.accentCyan
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Google Cloud Console OAuth Checklist",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (uiState.driveDeveloperErrorHint != null) {
                                            glass.statusWarning
                                        } else {
                                            glass.accentCyan
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = uiState.driveDeveloperErrorHint
                                        ?: "For sideloaded APKs, register an Android OAuth 2.0 Client ID in project gen-lang-client-0646354484 (661102762168), enable Google Drive API, and add your Gmail under Test Users.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                FingerprintCopyRow(
                                    label = "Package",
                                    value = uiState.appPackageName,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(uiState.appPackageName))
                                        onShowMessage("Package name copied.")
                                    }
                                )
                                uiState.signingSha1?.takeIf { it.isNotBlank() }?.let { sha1 ->
                                    FingerprintCopyRow(
                                        label = "SHA-1",
                                        value = sha1,
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(sha1))
                                            onShowMessage("Signing SHA-1 copied.")
                                        }
                                    )
                                }
                                uiState.signingSha256?.takeIf { it.isNotBlank() }?.let { sha256 ->
                                    FingerprintCopyRow(
                                        label = "SHA-256",
                                        value = sha256,
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(sha256))
                                            onShowMessage("Signing SHA-256 copied.")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Cloud Snapshots List (when loaded)
            if (uiState.driveSnapshots.isNotEmpty()) {
                item(key = "drive_snapshots_header", contentType = "section_header") {
                    Text(
                        text = "Google Drive Snapshots",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accentGold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                items(
                    items = uiState.driveSnapshots,
                    key = { it.id },
                    contentType = { "drive_snapshot" }
                ) { snapshot ->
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
            item(key = "export_card", contentType = "export_card") {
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

                    LiquidGlassOutlinedButton(
                        onClick = { showLocalExportPassphraseDialog = true },
                        enabled = !uiState.isBackupBusy,
                        accentColor = glass.accentCyan,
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
                        LiquidGlassOutlinedButton(
                            onClick = onExportPlainJsonRequested,
                            enabled = !uiState.isBackupBusy,
                            accentColor = glass.accentIndigo,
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

                        LiquidGlassOutlinedButton(
                            onClick = onImportSnapshotRequested,
                            enabled = !uiState.isBackupBusy,
                            accentColor = glass.accentViolet,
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
            confirmLabel = "Choose Location",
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
        var deviceName by remember(uiState.deviceSyncName) {
            mutableStateOf(uiState.deviceSyncName)
        }
        LiquidGlassDialog(
            onDismissRequest = { showDeviceRenameDialog = false },
            title = "Device Sync Label",
            subtitle = "Identify alerts backed up from this device.",
            confirmButton = {
                LiquidGlassButton(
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
                LiquidGlassOutlinedButton(onClick = { showDeviceRenameDialog = false }) {
                    Text("Cancel", color = glass.textPrimary)
                }
            }
        ) {
            val fieldBorderUnfocused = if (glass.isDark) glass.glassBorderHighlight else glass.accentCyan.copy(alpha = 0.48f)
            OutlinedTextField(
                value = deviceName,
                onValueChange = { deviceName = it },
                label = { Text("Label (e.g. Infinix Hot 40 Pro)") },
                singleLine = true,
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

@Composable
private fun FingerprintCopyRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "$label: $value",
            style = MaterialTheme.typography.labelSmall,
            color = glass.accentCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onCopy) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copy $label",
                tint = glass.accentCyan,
                modifier = Modifier.size(16.dp)
            )
        }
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
    val glass = LocalLiquidGlass.current
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    val valid = passphrase.length >= 6 && passphrase == confirmPassphrase

    LiquidGlassDialog(
        onDismissRequest = onDismiss,
        title = title,
        subtitle = subtitle,
        confirmButton = {
            LiquidGlassButton(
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
            LiquidGlassOutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = glass.textPrimary)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val fieldBorderUnfocused = if (glass.isDark) glass.glassBorderHighlight else glass.accentCyan.copy(alpha = 0.48f)
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it },
                label = { Text("Passphrase") },
                singleLine = true,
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
                value = confirmPassphrase,
                onValueChange = { confirmPassphrase = it },
                label = { Text("Confirm Passphrase") },
                singleLine = true,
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

@Composable
private fun PassphrasePromptDialog(
    title: String,
    subtitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    var passphrase by remember { mutableStateOf("") }
    LiquidGlassDialog(
        onDismissRequest = onDismiss,
        title = title,
        subtitle = subtitle,
        confirmButton = {
            LiquidGlassButton(
                onClick = { onConfirm(passphrase) },
                enabled = passphrase.isNotBlank()
            ) {
                Text("Decrypt & Merge")
            }
        },
        dismissButton = {
            LiquidGlassOutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = glass.textPrimary)
            }
        }
    ) {
        val fieldBorderUnfocused = if (glass.isDark) glass.glassBorderHighlight else glass.accentCyan.copy(alpha = 0.48f)
        OutlinedTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text("Vault Passphrase") },
            singleLine = true,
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
