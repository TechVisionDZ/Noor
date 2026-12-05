# NOOR — In-App Update System

NOOR updates itself from **GitHub Releases**. There is no store in the loop and
no credential inside the APK: the app reads the public GitHub REST API, reads a
structured release manifest published with each release, then downloads the APK
from that release and hands it to Android's own installer.

This document is the publishing contract. If a release does not satisfy it, the
app will deliberately **not** offer that release.

---

## 1. How it works

```
UpdateApp screen / app resume
        │
        ▼
UpdateViewModel ──► UpdateManager
                      ├─ GitHubReleaseRepository  → api.github.com/…/releases/latest
                      │                            → noor-update.json asset
                      ├─ UpdatePreferences        → ETag, cached release, confirmed floor
                      ├─ UpdatePolicyManager      → mandatory = installed < minimumSupportedVersionCode
                      ├─ ApkDownloadManager       → HTTPS, resumable, .part file
                      ├─ ApkIntegrityVerifier     → SHA-256, package name, versionCode, signer
                      └─ ApkInstallationManager   → PackageInstaller session (user confirms)
```

| Component | Responsibility |
| --- | --- |
| `GitHubReleaseRepository` | Talks to the GitHub API, downloads and parses the manifest, resolves the APK asset. |
| `ReleaseManifestParser` | Strict validation of the manifest document. |
| `UpdatePreferences` | Persists the ETag, the last successful release and the confirmed minimum supported versionCode. |
| `UpdateManager` | Orchestrates check → policy → download → verify → install → verify-installed. |
| `ApkDownloadManager` | Resumable HTTPS download with progress, size ceiling and SHA-256 check. |
| `ApkIntegrityVerifier` | Checksum, package identity, no-downgrade and signing-identity checks. |
| `ApkInstallationManager` | `PackageInstaller` session, install-unknown-apps permission, confirmation intent. |
| `UpdateInstallReceiver` | Receives the installer result, forwards it to the manager. |
| `UpdateViewModel` | Exposes `StateFlow<UpdateUiState>` and the mandatory gate to Compose. |

Distribution constants live in
`app/src/main/java/dz/techvision/noor/update/UpdateConfig.kt`:

```kotlin
GITHUB_OWNER = "TechVisionDZ"
GITHUB_REPO  = "Noor"
MANIFEST_ASSET_NAME = "noor-update.json"
```

These are the public repository coordinates already documented in the project
README. They contain no secret. **If the distribution repository changes, update
this file and `README.md` together.**

---

## 2. Release manifest (`noor-update.json`)

Every release that should be offered to users must carry an asset named exactly
`noor-update.json`, plus the APK asset it names (`app-release.apk`). The release
workflow writes this manifest automatically from the signed, verified APK — see
[§5](#5-publishing-a-release); nothing in it is typed by hand.

```json
{
  "schemaVersion": 1,
  "latestVersionName": "1.4.0",
  "latestVersionCode": 15,
  "minimumSupportedVersionCode": 15,
  "releaseTitle": "NOOR 1.4.0 — Fluent redesign",
  "publishedAt": "2026-12-04T10:00:00Z",
  "releaseNotes": "## What's new\n- Microsoft Fluent Design 2 interface\n- In-app GitHub updates\n- Share App",
  "apkAssetName": "app-release.apk",
  "apkSha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
  "apkSizeBytes": 18234567,
  "releaseUrl": "https://github.com/TechVisionDZ/Noor/releases/tag/v1.4.0"
}
```

### Field rules

| Field | Required | Rule |
| --- | --- | --- |
| `schemaVersion` | no | Defaults to `1`. A value **greater than 1** is rejected, so an old app never misreads a future document. |
| `latestVersionName` | **yes** | Non-empty. Semantic version for humans (`1.4.0`). |
| `latestVersionCode` | **yes** | Positive integer. This is what decides "is there an update". |
| `minimumSupportedVersionCode` | no | `0` or omitted = optional update. Must be `<= latestVersionCode`. |
| `releaseTitle` | no | Falls back to the GitHub release name. |
| `publishedAt` | no | ISO-8601 instant. Falls back to the GitHub `published_at`. |
| `releaseNotes` | no | Markdown-lite. Falls back to the GitHub release body. Rendered with headings, bullets and paragraphs. |
| `apkAssetName` | **yes** | Exact asset file name of the APK in the same release. The workflow always publishes `app-release.apk`; the app looks the asset up by this exact name. |
| `apkSha256` | **yes** | 64 lowercase hex characters, computed over the APK that is uploaded. |
| `apkSizeBytes` | no | Used for the download size and as a strict size check. Max 300 MB. |
| `releaseUrl` | no | Shown in release metadata. Falls back to the GitHub `html_url`. |

A release whose manifest is missing, malformed, or disagrees with GitHub's own
published APK digest (`assets[].digest`) is reported as *invalid metadata* and is
never offered.

---

## 3. Version codes, not version names

* `versionCode` is authoritative. It is an integer and must increase with every
  published build.
* `versionName` is for humans only (`1.4.0`).
* An update exists when `published.versionCode > installed.versionCode`.
* An update is **mandatory** when
  `minimumSupportedVersionCode > 0 && installed.versionCode < minimumSupportedVersionCode`.

`app/build.gradle.kts` currently declares `versionCode = 15`, `versionName = "1.4.0"`.

---

## 4. Building and signing a release

The APK **must be signed with the same key as the installed app**, otherwise
Android refuses the update and the app's verifier rejects the file before that
point.

The repository already contains the signing setup:

* credentials are read from `NOOR_RELEASE_STORE_FILE`,
  `NOOR_RELEASE_STORE_PASSWORD`, `NOOR_RELEASE_KEY_ALIAS`,
  `NOOR_RELEASE_KEY_PASSWORD` (environment variables or untracked
  `local.properties`); locally `NOOR_RELEASE_STORE_FILE` is a **path** to the
  keystore, while in GitHub Actions the same secret holds the
  **Base64-encoded** keystore, which the workflow decodes to `release.keystore`
  before Gradle runs (see [RELEASE.md](RELEASE.md));
* the production certificate SHA-256 fingerprint is recorded in `RELEASE.md`
  and checked on every release build:
  `6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`.

**Do not generate a new keystore and do not change the signing configuration.**
A new key makes every existing installation unable to update.

```bash
./gradlew :app:assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```

If the four variables are absent the build still succeeds but produces an
**unsigned** APK. An unsigned APK cannot be installed by anyone; it is only
useful for build verification. Check the artifact before publishing:

```bash
# Windows PowerShell
Get-FileHash .\app\build\outputs\apk\release\app-release.apk -Algorithm SHA256

# macOS / Linux
sha256sum app/build/outputs/apk/release/app-release.apk
```

Compare the certificate of the built APK with the recorded fingerprint:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

---

## 5. Publishing a release

Publishing is automated by `.github/workflows/release.yml` on a `v*` tag push.
The release never becomes public until the signed APK and its manifest have both
been verified *as uploaded assets*.

1. **Unit tests** run first (`:app:testDebugUnitTest`). A failing test stops the
   release.
2. **Signed build**: the four `NOOR_RELEASE_*` secrets are validated, the
   Base64 keystore is decoded, and `:app:assembleRelease` produces
   `app-release.apk` (plus the AAB).
3. **Package identity**: `aapt dump badging` yields the package name,
   `versionCode` and `versionName`; the package must be `dz.techvision.noor` and
   the tag must equal `v<versionName>`.
4. **Signing identity**: `apksigner verify --print-certs` must report the
   production certificate SHA-256. An unsigned APK, a foreign key or a
   mismatched tag ends the run here.
5. **SHA-256** is computed from the signed APK, after steps 3 and 4 pass — never
   from an unsigned intermediate, never typed by hand.
6. **Manifest generation**: `tools/release/generate_manifest.py` writes
   `noor-update.json` from those verified values, the release-notes file and the
   policy file.
7. **Draft release**: a GitHub *draft* release is created with the notes as its
   body, and both `app-release.apk` and `noor-update.json` are attached.
8. **Verification of the uploaded assets**: both assets are downloaded back from
   the draft and `tools/release/verify_release.py` re-checks the digest, the
   size, the package, the version metadata, the signing certificate, the notes
   (release body and manifest must match) and the policy ranges.
9. **Publication**: only after every check passes is the draft made public with
   `gh release edit --draft=false --latest`.

A run that fails at any point leaves the release as a **draft**. Drafts are
invisible to `/releases/latest`, and the app's repository reports a draft as
"no release", so a release with missing or invalid update metadata can never be
offered. Re-running the workflow for the same tag reuses the same draft instead
of creating a second release (`concurrency` also keeps two runs of one tag from
overlapping).

### Release inputs

| File | Required | Purpose |
| --- | --- | --- |
| `release-notes/<tag>.md` | **yes** | The release notes. Used verbatim as the GitHub release body **and** as the manifest's `releaseNotes`, so the two cannot disagree. A missing or empty file fails the run. |
| `release-notes/<tag>.policy` | no | `minimumSupportedVersionCode=<n>` for this release. Absent means `0` — an optional update. |

NOOR 1.4.0 ships with `release-notes/v1.4.0.md` and
`release-notes/v1.4.0.policy` (`minimumSupportedVersionCode=15`).

### Doing it by hand

The pipeline is the supported path, but the same sequence can be followed
manually: build and sign, verify the package and certificate, compute the
SHA-256 of the signed APK, write `noor-update.json` with
`tools/release/generate_manifest.py`, attach both assets to a draft release,
verify them, and only then publish.

### Repository visibility

The app reads the public GitHub API without authentication. For a **private**
repository GitHub answers `404` to an unauthenticated client, so the app reports
"no published release" and no update is offered. Private distribution therefore
needs a different channel (for example a signed metadata endpoint on your own
server, or GitHub Releases mirrored to a public repository). Do **not** embed a
personal access token in the APK: an APK can be unpacked, and a leaked token
grants access to the repository.

---

## 6. Mandatory update policy

* The release manifest's `minimumSupportedVersionCode` is the support floor.
* For NOOR 1.4.0 the floor is `15`: every build with a lower `versionCode` must
  update before normal functionality is available. This value lives in
  `release-notes/v1.4.0.policy`, not in the app, so a later release changes the
  policy by publishing a new manifest value.
* The app caches the floor **only after a successful check**, in
  `noor_update_state` (separate from user settings).
* A confirmed floor is honoured offline: if the user's build is below it, the
  full-screen gate is shown even without a network, because the requirement was
  already confirmed. The gate explains that the check is cached.
* A **network failure, GitHub error, rate limit or invalid metadata never creates
  a mandatory update**. Those states are shown as an error with a retry, and the
  cached policy (if any) is used unchanged.
* After installing, the app re-reads `PackageManager` and unlocks only when
  `installed.versionCode >= minimumSupportedVersionCode`. Back, gestures and
  normal navigation cannot dismiss the gate.

Withdrawing a mandatory update is done by publishing a newer manifest with a
lower floor; the next successful check replaces the confirmed value.

---

## 7. Testing

### Optional update

1. Build version `N` and install it (signed with the release key).
2. Publish (or stage) release `N+1` with `"minimumSupportedVersionCode": 0`.
3. Open **Settings → Update App**. Expect:
   * current and new version, release date, size;
   * full release notes;
   * **Download and install**, then Android's confirmation dialog;
   * after installing, the screen shows "You're up to date".

### Mandatory update

1. Install build `N`.
2. Publish release `N+1` with `"minimumSupportedVersionCode": N+1`.
3. Open the app. Expect the full-screen gate, with back disabled.
4. Kill the app, disable networking, reopen: the gate must still be shown
   (cached policy), with the offline explanation.
5. Install the update: the gate disappears after the installed version is
   re-read.

### Integrity

* Corrupt the APK after computing the manifest digest: the app must report a
  checksum failure and delete the file.
* Sign the APK with a different key: the app must report a signature mismatch
  and never start installation.
* Publish an APK whose `versionCode` is lower than the installed build: the
  verifier reports a downgrade.

### Local staging without publishing

`UpdateConfig` is compiled in. To stage a test release, temporarily point
`GITHUB_OWNER` / `GITHUB_REPO` at a test repository, build a debug APK, publish a
draft test release there, and revert the constants before shipping. A debug build
uses the debug signing key, so the signature check compares against the debug
certificate — which is correct behaviour for that build, but the update is then
only installable over another debug build.

---

## 8. What the app never does

* It never installs silently. Android always asks the user, and the app only
  reports success after re-reading the installed version.
* It never trusts a URL merely because it points at GitHub: the APK must match
  the manifest digest, the package name, the version rules and the installed
  signing certificate.
* It never stores or transmits GitHub credentials.
* It never blocks the UI on a network failure and never converts a failure into
  a mandatory update.
