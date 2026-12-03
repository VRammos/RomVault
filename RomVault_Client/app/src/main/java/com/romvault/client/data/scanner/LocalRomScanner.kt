package com.romvault.client.data.scanner

import com.romvault.client.data.model.ConsoleLibrary
import com.romvault.client.data.model.GameEntry
import com.romvault.client.data.model.RomItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class LocalRomScanner {

    companion object {
        val SYSTEM_IGNORED_FOLDERS = setOf(
            "sdmc", "nand", "sysdata", "bios", "textures", "texture_packs",
            "shaders", "cheats", "states", "savestates", "cache", "config",
            "logs", "mods", "dumps", "load", "nand_backup", "android"
        )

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

        val CONSOLE_BY_EXTENSION = mapOf(
            "nsp" to "Switch",
            "xci" to "Switch",
            "nsz" to "Switch",
            "xcz" to "Switch",
            "nro" to "Switch",
            "wua" to "Wii U",
            "wux" to "Wii U",
            "wud" to "Wii U",
            "rpx" to "Wii U",
            "rvz" to "Wii",
            "wbfs" to "Wii",
            "wad" to "Wii",
            "wia" to "Wii",
            "ciso" to "Wii",
            "gcm" to "GameCube",
            "gcz" to "GameCube",
            "nkit.iso" to "Wii / GameCube",
            "3ds" to "Nintendo 3DS",
            "cia" to "Nintendo 3DS",
            "cci" to "Nintendo 3DS",
            "cxi" to "Nintendo 3DS",
            "3dsx" to "Nintendo 3DS",
            "nds" to "Nintendo DS",
            "dsi" to "Nintendo DS",
            "z64" to "Nintendo 64",
            "n64" to "Nintendo 64",
            "v64" to "Nintendo 64",
            "sfc" to "SNES",
            "smc" to "SNES",
            "nes" to "NES",
            "fds" to "NES",
            "gb" to "Game Boy",
            "gbc" to "Game Boy Color",
            "gba" to "Game Boy Advance",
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
            "gdi" to "Dreamcast",
            "cdi" to "Dreamcast",
            "md" to "Mega Drive",
            "gen" to "Mega Drive",
            "smd" to "Mega Drive",
            "32x" to "Sega 32X",
            "sms" to "Master System",
            "gg" to "Game Gear",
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
            "zip" to "Generic / Compressed",
            "7z" to "Generic / Compressed",
            "rar" to "Generic / Compressed",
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
        consoleFolders: Map<String, String> = emptyMap(),
        hiddenConsoles: Set<String> = emptySet(),
        hiddenGames: Set<String> = emptySet()
    ): List<RomItem> = withContext(Dispatchers.IO) {
        val allRomItems = mutableListOf<RomItem>()
        val scannedCustomPaths = mutableSetOf<String>()

        // 1. Scan custom exact console folders
        for ((console, folderPath) in consoleFolders) {
            if (hiddenConsoles.contains(console)) continue
            val dir = File(folderPath)
            if (!dir.exists() || !dir.isDirectory) continue

            val canonicalDir = dir.canonicalPath
            scannedCustomPaths.add(canonicalDir)

            dir.walkTopDown()
                .onEnter { d ->
                    !d.name.startsWith(".") && !SYSTEM_IGNORED_FOLDERS.contains(d.name.lowercase())
                }
                .filter { f ->
                    f.isFile && !f.name.startsWith(".") && !f.name.endsWith(".part") && isSupportedFile(f)
                }
                .forEach { file ->
                    val lowerFileName = file.name.lowercase()
                    val ext = when {
                        lowerFileName.endsWith(".p8.png") -> "p8.png"
                        lowerFileName.endsWith(".nkit.iso") -> "nkit.iso"
                        else -> file.extension.lowercase()
                    }
                    val relPath = if (file.canonicalPath.startsWith(canonicalDir)) {
                        file.canonicalPath.substring(canonicalDir.length).trimStart(File.separatorChar, '/').replace('\\', '/')
                    } else file.name

                    val contentType = classifyContentType(file.name, ext, relPath)
                    val id = generateId("$console/$relPath")

                    allRomItems.add(
                        RomItem(
                            id = id,
                            name = file.name,
                            console = console,
                            extension = ext,
                            sizeBytes = file.length(),
                            lastModified = file.lastModified(),
                            relativePath = "$console/$relPath",
                            folder = file.parentFile?.name ?: "",
                            contentType = contentType
                        )
                    )
                }
        }

        // 2. Scan general rootDirPath (skipping system folders, custom paths, and consoles that have a custom folder or are hidden)
        val rootDir = File(rootDirPath)
        if (rootDir.exists() && rootDir.isDirectory) {
            val rootPath = rootDir.canonicalPath
            val filesList = mutableListOf<File>()

            rootDir.walkTopDown()
                .onEnter { dir ->
                    !dir.name.startsWith(".") &&
                            !SYSTEM_IGNORED_FOLDERS.contains(dir.name.lowercase()) &&
                            !scannedCustomPaths.contains(dir.canonicalPath)
                }
                .filter { file ->
                    file.isFile &&
                            !file.name.startsWith(".") &&
                            !file.name.endsWith(".part") &&
                            isSupportedFile(file)
                }
                .forEach { file ->
                    filesList.add(file)
                }

            val gameFolderMap = mutableMapOf<File, String>()

            for (file in filesList) {
                val canonicalFilePath = file.canonicalPath
                val relativePath = if (canonicalFilePath.startsWith(rootPath)) {
                    canonicalFilePath.substring(rootPath.length).trimStart(File.separatorChar, '/').replace('\\', '/')
                } else file.name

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

                if (isIdentifiableGameFile && fileConsole != null) {
                    val parentDir = file.parentFile
                    if (parentDir != null && parentDir.canonicalPath != rootPath && getKnownConsole(parentDir.name) == null) {
                        gameFolderMap.putIfAbsent(parentDir, fileConsole)
                    }
                }
            }

            for (file in filesList) {
                val canonicalFilePath = file.canonicalPath
                val relativePath = if (canonicalFilePath.startsWith(rootPath)) {
                    canonicalFilePath.substring(rootPath.length).trimStart(File.separatorChar, '/').replace('\\', '/')
                } else file.name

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
                    } else ancestorFolder.name

                    val ancestorSegments = ancestorRelPath.split('/')
                    val knownConsoleIdx = ancestorSegments.indexOfFirst { getKnownConsole(it) != null }
                    folderName = if (knownConsoleIdx >= 0) {
                        ancestorSegments.drop(knownConsoleIdx + 1).joinToString("/")
                    } else ancestorRelPath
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

                // If this console has an exact folder configured OR is marked as hidden, ignore general scan results
                if (consoleFolders.containsKey(consoleName) || hiddenConsoles.contains(consoleName)) {
                    continue
                }

                val contentType = classifyContentType(file.name, ext, relativePath)
                val id = generateId(relativePath)

                allRomItems.add(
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

        allRomItems.sortWith(
            compareBy(
                { it.console },
                { it.folder },
                { contentTypeOrder(it.contentType) },
                { it.name }
            )
        )

        return@withContext allRomItems
    }

    fun classifyContentType(filename: String, ext: String, relativePath: String): String {
        val lowerExt = ext.lowercase()
        val lowerName = filename.lowercase()
        val lowerPath = relativePath.lowercase()

        if (SAVE_EXTENSIONS.contains(lowerExt) || lowerName.contains("save") || lowerPath.contains("save")) {
            return "SAVE"
        }

        if (lowerName.contains("dlc")) {
            return "DLC"
        }

        val versionMatch = VERSION_TAG_REGEX.find(filename)
        val versionNum = versionMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val hasUpdateKeyword = lowerName.contains("update") ||
                lowerName.contains("[upd]") ||
                lowerName.contains("upd ") ||
                lowerName.contains("upd\t")

        if (hasUpdateKeyword || versionNum > 0L) {
            return "UPDATE"
        }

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
