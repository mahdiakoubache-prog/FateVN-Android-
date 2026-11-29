# Kirikiroid2 engine pivot

## Decision

FateVN's next engine integration is based on Kirikiroid2, not on a parallel reimplementation of the XP3 reader. The existing Kotlin XP3 reader remains an isolated experiment and is not the authoritative runtime.

Upstream: https://github.com/zeas2/Kirikiroid2
Upstream branch inspected: `master`

## What the source inspection confirms

- Kirikiroid2 describes itself as a cross-platform port of Kirikiri2/KirikiriZ.
- Its native core contains `src/core/base/XP3Archive.cpp` and `XP3Archive.h`.
- Its storage layer is implemented in `src/core/base/StorageIntf.cpp` and `StorageIntf.h`.
- The Android application has a dedicated `KR2Activity.java` and JNI entry point.
- The upstream license file contains a BSD-style redistribution grant with attribution, source/binary notice-retention, and no-endorsement conditions. The license file also includes notices for bundled third-party components. Before redistributing a build, preserve the complete applicable notices and audit third-party assets/libraries individually.

## Integration rules

1. Treat Kirikiroid2's native XP3 and storage implementation as the compatibility baseline.
2. Do not wire FateVN's standalone Kotlin XP3 parser into the game runtime.
3. Port the Android activity/storage bridge deliberately; do not copy legacy Android APIs blindly.
4. Keep FateVN's French, touch-first launcher separate from the game runtime.
5. Add automatic patch discovery only after confirming the engine's actual archive mounting and search precedence.
6. Test the Realta Nua Ultimate patch set on device; compilation alone is not compatibility proof.

## First milestones

- Pin an upstream Kirikiroid2 commit and enumerate its submodules and bundled dependencies.
- Reproduce an unmodified Android build in CI.
- Create a FateVN Android host around the engine entry point and storage access.
- Verify base-game startup before adding translation/HD/OST overlays.
- Verify each overlay by logging which archive supplied a known duplicated resource.
- Investigate HD transition dimensions in the engine's render/transition path rather than suppressing mismatch errors.

## Current status

This is a migration branch and architecture decision. It does not yet contain a working Kirikiroid2 port or a tested FateVN APK.

## Realta Nua Ultimate patch profile (target behavior)

The first supported profile is intended to run the user's existing game folder directly. Patch archives remain on the device; proprietary game or patch data must never be copied into this repository or bundled into the APK.

Automatic discovery targets these non-adult overlays when present:

- Required game/Ultimate Edition archives: `patch.xp3`, `patch2.xp3`.
- French localization: `patch_lang_french.xp3`, `patch_lang_french-retrans.xp3`, `patch_lang_fr.xp3`, or `patch_lang_fr-retrans.xp3`.
- HD assets: choose exactly one profile, preferring `patch_hd_2400.xp3` (or `patch_hd_2400x1800.xp3`) when available; never stack multiple resolution variants.
- Optional non-language, non-HD add-ons such as OST/opening packs may be recognized only after their compatibility and ordering are verified.

No in-game patch-selection screen is intended. The resolver should inspect the game directory at launch, choose the best compatible set, mount it automatically, and log the source archive for representative duplicated resources. Missing optional overlays should not prevent the game from starting.

### Required acceptance checks

1. Launch the game with the user's existing folder without renaming or manually toggling archives.
2. Confirm the French title/script resource is actually resolved from the French archive, not merely that the archive filename was detected.
3. Confirm the selected HD image is resolved from the single 2400 profile.
4. Verify the HD transition path handles 2400x1800 source assets against the game's logical canvas correctly; do not suppress dimension errors or stretch blindly.
5. Confirm base game, saves, audio, and startup remain functional with the overlays active together.

This profile is a target specification, not a claim that the Kirikiroid2 migration or on-device acceptance tests are complete.


## Android integration investigation (2026-11-29)

### Pinned upstream baseline

- Repository: https://github.com/zeas2/Kirikiroid2
- Branch inspected: `master`
- Commit inspected: `d1c2b1259423542c893e0b65eaeb46c848848f2b` (2024-06-05)
- Android entry point: `project/android/src/org/tvp/kirikiri2/KR2Activity.java`
- Native entry point: `project/android/jni/src/SDL_android_main.cpp`
- Native build: `project/android/jni/Android.mk` and `Application.mk`

### Confirmed integration blockers

The upstream Android project is not a drop-in Gradle module:

- It uses legacy `ndk-build` Android.mk modules and imports its core, ARM NEON, plugins and Cocos modules.
- Its Application.mk selects `gnustl_static`, which is not available in current Android NDK releases.
- Its Java host imports the old Android Support Library and Cocos2d-x classes; these are not interchangeable with FateVN's current AndroidX/SDL3 host.
- The current FateVN app builds the krkrsdl3 CMake target and does not yet compile or load Kirikiroid2's `libgame.so`.

Therefore the current branch is **not yet a Kirikiroid2 runtime**, and the existing Kotlin XP3 prototype is not a substitute for that runtime.

### Modern Android reference investigated

The public repository https://github.com/SIRENA-Core/Tyranor-Next contains a modern Android host layer for Kirikiroid2 1.3.9, including a `Kirikiroid139` Activity wrapper and an ARM64 native-plugin manifest listing `libSDL2.so`, `libffmpeg.so`, `libgame.so`, and `libgame134.so`. This is useful evidence for a modern host/packaging design, but its prebuilt libraries are not copied into FateVN: their exact source provenance, redistribution rights, and corresponding bridge ABI must be audited first.

### Direct-patch acceptance remains mandatory

The first deliverable is not a bare Kirikiroid2 demo. The first playable FateVN build must discover and mount the user's existing Realta Nua Ultimate patch set automatically. The resolver must not merely report filenames: it must prove resource provenance for at least one French script/text resource and one HD image. Multiple HD resolution archives must never be stacked. No game or patch data is to be committed to this repository.

### Status

This investigation updates the migration plan only. No Kirikiroid2 native runtime has yet been integrated, no patch resolver has yet been connected to Kirikiroid2's VFS, and no patched on-device build has been validated.
