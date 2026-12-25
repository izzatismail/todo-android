# Test results — TODO-AND first release

Task: TASK-003 · Date: 2026-12-24 · Updated after APR-017 and APR-018 (latest section: `1ecae6a`) · Debug build · Emulator: API 37 phone image, run headless (screen checked through screenshots and the accessibility tree).

## Automated

| Set | Result |
|---|---|
| Format check (Spotless, ktlint) | pass |
| Android Lint | pass with 4 warnings: newer Gradle and Compose BOM available, a redundant activity label, a plurals suggestion for the counter |
| JVM tests: repository on a real DataStore (23), ViewModel and store (15), two screens with the real repository (1), palette (2) | 41 pass |
| Emulator tests: screen (12), activity recreation (1) | 13 pass |
| INTERNET permission check | pass |

The repository tests confirm the assumption in ADR-001 that DataStore reads again after a failed read.

## Acceptance criteria

| AC | Result | Evidence |
|---|---|---|
| AC-1 add and persist | pass | JVM, UI, manual: force-stop and device reboot |
| AC-2 toggle | pass | JVM, UI, manual: relaunch |
| AC-3 delete | pass | JVM, UI, manual: relaunch |
| AC-4 blank input | pass | JVM, UI, manual |
| AC-5 literal text | pass | JVM, UI, manual |
| AC-6 corrupted data | pass | JVM, UI (notice), manual: file unchanged until the first add |
| AC-7 unit tests and lint | **partly**: local pass; CI not run | CI has not been proposed or approved |
| AC-8 debug build on emulator | **partly**: TalkBack not run | manual checklist below |
| AC-9 no INTERNET | pass | script on the built APK |
| AC-10 rotation | pass | UI, manual |

## Manual checklist

| Item | Result |
|---|---|
| Install and first launch, empty state, no counter | pass |
| Read error (file made unreadable): notice, then the stored item is kept on the next add | pass |
| Save failure (directory made read-only): notice, then cleared by the next save | pass |
| Light and dark theme follow the system | pass |
| 200% font, portrait, light and dark: no clipping in the app | pass |
| "Remove animations" (animation scales 0) | pass |
| On-screen keyboard, portrait: input visible | pass |
| On-screen keyboard, landscape: input visible | pass after a fix; also with one notice. The list is hidden behind the keyboard. |
| Landscape and 800dp width: one centred column of at most 480dp | pass |
| 200-character item wraps; typing stops at 200 | pass |
| Hardware keyboard: order input, Add, each row's checkbox and delete; focus visible | pass |
| Backup flag absent on the installed package | pass |
| TalkBack speech and gestures | **not run**: headless emulator, no audio. Labels, roles and actions are covered by UI tests only. |
| No white flash at dark start | **not run**: needs someone watching the launch |
| Pasting more than 200 characters from the clipboard | **not run** by hand; the UI test inserts 201 characters at once and they are refused |
| Landscape with keyboard at 200% font | pass: title and input fully visible |
| Landscape with keyboard, both notices, at 100% and 200% font | pass after a fix: input fully visible; the title and the older notice are scrolled above and the list is hidden until the keyboard closes |
| Two instances of the screen: add in the first, add in a second, close the second, add in the first | pass: all three items stored and shown |
| Release build; API 29 to 36 | **not run**: out of scope, and only an API 37 image exists |

## Found and fixed during testing

- The delete control was 40dp high; it is now 48dp.
- In landscape with the keyboard open the input text was cut off; vertical spacing is now reduced on very short screens, and with the keyboard open the input row is laid out first.
- Code review: two screens each held their own list, so one could overwrite the other's saved items. There is now one list per process.

## Manual rerun before APR-017

2026-12-24, debug APK built clean from `e4e1ed9` (app code unchanged since `d63a2d2`), same emulator. All passed.

| Check | Result |
|---|---|
| First launch: empty state, no counter | pass |
| Add, toggle, un-toggle, delete, each followed by force-stop and relaunch | pass |
| Device reboot | pass: list shown as before, file unchanged |
| Corrupted file | pass: load notice, file unchanged across a relaunch until the first add replaced it |
| Newer-version file (version 2, another shape) | pass: load notice, save notice after a change, file bytes identical after add, toggle, delete, add and relaunch; the session's items are gone after relaunch, as expected |
| Real read failure (file made unreadable) | pass: load notice, stored item kept and merged on the next add, still there after relaunch |
| Real write failure (directory made read-only) | pass: save notice, file unchanged; cleared by the next save, all items stored |
| Rotation to landscape and back | pass: list and typed text unchanged |

## After APR-017 (short-screen add) and the backup and test-data tests

The automated table above describes the code before this change. As first committed (`7b490d0` to `009773c`), before the emulator was free; the two "not run" rows were run later, see the APR-018 section:

| Set | Result |
|---|---|
| Format check, lint (same 4 warnings), debug build, instrumented test build | pass |
| JVM tests (42, including the new manifest backup test) | pass; the backup test was checked to fail with `allowBackup="true"` |
| Emulator tests (16: the 13 above, 2 for the short-screen add, 1 for the installed backup flag) | **not run**: an emulator opened from Android Studio was in use and was left alone |
| Short-screen add on the emulator (keyboard closes, new item shown) | **not run**, same reason |

## When the other manual rows were run

- The landscape keyboard rows for 200% font and both notices: on the code committed as `d63a2d2`.
- The two-instance row: on `9b7e60d`, before the last layout change.
- The remaining rows (themes, 200% font in portrait, animations off, keyboard in portrait, wide layout, long item, hardware keyboard, backup flag): before the review fixes, and not repeated.
- The automated sets in the first table: on the code of `d63a2d2`. The latest run is in the next section.

## After APR-018 (scroll to a new item), on `1ecae6a`

Same emulator. Full command set from clean, then the JVM tests again with the build cache off.

| Set | Result |
|---|---|
| Format check, lint (same 4 warnings), debug build | pass |
| JVM tests | 42 pass |
| Emulator tests: screen (14, two of them on a 50-item list), short screen (2), activity recreation (1), installed backup flag (1) | 18 pass |
| INTERNET permission check | pass |

| Check by hand, list of 50 items | Result |
|---|---|
| Portrait, keyboard open: add by button, then by the keyboard's done key | pass: new item visible, keyboard stays open |
| Landscape, keyboard open: add (APR-017, option A) | pass: keyboard closes, new item visible above the counter |
| Landscape, keyboard open: add with an empty input | pass: keyboard stays open |
| Portrait: add with the keyboard closed and the input not focused, so the keyboard opens after the add | pass after a fix (run on the same source before the commit) |
| Add, toggle, delete on an empty install, each followed by force-stop and relaunch | pass |

Found and fixed: with the input not focused, the keyboard opened after the list had scrolled and covered the new item. The list now follows the new item for one second after an add, while the keyboard opens. No automated test covers this case. Toggle and delete end the following at once.

## After APR-019 (short screens: add with the keyboard closed, and delete), on `a6eb3a7`

2026-12-25, same emulator. Full command set from clean with the build cache off.

| Set | Result |
|---|---|
| Format check, lint (same 4 warnings), debug build | pass |
| JVM tests | 42 pass |
| Emulator tests: screen (14), short screen (6), activity recreation (1), installed backup flag (1) | 22 pass |
| The new tests for the late keyboard, delete on a short screen and drag, run against the previous screen code | all 3 fail, as they should |
| INTERNET permission check | pass |

| Check by hand, list of 50 items | Result |
|---|---|
| Before the fix (`78284ad`): landscape, keyboard closed, input not focused, Add | problem confirmed: the keyboard opened and hid the list with the new item |
| Same case after the fix, then an add with the keyboard open, then an add with the input focused and the keyboard closed | pass: keyboard closed, all three items visible; tapping the input still opens the keyboard |
| Landscape, keyboard closed: delete | pass: keyboard stays closed, list visible |
| Portrait, keyboard closed: delete | pass: input focused and keyboard opens, as before |
| Portrait: add with the input not focused | pass: new item visible above the keyboard |

Also fixed: dragging the list now stops it from following a new item, and the follow uses the list as it is at the time of scrolling. No test covers the second point.

"Short screen" for delete means less than 480dp of height without the keyboard. The connected tests uninstall the app afterwards (checked on this run), which deletes its stored list.
