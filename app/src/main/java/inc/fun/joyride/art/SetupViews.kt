// Adapted for Skydroid from nOS setup. Copyright 2026 Fun Limited Liability Company.
// Modified for Ember by Amarambedu Santhosh.
// SPDX-License-Identifier: Apache-2.0
package inc.`fun`.joyride.art

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.Context
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.text.LineBreaker
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.text.style.CharacterStyle
import android.view.Gravity
import android.view.accessibility.AccessibilityNodeInfo
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.OvershootInterpolator
import android.widget.*
import inc.`fun`.joyride.AccessGuide
import inc.`fun`.joyride.R
import kotlin.math.roundToInt

internal fun Context.dp(value: Int) = (resources.displayMetrics.density * value).roundToInt()
private val ink = 0xffe6e6e6.toInt()
private val muted = 0xffa1a1a6.toInt()

// MainActivity already accounts for the system bars and display cutout.
private fun View.setPagePadding(top: Int = 0) {
    val side = context.dp(30)
    setPadding(side, top, side, context.dp(24))
}

private fun Context.label(words: CharSequence, size: Int = 15, color: Int = muted, weight: Int = 500) =
    TextView(this).apply {
        text = words
        textSize = size.toFloat()
        gravity = Gravity.CENTER
        includeFontPadding = false
        setTextColor(color)
        setLineSpacing(dp(2).toFloat(), 1f)
        typeface = Typeface.create(Typeface.DEFAULT, weight, false)
        breakStrategy = LineBreaker.BREAK_STRATEGY_BALANCED
    }

private fun Context.title(words: CharSequence) = label(words, 24, ink).apply {
    letterSpacing = -.008f
    isAccessibilityHeading = true
    minimumHeight = lineHeight
}

internal fun Context.pill(words: String, primary: Boolean = true, tap: () -> Unit) =
    object : Button(this) {
        override fun setPressed(pressed: Boolean) {
            super.setPressed(pressed)
            val scale = if (pressed) .97f else 1f
            animate().scaleX(scale).scaleY(scale).alpha(if (pressed) .85f else 1f)
                .setInterpolator(if (pressed) null else OvershootInterpolator())
                .setDuration(if (pressed) 80 else 200).start()
        }
    }.apply {
        text = words
        isAllCaps = false
        textSize = 17f
        letterSpacing = 0f
        includeFontPadding = false
        gravity = Gravity.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, 600, false)
        minimumHeight = dp(60)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        filterTouchesWhenObscured = true
        stateListAnimator = null
        setTextColor(if (primary) context.getColor(R.color.ember_ink) else ink)
        background = GradientDrawable().apply {
            cornerRadius = dp(100).toFloat()
            setColor(if (primary) context.getColor(R.color.ember_orange) else 0xff262626.toInt())
        }
        setOnClickListener { tap() }
    }

private fun Context.supportsArt() =
    getSystemService(ActivityManager::class.java)!!.deviceConfigurationInfo.reqGlEsVersion >= 0x30000

private fun Context.still() = ImageView(this).apply {
    setImageResource(R.drawable.cursor)
    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
}

/** Keep the pouch, floor and landing point fixed while Ember’s introduction fades in. */
internal class WelcomeView(context: Context, opened: Boolean, private val next: () -> Unit) :
    LinearLayout(context), SkyView.Listener {
    private fun introLine(text: CharSequence) = context.title(text).apply {
        visibility = INVISIBLE
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }

    // The last phrase pulses from orange toward white.
    private val glow = object : CharacterStyle() {
        var light = 1f

        override fun updateDrawState(paint: TextPaint) {
            val accent = SetupTokens.COLOR_TEAR_DOT
            fun tint(channel: Int) = (channel + (255 - channel) * .38f * light).toInt()
            paint.color = Color.rgb(tint(Color.red(accent)), tint(Color.green(accent)), tint(Color.blue(accent)))
            val shadow = Color.argb((145 * light).toInt(), Color.red(accent), Color.green(accent), Color.blue(accent))
            paint.setShadowLayer(.16f * paint.textSize, 0f, 0f, shadow)
        }
    }
    private val greeting = introLine(context.getString(R.string.greeting))
    private val description = introLine(SpannableStringBuilder()
        .append("Ask me to open an app, scroll a page or ")
        .append("point something out.", glow, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE))
    private val pulse = ValueAnimator.ofFloat(1f, 0f).apply {
        duration = 1600L
        repeatMode = ValueAnimator.REVERSE
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener {
            glow.light = it.animatedValue as Float
            description.invalidate()
        }
    }
    private val copy = LinearLayout(context).apply {
        orientation = VERTICAL
        setPadding(context.dp(20), 0, context.dp(20), 0)
        addView(greeting, MATCH_PARENT, WRAP_CONTENT)
        addView(description, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(24) })
    }
    private val words = ScrollView(context).apply {
        visibility = INVISIBLE
        addView(copy)
    }
    private val hint = context.label(context.getString(R.string.open_package)).apply {
        minimumHeight = context.dp(48)
        gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
    }
    private val action = context.pill("Next", tap = next).apply { visibility = INVISIBLE }
    private val still = context.still()
    private var art: SkyView? = null
    private var ready = false
    var unwrapped = opened
        private set

    private val stage = object : FrameLayout(context) {
        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            super.onLayout(changed, l, t, r, b)
            val gap = minOf(height / 10, context.dp(37))
            val y = maxOf(height / 4 + gap, minOf((this@WelcomeView.height - greeting.lineHeight) / 2,
                height - copy.height - gap))
            words.layout(0, y, width, minOf(height - context.dp(10), y + copy.height))
            val size = minOf(context.dp(179), width / 2, y - gap)
            val bottom = y - gap
            art?.position(bottom - size * .5f, size.toFloat())
            val x = (width - size) / 2
            still.layout(x, bottom - size, x + size, bottom)
        }
    }

    init {
        orientation = VERTICAL
        addView(stage, LayoutParams(MATCH_PARENT, context.dp(180), 1f))
        val foot = FrameLayout(context)
        foot.setPagePadding()
        foot.addView(hint, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        foot.addView(action, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        addView(foot, MATCH_PARENT, WRAP_CONTENT)
        stage.addView(words, MATCH_PARENT, MATCH_PARENT)
        if (context.supportsArt()) {
            val surface = SkyView(context, SkyView.Scene.WELCOME, this)
            art = surface
            stage.addView(surface, 0, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            hint.setOnClickListener { surface.performClick() }
            if (opened) surface.rest()
        } else failed()
        for (target in listOf(stage, copy)) {
            target.setOnClickListener { if (ready) next() else art?.advanceIntro() }
            target.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    }

    override fun failed() {
        art?.let(stage::removeView)
        art = null
        stage.addView(still, 0, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        unwrapped = true
        reveal(UnwrapMotion.READ)
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible) startGlow() else pulse.cancel()
    }

    private fun startGlow() {
        if (description.isShown && !pulse.isStarted && ValueAnimator.areAnimatorsEnabled()) pulse.start()
    }

    override fun progress(motion: UnwrapMotion) {
        if (!unwrapped) {
            unwrapped = true
            hint.animate().alpha(0f).setDuration(210).start()
        }
        if (motion.introTime() >= 0) reveal(motion.introTime())
    }

    private fun reveal(ms: Float) {
        fun fade(v: View, cue: Float) {
            v.alpha = UnwrapMotion.ease(cue, cue + SetupTokens.REVEAL_MS, ms)
            if (v.alpha > 0) v.visibility = VISIBLE
        }
        hint.visibility = INVISIBLE
        words.visibility = VISIBLE
        fade(greeting, UnwrapMotion.HI)
        fade(description, UnwrapMotion.DESCRIPTION)
        startGlow()
        fade(action, UnwrapMotion.BUTTON)
        ready = ms >= UnwrapMotion.BUTTON
    }

    override fun onDetachedFromWindow() {
        pulse.cancel()
        super.onDetachedFromWindow()
    }
}

private fun Context.illustration(scene: SkyView.Scene, diameter: Int = 204) = FrameLayout(this).apply {
    fun fallback() {
        removeAllViews()
        if (scene == SkyView.Scene.HOME) setBackgroundResource(R.drawable.home_button)
        val size = dp(if (scene == SkyView.Scene.HOME) diameter / 2 else 150)
        val gravity = if (scene == SkyView.Scene.HOME) Gravity.TOP or Gravity.CENTER_HORIZONTAL else Gravity.CENTER
        addView(still(), FrameLayout.LayoutParams(size, size, gravity).apply {
            if (scene == SkyView.Scene.HOME) topMargin = dp(diameter / 6)
        })
    }
    if (supportsArt()) {
        addView(SkyView(context, scene, object : SkyView.Listener {
            override fun progress(motion: UnwrapMotion) {}
            override fun failed() = fallback()
        }), MATCH_PARENT, MATCH_PARENT)
    } else fallback()
}

/** The two account and access steps share nOS's title, interactive stage and footer. */
internal class SetupView(
    context: Context, access: Boolean, back: () -> Unit, private val primary: () -> Unit, skip: () -> Unit
) : LinearLayout(context) {
    private val heading = context.title("")
    private val detail = context.label("").apply { accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE }
    private val action = context.pill("", tap = primary)
    private val later = context.pill("Skip for now", false, skip)
    private val center: FrameLayout

    init {
        orientation = VERTICAL
        setPagePadding(top = context.dp(4))
        addView(ImageButton(context).apply {
            setImageResource(R.drawable.back)
            contentDescription = "Back"
            background = null
            setOnClickListener { back() }
        }, LayoutParams(context.dp(48), context.dp(48)).apply { marginStart = -context.dp(18) })
        addView(heading, MATCH_PARENT, WRAP_CONTENT)
        val kind = if (access) SkyView.Scene.ACCESS else SkyView.Scene.SIGN_IN
        center = object : FrameLayout(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                if (getChildAt(0) is AccessGuideView) return
                val side = minOf(context.dp(if (access) 344 else 280), measuredWidth, measuredHeight)
                val exact = MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY)
                getChildAt(0).measure(exact, exact)
            }
        }
        center.addView(context.illustration(kind), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER))
        addView(center, LayoutParams(MATCH_PARENT, context.dp(180), 1f))
        addView(detail, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = context.dp(20) })
        addView(action, MATCH_PARENT, WRAP_CONTENT)
        addView(later, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(12) })
    }

    fun showAccessHelp(retrying: Boolean, appInfo: () -> Unit, guide: () -> Unit,
                       profile: AccessGuide = AccessGuide.ANDROID) {
        detail.setTextColor(ink)
        detail.textSize = 17f
        val galaxy = profile != AccessGuide.ANDROID
        val artwork = center.getChildAt(0)
        val controls = context.getString(R.string.controls_name)
        // Both help pages use a lower-emphasis secondary action when one is shown.
        later.background = null
        later.setTextColor(muted)
        later.textSize = 15f
        if (retrying) {
            if (artwork is AccessGuideView) {
                center.removeAllViews()
                center.addView(context.illustration(SkyView.Scene.ACCESS),
                    FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER))
            }
            val retry = if (galaxy) context.getString(R.string.galaxy_retry, controls)
                else TextUtils.expandTemplate(context.getText(R.string.retry_help), controls)
            show(context.getString(R.string.retry_title), retry,
                context.getString(R.string.open_accessibility), canSkip = true)
            action.setOnClickListener { primary() }
            later.setText(R.string.still_blocked)
            later.setOnClickListener { guide() }
        } else {
            if (artwork !is AccessGuideView || artwork.guide != profile) {
                center.removeAllViews()
                center.addView(AccessGuideView(context, profile), MATCH_PARENT, MATCH_PARENT)
            }
            val help = if (galaxy) context.getString(R.string.galaxy_help, controls)
                else context.getText(R.string.access_help)
            show(context.getString(R.string.access_help_title), help,
                context.getString(R.string.open_app_info), canSkip = galaxy)
            action.setOnClickListener { appInfo() }
            if (galaxy) {
                later.setText(R.string.open_accessibility)
                later.setOnClickListener { primary() }
            }
        }
    }

    fun show(title: String, body: CharSequence, button: String, canSkip: Boolean = false, busy: Boolean = false) {
        heading.text = title
        detail.text = body
        action.text = button
        action.isEnabled = !busy
        action.alpha = if (busy) .6f else 1f
        later.visibility = if (canSkip) VISIBLE else GONE
    }
}

/** Reuse the setup artwork and controls, with a small lock attached to the pointer. */
private class SkydiveAccessView(context: Context, switch: () -> Unit) :
    LinearLayout(context) {
    private val title = context.title("")
    private val detail = context.label("").apply {
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        setLinkTextColor(context.getColor(R.color.ember_link))
        movementMethod = LinkMovementMethod.getInstance()
    }
    private val action = context.pill(context.getString(R.string.switch_account), tap = switch)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(context.dp(30), 0, context.dp(30), 0)
        val side = context.dp(204)
        addView(AccessArt(context), side, side)
        addView(title, MATCH_PARENT, WRAP_CONTENT)
        addView(detail, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(10) })
        addView(action, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            topMargin = context.dp(24)
            action.setPadding(context.dp(28), context.dp(12), context.dp(28), context.dp(12))
        })
    }

    fun show(signing: Boolean, finishing: Boolean, canResume: Boolean, error: String?) {
        title.setText(if (signing) R.string.switch_account else R.string.skydive_access_title)
        detail.text = when {
            signing && !finishing -> "Finish sign-in in your browser, then return here."
            signing || !error.isNullOrEmpty() -> error
            else -> context.getText(R.string.skydive_access_detail)
        }
        detail.visibility = if (detail.text.isEmpty()) GONE else VISIBLE
        action.text = when {
            finishing -> "Finishing sign-in…"
            !signing -> context.getString(R.string.switch_account)
            canResume -> "Continue sign-in"
            else -> "Opening sign-in…"
        }
        action.isEnabled = !signing || canResume
        action.alpha = if (action.isEnabled) 1f else .6f
    }
}

private class AccessArt(context: Context) : View(context) {
    private val cursor = requireNotNull(context.getDrawable(R.drawable.cursor)).apply { setBounds(53, 61, 175, 183) }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = RadialGradient(120f, 120f, 120f, 0x66ff6410, Color.TRANSPARENT, Shader.TileMode.CLAMP)

    override fun onDraw(canvas: Canvas) = with(canvas) {
        save()
        scale(this@AccessArt.width / 240f, this@AccessArt.height / 240f)
        paint.style = Paint.Style.FILL
        paint.shader = glow
        drawCircle(120f, 120f, 120f, paint)
        paint.shader = null
        save()
        rotate(-9f, 114f, 122f)
        cursor.draw(this)
        restore()
        paint.color = 0xffcf4600.toInt()
        drawCircle(159f, 153f, 25f, paint)
        paint.color = Color.WHITE
        drawRoundRect(149f, 150f, 169f, 165f, 4f, 4f, paint)
        paint.strokeWidth = 3.6f
        paint.style = Paint.Style.STROKE
        drawRoundRect(153f, 141f, 165f, 158f, 6f, 6f, paint)
        restore()
    }
}

internal class HomeView(context: Context, start: () -> Unit, options: (View) -> Unit, private val info: () -> Unit) :
    LinearLayout(context) {
    private val compact = resources.configuration.run { screenHeightDp in 1..640 || screenWidthDp in 1..300 }
    private val diameter = when {
        compact && resources.configuration.fontScale >= 1.5f -> 148
        compact -> 176
        else -> 204
    }
    private val art = context.illustration(SkyView.Scene.HOME, diameter)
    private val halo = SessionHalo(context, diameter)
    private val session = LinearLayout(context)
    private var access: SkydiveAccessView? = null
    private val status = context.label("").apply { accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE }
    private val elapsed = Chronometer(context).apply {
        format = context.getString(if (compact && resources.configuration.fontScale >= 1.5f)
            R.string.sharing_elapsed_large else R.string.sharing_elapsed)
        includeFontPadding = false
        textSize = 16f
        typeface = Typeface.create(Typeface.DEFAULT, 600, false)
        fontFeatureSettings = "tnum"
        gravity = Gravity.CENTER
        setTextColor(0xffff9384.toInt())
        visibility = GONE
    }
    private val examples = context.resources.getStringArray(R.array.voice_examples)
    private var exampleIndex = 0
    private val example = context.label(examples.first(), 21, ink, 600).apply {
        letterSpacing = -.02f
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val suggestions = object : LinearLayout(context) {
        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.addAction(AccessibilityNodeInfo.AccessibilityAction(
                AccessibilityNodeInfo.ACTION_CLICK, context.getString(R.string.next_example)))
        }
    }.apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val prompt = context.label(context.getString(R.string.try_saying), 14, context.getColor(R.color.ember_link), 600)
        prompt.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.shuffle, 0)
        prompt.compoundDrawablePadding = context.dp(7)
        addView(prompt, WRAP_CONTENT, WRAP_CONTENT)
        addView(example, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(9) })
        minimumHeight = context.dp(72)
        filterTouchesWhenObscured = true
        setOnClickListener {
            exampleIndex = (exampleIndex + 1) % examples.size
            example.text = examples[exampleIndex]
            if (ValueAnimator.areAnimatorsEnabled()) {
                example.alpha = .45f
                example.animate().alpha(1f).setDuration(160).start()
            }
        }
    }
    private val shortcut = context.label("", color = context.getColor(R.color.ember_link), weight = 600).apply {
        accessibilityDelegate = object : AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = Button::class.java.name
            }
        }
        minimumHeight = context.dp(48)
        val horizontal = context.dp(if (compact) 15 else 21)
        setPadding(horizontal, context.dp(10), horizontal, context.dp(10))
        compoundDrawablePadding = context.dp(8)
        setBackgroundResource(R.drawable.session_action)
        filterTouchesWhenObscured = true
    }
    private val menu = ImageButton(context).apply {
        setImageResource(R.drawable.more)
        setBackgroundResource(R.drawable.more_background)
        contentDescription = context.getString(R.string.more_options)
        filterTouchesWhenObscured = true
        setOnClickListener { options(it) }
    }
    private val button = object : Button(context) {
        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            if (isLongClickable) info.addAction(AccessibilityNodeInfo.AccessibilityAction(
                AccessibilityNodeInfo.ACTION_LONG_CLICK, context.getString(R.string.more_options)))
        }

        override fun setPressed(pressed: Boolean) {
            super.setPressed(pressed)
            val scale = if (pressed) .94f else 1f
            (parent as? View)?.animate()?.scaleX(scale)?.scaleY(scale)
                ?.setInterpolator(if (pressed) null else OvershootInterpolator())
                ?.setDuration(if (pressed) 80 else 240)?.start()
        }
    }.apply {
        background = null
        isAllCaps = false
        letterSpacing = -.02f
        includeFontPadding = false
        stateListAnimator = null
        setTextColor(Color.WHITE)
        textSize = 23f
        typeface = Typeface.create(Typeface.DEFAULT, 600, false)
        gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
        // Keep the action label on the lower part of the bubble at large font scales.
        maxLines = 1
        val inset = context.dp(diameter / 7)
        setPadding(inset, 0, inset, inset)
        val maxSize = textSize.roundToInt().coerceIn(context.dp(15), context.dp(diameter / 7))
        setAutoSizeTextTypeUniformWithConfiguration(context.dp(14), maxSize, 1, android.util.TypedValue.COMPLEX_UNIT_PX)
        filterTouchesWhenObscured = true
        setOnClickListener { start() }
        setOnLongClickListener { options(menu); true }
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val wordmark = context.label(context.getString(R.string.brand), 24, Color.WHITE, 700).apply {
            letterSpacing = -.035f
            isAccessibilityHeading = true
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            val flame = requireNotNull(context.getDrawable(R.drawable.ember_mark)).mutate()
            flame.setTint(context.getColor(R.color.ember_orange))
            flame.setBounds(0, 0, context.dp(28), context.dp(28))
            setCompoundDrawablesRelative(flame, null, null, null)
            compoundDrawablePadding = context.dp(6)
        }
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(context.dp(20), context.dp(10), context.dp(14), context.dp(6))
            addView(wordmark, LayoutParams(0, WRAP_CONTENT, 1f))
            addView(menu, context.dp(48), context.dp(48))
        }, MATCH_PARENT, WRAP_CONTENT)

        val control = FrameLayout(context).apply {
            addView(art, MATCH_PARENT, MATCH_PARENT)
            addView(button, MATCH_PARENT, MATCH_PARENT)
        }
        val stage = FrameLayout(context).apply {
            addView(control, FrameLayout.LayoutParams(context.dp(diameter), context.dp(diameter), Gravity.CENTER))
            addView(halo, MATCH_PARENT, MATCH_PARENT)
        }
        session.apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            addView(stage, MATCH_PARENT, context.dp((diameter * 284f / 204f).roundToInt()))
            addView(LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(context.dp(20), context.dp(if (compact) 4 else 15), context.dp(20), context.dp(8))
                minimumHeight = context.dp(96)
                addView(suggestions, MATCH_PARENT, WRAP_CONTENT)
                addView(elapsed, MATCH_PARENT, WRAP_CONTENT)
                addView(status, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = context.dp(8) })
            }, MATCH_PARENT, WRAP_CONTENT)
        }
        addView(session, LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f))
        showShortcut(null, null)
        addView(shortcut, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            setMargins(context.dp(20), context.dp(12), context.dp(20), context.dp(if (compact) 16 else 26))
        })
    }

    private fun showTime(startedAt: Long?) {
        if (startedAt == null) {
            elapsed.stop()
            elapsed.visibility = GONE
        } else {
            // The service owns the clock, so returning to Ember never resets the timer.
            if (elapsed.visibility != VISIBLE || elapsed.base != startedAt) {
                elapsed.base = startedAt
                elapsed.visibility = VISIBLE
                elapsed.start()
            }
        }
    }

    private fun showShortcut(muted: Boolean?, toggle: (() -> Unit)?) {
        shortcut.isActivated = muted == true
        if (muted != null && toggle != null) {
            shortcut.setText(if (muted) R.string.unmute_microphone else R.string.mute_microphone)
            shortcut.setCompoundDrawablesRelativeWithIntrinsicBounds(
                if (muted) R.drawable.mic_off else R.drawable.mic, 0, 0, 0)
            shortcut.setOnClickListener { toggle() }
        } else {
            shortcut.setText(R.string.sharing_title)
            shortcut.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.sharing_info, 0, 0, 0)
            shortcut.setOnClickListener { info() }
        }
    }

    fun showAccount(signing: Boolean, finishing: Boolean, canResume: Boolean, error: String?, switch: () -> Unit) {
        showTime(null)
        showShortcut(null, null)
        session.visibility = GONE
        menu.visibility = if (signing) INVISIBLE else VISIBLE
        val panel = access ?: SkydiveAccessView(context, switch).also {
            access = it
            it.gravity = Gravity.CENTER
            addView(it, indexOfChild(shortcut), LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f))
        }
        panel.show(signing, finishing, canResume, error)
    }

    fun show(live: Boolean, pending: Boolean, message: String,
             startedAt: Long? = null, micMuted: Boolean? = null, toggleMute: (() -> Unit)? = null) {
        access?.let {
            removeView(it)
            access = null
            session.visibility = VISIBLE
        }
        art.isActivated = live
        if (halo.isActivated != live) {
            halo.isActivated = live
            halo.invalidate()
        }
        (art.getChildAt(0) as? SkyView)?.setLive(live)
        showShortcut(if (live) micMuted else null, toggleMute)
        showTime(if (live) startedAt else null)
        suggestions.visibility = if (!live && !pending && message.isEmpty()) VISIBLE else GONE
        button.setText(when {
            live -> R.string.stop
            pending -> R.string.starting
            else -> R.string.start
        })
        button.contentDescription = context.getString(when {
            live -> R.string.stop_session
            pending -> R.string.starting
            else -> R.string.start_voice
        })
        button.isEnabled = live || !pending
        button.isLongClickable = !live && !pending
        menu.visibility = if (pending) INVISIBLE else VISIBLE
        status.setTextColor(if (live) ink else muted)
        status.text = message
        status.visibility = if (message.isEmpty()) GONE else VISIBLE
    }
}
