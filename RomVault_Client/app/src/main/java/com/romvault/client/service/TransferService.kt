package com.romvault.client.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.romvault.client.MainActivity
import com.romvault.client.R
import com.romvault.client.data.model.TransferDirection
import com.romvault.client.data.model.TransferStatus
import com.romvault.client.data.model.TransferTask
import com.romvault.client.data.network.RomVaultApiClient
import com.romvault.client.data.scanner.LocalRomScanner
import com.romvault.client.utils.StorageUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream

class TransferService : Service() {

    companion object {
        private const val TAG = "TransferService"
        private const val NOTIFICATION_ID = 8881
        private const val CHANNEL_ID = "romvault_transfers"

        private val _tasks = MutableStateFlow<List<TransferTask>>(emptyList())
        val tasksState: StateFlow<List<TransferTask>> = _tasks.asStateFlow()

        private val _currentTask = MutableStateFlow<TransferTask?>(null)
        val currentTaskState: StateFlow<TransferTask?> = _currentTask.asStateFlow()

        fun enqueue(context: Context, tasks: List<TransferTask>, ip: String, port: Int, pin: String) {
            val intent = Intent(context, TransferService::class.java).apply {
                action = ACTION_ENQUEUE
                putExtra(EXTRA_IP, ip)
                putExtra(EXTRA_PORT, port)
                putExtra(EXTRA_PIN, pin)
            }
            synchronized(_tasks) {
                val current = _tasks.value.toMutableList()
                current.addAll(tasks)
                _tasks.value = current
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun retryTask(context: Context, taskId: String) {
            synchronized(_tasks) {
                _tasks.value = _tasks.value.map {
                    if (it.id == taskId) {
                        it.copy(
                            status = TransferStatus.PENDING,
                            bytesTransferred = 0L,
                            errorMessage = null
                        )
                    } else it
                }
            }
            val intent = Intent(context, TransferService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun clearTask(taskId: String) {
            synchronized(_tasks) {
                _tasks.value = _tasks.value.filter { it.id != taskId }
            }
        }

        fun clearCompletedAndFailed() {
            synchronized(_tasks) {
                _tasks.value = _tasks.value.filter {
                    it.status == TransferStatus.PENDING || it.status == TransferStatus.IN_PROGRESS
                }
            }
        }

        fun cancelTask(taskId: String) {
            synchronized(_tasks) {
                _tasks.value = _tasks.value.map {
                    if (it.id == taskId && (it.status == TransferStatus.PENDING || it.status == TransferStatus.IN_PROGRESS)) {
                        it.copy(status = TransferStatus.CANCELLED)
                    } else it
                }
            }
        }

        fun cancelAll() {
            synchronized(_tasks) {
                _tasks.value = _tasks.value.map {
                    if (it.status == TransferStatus.PENDING || it.status == TransferStatus.IN_PROGRESS) {
                        it.copy(status = TransferStatus.CANCELLED)
                    } else it
                }
            }
        }

        const val ACTION_ENQUEUE = "com.romvault.client.ENQUEUE"
        const val EXTRA_IP = "extra_ip"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_PIN = "extra_pin"
    }

    inner class LocalBinder : Binder() {
        fun getService(): TransferService = this@TransferService
    }

    private val binder = LocalBinder()
    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    private val apiClient = RomVaultApiClient()

    private var serverIp: String = ""
    private var serverPort: Int = 8080
    private var serverPin: String = ""

    private var isProcessingQueue = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RomVaultClient::TransferWakeLock")

        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION")
        wifiLock = wifiManager.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "RomVaultClient::TransferWifiLock")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent != null) {
            serverIp = intent.getStringExtra(EXTRA_IP) ?: serverIp
            serverPort = intent.getIntExtra(EXTRA_PORT, serverPort)
            serverPin = intent.getStringExtra(EXTRA_PIN) ?: serverPin
        }

        startForeground(NOTIFICATION_ID, buildNotification("Preparando transferências...", 0f))
        acquireLocks()
        processNextInQueue()

        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    private fun acquireLocks() {
        try {
            if (wakeLock?.isHeld == false) wakeLock?.acquire(10 * 60 * 1000L)
            if (wifiLock?.isHeld == false) wifiLock?.acquire()
        } catch (e: Exception) {
            Log.w(TAG, "Error acquiring locks: ${e.message}")
        }
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing locks: ${e.message}")
        }
    }

    private fun processNextInQueue() {
        if (isProcessingQueue) return

        serviceScope.launch {
            isProcessingQueue = true
            while (true) {
                val nextTask = synchronized(_tasks) {
                    _tasks.value.firstOrNull { it.status == TransferStatus.PENDING }
                }

                if (nextTask == null) {
                    _currentTask.value = null
                    isProcessingQueue = false
                    releaseLocks()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                _currentTask.value = nextTask
                updateTaskStatus(nextTask.id, TransferStatus.IN_PROGRESS)

                if (nextTask.direction == TransferDirection.DOWNLOAD) {
                    executeDownload(nextTask)
                } else {
                    executeUpload(nextTask)
                }
            }
        }
    }

    private suspend fun executeDownload(task: TransferTask) {
        val destDir = File(task.destDirPath)
        if (!destDir.exists()) {
            destDir.mkdirs()
        }

        val partFile = File(destDir, "${task.fileName}.part")
        val targetFile = File(destDir, task.fileName)

        val startOffset = if (partFile.exists()) partFile.length() else 0L
        var bytesTransferred = startOffset
        val totalBytes = task.totalBytes

        updateTaskProgress(task.id, bytesTransferred, totalBytes, 0L)

        try {
            val response = apiClient.downloadStream(
                ip = serverIp,
                port = serverPort,
                pin = serverPin,
                relativePath = task.relativePath,
                startByte = startOffset
            )

            if (!response.isSuccessful && response.code != 206 && response.code != 200) {
                val errorMsg = "Download HTTP Error ${response.code}: ${response.message}"
                failTask(task.id, errorMsg)
                response.close()
                return
            }

            val body = response.body
            if (body == null) {
                failTask(task.id, "Corpo de resposta vazio do servidor")
                response.close()
                return
            }

            val isPartialContent = response.code == 206
            val appendMode = isPartialContent && startOffset > 0

            val currentStart = if (appendMode) startOffset else 0L
            bytesTransferred = currentStart

            val outputStream = BufferedOutputStream(FileOutputStream(partFile, appendMode), 512 * 1024)
            val inputStream = body.byteStream()

            val buffer = ByteArray(512 * 1024)
            var bytesRead: Int
            val startTime = System.currentTimeMillis()
            var lastUpdate = 0L

            inputStream.use { input ->
                outputStream.use { output ->
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        val isCancelled = synchronized(_tasks) {
                            _tasks.value.find { it.id == task.id }?.status == TransferStatus.CANCELLED
                        }
                        if (isCancelled) {
                            Log.d(TAG, "Download cancelado pelo usuário: ${task.fileName}")
                            return
                        }

                        output.write(buffer, 0, bytesRead)
                        bytesTransferred += bytesRead

                        val now = System.currentTimeMillis()
                        if (now - lastUpdate >= 200 || bytesTransferred == totalBytes) {
                            lastUpdate = now
                            val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.1)
                            val speed = ((bytesTransferred - currentStart) / elapsedSec).toLong()

                            updateTaskProgress(task.id, bytesTransferred, totalBytes, speed)
                            updateNotification(
                                title = "Baixando ${task.fileName}",
                                progress = if (totalBytes > 0) bytesTransferred.toFloat() / totalBytes else 0f,
                                speedText = StorageUtils.formatSpeed(speed)
                            )
                        }
                    }
                }
            }

            response.close()

            if (totalBytes > 0 && partFile.length() < totalBytes) {
                failTask(task.id, "Tamanho final incompleto: recebido ${partFile.length()} de $totalBytes bytes")
                return
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            val renamed = partFile.renameTo(targetFile)
            if (!renamed) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            if (task.deleteFromServerAfterDownload && task.contentType != "SAVE") {
                Log.i(TAG, "Excluindo arquivo do servidor após download confirmado: ${task.relativePath}")
                apiClient.deleteRemoteFile(serverIp, serverPort, serverPin, task.relativePath)
            }

            completeTask(task.id)

        } catch (e: Exception) {
            Log.e(TAG, "Erro no download de ${task.fileName}", e)
            failTask(task.id, e.message ?: "Erro desconhecido no download")
        }
    }

    private suspend fun executeUpload(task: TransferTask) {
        val localFilePath = task.localFilePath
        if (localFilePath.isNullOrEmpty()) {
            failTask(task.id, "Caminho do arquivo local não informado")
            return
        }

        val localFile = File(localFilePath)
        if (!localFile.exists() || !localFile.isFile) {
            failTask(task.id, "Arquivo local não existe: $localFilePath")
            return
        }

        val totalBytes = localFile.length()
        updateTaskProgress(task.id, 0L, totalBytes, 0L)

        val result = apiClient.uploadFileStream(
            ip = serverIp,
            port = serverPort,
            pin = serverPin,
            relativePath = task.relativePath,
            localFile = localFile,
            onProgress = { bytesWritten, total, speed ->
                updateTaskProgress(task.id, bytesWritten, total, speed)
                updateNotification(
                    title = "Enviando ${task.fileName}",
                    progress = if (total > 0) bytesWritten.toFloat() / total else 0f,
                    speedText = StorageUtils.formatSpeed(speed)
                )
            }
        )

        result.fold(
            onSuccess = { uploadResp ->
                if (task.deleteAfterUpload) {
                    val sizeMatch = uploadResp.size == totalBytes || uploadResp.size > 0
                    val notSave = task.contentType != "SAVE"

                    if (sizeMatch && notSave) {
                        Log.i(TAG, "Verificação de integridade confirmada. Apagando arquivo local: ${localFile.name}")
                        val deleted = localFile.delete()
                        if (deleted) {
                            cleanParentIfEmpty(localFile.parentFile)
                        }
                    } else {
                        Log.w(TAG, "Arquivo local retido (Saves não são apagados ou tamanho divergiu): sizeMatch=$sizeMatch, notSave=$notSave")
                    }
                }
                completeTask(task.id)
            },
            onFailure = { error ->
                failTask(task.id, error.message ?: "Erro no upload do arquivo")
            }
        )
    }

    private fun cleanParentIfEmpty(folder: File?) {
        if (folder == null || !folder.exists()) return
        val rootPath = StorageUtils.getAbsolutePathFromTreeUri(this, android.net.Uri.EMPTY) ?: "/storage/emulated/0"
        if (folder.absolutePath.equals(rootPath, ignoreCase = true)) return

        val remainingFiles = folder.listFiles { file ->
            file.isFile && !file.name.startsWith(".")
        }
        if (remainingFiles != null && remainingFiles.isEmpty()) {
            val isConsoleFolder = LocalRomScanner.getKnownConsole(folder.name) != null
            if (!isConsoleFolder) {
                Log.i(TAG, "Removendo pasta de jogo vazia: ${folder.name}")
                folder.delete()
            }
        }
    }

    private fun updateTaskStatus(taskId: String, status: TransferStatus) {
        synchronized(_tasks) {
            _tasks.value = _tasks.value.map {
                if (it.id == taskId) it.copy(status = status) else it
            }
        }
    }

    private fun updateTaskProgress(taskId: String, bytes: Long, total: Long, speed: Long) {
        synchronized(_tasks) {
            _tasks.value = _tasks.value.map {
                if (it.id == taskId) {
                    it.copy(
                        bytesTransferred = bytes,
                        totalBytes = total,
                        speedBytesPerSec = speed
                    )
                } else it
            }
        }
    }

    private fun completeTask(taskId: String) {
        synchronized(_tasks) {
            _tasks.value = _tasks.value.map {
                if (it.id == taskId) {
                    it.copy(
                        status = TransferStatus.COMPLETED,
                        bytesTransferred = it.totalBytes,
                        speedBytesPerSec = 0L
                    )
                } else it
            }
        }
    }

    private fun failTask(taskId: String, errorMsg: String) {
        synchronized(_tasks) {
            _tasks.value = _tasks.value.map {
                if (it.id == taskId) {
                    it.copy(
                        status = TransferStatus.FAILED,
                        errorMessage = errorMsg,
                        speedBytesPerSec = 0L
                    )
                } else it
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "RomVault Transferências",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progresso de transferências de ROMs em segundo plano"
                setSound(null, null)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, progress: Float, speedText: String = ""): android.app.Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val percent = (progress * 100).toInt()
        val contentText = if (speedText.isNotBlank()) "$percent% • $speedText" else "$percent%"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setProgress(100, percent, false)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(title: String, progress: Float, speedText: String) {
        val notification = buildNotification(title, progress, speedText)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        serviceJob.cancel()
        releaseLocks()
        super.onDestroy()
    }
}
