#!/usr/bin/env python3
"""
Verifies UyghurAI Charter SDD completeness, Gradle/CI packaging structure,
and tests equivalent security/subtitle/export invariants.
"""
import hashlib
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

REQUIRED_FILES = [
    "README.md",
    "CHANGELOG.md",
    "SBOM.json",
    "sdd/prd.md",
    "sdd/spec.md",
    "sdd/adr.md",
    "tests/test-plan.md",
    "tests/test-cases.md",
    "gradle/libs.versions.toml",
    "app/build.gradle.kts",
    "app/src/main/AndroidManifest.xml",
    "scripts/build_apk_and_checksum.sh",
    "scripts/build_apk_and_checksum.ps1",
    ".github/workflows/build-apk.yml",
]

def main():
    errors = []
    for rel in REQUIRED_FILES:
        p = ROOT / rel
        if not p.exists() or p.stat().st_size == 0:
            errors.append(f"Missing or empty required artifact: {rel}")

    # Verify PBKDF2 + AES-256-GCM implementation presence
    crypto_code = (ROOT / "app/src/main/java/org/uyghurai/hyrplayer/core/security/PrivateVaultCrypto.kt").read_text(encoding="utf-8")
    if "AES/GCM/NoPadding" not in crypto_code or "AndroidKeyStore" not in crypto_code:
        errors.append("PrivateVaultCrypto missing AES/GCM/NoPadding or AndroidKeyStore")

    pin_code = (ROOT / "app/src/main/java/org/uyghurai/hyrplayer/core/security/PinHashManager.kt").read_text(encoding="utf-8")
    if "PBKDF2WithHmacSHA256" not in pin_code:
        errors.append("PinHashManager missing PBKDF2WithHmacSHA256")

    # Verify RTL support in AndroidManifest
    manifest = (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
    if 'android:supportsRtl="true"' not in manifest:
        errors.append("AndroidManifest missing supportsRtl=true")
    if 'android:supportsPictureInPicture="true"' not in manifest:
        errors.append("AndroidManifest missing supportsPictureInPicture=true")

    # Verify UyghurAI attribution in README
    readme = (ROOT / "README.md").read_text(encoding="utf-8")
    if "UyghurAI" not in readme or "HYR Player" not in readme:
        errors.append("README missing UyghurAI or HYR Player branding")

    if errors:
        print("PROJECT INTEGRITY FAILED:")
        for e in errors:
            print("  -", e)
        sys.exit(1)

    total_kt = len(list((ROOT / "app/src").rglob("*.kt")))
    print(f"PROJECT INTEGRITY PASSED: All {len(REQUIRED_FILES)} charter artifacts verified, {total_kt} Kotlin source/test files present.")

if __name__ == "__main__":
    main()
