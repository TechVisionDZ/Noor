# Release Guide

## Signing Architecture

GitHub Actions is the only approved production signing environment for NOOR.
Production APK and AAB signing happens only inside `.github/workflows/release.yml`
with the existing GitHub Actions Secrets. Local production signing is not
required and must not be used for release artifacts.

The workflow uses these four existing secrets. Names are listed here; values are
never committed, printed, or uploaded:

| Secret | Purpose |
| --- | --- |
| `NOOR_RELEASE_STORE_FILE` | Base64-encoded release keystore. |
| `NOOR_RELEASE_STORE_PASSWORD` | Keystore password. |
| `NOOR_RELEASE_KEY_ALIAS` | Key alias in the keystore. |
| `NOOR_RELEASE_KEY_PASSWORD` | Key password for that alias. |

`GITHUB_TOKEN` is provided by GitHub Actions to create and publish the release.
No other signing credential is used.

### How GitHub Actions handles the keystore

The release workflow does these steps:

1. Checks that all four secret values are present and non-empty.
2. Uses `set -euo pipefail` and `umask 077`.
3. Decodes `NOOR_RELEASE_STORE_FILE` from Base64 into a temporary file under
   `$RUNNER_TEMP`.
4. Sets mode `600` on the temporary keystore.
5. Validates the keystore, key alias, and key password with `keytool` through
   `tools/release/verify_release.py validate-keystore`.
6. Removes the temporary keystore with an `EXIT` trap.
7. Builds the signed APK and AAB with Gradle.

The workflow never prints a password or private key. The temporary keystore is
deleted when the build step ends.

## Local Builds

Production release tasks fail closed. An `assembleRelease` or `bundleRelease`
build must have all four signing inputs, or it must use an explicit unsigned
opt-in for non-production testing:

```bash
# Explicit unsigned CI/testing build only. Never upload these artifacts.
./gradlew -PallowUnsignedRelease=true :app:assembleRelease :app:bundleRelease
```

Without `-PallowUnsignedRelease=true`, a release artifact task fails when
signing inputs are missing. A partial signing configuration always fails.
Unsigned local artifacts must never be uploaded to Google Play or GitHub
Releases and must never be described as production-signed.

`app/build.gradle.kts` still reads signing values from environment variables
first and then from the untracked `local.properties` file for local testing.
A valid local production keystore is not required for repository work or CI.

## Production Signing Certificate Fingerprint

Expected production upload/release certificate SHA-256 fingerprint:

`6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`

This is the expected certificate of the key that signs the APK and AAB in GitHub
Actions before distribution. The release workflow compares the actual signer
certificate of both artifacts against this value and fails on any mismatch.

The value in this document is a requirement, not proof of the secret contents.
The actual production signing identity is confirmed only after a real GitHub
Actions release run creates signed artifacts and the verifier reads their
certificate fingerprints. Until that run passes, production signing is not
verified.

### Upload certificate versus Play App Signing certificate

These are different certificates:

- **Upload certificate**: the certificate for the key in the existing GitHub
  Actions signing secrets. It signs `app-release.aab` before upload to Google
  Play and signs the GitHub Release APK. Its expected SHA-256 fingerprint is
  `6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`.
- **Google Play App Signing certificate**: the certificate Google Play uses to
  sign APKs delivered to users when Play App Signing is enabled. It is managed
  by Google Play and is shown in Play Console. It is normally different from the
  upload certificate. Read its SHA-256 fingerprint from Play Console; do not
  assume it equals the upload certificate fingerprint.
- **Android debug certificate**: the local development certificate. It is not a
  production identity and must never be accepted or registered as a release
  certificate. The verifier rejects the known debug fingerprint.

The expected upload fingerprint belongs in the upload-key certificate details
or upload-key registration for Google Play. Do not enter it as the Play App
Signing certificate unless Google Play confirms that the same key is used for
app signing. Record the Play App Signing certificate fingerprint separately
from Play Console.

### Compatibility with GitHub APK distribution

NOOR also distributes APKs through GitHub Releases. Android accepts an update
only when the new APK has the same package name and is signed with the same
certificate as the installed app.

If Google Play signs delivered APKs with a Play App Signing certificate that
differs from `6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`,
then:

- Users who installed the GitHub APK cannot update from the Google Play version.
- Users who installed the Google Play version cannot update from the GitHub APK.
- Both user groups need a separate installation path with a matching signature.

Do not enable Play App Signing with a different app signing certificate or
change the production signing identity without evaluating existing installations
and future update compatibility. Preserve the existing production signing
identity unless a documented technical decision requires a change.

## Unified Release Verification

`tools/release/verify_release.py` is the single verification implementation for
release artifacts. It uses Android SDK and JDK tools instead of a custom ASN.1
or PKCS#7 parser.

For an APK it checks:

- File exists, is non-empty, and passes ZIP integrity.
- `apksigner verify --verbose --print-certs` passes.
- Exactly one signer exists.
- The signer certificate SHA-256 fingerprint matches the expected fingerprint.
- `aapt dump badging` gives the expected package, versionName, and versionCode.
- The file SHA-256 hash is recorded.

For an AAB it checks:

- File exists, is non-empty, and passes ZIP integrity.
- `bundletool validate` passes.
- `bundletool dump manifest` is parsed as XML and gives the expected package,
  versionName, and versionCode.
- `jarsigner -verify -verbose -certs` reports a valid signed JAR.
- `keytool -printcert -jarfile` gives exactly one signer.
- The signer certificate SHA-256 fingerprint matches the expected fingerprint.
- The file SHA-256 hash is recorded.

It also checks that APK and AAB metadata and signer fingerprints match each
other. Optional `--expected-apk-sha256` and `--expected-aab-sha256` options check
downloaded release assets against the hashes from the pre-upload verification.
The tool fails closed when an artifact, signer, fingerprint, metadata value, or
verification tool is missing or invalid.

### Inspect the actual fingerprint

```bash
apksigner verify --print-certs app-release.apk
keytool -printcert -jarfile app-release.aab
jarsigner -verify -verbose -certs app-release.aab
```

### Verify downloaded GitHub Release assets

Download the APK and AAB from the verified GitHub Release, then run the same
verifier:

```bash
python3 tools/release/verify_release.py verify \
  --apk /path/to/app-release.apk \
  --aab /path/to/app-release.aab \
  --expected-package dz.techvision.noor \
  --expected-version-name 1.5.1 \
  --expected-version-code 17 \
  --expected-tag v1.5.1 \
  --expected-fingerprint 6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d \
  --build-tools-dir "$ANDROID_SDK_ROOT/build-tools/36.0.0" \
  --bundletool-jar /path/to/bundletool-all-1.18.3.jar
```

The bundletool JAR is pinned to version `1.18.3` with SHA-256:

`a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29`

The Gradle wrapper is pinned to Gradle `9.6.0` with SHA-256:

`bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01`

## Verifier Tests

The dedicated verifier tests use temporary test-only keystores and test-only
artifacts. They never use production signing material.

```bash
python3 -m unittest discover -s tools/release -p "test_verify_release.py" -v
```

The tests need the Android build-tools, a JDK, bundletool `1.18.3`, and an
unsigned base AAB at `app/build/outputs/bundle/release/app-release.aab` for
signing test fixtures. Set `BUNDLETOOL_JAR` to a local bundletool JAR to avoid a
download.

## Versioning and Release Notes

`versionCode` and `versionName` are in the `defaultConfig` block of
`app/build.gradle.kts`. Increment `versionCode` for each release. The tag must be
`v<versionName>` (for example `v1.5.1`). The workflow reads both values from
`app/build.gradle.kts` and refuses to continue when the tag does not match
`versionName`.

Each release needs `release-notes/<tag>.md`, for example
`release-notes/v1.5.1.md`. The workflow fails before creating a release when the
note file is missing or empty.

The old in-app GitHub update system, its `noor-update.json` manifest, and the
`UPDATE_SYSTEM.md` contract were removed in v1.5.0. The release workflow
uploads only `app-release.apk` and `app-release.aab`.

## Publishing a New Release

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add or update `release-notes/<tag>.md`.
3. Commit the changes and push the tag, for example `v1.5.1`, from the approved
   release commit.
4. GitHub Actions runs the release workflow. The workflow:
   - validates the tag and checks out that exact tag commit;
   - checks that the tag matches the expected app version;
   - runs `:app:testDebugUnitTest`;
   - downloads and verifies pinned bundletool;
   - checks all required secrets, decodes and validates the keystore, and builds
     the signed APK and AAB;
   - runs `verify_release.py` on the APK and AAB;
   - creates a draft GitHub Release and uploads the APK and AAB;
   - downloads both assets from the draft release;
   - runs the same verifier on the downloaded assets and compares their SHA-256
     hashes with the pre-upload hashes;
   - publishes the release only after every check passes.
5. Verify the published release assets again locally with the command above.
6. Upload only the verified CI-signed AAB from the release to Google Play
   Console. Never upload a local unsigned AAB.

## Google Play Console Steps

1. Open **Google Play Console > your app > Setup > App signing**.
2. Confirm the upload key certificate SHA-256 is
   `6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`
   after the GitHub Actions run produces a signed AAB. If Play Console shows a
   different upload certificate, stop and correct the signing secrets or the
   Play Console upload key registration before uploading.
3. Record the **App signing certificate** SHA-256 shown by Play Console. This is
   the Google-managed Play App Signing certificate. Do not confuse it with the
   upload certificate.
4. Before enabling Play App Signing or changing certificates, review the GitHub
   APK update compatibility notes above.
5. Create an internal test release and upload the verified CI-signed AAB from
   the GitHub Release. Do not upload the local unsigned AAB.
6. Complete Data Safety, Content Rating, and Store Listing items, then test with
   internal testers before production rollout.

## Current v1.5.1 Status

- Locally implemented: unified verifier, verifier tests, fail-closed Gradle
  signing, pinned workflow actions, Gradle wrapper checksum, release notes, and
  updated release documentation.
- Locally tested: verifier tests and Android unit tests. See the current release
  candidate report for the observed results.
- Not yet CI verified: no GitHub Actions release run has produced a signed
  APK/AAB, so the production upload fingerprint is not yet verified.
- Not yet verified in Google Play Console: Play App Signing is not configured or
  checked by this repository.
- The local AAB at `app/build/outputs/bundle/release/app-release.aab` is unsigned
  and must not be uploaded.
