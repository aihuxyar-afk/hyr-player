#!/usr/bin/env bash
set -euo pipefail

echo "=== UyghurAI | HYR Player v1.0.0 APK Build & Security Verification ==="
python3 tests/security/static_security_audit.py
python3 tests/localization/verify_localization.py

if command -v ./gradlew >/dev/null 2>&1; then
  GRADLE_CMD="./gradlew"
elif command -v gradle >/dev/null 2>&1; then
  GRADLE_CMD="gradle"
else
  echo "خاتالىق: Gradle تېپىلمىدى. Android Studio ياكى Gradle قاچىلاڭ."
  exit 1
fi

$GRADLE_CMD testDebugUnitTest assembleDebug

mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk dist/HYR-Player-v1.0.0.apk

if command -v sha256sum >/dev/null 2>&1; then
  (cd dist && sha256sum HYR-Player-v1.0.0.apk > HYR-Player-v1.0.0.apk.sha256)
else
  (cd dist && shasum -a 256 HYR-Player-v1.0.0.apk > HYR-Player-v1.0.0.apk.sha256)
fi

echo "=== تاماملاندى! APK ۋە SHA-256 ھۆججەتلىرى dist/ ئىچىدە ==="
cat dist/HYR-Player-v1.0.0.apk.sha256
