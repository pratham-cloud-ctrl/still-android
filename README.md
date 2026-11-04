<div align="center">
  <img src="docs/brand/still-mark.svg" width="80" height="80" alt="Still app mark" />
  <h1>Still</h1>
  <p><strong>Your priorities, in plain sight.</strong></p>
  <p>A daily list, a weekly list, and monochrome wallpapers that keep both in sight.</p>
  <p>
    <a href="https://github.com/pratham-cloud-ctrl/still-android/actions/runs/41855979187"><img src="https://img.shields.io/badge/0.5.0_build_checks-passed-111111" alt="0.5.0 JVM, lint, and build checks passed" /></a>
    <img src="https://img.shields.io/badge/Android-9%2B-111111" alt="Android 9 and newer" />
    <img src="https://img.shields.io/badge/preview-0.5.0-111111" alt="Development preview 0.5.0" />
  </p>
  <p>
    <a href="https://github.com/pratham-cloud-ctrl/still-android/releases/tag/v0.5.0"><strong>Download the preview</strong></a>
    &nbsp;·&nbsp; <a href="docs/GUIDE.md">User guide</a>
    &nbsp;·&nbsp; <a href="CHANGELOG.md">What's new</a>
    &nbsp;·&nbsp; <a href="CONTRIBUTING.md">Build & contribute</a>
  </p>
</div>

<br />

<p align="center">
  <img src="docs/screenshots-0.5.0/day-list.png" width="30%" alt="Actual 0.5.0 Today list with the daily and weekly selectors" />
  &nbsp;
  <img src="docs/screenshots-0.5.0/week-list.png" width="30%" alt="Actual 0.5.0 This week list with independent weekly tasks" />
  &nbsp;
  <img src="docs/screenshots-0.5.0/day-week-wallpaper.png" width="30%" alt="Exported 0.5.0 wallpaper with Today above This week" />
</p>

<p align="center"><sub>Actual 0.5.0 Today and This week app screens, followed by an exported Today + week wallpaper. All tasks shown are public samples. See the <a href="docs/VALIDATION-0.5.0.md">verification record</a> for artifact and device scope.</sub></p>

## Make the list part of your day

| Feature | What you can do |
| --- | --- |
| **Today & This week** | Keep two independent lists. Switch at the top, choose a task's list in the editor, star priorities, set dates, and keep private notes. Existing tasks stay in Today. |
| **Wallpaper Studio** | Choose **Bold Focus** for large priorities or **Editorial** for typography, artwork, and grayscale photos on a White or Black canvas. |
| **Wallpaper layouts** | Show a single list, place Today at the top and This week at the bottom, or use native live wallpaper to alternate the lists between supported Home pages. |
| **Wallpaper updates** | Auto-sync updates a static wallpaper while Still owns it. The active live wallpaper redraws from saved tasks while visible. Export or share a PNG. |
| **Unlock check-ins** | Keep Today priorities in a sharp panel in the bottom **40%** of usable height. Blur and dim the background, complete a task, Continue, Snooze, or Turn off. |
| **Local data** | No account, ads, analytics, or internet permission. Export a JSON backup from Settings. Notes stay off wallpapers and check-ins. |

## Install

1. Open the [0.5.0 release](https://github.com/pratham-cloud-ctrl/still-android/releases/tag/v0.5.0) and download **Still-0.5.0-preview.apk**, or build the source using the [steps below](#build-locally). The release includes source and SHA-256 checksums.
2. Open the APK on an Android 9+ phone and follow Android's installer.
3. Add tasks to Today or This week, then open **Studio** and choose a wallpaper layout. Swipe pages opens Android's live-wallpaper chooser; confirm the selection there.

For an existing installation, install a **same-key update** to retain data. Preview builds use a development signer; CI uses a different runner key and generally cannot update a locally signed installation. Save a backup before changing signing keys. See [updating and backups](docs/GUIDE.md#updates-and-backups).

## Today and this week on your wallpaper

- **Single list** shows Today or This week using the selected wallpaper style.
- **Today + week** puts Today at the top and This week at the bottom of one static image.
- **Swipe pages** uses native live wallpaper. On launchers that report usable Home-page offsets, adjacent pages alternate Today and This week, starting from the leftmost wallpaper page. Missing offsets automatically use the top/bottom layout. Saved/shared PNGs also use that static fallback.

Swipe pages must be selected through Android's system chooser and depends on launcher support. A launcher can report a positive page step while keeping its offset still; Still cannot always detect that case. Select **Today + week** explicitly for the reliable top/bottom presentation if swiping does not switch lists. Home-page swiping does not apply to the lock screen; it uses a static wallpaper you set there or Android's shared-wallpaper choice. The two lists are managed manually: changing the date does not clear or move tasks. See the [layout guide](docs/GUIDE.md#wallpaper-layouts).

## Put a reminder after unlock

Check-ins start **off**. Open **Check-in**, preview the panel, grant **Display over other apps** through Android settings, then tap **Enable unlock check-ins**. Choose Every unlock or a 15/30-minute cooldown. Android 13+ notification permission makes Snooze and Turn off available in the notification shade.

Check-ins and their preview use **Today tasks only**. The panel stays sharp over native blur on supported Android 12+ devices; stronger dimming is used when blur is unavailable. Continue, Back, Snooze, and Turn off dismiss the backdrop. Nothing appears while locked, while Still is open, during detected call audio, or when Today has no pending tasks, even if This week still has work.

After reboot or force-stop, open Still again. Android and manufacturer background restrictions can affect delivery. The [guide](docs/GUIDE.md#unlock-check-ins) covers setup and troubleshooting.

## Build locally

Use **JDK 17+**, **Android SDK 36**, and the included Gradle wrapper. Open this folder in Android Studio or configure `JAVA_HOME` and `ANDROID_HOME`.

```sh
git clone https://github.com/pratham-cloud-ctrl/still-android.git
cd still-android
bash ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assemblePreview --no-daemon
```

On Windows, use `.\gradlew.bat` with the same task arguments. The optimized, development-signed APK is written to `app/build/outputs/apk/preview/app-preview.apk`.

See [Contributing](CONTRIBUTING.md) for setup, source layout, isolated-emulator instrumentation, and packaging. Fixture tests replace app data and change wallpapers; run them only on a disposable emulator with an explicit device ID.

## Verification and release status

**0.5.0 is a development preview.** Application source `7b5cf7b` passed **74 JVM tests**, **14 isolated-emulator instrumentation tests**, and lint with **0 errors and 26 warnings**; its [GitHub build/test/lint run](https://github.com/pratham-cloud-ctrl/still-android/actions/runs/41855979187) passed. The optimized APK was also activated through Android's wallpaper picker and exercised with real Home swipes between Today and This week. The [current verification record](docs/VALIDATION-0.5.0.md) identifies the exact artifact and scope. The [0.4.3 record](docs/VALIDATION-0.4.3.md) is historical.

Launcher compatibility, broader device coverage, accessibility, measured performance, production signing, and store review remain in the [release gates](docs/RELEASE.md).

## Around the repository

| Read | For |
| --- | --- |
| [User guide](docs/GUIDE.md) | Tasks, wallpaper setup, check-ins, backups, and troubleshooting |
| [Changelog](CHANGELOG.md) | Changes and verification by version |
| [Contributing](CONTRIBUTING.md) | Build, test, package, and review expectations |
| [Privacy](docs/PRIVACY.md) | Local data, permissions, and deletion |
| [Release gates](docs/RELEASE.md) | Remaining consumer-release qualification |
| [Third-party notices](THIRD_PARTY_NOTICES.md) | Dependency and font attribution |

Report a reproducible problem or suggest an improvement through [Issues](https://github.com/pratham-cloud-ctrl/still-android/issues). Use sample tasks and redact personal content. A distribution license for the original source has not yet been chosen by its owner.
