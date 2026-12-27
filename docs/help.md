# Ember setup help

[Get started](../README.md#get-started) · [See the app](screens/README.md) · [Sharing and privacy](../README.md#privacy)

## Installation and sign-in

**I installed the APK. Where is Ember?**

Look for **Ember Dev** if you followed the [debug build instructions](development.md#build-the-app). If Android rejected an update, check that you built it with the same signing key as the installed copy.

**My account doesn’t have Skydive access.**

Ember needs a ChatGPT account with [Skydive access](https://openai.com/index/meet-skydive/). Availability depends on your plan and region. If you have access through another account, tap **Switch account or workspace**.

## Messages and calls

**What does “Allow for this session” cover?**

Ember can use the visible controls in supported apps to open a chat, type, tap Send or start a call. Approval applies across apps for the current session. Choosing **Start in → WhatsApp** picks the first screen only. Messages, notifications and any other visible information may be shared with OpenAI. If you don’t want that, choose **Cancel** before sharing.

**How can I check a message before sending?**

1. Tap **Start**, select a messaging app, review access and tap **Allow for this session**.
2. Approve Android’s prompts. Try asking **“Open my chat with Alex and type I’m on my way. Leave it as a draft.”**
3. Review the recipient and message yourself. If correct, ask Ember to send it or tap Send yourself.

**How do I start a call?**

Choose **Phone** to open the dialer, or choose **WhatsApp** for an in-app call. Ask Ember to find the contact. Check the name and number before asking it to tap the call button. Android and individual apps can require you to confirm, unlock a chat or grant permissions yourself. Microphone availability during a call depends on Android and the calling app.

**How do I end access?**

Tap **Stop**, tap the session notification or lock your phone. Stopping Ember doesn’t hang up an ongoing call or undo a sent message. Muting only pauses Ember’s microphone. A session ends after ten minutes and a new session always needs fresh approval. If you wait more than two minutes at the Android prompts, start again.

## Phone controls

**I can’t find Ember in Accessibility.**

Open Android **Settings → Accessibility**. On Samsung phones, look under **Installed apps**. Choose **Ember Controls** for Ember or **Ember Controls (Dev)** for Ember Dev. Review what the service can do before enabling it. If Ember says the service didn’t connect, return to Ember and tap **Start** again.

**Ember opens YouTube but doesn’t type my search.**

1. Check **••• → About Ember** for version **1.2.1** or later. If you have 1.2.0, [install the update](../README.md#get-started) over your existing copy.
2. Start a session. Try saying **“Open YouTube and search for beginner guitar lessons.”**
3. If YouTube opens without a cursor, tap the search box and say **“Type beginner guitar lessons.”** Ask Ember to press Search when you’re ready to submit.

Ember can type only in the current app’s focused field. It won’t type into passwords, unlock the device or approve permission prompts. If you switch apps during a request, repeat it in the intended field.

**My voice isn’t getting through.**

If Ember shows **Microphone muted**, tap **Unmute microphone**. If Android denied microphone access, review **Settings → Apps → Ember → Permissions → Microphone**. For a debug build, select **Ember Dev** instead.

**The orange messages are hard to read.**

Open **••• → Agent text size → Extra large**. You can do this during a session. Ember remembers your choice on this phone. [See an example message](screens/README.md#agent-messages).

**I muted the microphone. Why is the timer still running?**

Muting pauses audio input while screen sharing and app control continue. Tap **Stop**, use the notification or lock your phone to end the session. Check that Android’s screen-sharing indicator disappears.

## Report a problem

Open **••• → About Ember** to find the app version. Include that version, your phone model, Android version and the steps that led to the problem in a [bug report](https://github.com/asanthoshachari50-sys/ember/issues/new?template=01-bug.yml). Leave out sign-in links, codes and private information. Check any screenshots before you attach them.
