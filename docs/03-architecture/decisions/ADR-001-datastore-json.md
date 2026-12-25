# ADR-001: Store the list with DataStore and JSON

Status: **APPROVED v2** (APR-015, with the implementation plan; its condition on okio and `kotlinx.serialization` is met) · Date: 2026-12-24 · Task: TASK-003

## Context
The app stores one short list on the device. It must survive restarts and reboots (FR-4), start empty with a notice when data cannot be loaded (FR-9, FR-10), and let the first save replace corrupted data (FR-10). NFR-5 limits runtime libraries to Kotlin, AndroidX/Jetpack and Compose. AC-7 needs storage-failure tests that can run in CI, where emulator tests are out of scope.

## Decision: option A
Use typed Jetpack DataStore 1.3.0 with a `kotlinx.serialization` JSON serializer. Keep one file, `todos.json`, in the app's no-backup directory, opened by one instance held by the `Application` class.

- **Corrupted content:** the serializer catches the parse or validation error and returns an empty document with an in-memory `corrupted` flag, which is never written. The next save replaces the file.
- **Read errors** are not treated as corruption. They pass through as errors and the load is reported as unavailable. The next save reads again inside the same update: if that works, stored items are kept and this session's items are added after them; if it fails, nothing is written.
- **Format versions (APR-016):** a file whose version is a whole number above the current one (1) is decoded as an empty document with an in-memory `unsupported` flag. It is never written over, and saves fail with the save notice. Every other unknown or malformed version, and any extra field, is corrupted and is replaced by the next save. Any change to the stored format must raise the whole-number version, or the protection does not apply to it.
- **No `ReplaceFileCorruptionHandler`:** it would replace the bad file as soon as it is read, so the notice would vanish on the next launch. FR-10 says the first save does the replacing.
- **Writes** replace the whole list and call `flush()` explicitly (RESEARCH-LOG R16).

**Condition:** this needs the user to accept okio, which DataStore brings in, and `kotlinx.serialization` under NFR-5 (plan section 3.4). If either is refused, option B applies.

## Alternatives

| | A. DataStore + JSON | B. Platform only: `AtomicFile` + `org.json` |
|---|---|---|
| Added runtime libraries | DataStore, serialization, okio (indirect) | **none** |
| Added build plugin | serialization | none |
| Safe file replacement | in the library | in Android: write new file, sync, rename (R20) |
| Ordering of reads and writes | in the library | **ours**: `AtomicFile` has no locking, so one lock is needed |
| Reading JSON | typed and strict | by hand; `org.json` converts types leniently, so our checks must be stricter |
| JVM and CI tests of real file handling | expected to work [U until step 4] | **not directly**: Android classes throw in JVM tests (R20). Needs an emulator, or one more test library such as Robolectric or `org.json`. |
| Similar to common Android apps | yes, Android's documented choice for small data | less so |

**Assessment.** B is a sound option, not a poor one: it is small, supported on every version we target, and needs no reading of NFR-5. A is recommended because corruption handling, the riskiest part of this app, can then be tested on the JVM and in CI, and because Android documents it for this use. The user may reasonably prefer B to keep dependencies minimal.

If B is chosen, the ViewModel, the screen, the load and save rules and the file location stay the same. Only the repository implementation and its tests change, and the file tests move to the emulator unless a test library is approved.

Also considered:

| Option | Why not |
|---|---|
| Room | Android recommends it for large or relational data. It adds a database and a code generator for one short list. |
| Preferences DataStore | Built for key-value pairs; the list would still need JSON inside a string. |
| Proto DataStore | Adds the protobuf plugin and compiler with no benefit here. |

## Consequences
- Adds DataStore, the serialization library and its compiler plugin, plus okio indirectly.
- Every change rewrites the file, which is fine at this size.
- After a temporary read failure, previously stored items can reappear in the list on the next successful save. That is intended: they were never lost.
- The list is not backed up or moved to a new phone.
- To confirm by test in step 4 (from memory, unverified): DataStore reads again after a failed read, and skips a write when the value is unchanged. The `corrupted` flag makes the values differ, so a save after corruption is always written.
