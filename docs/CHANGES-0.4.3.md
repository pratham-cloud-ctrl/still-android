# Still 0.4.3 — focused popup backdrop

The unlock popup and its preview now request strong native blur behind the window, with a dark overlay, so the task panel stays sharp while the screen behind it recedes. The panel remains approximately the bottom **40% of usable screen height**, with uniform dark task rows and white text.

On supported Android 12+ devices, the blur radius is 96 dp capped at 150 pixels, with a 55% dim amount. If cross-window blur is unavailable or Android disables it, the backdrop uses 85% dimming instead. Availability changes are followed while the popup/preview is visible. Native blur support depends on the device and current operating-system state; a requested blur is not a universal rendering guarantee. See Android's [window-blur guidance](https://source.android.com/docs/core/display/window-blurs).

The obscured area no longer passes taps through to underlying apps. Back, Continue, Snooze, and Turn off remain available, and closing the popup removes its backdrop and blur-availability listener. The effect uses Android's window compositor, without screen capture, MediaProjection, or new permissions.

Task order, completion, listener recovery, wallpaper rendering, and saved data retain their existing behavior. Install as a same-key update to retain data. See [verification](VALIDATION-0.4.3.md) for executed checks and exact artifact identity. This remains a development preview.
