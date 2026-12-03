package com.romvault.client.data.prefs

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Environment
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ClientPreferences(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val PREFS_NAME = "romvault_client_prefs"
        private const val KEY_SERVER_IP = "server_ip"
        private const val KEY_SERVER_PORT = "server_port"
        private const val KEY_SERVER_PIN = "server_pin"
        private const val KEY_LOCAL_STORAGE_PATH = "local_storage_path"
        private const val KEY_LAST_DOWNLOAD_TREE_URI = "last_download_tree_uri"

        private const val KEY_CONSOLE_FOLDERS = "console_folders"
        private const val KEY_CONSOLE_CUSTOM_ICONS = "console_custom_icons"
        private const val KEY_HIDDEN_CONSOLES = "hidden_consoles"
        private const val KEY_HIDDEN_GAMES = "hidden_games"
    }

    var serverIp: String
        get() = prefs.getString(KEY_SERVER_IP, "192.168.1.100") ?: "192.168.1.100"
        set(value) = prefs.edit().putString(KEY_SERVER_IP, value).apply()

    var serverPort: Int
        get() = prefs.getInt(KEY_SERVER_PORT, 8080)
        set(value) = prefs.edit().putInt(KEY_SERVER_PORT, value).apply()

    var serverPin: String
        get() = prefs.getString(KEY_SERVER_PIN, "1234") ?: "1234"
        set(value) = prefs.edit().putString(KEY_SERVER_PIN, value).apply()

    var localStoragePath: String
        get() {
            val defaultPath = File(Environment.getExternalStorageDirectory(), "ROMs").absolutePath
            return prefs.getString(KEY_LOCAL_STORAGE_PATH, defaultPath) ?: defaultPath
        }
        set(value) = prefs.edit().putString(KEY_LOCAL_STORAGE_PATH, value).apply()

    var lastDownloadTreeUri: String?
        get() = prefs.getString(KEY_LAST_DOWNLOAD_TREE_URI, null)
        set(value) = prefs.edit().putString(KEY_LAST_DOWNLOAD_TREE_URI, value).apply()

    var consoleFolders: Map<String, String>
        get() {
            val raw = prefs.getString(KEY_CONSOLE_FOLDERS, null) ?: return emptyMap()
            return try { json.decodeFromString(raw) } catch (e: Exception) { emptyMap() }
        }
        set(value) {
            val raw = json.encodeToString(value)
            prefs.edit().putString(KEY_CONSOLE_FOLDERS, raw).apply()
        }

    var consoleCustomIcons: Map<String, String>
        get() {
            val raw = prefs.getString(KEY_CONSOLE_CUSTOM_ICONS, null) ?: return emptyMap()
            return try { json.decodeFromString(raw) } catch (e: Exception) { emptyMap() }
        }
        set(value) {
            val raw = json.encodeToString(value)
            prefs.edit().putString(KEY_CONSOLE_CUSTOM_ICONS, raw).apply()
        }

    var hiddenConsoles: Set<String>
        get() {
            return prefs.getStringSet(KEY_HIDDEN_CONSOLES, emptySet()) ?: emptySet()
        }
        set(value) {
            prefs.edit().putStringSet(KEY_HIDDEN_CONSOLES, value).apply()
        }

    var hiddenGames: Set<String>
        get() {
            return prefs.getStringSet(KEY_HIDDEN_GAMES, emptySet()) ?: emptySet()
        }
        set(value) {
            prefs.edit().putStringSet(KEY_HIDDEN_GAMES, value).apply()
        }

    fun setConsoleFolder(console: String, folderPath: String) {
        val map = consoleFolders.toMutableMap()
        map[console] = folderPath
        consoleFolders = map
    }

    fun removeConsoleFolder(console: String) {
        val map = consoleFolders.toMutableMap()
        map.remove(console)
        consoleFolders = map
    }

    fun setConsoleCustomIcon(console: String, iconPath: String) {
        val map = consoleCustomIcons.toMutableMap()
        map[console] = iconPath
        consoleCustomIcons = map
    }

    fun removeConsoleCustomIcon(console: String) {
        val map = consoleCustomIcons.toMutableMap()
        val oldPath = map.remove(console)
        if (oldPath != null) {
            val f = File(oldPath)
            if (f.exists()) f.delete()
        }
        consoleCustomIcons = map
    }

    fun hideConsole(console: String) {
        val set = hiddenConsoles.toMutableSet()
        set.add(console)
        hiddenConsoles = set
    }

    fun unhideConsole(console: String) {
        val set = hiddenConsoles.toMutableSet()
        set.remove(console)
        hiddenConsoles = set
    }

    fun hideGame(gameKey: String) {
        val set = hiddenGames.toMutableSet()
        set.add(gameKey)
        hiddenGames = set
    }

    fun unhideGame(gameKey: String) {
        val set = hiddenGames.toMutableSet()
        set.remove(gameKey)
        hiddenGames = set
    }

    fun copyIconUriToInternalStorage(console: String, uri: Uri): String? {
        return try {
            val iconsDir = File(context.filesDir, "console_icons").apply { if (!exists()) mkdirs() }
            val consoleLower = console.lowercase().replace(" ", "_")
            iconsDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("${consoleLower}.")) {
                    file.delete()
                }
            }

            val mime = context.contentResolver.getType(uri)
            val ext = when {
                mime?.contains("gif", ignoreCase = true) == true -> "gif"
                mime?.contains("png", ignoreCase = true) == true -> "png"
                mime?.contains("webp", ignoreCase = true) == true -> "webp"
                else -> "png"
            }

            val destFile = File(iconsDir, "${consoleLower}.$ext")
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                destFile.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            val localPath = destFile.absolutePath
            setConsoleCustomIcon(console, localPath)
            localPath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
