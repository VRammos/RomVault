package com.romvault.app.data.scanner

import com.romvault.app.data.model.ConsoleLibrary
import com.romvault.app.data.model.GameEntry
import com.romvault.app.data.model.RomItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class RomCatalogScanner {

    companion object {
        val SUPPORTED_EXTENSIONS = setOf(
            // Switch
            "nsp", "xci", "nsz", "xcz", "nro",
            // Wii U
            "wua", "wux", "wud", "rpx",
            // Wii / GameCube
            "rvz", "wbfs", "wad", "wia", "gcm", "gcz", "ciso",
            // 3DS / DS
            "3ds", "cia", "cci", "cxi", "3dsx", "nds", "dsi",
            // N64 / SNES / NES
            "z64", "n64", "v64", "sfc", "smc", "nes", "fds",
            // Game Boy / GBA
            "gb", "gbc", "gba",
            // PlayStation
            "chd", "cue", "pbp", "m3u", "iso", "cso", "zso", "pkg", "rap", "vpk",
            // Sega
            "gdi", "cdi", "md", "gen", "smd", "32x", "sms", "gg",
            // Classics & Handhelds
            "a26", "a52", "a78", "lnx", "j64", "pce", "sgx", "ngp", "ngc", "neo", "ws", "wsc", "p8",
            // Compressed / Arcade
            "zip", "7z", "rar",
            // Saves
            "sav", "srm", "mcr", "mcd", "dsv", "sra", "eep", "fla", "mpk", "state"
        )

        val IGNORED_SYSTEM_FOLDERS = setOf(
            "sdmc", "nand", "sysdata", "bios", "textures", "texture_packs",
            "shaders", "cheats", "states", "savestates", "cache", "config",
            "logs", "mods", "dumps", "load", "android"
        )

        val CONSOLE_BY_EXTENSION = mapOf(
            // Switch
            "nsp" to "Switch",
            "xci" to "Switch",
            "nsz" to "Switch",
            "xcz" to "Switch",
            "nro" to "Switch",
            // Wii U
            "wua" to "Wii U",
            "wux" to "Wii U",
            "wud" to "Wii U",
            "rpx" to "Wii U",
            // Wii / GameCube
            "rvz" to "Wii",
            "wbfs" to "Wii",
            "wad" to "Wii",
            "wia" to "Wii",
            "ciso" to "Wii",
            "gcm" to "GameCube",
            "gcz" to "GameCube",
            "nkit.iso" to "Wii / GameCube",
            // 3DS / DS
            "3ds" to "Nintendo 3DS",
            "cia" to "Nintendo 3DS",
            "cci" to "Nintendo 3DS",
            "cxi" to "Nintendo 3DS",
            "3dsx" to "Nintendo 3DS",
            "nds" to "Nintendo DS",
            "dsi" to "Nintendo DS",
            // N64 / SNES / NES
            "z64" to "Nintendo 64",
            "n64" to "Nintendo 64",
            "v64" to "Nintendo 64",
            "sfc" to "SNES",
            "smc" to "SNES",
            "nes" to "NES",
            "fds" to "NES",
            // Game Boy / GBA
            "gb" to "Game Boy",
            "gbc" to "Game Boy Color",
            "gba" to "Game Boy Advance",
            // PlayStation
            "pbp" to "PSP",
            "cso" to "PSP",
            "zso" to "PSP",
            "vpk" to "PS Vita",
            "pkg" to "PlayStation 3",
            "rap" to "PlayStation 3",
            "chd" to "PlayStation 2",
            "cue" to "PlayStation 1",
            "iso" to "PlayStation 2",
            "m3u" to "PlayStation 1",
            // Sega
            "gdi" to "Dreamcast",
            "cdi" to "Dreamcast",
            "md" to "Mega Drive",
            "gen" to "Mega Drive",
            "smd" to "Mega Drive",
            "32x" to "Sega 32X",
            "sms" to "Master System",
            "gg" to "Game Gear",
            // Classics & Handhelds
            "a26" to "Atari",
            "a52" to "Atari",
            "a78" to "Atari",
            "lnx" to "Atari Lynx",
            "j64" to "Atari Jaguar",
            "pce" to "PC Engine",
            "sgx" to "PC Engine",
            "ngp" to "Neo Geo",
            "ngc" to "Neo Geo",
            "neo" to "Neo Geo",
            "ws" to "WonderSwan",
            "wsc" to "WonderSwan",
            "p8" to "Retro / Classics",
            "p8.png" to "Retro / Classics",
            // Compressed / Arcade
            "zip" to "Generic / Compressed",
            "7z" to "Generic / Compressed",
            "rar" to "Generic / Compressed",
            // Saves
            "sav" to "Saves",
            "srm" to "Saves",
            "mcr" to "Saves",
            "mcd" to "Saves",
            "dsv" to "Saves",
            "sra" to "Saves",
            "eep" to "Saves",
            "fla" to "Saves",
            "mpk" to "Saves",
            "state" to "Saves"
        )

        val KNOWN_CONSOLE_MAP = mapOf(
            "switch" to "Switch",
            "ps2" to "PlayStation 2",
            "ps1" to "PlayStation 1",
            "psx" to "PlayStation 1",
            "psp" to "PSP",
            "ps3" to "PlayStation 3",
            "vita" to "PS Vita",
            "gc" to "GameCube",
            "gamecube" to "GameCube",
            "wii" to "Wii",
            "wiiu" to "Wii U",
            "3ds" to "Nintendo 3DS",
            "nds" to "Nintendo DS",
            "n64" to "Nintendo 64",
            "snes" to "SNES",
            "nes" to "NES",
            "gba" to "Game Boy Advance",
            "gbc" to "Game Boy Color",
            "gb" to "Game Boy",
            "dreamcast" to "Dreamcast",
            "saturn" to "Saturn",
            "megadrive" to "Mega Drive",
            "genesis" to "Mega Drive",
            "sms" to "Master System",
            "gg" to "Game Gear",
            "arcade" to "Arcade",
            "mame" to "Arcade",
            "fbneo" to "Arcade",
            "atari" to "Atari",
            "neogeo" to "Neo Geo",
            "pce" to "PC Engine",
            "saves" to "Saves"
        )

        private val GENERIC_EXTENSIONS = setOf("iso", "chd", "zip", "7z", "rar")
        private val SAVE_EXTENSIONS = setOf("sav", "srm", "mcr", "mcd", "dsv", "sra", "eep", "fla", "mpk", "state")
        private val VERSION_TAG_REGEX = Regex("""\[v(\d+)]""", RegexOption.IGNORE_CASE)

        fun getKnownConsole(folderName: String): String? {
            val lower = folderName.lowercase()
            KNOWN_CONSOLE_MAP[lower]?.let { return it }
            for (value in KNOWN_CONSOLE_MAP.values) {
                if (value.equals(folderName, ignoreCase = true)) {
                    return value
                }
            }
            return null
        }

        fun getConsoleByExtension(ext: String): String? {
            val mapped = CONSOLE_BY_EXTENSION[ext]
            if (mapped == null || mapped == "Generic / Compressed" || mapped == "Saves") {
                return null
            }
            return mapped
        }
    }

    suspend fun scanCatalog(
        rootDirPath: String,
        hiddenConsoles: Set<String> = emptySet(),
        hiddenGames: Set<String> = emptySet()
    ): List<RomItem> = withContext(Dispatchers.IO) {
        val rootDir = File(rootDirPath)
        if (!rootDir.exists() || !rootDir.isDirectory) {
            return@withContext emptyList()
        }

        val rootPath = rootDir.canonicalPath
        val filesList = mutableListOf<File>()

        rootDir.walkTopDown()
            .onEnter { dir ->
                !dir.name.startsWith(".") && !IGNORED_SYSTEM_FOLDERS.contains(dir.name.lowercase())
            }
            .filter { file ->
                file.isFile &&
                        !file.name.startsWith(".") &&
                        !file.name.endsWith(".part") &&
                        isSupportedFile(file) &&
                        !containsIgnoredSystemFolder(file, rootPath)
            }
            .forEach { file ->
                filesList.add(file)
            }

        // PASS 1: Identify game folders and map gameFolder (File) -> console (String)
        val gameFolderMap = mutableMapOf<File, String>()

        for (file in filesList) {
            val canonicalFilePath = file.canonicalPath
            val relativePath = if (canonicalFilePath.startsWith(rootPath)) {
                canonicalFilePath.substring(rootPath.length).trimStart(File.separatorChar, '/').replace('\\', '/')
            } else {
                file.name
            }

            val lowerFileName = file.name.lowercase()
            val ext = when {
                lowerFileName.endsWith(".p8.png") -> "p8.png"
                lowerFileName.endsWith(".nkit.iso") -> "nkit.iso"
                else -> file.extension.lowercase()
            }

            val pathSegments = relativePath.split('/')
            val dirSegments = pathSegments.dropLast(1)

            val knownConsole = dirSegments.firstNotNullOfOrNull { getKnownConsole(it) }
            val extConsole = getConsoleByExtension(ext)
            val fileConsole = knownConsole ?: extConsole

            val contentType = classifyContentType(file.name, ext, relativePath)

            val isIdentifiableGameFile = (contentType == "GAME" || extConsole != null) && fileConsole != null

            if (isIdentifiableGameFile) {
                val parentDir = file.parentFile
                if (parentDir != null && parentDir.canonicalPath != rootPath && getKnownConsole(parentDir.name) == null) {
                    gameFolderMap.putIfAbsent(parentDir, fileConsole)
                }
            }
        }

        // PASS 2: Assign files to ancestor game folder or fallback rules
        val romItems = mutableListOf<RomItem>()

        for (file in filesList) {
            val canonicalFilePath = file.canonicalPath
            val relativePath = if (canonicalFilePath.startsWith(rootPath)) {
                canonicalFilePath.substring(rootPath.length).trimStart(File.separatorChar, '/').replace('\\', '/')
            } else {
                file.name
            }

            val lowerFileName = file.name.lowercase()
            val ext = when {
                lowerFileName.endsWith(".p8.png") -> "p8.png"
                lowerFileName.endsWith(".nkit.iso") -> "nkit.iso"
                else -> file.extension.lowercase()
            }

            val pathSegments = relativePath.split('/')
            val dirSegments = pathSegments.dropLast(1)

            var ancestorFolder: File? = null
            var ancestorConsole: String? = null
            var curr: File? = file.parentFile

            while (curr != null && curr.canonicalPath != rootPath && getKnownConsole(curr.name) == null) {
                val mapped = gameFolderMap[curr]
                if (mapped != null) {
                    ancestorFolder = curr
                    ancestorConsole = mapped
                    break
                }
                curr = curr.parentFile
            }

            val consoleName: String
            val folderName: String

            if (ancestorFolder != null && ancestorConsole != null) {
                consoleName = ancestorConsole

                val ancestorCanonical = ancestorFolder.canonicalPath
                val ancestorRelPath = if (ancestorCanonical.startsWith(rootPath)) {
                    ancestorCanonical.substring(rootPath.length).trimStart(File.separatorChar, '/').replace('\\', '/')
                } else {
                    ancestorFolder.name
                }

                val ancestorSegments = ancestorRelPath.split('/')
                val knownConsoleIdx = ancestorSegments.indexOfFirst { getKnownConsole(it) != null }
                folderName = if (knownConsoleIdx >= 0) {
                    ancestorSegments.drop(knownConsoleIdx + 1).joinToString("/")
                } else {
                    ancestorRelPath
                }
            } else {
                val knownConsoleIdx = dirSegments.indexOfFirst { getKnownConsole(it) != null }
                val knownConsole = if (knownConsoleIdx >= 0) getKnownConsole(dirSegments[knownConsoleIdx]) else null

                if (knownConsole != null) {
                    consoleName = knownConsole
                    folderName = dirSegments.drop(knownConsoleIdx + 1).joinToString("/")
                } else {
                    val extConsole = getConsoleByExtension(ext)
                    if (extConsole != null) {
                        consoleName = extConsole
                        folderName = dirSegments.joinToString("/")
                    } else {
                        consoleName = "Outros"
                        folderName = dirSegments.joinToString("/")
                    }
                }
            }

            // Exclude if console or game is in hidden sets
            val isConsoleHidden = hiddenConsoles.any { it.equals(consoleName, ignoreCase = true) }

            val rawSubfolder = if (folderName.isNotEmpty()) folderName.split('/').last() else ""
            val rawNameWithoutExt = if (file.name.contains('.')) file.name.substringBeforeLast('.') else file.name
            val cleanedGame = cleanGameName(rawSubfolder.ifEmpty { rawNameWithoutExt })

            val isGameHidden = hiddenGames.any { hidden ->
                hidden.equals(file.name, ignoreCase = true) ||
                        hidden.equals(folderName, ignoreCase = true) ||
                        hidden.equals(relativePath, ignoreCase = true) ||
                        hidden.equals(cleanedGame, ignoreCase = true) ||
                        hidden.equals(rawSubfolder, ignoreCase = true) ||
                        hidden.equals(rawNameWithoutExt, ignoreCase = true)
            }

            if (!isConsoleHidden && !isGameHidden) {
                val contentType = classifyContentType(file.name, ext, relativePath)
                val id = generateId(relativePath)

                romItems.add(
                    RomItem(
                        id = id,
                        name = file.name,
                        console = consoleName,
                        extension = ext,
                        sizeBytes = file.length(),
                        lastModified = file.lastModified(),
                        relativePath = relativePath,
                        folder = folderName,
                        contentType = contentType
                    )
                )
            }
        }

        romItems.sortWith(
            compareBy(
                { it.console },
                { it.folder },
                { contentTypeOrder(it.contentType) },
                { it.name }
            )
        )

        return@withContext romItems
    }

    fun classifyContentType(filename: String, ext: String, relativePath: String): String {
        val lowerExt = ext.lowercase()
        val lowerName = filename.lowercase()
        val lowerPath = relativePath.lowercase()

        // 1. SAVE: if extension is in save extensions or name/path contains "save" (case-insensitive)
        if (SAVE_EXTENSIONS.contains(lowerExt) || lowerName.contains("save") || lowerPath.contains("save")) {
            return "SAVE"
        }

        // 2. DLC: if name contains "dlc" or "[dlc]" (case-insensitive)
        if (lowerName.contains("dlc")) {
            return "DLC"
        }

        // 3. UPDATE: if name contains "update", "[upd]", "upd " OR version tag [vN] where N > 0
        val versionMatch = VERSION_TAG_REGEX.find(filename)
        val versionNum = versionMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val hasUpdateKeyword = lowerName.contains("update") ||
                lowerName.contains("[upd]") ||
                lowerName.contains("upd ") ||
                lowerName.contains("upd\t")

        if (hasUpdateKeyword || versionNum > 0L) {
            return "UPDATE"
        }

        // 4. GAME
        return "GAME"
    }

    fun cleanGameName(rawName: String): String {
        val cleaned = rawName.replace(Regex("""\[[^]]*]"""), "").trim()
        return if (cleaned.isNotBlank()) cleaned else rawName
    }

    fun buildConsoleLibraries(items: List<RomItem>): List<ConsoleLibrary> {
        val entries = mutableListOf<GameEntry>()
        val subfolderGroups = mutableMapOf<Pair<String, String>, MutableList<RomItem>>()

        for (item in items) {
            val segments = item.relativePath.split('/')
            val hasGameFolder = item.folder.isNotEmpty() && !isConsoleFolder(item.folder, item.console)
            val isSubfolder = hasGameFolder || when {
                segments.size <= 1 -> false
                segments.size == 2 -> !isConsoleFolder(segments[0], item.console)
                else -> true
            }

            if (isSubfolder) {
                val subfolderPath = if (hasGameFolder) item.folder else segments.dropLast(1).joinToString("/")
                val key = Pair(item.console, subfolderPath)
                subfolderGroups.getOrPut(key) { mutableListOf() }.add(item)
            } else {
                val rawName = if (item.name.contains('.')) item.name.substringBeforeLast('.') else item.name
                val gameName = cleanGameName(rawName)
                val baseFiles = if (item.contentType == "GAME") listOf(item) else emptyList()
                val updates = if (item.contentType == "UPDATE") listOf(item) else emptyList()
                val dlcs = if (item.contentType == "DLC") listOf(item) else emptyList()
                val saves = if (item.contentType == "SAVE") listOf(item) else emptyList()

                entries.add(
                    GameEntry(
                        gameName = gameName,
                        console = item.console,
                        folderPath = item.folder,
                        totalSizeBytes = item.sizeBytes,
                        baseFiles = baseFiles,
                        updates = updates,
                        dlcs = dlcs,
                        saves = saves
                    )
                )
            }
        }

        for ((key, subfolderItems) in subfolderGroups) {
            val console = key.first
            val subfolderPath = key.second
            val rawSubfolderName = subfolderPath.split('/').last()
            val gameName = cleanGameName(rawSubfolderName)

            val baseFiles = subfolderItems.filter { it.contentType == "GAME" }
            val updates = subfolderItems.filter { it.contentType == "UPDATE" }
            val dlcs = subfolderItems.filter { it.contentType == "DLC" }
            val saves = subfolderItems.filter { it.contentType == "SAVE" }
            val totalSize = subfolderItems.sumOf { it.sizeBytes }

            entries.add(
                GameEntry(
                    gameName = gameName,
                    console = console,
                    folderPath = subfolderPath,
                    totalSizeBytes = totalSize,
                    baseFiles = baseFiles,
                    updates = updates,
                    dlcs = dlcs,
                    saves = saves
                )
            )
        }

        return entries.groupBy { it.console }
            .map { (console, games) ->
                ConsoleLibrary(
                    console = console,
                    games = games.sortedBy { it.gameName }
                )
            }
            .sortedBy { it.console }
    }

    private fun isConsoleFolder(folderName: String, consoleName: String): Boolean {
        return getKnownConsole(folderName) != null || folderName.equals(consoleName, ignoreCase = true)
    }

    private fun isSupportedFile(file: File): Boolean {
        val lowerName = file.name.lowercase()
        if (lowerName.endsWith(".p8.png") || lowerName.endsWith(".nkit.iso")) {
            return true
        }
        val ext = file.extension.lowercase()
        return SUPPORTED_EXTENSIONS.contains(ext)
    }

    private fun containsIgnoredSystemFolder(file: File, rootPath: String): Boolean {
        val relPath = if (file.canonicalPath.startsWith(rootPath)) {
            file.canonicalPath.substring(rootPath.length).trimStart(File.separatorChar, '/').replace('\\', '/')
        } else {
            file.name
        }
        val dirSegments = relPath.split('/').dropLast(1)
        return dirSegments.any { IGNORED_SYSTEM_FOLDERS.contains(it.lowercase()) }
    }

    private fun contentTypeOrder(contentType: String): Int = when (contentType) {
        "GAME" -> 0
        "UPDATE" -> 1
        "DLC" -> 2
        "SAVE" -> 3
        else -> 4
    }

    private fun generateId(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        val bytes = md.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
