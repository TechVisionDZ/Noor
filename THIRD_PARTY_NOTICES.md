# Third-Party Software and Content Notices

Noor incorporates third-party software libraries, open data sources, and digital content. Their inclusion does not imply ownership by TECH VISION DZ. Below are the notices, attributions, and licensing terms governing these components.

---

## A. Third-Party Software Dependencies

The application is built using the following open-source software libraries and frameworks. Unless otherwise noted, these libraries are licensed under the Apache Software License Version 2.0 (Apache 2.0).

### 1. AndroidX & Jetpack Libraries
- **Components**: Core KTX, Appcompat, Activity Compose, Lifecycle (ViewModel, Runtime, Compose), Navigation Compose, Datastore Preferences, Room (Runtime, KTX, Compiler), WorkManager.
- **Provider**: The Android Open Source Project / Google LLC.
- **License**: Apache 2.0.
- **Reference**: [developer.android.com](https://developer.android.com)

### 2. Jetpack Compose
- **Components**: Compose UI, Tooling, Tooling Preview, Material Icons Extended.
- **Provider**: Google LLC / The Android Open Source Project.
- **License**: Apache 2.0.
- **Reference**: [developer.android.com/jetpack/compose](https://developer.android.com/jetpack/compose)

### 3. Kotlin & Coroutines
- **Components**: Kotlin Standard Library (`org.jetbrains.kotlin`), Kotlinx Coroutines Android.
- **Provider**: JetBrains s.r.o. and Kotlin Foundation.
- **License**: Apache 2.0.
- **Reference**: [kotlinlang.org](https://kotlinlang.org)

### 4. Network & HTTP Clients
- **Components**: Retrofit (`com.squareup.retrofit2:retrofit`, `converter-gson`), OkHttp (`com.squareup.okhttp3:okhttp`, `logging-interceptor`).
- **Provider**: Square, Inc.
- **License**: Apache 2.0.
- **Reference**: [square.github.io/okhttp](https://square.github.io/okhttp) / [square.github.io/retrofit](https://square.github.io/retrofit)

### 5. Media3 / ExoPlayer
- **Components**: androidx.media3 (common, exoplayer, session).
- **Provider**: Google LLC.
- **License**: Apache 2.0.
- **Reference**: [developer.android.com/guide/topics/media/media3](https://developer.android.com/guide/topics/media/media3)

### 6. Image Loading
- **Components**: Coil (`io.coil-kt:coil-compose`).
- **Provider**: Coil Contributors.
- **License**: Apache 2.0.
- **Reference**: [coil-kt.github.io/coil](https://coil-kt.github.io/coil)

### 7. Google Play Services Location
- **Components**: `com.google.android.gms:play-services-location`.
- **Provider**: Google LLC.
- **Terms**: Governed by the Google Play Services Terms of Service and Android SDK Software Development Kit License.

---

## B. Quran Text

- **Dataset / Source**: Tanzil Quran Text (Uthmani v1.1) from [tanzil.net](https://tanzil.net).
- **License**: Creative Commons Attribution 3.0 Unported (CC BY 3.0).
- **Attribution Requirement**: This application includes authentic Uthmani Quran text sourced from Tanzil.net under CC BY 3.0. TECH VISION DZ does not claim ownership of the Tanzil Quran text corpus.

---

## C. Quran Audio

- **Sources**: Streamed on-demand from [EveryAyah](https://everyayah.com) and VerseByVerseQuran.com.
- **Notice**: Audio recitation files are hosted and streamed from public external repositories. Source attribution and linking do not automatically imply redistribution rights or proprietary ownership over the audio recordings by TECH VISION DZ.

---

## D. Athkar Dataset

- **Dataset Location**: `app/src/main/assets/athkar/adhkar.json`
- **Original Source**: [rn0x/Adhkar-json](https://github.com/rn0x/Adhkar-json)
- **Underlying Content**: Based on *Hisn Al-Muslim* (حصن المسلم) by Sa'id bin Wahf Al-Qahtani.
- **Licensing Assessment**: As recorded in [ATHKAR_LICENSING_STATUS.md](ATHKAR_LICENSING_STATUS.md), the original dataset author explicitly declared a public free-use waiver granting unrestricted free use without legal liability. TECH VISION DZ acknowledges this source and does not claim independent ownership over the compilation content.

---

## E. General Notice

All third-party software, libraries, datasets, and content items referenced above remain subject to their respective original licenses, copyright notices, terms of use, and attribution requirements. This document does not modify, supersede, or replace any original license terms governing third-party works.
