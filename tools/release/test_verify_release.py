#!/usr/bin/env python3
"""Dedicated tests for tools/release/verify_release.py.

These tests use temporary, test-only signing certificates. Test fixtures live
in a temporary directory and are named TEST-ONLY so they cannot be mistaken for
production release artifacts.
"""

from __future__ import annotations

import hashlib
import os
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
import urllib.request
import zipfile
from pathlib import Path
from typing import Any

RELEASE_TOOL_DIR = Path(__file__).resolve().parent
REPO_ROOT = RELEASE_TOOL_DIR.parents[1]
sys.path.insert(0, str(RELEASE_TOOL_DIR))

import verify_release  # noqa: E402

BUNDLETOOL_VERSION = "1.18.3"
BUNDLETOOL_SHA256 = "a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29"
BUNDLETOOL_URL = (
    f"https://github.com/google/bundletool/releases/download/{BUNDLETOOL_VERSION}/"
    f"bundletool-all-{BUNDLETOOL_VERSION}.jar"
)
TEST_PASSWORD = "test-only-password"
TEST_DN_1 = "CN=TEST ONLY NOT PRODUCTION 1"
TEST_DN_2 = "CN=TEST ONLY NOT PRODUCTION 2"


def find_build_tools_dir() -> Path:
    sdk = os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")
    if not sdk:
        sdk = verify_release._sdk_dir_from_local_properties()
    if not sdk:
        raise RuntimeError("Android SDK not found for verifier tests.")
    root = Path(sdk) / "build-tools"
    preferred = root / "36.0.0"
    if preferred.is_dir():
        return preferred
    candidates = [item for item in root.iterdir() if item.is_dir()]
    if not candidates:
        raise RuntimeError(f"No build-tools found under {root}")
    return sorted(candidates, key=lambda item: tuple(int(part) for part in item.name.split(".")))[-1]


def find_platform_jar(sdk_root: Path) -> Path:
    platforms = sdk_root / "platforms"
    preferred = platforms / "android-37.0" / "android.jar"
    if preferred.is_file():
        return preferred
    candidates = sorted(platforms.glob("android-*/android.jar"))
    if not candidates:
        raise RuntimeError(f"No android.jar found under {platforms}")
    return candidates[-1]


def get_bundletool_jar(work_dir: Path) -> Path:
    env_value = os.environ.get("BUNDLETOOL_JAR")
    if env_value:
        path = Path(env_value)
        if path.is_file():
            return path
        raise RuntimeError(f"BUNDLETOOL_JAR does not point to a file: {path}")
    path = work_dir / "bundletool-all-1.18.3.jar"
    if not path.is_file():
        with urllib.request.urlopen(BUNDLETOOL_URL, timeout=120) as response:
            path.write_bytes(response.read())
    digest = hashlib.sha256(path.read_bytes()).hexdigest()
    if digest != BUNDLETOOL_SHA256:
        raise RuntimeError(f"Downloaded bundletool SHA-256 mismatch: {digest}")
    return path


def run(command: list[str]) -> subprocess.CompletedProcess[str]:
    result = subprocess.run(
        command,
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
        check=False,
    )
    if result.returncode != 0:
        raise RuntimeError(
            f"Command failed ({result.returncode}): {' '.join(command)}\n"
            f"{result.stdout}\n{result.stderr}"
        )
    return result


class BundletoolManifestOverrideRunner(verify_release.CommandRunner):
    def __init__(self, replacements: dict[str, str]) -> None:
        self.replacements = replacements

    def run(self, command, timeout=300):
        result = super().run(command, timeout)
        joined = " ".join(command).lower()
        if result.returncode == 0 and "dump" in command and "manifest" in command and "bundletool" in joined:
            xml = result.stdout
            for attribute, value in self.replacements.items():
                xml = re.sub(
                    rf'({re.escape(attribute)}=)"[^"]*"',
                    rf'\1"{value}"',
                    xml,
                )
            return subprocess.CompletedProcess(result.args, 0, stdout=xml, stderr=result.stderr)
        return result


class MissingCertificateRunner(verify_release.CommandRunner):
    def run(self, command, timeout=300):
        result = super().run(command, timeout)
        joined = " ".join(command)
        if result.returncode == 0 and (
            "apksigner" in joined or ("keytool" in joined and "-printcert" in joined)
        ):
            lines = []
            for line in result.stdout.splitlines():
                if "SHA-256" in line or "SHA256:" in line:
                    continue
                lines.append(line)
            return subprocess.CompletedProcess(
                result.args,
                0,
                stdout="\n".join(lines),
                stderr=result.stderr,
            )
        return result


class RecordingRunner(verify_release.CommandRunner):
    def __init__(self) -> None:
        self.commands: list[list[str]] = []
        self.jarsigner_output = ""

    def run(self, command, timeout=300):
        result = super().run(command, timeout)
        joined = " ".join(command)
        self.commands.append(list(command))
        if "jarsigner" in joined:
            self.jarsigner_output = f"{result.stdout or ''}\n{result.stderr or ''}"
        return result


class ReleaseVerifierTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.work_dir = Path(tempfile.mkdtemp(prefix="noor-verifier-test-"))
        cls.build_tools = find_build_tools_dir()
        sdk_root = cls.build_tools.parent.parent
        cls.apksigner = verify_release.find_tool_in_dir(cls.build_tools, ("apksigner",))
        cls.aapt = verify_release.find_tool_in_dir(cls.build_tools, ("aapt",))
        cls.aapt2 = verify_release.find_tool_in_dir(cls.build_tools, ("aapt2",))
        cls.java = verify_release.resolve_java_tool("java", None)
        cls.jarsigner = verify_release.resolve_java_tool("jarsigner", None)
        cls.keytool = verify_release.resolve_java_tool("keytool", None)
        cls.bundletool_jar = str(get_bundletool_jar(cls.work_dir))
        cls.android_jar = find_platform_jar(sdk_root)

        cls.keystore_1 = cls.work_dir / "TEST-ONLY-NOT-PRODUCTION-1.jks"
        cls.keystore_2 = cls.work_dir / "TEST-ONLY-NOT-PRODUCTION-2.jks"
        cls._create_keystore(cls.keystore_1, "testkey1", TEST_PASSWORD, TEST_DN_1)
        cls._create_keystore(cls.keystore_2, "testkey2", TEST_PASSWORD, TEST_DN_2)
        cls.fingerprint_1 = cls._keystore_fingerprint(cls.keystore_1, "testkey1")
        cls.fingerprint_2 = cls._keystore_fingerprint(cls.keystore_2, "testkey2")

        cls.unsigned_apk = cls._build_unsigned_apk(
            "TEST-ONLY-unsigned.apk",
            "dz.techvision.noor",
            "1.5.1",
            17,
        )
        cls.valid_apk = cls._sign_apk(cls.unsigned_apk, cls.keystore_1, "testkey1", "TEST-ONLY-valid.apk")
        cls.valid_apk_wrong_package = cls._signed_minimal_apk(
            "TEST-ONLY-wrong-package.apk",
            "dz.techvision.other",
            "1.5.1",
            17,
        )
        cls.valid_apk_wrong_version_name = cls._signed_minimal_apk(
            "TEST-ONLY-wrong-version-name.apk",
            "dz.techvision.noor",
            "1.5.2",
            17,
        )
        cls.valid_apk_wrong_version_code = cls._signed_minimal_apk(
            "TEST-ONLY-wrong-version-code.apk",
            "dz.techvision.noor",
            "1.5.1",
            18,
        )
        cls.multi_signer_apk = cls._build_multi_signer_apk()

        base_aab = REPO_ROOT / "app" / "build" / "outputs" / "bundle" / "release" / "app-release.aab"
        if not base_aab.is_file():
            raise RuntimeError(
                "Verifier tests need the unsigned release AAB for test fixture signing. "
                f"Missing: {base_aab}. Build it first or set up the project release output."
            )
        cls.unsigned_aab = cls.work_dir / "TEST-ONLY-unsigned.aab"
        shutil.copy2(base_aab, cls.unsigned_aab)
        with zipfile.ZipFile(cls.unsigned_aab) as archive:
            signed_entries = [
                name
                for name in archive.namelist()
                if name.startswith("META-INF/")
                and name.upper().endswith((".SF", ".RSA", ".DSA", ".EC"))
            ]
        if signed_entries:
            raise RuntimeError("Test base AAB is already signed; use an unsigned base AAB.")

        cls.valid_aab = cls._sign_aab(
            cls.unsigned_aab,
            cls.keystore_1,
            "testkey1",
            "TEST-ONLY-valid.aab",
        )
        cls.multi_signer_aab = cls._sign_aab(
            cls.valid_aab,
            cls.keystore_2,
            "testkey2",
            "TEST-ONLY-multi-signer.aab",
        )
        cls.trailing_manifest_aab = cls._move_jar_signature_to_end(
            cls.valid_aab,
            "TEST-ONLY-trailing-manifest.aab",
        )
        cls.wrong_signer_aab = cls._sign_aab(
            cls.unsigned_aab,
            cls.keystore_2,
            "testkey2",
            "TEST-ONLY-wrong-signer.aab",
        )
        cls.unsigned_entry_aab = cls._append_unsigned_entry(
            cls.trailing_manifest_aab,
            "TEST-ONLY-unsigned-entry.aab",
            "base/assets/TEST-ONLY-injected.txt",
            b"TEST ONLY NOT PRODUCTION\n",
        )
        cls.modified_entry_aab = cls._replace_zip_entry(
            cls.valid_aab,
            "TEST-ONLY-modified-entry.aab",
            "base/assets/quran/TANZIL.txt",
            b"TEST ONLY NOT PRODUCTION tampered entry\n",
        )
        cls.corrupted_apk = cls._corrupted_copy(cls.valid_apk, "TEST-ONLY-corrupted.apk")
        cls.corrupted_aab = cls._corrupted_copy(cls.valid_aab, "TEST-ONLY-corrupted.aab")

        cls.tools = verify_release.Tools(
            apksigner=cls.apksigner,
            aapt=cls.aapt,
            bundletool_jar=cls.bundletool_jar,
            jarsigner=cls.jarsigner,
            keytool=cls.keytool,
            java=cls.java,
        )
        cls.expected = verify_release.Expected(
            package="dz.techvision.noor",
            version_name="1.5.1",
            version_code=17,
            fingerprint=cls.fingerprint_1,
            tag="v1.5.1",
        )

    @classmethod
    def tearDownClass(cls) -> None:
        shutil.rmtree(cls.work_dir, ignore_errors=True)

    @classmethod
    def _run(cls, command: list[str]) -> subprocess.CompletedProcess[str]:
        return run(command)

    @classmethod
    def _create_keystore(cls, path: Path, alias: str, password: str, dname: str) -> None:
        cls._run(
            [
                cls.keytool,
                "-genkeypair",
                "-keystore",
                str(path),
                "-storepass",
                password,
                "-keypass",
                password,
                "-alias",
                alias,
                "-keyalg",
                "RSA",
                "-keysize",
                "2048",
                "-validity",
                "3650",
                "-dname",
                dname,
                "-noprompt",
            ]
        )

    @classmethod
    def _keystore_fingerprint(cls, path: Path, alias: str) -> str:
        result = cls._run(
            [
                cls.keytool,
                "-list",
                "-v",
                "-keystore",
                str(path),
                "-alias",
                alias,
                "-storepass",
                TEST_PASSWORD,
            ]
        )
        match = re.search(r"SHA256:\s*([0-9A-Fa-f:]+)", result.stdout)
        if not match:
            raise RuntimeError("Could not read test keystore fingerprint.")
        return re.sub(r"[:\s]", "", match.group(1)).lower()

    @classmethod
    def _build_unsigned_apk(
        cls,
        name: str,
        package: str,
        version_name: str,
        version_code: int,
    ) -> Path:
        manifest = cls.work_dir / f"{name}.manifest.xml"
        manifest.write_text(
            (
                '<manifest xmlns:android="http://schemas.android.com/apk/res/android" '
                f'package="{package}" android:versionCode="{version_code}" '
                f'android:versionName="{version_name}">\n'
                '  <uses-sdk android:minSdkVersion="36" android:targetSdkVersion="37" />\n'
                '  <application android:label="TEST ONLY NOT PRODUCTION" android:hasCode="false" />\n'
                "</manifest>\n"
            ),
            encoding="utf-8",
        )
        output = cls.work_dir / name
        cls._run(
            [
                cls.aapt2,
                "link",
                "-o",
                str(output),
                "--manifest",
                str(manifest),
                "-I",
                str(cls.android_jar),
            ]
        )
        return output

    @classmethod
    def _sign_apk(cls, unsigned_apk: Path, keystore: Path, alias: str, name: str) -> Path:
        output = cls.work_dir / name
        cls._run(
            [
                cls.apksigner,
                "sign",
                "--ks",
                str(keystore),
                "--ks-pass",
                f"pass:{TEST_PASSWORD}",
                "--key-pass",
                f"pass:{TEST_PASSWORD}",
                "--ks-key-alias",
                alias,
                "--out",
                str(output),
                str(unsigned_apk),
            ]
        )
        return output

    @classmethod
    def _signed_minimal_apk(
        cls,
        name: str,
        package: str,
        version_name: str,
        version_code: int,
    ) -> Path:
        unsigned = cls._build_unsigned_apk(f"{name}.unsigned", package, version_name, version_code)
        return cls._sign_apk(unsigned, cls.keystore_1, "testkey1", name)

    @classmethod
    def _build_multi_signer_apk(cls) -> Path:
        output = cls.work_dir / "TEST-ONLY-multi-signer.apk"
        cls._run(
            [
                cls.apksigner,
                "sign",
                "--v1-signing-enabled",
                "false",
                "--v2-signing-enabled",
                "true",
                "--v3-signing-enabled",
                "false",
                "--ks",
                str(cls.keystore_1),
                "--ks-pass",
                f"pass:{TEST_PASSWORD}",
                "--key-pass",
                f"pass:{TEST_PASSWORD}",
                "--ks-key-alias",
                "testkey1",
                "--next-signer",
                "--ks",
                str(cls.keystore_2),
                "--ks-pass",
                f"pass:{TEST_PASSWORD}",
                "--key-pass",
                f"pass:{TEST_PASSWORD}",
                "--ks-key-alias",
                "testkey2",
                "--out",
                str(output),
                str(cls.unsigned_apk),
            ]
        )
        return output

    @classmethod
    def _sign_aab(cls, source_aab: Path, keystore: Path, alias: str, name: str) -> Path:
        output = cls.work_dir / name
        shutil.copy2(source_aab, output)
        cls._run(
            [
                cls.jarsigner,
                "-keystore",
                str(keystore),
                "-storepass",
                TEST_PASSWORD,
                "-keypass",
                TEST_PASSWORD,
                "-sigalg",
                "SHA256withRSA",
                "-digestalg",
                "SHA-256",
                str(output),
                alias,
            ]
        )
        return output

    @classmethod
    def _corrupted_copy(cls, source: Path, name: str) -> Path:
        output = cls.work_dir / name
        data = source.read_bytes()
        output.write_bytes(data[:-64])
        return output

    @staticmethod
    def _write_zip_entry(
        archive: zipfile.ZipFile,
        source_info: zipfile.ZipInfo,
        data: bytes,
    ) -> None:
        info = zipfile.ZipInfo(source_info.filename, date_time=source_info.date_time)
        info.compress_type = source_info.compress_type
        info.external_attr = source_info.external_attr
        info.internal_attr = source_info.internal_attr
        info.create_system = source_info.create_system
        info.comment = source_info.comment
        archive.writestr(info, data)

    @classmethod
    def _move_jar_signature_to_end(cls, source: Path, name: str) -> Path:
        output = cls.work_dir / name
        with zipfile.ZipFile(source) as src, zipfile.ZipFile(output, "w") as dst:
            infos = src.infolist()
            payload = [item for item in infos if not item.filename.startswith("META-INF/")]
            signature_meta_inf = [
                item
                for item in infos
                if item.filename.startswith("META-INF/")
                and item.filename != "META-INF/MANIFEST.MF"
            ]
            manifests = [item for item in infos if item.filename == "META-INF/MANIFEST.MF"]
            for info in payload + signature_meta_inf + manifests:
                cls._write_zip_entry(dst, info, src.read(info.filename))
        return output

    @classmethod
    def _append_unsigned_entry(
        cls,
        source: Path,
        name: str,
        entry_name: str,
        data: bytes,
    ) -> Path:
        output = cls.work_dir / name
        shutil.copy2(source, output)
        with zipfile.ZipFile(output, "a") as archive:
            archive.writestr(entry_name, data)
        return output

    @classmethod
    def _replace_zip_entry(
        cls,
        source: Path,
        name: str,
        entry_name: str,
        replacement: bytes,
    ) -> Path:
        output = cls.work_dir / name
        replaced = False
        with zipfile.ZipFile(source) as src, zipfile.ZipFile(output, "w") as dst:
            for info in src.infolist():
                data = src.read(info.filename)
                if info.filename == entry_name:
                    data = replacement
                    replaced = True
                cls._write_zip_entry(dst, info, data)
        if not replaced:
            raise RuntimeError(f"Test fixture entry not found: {entry_name}")
        return output

    def assert_verification_fails(self, **overrides: Any) -> verify_release.VerificationError:
        kwargs = {
            "apk_path": self.valid_apk,
            "aab_path": self.valid_aab,
            "expected": self.expected,
            "tools": self.tools,
            "runner": verify_release.CommandRunner(),
        }
        kwargs.update(overrides)
        with self.assertRaises(verify_release.VerificationError) as context:
            verify_release.verify_artifacts(**kwargs)
        return context.exception

    def test_01_valid_apk_and_aab_with_test_certificate(self) -> None:
        result = verify_release.verify_artifacts(
            self.valid_apk,
            self.valid_aab,
            self.expected,
            self.tools,
        )
        self.assertTrue(result["verified"])
        self.assertEqual(result["apk"]["signer_fingerprint_sha256"], self.fingerprint_1)
        self.assertEqual(result["aab"]["signer_fingerprint_sha256"], self.fingerprint_1)
        self.assertNotEqual(self.fingerprint_1, verify_release.DEBUG_FINGERPRINT)
        self.assertEqual(result["apk"]["package"], "dz.techvision.noor")
        self.assertEqual(result["aab"]["package"], "dz.techvision.noor")
        self.assertEqual(result["apk"]["version_code"], 17)
        self.assertEqual(result["aab"]["version_code"], 17)
        self.assertEqual(len(result["apk"]["sha256"]), 64)
        self.assertEqual(len(result["aab"]["sha256"]), 64)

    def test_02_unsigned_apk_fails(self) -> None:
        error = self.assert_verification_fails(apk_path=self.unsigned_apk)
        self.assertIn("APK signature verification failed", str(error))

    def test_03_unsigned_aab_fails(self) -> None:
        error = self.assert_verification_fails(aab_path=self.unsigned_aab)
        self.assertIn("JAR signature verification failed", str(error))

    def test_04_corrupted_apk_fails(self) -> None:
        error = self.assert_verification_fails(apk_path=self.corrupted_apk)
        self.assertIn("APK", str(error))

    def test_05_corrupted_aab_fails(self) -> None:
        error = self.assert_verification_fails(aab_path=self.corrupted_aab)
        self.assertIn("AAB", str(error))

    def test_06_wrong_fingerprint_fails(self) -> None:
        expected = verify_release.Expected(
            package=self.expected.package,
            version_name=self.expected.version_name,
            version_code=self.expected.version_code,
            fingerprint=self.fingerprint_2,
            tag=self.expected.tag,
        )
        error = self.assert_verification_fails(expected=expected)
        self.assertIn("fingerprint mismatch", str(error))

    def test_07_missing_certificate_fails(self) -> None:
        error = self.assert_verification_fails(runner=MissingCertificateRunner())
        self.assertIn("certificate", str(error).lower())

    def test_08_multiple_apk_signers_fail(self) -> None:
        error = self.assert_verification_fails(apk_path=self.multi_signer_apk)
        self.assertIn("exactly one signer", str(error))

    def test_09_multiple_aab_signers_fail(self) -> None:
        error = self.assert_verification_fails(aab_path=self.multi_signer_aab)
        self.assertIn("exactly one signer", str(error))

    def test_10_wrong_package_name_fails(self) -> None:
        error = self.assert_verification_fails(apk_path=self.valid_apk_wrong_package)
        self.assertIn("package mismatch", str(error))

    def test_11_wrong_version_name_fails(self) -> None:
        error = self.assert_verification_fails(apk_path=self.valid_apk_wrong_version_name)
        self.assertIn("versionName mismatch", str(error))

    def test_12_wrong_version_code_fails(self) -> None:
        error = self.assert_verification_fails(apk_path=self.valid_apk_wrong_version_code)
        self.assertIn("versionCode mismatch", str(error))

    def test_13_apk_aab_metadata_mismatch_fails(self) -> None:
        runner = BundletoolManifestOverrideRunner({"versionName": "1.5.2"})
        error = self.assert_verification_fails(runner=runner)
        self.assertIn("versionName mismatch", str(error))

    def test_14_missing_artifact_fails(self) -> None:
        error = self.assert_verification_fails(apk_path=self.work_dir / "TEST-ONLY-missing.apk")
        self.assertIn("missing", str(error).lower())

        error = self.assert_verification_fails(aab_path=self.work_dir / "TEST-ONLY-missing.aab")
        self.assertIn("missing", str(error).lower())

    def test_15_missing_required_signing_inputs_fail(self) -> None:
        command = [
            sys.executable,
            str(RELEASE_TOOL_DIR / "verify_release.py"),
            "verify",
            "--apk",
            str(self.valid_apk),
            "--aab",
            str(self.valid_aab),
            "--expected-package",
            "dz.techvision.noor",
            "--expected-version-name",
            "1.5.1",
            "--expected-version-code",
            "17",
        ]
        result = subprocess.run(command, capture_output=True, text=True, check=False)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("expected-fingerprint", result.stderr)

        garbage = self.work_dir / "TEST-ONLY-garbage.jks"
        garbage.write_bytes(b"not a keystore")
        env = dict(os.environ)
        env["NOOR_RELEASE_STORE_PASSWORD"] = TEST_PASSWORD
        env["NOOR_RELEASE_KEY_PASSWORD"] = TEST_PASSWORD
        result = subprocess.run(
            [
                sys.executable,
                str(RELEASE_TOOL_DIR / "verify_release.py"),
                "validate-keystore",
                "--keystore",
                str(garbage),
                "--alias",
                "testkey1",
                "--keytool",
                self.keytool,
            ],
            capture_output=True,
            text=True,
            env=env,
            check=False,
        )
        self.assertNotEqual(result.returncode, 0)

    def test_16_invalid_keystore_input_fails(self) -> None:
        garbage = self.work_dir / "TEST-ONLY-invalid-keystore.jks"
        garbage.write_bytes(b"invalid keystore data")
        previous_store = os.environ.get("NOOR_RELEASE_STORE_PASSWORD")
        previous_key = os.environ.get("NOOR_RELEASE_KEY_PASSWORD")
        try:
            os.environ["NOOR_RELEASE_STORE_PASSWORD"] = TEST_PASSWORD
            os.environ["NOOR_RELEASE_KEY_PASSWORD"] = TEST_PASSWORD
            with self.assertRaises(verify_release.VerificationError) as context:
                verify_release.validate_keystore(
                    garbage,
                    "testkey1",
                    self.keytool,
                )
            self.assertIn("keystore validation failed", str(context.exception).lower())
        finally:
            if previous_store is None:
                os.environ.pop("NOOR_RELEASE_STORE_PASSWORD", None)
            else:
                os.environ["NOOR_RELEASE_STORE_PASSWORD"] = previous_store
            if previous_key is None:
                os.environ.pop("NOOR_RELEASE_KEY_PASSWORD", None)
            else:
                os.environ["NOOR_RELEASE_KEY_PASSWORD"] = previous_key

    def test_17_corrupted_downloaded_release_asset_fails(self) -> None:
        error = self.assert_verification_fails(aab_path=self.corrupted_aab)
        self.assertIn("corrupted", str(error).lower())

    def test_18_hash_mismatch_between_original_and_downloaded_fails(self) -> None:
        expected_hash = "0" * 64
        error = self.assert_verification_fails(expected_apk_sha256=expected_hash)
        self.assertIn("APK SHA-256 hash mismatch", str(error))

        error = self.assert_verification_fails(expected_aab_sha256=expected_hash)
        self.assertIn("AAB SHA-256 hash mismatch", str(error))

    def test_19_debug_fingerprint_is_rejected_as_expected(self) -> None:
        expected = verify_release.Expected(
            package=self.expected.package,
            version_name=self.expected.version_name,
            version_code=self.expected.version_code,
            fingerprint=verify_release.DEBUG_FINGERPRINT,
            tag=self.expected.tag,
        )
        error = self.assert_verification_fails(expected=expected)
        self.assertIn("debug certificate", str(error).lower())

    def test_20_valid_keystore_validation_succeeds(self) -> None:
        previous_store = os.environ.get("NOOR_RELEASE_STORE_PASSWORD")
        previous_key = os.environ.get("NOOR_RELEASE_KEY_PASSWORD")
        try:
            os.environ["NOOR_RELEASE_STORE_PASSWORD"] = TEST_PASSWORD
            os.environ["NOOR_RELEASE_KEY_PASSWORD"] = TEST_PASSWORD
            result = verify_release.validate_keystore(
                self.keystore_1,
                "testkey1",
                self.keytool,
            )
            self.assertTrue(result["valid"])
        finally:
            if previous_store is None:
                os.environ.pop("NOOR_RELEASE_STORE_PASSWORD", None)
            else:
                os.environ["NOOR_RELEASE_STORE_PASSWORD"] = previous_store
            if previous_key is None:
                os.environ.pop("NOOR_RELEASE_KEY_PASSWORD", None)
            else:
                os.environ["NOOR_RELEASE_KEY_PASSWORD"] = previous_key

    def test_21_cli_valid_pair_writes_machine_readable_output(self) -> None:
        json_out = self.work_dir / "TEST-ONLY-result.json"
        github_output = self.work_dir / "TEST-ONLY-github-output.txt"
        result = subprocess.run(
            [
                sys.executable,
                str(RELEASE_TOOL_DIR / "verify_release.py"),
                "verify",
                "--apk",
                str(self.valid_apk),
                "--aab",
                str(self.valid_aab),
                "--expected-package",
                "dz.techvision.noor",
                "--expected-version-name",
                "1.5.1",
                "--expected-version-code",
                "17",
                "--expected-tag",
                "v1.5.1",
                "--expected-fingerprint",
                self.fingerprint_1,
                "--build-tools-dir",
                str(self.build_tools),
                "--bundletool-jar",
                self.bundletool_jar,
                "--json-out",
                str(json_out),
                "--github-output",
                str(github_output),
            ],
            capture_output=True,
            text=True,
            check=False,
        )
        self.assertEqual(result.returncode, 0, result.stderr + result.stdout)
        self.assertIn("SUCCESS", result.stdout)
        payload = json_out.read_text(encoding="utf-8")
        self.assertIn('"verified": true', payload)
        output_lines = github_output.read_text(encoding="utf-8")
        self.assertIn("apk_sha256=", output_lines)
        self.assertIn("aab_sha256=", output_lines)

    def test_22_valid_aab_with_trailing_manifest_and_stream_diagnostics_passes(self) -> None:
        runner = RecordingRunner()
        result = verify_release.verify_artifacts(
            self.valid_apk,
            self.trailing_manifest_aab,
            self.expected,
            self.tools,
            runner=runner,
        )
        self.assertTrue(result["verified"])
        self.assertEqual(result["aab"]["signer_fingerprint_sha256"], self.fingerprint_1)
        self.assertIn(
            "is signed in JarFile but is not signed in JarInputStream",
            runner.jarsigner_output,
        )
        self.assertTrue(
            any(
                "keytool" in " ".join(command) and "-printcert" in command
                for command in runner.commands
            )
        )

    def test_23_unsigned_entry_appended_after_signing_fails(self) -> None:
        error = self.assert_verification_fails(aab_path=self.unsigned_entry_aab)
        self.assertIn("AAB contains unsigned entries or an invalid signature", str(error))

    def test_24_modified_signed_entry_fails(self) -> None:
        error = self.assert_verification_fails(aab_path=self.modified_entry_aab)
        self.assertIn("JAR signature verification failed", str(error))

    def test_25_aab_signer_fingerprint_mismatch_after_valid_signature_fails(self) -> None:
        error = self.assert_verification_fails(aab_path=self.wrong_signer_aab)
        self.assertIn("AAB signer fingerprint mismatch", str(error))


if __name__ == "__main__":
    unittest.main()
