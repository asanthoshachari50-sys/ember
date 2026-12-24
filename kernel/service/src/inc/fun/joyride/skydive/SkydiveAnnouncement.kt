package inc.`fun`.joyride.skydive

import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.CharacterStyle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.LinearInterpolator
import android.view.accessibility.AccessibilityManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import inc.`fun`.joyride.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

/** A transient message. Replacing the text starts a fresh reading interval. */
internal class SkydiveAnnouncement(context: Context, private val durationMs: Long,
    private val besideCursor: Boolean = false) : LinearLayout(context) {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()
    private val settings = if (besideCursor) null else context.getSharedPreferences("setup", Context.MODE_PRIVATE)
    private val sizeChanged = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == AGENT_TEXT_SIZE || key == null) updateTextSize()
    }
    private val words = TextView(context).apply {
        maxLines = 5
        ellipsize = TextUtils.TruncateAt.END
        if (besideCursor) {
            typeface = SkydiveBubble.typeface
        } else {
            typeface = Typeface.create(Typeface.DEFAULT, 600, false)
            gravity = Gravity.CENTER
            breakStrategy = LineBreaker.BREAK_STRATEGY_SIMPLE
            hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
        }
        setTextColor(SkydiveBubble.ink)
        includeFontPadding = false
    }
    private lateinit var bubble: SkydiveBubble
    private var dots: ValueAnimator? = null

    // Change only the paint of the existing glyphs. Their advances and baseline stay fixed.
    private class Dot : CharacterStyle() {
        var opacity = 255
        override fun updateDrawState(paint: TextPaint) { paint.alpha = opacity }
    }

    private fun showConnecting(value: String) {
        val text = SpannableString(value)
        val marks = List(3) { i ->
            val start = value.length - 3 + i
            Dot().also { text.setSpan(it, start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        }
        words.text = text
        dots = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1050L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { animation ->
                marks.forEachIndexed { i, dot ->
                    val phase = animation.animatedFraction - i * 0.18
                    dot.opacity = (166 + 89 * cos(2 * PI * phase)).roundToInt()
                }
                words.invalidate()
            }
            start()
        }
    }

    private var fading = false
    private val expiry = Runnable { if (besideCursor) fadeOut() else dismiss() }

    init {
        visibility = INVISIBLE
        gravity = Gravity.CENTER_VERTICAL
        updateTextSize()
        if (!besideCursor) addView(ImageView(context).apply {
            setImageResource(R.drawable.cursor)
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }, dp(24), dp(24))
        addView(words, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            if (!besideCursor) marginStart = dp(8)
        })
    }

    private fun updateTextSize() {
        words.textSize = settings?.agentTextSize?.sp?.toFloat() ?: SkydiveBubble.TEXT_SIZE
        bubble = SkydiveBubble(resources.displayMetrics.density, words.paint)
        background = bubble
        words.setLineSpacing(bubble.lineGap.toFloat(), 1f)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        settings?.registerOnSharedPreferenceChangeListener(sizeChanged)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateTextSize()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // Keep a readable line length in landscape and on tablets.
        val width = if (!besideCursor && MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.AT_MOST)
            MeasureSpec.makeMeasureSpec(minOf(MeasureSpec.getSize(widthMeasureSpec), dp(560)), MeasureSpec.AT_MOST)
        else widthMeasureSpec
        super.onMeasure(width, heightMeasureSpec)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        bubble.fit(words.lineCount, height)
    }

    fun show(value: String, persistent: Boolean = false): Boolean {
        if (!isAttachedToWindow || value.length > 8192) return false
        val message = value.trim()
        if (message.isEmpty()) return false
        // A new message can arrive while its predecessor is fading out.
        if (fading) {
            animate().cancel()
            fading = false
            alpha = 1f
        }
        // A repeated status renews the reading interval without laying out the overlay again.
        if (besideCursor || !TextUtils.equals(words.text, message)) {
            dots?.cancel()
            dots = null
            if (besideCursor && persistent && message.endsWith("...") && ValueAnimator.areAnimatorsEnabled()) {
                showConnecting(message)
            } else words.text = message
        }
        if (visibility != VISIBLE) visibility = VISIBLE
        removeCallbacks(expiry)
        if (!persistent) {
            val timeout = if (besideCursor) durationMs else readingTime(message.length)
            postDelayed(expiry, timeout)
        }
        return true
    }

    private fun readingTime(length: Int): Long {
        val base = maxOf(durationMs, minOf(12_000L, length * 70L))
        val manager = context.getSystemService(AccessibilityManager::class.java) ?: return base
        return manager.getRecommendedTimeoutMillis(base.toInt(), AccessibilityManager.FLAG_CONTENT_TEXT).toLong()
    }

    fun fadeOut() {
        if (visibility != VISIBLE || fading) return
        fading = true
        removeCallbacks(expiry)
        animate().alpha(0f).setDuration(160).withEndAction { dismiss() }.start()
    }

    fun dismiss() {
        if (visibility != VISIBLE) return
        removeCallbacks(expiry)
        dots?.cancel()
        dots = null
        animate().cancel()
        visibility = INVISIBLE
        fading = false
        alpha = 1f
        words.text = null
    }

    override fun onDetachedFromWindow() {
        settings?.unregisterOnSharedPreferenceChangeListener(sizeChanged)
        dismiss()
        super.onDetachedFromWindow()
    }
}
