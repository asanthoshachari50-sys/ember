package inc.`fun`.joyride.skydive

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Insets
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.edit
import androidx.core.view.allViews
import androidx.core.view.children
import inc.`fun`.joyride.MainActivity
import inc.`fun`.joyride.R
import java.io.File
import java.time.Duration
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.shadows.ShadowPopupMenu
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render the same touch-through message that the accessibility overlay adds to the screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], qualifiers = "en-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AgentBannerTest {
    private fun withBanner(scale: Float = 1f, body: (FrameLayout, SkydiveAnnouncement, TextView) -> Unit) {
        Robolectric.buildActivity(Activity::class.java).setup().use { controller ->
            val activity = controller.get()
            val config = Configuration(activity.resources.configuration).apply { fontScale = scale }
            val context = activity.createConfigurationContext(config)
            val root = FrameLayout(activity)
            val banner = SkydiveAnnouncement(context, 6500)
            root.addView(banner, banner.topCenterParams(Insets.of(0, 32, 0, 0)))
            activity.setContentView(root)
            assertTrue(banner.isAttachedToWindow)
            body(root, banner, banner.children.filterIsInstance<TextView>().single())
        }
    }

    private fun FrameLayout.position(width: Int, height: Int) {
        measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
        layout(0, 0, width, height)
    }

    private fun FrameLayout.capture(file: String) {
        val dir = System.getenv("EMBER_TEST_SCREENSHOTS") ?: return
        File(dir).mkdirs()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xff171412.toInt())
        draw(canvas)
        File(dir, "$file.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun actionAppearsImmediatelyAtTopCenterAndAvoidsCutoutsWhenRotated() = withBanner { root, banner, text ->
        assertTrue(banner.show("Opening your calendar"))
        root.position(390, 180)
        assertEquals(22f, text.textSize, .1f)
        assertEquals(View.VISIBLE, banner.visibility)
        assertEquals(1f, banner.alpha, 0f)
        assertEquals(0f, banner.translationY, 0f)
        assertEquals(42, banner.top)
        assertEquals(195f, (banner.left + banner.right) / 2f, 1f)
        assertEquals(Gravity.CENTER_HORIZONTAL, text.gravity and Gravity.HORIZONTAL_GRAVITY_MASK)
        assertFalse(banner.isClickable || banner.isFocusable)
        root.capture("agent-banner")
        banner.layoutParams = banner.topCenterParams(Insets.of(58, 22, 0, 0))
        assertTrue(banner.show("Looking for your next appointment on Monday morning"))
        root.position(820, 320)
        assertEquals(32, banner.top)
        assertEquals(410f, (banner.left + banner.right) / 2f, 1f)
        assertTrue(banner.width <= 560 && banner.left >= 70 && banner.right <= 750)
        assertTrue(text.lineCount >= 2)
        root.capture("agent-landscape")
    }

    @Test fun textSizeChangesWhileVisibleAndPersistsForNewMessages() = withBanner { root, banner, text ->
        val settings = root.context.getSharedPreferences("setup", Context.MODE_PRIVATE)
        assertEquals(AgentTextSize.LARGE, settings.agentTextSize)
        assertTrue(banner.show("Finding the next alarm"))
        for (choice in AgentTextSize.entries) {
            settings.agentTextSize = choice
            shadowOf(Looper.getMainLooper()).idle()
            root.position(360, 640)
            assertEquals(choice.sp.toFloat(), text.textSize, .1f)
            assertEquals("Finding the next alarm", text.text.toString())
            assertTrue(text.lineCount in 1..3)
            assertEquals(choice, settings.agentTextSize)
        }
        settings.edit { putInt(AGENT_TEXT_SIZE, -1) }
        assertEquals(AgentTextSize.LARGE, settings.agentTextSize)
    }

    @Test fun incomingStatusesReplaceEachOtherWithoutBlinkingOrRebuildingRepeatedText() =
        withBanner { root, banner, text ->
            assertFalse(banner.show("   "))
            assertFalse(banner.show("x".repeat(8193)))
            assertTrue(banner.show("Looking for a date"))
            root.position(390, 780)
            val looper = shadowOf(Looper.getMainLooper())
            looper.idleFor(Duration.ofSeconds(4))
            root.position(390, 780)
            val before = text.layout
            repeat(30) { assertTrue(banner.show("  Looking for a date  ")) }
            assertSame(before, text.layout)
            assertFalse(text.isLayoutRequested)
            looper.idleFor(Duration.ofSeconds(3))
            assertEquals(View.VISIBLE, banner.visibility)
            assertTrue(banner.show("Calendar opened"))
            assertEquals("Calendar opened", text.text.toString())
            assertEquals(1f, banner.alpha, 0f)
            looper.idleFor(Duration.ofSeconds(7))
            assertEquals(View.INVISIBLE, banner.visibility)
            assertTrue(text.text.isEmpty())
        }

    @Test fun homeMenuSavesTheSelectedSizeWithoutStartingASession() {
        val app = RuntimeEnvironment.getApplication()
        val settings = app.getSharedPreferences("setup", Context.MODE_PRIVATE)
        settings.edit {
            putBoolean("welcomed", true)
            putBoolean("finished", true)
        }
        // Simulate the signed-in home screen in Robolectric's isolated application.
        app.getSharedPreferences("account", Context.MODE_PRIVATE).edit { putString("session", "test-only") }
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            val menuButton = activity.window.decorView.allViews.single {
                it.contentDescription == activity.getString(R.string.more_options)
            }
            assertTrue(menuButton.performClick())
            val menu = ShadowPopupMenu.getLatestPopupMenu().menu
            val item = (0 until menu.size()).map { menu.getItem(it) }.single {
                it.title == activity.getString(R.string.agent_text_size)
            }
            assertTrue(menu.performIdentifierAction(item.itemId, 0))
            val picker = ShadowAlertDialog.getLatestAlertDialog()
            assertEquals(AgentTextSize.LARGE.ordinal, picker.listView.checkedItemPosition)
            shadowOf(picker).clickOnItem(AgentTextSize.EXTRA_LARGE.ordinal)
            assertEquals(AgentTextSize.EXTRA_LARGE, settings.agentTextSize)
            assertNull(SkydiveForeground.active)
        }
    }

    @Test fun compactScreenHonorsLargeAndroidTypeAndPreservesSafeEdges() = withBanner(2f) { root, banner, text ->
        val settings = root.context.getSharedPreferences("setup", Context.MODE_PRIVATE)
        settings.agentTextSize = AgentTextSize.EXTRA_LARGE
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(banner.show("Opening Calendar"))
        root.position(320, 540)
        val expected = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 26f, text.resources.displayMetrics)
        assertEquals(expected, text.textSize, .1f)
        assertTrue(banner.left >= 12 && banner.right <= 308)
        assertTrue(banner.bottom < root.height)
        assertTrue(text.lineCount in 2..5)
        assertEquals(0, text.layout.getEllipsisCount(text.lineCount - 1))
        root.capture("agent-compact")
    }
}
