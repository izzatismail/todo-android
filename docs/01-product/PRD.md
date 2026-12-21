# PRD — TODO-AND (Simple To-Do List, Android)

Status: **APPROVED v1 by user on 2026-12-21 (APR-009), including the items marked [P]**
Task: TASK-003 · Version: 1 · Date: 2026-12-21
Legend: [A] Approved by user · [P] Proposed (approved with the PRD once APR-009 is approved) · [I] Inferred · [U] Unknown
Basis: the approved web PRD (TODO-WEB PRD v1, APR-001) adapted to Android, as the user asked ("reuse the web acceptance criteria", 2026-12-21).

## 1. Purpose
[A] A simple to-do list Android app. Second of three pilots (web done, then Android, then iOS) for testing Development HQ workflows. Keep it small. [A] It uses the same stack as the user's real Android apps: Kotlin, MVVM, Jetpack Compose.

## 2. Users and data
- [A] Single user on one device, no accounts, no server.
- [A] Data is stored on-device only (app-private storage; the storage mechanism is an architecture decision for the plan).
- [I] No personal data beyond what the user types; compliance review not expected (record "not applicable" at review time). Store release is out of scope.

## 3. Platform
- [A] Native Android, Kotlin, MVVM, Jetpack Compose (UI in Compose, ViewModel holding UI state).
- [P] Phones only (portrait and landscape). Tablets, foldables, Wear OS and widgets are out of scope.
- [P] Minimum SDK: API 26 (Android 8.0), the user delegated the choice. This is a proposal: it sits above the AndroidX/Compose floors found so far (RESEARCH-LOG #1: 23 or 24) and the Staff Developer must confirm it, plus compileSdk/targetSdk, against current official sources and the Android version distribution before the plan is approved. It must never be set below the libraries' floor.

## 4. Functional requirements (scope of first release)
Same as the web PRD, adapted:
- FR-1 [A] Add a to-do item with text.
- FR-2 [A] Mark an item complete and un-complete.
- FR-3 [A] Delete an item.
- FR-4 [A] Items persist across app restarts (including the app being killed by the system) and device reboots.
- FR-5 [P] Empty or whitespace-only text is rejected (nothing added, no error dialog needed).
- FR-6 [P] Items display in the order added, newest at the bottom.
- FR-7 [P] Text is trimmed and limited to 200 characters.
- FR-8 [P] Item text is displayed as plain text (never interpreted as markup or HTML).
- FR-9 [P] If stored data is unavailable or corrupted, the app starts with an empty list and does not crash.
- FR-10 [P] Mirrors the user's web decisions: a short notice is shown when stored data could not be loaded and when changes could not be saved; the notice clears on the next successful save; the first add after a corrupted load overwrites the corrupted data.

## 5. Non-functional requirements
- NFR-1 [A] Minimalist visual theme (design details at the design step, reusing the web pilot's design language where sensible).
- NFR-2 [P] Light and dark theme following the system setting.
- NFR-3 [P] Accessibility: TalkBack-readable labels for every control and item, touch targets of at least 48dp, sufficient contrast, the on-screen keyboard's action key adds the item.
- NFR-4 [P] The list and typed text survive screen rotation.
- NFR-5 [P] No network access: the app does not declare the INTERNET permission. No third-party runtime libraries beyond Kotlin, AndroidX/Jetpack and Compose; each library and plugin version needs approval (Tier 2) in the plan.
- NFR-6 [A] MVVM architecture; details in the architecture document and ADRs.

## 6. Out of scope (first release)
Editing item text, due dates, priorities, categories, search, filtering, sync, accounts, sharing, notifications, drag-and-drop ordering, undo, widgets, tablets/foldables, Play Store release and app signing for release, dependency-injection frameworks and multi-module structure (unless the plan justifies and the user approves them).

## 7. Acceptance criteria
- AC-1 Adding "Buy milk" shows it in the list, and it is still there after the app is force-stopped and relaunched.
- AC-2 Toggling complete marks it visibly done; toggling again reverts; state persists after relaunch.
- AC-3 Deleting removes it permanently, including after relaunch.
- AC-4 Empty or whitespace-only input adds nothing.
- AC-5 Input `<b>x</b>` is displayed as literal text.
- AC-6 With corrupted stored data, the app starts with an empty list without crashing and shows the load notice.
- AC-7 Unit tests cover add/toggle/delete/validation/storage-failure logic; lint and tests pass in CI.
- AC-8 [P] The debug build installs and runs on the project's emulator image; the manual checklist (AC-1 to AC-6, rotation, dark theme, TalkBack labels) is executed and recorded. Automated emulator tests in CI are out of scope for the first release.
- AC-9 [P] The built app's manifest declares no INTERNET permission (checked by a test or script).
- AC-10 [P] After rotating the screen, the list is unchanged.

## 8. Unknowns
- [U] Visual details (palette, typography) beyond "minimalist": design step.
- [U] Final minimum SDK, compileSdk, targetSdk, AGP/Gradle/Kotlin/Compose versions: Staff Developer research (RESEARCH-LOG #1 is a partial finding).
- [U] Storage mechanism (for example DataStore, Room or a file) and the Kotlin lint/format tooling: plan.
- [U] Whether the emulator boots and runs reliably on this Mac (not yet tested).
- [U] CI for Android (runner, JDK/SDK setup, action versions): needs research and its own approval; the HQ Android CI template is unverified.

## 9. Next
After approval: Product Designer step (reusing the web design language), then the Staff Developer research and plan (with advisor consult and Tier 2 dependency approval), then Developer build via `dev-cycle`, including one independent fresh-session review (planned for this pilot).
