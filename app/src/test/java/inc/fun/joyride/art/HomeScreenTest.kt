package inc.`fun`.joyride.art

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.TextView
import androidx.core.view.allViews
import inc.`fun`.joyride.AccessGuide
import inc.`fun`.joyride.R
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Exercise the real view hierarchy and the non-GL fallback without starting a voice session. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], qualifiers = "en-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeScreenTest {
    private fun context(width: Int, height: Int, scale: Float = 1f): Context {
        val app = RuntimeEnvironment.getApplication()
        val config = Configuration(app.resources.configuration).apply {
            screenWidthDp = width
            screenHeightDp = height
            fontScale = scale
        }
        return ContextThemeWrapper(app.createConfigurationContext(config), R.style.App)
    }

    private fun ViewGroup.render(name: String) {
        val config = resources.configuration
        val w = context.dp(config.screenWidthDp)
        val h = context.dp(config.screenHeightDp)
        measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
        layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)
        draw(canvas)
        System.getenv("EMBER_TEST_SCREENSHOTS")?.let { dir ->
            File(dir).mkdirs()
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        for (label in allViews.filterIsInstance<TextView>()) {
            val visible = generateSequence(label as View) { it.parent as? View }.all { it.visibility == View.VISIBLE }
            if (!visible || label.text.isEmpty()) continue
            val rect = Rect(0, 0, label.width, label.height)
            offsetDescendantRectToMyCoords(label, rect)
            val description = "$name / ${label.text} / $rect"
            assertTrue(description, rect.top >= 0 && rect.bottom <= h && rect.left >= 0 && rect.right <= w)
            assertTrue(description, label.height >= label.layout.height + label.compoundPaddingTop + label.compoundPaddingBottom)
        }
    }

    private fun ViewGroup.label(id: Int) = allViews.filterIsInstance<TextView>()
        .single { it.text.toString() == context.getString(id) }

    @Test fun homeTransitionsAndTimer() {
        var sessions = 0
        var toggles = 0
        var info = 0
        val home = HomeView(context(390, 780), { sessions++ }, {}, { info++ })
        home.show(false, false, "")
        home.render("idle")
        val example = home.label(R.string.try_saying).parent as View
        assertTrue(example.performClick())
        assertEquals(0, sessions)
        home.label(R.string.sharing_title).performClick()
        assertEquals(1, info)
        home.label(R.string.start).performClick()
        home.show(false, true, "")
        assertFalse(home.label(R.string.starting).isEnabled)
        assertEquals(View.GONE, example.visibility)
        home.render("starting")
        val base = SystemClock.elapsedRealtime() - 84000
        home.show(true, false, "Listening", startedAt = base, micMuted = false, toggleMute = { toggles++ })
        home.render("live")
        val timer = home.allViews.filterIsInstance<Chronometer>().single()
        assertEquals(base, timer.base)
        assertEquals(View.VISIBLE, timer.visibility)
        assertTrue(timer.text.toString(), timer.text.endsWith("01:24"))
        home.label(R.string.mute_microphone).performClick()
        home.show(true, false, "Microphone muted", startedAt = base, micMuted = true, toggleMute = { toggles++ })
        home.render("muted")
        assertEquals(base, timer.base)
        assertTrue(home.label(R.string.unmute_microphone).isActivated)
        home.label(R.string.unmute_microphone).performClick()
        assertEquals(2, toggles)
        home.label(R.string.stop).performClick()
        assertEquals(2, sessions)
        home.show(false, false, "")
        assertEquals(View.GONE, timer.visibility)
        assertEquals(View.VISIBLE, example.visibility)
        assertFalse(home.label(R.string.sharing_title).isActivated)
    }

    @Test fun compactHomeAndLargeText() {
        for (scale in listOf(1f, 1.5f, 2f)) {
            val home = HomeView(context(320, 540, scale), {}, {}, {})
            home.show(false, false, "")
            home.render("compact-$scale")
            home.show(true, false, "Microphone muted", startedAt = SystemClock.elapsedRealtime() - 84000L,
                micMuted = true, toggleMute = {})
            home.render("compact-live-$scale")
            assertTrue(home.label(R.string.unmute_microphone).height >= home.context.dp(48))
        }
    }

    @Test fun permissionGuideUsesTheDeviceProfileAndKeepsRetrySeparate() {
        for (profile in listOf(AccessGuide.ANDROID, AccessGuide.GALAXY_RECENT)) {
            val context = context(390, 780)
            val actions = mutableListOf<String>()
            val setup = SetupView(context, true, {}, { actions.add("access") }, {})
            fun guide(retry: Boolean) =
                setup.showAccessHelp(retry, { actions.add("info") }, { actions.add("help") }, profile)
            guide(false)
            setup.render("guide-$profile")
            assertEquals(profile, setup.allViews.filterIsInstance<AccessGuideView>().single().guide)
            setup.label(R.string.open_app_info).performClick()
            guide(true)
            assertFalse(setup.allViews.any { it is AccessGuideView })
            setup.label(R.string.open_accessibility).performClick()
            setup.label(R.string.still_blocked).performClick()
            assertEquals(listOf("info", "access", "help"), actions)
        }
    }

    @Test fun cancellationRestoresStartAndLeavesExamplesHiddenUntilTheMessageClears() {
        val context = context(390, 780)
        val home = HomeView(context, {}, {}, {})
        home.show(false, true, "")
        for (reason in listOf(R.string.sharing_cancelled, R.string.sharing_unavailable, R.string.microphone_required)) {
            home.show(false, false, context.getString(reason))
            home.render("recovery-" + context.resources.getResourceEntryName(reason))
            assertTrue(home.label(R.string.start).isEnabled)
            assertEquals(View.VISIBLE, home.label(reason).visibility)
            assertEquals(View.GONE, (home.label(R.string.try_saying).parent as View).visibility)
        }
        home.show(false, false, "")
        assertEquals(View.VISIBLE, (home.label(R.string.try_saying).parent as View).visibility)
    }
}
