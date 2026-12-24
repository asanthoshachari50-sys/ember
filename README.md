![Ember by Amarambedu Santhosh. Design preview of the orange Start button, voice examples and live sharing timer.](docs/ember.png)

# Ember

Open your calendar, scroll a page or find a button by asking out loud. Ember uses ChatGPT to help you navigate Android. An on-screen pointer shows where Ember is working.

**Android 13+** · **32-bit and 64-bit ARM** · **Kotlin and Java** · [What's new](CHANGELOG.md) · [Android screens](docs/screens/README.md)

## Get started

You need a ChatGPT account with [Skydive access](https://openai.com/index/meet-skydive/). Availability depends on your plan and region.

1. [Build and install the APK](docs/development.md#build-the-app). For a debug build, look for **Ember Dev**.
2. Drag the orange dot across the pouch, tap **Next** and sign in with ChatGPT.
3. Tap **Enable app access**. Review the Accessibility prompt for **Ember Controls** or **Ember Controls (Dev)**. On Samsung phones, look under **Installed apps**.
4. Tap **Start** and review the microphone and screen-sharing prompts. Once connected, try saying “Open my calendar.”

## In the app

When the agent sends a status update, an [orange message](docs/screens/README.md#agent-messages) appears at the top center of the screen. It sits below the status bar and leaves taps and swipes available to the app underneath.

| To | Use |
| --- | --- |
| Change the agent’s text size | Open **••• → Agent text size**. Choose Standard, Large (default) or Extra large. |
| Browse voice examples | Tap **Try saying**. Examples stay on your phone and never start a session. |
| Start from your home screen | Open **•••** and choose **Add Widget to Home**. |
| Start or stop from Quick Settings | Choose **••• → Add to Quick Settings**, then use the Ember tile. |
| Check sharing time | Return to Ember during a session to see the elapsed time. |
| Pause voice input | Tap **Mute microphone**. Screen sharing and control continue. |
| End sharing and control | Tap the red **Stop** button, use the notification or lock your phone. |

## Privacy

During a session, Ember shares your screen and microphone audio with OpenAI. Accessibility lets Ember read the focused window, tap, scroll and type on your behalf. Avoid opening sensitive information while sharing. Sessions end automatically after ten minutes.

Tap **How sharing works** before starting, or find it under **•••** during a session. You can turn off Ember Controls in Android Accessibility settings at any time.

## Project

Developed by **Amarambedu Santhosh**. Ember is independent of OpenAI.

[Build and test](docs/development.md) · [Device benchmark](docs/benchmark.md) · [Credits and licenses](NOTICE.md) · [MIT license](LICENSE)
