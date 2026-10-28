# Still 0.2.0 verification

Verification date: 27 October 2026. Development preview, package `app.still.focus`, version code 2, min API 28, target API 36. This record covers the bold task UI, optional unlock check-ins, and Bold Focus wallpaper. The earlier [0.1.0 record](VALIDATION.md) remains historical evidence.

Raw verification diagnostics are retained locally and excluded from this GitHub repository; the verification paths below identify those local artifacts.

## Automated checks

- 37 JVM/Robolectric tests passed, zero failures/errors/skips: 15 existing data/rendering tests, 6 Bold Focus/migration/privacy/layout tests, 13 unlock decision-policy tests, and 3 manifest checks. Result counts (`verification-0.2.0/unit-results.json`).
- Final debug APK and instrumentation APK build succeeded. Lint: zero errors, 21 warnings. Warnings include dependency/tool updates, API-only attributes, style suggestions, a programmatically constructed native view, and a singleton retaining application context. No Activity context is retained by the controller. Lint report (`verification-0.2.0/lint-debug.xml`).
- All 8 debug instrumentation tests passed on the isolated Android 15/API 35 x86_64 emulator, zero failures/skips. These cover the in-app preview without enabling the listener; actual unlock delivery, Back key/Continue, task completion, snooze, cooldown and card Turn off; and the six existing edit/rotation/PNG/photo/backup/wallpaper-ownership workflows. Final device result (`verification-0.2.0/device-tests.txt`), test APK identities and summary (`verification-0.2.0/test-summary.json`).

The instrumentation fixtures are emulator-only and reject physical hardware before launching an Activity or replacing private list data. The emulator harness grants overlay/notification access solely to test the opt-in runtime. No permission is granted by shell on the personal phone.

The final runtime test starts the controller while MainActivity is genuinely foreground, then uses Android's own screen-off/unlock events and native overlay controls. It runs without Compose/ActivityScenario rules during background transitions. UI preview is tested separately. Snooze resume and cooldown selection in this runtime test use the controller directly; this is not exhaustive UI setup/accessibility coverage.

An initial emulator attempt overlapped host lint work and encountered a Quickstep nonresponse dialog, then failed to find an accessible Compose hierarchy. The run was stopped and is retained as interrupted evidence (`verification-0.2.0/device-tests-host-interrupted.txt`), not a pass. Builds and the subsequent emulator run were separated. This also prevents interpreting emulator wall time as phone performance.

The first complete run passed the preview and six existing workflows but exposed a real unlock delivery defect: `RECEIVER_NOT_EXPORTED` filtered `USER_PRESENT` sent from System UI's separate UID. Pre-fix test result (`verification-0.2.0/device-tests-receiver-before-fix.txt`), live broadcast diagnostic (`verification-0.2.0/unlock-receiver-diagnostic.txt`). The narrowly scoped runtime receiver now uses `RECEIVER_EXPORTED` for `USER_PRESENT` and `SCREEN_OFF`; both are protected system broadcasts. The service remains private. This follows [Android receiver guidance](https://developer.android.com/develop/background-work/background-tasks/broadcasts) and the [AOSP protected-action declarations](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android15-release/core/res/AndroidManifest.xml). Final results below refer to the corrected build.

The next run confirmed overlay delivery and exposed a Back-dispatch defect. The final view handles Back/Escape at its root even when a child has focus, and API 33+ also registers a window Back callback, with a retry after attachment if needed. Removal cancels that registration. First Back failure (`verification-0.2.0/device-tests-back-before-fix.txt`), callback-only failure (`verification-0.2.0/device-tests-back-callback-before-root-fix.txt`). The emulator harness also now unlocks the isolated nonsecure keyguard before its Activity rule, waits for keyguard state during unlock cycles, and verifies app UI readiness before a cold-start run. A further harness timing failure (`verification-0.2.0/device-tests-unlock-harness-before-fix.txt`) is retained rather than counted as a pass.

ActivityScenario ownership/resume and accessibility setup failures in intermediate tests are retained in `verification-0.2.0/device-tests-*-before-fix.txt`. They led to separating the UI preview from runtime integration. The final result above is the complete suite after those changes, not a selection of passing assertions from failed runs. Cold emulator startup also produced System UI/Quickstep nonresponse dialogs; recovery/readiness was checked before the final runs. No emulator timing is a phone-performance claim.

## Visual and export checks

Default-scale views were inspected using a public fixture: [task screen](screenshots-0.2.0/today.png), [Studio](screenshots-0.2.0/studio.png), and [native check-in preview](screenshots-0.2.0/check-in-preview.png). The card's three tasks and Continue/Snooze/Turn off controls fit the 720×1600 emulator screen. The [actual exported Focus PNG](screenshots-0.2.0/bold-wallpaper.png) is 1440×3200 with a valid PNG signature and complete IEND chunk. It visibly includes the priority, supporting tasks, overflow count, and progress, with no private note. Visual check record (`verification-0.2.0/visual-smoke.json`).

## Behavior and data

Existing JSON designs without a wallpaper style decode as Editorial. Check-in opt-in, cooldown, snooze, and last-shown time use device-local preferences excluded from portable backups. Updating does not start the foreground service. Private notes stay off wallpaper, check-in cards, and service notifications.

Task completion in the real overlay and real-task preview uses the same serialized repository save as the main list. Connected wallpaper auto-sync follows repository changes. Preview disclosure explains that checking a real pending task completes it; empty/all-done previews use unstored examples.

## Artifacts and device update

The final R8-optimized development-signed APK is 2,974,407 bytes. SHA-256: `952d16a8d2bb0f9b9aa3814c986451feb9835cc7ee4e1e0208e46f77a872fccc`. Signature verification passed, its certificate matches 0.1.0, and ZIP alignment verification passed with the 16 KiB native alignment check. Build identity (`verification-0.2.0/build-identity.json`), signature (`verification-0.2.0/apk-signature.txt`), alignment (`verification-0.2.0/apk-alignment.txt`), manifest badging (`verification-0.2.0/apk-badging.txt`).

The optimized APK was installed over USB with `install -r` on the same connected physical phone and launched successfully. No uninstall, app-data clear, or fixture test ran on that phone. The installed APK's SHA-256 was read back from Android and matched the built artifact. Its check-in service was confirmed stopped. Update log (`verification-0.2.0/phone-update.txt`), off-state confirmation (`verification-0.2.0/phone-check-in-status.json`). These establish update/launch and artifact identity; they do not extend debug instrumentation coverage to optimized physical unlock behavior.

The source archive excludes local SDK configuration, build caches, signing keys, and dist outputs. Source input fingerprints (`verification-0.2.0/source-fingerprints.json`) identify the main/test sources and build configuration. Packaging checks APK version metadata against source before naming it. See `dist/checksums.json` for final APK/archive delivery hashes.

The user explicitly chose to keep check-ins off on the physical phone. Its listener was confirmed not running, and no overlay grant was bypassed. Physical unlock delivery is therefore untested by choice, rather than inferred from the emulator pass.

## Limits

This is not a production-store release or an accessibility/performance certification. The foreground listener is started by explicit Enable and deliberately does not restart after reboot, force-stop, or OS/process termination. Android/OEM overlay and background restrictions affect delivery. Store review of the API 34+ `specialUse` service remains open.

The card is suppressed for keyguard/screen-off, Still foreground, detected call audio, no pending tasks, snooze, and cooldown. Actual call/VoIP interruption across OEMs is not established by the pure decision tests. Live audio-mode dismissal uses API 31+; Android 9–11 can require manually dismissing a card if a call starts after it is visible.

Physical-phone unlock reliability requires the user's overlay grant and actual unlock interaction. Emulator results must not be read as proof of delivery on every phone. Broad API/OEM coverage, TalkBack, 200% fonts, landscape/foldables, production signing, battery/frame-time measurement, failure injection, and closed-beta work remain in [release gates](RELEASE.md).
