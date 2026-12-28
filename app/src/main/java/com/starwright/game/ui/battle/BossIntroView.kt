package com.starwright.game.ui.battle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.EnemyDef
import com.starwright.game.ui.art.drawCreature
import com.starwright.game.ui.art.rememberCreature
import com.starwright.game.ui.art.rememberIdlePhase
import com.starwright.game.ui.art.svg.SvgDoc
import com.starwright.game.ui.art.wren.CLIPS
import com.starwright.game.ui.art.wren.Ease
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.Source
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.art.wren.lerp
import com.starwright.game.ui.art.wren.onceSource
import com.starwright.game.ui.art.wren.ramp
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * A boss's title card: its eyes, then all of it as its name slams in, then Wren, who doesn't join in. [short] is the
 * quick version for a boss already met. With animations off it shows three still frames. It stays up until it's tapped away;
 * a tap before it has all come in brings in the rest.
 */
@Composable
internal fun BossIntroCard(title: String, enemy: EnemyDef, intro: BossIntro, short: Boolean, onSkip: () -> Unit) {
    val moving = remember { android.animation.ValueAnimator.areAnimatorsEnabled() }
    val clock = rememberSceneClock(enemy.id)
    val creature = rememberCreature(enemy)
    val idle = rememberIdlePhase()
    val measurer = rememberTextMeasurer()
    val gfx = remember { Gfx() }
    val wren = remember(intro.clip) { WrenRig.ensure(); intro.clip?.let { onceSource(CLIPS.getValue(it), BossIntros.WREN_AT.toFloat()) } }
    val voiced = LocalTileSettings.current.storyDialogue
    val total = if (short) BossIntros.SHORT_MS else intro.fullMs
    val leave = if (short) BossIntros.SHORT_OUT_MS else BossIntros.OUT_MS
    val hold = (total - leave).toFloat()
    /** How far a tap has run the card forward, and when the last one sent it away. */
    var ahead by remember { mutableFloatStateOf(0f) }
    var leftAt by remember { mutableStateOf<Float?>(null) }
    val done by rememberUpdatedState(onSkip)
    LaunchedEffect(leftAt != null) { if (leftAt != null) { if (moving) delay(leave.toLong()); done() } }
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Go on") {
        val now = clock.value + ahead
        if (now < hold) ahead += hold - now else if (leftAt == null) leftAt = clock.value
    }) {
        Canvas(Modifier.fillMaxSize()) {
            // Everything in, it holds there, still breathing, until the tap that sends it away.
            val live = clock.value + ahead
            val real = leftAt?.let { (hold + clock.value - it).coerceAtMost(total.toFloat()) } ?: live.coerceAtMost(hold)
            val t = if (moving) real else stillAt(real, short, total)
            IntroFrame(this, t, if (moving) live else t, total, title, enemy, intro, short, creature, idle, measurer, gfx, wren, clock.value, voiced).draw()
        }
        if (leftAt == null) TapCue(hold.toInt(), Modifier.align(Alignment.BottomCenter))
    }
}

/** The frame that stands in for each part when animations are off. */
internal fun stillAt(t: Float, short: Boolean, total: Int): Float = when {
    short -> 400f
    t < BossIntros.WHOLE_AT -> 500f
    t < BossIntros.WREN_AT -> 1500f
    else -> minOf(2300f, total - BossIntros.OUT_MS.toFloat())
}

private class IntroFrame(
    /** [t] stops while the card holds; [live] runs on, for what Wren is doing. */
    val d: DrawScope, val t: Float, val live: Float, val total: Int, val title: String, val enemy: EnemyDef, val intro: BossIntro, val short: Boolean,
    val creature: SvgDoc?, val idle: Float, val measurer: TextMeasurer, val gfx: Gfx, val wren: Source?, val now: Float, val voiced: Boolean,
) {
    val w = d.size.width; val h = d.size.height
    val slant = minOf(w * 0.05f, h * 0.05f)
    /** 0 while the card plays, just past 1 once it has snapped away, so no panel's edge is left on screen. */
    val out = Ease.i(ramp(t, (total - (if (short) BossIntros.SHORT_OUT_MS else BossIntros.OUT_MS)).toFloat(), total.toFloat())) * 1.05f
    val twist = intro.twist
    val calm = twist == IntroTwist.SILENT || twist == IntroTwist.STREAK || twist == IntroTwist.DARK
    val nameAt = when { short -> 0f; twist == IntroTwist.PARLIAMENT -> 1000f; twist == IntroTwist.DARK -> 500f; twist == IntroTwist.STREAK -> 1500f; else -> BossIntros.NAME_AT.toFloat() }
    val scale = enemyScales.getValue(enemy.id)

    fun draw() = with(d) {
        drawRect(Color.Black.copy(alpha = (1f - out).coerceAtLeast(0f)))
        when {
            twist == IntroTwist.DARK -> Unit
            twist == IntroTwist.STREAK -> streak()
            twist == IntroTwist.PARLIAMENT && !short && t < 850f -> rooks()
            else -> boss()
        }
        name()
        if (!short && wren != null) wrenPanel()
        if (twist == IntroTwist.DARK && !short && voiced) shh()
    }

    /** Draws the boss with SVG point ([px], [py]) at [at], [s] pixels a unit, leaning by [tilt] degrees about its feet. */
    private fun DrawScope.creatureAt(px: Float, py: Float, at: Offset, s: Float, tilt: Float = 0f) {
        val x = at.x - (size.width / 2 + (px - 100f) * s); val y = at.y - (size.height + (py - 186f) * s)
        withTransform({ translate(x, y); if (tilt != 0f) rotate(tilt, Offset(size.width / 2, size.height)) }) {
            drawCreature(creature, enemy, now, idle, battleScale = s)
        }
    }

    private fun DrawScope.panel(top: Float, bottom: Float, dx: Float, color: Color, lines: Float, edge: Color = Palette.GoldPale, content: DrawScope.() -> Unit) {
        val band = slantBand(w, top, bottom, slant, dx)
        clipPath(band) {
            drawRect(Brush.verticalGradient(listOf(color, androidx.compose.ui.graphics.lerp(color, Color.Black, 0.65f)), startY = top, endY = bottom))
            speedLines(Rect(0f, top - slant, w, bottom + slant), minOf(t, linesStop) * w / 240f, slant, lines)
            content()
        }
        drawPath(band, edge.copy(alpha = 0.9f), style = Stroke(3.dp.toPx()))
    }

    /** The rush of lines stops dead when Wren's panel arrives. */
    private val linesStop = if (twist == IntroTwist.HUSHED) 1250f else BossIntros.WREN_AT.toFloat()

    private fun DrawScope.boss() {
        val tint = Color(intro.color)
        val wide = if (short) 1f else Ease.o(ramp(t, BossIntros.WHOLE_AT.toFloat(), BossIntros.WHOLE_AT + 240f))
        val tower = twist == IntroTwist.TOWERING
        // The eyes' band opens out to hold the whole boss.
        val top = lerp(h * 0.27f, if (tower) -slant else h * 0.07f, wide)
        val bottom = lerp(h * 0.53f, if (tower) h + slant else h * 0.60f, wide)
        // It slams in with a little overshoot, and leaves the way it came.
        val inP = if (short) Ease.o(ramp(t, 0f, 140f)) else Ease.b(ramp(t, 0f, 240f))
        val dx = (1 - inP) * w + out * w
        val eyeS = minOf(w / intro.eyes.across, (h * 0.26f) / 38f) * (1f + 0.06f * ramp(t, 0f, 800f))
        val wholeS = if (tower) minOf(w / 192f, h * 0.72f / 215f) * (1f + 0.04f * ramp(t, 800f, 2600f)) else minOf(w * 0.94f / (2f * scale.radius), h * 0.47f / (scale.rise + 8f)) * (1f + 0.04f * ramp(t, 800f, 2600f))
        val s = lerp(eyeS, wholeS, wide)
        val wholeY = 186f - scale.rise / 2f
        val px = lerp(intro.eyes.x, 100f, wide); val py = lerp(intro.eyes.y, if (tower) 84f else wholeY, wide)
        val mid = Offset(w / 2 + dx, if (tower) lerp((top + bottom) / 2, h * 0.42f, wide) else (top + bottom) / 2)
        // Once Wren is here the drama has stopped.
        val stopped = if (short || wren == null) 0f else ramp(t, BossIntros.WREN_AT.toFloat(), BossIntros.WREN_AT + 200f)
        val hush = if (twist == IntroTwist.HUSHED) ramp(t, 1200f, 1500f) else 0f
        val lines = if (calm) 0f else 0.5f * (1 - 0.85f * stopped) * (1 - hush)
        val shakeT = t - nameAt - SLAM_MS
        val shake = if (calm || twist == IntroTwist.HUSHED || shakeT !in 0f..260f) 0f else 7.dp.toPx() * (1 - shakeT / 260f) * sin(shakeT / 14f)
        panel(top + shake, bottom + shake, dx, tint, lines) {
            val stare = if (twist == IntroTwist.STARES_BACK && !short) Ease.o(stopped) else 0f
            val at = mid + Offset(0f, shake)
            if (stare > 0f) {
                // Close again, this time on all three faces.
                creatureAt(lerp(px, 97f, stare), lerp(py, 88f, stare), at, lerp(s, minOf(w / 150f, (bottom - top) / 128f), stare))
            } else {
                val wave = if (twist == IntroTwist.WAVES_BACK && !short && t in 2020f..2420f) 5f * sin((t - 2020f) / 400f * 4 * PI.toFloat()) else 0f
                creatureAt(px, py, at, s, wave)
            }
            if (hush > 0f) finger(at, px, py, s, hush)
            if (stopped > 0f && twist != IntroTwist.STARES_BACK) drawRect(Color.Black.copy(alpha = (if (twist == IntroTwist.SILENT) 0.55f else 0.22f) * stopped))
        }
        if (tower && wide >= 1f && !short) drawIntoCanvas { c ->
            // Wren, a dot at the foot of the gate.
            WrenRig.draw(gfx.on(c.nativeCanvas), w / 2 - out * w, h * 0.94f, h * 0.055f / 110f, onceSource(CLIPS.getValue("composed"), 0f), t, 200f)
        }
    }

    /** The Night Mother's finger goes to her lips. */
    private fun DrawScope.finger(at: Offset, px: Float, py: Float, s: Float, p: Float) {
        fun pt(x: Float, y: Float) = at + Offset((x - px) * s, (y - py) * s)
        val lift = 26f * (1 - Ease.o(p))
        val skin = Color(0xFFE9E4F6); val sleeve = Color(0xFF2A2250)
        drawLine(sleeve, pt(128f, 124f + lift), pt(104f, 82f + lift), strokeWidth = 17f * s, cap = StrokeCap.Round)
        drawCircle(skin, 8.5f * s, pt(101f, 74f + lift))
        drawLine(Color(0xFF6B6296), pt(100f, 72f + lift), pt(100f, 54f + lift), strokeWidth = 7f * s, cap = StrokeCap.Round)
        drawLine(skin, pt(100f, 72f + lift), pt(100f, 54f + lift), strokeWidth = 5f * s, cap = StrokeCap.Round)
    }

    /** One narrow band for each rook, slamming in from alternate sides. */
    private fun DrawScope.rooks() = BossIntros.rooks.forEachIndexed { i, e ->
        val from = i * 160f
        if (t < from) return@forEachIndexed
        val p = Ease.b(ramp(t, from, from + 130f))
        val each = h * 0.135f; val top = h * 0.12f + i * (each + h * 0.018f)
        val dx = (1 - p) * w * (if (i % 2 == 0) 1 else -1)
        val pip = i == BossIntros.rooks.lastIndex
        panel(top, top + each, dx, if (pip) Color(0xFF7A5A2A) else Color(intro.color), 0.4f) {
            creatureAt(e.x, e.y, Offset(w / 2 + dx, top + each / 2), minOf(w / e.across, each / 22f))
        }
    }

    /** Wick, three times, before anyone can focus. */
    private fun DrawScope.streak() {
        val top = h * 0.12f; val bottom = h * 0.60f
        panel(top, bottom, out * w, Color(intro.color), 0f) {
            val s = minOf(w / 230f, (bottom - top) / 190f)
            val passes = if (short) listOf(80f) else listOf(200f, 750f, 1300f)
            passes.forEachIndexed { i, at ->
                val q = (t - at) / 300f
                if (q in -0.1f..1.4f) for (ghost in 5 downTo 0) {
                    val g = q - ghost * 0.045f
                    val x = if (i % 2 == 0) lerp(w * 1.4f, -w * 0.4f, g) else lerp(-w * 0.4f, w * 1.4f, g)
                    val y = lerp(top + (bottom - top) * (0.3f + 0.22f * i), top + (bottom - top) * (0.7f - 0.2f * i), g)
                    if (ghost == 0) creatureAt(100f, 90f, Offset(x, y), s)
                    else drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB86B).copy(alpha = 0.4f - 0.06f * ghost), Color.Transparent), Offset(x, y), 60f * s), 60f * s, Offset(x, y))
                }
            }
        }
    }

    private fun DrawScope.fit(text: String, style: TextStyle, room: Float): Pair<TextLayoutResult, Float> {
        val m = measurer.measure(text, style, softWrap = false, maxLines = 1)
        return m to minOf(1f, room / m.size.width)
    }

    private fun DrawScope.name() {
        val at = t - nameAt
        if (at < 0f) return
        val tower = twist == IntroTwist.TOWERING; val dark = twist == IntroTwist.DARK
        val slam = Ease.i(ramp(at, 0f, SLAM_MS))
        val (words, k) = fit(enemy.name.uppercase(), TextStyle(fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 46.sp, letterSpacing = 1.sp), w * 0.9f)
        // Hushed, it stops short of landing and settles instead.
        val big = when (twist) {
            IntroTwist.STREAK -> 1f
            IntroTwist.HUSHED -> if (at < 90f) lerp(2.6f, 1.5f, at / 90f) else lerp(1.5f, 1f, Ease.s(ramp(at, 250f, 800f)))
            else -> lerp(2.6f, 1f, slam)
        }
        val shown = if (twist == IntroTwist.STREAK) ramp(at, 0f, 300f) else ramp(at, 0f, 60f)
        val y = when { dark -> h * 0.45f; tower -> h * 0.80f; else -> h * 0.615f }
        val dx = -out * w
        val angle = if (dark || twist == IntroTwist.STREAK) 0f else Math.toDegrees(kotlin.math.atan2(-2.0 * slant, w.toDouble())).toFloat()
        val c = Offset(w / 2 + dx, y)
        val blank = twist == IntroTwist.NAMELESS && !short && at < 650f
        val chapter = measurer.measure(title.uppercase(), TextStyle(color = Palette.GoldPale, fontFamily = Fonts.body, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, letterSpacing = 3.sp))
        withTransform({ rotate(angle, c) }) {
            withTransform({ scale(big * k, big * k, c) }) {
                val box = Size(words.size.width + 28.dp.toPx(), words.size.height + 4.dp.toPx())
                if (!dark) drawRect(Color.Black.copy(alpha = 0.72f * shown), c - Offset(box.width / 2, box.height / 2), box)
                if (!blank) {
                    val o = c - Offset(words.size.width / 2f, words.size.height / 2f)
                    drawText(words, Color.Black, o + Offset(3.dp.toPx(), 3.dp.toPx()), alpha = shown)
                    drawText(words, if (dark) Color(0xFFCFC8EE) else Palette.Gold, o, alpha = shown)
                }
            }
            if (!dark) drawText(chapter, topLeft = Offset(c.x - chapter.size.width / 2f, c.y + words.size.height * k / 2f + 8.dp.toPx()), alpha = ramp(at, 200f, 400f))
        }
    }

    /** A tired voice in the dark. */
    private fun DrawScope.shh() {
        val m = measurer.measure("Shh.", TextStyle(color = Palette.Mist, fontFamily = Fonts.body, fontStyle = FontStyle.Italic, fontSize = 20.sp))
        drawText(m, topLeft = Offset((w - m.size.width) / 2f, h * 0.53f), alpha = ramp(t, 1350f, 1650f) * (1 - out).coerceAtLeast(0f))
    }

    private fun DrawScope.wrenPanel() {
        val at = live - BossIntros.WREN_AT
        if (at < 0f) return
        val top = h * 0.71f; val bottom = h * 0.93f; val ph = bottom - top
        val dx = -(1 - Ease.o(ramp(at, 0f, 220f))) * w - out * w
        panel(top, bottom, dx, Color(0xFF39477F), 0f, Palette.Teal) {
            val whole = intro.extra == PanelExtra.MUD || intro.extra == PanelExtra.REFLECTION
            val s = if (whole) ph / (if (intro.extra == PanelExtra.REFLECTION) 175f else 128f) else ph / 88f
            val feet = if (whole) top + 118f * s else top + 114f * s
            val x = w / 2 + dx
            drawIntoCanvas { c ->
                val g = gfx.on(c.nativeCanvas)
                if (intro.extra == PanelExtra.REFLECTION) {
                    // The lake answers a beat late.
                    g.save(); g.translate(0f, 2 * feet + 6 * s); g.scale(1f, -1f); g.alpha = 0.4f
                    WrenRig.draw(g, x, feet, s, wren!!, live - 320f, 200f, shadow = false)
                    g.restore()
                }
                WrenRig.draw(g, x, feet, s, wren!!, live, 200f)
            }
            when (intro.extra) {
                PanelExtra.MUD -> {
                    val mud = Color(0xFF6B4A2B)
                    for (i in 0 until 9) drawCircle(mud, (4f + 2.5f * abs(sin(i * 2.1f))) * s, Offset(x + (i - 4) * 5.2f * s, feet - (3f + 5f * abs(sin(i * 1.3f))) * s))
                    drawOval(mud, Offset(x - 42 * s, feet - 5 * s), Size(84 * s, 14 * s))
                }
                PanelExtra.APPLE -> {
                    val q = ramp(at, 250f, 1150f); val r = 9f * s
                    val c = Offset(lerp(w * 1.05f, -w * 0.05f, q) + dx, bottom - r - slant * 0.4f)
                    withTransform({ rotate(-720f * q, c) }) {
                        drawCircle(Color(0xFFD8463C), r, c); drawCircle(Color.White.copy(alpha = 0.5f), r * 0.22f, c + Offset(-r * 0.4f, -r * 0.4f))
                        drawLine(Color(0xFF5B3A1E), c + Offset(0f, -r * 0.8f), c + Offset(r * 0.2f, -r * 1.35f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
                    }
                }
                else -> Unit
            }
        }
    }

    private companion object { const val SLAM_MS = 130f }
}
