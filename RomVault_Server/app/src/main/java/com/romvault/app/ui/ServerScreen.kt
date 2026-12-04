package com.romvault.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.romvault.app.data.model.ConsoleLibrary
import com.romvault.app.data.model.GameEntry
import com.romvault.app.data.model.RomItem
import com.romvault.app.data.model.ServerStatus
import com.romvault.app.data.model.TransferProgress
import com.romvault.app.data.scanner.ConsoleIconCatalog
import com.romvault.app.service.RomServerService
import com.romvault.app.ui.theme.AmberNeon
import com.romvault.app.ui.theme.BlueNeon
import com.romvault.app.ui.theme.CyanNeon
import com.romvault.app.ui.theme.DarkBackground
import com.romvault.app.ui.theme.DarkSurface
import com.romvault.app.ui.theme.DarkSurfaceVariant
import com.romvault.app.ui.theme.GlassBorder
import com.romvault.app.ui.theme.GreenNeon
import com.romvault.app.ui.theme.RedNeon
import com.romvault.app.ui.theme.TextMuted
import com.romvault.app.ui.theme.TextPrimary
import com.romvault.app.ui.theme.TextSecondary
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(
    viewModel: ServerViewModel,
    onSelectFolderClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val serverStatus by viewModel.serverStatus.collectAsState()
    val activeTransfers by viewModel.activeTransfers.collectAsState()
    val rootFolderPath by viewModel.rootFolderPath.collectAsState()
    val serverPort by viewModel.serverPort.collectAsState()
    val serverPin by viewModel.serverPin.collectAsState()
    val scannedRoms by viewModel.scannedRoms.collectAsState()
    val consoleLibraries by viewModel.consoleLibraries.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val hasStoragePermission by viewModel.hasStoragePermission.collectAsState()
    val networkTypeName by viewModel.networkTypeName.collectAsState()
    val consoleCustomIcons by viewModel.consoleCustomIcons.collectAsState()
    val hiddenConsoles by viewModel.hiddenConsoles.collectAsState()
    val hiddenGames by viewModel.hiddenGames.collectAsState()

    var showFolderDialog by remember { mutableStateOf(false) }
    var showPortDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showHiddenItemsDialog by remember { mutableStateOf(false) }
    var selectedGameForDetails by remember { mutableStateOf<GameEntry?>(null) }

    var selectedConsoleLevel2 by remember { mutableStateOf<ConsoleLibrary?>(null) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { viewModel.onFolderSelected(it, context) }
    }

    var consoleForIconPicker by remember { mutableStateOf<String?>(null) }
    val iconPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val console = consoleForIconPicker
        if (uri != null && console != null) {
            viewModel.setCustomConsoleIcon(console, uri)
        }
        consoleForIconPicker = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DarkBackground,
                        Color(0xFF020617)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 40.dp)
        ) {
            // 1. Single-Line Top Bar
            ServerTopBar(
                status = serverStatus,
                isScanning = isScanning,
                onRescanClick = { viewModel.rescanStorage() },
                onPowerClick = { viewModel.toggleServer() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. View Selector (Segmented Control / Glassmorphism Tabs)
            SegmentedTabSelector(
                selectedTab = selectedTab,
                onTabSelected = { viewModel.setSelectedTab(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Tab Contents
            when (selectedTab) {
                0 -> ServerTabContent(
                    serverStatus = serverStatus,
                    hasStoragePermission = hasStoragePermission,
                    networkTypeName = networkTypeName,
                    rootFolderPath = rootFolderPath,
                    serverPort = serverPort,
                    serverPin = serverPin,
                    scannedRoms = scannedRoms,
                    hiddenCount = hiddenConsoles.size + hiddenGames.size,
                    onSelectFolderClick = {
                        if (onSelectFolderClick != null) {
                            onSelectFolderClick()
                        } else {
                            folderPickerLauncher.launch(null)
                        }
                    },
                    onEditFolderClick = { showFolderDialog = true },
                    onEditPortClick = { showPortDialog = true },
                    onEditPinClick = { showPinDialog = true },
                    onGeneratePinClick = {
                        val newPin = viewModel.generateNewPin()
                        Toast.makeText(context, "New PIN generated: $newPin", Toast.LENGTH_SHORT).show()
                    },
                    onGrantPermissionClick = { grantStoragePermission(context) },
                    onManageHiddenClick = { showHiddenItemsDialog = true }
                )
                1 -> {
                    val currentLevel2Console = selectedConsoleLevel2
                    if (currentLevel2Console == null) {
                        FilesTabLevel1(
                            activeTransfers = activeTransfers,
                            consoleLibraries = consoleLibraries,
                            consoleCustomIcons = consoleCustomIcons,
                            onConsoleClick = { console -> selectedConsoleLevel2 = console },
                            onChooseIcon = { consoleName ->
                                consoleForIconPicker = consoleName
                                iconPickerLauncher.launch(arrayOf("image/png", "image/gif", "image/*"))
                            },
                            onRestoreIcon = { consoleName -> viewModel.restoreDefaultConsoleIcon(consoleName) },
                            onHideConsole = { consoleName -> viewModel.addHiddenConsole(consoleName) }
                        )
                    } else {
                        FilesTabLevel2(
                            consoleLibrary = currentLevel2Console,
                            consoleCustomIcons = consoleCustomIcons,
                            onBack = { selectedConsoleLevel2 = null },
                            onGameClick = { game -> selectedGameForDetails = game },
                            onHideGame = { gameName -> viewModel.addHiddenGame(gameName) },
                            onDeleteGames = { games, keepSaves -> viewModel.deleteGames(games, keepSaves) }
                        )
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet for Game Details
    selectedGameForDetails?.let { game ->
        GameDetailsBottomSheet(
            game = game,
            onDismiss = { selectedGameForDetails = null }
        )
    }

    // Hidden Items Management Dialog
    if (showHiddenItemsDialog) {
        HiddenItemsDialog(
            hiddenConsoles = hiddenConsoles,
            hiddenGames = hiddenGames,
            onRestoreConsole = { viewModel.removeHiddenConsole(it) },
            onRestoreGame = { viewModel.removeHiddenGame(it) },
            onDismiss = { showHiddenItemsDialog = false }
        )
    }

    // Edit Dialogs
    if (showFolderDialog) {
        EditFolderDialog(
            currentPath = rootFolderPath,
            onDismiss = { showFolderDialog = false },
            onConfirm = { newPath ->
                viewModel.onManualPathEntered(newPath, context)
                showFolderDialog = false
            }
        )
    }

    if (showPortDialog) {
        EditPortDialog(
            currentPort = serverPort,
            onDismiss = { showPortDialog = false },
            onConfirm = { newPort ->
                viewModel.updatePort(newPort)
                showPortDialog = false
            }
        )
    }

    if (showPinDialog) {
        EditPinDialog(
            currentPin = serverPin,
            onDismiss = { showPinDialog = false },
            onConfirm = { newPin ->
                viewModel.updatePin(newPin)
                showPinDialog = false
            }
        )
    }
}

@Composable
fun ServerTopBar(
    status: ServerStatus,
    isScanning: Boolean,
    onRescanClick: () -> Unit,
    onPowerClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: RomVault_Server logo title + status dot
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(CyanNeon, BlueNeon))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = "RomVault_Server",
                    tint = Color.Black,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "RomVault_Server",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (status.isRunning) GreenNeon else RedNeon)
            )
        }

        // Right: Refresh & Power Buttons with 16.dp horizontal spacing
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            val rotationAnimation by animateFloatAsState(
                targetValue = if (isScanning) 360f else 0f,
                animationSpec = tween(durationMillis = 1000),
                label = "rescanRotation"
            )

            IconButton(
                onClick = onRescanClick,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DarkSurfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Rescan Catalog",
                    tint = CyanNeon,
                    modifier = Modifier.rotate(rotationAnimation)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            IconButton(
                onClick = onPowerClick,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (status.isRunning) GreenNeon.copy(alpha = 0.2f) else DarkSurfaceVariant)
                    .border(
                        BorderStroke(1.dp, if (status.isRunning) GreenNeon else GlassBorder),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = "Toggle Server",
                    tint = if (status.isRunning) GreenNeon else TextMuted
                )
            }
        }
    }
}

@Composable
fun SegmentedTabSelector(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceVariant,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val tabs = listOf("Server", "Files")
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) {
                                Brush.horizontalGradient(listOf(CyanNeon, BlueNeon))
                            } else {
                                Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable { onTabSelected(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) Color.Black else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun ServerTabContent(
    serverStatus: ServerStatus,
    hasStoragePermission: Boolean,
    networkTypeName: String,
    rootFolderPath: String,
    serverPort: Int,
    serverPin: String,
    scannedRoms: List<RomItem>,
    hiddenCount: Int,
    onSelectFolderClick: () -> Unit,
    onEditFolderClick: () -> Unit,
    onEditPortClick: () -> Unit,
    onEditPinClick: () -> Unit,
    onGeneratePinClick: () -> Unit,
    onGrantPermissionClick: () -> Unit,
    onManageHiddenClick: () -> Unit
) {
    val context = LocalContext.current
    val totalGames = scannedRoms.size
    val totalSizeBytes = scannedRoms.sumOf { it.sizeBytes }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Permission Banner (if not granted)
        if (!hasStoragePermission) {
            item {
                PermissionBannerCard(onGrantClick = onGrantPermissionClick)
            }
        }

        // Connection Card
        item {
            ConnectionCard(
                status = serverStatus,
                networkTypeName = networkTypeName,
                serverPin = serverPin,
                onCopyUrl = { url ->
                    copyToClipboard(context, "RomVault URL", url)
                    Toast.makeText(context, "URL copied to clipboard", Toast.LENGTH_SHORT).show()
                },
                onEditPinClick = onEditPinClick,
                onGeneratePinClick = onGeneratePinClick
            )
        }

        // Native Root Folder Selector Card
        item {
            RootFolderSelectorCard(
                rootFolderPath = rootFolderPath,
                totalGames = totalGames,
                totalSizeBytes = totalSizeBytes,
                isServerRunning = serverStatus.isRunning,
                onSelectFolderClick = onSelectFolderClick,
                onEditFolderClick = onEditFolderClick
            )
        }

        // Server Port Configuration Card
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = "Server Port",
                            tint = CyanNeon,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "SERVER PORT",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                            Text(
                                text = serverPort.toString(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onEditPortClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Port",
                            tint = CyanNeon,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Change", color = CyanNeon)
                    }
                }
            }
        }

        // Manage Hidden Items Card
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = "Hidden Items",
                            tint = AmberNeon,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "HIDDEN ITEMS",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "Manage Hidden Items ($hiddenCount)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onManageHiddenClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberNeon.copy(alpha = 0.5f))
                    ) {
                        Text(text = "Manage", color = AmberNeon, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectionCard(
    status: ServerStatus,
    networkTypeName: String,
    serverPin: String,
    onCopyUrl: (String) -> Unit,
    onEditPinClick: () -> Unit,
    onGeneratePinClick: () -> Unit
) {
    val serverUrl = "http://${status.ipAddress}:${status.port}"

    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (networkTypeName == "Wi-Fi") Icons.Rounded.Wifi else Icons.Rounded.Lan,
                    contentDescription = "Network",
                    tint = CyanNeon,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Connection & Network",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkSurfaceVariant
            ) {
                Text(
                    text = networkTypeName,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanNeon,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // URL Box with Copy Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DarkSurfaceVariant)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SERVER ADDRESS",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = serverUrl,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = { onCopyUrl(serverUrl) }
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy URL",
                    tint = CyanNeon,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // mDNS Status Indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x2210B981))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = GreenNeon,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "mDNS Active: romvault.local",
                style = MaterialTheme.typography.labelMedium,
                color = GreenNeon,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // PIN Security Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DarkSurfaceVariant)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "PIN",
                    tint = AmberNeon,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "SECURITY PIN",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                    Text(
                        text = if (serverPin.isBlank()) "No PIN (Public)" else serverPin,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onGeneratePinClick) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = "Generate Random PIN",
                        tint = AmberNeon,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onEditPinClick) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit PIN",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RootFolderSelectorCard(
    rootFolderPath: String,
    totalGames: Int,
    totalSizeBytes: Long,
    isServerRunning: Boolean,
    onSelectFolderClick: () -> Unit,
    onEditFolderClick: () -> Unit
) {
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = "Folder",
                    tint = CyanNeon,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ROMs Folder",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onEditFolderClick,
                enabled = !isServerRunning
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit Manual Path",
                    tint = if (!isServerRunning) TextSecondary else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = rootFolderPath,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "$totalGames games • ${formatFileSize(totalSizeBytes)}",
            style = MaterialTheme.typography.labelMedium,
            color = CyanNeon,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onSelectFolderClick,
            enabled = !isServerRunning,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = CyanNeon,
                contentColor = Color.Black,
                disabledContainerColor = DarkSurfaceVariant,
                disabledContentColor = TextMuted
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Select Folder",
                fontWeight = FontWeight.Bold
            )
        }

        if (isServerRunning) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Stop server to change folder",
                style = MaterialTheme.typography.labelSmall,
                color = AmberNeon,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun FilesTabLevel1(
    activeTransfers: List<TransferProgress>,
    consoleLibraries: List<ConsoleLibrary>,
    consoleCustomIcons: Map<String, String>,
    onConsoleClick: (ConsoleLibrary) -> Unit,
    onChooseIcon: (String) -> Unit,
    onRestoreIcon: (String) -> Unit,
    onHideConsole: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Transfers Card at top
        item {
            ActiveTransfersSection(transfers = activeTransfers)
        }

        if (consoleLibraries.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No consoles found in catalog",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // 2-column Console Grid
            item {
                Text(
                    text = "Consoles (${consoleLibraries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Chunk consoleLibraries into pairs for 2-column grid layout inside LazyColumn
            val rows = consoleLibraries.chunked(2)
            items(rows) { rowConsoles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (console in rowConsoles) {
                        Box(modifier = Modifier.weight(1f)) {
                            ConsoleGridCard(
                                console = console,
                                customIconPath = consoleCustomIcons[console.console],
                                onClick = { onConsoleClick(console) },
                                onChooseIcon = { onChooseIcon(console.console) },
                                onRestoreIcon = { onRestoreIcon(console.console) },
                                onHideConsole = { onHideConsole(console.console) }
                            )
                        }
                    }
                    if (rowConsoles.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsoleGridCard(
    console: ConsoleLibrary,
    customIconPath: String?,
    onClick: () -> Unit,
    onChooseIcon: () -> Unit,
    onRestoreIcon: () -> Unit,
    onHideConsole: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val totalSize = console.games.sumOf { it.totalSizeBytes }
    val gameCount = console.games.size

    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    val iconModel: Any? = remember(customIconPath, console.console) {
        if (!customIconPath.isNullOrBlank() && File(customIconPath).exists()) {
            File(customIconPath)
        } else {
            ConsoleIconCatalog.getIconUrl(console.console)
        }
    }

    GlassCard(
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = { showMenu = true }
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (iconModel != null) {
                    AsyncImage(
                        model = iconModel,
                        contentDescription = console.console,
                        imageLoader = imageLoader,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = console.console,
                        tint = CyanNeon,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Console Options",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Choose Icon (PNG / GIF)") },
                        onClick = {
                            showMenu = false
                            onChooseIcon()
                        }
                    )
                    if (!customIconPath.isNullOrBlank()) {
                        DropdownMenuItem(
                            text = { Text("Restore Default Icon") },
                            onClick = {
                                showMenu = false
                                onRestoreIcon()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Not a Console (Hide)", color = RedNeon) },
                        onClick = {
                            showMenu = false
                            onHideConsole()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = console.console,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "$gameCount games • ${formatFileSize(totalSize)}",
            style = MaterialTheme.typography.labelMedium,
            color = CyanNeon,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FilesTabLevel2(
    consoleLibrary: ConsoleLibrary,
    consoleCustomIcons: Map<String, String>,
    onBack: () -> Unit,
    onGameClick: (GameEntry) -> Unit,
    onHideGame: (String) -> Unit,
    onDeleteGames: (List<GameEntry>, Boolean) -> Unit
) {
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedGames = remember { mutableStateListOf<GameEntry>() }

    var gameToDeleteSingle by remember { mutableStateOf<GameEntry?>(null) }
    var showBatchDeleteDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedGames.clear()
        } else {
            onBack()
        }
    }

    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    val customIconPath = consoleCustomIcons[consoleLibrary.console]
    val iconModel: Any? = remember(customIconPath, consoleLibrary.console) {
        if (!customIconPath.isNullOrBlank() && File(customIconPath).exists()) {
            File(customIconPath)
        } else {
            ConsoleIconCatalog.getIconUrl(consoleLibrary.console)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Level 2 Top Bar
        if (!isSelectionMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = CyanNeon
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    if (iconModel != null) {
                        AsyncImage(
                            model = iconModel,
                            contentDescription = consoleLibrary.console,
                            imageLoader = imageLoader,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = consoleLibrary.console,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        isSelectionMode = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = "Selection Mode",
                        tint = CyanNeon
                    )
                }
            }
        } else {
            // Selection Mode Header
            val totalSelectedSize = selectedGames.sumOf { it.totalSizeBytes }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            isSelectionMode = false
                            selectedGames.clear()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel Selection",
                            tint = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "${selectedGames.size} selected",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatFileSize(totalSelectedSize),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanNeon
                        )
                    }
                }

                TextButton(
                    onClick = {
                        if (selectedGames.size == consoleLibrary.games.size) {
                            selectedGames.clear()
                        } else {
                            selectedGames.clear()
                            selectedGames.addAll(consoleLibrary.games)
                        }
                    }
                ) {
                    Text(
                        text = if (selectedGames.size == consoleLibrary.games.size) "Clear" else "Select All",
                        color = CyanNeon,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Games List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(consoleLibrary.games) { game ->
                val isSelected = selectedGames.contains(game)
                Level2GameCard(
                    game = game,
                    isSelectionMode = isSelectionMode,
                    isSelected = isSelected,
                    onToggleSelect = {
                        if (isSelected) selectedGames.remove(game) else selectedGames.add(game)
                    },
                    onClick = {
                        if (isSelectionMode) {
                            if (isSelected) selectedGames.remove(game) else selectedGames.add(game)
                        } else {
                            onGameClick(game)
                        }
                    },
                    onLongClick = {
                        if (!isSelectionMode) {
                            isSelectionMode = true
                            selectedGames.add(game)
                        }
                    },
                    onHideGame = { onHideGame(game.gameName) },
                    onDeleteGame = { gameToDeleteSingle = game }
                )
            }
        }

        // Selection Bottom Action Bar
        if (isSelectionMode && selectedGames.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = DarkSurface,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            selectedGames.forEach { onHideGame(it.gameName) }
                            isSelectionMode = false
                            selectedGames.clear()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberNeon)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = AmberNeon,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hide", color = AmberNeon, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { showBatchDeleteDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = RedNeon, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Single Game Delete Confirmation Dialog
    gameToDeleteSingle?.let { game ->
        DeleteConfirmationDialog(
            gamesToDelete = listOf(game),
            onConfirm = { keepSaves ->
                onDeleteGames(listOf(game), keepSaves)
                gameToDeleteSingle = null
            },
            onDismiss = { gameToDeleteSingle = null }
        )
    }

    // Batch Games Delete Confirmation Dialog
    if (showBatchDeleteDialog && selectedGames.isNotEmpty()) {
        DeleteConfirmationDialog(
            gamesToDelete = selectedGames.toList(),
            onConfirm = { keepSaves ->
                onDeleteGames(selectedGames.toList(), keepSaves)
                isSelectionMode = false
                selectedGames.clear()
                showBatchDeleteDialog = false
            },
            onDismiss = { showBatchDeleteDialog = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Level2GameCard(
    game: GameEntry,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onHideGame: () -> Unit,
    onDeleteGame: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = CyanNeon,
                        uncheckedColor = TextMuted
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.gameName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatFileSize(game.totalSizeBytes),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }

            if (!isSelectionMode) {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Game Options",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Not a ROM (Hide)") },
                            onClick = {
                                showMenu = false
                                onHideGame()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete from Device", color = RedNeon) },
                            onClick = {
                                showMenu = false
                                onDeleteGame()
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Content Category Badges
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (game.baseFiles.isNotEmpty()) {
                CategoryBadge(label = "Base", color = GreenNeon)
            }
            if (game.updates.isNotEmpty()) {
                CategoryBadge(
                    label = if (game.updates.size == 1) "1 Update" else "${game.updates.size} Updates",
                    color = AmberNeon
                )
            }
            if (game.dlcs.isNotEmpty()) {
                CategoryBadge(
                    label = if (game.dlcs.size == 1) "1 DLC" else "${game.dlcs.size} DLCs",
                    color = BlueNeon
                )
            }
            if (game.saves.isNotEmpty()) {
                CategoryBadge(
                    label = if (game.saves.size == 1) "Save" else "${game.saves.size} Saves",
                    color = RedNeon
                )
            }
        }
    }
}

@Composable
fun DeleteConfirmationDialog(
    gamesToDelete: List<GameEntry>,
    onConfirm: (keepSaves: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val totalFilesCount = gamesToDelete.sumOf {
        it.baseFiles.size + it.updates.size + it.dlcs.size + it.saves.size
    }
    val totalSizeBytes = gamesToDelete.sumOf { it.totalSizeBytes }
    val hasSaves = gamesToDelete.any { it.saves.isNotEmpty() }

    var keepSaves by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Confirm Deletion",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (gamesToDelete.size == 1) {
                        "Do you want to delete the game \"${gamesToDelete.first().gameName}\" from the device?"
                    } else {
                        "Do you want to delete ${gamesToDelete.size} selected games from the device?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                Text(
                    text = "Total: $totalFilesCount file(s) • ${formatFileSize(totalSizeBytes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RedNeon,
                    fontWeight = FontWeight.Bold
                )

                if (hasSaves) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { keepSaves = !keepSaves }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = keepSaves,
                            onCheckedChange = { keepSaves = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = GreenNeon,
                                uncheckedColor = TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Keep Save files",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(keepSaves) },
                colors = ButtonDefaults.buttonColors(containerColor = RedNeon, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Delete", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun HiddenItemsDialog(
    hiddenConsoles: Set<String>,
    hiddenGames: Set<String>,
    onRestoreConsole: (String) -> Unit,
    onRestoreGame: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Manage Hidden Items",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurfaceVariant)
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedTab == 0) CyanNeon else Color.Transparent)
                            .clickable { selectedTab = 0 }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Emulators (${hiddenConsoles.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedTab == 0) Color.Black else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedTab == 1) CyanNeon else Color.Transparent)
                            .clickable { selectedTab = 1 }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Games (${hiddenGames.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedTab == 1) Color.Black else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> {
                        if (hiddenConsoles.isEmpty()) {
                            Text(
                                text = "No hidden emulators/consoles",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(hiddenConsoles.toList()) { console ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DarkSurfaceVariant)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = console,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )

                                        OutlinedButton(
                                            onClick = { onRestoreConsole(console) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Restore,
                                                contentDescription = null,
                                                tint = CyanNeon,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restore", color = CyanNeon, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (hiddenGames.isEmpty()) {
                            Text(
                                text = "No hidden games",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(hiddenGames.toList()) { game ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DarkSurfaceVariant)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = game,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        OutlinedButton(
                                            onClick = { onRestoreGame(game) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Restore,
                                                contentDescription = null,
                                                tint = CyanNeon,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restore", color = CyanNeon, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = CyanNeon, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun ActiveTransfersSection(transfers: List<TransferProgress>) {
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = "Active Transfers",
                    tint = BlueNeon,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Active Transfers",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkSurfaceVariant
            ) {
                Text(
                    text = "${transfers.size} Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = BlueNeon,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (transfers.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No active transfers",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                transfers.forEach { transfer ->
                    TransferItemRow(transfer = transfer)
                }
            }
        }
    }
}

@Composable
fun TransferItemRow(transfer: TransferProgress) {
    val progress = if (transfer.totalBytes > 0) {
        (transfer.bytesTransferred.toFloat() / transfer.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DarkSurfaceVariant)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = transfer.fileName,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = RomServerService.formatSpeed(transfer.speedBytesPerSec),
                style = MaterialTheme.typography.labelMedium,
                color = CyanNeon,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = CyanNeon,
            trackColor = DarkBackground
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatFileSize(transfer.bytesTransferred)} / ${if (transfer.totalBytes > 0) formatFileSize(transfer.totalBytes) else "Unknown"}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
fun CategoryBadge(
    label: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailsBottomSheet(
    game: GameEntry,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        scrimColor = Color.Black.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = game.gameName,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${game.console} • ${formatFileSize(game.totalSizeBytes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = CyanNeon,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(16.dp))

            val allFiles = remember(game) {
                game.baseFiles + game.updates + game.dlcs + game.saves
            }

            Text(
                text = "Files (${allFiles.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 300.dp)
            ) {
                items(allFiles) { fileItem ->
                    FileItemRow(item = fileItem)
                }
            }
        }
    }
}

@Composable
fun FileItemRow(item: RomItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DarkSurfaceVariant)
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.relativePath,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        val badgeColor = when (item.contentType) {
            "GAME" -> GreenNeon
            "UPDATE" -> AmberNeon
            "DLC" -> BlueNeon
            "SAVE" -> RedNeon
            else -> TextMuted
        }

        CategoryBadge(label = item.contentType, color = badgeColor)
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun PermissionBannerCard(
    onGrantClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0x33EF4444),
        border = BorderStroke(1.dp, RedNeon.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = "Permission Needed",
                    tint = RedNeon,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Permission Required",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Grant all files access to scan ROMs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(containerColor = RedNeon, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Allow", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EditFolderDialog(
    currentPath: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var textValue by remember { mutableStateOf(currentPath) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual Folder Path", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = textValue,
                onValueChange = { textValue = it },
                label = { Text("Device Path") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanNeon,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(textValue) },
                colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color.Black)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun EditPortDialog(
    currentPort: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var textValue by remember { mutableStateOf(currentPort.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Server Port", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = textValue,
                onValueChange = { textValue = it },
                label = { Text("Port (e.g., 8080)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanNeon,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val port = textValue.toIntOrNull() ?: 8080
                    onConfirm(port)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color.Black)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun EditPinDialog(
    currentPin: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var textValue by remember { mutableStateOf(currentPin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Security PIN", color = TextPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    label = { Text("PIN (Leave blank for public)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberNeon,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(textValue.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberNeon, contentColor = Color.Black)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}

fun grantStoragePermission(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    } else {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_073_741_824L -> String.format(Locale.US, "%.2f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format(Locale.US, "%.2f MB", bytes / 1_048_576.0)
        bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}
