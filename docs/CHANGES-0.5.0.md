# Still 0.5.0 — Today and this week

Still now keeps two independent lists: **Today** and **This week**. Switch lists at the top of the task screen and choose or change membership in the task editor. Existing tasks stay in Today. Due dates filter and rank work within a list; they do not assign membership. Neither list resets automatically at a day or week boundary.

## Wallpaper layouts

- **Single list** renders Today or This week using the selected style.
- **Today + Week** places Today in the upper section and This week in the lower section of one static wallpaper.
- **Swipe pages** is native live wallpaper, activated through Android's system chooser. On launchers that supply usable Home-page offsets, adjacent pages alternate Today and This week. When useful offsets are unavailable, it displays the Today + Week top/bottom fallback. Saved and shared PNGs also use that static fallback.

The active live wallpaper redraws from saved tasks while visible and uses launcher offset callbacks instead of a polling loop. It cannot force a launcher to support wallpaper scrolling. Home-page swiping does not apply to the lock screen: the lock screen uses a static wallpaper you set there or Android's shared-wallpaper choice.

## Data and check-ins

Both lists keep completion, stars, dates, and private notes. Portable backups retain JSON format version 1 and include membership plus wallpaper layout/list selection. Older files without these fields decode as Today tasks and a Single list Today design. Layout restoration does not itself activate a live wallpaper or grant permission.

Unlock check-ins and their preview remain **Today-only**. Pending This week tasks do not cause a popup when Today is complete. The monochrome interface, approximately bottom-40% panel, blur/dim backdrop, and Continue/Snooze/Turn off controls remain part of the check-in presentation.

See [0.5.0 verification](VALIDATION-0.5.0.md) for exact artifacts and executed checks, and [release gates](RELEASE.md) for remaining launcher/device, accessibility, performance, and distribution qualification. Earlier test and phone observations apply to their own builds. This remains a development preview.
