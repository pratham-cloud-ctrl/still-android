# Still 0.5.0 verification

Date: 4 November 2026. Package `app.still.focus`, version code 9; min API 28, target API 36.

This preview adds independent **Today** and **This week** lists, a Single list wallpaper choice, a static **Today + week** layout, and optional native **Swipe pages** wallpaper. Old tasks remain in Today. List membership is manual and survives backups; neither list resets on a calendar boundary. Unlock check-ins use Today only. See [changes](CHANGES-0.5.0.md).

## Executed checks

- All **74 JVM/Robolectric tests** passed with zero failures, errors, or skips. New coverage includes JSON v1 migration/round trips, per-list selection and ordering, Today-only check-ins, independent wallpaper sections and progress, note exclusion, monochrome pixels, bounded long-title overflow, live-page identity, launcher offset math, bitmap-size bounds, and system-protected service discovery.
- All **14 instrumentation tests** passed on an isolated Android 15/API 35 emulator. They include weekly creation, Today isolation, moving a task between lists with ID/content preservation, saved layout/list membership, Activity recreation, preview swiping, task CRUD, real PNG export, wallpaper ownership/sync, and native unlock/blur/dismissal behavior. No fixture tests ran on a personal phone.
- Debug, test APK, and R8-optimized preview builds succeeded. Local lint passed with **0 errors and 26 warnings**. The [GitHub build/test/lint run](https://github.com/pratham-cloud-ctrl/still-android/actions/runs/41855979187) passed for application source `7b5cf7bcc9de98616035c3bc405985179d002ddc`.
- The final local consistency build refreshed debug inputs after integration edits and confirmed the optimized preview was up to date. The emulator suite used that refreshed debug APK, after build work had finished. An earlier concurrent build/emulator run was interrupted after UI timeouts under host memory pressure; its raw diagnostics remain local.
- The exact optimized preview was installed in place on the isolated emulator. Public Today and This week fixtures were visually inspected in the app. The real **Save PNG** flow used Android's document picker and produced a valid **1440 × 3200** PNG with Today above This week and independent progress counts.
- **Set swipe wallpaper** opened Android's live-wallpaper picker with the correct name and both-list fallback preview. Choosing **Home screen** activated `StillWallpaperService`; the selected component was confirmed through Android's wallpaper state, and its actual Home output was visually inspected.
- On the test launcher, adding a second occupied Home page enabled ordinary horizontal swipes between complete Today and This week pages. Android's active engine reported offsets **0** and **1**, with a page step of **1**, after swiping back and forth. Public captures show [Today on Home](screenshots-0.5.0/live-home-day.png) and [This week on Home](screenshots-0.5.0/live-home-week.png). Launcher widgets/icons are separate overlays. The original single-page launcher reported a positive step even without a second occupied page, illustrating why the explicit static fallback remains available.
- A weekly task title edited in the optimized app appeared on its live Home page after returning to the launcher; the live component remained selected. Choosing **Today + week**, then applying it to **Home screen** through Still, replaced the Home live component with Android's image-wallpaper component and displayed [both lists together](screenshots-0.5.0/static-dual-home.png). Android preserved the prior Lock wallpaper independently, consistent with applying to Home only.
- APK signature verification and ZIP alignment passed, including the 16 KiB alignment check. The development signer matches 0.4.3.

Public captures: [Today](screenshots-0.5.0/day-list.png), [This week](screenshots-0.5.0/week-list.png), and the [exported two-list wallpaper](screenshots-0.5.0/day-week-wallpaper.png). These use public samples. Raw window, service, test, and host diagnostics are excluded from Git and source packaging.

## Artifact and limits

The optimized development-signed APK is **3,041,427 bytes**, SHA-256:

```text
59a0e54b8fc4ffe759fc3bed655e2fb98718ec2c6014fe4214b8b80fe1da3fa1
```

Application source: `7b5cf7bcc9de98616035c3bc405985179d002ddc`. Later documentation and public captures accompany the release without changing application code.

No USB phone was connected for this feature update, so 0.5.0 has not been installed or verified on the owner's physical phone. The earlier 0.4.3 phone confirmation applies to that build. These results establish recorded emulator behavior, not broad launcher/OEM reliability, physical-device smoothness or battery measurements, accessibility certification, production signing, or store approval.

Swipe pages requires launcher offset support. Missing offsets use the combined fallback; a launcher that reports a constant positive page step may need the user to choose **Today + week** explicitly. Pages alternate from the launcher's leftmost page; Android does not identify its designated default Home page. Lock screens do not provide Home-page swiping. See [release gates](RELEASE.md) for remaining qualification.
