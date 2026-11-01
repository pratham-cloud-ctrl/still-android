# Still 0.4.1 verification

Date: 1 November 2026. Package `app.still.focus`, version code 6; min API 28, target API 36.

This is a small visual change to the main task list and native popup: all pending task rows now use consistent colors. Task ordering, callbacks, data, wallpaper rendering, and the verified 0.4.0 unlock lifecycle are unchanged. See [changes](CHANGES-0.4.1.md).

All 48 JVM/Robolectric tests passed with zero failures, errors, or skips. The debug APK compiled and was installed in place on the connected phone with the same signing key, retaining data and check-in preferences.

The main list and native preview were visually inspected on that phone. Three sampled list-card backgrounds were identically RGB `(26,26,26)`; two sampled popup-card backgrounds were identically RGB `(17,17,17)`. Text and checkbox contrast remained clear. These private captures and raw diagnostics are excluded from Git and source packaging; no personal fixtures or task edits were used.

Controller, service, Activity, data model/repository, and wallpaper renderer are unchanged from the 0.4.0 source. No new device instrumentation was run for this color-only patch. The historical [0.4.0 validation](VALIDATION-0.4.0.md) describes that exact build's broader interaction coverage.

The local R8-optimized preview build succeeded. Signature verification and ZIP alignment (including 16 KiB native alignment) passed, and the signer matches 0.4.0. The APK is 2,990,835 bytes with SHA-256 `d78aa49726bf5a92fa43cd0c60dcb2ca0307639011bb90f83ae6c18e5da3da89`. Application source: `8070c6e9093ac4f287cb988fe40adcf7e1720b73`.

The optimized APK replaced the debug build in place on the phone, opened successfully, and its installed hash matched the built artifact. The enabled listener resumed and remained running. No uninstall, data clear, permission bypass, or personal-phone fixture test was used.

The [GitHub build and checks](https://github.com/pratham-cloud-ctrl/still-android/actions/runs/41281930503) also passed. CI artifacts use the runner's development signer; the downloadable preview uses the same local development signer as the phone's earlier builds. This remains a development preview, with broader device/accessibility/performance/store qualification outside this small visual patch.
