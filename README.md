# <img src="docs/icon.svg" width="40" height="40" align="absmiddle" alt=""> Ember

Voice control for Android, developed by **A Srinivas Achari** from [Joyride](https://github.com/fundotinc/joyride). Ask Joy to open an app, scroll a page, or point out a button.

![Design preview of the orange Start button and greeting](docs/ember.png)

## Start a session

Ember requires an **ARM phone running Android 13 or later** and a ChatGPT account with [Skydive access](https://openai.com/index/meet-skydive/). Eligibility depends on your plan and region.

1. Open Ember, drag the orange dot across the foil pouch, and choose **Next**.
2. Sign in with ChatGPT in your browser.
3. Choose **Enable app access** and review the Android Accessibility prompt for **Ember Controls**. On Samsung Galaxy, look under **Installed apps**.
4. Tap the orange **Start** button. Review the microphone and screen-sharing prompts before continuing.

During a session, your screen and microphone audio are shared with OpenAI. Accessibility lets Joy read the focused window, tap, scroll, and type for you. Avoid opening sensitive information while sharing.

**Mute microphone** pauses audio while screen sharing and control continue. To end both, return to Ember and tap **Stop**, use the notification, or lock your phone. Sessions end automatically after ten minutes.

## Shortcuts

- Tap **How sharing works** on the home screen to review permissions.
- Tap **•••** or hold **Start** to add a widget or Quick Settings tile.
- During a voice session, mute or unmute directly on the home screen. The same option is in **•••**.

## Build and test

Use JDK 21, Android SDK Platform 37, Android Build Tools 37.0.0, and Node.js 24 or later. Set `JAVA_HOME` and `ANDROID_HOME` to your local installations.

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest lintRelease
node --test tests/*.test.mjs
```

Install `app/build/outputs/apk/debug/app-debug.apk` on a compatible device. The debug app is **Ember Dev** with **Ember Controls (Dev)**. The release package is `dev.srinivasachari.ember` and the debug package adds `.debug`. Both can be installed alongside Joyride.

With a test phone connected, set `ANDROID_SERIAL` and run `./gradlew connectedDebugAndroidTest`. The [device benchmark](docs/benchmark.md) works without a ChatGPT account.

## Sign a release

Keep signing files outside this repository. Set `EMBER_KEY_DIR` (default `~/.local/share/ember`) to a folder containing a PKCS#12 keystore named `release.p12` with alias `ember` and a private, one-line `password` file. Use the same signing key for future updates.

Run `./scripts/release.sh` to test, shrink, sign and verify the APK. It writes `ember.apk` and `ember.apk.sha256` to `app/build/outputs/apk/release/`.

## Credits

Ember is an independent fork of Joyride by [fun.inc](https://fun.inc/). It is independent of OpenAI. See the [MIT license](LICENSE), the [original setup artwork license](app/src/main/assets/licenses/nos-setup.txt), and the [changelog](CHANGELOG.md).
