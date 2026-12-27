"""Generate launcher XML and signed, resources-only splits from the app's linked R.txt."""

import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile
from xml.parsers import expat

RES = Path(__file__).resolve().parents[1] / "app/src/main/res"
CATALOG = RES / "xml/blueprint_icon_variants.xml"
LAYERS = 6
CALENDAR_DAYS = tuple(range(1, 32))


def require(ok, message):
    if not ok:
        raise ValueError(message)


def check_name(value, label="resource"):
    require(bool(value) and bool(re.fullmatch(r"[a-z][a-z0-9_]*", value)), f"Invalid {label}: {value}")


def check_component(value):
    require(bool(value) and bool(re.fullmatch(r"[\w.]+/[\w.$]+", value)) and "/." not in value,
            f"Invalid component: {value}")


def catalog():
    """Parse semantic <slot> + <system><override> definitions (and legacy <icon> rows)."""
    slots = {}       # slot_id -> dict(aliases=set, calendar_prefix=str|None, calendar_standard_prefix=str|None)
    aliases = {}     # alias -> dict(standard=str, overrides={}, slot=str, is_calendar_day=bool)
    components = {}  # component -> dict(alias=str, sources=set, calendar_prefix=str|None, calendar_source_prefix=str|None)
    systems = set()
    brands = set()
    previews = {}

    def register_alias(alias_name, standard_name, slot_id, is_calendar_day=False):
        check_name(alias_name, "alias")
        check_name(standard_name, "standard")
        if alias_name in aliases:
            existing = aliases[alias_name]
            require(existing["standard"] == standard_name and existing["slot"] == slot_id
                    and existing["is_calendar_day"] == is_calendar_day,
                    f"Inconsistent alias {alias_name}")
        else:
            aliases[alias_name] = dict(
                standard=standard_name,
                overrides={},
                slot=slot_id,
                is_calendar_day=is_calendar_day,
            )
        slots[slot_id]["aliases"].add(alias_name)

    root = ET.parse(CATALOG).getroot()
    require(root.tag == "variants", f"Unexpected root tag: {root.tag}")

    # Pass 1: parse <slot> declarations
    for node in root:
        if node.tag != "slot":
            continue
        slot_id = node.get("id", "")
        check_name(slot_id, "slot id")
        require(slot_id not in slots, f"Duplicate slot: {slot_id}")
        slot_alias = node.get("alias", "")
        slot_standard = node.get("standard", "")
        cal_prefix = node.get("calendar_prefix")
        cal_std_prefix = node.get("calendar_standard_prefix")
        require(bool(cal_prefix) == bool(cal_std_prefix),
                f"calendar_prefix and calendar_standard_prefix must be paired on slot {slot_id}")
        if cal_prefix:
            check_name(cal_prefix, "calendar_prefix")
            check_name(cal_std_prefix, "calendar_standard_prefix")

        slots[slot_id] = dict(
            aliases=set(),
            calendar_prefix=cal_prefix,
            calendar_standard_prefix=cal_std_prefix,
        )
        if cal_prefix:
            for day in CALENDAR_DAYS:
                register_alias(f"{cal_prefix}{day}", f"{cal_std_prefix}{day}", slot_id, is_calendar_day=True)

        count = 0
        for child in node:
            require(child.tag == "component", f"Unexpected tag in slot {slot_id}: {child.tag}")
            comp_name = child.get("name", "")
            check_component(comp_name)
            require(comp_name not in components, f"Duplicate component across slots: {comp_name}")

            comp_alias = child.get("alias") or slot_alias
            comp_standard = child.get("standard") or slot_standard
            source_attr = child.get("source")
            if source_attr is not None:
                sources = set(source_attr.split())
                require(bool(sources) and all(re.fullmatch(r"[a-z][a-z0-9_]*", s) for s in sources),
                        f"Invalid source on {comp_name}: {source_attr}")
            else:
                sources = {comp_standard}

            require(bool(comp_alias) and bool(comp_standard),
                    f"Missing alias or standard for {comp_name} in slot {slot_id}")
            register_alias(comp_alias, comp_standard, slot_id)

            uses_calendar = child.get("calendar") == "true"
            require(not uses_calendar or bool(cal_prefix),
                    f"Component {comp_name} enables calendar on non-calendar slot {slot_id}")
            components[comp_name] = dict(
                alias=comp_alias,
                sources=sources,
                calendar_prefix=cal_prefix if uses_calendar else None,
                calendar_source_prefix=cal_std_prefix if uses_calendar else None,
            )
            count += 1
        require(count > 0, f"Empty slot: {slot_id}")

    # Pass 2: parse <system> declarations
    for system in root:
        if system.tag == "slot":
            continue
        key = system.get("key", "")
        require(system.tag == "system" and re.fullmatch(r"[a-z][a-z0-9_]*", key)
                and key not in systems, f"Invalid or duplicate system: {key}")
        systems.add(key)
        preview = system.get("preview", "").split()
        require(1 <= len(preview) <= 9 and len(preview) == len(set(preview)), key)
        previews[key] = preview
        require(system.get("title") and system.get("subtitle"), f"Missing labels for {key}")
        for brand in system.get("brands", "").split():
            require(brand not in brands, f"Duplicate manufacturer {brand}")
            brands.add(brand)

        seen_slots = set()
        for node in system:
            require(key != "standard", f"Default system cannot declare overrides: {key}")
            if node.tag == "override":
                slot_id = node.get("slot", "")
                variant = node.get("variant", "")
                variant_cal_prefix = node.get("calendar_prefix")
                require(slot_id in slots, f"Unknown slot {slot_id} in system {key}")
                require(slot_id not in seen_slots, f"Duplicate override for slot {slot_id} in {key}")
                seen_slots.add(slot_id)
                check_name(variant, "variant")
                if variant_cal_prefix:
                    check_name(variant_cal_prefix, "calendar_prefix")
                    require(bool(slots[slot_id]["calendar_prefix"]),
                            f"calendar_prefix override on non-calendar slot {slot_id}")

                changed = False
                for alias_name in sorted(slots[slot_id]["aliases"]):
                    info = aliases[alias_name]
                    if info["is_calendar_day"] and variant_cal_prefix:
                        day_suffix = alias_name[len(slots[slot_id]["calendar_prefix"]):]
                        target = f"{variant_cal_prefix}{day_suffix}"
                    else:
                        target = variant
                    if target != info["standard"]:
                        require(key not in info["overrides"], f"Duplicate override {alias_name} for {key}")
                        info["overrides"][key] = target
                        changed = True
                require(changed, f"No-op override for slot {slot_id} in system {key}")
            elif node.tag == "icon":
                # Backward-compatible legacy per-component row
                row = node.attrib
                comp_name = row["component"]
                check_component(comp_name)
                for attr in ("alias", "standard", "variant"):
                    check_name(row[attr], attr)
                require(row["standard"] != row["variant"] and row.get("source") in (None, "standard"),
                        comp_name)
                slot_id = row["alias"]
                if slot_id not in slots:
                    slots[slot_id] = dict(aliases=set(), calendar_prefix=None, calendar_standard_prefix=None)
                register_alias(row["alias"], row["standard"], slot_id)
                if comp_name not in components:
                    components[comp_name] = dict(
                        alias=row["alias"],
                        sources={row["standard"]},
                        calendar_prefix=None,
                        calendar_source_prefix=None,
                    )
                comp = components[comp_name]
                require(comp["alias"] == row["alias"]
                        and aliases[comp["alias"]]["standard"] == row["standard"]
                        and key not in aliases[comp["alias"]]["overrides"],
                        f"Inconsistent legacy slot {comp_name}")
                aliases[comp["alias"]]["overrides"][key] = row["variant"]
                if "source" not in row:
                    comp["sources"].add(row["variant"])
            else:
                require(False, f"Unexpected tag in system {key}: {node.tag}")

    names = {name for info in aliases.values()
             for name in [info["standard"], *info["overrides"].values()]}
    previews_flat = {name for values in previews.values() for name in values}
    require(all(re.fullmatch(r"[a-z][a-z0-9_]*", n) for n in previews_flat), "Invalid preview")
    require("standard" in systems and aliases and components and not (set(aliases) & (names | previews_flat)),
            "Invalid catalog")
    profile_list = list(profiles(aliases))
    require(len({tuple(sorted(targets.items())) for _, targets in profile_list}) == len(profile_list),
            "Two selectable systems resolve to identical resources")
    return dict(slots=slots, aliases=aliases, components=components)


def profiles(aliases):
    """Static-only systems resolve to the default resources without another signed file."""
    keys = sorted({key for info in aliases.values() for key in info["overrides"]})
    for key in ["standard", *keys]:
        yield key, {alias: info["overrides"].get(key, info["standard"])
                    for alias, info in sorted(aliases.items())}


def component(value):
    match = re.fullmatch(r"ComponentInfo\{([^/{}\s]+)/([^/{}\s]+)\}", value.strip())
    if not match:
        return None
    package, activity = match.groups()
    return package + "/" + (package if activity.startswith(".") else "") + activity


def mapped_filter(source, data):
    """Edit only the target items and calendar tags. Keep comments and all other mappings byte-for-byte."""
    components = data["components"]
    edits = []
    found_items = {key: set() for key in components}
    found_calendars = {key: set() for key in components}
    parser = expat.ParserCreate()

    def visit(tag, attrs):
        key = component(attrs.get("component", ""))
        if key not in components:
            return
        comp = components[key]
        if tag == "item" and "xml" in attrs and "drawable" not in attrs:
            # Preserve legacy launcher dynamic xml mappings (e.g. xml="clock"/"calendar"/"weather").
            return
        start = parser.CurrentByteIndex
        end = source.index(b">", start) + 1
        require(source[start:end].endswith(b"/>"), f"Expected empty element for {key}")
        if tag == "item":
            require(set(attrs) == {"component", "drawable"},
                    f"Review dynamic or non-standard item mapping for {key}: {attrs}")
            new = b""
            if not found_items[key]:
                new = f'<item component="ComponentInfo{{{key}}}" drawable="{comp["alias"]}" />'.encode()
            found_items[key].add(attrs["drawable"])
            edits.append((start, end, new))
        elif tag == "calendar":
            require(bool(comp["calendar_prefix"]) and set(attrs) == {"component", "prefix"},
                    f"Unexpected calendar mapping for {key}: {attrs}")
            new = b""
            if not found_calendars[key]:
                new = (f'<calendar component="ComponentInfo{{{key}}}" '
                       f'prefix="{comp["calendar_prefix"]}" />').encode()
            found_calendars[key].add(attrs["prefix"])
            edits.append((start, end, new))
        else:
            require(False, f"Unexpected element <{tag}> for {key}")

    parser.StartElementHandler = visit
    parser.Parse(source, True)
    for key, comp in components.items():
        require(found_items[key] == comp["sources"],
                f"Review source item mappings for {key}: got {found_items[key]}, expected {comp['sources']}")
        expected_cal = {comp["calendar_source_prefix"]} if comp["calendar_source_prefix"] else set()
        require(found_calendars[key] == expected_cal,
                f"Review calendar mappings for {key}: got {found_calendars[key]}, expected {expected_cal}")
    for start, end, new in reversed(edits):
        source = source[:start] + new + source[end:]
    return source


def put(path, data):
    path.parent.mkdir(exist_ok=True, parents=True)
    path.write_bytes(data)


def prepare(args):
    data = catalog()
    filtered = mapped_filter((RES / "xml/appfilter.xml").read_bytes(), data)
    put(args.res / "xml/appfilter.xml", filtered)
    put(args.assets / "appfilter.xml", filtered)
    put(args.assets / "drawable.xml", (RES / "xml/drawable.xml").read_bytes())
    values = ET.Element("resources")
    ET.SubElement(values, "integer", name="icon_variant_layers").text = str(LAYERS)
    for alias, info in sorted(data["aliases"].items()):
        item = ET.SubElement(values, "item", type="drawable", name=alias)
        item.text = "@drawable/" + info["standard"]
    put(args.res / "values/icon_aliases.xml", ET.tostring(values))
    for language, label in (
        ("values", "Oblatum Preview"),
        ("values-zh-rCN", "糯米纸预览版"),
        ("values-zh-rTW", "糯米紙預覽版"),
    ):
        preview = args.res / language / "preview_label.xml"
        if args.preview:
            put(preview, f'<resources><string name="app_name">{label}</string></resources>'.encode())
        elif preview.is_file():
            preview.unlink()


def run(*cmd):
    return subprocess.check_output(list(map(str, cmd)), encoding="utf-8")


def tool(tools, name):
    if os.name == "nt":
        name += ".bat" if name == "apksigner" else ".exe"
    return tools / name


def files(aliases):
    # A layer is a complete set of overrides. Each system uses the same Android
    # split name at this level, so switching systems always costs one write.
    for level in range(1, LAYERS + 1):
        slot = f"ob_system.l{level}"
        for key, targets in profiles(aliases):
            yield f"{slot}.{key}.apk", "config." + slot, level, targets


def ids_from_symbols(symbols):
    return dict(re.findall(r"^int drawable (\w+) (0x[0-9a-fA-F]+)$", symbols, re.MULTILINE))


def build(args):
    data = catalog()
    aliases = data["aliases"]
    ids = ids_from_symbols(args.symbols.read_text(encoding="utf-8"))
    names = sorted({name for _, targets in profiles(aliases)
                    for name in [*targets, *targets.values()]})
    previews = {n for system in ET.parse(CATALOG).getroot()
                if system.tag == "system" for n in system.get("preview").split()}
    for name in set(names) | previews:
        require(name in ids and int(ids[name], 16) > 0, f"Missing linked drawable {name}")
    aapt = tool(args.tools, "aapt2")
    args.out.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as temp:
        root = Path(temp)
        table = root / "base.apk"
        stable = root / "stable.txt"
        stable.write_text("".join(f"{args.package}:drawable/{n} = {ids[n]}\n" for n in names))
        manifest = root / "AndroidManifest.xml"
        compiled = root / "res.zip"
        android = "http://schemas.android.com/apk/res/android"

        def link(folder, out, split=None):
            # Leave uses-sdk to the base. AAPT2 would otherwise strip the first v23 qualifier.
            extra = f' split="{split}"' if split else ""
            manifest.write_text(f'<manifest xmlns:android="{android}" package="{args.package}" '
                                f'android:versionCode="{args.version}"{extra}>'
                                '<application android:hasCode="false"/></manifest>')
            run(aapt, "compile", "--dir", folder, "-o", compiled)
            imports = ["-I", table] if split else []
            run(aapt, "link", "-I", args.platform, *imports, "--manifest", manifest,
                "--stable-ids", stable, "--no-resource-removal", "-o", out, compiled)

        # Import only the linked target IDs. No PNG, application code or key is copied.
        stubs = ET.Element("resources")
        for name in names:
            ET.SubElement(stubs, "item", name=name, type="drawable").text = "@null"
        put(root / "base/values/ids.xml", ET.tostring(stubs))
        link(root / "base", table)
        staged = root / "signed"
        staged.mkdir()
        for filename, split, level, targets in files(aliases):
            folder = root / filename / "res"
            item = ET.Element("resources")
            for alias, target in targets.items():
                ET.SubElement(item, "item", type="drawable", name=alias).text = "@drawable/" + target
            put(folder / f"values-v{22 + level}/icon.xml", ET.tostring(item))
            link(folder, root / "raw.apk", split)
            run(tool(args.tools, "zipalign"), "-f", "4", root / "raw.apk", root / "aligned.apk")
            run(tool(args.tools, "apksigner"), "sign", "--ks", args.store, "--ks-key-alias",
                args.key_alias, "--ks-pass", "env:SIGNING_STORE_PASSWORD", "--key-pass",
                "env:SIGNING_KEY_PASSWORD", "--min-sdk-version", args.min_sdk,
                "--v4-signing-enabled", "false", "--out", staged / filename, root / "aligned.apk")
            entry = run(aapt, "dump", "resources", staged / filename)
            check_entries(entry, ids, targets, level)
        # Replace stale layers only inside this task's generated output directory.
        variants = args.out / "variants"
        if variants.is_dir():
            shutil.rmtree(variants)
        shutil.copytree(staged, variants)


def check_entries(entry, ids, targets, level):
    actual = re.findall(r"resource (0x\w+) (?:[\w.]+:)?drawable/(\w+)\s+"
                        r"\(v(\d+)\) @(0x\w+)", entry)
    expected = [(ids[name], name, str(22 + level), ids[target]) for name, target in targets.items()]
    require(sorted(actual) == sorted(expected), f"Unexpected split references at layer {level}")


def appfilter_path(table):
    # Release resource optimization shortens file paths while retaining resource names.
    match = re.search(r"resource 0x\w+ (?:[\w.]+:)?xml/appfilter\s+"
                      r"\(\) \(file\) (res/\S+\.xml)\b", table)
    require(match, "No default xml/appfilter resource in APK")
    return match[1]


def verify(args):
    data = catalog()
    aliases = data["aliases"]
    components = data["components"]
    aapt = tool(args.tools, "aapt2")
    expected = {file for file, *_ in files(aliases)}

    def certificate(path):
        log = run(tool(args.tools, "apksigner"), "verify", "--min-sdk-version", args.min_sdk,
                  "--print-certs", path)
        return re.search(r"certificate SHA-256 digest: (\w+)", log).group(1)

    def identity(path):
        line = run(aapt, "dump", "badging", path).splitlines()[0]
        return dict(re.findall(r"(\w+)='([^']*)'", line))

    signer = certificate(args.apk)
    base = identity(args.apk)
    manifest = run(aapt, "dump", "xmltree", args.apk, "--file", "AndroidManifest.xml")
    require(not re.search(r'android:testOnly[^=]*=true', manifest),
            "testOnly prevents self-updates. Build an installable APK with assembleDebug or assembleRelease.")
    table = run(aapt, "dump", "resources", args.apk)
    ids = {name: value for value, name in
           re.findall(r"resource (0x\w+) (?:[\w.]+:)?drawable/(\w+)", table)}
    for system in ET.parse(CATALOG).getroot():
        if system.tag != "system":
            continue
        for name in system.get("preview").split():
            require(name in ids, f"Missing preview icon {name}")
    xml = run(aapt, "dump", "xmltree", args.apk, "--file", appfilter_path(table))
    entries = re.split(r"(?m)^\s*E: ", xml)
    with zipfile.ZipFile(args.apk) as package, tempfile.TemporaryDirectory() as tmp:
        require(package.read("assets/appfilter.xml") ==
                mapped_filter((RES / "xml/appfilter.xml").read_bytes(), data), "Unexpected appfilter")
        require(package.read("assets/drawable.xml") == (RES / "xml/drawable.xml").read_bytes(),
                "Picker catalog changed")
        require({f for f in package.namelist() if f.startswith("assets/variants/")} ==
                {"assets/variants/" + f for f in expected}, "Incorrect embedded split list")
        # Verify compiled appfilter item & calendar mappings
        item_counts = {}
        cal_counts = {}
        for entry in entries:
            if re.match(r"item\b", entry) and 'A: drawable=' in entry:
                comp_m = re.search(r'A: component="ComponentInfo\{([^}]+)\}"', entry)
                draw_m = re.search(r'A: drawable="([^"]+)"', entry)
                if comp_m and draw_m:
                    item_counts.setdefault(comp_m.group(1), []).append(draw_m.group(1))
            elif re.match(r"calendar\b", entry):
                comp_m = re.search(r'A: component="ComponentInfo\{([^}]+)\}"', entry)
                pref_m = re.search(r'A: prefix="([^"]+)"', entry)
                if comp_m and pref_m:
                    cal_counts.setdefault(comp_m.group(1), []).append(pref_m.group(1))
        for key, comp in components.items():
            require(item_counts.get(key) == [comp["alias"]],
                    f"Unexpected compiled item mapping for {key}: {item_counts.get(key)}")
            if comp["calendar_prefix"]:
                require(cal_counts.get(key) == [comp["calendar_prefix"]],
                        f"Unexpected compiled calendar mapping for {key}: {cal_counts.get(key)}")
        # Verify every alias exists with its standard default in base APK
        for alias, info in aliases.items():
            standard = info["standard"]
            require(alias in ids and standard in ids, f"Missing alias or standard in APK: {alias} -> {standard}")
            require(re.search(rf'resource {ids[alias]} (?:[\w.]+:)?drawable/{alias}[^\n]*'
                              rf'\s+\(\) @(?:{ids[standard]}|drawable/{standard})\b', table),
                    f"Wrong default {alias}")
        # Verify every split APK
        for filename, name, level, targets in files(aliases):
            file = Path(tmp) / filename
            file.write_bytes(package.read("assets/variants/" + filename))
            meta = identity(file)
            require(meta.get("split") == name and meta["name"] == base["name"] and
                    meta["versionCode"] == base["versionCode"] and certificate(file) == signer,
                    f"Invalid split identity: {filename}")
            with zipfile.ZipFile(file) as part:
                require({p for p in part.namelist() if not p.startswith("META-INF/")} ==
                        {"AndroidManifest.xml", "resources.arsc"}, filename)
            check_entries(run(aapt, "dump", "resources", file), ids, targets, level)
    print(f'OK {base["name"]} v{base["versionCode"]}: {len(data["slots"])} slots, '
          f'{len(components)} components, {len(aliases)} aliases, '
          f'{len(expected)} signed splits match the final APK')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    cmd = parser.add_subparsers(required=True)
    gen = cmd.add_parser("prepare")
    gen.add_argument("--res", type=Path, required=True)
    gen.add_argument("--assets", type=Path, required=True)
    gen.add_argument("--preview", action="store_true")
    gen.set_defaults(action=prepare)
    make = cmd.add_parser("build")
    check = cmd.add_parser("verify")
    for sub in (make, check):
        sub.add_argument("--tools", type=Path, required=True)
        sub.add_argument("--min-sdk", type=int, default=24)
    for path in ("platform", "symbols", "out", "store"):
        make.add_argument("--" + path, type=Path, required=True)
    make.add_argument("--package", required=True)
    make.add_argument("--version", type=int, required=True)
    make.add_argument("--key-alias", required=True)
    make.set_defaults(action=build)
    check.add_argument("apk", type=Path)
    check.set_defaults(action=verify)
    args = parser.parse_args()
    args.action(args)


if __name__ == "__main__":
    main()
