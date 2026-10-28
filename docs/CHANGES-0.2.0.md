# Still 0.2.0 — attention-first preview

## What changed

- **Your day** now uses a dark, high-contrast layout, a dominant first task, and a compact + button.
- **Bold Focus wallpaper** adds black/white/lime styling: one large priority, up to two supporting tasks, urgency labels, progress, and overflow. Stars lead, then overdue/due-today work, retaining order within groups. Notes stay private. Editorial palettes, photos, and typography remain available.
- **Check-in** adds an in-app preview and optional after-unlock overlay with task completion, Continue to phone, Snooze 15 min, and Turn off. Frequency is every unlock or a 15/30-minute cooldown. Preview checkboxes complete real pending tasks; with none pending, it uses an unstored sample list.
- Explicit Enable starts an event-driven foreground listener. Its notification exposes snooze/stop without titles/notes. No sound, forced timer, keyguard replacement, full-screen intent, accessibility service, usage access, or internet connection is used.

## Updating from 0.1.0

Install as a same-key update; do not uninstall. Existing tasks/design settings are retained. Missing wallpaper-style fields decode as Editorial, so updating does not switch the saved design automatically. Choose Bold Focus in Studio when wanted. Check-ins are disabled by default and need the user's Android overlay grant plus explicit Enable.

Portable backups keep the version 1 data format and now include wallpaper style. They do not carry local check-in settings/permissions or custom photos. Existing wallpaper setting/export/share, dates, notes, filtering, and backup/restore remain available.

## Operational limits

The card is suppressed while locked/off, Still is foreground, all work is done, cooldown/snooze is active, or call audio is detected. Audio mode is checked before showing on all versions; live mode-change dismissal uses API 31+. Earlier devices require separate verification.

After reboot, force-stop, or Android stopping the listener, open Still and enable again. Background/overlay restrictions and OEM popup controls affect delivery. Every unlock is a selected mode, not a cross-device guarantee. With notification permission denied on Android 13+, stop from Still's Check-in screen.

## Evidence and release status

Read [current verification](VALIDATION-0.2.0.md) for executed results and artifact identity. This change log claims no new test/runtime pass. [Release gates](RELEASE.md) include real-phone checks, accessibility/performance work, and Play review of the `specialUse` declaration. The development-signed APK is not a production store release.
