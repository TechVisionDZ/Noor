# NOOR (نور) — Google Play Release Candidate Status

- **Application Name**: Noor (نور)
- **Package Name**: `dz.techvision.noor`
- **Repository**: TechVisionDZ/Noor
- **Version Name**: `1.5.1`
- **Version Code**: `17`
- **Target SDK**: `37`
- **Min SDK**: `36`
- **Compile SDK**: `37`
- **Current Status**: **NOT READY FOR PRODUCTION RELEASE — PENDING CI-SIGNED AAB VERIFICATION**

This report separates local work from production verification. No production
GitHub Actions run has been executed for this local change set. Therefore the
production signing certificate and Google Play Console state are not verified.

---

## 1. Release Scope

The v1.5.1 change from v1.5.0 is a version update from `1.5.0` (versionCode 16)
to `1.5.1` (versionCode 17). No application UI, dependency, or feature change is
included in that version bump.

The local release infrastructure now includes:

- A single verifier at `tools/release/verify_release.py` for APK and AAB checks.
- Dedicated verifier tests using temporary test-only signing certificates.
- A fail-closed Gradle signing configuration with an explicit
  `-PallowUnsignedRelease=true` opt-in for non-production CI builds.
- A GitHub Actions release workflow that builds signed artifacts with the
  existing secrets, verifies them, creates a draft release, downloads and
  re-verifies the assets, and publishes only after every gate passes.
- Pinned action commits and verified Gradle wrapper and bundletool checksums.
- `release-notes/v1.5.1.md`.
- Removal of the obsolete `noor-update.json` manifest pipeline.

---

## 2. Signing Architecture

GitHub Actions remains the only approved production signing environment. The
workflow uses the existing secrets by name:

- `NOOR_RELEASE_STORE_FILE`
- `NOOR_RELEASE_STORE_PASSWORD`
- `NOOR_RELEASE_KEY_ALIAS`
- `NOOR_RELEASE_KEY_PASSWORD`

No secret value was read, changed, printed, or committed during this work.

Expected production upload/release certificate SHA-256 fingerprint:

`6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`

### Verification status

- **Declared in repository**: yes.
- **Production signing verified**: **NO**. This requires a successful GitHub
  Actions release run using the existing secrets and verification of the actual
  signed APK and AAB certificates.
- **Google Play App Signing certificate verified**: **NO**. That certificate is
  read from Google Play Console and is normally different from the upload
  certificate.
- **Debug certificate accepted as production**: **NO**. The verifier rejects the
  Android debug certificate fingerprint.

---

## 3. Local Verification Results

These results were observed locally for the release infrastructure changes.
They do not replace a GitHub Actions production signing run.

- **Verifier tests**: **PASS**
  - Command: `python -m unittest discover -s tools/release -p "test_verify_release.py" -v`
  - Result: **21 tests passed, 0 failed**.
  - Scope: valid test-only signed APK/AAB, unsigned artifacts, corrupted
    artifacts, wrong fingerprint, missing certificate, multiple signers, wrong
    package name, wrong version name, wrong version code, APK/AAB metadata
    mismatch, missing artifact, missing signing input, invalid keystore,
    corrupted downloaded asset, hash mismatch, debug certificate rejection,
    keystore validation, and CLI machine-readable output.
- **Android unit tests and debug assembly**: **PASS**
  - Command: `./gradlew :app:testDebugUnitTest :app:assembleDebug --console=plain`
  - Result: **BUILD SUCCESSFUL**; **323 tests passed, 0 failed, 0 skipped**.
- **Workflow YAML parsing**: **PASS**
  - Command: PyYAML `safe_load` on `.github/workflows/release.yml` and
    `.github/workflows/ci.yml`.
  - Result: both files parsed; jobs `release` and `ci` found.
- **Release-specific build and CI signing**: **NOT RUN**. No production keystore
  or GitHub Actions run was used locally.

---

## 4. Local Artifact Warning

The local AAB at `app/build/outputs/bundle/release/app-release.aab` is **unsigned**:

- Size: `13,003,060 bytes`
- SHA-256: `f53aecf507839570c74d30083ce6deff0607cd5adcc144032c8820432a3b4b9c`
- Signature: none; `jarsigner` reports an unsigned JAR.

This local file is not a production artifact and must not be uploaded to Google
Play or GitHub Releases.

---

## 5. Google Play Readiness

### Upload key certificate

The upload key signs the AAB before upload. The expected certificate fingerprint
for the existing production release identity is
`6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`. Confirm this
value from the actual CI-signed AAB before uploading.

### App signing certificate

When Play App Signing is enabled, Google Play signs APKs delivered to users with
its app signing certificate. This certificate is shown in Play Console and is
normally different from the upload certificate. Record it separately.

### GitHub APK compatibility

NOOR also distributes APKs from GitHub Releases. If Google Play signs delivered
APKs with a different certificate from the GitHub APK, users cannot update
between the two distribution channels because Android requires a matching
signing certificate for updates. Review this impact before enabling Play App
Signing or changing the production signing identity.

### Remaining steps

1. Commit the local changes after owner review.
2. Run the GitHub Actions release workflow to produce a genuinely signed APK and
   AAB. Verify that the actual signer fingerprint is
   `6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`.
3. Download the published release assets and verify them with
   `tools/release/verify_release.py`.
4. Confirm the Google Play Console upload key certificate, and record the Play
   App Signing certificate.
5. Complete Store Listing, Data Safety, Content Rating, and Privacy Policy items.
6. Upload only the verified CI-signed AAB to an internal test release.

---

## Current Verdict

**NOT READY FOR PRODUCTION RELEASE.** The infrastructure changes are locally
implemented and locally tested, but production signing and Google Play Console
verification remain pending a real GitHub Actions release run.
