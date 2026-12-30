package inc.`fun`.joyride

import android.app.Activity
import android.app.AlertDialog
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.edit
import androidx.core.view.allViews
import inc.`fun`.joyride.skydive.SkydiveForeground
import inc.`fun`.joyride.skydive.SkydiveWindows
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.util.ReflectionHelpers
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], qualifiers = "en-w390dp-h844dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SessionReviewTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val main get() = shadowOf(Looper.getMainLooper())
    private fun View.button(id: Int) = allViews.filterIsInstance<Button>().single { it.text == context.getString(id) }
    private val AlertDialog.root get() = window!!.decorView

    @Test fun dialogNamesTheRisksAndOnlyTheLocalButtonApproves() {
        Robolectric.buildActivity(Activity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.setTheme(R.style.App)
            val choices = mutableListOf<StartScreen>()
            var denials = 0
            val review = activity.sessionReview({ choices.add(it) }, { denials++ })
            review.show()
            main.idle()
            assertTrue(review.window!!.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            val views = review.root.allViews
            val copy = views.filterIsInstance<TextView>().map { it.text }.joinToString(" ")
            for (word in listOf("WhatsApp", "OpenAI", "microphone", "messages", "calls", "lock your phone"))
                assertTrue(word, copy.contains(word))
            val picker = views.filterIsInstance<Spinner>().single()
            assertEquals(StartScreen.HOME.ordinal, picker.selectedItemPosition)
            picker.setSelection(StartScreen.WHATSAPP.ordinal)
            main.idle()
            assertTrue(choices.isEmpty())
            val allow = review.root.button(R.string.approval_allow)
            assertTrue(allow.filterTouchesWhenObscured)
            capture(review.root)
            allow.performClick()
            allow.performClick()
            assertEquals(listOf(StartScreen.WHATSAPP), choices)
            assertEquals(0, denials)
            assertFalse(review.isShowing)
            assertNull(SkydiveForeground.active)
        }
    }

    @Test fun phoneAndMessagesOnlyOpenScreensWithNoNumberOrText() {
        val phone = StartScreen.PHONE.launchIntent(app)!!
        assertEquals(Intent.ACTION_DIAL, phone.action)
        assertNull(phone.data)
        assertNull(phone.extras)
        val sms = StartScreen.MESSAGES.launchIntent(app)!!
        assertEquals(Intent.ACTION_MAIN, sms.action)
        assertTrue(sms.selector!!.hasCategory(Intent.CATEGORY_APP_MESSAGING))
        assertNull(sms.data)
        assertNull(sms.extras)
        val browser = StartScreen.BROWSER.launchIntent(app)!!
        assertEquals(Intent.ACTION_MAIN, browser.action)
        assertTrue(browser.selector!!.hasCategory(Intent.CATEGORY_APP_BROWSER))
        assertNull(browser.data)
        assertNull(browser.extras)
        assertNull(StartScreen.MAPS.launchIntent(app))
        assertNull(StartScreen.YOUTUBE.launchIntent(app))
        assertNull(StartScreen.WHATSAPP.launchIntent(app))
        assertNull(StartScreen.BUSINESS.launchIntent(app))
        assertNull(StartScreen.from(Intent()))
        assertNull(StartScreen.from(Intent().putExtra(StartScreen.EXTRA, "arbitrary.package")))
        for (screen in StartScreen.entries)
            assertEquals(screen, StartScreen.from(Intent().putExtra(StartScreen.EXTRA, screen.name)))
    }

    @Test fun installedAppChoicesOpenOnlyTheMatchingLauncher() {
        val pm = shadowOf(app.packageManager)
        val launchers = mapOf(
            StartScreen.WHATSAPP to "com.whatsapp", StartScreen.BUSINESS to "com.whatsapp.w4b",
            StartScreen.YOUTUBE to "com.google.android.youtube", StartScreen.MAPS to "com.google.android.apps.maps"
        )
        for (pkg in launchers.values) {
            val launcher = ComponentName(pkg, "$pkg.TestLauncher")
            pm.addActivityIfNotPresent(launcher)
            pm.addIntentFilterForActivity(launcher, IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            })
        }
        for ((choice, pkg) in launchers) {
            val launch = choice.launchIntent(app)!!
            assertEquals(pkg, launch.component?.packageName)
            assertEquals(Intent.ACTION_MAIN, launch.action)
            assertNull(launch.data)
            assertNull(launch.extras)
        }
    }

    @Test fun backingOutNeverApproves() {
        Robolectric.buildActivity(Activity::class.java).setup().use { controller ->
            var denied = 0
            val review = controller.get().sessionReview({ fail("Unexpected approval") }, { denied++ })
            review.show()
            review.cancel()
            main.idle()
            assertEquals(1, denied)
            assertNull(SkydiveForeground.active)
        }
    }

    @Test
    @Config(qualifiers = "en-w320dp-h480dp-port-mdpi")
    fun compactPhoneAtDoubleTextSizeCanScrollToCancel() {
        RuntimeEnvironment.setFontScale(2f)
        Robolectric.buildActivity(Activity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.setTheme(R.style.App)
            var denied = false
            val review = activity.sessionReview({ fail("Unexpected approval") }, { denied = true })
            review.show()
            main.idle()
            val cancel = review.root.button(android.R.string.cancel)
            val scroll = cancel.parent.parent as ScrollView
            assertTrue(scroll.width <= 320 && scroll.height <= 480)
            scroll.scrollTo(0, scroll.getChildAt(0).height)
            assertTrue(scroll.scrollY > 0)
            val visible = Rect()
            assertTrue(cancel.getLocalVisibleRect(visible))
            assertEquals(cancel.height, visible.height())
            cancel.performClick()
            main.idle()
            assertTrue(denied)
        }
    }

    private fun withControls(test: () -> Unit) {
        app.getSharedPreferences("setup", Context.MODE_PRIVATE).edit {
            putBoolean("welcomed", true)
            putBoolean("finished", true)
        }
        app.getSharedPreferences("account", Context.MODE_PRIVATE).edit { putString("session", "test-only") }
        val service = Robolectric.buildService(SkydiveWindows::class.java).create()
        try {
            ReflectionHelpers.callInstanceMethod<Unit>(service.get(), "onServiceConnected")
            test()
        } finally { service.destroy() }
    }

    @Test fun unavailableAppAndAndroidCancellationBothKeepTheSessionOff() = withControls {
        shadowOf(app).grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            fun approve(screen: StartScreen) {
                val dialog = ShadowAlertDialog.getLatestAlertDialog()
                assertTrue(dialog.isShowing)
                dialog.root.allViews.filterIsInstance<Spinner>().single().setSelection(screen.ordinal)
                main.idle()
                dialog.root.button(R.string.approval_allow).performClick()
                main.idle()
            }
            activity.window.decorView.button(R.string.start).performClick()
            main.idle()
            approve(StartScreen.WHATSAPP)
            assertNull(shadowOf(activity).nextStartedActivityForResult)
            assertNull(shadowOf(app).nextStartedService)
            approve(StartScreen.PHONE)
            val firstPrompt = shadowOf(activity).nextStartedActivityForResult
            assertNull(shadowOf(app).nextStartedService)
            activity.activityResultRegistry.dispatchResult(firstPrompt.requestCode, Activity.RESULT_CANCELED, null)
            main.idle()
            assertNull(shadowOf(app).nextStartedService)
            activity.window.decorView.button(R.string.start).performClick()
            main.idle()
            approve(StartScreen.MESSAGES)
            val nextPrompt = shadowOf(activity).nextStartedActivityForResult
            assertNull(shadowOf(app).nextStartedService)
            activity.activityResultRegistry.dispatchResult(nextPrompt.requestCode, Activity.RESULT_OK, Intent())
            main.idle()
            // Only inspect the local launch request. No live service, app or network connection.
            val request = shadowOf(app).nextStartedService
            assertEquals(SkydiveForeground::class.java.name, request.component?.className)
            assertEquals(StartScreen.MESSAGES, StartScreen.from(request))
            assertNull(shadowOf(app).nextStartedService)
        }
    }

    @Test fun lockingDuringTheAndroidPromptDiscardsApproval() = withControls {
        shadowOf(app).grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.window.decorView.button(R.string.start).performClick()
            main.idle()
            ShadowAlertDialog.getLatestAlertDialog().root.button(R.string.approval_allow).performClick()
            main.idle()
            val prompt = shadowOf(activity).nextStartedActivityForResult
            shadowOf(activity.getSystemService(KeyguardManager::class.java)!!).setKeyguardLocked(true)
            activity.activityResultRegistry.dispatchResult(prompt.requestCode, Activity.RESULT_OK, Intent())
            main.idle()
            assertNull(shadowOf(app).nextStartedService)
            assertTrue(activity.window.decorView.button(R.string.start).isEnabled)
        }
    }

    @Test fun homeAndShortcutRequireReviewAgainAfterCancelAndRotation() = withControls {
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val start = controller.get().window.decorView.button(R.string.start)
            start.performClick()
            main.idle()
            val first = ShadowAlertDialog.getLatestAlertDialog()
            assertTrue(first.isShowing)
            first.root.button(android.R.string.cancel).performClick()
            main.idle()
            assertTrue(start.isEnabled)
            assertFalse(first.isShowing)
            assertNull(SkydiveForeground.active)
            val alias = Intent().setClassName(app.packageName, app.packageName + ".WidgetStart")
            controller.pause().newIntent(alias).resume()
            main.idle()
            val second = ShadowAlertDialog.getLatestAlertDialog()
            assertNotSame(first, second)
            assertTrue(second.isShowing)
            controller.recreate()
            main.idle()
            val third = ShadowAlertDialog.getLatestAlertDialog()
            assertNotSame(second, third)
            assertTrue(third.isShowing)
            assertNull(SkydiveForeground.active)
            third.cancel()
            main.idle()
            assertTrue(controller.get().window.decorView.button(R.string.start).isEnabled)
            assertNull(shadowOf(app).nextStartedService)
        }
    }

    private fun capture(root: View) {
        val dir = System.getenv("EMBER_TEST_SCREENSHOTS") ?: return
        File(dir).mkdirs()
        val picture = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(picture))
        File(dir, "session-review.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
