package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppCategoryEntity
import com.example.data.local.ConversationSummaryRow
import com.example.data.local.NotificationEntity
import com.example.ui.components.AppAvatarBadge
import com.example.ui.components.BrandHeader
import com.example.ui.components.GlassStatusBadge
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LiquidGlassOutlinedButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.viewmodel.AppsHubViewMode
import com.example.ui.viewmodel.CategorizedAppItem
import com.example.ui.viewmodel.CategoryHubUiState
import com.example.ui.viewmodel.CategorySummaryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CategoryColorSwatches = listOf(
    0xFF38BDF8L,
    0xFF34D399L,
    0xFFA78BFAL,
    0xFFF5C451L,
    0xFFFB7185L,
    0xFF818CF8L
)

@Composable
fun CategoryHubScreen(
    uiState: CategoryHubUiState,
    bottomContentPadding: Dp,
    onSetViewMode: (AppsHubViewMode) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onNavigateBack: () -> Boolean,
    onCreateCategory: (name: String, colorHex: Long) -> Unit,
    onRenameCategory: (categoryId: String, newName: String) -> Unit,
    onMoveCategoryOrder: (categoryId: String, moveUp: Boolean) -> Unit,
    onDeleteCustomCategory: (categoryId: String) -> Unit,
    onMoveAppToCategory: (packageName: String, appName: String, categoryId: String, categoryName: String) -> Unit,
    onInspectAppHistory: (String) -> Unit,
    onToggleAppExclusion: (packageName: String, appName: String, currentlyExcluded: Boolean) -> Unit,
    onInspectNotification: (NotificationEntity) -> Unit,
    onToggleStar: (NotificationEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val glass = LocalLiquidGlass.current
    val clipboard = LocalClipboardManager.current
    val timelineListState = rememberLazyListState()

    val hasInternalBack = uiState.selectedConversation != null ||
        uiState.selectedApp != null ||
        uiState.selectedCategory != null

    BackHandler(enabled = hasInternalBack) {
        onNavigateBack()
    }

    // Auto-scroll chronological timeline to the newest message at bottom
    LaunchedEffect(uiState.selectedConversation?.conversationId, uiState.timelineMessages.size) {
        if (uiState.selectedConversation != null && uiState.timelineMessages.isNotEmpty()) {
            timelineListState.scrollToItem(uiState.timelineMessages.lastIndex)
        }
    }

    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var renameTargetCategory by remember { mutableStateOf<AppCategoryEntity?>(null) }
    var moveAppTarget by remember { mutableStateOf<CategorizedAppItem?>(null) }

    val activeLevel = when {
        uiState.selectedApp != null && uiState.selectedConversation != null -> 4 // Timeline
        uiState.selectedApp != null -> 3 // Conversations in app
        uiState.viewMode == AppsHubViewMode.CATEGORIES && uiState.selectedCategory != null -> 2 // Apps in category
        else -> 1 // Level 1 Categories OR All Apps
    }

    val progressBrush = remember(glass.accentCyan, glass.accentGold) {
        Brush.horizontalGradient(colors = listOf(glass.accentCyan, glass.accentGold))
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (activeLevel == 4) {
            // Level 3B: Chronological Notification Archive Timeline inside selected Conversation/Sender
            val app = uiState.selectedApp!!
            val conv = uiState.selectedConversation!!
            LazyColumn(
                state = timelineListState,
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "timeline_header", contentType = "header") {
                    LiquidGlassCard(
                        elevated = true,
                        accentBorderColor = glass.accentCyan.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = { onNavigateBack() },
                                modifier = Modifier.testTag("timeline_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to conversations",
                                    tint = glass.accentCyan
                                )
                            }
                            AppAvatarBadge(
                                packageName = app.summary.packageName,
                                appName = app.summary.appName,
                                size = 40.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conv.conversationTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = glass.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${app.summary.appName} • ${uiState.timelineMessages.size} captured alerts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary
                                )
                            }
                            GlassStatusBadge(
                                label = "Archive",
                                color = glass.accentGold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Chronological notification archive captured locally by EagleMira (not a live chat client).",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary
                        )
                    }
                }

                items(
                    items = uiState.timelineMessages,
                    key = { it.id },
                    contentType = { "timeline_item" }
                ) { msg ->
                    val timeFormatted = remember(msg.postedAt) {
                        SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()).format(Date(msg.postedAt))
                    }
                    LiquidGlassCard(
                        onClick = { onInspectNotification(msg) },
                        accentBorderColor = if (msg.isStarred) glass.accentGold else null,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg.senderName.ifBlank { msg.title },
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.accentCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = timeFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        if (uiState.maskPreviewsInList) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = glass.accentViolet,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.incognito_masked_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                        } else {
                            Text(
                                text = msg.body.ifBlank { msg.title },
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (msg.hasImageAttachment) {
                                    GlassStatusBadge(
                                        label = stringResource(R.string.photo_attached_badge),
                                        color = glass.accentGold,
                                        icon = Icons.Filled.Image
                                    )
                                }
                                if (msg.isRedacted) {
                                    GlassStatusBadge(
                                        label = stringResource(R.string.redacted_badge),
                                        color = glass.accentViolet
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        val txt = buildString {
                                            append(msg.title)
                                            if (msg.body.isNotBlank()) append("\n").append(msg.body)
                                        }
                                        clipboard.setText(AnnotatedString(txt))
                                        onShowMessage("Copied archived alert.")
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = glass.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleStar(msg) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (msg.isStarred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Toggle star",
                                        tint = if (msg.isStarred) glass.accentGold else glass.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "hub_brand_header", contentType = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrandHeader(
                            subtitleTag = stringResource(R.string.apps_title),
                            trailingContent = {
                                if (activeLevel == 1 && uiState.viewMode == AppsHubViewMode.CATEGORIES) {
                                    LiquidGlassPill(
                                        text = "New Category",
                                        selected = true,
                                        leadingIcon = Icons.Filled.Add,
                                        accentColor = glass.accentGold,
                                        onClick = { showCreateCategoryDialog = true },
                                        modifier = Modifier.testTag("create_category_button")
                                    )
                                }
                            }
                        )

                        if (activeLevel == 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppsHubViewMode.entries.forEach { mode ->
                                    LiquidGlassPill(
                                        text = mode.label,
                                        selected = uiState.viewMode == mode,
                                        leadingIcon = if (mode == AppsHubViewMode.CATEGORIES) {
                                            Icons.Filled.Category
                                        } else {
                                            Icons.Filled.Apps
                                        },
                                        accentColor = glass.accentCyan,
                                        onClick = { onSetViewMode(mode) },
                                        modifier = Modifier.testTag("apps_mode_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                when (activeLevel) {
                    3 -> {
                        // Level 3A: Senders / Conversations inside Selected App
                        val app = uiState.selectedApp!!
                        item(key = "app_conv_header", contentType = "breadcrumb") {
                            LiquidGlassCard(
                                elevated = true,
                                accentBorderColor = glass.accentCyan.copy(alpha = 0.50f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    IconButton(
                                        onClick = { onNavigateBack() },
                                        modifier = Modifier.testTag("conversations_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = glass.accentCyan
                                        )
                                    }
                                    AppAvatarBadge(
                                        packageName = app.summary.packageName,
                                        appName = app.summary.appName,
                                        size = 44.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.summary.appName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = glass.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${uiState.conversationsInSelectedApp.size} senders / threads • ${app.summary.totalCount} alerts",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.textSecondary
                                        )
                                    }
                                    LiquidGlassPill(
                                        text = "All Feed",
                                        selected = false,
                                        leadingIcon = Icons.Filled.FilterList,
                                        accentColor = glass.accentIndigo,
                                        onClick = { onInspectAppHistory(app.summary.packageName) }
                                    )
                                }
                            }
                        }

                        if (uiState.conversationsInSelectedApp.isEmpty()) {
                            item(key = "no_conversations", contentType = "empty") {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No conversation threads captured for ${app.summary.appName} yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.textSecondary
                                    )
                                }
                            }
                        } else {
                            items(
                                items = uiState.conversationsInSelectedApp,
                                key = { it.conversationId },
                                contentType = { "conversation_row" }
                            ) { conv ->
                                ConversationCard(
                                    conv = conv,
                                    maskPreview = uiState.maskPreviewsInList,
                                    onClick = { onOpenConversation(conv.conversationId) }
                                )
                            }
                        }
                    }

                    2 -> {
                        // Level 2: Applications inside Selected Category
                        val cat = uiState.selectedCategory!!
                        item(key = "category_apps_header", contentType = "breadcrumb") {
                            LiquidGlassCard(
                                elevated = true,
                                accentBorderColor = Color(cat.colorHex).copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    IconButton(
                                        onClick = { onNavigateBack() },
                                        modifier = Modifier.testTag("category_apps_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back to categories",
                                            tint = Color(cat.colorHex)
                                        )
                                    }
                                    CategoryIconBadge(
                                        iconKey = cat.iconKey,
                                        color = Color(cat.colorHex),
                                        size = 42.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = glass.textPrimary
                                        )
                                        Text(
                                            text = "${uiState.appsInSelectedCategory.size} apps • Tap any app to inspect senders",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.appsInSelectedCategory.isEmpty()) {
                            item(key = "empty_category_apps", contentType = "empty") {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No apps in ${cat.name} yet. Incoming notifications or Move Category assignments will populate this folder.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.textSecondary
                                    )
                                }
                            }
                        } else {
                            items(
                                items = uiState.appsInSelectedCategory,
                                key = { it.summary.packageName },
                                contentType = { "categorized_app" }
                            ) { item ->
                                CategorizedAppCard(
                                    item = item,
                                    maxAppCount = uiState.maxAppCount,
                                    progressBrush = progressBrush,
                                    onOpenThreads = { onOpenApp(item.summary.packageName) },
                                    onMoveCategory = { moveAppTarget = item },
                                    onToggleExclusion = {
                                        onToggleAppExclusion(
                                            item.summary.packageName,
                                            item.summary.appName,
                                            item.isExcluded
                                        )
                                    },
                                    onInspectFeed = { onInspectAppHistory(item.summary.packageName) }
                                )
                            }
                        }
                    }

                    else -> {
                        // Level 1: Smart Categories Overview OR All Apps Quick View
                        if (uiState.viewMode == AppsHubViewMode.CATEGORIES) {
                            items(
                                items = uiState.categories,
                                key = { it.category.id },
                                contentType = { "category_card" }
                            ) { catSummary ->
                                CategoryFolderCard(
                                    summary = catSummary,
                                    canMoveUp = uiState.categories.firstOrNull()?.category?.id != catSummary.category.id,
                                    canMoveDown = uiState.categories.lastOrNull()?.category?.id != catSummary.category.id,
                                    onOpenCategory = { onOpenCategory(catSummary.category.id) },
                                    onRename = { renameTargetCategory = catSummary.category },
                                    onMoveUp = { onMoveCategoryOrder(catSummary.category.id, true) },
                                    onMoveDown = { onMoveCategoryOrder(catSummary.category.id, false) },
                                    onDeleteCustom = { onDeleteCustomCategory(catSummary.category.id) }
                                )
                            }
                        } else {
                            if (uiState.allApps.isEmpty() && uiState.excludedWithoutHistory.isEmpty()) {
                                item(key = "apps_empty", contentType = "empty") {
                                    LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = stringResource(R.string.empty_apps_title),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = glass.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(R.string.empty_apps_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glass.textSecondary
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = uiState.allApps,
                                    key = { it.summary.packageName },
                                    contentType = { "categorized_app" }
                                ) { item ->
                                    CategorizedAppCard(
                                        item = item,
                                        maxAppCount = uiState.maxAppCount,
                                        progressBrush = progressBrush,
                                        onOpenThreads = { onOpenApp(item.summary.packageName) },
                                        onMoveCategory = { moveAppTarget = item },
                                        onToggleExclusion = {
                                            onToggleAppExclusion(
                                                item.summary.packageName,
                                                item.summary.appName,
                                                item.isExcluded
                                            )
                                        },
                                        onInspectFeed = { onInspectAppHistory(item.summary.packageName) }
                                    )
                                }
                            }
                        }

                        if (uiState.excludedWithoutHistory.isNotEmpty()) {
                            item(key = "excluded_header", contentType = "header") {
                                Text(
                                    text = "Excluded Apps",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = glass.statusDanger,
                                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                )
                            }
                            items(
                                items = uiState.excludedWithoutHistory,
                                key = { "excl_${it.packageName}" },
                                contentType = { "excluded_app" }
                            ) { excluded ->
                                LiquidGlassCard(
                                    accentBorderColor = glass.statusDanger,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            AppAvatarBadge(
                                                packageName = excluded.packageName,
                                                appName = excluded.appName,
                                                size = 40.dp
                                            )
                                            Column {
                                                Text(
                                                    text = excluded.appName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = glass.textPrimary
                                                )
                                                Text(
                                                    text = excluded.packageName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = glass.textSecondary
                                                )
                                            }
                                        }
                                        LiquidGlassPill(
                                            text = "Restore",
                                            selected = true,
                                            accentColor = glass.statusSuccess,
                                            onClick = {
                                                onToggleAppExclusion(
                                                    excluded.packageName,
                                                    excluded.appName,
                                                    true
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCategoryDialog) {
        var catName by remember { mutableStateOf("") }
        var chosenColor by remember { mutableLongStateOf(CategoryColorSwatches.first()) }
        LiquidGlassDialog(
            onDismissRequest = { showCreateCategoryDialog = false },
            title = "Create Custom Category",
            subtitle = "Organize selected apps into your own Liquid Glass folder.",
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        onCreateCategory(catName, chosenColor)
                        showCreateCategoryDialog = false
                    },
                    enabled = catName.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                LiquidGlassOutlinedButton(onClick = { showCreateCategoryDialog = false }) {
                    Text("Cancel", color = glass.textPrimary)
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val fieldBorder = if (glass.isDark) glass.glassBorderHighlight else glass.accentCyan.copy(alpha = 0.48f)
                OutlinedTextField(
                    value = catName,
                    onValueChange = { catName = it.take(28) },
                    label = { Text("Category Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = glass.accentCyan,
                        unfocusedBorderColor = fieldBorder,
                        focusedLabelColor = glass.accentCyan,
                        unfocusedLabelColor = glass.textSecondary,
                        cursorColor = glass.accentCyan,
                        focusedTextColor = glass.textPrimary,
                        unfocusedTextColor = glass.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryColorSwatches.forEach { hex ->
                        val selected = hex == chosenColor
                        LiquidGlassCard(
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            accentBorderColor = if (selected) Color.White else Color(hex),
                            onClick = { chosenColor = hex }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color(hex).copy(alpha = if (selected) 1f else 0.72f))
                            )
                        }
                    }
                }
            }
        }
    }

    val renameTarget = renameTargetCategory
    if (renameTarget != null) {
        var newName by remember(renameTarget.id) { mutableStateOf(renameTarget.name) }
        LiquidGlassDialog(
            onDismissRequest = { renameTargetCategory = null },
            title = "Rename Category",
            subtitle = "Choose a new display title for ${renameTarget.name}.",
            confirmButton = {
                LiquidGlassButton(
                    onClick = {
                        onRenameCategory(renameTarget.id, newName)
                        renameTargetCategory = null
                    },
                    enabled = newName.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                LiquidGlassOutlinedButton(onClick = { renameTargetCategory = null }) {
                    Text("Cancel", color = glass.textPrimary)
                }
            }
        ) {
            val fieldBorder = if (glass.isDark) glass.glassBorderHighlight else glass.accentCyan.copy(alpha = 0.48f)
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it.take(28) },
                label = { Text("Category Name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = glass.accentCyan,
                    unfocusedBorderColor = fieldBorder,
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

    val moveTarget = moveAppTarget
    if (moveTarget != null) {
        LiquidGlassDialog(
            onDismissRequest = { moveAppTarget = null },
            title = "Move ${moveTarget.summary.appName}",
            subtitle = "Select which category folder should hold this app.",
            confirmButton = {
                LiquidGlassOutlinedButton(onClick = { moveAppTarget = null }) {
                    Text("Close", color = glass.textPrimary)
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.allCategories.forEach { cat ->
                    val isCurrent = cat.id == moveTarget.categoryId
                    LiquidGlassPill(
                        text = if (isCurrent) "${cat.name} (Current)" else cat.name,
                        selected = isCurrent,
                        accentColor = Color(cat.colorHex),
                        onClick = {
                            onMoveAppToCategory(
                                moveTarget.summary.packageName,
                                moveTarget.summary.appName,
                                cat.id,
                                cat.name
                            )
                            moveAppTarget = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFolderCard(
    summary: CategorySummaryItem,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpenCategory: () -> Unit,
    onRename: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDeleteCustom: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val cat = summary.category
    val catColor = Color(cat.colorHex)

    LiquidGlassCard(
        elevated = summary.notificationCount > 0,
        accentBorderColor = catColor.copy(alpha = 0.55f),
        onClick = onOpenCategory,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("category_card_${cat.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryIconBadge(
                iconKey = cat.iconKey,
                color = catColor,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cat.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.appCount} apps • ${summary.notificationCount} alerts",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary
                )
            }
            if (summary.starredCount > 0) {
                GlassStatusBadge(
                    label = "${summary.starredCount}",
                    color = glass.accentGold,
                    icon = Icons.Filled.Star
                )
            }
        }

        if (summary.previewApps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                summary.previewApps.forEach { app ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(catColor.copy(alpha = if (glass.isDark) 0.16f else 0.12f))
                            .border(0.8.dp, catColor.copy(alpha = 0.35f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        AppAvatarBadge(
                            packageName = app.packageName,
                            appName = app.appName,
                            size = 18.dp
                        )
                        Text(
                            text = "${app.appName} (${app.totalCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onRename, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Rename ${cat.name}",
                        tint = glass.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (canMoveUp) {
                    IconButton(onClick = onMoveUp, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = "Move up",
                            tint = glass.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (canMoveDown) {
                    IconButton(onClick = onMoveDown, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = "Move down",
                            tint = glass.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (!cat.isSystemDefault) {
                    IconButton(onClick = onDeleteCustom, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete custom category",
                            tint = glass.statusDanger,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            LiquidGlassPill(
                text = "Open Apps",
                selected = true,
                accentColor = catColor,
                onClick = onOpenCategory
            )
        }
    }
}

@Composable
private fun CategorizedAppCard(
    item: CategorizedAppItem,
    maxAppCount: Int,
    progressBrush: Brush,
    onOpenThreads: () -> Unit,
    onMoveCategory: () -> Unit,
    onToggleExclusion: () -> Unit,
    onInspectFeed: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val summary = item.summary
    val ratio = (summary.totalCount.toFloat() / maxAppCount.toFloat()).coerceIn(0.08f, 1f)

    LiquidGlassCard(
        accentBorderColor = if (item.isExcluded) glass.statusDanger else null,
        onClick = onOpenThreads,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_summary_${summary.packageName}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppAvatarBadge(
                packageName = summary.packageName,
                appName = summary.appName,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summary.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${summary.totalCount} alerts",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentCyan
                    )
                }
                Text(
                    text = "${item.categoryName} • ${summary.conversationCount.coerceAtLeast(1)} threads",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (glass.isDark) glass.innerSheen
                            else glass.accentCyan.copy(alpha = 0.14f)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(ratio)
                            .clip(CircleShape)
                            .background(progressBrush)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassPill(
                text = "Senders",
                selected = true,
                leadingIcon = Icons.AutoMirrored.Filled.Chat,
                accentColor = glass.accentCyan,
                onClick = onOpenThreads
            )
            LiquidGlassPill(
                text = "Move",
                selected = false,
                leadingIcon = Icons.Filled.DriveFileMove,
                accentColor = glass.accentGold,
                onClick = onMoveCategory
            )
            LiquidGlassPill(
                text = if (item.isExcluded) "Include" else "Exclude",
                selected = item.isExcluded,
                leadingIcon = if (item.isExcluded) {
                    Icons.Filled.CheckCircleOutline
                } else {
                    Icons.Filled.Block
                },
                accentColor = if (item.isExcluded) glass.statusSuccess else glass.statusDanger,
                onClick = onToggleExclusion
            )
            LiquidGlassPill(
                text = "Feed",
                selected = false,
                leadingIcon = Icons.Filled.FilterList,
                accentColor = glass.accentIndigo,
                onClick = onInspectFeed
            )
        }
    }
}

@Composable
private fun ConversationCard(
    conv: ConversationSummaryRow,
    maskPreview: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val timeLabel = remember(conv.lastPostedAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(conv.lastPostedAt))
    }

    LiquidGlassCard(
        onClick = onClick,
        accentBorderColor = if (conv.starredCount > 0) glass.accentGold.copy(alpha = 0.55f) else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("conversation_card_${conv.conversationId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(glass.accentCyan.copy(alpha = if (glass.isDark) 0.18f else 0.14f))
                    .border(1.dp, glass.accentCyan.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (conv.isGroupConversation) Icons.Filled.Group else Icons.Filled.Person,
                    contentDescription = null,
                    tint = glass.accentCyan,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conv.conversationTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (maskPreview) {
                        stringResource(R.string.incognito_masked_body)
                    } else {
                        conv.latestPreview.ifBlank { "Tap to inspect archived notifications" }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassStatusBadge(
                label = "${conv.totalCount}",
                color = glass.accentCyan
            )
        }
    }
}

@Composable
private fun CategoryIconBadge(
    iconKey: String,
    color: Color,
    size: Dp
) {
    val glass = LocalLiquidGlass.current
    val vector: ImageVector = when (iconKey) {
        "social" -> Icons.Filled.Public
        "chat" -> Icons.AutoMirrored.Filled.Chat
        "play" -> Icons.Filled.PlayCircle
        "work" -> Icons.Filled.Work
        "bag" -> Icons.Filled.ShoppingBag
        "wallet" -> Icons.Filled.AccountBalanceWallet
        "settings" -> Icons.Filled.Settings
        else -> Icons.Filled.Folder
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = if (glass.isDark) 0.22f else 0.16f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vector,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}
