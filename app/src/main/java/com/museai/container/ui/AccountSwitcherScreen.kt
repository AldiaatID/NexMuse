package com.museai.container.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.museai.container.AppUpdateInfo
import com.museai.container.InlineUpdateState
import com.museai.container.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun cardGradientColors(accentId: String): Pair<Color, Color> = when (AccentPreset.fromId(accentId)) {
    AccentPreset.CYAN -> Color(0xFF1F74EA) to Color(0xFF5DC4F6)      // Ocean Sky-Cobalt (reference VISA card)
    AccentPreset.ORANGE -> Color(0xFFD9501E) to Color(0xFFF69E4B)    // Warm Coral-Amber
    AccentPreset.TEAL -> Color(0xFF117A58) to Color(0xFF3CC793)      // Emerald-Mint
    AccentPreset.LAVENDER -> Color(0xFF543AD1) to Color(0xFF9C81F7)  // Deep Indigo-Violet
    AccentPreset.PINK -> Color(0xFFC2306C) to Color(0xFFF27AA7)      // Ruby-Rose
    AccentPreset.YELLOW -> Color(0xFF2B303B) to Color(0xFF555E70)    // Slate-Charcoal (reference back card)
}

@Composable
fun AccountSwitcherScreen(
    accounts: List<MuseAccount>,
    groupRoomContent: @Composable () -> Unit,
    selectedHomeTab: HomeTab,
    selectedFilter: AccountFilter,
    telemetry: HomeTelemetry,
    dailyActivity: List<DailyActivityPoint>,
    warmAccountIds: Set<String>,
    cookieAccountIds: Set<String>,
    onHomeTabSelected: (HomeTab) -> Unit,
    onFilterSelected: (AccountFilter) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onRenameAccount: (MuseAccount, String) -> Unit,
    onPickAvatarPhoto: (MuseAccount) -> Unit,
    onUpdateAvatarStyle: (MuseAccount, String, String, Boolean) -> Unit,
    onResetSession: (MuseAccount) -> Unit,
    onDeleteAccount: (MuseAccount) -> Unit,
    onCloseWarmTab: (MuseAccount) -> Unit,
    onCloseAllWarmTabs: () -> Unit,
    onSyncAccountQuota: (MuseAccount) -> Unit,
    installedVersion: String = "1.3.3",
    availableUpdate: AppUpdateInfo? = null,
    showUpdateDialog: Boolean = false,
    inlineUpdateState: InlineUpdateState = InlineUpdateState.Idle,
    isCheckingUpdate: Boolean = false,
    updateStatusMessage: String? = null,
    darkModeEnabled: Boolean = false,
    cardSoundEnabled: Boolean = true,
    backgroundMonitorEnabled: Boolean = true,
    onCheckUpdateClick: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onDismissUpdateDialog: () -> Unit = {},
    onDownloadUpdate: () -> Unit = {},
    onCancelUpdateDownload: () -> Unit = {},
    onToggleDarkMode: (Boolean) -> Unit = {},
    onToggleCardSound: (Boolean) -> Unit = {},
    onToggleBackgroundMonitor: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var useAccountGrid by rememberSaveable { mutableStateOf(true) }
    var managingAccountId by rememberSaveable { mutableStateOf<String?>(null) }
    var inspectingAccountId by remember { mutableStateOf<String?>(null) }
    var renamingAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var avatarEditingAccountId by remember { mutableStateOf<String?>(null) }
    var resettingAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var deletingAccount by remember { mutableStateOf<MuseAccount?>(null) }

    val inspectingAccount = remember(accounts, inspectingAccountId) {
        accounts.firstOrNull { it.id == inspectingAccountId }
    }
    val avatarEditingAccount = remember(accounts, avatarEditingAccountId) {
        accounts.firstOrNull { it.id == avatarEditingAccountId }
    }

    MonitorCanvasBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = selectedHomeTab,
                animationSpec = tween(durationMillis = 150),
                label = "home_tab_crossfade"
            ) { tab ->
                when (tab) {
                    HomeTab.ACCOUNTS -> AccountsPage(
                        accounts = accounts,
                        selectedFilter = selectedFilter,
                        useAccountGrid = useAccountGrid,
                        onGridModeChange = { useAccountGrid = it },
                        telemetry = telemetry,
                        warmAccountIds = warmAccountIds,
                        availableUpdate = availableUpdate,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onFilterSelected = onFilterSelected,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onInspectAccount = { inspectingAccountId = it.id },
                        onManageAccount = { managingAccountId = it.id },
                        onOpenAccount = onOpenAccount,
                        onAddAccountClick = onAddAccountClick,
                        onEditAvatar = { avatarEditingAccountId = it.id }
                    )

                    HomeTab.MONITOR -> MonitorPage(
                        accounts = accounts,
                        telemetry = telemetry,
                        dailyActivity = dailyActivity,
                        warmAccountIds = warmAccountIds,
                        cookieAccountIds = cookieAccountIds,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onAddAccountClick = onAddAccountClick,
                        onOpenAccount = onOpenAccount,
                        onSyncAccountQuota = onSyncAccountQuota,
                        onCloseWarmTab = onCloseWarmTab,
                        onCloseAllWarmTabs = onCloseAllWarmTabs,
                        onResetSession = { resettingAccount = it }
                    )

                    HomeTab.GROUP_ROOM -> groupRoomContent()

                    HomeTab.SETTINGS -> SettingsPage(
                        installedVersion = installedVersion,
                        availableUpdate = availableUpdate,
                        isCheckingUpdate = isCheckingUpdate,
                        updateStatusMessage = updateStatusMessage,
                        darkModeEnabled = darkModeEnabled,
                        cardSoundEnabled = cardSoundEnabled,
                        backgroundMonitorEnabled = backgroundMonitorEnabled,
                        warmCount = warmAccountIds.size,
                        profileStorageBytes = telemetry.profileStorageBytes,
                        onCheckUpdateClick = onCheckUpdateClick,
                        onDownloadUpdate = onDownloadUpdate,
                        onToggleDarkMode = onToggleDarkMode,
                        onToggleCardSound = onToggleCardSound,
                        onToggleBackgroundMonitor = onToggleBackgroundMonitor,
                        onCloseAllWarmTabs = onCloseAllWarmTabs
                    )
                }
            }

            val totalUnread = remember(accounts) { accounts.sumOf { it.unreadCount } }
            EditorialBottomNavBar(
                selectedTab = selectedHomeTab,
                totalUnread = totalUnread,
                hasUpdateAvailable = availableUpdate != null,
                onTabSelected = onHomeTabSelected,
                onAddClick = onAddAccountClick,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    accounts.firstOrNull { it.id == managingAccountId }?.let { target ->
        AlertDialog(
            onDismissRequest = { managingAccountId = null },
            title = { Text("Kelola ${target.label}") },
            containerColor = MuseColors.SurfaceWhite,
            text = {
                Column {
                    listOf(
                        "Ubah avatar" to { avatarEditingAccountId = target.id },
                        "Ubah nama akun" to { renamingAccount = target },
                        "Reset sesi" to { resettingAccount = target },
                        "Hapus akun" to { deletingAccount = target }
                    ).forEach { (label, action) ->
                        TextButton(
                            onClick = { managingAccountId = null; action() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { managingAccountId = null }) { Text("Tutup") } }
        )
    }

    inspectingAccount?.let { target ->
        AccountTokenPopupDialog(
            account = target,
            isWarmInRam = target.id in warmAccountIds,
            hasSavedCookie = target.id in cookieAccountIds,
            onDismiss = { inspectingAccountId = null },
            onEnterAccount = {
                inspectingAccountId = null
                onOpenAccount(target)
            },
            onEditAvatar = {
                inspectingAccountId = null
                avatarEditingAccountId = target.id
            },
            onRename = {
                inspectingAccountId = null
                renamingAccount = target
            },
            onReset = {
                inspectingAccountId = null
                resettingAccount = target
            },
            onDelete = {
                inspectingAccountId = null
                deletingAccount = target
            }
        )
    }

    avatarEditingAccount?.let { target ->
        ChangeAvatarSheet(
            account = target,
            onDismiss = { avatarEditingAccountId = null },
            onPickFromGallery = { onPickAvatarPhoto(target) },
            onSaveStyle = { accentId, iconId, clearPhoto ->
                onUpdateAvatarStyle(target, accentId, iconId, clearPhoto)
                avatarEditingAccountId = null
            }
        )
    }

    renamingAccount?.let { target ->
        RenameAccountDialog(
            account = target,
            onDismiss = { renamingAccount = null },
            onConfirm = { newLabel ->
                onRenameAccount(target, newLabel)
                renamingAccount = null
            }
        )
    }

    resettingAccount?.let { target ->
        ConfirmActionDialog(
            title = "Reset Sesi Akun?",
            message = "Cookie dan data lokal untuk \"${target.label}\" akan dibersihkan. Anda perlu login ulang ke muse.ai pada profil ini.",
            confirmLabel = "Reset Sesi",
            isDestructive = true,
            onDismiss = { resettingAccount = null },
            onConfirm = {
                onResetSession(target)
                resettingAccount = null
            }
        )
    }

    deletingAccount?.let { target ->
        ConfirmActionDialog(
            title = "Hapus Profil Akun?",
            message = "Profil \"${target.label}\" beserta seluruh data sesinya akan dihapus permanen dari perangkat ini.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onDismiss = { deletingAccount = null },
            onConfirm = {
                onDeleteAccount(target)
                deletingAccount = null
            }
        )
    }

    if (showUpdateDialog && availableUpdate != null) {
        AppUpdateDialog(
            installedVersion = installedVersion,
            updateInfo = availableUpdate,
            state = inlineUpdateState,
            onDismiss = onDismissUpdateDialog,
            onCancelDownload = onCancelUpdateDownload,
            onDownloadUpdate = onDownloadUpdate
        )
    }
}

@Composable
private fun AccountsPage(
    accounts: List<MuseAccount>,
    selectedFilter: AccountFilter,
    useAccountGrid: Boolean,
    onGridModeChange: (Boolean) -> Unit,
    telemetry: HomeTelemetry,
    warmAccountIds: Set<String>,
    availableUpdate: AppUpdateInfo?,
    onOpenUpdateDialog: () -> Unit,
    onFilterSelected: (AccountFilter) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onInspectAccount: (MuseAccount) -> Unit,
    onManageAccount: (MuseAccount) -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onEditAvatar: (MuseAccount) -> Unit
) {
    val activeCount = remember(accounts) { accounts.count { it.status == AccountStatus.ACTIVE } }
    val newCount = remember(accounts) { accounts.count { it.status == AccountStatus.NEW } }
    val filteredAccounts = remember(accounts, selectedFilter) {
        when (selectedFilter) {
            AccountFilter.ALL -> accounts
            AccountFilter.ACTIVE -> accounts.filter { it.status == AccountStatus.ACTIVE }
            AccountFilter.NEW -> accounts.filter { it.status == AccountStatus.NEW }
        }
    }

    var frontIndex by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(filteredAccounts.size) {
        if (filteredAccounts.isEmpty()) {
            frontIndex = 0
        } else if (frontIndex >= filteredAccounts.size) {
            frontIndex = 0
        }
    }

    fun selectCardIndex(nextIndex: Int) {
        if (filteredAccounts.isEmpty()) return
        val wrapped = ((nextIndex % filteredAccounts.size) + filteredAccounts.size) % filteredAccounts.size
        if (wrapped != frontIndex) {
            frontIndex = wrapped
            CardSoundEffects.playCardSwap()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean airy header with large transparent 3-mascot PNG trio
        item(key = "cards_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        Image(
                            painter = painterResource(id = R.drawable.ic_muse_mascots),
                            contentDescription = "3 Maskot Muse Berjubah Perang",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(55.dp)
                                .width(96.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                                color = MuseColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val statusLine = when {
                                telemetry.isProbing -> "Memeriksa muse.ai..."
                                telemetry.museOnline == true -> telemetry.museLatencyMs?.let { "Online • $it ms" } ?: "Online"
                                telemetry.museOnline == false -> "muse.ai Offline"
                                else -> "${accounts.size} kartu akun"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (telemetry.museOnline != null && !telemetry.isProbing) {
                                    Box(
                                        Modifier.size(6.dp).clip(CircleShape)
                                            .background(if (telemetry.museOnline == true) MuseColors.StatusLive else MuseColors.StatusDanger)
                                    )
                                }
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (telemetry.museOnline == false) MuseColors.StatusDanger else MuseColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onRefreshTelemetry,
                            shape = CircleShape,
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                        ) {
                            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Segarkan telemetri",
                                    tint = MuseColors.TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onAddAccountClick,
                            shape = CircleShape,
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                        ) {
                            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Tambah akun",
                                    tint = MuseColors.Accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Update available banner (shown automatically when a newer GitHub Release exists)
        if (availableUpdate != null) {
            item(key = "update_banner", contentType = "update_banner") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Surface(
                        onClick = onOpenUpdateDialog,
                        shape = RoundedCornerShape(16.dp),
                        color = MuseColors.AccentSoft,
                        border = BorderStroke(1.dp, MuseColors.AccentBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MuseColors.Accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update v${availableUpdate.latestVersion} tersedia",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.AccentText,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Ketuk untuk melihat catatan rilis dan pasang APK terbaru",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MuseColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MuseColors.Accent
                            ) {
                                Text(
                                    text = "Update",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact filter bar
        item(key = "filter_bar", contentType = "filter") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountFilter.entries.forEach { filter ->
                    val selected = filter == selectedFilter
                    val count = when (filter) {
                        AccountFilter.ALL -> accounts.size
                        AccountFilter.ACTIVE -> activeCount
                        AccountFilter.NEW -> newCount
                    }
                    Surface(
                        onClick = { onFilterSelected(filter) },
                        shape = CircleShape,
                        color = if (selected) MuseColors.AccentSoft else MuseColors.SurfaceWhite,
                        border = BorderStroke(1.dp, if (selected) MuseColors.AccentBorder else MuseColors.BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.height(42.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${filter.label} ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MuseColors.TextPrimary else MuseColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item(key = "welcome_card", contentType = "welcome") {
            AccountWelcomeBanner(Modifier.padding(horizontal = 20.dp))
        }

        if (filteredAccounts.isEmpty()) {
            item(key = "empty_state", contentType = "empty_state") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    EmptyAccountsCard(
                        isFiltered = selectedFilter != AccountFilter.ALL,
                        onAddClick = onAddAccountClick
                    )
                }
            }
        } else {
            // Swipeable stacked wallet card deck (gradient + frosted blur + swap sound)
            item(key = "card_deck", contentType = "card_deck") {
                SwipeableAccountCardDeck(
                    accounts = filteredAccounts,
                    frontIndex = frontIndex.coerceIn(0, filteredAccounts.lastIndex),
                    warmAccountIds = warmAccountIds,
                    onSwipeNext = { selectCardIndex(frontIndex + 1) },
                    onSwipePrev = { selectCardIndex(frontIndex - 1) },
                    onSelectIndex = { selectCardIndex(it) },
                    onInspectFront = { onInspectAccount(it) },
                    onEnterAccount = onOpenAccount,
                    onManageAccount = onManageAccount,
                    onEditAvatar = { onEditAvatar(it) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // Section header for clean quick-jump list (matches "LAST ACTIONS" / "Subscriptions")
            item(key = "list_label", contentType = "section_label") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Semua Kartu (${filteredAccounts.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MuseColors.TextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AccountViewToggle(useAccountGrid, onGridModeChange)
                }
            }

            val columns = if (useAccountGrid) 2 else 1
            val miniGridRows = filteredAccounts.withIndex().toList().chunked(columns)
            items(
                items = miniGridRows,
                key = { row -> "mini_row_" + row.joinToString("_") { it.value.id } },
                contentType = { "mini_grid_row" }
            ) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { indexed ->
                        val index = indexed.index
                        val account = indexed.value
                        val isSelected = index == frontIndex
                        val isWarm = account.id in warmAccountIds
                        CompactMiniAccountTile(
                            account = account,
                            isFrontCard = isSelected,
                            isWarmInRam = isWarm,
                            compactList = !useAccountGrid,
                            onTileClick = {
                                if (!isSelected) {
                                    selectCardIndex(index)
                                } else {
                                    onInspectAccount(account)
                                }
                            },
                            onEnterClick = { onOpenAccount(account) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableAccountCardDeck(
    accounts: List<MuseAccount>,
    frontIndex: Int,
    warmAccountIds: Set<String>,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onInspectFront: (MuseAccount) -> Unit,
    onEnterAccount: (MuseAccount) -> Unit,
    onManageAccount: (MuseAccount) -> Unit,
    onEditAvatar: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 54.dp.toPx() }
    val throwDistancePx = with(density) { 170.dp.toPx() }

    val frontAccount = accounts[frontIndex]
    val (frontStartColor, frontEndColor) = cardGradientColors(frontAccount.accentId)
    val visibleDepth = minOf(accounts.size, 3)
    val fontExtra = (density.fontScale - 1f).coerceIn(0f, 1.5f)
    val cardHeight = (236 + fontExtra * 108).dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight + 42.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Soft blurred ambient gradient shadow beneath the front card (matches reference glow)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(64.dp)
                    .offset(y = 10.dp)
                    .blur(26.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                frontStartColor.copy(alpha = 0.45f),
                                frontEndColor.copy(alpha = 0.45f)
                            )
                        )
                    )
            )

            // Draw stacked cards from back-most to front (depth = 2, 1, 0)
            for (depth in (visibleDepth - 1) downTo 0) {
                val accountIndex = (frontIndex + depth) % accounts.size
                val account = accounts[accountIndex]
                val isFront = depth == 0
                val isWarm = account.id in warmAccountIds
                val dragProgress = (abs(dragY.value) / swipeThresholdPx).coerceIn(0f, 1f)

                val baseOffsetY = (-depth * 22).dp
                val animatedOffsetY = if (isFront) 0.dp else baseOffsetY + (18.dp * dragProgress)
                val baseScale = 1f - (depth * 0.065f)
                val animatedScale = if (isFront) {
                    1f - (0.04f * dragProgress)
                } else {
                    baseScale + (0.055f * dragProgress)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .offset(y = animatedOffsetY)
                        .offset {
                            if (isFront) IntOffset(0, dragY.value.roundToInt()) else IntOffset.Zero
                        }
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            if (isFront) {
                                alpha = (1f - (abs(dragY.value) / (throwDistancePx * 1.4f))).coerceIn(0.35f, 1f)
                            }
                        }
                        .then(
                            if (isFront && accounts.size > 1) {
                                Modifier.pointerInput(frontIndex, accounts.size) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            scope.launch {
                                                val current = dragY.value
                                                when {
                                                    current < -swipeThresholdPx -> {
                                                        dragY.animateTo(-throwDistancePx, tween(120))
                                                        onSwipeNext()
                                                        dragY.snapTo(0f)
                                                    }
                                                    current > swipeThresholdPx -> {
                                                        dragY.animateTo(throwDistancePx, tween(120))
                                                        onSwipePrev()
                                                        dragY.snapTo(0f)
                                                    }
                                                    else -> {
                                                        dragY.animateTo(
                                                            0f,
                                                            spring(
                                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                stiffness = Spring.StiffnessMedium
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                dragY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                            }
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            val clamped = (dragY.value + dragAmount).coerceIn(-throwDistancePx, throwDistancePx)
                                            dragY.snapTo(clamped)
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    WalletAccountCard(
                        account = account,
                        isFront = isFront,
                        isWarmInRam = isWarm,
                        onCardClick = {
                            if (isFront) {
                                onInspectFront(account)
                            } else {
                                onSelectIndex(accountIndex)
                            }
                        },
                        onEnterClick = { onEnterAccount(account) },
                        onManageClick = { onManageAccount(account) },
                        onAvatarClick = {
                            if (isFront) onEditAvatar(account) else onSelectIndex(accountIndex)
                        }
                    )
                }
            }
        }

        // Deck controls & position indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                accounts.forEachIndexed { idx, _ ->
                    val active = idx == frontIndex
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) MuseColors.Accent else MuseColors.SurfaceMuted)
                            .clickable { onSelectIndex(idx) }
                            .semantics { contentDescription = "Pilih kartu ${idx + 1}" }
                    )
                }
            }

            if (accounts.size > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${frontIndex + 1} / ${accounts.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MuseColors.TextMuted
                    )
                    Surface(
                        onClick = onSwipePrev,
                        shape = CircleShape,
                        color = MuseColors.SurfaceWhite,
                        border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                    ) {
                        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Kartu sebelumnya",
                                tint = MuseColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onSwipeNext,
                        shape = CircleShape,
                        color = MuseColors.SurfaceWhite,
                        border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                    ) {
                        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Kartu berikutnya",
                                tint = MuseColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletAccountCard(
    account: MuseAccount,
    isFront: Boolean,
    isWarmInRam: Boolean,
    onCardClick: () -> Unit,
    onEnterClick: () -> Unit,
    onManageClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val (accent, bright) = cardGradientColors(account.accentId)
    val quota = account.usageQuota
    val remaining = remainingWeeklyQuota(quota?.weeklyUsedPercent)
    val subLine = when {
        quota?.additionalLeftText?.isNotEmpty() == true -> "Extra: ${quota.additionalLeftText}"
        quota?.weeklyResetText?.isNotEmpty() == true -> "Reset ${quota.weeklyResetText}"
        account.pendingApprovalsCount > 0 -> "${account.pendingApprovalsCount} approval menunggu"
        account.unreadCount > 0 -> "${account.unreadCount} pesan masuk"
        !account.detectedName.isNullOrBlank() -> account.detectedName
        else -> "${account.openCount}x dibuka • ${account.lastOpenedText}"
    }

    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, bright.copy(alpha = 0.55f)),
        shadowElevation = if (isFront) 3.dp else 0.dp,
        modifier = Modifier.fillMaxSize().then(
            if (isFront) Modifier else Modifier.semantics { contentDescription = "Pilih ${account.label}" }
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(accent, androidx.compose.ui.graphics.lerp(accent, Color(0xFF091A26), 0.52f)))
            )
        ) {
            if (isFront) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccountAvatar(
                            account = account,
                            size = 45.dp,
                            showLiveDot = isWarmInRam,
                            modifier = Modifier.clip(CircleShape).clickable(onClick = onAvatarClick)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(account.label, color = Color.White,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (isWarmInRam) "Aktif di RAM • muse.ai" else "muse.ai",
                                color = Color.White.copy(alpha = 0.84f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        AccountUnreadBadge(account.unreadCount)
                        IconButton(onClick = onManageClick, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.MoreVert, "Kelola ${account.label}", tint = Color.White)
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.13f))
                    ) {
                        Column(Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(remaining?.let { "Sisa $it% • Weekly" } ?: "Ketuk untuk cek token",
                                    color = Color.White, modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                remaining?.let {
                                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                                        Text("Sisa $it%", color = Color.White,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp), maxLines = 1)
                                    }
                                }
                            }
                            remaining?.let {
                                WeeklyQuotaIndicator(it, onGradient = true, expanded = true,
                                    normalColor = if (AccentPreset.fromId(account.accentId) == AccentPreset.TEAL) Color(0xFF52EDBE) else Color(0xFF9BD4FF))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Info, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Text(subLine, color = Color.White.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        WalletQuickAction(Icons.Rounded.NorthEast, "Buka", onEnterClick, Modifier.weight(1f))
                        VerticalDivider(Modifier.height(34.dp), color = Color.White.copy(alpha = 0.22f))
                        WalletQuickAction(Icons.Rounded.BarChart, "Statistik", onCardClick, Modifier.weight(1f))
                        VerticalDivider(Modifier.height(34.dp), color = Color.White.copy(alpha = 0.22f))
                        WalletQuickAction(Icons.Rounded.Settings, "Kelola", onManageClick, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMiniAccountTile(
    account: MuseAccount,
    isFrontCard: Boolean,
    isWarmInRam: Boolean,
    compactList: Boolean,
    onTileClick: () -> Unit,
    onEnterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (gradStart, _) = cardGradientColors(account.accentId)
    val remainingQuota = remainingWeeklyQuota(account.usageQuota?.weeklyUsedPercent)
    val caption = remainingQuota?.let { "Sisa $it%" }
        ?: if (isWarmInRam) "RAM Aktif" else "${account.openCount}x"

    EditorialCard(
        onClick = onTileClick,
        shape = RoundedCornerShape(16.dp),
        containerColor = MuseColors.SurfaceWhite,
        borderColor = if (isFrontCard) gradStart else MuseColors.BorderSubtle,
        borderWidth = if (isFrontCard) 1.5.dp else 1.dp,
        modifier = modifier
    ) {
        if (compactList) {
            Row(Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccountAvatar(account, size = 34.dp, showLiveDot = isWarmInRam)
                MiniAccountDetails(account, caption, remainingQuota, isFrontCard, Modifier.weight(1f))
                AccountUnreadBadge(account.unreadCount)
                MiniAccountOpen(account, onEnterClick)
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 34.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    AccountAvatar(account, size = 32.dp, showLiveDot = isWarmInRam)
                    AccountUnreadBadge(account.unreadCount)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    MiniAccountDetails(account, caption, null, isFrontCard, Modifier.weight(1f))
                    MiniAccountOpen(account, onEnterClick)
                }
                if (remainingQuota != null) {
                    WeeklyQuotaIndicator(remainingQuota, expanded = true, normalColor = quotaFillFor(account, isFrontCard))
                } else Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun AccountWelcomeBanner(modifier: Modifier = Modifier) {
    val ripple = MuseColors.Accent
    EditorialCard(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.matchParentSize()) {
                val wave = Path().apply {
                    moveTo(size.width * 0.62f, size.height)
                    cubicTo(size.width * 0.74f, size.height * 0.12f,
                        size.width * 0.83f, size.height * 0.85f, size.width * 0.90f, size.height * 0.34f)
                    quadraticBezierTo(size.width * 0.97f, 0f, size.width, 0f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(wave, color = ripple.copy(alpha = 0.25f))
                val accentWave = Path().apply {
                    moveTo(size.width * 0.74f, size.height)
                    cubicTo(size.width * 0.82f, size.height * 0.80f,
                        size.width * 0.89f, size.height * 0.25f, size.width, size.height * 0.15f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(accentWave, color = ripple.copy(alpha = 0.15f))
            }
            Column(Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Selamat datang kembali 👋", color = MuseColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall)
                Text("Kelola semua muse-mu di sini", color = MuseColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun AccountViewToggle(grid: Boolean, onChange: (Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(11.dp), color = MuseColors.SurfaceWhite,
        border = BorderStroke(1.dp, MuseColors.BorderSubtle)) {
        Row(Modifier.padding(2.dp).selectableGroup()) {
            listOf(Triple(true, Icons.Rounded.GridView, "Tampilan grid"),
                Triple(false, Icons.Rounded.ViewList, "Tampilan daftar")).forEach { (isGrid, icon, label) ->
                val selected = grid == isGrid
                Box(
                    Modifier.size(width = 40.dp, height = 38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) MuseColors.AccentSoft else Color.Transparent)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onChange(isGrid) }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, label, tint = if (selected) MuseColors.TextPrimary else MuseColors.TextSecondary,
                        modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
internal fun AccountUnreadBadge(count: Int) {
    if (count <= 0) return
    Surface(shape = CircleShape, color = MuseColors.StatusDanger,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.62f))) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(Icons.Rounded.Folder, "Pesan belum dibaca", tint = Color.White, modifier = Modifier.size(12.dp))
            Text(if (count > 99) "99+" else count.toString(), color = Color.White,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun WalletQuickAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 42.dp).padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(19.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

private fun quotaFillFor(account: MuseAccount, selected: Boolean): Color? =
    if (selected && AccentPreset.fromId(account.accentId) == AccentPreset.TEAL) Color(0xFF45D6AB) else null

@Composable
private fun MiniAccountDetails(
    account: MuseAccount,
    caption: String,
    remaining: Int?,
    selected: Boolean,
    modifier: Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(account.label, color = MuseColors.TextPrimary,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(caption, color = MuseColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        remaining?.let { WeeklyQuotaIndicator(it, expanded = true, normalColor = quotaFillFor(account, selected)) }
    }
}

@Composable
private fun MiniAccountOpen(account: MuseAccount, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = MuseColors.SurfaceSoft) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.NorthEast, "Masuk ${account.label}", tint = MuseColors.TextPrimary,
                modifier = Modifier.size(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountTokenPopupDialog(
    account: MuseAccount,
    isWarmInRam: Boolean,
    hasSavedCookie: Boolean,
    onDismiss: () -> Unit,
    onEnterAccount: () -> Unit,
    onEditAvatar: () -> Unit,
    onRename: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val quota = account.usageQuota

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccountAvatar(
                    account = account,
                    size = 48.dp,
                    showLiveDot = isWarmInRam,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onEditAvatar)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MuseColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = account.detectedName?.takeIf { it.isNotBlank() }
                            ?: "${account.openCount}x dibuka • ${formatCompactDuration(account.totalSessionSeconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isWarmInRam) {
                        CompactPillTag("RAM Aktif", MuseColors.StatusLiveBg, MuseColors.StatusLiveText)
                    }
                    if (hasSavedCookie) {
                        CompactPillTag("Cookie Login", MuseColors.StatusInfoBg, MuseColors.StatusInfoText)
                    }
                    if (account.unreadCount > 0) {
                        CompactPillTag("${account.unreadCount} pesan", MuseColors.StatusDangerBg, MuseColors.StatusDangerText)
                    }
                    if (account.pendingApprovalsCount > 0) {
                        CompactPillTag("${account.pendingApprovalsCount} approval", MuseColors.AccentSoft, MuseColors.AccentText)
                    }
                    if (account.sessionExpired) {
                        CompactPillTag("Sesi Kedaluwarsa", MuseColors.StatusDangerBg, MuseColors.StatusDangerText)
                    } else if (!account.vmState.isNullOrBlank()) {
                        CompactPillTag("VM ${account.vmState}", MuseColors.SurfaceSoft, MuseColors.TextSecondary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MuseColors.SurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sisa Token",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MuseColors.TextPrimary
                            )
                            if (quota != null && quota.planName.isNotEmpty()) {
                                CompactPillTag(quota.planName, MuseColors.AccentSoft, MuseColors.AccentText)
                            }
                        }

                        if (quota == null) {
                            Text(
                                text = "Kuota belum tersinkron. Masuk ke akun yang sudah login di muse.ai untuk membaca sisa token Weekly & Additional.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextSecondary
                            )
                        } else {
                            quota.weeklyUsedPercent?.let { usedPct ->
                                val leftPct = (100 - usedPct).coerceIn(0, 100)
                                val barColor = when {
                                    usedPct >= 90 -> MuseColors.StatusDanger
                                    usedPct >= 70 -> Color(0xFFF2994A)
                                    else -> MuseColors.StatusLive
                                }
                                PopupQuotaBar(
                                    label = "Weekly Token",
                                    primaryValue = "Sisa $leftPct% ($usedPct% terpakai)",
                                    subCaption = if (quota.weeklyResetText.isNotEmpty()) "Reset: ${quota.weeklyResetText}" else "",
                                    usedPercent = usedPct,
                                    barColor = barColor
                                )
                            }

                            if (quota.additionalUsedPercent != null || quota.additionalLeftText.isNotEmpty()) {
                                val extraUsed = quota.additionalUsedPercent ?: 0
                                val extraLeftPct = (100 - extraUsed).coerceIn(0, 100)
                                val primaryVal = buildString {
                                    if (quota.additionalLeftText.isNotEmpty()) {
                                        append(quota.additionalLeftText)
                                        if (quota.additionalUsedPercent != null) append(" (sisa $extraLeftPct%)")
                                    } else {
                                        append("Sisa $extraLeftPct% ($extraUsed% terpakai)")
                                    }
                                }
                                PopupQuotaBar(
                                    label = if (quota.additionalPermanent) "Additional • Permanen" else "Additional Token",
                                    primaryValue = primaryVal,
                                    subCaption = "",
                                    usedPercent = extraUsed,
                                    barColor = MuseColors.StatusInfo
                                )
                            }

                            if (quota.syncedAtText.isNotEmpty()) {
                                Text(
                                    text = "Terakhir sinkron: ${quota.syncedAtText}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MuseColors.TextMuted
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MuseColors.BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PopupMiniAction(
                        icon = Icons.Rounded.PhotoCamera,
                        label = "Avatar",
                        tint = MuseColors.TextPrimary,
                        onClick = onEditAvatar
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.Edit,
                        label = "Nama",
                        tint = MuseColors.TextPrimary,
                        onClick = onRename
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.Refresh,
                        label = "Reset",
                        tint = MuseColors.AccentText,
                        onClick = onReset
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Hapus",
                        tint = MuseColors.StatusDanger,
                        onClick = onDelete
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onEnterAccount,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.Accent,
                    contentColor = Color.White
                )
            ) {
                Text("Masuk Akun", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.NorthEast,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun PopupQuotaBar(
    label: String,
    primaryValue: String,
    subCaption: String,
    usedPercent: Int,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MuseColors.TextSecondary
            )
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MuseColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MuseColors.SurfaceWhite)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((usedPercent.coerceIn(0, 100) / 100f).coerceAtLeast(if (usedPercent > 0) 0.04f else 0f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        if (subCaption.isNotEmpty()) {
            Text(
                text = subCaption,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MuseColors.TextMuted
            )
        }
    }
}

@Composable
private fun PopupMiniAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = tint
        )
    }
}

@Composable
internal fun DotMatrixIndicator(
    filledCount: Int,
    totalSlots: Int,
    columns: Int,
    activeColor: Color = MuseColors.Accent,
    modifier: Modifier = Modifier
) {
    val rows = ((totalSlots + columns - 1) / columns).coerceAtLeast(1)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (c in 0 until columns) {
                    val idx = r * columns + c
                    if (idx < totalSlots) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (idx < filledCount) activeColor else MuseColors.SurfaceMuted)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialBottomNavBar(
    selectedTab: HomeTab,
    totalUnread: Int,
    hasUpdateAvailable: Boolean,
    onTabSelected: (HomeTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 7.dp, vertical = 7.dp),
        shape = RoundedCornerShape(23.dp),
        color = MuseColors.NavBarBg,
        border = BorderStroke(1.dp, MuseColors.BorderSubtle),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavIconItem(
                icon = Icons.Rounded.Home,
                label = "Akun",
                selected = selectedTab == HomeTab.ACCOUNTS,
                badgeCount = totalUnread,
                onClick = { onTabSelected(HomeTab.ACCOUNTS) }
            )
            BottomNavIconItem(
                icon = Icons.Rounded.QueryStats,
                label = "Monitor",
                selected = selectedTab == HomeTab.MONITOR,
                onClick = { onTabSelected(HomeTab.MONITOR) }
            )

            Surface(
                onClick = onAddClick,
                shape = CircleShape,
                color = MuseColors.Accent,
                modifier = Modifier
                    .width(64.dp)
                    .height(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah Akun",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            BottomNavIconItem(
                icon = Icons.Rounded.Groups,
                label = "Grup",
                selected = selectedTab == HomeTab.GROUP_ROOM,
                onClick = { onTabSelected(HomeTab.GROUP_ROOM) }
            )
            BottomNavIconItem(
                icon = Icons.Rounded.Settings,
                label = "Pengaturan",
                selected = selectedTab == HomeTab.SETTINGS,
                badgeCount = if (hasUpdateAvailable) 1 else 0,
                onClick = { onTabSelected(HomeTab.SETTINGS) }
            )
        }
    }
}

@Composable
private fun BottomNavIconItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val tint = if (selected) MuseColors.NavIconActive else MuseColors.NavIconInactive
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-2).dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(MuseColors.StatusDanger)
                    )
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(MuseColors.Accent)
                )
            }
        }
    }
}

@Composable
internal fun LightPageHeader(
    title: String,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
            color = MuseColors.TextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = onRefresh,
                shape = CircleShape,
                color = MuseColors.SurfaceWhite,
                border = BorderStroke(1.dp, MuseColors.BorderSubtle)
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Segarkan telemetri",
                        tint = MuseColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                onClick = onAddClick,
                shape = CircleShape,
                color = MuseColors.SurfaceWhite,
                border = BorderStroke(1.dp, MuseColors.BorderSubtle)
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah akun",
                        tint = MuseColors.Accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPillTag(
    text: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = CircleShape,
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangeAvatarSheet(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onSaveStyle: (accentId: String, iconId: String, clearPhoto: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedAccent by remember(account.id) { mutableStateOf(AccentPreset.fromId(account.accentId)) }
    var selectedIcon by remember(account.id) { mutableStateOf(AvatarIconPreset.fromId(account.avatarIconId)) }
    var clearPhoto by remember(account.id) { mutableStateOf(false) }

    val previewAccount = account.copy(
        accentId = selectedAccent.id,
        avatarIconId = selectedIcon.id,
        avatarPath = if (clearPhoto) null else account.avatarPath
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MuseColors.SurfaceWhite,
        contentColor = MuseColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AccountAvatar(account = previewAccount, size = 64.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Ganti Avatar & Warna Kartu",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = MuseColors.TextPrimary
                    )
                    Text(
                        text = account.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickFromGallery,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MuseColors.Accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih dari Galeri", style = MaterialTheme.typography.labelLarge)
                }

                if (!account.avatarPath.isNullOrBlank() && !clearPhoto) {
                    OutlinedButton(
                        onClick = { clearPhoto = true },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MuseColors.BorderStrong),
                        modifier = Modifier.height(46.dp)
                    ) {
                        Text("Hapus Foto", color = MuseColors.StatusDanger)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ikon Bawaan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MuseColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarIconPreset.entries.forEach { preset ->
                        val isSelected = preset == selectedIcon && (clearPhoto || account.avatarPath.isNullOrBlank())
                        val vec = avatarPresetVector(preset)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) selectedAccent.color.copy(alpha = 0.16f) else MuseColors.SurfaceSoft)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) selectedAccent.color else MuseColors.BorderSubtle,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(role = Role.RadioButton) {
                                    selectedIcon = preset
                                    clearPhoto = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (vec != null) {
                                Icon(
                                    imageVector = vec,
                                    contentDescription = preset.label,
                                    tint = if (isSelected) selectedAccent.color else MuseColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = account.initials,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) selectedAccent.color else MuseColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tema Gradien Kartu",
                    style = MaterialTheme.typography.labelLarge,
                    color = MuseColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val isSelected = preset == selectedAccent
                        val (gStart, gEnd) = cardGradientColors(preset.id)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(gStart, gEnd)))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MuseColors.TextPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable(role = Role.RadioButton) {
                                    selectedAccent = preset
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSaveStyle(selectedAccent.id, selectedIcon.id, clearPhoto) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.NeutralAction,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Simpan Perubahan", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun EmptyAccountsCard(
    isFiltered: Boolean,
    onAddClick: () -> Unit
) {
    EditorialCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MuseColors.SurfaceWhite,
        borderColor = MuseColors.BorderSubtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isFiltered) "Tidak ada kartu di filter ini" else "Belum ada akun Muse",
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isFiltered) {
                    "Pilih filter Semua atau tambah kartu akun baru."
                } else {
                    "Tambahkan profil pertama untuk mulai login ke muse.ai."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MuseColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (!isFiltered) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = onAddClick,
                    shape = CircleShape,
                    color = MuseColors.Accent
                ) {
                    Text(
                        text = "Tambah Akun Pertama",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RenameAccountDialog(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(account.id) { mutableStateOf(account.label) }
    val trimmed = text.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "Ubah Nama Profil",
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 32) text = it },
                singleLine = true,
                label = { Text("Nama Akun") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MuseColors.Accent,
                    unfocusedBorderColor = MuseColors.BorderStrong,
                    focusedTextColor = MuseColors.TextPrimary,
                    unfocusedTextColor = MuseColors.TextPrimary,
                    focusedLabelColor = MuseColors.AccentText,
                    unfocusedLabelColor = MuseColors.TextSecondary,
                    cursorColor = MuseColors.Accent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(trimmed) },
                enabled = trimmed.isNotEmpty()
            ) {
                Text("Simpan", color = MuseColors.Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MuseColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = if (isDestructive) MuseColors.StatusDanger else MuseColors.Accent,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun AppUpdateDialog(
    installedVersion: String,
    updateInfo: AppUpdateInfo,
    state: InlineUpdateState,
    onDismiss: () -> Unit,
    onCancelDownload: () -> Unit,
    onDownloadUpdate: () -> Unit
) {
    val busy = state is InlineUpdateState.Downloading || state == InlineUpdateState.Checking
    val status = when (state) {
        InlineUpdateState.Idle -> "Unduh di NexMuse, lalu konfirmasi pemasangan di Android."
        is InlineUpdateState.Downloading -> "Mengunduh APK… ${state.percent}%"
        InlineUpdateState.Checking -> "Memeriksa ukuran, versi, dan tanda tangan APK…"
        InlineUpdateState.PermissionNeeded -> "Unduhan selesai. Agar NexMuse bisa membuka installer, izinkan pemasangan dari NexMuse di Pengaturan Android."
        InlineUpdateState.Ready -> "Unduhan dan pemeriksaan selesai."
        InlineUpdateState.InstallerOpened -> "Lanjutkan pemasangan di layar konfirmasi Android."
        is InlineUpdateState.Failed -> state.message
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MuseColors.AccentSoft,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MuseColors.Accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Update Tersedia",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MuseColors.TextPrimary
                    )
                    Text(
                        text = "v$installedVersion -> v${updateInfo.latestVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MuseColors.AccentText
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = updateInfo.releaseTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MuseColors.TextPrimary
                )

                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary
                )

                if (state is InlineUpdateState.Downloading) {
                    LinearProgressIndicator(
                        progress = { state.percent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (state == InlineUpdateState.Checking) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Text(
                    text = "Ukuran file: ${formatBytes(updateInfo.apkSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadUpdate,
                enabled = !busy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.Accent,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = when (state) {
                        InlineUpdateState.PermissionNeeded -> "Izinkan pemasangan"
                        InlineUpdateState.Ready, InlineUpdateState.InstallerOpened -> "Pasang APK"
                        is InlineUpdateState.Failed -> "Coba lagi"
                        is InlineUpdateState.Downloading, InlineUpdateState.Checking -> "Tunggu…"
                        InlineUpdateState.Idle -> "Unduh APK"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = if (busy) onCancelDownload else onDismiss
            ) {
                Text(if (busy) "Batal" else "Nanti", color = MuseColors.TextSecondary)
            }
        }
    )
}

internal fun formatCompactDuration(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0m"
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "${hours}j ${minutes}m"
        minutes > 0L -> "${minutes}m"
        else -> "${seconds}d"
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}
