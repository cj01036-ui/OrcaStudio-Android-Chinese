#!/usr/bin/env python3
"""Check the app language table against its Android resources and desktop catalogs.

Usage:
  python3 android/scripts/check_i18n.py --mode ui
  python3 android/scripts/check_i18n.py --mode full

The UI mode works without the OrcaSlicer submodule. The full mode also verifies that every
registered desktop catalog exists and covers all singular, non-fuzzy English source strings.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

import pack_resources

FORMAT_RE = re.compile(
    r"%(?:(?P<arg>\d+)\$)?"
    r"(?P<flags>[-#+ 0,(]*)"
    r"(?P<width>\d+)?"
    r"(?:\.(?P<precision>\d+))?"
    r"(?P<conv>[bBhHsScCdoxXeEfgGaAtTn%])"
)
PLURAL_CATEGORIES = {"zero", "one", "two", "few", "many", "other"}


def limit(items, max_items: int = 12) -> str:
    items = sorted(items)
    shown = ", ".join(items[:max_items])
    if len(items) > max_items:
        shown += f", ... (+{len(items) - max_items})"
    return shown


def load_resources(directory: Path, label: str, errors: list[str]) -> tuple[dict, dict]:
    strings: dict[str, tuple[str, bool]] = {}
    plurals: dict[str, dict[str, str]] = {}
    if not directory.is_dir():
        errors.append(f"{label}: missing resource directory {directory}")
        return strings, plurals
    files = sorted(directory.glob("*.xml"))
    if not files:
        errors.append(f"{label}: no XML resources in {directory}")
        return strings, plurals
    for path in files:
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError as exc:
            errors.append(f"{label}: cannot parse {path}: {exc}")
            continue
        for elem in root.findall("string"):
            if elem.get("translatable") == "false":
                continue
            name = elem.get("name")
            if not name:
                errors.append(f"{label}: string without a name in {path}")
                continue
            if name in strings:
                errors.append(f"{label}: duplicate string {name}")
                continue
            text = "".join(elem.itertext())
            formatted = elem.get("formatted") != "false"
            strings[name] = (text, formatted)
        for elem in root.findall("plurals"):
            if elem.get("translatable") == "false":
                continue
            name = elem.get("name")
            if not name:
                errors.append(f"{label}: plurals without a name in {path}")
                continue
            if name in plurals:
                errors.append(f"{label}: duplicate plurals {name}")
                continue
            items: dict[str, str] = {}
            for item in elem.findall("item"):
                quantity = item.get("quantity")
                if not quantity:
                    errors.append(f"{label}: plural {name} has an item without quantity")
                    continue
                if quantity in items:
                    errors.append(f"{label}: plural {name} has duplicate quantity {quantity}")
                    continue
                items[quantity] = "".join(item.itertext())
            plurals[name] = items
    return strings, plurals


def format_signature(text: str) -> tuple:
    """Normalize Java/Android format placeholders.

    Argument indexes are made explicit so reordering a translation with positional placeholders
    is accepted while a wrong argument type/count is rejected.
    """
    specs: list[tuple[int, str]] = []
    ordinary = 1
    for match in FORMAT_RE.finditer(text):
        conversion = match.group("conv")
        arg = match.group("arg")
        if conversion == "%" and not arg:
            continue
        if conversion in ("%", "n"):
            specs.append((0, conversion))
            continue
        index = int(arg) if arg else ordinary
        if not arg:
            ordinary += 1
        specs.append((index, conversion))
    return tuple(sorted(specs))


def check_strings(base: dict, target: dict, lang: str, errors: list[str], warnings: list[str]) -> None:
    for name, (base_text, base_formatted) in base.items():
        item = target.get(name)
        if item is None:
            errors.append(f"{lang}: missing string {name}")
            continue
        target_text, target_formatted = item
        if base_formatted and not target_formatted:
            errors.append(f"{lang}: string {name} disables formatting")
            continue
        if base_formatted and format_signature(base_text) != format_signature(target_text):
            errors.append(f"{lang}: string {name} format placeholders differ")
    for name in target:
        if name not in base:
            warnings.append(f"{lang}: extra string {name} is not in the English base")


def check_plurals(
    base: dict,
    target: dict,
    required: set[str],
    lang: str,
    errors: list[str],
    warnings: list[str],
) -> None:
    for name, base_items in base.items():
        target_items = target.get(name)
        if target_items is None:
            errors.append(f"{lang}: missing plurals {name}")
            continue
        for quantity in sorted(required):
            if quantity not in target_items:
                errors.append(f"{lang}: plurals {name} is missing quantity {quantity}")
        for quantity, target_text in target_items.items():
            base_text = base_items.get(quantity) or base_items.get("other")
            if base_text is not None and format_signature(base_text) != format_signature(target_text):
                errors.append(f"{lang}: plurals {name}[{quantity}] format placeholders differ")
    for name in target:
        if name not in base:
            warnings.append(f"{lang}: extra plurals {name} is not in the English base")


def reference_po_ids(path: Path) -> set[str]:
    """Singular, non-fuzzy msgids from the English source catalog."""
    ids: set[str] = set()
    msgid: str | None = None
    target: str | None = None
    fuzzy = False
    plural = False

    def flush() -> None:
        nonlocal msgid, target, fuzzy, plural
        if msgid and not fuzzy and not plural:
            ids.add(msgid)
        msgid = None
        target = None
        fuzzy = False
        plural = False

    for line in path.read_text(encoding="utf-8").splitlines():
        if line.startswith("#,"):
            fuzzy = "fuzzy" in line
        elif line.startswith("msgid "):
            flush()
            msgid = pack_resources.unquote(line[6:])
            target = "id"
        elif line.startswith("msgid_plural"):
            plural = True
            target = None
        elif line.startswith("msgstr"):
            target = "str"
        elif line.startswith('"') and target == "id":
            msgid += pack_resources.unquote(line)
        elif not line.strip():
            flush()
    flush()
    return ids


def validate_manifest(manifest: dict, errors: list[str], warnings: list[str]) -> tuple[str | None, list[dict]]:
    if not isinstance(manifest, dict):
        errors.append("languages.json: root must be an object")
        return None, []
    default_id = manifest.get("default")
    raw_languages = manifest.get("languages")
    if not isinstance(default_id, str) or not default_id:
        errors.append("languages.json: default must be a non-empty id")
        default_id = None
    if not isinstance(raw_languages, list) or not raw_languages:
        errors.append("languages.json: languages must be a non-empty array")
        return default_id, []

    seen_ids: set[str] = set()
    seen_tags: set[str] = set()
    seen_android: set[str] = set()
    entries: list[dict] = []
    for index, raw in enumerate(raw_languages):
        where = f"languages[{index}]"
        if not isinstance(raw, dict):
            errors.append(f"{where}: must be an object")
            continue
        entry = dict(raw)
        for field in ("id", "label", "tag", "android"):
            value = entry.get(field)
            if not isinstance(value, str) or not value:
                errors.append(f"{where}: {field} must be a non-empty string")
        entry_id = entry.get("id")
        label = entry.get("label")
        tag = entry.get("tag")
        android = entry.get("android")
        if isinstance(entry_id, str):
            if entry_id == "system":
                errors.append(f"{where}: system is a synthetic option, not a manifest entry")
            if entry_id in seen_ids:
                errors.append(f"languages.json: duplicate id {entry_id}")
            seen_ids.add(entry_id)
        if isinstance(tag, str):
            normalized_tag = tag.casefold()
            if normalized_tag in seen_tags:
                errors.append(f"languages.json: duplicate tag {tag}")
            seen_tags.add(normalized_tag)
        if isinstance(android, str):
            if android in seen_android:
                errors.append(f"languages.json: duplicate android qualifier {android}")
            seen_android.add(android)
        engine = entry.get("engine")
        if engine is not None and (not isinstance(engine, str) or not engine):
            errors.append(f"{where}: engine must be null or a non-empty string")
        hms = entry.get("hms")
        if hms is not None and (not isinstance(hms, str) or not hms):
            errors.append(f"{where}: hms must be null or a non-empty string")
        plurals = entry.get("plurals")
        if not isinstance(plurals, list) or not plurals:
            errors.append(f"{where}: plurals must be a non-empty array")
        elif any(not isinstance(q, str) for q in plurals):
            errors.append(f"{where}: plurals must contain only strings")
        else:
            if len(set(plurals)) != len(plurals):
                errors.append(f"{where}: plurals contains duplicates")
            unknown = sorted(set(plurals) - PLURAL_CATEGORIES)
            if unknown:
                errors.append(f"{where}: unknown plural categories {', '.join(unknown)}")
            if "other" not in plurals:
                errors.append(f"{where}: plurals must include other")
        entries.append(entry)

    if default_id is not None:
        default = next((e for e in entries if e.get("id") == default_id), None)
        if default is None:
            errors.append(f"languages.json: default id {default_id} is not in languages")
        else:
            default_tag = default.get("tag")
            if isinstance(default_tag, str) and default_tag.lower().split("-")[0] != "en":
                errors.append(f"languages.json: default language must be English, got {default_tag}")
            if default.get("engine") is not None:
                errors.append("languages.json: the English default must not have a desktop catalog")
        for entry in entries:
            if entry.get("id") == default_id:
                continue
            if not isinstance(entry.get("engine"), str):
                errors.append(f"languages.json: {entry.get('id')} needs an engine catalog")
            if entry.get("hms") is None:
                warnings.append(f"{entry.get('id')}: no HMS mapping; Bambu messages fall back to English")
    return default_id, entries


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mode", choices=("ui", "full"), default="ui")
    parser.add_argument(
        "--root",
        type=Path,
        default=Path(__file__).resolve().parents[2],
        help="repository root (default: parents of android/scripts)",
    )
    args = parser.parse_args()
    root = args.root.resolve()
    res_root = root / "android/app/src/main/res"
    manifest_path = root / "android/app/src/main/assets/languages.json"
    errors: list[str] = []
    warnings: list[str] = []

    try:
        manifest = json.loads(manifest_path.read_text(encoding="utf-8-sig"))
    except (OSError, json.JSONDecodeError) as exc:
        print(f"i18n check failed: cannot read {manifest_path}: {exc}", file=sys.stderr)
        return 1

    default_id, entries = validate_manifest(manifest, errors, warnings)
    base_strings, base_plurals = load_resources(res_root / "values", "English base", errors)
    registered_android = {
        entry["android"]
        for entry in entries
        if isinstance(entry.get("android"), str)
    }
    present_android = {
        path.name.removeprefix("values-")
        for path in res_root.glob("values-*")
        if path.is_dir()
    }
    for extra in sorted(present_android - registered_android):
        warnings.append(
            f"values-{extra} is present but not registered; the manifest-driven locale filters "
            "keep it out of builds"
        )

    base_count = len(base_strings)
    for entry in entries:
        entry_id = entry.get("id")
        if not isinstance(entry_id, str):
            continue
        is_default = entry_id == default_id
        if is_default:
            strings, plurals = base_strings, base_plurals
        else:
            android = entry.get("android")
            if not isinstance(android, str) or not android:
                continue
            strings, plurals = load_resources(res_root / f"values-{android}", entry_id, errors)
        raw_plurals = entry.get("plurals")
        required_plurals = (
            {quantity for quantity in raw_plurals if isinstance(quantity, str)}
            if isinstance(raw_plurals, list)
            else set()
        )
        check_strings(base_strings, strings, entry_id, errors, warnings)
        check_plurals(base_plurals, plurals, required_plurals, entry_id, errors, warnings)
        print(
            f"{entry_id}: {len(strings)}/{base_count} strings, "
            f"{len(plurals)}/{len(base_plurals)} plural groups"
        )

    if args.mode == "full":
        i18n_root = root / "src-orca/localization/i18n"
        reference_path = i18n_root / "en/OrcaSlicer_en.po"
        if not reference_path.is_file():
            errors.append(f"English desktop catalog not found at {reference_path} (is the submodule checked out?)")
        else:
            reference_ids = reference_po_ids(reference_path)
            for entry in entries:
                engine = entry.get("engine")
                if not isinstance(engine, str) or not engine:
                    continue
                po_path = i18n_root / engine / f"OrcaSlicer_{engine}.po"
                if not po_path.is_file():
                    errors.append(f"{entry.get('id')}: desktop catalog not found: {po_path}")
                    continue
                catalog = pack_resources.parse_po(po_path)
                missing = reference_ids - set(catalog)
                if missing:
                    errors.append(
                        f"{entry.get('id')}: {len(missing)} English strings have no desktop translation: "
                        f"{limit(missing)}"
                    )
                print(f"{entry.get('id')}: desktop catalog {engine} ({len(catalog)} entries)")

    for warning in warnings:
        print(f"warning: {warning}")
    if errors:
        print(f"i18n check failed ({args.mode}): {len(errors)} error(s)", file=sys.stderr)
        for error in errors[:40]:
            print(f"  {error}", file=sys.stderr)
        if len(errors) > 40:
            print(f"  ... and {len(errors) - 40} more", file=sys.stderr)
        return 1
    print(f"i18n check passed ({args.mode})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
