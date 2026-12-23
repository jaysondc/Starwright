package com.starwright.game.ui.battle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Levels
import com.starwright.game.logic.Role
import com.starwright.game.ui.Rewards
import com.starwright.game.ui.art.rememberFrameClock
import com.starwright.game.ui.adaptive.SplitMode
import com.starwright.game.ui.drawChartGround
import com.starwright.game.ui.StarEmblem
import com.starwright.game.ui.ChartWell
import com.starwright.game.ui.ChartEyebrow
import com.starwright.game.ui.ChartButton
import com.starwright.game.ui.ChartActions
import com.starwright.game.ui.BrassMedallion
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.art.svg.StripArt
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.battle.fx.starColor
import com.starwright.game.ui.codex.drawCharmIcon
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette

/** One reward, floated up over the stage. */
private class Reward(val text: String, val bg: Color, val ink: Color, val edge: Color? = null, val info: InfoCard? = null, val icon: (androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit)? = null)

/**
 * A win, without a card to close: the star is named, the rewards float up over the stage as chips, and the board dims
 * while Wren takes her bow. Continue walks on to the next fight along the strip. Winning a chapter's last fight relights
 * the region (the stage lights up behind) and names its constellation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WinOverlay(
    state: BattleState,
    rewards: Rewards,
    anchors: FxAnchors,
    beaten: Set<String>,
    status: com.starwright.game.ui.ExpeditionStatus?,
    onNext: () -> Unit,
    onMap: () -> Unit,
    backLabel: String = "Map",
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val chapter = remember(state.enemy.id) { Campaign.chapterOf(state.enemy) }
    val info = remember(chapter) { chapter?.let { StripArt.info(ctx, it.number) } }
    val relit = chapter != null && Campaign.isRelit(chapter, beaten) && state.enemy.role != Role.ELITE &&
        Campaign.required(chapter).lastOrNull()?.id == state.enemy.id
    val next = status?.onward
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(if (relit) 2600 else 1600, easing = FastOutSlowInEasing)) }

    // A level gained is a chip like any other reward: hold it to see what the level gives. No dialog to close.
    val levelCard = if (rewards.leveledUp) InfoCard("Level ${rewards.levelTo} · ${Levels.rank(rewards.levelTo)}",
        (rewards.levelFrom + 1..rewards.levelTo).mapNotNull { l -> Levels.reward(l)?.let { "${it.label} · ${it.describe()}" } }.ifEmpty { listOf("Wren grows stronger.") }) else null
    val newCharms = if (state.guardianGear) rewards.charms.toList() else (rewards.charms + rewards.achievements.mapNotNull { it.reward }).distinct()
    val chips = buildList {
        if (state.enemy.role == Role.ELITE && state.expeditionStats?.defeated?.get(state.enemy.id) == null)
            add(Reward("◆ ${state.enemy.name.removePrefix("The ")} seal", Palette.NightHigh, Palette.Gold))
        if (rewards.xp > 0) add(Reward("+${(rewards.xp * (enter.value * 1.1f).coerceAtMost(1f)).toInt()} XP", Palette.Mint, Palette.Ink))
        if (rewards.leveledUp) add(Reward("Level ${rewards.levelTo} · ${Levels.rank(rewards.levelTo)}", Palette.Gold, Palette.Ink, info = levelCard))
        state.drops.groupingBy { it }.eachCount().forEach { (item, n) ->
            add(Reward("${item.label} ×$n", Palette.NightHigh, Palette.GoldPale, Palette.Mist.copy(alpha = 0.45f), InfoText.item(item, n, null)) { drawItemIcon(item) })
        }
        if (state.stolen.isNotEmpty()) add(Reward("Recovered: " + state.stolen.joinToString(", ") { it.label }, Palette.NightHigh, Palette.GoldPale, Palette.Teal))
        newCharms.forEach { c -> add(Reward((if (c.familiar) "New familiar · " else "New charm · ") + c.label, Palette.NightHigh, Palette.Teal, Palette.Teal, InfoText.charm(c)) { drawCharmIcon(c, true) }) }
        rewards.achievements.forEach { u ->
            val col = Palette.tier(u.tier, u.achievement.isLadder)
            add(Reward(u.title, Palette.NightHigh, col, col) { val r = size.minDimension / 2; drawPath(starPath(center.x, center.y, r, r * 0.38f), col) })
        }
        status?.let { add(Reward(it.mastery, Palette.NightHigh, Palette.GoldPale, Palette.Gold)) }
        if (relit && state.enemy.companion) add(Reward("${state.enemy.name} joins you", Palette.Mint, Palette.Ink))
        if (next != null) state.finish?.let { g -> add(Reward("${g.label}! A ${g.star.label.lowercase()} tile waits on the next board", Palette.NightHigh, starColor(g.star), starColor(g.star))) }
    }

    val clock = rememberFrameClock()
    val full = LocalTileSettings.current.motion == TileMotion.FULL
    val stage = anchors.scene
    if (stage.height <= 0f) return
    // Under the characters, or beside them when the board is: the recap never covers the bow.
    val stacked = anchors.sceneMode == SplitMode.STACKED
    val top = if (stacked) with(density) { stage.bottom.toDp() } else 0.dp
    val start = if (stacked) 0.dp else with(density) { stage.right.toDp() }
    // The board dims: input waits while the win plays.
    Box(Modifier.fillMaxSize().padding(top = top, start = start).background(Brush.verticalGradient(0f to Palette.Night.copy(alpha = (if (stacked) 0.7f else 0.9f) * enter.value), 0.75f to Palette.Night.copy(alpha = (if (stacked) 0.8f else 0.92f) * enter.value), 0.92f to Palette.Night.copy(alpha = enter.value))))
    Column(
        Modifier.fillMaxSize().padding(top = top, start = start)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(if (stacked) WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom else WindowInsetsSides.Vertical + WindowInsetsSides.End))
            .padding(start = 16.dp, end = 16.dp, top = if (stacked) 4.dp else 16.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val shape = RoundedCornerShape(24.dp)
        val rays = (status?.diamonds ?: 0) >= 25
        Box(Modifier.weight(1f), contentAlignment = if (stacked) Alignment.TopCenter else Alignment.Center) {
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxWidth()
                    .graphicsLayer { val a = (enter.value * 4f).coerceIn(0f, 1f); alpha = a; translationY = (1f - a) * 24.dp.toPx() }
                    .clip(shape)
                    .drawBehind {
                        drawChartGround(Palette.Gold, Offset(size.width / 2, 34.dp.toPx()), 60.dp.toPx(), state.enemy.id.length, if (full) clock.value else 0f, if (relit) 1f else 0.6f)
                        if (rays) repeat(12) { i ->
                            val angle = i * Math.PI / 6
                            val radius = size.minDimension * enter.value * .43f
                            drawPath(starPath(center.x + radius * kotlin.math.cos(angle).toFloat(), center.y + radius * kotlin.math.sin(angle).toFloat(), 6.dp.toPx(), 2.dp.toPx()), Palette.GoldPale.copy(alpha = 0.5f))
                        }
                    }
                    .border(1.5.dp, Palette.Gold.copy(alpha = 0.6f), shape)
                    .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StarNamed(if (relit) "Every star named" else "Star named", if (relit) info?.constellation ?: chapter?.title.orEmpty() else state.enemy.name)
                Column {
                    val words = listOfNotNull(state.bestWord) + state.runnersUp
                    if (words.isNotEmpty()) ChartEyebrow(if (words.size == 1) "Best word" else "Best words")
                    ResultWords(words)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    chips.forEachIndexed { i, r -> RewardChip(r, ((enter.value * (chips.size + 2) - i - 1)).coerceIn(0f, 1f)) }
                }
                if (relit) RelitCard(state, chapter, info?.constellation, beaten)
            }
        }
        // At the foot: walk on, or back to the chart.
        Box(Modifier.widthIn(max = 520.dp).fillMaxWidth().graphicsLayer { alpha = ((enter.value - 0.35f) / 0.4f).coerceIn(0f, 1f) }) {
            val away = if (backLabel == "Map") "Chart" else backLabel
            if (next != null) ChartActions(next, onNext, away, onMap)
            else ChartButton(if (backLabel == "Map") "Back to the chart" else "Back to ${backLabel.lowercase()}", true, Modifier.fillMaxWidth(), onMap)
        }
    }
}

/** The name won back, beside its star in brass. */
@Composable
private fun StarNamed(eyebrow: String, name: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        BrassMedallion(Palette.Gold, Modifier.padding(start = 4.dp).size(52.dp), starlit = true) { StarEmblem() }
        Column(Modifier.weight(1f)) {
            ChartEyebrow(eyebrow)
            Text(name, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 25.sp)
        }
    }
}

@Composable
private fun RewardChip(r: Reward, t: Float) {
    Row(
        Modifier
            .graphicsLayer { alpha = t; translationY = (1f - t) * 40f; scaleX = 0.8f + 0.2f * t; scaleY = scaleX }
            .then(if (r.info != null) Modifier.holdForInfo({ r.info }) else Modifier)
            .background(r.bg, RoundedCornerShape(50))
            .then(if (r.edge != null) Modifier.border(1.5.dp, r.edge, RoundedCornerShape(50)) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        r.icon?.let { Canvas(Modifier.size(16.dp)) { it() }; Spacer(Modifier.width(6.dp)) }
        Text(r.text, color = r.ink, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
    }
}

/** The relight's summary: the constellation finished, the region lit, and any hidden star still to find. */
@Composable
private fun RelitCard(state: BattleState, chapter: com.starwright.game.logic.Chapter?, constellation: String?, beaten: Set<String>) {
    chapter ?: return
    val elite = chapter.battles.firstOrNull { it.role == Role.ELITE }
    ChartWell {
        Text("${chapter.title} is lit again", color = Palette.Gold, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        RelitLine("✦", "${constellation ?: "Its constellation"}: every star named", "Its lines draw in on Wren's Star Chart")
        RelitLine("◎", "The region wakes", "Its lights come back on, and stay on")
        if (chapter.number == 10) RelitLine("☾", "Act II · Midnight", "The gate is open. Find the next path on the Star Chart.")
        // Tansy opens the slot. On the old gear rules it was Wick.
        if (state.guardianGear && chapter.number == 3) RelitLine("✦", "Companion slot open", "Choose Tansy in the tent to gain Ward every four turns.")
        if (!state.guardianGear && chapter.number == 7) RelitLine("✦", "Companion slot open", "Choose Wick in the tent to cleanse hazards every four turns.")
        if (elite != null) RelitLine("◆", if (elite.id in beaten) "Hidden star lit" else "Hidden star still dark", if (elite.id in beaten) "${elite.name} gave it up" else "Beat ${elite.name} to light it")
    }
}

@Composable
private fun RelitLine(mark: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(mark, color = Palette.Gold, fontSize = 16.sp, modifier = Modifier.width(26.dp))
        Column {
            Text(title, color = Palette.GoldPale, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            Text(body, color = Palette.Mist, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
internal fun ResultWords(words: List<com.starwright.game.logic.BestWord>) {
    words.forEach { best ->
        Row(Modifier.fillMaxWidth().holdForInfo({ InfoText.result(best) }).padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f)) {
                if (best.faces.isEmpty()) Text(best.word, color = Palette.GoldPale)
                else {
                    val perRow = tilesPerRow(best.faces.size, maxWidth.value)
                    val side = minOf(36.dp, maxWidth / perRow - 3.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        best.faces.chunked(perRow).forEach { line ->
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                line.forEach { LetterTile(it, side, recap = true) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("✦ ${best.damage}", color = Palette.GoldPale, fontWeight = FontWeight.Bold)
        }
    }
}

/** One row while the tiles stay readable in [width] dp, then rows of even length, so no letter is left on its own. */
internal fun tilesPerRow(letters: Int, width: Float): Int {
    val most = (width / 27f).toInt().coerceAtLeast(1)
    val rows = (letters + most - 1) / most
    return if (rows <= 1) letters.coerceAtLeast(1) else (letters + rows - 1) / rows
}
