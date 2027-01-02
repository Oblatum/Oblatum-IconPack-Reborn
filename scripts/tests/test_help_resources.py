"""Static i18n, anti-zombie fallback, and store-channel compliance gates for Help FAQ resources."""
import re
import unittest
from pathlib import Path
from xml.etree import ElementTree as ET

APP_DIR = Path(__file__).resolve().parents[2] / "app"
MAIN_RES = APP_DIR / "src" / "main" / "res"
STORE_RES = APP_DIR / "src" / "store" / "res"
LOCALES = ("values", "values-zh-rCN", "values-zh-rTW")
PLACEHOLDER_RE = re.compile(r"%(?:\d+\$)?[sd]")

OUTDATED_BLACKLIST = (
    "sd 卡",
    "sd卡",
    "sd card",
    "google play",
    "play 商店",
    "play 商城",
    "导航抽屉",
    "導覽抽屜",
    "navigation drawer",
    "115%",
    "120%",
    "修改或删除设备",
    "修改或刪除裝置",
    "modify or delete",
    "us@oblatum.art",
    "muzei",
)

ALL_CHANNEL_HELP_FORBIDDEN = (
    "py 小店",
    "py小店",
    "py shop",
    "qr.alipay.com",
)

STORE_FORBIDDEN = (
    "hyperchanger",
    "global icon pack",
    "全局图标包",
    "全域圖示包",
    "xposed",
    "lsposed",
    "root",
    "快捷方式扫描",
    "捷徑掃描",
    "google play",
    "py 小店",
    "py小店",
    "py shop",
    "qr.alipay.com",
    "github.com/coldp",
    "github.com/richardluo0",
)

HARDCODED_EMAILS = (
    "oblatum@qq.com",
    "me@pzhown.cn",
    "us@oblatum.art",
)


def _load_strings(path: Path) -> dict[str, str]:
    root = ET.parse(path).getroot()
    result: dict[str, str] = {}
    for node in root.findall("string"):
        name = node.attrib["name"]
        if name in result:
            raise AssertionError(f"Duplicate string key '{name}' in {path}")
        result[name] = (node.text or "").strip()
    return result


def _load_help_extra_texts(locale: str) -> list[str]:
    texts: list[str] = []
    merged_arrays: dict[str, list[str]] = {}
    merged_strings: dict[str, str] = {}
    for base in (MAIN_RES, STORE_RES):
        xml_path = base / locale / "extra_channels_setup.xml"
        if not xml_path.is_file():
            continue
        root = ET.parse(xml_path).getroot()
        for node in root.findall("string"):
            name = node.attrib.get("name", "")
            if name.startswith("help_extra_"):
                merged_strings[name] = (node.text or "").strip()
        for node in root.findall("string-array"):
            name = node.attrib.get("name", "")
            if name.startswith("help_extra_"):
                merged_arrays[name] = [(item.text or "").strip() for item in node.findall("item")]
    texts.extend(merged_strings.values())
    for items in merged_arrays.values():
        texts.extend(items)
    return texts


class HelpResourcesGateTest(unittest.TestCase):
    def test_trilingual_help_keys_non_empty_and_placeholders_match(self):
        main_by_locale = {loc: _load_strings(MAIN_RES / loc / "help_strings.xml") for loc in LOCALES}
        base_keys = set(main_by_locale["values"])
        self.assertGreaterEqual(len(base_keys), 45)

        for loc, mapping in main_by_locale.items():
            self.assertEqual(base_keys, set(mapping), f"Key mismatch in main/{loc}/help_strings.xml")
            for key, val in mapping.items():
                self.assertTrue(val, f"Empty value for '{key}' in main/{loc}/help_strings.xml")
                expected_ph = PLACEHOLDER_RE.findall(main_by_locale["values"][key])
                actual_ph = PLACEHOLDER_RE.findall(val)
                self.assertEqual(
                    expected_ph,
                    actual_ph,
                    f"Placeholder mismatch for '{key}' in main/{loc}/help_strings.xml",
                )

        store_by_locale = {loc: _load_strings(STORE_RES / loc / "help_strings.xml") for loc in LOCALES}
        store_base_keys = set(store_by_locale["values"])
        self.assertTrue(store_base_keys, "store help_strings.xml must override Xiaomi keys")
        self.assertTrue(
            store_base_keys.issubset(base_keys),
            f"store help_strings.xml contains unknown keys: {store_base_keys - base_keys}",
        )
        for loc, mapping in store_by_locale.items():
            self.assertEqual(store_base_keys, set(mapping), f"Key mismatch in store/{loc}/help_strings.xml")
            for key, val in mapping.items():
                self.assertTrue(val, f"Empty value for '{key}' in store/{loc}/help_strings.xml")
                expected_ph = PLACEHOLDER_RE.findall(main_by_locale["values"][key])
                actual_ph = PLACEHOLDER_RE.findall(val)
                self.assertEqual(
                    expected_ph,
                    actual_ph,
                    f"Placeholder mismatch for '{key}' in store/{loc}/help_strings.xml",
                )

    def test_no_blueprint_legacy_array_override_or_super_fallback(self):
        for xml_file in (APP_DIR / "src").rglob("*.xml"):
            if "drawable" in xml_file.parts:
                continue
            text = xml_file.read_text(encoding="utf-8", errors="ignore")
            self.assertNotIn('name="questions"', text, f"Legacy questions array found in {xml_file}")
            self.assertNotIn('name="answers"', text, f"Legacy answers array found in {xml_file}")
            self.assertNotIn("icon_refresh_faq_", text, f"Orphan icon_refresh_faq key left in {xml_file}")

        help_activity = (
            APP_DIR
            / "src"
            / "main"
            / "kotlin"
            / "com"
            / "oblatum"
            / "iconpack"
            / "ui"
            / "miuix"
            / "OblatumHelpActivity.kt"
        ).read_text(encoding="utf-8")
        self.assertNotIn(
            "super.loadHelpItems()",
            help_activity,
            "OblatumHelpActivity must never inherit Blueprint legacy questions/answers",
        )

    def test_all_channels_ban_outdated_2016_terms_and_py_shop(self):
        for base in (MAIN_RES, STORE_RES):
            for loc in LOCALES:
                xml_path = base / loc / "help_strings.xml"
                for key, val in _load_strings(xml_path).items():
                    lower = val.lower()
                    for banned in OUTDATED_BLACKLIST + ALL_CHANNEL_HELP_FORBIDDEN:
                        self.assertNotIn(
                            banned,
                            lower,
                            f"Forbidden term '{banned}' found in {xml_path} key '{key}'",
                        )

    def test_store_merged_help_body_keywords_and_extra_channels_are_compliant(self):
        for loc in LOCALES:
            merged = _load_strings(MAIN_RES / loc / "help_strings.xml")
            merged.update(_load_strings(STORE_RES / loc / "help_strings.xml"))
            for key, val in merged.items():
                lower = val.lower()
                for banned in STORE_FORBIDDEN:
                    self.assertNotIn(
                        banned,
                        lower,
                        f"Store-forbidden term '{banned}' leaked in merged store/{loc} key '{key}'",
                    )
            for extra_text in _load_help_extra_texts(loc):
                lower = extra_text.lower()
                for banned in STORE_FORBIDDEN:
                    self.assertNotIn(
                        banned,
                        lower,
                        f"Store-forbidden term '{banned}' leaked in help_extra ({loc}): {extra_text}",
                    )

    def test_no_hardcoded_emails_and_email_placeholder_wired(self):
        blueprint_setup = _load_strings(MAIN_RES / "values" / "blueprint_setup.xml")
        self.assertTrue(blueprint_setup.get("email"), "blueprint_setup.xml must define non-empty @string/email")

        for base in (MAIN_RES, STORE_RES):
            for loc in LOCALES:
                xml_path = base / loc / "help_strings.xml"
                strings = _load_strings(xml_path)
                for key, val in strings.items():
                    lower = val.lower()
                    for email in HARDCODED_EMAILS:
                        self.assertNotIn(
                            email,
                            lower,
                            f"Hardcoded email '{email}' found in {xml_path} key '{key}'; use %1$s instead",
                        )
                if base == MAIN_RES:
                    self.assertIn(
                        "%1$s",
                        strings["oblatum_faq_request_icons_a"],
                        f"Expected %1$s email placeholder in main/{loc}/help_strings.xml",
                    )


if __name__ == "__main__":
    unittest.main()
