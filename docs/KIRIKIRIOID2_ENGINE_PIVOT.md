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


## Native-port source audit (2026-11-29)

### Exact upstream files inspected

- `project/android/jni/Application.mk`
- `project/android/jni/Android.mk`
- `project/android/jni/src/SDL_android_main.cpp`
- `project/android/src/org/tvp/kirikiri2/KR2Activity.java`
- `src/core/base/XP3Archive.cpp`

### What the source confirms

- The Android activity is a `Cocos2dxActivity`, not an SDL Activity. It owns the touch/keyboard bridge and calls native methods exported by `SDL_android_main.cpp`.
- The native library target is named `libgame.so`; it links `kr2plugin`, `krkr2`, `krkr2_neon_opt`, and `cocos2dx_static`.
- The Android.mk imports the core, ARM NEON, plugins and Cocos modules from the legacy source tree. This is a source-level port, not a reusable standalone AAR.
- Application.mk explicitly requests `gnustl_static`, C++11 and Android API 10. The modern FateVN build uses NDK 28 and C++17. The old GNU STL runtime is not shipped by NDK 28, so changing only the Gradle module or copying the .mk files cannot produce a valid build.
- Kirikiroid2's XP3 implementation is already in `src/core/base/XP3Archive.cpp`. It exposes extraction and content filter hooks; the Kotlin `Xp3Archive` class in FateVN must not become the game's competing archive loader.

### Required port sequence

1. Create a dedicated native build target for the Kirikiroid2 source tree; do not replace FateVN's current engine target in-place.
2. Resolve the legacy runtime/toolchain issue deliberately (either a reproducible compatibility toolchain for a first isolated build, or a controlled source migration to libc++). Do not silently mix prebuilt binaries from unrelated projects.
3. Port the Cocos Android host and JNI entry points behind a FateVN-owned Activity contract. Preserve touch, IME, lifecycle, orientation, immersive mode and SAF permission handling.
4. Add a native patch bootstrap that runs before game startup. It must use Kirikiroid2's own archive/storage APIs and filters, not merely enumerate XP3 files in Kotlin.
5. Build a patch plan from the actual directory contents: Ultimate Edition base archives first, then the French patch, exactly one compatible HD resolution, and optional audio/opening patches only when their required dependencies are present. Filename classification alone is not proof that an archive is compatible.
6. Add native diagnostics that report the winning archive for a small set of known resources without exposing save data or dumping game content.
7. Only after the native library and Activity build reproducibly should the launcher switch to this runtime.

### Patch behavior is not yet implemented on this branch

The FateVN patch mounting code currently lives in the krkrsdl3 override at `app/engine-overrides/cpp/script/TVPScript.cpp`. It is not callable from Kirikiroid2 as-is. No Kirikiroid2 patch bootstrap, native VFS bridge, or patched game launch has been committed yet. The existing Kotlin XP3 reader is an independent inspection utility and is not wired into either engine's game VFS.

### Immediate next engineering checkpoint

Produce a reproducible standalone Kirikiroid2 native build against a pinned upstream commit, with no proprietary game files. Record the exact NDK, compiler, STL, Android API, ABI and build result. If this cannot be made reproducible, stop and evaluate a minimal source-level migration rather than presenting an incompatible prebuilt library as the solution.


## Modern community-fork build candidate (2026-11-29)

The official `zeas2/Kirikiroid2` snapshot is not self-contained for Android compilation: its legacy makefiles reference absent `vendor/` and `libs/android/` dependency trees. A modern, independently maintained community fork was found at https://github.com/AdvancedAppCreator/kirikiroid2.

Pinned source inspected: `5e7970f811a6368be539e456d3cec2987cc29b93`.

Evidence that this is a more practical build candidate:

- It retains the Kirikiroid2/KiriKiri runtime lineage and native XP3 implementation, while restructuring the Android target around CMake and Gradle.
- Its documented Android toolchain is JDK 17, NDK `28.0.13004108`, CMake `3.31.1`, Android API 34, and a pinned vcpkg baseline `aa40adda5352e87655b8583cfb2451d5e9e276fd`.
- It provides a reproducible Android workflow and builds arm64-v8a and x86_64 variants. FateVN currently targets arm64-v8a.
- Its README explicitly describes it as an independently maintained community fork, not an official Kirikiroid2 release.

### License and integration gate

The community fork states that its application is a GPL-2.0-or-later combined work, while inherited KiriKiri/Kirikiri Z components retain their individual notices. Before linking or redistributing it inside FateVN, the project must make a deliberate GPL compatibility/source-publication decision and preserve all required notices and LGPL relinking materials. Do not import its prebuilt APK or native libraries as a shortcut.

### Validation step

A separate GitHub Actions workflow, `.github/workflows/kirikiroid2-community-smoke.yml`, builds the pinned community source and uploads its APK plus the compliance artifacts required by that source project. This is only an upstream source-build validation artifact: it is **not** the FateVN app, does not yet integrate the engine into FateVN, and does not yet mount the French/HD patches.

### Next integration work after a successful source build

1. Audit the fork's Android Activity, JNI entry point, asset/data paths, and native library contract against FateVN's current launcher.
2. Decide whether FateVN can satisfy the fork's GPL-2.0-or-later combined-work obligations before copying or linking its code.
3. Implement a FateVN-owned Android host around the actual runtime, keeping the launcher UI separate.
4. Add the automatic XP3 patch resolver inside the engine's real archive/VFS path, then validate French-script and HD-image resource provenance on device.

No playable FateVN build is claimed at this checkpoint.


## FateVN launcher overlay implemented (2026-11-29)

The branch now contains a first source-level integration overlay for the pinned community fork:

- `integration/kirikiroid2/FateLauncherActivity.kt` adds a compact French FateVN library screen.
- The game directory is selected through Android's document-tree picker and remembered in app preferences.
- The launcher resolves a directory containing `startup.tjs` or `data.xp3`, then calls the fork's existing `KR2Activity.setStartupPath(path, null)` and launches the existing engine `MainActivity` as the task root.
- If the user has not granted Android's all-files access required by the fork's current filesystem backend, the launcher opens the corresponding Android settings page before continuing.
- `scripts/apply-kirikiroid2-launcher.py` applies the overlay to the pinned upstream checkout, moves the MAIN/LAUNCHER manifest filter from the engine activity to FateVN, and changes the package application ID to `com.fatevn.android`.
- The Android workflow now applies this overlay before building and uploads the resulting integration APK and upstream compliance materials.

This is the first real Android host integration step, not merely documentation. It is still a prototype until the CI build succeeds and it is tested on a physical Android device. It does not yet prove game boot on-device.

## XP3 patch-loading finding

The pinned fork exposes `TVPSetXP3ArchiveContentFilter` and `TVPSetXP3ArchiveExtractionFilter` in its native XP3 reader. The content filter is called when an entry stream is opened; its special return value requests a full in-memory read of that entry. It is **not** an archive mount/priority mechanism and cannot, by itself, overlay a French or HD patch.

The archive registry currently registers the native XP3 archive creator, while `TVPMainScene::doStartup` delegates the game boot to `Application->StartApplication(path)`. The next patch task must therefore locate and extend the engine's actual storage search/auto-path mechanism (or add an explicit overlay VFS there). Do not pretend that recognizing `patch_lang_french.xp3` or setting the content filter mounts it.

### Current acceptance status

- [x] Pinned modern Kirikiroid2 source candidate selected.
- [x] FateVN Android launcher overlay added to the repository.
- [x] Native startup path wired to the fork's existing Android bridge.
- [x] CI workflow updated to build the overlay over the pinned source.
- [ ] CI build result verified.
- [ ] First launch tested on Android device.
- [ ] Native automatic patch archive discovery and precedence implemented.
- [ ] French script resource and HD image resource provenance verified in-game.

The launcher currently accepts a game directory and passes it to the existing engine. Automatic patch mounting remains explicitly incomplete.
