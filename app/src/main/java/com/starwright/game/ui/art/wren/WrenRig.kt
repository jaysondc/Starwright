package com.starwright.game.ui.art.wren

import com.starwright.game.logic.StaffSkin

import android.graphics.Path
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/*
 * Wren's animation rig: the redesigned chibi Wren (indigo hood and robe, brown bangs, teal scarf, satchel with a
 * chart, wooden staff with a gold star) drawn in code, ported from the Wren animation sheet. The feet are the origin
 * and one unit is one point of the sheet's drawing. A clip is keyframes over a base pose, plus procedural motion and
 * effects; [WrenLive] mixes them from game events.
 */

object WC {
    const val night = 0xFF0B1026.toInt(); const val panel = 0xFF151B3D.toInt(); const val dusk = 0xFF252D63.toInt(); const val ink = 0xFF1A1530.toInt()
    const val robe = 0xFF2E3F8F.toInt(); const val hood = 0xFF24337A.toInt(); const val hoodBack = 0xFF1D2A6A.toInt(); const val skin = 0xFFF4D3B8.toInt(); const val hair = 0xFF6B3F2A.toInt()
    const val scarf = 0xFF6FD3C7.toInt(); const val scarfTail = 0xFF4FB5A9.toInt(); const val satchel = 0xFF8A5A3B.toInt(); const val scroll = 0xFFFFF4D6.toInt(); const val scrollEdge = 0xFFC9B98F.toInt()
    const val wood = 0xFF7A5236.toInt(); const val gold = 0xFFF2C14E.toInt(); const val goldPale = 0xFFFFF4D6.toInt(); const val mouth = 0xFF8A4A3A.toInt(); const val blush = 0xFFFF6B7A.toInt()
    const val mist = 0xFFB9BEDF.toInt(); const val mint = 0xFF8BE9A8.toInt(); const val moon = 0xFFCFD6E6.toInt(); const val ember = 0xFFFF8A4C.toInt(); const val flame = 0xFFFFC46B.toInt(); const val lilac = 0xFFC7A8FF.toInt()
    const val thorn = 0xFF4C7D48.toInt(); const val thornHi = 0xFF8CC77A.toInt(); const val frost = 0xFFBFE6FF.toInt(); const val rose = 0xFFFF6B7A.toInt(); const val sweat = 0xFFBFE6FF.toInt()
    const val white = 0xFFFFFFFF.toInt()
}

/** The six strengths of a word, by the damage it deals. */
class CastTier(val name: String, val min: String, val color: Int)

val TIERS = listOf(
    CastTier("Plain", "under 8", 0xFFB9BEDF.toInt()),
    CastTier("Bright", "8+", 0xFF6FD3C7.toInt()),
    CastTier("Brilliant", "15+", 0xFFF2C14E.toInt()),
    CastTier("Radiant", "25+", 0xFFFF9A5C.toInt()),
    CastTier("Stellar", "40+", 0xFFC7A8FF.toInt()),
    CastTier("Supernova", "60+", 0xFFFF6B7A.toInt()),
)

/** Fonts for letters and call-outs; set once from the app's resources. */
object WrenFonts {
    var heading: Typeface? = null
    var body: Typeface? = null
}

private const val SL = 106f      // staff length
private const val DT = 16f       // motion history: HN samples, DT ms apart
private const val HN = 16
private const val GROUND = 4f    // ground line, below the feet origin

// ---- poses -----------------------------------------------------------------------------------

private val CHANNELS = listOf(
    "x", "y", "lean", "sq", "turn", "head", "look", "toe", "kneel", "hx", "hy", "sa", "sg", "hold", "fx", "fy", "pv", "sbx", "sby",
    "bx", "by", "bh", "bsg", "blush", "blink", "sweat", "glow", "charge", "tier", "tint", "motes", "flare", "lift", "bob", "pant",
    "still", "alpha", "walk", "run", "stone",
    // Finishers only: she stands awake in every star's light, or her staff is somewhere else.
    "awake", "nostaff",
)
private val INDEX: Map<String, Int> = CHANNELS.withIndex().associate { it.value to it.index }
private val SA = INDEX.getValue("sa")
private val TURN = INDEX.getValue("turn")

/** A pose: numeric channels by name, plus the face's eyes and mouth (and a label for the sheet). */
class Pose(val f: FloatArray = FloatArray(CHANNELS.size), var eyes: String = "calm", var mouth: String = "flat") {
    operator fun get(k: String): Float = f[INDEX.getValue(k)]
    operator fun set(k: String, v: Float) { f[INDEX.getValue(k)] = v }
    fun copy() = Pose(f.copyOf(), eyes, mouth)
    fun apply(over: Map<String, Any>): Pose {
        over.forEach { (k, v) ->
            when (k) {
                "eyes" -> eyes = v as String
                "mouth" -> mouth = v as String
                else -> this[k] = (v as Number).toFloat()
            }
        }
        return this
    }
    val x get() = this["x"]; val y get() = this["y"]
}

private fun m(vararg kv: Pair<String, Any>): Map<String, Any> = mapOf(*kv)

private val REST_MAP = m(
    "x" to 0, "y" to 0, "lean" to 0, "sq" to 1, "turn" to 0, "head" to 0, "look" to 0.15, "toe" to 0, "kneel" to 0,
    "hx" to 28, "hy" to -34, "sa" to 0.085, "sg" to 0.32, "hold" to 1, "fx" to 20, "fy" to -24, "pv" to 0, "sbx" to 25, "sby" to 0,
    "bx" to -19, "by" to -33, "bh" to 0, "bsg" to 0.5,
    "eyes" to "calm", "mouth" to "rest", "blush" to 0.3, "blink" to 0, "sweat" to 0,
    "glow" to 1, "charge" to 0, "tier" to 0, "tint" to 0, "motes" to 1,
    "flare" to 0, "lift" to 0, "bob" to 1, "pant" to 0, "still" to 0, "alpha" to 1, "walk" to 0, "run" to 0,
)
val REST: Pose = Pose().apply(REST_MAP)
private val RECOVER = m(
    "x" to 0, "y" to 0, "lean" to 0, "sq" to 1, "head" to 0, "look" to 0.15, "toe" to 0, "kneel" to 0, "hx" to 28, "hy" to -34, "sa" to 0.085, "sg" to 0.32,
    "hold" to 1, "bx" to -19, "by" to -33, "bh" to 0, "eyes" to "calm", "mouth" to "rest", "charge" to 0, "tint" to 0, "flare" to 0, "lift" to 0,
)

/** Gathering a word of tier [k]: the staff rises, the star swells in the tier's color, the free hand opens. */
fun charge(k: Int, cIn: Float? = null): Map<String, Any> {
    val c = cIn ?: min(1f, 0.18f + 0.164f * k)
    return m(
        "charge" to c, "tier" to k, "tint" to c, "hx" to 27 - 3 * c, "hy" to -34 - 22 * c, "sa" to 0.085f - 0.06f * c, "sg" to 0.32f - 0.1f * c,
        "bx" to -19 - 14 * c, "by" to -33 - 27 * c, "lift" to c, "flare" to 0.15f * c, "toe" to clamp((c - 0.6f) / 0.4f, 0f, 1f),
        "look" to 0.15f + 0.2f * c, "head" to -0.06f * c,
        "eyes" to (if (k == 0) "calm" else if (k < 4) "focus" else if (k == 4) "closed" else "glow"), "mouth" to "flat",
    )
}

// ---- clips -----------------------------------------------------------------------------------

class Cam(val units: Float, val rx: Float, val ry: Float)
class Key(val t: Float, val pose: Pose, val ease: (Float) -> Float)
class Callout(val text: String, val color: Int, val a: Float, val s: Float)
/** A clip playing at [t] ms; a cast carries its [word] and the star kind of each letter ([StarKind] ordinals, -1 for none). */
class Layer(val clip: Clip, val t: Float, val word: String = "", val stars: IntArray = NO_STARS)

internal val NO_STARS = IntArray(0)

/** How a cast's letters gather: in a line, an arc, an orbit, or folded into a sun. */
class CastShape(val tierIdx: Int, val form: String, val ph: FloatArray) {
    val tR get() = ph[0] + ph[1]
    val tI get() = tR + ph[2]
    val launch get() = tR
    fun hidesTrail(t: Float) = form == "forge" && t < launch
    val tEnd get() = tI + ph[3]
}

class Clip(
    val id: String,
    val cam: Cam?,
    val full: List<Key>,
    val dur: Float,
    val proc: ((Pose, Float, Float) -> Unit)? = null,
    val mod: ((Pose, Float, Float) -> Unit)? = null,
    val fxBack: ((Gfx, Env, Float, Layer) -> Unit)? = null,
    val fxFront: ((Gfx, Env, Float, Layer) -> Unit)? = null,
    val shake: ((Float) -> Float)? = null,
    val flash: ((Float) -> Float)? = null,
    val screen: ((Float) -> Float)? = null,
    val callout: ((Float) -> Callout?)? = null,
    val playEnd: Float? = null,
    val holdEnd: Boolean = false,
    val respawn: Float? = null,
    val cast: CastShape? = null,
    var overlay: Clip? = null,
    /** Marks on the ground under the foe (a crater, scorch, shadows), drawn before the foe is. */
    val fxGround: ((Gfx, Env, Float, Layer) -> Unit)? = null,
) {
    val end: Float get() = playEnd ?: full.last().t
}

private class Def {
    var cam: Cam? = null
    var dur: Float? = null
    var base: Map<String, Any> = emptyMap()
    var keys: List<Triple<Float, Map<String, Any>, String>> = listOf(Triple(0f, emptyMap(), "io"))
    var proc: ((Pose, Float, Float) -> Unit)? = null
    var mod: ((Pose, Float, Float) -> Unit)? = null
    var fxBack: ((Gfx, Env, Float, Layer) -> Unit)? = null
    var fxFront: ((Gfx, Env, Float, Layer) -> Unit)? = null
    var shake: ((Float) -> Float)? = null
    var flash: ((Float) -> Float)? = null
    var screen: ((Float) -> Float)? = null
    var callout: ((Float) -> Callout?)? = null
    var playEnd: Float? = null
    var holdEnd = false
    var respawn: Float? = null
    var cast: CastShape? = null
    var fxGround: ((Gfx, Env, Float, Layer) -> Unit)? = null
}

private fun k(t: Number, over: Map<String, Any>, e: String = "io") = Triple(t.toFloat(), over, e)
private fun k(t: Number, vararg kv: Pair<String, Any>, e: String = "io") = Triple(t.toFloat(), m(*kv), e)

val CLIPS = HashMap<String, Clip>()

private fun clip(id: String, block: Def.() -> Unit): Clip {
    val d = Def().apply(block)
    val base = REST.copy().apply(d.base)
    var prev = base
    val full = d.keys.map { (t, over, e) -> prev = prev.copy().apply(over); Key(t, prev, Ease.of(e)) }
    val c = Clip(
        id, d.cam, full, d.dur ?: full.last().t, d.proc, d.mod, d.fxBack, d.fxFront, d.shake, d.flash, d.screen, d.callout,
        d.playEnd, d.holdEnd, d.respawn, d.cast, fxGround = d.fxGround,
    )
    CLIPS[id] = c
    return c
}

fun sample(full: List<Key>, t: Float): Pose {
    if (t <= full[0].t) return full[0].pose.copy()
    for (i in 1 until full.size) {
        val b = full[i]
        if (t <= b.t) {
            val a = full[i - 1]
            val u = (t - a.t) / max(1f, b.t - a.t)
            val e = b.ease(u)
            val out = Pose(FloatArray(CHANNELS.size), a.pose.eyes, a.pose.mouth)
            for (j in out.f.indices) out.f[j] = a.pose.f[j] + (b.pose.f[j] - a.pose.f[j]) * e
            return out
        }
    }
    return full.last().pose.copy()
}

fun evalClip(c: Clip, t: Float, tA: Float): Pose {
    val p = sample(c.full, t)
    c.proc?.invoke(p, t, tA)
    c.mod?.invoke(p, t, tA)
    return p
}

/** Where a scene's pose comes from at each moment. */
interface Source {
    val cam: Cam?
    fun frame(tA: Float): Frame
}

class Frame(val pose: Pose, val layers: List<Layer>)

fun loopSource(c: Clip, offset: Float = 0f) = object : Source {
    override val cam = c.cam
    override fun frame(tA: Float): Frame { val t = mod(tA + offset, c.dur); return Frame(evalClip(c, t, tA), listOf(Layer(c, t))) }
}

// ---- skeleton ---------------------------------------------------------------------------------

class V(val x: Float, val y: Float) {
    operator fun plus(o: V) = V(x + o.x, y + o.y)
    operator fun minus(o: V) = V(x - o.x, y - o.y)
    operator fun times(k: Float) = V(x * k, y * k)
}

private fun mix2(a: V, b: V, t: Float) = V(lerp(a.x, b.x, t), lerp(a.y, b.y, t))
private val SHF = V(13f, -53f)
private val SHB = V(-13f, -53f)

private fun ik(S: V, T: V, l1: Float, l2: Float, side: Int): Pair<V, V> {
    val dx = T.x - S.x; val dy = T.y - S.y
    val d = hypot(dx, dy).takeIf { it > 0 } ?: 0.001f
    val k = if (d > l1 + l2 - 0.5f) min(1.3f, d / (l1 + l2 - 0.5f)) else 1f
    val a1 = l1 * k; val a2 = l2 * k; val dd = min(d, a1 + a2 - 0.01f)
    val base = atan2(dy, dx)
    val A = acos(clamp((a1 * a1 + dd * dd - a2 * a2) / (2 * a1 * dd), -1f, 1f))
    val e1 = V(S.x + cos(base + A) * a1, S.y + sin(base + A) * a1)
    val e2 = V(S.x + cos(base - A) * a1, S.y + sin(base - A) * a1)
    val score = { e: V -> e.y + side * e.x * 0.35f }
    return (if (score(e1) > score(e2)) e1 else e2) to V(S.x + dx / d * dd, S.y + dy / d * dd)
}

/** The pose worked out into joints and parts. */
class Sk(val p: Pose, val tA: Float) {
    var front = true; var faceVis = 1f; var backVis = 0f; var lookX = 0f; var spinShift = 0f; var wsq = 1f
    var sx = 1f; var sxe = 1f; var headK = 1f; var ku = 0f; var phW = 0f; var phR = 0f; var rx = 0f; var ry = 0f; var lean = 0f
    var d = V(0f, -1f); var G = V(0f, 0f); var SB = V(0f, 0f); var ST = V(0f, 0f); var SC = V(0f, 0f)
    var Sf = SHF; var Sb = SHB; var Ef = V(0f, 0f); var Hf = V(0f, 0f); var Eb = V(0f, 0f); var Hb = V(0f, 0f)
    var scarfA = V(13f, -54f); var satchelC = V(-22f, -40f); var headC = V(0f, -78f)
    var spinV = 0f; var flareT = 0f; var sway = 0f; var vy = 0f
    fun staffAt(f: Float) = V(SB.x + d.x * f * SL, SB.y + d.y * f * SL)
}

fun solve(p: Pose, tA: Float): Sk {
    val sk = Sk(p, tA)
    val th = TAU * p["turn"]; val ct = cos(th); val st = sin(th)
    val sgn = if (ct < 0) -1f else 1f; val mag = max(0.5f, abs(ct))
    sk.front = ct >= 0
    sk.faceVis = Ease.s(clamp((ct + 0.05f) / 0.35f, 0f, 1f))
    sk.backVis = Ease.s(clamp(-ct / 0.3f, 0f, 1f))
    sk.lookX = clamp(p["look"], -1.2f, 1.2f)
    sk.spinShift = st * 11 * sgn
    sk.wsq = 1 + (1 - p["sq"]) * 0.7f
    sk.sx = sgn * mag; sk.sxe = sk.sx * sk.wsq
    sk.headK = (0.84f + 0.16f * abs(ct)) / (mag * sk.wsq)
    sk.ku = 17 * p["kneel"]
    val quiet = 1 - 0.85f * p["still"]
    val bob = (-1.5f * (1 - cos(TAU * tA / 2600)) * p["bob"] - 1.1f * (1 - cos(TAU * tA / 1100)) * p["pant"]) * quiet
    sk.phW = tA * 0.0105f; sk.phR = tA * 0.021f
    val gait = -abs(sin(sk.phW)) * 1.6f * p["walk"] - abs(sin(sk.phR)) * 4 * p["run"]
    sk.rx = p["x"]; sk.ry = p["y"] - 5 * p["toe"] + bob + gait
    sk.lean = p["lean"]
    val d = V(sin(p["sa"]), -cos(p["sa"]))
    var G = V(p["hx"], p["hy"])
    if (p["pv"] > 0) G = mix2(G, V(p["sbx"] + d.x * p["sg"] * SL, p["sby"] + d.y * p["sg"] * SL), p["pv"])
    sk.d = d; sk.G = G
    sk.SB = V(G.x - d.x * p["sg"] * SL, G.y - d.y * p["sg"] * SL)
    sk.ST = V(sk.SB.x + d.x * SL, sk.SB.y + d.y * SL)
    sk.SC = V(sk.ST.x + d.x * 4, sk.ST.y + d.y * 4)
    sk.Sf = V(SHF.x, SHF.y + sk.ku); sk.Sb = V(SHB.x, SHB.y + sk.ku)
    var r = ik(sk.Sf, mix2(V(p["fx"], p["fy"]), G, p["hold"]), 13f, 14.5f, 1); sk.Ef = r.first; sk.Hf = r.second
    r = ik(sk.Sb, mix2(V(p["bx"], p["by"]), sk.staffAt(p["bsg"]), p["bh"]), 13f, 14.5f, -1); sk.Eb = r.first; sk.Hb = r.second
    sk.scarfA = V(13f, -54 + sk.ku)
    sk.satchelC = V(-22f, -40 + sk.ku * 0.6f)
    sk.headC = V(0f, -78 + sk.ku)
    return sk
}

fun toW(sk: Sk, pt: V): V {
    val X = pt.x * sk.sxe; val Y = pt.y * sk.p["sq"]; val c = cos(sk.lean); val s = sin(sk.lean)
    return V(sk.rx + X * c - Y * s, sk.ry + X * s + Y * c)
}

/** Velocities read from the history: spin speed flares the robe, travel drags the hem. */
private fun motion(hist: List<Sk>) {
    val s0 = hist[0]; val s2 = hist[min(2, hist.size - 1)]; val s3 = hist[min(3, hist.size - 1)]
    var dtn = s0.p["turn"] - s2.p["turn"]
    dtn -= dtn.roundToInt()
    s0.spinV = abs(dtn)
    s0.flareT = clamp(s0.p["flare"] + clamp(abs(dtn) * 22, 0f, 1f) + 0.2f * s0.p["lift"], 0f, 1.3f)
    s0.sway = clamp(-(s0.rx - s3.rx) * sign(s0.sx) * 0.8f, -10f, 10f) * (1 - s0.p["still"])
    s0.vy = s0.ry - s3.ry
}

// ---- drawing Wren ---------------------------------------------------------------------------

private val BANGS = "M-17 -83 Q-11 -92 -5 -86 Q0 -93 5 -86 Q11 -92 17 -83 Q13 -90 0 -91 Q-13 -90 -17 -83 Z"
private val RIM = "M-24 -74 Q-23 -103 0 -103 Q23 -103 24 -74 Q17 -94 0 -94 Q-17 -94 -24 -74 Z"
private val SCARF = "M-18 -58 Q0 -50 18 -58 L18 -53 Q0 -45 -18 -53 Z"
private val STAR = "M0 -10 L2.6 -3 L10 -2.6 L4.2 2 L6.3 9.2 L0 5 L-6.3 9.2 L-4.2 2 L-10 -2.6 L-2.6 -3 Z"

private fun Gfx.ribbon(pts: List<V>, w0: Float, w1: Float, fill: Int) {
    val n = pts.size
    val L = ArrayList<V>(n); val R = ArrayList<V>(n)
    for (i in 0 until n) {
        val a = pts[max(0, i - 1)]; val b = pts[min(n - 1, i + 1)]
        var nx = -(b.y - a.y); var ny = b.x - a.x
        val d = hypot(nx, ny).takeIf { it > 0 } ?: 1f
        nx /= d; ny /= d
        val w = lerp(w0, w1, i / (n - 1f)) / 2
        L += V(pts[i].x + nx * w, pts[i].y + ny * w); R += V(pts[i].x - nx * w, pts[i].y - ny * w)
    }
    val p = begin(); p.moveTo(L[0].x, L[0].y)
    for (i in 1 until n) p.lineTo(L[i].x, L[i].y)
    for (i in n - 1 downTo 0) p.lineTo(R[i].x, R[i].y)
    p.close(); fill(p, fill)
}

private fun scarfTail(hist: List<Sk>): List<V> {
    val s0 = hist[0]; val p = s0.p; val n = 5; val seg = 6f; val sgn = sign(s0.sx)
    val sway = (1 - p["still"]) * sin(TAU * s0.tA / 2200) * 0.11f
    val pts = ArrayList<V>()
    for (i in 0..n) {
        val h = hist[min(hist.size - 1, i * 2)]
        val a = toW(h, h.scarfA)
        val ang = 0.45f + i * 0.13f - sway - p["lift"] * 1.25f
        val wob = (1 - p["still"]) * sin(s0.tA * 0.005f + i * 0.9f) * 0.5f * i * (0.25f + p["lift"])
        pts += V(a.x + cos(ang) * seg * i * sgn, a.y + sin(ang) * seg * i + wob)
    }
    for (i in 1 until pts.size) {
        val dx = pts[i].x - pts[i - 1].x; val dy = pts[i].y - pts[i - 1].y; val d = hypot(dx, dy).takeIf { it > 0 } ?: 1f
        if (d > seg) pts[i] = V(pts[i - 1].x + dx / d * seg, pts[i - 1].y + dy / d * seg)
    }
    return pts
}

private fun Gfx.drawLegs(sk: Sk) {
    val p = sk.p
    val show = clamp(p["walk"] + p["run"] + p["toe"] + (if (p.y < -2) 1f else 0f), 0f, 1f)
    if (show < 0.02f) return
    save(); alpha *= show
    val air = if (p.y < -2) clamp(-p.y / 20, 0f, 1f) else 0f
    for (side in listOf(-1, 1)) {
        val off = if (side > 0) 0f else PIf
        val stride = sin(sk.phW + off) * 5 * p["walk"] + sin(sk.phR + off) * 8 * p["run"]
        val lift = max(0f, cos(sk.phW + off)) * 3 * p["walk"] + max(0f, cos(sk.phR + off)) * 6 * p["run"]
        line(side * 7f, -6f, side * 8 + stride + side * air * 2, GROUND + 5 * p["toe"] - lift - 3 * air, cloth.robe, 4f)
    }
    restore()
}

private fun Gfx.drawRobe(sk: Sk) {
    val p = sk.p; val f = sk.flareT; val s = sk.sway; val ku = sk.ku; val t = sk.tA; val kw = 4 * p["kneel"]
    val Lx = -35 - 9 * f - kw + s * 0.5f; val Rx = 35 + 9 * f + kw + s * 0.5f; val Hy = -2 - 7 * f
    val top = -66 + ku
    val ripple = 2.4f * f * (1 - p["still"])
    fun hem(u: Float): V {
        val a = (1 - u) * (1 - u); val b = 2 * (1 - u) * u; val c = u * u
        val x = a * Rx + b * s + c * Lx; val y = a * Hy + b * (6 - 2 * f) + c * Hy
        return V(x, y + sin(u * PIf * 5 + t * 0.006f) * ripple * sin(u * PIf))
    }
    val path = begin()
    path.moveTo(-25f, top); path.quadTo(0f, top - 18, 25f, top)
    path.quadTo(31 + 6 * f + kw, (top + Hy) / 2, Rx, Hy)
    for (i in 1..16) { val q = hem(i / 16f); path.lineTo(q.x, q.y) }
    path.quadTo(-31 - 6 * f - kw, (top + Hy) / 2, -25f, top)
    path.close(); fill(path, cloth.robe)
    val hemLine = begin()
    for (i in 0..16) {
        val q = hem(0.035f + 0.93f * i / 16)
        if (i == 0) hemLine.moveTo(q.x, q.y - 4) else hemLine.lineTo(q.x, q.y - 4)
    }
    stroke(hemLine, cloth.hem, 2.5f)
}

private fun Gfx.drawSatchel(sk: Sk) {
    val bounce = clamp(sk.vy * -0.35f, -2.5f, 2.5f) * (1 - sk.p["still"])
    save(); translate(0f, sk.ku * 0.6f + bounce)
    fill(rrect(-31f, -44f, 19f, 17f, 3f), WC.satchel)
    val sc = rrect(-27f, -52f, 8f, 15f, 3.5f)
    fill(sc, WC.scroll); stroke(sc, WC.scrollEdge, 1f)
    restore()
}

/** The colour of her eyes, when they have one. */
private fun Gfx.iris(rx: Float, ry: Float, half: Boolean = false) {
    val color = cloth.iris ?: return; val y = if (half) 0.4f else 0.25f
    if (half) { val p = begin(); ellipseArc(0f, y, rx, ry, 0f, PIf); p.close(); fill(p, color) } else fill(ellipse(0f, y, rx, ry), color)
    fill(circle(0f, y + if (half) 0.9f else 0.2f, 0.95f), 0xFF0C2A78.toInt())
}

private fun Gfx.eye(x: Float, y: Float, state: String, blink: Float, side: Int, far: Float, tierCol: Int, tA: Float) {
    save(); translate(x, y); scale(far, 1f)
    val open = 1 - clamp(blink, 0f, 1f)
    val lidded = state == "open" || state == "wide" || state == "glow" || state == "calm" || state == "focus"
    if (lidded && blink > 0.85f) { line(-2.8f, 0.8f, 2.8f, 0.8f, WC.ink, 1.3f); restore(); return }
    when (state) {
        "open", "wide" -> {
            val k = if (state == "wide") 1.18f else 1f
            fill(ellipse(0f, 0f, 2.7f * k, 3.5f * k * open), WC.ink); iris(2.2f * k, 2.9f * k * open)
            if (open > 0.5f) fill(circle(1f, -1.4f, 0.95f * k), WC.white)
        }
        // Lit from within but steady: lidded like her focus, gold where the ink would be, the tier's colour at its heart.
        "glow" -> {
            glow(0f, 0.6f, 6f, mixHex(tierCol, WC.gold, 0.5f), 0.6f)
            val p = begin(); ellipseArc(0f, -0.7f, 2.8f, 3.3f * open, 0f, PIf); p.close(); fill(p, WC.gold)
            if (open > 0.5f) {
                fill(circle(0.2f, 0.8f, 1.25f), mixHex(tierCol, WC.ink, 0.35f))
                fill(circle(0.75f, 0.1f, 0.55f), WC.white)
            }
            line(-3.3f, -0.7f + side * 0.3f, 3.3f, -0.7f - side * 0.3f, WC.ink, 1.4f)
        }
        "calm" -> {
            // Open and bright, as on the design canvas: a full oval and a catch-light, with one small lash at the outer corner.
            fill(ellipse(0f, 0.2f, 2.7f, 3.4f * open), WC.ink); iris(2.2f, 2.85f * open)
            if (open > 0.5f) {
                fill(circle(0.95f, -1.1f, 0.95f), WC.white)
                line(2.1f * side, -2.6f, 3.5f * side, -3.7f, WC.ink, 1f)
            }
        }
        "focus" -> {
            val p = begin(); ellipseArc(0f, 0.3f, 2.9f, 2.9f * open, 0f, PIf); p.close(); fill(p, WC.ink); iris(2.4f, 2.4f * open, half = true)
            line(-3.4f, -0.1f + side * 0.9f, 3.4f, -0.1f - side * 0.9f, WC.ink, 1.35f)
        }
        // Narrowed to a slit, the lid pressed flat: she is trying to make something out.
        "squint" -> {
            val p = begin(); ellipseArc(0f, 0.2f, 2.9f, 1.5f, 0f, PIf); p.close(); fill(p, WC.ink)
            line(-3.6f, 0.1f, 3.6f, 0.1f, WC.ink, 1.4f)
        }
        // One eye open: she isn't getting up for this.
        "one" -> { restore(); eye(x, y, if (side < 0) "closed" else "calm", 0f, side, far, tierCol, tA); return }
        "closed" -> { val p = begin(); p.moveTo(-3f, -0.3f); p.quadTo(0f, 2.6f, 3f, -0.3f); stroke(p, WC.ink, 1.4f) }
        "happy" -> { val p = begin(); p.moveTo(-3f, 1.3f); p.quadTo(0f, -2.4f, 3f, 1.3f); stroke(p, WC.ink, 1.4f) }
        "wince" -> {
            val sd = -side.toFloat()
            val p = begin(); p.moveTo(-2.4f * sd, -2.4f); p.lineTo(2.2f * sd, 0f); p.lineTo(-2.4f * sd, 2.4f); stroke(p, WC.ink, 1.4f)
        }
        "daze" -> {
            val p = begin()
            val rot = tA * 0.006f * side
            for (i in 0..22) {
                val a = rot + i * 0.52f; val r = 0.25f + i * 0.13f
                if (i == 0) p.moveTo(cos(a) * r, sin(a) * r) else p.lineTo(cos(a) * r, sin(a) * r)
            }
            stroke(p, WC.ink, 1.05f)
        }
    }
    restore()
}

private fun Gfx.mouth(state: String, ex: Float, tA: Float) {
    save(); translate(ex, 0f)
    val p = begin()
    when (state) {
        "smile" -> { p.moveTo(-3f, -66f); p.quadTo(0f, -63f, 3f, -66f); stroke(p, WC.mouth, 1.4f) }
        "soft" -> { p.moveTo(-2.4f, -65.6f); p.quadTo(0f, -64f, 2.4f, -65.6f); stroke(p, WC.mouth, 1.4f) }
        // At rest: level and composed, with the faintest lift at the corners (the real smile is for victory).
        "rest" -> { p.moveTo(-2.3f, -65.5f); p.quadTo(0f, -64.7f, 2.3f, -65.5f); stroke(p, WC.mouth, 1.4f) }
        "o" -> fill(ellipse(0f, -65f, 1.5f, 1.9f), WC.mouth)
        "yawn" -> fill(ellipse(0f, -63.6f, 3.4f, 4.4f), WC.mouth)
        "chant" -> { val k = 0.55f + 0.6f * abs(sin(tA * 0.012f)); fill(ellipse(0f, -65f, 1.6f, 1.9f * k), WC.mouth) }
        "wince" -> { p.moveTo(-3f, -64.4f); p.quadTo(0f, -66.8f, 3f, -64.4f); stroke(p, WC.mouth, 1.4f) }
        else -> { p.moveTo(-2.3f, -65.3f); p.lineTo(2.3f, -65.3f); stroke(p, WC.mouth, 1.4f) }
    }
    restore()
}

private fun Gfx.drawFace(p: Pose, lx: Float, tA: Float, shift: Float) {
    val ex = lx * 4.6f + shift
    val tc = TIERS[p["tier"].toInt().coerceIn(0, 5)].color
    for (side in listOf(-1, 1)) {
        val farSide = (side < 0 && lx > 0) || (side > 0 && lx < 0)
        eye(side * 7 + ex, -73f, p.eyes, p["blink"], side, if (farSide) 1 - 0.18f * abs(lx) else 1f, tc, tA)
    }
    if (p["blush"] > 0.01f) for (bx in listOf(-12f, 12f)) fill(ellipse(bx + ex - lx * 0.2f, -67f, 3.6f, 2f), rgba(WC.blush, p["blush"]))
    mouth(p.mouth, ex, tA)
    if (p["sweat"] > 0.01f) {
        val u = mod(tA / 1700, 1f); val x = 17 + ex * 0.6f; val y = -84 + u * 8
        val d = begin(); d.moveTo(x, y - 5.4f); d.quadTo(x + 3.4f, y, x, y + 2.2f); d.quadTo(x - 3.4f, y, x, y - 5.4f)
        fill(d, rgba(WC.sweat, p["sweat"] * (1 - u * 0.5f)))
        fill(circle(x - 0.9f, y - 0.6f, 0.8f), rgba(WC.white, 0.8f * p["sweat"] * (1 - u * 0.5f)))
    }
}

private fun Gfx.drawHead(sk: Sk) {
    val p = sk.p; val lx = sk.lookX; val a0 = alpha; val sh = sk.spinShift
    save(); translate(0f, -56 + sk.ku); scale(sk.headK, 1f); rotate(p["head"]); translate(0f, 56f)
    fill(circle(0f, -78f, 26f), cloth.hood)
    if (sk.backVis > 0.01f) {
        alpha = a0 * sk.backVis
        fill(circle(0f, -77f, 20f), cloth.hoodBack)
        val s = begin(); s.moveTo(0f, -103f); s.quadTo(1.5f, -80f, 0f, -57f); stroke(s, cloth.seam, 1.5f)
        alpha = a0
    }
    if (sk.faceVis > 0.01f) {
        alpha = a0 * sk.faceVis
        save(); clip(Path(circle(0f, -78f, 25.6f)))
        fill(circle(lx * 3.4f + sh, -74f, 19f), WC.skin)
        save(); translate(lx * 4.2f + sh, 0f); fill(SvgPaths.of(BANGS), WC.hair); restore()
        save(); translate(lx * 1.6f + sh * 0.85f, 0f); fill(SvgPaths.of(RIM), cloth.robe); restore()
        drawFace(p, lx, sk.tA, sh * 1.1f)
        restore()
        alpha = a0
    }
    restore()
}

/** The skin being drawn right now: drawing happens on one thread, a frame at a time. */
private var drawingSkin = StaffSkin.WILLOW
/** What she wears: her indigo robe or, awake in a Supernova's finisher, a white one with gold trim, and blue eyes ([iris]). */
private class Cloth(val robe: Int, val sleeve: Int, val hood: Int, val hoodBack: Int, val seam: Int, val hem: Int, val iris: Int?)
private val INDIGO = Cloth(WC.robe, WC.robe, WC.hood, WC.hoodBack, 0xFF141E52.toInt(), WC.gold, null)
private val AWAKE = Cloth(0xFFF7F9FF.toInt(), 0xFFDCE4F9.toInt(), 0xFFE2E8FA.toInt(), 0xFFCDD6F1.toInt(), 0xFFA9B5DC.toInt(), 0xFFFFD25E.toInt(), 0xFF2E8BFF.toInt())
private var cloth = INDIGO

private fun Gfx.arm(S: V, E: V, H: V) {
    val p = begin(); p.moveTo(S.x, S.y); p.lineTo(E.x, E.y); p.lineTo(H.x, H.y); stroke(p, cloth.sleeve, 8f)
    fill(circle(H.x, H.y, 5f), WC.skin)
}

private fun Gfx.drawStaffGroup(sk: Sk) {
    val p = sk.p; val tc = TIERS[p["tier"].toInt().coerceIn(0, 5)].color; val ch = p["charge"]
    if (p["nostaff"] > 0.5f) { arm(sk.Sf, sk.Ef, sk.Hf); return }
    val look = StaffLook.of(drawingSkin)
    line(sk.SB.x, sk.SB.y, sk.ST.x, sk.ST.y, look.wood, 3.5f)
    arm(sk.Sf, sk.Ef, sk.Hf)
    val S = sk.SC
    drawStaffFlourish(drawingSkin, S, sk.tA, p["still"] > 0.5f)
    val tw = if (p["still"] > 0.5f) 0.8f else 0.78f + 0.22f * sin(TAU * sk.tA / 2400)
    val gr = 17 * (1 + 0.9f * ch)
    fill(circle(S.x, S.y, gr), radial(S.x, S.y, gr, 0f to rgba(mixHex(WC.goldPale, tc, p["tint"] * 0.5f), 0.95f * p["glow"] * tw), 1f to rgba(mixHex(WC.gold, tc, p["tint"]), 0f)))
    val dead = 1 - clamp(p["glow"] / 0.35f, 0f, 1f)
    val k = 1 + 0.45f * ch + 0.04f * ch * sin(sk.tA * 0.02f)
    save(); translate(S.x, S.y); rotate(p["sa"]); scale(k, k)
    val star = SvgPaths.of(STAR)
    fill(star, mixHex(mixHex(mixHex(look.star, tc, p["tint"] * 0.6f), WC.frost, p["still"] * 0.5f), 0xFF6B6A86.toInt(), dead))
    stroke(star, mixHex(WC.goldPale, 0xFF8D8CA6.toInt(), dead), 1 / k)
    restore()
    // Four motes orbit the star; stronger words add a faster outer ring.
    val frozen = p["still"] > 0.5f
    val mc = if (frozen) WC.frost else mixHex(WC.goldPale, tc, p["tint"])
    val n1 = (4 * p["motes"]).roundToInt()
    for (i in 0 until n1) {
        val a = (if (frozen) 0.4f else sk.tA * TAU / 5000) + i * TAU / 4
        fill(circle(S.x + cos(a) * 15, S.y + sin(a) * 15, if (i % 2 == 1) 1.3f else 1.6f), mc)
    }
    val n2 = (6 * ch * p["motes"]).roundToInt()
    for (i in 0 until n2) {
        val a = (if (frozen) 1f else -sk.tA * TAU / 1700) + i * TAU / max(1, n2)
        val r = 21 + 2 * sin(sk.tA * 0.004f + i)
        fill(star4(S.x + cos(a) * r, S.y + sin(a) * r * 0.8f, 2.6f, 0.9f, 0f), mc)
    }
}

private val STONE by lazy {
    // Greyscale, a little warm and flattened, so she reads as carved rather than faded.
    android.graphics.Paint().apply {
        colorFilter = android.graphics.ColorMatrixColorFilter(floatArrayOf(
            .27f, .45f, .10f, 0f, 38f,
            .26f, .45f, .10f, 0f, 36f,
            .25f, .43f, .10f, 0f, 34f,
            0f, 0f, 0f, 1f, 0f))
    }
}

private fun Gfx.drawFigure(hist: List<Sk>, headOnly: Boolean) {
    if (hist[0].p["stone"] > 0.5f && !headOnly) {
        val layer = canvas.saveLayer(null, STONE)
        drawLiving(hist, false)
        canvas.restoreToCount(layer)
    } else drawLiving(hist, headOnly)
}

private fun Gfx.drawLiving(hist: List<Sk>, headOnly: Boolean) {
    val sk = hist[0]; val p = sk.p
    fun local() { save(); translate(sk.rx, sk.ry); rotate(sk.lean); scale(sk.sxe, p["sq"]) }
    if (headOnly) {
        local(); drawHead(sk); save(); translate(0f, sk.ku); fill(SvgPaths.of(SCARF), WC.scarf); restore(); restore()
        return
    }
    val tail = scarfTail(hist)
    if (!sk.front) ribbon(tail, 5f, 7.5f, WC.scarfTail)
    local()
    if (sk.front) arm(sk.Sb, sk.Eb, sk.Hb) else drawStaffGroup(sk)
    drawLegs(sk)
    drawRobe(sk)
    drawSatchel(sk)
    drawHead(sk)
    save(); translate(0f, sk.ku); fill(SvgPaths.of(SCARF), WC.scarf); restore()
    restore()
    if (sk.front) ribbon(tail, 5f, 7.5f, WC.scarfTail)
    local()
    if (sk.front) drawStaffGroup(sk) else arm(sk.Sb, sk.Eb, sk.Hb)
    restore()
}

private fun Gfx.shadow(sk: Sk) {
    val h = clamp(-(sk.ry + 5 * sk.p["toe"]) / 40, 0f, 0.7f)
    fill(ellipse(sk.rx, 6f, 32 * (1 - h * 0.5f), 6 * (1 - h * 0.5f)), rgba(WC.night, 0.45f * (1 - h) * sk.p["alpha"]))
}

// ---- effects ------------------------------------------------------------------------------

internal fun Gfx.sparkle(x: Float, y: Float, R: Float, col: Int, a: Float, rot: Float = 0f) {
    if (a <= 0.01f) return
    glow(x, y, R * 2.4f, col, a * 0.45f)
    fill(star4(x, y, R, R * 0.32f, rot), rgba(col, a))
}

internal fun Gfx.burst(x: Float, y: Float, u: Float, n: Int, R: Float, col: Int, seed: Int) {
    if (u <= 0 || u >= 1) return
    for (i in 0 until n) {
        val a = hash(i, seed) * TAU; val sp = 0.5f + hash(i, seed + 1) * 0.6f; val d = Ease.o(u) * R * sp
        sparkle(x + cos(a) * d, y + sin(a) * d * 0.8f, 2 + 1.6f * (1 - u), col, 1 - u, a)
    }
}

internal fun Gfx.groundRing(x: Float, y: Float, u: Float, R: Float, col: Int, a: Float) {
    if (u <= 0 || u >= 1) return
    val r = Ease.o(u) * R
    stroke(ellipse(x, y, r, r * 0.22f), rgba(col, a * (1 - u)), 2.4f * (1 - u) + 0.6f)
}

private fun Gfx.glyphRing(x: Float, y: Float, r: Float, col: Int, a: Float, rot: Float) {
    if (a <= 0.01f) return
    save(); translate(x, y); scale(1f, 0.24f)
    stroke(circle(0f, 0f, r), rgba(col, a), 1.6f)
    stroke(circle(0f, 0f, r * 0.76f), rgba(col, a * 0.55f), 1f)
    for (i in 0 until 8) {
        val ang = rot + i * TAU / 8
        fill(star4(cos(ang) * r * 0.88f, sin(ang) * r * 0.88f, 3.4f, 1.2f, 0f), rgba(col, a))
    }
    restore()
}

private fun Gfx.chargeBack(env: Env) {
    val p = env.sk.p; val c = p["charge"]
    if (c < 0.01f) return
    val tier = p["tier"].toInt().coerceIn(0, 5)
    val col = TIERS[tier].color; val x = env.sk.rx
    save(); translate(x, 6f); scale(1f, 0.22f)
    glow(0f, 0f, 46 * (0.6f + 0.4f * c), col, 0.38f * c * (0.85f + 0.15f * sin(env.tA * 0.012f)))
    restore()
    if (tier >= 2) glyphRing(x, 6f, 26f + 6 * tier, col, clamp((c - 0.4f) * 1.4f, 0f, 0.85f), env.tA * 0.0006f)
}

private fun Gfx.starTrail(env: Env) {
    val h = env.hist; val p = env.sk.p
    val col = mixHex(WC.goldPale, TIERS[p["tier"].toInt().coerceIn(0, 5)].color, max(p["tint"], 0.4f))
    var prev = toW(h[0], h[0].SC)
    for (i in 1 until min(12, h.size)) {
        val q = toW(h[i], h[i].SC)
        val sp = hypot(q.x - prev.x, q.y - prev.y)
        // A jump this long is Wren blinking somewhere (Quickdraw's dash), not a swing: the trail stops there.
        if (sp > 40f) break
        val a = clamp((sp - 2.2f) / 5, 0f, 1f) * (1 - i / 12f)
        if (a > 0.02f) line(prev.x, prev.y, q.x, q.y, rgba(col, a * 0.9f), 5 * (1 - i / 12f) + 0.6f)
        prev = q
    }
}

/** Cast letters are drawn this much bigger than the 14-unit plate, the size of the attack boards on the design canvas. */
const val LETTER_K = 1.6f

/** The star kinds' colors, by [com.starwright.game.logic.StarKind] ordinal (as the info cards show them). */
internal val STAR_COLORS = intArrayOf(0xFFFFD36B.toInt(), 0xFFDDE6FF.toInt(), 0xFF7FC4FF.toInt(), 0xFFFF9A5C.toInt(), 0xFFFF7A4A.toInt(), 0xFFBDF4FF.toInt(), 0xFF9CF0C8.toInt(), 0xFFEDACFF.toInt())
private const val KIND_STAR = 0; private const val KIND_HALO = 1; private const val KIND_FLARE = 4; private const val KIND_COMET = 5

// The word being cast while its letters draw: each letter's star kind, how long since the gather ended, and the letter
// [face] last named, so [tile] can dress a star letter in its element without every choreography passing it along.
private var castStars: IntArray = NO_STARS
private var castSinceGather = 0f
private var faceIdx = -1

/** One letter tile in flight. A star letter wears its star: a colored rim and glow (Star bigger, Halo spinning, Comet an ice diamond, Flare burning). */
fun Gfx.tile(x: Float, y: Float, ch: String, s: Float, rot: Float, a: Float, glowCol: Int?, glowA: Float) {
    val star = if (faceIdx in castStars.indices) castStars[faceIdx] else -1
    faceIdx = -1
    if (a <= 0.01f || s <= 0.02f) return
    var k = s * LETTER_K; var r = rot
    if (star == KIND_STAR) k *= 1.35f
    if (star == KIND_HALO) r += max(0f, castSinceGather) * 0.0157f
    if (star == KIND_COMET) r += PIf / 4
    save(); translate(x, y); rotate(r); scale(k, k); alpha *= a
    if (star >= 0) {
        val sc = STAR_COLORS[star]
        glow(0f, 0f, 19f, sc, 0.75f)
        if (star == KIND_FLARE) glow(0f, -2f, 14f, 0xFFFF8A4C.toInt(), 0.5f + 0.3f * sin(castSinceGather * 0.03f))
    } else if (glowCol != null && glowA > 0) glow(0f, 0f, 15f, glowCol, glowA)
    val plate = rrect(-7f, -7f, 14f, 14f, 3.6f)
    if (star == KIND_COMET) fill(plate, linear(-5f, -7f, 5f, 7f, 0f to 0xFFF4FBFF.toInt(), 1f to 0xFFBFE6FF.toInt()))
    else fill(plate, radial(-1.2f, -1.7f, 12f, 0f to 0xFFFFFDF6.toInt(), 0.58f to 0xFFF1E7CC.toInt(), 1f to 0xFFDCCBA2.toInt()))
    if (star >= 0) stroke(rrect(-7f, -7f, 14f, 14f, 3.6f), STAR_COLORS[star], 1.5f)
    if (star == KIND_COMET) rotate(-PIf / 4)
    text(ch, 0f, 0.8f, if (ch.length > 1) 8f else 10f, WC.ink, WrenFonts.heading, 700)
    restore()
}

/** The word's letters: they rise from the board, hold a formation through the charge, fly at the release. */
private fun Gfx.letters(env: Env, c: CastShape, t: Float, layer: String, word: String, stars: IntArray) {
    if (layer == "front") { env.fx.tier = c.tierIdx; env.fx.color = TIERS[c.tierIdx].color }
    castStars = stars; castSinceGather = t - c.ph[0]
    try { choreograph(env, c, t, layer, word) } finally { castStars = NO_STARS; faceIdx = -1 }
}

private fun Gfx.choreograph(env: Env, c: CastShape, t: Float, layer: String, word: String) {
    val form = c.form
    if (layer == "ground") {
        when (form) {
            "sun" -> novaGround(env, c, t)
            "meteor" -> meteorGround(env, c, t, word)
            "name" -> nameGround(env, c, t)
            "galaxy" -> galaxyGround(env, c, t)
        }
        return
    }
    when (form) {
        "line" -> flick(env, c, t, layer, word)
        "scoop" -> scoop(env, c, t, layer, word)
        "bat" -> bat(env, c, t, layer, word)
        "orbit" -> orbit(env, c, t, layer, word)
        "arc" -> volley(env, c, t, layer, word)
        "ribbon" -> ribbon(env, c, t, layer, word)
        "constellation" -> constellation(env, c, t, layer, word)
        "drill" -> drill(env, c, t, layer, word)
        "wing" -> starwing(env, c, t, layer, word)
        "halo" -> halo(env, c, t, layer, word)
        "forge" -> starForge(env, c, t, layer, word)
        "cut" -> chartCut(env, c, t, layer, word)
        "twin" -> twin(env, c, t, layer, word)
        "meteor" -> meteor(env, c, t, layer, word)
        "quick" -> quickdraw(env, c, t, layer, word)
        "sun" -> nova(env, c, t, layer, word)
        "name" -> nameTheSky(env, c, t, layer, word)
        "galaxy" -> galaxy(env, c, t, layer, word)
    }
}

/** Where letter [i] of [n] is as it rises from the board to [to] during the gather: x, y, alpha and spin. */
internal fun gatherAt(i: Int, n: Int, G: Float, t: Float, to: V): FloatArray {
    val gs = min(70f, G / (2 * n)); val g0 = i * gs
    val gu = Ease.o(ramp(t, g0, g0 + min(G * 0.65f, G - (n - 1) * gs)))
    return floatArrayOf(lerp(-34f + i * 8, to.x, gu), lerp(70f, to.y, gu), if (gu > 0) 1f else 0f, (1 - gu) * 1.2f)
}

/** The animation tester's pick of choreography by tier; without one, each strike picks one of its tier's three. */
val FORM_OVERRIDE = HashMap<Int, String>()

/** The attack board's three choreographies for each tier (the first is the one Wren's animation sheet is timed to). */
val FORMS: List<List<String>> = listOf(
    listOf("line", "scoop", "bat"),
    listOf("orbit", "arc", "ribbon"),
    listOf("constellation", "drill", "wing"),
    listOf("halo", "forge", "cut"),
    listOf("twin", "meteor", "quick"),
    listOf("sun", "name", "galaxy"),
)

/** Where the foe's middle is, in Wren's units: a little past its near edge. */
internal fun foeAt(env: Env) = V(env.edgeX + 30f, -62f)

/** The face of letter [i]: Qu for Q. */
internal fun face(word: String, i: Int): String { faceIdx = i; val ch = word[i]; return if (ch == 'Q') "Qu" else ch.toString() }

/** Forked lightning crackling around [at], re-drawn every few frames. */
internal fun Gfx.zap(at: V, u: Float, frame: Int) {
    if (u >= 0.8f) return
    for (b in 0 until 4) {
        val a = hash(b + frame * 7, 71) * TAU; val len = 34f + hash(b, 73) * 26
        val p = begin(); var x = at.x; var y = at.y; p.moveTo(x, y)
        for (k in 1..5) {
            val d = len * k / 5
            x = at.x + cos(a) * d + (hash(b * 9 + k + frame, 75) - 0.5f) * 12
            y = at.y + sin(a) * d * 0.8f + (hash(b * 5 + k + frame, 77) - 0.5f) * 12
            p.lineTo(x, y)
        }
        stroke(p, rgba(0xFFBFE6FF.toInt(), 0.95f * (1 - u)), 2.2f)
        stroke(p, rgba(WC.white, 1 - u), 1f)
    }
}

private fun Gfx.impactMarks(x: Float, y: Float, u: Float, col: Int, big: Boolean) {
    if (u <= 0 || u >= 1) return
    val n = if (big) 8 else 6
    for (i in 0 until n) {
        val a = -PIf / 2 + (i - (n - 1) / 2f) * 0.42f; val r0 = 6 + u * 10; val r1 = r0 + (if (big) 11 else 8) * (1 - u)
        line(x + cos(a + PIf / 2) * r0, y + sin(a + PIf / 2) * r0 * 0.9f, x + cos(a + PIf / 2) * r1, y + sin(a + PIf / 2) * r1 * 0.9f, rgba(col, 1 - u), if (big) 2.4f else 1.8f)
    }
    sparkle(x, y, if (big) 7f else 5f, WC.white, 1 - u, u * 2)
}

internal fun Gfx.dust(x: Float, y: Float, u: Float, dir: Int, k: Float = 1f) {
    if (u <= 0 || u >= 1) return
    for (i in 0 until 3) fill(circle(x + dir * (4f + i * 5) * (0.5f + u), y - u * (5 + i * 2), 2.5f + u * (4 + i)), rgba(WC.mist, 0.35f * (1 - u) * k))
}

private fun Gfx.flame(x: Float, y: Float, h: Float, a: Float) {
    if (a <= 0.01f) return
    val p = begin()
    p.moveTo(x - 2.4f, y); p.quadTo(x - 2.8f, y - h * 0.5f, x, y - h); p.quadTo(x + 2.8f, y - h * 0.5f, x + 2.4f, y); p.close()
    fill(p, linear(x, y, x, y - h, 0f to rgba(WC.ember, 0.95f * a), 1f to rgba(WC.flame, 0.2f * a)))
}

private fun Gfx.crescent(cx: Float, cy: Float, R: Float, col: Int, a: Float) {
    if (a <= 0.01f) return
    glow(cx, cy, R * 1.9f, col, 0.35f * a)
    save()
    val cut = Path().apply {
        fillType = Path.FillType.EVEN_ODD
        addRect(cx - R * 3, cy - R * 3, cx + R * 3, cy + R * 3, Path.Direction.CW)
        addCircle(cx + R * 0.42f, cy - R * 0.16f, R * 0.84f, Path.Direction.CCW)
    }
    clip(cut)
    fill(circle(cx, cy, R), rgba(col, a))
    restore()
}

private fun Gfx.wardBubble(sk: Sk, a: Float, tA: Float) {
    if (a <= 0.01f) return
    val cx = sk.rx; val cy = -52f
    val e = ellipse(cx, cy, 44f, 62f)
    stroke(e, rgba(WC.moon, 0.45f * a), 1.6f)
    fill(ellipse(cx, cy, 44f, 62f), rgba(WC.moon, 0.07f * a))
    for (i in 0 until 5) {
        val ang = tA * 0.0009f + i * TAU / 5
        sparkle(cx + cos(ang) * 44, cy + sin(ang) * 62, 2.4f, WC.moon, a * (0.5f + 0.5f * sin(tA * 0.005f + i)), 0f)
    }
}

private fun Gfx.dazeStars(sk: Sk, tA: Float) {
    val h = toW(sk, V(0f, -110 + sk.ku))
    for (i in 0 until 3) {
        val a = tA * 0.004f + i * TAU / 3; val front = sin(a) > 0
        sparkle(h.x + cos(a) * 19, h.y + sin(a) * 5, if (front) 3.6f else 2.6f, WC.goldPale, if (front) 1f else 0.6f, a)
    }
}

private fun Gfx.scorchFx(sk: Sk, tA: Float, I: Float) {
    for (i in 0 until 9) {
        val lx = -30 + i * 7.5f + sin(tA * 0.003f + i) * 1.2f
        val w = toW(sk, V(lx, -1f))
        val h = (8 + 6 * abs(sin(tA * 0.011f + i * 1.7f))) * I
        glow(w.x, w.y - 3, 10f, WC.ember, 0.3f * I)
        flame(w.x, w.y, h, I)
    }
    for (i in 0 until 10) {
        val u = mod(tA * 0.0006f + hash(i, 4), 1f); val w = toW(sk, V(-30 + hash(i, 5) * 60, -2f))
        fill(circle(w.x + sin(u * 7 + i) * 4, w.y - u * 56, 1.3f), rgba(WC.ember, (1 - u) * 0.9f * I))
    }
    for (i in 0 until 3) {
        val u = mod(tA * 0.00035f + i / 3f, 1f); val w = toW(sk, V(-18f + i * 18, -6f))
        fill(circle(w.x + sin(u * 5 + i) * 5, w.y - u * 40, 3 + u * 7), rgba(0xFF8D8FA8.toInt(), 0.22f * (1 - u) * I))
    }
}

private fun Gfx.sealFx(sk: Sk, tA: Float, k: Float) {
    val c = toW(sk, sk.satchelC); val pulse = 0.65f + 0.35f * sin(tA * 0.005f)
    glow(c.x, c.y, 22f, WC.lilac, 0.35f * pulse * k)
    stroke(circle(c.x, c.y, 13f), rgba(WC.lilac, 0.9f * k), 1.8f)
    for (i in 0 until 6) {
        val a = tA * 0.0012f + i * TAU / 6
        line(c.x + cos(a) * 10, c.y + sin(a) * 10, c.x + cos(a) * 15.5f, c.y + sin(a) * 15.5f, rgba(WC.lilac, 0.9f * k), 1.8f)
    }
    line(c.x - 8, c.y - 7, c.x + 8, c.y + 7, rgba(WC.lilac, pulse * k), 2.2f)
    line(c.x + 8, c.y - 7, c.x - 8, c.y + 7, rgba(WC.lilac, pulse * k), 2.2f)
}

private fun Gfx.thornFx(sk: Sk, prick: Float) {
    val d = sk.d; val nrm = V(-d.y, d.x)
    val pts = (0..28).map { i ->
        val f = 0.05f + 0.55f * i / 28; val b = sk.staffAt(f); val off = sin(f * 46) * 3.4f
        toW(sk, V(b.x + nrm.x * off, b.y + nrm.y * off))
    }
    val p = begin(); pts.forEachIndexed { i, q -> if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }
    stroke(p, mixHex(WC.thorn, WC.rose, prick), 1.8f)
    val hi = mixHex(WC.thornHi, WC.rose, prick)
    var i = 2
    while (i < pts.size) {
        val q = pts[i]
        val tri = begin(); tri.moveTo(q.x - 1.6f, q.y); tri.lineTo(q.x + if (i % 8 != 0) 3.6f else -3.6f, q.y - 2.2f); tri.lineTo(q.x + 1.6f, q.y); tri.close()
        fill(tri, hi)
        i += 4
    }
}

/** Venom: slow green beads climb her sleeve and drip from the hem. */
private fun Gfx.venomFx(sk: Sk, tA: Float) {
    val c = 0xFF9BE84F.toInt()
    for (i in 0 until 7) {
        val u = mod(tA * 0.00045f + hash(i, 31), 1f)
        val w = toW(sk, V(-22 + i * 7f, -30f + 32 * u))
        glow(w.x, w.y, 7f, c, 0.3f * (1 - u))
        fill(ellipse(w.x, w.y, 1.7f, 2.6f), rgba(c, 0.95f * sin(u * PIf)))
    }
    for (i in 0 until 5) {
        val u = mod(tA * 0.0006f + i / 5f, 1f)
        val x = sk.rx + (hash(i, 32) - 0.5f) * 62
        stroke(circle(x, 2 - u * 38, 1.5f + 2.5f * u), rgba(c, 0.7f * (1 - u)), 1.1f)
    }
}

/** A wound: a stitched cut across her robe that throbs. */
private fun Gfx.woundFx(sk: Sk, tA: Float) {
    val beat = 0.55f + 0.45f * sin(tA * 0.007f)
    val a = toW(sk, V(-9f, -46f)); val b = toW(sk, V(9f, -28f))
    glow((a.x + b.x) / 2, (a.y + b.y) / 2, 20f, WC.rose, 0.4f * beat)
    line(a.x, a.y, b.x, b.y, rgba(0xFF8E1F35.toInt(), 1f), 3.4f)
    line(a.x, a.y, b.x, b.y, rgba(WC.rose, 0.5f + 0.5f * beat), 1.6f)
    for (i in 1..3) {
        val f = i / 4f; val x = lerp(a.x, b.x, f); val y = lerp(a.y, b.y, f)
        line(x - 3, y + 3, x + 3, y - 3, rgba(WC.goldPale, 0.9f), 1.2f)
    }
}

/** A hex she carries: a watching eye in a triangle, over her head. */
private fun Gfx.hexFx(sk: Sk, tA: Float) {
    val h = toW(sk, V(0f, -119 + sk.ku)); val c = 0xFFE06ACB.toInt()
    val y = h.y + 1.5f * sin(tA * 0.0024f); val beat = 0.65f + 0.35f * sin(tA * 0.004f)
    glow(h.x, y, 19f, c, 0.45f * beat)
    val p = begin(); p.moveTo(h.x - 11, y - 7); p.lineTo(h.x + 11, y - 7); p.lineTo(h.x, y + 11); p.close()
    fill(p, rgba(WC.night, 0.75f)); stroke(p, rgba(c, 1f), 1.8f)
    val open = if (mod(tA, 3400f) < 160f) 0.5f else 3f
    fill(ellipse(h.x, y - 2, 5f, open), rgba(WC.goldPale, 0.95f))
    if (open > 1f) fill(circle(h.x + 1.4f * sin(tA * 0.0011f), y - 2, 1.6f), rgba(0xFF6A1B6F.toInt(), 1f))
}

/** Stasis: a stopped hourglass over the satchel, its sand hanging in the air. */
private fun Gfx.stasisFx(sk: Sk, tA: Float) {
    val c = toW(sk, sk.satchelC); val col = 0xFFB9A8F0.toInt()
    glow(c.x, c.y, 22f, col, 0.35f)
    val p = begin()
    p.moveTo(c.x - 7, c.y - 11); p.lineTo(c.x + 7, c.y - 11); p.lineTo(c.x - 7, c.y + 11); p.lineTo(c.x + 7, c.y + 11); p.close()
    fill(p, rgba(WC.night, 0.6f)); stroke(p, rgba(col, 0.95f), 1.8f)
    for (i in 0 until 9) {
        val a = i * TAU / 9; val r = 17 + 3 * hash(i, 41)
        fill(circle(c.x + cos(a) * r, c.y + sin(a) * r, 1.3f), rgba(WC.goldPale, 0.45f + 0.35f * sin(tA * 0.002f + i)))
    }
}

/** Stunned: a ring of heavy stars and a jolt mark over her brow. */
private fun Gfx.stunFx(sk: Sk, tA: Float) {
    val h = toW(sk, V(0f, -112 + sk.ku))
    stroke(ellipse(h.x, h.y, 22f, 6f), rgba(WC.gold, 0.45f), 1.2f)
    for (i in 0 until 5) {
        val a = tA * 0.0065f + i * TAU / 5; val near = sin(a) > 0
        sparkle(h.x + cos(a) * 22, h.y + sin(a) * 6, if (near) 5f else 3.4f, WC.gold, if (near) 1f else 0.55f, a)
    }
    for (i in -1..1) line(h.x + i * 7, h.y + 8, h.x + i * 10, h.y - 1 - 2 * abs(sin(tA * 0.009f)), rgba(WC.goldPale, 0.9f), 1.8f)
}

/** Petrified: cracks over the stone and grit falling from it. Her colour goes with the "stone" channel. */
private fun Gfx.stoneFx(sk: Sk, tA: Float) {
    fun crack(vararg pts: Float) {
        val p = begin()
        for (i in pts.indices step 2) { val w = toW(sk, V(pts[i], pts[i + 1])); if (i == 0) p.moveTo(w.x, w.y) else p.lineTo(w.x, w.y) }
        stroke(p, rgba(0xFF3E3C44.toInt(), 0.85f), 1.3f)
    }
    crack(-14f, -92f, -8f, -84f, -11f, -76f, -5f, -70f)
    crack(8f, -46f, 3f, -36f, 9f, -27f, 5f, -16f, 10f, -8f)
    crack(3f, -36f, -7f, -31f, -12f, -22f)
    for (i in 0 until 8) {
        val u = mod(tA * 0.0004f + hash(i, 51), 1f)
        val x = sk.rx + (hash(i, 52) - 0.5f) * 56
        fill(circle(x, -72 * (1 - u) * hash(i, 53), 1.2f + hash(i, 54)), rgba(0xFFB4B2AC.toInt(), 0.8f * (1 - u)))
    }
}

private fun Gfx.stillFx(sk: Sk, a: Float) {
    if (a <= 0.01f) return
    for (i in 0 until 14) {
        val x = sk.rx + (hash(i, 21) - 0.5f) * 110; val y = -8 - hash(i, 22) * 130
        val p = begin(); p.moveTo(x, y - 2.6f); p.lineTo(x + 1.6f, y); p.lineTo(x, y + 2.6f); p.lineTo(x - 1.6f, y); p.close()
        fill(p, rgba(WC.frost, 0.75f * a))
    }
    for (i in 0 until 12) {
        val ang = i * TAU / 12; val x = sk.rx + cos(ang) * 44; val y = -48 + sin(ang) * 11
        line(x, y - 3, x, y + 3, rgba(WC.frost, 0.55f * a), 1.4f)
    }
    val s = toW(sk, sk.SC); val fx = s.x - 17; val fy = s.y - 13
    for (i in 0 until 3) {
        val ang = i * PIf / 3 + PIf / 6
        line(fx - cos(ang) * 5.5f, fy - sin(ang) * 5.5f, fx + cos(ang) * 5.5f, fy + sin(ang) * 5.5f, rgba(WC.frost, 0.95f * a), 1.3f)
    }
}

private fun Gfx.floatText(x: Float, y: Float, s: String, col: Int, a: Float, size: Float = 13f) {
    if (a <= 0.01f) return
    save(); alpha *= a
    text(s, x, y, size, col, WrenFonts.heading, 700, outline = WC.night, outlineWidth = 3f)
    restore()
}

// ---- clips: health ------------------------------------------------------------------------

val CAM = Cam(190f, 0.42f, 0.82f)
val CAM_CAST = Cam(218f, 0.36f, 0.82f)
private fun blinkAt(p: Pose, t: Float, at: Float, len: Float = 220f) { p["blink"] = max(p["blink"], bump(t, at, len)) }

val CAST_IDS = listOf("plain", "bright", "brilliant", "radiant", "stellar", "supernova")
val AILS = listOf("scorched", "dazed", "muted", "barbs", "still", "venom", "wound", "hexed", "stasis", "stunned", "petrified")
val IDLES = listOf("composed", "strained", "fading")

/** Phase timings of each tier's cast: gather, charge, release, impact (ms). */
val CAST_PHASES: List<FloatArray> = listOf(
    floatArrayOf(300f, 240f, 380f, 450f),
    floatArrayOf(400f, 700f, 420f, 550f),
    floatArrayOf(500f, 1000f, 220f, 650f),
    floatArrayOf(500f, 1200f, 900f, 700f),
    floatArrayOf(500f, 1100f, 1000f, 900f),
    floatArrayOf(700f, 3200f, 2000f, 2800f),
)

/**
 * Each choreography's phase lengths in ms. [CAST_PHASES] retains the original time base for pose keys.
 */
private val FORM_PHASES: Map<String, FloatArray> = mapOf(
    "line" to floatArrayOf(300f, 240f, 380f, 450f), "scoop" to floatArrayOf(300f, 280f, 420f, 450f), "bat" to floatArrayOf(300f, 280f, 360f, 450f),
    "orbit" to floatArrayOf(400f, 700f, 420f, 550f), "arc" to floatArrayOf(400f, 520f, 560f, 550f), "ribbon" to floatArrayOf(400f, 580f, 340f, 550f),
    "constellation" to floatArrayOf(500f, 1000f, 220f, 650f), "drill" to floatArrayOf(450f, 1000f, 260f, 650f), "wing" to floatArrayOf(450f, 950f, 240f, 700f),
    "halo" to floatArrayOf(500f, 1200f, 900f, 700f), "forge" to floatArrayOf(450f, 1780f, 70f, 850f), "cut" to floatArrayOf(450f, 800f, 600f, 650f),
    "twin" to floatArrayOf(500f, 1100f, 1000f, 900f), "meteor" to floatArrayOf(500f, 800f, 930f, 900f), "quick" to floatArrayOf(450f, 1100f, 140f, 1500f),
    "sun" to floatArrayOf(700f, 3200f, 2000f, 2800f), "name" to floatArrayOf(600f, 3800f, 1800f, 2400f), "galaxy" to floatArrayOf(600f, 2400f, 2600f, 2400f),
).mapValues { (_, phases) ->
    // Hold the formation a little longer. The pose keys, damage and fusions use this same clock.
    phases.apply { this[1] += 200f }
}

/** The phases of choreography [form] at tier [tier]. */
fun castPhases(tier: Int, form: String): FloatArray = FORM_PHASES[form] ?: CAST_PHASES[tier.coerceIn(0, 5)]

/** The clip that plays choreography [form] at tier [tier]: the tier's own id for its first choreography. */
fun castId(tier: Int, form: String): String { val k = tier.coerceIn(0, 5); return if (form == FORMS[k][0]) CAST_IDS[k] else CAST_IDS[k] + "." + form }

/**
 * When choreography [form]'s main hit lands, in ms from the start of the cast: where the battle shows the damage. Most
 * land as the release ends; Quickdraw's cut lands a beat after Wren has passed the foe, Galaxy's blast after the hole
 * has collapsed, a constellation's beam as soon as it fires, and Name the sky's beam on its last pulse.
 */
fun castImpact(tier: Int, form: String): Float {
    val p = castPhases(tier, form); val rs = p[0] + p[1]; val re = rs + p[2]
    return when (form) {
        "quick" -> re + 450
        "galaxy" -> re + 800
        "constellation" -> rs + 30
        "name" -> rs + p[2] * 0.74f
        else -> re
    }
}

/** The choreography rolled for each recent strike, by its id, and the last one each tier played. */
private val rolled = LinkedHashMap<Long, String>()
private val lastForm = HashMap<Int, String>()

/**
 * Rolls the choreography for a new strike: any of its tier's three, though the one the tier played last is half as likely
 * as each of the others. Strike ids start over with every battle, so each strike must be rolled as it starts; from then on
 * [pickForm] gives the same answer to everything that times or draws it.
 */
fun rollForm(tier: Int, id: Long, random: kotlin.random.Random = kotlin.random.Random): String {
    val k = tier.coerceIn(0, 5)
    val pool = FORMS[k].flatMap { f -> if (f == lastForm[k]) listOf(f) else listOf(f, f) }
    val form = pool[random.nextInt(pool.size)]
    lastForm[k] = form
    rolled.remove(id); rolled[id] = form
    if (rolled.size > 32) rolled.remove(rolled.keys.first())
    return form
}

/**
 * The choreography a cast plays: the one [rollForm] picked for the strike [id], so it stays put for the whole strike (and
 * the view model times the turn by the same one). The animation tester can fix it with [FORM_OVERRIDE]; a strike that was
 * never rolled gets one from its id.
 */
fun pickForm(tier: Int, id: Long): String {
    val k = tier.coerceIn(0, 5)
    FORM_OVERRIDE[k]?.let { return it }
    rolled[id]?.takeIf { it in FORMS[k] }?.let { return it }
    val h = (id * -7046029254386353131L) ushr 33
    return FORMS[k][(h % FORMS[k].size).toInt()]
}

/** Maps [t] on a clip timed to phases [from] onto the same moment of phases [to]: each phase stretches to fit. */
private fun warp(t: Float, from: FloatArray, to: FloatArray): Float {
    var a = 0f; var b = 0f
    for (j in from.indices) {
        if (t < a + from[j]) return b + (t - a) / from[j] * to[j]
        a += from[j]; b += to[j]
    }
    return b + (t - a)
}

/**
 * A tier's cast, once for each of its choreographies: Wren's keyframes are timed to the tier's phases, and each
 * alternate stretches them to its own.
 */
private fun castClip(kTier: Int, keys: List<Triple<Float, Map<String, Any>, String>>, extra: Def.() -> Unit = {}) {
    FORMS[kTier].forEach { form ->
        val shape = CastShape(kTier, form, castPhases(kTier, form))
        val tI = castImpact(kTier, form)
        val warped = keys.map { (t, over, e) -> Triple(warp(t, CAST_PHASES[kTier], shape.ph), over, e) }
        clip(castId(kTier, form)) {
            cam = CAM_CAST; dur = shape.tEnd + 600; this.keys = warped; cast = shape
            fxGround = { g, env, t, l -> g.letters(env, shape, t, "ground", l.word, l.stars) }
            fxBack = { g, env, t, l -> g.letters(env, shape, t, "back", l.word, l.stars) }
            fxFront = { g, env, t, l -> g.letters(env, shape, t, "front", l.word, l.stars) }
            // A choreography may move Wren herself (Quickdraw dashes her past the foe).
            mod = { p, t, _ -> formPose(form, shape, p, t) }
            if (kTier > 0) callout = { t ->
                if (t >= tI && t < tI + 820) Callout(TIERS[kTier].name + "!", TIERS[kTier].color, 1 - ramp(t, tI + 520, tI + 820), 0.6f + 0.4f * Ease.b(ramp(t, tI, tI + 220))) else null
            }
            extra()
        }
    }
}

private fun plus(a: Map<String, Any>, vararg kv: Pair<String, Any>) = a + m(*kv)
private val TAUd = TAU

/** Wren's side of the boss intros and killing blows. */
private fun buildCutIns() {
    clip("cutFocus") { cam = CAM; dur = 1000f; base = m("eyes" to "focus", "mouth" to "flat", "look" to 0.4, "bob" to 0); keys = listOf(k(0), k(1000)) }
    clip("yawn") {
        cam = CAM; dur = 1500f; base = m("look" to 0.2, "mouth" to "rest")
        keys = listOf(k(0), k(220, "eyes" to "closed", "mouth" to "yawn", "head" to -0.12, "y" to -2, "bx" to -26, "by" to -50), k(850), k(1050, "head" to 0.05, "y" to 0, "mouth" to "flat"), k(1500))
    }
    clip("squint") { cam = CAM; dur = 1500f; base = m("mouth" to "flat"); keys = listOf(k(0), k(250, "eyes" to "squint", "lean" to 0.12, "look" to 0.5, "head" to 0.05), k(1500)) }
    clip("squintDown") { cam = CAM; dur = 1500f; base = m("mouth" to "flat"); keys = listOf(k(0), k(250, "eyes" to "squint", "lean" to 0.18, "look" to 0.4, "head" to 0.32), k(1500)) }
    clip("oneEye") { cam = CAM; dur = 1500f; base = m("eyes" to "closed", "mouth" to "flat", "head" to 0.1); keys = listOf(k(0), k(260), k(320, "eyes" to "one", "head" to 0.04, e = "o"), k(1500)) }
    clip("asleep") {
        cam = CAM; dur = 2600f; base = m("eyes" to "closed", "mouth" to "soft", "head" to 0.16)
        keys = listOf(k(0), k(1300, "head" to 0.22), k(2600, "head" to 0.16))
        fxFront = { g, _, t, _ -> for (i in 0 until 3) { val u = mod(t / 1500f + i / 3f, 1f); g.text("z", -27f - 10 * u, -94f - 22 * u, 7f + 5 * u, rgba(WC.goldPale, 1 - u), WrenFonts.heading, 700) } }
    }
    clip("wave") {
        cam = CAM; dur = 1500f; base = m("eyes" to "calm", "mouth" to "smile", "blush" to 0.5, "bx" to -36, "by" to -78)
        keys = listOf(k(0), k(1500))
        proc = { p, t, _ -> p["bx"] = -36f + 5 * sin(t * 0.02f); p["by"] = -78f - 2 * abs(sin(t * 0.02f)) }
    }
    clip("counting") {
        cam = CAM; dur = 1500f; base = m("eyes" to "open", "mouth" to "chant", "look" to 0.5, "bx" to -36, "by" to -74)
        keys = listOf(k(0), k(1500))
        fxBack = { g, env, t, _ ->
            val h = toW(env.sk, env.sk.Hb)
            for (i in 0 until min(3, 1 + (t / 260).toInt())) { val a = -0.45f + 0.45f * i; g.line(h.x, h.y, h.x + sin(a) * 11, h.y - cos(a) * 11, WC.skin, 3f) }
        }
    }
    // A biscuit at her mouth, or [away] into the satchel, or held in [close] where nobody else can reach it.
    fun biscuit(id: String, away: Boolean = false, close: Boolean = false) = clip(id) {
        cam = CAM; dur = 1500f; base = m("mouth" to if (close) "flat" else "smile", "look" to if (close) 0.6 else 0.2, "eyes" to if (close) "focus" else "calm")
        keys = listOf(k(0), k(1500))
        fxFront = { g, env, t, _ ->
            val u = Ease.s(ramp(t, 200f, 620f))
            val at = if (away) V(lerp(-3f, -22f, u), lerp(-58f, -44f, u)) else if (close) V(lerp(-6f, 2f, u), lerp(-40f, -52f, u)) else V(-2f, -59f)
            val b = toW(env.sk, at); val s = toW(env.sk, env.sk.Sb)
            val p = g.begin(); p.moveTo(s.x, s.y); p.quadTo(s.x - 7, s.y + 9, b.x - 4, b.y + 4); g.stroke(p, WC.robe, 8f)
            val left = if (away) 1 - ramp(t, 560f, 660f) else 1f
            g.save(); g.alpha *= left
            g.fill(g.circle(b.x, b.y, 6.5f), 0xFFD9A05B.toInt()); g.stroke(g.circle(b.x, b.y, 6.5f), 0xFFB07A3C.toInt(), 1f)
            for (i in 0 until 4) g.fill(g.circle(b.x + (hash(i, 41) - 0.5f) * 8, b.y + (hash(i, 42) - 0.5f) * 8, 0.9f), 0xFF6B4423.toInt())
            g.restore()
            g.fill(g.circle(b.x - 4, b.y + 4, 4.6f), WC.skin)
        }
    }
    biscuit("biscuit"); biscuit("biscuitAway", away = true); biscuit("biscuitClose", close = true)
}

/** Plays [c] once from [start] on the caller's clock, holding its first and last poses. */
fun onceSource(c: Clip, start: Float) = object : Source {
    override val cam: Cam? = c.cam
    override fun frame(tA: Float): Frame { val t = clamp(tA - start, 0f, c.end); return Frame(evalClip(c, t, tA), listOf(Layer(c, t))) }
}

private fun buildClips() {
    buildCutIns()
    clip("composed") {
        cam = CAM; dur = 5200f; keys = listOf(k(0), k(5200))
        proc = { p, t, _ -> blinkAt(p, t, 1700f); blinkAt(p, t, 4300f); p["look"] += 0.05f * sin(t / 5200 * TAU) }
    }
    clip("strained") {
        cam = CAM; dur = 3300f
        base = m("lean" to 0.08, "head" to 0.1, "kneel" to 0.12, "hx" to 26, "hy" to -32, "sa" to 0, "sg" to 0.3, "eyes" to "focus", "mouth" to "o", "sweat" to 0.85, "blush" to 0.15, "glow" to 0.62, "motes" to 0.5, "bob" to 0.4, "pant" to 1)
        keys = listOf(k(0), k(3300))
        proc = { p, t, _ -> blinkAt(p, t, 2100f, 260f); p["glow"] *= 0.85f + 0.15f * sin(t * 0.004f); p.mouth = if (mod(t, 1100f) < 550) "o" else "flat" }
    }
    // After a win: easy and pleased whatever her health, so she never looks worn out over the spoils.
    clip("content") {
        cam = CAM; dur = 4600f
        base = m("look" to 0.1, "head" to -0.03, "mouth" to "soft", "blush" to 0.45, "glow" to 1.1)
        keys = listOf(k(0), k(4600))
        proc = { p, t, _ -> blinkAt(p, t, 1500f); blinkAt(p, t, 3900f); p["look"] += 0.06f * sin(t / 4600 * TAU) }
    }
    clip("fading") {
        cam = CAM; dur = 3300f
        base = m("kneel" to 0.62, "lean" to 0.12, "head" to 0.3, "hx" to 26, "hy" to -26, "sa" to 0.05, "sg" to 0.26, "bx" to -15, "by" to -16, "eyes" to "closed", "mouth" to "o", "sweat" to 0.6, "blush" to 0.08, "glow" to 0.3, "motes" to 0.25, "bob" to 0.2, "pant" to 1.3)
        keys = listOf(k(0), k(1300, "eyes" to "closed"), k(1350, "eyes" to "focus", "head" to 0.18), k(2300, "eyes" to "focus", "head" to 0.18), k(2600, "eyes" to "closed", "head" to 0.3), k(3300))
        proc = { p, t, _ -> p["glow"] *= 0.55f + 0.45f * abs(sin(t * 0.0063f) * sin(t * 0.0021f + 1)) }
    }

    // ---- casts ----
    castClip(0, listOf(
        k(0),
        k(300, plus(charge(0), "sa" to -0.14, "lean" to -0.04)),
        k(540, "sq" to 0.97),
        k(610, "sa" to 0.55, "hx" to 31, "lean" to 0.04, "sq" to 1.02, e = "o"),
        k(900, RECOVER),
        k(1970),
    )) { proc = { p, t, _ -> blinkAt(p, t, 1180f, 300f) } }
    castClip(1, listOf(
        k(0),
        k(400, charge(1)),
        k(760, "lean" to -0.07, "look" to -0.25, "toe" to 0.55, "turn" to -0.06, "flare" to 0.25),
        k(1100, "lean" to 0.06, "look" to 0.45, "toe" to 0.2, "turn" to 0.04),
        k(1250, "x" to 5, "lean" to 0.12, "hx" to 33, "hy" to -44, "sa" to 1.0, "sg" to 0.3, "bx" to -34, "by" to -48, "toe" to 0, "flare" to 0.3, "eyes" to "calm", "turn" to 0, e = "o"),
        k(1520),
        k(2000, RECOVER),
        k(2670),
    ))
    castClip(2, listOf(
        k(0),
        k(500, plus(charge(2), "hx" to 16, "hy" to -52, "sa" to 0, "sg" to 0.3, "bh" to 1, "bsg" to 0.36, "toe" to 0.7, "eyes" to "closed")),
        k(1100, "turn" to 1, "flare" to 0.2, e = "io"),
        k(1300, "turn" to 1, "hx" to 17, "hy" to -72, "sg" to 0.22, "bh" to 0, "bx" to -33, "by" to -64, "lift" to 0.9),
        k(1500),
        k(1610, "x" to 6, "lean" to 0.14, "hx" to 33, "hy" to -46, "sa" to 1.15, "sg" to 0.3, "bx" to -32, "by" to -44, "toe" to 0, "eyes" to "open", "lift" to 0.3, e = "o"),
        k(1720),
        k(2300, plus(RECOVER, "turn" to 1)),
        k(2970, "turn" to 1),
    ))
    castClip(3, listOf(
        k(0),
        k(500, plus(charge(3), "x" to -4, "hx" to 24, "hy" to -50, "sa" to PIf / 2, "sg" to 0.5, "bx" to -32, "by" to -62, "eyes" to "closed")),
        k(1050, "sa" to PIf / 2 + TAUd, e = "l"),
        k(1500, "turn" to 1, "hx" to 17, "hy" to -72, "sa" to TAUd + 0.05f, "sg" to 0.22, "toe" to 0.8, "lift" to 0.9, "x" to 0, e = "io"),
        k(1700, "eyes" to "focus"),
        k(1860, "x" to 8, "kneel" to 0.5, "lean" to 0.22, "hx" to 34, "hy" to -30, "sa" to TAUd + 2.0f, "sg" to 0.32, "bx" to -34, "by" to -52, "toe" to 0, "flare" to 0.55, "lift" to 0.3, "eyes" to "calm", e = "o"),
        k(2600),
        k(2900, "kneel" to 0.12, "lean" to 0.05, "head" to -0.04, "hx" to 31, "hy" to -42, "sg" to 0.32, "flare" to 0.2, "mouth" to "soft", e = "o"),
        k(3200, plus(RECOVER, "sa" to TAUd + 0.085f, "turn" to 1, "mouth" to "soft")),
        k(3900, "turn" to 1),
    ))
    castClip(4, listOf(
        k(0),
        k(500, plus(charge(4), "kneel" to 0.35, "sq" to 0.94, "hx" to 20, "hy" to -40, "sa" to 0.05, "sg" to 0.4, "eyes" to "closed")),
        k(620, "kneel" to 0, "sq" to 1.08, "y" to -6, e = "o"),
        k(1000, "y" to -30, "turn" to 1.2, "sq" to 1, "hx" to 24, "hy" to -50, "sa" to PIf / 2 + TAUd, "sg" to 0.5, "lift" to 1, "bx" to -32, "by" to -66, e = "o"),
        k(1250, "y" to 0, "turn" to 2, "sq" to 0.92, "toe" to 1, "sa" to PIf / 2 + 2 * TAUd, e = "i"),
        k(1380, "sq" to 1, e = "o"),
        k(1600, "hx" to 17, "hy" to -72, "sa" to 2 * TAUd + 0.04f, "sg" to 0.22, "eyes" to "closed", "lift" to 0.8),
        k(1760, "x" to 8, "lean" to 0.16, "toe" to 0, "hx" to 34, "hy" to -44, "sa" to 2 * TAUd + 1.2f, "sg" to 0.3, "bx" to -34, "by" to -46, "eyes" to "open", "flare" to 0.4, "lift" to 0.4, e = "o"),
        k(2600),
        k(2900, "head" to -0.05, "lean" to 0.06, "eyes" to "calm", "mouth" to "soft", "flare" to 0.2),
        k(3450, plus(RECOVER, "sa" to 2 * TAUd + 0.085f, "turn" to 2, "mouth" to "soft")),
        k(4100, "turn" to 2),
    ))
    castClip(5, listOf(
        k(0),
        k(700, plus(charge(5, 0.6f), "hx" to 26, "hy" to -34, "sa" to 0.085, "sg" to 0.32, "head" to 0.18, "eyes" to "closed", "mouth" to "chant", "lift" to 0.3, "toe" to 0, "look" to 0)),
        k(1300, "hx" to 17, "hy" to -73, "sa" to 0.02, "sg" to 0.24, "head" to -0.04, "toe" to 0.8, "bx" to -33, "by" to -64, "turn" to 0.5, "lift" to 0.8, "charge" to 0.75, e = "io"),
        k(1900, "turn" to 1, "hx" to 31, "hy" to -50, "sa" to 1.9, "sg" to 0.4, "bx" to -34, "by" to -42, "look" to 0.3, e = "io"),
        k(2250, "x" to -6, "kneel" to 0.25, "sa" to -1.0, "hx" to 16, "hy" to -46, "sg" to 0.5, "look" to -0.45, "bx" to -36, "by" to -54, "flare" to 0.35, "turn" to 1, e = "io"),
        k(2600, "x" to 6, "kneel" to 0, "sa" to 2.0, "hx" to 32, "hy" to -44, "sg" to 0.45, "look" to 0.5, "bx" to -30, "by" to -66, e = "io"),
        k(3300, "x" to 0, "turn" to 2, "y" to -10, "hx" to 17, "hy" to -73, "sa" to 0.02, "sg" to 0.24, "toe" to 1, "lift" to 1, "look" to 0, "bx" to -33, "by" to -64, "charge" to 0.9, e = "io"),
        k(3900, "y" to -14, "eyes" to "glow", "mouth" to "flat", "charge" to 1),
        k(4150, "x" to 4, "hx" to 34, "hy" to -50, "sa" to 1.25, "sg" to 0.3, "lean" to 0.1, "bx" to -34, "by" to -46, e = "o"),
        k(5000, "y" to 0, "toe" to 0.4, e = "io"),
        k(5900),
        k(6050, "kneel" to 0.06, "lean" to -0.02, "head" to -0.06, "hx" to 29, "hy" to -36, "sa" to 0.1, "sg" to 0.32, "bx" to -19, "by" to -34, "eyes" to "calm", "mouth" to "soft", "blush" to 0.45, "toe" to 0, "lift" to 0.25, "charge" to 0, "tint" to 0, "flare" to 0.25, "x" to 0, e = "o"),
        k(7600, "head" to -0.03, "flare" to 0.1),
        k(8300, plus(RECOVER, "turn" to 2, "blush" to 0.3)),
        k(9300, "turn" to 2),
    )) { cam = Cam(250f, 0.4f, 0.84f) }

    // ---- reactions ----
    clip("flinch") {
        cam = CAM; dur = 1500f
        keys = listOf(k(0), k(80, "x" to -3, "sq" to 0.95, "lean" to -0.05, "eyes" to "wince", "mouth" to "wince", e = "o"), k(260, "sq" to 1, "eyes" to "calm", "mouth" to "rest"), k(520, "x" to 0, "lean" to 0), k(1500))
        flash = { t -> if (t < 60) 0f else clamp(1 - (t - 60) / 240, 0f, 1f) * 0.7f }
        fxFront = { g, env, t, _ -> g.impactMarks(env.sk.rx + 24, -64f, ramp(t, 60f, 360f), WC.white, false) }
    }
    clip("stagger") {
        cam = CAM; dur = 2100f
        keys = listOf(k(0),
            k(90, "x" to -12, "lean" to -0.2, "sq" to 0.92, "eyes" to "wince", "mouth" to "wince", "sa" to -0.25, "hx" to 24, "hy" to -38, "bx" to -30, "by" to -44, "flare" to 0.35, e = "o"),
            k(420, "x" to -14, "lean" to 0.08, "sq" to 1, "kneel" to 0.3, "sa" to 0.05, "hx" to 22, "hy" to -30, "sg" to 0.3, "eyes" to "focus", "mouth" to "flat", "flare" to 0.1),
            k(1000), k(1450, RECOVER), k(2100))
        flash = { t -> if (t < 70) 0f else clamp(1 - (t - 70) / 300, 0f, 1f) }
        shake = { t -> if (t > 70 && t < 330) 3 * (1 - (t - 70) / 260) else 0f }
        fxFront = { g, env, t, _ ->
            g.impactMarks(env.sk.rx + 26, -62f, ramp(t, 70f, 420f), WC.white, true)
            g.dust(env.sk.rx + 10, 4f, ramp(t, 100f, 600f), 1, 1f); g.dust(env.sk.rx - 18, 4f, ramp(t, 140f, 640f), -1, 0.8f)
        }
    }
    clip("moonshawl") {
        cam = CAM; dur = 2700f
        keys = listOf(k(0), k(350, "bx" to -31, "by" to -62, "eyes" to "closed", "head" to -0.05), k(1000), k(1400, "bx" to -19, "by" to -33, "eyes" to "calm", "head" to 0), k(2700))
        fxBack = { g, env, t, _ ->
            val u = Ease.o(ramp(t, 300f, 1050f)); val a = ramp(t, 300f, 700f) * (1 - ramp(t, 2200f, 2700f))
            g.crescent(env.sk.rx - 6, -36 - 74 * u, 22f, WC.moon, a)
        }
        fxFront = { g, env, t, l ->
            g.wardBubble(env.sk, ramp(t, 800f, 1200f) * (1 - ramp(t, 2200f, 2700f)), env.tA)
            g.burst(env.sk.rx - 26, -62f, ramp(t, 350f, 900f), 6, 18f, WC.moon, 4)
            g.floatText(env.sk.rx + 30, -96 - 12 * ramp(t, 1000f, 1800f), l.word.ifEmpty { "Ward" }, WC.moon, bump(t, 1000f, 900f), 12f)
        }
    }
    clip("dewfall") {
        cam = CAM; dur = 2700f
        keys = listOf(k(0), k(300, "look" to 0.6, "eyes" to "open", "head" to -0.06), k(900, "eyes" to "closed", "mouth" to "soft", "head" to -0.12, "look" to 0.2), k(1500), k(1900, "head" to 0, "eyes" to "calm", "mouth" to "rest", "look" to 0.15), k(2700))
        fxBack = { g, env, t, _ -> g.glow(env.sk.rx, -56f, 60f, WC.mint, 0.35f * bump(t, 850f, 900f)) }
        fxFront = { g, env, t, l ->
            val u = ramp(t, 250f, 900f); val sk = env.sk
            if (u > 0 && u < 1) {
                val a = V(env.edgeX - 10, -80f); val b = V(sk.rx + 2, -96f); val c = V(lerp(a.x, b.x, 0.5f), -170f)
                val q = (1 - u) * (1 - u); val w = 2 * (1 - u) * u; val e = u * u
                val x = q * a.x + w * c.x + e * b.x; val y = q * a.y + w * c.y + e * b.y
                g.glow(x, y, 12f, WC.mint, 0.6f)
                val d = g.begin(); d.moveTo(x, y - 5); d.quadTo(x + 3.6f, y, x, y + 2.6f); d.quadTo(x - 3.6f, y, x, y - 5); g.fill(d, WC.mint)
            }
            g.groundRing(sk.rx, -96f, ramp(t, 900f, 1400f), 26f, WC.mint, 1f)
            for (i in 0 until 10) {
                val v = ramp(t, 900f + i * 40, 1700f + i * 40)
                if (v > 0 && v < 1) g.sparkle(sk.rx + (hash(i, 8) - 0.5f) * 70, -100 + v * 90, 2.2f, WC.mint, 1 - v, v * 3)
            }
            if (l.word.isNotEmpty()) g.floatText(sk.rx + 26, -100 - 14 * ramp(t, 950f, 1800f), l.word, WC.mint, bump(t, 950f, 900f), 14f)
        }
    }

    // ---- ailments (each also works as an overlay on any other animation) ----
    val scorched = clip("scorched") {
        cam = CAM; dur = 3600f
        keys = listOf(k(0), k(1900), k(2200, "kneel" to 0.3, "lean" to 0.1, "head" to 0.25, "look" to -0.5, "bx" to -26, "by" to -14), k(2550, "bx" to -34, "by" to -12), k(2900, "kneel" to 0, "lean" to 0, "head" to 0, "look" to 0.15, "bx" to -19, "by" to -33), k(3600))
        proc = { p, t, _ -> blinkAt(p, t, 900f, 260f) }
        fxFront = { g, env, t, _ ->
            g.scorchFx(env.sk, env.tA, 1 - 0.65f * bump(t, 2300f, 900f))
            val fl = 1 - ramp(t, 0f, 350f)
            if (fl > 0 && fl < 1) g.glow(env.sk.rx, -4f, 50f, WC.ember, 0.5f * fl)
        }
    }
    scorched.overlay = clip("scorched.o") { fxFront = { g, env, _, _ -> g.scorchFx(env.sk, env.tA, 1f) } }
    val dazedMod: (Pose, Float, Float) -> Unit = { p, t, _ ->
        val s = sin(t / 3200 * TAU)
        p["lean"] += 0.07f * s; p["x"] += 2.5f * s; p["head"] += 0.1f * sin(t / 1600 * TAU + 1); p["sa"] += 0.05f * sin(t / 3200 * TAU + 0.6f)
        p.eyes = "daze"
    }
    val dazed = clip("dazed") { cam = CAM; dur = 3200f; keys = listOf(k(0), k(3200)); mod = dazedMod; fxFront = { g, env, _, _ -> g.dazeStars(env.sk, env.tA) } }
    dazed.overlay = clip("dazed.o") { fxFront = { g, env, _, _ -> g.dazeStars(env.sk, env.tA) } }
    val muted = clip("muted") {
        cam = CAM; dur = 3600f
        keys = listOf(k(0), k(1200), k(1500, "head" to 0.22, "look" to -0.7), k(2300), k(2600, "head" to 0, "look" to 0.15), k(3600))
        proc = { p, t, _ -> blinkAt(p, t, 3000f, 240f) }
        fxFront = { g, env, _, _ -> g.sealFx(env.sk, env.tA, 1f) }
    }
    muted.overlay = clip("muted.o") { fxFront = { g, env, _, _ -> g.sealFx(env.sk, env.tA, 1f) } }
    val barbs = clip("barbs") {
        cam = CAM; dur = 2700f
        keys = listOf(k(0), k(800), k(950, "sa" to -0.12, "hy" to -36), k(1050, "sa" to 0.45, "hx" to 31, e = "o"), k(1130, "eyes" to "wince", "mouth" to "wince"), k(1400, "eyes" to "calm", "mouth" to "rest", "sa" to 0.085, "hx" to 28, "hy" to -34), k(2700))
        fxBack = { g, env, t, _ -> g.thornFx(env.sk, bump(t, 1050f, 400f)) }
        fxFront = { g, env, t, _ ->
            val h = toW(env.sk, env.sk.Hf)
            g.glow(h.x, h.y, 14f, WC.rose, 0.7f * bump(t, 1050f, 350f))
            g.burst(h.x, h.y, ramp(t, 1060f, 1500f), 4, 12f, WC.rose, 2)
        }
    }
    clip("prick") {
        cam = CAM; dur = 700f
        keys = listOf(k(0), k(80, "eyes" to "wince", "mouth" to "wince", "sa" to 0.2, "x" to -2, e = "o"), k(380, "eyes" to "calm", "mouth" to "rest", "sa" to 0.085, "x" to 0), k(700))
        fxBack = { g, env, t, _ -> g.thornFx(env.sk, bump(t, 60f, 400f)) }
        fxFront = { g, env, t, _ ->
            val h = toW(env.sk, env.sk.Hf)
            g.glow(h.x, h.y, 14f, WC.rose, 0.8f * bump(t, 40f, 360f))
            g.burst(h.x, h.y, ramp(t, 50f, 500f), 4, 12f, WC.rose, 2)
        }
    }
    barbs.overlay = clip("barbs.o") { fxBack = { g, env, _, _ -> g.thornFx(env.sk, 0.25f + 0.25f * sin(env.tA * 0.004f)) } }
    val stillMod: (Pose, Float, Float) -> Unit = { p, _, _ -> p["still"] = 1f; p["glow"] *= 0.55f; p["bob"] *= 0.2f; p["pant"] *= 0.2f }
    val still = clip("still") { cam = CAM; dur = 3600f; keys = listOf(k(0), k(3600)); mod = stillMod; fxFront = { g, env, _, _ -> g.stillFx(env.sk, 1f) } }
    still.overlay = clip("still.o") { fxFront = { g, env, _, _ -> g.stillFx(env.sk, 1f) } }
    fun ail(id: String, len: Float, sway: ((Pose, Float, Float) -> Unit)? = null, draw: (Gfx, Sk, Float) -> Unit) {
        val c = clip(id) { cam = CAM; dur = len; keys = listOf(k(0), k(len.toInt())); mod = sway; fxFront = { g, env, _, _ -> draw(g, env.sk, env.tA) } }
        c.overlay = clip("$id.o") { fxFront = { g, env, _, _ -> draw(g, env.sk, env.tA) } }
    }
    ail("venom", 3200f) { g, sk, tA -> g.venomFx(sk, tA) }
    ail("wound", 3000f, { p, t, _ -> p["lean"] += 0.035f * sin(t / 3000 * TAU) }) { g, sk, tA -> g.woundFx(sk, tA) }
    ail("hexed", 3400f) { g, sk, tA -> g.hexFx(sk, tA) }
    ail("stasis", 3600f) { g, sk, tA -> g.stasisFx(sk, tA) }
    ail("stunned", 2400f, { p, t, _ ->
        p["lean"] += 0.1f * sin(t / 2400 * TAU); p["head"] += 0.2f; p["kneel"] += 0.12f; p.eyes = "daze"
    }) { g, sk, tA -> g.stunFx(sk, tA) }
    ail("petrified", 3600f, { p, _, _ ->
        p["stone"] = 1f; p["still"] = 1f; p["glow"] = 0f; p["bob"] = 0f; p["pant"] = 0f; p["motes"] = 0f; p["blink"] = 0f
    }) { g, sk, tA -> g.stoneFx(sk, tA) }
    clip("wardGlow") {
        cam = CAM; dur = 3000f; keys = listOf(k(0), k(3000))
        fxBack = { g, env, _, _ -> g.crescent(env.sk.rx - 6, -110f, 13f, WC.moon, 0.5f) }
        fxFront = { g, env, _, _ -> g.wardBubble(env.sk, 0.6f, env.tA) }
    }

    // ---- battle beats ----
    clip("intro") {
        cam = Cam(190f, 0.56f, 0.82f); dur = 3500f
        keys = listOf(k(0, "x" to -104, "alpha" to 0, "walk" to 1, "hx" to 30, "hy" to -36, "sa" to 0.26, "sg" to 0.35), k(250, "alpha" to 1, e = "l"), k(1150, "x" to 0, e = "o"),
            k(1300, "walk" to 0, "hx" to 28, "hy" to -34, "sa" to 0.085, "sg" to 0.32), k(1550, "head" to 0.18, "eyes" to "closed"), k(1850, "head" to 0, "eyes" to "calm"), k(3100), k(3500))
        playEnd = 2000f
        fxFront = { g, env, t, l ->
            if (t < 1200) for (i in 0 until 4) { val t0 = i * 300f; val u = ramp(t, t0, t0 + 500); val s = env.skAt(l, t0); g.dust(s.rx - 6, 4f, u, -1, 0.7f) }
            val b = toW(env.sk, env.sk.SB)
            g.burst(b.x, b.y, ramp(t, 1300f, 1700f), 6, 14f, WC.gold, 6)
            g.groundRing(b.x, 4f, ramp(t, 1300f, 1800f), 30f, WC.gold, 0.9f)
        }
    }
    clip("walk") {
        cam = Cam(190f, 0.45f, 0.82f); dur = 2400f
        base = m("walk" to 1, "hx" to 30, "hy" to -36, "sa" to 0.26, "sg" to 0.35, "look" to 0.3)
        keys = listOf(k(0), k(2400))
        proc = { p, t, tA -> p["sa"] = 0.26f + 0.07f * sin(tA * 0.0105f); p["hy"] = -36 - 1.5f * abs(cos(tA * 0.0105f)); blinkAt(p, t, 1500f, 220f) }
    }
    // Walking on to the next fight: she walks in place while the strip pans past, then settles as the foe comes into view.
    clip("walkOn") {
        cam = Cam(190f, 0.45f, 0.82f); dur = 3200f
        keys = listOf(
            k(0, "walk" to 1, "hx" to 30, "hy" to -36, "sa" to 0.26, "sg" to 0.35, "look" to 0.3),
            k(2800, "walk" to 1, e = "l"),
            k(3040, plus(RECOVER, "walk" to 0, "look" to 0.2)),
            k(3200),
        )
        proc = { p, t, tA ->
            if (t < 2800) { p["sa"] = 0.26f + 0.07f * sin(tA * 0.0105f); p["hy"] = -36 - 1.5f * abs(cos(tA * 0.0105f)) }
            blinkAt(p, t, 900f, 220f)
        }
    }
    clip("victory") {
        cam = Cam(212f, 0.42f, 0.84f); dur = 3100f
        keys = listOf(k(0), k(250, "hx" to 24, "hy" to -50, "sg" to 0.5, "eyes" to "calm"), k(850, "sa" to 0.085f + TAUd, e = "io"),
            k(1100, "hx" to 17, "hy" to -73, "sg" to 0.26, "sa" to TAUd, "bx" to -31, "by" to -62, "toe" to 0.6, e = "o"), k(1300, "eyes" to "happy", "mouth" to "smile", "blush" to 0.55),
            k(1850, "eyes" to "happy"), k(1950, "eyes" to "calm", "mouth" to "smile", "head" to -0.05),
            k(2200), k(2600, plus(RECOVER, "sa" to 0.085f + TAUd, "mouth" to "soft", "blush" to 0.45, "head" to -0.03)), k(3100))
        fxFront = { g, env, t, _ ->
            val s = toW(env.sk, env.sk.SC)
            g.burst(s.x, s.y, ramp(t, 1100f, 1600f), 9, 26f, WC.gold, 3)
            for (i in 0 until 9) {
                val v = ramp(t, 1100f + i * 90, 2300f + i * 90)
                if (v > 0 && v < 1) g.sparkle(env.sk.rx + (hash(i, 12) - 0.5f) * 80, -10 - v * 110, 2.2f, WC.goldPale, 1 - v, v * 4)
            }
        }
    }
    clip("defeat") {
        cam = Cam(215f, 0.3f, 0.82f); dur = 3700f; playEnd = 2900f; holdEnd = true
        keys = listOf(k(0), k(250, "x" to -4, "lean" to -0.08, "eyes" to "wince", "mouth" to "wince", "pv" to 1, "sbx" to 25, "sby" to 0, "sa" to 0.12, e = "o"),
            k(700, "kneel" to 0.8, "lean" to 0.12, "head" to 0.4, "eyes" to "closed", "mouth" to "flat", "hold" to 0, "fx" to 16, "fy" to -14, "bx" to -16, "by" to -12, "sa" to 0.6, "glow" to 0.8),
            k(1050, "sa" to 1.52, "glow" to 0.5, e = "i"), k(1170, "sa" to 1.4, e = "o"), k(1290, "sa" to 1.52, e = "i"),
            k(1800, "glow" to 0, "motes" to 0), k(2900), k(3300), k(3700))
        fxFront = { g, env, t, _ ->
            val s = toW(env.sk, env.sk.SC)
            for (i in 0 until 5) { val v = ramp(t, 1050f + i * 120, 1900f + i * 120); if (v > 0 && v < 1) g.sparkle(s.x + (hash(i, 31) - 0.5f) * 30, s.y - 10 + v * 16, 1.8f, WC.goldPale, 1 - v, 0f) }
            g.dust(s.x - 20, 4f, ramp(t, 1050f, 1500f), 1, 0.8f)
        }
    }
    clip("flee") {
        cam = Cam(190f, 0.68f, 0.82f); dur = 2900f; playEnd = 1450f; holdEnd = true
        keys = listOf(k(0), k(150, "y" to -7, "eyes" to "wide", "mouth" to "o", "turn" to 0.2, e = "o"),
            k(320, "y" to 0, "turn" to 0.5, "run" to 1, "lean" to -0.14, "hx" to 22, "hy" to -40, "sa" to -0.5, "bx" to -20, "by" to -40),
            k(1300, "x" to -200, e = "i"), k(1420, "alpha" to 0, e = "l"), k(1450))
        fxBack = { g, env, t, l ->
            if (t in 320f..1420f) for (i in 0 until 5) { val t0 = 320f + i * 180; val u = ramp(t, t0, t0 + 420); val s = env.skAt(l, t0); g.dust(s.rx + 8, 4f, u, 1, 1f) }
        }
    }
}

// ---- scenes -------------------------------------------------------------------------------

/** What a drawing pass can reach: the figure's history, the clock, and where the foe stands. */
class Env(val hist: List<Sk>, val sk: Sk, val tA: Float, val S: Float, val src: Source, val edgeX: Float, val fx: StageFx = StageFx()) {
    fun skAt(l: Layer, t: Float): Sk { val ta = tA - (l.t - t); return solve(src.frame(ta).pose, ta) }
}

/** What the scene asks of the world around Wren this frame; [stage] is what her casts do to the stage and the foe. */
class SceneFx(val shake: Float, val flash: Float, val screen: Float, val callouts: List<Callout>, val sk: Sk, val stage: StageFx)

object WrenRig {
    init { buildClips() }

    fun ensure() = Unit

    /**
     * Draws Wren with her feet at ([ox], [oy]) at [scale] pixels a unit, the foe's near edge [edgeX] units to her right.
     * Shake, screen flash and call-outs are returned for the caller to apply to the whole scene.
     */
    /** The staff skin Wren carries everywhere; set from the save. */
    var skin: StaffSkin = StaffSkin.WILLOW

    fun draw(g: Gfx, ox: Float, oy: Float, scale: Float, src: Source, tA: Float, edgeX: Float, headOnly: Boolean = false, shadow: Boolean = true, skin: StaffSkin? = null): SceneFx {
        lastEdgeX = edgeX; stageHead = oy / scale
        val fr = src.frame(tA)
        val hist = ArrayList<Sk>(HN + 1)
        hist += solve(fr.pose, tA)
        for (k in 1..HN) { val t = tA - k * DT; hist += solve(src.frame(t).pose, t) }
        motion(hist)
        val sk = hist[0]
        var shake = 0f; var flash = 0f; var screen = 0f
        val callouts = ArrayList<Callout>()
        fr.layers.forEach { l ->
            val c = l.clip
            c.shake?.let { shake = max(shake, it(l.t)) }
            c.flash?.let { flash = max(flash, it(l.t)) }
            c.screen?.let { screen = max(screen, it(l.t)) }
            c.callout?.invoke(l.t)?.let { callouts += it }
        }
        drawingSkin = skin ?: this.skin
        g.save(); g.translate(ox, oy); g.scale(scale, scale)
        val env = Env(hist, sk, tA, scale, src, edgeX, StageFx())
        if (!headOnly) {
            if (shadow) g.shadow(sk)
            g.chargeBack(env)
            fr.layers.forEach { l -> l.clip.fxBack?.invoke(g, env, l.t, l) }
        }
        val a = sk.p["alpha"]
        if (a < 0.995f || flash > 0.005f) g.layer(a, flash) { g.drawFigure(hist, headOnly) } else g.drawFigure(hist, headOnly)
        if (!headOnly) {
            if (fr.layers.none { it.clip.cast?.hidesTrail(it.t) == true }) g.starTrail(env)
            fr.layers.forEach { l -> l.clip.fxFront?.invoke(g, env, l.t, l) }
            // Each hit marks the foe, and the foe reels from the latest.
            val fx = env.fx
            if (fx.nHits > 0) {
                val foe = foeAt(env)
                for (k in 0 until fx.nHits) g.hitMark(foe, fx.hits[k], fx.color, fx.tier, k)
            }
        }
        g.restore()
        env.fx.settle(tA)
        return SceneFx(shake, flash, max(screen, env.fx.flash), callouts, sk, env.fx)
    }

    /** Wren alone, from poses already solved ([hist], newest first, 16 ms apart), in her own units. For the finishers. */
    internal fun drawPosed(g: Gfx, hist: List<Sk>, awake: Boolean) {
        motion(hist); drawingSkin = skin
        if (awake) cloth = AWAKE
        g.drawFigure(hist, false)
        cloth = INDIGO
    }

    /** The star from the end of her staff, by itself. */
    internal fun drawStaffStar(g: Gfx) { val star = SvgPaths.of(STAR); g.fill(star, StaffLook.of(skin).star); g.stroke(star, WC.goldPale, 1f) }

    /**
     * The marks Wren's casts leave on the ground under the foe (a crater, scorch, shadows where meteors will land),
     * for the caller to draw before the foe; arguments as for [draw].
     */
    fun drawGround(g: Gfx, ox: Float, oy: Float, scale: Float, src: Source, tA: Float, edgeX: Float) {
        val fr = src.frame(tA)
        if (fr.layers.none { it.clip.fxGround != null }) return
        val sk = solve(fr.pose, tA)
        g.save(); g.translate(ox, oy); g.scale(scale, scale)
        val env = Env(listOf(sk), sk, tA, scale, src, edgeX)
        fr.layers.forEach { l -> l.clip.fxGround?.invoke(g, env, l.t, l) }
        g.restore()
    }

    /** The call-outs of a cast, drawn centered at ([cx], [cy]) at [size] pixels. */
    fun drawCallouts(g: Gfx, callouts: List<Callout>, cx: Float, cy: Float, size: Float) {
        callouts.forEach { co ->
            g.save(); g.alpha *= co.a; g.translate(cx, cy); g.scale(co.s, co.s)
            g.text(co.text, 0f, 0f, size, co.color, WrenFonts.heading, 700, outline = WC.night, outlineWidth = size * 0.16f)
            g.restore()
        }
    }

    /** A sky-to-ground backdrop with twinkling stars, for scenes without a painted strip. */
    fun backdrop(g: Gfx, w: Float, h: Float, gy: Float, tA: Float, seed: Int) {
        val p = g.begin(); p.addRect(0f, 0f, w, gy, Path.Direction.CW)
        g.fill(p, g.linear(0f, 0f, 0f, gy, 0f to 0xFF0B1026.toInt(), 0.55f to 0xFF252D63.toInt(), 1f to 0xFF6B4B7E.toInt()))
        val n = max(6, (w * gy / 3600).roundToInt())
        for (i in 0 until n) {
            val x = hash(i, seed) * w; val y = hash(i, seed + 9) * gy * 0.85f
            val tw = 0.2f + 0.8f * abs(sin(tA * 0.0007f + hash(i, seed + 3) * 6))
            g.fill(g.circle(x, y, (0.5f + hash(i, seed + 5)) * h / 320), rgba(WC.goldPale, 0.8f * tw))
        }
        g.rect(0f, gy, w, h - gy, 0xFF3D3157.toInt())
        g.line(0f, gy, w, gy, 0xFF6B5478.toInt(), max(1f, h / 150))
    }
}
