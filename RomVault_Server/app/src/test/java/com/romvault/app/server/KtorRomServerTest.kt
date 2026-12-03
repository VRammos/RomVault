package com.romvault.app.server

import com.romvault.app.data.ServerRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class KtorRomServerTest {

    @get:Rule
    @JvmField
    val tempFolder = TemporaryFolder()

    private lateinit var server: KtorRomServer
    private lateinit var rootDir: File
    private var testPort = 18080

    @Before
    fun setUp() {
        tempFolder.create()
        rootDir = tempFolder.newFolder("roms")
        com.romvault.app.security.SafePathResolver.overrideJailRootForTesting = rootDir.toPath().normalize()
        server = KtorRomServer()
        ServerRepository.resetState()
    }

    @After
    fun tearDown() {
        if (server.isRunning) {
            server.stop()
        }
        com.romvault.app.security.SafePathResolver.overrideJailRootForTesting = null
        tempFolder.delete()
    }

    @Test
    fun testServerLifecycle() {
        server.start(port = testPort, rootFolder = rootDir, pin = "")
        assertTrue(server.isRunning)
        assertEquals(testPort, server.currentPort)

        server.stop()
        assertFalse(server.isRunning)
    }

    @Test
    fun testFileUploadAndDownload() = runBlocking {
        server.start(port = testPort, rootFolder = rootDir, pin = "")

        var libraryChangedCalled = false
        server.onLibraryChanged = {
            libraryChangedCalled = true
        }

        // Test POST upload
        val uploadUrl = URL("http://127.0.0.1:$testPort/upload/SNES/SuperMario.sfc")
        val conn = uploadUrl.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        val testData = "Super Mario World ROM Content Data 1234567890".toByteArray()
        conn.outputStream.use { os ->
            os.write(testData)
        }

        assertEquals(200, conn.responseCode)

        val targetFile = File(rootDir, "SNES/SuperMario.sfc")
        assertTrue(targetFile.exists())
        assertEquals(testData.size.toLong(), targetFile.length())
        assertTrue(libraryChangedCalled)

        // Test GET download
        val downloadUrl = URL("http://127.0.0.1:$testPort/download/SNES/SuperMario.sfc")
        val dlConn = downloadUrl.openConnection() as HttpURLConnection
        dlConn.requestMethod = "GET"

        assertEquals(200, dlConn.responseCode)
        val downloadedBytes = dlConn.inputStream.use { it.readBytes() }
        assertEquals(testData.size, downloadedBytes.size)

        // Test DELETE
        val deleteUrl = URL("http://127.0.0.1:$testPort/api/file/SNES/SuperMario.sfc")
        val delConn = deleteUrl.openConnection() as HttpURLConnection
        delConn.requestMethod = "DELETE"

        assertEquals(200, delConn.responseCode)
        assertFalse(targetFile.exists())

        server.stop()
    }
}
