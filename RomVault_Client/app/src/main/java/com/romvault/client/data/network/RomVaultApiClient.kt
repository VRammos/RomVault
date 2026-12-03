package com.romvault.client.data.network

import com.romvault.client.data.model.ConsoleLibrary
import com.romvault.client.data.model.ServerStatus
import com.romvault.client.data.model.UploadResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okio.BufferedSink
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class RomVaultApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
        encodeDefaults = true
    }

    // Client for short metadata requests (/api/status, /api/library, /api/file)
    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    // Client for high-speed streaming transfers
    private val streamingClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(0, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    /**
     * Encodes relative path segments while preserving slashes.
     * Replaces + with %20 so spaces, brackets, and parentheses don't break Ktor routing.
     */
    fun encodeRelativePath(relativePath: String): String {
        return relativePath.split('/')
            .joinToString("/") { segment ->
                if (segment.isBlank()) ""
                else URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
            }
    }

    suspend fun fetchStatus(ip: String, port: Int, pin: String): Result<ServerStatus> = withContext(Dispatchers.IO) {
        val url = "http://$ip:$port/api/status"
        val request = Request.Builder()
            .url(url)
            .header("X-Vault-PIN", pin)
            .get()
            .build()

        try {
            apiClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("HTTP Error ${response.code}: ${response.message}"))
                }
                val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty response body"))
                val status = json.decodeFromString<ServerStatus>(body)
                Result.success(status)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLibrary(ip: String, port: Int, pin: String): Result<List<ConsoleLibrary>> = withContext(Dispatchers.IO) {
        val url = "http://$ip:$port/api/library"
        val request = Request.Builder()
            .url(url)
            .header("X-Vault-PIN", pin)
            .get()
            .build()

        try {
            apiClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("HTTP Error ${response.code}: ${response.message}"))
                }
                val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty response body"))
                val library = json.decodeFromString<List<ConsoleLibrary>>(body)
                Result.success(library)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun downloadStream(ip: String, port: Int, pin: String, relativePath: String, startByte: Long): Response {
        val encodedPath = encodeRelativePath(relativePath)
        val url = "http://$ip:$port/download/$encodedPath"

        val requestBuilder = Request.Builder()
            .url(url)
            .header("X-Vault-PIN", pin)

        if (startByte > 0) {
            requestBuilder.header("Range", "bytes=$startByte-")
        }

        return streamingClient.newCall(requestBuilder.build()).execute()
    }

    suspend fun uploadFileStream(
        ip: String,
        port: Int,
        pin: String,
        relativePath: String,
        localFile: File,
        onProgress: (bytesWritten: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit
    ): Result<UploadResponse> = withContext(Dispatchers.IO) {
        val encodedPath = encodeRelativePath(relativePath)
        val url = "http://$ip:$port/upload/$encodedPath"

        val requestBody = ProgressRequestBody(localFile, onProgress = onProgress)
        val request = Request.Builder()
            .url(url)
            .header("X-Vault-PIN", pin)
            .header("Connection", "close")
            .header("Content-Length", localFile.length().toString())
            .post(requestBody)
            .build()

        try {
            streamingClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Upload HTTP ${response.code}: ${response.message}"))
                }
                val responseStr = response.body?.string() ?: ""
                val uploadResponse = try {
                    json.decodeFromString<UploadResponse>(responseStr)
                } catch (e: Exception) {
                    UploadResponse(status = "success", file = relativePath, size = localFile.length())
                }
                Result.success(uploadResponse)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRemoteFile(ip: String, port: Int, pin: String, relativePath: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val encodedPath = encodeRelativePath(relativePath)
        val url = "http://$ip:$port/api/file/$encodedPath"
        val request = Request.Builder()
            .url(url)
            .header("X-Vault-PIN", pin)
            .delete()
            .build()

        try {
            apiClient.newCall(request).execute().use { response ->
                if (response.isSuccessful || response.code == 404) {
                    Result.success(true)
                } else {
                    val fallbackUrl = "http://$ip:$port/delete/$encodedPath"
                    val fallbackRequest = Request.Builder()
                        .url(fallbackUrl)
                        .header("X-Vault-PIN", pin)
                        .delete()
                        .build()
                    apiClient.newCall(fallbackRequest).execute().use { fallbackResp ->
                        if (fallbackResp.isSuccessful || fallbackResp.code == 404) {
                            Result.success(true)
                        } else {
                            Result.failure(Exception("Delete HTTP ${fallbackResp.code}: ${fallbackResp.message}"))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class ProgressRequestBody(
    private val file: File,
    private val contentType: String = "application/octet-stream",
    private val onProgress: (bytesWritten: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit
) : RequestBody() {
    override fun contentType() = contentType.toMediaTypeOrNull()
    override fun contentLength() = file.length()
    override fun isOneShot(): Boolean = true

    override fun writeTo(sink: BufferedSink) {
        val totalBytes = file.length()
        var bytesWritten = 0L
        val startTime = System.currentTimeMillis()
        var lastUpdate = 0L

        BufferedInputStream(FileInputStream(file), 512 * 1024).use { inputStream ->
            val buffer = ByteArray(512 * 1024)
            var read: Int
            while (inputStream.read(buffer).also { read = it } != -1) {
                sink.write(buffer, 0, read)
                bytesWritten += read
                val now = System.currentTimeMillis()
                if (now - lastUpdate >= 200 || bytesWritten == totalBytes) {
                    lastUpdate = now
                    val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.1)
                    val speed = (bytesWritten / elapsedSec).toLong()
                    onProgress(bytesWritten, totalBytes, speed)
                }
            }
            sink.flush()
        }
    }
}
