package com.starwright.game.ui.art.svg

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.Xml
import androidx.compose.animation.core.CubicBezierEasing
import androidx.core.graphics.PathParser
import org.xmlpull.v1.XmlPullParser
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * A small SVG player for the art drawn on the design canvases: the region strips and creature portraits. It reads
 * the shapes, gradients and transforms they use and plays their CSS keyframe animations. `var(name)` in a style is a
 * token the caller supplies (a strip's progress), so the same file shows a region dark or relit.
 */

/** Values for `var(name)` tokens; missing tokens count as 1 (on). */
fun interface Tokens { operator fun get(name: String): Float }

class SvgDoc internal constructor(val viewBox: RectF, internal val root: SvgNode) {
    /** The moves this creature has effects drawn for. */
    internal val gestures: Set<String> by lazy {
        fun walk(n: SvgNode): List<String> = listOfNotNull(n.part?.gesture) + ((n as? SvgGroup)?.children?.flatMap(::walk) ?: emptyList())
        walk(root).toSet()
    }
}

internal class Anim(val name: String, val durMs: Float, val delayMs: Float, val easing: (Float) -> Float, val reverse: Boolean)

internal class Grad(
    val linear: Boolean, val stops: IntArray, val offsets: FloatArray, val userSpace: Boolean,
    val x1: Float, val y1: Float, val x2: Float, val y2: Float,
    val cx: Float, val cy: Float, val r: Float,
)

internal class Pres(
    var fill: String? = "#000", var stroke: String? = null, var strokeWidth: Float = 1f,
    var cap: Paint.Cap = Paint.Cap.BUTT, var join: Paint.Join = Paint.Join.MITER,
    var fillOpacity: Float = 1f, var strokeOpacity: Float = 1f, var dash: FloatArray? = null,
) {
    fun copy() = Pres(fill, stroke, strokeWidth, cap, join, fillOpacity, strokeOpacity, dash)
}

internal sealed class SvgNode {
    var clip: Path? = null
    var rook: Int = 0
    var part: CreatureMotion.Part? = null
    var matrix: Matrix? = null
    var opacity = 1f
    var opacityVar: String? = null
    var inverseOpacity = false
    var translateXVar: String? = null
    var direction = 1f
    var anim: Anim? = null
    var origin: String? = null
    var fillBox = false
    var playVar: String? = null
    var dashOffsetVar: String? = null
    val bbox = RectF()
}

internal class SvgGroup(val children: MutableList<SvgNode> = mutableListOf()) : SvgNode()

internal class SvgShape(val path: Path, val pres: Pres) : SvgNode() {
    var fillShader: Shader? = null
    var strokeShader: Shader? = null
    var fillColor = 0
    var strokeColor = 0
    var hasFill = false
    var hasStroke = false
}

object SvgArt {
    private val cache = object : LinkedHashMap<String, SvgDoc>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SvgDoc>) = size > 40
    }
    private var motion: CreatureMotion? = null

    /** Loads (once) an SVG from the app's assets. */
    fun load(context: Context, asset: String): SvgDoc = synchronized(cache) {
        cache.getOrPut(asset) {
            if (asset.startsWith("creatures/") && motion == null) {
                motion = context.assets.open("enemies.css").bufferedReader().use { CreatureMotion(it.readText()) }
            }
            context.assets.open(asset).bufferedReader().use { parse(it.readText()) }
        }
    }

    fun parse(text: String): SvgDoc = parse(text, motion)

    private fun parse(text: String, rig: CreatureMotion?): SvgDoc {
        val clips = mutableMapOf<String, Path>()
        var clipId: String? = null
        var flavor = ""
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(text.reader())
        val grads = HashMap<String, Grad>()
        var viewBox = RectF(0f, 0f, 100f, 100f)
        val root = SvgGroup()
        val stack = ArrayDeque<SvgGroup>().apply { addLast(root) }
        val pres = ArrayDeque<Pres>().apply { addLast(Pres()) }
        var gradId: String? = null
        var gradAttrs: Map<String, String> = emptyMap()
        var gradLinear = true
        val gradStops = mutableListOf<Pair<Float, Int>>()
        var skip = 0
        while (true) {
            when (parser.next()) {
                XmlPullParser.END_DOCUMENT -> break
                XmlPullParser.START_TAG -> {
                    val tag = parser.name
                    val a = (0 until parser.attributeCount).associate { parser.getAttributeName(it) to parser.getAttributeValue(it) }
                    if (skip > 0) { skip++; continue }
                    when (tag) {
                        "clipPath" -> clipId = a["id"]
                        "svg" -> {
                            flavor = a["class"]?.substringAfter("cr s-", "").orEmpty()
                            a["viewBox"]?.let { vb -> nums(vb).takeIf { it.size == 4 }?.let { viewBox = RectF(it[0], it[1], it[0] + it[2], it[1] + it[3]) } }
                        }
                        "defs" -> Unit
                        "linearGradient", "radialGradient" -> { gradId = a["id"]; gradAttrs = a; gradLinear = tag == "linearGradient"; gradStops.clear() }
                        "stop" -> {
                            val style = styleMap(a["style"])
                            val off = frac(a["offset"] ?: "0", 0f)
                            val col = color(a["stop-color"] ?: style["stop-color"] ?: "#000") ?: 0
                            val op = (a["stop-opacity"] ?: style["stop-opacity"])?.toFloatOrNull() ?: 1f
                            gradStops += off to withAlpha(col, op)
                        }
                        "g" -> {
                            val g = SvgGroup(); common(g, a)
                            g.rook = a["data-rook"]?.toInt() ?: 0
                            a["clip-path"]?.let { g.clip = clips[it.removePrefix("url(#").removeSuffix(")")] }
                            if (flavor.isNotEmpty()) a["class"]?.let { g.part = rig?.bind(it, flavor, styleMap(a["style"])) }
                            val p = pres.last().copy(); presentation(p, a)
                            stack.last().children += g; stack.addLast(g); pres.addLast(p)
                        }
                        "text" -> {
                            val label = parser.nextText()
                            val paint = Paint().apply {
                                textSize = num(a["font-size"], 13f)
                                typeface = com.starwright.game.ui.art.wren.WrenFonts.heading
                                textAlign = Paint.Align.CENTER
                                isFakeBoldText = true
                            }
                            val path = Path()
                            paint.getTextPath(label, 0, label.length, num(a["x"]), num(a["y"]), path)
                            val p = pres.last().copy()
                            presentation(p, a)
                            stack.last().children += SvgShape(path, p).also { common(it, a) }
                        }
                        "path", "rect", "circle", "ellipse", "polygon", "polyline", "line" -> {
                            val path = shapePath(tag, a)
                            if (path != null && clipId != null) {
                                a["transform"]?.let { path.transform(transform(it)) }
                                clips[clipId] = path
                            } else if (path != null) {
                                val p = pres.last().copy(); presentation(p, a)
                                if (tag == "line" || tag == "polyline") { if (a["fill"] == null) p.fill = null }
                                val s = SvgShape(path, p); common(s, a)
                                stack.last().children += s
                            }
                            skip = 1
                        }
                        else -> skip = 1
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (skip > 0) { skip--; continue }
                    when (parser.name) {
                        "clipPath" -> clipId = null
                        "g" -> { stack.removeLast(); pres.removeLast() }
                        "linearGradient", "radialGradient" -> {
                            gradId?.let { id -> grads[id] = makeGrad(gradLinear, gradAttrs, gradStops) }
                            gradId = null
                        }
                    }
                }
            }
        }
        measure(root)
        resolve(root, grads)
        return SvgDoc(viewBox, root)
    }

    // ---- parsing helpers -----------------------------------------------------------------------

    private val NUM = Regex("-?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")
    internal fun nums(s: String): List<Float> = NUM.findAll(s).map { it.value.toFloat() }.toList()
    private fun num(s: String?, d: Float = 0f): Float = s?.let { NUM.find(it)?.value?.toFloatOrNull() } ?: d
    private fun frac(s: String, d: Float): Float = if (s.endsWith("%")) num(s, d * 100) / 100f else s.toFloatOrNull() ?: d

    internal fun styleMap(s: String?): Map<String, String> = s.orEmpty().split(';').mapNotNull { part ->
        val i = part.indexOf(':'); if (i < 0) null else part.substring(0, i).trim() to part.substring(i + 1).trim()
    }.toMap()

    private fun withAlpha(c: Int, a: Float): Int = ((((c ushr 24) and 255) * a.coerceIn(0f, 1f)).roundToInt() shl 24) or (c and 0xFFFFFF)

    private fun color(s: String): Int? {
        val v = s.trim()
        if (v == "none" || v == "transparent") return null
        if (v.startsWith("#")) {
            val h = v.substring(1)
            return when (h.length) {
                3 -> (0xFF shl 24) or (h.map { it.toString().repeat(2) }.joinToString("").toInt(16))
                6 -> (0xFF shl 24) or h.toInt(16)
                8 -> h.toLong(16).toInt().let { ((it and 0xFF) shl 24) or (it ushr 8) }
                else -> null
            }
        }
        if (v.startsWith("rgba(") || v.startsWith("rgb(")) {
            val n = nums(v)
            if (n.size >= 3) return withAlpha((0xFF shl 24) or (n[0].toInt() shl 16) or (n[1].toInt() shl 8) or n[2].toInt(), n.getOrElse(3) { 1f })
        }
        return when (v) { "white" -> -1; "black" -> 0xFF000000.toInt(); else -> null }
    }

    private fun presentation(p: Pres, a: Map<String, String>) {
        val st = styleMap(a["style"])
        fun get(k: String) = st[k]?.takeIf { !it.startsWith("var(") } ?: a[k]
        get("fill")?.let { p.fill = it }
        get("stroke")?.let { p.stroke = it }
        get("stroke-width")?.let { p.strokeWidth = num(it, 1f) }
        get("stroke-linecap")?.let { p.cap = when (it) { "round" -> Paint.Cap.ROUND; "square" -> Paint.Cap.SQUARE; else -> Paint.Cap.BUTT } }
        get("stroke-linejoin")?.let { p.join = when (it) { "round" -> Paint.Join.ROUND; "bevel" -> Paint.Join.BEVEL; else -> Paint.Join.MITER } }
        get("fill-opacity")?.let { p.fillOpacity = num(it, 1f) }
        get("stroke-opacity")?.let { p.strokeOpacity = num(it, 1f) }
        get("stroke-dasharray")?.let { d -> p.dash = nums(d).takeIf { it.size >= 2 }?.toFloatArray() }
    }

    private val VAR = Regex("var\\((\\w+)\\)")

    private fun common(n: SvgNode, a: Map<String, String>) {
        a["transform"]?.let { n.matrix = transform(it) }
        a["opacity"]?.let { n.opacity = num(it, 1f) }
        val st = styleMap(a["style"])
        st["opacity"]?.let { o -> VAR.find(o)?.let { n.opacityVar = it.groupValues[1] } ?: run { n.opacity *= num(o, 1f) } }
        // Retiring a light and sliding the two gate leaves use the strip exporter’s CSS subset.
        n.inverseOpacity = st["opacity"]?.startsWith("calc(1 - var(") == true
        st["transform"]?.takeIf { it.startsWith("translateX(") }?.let { x ->
            n.translateXVar = VAR.find(x)?.groupValues?.get(1)
            if (x.startsWith("translateX(-")) n.direction = -1f
        }
        st["animation"]?.let { n.anim = anim(it) }
        st["animation-play-state"]?.let { s -> VAR.find(s)?.let { n.playVar = it.groupValues[1] } }
        st["transform-origin"]?.let { n.origin = it }
        st["transform-box"]?.let { n.fillBox = it == "fill-box" }
        st["stroke-dashoffset"]?.let { s -> VAR.find(s)?.let { n.dashOffsetVar = it.groupValues[1] } }
    }

    private val EASE = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
    private val EASE_IN_OUT = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    private val EASE_IN = CubicBezierEasing(0.42f, 0f, 1f, 1f)
    private val EASE_OUT = CubicBezierEasing(0f, 0f, 0.58f, 1f)

    internal fun anim(s: String): Anim? {
        val parts = s.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        val times = parts.drop(1).filter { it.endsWith("ms") || (it.endsWith("s") && it.dropLast(1).toFloatOrNull() != null) }
            .map { if (it.endsWith("ms")) it.dropLast(2).toFloat() else it.dropLast(1).toFloat() * 1000 }
        val easing: (Float) -> Float = when {
            "steps(1,end)" in parts -> { t -> if (t < 1f) 0f else 1f }
            "linear" in parts -> { t -> t }
            "ease-in-out" in parts -> { t -> EASE_IN_OUT.transform(t) }
            "ease-in" in parts -> { t -> EASE_IN.transform(t) }
            "ease-out" in parts -> { t -> EASE_OUT.transform(t) }
            else -> { t -> EASE.transform(t) }
        }
        return Anim(parts[0], times.getOrElse(0) { 1000f }.coerceAtLeast(1f), times.getOrElse(1) { 0f }, easing, "reverse" in parts)
    }

    private fun transform(s: String): Matrix {
        val m = Matrix()
        Regex("(\\w+)\\(([^)]*)\\)").findAll(s).forEach { f ->
            val v = nums(f.groupValues[2])
            when (f.groupValues[1]) {
                "translate" -> m.preTranslate(v.getOrElse(0) { 0f }, v.getOrElse(1) { 0f })
                "scale" -> m.preScale(v.getOrElse(0) { 1f }, v.getOrElse(1) { v.getOrElse(0) { 1f } })
                "rotate" -> if (v.size >= 3) m.preRotate(v[0], v[1], v[2]) else m.preRotate(v.getOrElse(0) { 0f })
                "matrix" -> if (v.size == 6) m.preConcat(Matrix().apply { setValues(floatArrayOf(v[0], v[2], v[4], v[1], v[3], v[5], 0f, 0f, 1f)) })
            }
        }
        return m
    }

    private fun shapePath(tag: String, a: Map<String, String>): Path? {
        fun f(k: String, d: Float = 0f) = num(a[k], d)
        return when (tag) {
            "path" -> a["d"]?.takeIf { it.isNotBlank() }?.let { runCatching { PathParser.createPathFromPathData(it) }.getOrNull() }
            "rect" -> Path().apply {
                val r = RectF(f("x"), f("y"), f("x") + f("width"), f("y") + f("height"))
                val rx = a["rx"]?.let { num(it) } ?: a["ry"]?.let { num(it) } ?: 0f
                if (rx > 0) addRoundRect(r, rx, rx, Path.Direction.CW) else addRect(r, Path.Direction.CW)
            }
            "circle" -> Path().apply { addCircle(f("cx"), f("cy"), f("r"), Path.Direction.CW) }
            "ellipse" -> Path().apply { addOval(RectF(f("cx") - f("rx"), f("cy") - f("ry"), f("cx") + f("rx"), f("cy") + f("ry")), Path.Direction.CW) }
            "line" -> Path().apply { moveTo(f("x1"), f("y1")); lineTo(f("x2"), f("y2")) }
            "polygon", "polyline" -> {
                val v = nums(a["points"].orEmpty())
                if (v.size < 4) null else Path().apply {
                    moveTo(v[0], v[1]); var i = 2
                    while (i + 1 < v.size) { lineTo(v[i], v[i + 1]); i += 2 }
                    if (tag == "polygon") close()
                }
            }
            else -> null
        }
    }

    private fun makeGrad(linear: Boolean, a: Map<String, String>, stops: List<Pair<Float, Int>>): Grad {
        val user = a["gradientUnits"] == "userSpaceOnUse"
        fun g(k: String, d: Float) = a[k]?.let { frac(it, d) } ?: d
        return Grad(
            linear,
            if (stops.size >= 2) stops.map { it.second }.toIntArray() else IntArray(2) { stops.firstOrNull()?.second ?: 0 },
            if (stops.size >= 2) stops.map { it.first }.toFloatArray() else floatArrayOf(0f, 1f),
            user,
            g("x1", 0f), g("y1", 0f), g("x2", 1f), g("y2", 0f), g("cx", 0.5f), g("cy", 0.5f), g("r", 0.5f),
        )
    }

    /** Works out every node's bounding box in its own coordinates (including its transform), bottom up. */
    private fun measure(n: SvgNode) {
        when (n) {
            is SvgShape -> n.path.computeBounds(n.bbox, true)
            is SvgGroup -> {
                n.bbox.setEmpty()
                n.children.forEach { c ->
                    measure(c)
                    val r = RectF(c.bbox)
                    c.matrix?.mapRect(r)
                    if (n.bbox.isEmpty) n.bbox.set(r) else n.bbox.union(r)
                }
            }
        }
    }

    private fun resolve(n: SvgNode, grads: Map<String, Grad>) {
        when (n) {
            is SvgGroup -> n.children.forEach { resolve(it, grads) }
            is SvgShape -> {
                val p = n.pres
                fun paint(spec: String?, opacity: Float, setColor: (Int) -> Unit, setShader: (Shader) -> Unit): Boolean {
                    spec ?: return false
                    if (spec.startsWith("url(")) {
                        val id = spec.substringAfter('#').substringBefore(')')
                        val g = grads[id] ?: return false
                        setShader(shader(g, n.bbox)); setColor(withAlpha(-1, opacity)); return true
                    }
                    val c = color(spec) ?: return false
                    setColor(withAlpha(c, opacity)); return true
                }
                n.hasFill = paint(p.fill, p.fillOpacity, { n.fillColor = it }, { n.fillShader = it })
                n.hasStroke = paint(p.stroke, p.strokeOpacity, { n.strokeColor = it }, { n.strokeShader = it })
            }
        }
    }

    private fun shader(g: Grad, box: RectF): Shader {
        val local = Matrix()
        if (!g.userSpace) { local.setScale(max(box.width(), 0.001f), max(box.height(), 0.001f)); local.postTranslate(box.left, box.top) }
        val s: Shader = if (g.linear) LinearGradient(g.x1, g.y1, g.x2, g.y2, g.stops, g.offsets, Shader.TileMode.CLAMP)
        else RadialGradient(g.cx, g.cy, max(g.r, 0.0001f), g.stops, g.offsets, Shader.TileMode.CLAMP)
        s.setLocalMatrix(local)
        return s
    }

    // ---- drawing -------------------------------------------------------------------------------

    private val fillPaint by lazy { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL } }
    private val strokePaint by lazy { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE } }
    private val tmp = Matrix()
    private val out = FloatArray(6)

    /**
     * Draws [doc] in its own viewBox units (the caller sets up the canvas transform), at [timeMs] on the animation
     * clock, with [tokens] for its `var()` values and [alpha] over all of it.
     */
    fun draw(canvas: Canvas, doc: SvgDoc, timeMs: Float, tokens: Tokens = Tokens { 1f }, alpha: Float = 1f, action: CreatureAction? = null, stage: Int = 0) {
        synchronized(this) { node(canvas, doc, doc.root, timeMs, tokens, alpha, action,
            CreatureMotion.Frame(android.animation.ValueAnimator.areAnimatorsEnabled(), stage)) }
    }

    private fun node(canvas: Canvas, doc: SvgDoc, n: SvgNode, t: Float, tokens: Tokens, alphaIn: Float, action: CreatureAction?, frame: CreatureMotion.Frame) {
        if (n.rook in 1..frame.stage) return
        var a = alphaIn * n.opacity
        n.opacityVar?.let {
            val opacity = tokens[it].coerceIn(0f, 1f)
            a *= if (n.inverseOpacity) 1f - opacity else opacity
        }
        if (a <= 0.003f) return
        val save = canvas.save()
        n.matrix?.let { canvas.concat(it) }
        n.clip?.let { canvas.clipPath(it) }
        val dashBefore = frame.dash
        n.part?.let {
            frame.alpha = a
            it.apply(canvas, t, action, frame)
            a = frame.alpha
            if (a <= 0.003f) { canvas.restoreToCount(save); return }
        }
        n.translateXVar?.let { canvas.translate(n.direction * tokens[it], 0f) }
        n.anim?.let { an ->
            val running = n.playVar?.let { tokens[it] > 0f } ?: true
            val clock = if (running) t else 0f
            var ph = ((clock - an.delayMs) / an.durMs) % 1f
            if (ph < 0) ph += 1f
            if (an.reverse) ph = 1f - ph
            Keyframes.sample(an.name, ph, an.easing, out)
            // out: tx, ty, rot, sx, sy, opacity
            a *= out[5]
            if (a <= 0.003f) { canvas.restoreToCount(save); return }
            val (ox, oy) = origin(doc, n)
            tmp.reset()
            tmp.postTranslate(-ox, -oy)
            tmp.postScale(out[3], out[4])
            tmp.postRotate(out[2])
            tmp.postTranslate(ox + out[0], oy + out[1])
            canvas.concat(tmp)
        }
        when (n) {
            is SvgGroup -> n.children.forEach { node(canvas, doc, it, t, tokens, a, action, frame) }
            is SvgShape -> {
                if (n.hasFill) {
                    fillPaint.shader = n.fillShader
                    fillPaint.color = withAlpha(n.fillColor, a)
                    canvas.drawPath(n.path, fillPaint)
                }
                if (n.hasStroke) {
                    strokePaint.shader = n.strokeShader
                    strokePaint.color = withAlpha(n.strokeColor, a)
                    strokePaint.strokeWidth = n.pres.strokeWidth
                    strokePaint.strokeCap = n.pres.cap
                    strokePaint.strokeJoin = n.pres.join
                    val dash = n.pres.dash
                    strokePaint.pathEffect = if (dash != null) DashPathEffect(if (dash.size % 2 == 0) dash else dash + dash, n.dashOffsetVar?.let { tokens[it] } ?: frame.dash) else null
                    canvas.drawPath(n.path, strokePaint)
                }
            }
        }
        frame.dash = dashBefore
        canvas.restoreToCount(save)
    }

    /** The pivot of a node's animation, in its own coordinates. */
    private fun origin(doc: SvgDoc, n: SvgNode): Pair<Float, Float> {
        val box = if (n.fillBox) n.bbox else doc.viewBox
        val spec = n.origin ?: return if (n.fillBox) box.left to box.top else 0f to 0f
        val parts = spec.trim().split(Regex("\\s+"))
        fun one(s: String, horizontal: Boolean): Float {
            val base = if (n.fillBox) (if (horizontal) box.left else box.top) else 0f
            val len = if (horizontal) box.width() else box.height()
            return when {
                s == "center" -> base + len / 2
                s == "left" || s == "top" -> base
                s == "right" || s == "bottom" -> base + len
                s.endsWith("%") -> base + len * num(s) / 100f
                else -> base + num(s)
            }
        }
        if (parts.size == 1 && parts[0] == "center") return one("center", true) to one("center", false)
        return one(parts[0], true) to one(parts.getOrElse(1) { "50%" }, false)
    }
}

/** The CSS keyframes used by the canvas art, as tracks per property. */
internal object Keyframes {
    private class Track(val offsets: FloatArray, val values: FloatArray)
    private class Set(val tx: Track? = null, val ty: Track? = null, val rot: Track? = null, val sx: Track? = null, val sy: Track? = null, val op: Track? = null)

    private fun tr(vararg kv: Pair<Number, Number>) = Track(kv.map { it.first.toFloat() }.toFloatArray(), kv.map { it.second.toFloat() }.toFloatArray())
    private fun pingpong(v: Float, base: Float = 0f) = tr(0 to base, 0.5 to v, 1 to base)
    private fun swing(d: Float) = tr(0 to -d, 0.5 to d, 1 to -d)

    private val SETS: Map<String, Set> = mapOf(
        "twinkle" to Set(op = tr(0 to 0.2, 0.5 to 1, 1 to 0.2)),
        "wave" to Set(tx = tr(0 to 0, 1 to -60)),
        "sway" to Set(rot = swing(4f)),
        "swaySm" to Set(rot = swing(1.5f)),
        "bob" to Set(ty = pingpong(-3f)),
        "hop" to Set(ty = pingpong(-5f)),
        "spin" to Set(rot = tr(0 to 0, 1 to 360)),
        "spinRev" to Set(rot = tr(0 to 0, 1 to -360)),
        "beam" to Set(rot = tr(0 to -16, 0.5 to 14, 1 to -16)),
        "blink" to Set(sy = tr(0 to 1, 0.92 to 1, 0.96 to 0.1, 1 to 1)),
        "flicker" to Set(op = tr(0 to 1, 0.35 to 0.8, 0.6 to 0.95, 0.8 to 0.75, 1 to 1), sy = tr(0 to 1, 0.35 to 0.9, 0.6 to 1.06, 0.8 to 0.94, 1 to 1)),
        "drift" to Set(tx = tr(0 to 0, 1 to 1500)),
        "driftBack" to Set(tx = tr(0 to 0, 1 to -1500)),
        "rise" to Set(ty = tr(0 to 0, 1 to -80), op = tr(0 to 0, 0.15 to 1, 1 to 0)),
        "riseFar" to Set(ty = tr(0 to 0, 1 to -190), op = tr(0 to 0, 0.1 to 1, 1 to 0)),
        "fall" to Set(tx = tr(0 to 0, 1 to -24), ty = tr(0 to 0, 1 to 150), op = tr(0 to 0, 0.1 to 1, 1 to 0)),
        "ripple" to Set(sx = tr(0 to 0.3, 1 to 1.7), sy = tr(0 to 0.3, 1 to 1.7), op = tr(0 to 0.85, 1 to 0)),
        "swing" to Set(rot = swing(7f)),
        "flap" to Set(sy = tr(0 to 1, 0.5 to 0.35, 1 to 1)),
        "glide" to Set(tx = tr(0 to 0, 1 to 1400)),
        "pulse" to Set(op = tr(0 to 0.5, 0.5 to 1, 1 to 0.5)),
        "streak" to Set(tx = tr(0 to 0, 1 to -320), ty = tr(0 to 0, 1 to 150), op = tr(0 to 0, 0.08 to 1, 0.45 to 0, 1 to 0)),
        "flash" to Set(op = tr(0 to 0, 0.86 to 0, 0.88 to 0.9, 0.91 to 0.15, 0.94 to 0.7, 1 to 0)),
        "scuttle" to Set(tx = pingpong(16f)),
        "tendril" to Set(rot = swing(7f)),
        "shimmer" to Set(op = tr(0 to 0.2, 0.5 to 0.65, 1 to 0.2)),
        "cart" to Set(tx = pingpong(150f)),
        "flutter" to Set(tx = tr(0 to 0, 0.25 to 26, 0.5 to 52, 0.75 to 24, 1 to 0), ty = tr(0 to 0, 0.25 to -12, 0.5 to 4, 0.75 to 12, 1 to 0), rot = tr(0 to 0, 0.25 to 18, 0.5 to -10, 0.75 to 14, 1 to 0)),
        "flit" to Set(tx = tr(0 to -7, 0.3 to 6, 0.55 to -2, 0.8 to 8, 1 to -7)),
        "float" to Set(tx = pingpong(-40f)),
        "floatBack" to Set(tx = pingpong(40f)),
        "cr-bob" to Set(ty = pingpong(-3f)),
        "cr-float" to Set(ty = pingpong(-6f)),
        "cr-blink" to Set(sy = tr(0 to 1, 0.93 to 1, 0.96 to 0.1, 1 to 1)),
        "cr-flap" to Set(rot = pingpong(-10f)),
        "cr-flick" to Set(sx = pingpong(1.12f, 1f), sy = pingpong(0.9f, 1f)),
        "cr-twinkle" to Set(op = tr(0 to 0.25, 0.5 to 1, 1 to 0.25)),
    )

    private fun value(track: Track?, p: Float, easing: (Float) -> Float, default: Float): Float {
        track ?: return default
        val o = track.offsets; val v = track.values
        if (p <= o[0]) return v[0]
        for (i in 1 until o.size) {
            if (p <= o[i]) {
                val u = (p - o[i - 1]) / (o[i] - o[i - 1]).coerceAtLeast(1e-6f)
                return v[i - 1] + (v[i] - v[i - 1]) * easing(u)
            }
        }
        return v.last()
    }

    /** Fills [out] with tx, ty, rotation (degrees), sx, sy and opacity at phase [p]. */
    fun sample(name: String, p: Float, easing: (Float) -> Float, out: FloatArray) {
        if (name == "circle") {
            val a = (2 * PI * p).toFloat()
            out[0] = 26 * cos(a); out[1] = 26 * sin(a); out[2] = 0f; out[3] = 1f; out[4] = 1f; out[5] = 1f
            return
        }
        val s = SETS[name]
        out[0] = value(s?.tx, p, easing, 0f); out[1] = value(s?.ty, p, easing, 0f); out[2] = value(s?.rot, p, easing, 0f)
        out[3] = value(s?.sx, p, easing, 1f); out[4] = value(s?.sy, p, easing, 1f); out[5] = value(s?.op, p, easing, 1f)
    }
}
