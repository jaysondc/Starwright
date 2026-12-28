package com.starwright.game.ui.cutscene

import android.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.starwright.game.ui.art.svg.SvgDoc
import com.starwright.game.ui.art.wren.Ease
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.PIf
import com.starwright.game.ui.art.wren.V
import com.starwright.game.ui.art.wren.WC
import com.starwright.game.ui.art.wren.WrenFonts
import com.starwright.game.ui.art.wren.bump
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.art.wren.lerp
import com.starwright.game.ui.art.wren.ramp
import com.starwright.game.ui.art.wren.rgba
import com.starwright.game.ui.battle.Buzz
import com.starwright.game.ui.battle.CastBuzz
import com.starwright.game.ui.cutscene.Bedroom.head
import com.starwright.game.ui.cutscene.Props.burst
import com.starwright.game.ui.cutscene.Props.creature
import com.starwright.game.ui.cutscene.Props.peach
import com.starwright.game.ui.cutscene.Props.skyFill
import com.starwright.game.ui.cutscene.Props.twinkle
import com.starwright.game.ui.cutscene.Props.wren
import kotlin.math.max
import kotlin.math.sin

/** The hand that comes for Peach, and what happens to its thumb (chapter 29), in ms. */
object ThumbCut : Cut(16400f) {
    const val DARK = 2000f; const val HAND = 3700f; const val FACE = 5900f; const val WHAT = 7800f; const val BITE = 9200f
    const val JAWS = 10800f; const val CHOMP = 11080f; const val YELP = 12200f; const val UP = 13500f

    override val beats = listOf(
        Beat(0f, 1500f), Beat(DARK, 3400f), Beat(HAND, 5600f), Beat(FACE, 6900f), Beat(WHAT, 8400f), Beat(BITE, 10000f), Beat(JAWS, 11500f), Beat(YELP, 12500f), Beat(UP, 14600f),
    )
    override val cues = listOf(Cue(0, 6050f, WHAT), Cue(1, WHAT, BITE), Cue(2, BITE, JAWS), Cue(3, 13700f, 16300f))
    override val buzzes = listOf(CastBuzz(CHOMP, listOf(Buzz(160, 255), Buzz(120, 120))))
}

internal class ThumbFrame(d: DrawScope, t: Float, g: Gfx, val eater: SvgDoc?, val voiced: Boolean) : CutFrame(d, t, g) {
    private val c = ThumbCut
    /** The constellation. Peach is third from the end. */
    private val stars = listOf(V(28f, 172f), V(78f, 128f), V(128f, 104f), V(184f, 92f), V(238f, 104f), V(286f, 134f), V(330f, 178f))
    private val third = stars[4]

    fun draw() = with(d) {
        drawIntoCanvas { n ->
            g.on(n.nativeCanvas)
            when {
                t < c.DARK -> stage(180f, 270f, 1f) { sky(); lying() }
                t < c.HAND -> stage(lerp(180f, 205f, Ease.s(ramp(t, c.DARK, c.HAND))), 140f, 1.45f) { sky() }
                t < c.FACE -> stage(205f, 140f, 1.45f) { sky(); hand(Ease.s(ramp(t, c.HAND, c.FACE - 300)), 0f) }
                t < c.WHAT -> face("one", 1f)
                t < c.BITE -> stage(180f, 240f, 1f) { mouthful() }
                t < c.JAWS -> face("one", 1.08f)
                t < c.YELP -> chomp()
                t < c.UP -> stage(205f, 160f, 1.2f) { sky(); hand(1 - Ease.io(ramp(t, c.YELP + 200, c.YELP + 1150)), 1f); yelp() }
                else -> stage(180f, 270f, 1f) { sky(); up() }
            }
        }
        if (t in c.CHOMP..c.CHOMP + 90) drawRect(Color.White)
        val dark = max(1 - ramp(t, 0f, 300f), ramp(t, c.length - 260, c.length - 30))
        if (dark > 0f) drawRect(Color.Black.copy(alpha = dark))
    }

    /** How much of a star at [x] shows. Something comes in from the left in front of them, and leaves in a hurry. */
    private fun shows(x: Float): Float {
        val edge = if (t < c.YELP) lerp(-420f, 205f, ramp(t, c.DARK + 100, c.HAND - 100)) else lerp(205f, -420f, Ease.s(ramp(t, c.YELP + 550, c.YELP + 1150)))
        return ramp(x, edge - 14, edge + 14)
    }

    private fun Gfx.sky() {
        skyFill(0xFF120C30.toInt(), 0xFF35266F.toInt(), 0xFFA8638F.toInt(), 410f)
        twinkle(90, 330f, t, 80) { x, _ -> shows(x) }
        val p = begin(); stars.forEachIndexed { i, v -> if (i == 0) p.moveTo(v.x, v.y) else p.lineTo(v.x, v.y) }; stroke(p, rgba(WC.gold, 0.35f), 1.8f)
        stars.forEachIndexed { i, v ->
            if (i == 4) return@forEachIndexed
            val a = shows(v.x); glow(v.x, v.y, 26f, WC.gold, 0.55f * a); fill(star4(v.x, v.y, 10f, 3.8f, 0f), rgba(WC.goldPale, 0.12f + 0.88f * a))
        }
        // Nearly off. Each blink is longer than the last.
        val open = if (t > c.YELP) 1f else 0.75f * (1 - max(bump(t, 500f, 500f), ramp(t, 1200f, 1700f)))
        peach(third.x, third.y, 13f, open, 0.06f * sin(t * 0.002f), 0.85f + 0.15f * sin(t * 0.003f))
        rect(-900f, 408f, 2200f, 1500f, 0xFF3A2F78.toInt()); rect(-900f, 408f, 2200f, 5f, 0xFF7A68BE.toInt())
        for (i in 0 until 26) rect(-330f + 1000 * hash(i, 85), 424f + 170 * hash(i, 86), 16f, 1.6f, rgba(0xFF8F80D0.toInt(), 0.5f))
    }

    /** Flat on her back with the staff beside her, and the Star-Eater keeping very still. */
    private fun Gfx.lying() {
        creature(eater, 300f, 470f, 0.95f, t)
        fill(ellipse(118f, 478f, 74f, 9f), 0x66140E2B)
        save(); translate(196f, 452f); rotate(-PIf / 2)
        wren(0f, 0f, 1.25f, t, shadow = false) { eyes = "closed"; mouth = "soft"; this["hold"] = 0f; this["fx"] = 13f; this["fy"] = -30f; this["bx"] = -8f; this["by"] = -31f; this["hx"] = 33f; this["sa"] = 0.02f; this["glow"] = 0.4f; this["bob"] = 0.5f }
        restore()
    }

    /** The hand from above, [near] 0 to 1, with its thumb and finger closing on Peach. [hurt] shakes it. */
    private fun Gfx.hand(near: Float, hurt: Float) {
        val far = 1 - near
        save(); translate(third.x - 4 - 420 * far, third.y + 3 - 330 * far + (if (hurt > 0f) 14 * sin(t * 0.06f) else 0f)); rotate(0.62f + (if (hurt > 0f) 0.2f * sin(t * 0.05f) else 0.02f * sin(t * 0.002f))); scale(1.15f)
        val gap = lerp(34f, 17f, near) + 12 * hurt; val skin = 0xFF120B27.toInt(); val rim = 0xFF8F7BD6.toInt()
        fun Gfx.limb(wide: Float, color: Int, p: Path) = stroke(p, color, wide)
        for ((grow, color) in listOf(7f to rim, 0f to skin)) {
            // Three fingers curled out of the way, the arm, the palm, then the finger and the thumb.
            for (i in 0..2) limb(36f + grow, color, Path().apply { moveTo(-150f, -30f + i * 20); quadTo(-86f + i * 4, -92f + i * 14, -92f - i * 12, -38f + i * 14) })
            limb(104f + grow, color, Path().apply { moveTo(-205f, 0f); lineTo(-900f, -40f) })
            fill(ellipse(-186f, 0f, 74f + grow / 2, 68f + grow / 2), color)
            limb(33f + grow, color, Path().apply { moveTo(-150f, -34f); quadTo(-74f, -86f, -8f, -gap - 6) })
            limb(37f + grow, color, Path().apply { moveTo(-156f, 36f); quadTo(-84f, 78f, -8f, gap + 8) })
        }
        for (i in 0 until 22) { val x = -120f - 330 * hash(i, 90); val y = -40f + 80 * hash(i, 91); fill(circle(x, y, 1f + 1.6f * hash(i, 92)), rgba(0xFFC9BCF5.toInt(), 0.35f + 0.35f * sin(t * 0.003f + i))) }
        if (hurt > 0f) { fill(circle(-12f, gap + 8, 21f), 0xFFD9577A.toInt()); for (i in 0..2) line(-26f + i * 11, gap - 26, -30f + i * 15, gap - 40, WC.goldPale, 3f) }
        restore()
    }

    /** Close on Wren, lying down. One eye is all this needs. */
    private fun face(open: String, zoom: Float) = stage(180f, 230f, zoom) {
        rect(-900f, -900f, 2200f, 2700f, 0xFF2D2462.toInt()); glow(330f, -40f, 420f, Props.PEACH, 0.3f)
        for (i in 0 until 30) rect(-330f + 1000 * hash(i, 95), -300f + 1000 * hash(i, 96), 26f, 2.4f, rgba(0xFF8F80D0.toInt(), 0.3f))
        fill(ellipse(200f, 330f, 170f, 26f), 0x66140E2B)
        val body = begin(); body.moveTo(262f, 176f); body.quadTo(420f, 160f, 900f, 170f); body.lineTo(900f, 330f); body.quadTo(420f, 340f, 262f, 300f); body.close(); fill(body, WC.robe)
        val asleep = t < c.FACE + 350
        head(172f, 236f, 3.5f, -PIf / 2 + 0.12f, if (asleep) "closed" else open, if (asleep) "soft" else "flat", 0.4f, t)
    }

    private fun Gfx.mouthful() {
        skyFill(0xFF120C30.toInt(), 0xFF35266F.toInt(), 0xFFA8638F.toInt(), 700f); twinkle(60, 520f, t, 80)
        // Its face sits high and to the left of its own drawing.
        creature(eater, 318f, 486f, 2.9f, t)
    }

    /** Everything stops on this one. */
    private fun chomp() {
        val shut = Ease.i(ramp(t, c.JAWS, c.CHOMP)); val held = t >= c.CHOMP; val hit = t - c.CHOMP
        val kick = if (held) 12 * (1 - ramp(hit, 0f, 260f)) else 0f
        stage(180f + kick * sin(hit * 0.09f), 250f, 1f) {
            rect(-900f, -900f, 2200f, 2700f, if (held) 0xFFB3264E.toInt() else 0xFF1A0F33.toInt())
            burst(180f, 250f, 150f, 60, if (held) 5 else (t / 45).toInt(), if (held) 0xFFFFE9A8.toInt() else 0xFF9C86E0.toInt(), if (held) 0.8f else 0.7f)
            // The thumb, in from the left.
            val rim = 0xFFC9BCF5.toInt(); val skin = 0xFF120B27.toInt()
            for ((grow, color) in listOf(8f to rim, 0f to skin)) line(-700f, 190f, 186f, 254f, color, 92f + grow)
            fill(ellipse(196f, 250f, 26f, 32f), 0xFF2D2152.toInt()); stroke(ellipse(196f, 250f, 26f, 32f), rim, 2.5f)
            val open = lerp(330f, 0f, shut)
            for (side in intArrayOf(-1, 1)) {
                val gum = 250f + side * (104f + open)
                rect(-900f, if (side < 0) gum - 74 else gum, 2200f, 74f, 0xFF1B1136.toInt()); rect(-900f, if (side < 0) gum - 16 else gum, 2200f, 16f, 0xFFE05A7C.toInt())
                for (i in -9..13) { val x = i * 46f + (if (side > 0) 23f else 0f); val p = begin(); p.moveTo(x, gum); p.lineTo(x + 46, gum); p.quadTo(x + 34, gum - side * 34, x + 23, gum - side * 70); p.quadTo(x + 12, gum - side * 34, x, gum); p.close(); fill(p, 0xFFFFF8E6.toInt()); stroke(p, 0xFF1A0F33.toInt(), 2.5f) }
            }
            if (held) {
                val slam = lerp(2.4f, 1f, Ease.o(ramp(hit, 60f, 220f)))
                save(); translate(180f, 52f); rotate(-0.13f); scale(slam); alpha *= ramp(hit, 60f, 130f)
                text("CHOMP", 0f, 0f, 92f, WC.gold, WrenFonts.heading, 700, outline = WC.night, outlineWidth = 18f); restore()
            }
        }
    }

    private fun Gfx.yelp() {
        val u = ramp(t, c.YELP + 650, c.YELP + 1300); if (u <= 0f || u >= 1f) return
        save(); translate(120f, 40f - 16 * u); rotate(-0.2f); alpha *= 1 - u * u; if (voiced) text("ow!", 0f, 0f, 25f, 0xFFC9BCF5.toInt(), WrenFonts.heading, 700, outline = WC.night, outlineWidth = 5f); restore()
    }

    /** Already up, and already cross. */
    private fun Gfx.up() {
        val s = t - c.UP; val pop = Ease.b(ramp(s, 0f, 260f))
        creature(eater, 308f, 470f, 0.95f, t)
        fill(ellipse(128f, 470f, 58f, 9f), 0x66140E2B)
        wren(128f, 468f + 40 * (1 - pop), 2.05f, t, shadow = false) {
            this["lean"] = 0.07f; this["hx"] = lerp(28f, 35f, pop); this["hy"] = lerp(-34f, -58f, pop); this["sa"] = 0.34f; this["sg"] = 0.36f
            this["bx"] = -27f; this["by"] = -40f; this["look"] = -0.5f; this["head"] = -0.06f; this["bob"] = 0.4f; eyes = "focus"; mouth = "flat"
        }
    }
}
