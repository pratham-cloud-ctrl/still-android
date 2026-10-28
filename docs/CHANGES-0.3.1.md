# Still 0.3.1 — interface polish

The black, white, and neutral-gray design remains consistent across the app, wallpapers, and unlock check-in.

- Navigation now has a selected-tab pill in addition to label contrast.
- Settings switches respond across the full row, with a single accessibility action. Wallpaper destinations and canvas themes use grouped selection controls.
- Task and wallpaper sheets have explicit Cancel controls. Completed tasks announce Reopen; pending tasks announce Complete.
- Completed/empty lists have more useful messages, due dates are easier to read, and disabled reorder controls look inactive.
- Bold Focus Studio sections start at 01. Icons use the app's drawn shapes consistently.
- The privacy dialog can scroll on smaller screens. The native popup exposes a pane title, heading, descriptive controls, and safe insets, and refreshes date-dependent captions when updated on a new day.
- The standalone repository includes portable build instructions, pinned GitHub Actions, contributing guidance, and excludes local diagnostics and credentials.

This update preserves the task/backup format, wallpaper renderer, sync ownership checks, and unlock listener policy. Install with the same signing key to preserve data. Re-enable check-ins if Android stops the listener during an update.

See [verification](VALIDATION-0.3.1.md) and [release gates](RELEASE.md). This remains a development preview.
