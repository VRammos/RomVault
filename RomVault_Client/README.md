# RomVault Client 🎮

**RomVault Client** is a native Android application developed in **Kotlin** and **Jetpack Compose**, designed especially for handheld gaming consoles (such as **AYN Thor**, Retroid Pocket, Odin, ANBERNIC) with native support for physical controls (D-pad and Bluetooth gamepads) and landscape screens.

The app automatically connects via local network (**Wi-Fi / Hotspot / USB Tethering**) to the **RomVault** server and performs real-time cross-matching of game libraries in the cloud and on the handheld's storage.

---

## 🌟 Key Features

### 1. 🔍 Automatic Network Discovery (mDNS)
- Instant location of active RomVault servers via `_romvault._tcp` protocol.
- Secure authentication with **PIN** code (`X-Vault-PIN`).

### 2. 📂 2-Level Organized Library
- **Level 1 (Consoles):** Adaptive grid displaying the list of consoles with **PNG/animated GIF** icons (via Coil 2.7.0), game count, and total size.
  - Automatic icons integrated with the public **RetroArch** repository (`retroarch-assets`).
  - Icon customization per console (media picker supporting GIF and PNG).
  - Exact folder configuration per console (e.g., `Emulators/3DS/roms`).
  - Hiding consoles and system folders ("Not a Console").
- **Level 2 (Games):** Grid with detailed view of games for the selected console, divided by sync state (**Cloud**, **Local**, **Synced**).

### 3. 🎯 Batch Selection Mode
- Batch selection for managing large collections (100+ ROMs).
- Adaptable top bar with selection counter and **[Select All / Deselect All]** button.
- Floating bottom bar with batch actions: **Download**, **Backup**, **Archive / Free Space**, **Delete from Server**, and **Hide ("Not a ROM")**.

### 4. ⚡ High-Speed Transfer Engine (`TransferService`)
- Resumable downloads (`HTTP Range`) and **512 KB** buffer for 100+ MB/s speeds.
- Streaming uploads in 256/512 KB chunks with zero RAM overhead.
- **Integrity Lock:** When archiving, local files are only removed after server confirmation and file size validation are 100% successful. Local and remote Save files are never automatically deleted.
- Reverse flow support: **Move to Handheld (Download & Delete from Server)** and **Delete from Server (Keep Handheld only)**.

### 5. 🕹️ Physical Controls Mapping (Gamepad & Touch)
- **A / Enter / D-pad Center:** Open item / Toggle selection.
- **B / Back:** Go back a level or cancel selection mode (`BackHandler`).
- **X / Y / Long Press:** Open contextual mini-menu of the focused card.
- **LB / RB (L1 / R1):** Switch between *Library*, *Queue*, and *Connection* tabs.
- **White Focus Visual Highlight:** Action buttons in modals and dialogs highlight with a white border and clear visual enlargement when focused by the controller.

---

## 🚀 How to Build the Project

1. Open the project in **Android Studio (Ladybug / 2024.2.1+)**.
2. Make sure to use JDK 11 or 17.
3. Sync the project with Gradle.
4. Run in the project terminal:
   ```bash
   ./gradlew assembleDebug
   ```
5. The generated APK will be available at:
   `app/build/outputs/apk/debug/app-debug.apk`

---

## 🛠️ Technologies Used

- **Language:** Kotlin 2.0.21
- **UI Framework:** Jetpack Compose (Material 3) with Compose BOM 2024.10.01
- **Concurrency:** Kotlin Coroutines & Flow (`StateFlow`, `SharedFlow`)
- **Networking & Transfers:** OkHttp 4.12.0
- **Serialization:** `kotlinx.serialization` (JSON)
- **Image & GIF Loading:** Coil Compose 2.7.0 / Coil GIF 2.7.0
- **Service Discovery:** `NsdManager` (mDNS / DNS-SD)
- **Background Service:** Android Foreground Service (`dataSync`), `WakeLock` & `WifiLock`
