# Lumia Launcher — Release Guide

## 1. Create a Release Keystore (one-time)
Run in PowerShell (using Android Studio's bundled `keytool`):
```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkey -v `
  -keystore lumia-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias lumia
```

## 2. Configure `keystore.properties`
Create `C:\Users\Rafi\webcomp\lumia-launcher\keystore.properties` (never commit this file to Git):
```properties
storeFile=lumia-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=lumia
keyPassword=YOUR_KEY_PASSWORD
```

## 3. Build Signed Release APK / Play Store AAB
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleRelease bundleRelease
```
- **Direct APK** (GitHub / sideload): `app/build/outputs/apk/release/app-release.apk`
- **Google Play Bundle**: `app/build/outputs/bundle/release/app-release.aab`

## 4. Google Play Declaration Note
- `QUERY_ALL_PACKAGES` is declared because this app is a **Home Launcher** (`CATEGORY_HOME`), which is an explicitly permitted use case under Google Play's Package Visibility policy.
