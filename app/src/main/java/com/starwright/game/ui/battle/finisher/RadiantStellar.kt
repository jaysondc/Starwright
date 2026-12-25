@file:Suppress("LocalVariableName", "NAME_SHADOWING")

package com.starwright.game.ui.battle.finisher

import com.starwright.game.ui.art.wren.WC
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Finishers for Radiant and Stellar words.
 *
 * Converted from design/finishers, where the choreography was worked out and approved: times are scene time, and the
 * numbers match the design board.
 */

/** Thousand lanterns: the lights come back one at a time, then by the hundred, and all fire at once. */
internal fun Kit.radiant(): Finisher {
    val fire = 4080.0
    val hit = 4640.0
    val go = hit + 190.0
    val n = letters.size
    val col = GO[3]
    val WARM = 0xFFB25E.rgb
    val pose = wren(listOf(
        k(0.0), k(560.0, "hy" to -46.0, "sa" to 0.04, "eyes" to "closed", "bx" to -26.0, "by" to -44.0), k(860.0, "hy" to -58.0, "sq" to 1.02),
        k(980.0, "hy" to -34.0, "sq" to 0.97, "eyes" to "closed", e = "i"), k(1300.0, "sq" to 1.0), k(2000.0, "eyes" to "calm", "look" to 0.1),
        k(2500.0, "hx" to 22.0, "hy" to -66.0, "sa" to 0.02, "sg" to 0.24, "bx" to -32.0, "by" to -60.0, "lift" to 0.5, "toe" to 0.6, "head" to -0.08, "eyes" to "closed"),
        k(3560.0, "lift" to 0.9, "toe" to 1.0, "flare" to 0.3), k(3860.0, "eyes" to "focus", "lift" to 0.6),
        k(fire, "x" to WX + 8.0, "hx" to 34.0, "hy" to -46.0, "sa" to 1.35, "sg" to 0.3, "lean" to 0.14, "toe" to 0.0, "bx" to -34.0, "by" to -48.0, "flare" to 0.6, "lift" to 0.8, e = "o"),
        k(go), k(go + 160.0, "lean" to -0.05, "lift" to 1.0, "flare" to 0.9, e = "o"),
        k(go + 900.0, "x" to WX, "hx" to 28.0, "hy" to -34.0, "sa" to 0.085, "sg" to 0.32, "lean" to 0.0, "bx" to -19.0, "by" to -33.0, "flare" to 0.0, "lift" to 0.1, "eyes" to "calm"),
        k(go + 1500.0, "head" to -0.12, "look" to 0.5, "bx" to -8.0, "by" to -56.0), k(go + 1650.0, "mouth" to "o", "sq" to 1.03),
        k(go + 1800.0, "mouth" to "soft", "sq" to 1.0, "head" to 0.0), k(go + 2100.0, "bx" to -19.0, "by" to -33.0, "mouth" to "flat"),
    ))
    val cam = camera(listOf(
        k(980.0, "x" to -50.0, "y" to -120.0, "z" to 1.35), k(1500.0, "x" to -46.0, "y" to -130.0, "z" to 1.35), k(2500.0, "x" to 0.0, "y" to -210.0, "z" to 0.86),
        k(3700.0, "x" to 8.0, "y" to -330.0, "z" to 0.6), k(fire, "x" to 8.0, "y" to -330.0, "z" to 0.6), k(hit, "x" to 60.0, "y" to -170.0, "z" to 0.98, e = "i"), k(go),
        k(go + 220.0, "x" to 20.0, "y" to -290.0, "z" to 0.68, e = "o"), k(go + 900.0, "x" to 0.0, "y" to -260.0, "z" to 0.75),
        k(go + 1500.0, "x" to -44.0, "y" to -120.0, "z" to 1.35), k(go + 1850.0, "x" to -44.0, "y" to -120.0, "z" to 1.35),
    ) + home(go + 2500.0))
    // Lantern i: the word's own letters first, then the crowd, far ones first in the drawing order.
    val lamps = lanterns()
    fun lantern(g: Pen, x: Double, y: Double, z: Double, lit: Double, ang: Double, ch: String?, a: Double) {
        g.save()
        g.alpha *= a
        g.translate(x, y)
        g.rotate(ang)
        g.scale(z, z)
        if (lit > 0.01) { glow(g, 0.0, 0.0, 44.0 + 14.0 * lit, WARM, 0.55 * minOf(1.4, lit)) }
        g.ink(mixHex(0x2A1D33.rgb, 0xFF9A5C.rgb, minOf(1.0, lit)))
        rrect(g, -11.0, -14.0, 22.0, 27.0, 8.0)
        g.fill()
        g.ink(mixHex(0x2A1D33.rgb, 0xFFE3A6.rgb, minOf(1.0, lit)))
        rrect(g, -7.0, -11.0, 14.0, 21.0, 6.0)
        g.fill()
        if (lit > 1.05) {
            g.ink(0xFFFFFF.rgb)
            rrect(g, -5.0, -9.0, 10.0, 17.0, 5.0)
            g.fill()
        }
        g.ink(0x6B3F2A.rgb)
        g.fillRect(-7.0, -17.0, 14.0, 4.0)
        g.fillRect(-7.0, 12.0, 14.0, 3.0)
        if (ch != null) {
            g.ink(0x2A1524.rgb)
            label(g, ch)
        }
        g.restore()
    }
    fun beam(g: Pen, x: Double, y: Double, u: Double, d: Double, w: Double) {
        // from a lantern to him: grows out, holds
        val e = EASE.i(minOf(1.0, u))
        val tx = FX
        val ty = mid
        val hx = lerp(x, tx, e)
        val hy = lerp(y, ty, e)
        val nx = -(ty - y)
        val ny = tx - x
        val q = nz(hypot(nx, ny))
        val k = w * d
        g.begin()
        g.moveTo(x, y)
        g.lineTo(hx + nx / q * k, hy + ny / q * k)
        g.lineTo(hx - nx / q * k, hy - ny / q * k)
        g.close()
        g.fill()
        if (e > 0.02 && e < 1.0) {
            circle(g, hx, hy, k * 1.5)
            g.fill()
        }
    }
    val end = go + 2500.0
    fun frame(g: Pen, u: Double) {
        impact(g, u, T3(0xFF8A3D.rgb, 0xFFF4D6.rgb, 0x2B0B12.rgb), T3(0x1B070D.rgb, 0xFF8A3D.rgb, 0xFFF4D6.rgb)) { q, m ->
            wedges(q, 195.0, 452.0, 64, 70.0, 23, m.ink, 0.042)
            wedges(q, 195.0, 452.0, 34, 190.0, 24, (if (m.first) 0x2B0B12.rgb else 0xFFF4D6.rgb), 0.028)
            jag(q, 195.0, 452.0, 214.0, 19, 25, (if (m.first) 0x2B0B12.rgb else 0xFF8A3D.rgb))
            jag(q, 195.0, 452.0, 184.0, 19, 26, (if (m.first) 0xFFF4D6.rgb else 0xFFF4D6.rgb))
            q.save()
            q.translate(195.0, 588.0)
            q.scale(1.75, 1.75)
            foe(q, x = 0.0, y = 0.0, r = -0.12, sy = 1.05, tint = 0x1B070D.rgb, fit = true, centre = true)
            q.restore()
            for (i in 0 until 26) {
                val a = i.d / 26.0 * TAU + 0.1
                val r = 330.0 + 90.0 * hash(i, 27)
                lantern(q, 195.0 + cos(a) * r * 0.62, 452.0 + sin(a) * r, 1.2 + hash(i, 28), 1.2, a + PI / 2, null, 1.0)
            }
        }
    }
    fun draw(g: Pen, s: Double, T: Double) {
        val crowd = ramp(s, 2300.0, 3500.0)
        val after = s >= go
        val out = 1.0 - 0.75 * bump(s, 900.0, 500.0)
        stage(g, s, T, cam, end, col, stars = 0.5 * out, shake = shakeAt(s, go, 720.0, 11.0) + (if (s > fire && s < hit) 2.5 else 0.0), warm = 0.26 * crowd * (1.0 - ramp(s, go + 500.0, go + 1500.0))) { c, k ->
            val hush = EASE.s(ramp(s, 3700.0, 3950.0)) * (if (after) 0.0 else 1.0)
            val done = ramp(s, go, go + 1500.0)
            fun put(q: Lantern) {
                var lit = EASE.b(ramp(s, q.on, q.on + 240.0))
                if (s < q.on - 60.0 && !q.own) { return }
                var x = q.x
                var y = q.y + 5.0 * sin(s * 0.0016 + q.i)
                var ang = 0.06 * sin(s * 0.002 + q.i * 2.0)
                var a = (if (q.own) 1.0 else ramp(s, q.on - 60.0, q.on + 160.0))
                val z = q.d
                ang = lerp(ang, atan2(mid - y, FX - x) - PI / 2, hush * 0.85)
                lit += 0.35 * hush
                if (after) {
                    val dx = x - FX
                    val dy = y - mid
                    val r = nz(hypot(dx, dy))
                    val p = EASE.o(ramp(s, go, go + 600.0)) * 90.0 * (300.0 / (r + 160.0))
                    x += dx / r * p
                    y += dy / r * p - 190.0 * done * done
                    ang += 0.5 * sin(s * 0.012 + q.i) * (1.0 - done)
                    if (q.i != keeper) { a *= 1.0 - ramp(s, go + 450.0 + 700.0 * hash(q.i, 66), go + 1000.0 + 700.0 * hash(q.i, 66)) } else {
                        x = lerp(x, WX + 58.0, EASE.io(done))
                        y = lerp(y, -112.0, EASE.io(done))
                        lit *= 1.0 - ramp(s, go + 1650.0, go + 1740.0)
                        a = 1.0 - ramp(s, go + 1950.0, go + 2250.0)
                    }
                }
                if (q.own && s < q.on + 240.0) {
                    val p = lettersUp(q.i, s, P2(q.x, q.y))
                    if (s < q.on) {
                        plate(g, p.v0, p.v1, letters[q.i], p.v2, p.v3, null, 1.0 - 0.7 * bump(s, 900.0, 620.0))
                        return
                    }
                    x = p.v0
                }
                lantern(g, x, y, z, lit, ang, (if (q.own) letters[q.i] else null), a)
            }
            lamps.forEach { q ->
                if (q.d < 0.72) { put(q) }
            }
            if (!after) {
                val q = ramp(s, hit, go)
                val t = ramp(s, 1900.0, 3600.0)
                foe(g, x = FX, r = -0.05 * hush, sx = (1.0 - 0.08 * q) * (if (bump(s, 2500.0, 700.0) > 0.5) -1.0 else 1.0), sy = 1.0 + 0.05 * q, rim = mixHex(col, WARM, t), rk = 0.85 * k, tint2 = 0xFFF4D6.rgb, k = q * 0.95)
            }
            lamps.forEach { q ->
                if (q.d >= 0.72) { put(q) }
            }
            wrenAt(g, pose, s)
            val tap = ramp(s, 980.0, 1500.0)
            if (tap > 0.0 && tap < 1.0) { ring(g, WX + 30.0, 0.0, 260.0 * EASE.o(tap), 4.0 * (1.0 - tap) + 0.5, WARM, 1.0 - tap, 0.2) }
            if (s > fire && !after) {
                val slow = ramp(s, hit, go)
                listOf(T3(1.0, col, 7.5), T3(0.95, 0xFFE9B8.rgb, 3.6)).forEach { v ->
                    g.ink(rgba(v.v1, v.v0))
                    lamps.forEach { q ->
                        val u = (s - fire - 190.0 * hash(q.i, 67)) / 340.0
                        if (u > 0.0) { beam(g, q.x, q.y, u, 0.45 + q.d * 0.6, v.v2) }
                    }
                }
                val r = ramp(s, hit - 160.0, hit)
                if (r > 0.0) {
                    glow(g, FX, mid, 130.0 + 90.0 * slow, WARM, r)
                    jag(g, FX, mid, 34.0 * r + 60.0 * slow, 14, floor(s / 12.0).toInt(), 0xFFFFFF.rgb)
                    ring(g, FX, mid, 60.0 + 170.0 * slow, 5.0, 0xFFFFFF.rgb, (if (slow > 0.0) 1.0 - 0.6 * slow else 0.0))
                    if (slow > 0.0) { rubble(g, FX, slow, 7.0, 14, 45) }
                }
            }
            if (after) { burst(g, FX, mid, ramp(s, go, go + 1450.0), 250.0, col, 51) }
            val puff = ramp(s, go + 1660.0, go + 2200.0)
            if (puff > 0.0 && puff < 1.0) {
                for (i in 0 until 3) {
                    circle(g, WX + 62.0 + 10.0 * puff * i, -122.0 - 40.0 * puff - i * 9.0, 4.0 + 9.0 * puff)
                    g.ink(rgba(0xB9BEDF.rgb, 0.4 * (1.0 - puff)))
                    g.fill()
                }
            }
            rise(g, FX, s, go + 2250.0)
        }
    }
    return Finisher("radiant", 3, go + 3300.0, end, listOf(Hit(hit, 560.0, 1200.0, 0.158, ::frame)), ::draw)
}

// Lantern i: the word's own letters first, then the crowd, far ones first in the drawing order.
// from a lantern to him: grows out, holds
internal fun Kit.nebula(g: Pen, col: Int, t: Double) {
    val q = g.linear(0.0, 0.0, 0.0, H)
    q.stop(0.0, 0x05030F.rgb)
    q.stop(0.55, 0x120A2C.rgb)
    q.stop(1.0, 0x1D1246.rgb)
    g.ink(q)
    g.cover()
    glow(g, 60.0, 210.0, 260.0, col, 0.2)
    glow(g, 350.0, 420.0, 240.0, 0xFF6B7A.rgb, 0.1)
    stars(g, 130, 31, t, 1.0)
}
// The world from above, on its night side. hot lights the spot a finisher hit.
internal fun Kit.world(g: Pen, cy: Double, t: Double, hot: ((Pen, Double, Double) -> Unit)?) {
    val x = 195.0
    val r = 560.0
    glow(g, x, cy, r + 90.0, 0x7FB4FF.rgb, 0.4)
    circle(g, x, cy, r)
    g.ink(0x1B2A66.rgb)
    g.fill()
    g.save()
    circle(g, x, cy, r)
    g.clip()
    g.ink(0x2C4A8C.rgb)
    listOf(P4(-170.0, 70.0, 150.0, 38.0), P4(120.0, 50.0, 190.0, 46.0), P4(-10.0, 130.0, 240.0, 40.0), P4(230.0, 150.0, 130.0, 30.0)).forEach { b ->
        g.begin()
        g.ellipse(x + b.v0, cy - r + b.v1, b.v2, b.v3, 0.05, 0.0, TAU)
        g.fill()
    }
    for (i in 0 until 26) {
        g.ink(rgba(WC.gold, 0.85))
        circle(g, x - 190.0 + 380.0 * hash(i, 81), cy - r + 42.0 + 130.0 * hash(i, 82), 1.1 + hash(i, 83))
        g.fill()
    }
    g.pen(rgba(0xFFFFFF, 0.34))
    g.round = true
    for (i in 0 until 12) {
        g.lineWidth = 5.0 + 7.0 * hash(i, 84)
        val cx = x - 240.0 + 480.0 * hash(i, 85) + t * 0.004
        val y = cy - r + 30.0 + 150.0 * hash(i, 86)
        g.begin()
        g.moveTo(cx, y)
        g.quadTo(cx + 45.0, y - 10.0, cx + 60.0 + 70.0 * hash(i, 87), y)
        g.stroke()
    }
    if (hot != null) { hot(g, x + 22.0, cy - r + 62.0) }
    g.restore()
    g.pen(rgba(0xBFE6FF, 0.75))
    g.lineWidth = 3.0
    g.begin()
    g.arc(x, cy, r + 1.0, PI * 1.1, PI * 1.9)
    g.stroke()
}

/** Meteor catch: spinning in space, she hooks a meteor, whirls into a blur, and hurls it back at the world. */
internal fun Kit.stellar(): Finisher {
    val leap = 1080.0
    val spc = 1960.0
    val grab = 2760.0
    val thr = 4300.0
    val loose = 4130.0
    val back = 4740.0
    val hit = 5060.0
    val go = hit + 190.0
    val n = letters.size
    val col = GO[4]
    fun rock(g: Pen, x: Double, y: Double, r: Double, rot: Double, tail: P2?, heat: Double) {
        if (tail != null) {
            val (tx, ty) = tail
            val L = nz(hypot(tx, ty))
            val nx = -ty / L
            val ny = tx / L
            listOf(T4(1.25, 1.0, col, 0.55), T4(0.95, 0.75, 0xFF9AD0.rgb, 0.7), T4(0.6, 0.5, 0xFFF4D6.rgb, 0.9)).forEach { q ->
                val a = g.linear(x, y, x + tx * q.v1, y + ty * q.v1)
                a.stop(0.0, rgba(q.v2, q.v3))
                a.stop(1.0, rgba(q.v2, 0.0))
                g.ink(a)
                g.begin()
                g.moveTo(x + nx * r * q.v0, y + ny * r * q.v0)
                g.quadTo(x + nx * r * q.v0 * 0.8 + tx * 0.4, y + ny * r * q.v0 * 0.8 + ty * 0.4, x + tx * q.v1, y + ty * q.v1)
                g.quadTo(x - nx * r * q.v0 * 0.8 + tx * 0.4, y - ny * r * q.v0 * 0.8 + ty * 0.4, x - nx * r * q.v0, y - ny * r * q.v0)
                g.arc(x, y, r * q.v0, atan2(-ny, -nx), atan2(ny, nx), sin(atan2(ty, tx)) > 0.0)
                g.fill()
            }
        }
        glow(g, x, y, r * 2.0, col, 0.55)
        g.save()
        g.translate(x, y)
        g.rotate(rot)
        g.scale(r / 40.0, r / 40.0)
        g.begin()
        for (i in 0 until 12) {
            val a = i.d / 12.0 * TAU
            val q = 40.0 * (0.88 + 0.2 * hash(i, 91))
            if (i != 0) { g.lineTo(cos(a) * q, sin(a) * q) } else { g.moveTo(cos(a) * q, sin(a) * q) }
        }
        g.close()
        g.ink(mixHex(0x5B4A86.rgb, 0xFFB3C7.rgb, heat))
        g.fill()
        g.save()
        g.clip()
        g.rotate(-rot)
        g.ink(mixHex(0x443668.rgb, 0xFF7FA0.rgb, heat))
        circle(g, 14.0, 14.0, 36.0)
        g.fill()
        g.ink(mixHex(0x7C68AE.rgb, 0xFFE9B8.rgb, heat))
        circle(g, -20.0, -22.0, 15.0)
        g.fill()
        g.restore()
        g.ink(mixHex(0x372B57.rgb, 0xE0567C.rgb, heat))
        listOf(P3(-12.0, 8.0, 8.0), P3(12.0, -10.0, 6.0), P3(16.0, 16.0, 5.0), P3(-20.0, -14.0, 5.0), P3(2.0, 26.0, 4.0)).forEach { c ->
            g.begin()
            g.ellipse(c.v0, c.v1, c.v2, c.v2 * 0.8, 0.3, 0.0, TAU)
            g.fill()
        }
        g.restore()
    }
    val pose = wren(listOf(
        k(0.0), k(500.0, "eyes" to "focus"),
        k(900.0, "kneel" to 0.75, "sq" to 0.88, "lean" to 0.05, "hx" to 24.0, "hy" to -30.0, "sa" to -0.3, "bx" to -30.0, "by" to -22.0, "flare" to 0.2, "charge" to 0.7, "tier" to 4.0, "tint" to 0.7),
        k(leap - 30.0, "sq" to 0.82),
        k(leap + 90.0, "kneel" to 0.0, "sq" to 1.22, "y" to -140.0, "hx" to 17.0, "hy" to -80.0, "sa" to 0.02, "sg" to 0.24, "bx" to -14.0, "by" to -20.0, "lean" to 0.0, "lift" to 0.0, e = "i"),
        k(leap + 330.0, "y" to -1500.0, e = "l"),
    ))
    // In space she is posed around her own feet and placed by hand. The staff is drawn from her hands to the meteor.
    val sp = wren(listOf(
        k(spc, "x" to 0.0, "sq" to 1.1, "tier" to 4.0, "tint" to 0.6, "charge" to 0.5, "eyes" to "focus", "lift" to 0.3),
        k(spc + 420.0, "sq" to 1.0, "lift" to 1.0, "toe" to 1.0, "eyes" to "open"), k(grab - 200.0, "eyes" to "focus"), k(grab + 160.0, "charge" to 1.0, "flare" to 0.8), k(thr),
        k(thr + 140.0, "lean" to 0.2, "flare" to 0.5, e = "o"), k(back, "lean" to 0.12, "lift" to 0.7, "flare" to 0.3),
        k(go + 300.0, "sa" to 0.3, "hx" to 28.0, "hy" to -40.0, "lean" to 0.0, "eyes" to "calm", "bx" to -24.0, "by" to -36.0, "sq" to 1.0, "charge" to 0.0, "tint" to 0.0, "lift" to 0.8, "flare" to 0.1),
        k(go + 1500.0),
    ))
    val land = wren(listOf(
        k(go + 1500.0, "y" to -420.0, "toe" to 1.0, "lift" to 1.0, "flare" to 0.8, "eyes" to "closed", "bx" to -32.0, "by" to -56.0),
        k(go + 2150.0, "y" to 0.0, "sq" to 0.97, e = "o"), k(go + 2350.0, "sq" to 1.0, "toe" to 0.0, "lift" to 0.2, "flare" to 0.0, "bx" to -19.0, "by" to -33.0),
        k(go + 2700.0, "eyes" to "calm", "lift" to 0.0),
    ))
    val cam = camera(listOf(
        k(leap - 40.0, "x" to -70.0, "y" to -90.0, "z" to 1.45), k(leap + 60.0, "x" to -70.0, "y" to -150.0, "z" to 1.3),
        k(leap + 330.0, "x" to -60.0, "y" to -1500.0, "z" to 1.0, e = "l"), k(spc), k(back, "x" to 36.0, "y" to -200.0, "z" to 1.0, e = "l"),
        k(hit, "x" to 20.0, "y" to -210.0, "z" to 0.98), k(go), k(go + 120.0, "x" to 0.0, "y" to -300.0, "z" to 0.7, e = "o"),
        k(go + 1500.0, "x" to 0.0, "y" to -190.0, "z" to 1.0), k(go + 2300.0, "x" to 0.0, "y" to -170.0, "z" to 1.02),
    ) + home(go + 3050.0))
    /* The swing. She is already turning when the meteor comes past. Hooking it whips her into a blur at once.
          Then the axis tips until she wheels head over heels, and she comes out of the blur to let go.
          a is how far round it is, k how open the circle looks (1 = facing us), psi its tilt, w how far it has tipped, rb how far her body has wheeled. */
    val REACH = 152.0
    val SC = 1.2
    val HOOK = 27.0
    val PHI = 0.41
    fun ringAt(q: Swing, a: Double, r: Double): P3 {
        val x = cos(a) * r
        val y = sin(a) * r * q.k
        val c = cos(q.psi)
        val n = sin(q.psi)
        return P3(x * c - y * n, x * n + y * c, sin(a) * sqrt(1.0 - q.k * q.k))
    }
    fun swing(s: Double): Swing {
        val q = Swing(cy = lerp(960.0, 405.0, EASE.o(ramp(s, spc, spc + 480.0))) + 4.0 * sin(s * 0.004) * (1.0 - ramp(s, grab - 300.0, grab)), psi = -0.3, k = 0.36, a = 0.0, w = 0.0, rb = 0.0, turn = 0.0)
        if (s < grab) {
            q.a = -TAU * (grab - s) / 640.0
            q.turn = -q.a / TAU
        } else if (s < loose) {
            q.a = (s - grab) * 0.07
            q.w = EASE.s(ramp(s, grab + 720.0, grab + 1130.0))
            q.k = lerp(0.36, 1.0, q.w)
            q.psi = lerp(-0.3, 0.24, ramp(s, grab, grab + 900.0)) * (1.0 - q.w)
        } else if (s < thr) {
            q.k = 1.0
            q.psi = 0.0
            q.w = 1.0
            q.a = PHI - 2.5 * (1.0 - ramp(s, loose, thr))
            q.rb = q.a - PHI
        } else {
            q.k = 1.0
            q.psi = 0.0
            q.a = PHI + 1.0 * EASE.o(ramp(s, thr, thr + 220.0))
        }
        q.p = ringAt(q, q.a, REACH)
        q.x = 195.0 + q.p.v0
        q.y = q.cy + q.p.v1
        q.near = q.p.v2 >= -0.12
        q.z = 1.0 + 0.3 * q.p.v2
        return q
    }
    fun holdOn(s: Double) = gripping(sp, back) { swing(it) }
    fun pole(g: Pen, q: Swing): P2 {
        fun at(d: Double) = P2(195.0 + q.p.v0 * d, q.cy + q.p.v1 * d)
        val a = at(0.02)
        val b = at(1.0 - HOOK / REACH)
        g.pen(wood)
        g.round = true
        g.lineWidth = 4.2
        g.begin()
        g.moveTo(a.v0, a.v1)
        g.lineTo(b.v0, b.v1)
        g.stroke()
        return b
    }
    fun poleStar(g: Pen, b: P2, s: Double) {
        glow(g, b.v0, b.v1, 26.0, WC.goldPale, 0.9)
        g.save()
        g.translate(b.v0, b.v1)
        g.rotate(s * 0.004)
        g.scale(1.5, 1.5)
        g.ink(WC.gold)
        g.pen(WC.goldPale)
        g.lineWidth = 1.0
        staffStar(g)
        g.restore()
    }
    // One half of a blurred ring: the far half goes behind her, the near half in front.
    fun band(g: Pen, q: Swing, r: Double, near: Boolean, w: Double, c: Int, a: Double, from: Double? = null, len: Double = 0.0) {
        g.pen(rgba(c, a))
        g.lineWidth = w
        g.round = (if (from == null) false else true)
        g.begin()
        val a0 = (if (near) 0.0 else PI)
        if (from == null) { g.ellipse(195.0, q.cy, r, r * q.k, q.psi, a0, a0 + PI) } else {
            var hit = false
            for (i in 0..14) {
                val an = from - len * i / 14.0
                val m = ringAt(q, an, r)
                if (mod(an, TAU) < PI != near) {
                    hit = false
                    continue
                }
                if (hit) { g.lineTo(195.0 + m.v0, q.cy + m.v1) } else { g.moveTo(195.0 + m.v0, q.cy + m.v1) }
                hit = true
            }
        }
        g.stroke()
    }
    fun smearRing(g: Pen, q: Swing, s: Double, near: Boolean, u: Double) {
        band(g, q, REACH, near, 62.0, col, 0.42)
        band(g, q, REACH, near, 40.0, 0xFF9AD0.rgb, 0.4 + 0.3 * u)
        band(g, q, REACH, near, 15.0, 0xFFF4D6.rgb, 0.55 + 0.35 * u)
        band(g, q, 104.0, near, 20.0, 0xF6EDD8.rgb, 0.5)
        band(g, q, REACH - HOOK, near, 6.0, WC.gold, 0.9)
        for (i in 0 until 7) {
            band(g, q, REACH + (hash(i, 311) - 0.5) * 62.0, near, 2.0 + 5.0 * hash(i, 312), (if (i % 3 != 0) 0xFFFFFF.rgb else 0xFFE9B8.rgb), 0.85, s * (0.05 + 0.02 * hash(i, 313)) + i * 2.1, 0.7 + 0.9 * hash(i, 314))
        }
    }
    // All that is left of her: bands of hood, face, scarf and robe.
    fun smearWren(g: Pen, q: Swing, s: Double, a: Double) {
        if (a <= 0.01) { return }
        g.save()
        g.alpha *= a
        g.translate(195.0, q.cy)
        g.scale(SC, SC)
        val base = g.alpha
        if (q.w < 0.99) {
            g.save()
            g.alpha = base * (1.0 - q.w)
            g.rotate(q.psi * 0.8)
            g.ink(WC.robe)
            g.begin()
            g.moveTo(-22.0, -10.0)
            g.quadTo(-32.0, 20.0, -47.0, 44.0)
            g.quadTo(0.0, 62.0, 47.0, 44.0)
            g.quadTo(32.0, 20.0, 22.0, -10.0)
            g.fill()
            g.pen(WC.gold)
            g.lineWidth = 3.0
            g.begin()
            g.ellipse(0.0, 42.0, 45.0, 9.0, 0.0, 0.1, PI - 0.1)
            g.stroke()
            g.ink(WC.hood)
            g.begin()
            g.ellipse(0.0, -26.0, 31.0, 26.0, 0.0, 0.0, TAU)
            g.fill()
            g.ink(WC.skin)
            g.begin()
            g.ellipse(0.0, -21.0, 30.0, 9.0, 0.0, 0.0, TAU)
            g.fill()
            g.ink(rgba(WC.hair, 0.8))
            g.fillRect(-28.0, -31.0, 56.0, 3.5)
            g.ink(rgba(WC.ink, 0.4))
            g.fillRect(-27.0, -23.0, 54.0, 3.0)
            g.ink(WC.scarf)
            g.begin()
            g.ellipse(0.0, -3.0, 34.0, 5.5, 0.0, 0.0, TAU)
            g.fill()
            g.round = true
            for (i in 0 until 11) {
                val y = -46.0 + 90.0 * hash(i, 321)
                val rx = (if (y < -4.0) 29.0 else 24.0 + (y + 4.0) * 0.45)
                val p = s * 0.06 + i * 1.9
                g.pen(rgba((if (i % 3 != 0) 0xFFFFFF.rgb else WC.scarf), 0.5))
                g.lineWidth = 1.0 + 2.0 * hash(i, 322)
                g.begin()
                g.ellipse(0.0, y, rx, 5.0, 0.0, p, p + 1.3)
                g.stroke()
            }
            g.restore()
        }
        if (q.w > 0.01) {
            g.alpha = base * q.w
            circle(g, 0.0, 0.0, 60.0)
            g.ink(WC.robe)
            g.fill()
            listOf(T4(47.0, 13.0, WC.hood, 1.0), T4(30.0, 15.0, WC.skin, 0.85), T4(39.0, 4.0, WC.scarf, 1.0), T4(58.0, 3.5, WC.gold, 1.0), T4(16.0, 9.0, WC.hair, 0.6)).forEach { v ->
                circle(g, 0.0, 0.0, v.v0)
                g.pen(rgba(v.v2, v.v3))
                g.lineWidth = v.v1
                g.stroke()
            }
            g.round = true
            for (i in 0 until 12) {
                val p = s * 0.055 + i * 1.7
                g.pen(rgba((if (i % 3 != 0) 0xFFFFFF.rgb else WC.scarf), 0.5))
                g.lineWidth = 1.0 + 2.0 * hash(i, 323)
                g.begin()
                g.arc(0.0, 0.0, 8.0 + 52.0 * hash(i, 324), p, p + 1.2)
                g.stroke()
            }
        }
        g.restore()
    }
    val end = go + 3050.0
    fun frame(g: Pen, u: Double) {
        impact(g, u, T3(0xC7A8FF.rgb, 0x130A2A.rgb, 0xFFFFFF.rgb), T3(0x130A2A.rgb, 0xC7A8FF.rgb, 0xFFFFFF.rgb)) { q, m ->
            wedges(q, 214.0, 560.0, 56, 250.0, 41, m.ink, 0.04)
            wedges(q, 214.0, 560.0, 24, 210.0, 42, m.pop, 0.05, -2.75, -1.35)
            q.save()
            q.translate(120.0, 300.0)
            q.rotate(0.62)
            q.ink(m.pop)
            q.begin()
            q.moveTo(-215.0, 30.0)
            q.lineTo(-90.0, -620.0)
            q.lineTo(-30.0, -300.0)
            q.lineTo(20.0, -640.0)
            q.lineTo(70.0, -290.0)
            q.lineTo(130.0, -600.0)
            q.lineTo(215.0, 30.0)
            q.fill()
            q.restore()
            circle(q, 128.0, 318.0, 205.0)
            q.ink(m.ink)
            q.fill()
            circle(q, 122.0, 308.0, 186.0)
            q.ink(m.bg)
            q.fill()
            q.ink(m.ink)
            listOf(P3(60.0, 230.0, 42.0), P3(180.0, 215.0, 26.0), P3(96.0, 350.0, 30.0), P3(205.0, 330.0, 44.0), P3(150.0, 285.0, 15.0), P3(20.0, 330.0, 22.0), P3(142.0, 430.0, 24.0)).forEach { c ->
                q.begin()
                q.ellipse(c.v0, c.v1, c.v2, c.v2 * 0.78, 0.4, 0.0, TAU)
                q.fill()
            }
            jag(q, 250.0, 560.0, 178.0, 17, 43, m.ink, 0.72)
            jag(q, 250.0, 560.0, 146.0, 17, 44, m.pop, 0.7)
            q.save()
            q.translate(262.0, 676.0)
            q.scale(1.35, 1.35)
            foe(q, x = 0.0, y = 0.0, r = 0.3, sy = 0.78, sx = 1.12, tint = 0x130A2A.rgb, fit = true)
            q.restore()
            q.ink(m.ink)
            q.fillRect(left - 10.0, 690.0, wide + 20.0, 400.0)
            wedges(q, 250.0, 700.0, 24, 150.0, 45, m.pop, 0.05, 0.08, PI - 0.08)
        }
    }
    fun draw(g: Pen, s: Double, T: Double) {
        val orbit = s >= go + 420.0 && s < go + 1500.0
        if ((s >= spc && s < back) || orbit) {
            val rise = EASE.o(ramp(s, spc, spc + 480.0))
            val cy = (if (orbit) 1210.0 else lerp(1500.0, 1230.0, rise))
            g.save()
            val sh = shakeAt(s, thr, 260.0, 7.0) + (if (orbit) 0.0 else (if (s >= grab && s < loose) 3.5 else 0.0) + shakeAt(s, grab, 220.0, 7.0))
            val st = floor(T / 30.0).toInt()
            g.translate((hash(st, 1) - 0.5) * 2.0 * sh, (hash(st, 2) - 0.5) * 2.0 * sh)
            nebula(g, col, s)
            val o = ramp(s, go + 420.0, go + 1500.0)
            world(g, cy, s, (if (orbit) { q, x, y ->
                val r = EASE.o(minOf(1.0, o * 1.5))
                glow(q, x, y, 260.0 * r, 0xFFD9F2.rgb, 1.0 - o * 0.5)
                listOf(T3(1.0, col, 7.0), T3(0.72, 0xFFFFFF.rgb, 5.0), T3(0.45, WC.gold, 4.0)).forEach { v -> ring(q, x, y, 235.0 * r * v.v0, v.v2 * (1.0 - o) + 1.0, v.v1, 1.0 - o * 0.7, 0.3) }
                q.ink(rgba(0xFFFFFF.rgb, 1.0 - o * 0.6))
                q.begin()
                q.ellipse(x, y, 60.0 * r, 22.0 * r, 0.0, 0.0, TAU)
                q.fill()
            } else null))
            if (orbit) {
                val x = 217.0
                val y = cy - 498.0
                val r = EASE.o(minOf(1.0, o * 1.6))
                val q = g.linear(0.0, y, 0.0, y - 230.0 * r)
                q.stop(0.0, 0xFFFFFF.rgb)
                q.stop(0.4, rgba(col, 0.8))
                q.stop(1.0, rgba(col, 0.0))
                g.alpha = 1.0 - EASE.i(o)
                g.ink(q)
                g.begin()
                g.moveTo(x - 46.0 * r, y)
                g.quadTo(x - 8.0, y - 90.0 * r, x - 22.0 * r, y - 230.0 * r)
                g.lineTo(x + 22.0 * r, y - 230.0 * r)
                g.quadTo(x + 8.0, y - 90.0 * r, x + 46.0 * r, y)
                g.fill()
                g.alpha = 1.0
                wrenAt(g, sp, s, at = P2(120.0, 452.0 + 5.0 * sin(s * 0.003)), s = 1.35, r = 0.05)
            } else {
                val q = swing(s)
                val u = ramp(s, grab, thr)
                val held = s >= loose && s < thr
                val blur = (if (s >= grab) 1.0 - ramp(s, loose, loose + 60.0) else 0.0)
                fun trail(near: Boolean) {
                    if (!held) { return }
                    g.round = true
                    for (i in 24 downTo 1) {
                        val s0 = s - i * 11.0
                        val m = swing(s0)
                        val n = swing(s0 + 11.0)
                        if (m.near != near || s0 < loose) { continue }
                        g.pen(rgba((if (i % 3 != 0) col else 0xFFF4D6.rgb), 0.7 * (1.0 - i.d / 25.0) * (0.35 + 0.65 * u)))
                        g.lineWidth = 54.0 * m.z * (1.0 - i.d / 28.0) * (0.3 + 0.55 * u)
                        g.begin()
                        g.moveTo(m.x, m.y)
                        g.lineTo(n.x, n.y)
                        g.stroke()
                    }
                }
                // The word chases the meteor round.
                fun chase(near: Boolean) {
                    if (s >= grab && s < loose) { return }
                    for (i in 0 until n) {
                        val a = q.a - 0.5 - i * minOf(0.3, 4.8 / n)
                        if (s >= thr + 200.0) { continue }
                        val m = ringAt(q, a, 104.0)
                        val v = (if (s < grab) ramp(s, spc + 200.0, spc + 440.0) else (if (s < thr) 1.0 else 1.0 - ramp(s, thr, thr + 200.0)))
                        if (m.v2 >= -0.12 == near) { plate(g, 195.0 + m.v0, q.cy + m.v1, letters[i], 23.0 * (1.0 + 0.25 * m.v2), a, col, v) }
                    }
                }
                fun meteor() {
                    if (s < grab) {
                        val v = ramp(s, spc + 330.0, grab)
                        val e = v.pow(2.1)
                        val end = swing(grab)
                        val x = lerp(322.0, end.x, e)
                        val y = lerp(70.0, end.y, e)
                        val r = lerp(3.0, 38.0, v.pow(2.4))
                        if (v > 0.0) { rock(g, x, y, r, s * 0.003, P2((322.0 - x) * 0.8 - 14.0 * v, (70.0 - y) * 0.8 - 30.0 * v), 0.0) }
                    } else if (held) { rock(g, q.x, q.y, 38.0 * q.z, s * 0.006, null, u * 0.7) } else {
                        val hx = 195.0 + cos(PHI) * REACH
                        val hy = q.cy + sin(PHI) * REACH
                        val v = EASE.i(ramp(s, thr, thr + 330.0))
                        val x = lerp(hx, 217.0, v)
                        val y = lerp(hy, 740.0, v)
                        val r = lerp(38.0, 3.0, v)
                        if (v < 1.0) { rock(g, x, y, r, s * 0.01, P2((hx - x) * 0.9 + 1.0, (hy - y) * 0.9 - 1.0), 0.8) } else {
                            val w = bump(s, thr + 330.0, 110.0)
                            glow(g, 217.0, 740.0, 110.0, 0xFFD9F2.rgb, w)
                            star4(g, 217.0, 740.0, 60.0 * w, 9.0 * w, 0.0)
                            g.ink(0xFFFFFF.rgb)
                            g.fill()
                        }
                    }
                }
                fun kit() {
                    val b = pole(g, q)
                    meteor()
                    poleStar(g, b, s)
                }
                if (blur > 0.0) {
                    g.save()
                    g.alpha *= blur
                    smearRing(g, q, s, false, u)
                    g.restore()
                }
                if (s < grab || s >= loose) {
                    trail(false)
                    chase(false)
                    if (!q.near) { kit() }
                    wrenAt(g, holdOn(s), s, at = P2(195.0, q.cy + 52.0 * SC), s = SC, r = q.rb + q.psi * 0.8)
                    trail(true)
                    if (q.near) { kit() }
                    chase(true)
                }
                smearWren(g, q, s, blur)
                if (blur > 0.0) {
                    g.save()
                    g.alpha *= blur
                    smearRing(g, q, s, true, u)
                    g.restore()
                }
                val cz = ramp(s, grab, grab + 240.0)
                if (cz > 0.0 && cz < 1.0) {
                    val h = swing(grab - 0.01)
                    val hx = 195.0 + h.p.v0 * (1.0 - HOOK / REACH)
                    val hy = h.cy + h.p.v1 * (1.0 - HOOK / REACH)
                    jag(g, hx, hy, 26.0 + 40.0 * cz, 12, 4, rgba(0xFFFFFF.rgb, 0.9 * (1.0 - cz)))
                    ring(g, hx, hy, 130.0 * EASE.o(cz), 5.0 * (1.0 - cz), 0xFFFFFF.rgb, 1.0 - cz)
                }
                if (s < spc + 420.0) { streaks(g, PI / 2, s, 1.0 - ramp(s, spc, spc + 420.0), 0xE8DDFF.rgb, 40, -4.0) }
                if (s > grab && s < thr) { streaks(g, q.w * 1.2, s, 0.45, 0xE8DDFF.rgb, 26, 5.0) }
            }
            val wh = maxOf(1.0 - ramp(s, spc, spc + 130.0), (if (orbit) 1.0 - ramp(s, go + 420.0, go + 640.0) else 0.0), (if (orbit) ramp(s, go + 1400.0, go + 1500.0) else 0.0))
            if (wh > 0.01) {
                g.ink(rgba((if (s < back) 0x0A0618.rgb else (if (s > go + 1300.0) 0x04050D.rgb else 0xFFFFFF.rgb)), wh))
                g.cover()
            }
            g.restore()
            return
        }
        val fall = ramp(s, back + 30.0, hit)
        stage(g, s, T, cam, end, col, stars = 1.0, shake = shakeAt(s, leap, 260.0, 7.0) + 5.0 * fall * fall * (if (s < hit) 1.0 else 0.0) + shakeAt(s, go, 420.0, 13.0), warm = 0.5 * fall * (if (s < go) 1.0 else 0.0)) { c, k ->
            if (s < spc) {
                foe(g, x = FX, rim = col, rk = 0.8 * k)
                cracks(g, WX, ramp(s, 820.0, leap), 80.0, rgba(col, 0.9), 6)
                if (s > 700.0 && s < leap) {
                    val u = ramp(s, 700.0, leap)
                    glow(g, WX, -30.0, 110.0 * u, col, 0.55 * u)
                    rubble(g, WX, u * 0.35, 5.0, 10, 61, 70.0)
                }
                for (i in 0 until n) {
                    val an = i.d / n * TAU + s * 0.0022
                    val p = lettersUp(i, s, P2(WX + cos(an) * 66.0, -66.0 + sin(an) * 62.0))
                    val u = ramp(s, 900.0, leap)
                    if (s < leap) {
                        plate(g, lerp(p.v0, WX, u * u), lerp(p.v1, -70.0, u * u), letters[i], p.v2 * (1.0 - 0.6 * u * u), p.v3, (if (s > 500.0) col else null), 1.0 - ramp(u, 0.85, 1.0))
                    }
                }
                if (s > leap) {
                    val u = ramp(s, leap, leap + 560.0)
                    blast(g, WX, 0.0, u, 95.0, col, 62)
                }
                wrenAt(g, pose, s)
                val cl = ramp(s, leap + 120.0, spc)
                if (cl > 0.0) {
                    for (i in 0 until 12) {
                        val y = -500.0 - 1500.0 * (i.d / 12.0) + 900.0 * cl
                        g.ink(rgba((if (i % 2 != 0) 0x2A2454.rgb else 0x3A3270.rgb), 0.92))
                        for (j in 0 until 4) {
                            circle(g, c.x + (hash(i, 63) - 0.5) * 420.0 + (j - 1.5) * 52.0, y - 14.0 * (j % 2), 44.0 - 5.0 * abs(j - 1.5))
                            g.fill()
                        }
                    }
                }
            } else if (s < go) {
                val q = ramp(s, hit, go)
                val up = EASE.s(fall)
                val fe = fall.pow(1.3)
                val mx = lerp(FX - 300.0, FX - 62.0, fe)
                val my = lerp(-840.0, -118.0, fe)
                val big = 92.0
                glow(g, mx, my, 160.0 + 260.0 * fall, col, 0.5 * minOf(1.0, fall * 3.0))
                g.save()
                g.translate(FX, 4.0)
                g.scale(1.0, 0.2)
                circle(g, 0.0, 0.0, 40.0 + 120.0 * fall)
                g.ink(rgba(0x000000.rgb, 0.55 * fall))
                g.fill()
                g.restore()
                rubble(g, FX, 0.5 * fall + 0.6 * q, 7.0, 18, 71, 190.0)
                foe(g, x = FX + 6.0 * q, r = 0.12 * up + 0.12 * q, sy = 1.0 - 0.08 * fall - 0.24 * q, sx = 1.0 + 0.1 * q, rim = mixHex(col, 0xFFFFFF.rgb, fall * 0.6), rk = 0.9, tint2 = 0xFFFFFF.rgb, k = 0.7 * q)
                if (fall > 0.0) { rock(g, mx + 10.0 * q, my + 20.0 * q, big, s * 0.003, P2(-300.0, -560.0), 0.35 + 0.5 * fall) }
                if (q > 0.0) {
                    jag(g, FX - 6.0, -58.0, 70.0 + 80.0 * q, 16, floor(s / 14.0).toInt(), rgba(0xFFFFFF.rgb, 0.95), 0.6)
                    ring(g, FX, 0.0, 80.0 + 260.0 * q, 8.0 * (1.0 - q) + 2.0, 0xFFFFFF.rgb, 1.0 - 0.5 * q, 0.2)
                    cracks(g, FX, q, 260.0, 0xFFFFFF.rgb, 8)
                }
            } else {
                val e = ramp(s, go, go + 900.0)
                blast(g, FX, 0.0, e, 420.0, col, 81)
                if (s > go + 1400.0) {
                    val h = 1.0 - ramp(s, go + 2300.0, go + 2950.0)
                    cracks(g, FX, 1.0, 170.0, rgba(0xFF9AD0.rgb, h), 8)
                    glow(g, FX, 0.0, 120.0, 0xFF7FA0.rgb, 0.55 * h)
                    g.ink(rgba(0x1A1233.rgb, h))
                    g.begin()
                    g.ellipse(FX, 3.0, 84.0, 13.0, 0.0, 0.0, TAU)
                    g.fill()
                    g.ink(rgba(0xFF9AD0.rgb, 0.7 * h))
                    g.begin()
                    g.ellipse(FX, 5.0, 58.0, 7.0, 0.0, 0.0, TAU)
                    g.fill()
                    for (i in 0 until 9) {
                        val u = mod(s / 1500.0 + i.d / 9.0, 1.0)
                        circle(g, FX + (hash(i, 88) - 0.5) * 90.0 + 16.0 * u, -150.0 * u, 10.0 + 26.0 * u)
                        g.ink(rgba(0x5A4A86.rgb, 0.32 * (1.0 - u) * h))
                        g.fill()
                    }
                    wrenAt(g, land, s)
                    val pf = ramp(s, go + 2050.0, go + 2500.0)
                    if (pf > 0.0 && pf < 1.0) { ring(g, WX, 0.0, 70.0 * EASE.o(pf), 3.0 * (1.0 - pf), WC.goldPale, 1.0 - pf, 0.22) }
                }
            }
            rise(g, FX, s, go + 2650.0)
        }
        val wh = maxOf((if (s >= go + 180.0 && s < go + 420.0) ramp(s, go + 180.0, go + 420.0) else 0.0), (if (s >= back && s < back + 60.0) 1.0 - ramp(s, back, back + 60.0) else 0.0), (if (s >= go + 1500.0 && s < go + 1650.0) 1.0 - ramp(s, go + 1500.0, go + 1650.0) else 0.0), (if (s < spc) ramp(s, spc - 130.0, spc) else 0.0))
        if (wh > 0.01) {
            g.ink(rgba((if (s >= go && s < go + 500.0) 0xFFFFFF.rgb else 0x04050D.rgb), wh))
            g.cover()
        }
    }
    return Finisher("stellar", 4, go + 3850.0, end, listOf(Hit(grab, 150.0, 0.0, 1.0), Hit(thr - 150.0, 0.0, 330.0, 0.45), Hit(hit, 600.0, 1300.0, 0.146, ::frame)), ::draw)
}
