# CacheSweep v1.1.0 — Single-Click Android Cache Cleaner

**CacheSweep** is a lightweight, 100% offline native Android app (Kotlin + Jetpack Compose + Material 3) that scans real per-app cache sizes and cleans them with a single click—**no root, no PC, and no ads**.

## What's New in v1.1.0: True Silent Instant Cleaning (Shizuku)

CacheSweep now supports **two cleaning engines** (switchable in **Settings**):
1. **Shizuku Instant Mode (Recommended)** — Uses Android's built-in `pm trim-caches` command through [Shizuku](https://shizuku.rikka.app/download/) (via Wireless Debugging on Android 11+, no root or PC needed). Clears **all apps' caches silently in 1–3 seconds** with **zero Settings screens flashing**, **no Accessibility Service**, and **no Android 13+ Restricted Settings warning**.
   - *Note:* Because `pm trim-caches` is a system-wide command, it trims all apps at once (it does not skip per-app whitelisted apps).
2. **Accessibility Auto-Clean (Fallback)** — Works directly on the phone without Shizuku by opening each app's Storage settings and tapping only **Clear cache**. Respects per-app whitelist and minimum cache threshold.

> **Updating from v1.0.0:** `versionCode` is bumped to `2` (`versionName = 1.1.0`) with the exact same `applicationId` (`com.cachesweep.cleaner`), so installing the new APK updates straight over v1.0.0 without uninstalling or losing your saved settings.

---

## Why Does Android Require Shizuku or Accessibility?

Modern Android (Android 8–16+) blocks ordinary third-party apps from silently deleting other apps' internal cache directories (`DELETE_CACHE_FILES` and `CLEAR_APP_CACHE` are system-only permissions).

CacheSweep solves this cleanly in two steps:
1. **Real cache detection:** Uses Android's `StorageStatsManager` (via `Usage Access`) to read the exact same cache sizes shown in **Settings → Apps → Storage**.
2. **Real single-click cleaning:** When you tap **Clean All Cache**, CacheSweep opens each app's genuine System Settings Storage screen and uses an `AccessibilityService` to tap only **Clear cache**. When finished, it returns straight to CacheSweep and re-scans to confirm the space freed.

---

## Safety & Privacy Guarantees

- **Zero `INTERNET` permission** — 100% offline; no analytics, ads, trackers, or network calls.
- **Strictly scoped Accessibility Service** — Configured in `accessibility_service_config.xml` to receive events **only** from System Settings / OEM app-info packages (never chats, browsers, or banking apps), and stays completely dormant outside an active user-started cleaning session.
- **Zero risk of wiping user data** — Explicitly blocks `"Clear storage"`, `"Clear data"`, `"Manage space"`, `"Manage storage"`, `"Uninstall"`, and `"Force stop"`. On Xiaomi MIUI/HyperOS, the two-step `"Clear data"` sheet trigger is used solely to select `"Clear cache"` and verifies the confirmation dialog mentions cache before confirming.
- **No gesture injection** — `android:canPerformGestures="false"`.
- **Stop anytime** — Tap **Stop** in the ongoing notification, press back into CacheSweep, or turn the screen off to abort immediately.

---

## Features

- **Dashboard:** Animated cache gauge showing total recoverable cache, single-click **Clean All Cache** button, device free space, all-time reclaimed total, internal storage bar, and top 5 cache hogs.
- **Apps & Whitelist:** Searchable, sortable (Largest cache / Name A–Z / Excluded first) list of all apps with filter chips (`All` / `Cleanable` / `Excluded`), per-app Exclude/Whitelist toggle, and quick single-app clean button.
- **Multi-OEM Support:** Automatic detection and manual override for:
  - Google Pixel / Stock AOSP
  - Samsung One UI
  - Xiaomi MIUI / HyperOS *(includes two-step Security Center bottom-sheet handling)*
  - OnePlus OxygenOS
  - OPPO / Realme ColorOS
  - Vivo / iQOO FuntouchOS
  - Nothing OS
  - Motorola
  - Huawei / Honor
- **Configurable Rules:** Minimum cache threshold (`All >0`, `1 MB`, `5 MB`, `10 MB`, `50 MB`), optional system-apps toggle (off by default), and automation speed (`Fast`, `Balanced`, `Safe`).

---

## Option 1: Build the APK automatically with GitHub Actions (No Android Studio needed)

This project includes `.github/workflows/build-apk.yml`, which runs unit tests and builds the APK in the cloud for free.

1. Create a new GitHub repository and push all files in this folder to `main`.
2. Open the **Actions** tab in your GitHub repository.
3. Select **Build Android APK** (it runs automatically on every push to `main`, or click **Run workflow** manually).
4. Once the green checkmark appears, click the workflow run and scroll to **Artifacts**.
5. Download **`CacheSweep-debug-apk`**, unzip it, transfer `app-debug.apk` to your Android phone, and install it.

> **Optional signed Release APK:** Add repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`, then trigger **Run workflow** with `build_release` checked.

---

## Option 2: Build & Run in Android Studio

1. Open this folder in **Android Studio** (supports AGP `8.13.1`, Gradle `8.13`, Kotlin `2.1.20`, compileSdk `36`, JDK `17`).
2. Let Gradle sync (Android Studio automatically downloads Gradle 8.13 using `gradle/wrapper/gradle-wrapper.properties`).
3. Connect an Android smartphone (**Android 8.0 / API 26 or newer**) with USB debugging enabled.
4. Click **Run ▶**.

To run unit tests from a local terminal with Gradle 8.13 installed:
```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
```

---

## First-Time Phone Setup

1. Open **CacheSweep** → tap **Grant** next to **1. Usage Access** → allow CacheSweep.
2. Tap **Enable** next to **2. Auto-Clean Service** → read the safety disclosure → turn on **CacheSweep Auto-Cleaner**.
3. *(Recommended for Samsung / Xiaomi / OnePlus)* Allow unrestricted background running under **Settings → Battery Optimization**.
4. Return to the Dashboard and tap **Clean All Cache**.

### Android 13–16 "Restricted setting" (when installing via APK)

When you sideload an APK outside Google Play, Android initially greys out the Accessibility switch:
1. Open **CacheSweep → Settings → Restricted Settings guide** (or open Android **Settings → Apps → CacheSweep**).
2. Tap the **⋮** menu in the top-right corner → **Allow restricted settings**.
3. Return to **Settings → Accessibility → Installed apps → CacheSweep Auto-Cleaner** and toggle it **ON**.

### Xiaomi MIUI / HyperOS Note

If the **Clear data** button looks greyed out in App Info, grant **Usage Access** to Xiaomi's built-in **Security** app (`System Settings → Privacy / Special permissions → Usage access → Security`).

---

## Project Structure

```text
.
├── .github/workflows/build-apk.yml          # GitHub Actions CI: unit tests + APK artifacts
├── gradle/libs.versions.toml                # Dependency version catalog (AGP 8.13.1, Compose BOM 2025.08.00)
├── gradle/wrapper/gradle-wrapper.properties # Gradle 8.13 configuration
├── build.gradle.kts / settings.gradle.kts   # Root Gradle config
└── app/
    ├── build.gradle.kts                     # Android module config (minSdk 26, targetSdk 36)
    ├── proguard-rules.pro                   # Release shrink/obfuscation keep rules
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/                         # Adaptive icon, notification icon, Accessibility XML, strings, themes
        │   └── java/com/cachesweep/cleaner/
        │       ├── CacheSweepApp.kt
        │       ├── MainActivity.kt
        │       ├── model/Models.kt
        │       ├── data/                    # StorageStatsManager scanner, DataStore prefs, permission helpers
        │       ├── service/                 # OemProfiles, CleaningSessionController, AccessibilityService, notifications
        │       ├── ui/                      # Material 3 theme, Dashboard/Apps/Settings screens, dialogs, ViewModel
        │       └── util/FormatUtils.kt
        └── test/java/com/cachesweep/cleaner/
            ├── OemProfilesTest.kt           # OEM detection & safety-denylist unit tests
            ├── FormatUtilsTest.kt           # Byte/duration formatting tests
            └── CleaningSessionTest.kt       # Queue filtering & whitelist tests
```

---

## Note on Limitations

- **Per-app UI automation** briefly displays each app's System Settings page as it taps *Clear cache* (usually ~1–2 seconds per app). This is unavoidable without root or Shizuku.
- **OEM UI changes / newer OS betas** occasionally rename buttons or alter accessibility trees; if an app times out, CacheSweep skips it automatically and continues the rest of the queue. You can switch the **Automation profile** or choose **Safe** speed in **Settings**.
- **Google Play policy:** This project is built for personal/sideloaded/open-source distribution. Apps using `AccessibilityService` to tap system settings buttons face strict review policies on Google Play.
