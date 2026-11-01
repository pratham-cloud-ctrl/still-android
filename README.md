# Still for Android

Your list in black and white, right where you will see it. Still combines a bold task screen, wallpaper creation, and optional check-ins after phone unlock. The interface, wallpaper styles, and check-in card use black, white, and neutral grays.

**0.4.3 development preview · Android 9+ · Kotlin + Jetpack Compose**

[Validation](docs/VALIDATION-0.4.3.md) · [Build checks](.github/workflows/android.yml) · [Contributing](CONTRIBUTING.md) · [Privacy](docs/PRIVACY.md) · [Release gates](docs/RELEASE.md)

<p>
  <img src="docs/screenshots-0.3.1/today.png" width="220" alt="Black-and-white task list with a dominant first priority and selected navigation indicator" />
  <img src="docs/screenshots-0.3.1/studio-focus.png" width="220" alt="Wallpaper Studio with a Bold Focus design" />
  <img src="docs/screenshots-0.4.3/blur-actual.png" width="220" alt="Sharp bottom 40 percent unlock panel with a heavily blurred and dimmed background" />
</p>

The first two images show the historical monochrome interface; the inverted first-task card shown there has since been removed. The third shows the actual 0.4.3 unlock popup over a separate blue emulator wallpaper: a sharp bottom 40% panel, uniform dark task rows, and a heavily blurred/dimmed background. All pictured tasks are public samples. See [0.4.3 changes](docs/CHANGES-0.4.3.md) and current [verification](docs/VALIDATION-0.4.3.md). Historical [0.4.2](docs/VALIDATION-0.4.2.md), [0.4.1](docs/VALIDATION-0.4.1.md), [0.4.0](docs/VALIDATION-0.4.0.md), [0.3.1](docs/VALIDATION-0.3.1.md), [0.3.0](docs/VALIDATION-0.3.0.md), [0.2.0](docs/VALIDATION-0.2.0.md), and [0.1.0](docs/VALIDATION.md) records describe those exact builds; they do not establish subsequent builds' performance or device reliability.

## Install or update

[Download the 0.4.3 preview](https://github.com/pratham-cloud-ctrl/still-android/releases/tag/v0.4.3), or build the current optimized `preview` APK using the instructions below. The previous 0.3.1 release does not contain the compact panel or recovery changes. Transfer the APK to your phone and use Android's package installer, or run `adb -s <your-device-id> install -r <apk>` over USB. A same-key update preserves app data; do not uninstall first. Preview builds use a development signer, not a production release key. CI artifacts use the runner's development key and generally cannot update an installation signed locally.

The [packaging script](tools/package.ps1) creates `dist/Still-0.4.3-preview.apk`, a source archive, and checksums after a matching build. Generated packages and local raw device diagnostics are excluded from Git.

Existing tasks and design settings remain readable. Saved 0.1.0 designs decode as **Editorial**. Legacy light palette keys render as **White**; Dusk and Ink render as **Black**. The update does not remove tasks, notes, artwork, or typography settings, select Bold Focus, or grant check-in permission. After an update, open Still: it restores a previously enabled listener when overlay permission remains available, retaining an active snooze. Check-ins that were turned off stay off.

## Use the app

1. **Your day** uses a black background with consistently dark task cards and white text. Add with **+**, tap a title to edit, star important work, or check things off. Dates and private notes are optional.
2. In **Studio**, choose **Bold Focus** for one large task and up to two supporting priorities. Choose **Editorial** for a White or Black canvas, artwork, photos, heading, and serif/sans controls. Photos render in grayscale while the imported photo copy stays intact.
3. Adjust position, text size, date, progress, and starred-only filtering. The illustrated clock is a placement guide, not part of the image.
4. **Set wallpaper** on home, lock, or both screens. Auto-sync follows task/design changes after the first explicit setting, including renderer updates when Still still owns the wallpaper. Save/share a PNG or save a JSON backup in Settings.

Focus wallpaper and check-ins rank pending tasks by explicit focus stars, then overdue/due-today status, retaining manual order within groups. Extra tasks stay in Still. Short wallpaper layouts may show fewer than three large tasks and declare overflow. Notes never appear on wallpaper or check-ins.

## Optional unlock check-ins

Check-ins are **off by default**. After unlock they show a sharp monochrome panel covering approximately the bottom **40% of usable screen height**, above Android's navigation area. The preview uses the same presentation. Pending task rows retain matching dark backgrounds and white text. The screen behind is strongly blurred and dimmed when supported; when blur is unavailable, a darker backdrop keeps the panel prominent. They do not replace keyguard or ask for a PIN, password, or accessibility access.

1. Open **Check-in** and choose **Preview the check-in**. It uses your pending tasks; checking one completes it. With no pending tasks, the preview uses an unstored sample list.
2. Choose **Every unlock**, **15 min**, or **30 min**. Cooldowns limit eligible unlocks; they do not schedule pop-ups by themselves.
3. Open Android permission settings, allow **Display over other apps** for Still, return, then tap **Enable unlock check-ins**.
4. On Android 13+, allow notifications to keep **Snooze 15 min** and **Turn off** controls in the notification shade. If denied, stop from Still's Check-in screen; Android may still show the service in its active-apps interface.
5. After unlocking, complete a task or tap **Continue to phone**. Scroll the compact panel to see supporting priorities. Snooze and Turn off remain available; on very short screens, scroll the panel to reach its actions. There is no sound or forced countdown.

The backdrop uses Android's native cross-window blur on supported Android 12+ devices and follows changes in blur availability, including power-saving restrictions. Other devices use strong dimming. The panel itself remains sharp. While the popup is present, taps on the obscured area do not activate apps behind it; Back, Continue, Snooze, or Turn off dismiss it and remove the backdrop. Still does not capture screen images to produce the effect. See Android's [window-blur guidance](https://source.android.com/docs/core/display/window-blurs).

The event-driven foreground listener first starts after explicit Enable. It suppresses the panel while locked/off, while Still is foreground, during detected call audio, or when no tasks remain. Screen-on and unlock events trigger a short, bounded retry window while Android's live keyguard state settles; this does not permit a panel over the lock screen. Only one panel is shown per screen-off/wake cycle.

If Android reclaims an enabled listener, it may recreate the service. Opening Still also restores a previously enabled listener when permission remains available, preserving snooze and cooldown preferences. Turn off disables recovery. There is no boot receiver or force-stop bypass: after reboot or force-stop, open Still again. Android/OEM restrictions can still stop or delay delivery; every unlock is a mode, not a guarantee across phones. If nothing appears, open Check-in and check listener status, permission, snooze/cooldown, and whether pending tasks remain.

Audio mode is checked before showing on all supported versions. Live audio-mode dismissal uses API 31+; earlier-device call interruption behavior still needs verification. This feature uses no phone-state, microphone, usage-access, accessibility-service, or full-screen-intent permission.

## Data and wallpaper behavior

- Local processing; no account, ads, analytics, or internet permission.
- Wallpaper checkboxes are pixels. Complete tasks inside Still or the optional check-in card.
- Sync pauses when the selected wallpaper no longer matches Still's system IDs, preserving a replacement chosen elsewhere. With sync enabled and ownership intact, opening Still after the color update refreshes its installed wallpaper even without a task edit. With sync off, apply the new design manually.
- The wallpaper date refreshes after edits or when Still opens. Dates do not schedule alarms; no midnight timer or polling loop runs.
- Preview, export, and setting share a renderer. Launchers/lock screens can crop or overlay images; check the actual phone.
- Editorial photo imports are privately copied and downsampled without broad photo/storage access. Preview, export, and setting convert the rendered photo to grayscale; they do not overwrite the private imported copy or the selected source image. Focus uses a fixed black background with white text.
- Portable backups include tasks, notes, design, and wallpaper-sync preferences. They exclude custom photos, wallpaper ownership IDs, and device-local check-in preferences/permissions. Restore replaces list/design and retains the previous private list snapshot. Set wallpaper again to reconnect sync.
- Android backup/transfer are excluded. Uninstalling removes private data; exported/shared files are controlled by their destination. See [privacy](docs/PRIVACY.md).

## Build

Use JDK 17+, Android SDK 36, and the supplied Gradle 8.14.3 wrapper with pinned distribution SHA-256. Open this folder in Android Studio, or run:

```powershell
.\gradlew.bat :app:assemblePreview
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug
```

Set `JAVA_HOME` to your JDK and `ANDROID_HOME` to your Android SDK, or let Android Studio generate ignored `local.properties`. On macOS/Linux use `bash ./gradlew` with the same task arguments. [Contributing](CONTRIBUTING.md) includes complete setup and test instructions.

**Run fixture instrumentation only on an isolated emulator.** It can replace test-app data, create tasks, and change wallpapers. Use the explicit emulator-scoped commands in [Contributing](CONTRIBUTING.md#instrumentation). Physical-phone overlay permission must be granted by its user. GitHub Actions runs JVM tests/lint and builds APKs; it does not execute instrumentation or establish physical-phone behavior.

`debug` supports development/instrumentation. `preview` is R8-optimized and development-signed. `release` needs the owner's production signing credentials. [Packaging script](tools/package.ps1) produces APK/source/checksum deliverables. The API 34+ `specialUse` foreground-service declaration has a [Play review release gate](docs/RELEASE.md#unlock-check-in-release-gates).

## Source map

- `Models.kt`, `StillModel.kt`: versioned data, atomic saves, scoped import/export, wallpaper ownership and sync.
- `WallpaperPainter.kt`: bounded monochrome Canvas rendering for Editorial/Bold Focus and grayscale photo output.
- `StillUi.kt`, `AttentionUi.kt`: editing, Studio, dark task screen, and check-in setup/preview.
- `CheckInController.kt`, `CheckInService.kt`, `CheckInCardView.kt`, `CheckInPanelGeometry.kt`, `CheckInBackdrop.kt`: local opt-in/recovery, foreground unlock listener, compact interactive panel, and native blur/dim backdrop.
- `MainActivity.kt`: lifecycle host, foreground suppression, and launcher shortcuts.

Full localization, accessibility certification, scheduled alarms, recurrence, widgets, cloud sync, and broad OEM reliability remain outside this preview's established scope. See [third-party notices](THIRD_PARTY_NOTICES.md). No distribution license for original source is chosen on behalf of its owner.
