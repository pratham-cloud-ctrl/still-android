# Store listing draft — 0.6.0

Not published. This copy describes the 0.6.0 preview feature set, not a qualified store release. Review against the final signed build, complete the release gates, confirm the brand and app ID, and supply the owner's support/privacy URLs before use. See [current verification](VALIDATION-0.6.0.md).

**Name:** Still: To-Do Wallpapers

**Short description:** Daily and weekly task wallpapers, swipe pages, and optional unlock check-ins.

**Description:**

Today and this week, in black and white, right where you will see them.

Still keeps independent Today and This week lists and puts your priorities on your screen. Switch lists at the top, add a task, and choose its list in the editor. Add a focus star, a date, or a private note. These lists are yours to manage: days and weeks do not automatically clear them, and changing a due date does not move a task.

Capture a task inline and add a Today or Tomorrow due date in a tap. Use local search to find words in titles and private notes. Expand completed work when you need it, and use Do today or To week to move a task between plans without re-entering its details.

Choose Single list for Today or This week, or Today + Week to place one list at the top and the other at the bottom of a static wallpaper. Choose Swipe pages for native live wallpaper that alternates the lists across adjacent Home pages on supported launchers. Confirm it through Android's wallpaper chooser. If the launcher does not supply usable page offsets, both lists appear in the top/bottom layout. Saved and shared PNGs use that same static fallback.

Home-page swiping applies to Home, not the lock screen. Set a static wallpaper on Lock, or use the wallpaper choice Android offers through its system controls.

The interface and designs use black, white, and neutral grays. Bold Focus gives priorities large type; Editorial offers a White or Black canvas. Single-list and individual swipe pages can use editorial or modern type, horizon/paper/orbit artwork, or your own grayscale photo. The top/bottom layout keeps fixed headings and positions, with theme, artwork/photo, text-size, and type controls. The imported photo copy stays intact.

Adjust the supported text and placement controls to keep room for clocks and icons. Set a static wallpaper on Home, Lock, or both, select the live wallpaper through Android, save a PNG, or share your design.

With auto-sync, a static wallpaper updates after task/design edits while Still still owns it. If you choose a different wallpaper elsewhere, Still pauses static sync. The active live wallpaper redraws from saved tasks while visible without a polling loop. Wallpaper checkboxes are part of the image; check off tasks inside Still or its optional Today check-in card.

Want a more direct reminder of Today? Preview the optional unlock check-in, then allow Display over other apps and explicitly enable it. After unlock, a sharp monochrome panel covers approximately the bottom 40% of usable screen height. The screen behind is strongly blurred and dimmed on supported Android 12+ devices; a darker backdrop keeps the panel prominent when blur is unavailable. Pending rows share matching dark backgrounds and white text. Scroll your top three pending Today priorities, complete a task, or choose Continue to phone, Snooze 15 min, or Turn off. Back also dismisses the panel and its backdrop. Taps on the obscured area do not activate other apps. On very short screens, actions are reached by scrolling the panel. Choose every unlock or a 15/30-minute cooldown. There is no sound or forced countdown.

Check-ins use a foreground listener with notification controls and stay scoped to Today. They stay hidden while the phone is locked, while Still is open, during detected call audio, or when Today has no pending tasks, even if This week still has work. Android may recover an enabled listener after reclaiming its process; opening Still can restore a previously enabled choice while retaining snooze. Turn off keeps it off. After reboot or force-stop, open Still again. Background restrictions can still affect delivery and recovery; every-unlock behavior is not guaranteed across phones.

No account. No ads. No analytics. Both lists live on your device, and private notes stay off wallpapers, check-in cards, and service notifications. The native backdrop effect does not capture screen images. Export a backup of both lists and their design whenever you like.

**Screenshot sequence:** Today and This week selectors with public sample tasks; task-editor list choice; Today + Week top/bottom wallpaper; Swipe pages on a launcher with confirmed offsets; no-offset fallback; Android live-wallpaper chooser; Today-only blurred unlock panel; Single list and White/Black Editorial controls. Use final-build screenshots and identify launcher-dependent swipe, fallback, blur, and dim-only examples accurately. The 0.4.3 README images are historical and must not represent new 0.6.0 controls or live-wallpaper behavior.

**Required owner decisions:** Product name/app ID clearance, production signing and store account, support email, public privacy-policy URL, country availability, content rating, data-safety answers, foreground-service/overlay declarations, and rollout plan. Store acceptance and device reliability remain unverified; see [release gates](RELEASE.md).
