#!/usr/bin/env python3
"""Generate the ``noor-update.json`` manifest for a NOOR release.

The manifest is the publishing contract read by the shipped app; the schema and
validation rules are implemented in
``app/src/main/java/dz/techvision/noor/update/ReleaseManifestParser.kt`` and
documented in ``UPDATE_SYSTEM.md``. This script only ever emits a document that
parser accepts:

* ``schemaVersion`` is 1,
* ``latestVersionCode`` is a positive integer taken from the built APK,
* ``0 <= minimumSupportedVersionCode <= latestVersionCode``,
* ``apkAssetName`` is the exact release asset name of the uploaded APK,
* ``apkSha256`` is computed here, from the signed APK that is uploaded,
* ``releaseNotes`` is the complete, unmodified release-notes document.

Nothing is hardcoded: the digest, the size, the version metadata, the notes and
the update policy are all inputs of a concrete build.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import sys

SCHEMA_VERSION = 1
DEFAULT_APK_ASSET_NAME = "app-release.apk"
MAX_APK_BYTES = 300 * 1024 * 1024
HEX64 = re.compile(r"^[0-9a-f]{64}$")
POLICY_KEY = "minimumSupportedVersionCode"


class ManifestError(Exception):
    """A release input that cannot produce a valid manifest."""


def sha256_of(path: str) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def read_release_notes(path: str) -> str:
    if not os.path.isfile(path):
        raise ManifestError(
            f"release notes file not found: {path}\n"
            "Every release must carry its real notes; commit "
            "release-notes/<tag>.md before pushing the tag."
        )
    with open(path, "r", encoding="utf-8") as handle:
        notes = handle.read().strip()
    if not notes:
        raise ManifestError(f"release notes file is empty: {path}")
    return notes


def read_minimum_version_code(path: str | None) -> int:
    """Read the optional per-release update policy.

    Absent policy file means "optional update" (0). The file holds
    ``minimumSupportedVersionCode=<int>`` or a bare integer; blank lines and
    ``#`` comments are ignored. Anything else is an error: a typo must not
    silently downgrade a mandatory release to an optional one.
    """
    if not path or not os.path.isfile(path):
        return 0

    values: list[int] = []
    with open(path, "r", encoding="utf-8") as handle:
        for number, raw in enumerate(handle, start=1):
            line = raw.split("#", 1)[0].strip()
            if not line:
                continue
            if "=" in line:
                key, _, value = line.partition("=")
                if key.strip() != POLICY_KEY:
                    raise ManifestError(
                        f"{path}:{number}: unknown policy key {key.strip()!r} "
                        f"(expected {POLICY_KEY})"
                    )
                line = value.strip()
            if not line.isdigit():
                raise ManifestError(
                    f"{path}:{number}: {POLICY_KEY} must be a non-negative integer, got {line!r}"
                )
            values.append(int(line))

    if not values:
        raise ManifestError(f"{path}: policy file declares no {POLICY_KEY}")
    if len(set(values)) > 1:
        raise ManifestError(f"{path}: conflicting {POLICY_KEY} values {values}")
    return values[0]


def build_manifest(args: argparse.Namespace) -> dict:
    version_name = args.version_name.strip()
    if not version_name:
        raise ManifestError("--version-name must not be empty")

    expected_tag = f"v{version_name}"
    if args.tag.strip() != expected_tag:
        raise ManifestError(
            f"tag {args.tag!r} does not match the built APK version {expected_tag!r}"
        )

    try:
        version_code = int(str(args.version_code).strip())
    except ValueError as error:
        raise ManifestError(f"--version-code is not an integer: {args.version_code!r}") from error
    if version_code <= 0:
        raise ManifestError(f"--version-code must be positive, got {version_code}")

    if not os.path.isfile(args.apk):
        raise ManifestError(f"signed APK not found: {args.apk}")

    apk_asset_name = args.apk_asset_name.strip()
    if not apk_asset_name or "/" in apk_asset_name or not apk_asset_name.endswith(".apk"):
        raise ManifestError(
            f"--apk-asset-name must be the plain release asset name of the APK, got {apk_asset_name!r}"
        )

    apk_size = os.path.getsize(args.apk)
    if apk_size <= 0:
        raise ManifestError(f"signed APK is empty: {args.apk}")
    if apk_size > MAX_APK_BYTES:
        raise ManifestError(
            f"signed APK is {apk_size} bytes, above the {MAX_APK_BYTES} byte ceiling the app accepts"
        )

    apk_sha256 = sha256_of(args.apk)
    if not HEX64.match(apk_sha256):
        raise ManifestError(f"unexpected SHA-256 of {args.apk}: {apk_sha256}")

    notes = read_release_notes(args.notes_file)

    minimum_version_code = read_minimum_version_code(args.policy_file)
    if minimum_version_code > version_code:
        raise ManifestError(
            f"{POLICY_KEY}={minimum_version_code} is above the release versionCode "
            f"{version_code}; the app rejects such a manifest"
        )

    release_url = (
        args.release_url.strip()
        if args.release_url
        else f"https://github.com/{args.repository.strip()}/releases/tag/{args.tag.strip()}"
    )
    if not release_url.startswith("https://"):
        raise ManifestError(f"--release-url must be an https URL, got {release_url!r}")

    return {
        "schemaVersion": SCHEMA_VERSION,
        "latestVersionName": version_name,
        "latestVersionCode": version_code,
        "minimumSupportedVersionCode": minimum_version_code,
        "releaseTitle": args.release_title.strip(),
        "releaseNotes": notes,
        "apkAssetName": apk_asset_name,
        "apkSha256": apk_sha256,
        "apkSizeBytes": apk_size,
        "releaseUrl": release_url,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--apk", required=True, help="path to the signed, verified release APK")
    parser.add_argument("--tag", required=True, help="git tag being released, e.g. v1.4.0")
    parser.add_argument("--version-name", required=True, help="versionName read from the built APK")
    parser.add_argument("--version-code", required=True, help="versionCode read from the built APK")
    parser.add_argument("--notes-file", required=True, help="release-notes/<tag>.md")
    parser.add_argument("--policy-file", default=None, help="optional release-notes/<tag>.policy")
    parser.add_argument("--apk-asset-name", default=DEFAULT_APK_ASSET_NAME)
    parser.add_argument("--repository", required=True, help="owner/repo, e.g. TechVisionDZ/Noor")
    parser.add_argument("--release-title", default="", help="release title; empty means v<versionName>")
    parser.add_argument("--release-url", default="", help="override the release URL")
    parser.add_argument("--output", required=True, help="path of the manifest to write")
    parser.add_argument("--github-output", default=None, help="append step outputs to this file")
    args = parser.parse_args(argv)

    if not args.release_title:
        args.release_title = f"NOOR {args.version_name}"

    try:
        manifest = build_manifest(args)
    except ManifestError as error:
        print(f"Error: {error}", file=sys.stderr)
        return 1

    with open(args.output, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(manifest, handle, ensure_ascii=False, indent=2)
        handle.write("\n")

    print(f"Wrote {args.output}")
    print(f"  version:   {manifest['latestVersionName']} (versionCode {manifest['latestVersionCode']})")
    print(f"  minimum:   {manifest['minimumSupportedVersionCode']}")
    print(f"  apk asset: {manifest['apkAssetName']} ({manifest['apkSizeBytes']} bytes)")
    print(f"  sha256:    {manifest['apkSha256']}")
    print(f"  notes:     {len(manifest['releaseNotes'])} characters")

    if args.github_output:
        with open(args.github_output, "a", encoding="utf-8", newline="\n") as handle:
            handle.write(f"path={args.output}\n")
            handle.write(f"minimum-version-code={manifest['minimumSupportedVersionCode']}\n")
            handle.write(f"sha256={manifest['apkSha256']}\n")

    return 0


if __name__ == "__main__":
    sys.exit(main())
