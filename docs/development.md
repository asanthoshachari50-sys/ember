# Developing Ember

## Build the app

Use JDK 21, Android SDK Platform 37, Build Tools 37.0.0 and Node.js 24 or later. Set `JAVA_HOME` and `ANDROID_HOME` to the local installations. Run the following commands from the repository root.

```sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

For an existing Ember Dev installation, Android requires an APK signed by the same key. A debug build from another computer may have a different key.

| Build | Android application ID | Accessibility service |
| --- | --- | --- |
| Ember Dev | `dev.srinivasachari.ember.debug` | Ember Controls (Dev) |
| Ember | `dev.srinivasachari.ember` | Ember Controls |

## Test

```sh
node --test tests/*.test.mjs
./gradlew testDebugUnitTest
./gradlew lintRelease
```

The local tests include Robolectric checks of session approval, the home screen, microphone controls, timer and agent messages. The first run downloads the Android test runtime. To inspect the rendered views, set `EMBER_TEST_SCREENSHOTS` to an absolute output directory and run `./gradlew testDebugUnitTest --tests "*SessionReviewTest" --tests "*HomeScreenTest" --tests "*AgentBannerTest" --rerun-tasks`.

For device tests, use a dedicated device running Android 13 or later. Set `ANDROID_SERIAL` if multiple devices are connected.

```sh
./gradlew assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

The [local video benchmark](benchmark.md) runs without signing in to ChatGPT. For a live session, use an eligible account and keep sensitive information off screen.

## Test an installation

Run **Install published APKs** in GitHub Actions to check the downloads on clean Android 13 and 16 emulators. The workflow verifies the checksums, installs and launches both builds, and checks the upgrade from 1.3.0 when the emulator supports ARM translation. It stops at the welcome screen and does not grant microphone, screen-sharing or Accessibility access.

## Project layout

- `app/` contains Android setup, session controls, the widget, Quick Settings and tests.
- `kernel/service/` handles the Android overlay, input, microphone, video and WebRTC.
- `kernel/runtime/` handles the JavaScript session protocol and timing.
- `tests/` contains the Node.js protocol tests.

## Sign a release

Keep signing files outside the repository. Set `EMBER_KEY_DIR` (default `~/.local/share/ember`) to a folder containing a PKCS#12 keystore named `release.p12` with alias `ember` and a private, one-line `password` file. Keep the key for future updates.

Run `./scripts/release.sh` to test, shrink, sign and verify the APK. It writes `ember.apk` and `ember.apk.sha256` to `app/build/outputs/apk/release/`.
