# Lumia Launcher (v1.0.0)

Native Android (Kotlin + Jetpack Compose) Windows Phone / Nokia Lumia Home Launcher.

## Structure
- `lumia-launcher/` — Android Studio / Gradle project (`com.rafi.lumialauncher`).
- `.githooks/commit-msg` — Enforces Conventional Commits (`feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, etc.).
- `scripts/auto-commit.ps1` — Quick helper to stage and commit with Conventional Commit formatting.

## Commands
Run inside `lumia-launcher/` (with `JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`):
- `.\gradlew.bat assembleDebug` — Build debug APK
- `.\gradlew.bat assembleRelease` — Build minified R8 release APK
- `.\gradlew.bat bundleRelease` — Build Play Store AAB
