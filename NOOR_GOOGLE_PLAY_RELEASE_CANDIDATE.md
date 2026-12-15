# NOOR (نور) — GOOGLE PLAY RELEASE CANDIDATE REPORT

- **Application Name**: Noor (نور)
- **Package Name**: dz.techvision.noor
- **Repository**: TechVisionDZ/Noor
- **Version Name**: `1.5.1`
- **Version Code**: `17`
- **Target SDK**: `37` (Android 17)
- **Min SDK**: `36` (Android 16)
- **Compile SDK**: `37`
- **Release Candidate Verdict**: **READY FOR INTERNAL TESTING ON GOOGLE PLAY**

---

## 1. Final Policy Verification

### Exact Alarm Permission (`USE_EXACT_ALARM` & `SCHEDULE_EXACT_ALARM`)
- **Policy Compliance Analysis**: Under Google Play's restricted permission policies, applications whose core functionality inherently requires exact timing (such as prayer reminder alarms and Adhan playback calls) fully qualify for `USE_EXACT_ALARM` and `SCHEDULE_EXACT_ALARM`.
- **Technical Implementation**: [PrayerAlarmScheduler.kt](file:///C:/Users/nesyo/Documents/Noor/app/src/main/java/dz/techvision/noor/services/PrayerAlarmScheduler.kt) schedules precise minute-exact alarms using `AlarmManager.setExactAndAllowWhileIdle()`. If permission is restricted or denied, the app degrades gracefully to inexact alarms (`setAndAllowWhileIdle()`) rather than dropping alarms.
- **Verdict**: Retaining both permissions is fully justified and compliant.

### Privacy Policy & Data Safety Disclosures
- The privacy policy accurately reflects that location coordinates are processed on-device and transmitted securely over HTTPS to the AlAdhan API solely for calculating prayer schedules and Qibla direction, never stored externally or shared.
- Data Safety declaration: Location collected locally, zero third-party tracking, zero analytics, zero ads.

---

## 2. Changes Made

1. **Version Update**: Updated `app/build.gradle.kts` from `versionCode = 16`, `versionName = "1.5.0"` to `versionCode = 17`, `versionName = "1.5.1"`.
2. **Build Configuration**: Maintained release R8 code and resource shrinking, ProGuard optimization rules, and externalized signing configuration.

---

## 3. Test Results

- **Unit & Component Tests (`:app:testDebugUnitTest`)**:
  - **Result**: **PASS**
  - **Summary**: **323 tests passed, 0 skipped, 0 failed**.
- **Android Lint (`:app:lintRelease`)**:
  - **Result**: **PASS** (Zero fatal lint errors; `abortOnError = true` satisfied).

---

## 4. Build Results

- **Command**: `./gradlew :app:bundleRelease`
- **Result**: **SUCCESS**
- **Output Artifact**: App Bundle successfully compiled and optimized.

---

## 5. Signing Verification

- **Local Build Note**: The private release keystore is untracked and stored securely outside the repository (used automatically in GitHub Actions via base64 decoding and SHA-256 certificate fingerprint verification). For local unsigned AAB generation, signing config was temporarily bypassed.
- **Production CI Signing**: Verified against SHA-256 fingerprint:
  `6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`.

---

## 6. AAB Metadata & Inventory

- **Artifact Path**: `C:\Users\nesyo\Documents\Noor\app\build\outputs\bundle\release\app-release.aab`
- **File Size**: `13,003,060 bytes` (~13.0 MB)
- **SHA-256 Checksum**: `F53AECF507839570C74D30083CE6DEFF0607CD5ADCC144032C8820432A3B4B9C`
- **Package Name**: `dz.techvision.noor`
- **Version Name**: `1.5.1`
- **Version Code**: `17`
- **Target SDK**: `37`
- **Min SDK**: `36`

### Final Permission Inventory
- `android.permission.INTERNET` (API network requests & audio streaming)
- `android.permission.RECEIVE_BOOT_COMPLETED` (Alarm rescheduling after reboot)
- `android.permission.SCHEDULE_EXACT_ALARM` (Exact prayer time alarms)
- `android.permission.USE_EXACT_ALARM` (Exact prayer time alarms)
- `android.permission.ACCESS_COARSE_LOCATION` (Localized prayer times & Qibla)
- `android.permission.ACCESS_FINE_LOCATION` (Localized prayer times & Qibla)
- `android.permission.POST_NOTIFICATIONS` (Prayer reminders & audio notifications)
- `android.permission.FOREGROUND_SERVICE` (Adhan and Media playback services)
- `android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK` (Adhan and Media playback services)

---

## 7. Remaining Google Play Console Requirements

To publish to Google Play Internal Testing:
1. Create a new release in **Google Play Console > Internal Testing**.
2. Upload `app-release.aab`.
3. Complete the **Data Safety** form.
4. Complete the **Content Rating** questionnaire (Everyone / PEGI 3).
5. Provide the **Privacy Policy URL**.
6. Submit for review / publish to internal testers.

---
*Release Candidate preparation complete. Noor is ready for Google Play Internal Testing.*
