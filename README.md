# Lumia Launcher (v1.0.0)

Native Android Home Launcher built with **Kotlin** and **Jetpack Compose**, bringing the classic **Windows Phone / Nokia Lumia Metro UI** experience with low memory usage and battery-friendly performance.

## Features
- **Metro Start Screen:** 4-column dense tile grid (`Small`, `Medium`, `Wide`) with native 3D press tilt, live tile flips, long-press resize/move/unpin, and accent color themes.
- **All Apps (A–Z):** Alphabetical app list with instant search, Windows Phone alphabet jump grid, and long-press *Pin to Start*.
- **Immersive Status Bar & Nav Bar:** Custom Windows Phone status bar (signal, network, battery, clock) and classic bottom navigation (`←`, `⊞`, `🔍`).
- **Task Switcher & Cache:** Long-press `←` to open the horizontal card switcher with swipe-down to close, launcher icon cache reset, and quick App Info / Storage shortcuts.
- **Lumia Lock Screen (Optional):** Slide-up lock screen with **Auto Sleep (no Always-On-Screen)** to preserve battery when the display turns off.

## Project Structure
```text
.
├── lumia-launcher/          # Android Studio / Gradle project (com.rafi.lumialauncher)
├── scripts/auto-commit.ps1  # Conventional Commits helper script
├── .githooks/commit-msg     # Enforces Conventional Commits (feat:, fix:, docs:, etc.)
└── AGENTS.md                # Workspace conventions & build commands
```

## Build & Install
Run inside `lumia-launcher/` (set `JAVA_HOME` to Android Studio's JBR if needed):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
cd lumia-launcher

# Build Debug APK
.\gradlew.bat assembleDebug

# Build Minified Release APK / Play Store AAB
.\gradlew.bat assembleRelease bundleRelease
```

Install Debug APK via ADB:
```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

See [lumia-launcher/RELEASE_GUIDE.md](lumia-launcher/RELEASE_GUIDE.md) for release signing instructions.
