# Still 0.4.2 verification

Date: 1 November 2026. Package `app.still.focus`, version code 7; min API 28, target API 36.

The fixed unlock panel height increased from 30% to **40% of usable screen height**. The native overlay and its preview use the shared geometry multiplier; on API 30+ the preview now subtracts system bars from current window metrics, matching the overlay's sizing basis. Uniform dark task rows, completion callbacks, listener recovery, data, and wallpaper rendering are unchanged. See [changes](CHANGES-0.4.2.md).

## Executed checks

- All **48 JVM/Robolectric tests** passed with zero failures, errors, or skips. Existing geometry checks now expect 40%; the native-view checks retain fixed portrait actions and reachable enlarged-text/short-landscape controls.
- Debug and R8-optimized preview builds succeeded. The [GitHub build, tests, and lint](https://github.com/pratham-cloud-ctrl/still-android/actions/runs/41291473179) also passed for application source `5ca17bc700ad375daba1b4f2cc135ea698ee390e`.
- The same-key debug update and subsequent optimized update were installed in place on the connected phone. No data clear, uninstall, personal task fixture, or permission bypass was used. The enabled listener resumed after opening Still and remained running.
- The optimized native preview was visually inspected on that phone. Its actual window frame was `[0,966][720,1564]` within parent `[0,68][720,1564]`: **598/1496 pixels = 39.97%**, bottom-aligned above navigation. All three displayed priorities and Continue/Snooze/Turn off were visible, and task rows retained consistent dark colors. Private screenshots/raw device diagnostics are excluded from Git and packaging.
- Signature verification and ZIP alignment passed, including 16 KiB native alignment. The signer matches 0.4.1, and the phone's installed APK hash matched the optimized artifact.

## Artifact and scope

The optimized development-signed APK is **2,990,835 bytes**, SHA-256:

```text
e2445096854a13d6e32a819d52e81f7fa461741a76dbaa25b0033e2768e9a141
```

This is a sizing patch. No new actual-unlock/device instrumentation run was performed for 0.4.2; the physical measurement above is the optimized in-app preview, and the real overlay uses the same shared geometry. Historical [0.4.0](VALIDATION-0.4.0.md) and [0.4.1](VALIDATION-0.4.1.md) records describe their own exact artifacts and interaction coverage.

This remains a development preview. Broader device/API, accessibility, performance, production-signing, and store-review qualification remains in [release gates](RELEASE.md).
