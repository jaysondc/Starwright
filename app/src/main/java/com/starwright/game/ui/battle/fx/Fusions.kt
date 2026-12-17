package com.starwright.game.ui.battle.fx

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.StarKind.METEOR
import com.starwright.game.logic.StarKind.NEBULA
import com.starwright.game.logic.StarKind.COMET
import com.starwright.game.logic.StarKind.FLARE
import com.starwright.game.logic.StarKind.STAR
import com.starwright.game.logic.StarKind.HALO
import com.starwright.game.logic.StarKind.MOON
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.SvgPaths
import com.starwright.game.ui.art.wren.V
import com.starwright.game.ui.art.wren.WrenFonts
import com.starwright.game.ui.art.wren.clamp
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.art.wren.lerp
import com.starwright.game.ui.art.wren.rgba
import com.starwright.game.ui.battle.starGlyph
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Star fusions, after the attack board on the UI polish mockup. When a word holds two kinds of celestial tile, their signs
 * fly together over the foe, collide, and play one effect that is both stars at once (Eclipse, Prism, Phoenix and the
 * rest). Star kinds pair up in the order the stars are listed (Star, Halo, Moon, Meteor, Flare, Comet, Nebula);
 * each pair plays its fusion in turn, a kind left over plays its own signature, and a word with all seven plays Seven
 * skies instead. The rules don't change: every star still does what it says.
 */

/** When the star beats of a word play, shared by the effects layer and the view model's turn timing. */
object StarBeats {
    enum class Kind { SINGLE, PAIR, SEVEN }

    /** A fusion: its name, when each star's own effect lands (ms from the start of its beat), and where it plays. */
    class Fusion(val name: String, val at: Map<StarKind, Int>, val overWren: Boolean = false)

    /** One beat of a word's stars: [ids] play from [t0] (ms from the strike's start) for [dur]. */
    class Beat(val kind: Kind, val ids: List<StarKind>, val t0: Int, val dur: Int, val fusion: Fusion?) {
        val name: String get() = when (kind) {
            Kind.SEVEN -> SEVEN_NAME
            Kind.PAIR -> fusion!!.name
            Kind.SINGLE -> ids[0].label
        }
    }

    const val SEVEN_NAME = "Seven skies"
    const val SEVEN_MS = 4300
    /** A fusion's effects fade out over this long after its beat. */
    const val TAIL_MS = 500
    /** How long the collision of the two signs takes, before the fusion itself plays. */
    const val COLLIDE_MS = 240

    /** When each star's effect lands within Seven skies. */
    val SEVEN_AT: Map<StarKind, Int> = mapOf(STAR to 700, HALO to 1260, MOON to 1100, METEOR to 1460, FLARE to 1500, COMET to 1700, NEBULA to 2300)

    private fun f(name: String, vararg at: Pair<StarKind, Int>, overWren: Boolean = false) = Fusion(name, mapOf(*at), overWren)

    /** Every pair of star kinds and the fusion it makes. */
    val FUSIONS: Map<Set<StarKind>, Fusion> = mapOf(
        setOf(STAR, HALO) to f("Eclipse", STAR to 720, HALO to 1140),
        setOf(STAR, MOON) to f("Glittering tide", STAR to 524, MOON to 524),
        setOf(STAR, METEOR) to f("Sunfall", STAR to 720, METEOR to 720),
        setOf(STAR, FLARE) to f("Solar flare", STAR to 440, FLARE to 440),
        setOf(STAR, COMET) to f("Prism", COMET to 390, STAR to 960),
        setOf(STAR, NEBULA) to f("Rainbow", STAR to 360, NEBULA to 1120),
        setOf(HALO, MOON) to f("Spring tide", MOON to 683, HALO to 1280),
        setOf(HALO, METEOR) to f("Haloshot", METEOR to 920, HALO to 1240),
        setOf(HALO, FLARE) to f("Harvest halo", FLARE to 800, HALO to 1240),
        setOf(HALO, COMET) to f("Winter halo", COMET to 660, HALO to 1240),
        setOf(HALO, NEBULA) to f("Night dew", HALO to 880, NEBULA to 1000, overWren = true),
        setOf(MOON, METEOR) to f("Splashdown", MOON to 499, METEOR to 499),
        setOf(MOON, FLARE) to f("Steam burst", FLARE to 340, MOON to 563),
        setOf(MOON, COMET) to f("Frozen wave", COMET to 509, MOON to 1040),
        setOf(MOON, NEBULA) to f("Spring rain", MOON to 499, NEBULA to 1000),
        setOf(METEOR, FLARE) to f("Fireball", METEOR to 760, FLARE to 760),
        setOf(METEOR, COMET) to f("Hailstorm", COMET to 820, METEOR to 840),
        setOf(METEOR, NEBULA) to f("Wishing star", NEBULA to 540, METEOR to 840),
        setOf(FLARE, COMET) to f("Frostfire", FLARE to 440, COMET to 440),
        setOf(FLARE, NEBULA) to f("Phoenix", FLARE to 340, NEBULA to 1120),
        setOf(COMET, NEBULA) to f("Frost bloom", COMET to 690, NEBULA to 1280),
    )

    fun fusion(a: StarKind, b: StarKind): Fusion = FUSIONS.getValue(setOf(a, b))

    /** The kinds of star in a word, once each, in the stars' own order. */
    fun kinds(e: StrikeEvent): List<StarKind> = e.letters.mapNotNull { it.star }.filter { it != StarKind.AURORA }.distinct().sortedBy { it.ordinal }

    /** A fusion beat is longer for stronger words. */
    fun pairMs(tier: Int) = 1400 + 160 * tier.coerceIn(0, 5)

    /** The pause between the impact and the first star beat: longer for words with a longer impact. */
    fun leadMs(e: StrikeEvent): Int = (0.22f * max(450f, StrikeTiming.phases(e)[3])).toInt().coerceIn(160, 650)

    /**
     * The beats of a word with two or more kinds of star (empty otherwise: a lone kind plays its signature with the
     * impact, as before). Each beat starts three quarters of the way through the one before it.
     */
    fun beats(e: StrikeEvent): List<Beat> {
        val kinds = kinds(e)
        if (kinds.size < 2) return emptyList()
        var t = StrikeTiming.impactMs(e) + leadMs(e)
        if (kinds.size == StarKind.entries.size - 1) return listOf(Beat(Kind.SEVEN, kinds, t, SEVEN_MS, null))
        val out = ArrayList<Beat>()
        for (q in kinds.indices step 2) {
            val b = if (q + 1 < kinds.size) Beat(Kind.PAIR, listOf(kinds[q], kinds[q + 1]), t, pairMs(e.tier), fusion(kinds[q], kinds[q + 1]))
            else Beat(Kind.SINGLE, listOf(kinds[q]), t, StrikeTiming.SIGNATURE_MS, null)
            out += b
            t += (b.dur * 0.74f).toInt()
        }
        return out
    }

    /** When the word's star beats are over (0 when it has none). */
    fun endMs(e: StrikeEvent): Int = beats(e).maxOfOrNull { it.t0 + it.dur + if (it.kind == Kind.SINGLE) 0 else TAIL_MS } ?: 0

    /** When a fused Meteor's second strike lands (its damage number shows then), or null if the meteor isn't fused. */
    fun meteorMs(e: StrikeEvent): Int? = beats(e).firstOrNull { it.kind != Kind.SINGLE && METEOR in it.ids }?.let { b ->
        b.t0 + (if (b.kind == Kind.SEVEN) SEVEN_AT.getValue(METEOR) else b.fusion!!.at.getValue(METEOR))
    }

    /** How hard the star beats shake the screen at [t] (dp). */
    fun shakeDp(e: StrikeEvent, t: Float): Float {
        val kz = e.tier.coerceIn(0, 5) / 5f
        var s = 0f
        for (b in beats(e)) {
            val d = t - b.t0
            if (d < 0 || d > b.dur + TAIL_MS) continue
            when (b.kind) {
                Kind.PAIR -> {
                    val c = d - COLLIDE_MS
                    if (c >= 0) s += 3 * exp(-c / 100f)
                    b.fusion!!.at.values.forEach { a -> val x = d - a; if (x >= 0) s += (4 + 6 * kz) * exp(-x / 170f) }
                }
                Kind.SEVEN -> {
                    for (q in 0 until 7) { val x = d - (700 + q * 200); if (x >= 0) s += 3 * exp(-x / 100f) }
                    val dn = d - 2700
                    if (dn >= 0) s += 14 * exp(-dn / 260f)
                }
                Kind.SINGLE -> Unit
            }
        }
        return s * 0.5f
    }

    /** The shake as an offset, in pixels of [px] per dp. */
    fun shakeOffset(e: StrikeEvent, t: Float, px: Float): Offset {
        val s = shakeDp(e, t) * px
        return if (s < 0.05f) Offset.Zero else Offset(sin(t / 18f) * s, cos(t / 23f) * s * 0.6f)
    }
}

// ---- Drawing ------------------------------------------------------------------------------------

/*
 * The effects are drawn in the attack board's own units: the foe's middle at (508.75, 240), the ground 78 below it, and
 * one unit about 1/156 of the foe's height on screen. Wren stands wherever she is on screen, so things that fly back to
 * her land on her. The sky and the stage's edges are clamped to the screen.
 */
private const val OX = 508.75f
private const val OY = 240f
private const val PC = 0.405f
private val PI1 = PI.toFloat()
private val TAU1 = 2 * PI1

private const val CREAM = 0xFFFFF4D6.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()
private const val INK = 0xFF1A1530.toInt()
private const val NIGHT = 0xFF0B1026.toInt()
private const val STAR_C = 0xFFF2C14E.toInt()
private const val HALO_C = 0xFFCFD6E6.toInt()
private const val MOON_C = 0xFF6FD3C7.toInt()
private const val METEOR_C = 0xFF9FF2FF.toInt()
private const val FLARE_C = 0xFFFF8A4C.toInt()
private const val COMET_C = 0xFFBFE6FF.toInt()
private const val NEBULA_C = 0xFF8BE9A8.toInt()
private const val MINT = 0xFFB8F5C9.toInt()
private const val AMBER = 0xFFFFB347.toInt()
private val RB = intArrayOf(0xFFFF6B7A.toInt(), 0xFFFF8A4C.toInt(), 0xFFF2C14E.toInt(), 0xFF8BE9A8.toInt(), 0xFF6FD3C7.toInt(), 0xFF7AA8FF.toInt(), 0xFFB48CFF.toInt())

private fun starC(k: StarKind): Int = when (k) {
    STAR -> STAR_C; HALO -> HALO_C; MOON -> MOON_C; METEOR -> METEOR_C; FLARE -> FLARE_C; COMET -> COMET_C; NEBULA -> NEBULA_C; StarKind.AURORA -> NEBULA_C
}

private fun cl(v: Float) = clamp(v, 0f, 1f)
private fun win(d: Float, a: Float, b: Float) = cl((d - a) / (b - a))
private fun bell(p: Float) = sin(PI1 * cl(p))
private fun eio(p: Float) = if (p < 0.5f) 2 * p * p else 1 - (-2 * p + 2).pow(2) / 2
private fun eout(p: Float) = 1 - (1 - p) * (1 - p)
private fun ein(p: Float) = p * p
private fun frac(x: Float) = x - floor(x)
private fun h(x: Float) = hash(x, 1)
private fun h(x: Int) = hash(x.toFloat(), 1)
private fun lp(a: V, b: V, p: Float) = V(lerp(a.x, b.x, p), lerp(a.y, b.y, p))
private fun bz(a: V, c: V, b: V, p: Float): V {
    val u = 1 - p
    return V(u * u * a.x + 2 * u * p * c.x + p * p * b.x, u * u * a.y + 2 * u * p * c.y + p * p * b.y)
}

/** Paint passes: the ground and big shapes behind the combatants, then lines, then discs, then shapes on top. */
private const val L_BACK = 0
private const val L_LINES = 1
private const val L_RINGS = 2
private const val L_FRONT = 3

private enum class Gr { FIRE, BALL, GLOW, SMOKE, STEAM, MOON_GLOW, MOON_DISC, HARVEST, HARVEST_GLOW, FROST_FIRE }

private const val PAL_FIRE = 0
private const val PAL_FROST = 1
private const val PAL_SUN = 2
private val PALS = arrayOf(
    intArrayOf(0xFFFF5A36.toInt(), AMBER, CREAM),
    intArrayOf(0xFF3E8BFF.toInt(), 0xFF9FD8FF.toInt(), WHITE),
    intArrayOf(0xFFF2A93B.toInt(), 0xFFFFE38A.toInt(), WHITE),
)
private val ROCK = floatArrayOf(-1f, -0.6f, 0.8f, -1f, 1f, 0.5f, -0.6f, 1f)
private val ICE8 = floatArrayOf(0f, -1f, 0.62f, -0.74f, 0.97f, -0.08f, 0.8f, 0.78f, 0.08f, 1f, -0.76f, 0.84f, -0.98f, 0.04f, -0.6f, -0.8f)

private val BEAT_GFX = Gfx()
private val OVAL = RectF()

/** One frame of star beats in the board's units, drawn a layer at a time. */
private class Sky(
    val g: Gfx,
    /** The strike clock (ms), for flicker and drift. */
    val now: Float,
    tier: Int,
    /** Wren's middle. */
    val W: V,
    val gnd: Float,
    val top: Float,
    val right: Float,
    val left: Float,
) {
    val X = V(OX, OY)
    val ti = tier.coerceIn(0, 5)
    val kz = ti / 5f
    val z = 0.55f + 0.9f * kz
    /** How far apart Wren and the foe stand, against the board's spacing. */
    val span = ((X.x - W.x) / 390f).coerceIn(0.35f, 1.3f)
    val WR get() = V(W.x, W.y - 30)
    var layer = L_BACK
    var flash = 0f
    var chill = 0f

    fun sky(x: Float, y: Float) = V(min(x, right - 14), max(y, top + 14))
    /** A point [f] of the way from Wren to the foe, no higher than the top of the screen. */
    fun mid(f: Float, y: Float) = V(lerp(W.x, X.x, f), max(y, top + 14))
    /** Where a wave is at [p] of its roll: it breaks on the foe at [PC]. */
    fun wx(p: Float) = X.x - 129.5f + (p - PC) * 640 * span
    fun wh(p: Float, hm: Float) = hm * eout(cl(p / 0.4f))
    fun toWren(from: V, ctrl: V, p: Float) = bz(from, ctrl, WR, eio(p))

    // ---- primitives --------------------------------------------------------------------------

    fun shader(gr: Gr, x: Float, y: Float, r: Float): Shader = when (gr) {
        Gr.GLOW -> g.radial(x, y, r, 0f to rgba(CREAM, 0.95f), 1f to rgba(STAR_C, 0f))
        Gr.BALL -> g.radial(x, y, r, 0f to WHITE, 0.45f to CREAM, 0.78f to STAR_C, 0.94f to rgba(0xFFFF9A5C.toInt(), 0.95f), 1f to rgba(0xFFFF6B7A.toInt(), 0f))
        Gr.FIRE -> g.radial(x, y, r, 0f to CREAM, 0.4f to 0xFFFFC46B.toInt(), 0.75f to rgba(0xFFFF7A45.toInt(), 0.8f), 1f to rgba(0xFFFF6B3C.toInt(), 0f))
        Gr.SMOKE -> g.radial(x, y, r, 0f to rgba(0xFF6D6A85.toInt(), 0.85f), 0.7f to rgba(0xFF4A4663.toInt(), 0.5f), 1f to rgba(0xFF3A3650.toInt(), 0f))
        Gr.STEAM -> g.radial(x, y, r, 0f to rgba(WHITE, 0.95f), 0.6f to rgba(0xFFE8EEF7.toInt(), 0.6f), 1f to rgba(0xFFC9D3E6.toInt(), 0f))
        Gr.MOON_GLOW -> g.radial(x, y, r, 0f to rgba(0xFFE6ECF7.toInt(), 0.8f), 1f to rgba(HALO_C, 0f))
        Gr.MOON_DISC -> g.radial(x - 0.2f * r, y - 0.3f * r, r, 0f to WHITE, 0.7f to 0xFFE6ECF7.toInt(), 1f to 0xFFB9BEDF.toInt())
        Gr.HARVEST -> g.radial(x - 0.2f * r, y - 0.3f * r, r, 0f to 0xFFFFD08A.toInt(), 0.7f to 0xFFFF9A4C.toInt(), 1f to 0xFFE0642E.toInt())
        Gr.HARVEST_GLOW -> g.radial(x, y, r, 0f to rgba(0xFFFF9A4C.toInt(), 0.7f), 1f to rgba(0xFFFF6B3C.toInt(), 0f))
        Gr.FROST_FIRE -> g.radial(x, y, r, 0f to WHITE, 0.4f to 0xFF9FD8FF.toInt(), 0.75f to rgba(0xFF3E8BFF.toInt(), 0.8f), 1f to rgba(0xFF3E8BFF.toInt(), 0f))
    }

    fun ice(x0: Float, y0: Float, x1: Float, y1: Float): Shader =
        g.linear(x0, y0, x1, y1, 0f to rgba(0xFFF4FBFF.toInt(), 0.85f), 0.5f to rgba(COMET_C, 0.55f), 1f to rgba(0xFF7FC4F0.toInt(), 0.7f))

    fun water(x0: Float, x1: Float): Shader = g.linear(x0, 0f, x1, 0f, 0f to 0xFF3FA9A0.toInt(), 0.5f to 0xFFBFF6EF.toInt(), 1f to 0xFF3FA9A0.toInt())

    fun disc(x: Float, y: Float, r: Float, color: Int, op: Float, stroke: Int = 0, sw: Float = 0f, lay: Int = L_RINGS) {
        if (layer != lay || op <= 0.01f || r <= 0.1f) return
        val p = g.circle(x, y, r)
        if (color != 0) g.fill(p, rgba(color, op))
        if (sw > 0f) g.stroke(p, rgba(stroke, op), sw)
    }

    fun ring(x: Float, y: Float, r: Float, color: Int, sw: Float, op: Float) = disc(x, y, r, 0, op, color, sw)

    fun gdisc(x: Float, y: Float, r: Float, gr: Gr, op: Float, lay: Int = L_RINGS) {
        if (layer != lay || op <= 0.01f || r <= 0.1f) return
        g.fill(g.circle(x, y, r), shader(gr, x, y, r), op)
    }

    fun oval(x: Float, y: Float, rx: Float, ry: Float, color: Int, op: Float, lay: Int = L_BACK) {
        if (layer != lay || op <= 0.01f) return
        g.fill(g.ellipse(x, y, max(0.05f, rx), max(0.05f, ry)), rgba(color, op))
    }

    fun ln(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, w: Float, op: Float) {
        if (layer != L_LINES || op <= 0.01f || w <= 0.05f) return
        g.line(x1, y1, x2, y2, rgba(color, op), w)
    }

    /** A jagged crack or bolt from [a] to [b]; [seed] fixes its shape. */
    fun jag(a: V, b: V, segs: Int, amp: Float, seed: Int, color: Int, w: Float, op: Float) {
        if (layer != L_LINES || op <= 0.01f) return
        val dx = b.x - a.x; val dy = b.y - a.y; val m = hypot(dx, dy).coerceAtLeast(1f)
        val p = g.begin()
        for (q in 0..segs) {
            val t = q.toFloat() / segs
            val o = if (q in 1 until segs) (h(seed * 13.7f + q * 3.1f) * 2 - 1) * amp else 0f
            val x = a.x + dx * t - dy / m * o; val y = a.y + dy * t + dx / m * o
            if (q == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        g.stroke(p, rgba(color, op), w)
    }

    fun starP(cx: Float, cy: Float, r: Float, k: Float = 0.22f, sy: Float = 1f): Path {
        val p = g.begin()
        val pts = floatArrayOf(0f, -r, r * k, -r * k, r, 0f, r * k, r * k, 0f, r, -r * k, r * k, -r, 0f, -r * k, -r * k)
        for (i in 0 until 8) {
            val px = cx + pts[2 * i]; val py = cy + pts[2 * i + 1] * sy
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
        return p
    }

    fun twinkle(x: Float, y: Float, r: Float, op: Float, color: Int = CREAM, k: Float = 0.28f) {
        if (layer != L_FRONT || op <= 0.01f || r <= 0.2f) return
        g.fill(starP(x, y, r, k), rgba(color, op))
    }

    fun flashStar(x: Float, y: Float, d: Float, dur: Float, r0: Float, r1: Float, color: Int, k: Float = 0.2f, sy: Float = 1f) {
        if (layer != L_FRONT || d < 0 || d > dur) return
        val p = d / dur
        g.fill(starP(x, y, r0 + (r1 - r0) * eout(p), k, sy), rgba(color, 1 - p))
    }

    fun expRing(x: Float, y: Float, d: Float, dur: Float, r0: Float, r1: Float, color: Int, sw: Float, op0: Float = 1f) {
        if (d < 0 || d > dur) return
        val p = d / dur
        ring(x, y, r0 + (r1 - r0) * eout(p), color, sw * (1 - 0.6f * p), op0 * (1 - p))
    }

    fun rays(x: Float, y: Float, d: Float, dur: Float, cnt: Int, r0: Float, len: Float, color: Int, w: Float, rot: Float, seed: Int) {
        if (layer != L_LINES || d < 0 || d > dur) return
        val p = d / dur
        for (q in 0 until cnt) {
            val a = rot + q.toFloat() / cnt * TAU1 + (h(seed + q * 1.9f) - 0.5f) * 0.3f
            val l = len * (0.55f + 0.45f * h(seed + q * 3.7f))
            val a1 = r0 + l * eout(p); val a0 = r0 + l * eout(p) * 0.45f
            g.line(x + cos(a) * a0, y + sin(a) * a0, x + cos(a) * a1, y + sin(a) * a1, rgba(color, 1 - p), w * (1 - 0.7f * p))
        }
    }

    fun sparks(x: Float, y: Float, d: Float, dur: Float, cnt: Int, sp: Float, color: Int, seed: Int, grav: Float = 0f, w: Float = 2.5f, a0: Float = Float.NaN, a1: Float = 0f) {
        if (layer != L_LINES || d < 0 || d > dur) return
        val t = d / 1000; val p = d / dur
        for (q in 0 until cnt) {
            val a = if (a0.isNaN()) h(seed + q * 1.7f) * TAU1 else a0 + (a1 - a0) * h(seed + q * 1.7f)
            val v = sp * (0.45f + 0.55f * h(seed + q * 2.9f))
            val px = x + cos(a) * v * t; val py = y + sin(a) * v * t + grav * t * t
            val vx = cos(a) * v; val vy = sin(a) * v + 2 * grav * t; val m = hypot(vx, vy).coerceAtLeast(1f)
            val l = 5 + 12 * (1 - p)
            g.line(px, py, px - vx / m * l, py - vy / m * l, rgba(color, 1 - p), w * (1 - 0.5f * p))
        }
    }

    fun drops(x: Float, y: Float, d: Float, dur: Float, cnt: Int, sp: Float, color: Int, seed: Int, r: Float = 3f, spread: Float = 2.4f) {
        if (layer != L_RINGS || d < 0 || d > dur) return
        val t = d / 1000; val p = d / dur
        for (q in 0 until cnt) {
            val a = -PI1 / 2 + (h(seed + q) - 0.5f) * spread
            val v = sp * (0.45f + 0.55f * h(seed + q * 3.3f))
            val px = x + cos(a) * v * t; val py = y + sin(a) * v * t + 760 * t * t
            if (py > gnd + 87) continue
            disc(px, py, r * (1 - 0.35f * p), color, 1 - p * p)
        }
    }

    fun rockP(x: Float, y: Float, zz: Float, a: Float): Path {
        val c = cos(a); val s = sin(a); val p = g.begin()
        for (i in 0 until 4) {
            val u = ROCK[2 * i]; val v = ROCK[2 * i + 1]
            val px = x + (u * c - v * s) * zz; val py = y + (u * s + v * c) * zz
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
        return p
    }

    fun shards(x: Float, y: Float, d: Float, dur: Float, cnt: Int, sp: Float, fills: IntArray, seed: Int, sz: Float = 5f, grav: Float = 520f) {
        if (layer != L_FRONT || d < 0 || d > dur) return
        val t = d / 1000; val p = d / dur; val op = 1 - p * p
        for (q in 0 until cnt) {
            val a = h(seed + q * 1.3f) * TAU1
            val v = sp * (0.4f + 0.6f * h(seed + q * 2.1f))
            val path = rockP(x + cos(a) * v * t, y + sin(a) * v * t + grav * t * t, sz * (0.6f + 0.7f * h(seed + q * 4.7f)), t * (5 + q % 4) + q)
            g.fill(path, rgba(fills[q % fills.size], op))
            g.stroke(path, rgba(WHITE, op), 1f)
        }
    }

    fun motes(x: Float, y: Float, d: Float, dur: Float, cnt: Int, spread: Float, rise: Float, color: Int, seed: Int, op: Float = 1f) {
        if (d < 0) return
        val fo = op * (if (dur > 0) 1 - win(d, dur * 0.75f, dur) else 1f)
        if (fo <= 0.01f) return
        for (q in 0 until cnt) {
            val ph = frac(h(seed + q) + d / (900 + 500 * h(seed + q * 5f)))
            val px = x + (h(seed + q * 7f) - 0.5f) * spread + sin(d * 0.006f + q) * 5
            twinkle(px, y - ph * rise, 2.4f + 2.6f * h(seed + q * 9f), bell(ph) * fo, color, 0.3f)
        }
    }

    fun flameP(x: Float, y: Float, hh: Float, w: Float, sw2: Float): Path {
        val p = g.begin()
        p.moveTo(x - w, y)
        p.cubicTo(x - w, y - hh * 0.45f, x + sw2 - w * 0.35f, y - hh * 0.72f, x + sw2, y - hh)
        p.cubicTo(x + sw2 + w * 0.35f, y - hh * 0.72f, x + w, y - hh * 0.45f, x + w, y)
        p.quadTo(x, y + w * 0.75f, x - w, y)
        p.close()
        return p
    }

    fun flame(x: Float, y: Float, hh: Float, w: Float, seed: Int, op: Float, pal: Int = PAL_FIRE) {
        if (layer != L_FRONT || op <= 0.01f || hh < 1) return
        val c = PALS[pal]
        val fl = 1 + sin(now * 0.031f + seed * 2.1f) * 0.13f + sin(now * 0.057f + seed) * 0.08f
        val sw2 = sin(now * 0.021f + seed * 1.3f) * w * 0.55f
        val hf = hh * fl
        g.fill(flameP(x, y, hf, w, sw2), rgba(c[0], op * 0.92f))
        g.fill(flameP(x, y - hf * 0.04f, hf * 0.68f, w * 0.62f, sw2 * 0.8f), rgba(c[1], op))
        g.fill(flameP(x, y - hf * 0.05f, hf * 0.36f, w * 0.3f, sw2 * 0.5f), rgba(c[2], op))
    }

    /** Flames in an arch over the foe, rising one after another, then dying down between [fadeA] and [fadeB]. */
    fun ring6(d: Float, P: V, nT: Int, hh: Float, w: Float, seed: Int, fadeA: Float, fadeB: Float, pal: Int = PAL_FIRE) {
        for (q in 0 until nT) {
            val a = PI1 * (1 + q.toFloat() / (nT - 1))
            val gg = eout(win(d, q * 18f, q * 18f + 160)) * (1 - win(d, fadeA, fadeB))
            flame(P.x + cos(a) * 46, P.y + 10 + sin(a) * 54, hh * gg * (0.7f + 0.5f * h(q + seed)), w, q + seed, gg, pal)
        }
    }

    fun dropP(x: Float, y: Float, r: Float): Path {
        val p = g.begin()
        p.moveTo(x, y - r * 1.45f)
        p.cubicTo(x + r * 0.9f, y - r * 0.25f, x + r, y + r * 0.9f, x, y + r * 0.9f)
        p.cubicTo(x - r, y + r * 0.9f, x - r * 0.9f, y - r * 0.25f, x, y - r * 1.45f)
        p.close()
        return p
    }

    fun drop(x: Float, y: Float, r: Float, fill: Int, op: Float) {
        if (layer != L_FRONT || op <= 0.01f || r <= 0.3f) return
        val p = dropP(x, y, r)
        g.fill(p, rgba(fill, op))
        g.stroke(p, rgba(CREAM, op), 1.4f)
        twinkle(x - r * 0.35f, y - r * 0.2f, r * 0.45f, op * 0.9f, WHITE)
    }

    /** A crescent opening to the right, turned by [rotDeg]. */
    fun crescent(x: Float, y: Float, r: Float, rotDeg: Float, fill: Int, op: Float, stroke: Int = 0, iceFill: Boolean = false) {
        if (layer != L_FRONT || op <= 0.01f || r <= 0.5f) return
        g.save(); g.translate(x, y); g.rotate(rotDeg * PI1 / 180)
        val p = g.begin()
        OVAL.set(-r, -r, r, r)
        p.moveTo(0f, -r)
        p.arcTo(OVAL, -90f, -180f, false)
        val cx = 0.892f * r; val r2 = 1.34f * r
        OVAL.set(cx - r2, -r2, cx + r2, r2)
        p.arcTo(OVAL, 131.73f, 96.54f, false)
        p.close()
        if (iceFill) g.fill(p, ice(-r, -r, r, r), op) else g.fill(p, rgba(fill, op))
        if (stroke != 0) g.stroke(p, rgba(stroke, op), 1.5f)
        g.restore()
    }

    fun spikes(cx: Float, gy: Float, d: Float, cnt: Int, hmax: Float, spread: Float, seed: Int, op: Float) {
        if (layer != L_FRONT || d < 0 || op <= 0.01f) return
        val gg = eout(win(d, 0f, 140f))
        for (q in 0 until cnt) {
            val u = if (cnt == 1) 0f else q.toFloat() / (cnt - 1) - 0.5f
            val x = cx + u * spread + (h(seed + q) - 0.5f) * 12
            val hh = hmax * (0.45f + 0.55f * h(seed + q * 2.3f)) * (1 - abs(u) * 0.6f) * gg
            if (hh <= 1) continue
            val w = 6 + hh * 0.12f; val lean = u * hh * 0.5f
            val p = g.begin()
            p.moveTo(x - w, gy); p.lineTo(x + lean, gy - hh); p.lineTo(x + w, gy); p.close()
            g.fill(p, ice(x - w, gy - hh, x + w, gy), op)
            g.stroke(p, rgba(WHITE, op), 1.4f)
        }
    }

    fun iceBlock(cx: Float, cy: Float, w: Float, hh: Float, op: Float, crack: Float, seed: Int) {
        if (op <= 0.01f) return
        if (layer == L_FRONT) {
            val p = g.begin()
            for (i in 0 until 8) { val x = cx + ICE8[2 * i] * w; val y = cy + ICE8[2 * i + 1] * hh; if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
            p.close()
            g.fill(p, ice(cx - w, cy - hh, cx + w, cy + hh), op * 0.9f)
            g.stroke(p, rgba(WHITE, op * 0.9f), 2f)
            val c0x = cx + 0.12f * w; val c0y = cy - 0.12f * hh
            val cr = g.begin()
            for (j in intArrayOf(1, 3, 4, 6)) { cr.moveTo(c0x, c0y); cr.lineTo(cx + ICE8[2 * j] * w, cy + ICE8[2 * j + 1] * hh) }
            g.stroke(cr, rgba(WHITE, op * 0.45f), 1.2f)
            twinkle(cx - 0.45f * w, cy - 0.55f * hh, 7f, op * (0.6f + 0.4f * sin(now * 0.02f)), WHITE)
        }
        if (crack > 0) for (q in 0 until 3) {
            jag(V(cx + (h(seed + q) - 0.5f) * w * 0.6f, cy - hh * 0.85f), V(cx + (h(seed + q * 5) - 0.5f) * w * 1.4f, cy + hh * 0.2f + q * hh * 0.25f), 6, 7f, seed + q, WHITE, 2f, op * cl(crack * 3 - q))
        }
    }

    fun waveP(wx: Float, hh: Float): Path {
        val b = gnd + 12; val bot = gnd + 106
        val p = g.begin()
        p.moveTo(wx - 70, bot); p.lineTo(wx - 40, b)
        p.quadTo(wx + 70, b - hh, wx + 150, b - hh * 0.55f)
        p.quadTo(wx + 120, b - hh * 0.34f, wx + 182, b - hh * 0.26f)
        p.lineTo(wx + 230, bot); p.close()
        return p
    }

    fun wave(wx: Float, hh: Float, fill: Int, op: Float, foam: Boolean, iceFill: Boolean = false) {
        if (layer != L_FRONT || op <= 0.01f) return
        val p = waveP(wx, hh)
        if (iceFill) g.fill(p, ice(wx - 40, gnd + 12 - hh, wx + 182, gnd + 12), op) else g.fill(p, rgba(fill, op))
        g.stroke(p, rgba(if (iceFill) WHITE else CREAM, op), if (iceFill) 2.5f else 2f)
        if (foam) {
            val b = gnd + 12; val f = g.begin()
            f.moveTo(wx - 40, b); f.quadTo(wx + 70, b - hh, wx + 150, b - hh * 0.55f)
            g.stroke(f, rgba(WHITE, op * 0.8f), 5f)
        }
    }

    fun crest(wx: Float, hh: Float, t: Float): V {
        val b = gnd + 12
        return V((1 - t) * (1 - t) * (wx - 40) + 2 * t * (1 - t) * (wx + 70) + t * t * (wx + 150), b - 2 * t * (1 - t) * hh - t * t * hh * 0.55f)
    }

    fun waves(wx: Float, hh: Float) { wave(wx - 60, hh * 0.6f, MOON_C, 0.5f, false); wave(wx, hh, 0xFF3FA9A0.toInt(), 0.86f, true) }

    /** A low swell of water moving along the ground at [sx]. */
    fun swell(sx: Float, w0: Float, w1: Float, rise: Float, fill: Int, stroke: Int, op: Float) {
        if (layer != L_FRONT || op <= 0.01f) return
        val p = g.begin()
        p.moveTo(sx - w0, gnd + 16); p.quadTo(sx + (w1 - w0) / 2, gnd + 16 - rise, sx + w1, gnd + 16); p.close()
        g.fill(p, rgba(fill, op)); g.stroke(p, rgba(stroke, op), 2f)
    }

    fun bird(x: Float, y: Float, sc: Float, flap: Float, op: Float, rotDeg: Float) {
        if (layer != L_FRONT || op <= 0.01f) return
        g.save(); g.translate(x, y); g.rotate(rotDeg * PI1 / 180); g.scale(max(0.001f, sc))
        val w1 = -14 * flap
        val p = g.begin()
        p.moveTo(0f, 0f); p.quadTo(-16f, w1 - 6, -34f, w1); p.quadTo(-22f, w1 * 0.3f + 4, -8f, 6f); p.close()
        p.moveTo(0f, 0f); p.quadTo(16f, w1 - 6, 34f, w1); p.quadTo(22f, w1 * 0.3f + 4, 8f, 6f); p.close()
        p.moveTo(-5f, -2f); p.quadTo(0f, -12f, 5f, -2f); p.quadTo(4f, 10f, 0f, 26f); p.quadTo(-4f, 10f, -5f, -2f); p.close()
        p.moveTo(-3f, -6f); p.lineTo(0f, -14f); p.lineTo(3f, -6f); p.close()
        g.fill(p, shader(Gr.FIRE, 0f, 6f, 36f), op)
        g.stroke(p, rgba(CREAM, op), 1.2f)
        g.restore()
    }

    fun flake(x: Float, y: Float, r: Float, rot: Float, op: Float, color: Int = WHITE, w: Float = 2.5f) {
        if (layer != L_FRONT || op <= 0.01f || r < 1) return
        val p = g.begin()
        for (q in 0 until 6) {
            val a = rot + q * PI1 / 3; val c = cos(a); val s = sin(a)
            val bx = x + c * r * 0.55f; val by = y + s * r * 0.55f
            p.moveTo(x, y); p.lineTo(x + c * r, y + s * r)
            p.moveTo(bx, by); p.lineTo(bx + cos(a + 0.7f) * r * 0.3f, by + sin(a + 0.7f) * r * 0.3f)
            p.moveTo(bx, by); p.lineTo(bx + cos(a - 0.7f) * r * 0.3f, by + sin(a - 0.7f) * r * 0.3f)
        }
        g.stroke(p, rgba(color, op), w)
    }

    fun streak(hx: Float, hy: Float, dx: Float, dy: Float, len: Float, w: Float, color: Int, op: Float) {
        val m = hypot(dx, dy).coerceAtLeast(1f); val ux = dx / m; val uy = dy / m
        for (q in 0 until 3) {
            val off = (q - 1) * w * 0.35f; val k2 = 1 - abs(q - 1) * 0.35f
            ln(hx - uy * off, hy + ux * off, hx - ux * len * k2 - uy * off, hy - uy * len * k2 + ux * off, if (q == 1) WHITE else color, if (q == 1) w * 0.45f else w * 0.6f, op)
        }
    }

    fun meteor(from: V, to: V, d: Float, dur: Float, size: Float, color: Int, seed: Int, head: Int = CREAM) {
        if (d < 0 || d >= dur) return
        val p = ein(d / dur); val hx = lerp(from.x, to.x, p); val hy = lerp(from.y, to.y, p)
        streak(hx, hy, to.x - from.x, to.y - from.y, 60 + 90 * size, 6 + 6 * size, color, 0.9f)
        disc(hx, hy, 7 + 6 * size, head, 1f, color, 3f)
        for (q in 0 until 4) {
            val bq = cl(p - 0.04f * (q + 1))
            twinkle(lerp(from.x, to.x, bq) + (h(seed + q) - 0.5f) * 16, lerp(from.y, to.y, bq) + (h(seed + q * 3) - 0.5f) * 16, 3f, 1 - q * 0.2f, color)
        }
    }

    /** A star's sign: a disc in its color with its glyph engraved. */
    fun stamp(id: StarKind, x: Float, y: Float, sc: Float, op: Float, rotDeg: Float) {
        if (op <= 0.01f || sc <= 0.01f) return
        disc(x, y, 13 * sc, starC(id), 0.28f * op)
        disc(x, y, 9 * sc, starC(id), op, CREAM, 2f)
        if (layer != L_FRONT) return
        val (d, filled) = starGlyph(id)
        g.save(); g.translate(x, y); g.rotate(rotDeg * PI1 / 180); g.scale(sc * 0.72f); g.translate(-8f, -8f)
        val path = SvgPaths.of(d)
        if (filled) g.fill(path, rgba(INK, op))
        if (!filled || id == STAR || id == METEOR) g.stroke(path, rgba(INK, op), 1.8f)
        g.restore()
    }

    fun boom(d: Float, x: Float, y: Float, size: Float, color: Int) {
        if (d < 0 || d > 1100) return
        if (d < 420) gdisc(x, y, size * (0.35f + 0.85f * eout(d / 420)), Gr.FIRE, 1 - d / 420)
        if (d < 460) ring(x, y, size * (0.3f + 1.7f * eout(d / 460)), color, 3f, 1 - d / 460)
        if (layer == L_FRONT) for (k in 0 until 5) {
            val tau = d / 1000; if (tau > 1.8f) break
            val vx = (h(k + 11f) - 0.5f) * 360; val vy = 160 + h(k * 2 + 13f) * 200
            val rx = x + vx * tau; val ry = y - vy * tau + 480 * tau * tau
            if (ry > gnd + 112) continue
            g.fill(rockP(rx, ry, 3f + k % 3, tau * (6 + k % 5)), if (k % 2 == 1) 0xFF2A2547.toInt() else 0xFF4A3F6B.toInt())
        }
        if (d > 120) { val q = (d - 120) / 980; gdisc(x + (h(7f) - 0.5f) * 10, y - size * 0.3f - q * 40, size * (0.45f + 0.6f * q), Gr.SMOKE, 0.75f * (1 - q)) }
    }

    // ---- beats --------------------------------------------------------------------------------

    fun beat(b: StarBeats.Beat, d: Float) {
        when (b.kind) {
            StarBeats.Kind.PAIR -> {
                val over = if (b.fusion!!.overWren) V(W.x + 20, max(W.y - 120, top + 30)) else V(X.x, X.y - 40)
                collide(b.ids, d, over)
                if (d >= StarBeats.COLLIDE_MS) pair(b.ids[0], b.ids[1], d - StarBeats.COLLIDE_MS)
            }
            StarBeats.Kind.SEVEN -> seven(d, b.ids)
            StarBeats.Kind.SINGLE -> Unit
        }
    }

    /** The two signs fly in from either side and collide at [P]. */
    fun collide(ids: List<StarKind>, d: Float, P: V) {
        if (d < 0 || d > 520) return
        val c = StarBeats.COLLIDE_MS.toFloat(); val p = ein(win(d, 0f, c)); val sc = 1.7f + 0.4f * kz
        if (d < c) for (q in 0..1) {
            val sx = P.x + (if (q == 1) 120 else -120)
            val gx = lerp(sx, P.x, p); val gy = lerp(P.y - 40, P.y, p)
            ln(gx, gy, lerp(sx, P.x, cl(p - 0.25f)), lerp(P.y - 40, P.y, cl(p - 0.25f)), starC(ids[q]), 6f, 0.6f)
            stamp(ids[q], gx, gy, sc, cl(d / 80), (if (q == 1) 200f else -200f) * (1 - p))
        } else {
            val dd = d - c
            flashStar(P.x, P.y, dd, 260f, 20f, 90 + 60 * kz, WHITE, 0.18f)
            expRing(P.x, P.y, dd, 320f, 14f, 90 + 40 * kz, starC(ids[0]), 5f)
            expRing(P.x, P.y, dd - 40, 320f, 14f, 70 + 40 * kz, starC(ids[1]), 5f)
            flash += 0.3f * (1 - win(dd, 0f, 140f))
        }
    }

    fun pair(a: StarKind, b: StarKind, dd: Float) {
        when (a to b) {
            STAR to HALO -> eclipse(dd)
            STAR to MOON -> glitteringTide(dd)
            STAR to METEOR -> sunfall(dd)
            STAR to FLARE -> solarFlare(dd)
            STAR to COMET -> prism(dd)
            STAR to NEBULA -> rainbow(dd)
            HALO to MOON -> springTide(dd)
            HALO to METEOR -> haloshot(dd)
            HALO to FLARE -> harvestHalo(dd)
            HALO to COMET -> winterHalo(dd)
            HALO to NEBULA -> nightDew(dd)
            MOON to METEOR -> splashdown(dd)
            MOON to FLARE -> steamBurst(dd)
            MOON to COMET -> frozenWave(dd)
            MOON to NEBULA -> springRain(dd)
            METEOR to FLARE -> fireball(dd)
            METEOR to COMET -> hailstorm(dd)
            METEOR to NEBULA -> wishingStar(dd)
            FLARE to COMET -> frostfire(dd)
            FLARE to NEBULA -> phoenix(dd)
            COMET to NEBULA -> frostBloom(dd)
            else -> Unit
        }
    }

    /** Eclipse: the moon slides across a blazing sun; at totality a diamond flash, the corona, and a golden ward. */
    fun eclipse(dd: Float) {
        val P = V(X.x, X.y - 30); val s1 = 34 + 26 * z
        val sunOp = cl(dd / 150) * (1 - win(dd, 950f, 1150f)); val mp = eio(win(dd, 50f, 480f))
        gdisc(P.x, P.y, s1 * 1.9f, Gr.GLOW, 0.6f * sunOp * (if (dd < 480) 1f else 0.4f))
        gdisc(P.x, P.y, s1, Gr.BALL, sunOp)
        if (dd < 480) disc(lerp(P.x + s1 * 2.4f, P.x, mp), P.y, s1 * 1.02f, NIGHT, sunOp)
        else {
            val tot = 1 - win(dd, 900f, 1150f); val dt = dd - 480
            disc(P.x, P.y, s1 * 1.02f, NIGHT, tot)
            ring(P.x, P.y, s1 + 8, STAR_C, 10f, 0.5f * tot)
            ring(P.x, P.y, s1 + 3, CREAM, 5f, tot)
            val nC = 12 + 2 * ti
            for (q in 0 until nC) {
                val a = q.toFloat() / nC * TAU1 + dd * 0.0004f
                val l = (30 + 40 * z) * (0.6f + 0.4f * h(q + 101)) * (0.9f + 0.1f * sin(now * 0.02f + q))
                ln(P.x + cos(a) * (s1 + 8), P.y + sin(a) * (s1 + 8), P.x + cos(a) * (s1 + 8 + l), P.y + sin(a) * (s1 + 8 + l), CREAM, 2.5f, 0.7f * tot)
            }
            flashStar(P.x - s1 * 0.72f, P.y - s1 * 0.72f, dt, 380f, 10f, 70 + 50 * kz, WHITE, 0.14f)
            flash += 0.3f * (1 - win(dt, 0f, 200f))
        }
        val ps = win(dd, 600f, 900f)
        if (ps > 0 && ps < 1) for (q in 0 until 5) {
            val p0 = toWren(P, mid(0.47f, 30f + q * 14), cl(ps * 1.25f - q * 0.06f))
            twinkle(p0.x, p0.y, 6f, 1 - q * 0.15f, if (q % 2 == 1) HALO_C else STAR_C)
        }
        expRing(W.x, W.y - 6, dd - 900, 500f, 20f, 120f, STAR_C, 5f)
    }

    /** Glittering tide: a sunlit wave full of glints crashes over the foe in sparkling spray. */
    fun glitteringTide(dd: Float) {
        val p = win(dd, 0f, 700f); val x = wx(p); val hh = wh(p, 115 + 115 * kz); val dc = 700 * PC
        if (p > 0 && p < 1) {
            waves(x, hh)
            val nG = 6 + 2 * ti
            for (q in 0 until nG) { val c = crest(x, hh, (q + 0.5f) / nG); twinkle(c.x, c.y + 6, 3 + 4 * abs(sin(now * 0.02f + q * 1.7f)), 0.95f, if (q % 2 == 1) CREAM else STAR_C) }
        }
        val dk = dd - dc
        if (dk < 0) return
        drops(X.x - 10, X.y - 20, dk, 900f, 14 + 4 * ti, 340 + 120 * kz, METEOR_C, 151, 3.5f)
        drops(X.x, X.y - 30, dk, 900f, 10 + 2 * ti, 300f, STAR_C, 153, 3f)
        for (q in 0 until 8 + 2 * ti) flashStar(X.x + (h(q + 155) - 0.5f) * 170, X.y - 30 + (h(q * 3 + 157) - 0.5f) * 150, dk - q * 45, 300f, 4f, 22 + 18 * kz, if (q % 2 == 1) CREAM else STAR_C, 0.2f)
        rays(X.x, X.y - 20, dk, 500f, 10 + 2 * ti, 20f, 120 + 140 * kz, STAR_C, 3f, 0f, 159)
        flash += 0.22f * (1 - win(dk, 0f, 180f))
    }

    /** Sunfall: a second sun appears in the sky and falls on the foe, bursting into a white-gold star. */
    fun sunfall(dd: Float) {
        val sk = sky(X.x + 91, 30f); val t0 = V(X.x, X.y - 20)
        if (dd < 280) {
            val gg = win(dd, 0f, 220f)
            gdisc(sk.x, sk.y, 26 * gg, Gr.GLOW, 0.6f * gg)
            gdisc(sk.x, sk.y, (10 + 6 * z) * gg * (1 + 0.1f * sin(now * 0.04f)), Gr.BALL, gg)
        }
        val pc = win(dd, 260f, 480f)
        if (dd >= 260 && pc < 1) {
            val pe = ein(pc); val hx = lerp(sk.x, t0.x, pe); val hy = lerp(sk.y, t0.y, pe)
            streak(hx, hy, t0.x - sk.x, t0.y - sk.y, 100 + 120 * z, 14 + 8 * z, STAR_C, 1f)
            gdisc(hx, hy, 14 + 8 * z, Gr.BALL, 1f)
        }
        val dk = dd - 480
        if (dk < 0) return
        oval(X.x, gnd + 6, 80 * (0.5f + 0.5f * eout(win(dk, 0f, 200f))), 10f, 0xFF1A1220.toInt(), 0.6f * (1 - win(dk, 500f, 900f)))
        flashStar(t0.x, t0.y, dk, 520f, 20f, 120 + 130 * kz, CREAM, 0.14f)
        flashStar(t0.x, t0.y, dk, 420f, 10f, 80 + 70 * kz, STAR_C, 0.3f)
        gdisc(t0.x, t0.y, (40 + 40 * z) * eout(win(dk, 0f, 160f)), Gr.BALL, 1 - win(dk, 250f, 650f))
        rays(t0.x, t0.y, dk, 600f, 12 + 4 * ti, 30f, 180 + 220 * kz, CREAM, 4f, 0.2f, 161)
        expRing(t0.x, t0.y, dk, 520f, 20f, 150 + 100 * kz, STAR_C, 6f)
        expRing(t0.x, t0.y, dk - 60, 520f, 20f, 110 + 80 * kz, METEOR_C, 4f)
        sparks(t0.x, t0.y, dk, 700f, 14 + 3 * ti, 420f, STAR_C, 163, 320f)
        flash += (0.35f + 0.3f * kz) * (1 - win(dk, 0f, 220f))
    }

    /** Solar flare: the ground under the foe glows, then erupts in a pillar of white-gold fire. */
    fun solarFlare(dd: Float) {
        val gl = win(dd, 0f, 200f)
        oval(X.x, gnd + 4, 30 + 60 * gl, 6 + 6 * gl, 0xFFFFE38A.toInt(), 0.7f * gl * (1 - win(dd, 700f, 1000f)))
        if (dd < 220) for (q in 0 until 5) {
            val hx = X.x - 40 + q * 20
            jag(V(hx, gnd), V(hx + 4, gnd - 40 - 40 * gl), 5, 4f, q + floor(now / 60).toInt(), 0xFFFFE38A.toInt(), 2f, 0.5f * gl)
        }
        val dk = dd - 200
        if (dk < 0) return
        val gg = eout(win(dk, 0f, 160f)) * (1 - win(dk, 600f, 900f))
        flame(X.x - 30, gnd + 6, (150 + 60 * kz) * gg, 22f, 203, gg, PAL_SUN)
        flame(X.x + 30, gnd + 6, (160 + 60 * kz) * gg, 22f, 205, gg, PAL_SUN)
        flame(X.x, gnd + 6, (260 + 90 * kz) * gg, 40 + 22 * kz, 201, gg, PAL_SUN)
        gdisc(X.x, X.y, (60 + 50 * z) * (0.3f + 0.7f * eout(win(dk, 0f, 300f))), Gr.BALL, 0.7f * (1 - win(dk, 0f, 600f)))
        sparks(X.x, gnd - 40, dk, 800f, 14 + 4 * ti, 360f, 0xFFFFE38A.toInt(), 207, -200f, 2.5f, -PI1 * 0.95f, -PI1 * 0.05f)
        rays(X.x, X.y - 40, dk, 600f, 10 + 2 * ti, 30f, 150 + 160 * kz, CREAM, 3f, 0f, 209)
        flash += (0.35f + 0.25f * kz) * (1 - win(dk, 0f, 200f))
    }

    /** Prism: ice locks the foe, a beam of sunlight splits into rainbow rays through it, and the crystal bursts. */
    fun prism(dd: Float) {
        val ib = eout(win(dd, 0f, 150f)); val shT = 720f
        chill = max(chill, 0.45f * ib * (1 - win(dd, 800f, 1100f)))
        if (dd < shT) iceBlock(X.x, X.y + 6, 60 + 6 * z, 78 + 6 * z, ib, win(dd, shT - 200, shT), 211)
        val bp = win(dd, 150f, 260f); val bo = bp * (1 - win(dd, shT - 40, shT + 40))
        if (bo > 0) {
            val b0 = V(lerp(W.x, X.x, 0.26f), top - 30); val bx = lerp(b0.x, X.x - 20, bp); val by = lerp(b0.y, X.y - 20, bp)
            ln(b0.x, b0.y, bx, by, CREAM, 12 + 6 * kz, 0.45f * bo)
            ln(b0.x, b0.y, bx, by, WHITE, 4f, bo)
            if (bp >= 1) for (q in 0 until 7) {
                val a = -0.9f + q * 0.26f + sin(now * 0.004f) * 0.04f; val l = 240 + 160 * kz
                ln(X.x + 10, X.y - 10, X.x + 10 + cos(a) * l, X.y - 10 + sin(a) * l, RB[q], 5 + 3 * kz, 0.85f * bo * (0.8f + 0.2f * sin(now * 0.03f + q)))
            }
            ring(X.x, X.y - 10, 92 + 10 * kz, WHITE, 1.5f, 0.5f * bo)
            twinkle(X.x - 92 - 10 * kz, X.y - 10, 10 + 4 * sin(now * 0.02f), bo, CREAM, 0.2f)
            twinkle(X.x + 92 + 10 * kz, X.y - 10, 10 + 4 * sin(now * 0.02f + 1), bo, CREAM, 0.2f)
        }
        val ds = dd - shT
        if (ds >= 0) {
            shards(X.x, X.y, ds, 420f, 14 + 3 * ti, 340 + 120 * kz, RB, 213, 6 + 2 * z)
            flashStar(X.x, X.y, ds, 320f, 20f, 110 + 80 * kz, WHITE, 0.16f)
            for (q in 0 until 7) expRing(X.x, X.y, ds - q * 30, 420f, 16f, 90 + 50 * kz + q * 8, RB[q], 3f)
            flash += 0.35f * (1 - win(ds, 0f, 180f))
        }
    }

    /** Rainbow: sunlight catches a dewdrop and throws a rainbow back to Wren; the drop slides down it and heals her. */
    fun rainbow(dd: Float) {
        val gg = eout(win(dd, 0f, 180f))
        if (dd < 320) {
            drop(X.x, X.y - 30, (7 + 3 * z) * gg, NEBULA_C, gg)
            flashStar(X.x - 4, X.y - 36, dd - 120, 300f, 6f, 40 + 30 * kz, CREAM, 0.2f)
        }
        val ap = eio(win(dd, 200f, 650f)); val fo = 1 - win(dd, 950f, 1150f)
        val cx = (X.x + W.x) / 2; val cy = gnd - 18; val rx = (X.x - W.x) / 2
        if (ap > 0 && fo > 0 && layer == L_FRONT) for (q in 0 until 7) {
            val r0 = rx + 18 - q * 6
            g.begin(); g.ellipseArc(cx, cy, r0, r0 * 0.82f, TAU1 - PI1 * ap, TAU1)
            g.stroke(g.path, rgba(RB[q], 0.85f * fo), 5.5f)
        }
        val pd = win(dd, 380f, 880f)
        if (pd > 0 && pd < 1) {
            val a = TAU1 - PI1 * eio(pd); val r0 = rx - 3
            val px = cx + cos(a) * r0; val py = cy + sin(a) * r0 * 0.82f - 4
            drop(px, py, 7 + 3 * z, NEBULA_C, 1f)
            twinkle(px + 8, py - 10, 5f, 0.9f, WHITE)
        }
        val dh = dd - 880
        if (dh >= 0) {
            for (q in 0 until 3) drops(W.x, W.y - 30, dh, 600f, 5, 260f, RB[q * 2], 171 + q * 9, 3f)
            flashStar(W.x, W.y - 40, dh, 320f, 10f, 60 + 30 * kz, WHITE, 0.22f)
            motes(W.x, W.y + 20, dh, 800f, 10, 100f, 140f, STAR_C, 179)
        }
    }

    /** Spring tide: a full moon rises and pulls a towering double wave over the foe; the tide drains back to Wren. */
    fun springTide(dd: Float) {
        val mo = cl(dd / 300) * (1 - win(dd, 1000f, 1160f)); val r = 46 + 18 * z
        val mx = lerp(W.x, X.x, 0.8f); val my = max(lerp(170f, 80f, eout(win(dd, 0f, 450f))), top + r * 0.8f)
        gdisc(mx, my, r * 1.8f, Gr.MOON_GLOW, 0.5f * mo, L_BACK)
        gdisc(mx, my, r, Gr.MOON_DISC, mo, L_BACK)
        oval(mx - 12, my - 10, r * 0.2f, r * 0.2f, 0xFFB9BEDF.toInt(), 0.45f * mo)
        oval(mx + 14, my + 12, r * 0.14f, r * 0.14f, 0xFFB9BEDF.toInt(), 0.45f * mo)
        if (layer == L_BACK && mo > 0.01f) {
            val sea = X.y + 28 - 22 * eio(win(dd, 100f, 500f)) * (1 - win(dd, 900f, 1150f))
            val p = g.begin(); p.addRect(left - 24, sea, right + 24, gnd - 10, Path.Direction.CW)
            g.fill(p, rgba(0xFF4FA3B8.toInt(), 0.6f * mo))
        }
        val p = win(dd, 200f, 800f); val dc = 200 + 600 * PC; val hh = wh(p, 160 + 120 * kz)
        if (p > 0 && p < 1) { val x = wx(p); wave(x - 110, hh * 0.7f, MOON_C, 0.55f, true); wave(x, hh, 0xFF2F8F9A.toInt(), 0.88f, true) }
        val dk = dd - dc
        if (dk >= 0) {
            drops(X.x - 10, X.y - 40, dk, 900f, 18 + 4 * ti, 380 + 120 * kz, METEOR_C, 181, 4f)
            drops(X.x + 10, X.y - 60, dk, 900f, 10 + 2 * ti, 320f, WHITE, 183, 3f)
            expRing(X.x, X.y, dk, 460f, 20f, 140 + 60 * kz, CREAM, 5f)
        }
        val rp2 = win(dd, 760f, 1040f)
        if (rp2 > 0 && rp2 < 1) { val sx = lerp(X.x, W.x, eio(rp2)); swell(sx, 60f, 60f, 36f, METEOR_C, WHITE, 0.7f); twinkle(sx, gnd - 6, 6f, 1f, WHITE) }
        expRing(W.x, W.y - 6, dd - 1040, 500f, 20f, 120f, MOON_C, 5f)
    }

    /** Haloshot: the meteor loops around a crescent moon and slingshots into the foe with a crescent slash. */
    fun haloshot(dd: Float) {
        val m = mid(0.54f, 80f); val mo = cl(dd / 200) * (1 - win(dd, 950f, 1150f))
        val a0 = V(m.x + cos(1.75f * PI1) * 70, m.y + sin(1.75f * PI1) * 55)
        gdisc(m.x, m.y, 64f, Gr.MOON_GLOW, 0.5f * mo)
        crescent(m.x, m.y, 30 + 10 * z, 20f, 0xFFE6ECF7.toInt(), mo, WHITE)
        var hd: V? = null; var dir = V(0f, 0f)
        if (dd >= 80 && dd < 260) {
            val from = V(right + 20, top - 20)
            hd = lp(from, V(m.x + 70, m.y), eio(win(dd, 80f, 260f))); dir = V(m.x + 70 - from.x, m.y - from.y)
        } else if (dd >= 260 && dd < 560) {
            val a = ein(win(dd, 260f, 560f)) * 1.75f * PI1
            hd = V(m.x + cos(a) * 70, m.y + sin(a) * 55); dir = V(-sin(a) * 70, cos(a) * 55)
        } else if (dd >= 560 && dd < 680) {
            hd = lp(a0, V(X.x, X.y - 20), ein(win(dd, 560f, 680f))); dir = V(X.x - a0.x, X.y - 20 - a0.y)
        }
        hd?.let { streak(it.x, it.y, dir.x, dir.y, 60 + 80 * z, 7 + 5 * z, METEOR_C, 1f); disc(it.x, it.y, 8 + 5 * z, CREAM, 1f, METEOR_C, 3f) }
        val dk = dd - 680
        if (dk >= 0) {
            crescent(X.x, X.y - 10, (50 + 30 * z) * (0.6f + 0.4f * eout(win(dk, 0f, 200f))), -40f, WHITE, 1 - win(dk, 0f, 500f))
            flashStar(X.x, X.y - 10, dk, 400f, 16f, 90 + 80 * kz, 0xFFE6ECF7.toInt(), 0.18f)
            expRing(X.x, X.y - 10, dk, 460f, 16f, 120 + 60 * kz, METEOR_C, 5f)
            sparks(X.x, X.y - 10, dk, 600f, 12 + 3 * ti, 400f, HALO_C, 191, 300f)
            flash += (0.25f + 0.25f * kz) * (1 - win(dk, 0f, 180f))
        }
        val ps = win(dd, 740f, 1000f)
        if (ps > 0 && ps < 1) { val p0 = toWren(m, mid(0.2f, 60f), ps); crescent(p0.x, p0.y, 12f, ps * 540, WHITE, 1f, HALO_C) }
        expRing(W.x, W.y - 6, dd - 1000, 500f, 20f, 120f, HALO_C, 5f)
    }

    /** Harvest halo: a huge orange moon rises behind the foe and rains embers that set it ablaze. */
    fun harvestHalo(dd: Float) {
        val mo = cl(dd / 300) * (1 - win(dd, 980f, 1160f)); val r = 70 + 30 * z
        val mx = X.x + 66; val my = lerp(260f, max(120f, top + r * 0.7f), eout(win(dd, 0f, 480f)))
        gdisc(mx, my, r * 1.6f, Gr.HARVEST_GLOW, 0.6f * mo, L_BACK)
        gdisc(mx, my, r, Gr.HARVEST, mo, L_BACK)
        oval(mx - 0.3f * r, my - 0.2f * r, 0.18f * r, 0.18f * r, 0xFFC25A2E.toInt(), 0.45f * mo)
        oval(mx + 0.25f * r, my + 0.1f * r, 0.12f * r, 0.12f * r, 0xFFC25A2E.toInt(), 0.45f * mo)
        oval(mx - 0.05f * r, my + 0.35f * r, 0.1f * r, 0.1f * r, 0xFFC25A2E.toInt(), 0.45f * mo)
        if (dd > 250 && dd < 900) for (q in 0 until 14 + 4 * ti) {
            val ph = frac((dd - 250) / 420 + h(q + 221))
            val sx = mx - 60 + h(q * 3 + 223) * 120 - 100 * ph; val sy = my + 20 + ph * (X.y - my)
            disc(sx, sy, 2.5f, if (q % 2 == 1) AMBER else 0xFFFF6B3C.toInt(), bell(ph))
            ln(sx, sy, sx + 10, sy - 10, FLARE_C, 1.5f, 0.5f * bell(ph))
        }
        val dk = dd - 560
        if (dk >= 0) {
            if (dk < 460) gdisc(X.x, X.y, (50 + 60 * z) * (0.35f + 0.65f * eout(dk / 460)), Gr.FIRE, 1 - dk / 460)
            expRing(X.x, X.y, dk, 420f, 20f, 110 + 60 * kz, FLARE_C, 5f)
            ring6(dk, X, 6 + 2 * ti, 34 + 30 * z, 8 + 4 * z, 230, 420f, 640f)
        }
        val ps = win(dd, 660f, 1000f)
        if (ps > 0 && ps < 1) {
            val p0 = toWren(V(mx, my), mid(0.54f, 40f), ps)
            crescent(p0.x, p0.y, 13f, ps * 540, FLARE_C, 1f, CREAM)
            twinkle(p0.x + 10, p0.y + 8, 4f, 0.8f, AMBER)
        }
        expRing(W.x, W.y - 6, dd - 1000, 500f, 20f, 120f, FLARE_C, 5f)
    }

    /** Winter halo: an icy crescent's moonbeam freezes the foe inside crescent blades of ice. */
    fun winterHalo(dd: Float) {
        val mo = cl(dd / 260) * (1 - win(dd, 950f, 1150f)); val m = V(X.x, max(X.y - 150, top + 36))
        gdisc(m.x, m.y, 56f, Gr.MOON_GLOW, 0.6f * mo)
        crescent(m.x, m.y, 26 + 10 * z, -30f, 0xFFDDF3FF.toInt(), mo, WHITE)
        chill = max(chill, 0.6f * mo)
        val bo = win(dd, 220f, 420f) * (1 - win(dd, 700f, 900f))
        if (bo > 0 && layer == L_FRONT) {
            val p = g.begin(); p.moveTo(m.x - 10, m.y + 10); p.lineTo(m.x + 10, m.y + 10); p.lineTo(X.x + 70, gnd); p.lineTo(X.x - 70, gnd); p.close()
            g.fill(p, rgba(0xFFDDF3FF.toInt(), 0.35f * bo))
        }
        val dk = dd - 420; val shT = 420f
        if (dk >= 0) {
            val nB = 4 + ti
            for (q in 0 until nB) {
                val u = q.toFloat() / (nB - 1) - 0.5f
                val gg = eout(win(dk, q * 20f, q * 20f + 140)) * (1 - win(dk, shT, shT + 200))
                crescent(X.x + u * (150 + 40 * z), gnd - 26 * gg, (22 + 14 * z * (1 - abs(u))) * gg, 90 + u * 60, 0, gg, WHITE, iceFill = true)
            }
            if (dk < shT) iceBlock(X.x, X.y + 6, 60 + 6 * z, 78 + 6 * z, eout(win(dk, 0f, 120f)), win(dk, shT - 200, shT), 241)
            flashStar(X.x, X.y, dk, 300f, 14f, 80 + 60 * kz, WHITE, 0.2f)
            val ds = dk - shT
            if (ds >= 0) {
                shards(X.x, X.y, ds, 300f, 12 + 3 * ti, 340 + 100 * kz, intArrayOf(0xFFE6F6FF.toInt(), COMET_C, WHITE), 243, 6 + 2 * z)
                flash += 0.25f * (1 - win(ds, 0f, 160f))
            }
        }
        val ps = win(dd, 700f, 1000f)
        if (ps > 0 && ps < 1) {
            val p0 = toWren(m, mid(0.47f, 40f), ps)
            crescent(p0.x, p0.y, 12f, ps * 540, 0xFFDDF3FF.toInt(), 1f, WHITE)
            flake(p0.x + 14, p0.y + 6, 6f, ps * 6, 0.8f)
        }
        expRing(W.x, W.y - 6, dd - 1000, 500f, 20f, 120f, COMET_C, 5f)
    }

    /** Night dew: night falls over Wren and silver dew drifts down from a crescent moon, warding and healing her. */
    fun nightDew(dd: Float) {
        val nt = cl(dd / 300) * (1 - win(dd, 950f, 1150f)); val m = V(W.x + 31, max(70f, top + 34))
        gdisc(m.x, m.y, 54f, Gr.MOON_GLOW, 0.6f * nt)
        crescent(m.x, m.y, 24 + 8 * z, 20f, 0xFFE6ECF7.toInt(), nt, WHITE)
        if (dd > 150 && dd < 900) for (q in 0 until 10 + 3 * ti) {
            val ph = frac((dd - 150) / 650 + h(q + 251))
            drop(W.x + (h(q * 3 + 253) - 0.5f) * 140, lerp(m.y + 20, W.y + 40, ph), 3.5f, MINT, bell(ph) * 0.9f * (1 - win(dd, 800f, 900f)))
        }
        expRing(W.x, W.y - 6, dd - 640, 500f, 20f, 120f, NEBULA_C, 5f)
        flashStar(W.x, W.y - 40, dd - 760, 320f, 10f, 60 + 30 * kz, WHITE, 0.22f)
    }

    /** Splashdown: the meteor plunges into the breaking wave and blasts up a towering column of water. */
    fun splashdown(dd: Float) {
        val p = win(dd, 0f, 640f); val dc = 640 * PC; val sk = sky(X.x + 101, 18f)
        if (p > 0 && p < 1) waves(wx(p), wh(p, 110 + 100 * kz))
        if (dd < 150) { val gg = win(dd, 0f, 130f); twinkle(sk.x, sk.y, 4 + 12 * gg, gg, WHITE, 0.18f) }
        meteor(sk, V(X.x, X.y - 10), dd - (dc - 215), 215f, z, METEOR_C, 261)
        val dk = dd - dc
        if (dk < 0) return
        val colH = (gnd - top - 10) * eout(win(dk, 0f, 160f)) * (1 - ein(win(dk, 420f, 700f)))
        val tp = gnd - colH; val cw = 34 + 16 * z
        if (colH > 2 && layer == L_FRONT) {
            val q = g.begin()
            q.moveTo(X.x - cw, gnd)
            q.cubicTo(X.x - cw * 0.5f, gnd - colH * 0.5f, X.x - cw * 0.9f + sin(now * 0.03f) * 6, tp + 30, X.x - cw * 0.4f, tp)
            q.quadTo(X.x, tp - 24, X.x + cw * 0.4f, tp)
            q.cubicTo(X.x + cw * 0.9f + sin(now * 0.033f) * 6, tp + 30, X.x + cw * 0.5f, gnd - colH * 0.5f, X.x + cw, gnd)
            q.close()
            g.fill(q, water(X.x - cw, X.x + cw), 0.9f)
            g.stroke(q, rgba(WHITE, 0.9f), 2f)
        }
        drops(X.x, tp + 10, dk - 300, 700f, 20 + 5 * ti, 300f, METEOR_C, 263, 4f, 3f)
        drops(X.x, gnd - 20, dk, 800f, 14 + 3 * ti, 420 + 120 * kz, WHITE, 265, 3f)
        expRing(X.x, gnd - 10, dk, 500f, 20f, 160 + 60 * kz, METEOR_C, 5f)
        flashStar(X.x, X.y - 10, dk, 360f, 16f, 90 + 70 * kz, WHITE, 0.18f)
        flash += (0.25f + 0.25f * kz) * (1 - win(dk, 0f, 180f))
    }

    /** Steam burst: the foe catches fire, then the wave slams into the flames and it vanishes in scalding steam. */
    fun steamBurst(dd: Float) {
        if (dd < 520) {
            if (dd < 420) gdisc(X.x, X.y, (45 + 50 * z) * (0.35f + 0.65f * eout(dd / 420)), Gr.FIRE, 1 - dd / 420)
            ring6(dd, X, 6 + 2 * ti, 30 + 30 * z, 8 + 4 * z, 270, 420f, 520f)
        }
        val p = win(dd, 80f, 680f); val dc = 80 + 600 * PC
        if (p > 0 && p < 1) waves(wx(p), wh(p, 100 + 100 * kz))
        val dk = dd - dc
        if (dk < 0) return
        val nP = 8 + 2 * ti
        for (q in 0 until nP) {
            val a = h(q + 271) * TAU1
            val ds2 = (30 + 60 * z) * eout(win(dk, 0f, 500f)) * (0.4f + 0.6f * h(q * 3 + 273))
            val rr = (24 + 22 * z) * (0.6f + 0.8f * eout(win(dk, 0f, 600f))) * (0.7f + 0.5f * h(q * 5 + 275))
            gdisc(X.x + cos(a) * ds2, X.y - 20 + sin(a) * ds2 * 0.7f - dk * 0.05f, rr, Gr.STEAM, 0.95f * (1 - win(dk, 380f, 680f)))
        }
        sparks(X.x, X.y - 20, dk, 500f, 10 + 2 * ti, 460f, WHITE, 277, -100f, 3f, -PI1 * 0.9f, -PI1 * 0.1f)
        expRing(X.x, X.y, dk, 420f, 20f, 130 + 60 * kz, WHITE, 5f)
        flash += 0.25f * (1 - win(dk, 0f, 160f))
    }

    /** Frozen wave: the wave freezes solid as it curls over the foe, cracks, and shatters down on it. */
    fun frozenWave(dd: Float) {
        val dfz = 269f; val p = min(win(dd, 0f, 640f), dfz / 640); val x = wx(p); val hh = wh(p, 120 + 110 * kz); val shT = 800f
        val b = gnd + 12
        chill = max(chill, 0.55f * win(dd, 200f, 430f) * (1 - win(dd, 900f, 1150f)))
        if (dd < shT) {
            if (dd < dfz) waves(x, hh)
            else {
                wave(x, hh, 0, 0.94f, false, iceFill = true)
                if (layer == L_FRONT) {
                    val c = g.begin()
                    c.moveTo(x + 20, b - hh * 0.5f); c.lineTo(x + 90, b - hh * 0.2f); c.lineTo(x + 140, b - hh * 0.45f)
                    c.moveTo(x + 90, b - hh * 0.2f); c.lineTo(x + 100, gnd + 72)
                    g.stroke(c, rgba(WHITE, 0.55f), 1.4f)
                }
                for (q in 0 until 4) { val c = crest(x, hh, 0.2f + q * 0.22f); twinkle(c.x, c.y + 4, 4 + 2 * sin(now * 0.02f + q), 0.9f, WHITE) }
            }
        }
        if (dd >= dfz) {
            flashStar(x + 140, b - hh * 0.55f, dd - dfz, 300f, 10f, 70 + 40 * kz, WHITE, 0.2f)
            val cr = win(dd, shT - 260, shT)
            if (cr > 0 && dd < shT) for (q in 0 until 3) jag(V(x + 10 + q * 40, b - hh * 0.5f), V(x + 60 + q * 50, gnd + 82), 6, 8f, 281 + q, WHITE, 2f, cl(cr * 3 - q))
        }
        val ds = dd - shT
        if (ds >= 0) {
            shards(x + 90, b - hh * 0.4f, ds, 340f, 16 + 4 * ti, 380 + 120 * kz, intArrayOf(0xFFE6F6FF.toInt(), 0xFF9FD8FF.toInt(), WHITE, MOON_C), 283, 7 + 2 * z)
            drops(X.x, X.y - 20, ds, 340f, 10, 300f, METEOR_C, 285, 3f)
            flashStar(X.x, X.y - 10, ds, 300f, 20f, 110 + 70 * kz, WHITE, 0.16f)
            flash += (0.3f + 0.2f * kz) * (1 - win(ds, 0f, 180f))
        }
    }

    /** Spring rain: the wave crashes over the foe, flows back across the field and springs up at Wren as rain. */
    fun springRain(dd: Float) {
        val p = win(dd, 0f, 640f); val dc = 640 * PC
        if (p > 0 && p < 1) waves(wx(p), wh(p, 100 + 100 * kz))
        val dk = dd - dc
        if (dk >= 0) {
            drops(X.x - 10, X.y - 20, dk, 800f, 12 + 3 * ti, 320f, METEOR_C, 291, 3.5f)
            expRing(X.x, X.y, dk, 420f, 20f, 110 + 50 * kz, CREAM, 4f)
        }
        val rp2 = win(dd, 520f, 760f)
        if (rp2 > 0 && rp2 < 1) swell(lerp(X.x - 40, W.x + 30, eio(rp2)), 70f, 50f, 38f, MOON_C, CREAM, 0.75f)
        val dh = dd - 760
        if (dh >= 0) {
            val fx = W.x + 40; val colH = (100 + 40 * kz) * eout(win(dh, 0f, 160f)) * (1 - ein(win(dh, 160f, 320f)))
            if (colH > 2 && layer == L_FRONT) {
                val q = g.begin()
                q.moveTo(fx - 14, gnd + 4); q.quadTo(fx - 20, gnd - colH * 0.6f, fx, gnd - colH); q.quadTo(fx + 20, gnd - colH * 0.6f, fx + 14, gnd + 4); q.close()
                g.fill(q, water(fx - 14, fx + 14), 0.9f)
                g.stroke(q, rgba(WHITE, 0.9f), 2f)
            }
            drops(fx, gnd - 60, dh, 360f, 12, 280f, NEBULA_C, 293, 3f, 2.6f)
            for (q in 0 until 8 + 2 * ti) {
                val ph = frac(dh / 420 + h(q + 295))
                drop(W.x + (h(q * 3 + 297) - 0.5f) * 120, lerp(max(150f, top + 20), W.y + 40, ph), 3f, MINT, bell(ph) * (1 - win(dh, 320f, 420f)))
            }
        }
    }

    /** Fireball: it comes down flaming and trailing smoke and explodes, leaving a burning crater. */
    fun fireball(dd: Float) {
        val sk = sky(X.x + 111, 10f); val t0 = V(X.x, X.y - 10)
        if (dd < 280) { val gg = win(dd, 0f, 240f); gdisc(sk.x, sk.y, (8 + 6 * z) * gg, Gr.FIRE, gg); twinkle(sk.x, sk.y, 6 + 8 * gg, gg, AMBER, 0.2f) }
        val pc = win(dd, 260f, 520f)
        if (dd >= 260 && pc < 1) {
            val pe = ein(pc); val hx = lerp(sk.x, t0.x, pe); val hy = lerp(sk.y, t0.y, pe)
            for (q in 4 downTo 1) { val bq = cl(pe - q * 0.07f); gdisc(lerp(sk.x, t0.x, bq), lerp(sk.y, t0.y, bq) - q * 3, (12 + 6 * z) * (0.6f + q * 0.25f), Gr.SMOKE, 0.6f - q * 0.1f) }
            streak(hx, hy, t0.x - sk.x, t0.y - sk.y, 90 + 110 * z, 14 + 8 * z, FLARE_C, 1f)
            gdisc(hx, hy, 18 + 10 * z, Gr.FIRE, 1f)
            disc(hx, hy, 7 + 3 * z, CREAM, 1f)
        }
        val dk = dd - 520
        if (dk < 0) return
        oval(X.x, gnd + 6, 90 * eout(win(dk, 0f, 200f)), 11f, 0xFF1A1220.toInt(), 0.7f * (1 - win(dk, 500f, 640f)))
        boom(dk, X.x, X.y - 6, 60 + 50 * z, FLARE_C)
        flashStar(t0.x, t0.y, dk, 400f, 16f, 100 + 90 * kz, CREAM, 0.16f)
        sparks(X.x, X.y, dk, 700f, 14 + 3 * ti, 420f, AMBER, 301, 400f)
        for (q in 0 until 4) flame(X.x - 60 + q * 40, gnd + 6, (24 + 16 * z) * eout(win(dk, 60f, 200f)) * (1 - win(dk, 520f, 640f)), 7f, q + 303, 1f)
        flash += (0.35f + 0.3f * kz) * (1 - win(dk, 0f, 220f))
    }

    /** Hailstorm: the meteor bursts overhead into hailstones that pelt the foe and freeze it where it stands. */
    fun hailstorm(dd: Float) {
        val sk = sky(X.x + 101, 18f); val bp = V(X.x, max(X.y - 170, top + 24))
        if (dd < 200) { val gg = win(dd, 0f, 180f); twinkle(sk.x, sk.y, 4 + 12 * gg, gg, WHITE, 0.18f) }
        meteor(sk, bp, dd - 120, 200f, z, COMET_C, 311)
        val dx3 = dd - 320
        if (dx3 < 0) return
        flashStar(bp.x, bp.y, dx3, 300f, 10f, 60 + 40 * kz, WHITE, 0.2f)
        expRing(bp.x, bp.y, dx3, 360f, 10f, 90f, COMET_C, 4f)
        chill = max(chill, 0.55f * win(dx3, 0f, 200f) * (1 - win(dd, 950f, 1150f)))
        val nH = 18 + 6 * ti; val fall = 260f
        for (q in 0 until nH) {
            val dq = dx3 - q * (420f / nH)
            if (dq < 0 || dq > fall + 160) continue
            val tx = X.x + (h(q + 313) - 0.5f) * 130; val ty = X.y - 40 + h(q * 3 + 315) * 80; val sx = bp.x + (h(q * 5 + 317) - 0.5f) * 60
            if (dq < fall) {
                val pq = ein(dq / fall); val hx = lerp(sx, tx, pq); val hy = lerp(bp.y, ty, pq)
                if (layer == L_FRONT) { val r = rockP(hx, hy, 3 + 2 * z, q.toFloat()); g.fill(r, 0xFFE6F6FF.toInt()); g.stroke(r, WHITE, 1f) }
                ln(hx, hy, hx - (tx - sx) * 0.08f, hy - (ty - bp.y) * 0.12f, COMET_C, 2f, 0.6f)
            } else sparks(tx, ty, dq - fall, 160f, 4, 160f, WHITE, 319 + q, 0f, 1.6f)
        }
        spikes(X.x, gnd + 2, dd - 640, 3 + 2 * ti, 40 + 40 * z, 140f, 321, 1 - win(dd, 950f, 1150f))
    }

    /** Wishing star: the meteor swoops low past Wren sprinkling healing stardust, then curves up into the foe. */
    fun wishingStar(dd: Float) {
        val a0 = V(left - 30, top + 40); val c0 = V(max(left + 10, W.x - 78), W.y + 68); val b0 = V(lerp(W.x, X.x, 0.36f), max(W.y - 92, top + 20))
        var hd: V? = null; var dir = V(0f, 0f)
        if (dd < 420) {
            val p1 = eio(win(dd, 0f, 420f)); val p = bz(a0, c0, b0, p1); val p2 = bz(a0, c0, b0, cl(p1 + 0.02f))
            hd = p; dir = V(p2.x - p.x + 0.001f, p2.y - p.y)
        } else if (dd < 600) {
            hd = lp(b0, V(X.x, X.y - 10), ein(win(dd, 420f, 600f))); dir = V(X.x - b0.x, X.y - 10 - b0.y)
        }
        hd?.let { streak(it.x, it.y, dir.x, dir.y, 70 + 70 * z, 7 + 5 * z, METEOR_C, 1f); disc(it.x, it.y, 8 + 5 * z, CREAM, 1f, NEBULA_C, 3f) }
        if (dd > 200 && dd < 800) for (q in 0 until 10 + 3 * ti) {
            val ph = frac((dd - 200) / 500 + h(q + 333))
            twinkle(W.x + (h(q * 3 + 335) - 0.5f) * 130, lerp(W.y - 100, W.y + 50, ph), 3f, bell(ph) * (1 - win(dd, 700f, 800f)), if (q % 2 == 1) NEBULA_C else STAR_C)
        }
        val dk = dd - 600
        if (dk >= 0) {
            flashStar(X.x, X.y - 10, dk, 420f, 16f, 90 + 80 * kz, WHITE, 0.18f)
            expRing(X.x, X.y - 10, dk, 460f, 16f, 110 + 60 * kz, METEOR_C, 5f)
            expRing(X.x, X.y - 10, dk - 60, 460f, 16f, 80 + 50 * kz, NEBULA_C, 4f)
            sparks(X.x, X.y - 10, dk, 600f, 12 + 3 * ti, 380f, MINT, 331, 300f)
            flash += (0.22f + 0.25f * kz) * (1 - win(dk, 0f, 180f))
        }
    }

    /** Frostfire: blue flames engulf the foe and the clash of heat and cold cracks it with a thermal shock. */
    fun frostfire(dd: Float) {
        chill = max(chill, 0.4f * win(dd, 0f, 200f) * (1 - win(dd, 900f, 1150f)))
        if (dd < 260) {
            val gg = eout(win(dd, 0f, 160f)) * (1 - win(dd, 200f, 260f))
            flame(X.x - 50, gnd, 40 * gg, 9f, 341, gg)
            flame(X.x - 30, gnd, 30 * gg, 7f, 343, gg)
            spikes(X.x + 45, gnd + 2, dd, 3, 40f, 50f, 345, 1 - win(dd, 200f, 260f))
        }
        val dk = dd - 200
        if (dk < 0) return
        if (dk < 460) gdisc(X.x, X.y, (50 + 60 * z) * (0.35f + 0.65f * eout(dk / 460)), Gr.FROST_FIRE, 1 - dk / 460)
        ring6(dk, X, 6 + 2 * ti, 36 + 36 * z, 8 + 4 * z, 349, 560f, 820f, PAL_FROST)
        val dc2 = dk - 320
        if (dc2 >= 0) {
            for (q in 0 until 4 + ti) {
                val a = h(q + 351) * TAU1
                jag(X, V(X.x + cos(a) * (60 + 40 * z), X.y + sin(a) * (70 + 40 * z)), 6, 8f, 353 + q, WHITE, 2.5f, 1 - win(dc2, 200f, 520f))
            }
            expRing(X.x, X.y, dc2, 420f, 20f, 140 + 60 * kz, 0xFF9FD8FF.toInt(), 5f)
            expRing(X.x, X.y, dc2 - 50, 420f, 20f, 110 + 50 * kz, FLARE_C, 4f)
            flashStar(X.x, X.y, dc2, 320f, 20f, 100 + 70 * kz, WHITE, 0.16f)
            shards(X.x, X.y, dc2, 420f, 8 + 2 * ti, 320f, intArrayOf(0xFF9FD8FF.toInt(), AMBER, WHITE), 355, 5f)
            flash += (0.3f + 0.2f * kz) * (1 - win(dc2, 0f, 180f))
        }
    }

    /** Phoenix: the flames on the foe rise into a firebird that flies back to Wren and bursts into healing embers. */
    fun phoenix(dd: Float) {
        if (dd < 460) {
            if (dd < 420) gdisc(X.x, X.y, (45 + 50 * z) * (0.35f + 0.65f * eout(dd / 420)), Gr.FIRE, 1 - dd / 420)
            ring6(dd, X, 5 + 2 * ti, 30 + 30 * z, 8 + 4 * z, 361, 360f, 460f)
        }
        val pr = win(dd, 260f, 460f); val pf = win(dd, 460f, 880f); val sc = 1 + 0.6f * z
        val b1 = V(X.x, max(X.y - 110, top + 30)); val bc = V(lerp(W.x, X.x, 0.52f), top - 10); val b2 = V(W.x, W.y - 50)
        if (dd >= 260 && dd < 880) {
            var p0 = V(X.x, lerp(X.y - 10, b1.y, eout(pr))); var rot = 0f
            if (dd >= 460) {
                p0 = bz(b1, bc, b2, eio(pf)); val p1 = bz(b1, bc, b2, eio(cl(pf + 0.02f)))
                rot = atan2(p1.y - p0.y, p1.x - p0.x + 0.001f) * 180 / PI1 + 90
                for (q in 1..5) { val pq = bz(b1, bc, b2, eio(cl(pf - q * 0.04f))); disc(pq.x + (h(q + 363) - 0.5f) * 10, pq.y, 4 - q * 0.5f, AMBER, 1 - q * 0.17f) }
            }
            gdisc(p0.x, p0.y, 30 * sc, Gr.FIRE, 0.5f)
            bird(p0.x, p0.y, sc * (0.4f + 0.6f * eout(pr)), sin(now * 0.03f), 1f, rot)
        }
        val dh = dd - 880
        if (dh >= 0) {
            flashStar(W.x, W.y - 50, dh, 360f, 14f, 80 + 50 * kz, CREAM, 0.2f)
            sparks(W.x, W.y - 50, dh, 600f, 12 + 2 * ti, 300f, AMBER, 365, 200f)
            motes(W.x, W.y + 20, dh, 900f, 12 + 2 * ti, 110f, 150f, MINT, 367)
            expRing(W.x, W.y - 30, dh, 460f, 20f, 110f, AMBER, 5f)
        }
    }

    /** Frost bloom: a dewdrop freezes over the foe, unfolds into a giant snowflake and bursts; its glitter heals Wren. */
    fun frostBloom(dd: Float) {
        val p = V(X.x, X.y - 40); val gg = eout(win(dd, 0f, 200f)); val fz = win(dd, 160f, 300f)
        if (dd < 320 && layer == L_FRONT) {
            val op = gg * (1 - win(dd, 280f, 320f))
            if (op > 0.01f) {
                val r = max(0.5f, (8 + 3 * z) * gg); val d = dropP(p.x, p.y, r)
                if (fz > 0) g.fill(d, ice(p.x - r, p.y - r * 1.45f, p.x + r, p.y + r), op) else g.fill(d, rgba(NEBULA_C, op))
                g.stroke(d, rgba(WHITE, op), 1.5f)
            }
        }
        val fr = eout(win(dd, 260f, 640f)); val fo = 1 - win(dd, 700f, 760f)
        if (dd >= 260 && fo > 0) {
            val r = (50 + 40 * z) * fr
            gdisc(p.x, p.y, r * 1.2f, Gr.MOON_GLOW, 0.5f * fo)
            flake(p.x, p.y, r, dd * 0.0015f, fo, WHITE, 4f)
            flake(p.x, p.y, r * 0.92f, dd * 0.0015f, fo, COMET_C, 2f)
            for (q in 0 until 6) { val a = dd * 0.0015f + q * PI1 / 3; twinkle(p.x + cos(a) * r, p.y + sin(a) * r, 5 + 3 * sin(now * 0.03f + q), fo, WHITE) }
        }
        chill = max(chill, 0.5f * win(dd, 300f, 500f) * (1 - win(dd, 900f, 1150f)))
        spikes(X.x, gnd + 2, dd - 450, 3 + 2 * ti, 40 + 40 * z, 140f, 373, 1 - win(dd, 900f, 1150f))
        val dk = dd - 700
        if (dk >= 0) {
            flashStar(p.x, p.y, dk, 320f, 20f, 110 + 70 * kz, WHITE, 0.16f)
            shards(p.x, p.y, dk, 380f, 10 + 2 * ti, 300f, intArrayOf(WHITE, COMET_C), 371, 4f, 120f)
            flash += 0.25f * (1 - win(dk, 0f, 160f))
            val pf = win(dk, 60f, 340f)
            if (pf > 0 && pf < 1) for (q in 0 until 5) { val p0 = toWren(p, mid(0.52f, 40f + q * 18), cl(pf - q * 0.05f)); flake(p0.x, p0.y, 7f, now * 0.004f + q, 1 - q * 0.12f, WHITE, 2f) }
        }
        flashStar(W.x, W.y - 40, dd - 1040, 320f, 10f, 60f, WHITE, 0.22f)
    }

    /** Seven skies: an aurora, the seven signs circle the foe and fire in turn, then fuse into one prismatic star. */
    fun seven(d: Float, ids: List<StarKind>) {
        val dn = d - 2700; val br = if (dn >= 0) 1 - win(dn, 0f, 1200f) else 0f
        val ao = cl(d / 600) * (1 - win(d, 3500f, 4300f)); val p = V(X.x, X.y - 20)
        if (layer == L_BACK && ao > 0.01f) for (q in 0 until 3) {
            val y0 = top + 40 + q * 34; val amp = 14f + q * 6; val ph = now * 0.0012f + q * 1.7f
            val band = g.begin()
            var xx = left - 24
            band.moveTo(xx, y0)
            while (xx <= right + 24) { band.lineTo(xx, y0 + sin(ph + xx * 0.012f) * amp); xx += 40 }
            while (xx >= left - 24) { xx -= 40; band.lineTo(xx, y0 + 26 + q * 6 + sin(ph * 1.3f + xx * 0.01f) * amp) }
            band.close()
            g.fill(band, g.linear(left, 0f, right, 0f, 0f to RB[0], 0.17f to RB[1], 0.33f to RB[2], 0.5f to RB[3], 0.67f to RB[4], 0.83f to RB[5], 1f to RB[6]), (0.32f - q * 0.06f) * ao * (1 + 0.8f * br))
        }
        val conv = eio(win(d, 2200f, 2700f)); val r0 = 100 + 10 * kz
        // The ring flattens when there's little sky over the foe, so the signs stay under the health bars.
        val ry = min(0.85f, (p.y - top - 16) / r0).coerceAtLeast(0.4f)
        ids.forEachIndexed { q, id ->
            val ap = eout(win(d, 100f + q * 80, 380f + q * 80)); val a = -PI1 / 2 + q * TAU1 / 7 + d * 0.0009f + conv * 3
            val r = r0 * (1 - conv) * (0.6f + 0.4f * ap); val df = d - (700 + q * 200)
            val fl = if (df >= 0 && df < 200) 1 + 0.6f * (1 - df / 200) else 1f
            val gx = p.x + cos(a) * r; val gy = p.y + sin(a) * r * ry
            if (d < 2700) stamp(id, gx, gy, (1.15f + 0.2f * kz) * ap * fl, ap, 0f)
            mini(id, df, gx, gy)
        }
        val sf = win(d, 2450f, 2700f)
        if (sf > 0 && d < 2700 && layer == L_FRONT) {
            val r = (30 + 30 * z) * eout(sf); val rot = d * 0.004f
            val s = g.begin()
            for (q in 0 until 14) { val a = rot - PI1 / 2 + q * PI1 / 7; val rr = if (q % 2 == 1) r * 0.42f else r; val x = p.x + cos(a) * rr; val y = p.y + sin(a) * rr; if (q == 0) s.moveTo(x, y) else s.lineTo(x, y) }
            s.close()
            g.fill(s, g.linear(p.x - r, p.y - r, p.x + r, p.y + r, 0f to RB[0], 0.17f to RB[1], 0.33f to RB[2], 0.5f to RB[3], 0.67f to RB[4], 0.83f to RB[5], 1f to RB[6]), sf)
            g.stroke(s, rgba(WHITE, sf), 2f)
        }
        if (dn >= 0) {
            flash += 0.95f * (1 - win(dn, 80f, 600f))
            for (q in 0 until 7) {
                expRing(p.x, p.y, dn - q * 40, 700f, 20f, 180 + 120 * kz + q * 14, RB[q], 6f)
                rays(p.x, p.y, dn, 800f, 3, 30f, 260 + 200 * kz, RB[q], 5f, q * TAU1 / 21, 401 + q)
                sparks(p.x, p.y, dn, 900f, 4 + ti, 480f, RB[q], 411 + q * 7, 300f)
            }
            flashStar(p.x, p.y, dn, 700f, 30f, 200 + 140 * kz, WHITE, 0.12f)
        }
    }

    /** Each sign's small effect as it fires during Seven skies. */
    fun mini(id: StarKind, df: Float, gx: Float, gy: Float) {
        if (df < 0 || df > 700) return
        flashStar(gx, gy, df, 260f, 8f, 40 + 20 * kz, WHITE, 0.22f)
        when (id) {
            StarKind.AURORA -> Unit
            STAR -> { rays(X.x, X.y - 10, df, 400f, 10, 20f, 120f, STAR_C, 3f, 0f, 421); gdisc(X.x, X.y - 10, 30 * eout(win(df, 0f, 120f)), Gr.BALL, 1 - win(df, 200f, 500f)) }
            HALO -> { val p = win(df, 0f, 360f); if (p < 1) { val p0 = toWren(V(gx, gy), mid(0.54f, 40f), p); crescent(p0.x, p0.y, 12f, p * 540, WHITE, 1f, HALO_C) } }
            MOON -> { drops(X.x, X.y - 20, df, 600f, 12, 300f, METEOR_C, 431, 3.5f); expRing(X.x, X.y, df, 360f, 16f, 100f, MOON_C, 5f) }
            METEOR -> { meteor(sky(X.x + 101, 10f), V(X.x, X.y - 10), df, 160f, 0.6f, METEOR_C, 441); flashStar(X.x, X.y - 10, df - 160, 300f, 10f, 70f, METEOR_C, 0.2f) }
            FLARE -> if (df < 400) gdisc(X.x, X.y, 70 * (0.35f + 0.65f * eout(df / 400)), Gr.FIRE, 1 - df / 400)
            COMET -> spikes(X.x, gnd + 2, df, 5, 60f, 150f, 451, 1 - win(df, 400f, 700f))
            NEBULA -> { val p = win(df, 0f, 400f); if (p < 1) { val p0 = toWren(V(gx, gy), mid(0.52f, 30f), p); drop(p0.x, p0.y, 7f, NEBULA_C, 1f) } }
        }
    }
}

/** How dark the scene goes behind a beat at [d] ms into it. */
private fun dimOf(b: StarBeats.Beat, d: Float): Float = when (b.kind) {
    StarBeats.Kind.SEVEN -> 0.35f * cl(d / 600) * (1 - win(d, 3500f, 4300f))
    StarBeats.Kind.PAIR -> {
        val dd = d - StarBeats.COLLIDE_MS
        when (b.ids[0] to b.ids[1]) {
            STAR to HALO -> 0.5f * eio(win(dd, 50f, 480f)) * (1 - win(dd, 900f, 1150f))
            HALO to FLARE -> 0.3f * cl(dd / 300) * (1 - win(dd, 980f, 1160f))
            HALO to NEBULA -> 0.6f * cl(dd / 300) * (1 - win(dd, 950f, 1150f))
            else -> 0f
        }
    }
    StarBeats.Kind.SINGLE -> 0f
}

/**
 * Draws the star beats of [e] at [t] ms. [behind] is the pass under the combatants (the dimmed sky and anything on
 * the ground or behind the foe), drawn by the stage with its own origin at [origin]; the other pass draws over them.
 */
internal fun DrawScope.drawStarBeats(e: StrikeEvent, t: Float, anchors: FxAnchors, behind: Boolean, origin: Offset = Offset.Zero) {
    val beats = StarBeats.beats(e)
    if (beats.isEmpty() || anchors.enemySize <= 0f) return
    val live = beats.filter { it.kind != StarBeats.Kind.SINGLE && t >= it.t0 && t <= it.t0 + it.dur + StarBeats.TAIL_MS }
    val banner = if (behind) null else beats.lastOrNull { t >= it.t0 && t < it.t0 + it.dur * 0.9f }
    if (live.isEmpty() && banner == null) return
    val scene = anchors.scene.takeIf { it.width > 0f && it.height > 0f } ?: Rect(Offset.Zero, size)
    val foe = anchors.enemy
    val k = anchors.enemySize.coerceAtLeast(80.dp.toPx()) / 156f
    fun ux(px: Float) = OX + (px - foe.x) / k
    fun uy(py: Float) = OY + (py - foe.y) / k
    drawIntoCanvas { c ->
        val g = BEAT_GFX.on(c.nativeCanvas)
        g.save()
        g.translate(-origin.x, -origin.y)
        g.canvas.clipRect(scene.left, scene.top, scene.right, scene.bottom)
        if (live.isNotEmpty()) {
            // The sky starts under the names and health bars along the top of the stage.
            val skyTop = max(scene.top, anchors.stageTop + 72.dp.toPx())
            val sky = Sky(g, t, e.tier, V(ux(anchors.hero.x), uy(anchors.hero.y)), OY + 78f, uy(skyTop), ux(scene.right), ux(scene.left))
            if (behind) {
                val dim = live.maxOf { dimOf(it, t - it.t0) }
                if (dim > 0.005f) g.rect(scene.left, scene.top, scene.width, scene.height, rgba(0xFF05081A.toInt(), dim))
            }
            g.save(); g.translate(foe.x, foe.y); g.scale(k); g.translate(-OX, -OY)
            val layers = if (behind) intArrayOf(L_BACK) else intArrayOf(L_LINES, L_RINGS, L_FRONT)
            for (layer in layers) {
                sky.layer = layer; sky.flash = 0f; sky.chill = 0f
                live.forEach { sky.beat(it, t - it.t0) }
            }
            g.restore()
            if (!behind) {
                if (sky.chill > 0.005f) {
                    val cx = scene.center.x; val cy = scene.center.y; val rw = scene.width * 0.75f
                    g.save(); g.translate(cx, cy); g.scale(1f, scene.height / scene.width)
                    val vig = g.radial(0f, 0f, rw, 0f to rgba(COMET_C, 0f), 0.55f to rgba(COMET_C, 0f), 1f to rgba(0xFFDDF3FF.toInt(), 0.85f))
                    g.fill(g.circle(0f, 0f, rw * 1.5f), vig, cl(sky.chill))
                    g.restore()
                }
                if (sky.flash > 0.005f) g.rect(scene.left, scene.top, scene.width, scene.height, rgba(WHITE, min(0.85f, sky.flash)))
            }
        }
        if (banner != null && (beats.size > 1 || banner.kind != StarBeats.Kind.SINGLE)) drawBanner(g, beats, banner, t, scene)
        g.restore()
    }
}

/** The beat's name in a pill along the bottom of the scene: its stars' signs, "Fusion" (and the chain), the name. */
private fun DrawScope.drawBanner(g: Gfx, beats: List<StarBeats.Beat>, b: StarBeats.Beat, t: Float, scene: Rect) {
    val d = t - b.t0
    val op = cl(d / 120) * (1 - win(d, b.dur * 0.72f, b.dur * 0.9f))
    if (op <= 0.01f) return
    val s = 1 + 0.25f * (1 - eout(cl(d / 200)))
    val color = if (b.kind == StarBeats.Kind.SEVEN) CREAM else starC(b.ids[0])
    val sub = (when (b.kind) { StarBeats.Kind.SEVEN -> "All seven stars"; StarBeats.Kind.PAIR -> "Fusion"; StarBeats.Kind.SINGLE -> "Star" }) +
        (if (beats.size > 1) " · chain ${beats.indexOf(b) + 1} of ${beats.size}" else "")
    val titleSize = 22.sp.toPx(); val subSize = 10.5f.sp.toPx()
    val face = WrenFonts.heading
    val tw = max(g.measure(b.name, titleSize, face, 700), g.measure(sub.uppercase(), subSize, WrenFonts.body ?: face, 800))
    val icon = 24.dp.toPx(); val gap = 3.dp.toPx()
    val icons = if (b.kind == StarBeats.Kind.SEVEN) b.ids.size else b.ids.size
    val iconsW = icons * icon + (icons - 1) * gap
    val padL = 8.dp.toPx(); val padR = 16.dp.toPx(); val mid = 10.dp.toPx()
    val w = padL + iconsW + mid + tw + padR; val hgt = 46.dp.toPx()
    val cx = scene.center.x; val cy = scene.bottom - hgt / 2 - 14.dp.toPx()
    g.save()
    g.alpha = op
    g.translate(cx, cy); g.scale(s)
    val x0 = -w / 2; val y0 = -hgt / 2
    g.fill(g.rrect(x0 - 4.dp.toPx(), y0 - 4.dp.toPx(), w + 8.dp.toPx(), hgt + 8.dp.toPx(), hgt / 2 + 4.dp.toPx()), rgba(color, 0.18f))
    val pill = g.rrect(x0, y0, w, hgt, hgt / 2)
    g.fill(pill, rgba(NIGHT, 0.85f))
    g.stroke(g.rrect(x0, y0, w, hgt, hgt / 2), color, 1.5f.dp.toPx())
    var ix = x0 + padL + icon / 2
    b.ids.forEach { id ->
        g.fill(g.circle(ix, 0f, icon / 2), starC(id))
        g.stroke(g.circle(ix, 0f, icon / 2), INK, 1.5f.dp.toPx())
        val (path, filled) = starGlyph(id)
        val gs = 15.dp.toPx() / 16f
        g.save(); g.translate(ix - 7.5f.dp.toPx(), -7.5f.dp.toPx()); g.scale(gs)
        val gp = SvgPaths.of(path)
        if (filled) g.fill(gp, INK)
        if (!filled || id == STAR || id == METEOR) g.stroke(gp, INK, 1.8f)
        g.restore()
        ix += icon + gap
    }
    val tx = x0 + padL + iconsW + mid
    g.text(sub.uppercase(), tx, -9.dp.toPx(), subSize, 0xFFB9BEDF.toInt(), WrenFonts.body ?: face, 800, align = Paint.Align.LEFT)
    g.text(b.name, tx, 8.dp.toPx(), titleSize, CREAM, face, 700, align = Paint.Align.LEFT)
    g.restore()
}
