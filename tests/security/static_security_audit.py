#!/usr/bin/env python3
"""
UyghurAI Enterprise Charter v2.0 — Static Security, Zero-Telemetry & SBOM Audit
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCAN_DIRS = [
    ROOT / "app" / "src" / "main",
    ROOT / "gradle",
    ROOT / "app" / "build.gradle.kts",
    ROOT / "build.gradle.kts",
    ROOT / "settings.gradle.kts",
]

BANNED_CHINESE_VENDORS = [
    "aliyun", "alibaba", "tencent", "qcloud", "baidu", "bytedance", "pangle",
    "huawei", "hms", "umeng", "jpush", "getui", "xiaomi", "mipush",
    "deepseek", "qwen", "tongyi", "ernie", "wenxin", "zhipu", "chatglm", "moonshot", "minimax"
]

BANNED_NETWORK_OR_TRACKING = [
    "android.permission.INTERNET",
    "HttpURLConnection",
    "okhttp3",
    "retrofit2",
    "firebase-analytics",
    "play-services-ads",
    "admob",
    "appsflyer",
    "adjust.com",
    "facebook.ads",
    "eval(",
    "Runtime.getRuntime().exec",
    ".env"
]

def iter_files():
    for target in SCAN_DIRS:
        if target.is_file():
            yield target
        elif target.is_dir():
            for p in target.rglob("*"):
                if p.is_file() and p.suffix in {".kt", ".java", ".xml", ".kts", ".toml", ".pro", ".json"}:
                    yield p

def main():
    violations = []
    scanned = 0
    for file_path in iter_files():
        scanned += 1
        rel = file_path.relative_to(ROOT)
        text = file_path.read_text(encoding="utf-8", errors="ignore")
        non_comment_lines = [
            ln for ln in text.splitlines()
            if not ln.strip().startswith("<!--") and not ln.strip().startswith("//") and not ln.strip().startswith("*")
        ]
        code_only = "\n".join(non_comment_lines)
        lower = code_only.lower()

        for vendor in BANNED_CHINESE_VENDORS:
            if re.search(rf"\b{re.escape(vendor)}\b", lower):
                violations.append(f"[CHINESE_VENDOR] {rel}: matched '{vendor}'")

        for token in BANNED_NETWORK_OR_TRACKING:
            if token.lower() in lower:
                violations.append(f"[FORBIDDEN_TOKEN] {rel}: matched '{token}'")

    manifest = (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
    if re.search(r'<uses-permission[^>]*android\.permission\.INTERNET', manifest):
        violations.append("[MANIFEST] INTERNET permission must NOT be declared")

    sbom_path = ROOT / "SBOM.json"
    if not sbom_path.exists():
        violations.append("[SBOM] SBOM.json missing")
    else:
        sbom = json.loads(sbom_path.read_text(encoding="utf-8"))
        att = sbom.get("securityAttestation", {})
        if att.get("chineseSdksCount") != 0 or att.get("internetPermissionPresent") is not False:
            violations.append("[SBOM] Security attestation failed")
        for comp in sbom.get("components", []):
            if comp.get("networkRequired"):
                violations.append(f"[SBOM] Component requires network: {comp.get('name')}")

    if violations:
        print("SECURITY AUDIT FAILED:")
        for v in violations:
            print("  -", v)
        sys.exit(1)

    print(f"SECURITY AUDIT PASSED: {scanned} files scanned, 0 violations, 0 Chinese SDKs/APIs, 0 network permissions, SBOM verified.")

if __name__ == "__main__":
    main()
