# Store listing draft — 0.4.3

Not published. This copy describes the 0.4.3 preview feature set, not a qualified store release. Review against the final signed build, complete the release gates, confirm the brand and app ID, and supply the owner's support/privacy URLs before use. See [current verification](VALIDATION-0.4.3.md).

**Name:** Still: To-Do Wallpapers

**Short description:** Keep your priorities visible with task wallpapers and optional unlock check-ins.

**Description:**

Your list in black and white, right where you will see it.

Still puts your priorities on your home screen, lock screen, or both. Its interface and wallpaper designs use black, white, and neutral grays. Choose Bold Focus for a high-contrast layout with one dominant task and supporting priorities, or choose an Editorial White or Black canvas with personal artwork.

Start with a task. Add a focus star, a date, or a private note. In Editorial, choose editorial or modern type; a simple horizon, paper lines, orbit shapes, or your own photo. Photos render in grayscale while the imported photo copy stays intact.

Adjust text size and list position, with heading controls in Editorial. Keep room for the clock and icons. Set the wallpaper directly, save a PNG, or share your design.

With auto-sync, your wallpaper updates after you change a task or design, and when an updated renderer refreshes a wallpaper Still still owns. If you choose a different wallpaper elsewhere, Still pauses sync. Wallpaper checkboxes are part of the image; check off tasks inside Still or its optional check-in card.

Want a more direct reminder? Preview the optional unlock check-in, then allow Display over other apps and explicitly enable it. After unlock, a sharp monochrome panel covers approximately the bottom 40% of usable screen height. The screen behind is strongly blurred and dimmed on supported Android 12+ devices; a darker backdrop keeps the panel prominent when blur is unavailable. Pending task rows share matching dark backgrounds and white text. Scroll your top three pending priorities, complete a task, or choose Continue to phone, Snooze 15 min, or Turn off. Back also dismisses the panel and its backdrop. Taps on the obscured area do not activate other apps. On very short screens, actions are reached by scrolling the panel. Choose every unlock or a 15/30-minute cooldown. There is no sound or forced countdown.

Check-ins use a foreground listener with notification controls. They stay hidden while the phone is locked, while Still is open, during detected call audio, or when all tasks are done. Android may recover an enabled listener after reclaiming its process; opening Still can restore a previously enabled choice while retaining snooze. Turn off keeps it off. After reboot or force-stop, open Still again. Background restrictions can still affect delivery and recovery; every-unlock behavior is not guaranteed across phones.

No account. No ads. No analytics. Your list lives on your device, and your private notes stay off wallpapers, check-in cards, and service notifications. The native backdrop effect does not capture screen images. Export a backup whenever you like.

**Screenshot sequence:** Monochrome Your day with sample tasks; Bold Focus Studio preview; Actual compact bottom check-in panel with a blurred/dimmed background and sharp controls; Check-in controls and permission explanation; White/Black Editorial controls; Task editor and date picker; Screen destination chooser. Use public sample tasks and screenshots from the final build, identifying blur and dim-only examples accurately. Older popup images are historical and must not represent the 0.4.3 backdrop.

**Required owner decisions:** Product name/app ID clearance, production signing and store account, support email, public privacy-policy URL, country availability, content rating, data-safety answers, foreground-service/overlay declarations, and rollout plan. Store acceptance and device reliability remain unverified; see [release gates](RELEASE.md).
