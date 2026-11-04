# Working on Still

Still is a native Android app built with Kotlin, Jetpack Compose, and Android Canvas. Start with the [user guide](docs/GUIDE.md) for product behavior and the [changelog](CHANGELOG.md) for version history. This is a development preview; contributing guidance does not grant a source license. See [third-party notices](THIRD_PARTY_NOTICES.md).

## Local setup

1. Install JDK 17 or newer and Android SDK 36. Open this directory in Android Studio, or set `JAVA_HOME` and `ANDROID_HOME` for command-line builds.
2. Keep your SDK path in ignored `local.properties` if Android Studio creates it. Never commit signing credentials, personal task backups, private photos, or device diagnostics.
3. Run the supplied Gradle wrapper. Its distribution checksum is pinned in `gradle/wrapper/gradle-wrapper.properties`.

```sh
bash ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assemblePreview --no-daemon
```

On Windows use `.\gradlew.bat` with the same arguments. The optional `tools/package.ps1` packaging helper requires PowerShell 7 on Windows. The `preview` variant is optimized with R8 and signed with the local development key. `release` uses the owner's production signing environment variables described in [release gates](docs/RELEASE.md). A CI preview is signed with the runner's development key and generally cannot update a locally signed installation.

## Source layout

| Path | Responsibility |
| --- | --- |
| `app/src/main/java/app/still/focus/Models.kt` | Explicit Today/This week membership, JSON v1 compatibility, list selection, and saved designs |
| `StillModel.kt` | Atomic saves before publishing state, import/export, and ownership-aware static sync that protects active live Home wallpaper |
| `WallpaperPainter.kt` | Shared monochrome renderer for single-list pages, Today + week output, PNGs, and wallpaper setting |
| `StillWallpaperService.kt` | Native live-wallpaper engines, visible-state data observation, cached day/week/split pages, and lifecycle cleanup |
| `SwipeWallpaperPages.kt` | Launcher-offset phase/parity, missing-offset fallback, bounded page dimensions, and render snapshots that exclude private notes |
| `StillUi.kt`, `AttentionUi.kt` | List selectors/editor membership, Studio layouts/swipe preview, Android's live-wallpaper chooser, and Today check-in setup/preview |
| `CheckInController.kt`, `CheckInService.kt` | Device-local opt-in, listener recovery, Today-only unlock delivery, and suppression |
| `CheckInCardView.kt`, `CheckInPanelGeometry.kt`, `CheckInBackdrop.kt` | Native interactive panel, shared 40% geometry, and blur/dim behavior |
| `MainActivity.kt` | Lifecycle host and launcher shortcuts |
| `app/src/test/`, `app/src/androidTest/` | JVM/Robolectric and isolated-device tests |
| `.github/workflows/android.yml`, `tools/package.ps1` | CI checks and local delivery packaging |

Kotlin filenames without a full prefix above live in `app/src/main/java/app/still/focus/`.

## Instrumentation

Use an isolated, disposable emulator. Fixture tests create tasks, change wallpaper, and can replace test-app data. Never install the test helper or run fixtures on a personal phone. Always select the emulator explicitly with `adb -s`.

```sh
bash ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest --no-daemon
adb devices -l
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
# Swipe lock must be enabled; this query must report false:
adb -s emulator-5554 shell locksettings get-disabled --user 0
# Disposable emulator harness grants only:
adb -s emulator-5554 shell appops set app.still.focus SYSTEM_ALERT_WINDOW allow
adb -s emulator-5554 shell pm grant app.still.focus android.permission.POST_NOTIFICATIONS
adb -s emulator-5554 shell am instrument -w app.still.focus.test/androidx.test.runner.AndroidJUnitRunner
```

Replace `emulator-5554` with the actual isolated emulator ID. The notification grant applies to Android 13+. Use a swipe-only keyguard without credentials. If `get-disabled` reports true, select Swipe in that emulator's Android screen-lock settings before running tests; a disabled lock cannot produce the lock/unlock cycle. Inspect results for skips: the unlock scenario requires overlay/notification grants and a nonsecure keyguard. The test guards do not protect against installing an APK on the wrong device.

GitHub Actions runs JVM tests and lint, and builds debug, instrumentation, and optimized preview APKs. It does not execute device instrumentation. Downloadable CI artifacts are development builds, not production releases.

## Package a preview

After a matching optimized build, run `.\tools\package.ps1` from PowerShell 7. Add `-Build` to build and run JVM/lint checks first. The helper verifies version metadata and writes the APK, source ZIP, and SHA-256 checksums to ignored `dist/`.

Local SDK paths, signing material, build caches, raw verification directories, and private captures are excluded from the source archive. Inspect the package contents before sharing. Keep validation records tied to the exact artifact and preserve published release assets when later changing repository documentation.

## Review expectations

- Keep the interface, wallpapers, and popup black, white, and neutral gray, including pressed, disabled, and error states. Preserve visible text and accessibility state for completion and urgency.
- Preserve saved task/backups compatibility and ownership-aware wallpaper sync. A wallpaper selected outside Still must not be overwritten automatically.
- Keep Today/This week membership manual and independent of due dates. Confirm legacy tasks remain in Today, both lists survive backup/restore, and check-ins remain scoped to Today.
- Treat launcher offsets as optional. Missing offsets use split output; a reported positive page step without offset motion may not be detectable, so keep the explicit Today + week layout available. Verify actual launcher behavior separately from offset-model tests.
- Keep unlock check-ins optional, with reachable Continue, Snooze, and Turn off controls. Grant physical-phone permissions through Android's user-facing settings.
- Validate meaningful behavior changes with appropriate tests and record which APK/device/API was exercised. Build success is separate from real-device reliability, accessibility, battery, and frame-time qualification.
- Use public sample tasks in screenshots and keep device identifiers and machine paths out of shared evidence. Local raw verification folders are ignored; publish a concise, sanitized validation summary.

## Reporting a problem

Include the app version, Android version, device model, reproduction steps, and expected/actual behavior. Redact personal tasks and notes. For check-ins, include the selected cooldown, permission status, and whether Android had stopped the listener. Do not attach signing files or unredacted backups.
