# TODO-AND

A minimalist to-do app for Android. You can add, complete and delete items. The list stays on the device: the app does not request the INTERNET permission and backup is turned off, so the list does not move to a new phone.

This is a pilot project. **No licence is granted.**

## Details

- Android 10 (API 29) or newer. So far it has been tested only on an API 37 emulator.
- Kotlin, Jetpack Compose, MVVM.

## Build and test

You need JDK 21 and an Android SDK with platform 37.0 and build-tools 36.0.0. Automatic SDK download is off, so install these yourself first. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to the SDK.

```bash
./gradlew --no-daemon spotlessCheck :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
scripts/check-no-internet.sh app/build/outputs/apk/debug/app-debug.apk
```

Emulator tests need a running emulator:

```bash
./gradlew --no-daemon :app:connectedDebugAndroidTest
```

**Warning:** the connected tests uninstall the app when they finish, which **deletes the stored list**. Do not run them on a device that holds a list you want to keep.

Project documents are in [`docs/`](docs/).
