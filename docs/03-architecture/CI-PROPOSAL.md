# CI Proposal: TODO-AND

Status: **APPROVED v1** (APR-020, 2026-12-25; library checksums: option A), workflow added, not yet run · Task: TASK-003 · Date: 2026-12-25 · For: AC-7 ("lint and tests pass in CI")
Labels: **[V]** verified this session · **[I]** inferred · **[U]** unknown. `C#` = row in [RESEARCH-LOG.md](RESEARCH-LOG.md).

## 1. What it does

One GitHub Actions job, on every pull request and on every push to `main`:

1. checks that the runner has JDK 21, SDK platform 37.0 and build-tools 36.0.0;
2. checks the Gradle wrapper jar against its official checksum, before Gradle runs;
3. runs the format check, lint, the JVM tests and the debug build, and compiles the emulator tests without running them;
4. fails if the built app declares the INTERNET permission (AC-9).

It does **not** cover emulator tests, TalkBack, API 29 to 36, or the release build. AC-8 stays partial.

## 2. Workflow file

To be saved as `.github/workflows/ci.yml`, exactly:

```yaml
name: CI
on:
  pull_request:
  push:
    branches: [main]
permissions:
  contents: read
jobs:
  build:
    name: Format, lint, unit tests, debug build
    runs-on: ubuntu-24.04
    timeout-minutes: 20
    steps:
      - uses: actions/checkout@3d3c42e5aac5ba805825da76410c181273ba90b1 # v7.0.1
        with:
          persist-credentials: false
      # Everything needed is preinstalled on the runner image. Nothing is downloaded here:
      # if the image drops a package, this step fails and says which one.
      - name: Use the runner's JDK 21 and Android SDK
        run: |
          test -x "${JAVA_HOME_21_X64:-}/bin/java" || { echo "::error::JDK 21 is not on this runner image"; exit 1; }
          for file in platforms/android-37.0/android.jar build-tools/36.0.0/aapt2; do
            test -s "${ANDROID_HOME:-}/$file" || { echo "::error::Android SDK file missing on this runner image: $file"; exit 1; }
          done
          echo "JAVA_HOME=$JAVA_HOME_21_X64" >> "$GITHUB_ENV"
      # Official SHA-256 of the Gradle 9.6.0 wrapper jar (gradle.org/release-checksums).
      # Must run before any gradlew command. Update it together with the Gradle version.
      - name: Verify the Gradle wrapper jar
        run: echo "497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7  gradle/wrapper/gradle-wrapper.jar" | sha256sum --check --strict
      - name: Format check, lint, unit tests, debug build
        run: ./gradlew --no-daemon spotlessCheck :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestKotlin
      - name: Check that the app has no INTERNET permission
        run: scripts/check-no-internet.sh app/build/outputs/apk/debug/app-debug.apk
```

## 3. Why it is built this way

| Point | Choice | Evidence |
|---|---|---|
| Cost | Free: standard Linux runner in a public repo. No artifacts or cache, so no storage. If the repo became private, runs would count against the account's included usage. | [V] C1 |
| Runner | `ubuntu-24.04`, fixed. `ubuntu-latest` now means 26.04. | [V] C2 |
| Actions | Only `actions/checkout`, pinned to the full commit of v7.0.1, the newest release and the one the web pilot uses. | [V] C3 |
| JDK 21 | Preinstalled on the image, so `setup-java` is not needed. | [V] C4 |
| Android SDK | Platform 37.0 and build-tools 36.0.0 are preinstalled. Nothing is downloaded, and `android.builder.sdkDownload=false` stays. This Mac's SDK has only that one platform and that one build-tools version, and the same build passes there. | [V] C4, C8 |
| SDK licences | GitHub accepts them when it builds the image. The workflow installs no SDK package, so it has no licence step. | [V] in the image's install script, C5 |
| Wrapper check | A one-line comparison with the official Gradle 9.6.0 value. It accepts only that version and adds no third-party action. The official `gradle/actions/wrapper-validation` accepts the jar of any Gradle release, and also looks for extra or look-alike jars. | [V] C6 |
| Token and secrets | Read-only token, not left on disk after checkout. No secrets. `pull_request`, never `pull_request_target`. | [V] in the file |
| Pull requests from strangers | Their code would run on a throwaway machine with a read-only token. By default GitHub asks for your approval for first-time contributors. | [V] C7 |

**A pull request that edits the workflow, `gradlew`, the build files or `scripts/check-no-internet.sh` runs its own version of them,** so a green run does not vouch for such changes: they need a human read.

**If GitHub removes a package from the image**, step 1 fails and names it. The fix would be an `sdkmanager` install step, which needs a new approval. GitHub currently keeps every platform from 34 and every build-tools version from 34.0.0 (C5).

## 4. What was tested

In a scratch copy of `cb48e1c`, on this Mac, using libraries already downloaded:

- The Gradle command and the INTERNET check pass.
- The SDK check fails when the SDK is missing. The wrapper check passes on the real jar and fails on a wrong checksum (run with `shasum`: this Mac's `/sbin/sha256sum` rejects `--check --strict`, and the runner's `sha256sum` was not tried).
- The file parses as YAML. It was not checked with a workflow linter; none is installed.

**Not known until the first run [U]:** whether it passes on Linux, how long it takes (limit: 20 minutes), and whether the runner in use matches the published image list. All libraries are downloaded on each run, so a network fault can fail a run; re-running it is the remedy.

## 5. Checking library downloads (risk accepted in APR-015, raised again)

**The risk:** library and plugin versions are fixed, but Gradle does not check that the downloaded files are the expected ones. A file replaced at Google, Maven Central or the plugin portal would run on this Mac and in CI unnoticed.

**The fix** is Gradle's `gradle/verification-metadata.xml`, a list of expected checksums. I generated one in the scratch copy [V, C8]:

| Measure | Result |
|---|---|
| Size | 741 files from 454 components; 3,140 lines, 197 KB |
| Build with it on this Mac | passes |
| Generated on a Mac, used on Linux | **would fail as generated** [I]: it lists only the Mac build of the `aapt2` tool, and Linux uses another. With the entry for this Mac's file removed, the build failed. The Linux entry must be added separately. |

**Cost of keeping it:**
- Every library, plugin, Kotlin or AGP update needs the file regenerated, the Linux `aapt2` entry added again, and a diff that can be hundreds of lines reviewed. Old entries stay until cleaned out.
- Android Studio may fail to sync when it downloads source files, unless those are exempted.
- The first list trusts whatever was downloaded that day. It detects later changes, not a file that was already bad.

| Option | Effect |
|---|---|
| **A. Keep accepting the risk for this pilot (recommended)** | No upkeep. CI has no secrets, a read-only token, and publishes nothing, so a bad library could do little there. The risk to this Mac stays as it is today. |
| B. Turn it on now | Closes the gap for later changes, at the cost above. It needs a separate small change before the push. |

Recommendation: A now, and B for any real app before its first release.

## 6. What publishing `todo-android` would make public

Checked on `main` (2 commits) and `task-003-build` at `cb48e1c` (28 commits, including those 2) [V]:

| Item | Finding |
|---|---|
| History | All 28 commits, including the original starter project and every intermediate version. Hard to take back once public. |
| Name and email | Your full name and your GitHub noreply address, on every commit. No personal email found. |
| Account name | It is in the package name, so in most source paths. This is the exception recorded in APR-015. |
| AI use | Every commit has a Claude co-author line. |
| Project documents | Requirements, design, plan, research log and test results. They mention approval numbers, the HQ process, skipped checks, accepted risks and one denied command. |
| Local paths, secrets, `local.properties`, signing files | None found by pattern scan. A scan is not proof. |
| Licence and README | No licence. A short README was added with the approval (APR-020). Without a licence, others get no general right to reuse the code (from memory, unverified). |

The name `todo-android` returned "not found" on your account, so it appears free.

**Only `main` and `task-003-build` may be pushed**, each by exact commit. **`starter-staged-snapshot` must never be pushed.** It is not part of the history of either branch [V], so naming the two branches keeps it local. `git push --all` and `git push --mirror` must not be used.

## 7. If approved

1. Commit this proposal, the research rows and the workflow locally on `task-003-build`.
2. Opus review of that commit.
3. A **separate** approval for publishing, bound to the exact commits: create the empty public repo, push `main` once (the named first-push exception), push `task-003-build`, open the pull request. `main` has no workflow yet, so the first run comes from the pull request.
4. Record the CI result against AC-7. AC-7 is met only by a green run on the exact PR head that is merged; record the run URL and the commit. You merge.

Approving this proposal does not approve creating the repo or pushing. Updating HQ's unverified `android.yml` template after a green run would be a separate governance change.

## 8. Alternatives considered

| Alternative | Why not |
|---|---|
| HQ `android.yml` template as it is | JDK 17, old action versions not pinned to a commit, and `setup-gradle`, which turns on caching by default |
| `gradle/actions` 6.5.0 (`e8fca55a592a1b6a1217db26eec54c8faaf5aceb`) | Its wrapper check is a sound substitute for ours, but one more action to trust and update |
| `actions/setup-java` 6.3.0 (`d1374f8ac74474200d16ef8ecee22c7ae7a51880`) | JDK 21 is already on the image |
| Emulator tests in CI | Out of scope for this proposal |
