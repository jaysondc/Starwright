package com.starwright.game.ui.cutscene

import android.graphics.Path
import com.starwright.game.ui.art.svg.SvgArt
import com.starwright.game.ui.art.svg.SvgDoc
import com.starwright.game.ui.art.wren.Frame
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.Pose
import com.starwright.game.ui.art.wren.REST
import com.starwright.game.ui.art.wren.Source
import com.starwright.game.ui.art.wren.TAU
import com.starwright.game.ui.art.wren.V
import com.starwright.game.ui.art.wren.WC
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.art.wren.lerp
import com.starwright.game.ui.art.wren.rgba
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Things more than one cutscene draws. */
internal object Props {
    /** The little star from chapter 25: she keeps her own color wherever she is. */
    const val PEACH = 0xFFFFC49A.toInt()

    /** Fills everything a shot can show with a sky fading down from [top] to [low] at [horizon]. */
    fun Gfx.skyFill(top: Int, mid: Int, low: Int, horizon: Float) {
        rect(-900f, -900f, 2200f, 2700f, low)
        fill(begin().apply { addRect(-900f, -900f, 1300f, horizon, Path.Direction.CW) }, linear(0f, -180f, 0f, horizon, 0f to top, 0.55f to mid, 1f to low))
    }

    /** Small stars over the stage; [lit] gives each one's brightness by where it is. */
    fun Gfx.twinkle(n: Int, bottom: Float, now: Float, seed: Int, lit: (Float, Float) -> Float = { _, _ -> 1f }) {
        for (i in 0 until n) {
            val x = -300f + 960f * hash(i, seed); val y = -420f + (bottom + 420f) * hash(i, seed + 1)
            val a = (0.35f + 0.65f * abs(sin(now * 0.0009f + hash(i, seed + 2) * 6))) * lit(x, y)
            if (a > 0.02f) fill(circle(x, y, 0.8f + 1.3f * hash(i, seed + 3)), rgba(WC.goldPale, a))
        }
    }

    fun star5(x: Float, y: Float, r: Float, rot: Float, inner: Float = 0.5f) = Path().apply {
        for (i in 0 until 10) {
            val k = if (i % 2 == 0) r else r * inner; val a = rot + i * TAU / 10 - TAU / 4
            if (i == 0) moveTo(x + k * cos(a), y + k * sin(a)) else lineTo(x + k * cos(a), y + k * sin(a))
        }
        close()
    }

    /** Peach. [open] is how far her eyes are open. */
    fun Gfx.peach(x: Float, y: Float, r: Float, open: Float, rot: Float = 0f, shine: Float = 1f) {
        glow(x, y, r * 3.6f, PEACH, 0.55f * shine); glow(x, y, r * 1.8f, WC.goldPale, 0.5f * shine)
        save(); translate(x, y); rotate(rot); scale(r / 10f)
        val body = star5(0f, 0f, 11f, 0f, 0.58f); stroke(body, PEACH, 4f); fill(body, PEACH)
        fill(ellipse(-2f, -4f, 3.4f, 1.8f), rgba(WC.white, 0.35f))
        for (side in intArrayOf(-1, 1)) {
            if (open > 0.15f) fill(ellipse(side * 3f, 0f, 1.25f, 1.7f * open), WC.ink)
            else stroke(begin().apply { moveTo(side * 3f - 1.5f, 0f); quadTo(side * 3f, 1.5f, side * 3f + 1.5f, 0f) }, WC.ink, 0.7f)
            fill(circle(side * 5f, 2.4f, 1.2f), rgba(WC.blush, 0.45f))
        }
        stroke(begin().apply { moveTo(-1.2f, 2.6f); quadTo(0f, 3.7f, 1.2f, 2.6f) }, WC.ink, 0.7f)
        restore()
    }

    fun Gfx.apple(x: Float, y: Float, r: Float, rot: Float) {
        save(); translate(x, y); rotate(rot)
        fill(circle(-r * 0.32f, 0f, r * 0.8f), 0xFFD8463C.toInt()); fill(circle(r * 0.32f, 0f, r * 0.8f), 0xFFD8463C.toInt())
        fill(circle(-r * 0.45f, -r * 0.3f, r * 0.2f), rgba(WC.white, 0.6f))
        line(0f, -r * 0.6f, r * 0.18f, -r * 1.25f, 0xFF5B3A1E.toInt(), r * 0.2f)
        val leaf = begin(); leaf.moveTo(r * 0.15f, -r); leaf.quadTo(r * 0.6f, -r * 1.5f, r, -r); leaf.quadTo(r * 0.6f, -r * 0.7f, r * 0.15f, -r); leaf.close(); fill(leaf, 0xFF7DBB68.toInt())
        restore()
    }

    fun Gfx.feather(x: Float, y: Float, r: Float, rot: Float) {
        save(); translate(x, y); rotate(rot)
        val f = begin(); f.moveTo(0f, -r * 1.6f); f.quadTo(r * 0.8f, -r * 0.4f, 0f, r); f.quadTo(-r * 0.7f, -r * 0.4f, 0f, -r * 1.6f); f.close(); fill(f, 0xFFF4F1FA.toInt())
        line(0f, -r * 1.3f, 0f, r * 1.6f, 0xFF9BA3C4.toInt(), r * 0.12f)
        restore()
    }

    /** Lines rushing out from ([x], [y]), clear of the middle. */
    fun Gfx.burst(x: Float, y: Float, inner: Float, n: Int, frame: Int, color: Int, a: Float) {
        for (i in 0 until n) {
            val th = TAU * (i + hash(i, frame)) / n; val from = inner * (0.9f + 0.6f * hash(i, frame + 7)); val wide = 0.006f + 0.018f * hash(i, frame + 3)
            val p = begin(); p.moveTo(x + cos(th) * from, y + sin(th) * from); p.lineTo(x + cos(th - wide) * 1500, y + sin(th - wide) * 1500); p.lineTo(x + cos(th + wide) * 1500, y + sin(th + wide) * 1500); p.close()
            fill(p, rgba(color, a))
        }
    }

    /** A foe's own drawing with its feet at ([x], [y]). */
    fun Gfx.creature(doc: SvgDoc?, x: Float, y: Float, s: Float, now: Float) {
        doc ?: return
        save(); translate(x - 100 * s, y - 186 * s); scale(s); SvgArt.draw(canvas, doc, now); restore()
    }

    /** Wren in whatever pose [change] puts her at each moment. */
    fun posed(change: Pose.(Float) -> Unit) = object : Source {
        override val cam = null
        override fun frame(tA: Float) = Frame(REST.copy().apply { change(tA) }, emptyList())
    }

    fun Gfx.wren(x: Float, y: Float, s: Float, now: Float, shadow: Boolean = true, change: Pose.(Float) -> Unit) {
        WrenRig.draw(this, x, y, s, posed(change), now, 200f, shadow = shadow)
    }

    fun mix(a: V, b: V, u: Float) = V(lerp(a.x, b.x, u), lerp(a.y, b.y, u))
}
