package inc.`fun`.joyride.skydive

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.InputMethod
import android.app.KeyguardManager
import android.content.Intent
import android.os.PowerManager
import android.text.InputType
import android.view.View
import android.view.WindowManager
import android.view.accessibility.*
import android.view.inputmethod.EditorInfo
import inc.`fun`.joyride.MainActivity
import inc.`fun`.joyride.StartWidget
import java.lang.ref.WeakReference

class SkydiveWindows : AccessibilityService() {
    companion object {
        // Android owns the bound service. Never retain it or its overlay after disconnect.
        private var bound: WeakReference<SkydiveWindows>? = null
        val instance: SkydiveWindows? get() = bound?.get()
    }
    override fun onServiceConnected() {
        bound = WeakReference(this)
        // Restore the widget if Android killed the process during a session.
        StartWidget.refresh(this)
        MainActivity.update()
    }
    private fun disconnect() {
        dismissEndAlert()
        binding = null
        if (instance !== this) return
        bound = null
        SkydiveForeground.active?.end()
        MainActivity.update()
    }
    override fun onUnbind(intent: Intent): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }
    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }
    override fun onInterrupt() { SkydiveForeground.active?.end() }
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val active = SkydiveForeground.active ?: return
        if (event.eventType == AccessibilityEvent.TYPE_TOUCH_INTERACTION_START) active.interruptInput()
        active.observe()
    }

    // The non-interactive pill outlives the foreground session.
    private var endAlert: View? = null

    internal fun dismissEndAlert() {
        val banner = endAlert ?: return
        endAlert = null
        if (banner.parent != null) getSystemService(WindowManager::class.java)?.removeViewImmediate(banner)
    }

    internal fun keepEndPill(pill: View, durationMs: Long) {
        dismissEndAlert()
        endAlert = pill
        pill.postDelayed({ if (endAlert === pill) dismissEndAlert() }, durationMs)
    }

    // Some editors expose an input connection but no editable node, even with a view tree.
    // A new input session retires old pictures, even for two fields in the same window.
    class Binding(val window: Int, val app: String) {
        fun matches(id: Int, pkg: String?, type: Int) =
            window == id && app.isNotBlank() && app == pkg &&
                type and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT && !SkydiveEditor.sensitive(type)
    }
    private var binding: Binding? = null

    internal fun clearBinding() { binding = null }

    override fun onCreateInputMethod() = object : InputMethod(this) {
        override fun onStartInput(attribute: EditorInfo, restarting: Boolean) {
            super.onStartInput(attribute, restarting)
            val active = SkydiveForeground.active ?: return
            val window = windows.firstOrNull { it.isFocused }
            // A search activity can start its keyboard before becoming active.
            // Check active state at use time, never authorize a background window.
            binding = if (window?.type == AccessibilityWindowInfo.TYPE_APPLICATION && attribute.packageName != null)
                Binding(window.id, attribute.packageName) else null
            active.observe()
        }
        override fun onFinishInput() {
            super.onFinishInput()
            binding = null
            SkydiveForeground.active?.observe()
        }
    }

    data class Target(val id: Int, val app: String, val keyboard: Int?, val editor: AccessibilityNodeInfo?,
                      val input: Binding? = null)
    fun target(): Target? {
        if (instance !== this || getSystemService(KeyguardManager::class.java)!!.isKeyguardLocked ||
            !getSystemService(PowerManager::class.java)!!.isInteractive) return null
        val all = windows
        val focused = all.firstOrNull { it.isFocused } ?: return null
        if (focused.displayId != 0) return null
        if (binding?.window != focused.id) binding = null
        val root = focused.root
        // A system window must identify itself through its tree, never a stale editor binding.
        if (focused.type != AccessibilityWindowInfo.TYPE_APPLICATION && root == null) return null
        val input = binding?.takeIf { bound ->
            val ime = inputMethod ?: return@takeIf false
            val info = ime.currentInputEditorInfo ?: return@takeIf false
            focused.type == AccessibilityWindowInfo.TYPE_APPLICATION && focused.isActive &&
                ime.currentInputStarted && ime.currentInputConnection != null &&
                bound.matches(focused.id, info.packageName, info.inputType)
        }
        val pkg = if (root == null) input?.app else root.packageName?.toString()
        if (pkg == null || pkg == packageName || !navigationAllowed(focused.type, pkg, root)) return null
        val keyboard = all.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }?.id
        val field = root?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: if (root != null && (keyboard != null || input != null))
                findFocus(AccessibilityNodeInfo.FOCUS_INPUT) else null
        return editorTarget(focused.id, pkg, keyboard, field, input)
    }
}

// A toolbar or custom search UI can expose a whole hierarchy but no editable
// child. Only the same active window's verified keyboard can fill that gap.
internal fun editorTarget(id: Int, app: String, keyboard: Int?, field: AccessibilityNodeInfo?,
                          input: SkydiveWindows.Binding?): SkydiveWindows.Target? {
    if (field != null && (field.isPassword || SkydiveEditor.sensitive(field.inputType))) return null
    val bound = input?.takeIf { it.window == id && it.app == app }
    if (field == null) return SkydiveWindows.Target(id, app, keyboard, null, bound)
    val valid = field.windowId == id && field.packageName?.toString() == app && field.isFocused && field.isEnabled
    val editor = valid && SkydiveEditor.canEdit(field)
    val custom = valid && field.inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT
    return SkydiveWindows.Target(id, app, keyboard, field.takeIf { editor }, bound.takeIf { editor || custom })
}

// Match specific panel contents because System UI also owns confirmation dialogs.
private val systemPanelIds = listOf(
    "notification_stack_scroller", "qs_panel", "quick_settings_panel",
    "volume_panel_expand_view_contents"
)

private fun AccessibilityNodeInfo.isNavigationPanel(): Boolean {
    if (systemPanelIds.any { findAccessibilityNodeInfosByViewId("com.android.systemui:id/$it").isNotEmpty() })
        return true

    // Compose exposes VolumePanel on a virtual node that Android's ID search can miss.
    // Look only near the root so unrelated dialogs never require a full tree walk.
    val pending = ArrayDeque<AccessibilityNodeInfo>()
    pending.add(this)
    var remaining = 24
    while (pending.isNotEmpty()) {
        val node = pending.removeFirst()
        if (node.viewIdResourceName == "com.android.systemui:id/VolumePanel") return true
        for (i in 0 until minOf(node.childCount, remaining)) {
            remaining--
            node.getChild(i)?.let(pending::addLast)
        }
    }
    return false
}

internal fun navigationAllowed(type: Int, pkg: String, root: AccessibilityNodeInfo?): Boolean {
    if (type != AccessibilityWindowInfo.TYPE_APPLICATION && type != AccessibilityWindowInfo.TYPE_SYSTEM) return false
    return when (pkg) {
        "com.android.systemui" -> root?.isNavigationPanel() == true
        "com.android.permissioncontroller", "com.google.android.permissioncontroller",
        "com.android.packageinstaller", "com.google.android.packageinstaller" -> false
        else -> type == AccessibilityWindowInfo.TYPE_APPLICATION
    }
}
