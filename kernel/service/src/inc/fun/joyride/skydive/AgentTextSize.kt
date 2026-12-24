package inc.`fun`.joyride.skydive

import android.content.SharedPreferences
import androidx.core.content.edit
import inc.`fun`.joyride.R

/** Sizes are in sp so Android's font-size preference is still applied. */
internal enum class AgentTextSize(val sp: Int, val label: Int) {
    STANDARD(18, R.string.agent_size_standard),
    LARGE(22, R.string.agent_size_large),
    EXTRA_LARGE(26, R.string.agent_size_extra_large)
}

internal const val AGENT_TEXT_SIZE = "agent_text_size"
internal var SharedPreferences.agentTextSize: AgentTextSize
    get() {
        val size = getInt(AGENT_TEXT_SIZE, AgentTextSize.LARGE.sp)
        return AgentTextSize.entries.firstOrNull { it.sp == size } ?: AgentTextSize.LARGE
    }
    set(value) = edit { putInt(AGENT_TEXT_SIZE, value.sp) }
