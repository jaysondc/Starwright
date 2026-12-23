package com.starwright.game.ui.battle

import com.starwright.game.logic.StarKind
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
import androidx.compose.foundation.layout.PaddingValues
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
import com.starwright.game.logic.Charm
import com.starwright.game.logic.Item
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
import com.starwright.game.ui.ExpeditionStatus
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.mutableStateOf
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
import com.starwright.game.logic.wordShieldTurns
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
    val atFork by vm.atFork.collectAsStateWithLifecycle()
    val expedition by vm.expeditionStatus.collectAsStateWithLifecycle()
    val stage by vm.stage.collectAsStateWithLifecycle()
    val debug by vm.debug.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val leaveAsk by vm.leaveAsk.collectAsStateWithLifecycle()
    val beaten by vm.beaten.collectAsStateWithLifecycle()
    val walkFrom by vm.walkFrom.collectAsStateWithLifecycle()
    val fromDebug by vm.fromDebug.collectAsStateWithLifecycle()
    val backLabel = if (fromDebug) "Debug" else "Map"
    val live = rememberWren()
    val battle = state ?: return
    val status = expedition.takeUnless { fromDebug }
    val anchors = remember { FxAnchors() }
    val density = LocalDensity.current

    BackHandler { if (stage.shuffled != null) vm.backToBoard() else vm.askLeave() }

    // Lethal and overkill depend on the enemy's health, so it's part of the key too.
    val preview = remember(battle, words) {
        words?.let { com.starwright.game.logic.BattleEngine.preview(battle, it) } ?: WordPreview(battle.word, false, 0)
    }
    val confirmRedraw = remember(battle.enemy.id) { mutableStateOf(false) }
    if (confirmRedraw.value) AlertDialog(
        onDismissRequest = { confirmRedraw.value = false },
        title = { Text("Give up mastery this run?") },
        text = { Text("New letters spends your turn and ends your chance at mastery for this expedition. Shuffle is free and keeps mastery possible.") },
        confirmButton = { TextButton({ confirmRedraw.value = false; vm.newLetters() }) { Text("New letters") } },
        dismissButton = { TextButton({ confirmRedraw.value = false }) { Text("Cancel") } },
    )
    val actions = remember(vm, confirmRedraw, status?.eligible) {
        BoardActions(
            onTile = vm::tapTile,
            onWordLetter = vm::tapWordLetter,
            onClear = vm::clearWord,
            onCast = vm::cast,
            onShuffle = vm::shuffle,
            onNewLetters = { if (status?.eligible == true) confirmRedraw.value = true else vm.newLetters() },
            onItem = vm::useItem,
            onConfirmPick = vm::confirmPick,
            onCancelPick = vm::cancelPick,
        )
    }

    // Camera shake: big words shake hard; enemy hits give a short jolt.
    val strikeClock = rememberFxClock(stage.strike?.id, stage.strike?.let { StrikeTiming.totalMs(it) } ?: 0, stage.strike?.let { StrikeTiming.impactMs(it) } ?: 0, stage.strike?.let { StrikeTiming.slowMs(it) } ?: 0)
    val enemyClock = rememberFxClock(stage.enemyAct?.id, stage.enemyAct?.let { EnemyTiming.of(it.move).totalMs } ?: 0, enemy = stage.enemyAct?.let { EnemyTiming.of(it.move) })
    // Casts shake through Wren's rig (only the stage); an enemy hit jolts the whole screen.
    val shake = with(density) {
        val s = stage.strike?.let { com.starwright.game.ui.battle.fx.StarBeats.shakeOffset(it, strikeClock.value, 1.dp.toPx()) } ?: Offset.Zero
        val e = stage.enemyAct?.let { ev ->
            EnemyTiming.hitTimes(ev.move, EnemyTiming.of(ev.move)).fold(Offset.Zero) { acc, h -> acc + if (ev.damage > 0) shakeAt(enemyClock.value, h, 4.dp.toPx()) else Offset.Zero }
        } ?: Offset.Zero
        s + e
    }
    val scene = stage.scene
    val aim = preview.takeIf { it.valid && battle.phase == Phase.PLAYER_TURN && !stage.busy && !leaveAsk }
    val trailXp by vm.trailXp.collectAsStateWithLifecycle()
    val trailLoot by vm.trailLoot.collectAsStateWithLifecycle()
    WordChime(aim)
    DriveWren(live, battle, stage, aim)
    val chapter = remember(battle.enemy.id) { com.starwright.game.logic.Campaign.chapterOf(battle.enemy) }
    val cleared = chapter?.let { routeLights(it, battle, beaten) } ?: 0
    val eliteLit = chapter?.battles?.any { it.role == com.starwright.game.logic.Role.ELITE && it.id in beaten } == true

    Box(Modifier.fillMaxSize().background(Palette.Night)) {
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = shake.x; translationY = shake.y }) {
            AdaptiveSplit(
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                first = { m, mode ->
                    val bottomInset = if (mode == SplitMode.SIDE_BY_SIDE || mode == SplitMode.BOOK) {
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    } else Modifier
                    SideEffect { anchors.sceneMode = mode }
                    Column(m.then(bottomInset).onGloballyPositioned { anchors.scene = it.boundsInRoot() }) {
                        BattleHeader(battle, vm::askLeave, vm::debugTogglePanel, backLabel)
                        BattleStage(
                            status = status,
                            state = battle, stage = stage, anchors = anchors, strikeMs = strikeClock.value, enemyMs = enemyClock.value,
                            aim = aim, live = live, cleared = cleared, eliteLit = eliteLit, walkFrom = walkFrom, trailLoot = trailLoot, onSkip = vm::skipAhead,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        )
                    }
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
        if (scene != null && !atFork) {
            if (scene.done && scene.kind == SceneKind.VICTORY) {
                WinOverlay(
                    state = battle, rewards = stage.rewards, anchors = anchors, beaten = beaten,
                    status = status,
                    onNext = vm::continueRoute, onMap = vm::leaveBattle, backLabel = backLabel,
                )
            } else if (scene.done && scene.kind == SceneKind.DEFEAT) {
                EndOverlay(
                    state = battle,
                    rewards = stage.rewards,
                    status = status,
                    onRetry = vm::retry,
                    onMap = vm::leaveBattle,
                    backLabel = backLabel,
                )
            } else {
                if (scene.walk && scene.index < 0 && (trailXp > 0 || trailLoot.isNotEmpty())) {
                    Column(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(20.dp)
                        .widthIn(max = 520.dp).fillMaxWidth().background(Palette.NightHigh, RoundedCornerShape(16.dp)).padding(12.dp)) {
                        Text((listOf("+$trailXp XP") + trailLoot.map { it.label }).joinToString("   ·   "),
                            color = Palette.Mint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                SceneOverlay(scene, battle.enemy, anchors, vm::advanceScene, vm::skipScene, stage = battle.stage, onSkipWalk = vm::skipWalk, onSkipTitle = vm::skipTitle)
            }
        }
        if (leaveAsk) LeaveDialog(battle.enemy.name, onPause = vm::pauseBattle, onRunAway = vm::runAway, onStay = vm::cancelLeave)
        if (BuildConfig.DEBUG && debug.panelOpen) BattleDebugPanel(vm, battle) { id -> live.play(id, com.starwright.game.ui.art.AnimClock.now()) }
    }
}

// ---- Scene: hero vs. enemy -----------------------------------------------------------------

/** Per-frame poses for both combatants, worked out from the current animations. */
internal data class Poses(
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
internal fun rememberPoses(state: BattleState, stage: Stage, strikeMs: Float, enemyMs: Float, distance: Float, walking: Boolean = false): Poses {
    val density = LocalDensity.current
    // Walking on from the last fight, the foe is already standing on the strip and pans in with it: no slide of its own.
    val entrance = remember { Animatable(if (stage.scene?.kind == SceneKind.INTRO && !walking) 0f else 1f) }
    val introKey = stage.scene?.takeIf { it.kind == SceneKind.INTRO && it.index < 0 && !walking }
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
        // The enemy's reel, flash and squash at each hit come from Wren's rig with the cast ([StageFx]).
        stage.strike?.let { s ->
            val impact = StrikeTiming.impactMs(s)
            // Wren leans into the cast while the letters fly.
            val lean = if (strikeMs < impact) minOf(1f, strikeMs / 200f) * 8.dp.toPx() else 8.dp.toPx() * exp(-(strikeMs - impact) / 200f)
            p = p.copy(heroDx = lean)
        }
        // The enemy winds up and lunges for attacks; for board moves it rears up to cast.
        stage.enemyAct?.let { e -> p = enemyActPose(p, e, enemyMs, distance) }
        // Endings: the defeated side fades or falls.
        val companion = state.enemy.companion
        // Endings: a defeated enemy fades upward; a companion drifts over to Wren instead; an escaping enemy flies off;
        // otherwise a lost battle leaves Wren slumped. Between the killing blow and the ending the foe stays up, reeling
        // from the hit, so its dissolve starts from where it stood.
        if (endingKind == SceneKind.VICTORY && !companion) p = p.copy(enemyAlpha = 1f - ending.value, enemyDy = -ending.value * 20.dp.toPx())
        if (endingKind == SceneKind.VICTORY && companion) p = p.copy(enemyDx = -distance * 0.55f * ending.value, enemyDy = -ending.value * 30.dp.toPx())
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
                if (d in 0f..300f && e.damage > 0) {
                    heroDx -= 16.dp.toPx() * exp(-d / 90f)
                    heroFlash = maxOf(heroFlash, 1 - d / 300f)
                }
            }
            p.copy(enemyDx = p.enemyDx + dx, heroDx = p.heroDx + heroDx, heroFlash = heroFlash)
        }
        is EnemyMove.Siphon -> {
            val pull = if (t in 250f..timing.impactMs.toFloat()) sin((t - 250) / 60f) * 3.dp.toPx() else 0f
            p.copy(heroDx = p.heroDx + pull, heroFlash = if (e.damage > 0 && t > timing.impactMs) 0.6f else 0f)
        }
        else -> p // The creature rig owns the cast and recovery.
    }
}

/**
 * Charms, the familiar, and everything that's in effect right now, on either side, as badge marks: each status gets
 * its family's colour and its own icon, with turns or stacks in a bubble; charms are medallions.
 */
internal fun marks(state: BattleState, enemy: Boolean = false): List<Mark> = buildList {
    fun status(key: String, name: String, glyph: Glyph, family: StatusFamily, count: Any?, card: InfoCard) =
        add(Mark.Status(key, name, glyph, family, count?.toString(), card))
    if (!enemy) {
        state.charms.filter { !it.familiar }.forEach { charm -> add(Mark.Charm(charm, state.isEnhanced(charm), InfoText.charm(charm, state), asleep = state.stasis > 0)) }
        state.familiar?.let {
            val charge = if (state.foxForm != null) null else state.familiarCharge / com.starwright.game.logic.Charms.FAMILIAR_TURNS.toFloat()
            add(Mark.Charm(it, false, if (state.foxForm != null) InfoText.charm(it) else InfoText.familiar(it, state), charge?.coerceIn(0f, 1f), asleep = state.stasis > 0))
        }
        state.turnsToEscape?.takeIf { !state.isOver }?.let { left -> status("escape", "Escape", Glyph.ESCAPE, StatusFamily.POWER, left, InfoText.escape(state.enemy.name, left)) }
        if (state.haloProtection) {
            val source = if (state.familiar == Charm.LANTERN_KEEPER && state.phase == Phase.PLAYER_TURN) "Lantern Keeper" else "Halo"
            status("halo", source, Glyph.HALO, StatusFamily.GUARD, null, InfoCard(source,
                listOf("Blocks direct hits and lingering damage on the enemy’s turn."), tag = "This turn"))
        }
        if (state.salted && state.phase == Phase.PLAYER_TURN)
            status("salt", "Clarity Salt", Glyph.WARD, StatusFamily.GUARD, 1, InfoText.item(Item.CLARITY_SALT, state.available(Item.CLARITY_SALT), state))
        if (state.ward > 0) status("ward", "Ward", Glyph.WARD, StatusFamily.GUARD, state.ward, InfoText.ward(state.ward))
        if (state.emberReady) status("ember", "Ember Vial", Glyph.CHARGED, StatusFamily.POWER, null, InfoText.ember())
        if (state.scorch > 0) status("scorched", "Scorched", Glyph.SCORCHED, StatusFamily.HURT, state.scorch, InfoText.scorched(state.scorch))
        if (state.dazed) status("dazed", "Dazed", Glyph.DAZED, StatusFamily.HOLD, null, InfoText.dazed())
        if (state.muted > 0) status("muted", "Muted", Glyph.MUTED, StatusFamily.HOLD, state.muted, InfoText.muted(state.muted))
        if (state.barbTurns > 0) status("barbs", "Barbs", Glyph.BARBS, StatusFamily.HURT, state.barbTurns, InfoText.barbs(state.enemy.name, state.barbs, state.barbTurns))
        if (state.turnsLost > 0 && state.petrified) status("petrified", "Petrified", Glyph.PETRIFIED, StatusFamily.HOLD, state.turnsLost, InfoText.petrified(state.turnsLost))
        else if (state.turnsLost > 0) status("stunned", "Stunned", Glyph.STUNNED, StatusFamily.HOLD, state.turnsLost, InfoText.stunned(state.turnsLost))
        if (state.venomTurns > 0) status("venom", "Venom", Glyph.VENOM, StatusFamily.HURT, state.venomTurns, InfoText.venom(state))
        if (state.woundTurns > 0) status("wound", "Wound", Glyph.WOUND, StatusFamily.HURT, state.wound, InfoText.wound(state))
        if (state.hexTurns > 0) status("hex", "Hex", Glyph.HEX, StatusFamily.HURT, state.hexTurns, InfoText.hex(state))
        if (state.stasis > 0) status("stasis", "Stasis", Glyph.STASIS, StatusFamily.HOLD, state.stasis, InfoText.stasis(state.stasis))
        if (state.steady > 0 && state.turnsLost == 0) status("steady", "Steady", Glyph.STEADFAST, StatusFamily.MEND, state.steady, InfoText.steady(state.steady))
        return@buildList
    }
    if (state.enemy.phases.isNotEmpty() && !state.isOver) status("stage", "Stage", Glyph.STAGE, StatusFamily.POWER, "${state.stage + 1}/${state.enemy.phases.size + 1}", InfoText.stage(state))
    if (state.enemy.shifts && !state.isOver) status("shift", "Shifting weakness", Glyph.SHIFT, StatusFamily.POWER,
        state.enemy.phases.drop(state.stage).firstOrNull { it.weakness != null }?.atPct, InfoText.shift(state))
    if (state.panes > 0) status("panes", "Mirror", Glyph.MIRROR, StatusFamily.GUARD, state.panes, InfoText.panes(state))
    if (state.windUp) status("windup", "Wind Up", Glyph.WIND_UP, StatusFamily.POWER, "×2", InfoText.intent(state))
    if (state.echo > 0) status("echo", "Echo", Glyph.ECHO, StatusFamily.POWER, state.echo, InfoText.echo(state))
    if (state.brace > 0) status("brace", "Brace", Glyph.BRACE, StatusFamily.GUARD, state.brace, InfoText.braced(state.enemy.name, state.brace))
    if (state.wordShieldTurns > 0) status("wordShield", "Word shield", Glyph.THICK_HIDE, StatusFamily.GUARD, "5+",
        InfoCard("Word shield", listOf("Words under five letters deal no direct damage. Tiles and lingering damage still work."), tag = "${state.wordShieldTurns} turns"))
    if (state.baseHide > 0) status("hide", "Thick Hide", Glyph.THICK_HIDE, StatusFamily.GUARD, state.baseHide, InfoText.hide(state))
    state.traits.deafTo?.let { status("deaf", "Deaf", Glyph.DEAF, StatusFamily.GUARD, null, InfoText.deaf(state.enemy.name, it)) }
    if (state.traits.tideRhythm) status("tide", if (state.highTide) "High tide" else "Low tide", Glyph.TIDE,
        if (state.highTide) StatusFamily.GUARD else StatusFamily.MEND, if (state.highTide) "½" else "+", InfoText.tide(state))
    if (state.frozen) status("frozen", "Frozen", Glyph.FROZEN, StatusFamily.COLD, null, InfoCard("Frozen", listOf(StarKind.COMET.effect), tag = "Skips a move"))
    else if (state.hushed) status("hushed", "Hushed", Glyph.HUSHED, StatusFamily.HOLD, 1, InfoText.hushed(state.enemy.name))
    if (state.weakened) status("chilled", "Chilled", Glyph.CHILLED, StatusFamily.COLD, null, InfoText.weakened(state.enemy.name))
    if (state.moonTurns > 0) status("veil", "Moon veil", Glyph.VEIL, StatusFamily.COLD, state.moonTurns, InfoCard("Moon veil", listOf("Its hits deal ~half~."), tag = "${state.moonTurns} turns"))
    if (state.stolen.isNotEmpty()) status("stolen", "Pilfered", Glyph.PILFER, StatusFamily.HOLD, state.stolen.size, InfoText.stolen(state.enemy.name, state.stolen))
    if (state.stolenStars.isNotEmpty()) status("stars", "Stars taken", Glyph.SNUFF, StatusFamily.HOLD, state.stolenStars.size, InfoText.stolenStars(state.enemy.name, state.stolenStars))
    if (state.bleedTurns > 0) status("bleed", "Bleed", Glyph.POISON, StatusFamily.HURT, state.bleedTurns,
        InfoCard("Bleed", listOf("Deals ^${state.bleedPower}^ damage before each of its moves."), tag = "${state.bleedTurns} turns"))
    if (state.starPoisonTurns > 0) status("poison", "Poison", Glyph.POISON, StatusFamily.HURT, state.starPoisonTurns, InfoCard("Poison", listOf("Deals ^${state.poisonDamage}^ damage before each of its moves."), tag = "${state.starPoisonTurns} turns"))
    if (state.celestialBurn > 0) status("flare", "Flare", Glyph.FLARE, StatusFamily.HURT, state.celestialBurn, InfoText.burning(state.enemy.name, state.celestialBurn))
    if (state.enemyScorch > 0) status("burn", "Scorched", Glyph.SCORCHED, StatusFamily.HURT, state.enemyScorch, InfoText.burning(state.enemy.name, state.enemyScorch))
}

@Composable
private fun RoundButton(text: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.padding(start = 8.dp).size(30.dp).background(color, RoundedCornerShape(50)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Palette.Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
}

/** "Finish", or the overkill grade and the star it would forge, pulsing under an enemy about to fall. */
@Composable
internal fun FinishTag(text: String, color: Color, modifier: Modifier) {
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
internal class AimTell(val charge: Float, val color: Color, val dread: Float, val tremble: Offset)

@Composable
internal fun rememberAimTell(aim: WordPreview?): AimTell {
    val tier = aim?.tier ?: 0
    // Any real word starts the charge; each damage tier adds to it.
    val charge by androidx.compose.animation.core.animateFloatAsState(if (aim != null) (0.18f + 0.164f * tier).coerceAtMost(1f) else 0f, tween(280), label = "charge")
    val dreadTarget = if (aim == null) 0f else (tier - 2).coerceAtLeast(0) * .22f
    val dread by androidx.compose.animation.core.animateFloatAsState(dreadTarget, tween(300), label = "dread")
    val shake = if (dread > 0.01f) {
        val a by rememberInfiniteTransition(label = "tremble").animateFloat(0f, 6.2832f, infiniteRepeatable(tween(120, easing = LinearEasing)), label = "ta")
        Offset(sin(a), kotlin.math.cos(a * 1.3f))
    } else Offset.Zero
    return AimTell(charge, tierColor(tier), dread, shake)
}

/** A damage, heal or ward number that floats up and fades. Each new [Hit.id] plays once. */
@Composable
internal fun HitPopup(hit: Hit?, skipId: Long?, modifier: Modifier = Modifier) {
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
private fun EndOverlay(state: BattleState, rewards: Rewards, status: ExpeditionStatus?, onRetry: () -> Unit, onMap: () -> Unit, backLabel: String = "Map") {
    val won = state.phase == Phase.VICTORY
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
    // Charms from first wins and from achievements, together.
    val newCharms = if (state.guardianGear) rewards.charms.toList() else (rewards.charms + rewards.achievements.mapNotNull { it.reward }).distinct()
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
                    OutlinedButton(onClick = onMap) { Text(when {
                        status?.ended == true -> "Return to Map"
                        status != null -> "Pause"
                        else -> backLabel
                    }) }
                    if (status != null || backLabel == "Debug") Button(onClick = onRetry) {
                        Text(if (status?.ended == true) "Prepare Again" else "Try again")
                    }
                }
            }
            if (short) {
                Row(card.widthIn(max = 780.dp).heightIn(max = available), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EndHeader(state, won, compact = true)
                        Spacer(Modifier.size(2.dp))
                        buttons()
                    }
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EndSummary(state, won, status)
                        EndRewards(newCharms, rewards, state, won)
                    }
                }
            } else {
                Column(card.widthIn(max = 440.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    EndHeader(state, won, compact = !roomy)
                    Column(
                        Modifier.weight(1f, fill = false).padding(top = 10.dp).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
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
private fun EndSummary(state: BattleState, won: Boolean, status: ExpeditionStatus?) {
    status?.defeat?.let {
        Text(it, color = Palette.GoldPale, textAlign = TextAlign.Center)
        Text(status.mastery, color = Palette.Mist, textAlign = TextAlign.Center)
    }
    state.bestWord?.let { best ->
        Text("Best word: ${best.word} (${best.damage})", color = Color.White, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, modifier = Modifier.holdForInfo({ InfoText.result(best) }))
    }
    // A graded finish left a celestial tile on the board for the next battle.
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
        Text("Choose charms in the tent before departure.", color = Palette.Mist, fontSize = 12.sp)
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
                body = "End this expedition. You’ll restart at the first fight of this area. Items you used stay spent.",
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

/** Chart marks only publish a whole chapter. Within a run the current enemy implies the cleared prefix. */
internal fun routeLights(chapter: com.starwright.game.logic.Chapter, battle: BattleState, beaten: Set<String>): Int {
    val required = com.starwright.game.logic.Campaign.required(chapter)
    val place = chapter.battles.indexOfFirst { it.id == battle.enemy.id }
    val before = chapter.battles.take(place.coerceAtLeast(0)).count { it.role != com.starwright.game.logic.Role.ELITE }
    val won = battle.phase == Phase.VICTORY && battle.enemy.role != com.starwright.game.logic.Role.ELITE
    return maxOf(required.count { it.id in beaten }, before + if (won) 1 else 0)
}
