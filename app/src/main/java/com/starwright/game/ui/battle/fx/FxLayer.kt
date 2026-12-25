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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.starwright.game.ui.info.KeyColors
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
fun rememberFxClock(key: Any?, durationMs: Int, impact: Int = 0, slow: Int = 0, enemy: EnemyTiming? = null): State<Float> {
    val anim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        if (key != null) {
            anim.snapTo(0f)
            suspend fun reach(ms: Int, time: Int) = anim.animateTo(ms.toFloat(), tween(time, easing = LinearEasing))
            when {
                enemy != null -> {
                    reach(enemy.impactMs, enemy.windupMs)
                    reach(enemy.totalMs, enemy.durationMs - enemy.windupMs)
                }
                slow > 0 -> {
                    reach(impact, impact)
                    reach(impact + 130, slow + 130)
                    reach(durationMs - slow, durationMs - slow - impact - 130)
                }
                else -> reach(durationMs, durationMs)
            }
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
    /** The beaten foe is a star now, and stays where the dissolve left it. */
    starUp: Boolean = false,
    /** A companion's turn, or Lantern Oil at work. */
    aid: AidEvent? = null,
) {
    val measurer = rememberTextMeasurer()
    val strikeClock = rememberFxClock(strike?.id, strike?.let { StrikeTiming.totalMs(it) } ?: 0, strike?.let { StrikeTiming.impactMs(it) } ?: 0, strike?.let { StrikeTiming.slowMs(it) } ?: 0)
    val enemyClock = rememberFxClock(enemyAct?.id, enemyAct?.let { EnemyTiming.of(it.move).totalMs } ?: 0, enemy = enemyAct?.let { EnemyTiming.of(it.move) })
    val aidClock = rememberFxClock(aid?.id, AidTiming.TOTAL_MS)
    val dissolveClock = rememberFxClock(dissolveKey, 1700)
    val twinkle = if (starUp) com.starwright.game.ui.art.rememberIdlePhase() else 0f

    Canvas(modifier) {
        strike?.let { drawStrike(it, strikeClock.value, anchors, measurer) }
        enemyAct?.let { drawEnemyAct(it, enemyClock.value, anchors, enemyLook) }
        aid?.let { drawAid(it, aidClock.value, anchors, measurer) }
        if (dissolveKey != null) drawDissolve(dissolveClock.value, anchors)
        else if (starUp && anchors.enemySize > 0f) drawNewStar(1f, anchors, 1f + 0.08f * sin(twinkle * TAU))
    }
}

// ---- Word attacks ------------------------------------------------------------------------

private fun powerColor(letter: StrikeLetter): Color = when {
    letter.star == StarKind.AURORA -> KeyColors.Aurora
    letter.star == StarKind.METEOR -> Color(0xFFFF9A4D)
    letter.star == StarKind.HALO -> Color(0xFFDDE6FF)
    letter.star == StarKind.MOON -> Color(0xFF7FC8FF)
    letter.star == StarKind.STAR -> Palette.Gold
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
        StarKind.STAR -> drawCircle(Palette.Gold.copy(alpha = 0.8f * alpha), radius = glowR * 0.9f, center = pos, style = Stroke(width = 2.dp.toPx()))
        StarKind.HALO -> {
            val a = pos + Offset(glowR * 0.9f, -glowR * 0.4f)
            drawCircle(Color(0xFFE8EEFF).copy(alpha = alpha), radius = 7.dp.toPx(), center = a)
            drawCircle(Palette.Night.copy(alpha = alpha), radius = 6.dp.toPx(), center = a + Offset(3.dp.toPx(), -2.dp.toPx()))
        }
        else -> Unit
    }
}

private fun DrawScope.drawTrail(letter: StrikeLetter, i: Int, start: Offset, end: Offset, p: Float, seed: Int) {
    val color = powerColor(letter)
    val meteor = letter.star == StarKind.METEOR
    val steps = when {
        meteor -> 18
        letter.power >= 4 -> 12
        letter.power >= 2 -> 8
        else -> 5
    }
    val span = if (meteor) 0.32f else 0.18f
    val rnd = Random(seed)
    for (k in 1..steps) {
        val q = p - span * k / steps
        if (q <= 0f) break
        val at = glyphPos(letter, i, start, end, q)
        val fade = 1f - k / steps.toFloat()
        val r = (if (meteor) 9f else 3f + letter.power) * fade
        when {
            letter.letter == 'F' -> { // flame trail
                val jitter = Offset((rnd.nextFloat() - 0.5f) * 10.dp.toPx(), (rnd.nextFloat() - 0.5f) * 10.dp.toPx())
                drawCircle(Color(0xFFFF7A3D).copy(alpha = 0.7f * fade), radius = (6 * fade + 2).dp.toPx(), center = at + jitter)
                drawCircle(Color(0xFFFFE36E).copy(alpha = 0.6f * fade), radius = (3 * fade + 1).dp.toPx(), center = at + jitter)
            }
            letter.star == StarKind.MOON -> drawCircle(Color(0xFF7FC8FF).copy(alpha = 0.6f * fade), radius = r.dp.toPx(), center = at + Offset(0f, sin(k.toFloat()) * 6.dp.toPx()))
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
    val impact = StrikeTiming.impactMs(e)

    // The hits themselves (rings, stars, sparks, the foe's reel and the stage's shake and flash) are drawn by Wren's rig
    // with the cast. Sizes here follow the foe on screen and the design canvas's scale.
    val dt = t - impact
    val big = 1.25f * (anchors.enemySize / 136.dp.toPx()).coerceIn(1f, 2f)
    if (dt in 0f..900f && e.letters.any { it.star == StarKind.MOON }) {
        val q = dt / 900f
        drawCircle(Color(0xFF7FC8FF).copy(alpha = 0.6f * (1 - q)), radius = anchors.enemySize * (0.3f + q), center = enemy, style = Stroke(width = 10.dp.toPx() * (1 - q)))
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
            val title = measurer.measure(if (grade.ordinal >= 2) "DECIMATED" else "VANQUISHED", TextStyle(fontSize = (22 + grade.ordinal * 3).sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif, letterSpacing = 3.sp))
            val sub = measurer.measure("overkill ✦ ${grade.star.label.lowercase()} tile forged", TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold))
            val at = enemy + Offset(0f, anchors.enemySize * 0.05f)
            scale(stamp, pivot = at) {
                drawText(title, color = Palette.Ink, topLeft = at - Offset(title.size.width / 2f - 3, title.size.height / 2f - 3), alpha = alpha)
                drawText(title, color = color, topLeft = at - Offset(title.size.width / 2f, title.size.height / 2f), alpha = alpha)
            }
            drawText(sub, color = Color.White, topLeft = at + Offset(-sub.size.width / 2f, title.size.height / 2f + 2.dp.toPx()), alpha = alpha * minOf(1f, gt / 250f))
        }
    }

    // A lone kind of star plays its signature over the foe with the impact. Two or more kinds fuse in pairs and play in
    // turn (a kind left over plays its signature in its turn); the fusions draw their own over pass here, and the
    // stage draws what goes behind the combatants.
    val beats = StarBeats.beats(e)
    if (beats.isEmpty()) drawSignatures(StarBeats.kinds(e), t - impact, anchors, big, e.tier)
    else {
        beats.filter { it.kind == StarBeats.Kind.SINGLE }.forEach { drawSignatures(it.ids, t - it.t0, anchors, big, e.tier) }
        drawStarBeats(e, t, anchors, behind = false)
    }

    // Meteor echoes: a star glints in the sky over the foe, then streaks down for a second hit. A meteor in a fusion
    // strikes in the fusion instead, and its damage shows when it lands.
    val fusedMeteor = StarBeats.meteorMs(e)
    e.echoes.forEachIndexed { j, dmg ->
        if (j == 0 && fusedMeteor != null) {
            val q = (t - fusedMeteor) / 900f
            if (q in 0f..1f) {
                val layout = measurer.measure("+$dmg", TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Black))
                drawText(layout, color = Color(0xFFBFF6FF), topLeft = enemy + Offset(anchors.enemySize * 0.25f, -anchors.enemySize * 0.3f - q * 30.dp.toPx()), alpha = minOf(1f, (1 - q) * 3))
            }
            return@forEachIndexed
        }
        val start = impact + 250 + j * StrikeTiming.ECHO_MS
        val et = t - start
        val from = Offset(enemy.x - anchors.enemySize * 0.9f, (anchors.scene.top + 24.dp.toPx()).coerceAtLeast(0f))
        val gt = et + 250f
        if (gt in 0f..300f) {
            val g = gt / 300f
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.8f * g), Color.Transparent), center = from, radius = 22.dp.toPx() * g), radius = 22.dp.toPx() * g, center = from)
            drawPath(starPath(from.x, from.y, 12.dp.toPx() * g, 3.dp.toPx() * g, spin = g * 2f), Color.White.copy(alpha = g))
        }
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
    is EnemyMove.Shadow -> Color(0xFF8A7AC8)
    is EnemyMove.Lure -> Color(0xFFFF7AA8)
    is EnemyMove.Rime -> Color(0xFFA8E4FF)
    is EnemyMove.Freeze -> Color(0xFFD6F2FF)
    is EnemyMove.Thorn -> Color(0xFFC0563B)
    is EnemyMove.Smoulder, is EnemyMove.Scorch -> Color(0xFFFF8A4D)
    is EnemyMove.Daze -> Color(0xFFCDB0FF)
    is EnemyMove.Snuff -> Color(0xFF6A6478)
    is EnemyMove.Mute -> Color(0xFFB8C8FF)
    is EnemyMove.Blight -> Color(0xFFB8D060)
    is EnemyMove.Barbs -> Color(0xFFC05070)
    is EnemyMove.Babble -> Color(0xFFCDB0FF)
    is EnemyMove.Pilfer -> Color(0xFFFFD36B)
    is EnemyMove.Venom -> Color(0xFF9BE84F)
    is EnemyMove.Wound -> Color(0xFFFF4D5E)
    is EnemyMove.Hex -> Color(0xFFE06ACB)
    is EnemyMove.Wilt -> Color(0xFFB59A7E)
    is EnemyMove.Wildfire -> Color(0xFFFF6A24)
    is EnemyMove.Reflect -> Color(0xFF9CC8FF)
    is EnemyMove.Stasis -> Color(0xFFB9A8F0)
    is EnemyMove.Stun -> Color(0xFFFFD98A)
    EnemyMove.Petrify -> Color(0xFFB4B2AC)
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
        is EnemyMove.Venom -> for (k in 0 until 9) {
            // Green drops arc over and splash.
            val p = (t - 260 - k * 40) / (timing.impactMs - 580f)
            val c = hazardColor(move)
            if (p in 0f..1f) {
                val ctrl = Offset((hero.x + enemy.x) / 2, minOf(hero.y, enemy.y) - (30 + k % 3 * 18).dp.toPx())
                val at = bezier(enemy, ctrl, hero + Offset((k % 3 - 1) * 12.dp.toPx(), 0f), p)
                drawCircle(c.copy(alpha = .3f), radius = 9.dp.toPx(), center = at)
                drawCircle(c, radius = (5 - k % 3).dp.toPx(), center = at)
            }
            val q = (t - timing.impactMs - k * 25) / 420f
            if (q in 0f..1f) {
                val a = TAU * (k + .5f) / 18 + TAU / 2
                drawCircle(c.copy(alpha = 1 - q), radius = 4.dp.toPx() * (1 - q), center = hero + Offset(cos(a) * 46.dp.toPx() * q, sin(a) * 40.dp.toPx() * q + 46.dp.toPx() * q * q))
            }
        }
        is EnemyMove.Wound -> {
            // Two crossing cuts that open and stay red a moment.
            val r = anchors.heroSize * .36f
            for (k in 0..1) {
                val q = (t - timing.impactMs + 120 - k * 130) / 520f
                if (q !in 0f..1f) continue
                val dir = if (k == 0) Offset(.8f, .6f) else Offset(-.8f, .6f)
                val from = hero - dir * r; val to = hero - dir * r + dir * (2 * r * minOf(1f, q * 4))
                val fade = 1 - q * q
                drawLine(Color(0xFFFF4D5E).copy(alpha = .5f * fade), from, to, strokeWidth = 13.dp.toPx() * fade, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = fade), from, to, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        is EnemyMove.Reflect -> {
            // Panes fly in and lock round the enemy, each with a glint.
            repeat(move.panes) { i ->
                val p = ((t - 120 - i * 140) / 420f).coerceIn(0f, 1f)
                val out = 1 - ((t - timing.impactMs) / 380f).coerceIn(0f, 1f)
                if (p <= 0f || out <= 0f) return@repeat
                val a = i * TAU / move.panes - TAU / 4
                val at = enemy + Offset(cos(a), sin(a)) * (anchors.enemySize * (.42f + .9f * (1 - p)))
                val s = anchors.enemySize * .16f
                val pane = Path().apply { moveTo(at.x, at.y - s); lineTo(at.x + s * .55f, at.y); lineTo(at.x, at.y + s); lineTo(at.x - s * .55f, at.y); close() }
                drawPath(pane, Color(0xFF9CC8FF).copy(alpha = .5f * p * out))
                drawPath(pane, Color.White.copy(alpha = p * out), style = Stroke(width = 2.dp.toPx()))
                val glint = 1 - kotlin.math.abs(t - 540 - i * 140) / 160f
                if (glint > 0) drawPath(starPath(at.x, at.y, s * glint, s * .2f * glint), Color.White)
            }
        }
        is EnemyMove.Stasis -> {
            // A clock face closes on Wren and its hands run down.
            val p = ((t - 200) / (timing.impactMs - 200f)).coerceIn(0f, 1f)
            val out = 1 - ((t - timing.impactMs) / 400f).coerceIn(0f, 1f)
            val c = hazardColor(move)
            if (p > 0f && out > 0f) {
                val r = anchors.heroSize * (.95f - .45f * p)
                drawCircle(c.copy(alpha = .14f * p * out), radius = r, center = hero)
                drawCircle(c.copy(alpha = p * out), radius = r, center = hero, style = Stroke(width = 2.5.dp.toPx()))
                repeat(12) { i ->
                    val a = i * TAU / 12
                    drawLine(c.copy(alpha = p * out), hero + Offset(cos(a), sin(a)) * (r * .86f), hero + Offset(cos(a), sin(a)) * r, strokeWidth = 2.dp.toPx())
                }
                val spin = (1 - (1 - p) * (1 - p)) * TAU * 1.5f
                drawLine(Color.White.copy(alpha = p * out), hero, hero + Offset(sin(spin), -cos(spin)) * (r * .7f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = p * out), hero, hero + Offset(sin(spin / 6), -cos(spin / 6)) * (r * .45f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        is EnemyMove.Stun -> {
            // One heavy star-shaped blow, then two rings.
            val q = (t - timing.impactMs + 80) / 620f
            if (q in 0f..1f) {
                val r = anchors.heroSize * .62f * minOf(1f, q * 4)
                drawPath(starPath(hero.x, hero.y, r, r * .42f), Color(0xFFFFE9A8).copy(alpha = (1 - q) * .85f))
                drawPath(starPath(hero.x, hero.y, r * .6f, r * .26f), Color.White.copy(alpha = 1 - q))
                for (k in 0..1) drawCircle(hazardColor(move).copy(alpha = 1 - q), radius = r * (.8f + k * .4f + q * .5f), center = hero, style = Stroke(width = 4.dp.toPx() * (1 - q) + 1))
            }
        }
        EnemyMove.Petrify -> {
            // A grey stare crosses the stage; dust climbs where it lands.
            val c = hazardColor(move)
            val p = ((t - 250) / (timing.impactMs - 250f)).coerceIn(0f, 1f)
            val out = 1 - ((t - timing.impactMs) / 400f).coerceIn(0f, 1f)
            if (p > 0f && out > 0f) {
                val from = enemy - Offset(0f, anchors.enemySize * .18f)
                val tip = from + (hero - from) * p
                val wide = anchors.heroSize * .5f * p
                drawPath(Path().apply { moveTo(from.x, from.y); lineTo(tip.x, tip.y - wide); lineTo(tip.x, tip.y + wide); close() },
                    Brush.linearGradient(listOf(Color.White.copy(alpha = .6f * out), c.copy(alpha = .35f * out)), from, tip))
            }
            for (k in 0 until 14) {
                val q = (t - timing.impactMs + 200 - k * 28) / 560f
                if (q !in 0f..1f) continue
                val x = hero.x + ((k * 37 % 80) - 40).dp.toPx() * .8f
                val y = hero.y + anchors.heroSize * (.5f - q)
                val s = (3 + k % 3 * 2).dp.toPx() * (1 - q * .5f)
                drawPath(Path().apply { moveTo(x, y - s); lineTo(x + s, y); lineTo(x + s * .3f, y + s); lineTo(x - s, y + s * .3f); close() }, c.copy(alpha = 1 - q))
            }
        }
        is EnemyMove.Hex -> e.targets.forEachIndexed { k, slot ->
            // Each letter is marked by a triangle that spins down onto it.
            val target = anchors.slots[slot] ?: return@forEachIndexed
            val c = hazardColor(move)
            val p = ((t - 200 - k * 120) / (timing.impactMs - 320f)).coerceIn(0f, 1f)
            val out = 1 - ((t - timing.impactMs) / 380f).coerceIn(0f, 1f)
            if (p <= 0f || out <= 0f) return@forEachIndexed
            val at = bezier(enemy, Offset((enemy.x + target.x) / 2, minOf(enemy.y, target.y) - 50.dp.toPx()), target, p)
            val r = (14 + 26 * p).dp.toPx()
            for (flip in 0..1) {
                val tri = Path().apply {
                    for (j in 0..2) {
                        val a = j * TAU / 3 + flip * TAU / 6 + (1 - p) * 9f
                        val v = at + Offset(cos(a), sin(a)) * r
                        if (j == 0) moveTo(v.x, v.y) else lineTo(v.x, v.y)
                    }
                    close()
                }
                drawPath(tri, c.copy(alpha = out), style = Stroke(width = 2.5.dp.toPx()))
            }
            drawCircle(Color.White.copy(alpha = out), radius = 3.dp.toPx(), center = at)
        }
        is EnemyMove.Wilt -> e.targets.forEachIndexed { k, slot ->
            // Dead petals drift down onto the letter.
            val target = anchors.slots[slot] ?: return@forEachIndexed
            repeat(7) { i ->
                val p = (t - 180 - k * 80 - i * 45) / (timing.impactMs - 380f)
                if (p !in 0f..1.25f) return@repeat
                val q = minOf(1f, p)
                val at = bezier(enemy, Offset((enemy.x + target.x) / 2, minOf(enemy.y, target.y) - 30.dp.toPx()), target, q) +
                    Offset(sin(q * 9 + i) * 16.dp.toPx() * (1.2f - q), cos(q * 7 + i) * 9.dp.toPx())
                rotate(q * 400 + i * 50, at) {
                    drawOval(hazardColor(move).copy(alpha = if (p > 1f) (1.25f - p) * 4 else 1f), at - Offset(6.dp.toPx(), 3.dp.toPx()),
                        androidx.compose.ui.geometry.Size(12.dp.toPx(), 6.dp.toPx()))
                }
            }
        }
        is EnemyMove.Wildfire -> e.targets.forEachIndexed { k, slot ->
            // It falls from above and splashes flame along the row.
            val target = anchors.slots[slot] ?: return@forEachIndexed
            val p = (t - 350 - k * 90) / (timing.impactMs - 350f - k * 90)
            if (p in 0f..1f) {
                val from = Offset(target.x + 70.dp.toPx(), anchors.stageTop)
                val eased = p * p
                for (s in 0..9) {
                    val tp = (eased - s * .035f).coerceAtLeast(0f)
                    val at = from + (target - from) * tp
                    drawCircle((if (s < 3) Color(0xFFFFE27A) else hazardColor(move)).copy(alpha = 1 - s / 10f), radius = (12 - s).dp.toPx(), center = at)
                }
            }
            val q = (t - timing.impactMs) / 420f
            if (q in 0f..1f) for (i in -3..3) {
                val at = target + Offset(i * 17.dp.toPx() * minOf(1f, q * 2.5f), 0f)
                val h = 34.dp.toPx() * (1 - q) * (1.1f - .2f * kotlin.math.abs(i))
                drawLine(hazardColor(move).copy(alpha = 1 - q), at, at - Offset(0f, h), strokeWidth = 8.dp.toPx() * (1 - q) + 1, cap = StrokeCap.Round)
                drawLine(Color(0xFFFFE27A).copy(alpha = 1 - q), at, at - Offset(0f, h * .5f), strokeWidth = 4.dp.toPx() * (1 - q) + 1, cap = StrokeCap.Round)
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
/** The new star's 0.6 seconds within the dissolve: when it sets off, how long it climbs, and its ping. */
private const val STAR_AT_MS = 940f
private const val STAR_RISE_MS = 300f
private const val STAR_PING_MS = 300f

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
    // It shoots up, stops dead and pings once.
    val rise = (t - STAR_AT_MS) / STAR_RISE_MS
    if (rise > 0f) {
        val at = drawNewStar(1f - (1f - rise.coerceAtMost(1f)).pow(3), anchors)
        val ping = (t - STAR_AT_MS - STAR_RISE_MS) / STAR_PING_MS
        if (ping in 0f..1f) {
            val r = 16.dp.toPx() * (1.5f + 3f * ping)
            drawCircle(Palette.GoldPale.copy(alpha = 1f - ping), radius = r, center = at, style = Stroke(width = 3.dp.toPx() * (1f - ping) + 1f))
            for (k in 0 until 4) {
                val d = Offset(cos(k * TAU / 4), sin(k * TAU / 4))
                drawLine(Color.White.copy(alpha = 1f - ping), at + d * (r * 0.7f), at + d * (r * 1.3f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

/** Where the new star is, [p] of the way up. */
internal fun androidx.compose.ui.unit.Density.newStarAt(anchors: FxAnchors, p: Float = 1f): Offset {
    val from = anchors.enemy.y - anchors.enemySize * 0.4f
    val top = maxOf(anchors.enemy.y - anchors.enemySize, anchors.stageTop + (46 + 16 * (0.5f + p)).dp.toPx())
    return Offset(anchors.enemy.x, from + (top - from) * p)
}

/** The new star, [p] of the way up from the foe to its place overhead, kept below the names and health bars. */
private fun DrawScope.drawNewStar(p: Float, anchors: FxAnchors, glow: Float = 1f): Offset {
    val r = 16.dp.toPx() * (0.5f + p)
    val at = newStarAt(anchors, p)
    val halo = r * 3 * glow
    drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.7f * p), Color.Transparent), center = at, radius = halo), radius = halo, center = at)
    drawPath(starPath(at.x, at.y, r * glow, r * glow * 0.35f), Palette.GoldPale.copy(alpha = p))
    return at
}

/** The color each star kind is known by, shared by tiles, hints and effects. */
fun starColor(kind: StarKind): Color = when (kind) {
    StarKind.STAR -> com.starwright.game.ui.info.KeyColors.Star
    StarKind.HALO -> com.starwright.game.ui.info.KeyColors.Halo
    StarKind.MOON -> com.starwright.game.ui.info.KeyColors.Moon
    StarKind.METEOR -> com.starwright.game.ui.info.KeyColors.Meteor
    StarKind.FLARE -> com.starwright.game.ui.info.KeyColors.Flare
    StarKind.COMET -> com.starwright.game.ui.info.KeyColors.Comet
    StarKind.AURORA -> KeyColors.Aurora
    StarKind.NEBULA -> com.starwright.game.ui.info.KeyColors.Nebula
}

// ---- Celestial tile signatures ------------------------------------------------------------------

/**
 * What each kind of celestial tile does over the foe once the word lands ([d] is ms since the impact), after the attack
 * board's signatures: Star flares into a second sun, Halo sends a crescent back to ward Wren, Moon rolls a wave over
 * the foe, Flare sets it alight, Comet locks it in ice that shatters, and Nebula carries a drop back to heal Wren.
 * The Meteor's second strike is drawn with the echoes.
 */
private fun DrawScope.drawSignatures(kinds: List<StarKind>, d: Float, anchors: FxAnchors, big: Float, tier: Int) {
    if (d < 0f || d > StrikeTiming.SIGNATURE_MS) return
    if (kinds.isEmpty()) return
    val foe = anchors.enemy
    val size = anchors.enemySize.coerceAtLeast(80.dp.toPx())
    val ground = foe.y + size * 0.46f
    val hero = anchors.hero
    kinds.forEach { kind ->
        when (kind) {
            StarKind.STAR -> {
                // Light pours in from every side, then flares into a second sun, bigger at every strength.
                val pour = (d / 450f).coerceIn(0f, 1f)
                if (pour < 1f) for (k in 0 until 12) {
                    val a = k * TAU / 12 + 0.3f
                    val r1 = size * (1.25f - pour)
                    val dir = Offset(cos(a), sin(a))
                    drawLine(Palette.GoldPale.copy(alpha = 0.85f * (1 - pour * 0.4f)), foe + dir * r1, foe + dir * (r1 - size * 0.32f).coerceAtLeast(0f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                }
                val f = ((d - 380f) / 820f).coerceIn(0f, 1f)
                if (f > 0f && f < 1f) {
                    val r = size * (0.32f + 0.07f * tier) * (0.4f + 0.6f * sin(f * PI.toFloat() / 2))
                    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 1 - f), Palette.Gold.copy(alpha = 0.8f * (1 - f)), Color.Transparent), center = foe, radius = r * 1.6f), radius = r * 1.6f, center = foe)
                    drawPath(starPath(foe.x, foe.y, r * 0.55f, r * 0.2f, spin = f), Palette.GoldPale.copy(alpha = 1 - f))
                }
            }
            StarKind.HALO -> {
                // A silver crescent flies back from the foe and closes into a ward around Wren.
                val fly = ((d - 150f) / 650f).coerceIn(0f, 1f)
                val close = ((d - 800f) / 450f).coerceIn(0f, 1f)
                if (fly > 0f && fly < 1f) {
                    val ctrl = Offset((foe.x + hero.x) / 2, minOf(foe.y, hero.y) - size * 0.7f)
                    drawCrescent(bezier(foe, ctrl, hero, fly), 16.dp.toPx() * big, KeyColors.Halo, 1f, fly * 6f)
                }
                if (close > 0f && close < 1f) {
                    val hr = anchors.heroSize * (0.62f - 0.1f * close)
                    drawOval(KeyColors.Halo.copy(alpha = 0.8f * (1 - close)), topLeft = hero - Offset(hr * 0.75f, hr), size = Size(hr * 1.5f, hr * 2f), style = Stroke(width = 3.dp.toPx()))
                }
            }
            StarKind.MOON -> {
                // A wave rolls in, crashes over the foe in spray, softening its attacks.
                val roll = (d / 650f).coerceIn(0f, 1f)
                if (roll < 1f) {
                    val front = foe.x - size * 1.4f + size * 1.6f * roll
                    val h = size * (0.35f + 0.55f * sin(roll * PI.toFloat()))
                    val wave = Path().apply {
                        moveTo(front - size * 1.2f, ground)
                        quadraticTo(front - size * 0.5f, ground - h * 0.6f, front - size * 0.1f, ground - h)
                        quadraticTo(front + size * 0.18f, ground - h * 1.06f, front + size * 0.22f, ground - h * 0.78f)
                        quadraticTo(front + size * 0.05f, ground - h * 0.7f, front + size * 0.12f, ground)
                        close()
                    }
                    drawPath(wave, Brush.verticalGradient(listOf(Color(0xFFBFEFFF), KeyColors.Moon, Color(0xFF2A6F9A)), startY = ground - h, endY = ground), alpha = 0.85f)
                    drawPath(wave, Color.White.copy(alpha = 0.7f), style = Stroke(width = 2.dp.toPx()))
                }
                val spray = ((d - 600f) / 650f).coerceIn(0f, 1f)
                if (spray > 0f && spray < 1f) {
                    val rnd = Random(31)
                    for (k in 0 until 22) {
                        val a = -PI.toFloat() * (0.1f + 0.8f * rnd.nextFloat())
                        val sp = size * (0.4f + 0.6f * rnd.nextFloat())
                        val p = foe + Offset(cos(a) * sp * spray, sin(a) * sp * spray + size * 0.9f * spray * spray)
                        drawCircle(Color(0xFFDFF6FF).copy(alpha = 1 - spray), radius = (2.5f + rnd.nextFloat() * 3).dp.toPx(), center = p)
                    }
                }
            }
            StarKind.FLARE -> {
                // Embers spiral in, and the foe goes up in flames (it keeps burning after).
                val spiral = (d / 500f).coerceIn(0f, 1f)
                if (spiral < 1f) for (k in 0 until 8) {
                    val a = k * TAU / 8 + spiral * 5f
                    val r = size * 0.9f * (1 - spiral)
                    drawCircle(KeyColors.Flare.copy(alpha = 0.9f), radius = 3.5f.dp.toPx(), center = foe + Offset(cos(a) * r, sin(a) * r * 0.7f))
                }
                val burn = ((d - 380f) / 900f).coerceIn(0f, 1f)
                if (burn > 0f && burn < 1f) {
                    val rise = sin(burn * PI.toFloat())
                    for (k in 0 until 7) {
                        val x = foe.x + (k - 3) * size * 0.12f
                        val h = size * (0.35f + 0.25f * sin(d * 0.02f + k * 1.3f).let { it * it }) * rise
                        drawFlame(Offset(x, ground - size * 0.05f), size * 0.09f, h, burn)
                    }
                }
            }
            StarKind.COMET -> {
                // Ice spikes burst up and lock the foe in a block, which shatters and leaves it frosted.
                val spikes = (d / 300f).coerceIn(0f, 1f)
                val hold = d in 250f..900f
                val shatter = ((d - 900f) / 400f).coerceIn(0f, 1f)
                if (shatter <= 0f) for (k in 0 until 7) {
                    val x = foe.x + (k - 3) * size * 0.16f
                    val h = size * (0.25f + 0.2f * ((k * 37) % 5) / 4f) * spikes
                    drawPath(Path().apply { moveTo(x - size * 0.06f, ground); lineTo(x + size * 0.02f * (k - 3) / 3f, ground - h); lineTo(x + size * 0.06f, ground); close() }, Color(0xFFDDF3FF).copy(alpha = 0.9f))
                }
                if (hold) {
                    val k = ((d - 250f) / 200f).coerceIn(0f, 1f)
                    val w = size * 0.95f; val h = size * 1.0f
                    drawRoundRect(Color(0xFFBFE6FF).copy(alpha = 0.38f * k), topLeft = Offset(foe.x - w / 2, ground - h), size = Size(w, h), cornerRadius = CornerRadius(10.dp.toPx()))
                    drawRoundRect(Color.White.copy(alpha = 0.75f * k), topLeft = Offset(foe.x - w / 2, ground - h), size = Size(w, h), cornerRadius = CornerRadius(10.dp.toPx()), style = Stroke(width = 2.5f.dp.toPx()))
                    drawLine(Color.White.copy(alpha = 0.6f * k), Offset(foe.x - w * 0.3f, ground - h * 0.85f), Offset(foe.x - w * 0.05f, ground - h * 0.6f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                }
                if (shatter > 0f && shatter < 1f) {
                    val rnd = Random(47)
                    for (k in 0 until 16) {
                        val a = rnd.nextFloat() * TAU
                        val p = foe + Offset(cos(a), sin(a) * 0.8f) * (size * (0.2f + 0.9f * shatter)) + Offset(0f, size * 0.5f * shatter * shatter)
                        val r = (4 + rnd.nextFloat() * 5).dp.toPx() * (1 - shatter * 0.5f)
                        drawPath(Path().apply { moveTo(p.x, p.y - r); lineTo(p.x + r * 0.7f, p.y); lineTo(p.x, p.y + r); lineTo(p.x - r * 0.7f, p.y); close() }, Color(0xFFE6F6FF).copy(alpha = 1 - shatter))
                    }
                }
            }
            StarKind.NEBULA -> {
                // A dewdrop forms on the foe, arcs back to Wren and splashes into healing light.
                val form = (d / 350f).coerceIn(0f, 1f)
                val arc = ((d - 350f) / 600f).coerceIn(0f, 1f)
                val splash = ((d - 950f) / 400f).coerceIn(0f, 1f)
                val r = 9.dp.toPx() * big
                if (arc < 1f) {
                    val top = foe - Offset(0f, size * 0.45f)
                    val ctrl = Offset((foe.x + hero.x) / 2, minOf(foe.y, hero.y) - size * 0.8f)
                    val p = if (arc <= 0f) top else bezier(top, ctrl, hero - Offset(0f, anchors.heroSize * 0.35f), arc)
                    drawDrop(p, r * form, KeyColors.Nebula)
                }
                if (splash > 0f && splash < 1f) {
                    val at = hero - Offset(0f, anchors.heroSize * 0.35f)
                    drawCircle(KeyColors.Nebula.copy(alpha = 0.8f * (1 - splash)), radius = anchors.heroSize * 0.5f * splash, center = at, style = Stroke(width = 3.dp.toPx() * (1 - splash) + 1))
                    for (k in 0 until 8) {
                        val a = k * TAU / 8
                        drawPath(starPath(at.x + cos(a) * anchors.heroSize * 0.4f * splash, at.y + sin(a) * anchors.heroSize * 0.3f * splash - 20.dp.toPx() * splash, 5.dp.toPx(), 1.8f.dp.toPx()), KeyColors.Nebula.copy(alpha = 1 - splash))
                    }
                }
            }
            StarKind.METEOR, StarKind.AURORA -> Unit
        }
    }
}

private fun DrawScope.drawCrescent(at: Offset, r: Float, color: Color, alpha: Float, spin: Float) {
    rotate(spin * 57.3f, pivot = at) {
        val cut = Path().apply {
            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
            addOval(androidx.compose.ui.geometry.Rect(at.x - r, at.y - r, at.x + r, at.y + r))
            addOval(androidx.compose.ui.geometry.Rect(at.x - r * 0.5f, at.y - r * 1.05f, at.x + r * 1.3f, at.y + r * 0.75f))
        }
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.5f * alpha), Color.Transparent), center = at, radius = r * 2.2f), radius = r * 2.2f, center = at)
        drawPath(cut, color.copy(alpha = alpha))
    }
}

private fun DrawScope.drawFlame(base: Offset, w: Float, h: Float, age: Float) {
    if (h <= 1f) return
    val flame = Path().apply {
        moveTo(base.x - w, base.y)
        quadraticTo(base.x - w * 1.2f, base.y - h * 0.5f, base.x, base.y - h)
        quadraticTo(base.x + w * 1.2f, base.y - h * 0.5f, base.x + w, base.y)
        close()
    }
    drawPath(flame, Brush.verticalGradient(listOf(Color(0xFFFFE36E), Color(0xFFFF8A4C), Color(0xFFB3243C).copy(alpha = 0.6f)), startY = base.y - h, endY = base.y), alpha = 1f - age * 0.4f)
}

private fun DrawScope.drawDrop(c: Offset, r: Float, color: Color) {
    if (r <= 0.5f) return
    val drop = Path().apply {
        moveTo(c.x, c.y - r * 1.5f)
        cubicTo(c.x + r * 0.5f, c.y - r * 0.6f, c.x + r, c.y - r * 0.1f, c.x + r, c.y + r * 0.35f)
        cubicTo(c.x + r, c.y + r * 1.0f, c.x - r, c.y + r * 1.0f, c.x - r, c.y + r * 0.35f)
        cubicTo(c.x - r, c.y - r * 0.1f, c.x - r * 0.5f, c.y - r * 0.6f, c.x, c.y - r * 1.5f)
        close()
    }
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.5f), Color.Transparent), center = c, radius = r * 2.6f), radius = r * 2.6f, center = c)
    drawPath(drop, Brush.verticalGradient(listOf(Color(0xFFE9FFF2), color), startY = c.y - r * 1.5f, endY = c.y + r))
    drawCircle(Color.White.copy(alpha = 0.8f), radius = r * 0.22f, center = c + Offset(-r * 0.35f, r * 0.1f))
}
