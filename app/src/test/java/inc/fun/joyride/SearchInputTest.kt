package inc.`fun`.joyride.skydive

import android.accessibilityservice.InputMethod
import android.accessibilityservice.InputMethod.AccessibilityInputConnection
import android.text.InputType
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.TextAttribute
import android.widget.EditText
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], shadows = [SearchInputTest.Keyboard::class, SearchInputTest.Connection::class])
class SearchInputTest {
    @Implements(InputMethod::class)
    class Keyboard {
        val editor = EditorInfo().apply {
            packageName = APP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_SEARCH
        }
        val connection: AccessibilityInputConnection = Shadow.newInstanceOf(AccessibilityInputConnection::class.java)
        @Implementation fun getCurrentInputStarted() = true
        @Implementation fun getCurrentInputEditorInfo() = editor
        @Implementation fun getCurrentInputConnection() = connection
    }

    @Implements(AccessibilityInputConnection::class)
    class Connection {
        val edits = mutableListOf<String>()
        val actions = mutableListOf<Int>()
        @Implementation fun commitText(text: CharSequence, position: Int, attributes: TextAttribute?) {
            assertEquals(1, position)
            assertNull(attributes)
            edits.add(text.toString())
        }
        @Implementation fun performEditorAction(action: Int) { actions.add(action) }
    }

    private val ime = Shadow.newInstanceOf(InputMethod::class.java)
    private val keyboard: Keyboard get() = Shadow.extract(ime)
    private val connection: Connection get() = Shadow.extract(keyboard.connection)
    private val field = AccessibilityNodeInfo().apply {
        packageName = APP
        isEnabled = true
        isFocused = true
        isEditable = true
        inputType = InputType.TYPE_CLASS_TEXT
        addAction(AccessibilityAction.ACTION_SET_TEXT)
        setTextSelection(-1, -1)
        shadowOf(this).setRefreshReturnValue(true)
    }
    private val id = field.windowId
    private val binding = SkydiveWindows.Binding(id, APP)
    private fun target() = editorTarget(id, APP, 90, field, binding)!!
    private fun key(name: String) = JSONObject().put("key", name)
    private val query = "தமிழ் పాటలు Café 🎶"

    @Test fun searchHintWithNoCaretUsesNativeSetTextOnce() {
        val input = EditText(RuntimeEnvironment.getApplication()).apply { hint = "Search YouTube" }
        field.text = input.hint
        field.isShowingHintText = true
        field.isEditable = false // Custom search controls may only advertise the action.
        shadowOf(field).setOnPerformActionListener { action, args -> input.performAccessibilityAction(action, args) }
        assertTrue(SkydiveEditor.apply(ime, target(), JSONObject(), query))
        assertEquals(query, input.text.toString())
        assertEquals(listOf(AccessibilityNodeInfo.ACTION_SET_TEXT), shadowOf(field).performedActions)
        assertTrue(connection.edits.isEmpty())
        assertTrue(connection.actions.isEmpty())
    }

    @Test fun typingIntoAChatDraftDoesNotTriggerTheSendAction() {
        val draft = "I’m on my way 👋"
        val chat = "com.whatsapp"
        keyboard.editor.packageName = chat
        keyboard.editor.imeOptions = EditorInfo.IME_ACTION_SEND
        field.packageName = chat
        field.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        field.text = "Message"
        field.isShowingHintText = true
        val entry = EditText(RuntimeEnvironment.getApplication())
        shadowOf(field).setOnPerformActionListener { action, args -> entry.performAccessibilityAction(action, args) }
        val target = editorTarget(id, chat, 90, field, SkydiveWindows.Binding(id, chat))!!
        assertTrue(SkydiveEditor.apply(ime, target, JSONObject(), draft))
        assertEquals(draft, entry.text.toString())
        assertEquals(listOf(AccessibilityNodeInfo.ACTION_SET_TEXT), shadowOf(field).performedActions)
        assertTrue(connection.actions.isEmpty())
        assertTrue(connection.edits.isEmpty())
    }

    @Test fun emptyEditorAcceptsSelectAllDeleteAndOneInsertionWithoutAKeyboard() {
        val input = EditText(RuntimeEnvironment.getApplication())
        field.text = ""
        shadowOf(field).setOnPerformActionListener { action, args -> input.performAccessibilityAction(action, args) }
        assertTrue(SkydiveEditor.apply(null, target(), key("ctrl+a"), null))
        assertTrue(SkydiveEditor.apply(null, target(), key("BackSpace").put("require_selection", true), null))
        val guarded = JSONObject().put("require_selection", true).put("after_delete", true)
        assertTrue(SkydiveEditor.apply(null, target(), guarded, query))
        assertEquals(query, input.text.toString())
        assertEquals(1, shadowOf(field).performedActions.size)
    }

    @Test fun insertPreservesSurroundingTextAndTheUtf16Caret() {
        val input = EditText(RuntimeEnvironment.getApplication()).apply { setText("a  b") }
        field.text = input.text.toString()
        field.setTextSelection(2, 2)
        shadowOf(field).setOnPerformActionListener { action, args -> input.performAccessibilityAction(action, args) }
        assertTrue(SkydiveEditor.apply(null, target(), JSONObject(), query))
        assertEquals("a $query b", input.text.toString())
        assertEquals(2 + query.length, input.selectionStart)
        assertEquals(input.selectionStart, input.selectionEnd)
    }

    @Test fun keyboardOnlySearchTypesOnceAndWaitsForExplicitEnter() {
        val active = editorTarget(id, APP, 90, null, binding)!!
        assertTrue(SkydiveEditor.apply(ime, active, JSONObject(), query))
        assertEquals(listOf(query), connection.edits)
        assertTrue(connection.actions.isEmpty())
        assertFalse(SkydiveEditor.apply(ime, active, key("Tab"), null))
        assertTrue(SkydiveEditor.apply(ime, active, key("Return"), null))
        assertEquals(listOf(EditorInfo.IME_ACTION_SEARCH), connection.actions)
        for (action in listOf(EditorInfo.IME_ACTION_SEND, EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_DONE,
            EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_ENTER_ACTION)) {
            keyboard.editor.imeOptions = action
            assertFalse(SkydiveEditor.apply(ime, active, key("Enter"), null))
        }
        assertEquals(1, connection.actions.size)
    }

    @Test fun plainKeyWorksInKeyboardOnlySearchWithoutSubmittingOrBypassingGuards() {
        val active = editorTarget(id, APP, 90, null, binding)!!
        assertTrue(SkydiveEditor.apply(ime, active, key("A"), null))
        assertTrue(SkydiveEditor.apply(ime, active, key("9"), null))
        assertFalse(SkydiveEditor.apply(ime, active, key("b").put("require_selection", true), null))
        assertFalse(SkydiveEditor.apply(ime, active, key("ctrl+q"), null))
        keyboard.editor.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        assertFalse(SkydiveEditor.apply(ime, active, key("c"), null))
        assertEquals(listOf("A", "9"), connection.edits)
        assertTrue(connection.actions.isEmpty())
    }

    @Test fun singleLetterCanUseAnEmptySearchFieldWithoutAKeyboard() {
        val input = EditText(RuntimeEnvironment.getApplication())
        field.text = ""
        shadowOf(field).setOnPerformActionListener { action, args -> input.performAccessibilityAction(action, args) }
        assertTrue(SkydiveEditor.apply(null, target(), key("M"), null))
        assertEquals("M", input.text.toString())
        assertEquals(1, shadowOf(field).performedActions.size)
    }

    @Test fun sameWindowTextConnectionCanHandleACustomEditorButNotAnOrdinaryButton() {
        field.isEditable = false
        field.removeAction(AccessibilityAction.ACTION_SET_TEXT)
        assertTrue(SkydiveEditor.apply(ime, target(), JSONObject(), query))
        field.inputType = InputType.TYPE_NULL
        assertFalse(SkydiveEditor.apply(ime, target(), JSONObject(), query))
        field.inputType = InputType.TYPE_CLASS_TEXT
        field.isEnabled = false
        assertFalse(SkydiveEditor.apply(ime, target(), JSONObject(), query))
        assertEquals(listOf(query), connection.edits)
    }

    @Test fun wrongWindowAppAndPasswordNeverReceiveText() {
        val match = editorTarget(id, APP, 90, null, binding)!!
        for (stale in listOf(match.copy(id = id + 1), match.copy(app = "other"),
            editorTarget(id, APP, 90, null, SkydiveWindows.Binding(id + 1, APP))!!)) {
            assertFalse(SkydiveEditor.apply(ime, stale, JSONObject(), query))
        }
        keyboard.editor.packageName = "other"
        assertFalse(SkydiveEditor.apply(ime, match, JSONObject(), query))
        keyboard.editor.packageName = APP
        keyboard.editor.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        assertFalse(SkydiveEditor.apply(ime, match, JSONObject(), query))
        assertFalse(SkydiveEditor.apply(ime, target(), JSONObject(), query))
        field.isPassword = true
        assertNull(editorTarget(id, APP, 90, field, binding))
        assertTrue(connection.edits.isEmpty())
        assertTrue(shadowOf(field).performedActions.isEmpty())
    }

    @Test fun unknownOrUnselectedContentAndLostFocusAreNotOverwritten() {
        val active = target()
        field.text = null
        assertFalse(SkydiveEditor.apply(null, active, JSONObject(), query))
        field.text = "old search"
        assertFalse(SkydiveEditor.apply(null, active, JSONObject(), query))
        field.setTextSelection(0, 3)
        assertFalse(SkydiveEditor.apply(ime, active, JSONObject().put("require_selection", true), query))
        field.isFocused = false
        assertFalse(SkydiveEditor.apply(ime, active, JSONObject(), query))
        field.isFocused = true
        shadowOf(field).setRefreshReturnValue(false)
        assertFalse(SkydiveEditor.apply(ime, active, JSONObject(), query))
        assertTrue(shadowOf(field).performedActions.isEmpty())
        assertTrue(connection.edits.isEmpty())
    }

    @Test fun rejectedActionIsNotReplayedAsKeystrokes() {
        field.text = ""
        shadowOf(field).setOnPerformActionListener { _, _ -> false }
        assertFalse(SkydiveEditor.apply(ime, target(), JSONObject(), query))
        assertEquals(1, shadowOf(field).performedActions.size)
        assertTrue(connection.edits.isEmpty())
    }

    companion object { const val APP = "com.google.android.youtube" }
}
