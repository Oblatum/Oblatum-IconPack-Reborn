#!/usr/bin/env python3
"""Render GitHub Release Markdown notes directly from res/xml/changelog.xml and changelog_strings.xml.

Single source of truth: keeps GitHub Release notes, in-app changelog copy, and light/dark
visual illustrations strictly synchronized.
"""

from __future__ import annotations

import argparse
import re
from pathlib import Path
from xml.etree import ElementTree as ET

STRING_REF_RE = re.compile(r"^@string/([A-Za-z0-9_]+)$")
DEFAULT_REPO = "Oblatum/Oblatum-IconPack-Reborn"


def load_strings(path: Path) -> dict[str, str]:
    root = ET.parse(path).getroot()
    mapping: dict[str, str] = {}
    for node in root.findall("string"):
        mapping[node.attrib["name"]] = (node.text or "").strip()
    return mapping


def resolve_text(raw: str | None, strings: dict[str, str]) -> str:
    val = (raw or "").strip()
    if not val:
        return ""
    m = STRING_REF_RE.match(val)
    if m:
        key = m.group(1)
        if key not in strings:
            raise KeyError(f"Missing string key '{key}'")
        return strings[key]
    return val


def find_version(root: ET.Element, tag: str | None) -> ET.Element:
    versions = root.findall("version")
    if not versions:
        raise ValueError("No <version> entries in changelog.xml")
    if tag:
        clean = tag.strip()
        for ver in versions:
            title = (ver.attrib.get("title") or "").strip()
            if title == clean or title.lstrip("v") == clean.lstrip("v"):
                return ver
    return versions[0]


def raw_asset_url(repo: str, ref: str, rel_src: str) -> str:
    clean = rel_src.strip().lstrip("/")
    return f"https://raw.githubusercontent.com/{repo}/{ref}/app/src/main/assets/{clean}"


def render_locale_block(
    ver: ET.Element,
    strings: dict[str, str],
    repo: str,
    ref: str,
    *,
    is_zh: bool,
) -> str:
    title = (ver.attrib.get("title") or "").strip()
    date = (ver.attrib.get("date") or "").strip()
    lead = resolve_text(ver.attrib.get("lead"), strings)
    icons = ver.findall("icon")
    added = sum(1 for el in icons if (el.attrib.get("change") or "added").strip().lower() != "updated")
    updated = sum(1 for el in icons if (el.attrib.get("change") or "").strip().lower() == "updated")

    lines: list[str] = []
    if is_zh:
        meta_parts = [f"**{title}**"]
        if date:
            meta_parts.append(date)
        if added:
            meta_parts.append(f"新增 **{added}** 枚图标")
        if updated:
            meta_parts.append(f"翻新 **{updated}** 枚")
        lines.append("> " + " · ".join(meta_parts))
    else:
        meta_parts = [f"**{title}**"]
        if date:
            meta_parts.append(date)
        if added:
            meta_parts.append(f"**{added}** new icons")
        if updated:
            meta_parts.append(f"**{updated}** refined")
        lines.append("> " + " · ".join(meta_parts))

    if lead:
        lines.append("")
        lines.append(lead)

    sep = "：" if is_zh else ": "
    for child in list(ver):
        tag_name = child.tag
        if tag_name == "section":
            sec_title = resolve_text(child.attrib.get("title"), strings)
            if sec_title:
                lines.append("")
                lines.append(f"### {sec_title}")
        elif tag_name == "item":
            item_title = resolve_text(child.attrib.get("title"), strings)
            item_text = resolve_text(child.attrib.get("text"), strings)
            if item_title and item_text:
                lines.append(f"- **{item_title}**{sep}{item_text}")
            elif item_text:
                lines.append(f"- {item_text}")
            elif item_title:
                lines.append(f"- **{item_title}**")
        elif tag_name == "image":
            src = (child.attrib.get("src") or "").strip()
            dark_src = (child.attrib.get("darkSrc") or "").strip()
            caption = resolve_text(child.attrib.get("caption"), strings)
            if src:
                light_url = raw_asset_url(repo, ref, src)
                lines.append("")
                if dark_src:
                    dark_url = raw_asset_url(repo, ref, dark_src)
                    lines.append("<picture>")
                    lines.append(f'  <source media="(prefers-color-scheme: dark)" srcset="{dark_url}">')
                    lines.append(f'  <source media="(prefers-color-scheme: light)" srcset="{light_url}">')
                    lines.append(f'  <img alt="{caption or title}" src="{light_url}" width="720">')
                    lines.append("</picture>")
                else:
                    lines.append(f'<img alt="{caption or title}" src="{light_url}" width="720">')
                if caption:
                    lines.append("")
                    lines.append(f"*{caption}*")

    return "\n".join(lines).strip() + "\n"


def render_release_notes(
    code_dir: Path,
    *,
    tag: str | None = None,
    repo: str = DEFAULT_REPO,
) -> str:
    main_res = code_dir / "app" / "src" / "main" / "res"
    root = ET.parse(main_res / "xml" / "changelog.xml").getroot()
    ver = find_version(root, tag)
    ref = (tag or ver.attrib.get("title") or "master").strip()

    zh_strings = load_strings(main_res / "values-zh-rCN" / "changelog_strings.xml")
    en_strings = load_strings(main_res / "values" / "changelog_strings.xml")

    zh_md = render_locale_block(ver, zh_strings, repo, ref, is_zh=True)
    en_md = render_locale_block(ver, en_strings, repo, ref, is_zh=False)

    return (
        f"{zh_md}\n"
        "---\n\n"
        "<details>\n"
        "<summary>English Changelog</summary>\n\n"
        f"{en_md}\n"
        "</details>\n"
    )


def main() -> int:
    parser = argparse.ArgumentParser(description="Render GitHub Release notes from changelog.xml")
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[1])
    parser.add_argument("--tag", type=str, default=None, help="Release tag (e.g. v4.0.0-beta2)")
    parser.add_argument("--repo", type=str, default=DEFAULT_REPO, help="GitHub owner/repo")
    parser.add_argument("--out", type=Path, default=None, help="Optional output markdown file path")
    args = parser.parse_args()

    markdown = render_release_notes(args.root, tag=args.tag, repo=args.repo)
    if args.out:
        args.out.parent.mkdir(parents=True, exist_ok=True)
        args.out.write_text(markdown, encoding="utf-8")
    else:
        print(markdown, end="")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
