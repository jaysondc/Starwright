package com.starwright.game.ui.art.wren

import android.graphics.Path
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * The attack board's other choreographies for each strength (Scoop and Bat, Ribbon, Drill and Starwing, Star forge
 * and Chart cut, Quickdraw, Name the sky and Galaxy). Each has its own phase lengths ([FORM_PHASES]); Wren's body is
 * stretched to fit them. Like the rest of the rig they are drawn in Wren's units: her feet at the origin, the foe's
 * middle at [foeAt]. What they do to the stage goes into [Env.fx].
 */

/** The foe's near edge as the rig last drew it (Wren's units), for a choreography that moves Wren herself. */
internal var lastEdgeX = 160f

private fun bzV(a: V, c: V, b: V, p: Float): V {
    val u = 1 - p
    return V(u * u * a.x + 2 * u * p * c.x + p * p * b.x, u * u * a.y + 2 * u * p * c.y + p * p * b.y)
}

private fun lpV(a: V, b: V, p: Float) = V(lerp(a.x, b.x, p), lerp(a.y, b.y, p))
private fun cl01(v: Float) = clamp(v, 0f, 1f)
private fun deg(d: Float) = d * PIf / 180

private fun Gfx.lineA(x1: Float, y1: Float, x2: Float, y2: Float, col: Int, a: Float, w: Float) {
    if (a > 0.01f && w > 0.05f) line(x1, y1, x2, y2, rgba(col, a), w)
}

private fun Gfx.ringA(x: Float, y: Float, r: Float, col: Int, a: Float, w: Float) {
    if (a > 0.01f && r > 0.1f) stroke(circle(x, y, r), rgba(col, a), w)
}

/** A jagged line from ([ax], [ay]) to ([bx], [by]), its kinks fixed by [seed]. */
private fun Gfx.jagA(ax: Float, ay: Float, bx: Float, by: Float, segs: Int, amp: Float, seed: Int, col: Int, a: Float, w: Float) {
    if (a <= 0.01f) return
    val dx = bx - ax; val dy = by - ay; val m = hypot(dx, dy).coerceAtLeast(1f)
    val p = begin()
    for (q in 0..segs) {
        val t = q.toFloat() / segs
        val o = if (q in 1 until segs) (hash(seed * 7 + q, 91) * 2 - 1) * amp else 0f
        val x = ax + dx * t - dy / m * o; val y = ay + dy * t + dx / m * o
        if (q == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    stroke(p, rgba(col, a), w)
}

/** Where the letters land: just inside the foe's near edge. */
private fun hitAt(env: Env) = V(env.edgeX + 18, -62f)

/** Release gaps for letters that leave one after another: no more than [most] apart, and no more than [share] of [r]. */
private fun stagger(n: Int, r: Float, most: Float, share: Float) = if (n > 1) min(most, r * share / (n - 1)) else 0f

/** Scoop: the letters settle at Wren's feet, and she scoops them up one at a time, the farthest first, in rising arcs. */
internal fun Gfx.scoop(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val n = word.length; val g0 = c.ph[0]; val r = c.ph[2]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx; val e = hitAt(env)
    val step = min(20f, (env.edgeX - rx - 24f) / max(1, n - 1))
    val size = min(.85f, step / 23f)
    val st = stagger(n, r, 110f, 0.55f); val fl = r - (n - 1) * st
    val settle = Ease.io(ramp(t, g0, tR))
    for (i in 0 until n) {
        val rs = tR + (n - 1 - i) * st
        if (t < rs) {
            val home = V(rx + 20 + i * step, -16 + 5 * settle - abs(sin(t * 0.007f + i)) * 3)
            val g = gatherAt(i, n, g0, t, home)
            tile(g[0], g[1], face(word, i), size, g[3], g[2], col, 0.1f + 0.4f * settle)
        } else {
            val p = ramp(t, rs, rs + fl)
            if (p < 1) {
                val a = V(rx + 20 + i * step, -11f)
                val q = bzV(a, V((a.x + e.x) / 2 - 20, min(a.y, e.y) - 95), e, p.pow(1.25f))
                tile(q.x, q.y, face(word, i), 0.9f, p * 7.3f, 1f, col, 0.5f)
            }
            env.fx.hit(t, rs + fl)
        }
    }
    zapIfZ(env, word, t - tI)
}

/** Bat: the letters pop up in a row by the staff, and Wren bats each away on a straight line drive, the farthest first. */
internal fun Gfx.bat(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val n = word.length; val g0 = c.ph[0]; val r = c.ph[2]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx; val e = hitAt(env)
    val st = stagger(n, r, 100f, 0.55f); val fl = r - (n - 1) * st
    // A row in reading order, tossed up in a shallow arch: it ends short of the foe, and long words reach back over Wren.
    val xb = env.edgeX - 14f; val step = if (n > 1) min(19f, (xb - (rx - 40f)) / (n - 1)) else 0f
    val x0 = min(rx + 30f, xb - (n - 1) * step); val size = if (n > 1) min(.8f, step / 23f) else .8f
    fun spot(i: Int, tt: Float) = V(x0 + i * step, -112 - (if (n > 1) sin(PIf * i / (n - 1)) * 10 else 0f) + sin(tt * 0.01f + i) * 2)
    for (i in 0 until n) {
        val rs = tR + (n - 1 - i) * st; val a = spot(i, rs); val d = t - rs
        if (t < rs) {
            val g = gatherAt(i, n, g0, t, spot(i, t))
            tile(g[0], g[1], face(word, i), size, g[3], g[2], col, 0.1f + 0.5f * ramp(t, g0, tR))
        } else {
            val p = ramp(t, rs, rs + fl)
            if (p < 1) tile(lerp(a.x, e.x, p), lerp(a.y, e.y, p), face(word, i), size, p * 10.5f, 1f, col, 0.5f)
            env.fx.hit(t, rs + fl)
        }
        if (d in 0f..160f) ringA(a.x, a.y, 5 + d / 9, WC.goldPale, 1 - d / 160, 2.2f)
    }
    zapIfZ(env, word, t - tI)
}

/** Ribbon: the letters ripple behind the staff, then whip across as one ribbon that speeds up all the way to the hit,
 * the end nearest the foe leading. */
internal fun Gfx.ribbon(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val n = word.length; val g0 = c.ph[0]; val r = c.ph[2]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx; val e = hitAt(env)
    val st = stagger(n, r, 40f, 0.3f); val fl = r - (n - 1) * st
    val step = min(19f, (env.edgeX + 20f) / max(1, n - 1))
    fun home(i: Int, tt: Float) = V(rx - 44 + i * step,
        -98f + sin(tt * 0.012f - i * 0.9f) * (2 + 6 * Ease.io(ramp(tt, g0, tR))))
    val shown = ArrayList<FloatArray>()
    for (i in 0 until n) {
        val rs = tR + (n - 1 - i) * st
        if (t < rs) {
            val g = gatherAt(i, n, g0, t, home(i, t))
            shown += floatArrayOf(g[0], g[1], g[3], g[2], i.toFloat())
        } else {
            val p = ramp(t, rs, rs + fl)
            env.fx.hit(t, rs + fl)
            if (p >= 1) continue
            val a = home(i, rs); val dx = e.x - a.x; val dy = e.y - a.y; val m = hypot(dx, dy).coerceAtLeast(1f)
            val k = p * p; val off = sin(p * PIf * 2.5f + i * 0.7f) * 16 * (1 - p)
            shown += floatArrayOf(lerp(a.x, e.x, k) - dy / m * off, lerp(a.y, e.y, k) + dx / m * off, off * 0.03f, 1f, i.toFloat())
        }
    }
    if (t > g0 && shown.size > 1) {
        val p = begin()
        shown.forEachIndexed { j, s -> if (j == 0) p.moveTo(s[0], s[1]) else p.lineTo(s[0], s[1]) }
        stroke(p, rgba(col, 0.45f), 2.6f)
    }
    shown.forEach { s -> tile(s[0], s[1], face(word, s[4].toInt()), min(0.85f, step / 23f), s[2], s[3], col, 0.15f + 0.5f * ramp(t, g0, tR)) }
    zapIfZ(env, word, t - tI)
}

/**
 * Drill: the letters press into a tight stack at the staff tip and spin faster and faster until they blur into one
 * bit; then it drives into the foe and grinds through it, one letter after another.
 */
internal fun Gfx.drill(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val n = word.length; val g0 = c.ph[0]; val ch = c.ph[1]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx
    val s0 = V(rx + 34, -100f); val fc = foeAt(env)
    val dist = hypot(fc.x - s0.x, fc.y - s0.y).coerceAtLeast(1f)
    val ux = (fc.x - s0.x) / dist; val uy = (fc.y - s0.y) / dist; val vx = -uy; val vy = ux
    val o0 = 14f
    val sp = min(17f, (dist - 32 - o0).coerceAtLeast(1f) / max(1, n - 1))
    val plate = min(.8f, sp / 23f)
    val tc = max(0f, min(t, tR) - g0); val cpk = tc / ch
    var spin = 0.25f * tc + (1.55f / 3) * ch * cpk * cpk * cpk
    if (t > tR) spin += 1.8f * (t - tR)
    val wv = if (t < g0) 0f else if (t < tR) 0.25f + 1.55f * cpk * cpk else 1.8f
    val blur = cl01((wv - 0.5f) / 1.1f)
    val dc = dist - 30; val oF = o0 + (n - 1) * sp
    val gi = if (n > 1) min(95f, (c.ph[3] - 200) / (n - 1)) else 0f
    val rp = ramp(t, tR, tI)
    val dmv = if (t <= tR) 0f else if (t <= tI) (dc - oF) * rp * rp else dc - oF + (t - tI) * sp / max(1f, gi)
    fun at(r: Float) = V(s0.x + ux * r, s0.y + uy * r)
    fun tHit(i: Int) = tI + (n - 1 - i) * gi
    val cp = at(dc)
    // The bit: a blurred capsule round the spinning stack.
    val r0 = o0 + dmv; val r1 = min(dc, oF + dmv)
    if (t > g0 && r1 > r0 && blur > 0) {
        val a = at(r0); val b = at(r1)
        lineA(a.x, a.y, b.x, b.y, col, 0.16f * blur, 26f)
        lineA(a.x + vx * 13, a.y + vy * 13, b.x + vx * 13, b.y + vy * 13, col, 0.9f * blur, 1.2f)
        lineA(a.x - vx * 13, a.y - vy * 13, b.x - vx * 13, b.y - vy * 13, col, 0.9f * blur, 1.2f)
        lineA(a.x, a.y, b.x, b.y, WC.goldPale, 0.5f * blur, 2.2f)
    }
    // Speed lines behind it until the first letter bites.
    if (t > g0 && t < tHit(n - 1)) {
        val cpr = ramp(t, g0, tR)
        for (k in 0 until 4) {
            val bk = r0 - 8; val len = 8 + 30 * cpr; val off = (k - 1.5f) * 5.5f
            val px = s0.x + ux * bk + vx * off; val py = s0.y + uy * bk + vy * off
            lineA(px, py, px - ux * len, py - uy * len, col, 0.5f * cpr, 1.6f)
        }
    }
    var grinding = false
    for (i in 0 until n) {
        val o = o0 + i * sp; val th = tHit(i)
        when {
            t < g0 -> { val g = gatherAt(i, n, g0, t, at(o)); tile(g[0], g[1], face(word, i), plate, g[3], g[2], col, 0.2f) }
            t < th -> { val f = at(min(dc, o + dmv)); tile(f.x, f.y, face(word, i), plate, deg(spin) + i * 0.44f, 1f, col, 0.3f + 0.5f * ramp(t, g0, tR)) }
            else -> {
                val gg = ramp(t, th, th + gi * 0.9f + 1)
                if (gg < 1) { grinding = true; val f = at(dc + 6 * gg); tile(f.x, f.y, face(word, i), plate * (1 - 0.55f * gg), deg(spin) + i * 0.44f, 1 - 0.6f * gg, col, 0.8f) }
            }
        }
    }
    if (grinding) {
        val bk = (t / 30).toInt()
        for (k in 0 until 7) {
            val a = atan2(-uy, -ux) + (hash(bk * 7 + k, 3) - 0.5f) * 2.4f; val ln = 7 + 14 * hash(bk * 3 + k, 5); val rr = 10 + 4 * hash(bk + k * 5, 7)
            lineA(cp.x + cos(a) * rr, cp.y + sin(a) * rr, cp.x + cos(a) * (rr + ln), cp.y + sin(a) * (rr + ln), if (k % 2 == 1) WC.goldPale else col, 0.9f, 1.6f)
        }
        glow(cp.x, cp.y, 16f, col, 0.6f)
    }
    for (i in 0 until n) {
        val dh = t - tHit(i); val big = i == 0; val dur = if (big) 420f else 240f
        if (dh < 0 || dh > dur) continue
        val q = dh / dur
        burst(cp.x, cp.y, q, if (big) 10 else 5, if (big) 40f else 20f, WC.goldPale, 70 + i)
        ringA(cp.x, cp.y, 8 + q * (if (big) 44f else 20f), col, 1 - q, if (big) 3f else 2f)
        if (big) fill(star4(cp.x, cp.y, 10 + 36 * Ease.o(q), (10 + 36 * Ease.o(q)) * 0.25f, 0f), rgba(WC.goldPale, 1 - q))
        env.fx.shake += (if (big) 7f else 3f) * exp(-dh / (if (big) 140f else 70f))
    }
    for (i in 0 until n) env.fx.hit(t, tHit(i))
    env.fx.amp = 6f; env.fx.decay = 80f
    zapIfZ(env, word, t - tI)
}

/** Starwing: the letters spread into a wing behind Wren; she winds it back, then throws it in one arcing punch. */
internal fun Gfx.starwing(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    val n = word.length; val g0 = c.ph[0]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx; val e = hitAt(env)
    val wingSize = min(.88f, 4.4f / max(1, n - 1))
    fun wing(i: Int, tt: Float): V {
        val wc = Ease.io(ramp(tt, g0, tR))
        val a = deg(-180f + (if (n > 1) i * 100f / (n - 1) else 50f) - 8 * wc)
        val r = 64f * (1 - 0.14f * wc)
        return V(rx - 6 - 8 * wc + cos(a) * r, -58 + sin(a) * r)
    }
    val cp = ramp(t, g0, tR); val rp = ramp(t, tR, tI)
    if ((layer == "back") == (t < tR)) for (i in 0 until n) {
        if (t < tR) {
            val g = gatherAt(i, n, g0, t, wing(i, t))
            tile(g[0], g[1], face(word, i), wingSize, g[3] - 0.35f * cp, g[2], col, 0.2f + 0.6f * cp)
        } else if (t < tI) {
            val p = rp * rp * rp
            val q = bzV(wing(i, tR), V(lerp(rx, env.edgeX, 0.45f) + i * 5, -205f + i * 6), e, p)
            tile(q.x, q.y, face(word, i), wingSize * (1 + 0.2f * p), -0.35f + p * 3.5f, 1f, col, 0.8f)
        }
    }
    if (layer != "front") return
    if (t > g0 && t < tI) for (k in 0..2) ringA(rx + 26, -104f, 4 + 13 * cp * (0.6f + 0.4f * sin(t * 0.03f + k * 2)) + k * 4, col, 0.6f * cp, 1.6f)
    val d = t - tI
    if (d in 0f..420f) {
        val u = d / 420; val r = 14 + 64 * Ease.o(u)
        fill(star4(e.x, e.y, r, r * 0.25f, 0f), rgba(WC.goldPale, 1 - u))
        glow(e.x, e.y, 60f, WC.white, 0.6f * (1 - u))
        env.fx.flash = max(env.fx.flash, 0.4f * (1 - d / 300))
        env.fx.shake += 7 * exp(-d / 150)
    }
    env.fx.dim = max(env.fx.dim, if (t < tR) 0.3f * Q.io(cp) else 0.3f * (1 - cl01((t - tI) / 300)))
    env.fx.hit(t, tI); env.fx.amp = 10f
    zapIfZ(env, word, d)
}

/** No visible streak inside the barrel, including the first frame of recoil. */
internal fun forgeHead(elapsed: Float, speed: Float): Float? =
    if (elapsed <= 0f) null else (30f + speed * elapsed).takeIf { it > 50f }

/**
 * Star forge: one by one the letters slam into a glowing block, each showing on it as it lands. The block spins down
 * into a slug, drops into a barrel of light at Wren's side and is racked into place with a click. The barrel spools up
 * with lightning on a held breath, then fires it like a railgun: the slug goes clean through the foe and off the stage,
 * and the beam it leaves spirals as it fades.
 */
internal fun Gfx.starForge(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val n = word.length; val g0 = c.ph[0]; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx
    // The shot is all but instant: everything before it is the forging and the held breath.
    val tF = c.launch; val ct = tF - g0; val cp = ramp(t, g0, tF)
    val fc = foeAt(env); val br0 = V(rx + 24, -58f)
    val dl = hypot(fc.x - br0.x, fc.y - br0.y).coerceAtLeast(1f); val ux = (fc.x - br0.x) / dl; val uy = (fc.y - br0.y) / dl
    val aim = atan2(uy, ux)
    fun along(r: Float) = V(br0.x + ux * r, br0.y + uy * r)
    val mz = along(50f); val ld = along(16f); val seat = along(30f)
    val ft = V(rx + 44, -156f); val spc = V(ld.x + 4, ld.y - 56)
    fun win(a: Float, b: Float) = cl01((cp - a) / (b - a))
    val qS = win(0.46f, 0.76f); val qD = win(0.76f, 0.83f); val qB = win(0.84f, 0.88f); val qF = win(0.88f, 0.91f); val qH = win(0.91f, 1f)
    val dI = t - tI
    val kick = if (t >= tF) -16 * exp(-(t - tF) / 160) else if (qF > 0) -6 * (1 - qF * qF * qF) else if (qB > 0) -6 * Ease.o(qB) else 0f
    // Separate collars keep the loading silhouette distinct from the fired beam.
    val bo = ramp(t, g0 + ct * 0.7f, g0 + ct * 0.76f) * (1 - ramp(t, tI + 100, tI + 400))
    if (bo > 0.01f) {
        repeat(3) { i ->
            val collar = along(7f + i * 19f + kick)
            save(); translate(collar.x, collar.y); rotate(aim)
            stroke(ellipse(0f, 0f, 2.5f, 7f), rgba(col, .65f * bo), 1.8f)
            restore()
        }
    }
    // The letters orbit the forge and slam into the block.
    fun orb(i: Int, tt: Float): V {
        val a = i.toFloat() / n * TAU + 0.006f * tt + 0.000004f * max(0f, tt - g0).pow(2); val r = 30 - 6 * ramp(tt, g0, tF)
        return V(ft.x + cos(a) * r * 1.3f, ft.y + sin(a) * r * 0.8f)
    }
    var count = 0; val got = FloatArray(n)
    for (i in 0 until n) {
        val t0 = g0 + ct * (0.05f + if (n > 1) 0.38f * i / (n - 1) else 0f); val d = t - t0
        when {
            t < g0 -> { val g = gatherAt(i, n, g0, t, orb(i, t)); tile(g[0], g[1], face(word, i), 0.8f, g[3], g[2], col, 0.2f) }
            d < 0 -> { val o = orb(i, t); tile(o.x, o.y, face(word, i), 0.8f, sin(o.x * 0.1f) * 0.25f, 1f, col, 0.3f + 0.5f * cp) }
            d < 110 -> { val q = lpV(orb(i, t0), ft, (d / 110) * (d / 110)); tile(q.x, q.y, face(word, i), 0.8f * (1 - 0.4f * d / 110), 0f, 1f, col, 0.8f) }
            else -> { count++; got[i] = 1 + 0.6f * (1 - ramp(d, 110f, 290f)) }
        }
        if (d >= 110 && d < 330) { ringA(ft.x, ft.y, 9 + (d - 110) / 7, WC.goldPale, 1 - (d - 110) / 220, 2.2f); env.fx.shake += 2.5f * exp(-(d - 110) / 80) }
    }
    // The block, then the slug.
    if (t >= g0 && t < tF) {
        var p0 = ft; var rot = 0f; var base = (1.05f + 0.2f * count / n) * Ease.o(ramp(t, g0, g0 + 220))
        if (qS > 0) { p0 = lpV(ft, spc, Ease.io(qS)); rot = (3 * TAU + aim) * Ease.io(qS); base = lerp(1.25f, 0.95f, Ease.io(cl01(qS / 0.4f))) }
        if (qD > 0) { p0 = lpV(spc, ld, qD * qD); rot = aim; base = 0.95f }
        if (qB > 0) p0 = V(ld.x + ux * kick, ld.y + uy * kick)
        if (qF > 0) { val s = lpV(ld, seat, Ease.o(qF)); p0 = V(s.x + ux * kick, s.y + uy * kick) }
        if (qH > 0 && t < tF) { val j = 0.8f * qH; val bk = (t / 30).toInt(); p0 = V(seat.x + (hash(bk, 3) - 0.5f) * j, seat.y + (hash(bk, 5) - 0.5f) * j) }
        val m = Ease.io(cl01(qS / 0.35f))
        val hot = if (qH > 0) 0.5f + 0.5f * qH else 0.6f * count / n
        val bw = lerp(max(26f, n * 7.5f + 8), 24f, m); val bh = lerp(16f, 10f, m)
        glow(p0.x, p0.y, bw * 0.9f, col, 0.35f + 0.45f * hot)
        save(); translate(p0.x, p0.y); rotate(rot); scale(base)
        val body = rrect(-bw / 2, -bh / 2, bw, bh, lerp(3.6f, bh / 2, m))
        fill(body, radial(-bw * 0.2f, -bh * 0.3f, bw * 0.8f, 0f to WC.white, 0.55f to WC.goldPale, 1f to 0xFFE6C784.toInt()))
        stroke(rrect(-bw / 2, -bh / 2, bw, bh, lerp(3.6f, bh / 2, m)), WC.gold, 1.4f)
        if (m > 0) lineA(-bw / 2 + 2, -bh / 2 + 1, -bw / 2 + 2, bh / 2 - 1, 0xFF8A5A3B.toInt(), m, 3f)
        if (m < 0.95f) for (i in 0 until n) if (got[i] > 0) {
            text(face(word, i), -bw / 2 + 4 + (bw - 8) * (i + 0.5f) / n, 0.5f, 7.5f * min(got[i], 1.3f), WC.ink, WrenFonts.heading, 700)
        }
        restore()
        val spinK = if (qS > 0 && qS < 1) (if (qS < 0.5f) 2 * qS else 2 * (1 - qS)) else 0f
        if (spinK > 0.05f) { ringA(p0.x, p0.y, bw * 0.6f, col, 0.45f * spinK, 6f); ringA(p0.x, p0.y, bw * 0.6f, WC.goldPale, 0.6f * spinK, 1.2f) }
    }
    // It seats with a click.
    val dd1 = t - (g0 + ct * 0.83f)
    if (dd1 in 0f..200f) { ringA(ld.x, ld.y, 6 + dd1 / 6, WC.goldPale, 1 - dd1 / 200, 1.8f); env.fx.shake += 2 * exp(-dd1 / 60) }
    val dd2 = t - (g0 + ct * 0.91f)
    if (dd2 in 0f..220f) {
        val br = V(seat.x - ux * 16, seat.y - uy * 16)
        val r = 3 + 10 * sin(PIf * dd2 / 220)
        fill(star4(br.x, br.y, r, r * 0.25f, 0f), WC.white)
        ringA(br.x, br.y, 6 + dd2 / 7, col, 1 - dd2 / 220, 2.2f)
        env.fx.shake += 3 * exp(-dd2 / 80)
    }
    // A held breath: the barrel spools up. Rings pulse along it with lightning between them, the muzzle gathers light
    // and the reticle locks onto the foe. Only the launched shot connects barrel and target.
    if (qH > 0 && t < tF) {
        val cs = ArrayList<V>(3)
        for (k in 0..2) {
            val off = lerp(1.25f, 0.55f, Ease.io(qH)) * (k - 1) * 16; val cx = seat.x + ux * off; val cy = seat.y + uy * off
            cs += V(cx, cy)
            val pulse = 0.5f + 0.5f * sin(t * 0.03f + k * 2)
            save(); translate(cx, cy); rotate(aim)
            stroke(ellipse(0f, 0f, 3.5f, 14 + 3 * pulse), rgba(col, (0.35f + 0.5f * pulse) * Ease.o(qH)), 2f)
            restore()
        }
        val bk = (t / 45).toInt()
        for (k in 0..1) jagA(cs[k].x, cs[k].y - 9, cs[k + 1].x, cs[k + 1].y + 9, 4, 3f, bk * 3 + k, WC.white, 0.75f * qH * (if (hash(bk + k, 17) > 0.3f) 1f else 0f), 1.1f)
        glow(mz.x, mz.y, 6 + 8 * qH, col, 0.65f * qH)
        ringA(fc.x, fc.y, 30 - 16 * Ease.o(qH), col, 0.7f * qH, 1.4f)
        for (k in 0 until 4) {
            val a = k * PIf / 2 + PIf / 4; val r0 = 30 - 16 * Ease.o(qH)
            lineA(fc.x + cos(a) * r0, fc.y + sin(a) * r0, fc.x + cos(a) * (r0 + 6), fc.y + sin(a) * (r0 + 6), col, 0.8f * qH, 1.4f)
        }
    }
    // Fire. Distances run along the shot from the barrel's back: the slug crosses to the foe in [tF]..[tI], goes in
    // at its near side, out the far side, and on off the stage.
    val d0 = t - tF
    val sIn = dl - 30; val sOut = dl + 34; val sFar = dl + 700
    val vS = (sIn - 30) / (tI - tF)
    val sHead = forgeHead(d0, vS)?.coerceAtMost(sFar)
    if (d0 >= 0) {
        // The muzzle blast: a white star, vents of fire to either side and a shock ring.
        if (d0 < 200) {
            val q = d0 / 200; val r = 22 + 44 * Ease.o(q)
            glow(mz.x, mz.y, 44f, WC.flame, 1 - q)
            fill(star4(mz.x + ux * 8, mz.y + uy * 8, r, r * 0.2f, aim), rgba(WC.white, 1 - q))
            for (sd in -1..1 step 2) {
                val px = -uy * sd; val py = ux * sd; val ln = 10 + 26 * Ease.o(q)
                lineA(mz.x, mz.y, mz.x + px * ln, mz.y + py * ln, WC.goldPale, 1 - q, 3 * (1 - q) + 0.6f)
            }
        }
        if (d0 < 380) ringA(mz.x, mz.y, 8 + 70 * Ease.o(d0 / 380), WC.goldPale, 0.8f * (1 - d0 / 380), 3f)
        if (d0 < 160) env.fx.flash = max(env.fx.flash, 0.55f * (1 - d0 / 160))
        env.fx.shake += 7 * exp(-d0 / 140)
        for (k in 0..2) {
            val q = ramp(d0, 40f + k * 60, 940f + k * 60)
            if (q > 0 && q < 1) glow(mz.x + 4 + k * 7 + 10 * q, mz.y - 4 - 34 * q - k * 3, 7 + 12 * q, 0xFF6D6A85.toInt(), 0.6f * (1 - q))
        }
        // The beam it leaves: thick and white the instant it fires, thinning as it fades.
        val life = 1 - cl01(d0 / 700)
        if (life > 0 && sHead != null) {
            val a = along(50f); val b = along(sHead)
            val boom = 1 + 1.4f * (1 - cl01(d0 / 120)); val k = life * life
            lineA(a.x, a.y, b.x, b.y, col, 0.45f * life, (16 * k + 3) * boom)
            lineA(a.x, a.y, b.x, b.y, WC.goldPale, 0.85f * life, (6 * k + 1.2f) * boom)
            lineA(a.x, a.y, b.x, b.y, WC.white, life, (2.4f * k + 0.8f) * boom)
            // A spiral winds round it and opens out as it fades.
            val q = cl01(d0 / 750); val r = 3 + 15 * Ease.o(q)
            for (strand in 0..1) {
                val p = begin(); var sd = 50f
                while (sd < sHead) {
                    val o = sin(sd * 0.16f - d0 * 0.012f + strand * PIf) * r
                    val x = br0.x + ux * sd - uy * o; val y = br0.y + uy * sd + ux * o
                    if (sd == 50f) p.moveTo(x, y) else p.lineTo(x, y)
                    sd += 3f
                }
                stroke(p, rgba(if (strand == 0) col else WC.goldPale, 0.9f * (1 - q)), 1.6f)
            }
            // Shock rings strung along it, each born as the slug passes.
            var sr = 74f
            while (sr < sHead) {
                val q2 = (d0 - (sr - 30) / vS) / 600
                if (q2 in 0f..1f) {
                    val c0 = along(sr)
                    save(); translate(c0.x, c0.y); rotate(aim)
                    stroke(ellipse(0f, 0f, 2 + 3 * q2, 6 + 22 * Ease.o(q2)), rgba(WC.white, 0.55f * (1 - q2)), 1.6f)
                    restore()
                }
                sr += 44f
            }
        }
        // The slug itself, a white-hot streak.
        if (sHead != null && sHead < sFar && d0 < 400) {
            val h = along(sHead); val tl = along(max(50f, sHead - 60))
            lineA(tl.x, tl.y, h.x, h.y, col, 0.6f, 12f)
            lineA(tl.x, tl.y, h.x, h.y, WC.white, 1f, 5f)
            glow(h.x, h.y, 22f, WC.white, 0.9f)
        }
    }
    if (dI >= 0) {
        val ent = along(sIn); val ex = along(sOut)
        // In at the near side: a white burst and a ring.
        if (dI < 220) { val q = dI / 220; val r = 26 + 46 * Ease.o(q); fill(star4(ent.x, ent.y, r, r * 0.18f, 0f), rgba(WC.white, 1 - q)) }
        if (dI < 420) ringA(ent.x, ent.y, 10 + 60 * Ease.o(dI / 420), col, 1 - dI / 420, 4 * (1 - dI / 420) + 1)
        // The hole it punches glows and closes.
        if (dI < 500) { val q = dI / 500; glow(fc.x, fc.y, 26 * (1 - q) + 6, col, 0.9f * (1 - q)); fill(circle(fc.x, fc.y, 5.5f * (1 - Ease.i(q))), rgba(WC.white, 1 - q)) }
        // Out the far side: a cone of sparks falling away and a blown-out shock.
        val dx = dI - 15
        if (dx in 0f..520f) {
            val q = dx / 520
            for (k in 0 until 14) {
                val a = aim + (hash(k, 71) - 0.5f) * 1.1f; val dist = (30 + 110 * hash(k, 72)) * Ease.o(q); val ln = (10 + 26 * hash(k, 73)) * (1 - q)
                val x1 = ex.x + cos(a) * dist; val y1 = ex.y + sin(a) * dist + 60 * q * q
                lineA(x1 - cos(a) * ln, y1 - sin(a) * ln, x1, y1, if (k % 3 == 0) WC.white else if (k % 3 == 1) WC.goldPale else col, 1 - q, 2.8f * (1 - q) + 0.6f)
            }
            save(); translate(ex.x, ex.y); rotate(aim)
            stroke(ellipse(14 * Ease.o(q), 0f, 6 + 26 * Ease.o(q), 14 + 46 * Ease.o(q)), rgba(WC.white, 0.8f * (1 - q)), 3 * (1 - q) + 0.8f)
            restore()
            if (dx < 160) fill(star4(ex.x, ex.y, 20 + 30 * Ease.o(dx / 160), 4f, 0f), rgba(WC.goldPale, 1 - dx / 160))
        }
        // The foe is punched flat and scorched for a moment.
        if (dI < 320) env.fx.flash = max(env.fx.flash, 0.75f * (1 - dI / 320))
        if (dI < 240) env.fx.squash = min(env.fx.squash, 1 - 0.26f * sin(PIf * dI / 240))
        env.fx.shake += 11 * exp(-dI / 240)
        env.fx.char = max(env.fx.char, 0.3f * (1 - cl01(dI / 800)))
    }
    env.fx.dim = max(env.fx.dim, if (t < tF) 0.35f * Q.io(qH) else 0.35f * (1 - cl01(d0 / 600)))
    env.fx.hit(t, tI); env.fx.amp = 18f; env.fx.decay = 260f
    zapIfZ(env, word, dI)
}

/** Chart cut: the letters plot points across the sky and take aim; each becomes an instant laser across the foe. */
internal fun Gfx.chartCut(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val n = word.length; val g0 = c.ph[0]; val r = c.ph[2]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx; val fc = foeAt(env)
    val x0 = rx - 24; val x1 = env.edgeX + 50; val cp = ramp(t, g0, tR)
    val st = stagger(n, r, 70f, 0.9f)
    fun pt(i: Int, tt: Float) = V(lerp(x0, x1, if (n > 1) i / (n - 1f) else 0.5f), -142f + (i % 2) * 12 + sin(tt * 0.01f + i) * 2)
    for (i in 0 until n) {
        val t0 = tR + i * st; val a = pt(i, min(t, t0))
        val dx = fc.x - a.x; val dy = fc.y - a.y; val m = hypot(dx, dy).coerceAtLeast(1f); val ux = dx / m; val uy = dy / m
        val d = t - t0
        if (t > g0 && t < t0) lineA(a.x, a.y, fc.x, fc.y, col, 0.3f * cp * (0.6f + 0.4f * sin(t * 0.04f + i)), 0.8f)
        if (d >= 0 && d < 320) {
            val reach = cl01(d / 30); val x2 = lerp(a.x, fc.x + ux * 120, reach); val y2 = lerp(a.y, fc.y + uy * 120, reach)
            val k = 1 - (d / 320).pow(1.5f)
            lineA(a.x, a.y, x2, y2, col, 0.28f * k, 30 * k + 4)
            lineA(a.x, a.y, x2, y2, col, 0.7f * k, 15 * k + 3)
            lineA(a.x, a.y, x2, y2, WC.white, k, 6 * k + 1.5f)
            if (d < 120) { glow(fc.x, fc.y, 40f, WC.white, 0.5f * (1 - d / 120)); env.fx.flash = max(env.fx.flash, 0.2f * (1 - d / 120)); env.fx.shake += 3 * (1 - d / 120) }
        }
        env.fx.hit(t, t0 + 15)
        if (d >= 30 && t < c.tEnd) lineA(fc.x - ux * 36, fc.y - uy * 36, fc.x + ux * 36, fc.y + uy * 36, WC.goldPale, 0.7f * (1 - ramp(d, 30f, c.tEnd - t0)), 1.8f)
        if (t < g0) { val g = gatherAt(i, n, g0, t, pt(i, t)); tile(g[0], g[1], face(word, i), 0.85f, g[3], g[2], col, 0.2f) }
        else if (t < t0) tile(a.x, a.y, face(word, i), 0.85f, atan2(dy, dx) * Q.io(cp), 1f, col, 0.2f + 0.6f * cp)
    }
    zapIfZ(env, word, t - tR - (n - 1) * st)
}

/** When Quickdraw's dash starts (the release) and when its cut lands, a beat after Wren has passed the foe. */
internal fun quickTimes(c: CastShape): Pair<Float, Float> = c.tR to (c.tI + 450f)

/**
 * How an alternate moves Wren herself. Quickdraw holds her still through the charge, dashes her past the foe at the
 * release (she lands crouched, blade raised behind her), then has her blink back home after the cut lands.
 */
internal fun formPose(form: String, c: CastShape, p: Pose, t: Float) {
    if (form != "quick") return
    val g0 = c.ph[0]; val (tD, ht) = quickTimes(c); val back = ht + 500
    if (t < g0 || t > back + 400) return
    val home = ramp(t, back + 100, back + 400)
    p["turn"] = 0f; p["y"] = 0f; p["lift"] = 0f
    p["sa"] = lerp(0.085f, p["sa"], home); p["sg"] = 0.32f
    p["kneel"] = 0.25f * ramp(t, g0, tD); p["lean"] = 0.08f * ramp(t, g0, tD)
    when {
        t >= tD && t < back -> {
            p["x"] = lastEdgeX + 100; p["alpha"] = ramp(t, tD, tD + 60)
            p["kneel"] = 0.45f * (1 - ramp(t, tD + 60, tD + 420)); p["lean"] = 0.14f * (1 - ramp(t, tD + 60, tD + 420))
            p.eyes = "focus"
        }
        t >= back && t < back + 100 -> { p["x"] = lastEdgeX + 100; p["alpha"] = 1 - ramp(t, back, back + 100) }
        t >= back + 100 -> { p["x"] = 0f; p["alpha"] = ramp(t, back + 100, back + 250) }
    }
}

/**
 * Quickdraw: the letters form a blade in a scabbard at Wren's hip, charged and crackling. Everything goes still; in a
 * burst of light she cuts upward through the foe and lands past it, the blade raised behind her. Only then does the
 * cut land.
 */
internal fun Gfx.quickdraw(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    val n = word.length; val g0 = c.ph[0]; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx
    val (tD, ht) = quickTimes(c)
    val cp = ramp(t, g0, tD); val calm = cp > 0.88f
    val fc = foeAt(env); val sa = V(fc.x - 60, 2f); val sb = V(fc.x + 62, -132f)
    val dirX = -0.966f; val dirY = 0.259f; val bdX = -0.5f; val bdY = -0.866f
    val homeX = if (t < tD) rx else 0f
    val hip = V(homeX + 16, -38f)
    val pitch = min(14f, 78f / max(1, n - 1))
    val bladeSize = min(.6f, pitch / 23f)
    fun slotA(j: Int) = V(hip.x + dirX * (10 + j * pitch), hip.y + dirY * (10 + j * pitch))
    val hand = V(lastEdgeX + 100 + 20, -66f)
    fun slotB(j: Int) = V(hand.x + bdX * (10 + j * pitch), hand.y + bdY * (10 + j * pitch))
    val fade = 1 - ramp(t, ht + 450, ht + 600)
    val swing = ramp(t, tD, tD + 140)
    if (layer == "back") {
        // After the cut: the blade raised behind her on the far side.
        if (t >= tD + 70 && fade > 0) {
            val bo = fade * cl01((t - tD - 70) / 40)
            val tip = slotB(n - 1)
            lineA(hand.x, hand.y, tip.x + bdX * 14, tip.y + bdY * 14, col, 0.3f * bo, 10f)
            lineA(hand.x, hand.y, tip.x + bdX * 14, tip.y + bdY * 14, WC.goldPale, 0.55f * bo, 2f)
            fill(circle(hand.x, hand.y, 4f), rgba(WC.gold, bo))
        }
        if (swing >= 1) for (i in 0 until n) { val b = slotB(n - 1 - i); tile(b.x, b.y, face(word, i), bladeSize, deg(60f), fade, col, 0.4f) }
        return
    }
    // The scabbard and hilt at her hip, until the draw.
    if (t > g0 * 0.5f && t < tD + 100) {
        val op = cl01((t - g0 * 0.5f) / (g0 * 0.5f)) * (1 - cl01((t - tD) / 100))
        val a1 = slotA(n - 1)
        lineA(hip.x + dirX * 2, hip.y + dirY * 2, a1.x + dirX * 8, a1.y + dirY * 8, WC.gold, op, 16f)
        lineA(hip.x + dirX * 2, hip.y + dirY * 2, a1.x + dirX * 8, a1.y + dirY * 8, WC.ink, op, 13f)
        if (t < tD) {
            lineA(hip.x, hip.y, hip.x - dirX * 14, hip.y - dirY * 14, 0xFF3A2A5E.toInt(), op, 3.6f)
            fill(circle(hip.x - dirX * 14, hip.y - dirY * 14, 2f), rgba(WC.gold, op))
            fill(circle(hip.x, hip.y, 4f), rgba(WC.gold, op)); stroke(circle(hip.x, hip.y, 4f), rgba(WC.satchel, op), 1f)
            fill(circle(hip.x - dirX * 6, hip.y - dirY * 6, 3.2f), rgba(WC.skin, op))
        }
    }
    // The letters: in the scabbard, crackling; swung through the foe; then held behind her (the back layer).
    for (i in 0 until n) {
        val j = n - 1 - i; val a = slotA(j)
        val jit = if (!calm && t > g0) (hash(i * 3 + (t / 40).toInt(), 11) - 0.5f) * 2 * cp else 0f
        when {
            t < g0 -> { val g = gatherAt(i, n, g0, t, a); tile(g[0], g[1], face(word, i), bladeSize + 0.1f * (1 - ramp(t, 0f, g0)), g[3], g[2], col, 0.2f) }
            t < tD -> tile(a.x + jit, a.y + jit * 0.5f, face(word, i), bladeSize, deg(-15f), 1f, col, 0.2f + 0.6f * cp)
            swing < 1 -> {
                val m = lpV(sa, sb, if (n > 1) i / (n - 1f) else 0.5f); val b = slotB(j)
                val p0 = if (swing < 0.5f) lpV(a, m, swing * 2) else lpV(m, b, swing * 2 - 1)
                tile(p0.x, p0.y, face(word, i), bladeSize, deg(lerp(-15f, 60f, swing)), 1f, col, 0.9f)
            }
        }
    }
    // Crackling while it charges; a glint runs along the blade once everything goes still.
    if (t > g0 && t < tD && !calm) {
        val a = slotA(0); val b = slotA(n - 1); val nb = 2 + (2 * cp).toInt()
        for (k in 0 until nb) jagA(a.x, a.y - 4 + k * 3, b.x, b.y - 4 + k * 3, 7, 4 + 5 * cp, k + 1 + (t / 40).toInt(), if (k % 2 == 1) WC.goldPale else col, (0.3f + 0.6f * cp) * (if (hash(k + (t / 40).toInt(), 13) > 0.3f) 1f else 0.2f), 1f + cp)
    }
    if (calm && t < tD) {
        val gl = (cp - 0.88f) / 0.12f; val p0 = lpV(slotA(n - 1), slotA(0), Ease.io(gl))
        val r = 2 + 7 * sin(PIf * gl)
        fill(star4(p0.x - 3, p0.y - 8, r, r * 0.25f, 0f), WC.white)
    }
    // The draw: a flash, a streak along the ground, the cut line glowing through the foe and flaring as the cut lands.
    val d0 = t - tD
    if (d0 in 0f..240f) env.fx.flash = max(env.fx.flash, 0.9f * (1 - d0 / 240))
    if (d0 in 0f..600f) {
        val k = 1 - d0 / 600
        jagA(4f, -40f, lastEdgeX + 120, -40f, 10, 6f, 9, col, 0.8f * k, 5 * k + 1)
        lineA(4f, -40f, lastEdgeX + 120, -40f, WC.white, k, 1.6f * k)
    }
    if (t >= tD + 50 && t < ht + 500) {
        val dh = t - ht; val flare = if (dh >= 0) sin(PIf * cl01(dh / 260)) else 0f; val fo = if (dh > 260) cl01((dh - 260) / 240) else 0f
        lineA(sa.x, sa.y, sb.x, sb.y, col, 0.6f * (1 - fo), 4 + 16 * flare)
        lineA(sa.x, sa.y, sb.x, sb.y, WC.white, 1 - fo, 1.6f + 6 * flare)
    }
    val dh = t - ht
    if (dh in 0f..300f) {
        env.fx.flash = max(env.fx.flash, 0.55f * (1 - dh / 300)); env.fx.shake += 8 * exp(-dh / 150)
        burst(fc.x, fc.y, dh / 300, 12, 50f, WC.goldPale, 31)
    }
    // The foe falls apart along the cut, then knits back.
    if (dh in 0f..450f) env.fx.cut = max(env.fx.cut, if (dh < 90) 10 * Q.o(dh / 90) else if (dh < 300) 10f else 10 * (1 - Q.io((dh - 300) / 150)))
    env.fx.dim = max(env.fx.dim, if (t < tD) 0.5f * Q.io(cp) else 0.5f * (1 - cl01((t - ht) / 300)))
    env.fx.hit(t, ht); env.fx.amp = 13f; env.fx.decay = 180f
    val dg = t - ht - 60
    if (dg in 0f..300f) {
        val p0 = lpV(hand, slotB(n - 1), Ease.io(dg / 300)); val r = 2 + 7 * sin(PIf * dg / 300)
        fill(star4(p0.x + 6, p0.y - 4, r, r * 0.25f, 0f), WC.white)
    }
    val dr = t - ht - 500
    if (dr in 0f..300f) lineA(lastEdgeX + 120, -48f, 4f, -48f, col, 0.5f * (1 - dr / 300), 2.4f)
    zapIfZ(env, word, dh)
}

/**
 * Name the sky: the letters float slowly up into the sky as Wren chants the word. A target burns brighter under the
 * foe and a star overhead pulses faster, until it fires a pulsing beam straight down that splits the ground.
 */
internal fun Gfx.nameTheSky(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val n = word.length; val g0 = c.ph[0]; val ch = c.ph[1]; val r = c.ph[2]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx; val fc = foeAt(env); val gy = 4f
    val cp = ramp(t, g0, tR); val rise = Ease.io(cl01(cp / 0.5f))
    val step = min(170f / n, 18f)
    val plate = min(.75f, step / 23f)
    for (i in 0 until n) {
        val home = V(rx - 70 + i * step, -150f)
        if (t < g0) { val g = gatherAt(i, n, g0, t, home); tile(g[0], g[1], face(word, i), plate, g[3], g[2], col, 0.3f) }
        else {
            val y = -150 - 170 * rise + sin(t * 0.006f + i) * 2
            tile(home.x + sin(t * 0.004f + i * 0.8f) * 3 * rise, y, face(word, i), plate, 0f, cl01((y + 250) / 70), col, 0.4f + 0.6f * rise)
        }
    }
    // Wren chants the word, a letter at a time.
    val fadeOut = ramp(t, tR + 200, tR + 600)
    val gap = min(17f, 165f / n); val glyph = min(21f, gap * 1.35f)
    val x0 = max(rx - (n - 1) * gap / 2, rx - 64f)
    if (fadeOut < 1) for (i in 0 until n) {
        val d = t - (g0 + ch * (0.34f + 0.52f * (if (n > 1) i / (n - 1f) else 0f)))
        if (d < 0) continue
        val a = cl01(d / 140) * (1 - fadeOut); val s = 1 + 0.5f * (1 - cl01(d / 260)); val x = x0 + i * gap
        glow(x, -126f, glyph * 0.9f, col, 0.45f * a)
        save(); translate(x, -126f); scale(s); alpha *= a
        text(face(word, i), 0f, 0f, glyph, if (d < 400) WC.white else WC.goldPale, WrenFonts.heading, 700, outline = WC.night, outlineWidth = glyph * 0.22f)
        restore()
    }
    // A star overhead pulses faster and faster.
    val sk = V(fc.x, -190f)
    if (t > g0 && t < tI) {
        val pulse = 0.5f + 0.5f * sin(t * 0.004f + cp * cp * 60); val rr = 1.2f + 3.6f * cp + 2.2f * cp * pulse
        glow(sk.x, sk.y, rr * 3.4f, WC.goldPale, 0.4f + 0.5f * pulse)
        fill(circle(sk.x, sk.y, rr), WC.white)
        if (cp > 0.6f) { val f = 6 + 36 * cl01((cp - 0.6f) / 0.4f) * (0.6f + 0.4f * pulse); lineA(sk.x - f, sk.y, sk.x + f, sk.y, WC.white, 0.8f, 1.1f); lineA(sk.x, sk.y - f * 0.7f, sk.x, sk.y + f * 0.7f, WC.white, 0.8f, 1.1f) }
    }
    // The beam, pulsing four times, and the shockwaves on the ground.
    val rp = ramp(t, tR, tI)
    val peaks = floatArrayOf(0.2f, 0.38f, 0.56f, 0.74f)
    var pulse = 0f
    peaks.forEach { pulse += exp(-((rp - it) / 0.035f).pow(2)) }
    if (t >= tR && t < tI) {
        val yb = lerp(sk.y, gy, Ease.o(cl01(rp / 0.08f))); val open = cl01((rp - 0.04f) / 0.08f); val close = 1 - cl01((rp - 0.86f) / 0.14f)
        val wd = (24 + 84 * open + 42 * pulse) * close * 0.5f
        round = false
        lineA(sk.x, sk.y - 30, sk.x, yb, col, 0.35f, wd * 2.1f)
        lineA(sk.x, sk.y - 30, sk.x, yb, WC.goldPale, 0.6f, wd * 1.45f)
        lineA(sk.x, sk.y - 30, sk.x, yb, WC.goldPale, 1f, wd)
        lineA(sk.x, sk.y - 30, sk.x, yb, WC.white, 1f, wd * 0.55f)
        round = true
        glow(sk.x, yb, wd * 1.1f + 4, WC.white, 0.95f * close)
        env.fx.flash = max(env.fx.flash, (0.12f + 0.3f * pulse) * close * open)
        env.fx.shake += (5 + 11 * pulse) * close
    }
    peaks.forEach { pk ->
        val d = t - (tR + r * pk)
        if (d in 0f..600f) { val rr = (70 + 440 * Q.o(d / 600)) * PX; stroke(ellipse(fc.x, gy, rr, rr * 0.2f), rgba(WC.goldPale, 1 - d / 600), 6 * PX) }
        env.fx.hit(t, tR + r * pk)
    }
    // Rubble thrown up as the ground splits.
    val bd = Board(env)
    if (t < tI + 500) for (j in 0 until 14) debris(bd, t, tR + r * (0.18f + 0.05f * j), 509 + (hash(j + 70, 11) - 0.5f) * 2 * min(320f, 40f + j * 24), 318f, (hash(j + 71, 11) - 0.5f) * 200, 220 + hash(j + 72, 11) * 220, 3f + j % 3, j)
    val ds = t - tI
    if (ds > 0) for (j in 0 until 8) {
        val q = ramp(t, tI, c.tEnd)
        glow(fc.x - 200 + j * 55 + hash(j, 5) * 14 + sin(ds * 0.002f + j) * 4, gy - 8 - q * 70 - hash(j, 6) * 14, 12 + q * 20, 0xFF6D6A85.toInt(), 0.5f * (1 - q) * cl01(ds / 300))
    }
    // The sky goes dark so the star shows; the foe is left scorched.
    env.fx.veil = max(env.fx.veil, if (t < tI) 0.7f * Q.io(cl01(cp / 0.6f)) else 0.7f * (1 - cl01((t - tI) / 1200)))
    env.fx.dim = max(env.fx.dim, if (t < tR) 0.25f * cp else if (t < tI) 0.25f else 0.25f * (1 - cl01((t - tI) / 1200)))
    if (t > tR + r * 0.2f) env.fx.char = max(env.fx.char, 0.5f * (1 - cl01((t - tI) / c.ph[3])))
    env.fx.amp = 9f; env.fx.decay = 200f
    zapIfZ(env, word, t - tR - r * 0.2f)
}

/** Name the sky's ground: the target burning under the foe, then the ground split open by the beam. */
internal fun Gfx.nameGround(env: Env, c: CastShape, t: Float) {
    val g0 = c.ph[0]; val r = c.ph[2]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val fc = foeAt(env); val gy = 4f
    val cp = ramp(t, g0, tR); val rp = ramp(t, tR, tI)
    // The target under the foe.
    val k = if (t < tI) Ease.io(cp) else 1 - ramp(t, tI, tI + 900)
    if (k > 0.01f) {
        fill(ellipse(fc.x, gy, 70f, 12f), rgba(col, 0.14f * k))
        stroke(ellipse(fc.x, gy, 70f, 12f), rgba(col, 0.3f + 0.7f * k), 1.5f + 1.5f * k)
        stroke(ellipse(fc.x, gy, 44f, 7.5f), rgba(WC.goldPale, k), 1.1f)
        val ticks = begin()
        for (j in 0 until 16) {
            val a = j * TAU / 16 + t * 0.0012f
            ticks.moveTo(fc.x + cos(a) * 53, gy + sin(a) * 9.1f); ticks.lineTo(fc.x + cos(a) * 61, gy + sin(a) * 10.5f)
        }
        stroke(ticks, rgba(col, k), 1.4f)
        save(); translate(fc.x, gy); scale(1f, 0.18f); fill(star4(0f, 0f, 28f, 7f, 0f), rgba(WC.goldPale, 0.8f * k)); restore()
        for (j in 0 until 7) { val q = mod(t * 0.0008f + hash(j, 11), 1f); fill(circle(fc.x + (hash(j, 12) - 0.5f) * 120, gy - q * 85, 1.3f), rgba(WC.goldPale, k * (1 - q))) }
    }
    // The ground splits, glowing, then cools.
    if (t >= tR + r * 0.15f) {
        val hw = 500 * Ease.o(cl01((rp - 0.15f) / 0.55f)); val cool = ramp(t, tI, c.tEnd); val th = 5 + 2 * (1 - cool)
        fun lens(w: Float, h: Float): Path { val p = begin(); p.moveTo(fc.x - w, gy); p.quadTo(fc.x, gy + h * 2, fc.x + w, gy); p.quadTo(fc.x, gy - h * 2, fc.x - w, gy); p.close(); return p }
        fill(lens(hw, th), 0xFF3A1E33.toInt())
        fill(lens(hw, th), rgba(0xFFFF9A5C.toInt(), 1 - cool))
        fill(lens(hw * 0.8f, th * 0.4f), rgba(WC.goldPale, 1 - cool))
    }
}

/**
 * Galaxy: the letters spin up to a blur and crush into a black hole. It glides into the foe and swallows it, then
 * collapses to a point of light that whites out the screen, and shockwaves ripple across the field.
 */
internal fun Gfx.galaxy(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    if (layer != "front") return
    val n = word.length; val g0 = c.ph[0]; val ch = c.ph[1]; val tR = c.tR; val tI = c.tI
    val col = TIERS[c.tierIdx].color; val rx = env.sk.rx; val fc = foeAt(env)
    // The hole reaches the foe as the release ends and collapses; the blast lands 800 ms later.
    val cp = ramp(t, g0, tR); val rp = ramp(t, tR, tI); val dI = t - tI; val fx = env.fx
    val hc = V(lerp(rx, env.edgeX, 0.35f), -150f); val start = V(rx + 12, -92f)
    val glide = Q.io(rp)
    val hp = if (t < tR) hc else lpV(hc, fc, glide)
    var rh = 24 * PX * Q.o(cl01((cp - 0.5f) / 0.3f)) * (1 + 0.07f * sin(t * 0.012f))
    if (t >= tR) rh = (24 + 6 * rp) * PX * (1 + 0.07f * sin(t * 0.012f))
    if (dI >= 0) rh = 30 * PX * (1 - Q.io(cl01(dI / 350)))
    val sq = if (cp < 0.5f) 1 - 0.7f * Ease.io(cp / 0.5f) else 0.3f * (1 - Ease.io(cl01((cp - 0.5f) / 0.1f)))
    val cg = lpV(start, hc, Ease.io(cl01(cp / 0.5f)))
    for (i in 0 until n) {
        val k = i / 2; val base = (i % 2) * PIf - k * 0.7f
        val a = base + 0.003f * t + 0.00003f * max(0f, t - g0).pow(2); val r = (20f + k * 12) * sq
        val f = V(cg.x + cos(a) * r * 1.25f, cg.y + sin(a) * r * 0.6f)
        val eat = g0 + ch * (0.55f + 0.05f * (if (n > 1) i / (n - 1f) else 0f))
        if (t < g0) { val g = gatherAt(i, n, g0, t, f); tile(g[0], g[1], face(word, i), 0.85f, g[3], g[2], col, 0.3f) }
        else if (t < eat) tile(f.x, f.y, face(word, i), 0.4f + 0.6f * sq, sin(a) * 0.5f, 1f, col, 0.5f + 0.5f * cp)
    }
    val spd = 0.003f + 0.00006f * max(0f, t - g0)
    if (t > g0 && t < g0 + ch * 0.6f) {
        val blur = cl01((spd - 0.01f) / 0.04f) * 0.5f
        if (blur > 0.01f) for (kk in intArrayOf(0, max(1, (n - 1) / 2))) {
            val rr = (20f + kk * 12) * sq
            stroke(ellipse(cg.x, cg.y, rr * 1.25f, rr * 0.6f), rgba(col, blur), 6f)
            stroke(ellipse(cg.x, cg.y, rr * 1.25f, rr * 0.6f), rgba(WC.goldPale, blur), 1.4f)
        }
    }
    // Rubble drifts toward the hole as it glides.
    if (t >= tR && t < tI) for (j in 0 until 12) {
        val ph = mod(t * 0.0006f + hash(j, 40), 1f)
        val from = V(rx - 60 + hash(j, 41) * (env.edgeX + 200 - rx), hash(j, 42) * 10)
        val p0 = lpV(from, hp, Ease.io(ph))
        fill(circle(p0.x + sin(ph * 9 + j) * (1 - ph) * 20, p0.y, 1.6f + j % 3), rgba(0xFF4A3F6B.toInt(), sin(PIf * ph)))
    }
    if (rh > 0.3f && dI < 350) {
        val tilt = deg(-12f)
        glow(hp.x, hp.y, rh * 3.4f, WC.lilac, 0.7f)
        save(); translate(hp.x, hp.y); rotate(tilt)
        begin(); ellipseArc(0f, 0f, rh * 2.7f, rh * 0.75f, PIf, TAU); stroke(path, rgba(WC.lilac, 0.75f), rh * 0.45f)
        restore()
        fill(circle(hp.x, hp.y, rh), 0xFF05030A.toInt())
        stroke(circle(hp.x, hp.y, rh), WC.goldPale, 1.2f)
        save(); translate(hp.x, hp.y); rotate(tilt)
        for (j in 0 until 8) {
            val a0 = j * PIf / 8; val br = 0.5f + 0.5f * sin(j * 1.3f - t * 0.02f)
            begin(); ellipseArc(0f, 0f, rh * 2.7f, rh * 0.75f, a0, a0 + PIf / 8 + 0.02f)
            stroke(path, rgba(if (j % 2 == 1) WC.lilac else WC.gold, 0.45f + 0.55f * br), rh * 0.45f)
        }
        begin(); ellipseArc(0f, 0f, rh * 2.5f, rh * 0.62f, 0f, PIf); stroke(path, rgba(WC.goldPale, 0.9f), rh * 0.12f)
        for (j in 0 until 14) {
            val ph = mod(t * 0.0005f + hash(j, 3), 1f); val rr = lerp(rh * 5.5f, rh * 1.1f, ph); val a = hash(j, 4) * TAU + t * 0.003f * (1 + 3 * ph)
            fill(circle(cos(a) * rr, sin(a) * rr * 0.32f, 1f + 0.9f * (1 - ph)), rgba(if (j % 3 == 0) WC.lilac else WC.goldPale, sin(PIf * ph)))
        }
        restore()
    }
    if (dI >= 0 && dI < 480) {
        val gg = cl01(dI / 350); val fl = if (dI < 350) 7 + 35 * gg else 42 + 180 * cl01((dI - 350) / 130)
        fill(circle(fc.x, fc.y, 1.4f + 2.8f * gg), WC.white)
        lineA(fc.x - fl, fc.y, fc.x + fl, fc.y, WC.white, 1f, 1.8f)
        lineA(fc.x, fc.y - fl * 0.6f, fc.x, fc.y + fl * 0.6f, WC.white, 1f, 1.8f)
    }
    // It swallows the foe: stretched toward the hole, pulled in and twisted down to nothing.
    if (t >= tR && dI < 800) {
        val ang = atan2(hp.y - fc.y, hp.x - fc.x)
        var pos = fc; var spa = 1f; var spe = 1f; var tw = 0f; var op = 1f
        when {
            rp < 0.25f -> tw = sin(t * 0.05f) * 3 * (rp / 0.25f)
            rp < 0.6f -> { val q = Q.io((rp - 0.25f) / 0.35f); spa = 1 + 2.4f * q; spe = 1 - 0.6f * q; pos = lpV(fc, hp, 0.35f * q); tw = sin(t * 0.05f) * 2 }
            rp < 0.85f -> { val q = Q.i((rp - 0.6f) / 0.25f); spa = 3.4f - 3.2f * q; spe = 0.4f - 0.38f * q; pos = lpV(lpV(fc, hp, 0.35f), hp, q); tw = 120 * q; op = 1 - q * q }
            else -> op = 0f
        }
        if (dI >= 0) op = 0f
        fx.foeX = pos.x - fc.x; fx.foeY = pos.y - fc.y; fx.stretchAng = ang; fx.stretchA = spa; fx.stretchE = spe; fx.twist = deg(tw); fx.foeAlpha = min(fx.foeAlpha, op)
    }
    if (dI >= 0) fx.flash = max(fx.flash, if (dI < 350) 0f else if (dI < 480) (dI - 350) / 130 else if (dI < 820) 1f else 1 - cl01((dI - 820) / 480))
    val dr = dI - 800
    if (dr >= 0) {
        for (j in 0 until 4) {
            val q = (dr - j * 180) / 1400
            if (q < 0 || q >= 1) continue
            ringA(fc.x, fc.y, (20 + 760 * Q.o(q)) * PX, if (j % 2 == 1) col else WC.goldPale, 1 - q, (7 * (1 - q) + 1) * PX)
        }
        fx.shake += 12 * exp(-dr / 450)
        fx.char = max(fx.char, 0.5f * (1 - cl01(dr / 1600)))
    } else if (dI >= 350) fx.shake += 3
    fx.dim = max(fx.dim, if (t < tR) 0.35f * Q.io(cp) else if (dI < 800) 0.35f else 0.35f * (1 - cl01((dI - 800) / 800)))
    fx.shake += if (t > g0 && t < tR) cp else if (t >= tR && t < tI) 2 + 4 * rp else 0f
    fx.hit(t, tI + 800); fx.amp = 16f; fx.decay = 400f
    zapIfZ(env, word, dr)
}

/** Galaxy's ground: ripples running out across the field from the blast. */
internal fun Gfx.galaxyGround(env: Env, c: CastShape, t: Float) {
    val dr = t - c.tI - 800
    if (dr < 0) return
    val b = Board(env); val col = TIERS[c.tierIdx].color
    val amp = 7 * exp(-dr / 700); val a = 0.55f * exp(-dr / 900)
    if (a < 0.02f) return
    for (j in 0 until 4) {
        val y0 = 322f + j * 20; val p = begin(); var x = -24f
        while (x <= 664f) {
            val dist = abs(x - 509f)
            val y = b.y(y0 + amp * sin(dist * 0.06f - dr * 0.02f) * (if (dist < dr * 0.7f) 1f else 0f))
            if (x == -24f) p.moveTo(b.x(x), y) else p.lineTo(b.x(x), y)
            x += 16
        }
        stroke(p, rgba(col, a), 2 * PX)
    }
}
