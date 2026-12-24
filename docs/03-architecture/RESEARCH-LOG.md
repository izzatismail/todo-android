# Research Log — TODO-AND

Rule (D-016): decisions rest on official sources; unchecked claims are labelled "from memory, unverified". Columns: #, claim/decision, source (URL, date), verified.

| # | Claim / decision | Source | Verified |
|---|---|---|---|
| 1 | Jetpack Compose guidance: Android Developers setup says use API 21 or higher; Compose Runtime/UI release notes mention the default minSdk moving from 21 to 23 in 1.10.0-alpha01; AndroidX libraries default to minSdk 24 (individual libraries may be higher); Compose 1.12.0-alpha01 raises compileSdk to 37 and needs AGP 9.2.0 or newer. The setup page and the release notes disagree on 21 vs 23. | developer.android.com setup guide and AndroidX release notes (search-result summary, 2026-12-21) | Partly: from a search summary, not read in full; conflict unresolved. Staff Developer must confirm against the current stable release notes before fixing minSdk/compileSdk/AGP. |
| 2 | Toolchain on this Mac (JDK 21, SDK 37, build-tools 36, emulator, AVD, cached Gradle 9.6.0) | local inspection, see HQ report `android-toolchain-check-2026-12-21` | Yes (commands run 2026-12-21); wrapper reuse of cached Gradle is Inferred |

## Plan research (2026-12-24)

All rows accessed 2026-12-24. The plan cites these as R1 to R20. "Yes" means the page or file was read this session; it does not mean the build was run. Rows marked (summary) were read through a page summariser, so exact wording was not checked.

| # | Claim / decision | Source | Verified |
|---|---|---|---|
| R1 | AGP 9.5 needs Gradle 9.6.0 or newer; API 37.0 needs AGP 9.1.1+; Android Studio 2026.2.2 and 2026.2.3 support AGP up to 9.5 (2026.2.1 only to 9.4); the page's example pairs AGP 9.5.0 with Kotlin 2.5.0. | https://developer.android.com/build/releases/about-agp | Yes |
| R2 | AGP 9.5: maximum API 37, build-tools 36.0.0, JDK 17 minimum. 9.5.3 is the newest stable version. | https://developer.android.com/build/releases/agp-9-5-0-release-notes and Google Maven metadata | Yes |
| R3 | Kotlin plugin tested ranges: 2.5.0 up to Gradle 9.8.1 and AGP 9.4.1; 2.4.20-2.4.21 up to 9.7.0 and 9.3.1; 2.2.0-2.2.10 up to 8.14 and 8.10.0. Newer versions may be used, with possible warnings. | https://kotlinlang.org/docs/gradle-configure-project.html | Yes (summary) |
| R4 | AGP 9.0-9.5 has built-in Kotlin and depends on 2.2.10; declaring a newer Kotlin plugin (such as Compose) aligns it to that version; the JVM target follows `targetCompatibility`. | https://developer.android.com/build/migrate-to-built-in-kotlin | Yes |
| R5 | Wrapper: compare the jar with the published checksums; an older official jar can run a newer Gradle; `distributionSha256Sum` is checked only on download. | https://docs.gradle.org/9.6.0/userguide/gradle_wrapper.html | Yes (summary) |
| R5a | Starter distribution checksum equals the official 9.6.0 value. Starter jar `76805e32c009c0cf0dd5d206bddc9fb22ea42e84db904b764f3047de095493f3` equals the official 9.0.0 and 9.1.0 jar, not 9.6.0 (`497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7`). | https://services.gradle.org/versions/all, https://gradle.org/release-checksums/, the `.sha256` files for 9.6.0, and local `shasum` | Yes |
| R6 | Daemon JVM criteria override `JAVA_HOME`; Gradle downloads from the listed URLs if no local JDK matches; `auto-download=false` turns this off. | https://docs.gradle.org/9.6.0/userguide/gradle_daemon.html | Yes (summary) |
| R7 | Gradle 9.6.0 runs on JVM 17 to 26. JDK detection covers standard OS locations, `JAVA_HOME`, package managers and IntelliJ installations; Android Studio's bundled JDK is not listed. | https://docs.gradle.org/9.6.0/userguide/compatibility.html and .../toolchains.html | Yes (summary) |
| R8 | Gradle can download missing SDK packages when licences are accepted; `android.builder.sdkDownload=false` disables it. | https://developer.android.com/studio/intro/update | Yes |
| R9 | Compose 1.12 needs compileSdk 37 and AGP 9.2.0+; Compose 1.13 needs compileSdk 37.1 and Kotlin 2.2+. Only platform 37.0 is installed. | https://developer.android.com/jetpack/androidx/releases/compose-ui and local SDK listing | Yes (summary) |
| R10 | BOM 2026.09.00 contains `ui`, `foundation`, `runtime` and `ui-test-junit4` 1.12.1 and `material3` 1.4.0. | Opus review of plan v1 (2026-12-24). My own source, https://developer.android.com/develop/ui/compose/bom/bom-mapping, has no BOM labels and only suggested this. | Yes, by the reviewer; not re-checked by the author |
| R11 | System dark theme is available from Android 10 (API 29). | https://developer.android.com/develop/ui/views/theming/darktheme | Yes |
| R12 | AndroidX default minSdk is 24, meant to cover 99% of users; individual libraries may be higher. This settles the 21/23/24 conflict in row 1 for new releases. Newest stable: activity 1.13.1, lifecycle 2.11.1, datastore 1.3.0, core 1.20.0. | https://developer.android.com/jetpack/androidx/versions | Yes |
| R12a | Share of devices per Android version. | https://developer.android.com/about/dashboards | **No**: the version chart did not load, and the page's data ends 2025-11-24 |
| R12b | compileSdk needed by activity 1.13.1 and lifecycle 2.11.1 is **[U]**. Lifecycle 2.11.0 notes do state a requirement: AGP 9.2.0+, because of the Compose compileSdk update (API 37, from 2.11.0-beta01). No figure was found for 2.11.1 or activity 1.13.1. Only the first part of each page was read. | https://developer.android.com/jetpack/androidx/releases/lifecycle and .../activity (summary) | **No**: the command that would have read it was denied, see below. Confirm in build step 3. |
| R13 | Licences: AndroidX, android-test, kotlinx.serialization, kotlinx.coroutines and Spotless Apache-2.0; ktlint MIT; JUnit 4 EPL-1.0. All had commits in 2026 and none is archived (ktlint's archive flag not checked). | GitHub API repository metadata | Yes. Kotlin and AGP licences: from memory, unverified |
| R13a | Newest versions: Kotlin 2.5.0 (2026-12-02), serialization-json 1.13.0 (built with Kotlin 2.4.10), coroutines 1.11.0 stable, Spotless 8.12.0, ktlint 1.8.0. Spotless 8 needs JRE 17+ and, for Android, explicit file targets. | Maven Central and Gradle Plugin Portal metadata; https://kotlinlang.org/docs/releases.html; project release notes on GitHub | Yes |
| R14 | `InputTransformation.maxLength` rejects over-limit edits (deprecated only from Compose 1.13); `rememberTextFieldState` saves and restores itself. | https://developer.android.com/reference/kotlin/androidx/compose/foundation/text/input/package-summary and https://developer.android.com/develop/ui/compose/text/user-input | Yes |
| R15 | Auto Backup is on by default and uploads app files to Google Drive; `allowBackup=false` may not stop device-to-device transfer on Android 12+; the no-backup directory is always excluded. | https://developer.android.com/identity/data/autobackup | Yes |
| R16 | DataStore 1.3.0 is the newest stable. A bug that can corrupt files after power loss when a serializer does not flush is listed as fixed in 1.4.0-alpha01. DataStore suits small datasets, Room larger ones; one instance per file. | https://developer.android.com/jetpack/androidx/releases/datastore and https://developer.android.com/topic/libraries/architecture/datastore | Yes |
| R17 | ktlint setting `ktlint_function_naming_ignore_when_annotated_with` and code style `android_studio` exist in 1.8.0. | ktlint 1.8.0 documentation source on GitHub | Yes |
| R18 | okio 3.17.0 comes with DataStore 1.3.0. okio is Apache-2.0, copyright Square, Inc.; its GitHub address now shows the `lysine-dev` account, and who owns it now is not stated. | Version and origin: Opus review of plan v1. Licence and account: https://github.com/square/okio (summary) | Partly: version and origin not re-checked by the author |
| R18a | Compose UI, Lifecycle and core list `org.jspecify`; core and profileinstaller list a `com.google.guava` artifact; the Kotlin standard library lists an `org.jetbrains` artifact. | Library metadata already in the local Gradle cache (starter versions) | Yes for the groups at starter versions; planned versions to be listed in step 3 |
| R19 | A launcher activity must have `android:exported="true"`. | https://developer.android.com/guide/topics/manifest/activity-element | Yes |
| R20 | Platform-only storage: `AtomicFile` (API 17+) writes to a new file, syncs, then renames; it has no locking, so the caller must serialise access. `org.json` is in Android since API 1; it converts types leniently (for example the text "true" to a boolean). In JVM unit tests Android framework classes are stubs that throw. | https://developer.android.com/reference/android/util/AtomicFile, https://developer.android.com/reference/org/json/JSONObject, https://developer.android.com/training/testing/local-tests | Yes |

## Denied command (2026-12-24)

During the v1 research one command was denied. The message was only: "Permission for this tool use was denied. The tool use was rejected (eg. if it was a file edit, the new_string was NOT written to the file). Try a different approach or report the limitation to complete your task." **No reason was given.** It was not retried. It would have downloaded library packages (`.aar`) and BOM and library descriptors (`.pom`) from Google Maven into a temporary folder, to read their minSdk and compileSdk requirements. Verbatim, with the temporary folder replaced by `<scratch>`:

```bash
cd <scratch>/meta; g=https://dl.google.com/dl/android/maven2; for v in 2026.02.01 2026.12.00; do curl -sfL $g/androidx/compose/compose-bom/$v/compose-bom-$v.pom | grep -A1 -E '<artifactId>(ui|runtime|foundation|material3|ui-test-junit4)</artifactId>' | grep -oE '>[^<]+<' | tr -d '><' | paste - - | sed "s/^/$v /"; done
aar(){ curl -sfL $g/$(echo $1|tr . /)/$2/$3/$2-$3.aar -o x.aar && { echo "== $1:$2:$3 $(unzip -p x.aar AndroidManifest.xml | grep -oE 'minSdkVersion="[0-9]+"') $(unzip -p x.aar META-INF/com/android/build/gradle/aar-metadata.properties | tr '\n' ' ')"; } || echo "FAIL $1 $2 $3"; }
aar androidx.core core-ktx 1.20.0; aar androidx.core core 1.20.0
aar androidx.activity activity-compose 1.13.1; aar androidx.activity activity-compose 1.8.0
aar androidx.lifecycle lifecycle-runtime-android 2.11.1; aar androidx.lifecycle lifecycle-viewmodel-compose-android 2.11.1
aar androidx.datastore datastore-android 1.3.0
U=$(curl -sfL $g/androidx/compose/compose-bom/2026.12.00/compose-bom-2026.12.00.pom | grep -A1 '<artifactId>ui</artifactId>' | grep -oE '[0-9][0-9.a-z-]+' | head -1); U2=$(curl -sfL $g/androidx/compose/compose-bom/2026.02.01/compose-bom-2026.02.01.pom | grep -A1 '<artifactId>ui</artifactId>' | grep -oE '[0-9][0-9.a-z-]+' | head -1); echo "ui $U $U2"
aar androidx.compose.ui ui-android $U; aar androidx.compose.ui ui-android $U2
M=$(curl -sfL $g/androidx/compose/compose-bom/2026.12.00/compose-bom-2026.12.00.pom | grep -A1 '<artifactId>material3</artifactId>' | grep -oE '1\.[0-9.a-z-]+' | head -1); aar androidx.compose.material3 material3-android $M
echo; curl -sfL $g/androidx/compose/ui/ui-android/$U/ui-android-$U.pom | grep -A2 -E 'kotlin-stdlib|kotlinx-coroutines' | head; curl -sfL $g/com/android/tools/build/gradle/9.5.3/gradle-9.5.3.pom | grep -A2 'kotlin' | grep -E 'artifactId|version'
```

**Left unverified by it:** R12b (compileSdk for activity 1.13.1 and lifecycle 2.11.1, [U]). It would also have shown the BOM contents (R10, since verified by the reviewer), the compileSdk need of core 1.20.0 (no longer a direct dependency), the minSdk of each library, and the Kotlin versions that Compose and AGP were built with. The minSdk of the exact library versions therefore rests on the AndroidX default (R12); a floor above 29 would fail the build in step 3.
