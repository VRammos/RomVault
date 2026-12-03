<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:EA580C,100:FB923C&height=190&section=header&text=RomVault&fontSize=58&fontColor=FFFFFF&fontAlignY=38&desc=Self-Hosted%20ROM%20%2B%20GameSave%20Sync%20Ecosystem&descAlignY=62&descSize=18" width="100%" alt="RomVault Banner" />

<a href="https://github.com/VRammos/RomVault">
  <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=600&size=17&pause=1200&color=FF6B00&center=true&vCenter=true&width=680&lines=AYN+Thor+%E2%86%94+Android+Host+via+mDNS+%26+HTTP;512+KB+Chunked+Streaming+%2B+Atomic+.part+Writes;Hardened+Jail+in+%2Fstorage%2Femulated%2F0%2FROMs" alt="Typing SVG" />
</a>

<br/>

![Kotlin](https://img.shields.io/badge/Kotlin-EA580C?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-F97316?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Ktor CIO](https://img.shields.io/badge/Ktor_Server-FF6B00?style=for-the-badge&logo=ktor&logoColor=white)
![OkHttp](https://img.shields.io/badge/OkHttp-EA580C?style=for-the-badge&logo=square&logoColor=white)
![Android NSD](https://img.shields.io/badge/mDNS_%2F_NSD-F97316?style=for-the-badge&logo=android&logoColor=white)
![Hardened Jail](https://img.shields.io/badge/Path_Jail_Protected-C2410C?style=for-the-badge&logo=shield&logoColor=white)

<br/>

[![Browse Client](https://img.shields.io/badge/%F0%9F%8E%AE_RomVault__Client-FF6B00?style=flat-square)](./RomVault_Client)
[![Browse Server](https://img.shields.io/badge/%F0%9F%97%84%EF%B8%8F_RomVault__Server-EA580C?style=flat-square)](./RomVault_Server)
[![Architecture](https://img.shields.io/badge/%E2%9A%99%EF%B8%8F_Architecture-F97316?style=flat-square)](#-system-architecture)
[![Security](https://img.shields.io/badge/%F0%9F%9B%A1%EF%B8%8F_Hardening-C2410C?style=flat-square)](#-security--hardening)
[![Build](https://img.shields.io/badge/%F0%9F%9A%80_Build_%26_Tests-FF6B00?style=flat-square)](#-building--testing)

</div>

<br/>

A self-hosted **Kotlin** and **Jetpack Compose** ecosystem for managing, backing up, and synchronizing retro ROMs and GameSaves over a local network between an Android gaming handheld (**AYN Thor**) and an Android device acting as a storage server.

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 🟧 System Architecture

This repository is structured as a **monorepo** containing two standalone Android applications that automatically discover each other on the local network via **mDNS / Android NSD** (`_romvault._tcp`) and transfer files over **HTTP** using **512 KB** chunked streaming:

```text
┌─────────────────────────────┐         mDNS (_romvault._tcp)         ┌──────────────────────────────────────┐
│       RomVault_Client       │ ◄───────────────────────────────────► │           RomVault_Server            │
│   (Handheld / AYN Thor)     │                                       │    (Host Android Storage Server)     │
│                             │   HTTP (Ktor / OkHttp + X-Vault-PIN)  │                                      │
│  • LocalRomScanner          │ ◄───────────────────────────────────► │  • KtorRomServer (CIO)               │
│  • TransferService          │   GET /download (HTTP Range)          │  • SafePathResolver (Jail /ROMs)     │
│  • Controller-First UI      │   POST /upload (512 KB + .part)       │  • RomCatalogScanner                 │
│  • States: LOCAL / CLOUD /  │   DELETE /api/file                    │  • RomServerService + Quick Tile     │
│    SYNCED                   │                                       │                                      │
└─────────────────────────────┘                                       └──────────────────────────────────────┘
```

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 🔥 Core Features

### 🟠 Two-Level Unified Library
* **Console & Title Grouping:** Automatically groups **Base**, **Update**, **DLC**, and **Save** files per game and platform while ignoring internal emulator system folders (`sdmc`, `nand`, `bios`, `textures`, `shaders`, `cache`, etc.).
* **Real-Time Sync States ([`RomVault_Client`](./RomVault_Client)):** Cross-references local handheld storage (`LocalRomScanner`) with the remote server catalog (`/api/library`), tagging every title as **`LOCAL_ONLY`**, **`CLOUD_ONLY`**, or **`SYNCED`**.
* **Visual Customization ([`RomVault_Server`](./RomVault_Server)):** Supports custom PNG and animated GIF console icons powered by **Coil** (`ImageDecoderDecoder`), along with a filter to hide non-ROM folders and files.

### 🟠 Bidirectional Archiving & Resilient Transfers
* **Archive (Handheld → Server):** Uploads games from the handheld to the host device using a **512 KB** streaming buffer, verifies exact byte-size integrity upon `200 OK`, and deletes only the local ROM files to reclaim microSD space — always keeping **Saves** intact on the handheld.
* **Move to Handheld (Server → Handheld):** Downloads archived titles back to the handheld and cleans up the server copy after verifying file integrity.
* **Background Transfer Queue:** Powered by Android `ForegroundService` (`TransferService` and `RomServerService`) with atomic `.part` temporary files, `HTTP Range` resume support, 200 ms throttled UI progress updates, asynchronous post-upload library rescans, and **Retry** / **Clear Queue** controls.

### 🟠 Context-Specific Interfaces
* **[`RomVault_Client`](./RomVault_Client):** 100% D-pad and gamepad navigable UI (`FocusableCard`, `GameDetailModal`) with high-visibility focus indicators and multi-select batch actions.
* **[`RomVault_Server`](./RomVault_Server):** Touch-friendly management interface featuring batch operations, an Android Quick Settings tile (`RomServerTileService`), and a live transfer monitor.

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 🛡️ Security & Hardening

Because both apps request `MANAGE_EXTERNAL_STORAGE` to read and write game collections across external storage, the server enforces defense-in-depth with a strict **fail-closed** policy:

1. **Hardened Directory Jail ([`SafePathResolver.kt`](./RomVault_Server/app/src/main/java/com/romvault/app/security/SafePathResolver.kt)):**
   * All file routes (`/download`, `/upload`, `DELETE /api/file`) are routed through a central path resolver that denies any read, write, or delete operation outside `/storage/emulated/0/ROMs`.
   * Uses `java.nio.file.Path.normalize().startsWith(...)` (preventing *Sibling Directory Bypass*), rejects symlinks via `Files.isSymbolicLink` / `toRealPath()`, and blocks `..`, backslashes (`\`), null bytes, and residual URL encoding (`%`).
   * Covered by automated JUnit tests ([`SafePathResolverTest.kt`](./RomVault_Server/app/src/test/java/com/romvault/app/security/SafePathResolverTest.kt) and [`KtorRomServerTest.kt`](./RomVault_Server/app/src/test/java/com/romvault/app/server/KtorRomServerTest.kt)) against classic Path Traversal payloads.
2. **Authentication & Session Controls:**
   * PIN authentication via the `X-Vault-PIN` header (`PinAuthPlugin`).
   * **Rate-Limiting / Lockout:** Automatically locks out a client IP for 5 minutes (`429 Too Many Requests`) after 5 consecutive failed PIN attempts.
   * **Auto-Shutdown:** Automatically stops the Ktor server and foreground service after 30 minutes of inactivity with no active transfers.
3. **Client-Side Path Sanitization ([`TransferService.kt`](./RomVault_Client/app/src/main/java/com/romvault/client/service/TransferService.kt)):**
   * Sanitizes incoming filenames from the server API and enforces directory containment within the user-selected destination folder before writing any bytes to disk.

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## ⚡ Tech Stack

| Layer | [`RomVault_Client`](./RomVault_Client) | [`RomVault_Server`](./RomVault_Server) |
| :--- | :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose, Material 3 | Kotlin, Jetpack Compose, Material 3 |
| **Networking & API** | OkHttp, Kotlinx Serialization | Ktor Server (CIO), ContentNegotiation |
| **Local Discovery** | Android NSD (`NsdManager`) | Android NSD (`NsdBroadcaster`) |
| **Background** | `TransferService` (`ForegroundService`) | `RomServerService` + `TileService` |
| **Media & Icons** | Coil Compose + Coil GIF | Coil Compose + Coil GIF |
| **Testing** | JUnit 4 | JUnit 4 (`SafePathResolverTest`, `KtorRomServerTest`) |

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 📂 Repository Structure

```text
RomVault/
├── RomVault_Client/               # Client app (AYN Thor / Android handhelds)
│   └── app/src/main/java/com/romvault/client/
│       ├── data/                  # Unified models, NSD, OkHttp client, local scanner & prefs
│       ├── service/               # TransferService (download/upload queue & archiving)
│       ├── ui/                    # Compose screens, modals & gamepad-focusable components
│       └── utils/                 # Coil image loader, console icon catalog & storage helpers
│
└── RomVault_Server/               # Server app (Android storage host)
    ├── app/src/main/java/com/romvault/app/
    │   ├── data/                  # Catalog scanner, models & preferences
    │   ├── network/               # NsdBroadcaster & local IP utilities
    │   ├── security/              # SafePathResolver (hard jail in /storage/emulated/0/ROMs)
    │   ├── server/                # KtorRomServer, PinAuthPlugin & StreamingUtils
    │   ├── service/               # RomServerService (auto-shutdown) & RomServerTileService
    │   └── ui/                    # Compose management interface for consoles & ROMs
    └── app/src/test/java/com/romvault/app/
        ├── security/              # Unit tests for Path Traversal & symlink defenses
        └── server/                # Unit tests for Ktor routes & PIN authentication
```

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 🚀 Building & Testing

### Prerequisites
* Android Studio (Ladybug or newer) with **JDK 17**
* Android SDK 34+
* Both devices connected to the same local Wi-Fi network (or via the host phone's Wi-Fi Hotspot)

### Build from Command Line

```bash
# Run security unit tests and build the Server debug APK
cd RomVault_Server

./gradlew testDebugUnitTest assembleDebug

# Build the Client debug APK
cd ../RomVault_Client
./gradlew assembleDebug
```

Generated APKs are placed under `app/build/outputs/apk/debug/` in each module. On first launch, grant **All files access** (`MANAGE_EXTERNAL_STORAGE`) on both devices and disable battery optimizations on the server device to prevent background throttling during large transfers.

---

## 🟠 Quick Start

![LAN Only](https://img.shields.io/badge/Network-Local_Wi--Fi_(LAN)-FF6B00?style=flat-square)
![Android](https://img.shields.io/badge/Platform-Android-FF6B00?style=flat-square)
![Version](https://img.shields.io/badge/Release-v0.8.0-FF6B00?style=flat-square)

### Prerequisites
- Two Android devices connected to the **same local Wi-Fi network** (one acting as your **Storage Server**, one as your **Handheld Client**).
- Both APKs downloaded from the [Releases](https://github.com/VRammos/RomVault/releases) page:
  - `RomVault-Server-v0.8.0.apk` (Storage Host)
  - `RomVault-Client-v0.8.0.apk` (Handheld / Client)

### Expected Folder Structure
Both devices expect a root `/ROMs` directory in internal storage with subfolders per system. RomVault enforces a hardened path jail locked strictly to this directory:

```text
/storage/emulated/0/ROMs/
├── NES/
│   └── HomebrewDemo.nes
├── N64/
│   └── ExampleGame.z64
├── 3DS/
│   └── ExampleTitle.3ds
└── GameSaves/
    └── ... (preserved locally during archiving)
```

### 1. Set Up the Server
1. Install **`RomVault-Server-v0.8.0.apk`** on the Android device hosting your files.
2. Open the app and grant **All files access** (`MANAGE_EXTERNAL_STORAGE`).
3. **Disable battery optimization** for RomVault Server in Android settings so large transfers are not interrupted in the background.
4. Start the server — note the **LAN IP** and **PIN** displayed on screen.

### 2. Set Up the Client
1. Install **`RomVault-Client-v0.8.0.apk`** on your gaming handheld (e.g., AYN Thor).
2. Open the app and grant **All files access** (`MANAGE_EXTERNAL_STORAGE`).
3. Wait a few seconds for automatic discovery via mDNS (`_romvault._tcp`), or enter the Server's **LAN IP** manually.
4. Enter the **PIN** to pair and start browsing or syncing your library with your controller.

---

## 🟠 FAQ

<details>
<summary><b>Why does Google Play Protect warn about an "Unknown App" during installation?</b></summary>
<br>
Because RomVault is distributed directly via GitHub Releases rather than the Google Play Store. The entire codebase is open-source — you can inspect every line of code or compile the APKs yourself from source using Android Studio.
</details>

<details>
<summary><b>The Server isn't showing up automatically on the Client. What should I do?</b></summary>
<br>
Automatic discovery relies on mDNS/NSD (<code>_romvault._tcp</code>). Some routers block multicast traffic or have <b>AP Isolation</b> enabled. Make sure both devices are on the exact same Wi-Fi band/subnet, or simply type the Server's local IP address (e.g., <code>192.168.x.x</code>) manually in the Client.
</details>

<details>
<summary><b>Is the IP address shown in the Server exposed to the internet?</b></summary>
<br>
No. RomVault operates strictly over your private local network (LAN). The displayed IP is only reachable by devices connected to your home Wi-Fi, and all requests require PIN authentication with built-in rate limiting.
</details>

<details>
<summary><b>Will archiving a game to the Server delete my save files?</b></summary>
<br>
No. Bidirectional archiving moves the ROM file off your handheld to free up space while intentionally preserving your local <code>GameSaves</code> intact.
</details>

<details>
<summary><b>Large transfers stop when the Server screen turns off.</b></summary>
<br>
Android's aggressive Doze mode can throttle background network sockets. Set RomVault Server's battery usage to <b>Unrestricted</b> in Android Settings → Apps → RomVault Server → Battery.
</details>

---

## 🟠 Disclaimer

> [!WARNING]
> **RomVault is strictly a self-hosted local file transfer and library management utility.**
> This project does **not** include, distribute, link to, or host any ROMs, BIOS files, or copyrighted software. Users are solely responsible for ensuring they only manage legally obtained personal backups or homebrew titles.

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:EA580C,100:FB923C&height=110&section=footer" width="100%" alt="RomVault Footer" />
