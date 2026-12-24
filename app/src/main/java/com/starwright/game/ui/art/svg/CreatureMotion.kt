package com.starwright.game.ui.art.svg

import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import com.starwright.game.logic.EnemyMove

data class CreatureAction(val move: String, val progress: Float)

/**
 * The gesture a creature makes for this move. The newer moves have no drawing of their own, so they borrow the closest
 * one this creature [has]; every creature can at least strike.
 */
internal fun EnemyMove.rigName(has: (String) -> Boolean = { true }): String = borrowed()?.let { it.firstOrNull(has) ?: "strike" } ?: when (this) {
    is EnemyMove.Strike -> "strike"
    is EnemyMove.Flurry -> "flurry"
    is EnemyMove.Hollow -> "hollow"
    is EnemyMove.Root -> "root"
    is EnemyMove.Drift -> "drift"
    is EnemyMove.Shadow -> "shadow"
    is EnemyMove.Lure -> "lure"
    is EnemyMove.Rime -> "rime"
    is EnemyMove.Smoulder -> "smoulder"
    is EnemyMove.Freeze -> "freeze"
    is EnemyMove.Thorn -> "thorn"
    is EnemyMove.Brace -> "brace"
    is EnemyMove.Siphon -> "siphon"
    is EnemyMove.WindUp -> "windup"
    is EnemyMove.Daze -> "daze"
    is EnemyMove.Mend -> "mend"
    is EnemyMove.Harden -> "harden"
    is EnemyMove.Pilfer -> "pilfer"
    is EnemyMove.Snuff -> "snuff"
    is EnemyMove.Mute -> "mute"
    is EnemyMove.Blight -> "blight"
    is EnemyMove.Barbs -> "barbs"
    is EnemyMove.Babble -> "babble"
    is EnemyMove.Rest -> "rest"
    else -> "strike"
}

private fun EnemyMove.borrowed(): List<String>? = when (this) {
    is EnemyMove.Scorch -> listOf("scorch", "smoulder")
    is EnemyMove.Venom, is EnemyMove.Wound -> listOf("strike")
    is EnemyMove.Hex -> listOf("mute", "shadow", "blight", "babble", "pilfer")
    is EnemyMove.Wilt -> listOf("blight", "root")
    is EnemyMove.Wildfire -> listOf("smoulder", "scorch")
    is EnemyMove.Reflect -> listOf("brace", "harden", "barbs", "drift", "daze")
    is EnemyMove.Stasis -> listOf("mute", "daze", "babble")
    is EnemyMove.Stun -> listOf("daze", "strike")
    EnemyMove.Petrify -> listOf("root", "daze")
    else -> null
}

/** The exporter emits one flat rule or keyframe block per line. Compile once,
 * then bind selectors to each SVG group at load time, outside the frame loop. */
internal class CreatureMotion(css: String) {
    private val tracks = mutableMapOf<String, Tracks>()
    private val loops = mutableMapOf<String, Anim>()
    private val actions = mutableMapOf<String, MutableMap<String, Anim>>()

    init {
        for (line in css.lineSequence()) {
            if (line.startsWith("@keyframes ")) {
                tracks[line.substringAfter(' ').substringBefore('{')] = Tracks(line.substringAfter('{'))
                continue
            }
            if (!line.startsWith('.')) continue
            val style = SvgArt.styleMap(line.substringAfter('{').substringBefore('}').replace("!important", ""))
            val shorthand = style["animation"]?.takeUnless { it == "none" || it == "inherit" }
            for (selector in line.substringBefore('{').split(',')) {
                val target = selector.substringAfterLast('.')
                if (selector.startsWith(".play-")) {
                    val move = selector.substringAfter(".play-").substringBefore(' ')
                    val flavor = selector.substringAfter(" .s-", "").substringBefore(' ')
                    val key = if (flavor.isEmpty()) target else "$target/$flavor"
                    val timing = if (target.startsWith("fx-")) "ease" else "ease-in-out"
                    val name = style["animation-name"]
                    if (shorthand == null && name == null) continue
                    val duration = style["animation-duration"] ?: "1.6s"
                    val delay = style["animation-delay"] ?: "0s"
                    val rule = shorthand ?: "$name $duration $timing $delay"
                    actions.getOrPut(key) { mutableMapOf() }[move] = requireNotNull(SvgArt.anim(rule))
                } else if (shorthand != null) loops[target] = requireNotNull(SvgArt.anim(shorthand))
            }
        }
        for (a in loops.values + actions.values.flatMap { it.values }) require(a.name in tracks) { a.name }
    }

    fun hasMove(move: String) = move in actions.getValue("mv")

    fun bind(classes: String, flavor: String, style: Map<String, String>): Part {
        val key = classes.substringBefore(' ')
        val name = if (key == "idl") classes.substringAfter(' ') else key
        val pivot = style["transform-origin"] ?: if (key == "idl") "100px 186px" else "0px 0px"
        val delay = style["animation-delay"]?.removeSuffix("s")?.toFloat()?.times(1000f)
            ?: ((classes.substringAfter(" fx-d", "").toFloatOrNull() ?: 0f) * 120f)
        return Part(name, classes.substringAfter("fx fx-", ""), loops[name],
            actions[name].orEmpty() + actions["$name/$flavor"].orEmpty(), delay,
            pivot.substringBefore("px").toFloat(), pivot.substringAfter(' ').removeSuffix("px").toFloat())
    }

    inner class Part(
        private val name: String, private val effect: String, private val loop: Anim?,
        private val moves: Map<String, Anim>, private val delay: Float,
        private val x: Float, private val y: Float,
    ) {
        val gesture: String? get() = effect.takeIf { name == "fx" }

        fun apply(canvas: Canvas, ms: Float, action: CreatureAction?, frame: Frame) {
            if (name == "fx" && effect != action?.move) { frame.alpha = 0f; return }
            if (name == "p-ma" || name == "p-mo") {
                val open = action != null && action.move !in closedMouth
                if (open != (name == "p-ma")) frame.alpha = 0f
                return
            }
            if (!frame.animate) return
            val move = action?.let { moves[it.move] }
            val anim = move ?: loop ?: return
            val elapsed = if (move != null) action.progress * 1600f else ms
            val local = elapsed - (if (anim.delayMs != 0f) anim.delayMs else delay)
            if (move == null && local < 0) return
            val cycles = local / anim.durMs
            val phase = when {
                move == null -> cycles % 1f
                anim.durMs == 800f && cycles in 1f..<2f -> cycles - 1f
                else -> cycles.coerceIn(0f, 1f)
            }
            tracks.getValue(anim.name).apply(canvas, if (anim.reverse) 1f - phase else phase, anim, x, y, frame)
        }
    }

    class Frame(val animate: Boolean, val stage: Int) {
        var alpha = 1f
        var dash = 0f
    }

    private class Curve(points: Map<Float, Float>, default: Float) {
        private val keys = (mapOf(0f to default, 1f to default) + points).toSortedMap()
        private val times = keys.keys.toFloatArray()
        private val values = keys.values.toFloatArray()

        fun sample(t: Float, anim: Anim): Float {
            var i = 1
            while (i < times.lastIndex && t > times[i]) i++
            val u = ((t - times[i-1]) / (times[i] - times[i-1])).coerceIn(0f, 1f)
            return values[i-1] + (values[i] - values[i-1]) * anim.easing(u)
        }
    }

    // Each property has its own key times. A frame with just opacity must
    // leave a translation interpolating between its neighboring transforms.
    private class Tracks(body: String) {
        private val curves: Map<String, Curve>
        init {
            val points = mutableMapOf<String, MutableMap<Float, Float>>()
            for (match in block.findAll(body)) {
                val times = match.groupValues[1].split(',').map { if (it == "to") 1f else it.removeSuffix("%").toFloat() / 100 }
                fun set(key: String, value: Float) {
                    val map = points.getOrPut(key) { mutableMapOf() }
                    times.forEach { map[it] = value }
                }
                val style = SvgArt.styleMap(match.groupValues[2])
                style["opacity"]?.let { set("alpha", it.toFloat()) }
                style["stroke-dashoffset"]?.let { set("dash", it.toFloat()) }
                style["transform"]?.let { transform ->
                    for (key in transforms) set(key, default(key))
                    for (op in operation.findAll(transform)) {
                        val args = SvgArt.nums(op.groupValues[2])
                        val v = args.first()
                        when (val key = op.groupValues[1]) {
                            "translate" -> { set("translateX", v); set("translateY", args.getOrElse(1) { 0f }) }
                            "scale" -> { set("scaleX", v); set("scaleY", args.getOrElse(1) { v }) }
                            else -> { require(key in transforms); set(key, v) }
                        }
                    }
                }
                style["filter"]?.let { filter ->
                    set("brightness", 1f); set("saturate", 1f)
                    for (op in operation.findAll(filter)) {
                        val v = SvgArt.nums(op.groupValues[2]).first()
                        when (val key = op.groupValues[1]) {
                            "grayscale" -> set("saturate", 1f - v)
                            "brightness", "saturate" -> set(key, v)
                        }
                    }
                }
            }
            curves = points.mapValues { (key, values) -> Curve(values, default(key)) }
        }

        fun apply(canvas: Canvas, t: Float, anim: Anim, x: Float, y: Float, frame: Frame) {
            fun value(key: String) = curves[key]?.sample(t, anim) ?: default(key)
            frame.alpha *= value("alpha")
            if ("dash" in curves) frame.dash = value("dash")
            if ("rotate" in curves) {
                canvas.translate(x + value("translateX"), y + value("translateY"))
                canvas.rotate(value("rotate"))
                canvas.skew(kotlin.math.tan(value("skewX") * Math.PI / 180).toFloat(), 0f)
                canvas.scale(value("scaleX"), value("scaleY"))
                canvas.translate(-x, -y)
            }
            // Mend's green drop shadow becomes a soft halo behind the body on Canvas.
            if (anim.name == "a-glow") {
                mendLight.alpha = ((value("brightness") - 1f) * 1000f).toInt().coerceIn(0, 255)
                canvas.drawCircle(100f, 105f, 100f, mendLight)
            }
            if ("brightness" in curves) {
                val b = value("brightness")
                val matrix = ColorMatrix().apply {
                    setSaturation(value("saturate"))
                    postConcat(ColorMatrix().apply { setScale(b, b, b, 1f) })
                }
                canvas.saveLayer(null, Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) })
            }
        }
    }

    companion object {
        private val mendLight by lazy {
            Paint().apply {
                shader = android.graphics.RadialGradient(100f, 105f, 100f, 0xff8be9a8.toInt(),
                    0x008be9a8, android.graphics.Shader.TileMode.CLAMP)
            }
        }
        private val closedMouth = setOf("brace", "harden", "mend", "rest", "pilfer")
        private val block = Regex("""([^{}]+)\{([^{}]*)\}""")
        private val operation = Regex("""([\w-]+)\(([^)]*)\)""")
        private val transforms = listOf("translateX", "translateY", "rotate", "scaleX", "scaleY", "skewX")
        private fun default(key: String) = when (key) {
            "alpha", "brightness", "saturate", "scaleX", "scaleY" -> 1f
            else -> 0f
        }
    }
}
