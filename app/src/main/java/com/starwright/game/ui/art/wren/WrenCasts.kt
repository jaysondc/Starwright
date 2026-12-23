package com.starwright.game.ui.art.wren

import android.graphics.Path
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * The tiers' own choreographies and two of the alternates (Volley, Meteor shower), ported from the attack board's
 * motion: its timings, spin rates, formations and hits, fitted to the battle stage (heights as drawn; widths squeezed
 * between Wren and the foe, see [Board]). Each writes what it does to the stage into [Env.fx] in its front pass.
 */

/** A cast's phase marks at time [e], named as the attack board names them. */
internal class Ph(c: CastShape, val e: Float) {
    val GT = c.ph[0]; val CT = c.ph[1]; val RT = c.ph[2]; val IT = c.ph[3]
    val rs = GT + CT
    val re = rs + RT
    val end = re + IT
    val cp = clamp((e - GT) / CT, 0f, 1f)
    val rp = clamp((e - rs) / RT, 0f, 1f)
}

/** A board point near Wren, not squeezed: a formation over her keeps its shape. */
internal fun near(mx: Float, my: Float) = V((mx - 118.5f) * PX, boardY(my))

/** Where letter [i] of [n] is as it rises off the board to [to]: x, y, scale and spin (radians). */
internal fun rise(i: Int, n: Int, GT: Float, e: Float, to: V): FloatArray {
    val gs = min(60f, GT / (2 * n))
    val q = Q.o((e - i * gs) / max(1f, GT - (n - 1) * gs))
    val bx = (i - (n - 1) / 2f) * 15f + 40f; val by = 80f
    return floatArrayOf(lerp(bx, to.x, q), lerp(by, to.y, q), 0.7f + 0.3f * q, (1 - q) * (if (i % 2 == 1) 0.52f else -0.52f))
}

/** Gaps between staggered releases: at most [step] ms, and short enough that every flight still takes half the release. */
internal fun stagger(RT: Float, n: Int, step: Float) = if (n <= 1) 0f else min(step, RT * 0.5f / (n - 1))

private fun lp(a: V, b: V, p: Float) = V(lerp(a.x, b.x, p), lerp(a.y, b.y, p))
private fun bz(a: V, c: V, b: V, p: Float): V { val u = 1 - p; return V(u * u * a.x + 2 * u * p * c.x + p * p * b.x, u * u * a.y + 2 * u * p * c.y + p * p * b.y) }
private const val DEG = PIf / 180
private const val CREAM = 0xFFFFF4D6.toInt()
private const val EMBER = 0xFFFF9A5C.toInt()
private const val PIT = 0xFF140C22.toInt()

/** A word with a Z crackles with lightning where it lands. */
internal fun Gfx.zapIfZ(env: Env, word: String, d: Float) {
    if (d >= 0 && 'Z' in word) zap(foeAt(env), d / 450, (env.tA / 60).toInt())
}

// ---- Plain -------------------------------------------------------------------------------------------------------

/** Flick: the letters line up over Wren's head and she flicks them at the foe one after another,
 * the one nearest the foe first, each spinning in. */
internal fun Gfx.flick(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val P = Ph(c, t); val n = word.length; val col = TIERS[c.tierIdx].color
    val E = foeAt(env)
    val ST = stagger(P.RT, n, 90f); val fl = P.RT - (n - 1) * ST
    // A row over her head that stays short of the foe: long words start further back and close up.
    val xb = E.x - 46; val span = (n - 1) * 30 * PX
    val xa = clamp(xb - span, -26f, near(205f, 0f).x)
    val step = if (n > 1) min(30 * PX, (xb - xa) / (n - 1)) else 0f
    val s0 = min(step / 23f, 1f)
    fun F(i: Int, tt: Float) = V(xa + i * step - 12 * PX * Q.io((tt - P.GT) / P.CT), near(0f, 150f).y + sin(tt * 0.008f + i) * 3 * PX)
    for (i in 0 until n) {
        val rs = P.rs + (n - 1 - i) * ST
        if (t < rs) {
            val g = rise(i, n, P.GT, t, F(i, t))
            tile(g[0], g[1], face(word, i), g[2] * s0, g[3], 1f, col, 0.1f + 0.5f * P.cp)
        } else {
            val p = clamp((t - rs) / fl, 0f, 1f)
            val at = lp(F(i, rs), E, Q.i(p))
            if (p < 1) tile(at.x, at.y, face(word, i), s0, p * 300 * DEG, 1f, col, 0.6f)
        }
        env.fx.hit(t, rs + fl)
    }
    zapIfZ(env, word, t - P.re)
}

// ---- Bright ------------------------------------------------------------------------------------------------------

/** Orbit: the letters circle Wren faster and faster, then the whole ring flies at the foe, shrinking as it spins. */
internal fun Gfx.orbit(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val P = Ph(c, t); val n = word.length; val col = TIERS[c.tierIdx].color
    val E = foeAt(env); val Cw = near(118f, 231f)
    var C = Cw; var sc = 1f
    if (t >= P.rs) { C = lp(Cw, E, Q.i(P.rp)); sc = 1 - P.rp }
    val rx = 96 * PX * clamp(0.6f + 0.06f * n, 0.8f, 1.1f); val ry = 70 * PX * clamp(0.6f + 0.06f * n, 0.8f, 1.1f)
    val x0 = max(0f, t - P.GT)
    for (i in 0 until n) {
        val a = i * TAU / n + 0.003f * t + 0.000008f * x0 * x0
        val F = V(C.x + cos(a) * rx * sc, C.y + sin(a) * ry * sc)
        if (t < P.GT) { val g = rise(i, n, P.GT, t, F); tile(g[0], g[1], face(word, i), g[2], g[3], 1f, col, 0.2f) }
        else if (t < P.re) tile(F.x, F.y, face(word, i), 1 - 0.25f * P.rp, 0f, 1f, col, 0.15f + 0.45f * P.cp)
    }
    // The ring's blur once it's spinning fast.
    if (t > P.GT && t < P.re) stroke(ellipse(C.x, C.y, rx * sc, ry * sc), rgba(col, 0.12f + 0.3f * P.cp), (2 + 3 * P.cp) * PX)
    env.fx.hit(t, P.re)
    zapIfZ(env, word, t - P.re)
}

/** Volley: the letters fan out in an arch over Wren and lob at the foe one by one, the one nearest
 * the foe first, spinning both ways. */
internal fun Gfx.volley(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val P = Ph(c, t); val n = word.length; val col = TIERS[c.tierIdx].color
    val E = foeAt(env); val O = near(150f, 240f)
    val ST = stagger(P.RT, n, 110f); val fl = P.RT - (n - 1) * ST
    val ry = 130 * PX * clamp(0.55f + 0.06f * n, 0.75f, 1f); val rx = min(ry, (E.x - 50 - O.x) / 0.89f)
    fun F(i: Int, tt: Float): V {
        val a = PIf * (1.15f + 0.7f * (if (n == 1) 0.5f else i / (n - 1f)))
        val lift = 14 * PX * Q.io((tt - P.GT) / P.CT)
        return V(O.x + cos(a) * rx, O.y + sin(a) * ry - lift + sin(tt * 0.009f + i) * 2 * PX)
    }
    for (i in 0 until n) {
        val rs = P.rs + (n - 1 - i) * ST
        if (t < rs) { val g = rise(i, n, P.GT, t, F(i, t)); tile(g[0], g[1], face(word, i), g[2], g[3], 1f, col, 0.1f + 0.4f * P.cp) }
        else {
            val p = clamp((t - rs) / fl, 0f, 1f); val A = F(i, rs)
            if (p < 1) tile(lerp(A.x, E.x, p), lerp(A.y, E.y, p) - 110 * PX * 4 * p * (1 - p), face(word, i), 1f, p * TAU * (if (i % 2 == 1) 1 else -1), 1f, col, 0.6f)
        }
        env.fx.hit(t, rs + fl)
    }
    zapIfZ(env, word, t - P.re)
}

// ---- Brilliant ---------------------------------------------------------------------------------------------------

/**
 * Constellation: the letters take their places as stars over Wren and the lines between them light up one by one;
 * they tremble at the end of the charge, then the figure fires one laser blast.
 */
internal fun Gfx.constellation(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val P = Ph(c, t); val n = word.length; val col = TIERS[c.tierIdx].color
    val E = foeAt(env)
    val tense = clamp((P.cp - 0.82f) / 0.18f, 0f, 1f); val fade = clamp((t - P.rs) / 110, 0f, 1f)
    // Squeezed only if the figure would reach the foe.
    val k = min(1f, (E.x - 40 - near(58f, 0f).x) / ((252 - 58) * PX))
    val columns = if (n <= 5) n else if (n <= 10) (n + 1) / 2 else (n + 2) / 3
    val rows = (n + columns - 1) / columns
    val rowGap = max(23f, (boardY(154f) - boardY(42f)) / max(1, rows - 1))
    val plate = min(.86f, k * 194 * PX / max(1, columns - 1) / 25f)
    val st = Array(n) { i ->
        val j = if (t < P.rs) (hash(i * 7 + floor(t / 30).toInt(), 5) - 0.5f) * 3 * tense * PX else 0f
        // Read across each row before starting the next, with no shared points.
        val x = near(58f, 0f).x + (i % columns) * 194f * PX * k / max(1, columns - 1)
        val y = if (rows == 1) boardY(92f) else boardY(154f) - (rows - 1 - i / columns) * rowGap
        V(x + j, y + (i % 2) * 6 + j * 0.7f)
    }
    if (t > P.GT && t < P.rs + 120) for (q in 0 until n - 1) {
        val lit = clamp(P.cp * (n - 1) * 1.2f - q, 0f, 1f)
        if (lit > 0) line(st[q].x, st[q].y, lerp(st[q].x, st[q + 1].x, lit), lerp(st[q].y, st[q + 1].y, lit), rgba(CREAM, 0.85f * (1 - fade)), 2 * PX)
    }
    val Fc = V(st.sumOf { it.x.toDouble() }.toFloat() / n, st.sumOf { it.y.toDouble() }.toFloat() / n)
    if (P.cp > 0.55f && t < P.rs + 60) {
        val g = clamp((P.cp - 0.55f) / 0.45f, 0f, 1f); val r = (3 + 12 * g + sin(t * 0.05f) * 2 * g) * PX
        glow(Fc.x, Fc.y, r * 3, col, 0.6f * g)
        fill(circle(Fc.x, Fc.y, r), rgba(CREAM, 0.9f)); stroke(circle(Fc.x, Fc.y, r), rgba(col, 0.9f), 2 * PX)
    }
    val d = t - P.rs
    if (d >= 0 && d < P.RT + 260) {
        val w = if (d < P.RT) 1f else 1 - (d - P.RT) / 260
        val dx = E.x - Fc.x; val dy = E.y - Fc.y; val m = hypot(dx, dy)
        val x2 = E.x + dx / m * 40 * PX; val y2 = E.y + dy / m * 40 * PX
        if (d < 140) st.forEach { l -> line(l.x, l.y, E.x, E.y, rgba(CREAM, 1 - d / 140), 2.5f * PX) }
        line(Fc.x, Fc.y, x2, y2, rgba(col, 0.4f), 34 * PX * w)
        line(Fc.x, Fc.y, x2, y2, rgba(WC.white, 1f), 11 * PX * w)
        glow(E.x, E.y, 60 * PX, WC.white, 0.8f * w)
        env.fx.shake += 4 * w
    }
    for (i in 0 until n) {
        val F = st[i]
        if (t < P.GT) { val g = rise(i, n, P.GT, t, F); tile(g[0], g[1], face(word, i), g[2] * plate, g[3], 1f, col, 0.2f) }
        else if (fade < 1) {
            if (t > P.GT) sparkle(F.x + 13, F.y - 13, 2.4f, WC.goldPale, 0.7f * (1 - fade) * (0.5f + 0.5f * sin(t * 0.01f + i)), t * 0.002f)
            tile(F.x, F.y, face(word, i), plate * (1 + 0.12f * sin(t * 0.01f + i) * P.cp + 0.4f * fade), 0f, 1 - fade, col, 0.2f + 0.6f * P.cp)
        }
    }
    if (d in 0f..220f) env.fx.flash = max(env.fx.flash, 0.35f * (1 - d / 220))
    env.fx.hit(t, P.rs + 30)
    zapIfZ(env, word, t - P.rs - 30)
}

// ---- Radiant -----------------------------------------------------------------------------------------------------

/**
 * Halo barrage: the letters form a halo over Wren and spin up to a blur. It drops around the foe, spins there, widens
 * for a beat, then crushes shut in a blinding flash.
 */
internal fun Gfx.halo(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val P = Ph(c, t); val n = word.length; val col = TIERS[c.tierIdx].color
    val E = foeAt(env); val Hc = near(118f, 112f)
    val cpk = max(0f, min(t, P.rs) - P.GT) / P.CT
    val spin = 0.003f * t + 0.016f * P.CT * cpk * cpk * cpk + (if (t > P.rs) 0.051f * (t - P.rs) else 0f)
    var C = Hc; var rx = 64f; var ry = 20f
    val rp = P.rp
    if (t >= P.rs) when {
        rp < 0.3f -> { val q = Q.io(rp / 0.3f); C = lp(Hc, E, q); rx = lerp(64f, 80f, q); ry = lerp(20f, 62f, q) }
        rp < 0.62f -> { C = E; rx = 80f; ry = 62f }
        rp < 0.82f -> { val q = Q.o((rp - 0.62f) / 0.2f); C = E; rx = 80 + 20 * q; ry = 62 + 16 * q }
        else -> { val q = Q.i((rp - 0.82f) / 0.18f); C = E; rx = 100 * (1 - q); ry = 78 * (1 - q) }
    }
    rx *= PX; ry *= PX
    if (t > P.GT && t < P.re) stroke(ellipse(C.x, C.y, max(0.1f, rx), max(0.1f, ry)), rgba(col, 0.15f + 0.45f * P.cp), (2 + 4 * P.cp) * PX)
    for (i in 0 until n) {
        val a = i * TAU / n + spin
        val F = V(C.x + cos(a) * rx, C.y + sin(a) * ry)
        if (t < P.GT) { val g = rise(i, n, P.GT, t, F); tile(g[0], g[1], face(word, i), g[2] * 0.9f, g[3], 1f, col, 0.2f) }
        else if (t < P.re) tile(F.x, F.y, face(word, i), 0.82f + 0.18f * sin(a), 0f, 1f, col, 0.2f + 0.6f * max(P.cp, rp))
    }
    val d = t - P.re
    if (d >= 0 && d < 700) {
        env.fx.flash = max(env.fx.flash, if (d < 90) 1f else max(0f, 1 - (d - 90) / 450))
        stroke(circle(E.x, E.y, (20 + 260 * Q.o(d / 700)) * PX), rgba(CREAM, 1 - d / 700), 6 * PX)
        if (d < 500) starFlash(E.x, E.y, (40 + 160 * Q.o(d / 500)) * PX, 0.16f, CREAM, 1 - d / 500)
        env.fx.shake += 9 * exp(-d / 220)
    }
    env.fx.hit(t, P.re); env.fx.amp = 11f; env.fx.decay = 220f
    zapIfZ(env, word, d)
}

// ---- Stellar -----------------------------------------------------------------------------------------------------

/**
 * Twin orbits: two rings of letters spin against each other over Wren, trailing light as they speed up; at the release
 * they drop over the foe tilted into an X, widen, then crush to a point in a blinding blast.
 */
internal fun Gfx.twin(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val P = Ph(c, t); val n = word.length; val col = TIERS[c.tierIdx].color
    val E = foeAt(env); val b = Board(env)
    val CC = arrayOf(near(50f, 88f), near(190f, 88f)); val r0 = 40f
    val cpk = max(0f, min(t, P.rs) - P.GT) / P.CT
    val spin = 0.004f * t + 0.018f * P.CT * cpk * cpk * cpk + (if (t > P.rs) 0.06f * (t - P.rs) else 0f)
    val rp = P.rp
    val Cs = arrayOfNulls<V>(2); val rxs = FloatArray(2); val rys = FloatArray(2); val tilts = FloatArray(2)
    for (g in 0..1) {
        var C = CC[g]; var rx = r0; var ry = r0; var tilt = 0f
        if (t >= P.rs) {
            val tl = if (g == 1) -45f else 45f
            when {
                rp < 0.3f -> { val q = Q.io(rp / 0.3f); C = lp(CC[g], E, q); rx = lerp(r0, 92f, q); ry = lerp(r0, 24f, q); tilt = tl * q }
                rp < 0.6f -> { C = E; rx = 92f; ry = 24f; tilt = tl }
                rp < 0.78f -> { val q = Q.o((rp - 0.6f) / 0.18f); C = E; rx = 92 + 22 * q; ry = 24 + 7 * q; tilt = tl }
                else -> { val q = Q.i((rp - 0.78f) / 0.22f); C = E; rx = 114 * (1 - q); ry = 31 * (1 - q); tilt = tl }
            }
        }
        Cs[g] = C; rxs[g] = rx * PX; rys[g] = ry * PX; tilts[g] = tilt * DEG
    }
    val cnt = intArrayOf(ceil(n / 2f).toInt(), n / 2)
    val wv = if (t < P.GT) 0.004f else if (t < P.rs) 0.004f + 0.054f * cpk * cpk else 0.064f
    val tK = clamp((wv - 0.008f) / 0.025f, 0f, 1f); val tl = min(1.45f, wv * 45)
    if (t > P.GT && t < P.re) for (g in 0..1) {
        save(); translate(Cs[g]!!.x, Cs[g]!!.y); rotate(tilts[g])
        stroke(ellipse(0f, 0f, max(0.1f, rxs[g]), max(0.1f, rys[g])), rgba(col, 0.15f + 0.2f * P.cp), (1.2f + 0.8f * P.cp) * PX)
        restore()
    }
    for (i in 0 until n) {
        val g = i % 2; val k = i / 2; val sgn = if (g == 1) 1f else -1f
        val a = sgn * (k * TAU / max(1, cnt[g]) + spin)
        val C = Cs[g]!!; val tr = tilts[g]; val rx = rxs[g]; val ry = rys[g]
        fun at(aa: Float): V { val lx = cos(aa) * rx; val ly = sin(aa) * ry; return V(C.x + lx * cos(tr) - ly * sin(tr), C.y + lx * sin(tr) + ly * cos(tr)) }
        val F = at(a)
        // Trails of light behind each letter once the rings spin fast.
        if (tK > 0 && t > P.GT && t < P.re) for (sg in 0 until 3) {
            val path = begin()
            for (u in 0..3) { val q = at(a - sgn * tl * ((sg + u / 3f) / 3)); if (u == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y) }
            val pp = Path(path)
            stroke(pp, rgba(col, floatArrayOf(0.8f, 0.5f, 0.22f)[sg] * tK), (11 - sg * 2.5f) * PX)
            if (sg < 2) stroke(pp, rgba(CREAM, floatArrayOf(0.95f, 0.5f)[sg] * tK), (3.5f - sg * 1.5f) * PX)
        }
        if (t < P.GT) { val gg = rise(i, n, P.GT, t, F); tile(gg[0], gg[1], face(word, i), gg[2] * 0.9f, gg[3], 1f, col, 0.2f) }
        else if (t < P.re) tile(F.x, F.y, face(word, i), 0.9f, 0f, 1f, col, 0.2f + 0.6f * max(P.cp, rp))
    }
    val d = t - P.re
    if (d >= 0 && d < 600) env.fx.flash = max(env.fx.flash, if (d < 100) 1f else 1 - (d - 100) / 500)
    boom(b, env.fx, t, P.re, 509f, 236f, 74f, col)
    if (d >= 0 && d < 800) stroke(circle(E.x, E.y, (30 + 420 * Q.o(d / 800)) * PX), rgba(CREAM, 1 - d / 800), 5 * PX)
    env.fx.hit(t, P.re); env.fx.amp = 12f; env.fx.decay = 220f
    zapIfZ(env, word, d)
}

private val METEOR_OFF = floatArrayOf(-72f, -44f, 36f, 0f, 70f, -22f, 52f, -60f)

private class Fall(val X: Float, val Y: Float, val up: Float, val fall: Float, val land: Float)

private fun meteorFalls(env: Env, P: Ph, n: Int): List<Fall> {
    val b = Board(env)
    val fs = if (n <= 1) 90f else min(90f, (P.RT - 300) / (n - 1))
    return List(n) { i ->
        val off = METEOR_OFF[i % 8]
        val X = b.foe.x + off * PX * max(b.sx, 0.6f)
        val Y = if (off == 0f) b.foe.y + 8 * PX else b.y(288f + (i % 3) * 10)
        val up = P.GT + P.CT * 0.45f * (if (n == 1) 0f else i / (n - 1f))
        val fall = P.rs + i * fs
        Fall(X, Y, up, fall, fall + 300)
    }
}

/**
 * Meteor shower: the letters shoot up out of sight, their landing spots darken on the ground around the foe, and
 * they rain down one by one, each exploding where it lands.
 */
internal fun Gfx.meteor(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val P = Ph(c, t); val n = word.length; val col = TIERS[c.tierIdx].color
    val b = Board(env)
    val step = min(26 * PX, (b.foe.x - 60 - near(52f, 0f).x) / max(1, n - 1))
    fun F(i: Int, tt: Float) = V(near(52f, 0f).x + i * step, near(0f, 124f).y + sin(tt * 0.01f + i) * 3 * PX)
    val plate = min(1f, step / 23f)
    val falls = meteorFalls(env, P, n)
    for (i in 0 until n) {
        val f = falls[i]
        val du = t - f.up
        when {
            t < P.GT -> { val g = rise(i, n, P.GT, t, F(i, t)); tile(g[0], g[1], face(word, i), g[2] * plate, g[3], 1f, col, 0.2f) }
            du < 0 -> tile(F(i, t).x, F(i, t).y, face(word, i), plate, 0f, 1f, col, 0.2f + 0.6f * P.cp)
            t < f.fall -> {
                val q = clamp(du / 240, 0f, 1f); val A = F(i, f.up); val y = lerp(A.y, near(0f, -90f).y, Q.i(q)); val x = A.x + q * 20 * PX
                if (q < 1) { line(x, y + 14 * PX, x, y + 50 * PX, rgba(col, 0.6f), 3 * PX); tile(x, y, face(word, i), plate, 0f, 1f, col, 0.8f) }
            }
            t < f.land -> {
                val q = (t - f.fall) / 300; val y = lerp(near(0f, -70f).y, f.Y, Q.i(q))
                line(f.X, y - 14 * PX, f.X, y - 110 * PX, rgba(EMBER, 0.55f), 7 * PX)
                line(f.X, y - 14 * PX, f.X, y - 70 * PX, rgba(CREAM, 0.9f), 2.5f * PX)
                tile(f.X, y, face(word, i), 1.1f, (q * 30 - 15) * DEG, 1f, col, 0.8f)
            }
        }
        boomAt(b, env.fx, t, f.land, f.X, f.Y, 58f, col)
        env.fx.hit(t, f.land)
    }
    env.fx.amp = 6f
    zapIfZ(env, word, t - P.re)
}

/** Meteor shower's ground: shadows grow where each letter will land, then scorch marks. */
internal fun Gfx.meteorGround(env: Env, c: CastShape, t: Float, word: String) {
    val P = Ph(c, t); val n = word.length
    meteorFalls(env, P, n).forEach { f ->
        if (P.cp > 0.5f && t < f.land) {
            val q = clamp((P.cp - 0.5f) / 0.5f, 0f, 1f) * (if (t > f.fall) 1 + (t - f.fall) / 300 else 1f)
            fill(ellipse(f.X, f.Y + 6 * PX, (6 + 14 * q) * PX, (2 + 4 * q) * PX), rgba(0xFF1A1530.toInt(), 0.45f))
        }
        if (t >= f.land) fill(ellipse(f.X, f.Y + 10 * PX, 34 * PX, 8 * PX), rgba(0xFF1A1530.toInt(), 0.6f * (1 - clamp((t - P.end + 400) / 400, 0f, 1f))))
    }
}

/** [boom] at a point already in Wren's units. */
internal fun Gfx.boomAt(b: Board, fx: StageFx?, e: Float, t0: Float, x: Float, y: Float, size: Float, col: Int) {
    val d = e - t0
    if (d < 0 || d > 1100) return
    val mx = x / (PX * b.sx) + 118.5f; val my = y / PX + 324f
    boom(b, fx, e, t0, mx, my, size, col)
}

// ---- Supernova ---------------------------------------------------------------------------------------------------

/**
 * Supernova: the letters circle a new sun that grows as it climbs off the top of the sky, falling into it one by one;
 * rocks rise and light streams in. At the release it comes down on the foe, and the blast fills the sky, cracks the
 * ground into a glowing crater and leaves the foe scorched.
 */
internal fun Gfx.nova(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val P = Ph(c, t); val n = word.length; val col = TIERS[5].color
    val b = Board(env); val E = b.foe; val fx = env.fx
    val grow = Q.io((P.cp - 0.1f) / 0.8f)
    // The sun starts low enough to clear the health bars and climbs past the stage's top as it grows, its lower rim
    // stopping just over Wren's head, as on the board.
    var Bc = V(near(128f, 0f).x, lerp(b.y(74f), b.sky(-74f), Q.io(P.cp))); var R = 4 + 236 * grow
    if (t >= P.rs) { Bc = lp(V(near(128f, 0f).x, b.sky(-74f)), V(b.x(400f), b.sky(25f)), P.rp.pow(1.5f)); R = 240 + 24 * P.rp }
    val Ru = R * PX
    if (t > P.GT && t < P.rs + 200) for (k in 0 until 18) {
        val th = k * TAU / 18 + sin(k * 3.3f) * 0.2f; val ph = frac(t * 0.0006f + hash(k, 11))
        val r1 = lerp(560f, R + 4, ph.pow(1.4f)) * PX; val r2 = r1 + (26 + 30 * (1 - ph)) * PX
        val a = 0.8f * sin(PIf * ph) * clamp(P.cp * 4, 0f, 1f) * (if (t > P.rs) 1 - (t - P.rs) / 200 else 1f)
        line(Bc.x + cos(th) * r1, Bc.y + sin(th) * r1, Bc.x + cos(th) * r2, Bc.y + sin(th) * r2, rgba(if (k % 3 != 0) CREAM else col, a), 2.5f * PX)
    }
    if (t > P.GT && t < P.rs) for (k in 0 until 9) {
        val ph = frac(t * 0.00035f + hash(k + 20, 11))
        rock(b.x(30f + k * 68 + sin(t * 0.002f + k) * 6), b.y(350 - ph * 160), (2.5f + k % 3) * PX, t * 0.002f + k, 0xFF4A3F6B.toInt(), sin(PIf * ph) * P.cp)
    }
    if (t >= P.rs && t < P.re + 600) for (k in 0 until 22) {
        val x0 = 20 + hash(k + 40, 11) * 600
        debris(b, t, P.rs + k / 22f * P.RT * 0.9f, x0, 330 + hash(k + 60, 11) * 50, (x0 - (Bc.x / (PX * b.sx) + 118.5f)) * 0.6f + (hash(k, 12) - 0.5f) * 200, 260 + hash(k + 80, 11) * 260, 3f + k % 4, k)
    }
    if (t > P.GT && t < P.re) {
        glow(Bc.x, Bc.y, Ru * 1.35f, CREAM, 0.55f)
        fill(circle(Bc.x, Bc.y, Ru), radial(Bc.x, Bc.y, Ru, 0f to WC.white, 0.45f to CREAM, 0.78f to 0xFFF2C14E.toInt(), 0.94f to rgba(EMBER, 0.95f), 1f to rgba(0xFFFF6B7A.toInt(), 0f)))
        for (k in 0 until 4) {
            val a0 = t * 0.002f * (if (k % 2 == 1) -1 else 1) + k * 1.6f; val rr = Ru * (0.35f + 0.15f * k)
            val p = begin(); p.addArc(Bc.x - rr, Bc.y - rr, Bc.x + rr, Bc.y + rr, a0 / DEG, 1.9f / DEG)
            stroke(p, rgba(WC.white, 0.35f), (2 + 0.015f * R) * PX)
        }
        if ('Z' in word && t > P.GT + P.CT * 0.3f) for (k in 0 until 2) {
            val bk = (t / 90).toInt(); val a = hash(k + bk, 13) * TAU; val a1 = a + 0.6f + hash(k + 9 + bk, 13) * 0.8f; val rr = Ru * 1.04f + 3
            line(Bc.x + cos(a) * rr, Bc.y + sin(a) * rr, Bc.x + cos(a1) * rr, Bc.y + sin(a1) * rr, rgba(CREAM, 0.9f), 2 * PX)
        }
    }
    if (t >= P.rs && t < P.re) for (k in 0 until 10) {
        val th = hash(k + 7, 11) * TAU + t * 0.001f; val ph = frac(t * 0.0018f + hash(k + 3, 11)); val r1 = Ru + ph * 90 * PX
        line(Bc.x + cos(th) * r1, Bc.y + sin(th) * r1, Bc.x + cos(th) * (r1 + 18 * PX), Bc.y + sin(th) * (r1 + 18 * PX), rgba(if (k % 2 == 1) col else CREAM, 1 - ph), 2 * PX)
    }
    for (i in 0 until n) {
        val a = i * TAU / n + 0.004f * t + 0.0000012f * max(0f, t - P.GT).pow(2)
        val rr = max(46f, R + 18) * PX
        val F = V(Bc.x + cos(a) * rr, Bc.y + sin(a) * rr)
        val dv = P.GT + P.CT * (0.38f + (if (n == 1) 0f else 0.16f * i / (n - 1))); val dd = t - dv
        when {
            t < P.GT -> { val g0 = near(125f, 74f); val g = rise(i, n, P.GT, t, V(g0.x + cos(a) * 46 * PX, g0.y + sin(a) * 46 * PX)); tile(g[0], g[1], face(word, i), g[2], g[3], 1f, col, 0.4f) }
            dd < 0 -> tile(F.x, F.y, face(word, i), 1f, sin(a) * 20 * DEG, 1f, col, 0.5f + 0.5f * P.cp)
            dd < 160 -> { val q = lp(F, Bc, Q.i(dd / 160)); tile(q.x, q.y, face(word, i), 1 - 0.6f * dd / 160, 0f, 1 - dd / 160, col, 1f) }
        }
        if (dd >= 140 && dd < 340) stroke(circle(Bc.x, Bc.y, Ru + (dd - 140) / 4 * PX), rgba(CREAM, 1 - (dd - 140) / 200), 3 * PX)
    }
    fx.dim = max(fx.dim, if (t < P.rs) 0.45f * Q.io(P.cp) else if (t < P.re + 600) 0.45f else 0.45f * (1 - clamp((t - P.re - 600) / 1000, 0f, 1f)))
    fx.shake += if (t < P.rs) 1.4f * P.cp else if (t < P.re) 4 + 5 * P.rp else 0f
    val d = t - P.re
    if (d >= 0) {
        fx.flash = max(fx.flash, if (d < 260) 1f else 1 - clamp((d - 260) / 900, 0f, 1f))
        if (d < 1000) stroke(circle(E.x, E.y, (30 + 900 * Q.o(d / 1000)) * PX), rgba(CREAM, 1 - d / 1000), 10 * PX)
        if (d > 150 && d < 1250) stroke(circle(E.x, E.y, (20 + 700 * Q.o((d - 150) / 1100)) * PX), rgba(col, 1 - (d - 150) / 1100), 6 * PX)
        fx.shake += 15 * exp(-d / 520)
        val cx = E.x; val cy = b.y(318f)
        if (d > 200) for (k in 0 until 10) {
            val q = clamp((d - 200) / (P.IT - 200), 0f, 1f)
            smoke(cx + (hash(k + 30, 11) - 0.5f) * 380 * PX * b.sx + sin(d * 0.001f + k) * 10 * PX, b.y(300 - hash(k + 31, 11) * 40 - q * (60 + hash(k, 14) * 60)), (30 + q * 40 + hash(k + 32, 11) * 16) * PX, 0.85f * (1 - q) * clamp((d - 200) / 300, 0f, 1f))
        }
        for (k in 0 until 14) {
            val q = frac(d * 0.0005f + hash(k + 50, 11))
            fill(circle(cx + (hash(k + 51, 11) - 0.5f) * 420 * PX * b.sx + sin(d * 0.004f + k) * 8 * PX, b.y(330 - q * 220), 1.6f * PX * 1.4f), rgba(EMBER, (1 - q) * (1 - clamp(d / P.IT, 0f, 1f))))
        }
        fx.char = max(fx.char, 0.6f * (1 - 0.4f * clamp(d / P.IT, 0f, 1f)))
        if (d < 450 && 'Z' in word) zap(E, d / 450, (env.tA / 60).toInt())
    }
    fx.hit(t, P.re); fx.amp = 16f; fx.decay = 500f
}

/** Supernova's ground: the crater it leaves, glowing at its heart, with cracks running out across the ground. */
internal fun Gfx.novaGround(env: Env, c: CastShape, t: Float) {
    val P = Ph(c, t); val d = t - P.re
    if (d < 0 || d > P.IT + 600) return
    val b = Board(env); val cx = b.foe.x; val cy = b.y(318f)
    val ap = clamp(d / 200, 0f, 1f) * (1 - clamp((d - P.IT + 300) / 900, 0f, 1f))
    val wide = PX * max(b.sx, 0.55f)
    for (k in 0 until 11) {
        val th = k * TAU / 11 + hash(k + 90, 11) * 0.4f; val Lk = (170 + hash(k + 91, 11) * 230) * wide; val wk = (14 + hash(k + 92, 11) * 10) * PX
        val p = begin()
        p.moveTo(cx - sin(th) * wk, cy + cos(th) * wk * 0.3f); p.lineTo(cx + cos(th) * Lk, cy + sin(th) * Lk * 0.25f); p.lineTo(cx + sin(th) * wk, cy - cos(th) * wk * 0.3f); p.close()
        fill(p, rgba(PIT, 0.55f * ap))
    }
    fill(ellipse(cx, cy, 136 * PX * 0.85f, 26 * PX), rgba(PIT, ap))
    stroke(ellipse(cx, cy, 136 * PX * 0.85f, 26 * PX), rgba(EMBER, ap), 3 * PX)
    fill(ellipse(cx, cy, 70 * PX * 0.85f, 12 * PX), rgba(EMBER, 0.7f * ap * (1 - clamp(d / 2200, 0f, 1f))))
}
