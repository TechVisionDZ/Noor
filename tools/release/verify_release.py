#!/usr/bin/env python3
"""Verify Noor production APK and AAB release artifacts.

This script is the single verification implementation used by the GitHub
Actions release workflow and by local release checks. It uses trusted Android
SDK and JDK tools only. It does not parse ASN.1 or PKCS#7 structures itself.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile
from dataclasses import dataclass
from pathlib import Path
from typing import Any, Sequence


DEBUG_FINGERPRINT = "8200576e061671bfe1b1832f4680ab84e4583b2881377c77941dbaa81dd231d8"
ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
FINGERPRINT_RE = re.compile(r"^[0-9a-f]{64}$")
SHA256_RE = re.compile(r"^[0-9a-f]{64}$")
DEFAULT_BUILD_TOOLS_VERSION = "36.0.0"


class VerificationError(Exception):
    """A release verification check failed."""


@dataclass(frozen=True)
class Expected:
    package: str
    version_name: str
    version_code: int
    fingerprint: str
    tag: str | None = None


@dataclass(frozen=True)
class Tools:
    apksigner: str
    aapt: str
    bundletool_jar: str
    jarsigner: str
    keytool: str
    java: str


class CommandRunner:
    """Run a command and capture text output."""

    def run(self, command: Sequence[str], timeout: int = 300) -> subprocess.CompletedProcess[str]:
        try:
            return subprocess.run(
                list(command),
                capture_output=True,
                text=True,
                encoding="utf-8",
                errors="replace",
                timeout=timeout,
                check=False,
            )
        except FileNotFoundError as exc:
            raise VerificationError(f"Required tool not found: {command[0]}") from exc
        except subprocess.TimeoutExpired as exc:
            raise VerificationError(f"Verification tool timed out: {command[0]}") from exc
        except OSError as exc:
            raise VerificationError(f"Could not run verification tool {command[0]}: {exc}") from exc


def normalize_fingerprint(value: str, label: str) -> str:
    cleaned = re.sub(r"[:\s]", "", value or "").lower()
    if not FINGERPRINT_RE.fullmatch(cleaned):
        raise VerificationError(f"{label} is not a valid SHA-256 certificate fingerprint.")
    if cleaned == DEBUG_FINGERPRINT:
        raise VerificationError(f"{label} is the Android debug certificate, not a production signing identity.")
    return cleaned


def normalize_file_sha256(value: str, label: str) -> str:
    cleaned = re.sub(r"[:\s]", "", value or "").lower()
    if not SHA256_RE.fullmatch(cleaned):
        raise VerificationError(f"{label} is not a valid SHA-256 file hash.")
    return cleaned


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    try:
        with path.open("rb") as handle:
            for chunk in iter(lambda: handle.read(1024 * 1024), b""):
                digest.update(chunk)
    except OSError as exc:
        raise VerificationError(f"Could not read {path}: {exc}") from exc
    return digest.hexdigest()


def require_artifact_file(path: Path, label: str) -> None:
    if not path.exists():
        raise VerificationError(f"{label} is missing: {path}")
    if not path.is_file():
        raise VerificationError(f"{label} is not a regular file: {path}")
    try:
        size = path.stat().st_size
    except OSError as exc:
        raise VerificationError(f"Could not inspect {label} {path}: {exc}") from exc
    if size <= 0:
        raise VerificationError(f"{label} is empty: {path}")


def check_zip_integrity(path: Path, label: str) -> None:
    try:
        with zipfile.ZipFile(path) as archive:
            bad_entry = archive.testzip()
    except (zipfile.BadZipFile, OSError) as exc:
        raise VerificationError(f"{label} is corrupted or is not a valid ZIP archive: {exc}") from exc
    if bad_entry is not None:
        raise VerificationError(f"{label} failed ZIP integrity check at entry: {bad_entry}")


def short_error_detail(result: subprocess.CompletedProcess[str]) -> str:
    text = f"{result.stderr or ''}\n{result.stdout or ''}"
    lines = []
    for raw_line in text.splitlines():
        line = raw_line.strip()
        if not line or line.startswith("WARNING:"):
            continue
        lines.append(line)
    if not lines:
        return ""
    detail = " | ".join(lines[:3])
    return f" ({detail[:400]})"


def run_checked(
    runner: CommandRunner,
    command: Sequence[str],
    error_message: str,
    timeout: int = 300,
) -> subprocess.CompletedProcess[str]:
    result = runner.run(command, timeout=timeout)
    if result.returncode != 0:
        raise VerificationError(f"{error_message}{short_error_detail(result)}")
    return result


def parse_apk_badging(output: str) -> tuple[str, str, int]:
    package_line = next((line for line in output.splitlines() if line.startswith("package:")), "")
    if not package_line:
        raise VerificationError("aapt did not return APK package metadata.")

    package_match = re.search(r"\bname='([^']+)'", package_line)
    version_name_match = re.search(r"\bversionName='([^']+)'", package_line)
    version_code_match = re.search(r"\bversionCode='([^']+)'", package_line)
    if not package_match or not version_name_match or not version_code_match:
        raise VerificationError("APK package, versionName, or versionCode is missing from aapt output.")

    package = package_match.group(1)
    version_name = version_name_match.group(1)
    version_code_text = version_code_match.group(1)
    if not version_code_text.isdigit():
        raise VerificationError(f"APK versionCode is not an integer: {version_code_text}")
    return package, version_name, int(version_code_text)


def parse_aab_manifest(manifest_xml: str) -> tuple[str, str, int]:
    try:
        root = ET.fromstring(manifest_xml.strip())
    except ET.ParseError as exc:
        raise VerificationError(f"bundletool manifest output is not valid XML: {exc}") from exc

    if root.tag.split("}")[-1] != "manifest":
        raise VerificationError(f"bundletool manifest root element is not <manifest>: {root.tag}")

    package = root.attrib.get("package", "")
    version_name = root.attrib.get(f"{ANDROID_NS}versionName") or root.attrib.get("versionName", "")
    version_code_text = root.attrib.get(f"{ANDROID_NS}versionCode") or root.attrib.get("versionCode", "")
    if not package or not version_name or not version_code_text:
        raise VerificationError("AAB package, versionName, or versionCode is missing from the manifest.")
    if not version_code_text.isdigit():
        raise VerificationError(f"AAB versionCode is not an integer: {version_code_text}")
    return package, version_name, int(version_code_text)


def validate_expected(expected: Expected) -> str:
    if not expected.package.strip():
        raise VerificationError("Expected package name is empty.")
    if not expected.version_name.strip():
        raise VerificationError("Expected version name is empty.")
    if expected.version_code <= 0:
        raise VerificationError("Expected version code must be a positive integer.")
    fingerprint = normalize_fingerprint(expected.fingerprint, "Expected fingerprint")
    if expected.tag is not None:
        expected_tag = f"v{expected.version_name}"
        if expected.tag != expected_tag:
            raise VerificationError(
                f"Release tag {expected.tag!r} does not match expected version {expected_tag!r}."
            )
    return fingerprint


def check_expected_metadata(
    label: str,
    package: str,
    version_name: str,
    version_code: int,
    expected: Expected,
) -> None:
    if package != expected.package:
        raise VerificationError(
            f"{label} package mismatch: expected {expected.package!r}, got {package!r}."
        )
    if version_name != expected.version_name:
        raise VerificationError(
            f"{label} versionName mismatch: expected {expected.version_name!r}, got {version_name!r}."
        )
    if version_code != expected.version_code:
        raise VerificationError(
            f"{label} versionCode mismatch: expected {expected.version_code}, got {version_code}."
        )
    if expected.tag is not None and expected.tag != f"v{version_name}":
        raise VerificationError(
            f"{label} version {version_name!r} does not match release tag {expected.tag!r}."
        )


def verify_apk(
    path: Path,
    expected: Expected,
    expected_fingerprint: str,
    tools: Tools,
    runner: CommandRunner,
) -> dict[str, Any]:
    require_artifact_file(path, "APK")
    sha256 = sha256_file(path)
    check_zip_integrity(path, "APK")

    verify_result = run_checked(
        runner,
        [tools.apksigner, "verify", "--verbose", "--print-certs", str(path)],
        "APK signature verification failed",
    )
    output = verify_result.stdout or ""

    count_match = re.search(r"Number of signers:\s*(\d+)", output)
    if not count_match:
        raise VerificationError("Could not determine the APK signer count from apksigner output.")
    signer_count = int(count_match.group(1))
    if signer_count != 1:
        raise VerificationError(f"APK must have exactly one signer; found {signer_count}.")

    signer_matches = re.findall(
        r"Signer\s*#(\d+)\s+certificate SHA-256 digest:\s*([0-9a-fA-F:]+)",
        output,
    )
    if len(signer_matches) != 1 or int(signer_matches[0][0]) != 1:
        raise VerificationError("Could not extract exactly one APK signer certificate SHA-256 fingerprint.")
    fingerprint = normalize_fingerprint(signer_matches[0][1], "APK signer fingerprint")
    if fingerprint != expected_fingerprint:
        raise VerificationError(
            f"APK signer fingerprint mismatch: expected {expected_fingerprint}, got {fingerprint}."
        )

    badging_result = run_checked(
        runner,
        [tools.aapt, "dump", "badging", str(path)],
        "aapt could not read APK metadata",
    )
    package, version_name, version_code = parse_apk_badging(badging_result.stdout or "")
    check_expected_metadata("APK", package, version_name, version_code, expected)

    return {
        "path": str(path),
        "size_bytes": path.stat().st_size,
        "sha256": sha256,
        "package": package,
        "version_name": version_name,
        "version_code": version_code,
        "signer_count": signer_count,
        "signer_fingerprint_sha256": fingerprint,
    }


def verify_aab(
    path: Path,
    expected: Expected,
    expected_fingerprint: str,
    tools: Tools,
    runner: CommandRunner,
) -> dict[str, Any]:
    require_artifact_file(path, "AAB")
    sha256 = sha256_file(path)
    check_zip_integrity(path, "AAB")

    run_checked(
        runner,
        [tools.java, "-jar", tools.bundletool_jar, "validate", f"--bundle={path}"],
        "AAB bundle validation failed",
    )

    manifest_result = run_checked(
        runner,
        [tools.java, "-jar", tools.bundletool_jar, "dump", "manifest", f"--bundle={path}"],
        "bundletool could not dump AAB manifest",
    )
    package, version_name, version_code = parse_aab_manifest(manifest_result.stdout or "")
    check_expected_metadata("AAB", package, version_name, version_code, expected)

    jarsigner_result = run_checked(
        runner,
        [tools.jarsigner, "-verify", "-verbose", "-certs", str(path)],
        "AAB JAR signature verification failed",
    )
    jarsigner_output = f"{jarsigner_result.stdout or ''}\n{jarsigner_result.stderr or ''}"
    if "jar verified." not in jarsigner_output.lower():
        raise VerificationError("AAB JAR signature verification failed: jarsigner did not report 'jar verified.'")

    # AGP's AabFlinger writes META-INF/MANIFEST.MF at the end of the AAB.
    # jarsigner then prints one informational JarFile/JarInputStream
    # consistency line per verified entry. These entries are signed in
    # JarFile; JarInputStream only cannot see a trailing manifest.
    jarsigner_output_without_stream_diagnostics = "\n".join(
        line
        for line in jarsigner_output.splitlines()
        if not re.match(
            r"^\s*(?:- )?Entry .+ is signed in JarFile but is not signed in JarInputStream\s*$",
            line,
        )
    )

    # Keep rejecting real unsigned entries, including entries added after
    # signing, which jarsigner marks with '?' and warns about.
    if re.search(
        r"jar is unsigned|This jar contains unsigned entries|signature is not valid|signer errors?",
        jarsigner_output_without_stream_diagnostics,
        re.IGNORECASE,
    ) or re.search(r"^\s*[a-z ]{0,4}\?\s+\d+\s", jarsigner_output, re.MULTILINE):
        raise VerificationError("AAB JAR signature verification failed: AAB contains unsigned entries or an invalid signature.")

    cert_result = run_checked(
        runner,
        [tools.keytool, "-printcert", "-jarfile", str(path)],
        "keytool could not extract AAB signer certificate",
    )
    cert_output = cert_result.stdout or ""
    signer_headers = list(re.finditer(r"Signer\s*#(\d+):", cert_output))
    if len(signer_headers) != 1:
        raise VerificationError(f"AAB must have exactly one signer; keytool found {len(signer_headers)}.")
    if int(signer_headers[0].group(1)) != 1:
        raise VerificationError("AAB signer numbering is unexpected in keytool output.")

    block_end = len(cert_output)
    fingerprints = re.findall(r"\bSHA256:\s*([0-9A-Fa-f:]+)", cert_output[signer_headers[0].end():block_end])
    if len(fingerprints) != 1:
        raise VerificationError("Could not extract exactly one AAB signer certificate SHA-256 fingerprint.")
    fingerprint = normalize_fingerprint(fingerprints[0], "AAB signer fingerprint")
    if fingerprint != expected_fingerprint:
        raise VerificationError(
            f"AAB signer fingerprint mismatch: expected {expected_fingerprint}, got {fingerprint}."
        )

    return {
        "path": str(path),
        "size_bytes": path.stat().st_size,
        "sha256": sha256,
        "package": package,
        "version_name": version_name,
        "version_code": version_code,
        "signer_count": 1,
        "signer_fingerprint_sha256": fingerprint,
    }


def cross_check_artifacts(apk: dict[str, Any], aab: dict[str, Any]) -> None:
    mismatches = []
    for field in ("package", "version_name", "version_code", "signer_fingerprint_sha256"):
        if apk[field] != aab[field]:
            mismatches.append(f"{field}: APK={apk[field]!r}, AAB={aab[field]!r}")
    if mismatches:
        raise VerificationError("APK/AAB metadata mismatch: " + "; ".join(mismatches))


def verify_artifacts(
    apk_path: Path,
    aab_path: Path,
    expected: Expected,
    tools: Tools,
    *,
    expected_apk_sha256: str | None = None,
    expected_aab_sha256: str | None = None,
    runner: CommandRunner | None = None,
) -> dict[str, Any]:
    active_runner = runner or CommandRunner()
    expected_fingerprint = validate_expected(expected)
    expected_apk_hash = (
        normalize_file_sha256(expected_apk_sha256, "Expected APK SHA-256")
        if expected_apk_sha256 is not None
        else None
    )
    expected_aab_hash = (
        normalize_file_sha256(expected_aab_sha256, "Expected AAB SHA-256")
        if expected_aab_sha256 is not None
        else None
    )

    apk = verify_apk(apk_path, expected, expected_fingerprint, tools, active_runner)
    if expected_apk_hash is not None and apk["sha256"] != expected_apk_hash:
        raise VerificationError(
            f"APK SHA-256 hash mismatch: expected {expected_apk_hash}, got {apk['sha256']}."
        )

    aab = verify_aab(aab_path, expected, expected_fingerprint, tools, active_runner)
    if expected_aab_hash is not None and aab["sha256"] != expected_aab_hash:
        raise VerificationError(
            f"AAB SHA-256 hash mismatch: expected {expected_aab_hash}, got {aab['sha256']}."
        )

    cross_check_artifacts(apk, aab)

    return {
        "schema_version": 1,
        "verified": True,
        "expected": {
            "package": expected.package,
            "version_name": expected.version_name,
            "version_code": expected.version_code,
            "tag": expected.tag,
            "signer_fingerprint_sha256": expected_fingerprint,
        },
        "apk": apk,
        "aab": aab,
        "tools": {
            "apksigner": tools.apksigner,
            "aapt": tools.aapt,
            "bundletool_jar": tools.bundletool_jar,
            "jarsigner": tools.jarsigner,
            "keytool": tools.keytool,
            "java": tools.java,
        },
    }


def validate_keystore(
    keystore_path: Path,
    alias: str,
    keytool_path: str,
    *,
    store_password_env: str = "NOOR_RELEASE_STORE_PASSWORD",
    key_password_env: str = "NOOR_RELEASE_KEY_PASSWORD",
    runner: CommandRunner | None = None,
) -> dict[str, Any]:
    require_artifact_file(keystore_path, "Release keystore")
    if not alias:
        raise VerificationError("Release keystore alias is empty.")
    if not os.environ.get(store_password_env):
        raise VerificationError(f"Required signing input is not set: {store_password_env}")
    if not os.environ.get(key_password_env):
        raise VerificationError(f"Required signing input is not set: {key_password_env}")

    active_runner = runner or CommandRunner()
    list_result = active_runner.run(
        [
            keytool_path,
            "-list",
            "-keystore",
            str(keystore_path),
            "-alias",
            alias,
            "-storepass:env",
            store_password_env,
        ]
    )
    if list_result.returncode != 0:
        raise VerificationError(f"Release keystore validation failed{short_error_detail(list_result)}")

    certreq_result = active_runner.run(
        [
            keytool_path,
            "-certreq",
            "-keystore",
            str(keystore_path),
            "-alias",
            alias,
            "-storepass:env",
            store_password_env,
            "-keypass:env",
            key_password_env,
        ]
    )
    if certreq_result.returncode != 0:
        raise VerificationError(f"Release key alias or key password validation failed{short_error_detail(certreq_result)}")

    return {"keystore": str(keystore_path), "valid": True}


def _repo_root() -> Path:
    return Path(__file__).resolve().parents[2]


def _sdk_dir_from_local_properties() -> str | None:
    props = _repo_root() / "local.properties"
    if not props.is_file():
        return None
    try:
        lines = props.read_text(encoding="utf-8", errors="replace").splitlines()
    except OSError:
        return None
    for line in lines:
        stripped = line.strip()
        if not stripped.startswith("sdk.dir="):
            continue
        value = stripped.split("=", 1)[1].strip()
        value = value.replace("\\\\", "\\").replace("\\:", ":").replace("\\=", "=")
        return value
    return None


def discover_build_tools_dir(explicit_dir: str | None = None) -> Path:
    if explicit_dir:
        path = Path(explicit_dir)
        if not path.is_dir():
            raise VerificationError(f"Android build-tools directory not found: {path}")
        return path

    sdk = (
        os.environ.get("ANDROID_SDK_ROOT")
        or os.environ.get("ANDROID_HOME")
        or _sdk_dir_from_local_properties()
    )
    if not sdk:
        raise VerificationError("Android SDK not found. Set ANDROID_SDK_ROOT or --build-tools-dir.")
    build_tools_root = Path(sdk) / "build-tools"
    if not build_tools_root.is_dir():
        raise VerificationError(f"Android build-tools directory not found: {build_tools_root}")

    requested_version = os.environ.get("BUILD_TOOLS_VERSION") or DEFAULT_BUILD_TOOLS_VERSION
    candidate = build_tools_root / requested_version
    if candidate.is_dir():
        return candidate

    if os.environ.get("BUILD_TOOLS_VERSION"):
        raise VerificationError(
            f"Android build-tools version {requested_version} not found under {build_tools_root}."
        )

    candidates = [
        item
        for item in build_tools_root.iterdir()
        if item.is_dir() and re.fullmatch(r"\d+(?:\.\d+)*", item.name)
    ]
    if not candidates:
        raise VerificationError(f"No Android build-tools installations found under {build_tools_root}.")
    return sorted(candidates, key=lambda item: tuple(int(part) for part in item.name.split(".")))[-1]


def find_tool_in_dir(directory: Path, names: Sequence[str]) -> str:
    for name in names:
        for candidate in (
            directory / name,
            directory / f"{name}.exe",
            directory / f"{name}.bat",
            directory / f"{name}.cmd",
        ):
            if candidate.is_file():
                return str(candidate)
    raise VerificationError(f"Required tool {names[0]} not found in {directory}")


def resolve_explicit_or_path(name: str, explicit: str | None) -> str:
    if explicit:
        path = Path(explicit)
        if not path.is_file():
            raise VerificationError(f"Required tool not found: {path}")
        return str(path)
    found = shutil.which(name)
    if found:
        return found
    for suffix in (".exe", ".bat", ".cmd"):
        found = shutil.which(f"{name}{suffix}")
        if found:
            return found
    raise VerificationError(f"Required tool not found on PATH: {name}")


def resolve_java_tool(name: str, explicit: str | None) -> str:
    if explicit:
        path = Path(explicit)
        if not path.is_file():
            raise VerificationError(f"Required tool not found: {path}")
        return str(path)
    java_home = os.environ.get("JAVA_HOME")
    if java_home:
        bin_dir = Path(java_home) / "bin"
        for candidate in (bin_dir / name, bin_dir / f"{name}.exe", bin_dir / f"{name}.bat"):
            if candidate.is_file():
                return str(candidate)
    return resolve_explicit_or_path(name, None)


def resolve_tools(args: argparse.Namespace) -> Tools:
    build_tools_dir = discover_build_tools_dir(getattr(args, "build_tools_dir", None))
    apksigner = args.apksigner or find_tool_in_dir(build_tools_dir, ("apksigner",))
    aapt = args.aapt or find_tool_in_dir(build_tools_dir, ("aapt",))

    bundletool_jar = args.bundletool_jar or os.environ.get("BUNDLETOOL_JAR")
    if not bundletool_jar:
        raise VerificationError("Bundletool JAR not set. Use --bundletool-jar or BUNDLETOOL_JAR.")
    bundletool_path = Path(bundletool_jar)
    if not bundletool_path.is_file() or bundletool_path.stat().st_size <= 0:
        raise VerificationError(f"Bundletool JAR not found or empty: {bundletool_path}")

    return Tools(
        apksigner=resolve_explicit_or_path("apksigner", apksigner),
        aapt=resolve_explicit_or_path("aapt", aapt),
        bundletool_jar=str(bundletool_path),
        jarsigner=resolve_java_tool("jarsigner", args.jarsigner),
        keytool=resolve_java_tool("keytool", args.keytool),
        java=resolve_java_tool("java", args.java),
    )


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Verify Noor APK and AAB release artifacts, signer identities, metadata, and hashes."
    )
    subparsers = parser.add_subparsers(dest="command", required=True)

    verify = subparsers.add_parser("verify", help="Verify an APK/AAB release pair.")
    verify.add_argument("--apk", required=True, help="Path to the APK.")
    verify.add_argument("--aab", required=True, help="Path to the AAB.")
    verify.add_argument("--expected-package", required=True)
    verify.add_argument("--expected-version-name", required=True)
    verify.add_argument("--expected-version-code", required=True, type=int)
    verify.add_argument("--expected-tag", help="Release tag, for example v1.5.1.")
    verify.add_argument("--expected-fingerprint", required=True, help="Expected signer SHA-256 fingerprint.")
    verify.add_argument("--expected-apk-sha256", help="Expected APK file SHA-256 for downloaded-asset checks.")
    verify.add_argument("--expected-aab-sha256", help="Expected AAB file SHA-256 for downloaded-asset checks.")
    verify.add_argument("--build-tools-dir", help="Android build-tools directory.")
    verify.add_argument("--apksigner")
    verify.add_argument("--aapt")
    verify.add_argument("--bundletool-jar", help="Path to pinned bundletool-all JAR.")
    verify.add_argument("--java")
    verify.add_argument("--jarsigner")
    verify.add_argument("--keytool")
    verify.add_argument("--json-out", help="Write machine-readable results to this file.")
    verify.add_argument("--json", action="store_true", help="Print machine-readable JSON to stdout.")
    verify.add_argument("--github-output", help="Append key=value results for GitHub Actions.")

    keystore = subparsers.add_parser(
        "validate-keystore", help="Validate a decoded release keystore without printing secrets."
    )
    keystore.add_argument("--keystore", required=True)
    keystore.add_argument("--alias", required=True)
    keystore.add_argument("--store-password-env", default="NOOR_RELEASE_STORE_PASSWORD")
    keystore.add_argument("--key-password-env", default="NOOR_RELEASE_KEY_PASSWORD")
    keystore.add_argument("--keytool")

    return parser


def write_text_file(path: str, content: str) -> None:
    target = Path(path)
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(content, encoding="utf-8")


def write_github_output(path: str, result: dict[str, Any]) -> None:
    lines = [
        f"apk_sha256={result['apk']['sha256']}",
        f"aab_sha256={result['aab']['sha256']}",
        f"version_name={result['apk']['version_name']}",
        f"version_code={result['apk']['version_code']}",
        f"apk_fingerprint={result['apk']['signer_fingerprint_sha256']}",
        f"aab_fingerprint={result['aab']['signer_fingerprint_sha256']}",
    ]
    target = Path(path)
    target.parent.mkdir(parents=True, exist_ok=True)
    with target.open("a", encoding="utf-8") as handle:
        handle.write("\n".join(lines) + "\n")


def main(argv: Sequence[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)

    try:
        if args.command == "verify":
            tools = resolve_tools(args)
            result = verify_artifacts(
                Path(args.apk),
                Path(args.aab),
                Expected(
                    package=args.expected_package,
                    version_name=args.expected_version_name,
                    version_code=args.expected_version_code,
                    fingerprint=args.expected_fingerprint,
                    tag=args.expected_tag,
                ),
                tools,
                expected_apk_sha256=args.expected_apk_sha256,
                expected_aab_sha256=args.expected_aab_sha256,
            )
            if args.json_out:
                write_text_file(args.json_out, json.dumps(result, indent=2, sort_keys=True) + "\n")
            if args.github_output:
                write_github_output(args.github_output, result)
            if args.json:
                print(json.dumps(result, indent=2, sort_keys=True))
            else:
                print(
                    "APK: "
                    f"package={result['apk']['package']} "
                    f"versionName={result['apk']['version_name']} "
                    f"versionCode={result['apk']['version_code']} "
                    f"signerSHA256={result['apk']['signer_fingerprint_sha256']} "
                    f"sha256={result['apk']['sha256']}"
                )
                print(
                    "AAB: "
                    f"package={result['aab']['package']} "
                    f"versionName={result['aab']['version_name']} "
                    f"versionCode={result['aab']['version_code']} "
                    f"signerSHA256={result['aab']['signer_fingerprint_sha256']} "
                    f"sha256={result['aab']['sha256']}"
                )
                print("SUCCESS: APK and AAB verified with one expected signer and matching metadata.")
            return 0

        if args.command == "validate-keystore":
            keytool = resolve_java_tool("keytool", args.keytool)
            validate_keystore(
                Path(args.keystore),
                args.alias,
                keytool,
                store_password_env=args.store_password_env,
                key_password_env=args.key_password_env,
            )
            print("SUCCESS: Release keystore validation passed.")
            return 0

        raise VerificationError(f"Unknown command: {args.command}")
    except VerificationError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
