# NOOR (نور) — Islamic Prayer Companion

<p align="center">
  <a href="https://github.com/TechVisionDZ/Noor/releases/latest"><img src="https://img.shields.io/badge/Release-v1.4.0-emerald.svg" alt="Latest Stable Release"></a>
  <a href="https://github.com/TechVisionDZ/Noor/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-All%20Rights%20Reserved-blue.svg" alt="License"></a>
  <a href="https://developer.android.com/about/versions/16"><img src="https://img.shields.io/badge/Min%20SDK-36%20(Android%2016)-green.svg" alt="Min SDK"></a>
  <a href="https://developer.android.com/about/versions"><img src="https://img.shields.io/badge/Target%20SDK-37-brightgreen.svg" alt="Target SDK"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.2.10-purple.svg" alt="Kotlin"></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-Fluent%202-blueviolet.svg" alt="Jetpack Compose"></a>
</p>

---

## About Noor

**Noor** (نور) is a quiet, privacy-focused Android Islamic prayer companion application designed to enrich daily spiritual practice. Built entirely with modern native Android technologies—including Jetpack Compose, a bespoke Microsoft Fluent Design 2 interface, and Kotlin coroutines—Noor brings together accurate prayer times, Qibla direction, offline Quran reading and audio recitation, daily Athkar, and a digital Tasbih counter into a seamless, elegant user experience.

---

## Features

### 🕌 Prayer Times & Daily Schedule
- **Automated Location Detection**: Seamlessly retrieves precise geographic coordinates using Google Play Services Fused Location Provider with fallback caching.
- **Offline Cache**: Caches prayer schedules securely in a local Room database (`noor.db`), ensuring uninterrupted access even without internet connectivity.
- **Countdown & Next Prayer**: Dynamic countdown timer highlighting the time remaining until the next prayer.

### 🔔 Adhan & Notification System
- **Individual Prayer Settings**: Configure notification preferences and Adhan audio playback independently for each prayer (Fajr, Dhuhr, Asr, Maghrib, Isha).
- **Background Alarm Scheduling**: Powered by `AlarmManager` exact alarms (`SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`) ensuring timely alerts at the exact minute.
- **Robust Reliability**: Automatic rescheduling after device reboots, time changes, timezone updates, or application upgrades via `BootReceiver`.
- **Foreground Adhan Playback**: Dedicated `AdhanPlaybackService` running as a foreground service with `mediaPlayback` type to guarantee uninterrupted recitation of the Adhan audio.

### 📖 Quran Reading & Audio
- **Offline Uthmani Text**: Complete offline access to the authenticated Tanzil Uthmani Quran text stored in an optimized SQLite/Room database.
- **Advanced Search & Bookmarks**: Fast FTS4 prefix search across surahs and ayahs, bookmarking, and reading progress tracking.
- **Recitation Streaming**: Verse-by-verse recitation streaming from reputable reciters (EveryAyah catalog) with Media3 ExoPlayer integration, lockscreen transport controls, and notification session management.

### 🧭 Qibla & Practice Tools
- **Qibla Compass**: Accurate direction finder combining sensor fusion (heading calculations) with geographic bearing math.
- **Athkar (Adhkar)**: Bundled offline corpus based on *Hisn Al-Muslim* (حصن المسلم) categorized into morning, evening, and daily supplications with interactive repetition tracking.
- **Tasbih Counter**: Digital dhikr counter supporting customizable session targets and persistent history.

### ⚙️ Localization & Customization
- **Multi-Language Support**: Full native support for Arabic, English, French and Russian interfaces (`locales_config.xml`).
- **Theme Modes**: Seamless switching between Light, Dark, and System theme preferences, each with independently tuned Fluent colour tokens.

### 🔄 In-App Updates (GitHub Releases)
- **Update App**: A dedicated Settings entry surfaces the installed version and any published release, with full release notes, download size and a secure one-tap update.
- **Verified installs**: SHA-256, package identity, no-downgrade and signing-certificate checks run before Android's own installer is invoked.
- **Mandatory updates**: A release manifest can declare a minimum supported version code; older builds get a non-dismissible update gate that cannot be bypassed with Back or navigation.
- **Offline-safe policy**: A failed network check never creates a mandatory update, and a previously confirmed requirement survives restarts without locking a user out after they have updated.

### 📤 Share App
- **Native share sheet**: A single Settings action shares NOOR — name, description and the official download link — through WhatsApp, Telegram, email, Messages and any other installed target.

---

## Adhan System Architecture

Noor’s notification and Adhan system is engineered for absolute reliability on modern Android versions (API 36 to 37):

1. **Alarm Scheduling (`PrayerAlarmScheduler`)**:
   - Calculates exact alarm trigger timestamps for each prayer time.
   - Utilizes `AlarmManager.setExactAndAllowWhileIdle()` to guarantee delivery even when the device enters Doze mode.
   - Handles runtime permissions for exact alarms (`SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`).

2. **Broadcast Receivers (`PrayerAlarmReceiver` & `BootReceiver`)**:
   - `PrayerAlarmReceiver` intercepts alarm triggers in the background, generating high-priority notification channels (`NotificationChannels`) and initiating the Adhan playback service.
   - `BootReceiver` listens to `ACTION_BOOT_COMPLETED`, `ACTION_TIMEZONE_CHANGED`, `ACTION_TIME_SET`, `ACTION_DATE_CHANGED`, and `ACTION_MY_PACKAGE_REPLACED` to automatically recalculate and re-register all pending prayer alarms.

3. **Foreground Audio Service (`AdhanPlaybackService`)**:
   - Manages audio playback of the Adhan.
   - Operates as a foreground service with `foregroundServiceType="mediaPlayback"`, complying with Android background execution limits and ensuring playback completes reliably.

---

## Design & Visual Identity

Noor uses a hand-built **Microsoft Fluent Design 2** interface implemented natively in Jetpack Compose — no Material 3 component is used anywhere in the UI. The system lives in `ui/fluent`:
- **Design tokens**: `FluentColors`, `FluentTypography`, `FluentShapes`, `FluentSpacing`, `FluentElevation`, `FluentMotion` and the `FluentTheme` access point.
- **Native components**: `FluentButton`, `FluentCard`, `FluentSurface`, `FluentTextField`, `FluentSwitch`, `FluentSlider`, `FluentTopBar`, `FluentNavigationBar`, `FluentDialog`, `FluentBottomSheet`, empty/loading/error states and more — drawn with Compose foundation primitives, state layers and Fluent motion.
- **Layered neutrals**: A flat canvas, solid content layers, 1dp strokes and shallow depth instead of heavy shadows.
- **Deep teal & warm gold**: The brand palette of the supplied NOOR mark, applied to both light and dark token sets.
- **Motion**: Short, purposeful transitions (120–300 ms) with Fluent easing curves.

---

## Technical Information

- **Application Package**: `dz.techvision.noor`
- **Language**: Kotlin 2.2.10
- **UI Toolkit**: Jetpack Compose 1.12.0 with a custom Fluent Design 2 system (`ui/fluent`)
- **Architecture**: MVVM with Repository pattern & Service Locator
- **Persistence**: Room 2.8.5 (offline databases & asset importers) & DataStore Preferences
- **Network**: Retrofit 3.0.0 & OkHttp 4.12.0 with secure logging and coordinate hashing
- **Audio**: Media3 / ExoPlayer 1.11.1
- **Location**: Google Play Services Fused Location Provider 21.3.0
- **Build System**: Gradle 9.6.0 with Kotlin DSL (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 36`)

---

## Screenshots

*(Reflects actual implemented UI layouts for Home, Prayer Times, Qibla Compass, Quran Reader, Athkar, and Tasbih built natively with Jetpack Compose).*

---

## Installation & Releases

You can download the latest stable release APK directly from GitHub:
👉 **[Latest GitHub Release (v1.4.0)](https://github.com/TechVisionDZ/Noor/releases/latest)**

Installed copies of NOOR can also update themselves: **Settings → Update App**
checks GitHub Releases, verifies the APK and installs it through Android's own
installer. Publishing a release (including the mandatory-update policy) is
documented in **[UPDATE_SYSTEM.md](UPDATE_SYSTEM.md)**.

### APK Sideloading
1. Download the signed `app-release.apk` from the [Releases page](https://github.com/TechVisionDZ/Noor/releases/tag/v1.3.1).
2. Enable "Install from unknown sources" in your Android settings if prompted.
3. Open the APK file to install and launch Noor.

---

## Development & Building

Clone the repository and build using the Gradle wrapper:

```bash
# Clone repository
git clone https://github.com/TechVisionDZ/Noor.git
cd Noor

# Build Debug APK
./gradlew :app:assembleDebug

# Build Release APK / App Bundle
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease

# Run Unit & Instrumentation Tests
./gradlew test
./gradlew connectedAndroidTest
```

---

## Third-Party Content & Attributions

- **Quran Text**: Tanzil Quran Text (Uthmani v1.1) from [tanzil.net](https://tanzil.net) licensed under CC BY 3.0.
- **Quran Audio**: Streamed on-demand from [EveryAyah](https://everyayah.com) and VerseByVerseQuran.com.
- **Athkar Corpus**: Based on *Hisn Al-Muslim* (حصن المسلم) sourced via [rn0x/Adhkar-json](https://github.com/rn0x/Adhkar-json).

---

## License

All rights reserved. This repository does not grant a public source-code modification or redistribution license. See [LICENSE](LICENSE) for details.
