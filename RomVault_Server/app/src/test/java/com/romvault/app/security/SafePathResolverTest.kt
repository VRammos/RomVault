package com.romvault.app.security

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SafePathResolverTest {

    private lateinit var tempBaseDir: File
    private lateinit var romsDir: File
    private lateinit var privadoDir: File
    private lateinit var secretFile: File

    @Before
    fun setUp() {
        tempBaseDir = Files.createTempDirectory("romvault_test_").toFile()
        romsDir = File(tempBaseDir, "ROMs").canonicalFile
        romsDir.mkdirs()

        privadoDir = File(tempBaseDir, "ROMs_privado").canonicalFile
        privadoDir.mkdirs()

        secretFile = File(privadoDir, "segredo.txt")
        secretFile.writeText("SECRET_DATA")

        SafePathResolver.overrideJailRootForTesting = romsDir.toPath().normalize()
    }

    @After
    fun tearDown() {
        SafePathResolver.overrideJailRootForTesting = null
        tempBaseDir.deleteRecursively()
    }

    @Test
    fun test1_validPathInsideROMs_accepted() {
        val gameDir = File(romsDir, "Switch/Mario [NSP]")
        gameDir.mkdirs()
        val gameFile = File(gameDir, "game.nsp")
        gameFile.createNewFile()

        val readResult = SafePathResolver.resolveForReadOrDelete(
            romsDir,
            listOf("Switch", "Mario [NSP]", "game.nsp")
        )
        assertNotNull(readResult)
        assertEquals(gameFile.canonicalFile, readResult?.canonicalFile)

        val writeResult = SafePathResolver.resolveForWrite(
            romsDir,
            listOf("Switch", "Mario [NSP]", "new_game.nsp")
        )
        assertNotNull(writeResult)
        assertEquals(File(gameDir, "new_game.nsp").canonicalFile, writeResult?.canonicalFile)
    }

    @Test
    fun test2_traversal_blocked() {
        val segments = listOf("..", "DCIM", "foto.jpg")
        val readResult = SafePathResolver.resolveForReadOrDelete(romsDir, segments)
        assertNull(readResult)

        val writeResult = SafePathResolver.resolveForWrite(romsDir, segments)
        assertNull(writeResult)
    }

    @Test
    fun test3_siblingDirectoryBypass_blocked() {
        val segments = listOf("..", "ROMs_privado", "segredo.txt")
        val readResult = SafePathResolver.resolveForReadOrDelete(romsDir, segments)
        assertNull(readResult)

        val writeResult = SafePathResolver.resolveForWrite(romsDir, segments)
        assertNull(writeResult)
    }

    @Test
    fun test4_doubleEncoding_blocked() {
        val segments1 = listOf(".%2e", "segredo.txt")
        assertNull(SafePathResolver.resolveForReadOrDelete(romsDir, segments1))
        assertNull(SafePathResolver.resolveForWrite(romsDir, segments1))

        val segments2 = listOf("%2e%2e", "segredo.txt")
        assertNull(SafePathResolver.resolveForReadOrDelete(romsDir, segments2))
        assertNull(SafePathResolver.resolveForWrite(romsDir, segments2))
    }

    @Test
    fun test5_nestedSequencesBackslashesNullByte_blocked() {
        val segmentsNested = listOf(".../...//", "segredo.txt")
        assertNull(SafePathResolver.resolveForReadOrDelete(romsDir, segmentsNested))
        assertNull(SafePathResolver.resolveForWrite(romsDir, segmentsNested))

        val segmentsBackslash = listOf("..\\segredo.txt")
        assertNull(SafePathResolver.resolveForReadOrDelete(romsDir, segmentsBackslash))
        assertNull(SafePathResolver.resolveForWrite(romsDir, segmentsBackslash))

        val segmentsNullByte = listOf("game.nsp\u0000.txt")
        assertNull(SafePathResolver.resolveForReadOrDelete(romsDir, segmentsNullByte))
        assertNull(SafePathResolver.resolveForWrite(romsDir, segmentsNullByte))
    }

    @Test
    fun test6_symlinkInsideROMsPointingOutside_blocked() {
        val symlinkFile = File(romsDir, "symlink_to_secret")
        try {
            Files.createSymbolicLink(symlinkFile.toPath(), secretFile.toPath())

            val readResult = SafePathResolver.resolveForReadOrDelete(romsDir, listOf("symlink_to_secret"))
            assertNull(readResult)

            val writeResult = SafePathResolver.resolveForWrite(romsDir, listOf("symlink_to_secret"))
            assertNull(writeResult)
        } catch (e: Exception) {
            // Symlink creation skipped if not supported on OS environment
        }

        val symlinkDir = File(romsDir, "symlink_dir")
        try {
            Files.createSymbolicLink(symlinkDir.toPath(), privadoDir.toPath())

            val readResultDir = SafePathResolver.resolveForReadOrDelete(romsDir, listOf("symlink_dir", "segredo.txt"))
            assertNull(readResultDir)

            val writeResultDir = SafePathResolver.resolveForWrite(romsDir, listOf("symlink_dir", "segredo.txt"))
            assertNull(writeResultDir)
        } catch (e: Exception) {
            // Symlink creation skipped if not supported on OS environment
        }
    }

    @Test
    fun test7_setJailRootValidation() {
        SafePathResolver.overrideJailRootForTesting = null

        val nonexistent = File(tempBaseDir, "nonexistent")
        assertFalse(SafePathResolver.setJailRoot(null, nonexistent))

        val rootDirFile = File("/")
        assertFalse(SafePathResolver.setJailRoot(null, rootDirFile))

        val customDir = File(tempBaseDir, "CustomROMs").apply { mkdirs() }
        assertTrue(SafePathResolver.setJailRoot(null, customDir))
        assertEquals(customDir.canonicalFile.toPath().normalize(), SafePathResolver.ALLOWED_JAIL_ROOT)
    }
}
