package inc.`fun`.joyride.art

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View

/** Draw over the empty edge of the GL surface so the glow also works with the static icon. */
internal class SessionHalo(context: Context, diameter: Int) : View(context) {
    private val d = resources.displayMetrics.density * diameter / 204f
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val idle = glow(0xffff7922.toInt())
    private val live = glow(0xffff4e48.toInt())

    private fun glow(color: Int) = RadialGradient(0f, 0f, 142f,
        intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, color and 0x38ffffff, Color.TRANSPARENT),
        floatArrayOf(0f, .699f, .71f, 1f), Shader.TileMode.CLAMP)

    override fun onDraw(canvas: Canvas) {
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.scale(d, d)
        pen.style = Paint.Style.FILL
        pen.color = Color.WHITE
        pen.shader = if (isActivated) live else idle
        canvas.drawCircle(0f, 0f, 142f, pen)
        pen.shader = null
        pen.style = Paint.Style.STROKE
        pen.strokeWidth = 1f
        pen.color = if (isActivated) 0x57ff5952 else 0x57ff8e42
        canvas.drawCircle(0f, 0f, 115f, pen)
        pen.alpha = 40
        canvas.drawCircle(0f, 0f, 133f, pen)
        pen.style = Paint.Style.FILL
        pen.color = if (isActivated) 0xffff786c.toInt() else 0xffffa051.toInt()
        canvas.rotate(-30f)
        canvas.drawCircle(115f, 0f, 2.5f, pen)
        canvas.rotate(176f)
        pen.alpha = 160
        canvas.drawCircle(133f, 0f, 2f, pen)
        canvas.restore()
    }
}
