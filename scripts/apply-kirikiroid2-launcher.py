#!/usr/bin/env python3
"""Apply the FateVN launcher overlay to a pinned Kirikiroid2 source checkout."""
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
    parser.add_argument("--overlay", type=Path, default=Path(__file__).resolve().parents[1] / "integration/kirikiroid2")
    args = parser.parse_args()
    engine = args.engine.resolve()
    manifest = engine / "platforms/android/app/AndroidManifest.xml"
    gradle = engine / "platforms/android/app/build.gradle"
    strings = engine / "platforms/android/app/res/values/strings.xml"
    launcher_src = args.overlay / "FateLauncherActivity.kt"
    main_scene = engine / "cpp/core/environ/cocos2d/MainScene.cpp"
    launcher_dst = engine / "platforms/android/app/java/org/github/krkr2/FateLauncherActivity.kt"

    for required in (manifest, gradle, strings, launcher_src, main_scene):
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

    # Keep USB and other filters intact; only move the MAIN/LAUNCHER entry point.
    for intent_filter in list(main_activity.findall("intent-filter")):
        actions = {node.get(a("name")) for node in intent_filter.findall("action")}
        categories = {node.get(a("name")) for node in intent_filter.findall("category")}
        if "android.intent.action.MAIN" in actions and "android.intent.category.LAUNCHER" in categories:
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
    # Replace any prior launcher filter, making this script idempotent.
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
    app_name = next((node for node in strings_root.findall("string")
                     if node.get("name") == "app_name"), None)
    if app_name is None:
        raise SystemExit("Could not locate app_name in upstream strings.xml")
    app_name.text = "FateVN"
    strings_tree.write(strings, encoding="utf-8", xml_declaration=True)


    # Register the supported, non-adult Realta Nua XP3 add-ons with the
    # engine's native auto-path resolver before the first game script runs.
    scene_text = main_scene.read_text(encoding="utf-8")
    helper_marker = "static void TVPRegisterFateVNPatchArchives("
    if helper_marker not in scene_text:
        if "#include <filesystem>" not in scene_text:
            if "#include <cocos2d.h>" not in scene_text:
                raise SystemExit("Could not locate MainScene.cpp include section")
            scene_text = scene_text.replace(
                "#include <cocos2d.h>",
                "#include <cocos2d.h>\n#include <filesystem>",
                1,
            )
        helper = r"""
static void TVPRegisterFateVNPatchArchives(const std::string &launchPath) {
    namespace fs = std::filesystem;
    std::error_code ec;
    fs::path gameDir(launchPath);
    if(fs::is_regular_file(gameDir, ec))
        gameDir = gameDir.parent_path();
    if(gameDir.empty() || !fs::is_directory(gameDir, ec))
        return;

    auto exists = [&](const char *name) {
        ec.clear();
        return fs::is_regular_file(gameDir / name, ec) && !ec;
    };
    auto addArchive = [&](const char *name) {
        if(!exists(name))
            return;
        const std::string archivePath = (gameDir / name).string() + ">";
        TVPAddAutoPath(ttstr{archivePath});
        spdlog::info("FateVN: registered XP3 auto-path {}", name);
    };

    // Base first; later, more specific archives override duplicate resources.
    addArchive("patch.xp3");
    addArchive("patch_lang_french.xp3");

    // Exactly one HD archive is mounted. 2400px assets require the 64-bit
    // Windows executable identity; otherwise prefer the lighter 1600px set.
    if(exists("Fate64.exe") && exists("patch_hd_2400.xp3")) {
        addArchive("patch_hd_2400.xp3");
    } else if(exists("patch_hd_1600.xp3")) {
        addArchive("patch_hd_1600.xp3");
    } else if(exists("patch_hd_1920.xp3")) {
        addArchive("patch_hd_1920.xp3");
    } else if(exists("patch_hd.xp3")) {
        addArchive("patch_hd.xp3");
    }

    addArchive("patch_op.xp3");
    addArchive("patch_vita_ost.xp3");
}
"""
        scene_marker = "void TVPMainScene::doStartup(float dt, std::string path) {"
        if scene_marker not in scene_text:
            raise SystemExit("Could not locate TVPMainScene::doStartup")
        scene_text = scene_text.replace(scene_marker, helper + "\n" + scene_marker, 1)

    start_marker = "    ::Application->StartApplication(path);"
    if start_marker not in scene_text:
        raise SystemExit("Could not locate Application::StartApplication call")
    if "TVPRegisterFateVNPatchArchives(path);" not in scene_text:
        scene_text = scene_text.replace(
            start_marker,
            "    TVPRegisterFateVNPatchArchives(path);\n" + start_marker,
            1,
        )
    main_scene.write_text(scene_text, encoding="utf-8")

    launcher_dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(launcher_src, launcher_dst)
    print("FateVN launcher overlay applied; Kirikiroid2 engine activity remains intact.")


if __name__ == "__main__":
    main()
