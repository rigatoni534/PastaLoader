package com.rigatoni534.pastaloader.legacy

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import androidx.core.content.ContextCompat
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath

/**
 * A circle that springs into a cookie (and spins) with an icon on it: the app icons and the big
 * header shape. Same idea as Pastaboard's shape-morphing icons.
 */
class CookieView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val matrix = Matrix()
    private var morph = Morph(Shapes.circle, Shapes.cookie9)
    private var amount = 0f
    private var angle = 0f
    private var icon: android.graphics.drawable.Drawable? = null
    private var iconTint = 0
    private var spinner: ValueAnimator? = null
    private var shapeAnim: ValueAnimator? = null

    /** Colors of the shape and the icon. */
    fun setColors(shape: Int, iconColor: Int) {
        fill.color = shape
        iconTint = iconColor
        icon?.setTint(iconColor)
        invalidate()
    }

    fun setIcon(res: Int) {
        icon = if (res == 0) null else ContextCompat.getDrawable(context, res)?.mutate()?.also { it.setTint(iconTint) }
        invalidate()
    }

    /** true: cookie; false: circle. Springs there. */
    fun setActive(active: Boolean) {
        val to = if (active) 1f else 0f
        if (shapeAnim == null && amount == to) return
        shapeAnim?.cancel()
        shapeAnim = ValueAnimator.ofFloat(amount, to).apply {
            duration = 450
            interpolator = OvershootInterpolator(1.6f)
            addUpdateListener { amount = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    fun setSpinning(on: Boolean) {
        if (on == (spinner != null)) return
        spinner?.cancel()
        spinner = null
        if (on) spinner = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 6000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { angle = it.animatedValue as Float; invalidate() }
            start()
        } else { angle = 0f; invalidate() }
    }

    /** Turns into the next shape in [Shapes.hero], with a spin (the header shape's tap). */
    fun poke() {
        val list = Shapes.hero
        val next = list[(list.indexOf(current) + 1) % list.size]
        morph = Morph(current, next)
        current = next
        shapeAnim?.cancel()
        val start = angle
        shapeAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 650
            interpolator = OvershootInterpolator(1.4f)
            addUpdateListener { amount = it.animatedValue as Float; angle = start + 120f * amount; invalidate() }
            start()
        }
    }

    private var current = Shapes.cookie9

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        morph.toPath(amount.coerceIn(0f, 1.3f), path)
        val fit = if (angle != 0f) 0.9f else 1f
        matrix.reset()
        matrix.setScale(w * fit, h * fit)
        matrix.postTranslate(w * (1 - fit) / 2, h * (1 - fit) / 2)
        if (angle != 0f) matrix.postRotate(angle, w / 2, h / 2)
        path.transform(matrix)
        c.drawPath(path, fill)
        icon?.let {
            val s = (w * 0.5f).toInt()
            it.setBounds(((w - s) / 2).toInt(), ((h - s) / 2).toInt(), ((w + s) / 2).toInt(), ((h + s) / 2).toInt())
            it.draw(c)
        }
    }

    override fun onDetachedFromWindow() {
        spinner?.cancel(); shapeAnim?.cancel(); spinner = null; shapeAnim = null
        super.onDetachedFromWindow()
    }
}
