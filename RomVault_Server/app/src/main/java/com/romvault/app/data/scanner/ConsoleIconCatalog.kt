package com.romvault.app.data.scanner

object ConsoleIconCatalog {

    private const val BASE_URL = "https://raw.githubusercontent.com/libretro/retroarch-assets/master/xmb/monochrome/png/"

    private val ICON_MAP = mapOf(
        // Switch
        "switch" to "${BASE_URL}Nintendo%20-%20Nintendo%20Switch.png",
        // 3DS
        "3ds" to "${BASE_URL}Nintendo%20-%20Nintendo%203DS.png",
        "nintendo 3ds" to "${BASE_URL}Nintendo%20-%20Nintendo%203DS.png",
        // NDS
        "nds" to "${BASE_URL}Nintendo%20-%20Nintendo%20DS.png",
        "nintendo ds" to "${BASE_URL}Nintendo%20-%20Nintendo%20DS.png",
        // Wii
        "wii" to "${BASE_URL}Nintendo%20-%20Wii.png",
        // Wii U
        "wii u" to "${BASE_URL}Nintendo%20-%20Wii%20U.png",
        // GameCube
        "gamecube" to "${BASE_URL}Nintendo%20-%20GameCube.png",
        "wii / gamecube" to "${BASE_URL}Nintendo%20-%20GameCube.png",
        // N64
        "n64" to "${BASE_URL}Nintendo%20-%20Nintendo%2064.png",
        "nintendo 64" to "${BASE_URL}Nintendo%20-%20Nintendo%2064.png",
        // SNES
        "snes" to "${BASE_URL}Nintendo%20-%20Super%20Nintendo%20Entertainment%20System.png",
        // NES
        "nes" to "${BASE_URL}Nintendo%20-%20Nintendo%20Entertainment%20System.png",
        // GBA
        "gba" to "${BASE_URL}Nintendo%20-%20Game%20Boy%20Advance.png",
        "game boy advance" to "${BASE_URL}Nintendo%20-%20Game%20Boy%20Advance.png",
        // GBC
        "gbc" to "${BASE_URL}Nintendo%20-%20Game%20Boy%20Color.png",
        "game boy color" to "${BASE_URL}Nintendo%20-%20Game%20Boy%20Color.png",
        // GB
        "gb" to "${BASE_URL}Nintendo%20-%20Game%20Boy.png",
        "game boy" to "${BASE_URL}Nintendo%20-%20Game%20Boy.png",
        // PS1
        "ps1" to "${BASE_URL}Sony%20-%20PlayStation.png",
        "playstation 1" to "${BASE_URL}Sony%20-%20PlayStation.png",
        "playstation" to "${BASE_URL}Sony%20-%20PlayStation.png",
        // PS2
        "ps2" to "${BASE_URL}Sony%20-%20PlayStation%202.png",
        "playstation 2" to "${BASE_URL}Sony%20-%20PlayStation%202.png",
        // PS3
        "ps3" to "${BASE_URL}Sony%20-%20PlayStation%203.png",
        "playstation 3" to "${BASE_URL}Sony%20-%20PlayStation%203.png",
        // PSP
        "psp" to "${BASE_URL}Sony%20-%20PlayStation%20Portable.png",
        // PS Vita
        "ps vita" to "${BASE_URL}Sony%20-%20PlayStation%20Vita.png",
        "vita" to "${BASE_URL}Sony%20-%20PlayStation%20Vita.png",
        // Dreamcast
        "dreamcast" to "${BASE_URL}Sega%20-%20Dreamcast.png",
        // Saturn
        "saturn" to "${BASE_URL}Sega%20-%20Saturn.png",
        // Mega Drive
        "mega drive" to "${BASE_URL}Sega%20-%20Mega%20Drive%20-%20Genesis.png",
        "genesis" to "${BASE_URL}Sega%20-%20Mega%20Drive%20-%20Genesis.png",
        // Master System
        "master system" to "${BASE_URL}Sega%20-%20Master%20System%20-%20Mark%20III.png",
        // Game Gear
        "game gear" to "${BASE_URL}Sega%20-%20Game%20Gear.png",
        // Arcade
        "arcade" to "${BASE_URL}MAME.png",
        // Atari
        "atari" to "${BASE_URL}Atari%20-%202600.png",
        // Neo Geo
        "neo geo" to "${BASE_URL}SNK%20-%20Neo%20Geo.png",
        // PC Engine
        "pc engine" to "${BASE_URL}NEC%20-%20PC%20Engine%20-%20TurboGrafx-16.png"
    )

    fun getIconUrl(consoleName: String): String? {
        val lower = consoleName.lowercase().trim()
        return ICON_MAP[lower]
    }
}
