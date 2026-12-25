package com.starwright.game.ui.battle

import com.starwright.game.logic.StarKind
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.starwright.game.logic.Phase
import com.starwright.game.logic.WordPreview
import com.starwright.game.logic.intent
import com.starwright.game.ui.GameViewModel
import com.starwright.game.ui.SceneKind
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import com.starwright.game.ui.Stage
import com.starwright.game.ui.drawChartGround
import com.starwright.game.ui.ChartText
import com.starwright.game.ui.ChartEyebrow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import com.starwright.game.ui.adaptive.AdaptiveSplit
import com.starwright.game.ui.adaptive.SplitMode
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
    val lesson by vm.tutorial.collectAsStateWithLifecycle()
    val status = expedition.takeUnless { fromDebug || lesson != null }
    val anchors = remember { FxAnchors() }
    val density = LocalDensity.current

    BackHandler { if (stage.shuffled != null) vm.backToBoard() else vm.askLeave() }

    // Lethal and overkill depend on the enemy's health, so it's part of the key too.
    val preview = remember(battle, words) {
        words?.let { com.starwright.game.logic.BattleEngine.preview(battle, it) } ?: WordPreview(battle.word, false, 0)
    }
    val cue = rememberCue(lesson, battle, preview, idle = !stage.busy && stage.scene == null && !leaveAsk && battle.phase == Phase.PLAYER_TURN)
    val info = com.starwright.game.ui.info.LocalInfo.current
    // The lesson about holding is done once a card has been opened and put away.
    var reading by remember { mutableStateOf(false) }
    LaunchedEffect(info.card) { if (info.card != null) reading = true else if (reading) { reading = false; vm.heldForInfo() } }
    val history by vm.history.collectAsStateWithLifecycle()
    val calm = lesson == null && !fromDebug && !atFork && !stage.busy && stage.scene == null && stage.shuffled == null && !leaveAsk && battle.phase == Phase.PLAYER_TURN
    ShowTips(battle, history, calm, vm::tipped)
    val confirmRedraw = remember(battle.enemy.id) { mutableStateOf(false) }
    if (confirmRedraw.value) GiveUpMasteryDialog({ confirmRedraw.value = false; vm.newLetters() }) { confirmRedraw.value = false }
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
    WordHaptics(aim)
    StrikeHaptics(stage.strike, strikeClock)
    EnemyHaptics(stage.enemyAct, enemyClock, stage.beats, battle.heroMaxHp)
    HazardHaptics(battle.board, battle.enemy.id, struck = stage.enemyAct?.let { it.damage + it.absorbed > 0 } == true)
    DriveWren(live, battle, stage, aim)
    val chapter = remember(battle.enemy.id) { com.starwright.game.logic.Campaign.chapterOf(battle.enemy) }
    val cleared = chapter?.let { routeLights(it, battle, beaten) } ?: 0
    val eliteLit = chapter?.battles?.any { it.role == com.starwright.game.logic.Role.ELITE && it.id in beaten } == true

    CompositionLocalProvider(LocalCue provides cue) { Box(Modifier.fillMaxSize().background(Palette.Night)) {
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = shake.x; translationY = shake.y }) {
            AdaptiveSplit(
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                first = { m, mode ->
                    val bottomInset = if (mode == SplitMode.SIDE_BY_SIDE || mode == SplitMode.BOOK) {
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    } else Modifier
                    SideEffect { anchors.sceneMode = mode }
                    Column(m.then(bottomInset).onGloballyPositioned { anchors.scene = it.boundsInRoot() }) {
                        lesson?.let { LessonBar(it, battle, preview.valid, scene?.kind, cue?.stalled == true, vm::askLeave) } ?: BattleHeader(battle, vm::askLeave, vm::debugTogglePanel.takeIf { fromDebug || debug.battleMenu }, backLabel)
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
            aid = stage.aid,
            // A companion is won over, not destroyed: it doesn't dissolve.
            dissolveKey = scene?.takeIf { !stage.finished && it.kind == SceneKind.VICTORY && it.index < 0 && it.cutscene == null && !battle.enemy.companion }?.kind,
            // The new star stays up while it talks and through the recap.
            starUp = scene?.kind == SceneKind.VICTORY && (scene.index >= 0 || stage.finished && scene.cutscene == null) && !battle.enemy.companion,
            enemyLook = battle.enemy.look,
            anchors = anchors,
            modifier = Modifier.fillMaxSize(),
        )
        stage.finisher?.let { com.starwright.game.ui.battle.finisher.FinisherLayer(it, battle.enemy, battle.stage, anchors, vm::skipAhead) }
        stage.kill?.let { KillingBlow(it, anchors, vm::skipAhead) }
        if (scene != null && !atFork) {
            if (scene.done && scene.kind == SceneKind.VICTORY) {
                WinOverlay(
                    state = battle, rewards = stage.rewards, anchors = anchors, beaten = beaten,
                    status = status,
                    onNext = vm::continueRoute, onMap = vm::leaveBattle, backLabel = backLabel,
                )
            } else if (scene.done && scene.kind == SceneKind.DEFEAT) {
                DefeatOverlay(
                    state = battle,
                    rewards = stage.rewards,
                    status = status,
                    onRetry = vm::retry,
                    onMap = vm::leaveBattle,
                    backLabel = backLabel,
                )
            } else {
                if (scene.walk && scene.index < 0 && (trailXp > 0 || trailLoot.isNotEmpty())) {
                    // What the last fight gave, on a scrap of the chart while Wren walks.
                    val shape = RoundedCornerShape(16.dp)
                    val under = anchors.sceneMode == SplitMode.STACKED
                    Column(Modifier.align(if (under) Alignment.TopCenter else Alignment.TopEnd)
                        .padding(top = if (under) with(density) { anchors.scene.bottom.toDp() } else 0.dp, start = if (under) 0.dp else with(density) { anchors.scene.right.toDp() })
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(if (under) WindowInsetsSides.Horizontal else WindowInsetsSides.Top + WindowInsetsSides.End))
                        .padding(horizontal = 14.dp, vertical = 8.dp).widthIn(max = if (under) 460.dp else 900.dp).fillMaxWidth()
                        .clip(shape).drawBehind { drawChartGround(Palette.Mint, Offset(size.width / 2, 0f), 60.dp.toPx(), 5, 0f) }
                        .border(1.5.dp, Palette.Mint.copy(alpha = 0.5f), shape).padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        ChartEyebrow("Gathered on the way")
                        ChartText((listOf("+$trailXp XP") + trailLoot.map { it.label }).joinToString("   ·   "), color = Palette.Mint, align = TextAlign.Center)
                    }
                }
                SceneOverlay(scene, battle.enemy, anchors, vm::advanceScene, vm::skipScene, stage = battle.stage, onSkipWalk = vm::skipWalk, onSkipTitle = vm::skipTitle, onCutsceneEnd = vm::endCutscene)
            }
        }
        if (leaveAsk && lesson != null) SkipPracticeDialog(vm::skipPractice, vm::cancelLeave)
        else if (leaveAsk) LeaveDialog(battle.enemy, battle.stage, onPause = vm::pauseBattle, onRunAway = vm::runAway, onStay = vm::cancelLeave)
        if (BuildConfig.DEBUG && debug.panelOpen && (fromDebug || debug.battleMenu)) BattleDebugPanel(vm, battle) { id -> live.play(id, com.starwright.game.ui.art.AnimClock.now()) }
    } }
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

/** What's on either side now, a line each, for its card. The stage and what the card already says are left out. */
private fun inEffect(state: BattleState, enemy: Boolean): List<String> = marks(state, enemy).filterIsInstance<Mark.Status>()
    .filter { it.key !in setOf("stage", "shift", "hide", "deaf", "tide", "escape") }.map { it.line() }

/** Wren's card in battle: every status on her, then her standing numbers. */
internal fun heroCard(state: BattleState): InfoCard =
    InfoText.hero(state.heroHp, state.heroMaxHp, state.guard, state.focusPct).let { it.copy(lines = (inEffect(state, enemy = false) + it.lines).ifEmpty { listOf("Nothing in effect.") }) }

/** The foe's card in battle: every status on it, then what it is and does. */
internal fun foeCard(state: BattleState): InfoCard =
    InfoText.enemy(state.enemy, state.enemyHp, state).let { it.copy(lines = inEffect(state, enemy = true) + it.lines) }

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
        if (state.mentorReady) status("mentor", "Lark's lesson", Glyph.CHARGED, StatusFamily.POWER, null, InfoCard("Lark's lesson", listOf("Wren's next word deals ^+25%^."), tag = "1 word"))
        if (state.salted) status("salted", "Clarity Salt", Glyph.HALO, StatusFamily.MEND, null, InfoCard("Clarity Salt", listOf("No ailment can stick to Wren through this enemy turn."), tag = "This turn"))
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
    if (state.windUp) status("windup", "Wind Up", Glyph.WIND_UP, StatusFamily.POWER, null, InfoText.windUp())
    if (state.echo > 0) status("echo", "Echo", Glyph.ECHO, StatusFamily.POWER, state.echo, InfoText.echo(state))
    if (state.brace > 0) status("brace", "Brace", Glyph.BRACE, StatusFamily.GUARD, state.brace, InfoText.braced(state.enemy.name, state.brace))
    if (state.wordShieldTurns > 0) status("wordShield", "Word shield", Glyph.THICK_HIDE, StatusFamily.GUARD, "5+",
        InfoCard("Word shield", listOf("Words under five letters deal no direct damage. Tiles and lingering damage still work."), tag = "${state.wordShieldTurns} turns"))
    if (state.traits.auroraOnly) status("aurora", "Thick wool", Glyph.THICK_HIDE, StatusFamily.GUARD, null, InfoCard("Thick wool", state.traits.describe()))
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

/** Chart marks only publish a whole chapter. Within a run the current enemy implies the cleared prefix. */
internal fun routeLights(chapter: com.starwright.game.logic.Chapter, battle: BattleState, beaten: Set<String>): Int {
    val required = com.starwright.game.logic.Campaign.required(chapter)
    val place = chapter.battles.indexOfFirst { it.id == battle.enemy.id }
    val before = chapter.battles.take(place.coerceAtLeast(0)).count { it.role != com.starwright.game.logic.Role.ELITE }
    val won = battle.phase == Phase.VICTORY && battle.enemy.role != com.starwright.game.logic.Role.ELITE
    return maxOf(required.count { it.id in beaten }, before + if (won) 1 else 0)
}
