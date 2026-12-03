package com.romvault.app.data

import com.romvault.app.data.model.ServerStatus
import com.romvault.app.data.model.TransferProgress
import com.romvault.app.service.RomServerService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ServerRepositoryTest {

    @Before
    fun setUp() {
        ServerRepository.resetState()
    }

    @Test
    fun testInitialServerStatus() {
        val status = ServerRepository.serverStatus.value
        assertFalse(status.isRunning)
        assertEquals(8080, status.port)
        assertEquals("1234", status.pin)
        assertEquals(0, status.activeTransfers)
    }

    @Test
    fun testUpdateServerStatus() {
        val newStatus = ServerStatus(
            isRunning = true,
            ipAddress = "192.168.1.100",
            port = 9090,
            pin = "5678",
            activeTransfers = 2,
            totalRoms = 42
        )
        ServerRepository.updateServerStatus(newStatus)

        val updated = ServerRepository.serverStatus.value
        assertTrue(updated.isRunning)
        assertEquals("192.168.1.100", updated.ipAddress)
        assertEquals(9090, updated.port)
        assertEquals("5678", updated.pin)
        assertEquals(2, updated.activeTransfers)
        assertEquals(42, updated.totalRoms)
    }

    @Test
    fun testUpdateActiveTransfers() {
        val transfers = listOf(
            TransferProgress(fileName = "game1.zip", bytesTransferred = 1000L, totalBytes = 5000L, speedBytesPerSec = 1024L),
            TransferProgress(fileName = "game2.iso", bytesTransferred = 2000L, totalBytes = 10000L, speedBytesPerSec = 2048L)
        )
        ServerRepository.updateActiveTransfers(transfers)

        assertEquals(2, ServerRepository.activeTransfers.value.size)
        assertEquals("game1.zip", ServerRepository.activeTransfers.value[0].fileName)
        assertEquals(2, ServerRepository.serverStatus.value.activeTransfers)
    }

    @Test
    fun testFormatSpeed() {
        assertEquals("500 B/s", RomServerService.formatSpeed(500L))
        assertEquals("1.0 KB/s", RomServerService.formatSpeed(1024L))
        assertEquals("1.5 MB/s", RomServerService.formatSpeed(1572864L))
        assertEquals("2.0 GB/s", RomServerService.formatSpeed(2147483648L))
    }

    @Test
    fun testDebouncedLibraryRescanEvent() = runBlocking {
        val emittedEvents = mutableListOf<Unit>()
        val job = launch {
            ServerRepository.libraryRescanEvent.collect {
                emittedEvents.add(it)
            }
        }

        // Trigger multiple rapid rescan requests
        repeat(10) {
            ServerRepository.notifyLibraryChanged()
        }

        // Wait for debounce period (300ms + buffer)
        delay(500L)

        // Only 1 single rescan event should be emitted for rapid requests
        assertEquals(1, emittedEvents.size)

        job.cancel()
    }
}
