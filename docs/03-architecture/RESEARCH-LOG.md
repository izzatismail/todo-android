# Research Log — TODO-AND

Rule (D-016): decisions rest on official sources; unchecked claims are labelled "from memory, unverified". Columns: #, claim/decision, source (URL, date), verified.

| # | Claim / decision | Source | Verified |
|---|---|---|---|
| 1 | Jetpack Compose guidance: Android Developers setup says use API 21 or higher; Compose Runtime/UI release notes mention the default minSdk moving from 21 to 23 in 1.10.0-alpha01; AndroidX libraries default to minSdk 24 (individual libraries may be higher); Compose 1.12.0-alpha01 raises compileSdk to 37 and needs AGP 9.2.0 or newer. The setup page and the release notes disagree on 21 vs 23. | developer.android.com setup guide and AndroidX release notes (search-result summary, 2026-12-21) | Partly: from a search summary, not read in full; conflict unresolved. Staff Developer must confirm against the current stable release notes before fixing minSdk/compileSdk/AGP. |
| 2 | Toolchain on this Mac (JDK 21, SDK 37, build-tools 36, emulator, AVD, cached Gradle 9.6.0) | local inspection, see HQ report `android-toolchain-check-2026-12-21` | Yes (commands run 2026-12-21); wrapper reuse of cached Gradle is Inferred |
