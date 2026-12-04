package com.romvault.app.data.prefs

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.romvault.app.security.SafePathResolver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vault_preferences")

class VaultPreferences(private val context: Context) {

    companion object {
        val KEY_ROOT_FOLDER_PATH = stringPreferencesKey("root_folder_path")
        val KEY_SERVER_PORT = intPreferencesKey("server_port")
        val KEY_SERVER_PIN = stringPreferencesKey("server_pin")

        val KEY_CONSOLE_CUSTOM_ICONS = stringPreferencesKey("console_custom_icons")
        val KEY_HIDDEN_CONSOLES = stringSetPreferencesKey("hidden_consoles")
        val KEY_HIDDEN_GAMES = stringSetPreferencesKey("hidden_games")

        const val DEFAULT_PORT = 8080
        const val DEFAULT_PIN = "1234"
        val DEFAULT_ROOT_PATH: String
            get() = SafePathResolver.ALLOWED_JAIL_ROOT.toFile().absolutePath
    }

    val rootFolderPathFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_ROOT_FOLDER_PATH] ?: SafePathResolver.ALLOWED_JAIL_ROOT.toFile().absolutePath
    }

    val serverPortFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_SERVER_PORT] ?: DEFAULT_PORT
    }

    val serverPinFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_SERVER_PIN] ?: DEFAULT_PIN
    }

    val consoleCustomIconsFlow: Flow<Map<String, String>> = context.dataStore.data.map { preferences ->
        val jsonString = preferences[KEY_CONSOLE_CUSTOM_ICONS] ?: "{}"
        runCatching { Json.decodeFromString<Map<String, String>>(jsonString) }.getOrDefault(emptyMap())
    }

    val hiddenConsolesFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[KEY_HIDDEN_CONSOLES] ?: emptySet()
    }

    val hiddenGamesFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[KEY_HIDDEN_GAMES] ?: emptySet()
    }

    suspend fun getRootFolderPath(): String {
        return rootFolderPathFlow.first()
    }

    suspend fun getServerPort(): Int {
        return serverPortFlow.first()
    }

    suspend fun getServerPin(): String {
        return serverPinFlow.first()
    }

    suspend fun getHiddenConsoles(): Set<String> {
        return hiddenConsolesFlow.first()
    }

    suspend fun getHiddenGames(): Set<String> {
        return hiddenGamesFlow.first()
    }

    suspend fun setRootFolderPath(path: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ROOT_FOLDER_PATH] = path
        }
    }

    suspend fun setServerPort(port: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SERVER_PORT] = port
        }
    }

    suspend fun setServerPin(pin: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SERVER_PIN] = pin
        }
    }

    fun copyCustomIconToInternalStorage(context: Context, uri: Uri, consoleName: String): String? {
        val mimeType = context.contentResolver.getType(uri)
        val ext = when {
            mimeType?.contains("gif", ignoreCase = true) == true -> "gif"
            else -> "png"
        }
        val iconsDir = File(context.filesDir, "console_icons").apply { if (!exists()) mkdirs() }
        val sanitizedConsole = consoleName.lowercase().replace(Regex("[^a-z0-9]"), "_")
        val destFile = File(iconsDir, "${sanitizedConsole}.$ext")

        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        inputStream.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
                output.flush()
            }
        }

        return destFile.absolutePath
    }

    suspend fun saveCustomConsoleIcon(consoleName: String, uri: Uri): String? {
        val iconPath = copyCustomIconToInternalStorage(context, uri, consoleName) ?: return null

        val currentMap = consoleCustomIconsFlow.first().toMutableMap()
        currentMap[consoleName] = iconPath

        context.dataStore.edit { preferences ->
            preferences[KEY_CONSOLE_CUSTOM_ICONS] = Json.encodeToString(currentMap)
        }

        return iconPath
    }

    suspend fun removeCustomConsoleIcon(consoleName: String) {
        val currentMap = consoleCustomIconsFlow.first().toMutableMap()
        val removedPath = currentMap.remove(consoleName)
        if (removedPath != null) {
            val file = File(removedPath)
            if (file.exists()) {
                file.delete()
            }
        }
        context.dataStore.edit { preferences ->
            preferences[KEY_CONSOLE_CUSTOM_ICONS] = Json.encodeToString(currentMap)
        }
    }

    suspend fun addHiddenConsole(console: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_HIDDEN_CONSOLES] ?: emptySet()
            preferences[KEY_HIDDEN_CONSOLES] = current + console
        }
    }

    suspend fun removeHiddenConsole(console: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_HIDDEN_CONSOLES] ?: emptySet()
            preferences[KEY_HIDDEN_CONSOLES] = current - console
        }
    }

    suspend fun addHiddenGame(game: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_HIDDEN_GAMES] ?: emptySet()
            preferences[KEY_HIDDEN_GAMES] = current + game
        }
    }

    suspend fun removeHiddenGame(game: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_HIDDEN_GAMES] ?: emptySet()
            preferences[KEY_HIDDEN_GAMES] = current - game
        }
    }
}
