package com.starwright.game.ui.art.wren

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * What a cast does to the stage around Wren: shake, white flashes, a darkened sky, and the foe reeling, squashing,
 * charring or being cut in two. The choreographies are ported from the attack board on the design canvas, which is
 * drawn on a 640 × 400 stage; [Board] maps its coordinates into Wren's units.
 */

/** Attack-board pixels to Wren's units: the board's Wren is about 142 px tall, the rig's 103 units. */
internal const val PX = 0.725f

/** How much harder the foe reels at each hit than on the attack board, so a hit reads on a phone. */
private const val REEL_K = 1.4f

/** The attack board's quadratic eases (the rig's own [Ease] curves are cubic). */
internal object Q {
    fun io(p: Float): Float { val x = clamp(p, 0f, 1f); return if (x < 0.5f) 2 * x * x else 1 - (-2 * x + 2).pow(2) / 2 }
    fun i(p: Float): Float { val x = clamp(p, 0f, 1f); return x * x }
    fun o(p: Float): Float { val x = clamp(p, 0f, 1f); return 1 - (1 - x) * (1 - x) }
    fun i3(p: Float): Float { val x = clamp(p, 0f, 1f); return x * x * x }
}

internal fun frac(x: Float) = x - floor(x)

/** How far the stage reaches above Wren's feet (her units), as the rig last drew it. */
internal var stageHead = 999f

/**
 * An attack-board height in Wren's units. Up to just over her head it is as drawn; above that the board's sky is
 * squeezed to fit under the health bars along the stage's top (the board has more sky than a phone's stage).
 */
internal fun boardY(my: Float): Float {
    val head = (324f - 170f) * PX
    if (my >= 170f) return (my - 324f) * PX
    val k = clamp((stageHead - 75f - head) / ((170f - 50f) * PX), 0.35f, 1f)
    return -head - (170f - my) * PX * k
}

/**
 * The stage effects of the casts playing this frame. Choreographies write it while they draw their front layer, in
 * attack-board pixels for shake, reel and cut; the rig then works out the foe's reel and flash from the hits, and the
 * battle stage applies the lot (in Wren's units, through [shakeX], [shakeY], [foeDx]).
 */
class StageFx {
    /** Shake amplitude (board px; capped at 16). */
    var shake = 0f
    /** White over the whole stage, Wren and foe included. */
    var flash = 0f
    /** Night over the backdrop (under Wren and the foe). */
    var dim = 0f
    /** Night over the sky only, so the stars show. */
    var veil = 0f
    /** The foe's height, anchored at its feet (it widens to keep its bulk). */
    var squash = 1f
    /** The foe scorched dark. */
    var char = 0f
    /** The foe cut along a diagonal: its halves this far apart (board px). */
    var cut = 0f
    var foeAlpha = 1f
    /** Galaxy pulls the foe in: moved by ([foeX], [foeY]) units, stretched by [stretchA] along [stretchAng] (radians) and [stretchE] across it, and twisted. */
    var foeX = 0f; var foeY = 0f; var stretchAng = 0f; var stretchA = 1f; var stretchE = 1f; var twist = 0f
    /** How far (board px) and how long (ms) the foe reels from each hit. */
    var amp = 7f; var decay = 150f
    var tier = 0; var color = WC.goldPale
    internal var nHits = 0
    internal val hits = FloatArray(48)

    // Worked out by the rig once the casts have drawn.
    /** The foe's reel (units). */
    var foeDx = 0f
    /** A white flash on the foe as each hit lands. */
    var foeFlash = 0f
    var shakeX = 0f; var shakeY = 0f

    /** A hit lands at [at] ms of the cast now at [t]. */
    fun hit(t: Float, at: Float) { if (nHits < hits.size) hits[nHits++] = t - at }

    fun reset() {
        shake = 0f; flash = 0f; dim = 0f; veil = 0f; squash = 1f; char = 0f; cut = 0f; foeAlpha = 1f
        foeX = 0f; foeY = 0f; stretchAng = 0f; stretchA = 1f; stretchE = 1f; twist = 0f
        amp = 7f; decay = 150f; tier = 0; color = WC.goldPale; nHits = 0; foeDx = 0f; foeFlash = 0f; shakeX = 0f; shakeY = 0f
    }

    fun set(o: StageFx) {
        shake = o.shake; flash = o.flash; dim = o.dim; veil = o.veil; squash = o.squash; char = o.char; cut = o.cut; foeAlpha = o.foeAlpha
        foeX = o.foeX; foeY = o.foeY; stretchAng = o.stretchAng; stretchA = o.stretchA; stretchE = o.stretchE; twist = o.twist
        amp = o.amp; decay = o.decay; tier = o.tier; color = o.color; nHits = 0; foeDx = o.foeDx; foeFlash = o.foeFlash; shakeX = o.shakeX; shakeY = o.shakeY
    }

    /** Whether the foe is drawn any differently this frame. */
    val foeChanged get() = foeDx != 0f || squash != 1f || char > 0.005f || cut > 0.05f || foeAlpha < 0.999f || stretchA != 1f || stretchE != 1f || foeX != 0f || foeY != 0f || twist != 0f

    /** The foe's reel, its flash and the shake, from the hits so far; [t] is the stage clock for the shake's wobble. */
    internal fun settle(tA: Float) {
        var latest = Float.MAX_VALUE
        for (k in 0 until nHits) {
            val d = hits[k]
            if (d < 0) continue
            if (d < latest) latest = d
            if (d < 200) foeFlash = max(foeFlash, 1 - d / 200)
            shake += (2f + tier) * exp(-d / 110f)
        }
        if (latest < decay * 4) foeDx = sin(latest * 0.06f) * amp * REEL_K * PX * exp(-latest / decay)
        val a = min(16f, shake) * PX
        if (a > 0.04f) {
            shakeX = a * (sin(tA * 0.11f) + 0.5f * sin(tA * 0.37f)) / 1.5f
            shakeY = a * (cos(tA * 0.13f) + 0.5f * sin(tA * 0.29f)) / 1.5f
        }
    }
}

/** The attack board's stage in Wren's units: heights as drawn, widths squeezed so its foe lands on this one. */
internal class Board(env: Env) {
    val foe = foeAt(env)
    val sx = max(0.3f, foe.x / ((509f - 118.5f) * PX))
    fun x(mx: Float) = (mx - 118.5f) * PX * sx
    fun y(my: Float) = boardY(my)
    /** A height as the board draws it, never squeezed: for bodies meant to hang past the stage's top. */
    fun sky(my: Float) = (my - 324f) * PX
    fun p(mx: Float, my: Float) = V(x(mx), y(my))
}

/** One hit's mark on the foe: a ring in the tier's color, a white star and a spray of sparks. */
internal fun Gfx.hitMark(at: V, d: Float, col: Int, tier: Int, seed: Int) {
    if (d < 0 || d >= 420) return
    val u = d / 340
    if (u < 1) stroke(circle(at.x, at.y, PX * (10 + (46 + 8 * tier) * Q.o(u))), rgba(col, 1 - u), PX * (4.5f * (1 - u) + 1))
    val w = d / 220
    if (w < 1) {
        glow(at.x, at.y, PX * (30 + 10 * tier), WC.white, 0.7f * (1 - w))
        fill(star4(at.x, at.y, PX * (12 + (22 + 5 * tier) * Q.o(w)), PX * (3 + 2 * (1 - w)), 0.4f * seed), rgba(WC.white, 1 - w))
    }
    burst(at.x, at.y, d / 420, 6 + tier, PX * (54 + 10 * tier), col, 400 + seed)
}

/** An expanding stroked ring, as the board draws its shockwaves. */
internal fun Gfx.wave(x: Float, y: Float, d: Float, dur: Float, r0: Float, r1: Float, col: Int, sw: Float) {
    if (d < 0 || d >= dur) return
    val q = d / dur
    stroke(circle(x, y, lerp(r0, r1, Q.o(q))), rgba(col, 1 - q), sw)
}

private val FIRE = intArrayOf(0xFFFFF4D6.toInt(), 0xFFFFC46B.toInt(), rgba(0xFFFF7A45.toInt(), 0.8f), rgba(0xFFFF6B3C.toInt(), 0f))
private val SMOKE = intArrayOf(rgba(0xFF6D6A85.toInt(), 0.85f), rgba(0xFF4A4663.toInt(), 0.5f), rgba(0xFF3A3650.toInt(), 0f))

internal fun Gfx.fireBall(x: Float, y: Float, r: Float, a: Float) {
    if (a <= 0.01f || r <= 0.1f) return
    save(); alpha *= a
    fill(circle(x, y, r), radial(x, y, r, 0f to FIRE[0], 0.4f to FIRE[1], 0.75f to FIRE[2], 1f to FIRE[3]))
    restore()
}

internal fun Gfx.smoke(x: Float, y: Float, r: Float, a: Float) {
    if (a <= 0.01f || r <= 0.1f) return
    save(); alpha *= a
    fill(circle(x, y, r), radial(x, y, r, 0f to SMOKE[0], 0.7f to SMOKE[1], 1f to SMOKE[2]))
    restore()
}

/** A tumbling rock of size [z] (units). */
internal fun Gfx.rock(x: Float, y: Float, z: Float, a: Float, col: Int, op: Float) {
    if (op <= 0.01f) return
    val c = cos(a); val s = sin(a)
    val p = begin()
    val pts = floatArrayOf(-1f, -0.6f, 0.8f, -1f, 1f, 0.5f, -0.6f, 1f)
    for (k in 0 until 4) {
        val qx = pts[k * 2]; val qy = pts[k * 2 + 1]
        val px = x + (qx * c - qy * s) * z; val py = y + (qx * s + qy * c) * z
        if (k == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    p.close()
    fill(p, rgba(col, op))
}

/** A rock thrown up at [t0] from board point ([x0], [y0]) at ([vx], [vy]) board px/s, falling under gravity. */
internal fun Gfx.debris(b: Board, e: Float, t0: Float, x0: Float, y0: Float, vx: Float, vy: Float, z: Float, seed: Int) {
    val tau = (e - t0) / 1000
    if (tau < 0 || tau > 1.8f) return
    val x = x0 + vx * tau; val y = y0 - vy * tau + 480 * tau * tau
    if (y > 430) return
    rock(b.x(x), b.y(y), z * PX, tau * (6 + seed % 5), if (seed % 2 != 0) 0xFF2A2547.toInt() else 0xFF4A3F6B.toInt(), 1f)
}

/** An explosion at board point ([x], [y]): a fireball, a ring, rocks thrown out and smoke; it shakes the stage. */
internal fun Gfx.boom(b: Board, fx: StageFx?, e: Float, t0: Float, x: Float, y: Float, size: Float, col: Int) {
    val d = e - t0
    if (d < 0 || d > 1100) return
    val cx = b.x(x); val cy = b.y(y)
    if (d > 120) { val q = (d - 120) / 980; smoke(cx + (hash(t0, 1) - 0.5f) * 10 * PX, cy - size * PX * (0.3f + q * 0.7f), size * PX * (0.45f + 0.6f * q), 0.75f * (1 - q)) }
    if (d < 420) fireBall(cx, cy, size * PX * (0.35f + 0.85f * Q.o(d / 420)), 1 - d / 420)
    if (d < 460) stroke(circle(cx, cy, size * PX * (0.3f + 1.7f * Q.o(d / 460))), rgba(col, 1 - d / 460), 3 * PX)
    for (k in 0 until 5) debris(b, e, t0, x, y, (hash(t0 + k, 2) - 0.5f) * 360, 160 + hash(t0 * 2 + k, 3) * 200, 3f + k % 3, k + t0.toInt())
    fx?.let { it.shake += size / 6 * exp(-d / 160) }
}

/** A filled star with [n] points, as the board draws its flashes: points out to [r], waist [k] of it. */
internal fun Gfx.starFlash(x: Float, y: Float, r: Float, k: Float, col: Int, a: Float, sy: Float = 1f) {
    if (a <= 0.01f || r <= 0.1f) return
    val p = begin()
    val pts = floatArrayOf(0f, -r, r * k, -r * k, r, 0f, r * k, r * k, 0f, r, -r * k, r * k, -r, 0f, -r * k, -r * k)
    for (q in 0 until 8) { val px = x + pts[q * 2]; val py = y + pts[q * 2 + 1] * sy; if (q == 0) p.moveTo(px, py) else p.lineTo(px, py) }
    p.close()
    fill(p, rgba(col, a))
}
