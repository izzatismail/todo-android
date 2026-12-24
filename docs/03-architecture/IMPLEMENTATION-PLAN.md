# Implementation Plan: TODO-AND first release

Status: **APPROVED v2** by the user on 2026-12-24 (APR-015) · Task: TASK-003 · Date: 2026-12-24
Approval decisions: both NFR-5 readings in 3.4 accepted; minSdk 29; backup off; visible name "To-do"; package name kept (option A, a recorded exception to the username rule in `SECURITY-POLICY`).
**Amended after approval (APR-016, 2026-12-24):** section 3.2 (coroutines declared), section 3.4 (coroutines accepted) and section 4 (one shared list per process; newer file formats). The rest is as approved.
Basis: PRD v1 (APR-009), DESIGN v1 and USER-FLOWS v1 (APR-010), and the user's starter project (chosen as the build base).
Labels: **[V]** verified this session · **[P]** proposed · **[I]** inferred · **[U]** unknown. `R#` = row in `RESEARCH-LOG.md`.

**Changes from v1:** storage choice, dependency set and versions are **unchanged**. New in v2: libraries that arrive indirectly are disclosed, a temporary read failure no longer overwrites the stored list, the approval record is complete, and the commit steps are corrected.

No Gradle command has been run for this plan. "Compatible" below means compatible according to official documents. Whether this exact set resolves, compiles and runs is **[U]** until step 3.

## 1. Must fix before the first Gradle command

| # | Finding in the starter | Consequence | Change [P] |
|---|---|---|---|
| 1 | `gradle/gradle-daemon-jvm.properties` asks for JDK 25, with foojay download URLs. The only registered JDK is Temurin 21. [V] | These criteria override `JAVA_HOME`. With no local match, Gradle downloads a JDK (R6, R7). A command-line build would probably do so here [I]. | Reduce the file to `toolchainVersion=21` and remove all `toolchainUrl.*` lines. Set `org.gradle.java.installations.auto-download=false`. |
| 2 | The `foojay-resolver-convention` 1.0.0 settings plugin is applied. [V] | It exists only to locate JDK downloads. | Remove it. This is one fewer plugin to trust. |
| 3 | SDK licences are accepted, so Gradle may download missing SDK packages by itself (R8). [V] | An SDK install could happen without the user running it (Tier 3). | Set `android.builder.sdkDownload=false`. |
| 4 | The wrapper jar does not match its declared Gradle 9.6.0. [V] | The jar is **genuine**: its SHA-256 `76805e32…5493f3` is the official one for Gradle 9.0.0 and 9.1.0. A newer Gradle may run with an older jar (R5). | Regenerate it in step 3. The new jar must hash to the official 9.6.0 value `497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7`; otherwise stop. |

`distributionSha256Sum` is already set and equals the official 9.6.0 value [V]. Gradle checks it only when downloading (R5), so it does not re-check the copy already cached on this Mac.

## 2. Versions

### 2.1 Platform and build tools

| Item | Starter | Plan [P] | Why |
|---|---|---|---|
| Gradle | 9.6.0 | 9.6.0 | Minimum and default for AGP 9.5 (R1, R2) [V] |
| AGP | 9.5.3 | 9.5.3 | Newest stable; supports API 37; needs build-tools 36.0.0 and JDK 17+ (R2) [V]. Studio 2026.2 supports AGP 9.5 from patch 2026.2.2 (R1); the installed patch number is [U]. |
| Gradle JDK | 25 | 21 | Installed; Gradle 9.6.0 accepts 17 to 26 (R7) [V] |
| Kotlin | 2.2.10 | **2.5.0** | See 2.2 |
| compileSdk / targetSdk | 37 / 37 | 37 / 37 | Platform 37.0 is installed [V] |
| minSdk | 29 | **29** | See 2.3 |
| Java bytecode level | 11 | 11 | Keep; Kotlin follows it by default (R4) [V] |

### 2.2 Two version choices that need care

**Compose: BOM 2026.09.00, not the newest.** Compose 1.13 requires compileSdk 37.1 (R9) [V, page summary], and only 37.0 is installed. The newest BOM (2026.12.00) contains Compose 1.13.1, so it would need an SDK install. BOM 2026.09.00 contains `ui`, `foundation`, `runtime` and `ui-test-junit4` 1.12.1 and `material3` 1.4.0 (verified by the Opus reviewer, R10). Compose 1.12 needs compileSdk 37 and AGP 9.2+, both met [V]. The starter's BOM 2026.02.01 (Compose 1.10.4) also works but is older.

**Kotlin: 2.5.0.** No Kotlin release officially covers AGP 9.5 yet (R3) [V]:

| Kotlin | Tested up to Gradle | Tested up to AGP |
|---|---|---|
| 2.5.0 | 9.8.1 | 9.4.1 |
| 2.4.21 | 9.7.0 | 9.3.1 |
| 2.2.10 (starter) | 8.14 | 8.10.0 |

Kotlin documents that newer AGP versions may be used, with possible warnings. 2.5.0 is the closest fit, and Android's own AGP page pairs it with AGP 9.5.0 (R1). It is only three weeks old. 2.2.10 is the version AGP 9.5 bundles (R4), so it is the fallback.

### 2.3 minSdk: keep 29

- The PRD requires the theme to follow the system setting (NFR-2). Android offers a system dark theme only from Android 10, API 29 (R11) [V]. On API 26 to 28 that requirement would have little meaning.
- 29 is the value in the user's own starter, and it is above the AndroidX default of 24 (R12) [V].
- Cost: phones on Android 8 and 9 are excluded. Their exact share is [U]: the official dashboard's version chart could not be read.
- The PRD says 26 as a proposal, so this changes an approved document and needs the user's yes. If approved, the PRD is updated in step 1.
- Only an API 37 emulator exists, so behaviour on API 29 will not be tested in this release.

## 3. Dependencies (one Tier 2 approval)

Every item is free, needs no account and has no paid tier in use. **Size: not measured** for any item; the debug APK size is recorded in step 7. Licences and activity: R13.

### 3.1 Plugins (build only, not shipped in the app)

| Plugin | Version | Status | Reason | Alternative | Licence | Maintenance |
|---|---|---|---|---|---|---|
| `com.android.application` | 9.5.3 | starter | Builds Android apps | none practical | Apache-2.0 (from memory, unverified) | Google; newest stable |
| `org.jetbrains.kotlin.plugin.compose` | 2.5.0 | starter, was 2.2.10 | Required by Compose | 2.2.10 (fallback) | Apache-2.0 (from memory, unverified) | JetBrains; 2026-12-02 |
| `org.jetbrains.kotlin.plugin.serialization` | 2.5.0 | **new** | Generates the JSON code | `org.json`, see ADR-001 | as above | as above |
| `com.diffplug.spotless` | 8.12.0 | **new** | Format check | `ktlint-gradle` 15.0.1 (its page does not mention AGP 9's built-in Kotlin); Android Lint only | Apache-2.0 | active; 2026-11-21 |
| ktlint, run by Spotless | 1.8.0 | **new** | Kotlin style rules | ktfmt | MIT | active; Dec 2025 release |
| `foojay-resolver-convention` | 1.0.0 | **removed** | Only finds JDK downloads | n/a | n/a | n/a |

### 3.2 Libraries in the app

| Library | Version | Status | Reason | Alternative | Licence | Maintenance |
|---|---|---|---|---|---|---|
| `androidx.compose:compose-bom` with `ui`, `ui-graphics`, `ui-tooling-preview`, `foundation`, `material3` | 2026.09.00 | starter, was 2026.02.01; `foundation` newly declared | Approved UI toolkit | starter BOM | Apache-2.0 | Google; Sept 2026 |
| `androidx.activity:activity-compose` | 1.13.1 | starter, was 1.8.0 | Hosts Compose in the activity | 1.13.0 (fallback) | Apache-2.0 | 2026-12-18 |
| `androidx.lifecycle:lifecycle-runtime-compose` and `lifecycle-viewmodel-compose` | 2.11.1 | **new**, replace `lifecycle-runtime-ktx` 2.6.1 | Connect the ViewModel to Compose (MVVM) | hand-written glue | Apache-2.0 | 2026-11-18 |
| `androidx.datastore:datastore` | 1.3.0 | **new** | On-device storage | platform-only, Room; see ADR-001 | Apache-2.0 | 2026-10-21 |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.13.0 | **new** | JSON for DataStore | `org.json`, see ADR-001 | Apache-2.0 | JetBrains; 2026-11-11 |
| `androidx.core:core-ktx` | 1.20.0 | **removed** as a direct dependency | The planned code does not call it. `androidx.core` still arrives indirectly, at a version Gradle picks. | keep it | n/a | n/a |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.11.0 | **new (APR-016)** | Main-thread dispatcher; declared so that the app and the tests resolve one coroutines version | leave it indirect, at 1.9.0 | Apache-2.0 | JetBrains |

### 3.3 Libraries for tests and debug only

| Library | Version | Status | Reason | Alternative | Licence | Maintenance |
|---|---|---|---|---|---|---|
| `junit:junit` | 4.13.2 | starter | Test runner | JUnit 5 (extra setup) | EPL-1.0 | stable, few releases |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 | **new** | Controls timing in ViewModel tests | real delays (unreliable) | Apache-2.0 | JetBrains; newest stable |
| `androidx.test.ext:junit`, `androidx.test.espresso:espresso-core` | 1.3.0, 3.7.0 | starter | Run tests on the emulator | manual testing only | Apache-2.0 | Google; newest stable |
| Compose `ui-test-junit4`, `ui-test-manifest`, `ui-tooling` | from BOM | starter | UI tests and previews | manual testing only | Apache-2.0 | Google |

### 3.4 Libraries that arrive indirectly, and NFR-5

NFR-5 says "no third-party runtime libraries beyond Kotlin, AndroidX/Jetpack and Compose". These are not published by those projects:

| Library | Brought in by | Evidence |
|---|---|---|
| `com.squareup.okio:okio` 3.17.0 (Apache-2.0; I/O library started at Square, repository now under another account, R18) | DataStore | Opus review finding; not re-checked by me |
| `org.jspecify:jspecify` (annotations) | Compose UI, Lifecycle, core | the starter's cached library metadata [V] |
| `com.google.guava` artifact, expected to be only `listenablefuture` [I] | core, profileinstaller | same [V for the group] |
| `org.jetbrains:annotations` | Kotlin standard library | same [V] |
| `org.jetbrains.kotlinx:kotlinx-coroutines-*` (accepted as "Kotlin" under NFR-5, APR-016) | Compose, Lifecycle, DataStore; also declared directly (3.2) | resolved list in [ARCHITECTURE.md](ARCHITECTURE.md) |

The last three come with Compose and Kotlin, so **no Compose app can meet NFR-5 if indirect libraries count**. Only okio is specific to this plan's storage choice. Step 3 records the full resolved list; anything beyond this table goes back to the user before step 4.

Two readings of NFR-5 are therefore **user decisions**, not assumptions:

1. **okio** is acceptable because DataStore, an AndroidX library, brings it in.
2. **kotlinx-serialization** counts as "Kotlin" because JetBrains publishes it.

If either answer is no, use ADR-001 option B (platform-only storage), which removes DataStore, okio, the serialization library and its plugin.

### 3.5 Fallbacks, included in the same approval

Use only if step 3 fails for the stated reason, and record it:

| If this happens | Use |
|---|---|
| Kotlin 2.5.0 fails with AGP 9.5.3 | Kotlin plugins 2.2.10 with serialization-json 1.9.0 |
| Lifecycle 2.11.1 needs a compileSdk above 37.0 | Lifecycle 2.10.0 |
| Activity 1.13.1 needs a compileSdk above 37.0 | Activity 1.13.0 |

Any other version change goes back to the user.

## 4. Architecture

One module, one screen, no dependency-injection framework. Storage reasoning is in `decisions/ADR-001-datastore-json.md`.

```
MainActivity -> TodoScreen (Compose) -> TodoViewModel -> TodoRepository (interface)
                                                              |
                                       DataStoreTodoRepository -> todos.json (app-private)
```

| File (under the existing package) | Responsibility |
|---|---|
| `data/TodoItem.kt` | `TodoItem(id, text, done)` and the stored document with a format version |
| `data/TodoSerializer.kt` | JSON read and write; tells corrupted content apart from read errors |
| `data/TodoRepository.kt` | Interface and DataStore implementation: `load()` returns Loaded, Corrupted or Unavailable; `save()` follows rule 3 |
| `data/TodoStore.kt` (APR-016) | The one list of the process: add, toggle, delete, notices, save order; exposes one `StateFlow<TodoState>` |
| `ui/TodoViewModel.kt` | A screen's view of the store; validation |
| `ui/TodoScreen.kt` | Screen and rows; no business rules |
| `ui/theme/*` | The approved palette; dynamic colour and template purple removed |
| `TodoApplication.kt` | Holds the single store (APR-016) |

Rules the Developer must follow:

1. **One list per app process is the source of truth after loading** (amended by APR-016; it was the ViewModel's list). `TodoStore`, owned by `TodoApplication`, holds the list and the save queue, and every ViewModel is a view of it. With one list per screen, two screens could overwrite each other's saved items. Each change updates memory first and then saves the whole list. Changes wait for the initial load, so an early tap cannot overwrite stored data.
2. **Saves run in order**, always write the latest list, and are not cancelled when the screen closes.
3. **Corrupted and temporarily unreadable are different cases.** Both start with an empty list and the load notice.
   - *Corrupted* (invalid JSON, wrong shape, duplicate ids): the bad file is left alone until the next save replaces it (FR-10).
   - *Unavailable* (read error): **never overwrite blindly.** The next save first reads again, in the same DataStore update. If the read works, the stored items come first, items added in this session follow with new ids, and the merged list is saved and shown. If it is corrupted, rule above. If it still fails, nothing is written and the save notice appears.
   - *Newer format* (a valid file with a higher version number; added by APR-016): empty list and load notice; the file is never written over, and saves report failure.
   - Never log item text.
4. **Save failure** shows the save notice and keeps the in-memory list. Both notices clear on the next successful save.
5. **Validation is in the ViewModel:** trim, reject blank, reject over 200 characters. The field also uses `InputTransformation.maxLength(200)`, which rejects an over-limit edit instead of cutting it (R14).
6. Typed text lives in `rememberTextFieldState()`, which saves and restores itself (R14).
7. **Text goes only to plain `Text(String)`**, never through an HTML or link parser (FR-8).
8. Follow DESIGN v1 sections 2 to 5, including 48dp targets, the "Delete <item>" label, polite announcements, `imePadding`, and no counter when the list is empty. Use the "×" text character, so no icon library is needed.
9. Add a night window theme. The starter's is light only, which would flash white in dark mode.

**Security and privacy**

- No secrets, accounts, server or network. All data stays on the client.
- **Backup must be turned off.** The starter has `allowBackup="true"`, which uploads app files to the user's Google Drive (R15) [V]. That conflicts with the approved "on-device only" rule. Set it to `false` and store the file in the no-backup directory, which Android always excludes from backup and device transfer (R15). Consequence: the list does not move to a new phone.
- `MainActivity` is the only exported component this app declares. It must be exported because it is the launcher activity (R19), and it reads no intent data. Libraries may add their own components, some only in debug builds; step 6 lists the merged manifest's exported components for review.

**Visible name [P].** Change the app name from "sandbox" to "To-do", matching the approved design. Keep the project name `sandbox`.

**Package: user decision.** The starter's package contains the user's account name, and `SECURITY-POLICY` bars usernames in project files. Options:

| Option | Effect |
|---|---|
| A. Keep it, with a recorded exception (recommended) | No change to the starter. The same account name is already public in the web pilot's repository address. |
| B. Rename to the neutral `com.example.todoand` | Must happen **before the starter's first commit**, or the name stays in history. The starter commit is then not an exact copy. `com.example` cannot be used for a Play release (from memory, unverified), which is out of scope. |

## 5. Tests against the acceptance criteria

JVM = runs without a device. UI = Compose test on the emulator. Manual = recorded checklist on the emulator.

| AC | JVM | UI | Manual |
|---|---|---|---|
| AC-1 add and persist | add; trim; order; save then reload with a new repository | add with button and keyboard action | force-stop and relaunch; reboot |
| AC-2 toggle | toggle twice; reload | row shows checked state | relaunch |
| AC-3 delete | delete; reload | "Delete <item>" action works | relaunch |
| AC-4 blank input | empty, spaces, newlines | nothing added | yes |
| AC-5 literal text | `<b>x</b>` round trip | shown literally | yes |
| AC-6 corrupted data | invalid JSON, wrong shape, duplicate ids: empty list, notice, file unchanged until the first save replaces it | load notice shown | write bad content with `adb shell run-as`, relaunch, then add an item |
| Read error (FR-9, beyond AC-6) | read fails once: empty list and notice, next save merges and **keeps the stored items**; read keeps failing: nothing written, save notice | n/a | not practical by hand |
| AC-7 logic, failures, lint | save failure then recovery clears notice; 200 accepted, 201 rejected; early tap waits for load | n/a | CI part waits for the CI approval |
| AC-8 debug build on emulator | n/a | n/a | full checklist, light and dark, 200% font, TalkBack |
| AC-9 no INTERNET | n/a | n/a | `scripts/check-no-internet.sh` on the built APK |
| AC-10 rotation | n/a | list and typed text survive activity recreation | rotate |

**Design checks beyond the acceptance criteria**

| DESIGN / flow item | Check |
|---|---|
| Empty-state text; counter hidden when empty and correct after add, toggle, delete | JVM (state) and UI |
| Input keeps focus after add and after a rejected blank; focus returns to the input after delete | UI |
| Over-limit typing or paste is refused, not cut | UI |
| Checkbox **and** item text both toggle; completed text is struck through | UI (toggle), manual (look) |
| 48dp targets; row reads as text plus checked state; delete action names the item; counter and notices announced politely | UI (semantics), manual with TalkBack |
| Focus order and visible focus with a hardware keyboard | manual |
| Input stays visible with the keyboard open; system bars respected | manual |
| Landscape and wide width: single column, 480dp maximum, 24dp padding from 600dp | manual, with a resized display |
| Exact palette in light and dark, no wallpaper colours, no white flash at dark start | JVM (colour values), manual |
| 200% font without clipping; "remove animations" setting | manual |

Whether TalkBack is present on the emulator image is [U]. If it is missing, labels are checked through UI tests and the gap is reported, not marked as passed.

## 6. Commands

`<SDK>` and `<JDK21>` are supplied from the environment and never committed. Claude does not read `local.properties`. Gradle itself will use the one Android Studio created.

```bash
export ANDROID_HOME=<SDK> JAVA_HOME=<JDK21>
shasum -a 256 gradle/wrapper/gradle-wrapper.jar      # before every wrapper change
./gradlew --no-daemon --version                      # Daemon JVM must be 21
./gradlew --no-daemon :app:dependencies --configuration debugRuntimeClasspath
./gradlew --no-daemon spotlessCheck :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
scripts/check-no-internet.sh app/build/outputs/apk/debug/app-debug.apk
./gradlew --no-daemon :app:connectedDebugAndroidTest # emulator running
```

The script uses `aapt2 dump permissions` from build-tools 36.0.0 and fails if the tool errors or if `android.permission.INTERNET` appears. The emulator is started only when needed, its process ID is recorded, and only that process is stopped.

## 7. Branch and commits

The starter is part staged and part unstaged, and the two differ in 13 files. The working copy is the later, complete version: it adds the activity, the Compose plugin and the new icons, plus formatting [V]. The plan commits the working copy.

Nothing is committed on `main`. **Ask the user to keep Android Studio closed from step 0 until step 3 is committed**, because it can rewrite these files or start its own Gradle sync.

| Step | Commit on `task-003-build` | Check |
|---|---|---|
| 0 | Keep the staged version reachable: `snap=$(git commit-tree "$(git write-tree)" -p HEAD -m "starter: staged snapshot")`, then `git branch starter-staged-snapshot "$snap"`. Record the hash in the task file. Then `git switch -c task-003-build`. | status unchanged; the snapshot branch is **local only, never pushed** |
| 1 | `docs: approve implementation plan`: these docs, marked approved, plus the PRD minSdk change (26 to 29, section 3 and the related unknown in section 8, citing the approval). `git add -- <doc paths>`, then `git commit --only -- <same doc paths>`. | `git show --stat` lists only docs; starter files still staged |
| 1b | `chore: add starter project` (unmodified working copy, explicit paths; package renamed first if option B) | `local.properties` not staged; scan for paths and emails |
| 2 | `build: pin JDK 21 and disable automatic downloads` (section 1, items 1 to 3; also add `.kotlin/` to `.gitignore`) | **no Gradle command before this commit** |
| 3 | `build: update wrapper and dependencies` | wrapper hash; daemon JVM 21; BOM contents; full resolved library list against 3.4; starter tests and debug build pass |
| 4 | `feat: add on-device storage` | JVM tests |
| 5 | `feat: add to-do logic` | JVM tests |
| 6 | `feat: add to-do screen, theme and backup opt-out` | build, lint, exported components in the merged manifest |
| 7 | `test: add UI tests and permission check` | full command set, no-INTERNET script, manual checklist |
| 8 | `docs: record architecture and results` | links and path scan |

Step 3 regenerates the wrapper with `./gradlew wrapper --gradle-version 9.6.0 --gradle-distribution-sha256-sum <official value>`. Spotless reformats starter files once, in step 3. Its `.editorconfig` uses the `android_studio` style and `ktlint_function_naming_ignore_when_annotated_with=Composable`.

Then: Opus review, the independent fresh-session review planned for this pilot, and fixes. No push, remote or merge is part of this plan.

## 8. Risks

| Risk | Handling |
|---|---|
| Kotlin 2.5.0 with AGP 9.5.3 is outside Kotlin's tested range | Proven or rejected in step 3; approved fallback |
| Activity 1.13.1 or Lifecycle 2.11.1 may need SDK 37.1 [U, R12b] | SDK download is off, so the build stops instead of installing; approved fallback |
| After a failed read, DataStore is expected to read again on the next update (from memory, unverified) | JVM test in step 4; if it does not, return with a design change |
| DataStore 1.3.0 can lose data on power loss if the serializer does not flush (fixed only in 1.4.0-alpha01, R16) | Serializer must call `flush()`; checked in review |
| DataStore may touch Android classes in JVM tests | Try as is, then `unitTests.isReturnDefaultValues = true`; otherwise move those tests to the emulator |
| Spotless with Gradle 9.6.0 and configuration cache is not proven | If it fails, return with an alternative instead of swapping tools |
| Android Studio may rewrite the daemon JVM file or suggest upgrades | Review diffs before each commit; the user should decline upgrade prompts |
| Emulator has never been booted on this Mac [U] | Boot it early, in step 3; if it fails, AC-8 is blocked and the user decides |
| **Accepted risk:** library and plugin downloads are pinned by version, but their checksums are not verified. A tampered download from Google, Maven Central or the plugin portal would not be detected. | Approving this plan accepts this for the pilot. Gradle dependency verification is proposed again with CI. |

## 9. Not in this plan

CI, creating the GitHub repo, pushing, release signing and release builds each need later approval. The starter's release settings stay unchanged and untested.
