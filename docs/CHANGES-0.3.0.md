# Still 0.3.0 — monochrome preview

## What changed

- The app now uses black, white, and neutral grays across Your day, Studio, Check-in, Settings, onboarding, forms, dialogs, date controls, and feedback. White replaces the previous lime task accent; colored error and decorative accents are removed. Status-bar icon contrast also follows the actual onboarding/loading screen.
- The native unlock card and wallpaper renderer adopt the same monochrome direction. Bold Focus keeps its dominant first task, supporting priorities, urgency wording, progress, and overflow count.
- Editorial offers **White** and **Black** canvases. Legacy stored palette names remain readable: Oat/Sage/Clay/Sand render White, and Dusk/Ink render Black. Existing artwork, headings, type, placement, and filtering remain available.
- Photo previews, exports, and wallpapers render in grayscale. The private imported photo copy and selected source image are not overwritten.
- Wallpaper sync includes the renderer revision in its output signature. When sync is enabled and Still still owns the selected wallpaper, reopening the app can refresh it to the new rendering without a task edit. External replacements still pause sync. Manual mode still requires Set wallpaper.

## Updating from 0.1.0 or 0.2.0

Install as a same-key update; do not uninstall. Existing task, note, date, completion, and design data remain readable. The color appearance changes intentionally. Portable backups retain format version 1 and the existing palette keys; no task-data reset is required.

The update does not grant permissions, select Bold Focus, or silently restart the unlock listener. Device-local check-in preferences remain separate from portable backups. An app update can stop a running listener; inspect the Check-in status and enable again if it is off. Existing Every unlock/cooldown, snooze, task completion, Continue, and Turn off behavior remains available.

## Evidence and limits

See [0.3.0 verification](VALIDATION-0.3.0.md) for executed tests, actual screenshots, artifact identity, and any physical-device results. This change log does not itself claim a build/test pass or physical-phone verification of 0.3.0. The [0.2.0 validation](VALIDATION-0.2.0.md) remains historical evidence for that earlier build.

This is a development-signed preview. Broad Android/OEM delivery, accessibility, typography at extreme settings, battery/frame-time performance, and production-store qualification remain open under [release gates](RELEASE.md). The check-in listener deliberately requires enabling again after reboot, force-stop, or Android/process termination; no universal every-unlock guarantee is made.
