package com.romvault.app.server

import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile

object StreamingUtils {

    const val BUFFER_SIZE = 256 * 1024 // 256 KB buffer size

    /**
     * Writes input stream to targetFile via targetFile.part then atomically renames it.
     */
    suspend fun writeStreamToFileAtomically(
        inputStream: InputStream,
        targetFile: File,
        onProgress: ((bytesWritten: Long) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val parentDir = targetFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }

        val partFile = File(targetFile.parentFile, "${targetFile.name}.part")
        if (partFile.exists()) {
            partFile.delete()
        }

        try {
            FileOutputStream(partFile).use { output ->
                val buffer = ByteArray(BUFFER_SIZE)
                var bytesRead: Int
                var totalWritten = 0L

                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    output.write(buffer, 0, bytesRead)
                    totalWritten += bytesRead
                    onProgress?.invoke(totalWritten)
                }
                output.flush()
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }

            val renamed = partFile.renameTo(targetFile)
            if (!renamed) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            true
        } catch (e: Exception) {
            if (partFile.exists()) {
                partFile.delete()
            }
            throw e
        }
    }

    /**
     * Writes ByteReadChannel (Ktor incoming payload) to targetFile via targetFile.part then atomically renames.
     */
    suspend fun writeChannelToFileAtomically(
        channel: ByteReadChannel,
        targetFile: File,
        onProgress: ((bytesWritten: Long) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val parentDir = targetFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }

        val partFile = File(targetFile.parentFile, "${targetFile.name}.part")
        if (partFile.exists()) {
            partFile.delete()
        }

        try {
            FileOutputStream(partFile).use { output ->
                val buffer = ByteArray(BUFFER_SIZE)
                var totalWritten = 0L

                while (!channel.isClosedForRead) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    totalWritten += read
                    onProgress?.invoke(totalWritten)
                }
                output.flush()
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }

            val renamed = partFile.renameTo(targetFile)
            if (!renamed) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            true
        } catch (e: Exception) {
            if (partFile.exists()) {
                partFile.delete()
            }
            throw e
        }
    }

    /**
     * Reads file slice for range streaming using RandomAccessFile in 256KB chunks.
     */
    suspend fun readRangeToStream(
        file: File,
        startByte: Long,
        endByte: Long,
        outputStream: OutputStream,
        onProgress: ((bytesRead: Long) -> Unit)? = null
    ) = withContext(Dispatchers.IO) {
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(startByte)
            val buffer = ByteArray(BUFFER_SIZE)
            var bytesToRead = endByte - startByte + 1
            var totalRead = 0L

            while (bytesToRead > 0) {
                val chunkSize = minOf(buffer.size.toLong(), bytesToRead).toInt()
                val read = raf.read(buffer, 0, chunkSize)
                if (read <= 0) break
                outputStream.write(buffer, 0, read)
                bytesToRead -= read
                totalRead += read
                onProgress?.invoke(totalRead)
            }
            outputStream.flush()
        }
    }
}
