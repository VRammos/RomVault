package com.romvault.app.server

import com.romvault.app.data.model.ServerStatus
import com.romvault.app.data.model.TransferProgress
import com.romvault.app.data.scanner.RomCatalogScanner
import com.romvault.app.network.NetworkUtils
import com.romvault.app.security.SafePathResolver
import com.romvault.app.service.RomServerService
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.http.content.LocalFileContent
import io.ktor.server.plugins.autohead.AutoHeadResponse
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.origin
import io.ktor.server.plugins.partialcontent.PartialContent
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class UploadResponse(
    val status: String,
    val file: String,
    val size: Long
)

@Serializable
data class FileDeleteResponse(
    val status: String,
    val file: String
)

private data class FailedLoginState(
    val count: Int,
    val lockoutUntil: Long
)

class KtorRomServer {

    private var serverEngine: EmbeddedServer<*, *>? = null

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    var currentPort: Int = 8080
        private set

    @Volatile
    var currentPin: String = "1234"
        private set

    @Volatile
    var hiddenConsoles: Set<String> = emptySet()

    @Volatile
    var hiddenGames: Set<String> = emptySet()

    var onLibraryChanged: (() -> Unit)? = null

    private var rootDirectory: File = File("/sdcard/ROMs")

    private val catalogScanner = RomCatalogScanner()

    private val _activeTransfers = MutableStateFlow<Map<String, TransferProgress>>(emptyMap())
    val activeTransfersFlow: StateFlow<Map<String, TransferProgress>> = _activeTransfers.asStateFlow()

    private val activeTransfersMap = ConcurrentHashMap<String, TransferProgress>()

    private val failedLoginAttempts = ConcurrentHashMap<String, FailedLoginState>()

    @Synchronized
    fun start(port: Int, rootFolder: File, pin: String) {
        if (isRunning) {
            stop()
        }

        currentPort = port
        currentPin = pin
        rootDirectory = rootFolder

        if (!rootDirectory.exists()) {
            rootDirectory.mkdirs()
        }

        val pinAuthPlugin = createApplicationPlugin(name = "PinAuthPlugin") {
            onCall { call ->
                val clientIp = call.request.origin.remoteHost
                val now = System.currentTimeMillis()

                val state = failedLoginAttempts[clientIp]
                if (state != null && state.count >= 5) {
                    if (now < state.lockoutUntil) {
                        call.respond(
                            HttpStatusCode.TooManyRequests,
                            mapOf("error" to "Too many failed attempts. Locked out for 5 minutes.")
                        )
                        return@onCall
                    } else {
                        failedLoginAttempts.remove(clientIp)
                    }
                }

                val configuredPin = currentPin
                if (configuredPin.isNotBlank()) {
                    val headerPin = call.request.headers["X-Vault-PIN"]
                    val paramPin = call.request.queryParameters["pin"]
                    val providedPin = headerPin ?: paramPin

                    if (providedPin != configuredPin) {
                        val currentState = failedLoginAttempts[clientIp]
                        val currentCount = if (currentState != null && now >= currentState.lockoutUntil) 0 else (currentState?.count ?: 0)
                        val newCount = currentCount + 1

                        if (newCount >= 5) {
                            val lockoutUntil = now + (5 * 60 * 1000L)
                            failedLoginAttempts[clientIp] = FailedLoginState(count = newCount, lockoutUntil = lockoutUntil)
                            call.respond(
                                HttpStatusCode.TooManyRequests,
                                mapOf("error" to "Too many failed attempts. Locked out for 5 minutes.")
                            )
                        } else {
                            failedLoginAttempts[clientIp] = FailedLoginState(count = newCount, lockoutUntil = 0L)
                            call.respond(
                                HttpStatusCode.Unauthorized,
                                mapOf("error" to "Unauthorized: Invalid or missing PIN")
                            )
                        }
                        return@onCall
                    } else {
                        failedLoginAttempts.remove(clientIp)
                    }
                }

                RomServerService.notifyActivity()
            }
        }

        val engine = embeddedServer(CIO, port = port) {
            install(ContentNegotiation) {
                json(
                    Json {
                        prettyPrint = true
                        ignoreUnknownKeys = true
                        encodeDefaults = true
                    }
                )
            }
            install(PartialContent)
            install(AutoHeadResponse)
            install(StatusPages) {
                exception<CancellationException> { _, _ ->
                    // Client connection cancelled or server engine shutting down
                }
                exception<IOException> { call, cause ->
                    try {
                        call.respond(
                            HttpStatusCode.InternalServerError,
                            mapOf("error" to (cause.message ?: "I/O connection error"))
                        )
                    } catch (_: Exception) {
                        // Socket connection already closed
                    }
                }
                exception<Throwable> { call, cause ->
                    try {
                        call.respond(
                            HttpStatusCode.InternalServerError,
                            mapOf("error" to (cause.message ?: "Server error"))
                        )
                    } catch (_: Exception) {
                        // Socket connection already closed
                    }
                }
            }
            install(pinAuthPlugin)

            routing {
                // GET /api/status
                get("/api/status") {
                    val roms = catalogScanner.scanCatalog(rootDirectory.absolutePath, hiddenConsoles, hiddenGames)
                    val ip = NetworkUtils.getLocalIpAddress()
                    val status = ServerStatus(
                        isRunning = isRunning,
                        ipAddress = ip,
                        port = currentPort,
                        pin = currentPin,
                        activeTransfers = activeTransfersMap.size,
                        totalRoms = roms.size
                    )
                    call.respond(status)
                }

                // GET /api/roms
                get("/api/roms") {
                    val roms = catalogScanner.scanCatalog(rootDirectory.absolutePath, hiddenConsoles, hiddenGames)
                    call.respond(roms)
                }

                // GET /api/library
                get("/api/library") {
                    val roms = catalogScanner.scanCatalog(rootDirectory.absolutePath, hiddenConsoles, hiddenGames)
                    val library = catalogScanner.buildConsoleLibraries(roms)
                    call.respond(library)
                }

                // GET /download/{relativePath...}
                get("/download/{relativePath...}") {
                    val relativePathSegments = call.parameters.getAll("relativePath") ?: emptyList()
                    val targetFile = SafePathResolver.resolveForReadOrDelete(rootDirectory, relativePathSegments)

                    if (targetFile == null) {
                        call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Access denied"))
                        return@get
                    }

                    if (!targetFile.exists() || !targetFile.isFile) {
                        call.respond(HttpStatusCode.NotFound, mapOf("error" to "File not found: ${relativePathSegments.joinToString("/")}"))
                        return@get
                    }

                    val transferId = "dl_${targetFile.name}_${System.currentTimeMillis()}"
                    val totalBytes = targetFile.length()

                    try {
                        updateTransfer(transferId, targetFile.name, 0, totalBytes, 0)
                        call.response.headers.append("Content-Disposition", "attachment; filename=\"${targetFile.name}\"")
                        call.respond(LocalFileContent(targetFile))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: IOException) {
                        // Socket reset or broken pipe during download
                    } catch (e: Exception) {
                        // General stream error
                    } finally {
                        removeTransfer(transferId)
                    }
                }

                // POST /upload/{relativePath...}
                post("/upload/{relativePath...}") {
                    val relativePathSegments = call.parameters.getAll("relativePath") ?: emptyList()
                    val targetFile = SafePathResolver.resolveForWrite(rootDirectory, relativePathSegments)

                    if (targetFile == null) {
                        call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Access denied"))
                        return@post
                    }

                    val transferId = "ul_${targetFile.name}_${System.currentTimeMillis()}"
                    val startTime = System.currentTimeMillis()
                    val contentLength = call.request.headers["Content-Length"]?.toLongOrNull() ?: 0L

                    val parentDir = targetFile.parentFile
                    if (parentDir != null && !parentDir.exists()) {
                        parentDir.mkdirs()
                    }

                    val partFile = File(targetFile.parentFile, "${targetFile.name}.part")
                    if (partFile.exists()) {
                        partFile.delete()
                    }

                    var uploadSuccess = false
                    try {
                        val channel = call.receiveChannel()
                        val buffer = ByteArray(512 * 1024)
                        var bytesWritten = 0L
                        var lastProgressUpdate = 0L

                        FileOutputStream(partFile).use { fos ->
                            BufferedOutputStream(fos, 512 * 1024).use { output ->
                                while (!channel.isClosedForRead) {
                                    val read = channel.readAvailable(buffer, 0, buffer.size)
                                    if (read <= 0) break
                                    output.write(buffer, 0, read)
                                    bytesWritten += read

                                    val now = System.currentTimeMillis()
                                    if (now - lastProgressUpdate >= 200) {
                                        lastProgressUpdate = now
                                        val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.1)
                                        val speed = (bytesWritten / elapsedSec).toLong()
                                        updateTransfer(transferId, targetFile.name, bytesWritten, contentLength, speed)
                                    }
                                }
                                output.flush()
                            }
                        }

                        if (targetFile.exists()) {
                            targetFile.delete()
                        }

                        val renamed = partFile.renameTo(targetFile)
                        if (!renamed) {
                            partFile.copyTo(targetFile, overwrite = true)
                            partFile.delete()
                        }
                        uploadSuccess = true

                        call.respond(
                            HttpStatusCode.OK,
                            UploadResponse(status = "success", file = targetFile.name, size = targetFile.length())
                        )
                    } catch (e: CancellationException) {
                        if (partFile.exists()) {
                            partFile.delete()
                        }
                        throw e
                    } catch (e: Exception) {
                        if (partFile.exists()) {
                            partFile.delete()
                        }
                        try {
                            call.respond(
                                HttpStatusCode.InternalServerError,
                                mapOf("error" to (e.message ?: "Upload failed"))
                            )
                        } catch (_: Exception) {
                            // Socket connection already closed
                        }
                    } finally {
                        removeTransfer(transferId)
                    }

                    if (uploadSuccess) {
                        onLibraryChanged?.invoke()
                    }
                }

                // DELETE /api/file/{relativePath...}
                delete("/api/file/{relativePath...}") {
                    val relativePathSegments = call.parameters.getAll("relativePath") ?: emptyList()
                    val targetFile = SafePathResolver.resolveForReadOrDelete(rootDirectory, relativePathSegments)

                    if (targetFile == null) {
                        call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Access denied"))
                        return@delete
                    }

                    if (!targetFile.exists()) {
                        call.respond(HttpStatusCode.NotFound, mapOf("error" to "File not found: ${relativePathSegments.joinToString("/")}"))
                        return@delete
                    }

                    val fileName = targetFile.name
                    val parentDir = targetFile.parentFile

                    val deleted = if (targetFile.isDirectory) {
                        targetFile.deleteRecursively()
                    } else {
                        targetFile.delete()
                    }

                    if (!deleted) {
                        call.respond(
                            HttpStatusCode.InternalServerError,
                            mapOf("error" to "Failed to delete file")
                        )
                        return@delete
                    }

                    cleanEmptyParentDirectories(parentDir, rootDirectory)

                    call.respond(
                        HttpStatusCode.OK,
                        FileDeleteResponse(status = "deleted", file = fileName)
                    )

                    onLibraryChanged?.invoke()
                }
            }
        }

        serverEngine = engine
        engine.start(wait = false)
        isRunning = true
    }

    @Synchronized
    fun stop() {
        try {
            serverEngine?.stop(1000, 2000)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        serverEngine = null
        isRunning = false
        activeTransfersMap.clear()
        failedLoginAttempts.clear()
        _activeTransfers.value = emptyMap()
    }

    private fun updateTransfer(id: String, fileName: String, bytesTransferred: Long, totalBytes: Long, speed: Long) {
        val progress = TransferProgress(
            fileName = fileName,
            bytesTransferred = bytesTransferred,
            totalBytes = totalBytes,
            speedBytesPerSec = speed
        )
        activeTransfersMap[id] = progress
        _activeTransfers.value = activeTransfersMap.toMap()
        RomServerService.notifyActivity()
    }

    private fun removeTransfer(id: String) {
        activeTransfersMap.remove(id)
        _activeTransfers.value = activeTransfersMap.toMap()
    }

    private fun cleanEmptyParentDirectories(startDir: File?, rootDir: File) {
        var curr = startDir
        val rootCanonical = try { rootDir.canonicalFile.toPath().normalize() } catch (e: Exception) { return }
        val jailCanonical = SafePathResolver.ALLOWED_JAIL_ROOT
        while (curr != null) {
            val currPath = try {
                curr.canonicalFile.toPath().normalize()
            } catch (e: Exception) {
                break
            }
            if (currPath == rootCanonical || currPath == jailCanonical || !currPath.startsWith(rootCanonical) || !currPath.startsWith(jailCanonical)) {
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
}
