# Using Still

[Back to the repository](../README.md) · [Privacy](PRIVACY.md) · [Changes](../CHANGELOG.md)

## Your tasks

Use the top **Today** and **This week** selectors to keep two independent lists. Add with **+**, choose its list in the editor, tap a title to edit or move it between lists, star important work, or check it off. Dates and private notes are optional. Existing tasks remain in Today when updating.

For faster capture, type in the task field below the list selectors and tap **Add** or your keyboard's **Done** action. Choose No date, Today, or Tomorrow while typing; these set a due date without changing list membership. Your text clears after a successful save and stays available if saving fails. Use **+** for the full editor.

Tap **Search** to match words in titles and private notes within the selected list and current filter. Every word must match somewhere in the title or note; search ignores case. Matching completed tasks are included. Tap Close to clear the search. Search does not change wallpaper output or expose notes there.

Completed work appears in a separate section. Expand it to reopen a task; an all-complete list shows it initially. Search includes completed results automatically. **Do today** moves a weekly task into Today; **To week** moves a daily task into This week. The same task keeps its notes, date, star, and completion state.


These are manually managed lists, not schedules: Today is not cleared at midnight, This week is not reset on Monday, and a due date does not move a task between them. Within the chosen list, All tasks, Due today, and Focus filter the work. Due today includes overdue dates. Pending cards share a dark background and white text; the first task has no separate color highlight.

Bold Focus wallpaper ranks pending work within each displayed list by explicit focus stars, then overdue/due-today status, retaining manual order within groups. Check-ins use this ordering for Today only. Notes never appear on wallpaper, check-ins, or the foreground-service notification.

## Create and set a wallpaper

1. Open **Studio** and choose a [wallpaper layout](#wallpaper-layouts). For Single list, select Today or This week. In Swipe pages, swipe the preview to inspect both lists.
2. Choose **Bold Focus** for large priorities, or **Editorial** for a White or Black canvas with artwork or a grayscale photo.
3. Adjust the supported position and text controls to leave room for your clock and icons. Single list and individual swipe pages retain Editorial heading, artwork/photo, and type controls. The top/bottom layout uses fixed Today/This week headings and positions, while retaining its theme, artwork/photo, text-size, and serif/sans controls. The preview clock is a placement guide and is not part of the saved image.
4. Choose date, progress, and starred-only filtering as needed.
5. For static layouts, tap **Set wallpaper** and select Home, Lock, or both. For Swipe pages, open and confirm Android's live-wallpaper chooser. You can also save or share a PNG.

Wallpaper checkboxes are pixels. Complete a task inside Still or its interactive check-in panel. Preview, export, and setting share the same renderer, but launchers and lock screens may crop or overlay the image. Short layouts can show fewer tasks and declare overflow; the rest stay in Still.

### Wallpaper layouts

| Layout | Presentation |
| --- | --- |
| **Single list** | Today or This week on one static wallpaper, using the chosen style. |
| **Today + Week** | Today in the upper section and This week in the lower section of one static wallpaper. |
| **Swipe pages** | A native live wallpaper that alternates Today and This week across adjacent Home pages when the launcher supplies usable page offsets. |

For Swipe pages, Android's system chooser is the final activation step. Return to Home after confirming it and swipe between pages. The launcher must support wallpaper scrolling/offset callbacks; adding a second Home page or enabling its wallpaper-scrolling option may be necessary. Still cannot force a launcher to supply offsets.

Page order starts with Today on the launcher's leftmost wallpaper page, followed by This week, then repeats. Android does not identify which page the launcher has marked as its default Home page.

When useful Home-page offsets are unavailable, the live wallpaper shows the top/bottom Today + Week presentation so both lists remain visible. Exporting or sharing a PNG while Swipe pages is selected also produces that static top/bottom fallback.

If a launcher reports a page step but holds the wallpaper still, select **Today + week** explicitly in Studio for the reliable top/bottom layout.

Home-page swiping applies to the Home screen. The lock screen uses the static wallpaper you set there, or the wallpaper Android chooses to share through its system controls; it does not provide Home-page swiping.

### Auto-sync

After the first explicit static-wallpaper setting, auto-sync follows task and design changes while Still still owns the selected wallpaper. Choosing a wallpaper elsewhere pauses static sync so Still does not overwrite that replacement. Apply a Still static wallpaper again to reconnect it.

Opening Still can refresh an owned static wallpaper after a renderer update. With static sync off, apply changes manually. The active live wallpaper redraws from saved tasks while visible, using data-change and launcher-offset callbacks rather than a polling loop. The lists do not schedule resets, alarms, or reminders.

Imported photos are privately copied and downsampled. Preview, export, and wallpaper output render them in grayscale without overwriting the private imported copy or your source photo. Bold Focus uses a fixed black background.

## Unlock check-ins

Check-ins are optional and **off by default**. They show a panel covering approximately the bottom **40% of usable height**, above Android navigation. The preview uses the same presentation and sizing basis.

### Set up

1. Open **Check-in** and tap **Preview the check-in**. It uses pending Today tasks and completion updates your real Today list. If Today has no pending tasks, preview uses unstored examples; This week tasks do not replace them.
2. Choose **Every unlock**, **15 min**, or **30 min**. Cooldowns skip otherwise eligible unlocks; they do not schedule popups.
3. Tap the permission-settings button, allow **Display over other apps** for Still, and return.
4. Tap **Enable unlock check-ins**. On Android 13+, allow notifications for shade controls. If denied, stop check-ins from Still's Check-in screen.

Complete tasks in the panel or tap **Continue to phone**. **Back** dismisses the current panel, **Snooze** pauses check-ins for 15 minutes, and **Turn off** disables them. Supporting priorities scroll; on short screens, scroll to reach the actions. There is no sound or forced countdown.

### Background and delivery

The screen behind the panel is strongly blurred and dimmed on supported Android 12+ devices. When Android or the device disables native blur, Still uses stronger dimming. The task panel stays sharp. Taps on the obscured area do not activate other apps; dismissal removes the backdrop. The effect uses Android's window compositor without capturing screen images.

The foreground listener suppresses check-ins while the phone is locked/off, Still is open, Today has no pending tasks, or call audio is detected. Pending This week tasks do not trigger a popup. Screen-on/unlock events trigger bounded retries while keyguard settles, with live lock-state checks and at most one panel per wake cycle. It never replaces keyguard or asks for credentials.

Android may recover an enabled listener after ordinary process reclamation. Opening Still also restores a previously enabled choice when overlay permission is available, preserving snooze/cooldown. Off stays off. After reboot or force-stop, open Still again; there is no boot restart or force-stop bypass. Android/manufacturer restrictions can still delay or stop delivery.

### Troubleshooting

| What you see | Check |
| --- | --- |
| No panel after unlock | Open Check-in and inspect listener status, overlay permission, pending Today tasks, snooze, and cooldown. Test from Home or another app; Still suppresses its own popup while open. |
| No panel after reboot or force-stop | Open Still again and check listener status. |
| A dark background without blur | Native blur may be unsupported or disabled by Android, power saving, or current GPU/video restrictions. Strong dimming is the fallback. |
| No notification controls | On Android 13+, inspect notification permission. Snooze and Turn off remain in the Check-in screen. |
| Fewer tasks or actions visible | Scroll inside the panel. It retains its fixed 40% height, including with enlarged text. |
| Static wallpaper stopped updating | Check auto-sync and whether another wallpaper replaced Still's. Set a Still static wallpaper again to reconnect ownership. |
| Swiping Home pages does not switch lists | Confirm Still's live wallpaper in Android's chooser, use more than one Home page, and inspect the launcher's wallpaper-scrolling option. If usable offsets are unavailable, both lists appear in the top/bottom fallback. |
| Saved PNG shows both lists rather than swipe pages | A PNG is static. Swipe pages exports the Today + Week top/bottom fallback. |
| A task did not move when its due date changed | List membership is manual. Edit the task and choose Today or This week. |

Call audio is checked before showing on every supported version. Live audio-mode dismissal uses Android 12+; earlier-device interruption behavior still needs qualification.

## Updates and backups

Install a **same-key update** to preserve data. Do not uninstall first. Development previews use a local development signer; an APK from CI usually has a different runner key. Android will reject a signer mismatch. Keep a backup before any signing-key change.

In **Settings**, choose **Save a backup** to export both lists, their membership, notes, wallpaper layout/list choice, other design settings, and auto-sync preferences as JSON. Portable backups exclude custom photos, wallpaper ownership IDs, and device-local check-in settings and permissions.

Restore replaces both lists/design and retains the previous private list snapshot. Set wallpaper again to reconnect static sync; choose the live wallpaper through Android if it is not already active. Restoring a layout choice does not activate a wallpaper or grant permission. Android backup/transfer is disabled; uninstalling removes private app data. Exported or shared files are controlled by their destination.

Older saved data remains readable. Tasks without a list field become Today tasks, and older designs retain Single list with Today selected. Designs from 0.1.0 decode as Editorial. Legacy Oat/Sage/Clay/Sand palette keys render White; Dusk/Ink render Black. Updating does not select Bold Focus or Swipe pages, discard tasks/notes/artwork, or grant permissions.

For exact checks and remaining limits, see [0.6.0 verification](VALIDATION-0.6.0.md) and [release gates](RELEASE.md). Earlier verification records apply to their own builds.
