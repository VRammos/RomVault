package com.romvault.app.data

import android.content.Context
import com.romvault.app.data.model.ServerStatus
import com.romvault.app.data.model.TransferProgress
import com.romvault.app.data.prefs.VaultPreferences
import com.romvault.app.service.RomServerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

object ServerRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _serverStatus = MutableStateFlow(
        ServerStatus(
            isRunning = false,
            ipAddress = "127.0.0.1",
            port = VaultPreferences.DEFAULT_PORT,
            pin = VaultPreferences.DEFAULT_PIN,
            activeTransfers = 0,
            totalRoms = 0
        )
    )
    val serverStatus: StateFlow<ServerStatus> = _serverStatus.asStateFlow()

    private val _activeTransfers = MutableStateFlow<List<TransferProgress>>(emptyList())
    val activeTransfers: StateFlow<List<TransferProgress>> = _activeTransfers.asStateFlow()

    private val _libraryRescanRequest = MutableSharedFlow<Unit>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val _libraryRescanEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val libraryRescanEvent: SharedFlow<Unit> = _libraryRescanEvent.asSharedFlow()

    init {
        repositoryScope.launch {
            @OptIn(FlowPreview::class)
            _libraryRescanRequest
                .debounce(300L)
                .collect {
                    _libraryRescanEvent.emit(Unit)
                }
        }
    }

    fun notifyLibraryChanged() {
        _libraryRescanRequest.tryEmit(Unit)
    }

    fun updateLastActivity() {
        RomServerService.notifyActivity()
    }

    fun updateServerStatus(status: ServerStatus) {
        _serverStatus.value = status
    }

    fun updateActiveTransfers(transfers: List<TransferProgress>) {
        _activeTransfers.value = transfers
        _serverStatus.value = _serverStatus.value.copy(activeTransfers = transfers.size)
    }

    fun startServer(context: Context) {
        RomServerService.startService(context)
    }

    fun stopServer(context: Context) {
        RomServerService.stopService(context)
    }

    fun toggleServer(context: Context) {
        RomServerService.toggleService(context)
    }

    suspend fun updateRootFolder(context: Context, path: String) {
        val prefs = VaultPreferences(context.applicationContext)
        prefs.setRootFolderPath(path)
    }

    suspend fun updatePort(context: Context, port: Int) {
        val prefs = VaultPreferences(context.applicationContext)
        prefs.setServerPort(port)
        _serverStatus.value = _serverStatus.value.copy(port = port)
    }

    suspend fun updatePin(context: Context, pin: String) {
        val prefs = VaultPreferences(context.applicationContext)
        prefs.setServerPin(pin)
        _serverStatus.value = _serverStatus.value.copy(pin = pin)
    }

    fun resetState() {
        _serverStatus.value = ServerStatus(
            isRunning = false,
            ipAddress = "127.0.0.1",
            port = VaultPreferences.DEFAULT_PORT,
            pin = VaultPreferences.DEFAULT_PIN,
            activeTransfers = 0,
            totalRoms = 0
        )
        _activeTransfers.value = emptyList()
    }
}
