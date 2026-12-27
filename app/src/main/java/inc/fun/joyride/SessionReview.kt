package inc.`fun`.joyride

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import inc.`fun`.joyride.art.dp
import inc.`fun`.joyride.art.pill

/** Local review before either Android permission prompt. No remote session exists yet. */
internal fun Activity.sessionReview(allow: (StartScreen) -> Unit, cancel: () -> Unit): AlertDialog {
    val panel = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(16), dp(22), dp(10))
    }
    fun row(view: View, gap: Int) {
        panel.addView(view, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(gap) })
    }
    fun copy(id: Int, gap: Int, size: Float = 16f, weight: Int = 400, color: Int = 0xffe7dfd9.toInt()) =
        TextView(this).apply {
            setText(id)
            setTextColor(color)
            textSize = size
            typeface = Typeface.create(Typeface.DEFAULT, weight, false)
            setLineSpacing(dp(2).toFloat(), 1f)
            row(this, gap)
        }
    val accent = getColor(R.color.ember_link)
    copy(R.string.approval_duration, 0, 12f, 700, accent)
    copy(R.string.approval_title, 8, 25f, 700, -1).isAccessibilityHeading = true
    copy(R.string.approval_control, 14)
    copy(R.string.approval_privacy, 12)
    copy(R.string.approval_stop, 12, 15f, 500, accent)
    val label = copy(R.string.start_in, 20, 14f, 600)
    val choices = StartScreen.entries.map { getString(it.label) }
    val picker = Spinner(this, Spinner.MODE_DIALOG).apply {
        id = View.generateViewId()
        label.labelFor = id
        prompt = label.text
        minimumHeight = dp(52)
        filterTouchesWhenObscured = true
        adapter = object : ArrayAdapter<String>(this@sessionReview, android.R.layout.simple_spinner_item, choices) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup) =
                TextView(context).apply {
                    text = getItem(position)
                    textSize = 17f
                    setTextColor(-1)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(4), dp(8), dp(4), dp(8))
                    setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, android.R.drawable.arrow_down_float, 0)
                }
        }.also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(0xff302a26.toInt())
            setStroke(dp(1), 0xff655344.toInt())
        }
        setPadding(dp(12), 0, dp(12), 0)
    }
    row(picker, 5)
    val dialog = AlertDialog.Builder(this)
        .setView(ScrollView(this).apply { addView(panel, MATCH_PARENT, WRAP_CONTENT) })
        .setOnCancelListener { cancel() }
        .create()
    dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    row(pill(getString(R.string.approval_allow)) {
        if (dialog.isShowing) {
            val chosen = StartScreen.entries.getOrNull(picker.selectedItemPosition) ?: return@pill
            dialog.dismiss()
            allow(chosen)
        }
    }, 20)
    row(pill(getString(android.R.string.cancel), primary = false) { dialog.cancel() }, 6)
    return dialog
}
