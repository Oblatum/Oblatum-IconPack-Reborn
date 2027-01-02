#!/usr/bin/env python3
"""Verify that a store-channel APK omits root shortcut-scanning bytecode and Google Play Billing."""

from __future__ import annotations

import argparse
import subprocess
import sys
import zipfile
from pathlib import Path

FORBIDDEN_PERMISSIONS = (
    "com.android.vending.BILLING",
    "com.android.vending.CHECK_LICENSE",
    "android.permission.WRITE_EXTERNAL_STORAGE",
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.WRITE_SETTINGS",
)

FORBIDDEN_DEX_TOKENS = (
    b"RootShellCommandRunner",
    b"loadRootShortcutBitmap",
    b"dumpsys shortcut",
    b"/system/bin/dumpsys",
    b"shortcut_service/bitmaps",
    b"cat /data/system_",
    b"Ljava/lang/ProcessBuilder;",
)


def check_permissions(apk: Path, tools_dir: Path) -> list[str]:
    aapt2 = tools_dir / "aapt2"
    if not aapt2.is_file():
        raise FileNotFoundError(f"aapt2 not found under {tools_dir}")
    res = subprocess.run(
        [str(aapt2), "dump", "permissions", str(apk)],
        capture_output=True,
        text=True,
        check=True,
    )
    errors: list[str] = []
    for perm in FORBIDDEN_PERMISSIONS:
        if perm in res.stdout:
            errors.append(f"forbidden permission present in manifest: {perm}")
    return errors


def check_dex(apk: Path) -> list[str]:
    errors: list[str] = []
    dex_count = 0
    with zipfile.ZipFile(apk, "r") as zf:
        for name in sorted(zf.namelist()):
            if not (name.startswith("classes") and name.endswith(".dex")):
                continue
            dex_count += 1
            data = zf.read(name)
            for token in FORBIDDEN_DEX_TOKENS:
                if token in data:
                    errors.append(f"forbidden token {token.decode('utf-8')!r} found in {name}")
    if dex_count == 0:
        errors.append("no classes*.dex found in APK")
    return errors


def check_changelog_assets(apk: Path) -> list[str]:
    errors: list[str] = []
    with zipfile.ZipFile(apk, "r") as zf:
        for name in sorted(zf.namelist()):
            lower = name.lower()
            if lower.startswith("assets/changelog/") and "donate" in lower:
                errors.append(f"forbidden static donate banner in changelog assets: {name}")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--tools", type=Path, required=True, help="Android SDK build-tools directory")
    parser.add_argument("apk", type=Path, help="Store-channel APK to verify")
    args = parser.parse_args()

    errors = (
        check_permissions(args.apk, args.tools)
        + check_dex(args.apk)
        + check_changelog_assets(args.apk)
    )
    if errors:
        for err in errors:
            print(f"FAIL [{args.apk.name}]: {err}", file=sys.stderr)
        return 1
    print(f"OK [{args.apk.name}]: zero root shortcut-scan bytecode & zero Google BILLING permission")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
