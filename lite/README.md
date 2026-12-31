# Ember Lite

[**Download the signed Android APK**](https://raw.githubusercontent.com/asanthoshachari50-sys/ember/downloads/Ember-Lite-1.0.0.apk) · [SHA-256](https://github.com/asanthoshachari50-sys/ember/blob/downloads/SHA256SUMS.txt)

Ember Lite is a separate Android 8+ app developed by Amarambedu Santhosh. It does not require an Ember or ChatGPT account. You can keep the full app installed.

1. Open the APK in **Files → Downloads**. Keep Play Protect enabled. If Android blocks the installation, respect the warning.
2. Choose YouTube, Maps, Web, WhatsApp, Messages or Phone.
3. Type or tap **Dictate**. Review the text before tapping the orange button.
4. Searches open through an app link or browser. Choose a recipient and send in the messaging app, or confirm a call in the dialer. WhatsApp must be installed for its draft action.

Lite has no Android permissions, Accessibility service, screen capture, remote agent or background recording. Dictation opens your phone’s speech service, which may process audio online. If unavailable, type instead. Each destination keeps a separate in-memory draft. Opening a destination passes that draft or query to the receiving app.

## Build

Use the [Android build tools](../docs/development.md) and run `./gradlew :lite:assembleDebug :lite:testDebugUnitTest :lite:lintRelease`. For signed builds set the same private signing environment variables as the full project and run `./gradlew :lite:assembleRelease`.

The flame and microphone artwork come from the Ember project. See [credits](../NOTICE.md) and [license](../LICENSE).
