package com.starwright.game.ui.art.wren

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Wren in a live scene: her idle follows her health band (crossfading between them), a word being spelled gathers
 * light by its tier, and battle events play clips over the idle. Ailments and the ward lay their effects on top.
 * Times are in ms on the caller's clock.
 */
class WrenLive {
    private class Band(val v: Int, val at: Float)
    private class Charge(val c: Float, val tier: Int, val from: Float, val at: Float)
    private class Shot(val id: String, val at: Float, val word: String, val stars: IntArray)
    private class Toggle(val on: Boolean, val at: Float)

    private val bands = mutableListOf(Band(0, -1e12f))
    private val charges = mutableListOf(Charge(0f, 0, 0f, -1e12f))
    private val shots = mutableListOf<Shot>()
    private val ails = HashMap<String, MutableList<Toggle>>()
    private val wards = mutableListOf(Toggle(false, -1e12f))
    private val contents = mutableListOf(Toggle(false, -1e12f))
    var hp = 1f; private set
    var aimTier = -1; private set

    init { WrenRig.ensure() }

    private fun <T> MutableList<T>.trim(keep: Int = 6) { while (size > keep) removeAt(0) }

    /** Fresh until under 35% health, then tired, then worn out under 25%. */
    private fun band(v: Float) = if (v >= TIRED_AT) 0 else if (v >= SPENT_AT) 1 else 2

    fun setHp(v: Float, now: Float) {
        hp = clamp(v, 0f, 1f)
        val b = band(hp)
        if (b != bands.last().v) { bands += Band(b, now); bands.trim() }
    }

    private fun chargeAt(t: Float): Float {
        val e = charges.lastAt(t) { it.at } ?: return 0f
        return lerp(e.from, e.c, Ease.o(clamp((t - e.at) / 280, 0f, 1f)))
    }

    /** Aims a word of tier [k] (or lets the charge go with -1). */
    fun aim(k: Int, now: Float) {
        if (k == aimTier) return
        val cur = chargeAt(now); val last = charges.last()
        charges += Charge(if (k < 0) 0f else min(1f, 0.18f + 0.164f * k), if (k < 0) last.tier else k, cur, now)
        charges.trim()
        aimTier = k
    }

    /** Back to her idle: clears clips, the charge, the ward and ailments (for the animation tester). */
    fun reset(now: Float) {
        shots.clear()
        charges += Charge(0f, 0, 0f, now); charges.trim()
        aimTier = -1
        wards += Toggle(false, now); wards.trim()
        contents += Toggle(false, now); contents.trim()
        ails.values.forEach { it += Toggle(false, now); it.trim() }
    }

    fun stopWalk() { shots.removeAll { it.id == "walkOn" } }

    fun play(id: String, at: Float, word: String = "", stars: IntArray = NO_STARS) { shots += Shot(id, at, word, stars); shots.sortBy { it.at }; shots.trim(4) }

    /**
     * Casts [word] at tier [tier]: the charge is spent and choreography [form] plays (the tier's first unless given).
     * [stars] are the letters' star kinds ([com.starwright.game.logic.StarKind] ordinals, -1 for a plain letter).
     */
    fun cast(tier: Int, word: String, now: Float, form: String = FORMS[tier.coerceIn(0, 5)][0], stars: IntArray = NO_STARS) {
        aim(-1, now)
        play(castId(tier, form), now, word, stars)
    }

    /** Length of a clip as played here (ms), so callers can queue what follows it. */
    fun lengthOf(id: String): Float = CLIPS[id]?.end ?: 0f

    fun hit(heavy: Boolean, now: Float) = play(if (heavy) "stagger" else "flinch", now)

    fun ward(on: Boolean, now: Float) {
        if (wards.last().on == on) return
        wards += Toggle(on, now); wards.trim()
    }

    /** The fight is won: her idle settles into a pleased one, whatever her health, until it's turned off. */
    fun content(on: Boolean, now: Float) {
        if (contents.last().on == on) return
        contents += Toggle(on, now); contents.trim()
    }

    fun setAilment(id: String, on: Boolean, now: Float) {
        val list = ails.getOrPut(id) { mutableListOf() }
        if ((list.lastOrNull()?.on ?: false) == on) return
        list += Toggle(on, now); list.trim()
    }

    private inline fun <T> List<T>.lastAt(t: Float, at: (T) -> Float): T? {
        for (i in indices.reversed()) if (at(this[i]) <= t) return this[i]
        return null
    }

    fun frame(t: Float): Frame {
        val b = bands.lastAt(t) { it.at } ?: bands.first()
        val bi = bands.indexOf(b)
        val prev = if (bi > 0) bands[bi - 1] else null
        fun idle(v: Int) = CLIPS.getValue(IDLES[v])
        var pose = evalClip(idle(b.v), mod(t, idle(b.v).dur), t)
        if (prev != null && t - b.at < 500) pose = mixPose(evalClip(idle(prev.v), mod(t, idle(prev.v).dur), t), pose, Ease.s((t - b.at) / 500))
        contents.lastAt(t) { it.at }?.let { c ->
            val k = Ease.s(clamp((t - c.at) / 500, 0f, 1f))
            val w = if (c.on) k else 1 - k
            if (w > 0f) { val cl = CLIPS.getValue("content"); pose = mixPose(pose, evalClip(cl, mod(t, cl.dur), t), w) }
        }
        val layers = ArrayList<Layer>()
        val ce = charges.lastAt(t) { it.at }
        if (ce != null) {
            val c = lerp(ce.from, ce.c, Ease.o(clamp((t - ce.at) / 280, 0f, 1f)))
            if (c > 0.002f) pose = mixPose(pose, pose.copy().apply(charge(ce.tier, c)), Ease.s(clamp(c / 0.18f, 0f, 1f)))
        }
        val sh = shots.lastAt(t) { it.at }
        if (sh != null) {
            val cl = CLIPS.getValue(sh.id)
            val end = cl.end
            val tt = t - sh.at
            val respawn = cl.respawn
            if (respawn != null && tt >= end && tt < end + respawn) {
                pose["alpha"] = pose["alpha"] * clamp((tt - end - respawn + 350) / 350, 0f, 1f)
            } else if (cl.holdEnd || tt < end) {
                val tc = min(tt, end)
                val cp = evalClip(cl, tc, t)
                var w = Ease.s(clamp(tt / 140, 0f, 1f))
                if (!cl.holdEnd) w = min(w, Ease.s(clamp((end - tt) / 260, 0f, 1f)))
                pose = mixPose(pose, cp, w)
                layers += Layer(cl, tc, sh.word, sh.stars)
            }
        }
        val we = wards.lastAt(t) { it.at }
        if (we != null && we.on) layers += Layer(CLIPS.getValue("wardGlow"), t - we.at)
        AILS.forEach { id ->
            val e = ails[id]?.lastAt(t) { it.at } ?: return@forEach
            if (!e.on) return@forEach
            val cl = CLIPS.getValue(id)
            val tt = mod(t - e.at, cl.dur)
            cl.mod?.invoke(pose, tt, t)
            cl.overlay?.let { layers += Layer(it, tt) }
        }
        return Frame(pose, layers)
    }

    val source: Source = object : Source {
        override val cam: Cam? = null
        override fun frame(tA: Float): Frame = this@WrenLive.frame(tA)
    }

    /** Whether a clip from [shots] is still playing at [t] (casts, hits, endings). */
    fun busyAt(t: Float): Boolean {
        val sh = shots.lastAt(t) { it.at } ?: return false
        val cl = CLIPS.getValue(sh.id)
        return cl.holdEnd || t - sh.at < cl.end
    }
}

private val TWO_PI = (2 * PI).toFloat()

fun mixPose(a: Pose, b: Pose, w: Float): Pose {
    if (w <= 0f) return a
    val o = a.copy()
    val ww = min(1f, w)
    for (j in o.f.indices) {
        val va = a.f[j]; var vb = b.f[j]
        if (j == SA_INDEX) vb = va + (mod(vb - va + PI.toFloat(), TWO_PI) - PI.toFloat())
        else if (j == TURN_INDEX) vb = va + (vb - va - (vb - va).roundToInt())
        o.f[j] = va + (vb - va) * ww
    }
    if (w >= 0.5f) { o.eyes = b.eyes; o.mouth = b.mouth }
    return o
}

private val SA_INDEX = REST_INDEX("sa")
/** The health shares under which Wren looks tired, then worn out. */
internal const val TIRED_AT = 0.35f
internal const val SPENT_AT = 0.25f

private val TURN_INDEX = REST_INDEX("turn")
@Suppress("FunctionName") private fun REST_INDEX(k: String): Int { val p = Pose(); p[k] = 1f; return p.f.indexOfFirst { it == 1f } }
