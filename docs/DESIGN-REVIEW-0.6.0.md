# Still 0.6.0 product review

Reviewed 13 November 2026 using official product/help pages and developer-maintained Google Play listings. This is a focused feature comparison, not a claim of market rank, a hands-on competitor benchmark, or a performance measurement.

## References and decisions

| Reference | Published behavior | Improvement in Still |
| --- | --- | --- |
| [Todoist Quick Add](https://www.todoist.com/help/todoist/features/use-task-quick-add-in-todoist-va4Lhpzz) | Fast task capture with task attributes and natural-language dates | Inline capture in the selected plan, keyboard submission, and explicit No date / Today / Tomorrow shortcuts. Still does not claim natural-language parsing. |
| [TickTick features](https://ticktick.com/features) and [product changelog](https://www.ticktick.com/public/changelog/en.html) | Quick capture, search/filter controls, and completed-task visibility options | Local word search across title/private note, a separate completed section, and a shorter progress header. |
| [TickTick Suggested Tasks](https://help.ticktick.com/articles/7401564165023727616) | Add existing work to Today without copying or opening its full editor | Do today / To week actions move the same task ID between Still's independent plans. |
| [Wallpaper Todo](https://play.google.com/store/apps/details?id=com.wallpapertodo.wallpaper_todo) | Task rendering, customization, preview, and Home/Lock/PNG workflows | Retain Still's existing shared renderer, preview/export, and Home/Lock destination choice. Keep task operations close to the list. |
| [Memo Screen](https://play.google.com/store/apps/details?id=com.memoscreen) | Auto-updating wallpaper, progress, and list filters | Retain ownership-aware static sync and live wallpaper, with a clearer on-screen completion indicator. |

The direct wallpaper category has small and varied products; the inspected sources do not establish a single industry leader. Todoist and TickTick serve as broader task-workflow references, while the wallpaper apps inform the use case. No competitor assets or source code were copied.

## Scope and behavior

- The app, task cards, and controls stay black, white, and gray. The first task retains the same dark fill as the rest.
- Capture stays in the selected plan. Date shortcuts set a due date; they do not move the task between Today and This week. Saved text clears only after a successful write; failure keeps the draft for retry.
- Search is local, case-insensitive, and requires every word to match the title or note. It stays within the selected plan and current filter, includes matching completed tasks, and never changes task data or wallpaper output.
- Completed tasks are grouped separately. They are initially collapsed while matching pending tasks exist; searching or an all-complete result shows them for reopening. There is no automatic deletion.
- Plan moves resolve the task by ID against current saved state, preserving notes, due date, focus, completion, and order. A move does not switch the user's selected plan.
- Home wallpaper layouts, live swipe behavior, and Today-only unlock check-ins retain their established scope. Calendar integration, accounts, recurrence, timed reminders, and synchronization services are outside this update.

See [verification](VALIDATION-0.6.0.md) for checks performed on this exact build.
