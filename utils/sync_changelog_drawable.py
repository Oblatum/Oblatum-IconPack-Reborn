#!/usr/bin/env python3
"""Synchronize New and Update in drawable.xml from the latest <version> in changelog.xml,
sync assets/drawable.xml and values/icon_pack.xml, and audit appname.xml coverage.

Usage (from code/ directory):
    python3 utils/sync_changelog_drawable.py
    python3 utils/sync_changelog_drawable.py --check
"""

from __future__ import annotations

import argparse
from pathlib import Path
from xml.etree import ElementTree as ET
from xml.sax.saxutils import escape

START_MARK = "<!-- oblatum autoPack location start -->"
END_MARK = "<!-- oblatum autoPack location end -->"


def parse_latest_changelog_drawables(changelog_path: Path) -> tuple[str, list[str]]:
    root = ET.parse(changelog_path).getroot()
    versions = root.findall("version")
    if not versions:
        return "", []
    # Match runtime behavior (IconsCategoriesFragment / MiuixHomeContent): select the first
    # release that actually contains <icon> entries so text-only hotfixes don't wipe Recent.
    for version in versions:
        title = (version.attrib.get("title") or "").strip()
        seen: set[str] = set()
        drawables: list[str] = []
        for icon in version.findall(".//icon"):
            name = (icon.attrib.get("drawable") or "").strip()
            if name and name not in seen:
                seen.add(name)
                drawables.append(name)
        if drawables:
            return title, drawables
    return (versions[0].attrib.get("title") or "").strip(), []


def collect_disk_drawables(res: Path) -> set[str]:
    found: set[str] = set()
    for d in res.iterdir():
        if not d.is_dir() or not d.name.startswith("drawable") or "night" in d.name:
            continue
        for f in d.iterdir():
            if f.is_file() and f.suffix.lower() in (".png", ".webp", ".xml", ".jpg", ".jpeg"):
                found.add(f.stem)
    return found


def sync_drawable_recent(drawable_text: str, recent_drawables: list[str]) -> str:
    if START_MARK not in drawable_text or END_MARK not in drawable_text:
        raise ValueError(f"Missing {START_MARK} / {END_MARK} markers in drawable.xml")
    before, rest = drawable_text.split(START_MARK, 1)
    _, after = rest.split(END_MARK, 1)
    block = "\n".join(f'\t\t<item drawable="{escape(d)}" />' for d in recent_drawables)
    middle = f"\n{block}\n\t\t" if block else "\n\t\t"
    return f"{before}{START_MARK}{middle}{END_MARK}{after}"


def parse_appfilter_targets(
    appfilter_path: Path,
    variants_path: Path | None = None,
) -> dict[str, set[str]]:
    """Map lowercased package and component keys in appfilter.xml to their target drawable names.

    When blueprint_icon_variants.xml is provided, also records the build-time ob_slot_* alias
    each variant component compiles to so icon_pack collision checks cover packaged APKs too.
    """
    if not appfilter_path.is_file():
        raise FileNotFoundError(f"Missing required appfilter.xml: {appfilter_path}")
    targets: dict[str, set[str]] = {}
    root = ET.parse(appfilter_path).getroot()
    for el in root.findall("item"):
        comp = (el.attrib.get("component") or "").strip()
        drawable = (el.attrib.get("drawable") or "").strip()
        if not drawable or not (comp.startswith("ComponentInfo{") and comp.endswith("}")):
            continue
        inner = comp[14:-1].lower()
        targets.setdefault(inner, set()).add(drawable)
        pkg = inner.split("/", 1)[0]
        targets.setdefault(pkg, set()).add(drawable)
    if variants_path is not None and variants_path.is_file():
        vroot = ET.parse(variants_path).getroot()
        for slot in vroot.findall("slot"):
            slot_alias = (slot.attrib.get("alias") or "").strip()
            for comp_el in slot.findall("component"):
                name = (comp_el.attrib.get("name") or "").strip().lower()
                alias = (comp_el.attrib.get("alias") or slot_alias).strip()
                if not name or not alias:
                    continue
                targets.setdefault(name, set()).add(alias)
                pkg = name.split("/", 1)[0]
                targets.setdefault(pkg, set()).add(alias)
    return targets


def filter_coloros_icon_pack_drawables(
    drawables: list[str],
    appfilter_targets: dict[str, set[str]],
) -> list[str]:
    """Return drawables safe to expose in <string-array name="icon_pack">.

    ColorOS OplusIconPackUtil reads array/theme_iconpack or array/icon_pack before appfilter.xml
    and synthesizes a package key by replacing '_' with '.'. Exclude any drawable whose synthetic
    key would shadow an appfilter.xml package/component mapped to a different drawable.
    """
    safe: list[str] = []
    for d in sorted(set(drawables)):
        dotted = d.replace("_", ".").lower()
        candidates = [dotted]
        if "." in dotted:
            candidates.append(dotted.rsplit(".", 1)[0])
        conflict = any(
            key in appfilter_targets and appfilter_targets[key] != {d}
            for key in candidates
        )
        if not conflict:
            safe.append(d)
    return safe


def build_icon_pack_xml(
    drawables: list[str],
    appfilter_targets: dict[str, set[str]] | None = None,
) -> str:
    sorted_drawables = sorted(set(drawables))
    coloros_picker_drawables = (
        filter_coloros_icon_pack_drawables(sorted_drawables, appfilter_targets)
        if appfilter_targets is not None
        else sorted_drawables
    )
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<resources xmlns:tools="http://schemas.android.com/tools" tools:ignore="MissingTranslation">',
        '    <string-array name="icons_preview">',
    ]
    for d in sorted_drawables:
        lines.append(f"        <item>{escape(d)}</item>")
    lines.append("    </string-array>")
    lines.append("")
    lines.append('    <!-- Also read by ColorOS OplusIconPackUtil and legacy icon pickers -->')
    lines.append('    <string-array name="icon_pack">')
    for d in coloros_picker_drawables:
        lines.append(f"        <item>{escape(d)}</item>")
    lines.append("    </string-array>")
    lines.append("</resources>")
    lines.append("")
    return "\n".join(lines)


def audit_changelog_images(changelog_path: Path, assets: Path, res: Path) -> tuple[list[str], list[str]]:
    root = ET.parse(changelog_path).getroot()
    missing: list[str] = []
    referenced_assets: set[Path] = set()
    drawable_dirs = [p for p in res.iterdir() if p.is_dir() and p.name.startswith("drawable")]
    for version in root.findall("version"):
        for tag in ("image", "illustration"):
            for el in version.findall(f".//{tag}"):
                for attr in ("src", "asset", "drawable", "darkSrc", "dark_src", "darkDrawable"):
                    raw = (el.attrib.get(attr) or "").strip().lstrip("/")
                    if not raw:
                        continue
                    candidates: list[Path] = []
                    if "/" in raw:
                        candidates.append(assets / raw)
                        if "." not in Path(raw).name:
                            candidates.append(assets / f"{raw}.webp")
                    elif raw.lower().endswith(".webp") or "." in raw:
                        candidates.append(assets / "changelog" / raw)
                        candidates.append(assets / raw)
                    else:
                        candidates.append(assets / "changelog" / f"{raw}.webp")
                        candidates.append(assets / f"{raw}.webp")
                    matched = next((p for p in candidates if p.is_file()), None)
                    if matched is not None:
                        referenced_assets.add(matched.resolve())
                        continue
                    stem = Path(raw).stem
                    found_drawable = any(
                        (d / f"{stem}.webp").is_file()
                        for d in drawable_dirs
                    )
                    if not found_drawable:
                        missing.append(raw)

    unused: list[str] = []
    changelog_asset_dir = assets / "changelog"
    if changelog_asset_dir.is_dir():
        for file_path in sorted(changelog_asset_dir.iterdir()):
            if file_path.is_file() and file_path.resolve() not in referenced_assets:
                unused.append(f"changelog/{file_path.name}")
    return sorted(set(missing)), unused


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Oblatum code/ directory")
    parser.add_argument("--check", action="store_true", help="Verify sync without modifying files")
    args = parser.parse_args(argv)

    res = args.root / "app/src/main/res"
    assets = args.root / "app/src/main/assets"
    changelog_path = res / "xml/changelog.xml"
    drawable_path = res / "xml/drawable.xml"
    assets_drawable_path = assets / "drawable.xml"
    appfilter_path = res / "xml/appfilter.xml"
    assets_appfilter_path = assets / "appfilter.xml"
    variants_path = res / "xml/blueprint_icon_variants.xml"
    icon_pack_path = res / "values/icon_pack.xml"

    version_title, recent_drawables = parse_latest_changelog_drawables(changelog_path)
    drawable_text = drawable_path.read_text(encoding="utf-8")
    # Strip the auto-generated New and Update block before checking catalog membership, and
    # verify referenced drawables actually exist on disk.
    stripped_drawable = sync_drawable_recent(drawable_text, [])
    existing_catalog = {
        el.attrib["drawable"].strip()
        for el in ET.fromstring(stripped_drawable).findall("item")
        if el.attrib.get("drawable", "").strip()
    }
    disk_drawables = collect_disk_drawables(res)

    missing_in_catalog = [d for d in recent_drawables if d not in existing_catalog]
    if missing_in_catalog:
        print(f"err: changelog {version_title} references unknown drawables: {missing_in_catalog[:10]}")
        return 2
    missing_on_disk = [d for d in sorted(existing_catalog | set(recent_drawables)) if d not in disk_drawables]
    if missing_on_disk:
        print(f"err: drawables missing on disk under res/drawable*: {missing_on_disk[:10]}")
        return 2

    synced_drawable = sync_drawable_recent(drawable_text, recent_drawables)
    synced_root = ET.fromstring(synced_drawable)
    all_drawables = sorted(
        {
            el.attrib["drawable"].strip()
            for el in synced_root.findall("item")
            if el.attrib.get("drawable", "").strip()
        }
    )
    # Enforce zero overlap between All and trailing Icon Packs category
    cat_items: dict[str, set[str]] = {}
    cur_cat: str | None = None
    for el in synced_root:
        if el.tag == "category":
            cur_cat = (el.attrib.get("title") or "").strip()
            cat_items.setdefault(cur_cat, set())
        elif el.tag == "item" and cur_cat is not None:
            name = (el.attrib.get("drawable") or "").strip()
            if name:
                cat_items[cur_cat].add(name)
    all_icon_packs_overlap = sorted(cat_items.get("All", set()) & cat_items.get("Icon Packs", set()))
    appfilter_text = appfilter_path.read_text(encoding="utf-8")
    appfilter_targets = parse_appfilter_targets(appfilter_path, variants_path)
    synced_icon_pack = build_icon_pack_xml(all_drawables, appfilter_targets)

    # Audit appname.xml coverage and entity escaping across all shipped locales
    missing_names = {}
    double_escaped_names: dict[str, list[str]] = {}
    missing_appname_files: list[str] = []
    for rel in ("xml/appname.xml", "xml-zh/appname.xml", "xml-zh-rCN/appname.xml", "xml-zh-rTW/appname.xml"):
        p = res / rel
        if not p.exists():
            missing_appname_files.append(rel)
            continue
        mapped: set[str] = set()
        bad_escaped: list[str] = []
        for el in ET.parse(p).getroot().findall("item"):
            dname = (el.attrib.get("drawable") or "").strip()
            label = (el.attrib.get("name") or "").strip()
            if dname and label:
                mapped.add(dname)
                if any(tok in label for tok in ("&amp;", "&lt;", "&gt;", "&quot;", "&apos;")):
                    bad_escaped.append(f"{dname}={label!r}")
        missing = [d for d in all_drawables if d not in mapped]
        if missing:
            missing_names[rel] = missing
        if bad_escaped:
            double_escaped_names[rel] = bad_escaped

    missing_images, unused_images = audit_changelog_images(changelog_path, assets, res)

    if args.check:
        dirty = []
        if synced_drawable != drawable_text:
            dirty.append("res/xml/drawable.xml (New and Update out of sync with changelog.xml)")
        if not assets_drawable_path.exists() or assets_drawable_path.read_text(encoding="utf-8") != synced_drawable:
            dirty.append("assets/drawable.xml")
        if not assets_appfilter_path.exists() or assets_appfilter_path.read_text(encoding="utf-8") != appfilter_text:
            dirty.append("assets/appfilter.xml (out of sync with res/xml/appfilter.xml)")
        if not icon_pack_path.exists() or icon_pack_path.read_text(encoding="utf-8") != synced_icon_pack:
            dirty.append("res/values/icon_pack.xml")
        if missing_images:
            dirty.append(f"missing changelog webp images: {missing_images[:5]}")
        if unused_images:
            dirty.append(f"unused orphan changelog assets: {unused_images[:5]}")
        if all_icon_packs_overlap:
            dirty.append(f"All overlaps Icon Packs ({len(all_icon_packs_overlap)}): {all_icon_packs_overlap[:5]}")
        if missing_appname_files:
            dirty.append(f"missing appname files: {missing_appname_files}")
        if dirty or missing_names or double_escaped_names:
            for d in dirty:
                print(f"out-of-sync: {d}")
            for rel, miss in missing_names.items():
                print(f"missing-names ({rel}): {len(miss)} e.g. {miss[:5]}")
            for rel, bad in double_escaped_names.items():
                print(f"double-escaped-names ({rel}): {len(bad)} e.g. {bad[:5]}")
            return 1
        print(f"OK: {version_title} ({len(recent_drawables)} recent icons), {len(all_drawables)} total icons, 100% appname coverage")
        return 0

    drawable_path.write_text(synced_drawable, encoding="utf-8")
    assets_drawable_path.write_text(synced_drawable, encoding="utf-8")
    assets_appfilter_path.write_text(appfilter_text, encoding="utf-8")
    icon_pack_path.write_text(synced_icon_pack, encoding="utf-8")
    print(f"Synced {version_title}: {len(recent_drawables)} recent icons -> drawable.xml, assets/drawable.xml, assets/appfilter.xml, icon_pack.xml")
    if missing_images:
        print(f"warn: changelog references missing webp images: {missing_images[:5]}")
    if unused_images:
        print(f"warn: unused orphan changelog assets: {unused_images[:5]}")
    if missing_appname_files:
        print(f"warn: missing appname files: {missing_appname_files}")
    for rel, miss in missing_names.items():
        print(f"warn: {rel} missing {len(miss)} names: {miss[:5]}")
    for rel, bad in double_escaped_names.items():
        print(f"warn: {rel} has double-escaped XML entities: {bad[:5]}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
