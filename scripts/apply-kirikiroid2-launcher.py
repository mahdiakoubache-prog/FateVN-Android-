#!/usr/bin/env python3
"""Apply the generic Android launcher overlay to a pinned Kirikiroid2 checkout.

This overlay changes only Android app identity and the launcher entry point.
It deliberately does not modify Kirikiroid2's VFS, XP3 search paths, scripts,
plugins, or game-specific startup behavior.
"""
from __future__ import annotations

import argparse
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ANDROID)


def a(name: str) -> str:
    return f"{{{ANDROID}}}{name}"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("engine", type=Path, help="Root of the checked-out Kirikiroid2 source")
    parser.add_argument(
        "--overlay",
        type=Path,
        default=Path(__file__).resolve().parents[1] / "integration/kirikiroid2",
    )
    args = parser.parse_args()
    engine = args.engine.resolve()
    manifest = engine / "platforms/android/app/AndroidManifest.xml"
    gradle = engine / "platforms/android/app/build.gradle"
    strings = engine / "platforms/android/app/res/values/strings.xml"
    launcher_src = args.overlay / "FateLauncherActivity.kt"
    launcher_dst = engine / "platforms/android/app/java/org/github/krkr2/FateLauncherActivity.kt"

    for required in (manifest, gradle, strings, launcher_src):
        if not required.is_file():
            raise SystemExit(f"Missing expected integration input: {required}")

    tree = ET.parse(manifest)
    root = tree.getroot()
    app = root.find("application")
    if app is None:
        raise SystemExit("AndroidManifest.xml has no application element")

    main_activity = next(
        (node for node in app.findall("activity")
         if node.get(a("name")) == ".MainActivity"),
        None,
    )
    if main_activity is None:
        raise SystemExit("Expected upstream .MainActivity was not found")

    # Preserve all non-launcher filters on the engine activity.
    for intent_filter in list(main_activity.findall("intent-filter")):
        actions = {node.get(a("name")) for node in intent_filter.findall("action")}
        categories = {node.get(a("name")) for node in intent_filter.findall("category")}
        if (
            "android.intent.action.MAIN" in actions
            and "android.intent.category.LAUNCHER" in categories
        ):
            main_activity.remove(intent_filter)

    launcher = next(
        (node for node in app.findall("activity")
         if node.get(a("name")) == ".FateLauncherActivity"),
        None,
    )
    if launcher is None:
        launcher = ET.Element("activity", {
            a("name"): ".FateLauncherActivity",
            a("exported"): "true",
            a("screenOrientation"): "portrait",
            a("theme"): "@style/Theme.KR2",
        })
        app.insert(0, launcher)

    # Rebuild only this activity's launcher filter; safe to run repeatedly.
    for child in list(launcher):
        launcher.remove(child)
    intent = ET.SubElement(launcher, "intent-filter")
    ET.SubElement(intent, "action", {a("name"): "android.intent.action.MAIN"})
    ET.SubElement(intent, "category", {a("name"): "android.intent.category.LAUNCHER"})

    app.set(a("label"), "@string/app_name")
    tree.write(manifest, encoding="utf-8", xml_declaration=True)

    gradle_text = gradle.read_text(encoding="utf-8")
    old_id = "applicationId 'com.agm.krkr2'"
    new_id = "applicationId 'com.fatevn.android'"
    if old_id in gradle_text:
        gradle_text = gradle_text.replace(old_id, new_id, 1)
    elif new_id not in gradle_text:
        raise SystemExit("Could not locate upstream applicationId to replace")
    gradle.write_text(gradle_text, encoding="utf-8")

    strings_tree = ET.parse(strings)
    strings_root = strings_tree.getroot()
    app_name = next(
        (node for node in strings_root.findall("string")
         if node.get("name") == "app_name"),
        None,
    )
    if app_name is None:
        raise SystemExit("Could not locate app_name in upstream strings.xml")
    app_name.text = "FateVN"
    strings_tree.write(strings, encoding="utf-8", xml_declaration=True)

    launcher_dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(launcher_src, launcher_dst)
    print("Android launcher overlay applied; Kirikiroid2 engine sources remain unchanged.")


if __name__ == "__main__":
    main()
