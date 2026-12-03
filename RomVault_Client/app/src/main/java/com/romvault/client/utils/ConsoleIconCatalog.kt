package com.romvault.client.utils

object ConsoleIconCatalog {

    private const val BASE_URL = "https://raw.githubusercontent.com/libretro/retroarch-assets/master/xmb/monochrome/png/"

    private val ICON_MAP = mapOf(
        "Switch" to "Nintendo - Nintendo Switch.png",
        "Nintendo 3DS" to "Nintendo - Nintendo 3DS.png",
        "3DS" to "Nintendo - Nintendo 3DS.png",
        "Nintendo DS" to "Nintendo - Nintendo DS.png",
        "NDS" to "Nintendo - Nintendo DS.png",
        "Wii" to "Nintendo - Wii.png",
        "Wii U" to "Nintendo - Wii U.png",
        "GameCube" to "Nintendo - GameCube.png",
        "Nintendo 64" to "Nintendo - Nintendo 64.png",
        "N64" to "Nintendo - Nintendo 64.png",
        "SNES" to "Nintendo - Super Nintendo Entertainment System.png",
        "NES" to "Nintendo - Nintendo Entertainment System.png",
        "Game Boy Advance" to "Nintendo - Game Boy Advance.png",
        "GBA" to "Nintendo - Game Boy Advance.png",
        "Game Boy Color" to "Nintendo - Game Boy Color.png",
        "GBC" to "Nintendo - Game Boy Color.png",
        "Game Boy" to "Nintendo - Game Boy.png",
        "GB" to "Nintendo - Game Boy.png",
        "PlayStation 1" to "Sony - PlayStation.png",
        "PS1" to "Sony - PlayStation.png",
        "PlayStation 2" to "Sony - PlayStation 2.png",
        "PS2" to "Sony - PlayStation 2.png",
        "PlayStation 3" to "Sony - PlayStation 3.png",
        "PS3" to "Sony - PlayStation 3.png",
        "PSP" to "Sony - PlayStation Portable.png",
        "PS Vita" to "Sony - PlayStation Vita.png",
        "Vita" to "Sony - PlayStation Vita.png",
        "Dreamcast" to "Sega - Dreamcast.png",
        "Saturn" to "Sega - Saturn.png",
        "Mega Drive" to "Sega - Mega Drive - Genesis.png",
        "Genesis" to "Sega - Mega Drive - Genesis.png",
        "Master System" to "Sega - Master System - Mark III.png",
        "Game Gear" to "Sega - Game Gear.png",
        "Arcade" to "FBNeo - Arcade Games.png",
        "Atari" to "Atari - 2600.png",
        "Neo Geo" to "SNK - Neo Geo.png",
        "PC Engine" to "NEC - PC Engine - TurboGrafx 16.png"
    )

    fun getDefaultIconUrl(console: String): String? {
        val fileName = ICON_MAP[console] ?: ICON_MAP.entries.firstOrNull {
            it.key.equals(console, ignoreCase = true)
        }?.value ?: return null
        return "$BASE_URL$fileName"
    }
}
