# Still 0.6.0 verification

Date: 14 November 2026. Package `app.still.focus`, version code 10; min API 28, target API 36.

This preview adds inline task capture with explicit date shortcuts, local title/note search, a separate completed section, quick moves between daily/weekly plans, and a shorter progress header. See [changes](CHANGES-0.6.0.md) and the [reference review](DESIGN-REVIEW-0.6.0.md). No competitor assets or source were copied.

## Executed checks

- All **77 JVM/Robolectric tests** passed with no failures, errors, or skips. New tests cover multi-word/case-insensitive title and note matching, completed results, plan isolation, and quick moves against current saved state. Existing data, renderer, wallpaper, offset, popup, and compatibility tests also passed.
- All **16 instrumentation tests** passed on an isolated Android 15/API 35 emulator. The new flows cover keyboard capture with a Tomorrow date, clearing after save, membership preservation on quick moves, private-note search, completed expansion, and reopening. Existing task editing/deletion/undo, rotation, list persistence, wallpaper sync/ownership, and native unlock/blur checks were retained.
- Debug, test, and R8-optimized preview APKs built successfully. Lint passed with **0 errors and 26 warnings**. The [GitHub build/test/lint run](https://github.com/pratham-cloud-ctrl/still-android/actions/runs/43555999463) passed for application source `7918c240b5129cc6b609904ae62908d09449ad01`.
- The exact optimized APK was installed in place on the isolated emulator and its task, search, and completed screens were visually inspected with public sample tasks. [Task screen](screenshots-0.6.0/today.png), [local search](screenshots-0.6.0/search.png), and [completed section](screenshots-0.6.0/completed.png) are unedited captures. Wallpaper pixels and task/backup formats are unchanged by this update.
- APK signature and ZIP alignment checks passed, including the 16 KiB alignment check. The signer matches 0.5.0. No internet permission or account service was added.

An initial emulator startup exceeded its timeout; a later run spanned host inactivity. Early device assertions exposed races between a committed write and the updated UI. The harness now waits for each fixture reset to finish through its own save callback, and for cleared editable text and saved layout state before asserting. A separate existing edit/save timeout passed on isolated rerun. The final suite above was rerun after these harness corrections. A disabled completed-label contrast issue found in review was fixed before the final build. Local raw logs/captures remain excluded from Git and source packages.

## Artifact and limits

Optimized development-signed APK: **3,074,191 bytes**, SHA-256:

```text
f36a21ca6fc8211c6baf82e1ca196491f2c36e35cb6404070a7b34dda7c93d29
```

Application source: `7918c240b5129cc6b609904ae62908d09449ad01`. Subsequent test-harness, documentation, and public-capture commits do not change the application code.

No USB phone was connected for 0.6.0, so this update has not been installed or verified on the owner's physical phone. Earlier phone evidence belongs to its exact earlier build. The comparison uses official published features and developer Play listings; it is not a market-rank study or a hands-on competitor benchmark.

This remains a development preview. No physical-device frame-time/battery measurement, broad launcher/OEM qualification, accessibility certification, production signing, or store approval is claimed. See [release gates](RELEASE.md).
