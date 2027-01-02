#!/usr/bin/env python3
"""Regenerate app/src/main/res/values/icon_pack.xml (icons_preview + ColorOS-safe icon_pack)
from app/src/main/res/xml/drawable.xml using the single source of truth in sync_changelog_drawable.py.
"""

from __future__ import annotations

import sys
from pathlib import Path
from xml.etree import ElementTree as ET

UTILS_DIR = Path(__file__).resolve().parent
if str(UTILS_DIR) not in sys.path:
    sys.path.insert(0, str(UTILS_DIR))

from sync_changelog_drawable import build_icon_pack_xml, parse_appfilter_targets


def main() -> int:
    root = Path.cwd()
    res = root / "app/src/main/res"
    drawable_path = res / "xml/drawable.xml"
    appfilter_path = res / "xml/appfilter.xml"
    variants_path = res / "xml/blueprint_icon_variants.xml"
    iconpack_path = res / "values/icon_pack.xml"

    if not drawable_path.is_file():
        print("没有找到 drawable.xml，请确认当前工作目录为图标包根目录，其中应该包含 gradle, app 文件夹。")
        return 1

    drawables = sorted(
        {
            (el.attrib.get("drawable") or "").strip()
            for el in ET.parse(drawable_path).getroot().findall("item")
            if (el.attrib.get("drawable") or "").strip()
        }
    )
    appfilter_targets = parse_appfilter_targets(appfilter_path, variants_path)
    iconpack_path.write_text(build_icon_pack_xml(drawables, appfilter_targets), encoding="utf-8")
    print(iconpack_path)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
