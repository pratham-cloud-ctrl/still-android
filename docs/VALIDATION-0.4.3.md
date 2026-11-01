# Still 0.4.3 verification

Date: 1 November 2026. Package `app.still.focus`, version code 8; min API 28, target API 36.

The unlock popup and its preview now blur and dim the screen behind their sharp bottom **40%** task panel. Supported Android 12+ devices use native cross-window blur, capped at 150 pixels with 55% dimming. Devices or operating-system states without blur use 85% dimming. Blur availability is observed while the window is visible; dismissal removes the window, backdrop, and availability listener. The obscured area does not pass taps to underlying apps. See [changes](CHANGES-0.4.3.md).

## Executed checks

- All **52 JVM/Robolectric tests** passed with zero failures, errors, or skips. Four new backdrop tests cover blur flags/radius, stronger dim fallback, API 30 compatibility, radius bounds, and preserved window geometry/flags.
- All **12 instrumentation tests** passed on an isolated API 35 emulator. These include actual unlock delivery, 40% native-window geometry, modal background flags, live blur enabled/disabled transitions, dismissal cleanup, listener behavior, and existing task/wallpaper workflows. No fixture instrumentation ran on the personal phone.
- Debug, test APK, and R8-optimized preview builds succeeded. Local lint passed with **0 errors and 24 warnings**. The [GitHub build/test/lint run](https://github.com/pratham-cloud-ctrl/still-android/actions/runs/41298305228) passed for `70052c09f8078b5d379d030abb15107ae83efa48`.
- The optimized preview was separately installed on the emulator. A real unlock displayed a sharp panel over a visibly blurred/dimmed Home screen. Continue removed the window/backdrop, and Turn off stopped the listener. Public sample screenshots are [actual unlock](screenshots-0.4.3/blur-actual.png) and [preview](screenshots-0.4.3/blur-preview.png). Panel-interior pixel checks found no chromatic pixels; the blue behind it belongs to the emulator wallpaper.
- The connected Android 16 phone received same-key debug and optimized updates in place. Installed APK readback matched the optimized artifact hash. No uninstall, data clear, private task fixtures, permission bypass, or phone-wide blur-setting change was used. The previously enabled listener resumed and remained running.
- The phone's optimized preview requested both native blur and dim flags with a 150-pixel blur radius. Its actual window frame was `[0,966][720,1564]` inside parent `[0,68][720,1564]`: **598/1496 pixels = 39.97%**, bottom-aligned above navigation. The panel stayed sharp in visual inspection, and dismissal left no app-owned blur window. Private phone screenshots and raw diagnostics are excluded from Git and source packaging.
- After the optimized update, the owner locked and unlocked the phone normally and explicitly confirmed **blurred background and sharp popup**.
- APK signature verification and ZIP alignment passed, including the 16 KiB alignment check. The development signer matches 0.4.2.

Initial verification exposed test-harness timing and SDK-annotation issues, which were corrected before the successful runs above. The actual-window check now waits for stable fitted frames; blur toggling uses an emulator-only setting with restoration in `finally`; instrumentation uses `SdkSuppress`. These refinements did not change application behavior.

The repository presentation was subsequently refreshed with [Your day](screenshots-0.4.3/today.png) and [Bold Focus Studio](screenshots-0.4.3/studio-focus.png) captures from the same optimized APK on an isolated API 35 emulator at 280 dpi and default font scale. They use public sample tasks, show the current uniform task colors, and are unedited screenshots. Documentation and contribution-template updates did not change the application or replace the published 0.4.3 release assets.

## Artifact and scope

The optimized development-signed APK is **2,990,835 bytes**, SHA-256:

```text
1358651618938949ac0e7265d93a93fe9232aaf70b39f9ad763f3a90da47e574
```

Application source: `6b623ec6c238ee19a4402a85076c951ac56cf24c`. Subsequent instrumentation refinements are included in `70052c09f8078b5d379d030abb15107ae83efa48`; final documentation and public screenshots accompany the release. The packaged APK uses the exact optimized application build verified above.

This remains a development preview. Native blur depends on device support and operating-system state; the fallback dims rather than blurs. Verification establishes the recorded emulator and phone observations, not universal unlock reliability, frame-rate measurements, accessibility certification, production signing, or store approval. Remaining qualification is tracked in [release gates](RELEASE.md).
