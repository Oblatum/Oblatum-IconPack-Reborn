"""Static i18n, banner asset hygiene, Home-teaser width, and version sync gates for Changelog."""
import re
import subprocess
import sys
import unittest
from pathlib import Path
from xml.etree import ElementTree as ET

CODE_DIR = Path(__file__).resolve().parents[2]
APP_DIR = CODE_DIR / "app"
MAIN_RES = APP_DIR / "src" / "main" / "res"
ASSETS_DIR = APP_DIR / "src" / "main" / "assets"
CHANGELOG_XML = MAIN_RES / "xml" / "changelog.xml"
MY_APP_KT = CODE_DIR / "buildSrc" / "src" / "main" / "java" / "MyApp.kt"
SYNC_SCRIPT = CODE_DIR / "utils" / "sync_changelog_drawable.py"
LOCALES = ("values", "values-zh-rCN", "values-zh-rTW")
CJK_RE = re.compile(r"[\u4e00-\u9fff]")
STRING_REF_RE = re.compile(r"^@string/([A-Za-z0-9_]+)$")


def _load_strings(path: Path) -> dict[str, str]:
    root = ET.parse(path).getroot()
    result: dict[str, str] = {}
    for node in root.findall("string"):
        name = node.attrib["name"]
        if name in result:
            raise AssertionError(f"Duplicate string key '{name}' in {path}")
        result[name] = (node.text or "").strip()
    return result


class ChangelogResourcesGateTest(unittest.TestCase):
    def test_trilingual_changelog_strings_parity_and_english_purity(self):
        by_locale = {loc: _load_strings(MAIN_RES / loc / "changelog_strings.xml") for loc in LOCALES}
        base_keys = set(by_locale["values"])
        self.assertGreaterEqual(len(base_keys), 25)

        for loc, mapping in by_locale.items():
            self.assertEqual(base_keys, set(mapping), f"Key mismatch in {loc}/changelog_strings.xml")
            for key, val in mapping.items():
                self.assertTrue(val, f"Empty string '{key}' in {loc}/changelog_strings.xml")

        # English default values must not leak CJK characters
        for key, val in by_locale["values"].items():
            self.assertIsNone(
                CJK_RE.search(val),
                f"CJK leaked into English default changelog_strings.xml[{key}]: {val!r}",
            )

        # Latest version Home teaser summary must stay concise so 360dp 1-line teaser won't truncate key info
        en_summary = by_locale["values"]["cl_400b2_summary"]
        cn_summary = by_locale["values-zh-rCN"]["cl_400b2_summary"]
        tw_summary = by_locale["values-zh-rTW"]["cl_400b2_summary"]
        self.assertLessEqual(len(en_summary), 38, f"EN summary too long for Home teaser: {en_summary!r}")
        self.assertLessEqual(len(cn_summary), 24, f"zh-CN summary too long for Home teaser: {cn_summary!r}")
        self.assertLessEqual(len(tw_summary), 24, f"zh-TW summary too long for Home teaser: {tw_summary!r}")

    def test_changelog_xml_references_valid_strings_and_version_matches_myapp(self):
        by_locale = {loc: _load_strings(MAIN_RES / loc / "changelog_strings.xml") for loc in LOCALES}
        root = ET.parse(CHANGELOG_XML).getroot()
        versions = root.findall("version")
        self.assertGreaterEqual(len(versions), 2)

        # Verify MyApp.kt versionName matches latest <version title="v..." />
        my_app_text = MY_APP_KT.read_text(encoding="utf-8")
        ver_code_match = re.search(r"const\s+val\s+version\s*=\s*(\d+)", my_app_text)
        ver_name_match = re.search(r'const\s+val\s+versionName\s*=\s*"([^"]+)"', my_app_text)
        self.assertIsNotNone(ver_code_match, "Could not parse MyApp.version")
        self.assertIsNotNone(ver_name_match, "Could not parse MyApp.versionName")
        self.assertGreaterEqual(int(ver_code_match.group(1)), 321)
        self.assertEqual(f"v{ver_name_match.group(1)}", versions[0].attrib.get("title", "").strip())

        # Every user-visible text attribute in changelog.xml should resolve through @string/
        for ver in versions:
            for attr in ("summary", "lead"):
                raw = ver.attrib.get(attr, "").strip()
                if not raw:
                    continue
                m = STRING_REF_RE.match(raw)
                self.assertIsNotNone(m, f"Version {ver.attrib.get('title')} @{attr} should use @string/: {raw!r}")
                key = m.group(1)
                for loc in LOCALES:
                    self.assertIn(key, by_locale[loc], f"Missing {key} in {loc}/changelog_strings.xml")

            for el in ver.findall(".//section"):
                raw = el.attrib.get("title", "").strip()
                m = STRING_REF_RE.match(raw)
                self.assertIsNotNone(m, f"<section title> must use @string/: {raw!r}")
                for loc in LOCALES:
                    self.assertIn(m.group(1), by_locale[loc])

            for el in ver.findall(".//item"):
                for attr in ("title", "text"):
                    raw = el.attrib.get(attr, "").strip()
                    if not raw:
                        continue
                    m = STRING_REF_RE.match(raw)
                    self.assertIsNotNone(m, f"<item {attr}> must use @string/: {raw!r}")
                    for loc in LOCALES:
                        self.assertIn(m.group(1), by_locale[loc])

            for el in ver.findall(".//image"):
                raw = el.attrib.get("caption", "").strip()
                if not raw:
                    continue
                m = STRING_REF_RE.match(raw)
                self.assertIsNotNone(m, f"<image caption> must use @string/: {raw!r}")
                for loc in LOCALES:
                    self.assertIn(m.group(1), by_locale[loc])

    def test_changelog_assets_bidirectional_paired_and_no_static_donate_banner(self):
        root = ET.parse(CHANGELOG_XML).getroot()
        referenced: set[str] = set()
        for img in root.findall(".//image"):
            src = (img.attrib.get("src") or "").strip().lstrip("/")
            dark = (img.attrib.get("darkSrc") or "").strip().lstrip("/")
            self.assertTrue(src, "Empty src in <image>")
            self.assertTrue(dark, f"Missing darkSrc pair for changelog image {src}")
            self.assertNotIn("donate", src.lower(), f"Static donate banner forbidden: {src}")
            self.assertNotIn("donate", dark.lower(), f"Static donate banner forbidden: {dark}")
            for rel in (src, dark):
                self.assertTrue((ASSETS_DIR / rel).is_file(), f"Missing changelog asset: assets/{rel}")
                referenced.add(rel)

        changelog_dir = ASSETS_DIR / "changelog"
        on_disk = {f"changelog/{p.name}" for p in changelog_dir.iterdir() if p.is_file()}
        for rel in on_disk:
            self.assertNotIn("donate", rel.lower(), f"Static donate asset left on disk: {rel}")
        self.assertEqual(referenced, on_disk, f"Orphan or missing changelog assets: diff={referenced ^ on_disk}")

    def test_sync_changelog_drawable_check_passes(self):
        res = subprocess.run(
            [sys.executable, str(SYNC_SCRIPT), "--root", str(CODE_DIR), "--check"],
            capture_output=True,
            text=True,
            check=False,
        )
        self.assertEqual(
            res.returncode,
            0,
            f"sync_changelog_drawable.py --check failed:\nstdout={res.stdout}\nstderr={res.stderr}",
        )

    def test_render_release_notes_matches_latest_changelog_and_images(self):
        sys.path.insert(0, str(CODE_DIR / "scripts"))
        import render_release_notes

        md = render_release_notes.render_release_notes(CODE_DIR, tag="v4.0.0-beta2")
        self.assertNotIn("@string/", md)
        self.assertIn("**v4.0.0-beta2**", md)
        self.assertIn("v4_beta2_showcase_light.webp", md)
        self.assertIn("v4_beta2_showcase_dark.webp", md)
        self.assertIn("v4_beta2_systems_light.webp", md)
        self.assertIn("v4_beta2_redesign_light.webp", md)
        self.assertIn("v4_beta2_craft_light.webp", md)
        self.assertIn("<summary>English Changelog</summary>", md)
        en_part = md.split("<summary>English Changelog</summary>", 1)[1]
        self.assertIsNone(CJK_RE.search(en_part), "CJK leaked into English release notes section")


if __name__ == "__main__":
    unittest.main()
