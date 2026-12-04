#!/usr/bin/env python3
"""Verify a draft GitHub release before it is published.

The workflow uploads ``app-release.apk`` and ``noor-update.json`` to a **draft**
release, downloads both assets back, and runs this script. A release is only
made public when every check below passes:

* the release is still a draft and carries the tag being built;
* both assets exist, with the exact names the app resolves;
* the uploaded APK is byte-identical to the built one (size, SHA-256, digest);
* the manifest's digest, size, version name and version code match the APK;
* the APK package identity and signing certificate are the production ones;
* the manifest's ``releaseNotes`` are exactly the uploaded release body and the
  release-notes file, so no placeholder or truncated notes can ship;
* the release URL and the update policy are internally consistent.

Nothing is published by this script; a non-zero exit leaves the release as a
draft, which the app treats as "no release".
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import subprocess
import sys

SCHEMA_VERSION = 1
MAX_APK_BYTES = 300 * 1024 * 1024
HEX64 = re.compile(r"^[0-9a-f]{64}$")


class VerificationError(Exception):
    """A release that must not become public."""


def sha256_of(path: str) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def load_json(path: str, label: str):
    if not os.path.isfile(path):
        raise VerificationError(f"{label} not found: {path}")
    with open(path, "r", encoding="utf-8") as handle:
        try:
            return json.load(handle)
        except ValueError as error:
            raise VerificationError(f"{label} is not valid JSON: {error}") from error


def require(condition: bool, message: str) -> None:
    if not condition:
        raise VerificationError(message)


def check_release(release, args: argparse.Namespace) -> dict[str, dict]:
    require(isinstance(release, dict), "release metadata is not a JSON object")
    require(release.get("tag_name") == args.tag, f"release tag is {release.get('tag_name')!r}, expected {args.tag!r}")
    require(
        release.get("draft") is True,
        f"release {args.tag} is not a draft; refusing to verify a published release",
    )
    require(
        release.get("prerelease") is not True,
        f"release {args.tag} is flagged as a pre-release; a stable release must not be",
    )

    assets = release.get("assets")
    require(isinstance(assets, list), "release assets are missing from the GitHub response")

    by_name: dict[str, dict] = {}
    for asset in assets:
        name = asset.get("name")
        if name in by_name:
            raise VerificationError(f"release carries the asset {name!r} twice")
        by_name[name] = asset

    require(
        args.apk_asset_name in by_name,
        f"release is missing the APK asset {args.apk_asset_name!r}; found {sorted(by_name)}",
    )
    require(
        args.manifest_asset_name in by_name,
        f"release is missing the manifest asset {args.manifest_asset_name!r}; found {sorted(by_name)}",
    )
    return by_name


def check_assets_on_disk(assets: dict[str, dict], args: argparse.Namespace) -> None:
    for path, name in ((args.apk, args.apk_asset_name), (args.manifest, args.manifest_asset_name)):
        require(os.path.isfile(path), f"downloaded asset {name!r} is missing at {path}")
        local_size = os.path.getsize(path)
        remote_size = assets[name].get("size")
        if isinstance(remote_size, int):
            require(
                local_size == remote_size,
                f"asset {name!r} is {local_size} bytes locally but {remote_size} bytes on the release",
            )


def check_manifest(manifest, args: argparse.Namespace) -> None:
    require(isinstance(manifest, dict), "manifest is not a JSON object")

    schema_version = manifest.get("schemaVersion", SCHEMA_VERSION)
    require(
        isinstance(schema_version, int) and schema_version <= SCHEMA_VERSION,
        f"manifest schemaVersion {schema_version!r} is not supported by the app",
    )

    require(
        manifest.get("latestVersionName") == args.version_name,
        f"manifest latestVersionName {manifest.get('latestVersionName')!r} does not match the APK "
        f"version {args.version_name!r}",
    )

    version_code = manifest.get("latestVersionCode")
    require(
        isinstance(version_code, int) and version_code == int(args.version_code),
        f"manifest latestVersionCode {version_code!r} does not match the APK versionCode {args.version_code!r}",
    )

    minimum = manifest.get("minimumSupportedVersionCode", 0)
    require(
        isinstance(minimum, int) and 0 <= minimum <= version_code,
        f"manifest minimumSupportedVersionCode {minimum!r} is out of range for versionCode {version_code}",
    )

    require(
        manifest.get("apkAssetName") == args.apk_asset_name,
        f"manifest apkAssetName {manifest.get('apkAssetName')!r} does not match the uploaded asset "
        f"{args.apk_asset_name!r}",
    )

    sha = manifest.get("apkSha256")
    require(isinstance(sha, str) and HEX64.match(sha), f"manifest apkSha256 {sha!r} is not 64 lowercase hex characters")
    actual_sha = sha256_of(args.apk)
    require(sha == actual_sha, f"manifest apkSha256 {sha} does not match the uploaded APK digest {actual_sha}")

    apk_size = os.path.getsize(args.apk)
    require(1 <= apk_size <= MAX_APK_BYTES, f"uploaded APK is {apk_size} bytes, outside the accepted range")
    if "apkSizeBytes" in manifest:
        require(
            manifest["apkSizeBytes"] == apk_size,
            f"manifest apkSizeBytes {manifest['apkSizeBytes']!r} does not match the uploaded APK ({apk_size} bytes)",
        )

    release_url = manifest.get("releaseUrl", "")
    require(
        isinstance(release_url, str) and release_url.rstrip("/").endswith(f"/releases/tag/{args.tag}"),
        f"manifest releaseUrl {release_url!r} does not point at the {args.tag} release",
    )

    notes = manifest.get("releaseNotes")
    require(isinstance(notes, str) and notes.strip(), "manifest releaseNotes is empty")


def check_notes(manifest: dict, release: dict, args: argparse.Namespace) -> None:
    manifest_notes = manifest["releaseNotes"].strip()

    body = release.get("body")
    require(isinstance(body, str) and body.strip(), "release body is empty")
    require(
        body.strip() == manifest_notes,
        "manifest releaseNotes differ from the published release body",
    )

    if args.notes_file:
        require(os.path.isfile(args.notes_file), f"release notes file not found: {args.notes_file}")
        with open(args.notes_file, "r", encoding="utf-8") as handle:
            file_notes = handle.read().strip()
        require(
            file_notes == manifest_notes,
            f"manifest releaseNotes differ from {args.notes_file}",
        )


def run(command: list[str], label: str) -> str:
    try:
        completed = subprocess.run(command, check=True, capture_output=True)
    except FileNotFoundError as error:
        raise VerificationError(f"{label} not available: {error}") from error
    except subprocess.CalledProcessError as error:
        raw = (error.stderr or b"").decode("utf-8", "replace") + (error.stdout or b"").decode(
            "utf-8", "replace"
        )
        lines = [
            line.strip()
            for line in raw.splitlines()
            if line.strip() and not line.startswith(("WARNING", "Picked up"))
        ]
        detail = "; ".join(lines) or str(error)
        raise VerificationError(f"{label} failed: {detail}") from error
    return completed.stdout.decode("utf-8", "replace")


def check_apk(manifest: dict, args: argparse.Namespace) -> None:
    badging = run([args.aapt, "dump", "badging", args.apk], "aapt dump badging")

    package_match = re.search(r"^package:\s*name='([^']+)'", badging, re.MULTILINE)
    version_name_match = re.search(r"versionName='([^']+)'", badging)
    version_code_match = re.search(r"versionCode='([^']+)'", badging)

    package_name = package_match.group(1) if package_match else ""
    version_name = version_name_match.group(1) if version_name_match else ""
    version_code = version_code_match.group(1) if version_code_match else ""

    require(
        package_name == args.expected_package,
        f"APK package is {package_name!r}, expected {args.expected_package!r}",
    )
    require(
        version_name == args.version_name,
        f"APK versionName is {version_name!r}, expected {args.version_name!r}",
    )
    require(
        version_code == str(args.version_code),
        f"APK versionCode is {version_code!r}, expected {args.version_code!r}",
    )
    require(
        manifest["latestVersionName"] == version_name and manifest["latestVersionCode"] == int(version_code),
        "manifest version metadata does not match the APK",
    )

    certs = run([args.apksigner, "verify", "--print-certs", args.apk], "apksigner verify --print-certs")
    fingerprint_match = re.search(r"SHA-256 digest:\s*([0-9a-fA-F:]+)", certs)
    require(fingerprint_match is not None, "could not read the signing certificate SHA-256 digest")
    fingerprint = fingerprint_match.group(1).replace(":", "").lower()
    require(
        fingerprint == args.expected_fingerprint.lower(),
        f"APK signing certificate is {fingerprint}, expected {args.expected_fingerprint.lower()}",
    )


def check_published_digest(assets: dict[str, dict], manifest: dict, args: argparse.Namespace) -> None:
    published = assets[args.apk_asset_name].get("digest")
    if isinstance(published, str) and published.startswith("sha256:"):
        digest = published.split(":", 1)[1].lower()
        if HEX64.match(digest):
            require(
                digest == manifest["apkSha256"],
                f"GitHub's APK digest {digest} does not match the manifest digest {manifest['apkSha256']}",
            )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--release-json", required=True, help="GitHub API response for the draft release")
    parser.add_argument("--apk", required=True, help="downloaded app-release.apk")
    parser.add_argument("--manifest", required=True, help="downloaded noor-update.json")
    parser.add_argument("--notes-file", default=None, help="release-notes/<tag>.md used for the manifest")
    parser.add_argument("--tag", required=True)
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--version-code", required=True)
    parser.add_argument("--expected-package", required=True)
    parser.add_argument("--expected-fingerprint", required=True)
    parser.add_argument("--apk-asset-name", default="app-release.apk")
    parser.add_argument("--manifest-asset-name", default="noor-update.json")
    parser.add_argument("--aapt", required=True)
    parser.add_argument("--apksigner", required=True)
    args = parser.parse_args(argv)

    try:
        release = load_json(args.release_json, "release metadata")
        manifest = load_json(args.manifest, "release manifest")

        assets = check_release(release, args)
        check_assets_on_disk(assets, args)
        check_manifest(manifest, args)
        check_notes(manifest, release, args)
        check_apk(manifest, args)
        check_published_digest(assets, manifest, args)
    except VerificationError as error:
        print(f"Error: {error}", file=sys.stderr)
        print("Refusing to publish this release.", file=sys.stderr)
        return 1

    print("Draft release verified:")
    print(f"  tag:        {args.tag}")
    print(f"  version:    {args.version_name} (versionCode {args.version_code})")
    print(f"  minimum:    {manifest['minimumSupportedVersionCode']}")
    print(f"  apk sha256: {manifest['apkSha256']}")
    print(f"  assets:     {args.apk_asset_name}, {args.manifest_asset_name}")
    print("Safe to publish.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
