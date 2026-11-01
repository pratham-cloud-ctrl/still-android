# Still 0.4.0 — compact unlock check-ins and recovery

## Compact panel

The unlock check-in now occupies approximately the bottom **30% of usable screen height**, above Android's navigation area. It has rounded upper corners, the same black/white/neutral-gray palette, a pending-task count, and compact task rows. The screen above remains visible rather than being covered by a full-screen card.

The top three priorities remain available by scrolling. Continue dismisses the panel; Snooze 15 min and Turn off retain their existing behavior. Normal portrait layouts keep the action rows fixed beneath the task scroll area. On very short screens, the actions join the scroll region so they remain reachable within the same panel height. The in-app preview uses the compact presentation too.

## Listener recovery

- Android may recreate the opted-in foreground listener after ordinary process reclamation. This is an opportunity to recover, not a promise that Android/OEM background management will keep it alive.
- Opening Still restores a previously enabled listener when overlay permission remains available. Recovery runs while Still is foreground, preserves an active snooze and cooldown preference, and leaves a previously disabled choice off. Explicit Enable continues to clear snooze.
- Screen-on and unlock events trigger bounded retries for approximately 4.2 seconds while keyguard/repository state settles. Every attempt checks live screen and lock state; the panel is suppressed while locked, during detected call audio, while Still is foreground, or with no pending tasks. A panel appears at most once per screen-off/wake cycle.
- There is no boot receiver, force-stop bypass, accessibility workaround, lock-screen replacement, or credential capture. After reboot or force-stop, open Still again. Continue, Snooze, and Turn off remain available.

Task/backup formats and wallpaper design settings remain compatible. Use a same-key in-place update to retain data. Existing overlay/notification grants are checked rather than silently bypassed.

See [0.4.0 verification](VALIDATION-0.4.0.md) for executed checks and artifact identity, and [release gates](RELEASE.md) for remaining device, accessibility, performance, and store work. This remains a development preview.
