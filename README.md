<div align="center">
  <img src="docs/brand/still-mark.svg" width="80" height="80" alt="Still app mark" />
  <h1>Still</h1>
  <p><strong>Your priorities, in plain sight.</strong></p>
  <p>A monochrome to-do list, wallpaper studio, and optional reminder after you unlock.</p>
  <p>
    <a href="https://github.com/pratham-cloud-ctrl/still-android/actions/runs/41298305228"><img src="https://img.shields.io/badge/0.4.3_checks-passed-111111" alt="0.4.3 build and tests passed" /></a>
    <img src="https://img.shields.io/badge/Android-9%2B-111111" alt="Android 9 and newer" />
    <img src="https://img.shields.io/badge/preview-0.4.3-111111" alt="Development preview 0.4.3" />
  </p>
  <p>
    <a href="https://github.com/pratham-cloud-ctrl/still-android/releases/tag/v0.4.3"><strong>Download the preview</strong></a>
    &nbsp;·&nbsp; <a href="docs/GUIDE.md">User guide</a>
    &nbsp;·&nbsp; <a href="CHANGELOG.md">What's new</a>
    &nbsp;·&nbsp; <a href="CONTRIBUTING.md">Build & contribute</a>
  </p>
</div>

<br />

<p align="center">
  <img src="docs/screenshots-0.4.3/today.png" width="30%" alt="Current task list with matching dark task cards and white text" />
  &nbsp;
  <img src="docs/screenshots-0.4.3/studio-focus.png" width="30%" alt="Wallpaper Studio showing the Bold Focus design" />
  &nbsp;
  <img src="docs/screenshots-0.4.3/blur-actual.png" width="30%" alt="Sharp bottom 40 percent unlock panel over a heavily blurred background" />
</p>

<p align="center"><sub>Actual 0.4.3 screens with public sample tasks. The blue behind the popup is the emulator's wallpaper.</sub></p>

## Make the list part of your day

| Feature | What you can do |
| --- | --- |
| **Your day** | Add tasks, star priorities, set dates, keep private notes, and check things off. Uniform dark cards keep every task readable. |
| **Wallpaper Studio** | Choose **Bold Focus** for large priorities or **Editorial** for typography, artwork, and grayscale photos on a White or Black canvas. |
| **Wallpaper sync** | Apply to Home, Lock, or both. Auto-sync follows task and design edits while Still still owns the wallpaper. Export or share a PNG. |
| **Unlock check-ins** | Opt into a sharp panel in the bottom **40%** of usable screen height. Blur and dim the background, complete a task, Continue, Snooze, or Turn off. |
| **Local data** | No account, ads, analytics, or internet permission. Export a JSON backup from Settings. Notes stay off wallpapers and check-ins. |

## Install

1. Open the [0.4.3 release](https://github.com/pratham-cloud-ctrl/still-android/releases/tag/v0.4.3) and download **Still-0.4.3-preview.apk**.
2. Open the APK on an Android 9+ phone and follow Android's installer. The release also includes source and SHA-256 checksums.
3. Add your tasks, open **Studio**, choose a layout, and tap **Set wallpaper**.

For an existing installation, install a **same-key update** to retain data. Preview builds use a development signer; CI uses a different runner key and generally cannot update a locally signed installation. Save a backup before changing signing keys. See [updating and backups](docs/GUIDE.md#updates-and-backups).

## Put a reminder after unlock

Check-ins start **off**. Open **Check-in**, preview the panel, grant **Display over other apps** through Android settings, then tap **Enable unlock check-ins**. Choose Every unlock or a 15/30-minute cooldown. Android 13+ notification permission makes Snooze and Turn off available in the notification shade.

The panel stays sharp over native blur on supported Android 12+ devices; stronger dimming is used when blur is unavailable. Continue, Back, Snooze, and Turn off dismiss the backdrop. Nothing appears while locked, while Still is open, during detected call audio, or when all tasks are complete.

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

**0.4.3 is a development preview.** Its recorded checks include **52 JVM tests**, **12 emulator instrumentation tests**, local lint with **0 errors**, and a successful [GitHub build/test/lint run](https://github.com/pratham-cloud-ctrl/still-android/actions/runs/41298305228). The optimized update was also installed in place on an Android 16 phone; its owner confirmed the blurred background and sharp popup after a real unlock.

The [verification record](docs/VALIDATION-0.4.3.md) identifies the exact APK and test scope. Broader device coverage, accessibility, measured performance, production signing, and store review remain in the [release gates](docs/RELEASE.md).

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
