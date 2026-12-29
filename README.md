# Android PS5 Launcher

A pure **PlayStation 5-style Android Home Launcher** built with **Kotlin** and **Jetpack Compose**—modeled directly after the silky cosmic blue wave aesthetic, centered zooming app carousel, "Press screen to start" boot screen, and split-pane Settings menu.

## Download & Install on Your Phone

- **ZIP Download (Best for Edge / Custom Tabs — won't stall at 100%)**: [**Download `PS5-Launcher.zip` (v2.0.0 — 1.8 MB)**](https://github.com/DC3R/Android-PS5-Launcher/raw/main/releases/PS5-Launcher.zip) — open in Samsung **My Files → Downloads**, tap **Extract**, then tap **`PS5-Launcher.apk`**.
- **Direct APK Link**: [**Download `PS5-Launcher.apk` (v2.0.0 — 1.8 MB)**](https://github.com/DC3R/Android-PS5-Launcher/raw/main/releases/PS5-Launcher.apk)

## Highlights (v2.0.0 — Pure PS5 Edition)

- **Cosmic PS5 Start Screen**: Glowing cobalt eclipse halo, starry dust field, curved energy wave, and cyan touch ripple unlock transition (toggleable in **Settings → Themes & Customization**).
- **Minimal Top Navigation Bar**: Glowing **PS Crest** (Control Center) + **`Games` | `Media` | `Apps` | `Settings`** with crisp active underline and live network/battery/clock telemetry.
- **Centered Zoom Hero Carousel**: Active app tile zooms large right in the center with a luminous white-cyan outer glow border, neighboring tiles smoothly step down in scale, crisp labels beneath each tile, and centered pagination dots.
- **Silky Blue/Indigo/Violet Wave Backdrop**: Multi-layered flowing PlayStation light ribbons and twinkling starry particles, plus optional custom per-app background art.
- **Two-Column Split-Pane PS5 Settings**: Dark frosted category sidebar on the left with glowing blue selection outline (`Network & Internet`, `Display & Sound`, `Themes & Customization`, `Apps & Notifications`, `App Updates (GitHub)`, `Storage & Security`, `System Info`) and live details pane on the right.
- **In-App GitHub Auto-Updater**: Automatically checks `DC3R/Android-PS5-Launcher` for new releases, shows an **`UPDATE AVAILABLE`** banner on your Home screen and cyan dot on `Settings`, downloads APKs with live progress, and launches the Android installer directly.
- **Custom Launcher Icon**: White ribbon house wrapped in swirling PlayStation blue/cyan light ribbons and golden sparkles.
- **Procedural Console UI Audio, Haptics & Full Controller Support**: Synthesized PS5 glass navigation ticks, tab chimes, and launch chords + DualSense/Backbone/Xbox D-pad controls (`✕` Open/Play, `□` Options, `○` Back, `L1`/`R1` Tabs, `PS` Control Center).

## Building & Running Tests
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```
