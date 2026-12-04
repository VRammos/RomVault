package com.romvault.client

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.romvault.client.data.model.UnifiedGame
import com.romvault.client.data.model.UnifiedRomItem
import com.romvault.client.ui.ClientScreen
import com.romvault.client.ui.ClientViewModel
import com.romvault.client.ui.UiEvent
import com.romvault.client.ui.theme.RomVaultTheme
import com.romvault.client.utils.StorageUtils
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: ClientViewModel by viewModels()

    private var pendingGameForDownload: UnifiedGame? = null
    private var pendingItemForDownload: UnifiedRomItem? = null

    private var pendingConsoleForCustomIcon: String? = null
    private var pendingConsoleForCustomFolder: String? = null

    private var hasStoragePermission by mutableStateOf(false)

    // Folder picker launcher for Download Target Directory
    private val downloadFolderPickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            val game = pendingGameForDownload
            if (game != null) {
                viewModel.onFolderChosenForDownload(uri, game, pendingItemForDownload)
            }
        }
        pendingGameForDownload = null
        pendingItemForDownload = null
    }

    // Folder picker launcher for Local ROM Scan Root Directory
    private val scanRootFolderPickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            val file = StorageUtils.resolveTreeUriToFile(uri)
            if (file != null) {
                val success = viewModel.setLocalRomRoot(file)
                if (!success) {
                    Toast.makeText(this, "Invalid folder selected. Please choose a valid subfolder.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Could not resolve selected folder.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Custom Icon Picker for Console
    private val consoleIconPickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val console = pendingConsoleForCustomIcon
            if (console != null) {
                viewModel.setConsoleCustomIcon(console, uri)
            }
        }
        pendingConsoleForCustomIcon = null
    }

    // Custom Exact Folder Picker for Console
    private val consoleFolderPickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            val console = pendingConsoleForCustomFolder
            if (console != null) {
                viewModel.setConsoleFolder(console, uri)
            }
        }
        pendingConsoleForCustomFolder = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StorageUtils.initLocalRomRoot(this)
        checkPermissions()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvents.collect { event ->
                    when (event) {
                        is UiEvent.RequestFolderPicker -> {
                            pendingGameForDownload = event.pendingGame
                            pendingItemForDownload = event.pendingItem
                            val initialUri = event.initialUri?.let { Uri.parse(it) }
                            downloadFolderPickerLauncher.launch(initialUri)
                        }
                        is UiEvent.ShowToast -> {
                            Toast.makeText(this@MainActivity, event.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }

        setContent {
            RomVaultTheme {
                ClientScreen(
                    viewModel = viewModel,
                    hasStoragePermission = hasStoragePermission,
                    onRequestStoragePermission = { requestStoragePermission() },
                    onRequestRootFolderPicker = { scanRootFolderPickerLauncher.launch(null) },
                    onRequestConsoleCustomIcon = { console ->
                        pendingConsoleForCustomIcon = console
                        consoleIconPickerLauncher.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/gif"))
                    },
                    onRequestConsoleCustomFolder = { console ->
                        pendingConsoleForCustomFolder = console
                        consoleFolderPickerLauncher.launch(null)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
    }

    private fun checkPermissions() {
        hasStoragePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                startActivity(intent)
            }
        }
    }
}
