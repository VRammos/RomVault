package com.romvault.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PhonelinkRing
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.romvault.client.data.model.GameSyncState
import com.romvault.client.data.model.UnifiedGame
import com.romvault.client.data.model.UnifiedRomItem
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
import com.romvault.client.ui.theme.TextPrimary
import com.romvault.client.ui.theme.TextSecondary
import com.romvault.client.utils.StorageUtils

@Composable
fun GameDetailModal(
    game: UnifiedGame,
    onDismiss: () -> Unit,
    onDownloadAll: (UnifiedGame) -> Unit,
    onMoveToHandheld: (UnifiedGame) -> Unit,
    onDownloadItem: (UnifiedGame, UnifiedRomItem) -> Unit,
    onBackupAll: (UnifiedGame) -> Unit,
    onArchiveAll: (UnifiedGame) -> Unit,
    onFreeSpaceLocal: (UnifiedGame) -> Unit,
    onDeleteFromServer: (game: UnifiedGame, keepSaves: Boolean) -> Unit
) {
    var showArchiveConfirmDialog by remember { mutableStateOf(false) }
    var showFreeSpaceConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteServerConfirmDialog by remember { mutableStateOf(false) }
    var keepSavesChecked by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.90f)
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = CardBackgroundGlass,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, CyanPrimary)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Modal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.gameName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = game.console,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyanPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = " • ${StorageUtils.formatFileSize(game.totalSizeBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            SyncStateBadge(game.syncState)
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Bar with Focus Highlights
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (game.syncState) {
                        GameSyncState.CLOUD_ONLY -> {
                            FocusableActionButton(
                                onClick = { onDownloadAll(game) },
                                containerColor = CyanPrimary,
                                contentColor = BackgroundObsidian,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download All", fontWeight = FontWeight.Bold)
                            }

                            FocusableActionButton(
                                onClick = { onMoveToHandheld(game) },
                                containerColor = StatusMint,
                                contentColor = BackgroundObsidian,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PhonelinkRing, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Move to Handheld", fontWeight = FontWeight.Bold)
                            }

                            FocusableActionButton(
                                onClick = { showDeleteServerConfirmDialog = true },
                                containerColor = StatusRed,
                                contentColor = TextPrimary,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete from Server", fontWeight = FontWeight.Bold)
                            }
                        }
                        GameSyncState.LOCAL_ONLY -> {
                            FocusableActionButton(
                                onClick = { onBackupAll(game) },
                                containerColor = StatusBlue,
                                contentColor = TextPrimary,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Backup", fontWeight = FontWeight.Bold)
                            }

                            FocusableActionButton(
                                onClick = { showArchiveConfirmDialog = true },
                                containerColor = StatusAmber,
                                contentColor = BackgroundObsidian,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Archive (Free Space)", fontWeight = FontWeight.Bold)
                            }
                        }
                        GameSyncState.SYNCED -> {
                            if (game.missingLocalExtras) {
                                FocusableActionButton(
                                    onClick = { onDownloadAll(game) },
                                    containerColor = CyanPrimary,
                                    contentColor = BackgroundObsidian,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Download Extras", fontWeight = FontWeight.Bold)
                                }
                            }

                            FocusableActionButton(
                                onClick = { showFreeSpaceConfirmDialog = true },
                                containerColor = StatusAmber,
                                contentColor = BackgroundObsidian,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Free Local Space", fontWeight = FontWeight.Bold)
                            }

                            FocusableActionButton(
                                onClick = { showDeleteServerConfirmDialog = true },
                                containerColor = StatusRed,
                                contentColor = TextPrimary,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete from Server", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Breakdown list of Base, Updates, DLCs, Saves
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (game.baseFiles.isNotEmpty()) {
                        item { CategorySectionHeader("Base Game File", game.baseFiles.size) }
                        items(game.baseFiles) { item ->
                            RomItemRow(item = item, game = game, onDownloadItem = onDownloadItem)
                        }
                    }

                    if (game.updates.isNotEmpty()) {
                        item { CategorySectionHeader("Updates", game.updates.size) }
                        items(game.updates) { item ->
                            RomItemRow(item = item, game = game, onDownloadItem = onDownloadItem)
                        }
                    }

                    if (game.dlcs.isNotEmpty()) {
                        item { CategorySectionHeader("Additional Content (DLCs)", game.dlcs.size) }
                        items(game.dlcs) { item ->
                            RomItemRow(item = item, game = game, onDownloadItem = onDownloadItem)
                        }
                    }

                    if (game.saves.isNotEmpty()) {
                        item { CategorySectionHeader("Save Files", game.saves.size) }
                        items(game.saves) { item ->
                            RomItemRow(item = item, game = game, onDownloadItem = onDownloadItem)
                        }
                    }
                }
            }
        }
    }

    // Archive Confirmation Dialog
    if (showArchiveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = StatusAmber)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Confirm Archive", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    "The game '${game.gameName}' will be uploaded to the server. Local files will only be removed after strict file size and server response verification.\n\nNote: Save files are NEVER automatically deleted.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                FocusableActionButton(
                    onClick = {
                        showArchiveConfirmDialog = false
                        onArchiveAll(game)
                    },
                    containerColor = StatusAmber,
                    contentColor = BackgroundObsidian
                ) {
                    Text("Yes, Upload & Free Space", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                FocusableOutlinedButton(onClick = { showArchiveConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
    }

    // Free Space Confirmation Dialog
    if (showFreeSpaceConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showFreeSpaceConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = StatusAmber)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Free Space on Handheld", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    "Do you want to delete local files for '${game.gameName}'? Since the game is already on the server, you can redownload it whenever you want.\n\nLocal save files will remain untouched.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                FocusableActionButton(
                    onClick = {
                        showFreeSpaceConfirmDialog = false
                        onFreeSpaceLocal(game)
                    },
                    containerColor = StatusAmber,
                    contentColor = BackgroundObsidian
                ) {
                    Text("Delete from Handheld", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                FocusableOutlinedButton(onClick = { showFreeSpaceConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
    }

    // Delete Server Confirmation Dialog
    if (showDeleteServerConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteServerConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = StatusRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete from Server", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        "Warning: Files for '${game.gameName}' hosted on the RomVault server will be permanently deleted.",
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
                }
            },
            confirmButton = {
                FocusableActionButton(
                    onClick = {
                        showDeleteServerConfirmDialog = false
                        onDeleteFromServer(game, keepSavesChecked)
                    },
                    containerColor = StatusRed,
                    contentColor = TextPrimary
                ) {
                    Text("Yes, Delete from Server", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                FocusableOutlinedButton(onClick = { showDeleteServerConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
    }
}

@Composable
private fun SyncStateBadge(syncState: GameSyncState) {
    val (text, color) = when (syncState) {
        GameSyncState.CLOUD_ONLY -> "Cloud" to StatusMint
        GameSyncState.LOCAL_ONLY -> "Local" to StatusBlue
        GameSyncState.SYNCED -> "Synced" to StatusPurple
    }

    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .border(1.dp, color, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CategorySectionHeader(title: String, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = CyanPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .background(CardBorderGlass, CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun RomItemRow(
    item: UnifiedRomItem,
    game: UnifiedGame,
    onDownloadItem: (UnifiedGame, UnifiedRomItem) -> Unit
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = StorageUtils.formatFileSize(item.sizeBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    if (item.existsOnCloud && item.existsOnLocal) {
                        Text("• Present on Server & Local", style = MaterialTheme.typography.labelMedium, color = StatusPurple)
                    } else if (item.existsOnCloud) {
                        Text("• Available on Server", style = MaterialTheme.typography.labelMedium, color = StatusMint)
                    } else if (item.existsOnLocal) {
                        Text("• Handheld Only", style = MaterialTheme.typography.labelMedium, color = StatusBlue)
                    }
                }
            }

            if (item.existsOnCloud && !item.existsOnLocal) {
                FocusableActionButton(
                    onClick = { onDownloadItem(game, item) },
                    containerColor = CyanPrimary,
                    contentColor = BackgroundObsidian,
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Download", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
