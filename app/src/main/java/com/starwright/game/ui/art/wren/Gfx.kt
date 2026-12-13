package com.starwright.game.ui.art.wren

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

const val TAU = (2 * PI).toFloat()
const val PIf = PI.toFloat()

fun clamp(v: Float, a: Float, b: Float) = if (v < a) a else if (v > b) b else v
fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
fun mod(a: Float, n: Float) = ((a % n) + n) % n
fun ramp(t: Float, a: Float, b: Float) = clamp((t - a) / (b - a), 0f, 1f)
fun bump(t: Float, a: Float, len: Float): Float { val u = (t - a) / len; return if (u <= 0 || u >= 1) 0f else sin(PIf * u) }
fun hash(i: Int, s: Int = 0): Float { val x = sin(i * 127.1 + s * 311.7) * 43758.5453; return (x - floor(x)).toFloat() }
fun hash(i: Float, s: Int = 0): Float { val x = sin(i * 127.1 + s * 311.7) * 43758.5453; return (x - floor(x)).toFloat() }

/** Easing curves by the canvas sheet's names. */
object Ease {
    val l: (Float) -> Float = { it }
    val s: (Float) -> Float = { t -> t * t * (3 - 2 * t) }
    val io: (Float) -> Float = { t -> if (t < 0.5f) 4 * t * t * t else 1 - (-2 * t + 2).pow(3) / 2 }
    val o: (Float) -> Float = { t -> 1 - (1 - t).pow(3) }
    val i: (Float) -> Float = { t -> t * t * t }
    val b: (Float) -> Float = { t -> val c1 = 1.70158f; val c3 = c1 + 1; 1 + c3 * (t - 1).pow(3) + c1 * (t - 1).pow(2) }
    fun of(name: String): (Float) -> Float = when (name) { "l" -> l; "s" -> s; "o" -> o; "i" -> i; "b" -> b; else -> io }
}

/** An ARGB color with [a] (0..1) as its alpha. */
fun rgba(color: Int, a: Float): Int = ((clamp(a, 0f, 1f) * 255).roundToInt() shl 24) or (color and 0xFFFFFF)

fun mixHex(c1: Int, c2: Int, tIn: Float): Int {
    val t = clamp(tIn, 0f, 1f)
    fun ch(s: Int) = lerp(((c1 shr s) and 255).toFloat(), ((c2 shr s) and 255).toFloat(), t).roundToInt()
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

/**
 * A thin layer over [Canvas] with the 2D-context habits the rig was drawn with: a global alpha that saves and
 * restores with the canvas, and fill and stroke calls that build their path fresh each time.
 */
class Gfx() {
    constructor(canvas: Canvas) : this() { this.canvas = canvas }
    lateinit var canvas: Canvas

    /** Points this at [c] for a new frame. */
    fun on(c: Canvas): Gfx { canvas = c; alpha = 1f; alphas.clear(); return this }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isSubpixelText = true }
    private var textWeight = -1
    private var textFace: Typeface? = null
    private val alphas = ArrayDeque<Float>()
    val path = Path()
    private val oval = RectF()
    var alpha = 1f
    var lineWidth = 1f
    var round = true

    fun save() { canvas.save(); alphas.addLast(alpha) }
    fun restore() { canvas.restore(); alpha = alphas.removeLastOrNull() ?: 1f }
    fun translate(x: Float, y: Float) = canvas.translate(x, y)
    fun rotate(rad: Float) = canvas.rotate(rad * 180f / PIf)
    fun scale(x: Float, y: Float = x) = canvas.scale(x, y)

    private fun withAlpha(color: Int): Int {
        val a = ((color ushr 24) and 255) / 255f * alpha
        return rgba(color, a)
    }

    // ---- paths -------------------------------------------------------------------------------
    fun begin(): Path { path.reset(); return path }
    fun circle(x: Float, y: Float, r: Float): Path { path.reset(); path.addCircle(x, y, max(0f, r), Path.Direction.CW); return path }
    fun ellipse(x: Float, y: Float, rx: Float, ry: Float): Path {
        path.reset(); oval.set(x - rx, y - ry, x + rx, y + ry); path.addOval(oval, Path.Direction.CW); return path
    }
    /** An open arc of an ellipse, from [a0] to [a1] radians (clockwise, y down), added to the current path. */
    fun ellipseArc(x: Float, y: Float, rx: Float, ry: Float, a0: Float, a1: Float, moveTo: Boolean = true) {
        oval.set(x - rx, y - ry, x + rx, y + ry)
        path.arcTo(oval, a0 * 180f / PIf, (a1 - a0) * 180f / PIf, moveTo)
    }
    fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float): Path {
        path.reset(); oval.set(x, y, x + w, y + h); path.addRoundRect(oval, r, r, Path.Direction.CW); return path
    }
    fun star4(x: Float, y: Float, R: Float, r: Float, rot: Float): Path {
        path.reset()
        for (i in 0 until 8) {
            val rad = if (i % 2 == 1) r else R
            val a = rot + i * TAU / 8 - TAU / 4
            val px = x + rad * kotlin.math.cos(a); val py = y + rad * sin(a)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close(); return path
    }

    // ---- painting ----------------------------------------------------------------------------
    fun fill(p: Path, color: Int) {
        fillPaint.shader = null; fillPaint.color = withAlpha(color); canvas.drawPath(p, fillPaint)
    }
    fun fill(p: Path, shader: Shader, a: Float = 1f) {
        fillPaint.shader = shader; fillPaint.color = rgba(0xFFFFFF, alpha * a); canvas.drawPath(p, fillPaint); fillPaint.shader = null
    }
    fun stroke(p: Path, color: Int, width: Float = lineWidth, cap: Paint.Cap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT) {
        strokePaint.color = withAlpha(color); strokePaint.strokeWidth = width; strokePaint.strokeCap = cap
        strokePaint.strokeJoin = if (round) Paint.Join.ROUND else Paint.Join.MITER
        canvas.drawPath(p, strokePaint)
    }
    fun line(a0: Float, a1: Float, b0: Float, b1: Float, color: Int, width: Float) {
        path.reset(); path.moveTo(a0, a1); path.lineTo(b0, b1); stroke(path, color, width)
    }
    fun rect(x: Float, y: Float, w: Float, h: Float, color: Int) {
        fillPaint.shader = null; fillPaint.color = withAlpha(color); canvas.drawRect(x, y, x + w, y + h, fillPaint)
    }

    fun radial(x: Float, y: Float, r: Float, vararg stops: Pair<Float, Int>): Shader =
        RadialGradient(x, y, max(0.01f, r), stops.map { it.second }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP)
    fun linear(x0: Float, y0: Float, x1: Float, y1: Float, vararg stops: Pair<Float, Int>): Shader =
        LinearGradient(x0, y0, x1, y1, stops.map { it.second }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP)

    /** A soft radial glow of [color] at [a], fading to nothing at [r]. */
    fun glow(x: Float, y: Float, r: Float, color: Int, a: Float) {
        if (a <= 0.003f || r <= 0f) return
        fill(circle(x, y, r), radial(x, y, r, 0f to rgba(color, a), 1f to rgba(color, 0f)))
    }

    fun text(s: String, x: Float, y: Float, size: Float, color: Int, typeface: Typeface?, weight: Int = 700, outline: Int? = null, outlineWidth: Float = 0f, align: Paint.Align = Paint.Align.CENTER, middle: Boolean = true) {
        font(typeface, weight)
        textPaint.textSize = size
        textPaint.textAlign = align
        val fm = textPaint.fontMetrics
        val by = if (middle) y - (fm.ascent + fm.descent) / 2 else y
        if (outline != null) {
            textPaint.style = Paint.Style.STROKE; textPaint.strokeWidth = outlineWidth; textPaint.strokeJoin = Paint.Join.ROUND
            textPaint.color = withAlpha(outline); canvas.drawText(s, x, by, textPaint)
        }
        textPaint.style = Paint.Style.FILL; textPaint.color = withAlpha(color); canvas.drawText(s, x, by, textPaint)
    }

    fun measure(s: String, size: Float, typeface: Typeface?, weight: Int = 800): Float {
        font(typeface, weight); textPaint.textSize = size
        return textPaint.measureText(s)
    }

    private fun font(typeface: Typeface?, weight: Int) {
        if (typeface === textFace && weight == textWeight) return
        textPaint.typeface = typeface; textFace = typeface; textWeight = weight
        textPaint.fontVariationSettings = "'wght' $weight"
    }

    /** Draws [block] into a layer at [layerAlpha], then washes it with white at [flash] (only where it drew). */
    fun layer(layerAlpha: Float, flash: Float, block: () -> Unit) {
        val count = canvas.saveLayerAlpha(null, (clamp(layerAlpha, 0f, 1f) * 255).roundToInt())
        alphas.addLast(alpha); alpha = 1f
        block()
        if (flash > 0.005f) {
            val p = Paint().apply { color = rgba(0xFFFFFF, flash); xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) }
            canvas.drawRect(-1e5f, -1e5f, 1e5f, 1e5f, p)
        }
        alpha = alphas.removeLastOrNull() ?: 1f
        canvas.restoreToCount(count)
    }

    fun clip(p: Path) { canvas.clipPath(p) }
}

/** Shapes taken from SVG path data, built once. */
object SvgPaths {
    private val cache = HashMap<String, Path>()
    fun of(d: String): Path = cache.getOrPut(d) { androidx.core.graphics.PathParser.createPathFromPathData(d) }
}

internal fun minf(a: Float, b: Float) = min(a, b)
