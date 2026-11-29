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
