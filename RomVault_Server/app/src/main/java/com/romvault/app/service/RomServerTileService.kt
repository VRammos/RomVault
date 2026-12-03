package com.romvault.app.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.romvault.app.data.ServerRepository
import com.romvault.app.data.model.ServerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class RomServerTileService : TileService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var listeningJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        listeningJob?.cancel()
        listeningJob = serviceScope.launch {
            ServerRepository.serverStatus.collect { status ->
                updateTileState(status)
            }
        }
    }

    override fun onStopListening() {
        listeningJob?.cancel()
        listeningJob = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        ServerRepository.toggleServer(this)
    }

    private fun updateTileState(status: ServerStatus) {
        val tile = qsTile ?: return
        if (status.isRunning) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = "RomVault (Active)"
            val ipText = if (status.port == 80 || status.port == 0) status.ipAddress else "${status.ipAddress}:${status.port}"
            tile.subtitle = ipText
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "RomVault (Off)"
            tile.subtitle = "Tap to start"
        }
        tile.updateTile()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
