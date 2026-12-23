package com.starwright.game.ui.battle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.Levels
import com.starwright.game.ui.ChartActions
import com.starwright.game.ui.ChartButton
import com.starwright.game.ui.ChartCard
import com.starwright.game.ui.ChartChoice
import com.starwright.game.ui.ChartDialog
import com.starwright.game.ui.ChartEyebrow
import com.starwright.game.ui.ChartText
import com.starwright.game.ui.ChartWell
import com.starwright.game.ui.ExpeditionStatus
import com.starwright.game.ui.RevivalStars
import com.starwright.game.ui.Rewards
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.art.wren.WrenFigure
import com.starwright.game.ui.codex.drawCharmIcon
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.Markup
import com.starwright.game.ui.theme.Palette

/** A lost fight: who stopped Wren, what it cost, what she keeps, and the way back in. */
@Composable
internal fun DefeatOverlay(state: BattleState, rewards: Rewards, status: ExpeditionStatus?, onRetry: () -> Unit, onMap: () -> Unit, backLabel: String) {
    val foe = state.enemy
    val away = when {
        status?.ended == true -> "Back to the chart"
        status != null -> "Pause"
        backLabel == "Map" -> "Back to the chart"
        else -> backLabel
    }
    val again = when {
        status?.ended == true -> "Prepare again"
        status != null || backLabel == "Debug" -> "Try again"
        else -> null
    }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f))
            .clickable(remember { MutableInteractionSource() }, indication = null) {}.safeDrawingPadding().padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        ChartCard(
            if (state.escaped) "${foe.name} got away" else "The dark holds",
            eyebrow = if (status?.ended == true) "Expedition over" else null,
            hue = Palette.Rose,
            emblem = { CreatureBust(foe, state.stage, Modifier.fillMaxSize(), hop = { 0f }) },
            actions = { if (again != null) ChartActions(again, onRetry, away, onMap) else ChartButton(away, true, Modifier.fillMaxWidth(), onMap) },
        ) {
            ChartText(
                if (state.escaped) "It flies off after ${foe.traits.escapeTurn} turns. Spell fast and long." else "${foe.name} was too much this time.",
                Modifier.fillMaxWidth(), Palette.Mist, TextAlign.Center,
            )
            if (status != null) ChartWell {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChartEyebrow("Revival stars", Modifier.weight(1f))
                    RevivalStars(status.stars)
                }
                status.defeat?.let { ChartText(it) }
                ChartText(status.mastery, color = Palette.Mist)
            }
            if (state.bestWord != null) Column {
                ChartEyebrow(if (state.runnersUp.isEmpty()) "Best word" else "Best words")
                ResultWords(listOfNotNull(state.bestWord) + state.runnersUp)
            }
            Kept(rewards, state)
            ChartText("Words cast: ${state.wordsCast} · Turns: ${state.turn}", Modifier.fillMaxWidth(), Palette.Mist, TextAlign.Center)
        }
    }
}

/** What a lost fight still earned: experience, levels, achievements, charms, and any items handed back. */
@Composable
private fun Kept(rewards: Rewards, state: BattleState) {
    val charms = if (state.guardianGear) rewards.charms.toList() else (rewards.charms + rewards.achievements.mapNotNull { it.reward }).distinct()
    if (rewards.xp > 0 || charms.isNotEmpty() || rewards.achievements.isNotEmpty()) ChartWell {
        ChartEyebrow("Wren keeps")
        if (rewards.xp > 0) ChartText("+${rewards.xp} XP" + if (rewards.leveledUp) " · Level ${rewards.levelTo}, ${Levels.rank(rewards.levelTo)}" else "", color = Palette.Mint)
        if (rewards.leveledUp) (rewards.levelFrom + 1..rewards.levelTo).mapNotNull { Levels.reward(it) }.forEach { r ->
            Text(Markup.render("{${r.label}}: ${r.describe()}."), fontSize = 14.sp, lineHeight = 19.sp)
        }
        rewards.achievements.forEach { u ->
            val color = Palette.tier(u.tier, u.achievement.isLadder)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(Modifier.size(18.dp)) { drawPath(starPath(center.x, center.y, size.minDimension / 2, size.minDimension * 0.19f), color) }
                ChartText(u.title, color = color)
            }
        }
        charms.forEach { charm ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(Modifier.size(26.dp)) { drawCharmIcon(charm, true) }
                Column {
                    ChartText((if (charm.familiar) "New familiar · " else "New charm · ") + charm.label, color = Palette.Teal)
                    Text(Markup.render(InfoText.charmEffect(charm)), fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (charms.isNotEmpty()) ChartText("Choose charms in the tent before departure.", color = Palette.Mist)
    }
    if (rewards.refunded.isNotEmpty()) ChartText(
        "Items used in this battle are back: " + rewards.refunded.groupingBy { it.label }.eachCount().entries.joinToString(", ") { (l, n) -> if (n > 1) "$l ×$n" else l } + ".",
        Modifier.fillMaxWidth(), Palette.Mist, TextAlign.Center,
    )
}

// ---- Leaving mid-battle --------------------------------------------------------------------

/**
 * Asked when leaving a fight that isn't over. Pausing keeps everything for later; running away is spelled
 * out, since it gives the battle up. Tapping outside keeps fighting.
 */
@Composable
internal fun LeaveDialog(foe: EnemyDef, stage: Int, onPause: () -> Unit, onRunAway: () -> Unit, onStay: () -> Unit) {
    ChartDialog(
        "Leave the battle?", onStay, hue = Palette.Teal,
        emblem = { CreatureBust(foe, stage, Modifier.fillMaxSize(), hop = { 0f }) },
        actions = { ChartButton("Keep fighting", true, Modifier.fillMaxWidth(), onStay) },
    ) {
        ChartChoice("Pause", "${foe.name} waits right here. Resume from the map.", Palette.Teal, { drawPauseIcon(it) }, onPause)
        ChartChoice(
            "Run away", "End this expedition. You’ll restart at the first fight of this area. Items you used stay spent.",
            Palette.Rose, { drawRunIcon(it) }, onRunAway,
        )
    }
}

/** New letters costs the run its mastery: said once, before it's spent. */
@Composable
internal fun GiveUpMasteryDialog(onNewLetters: () -> Unit, onCancel: () -> Unit) = ChartDialog(
    "Give up mastery this run?", onCancel, hue = Palette.Gold,
    emblem = { WrenFigure(Modifier.fillMaxSize().padding(2.dp), clip = "strained", headOnly = true) },
    // Gold is never the choice that costs something.
    actions = { ChartActions("Keep my letters", onCancel, "New letters", onNewLetters) },
) {
    ChartText("New letters spends your turn and ends your chance at mastery for this expedition.")
    ChartText("Shuffle is free and keeps mastery possible.", color = Palette.Mint)
}

private fun DrawScope.drawPauseIcon(color: Color) {
    val w = size.width * 0.13f
    val h = size.height * 0.4f
    val top = center.y - h / 2
    listOf(-1f, 1f).forEach { side ->
        drawRoundRect(
            color,
            topLeft = Offset(center.x + side * w * 0.95f - w / 2, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(w / 2.5f),
        )
    }
}

/** An arrow dashing left, with speed lines behind it. */
private fun DrawScope.drawRunIcon(color: Color) {
    val s = size.minDimension
    val stroke = s * 0.075f
    val cap = StrokeCap.Round
    val tip = Offset(center.x - s * 0.2f, center.y)
    drawLine(color, tip, Offset(center.x + s * 0.14f, center.y), stroke, cap)
    drawLine(color, tip, tip + Offset(s * 0.13f, -s * 0.13f), stroke, cap)
    drawLine(color, tip, tip + Offset(s * 0.13f, s * 0.13f), stroke, cap)
    drawLine(color.copy(alpha = 0.6f), Offset(center.x + s * 0.06f, center.y - s * 0.15f), Offset(center.x + s * 0.24f, center.y - s * 0.15f), stroke * 0.8f, cap)
    drawLine(color.copy(alpha = 0.6f), Offset(center.x + s * 0.06f, center.y + s * 0.15f), Offset(center.x + s * 0.24f, center.y + s * 0.15f), stroke * 0.8f, cap)
}
