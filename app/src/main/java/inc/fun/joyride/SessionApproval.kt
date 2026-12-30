package inc.`fun`.joyride

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.lifecycle.ViewModel

/** The choice only selects a starting screen. Never supply a recipient, body or phone number. */
internal enum class StartScreen(val label: Int) {
    HOME(R.string.start_home),
    WHATSAPP(R.string.start_whatsapp),
    BUSINESS(R.string.start_business),
    MESSAGES(R.string.start_messages),
    PHONE(R.string.start_phone),
    YOUTUBE(R.string.start_youtube),
    MAPS(R.string.start_maps),
    BROWSER(R.string.start_browser);

    fun launchIntent(context: Context): Intent? = when (this) {
        HOME -> null
        WHATSAPP -> context.packageManager.getLaunchIntentForPackage("com.whatsapp")
        BUSINESS -> context.packageManager.getLaunchIntentForPackage("com.whatsapp.w4b")
        MESSAGES -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING)
        PHONE -> Intent(Intent.ACTION_DIAL)
        YOUTUBE -> context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
        MAPS -> context.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps")
        BROWSER -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
    }?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    companion object {
        const val EXTRA = "approvedStartScreen"
        fun from(intent: Intent) = entries.firstOrNull { it.name == intent.getStringExtra(EXTRA) }
    }
}

/** Main-thread state for one Start attempt. Survives rotation, never process death or another session. */
internal class SessionApproval : ViewModel() {
    var reviewing = false
        private set
    private var approved: StartScreen? = null
    private var expiresAt = 0L

    fun request() {
        reset()
        reviewing = true
    }

    fun allow(screen: StartScreen, now: Long = SystemClock.elapsedRealtime()): Boolean {
        if (!reviewing) return false
        reviewing = false
        approved = screen
        // Bound the time spent waiting for Android's microphone and projection prompts.
        expiresAt = now + 120_000L
        return true
    }

    fun valid(now: Long = SystemClock.elapsedRealtime()) = approved != null && now < expiresAt

    fun consume(now: Long = SystemClock.elapsedRealtime()): StartScreen? {
        val result = approved.takeIf { valid(now) }
        reset()
        return result
    }

    fun reset() {
        reviewing = false
        approved = null
        expiresAt = 0L
    }
}
