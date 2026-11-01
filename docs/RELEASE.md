# Consumer release gates — 0.4.3

This remains a development preview. Read [0.4.3 verification](VALIDATION-0.4.3.md) for current executed checks. The [0.4.2 record](VALIDATION-0.4.2.md), [0.4.1 record](VALIDATION-0.4.1.md), [0.4.0 record](VALIDATION-0.4.0.md), [0.3.1 record](VALIDATION-0.3.1.md), [0.3.0 record](VALIDATION-0.3.0.md), [0.2.0 record](VALIDATION-0.2.0.md), and [0.1.0 record](VALIDATION.md) are historical; their results do not establish subsequent builds' device, accessibility, or performance behavior.

## Monochrome design release gates

- Inspect task, Studio, Check-in, Settings, onboarding, loading/error, editor, date picker, destination chooser, dialogs, snackbars, launcher/splash, and actual overlay screens from the exact final APK. Verify neutral colors in selected, unselected, disabled, error, and pressed states, without a device accent tint returning through defaults.
- Check text, icons, focus, completion, overdue labels, disabled controls, and destructive actions with TalkBack, large fonts, and high-contrast accessibility settings. Meaning must remain available through words, shape, or state rather than a removed accent color.
- Verify White and Black Editorial canvases, Bold Focus output, and grayscale photo rendering. Imported photo/source files must remain unchanged. Compare preview, exported PNG, and actual home/lock crops.
- Test same-key updates and old backups: legacy palette keys must remain readable, light choices render White and Dusk/Ink render Black, and task/notes/design data must be retained. Confirm a renderer revision refreshes an owned auto-sync wallpaper without overwriting an external replacement or enabling disabled sync.

## Unlock check-in release gates

- Test the exact optimized APK on physical Pixel, Samsung, Xiaomi/Redmi, and Android 9–11 devices. Exercise enable/disable, every unlock, cooldowns, snooze, all-done suppression, overlay revocation, notification denial, Android active-apps Stop, force-stop, reboot, screen-off, keyguard transitions, and opening Still while a card is visible.
- Verify the panel's approximately 40% usable-height geometry, bottom placement above navigation, rounded corners, and sharp foreground over the blurred/dimmed area behind it. Compare actual overlay and in-app preview using the same usable-height basis. Pending task rows must retain uniform dark colors. On small/landscape screens and enlarged text, task and action scrolling must keep Continue, Snooze, and Turn off reachable without expanding into a full-screen window.
- Verify native blur behind on supported Android 12+ devices and stronger dimming on older or blur-disabled devices. Exercise live blur enable/disable changes, battery saver, and relevant video/GPU restrictions; confirm callback cleanup and no lingering backdrop after Back, Continue, Snooze, Turn off, screen-off, or opening Still. Taps in the obscured area must not activate underlying apps. Check actual rendering separately from requested window flags. Blur radius is capped at 150 pixels, consistent with Android's [window-blur guidance](https://source.android.com/docs/core/display/window-blurs); measure its real-phone GPU/frame-time and battery cost before making smoothness claims.
- Verify recovery separately from popup delivery: ordinary Android process reclamation may restart the enabled service; opening Still restores a prior enabled choice only while foreground and with permission, retaining snooze/cooldown. Off must remain off. Test duplicate screen-on/unlock events, delayed keyguard state, repository startup, retry cancellation on screen-off, and one panel per wake cycle. Never show over a still-locked keyguard or infer guaranteed OEM process survival from a unit test.
- Test calls/VoIP during unlock and while a card is open. Audio mode is checked before showing on all supported versions; live audio-mode dismissal uses API 31+. Earlier versions need specific interruption testing and may not immediately dismiss an already visible card when call audio begins.
- Check large fonts, TalkBack, Switch Access, keyboard, navigation modes, cutouts, landscape, foldables/tablets, and 500-task lists. Verify completion persistence and failed writes from the card. Stop/Continue controls must remain reachable.
- Measure real-phone memory, battery, startup/frame time, and completion latency. Review OEM background/popup restrictions. Do not promise universal every-unlock delivery, process survival, 60/120 FPS, or battery superiority.
- Review `SYSTEM_ALERT_WINDOW` and the user-initiated API 34+ `specialUse` service. Supply truthful disclosures, subtype rationale, Play declarations, and requested review evidence. **Store acceptance is unverified.** Android says these use cases are reviewed in Play Console: [foreground-service types](https://developer.android.com/develop/background-work/services/fgs/service-types#special-use).
- Keep opt-in explicit and off by default. Do not add silent boot restart, full-screen intents, accessibility workarounds, PIN capture, or physical-phone permission bypasses to evade Android controls. See [foreground-service background start restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start).

On Android 13+, notification denial can hide the service notification from the shade while Android still shows it in Task Manager. Verify the in-app Turn off route in this state: [notification permission](https://developer.android.com/develop/ui/views/notifications/notification-permission), [Task Manager](https://source.android.com/docs/core/display/task-manager).

## Wallpaper and data gates

- Test home/lock/both, repeated sync, external replacements, work profiles, process restart, low storage, and interrupted saves. Confirm same-key updates preserve earlier lists and Editorial layout/controls. Check-ins require initial explicit Enable; opening Still after an update can recover a previously enabled listener while preserving snooze. An update must not turn on a previously disabled choice.
- Review real clock/notification/icon crops for both styles, extreme titles, multilingual text, focus-only/all-done states, and overflow in short layouts.
- Test photo/document/cloud providers, canceled/failed exports, malformed/large images, grayscale output without changing imported photo data, Unicode/long-note backups, restore replacement, and absence of local check-in settings from portable backups.
- Review dependency warnings, licenses, clean CI, and multiple-API instrumentation. Validate production-signed builds separately and keep evidence tied to exact artifact digests.

## Before publishing

- Confirm name/app ID, source license, support contact, public privacy URL, supported devices, content rating, country availability, store text/screenshots, and data-safety answers. Existing fonts/libraries retain their licenses.
- The owner must privately supply/back up a production key. Set `STILL_KEYSTORE`, `STILL_KEY_ALIAS`, `STILL_STORE_PASSWORD`, and `STILL_KEY_PASSWORD` through the environment; never commit them. Preview builds retain the local debug signer.
- Build `:app:bundleRelease`, then verify final permissions, signatures, ZIP/native alignment, and native page-size behavior. Do not publish the review APK as a production-signed release.
- Run a closed beta and resolve data loss, reproducible crashes/ANRs, unwanted overlays, failed Stop controls, accessibility blockers, and device-specific crops before a wider release.

## Current boundaries

Wallpapers are static; completion happens inside Still or the optional panel. Android may recreate the opted-in listener after ordinary process reclamation; opening Still can recover a previously enabled choice. There is no boot receiver or force-stop bypass, and no guaranteed recovery under OEM background restrictions. No scheduled alarms, recurrence, cloud sync, widgets, lock-screen replacement, or universal unlock guarantee. Still does not save/restore the previous wallpaper.
