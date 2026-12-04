# RomVault_Server

## Overview

**RomVault_Server** is a high-performance Android solution designed for managing, streaming, synchronizing, and organizing ROM collections and emulation media. Built specifically to run on mobile devices and Android-based handheld consoles (such as AYN Thor, AYN Odin, and similar devices), the project provides an embedded HTTP server serving local or remote clients via a robust RESTful API.

The system allows disc and card image file streaming over HTTP with support for partial range requests (`Range` headers), continuous file upload with atomic staging, continuous catalog integrity checking, and strict filesystem jail isolation against directory traversal vulnerabilities.

---

## Architecture & Tech Stack

RomVault_Server was designed following modern Android development standards and reactive architecture patterns, utilizing the following technologies and services:

* **Target / Min SDK**: Android 14 (API level 34) / Android 8.0 (API level 26).
* **Embedded HTTP Server**: Ktor Server powered by the asynchronous **CIO** (*Coroutine-based I/O*) engine, optimized for high concurrent traffic and low memory overhead.
* **User Interface**: Fully declarative Jetpack Compose, built with **Material Design 3 (M3)** components and dynamic color scheme support (*Dynamic Color* / Monet).
* **Concurrency & Data Streams**: Kotlin Coroutines, `StateFlow`, and `SharedFlow` for state management and real-time transfer event broadcasting.
* **Preferences Persistence**: Jetpack DataStore (Preferences DataStore) and SharedPreferences for reactive persistence of server port, authentication PIN, root folder path, and exclusion lists.
* **System Services & Background Execution**:
  * `RomServerService`: A *Foreground Service* implementation using `FOREGROUND_SERVICE_TYPE_DATA_SYNC`, maintaining uninterrupted HTTP server execution even under aggressive operating system power management policies.
  * `PowerManager.WakeLock`: An active *Partial WakeLock* held during server execution to prevent processor sleep (CPU sleep).
  * `WifiManager.WifiLock`: A *High Performance Wi-Fi Lock* to ensure low network latency and maintain the Wi-Fi interface in a high-throughput state.
* **Storage Access**: Requests and manages the special `MANAGE_EXTERNAL_STORAGE` permission (`ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`), allowing native POSIX file system access to the user-configured ROMs folder (internal storage or microSD card) without Storage Access Framework (SAF) abstraction overhead.
* **Local Network Discovery**: `NsdBroadcaster` using the system `NsdManager` service to advertise the server via mDNS/DNS-SD under the `_romvault._tcp.` service type.

---

## Security Module & Jail Root (`SafePathResolver`)

Filesystem security is centrally enforced by the `SafePathResolver` object, which implements a strict confinement mechanism (*jail root*) with syntactic and semantic validation of relative paths received by HTTP endpoints.

### Strict Confinement (`ALLOWED_JAIL_ROOT`)

All read, write, and delete operations are restricted to the canonical directory returned by `ALLOWED_JAIL_ROOT`, which is dynamically initialized and configured via `initJailRoot(context)` and `setJailRoot(context, directory)` (defaulting to `/storage/emulated/0/ROMs` when unset). Users can pick any folder on internal storage or microSD cards, while invalid targets, root directories (`/`), and device internal storage root are rejected to prevent exposing the entire filesystem. Any attempt to resolve a path whose resulting destination lies outside `ALLOWED_JAIL_ROOT` is immediately rejected.

### Mitigation of Path Traversal and Double URL Encoding

Before integrating path segments into the directory tree, `SafePathResolver` performs preliminary syntactic validation via `isSyntacticallyInvalid`:
* Rejection of empty segments and relative navigation elements (`.` and `..`).
* Rejection of path separator characters (`/` and `\`), null bytes (`\u0000`), or percent-encoding markers (`%`).
* Rejection of absolute paths at the segment level.

By blocking the `%` character during direct resolution of raw unencoded segments in Ktor routes, double URL encoding attacks are prevented from bypassing URI sanitization mechanisms.

### Prevention of Sibling Directory Bypass (CVE-2022-37423)

To prevent sibling directory bypass vulnerabilities, where a path such as `/storage/emulated/0/ROMs-secret` might falsely validate against a string prefix like `/storage/emulated/0/ROMs`, `SafePathResolver` uses `java.nio.file.Path` objects with the `startsWith()` method. Comparison operates at the path component level (directory segments) rather than performing raw substring matching.

### Symlink Protection (CVE-2024-38819)

To prevent escaping the jail via files or directories containing symbolic links:
1. Strict validation via `Files.isSymbolicLink(candidate)`. If the target is a symlink, the operation is denied.
2. For existing files or folders, the real path is obtained via `candidate.toRealPath()`, enforcing that `realTarget.startsWith(baseCanonicalPath)` and `realTarget.startsWith(jail)`.
3. For write target paths where the destination file does not yet exist, all ancestor directories up to the jail root are iteratively inspected to guarantee that no existing ancestor is a symbolic link (`Files.isSymbolicLink(curr)`) and that their real path remains within allowed boundaries.

---

## Network & Session Hardening

### Authentication & Rate-Limiting (`PinAuthPlugin`)

Communication with the server can be protected by a user-configurable PIN code. Access control is managed by a custom Ktor plugin, `PinAuthPlugin`:
* **Headers and Parameters**: The PIN is validated via the HTTP header `X-Vault-PIN` or the `pin` query parameter.
* **Rate-Limiting & Lockout**: The system tracks the client's origin IP (`call.request.origin.remoteHost`). After 5 consecutive failed authentication attempts without a valid PIN, the client IP is placed in a lockout state for **5 minutes**.
* **HTTP Responses**:
  * Authentication failure (invalid or missing PIN): `401 Unauthorized`.
  * IP locked out due to excessive attempts: `429 Too Many Requests`.
  * Successful authentication: Clears IP failure history and authorizes the request.

### Inactivity Auto-Shutdown

To preserve battery life and prevent server ports from staying open unnecessarily on local networks, `RomServerService` executes an inactivity monitoring loop:
* On every valid authenticated HTTP request, the `lastActivityTimestamp` timestamp is updated.
* A background coroutine periodically checks elapsed time since the last activity.
* If there are no active transfers in progress (`activeTransfersFlow` is empty) and inactivity exceeds **30 minutes** (1,800,000 ms), the Ktor server automatically stops and the foreground service shuts down.

---

## Streaming Engine & Upload Performance

### Content-Range Streaming (HTTP Partial Content)

The server installs Ktor's native `PartialContent` feature and uses `LocalFileContent` for file delivery. This enables:
* Reading via `Range: bytes=start-end` headers, which is essential for emulators and media players to perform on-demand seekable streaming of large disc images (PS2, GameCube, Wii, Switch ISOs/NSPs).
* Support for client download managers using concurrent parallel connections.

### High-Performance Upload Pipeline

To ensure maximum write transfer rates without blocking the system main thread:
* **512 KB I/O Buffer**: Input streams received via Ktor's `ByteReadChannel` are processed with a `512 KB` (`512 * 1024` bytes) memory buffer using `BufferedOutputStream(FileOutputStream(partFile), 512 * 1024)`.
* **Atomic Staging (`.part`)**: Uploads write incoming data to a temporary file with a `.part` extension (`targetFile.name + ".part"`). Upon successful reception and `flush()`, the system performs an atomic native rename (`partFile.renameTo(targetFile)`). If the filesystem blocks direct renaming, a copy-and-replace operation is performed, followed by deletion of the `.part` file.
* **Real-Time Telemetry**: During upload, transfer progress, total bytes written, and instant speed in bytes per second are calculated and emitted via `StateFlow` every 200 milliseconds to dynamically update the UI and system notification.
* **Post-Response Async Rescan**: After successfully writing or deleting files, the HTTP request immediately returns `200 OK` to the client. Catalog rescanning and metadata updates are triggered asynchronously via `CoroutineScope(Dispatchers.IO)` to prevent network response latency.

---

## Catalog Scanner & Classification (`RomCatalogScanner`)

`RomCatalogScanner` is responsible for scanning the configured root directory `ALLOWED_JAIL_ROOT`, identifying games, grouping complementary files, and generating an organized view of the library.

### Two-Pass Scanner Algorithm

The scanner ignores hidden files (starting with `.`), temporary `.part` files, and known system folders (`IGNORED_SYSTEM_FOLDERS`). Scanning operates as follows:

1. **Pass 1 (Game Folder Identification)**:
   * Traverses the entire directory tree via `walkTopDown()`.
   * For each supported file, checks if the filename or extension maps to a known platform (`CONSOLE_BY_EXTENSION` or `KNOWN_CONSOLE_MAP`).
   * When an identifiable game file is found in a specific subfolder (other than the platform folder itself), the scanner registers that folder in the game directory map (`gameFolderMap`).

2. **Pass 2 (Ancestor Roll-Up & Association)**:
   * Re-traverses located files.
   * For each file, navigates upward through the directory hierarchy until an ancestor registered in `gameFolderMap` is found.
   * If an ancestor is found, all files in the subfolder (base games, updates, DLCs, save files) are grouped under the same game entry (`GameEntry`), automatically rolling up complex multi-file structures (such as PlayStation `.bin`/`.cue` tracks or folders containing multiple packages).

### Classification by `contentType` and Display Priority

Every file found in the catalog is categorized into one of 4 content types:
* `SAVE`: Files with save extensions (`.sav`, `.srm`, `.mcr`, `.dsv`, `.sra`, `.eep`, `.fla`, `.mpk`, `.state`) or containing `"save"` in their name or path.
* `DLC`: Files containing `"dlc"` in their name.
* `UPDATE`: Files containing `"update"`, `"[upd]"`, `"upd "`, or matching the version regex `[vN]` (where N > 0).
* `GAME`: Default fallback for base ROM/game files.

Internal sorting within the same catalog strictly follows display priority:
`GAME` (0) > `UPDATE` (1) > `DLC` (2) > `SAVE` (3).

### System Folder Filtering & Excluded Items

* **Ignored System Folders** (`IGNORED_SYSTEM_FOLDERS`): `sdmc`, `nand`, `sysdata`, `bios`, `textures`, `texture_packs`, `shaders`, `cheats`, `states`, `savestates`, `cache`, `config`, `logs`, `mods`, `dumps`, `load`, `android`.
* **Exclusion Blacklists**: Files and platforms present in `hiddenConsoles` and `hiddenGames` sets configured in DataStore are omitted from API responses and the user interface.

---

## API Specification (HTTP Endpoints)

All JSON responses use UTF-8 encoding.

### 1. Get Server Status
* **Method**: `GET`
* **Path**: `/api/status`
* **Authentication**: Requires PIN (if configured)
* **Success Response (`200 OK`)**:
```json
{
  "isRunning": true,
  "ipAddress": "192.168.1.150",
  "port": 8080,
  "pin": "1234",
  "activeTransfers": 0,
  "totalRoms": 142
}
```

### 2. List ROM Files (Flat List)
* **Method**: `GET`
* **Path**: `/api/roms`
* **Authentication**: Requires PIN (if configured)
* **Success Response (`200 OK`)**:
```json
[
  {
    "id": "5d41402abc4b2a76b9719d911017c592",
    "name": "Super Mario World.sfc",
    "console": "SNES",
    "extension": "sfc",
    "sizeBytes": 524288,
    "lastModified": 1700000000000,
    "relativePath": "SNES/Super Mario World.sfc",
    "folder": "",
    "contentType": "GAME"
  }
]
```

### 3. Get Structured Library (Grouped by Consoles and Games)
* **Method**: `GET`
* **Path**: `/api/library`
* **Authentication**: Requires PIN (if configured)
* **Success Response (`200 OK`)**:
```json
[
  {
    "console": "SNES",
    "games": [
      {
        "gameName": "Super Mario World",
        "console": "SNES",
        "folderPath": "",
        "totalSizeBytes": 524288,
        "baseFiles": [
          {
            "id": "5d41402abc4b2a76b9719d911017c592",
            "name": "Super Mario World.sfc",
            "console": "SNES",
            "extension": "sfc",
            "sizeBytes": 524288,
            "lastModified": 1700000000000,
            "relativePath": "SNES/Super Mario World.sfc",
            "folder": "",
            "contentType": "GAME"
          }
        ],
        "updates": [],
        "dlcs": [],
        "saves": []
      }
    ]
  }
]
```

### 4. File Download / Streaming
* **Method**: `GET`
* **Path**: `/download/{relativePath...}`
* **Path Parameters**: `relativePath` - Relative file path inside the configured `ALLOWED_JAIL_ROOT` path jail.
* **Supported Headers**: `Range: bytes=start-end` (optional, for partial content streaming).
* **Responses**:
  * `200 OK` or `206 Partial Content` with binary stream.
  * `403 Forbidden` if the path violates `SafePathResolver` rules.
  * `404 Not Found` if the file does not exist.

### 5. File Upload
* **Method**: `POST`
* **Path**: `/upload/{relativePath...}`
* **Path Parameters**: `relativePath` - Relative destination path inside the configured `ALLOWED_JAIL_ROOT` path jail.
* **Request Body**: Binary octet stream (`application/octet-stream` or similar).
* **Success Response (`200 OK`)**:
```json
{
  "status": "success",
  "file": "Subtitle.srt",
  "size": 1048576
}
```
* **Errors**:
  * `403 Forbidden` if the destination path violates jail safety.
  * `500 Internal Server Error` if writing or moving the temporary file fails.

### 6. Delete File or Directory
* **Method**: `DELETE`
* **Path**: `/api/file/{relativePath...}`
* **Path Parameters**: `relativePath` - Relative path of the file or directory to remove.
* **Behavior**: If the target is a directory, performs recursive deletion (`deleteRecursively()`). After deletion, automatically cleans empty parent directories up to the jail root.
* **Success Response (`200 OK`)**:
```json
{
  "status": "deleted",
  "file": "Super Mario World.sfc"
}
```
* **Errors**:
  * `403 Forbidden` for invalid paths.
  * `404 Not Found` if item does not exist.
  * `500 Internal Server Error` if file deletion fails at OS level.

---

## User Interface & Management (Jetpack Compose)

The application's graphical user interface is built entirely with Jetpack Compose, designed to provide seamless usability for touchscreen devices as well as handheld consoles with physical d-pad/gamepad controls.

### Dashboard & Operation Mode
* **Server Control Panel**: Displays Ktor server execution status in real time, local IP address for connection, active port, configured PIN, and active transfer count.
* **State Toggle**: Instant toggle button to start or stop the background service.
* **Transfers View**: Dynamic list displaying files currently being uploaded or downloaded, percentage progress, transferred vs total bytes, and real-time speed (automatically formatted in B/s, KB/s, MB/s, or GB/s).

### Navigation & File Explorer
* **2-Level Navigation**: Visual organization split between console/platform overview and tabbed game/file details.
* **Visual Media Support (Coil)**: Integrated Coil library for asynchronous loading and rendering of console icons and game cover art, with native support for PNG and GIF formats and memory caching.
* **File Management & Batch Deletion**: Multi-selection mode support for library items, enabling individual or bulk selection of ROMs and direct deletion via filesystem requests with confirmation dialogs.
