"""Regression checks against the real semantic slot catalog, launcher filter and drawable names."""
import sys
import unittest
from pathlib import Path
from unittest.mock import patch
from xml.etree import ElementTree as ET

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import icon_variants as variants


class IconMappingsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.data = variants.catalog()
        cls.slots = cls.data["slots"]
        cls.aliases = cls.data["aliases"]
        cls.components = cls.data["components"]
        cls.root = ET.parse(variants.CATALOG).getroot()
        cls.systems = [n for n in cls.root if n.tag == "system"]
        cls.source = (variants.RES / "xml/appfilter.xml").read_bytes()
        cls.result = variants.mapped_filter(cls.source, cls.data)
        cls.profiles = dict(variants.profiles(cls.aliases))

    def test_only_reviewed_exact_components_change(self):
        self.assertGreaterEqual(len(self.slots), 20)
        self.assertGreaterEqual(len(self.components), 300)

        def untouched(raw):
            return [
                (n.tag, n.attrib)
                for n in ET.fromstring(raw)
                if variants.component(n.get("component", "")) not in self.components
            ]

        self.assertEqual(untouched(self.source), untouched(self.result))

        rows = list(ET.fromstring(self.result))
        by_comp = {}
        cal_by_comp = {}
        for node in rows:
            comp = variants.component(node.get("component", ""))
            if comp is None:
                continue
            if node.tag == "item" and "drawable" in node.attrib:
                by_comp.setdefault(comp, []).append(node.attrib)
            elif node.tag == "calendar":
                cal_by_comp.setdefault(comp, []).append(node.attrib)

        for key, spec in self.components.items():
            self.assertEqual(
                [dict(component="ComponentInfo{" + key + "}", drawable=spec["alias"])],
                by_comp.get(key),
            )
            if spec["calendar_prefix"]:
                self.assertEqual(
                    [dict(component="ComponentInfo{" + key + "}", prefix=spec["calendar_prefix"])],
                    cal_by_comp.get(key),
                )

        # Standalone cross-brand store apps must not be silently hijacked by system slots.
        self.assertNotIn("com.android.chrome/com.google.android.apps.chrome.Main", self.components)
        self.assertIn(b'xml="clock"', self.result)

    def test_icon_mask_tags_and_assets_are_preserved_and_excluded_from_picker(self):
        root = ET.fromstring(self.result)
        iconback = root.find("iconback")
        iconmask = root.find("iconmask")
        iconupon = root.find("iconupon")
        scale = root.find("scale")
        self.assertIsNotNone(iconback)
        self.assertIsNotNone(iconmask)
        self.assertIsNotNone(iconupon)
        self.assertIsNotNone(scale)
        self.assertEqual({"img1": "oblatum_icon_back"}, iconback.attrib)
        self.assertEqual({"img1": "oblatum_icon_mask"}, iconmask.attrib)
        self.assertEqual({"img1": "oblatum_icon_upon"}, iconupon.attrib)
        self.assertEqual({"factor": "0.94"}, scale.attrib)

        picker_names = {n.get("drawable") for n in ET.parse(variants.RES / "xml/drawable.xml").iter("item")}
        for res_name in ("oblatum_icon_back", "oblatum_icon_mask", "oblatum_icon_upon"):
            self.assertTrue((variants.RES / "drawable-nodpi" / f"{res_name}.png").is_file(), res_name)
            self.assertNotIn(res_name, picker_names)

    def test_each_layer_replaces_the_whole_previous_system(self):
        self.assertEqual(
            {"standard", "miui", "coloros", "coloros_alt", "oneplus", "smartisan", "samsung", "vivo", "ios"},
            set(self.profiles),
        )
        defaults = self.profiles["standard"]
        self.assertEqual("browser", defaults["ob_slot_browser"])
        self.assertEqual("miui_browser", self.profiles["miui"]["ob_slot_browser"])
        self.assertEqual("ios_browser", self.profiles["ios"]["ob_slot_browser"])
        self.assertEqual("ios_calendar_d27", self.profiles["ios"]["ob_slot_calendar_d27"])
        self.assertEqual("clock", self.profiles["oneplus"]["ob_slot_clock"])
        self.assertEqual("smartisan_clock", self.profiles["smartisan"]["ob_slot_clock"])
        self.assertEqual("miui_clock", self.profiles["miui"]["ob_slot_clock"])
        self.assertEqual("clock_static", self.profiles["standard"]["ob_slot_clock_static"])
        self.assertEqual("clock_static", self.profiles["oneplus"]["ob_slot_clock_static"])
        self.assertEqual("vivo_clock_static", self.profiles["vivo"]["ob_slot_clock_static"])
        self.assertEqual("miui_clock_static", self.profiles["miui"]["ob_slot_clock_static"])
        self.assertEqual("oppo_clock_static", self.profiles["coloros"]["ob_slot_clock_static"])
        self.assertEqual("oppo_clock_alt_static", self.profiles["coloros_alt"]["ob_slot_clock_static"])
        self.assertEqual("smartisan_clock_static", self.profiles["smartisan"]["ob_slot_clock_static"])
        self.assertEqual("samsung_clock_static", self.profiles["samsung"]["ob_slot_clock_static"])
        self.assertEqual("ios_clock_static", self.profiles["ios"]["ob_slot_clock_static"])

        # Every selectable system must completely cover every alias so switching overwrites prior systems.
        for first in self.profiles.values():
            for second in self.profiles.values():
                self.assertEqual(set(defaults), set(first))
                self.assertEqual(second, {**first, **second})

    def test_bbk_clock_uses_static_single_png_while_other_clocks_stay_dynamic(self):
        self.assertEqual(
            "ob_slot_clock_static",
            self.components["com.android.BBKClock/com.android.BBKClock.Timer"]["alias"],
        )
        self.assertEqual(
            "ob_slot_clock",
            self.components["com.android.deskclock/com.android.deskclock.DeskClock"]["alias"],
        )
        for profile, targets in self.profiles.items():
            target = targets["ob_slot_clock_static"]
            self.assertTrue(
                (variants.RES / "drawable-nodpi" / f"{target}.png").is_file(),
                f"{profile} -> {target} must be a static PNG",
            )
            self.assertFalse(
                (variants.RES / "drawable" / f"{target}.xml").is_file(),
                f"{profile} -> {target} must not be a layer-list XML",
            )
        dynamic_drawables = {
            n.get("drawable")
            for n in ET.fromstring(self.result).iter("dynamic-clock")
        }
        self.assertIn("ob_slot_clock", dynamic_drawables)
        self.assertNotIn("ob_slot_clock_static", dynamic_drawables)
        self.assertNotIn("clock_static", dynamic_drawables)

    def test_unknown_or_special_mapping_stops_generation(self):
        sample_key = next(iter(self.components))
        extra = f'<item component="ComponentInfo{{{sample_key}}}" drawable="unexpected_unreviewed"/>'
        source = self.source.replace(b"</resources>", extra.encode() + b"</resources>")
        with self.assertRaises(ValueError):
            variants.mapped_filter(source, self.data)

    def test_unreviewed_source_mismatch_fails_generation(self):
        tree = ET.parse(variants.CATALOG)
        first_comp = tree.find("./slot/component")
        first_comp.set("source", "nonexistent_source_name")
        with patch.object(ET, "parse", return_value=tree):
            unreviewed = variants.catalog()
        with self.assertRaisesRegex(ValueError, "Review source item mappings"):
            variants.mapped_filter(self.source, unreviewed)

    def test_previews_are_originals_and_at_most_nine(self):
        self.assertEqual(13, len(self.systems))
        picker_names = {n.get("drawable") for n in ET.parse(variants.RES / "xml/drawable.xml").iter("item")}

        def has_drawable(name):
            return (
                (variants.RES / "drawable-nodpi" / (name + ".png")).is_file()
                or (variants.RES / "drawable" / (name + ".xml")).is_file()
            )

        for system in self.systems:
            preview = system.get("preview").split()
            self.assertTrue(1 <= len(preview) <= 9, system.get("key"))
            self.assertEqual(len(set(preview)), len(preview), system.get("key"))
            for name in preview:
                self.assertTrue(has_drawable(name), name)

        for targets in self.profiles.values():
            for alias, name in targets.items():
                self.assertNotIn(alias, picker_names)
                self.assertTrue(has_drawable(name), name)

    def test_reject_duplicate_override_and_long_preview(self):
        tree = ET.parse(variants.CATALOG)
        miui = tree.find("./system[@key='miui']")
        first_override = miui.find("./override")
        ET.SubElement(miui, "override", dict(first_override.attrib))
        with patch.object(ET, "parse", return_value=tree), self.assertRaises(ValueError):
            variants.catalog()

        tree = ET.parse(variants.CATALOG)
        node = tree.find("./system")
        node.set("preview", " ".join(f"icon_{i}" for i in range(10)))
        with patch.object(ET, "parse", return_value=tree), self.assertRaises(ValueError):
            variants.catalog()

    def test_appfilter_path_respects_release_optimization(self):
        for name in ("res/xml/appfilter.xml", "res/hA.xml"):
            table = "resource 0x7f160000 xml/appfilter\n" + f"    () (file) {name} type=XML\n"
            self.assertEqual(name, variants.appfilter_path(table))
        with self.assertRaises(ValueError):
            variants.appfilter_path("resource 0x7f160000 xml/appfilter_other\n    () (file) res/x.xml")

    def test_generated_filenames_match_install_plan(self):
        parts = list(variants.files(self.aliases))
        expected_count = variants.LAYERS * len(self.profiles)
        self.assertEqual(expected_count, len(parts))
        self.assertEqual(len(parts), len({f for f, *_ in parts}))
        for level in range(1, variants.LAYERS + 1):
            slot = f"ob_system.l{level}"
            for key, targets in self.profiles.items():
                self.assertIn((f"{slot}.{key}.apk", "config." + slot, level, targets), parts)


if __name__ == "__main__":
    unittest.main()
