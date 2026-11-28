# Engine build checkpoint

## Purpose

This workflow is a reproducible **upstream build smoke test**. It does not yet merge KiriKiri into the FateVN launcher and does not produce a FateVN APK.

## Pinned upstream sources

- Android/build wrapper: [krkrsdl3_build](https://github.com/krkrsdl3/krkrsdl3_build), commit `23be2f0b20810824744dbf3ec8f2f1859b52e33f`
- Engine source submodule: [krkrsdl3](https://github.com/krkrsdl3/krkrsdl3), resolved by the pinned build project's `.gitmodules` file and its gitlink at that revision
- Android Gradle Plugin: 8.7.3
- JDK: 17
- Android SDK platform: 35
- NDK: 28.0.13004108
- CMake: 3.31.1

## Run it

Open the repository's **Actions** tab, select **KiriKiri Android engine smoke build**, then choose **Run workflow**. The workflow checks out the pinned upstream project with submodules and runs:

```sh
cd android
./gradlew --no-daemon :app:assembleDebug
```

If it succeeds, download the `krkrsdl3-upstream-smoke-build` artifact from that workflow run. This APK is the upstream engine app, not the FateVN-branded app.

## Why this checkpoint comes first

The upstream Android project is a complete application module with its own manifest, SDL Java bridge, resources, CMake configuration, and native dependency setup. It is not an AAR dependency. Building it unchanged isolates upstream build failures from any FateVN integration changes.

## Next integration milestone

After a successful smoke build, compare the upstream Android activity, manifest, Java/SDL sources, resources, native CMake targets, and asset paths against FateVN. Then port the required pieces into FateVN in a separate, reviewable change. Do not simply copy the upstream launcher activity over FateVN's folder picker: the game-folder SAF permission must be translated into a filesystem path or supported content-provider bridge before engine startup.

## Compatibility status

A successful APK build only proves that the upstream engine compiles for Android. It does **not** prove that Realta Nua Ultimate, its HD patch, its movies, or its audio plugins work. Those require on-device testing with the user's own game files.
