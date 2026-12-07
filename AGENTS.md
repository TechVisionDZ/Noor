# AGENTS.md — AI Coding Assistant Instructions

This document provides operational instructions, project identity, verified technical stack specifications, and strict safety rules for AI coding agents working within the **Noor** Android repository.

---

## 1. Project Identity

- **Project Name**: Noor (نور)
- **Repository**: `TechVisionDZ/Noor`
- **Owner**: Younes Meliani
- **Organization**: TECH VISION DZ
- **Licensing Model**: Proprietary — All Rights Reserved (Copyright © 2026 TECH VISION DZ. All Rights Reserved.)

---

## 2. Verified Technical Stack

Agents must respect and align with the verified project configuration:

- **Language**: Kotlin 2.2.10
- **Build System**: Gradle 9.6.0 with Android Gradle Plugin (AGP) 9.5.3 and Kotlin DSL (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 36`)
- **UI Toolkit**: Jetpack Compose 1.12.0 with the bespoke NOOR design system (`ui/design`) — iOS-inspired glass surfaces, emerald and gold tokens, and a custom icon family
- **Architecture**: MVVM with Repository pattern & Service Locator
- **Persistence**: Room 2.8.5 (offline databases & asset importers) & DataStore Preferences
- **Network**: Retrofit 3.0.0 & OkHttp 4.12.0
- **Audio**: Media3 / ExoPlayer 1.11.1
- **Location**: Google Play Services Fused Location Provider 21.3.0

---

## 3. Agent Safety & Operational Rules

1. **Inspect Before Modifying**: Always inspect the existing codebase and active context using built-in search and read tools before proposing or making changes.
2. **Preserve Working Tree**: Preserve all existing local changes, untracked files, and ephemeral workspace artifacts.
3. **No Destructive Git Commands**: Never execute destructive Git commands (e.g., `git reset --hard`, `git clean`, force-push).
4. **No Unapproved Commits**: Never commit, push, merge, or create branches without explicit owner instruction.
5. **Credential Protection**: Never expose signing credentials (`local.properties`, keystores), API keys, or private configuration.
6. **Dependency & Build Stability**: Do not modify dependencies, version catalogs (`libs.versions.toml`), or Gradle build files unless explicitly instructed.
7. **Architectural Consistency**: Preserve established architectural conventions, MVVM patterns, and the custom NOOR design system in `ui/design`.
8. **Dataset & Content Integrity**: Do not modify Quran text databases, Athkar JSON datasets, or audio asset handling logic without explicit authorization.
9. **Brand & Identity Protection**: Do not alter app icons, logotypes, package names (`dz.techvision.noor`), or application branding without approval.
10. **Third-Party Compliance**: Respect all third-party licenses, copyright notices, and attribution obligations (`THIRD_PARTY_NOTICES.md`, `ATHKAR_LICENSING_STATUS.md`).
