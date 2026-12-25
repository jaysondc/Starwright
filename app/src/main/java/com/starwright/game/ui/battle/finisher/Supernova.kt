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
 * The finisher for a Supernova.
 *
 * Converted from design/finishers, where the choreography was worked out and approved: times are scene time, and the
 * numbers match the design board.
 */

/** Every star, wide awake: all the stars she has relit pour into her. It plays in full; there is no skipping it. */
internal fun Kit.supernova(): Finisher {
    val n = letters.size
    val col = 0xFF6B7A.rgb
    val GOLD = WC.gold
    val PALE = WC.goldPale
    val wake = 860.0
    val stream = 1750.0
    val change = 2650.0
    val awake = 3700.0
    val power = 4450.0
    val dash = 5050.0
    val upper = 5230.0
    val air = 5640.0
    // Nine hits, closer and closer together: one for each letter.
    val HITS = listOf(5900.0, 6200.0, 6460.0, 6690.0, 6890.0, 7060.0, 7200.0, 7320.0, 7430.0)
    val spike = 7960.0
    val crash = 8170.0
    val high = 8720.0
    val fire = 10500.0
    val ground = 10900.0
    val hit = 11480.0
    val go = hit + 200.0
    val night = go + 2500.0
    val landAt = go + 3300.0
    val end = go + 4500.0
    val AY = -900.0
    // where he hangs in the air
    val ANG = List(9) { -0.5 + it * (TAU * 4 / 9) } // skipping round the nine points draws a star
    val pose = wren(listOf(
        k(0.0), k(560.0, "eyes" to "closed", "bx" to -26.0, "by" to -44.0), k(wake + 300.0, "eyes" to "open", "head" to -0.18, "look" to 0.3),
        k(stream, "bx" to -33.0, "by" to -58.0, "hx" to 33.0, "hy" to -56.0, "sa" to 0.3, "head" to -0.14),
        k(change - 200.0, "eyes" to "closed", "head" to 0.0, "lift" to 0.6, "toe" to 1.0, "y" to -14.0, "flare" to 0.3),
        k(change + 400.0, "y" to -44.0, "lift" to 1.0, "hx" to 34.0, "hy" to -66.0, "sa" to 0.1, "sg" to 0.24, "bx" to -34.0, "by" to -66.0), k(awake - 1.0, "flare" to 0.8),
        k(awake, "awake" to 1.0, "tier" to 5.0, "tint" to 0.4, "charge" to 0.4), k(awake + 330.0), k(awake + 430.0, "eyes" to "wide", e = "o"), k(power - 60.0, "y" to -40.0),
        k(power + 160.0, "y" to 0.0, "kneel" to 0.35, "sq" to 0.94, "eyes" to "focus", "hx" to 26.0, "hy" to -44.0, "sa" to 0.5, "sg" to 0.3, "bx" to -28.0, "by" to -40.0, "mouth" to "flat", "charge" to 1.0, e = "i"),
        k(power + 420.0, "kneel" to 0.15, "sq" to 1.0, "flare" to 1.0), k(dash, "lean" to 0.2, "kneel" to 0.45, "sa" to -0.6, "hx" to 14.0, "hy" to -40.0),
        k(upper, "x" to FX - 44.0, "lean" to 0.34, "sa" to 2.1, "hx" to 32.0, "hy" to -30.0, "kneel" to 0.1, e = "i"),
        k(upper + 110.0, "sa" to 0.1, "hx" to 24.0, "hy" to -82.0, "lean" to -0.1, "sq" to 1.12, "toe" to 1.0, e = "o"), k(upper + 330.0, "sq" to 1.0),
        k(upper + 400.0, "y" to -20.0, "alpha" to 1.0),
    ))
    val fly = wren(listOf(
        k(0.0, "x" to 0.0, "awake" to 1.0, "tier" to 5.0, "tint" to 0.4, "charge" to 0.7, "eyes" to "focus", "mouth" to "flat", "lean" to 0.5, "hx" to 34.0, "hy" to -50.0, "sa" to 1.5, "sg" to 0.24, "bx" to -34.0, "by" to -58.0, "lift" to 1.0, "flare" to 1.0, "toe" to 1.0),
    ))
    val smash = wren(listOf(
        k(HITS[8], "x" to 0.0, "awake" to 1.0, "tier" to 5.0, "tint" to 0.4, "charge" to 1.0, "eyes" to "focus", "mouth" to "flat", "hx" to 8.0, "hy" to -84.0, "sa" to -0.4, "sg" to 0.12, "bh" to 1.0, "bsg" to 0.2, "lift" to 0.8, "toe" to 1.0, "flare" to 0.6, "lean" to -0.1),
        k(spike - 90.0, "sa" to -0.95, "lean" to -0.22, "sq" to 0.97), k(spike, "sa" to 2.6, "hx" to 30.0, "hy" to -46.0, "lean" to 0.4, "sq" to 1.06, e = "l"),
        k(spike + 300.0),
    ))
    val orb = wren(listOf(
        k(high, "x" to 0.0, "awake" to 1.0, "tier" to 5.0, "tint" to 0.4, "charge" to 1.0, "eyes" to "closed", "mouth" to "flat", "hx" to 26.0, "hy" to -66.0, "sa" to 0.2, "sg" to 0.26, "bx" to -32.0, "by" to -54.0, "lift" to 0.8, "toe" to 1.0, "flare" to 0.3),
        k(high + 500.0, "hx" to 10.0, "hy" to -86.0, "sa" to 0.02, "sg" to 0.2, "bh" to 1.0, "bsg" to 0.1), k(fire - 420.0, "flare" to 0.8),
        k(fire - 330.0, "eyes" to "wide", e = "o"), k(fire - 90.0, "hy" to -90.0, "sa" to -0.35, "lean" to -0.12, "eyes" to "focus", "mouth" to "flat"),
        k(fire + 40.0, "sa" to 2.7, "hx" to 28.0, "hy" to -50.0, "lean" to 0.26, "flare" to 1.0, e = "i"), k(ground),
    ))
    val down = wren(listOf(
        k(go + 1500.0, "y" to -560.0, "awake" to 1.0, "tier" to 5.0, "tint" to 0.3, "lift" to 1.0, "flare" to 0.5, "toe" to 1.0, "eyes" to "closed", "mouth" to "soft", "bx" to -32.0, "by" to -56.0),
        k(landAt, "y" to 0.0, e = "o"), k(landAt + 120.0, "sq" to 0.97, "toe" to 0.0, "lift" to 0.2, "flare" to 0.0), k(landAt + 330.0, "sq" to 1.0, "tint" to 0.0),
        k(landAt + 331.0, "awake" to 0.0), k(landAt + 520.0, "sq" to 1.03, "bx" to -10.0, "by" to -62.0, "mouth" to "o", "head" to -0.12), k(landAt + 900.0),
        k(landAt + 1100.0, "sq" to 1.0, "bx" to -19.0, "by" to -33.0, "mouth" to "flat", "head" to 0.0, "lift" to 0.0), k(landAt + 1220.0, "eyes" to "calm"),
    ))
    // Which way her scarf streams: behind her, whatever way she is moving.
    val breeze = gust(listOf(
        k(awake), k(awake + 520.0, "n" to 1.0, e = "o"), k(power - 60.0, "w" to PI + 0.45), k(power + 200.0, "w" to PI + 1.0, e = "o"), k(dash, "w" to PI + 0.35),
        k(dash + 70.0, "w" to PI), k(upper), k(upper + 160.0, "w" to PI / 2 + 0.35, e = "o"), k(spike - 90.0, "w" to PI + 0.5), k(spike + 160.0, "w" to PI + 0.9),
        k(high, "w" to PI - 0.12), k(fire - 400.0, "w" to PI + 0.45), k(fire - 60.0, "w" to PI + 0.2), k(fire + 90.0, "w" to PI + 1.15, e = "o"), k(ground),
        k(go + 1500.0, "w" to PI + 1.2), k(landAt - 200.0, "w" to PI + 0.9), k(landAt + 100.0, "w" to PI - 0.35, "n" to 0.7), k(landAt + 330.0, "n" to 0.0),
    ))
    val cam = camera(listOf(
        k(wake + 100.0, "x" to -40.0, "y" to -190.0, "z" to 1.1), k(stream, "x" to -30.0, "y" to -270.0, "z" to 0.96), k(change - 60.0, "x" to WX, "y" to -100.0, "z" to 1.8),
        k(awake, "x" to WX, "y" to -112.0, "z" to 1.9), k(awake + 260.0, "x" to WX, "y" to -119.0, "z" to 3.9, e = "o"), k(power - 160.0, "x" to WX, "y" to -118.0, "z" to 4.15),
        k(power + 120.0, "x" to -40.0, "y" to -120.0, "z" to 1.35, e = "o"), k(dash, "x" to -30.0, "y" to -120.0, "z" to 1.42),
        k(upper, "x" to 74.0, "y" to -100.0, "z" to 1.65, e = "i"), k(upper + 80.0, "x" to 80.0, "y" to -120.0, "z" to 1.6), k(air, "x" to FX, "y" to AY - 70.0, "z" to 1.12),
        k(spike, "x" to FX, "y" to AY - 80.0, "z" to 1.16), k(crash, "x" to FX - 20.0, "y" to -150.0, "z" to 1.05, e = "i"), k(high, "x" to 60.0, "y" to -150.0, "z" to 1.1),
        k(ground, "x" to FX, "y" to -150.0, "z" to 1.5, e = "l"), k(hit, "x" to FX, "y" to -200.0, "z" to 1.08), k(go),
        k(go + 160.0, "x" to 10.0, "y" to -270.0, "z" to 0.72, e = "o"), k(night - 300.0, "x" to 0.0, "y" to -260.0, "z" to 0.76),
        k(landAt - 100.0, "x" to -30.0, "y" to -140.0, "z" to 1.15), k(landAt + 900.0, "x" to -36.0, "y" to -130.0, "z" to 1.25),
    ) + home(end))
    // The stars she has relit, scattered over the whole sky.
    val SKY = relitSky(wake, stream)
    fun puff(g: Pen, x: Double, y: Double, r: Double, c: Int, seed: Int) {
        g.ink(c)
        g.begin()
        for (i in 0 until 6) {
            val px = x + (i - 2.5) * r * 0.62
            val q = r * (0.62 + 0.4 * hash(i, seed)) * (1.0 - abs(i - 2.5) * 0.12)
            g.moveTo(px + q, y)
            g.arc(px, y, q, 0.0, TAU)
        }
        g.fill()
    }
    // Clouds that part around a point: k 0 closed, 1 wide open.
    fun cloudRing(g: Pen, x: Double, y: Double, k: Double, tone: Int, lit: Int, seed: Int, a: Double = 1.0) {
        g.save()
        g.alpha *= (if (a == null) 1.0 else a)
        for (j in 0 until 3) {
            for (i in 0 until 12) {
                val an = i.d / 12.0 * TAU + j * 0.26
                val r = (26.0 + j * 78.0) * (0.6 + 0.4 * k) + 175.0 * k
                puff(g, x + cos(an) * r * 1.15, y + sin(an) * r * 0.34, 34.0 + 10.0 * j, mixHex(tone, lit, (2.0 - j) / 2.0 * 0.8 * k + 0.12 * hash(i, seed + j)), seed + i)
            }
        }
        g.restore()
    }
    val ORB = P2(195.0, 190.0)
    fun theOrb(g: Pen, x: Double, y: Double, r: Double, s: Double) {
        glow(g, x, y, r * 2.5, col, 0.55)
        glow(g, x, y, r * 1.8, GOLD, 0.8)
        circle(g, x, y, r)
        g.ink(GOLD)
        g.fill()
        circle(g, x, y, r * 0.86)
        g.ink(0xFFE9A6.rgb)
        g.fill()
        circle(g, x, y, r * 0.66)
        g.ink(0xFFFFFF.rgb)
        g.fill()
        star4(g, x, y, r * 0.5, r * 0.16, s * 0.0006)
        g.ink(GOLD)
        g.fill()
    }
    fun pillar(g: Pen, x: Double, y0: Double, y1: Double, w: Double) {
        val q = g.linear(x - w, 0.0, x + w, 0.0)
        listOf(T2(0.0, rgba(col, 0.0)), T2(0.14, rgba(col, 0.85)), T2(0.26, GOLD), T2(0.4, 0xFFFFFF.rgb), T2(0.6, 0xFFFFFF.rgb), T2(0.74, GOLD), T2(0.86, rgba(col, 0.85)), T2(1.0, rgba(col, 0.0))).forEach { p -> q.stop(p.v0, p.v1) }
        g.ink(q)
        g.fillRect(x - w, y0, w * 2.0, y1 - y0)
    }
    // Noon, for a moment.
    fun noon(g: Pen, c: Shot, a: Double) {
        if (a <= 0.005) { return }
        g.save()
        g.alpha = a
        val gy = H / 2.0 - c.y * c.z
        val q = g.linear(0.0, 0.0, 0.0, gy)
        q.stop(0.0, 0x2F86E0.rgb)
        q.stop(0.6, 0x8FD0F7.rgb)
        q.stop(1.0, 0xFFF1CC.rgb)
        g.ink(q)
        g.cover()
        glow(g, W / 2.0 + (FX - c.x) * c.z, 90.0, 330.0, 0xFFFFFF.rgb, 0.95)
        g.ink(0x3F9ED6.rgb)
        g.fillRect(left, gy - 74.0, wide, 80.0)
        g.ink(rgba(0xFFFFFF, 0.55))
        for (i in 0 until 12) { g.fillRect(left + hash(i, 121) * wide, gy - 66.0 + 44.0 * hash(i, 122), 18.0 + 30.0 * hash(i, 123), 2.0) }
        g.save()
        g.translate(left, 0.0)
        g.scale(wide / W, 1.0)
        g.ink(0x6FB58A.rgb)
        g.begin()
        g.moveTo(0.0, gy - 26.0)
        g.quadTo(90.0, gy - 66.0, 190.0, gy - 24.0)
        g.quadTo(290.0, gy - 52.0, W, gy - 30.0)
        g.lineTo(W, gy + 10.0)
        g.lineTo(0.0, gy + 10.0)
        g.fill()
        g.restore()
        g.ink(0x8CC777.rgb)
        g.fillRect(left, gy - 6.0, wide, 12.0)
        val f = g.linear(0.0, gy, 0.0, H)
        f.stop(0.0, 0x79B866.rgb)
        f.stop(1.0, 0x3E7F63.rgb)
        g.ink(f)
        g.fillRect(left, gy + 4.0, wide, bottom - gy)
        g.restore()
    }
    fun hitShake(s: Double): Double {
        var a = 0.0
        for (i in 0 until 9) { a += shakeAt(s, HITS[i], 130.0, 5.0) }
        return a
    }
    fun slash(g: Pen, i: Int, s: Double) {
        val u = (s - HITS[i]) / 90.0
        val a = ANG[i]
        val L = 330.0
        val dx = cos(a)
        val dy = sin(a)
        val e = EASE.o(maxOf(0.0, minOf(1.0, u + 0.75)))
        val last = 1.0 - ramp(s, spike - 120.0, spike)
        val hot = 1.0 - ramp(s, HITS[i], HITS[i] + 300.0)
        if (e <= 0.0 || last <= 0.0) { return }
        val x0 = FX - dx * L
        val y0 = AY - 76.0 - dy * L
        val x1 = lerp(x0, FX + dx * L, e)
        val y1 = lerp(y0, AY - 76.0 + dy * L, e)
        val w = 3.0 + 11.0 * hot + 5.0 * bump(s, HITS[8] + 60.0, 400.0)
        listOf(T3(1.9, (if (i % 2 != 0) col else GOLD), 0.55), T3(0.8, 0xFFFFFF.rgb, 1.0)).forEach { q ->
            g.ink(rgba(q.v1, q.v2 * last * (0.65 + 0.35 * hot)))
            g.begin()
            g.moveTo(x0, y0)
            g.lineTo((x0 + x1) / 2.0 - dy * w * q.v0 * 0.5, (y0 + y1) / 2.0 + dx * w * q.v0 * 0.5)
            g.lineTo(x1, y1)
            g.lineTo((x0 + x1) / 2.0 + dy * w * q.v0 * 0.5, (y0 + y1) / 2.0 - dx * w * q.v0 * 0.5)
            g.fill()
        }
    }
    fun frame(g: Pen, u: Double) {
        impact(g, u, T3(0xFFF4D6.rgb, 0x1A0818.rgb, 0xFF5168.rgb), T3(0x1A0818.rgb, 0xF2C14E.rgb, 0xFFFFFF.rgb)) { q, m ->
            wedges(q, 195.0, 640.0, 80, 150.0, 111, (if (m.first) 0xFF5168.rgb else 0xFF5168.rgb), 0.05, PI, TAU)
            wedges(q, 195.0, 640.0, 54, 210.0, 112, m.ink, 0.034)
            // Clouds thrown aside
            for (i in 0 until 7) {
                listOf(-1.0, 1.0).forEach { d ->
                    val y = 60.0 + i * 62.0
                    val x = 195.0 + d * (150.0 + i * 7.0 + 26.0 * hash(i, 113))
                    puff(q, x + d * 46.0, y, 58.0, m.ink, 114 + i)
                    puff(q, x + d * 54.0, y - 7.0, 50.0, (if (m.first) 0xFFFFFF.rgb else 0xFF5168.rgb), 114 + i)
                }
            }
            q.ink(m.ink)
            q.begin()
            q.moveTo(84.0, -20.0)
            q.lineTo(306.0, -20.0)
            q.lineTo(292.0, 640.0)
            q.lineTo(98.0, 640.0)
            q.fill()
            q.ink((if (m.first) 0xFFFFFF.rgb else 0xFFFFFF.rgb))
            q.begin()
            q.moveTo(100.0, -20.0)
            q.lineTo(290.0, -20.0)
            q.lineTo(276.0, 650.0)
            q.lineTo(114.0, 650.0)
            q.fill()
            q.ink((if (m.first) 0xF2C14E.rgb else 0xF2C14E.rgb))
            listOf(P2(112.0, 14.0), P2(142.0, 5.0), P2(250.0, 6.0), P2(264.0, 13.0)).forEach { b -> q.fillRect(b.v0, -20.0, b.v1, 660.0) }
            jag(q, 195.0, 650.0, 268.0, 21, 115, m.ink, 0.6)
            jag(q, 195.0, 650.0, 236.0, 21, 116, (if (m.first) 0xF2C14E.rgb else 0xFF5168.rgb), 0.58)
            jag(q, 195.0, 650.0, 176.0, 19, 117, 0xFFFFFF.rgb, 0.62)
            q.save()
            q.translate(195.0, 744.0)
            q.scale(1.75, 1.75)
            foe(q, x = 0.0, y = 0.0, r = -0.24, sy = 0.86, sx = 1.08, tint = 0x1A0818.rgb, fit = true)
            q.restore()
            // She is the small dark shape at the top of the light.
            circle(q, 195.0, 118.0, 84.0)
            q.ink(m.ink)
            q.fill()
            circle(q, 195.0, 118.0, 74.0)
            q.ink((if (m.first) 0xF2C14E.rgb else 0xFFFFFF.rgb))
            q.fill()
            wrenAt(q, fly, 0.0, at = P2(200.0, 166.0), s = 0.95, r = 0.25, wind = PI + 0.55, tint = 0x1A0818.rgb)
        }
    }
    fun draw(g: Pen, s: Double, T: Double) {
        if (s >= high && s < ground) {
            val u = ramp(s, high, fire - 420.0)
            val sh = 2.5 * u * (if (s < fire - 330.0) 1.0 else 0.0) + shakeAt(s, fire, 420.0, 10.0)
            val st = floor(T / 30.0).toInt()
            val r = 92.0 * EASE.io(ramp(s, high + 420.0, fire - 420.0)) + 5.0 * sin(s * 0.03) * u
            val hush = ramp(s, fire - 400.0, fire - 300.0) * (1.0 - ramp(s, fire - 60.0, fire))
            val open = EASE.o(ramp(s, fire + 60.0, ground))
            g.save()
            g.translate((hash(st, 1) - 0.5) * 2.0 * sh, (hash(st, 2) - 0.5) * 2.0 * sh)
            nebula(g, col, s)
            glow(g, 195.0, 760.0, 330.0, col, 0.25 + 0.3 * u)
            // The gathered stars, falling inward
            for (i in 0 until 130) {
                val v = (s - high - 200.0 - 1150.0 * hash(i, 131)) / 620.0
                if (v <= 0.0 || v >= 1.0) { continue }
                val a = hash(i, 132) * TAU + v * 1.7
                val d = 520.0 * (1.0 - v).pow(1.5) + r * 0.6
                val a2 = a - 0.09
                val d2 = d + 34.0 * (1.0 - v) + 8.0
                val c = SKY[i % 90].c
                g.pen(rgba(c, 0.8))
                g.lineWidth = 2.4
                g.round = true
                g.begin()
                g.moveTo(ORB.v0 + cos(a) * d, ORB.v1 + sin(a) * d)
                g.lineTo(ORB.v0 + cos(a2) * d2, ORB.v1 + sin(a2) * d2)
                g.stroke()
                star4(g, ORB.v0 + cos(a) * d, ORB.v1 + sin(a) * d, 7.0, 2.4, a)
                g.ink(0xFFFFFF.rgb)
                g.fill()
            }
            for (i in 0 until n) {
                val a = i.d / n * TAU + s * 0.0022
                val d = 168.0 - 60.0 * u
                plate(g, ORB.v0 + cos(a) * d, ORB.v1 + sin(a) * d * 0.95, letters[i], 27.0, 0.0, GOLD, ramp(s, high + 200.0, high + 420.0) * (1.0 - ramp(s, fire - 620.0, fire - 430.0)))
            }
            for (j in 0 until 3) {
                for (i in 0 until deck) {
                    puff(g, left + i * 86.0 + j * 40.0 - 20.0 + 6.0 * sin(s * 0.0007 + i), 742.0 + j * 46.0, 50.0, mixHex(listOf(0x3A2C66.rgb, 0x2E2356.rgb, 0x221A45.rgb)[j], 0xFFC98A.rgb, 0.3 * u * (1.0 - j * 0.3)), 140 + i + j * 9)
                }
            }
            cloudRing(g, 195.0, 752.0, open, 0x4A3878.rgb, 0xFFE3A6.rgb, 150, ramp(s, fire + 40.0, fire + 120.0))
            val y = lerp(600.0, 474.0, EASE.o(ramp(s, high, high + 500.0))) + 5.0 * sin(s * 0.003) * (1.0 - ramp(s, fire - 90.0, fire))
            if (s < fire + 40.0) {
                if (r > 1.0) { theOrb(g, ORB.v0, ORB.v1, r * (1.0 - 0.12 * hush), s) }
            } else {
                val b = 118.0 * (1.0 + 0.05 * sin(s * 0.09))
                g.ink(0xFFF4D6.rgb)
                pillar(g, 195.0, 506.0, lerp(480.0, H + 20.0, EASE.i(ramp(s, fire + 40.0, fire + 160.0))), b)
                glow(g, 195.0, 514.0, 190.0, 0xFFFFFF.rgb, 0.95)
                jag(g, 195.0, 516.0, 126.0, 16, floor(s / 40.0).toInt(), 0xFFFFFF.rgb, 0.7)
                g.ink(rgba(0xFFFFFF, 0.95))
                if (open > 0.0) {
                    g.begin()
                    g.ellipse(195.0, 758.0, 150.0 * open, 40.0 * open, 0.0, 0.0, TAU)
                    g.fill()
                }
            }
            aura(g, 195.0, y, 1.15, s, col)
            wrenAt(g, orb, s, wind = breeze(s).w, len = breeze(s).n, at = P2(195.0, y), s = 1.25)
            if (hush > 0.0) {
                val v = g.radial(195.0, 330.0, 90.0, 420.0)
                v.stop(0.0, rgba(0x04050D, 0.0))
                v.stop(1.0, rgba(0x04050D.rgb, 0.85 * hush))
                g.ink(v)
                g.cover()
            }
            if (s > fire) { streaks(g, PI / 2, s, 0.8, 0xFFF4D6.rgb, 40, -6.0) }
            val wh = maxOf(1.0 - ramp(s, high, high + 160.0), ramp(s, ground - 110.0, ground))
            if (wh > 0.01) {
                g.ink(rgba((if (s < fire) 0x04050D.rgb else 0xFFF4D6.rgb), wh))
                g.cover()
            }
            g.restore()
            return
        }
        val day = (if (s < go) 0.0 else 1.0 - EASE.s(ramp(s, night - 700.0, night + 300.0)))
        val tr = minOf(ramp(s, change - 80.0, change + 220.0), 1.0 - ramp(s, awake, awake + 200.0))
        stage(g, s, T, cam, end, col, stars = 1.0 - day, warm = 0.3 * ramp(s, awake, awake + 300.0) * (1.0 - ramp(s, upper + 200.0, air)) + 0.25 * ramp(s, ground, hit) * (if (s < go) 1.0 else 0.0), shake = shakeAt(s, awake, 260.0, 6.0) + (if (s > power && s < dash) 3.0 else 0.0) + shakeAt(s, upper, 260.0, 7.0) + hitShake(s) + shakeAt(s, crash, 420.0, 12.0) + 4.0 * ramp(s, ground + 100.0, hit) * (if (s < hit) 1.0 else 0.0) + shakeAt(s, go, 700.0, 14.0), back = { c, k ->
            noon(g, c, day * k)
            if (tr > 0.0) {
                // the light she changes in
                g.save()
                g.alpha = tr
                val q = g.radial(195.0, 410.0, 20.0, 520.0)
                q.stop(0.0, 0xFFE9B8.rgb)
                q.stop(0.3, 0xFF9AA8.rgb)
                q.stop(0.65, 0x8A4FC2.rgb)
                q.stop(1.0, 0x241556.rgb)
                g.ink(q)
                g.cover()
                for (i in 0 until 18) {
                    val a = i.d / 18.0 * TAU + s * 0.0007
                    g.ink((if (i % 2 != 0) rgba(0xFFFFFF, 0.13) else rgba(0xFFE9A6, 0.16)))
                    g.begin()
                    g.moveTo(195.0, 410.0)
                    g.lineTo(195.0 + cos(a) * 900.0, 410.0 + sin(a) * 900.0)
                    g.lineTo(195.0 + cos(a + 0.2) * 900.0, 410.0 + sin(a + 0.2) * 900.0)
                    g.fill()
                }
                for (i in 0 until 46) {
                    val v = (s * 0.00055 * (0.6 + hash(i, 161)) + hash(i, 162)) % 1.0
                    sparkle(g, left + hash(i, 163) * wide, H * (1.05 - 1.1 * v), 4.0 + 9.0 * hash(i, 164), (if (i % 3 != 0) 0xFFFFFF.rgb else PALE), sin(PI * v), s * 0.002 + i)
                }
                g.restore()
            }
        }) { c, k ->
            if (s < upper + 400.0) {
                if (tr < 0.99) {
                    foe(g, x = FX, y = 0.0, r = (if (s > upper) 0.0 else 0.05 * ramp(s, power, dash)), rim = mixHex(col, GOLD, ramp(s, awake, power)), rk = 0.85 * k, a = (if (s < upper) 1.0 - tr else 0.0))
                }
                SKY.forEachIndexed { i, q ->
                    val on = EASE.b(ramp(s, q.on, q.on + 260.0))
                    if (on <= 0.0) { return@forEachIndexed }
                    val u = ramp(s, q.go, q.go + 620.0)
                    if (u >= 1.0) { return@forEachIndexed }
                    val e = EASE.i(u)
                    val an = sin(PI * u) * (if (i % 2 != 0) 1.0 else -1.0) * 120.0
                    val x = lerp(q.x, WX, e) + an * 0.7
                    val y = lerp(q.y, -70.0, e)
                    if (u > 0.0) {
                        val e2 = EASE.i(maxOf(0.0, u - 0.09))
                        val a2 = sin(PI * maxOf(0.0, u - 0.09)) * (if (i % 2 != 0) 1.0 else -1.0) * 120.0
                        g.pen(rgba(q.c, 0.75))
                        g.lineWidth = q.r * 0.7
                        g.round = true
                        g.begin()
                        g.moveTo(x, y)
                        g.lineTo(lerp(q.x, WX, e2) + a2 * 0.7, lerp(q.y, -70.0, e2))
                        g.stroke()
                    }
                    glow(g, x, y, q.r * 5.0 * on, q.c, 0.6)
                    star4(g, x, y, q.r * 1.5 * on, q.r * 0.5 * on, 0.0)
                    g.ink(0xFFFFFF.rgb)
                    g.fill()
                }
                val cr = ramp(s, power + 100.0, power + 330.0)
                if (cr > 0.0) {
                    cracks(g, WX, cr, 110.0, GOLD, 171)
                    if (s < upper) { rubble(g, WX, ramp(s, power + 100.0, dash + 200.0), 7.0, 20, 172, 150.0) }
                    val v = ramp(s, power + 90.0, power + 600.0)
                    if (v < 1.0) {
                        ring(g, WX, 0.0, 300.0 * EASE.o(v), 7.0 * (1.0 - v), 0xFFFFFF.rgb, 1.0 - v, 0.2)
                        ring(g, WX, 0.0, 220.0 * EASE.o(v), 5.0 * (1.0 - v), col, 1.0 - v, 0.2)
                    }
                }
                if (s >= awake) {
                    aura(g, lerp(WX, FX - 44.0, EASE.i(ramp(s, dash, upper))), liftOf(pose, s), ramp(s, awake, awake + 140.0) * (0.8 + 0.45 * ramp(s, power, power + 200.0)), s, col)
                }
                val lit = minOf(ramp(s, stream + 350.0, change + 60.0), 1.0)
                fun rib(near: Boolean) = ribbonsRound(g, s, liftOf(pose, s), near, tr)
                for (i in 0 until n) {
                    val a = i.d / n * TAU + s * 0.0018 + 3.0 * ramp(s, change, awake)
                    val rr = 78.0 - 14.0 * ramp(s, change, awake)
                    val p = lettersUp(i, s, P2(WX + cos(a) * rr, -78.0 + liftOf(pose, s) + sin(a) * rr))
                    plate(g, p.v0, p.v1, letters[i], p.v2 * (1.0 - 0.35 * tr), p.v3, (if (s > 500.0) GOLD else null), 1.0 - ramp(s, awake - 160.0, awake))
                }
                rib(false)
                if (s >= dash && s < upper) {
                    for (i in 4 downTo 1) {
                        wrenAt(g, pose, s - i * 22.0, wind = breeze(s).w, len = breeze(s).n, tint = (if (i % 2 != 0) GOLD else col), a = 0.35)
                    }
                }
                if (s < upper + 180.0) {
                    wrenAt(g, pose, s, wind = breeze(s).w, len = breeze(s).n)
                    if (lit > 0.0 && s < awake + 200.0) {
                        val a = (if (s < awake) lit else 1.0 - ramp(s, awake, awake + 200.0))
                        glow(g, WX, -60.0 + liftOf(pose, s), 130.0, PALE, 0.8 * a)
                        wrenAt(g, pose, s, wind = breeze(s).w, len = breeze(s).n, tint = 0xFFFFFF.rgb, a = 0.99 * a)
                    }
                }
                rib(true)
                val ob = ramp(s, awake, awake + 460.0)
                if (ob > 0.0 && ob < 1.0) {
                    ring(g, WX, -100.0, 230.0 * EASE.o(ob), 8.0 * (1.0 - ob), 0xFFFFFF.rgb, 1.0 - ob)
                    for (i in 0 until 18) {
                        val a = i.d / 18.0 * TAU
                        sparkle(g, WX + cos(a) * 170.0 * EASE.o(ob), -100.0 + sin(a) * 170.0 * EASE.o(ob), 9.0 * (1.0 - ob) + 1.0, (if (i % 2 != 0) PALE else 0xFFB3C7.rgb), 1.0 - ob, a)
                    }
                }
            }
            if (s >= upper && s < crash) {
                var jx = 0.0
                var jy = 0.0
                var jr = 0.0
                var struck = bump(s, upper - 60.0, 220.0)
                HITS.forEachIndexed { i, t ->
                    if (s >= t) {
                        val v = 1.0 - ramp(s, t, t + 150.0)
                        jx += cos(ANG[i]) * 16.0 * v
                        jy += sin(ANG[i]) * 16.0 * v
                        jr += (if (i % 2 != 0) 0.55 else -0.42)
                        struck = maxOf(struck, 1.0 - ramp(s, t, t + 110.0))
                    }
                }
                val u = EASE.o(ramp(s, upper, air))
                val d = EASE.i(ramp(s, spike, crash))
                if (s < air) {
                    val q = g.linear(0.0, 0.0, 0.0, AY)
                    q.stop(0.0, rgba(GOLD, 0.0))
                    q.stop(1.0, rgba(PALE, 0.8 * (1.0 - ramp(s, air - 330.0, air))))
                    g.ink(q)
                    g.begin()
                    g.moveTo(FX - 6.0, 0.0)
                    g.lineTo(FX + 6.0, 0.0)
                    g.lineTo(FX + 26.0, AY * u - 40.0)
                    g.lineTo(FX - 26.0, AY * u - 40.0)
                    g.fill()
                }
                for (i in 0 until 9) { slash(g, i, s) }
                val st = bump(s, HITS[8] + 80.0, 420.0)
                if (st > 0) { glow(g, FX, AY - 76.0, 330.0 * st, GOLD, 0.6 * st) }
                foe(g, x = FX + jx, y = (AY * u + 6.0 * sin(s * 0.006)) * (1.0 - d) + jy, r = -0.35 * u + jr * (1.0 - d) + 2.6 * d, sy = (if (d > 0.0) 1.12 else 1.0), rim = GOLD, rk = 1.0, tint2 = 0xFFFFFF.rgb, k = 0.75 * struck)
                if (s < upper + 300.0) {
                    val v = ramp(s, upper, upper + 300.0)
                    jag(g, FX - 8.0, -60.0, 40.0 + 70.0 * v, 13, 181, rgba(0xFFFFFF.rgb, 1.0 - v))
                    ring(g, FX - 8.0, -60.0, 200.0 * EASE.o(v), 6.0 * (1.0 - v), GOLD, 1.0 - v)
                }
                HITS.forEachIndexed { i, t ->
                    val v = ramp(s, t, t + 260.0)
                    if (v > 0.0 && v < 1.0) {
                        jag(g, FX + cos(ANG[i]) * 14.0, AY - 76.0 + sin(ANG[i]) * 14.0, 26.0 + 44.0 * EASE.o(v), 11, 190 + i, rgba(0xFFFFFF.rgb, 1.0 - v))
                        plate(g, FX + cos(ANG[i] + 0.8) * (40.0 + 90.0 * v), AY - 76.0 + sin(ANG[i] + 0.8) * (40.0 + 90.0 * v), letters[spread(i)], 40.0 - 10.0 * v, (if (i % 2 != 0) 1.0 else -1.0) * v, (if (i % 2 != 0) col else GOLD), 1.0 - v * v)
                    }
                    // She crosses with each hit, then is gone again.
                    val w = (s - t + 70.0) / 190.0
                    if (w > 0.0 && w < 1.0) {
                        val e = lerp(-270.0, 270.0, EASE.io(w))
                        val dir = cos(ANG[i]) < 0.0
                        for (j in 3 downTo 0) {
                            val q = e - j * 26.0
                            wrenAt(g, fly, s, at = P2(FX + cos(ANG[i]) * q, AY - 30.0 + sin(ANG[i]) * q), s = 0.95, flip = dir, wind = ANG[i] + PI, r = (if (dir) -1.0 else 1.0) * sin(ANG[i]) * 0.9, tint = (if (j != 0) (if (j % 2 != 0) GOLD else col) else null), a = (if (j != 0) 0.4 else 1.0))
                        }
                    }
                }
                val ap = ramp(s, HITS[8] + 190.0, HITS[8] + 260.0)
                if (ap > 0.0 && s < spike + 170.0) {
                    val y = AY - 118.0
                    aura(g, FX - 62.0, y, 0.9 * ap, s, col)
                    wrenAt(g, smash, s, wind = breeze(s).w, len = breeze(s).n, at = P2(FX - 62.0, y), s = 0.95, a = ap)
                }
                if (s >= spike) {
                    val v = ramp(s, spike, spike + 200.0)
                    jag(g, FX - 6.0, AY - 110.0, 60.0 + 80.0 * v, 15, 201, rgba(0xFFFFFF.rgb, 1.0 - v))
                    val q = g.linear(0.0, AY, 0.0, AY * (1.0 - d))
                    q.stop(0.0, rgba(col, 0.0))
                    q.stop(1.0, rgba(PALE, 0.9))
                    g.ink(q)
                    g.begin()
                    g.moveTo(FX - 4.0, AY)
                    g.lineTo(FX + 4.0, AY)
                    g.lineTo(FX + 34.0, AY * (1.0 - d) - 60.0)
                    g.lineTo(FX - 34.0, AY * (1.0 - d) - 60.0)
                    g.fill()
                }
            }
            if (s >= crash && s < go) {
                cracks(g, FX, 1.0, 170.0, rgba(0xFFB3A0.rgb, 0.9), 211)
                g.ink(0x0C0A1E.rgb)
                g.begin()
                g.ellipse(FX, 4.0, 88.0, 15.0, 0.0, 0.0, TAU)
                g.fill()
                val q = ramp(s, hit, go)
                val lt = ramp(s, ground, hit)
                val up = EASE.s(ramp(s, ground + 60.0, ground + 300.0))
                if (lt > 0.0 && s < hit) {
                    val w = 30.0 + 120.0 * lt * lt
                    val v = g.linear(FX - w, 0.0, FX + w, 0.0)
                    v.stop(0.0, rgba(GOLD, 0.0))
                    v.stop(0.5, rgba(PALE, 0.25 + 0.6 * lt))
                    v.stop(1.0, rgba(GOLD, 0.0))
                    g.ink(v)
                    g.fillRect(FX - w, -1100.0, w * 2.0, 1104.0)
                    cloudRing(g, FX, -400.0, EASE.o(lt), 0x2A2350.rgb, 0xFFE3A6.rgb, 212, 1.0)
                }
                foe(g, x = FX, y = 6.0, r = lerp(-0.42, 0.06, up) + 0.1 * q, sy = (0.86 + 0.12 * up) * (1.0 - 0.25 * q), sx = 1.0 + 0.1 * q, rim = (if (lt > 0.0) PALE else col), rk = 0.9, tint2 = 0xFFFFFF.rgb, k = 0.35 * lt + 0.65 * q)
                blast(g, FX, 0.0, ramp(s, crash, crash + 540.0), 170.0, 0xFFB08A.rgb, 213)
                rubble(g, FX, 0.7 * ramp(s, ground + 100.0, hit) + 0.5 * q, 8.0, 20, 214, 170.0)
                val hd = ramp(s, hit - 170.0, hit)
                if (hd > 0.0 && s < hit) {
                    val y = lerp(-700.0, -90.0, hd * hd)
                    pillar(g, FX, -1100.0, y, 88.0)
                    glow(g, FX, y, 120.0, PALE, 0.9)
                    g.ink(0xFFFFFF.rgb)
                    g.begin()
                    g.ellipse(FX, y, 60.0, 46.0, 0.0, 0.0, TAU)
                    g.fill()
                }
                if (q > 0.0) {
                    pillar(g, FX, -1100.0, 2.0, 92.0 + 26.0 * q)
                    cloudRing(g, FX, -400.0, 1.0, 0x6A4A86.rgb, 0xFFF4D6.rgb, 212, 1.0)
                    foe(g, x = FX, y = 6.0, r = 0.06 + 0.1 * q, sy = 0.98 - 0.25 * q, sx = 1.0 + 0.1 * q, tint = 0x7A2A3A.rgb, a = 1.0 - q * 0.8)
                    jag(g, FX, -8.0, 110.0 + 90.0 * q, 20, floor(s / 14.0).toInt(), rgba(0xFFFFFF.rgb, 0.9), 0.5)
                    ring(g, FX, 0.0, 110.0 + 240.0 * q, 9.0 * (1.0 - q) + 2.0, 0xFFFFFF.rgb, 1.0 - 0.4 * q, 0.2)
                }
            }
            if (s >= go) {
                val w = 190.0 * EASE.o(ramp(s, go, go + 140.0)) * (1.0 - EASE.io(ramp(s, go + 650.0, go + 1350.0)))
                cloudRing(g, FX - 60.0, -590.0, 1.35 + 0.25 * ramp(s, go, night), 0xCFE4F7.rgb, 0xFFFFFF.rgb, 212, day)
                if (w > 1.0) { pillar(g, FX, -1300.0, 2.0, w) }
                blast(g, FX, 0.0, ramp(s, go, go + 1500.0), 400.0, 0xFFB45E.rgb, 221)
                if (s > go + 1500.0) {
                    val h = 1.0 - ramp(s, landAt + 400.0, end)
                    g.ink(rgba(0x241B3A.rgb, 0.8 * h))
                    g.begin()
                    g.ellipse(FX, 3.0, 92.0, 13.0, 0.0, 0.0, TAU)
                    g.fill()
                    cracks(g, FX, 1.0, 150.0, rgba(GOLD, h), 211)
                    if (s < landAt + 331.0) { aura(g, WX, liftOf(down, s), 0.8 * (1.0 - ramp(s, landAt, landAt + 320.0)), s, col) }
                    val off = ramp(s, landAt + 260.0, landAt + 900.0)
                    wrenAt(g, down, s, wind = breeze(s).w, len = breeze(s).n)
                    if (off > 0.0 && off < 1.0) {
                        for (i in 0 until 26) {
                            val a = -PI * hash(i, 231)
                            val d = 30.0 + 260.0 * off * (0.4 + hash(i, 232))
                            sparkle(g, WX + cos(a) * d * 0.8, -70.0 + sin(a) * d * 1.3, 7.0 * (1.0 - off) + 2.0, SKY[i].c, 1.0 - off, a)
                        }
                    }
                }
                val nt = ramp(s, night, night + 700.0)
                if (nt > 0.0) {
                    SKY.forEachIndexed { i, q ->
                        val tw = nt * (0.6 + 0.4 * sin(s * 0.004 + i)) * (1.0 - ramp(s, end - 100.0, end + 400.0))
                        glow(g, q.x, q.y - 40.0, q.r * 4.0, q.c, 0.5 * tw)
                        star4(g, q.x, q.y - 40.0, q.r * 1.3, q.r * 0.42, 0.0)
                        g.ink(rgba(0xFFFFFF.rgb, tw))
                        g.fill()
                    }
                }
                rise(g, FX, s, landAt + 500.0)
            }
        }
        if (s > dash && s < upper) { streaks(g, 0.0, s, 0.8, PALE, 40, 7.0) }
        if (s > upper + 60.0 && s < air) { streaks(g, PI / 2, s, 0.7 * (1.0 - ramp(s, air - 160.0, air)), PALE, 40, -6.0) }
        if (s > spike && s < crash) { streaks(g, PI / 2, s, 0.9, PALE, 44, 7.0) }
        val wh = maxOf((if (s >= ground && s < ground + 200.0) 1.0 - ramp(s, ground, ground + 200.0) else 0.0), (if (s < high) ramp(s, high - 130.0, high) else 0.0), (if (s >= go && s < go + 260.0) 0.85 * (1.0 - ramp(s, go, go + 260.0)) else 0.0))
        if (wh > 0.01) {
            g.ink(rgba((if (s < high) 0x04050D.rgb else 0xFFF4D6.rgb), wh))
            g.cover()
        }
    }
    return Finisher("supernova", 5, end + 800.0, end, listOf(Hit(awake, 120.0, 0.0, 1.0), Hit(upper, 170.0, 260.0, 0.3), Hit(spike, 170.0, 0.0, 1.0), Hit(hit, 760.0, 1700.0, 0.117, ::frame)), ::draw, HITS)
}
