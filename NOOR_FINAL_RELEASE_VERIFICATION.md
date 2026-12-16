# NOOR (نور) — FINAL GOOGLE PLAY RELEASE VERIFICATION REPORT
## Phase 2: Evidence-Based Compliance Verification & Release Validation

- **Repository**: TechVisionDZ/Noor
- **Application**: Noor (نور)
- **Package Name**: dz.techvision.noor
- **Version Covered**: v1.5.0 (versionCode 16) — historical record
- **Verification Date**: February 2026 (historical)
- **Document Status**: **HISTORICAL LOCAL COMPLIANCE REPORT — NOT PRODUCTION SIGNING PROOF**

> This document records a historical v1.5.0 local compliance assessment. It
> does not verify GitHub Actions production signing, the production upload
> certificate, a signed v1.5.1 artifact, or Google Play Console configuration.
> Local unsigned AAB files must not be uploaded as production artifacts.

---

## 1. Location Data Flow Verification

### Investigation Findings
1. **Are latitude and longitude sent to AlAdhan?**  
   **YES.** When refreshing prayer times, the repository (`PrayerRepositoryImpl.kt`) calls `PrayerApi.getTimings(...)`, passing `latitude` and `longitude` as query parameters to the public AlAdhan API (`https://api.aladhan.com/timings/{date}`).
2. **Are coordinates included in URLs or request bodies?**  
   **YES.** Included as URL query parameters in the HTTP GET request: `timings/{date}?latitude=...&longitude=...&method=...&school=...`.
3. **Which external servers receive them?**  
   The public AlAdhan API (`api.aladhan.com`). No other external servers or analytics endpoints receive location coordinates.
4. **Are coordinates retained locally?**  
   **YES.** Cached locally in the app-private Room database (`noor.db`), keyed by rounded coordinate hashes (`PrayerCacheKey.kt`) to support offline-first prayer schedule retrieval.
5. **Are coordinates written to logs?**  
   **NO.** `NetworkModule.kt` employs a custom OkHttp logging interceptor (`scrubSensitiveQuery`) that explicitly redacts `latitude` and `longitude` query parameter values as `██` before any log output reaches Logcat.
6. **Are coordinates included in crash reports?**  
   **NO.** No crash reporting SDKs (such as Firebase Crashlytics) or telemetry systems transmit location data.
7. **Does the application offer an offline calculation alternative?**  
   **YES.** Once cached in Room, prayer schedules are fully accessible offline without network requests.
8. **Can users manually select a location?**  
   **YES.** Settings support manual location mode (`LocationMode.MANUAL`) where users can specify manual latitude and longitude.
9. **Does the application transmit location in the background?**  
   **NO.** Location is fetched and transmitted only on-demand when foreground ViewModels or repositories request a schedule refresh.
10. **Are location permissions requested only when needed?**  
    **YES.** Requested on-demand via Android runtime permissions when entering the Prayer or Qibla screens.

### Text Data-Flow Diagram
```
[User / GPS / Fused Location Provider]
       │ (On-demand foreground request)
       ▼
[AndroidLocationRepository]
       │
       ▼
[PrayerViewModel / PrayerRepositoryImpl]
       ├───► [Offline Room Cache (noor.db)] (Cached locally with coordinate hash)
       │
       └───► [AlAdhan API (api.aladhan.com)] via Retrofit / OkHttp
             (URL query params: latitude, longitude, method, school)
             [OkHttp Logging Interceptor] ──► (Redacts lat/lon as ██ in Logcat)
```

---

## 2. Exact Alarm Permission Verification

### Declaration & API Usage
- **Manifest Declarations**: Both `SCHEDULE_EXACT_ALARM` and `USE_EXACT_ALARM` are declared in [AndroidManifest.xml](file:///C:/Users/nesyo/Documents/Noor/app/src/main/AndroidManifest.xml).
- **AlarmManager Usage**: `AlarmManager.setExactAndAllowWhileIdle()` is invoked in [PrayerAlarmScheduler.kt](file:///C:/Users/nesyo/Documents/Noor/app/src/main/java/dz/techvision/noor/services/PrayerAlarmScheduler.kt) to ensure precise minute-exact prayer notifications and Adhan playback.

### Google Play Policy Compliance (`USE_EXACT_ALARM`)
- **Core Functionality Alignment**: Under Google Play policy for restricted permissions, apps whose core purpose relies on exact timing (such as prayer reminder alarms and Adhan calls) are fully justified in using `USE_EXACT_ALARM`. Missing a prayer time due to inexact alarm deferral would violate user expectations and fail the app's core promise.
- **Graceful Degradation**: If exact alarm permissions are denied or unavailable (`canScheduleExactAlarms()`), the scheduler automatically falls back to inexact alarms (`setAndAllowWhileIdle()`), ensuring notifications still trigger rather than failing silently.
- **User Control**: Users can toggle reminders and individual prayer Adhan notifications in Settings.

---

## 3. Android Compatibility and Target SDK

- **minSdk**: `36` (Android 16)
- **targetSdk**: `37` (Android 17 / latest)
- **compileSdk**: `37`
- **AGP**: `9.5.3` | **Kotlin**: `2.2.10` | **Gradle**: `9.6.0`
- **Evaluation**: `minSdk 36` is an intentional architectural decision to leverage cutting-edge Android platform capabilities (Jetpack Compose 1.12.0, Media3 1.11.1, Room 2.8.5, predictive back navigation, and edge-to-edge support) without legacy backward-compatibility overhead.

---

## 4. Automated Test Verification

Execution of unit and test suites via Gradle wrapper:
```bash
./gradlew :app:testDebugUnitTest
```
- **Execution Result**: **PASS**
- **Test Summary**: **323 passed, 0 skipped, 0 failed**.
- **Explanation**: All offline asset validation tests, scheduling logic tests, Quran search tests, and ViewModel unit tests executed successfully with zero failures.

---

## 5. Privacy Policy & Data Safety Consistency

### Google Play Data Safety Declaration Checklist
| Data Type | Collected? | Shared? | Purpose | Processed Locally Only? |
| :--- | :--- | :--- | :--- | :--- |
| **Location** | Yes (Coarse/Precise) | No | Prayer times calculation & Qibla direction | Sent to AlAdhan API on refresh; cached locally |
| **Personal Info** | No | No | N/A | N/A |
| **Financial Info** | No | No | N/A | N/A |
| **App Activity / Analytics** | No | No | N/A | N/A |
| **Device Identifiers** | No | No | N/A | N/A |

- **Privacy Policy Requirements**: The public privacy policy must explicitly disclose that user location coordinates are transmitted securely over HTTPS to the AlAdhan API solely for calculating prayer schedules and are never stored externally, tracked, or shared with third parties.

---

## 6. Remaining Publication Blockers

- **Historical local compliance result**: zero critical policy or data-flow blockers identified for the v1.5.0 review scope.
- Manual Play Console requirements remaining:
  1. Complete Store Listing (graphics, screenshots, descriptions).
  2. Provide valid Privacy Policy URL.
  3. Complete Data Safety form matching the declarations above.
  4. Complete Content Rating questionnaire (Everyone).
  5. Upload the CI-signed AAB produced and verified by the GitHub Actions release workflow. Do not upload a local unsigned AAB.
- Current release signing blockers for v1.5.1:
  1. Run a real GitHub Actions release workflow with the existing secrets.
  2. Verify the actual APK/AAB signer fingerprint against `6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`.
  3. Confirm the Google Play upload certificate and record the separate Play App Signing certificate from Play Console.

---

## 7. Historical Release Verdict

### Historical local compliance assessment only (v1.5.0)

*Disclaimer: This historical local review covers technical compliance and build health for v1.5.0. It is not evidence of production signing, v1.5.1 release readiness, or Google Play approval. See `NOOR_GOOGLE_PLAY_RELEASE_CANDIDATE.md` and `RELEASE.md` for current status and steps.*
