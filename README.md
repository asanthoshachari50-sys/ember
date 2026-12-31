<p align="center">
  <picture>
    <source media="(max-width: 600px)" srcset="docs/cover-mobile.png">
    <img src="docs/cover.png" width="100%" alt="Ember · Voice control for Android. Developed by Amarambedu Santhosh.">
  </picture>
</p>

<p align="center">
  <a href="https://raw.githubusercontent.com/asanthoshachari50-sys/ember/downloads/Ember-1.4.0.apk"><img src="docs/download.svg" width="288" alt="Download Ember 1.4.0 Android APK"></a><br>
  <sub>Ember 1.4.0 · Android 13+ · <a href="https://github.com/asanthoshachari50-sys/ember/blob/downloads/SHA256SUMS.txt">SHA-256</a></sub>
</p>

<p align="center">
  <a href="https://raw.githubusercontent.com/asanthoshachari50-sys/ember/downloads/Ember-Dev-1.4.0.apk">Update Ember Dev</a> ·
  <a href="#get-started"><strong>Get started</strong></a> ·
  <a href="docs/screens/README.md">Screens</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="CHANGELOG.md">v1.4.0</a>
</p>

## Ember Lite · Android 8 and later

[**Download Ember Lite 1.0.0 APK**](https://raw.githubusercontent.com/asanthoshachari50-sys/ember/downloads/Ember-Lite-1.0.0.apk) · [How Lite works](lite/README.md)

Lite requests no Android permissions and needs no account. Pick a destination, type or dictate, then review the text. You send the message or place the call yourself. Lite has no Accessibility service, remote control or screen sharing. Keep Play Protect enabled and respect any device warning.

# About Ember

Ember lets you control Android by talking to ChatGPT. Say **“Open my calendar”** or **“Find the search button”** and follow the pointer as Ember opens apps, taps, scrolls and types for you.

Orange [status messages](docs/screens/README.md#agent-messages) sit at the top center of your screen without blocking taps or swipes.

## Get started

You’ll need a phone running **Android 13 or later** on a 32-bit or 64-bit ARM or x86 processor and a ChatGPT account with [Skydive access](https://openai.com/index/meet-skydive/). Availability depends on your plan and region.

Already have **Ember Dev**? [Update Ember Dev](https://raw.githubusercontent.com/asanthoshachari50-sys/ember/downloads/Ember-Dev-1.4.0.apk) to keep your sign-in and settings. If Android reports a package conflict, use the separate Ember installer below. [Installation help](docs/help.md#installation-and-sign-in)

1. [Download the Android APK](https://raw.githubusercontent.com/asanthoshachari50-sys/ember/downloads/Ember-1.4.0.apk). Open **Files → Downloads → Ember-1.4.0.apk** and tap **Install**. This signed release installs as **Ember**. You can keep Ember Dev installed.
2. Drag the orange dot across the pouch, tap **Next** and sign in with ChatGPT.
3. Tap **Enable app access**. Review the Android Accessibility prompt for **Ember Controls** or **Ember Controls (Dev)** if updating Dev.
4. Tap **Start** and review [**Allow app control?**](docs/screens/README.md#session-approval) Under **Start in**, choose Home, YouTube, Google Maps, Browser, WhatsApp, WhatsApp Business, Messages or Phone.
5. Tap **Allow for this session** and review Android’s microphone and screen-sharing prompts. When Ember is listening, ask it to open a chat, type a draft or find a contact.

Choosing an app opens its screen. It doesn’t send a message or place a call. [Learn how session approval works](docs/help.md#messages-and-calls).

For a quick test, choose **YouTube** and say **“Search for beginner guitar lessons.”** If the orange banner asks for a text field, tap the search box and repeat the request. Tap **Try saying** on Ember’s home screen to browse more examples before sharing.

## Privacy

**Approval lasts for one session and covers all supported apps.** The starting screen only decides where the session begins. Ember can use on-screen controls to open apps, type, send messages and start calls. It doesn’t ask you to approve every tap, so check the recipient and draft before asking it to send.

During a session, Ember shares your screen and microphone audio with OpenAI. This can include WhatsApp chats, messages and notifications. Android Accessibility lets Ember read the focused window and interact with apps. Keep sensitive information off screen.

- **Mute microphone** pauses audio input. Screen sharing and app control continue.
- **Stop** ends sharing and control. You can also stop from the notification or lock your phone.
- **Sessions end after 10 minutes.** Return to Ember to check the elapsed time.

Tap **How sharing works** before starting or open it from **•••** during a session. You can turn off Ember Controls at any time in Android Accessibility settings.

## Make it yours

| In the ••• menu | What you can do |
| --- | --- |
| **Agent text size** | Choose Standard, Large (default) or Extra large. Active messages resize immediately. |
| **Add Widget to Home** | Start a voice session from your home screen. |
| **Add to Quick Settings** | Use the Ember tile to start or stop a session. |

[Setup help](docs/help.md) · [Report a bug](https://github.com/asanthoshachari50-sys/ember/issues/new?template=01-bug.yml) · [Suggest a feature](https://github.com/asanthoshachari50-sys/ember/issues/new?template=02-feature.yml)

## Project

Developed by **Amarambedu Santhosh**. Ember is based on [Joyride](NOTICE.md) and is independent of OpenAI.

[Build and test](docs/development.md) · [Device benchmark](docs/benchmark.md) · [Credits](NOTICE.md) · [MIT license](LICENSE)
