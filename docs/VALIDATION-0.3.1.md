# Still 0.3.1 verification

Date: 28 October 2026. Package `app.still.focus`, version code 4; min API 28, target API 36. This is a development preview.

The interface polish is described in [changes](CHANGES-0.3.1.md). Task/backup models, repository, wallpaper renderer, controller, service, and Activity are byte-for-byte unchanged from 0.3.0. UI and native-card changes retain the monochrome direction and existing policy.

## Executed checks

- Debug, instrumentation, and R8-optimized preview builds succeeded. Local builds used JDK 21 with Java/Kotlin 17 targets.
- All **38 JVM/Robolectric tests** passed with zero failures, errors, or skips. These include data/backup validation, task ranking, check-in policy/manifest checks, monochrome wallpaper output, and grayscale photos without rewriting the source image.
- All **10 instrumentation scenarios** passed on the isolated Android 15/API 35 emulator, with zero failures or skips. They cover editing, completion/reopening, Cancel preserving saved words, a full-row settings switch, destination selection/cancel, undo, rotation, PNG/photo/backup flows, wallpaper ownership/sync, in-app preview, and actual unlock/Back/Continue/completion/snooze/cooldown/Turn off.
- Lint finished with **zero errors and 21 warnings**. Dependency/style/API warnings and the existing application-context singleton/programmatic-view warnings remain; a clean build is not a warning-free certification.
- The main-source color audit found no chromatic color literals, and resource XML parsed successfully. All eight [screenshot](screenshots-0.3.1/today.png) app-view crops had zero chromatic pixels and maximum RGB-channel difference zero. The crop is x=0–719/y=48–1489 of each 720×1600 capture, excluding Android status/navigation bars.
- The optimized APK was exercised with public sample tasks. [Editor](screenshots-0.3.1/editor.png), [Studio](screenshots-0.3.1/studio-focus.png), [Settings](screenshots-0.3.1/settings.png), [Check-in](screenshots-0.3.1/check-in.png), [preview](screenshots-0.3.1/popup-preview.png), and [actual unlock card](screenshots-0.3.1/popup-actual.png) were inspected. The app set a Focus wallpaper to both screens; Android reported a new static system image for both destinations. The native Turn off action stopped the listener.
- With Android `font_scale=2.0`, the [native preview](screenshots-0.3.1/popup-large-font.png) retained visible Continue, Snooze, and Turn off controls. Continue dismissed it. This is a bounded large-text smoke check, not full TalkBack, accessibility, or device-size qualification.

The first instrumentation run passed nine scenarios but timed out waiting for keyguard: the emulator's screen lock was disabled. Enabling its nonsecure swipe lock and rerunning the unchanged full suite produced the ten-test pass above. An initial enlarged-text locator also needed a corrected scroll gesture; the separate check then passed without application changes. Raw local logs retain these attempts and are excluded from Git to avoid sharing device/machine diagnostics.

## Artifact

The optimized development-signed APK is **2,990,835 bytes**, SHA-256:

```text
7fa507ac4d37cc3c390116092020038a3e54ae471726204fd42ba927e98e57c1
```

Signature verification passed, the certificate matches 0.3.0, and ZIP alignment passed including the 16 KiB native alignment check. Manifest inspection confirmed version 0.3.1/code 4, minimum API 28, and target API 36. Application/test/build inputs are from commit `d7b3cc6815be30fe85b0ef468ae6b100b3a7b0e5`; subsequent changes add documentation and screenshots. Delivery assets/checksums are attached to the [preview release](https://github.com/pratham-cloud-ctrl/still-android/releases/tag/v0.3.1).

## GitHub checks

The source was pushed to the private `pratham-cloud-ctrl/still-android` repository. The [GitHub Actions run](https://github.com/pratham-cloud-ctrl/still-android/actions/runs/40651477192) could not start a runner because GitHub reported failed account payments or a spending-limit restriction. Remote CI is therefore **not verified**; the executed results above are local. The owner must resolve that account setting before rerunning Actions.

## Boundaries

No 0.3.1 physical-phone installation or physical unlock test was executed. API/OEM breadth, full accessibility, battery/frame-time qualification, production signing, and store review remain in [release gates](RELEASE.md). Android's keyboard, permission dialogs, launcher, status/navigation chrome, and other apps use system-owned themes. Check-ins remain opt-in and can stop after reboot, force-stop, an update, or OS/background management.
