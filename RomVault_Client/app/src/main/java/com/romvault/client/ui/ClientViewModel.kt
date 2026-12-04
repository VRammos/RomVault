package com.romvault.client.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.romvault.client.data.model.ConsoleLibrary
import com.romvault.client.data.model.ConsoleSummary
import com.romvault.client.data.model.DiscoveredServer
import com.romvault.client.data.model.GameEntry
import com.romvault.client.data.model.GameSyncState
import com.romvault.client.data.model.RomItem
import com.romvault.client.data.model.ServerStatus
import com.romvault.client.data.model.TransferDirection
import com.romvault.client.data.model.TransferStatus
import com.romvault.client.data.model.TransferTask
import com.romvault.client.data.model.UnifiedGame
import com.romvault.client.data.model.UnifiedRomItem
import com.romvault.client.data.network.NsdDiscoveryManager
import com.romvault.client.data.network.RomVaultApiClient
import com.romvault.client.data.prefs.ClientPreferences
import com.romvault.client.data.scanner.LocalRomScanner
import com.romvault.client.service.TransferService
import com.romvault.client.utils.StorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class DownloadConfirmInfo(
    val game: UnifiedGame,
    val item: UnifiedRomItem? = null,
    val filesToDownload: List<UnifiedRomItem>,
    val totalSizeBytes: Long,
    val suggestedFolder: String?,
    val moveModeDeleteFromServer: Boolean = false
)

data class BatchDownloadConfirmInfo(
    val selectedGames: List<UnifiedGame>,
    val filesToDownloadCount: Int,
    val totalSizeBytes: Long,
    val suggestedFolder: String?
)

data class BatchArchiveConfirmInfo(
    val selectedGames: List<UnifiedGame>,
    val localOnlyCount: Int,
    val syncedCount: Int,
    val totalSizeBytes: Long
)

data class BatchDeleteRemoteConfirmInfo(
    val selectedGames: List<UnifiedGame>,
    val remoteFilesCount: Int,
    val totalSizeBytes: Long
)

sealed class ConnectionState {
    object Disconnected : ConnectionState()
    object Connecting : ConnectionState()
    data class Connected(val ip: String, val port: Int) : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}

sealed class UiEvent {
    data class RequestFolderPicker(val initialUri: String?, val pendingGame: UnifiedGame, val pendingItem: UnifiedRomItem? = null) : UiEvent()
    data class ShowToast(val message: String) : UiEvent()
}

class ClientViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "ClientViewModel"
    }

    private val prefs = ClientPreferences(application)
    private val apiClient = RomVaultApiClient()
    private val localScanner = LocalRomScanner()
    private val nsdManager = NsdDiscoveryManager(application)

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _serverStatus = MutableStateFlow<ServerStatus?>(null)
    val serverStatus: StateFlow<ServerStatus?> = _serverStatus.asStateFlow()

    private val _cloudLibrary = MutableStateFlow<List<ConsoleLibrary>>(emptyList())
    val cloudLibrary: StateFlow<List<ConsoleLibrary>> = _cloudLibrary.asStateFlow()

    private val _localLibrary = MutableStateFlow<List<ConsoleLibrary>>(emptyList())
    val localLibrary: StateFlow<List<ConsoleLibrary>> = _localLibrary.asStateFlow()

    private val _unifiedGames = MutableStateFlow<List<UnifiedGame>>(emptyList())
    val unifiedGames: StateFlow<List<UnifiedGame>> = _unifiedGames.asStateFlow()

    private val _selectedConsole = MutableStateFlow<String?>(null)
    val selectedConsole: StateFlow<String?> = _selectedConsole.asStateFlow()

    private val _consoleSummaries = MutableStateFlow<List<ConsoleSummary>>(emptyList())
    val consoleSummaries: StateFlow<List<ConsoleSummary>> = _consoleSummaries.asStateFlow()

    private val _selectedOriginFilter = MutableStateFlow("All")
    val selectedOriginFilter: StateFlow<String> = _selectedOriginFilter.asStateFlow()

    private val _selectedGame = MutableStateFlow<UnifiedGame?>(null)
    val selectedGame: StateFlow<UnifiedGame?> = _selectedGame.asStateFlow()

    private val _consoleFolders = MutableStateFlow<Map<String, String>>(prefs.consoleFolders)
    val consoleFolders: StateFlow<Map<String, String>> = _consoleFolders.asStateFlow()

    private val _consoleCustomIcons = MutableStateFlow<Map<String, String>>(prefs.consoleCustomIcons)
    val consoleCustomIcons: StateFlow<Map<String, String>> = _consoleCustomIcons.asStateFlow()

    private val _hiddenConsoles = MutableStateFlow<Set<String>>(prefs.hiddenConsoles)
    val hiddenConsoles: StateFlow<Set<String>> = _hiddenConsoles.asStateFlow()

    private val _hiddenGames = MutableStateFlow<Set<String>>(prefs.hiddenGames)
    val hiddenGames: StateFlow<Set<String>> = _hiddenGames.asStateFlow()

    private val _downloadConfirmInfo = MutableStateFlow<DownloadConfirmInfo?>(null)
    val downloadConfirmInfo: StateFlow<DownloadConfirmInfo?> = _downloadConfirmInfo.asStateFlow()

    private val _batchDownloadConfirmInfo = MutableStateFlow<BatchDownloadConfirmInfo?>(null)
    val batchDownloadConfirmInfo: StateFlow<BatchDownloadConfirmInfo?> = _batchDownloadConfirmInfo.asStateFlow()

    private val _batchArchiveConfirmInfo = MutableStateFlow<BatchArchiveConfirmInfo?>(null)
    val batchArchiveConfirmInfo: StateFlow<BatchArchiveConfirmInfo?> = _batchArchiveConfirmInfo.asStateFlow()

    private val _batchDeleteRemoteConfirmInfo = MutableStateFlow<BatchDeleteRemoteConfirmInfo?>(null)
    val batchDeleteRemoteConfirmInfo: StateFlow<BatchDeleteRemoteConfirmInfo?> = _batchDeleteRemoteConfirmInfo.asStateFlow()

    /* --- Batch Selection Mode States --- */
    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedGameKeys = MutableStateFlow<Set<String>>(emptySet())
    val selectedGameKeys: StateFlow<Set<String>> = _selectedGameKeys.asStateFlow()

    private val _showHiddenItemsModal = MutableStateFlow(false)
    val showHiddenItemsModal: StateFlow<Boolean> = _showHiddenItemsModal.asStateFlow()

    private val _activeTab = MutableStateFlow(0) // 0: Library, 1: Transfers, 2: Connection
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    private val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    val discoveredServers: StateFlow<List<DiscoveredServer>> = nsdManager.discoveredServers

    var serverIp: String = prefs.serverIp
    var serverPort: Int = prefs.serverPort
    var serverPin: String = prefs.serverPin
    var localStoragePath: String = prefs.localStoragePath
    var lastDownloadTreeUri: String? = prefs.lastDownloadTreeUri

    init {
        nsdManager.startDiscovery()
        scanLocalStorage()
        if (serverIp.isNotBlank()) {
            connect(serverIp, serverPort, serverPin)
        }
    }

    fun setTab(tabIndex: Int) {
        exitSelectionMode()
        _activeTab.value = tabIndex
    }

    fun setOriginFilter(filter: String) {
        _selectedOriginFilter.value = filter
    }

    fun selectConsole(console: String?) {
        exitSelectionMode()
        _selectedConsole.value = console
    }

    fun selectGame(game: UnifiedGame?) {
        _selectedGame.value = game
    }

    /* --- Selection Mode Methods --- */

    fun enterSelectionMode(initialGameKey: String? = null) {
        _isSelectionMode.value = true
        if (initialGameKey != null) {
            _selectedGameKeys.value = setOf(initialGameKey)
        } else {
            _selectedGameKeys.value = emptySet()
        }
    }

    fun exitSelectionMode() {
        _isSelectionMode.value = false
        _selectedGameKeys.value = emptySet()
    }

    fun toggleGameSelection(gameKey: String) {
        val current = _selectedGameKeys.value.toMutableSet()
        if (current.contains(gameKey)) {
            current.remove(gameKey)
        } else {
            current.add(gameKey)
        }
        _selectedGameKeys.value = current
    }

    fun selectAllVisibleGames(visibleGames: List<UnifiedGame>) {
        val visibleKeys = visibleGames.map { "${it.console}|${it.gameName}" }.toSet()
        val current = _selectedGameKeys.value
        if (current.containsAll(visibleKeys) && visibleKeys.isNotEmpty()) {
            _selectedGameKeys.value = current - visibleKeys
        } else {
            _selectedGameKeys.value = current + visibleKeys
        }
    }

    fun connect(ip: String, port: Int, pin: String) {
        serverIp = ip
        serverPort = port
        serverPin = pin

        prefs.serverIp = ip
        prefs.serverPort = port
        prefs.serverPin = pin

        viewModelScope.launch {
            _connectionState.value = ConnectionState.Connecting
            val statusResult = apiClient.fetchStatus(ip, port, pin)

            statusResult.fold(
                onSuccess = { status ->
                    _serverStatus.value = status
                    _connectionState.value = ConnectionState.Connected(ip, port)
                    fetchCloudLibrary()
                },
                onFailure = { error ->
                    Log.e(TAG, "Connection failed to $ip:$port", error)
                    _connectionState.value = ConnectionState.Error(error.message ?: "Error connecting")
                }
            )
        }
    }

    fun refresh() {
        if (connectionState.value is ConnectionState.Connected) {
            connect(serverIp, serverPort, serverPin)
        } else {
            scanLocalStorage()
        }
    }

    fun fetchCloudLibrary() {
        viewModelScope.launch {
            val libraryResult = apiClient.fetchLibrary(serverIp, serverPort, serverPin)
            libraryResult.fold(
                onSuccess = { libraries ->
                    _cloudLibrary.value = libraries
                    mergeLibraries()
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to fetch cloud library", error)
                    _uiEvents.emit(UiEvent.ShowToast("Error loading cloud library: ${error.message}"))
                }
            )
        }
    }

    fun scanLocalStorage() {
        viewModelScope.launch {
            val roms = localScanner.scanCatalog(
                rootDirPath = localStoragePath,
                consoleFolders = _consoleFolders.value,
                hiddenConsoles = _hiddenConsoles.value,
                hiddenGames = _hiddenGames.value
            )
            val libraries = localScanner.buildConsoleLibraries(roms)
            _localLibrary.value = libraries
            mergeLibraries()
        }
    }

    fun setLocalRomRoot(file: File): Boolean {
        val hasActiveTransfers = TransferService.tasksState.value.any {
            it.status == TransferStatus.PENDING || it.status == TransferStatus.IN_PROGRESS
        }
        if (hasActiveTransfers) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("Cannot change ROMs folder while a transfer is in progress"))
            }
            return false
        }

        val success = StorageUtils.setLocalRomRoot(getApplication(), file)
        if (success) {
            localStoragePath = StorageUtils.initLocalRomRoot(getApplication()).absolutePath
            scanLocalStorage()
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("ROMs folder updated to: $localStoragePath"))
            }
        }
        return success
    }

    fun updateLocalStoragePath(path: String) {
        setLocalRomRoot(File(path))
    }

    fun updateDownloadTreeUri(uriStr: String) {
        lastDownloadTreeUri = uriStr
        prefs.lastDownloadTreeUri = uriStr
    }

    /* --- Console Custom Folder, Custom Icons & Hidden Items Management --- */

    fun setConsoleFolder(console: String, uri: Uri) {
        val path = StorageUtils.getAbsolutePathFromTreeUri(getApplication(), uri)
        if (!path.isNullOrBlank()) {
            prefs.setConsoleFolder(console, path)
            _consoleFolders.value = prefs.consoleFolders
            scanLocalStorage()
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("$console folder set to: $path"))
            }
        }
    }

    fun clearConsoleFolder(console: String) {
        prefs.removeConsoleFolder(console)
        _consoleFolders.value = prefs.consoleFolders
        scanLocalStorage()
        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowToast("$console folder restored to default"))
        }
    }

    fun setConsoleCustomIcon(console: String, uri: Uri) {
        val path = prefs.copyIconUriToInternalStorage(console, uri)
        if (path != null) {
            _consoleCustomIcons.value = prefs.consoleCustomIcons
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("$console icon updated!"))
            }
        }
    }

    fun removeConsoleCustomIcon(console: String) {
        prefs.removeConsoleCustomIcon(console)
        _consoleCustomIcons.value = prefs.consoleCustomIcons
        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowToast("$console icon restored"))
        }
    }

    fun hideConsole(console: String) {
        prefs.hideConsole(console)
        _hiddenConsoles.value = prefs.hiddenConsoles
        if (_selectedConsole.value == console) {
            _selectedConsole.value = null
        }
        mergeLibraries()
        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowToast("$console hidden"))
        }
    }

    fun unhideConsole(console: String) {
        prefs.unhideConsole(console)
        _hiddenConsoles.value = prefs.hiddenConsoles
        scanLocalStorage()
    }

    fun hideGame(game: UnifiedGame) {
        val gameKey = "${game.console}|${game.gameName}"
        prefs.hideGame(gameKey)
        _hiddenGames.value = prefs.hiddenGames
        _selectedGame.value = null
        mergeLibraries()
        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowToast("'${game.gameName}' hidden"))
        }
    }

    fun unhideGame(gameKey: String) {
        prefs.unhideGame(gameKey)
        _hiddenGames.value = prefs.hiddenGames
        scanLocalStorage()
    }

    fun openHiddenItemsModal() {
        _showHiddenItemsModal.value = true
    }

    fun dismissHiddenItemsModal() {
        _showHiddenItemsModal.value = false
    }

    /* --- Download Confirmation Dialog Flow --- */

    fun openDownloadConfirmDialog(game: UnifiedGame, item: UnifiedRomItem? = null, moveMode: Boolean = false) {
        val filesToDownload = if (item != null) {
            if (item.existsOnCloud) listOf(item) else emptyList()
        } else {
            (game.baseFiles + game.updates + game.dlcs).filter { it.existsOnCloud }
        }

        if (filesToDownload.isEmpty()) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("No cloud files available for download"))
            }
            return
        }

        val totalSize = filesToDownload.sumOf { it.sizeBytes }

        val suggestedFolder = _consoleFolders.value[game.console]
            ?: lastDownloadTreeUri?.let { StorageUtils.getAbsolutePathFromTreeUri(getApplication(), Uri.parse(it)) }
            ?: localStoragePath

        _downloadConfirmInfo.value = DownloadConfirmInfo(
            game = game,
            item = item,
            filesToDownload = filesToDownload,
            totalSizeBytes = totalSize,
            suggestedFolder = suggestedFolder,
            moveModeDeleteFromServer = moveMode
        )
    }

    fun dismissDownloadConfirmDialog() {
        _downloadConfirmInfo.value = null
    }

    fun confirmDownloadInSuggestedFolder(info: DownloadConfirmInfo) {
        val destDirPath = info.suggestedFolder
        if (destDirPath.isNullOrBlank()) {
            requestChooseFolderForDownload(info)
            return
        }

        dismissDownloadConfirmDialog()

        val tasksToEnqueue = info.filesToDownload.map { rom ->
            TransferTask(
                direction = TransferDirection.DOWNLOAD,
                fileName = rom.name,
                relativePath = rom.relativePath,
                destDirPath = destDirPath,
                console = info.game.console,
                gameName = info.game.gameName,
                totalBytes = rom.sizeBytes,
                deleteFromServerAfterDownload = info.moveModeDeleteFromServer,
                contentType = rom.contentType
            )
        }

        if (tasksToEnqueue.isNotEmpty()) {
            TransferService.enqueue(getApplication(), tasksToEnqueue, serverIp, serverPort, serverPin)
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("${tasksToEnqueue.size} file(s) added to download queue"))
            }
        }
    }

    fun requestChooseFolderForDownload(info: DownloadConfirmInfo) {
        dismissDownloadConfirmDialog()
        startDownloadFlow(info.game, info.item)
    }

    /* --- Reverse Flow: Remote Delete --- */

    fun deleteGameFromServer(game: UnifiedGame, keepSaves: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val filesToDelete = (game.baseFiles + game.updates + game.dlcs + if (keepSaves) emptyList() else game.saves).filter { it.existsOnCloud }
            var deletedCount = 0
            for (item in filesToDelete) {
                val relPath = item.cloudRomItem?.relativePath ?: item.relativePath
                val res = apiClient.deleteRemoteFile(serverIp, serverPort, serverPin, relPath)
                if (res.isSuccess) deletedCount++
            }
            fetchCloudLibrary()
            withContext(Dispatchers.Main) {
                _selectedGame.value = null
                _uiEvents.emit(UiEvent.ShowToast("Removed from server! $deletedCount file(s) deleted."))
            }
        }
    }

    /* --- Batch Action Handlers --- */

    fun openBatchDownloadConfirmDialog(selectedGames: List<UnifiedGame>) {
        val allCloudFiles = selectedGames.flatMap { game ->
            (game.baseFiles + game.updates + game.dlcs).filter { it.existsOnCloud }
        }

        if (allCloudFiles.isEmpty()) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("No cloud files found for selected games"))
            }
            return
        }

        val totalSize = allCloudFiles.sumOf { it.sizeBytes }
        val consoleName = selectedGames.firstOrNull()?.console ?: ""
        val suggestedFolder = _consoleFolders.value[consoleName]
            ?: lastDownloadTreeUri?.let { StorageUtils.getAbsolutePathFromTreeUri(getApplication(), Uri.parse(it)) }
            ?: localStoragePath

        _batchDownloadConfirmInfo.value = BatchDownloadConfirmInfo(
            selectedGames = selectedGames,
            filesToDownloadCount = allCloudFiles.size,
            totalSizeBytes = totalSize,
            suggestedFolder = suggestedFolder
        )
    }

    fun dismissBatchDownloadConfirmDialog() {
        _batchDownloadConfirmInfo.value = null
    }

    fun confirmBatchDownload(info: BatchDownloadConfirmInfo) {
        val destDirPath = info.suggestedFolder
        if (destDirPath.isNullOrBlank()) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("Destination folder not configured"))
            }
            return
        }

        dismissBatchDownloadConfirmDialog()

        val tasksToEnqueue = info.selectedGames.flatMap { game ->
            val files = (game.baseFiles + game.updates + game.dlcs).filter { it.existsOnCloud }
            files.map { rom ->
                TransferTask(
                    direction = TransferDirection.DOWNLOAD,
                    fileName = rom.name,
                    relativePath = rom.relativePath,
                    destDirPath = destDirPath,
                    console = game.console,
                    gameName = game.gameName,
                    totalBytes = rom.sizeBytes,
                    contentType = rom.contentType
                )
            }
        }

        if (tasksToEnqueue.isNotEmpty()) {
            TransferService.enqueue(getApplication(), tasksToEnqueue, serverIp, serverPort, serverPin)
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("${tasksToEnqueue.size} file(s) from ${info.selectedGames.size} game(s) queued for download"))
            }
        }
        exitSelectionMode()
    }

    fun executeBatchBackup(selectedGames: List<UnifiedGame>) {
        val localGames = selectedGames.filter { it.hasLocalContent }
        if (localGames.isEmpty()) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("No local games selected for backup"))
            }
            return
        }

        var totalTasks = 0
        for (game in localGames) {
            enqueueUploads(game, deleteAfterUpload = false)
            totalTasks++
        }

        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowToast("Backup started for $totalTasks game(s)"))
        }
        exitSelectionMode()
    }

    fun openBatchArchiveConfirmDialog(selectedGames: List<UnifiedGame>) {
        val localGames = selectedGames.filter { it.hasLocalContent }
        if (localGames.isEmpty()) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("No local games selected for archiving/freeing space"))
            }
            return
        }

        val localOnlyCount = localGames.count { it.syncState == GameSyncState.LOCAL_ONLY }
        val syncedCount = localGames.count { it.syncState == GameSyncState.SYNCED }
        val totalSize = localGames.sumOf { it.totalSizeBytes }

        _batchArchiveConfirmInfo.value = BatchArchiveConfirmInfo(
            selectedGames = localGames,
            localOnlyCount = localOnlyCount,
            syncedCount = syncedCount,
            totalSizeBytes = totalSize
        )
    }

    fun dismissBatchArchiveConfirmDialog() {
        _batchArchiveConfirmInfo.value = null
    }

    fun confirmBatchArchive(info: BatchArchiveConfirmInfo) {
        dismissBatchArchiveConfirmDialog()

        for (game in info.selectedGames) {
            if (game.syncState == GameSyncState.LOCAL_ONLY) {
                enqueueUploads(game, deleteAfterUpload = true)
            } else if (game.syncState == GameSyncState.SYNCED) {
                freeSpaceLocal(game)
            }
        }

        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowToast("Processing archiving/freeing space for ${info.selectedGames.size} game(s)"))
        }
        exitSelectionMode()
    }

    fun openBatchDeleteRemoteConfirmDialog(selectedGames: List<UnifiedGame>) {
        val cloudGames = selectedGames.filter { it.hasCloudContent }
        if (cloudGames.isEmpty()) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("No cloud games selected to delete from server"))
            }
            return
        }

        val totalFiles = cloudGames.flatMap { g -> (g.baseFiles + g.updates + g.dlcs).filter { it.existsOnCloud } }.size
        val totalSize = cloudGames.sumOf { it.totalSizeBytes }

        _batchDeleteRemoteConfirmInfo.value = BatchDeleteRemoteConfirmInfo(
            selectedGames = cloudGames,
            remoteFilesCount = totalFiles,
            totalSizeBytes = totalSize
        )
    }

    fun dismissBatchDeleteRemoteConfirmDialog() {
        _batchDeleteRemoteConfirmInfo.value = null
    }

    fun confirmBatchDeleteRemote(info: BatchDeleteRemoteConfirmInfo, keepSaves: Boolean = true) {
        dismissBatchDeleteRemoteConfirmDialog()

        viewModelScope.launch(Dispatchers.IO) {
            var totalDeleted = 0
            for (game in info.selectedGames) {
                val files = (game.baseFiles + game.updates + game.dlcs + if (keepSaves) emptyList() else game.saves).filter { it.existsOnCloud }
                for (item in files) {
                    val relPath = item.cloudRomItem?.relativePath ?: item.relativePath
                    val res = apiClient.deleteRemoteFile(serverIp, serverPort, serverPin, relPath)
                    if (res.isSuccess) totalDeleted++
                }
            }
            fetchCloudLibrary()
            withContext(Dispatchers.Main) {
                _uiEvents.emit(UiEvent.ShowToast("Completed: $totalDeleted file(s) removed from server"))
            }
        }
        exitSelectionMode()
    }

    fun executeBatchHide(selectedGames: List<UnifiedGame>) {
        val keys = selectedGames.map { "${it.console}|${it.gameName}" }
        val set = _hiddenGames.value.toMutableSet()
        set.addAll(keys)
        prefs.hiddenGames = set
        _hiddenGames.value = set

        scanLocalStorage()
        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowToast("${selectedGames.size} game(s) hidden from library"))
        }
        exitSelectionMode()
    }

    /* --- Transfer Item Actions: Retry / Clear --- */

    fun retryTransferTask(taskId: String) {
        TransferService.retryTask(getApplication(), taskId)
    }

    fun clearTransferTask(taskId: String) {
        TransferService.clearTask(taskId)
    }

    fun clearCompletedAndFailedTransfers() {
        TransferService.clearCompletedAndFailed()
    }

    fun startDownloadFlow(game: UnifiedGame, item: UnifiedRomItem? = null) {
        viewModelScope.launch {
            _uiEvents.emit(
                UiEvent.RequestFolderPicker(
                    initialUri = lastDownloadTreeUri,
                    pendingGame = game,
                    pendingItem = item
                )
            )
        }
    }

    fun onFolderChosenForDownload(treeUri: Uri, game: UnifiedGame, item: UnifiedRomItem? = null) {
        updateDownloadTreeUri(treeUri.toString())
        val targetDirPath = StorageUtils.getAbsolutePathFromTreeUri(getApplication(), treeUri)

        if (targetDirPath == null || targetDirPath.isBlank()) {
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("Could not resolve selected folder"))
            }
            return
        }

        val destDirPath = targetDirPath
        val filesToDownload = if (item != null) {
            if (item.existsOnCloud) listOf(item) else emptyList()
        } else {
            (game.baseFiles + game.updates + game.dlcs).filter { it.existsOnCloud }
        }

        val tasksToEnqueue = filesToDownload.map { rom ->
            TransferTask(
                direction = TransferDirection.DOWNLOAD,
                fileName = rom.name,
                relativePath = rom.relativePath,
                destDirPath = destDirPath,
                console = game.console,
                gameName = game.gameName,
                totalBytes = rom.sizeBytes,
                contentType = rom.contentType
            )
        }

        if (tasksToEnqueue.isNotEmpty()) {
            TransferService.enqueue(getApplication(), tasksToEnqueue, serverIp, serverPort, serverPin)
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("${tasksToEnqueue.size} file(s) added to download queue"))
            }
        }
    }

    private fun mergeLibraries() {
        viewModelScope.launch(Dispatchers.Default) {
            val cloud = _cloudLibrary.value
            val local = _localLibrary.value
            val hiddenCons = _hiddenConsoles.value
            val hiddenGms = _hiddenGames.value

            val cloudEntriesMap = mutableMapOf<Pair<String, String>, GameEntry>()
            for (consoleLib in cloud) {
                if (hiddenCons.contains(consoleLib.console)) continue
                for (game in consoleLib.games) {
                    val gameKey = "${consoleLib.console}|${game.gameName}"
                    if (hiddenGms.contains(gameKey)) continue
                    val key = Pair(consoleLib.console.lowercase(), game.gameName.lowercase())
                    cloudEntriesMap[key] = game
                }
            }

            val localEntriesMap = mutableMapOf<Pair<String, String>, GameEntry>()
            for (consoleLib in local) {
                if (hiddenCons.contains(consoleLib.console)) continue
                for (game in consoleLib.games) {
                    val gameKey = "${consoleLib.console}|${game.gameName}"
                    if (hiddenGms.contains(gameKey)) continue
                    val key = Pair(consoleLib.console.lowercase(), game.gameName.lowercase())
                    localEntriesMap[key] = game
                }
            }

            val allKeys = (cloudEntriesMap.keys + localEntriesMap.keys).distinct()
            val unifiedList = mutableListOf<UnifiedGame>()

            for (key in allKeys) {
                val cloudEntry = cloudEntriesMap[key]
                val localEntry = localEntriesMap[key]

                val gameName = cloudEntry?.gameName ?: localEntry?.gameName ?: ""
                val console = cloudEntry?.console ?: localEntry?.console ?: ""
                val folderPath = cloudEntry?.folderPath.takeIf { !it.isNull_or_blank() }
                    ?: localEntry?.folderPath ?: ""

                val syncState = when {
                    cloudEntry != null && localEntry != null -> GameSyncState.SYNCED
                    cloudEntry != null -> GameSyncState.CLOUD_ONLY
                    else -> GameSyncState.LOCAL_ONLY
                }

                val baseFiles = mergeRomItems(cloudEntry?.baseFiles ?: emptyList(), localEntry?.baseFiles ?: emptyList(), "GAME")
                val updates = mergeRomItems(cloudEntry?.updates ?: emptyList(), localEntry?.updates ?: emptyList(), "UPDATE")
                val dlcs = mergeRomItems(cloudEntry?.dlcs ?: emptyList(), localEntry?.dlcs ?: emptyList(), "DLC")
                val saves = mergeRomItems(cloudEntry?.saves ?: emptyList(), localEntry?.saves ?: emptyList(), "SAVE")

                val totalSizeBytes = (baseFiles + updates + dlcs + saves).sumOf { it.sizeBytes }

                unifiedList.add(
                    UnifiedGame(
                        gameName = gameName,
                        console = console,
                        folderPath = folderPath,
                        syncState = syncState,
                        totalSizeBytes = totalSizeBytes,
                        cloudEntry = cloudEntry,
                        localEntry = localEntry,
                        baseFiles = baseFiles,
                        updates = updates,
                        dlcs = dlcs,
                        saves = saves
                    )
                )
            }

            unifiedList.sortWith(compareBy({ it.console }, { it.gameName }))
            _unifiedGames.value = unifiedList

            val summaries = unifiedList.groupBy { it.console }
                .map { (console, games) ->
                    val totalGames = games.size
                    val totalSize = games.sumOf { it.totalSizeBytes }
                    val cloudCount = games.count { it.syncState == GameSyncState.CLOUD_ONLY }
                    val localCount = games.count { it.syncState == GameSyncState.LOCAL_ONLY }
                    val syncedCount = games.count { it.syncState == GameSyncState.SYNCED }

                    ConsoleSummary(
                        console = console,
                        gameCount = totalGames,
                        totalSizeBytes = totalSize,
                        cloudCount = cloudCount,
                        localCount = localCount,
                        syncedCount = syncedCount,
                        games = games
                    )
                }
                .sortedBy { it.console }

            _consoleSummaries.value = summaries
        }
    }

    private fun mergeRomItems(cloudItems: List<RomItem>, localItems: List<RomItem>, contentType: String): List<UnifiedRomItem> {
        val cloudMap = cloudItems.associateBy { it.name.lowercase() }
        val localMap = localItems.associateBy { it.name.lowercase() }
        val allNames = (cloudMap.keys + localMap.keys).distinct()

        return allNames.map { lowerName ->
            val cloudItem = cloudMap[lowerName]
            val localItem = localMap[lowerName]

            val name = cloudItem?.name ?: localItem?.name ?: ""
            val relativePath = cloudItem?.relativePath ?: localItem?.relativePath ?: ""
            val size = cloudItem?.sizeBytes ?: localItem?.sizeBytes ?: 0L

            UnifiedRomItem(
                name = name,
                relativePath = relativePath,
                sizeBytes = size,
                contentType = contentType,
                existsOnCloud = cloudItem != null,
                existsOnLocal = localItem != null,
                cloudRomItem = cloudItem,
                localRomItem = localItem
            )
        }
    }

    fun startBackup(game: UnifiedGame) {
        enqueueUploads(game, deleteAfterUpload = false)
    }

    fun startArchive(game: UnifiedGame) {
        enqueueUploads(game, deleteAfterUpload = true)
    }

    private fun enqueueUploads(game: UnifiedGame, deleteAfterUpload: Boolean) {
        val itemsToUpload = (game.baseFiles + game.updates + game.dlcs + game.saves).filter { it.existsOnLocal }
        val tasksToEnqueue = mutableListOf<TransferTask>()

        for (item in itemsToUpload) {
            val localPath = item.localRomItem?.let { romItem ->
                File(localStoragePath, romItem.relativePath).absolutePath
            } ?: continue

            val relPathOnServer = item.cloudRomItem?.relativePath.takeIf { !it.isNull_or_blank() }
                ?: if (game.folderPath.isNotBlank()) "${game.console}/${game.folderPath}/${item.name}"
                else "${game.console}/${item.name}"

            tasksToEnqueue.add(
                TransferTask(
                    direction = TransferDirection.UPLOAD,
                    fileName = item.name,
                    relativePath = relPathOnServer,
                    localFilePath = localPath,
                    console = game.console,
                    gameName = game.gameName,
                    totalBytes = item.sizeBytes,
                    deleteAfterUpload = deleteAfterUpload,
                    contentType = item.contentType
                )
            )
        }

        if (tasksToEnqueue.isNotEmpty()) {
            TransferService.enqueue(getApplication(), tasksToEnqueue, serverIp, serverPort, serverPin)
            val modeText = if (deleteAfterUpload) "archiving (backup + verification)" else "backup"
            viewModelScope.launch {
                _uiEvents.emit(UiEvent.ShowToast("${tasksToEnqueue.size} file(s) added for $modeText"))
            }
        }
    }

    fun freeSpaceLocal(game: UnifiedGame) {
        viewModelScope.launch(Dispatchers.IO) {
            val localItems = (game.baseFiles + game.updates + game.dlcs).filter { it.existsOnLocal && it.existsOnCloud }
            var deletedCount = 0

            for (item in localItems) {
                val romItem = item.localRomItem ?: continue
                val localFile = File(localStoragePath, romItem.relativePath)
                if (localFile.exists() && item.contentType != "SAVE") {
                    if (localFile.delete()) {
                        deletedCount++
                    }
                }
            }

            scanLocalStorage()
            withContext(Dispatchers.Main) {
                _selectedGame.value = null
                _uiEvents.emit(UiEvent.ShowToast("Space freed! $deletedCount file(s) removed from handheld."))
            }
        }
    }

    override fun onCleared() {
        nsdManager.stopDiscovery()
        super.onCleared()
    }
}

private fun String?.isNull_or_blank(): Boolean = this == null || this.isBlank()
