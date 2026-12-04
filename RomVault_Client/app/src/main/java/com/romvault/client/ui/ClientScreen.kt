package com.romvault.client.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.romvault.client.data.model.ConsoleSummary
import com.romvault.client.data.model.DiscoveredServer
import com.romvault.client.data.model.GameSyncState
import com.romvault.client.data.model.TransferDirection
import com.romvault.client.data.model.TransferStatus
import com.romvault.client.data.model.TransferTask
import com.romvault.client.data.model.UnifiedGame
import com.romvault.client.service.TransferService
import com.romvault.client.ui.components.FocusableActionButton
import com.romvault.client.ui.components.FocusableCard
import com.romvault.client.ui.components.FocusableOutlinedButton
import com.romvault.client.ui.components.GameDetailModal
import com.romvault.client.ui.theme.BackgroundObsidian
import com.romvault.client.ui.theme.CardBackgroundGlass
import com.romvault.client.ui.theme.CardBorderGlass
import com.romvault.client.ui.theme.CyanPrimary
import com.romvault.client.ui.theme.StatusAmber
import com.romvault.client.ui.theme.StatusBlue
import com.romvault.client.ui.theme.StatusMint
import com.romvault.client.ui.theme.StatusPurple
import com.romvault.client.ui.theme.StatusRed
import com.romvault.client.ui.theme.SurfaceDark
import com.romvault.client.ui.theme.TextMuted
import com.romvault.client.ui.theme.TextPrimary
import com.romvault.client.ui.theme.TextSecondary
import com.romvault.client.utils.CoilImageLoader
import com.romvault.client.utils.ConsoleIconCatalog
import com.romvault.client.utils.StorageUtils
import java.io.File

@Composable
fun ClientScreen(
    viewModel: ClientViewModel,
    hasStoragePermission: Boolean,
    onRequestStoragePermission: () -> Unit,
    onRequestRootFolderPicker: () -> Unit,
    onRequestConsoleCustomIcon: (String) -> Unit,
    onRequestConsoleCustomFolder: (String) -> Unit
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val unifiedGames by viewModel.unifiedGames.collectAsState()
    val consoleSummaries by viewModel.consoleSummaries.collectAsState()
    val selectedConsole by viewModel.selectedConsole.collectAsState()
    val selectedOriginFilter by viewModel.selectedOriginFilter.collectAsState()
    val selectedGame by viewModel.selectedGame.collectAsState()
    val consoleFolders by viewModel.consoleFolders.collectAsState()
    val consoleCustomIcons by viewModel.consoleCustomIcons.collectAsState()
    val downloadConfirmInfo by viewModel.downloadConfirmInfo.collectAsState()
    val batchDownloadConfirmInfo by viewModel.batchDownloadConfirmInfo.collectAsState()
    val batchArchiveConfirmInfo by viewModel.batchArchiveConfirmInfo.collectAsState()
    val batchDeleteRemoteConfirmInfo by viewModel.batchDeleteRemoteConfirmInfo.collectAsState()
    val showHiddenItemsModal by viewModel.showHiddenItemsModal.collectAsState()
    val hiddenConsoles by viewModel.hiddenConsoles.collectAsState()
    val hiddenGames by viewModel.hiddenGames.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedGameKeys by viewModel.selectedGameKeys.collectAsState()
    val tasks by TransferService.tasksState.collectAsState()

    val pendingCount = tasks.count { it.status == TransferStatus.PENDING || it.status == TransferStatus.IN_PROGRESS }

    // Intercept Back button: exit selection mode first, or exit console grid
    if (isSelectionMode) {
        BackHandler {
            viewModel.exitSelectionMode()
        }
    } else if (selectedConsole != null) {
        BackHandler {
            viewModel.selectConsole(null)
        }
    }

    // Gamepad LB / RB Tab switching listener
    val modifierWithGamepadNav = Modifier.onPreviewKeyEvent { event ->
        if (event.key == Key.PageUp || event.key == Key.MoveHome) { // L1 / LB
            val prevTab = (activeTab - 1 + 3) % 3
            viewModel.setTab(prevTab)
            true
        } else if (event.key == Key.PageDown || event.key == Key.MoveEnd) { // R1 / RB
            val nextTab = (activeTab + 1) % 3
            viewModel.setTab(nextTab)
            true
        } else {
            false
        }
    }

    Scaffold(
        modifier = modifierWithGamepadNav.fillMaxSize(),
        containerColor = BackgroundObsidian,
        topBar = {
            TopAppBarCompact(
                connectionState = connectionState,
                activeTab = activeTab,
                pendingCount = pendingCount,
                onTabSelected = { viewModel.setTab(it) },
                onRefresh = { viewModel.refresh() }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                0 -> {
                    if (selectedConsole == null) {
                        // Level 1: Console Grid
                        ConsoleGridLevel1(
                            summaries = consoleSummaries,
                            connectionState = connectionState,
                            selectedOrigin = selectedOriginFilter,
                            consoleCustomIcons = consoleCustomIcons,
                            consoleFolders = consoleFolders,
                            onSelectOrigin = { viewModel.setOriginFilter(it) },
                            onConsoleClick = { viewModel.selectConsole(it) },
                            onRequestConsoleCustomIcon = onRequestConsoleCustomIcon,
                            onRequestConsoleCustomFolder = onRequestConsoleCustomFolder,
                            onClearConsoleFolder = { viewModel.clearConsoleFolder(it) },
                            onRestoreDefaultIcon = { viewModel.removeConsoleCustomIcon(it) },
                            onHideConsole = { viewModel.hideConsole(it) },
                            onGoToConnectionTab = { viewModel.setTab(2) }
                        )
                    } else {
                        // Level 2: Games Grid for selected console
                        GamesGridLevel2(
                            viewModel = viewModel,
                            consoleName = selectedConsole!!,
                            games = unifiedGames.filter { it.console.equals(selectedConsole, ignoreCase = true) },
                            selectedOrigin = selectedOriginFilter,
                            consoleCustomIcons = consoleCustomIcons,
                            isSelectionMode = isSelectionMode,
                            selectedGameKeys = selectedGameKeys,
                            onBackToConsoles = { viewModel.selectConsole(null) },
                            onSelectOrigin = { viewModel.setOriginFilter(it) },
                            onGameClick = { viewModel.selectGame(it) },
                            onToggleSelection = { viewModel.toggleGameSelection(it) },
                            onEnterSelectionMode = { viewModel.enterSelectionMode(it) },
                            onExitSelectionMode = { viewModel.exitSelectionMode() },
                            onSelectAllVisible = { viewModel.selectAllVisibleGames(it) },
                            onHideGame = { viewModel.hideGame(it) }
                        )
                    }
                }
                1 -> TransfersTabContent(
                    tasks = tasks,
                    onCancelTask = { TransferService.cancelTask(it) },
                    onRetryTask = { viewModel.retryTransferTask(it) },
                    onClearTask = { viewModel.clearTransferTask(it) },
                    onClearCompletedAndFailed = { viewModel.clearCompletedAndFailedTransfers() },
                    onCancelAll = { TransferService.cancelAll() }
                )
                2 -> ConnectionTabContent(
                    viewModel = viewModel,
                    connectionState = connectionState,
                    hasStoragePermission = hasStoragePermission,
                    onRequestStoragePermission = onRequestStoragePermission,
                    onRequestRootFolderPicker = onRequestRootFolderPicker,
                    onOpenHiddenItemsModal = { viewModel.openHiddenItemsModal() }
                )
            }
        }
    }

    // Modal Details Popup
    selectedGame?.let { game ->
        GameDetailModal(
            game = game,
            onDismiss = { viewModel.selectGame(null) },
            onDownloadAll = { viewModel.openDownloadConfirmDialog(it) },
            onMoveToHandheld = { viewModel.openDownloadConfirmDialog(it, moveMode = true) },
            onDownloadItem = { g, item -> viewModel.openDownloadConfirmDialog(g, item) },
            onBackupAll = { viewModel.startBackup(it) },
            onArchiveAll = { viewModel.startArchive(it) },
            onFreeSpaceLocal = { viewModel.freeSpaceLocal(it) },
            onDeleteFromServer = { g, keepSaves -> viewModel.deleteGameFromServer(g, keepSaves) }
        )
    }

    // Download Confirmation Dialog (Single Item / All / Move)
    downloadConfirmInfo?.let { info ->
        DownloadConfirmDialog(
            info = info,
            onConfirmDownload = { viewModel.confirmDownloadInSuggestedFolder(info) },
            onChangeFolder = { viewModel.requestChooseFolderForDownload(info) },
            onDismiss = { viewModel.dismissDownloadConfirmDialog() }
        )
    }

    // Batch Download Confirmation Dialog
    batchDownloadConfirmInfo?.let { info ->
        BatchDownloadConfirmDialog(
            info = info,
            onConfirmDownload = { viewModel.confirmBatchDownload(info) },
            onDismiss = { viewModel.dismissBatchDownloadConfirmDialog() }
        )
    }

    // Batch Archive Confirmation Dialog
    batchArchiveConfirmInfo?.let { info ->
        BatchArchiveConfirmDialog(
            info = info,
            onConfirmArchive = { viewModel.confirmBatchArchive(info) },
            onDismiss = { viewModel.dismissBatchArchiveConfirmDialog() }
        )
    }

    // Batch Delete Remote Confirmation Dialog
    batchDeleteRemoteConfirmInfo?.let { info ->
        BatchDeleteRemoteConfirmDialog(
            info = info,
            onConfirmDelete = { keepSaves -> viewModel.confirmBatchDeleteRemote(info, keepSaves) },
            onDismiss = { viewModel.dismissBatchDeleteRemoteConfirmDialog() }
        )
    }

    // Hidden Items Management Modal
    if (showHiddenItemsModal) {
        HiddenItemsModal(
            hiddenConsoles = hiddenConsoles.toList(),
            hiddenGames = hiddenGames.toList(),
            onUnhideConsole = { viewModel.unhideConsole(it) },
            onUnhideGame = { viewModel.unhideGame(it) },
            onDismiss = { viewModel.dismissHiddenItemsModal() }
        )
    }
}

/* --- Level 1: Console Grid --- */

@Composable
private fun ConsoleGridLevel1(
    summaries: List<ConsoleSummary>,
    connectionState: ConnectionState,
    selectedOrigin: String,
    consoleCustomIcons: Map<String, String>,
    consoleFolders: Map<String, String>,
    onSelectOrigin: (String) -> Unit,
    onConsoleClick: (String) -> Unit,
    onRequestConsoleCustomIcon: (String) -> Unit,
    onRequestConsoleCustomFolder: (String) -> Unit,
    onClearConsoleFolder: (String) -> Unit,
    onRestoreDefaultIcon: (String) -> Unit,
    onHideConsole: (String) -> Unit,
    onGoToConnectionTab: () -> Unit
) {
    val originOptions = listOf("All", "Cloud", "Local", "Synced")

    val filteredSummaries = summaries.filter { summary ->
        when (selectedOrigin) {
            "Cloud" -> summary.cloudCount > 0
            "Local" -> summary.localCount > 0
            "Synced" -> summary.syncedCount > 0
            else -> true
        }
    }

    var consoleForMiniMenu by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Origin Filters Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Origin:", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, fontWeight = FontWeight.Bold)
            originOptions.forEach { option ->
                FilterChip(
                    selected = selectedOrigin == option,
                    onClick = { onSelectOrigin(option) },
                    label = { Text(option) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanPrimary,
                        selectedLabelColor = BackgroundObsidian,
                        containerColor = SurfaceDark,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        if (filteredSummaries.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (connectionState is ConnectionState.Disconnected) "Disconnected from RomVault server" else "No consoles found",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    if (connectionState is ConnectionState.Disconnected) {
                        Spacer(modifier = Modifier.height(14.dp))
                        FocusableActionButton(
                            onClick = onGoToConnectionTab,
                            containerColor = CyanPrimary,
                            contentColor = BackgroundObsidian
                        ) {
                            Icon(Icons.Default.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Go to Connection Tab", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredSummaries, key = { it.console }) { summary ->
                    ConsoleCard(
                        summary = summary,
                        customIconPath = consoleCustomIcons[summary.console],
                        onClick = { onConsoleClick(summary.console) },
                        onOpenMenu = { consoleForMiniMenu = summary.console }
                    )
                }
            }
        }
    }

    // Console Context Mini-Menu
    consoleForMiniMenu?.let { console ->
        ConsoleMiniMenuDialog(
            console = console,
            customIconPath = consoleCustomIcons[console],
            customFolderPath = consoleFolders[console],
            onDismiss = { consoleForMiniMenu = null },
            onChooseIcon = {
                consoleForMiniMenu = null
                onRequestConsoleCustomIcon(console)
            },
            onRestoreDefaultIcon = {
                consoleForMiniMenu = null
                onRestoreDefaultIcon(console)
            },
            onSetCustomFolder = {
                consoleForMiniMenu = null
                onRequestConsoleCustomFolder(console)
            },
            onClearCustomFolder = {
                consoleForMiniMenu = null
                onClearConsoleFolder(console)
            },
            onHideConsole = {
                consoleForMiniMenu = null
                onHideConsole(console)
            }
        )
    }
}

@Composable
private fun ConsoleCard(
    summary: ConsoleSummary,
    customIconPath: String?,
    onClick: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val context = LocalContext.current

    FocusableCard(
        onClick = onClick,
        onContextMenu = onOpenMenu,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val iconModel = customIconPath ?: ConsoleIconCatalog.getDefaultIconUrl(summary.console)

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(SurfaceDark, CircleShape)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconModel != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(if (customIconPath != null) File(customIconPath) else iconModel)
                                .crossfade(true)
                                .build(),
                            imageLoader = CoilImageLoader.getImageLoader(context),
                            contentDescription = summary.console,
                            modifier = Modifier.size(32.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = summary.console,
                            tint = CyanPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = summary.console,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${summary.gameCount} games • ${StorageUtils.formatFileSize(summary.totalSizeBytes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (summary.cloudCount > 0) CompactBadge("${summary.cloudCount} Cloud", StatusMint)
                if (summary.syncedCount > 0) CompactBadge("${summary.syncedCount} Synced", StatusPurple)
                if (summary.localCount > 0) CompactBadge("${summary.localCount} Local", StatusBlue)
            }
        }
    }
}

/* --- Level 2: Games Grid for Selected Console --- */

@Composable
private fun GamesGridLevel2(
    viewModel: ClientViewModel,
    consoleName: String,
    games: List<UnifiedGame>,
    selectedOrigin: String,
    consoleCustomIcons: Map<String, String>,
    isSelectionMode: Boolean,
    selectedGameKeys: Set<String>,
    onBackToConsoles: () -> Unit,
    onSelectOrigin: (String) -> Unit,
    onGameClick: (UnifiedGame) -> Unit,
    onToggleSelection: (String) -> Unit,
    onEnterSelectionMode: (String?) -> Unit,
    onExitSelectionMode: () -> Unit,
    onSelectAllVisible: (List<UnifiedGame>) -> Unit,
    onHideGame: (UnifiedGame) -> Unit
) {
    val context = LocalContext.current
    val originOptions = listOf("All", "Cloud", "Local", "Synced")

    val filteredGames = games.filter { game ->
        when (selectedOrigin) {
            "Cloud" -> game.syncState == GameSyncState.CLOUD_ONLY
            "Local" -> game.syncState == GameSyncState.LOCAL_ONLY
            "Synced" -> game.syncState == GameSyncState.SYNCED
            else -> true
        }
    }

    val selectedGames = games.filter { selectedGameKeys.contains("${it.console}|${it.gameName}") }
    val selectedTotalBytes = selectedGames.sumOf { it.totalSizeBytes }

    var gameForMiniMenu by remember { mutableStateOf<UnifiedGame?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            // Level 2 Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isSelectionMode) {
                    // Header inside Selection Mode
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onExitSelectionMode) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel Selection",
                                tint = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))

                        Column {
                            Text(
                                text = "${selectedGameKeys.size} selected",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CyanPrimary
                            )
                            Text(
                                text = "Total: ${StorageUtils.formatFileSize(selectedTotalBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    FocusableActionButton(
                        onClick = { onSelectAllVisible(filteredGames) },
                        containerColor = SurfaceDark,
                        contentColor = TextPrimary
                    ) {
                        val visibleKeys = filteredGames.map { "${it.console}|${it.gameName}" }.toSet()
                        val allSelected = selectedGameKeys.containsAll(visibleKeys) && visibleKeys.isNotEmpty()
                        Icon(
                            imageVector = if (allSelected) Icons.Default.Close else Icons.Default.SelectAll,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (allSelected) "Deselect All" else "Select All")
                    }
                } else {
                    // Normal Header outside Selection Mode
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBackToConsoles) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = CyanPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))

                        val customIconPath = consoleCustomIcons[consoleName]
                        val iconModel = customIconPath ?: ConsoleIconCatalog.getDefaultIconUrl(consoleName)

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(SurfaceDark, CircleShape)
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconModel != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(if (customIconPath != null) File(customIconPath) else iconModel)
                                        .crossfade(true)
                                        .build(),
                                    imageLoader = CoilImageLoader.getImageLoader(context),
                                    contentDescription = consoleName,
                                    modifier = Modifier.size(26.dp),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = consoleName,
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = consoleName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            val totalSize = games.sumOf { it.totalSizeBytes }
                            Text(
                                text = "${games.size} games • ${StorageUtils.formatFileSize(totalSize)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Origin Chips
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            originOptions.forEach { option ->
                                FilterChip(
                                    selected = selectedOrigin == option,
                                    onClick = { onSelectOrigin(option) },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanPrimary,
                                        selectedLabelColor = BackgroundObsidian,
                                        containerColor = SurfaceDark,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }

                        // Select Mode Trigger Button
                        FocusableActionButton(
                            onClick = { onEnterSelectionMode(null) },
                            containerColor = SurfaceDark,
                            contentColor = CyanPrimary
                        ) {
                            Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Select", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (filteredGames.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No games in this category", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = if (isSelectionMode && selectedGameKeys.isNotEmpty()) 80.dp else 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredGames, key = { "${it.console}_${it.gameName}" }) { game ->
                        val gameKey = "${game.console}|${game.gameName}"
                        val isSelected = selectedGameKeys.contains(gameKey)

                        GameGridCard(
                            game = game,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    onToggleSelection(gameKey)
                                } else {
                                    onGameClick(game)
                                }
                            },
                            onOpenMenu = {
                                if (isSelectionMode) {
                                    onToggleSelection(gameKey)
                                } else {
                                    gameForMiniMenu = game
                                }
                            }
                        )
                    }
                }
            }
        }

        // Batch Action Footer Bar
        AnimatedVisibility(
            visible = isSelectionMode && selectedGameKeys.isNotEmpty(),
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            BatchActionBar(
                selectedGames = selectedGames,
                onBatchDownload = { viewModel.openBatchDownloadConfirmDialog(selectedGames) },
                onBatchBackup = { viewModel.executeBatchBackup(selectedGames) },
                onBatchArchive = { viewModel.openBatchArchiveConfirmDialog(selectedGames) },
                onBatchDeleteRemote = { viewModel.openBatchDeleteRemoteConfirmDialog(selectedGames) },
                onBatchHide = { viewModel.executeBatchHide(selectedGames) }
            )
        }
    }

    // Game Context Mini-Menu
    gameForMiniMenu?.let { game ->
        GameMiniMenuDialog(
            game = game,
            onDismiss = { gameForMiniMenu = null },
            onHideGame = {
                gameForMiniMenu = null
                onHideGame(game)
            }
        )
    }
}

@Composable
private fun GameGridCard(
    game: UnifiedGame,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onOpenMenu: () -> Unit
) {
    FocusableCard(
        onClick = onClick,
        onContextMenu = onOpenMenu,
        containerColor = if (isSelected) CyanPrimary.copy(alpha = 0.15f) else CardBackgroundGlass,
        unfocusedBorderColor = if (isSelected) CyanPrimary.copy(alpha = 0.7f) else CardBorderGlass,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BadgeStatus(game.syncState)

                if (isSelectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Selected",
                        tint = if (isSelected) CyanPrimary else TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = game.gameName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = StorageUtils.formatFileSize(game.totalSizeBytes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (game.baseFiles.isNotEmpty()) ContentBadge("BASE", StatusBlue)
                    if (game.updates.isNotEmpty()) ContentBadge("UPD", StatusAmber)
                    if (game.dlcs.isNotEmpty()) ContentBadge("DLC", StatusMint)
                    if (game.saves.isNotEmpty()) ContentBadge("SAV", StatusPurple)
                }
            }
        }
    }
}

/* --- Batch Action Bar Footer Component --- */

@Composable
private fun BatchActionBar(
    selectedGames: List<UnifiedGame>,
    onBatchDownload: () -> Unit,
    onBatchBackup: () -> Unit,
    onBatchArchive: () -> Unit,
    onBatchDeleteRemote: () -> Unit,
    onBatchHide: () -> Unit
) {
    val hasCloudContent = selectedGames.any { it.syncState == GameSyncState.CLOUD_ONLY || it.missingLocalExtras }
    val hasLocalOnly = selectedGames.any { it.syncState == GameSyncState.LOCAL_ONLY }
    val hasArchivable = selectedGames.any { it.hasLocalContent }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardBackgroundGlass,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, CyanPrimary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasCloudContent) {
                FocusableActionButton(
                    onClick = onBatchDownload,
                    containerColor = CyanPrimary,
                    contentColor = BackgroundObsidian,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Download", fontWeight = FontWeight.Bold)
                }
            }

            if (hasLocalOnly) {
                FocusableActionButton(
                    onClick = onBatchBackup,
                    containerColor = StatusBlue,
                    contentColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Backup", fontWeight = FontWeight.Bold)
                }
            }

            if (hasArchivable) {
                FocusableActionButton(
                    onClick = onBatchArchive,
                    containerColor = StatusAmber,
                    contentColor = BackgroundObsidian,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Archive", fontWeight = FontWeight.Bold)
                }
            }

            if (hasCloudContent) {
                FocusableActionButton(
                    onClick = onBatchDeleteRemote,
                    containerColor = StatusRed,
                    contentColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete Server", fontWeight = FontWeight.Bold)
                }
            }

            FocusableActionButton(
                onClick = onBatchHide,
                containerColor = StatusRed.copy(alpha = 0.2f),
                contentColor = StatusRed,
                modifier = Modifier.weight(0.9f)
            ) {
                Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Hide", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/* --- Dialogs: Mini-Menus, Confirmation & Hidden Items --- */

@Composable
private fun ConsoleMiniMenuDialog(
    console: String,
    customIconPath: String?,
    customFolderPath: String?,
    onDismiss: () -> Unit,
    onChooseIcon: () -> Unit,
    onRestoreDefaultIcon: () -> Unit,
    onSetCustomFolder: () -> Unit,
    onClearCustomFolder: () -> Unit,
    onHideConsole: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.9f),
            shape = RoundedCornerShape(14.dp),
            color = SurfaceDark,
            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Text(
                    text = "Options for $console",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))

                FocusableActionButton(
                    onClick = onChooseIcon,
                    containerColor = CardBackgroundGlass,
                    contentColor = TextPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Custom Icon (PNG / GIF)")
                }

                if (customIconPath != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FocusableOutlinedButton(
                        onClick = onRestoreDefaultIcon,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restore Default Icon", color = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FocusableActionButton(
                    onClick = onSetCustomFolder,
                    containerColor = CardBackgroundGlass,
                    contentColor = TextPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set Exact ROMs Folder")
                }

                if (!customFolderPath.isNullOrBlank()) {
                    Text(
                        text = "Current folder: $customFolderPath",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    FocusableOutlinedButton(
                        onClick = onClearCustomFolder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Custom Folder", color = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FocusableActionButton(
                    onClick = onHideConsole,
                    containerColor = StatusRed.copy(alpha = 0.2f),
                    contentColor = StatusRed,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Not a Console (Hide)")
                }
            }
        }
    }
}

@Composable
private fun GameMiniMenuDialog(
    game: UnifiedGame,
    onDismiss: () -> Unit,
    onHideGame: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.9f),
            shape = RoundedCornerShape(14.dp),
            color = SurfaceDark,
            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Text(
                    text = game.gameName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                FocusableActionButton(
                    onClick = onHideGame,
                    containerColor = StatusRed.copy(alpha = 0.2f),
                    contentColor = StatusRed,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Not a ROM (Hide Game)")
                }
            }
        }
    }
}

@Composable
private fun DownloadConfirmDialog(
    info: DownloadConfirmInfo,
    onConfirmDownload: () -> Unit,
    onChangeFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(16.dp),
            color = CardBackgroundGlass,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, CyanPrimary)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (info.moveModeDeleteFromServer) "Move to Handheld (Download & Delete from Server)" else "Confirm Download Destination",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Game: ${info.game.gameName} (${info.game.console})",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = CyanPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${info.filesToDownload.size} file(s) • Total: ${StorageUtils.formatFileSize(info.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                if (info.moveModeDeleteFromServer) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Notice: After completing the download without errors, the files will be permanently deleted from the server.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceDark,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Suggested destination folder:", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = info.suggestedFolder ?: "No folder selected",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FocusableOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }

                    FocusableOutlinedButton(
                        onClick = onChangeFolder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Change Folder", color = TextPrimary)
                    }

                    FocusableActionButton(
                        onClick = onConfirmDownload,
                        containerColor = CyanPrimary,
                        contentColor = BackgroundObsidian,
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Download Here", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchDownloadConfirmDialog(
    info: BatchDownloadConfirmInfo,
    onConfirmDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(16.dp),
            color = CardBackgroundGlass,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, CyanPrimary)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Confirm Batch Download",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${info.selectedGames.size} games selected • ${info.filesToDownloadCount} file(s)",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = CyanPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Total cumulative size: ${StorageUtils.formatFileSize(info.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceDark,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("ROMs destination folder:", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = info.suggestedFolder ?: "No folder selected",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FocusableOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }

                    FocusableActionButton(
                        onClick = onConfirmDownload,
                        containerColor = CyanPrimary,
                        contentColor = BackgroundObsidian,
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Download All Here", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchArchiveConfirmDialog(
    info: BatchArchiveConfirmInfo,
    onConfirmArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(16.dp),
            color = CardBackgroundGlass,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, StatusAmber)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderZip, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Batch Archive / Free Space",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${info.selectedGames.size} games selected • Space to free: ${StorageUtils.formatFileSize(info.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = StatusAmber
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "• 'Local' games (${info.localOnlyCount}) will be uploaded to the server and deleted from handheld after size verification.\n" +
                            "• 'Synced' games (${info.syncedCount}) will only have local ROMs deleted.\n" +
                            "• Local Save files are NEVER deleted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FocusableOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }

                    FocusableActionButton(
                        onClick = onConfirmArchive,
                        containerColor = StatusAmber,
                        contentColor = BackgroundObsidian,
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Yes, Free Space", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchDeleteRemoteConfirmDialog(
    info: BatchDeleteRemoteConfirmInfo,
    onConfirmDelete: (keepSaves: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var keepSavesChecked by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(16.dp),
            color = CardBackgroundGlass,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, StatusRed)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = StatusRed, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Batch Delete from Server",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${info.selectedGames.size} games selected • ${info.remoteFilesCount} remote file(s)",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = StatusRed
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Total size to remove from server: ${StorageUtils.formatFileSize(info.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { keepSavesChecked = !keepSavesChecked }
                ) {
                    Checkbox(
                        checked = keepSavesChecked,
                        onCheckedChange = { keepSavesChecked = it },
                        colors = CheckboxDefaults.colors(checkedColor = CyanPrimary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Keep Saves on server (if present)", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FocusableOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }

                    FocusableActionButton(
                        onClick = { onConfirmDelete(keepSavesChecked) },
                        containerColor = StatusRed,
                        contentColor = TextPrimary,
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Yes, Delete from Server", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HiddenItemsModal(
    hiddenConsoles: List<String>,
    hiddenGames: List<String>,
    onUnhideConsole: (String) -> Unit,
    onUnhideGame: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Consoles, 1: Games

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(450.dp),
            shape = RoundedCornerShape(16.dp),
            color = SurfaceDark,
            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Manage Hidden Items",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    FocusableOutlinedButton(onClick = onDismiss) {
                        Text("Close", color = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = CyanPrimary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Consoles (${hiddenConsoles.size})", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Games (${hiddenGames.size})", fontWeight = FontWeight.Bold) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (selectedTab == 0) {
                    if (hiddenConsoles.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No hidden consoles", color = TextSecondary)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(hiddenConsoles) { console ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = CardBackgroundGlass
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(console, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        FocusableActionButton(
                                            onClick = { onUnhideConsole(console) },
                                            containerColor = CyanPrimary,
                                            contentColor = BackgroundObsidian
                                        ) {
                                            Text("Restore")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (hiddenGames.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No hidden games", color = TextSecondary)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(hiddenGames) { gameKey ->
                                val displayName = gameKey.replace("|", " • ")
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = CardBackgroundGlass
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(displayName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        FocusableActionButton(
                                            onClick = { onUnhideGame(gameKey) },
                                            containerColor = CyanPrimary,
                                            contentColor = BackgroundObsidian
                                        ) {
                                            Text("Restore")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* --- Top Bar & Badges --- */

@Composable
private fun TopAppBarCompact(
    connectionState: ConnectionState,
    activeTab: Int,
    pendingCount: Int,
    onTabSelected: (Int) -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CardBackgroundGlass,
        border = androidx.compose.foundation.BorderStroke(0.dp, CardBorderGlass)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onTabSelected(2) }
                    .padding(4.dp)
            ) {
                Text(
                    text = "RomVault",
                    style = MaterialTheme.typography.titleLarge,
                    color = CyanPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(10.dp))

                val (statusColor, statusText) = when (connectionState) {
                    is ConnectionState.Connected -> StatusMint to connectionState.ip
                    is ConnectionState.Connecting -> StatusAmber to "Connecting..."
                    is ConnectionState.Error -> StatusRed to "Error"
                    is ConnectionState.Disconnected -> TextMuted to "Offline"
                }

                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(statusColor, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            TabRow(
                selectedTabIndex = activeTab,
                modifier = Modifier.width(420.dp),
                containerColor = Color.Transparent,
                contentColor = CyanPrimary,
                indicator = { tabPositions ->
                    if (activeTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                            color = CyanPrimary
                        )
                    }
                }
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { onTabSelected(0) },
                    text = { Text("Library", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { onTabSelected(1) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Queue", fontWeight = FontWeight.Bold)
                            if (pendingCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .background(CyanPrimary, CircleShape)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = pendingCount.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BackgroundObsidian,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { onTabSelected(2) },
                    text = { Text("Connection", fontWeight = FontWeight.Bold) }
                )
            }

            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun CompactBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .border(0.8.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BadgeStatus(syncState: GameSyncState) {
    val (text, color) = when (syncState) {
        GameSyncState.CLOUD_ONLY -> "Cloud" to StatusMint
        GameSyncState.LOCAL_ONLY -> "Local" to StatusBlue
        GameSyncState.SYNCED -> "Synced" to StatusPurple
    }

    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .border(0.8.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ContentBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.2f), CircleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TransfersTabContent(
    tasks: List<TransferTask>,
    onCancelTask: (String) -> Unit,
    onRetryTask: (String) -> Unit,
    onClearTask: (String) -> Unit,
    onClearCompletedAndFailed: () -> Unit,
    onCancelAll: () -> Unit
) {
    val activeTask = tasks.firstOrNull { it.status == TransferStatus.IN_PROGRESS }
    val pendingTasks = tasks.filter { it.status == TransferStatus.PENDING }
    val historyTasks = tasks.filter { it.status == TransferStatus.COMPLETED || it.status == TransferStatus.FAILED || it.status == TransferStatus.CANCELLED }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Transfer Queue",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            if (activeTask != null || pendingTasks.isNotEmpty()) {
                FocusableActionButton(
                    onClick = onCancelAll,
                    containerColor = StatusRed,
                    contentColor = TextPrimary,
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cancel All")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (activeTask != null) {
                item {
                    Text("ACTIVE TRANSFER", style = MaterialTheme.typography.labelMedium, color = CyanPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    ActiveTransferCard(task = activeTask, onCancel = { onCancelTask(activeTask.id) })
                }
            } else if (pendingTasks.isEmpty() && historyTasks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No transfers in queue", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                    }
                }
            }

            if (pendingTasks.isNotEmpty()) {
                item {
                    Text("IN QUEUE (${pendingTasks.size})", style = MaterialTheme.typography.labelMedium, color = TextSecondary, fontWeight = FontWeight.Bold)
                }
                items(pendingTasks, key = { it.id }) { task ->
                    PendingTaskRow(task = task, onCancel = { onCancelTask(task.id) })
                }
            }

            if (historyTasks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("RECENT HISTORY", style = MaterialTheme.typography.labelMedium, color = TextSecondary, fontWeight = FontWeight.Bold)
                        FocusableOutlinedButton(
                            onClick = onClearCompletedAndFailed,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear List", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                items(historyTasks.take(20), key = { it.id }) { task ->
                    HistoryTaskRow(
                        task = task,
                        onRetry = { onRetryTask(task.id) },
                        onClear = { onClearTask(task.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveTransferCard(
    task: TransferTask,
    onCancel: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CardBackgroundGlass,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, CyanPrimary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    val icon = if (task.direction == TransferDirection.DOWNLOAD) Icons.Default.CloudDownload else Icons.Default.CloudUpload
                    Icon(icon, contentDescription = null, tint = CyanPrimary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = task.fileName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${task.console} • ${task.destDirPath}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(onClick = onCancel) {
                    Icon(Icons.Default.Cancel, contentDescription = "Cancel", tint = StatusRed)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { task.progressPercent },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = CyanPrimary,
                trackColor = SurfaceDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val transferredStr = StorageUtils.formatFileSize(task.bytesTransferred)
                val totalStr = StorageUtils.formatFileSize(task.totalBytes)
                val percentStr = (task.progressPercent * 100).toInt()

                Text(
                    text = "$transferredStr / $totalStr ($percentStr%)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                val speedStr = StorageUtils.formatSpeed(task.speedBytesPerSec)
                val remainingBytes = task.totalBytes - task.bytesTransferred
                val etaStr = StorageUtils.formatEta(remainingBytes, task.speedBytesPerSec)

                Text(
                    text = "$speedStr • ETA $etaStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyanPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PendingTaskRow(
    task: TransferTask,
    onCancel: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = SurfaceDark,
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                val icon = if (task.direction == TransferDirection.DOWNLOAD) Icons.Default.Download else Icons.Default.Upload
                Icon(icon, contentDescription = null, tint = TextSecondary)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(task.fileName, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${task.console} • ${StorageUtils.formatFileSize(task.totalBytes)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }

            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Cancel, contentDescription = "Cancel", tint = TextMuted)
            }
        }
    }
}

@Composable
private fun HistoryTaskRow(
    task: TransferTask,
    onRetry: () -> Unit,
    onClear: () -> Unit
) {
    val (statusColor, statusIcon) = when (task.status) {
        TransferStatus.COMPLETED -> StatusMint to Icons.Default.CheckCircle
        TransferStatus.FAILED -> StatusRed to Icons.Default.Cancel
        else -> TextMuted to Icons.Default.Cancel
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = SurfaceDark
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(task.fileName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val statusText = if (task.status == TransferStatus.COMPLETED) "Completed" else task.errorMessage ?: "Cancelled"
                    Text(statusText, style = MaterialTheme.typography.labelMedium, color = statusColor)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(StorageUtils.formatFileSize(task.totalBytes), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                if (task.status == TransferStatus.FAILED || task.status == TransferStatus.CANCELLED) {
                    IconButton(onClick = onRetry, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = CyanPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                IconButton(onClick = onClear, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Clear Item", tint = TextMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ConnectionTabContent(
    viewModel: ClientViewModel,
    connectionState: ConnectionState,
    hasStoragePermission: Boolean,
    onRequestStoragePermission: () -> Unit,
    onRequestRootFolderPicker: () -> Unit,
    onOpenHiddenItemsModal: () -> Unit
) {
    val discoveredServers by viewModel.discoveredServers.collectAsState()
    val hiddenConsoles by viewModel.hiddenConsoles.collectAsState()
    val hiddenGames by viewModel.hiddenGames.collectAsState()
    val tasks by TransferService.tasksState.collectAsState()

    var ipInput by remember { mutableStateOf(viewModel.serverIp) }
    var portInput by remember { mutableStateOf(viewModel.serverPort.toString()) }
    var pinInput by remember { mutableStateOf(viewModel.serverPin) }

    val totalHiddenCount = hiddenConsoles.size + hiddenGames.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardBackgroundGlass,
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hidden Items", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "There are $totalHiddenCount hidden item(s) in the library.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    FocusableActionButton(
                        onClick = onOpenHiddenItemsModal,
                        containerColor = SurfaceDark,
                        contentColor = TextPrimary
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Manage Hidden Items ($totalHiddenCount)")
                    }
                }
            }
        }

        if (!hasStoragePermission) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = StatusAmber.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusAmber)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Storage Permission Required", style = MaterialTheme.typography.titleMedium, color = StatusAmber, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("To write 5 GB+ ROMs directly to the SD card without bottlenecks, grant all files access permission.", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        FocusableActionButton(
                            onClick = onRequestStoragePermission,
                            containerColor = StatusAmber,
                            contentColor = BackgroundObsidian
                        ) {
                            Text("Grant", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text("LOCAL NETWORK SERVERS (mDNS)", style = MaterialTheme.typography.labelMedium, color = CyanPrimary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))

            if (discoveredServers.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceDark
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CyanPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Searching for RomVault servers on the local network (_romvault._tcp)...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    discoveredServers.forEach { server ->
                        DiscoveredServerCard(
                            server = server,
                            onClick = {
                                ipInput = server.host
                                portInput = server.port.toString()
                                viewModel.connect(server.host, server.port, pinInput)
                            }
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardBackgroundGlass,
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text("Connection Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = ipInput,
                            onValueChange = { ipInput = it },
                            label = { Text("Server IP Address") },
                            leadingIcon = { Icon(Icons.Default.Router, contentDescription = null, tint = CyanPrimary) },
                            modifier = Modifier.weight(2f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPrimary, unfocusedBorderColor = CardBorderGlass)
                        )

                        OutlinedTextField(
                            value = portInput,
                            onValueChange = { portInput = it },
                            label = { Text("Port") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPrimary, unfocusedBorderColor = CardBorderGlass)
                        )

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it },
                            label = { Text("PIN (X-Vault-PIN)") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = CyanPrimary) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyanPrimary, unfocusedBorderColor = CardBorderGlass)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    FocusableActionButton(
                        onClick = {
                            val p = portInput.toIntOrNull() ?: 8080
                            viewModel.connect(ipInput, p, pinInput)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = CyanPrimary,
                        contentColor = BackgroundObsidian
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connect / Test Connection", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CardBackgroundGlass,
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderGlass)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text("Local ROMs Root Folder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Set the SD card folder where local handheld ROMs are stored.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = CyanPrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = viewModel.localStoragePath,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val isTransferActive = tasks.any { it.status == TransferStatus.PENDING || it.status == TransferStatus.IN_PROGRESS }

                        FocusableActionButton(
                            onClick = {
                                if (isTransferActive) {
                                    viewModel.setLocalRomRoot(File(viewModel.localStoragePath))
                                } else {
                                    onRequestRootFolderPicker()
                                }
                            },
                            containerColor = SurfaceDark,
                            contentColor = if (isTransferActive) TextMuted else TextPrimary
                        ) {
                            Text("Select Local ROMs Folder")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveredServerCard(
    server: DiscoveredServer,
    onClick: () -> Unit
) {
    FocusableCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(CyanPrimary.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Router, contentDescription = null, tint = CyanPrimary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(server.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("${server.host}:${server.port}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }

            FocusableActionButton(
                onClick = onClick,
                containerColor = CyanPrimary,
                contentColor = BackgroundObsidian,
                modifier = Modifier.height(36.dp)
            ) {
                Text("Use This Server", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
