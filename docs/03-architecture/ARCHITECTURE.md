# Architecture — TODO-AND

Describes what was built. Decisions and reasons are in [IMPLEMENTATION-PLAN.md](IMPLEMENTATION-PLAN.md) (section 4) and [ADR-001](decisions/ADR-001-datastore-json.md). Task: TASK-003.

## Shape

One module, one screen, no dependency-injection framework.

```
MainActivity -> TodoScreen -> TodoViewModel -> TodoRepository (interface)
                                                    |
                             DataStoreTodoRepository -> todos.json (no-backup directory)
```

Sources are under `app/src/main/java/` in the app's package.

| File | Responsibility |
|---|---|
| `data/TodoItem.kt` | Item and the stored document with a format version |
| `data/TodoSerializer.kt` | JSON read and write; tells corrupted content apart from read errors |
| `data/TodoRepository.kt` | `load()` and `save()`, including recovery after a failed read |
| `ui/TodoViewModel.kt` | List state, validation, notices, save ordering |
| `ui/TodoScreen.kt` | Compose screen; no business rules |
| `ui/theme/` | Fixed palette and type sizes from DESIGN |
| `TodoApplication.kt` | The single repository and the application coroutine scope |

## Load and save behaviour

- The ViewModel's list is the source of truth after loading. Changes made before the load finishes are queued.
- One save runs at a time and writes the latest list. Saves use the application scope, so closing the screen does not cancel them.
- Corrupted content (invalid JSON or UTF-8, wrong shape, unknown version, duplicate ids): empty list and load notice. The file is replaced by the next save.
- Read error: empty list and load notice. The next save reads again; stored items are kept and placed first, and this session's items get new ids. If the read still fails, nothing is written.
- Write failure: save notice, and the list stays in memory. Both notices clear on the next successful save.

## Security and privacy

- No INTERNET permission (`scripts/check-no-internet.sh` checks a built APK).
- Backup is off and the file is in the no-backup directory, so the list does not move to a new phone.
- Item text is never logged and is shown only as plain text.
- Exported components in the merged debug manifest: `MainActivity` (launcher), the Compose preview and test activities (debug builds only), and the profile installer receiver (requires the DUMP permission).

## Build and check

Set `ANDROID_HOME` to the Android SDK and `JAVA_HOME` to a JDK 21 in the environment.

```bash
./gradlew --no-daemon spotlessCheck :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
scripts/check-no-internet.sh app/build/outputs/apk/debug/app-debug.apk
./gradlew --no-daemon :app:connectedDebugAndroidTest   # needs a running emulator
```

`connectedDebugAndroidTest` adds and removes one item in the app's real storage.

## Not covered

Release build and signing, CI, and any API level below 37 are untested.
