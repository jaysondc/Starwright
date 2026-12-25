package com.starwright.game.ui.battle.finisher

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.starwright.game.ui.art.wren.Gfx
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The finishers were choreographed on a web canvas, in doubles. These are the same few drawing habits over an Android
 * canvas, so a number read off the design board means the same thing here.
 */

internal const val PI = Math.PI
internal const val TAU = Math.PI * 2

internal val Int.d get() = toDouble()
/** A 0xRRGGBB colour, made opaque. */
internal val Int.rgb get() = this or (0xFF shl 24)

/** Small sets of numbers (a point, a box) and mixed rows, read by place. */
internal data class P2(val v0: Double, val v1: Double)
internal data class P3(val v0: Double, val v1: Double, val v2: Double)
internal data class P4(val v0: Double, val v1: Double, val v2: Double, val v3: Double)
internal data class T2<A, B>(val v0: A, val v1: B)
internal data class T3<A, B, C>(val v0: A, val v1: B, val v2: C)
internal data class T4<A, B, C, D>(val v0: A, val v1: B, val v2: C, val v3: D)

internal fun lerp(a: Double, b: Double, t: Double) = a + (b - a) * t
internal fun mod(a: Double, n: Double) = ((a % n) + n) % n
internal fun nz(v: Double) = if (v == 0.0) 1.0 else v
internal fun ramp(t: Double, a: Double, b: Double) = ((t - a) / (b - a)).coerceIn(0.0, 1.0)
internal fun bump(t: Double, a: Double, len: Double): Double { val u = (t - a) / len; return if (u <= 0 || u >= 1) 0.0 else sin(PI * u) }
internal fun hash(i: Int, s: Int): Double { val x = sin(i * 127.1 + s * 311.7) * 43758.5453; return x - floor(x) }
internal fun rgba(color: Int, a: Double): Int = ((a.coerceIn(0.0, 1.0) * 255).roundToInt() shl 24) or (color and 0xFFFFFF)
internal fun mixHex(a: Int, b: Int, t: Double): Int = com.starwright.game.ui.art.wren.mixHex(a, b, t.toFloat())

internal object EASE {
    fun s(t: Double) = t * t * (3 - 2 * t)
    fun io(t: Double) = if (t < 0.5) 4 * t * t * t else 1 - (-2 * t + 2).pow(3) / 2
    fun o(t: Double) = 1 - (1 - t).pow(3)
    fun i(t: Double) = t * t * t
    fun b(t: Double) = 1 + 2.70158 * (t - 1).pow(3) + 1.70158 * (t - 1).pow(2)
}

/** A gradient whose stops are added one at a time. */
internal class Grad(private val radial: Boolean, private val x0: Double, private val y0: Double, private val a: Double, private val b: Double) {
    private val at = ArrayList<Float>(6)
    private val colors = ArrayList<Int>(6)
    fun stop(t: Double, color: Int) { at += t.toFloat(); colors += color }
    fun shader(): Shader = if (radial) {
        // a and b are the inner and outer radius: the first colour fills up to the inner one.
        val inner = (a / b).toFloat()
        RadialGradient(x0.toFloat(), y0.toFloat(), b.coerceAtLeast(0.01).toFloat(), colors.toIntArray(), FloatArray(at.size) { inner + (1 - inner) * at[it] }, Shader.TileMode.CLAMP)
    } else LinearGradient(x0.toFloat(), y0.toFloat(), a.toFloat(), b.toFloat(), colors.toIntArray(), at.toFloatArray(), Shader.TileMode.CLAMP)
}

/** Draws in design units on [canvas]; [box] is everything the screen shows, in those units. */
internal class Pen(private val box: RectF) {
    val gfx = Gfx()
    lateinit var canvas: Canvas
        private set
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path = Path()
    private val oval = RectF()
    private var inkColor = 0
    private var inkGrad: Shader? = null
    private var penColor = 0
    private val states = ArrayDeque<Double>()

    var alpha = 1.0
    var lineWidth = 1.0
    var round = false
    /** Light added to what's there rather than laid over it. */
    var additive = false
        set(v) { field = v; val m = if (v) PorterDuffXfermode(PorterDuff.Mode.ADD) else null; fillPaint.xfermode = m; strokePaint.xfermode = m }

    fun on(c: Canvas): Pen { canvas = c; alpha = 1.0; states.clear(); additive = false; return this }

    fun save() { canvas.save(); states.addLast(alpha) }
    fun restore() { canvas.restore(); alpha = states.removeLastOrNull() ?: 1.0 }
    fun translate(x: Double, y: Double) = canvas.translate(x.toFloat(), y.toFloat())
    fun rotate(rad: Double) = canvas.rotate(Math.toDegrees(rad).toFloat())
    fun scale(x: Double, y: Double) = canvas.scale(x.toFloat(), y.toFloat())

    fun ink(color: Int) { inkColor = color; inkGrad = null }
    fun ink(g: Grad) { inkGrad = g.shader() }
    fun pen(color: Int) { penColor = color }
    fun linear(x0: Double, y0: Double, x1: Double, y1: Double) = Grad(false, x0, y0, x1, y1)
    fun radial(x: Double, y: Double, inner: Double, outer: Double) = Grad(true, x, y, inner, outer)

    fun begin() = path.rewind()
    fun moveTo(x: Double, y: Double) = path.moveTo(x.toFloat(), y.toFloat())
    fun lineTo(x: Double, y: Double) = path.lineTo(x.toFloat(), y.toFloat())
    fun quadTo(cx: Double, cy: Double, x: Double, y: Double) = path.quadTo(cx.toFloat(), cy.toFloat(), x.toFloat(), y.toFloat())
    fun close() = path.close()
    fun rect(x: Double, y: Double, w: Double, h: Double) = path.addRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), Path.Direction.CW)
    fun roundRect(x: Double, y: Double, w: Double, h: Double, r: Double) { path.rewind(); oval.set(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat()); path.addRoundRect(oval, r.toFloat(), r.toFloat(), Path.Direction.CW) }
    fun arc(x: Double, y: Double, r: Double, a0: Double, a1: Double, back: Boolean = false) = ellipse(x, y, r, r, 0.0, a0, a1, back)

    fun ellipse(x: Double, y: Double, rx: Double, ry: Double, rot: Double, a0: Double, a1: Double, back: Boolean = false) {
        if (rx <= 0 || ry <= 0) return
        oval.set((x - rx).toFloat(), (y - ry).toFloat(), (x + rx).toFloat(), (y + ry).toFloat())
        var sweep = a1 - a0
        if (back) { if (sweep > 0) sweep -= TAU } else if (sweep < 0) sweep += TAU
        val whole = kotlin.math.abs(a1 - a0) >= TAU - 1e-6
        val start = Math.toDegrees(a0).toFloat(); val span = Math.toDegrees(sweep).toFloat()
        if (rot == 0.0) { if (whole) path.addOval(oval, Path.Direction.CW) else path.arcTo(oval, start, span, false) }
        else {
            val turned = Path(); if (whole) turned.addOval(oval, Path.Direction.CW) else turned.addArc(oval, start, span)
            turned.transform(Matrix().apply { setRotate(Math.toDegrees(rot).toFloat(), x.toFloat(), y.toFloat()) }); path.addPath(turned)
        }
    }

    fun fill() { fillPaint.shader = inkGrad; fillPaint.color = if (inkGrad != null) rgba(0xFFFFFF, alpha) else dim(inkColor); canvas.drawPath(path, fillPaint) }
    fun stroke() {
        strokePaint.color = dim(penColor); strokePaint.strokeWidth = lineWidth.coerceAtLeast(0.01).toFloat(); strokePaint.strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        canvas.drawPath(path, strokePaint)
    }
    fun fillRect(x: Double, y: Double, w: Double, h: Double) {
        fillPaint.shader = inkGrad; fillPaint.color = if (inkGrad != null) rgba(0xFFFFFF, alpha) else dim(inkColor)
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), fillPaint)
    }
    /** The whole screen, with room for a shake. */
    fun cover() = fillRect(box.left - 20.0, box.top - 20.0, box.width() + 40.0, box.height() + 40.0)
    fun clip() { canvas.clipPath(path) }

    private fun dim(color: Int) = rgba(color, (color ushr 24) / 255.0 * alpha)

    /** [draw]s on a layer of its own, at [a], filled with [tint] when there is one. Only what falls inside the box is kept. */
    inline fun layer(x: Double, y: Double, half: Double, a: Double, tint: Int?, draw: () -> Unit) {
        val paint = Paint().apply { this.alpha = (a.coerceIn(0.0, 1.0) * this@Pen.alpha * 255).roundToInt(); if (tint != null) colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN) }
        val count = canvas.saveLayer((x - half).toFloat(), (y - half).toFloat(), (x + half).toFloat(), (y + half).toFloat(), paint)
        val old = alpha; alpha = 1.0
        draw()
        alpha = old; canvas.restoreToCount(count)
    }

    fun bitmap(b: android.graphics.Bitmap, x: Double, y: Double, w: Double, h: Double, tint: Int?) {
        bitmapPaint.alpha = (alpha.coerceIn(0.0, 1.0) * 255).roundToInt()
        bitmapPaint.colorFilter = tint?.let { PorterDuffColorFilter(it, PorterDuff.Mode.SRC_IN) }
        oval.set(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat())
        canvas.drawBitmap(b, null, oval, bitmapPaint)
    }

    /** The game's own drawing kit on this canvas, at this alpha. */
    fun gfx(): Gfx = gfx.on(canvas).also { it.alpha = alpha.toFloat() }
}

internal fun circle(g: Pen, x: Double, y: Double, r: Double) { g.begin(); if (r > 0) g.ellipse(x, y, r, r, 0.0, 0.0, TAU) }
internal fun rrect(g: Pen, x: Double, y: Double, w: Double, h: Double, r: Double) = g.roundRect(x, y, w, h, r)
internal fun star4(g: Pen, x: Double, y: Double, R: Double, r: Double, rot: Double) {
    g.begin()
    for (i in 0 until 8) {
        val q = if (i % 2 == 1) r else R; val a = rot + i * TAU / 8 - PI / 2
        val px = x + q * kotlin.math.cos(a); val py = y + q * sin(a)
        if (i == 0) g.moveTo(px, py) else g.lineTo(px, py)
    }
    g.close()
}
internal fun glow(g: Pen, x: Double, y: Double, r: Double, color: Int, a: Double) {
    if (a <= 0.003 || r <= 0) return
    circle(g, x, y, r); g.ink(g.radial(x, y, 0.0, r).apply { stop(0.0, rgba(color, a)); stop(1.0, rgba(color, 0.0)) }); g.fill()
}
internal fun sparkle(g: Pen, x: Double, y: Double, R: Double, color: Int, a: Double, rot: Double) {
    if (a <= 0.01) return
    glow(g, x, y, R * 2.4, color, a * 0.45); star4(g, x, y, R, R * 0.32, rot); g.ink(rgba(color, a)); g.fill()
}
/** A strip of cloth along [pts], from [w0] wide to [w1]. */
internal fun ribbon(g: Pen, pts: List<P2>, w0: Double, w1: Double, color: Int) {
    val n = pts.size; if (n < 2) return
    val nx = DoubleArray(n); val ny = DoubleArray(n)
    for (i in 0 until n) {
        val a = pts[maxOf(0, i - 1)]; val b = pts[minOf(n - 1, i + 1)]
        val dx = -(b.v1 - a.v1); val dy = b.v0 - a.v0; val d = nz(kotlin.math.hypot(dx, dy)); val w = lerp(w0, w1, i / (n - 1.0)) / 2
        nx[i] = dx / d * w; ny[i] = dy / d * w
    }
    g.begin(); g.moveTo(pts[0].v0 + nx[0], pts[0].v1 + ny[0])
    for (i in 1 until n) g.lineTo(pts[i].v0 + nx[i], pts[i].v1 + ny[i])
    for (i in n - 1 downTo 0) g.lineTo(pts[i].v0 - nx[i], pts[i].v1 - ny[i])
    g.close(); g.ink(color); g.fill()
}
