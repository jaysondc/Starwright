package com.starwright.game.ui.battle.fx

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.EnemyEvent
import com.starwright.game.logic.EnemyLook
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.logic.StrikeLetter
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val TAU = (2 * PI).toFloat()

/** A clock in milliseconds that runs from 0 to [durationMs] each time [key] changes. */
@Composable
fun rememberFxClock(key: Any?, durationMs: Int): State<Float> {
    val anim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        if (key != null) {
            anim.snapTo(0f)
            anim.animateTo(durationMs.toFloat(), tween(durationMs, easing = LinearEasing))
        }
    }
    return anim.asState()
}

/** Screen shake for the current strike or enemy hit, in pixels. */
fun shakeAt(elapsedMs: Float, impactMs: Int, strength: Float): Offset {
    val dt = elapsedMs - impactMs
    if (dt < 0 || dt > 420 || strength <= 0f) return Offset.Zero
    val decay = 1f - dt / 420f
    return Offset(sin(dt / 18f) * strength * decay, cos(dt / 23f) * strength * 0.6f * decay)
}

/** Draws every battle effect above the scene and the board. Touches pass straight through. */
@Composable
fun FxLayer(
    strike: StrikeEvent?,
    enemyAct: EnemyEvent?,
    dissolveKey: Any?,
    enemyLook: EnemyLook,
    anchors: FxAnchors,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val strikeClock = rememberFxClock(strike?.id, strike?.let { StrikeTiming.totalMs(it) } ?: 0)
    val enemyClock = rememberFxClock(enemyAct?.id, enemyAct?.let { EnemyTiming.of(it.move).totalMs } ?: 0)
    val dissolveClock = rememberFxClock(dissolveKey, 1700)

    Canvas(modifier) {
        strike?.let { drawStrike(it, strikeClock.value, anchors, measurer) }
        enemyAct?.let { drawEnemyAct(it, enemyClock.value, anchors, enemyLook) }
        if (dissolveKey != null) drawDissolve(dissolveClock.value, anchors)
    }
}

// ---- Word attacks ------------------------------------------------------------------------

private fun powerColor(letter: StrikeLetter): Color = when {
    letter.star == StarKind.COMET -> Color(0xFFFF9A4D)
    letter.star == StarKind.MOON -> Color(0xFFDDE6FF)
    letter.star == StarKind.TIDE -> Color(0xFF7FC8FF)
    letter.star == StarKind.LIT -> Palette.Gold
    letter.power >= 5 -> Color(0xFFFF7AE0)
    letter.power >= 4 -> Color(0xFFFFA55C)
    letter.power >= 3 -> Palette.Gold
    letter.power >= 2 -> Palette.Teal
    else -> Color.White
}

private fun bezier(a: Offset, c: Offset, b: Offset, t: Float): Offset {
    val u = 1 - t
    return Offset(u * u * a.x + 2 * u * t * c.x + t * t * b.x, u * u * a.y + 2 * u * t * c.y + t * t * b.y)
}

/** Where glyph [i] is at progress [p] (0..1), including letter-specific paths. */
private fun DrawScope.glyphPos(letter: StrikeLetter, i: Int, start: Offset, end: Offset, p: Float): Offset {
    val dist = hypot(end.x - start.x, end.y - start.y)
    val lift = dist * 0.38f + (i % 3) * 14.dp.toPx()
    val control = Offset((start.x + end.x) / 2 + (if (i % 2 == 0) -1 else 1) * dist * 0.08f, min(start.y, end.y) - lift)
    val eased = p.pow(1.45f)
    var pos = bezier(start, control, end, eased)
    val dir = Offset(end.x - start.x, end.y - start.y) / (dist.coerceAtLeast(1f))
    val perp = Offset(-dir.y, dir.x)
    when (letter.letter) {
        'J' -> { // hook loop
            val r = 26.dp.toPx() * (1 - p)
            pos += Offset(cos(p * TAU * 1.5f) * r, sin(p * TAU * 1.5f) * r)
        }
        'W' -> pos += perp * (sin(p * TAU * 2.5f) * 22.dp.toPx() * (1 - p * 0.6f)) // wave ribbon
        else -> Unit
    }
    return pos
}

private fun DrawScope.drawGlyph(measurer: TextMeasurer, letter: StrikeLetter, pos: Offset, scale: Float, alpha: Float) {
    val color = powerColor(letter)
    val size = (22 + letter.power * 3).sp
    val glowR = (18 + letter.power * 5).dp.toPx() * scale
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.55f * alpha), Color.Transparent), center = pos, radius = glowR), radius = glowR, center = pos)
    val layout = measurer.measure(letter.face, TextStyle(fontSize = size, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif, color = Color.White))
    scale(scale, pivot = pos) {
        drawText(layout, color = Color.White, topLeft = pos - Offset(layout.size.width / 2f, layout.size.height / 2f), alpha = alpha)
    }
    when (letter.star) {
        StarKind.LIT -> drawCircle(Palette.Gold.copy(alpha = 0.8f * alpha), radius = glowR * 0.9f, center = pos, style = Stroke(width = 2.dp.toPx()))
        StarKind.MOON -> {
            val a = pos + Offset(glowR * 0.9f, -glowR * 0.4f)
            drawCircle(Color(0xFFE8EEFF).copy(alpha = alpha), radius = 7.dp.toPx(), center = a)
            drawCircle(Palette.Night.copy(alpha = alpha), radius = 6.dp.toPx(), center = a + Offset(3.dp.toPx(), -2.dp.toPx()))
        }
        else -> Unit
    }
}

private fun DrawScope.drawTrail(letter: StrikeLetter, i: Int, start: Offset, end: Offset, p: Float, seed: Int) {
    val color = powerColor(letter)
    val comet = letter.star == StarKind.COMET
    val steps = when {
        comet -> 18
        letter.power >= 4 -> 12
        letter.power >= 2 -> 8
        else -> 5
    }
    val span = if (comet) 0.32f else 0.18f
    val rnd = Random(seed)
    for (k in 1..steps) {
        val q = p - span * k / steps
        if (q <= 0f) break
        val at = glyphPos(letter, i, start, end, q)
        val fade = 1f - k / steps.toFloat()
        val r = (if (comet) 9f else 3f + letter.power) * fade
        when {
            letter.letter == 'F' -> { // flame trail
                val jitter = Offset((rnd.nextFloat() - 0.5f) * 10.dp.toPx(), (rnd.nextFloat() - 0.5f) * 10.dp.toPx())
                drawCircle(Color(0xFFFF7A3D).copy(alpha = 0.7f * fade), radius = (6 * fade + 2).dp.toPx(), center = at + jitter)
                drawCircle(Color(0xFFFFE36E).copy(alpha = 0.6f * fade), radius = (3 * fade + 1).dp.toPx(), center = at + jitter)
            }
            letter.star == StarKind.TIDE -> drawCircle(Color(0xFF7FC8FF).copy(alpha = 0.6f * fade), radius = r.dp.toPx(), center = at + Offset(0f, sin(k.toFloat()) * 6.dp.toPx()))
            letter.power >= 2 && k % 2 == 0 -> drawPath(starPath(at.x, at.y, r.dp.toPx() * 1.6f, r.dp.toPx() * 0.5f), color.copy(alpha = 0.8f * fade))
            else -> drawCircle(color.copy(alpha = 0.55f * fade), radius = r.dp.toPx(), center = at)
        }
    }
}

/** Jagged lightning from [a] to [b]. */
private fun DrawScope.drawBolt(a: Offset, b: Offset, seed: Int, alpha: Float, width: Float) {
    val rnd = Random(seed)
    val path = Path().apply {
        moveTo(a.x, a.y)
        val n = 7
        for (k in 1 until n) {
            val t = k / n.toFloat()
            val base = a + (b - a) * t
            lineTo(base.x + (rnd.nextFloat() - 0.5f) * 36.dp.toPx(), base.y + (rnd.nextFloat() - 0.5f) * 36.dp.toPx())
        }
        lineTo(b.x, b.y)
    }
    drawPath(path, Color(0xFFB9D7FF).copy(alpha = alpha * 0.5f), style = Stroke(width = width * 3, cap = StrokeCap.Round))
    drawPath(path, Color.White.copy(alpha = alpha), style = Stroke(width = width, cap = StrokeCap.Round))
}

/** Each rare letter's signature effect where it lands. [q] runs 0..1 over the effect. */
private fun DrawScope.drawLetterImpact(letter: StrikeLetter, at: Offset, q: Float, seed: Int) {
    val color = powerColor(letter)
    val a = 1f - q
    val r = (24 + letter.power * 7).dp.toPx()
    when (letter.letter) {
        'X' -> {
            val len = r * (0.4f + q)
            for (sign in listOf(-1f, 1f)) {
                drawLine(color.copy(alpha = a), at + Offset(-len, -len * sign), at + Offset(len, len * sign), strokeWidth = 6.dp.toPx() * a + 1, cap = StrokeCap.Round)
            }
        }
        'Q' -> rotate(q * 540f, pivot = at) {
            for (k in 0 until 3) {
                drawArc(color.copy(alpha = a), startAngle = k * 120f, sweepAngle = 80f, useCenter = false,
                    topLeft = at - Offset(r * (0.5f + q * 0.6f), r * (0.5f + q * 0.6f)),
                    size = androidx.compose.ui.geometry.Size(r * (1f + q * 1.2f), r * (1f + q * 1.2f)),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        'K' -> for (k in 0 until 10) {
            val ang = k * TAU / 10
            val d = Offset(cos(ang), sin(ang))
            drawLine(color.copy(alpha = a), at + d * (r * 0.3f), at + d * (r * (0.5f + q)), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        }
        'V' -> for (sign in listOf(-1f, 1f)) {
            val from = at + Offset(sign * r * 2.2f, -r * 2.2f) * (1f - q * 0.3f)
            drawLine(color.copy(alpha = a * 0.5f), from, at, strokeWidth = 12.dp.toPx() * a, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = a), from, at, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
        'Z' -> {
            drawCircle(Color.White.copy(alpha = 0.6f * a), radius = r * (0.6f + q), center = at)
            for (k in 0 until 4) {
                val ang = (seed % 7 + k * 1.7f)
                drawBolt(at, at + Offset(cos(ang), sin(ang)) * (r * 1.6f), seed + k, a, 2.dp.toPx())
            }
        }
        else -> drawCircle(color.copy(alpha = a), radius = r * (0.3f + q), center = at, style = Stroke(width = 3.dp.toPx() * a + 1))
    }
}

private fun DrawScope.drawStrike(e: StrikeEvent, t: Float, anchors: FxAnchors, measurer: TextMeasurer) {
    val enemy = anchors.enemy
    val heroTip = anchors.hero + Offset(anchors.heroSize * 0.3f, -anchors.heroSize * 0.32f)
    val impact = StrikeTiming.impactMs(e)
    val seed = (e.id % 100_000).toInt()

    // Letters in flight.
    e.letters.forEachIndexed { i, letter ->
        val start = anchors.wordLetters[i] ?: heroTip
        val jitter = Offset(((i * 37) % 40 - 20).dp.toPx(), ((i * 23) % 30 - 15).dp.toPx())
        val end = enemy + jitter
        val launch = StrikeTiming.launchMs(i)
        val arrive = StrikeTiming.arrivalMs(e, i)
        when {
            t < launch -> drawGlyph(measurer, letter, start, 1f + 0.15f * sin(t / 60f), 1f) // charging
            t < arrive -> {
                val p = (t - launch) / (arrive - launch)
                drawTrail(letter, i, start, end, p, seed + i)
                val pos = glyphPos(letter, i, start, end, p)
                if (letter.letter == 'Y' && p > 0.3f) { // splits in two and rejoins
                    val dir = (end - start) / hypot(end.x - start.x, end.y - start.y).coerceAtLeast(1f)
                    val perp = Offset(-dir.y, dir.x) * (sin((p - 0.3f) / 0.7f * PI.toFloat()) * 24.dp.toPx())
                    drawGlyph(measurer, letter, pos + perp, 0.75f, 0.9f)
                    drawGlyph(measurer, letter, pos - perp, 0.75f, 0.9f)
                } else {
                    drawGlyph(measurer, letter, pos, 1f + 0.25f * p, 1f)
                }
                if (letter.letter == 'Z' && p > 0.55f) drawBolt(pos, end, seed + i * 13 + (t / 60).toInt(), (p - 0.55f) / 0.45f, 2.5f.dp.toPx())
            }
            t < arrive + 380 -> drawLetterImpact(letter, end, (t - arrive) / 380f, seed + i)
        }
    }

    // The main impact.
    val tier = e.tier
    val dt = t - impact
    if (dt in 0f..900f) {
        val q = dt / 900f
        val rnd = Random(seed)
        val count = (10 + e.damage / 2).coerceAtMost(70)
        for (k in 0 until count) {
            val ang = rnd.nextFloat() * TAU
            val speed = (60 + rnd.nextFloat() * (80 + tier * 40)).dp.toPx()
            val d = Offset(cos(ang), sin(ang)) * (speed * (1 - (1 - q).pow(2)))
            val c = if (k % 3 == 0) Palette.GoldPale else if (k % 3 == 1) Palette.Gold else Color.White
            if (k % 4 == 0) drawPath(starPath(enemy.x + d.x, enemy.y + d.y, 7.dp.toPx() * (1 - q), 2.5f.dp.toPx() * (1 - q)), c.copy(alpha = 1 - q))
            else drawCircle(c.copy(alpha = 1 - q), radius = (2.5f + tier * 0.6f).dp.toPx() * (1 - q * 0.5f), center = enemy + d)
        }
        for (ring in 0..minOf(2, tier)) {
            val rq = ((dt - ring * 90) / 600f).coerceIn(0f, 1f)
            if (rq in 0.001f..0.999f) drawCircle(Color.White.copy(alpha = (1 - rq) * 0.7f), radius = (30 + tier * 22).dp.toPx() * rq * 2.2f, center = enemy, style = Stroke(width = (6 - ring * 1.5f).dp.toPx() * (1 - rq) + 1))
        }
        if (tier >= 4 && dt < 260) drawRect(Color.White.copy(alpha = 0.55f * (1 - dt / 260f)))
        // Hero-side effects of the word.
        if (e.wardGained > 0) drawCircle(Color(0xFFDDE6FF).copy(alpha = 0.7f * (1 - q)), radius = anchors.heroSize * (0.45f + 0.1f * q), center = anchors.hero, style = Stroke(width = 4.dp.toPx()))
        if (e.healed > 0) for (k in 0 until 8) {
            val x = anchors.hero.x + ((k * 29) % 60 - 30).dp.toPx()
            drawCircle(Palette.Mint.copy(alpha = 1 - q), radius = 4.dp.toPx(), center = Offset(x, anchors.hero.y - q * 90.dp.toPx() + k * 6))
        }
        if (e.tideSkips > 0) drawCircle(Color(0xFF7FC8FF).copy(alpha = 0.6f * (1 - q)), radius = anchors.enemySize * (0.3f + q), center = enemy, style = Stroke(width = 10.dp.toPx() * (1 - q)))
    }

    // Call-out.
    StrikeTiming.callout(e.tier)?.let { text ->
        val ct = t - impact - 80
        if (ct in 0f..1000f) {
            val pop = if (ct < 180) 0.4f + 0.8f * (ct / 180f) else 1.2f - 0.2f * ((ct - 180) / 820f)
            val alpha = if (ct > 750) 1f - (ct - 750) / 250f else 1f
            val layout = measurer.measure(text, TextStyle(fontSize = (24 + tier * 4).sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif))
            val at = enemy + Offset(0f, -anchors.enemySize * 0.3f)
            scale(pop, pivot = at) {
                drawText(layout, color = Palette.Ink, topLeft = at - Offset(layout.size.width / 2f - 3, layout.size.height / 2f - 3), alpha = alpha)
                drawText(layout, color = if (tier >= 4) Color(0xFFFFF1B0) else Palette.Gold, topLeft = at - Offset(layout.size.width / 2f, layout.size.height / 2f), alpha = alpha)
            }
        }
    }

    // Overkill: the grade's name stamps down under the call-out, with a burst in the forged star's color.
    e.grade?.let { grade ->
        val gt = t - impact - StrikeTiming.GRADE_DELAY_MS
        if (gt in 0f..StrikeTiming.GRADE_MS.toFloat()) {
            val q = gt / StrikeTiming.GRADE_MS
            val color = starColor(grade.star)
            val rq = (gt / 500f).coerceIn(0f, 1f)
            if (rq < 1f) {
                drawCircle(color.copy(alpha = 0.8f * (1 - rq)), radius = anchors.enemySize * (0.2f + 0.9f * rq), center = enemy, style = Stroke(width = 8.dp.toPx() * (1 - rq) + 1))
                for (k in 0 until 8 + grade.ordinal * 4) {
                    val ang = k * TAU / (8 + grade.ordinal * 4)
                    val d = Offset(cos(ang), sin(ang)) * (anchors.enemySize * (0.25f + 0.75f * rq))
                    drawPath(starPath(enemy.x + d.x, enemy.y + d.y, 6.dp.toPx() * (1 - rq), 2.dp.toPx() * (1 - rq)), color.copy(alpha = 1 - rq))
                }
            }
            val stamp = if (gt < 160) 1.8f - 0.8f * (gt / 160f) else 1f
            val alpha = if (q > 0.75f) 1f - (q - 0.75f) / 0.25f else 1f
            val title = measurer.measure(grade.label.uppercase(), TextStyle(fontSize = (22 + grade.ordinal * 3).sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif, letterSpacing = 3.sp))
            val sub = measurer.measure("overkill ✦ ${grade.star.label.lowercase()} tile forged", TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold))
            val at = enemy + Offset(0f, anchors.enemySize * 0.05f)
            scale(stamp, pivot = at) {
                drawText(title, color = Palette.Ink, topLeft = at - Offset(title.size.width / 2f - 3, title.size.height / 2f - 3), alpha = alpha)
                drawText(title, color = color, topLeft = at - Offset(title.size.width / 2f, title.size.height / 2f), alpha = alpha)
            }
            drawText(sub, color = Color.White, topLeft = at + Offset(-sub.size.width / 2f, title.size.height / 2f + 2.dp.toPx()), alpha = alpha * minOf(1f, gt / 250f))
        }
    }

    // Comet echoes: a second strike from the sky.
    e.echoes.forEachIndexed { j, dmg ->
        val start = impact + 250 + j * StrikeTiming.ECHO_MS
        val et = t - start
        val from = Offset(-40f, -40f)
        if (et in 0f..450f) {
            val p = et / 450f
            val pos = from + (enemy - from) * p
            for (k in 0 until 14) {
                val tp = (p - k * 0.025f).coerceAtLeast(0f)
                val tpos = from + (enemy - from) * tp
                drawCircle(Color(0xFFFF9A4D).copy(alpha = 0.6f * (1 - k / 14f)), radius = (10 - k * 0.5f).dp.toPx(), center = tpos)
            }
            drawCircle(Color.White, radius = 8.dp.toPx(), center = pos)
        } else if (et in 450f..900f) {
            val q = (et - 450) / 450f
            drawCircle(Color(0xFFFF9A4D).copy(alpha = 1 - q), radius = 70.dp.toPx() * q, center = enemy, style = Stroke(width = 6.dp.toPx() * (1 - q) + 1))
            val layout = measurer.measure("+$dmg", TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Black))
            drawText(layout, color = Color(0xFFFFC27A), topLeft = enemy + Offset(anchors.enemySize * 0.25f, -anchors.enemySize * 0.3f - q * 30.dp.toPx()), alpha = 1 - q)
        }
    }
}

// ---- Enemy moves -------------------------------------------------------------------------

private fun lookColor(look: EnemyLook): Color = when (look) {
    EnemyLook.WISP -> Color(0xFF9C7BFF)
    EnemyLook.MOTH -> Color(0xFFD9CFA0)
    EnemyLook.LURKER -> Color(0xFF6FD3C7)
    EnemyLook.OWL -> Color(0xFFFF8A3D)
    EnemyLook.JACKAL -> Color(0xFFFF7A3D)
    EnemyLook.KING -> Color(0xFFB48CFF)
    EnemyLook.REEDLING -> Color(0xFF7CB866)
    EnemyLook.BOG_LANTERN -> Color(0xFFB8FF9A)
    EnemyLook.MIRE_TOAD -> Color(0xFFC8C27A)
    EnemyLook.MARSH_MOTHER -> Color(0xFF8DB86A)
    EnemyLook.POCKET_IMP -> Color(0xFFD06A90)
    EnemyLook.WAX_WRAITH -> Color(0xFFBFD8FF)
    EnemyLook.CANDLEMONGER -> Color(0xFFFFE08A)
    EnemyLook.GRIST_GOLEM, EnemyLook.MILLSTONE_GIANT -> Color(0xFFFFB347)
    EnemyLook.SCARECROW -> Color(0xFFE0C46A)
    EnemyLook.MILL_WISP -> Color(0xFFEDE6D2)
    EnemyLook.EMBER_HARE, EnemyLook.CINDER_MATRIARCH, EnemyLook.SMOLDERING_HUSK -> Color(0xFFFF8A4D)
    EnemyLook.BARROW_SHADE -> Color(0xFFB8D0E8)
    EnemyLook.TOMB_BEETLE -> Color(0xFFB8E0A0)
    EnemyLook.THORNBACK -> Color(0xFFC0563B)
    EnemyLook.BARROWWIGHT -> Color(0xFF7FC4FF)
    EnemyLook.WICK -> Color(0xFFFFD27A)
    EnemyLook.NIGHT_OWLET, EnemyLook.MOONHORN -> Color(0xFFDDE6FF)
    EnemyLook.GORGE_ECHO, EnemyLook.GORGE_CHOIR -> Color(0xFFCDB0FF)
    EnemyLook.GATE_SENTINEL -> Color(0xFFFFB347)
    EnemyLook.DUSK_WARDEN -> Color(0xFFE8804A)
    EnemyLook.HUSH_BAT, EnemyLook.ANTLERED_HUSH -> Color(0xFFB8C8FF)
    EnemyLook.NIGHT_HERON -> Color(0xFFC8D0E0)
    EnemyLook.BRAMBLE_KNIGHT, EnemyLook.THORN_SOW, EnemyLook.BRIAR_DUKE -> Color(0xFFC05070)
    EnemyLook.GLOWCAP, EnemyLook.MYCELIAL_CROWN -> Color(0xFFB8F06A)
    EnemyLook.MINE_WIGHT, EnemyLook.FOREMAN -> Color(0xFFD08A4A)
    EnemyLook.FROST_LYNX, EnemyLook.RIMELING, EnemyLook.RIME_WIDOW -> Color(0xFFBDF4FF)
    EnemyLook.BELLRINGER, EnemyLook.BELL_BELOW -> Color(0xFF7FD4C4)
    EnemyLook.EEL -> Color(0xFFE0F07A)
    EnemyLook.MOTH_ACOLYTE, EnemyLook.MOTH_ABBESS -> Color(0xFFE8DCC0)
    EnemyLook.SPIRE_GARGOYLE -> Color(0xFFA8A8C0)
    EnemyLook.ROOK, EnemyLook.ROOK_PARLIAMENT -> Color(0xFF9A8AC8)
    EnemyLook.STILL_WATER, EnemyLook.STARLESS_LAKE -> Color(0xFF6FB4F0)
    EnemyLook.NIGHT_MOTHER -> Color(0xFF8A6AE8)
}

private fun hazardColor(move: EnemyMove): Color = when (move) {
    is EnemyMove.Hollow -> Color(0xFF6A5ACD)
    is EnemyMove.Root -> Palette.Vine
    is EnemyMove.Drift -> Palette.Drift
    is EnemyMove.Shroud -> Color(0xFFB0B4C8)
    is EnemyMove.Thorn -> Color(0xFFC0563B)
    is EnemyMove.Scorch -> Color(0xFFFF8A4D)
    is EnemyMove.Daze -> Color(0xFFCDB0FF)
    is EnemyMove.Snuff -> Color(0xFF6A6478)
    is EnemyMove.Mute -> Color(0xFFB8C8FF)
    is EnemyMove.Blight -> Color(0xFFB8D060)
    is EnemyMove.Tether -> Color(0xFF4FC3F7)
    is EnemyMove.Barbs -> Color(0xFFC05070)
    is EnemyMove.Babble -> Color(0xFFCDB0FF)
    is EnemyMove.Pilfer -> Color(0xFFFFD36B)
    else -> Color.White
}

private fun DrawScope.drawEnemyAct(e: EnemyEvent, t: Float, anchors: FxAnchors, look: EnemyLook) {
    val timing = EnemyTiming.of(e.move)
    val hero = anchors.hero
    val enemy = anchors.enemy
    val color = lookColor(look)
    when (val move = e.move) {
        is EnemyMove.Strike, is EnemyMove.Flurry -> EnemyTiming.hitTimes(move, timing).forEachIndexed { k, hitAt ->
            val q = (t - hitAt) / 260f
            if (q in 0f..1f) {
                val r = anchors.heroSize * 0.42f
                val start = if (k % 2 == 0) 200f else 330f
                drawArc(color.copy(alpha = 1 - q), startAngle = start + q * 40, sweepAngle = 110f * minOf(1f, q * 2.5f), useCenter = false,
                    topLeft = hero - Offset(r, r), size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                    style = Stroke(width = 9.dp.toPx() * (1 - q) + 2, cap = StrokeCap.Round))
                drawCircle(Color(0xFFFF6B7A).copy(alpha = 0.35f * (1 - q)), radius = r * 1.2f, center = hero)
            }
        }
        is EnemyMove.Brace -> {
            val q = (t / timing.totalMs).coerceIn(0f, 1f)
            val pulse = 1f + 0.06f * sin(t / 70f)
            val r = anchors.enemySize * 0.5f * pulse
            val hex = Path().apply {
                for (k in 0..6) {
                    val ang = k * TAU / 6 - TAU / 4
                    val p = enemy + Offset(cos(ang), sin(ang)) * r
                    if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
            }
            val alpha = if (q < 0.3f) q / 0.3f else 1f - (q - 0.3f) / 0.7f * 0.6f
            drawPath(hex, Color(0xFFB9D7FF).copy(alpha = 0.18f * alpha))
            drawPath(hex, Color(0xFFDDE6FF).copy(alpha = alpha), style = Stroke(width = 3.dp.toPx()))
        }
        is EnemyMove.Siphon -> for (k in 0 until 16) {
            val p = ((t - 250 - k * 45) / 650f)
            if (p in 0f..1f) {
                val ctrl = Offset((hero.x + enemy.x) / 2, minOf(hero.y, enemy.y) - 60.dp.toPx() - (k % 3) * 12.dp.toPx())
                val pos = bezier(hero, ctrl, enemy, p)
                drawCircle(Color(0xFFFF6B7A).copy(alpha = 1 - p * 0.5f), radius = (5 - p * 2).dp.toPx(), center = pos)
            }
        }
        else -> {
            val hc = hazardColor(move)
            e.targets.forEachIndexed { k, slot ->
                val target = anchors.slots[slot] ?: return@forEachIndexed
                val launch = 200 + k * 90
                val p = (t - launch) / (timing.impactMs - launch).toFloat()
                if (p in 0f..1f) {
                    val ctrl = Offset((enemy.x + target.x) / 2 + (k - 1) * 60.dp.toPx(), minOf(enemy.y, target.y) - 40.dp.toPx())
                    val pos = bezier(enemy, ctrl, target, p.pow(1.3f))
                    for (s in 1..6) {
                        val tp = (p - s * 0.03f).coerceAtLeast(0f)
                        drawCircle(hc.copy(alpha = 0.5f * (1 - s / 6f)), radius = (7 - s).dp.toPx(), center = bezier(enemy, ctrl, target, tp.pow(1.3f)))
                    }
                    drawCircle(hc, radius = 8.dp.toPx(), center = pos)
                } else if (p > 1f) {
                    val q = ((t - timing.impactMs) / 350f).coerceIn(0f, 1f)
                    if (q < 1f) drawCircle(hc.copy(alpha = 1 - q), radius = 40.dp.toPx() * q, center = target, style = Stroke(width = 5.dp.toPx() * (1 - q) + 1))
                }
            }
        }
    }
}

/** A defeated enemy breaks into rising motes of light. */
private fun DrawScope.drawDissolve(t: Float, anchors: FxAnchors) {
    val q = (t / 1700f).coerceIn(0f, 1f)
    val rnd = Random(7)
    for (k in 0 until 48) {
        val delay = rnd.nextFloat() * 0.4f
        val p = ((q - delay) / 0.6f).coerceIn(0f, 1f)
        if (p <= 0f || p >= 1f) continue
        val sx = (rnd.nextFloat() - 0.5f) * anchors.enemySize * 0.7f
        val sy = (rnd.nextFloat() - 0.3f) * anchors.enemySize * 0.7f
        val pos = anchors.enemy + Offset(sx + sin(p * 6 + k) * 10.dp.toPx(), sy - p * 140.dp.toPx())
        val c = if (k % 3 == 0) Palette.Gold else Palette.GoldPale
        if (k % 4 == 0) drawPath(starPath(pos.x, pos.y, 6.dp.toPx() * (1 - p), 2.dp.toPx() * (1 - p)), c.copy(alpha = 1 - p))
        else drawCircle(c.copy(alpha = 1 - p), radius = 3.dp.toPx() * (1 - p * 0.5f), center = pos)
    }
    if (q < 0.3f) drawCircle(Color.White.copy(alpha = 0.5f * (1 - q / 0.3f)), radius = anchors.enemySize * (0.3f + q), center = anchors.enemy)
    // A new star rises into the sky once the enemy is gone.
    if (q > 0.55f) {
        val p = (q - 0.55f) / 0.45f
        val at = anchors.enemy + Offset(0f, -anchors.enemySize * 0.4f - p * anchors.enemySize * 0.6f)
        val r = 16.dp.toPx() * (0.5f + p)
        drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.7f * p), Color.Transparent), center = at, radius = r * 3), radius = r * 3, center = at)
        drawPath(starPath(at.x, at.y, r, r * 0.35f), Palette.GoldPale.copy(alpha = p))
    }
    if (abs(q - 1f) < 0.001f) Unit
}

/** The color each star kind is known by, shared by tiles, hints and effects. */
fun starColor(kind: StarKind): Color = when (kind) {
    StarKind.LIT -> com.starwright.game.ui.info.KeyColors.Lit
    StarKind.MOON -> com.starwright.game.ui.info.KeyColors.Moon
    StarKind.TIDE -> com.starwright.game.ui.info.KeyColors.Tide
    StarKind.COMET -> com.starwright.game.ui.info.KeyColors.Comet
    StarKind.KINDLED -> com.starwright.game.ui.info.KeyColors.Kindled
    StarKind.FROST -> com.starwright.game.ui.info.KeyColors.Frost
    StarKind.DEW -> com.starwright.game.ui.info.KeyColors.Dew
}
