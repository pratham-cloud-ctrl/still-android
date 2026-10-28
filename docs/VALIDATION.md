# Verification — 21 October 2026

**Stage: working development preview. Physical-device beta and production release remain open.**

Raw verification diagnostics are retained locally and excluded from this GitHub repository; the verification paths below identify those local artifacts.

## Executed checks

| Check | Result | Evidence |
|---|---|---|
| Unit/framework tests | 15 passed; 0 failed; 0 errors | `verification/unit-tests.xml` |
| Android interaction tests | 6 passed; 0 failed; 0 errors on Android 15 / API 35 x86_64 emulator | `verification/device-tests.xml` |
| Android lint | 0 errors, 15 warnings; no error baseline or error suppression | `verification/lint.txt` |
| Optimized review APK | R8 build completed; 2,924,755 bytes; local development signer | `verification/build.log`, `verification/signature.txt` |
| Signature and packaging | APK Signature Scheme v2 verifies; ZIP alignment check with `-P 16` passed | `verification/signature.txt`, `verification/zipalign.txt` |
| Native library alignment | All load segments in the four bundled graphics-path ABIs have 16 KiB alignment | `verification/native-alignment.json`; this is not a 16 KiB-device runtime test |
| All palettes and artwork | Real native Canvas pixels rendered for 6 palettes × 3 backgrounds | `StillCoreTest.everyPaletteAndLayoutRendersRealPixelsWithoutMutatingTasks` |
| Task lifecycle | Add, edit, star, complete, remove, and Undo exercised through Compose controls | `StillDeviceTest.createEditCompleteDeleteAndUndo` |
| Screen recreation | Unsaved editor text survived Activity recreation; saving updated the original task without a duplicate | `rotationKeepsTheEditingTaskAndUnsavedWords` |
| Photo import | Generated 4000 × 2000 image copied to private storage and downsampled to a maximum edge of 1920; photo excluded from portable backup | `largePhotoIsCopiedDownsampledAndExcludedFromPortableBackup` |
| Export | Real PNG decoded at 1440-pixel width, with the selected theme preserved | `studioChangesAreSavedAndRealPngExports` |
| Backup and restore | Tasks/design round trip; previous list snapshot retained; malformed import left active data unchanged | `backupRestoreRoundTripAndMalformedImportLeaveDataSafe` |
| Actual Android wallpaper setting | Both-screen selection through the UI, system IDs checked, task change synced, external wallpaper replacement caused sync to pause | `wallpaperAppliesSyncsAndPausesAfterExternalReplacement` |
| Exact optimized APK smoke check | Installed/launched; sample list/settings survived force-stop/reopen; lock wallpaper ID changed from 3 to 4 after task completion; both launcher shortcut routes opened | `verification/optimized-smoke.json` |
| Optimized image saving through picker | Android CreateDocument saved a complete 1440 × 3200 PNG to Downloads; retrieved and visually inspected after export completion | `screenshots/wallpaper-export.png`, `verification/optimized-smoke.json` |

Machine-readable results: `verification/results.json`. The final build log and package inspection are retained with the verification artifacts.

The ownership test exposed Android's shared home/lock wallpaper representation: a separate lock wallpaper ID may be negative when both screens use the system image. The implementation preserves and compares that state rather than requiring two positive IDs. [Android WallpaperManager documentation](https://developer.android.com/reference/android/app/WallpaperManager#getWallpaperId(int)).

## Visual review

Screenshots under `screenshots/` are actual emulator captures, with a clearly identified sample list. The interface uses bundled Instrument Serif and DM Sans; the source revision, licenses, and font digests are recorded in `font-sources.json` and `THIRD_PARTY_NOTICES.md`.

The task list was moved above the decorative wallpaper card after reviewing the phone-sized interface. Wallpaper preview, export, and setting share one renderer. The illustrated clock/navigation guide is UI-only and is not baked into the image.

## Limits of this evidence

The emulator ran on a 16 GB Windows host alongside the build tools. Memory pressure affected responsiveness, especially during R8 optimization. No emulator launch time, frame time, or animation observation is treated as a physical-phone performance benchmark. No claim of 60/120 FPS, top-of-market smoothness, battery superiority, or broad OEM qualification has been established.

On the optimized smoke run, the emulator's launcher and System UI displayed not-responding dialogs while the host was under memory pressure. These cleared after freeing the completed build daemon's memory and dismissing the system dialogs. This run establishes scoped function, not consumer performance or ANR qualification. An initial screenshot/export capture was taken before the UI/export finished; the final saved example was retrieved after its PNG end chunk was present and was visually inspected.

The passing tests are scoped to the recorded scenarios and API 35. They do not establish all picker/provider combinations, all Android versions, TalkBack quality, RTL correctness, every script/font combination, arbitrary photo robustness, or 500-task performance. Activity recreation is not equivalent to a process-death or reboot test.

The APK uses a local development signer for review. It is not a production-signed store release. CI configuration is supplied for a standalone repository rooted at this project folder, but a remote CI run has not been performed. The surrounding workspace is an uncommitted parent repository containing another project; no unrelated files were replaced.

See [RELEASE.md](RELEASE.md) for the remaining consumer-release checks.
