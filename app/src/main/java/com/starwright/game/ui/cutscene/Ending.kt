package com.starwright.game.ui.cutscene

import android.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.starwright.game.ui.art.wren.Ease
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.V
import com.starwright.game.ui.art.wren.WC
import com.starwright.game.ui.art.wren.WrenFonts
import com.starwright.game.ui.art.wren.bump
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.art.wren.lerp
import com.starwright.game.ui.art.wren.ramp
import com.starwright.game.ui.art.wren.rgba
import com.starwright.game.ui.cutscene.Bedroom.drawRoom
import com.starwright.game.ui.cutscene.Bedroom.drawStool
import com.starwright.game.ui.cutscene.Bedroom.drawWren
import com.starwright.game.ui.cutscene.Bedroom.head
import com.starwright.game.ui.cutscene.Bedroom.patches
import com.starwright.game.ui.cutscene.Bedroom.sky
import com.starwright.game.ui.cutscene.Props.twinkle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/** The first good night (chapter 30), in ms: the lighthouse, the roof, the room, and the very first picture again. */
object EndingCut : Cut(38200f) {
    const val ROOF = 2800f; const val RIDGE = 9900f; const val WINDOW = 17900f; const val SILL = 21200f; const val CHART = 22900f; const val PIP = 24500f
    const val BED = 26000f; const val LAST = 30000f
    /** Her eyes go from the first star to the second, then shut; then the third star blinks. */
    const val SECOND = 31900f; const val SHUT = 33400f; const val THREE = 34900f

    override val beats = listOf(
        Beat(0f, 1800f), Beat(ROOF, 4500f), Beat(5900f, 7000f), Beat(8100f, 8900f), Beat(RIDGE, 11800f), Beat(13000f, 14000f), Beat(14900f, 16300f), Beat(WINDOW, 19500f),
        Beat(SILL, 22000f), Beat(CHART, 23800f), Beat(PIP, 25400f), Beat(BED, 26700f), Beat(27300f, 28000f), Beat(28500f, 29300f), Beat(LAST, 32600f), Beat(SHUT, 34300f), Beat(THREE, 35400f),
    )
    override val cues = listOf(
        Cue(0, 3200f, 5850f), Cue(1, 5900f, 8050f), Cue(2, 8100f, 9850f), Cue(3, 10200f, 12950f), Cue(4, 13000f, 14850f), Cue(5, 14900f, 17850f), Cue(6, WINDOW, 21150f),
        Cue(7, 21500f, 25900f), Cue(8, 26100f, 27250f), Cue(9, 27300f, 28450f), Cue(10, 28500f, 29900f), Cue(11, 30700f, SHUT), Cue(12, THREE, 36600f),
    )
}

internal class EndingFrame(d: DrawScope, t: Float, g: Gfx) : CutFrame(d, t, g) {
    private val c = EndingCut
    private fun said(line: Int) = c.cues[line].let { ramp(t, it.from, it.from + 250) * (1 - ramp(t, it.to - 250, it.to)) }

    fun draw() = with(d) {
        drawIntoCanvas { n ->
            g.on(n.nativeCanvas)
            when {
                t < c.ROOF -> stage(180f, 250f, 1.05f - 0.05f * ramp(t, 0f, c.ROOF)) { lighthouse() }
                t < c.RIDGE -> stage(180f, 278f, 1f) { roof() }
                t < c.WINDOW -> stage(184f, 112f, 1.55f) { roof() }
                t < c.SILL -> stage(180f, 372f, 2f) { roof() }
                t < c.CHART -> room(116f, lerp(215f, 176f, Ease.s(ramp(t, c.SILL, c.CHART))), 1.65f)
                t < c.PIP -> stage(180f, 268f, 1f + 0.03f * ramp(t, c.CHART, c.PIP)) { chart() }
                t < c.BED -> room(306f, 352f, 2.3f)
                t < c.LAST -> room(252f, 372f, 1.9f)
                // The very first picture again.
                else -> room(180f, 320f, 1f)
            }
        }
        val cut = listOf(c.ROOF, c.SILL).maxOf { bump(t, it - 260, 520f) }
        val dark = maxOf(1 - ramp(t, 0f, 900f), cut, ramp(t, c.length - 1500, c.length - 200))
        if (dark > 0f) drawRect(Color.Black.copy(alpha = dark))
    }

    // ---- outside -------------------------------------------------------------------------------

    /** The last thing still awake on the shore, with somebody asleep on its rail. */
    private fun Gfx.lighthouse() {
        rect(-900f, -900f, 2200f, 1000f, 0xFF1B2050.toInt()); sky(-900f, -200f, 2200f, 600f); twinkle(70, 260f, t, 110)
        rect(-900f, 392f, 2200f, 1400f, 0xFF35457F.toInt())
        for (i in 0 until 40) { val y = 398f + i * i * 0.13f; rect(-330f + 1000 * hash(i, 111) + 6 * sin(t * 0.001f + i), y, 26f + i, 1.4f + i * 0.04f, rgba(0xFF8F9ACF.toInt(), 0.45f)) }
        val lamp = V(190f, 150f); val turn = sin(t * 0.0011f)
        // The beam goes round: wide when it points along the shore, gone when it points at us.
        for (side in intArrayOf(-1, 1)) { val a = max(0f, side * turn); val p = begin(); p.moveTo(lamp.x, lamp.y - 5); p.lineTo(lamp.x + side * 700, lamp.y - 110 * a - 14); p.lineTo(lamp.x + side * 700, lamp.y + 110 * a + 14); p.lineTo(lamp.x, lamp.y + 5); p.close(); fill(p, linear(lamp.x, 0f, lamp.x + side * 520, 0f, 0f to rgba(WC.goldPale, 0.6f * a), 1f to rgba(WC.goldPale, 0f))) }
        val rock = begin(); rock.moveTo(40f, 440f); rock.quadTo(90f, 372f, 180f, 370f); rock.quadTo(290f, 368f, 352f, 440f); rock.close(); fill(rock, 0xFF2A2450.toInt())
        val tower = begin(); tower.moveTo(142f, 384f); tower.lineTo(160f, 196f); tower.lineTo(220f, 196f); tower.lineTo(238f, 384f); tower.close(); fill(tower, 0xFFD9CFE6.toInt())
        save(); clip(Path(tower)); for (i in 0..1) rect(100f, 236f + i * 74, 200f, 36f, 0xFFB9506B.toInt()); fill(begin().apply { addRect(196f, 190f, 260f, 390f, Path.Direction.CW) }, linear(196f, 0f, 240f, 0f, 0f to 0x00000000, 1f to 0x88140E2B.toInt())); restore()
        fill(rrect(182f, 348f, 20f, 34f, 10f), 0xFF3B2F57.toInt()); fill(rrect(184f, 282f, 13f, 18f, 6f), WC.gold)
        rect(148f, 188f, 84f, 10f, 0xFF3B2F57.toInt())
        fill(rrect(166f, 126f, 48f, 62f, 3f), 0xFFFFE9A8.toInt()); glow(lamp.x, lamp.y, 120f, WC.gold, 0.75f); fill(circle(lamp.x, lamp.y, 11f), WC.white)
        for (i in 0..3) line(166f + i * 16, 126f, 166f + i * 16, 188f, 0xFF3B2F57.toInt(), 2.4f)
        val cap = begin(); cap.moveTo(158f, 127f); cap.quadTo(170f, 98f, 190f, 90f); cap.quadTo(210f, 98f, 222f, 127f); cap.close(); fill(cap, 0xFFB9506B.toInt()); fill(circle(190f, 88f, 5f), 0xFFB9506B.toInt())
        for (i in 0..6) line(150f + i * 13.4f, 170f, 150f + i * 13.4f, 190f, 0xFF3B2F57.toInt(), 1.8f); line(146f, 170f, 234f, 170f, 0xFF3B2F57.toInt(), 3f)
        moth(226f, 168f, 1f, 0f, true)
    }

    private fun Gfx.moth(x: Float, y: Float, k: Float, flap: Float, asleep: Boolean) {
        save(); translate(x, y); scale(k)
        val dusty = 0xFFD8C3A5.toInt(); val dark = 0xFF9C8468.toInt()
        for (side in intArrayOf(-1, 1)) {
            save(); scale(side * (if (asleep) 0.62f else 0.45f + 0.55f * abs(flap)), 1f)
            val low = begin(); low.moveTo(0f, -9f); low.quadTo(20f, -8f, 17f, 3f); low.quadTo(8f, 5f, 0f, -3f); low.close(); fill(low, dark)
            val high = begin(); high.moveTo(0f, -13f); high.quadTo(16f, -26f, 25f, -17f); high.quadTo(25f, -5f, 0f, -6f); high.close(); fill(high, dusty); fill(circle(16f, -15f, 3f), 0xFF7A5F8F.toInt()); fill(circle(16f, -15f, 1.2f), WC.goldPale)
            restore()
        }
        fill(ellipse(0f, -8f, 4.2f, 8.5f), 0xFFF0E4D0.toInt()); fill(circle(0f, -17f, 5f), 0xFFF0E4D0.toInt())
        for (side in intArrayOf(-1, 1)) {
            stroke(begin().apply { moveTo(side * 1.6f, -21f); quadTo(side * 4f, -28f, side * 8f, -28f) }, dark, 1.2f)
            if (asleep) line(side * 2.1f - 1.1f, -17f, side * 2.1f + 1.1f, -17f, WC.ink, 0.9f) else fill(circle(side * 2.1f, -17.4f, 1.1f), WC.ink)
        }
        restore()
    }

    /** Wren's house: Hush behind the ridge, the window open below, and Dottie over both of them. */
    private fun Gfx.roof() {
        rect(-900f, -900f, 2200f, 1000f, 0xFF151A45.toInt()); sky(-900f, -330f, 2200f, 900f); twinkle(90, 260f, t, 120)
        Bedroom.STARS.forEachIndexed { i, _ ->
            // The same three she'll be counting, in the same order.
            val v = listOf(V(84f, 62f), V(136f, 34f), V(188f, 62f))[i]; val a = if (i == 0) 0.75f + 0.25f * max(said(0), said(2)) else 0.55f
            val talk = if (i == 0) max(said(0), said(2)) * (0.5f + 0.5f * sin(t * 0.012f)) else 0f
            glow(v.x, v.y, 34f + 16 * talk, WC.goldPale, 0.6f * a); fill(star4(v.x, v.y, 11f + 3 * talk, 3.8f, 0f), rgba(WC.goldPale, a))
        }
        hush()
        val ridge = 172f
        val slope = begin(); slope.moveTo(96f, ridge); slope.lineTo(264f, ridge); slope.lineTo(372f, 318f); slope.lineTo(-12f, 318f); slope.close(); fill(slope, 0xFF5A3550.toInt())
        save(); clip(Path(slope))
        for (r in 0..7) { val y = ridge + 6 + r * 19f; for (i in -1..24) { val x = i * 17f + (r % 2) * 8.5f - 14; fill(rrect(x, y - 12, 16f, 24f, 7f), if ((i * 7 + r * 3) % 5 == 0) 0xFF7A4660.toInt() else 0xFF683C58.toInt()); stroke(begin().apply { moveTo(x, y + 4); quadTo(x + 8, y + 16, x + 16, y + 4) }, 0xFF43273F.toInt(), 1.4f) } }
        restore()
        // The glow behind it catches the tiles along the top.
        val lit = shine(); line(96f, ridge, 264f, ridge, mixed(lit), 7f); line(98f, ridge - 2.5f, 262f, ridge - 2.5f, rgba(0xFFD9CCFF.toInt(), 0.25f + 0.6f * lit), 2f)
        save(); clip(Path(slope)); fill(begin().apply { addRect(-20f, ridge, 380f, ridge + 40, Path.Direction.CW) }, linear(0f, ridge, 0f, ridge + 40, 0f to rgba(0xFFB79CFF.toInt(), 0.3f * lit), 1f to 0x00B79CFF)); restore()
        rect(280f, 158f, 30f, 72f, 0xFF4A3B66.toInt()); rect(275f, 152f, 40f, 9f, 0xFF643E2C.toInt())
        rect(16f, 316f, 328f, 1500f, 0xFF6B5A86.toInt()); rect(-14f, 312f, 388f, 8f, 0xFF43273F.toInt())
        for (i in 0..5) rect(16f + i * 65.6f, 320f, 5f, 1500f, 0xFF4A3B66.toInt())
        fill(ellipse(180f, 640f, 700f, 130f), 0xFF23304A.toInt())
        window()
    }

    /** How brightly Hush is shining. */
    private fun shine() = 0.3f + 0.6f * Ease.s(ramp(t, c.RIDGE, c.RIDGE + 700)) * (1 - 0.5f * ramp(t, c.WINDOW, c.SILL)) + 0.05f * sin(t * 0.002f)
    private fun mixed(a: Float) = com.starwright.game.ui.art.wren.mixHex(0xFF643E2C.toInt(), 0xFFB79CFF.toInt(), 0.7f * a)

    private fun Gfx.hush() {
        val lit = shine(); val peek = Ease.s(ramp(t, c.RIDGE, c.RIDGE + 900)); val top = lerp(196f, 126f, peek)
        glow(196f, 176f, 150f, 0xFFB79CFF.toInt(), 0.75f * lit)
        fill(ellipse(196f, top + 62, 66f, 62f), 0xFF120B27.toInt()); stroke(ellipse(196f, top + 62, 66f, 62f), rgba(0xFF9A86D8.toInt(), 0.9f), 2f)
        for (i in 0 until 16) fill(circle(146f + 100 * hash(i, 130), top + 12 + 34 * hash(i, 131), 0.8f + hash(i, 132)), rgba(WC.goldPale, 0.6f))
        // Eyes on the moth, which is going round and round in front of them.
        val spin = t * 0.0016f; val moth = V(212f + 46 * sin(spin), 118f + 14 * sin(spin * 2.3f)); val blink = 1 - max(bump(t, 12400f, 260f), bump(t, 16900f, 260f))
        for (side in intArrayOf(-1, 1)) fill(ellipse(196f + side * 17 + 5 * sin(spin), top + 28, 6f, 6.6f * blink.coerceAtLeast(0.12f)), 0xFFC7A8FF.toInt())
        if (t >= c.RIDGE && t < c.WINDOW) moth(moth.x, moth.y - 8, 0.85f, sin(t * 0.03f), false)
    }

    private fun Gfx.window() {
        rect(112f, 334f, 136f, 104f, 0xFF643E2C.toInt())
        save(); clip(Path(rrect(118f, 340f, 124f, 92f, 2f)))
        rect(100f, 330f, 160f, 120f, 0xFF2E2450.toInt()); glow(180f, 372f, 90f, 0xFF8C6BB8.toInt(), 0.5f)
        // The quilt comes up to her chin.
        val up = Ease.s(ramp(t, 5000f, 6400f)); val y = lerp(424f, 404f, up)
        fill(rrect(150f, 376f, 62f, 34f, 12f), 0xFFEFE7F5.toInt()); head(180f, 390f, 0.72f, 0.06f, if (t > 19600f) "closed" else "calm", "flat", -0.1f, t)
        val quilt = begin(); quilt.moveTo(112f, y + 6); quilt.quadTo(180f, y - 8, 250f, y + 6); quilt.lineTo(250f, 450f); quilt.lineTo(112f, 450f); quilt.close()
        save(); clip(Path(quilt)); patches(108f, y - 10, 150f, 60f, 13f); restore()
        for (side in intArrayOf(-1, 1)) fill(circle(180f + side * 19, y + 1, 3.8f), WC.skin)
        restore()
        for (side in intArrayOf(-1, 1)) { val x = if (side < 0) 88f else 250f; fill(rrect(x, 336f, 22f, 100f, 2f), 0xFF8A5A3B.toInt()); for (i in 0..6) rect(x + 3, 344f + i * 13, 16f, 2.4f, 0xFF643E2C.toInt()) }
        rect(106f, 432f, 148f, 8f, 0xFFA9744C.toInt())
        // The pot, and the vine, from the other side.
        val p = begin(); p.moveTo(126f, 418f); p.lineTo(144f, 418f); p.lineTo(141f, 432f); p.lineTo(129f, 432f); p.close(); fill(p, 0xFFC0694A.toInt())
        val v = begin(); v.moveTo(135f, 418f); v.quadTo(112f, 410f, 113f, 372f); v.quadTo(108f, 340f, 150f, 336f); v.quadTo(200f, 330f, 246f, 338f); stroke(v, 0xFF5E9E57.toInt(), 2.4f)
        for (i in 0 until 9) { val q = i / 8f; val at = if (q < 0.4f) V(113f + 3 * sin(i * 2f), lerp(406f, 344f, q / 0.4f)) else V(lerp(120f, 242f, (q - 0.4f) / 0.6f), 335f + 2 * sin(i * 2f)); fill(ellipse(at.x + (if (i % 2 == 0) 4 else -4), at.y, 5f, 2.8f), 0xFF7DBB68.toInt()) }
    }

    // ---- inside --------------------------------------------------------------------------------

    private fun room(x: Float, y: Float, zoom: Float) = stage(x, y, zoom) {
        val eyes = when {
            t < 27200f -> "closed"
            t < 29500f -> "calm"
            t < c.LAST -> "closed"
            t < 30500f -> "closed"
            t < c.SHUT -> "calm"
            else -> "closed"
        }
        val look = if (t < c.LAST) -0.5f else lerp(-1f, -0.35f, Ease.s(ramp(t, c.SECOND, c.SECOND + 250)))
        val counting = t in c.LAST..c.SHUT
        // Each star is a little brighter while she's on it. The third one waits, then does its own.
        val first = 0.62f + if (counting) 0.38f * ramp(t, 30700f, 30900f) * (1 - ramp(t, c.SECOND, c.SECOND + 250)) else 0f
        val second = 0.62f + if (counting) 0.38f * ramp(t, c.SECOND, c.SECOND + 250) else 0f
        val third = 0.62f - 0.6f * bump(t, c.THREE - 260, 300f) + 0.38f * bump(t, c.THREE, 1300f)
        val s = BedroomState(t, eyes = eyes, mouth = if (eyes == "closed") "soft" else "flat", look = look, flown = 1f, home = true, stars = listOf(first, second, third))
        drawRoom(s); drawWren(s); drawStool(true)
    }

    /** The three spaces that were empty on the first night. */
    private fun Gfx.chart() {
        rect(-900f, -900f, 2200f, 2700f, 0xFF231B3A.toInt()); save(); alpha *= 0.4f; patches(-856f, -420f, 2072f, 1480f, 74f); restore(); rect(-900f, -900f, 2200f, 2700f, 0x66140E2B)
        glow(180f, 230f, 300f, 0xFFB98AC9.toInt(), 0.25f)
        val ink = 0xFF43386B.toInt(); val top = 130f; val paper = 0xFFF6E8C4.toInt()
        val sheet = Path(rrect(24f, top, 312f, 200f, 4f)); fill(sheet, linear(0f, top, 0f, top + 200, 0f to paper, 0.86f to 0xFFEAD8AC.toInt(), 1f to 0xFFCDB887.toInt())); stroke(sheet, 0xFFB39A66.toInt(), 1.6f)
        rect(180f, top, 1.2f, 200f, 0x55A08752); stroke(rrect(33f, top + 9, 294f, 182f, 3f), 0x889C8250.toInt(), 1.2f)
        val at = listOf(V(82f, 208f), V(180f, 188f), V(280f, 212f)); val p = begin(); at.forEachIndexed { i, v -> if (i == 0) p.moveTo(v.x, v.y) else p.lineTo(v.x, v.y) }; stroke(p, rgba(ink, 0.75f), 2f)
        at.forEachIndexed { i, v ->
            glow(v.x, v.y, 30f, WC.gold, 0.5f); fill(star4(v.x, v.y, 15f, 5.4f, 0f), ink); fill(star4(v.x, v.y, 8f, 3f, 0f), WC.gold)
            val box = rrect(v.x - 34, v.y + 23, 68f, 22f, 3f); fill(box, 0xFFFFF8E2.toInt()); stroke(box, rgba(ink, 0.55f), 1.2f)
            text(NAMES[i], v.x, v.y + 34, 16f, ink, WrenFonts.heading, 700)
        }
    }

    private companion object { val NAMES = listOf("Dottie", "Peach", "Hush") }
}
