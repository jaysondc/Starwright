package com.starwright.game.ui.battle

import androidx.activity.compose.BackHandler
import com.starwright.game.ui.info.Markup
import com.starwright.game.ui.info.KeyColors
import com.starwright.game.ui.codex.drawCharmIcon
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starwright.game.BuildConfig
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.EnemyEvent
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Hit
import com.starwright.game.logic.HitKind
import com.starwright.game.logic.Items
import com.starwright.game.logic.Levels
import com.starwright.game.logic.Phase
import com.starwright.game.logic.WordPreview
import com.starwright.game.ui.art.drawFear
import com.starwright.game.ui.battle.fx.starColor
import com.starwright.game.logic.intent
import com.starwright.game.ui.GameViewModel
import com.starwright.game.ui.Rewards
import com.starwright.game.ui.SceneKind
import com.starwright.game.ui.Screen
import com.starwright.game.ui.Stage
import com.starwright.game.ui.adaptive.AdaptiveSplit
import com.starwright.game.ui.adaptive.SplitMode
import com.starwright.game.ui.art.Starfield
import com.starwright.game.ui.art.drawEnemy
import com.starwright.game.ui.art.drawHero
import com.starwright.game.ui.art.drawWounds
import com.starwright.game.ui.art.rememberIdlePhase
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.battle.fx.EnemyTiming
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.battle.fx.FxLayer
import com.starwright.game.ui.battle.fx.StrikeTiming
import com.starwright.game.ui.battle.fx.rememberFxClock
import com.starwright.game.ui.battle.fx.shakeAt
import com.starwright.game.ui.debug.BattleDebugPanel
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.LocalInfo
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Palette
import kotlin.math.exp
import kotlin.math.sin

@Composable
fun BattleScreen(vm: GameViewModel) {
    val state by vm.battle.collectAsStateWithLifecycle()
    val words by vm.words.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val stage by vm.stage.collectAsStateWithLifecycle()
    val debug by vm.debug.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val leaveAsk by vm.leaveAsk.collectAsStateWithLifecycle()
    val battle = state ?: return
    val index = (screen as? Screen.Battle)?.index ?: 0
    val anchors = remember { FxAnchors() }
    val density = LocalDensity.current

    BackHandler { vm.askLeave() }

    // Lethal and overkill depend on the enemy's health, so it's part of the key too.
    val preview = remember(battle.board, battle.selection, battle.emberReady, battle.brace, battle.charms, battle.wordsCast, battle.enemyHp, words) {
        words?.let { com.starwright.game.logic.BattleEngine.preview(battle, it) } ?: WordPreview(battle.word, false, 0)
    }
    val actions = remember(vm) {
        BoardActions(
            onTile = vm::tapTile,
            onWordLetter = vm::tapWordLetter,
            onClear = vm::clearWord,
            onCast = vm::cast,
            onShuffle = vm::shuffle,
            onNewLetters = vm::newLetters,
            onItem = vm::useItem,
            onConfirmPick = vm::confirmPick,
            onCancelPick = vm::cancelPick,
        )
    }

    // Camera shake: big words shake hard; enemy hits give a short jolt.
    val strikeClock = rememberFxClock(stage.strike?.id, stage.strike?.let { StrikeTiming.totalMs(it) } ?: 0)
    val enemyClock = rememberFxClock(stage.enemyAct?.id, stage.enemyAct?.let { EnemyTiming.of(it.move).totalMs } ?: 0)
    val shake = with(density) {
        val s = stage.strike?.let { shakeAt(strikeClock.value, StrikeTiming.impactMs(it), it.tier * 2.5f.dp.toPx()) } ?: Offset.Zero
        val e = stage.enemyAct?.let { ev ->
            EnemyTiming.hitTimes(ev.move, EnemyTiming.of(ev.move)).fold(Offset.Zero) { acc, h -> acc + if (ev.hits.isNotEmpty()) shakeAt(enemyClock.value, h, 4.dp.toPx()) else Offset.Zero }
        } ?: Offset.Zero
        s + e
    }
    val scene = stage.scene

    Box(Modifier.fillMaxSize()) {
        Starfield(Modifier.fillMaxSize(), seed = battle.enemy.id.hashCode())
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = shake.x; translationY = shake.y }) {
            AdaptiveSplit(
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                first = { m, mode ->
                    val bottomInset = if (mode == SplitMode.SIDE_BY_SIDE || mode == SplitMode.BOOK) {
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    } else Modifier
                    SideEffect { anchors.sceneMode = mode }
                    BattleScene(
                        state = battle, stage = stage, mode = mode, anchors = anchors,
                        strikeMs = strikeClock.value, enemyMs = enemyClock.value,
                        // While a real word is ready to cast, the scene shows what it will do.
                        aim = preview.takeIf { it.valid && battle.phase == Phase.PLAYER_TURN && !stage.busy && !leaveAsk },
                        onBack = vm::askLeave, onDebug = vm::debugTogglePanel,
                        modifier = m.then(bottomInset).onGloballyPositioned { anchors.scene = it.boundsInRoot() },
                    )
                },
                // The spelling prompt is for the first battle only; after that the empty bar stays quiet.
                second = { m, _ -> BoardPanel(battle, preview, stage, anchors, actions, m, showPrompt = stats.battlesWon == 0) },
            )
        }
        LowHealthVignette(battle.heroVitality, active = !battle.isOver)
        FxLayer(
            strike = stage.strike,
            enemyAct = stage.enemyAct,
            // A companion is won over, not destroyed: it doesn't dissolve.
            dissolveKey = scene?.takeIf { it.kind == SceneKind.VICTORY && it.index < 0 && !battle.enemy.companion }?.kind,
            enemyLook = battle.enemy.look,
            anchors = anchors,
            modifier = Modifier.fillMaxSize(),
        )
        if (scene != null) {
            if (scene.done && (scene.kind == SceneKind.VICTORY || scene.kind == SceneKind.DEFEAT)) {
                EndOverlay(
                    state = battle,
                    rewards = stage.rewards,
                    hasNext = battle.phase == Phase.VICTORY && vm.hasNextBattle(index),
                    onRetry = vm::retry,
                    onMap = vm::leaveBattle,
                    onNext = { vm.startBattle(index + 1) },
                )
            } else {
                SceneOverlay(scene, battle.enemy, anchors, vm::advanceScene, vm::skipScene, stage = battle.stage)
            }
        }
        if (leaveAsk) LeaveDialog(battle.enemy.name, onPause = vm::pauseBattle, onRunAway = vm::runAway, onStay = vm::cancelLeave)
        if (BuildConfig.DEBUG && debug.panelOpen) BattleDebugPanel(vm, battle)
    }
}

// ---- Scene: hero vs. enemy -----------------------------------------------------------------

/** Per-frame poses for both combatants, worked out from the current animations. */
private data class Poses(
    val enemyDx: Float = 0f, val enemyDy: Float = 0f, val enemyAlpha: Float = 1f, val enemyFlash: Float = 0f,
    val heroDx: Float = 0f, val heroDy: Float = 0f, val heroAlpha: Float = 1f, val heroFlash: Float = 0f, val heroTilt: Float = 0f,
    /** -1 mirrors Wren to face away from the enemy. */
    val heroFacing: Float = 1f,
    /** Opacity of Wren's name and health bar. */
    val heroBars: Float = 1f,
    /** Dust kicked up while running: x offset from Wren's spot, and age from 0 (fresh) to 1 (gone). */
    val heroDust: List<Offset> = emptyList(),
)

@Composable
private fun rememberPoses(state: BattleState, stage: Stage, strikeMs: Float, enemyMs: Float, distance: Float): Poses {
    val density = LocalDensity.current
    val entrance = remember { Animatable(if (stage.scene?.kind == SceneKind.INTRO) 0f else 1f) }
    val introKey = stage.scene?.takeIf { it.kind == SceneKind.INTRO && it.index < 0 }
    LaunchedEffect(introKey != null) {
        if (introKey != null) { entrance.snapTo(0f); entrance.animateTo(1f, tween(1300, easing = FastOutSlowInEasing)) } else entrance.snapTo(1f)
    }
    val ending = remember { Animatable(0f) }
    val endingKind = stage.scene?.kind?.takeIf { it == SceneKind.VICTORY || it == SceneKind.DEFEAT }
    LaunchedEffect(endingKind) { if (endingKind != null) { ending.snapTo(0f); ending.animateTo(1f, tween(1300)) } else ending.snapTo(0f) }
    // Running away: one clock for the turn, the dash and the dust settling, matched to the view model's beat.
    val flee = remember { Animatable(0f) }
    val fleeing = stage.scene?.kind == SceneKind.FLEE
    LaunchedEffect(fleeing) { if (fleeing) { flee.snapTo(0f); flee.animateTo(1f, tween(FLEE_MS, easing = LinearEasing)) } else flee.snapTo(0f) }

    return with(density) {
        var p = Poses(enemyDx = (1 - entrance.value) * 320.dp.toPx(), enemyAlpha = entrance.value)
        // The enemy reels from the word that just landed, and shudders a little as each glyph arrives.
        stage.strike?.let { s ->
            val impact = StrikeTiming.impactMs(s)
            val dt = strikeMs - impact
            val tier = s.tier
            val knock = if (dt >= 0) (14 + tier * 7).dp.toPx() * exp(-dt / 160f) * kotlin.math.cos(dt / 45f) else 0f
            val nudge = s.letters.indices.sumOf { i ->
                val d = strikeMs - StrikeTiming.arrivalMs(s, i)
                if (d in 0f..140f) (4.dp.toPx() * (1 - d / 140f)).toDouble() else 0.0
            }.toFloat()
            val flash = if (dt in 0f..220f) 1 - dt / 220f else 0f
            // Wren leans into the cast while the letters fly.
            val lean = if (strikeMs < impact) minOf(1f, strikeMs / 200f) * 8.dp.toPx() else 8.dp.toPx() * exp(-(strikeMs - impact) / 200f)
            p = p.copy(enemyDx = p.enemyDx + knock + nudge, enemyFlash = flash, heroDx = lean)
        }
        // The enemy winds up and lunges for attacks; for board moves it rears up to cast.
        stage.enemyAct?.let { e -> p = enemyActPose(p, e, enemyMs, distance) }
        // Endings: the defeated side fades or falls.
        val companion = state.enemy.companion
        // Endings: a defeated enemy fades upward; a companion drifts over to Wren instead; an escaping enemy flies off;
        // otherwise a lost battle leaves Wren slumped.
        if (endingKind == SceneKind.VICTORY && !companion) p = p.copy(enemyAlpha = 1f - ending.value, enemyDy = -ending.value * 20.dp.toPx())
        if (endingKind == SceneKind.VICTORY && companion) p = p.copy(enemyDx = -distance * 0.55f * ending.value, enemyDy = -ending.value * 30.dp.toPx())
        if (state.isOver && endingKind == null && state.phase == Phase.VICTORY && !companion) p = p.copy(enemyAlpha = 0f)
        if (endingKind == SceneKind.DEFEAT && state.escaped) p = p.copy(enemyDx = ending.value * distance * 0.8f, enemyDy = -ending.value * 160.dp.toPx(), enemyAlpha = 1f - ending.value)
        if (endingKind == SceneKind.DEFEAT && !state.escaped) p = p.copy(heroTilt = -14f * ending.value, heroDy = ending.value * 16.dp.toPx(), heroAlpha = 1f - 0.45f * ending.value)
        if (fleeing) p = fleePose(p, flee.value, distance)
        p
    }
}

/** Matches the view model's FLEE_RUN_MS, so the dialogue starts as the dust settles. */
private const val FLEE_MS = 1300

/**
 * Wren runs from the fight: a startled hop as she turns away, then a sprint off the left edge, bobbing and
 * leaning into it, with puffs of dust behind her. The enemy bounces with glee and takes a step forward.
 */
private fun androidx.compose.ui.unit.Density.fleePose(p: Poses, f: Float, distance: Float): Poses {
    val turnEnd = 0.16f
    val runEnd = 0.8f
    val sprint = distance * 1.7f
    fun runDx(at: Float): Float {
        val q = ((at - turnEnd) / (runEnd - turnEnd)).coerceIn(0f, 1f)
        return -sprint * q * q
    }
    val gloat = p.copy(
        enemyDx = p.enemyDx - 14.dp.toPx() * minOf(1f, f * 3f),
        enemyDy = p.enemyDy - 12.dp.toPx() * kotlin.math.abs(sin(f * Math.PI.toFloat() * 4f)) * (1f - f),
    )
    if (f < turnEnd) {
        val k = f / turnEnd
        val turn = FastOutSlowInEasing.transform(k)
        return gloat.copy(heroFacing = 1f - 2f * turn, heroDy = -12.dp.toPx() * sin(k * Math.PI.toFloat()))
    }
    val q = ((f - turnEnd) / (runEnd - turnEnd)).coerceIn(0f, 1f)
    val dust = (0 until 6).mapNotNull { i ->
        val born = turnEnd + 0.02f + i * 0.09f
        val age = (f - born) / 0.28f
        if (age in 0f..1f) Offset(runDx(born) + 14.dp.toPx(), age) else null
    }
    return gloat.copy(
        heroFacing = -1f,
        heroDx = runDx(f),
        heroDy = if (q < 1f) -kotlin.math.abs(sin(q * Math.PI.toFloat() * 5f)) * 9.dp.toPx() else 0f,
        heroTilt = -9f * minOf(1f, q * 5f),
        heroAlpha = if (q > 0.75f) (1f - (q - 0.75f) / 0.25f).coerceAtLeast(0f) else 1f,
        heroBars = 1f - 0.65f * q,
        heroDust = dust,
    )
}

private fun androidx.compose.ui.unit.Density.enemyActPose(p: Poses, e: EnemyEvent, t: Float, distance: Float): Poses {
    val timing = EnemyTiming.of(e.move)
    return when (e.move) {
        is EnemyMove.Strike, is EnemyMove.Flurry -> {
            val hits = EnemyTiming.hitTimes(e.move, timing)
            var dx = 0f
            var heroDx = 0f
            var heroFlash = 0f
            val first = hits.first()
            if (t < first - 220) dx = 18.dp.toPx() * minOf(1f, t / 250f) // wind up
            hits.forEach { hitMs ->
                val h = hitMs.toFloat()
                when {
                    t in (h - 220f)..h -> dx = 18.dp.toPx() - (distance * 0.55f + 18.dp.toPx()) * ((t - (h - 220)) / 220f)
                    t in h..(h + 200f) -> dx = -distance * 0.55f * (1 - (t - h) / 200f)
                }
                val d = t - h
                if (d in 0f..300f && e.hits.isNotEmpty()) {
                    heroDx -= 16.dp.toPx() * exp(-d / 90f)
                    heroFlash = maxOf(heroFlash, 1 - d / 300f)
                }
            }
            p.copy(enemyDx = p.enemyDx + dx, heroDx = p.heroDx + heroDx, heroFlash = heroFlash)
        }
        is EnemyMove.Siphon -> {
            val pull = if (t in 250f..timing.impactMs.toFloat()) sin((t - 250) / 60f) * 3.dp.toPx() else 0f
            p.copy(enemyDy = -10.dp.toPx() * sin(minOf(1f, t / timing.totalMs) * Math.PI.toFloat()), heroDx = p.heroDx + pull, heroFlash = if (t > timing.impactMs) 0.6f else 0f)
        }
        else -> p.copy(enemyDy = -18.dp.toPx() * sin(minOf(1f, t / 600f) * Math.PI.toFloat()))
    }
}

@Composable
private fun BattleScene(
    state: BattleState,
    stage: Stage,
    mode: SplitMode,
    anchors: FxAnchors,
    strikeMs: Float,
    enemyMs: Float,
    aim: WordPreview?,
    onBack: () -> Unit,
    onDebug: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        TopBar(state, onBack, onDebug)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val density = LocalDensity.current
            val distance = with(density) { maxWidth.toPx() * 0.45f }
            val base = rememberPoses(state, stage, strikeMs, enemyMs, distance)
            val tell = rememberAimTell(aim)
            val poses = with(density) {
                base.copy(
                    heroDx = base.heroDx - tell.charge * 5.dp.toPx(),
                    enemyDx = base.enemyDx + tell.dread * 12.dp.toPx() + tell.tremble.x * tell.dread * 2.5f.dp.toPx(),
                    enemyDy = base.enemyDy + tell.tremble.y * tell.dread * 1.5f.dp.toPx(),
                )
            }
            val hero: @Composable (Modifier) -> Unit = { m ->
                Combatant(
                    name = "Wren", hp = state.heroHp, maxHp = state.heroMaxHp, ward = state.ward, hit = state.heroHit, hpColor = Palette.Teal,
                    intent = null, info = { InfoText.hero(state.heroHp, state.heroMaxHp, state.guard, state.focusPct) }, modifier = m,
                    dx = poses.heroDx, dy = poses.heroDy, alpha = poses.heroAlpha, flash = poses.heroFlash, tilt = poses.heroTilt,
                    facing = poses.heroFacing, barsAlpha = poses.heroBars, dust = poses.heroDust,
                    onCenter = { c, s -> anchors.hero = c; anchors.heroSize = s },
                ) { t -> drawHero(t, state.heroVitality, tell.charge, tell.color) }
            }
            val enemy: @Composable (Modifier) -> Unit = { m ->
                Combatant(
                    name = state.enemy.name, hp = state.enemyHp, maxHp = state.enemy.maxHp, ward = 0, hit = state.enemyHit, hpColor = Palette.Rose,
                    intent = if (state.isOver || stage.scene?.kind == SceneKind.INTRO || stage.scene?.kind == SceneKind.FLEE) null
                        else state.nextMove.intent() + (if (state.windUp) " ×2" else "") +
                            // The Navigator's Compass shows the move after next too.
                            (if (com.starwright.game.logic.Charm.COMPASS in state.charms) "  ›  " + state.upcomingMoves(2).last().intent() else ""),
                    intentInfo = { InfoText.intent(state) }, info = { InfoText.enemy(state.enemy, state.enemyHp) }, modifier = m,
                    dx = poses.enemyDx, dy = poses.enemyDy, alpha = poses.enemyAlpha, flash = poses.enemyFlash,
                    scale = 1f - 0.07f * tell.dread,
                    flicker = state.enemyVitality < 0.3f && !state.isOver,
                    projected = aim?.totalDamage ?: 0,
                    marks = state.enemy.phases.map { it.atPct },
                    tag = aim?.takeIf { it.lethal }?.let { a -> a.grade?.let { "${it.label} ✦ ${it.star.label}" } ?: "Finish" },
                    tagColor = aim?.grade?.let { starColor(it.star) } ?: Palette.Rose,
                    onCenter = { c, s -> anchors.enemy = c; anchors.enemySize = s },
                ) { t ->
                    drawEnemy(state.enemy.look, t, state.enemy.role == com.starwright.game.logic.Role.ELITE, stage = state.stage)
                    // A companion is being caught, not hurt: no cracks.
                    if (!state.enemy.companion) drawWounds(state.enemyVitality, t)
                    drawFear(tell.dread, t)
                }
            }
            if (maxHeight > maxWidth * 1.25f) {
                Column(Modifier.fillMaxSize()) {
                    enemy(Modifier.fillMaxWidth(0.72f).weight(1f).align(Alignment.End))
                    hero(Modifier.fillMaxWidth(0.62f).weight(1f).align(Alignment.Start))
                }
            } else {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceEvenly) {
                    hero(Modifier.weight(1f).fillMaxHeight())
                    enemy(Modifier.weight(if (state.enemy.boss) 1.35f else 1.1f).fillMaxHeight())
                }
            }
        }
        Text(
            text = state.message,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            maxLines = if (mode == SplitMode.TABLETOP) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun TopBar(state: BattleState, onBack: () -> Unit, onDebug: () -> Unit) {
    val info = LocalInfo.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("‹ Map", color = Palette.Mist, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 6.dp, horizontal = 4.dp))
        // Chips sit at the right and scroll sideways when there are more than fit.
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) { StatusChips(state) }
        }
        Text("Turn ${state.turn}", color = Palette.Mist, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
        RoundButton("?", Palette.Teal) { info.show(InfoText.help(), anchorY = 0f, sticky = true) }
        if (BuildConfig.DEBUG) RoundButton("🐞", Palette.Dusk, onDebug)
    }
}

/** Charms, the familiar, and everything that's in effect right now, on either side. */
@Composable
private fun StatusChips(state: BattleState) {
        state.charms.filter { !it.familiar }.forEach { charm -> Chip(charm.label.substringAfterLast(' '), Palette.Teal, InfoText.charm(charm)) }
        state.familiar?.let { FamiliarChip(it, state.familiarCharge) }
        state.turnsToEscape?.takeIf { !state.isOver }?.let { left -> Chip("Escapes in $left", KeyColors.Hazard, InfoText.escape(state.enemy.name, left)) }
        if (state.ward > 0) Chip("Ward ${state.ward}", KeyColors.Guard, InfoText.ward(state.ward))
        if (state.emberReady) Chip("Ember +${Items.EMBER_BOOST_PCT}%", Palette.Gold, InfoText.ember())
        if (state.brace > 0) Chip("Braced −${state.brace}", Palette.Rose, InfoText.braced(state.enemy.name, state.brace))
        if (state.scorch > 0) Chip("Scorch ${state.scorch}", KeyColors.Hazard, InfoText.scorched(state.scorch))
        if (state.dazed) Chip("Dazed", KeyColors.Hazard, InfoText.dazed())
        if (state.muted > 0) Chip("Muted ${state.muted}", KeyColors.Hazard, InfoText.muted(state.muted))
        if (state.barbTurns > 0) Chip("Barbs ${state.barbs}", KeyColors.Hazard, InfoText.barbs(state.enemy.name, state.barbs, state.barbTurns))
        if (state.enemy.phases.isNotEmpty() && !state.isOver) Chip("Stage ${state.stage + 1}/${state.enemy.phases.size + 1}", Palette.Gold, InfoText.stage(state))
        if (state.traits.tideRhythm) Chip(if (state.highTide) "High tide" else "Low tide +${com.starwright.game.logic.Enemies.LOW_TIDE_PCT}%", KeyColors.Tide, InfoText.tide(state))
        state.traits.deafTo?.let { Chip("Deaf: ${it.plural}", KeyColors.Guard, InfoText.deaf(state.enemy.name, it)) }
        if (state.baseHide > 0) Chip("Hide ${state.baseHide}", KeyColors.Guard, InfoText.hide(state))
        if (state.hushed) Chip("Hushed", KeyColors.Guard, InfoText.hushed(state.enemy.name))
        if (state.weakened) Chip("Next hit ½", KeyColors.Frost, InfoText.weakened(state.enemy.name))
        if (state.echo > 0) Chip("Echo +${state.echo}", KeyColors.Hazard, InfoText.echo(state.enemy.name, state.echo))
        if (state.stolen.isNotEmpty()) Chip("Stolen ${state.stolen.size}", KeyColors.Hazard, InfoText.stolen(state.enemy.name, state.stolen))
        if (state.stolenStars.isNotEmpty()) Chip("Stars taken ${state.stolenStars.size}", KeyColors.Hazard, InfoText.stolenStars(state.enemy.name, state.stolenStars))
        if (state.enemyScorch > 0) Chip("Burning ${state.enemyScorch}", KeyColors.Comet, InfoText.burning(state.enemy.name, state.enemyScorch))
}

@Composable
private fun RoundButton(text: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.padding(start = 8.dp).size(30.dp).background(color, RoundedCornerShape(50)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Palette.Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
}

@Composable
private fun Chip(text: String, color: Color, card: InfoCard) {
    Text(
        text,
        color = Palette.Ink,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .padding(start = 5.dp)
            .background(color, RoundedCornerShape(50))
            .holdForInfo(card = { card })
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

@Composable
private fun Combatant(
    name: String,
    hp: Int,
    maxHp: Int,
    ward: Int,
    hit: Hit?,
    hpColor: Color,
    intent: String?,
    info: () -> InfoCard,
    modifier: Modifier = Modifier,
    intentInfo: () -> InfoCard = info,
    dx: Float = 0f,
    dy: Float = 0f,
    alpha: Float = 1f,
    flash: Float = 0f,
    tilt: Float = 0f,
    facing: Float = 1f,
    barsAlpha: Float = 1f,
    dust: List<Offset> = emptyList(),
    scale: Float = 1f,
    flicker: Boolean = false,
    /** Damage the word being spelled would deal; that part of the health bar blinks. */
    projected: Int = 0,
    /** Where a multi-stage enemy changes, in % of max HP. */
    marks: List<Int> = emptyList(),
    /** A label under the figure, e.g. "Finish" when the word would defeat it. */
    tag: String? = null,
    tagColor: Color = Palette.Rose,
    onCenter: (Offset, Float) -> Unit,
    draw: DrawScope.(Float) -> Unit,
) {
    val t = rememberIdlePhase()
    val firstHitId = remember { hit?.id }
    val flick = if (flicker) {
        val f by rememberInfiniteTransition(label = "flicker").animateFloat(0.55f, 1f, infiniteRepeatable(tween(140, easing = LinearEasing), RepeatMode.Reverse), label = "f")
        f
    } else 1f

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
        if (intent != null) {
            Text(
                "Next: $intent",
                color = Palette.GoldPale,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(Palette.Dusk.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .holdForInfo(card = intentInfo)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        } else {
            Spacer(Modifier.height(20.dp))
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
            val figureHeight = minOf(maxHeight, maxWidth / 0.9f)
            if (dust.isNotEmpty()) {
                Canvas(Modifier.size(width = figureHeight * 0.9f, height = figureHeight)) {
                    dust.forEach { (dx, age) ->
                        val c = Offset(center.x + dx, size.height * 0.94f - age * 10.dp.toPx())
                        val r = size.minDimension * (0.05f + 0.08f * age)
                        val a = 0.5f * (1f - age)
                        drawCircle(Palette.Mist.copy(alpha = a), radius = r, center = c)
                        drawCircle(Palette.Mist.copy(alpha = a * 0.8f), radius = r * 0.7f, center = c + Offset(r * 0.8f, r * 0.25f))
                    }
                }
            }
            Box(
                Modifier
                    .size(width = figureHeight * 0.9f, height = figureHeight)
                    .onGloballyPositioned { val b = it.boundsInRoot(); onCenter(b.center, b.height) }
                    .graphicsLayer {
                        translationX = dx
                        translationY = dy
                        rotationZ = tilt
                        scaleX = facing * scale
                        scaleY = scale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                        this.alpha = alpha * flick
                    },
            ) {
                Canvas(Modifier.fillMaxSize().holdForInfo(card = info)) {
                    draw(t)
                    if (flash > 0f) drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f * flash), Color.Transparent), center = center, radius = size.minDimension / 2))
                    if (ward > 0) drawCircle(Color(0xFFDDE6FF).copy(alpha = 0.25f + 0.1f * sin(t * 6.28f)), radius = size.minDimension * 0.48f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
                }
                HitPopup(hit, skipId = firstHitId, modifier = Modifier.align(Alignment.Center))
            }
            if (tag != null) FinishTag(tag, tagColor, Modifier.align(Alignment.BottomCenter))
        }
        Text(name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alpha(barsAlpha))
        HpBar(hp, maxHp, hpColor, Modifier.fillMaxWidth(0.85f).alpha(barsAlpha).holdForInfo(card = info), projected = projected, marks = marks)
    }
}

/** A health bar. [marks] are the shares (in %) where a multi-stage enemy changes, drawn as notches. */
@Composable
private fun HpBar(hp: Int, maxHp: Int, color: Color, modifier: Modifier = Modifier, projected: Int = 0, marks: List<Int> = emptyList()) {
    val fraction = remember { Animatable(hp / maxHp.toFloat()) }
    // A trailing "ghost" bar shows how much was just lost, then drains after it.
    val ghost = remember { Animatable(hp / maxHp.toFloat()) }
    LaunchedEffect(hp, maxHp) {
        val target = hp / maxHp.toFloat()
        fraction.animateTo(target, tween(320))
        kotlinx.coroutines.delay(250)
        ghost.animateTo(target, tween(500))
    }
    val low = hp / maxHp.toFloat() < 0.3f
    val pulse = if (low) {
        val p by rememberInfiniteTransition(label = "low").animateFloat(0.6f, 1f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "p")
        p
    } else 1f
    Box(
        modifier
            .padding(top = 4.dp)
            .height(18.dp)
            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50)),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(ghost.value.coerceIn(0f, 1f)).background(Color.White.copy(alpha = 0.35f), RoundedCornerShape(50)))
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.value.coerceIn(0f, 1f))
                .graphicsLayer { alpha = pulse }
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.75f), color)), RoundedCornerShape(50)),
        )
        if (projected > 0) {
            // The part of the bar the word would take blinks.
            val blink by rememberInfiniteTransition(label = "proj").animateFloat(0.3f, 0.9f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "pb")
            Canvas(Modifier.matchParentSize()) {
                val from = (hp - projected).coerceAtLeast(0) / maxHp.toFloat() * size.width
                val to = fraction.value.coerceIn(0f, 1f) * size.width
                if (to > from) {
                    drawRoundRect(
                        Color.White.copy(alpha = blink),
                        topLeft = Offset(from, 0f),
                        size = androidx.compose.ui.geometry.Size(to - from, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2),
                    )
                }
            }
        }
        if (marks.isNotEmpty()) Canvas(Modifier.matchParentSize()) {
            marks.forEach { pct ->
                val x = size.width * pct / 100f
                drawLine(Color.Black.copy(alpha = 0.6f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                drawLine(Palette.GoldPale.copy(alpha = 0.8f), Offset(x, size.height * 0.2f), Offset(x, size.height * 0.8f), strokeWidth = 1.dp.toPx())
            }
        }
        Text(
            "$hp / $maxHp",
            color = Color.White,
            style = TextStyle(fontSize = 11.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, platformStyle = PlatformTextStyle(includeFontPadding = false)),
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** A familiar in the top bar: a ring fills one quarter per turn, and it acts when the ring is full. */
@Composable
private fun FamiliarChip(charm: com.starwright.game.logic.Charm, charge: Int) {
    val full = charge >= com.starwright.game.logic.Charms.FAMILIAR_TURNS
    val pulse = if (full) {
        val p by rememberInfiniteTransition(label = "fam").animateFloat(0.6f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "fp")
        p
    } else 1f
    Row(
        Modifier
            .padding(start = 5.dp)
            .background(Palette.Teal.copy(alpha = 0.25f + 0.25f * (if (full) pulse else 0f)), RoundedCornerShape(50))
            .holdForInfo(card = { InfoText.familiar(charm, charge) })
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(12.dp)) {
            drawCircle(Palette.Dusk, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
            drawArc(
                Palette.Teal, startAngle = -90f, sweepAngle = 360f * charge / com.starwright.game.logic.Charms.FAMILIAR_TURNS, useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
        Text(" ${charm.label}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** "Finish", or the overkill grade and the star it would forge, pulsing under an enemy about to fall. */
@Composable
private fun FinishTag(text: String, color: Color, modifier: Modifier) {
    val pop = remember(text) { Animatable(0.4f) }
    LaunchedEffect(text) { pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f)) }
    val pulse by rememberInfiniteTransition(label = "tag").animateFloat(1f, 1.08f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "tp")
    Text(
        text.uppercase(),
        color = Palette.Ink,
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp,
        maxLines = 1,
        modifier = modifier
            .graphicsLayer { scaleX = pop.value * pulse; scaleY = pop.value * pulse }
            .background(color, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 2.dp),
    )
}

/** How the scene reacts to the word being spelled: Wren's charge, the enemy's dread and its trembling. */
private class AimTell(val charge: Float, val color: Color, val dread: Float, val tremble: Offset)

@Composable
private fun rememberAimTell(aim: WordPreview?): AimTell {
    val tier = aim?.tier ?: 0
    // Any real word starts the charge; each damage tier adds to it.
    val charge by androidx.compose.animation.core.animateFloatAsState(if (aim != null) (0.18f + 0.164f * tier).coerceAtMost(1f) else 0f, tween(280), label = "charge")
    // A finishing word frightens the enemy; a bigger overkill frightens it more.
    val dreadTarget = when {
        aim == null || !aim.lethal -> 0f
        else -> (0.55f + 0.15f * ((aim.grade?.ordinal ?: -1) + 1)).coerceAtMost(1f)
    }
    val dread by androidx.compose.animation.core.animateFloatAsState(dreadTarget, tween(300), label = "dread")
    val shake = if (dread > 0.01f) {
        val a by rememberInfiniteTransition(label = "tremble").animateFloat(0f, 6.2832f, infiniteRepeatable(tween(120, easing = LinearEasing)), label = "ta")
        Offset(sin(a), kotlin.math.cos(a * 1.3f))
    } else Offset.Zero
    return AimTell(charge, tierColor(tier), dread, shake)
}

/** A damage, heal or ward number that floats up and fades. Each new [Hit.id] plays once. */
@Composable
private fun HitPopup(hit: Hit?, skipId: Long?, modifier: Modifier = Modifier) {
    if (hit == null) return
    val progress = remember(hit.id) { Animatable(if (hit.id == skipId) 1f else 0f) }
    LaunchedEffect(hit.id) { if (progress.value < 1f) progress.animateTo(1f, tween(1200)) }
    val p = progress.value
    if (p >= 1f) return
    val density = LocalDensity.current
    val (prefix, color) = when (hit.kind) {
        HitKind.HEAL -> "+" to Palette.Mint
        HitKind.WARD -> "◈" to Color(0xFFDDE6FF)
        HitKind.DAMAGE -> "−" to Palette.Gold
    }
    Text(
        text = prefix + hit.amount,
        color = color,
        fontSize = (30 + minOf(hit.amount, 40) / 3).sp,
        fontWeight = FontWeight.Black,
        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 3f), 8f)),
        modifier = modifier.graphicsLayer {
            translationY = -p * with(density) { 44.dp.toPx() }
            alpha = 1f - p * p
            val s = if (p < 0.15f) 0.5f + p / 0.15f * 0.9f else 1.4f - 0.4f * ((p - 0.15f) / 0.85f)
            scaleX = s
            scaleY = s
        },
    )
}

// ---- End of battle -------------------------------------------------------------------------

@Composable
private fun EndOverlay(state: BattleState, rewards: Rewards, hasNext: Boolean, onRetry: () -> Unit, onMap: () -> Unit, onNext: () -> Unit) {
    val won = state.phase == Phase.VICTORY
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
    // Charms from first wins and from achievements, together.
    val newCharms = (rewards.charms + rewards.achievements.mapNotNull { it.reward }).distinct()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f * enter.value))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
            // Landscape phones: two columns, with the buttons always on screen.
            val short = maxHeight < 520.dp && maxWidth > maxHeight
            val roomy = maxHeight >= 700.dp
            val available = maxHeight
            val card = Modifier
                .graphicsLayer { scaleX = 0.85f + 0.15f * enter.value; scaleY = scaleX; alpha = enter.value }
                .background(Palette.NightHigh, RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp)
            val buttons: @Composable () -> Unit = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onMap) { Text("Map") }
                    if (won && hasNext) Button(onClick = onNext) { Text("Next battle") }
                    if (!won) Button(onClick = onRetry) { Text("Try again") }
                }
            }
            if (short) {
                Row(card.widthIn(max = 780.dp).heightIn(max = available), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EndHeader(state, won, compact = true)
                        EndSummary(state, won)
                        Spacer(Modifier.size(2.dp))
                        buttons()
                    }
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) { EndRewards(newCharms, rewards, state, won) }
                }
            } else {
                Column(card.widthIn(max = 440.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    EndHeader(state, won, compact = !roomy)
                    Column(
                        Modifier.weight(1f, fill = false).padding(top = 10.dp).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EndSummary(state, won)
                        EndRewards(newCharms, rewards, state, won)
                    }
                    Spacer(Modifier.size(14.dp))
                    buttons()
                }
            }
        }
    }
}

@Composable
private fun EndHeader(state: BattleState, won: Boolean, compact: Boolean) {
    val spin = rememberIdlePhase(6000)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (won) {
            Canvas(Modifier.size(if (compact) 40.dp else 64.dp)) {
                val r = size.minDimension / 2
                drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.6f), Color.Transparent)), radius = r)
                drawPath(starPath(center.x, center.y, r * 0.7f, r * 0.25f, spin = spin * 6.28f / 4), Palette.GoldPale)
            }
        }
        Text(
            when {
                won -> "A star relit"
                state.escaped -> "${state.enemy.name} got away"
                else -> "The dark holds"
            },
            style = MaterialTheme.typography.headlineSmall, color = if (won) Palette.Gold else Palette.Rose,
        )
        Text(
            when {
                won && state.enemy.companion -> "${state.enemy.name} joins you."
                won -> "${state.enemy.name} fades back into the night."
                state.escaped -> "It flies off after ${state.enemy.traits.escapeTurn} turns. Spell fast and long."
                else -> "${state.enemy.name} was too much this time."
            },
            color = Palette.Mist, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EndSummary(state: BattleState, won: Boolean) {
    state.bestWord?.let { Text("Best word: ${it.word} (${it.damage})", color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
    // A graded finish left a star tile on the board for the next battle.
    if (won) state.finish?.let { grade ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(24.dp)) {
                drawCircle(starColor(grade.star), radius = size.minDimension / 2)
                drawStarIcon(grade.star, center, size.minDimension * 0.3f)
            }
            Spacer(Modifier.size(6.dp))
            Text(
                "${grade.label}! A ${grade.star.label.lowercase()} tile waits on the next board.",
                color = starColor(grade.star), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center,
            )
        }
    }
    if (won && state.stolen.isNotEmpty()) {
        Text("Recovered: " + state.stolen.joinToString(", ") { it.label }, color = Palette.GoldPale, fontWeight = FontWeight.SemiBold)
    }
    if (won && state.drops.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Found:", color = Palette.Mist)
            state.drops.forEach { item ->
                Canvas(Modifier.size(22.dp)) { drawItemIcon(item) }
                Text(item.label, color = Palette.GoldPale, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun EndRewards(newCharms: List<com.starwright.game.logic.Charm>, rewards: Rewards, state: BattleState, won: Boolean) {
    if (newCharms.isNotEmpty()) {
        SectionLabel(
            when {
                newCharms.all { it.familiar } -> if (newCharms.size == 1) "New familiar" else "New familiars"
                newCharms.size == 1 -> "New charm"
                else -> "New charms"
            },
        )
        newCharms.forEach { charm ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Canvas(Modifier.size(22.dp)) { drawCharmIcon(charm, true) }
                Spacer(Modifier.size(8.dp))
                Column {
                    Text(charm.label, color = Palette.Teal, fontWeight = FontWeight.Bold)
                    Text(Markup.render(InfoText.charmEffect(charm)), fontSize = 13.sp, lineHeight = 17.sp)
                }
            }
        }
        Text("Wear charms from the map.", color = Palette.Mist, fontSize = 12.sp)
    }
    if (rewards.achievements.isNotEmpty()) {
        SectionLabel("Achievements")
        rewards.achievements.forEach { unlock ->
            val color = Palette.tier(unlock.tier, unlock.achievement.isLadder)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Canvas(Modifier.size(16.dp)) {
                    val r = size.minDimension / 2
                    drawPath(starPath(center.x, center.y, r, r * 0.38f), color)
                }
                Spacer(Modifier.size(8.dp))
                Text(unlock.title, color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
    if (rewards.xp > 0) {
        SectionLabel(if (rewards.leveledUp) "Level up" else "Experience")
        Text("+${rewards.xp} XP", color = Palette.Gold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        if (rewards.leveledUp) {
            Text(
                "Level ${rewards.levelTo} · ${Levels.rank(rewards.levelTo)}",
                color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            )
            (rewards.levelFrom + 1..rewards.levelTo).mapNotNull { Levels.reward(it) }.forEach { reward ->
                Text(Markup.render("{${reward.label}}: ${reward.describe()}."), fontSize = 13.sp, lineHeight = 17.sp)
            }
        }
    }
    if (rewards.refunded.isNotEmpty()) {
        Text(
            "Items used in this battle are back: " + rewards.refunded.groupingBy { it.label }.eachCount().entries.joinToString(", ") { (l, n) -> if (n > 1) "$l ×$n" else l } + ".",
            color = Palette.Mist, fontSize = 13.sp, textAlign = TextAlign.Center,
        )
    }
    Spacer(Modifier.size(2.dp))
    if (won) Text("Wren's health is fully restored.", color = Palette.Mist, fontSize = 13.sp)
    Text("Words cast: ${state.wordsCast} · Turns: ${state.turn}", color = Palette.Mist, fontSize = 13.sp)
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
}

// ---- Leaving mid-battle --------------------------------------------------------------------

/**
 * Asked when leaving a fight that isn't over. Pausing keeps everything for later; running away is spelled
 * out, since it gives the battle up. Tapping outside keeps fighting.
 */
@Composable
private fun LeaveDialog(enemyName: String, onPause: () -> Unit, onRunAway: () -> Unit, onStay: () -> Unit) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f * enter.value))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onStay)
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .graphicsLayer { scaleX = 0.9f + 0.1f * enter.value; scaleY = scaleX; alpha = enter.value }
                .widthIn(max = 400.dp)
                .background(Palette.NightHigh, RoundedCornerShape(24.dp))
                .border(1.dp, Palette.Dusk, RoundedCornerShape(24.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Leave the battle?", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            LeaveOption(
                title = "Pause",
                body = "$enemyName waits right here. Resume from the map.",
                color = Palette.Teal,
                icon = { c -> drawPauseIcon(c) },
                onClick = onPause,
            )
            LeaveOption(
                title = "Run away",
                body = "Give up this fight. It starts over next time, and items you used stay used.",
                color = Palette.Rose,
                icon = { c -> drawRunIcon(c) },
                onClick = onRunAway,
            )
            TextButton(onClick = onStay, modifier = Modifier.align(Alignment.End)) {
                Text("Keep fighting", color = Palette.Mist, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LeaveOption(title: String, body: String, color: Color, icon: DrawScope.(Color) -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.1f), shape)
            .border(1.5.dp, color.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(38.dp).background(color.copy(alpha = 0.18f), RoundedCornerShape(50))) { icon(color) }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(body, color = Palette.Mist, fontSize = 13.sp, lineHeight = 17.sp)
        }
    }
}

private fun DrawScope.drawPauseIcon(color: Color) {
    val w = size.width * 0.13f
    val h = size.height * 0.4f
    val top = center.y - h / 2
    listOf(-1f, 1f).forEach { side ->
        drawRoundRect(
            color,
            topLeft = Offset(center.x + side * w * 0.95f - w / 2, top),
            size = androidx.compose.ui.geometry.Size(w, h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2.5f),
        )
    }
}

/** An arrow dashing left, with speed lines behind it. */
private fun DrawScope.drawRunIcon(color: Color) {
    val s = size.minDimension
    val stroke = s * 0.075f
    val cap = androidx.compose.ui.graphics.StrokeCap.Round
    val tip = Offset(center.x - s * 0.2f, center.y)
    drawLine(color, tip, Offset(center.x + s * 0.14f, center.y), stroke, cap)
    drawLine(color, tip, tip + Offset(s * 0.13f, -s * 0.13f), stroke, cap)
    drawLine(color, tip, tip + Offset(s * 0.13f, s * 0.13f), stroke, cap)
    drawLine(color.copy(alpha = 0.6f), Offset(center.x + s * 0.06f, center.y - s * 0.15f), Offset(center.x + s * 0.24f, center.y - s * 0.15f), stroke * 0.8f, cap)
    drawLine(color.copy(alpha = 0.6f), Offset(center.x + s * 0.06f, center.y + s * 0.15f), Offset(center.x + s * 0.24f, center.y + s * 0.15f), stroke * 0.8f, cap)
}
