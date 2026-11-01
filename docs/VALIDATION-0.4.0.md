# Still 0.4.0 verification

Date: 1 November 2026. Package `app.still.focus`, version code 5; min API 28, target API 36. This is a development preview.

## Repair and device diagnosis

The connected phone initially had 0.3.0 installed with no running check-in service. Overlay and notification permissions were already granted. This establishes a stopped listener; it does not establish why it stopped.

The repair changes the native card and preview into a bottom panel, adds bounded unlock-transition retries with live lock checks, and restores a previously enabled listener when Still is opened in the foreground. Android may also recreate the opted-in sticky foreground service after ordinary process reclamation. Explicit Turn off and revoked overlay permission remain respected. No boot receiver, force-stop bypass, or lock-screen/credential automation was added. See [changes](CHANGES-0.4.0.md).

The same-key debug build was installed in place without clearing data. Check-ins were enabled through the app's own control using the existing grants. The user confirmed the bottom panel appeared after a normal physical unlock. Android reported its actual frame as `[0,1115][720,1564]` within usable bounds `[0,68][720,1564]`: **449/1496 pixels, approximately 30%**, above navigation. This is physical-phone evidence for the debug build; final optimized checks are recorded below when complete.

## Checks

- All 48 JVM/Robolectric tests passed, zero failures/errors/skips. Ten new tests cover saved opt-in recovery, preserved snooze/cooldown, revoked permission/explicit Off, 30% sizing, enlarged text, and short-screen scrolling to exit controls.
- Lint: zero errors, 22 warnings. The additional warning suggests a KTX shortcut for constructing a transparent drawable; remaining dependency/style/API warnings are retained.
- Debug, instrumentation, and R8-optimized preview builds succeeded.
- All 11 API 35 emulator instrumentation scenarios passed, zero failures/skips. These include actual unlock/Back/Continue/completion/snooze/cooldown/Turn off, strict native-window sizing against its fitted parent bounds, foreground recovery of a stopped enabled listener, and keeping explicit Off disabled. The existing editing, Cancel, rotation, export, photo, backup, and wallpaper-ownership scenarios also passed. Together with the JVM suite, **59 tests passed**.
- The optimized APK independently showed the real unlock panel, dismissed through Continue, and stopped through Turn off. Android reported frame `[0,1067][720,1504]` inside parent `[0,48][720,1504]`: **437/1456 pixels, approximately 30%**, aligned to the parent's bottom edge. [Actual popup](screenshots-0.4.0/popup-actual.png) and [setup](screenshots-0.4.0/check-in.png) use public sample tasks. The blue area is a separate emulator wallpaper outside Still's window.
- Four screenshot panel-interior crops (x=16–703/y=1150–1489) had zero chromatic pixels. Outside wallpaper/system chrome and rounded-edge compositing are outside this color check. The enlarged-text optimized preview exposed its Stop control by scrolling; the measured native-view tests separately cover enlarged text and short-landscape exit reachability.

The first instrumentation run passed ten scenarios but its new bottom-edge assertion used app-context metrics, which differed from the overlay's fitted system-bar area. WindowManager inspection confirmed the product window was already correctly positioned. The test was corrected to compare the actual overlay frame with its own parent, and the unchanged app passed the full rerun. No application change was made for this harness correction.

The emulator's native preview captures showed glyph-rendering artifacts; these captures remain local rather than being used as product screenshots. The optimized preview was then inspected on the physical phone: labels, task text, and controls were clear. No personal screenshot or task data is included in Git or the source archive. This observation does not establish behavior across all emulators/GPUs.

## Optimized phone update

The optimized development-signed APK passed signature and ZIP alignment checks, including 16 KiB native alignment. Its certificate matches the previous phone preview. It is 2,990,839 bytes with SHA-256 `d50d58e8d5e993cf6d22d95cd7a3981baab820c994558a01256da058ef446082`. Application inputs are from commit `c3f010bdad78ea4f499f854e2e84b26aec00dc48`; the final test harness includes the bounds-assertion correction described above.

It was installed as a same-key in-place update over the test build. Opening Still restored the saved enabled listener without another Enable tap. Its foreground service remained running after returning Home. Android's installed APK hash matched the optimized artifact. No personal task fixtures, data clear, uninstall, or permission bypass was used. The user's real-unlock confirmation above applies to the preceding debug build; the optimized installation/identity/listener checks are distinct evidence.

Raw device/machine diagnostics remain local and excluded from Git. Historical records apply only to their named artifacts. Broader OEM/API, accessibility, battery/performance, production signing, and store-review work remains in [release gates](RELEASE.md).
