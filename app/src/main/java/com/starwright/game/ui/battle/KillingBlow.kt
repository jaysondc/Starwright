package com.starwright.game.ui.battle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.OverkillGrade
import com.starwright.game.logic.Role
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.ui.art.wren.CLIPS
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.art.wren.loopSource
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette

/** A moment of a killing blow: Wren's eyes before the attack, the silence after it, then the hit landing. */
enum class KillMoment { CUT_IN, SILENCE, WHITE, SOFT_LIGHT }

/** The moment playing now; [line] is what Wren says over the cut-in. */
data class KillBeat(val moment: KillMoment, val line: String = "")

/** What a finishing word adds around its attack, in ms. The attack itself plays as it always does. */
data class KillPlan(val cutInMs: Int = 0, val silenceMs: Int = 0, val landing: KillMoment? = null) {
    val landingMs get() = when (landing) { KillMoment.WHITE -> KillingBlows.WHITE_MS; KillMoment.SOFT_LIGHT -> 500; else -> 0 }
    val totalMs get() = cutInMs + silenceMs + landingMs
}

object KillingBlows {
    /** Long enough to take her in and read her line. A tap moves on. */
    const val CUT_IN_MS = 3000
    const val SILENCE_MS = 400
    /** Full white for a third of it, then out. Any shorter and it's gone before the eye has it. */
    const val WHITE_MS = 300

    /** These three aren't blasted: the light comes up softly instead of flashing. */
    val gentle = setOf("night_mother", "falling_star", "hollow")

    /**
     * What a word that beats [enemy] adds: everything for a boss, the silence and the hit for an elite or required
     * fight, and for anyone else the cut-in alone, earned by a big overkill. The strongest attacks run 8 to 9 seconds
     * already, so they get no cut-in. A companion is won over, not finished off.
     */
    fun plan(enemy: EnemyDef, strike: StrikeEvent): KillPlan {
        val cutIn = if (strike.tier >= 5) 0 else CUT_IN_MS
        return when {
            enemy.companion -> KillPlan(cutInMs = if (enemy.boss) cutIn else 0)
            enemy.role == Role.REGULAR -> KillPlan(cutInMs = if ((strike.grade?.ordinal ?: -1) >= OverkillGrade.STARFALL.ordinal) cutIn else 0)
            else -> KillPlan(if (enemy.boss) cutIn else 0, SILENCE_MS, if (enemy.id in gentle) KillMoment.SOFT_LIGHT else KillMoment.WHITE)
        }
    }
}

/** Ms since [key] appeared, on real frames; with animations off in system settings it stands still at [still]. */
@Composable
internal fun rememberSceneClock(key: Any?, still: Float? = null): State<Float> {
    val moving = remember { android.animation.ValueAnimator.areAnimatorsEnabled() }
    val t = remember(key) { mutableFloatStateOf(if (moving) 0f else still ?: 0f) }
    LaunchedEffect(key) {
        if (moving || still == null) {
            val start = withFrameMillis { it }
            while (true) withFrameMillis { t.floatValue = (it - start).toFloat() }
        }
    }
    return t
}

/** A band across the screen from [top] to [bottom] with its ends [slant] apart, moved by [dx]. */
internal fun slantBand(w: Float, top: Float, bottom: Float, slant: Float, dx: Float = 0f): Path = Path().apply {
    moveTo(dx, top + slant); lineTo(w + dx, top - slant); lineTo(w + dx, bottom - slant); lineTo(dx, bottom + slant); close()
}

/** Speed lines rushing across [area]; [run] is how far they've gone (px) and [alpha] how strongly they show. */
internal fun DrawScope.speedLines(area: Rect, run: Float, slant: Float, alpha: Float, color: Color = Color.White, n: Int = 26) {
    if (alpha <= 0.01f) return
    val span = area.width * 1.8f
    for (i in 0 until n) {
        val len = area.width * (0.25f + 0.5f * hash(i, 3))
        val x = area.left - area.width * 0.4f + ((hash(i, 1) * span - run * (0.7f + 0.6f * hash(i, 2))) % span + span) % span
        val y = area.top + area.height * (i + hash(i, 4)) / n
        val rise = -2 * slant * len / area.width
        drawLine(color.copy(alpha = alpha * (0.25f + 0.6f * hash(i, 5))), Offset(x, y), Offset(x + len, y + rise), strokeWidth = (1f + 3f * hash(i, 6)).dp.toPx())
    }
}

/** Draws the current [beat] over the battle. A tap moves on. */
@Composable
internal fun KillingBlow(beat: KillBeat, anchors: FxAnchors, onSkip: () -> Unit) {
    val clock = rememberSceneClock(beat, still = if (beat.moment == KillMoment.CUT_IN) 250f else 0f)
    val measurer = rememberTextMeasurer()
    val gfx = remember { Gfx() }
    val buzzer = rememberBuzzer()
    LaunchedEffect(beat) { if (beat.moment == KillMoment.WHITE) buzzer.play(HitHaptics.FINISH) }
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClick = onSkip)) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value
            val scene = anchors.scene.takeIf { it.height > 0f } ?: Rect(Offset.Zero, size)
            when (beat.moment) {
                KillMoment.CUT_IN -> cutIn(beat.line, t, scene, gfx, measurer)
                KillMoment.SILENCE -> Unit
                KillMoment.WHITE -> drawRect(Color.White.copy(alpha = ((KillingBlows.WHITE_MS - t) / (KillingBlows.WHITE_MS * 2f / 3f)).coerceIn(0f, 1f)), scene.topLeft, scene.size)
                KillMoment.SOFT_LIGHT -> {
                    val p = (t / 500f).coerceIn(0f, 1f)
                    val r = anchors.enemySize * (0.5f + 0.7f * p)
                    if (r > 0f) drawCircle(Brush.radialGradient(listOf(Palette.GoldPale.copy(alpha = 0.75f * p), Color.Transparent), anchors.enemy, r), r, anchors.enemy)
                }
            }
        }
    }
}

private fun DrawScope.cutIn(line: String, t: Float, scene: Rect, gfx: Gfx, measurer: androidx.compose.ui.text.TextMeasurer) {
    val w = size.width
    val inP = (t / 90f).coerceIn(0f, 1f); val outP = ((t - (KillingBlows.CUT_IN_MS - 90)) / 90f).coerceIn(0f, 1f)
    drawRect(Color.Black.copy(alpha = 0.55f * inP * (1 - outP)))
    val h = minOf(scene.height * 0.42f, w * 0.34f).coerceAtLeast(96.dp.toPx())
    val slant = minOf(w * 0.035f, h * 0.2f)
    val cy = scene.center.y
    val dx = -(1 - inP) * w + outP * w
    val band = slantBand(w, cy - h / 2, cy + h / 2, slant, dx)
    clipPath(band) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3B2F7A), Color(0xFF151B3D)), startY = cy - h / 2, endY = cy + h / 2))
        speedLines(Rect(0f, cy - h / 2 - slant, w, cy + h / 2 + slant), t * w / 260f, slant, 0.55f, Palette.GoldPale)
        // Her eyes, close: they sit about 73 units over her feet.
        val s = h / 34f
        val ex = minOf(w * 0.27f, h * 1.1f) + dx + t * 0.004f * density
        drawIntoCanvas { c -> WrenRig.draw(gfx.on(c.nativeCanvas), ex, cy + 72f * s, s, loopSource(CLIPS.getValue("cutFocus")), t, 200f, headOnly = true) }
        val left = ex + 25f * s
        val room = (w - left - 16.dp.toPx()).toInt().coerceAtLeast(1)
        val style = TextStyle(color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 29.sp, textAlign = TextAlign.Center)
        var words = measurer.measure(line, style, constraints = Constraints(maxWidth = room))
        if (words.size.height > h * 0.8f || words.hasVisualOverflow) words = measurer.measure(line, style.copy(fontSize = 19.sp, lineHeight = 22.sp), constraints = Constraints(maxWidth = room))
        drawText(words, topLeft = Offset(left + (room - words.size.width) / 2f, cy - words.size.height / 2f - slant * 0.6f))
    }
    drawPath(band, Palette.Gold, style = Stroke(3.dp.toPx()))
}
