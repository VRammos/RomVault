package com.romvault.client.utils

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import com.romvault.client.data.prefs.ClientPreferences
import java.io.File

object StorageUtils {

    /**
     * Resolves an OpenDocumentTree Uri (e.g. primary:ROMs or 1234-5678:ROMs)
     * into a canonical File, mapping "primary:" to internal storage and external volume IDs to /storage/<volumeId>.
     */
    fun resolveTreeUriToFile(treeUri: Uri): File? {
        val docId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (e: Exception) {
            null
        } ?: return null

        val split = docId.split(":")
        if (split.isEmpty()) return null

        val type = split[0]
        val subPath = if (split.size > 1) split[1] else ""

        val rawPath = if ("primary".equals(type, ignoreCase = true)) {
            val root = Environment.getExternalStorageDirectory().absolutePath
            if (subPath.isBlank()) root else "$root/$subPath"
        } else {
            val root = "/storage/$type"
            if (subPath.isBlank()) root else "$root/$subPath"
        }

        return try {
            File(rawPath).canonicalFile
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Converts an OpenDocumentTree Uri into a direct filesystem path String.
     */
    fun getAbsolutePathFromTreeUri(context: Context, uri: Uri): String? {
        return resolveTreeUriToFile(uri)?.absolutePath
    }

    /**
     * Initializes and returns the local ROMs root directory File, ensuring it is persisted in SharedPreferences.
     * Defaults to File(Environment.getExternalStorageDirectory(), "ROMs") when unset or invalid.
     */
    fun initLocalRomRoot(context: Context): File {
        val prefs = ClientPreferences(context)
        val defaultRoot = try {
            File(Environment.getExternalStorageDirectory(), "ROMs").canonicalFile
        } catch (e: Exception) {
            File(Environment.getExternalStorageDirectory(), "ROMs")
        }

        val savedPath = prefs.localStoragePath
        var file = try {
            File(savedPath).canonicalFile
        } catch (e: Exception) {
            defaultRoot
        }

        val externalRoot = try {
            Environment.getExternalStorageDirectory().canonicalFile.absolutePath
        } catch (e: Exception) {
            Environment.getExternalStorageDirectory().absolutePath
        }

        if (file.absolutePath == "/" || file.absolutePath == externalRoot || !file.exists() || !file.isDirectory) {
            if (!defaultRoot.exists()) {
                defaultRoot.mkdirs()
            }
            file = defaultRoot
            prefs.localStoragePath = file.absolutePath
        }

        return file
    }

    /**
     * Validates and sets the selected local ROMs root directory.
     * Canonicalizes the path and rejects invalid directories, "/", or the bare internal storage root.
     */
    fun setLocalRomRoot(context: Context, directory: File): Boolean {
        val canonicalDir = try {
            directory.canonicalFile
        } catch (e: Exception) {
            return false
        }

        if (!canonicalDir.exists() || !canonicalDir.isDirectory) {
            return false
        }

        val rootPath = canonicalDir.absolutePath
        val externalRootPath = try {
            Environment.getExternalStorageDirectory().canonicalFile.absolutePath
        } catch (e: Exception) {
            Environment.getExternalStorageDirectory().absolutePath
        }

        if (rootPath == "/" || rootPath == externalRootPath) {
            return false
        }

        ClientPreferences(context).localStoragePath = rootPath
        return true
    }

    /**
     * Formats bytes into human readable String (e.g., 1.45 GB, 500 MB).
     */
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
        val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
        return String.format("%.2f %s", value, units[digitGroups])
    }

    /**
     * Formats speed in bytes/sec into human readable String (e.g. 104.5 MB/s).
     */
    fun formatSpeed(speedBytesPerSec: Long): String {
        return "${formatFileSize(speedBytesPerSec)}/s"
    }

    /**
     * Formats estimated remaining time in seconds to HH:MM:SS or MM:SS.
     */
    fun formatEta(remainingBytes: Long, speedBytesPerSec: Long): String {
        if (speedBytesPerSec <= 0 || remainingBytes <= 0) return "--:--"
        val totalSec = remainingBytes / speedBytesPerSec
        val hours = totalSec / 3600
        val mins = (totalSec % 3600) / 60
        val secs = totalSec % 60
        return if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }
}
