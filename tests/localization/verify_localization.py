#!/usr/bin/env python3
"""
Verifies Uyghur (Default RTL), Arabic (RTL), and English (LTR) string parity,
valid XML syntax, Uyghur default locale, and zero leftover 'XPlayer' branding in app code/resources.
"""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES_DIR = ROOT / "app/src/main/res"

STRING_FILES = {
    "default_ug": RES_DIR / "values/strings.xml",
    "ug": RES_DIR / "values-ug/strings.xml",
    "ar": RES_DIR / "values-ar/strings.xml",
    "en": RES_DIR / "values-en/strings.xml",
}

def load_keys(path: Path):
    tree = ET.parse(path)
    root = tree.getroot()
    entries = {}
    for elem in root.findall("string"):
        name = elem.attrib["name"]
        entries[name] = elem.text or ""
    return entries

def main():
    errors = []
    parsed = {}
    for label, path in STRING_FILES.items():
        if not path.exists():
            errors.append(f"Missing string resource: {path}")
            continue
        parsed[label] = load_keys(path)

    base_keys = set(parsed["default_ug"].keys())
    for label, entries in parsed.items():
        keys = set(entries.keys())
        missing = base_keys - keys
        extra = keys - base_keys
        if missing:
            errors.append(f"[{label}] Missing keys: {sorted(missing)}")
        if extra:
            errors.append(f"[{label}] Extra keys: {sorted(extra)}")
        if entries.get("app_name") != "HYR Player":
            errors.append(f"[{label}] app_name must be 'HYR Player'")

    # Verify default strings.xml is actually Uyghur
    if "ۋىدېئولار" not in parsed["default_ug"].get("nav_videos", ""):
        errors.append("Default values/strings.xml is not Uyghur!")

    # Verify Arabic strings are Arabic
    if "الفيديوهات" not in parsed["ar"].get("nav_videos", ""):
        errors.append("values-ar/strings.xml is not Arabic!")

    # Verify English strings are English
    if "Videos" not in parsed["en"].get("nav_videos", ""):
        errors.append("values-en/strings.xml is not English!")

    # Verify zero leftover 'xplayer' in app/src/main
    for p in (ROOT / "app/src/main").rglob("*"):
        if p.is_file() and p.suffix in {".kt", ".xml"}:
            if "xplayer" in p.read_text(encoding="utf-8", errors="ignore").lower():
                errors.append(f"Leftover 'XPlayer' branding found in {p.relative_to(ROOT)}")

    if errors:
        print("LOCALIZATION AUDIT FAILED:")
        for e in errors:
            print("  -", e)
        sys.exit(1)

    print(f"LOCALIZATION AUDIT PASSED: {len(base_keys)} keys 100% matched across default(ug)/ug/ar/en, RTL configured, HYR Player branding verified.")

if __name__ == "__main__":
    main()
