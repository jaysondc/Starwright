package com.starwright.game.ui.battle

import com.starwright.game.logic.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.starwright.game.ui.adaptive.SplitMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.LocalInfo
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.CellLabel
import com.starwright.game.ui.theme.Palette

/** Each 48dp target explains its entire stack. Stacks fill in reading order down each column. */
@Composable
internal fun StatusStrip(entries: List<Readout>, modifier: Modifier) {
    val info = LocalInfo.current
    BoxWithConstraints(modifier.height(48.dp)) {
        val depth = statusDepth(entries.size, maxWidth.value)
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            entries.chunked(depth).forEach { group ->
                val card = if (group.size == 1) group.first().card else InfoCard(
                    group.joinToString(" · ") { it.text },
                    group.flatMap { it.card.lines.take(1) } + group.flatMap { it.card.lines.drop(1) },
                )
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .holdForInfo({ card }, onTap = { info.show(card, 0f, sticky = true) }, tapLabel = card.title)
                        .padding(horizontal = 1.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    for (entry in group) {
                        Box(Modifier.fillMaxWidth().height(if (depth == 1) 34.dp else (46.dp / depth - 2.dp))
                            .background(entry.tint, RoundedCornerShape(8.dp)).padding(horizontal = 2.dp),
                            contentAlignment = Alignment.Center) {
                            CellLabel(entry.text, Palette.Ink, lines = if (depth == 1) 2 else 1, size = 13)
                        }
                    }
                }
            }
        }
    }
}

internal fun statusDepth(count: Int, widthDp: Float): Int {
    val capacity = (widthDp / 48f).toInt().coerceAtLeast(1)
    return ((count + capacity - 1) / capacity).coerceAtLeast(1)
}

internal fun shortSplit(mode: SplitMode, height: Dp) =
    (mode == SplitMode.SIDE_BY_SIDE || mode == SplitMode.BOOK) && height < 365.dp

internal fun EnemyEvent.summary(): String = buildList {
    add("Last move · ${move.intent()}")
    if (hits.isNotEmpty()) add("$damage hit")
    if (scorchTaken > 0) add("$scorchTaken Scorch")
    if (absorbed > 0) add("$absorbed blocked")
    if (resisted) add("Resisted")
    if (frozen) add("Frozen")
}.joinToString(" · ")

internal fun EnemyMove.effectColor() = when (this) {
    is EnemyMove.Brace, is EnemyMove.Harden -> com.starwright.game.ui.info.KeyColors.Guard
    is EnemyMove.Mend -> Palette.Mint
    EnemyMove.Rest -> Palette.Mist
    else -> Palette.Rose
}

internal fun BattleState.intentEffect(aim: WordPreview?): String {
    val move = nextMove
    if (hushed) return "Hushed · skips action"
    val live = signature
    if (live != null) return if (move is EnemyMove.Brace) live else "$live · ${move.intent()}"
    val tiles = if (aim != null) selectedTiles else emptyList()
    val moon = moonTurns > 0 || tiles.any { it.shining == StarKind.MOON }
    val halo = haloProtection || tiles.any { it.shining == StarKind.HALO }
    val tag = if (moon && !halo) " · ½" else ""
    // Dynamic moves can depend on random targets or board changes after the cast.
    if (enemy.id == "black_beacon" && move is EnemyMove.Snuff) return move.intent()
    if (aim != null && (traits.echoPct > 0 || enemy.id in setOf("last_whisper", "reflection_below", "iron_miller")))
        return move.intent() + tag
    val (low, high, count) = when (move) {
        is EnemyMove.Strike -> Triple(move.min, move.max, 1)
        is EnemyMove.Flurry -> Triple(move.min, move.max, move.hits)
        is EnemyMove.Siphon -> Triple(move.amount, move.amount, 1)
        else -> if (move.fixedDamage > 0) Triple(move.fixedDamage, move.fixedDamage, 1) else return move.intent()
    }
    val projected = if (aim == null) this else copy(
        ward = (ward - aim.cost - BattleEngine.lureBurst(this)).coerceAtLeast(0),
        moonTurns = if (moon) 1 else 0, haloProtection = halo,
    )
    fun loss(n: Int) = BattleEngine.incomingHit(projected, move, List(count) { n }).damage
    val min = loss(low)
    val max = loss(high)
    val damage = if (max == 0) "Blocked" else if (min == max) "−$min HP" else "−$min–$max HP"
    val cause = when (move) {
        is EnemyMove.Strike -> ""
        is EnemyMove.Flurry -> "$count hits · "
        is EnemyMove.Siphon -> "Siphon · "
        else -> move.intent().removeSuffix(" · ${move.fixedDamage}") + " · "
    }
    return cause + damage + tag
}
