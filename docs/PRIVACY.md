# Still privacy notice — 0.6.0 development preview

Still processes Today and This week tasks, wallpaper designs, optional native live wallpaper, and optional unlock check-ins on the Android device. It has no internet permission, account system, advertising SDK, or analytics SDK.

## Private app data

Task titles, notes, dates, completion state, Today/This week membership, design/layout settings, and a downsampled copy of a chosen photo are held in private app storage. Membership is chosen manually; changing the date does not reset lists or move tasks. Android receives an image when you set static wallpaper, with wallpaper backup disabled for that call. Android app backup/device transfer are excluded by the supplied configuration.

The monochrome design converts photos to grayscale only while rendering previews, exports, and wallpaper images. It does not overwrite the private imported photo copy or the source image selected through Android's picker. Retaining the imported copy does not add it to portable backups.

Titles can appear on wallpapers and in the optional interactive check-in card. Notes appear on neither. Anyone looking at the screen can see visible tasks. The service notification contains running/snooze status and controls, not task titles or notes.

## Optional live wallpaper

Choosing Swipe pages opens Android's native live-wallpaper chooser. Activation requires the user's system selection. While active and visible, the wallpaper renders from saved tasks and receives launcher page-offset callbacks to alternate Today and This week. It does not inspect Home-screen icons, other apps' contents, or usage history, and does not use a screenshot, accessibility service, or usage-access permission to determine the page.

Launchers without useful offsets receive the top/bottom presentation containing both lists. Static PNG export of Swipe pages also uses that fallback. Lock-screen presentation follows the static wallpaper or Android's system selection; Home-page swiping is not available there. The live wallpaper uses data-change and offset callbacks rather than a polling loop, and does not transmit task or page-position data.

## Optional unlock check-ins

Check-ins are disabled by default and use Today tasks only. After the user grants **Display over other apps** and explicitly enables the feature, a foreground service listens for screen-on, screen-off, and unlock events and can show pending Today priorities in a panel covering approximately the bottom 40% of usable screen height. Pending This week tasks alone do not cause a popup. It does not replace Android keyguard, capture a PIN/password, inspect other apps' contents, or use accessibility-service, usage-access, microphone, or phone-state permissions. It checks screen/keyguard state, Still's own foreground state, and audio mode when deciding whether to show. Screen-on/unlock events may trigger retries for up to approximately 4.2 seconds while lock state settles; each attempt checks live state, and the panel remains hidden while locked.

While the popup or its preview is visible, Android blurs and dims the screen behind it where native cross-window blur is available. The panel itself remains sharp. If the device or operating system disables blur, Still uses stronger dimming. This effect is performed by Android's window compositor; Still does not capture, read, store, or transmit screen images, and adds no screen-capture or MediaProjection permission. The temporary blur-availability listener is removed when the popup/preview closes.

Device-local preferences store opt-in status, cooldown, snooze expiry, and last check-in time. They are separate from portable backups and excluded from app backup/transfer. Android may recreate a previously enabled foreground listener after ordinary process reclamation. Opening Still can also restore that previously enabled listener when overlay permission remains available, preserving an active snooze. Turning check-ins off disables this recovery. No boot receiver or force-stop bypass is used; after reboot or force-stop, the user must open Still again. Recovery and delivery remain subject to Android/OEM restrictions.

The Check-in screen and compact panel offer Snooze and Turn off, and Continue dismisses the current panel. Back also dismisses it. Taps on the obscured area do not activate underlying apps while the popup is present. Dismissal removes the blur/dim backdrop. Supporting tasks are scrollable; on very short screens the actions share the scroll region so they remain reachable. Notification permission controls shade visibility; Android may still identify the running foreground service in its active-apps interface.

Completing a task in the card or real-task preview updates the private Today list and can update connected wallpaper. The sample preview shown when Today has no pending tasks is not stored as the user's list.

With static wallpaper auto-sync enabled and ownership intact, a rendering update can refresh the selected Still image when the app opens. If the system wallpaper IDs indicate a replacement chosen elsewhere, Still pauses static sync instead. This processing stays on the device.

## Export, sharing, and restore

Exports go to the location the user selects. Sharing creates a cached PNG and grants the chosen recipient access. Cached images older than a day are cleared on a later share. The destination provider or recipient controls exported copies.

Portable JSON backups include both task lists, membership, notes, wallpaper layout/list choice, other design settings, and wallpaper-sync preferences. They exclude custom photos, wallpaper ownership IDs, and device-local check-in preferences/permissions. The choice to activate a live wallpaper remains an Android system action. Restore replaces both lists/design and keeps a private `before-restore.json` snapshot; another restore replaces that snapshot. If saved data is unreadable, Still offers restore or a fresh list without silently discarding the damaged file.

Uninstalling removes private app data. Exported/recipient copies are governed by their providers. This implementation does not promise forensic erasure or protection on a compromised device. A production notice needs the owner's legal entity and support contact before publication.

Task search runs entirely on device across the selected list’s titles and private notes. Queries are not sent to a service or included in wallpaper output. Quick capture and plan moves use the existing private list storage.
