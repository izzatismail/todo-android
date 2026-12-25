# Architecture — TODO-AND

Describes what was built. Decisions and reasons are in [IMPLEMENTATION-PLAN.md](IMPLEMENTATION-PLAN.md) (section 4) and [ADR-001](decisions/ADR-001-datastore-json.md). Task: TASK-003.

## Shape

One module, one screen, no dependency-injection framework.

```
MainActivity -> TodoScreen -> TodoViewModel (one per screen)
                                    |
                                TodoStore (one per process) -> TodoRepository (interface)
                                                                    |
                                     DataStoreTodoRepository -> todos.json (no-backup directory)
```

Sources are under `app/src/main/java/` in the app's package.

| File | Responsibility |
|---|---|
| `data/TodoItem.kt` | Item and the stored document with a format version |
| `data/TodoSerializer.kt` | JSON read and write; tells corrupted content apart from read errors |
| `data/TodoRepository.kt` | `load()` and `save()`, including recovery after a failed read |
| `data/TodoStore.kt` | The one list of the process: state, notices, load and save ordering |
| `ui/TodoViewModel.kt` | A screen's view of the store; validates new text |
| `ui/TodoScreen.kt` | Compose screen; no business rules |
| `ui/theme/` | Fixed palette and type sizes from DESIGN |
| `TodoApplication.kt` | Owns the single store |

## Load and save behaviour

- The store's list is the source of truth after loading, and all screens share it (APR-016, amending plan section 4 rule 1). Changes made before the load finishes are queued.
- One save runs at a time and writes the latest list. The store's scope lives as long as the process, so closing a screen does not cancel a save.
- Each row has an in-memory key that never changes and is not stored.
- A file in a newer format version (APR-016): empty list, load notice, never written over; saves fail and show the save notice.
- Corrupted content (invalid JSON or UTF-8, wrong shape or extra fields, duplicate ids, a missing version, a version that is not a whole number, or a whole-number version below 1): empty list and load notice. The file is replaced by the next save.
- Version rule: any change to the stored format must raise the whole-number version. Only a whole-number version above the current one (1) is protected from overwrite, as a newer format. Any other version is corrupted, so a version 1 file with extra fields is corrupted, not protected.
- Read error: empty list and load notice. The next save reads again; stored items are kept and placed first, and this session's items get new ids. If the read still fails, nothing is written.
- Reopening a screen does not retry a failed read: the store loads once per process. The next change (its save reads again) or a process restart loads again.
- Write failure: save notice, and the list stays in memory. Both notices clear on the next successful save.

## Security and privacy

- No INTERNET permission (`scripts/check-no-internet.sh` checks a built APK).
- Backup is off, the backup and device-transfer rules exclude everything, and the file is in the no-backup directory, so the list does not move to a new phone.
- Item text is never logged and is shown only as plain text.
- Exported components in the merged debug manifest: `MainActivity` (launcher), the Compose preview and test activities (debug builds only), and the profile installer receiver (requires the DUMP permission).

## Build and check

Set `ANDROID_HOME` to the Android SDK and `JAVA_HOME` to a JDK 21 in the environment.

```bash
./gradlew --no-daemon spotlessCheck :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
scripts/check-no-internet.sh app/build/outputs/apk/debug/app-debug.apk
./gradlew --no-daemon :app:connectedDebugAndroidTest   # needs a running emulator
```

**Warning:** `connectedDebugAndroidTest` uninstalls the app from the emulator or device when it finishes, which deletes the app's stored list (checked on the API 37 emulator, 2026-12-25). Do not run it on a device that holds a list you want to keep. During the run, one test also adds and removes an item in the app's real storage.

## Not covered

Release build and signing, CI, and any API level below 37 are untested.

## Resolved libraries and size

Third party under NFR-5, all listed in plan section 3.4: `okio` and `okio-jvm`, `jspecify`, guava `listenablefuture`, `org.jetbrains:annotations`. Everything else is AndroidX or Compose (`androidx.*`) or JetBrains Kotlin (`org.jetbrains.kotlin`, `org.jetbrains.kotlinx`).

Debug APK size: 31,419,158 bytes (30 MiB), unshrunk. The release build has not been made.

`releaseRuntimeClasspath` (111 entries, version constraints left out):

```
androidx.activity:activity:1.13.1
androidx.activity:activity-compose:1.13.1
androidx.activity:activity-ktx:1.13.1
androidx.annotation:annotation:1.10.0
androidx.annotation:annotation-experimental:1.4.1
androidx.annotation:annotation-jvm:1.10.0
androidx.arch.core:core-common:2.2.0
androidx.arch.core:core-runtime:2.2.0
androidx.autofill:autofill:1.0.0
androidx.collection:collection:1.6.0
androidx.collection:collection-jvm:1.6.0
androidx.collection:collection-ktx:1.6.0
androidx.compose:compose-bom:2026.09.00
androidx.compose.animation:animation:1.12.1
androidx.compose.animation:animation-android:1.12.1
androidx.compose.animation:animation-core:1.12.1
androidx.compose.animation:animation-core-android:1.12.1
androidx.compose.foundation:foundation:1.12.1
androidx.compose.foundation:foundation-android:1.12.1
androidx.compose.foundation:foundation-layout:1.12.1
androidx.compose.foundation:foundation-layout-android:1.12.1
androidx.compose.material:material-ripple:1.12.1
androidx.compose.material:material-ripple-android:1.12.1
androidx.compose.material3:material3:1.4.0
androidx.compose.material3:material3-android:1.4.0
androidx.compose.runtime:runtime:1.12.1
androidx.compose.runtime:runtime-android:1.12.1
androidx.compose.runtime:runtime-annotation:1.12.1
androidx.compose.runtime:runtime-annotation-android:1.12.1
androidx.compose.runtime:runtime-retain:1.12.1
androidx.compose.runtime:runtime-retain-android:1.12.1
androidx.compose.runtime:runtime-saveable:1.12.1
androidx.compose.runtime:runtime-saveable-android:1.12.1
androidx.compose.ui:ui:1.12.1
androidx.compose.ui:ui-android:1.12.1
androidx.compose.ui:ui-geometry:1.12.1
androidx.compose.ui:ui-geometry-android:1.12.1
androidx.compose.ui:ui-graphics:1.12.1
androidx.compose.ui:ui-graphics-android:1.12.1
androidx.compose.ui:ui-text:1.12.1
androidx.compose.ui:ui-text-android:1.12.1
androidx.compose.ui:ui-tooling-preview:1.12.1
androidx.compose.ui:ui-tooling-preview-android:1.12.1
androidx.compose.ui:ui-unit:1.12.1
androidx.compose.ui:ui-unit-android:1.12.1
androidx.compose.ui:ui-util:1.12.1
androidx.compose.ui:ui-util-android:1.12.1
androidx.concurrent:concurrent-futures:1.1.0
androidx.core:core:1.18.0
androidx.core:core-ktx:1.18.0
androidx.core:core-viewtree:1.0.0
androidx.customview:customview-poolingcontainer:1.0.0
androidx.datastore:datastore:1.3.0
androidx.datastore:datastore-android:1.3.0
androidx.datastore:datastore-core:1.3.0
androidx.datastore:datastore-core-android:1.3.0
androidx.datastore:datastore-core-okio:1.3.0
androidx.datastore:datastore-core-okio-jvm:1.3.0
androidx.emoji2:emoji2:1.4.0
androidx.graphics:graphics-path:1.0.1
androidx.interpolator:interpolator:1.0.0
androidx.lifecycle:lifecycle-common:2.11.1
androidx.lifecycle:lifecycle-common-java8:2.11.1
androidx.lifecycle:lifecycle-common-jvm:2.11.1
androidx.lifecycle:lifecycle-livedata-core:2.11.1
androidx.lifecycle:lifecycle-process:2.11.1
androidx.lifecycle:lifecycle-runtime:2.11.1
androidx.lifecycle:lifecycle-runtime-android:2.11.1
androidx.lifecycle:lifecycle-runtime-compose:2.11.1
androidx.lifecycle:lifecycle-runtime-compose-android:2.11.1
androidx.lifecycle:lifecycle-runtime-ktx:2.11.1
androidx.lifecycle:lifecycle-runtime-ktx-android:2.11.1
androidx.lifecycle:lifecycle-viewmodel:2.11.1
androidx.lifecycle:lifecycle-viewmodel-android:2.11.1
androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1
androidx.lifecycle:lifecycle-viewmodel-compose-android:2.11.1
androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.1
androidx.lifecycle:lifecycle-viewmodel-savedstate:2.11.1
androidx.lifecycle:lifecycle-viewmodel-savedstate-android:2.11.1
androidx.navigationevent:navigationevent:1.0.0
androidx.navigationevent:navigationevent-android:1.0.0
androidx.navigationevent:navigationevent-compose:1.0.0
androidx.navigationevent:navigationevent-compose-android:1.0.0
androidx.profileinstaller:profileinstaller:1.4.0
androidx.savedstate:savedstate:1.4.0
androidx.savedstate:savedstate-android:1.4.0
androidx.savedstate:savedstate-compose:1.4.0
androidx.savedstate:savedstate-compose-android:1.4.0
androidx.savedstate:savedstate-ktx:1.4.0
androidx.startup:startup-runtime:1.1.1
androidx.tracing:tracing:2.0.1
androidx.tracing:tracing-android:2.0.1
androidx.versionedparcelable:versionedparcelable:1.1.1
androidx.window:window:1.5.0
androidx.window:window-core:1.5.0
androidx.window:window-core-android:1.5.0
com.google.guava:listenablefuture:1.0
com.squareup.okio:okio:3.17.0
com.squareup.okio:okio-jvm:3.17.0
org.jetbrains:annotations:23.0.0
org.jetbrains.kotlin:kotlin-stdlib:2.5.0
org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0
org.jetbrains.kotlinx:kotlinx-coroutines-bom:1.11.0
org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0
org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.11.0
org.jetbrains.kotlinx:kotlinx-serialization-bom:1.13.0
org.jetbrains.kotlinx:kotlinx-serialization-core:1.13.0
org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.13.0
org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0
org.jetbrains.kotlinx:kotlinx-serialization-json-jvm:1.13.0
org.jspecify:jspecify:1.0.0
```

Added in debug builds only (5):

```
androidx.compose.ui:ui-test-manifest:1.12.1
androidx.compose.ui:ui-tooling-android:1.12.1
androidx.compose.ui:ui-tooling-data-android:1.12.1
androidx.compose.ui:ui-tooling-data:1.12.1
androidx.compose.ui:ui-tooling:1.12.1
```

## Approved documents: current versions

APR-015 approved these by hash. Both have changed since:

| Document | SHA-256 now | Changed since approval |
|---|---|---|
| `IMPLEMENTATION-PLAN.md` | `99506f0f3387fdfa52616152f30c5c26c2b2d9b27604e0231b6126948e61eb9e` | status lines marking it approved (step 1); the APR-016 amendments to sections 3.2, 3.4 and 4; the section 3.4 row reference ("the last four") |
| `decisions/ADR-001-datastore-json.md` | `c220156a0d3b95f2c7601a282df2a9375651923c22e28e219549a366043f62cf` | status line marking it approved (step 1); the APR-016 format-version rule in Decision |
