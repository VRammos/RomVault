package com.romvault.app.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.romvault.app.data.ServerRepository
import com.romvault.app.data.model.ConsoleLibrary
import com.romvault.app.data.model.GameEntry
import com.romvault.app.data.model.RomItem
import com.romvault.app.data.model.ServerStatus
import com.romvault.app.data.model.TransferProgress
import com.romvault.app.data.prefs.VaultPreferences
import com.romvault.app.data.scanner.RomCatalogScanner
import com.romvault.app.network.NetworkUtils
import com.romvault.app.security.SafePathResolver
import com.romvault.app.service.RomServerService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class ServerViewModel(application: Application) : AndroidViewModel(application) {

    private val vaultPreferences = VaultPreferences(application)
    private val catalogScanner = RomCatalogScanner()

    val serverStatus: StateFlow<ServerStatus> = ServerRepository.serverStatus
    val activeTransfers: StateFlow<List<TransferProgress>> = ServerRepository.activeTransfers

    val rootFolderPath: StateFlow<String> = vaultPreferences.rootFolderPathFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = VaultPreferences.DEFAULT_ROOT_PATH
        )

    val serverPort: StateFlow<Int> = vaultPreferences.serverPortFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = VaultPreferences.DEFAULT_PORT
        )

    val serverPin: StateFlow<String> = vaultPreferences.serverPinFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = VaultPreferences.DEFAULT_PIN
        )

    val consoleCustomIcons: StateFlow<Map<String, String>> = vaultPreferences.consoleCustomIconsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val hiddenConsoles: StateFlow<Set<String>> = vaultPreferences.hiddenConsolesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val hiddenGames: StateFlow<Set<String>> = vaultPreferences.hiddenGamesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    private val _scannedRoms = MutableStateFlow<List<RomItem>>(emptyList())
    val scannedRoms: StateFlow<List<RomItem>> = _scannedRoms.asStateFlow()

    val consoleLibraries: StateFlow<List<ConsoleLibrary>> = scannedRoms
        .map { roms -> catalogScanner.buildConsoleLibraries(roms) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasStoragePermission = MutableStateFlow(false)
    val hasStoragePermission: StateFlow<Boolean> = _hasStoragePermission.asStateFlow()

    private val _networkTypeName = MutableStateFlow("Offline")
    val networkTypeName: StateFlow<String> = _networkTypeName.asStateFlow()

    init {
        checkPermissionState()
        refreshNetworkInfo()
        viewModelScope.launch {
            combine(rootFolderPath, hiddenConsoles, hiddenGames) { path, consoles, games ->
                Triple(path, consoles, games)
            }.collect { (path, consoles, games) ->
                RomServerService.ktorServer.hiddenConsoles = consoles
                RomServerService.ktorServer.hiddenGames = games
                if (_hasStoragePermission.value) {
                    rescanStorage()
                }
            }
        }
        viewModelScope.launch {
            ServerRepository.libraryRescanEvent.collect {
                if (_hasStoragePermission.value) {
                    rescanStorage()
                }
            }
        }
    }

    fun setSelectedTab(tab: Int) {
        _selectedTab.value = tab
    }

    fun checkPermissionState() {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
        _hasStoragePermission.value = granted
        refreshNetworkInfo()
        if (granted && _scannedRoms.value.isEmpty() && !_isScanning.value) {
            rescanStorage()
        }
    }

    fun refreshNetworkInfo() {
        _networkTypeName.value = NetworkUtils.getNetworkTypeName()
    }

    fun toggleServer() {
        ServerRepository.toggleServer(getApplication())
        refreshNetworkInfo()
    }

    fun onFolderSelected(uri: Uri, context: Context) {
        val file = NetworkUtils.resolveTreeUriToFile(uri)
        if (file == null) {
            Toast.makeText(context, "Could not resolve selected folder path.", Toast.LENGTH_SHORT).show()
            return
        }
        applyFolder(file, context)
    }

    fun onManualPathEntered(path: String, context: Context) {
        val file = File(path)
        applyFolder(file, context)
    }

    private fun applyFolder(file: File, context: Context) {
        if (serverStatus.value.isRunning) {
            Toast.makeText(context, "Stop server to change folder", Toast.LENGTH_SHORT).show()
            return
        }

        val success = SafePathResolver.setJailRoot(context, file)
        if (success) {
            val canonicalPath = try { file.canonicalPath } catch (e: Exception) { file.absolutePath }
            viewModelScope.launch {
                updateRootFolder(canonicalPath)
                Toast.makeText(context, "ROMs folder set to: $canonicalPath", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(
                context,
                "Invalid folder! Selecting system or device root is not allowed.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun generateNewPin(): String {
        val newPin = "%04d".format((0..9999).random())
        updatePin(newPin)
        return newPin
    }

    fun updateRootFolder(path: String) {
        viewModelScope.launch {
            ServerRepository.updateRootFolder(getApplication(), path)
            rescanStorage()
        }
    }

    fun updatePort(port: Int) {
        viewModelScope.launch {
            ServerRepository.updatePort(getApplication(), port)
            if (serverStatus.value.isRunning) {
                ServerRepository.stopServer(getApplication())
                delay(500)
                ServerRepository.startServer(getApplication())
            }
        }
    }

    fun updatePin(pin: String) {
        viewModelScope.launch {
            ServerRepository.updatePin(getApplication(), pin)
            if (serverStatus.value.isRunning) {
                ServerRepository.stopServer(getApplication())
                delay(500)
                ServerRepository.startServer(getApplication())
            }
        }
    }

    fun setCustomConsoleIcon(consoleName: String, uri: Uri) {
        viewModelScope.launch {
            vaultPreferences.saveCustomConsoleIcon(consoleName, uri)
            rescanStorage()
        }
    }

    fun restoreDefaultConsoleIcon(consoleName: String) {
        viewModelScope.launch {
            vaultPreferences.removeCustomConsoleIcon(consoleName)
            rescanStorage()
        }
    }

    fun addHiddenConsole(console: String) {
        viewModelScope.launch {
            vaultPreferences.addHiddenConsole(console)
            rescanStorage()
        }
    }

    fun removeHiddenConsole(console: String) {
        viewModelScope.launch {
            vaultPreferences.removeHiddenConsole(console)
            rescanStorage()
        }
    }

    fun addHiddenGame(game: String) {
        viewModelScope.launch {
            vaultPreferences.addHiddenGame(game)
            rescanStorage()
        }
    }

    fun removeHiddenGame(game: String) {
        viewModelScope.launch {
            vaultPreferences.removeHiddenGame(game)
            rescanStorage()
        }
    }

    fun deleteGames(games: List<GameEntry>, keepSaves: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val rootDir = File(rootFolderPath.value)
            val itemsToDelete = mutableListOf<RomItem>()
            for (game in games) {
                itemsToDelete.addAll(game.baseFiles)
                itemsToDelete.addAll(game.updates)
                itemsToDelete.addAll(game.dlcs)
                if (!keepSaves) {
                    itemsToDelete.addAll(game.saves)
                }
            }

            for (item in itemsToDelete) {
                val file = File(rootDir, item.relativePath)
                if (file.exists()) {
                    val parent = file.parentFile
                    file.delete()
                    cleanEmptyParentDirectories(parent, rootDir)
                }
            }

            rescanStorage()
        }
    }

    private fun cleanEmptyParentDirectories(startDir: File?, rootDir: File) {
        var curr = startDir
        val rootCanonical = rootDir.canonicalFile
        while (curr != null && curr.canonicalFile != rootCanonical) {
            val currCanonical = curr.canonicalFile
            if (currCanonical.parentFile?.canonicalFile == rootCanonical) {
                break
            }
            val contents = curr.listFiles()
            if (contents != null && contents.isEmpty()) {
                val parent = curr.parentFile
                curr.delete()
                curr = parent
            } else {
                break
            }
        }
    }

    private var rescanJob: Job? = null

    fun rescanStorage() {
        val prevJob = rescanJob
        rescanJob = viewModelScope.launch {
            prevJob?.cancelAndJoin()
            _isScanning.value = true
            try {
                val currentPath = rootFolderPath.value
                val currentHiddenConsoles = hiddenConsoles.value
                val currentHiddenGames = hiddenGames.value
                val roms = catalogScanner.scanCatalog(currentPath, currentHiddenConsoles, currentHiddenGames)
                _scannedRoms.value = roms

                val currentStatus = ServerRepository.serverStatus.value
                ServerRepository.updateServerStatus(currentStatus.copy(totalRoms = roms.size))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ServerViewModel", "Error scanning ROM catalog", e)
            } finally {
                _isScanning.value = false
            }
        }
    }
}
