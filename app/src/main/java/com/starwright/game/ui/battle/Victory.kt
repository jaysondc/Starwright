package com.starwright.game.ui.battle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Levels
import com.starwright.game.logic.Role
import com.starwright.game.ui.Rewards
import com.starwright.game.ui.info.InfoCard
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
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

    val ready = enter.value >= .99f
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
            add(Reward("${item.label} ×$n", Palette.NightHigh, Palette.GoldPale, Palette.Rose, InfoText.item(item, n, null)) { drawItemIcon(item) })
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

    // Walking on is automatic unless something new needs a look: a level, a charm, a seal, a title, a relit chapter.
    val notable = rewards.leveledUp || newCharms.isNotEmpty() || rewards.achievements.isNotEmpty() || relit || state.stolen.isNotEmpty() ||
        state.enemy.role == Role.ELITE && state.expeditionStats?.defeated?.get(state.enemy.id) == null
    var auto by remember(state.enemy.id) { androidx.compose.runtime.mutableStateOf(next != null && !notable) }
    val countdown = remember(state.enemy.id) { Animatable(0f) }
    LaunchedEffect(auto, ready) {
        if (!auto || !ready) return@LaunchedEffect
        countdown.animateTo(1f, tween(AUTO_WALK_MS, easing = androidx.compose.animation.core.LinearEasing))
        if (auto) onNext()
    }
    Box(
        // A tap anywhere holds the recap so it can be read.
        Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { auto = false },
    ) {
        val stage = anchors.scene
        // The board dims: input waits while the win plays.
        if (stage.height > 0f) with(density) {
            Box(Modifier.fillMaxWidth().padding(top = stage.bottom.toDp()).fillMaxSize().background(Palette.Night.copy(alpha = 0.55f * enter.value)))
        }
        // Keep the recap clear of the characters and scroll long lists above the controls.
        if (stage.height > 0f) with(density) {
            Column(
                Modifier.padding(top = if (anchors.sceneMode == com.starwright.game.ui.adaptive.SplitMode.STACKED) stage.bottom.toDp() else 48.dp,
                    bottom = 166.dp, start = 16.dp, end = 16.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).background(Palette.NightHigh.copy(alpha = .96f), RoundedCornerShape(20.dp)).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if ((status?.diamonds ?: 0) >= 25) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        repeat(12) { i ->
                            val angle = i * Math.PI / 6
                            val radius = size.minDimension * enter.value * .43f
                            val x = center.x + radius * kotlin.math.cos(angle).toFloat()
                            val y = center.y + radius * kotlin.math.sin(angle).toFloat()
                            drawPath(starPath(x, y, 6.dp.toPx(), 2.dp.toPx()), Palette.GoldPale)
                        }
                    }
                }
                val named = if (relit) "${info?.constellation ?: chapter?.title}, every star named" else "“${state.enemy.name}” named"
                StarNamed(named, enter.value, relit)
                ResultWords(listOfNotNull(state.bestWord) + state.runnersUp)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    chips.forEachIndexed { i, r -> RewardChip(r, ((enter.value * (chips.size + 2) - i - 1)).coerceIn(0f, 1f)) }
                }
                if (relit) RelitCard(state, chapter, info?.constellation, beaten)
            }
        }
        // At the foot: walk on, or back to the chart.
        Column(
            Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(horizontal = 16.dp, vertical = 12.dp).widthIn(max = 520.dp).fillMaxWidth()
                .graphicsLayer { alpha = ((enter.value - 0.35f) / 0.4f).coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {

            val primary = next ?: if (backLabel == "Map") "Back to the chart" else "Back to ${backLabel.lowercase()}"
            val glow by rememberInfiniteTransition(label = "go").animateFloat(0.4f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "g")
            Box(
                Modifier.fillMaxWidth().height(54.dp)
                    .background(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.35f * glow), Color.Transparent)), RoundedCornerShape(27.dp))
                    .padding(3.dp)
                    .background(Palette.Gold, RoundedCornerShape(27.dp))
                    .then(if (auto) Modifier.drawBehind {
                        drawRoundRect(Palette.GoldPale, size = androidx.compose.ui.geometry.Size(size.width * countdown.value, size.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
                    } else Modifier)
                    .clickable { auto = false; if (next != null) onNext() else onMap() },
                contentAlignment = Alignment.Center,
            ) { Text(primary, color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1) }
            if (auto) Text("Walking on… tap to stay", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (next != null) Text(
                if (backLabel == "Map") "‹ Back to the chart" else "‹ Back to ${backLabel.lowercase()}", color = Palette.Mist, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                modifier = Modifier.heightIn(min = 48.dp).clickable { auto = false; onMap() }.padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun StarNamed(text: String, t: Float, big: Boolean) {
    val spin = rememberInfiniteTransition(label = "star").animateFloat(0f, 6.283f, infiniteRepeatable(tween(5000)), label = "s").value
    Row(
        Modifier.graphicsLayer { alpha = (t * 3f).coerceIn(0f, 1f); translationY = (1f - (t * 2f).coerceIn(0f, 1f)) * 30f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(if (big) 30.dp else 22.dp)) {
            val r = size.minDimension / 2
            drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.7f), Color.Transparent)), radius = r * 1.4f)
            drawPath(starPath(center.x, center.y, r * 0.85f, r * 0.32f, spin = spin), Palette.GoldPale)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = if (big) 20.sp else 17.sp,
            textAlign = TextAlign.Center,
        )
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
    Column(
        Modifier.fillMaxWidth().background(Palette.NightHigh.copy(alpha = 0.96f), RoundedCornerShape(18.dp))
            .border(1.dp, Palette.Gold.copy(alpha = 0.5f), RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("${chapter.title} is lit again", color = Palette.Gold, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        RelitLine("✦", "${constellation ?: "Its constellation"}: every star named", "Its lines draw in on Wren's Star Chart")
        RelitLine("◎", "The region wakes", "Its lights come back on, and stay on")
        if (chapter.number == 10) RelitLine("☾", "Act II · Midnight", "The gate is open. Find the next path on the Star Chart.")
        if (chapter.number == 7) RelitLine("✦", "Companion slot open", "Choose Wick in the tent to cleanse hazards every four turns.")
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
                    val side = minOf(36.dp, maxWidth / minOf(9, best.faces.size) - 3.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        best.faces.chunked(9).forEach { line ->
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

/** How long a quiet win waits before walking on by itself. */
private const val AUTO_WALK_MS = 2400
