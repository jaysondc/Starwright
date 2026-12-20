package com.starwright.game.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Chapter
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.Role
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette

internal enum class StopState { DONE, NOW, AHEAD }

private val Ahead = Color(0xFF363C6B)
private val Line = Color(0xFF252D63)

/** A creature Wren has met shows its name and moves; the rest stay a question. */
internal fun foeCard(e: EnemyDef, known: Boolean): InfoCard = if (known) InfoText.enemy(e) else InfoCard(
    if (e.boss) "Unknown guardian" else "Unknown foe",
    listOf("Not met yet. Its name and moves show once Wren faces it."),
    tag = when { e.boss -> "Boss"; e.role == Role.ELITE -> "Elite · optional"; e.role == Role.REGULAR -> null; else -> e.role.label },
)

/**
 * Expedition progress as one strip: each stop a dot on a line. Cleared stops are mint with a check, the one Wren is on
 * is gold and ringed, the optional elite is a lilac diamond and the guardian wears a crown, one size up. Hold a stop for
 * its card; foes not met yet keep their name and moves hidden.
 */
@Composable
internal fun ProgressStrip(
    chapter: Chapter,
    state: (EnemyDef) -> StopState,
    known: (EnemyDef) -> Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    labels: Boolean = false,
) {
    val stops = chapter.battles
    Row(
        modifier.fillMaxWidth().drawBehind {
            if (stops.size < 2) return@drawBehind
            val step = this.size.width / stops.size
            val y = 22.dp.toPx()
            drawRoundRect(Line, topLeft = Offset(step / 2, y - 1.5.dp.toPx()), size = Size(this.size.width - step, 3.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
            // The cleared part of the way glows mint.
            val reached = stops.indexOfLast { state(it) != StopState.AHEAD }
            if (reached > 0) drawRoundRect(Palette.Mint.copy(alpha = .55f), topLeft = Offset(step / 2, y - 1.5.dp.toPx()), size = Size(step * reached, 3.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
        },
        verticalAlignment = Alignment.Top,
    ) {
        var place = 0
        stops.forEach { e ->
            val regular = e.role == Role.REGULAR
            if (regular) place++
            val s = state(e)
            val met = known(e)
            val label = when {
                !labels -> null
                s == StopState.NOW && met -> e.name.removePrefix("The ")
                e.boss -> if (met) e.name.removePrefix("The ") else "Boss"
                else -> null
            }
            Column(
                Modifier.weight(1f).heightIn(min = 44.dp).holdForInfo(card = { foeCard(e, met) })
                    .semantics { contentDescription = stopLabel(e, s, met, stops.indexOf(e) + 1, stops.size) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Stop(e, s, if (regular) place.toString() else null, size) }
                if (label != null) Text(
                    label, color = if (s == StopState.NOW) Palette.GoldPale else Palette.Mist, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold,
                    lineHeight = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun stopLabel(e: EnemyDef, s: StopState, met: Boolean, n: Int, of: Int): String {
    val who = if (met) e.name else if (e.boss) "unknown guardian" else "unknown foe"
    val kind = when { e.boss -> ", boss"; e.role == Role.ELITE -> ", elite, optional"; else -> "" }
    val now = when (s) { StopState.DONE -> ", cleared"; StopState.NOW -> ", current"; StopState.AHEAD -> "" }
    return "Stop $n of $of, $who$kind$now"
}

@Composable
private fun Stop(e: EnemyDef, s: StopState, number: String?, size: Dp) {
    val fill = when (s) { StopState.DONE -> Palette.Mint; StopState.NOW -> Palette.Gold; StopState.AHEAD -> Ahead }
    val ink = if (s == StopState.AHEAD) Palette.Mist else Palette.Ink
    when {
        e.role == Role.ELITE -> Canvas(Modifier.size(size)) {
            val d = this.size.width * .74f
            rotate(45f) {
                val tl = Offset((this.size.width - d) / 2, (this.size.height - d) / 2)
                if (s == StopState.NOW) drawRoundRect(Palette.Gold.copy(alpha = .5f), tl - Offset(4.dp.toPx(), 4.dp.toPx()), Size(d + 8.dp.toPx(), d + 8.dp.toPx()), CornerRadius(6.dp.toPx()), style = Stroke(2.dp.toPx()))
                drawRoundRect(fill, tl, Size(d, d), CornerRadius(4.dp.toPx()))
                if (s == StopState.AHEAD) drawRoundRect(Palette.Lilac, tl, Size(d, d), CornerRadius(4.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()))))
                else drawRoundRect(Palette.Lilac, tl, Size(d, d), CornerRadius(4.dp.toPx()), style = Stroke(1.5.dp.toPx()))
            }
            if (s == StopState.DONE) drawCheck(ink)
        }
        else -> {
            val big = if (e.boss) size + 6.dp else size
            Box(Modifier.size(big + 8.dp).drawBehind {
                val r = big.toPx() / 2
                if (s == StopState.NOW) drawCircle(Palette.Gold.copy(alpha = .6f), radius = r + 3.5.dp.toPx(), style = Stroke(2.dp.toPx()))
                drawCircle(fill, radius = r)
                if (e.boss && s == StopState.AHEAD) drawCircle(Palette.Rose.copy(alpha = .7f), radius = r, style = Stroke(1.5.dp.toPx()))
            }, contentAlignment = Alignment.Center) {
                when {
                    s == StopState.DONE -> Canvas(Modifier.size(big)) { drawCheck(ink) }
                    e.boss -> Canvas(Modifier.size(big * .55f)) { drawCrown(ink) }
                    number != null -> Text(number, color = ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = (size.value * .5f).sp)
                    else -> Text("M", color = ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = (size.value * .45f).sp)
                }
            }
        }
    }
}

private fun DrawScope.drawCheck(ink: Color) {
    val w = size.width
    drawPath(Path().apply { moveTo(w * .3f, w * .52f); lineTo(w * .44f, w * .66f); lineTo(w * .7f, w * .36f) }, ink,
        style = Stroke(w * .1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** The guardian's crown, on a 24-unit grid. */
internal fun DrawScope.drawCrown(ink: Color) {
    val u = size.width / 24f
    drawPath(Path().apply {
        moveTo(4 * u, 18 * u); lineTo(20 * u, 18 * u)
        moveTo(4 * u, 18 * u); lineTo(3 * u, 7 * u); lineTo(8 * u, 11 * u); lineTo(12 * u, 5 * u); lineTo(16 * u, 11 * u); lineTo(21 * u, 7 * u); lineTo(20 * u, 18 * u)
    }, ink, style = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** How far along a chapter Wren is: a paused fight is where she stands, otherwise the first stop she hasn't cleared. */
internal fun stopStates(chapter: Chapter, beaten: Set<String>, pausedId: String?): (EnemyDef) -> StopState {
    val now = pausedId?.takeIf { id -> chapter.battles.any { it.id == id } } ?: chapter.battles.firstOrNull()?.takeIf { it.id !in beaten }?.id
    return { e -> when { e.id == now -> StopState.NOW; e.id in beaten -> StopState.DONE; else -> StopState.AHEAD } }
}
