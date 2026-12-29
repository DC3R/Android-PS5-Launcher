# Android PS5 Launcher

An authentic **PlayStation 5 ("Prospero UI") Home Screen Launcher** for Android phones built with **Kotlin** and **Jetpack Compose**. Designed to make navigating your phone feel like using a PS5—whether one-handed in portrait or docked widescreen in landscape with a DualSense / Backbone controller.

## Download & Install on Your Phone

- **ZIP Download (Best for Edge / Custom Tabs — won't stall at 100%)**: [**Download `PS5-Launcher.zip` (v1.2.0 — 1.4 MB)**](https://github.com/DC3R/Android-PS5-Launcher/raw/main/releases/PS5-Launcher.zip) — open in Samsung **My Files → Downloads**, tap **Extract**, then tap **`PS5-Launcher.apk`**.
- **Direct APK Link**: [**Download `PS5-Launcher.apk` (v1.2.0 — 1.4 MB)**](https://github.com/DC3R/Android-PS5-Launcher/raw/main/releases/PS5-Launcher.apk)
- **From the GitHub Mobile App**:
  1. Refresh the repo page and tap **`PS5-Launcher.zip`** link above *(or tap **Browse code** → **`releases`** → **`PS5-Launcher.zip`** → **`⋮`** → **Download**)*.
  2. Open **My Files → Downloads**, extract **`PS5-Launcher.zip`**, and tap **`PS5-Launcher.apk`** → **Install / Update** (enable *Install unknown apps* if prompted).
  3. Open **PS5 Launcher** and tap **Set as Default Home**.

## Highlights

- **In-App GitHub Updater & Update Notifications (New in v1.2.0)**
  - Automatically checks `DC3R/Android-PS5-Launcher` on GitHub for new releases every time you launch (throttled to every 6 hours) and shows a floating **Update Available** banner right on your Home screen plus a glowing cyan dot on the **Settings** icon.
  - Tap the banner (or **Settings → App Updates (GitHub)**) to view release notes, download the new APK with a live progress bar, and launch the Android installer directly.
  - Includes an optional **Private Repo GitHub Token** field in **Settings → App Updates** so updates work seamlessly even while this repository is private.
- **One UI × PlayStation 5 Hybrid Home Layout (Default) + Classic PS5 Mode**
  - **One UI × PS5 Mode**: Samsung One UI 7-inspired frosted **Brief** card with glowing PlayStation orb, dual frosted **Pill Widgets** (PlayStation Blue Control Center/Battery pill + Glowing Quick-Play ring pill), clean **4-column squircle app grids** across swipeable `Home` / `Games` / `Media` pages, One UI page indicator dots (`⌂ • •`), swipe-up App Drawer, and a **4-slot Bottom Favorites Dock** (auto-populated with Messages, Edge/Browser, Phone & Camera, fully customizable via long-press).
  - **Classic PS5 Console Mode**: Switchable anytime in **Settings → Home Layout Style** for the widescreen PS5 horizontal tile ribbon & hero showcase.
- **Adaptive Portrait & Landscape PS5 Layout**
  - **Portrait**: Comfortable thumb-reachable hero action bar, horizontal glowing app carousel, and swipeable PS5 activity cards.
  - **Landscape**: Full widescreen console layout with inline tile titles, bottom-left hero hub, and bottom-right PS5 Quick Switcher & Console Storage cards.
- **Authentic `Games` & `Media` Tabs**
  - Auto-detects games via Android's `ApplicationInfo.CATEGORY_GAME` and gaming/emulator/cloud-streaming heuristics.
  - Manually move any app between **Games** and **Media**, **Keep in Home (Pin)** favorites, or hide unused packages.
  - End-of-row **App Library** tile opens your full collection with `All`, `Games`, `Media & Apps`, `Pinned`, and `Hidden` filters plus `A–Z`, `Recently Used`, and `Most Used` sorting.
- **Dynamic Ambient Wave & Bokeh Backdrop + Custom Hero Art**
  - Extracts vibrant colors from each app's icon to illuminate the dark PS5 void with smooth crossfades, flowing PlayStation light ribbons, and drifting golden/cyan bokeh particles.
  - Set custom widescreen hero background artwork for any app directly from your phone's gallery via the `•••` Options menu or wallpaper icon.
- **PS5 Control Center Dock**
  - Tap the glowing **PS Button** pill at the bottom (or **swipe up** on the home screen, or press the **PS / Mode** button on a controller) to slide up the PS5 Control Center with Quick Switcher, Media Volume + UI SFX/Haptics toggles, Wi-Fi/Bluetooth/Display shortcuts, Aura presets, and Console Storage/RAM telemetry.
- **Procedural Console UI Audio & Tactile Haptics**
  - Zero-latency 16-bit 44.1 kHz procedurally synthesized PS5 navigation glass ticks, fifth-interval tab chimes, and `Aadd9` game-launch chord swells paired with crisp micro-haptics.
- **Full Bluetooth Controller / D-Pad Support**
  - Native support for **DualSense**, **Backbone One**, **Razer Kishi**, **Xbox Wireless Controllers**, and D-pads with PlayStation prompts (`✕` Play/Launch, `□` Options, `△` Search, `○` Back, `L1`/`R1` Switch Tabs, `PS` Control Center).

## Gestures & Controls

| Input | Touch Gesture | Controller / Gamepad |
| --- | --- | --- |
| Scroll App Row | Swipe horizontal carousel | `D-Pad Left / Right` |
| Focus / Launch App | Tap tile to focus, tap again (or tap **Play / Launch**) | `✕` (`BUTTON_A`) |
| Switch `Games` / `Media` | Tap **Games** or **Media** in top bar | `L1` / `R1` |
| App Options (`•••`) | Long-press any app tile or tap `•••` | `□` (`BUTTON_X`) |
| Instant Search | Tap Search icon or **swipe down** on home | `△` (`BUTTON_Y`) |
| PS5 Control Center | Tap bottom **PS Menu** pill or **swipe up** on home | `PS` (`BUTTON_MODE`) / `Options/Start` |

## Building & Installing

### Prerequisites
- JDK 17+
- Android SDK Platform 36 (`compileSdk = 36`, `minSdk = 26`)

### Build Optimized APK & Run Unit Tests
```bash
./gradlew testDebugUnitTest assembleRelease
```

The R8-optimized, ready-to-install APK is generated at:
```text
app/build/outputs/apk/release/app-release.apk
```

### Set as Your Phone's Default Home Launcher
1. Install `app-release.apk` on your Android phone (`adb install app/build/outputs/apk/release/app-release.apk`).
2. Open **PS5 Launcher** and tap the **"Set as Default Home"** console setup card (or go to **PS5 Settings → Default Home Launcher**) and select **PS5 Launcher**.
