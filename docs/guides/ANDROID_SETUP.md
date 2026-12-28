# Android Setup & Build Guide

## Build Prerequisites

- **JDK 17+** (Temurin recommended)
- **Android SDK** (`compileSdk = 35`, `minSdk = 28`, Build-Tools 35.0.0)
- **Gradle 8.11+** (or Android Studio Meerkat / newer to generate wrapper & sync dependencies)
- **Android Platform-Tools (`adb`)**

## Device Preparation

1. Enable **Developer options → USB debugging** on the Android device.
2. Confirm connectivity via `adb devices`.
3. Install your locally built debug/release APK using `adb install -r <apk-path>`.
4. Manually enable **DroidPilot Accessibility Service** inside **Settings → Accessibility**.
5. Keep **Notification Access** disabled unless explicitly required (notifications may contain OTP codes).
6. Review **Security Center** to confirm high-blast tools remain disabled by default.

## Verification Commands (When Android SDK Is Installed)

```powershell
Set-Location android
gradle :privacy-core:test :app:testDebugUnitTest :app:assembleDebug
```
