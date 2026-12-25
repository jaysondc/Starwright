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
 * Finishers for Plain, Bright and Brilliant words.
 *
 * Converted from design/finishers, where the choreography was worked out and approved: times are scene time, and the
 * numbers match the design board.
 */

/** Didn't even look: she flips the last letter over her shoulder, yawning, and everything behind her goes up. */
internal fun Kit.plain(): Finisher {
    val hit = 2500.0
    val turn = 760.0
    val last = lastLetter
    val pose = wren(listOf(
        k(0.0), k(420.0, "eyes" to "calm"), k(640.0, "eyes" to "closed", "mouth" to "o", "head" to -0.1), k(turn, "turn" to 0.25, e = "l"), k(turn + 1.0, "turn" to 0.75),
        k(turn + 160.0, "turn" to 1.0, e = "l"), k(1250.0, "bx" to -10.0, "by" to -62.0, "head" to -0.14, "sq" to 1.03, "look" to 0.2),
        k(1520.0, "bx" to -26.0, "by" to -28.0, "head" to 0.05, "mouth" to "flat", "sq" to 1.0), k(1640.0, "bx" to -34.0, "by" to -74.0, "lean" to 0.03, e = "o"),
        k(1900.0, "bx" to -19.0, "by" to -33.0, "lean" to 0.0), k(hit + 170.0), k(hit + 330.0, "lift" to 1.0, "flare" to 0.7, e = "o"),
        k(hit + 800.0, "mouth" to "o", "head" to -0.12, "bx" to -10.0, "by" to -62.0), k(hit + 1250.0, "lift" to 0.55, "flare" to 0.35),
        k(hit + 1500.0, "mouth" to "flat", "head" to 0.0, "bx" to -19.0, "by" to -33.0, "lift" to 0.0, "flare" to 0.0), k(hit + 1700.0, "eyes" to "calm"),
    ))
    val cam = camera(listOf(
        k(1500.0, "x" to -40.0, "y" to -120.0, "z" to 1.25), k(1750.0, "x" to -30.0, "y" to -190.0, "z" to 1.55), k(2150.0, "x" to 40.0, "y" to -230.0, "z" to 1.7),
        k(hit - 60.0, "x" to 84.0, "y" to -120.0, "z" to 2.1, e = "s"), k(hit + 170.0), k(hit + 420.0, "x" to -62.0, "y" to -92.0, "z" to 1.75, e = "o"),
        k(hit + 1150.0, "x" to -66.0, "y" to -90.0, "z" to 1.9),
    ) + home(hit + 1700.0))
    // The toss: slow, high, and landing on his forehead.
    fun fly(s: Double): P2 {
        val u = ramp(s, 1640.0, hit)
        return P2(lerp(WX + 34.0, FX + brow.v0, u), lerp(-76.0, brow.v1, u) - 560.0 * u * (1.0 - u))
    }
    val col = 0xAEB6E8.rgb
    val end = hit + 1700.0
    fun frame(g: Pen, u: Double) {
        impact(g, u, T3(0xF4F3FF.rgb, 0x0B0D1E.rgb, 0x0B0D1E.rgb), T3(0x0B0D1E.rgb, 0xF4F3FF.rgb, 0xAEB6E8.rgb)) { q, m ->
            val x = 217.0 + brow.v0 * 2.75 * fit
            val y = 660.0 + brow.v1 * 2.75 * fit
            wedges(q, x, y, 46, 205.0, 5, m.ink, 0.045)
            q.save()
            q.translate(205.0, 690.0)
            q.scale(2.75, 2.75)
            foe(q, x = 14.0, y = 0.0, r = 0.05, tint = m.ink, fit = true)
            q.restore()
            jag(q, x, y, 74.0, 11, 3, m.bg)
            jag(q, x, y, 50.0, 11, 4, (if (m.first) 0xAEB6E8.rgb else 0x6C74AE.rgb))
            plate(q, x - 4.0, y - 2.0, letters[last], 46.0, -0.35)
            word(q, "tik", x - 54.0, y - 94.0, 34.0, m.ink, m.bg, -0.16, 9.0)
        }
    }
    fun draw(g: Pen, s: Double, T: Double) {
        val gone = s > hit + 185.0
        stage(g, s, T, cam, end, col, stars = 1.0, shake = shakeAt(s, hit + 180.0, 620.0, 9.0)) { c, k ->
            if (!gone) {
                val q = ramp(s, hit, hit + 170.0)
                val sq = (if (q > 0.0) 1.0 - 0.3 * EASE.o(q) else 1.0)
                foe(g, x = FX, sy = sq, sx = 2.0 - sq, r = 0.05 * ramp(s, 2150.0, 2400.0), rim = col, rk = 0.8 * k)
                if (q > 0.0) {
                    ring(g, FX + brow.v0, brow.v1 * sq, 10.0 + 70.0 * q, 4.0 * (1.0 - q) + 1.0, 0xFFFFFF.rgb, 1.0 - q * 0.6)
                    jag(g, FX + brow.v0, brow.v1 * sq, 15.0 + 7.0 * q, 9, 3, rgba(0xFFFFFF.rgb, 1.0 - 0.5 * q))
                }
            } else if (gentle) { blast(g, FX, 0.0, ramp(s, hit + 180.0, hit + 1500.0), 185.0, 0xC9CEFF.rgb, 11) } else {
                blast(g, FX, 0.0, ramp(s, hit + 180.0, hit + 1500.0), 185.0, 0xC9CEFF.rgb, 11)
                val u = ramp(s, hit + 185.0, hit + 840.0)
                if (u < 1.0) {
                    foe(g, x = lerp(FX, WX + 122.0, EASE.o(u)), y = -262.0 * u - 560.0 * u * (1.0 - u), r = u * 13.0, s = 1.0 - 0.95 * u, tint2 = 0xFFFFFF.rgb, k = 0.5)
                }
            }
            // S and E give up straight away.
            for (i in 0 until last) {
                val dt = i * minOf(130.0, 330.0 / last)
                val sd = (if (i % 2 != 0) 1.0 else 0.0)
                val a = lettersUp(i, s, P2(WX - 19.0 + (i - (last - 1.0) * 0.5) * minOf(30.0, 130.0 / last), -132.0))
                val d = ramp(s, 820.0 + dt, 1120.0 + dt)
                val b = (if (d >= 1.0) 7.0 * bump(s, 1120.0 + dt, 170.0) else 0.0)
                plate(g, a.v0 + (if (sd > 0.0) 6.0 else -10.0) * d, lerp(a.v1, -8.0, d * d) - b, letters[i], a.v2 * (1.0 - 0.3 * d), a.v3 + d * (if (sd > 0.0) 1.75 else -1.6), null, 1.0 - ramp(s, hit + 160.0, hit + 260.0))
            }
            if (s < 1640.0) {
                val a = lettersUp(last, s, P2(WX + 28.0, -128.0))
                val u = EASE.io(ramp(s, 1250.0, 1520.0))
                plate(g, lerp(a.v0, WX + 27.0, u), lerp(a.v1, -36.0, u), letters[last], a.v2 * (1.0 - 0.25 * u), a.v3)
            }
            wrenAt(g, pose, s, flip = s > turn)
            if (s >= 1640.0 && s <= hit) {
                val p = fly(s)
                for (i in 1 until 9) {
                    val q = fly(maxOf(1640.0, s - i * 34.0))
                    circle(g, q.v0, q.v1, 3.4 * (1.0 - i.d / 9.0))
                    g.ink(rgba(WC.goldPale, 0.35 * (1.0 - i.d / 9.0)))
                    g.fill()
                }
                plate(g, p.v0, p.v1, letters[last], 20.0, (s - 1640.0) * 0.0075, WC.goldPale)
            }
            val tw = bump(s, hit + 820.0, 520.0)
            if (tw != 0.0) { sparkle(g, WX + 122.0, -262.0, 17.0 * tw, 0xFFFFFF.rgb, 1.0, s * 0.004) }
            rise(g, FX, s, hit + 1550.0)
        }
    }
    return Finisher("plain", 0, hit + 2500.0, end, listOf(Hit(hit, 460.0, 850.0, 0.17, ::frame)), ::draw)
}

/** Home run: the letters pack into a ball of light, and she bats it straight through the foe. */
internal fun Kit.bright(): Finisher {
    val con = 2360.0
    val hit = 2560.0
    val n = letters.size
    val col = GO[1]
    val up = hit + 160.0
    val pose = wren(listOf(
        k(0.0), k(500.0, "eyes" to "focus"),
        k(760.0, "hx" to 22.0, "hy" to -68.0, "sa" to 0.42, "sg" to 0.12, "bx" to -26.0, "by" to -26.0, "head" to -0.1, "look" to 0.4, e = "b"), k(1380.0),
        k(1540.0, "y" to -9.0, "x" to WX - 26.0),
        k(1700.0, "hx" to 8.0, "hy" to -54.0, "sa" to -0.75, "sg" to 0.12, "bh" to 1.0, "bsg" to 0.22, "lean" to -0.07, "x" to WX - 52.0, "y" to 0.0, "head" to 0.04),
        k(2140.0, "sa" to -1.05, "lean" to -0.15, "sq" to 0.95, "kneel" to 0.25), k(2280.0, "sa" to -1.2),
        k(con, "sa" to 1.36, "hx" to 30.0, "hy" to -50.0, "lean" to 0.12, "sq" to 1.03, "x" to WX - 42.0, "kneel" to 0.1, "flare" to 0.8, "lift" to 0.8, e = "l"),
        k(con + 170.0, "sa" to 3.6, "turn" to 0.18, "lean" to 0.2, e = "o"), k(hit + 160.0),
        k(hit + 620.0, "sa" to -0.5, "sg" to 0.12, "hx" to 16.0, "hy" to -44.0, "bh" to 0.0, "turn" to 0.0, "lean" to -0.05, "flare" to 0.0, "lift" to 0.2, "kneel" to 0.0, "eyes" to "open", "bx" to -4.0, "by" to -76.0, "x" to WX),
        k(hit + 1350.0),
        k(hit + 1650.0, "sa" to 0.085, "sg" to 0.32, "hx" to 28.0, "hy" to -34.0, "bx" to -19.0, "by" to -33.0, "head" to 0.0, "eyes" to "calm", "mouth" to "soft", "lean" to 0.0, "sq" to 1.0),
    ))
    val cam = camera(listOf(
        k(1000.0, "x" to -60.0, "y" to -130.0, "z" to 1.5), k(1400.0, "x" to -50.0, "y" to -120.0, "z" to 1.45), k(2140.0, "x" to -62.0, "y" to -112.0, "z" to 1.34),
        k(con, "x" to -56.0, "y" to -108.0, "z" to 1.38), k(hit, "x" to 60.0, "y" to -92.0, "z" to 1.75, e = "l"), k(up),
        k(up + 420.0, "x" to 34.0, "y" to -140.0, "z" to 1.05, e = "o"), k(up + 1100.0, "x" to 30.0, "y" to -140.0, "z" to 1.05),
    ) + home(up + 1700.0))
    // The ball starts by her hand and comes down exactly on the star of the staff.
    val HAND = P2(WX - 14.0, -56.0)
    val MEET = tip(pose, con)
    fun ball(s: Double): P2 {
        val u = ramp(s, 1560.0, con)
        return P2(lerp(HAND.v0, MEET.v0, u), lerp(HAND.v1, MEET.v1, u) - 470.0 * u * (1.0 - u) * 1.05)
    }
    val end = up + 1700.0
    fun frame(g: Pen, u: Double) {
        impact(g, u, T3(0x6FD3C7.rgb, 0x071420.rgb, 0xFFFFFF.rgb), T3(0x071420.rgb, 0x6FD3C7.rgb, 0xFFF4D6.rgb)) { q, m ->
            wedges(q, 205.0, 430.0, 38, 190.0, 8, m.ink, 0.04, -0.6, 0.6)
            wedges(q, 205.0, 430.0, 38, 190.0, 9, m.ink, 0.04, PI - 0.6, PI + 0.6)
            wedges(q, 205.0, 430.0, 40, 300.0, 12, m.ink, 0.032)
            q.save()
            q.translate(196.0, 640.0)
            q.scale(2.55, 2.55)
            foe(q, x = 0.0, y = 0.0, r = 0.2, sx = 0.95, tint = m.ink, fit = true, centre = true)
            q.restore()
            // The ball's path, straight through him.
            q.ink(m.pop)
            q.begin()
            q.moveTo(left - 20.0, 430.0)
            q.lineTo(205.0, 384.0)
            q.lineTo(right + 20.0, 356.0)
            q.lineTo(right + 20.0, 500.0)
            q.lineTo(205.0, 474.0)
            q.lineTo(left - 20.0, 440.0)
            q.fill()
            jag(q, 214.0, 430.0, 96.0, 13, 7, m.bg)
            jag(q, 214.0, 430.0, 66.0, 13, 8, m.pop)
            star4(q, 330.0, 428.0, 58.0, 17.0, 0.1)
            q.ink(m.ink)
            q.fill()
            star4(q, 330.0, 428.0, 40.0, 12.0, 0.1)
            q.ink(m.bg)
            q.fill()
            word(q, "KRAK!", 168.0, 190.0, 78.0, m.pop, (if (m.ink == 0x071420.rgb) 0x071420.rgb else 0x04101A.rgb), -0.13, 20.0)
        }
    }
    fun draw(g: Pen, s: Double, T: Double) {
        val sh = shakeAt(s, con, 200.0, 4.0) + shakeAt(s, up, 480.0, 8.0)
        stage(g, s, T, cam, end, col, stars = 1.0, shake = sh) { c, k ->
            // Foe: whole, then holed, then gone.
            if (s < up) {
                val q = ramp(s, hit, up)
                foe(g, x = FX + 26.0 * q, r = 0.02 + 0.22 * EASE.o(q), sx = 1.0 - 0.08 * q, rim = col, rk = 0.8 * k, tint2 = 0xE9FFFB.rgb, k = 0.55 * q)
                if (s >= hit) {
                    jag(g, FX + 22.0 * q, mid, 20.0 + 24.0 * q, 12, 5, 0xFFFFFF.rgb)
                    ring(g, FX + 20.0, mid, 30.0 + 120.0 * q, 6.0 * (1.0 - q) + 1.0, col, 1.0 - 0.7 * q)
                    ring(g, FX + 20.0, mid, 20.0 + 80.0 * q, 3.0, 0xFFFFFF.rgb, 1.0 - 0.7 * q)
                }
            } else { blast(g, FX + 30.0, 0.0, ramp(s, up, up + 900.0), 150.0, col, 21) }
            // Ball
            if (s < 1500.0) {
                for (i in 0 until n) {
                    val an = -PI / 2 + (i - (n - 1.0) * 0.5) * minOf(0.5, 4.6 / n)
                    val a = lettersUp(i, s, P2(WX + cos(an) * 74.0, -76.0 + sin(an) * 78.0))
                    val u = EASE.i(ramp(s, 1220.0 + i * minOf(40.0, 160.0 / n), 1460.0 + i * minOf(10.0, 40.0 / n)))
                    plate(g, lerp(a.v0, HAND.v0, u), lerp(a.v1, HAND.v1, u), letters[i], a.v2 * (1.0 - 0.7 * u), a.v3 + u * 4.0, (if (s > 500.0) col else null))
                }
            }
            if (s >= 1440.0 && s < con) {
                val (x, y) = ball(s)
                val r = 13.0 * EASE.b(ramp(s, 1440.0, 1600.0))
                glow(g, x, y, r * 3.4, col, 0.9)
                circle(g, x, y, r)
                g.ink(0xFFFFFF.rgb)
                g.fill()
                star4(g, x, y, r * 1.9, r * 0.45, s * 0.008)
                g.fill()
            }
            swoosh(g, pose, s, 2280.0, con + 80.0, col)
            wrenAt(g, pose, s)
            val gl = bump(s, 760.0, 620.0)
            if (gl != 0.0) {
                val p = tip(pose, s)
                sparkle(g, p.v0, p.v1, 30.0 * gl, 0xFFFFFF.rgb, 1.0, s * 0.002)
                glow(g, p.v0, p.v1, 70.0 * gl, col, 0.6)
            }
            if (s >= con && s < hit) {
                val u = ramp(s, con, hit)
                val x = lerp(MEET.v0, FX, u)
                val by = lerp(MEET.v1, mid, u)
                jag(g, MEET.v0, MEET.v1, 34.0 * (1.0 - u) + 8.0, 11, 2, rgba(0xFFFFFF.rgb, 1.0 - u))
                ring(g, MEET.v0, MEET.v1, 20.0 + 60.0 * u, 4.0 * (1.0 - u) + 0.5, 0xFFFFFF.rgb, 1.0 - u)
                val q = g.linear(MEET.v0, 0.0, x + 1.0, 0.0)
                q.stop(0.0, rgba(col, 0.0))
                q.stop(1.0, 0xFFFFFF.rgb)
                g.ink(q)
                g.begin()
                g.moveTo(MEET.v0, MEET.v1)
                g.lineTo(x, by - 13.0)
                g.lineTo(x, by + 13.0)
                g.fill()
                glow(g, x, by, 60.0, col, 1.0)
                circle(g, x, by, 16.0)
                g.ink(0xFFFFFF.rgb)
                g.fill()
            }
            if (s >= hit) {
                // straight out of the back, along the line it came in on
                val q = ramp(s, hit, up)
                val v = maxOf(0.0, s - up)
                val sl = (mid - MEET.v1) / (FX - MEET.v0)
                val hx = FX + 22.0 + 70.0 * q + v * 4.6
                val hy = mid + sl * (hx - FX)
                val a = 1.0 - EASE.s(ramp(s, up + 120.0, up + 620.0))
                val w = 17.0 * (1.0 - 0.75 * ramp(s, up, up + 620.0))
                val x0 = MEET.v0
                val x1 = minOf(hx, FX + 1400.0)
                if (a > 0.01) {
                    val y1 = mid + sl * (x1 - FX)
                    listOf(T3(1.7, col, 0.6), T3(0.75, 0xFFFFFF.rgb, 1.0)).forEach { b ->
                        g.ink(rgba(b.v1, b.v2 * a))
                        g.begin()
                        g.moveTo(x0, MEET.v1)
                        g.lineTo(x1, y1 - w * b.v0)
                        g.lineTo(x1, y1 + w * b.v0)
                        g.fill()
                    }
                }
                if (v < 300.0) {
                    glow(g, hx, hy, 70.0, col, 1.0)
                    circle(g, hx, hy, 17.0)
                    g.ink(0xFFFFFF.rgb)
                    g.fill()
                }
                // The air it punched through.
                for (i in 0 until 4) {
                    val u = ramp(s, up + i * 28.0, up + 420.0 + i * 28.0)
                    val x = FX + 60.0 + i * 52.0
                    if (u > 0.0 && u < 1.0) {
                        g.pen(rgba((if (i % 2 != 0) 0xFFFFFF.rgb else col), 1.0 - u))
                        g.lineWidth = 5.0 * (1.0 - u) + 0.5
                        g.begin()
                        g.ellipse(x, mid + sl * (x - FX), 12.0 + 14.0 * EASE.o(u), 26.0 + 74.0 * EASE.o(u), 0.0, 0.0, TAU)
                        g.stroke()
                    }
                }
            }
            rise(g, FX, s, up + 1250.0)
        }
        if (s > con && s < hit) { streaks(g, -0.05, s, 0.8, 0xE9FFFB.rgb, 40, 7.0) }
        if (s > up && s < up + 380.0) { streaks(g, -0.05, s, 0.8 * (1.0 - ramp(s, up + 80.0, up + 380.0)), 0xE9FFFB.rgb, 40, -7.0) }
    }
    return Finisher("bright", 1, up + 2500.0, end, listOf(Hit(con, 130.0, 0.0, 1.0), Hit(hit, 480.0, 1000.0, 0.16, ::frame)), ::draw)
}

/** Staff drop: she hurls her staff out of the picture, and it comes back down as lightning. */
internal fun Kit.brilliant(): Finisher {
    val thr = 1360.0
    val hit = 3900.0
    val n = letters.size
    val gap = minOf(19.0, 114.0 / n)
    val col = GO[2]
    val go = hit + 180.0
    val pose = wren(listOf(
        k(0.0), k(520.0, "eyes" to "focus"),
        k(860.0, "hx" to 14.0, "hy" to -80.0, "sa" to 0.3, "sg" to 0.45, "lean" to -0.1, "kneel" to 0.2, "bx" to -30.0, "by" to -66.0, "head" to -0.12, "look" to 0.3),
        k(1200.0, "hx" to 7.0, "hy" to -62.0, "sa" to 0.42, "lean" to -0.32, "kneel" to 0.65, "sq" to 0.9, "bx" to -28.0, "by" to -74.0), k(thr - 60.0, "sq" to 0.88),
        k(thr, "hx" to 24.0, "hy" to -82.0, "sa" to 0.02, "sg" to 0.45, "kneel" to 0.0, "sq" to 1.12, "y" to -14.0, "lean" to 0.03, "toe" to 1.0, "lift" to 1.0, "flare" to 0.6, "bx" to -30.0, "by" to -28.0, "fx" to 24.0, "fy" to -82.0, e = "i"),
        k(thr + 1.0, "nostaff" to 1.0, "hold" to 0.0), k(thr + 200.0, "y" to 0.0, "sq" to 0.98, "toe" to 0.0, "flare" to 0.0, "lean" to 0.12),
        k(1950.0, "sq" to 1.0, "lift" to 0.0, "fx" to 20.0, "fy" to -26.0, "bx" to -19.0, "by" to -30.0, "eyes" to "calm", "lean" to 0.0), k(2350.0),
        k(2650.0, "head" to -0.22, "look" to 0.35, "eyes" to "open"), k(3000.0), k(3150.0, "head" to 0.0, "look" to 0.2, "eyes" to "closed"),
        k(3420.0, "fx" to 25.0, "fy" to -82.0, "sq" to 1.02, e = "b"), k(hit), k(go),
        k(go + 200.0, "fx" to 20.0, "fy" to -26.0, "lean" to -0.16, "lift" to 1.0, "flare" to 0.8, "x" to WX - 10.0, "eyes" to "wince", e = "o"),
        k(go + 760.0, "lean" to 0.0, "lift" to 0.3, "flare" to 0.2, "eyes" to "closed", "fx" to 30.0, "fy" to -46.0, "x" to WX), k(go + 1050.0),
        k(go + 1051.0, "nostaff" to 0.0, "hold" to 1.0, "hx" to 30.0, "hy" to -46.0, "sa" to 0.3, "sg" to 0.45),
        k(go + 1250.0, "hx" to 28.0, "hy" to -34.0, "sa" to 0.085, "sg" to 0.32, "sq" to 0.97, e = "o"),
        k(go + 1500.0, "sq" to 1.0, "eyes" to "calm", "lift" to 0.0, "flare" to 0.0),
    ))
    val cam = camera(listOf(
        k(1100.0, "x" to -50.0, "y" to -110.0, "z" to 1.35), k(thr, "x" to -40.0, "y" to -140.0, "z" to 1.3), k(thr + 420.0, "x" to -20.0, "y" to -760.0, "z" to 1.0, e = "i"),
        k(2080.0, "x" to -10.0, "y" to -780.0, "z" to 1.0), k(2360.0, "x" to 4.0, "y" to -120.0, "z" to 1.32), k(3300.0, "x" to 8.0, "y" to -120.0, "z" to 1.4),
        k(3560.0, "x" to 20.0, "y" to -170.0, "z" to 1.2), k(hit, "x" to 60.0, "y" to -150.0, "z" to 1.2), k(go), k(go + 260.0, "x" to 30.0, "y" to -190.0, "z" to 1.0, e = "o"),
        k(go + 1250.0, "x" to 0.0, "y" to -160.0, "z" to 1.04),
    ) + home(go + 1950.0))
    // Letters whip round the shaft faster and faster, then drill up with it.
    fun phase(s: Double) = s * 0.004 + 0.00004 * (maxOf(0.0, minOf(s, thr) - 860.0)).pow(2.0) + maxOf(0.0, s - thr) * 0.044
    fun flyY(s: Double): Double {
        val u = ramp(s, thr, thr + 620.0)
        return -46.0 - 1500.0 * (0.3 * u + 0.7 * u * u)
    }
    // The blast kicks the planted staff straight up, spinning end over end, counter-clockwise: its middle, and its angle.
    fun tossed(v: Double) = P3(lerp(FX, WX + 32.0, v.pow(1.7)), lerp(-43.0, -51.0, v) - 1560.0 * v * (1.0 - v), lerp(PI, 0.3 - 3.0 * TAU, 1.0 - (1.0 - v).pow(1.35)))
    fun whirl(g: Pen, x: Double, y: Double, r: Double, an: Double, a: Double) {
        if (a <= 0.02) { return }
        g.round = true
        for (j in 0 until 7) {
            val p = an - j * 0.27
            val q = p - 0.27
            g.pen(rgba((if (j < 2) 0xFFFFFF.rgb else col), a * (1.0 - j.d / 7.0)))
            g.lineWidth = 9.0 * (1.0 - j.d / 8.0)
            g.begin()
            g.moveTo(x + cos(p) * r, y + sin(p) * r * 0.24)
            g.lineTo(x + cos(q) * r, y + sin(q) * r * 0.24)
            g.stroke()
        }
    }
    fun drill(g: Pen, s: Double, front: Boolean) {
        if (s < thr || s > thr + 620.0) { return }
        val y = flyY(s)
        for (i in 0 until n) {
            val an = i.d / n * TAU + phase(s)
            val z = sin(an)
            if (z > 0.0 != front) { continue }
            val r = 40.0 + 6.0 * sin(s * 0.03 + i)
            val yy = y + 6.0 - i * gap
            whirl(g, WX + 26.0, yy, r, an, 0.95)
            plate(g, WX + 26.0 + cos(an) * r, yy + z * r * 0.24, letters[i], 25.0 * (1.0 + 0.22 * z), phase(s) * 1.7 + i, col)
        }
    }
    val end = go + 1950.0
    fun frame(g: Pen, u: Double) {
        impact(g, u, T3(0x0A0A14.rgb, 0xF2C14E.rgb, 0xFFFFFF.rgb), T3(0xF2C14E.rgb, 0x0A0A14.rgb, 0xFFFFFF.rgb)) { q, m ->
            wedges(q, 214.0, 610.0, 40, 260.0, 14, m.ink, 0.035, PI, TAU)
            wedges(q, 214.0, 610.0, 18, 240.0, 15, m.ink, 0.05, 0.1, PI - 0.1)
            bolt(q, 214.0, -40.0, 610.0, 62.0, 31, m.ink)
            bolt(q, 214.0, -40.0, 610.0, 40.0, 31, m.pop)
            bolt(q, 60.0, 250.0, 600.0, 13.0, 35, m.ink)
            bolt(q, 344.0, 210.0, 590.0, 15.0, 37, m.ink)
            jag(q, 214.0, 590.0, 262.0, 17, 6, m.ink, 0.8)
            jag(q, 214.0, 590.0, 226.0, 17, 7, m.pop, 0.78)
            q.save()
            q.translate(214.0, 700.0)
            q.scale(2.0, 2.0)
            foe(q, x = 0.0, y = 0.0, sy = 0.72, sx = 1.12, tint = 0x0A0A14.rgb, fit = true)
            q.restore()
            q.round = true
            q.pen(m.pop)
            q.lineWidth = 13.0
            q.begin()
            q.moveTo(214.0, 440.0)
            q.lineTo(214.0, 706.0)
            q.stroke()
            q.pen(0xF2C14E.rgb)
            q.lineWidth = 6.0
            q.stroke()
        }
    }
    fun draw(g: Pen, s: Double, T: Double) {
        stage(g, s, T, cam, end, col, stars = 1.0, shake = shakeAt(s, go, 700.0, 10.0) + (if (s >= hit && s < go) 1.5 else 0.0), warm = 0.25 * bump(s, hit - 260.0, 900.0)) { c, k ->
            val e = ramp(s, go, go + 1300.0)
            if (s < go) {
                val q = ramp(s, hit, go)
                val up = EASE.s(ramp(s, 2750.0, 3050.0))
                foe(g, x = FX, r = 0.09 * up * (1.0 - q), sy = (if (s >= hit) 0.72 - 0.1 * q else 1.0), sx = (if (s >= hit) 1.14 else 1.0), rim = col, rk = 0.8 * k, tint2 = 0xFFF4D6.rgb, k = (if (s >= hit) 0.35 + 0.5 * q else 0.0))
            }
            if (s > 2380.0 && s < 3500.0) {
                for (i in 0 until 3) {
                    val a = ramp(s, 2450.0 + i * 190.0, 2550.0 + i * 190.0) * (1.0 - ramp(s, 3300.0, 3420.0))
                    circle(g, FX - 16.0 + i * 16.0, top - 34.0, 4.4 * a)
                    g.ink(WC.goldPale)
                    g.fill()
                }
            }
            if (s >= hit) {
                val q = ramp(s, hit, go)
                cracks(g, FX, (if (s < go) q else 1.0), 150.0, rgba(WC.goldPale, (if (s < go) 1.0 else 1.0 - e)), 3)
            }
            // Letters circle the staff, and leave with it.
            if (s < thr) {
                for (i in 0 until n) {
                    val an = i.d / n * TAU + phase(s)
                    val w = EASE.i(ramp(s, 900.0, thr))
                    val z = sin(an)
                    val a = lettersUp(i, s, P2(lerp(WX + cos(an) * 62.0, WX + 24.0 + cos(an) * 44.0, w), lerp(-84.0 + z * 50.0, -38.0 - i * gap + z * 9.0, w)))
                    whirl(g, WX + 24.0, -38.0 - i * gap, 44.0, an, w * 0.8)
                    plate(g, a.v0, a.v1, letters[i], a.v2 * (1.0 + 0.15 * z * w), a.v3 + w * phase(s) * 1.3, (if (s > 500.0) col else null))
                }
            }
            if (s > thr && s < thr + 620.0) {
                val y = flyY(s)
                val h = minOf(300.0, -y)
                val q = g.linear(0.0, y - 40.0, 0.0, y + h)
                q.stop(0.0, rgba(WC.goldPale, 0.95))
                q.stop(1.0, rgba(col, 0.0))
                g.ink(q)
                g.begin()
                g.moveTo(WX + 18.0, y - 40.0)
                g.lineTo(WX + 34.0, y - 40.0)
                g.lineTo(WX + 27.0, y + h)
                g.lineTo(WX + 25.0, y + h)
                g.fill()
            }
            drill(g, s, false)
            wrenAt(g, pose, s)
            if (s > thr && s < thr + 200.0) {
                val u = ramp(s, thr, thr + 200.0)
                ring(g, WX + 26.0, -60.0, 90.0 * EASE.o(u), 5.0 * (1.0 - u), 0xFFFFFF.rgb, 1.0 - u, 0.28)
                ring(g, WX + 26.0, -110.0, 60.0 * EASE.o(u), 4.0 * (1.0 - u), col, 1.0 - u, 0.28)
            }
            if (s > thr && s < thr + 620.0) {
                val y = flyY(s)
                staff(g, WX + 26.0, y, 0.0, 1.0, 1.0)
                drill(g, s, true)
            }
            val tw = bump(s, 1900.0, 420.0)
            if (tw != 0.0) { sparkle(g, WX + 60.0, -1010.0, 26.0 * tw, 0xFFFFFF.rgb, 1.0, 0.0) }
            val tl = ramp(s, 3480.0, hit)
            if (tl > 0.0 && s < hit) {
                glow(g, FX, -560.0 + 60.0 * tl, 30.0 + 260.0 * tl * tl, col, 0.9 * tl)
                glow(g, FX, 0.0, 110.0 * tl, col, 0.6 * tl)
                if (s > hit - 90.0) { bolt(g, FX, -900.0, -140.0 * (1.0 - ramp(s, hit - 90.0, hit)), 13.0, floor(s / 30.0).toInt(), 0xFFFFFF.rgb) }
            }
            if (s >= hit && s < go) {
                val q = ramp(s, hit, go)
                bolt(g, FX, -900.0, -30.0, 20.0 * (1.0 - 0.6 * q), 31, rgba(col, 0.9))
                bolt(g, FX, -900.0, -30.0, 11.0 * (1.0 - 0.6 * q), 31, 0xFFFFFF.rgb)
                rubble(g, FX, q, 9.0, 16, 41)
                staff(g, FX, -98.0, PI, 1.0, 1.0)
                ring(g, FX, 0.0, 30.0 + 210.0 * q, 6.0 * (1.0 - q) + 1.0, 0xFFFFFF.rgb, 1.0 - 0.6 * q, 0.2)
                for (i in 0 until 4) { bolt(g, FX + (i - 1.5) * 60.0, -30.0 - 60.0 * hash(i, 9), 0.0, 2.4, 50 + i + floor(s / 14.0).toInt(), col) }
            }
            if (s >= go) {
                val w = 96.0 * EASE.o(ramp(s, go, go + 160.0)) * (1.0 - EASE.io(ramp(s, go + 420.0, go + 900.0)))
                if (w > 0.5) {
                    val q = g.linear(FX - w, 0.0, FX + w, 0.0)
                    q.stop(0.0, rgba(col, 0.0))
                    q.stop(0.25, rgba(col, 0.9))
                    q.stop(0.5, 0xFFFFFF.rgb)
                    q.stop(0.75, rgba(col, 0.9))
                    q.stop(1.0, rgba(col, 0.0))
                    g.ink(q)
                    g.fillRect(FX - w, -1200.0, w * 2.0, 1202.0)
                }
                blast(g, FX, 0.0, e, 170.0, col, 31)
                val v = ramp(s, go + 30.0, go + 1050.0)
                if (v > 0.0 && v < 1.0) {
                    g.round = true
                    for (j in 0 until 9) {
                        val p = tossed(maxOf(0.0, v - j * 0.011))
                        val q = tossed(maxOf(0.0, v - (j + 1.0) * 0.011))
                        g.pen(rgba((if (j < 3) 0xFFFFFF.rgb else col), 0.7 * (1.0 - j.d / 9.0)))
                        g.lineWidth = 11.0 * (1.0 - j.d / 10.0)
                        g.begin()
                        g.moveTo(p.v0 + 57.0 * sin(p.v2), p.v1 - 57.0 * cos(p.v2))
                        g.lineTo(q.v0 + 57.0 * sin(q.v2), q.v1 - 57.0 * cos(q.v2))
                        g.stroke()
                    }
                    val p = tossed(v)
                    staff(g, p.v0 - 55.0 * sin(p.v2), p.v1 + 55.0 * cos(p.v2), p.v2, 1.0, 0.6)
                }
                val ca = bump(s, go + 1050.0, 380.0)
                if (ca != 0.0) { sparkle(g, WX + 44.0, -110.0, 22.0 * ca, 0xFFFFFF.rgb, 1.0, 0.0) }
            }
            rise(g, FX, s, go + 1750.0)
        }
    }
    return Finisher("brilliant", 2, go + 2750.0, end, listOf(Hit(hit, 520.0, 1100.0, 0.16, ::frame)), ::draw)
}
