package com.romvault.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.romvault.app.MainActivity
import com.romvault.app.data.ServerRepository
import com.romvault.app.data.model.ServerStatus
import com.romvault.app.data.model.TransferProgress
import com.romvault.app.data.prefs.VaultPreferences
import com.romvault.app.data.scanner.RomCatalogScanner
import com.romvault.app.network.NetworkUtils
import com.romvault.app.network.NsdBroadcaster
import com.romvault.app.security.SafePathResolver
import com.romvault.app.server.KtorRomServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class RomServerService : Service() {

    companion object {
        private const val TAG = "RomServerService"

        const val ACTION_START = "com.romvault.app.ACTION_START"
        const val ACTION_STOP = "com.romvault.app.ACTION_STOP"
        const val ACTION_TOGGLE = "com.romvault.app.ACTION_TOGGLE"

        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "romvault_server_channel"

        val ktorServer = KtorRomServer()
        val nsdBroadcaster = NsdBroadcaster()

        private val _isRunningFlow = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()

        @Volatile
        var lastActivityTimestamp: Long = System.currentTimeMillis()
            private set

        fun notifyActivity() {
            lastActivityTimestamp = System.currentTimeMillis()
        }

        fun startService(context: Context) {
            val intent = Intent(context, RomServerService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, RomServerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun toggleService(context: Context) {
            val intent = Intent(context, RomServerService::class.java).apply {
                action = ACTION_TOGGLE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun formatSpeed(bytesPerSec: Long): String {
            return when {
                bytesPerSec >= 1_073_741_824L -> String.format(Locale.US, "%.1f GB/s", bytesPerSec / 1_073_741_824.0)
                bytesPerSec >= 1_048_576L -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / 1_048_576.0)
                bytesPerSec >= 1024L -> String.format(Locale.US, "%.1f KB/s", bytesPerSec / 1024.0)
                else -> "$bytesPerSec B/s"
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var activeTransfersJob: Job? = null
    private var inactivityCheckJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        SafePathResolver.initJailRoot(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startServer()
            ACTION_STOP -> stopServer()
            ACTION_TOGGLE -> {
                if (ktorServer.isRunning) {
                    stopServer()
                } else {
                    startServer()
                }
            }
            else -> {
                if (!ktorServer.isRunning) {
                    startServer()
                }
            }
        }
        return START_STICKY
    }

    private fun startServer() {
        if (ktorServer.isRunning) return

        serviceScope.launch {
            SafePathResolver.initJailRoot(applicationContext)
            val prefs = VaultPreferences(applicationContext)
            val port = prefs.getServerPort()
            val pin = prefs.getServerPin()
            val rootPath = prefs.getRootFolderPath()
            val rootFile = File(rootPath)

            val hiddenConsoles = prefs.getHiddenConsoles()
            val hiddenGames = prefs.getHiddenGames()
            ktorServer.hiddenConsoles = hiddenConsoles
            ktorServer.hiddenGames = hiddenGames
            ktorServer.onLibraryChanged = { ServerRepository.notifyLibraryChanged() }

            try {
                val roms = RomCatalogScanner().scanCatalog(rootPath, hiddenConsoles, hiddenGames)
                ktorServer.start(port = port, rootFolder = rootFile, pin = pin)
                nsdBroadcaster.registerService(applicationContext, port = port, pinRequired = pin.isNotBlank())
                _isRunningFlow.value = true

                val ip = NetworkUtils.getLocalIpAddress()
                val status = ServerStatus(
                    isRunning = true,
                    ipAddress = ip,
                    port = port,
                    pin = pin,
                    activeTransfers = 0,
                    totalRoms = roms.size
                )
                ServerRepository.updateServerStatus(status)

                acquireLocks()

                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                activeTransfersJob?.cancel()
                activeTransfersJob = serviceScope.launch {
                    ktorServer.activeTransfersFlow.collect { transfersMap ->
                        val transfersList = transfersMap.values.toList()
                        ServerRepository.updateActiveTransfers(transfersList)
                        updateNotification(transfersList)
                    }
                }

                notifyActivity()
                inactivityCheckJob?.cancel()
                inactivityCheckJob = serviceScope.launch {
                    while (true) {
                        kotlinx.coroutines.delay(60_000L)
                        val now = System.currentTimeMillis()
                        val noActiveTransfers = ktorServer.activeTransfersFlow.value.isEmpty()
                        val inactiveDuration = now - lastActivityTimestamp
                        if (noActiveTransfers && inactiveDuration > 30 * 60 * 1000L) {
                            Log.i(TAG, "Stopping server automatically due to 30 minutes of inactivity")
                            stopServer()
                            break
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start server", e)
                stopServer()
            }
        }
    }

    private fun stopServer() {
        serviceScope.launch {
            try {
                activeTransfersJob?.cancel()
                activeTransfersJob = null
                inactivityCheckJob?.cancel()
                inactivityCheckJob = null

                nsdBroadcaster.unregisterService(applicationContext)
                ktorServer.stop()
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping server", e)
            } finally {
                _isRunningFlow.value = false

                val currentStatus = ServerRepository.serverStatus.value
                ServerRepository.updateServerStatus(
                    currentStatus.copy(
                        isRunning = false,
                        activeTransfers = 0
                    )
                )
                ServerRepository.updateActiveTransfers(emptyList())

                releaseLocks()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun acquireLocks() {
        try {
            acquireWakeLock()
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring WakeLock", e)
        }
        try {
            acquireWifiLock()
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring WifiLock", e)
        }
    }

    private fun releaseLocks() {
        try {
            releaseWakeLock()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing WakeLock", e)
        }
        try {
            releaseWifiLock()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing WifiLock", e)
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "RomVault::ServerWakeLock"
                )?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to acquire WakeLock: ${e.message}", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to release WakeLock: ${e.message}", e)
        } finally {
            wakeLock = null
        }
    }

    private fun acquireWifiLock() {
        try {
            if (wifiLock == null) {
                val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                if (wifiManager != null) {
                    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                    } else {
                        @Suppress("DEPRECATION")
                        WifiManager.WIFI_MODE_FULL_HIGH_PERF
                    }
                    wifiLock = wifiManager.createWifiLock(mode, "RomVault::ServerWifiLock").apply {
                        setReferenceCounted(false)
                    }
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to acquire WifiLock: ${e.message}", e)
        }
    }

    private fun releaseWifiLock() {
        try {
            if (wifiLock?.isHeld == true) {
                wifiLock?.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to release WifiLock: ${e.message}", e)
        } finally {
            wifiLock = null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "RomVault Server Channel",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Shows ongoing status and transfer speeds of RomVault HTTP/mDNS server"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(transfers: List<TransferProgress> = emptyList()): Notification {
        val ip = NetworkUtils.getLocalIpAddress()
        val port = ktorServer.currentPort
        val serverUrl = "http://$ip:$port"

        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, RomServerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val totalSpeed = transfers.sumOf { it.speedBytesPerSec }
        val speedText = if (totalSpeed > 0) " | ${formatSpeed(totalSpeed)}" else ""
        val contentText = "$serverUrl$speedText"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("RomVault Server Running")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "STOP", stopPendingIntent)

        if (transfers.isNotEmpty()) {
            val bigText = StringBuilder()
            bigText.append("URL: ").append(serverUrl).append("\n")
            bigText.append("Active Transfers: ").append(transfers.size).append("\n")
            transfers.forEach { transfer ->
                bigText.append("• ").append(transfer.fileName)
                    .append(": ").append(formatSpeed(transfer.speedBytesPerSec)).append("\n")
            }
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(bigText.toString().trimEnd()))
        }

        return builder.build()
    }

    private fun updateNotification(transfers: List<TransferProgress>) {
        if (!ktorServer.isRunning) return
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.notify(NOTIFICATION_ID, buildNotification(transfers))
    }

    override fun onDestroy() {
        stopServer()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
