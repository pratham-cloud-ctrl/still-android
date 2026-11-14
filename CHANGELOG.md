# Changelog

Still is currently a development preview. Each verification record applies to its exact build; earlier results do not establish later builds' device behavior.

## 0.6.0 — Faster daily workflows

- Inline task capture with explicit date shortcuts and keyboard submission.
- Local title/note search and grouped completed work.
- Quick moves between Today and This week, plus a shorter progress header.

[Details](docs/CHANGES-0.6.0.md) · [Reference review](docs/DESIGN-REVIEW-0.6.0.md) · [Verification](docs/VALIDATION-0.6.0.md)

## 0.5.0 — Today and this week

- Added independent Today and This week lists, top-level selectors, and task-editor membership choice. Existing tasks remain in Today.
- Added Single list, Today + Week top/bottom, and native live Swipe pages wallpaper layouts.
- Adjacent Home pages alternate lists when the launcher supplies usable offsets; otherwise both lists use the top/bottom fallback. Swipe pages PNG export uses the same static fallback.
- Kept unlock check-ins scoped to Today tasks and extended JSON v1 backups to preserve list membership and layout choice.

[Details](docs/CHANGES-0.5.0.md) · [Verification](docs/VALIDATION-0.5.0.md)

## 0.4.3 — Focused popup backdrop

- Strong native blur and dimming behind the sharp 40% unlock panel and its preview.
- Stronger dim fallback when native blur is unavailable, including live availability changes.
- Modal background taps and backdrop/listener cleanup on dismissal.

[Details](docs/CHANGES-0.4.3.md) · [Verification](docs/VALIDATION-0.4.3.md) · [Download](https://github.com/pratham-cloud-ctrl/still-android/releases/tag/v0.4.3)

## 0.4.2 — Larger unlock panel

- Increased the fixed bottom panel from 30% to 40% of usable height.
- Aligned preview sizing with native overlay window metrics.

[Details](docs/CHANGES-0.4.2.md) · [Verification](docs/VALIDATION-0.4.2.md)

## 0.4.1 — Consistent task colors

- Removed the inverted first-task highlight from Your day and the check-in panel/preview.
- Retained priority ordering, typography, and completion state.

[Details](docs/CHANGES-0.4.1.md) · [Verification](docs/VALIDATION-0.4.1.md)

## 0.4.0 — Compact check-ins and recovery

- Introduced the bottom 30% panel, with scrolling and reachable actions.
- Added bounded unlock retries and recovery of a previously enabled listener when opening Still.

[Details](docs/CHANGES-0.4.0.md) · [Verification](docs/VALIDATION-0.4.0.md)

## 0.3.1 — Interface polish

- Improved selected navigation, grouped controls, sheets, completion labels, and empty states.
- Added portable repository/build guidance and pinned CI actions.

[Details](docs/CHANGES-0.3.1.md) · [Verification](docs/VALIDATION-0.3.1.md)

## 0.3.0 — Monochrome

- Moved the interface, wallpaper styles, and check-ins to black, white, and neutral gray.
- Added grayscale photo output while preserving source photos and saved palette compatibility.

[Details](docs/CHANGES-0.3.0.md) · [Verification](docs/VALIDATION-0.3.0.md)

## 0.2.0 — Attention-first features

- Added the dark task screen, Bold Focus wallpaper, and optional interactive unlock check-ins.
- Added task completion, Continue, Snooze, and Turn off to check-ins.

[Details](docs/CHANGES-0.2.0.md) · [Verification](docs/VALIDATION-0.2.0.md)

## 0.1.0 — Wallpaper foundations

- Initial task list, Editorial wallpaper creation, wallpaper setting/export, ownership-aware sync, and portable backups.

[Verification](docs/VALIDATION.md)
