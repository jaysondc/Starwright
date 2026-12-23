package com.starwright.game.ui.art.svg

import android.content.Context
import android.graphics.Canvas
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

/** A region's painted strip: 200 high units, with a stop for each of its fights. */
class StripInfo(
    val chapter: Int,
    val title: String,
    val constellation: String,
    val stars: Int,
    val stops: List<Float>,
    val exit: Float,
    val extras: Map<String, Pair<Float, Float>>,
    val elite: Float? = null,
    val width: Float = 1200f,
) {
    // Campaign positions include the optional detour. Only required stops count toward relighting.
    val route = if (elite == null) stops else (stops + elite).sorted()
    fun stop(place: Int) = route[place.coerceIn(route.indices)]

    /** Leave room to pan even when a wide display would clamp several early stops to the same edge. */
    fun focus(place: Int, visible: Float): Float {
        val half = visible / 2
        val desired = stop(place) - visible * .22f
        val step = minOf(100f, (width - visible) / route.size)
        val index = place.coerceIn(route.indices)
        return desired.coerceIn(half + index * step, width - half - (route.lastIndex - index) * step)
    }

    val height = 200f
    /** Where fighters stand, in strip units. */
    val groundY = 166f
}

/**
 * The chapters' strips (exported from the design canvas by design/environments/android.py), and the progress tokens
 * that light them: every fight won lights something, and the last one relights the whole region.
 */
object StripArt {
    private val infos = HashMap<Int, StripInfo?>()

    fun info(context: Context, chapter: Int): StripInfo? = synchronized(infos) {
        infos.getOrPut(chapter) {
            runCatching {
                val o = JSONObject(context.assets.open("strips/ch$chapter.json").bufferedReader().use { it.readText() })
                val stops = o.getJSONArray("stops").let { a -> List(a.length()) { a.getDouble(it).toFloat() } }
                val ex = o.optJSONObject("extras")
                val extras = ex?.keys()?.asSequence()?.associate { k -> val a = ex.getJSONArray(k); k to (a.getDouble(0).toFloat() to a.getDouble(1).toFloat()) } ?: emptyMap()
                StripInfo(o.getInt("n"), o.getString("title"), o.getString("constellation"), o.getInt("stars"), stops, o.optDouble("exit", 1132.0).toFloat(), extras,
                    if (o.isNull("elite")) null else o.getDouble("elite").toFloat(), o.optDouble("width", 1200.0).toFloat())
            }.getOrNull()
        }
    }

    fun doc(context: Context, chapter: Int): SvgDoc? = info(context, chapter)?.let { SvgArt.load(context, "strips/ch$chapter.svg") }

    /**
     * Tokens for a strip with [cleared] of its fights won. [cleared] may be fractional while lights come on; the last
     * fight's share (from stops − 1 to stops) is the relight.
     */
    fun tokens(info: StripInfo, cleared: Float, eliteLight: Float = 0f): Tokens {
        val r = info.stops.size.toFloat()
        val c = cleared.coerceIn(0f, r)
        val full = (c - (r - 1)).coerceIn(0f, 1f)
        val lit = info.stars * c / r
        return Tokens { name ->
            when {
                name == "full" -> full
                name == "dark" -> 1f - full
                name == "g" -> c / r
                name == "run" -> if (full >= 1f) 1f else 0f
                name == "cl" -> 1000f * (1f - full)
                name == "ce" -> eliteLight.coerceIn(0f, 1f)
                name.length >= 2 && name[0] == 'k' && name.substring(1).toIntOrNull() != null -> (c - (name.substring(1).toInt() - 1)).coerceIn(0f, 1f)
                name.length >= 2 && name[0] == 'c' && name.substring(1).toIntOrNull() != null -> {
                    val i = name.substring(1).toInt()
                    0.16f + 0.84f * (if (r == 1f) full else (lit - (i - 1)).coerceIn(0f, 1f))
                }
                info.extras.containsKey(name) -> info.extras.getValue(name).let { (a, b) -> a + (b - a) * full }
                else -> 1f
            }
        }
    }

    /** How a strip fits a box: units-to-pixels scale and offsets, centered on [camX] and resting on the box's bottom. */
    class Camera(val scale: Float, val tx: Float, val ty: Float) {
        fun toScreenX(x: Float) = tx + x * scale
        fun toScreenY(y: Float) = ty + y * scale
    }

    fun camera(info: StripInfo, w: Float, h: Float, camX: Float): Camera {
        val s = max(h / info.height, w / (info.width * 0.6f))
        val half = w / 2 / s
        val cx = camX.coerceIn(half, max(half, info.width - half))
        return Camera(s, w / 2 - cx * s, h - info.height * s)
    }

    /**
     * Where the gloom's near edge falls on screen. It hangs just past the foe's stop on the strip. A wide stage runs
     * out of strip and the foe no longer stands over its stop, so the gloom never comes closer than the foe itself.
     * [edge] is the strip position it is gliding through.
     */
    fun gloomX(info: StripInfo, cam: Camera, place: Int, edge: Float, foeX: Float): Float =
        max(cam.toScreenX(edge + GLOOM_GAP), foeX + (edge - info.stop(place) + GLOOM_GAP) * cam.scale)

    private const val GLOOM_GAP = 52f

    fun draw(canvas: Canvas, doc: SvgDoc, cam: Camera, timeMs: Float, tokens: Tokens) {
        val save = canvas.save()
        canvas.translate(cam.tx, cam.ty)
        canvas.scale(cam.scale, cam.scale)
        SvgArt.draw(canvas, doc, timeMs, tokens)
        canvas.restoreToCount(save)
    }

    fun lit(info: StripInfo, cleared: Int) = (info.stars * cleared.toFloat() / info.stops.size).roundToInt()
}
