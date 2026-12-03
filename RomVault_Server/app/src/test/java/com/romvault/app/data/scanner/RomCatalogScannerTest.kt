package com.romvault.app.data.scanner

import com.romvault.app.data.model.RomItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RomCatalogScannerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testRomItemDefaultFields() {
        val item = RomItem(
            id = "1",
            name = "Test.nsp",
            console = "Switch",
            extension = "nsp",
            sizeBytes = 100L,
            lastModified = 1000L,
            relativePath = "Switch/Test.nsp"
        )
        assertEquals("", item.folder)
        assertEquals("GAME", item.contentType)
    }

    @Test
    fun testContentTypeClassification() {
        val scanner = RomCatalogScanner()

        // 1. SAVE priority
        assertEquals("SAVE", scanner.classifyContentType("game.sav", "sav", "Switch/game.sav"))
        assertEquals("SAVE", scanner.classifyContentType("MySave_DLC.zip", "zip", "Switch/MySave_DLC.zip"))
        assertEquals("SAVE", scanner.classifyContentType("save_state.zip", "zip", "saves/save_state.zip"))

        // 2. DLC priority
        assertEquals("DLC", scanner.classifyContentType("Mario [DLC].nsp", "nsp", "Switch/Mario [DLC].nsp"))
        assertEquals("DLC", scanner.classifyContentType("dlc_pack.nsp", "nsp", "Switch/dlc_pack.nsp"))

        // 3. UPDATE rules & [vN] vs [v0]
        assertEquals("GAME", scanner.classifyContentType("Mario [v0].nsp", "nsp", "Switch/Mario [v0].nsp"))
        assertEquals("UPDATE", scanner.classifyContentType("Mario [v131072].nsp", "nsp", "Switch/Mario [v131072].nsp"))
        assertEquals("UPDATE", scanner.classifyContentType("Mario Update.nsp", "nsp", "Switch/Mario Update.nsp"))
        assertEquals("UPDATE", scanner.classifyContentType("Mario [UPD].nsp", "nsp", "Switch/Mario [UPD].nsp"))

        // 4. GAME fallback
        assertEquals("GAME", scanner.classifyContentType("Mario.nsp", "nsp", "Switch/Mario.nsp"))
    }

    @Test
    fun testBuildConsoleLibraries() {
        val scanner = RomCatalogScanner()

        val items = listOf(
            RomItem(
                id = "1",
                name = "game.nsp",
                console = "Switch",
                extension = "nsp",
                sizeBytes = 1000L,
                lastModified = 0L,
                relativePath = "Switch/Minecraft Dungeons II [NSP]/game.nsp",
                folder = "Switch/Minecraft Dungeons II [NSP]",
                contentType = "GAME"
            ),
            RomItem(
                id = "2",
                name = "v131072.nsp",
                console = "Switch",
                extension = "nsp",
                sizeBytes = 500L,
                lastModified = 0L,
                relativePath = "Switch/Minecraft Dungeons II [NSP]/v131072 [v131072].nsp",
                folder = "Switch/Minecraft Dungeons II [NSP]",
                contentType = "UPDATE"
            ),
            RomItem(
                id = "3",
                name = "Super Mario.nsp",
                console = "Switch",
                extension = "nsp",
                sizeBytes = 2000L,
                lastModified = 0L,
                relativePath = "Switch/Super Mario.nsp",
                folder = "Switch",
                contentType = "GAME"
            )
        )

        val libraries = scanner.buildConsoleLibraries(items)
        assertEquals(1, libraries.size)

        val switchLib = libraries[0]
        assertEquals("Switch", switchLib.console)
        assertEquals(2, switchLib.games.size)

        val mcGame = switchLib.games.find { it.gameName == "Minecraft Dungeons II" }
        assertTrue(mcGame != null)
        assertEquals(1, mcGame!!.baseFiles.size)
        assertEquals(1, mcGame.updates.size)
        assertEquals(1500L, mcGame.totalSizeBytes)

        val marioGame = switchLib.games.find { it.gameName == "Super Mario" }
        assertTrue(marioGame != null)
        assertEquals(1, marioGame!!.baseFiles.size)
        assertEquals(2000L, marioGame.totalSizeBytes)
    }

    @Test
    fun testConsoleInheritanceByFolder() = runBlocking {
        val root = tempFolder.newFolder("ROMsInherit")
        val subDir = File(root, "Minecraft Dungeons II [NSP]").apply { mkdirs() }
        File(subDir, "game.nsp").createNewFile()
        File(subDir, "update.zip").createNewFile()
        File(subDir, "save.zip").createNewFile()

        val scanner = RomCatalogScanner()
        val results = scanner.scanCatalog(root.absolutePath)

        assertEquals(3, results.size)
        // All files inside the subfolder should inherit "Switch"
        assertTrue(results.all { it.console == "Switch" })
    }

    @Test
    fun testScannerConsoleAndFolderDetection() = runBlocking {
        val root = tempFolder.newFolder("ROMs")
        val switchSubDir = File(root, "Switch/Minecraft Dungeons [NSP]").apply { mkdirs() }
        File(switchSubDir, "game.nsp").createNewFile()
        File(switchSubDir, "Minecraft [UPD] v1.0.nsp").createNewFile()
        File(switchSubDir, "Minecraft [DLC] Pass.nsp").createNewFile()
        File(switchSubDir, "save_file.sav").createNewFile()

        val scanner = RomCatalogScanner()
        val results = scanner.scanCatalog(root.absolutePath)

        assertEquals(4, results.size)

        val gameItem = results[0]
        assertEquals("game.nsp", gameItem.name)
        assertEquals("Switch", gameItem.console)
        assertEquals("Minecraft Dungeons [NSP]", gameItem.folder)
        assertEquals("GAME", gameItem.contentType)

        val updateItem = results[1]
        assertEquals("Minecraft [UPD] v1.0.nsp", updateItem.name)
        assertEquals("Switch", updateItem.console)
        assertEquals("Minecraft Dungeons [NSP]", updateItem.folder)
        assertEquals("UPDATE", updateItem.contentType)

        val dlcItem = results[2]
        assertEquals("Minecraft [DLC] Pass.nsp", dlcItem.name)
        assertEquals("Switch", dlcItem.console)
        assertEquals("Minecraft Dungeons [NSP]", dlcItem.folder)
        assertEquals("DLC", dlcItem.contentType)

        val saveItem = results[3]
        assertEquals("save_file.sav", saveItem.name)
        assertEquals("Switch", saveItem.console)
        assertEquals("Minecraft Dungeons [NSP]", saveItem.folder)
        assertEquals("SAVE", saveItem.contentType)
    }

    @Test
    fun testSpamExtensionsIgnored() = runBlocking {
        val root = tempFolder.newFolder("ROMsSpam")
        File(root, "game.bin").createNewFile()
        File(root, "game.img").createNewFile()
        File(root, "game.app").createNewFile()
        File(root, "game.elf").createNewFile()
        File(root, "game.dol").createNewFile()
        File(root, "game.gz").createNewFile()
        File(root, "valid.nsp").createNewFile()

        val scanner = RomCatalogScanner()
        val results = scanner.scanCatalog(root.absolutePath)

        assertEquals(1, results.size)
        assertEquals("valid.nsp", results[0].name)
    }

    @Test
    fun testExtensionConsoleFallback() = runBlocking {
        val root = tempFolder.newFolder("ROMsFallback")
        File(root, "game.z64").createNewFile()
        File(root, "game.gba").createNewFile()
        File(root, "game.sfc").createNewFile()

        val scanner = RomCatalogScanner()
        val results = scanner.scanCatalog(root.absolutePath)

        assertEquals(3, results.size)
        assertTrue(results.any { it.console == "Nintendo 64" })
        assertTrue(results.any { it.console == "Game Boy Advance" })
        assertTrue(results.any { it.console == "SNES" })
    }

    @Test
    fun testAncestorRollupInternalSubfolder() = runBlocking {
        val root = tempFolder.newFolder("ROMsRollup")
        val gameFolder = File(root, "Minecraft Dungeons II [NSP]").apply { mkdirs() }
        File(gameFolder, "game.nsp").createNewFile()
        val internalSubFolder = File(gameFolder, "Custom Gamesave for Unlock DLC").apply { mkdirs() }
        File(internalSubFolder, "save.zip").createNewFile()

        val scanner = RomCatalogScanner()
        val items = scanner.scanCatalog(root.absolutePath)

        assertEquals(2, items.size)

        val gameItem = items.find { it.name == "game.nsp" }!!
        assertEquals("Switch", gameItem.console)
        assertEquals("Minecraft Dungeons II [NSP]", gameItem.folder)
        assertEquals("GAME", gameItem.contentType)

        val saveItem = items.find { it.name == "save.zip" }!!
        assertEquals("Switch", saveItem.console)
        assertEquals("Minecraft Dungeons II [NSP]", saveItem.folder)
        assertEquals("SAVE", saveItem.contentType)

        val libraries = scanner.buildConsoleLibraries(items)
        assertEquals(1, libraries.size)
        val switchLib = libraries[0]
        assertEquals("Switch", switchLib.console)
        assertEquals(1, switchLib.games.size)

        val mcGame = switchLib.games[0]
        assertEquals("Minecraft Dungeons II", mcGame.gameName)
        assertEquals(1, mcGame.baseFiles.size)
        assertEquals(1, mcGame.saves.size)
    }

    @Test
    fun testUnknownConsoleFolderReturnsOutros() = runBlocking {
        val root = tempFolder.newFolder("ROMsUnknown")
        val unsortedDir = File(root, "UnsortedFolder").apply { mkdirs() }
        File(unsortedDir, "game.zip").createNewFile()

        val scanner = RomCatalogScanner()
        val items = scanner.scanCatalog(root.absolutePath)

        assertEquals(1, items.size)
        val item = items[0]
        assertEquals("game.zip", item.name)
        assertEquals("Outros", item.console)
        assertEquals("UnsortedFolder", item.folder)
    }

    @Test
    fun testIgnoredSystemFoldersAndHiddenItems() = runBlocking {
        val root = tempFolder.newFolder("ROMsSystemFolders")
        val switchDir = File(root, "Switch").apply { mkdirs() }
        File(switchDir, "Zelda.nsp").createNewFile()

        val sdmcDir = File(switchDir, "sdmc").apply { mkdirs() }
        File(sdmcDir, "system_cache.nsp").createNewFile()

        val biosDir = File(root, "bios").apply { mkdirs() }
        File(biosDir, "gba_bios.bin").createNewFile()

        val ps2Dir = File(root, "PlayStation 2").apply { mkdirs() }
        File(ps2Dir, "FFX.iso").createNewFile()

        val scanner = RomCatalogScanner()

        // 1. Check system folder filtering
        val results1 = scanner.scanCatalog(root.absolutePath)
        assertEquals(2, results1.size)
        assertTrue(results1.any { it.name == "Zelda.nsp" })
        assertTrue(results1.any { it.name == "FFX.iso" })

        // 2. Check hidden console filtering
        val results2 = scanner.scanCatalog(root.absolutePath, hiddenConsoles = setOf("Switch"))
        assertEquals(1, results2.size)
        assertEquals("FFX.iso", results2[0].name)

        // 3. Check hidden game filtering
        val results3 = scanner.scanCatalog(root.absolutePath, hiddenGames = setOf("FFX.iso"))
        assertEquals(1, results3.size)
        assertEquals("Zelda.nsp", results3[0].name)
    }

    @Test
    fun testConsoleIconCatalog() {
        assertEquals(
            "https://raw.githubusercontent.com/libretro/retroarch-assets/master/xmb/monochrome/png/Nintendo%20-%20Nintendo%20Switch.png",
            ConsoleIconCatalog.getIconUrl("Switch")
        )
        assertEquals(
            "https://raw.githubusercontent.com/libretro/retroarch-assets/master/xmb/monochrome/png/Sony%20-%20PlayStation%202.png",
            ConsoleIconCatalog.getIconUrl("PS2")
        )
        assertEquals(
            "https://raw.githubusercontent.com/libretro/retroarch-assets/master/xmb/monochrome/png/MAME.png",
            ConsoleIconCatalog.getIconUrl("Arcade")
        )
    }
}


