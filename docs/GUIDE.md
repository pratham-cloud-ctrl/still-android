# Using Still

[Back to the repository](../README.md) · [Privacy](PRIVACY.md) · [Changes](../CHANGELOG.md)

## Your tasks

Add a task with **+**, tap its title to edit, star important work, or check it off. Dates and private notes are optional. Use All tasks, Today, and Focus to filter the list. Pending task cards share a dark background and white text; the first task has no separate color highlight.

Bold Focus wallpaper and check-ins rank pending work by explicit focus stars, then overdue/due-today status, retaining manual order within groups. Notes never appear on wallpaper, check-ins, or the foreground-service notification.

## Create and set a wallpaper

1. Open **Studio**. Choose **Bold Focus** for one large task and up to two supporting priorities, or **Editorial** for a White or Black canvas with artwork or a grayscale photo.
2. Adjust position and text size to leave room for your clock and icons. Editorial also offers heading and serif/sans controls. The preview clock is a placement guide and is not part of the saved image.
3. Choose date, progress, and starred-only filtering as needed.
4. Tap **Set wallpaper**, then select Home, Lock, or both screens. You can also save or share a PNG.

Wallpaper checkboxes are pixels. Complete a task inside Still or its interactive check-in panel. Preview, export, and setting share the same renderer, but launchers and lock screens may crop or overlay the image. Short layouts can show fewer tasks and declare overflow; the rest stay in Still.

### Auto-sync

After the first explicit wallpaper setting, auto-sync follows task and design changes while Still still owns the selected wallpaper. Choosing a wallpaper elsewhere pauses sync so Still does not overwrite that replacement. Apply a Still wallpaper again to reconnect it.

Opening Still can refresh an owned wallpaper after a renderer update. With sync off, apply changes manually. The date refreshes after edits or when Still opens; there is no midnight timer or scheduled reminder.

Imported photos are privately copied and downsampled. Preview, export, and wallpaper output render them in grayscale without overwriting the private imported copy or your source photo. Bold Focus uses a fixed black background.

## Unlock check-ins

Check-ins are optional and **off by default**. They show a panel covering approximately the bottom **40% of usable height**, above Android navigation. The preview uses the same presentation and sizing basis.

### Set up

1. Open **Check-in** and tap **Preview the check-in**. With pending tasks, preview completion updates your real list. With no pending tasks, it uses unstored examples.
2. Choose **Every unlock**, **15 min**, or **30 min**. Cooldowns skip otherwise eligible unlocks; they do not schedule popups.
3. Tap the permission-settings button, allow **Display over other apps** for Still, and return.
4. Tap **Enable unlock check-ins**. On Android 13+, allow notifications for shade controls. If denied, stop check-ins from Still's Check-in screen.

Complete tasks in the panel or tap **Continue to phone**. **Back** dismisses the current panel, **Snooze** pauses check-ins for 15 minutes, and **Turn off** disables them. Supporting priorities scroll; on short screens, scroll to reach the actions. There is no sound or forced countdown.

### Background and delivery

The screen behind the panel is strongly blurred and dimmed on supported Android 12+ devices. When Android or the device disables native blur, Still uses stronger dimming. The task panel stays sharp. Taps on the obscured area do not activate other apps; dismissal removes the backdrop. The effect uses Android's window compositor without capturing screen images.

The foreground listener suppresses check-ins while the phone is locked/off, Still is open, no tasks remain, or call audio is detected. Screen-on/unlock events trigger bounded retries while keyguard settles, with live lock-state checks and at most one panel per wake cycle. It never replaces keyguard or asks for credentials.

Android may recover an enabled listener after ordinary process reclamation. Opening Still also restores a previously enabled choice when overlay permission is available, preserving snooze/cooldown. Off stays off. After reboot or force-stop, open Still again; there is no boot restart or force-stop bypass. Android/manufacturer restrictions can still delay or stop delivery.

### Troubleshooting

| What you see | Check |
| --- | --- |
| No panel after unlock | Open Check-in and inspect listener status, overlay permission, pending tasks, snooze, and cooldown. Test from Home or another app; Still suppresses its own popup while open. |
| No panel after reboot or force-stop | Open Still again and check listener status. |
| A dark background without blur | Native blur may be unsupported or disabled by Android, power saving, or current GPU/video restrictions. Strong dimming is the fallback. |
| No notification controls | On Android 13+, inspect notification permission. Snooze and Turn off remain in the Check-in screen. |
| Fewer tasks or actions visible | Scroll inside the panel. It retains its fixed 40% height, including with enlarged text. |
| Wallpaper stopped updating | Check auto-sync and whether another wallpaper replaced Still's. Set a Still wallpaper again to reconnect ownership. |

Call audio is checked before showing on every supported version. Live audio-mode dismissal uses Android 12+; earlier-device interruption behavior still needs qualification.

## Updates and backups

Install a **same-key update** to preserve data. Do not uninstall first. Development previews use a local development signer; an APK from CI usually has a different runner key. Android will reject a signer mismatch. Keep a backup before any signing-key change.

In **Settings**, choose **Save a backup** to export tasks, notes, design, and auto-sync preferences as JSON. Portable backups exclude custom photos, wallpaper ownership IDs, and device-local check-in settings and permissions.

Restore replaces the current list/design and retains the previous private list snapshot. Set wallpaper again to reconnect sync. Android backup/transfer is disabled; uninstalling removes private app data. Exported or shared files are controlled by their destination.

Older saved data remains readable. Designs from 0.1.0 decode as Editorial. Legacy Oat/Sage/Clay/Sand palette keys render White; Dusk/Ink render Black. Updating does not select Bold Focus, discard tasks/notes/artwork, or grant permissions.

For exact checks and remaining limits, see [0.4.3 verification](VALIDATION-0.4.3.md) and [release gates](RELEASE.md).
