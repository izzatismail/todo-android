# TODO-AND — Project Rules

Pilot to-do Android app for Development HQ (second of three: web, Android, iOS). Root rules in the HQ repo's root `CLAUDE.md` apply.

- Read `docs/00-overview/PROJECT-BRIEF.md` and the approved `docs/01-product/PRD.md` before work; don't invent requirements.
- Task records live in the HQ repo under `_STATE/tasks/`.
- Work on feature branches (`task-NNN-name`), never on `main`. No push without an approved APR record. No secrets (this app needs none). Never write absolute local paths or personal emails into files or commits; describe the Android SDK location by role.
- Stack (user-approved): Kotlin, MVVM, Jetpack Compose. Every library/plugin version is a Tier 2 approval via the plan. Builds use explicit SDK location from the environment, not a committed `local.properties`.
