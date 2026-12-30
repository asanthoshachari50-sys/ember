package inc.`fun`.joyride.skydive

import android.accessibilityservice.InputMethod
import android.os.Bundle
import android.text.InputType
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import org.json.JSONObject

/** Commit one edit to the focused editor. Never use the clipboard or retry an uncertain edit. */
internal object SkydiveEditor {
    private const val plainKeys = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

    fun sensitive(type: Int) = when (type and (InputType.TYPE_MASK_CLASS or InputType.TYPE_MASK_VARIATION)) {
        0x81, 0x91, 0xe1, 0x12 -> true // password, visible password, web password, numeric password
        else -> false
    }

    // A Tab may advance the form, but must never activate Send, Go, or Done.
    fun navigation(key: String, options: Int): Int? {
        val action = options and EditorInfo.IME_MASK_ACTION
        return when (key.lowercase()) {
            "tab" -> EditorInfo.IME_ACTION_NEXT.takeIf {
                action == it || options and EditorInfo.IME_FLAG_NAVIGATE_NEXT != 0
            }
            "enter", "return" -> action.takeIf {
                options and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0 &&
                    (it == EditorInfo.IME_ACTION_NEXT || it == EditorInfo.IME_ACTION_PREVIOUS)
            }
            else -> null
        }
    }

    fun canEdit(node: AccessibilityNodeInfo) = node.isEditable ||
        node.actionList.any { it.id == AccessibilityNodeInfo.ACTION_SET_TEXT }

    // Only an explicit Enter (never Tab or a text insertion) may run a search.
    fun search(key: String, options: Int): Boolean =
        key.lowercase() in listOf("enter", "return", "search") &&
            options and EditorInfo.IME_MASK_ACTION == EditorInfo.IME_ACTION_SEARCH &&
            options and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0

    fun apply(ime: InputMethod?, target: SkydiveWindows.Target, params: JSONObject, text: String?): Boolean {
        if (text != null && (text.isEmpty() || text.length > 8192)) return false
        val chord = if (text == null) params.getString("key") else ""
        // A single physical letter may arrive as a key rather than text.
        // Apply the same editor, selection and password checks in either form.
        val insertion = text ?: chord.takeIf { it.length == 1 && it[0] in plainKeys }
        val guarded = params.optBoolean("require_selection")
        val info = ime?.currentInputEditorInfo?.takeIf { ime.currentInputStarted }
        if (info != null && (info.packageName != target.app || sensitive(info.inputType))) return false
        val connection = if (info != null) ime.currentInputConnection else null
        val node = target.editor
        if (node == null) {
            val binding = target.input ?: return false
            if (guarded || connection == null || info == null ||
                !binding.matches(target.id, info.packageName, info.inputType)) return false
            when {
                insertion != null -> connection.commitText(insertion, 1, null)
                search(chord, info.imeOptions) -> connection.performEditorAction(EditorInfo.IME_ACTION_SEARCH)
                else -> connection.performEditorAction(navigation(chord, info.imeOptions) ?: return false)
            }
            return true
        }
        // Refresh the exact editor observed in the app window. A second global
        // lookup can return a different node (or nothing) as a keyboard opens.
        if (!node.refresh() || node.windowId != target.id || node.packageName?.toString() != target.app ||
            !node.isEnabled || !node.isFocused || !canEdit(node) ||
            node.isPassword || sensitive(node.inputType)) return false
        val raw = node.text
        val existing = if (node.isShowingHintText) "" else raw?.toString().orEmpty()
        val start = minOf(node.textSelectionStart, node.textSelectionEnd)
        val end = maxOf(node.textSelectionStart, node.textSelectionEnd)
        // A visible placeholder is not content. Some search widgets advertise
        // SET_TEXT but report -1/-1 until the first character is inserted.
        val empty = node.isShowingHintText || (existing.isEmpty() &&
            ((start == 0 && end == 0) || (raw != null && start == -1 && end == -1)))
        val selected = existing.isNotEmpty() && start == 0 && end == existing.length
        if (guarded) {
            if (params.optBoolean("after_delete")) {
                if (!empty) return false
            } else if (!selected) {
                if (!empty) return false
                if (chord == "BackSpace" || chord == "Delete") return true
                if (insertion == null) return false
            }
        }
        if (insertion != null) {
            // A complete field update can return a real acceptance result.
            // IME commitText is asynchronous and cannot report a dropped edit.
            val direct = (empty || selected) &&
                node.actionList.any { it.id == AccessibilityNodeInfo.ACTION_SET_TEXT }
            if (!direct && connection != null) {
                connection.commitText(insertion, 1, null)
                return true
            }
            if (!empty && (raw == null || start < 0 || end > existing.length)) return false
            val result = if (empty) insertion else existing.replaceRange(start, end, insertion)
            val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, result)
            })
            if (ok && !empty && end < existing.length) select(node, start + insertion.length, start + insertion.length)
            return ok
        }
        if (chord == "ctrl+a") {
            if (empty || selected) return true
            if (existing.isEmpty()) return false
            if (connection != null && node.actionList.none { it.id == AccessibilityNodeInfo.ACTION_SET_SELECTION }) {
                connection.performContextMenuAction(android.R.id.selectAll)
                return true
            }
            return select(node, 0, existing.length)
        }
        if (connection == null || info == null) return false
        if (search(chord, info.imeOptions)) {
            connection.performEditorAction(EditorInfo.IME_ACTION_SEARCH)
            return true
        }
        if (chord.equals("tab", ignoreCase = true)) {
            val action = navigation(chord, info.imeOptions) ?: return false
            connection.performEditorAction(action)
            return true
        }
        val key = chord.substringAfterLast('+').lowercase()
        val code = when (key) {
            "backspace" -> KeyEvent.KEYCODE_DEL
            "delete" -> KeyEvent.KEYCODE_FORWARD_DEL
            "left" -> KeyEvent.KEYCODE_DPAD_LEFT
            "right" -> KeyEvent.KEYCODE_DPAD_RIGHT
            "up" -> KeyEvent.KEYCODE_DPAD_UP
            "down" -> KeyEvent.KEYCODE_DPAD_DOWN
            "home" -> KeyEvent.KEYCODE_MOVE_HOME
            "end" -> KeyEvent.KEYCODE_MOVE_END
            "enter", "return" -> {
                val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
                if (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0 &&
                    action in EditorInfo.IME_ACTION_GO..EditorInfo.IME_ACTION_PREVIOUS) {
                    connection.performEditorAction(action)
                    return true
                }
                KeyEvent.KEYCODE_ENTER
            }
            else -> return false
        }
        val meta = (if ("ctrl+" in chord) KeyEvent.META_CTRL_ON else 0) or
            (if ("shift+" in chord) KeyEvent.META_SHIFT_ON else 0)
        val now = android.os.SystemClock.uptimeMillis()
        for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP))
            connection.sendKeyEvent(KeyEvent(now, now, action, code, 0, meta))
        return true
    }

    private fun select(node: AccessibilityNodeInfo, start: Int, end: Int) =
        node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, start)
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, end)
        })
}
