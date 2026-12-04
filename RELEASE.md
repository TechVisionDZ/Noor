# Release Guide

## Building

```bash
./gradlew :app:assembleRelease   # APK (app-release.apk)
./gradlew :app:bundleRelease     # AAB for distribution
```

Both apply R8 with code shrinking and resource shrinking. Lint is a hard gate (`abortOnError = true`).

## Signing

No keystore, key password, or store password is committed to this repository. Supply the four values below, either as environment variables or in the untracked `local.properties` at the repository root:

| Name | Meaning |
| --- | --- |
| `NOOR_RELEASE_STORE_FILE` | **Locally:** path to the keystore file (absolute, or relative to the repository root). **In GitHub Actions:** the *same name* is a repository secret holding the **Base64-encoded keystore**, not a filesystem path. |
| `NOOR_RELEASE_STORE_PASSWORD` | Keystore password. |
| `NOOR_RELEASE_KEY_ALIAS` | Key alias inside the keystore. |
| `NOOR_RELEASE_KEY_PASSWORD` | Key password for that alias. |

The signing block in `app/build.gradle.kts` is unchanged: it reads
`NOOR_RELEASE_STORE_FILE` as a path and fails the build when only some of the
four values are present.

### How GitHub Actions decodes the keystore

The workflow never stores a keystore file; it writes one into the runner's
ephemeral workspace and deletes it with the runner:

```bash
# NOOR_RELEASE_STORE_FILE holds Base64 of the .jks file
echo "$NOOR_RELEASE_STORE_FILE" | base64 -d > release.keystore
export NOOR_RELEASE_STORE_FILE="$(pwd)/release.keystore"
./gradlew :app:assembleRelease :app:bundleRelease
```

To produce that secret value once, from the machine that holds the original
keystore (Git Bash):

```bash
base64 -w0 noor-release.jks          # paste the output as the secret value
# macOS: base64 -i noor-release.jks | tr -d '\n'
```

The secret is written verbatim as the value of `NOOR_RELEASE_STORE_FILE`; the
workflow decodes it again, so do not wrap it in quotes. The value is never
printed, committed or uploaded — the ephemeral `release.keystore` lives only in
the runner's workspace.

## Production Signing Certificate Fingerprint

The production signing certificate SHA-256 fingerprint is:
`6c4e68e4f8a1bc982a09611886f0eda25893642e24f14fa77642ea1a6b3ef83d`

`release.yml` verifies it on every release build with
`apksigner verify --print-certs` and fails the run on any other certificate. The
identity must never change: a different key makes every existing installation
unable to update.

## Required GitHub Secrets

| Secret | Contents |
| --- | --- |
| `NOOR_RELEASE_STORE_FILE` | Base64-encoded keystore. |
| `NOOR_RELEASE_STORE_PASSWORD` | Keystore password. |
| `NOOR_RELEASE_KEY_ALIAS` | Key alias. |
| `NOOR_RELEASE_KEY_PASSWORD` | Key password. |

`GITHUB_TOKEN` is provided by Actions; no other credential is used.

## Versioning

`versionCode` and `versionName` live in the `defaultConfig` block of `app/build.gradle.kts`. Increment `versionCode` monotonically for every release. The tag must be `v<versionName>` (for example `v1.4.0`); the workflow refuses to publish a build whose APK version does not match its tag.

## Application Updates

NOOR updates itself from **GitHub Releases** using the public GitHub API. Each
published release carries the signed APK (`app-release.apk`) plus a structured
manifest (`noor-update.json`) that declares the version code, the minimum
supported version code, the release notes and the APK's SHA-256 digest.

Users open **Settings → Update App**; the app checks the manifest, compares
integer version codes, verifies the downloaded APK and hands it to Android's own
installer. Mandatory updates are enforced when the manifest's
`minimumSupportedVersionCode` is above the installed build.

The complete publishing contract, manifest schema, mandatory policy and test
procedure are in **[UPDATE_SYSTEM.md](UPDATE_SYSTEM.md)**. Read it before
publishing: a release without a valid manifest is intentionally not offered to
users.

## Publishing a New Release

Publishing is automated. Push a tag and the workflow does the rest.

1. Increment `versionCode` and update `versionName` in `app/build.gradle.kts`.
2. Commit `release-notes/<tag>.md` — the real release notes for this version.
   They become both the GitHub release body and the manifest's `releaseNotes`.
3. Optionally commit `release-notes/<tag>.policy` with
   `minimumSupportedVersionCode=<n>` to make the update mandatory below that
   build. Without the file the update is optional (`0`).
4. Commit and push to `main`, then push the tag
   (`git tag v1.4.0 && git push origin v1.4.0`).
5. `.github/workflows/release.yml` then, in order: runs the unit tests, decodes
   the keystore and builds the signed APK, verifies package identity and the
   signing certificate, extracts `versionCode`/`versionName`, computes the
   SHA-256 of the signed APK, generates `noor-update.json`, creates a **draft**
   release, uploads `app-release.apk` and `noor-update.json`, downloads both back
   and verifies them, and finally publishes the release (latest, not
   pre-release).
6. Install the previous build on a device signed with the same key and verify
   the update flow end to end.

Until the final step the release is a draft, so a failed or interrupted run
never exposes a public release with missing or invalid metadata; the app also
treats a draft as "no release". Re-running the workflow for the same tag reuses
that draft rather than creating a second release.

Local tools that the workflow also uses, so both paths behave identically:

```bash
python3 tools/release/generate_manifest.py --help
python3 tools/release/verify_release.py --help
```

Never publish a release whose APK was signed with a different key: no existing
installation can update to it, and NOOR's verifier rejects it.
