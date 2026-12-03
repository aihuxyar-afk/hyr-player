$ErrorActionPreference = "Stop"
Write-Host "=== UyghurAI | HYR Player v1.0.0 APK Build & Security Verification ==="

python tests/security/static_security_audit.py
python tests/localization/verify_localization.py

if (Test-Path ".\gradlew.bat") {
    .\gradlew.bat testDebugUnitTest assembleDebug
} else {
    gradle testDebugUnitTest assembleDebug
}

New-Item -ItemType Directory -Force -Path dist | Out-Null
Copy-Item "app\build\outputs\apk\debug\app-debug.apk" "dist\HYR-Player-v1.0.0.apk" -Force

$hash = (Get-FileHash "dist\HYR-Player-v1.0.0.apk" -Algorithm SHA256).Hash.ToLower()
"$hash  HYR-Player-v1.0.0.apk" | Out-File -Encoding utf8 "dist\HYR-Player-v1.0.0.apk.sha256"

Write-Host "=== تاماملاندى! APK ۋە SHA-256 ھۆججىتى تەييار ==="
Get-Content "dist\HYR-Player-v1.0.0.apk.sha256"
