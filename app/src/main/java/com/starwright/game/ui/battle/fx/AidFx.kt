package com.starwright.game.ui.battle.fx

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Charm
import com.starwright.game.logic.FamiliarEvent
import com.starwright.game.logic.Item
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.battle.drawItemIcon
import com.starwright.game.ui.codex.drawCharmIcon
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Help arriving: a companion taking its turn, or Lantern Oil being poured. [tiles] are the ids of the tiles it changes;
 * the board itself changes at [AidTiming.IMPACT_MS], once they have been pointed out.
 */
data class AidEvent(
    val id: Long, val title: String, val note: String, val charm: Charm? = null, val item: Item? = null,
    val tiles: List<Long> = emptyList(), val onHero: Boolean = false, val onFoe: Boolean = false,
) {
    companion object {
        /** A companion's turn, on the board as it stood when it acted. */
        fun of(event: FamiliarEvent, state: BattleState) = AidEvent(
            event.id, event.charm.label, event.note, charm = event.charm, tiles = event.tiles.map { state.board[it].id },
            onHero = event.charm in setOf(Charm.TANSY, Charm.MOTH_GUIDE, Charm.LANTERN_KEEPER, Charm.LARK_MENTOR),
            onFoe = event.charm in setOf(Charm.PIP, Charm.LARK_MENTOR),
        )
    }
}

object AidTiming {
    /** The tiles are marked from here, and the help sets off toward them. */
    const val MARK_MS = 300
    const val IMPACT_MS = 1350
    const val TOTAL_MS = 2500
}

private const val TAU = 6.2831855f
private val OIL = Color(0xFFFFC46B)

/** Draws [e] at [t] ms, over the board and the scene. */
internal fun DrawScope.drawAid(e: AidEvent, t: Float, anchors: FxAnchors, measurer: TextMeasurer) {
    if (t <= 0f || t >= AidTiming.TOTAL_MS) return
    val oil = e.item != null
    val color = if (oil) OIL else Palette.Mint
    val tiles = e.tiles.mapNotNull { anchors.tiles[it] }.sortedWith(compareBy({ (it.y / 24.dp.toPx()).toInt() }, { it.x }))
    val a = anchors.slots[0]; val b = anchors.slots[1]
    val half = if (a != null && b != null) hypot(b.x - a.x, b.y - a.y) * 0.5f else 34.dp.toPx()
    val show = (t / 220f).coerceIn(0f, 1f); val hide = ((AidTiming.TOTAL_MS - t) / 350f).coerceIn(0f, 1f)
    val seen = minOf(show, hide)
    val r = 27.dp.toPx() * (0.6f + 0.4f * show)

    // The companion floats by Wren's shoulder. The lantern swings along the tiles it lights, or hangs over her.
    val perch = anchors.hero + Offset(anchors.heroSize * 0.42f, -anchors.heroSize * 0.42f)
    val span = (AidTiming.IMPACT_MS - AidTiming.MARK_MS - 350f)
    fun litAt(i: Int) = AidTiming.MARK_MS + 150f + if (tiles.size > 1) span * i / (tiles.size - 1) else span * 0.4f
    val over = Offset(0f, -half * 0.55f - 24.dp.toPx())
    val at = (if (oil && tiles.isNotEmpty()) {
        val next = tiles.indices.firstOrNull { t < litAt(it) } ?: tiles.size
        when (next) {
            0 -> tiles[0]
            tiles.size -> tiles.last()
            else -> {
                val p = ((t - litAt(next - 1)) / (litAt(next) - litAt(next - 1)).coerceAtLeast(1f)).coerceIn(0f, 1f)
                tiles[next - 1] + (tiles[next] - tiles[next - 1]) * (p * p * (3 - 2 * p))
            }
        } + over
    } else perch) + Offset(0f, sin(t * 0.006f) * 3.dp.toPx())
    val home = Offset(at.x.coerceIn(r + 8.dp.toPx(), size.width - r - 8.dp.toPx()), at.y.coerceAtLeast(r + 8.dp.toPx()))

    tiles.forEachIndexed { i, tile ->
        val from = if (oil) litAt(i) else AidTiming.MARK_MS + 60f * i
        val on = ((t - from) / 200f).coerceIn(0f, 1f)
        val after = t - AidTiming.IMPACT_MS
        if (after < 0) {
            // Marked before anything changes, so it's plain which tiles are about to.
            if (on > 0f) {
                val pulse = 0.75f + 0.25f * sin(t * 0.014f + i)
                val h = half * (1.18f - 0.18f * on)
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.5f * on * pulse), Color.Transparent), tile, half * 1.3f), half * 1.3f, tile)
                drawRoundRect(color.copy(alpha = on * pulse), tile - Offset(h, h), Size(2 * h, 2 * h), CornerRadius(h * 0.36f), style = Stroke(3.dp.toPx()))
            }
            if (oil) {
                // A drop falls from the lantern and catches light on the tile.
                val d = (t - from + 180f) / 180f
                if (d in 0f..1f) drawCircle(color, 5.dp.toPx(), Offset(tile.x, tile.y + over.y * (1 - d * d)))
                if (on > 0f) flame(tile, half * 0.62f * on, t, i)
            } else {
                // A mote of light flies from the companion to the tile, landing with the change.
                val p = ((t - from - 250f) / (AidTiming.IMPACT_MS - from - 250f)).coerceIn(0f, 1f)
                if (p > 0f) for (k in 0 until 6) {
                    val q = (p - k * 0.045f).coerceAtLeast(0f); val s = 1f - k / 6f
                    drawCircle(color.copy(alpha = 0.9f * s), 6.dp.toPx() * s, fly(home, tile, q))
                }
            }
        } else burst(tile, half, after, color, i)
    }
    val spots = buildList { if (e.onHero) add(anchors.hero to anchors.heroSize * 0.5f); if (e.onFoe) add(anchors.enemy to anchors.enemySize * 0.5f) }
    spots.forEachIndexed { i, (spot, reach) ->
        val p = ((t - AidTiming.MARK_MS - 200f) / (AidTiming.IMPACT_MS - AidTiming.MARK_MS - 200f)).coerceIn(0f, 1f)
        val after = t - AidTiming.IMPACT_MS
        if (after < 0) {
            if (p > 0f) for (k in 0 until 7) { val q = (p - k * 0.04f).coerceAtLeast(0f); val s = 1f - k / 7f; drawCircle(color.copy(alpha = 0.9f * s), 7.dp.toPx() * s, fly(home, spot, q)) }
        } else burst(spot, reach, after, color, 20 + i)
    }

    // Who is helping, and what it does.
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.6f * seen), Color.Transparent), home, r * 2.1f), r * 2.1f, home)
    drawCircle(Palette.Night.copy(alpha = 0.92f * seen), r, home)
    drawCircle(color.copy(alpha = seen), r, home, style = Stroke(2.dp.toPx()))
    if (seen > 0.3f) rotate(if (oil) sin(t * 0.008f) * 14f else sin(t * 0.005f) * 5f, home) {
        val k = r * if (oil) 0.62f else 0.84f
        inset(home.x - k, home.y - k, size.width - home.x - k, size.height - home.y - k) {
            e.charm?.let { drawCharmIcon(it, true) }
            e.item?.let { drawItemIcon(it) }
        }
    }
    val title = measurer.measure(e.title, TextStyle(color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 16.sp))
    val note = measurer.measure(e.note, TextStyle(color = color, fontFamily = Fonts.body, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp))
    val pad = 12.dp.toPx()
    val box = Size(maxOf(title.size.width, note.size.width) + 2 * pad, title.size.height + note.size.height + pad)
    // The label sits on the scene's lower edge, under both fighters' faces.
    val scene = anchors.scene
    val x = (scene.center.x - box.width / 2).coerceAtLeast(8.dp.toPx())
    val top = if (scene.height > 0f) (scene.bottom - box.height - 8.dp.toPx()).coerceAtLeast(scene.top) else perch.y
    drawRoundRect(Palette.Night.copy(alpha = 0.94f * seen), Offset(x, top), box, CornerRadius(14.dp.toPx()))
    drawRoundRect(color.copy(alpha = 0.7f * seen), Offset(x, top), box, CornerRadius(14.dp.toPx()), style = Stroke(1.5.dp.toPx()))
    drawText(title, topLeft = Offset(x + pad, top + pad / 2), alpha = seen)
    drawText(note, topLeft = Offset(x + pad, top + pad / 2 + title.size.height), alpha = seen)
}

/** The path of a mote from [a] to [b]: up and over, speeding up as it falls. */
private fun fly(a: Offset, b: Offset, p: Float): Offset {
    val q = p * p; val u = 1 - q
    val c = Offset((a.x + b.x) / 2, minOf(a.y, b.y) - hypot(b.x - a.x, b.y - a.y) * 0.22f)
    return Offset(u * u * a.x + 2 * u * q * c.x + q * q * b.x, u * u * a.y + 2 * u * q * c.y + q * q * b.y)
}

private fun DrawScope.flame(at: Offset, r: Float, t: Float, seed: Int) {
    for (k in 0 until 5) {
        val lick = 0.7f + 0.3f * sin(t * 0.02f + k * 1.9f + seed)
        val c = at + Offset((k - 2) * r * 0.34f, r * 0.35f - r * 0.55f * lick)
        drawCircle(Color(0xFFFF9A4D).copy(alpha = 0.5f), r * 0.4f * lick, c)
        drawCircle(Color(0xFFFFF0B8).copy(alpha = 0.75f), r * 0.18f * lick, c + Offset(0f, r * 0.12f))
    }
}

/** The change itself: a white flash, a ring opening out and sparks lifting off. */
private fun DrawScope.burst(at: Offset, half: Float, after: Float, color: Color, seed: Int) {
    val q = after / 750f
    if (q >= 1f) return
    val out = 1 - (1 - q) * (1 - q)
    if (q < 0.35f) drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * (1 - q / 0.35f)), Color.Transparent), at, half * 1.4f), half * 1.4f, at)
    drawCircle(color.copy(alpha = 1 - q), half * (0.6f + 1.1f * out), at, style = Stroke(5.dp.toPx() * (1 - q) + 1f, cap = StrokeCap.Round))
    for (k in 0 until 8) {
        val ang = k * TAU / 8 + seed
        val p = at + Offset(cos(ang) * half * 1.3f * out, sin(ang) * half * 1.1f * out - half * 0.8f * q)
        drawPath(starPath(p.x, p.y, 6.dp.toPx() * (1 - q), 2.dp.toPx() * (1 - q)), Palette.GoldPale.copy(alpha = 1 - q))
    }
}
