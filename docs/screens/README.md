# Ember on Android

These images come from Ember’s Android views rendered by Robolectric with the static artwork. The timer and microphone use simulated session states. On phones with OpenGL ES 3, Ember animates the pointer.

| Ready | Microphone muted | Compact phone at 200% text size |
| :---: | :---: | :---: |
| ![An orange Start button with the voice example “Open my calendar”](idle.png) | ![A red Stop button, elapsed sharing time and highlighted Unmute microphone action](muted.png) | ![Large text on a 320 × 540 dp screen with the timer on a separate line](compact-live-2.0.png) |

## Agent messages

![Orange banner at the top center reading “Opening your calendar”](agent-banner.png)

The example shows the default **Large** size on a 390 dp wide screen. Choose **••• → Agent text size** to change it. Ember saves the choice on the phone and applies it to active messages immediately.

## Check on a phone

- Ask Ember to open your calendar. When a status appears, check that it sits below the camera cutout and that you can tap through it. Repeat in landscape.
- At the largest display and font sizes, cycle through each voice example. Verify the text stays readable, and that swiping the page reaches every action.
- Cancel the microphone or screen-sharing prompt. Check that Start becomes available again and that sharing stays off.
- Start a session, return to Ember and mute the microphone. Check that the timer keeps counting and that **Unmute microphone** is highlighted.
- Rotate the phone and confirm the timer and microphone state stay the same. End the session with **Stop** and check that Android’s sharing indicator clears.

[Run the rendering tests](../development.md#test) · [Return to Ember](../../README.md)
