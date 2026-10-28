# Still 0.3.0 verification

Date: 28 October 2026. Package `app.still.focus`, version code 3; min API 28, target API 36. This is a development preview. Historical [0.2.0 evidence](VALIDATION-0.2.0.md) is retained separately.

Raw verification diagnostics are retained locally and excluded from this GitHub repository; the verification paths below identify those local artifacts.

## Scope

The change replaces warm/lime/orange colors with black, white, and neutral gray across Compose screens, native check-in cards, Material controls/dialogs, splash, launcher, shortcuts, and both wallpaper styles. Editorial now offers White and Black. Legacy palette names remain valid in JSON; their rendered colors are monochrome. Imported photos are rendered in grayscale without rewriting the private source file.

The wallpaper render revision is now part of the saved-image signature, so a connected, owned Still wallpaper can refresh after this renderer update. External wallpaper ownership and disabled auto-sync are respected. Tasks, notes, ordering, dates, check-in policy and consent remain in the existing data formats.

## Verification

- Source audit: all Kotlin/XML color literals in `app/src/main` are achromatic; resource XML parses. Audit (`verification-0.3.0/color-source-audit.json`).
- 38 JVM/Robolectric tests passed with zero failures/errors/skips. This includes Focus grayscale pixels, all legacy palette/artwork combinations, and a color-photo fixture that verifies grayscale output and unchanged original file bytes. Results (`verification-0.3.0/unit-results.json`).
- All 8 debug instrumentation scenarios passed on the isolated Android 15/API 35 emulator, zero failures/skips: preview, actual unlock/Back/Continue/completion/snooze/cooldown/Turn off, edit/undo, rotation, PNG export, photo import, backup/restore, and ownership-aware wallpaper sync. Full result (`verification-0.3.0/device-tests.txt`), test APK identities (`verification-0.3.0/test-summary.json`).
- Debug/test and optimized preview builds succeeded. Lint: zero errors, 21 warnings, including dependency updates, style suggestions, API-only attributes, programmatic native view construction, and an application-context singleton warning. Lint (`verification-0.3.0/lint-debug.xml`).
- The optimized APK was independently exercised with a public list. [Screenshots](screenshots-0.3.0/today.png) cover the task screen, editor, date picker, Focus/White/Black Studio, Settings, Check-in setup, native preview, and actual unlock card. All ten app-view crops contain zero chromatic pixels. The audit covers x=0–719/y=48–1489 of the 720×1600 captures; Android's status/navigation bars are excluded. Pixel audit (`verification-0.3.0/screenshot-pixels.json`). Secondary text color pairs were also calculated at 5.74:1 or higher; this is not an accessibility certification. Ratios (`verification-0.3.0/text-contrast.json`).
- The optimized app set the public Focus wallpaper to both screens. System wallpaper state and the [Home screenshot](screenshots-0.3.0/home-wallpaper.png) confirmed the new monochrome image. A transient snackbar confirmation was missed by the automation, so that check used persistent system/visual evidence instead. Home includes Android launcher widgets/icons outside Still's palette. The actual unlock card was subsequently shown and its native Turn off control stopped the listener. Optimized smoke (`verification-0.3.0/optimized-smoke.json`).

Fixture instrumentation is run only on an isolated emulator. Physical-device guards execute before fixture writes. The connected personal phone receives only a same-key in-place optimized APK update; no personal task fixtures or data clear.

## Artifact and phone update

The optimized development-signed APK is 2,974,451 bytes, SHA-256 `40add272b9eb622c2ede720dd0b646b99d78aaf84d747dfe18e7e6069f9d4a88`. Its signature matches the previous preview, signature verification passed, and ZIP alignment passed including the 16 KiB native alignment check. Identity (`verification-0.3.0/build-identity.json`), signature (`verification-0.3.0/apk-signature.txt`), alignment (`verification-0.3.0/apk-alignment.txt`), manifest (`verification-0.3.0/apk-badging.txt`).

The same optimized APK was installed over USB with `install -r` and opened successfully on the connected physical phone. The installed APK hash was read back and matched the artifact. The popup was running before the update and was restored through the app afterward; actual service state was checked. No shell grant of overlay permission or personal list replacement was used. Install log (`verification-0.3.0/phone-update.txt`), phone status (`verification-0.3.0/phone-status.json`). This establishes installed identity, launch and listener status; the new physical popup's rendering and real unlock behavior are not inferred solely from service state. Optimized rendering/unlock smoke above is emulator evidence.

Controller, service and Activity sources are unchanged from the verified 0.2.0 runtime. Runtime comparison (`verification-0.3.0/runtime-preservation.json`). Input fingerprints (`verification-0.3.0/source-fingerprints.json`) identify the final application/test/build inputs. `dist/checksums.json` identifies the delivery APK and source archive. The archive excludes build caches, local SDK configuration, signing keys, and dist outputs.

## Boundaries

Only Still-owned surfaces are themed; Android's keyboard, permission dialogs, notification shade, launcher chrome and other apps use their own system themes. Grays are used for secondary text, outlines and disabled states. Anti-aliasing also creates neutral intermediate values.

API/OEM breadth, TalkBack/large-font certification, battery/frame-time qualification, production signing and store review remain open in [release gates](RELEASE.md). The unlock listener remains opt-in and can be stopped by reboot, force-stop, an app update, or Android/OEM background management. Actual unlock coverage must be distinguished from in-app preview and service-running status.
