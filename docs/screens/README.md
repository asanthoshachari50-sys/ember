# Ember on Android

[Get started](../../README.md#get-started) · [Session approval](#session-approval) · [Messages](#agent-messages) · [Setup help](../help.md)

![Ember design preview with the orange Start button and the red Stop button during a session](../ember.png)

## Home screen

The design preview above shows the orange **Start** button and the red **Stop** button. During a session, the timer shows how long you’ve been sharing. Muting the microphone leaves the timer running.

<p align="center">
  <a href="idle.png"><img src="idle.png" width="218" alt="Ready to start with the example “Open my calendar”"></a>
  <a href="muted.png"><img src="muted.png" width="218" alt="Microphone muted with elapsed sharing time and the Unmute microphone button"></a>
  <a href="compact-live-2.0.png"><img src="compact-live-2.0.png" width="258" alt="A compact phone at 200% text size with the timer on a separate line"></a>
</p>

These Android views show Ember ready to start, a muted session and a compact phone at 200% text size. Robolectric renders them with static artwork and simulated session states. On phones with OpenGL ES 3, Ember animates the pointer.

## Session approval

![App control review with WhatsApp selected and separate Allow for this session and Cancel buttons](session-review.png)

**Start in** picks the first screen. Opening WhatsApp or Phone doesn’t send a message or place a call. Approval lets Ember use on-screen controls across supported apps for up to ten minutes. [How to check a draft and end access](../help.md#messages-and-calls).

## Agent messages

![Orange banner at the top center reading “Opening your calendar”](agent-banner.png)

The example shows the default **Large** size on a 390 dp wide screen. Choose **••• → Agent text size** to change it. Ember saves the choice on the phone and applies it to active messages immediately.

## Check on a phone

- Ask Ember to open your calendar. When a status appears, check that it sits below the camera cutout and that you can tap through it. Repeat in landscape.
- At the largest display and font sizes, cycle through each voice example. Verify the text stays readable, and that swiping the page reaches every action.
- Tap **Start** from the app, the widget and Quick Settings. Each time, tap **Cancel** on the review screen. Confirm that no target app opens and no sharing indicator appears.
- Cancel the microphone or screen-sharing prompt. Check that Start becomes available again and that sharing stays off.
- Start a session, return to Ember and mute the microphone. Check that the timer keeps counting and that **Unmute microphone** is highlighted.
- Rotate the phone and confirm the timer and microphone state stay the same. End the session with **Stop** and check that Android’s sharing indicator clears.

[Run the rendering tests](../development.md#test) · [Return to Ember](../../README.md)
