# Ember setup help

[Get started](../README.md#get-started) · [See the app](screens/README.md) · [Sharing and privacy](../README.md#privacy)

## Installation and sign-in

**Google Play Protect blocked installation.**

Keep Play Protect enabled. The full app requests powerful access to read and control other apps. [Ember Lite](../lite/README.md) is a separate, limited app that requests no Android permissions. It opens searches and drafts for you to review. It cannot control the phone or send messages automatically. If your device blocks an APK, stop the installation.

**Which full app file should I download?**

| On your phone | Signed Android 13+ APK |
| --- | --- |
| First install or a package conflict | [Ember-1.4.0.apk](https://raw.githubusercontent.com/asanthoshachari50-sys/ember/downloads/Ember-1.4.0.apk) |
| Updating Ember Dev 1.3.0 or an earlier published Dev build | [Ember-Dev-1.4.0.apk](https://raw.githubusercontent.com/asanthoshachari50-sys/ember/downloads/Ember-Dev-1.4.0.apk) |

The two apps can coexist. Each stores its own settings and sign-in. End any active session before switching between them.

**Android says “App not installed.”**

1. Check **Settings → About phone → Android version**. Android 13 is the minimum because Ember uses the Android Accessibility input method. Check that you have enough free space to install the app.
2. Download the full APK and open it from **Files → Downloads**. If you downloaded source code or a ZIP file, use the APK link above instead. You can [verify the file checksum](https://github.com/asanthoshachari50-sys/ember/blob/downloads/SHA256SUMS.txt).
3. If Android mentions a conflicting package or incompatible update, keep your existing installation and use the other APK. Android requires the original signing certificate for an in-place update. Avoid uninstalling an app that contains settings you need.
4. If a device policy or security warning blocks installation, keep the protection in place. For a managed phone, ask your administrator. If the problem persists, include your phone model, Android version, APK filename and the complete installer message in a bug report.

**I installed the APK. Where is Ember?**

Look for **Ember** if you used the main download or **Ember Dev** if you followed the [debug build instructions](development.md#build-the-app). If Android rejected an update, check that you built it with the same signing key as the installed copy.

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

1. Check **••• → About Ember** for version **1.4.0** or later. [Choose the matching installer](#installation-and-sign-in) for your app.
2. Choose **Start → Start in → YouTube** and approve the session. Try saying **“Search for beginner guitar lessons.”**
3. If YouTube opens without a cursor, tap the search box and say **“Type beginner guitar lessons.”** Ask Ember to press Search when you’re ready to submit.

If the banner asks you to check the text and cursor, read the field before repeating the request. Ember can type only in the current app’s focused field. It won’t type into passwords, unlock the device or approve permission prompts. If you switch apps during a request, repeat it in the intended field.

**My voice isn’t getting through.**

If Ember shows **Microphone muted**, tap **Unmute microphone**. If Android denied microphone access, review **Settings → Apps → Ember → Permissions → Microphone**. For a debug build, select **Ember Dev** instead.

**The orange messages are hard to read.**

Open **••• → Agent text size → Extra large**. You can do this during a session. Ember remembers your choice on this phone. [See an example message](screens/README.md#agent-messages).

**I muted the microphone. Why is the timer still running?**

Muting pauses audio input while screen sharing and app control continue. Tap **Stop**, use the notification or lock your phone to end the session. Check that Android’s screen-sharing indicator disappears.

## Report a problem

Open **••• → About Ember** to find the app version. Include that version, your phone model, Android version and the steps that led to the problem in a [bug report](https://github.com/asanthoshachari50-sys/ember/issues/new?template=01-bug.yml). Leave out sign-in links, codes and private information. Check any screenshots before you attach them.
