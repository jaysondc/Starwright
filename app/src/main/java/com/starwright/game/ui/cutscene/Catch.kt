package com.starwright.game.ui.cutscene

import android.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.starwright.game.ui.art.wren.Ease
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.PIf
import com.starwright.game.ui.art.wren.TAU
import com.starwright.game.ui.art.wren.V
import com.starwright.game.ui.art.wren.WC
import com.starwright.game.ui.art.wren.bump
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.art.wren.lerp
import com.starwright.game.ui.art.wren.ramp
import com.starwright.game.ui.art.wren.rgba
import com.starwright.game.ui.battle.Buzz
import com.starwright.game.ui.battle.CastBuzz
import com.starwright.game.ui.cutscene.Bedroom.head
import com.starwright.game.ui.cutscene.Bedroom.sleeve
import com.starwright.game.ui.cutscene.Props.apple
import com.starwright.game.ui.cutscene.Props.burst
import com.starwright.game.ui.cutscene.Props.feather
import com.starwright.game.ui.cutscene.Props.peach
import com.starwright.game.ui.cutscene.Props.skyFill
import com.starwright.game.ui.cutscene.Props.star5
import com.starwright.game.ui.cutscene.Props.twinkle
import com.starwright.game.ui.cutscene.Props.wren
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Wren catches the Falling Star (chapter 25), in ms. Nobody says a word until it's over. */
object CatchCut : Cut(12700f) {
    const val ARMS = 2600f; const val WHITE = 5200f; const val DENT = 6500f; const val RISE = 8500f; const val APPLE = 10500f
    /** When the apple lands. */
    const val BONK = 11450f

    override val beats = listOf(Beat(0f, 1900f), Beat(ARMS, 4600f), Beat(WHITE, 5700f), Beat(DENT, 7600f), Beat(RISE, 10300f), Beat(APPLE, 11600f))
    override val buzzes = listOf(CastBuzz(WHITE, listOf(Buzz(420, 255), Buzz(200, 150), Buzz(200, 60))), CastBuzz(BONK, listOf(Buzz(60, 200))))
}

internal class CatchFrame(d: DrawScope, t: Float, g: Gfx) : CutFrame(d, t, g) {
    private val c = CatchCut

    fun draw() = with(d) {
        drawIntoCanvas { n ->
            g.on(n.nativeCanvas)
            when {
                t < c.ARMS -> { val s = 5 * ramp(t, 900f, c.ARMS); stage(180f + s * sin(t * 0.09f), 250f + s * cos(t * 0.11f), 1f) { falling() } }
                t < c.WHITE -> stage(180f, 292f, 1f + 0.06f * ramp(t, c.ARMS, c.WHITE)) { arms() }
                t < c.DENT -> Unit
                t < c.APPLE -> stage(180f, 270f, 1f) { ground(); dent() }
                else -> stage(180f, 345f, 1.5f) { ground(); bonk() }
            }
        }
        val white = if (t < c.WHITE) Ease.i(ramp(t, c.WHITE - 700, c.WHITE)) else 1 - ramp(t, c.DENT - 250, c.DENT + 450)
        if (t < c.DENT && t >= c.WHITE) drawRect(Color(0xFFFFFDF5)) else if (white > 0f) drawRect(Color(0xFFFFFDF5).copy(alpha = white))
        val dark = max(1 - ramp(t, 0f, 200f), ramp(t, c.length - 300, c.length - 40))
        if (dark > 0f) drawRect(Color.Black.copy(alpha = dark))
    }

    /** From the ground: it fills the sky, with everything it picked up on the way coming off it. */
    private fun Gfx.falling() {
        skyFill(0xFF2A1440.toInt(), 0xFF8A3A55.toInt(), 0xFFFFA45C.toInt(), 480f)
        val u = ramp(t, 0f, c.ARMS); val r = lerp(58f, 205f, u * u); val x = 180f; val y = lerp(70f, 205f, u)
        burst(x, y, r * 1.1f, 34, (t / 70).toInt(), WC.goldPale, 0.28f)
        glow(x, y, r * 2.6f, 0xFFFFB45C.toInt(), 0.9f)
        // Its tail, straight back up the way it came.
        for (i in 0 until 7) {
            val o = (i - 3) * r * 0.27f; val sway = 8 * sin(t * 0.02f + i); val p = begin()
            p.moveTo(x + o - r * 0.2f, y); p.lineTo(x + o * 2.1f + sway, y - r * (3.4f - 0.3f * kotlin.math.abs(i - 3))); p.lineTo(x + o + r * 0.2f, y); p.close()
            fill(p, rgba(if (i % 2 == 0) 0xFFFF8A4C.toInt() else 0xFFFFD98A.toInt(), 0.55f))
        }
        shell(x, y, r, 0.12f * sin(t * 0.004f), 1f)
        for (i in 0 until 27) {
            val life = (t * (0.00045f + 0.0003f * hash(i, 2)) + hash(i, 1)) % 1f; val a = TAU * hash(i, 3) * 0.62f - 0.4f
            val far = r * 0.6f + life * life * 520; if (i % 3 == 0 && abs(cos(a) * far) < 46 && life > 0.6f) continue; val px = x + cos(a) * far; val py = y + sin(a) * far + 190 * life * life; val k = lerp(5f, 17f, life)
            when (i % 3) {
                0 -> apple(px, py, k * 0.8f, t * 0.006f + i); 1 -> feather(px, py, k * 0.85f, t * 0.003f + i)
                else -> { fill(circle(px, py, k * 0.34f), 0xFFE6F3FF.toInt()); fill(circle(px - k * 0.1f, py - k * 0.1f, k * 0.12f), WC.white) }
            }
        }
        // Wren, and how big she is next to it.
        spikes(470f, 0xFF2B1636.toInt()); rect(-900f, 468f, 2200f, 1400f, 0xFF2B1636.toInt())
        wren(180f, 470f, 0.42f, t) { this["bob"] = 0f }
    }

    private fun Gfx.spikes(y: Float, color: Int) {
        for (i in 0 until 20) { val x = -420f + i * 62f + 20 * hash(i, 21); val high = 24f + 46 * hash(i, 22); val p = begin(); p.moveTo(x - 16, y + 2); p.lineTo(x + 4, y - high); p.lineTo(x + 20, y + 2); p.close(); fill(p, color) }
    }

    /** The shell: a great cracked star with somebody frightened inside. */
    private fun Gfx.shell(x: Float, y: Float, r: Float, rot: Float, face: Float) {
        save(); translate(x, y); rotate(rot)
        val back = star5(r * 0.05f, r * 0.06f, r, 0f, 0.56f); fill(back, 0xFFB0821F.toInt()); stroke(back, 0xFFB0821F.toInt(), r * 0.12f)
        val body = star5(0f, 0f, r * 0.96f, 0f, 0.56f); stroke(body, WC.gold, r * 0.1f); fill(body, radial(0f, -r * 0.2f, r, 0f to 0xFFFFE9A8.toInt(), 1f to WC.gold))
        for (i in 0 until 5) {
            val a = i * TAU / 5 - TAU / 4 + 0.25f; val p = begin(); p.moveTo(cos(a) * r * 0.86f, sin(a) * r * 0.86f)
            p.lineTo(cos(a + 0.16f) * r * 0.66f, sin(a + 0.16f) * r * 0.66f); p.lineTo(cos(a - 0.05f) * r * 0.55f, sin(a - 0.05f) * r * 0.55f); p.lineTo(cos(a + 0.12f) * r * 0.42f, sin(a + 0.12f) * r * 0.42f)
            stroke(p, 0xFFB0821F.toInt(), r * 0.035f); stroke(p, WC.white, r * 0.014f)
        }
        if (face > 0f) {
            for (side in intArrayOf(-1, 1)) {
                val ex = side * r * 0.2f; fill(ellipse(ex, 0f, r * 0.12f, r * 0.15f), WC.white); fill(circle(ex, r * 0.05f, r * 0.055f), WC.ink); fill(circle(ex - r * 0.02f, r * 0.03f, r * 0.018f), WC.white)
                line(side * r * 0.1f, -r * 0.24f, side * r * 0.3f, -r * 0.18f, 0xFF7A5514.toInt(), r * 0.03f)
            }
            fill(ellipse(0f, r * 0.27f, r * 0.075f, r * 0.1f), 0xFF5A2B22.toInt())
        }
        restore()
    }

    /** Wren lays the staff down, as if there were no hurry, and holds out her arms. */
    private fun Gfx.arms() {
        val u = ramp(t, c.ARMS, c.WHITE)
        skyFill(0xFF5A2446.toInt(), 0xFFC0604F.toInt(), 0xFFFFB868.toInt(), 470f)
        spikes(442f, 0xFF7A3B4C.toInt()); rect(-900f, 440f, 2200f, 1400f, 0xFF6A3348.toInt())
        glow(180f, -60f, 260f + 330 * u, WC.goldPale, 0.95f)
        for (i in 0 until 12) { val y = (t * (0.3f + 0.3f * hash(i, 5)) + 900 * hash(i, 6)) % 900f - 200; line(-60f + 480f * hash(i, 7), y, -60f + 480f * hash(i, 7), y - 40, rgba(WC.goldPale, 0.35f), 2f) }
        fill(ellipse(180f, 446f, 78f, 11f), 0x662B1030)
        wren(180f, 442f, 2.35f, t, shadow = false) { now ->
            val s = now - c.ARMS; val down = Ease.s(ramp(s, 250f, 950f)); val out = Ease.b(ramp(s, 1150f, 1650f))
            this["kneel"] = 0.75f * bump(s, 200f, 1100f); this["lean"] = 0.1f * bump(s, 200f, 1100f)
            this["hx"] = lerp(28f, 33f, down); this["hy"] = lerp(-34f, 0f, down); this["sa"] = lerp(0.085f, 1.52f, down); this["hold"] = 1 - ramp(s, 850f, 1000f)
            this["fx"] = lerp(24f, 38f, out); this["fy"] = lerp(-22f, -63f, out); this["bx"] = lerp(-19f, -38f, out); this["by"] = lerp(-33f, -63f, out)
            this["glow"] = 1 - 0.7f * down; this["bob"] = 0.4f; this["look"] = 0f
            eyes = if (s > 2100f) "closed" else "calm"; mouth = "flat"
        }
    }

    private fun Gfx.ground() {
        skyFill(0xFF1C1440.toInt(), 0xFF55306B.toInt(), 0xFFC06A78.toInt(), 214f)
        twinkle(60, 170f, t, 40)
        spikes(214f, 0xFF4A2D5C.toInt())
        rect(-900f, 212f, 2200f, 1600f, 0xFF5B4068.toInt())
        fill(begin().apply { addRect(-900f, 212f, 1300f, 1800f, Path.Direction.CW) }, linear(0f, 212f, 0f, 640f, 0f to 0x00000000, 1f to 0xAA1E1034.toInt()))
        for (i in 0 until 40) { val x = -320f + 1000 * hash(i, 31); val y = 230f + 380 * hash(i, 32); line(x, y, x + 13, y - 3, rgba(WC.gold, 0.28f), 1.6f) }
        // What it shed, where it fell. The staff is where she left it.
        for (i in 0 until 7) { val x = 12f + 340 * hash(i, 33); val y = 268f + 190 * hash(i, 34); if (x in 70f..285f) continue; if (i % 2 == 0) apple(x, y, 7f, i.toFloat()) else feather(x, y, 8f, 1.2f + i) }
        line(282f, 306f, 352f, 292f, WC.wood, 4.5f); fill(star4(360f, 290f, 13f, 5f, 0.3f), WC.gold)
    }

    /** Her shape in the ground, seen lying away from us, boots nearest. */
    private fun Gfx.hole() {
        fun shape(grow: Float, color: Int) {
            save(); translate(180f, 372f); scale(1.55f, 0.92f)
            fill(circle(0f, -58f, 25f + grow), color)
            val hood = begin(); hood.moveTo(-20f - grow, -70f); hood.quadTo(0f, -104f - grow, 20f + grow, -70f); hood.close(); fill(hood, color)
            val robe = begin(); robe.moveTo(-17f, -38f); robe.lineTo(17f, -38f); robe.lineTo(34f, 38f); robe.quadTo(0f, 46f, -34f, 38f); robe.close(); fill(robe, color); if (grow > 0f) stroke(robe, color, grow * 2)
            for (side in intArrayOf(-1, 1)) line(side * 12f, -28f, side * 58f, -46f, color, 17f + grow * 2)
            restore()
        }
        // Cracks, the lip of loose earth, the hole.
        for (i in 0 until 12) { val a = i * TAU / 12 + 0.2f; val p = begin(); p.moveTo(180 + cos(a) * 82, 366 + sin(a) * 62); p.lineTo(180 + cos(a + 0.1f) * 112, 366 + sin(a + 0.1f) * 84); p.lineTo(180 + cos(a) * (128 + 26 * hash(i, 50)), 366 + sin(a) * (96 + 18 * hash(i, 50))); stroke(p, 0xFF2A1838.toInt(), 2.4f) }
        save(); translate(0f, -3f); shape(6f, 0xFF8A6892.toInt()); restore(); shape(0f, 0xFF1C1030.toInt())
    }

    private fun Gfx.boots(kick: Float) {
        for (side in intArrayOf(-1, 1)) {
            save(); translate(180f + side * 25f, 412f); rotate(side * 0.2f + kick * (if (side > 0) 0.25f else 0f)); scale(side.toFloat(), 1f)
            // Upside down: sock, shaft, then the foot with its sole to the sky.
            line(0f, 0f, 0f, -20f, 0xFFF4F1FA.toInt(), 12f)
            fill(rrect(-10f, -52f, 20f, 34f, 5f), WC.satchel); fill(rrect(-11.5f, -24f, 23f, 7f, 3f), 0xFFB07A52.toInt())
            fill(rrect(-10f, -62f, 40f, 19f, 9f), WC.satchel); fill(rrect(-11f, -66f, 42f, 8f, 4f), 0xFF3B2418.toInt())
            restore()
        }
    }

    private fun Gfx.dent() {
        hole()
        val s = t - c.DENT; val up = t - c.RISE
        if (up < 700f) boots(bump(s, 900f, 260f) + bump(s, 1250f, 260f)) else boots(0f)
        for (i in 0 until 12) { val p = ramp(s, 0f, 2200f + 700 * hash(i, 61)); val a = TAU * i / 12; if (p < 1) glow(180 + cos(a) * (70 + 90 * p), 372 + sin(a) * (40 + 40 * p) - 50 * p, 38f + 40 * p, 0xFFD9B8C8.toInt(), 0.75f * (1 - p)) }
        if (up < 0f) return
        // The shell comes up empty, and stops where a star would.
        val u = Ease.io(ramp(up, 0f, 1300f)); val at = V(lerp(180f, 252f, u), lerp(330f, 78f, u) - 40 * sin(u * PIf)); val r = lerp(62f, 15f, u)
        glow(at.x, at.y, r * 3.4f, WC.gold, 0.7f)
        shell(at.x, at.y, r, u * TAU, 0f)
        val ping = ramp(up, 1300f, 1700f); if (ping > 0f && ping < 1f) stroke(circle(at.x, at.y, 16f + 44 * ping), rgba(WC.goldPale, 1 - ping), 2.4f)
        // One arm out of the hole, with a small light holding on to it.
        val lift = Ease.b(ramp(up, 800f, 1250f)); if (lift <= 0f) return
        save(); clip(Path().apply { addRect(-300f, -300f, 700f, 336f, Path.Direction.CW) })
        val y = lerp(420f, 0f, lift); sleeve(118f, 352f + y, 112f, 312f + y, 122f, 262f + y); peach(117f, 300f + y, 13f, 0f, -0.25f + 0.05f * sin(t * 0.004f)); restore()
    }

    /** Sitting up in it. Then the last thing the shell was carrying comes down. */
    private fun Gfx.bonk() {
        hole()
        val hit = t - c.BONK; val duck = 7 * bump(hit, 0f, 260f)
        val body = begin(); body.moveTo(160f, 312f + duck); body.quadTo(148f, 336f, 144f, 366f); body.quadTo(180f, 380f, 216f, 366f); body.quadTo(212f, 336f, 200f, 312f + duck); body.close(); fill(body, WC.robe)
        boots(0f)
        sleeve(198f, 322f + duck, 224f, 344f, 214f, 362f)
        sleeve(162f, 322f + duck, 128f, 330f, 126f, 288f); peach(134f, 316f, 12f, 0f, -0.3f + 0.05f * sin(t * 0.004f))
        head(180f, 284f + duck, 1.25f, if (hit in 0f..500f) 0.08f else -0.05f, if (hit in 0f..420f) "wince" else "calm", "flat", 0.1f, t)
        // Dirt on the hood, and a bit of the hill.
        for (i in 0 until 5) fill(circle(158f + i * 11, 258f + duck + 5 * hash(i, 70), 1.6f + hash(i, 71)), 0xFF8A6892.toInt())
        val top = 248f
        if (hit < 0f) { val u = ramp(hit, -650f, 0f); apple(182f, lerp(-80f, top, u * u), 10f, 0.4f) }
        else { val u = ramp(hit, 0f, 700f); val ground = 372f; apple(182f + 88 * u, top + (ground - top) * u * u - 60 * sin(PIf * u) * (1 - 0.3f * u), 10f, 5 * u) }
        if (hit in 0f..260f) for (i in 0 until 5) { val a = -PIf * (0.15f + 0.175f * i); val k = 16 + hit * 0.06f; line(182 + cos(a) * k, top + 8 + sin(a) * k, 182 + cos(a) * (k + 9), top + 8 + sin(a) * (k + 9), WC.goldPale, 2.2f) }
    }
}
