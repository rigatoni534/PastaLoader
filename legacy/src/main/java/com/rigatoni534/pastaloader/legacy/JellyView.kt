package com.rigatoni534.pastaloader.legacy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.graphics.shapes.toPath
import com.google.android.material.color.MaterialColors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pastaboard's jelly background, for Views: seven big shapes drift and bump into each other
 * (squishing and picking up spin), four small ones zip between them. They fade out lower down,
 * so they stay behind the title and don't cross the cards.
 */
class JellyView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private class Floater(val sizePx: Float, val shapeIndex: Int, val colorIndex: Int, val cruise: Float, val fast: Boolean) {
        var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
        var angle = 0f; var spin = 0f
        var squash = 0f
        val radius get() = sizePx * 0.42f
        val mass get() = radius * radius
        val path = Path()
    }

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val matrix = Matrix()
    private val floaters: List<Floater>
    private var palette = IntArray(5)
    private var lastNanos = 0L
    private var placedFor = 0L
    /** Below this fraction of the height, shapes fade as they drift down. */
    var fadeFrom = 0.3f

    init {
        val r = Random(7)
        val big = List(7) { i -> Floater((90f + r.nextFloat() * 110f) * density, i % 8, i % 3, (28f + r.nextFloat() * 26f) * density, false) }
        val quick = List(4) { i -> Floater((34f + r.nextFloat() * 26f) * density, 8 + i % 4, 3 + i % 2, (150f + r.nextFloat() * 80f) * density, true) }
        floaters = (big + quick).onEach { f ->
            val dir = r.nextFloat() * 2f * Math.PI.toFloat()
            f.vx = cos(dir) * f.cruise
            f.vy = sin(dir) * f.cruise
            f.angle = r.nextFloat() * 360f
            f.spin = (r.nextFloat() - 0.5f) * if (f.fast) 160f else 24f
            Shapes.jelly[f.shapeIndex].toPath(f.path)
            f.path.transform(Matrix().apply { setScale(f.sizePx, f.sizePx) })
        }
        loadColors()
    }

    private fun loadColors() {
        fun c(attr: Int) = MaterialColors.getColor(this, attr)
        palette = intArrayOf(
            c(com.google.android.material.R.attr.colorPrimaryContainer),
            c(com.google.android.material.R.attr.colorTertiaryContainer),
            c(com.google.android.material.R.attr.colorSecondaryContainer),
            c(androidx.appcompat.R.attr.colorPrimary),
            c(com.google.android.material.R.attr.colorTertiary),
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        loadColors()
        lastNanos = 0L
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        placedFor = 0L
    }

    private fun place(w: Float, h: Float) {
        val r = Random(11)
        floaters.forEachIndexed { i, f ->
            var tries = 0
            do {
                f.x = r.nextFloat() * w
                f.y = r.nextFloat() * h
                tries++
            } while (tries < 30 && floaters.take(i).any { o -> hypot(o.x - f.x, o.y - f.y) < o.radius + f.radius })
        }
        placedFor = System.nanoTime()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (placedFor == 0L) place(w, h)
        val now = System.nanoTime()
        val dt = if (lastNanos == 0L) 0f else ((now - lastNanos) / 1e9f).coerceAtMost(0.05f)
        lastNanos = now
        step(floaters, w, h, dt)

        val fadeStart = h * fadeFrom
        val fadeLength = h * 0.3f
        for (f in floaters) {
            val half = f.sizePx / 2
            val sx = 1f + f.squash * 0.18f
            val sy = 1f - f.squash * 0.18f
            val save = canvas.save()
            canvas.translate(f.x - half, f.y - half)
            canvas.rotate(f.angle, half, half)
            canvas.scale(sx, sy, half, half)
            val base = if (f.fast) 0.5f else 0.55f
            val below = ((f.y - fadeStart) / fadeLength).coerceIn(0f, 1f)
            val eased = below * below * (3 - 2 * below)
            val color = palette[f.colorIndex]
            paint.color = color
            paint.alpha = (255 * base * (1f - 0.85f * eased)).toInt().coerceIn(0, 255)
            canvas.drawPath(f.path, paint)
            canvas.restoreToCount(save)
        }
        postInvalidateOnAnimation()
    }

    /** Moves everything forward by [dt] seconds: walls, bumps, spin, and easing back to cruising speed. */
    private fun step(floaters: List<Floater>, w: Float, h: Float, dt: Float) {
        if (dt <= 0f) return
        for (f in floaters) {
            f.x += f.vx * dt
            f.y += f.vy * dt
            val slack = if (f.fast) -f.radius else f.radius * 0.4f
            if (f.x < -slack && f.vx < 0f || f.x > w + slack && f.vx > 0f) { f.vx = -f.vx; f.squash = 0.6f }
            if (f.y < -slack && f.vy < 0f || f.y > h + slack && f.vy > 0f) { f.vy = -f.vy; f.squash = 0.6f }
            f.angle += f.spin * dt
            val restSpin = if (f.fast) 90f else 10f
            if (abs(f.spin) > restSpin) f.spin -= (f.spin - restSpin * sign(f.spin)) * (1f - exp(-0.8 * dt).toFloat())
            f.squash = (f.squash - dt * 3.5f).coerceAtLeast(0f)
            val v = hypot(f.vx, f.vy)
            if (v > 1e-3f) {
                val target = v + (f.cruise - v) * (1f - exp(-0.7 * dt).toFloat())
                f.vx *= target / v
                f.vy *= target / v
            }
        }
        for (i in floaters.indices) for (j in i + 1 until floaters.size) {
            val a = floaters[i]
            val b = floaters[j]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val dist = hypot(dx, dy)
            val minDist = a.radius + b.radius
            if (dist >= minDist || dist < 1e-3f) continue
            val nx = dx / dist
            val ny = dy / dist
            val overlap = minDist - dist
            val total = a.mass + b.mass
            a.x -= nx * overlap * (b.mass / total)
            a.y -= ny * overlap * (b.mass / total)
            b.x += nx * overlap * (a.mass / total)
            b.y += ny * overlap * (a.mass / total)
            val rel = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny
            if (rel <= 0f) continue
            val impulse = (1 + 0.95f) * rel / total
            a.vx -= impulse * b.mass * nx
            a.vy -= impulse * b.mass * ny
            b.vx += impulse * a.mass * nx
            b.vy += impulse * a.mass * ny
            val tangent = (a.vx - b.vx) * -ny + (a.vy - b.vy) * nx
            a.spin += tangent * 0.08f * (b.mass / total)
            b.spin -= tangent * 0.08f * (a.mass / total)
            a.squash = (a.squash + 0.5f * b.mass / total + 0.2f).coerceAtMost(1f)
            b.squash = (b.squash + 0.5f * a.mass / total + 0.2f).coerceAtMost(1f)
        }
    }
}
