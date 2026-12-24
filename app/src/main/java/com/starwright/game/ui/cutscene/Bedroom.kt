package com.starwright.game.ui.cutscene

import android.graphics.Path
import com.starwright.game.ui.art.wren.Ease
import com.starwright.game.ui.art.wren.Frame
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.PIf
import com.starwright.game.ui.art.wren.REST
import com.starwright.game.ui.art.wren.Source
import com.starwright.game.ui.art.wren.TAU
import com.starwright.game.ui.art.wren.V
import com.starwright.game.ui.art.wren.WC
import com.starwright.game.ui.art.wren.WrenFonts
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.art.wren.clamp
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.art.wren.lerp
import com.starwright.game.ui.art.wren.mixHex
import com.starwright.game.ui.art.wren.rgba
import kotlin.math.cos
import kotlin.math.sin

/** How Wren is in her bed. */
enum class BedPose { LYING, SITTING, EDGE }

/** Everything that can change in the bedroom from one moment to the next. */
class BedroomState(
    val now: Float,
    val pose: BedPose = BedPose.LYING,
    val eyes: String = "closed",
    val mouth: String = "soft",
    /** Where she looks, in her own terms: -1 is up at the window when she lies down, and left when she sits. */
    val look: Float = 0f,
    val tilt: Float = 0f,
    /** The quilt pulled over her head, 0 to 1. */
    val covered: Float = 0f,
    /** The gull's peck and its pull on the vine, 0 to 1. */
    val peck: Float = 0f,
    val pull: Float = 0f,
    /** 0 while the gull stands on the sill, 1 once it has flown out of sight. */
    val flown: Float = 0f,
    val quilt: Boolean = true,
    val chartHere: Boolean = true,
    /** The last night of the story: the vine is up round the window, the lighthouse is lit and Pip is on the bedpost. */
    val home: Boolean = false,
    /** How brightly each of the three stars over the sill shines. */
    val stars: List<Float> = emptyList(),
)

/**
 * Wren's bedroom, the first and last picture of the game. The room is drawn around a 360-wide stage: the open window
 * and its sill on the left, the bed under it, her pillow on the right. Walls and floor run on past the stage so any
 * screen shape is filled.
 */
object Bedroom {
    private const val WALL = 0xFF4A3B66.toInt(); private const val WALL_DARK = 0xFF3B2F57.toInt(); private const val BEAM = 0xFF2C2244.toInt()
    private const val FLOOR = 0xFF33274B.toInt(); private const val FLOOR_LINE = 0xFF291F3F.toInt()
    private const val OAK = 0xFF8A5A3B.toInt(); private const val OAK_DARK = 0xFF643E2C.toInt(); private const val OAK_LIGHT = 0xFFA9744C.toInt()
    private const val LINEN = 0xFFEFE7F5.toInt(); private const val LINEN_SHADE = 0xFFC9BFE0.toInt()
    private const val STEM = 0xFF5E9E57.toInt(); private const val LEAF = 0xFF7DBB68.toInt(); private const val POD = 0xFFA6D67B.toInt()
    private const val PETAL = 0xFFF79BB5.toInt(); private const val PETAL_DEEP = 0xFFE0708F.toInt()
    private val PATCHES = intArrayOf(0xFFB9506B.toInt(), 0xFF3F8F8A.toInt(), 0xFFD9A441.toInt(), 0xFF5B57A6.toInt(), 0xFFC9785A.toInt(), 0xFF7C6BB5.toInt())

    /** Head size against her battle figure, and where her head rests in each pose. */
    private const val HEAD = 1.3f
    private const val LIE = 1.36f
    fun headAt(s: BedroomState): V = when (s.pose) {
        BedPose.LYING -> V(284f, 397f - 5 * s.pull)
        BedPose.SITTING -> V(238f, 340f)
        BedPose.EDGE -> V(196f, 378f)
    }

    /** The flower caught in her bangs. */
    fun flowerAt(s: BedroomState): V {
        val c = headAt(s); val a = if (s.pose == BedPose.LYING) LIE else s.tilt
        val x = -11f * HEAD; val y = -12.5f * HEAD
        return V(c.x + x * cos(a) - y * sin(a), c.y + x * sin(a) + y * cos(a))
    }

    // ---- the vine ---------------------------------------------------------------------------

    private val POT = V(92f, 236f)

    /** The vine from the pot, over the sill and across the bed to the flower; a tug at the pod draws it straight. */
    private fun vine(s: BedroomState): List<V> {
        val f = flowerAt(s)
        val lying = s.pose == BedPose.LYING
        val pod = V(132f, 252f)
        val held = V(lerp(pod.x, 148f, s.pull), lerp(pod.y, 236f, s.pull))
        val knots = if (lying) listOf(POT, V(106f, 222f), held, V(132f, 300f), V(140f, 366f), V(186f, 383f), V(228f, 361f), V(258f, 352f), f)
        else if (s.pose == BedPose.EDGE) listOf(POT, V(106f, 222f), held, V(128f, 306f), V(116f, 356f), V(122f, 392f), V(f.x - 36, f.y + 4), V(f.x - 16, f.y - 12), f)
        else listOf(POT, V(106f, 222f), held, V(134f, 300f), V(142f, 352f), V(170f, 386f), V(f.x - 34, f.y + 26), V(f.x - 14, f.y - 8), f)
        // Straight from the gull's beak to the flower.
        val tight = knots.mapIndexed { i, k ->
            if (i < 3) k else { val u = (i - 2f) / (knots.size - 3); V(lerp(k.x, lerp(held.x, f.x, u), s.pull * 0.92f), lerp(k.y, lerp(held.y, f.y, u), s.pull * 0.92f)) }
        }
        val out = ArrayList<V>()
        for (i in 0 until tight.size - 1) {
            val a = tight[maxOf(0, i - 1)]; val b = tight[i]; val c = tight[i + 1]; val d = tight[minOf(tight.size - 1, i + 2)]
            for (j in 0 until 8) out += V(catmull(a.x, b.x, c.x, d.x, j / 8f), catmull(a.y, b.y, c.y, d.y, j / 8f))
        }
        return out + tight.last()
    }

    private fun catmull(a: Float, b: Float, c: Float, d: Float, t: Float) =
        0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t)

    /** A point part way along the vine at rest, for the camera to follow. */
    fun alongVine(u: Float): V {
        val pts = vine(BedroomState(0f)); val x = clamp(u, 0f, 1f) * (pts.size - 1); val i = minOf(x.toInt(), pts.size - 2)
        return V(lerp(pts[i].x, pts[i + 1].x, x - i), lerp(pts[i].y, pts[i + 1].y, x - i))
    }

    private fun Gfx.drawVine(s: BedroomState) {
        val pts = vine(s)
        val p = begin(); pts.forEachIndexed { i, v -> if (i == 0) p.moveTo(v.x, v.y) else p.lineTo(v.x, v.y) }
        stroke(p, mixHex(STEM, 0xFF1A1530.toInt(), 0.35f), 4.4f); stroke(p, STEM, 2.8f)
        // She has the end of it under the quilt with her.
        val shown = if (s.covered > 0.5f) pts.size - 12 else pts.size - 3
        for (i in 3 until shown step 4) {
            val v = pts[i]; val w = pts[i + 1]; val side = if (i / 4 % 2 == 0) 1 else -1
            val a = kotlin.math.atan2(w.y - v.y, w.x - v.x) + side * 1.05f + 0.1f * sin(s.now * 0.0016f + i)
            save(); translate(v.x, v.y); rotate(a)
            val leaf = begin(); leaf.moveTo(0f, 0f); leaf.quadTo(6f, -6f, 14f, 0f); leaf.quadTo(6f, 6f, 0f, 0f); leaf.close()
            fill(leaf, LEAF); line(1f, 0f, 11f, 0f, STEM, 0.8f)
            restore()
        }
        for (i in listOf(9, 30, 45)) if (i < shown) { val v = pts[i]; flower(v.x + 2, v.y - 5, 4.4f, 0.3f * i) }
        // The pod the gull is after.
        val h = pts[16]
        save(); translate(h.x, h.y); rotate(lerp(1.5f, -0.4f, s.pull))
        fill(rrect(0f, -3.4f, 21f, 6.8f, 3.4f), POD)
        for (i in 0 until 4) fill(circle(4f + i * 4.4f, 0f, 1.9f), 0xFFC9EFA0.toInt())
        restore()
    }

    fun Gfx.flower(x: Float, y: Float, r: Float, rot: Float) {
        for (i in 0 until 5) { val a = rot + i * TAU / 5; fill(circle(x + cos(a) * r * 0.75f, y + sin(a) * r * 0.75f, r * 0.62f), if (i % 2 == 0) PETAL else 0xFFFFB6C9.toInt()) }
        fill(circle(x, y, r * 0.42f), PETAL_DEEP)
    }

    // ---- the room ---------------------------------------------------------------------------

    fun Gfx.drawRoom(s: BedroomState) {
        rect(-900f, -900f, 2200f, 1408f, WALL)
        for (i in -9..14) { rect(i * 62f - 2, -900f, 3f, 1408f, WALL_DARK) }
        // The slope of the roof overhead.
        val roof = begin(); roof.moveTo(-900f, -900f); roof.lineTo(1300f, -900f); roof.lineTo(1300f, 200f); roof.lineTo(700f, 60f); roof.lineTo(180f, -62f); roof.lineTo(-340f, 60f); roof.lineTo(-900f, 200f); roof.close()
        fill(roof, BEAM)
        val edge = begin(); edge.moveTo(-900f, 200f); edge.lineTo(-340f, 60f); edge.lineTo(180f, -62f); edge.lineTo(700f, 60f); edge.lineTo(1300f, 200f); stroke(edge, OAK_DARK, 9f)
        rect(-900f, 506f, 2200f, 900f, FLOOR)
        for (i in 0 until 7) rect(-900f, 528f + i * i * 7f + i * 22f, 2200f, 2.5f, FLOOR_LINE)
        rect(-900f, 499f, 2200f, 9f, OAK_DARK)
        fill(ellipse(184f, 566f, 168f, 25f), 0xFF7A4660.toInt()); stroke(ellipse(184f, 566f, 154f, 20f), 0xFFC98A8A.toInt(), 2f)

        drawWindow(s)
        // Evening light through the window, across the wall and the bed.
        glow(138f, 180f, 250f, 0xFFB98AC9.toInt(), 0.26f)
        staff()
        bedBack()
        if (s.home) pip(s.now)
        pot()
        if (s.flown < 1f) gull(s)
    }

    private fun Gfx.drawWindow(s: BedroomState) {
        rect(30f, 62f, 216f, 212f, OAK_DARK)
        save(); clip(Path(rrect(40f, 72f, 196f, 200f, 3f)))
        sky(40f, 72f, 196f, 200f)
        rect(40f, 246f, 196f, 30f, 0xFF3C4A86.toInt())
        for (i in 0 until 5) rect(52f + i * 37 + 4 * sin(s.now * 0.0009f + i), 251f + (i * 7 % 15), 20f, 1.4f, 0xFF7F86BF.toInt())
        val land = begin(); land.moveTo(180f, 250f); land.quadTo(205f, 236f, 240f, 238f); land.lineTo(240f, 280f); land.lineTo(172f, 280f); land.close(); fill(land, 0xFF2A2450.toInt())
        // The lighthouse, dark.
        val tower = begin(); tower.moveTo(212f, 239f); tower.lineTo(214f, 214f); tower.lineTo(222f, 214f); tower.lineTo(224f, 239f); tower.close(); fill(tower, 0xFF221D44.toInt())
        rect(212.5f, 207f, 11f, 7f, if (s.home) WC.goldPale else 0xFF221D44.toInt()); val cap = begin(); cap.moveTo(211f, 207f); cap.lineTo(218f, 200f); cap.lineTo(225f, 207f); cap.close(); fill(cap, 0xFF221D44.toInt())
        if (s.home) glow(218f, 210.5f, 30f, WC.gold, 0.6f)
        s.stars.forEachIndexed { i, a -> val v = STARS[i]; glow(v.x, v.y, 26f, WC.goldPale, 0.55f * a); fill(star4(v.x, v.y, 7.5f + 4 * a, 2.4f + a, 0f), rgba(WC.goldPale, 0.35f + 0.65f * a)) }
        restore()
        // Shutters folded back, and curtains stirring.
        for (side in intArrayOf(-1, 1)) {
            val x = if (side < 0) 4f else 246f
            fill(rrect(x, 64f, 26f, 206f, 3f), OAK); for (i in 0 until 9) rect(x + 4, 74f + i * 21, 18f, 3f, OAK_DARK)
            val inner = if (side < 0) 40f else 236f; val sway = 5 * sin(s.now * 0.0011f + side)
            val c = begin(); c.moveTo(inner, 70f); c.lineTo(inner - side * 40f, 70f); c.quadTo(inner - side * (34f + sway), 150f, inner - side * (12f + sway), 262f); c.lineTo(inner, 266f); c.close()
            fill(c, 0xE6D9CBE8.toInt()); line(inner - side * 20f, 74f, inner - side * (8f + sway * 0.7f), 258f, LINEN_SHADE, 1.4f)
        }
        rect(26f, 62f, 224f, 9f, OAK_LIGHT)
        if (s.home) frameVine(s)
    }

    /** The three stars over the sill, in the order she counts them. */
    val STARS = listOf(V(104f, 172f), V(138f, 142f), V(172f, 172f))

    /** The pea vine a summer on: out of its pot, up one side of the window and along the top. */
    private fun Gfx.frameVine(s: BedroomState) {
        val pts = (0..40).map { i ->
            val u = i / 40f; val wave = 6 * sin(i * 0.9f)
            if (u < 0.5f) V(34f + wave, lerp(240f, 66f, u * 2)) else V(lerp(34f, 244f, u * 2 - 1), 64f + wave)
        }
        val p = begin(); p.moveTo(84f, 236f); p.quadTo(48f, 252f, pts[0].x, pts[0].y); pts.forEach { p.lineTo(it.x, it.y) }
        stroke(p, mixHex(STEM, 0xFF1A1530.toInt(), 0.35f), 4.6f); stroke(p, STEM, 3f)
        for (i in 1..39 step 2) {
            val v = pts[i]; val side = if (i / 2 % 2 == 0) 1 else -1
            save(); translate(v.x, v.y); rotate((if (i < 20) 0f else 1.57f) + side * 0.8f + (if (side < 0) PIf else 0f) + 0.08f * sin(s.now * 0.0013f + i))
            val leaf = begin(); leaf.moveTo(0f, 0f); leaf.quadTo(7f, -7f, 16f, 0f); leaf.quadTo(7f, 7f, 0f, 0f); leaf.close(); fill(leaf, LEAF); line(1f, 0f, 12f, 0f, STEM, 0.8f)
            restore()
        }
        for (i in listOf(6, 14, 23, 30, 37)) flower(pts[i].x, pts[i].y - 2, 5f, 0.5f * i)
        for (i in listOf(10, 27)) { save(); translate(pts[i].x, pts[i].y); rotate(1.4f); fill(rrect(0f, -3.4f, 21f, 6.8f, 3.4f), POD); restore() }
    }

    /** Pip, asleep on the bedpost by her pillow. */
    private fun Gfx.pip(now: Float) {
        val breath = 0.6f * sin(now * TAU / 2600)
        save(); translate(329.5f, 342f); scale(1f, 1f + 0.02f * breath)
        val brown = 0xFF8C6A54.toInt(); val dark = 0xFF6A4D40.toInt(); val pale = 0xFFE9D8C2.toInt()
        for (x in intArrayOf(-5, 5)) line(x.toFloat(), -2f, x.toFloat(), 3f, 0xFFF0A04B.toInt(), 3f)
        for (side in intArrayOf(-1, 1)) { val e = begin(); e.moveTo(side * 5f, -36f); e.lineTo(side * 15f, -44f); e.lineTo(side * 15f, -29f); e.close(); fill(e, dark) }
        fill(ellipse(0f, -20f, 16.5f, 20f), brown); fill(ellipse(0f, -13f, 10.5f, 12f), pale)
        for (i in 0 until 3) for (j in -1..1) stroke(begin().apply { moveTo(j * 6f - 2.4f, -17f + i * 5); quadTo(j * 6f, -14.4f + i * 5, j * 6f + 2.4f, -17f + i * 5) }, brown, 1.1f)
        for (side in intArrayOf(-1, 1)) {
            fill(ellipse(side * 14f, -17f, 5f, 13f), dark); fill(circle(side * 6.4f, -29f, 6.8f), pale)
            stroke(begin().apply { moveTo(side * 6.4f - 3.6f, -29f); quadTo(side * 6.4f, -25.6f, side * 6.4f + 3.6f, -29f) }, WC.ink, 1.6f)
        }
        val b = begin(); b.moveTo(-2.6f, -26f); b.lineTo(2.6f, -26f); b.lineTo(0f, -21.5f); b.close(); fill(b, 0xFFF0A04B.toInt())
        restore()
    }

    /** The empty evening sky. */
    fun Gfx.sky(x: Float, y: Float, w: Float, h: Float) {
        fill(begin().apply { addRect(x, y, x + w, y + h, Path.Direction.CW) }, linear(0f, y, 0f, y + h, 0f to 0xFF1B2050.toInt(), 0.5f to 0xFF45356F.toInt(), 0.82f to 0xFF93587F.toInt(), 1f to 0xFFD98A78.toInt()))
    }

    private fun Gfx.sill() {
        rect(24f, 272f, 228f, 11f, OAK_LIGHT); rect(24f, 281f, 228f, 4f, OAK_DARK)
    }

    private fun Gfx.pot() {
        sill()
        // The library book it stands on.
        fill(rrect(54f, 259f, 76f, 13f, 2f), 0xFF9C3F55.toInt()); rect(58f, 269f, 72f, 2f, LINEN)
        text("GROWING SWEET PEAS", 92f, 264.6f, 5.4f, WC.goldPale, WrenFonts.heading, 600)
        val p = begin(); p.moveTo(74f, 238f); p.lineTo(110f, 238f); p.lineTo(105f, 259f); p.lineTo(79f, 259f); p.close(); fill(p, 0xFFC0694A.toInt())
        fill(rrect(71f, 233f, 42f, 7f, 2f), 0xFFD9825E.toInt()); fill(ellipse(92f, 234.5f, 17f, 2.2f), 0xFF40281F.toInt())
        for (i in 0 until 3) { val a = -0.9f + i * 0.7f; save(); translate(86f + i * 5, 234f); rotate(a - PIf / 2); val l = begin(); l.moveTo(0f, 0f); l.quadTo(8f, -6f, 17f, 0f); l.quadTo(8f, 6f, 0f, 0f); l.close(); fill(l, LEAF); restore() }
    }

    /** The gull on the sill, facing the pod; flying off, it goes out and up through the window. */
    private fun Gfx.gull(s: BedroomState) {
        val f = Ease.i(s.flown); val flap = if (s.flown > 0f) sin(s.now * 0.03f) else 0f
        save(); translate(186f + 8 * s.pull + 60 * f, 272f - 210 * f); rotate(0.16f * s.pull)
        scale(1.2f * (1 - 0.45f * f))
        val white = 0xFFF4F1FA.toInt(); val grey = 0xFF9BA3C4.toInt()
        if (s.flown <= 0f) for (x in intArrayOf(-2, 5)) line(x.toFloat(), -8f, x - 1f - 3 * s.pull, 0f, 0xFFF0A04B.toInt(), 1.8f)
        val tail = begin(); tail.moveTo(12f, -20f); tail.lineTo(31f, -18f); tail.lineTo(14f, -11f); tail.close(); fill(tail, 0xFF5A5F86.toInt())
        fill(ellipse(2f, -17f, 17f, 10.5f), white)
        if (s.flown > 0f) { val w = begin(); w.moveTo(-6f, -20f); w.quadTo(4f, -36f - 20 * flap, 22f, -34f - 26 * flap); w.quadTo(16f, -20f, 10f, -15f); w.close(); fill(w, grey) }
        else { val w = begin(); w.moveTo(-7f, -21f); w.quadTo(8f, -28f, 25f, -16f); w.quadTo(8f, -7f, -7f, -21f); w.close(); fill(w, grey) }
        val hx = -13f - 9 * s.peck; val hy = -33f + 9 * s.peck
        line(-9f, -21f, hx, hy, white, 11f); fill(circle(hx, hy, 8f), white)
        val beak = begin(); beak.moveTo(hx - 6, hy - 2.5f); beak.quadTo(hx - 15, hy - 3, hx - 17, hy + 3); beak.lineTo(hx - 6, hy + 3); beak.close(); fill(beak, 0xFFF0A04B.toInt())
        fill(circle(hx - 2.5f, hy - 1.5f, 1.5f), WC.ink)
        restore()
    }

    /** Her staff, leaning by the bed with its star asleep. */
    private fun Gfx.staff() {
        line(330f, 508f, 342f, 262f, WC.wood, 4.5f)
        save(); translate(342.6f, 250f); rotate(0.12f + PIf / 5); val st = star4(0f, 0f, 15f, 6f, 0f); fill(st, 0xFF9A8A6B.toInt()); stroke(st, 0xFFC9B98F.toInt(), 1.2f); restore()
    }

    private fun Gfx.bedBack() {
        fill(rrect(322f, 352f, 15f, 180f, 5f), OAK); fill(circle(329.5f, 350f, 9f), OAK_LIGHT)
        fill(rrect(38f, 392f, 13f, 140f, 5f), OAK); fill(circle(44.5f, 390f, 8f), OAK_LIGHT)
        rect(48f, 470f, 278f, 30f, OAK); rect(48f, 496f, 278f, 4f, OAK_DARK)
        fill(rrect(48f, 428f, 278f, 48f, 10f), LINEN); fill(rrect(48f, 456f, 278f, 20f, 8f), LINEN_SHADE)
        val pillow = begin(); pillow.moveTo(238f, 424f); pillow.quadTo(238f, 402f, 262f, 405f); pillow.quadTo(292f, 398f, 316f, 404f); pillow.quadTo(330f, 408f, 326f, 424f); pillow.quadTo(328f, 442f, 308f, 440f); pillow.lineTo(256f, 441f); pillow.quadTo(238f, 442f, 238f, 424f); pillow.close()
        fill(pillow, 0xFFFFFAFF.toInt()); stroke(pillow, LINEN_SHADE, 1.6f)
    }

    // ---- Wren ---------------------------------------------------------------------------------

    /** Only her head and scarf, centred at ([x], [y]) and turned by [rot]. */
    fun Gfx.head(x: Float, y: Float, k: Float, rot: Float, eyes: String, mouth: String, look: Float, now: Float, blink: Float = 0f) {
        val pose = REST.copy().apply { this.eyes = eyes; this.mouth = mouth; this["look"] = look; this["bob"] = 0f; this["blink"] = blink; this["blush"] = 0.45f }
        val src = object : Source { override val cam = null; override fun frame(tA: Float) = Frame(pose, emptyList()) }
        save(); translate(x, y); rotate(rot); WrenRig.draw(this, 0f, 78f * k, k, src, now, 200f, headOnly = true); restore()
    }

    internal fun Gfx.sleeve(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) {
        val p = begin(); p.moveTo(ax, ay); p.quadTo(bx, by, cx, cy); stroke(p, WC.hood, 12f); stroke(p, WC.robe, 10f); fill(circle(cx, cy, 6.4f), WC.skin)
    }

    fun Gfx.drawWren(s: BedroomState) {
        val c = headAt(s)
        when (s.pose) {
            BedPose.LYING -> {
                fill(ellipse(c.x, c.y + 27, 34f, 7f), rgba(0xFF8F84B8.toInt(), 0.5f))
                head(c.x, c.y, HEAD, LIE, s.eyes, s.mouth, s.look, s.now)
                flowerAt(s).let { flower(it.x, it.y, 6.4f, 0.4f) }
                if (s.quilt) quilt(s)
            }
            BedPose.SITTING -> {
                val b = begin(); b.moveTo(c.x - 20, c.y + 32); b.quadTo(c.x - 30, c.y + 66, c.x - 34, c.y + 100); b.lineTo(c.x + 30, c.y + 100); b.quadTo(c.x + 30, c.y + 62, c.x + 20, c.y + 32); b.close(); fill(b, WC.robe)
                if (s.quilt) quilt(s)
                sleeve(c.x + 18, c.y + 42, c.x + 40, c.y + 62, c.x + 32, c.y + 90)
                sleeve(c.x - 16, c.y + 42, c.x - 40, c.y + 60, c.x - 42, c.y + 74)
                head(c.x, c.y, HEAD, s.tilt, s.eyes, s.mouth, s.look, s.now)
                flowerAt(s).let { flower(it.x, it.y, 6.4f, 0.4f) }
            }
            BedPose.EDGE -> {
                if (s.quilt) quilt(s)
                for (side in intArrayOf(-1, 1)) {
                    line(c.x + side * 19f, 494f, c.x + side * 21f, 536f, WC.skin, 9.5f)
                    fill(ellipse(c.x + side * 25f, 541f, 12f, 5.5f), WC.skin)
                }
                // Her back, then her lap coming forward over the edge of the bed, with the hem hanging from her knees.
                val b = begin(); b.moveTo(c.x - 20, c.y + 30); b.quadTo(c.x - 31, c.y + 58, c.x - 32, 470f); b.lineTo(c.x + 32, 470f); b.quadTo(c.x + 31, c.y + 58, c.x + 20, c.y + 30); b.close(); fill(b, WC.robe)
                fill(ellipse(c.x, 440f, 30f, 5f), rgba(WC.hoodBack, 0.55f))
                val k = begin(); k.moveTo(c.x - 41, 464f); k.quadTo(c.x - 40, 445f, c.x - 20, 446f); k.quadTo(c.x, 452f, c.x + 20, 446f); k.quadTo(c.x + 40, 445f, c.x + 41, 464f)
                k.lineTo(c.x + 43, 504f); k.quadTo(c.x, 514f, c.x - 43, 504f); k.close(); fill(k, WC.robe)
                for (side in intArrayOf(-1, 1)) { val x = c.x + side * 21f; val shine = begin(); shine.moveTo(x - 13, 460f); shine.quadTo(x, 451f, x + 13, 460f); stroke(shine, 0xFF4A5DB0.toInt(), 2.4f) }
                val fold = begin(); fold.moveTo(c.x, 456f); fold.quadTo(c.x - 3, 474f, c.x, 494f); stroke(fold, WC.hood, 2.4f)
                val hem = begin(); hem.moveTo(c.x - 41, 500f); hem.quadTo(c.x, 510f, c.x + 41, 500f); stroke(hem, WC.gold, 2.6f)
                sleeve(c.x + 19, c.y + 40, c.x + 46, c.y + 46, c.x + 54, c.y + 60)
                sleeve(c.x - 19, c.y + 40, c.x - 46, c.y + 46, c.x - 54, c.y + 60)
                head(c.x, c.y, HEAD, s.tilt, s.eyes, s.mouth, s.look, s.now)
                flowerAt(s).let { flower(it.x, it.y, 6.4f, 0.4f) }
            }
        }
        if (!s.home) drawVine(s)
        if (s.covered <= 0.5f) flowerAt(s).let { flower(it.x, it.y, 6.4f, 0.4f) }
    }

    // The quilt's top edge from her feet to its near end, then where that end hangs.
    private val LYING = listOf(V(54f, 424f), V(74f, 404f), V(130f, 396f), V(188f, 374f), V(236f, 372f), V(258f, 398f), V(258f, 482f))
    private val COVERED = listOf(V(54f, 424f), V(74f, 404f), V(130f, 396f), V(192f, 376f), V(266f, 348f), V(320f, 376f), V(320f, 482f))
    private val SITTING = listOf(V(54f, 424f), V(74f, 402f), V(126f, 398f), V(176f, 402f), V(228f, 414f), V(268f, 424f), V(270f, 484f))
    private val EDGE = listOf(V(54f, 424f), V(66f, 404f), V(90f, 392f), V(112f, 398f), V(130f, 408f), V(142f, 424f), V(136f, 486f))

    private fun Gfx.quilt(s: BedroomState) {
        val breath = if (s.pose == BedPose.LYING) 2.2f * sin(s.now * TAU / 3600) else 0f
        val from = when (s.pose) { BedPose.LYING -> LYING; BedPose.SITTING -> SITTING; BedPose.EDGE -> EDGE }
        val k = from.mapIndexed { i, v -> val c = COVERED[i]; val u = if (s.pose == BedPose.LYING) s.covered else 0f; V(lerp(v.x, c.x, u), lerp(v.y, c.y, u) - if (i in 2..4) breath else 0f) }
        val p = Path(); p.moveTo(50f, 484f); p.lineTo(k[0].x, k[0].y)
        for (i in 0 until 5) for (j in 1..6) {
            val a = k[maxOf(0, i - 1)]; val d = k[minOf(5, i + 2)]
            p.lineTo(catmull(a.x, k[i].x, k[i + 1].x, d.x, j / 6f), catmull(a.y, k[i].y, k[i + 1].y, d.y, j / 6f))
        }
        val end = k[6]; p.quadTo(end.x + 7, (k[5].y + end.y) / 2, end.x, end.y)
        val n = 6; for (i in 1..n) { val x0 = lerp(end.x, 50f, (i - 0.5f) / n); val x1 = lerp(end.x, 50f, i / n.toFloat()); p.quadTo(x0, 494f, x1, 484f) }
        p.close()
        save(); clip(p); patches(30f, 340f, 320f, 160f, 26f)
        // Shade where it hangs over the side.
        fill(begin().apply { addRect(30f, 420f, 350f, 500f, Path.Direction.CW) }, linear(0f, 425f, 0f, 495f, 0f to 0x00000000, 1f to 0x66140E2B))
        restore(); stroke(p, 0xFF2A1F45.toInt(), 1.6f)
    }

    /** Patchwork over a rectangle, in squares of [size]. */
    fun Gfx.patches(x: Float, y: Float, w: Float, h: Float, size: Float) {
        for (r in 0..(h / size).toInt()) for (q in 0..(w / size).toInt()) {
            val px = x + q * size; val py = y + r * size; val c = PATCHES[(q * 2 + r * 3 + (hash(q, r) * 2).toInt()) % PATCHES.size]
            rect(px, py, size, size, c)
            when ((q + r * 2) % 4) {
                0 -> fill(star4(px + size / 2, py + size / 2, size * 0.32f, size * 0.12f, 0f), rgba(WC.goldPale, 0.75f))
                2 -> for (i in 0 until 4) fill(circle(px + size * (0.3f + 0.4f * (i % 2)), py + size * (0.3f + 0.4f * (i / 2)), size * 0.06f), rgba(WC.goldPale, 0.6f))
            }
            line(px + size * 0.07f, py, px + size * 0.07f, py + size, rgba(WC.goldPale, 0.16f), size * 0.03f); line(px, py + size * 0.07f, px + size, py + size * 0.07f, rgba(WC.goldPale, 0.16f), size * 0.03f)
        }
    }

    /** The stool in front, with the folded chart on it. */
    fun Gfx.drawStool(chart: Boolean) {
        for (x in floatArrayOf(-2f, 48f)) line(x, 540f, x + (if (x < 0) -4 else 4), 592f, OAK_DARK, 7f)
        fill(ellipse(23f, 540f, 38f, 9f), OAK_LIGHT); stroke(ellipse(23f, 540f, 38f, 9f), OAK_DARK, 1.5f)
        if (!chart) return
        val p = begin(); p.moveTo(-2f, 535f); p.lineTo(38f, 531f); p.lineTo(48f, 541f); p.lineTo(7f, 545f); p.close(); fill(p, WC.scroll); stroke(p, WC.scrollEdge, 1.4f)
        line(18f, 533.5f, 27f, 543f, WC.scrollEdge, 1.2f)
    }
}
