@file:Suppress("LocalVariableName", "PropertyName", "NAME_SHADOWING")

package com.starwright.game.ui.battle.finisher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import com.starwright.game.ui.art.wren.Ease
import com.starwright.game.ui.art.wren.Key
import com.starwright.game.ui.art.wren.Pose
import com.starwright.game.ui.art.wren.REST
import com.starwright.game.ui.art.wren.Sk
import com.starwright.game.ui.art.wren.StaffLook
import com.starwright.game.ui.art.wren.TIERS
import com.starwright.game.ui.art.wren.WC
import com.starwright.game.ui.art.wren.WrenFonts
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.art.wren.sample
import com.starwright.game.ui.art.wren.solve
import com.starwright.game.ui.art.wren.toW
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/*
 * What every finisher shares, ported from design/finishers (fin-core.js). They are drawn for a 390 x 844 phone and
 * centred on whatever screen there is. World units are Wren's (she is about 105 tall), with the ground at y = 0.
 * "Scene time" is the choreography's own clock: a hit stops it (the impact frame), then runs it slowly.
 */

internal const val W = 390.0
internal const val H = 844.0
/** Where Wren and the foe stand. */
internal const val WX = -88.0
internal const val FX = 92.0
private const val FOE = 0.7

/** A stop on the clock: held for [freeze], then [slow] ms on screen at [rate]. [frame] is the drawing it holds on. */
internal class Hit(val t: Double, val freeze: Double, val slow: Double, val rate: Double, val frame: ((Pen, Double) -> Unit)? = null)

/** [taps] are smaller blows that don't stop the clock, for the hand to feel. */
internal class Finisher(val id: String, val tier: Int, val dur: Double, val end: Double, val hits: List<Hit>, val draw: (Pen, Double, Double) -> Unit, val taps: List<Double> = emptyList()) {
    val clock = SceneClock(dur, hits)
    /** Without the freeze: the hit eases by instead. */
    val soft = SceneClock(dur, hits.map { h -> if (h.frame != null) Hit(h.t, 0.0, 1500.0, h.slow * h.rate / 1500) else Hit(h.t, 0.0, h.slow, h.rate) })
    val impact get() = hits.first { it.frame != null }
}

/** Turns time on screen into scene time, through each hit's freeze and slow motion. */
internal class SceneClock(dur: Double, hits: List<Hit>) {
    private class Seg(val T: Double, val s: Double, val dT: Double, val ds: Double, val hit: Hit?)
    class At(val s: Double, val hit: Hit?, val u: Double, val slow: Boolean)

    private val segs = ArrayList<Seg>()
    val total: Double

    init {
        var T = 0.0; var s = 0.0
        fun add(dT: Double, ds: Double, hit: Hit? = null) { if (dT > 0) { segs += Seg(T, s, dT, ds, hit); T += dT; s += ds } }
        hits.forEach { h -> add(h.t - s, h.t - s); add(h.freeze, 0.0, h); if (h.slow > 0) add(h.slow, h.slow * h.rate) }
        add(dur - s, dur - s)
        total = T
    }

    fun at(t: Double): At {
        val t = t.coerceIn(0.0, total - 0.01); val q = segs.firstOrNull { t < it.T + it.dT } ?: segs.last(); val u = (t - q.T) / q.dT
        return At(q.s + q.ds * u, q.hit, u, q.ds > 0 && q.ds < q.dT * 0.9)
    }
    /** When scene time [sc] is on screen. */
    fun whenAt(sc: Double): Double { val q = segs.firstOrNull { it.ds > 0 && sc <= it.s + it.ds } ?: segs.last(); return q.T + (sc - q.s) / q.ds * q.dT }
}

internal class K(val t: Double, val over: Map<String, Any>, val e: String)
internal fun k(t: Double, vararg over: Pair<String, Any>, e: String = "io") = K(t, mapOf(*over), e)

internal class Shot(val x: Double, val y: Double, val z: Double)
internal class Wind(val w: Double, val n: Double)
/** The two flat drawings of an impact: ground, ink and highlight. */
internal class Ink(val bg: Int, val ink: Int, val pop: Int, val first: Boolean, val u: Double)

/** Where Stellar's staff points: angle, openness of the circle, tilt, how far she has tipped, her body's wheel and turn. */
internal class Swing(var cy: Double, var psi: Double, var k: Double, var a: Double, var w: Double, var rb: Double, var turn: Double) {
    var p = P3(0.0, 0.0, 0.0); var x = 0.0; var y = 0.0; var near = true; var z = 1.0
}
internal class Lantern(val i: Int, val own: Boolean, val d: Double, val x: Double, val y: Double, val on: Double)
internal class SkyStar(val x: Double, val y: Double, val r: Double, val on: Double, val go: Double, val c: Int)

/**
 * The battle screen this plays over, in design units: where Wren and the foe really stand and how big, the word's
 * tiles, and where the new star will wait. The finisher starts and ends lined up with it.
 */
internal class BattleSpot(
    val wrenX: Double = 126.0, val ground: Double = 300.0, val scale: Double = 1.0,
    val foeX: Double = 286.0, val foeScale: Double = FOE,
    val tiles: List<P2> = emptyList(), val tileSize: Double = 68.0,
    val star: P2? = null, val starSize: Double = 13.0,
)

/** The foe's picture, and its outline in the picture's units from where it stands: top, bottom, left, right, brow. */
internal class FoeArt(val picture: Bitmap?, val top: Double, val bottom: Double, val left: Double, val right: Double, val browX: Double, val browLeft: Double) {
    companion object {
        /** A foe of middling size, for working out lengths without any art. */
        val NONE = FoeArt(null, -160.0, 0.0, -70.0, 70.0, -5.0, -50.0)
        const val LEFT = 162.0; const val TOP = 274.0; const val WIDE = 304.0; const val TALL = 288.0
        const val PER_UNIT = 3

        /** Measures [b], drawn at [PER_UNIT] with the standing point [LEFT], [TOP] in. Shadows and glows are too faint to count. */
        fun of(b: Bitmap): FoeArt {
            val w = b.width; val h = b.height; val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
            fun solid(x: Int, y: Int) = (px[y * w + x] ushr 24) > 150
            var top = h; var bottom = 0; var left = w; var right = 0
            for (y in 0 until h step 3) for (x in 0 until w step 3) if (solid(x, y)) { if (y < top) top = y; bottom = y; if (x < left) left = x; if (x > right) right = x }
            if (top >= bottom) return FoeArt(b, NONE.top, NONE.bottom, NONE.left, NONE.right, NONE.browX, NONE.browLeft)
            // The brow: the row a seventh of the way down.
            val row = top + (bottom - top) / 7; var from = w; var to = 0
            for (x in 0 until w step 2) if (solid(x, row)) { if (x < from) from = x; to = x }
            if (from > to) { from = left; to = right }
            fun ux(x: Int) = x / PER_UNIT.toDouble() - LEFT
            fun uy(y: Int) = y / PER_UNIT.toDouble() - TOP
            return FoeArt(b, uy(top), uy(bottom), ux(left), ux(right), ux((from + to) / 2), ux(from))
        }
    }
}

/** One showing of a finisher: the word, the foe, the screen. [box] is what the screen shows, in design units. */
internal class Kit(
    val letters: List<String>,
    val gentle: Boolean = false,
    private val art: FoeArt = FoeArt.NONE,
    private val spot: BattleSpot = BattleSpot(),
    val box: RectF? = null,
    /** What an overkill earned, named as the lights come back. */
    private val grade: Grade? = null,
) {
    class Grade(val title: String, val sub: String, val color: Int)

    val left = box?.left?.toDouble() ?: 0.0
    val right = box?.right?.toDouble() ?: W
    private val upper = box?.top?.toDouble() ?: 0.0
    val bottom = box?.bottom?.toDouble() ?: H
    val wide = right - left
    /** How many cloud puffs cross the screen. */
    val deck = (wide / 86).toInt() + 3

    // ---- the word ------------------------------------------------------------------------------
    val lastLetter = letters.size - 1
    /** The lantern she blows out herself. */
    val keeper = minOf(3, lastLetter)
    /** The letter for hit [i] of nine: round again for a short word, evenly picked from a long one. */
    fun spread(i: Int) = if (letters.size >= 9) i * letters.size / 9 else i % letters.size
    val GO = TIERS.map { it.color }

    // ---- the foe -------------------------------------------------------------------------------
    val top = art.top * FOE
    /** The middle of the foe, where most blows land. */
    val mid = (art.top + art.bottom) * FOE / 2 * 1.09
    val brow = P2(lerp(art.browX, art.browLeft, 0.35) * FOE, lerp(art.top, art.bottom, 0.14) * FOE)
    /** How much larger a small foe is drawn in an impact frame, and what centres it there. */
    val fit = minOf(1.7, 139 / ((art.bottom - art.top) * FOE), 150 / ((art.right - art.left) * FOE)).coerceAtLeast(1.0)
    private val lift = -76 - mid * fit

    // ---- posing and the camera -----------------------------------------------------------------
    private var now = 0.0
    private var closing = Double.MAX_VALUE

    fun wren(keys: List<K>): (Double) -> Pose {
        var prev = REST.copy(); prev["x"] = WX.toFloat()
        val full = keys.mapIndexed { i, q ->
            prev = prev.copy().apply(q.over)
            // She ends as the battle has her: her mouth at rest.
            if (i == keys.lastIndex && prev.eyes == "calm") prev.mouth = "rest"
            Key(q.t.toFloat(), prev, Ease.of(q.e))
        }
        return { t -> sample(full, t.toFloat()) }
    }

    private fun track(base: DoubleArray, names: List<String>, keys: List<K>): (Double) -> DoubleArray {
        var prev = base
        val at = keys.map { q -> prev = prev.copyOf(); q.over.forEach { (n, v) -> prev[names.indexOf(n)] = (v as Number).toDouble() }; prev }
        val ease = keys.map { Ease.of(it.e) }
        return { t ->
            val i = keys.indexOfFirst { t <= it.t }
            when (i) {
                -1 -> at.last(); 0 -> at[0]
                else -> { val u = ease[i](((t - keys[i - 1].t) / maxOf(1.0, keys[i].t - keys[i - 1].t)).toFloat()).toDouble(); DoubleArray(base.size) { lerp(at[i - 1][it], at[i][it], u) } }
            }
        }
    }

    /** The battle's own framing: Wren where she really stands. */
    private val battle = Shot(WX - (spot.wrenX - W / 2) / spot.scale, (H / 2 - spot.ground) / spot.scale, spot.scale)
    private fun home(t: Double, e: String) = k(t, "x" to battle.x, "y" to battle.y, "z" to battle.z, e = e)
    private fun dark(t: Double) = k(t, "x" to 0.0, "y" to -150.0, "z" to 1.04)
    fun camera(keys: List<K>): (Double) -> Shot {
        val f = track(doubleArrayOf(battle.x, battle.y, battle.z), listOf("x", "y", "z"), listOf(home(0.0, "io"), k(230.0), dark(820.0)) + keys)
        return { t -> f(t).let { Shot(it[0], it[1], it[2]) } }
    }
    /** Back at the battle's framing before the lights come up. */
    fun home(end: Double) = listOf(dark(end - 480), home(end + 60, "s"))
    /** Which way her long scarf streams, and how much of it is out. */
    fun gust(keys: List<K>): (Double) -> Wind { val f = track(doubleArrayOf(PI + 0.3, 0.0), listOf("w", "n"), keys); return { t -> f(t).let { Wind(it[0], it[1]) } } }

    fun shakeAt(s: Double, t0: Double, len: Double, amp: Double) = if (!gentle && s > t0 && s < t0 + len) amp * (1 - (s - t0) / len) else 0.0
    private fun look(g: Pen, c: Shot, shake: Double, T: Double) {
        val st = floor(T / 30).toInt(); val amp = if (gentle) 0.0 else shake
        g.translate(W / 2 + (hash(st, 1) - 0.5) * 2 * amp, H / 2 + (hash(st, 2) - 0.5) * 2 * amp); g.scale(c.z, c.z); g.translate(-c.x, -c.y)
    }

    fun tip(pose: (Double) -> Pose, s: Double): P2 { val sk = solve(pose(s), s.toFloat()); return toW(sk, sk.SC).let { P2(it.x.toDouble(), it.y.toDouble()) } }
    fun liftOf(pose: (Double) -> Pose, s: Double) = pose(s).y.toDouble()

    // ---- the cast ------------------------------------------------------------------------------
    /** The foe at [x], [y]. [r] turns it about its middle, [tint] fills its outline, [rim] lights its edge. */
    fun foe(g: Pen, x: Double = FX, y: Double = 0.0, r: Double = 0.0, s: Double = 1.0, sx: Double = 1.0, sy: Double = 1.0, a: Double = 1.0,
            tint: Int? = null, tint2: Int? = null, k: Double = 0.0, rim: Int? = null, rk: Double = 1.0, rimW: Double = 2.2, fit: Boolean = false, centre: Boolean = false) {
        val pic = art.picture ?: return; if (a <= 0.01) return
        // It walks from where the battle had it, at the size the battle had it, as the dark comes down.
        val from = if (fit) 0.0 else 1 - EASE.io(ramp(now, 230.0, 820.0))
        val big = (if (fit) this.fit else 1.0) * lerp(1.0, spot.foeScale / spot.scale / FOE, from); val z = FOE * s * big
        val px = x + from * (WX + (spot.foeX - spot.wrenX) / spot.scale - FX)
        val soft = if (gentle) 0.15 else 1.0
        fun put(tint: Int?, dx: Double = 0.0, dy: Double = 0.0) = g.bitmap(pic, -FoeArt.LEFT * z + dx, -FoeArt.TOP * z + dy, FoeArt.WIDE * z, FoeArt.TALL * z, tint)
        g.save(); g.alpha *= a; g.translate(px, y + if (centre) lift else 0.0)
        val m = 78 * s * big; g.translate(0.0, -m); g.rotate(r * soft); g.translate(0.0, m)
        g.scale(if (gentle) sign(sx) * lerp(1.0, abs(sx), soft) else sx, if (gentle) lerp(1.0, sy, soft) else sy)
        if (rim != null && rk > 0.02) {
            val base = g.alpha; g.alpha = base * rk
            for (i in 0 until 8) { val an = i * TAU / 8; put(rim, cos(an) * rimW, sin(an) * rimW) }
            g.alpha = base
        }
        put(tint)
        if (tint2 != null && k > 0.01) { g.alpha *= k.coerceAtMost(1.0); put(tint2) }
        g.restore()
    }

    /** Wren in [pose], or at [at] when placed by hand. [r] turns her about her middle, [tint] fills her outline. */
    fun wrenAt(g: Pen, pose: (Double) -> Pose, t: Double, at: P2? = null, s: Double = 1.0, r: Double = 0.0, flip: Boolean = false, tint: Int? = null, a: Double = 1.0, wind: Double = PI + 0.12, len: Double = 1.0) {
        val hist = List(17) { val q = t - it * 16; solve(pose(q), q.toFloat()) }
        val p = hist[0].p; val cx = p.x.toDouble(); val cy = p.y.toDouble(); val awake = p["awake"] > 0.5f
        fun put() {
            g.save(); if (at != null) g.translate(at.v0, at.v1) else g.translate(cx, cy)
            if (r != 0.0) { g.translate(0.0, -52 * s); g.rotate(r); g.translate(0.0, 52 * s) }
            g.scale(if (flip) -s else s, s); g.translate(-cx, -cy)
            if (awake) { val w = wind - r; scarf(g, hist[0], t, if (flip) PI - w else w, len) }
            WrenRig.drawPosed(g.gfx(), hist, awake); g.restore()
        }
        if (tint == null && a > 0.99) { put(); return }
        g.layer(at?.v0 ?: cx, (at?.v1 ?: cy) - 52 * s, 270 * s, a, tint) { put() }
    }

    /** Awake, her scarf runs long and streams out behind her. */
    private fun scarf(g: Pen, sk: Sk, t: Double, wind: Double, len: Double) {
        if (len <= 0.01) return
        val ax = sk.rx - 3.0 * sign(sk.sxe); val ay = sk.ry - 55.0 + sk.ku
        for (q in listOf(T4(0.8, -0.1, 0x4FB5AA.rgb, 1.7), T4(1.0, 0.13, WC.scarfTail, 0.0))) {
            val n = 20; val L = 150 * q.v0 * len / n; val pts = ArrayList<P2>(n + 1); var x = ax; var y = ay; pts += P2(x, y)
            for (i in 1..n) { val u = i.d / n; val a = wind + q.v1 * (1 - u) + sin(t * 0.011 - i * 0.5 + q.v3) * (0.12 + 0.62 * u) + 0.18 * sin(t * 0.0043 + q.v3); x += cos(a) * L; y += sin(a) * L; pts += P2(x, y) }
            ribbon(g, pts, 8.0, 11.5, q.v2)
            // Two stripes near the end, so the flutter reads.
            for (m in listOf(16, 18)) {
                val p = pts[m]; val b = pts[m - 1]; val d = nz(hypot(p.v0 - b.v0, p.v1 - b.v1)); val nx = -(p.v1 - b.v1) / d * 5; val ny = (p.v0 - b.v0) / d * 5
                g.pen(WC.goldPale); g.lineWidth = 1.8; g.begin(); g.moveTo(p.v0 + nx, p.v1 + ny); g.lineTo(p.v0 - nx, p.v1 - ny); g.stroke()
            }
        }
    }

    fun staffStar(g: Pen) = WrenRig.drawStaffStar(g.gfx())
    val wood get() = StaffLook.of(WrenRig.skin).wood
    fun staff(g: Pen, x: Double, y: Double, ang: Double, s: Double, bright: Double) {
        g.save(); g.translate(x, y); g.rotate(ang); g.scale(s, s); g.round = true
        g.pen(wood); g.lineWidth = 3.5; g.begin(); g.moveTo(0.0, 0.0); g.lineTo(0.0, -106.0); g.stroke()
        glow(g, 0.0, -110.0, 20 + 40 * bright, WC.goldPale, 0.8)
        g.translate(0.0, -110.0); g.scale(1.25, 1.25); staffStar(g); g.restore()
    }
    /** Her hands kept on the staff as Stellar swings it, whichever way she is turned. */
    fun gripping(pose: (Double) -> Pose, back: Double, swing: (Double) -> Swing): (Double) -> Pose = { t ->
        val p = pose(t); val q = swing(minOf(t, back)); val c = cos(TAU * q.turn); val sx = (if (c < 0) -1 else 1) * maxOf(0.5, abs(c)); val b = -(q.rb + q.psi * 0.8)
        val vx = (q.p.v0 * cos(b) - q.p.v1 * sin(b)) / 152; val vy = (q.p.v0 * sin(b) + q.p.v1 * cos(b)) / 152
        p["turn"] = q.turn.toFloat(); p["nostaff"] = 1f; p["hold"] = 0f
        p["fx"] = (vx * 27 / sx).toFloat(); p["fy"] = (-50 + vy * 27).toFloat(); p["bx"] = (vx * 13 / sx).toFloat(); p["by"] = (-50 + vy * 13).toFloat()
        p
    }

    /** The path the staff's star has just swept. */
    fun swoosh(g: Pen, pose: (Double) -> Pose, s: Double, from: Double, to: Double, col: Int) {
        val a = maxOf(from, s - 150); val b = minOf(s, to); if (b <= a) return
        val n = 22; g.round = false; var p = tip(pose, a)
        for (i in 0 until n) { val q = tip(pose, lerp(a, b, (i + 1.0) / n)); g.pen(rgba(if (i > n * 0.7) WC.white else col, 0.85 * i / n)); g.lineWidth = 2 + 13.0 * i / n; g.begin(); g.moveTo(p.v0, p.v1); g.lineTo(q.v0, q.v1); g.stroke(); p = q }
    }

    /** A soft light around her, with sparks drifting up through it. */
    fun aura(g: Pen, x: Double, y: Double, k: Double, t: Double, col: Int) {
        if (k <= 0.01) return
        g.save(); g.additive = true
        g.save(); g.translate(x, y - 52); g.scale(0.78, 1.0); glow(g, 0.0, 0.0, 135 * k, col, 0.3); glow(g, 0.0, 0.0, 100 * k, WC.gold, 0.42 + 0.05 * sin(t * 0.012)); g.restore()
        for (i in 0 until 12) {
            val u = (t * 0.0011 * (0.7 + 0.6 * hash(i, 301)) + hash(i, 302)) % 1; val px = x + (hash(i, 303) - 0.5) * 100 * k; val py = y + 6 - 150 * u * k
            g.pen(rgba(if (i % 3 != 0) WC.goldPale else col, 0.7 * sin(PI * u))); g.lineWidth = 1.8; g.round = true; g.begin(); g.moveTo(px, py); g.lineTo(px, py - 12); g.stroke()
        }
        g.additive = false; g.restore()
    }

    // ---- letters -------------------------------------------------------------------------------
    fun plate(g: Pen, x: Double, y: Double, ch: String, s: Double, rot: Double, col: Int? = null, a: Double = 1.0) {
        if (a <= 0.01 || s <= 0) return
        g.save(); g.alpha *= a; g.translate(x, y); g.rotate(rot); g.scale(s / 30, s / 30)
        if (col != null) glow(g, 0.0, 0.0, 34.0, col, 0.6)
        g.ink(0xB99A5E.rgb); rrect(g, -15.0, -13.0, 30.0, 30.0, 5.5); g.fill()
        g.ink(0xF6EDD8.rgb); rrect(g, -15.0, -15.0, 30.0, 29.0, 5.5); g.fill()
        g.ink(0xFFFBF0.rgb); circle(g, 0.0, -0.5, 10.5); g.fill()
        g.gfx().text(ch, 0f, 0.6f, if (ch.length > 1) 12.5f else 16f, 0x141018.rgb, WrenFonts.heading); g.restore()
    }
    fun label(g: Pen, ch: String) = g.gfx().text(ch, 0f, 0f, if (ch.length > 1) 11f else 14f, 0x2A1524.rgb, WrenFonts.heading)
    fun word(g: Pen, txt: String, x: Double, y: Double, size: Double, fill: Int, edge: Int? = null, rot: Double = 0.0, ew: Double = size * 0.2) {
        if (size <= 0.5) return
        g.save(); g.translate(x, y); g.rotate(rot); g.gfx().text(txt, 0f, 0f, size.toFloat(), fill, WrenFonts.heading, outline = edge, outlineWidth = ew.toFloat()); g.restore()
    }
    /** Letter [i] leaving the board for [to]: where it is, its size and its tilt. */
    fun lettersUp(i: Int, s: Double, to: P2): P4 {
        val from = spot.tiles.getOrNull(i) ?: P2(W * (i + 1) / (letters.size + 1), 560.0); val gap = i * minOf(45.0, 400.0 / letters.size)
        val u = EASE.io(ramp(s, 60 + gap, 620 + gap)); val arc = sin(PI * u)
        return P4(lerp(battle.x + (from.v0 - W / 2) / battle.z, to.v0, u), lerp(battle.y + (from.v1 - H / 2) / battle.z, to.v1, u) - 60 * arc, lerp(spot.tileSize / battle.z, 27.0, u), arc * (if (i % 2 != 0) 1 else -1) * 0.5)
    }

    // ---- places --------------------------------------------------------------------------------
    private fun dim(s: Double, end: Double) = minOf(EASE.s(ramp(s, 180.0, 640.0)), 1 - EASE.s(ramp(s, end, end + 550)))

    /** The dark over the battle, then the world through the camera. */
    fun stage(g: Pen, s: Double, T: Double, cam: (Double) -> Shot, end: Double, col: Int, stars: Double = 0.0, shake: Double = 0.0, warm: Double = 0.0, back: ((Shot, Double) -> Unit)? = null, world: (Shot, Double) -> Unit) {
        val c = cam(s); val k = dim(s, end); closing = end
        dark(g, c, k, col, warm)
        if (k > 0 && stars > 0) stars(g, 50, 21, s, 0.5 * k * stars, 560.0)
        back?.invoke(c, k)
        g.save(); look(g, c, shake, T); world(c, k); g.restore()
    }

    /** Near-black, a breath of the strength's colour, and just enough floor to stand on. */
    private fun dark(g: Pen, c: Shot, k: Double, col: Int, warm: Double) {
        if (k <= 0) return
        g.save(); g.alpha = k; g.ink(0x04050D.rgb); g.cover()
        val gy = H / 2 - c.y * c.z
        if (gy < bottom + 60 && gy > -400) {
            g.ink(g.radial(W / 2, gy, 10.0, 330 * c.z).apply { stop(0.0, rgba(col, 0.2 + warm)); stop(1.0, rgba(col, 0.0)) }); g.fillRect(left, gy - 332 * c.z, wide, 332 * c.z)
            g.ink(0x080A18.rgb); g.fillRect(left - 20, gy, wide + 40, maxOf(H, bottom))
            g.save(); g.translate(W / 2, gy + 4); g.scale(1.0, 0.16); val r = 250 * c.z
            g.ink(g.radial(0.0, 0.0, 0.0, r).apply { stop(0.0, rgba(col, 0.34 + warm)); stop(1.0, rgba(col, 0.0)) }); g.begin(); g.arc(0.0, 0.0, r, 0.0, PI); g.fill(); g.restore()
        }
        g.restore()
    }
    fun stars(g: Pen, n: Int, seed: Int, t: Double, a: Double, h: Double = bottom - upper) {
        val many = (n * maxOf(1.0, wide / W)).toInt()
        for (i in 0 until many) { g.ink(rgba(WC.goldPale, a * (0.35 + 0.65 * abs(sin(t * 0.0012 + i))))); circle(g, left + hash(i, seed) * wide, upper + hash(i, seed + 1) * h, 0.5 + 1.2 * hash(i, seed + 3)); g.fill() }
    }

    // ---- hits ----------------------------------------------------------------------------------
    /** Ink wedges running from the edges in towards a point. */
    fun wedges(g: Pen, x: Double, y: Double, n: Int, inner: Double, seed: Int, col: Int, wide: Double = 0.03, from: Double = 0.0, to: Double = from + TAU) {
        g.ink(col); val far = 1300.0
        for (i in 0 until n) {
            val a = from + (i + hash(i, seed) * 0.9) / n * (to - from); val w = (0.3 + hash(i, seed + 1)) * wide; val r = inner * (0.75 + 0.8 * hash(i, seed + 2))
            g.begin(); g.moveTo(x + cos(a) * r, y + sin(a) * r); g.lineTo(x + cos(a - w) * far, y + sin(a - w) * far); g.lineTo(x + cos(a + w) * far, y + sin(a + w) * far); g.close(); g.fill()
        }
    }
    /** A jagged burst, as inked around a hit. */
    fun jag(g: Pen, x: Double, y: Double, r: Double, n: Int, seed: Int, col: Int, squash: Double = 1.0) {
        if (gentle) { glow(g, x, y, r * 1.5, WC.goldPale, 0.45); return }
        g.ink(col); g.begin()
        for (i in 0 until n * 2) { val a = i.d / (n * 2) * TAU; val q = if (i % 2 != 0) r * (0.42 + 0.14 * hash(i, seed)) else r * (0.8 + 0.45 * hash(i, seed + 1)); val px = x + cos(a) * q; val py = y + sin(a) * q * squash; if (i == 0) g.moveTo(px, py) else g.lineTo(px, py) }
        g.close(); g.fill()
    }
    fun ring(g: Pen, x: Double, y: Double, r: Double, w: Double, col: Int, a: Double, flat: Double = 1.0) { if (a <= 0.01 || r <= 0) return; g.pen(rgba(col, a)); g.lineWidth = w; g.begin(); g.ellipse(x, y, r, r * flat, 0.0, 0.0, TAU); g.stroke() }

    /** A blast on the ground: light, dome, dust, rays and thrown stars. [u] runs 0 to 1 over its life. */
    fun blast(g: Pen, x: Double, y: Double, u: Double, size: Double, col: Int, seed: Int) {
        if (u <= 0 || u >= 1) return
        val o = EASE.o(u); val fade = 1 - EASE.s(ramp(u, 0.45, 1.0))
        if (gentle) { // warm light that opens and lets them go
            glow(g, x, y - 60, size * 1.7 * o, WC.gold, 0.5 * fade); glow(g, x, y - 60, size * 0.9 * o, WC.white, 0.75 * fade)
            if (seed !in NO_FOE) foe(g, x = x, y = -46 * o, a = 1 - EASE.s(ramp(u, 0.05, 0.7)), tint2 = WC.goldPale, k = 0.35 + 0.65 * u)
            for (i in 0 until 22) { val d = (hash(i, seed) - 0.5) * size * 1.3; val h = 20 + size * 1.2 * hash(i, seed + 1) * o; sparkle(g, x + d + 8 * sin(u * 7 + i), y - h, 3 + 5 * hash(i, seed + 2), if (i % 2 != 0) WC.goldPale else WC.gold, fade * minOf(1.0, u * 6), u * 2) }
            return
        }
        glow(g, x, y - 30, size * 2.1 * o, col, 0.55 * fade)
        g.save(); g.begin(); g.rect(x - 2000, y - 3000, 4000.0, 3004.0); g.clip()
        for (i in 0 until 18) { val a = PI + (i + 0.5 + 0.6 * (hash(i, seed) - 0.5)) / 18 * PI; val r = size * (0.9 + 1.2 * hash(i, seed + 1)) * o; val w = size * 0.05 * fade; g.ink(rgba(if (i % 3 != 0) col else WC.white, 0.8 * fade)); g.begin(); g.moveTo(x + cos(a) * r, y + sin(a) * r); g.lineTo(x + sin(a) * w, y - cos(a) * w); g.lineTo(x - sin(a) * w, y + cos(a) * w); g.fill() }
        for (q in listOf(T3(1.0, col, 0.85), T3(0.8, mixHex(col, WC.white, 0.55), 0.95), T3(0.58, WC.white, 1.0))) { g.ink(rgba(q.v1, q.v2 * fade)); g.begin(); g.ellipse(x, y, size * q.v0 * o, size * q.v0 * o * 0.92, 0.0, 0.0, TAU); g.fill() }
        g.restore()
        for (i in 0 until 14) { val d = if (i % 2 != 0) 1 else -1; val q = o * (0.6 + hash(i, seed + 3)); val r = size * (0.12 + 0.16 * hash(i, seed + 4)) * (0.5 + u); g.ink(rgba(mixHex(0x241C3D.rgb, col, 0.25), 0.85 * fade)); circle(g, x + d * size * 1.2 * q, y - r * 0.4, r); g.fill() }
        ring(g, x, y, size * 2.1 * o, 5 * fade, WC.white, 0.9 * fade, 0.2)
        for (i in 0 until 16) { val a = PI + hash(i, seed + 5) * PI; val d = size * (0.8 + 1.8 * hash(i, seed + 6)) * o; sparkle(g, x + cos(a) * d, y + sin(a) * d + size * u * u * 0.8, 3 + 5 * hash(i, seed + 7), if (i % 2 != 0) WC.goldPale else col, fade, a + u * 4) }
    }
    /** An explosion in the air: a full circle that slams open, holds, and fades. [u] runs 0 to 1 over its life. */
    fun burst(g: Pen, x: Double, y: Double, u: Double, size: Double, col: Int, seed: Int) {
        if (u <= 0 || u >= 1) return
        if (gentle) { blast(g, x, 0.0, u, size, col, seed); return }
        val o = EASE.o(ramp(u, 0.0, 0.24)); val wave = EASE.o(ramp(u, 0.0, 0.7)); val fade = 1 - EASE.s(ramp(u, 0.26, 1.0)); val r = size * (o + 0.16 * u)
        glow(g, x, y, r * 2.2, col, 0.75 * fade)
        for (i in 0 until 30) {
            val a = (i + 0.7 * hash(i, seed)) / 30 * TAU; val l = r * (1.15 + 0.6 * hash(i, seed + 1)); val w = 0.03 + 0.03 * hash(i, seed + 2)
            g.ink(rgba(if (i % 3 != 0) col else WC.white, 0.85 * fade)); g.begin(); g.moveTo(x + cos(a) * l, y + sin(a) * l); g.lineTo(x + cos(a - w) * r, y + sin(a - w) * r); g.lineTo(x + cos(a + w) * r, y + sin(a + w) * r); g.fill()
        }
        for (q in listOf(T3(1.0, col, 0.95), T3(0.88, mixHex(col, 0xFFE3A6.rgb, 0.6), 0.95), T3(0.72, 0xFFF4D6.rgb, 1.0), T3(0.54, WC.white, 1.0))) { circle(g, x, y, r * q.v0); g.ink(rgba(q.v1, q.v2 * fade)); g.fill() }
        ring(g, x, y, size * (0.4 + 1.5 * wave), 16 * (1 - wave) + 2, WC.white, 0.95 * fade); ring(g, x, y, size * (0.3 + 1.05 * wave), 9 * (1 - wave) + 1, 0xFFE3A6.rgb, 0.8 * fade)
        for (i in 0 until 26) { val a = hash(i, seed + 5) * TAU; val d = size * (0.9 + 1.2 * hash(i, seed + 6)) * wave; sparkle(g, x + cos(a) * d, y + sin(a) * d, 3 + 6 * hash(i, seed + 7), if (i % 2 != 0) WC.goldPale else col, fade, a + u * 4) }
    }
    /** Stones hanging in the air. */
    fun rubble(g: Pen, x: Double, u: Double, size: Double, n: Int, seed: Int, spread: Double = 130.0) {
        if (gentle) return
        for (i in 0 until n) {
            val s = size * (0.4 + hash(i, seed + 2)); g.save(); g.translate(x + (hash(i, seed) - 0.5) * 2 * spread, -(20 + 150 * hash(i, seed + 1)) * u); g.rotate(hash(i, seed + 3) * 6 + u * 2); g.ink(if (i % 3 != 0) 0x2B2547.rgb else 0x453A66.rgb)
            g.begin(); g.moveTo(-s, -s * 0.4); g.lineTo(-s * 0.2, -s); g.lineTo(s, -s * 0.3); g.lineTo(s * 0.6, s * 0.8); g.lineTo(-s * 0.7, s * 0.7); g.fill(); g.restore()
        }
    }
    fun cracks(g: Pen, x: Double, u: Double, size: Double, col: Int, seed: Int) {
        if (u <= 0 || gentle) return
        g.pen(col); g.round = true
        for (i in 0 until 9) { val a = i / 9.0 * TAU + hash(i, seed); val l = size * (0.6 + hash(i, seed + 1)) * u; g.lineWidth = 3.4 - 1.8 * hash(i, seed + 2); g.begin(); g.moveTo(x, 2.0); g.lineTo(x + cos(a) * l * 0.5 + 6, 3 + abs(sin(a)) * l * 0.12); g.lineTo(x + cos(a) * l, 3 + abs(sin(a)) * l * 0.24); g.stroke() }
    }
    /** Speed lines running along an angle, across the whole screen. */
    fun streaks(g: Pen, ang: Double, s: Double, a: Double, col: Int, n: Int, speed: Double) {
        if (a <= 0.01) return
        val span = maxOf(1500.0, wide * 1.5)
        g.save(); g.translate(W / 2, H / 2); g.rotate(ang)
        for (i in 0 until n) { val x = mod(hash(i, 73) * span - s * speed * (0.6 + 0.8 * hash(i, 74)), span) - span / 2; g.ink(rgba(col, a * (0.25 + 0.7 * hash(i, 75)))); g.fillRect(x, (hash(i, 72) - 0.5) * 1000, 90 + 260 * hash(i, 71), 1 + 3 * hash(i, 76)) }
        g.restore()
    }
    /** A jagged bolt from [y0] down to a point at [y1]. */
    fun bolt(g: Pen, x: Double, y0: Double, y1: Double, w: Double, seed: Int, col: Int) {
        if (gentle) {
            if (w > 6) { g.save(); g.translate(x, y1); g.scale(0.12, 1.0); g.begin(); g.rect(-900.0, -900.0, 1800.0, 902.0); g.clip(); glow(g, 0.0, -200.0, 420.0, WC.goldPale, 0.6); g.restore() }
            return
        }
        val n = 9; val px = DoubleArray(n + 1) { if (it == n) x else x + (hash(it, seed) - 0.5) * w * 4.2 * (1 - it / 9.0 * 0.5) }
        fun half(i: Int, sd: Int) = w * (0.5 + 0.7 * hash(i, sd)) * if (i == n) 0.15 else 1.0
        g.ink(col); g.begin()
        for (i in 0..n) { val y = lerp(y0, y1, i.d / n); if (i == 0) g.moveTo(px[i] - half(i, seed + 1), y) else g.lineTo(px[i] - half(i, seed + 1), y) }
        for (i in n downTo 0) g.lineTo(px[i] + half(i, seed + 2), lerp(y0, y1, i.d / n) + if (i % 2 != 0) 14 else -8)
        g.close(); g.fill()
    }
    /** The star every beaten foe leaves behind. It ends where the battle will have it. */
    fun rise(g: Pen, x: Double, s: Double, t0: Double) {
        val u = ramp(s, t0, t0 + 1500); if (u <= 0) return
        val e = EASE.s(ramp(s, closing - 480, closing + 60)); val a = minOf(1.0, u * 5); val star = spot.star
        val sx = if (star == null) x else lerp(x, battle.x + (star.v0 - W / 2) / battle.z, e); val sy = lerp(-40 - 135 * EASE.o(u), star?.let { battle.y + (it.v1 - H / 2) / battle.z } ?: -175.0, e)
        val r = lerp(13.0, spot.starSize / battle.z, e)
        glow(g, sx, sy, r * 3.2, WC.gold, 0.65 * a); star4(g, sx, sy, r, r * 0.35, 0.0); g.ink(rgba(WC.goldPale, a)); g.fill()
    }
    /** The impact frame: two drawings in flat colours. The first holds for 45% of the freeze, then its negative. */
    fun impact(g: Pen, u: Double, a: T3<Int, Int, Int>, b: T3<Int, Int, Int>, draw: (Pen, Ink) -> Unit) {
        val first = u < 0.45; val q = if (first) a else b
        g.save(); g.ink(q.v0); g.cover(); draw(g, Ink(q.v0, q.v1, q.v2, first, u)); g.restore()
    }

    // ---- set pieces ----------------------------------------------------------------------------
    /** Radiant's lanterns, farthest first: the word's own in rows over Wren, and hundreds more filling the dark. */
    fun lanterns(): List<Lantern> {
        val n = letters.size; val out = ArrayList<Lantern>(); val each = minOf(130.0, 900.0 / n)
        for (i in 0 until n) { val row = i / 4; out += Lantern(i, true, 1.0, WX - 40 + (i % 4) * 52 + if (row % 2 != 0) 26 else 0, -158.0 - row * 50 - 9 * hash(i, 5), 1250 + i * each) }
        val high = 158.0 + (n - 1) / 4 * 50 + 62; val broad = 820 * maxOf(1.0, wide / W)
        for (i in 7 until 230) {
            val x = (hash(i, 62) - 0.5) * broad; var y = -120 - 640 * hash(i, 63).pow(0.85)
            if (abs(x - FX) < 95 && y > -210) y -= 150
            if (abs(x - WX) < 90 && y > -high) y -= high - 80
            out += Lantern(i + 16, false, 0.3 + 0.75 * hash(i, 61), x, y, 2200 + 1200 * hash(i, 64).pow(0.6))
        }
        return out.sortedBy { it.d }
    }
    /** Every star she has relit, scattered over the whole sky. */
    fun relitSky(wake: Double, stream: Double): List<SkyStar> {
        val tones = listOf(WC.goldPale, WC.gold, 0xFFB3C7.rgb, 0x8FF0E2.rgb, 0xC7A8FF.rgb); val broad = 440 * maxOf(1.0, wide / W)
        return List(90) { i -> SkyStar(-40 + (hash(i, 101) - 0.5) * broad, -190 - 480 * hash(i, 102), 2.4 + 5 * hash(i, 103) * hash(i, 104), wake + 900 * hash(i, 105).pow(0.7), stream + 80 + 620 * hash(i, 106), tones[i % 5]) }
    }
    /** Two ribbons of light winding round her as she wakes, one half behind her and one in front. */
    fun ribbonsRound(g: Pen, s: Double, y: Double, near: Boolean, k: Double) {
        if (k <= 0) return
        for (b in 0 until 2) {
            val seg = ArrayList<P2>(); val color = if (b == 1) WC.gold else WC.white
            fun flush() { if (seg.size > 1) ribbon(g, seg, 7.0, 7.0, color); seg.clear() }
            for (i in 0..30) { val a = s * 0.0085 + i * 0.21 + b * PI; if ((sin(a) > 0) == near) seg += P2(WX + cos(a) * (50 - i * 0.6), y + 12 - i * 5.2 + sin(a) * 9) else flush() }
            flush()
        }
    }

    // ---- playing -------------------------------------------------------------------------------
    fun clockOf(f: Finisher) = if (gentle) f.soft else f.clock

    fun render(c: Canvas, g: Pen, f: Finisher, T: Double) {
        g.on(c); val q = clockOf(f).at(T); now = q.s
        val frame = q.hit?.frame
        if (frame != null && !gentle) { frame(g, q.u); return }
        f.draw(g, q.s, T)
        if (q.slow) { g.ink(g.radial(W / 2, H / 2, 210.0, 520.0).apply { stop(0.0, 0); stop(1.0, rgba(0, 0.6)) }); g.cover() }
        grade?.let { stamp(g, it, q.s - (f.end - 1800)) }
    }

    /** An overkill's name, stamped as the dust settles and gone before the camera heads back. */
    private fun stamp(g: Pen, it: Grade, t: Double) {
        val a = ramp(t, 0.0, 120.0) * (1 - ramp(t, 1180.0, 1380.0)); if (a <= 0.01) return
        g.save(); g.alpha = a; g.translate(W / 2, 220.0); val z = 1 + 0.7 * (1 - EASE.o(ramp(t, 0.0, 170.0))); g.save(); g.scale(z, z)
        word(g, it.title, 0.0, 0.0, 38.0, it.color, 0x0B1026.rgb); g.restore(); g.alpha = a * ramp(t, 150.0, 400.0)
        word(g, it.sub, 0.0, 34.0, 15.0, WC.white, 0x0B1026.rgb, ew = 5.0); g.restore()
    }

    private companion object {
        /** Blasts that aren't the foe's end: Stellar's leap and Supernova's first crash. */
        val NO_FOE = setOf(62, 213)
    }
}
