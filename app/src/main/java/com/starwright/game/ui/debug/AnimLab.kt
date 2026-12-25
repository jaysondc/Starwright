package com.starwright.game.ui.debug

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starwright.game.logic.BattleEngine
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.BoardShape
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.EnemyEvent
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Phase
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Story
import com.starwright.game.logic.intent
import com.starwright.game.ui.Collapsible
import com.starwright.game.ui.GameViewModel
import com.starwright.game.ui.Scene
import com.starwright.game.ui.SceneKind
import com.starwright.game.ui.Stage
import com.starwright.game.ui.adaptive.SplitMode
import com.starwright.game.ui.art.AnimClock
import com.starwright.game.ui.battle.BattleStage
import com.starwright.game.ui.battle.BoardActions
import com.starwright.game.ui.battle.DriveWren
import com.starwright.game.ui.battle.SceneOverlay
import com.starwright.game.ui.battle.TileGrid
import com.starwright.game.ui.battle.WALK_PAN_MS
import com.starwright.game.ui.battle.fx.EnemyTiming
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.battle.fx.FxLayer
import com.starwright.game.ui.battle.fx.StarBeats
import com.starwright.game.ui.battle.fx.StrikeTiming
import com.starwright.game.ui.battle.fx.starColor
import com.starwright.game.ui.battle.fx.rememberFxClock
import com.starwright.game.ui.battle.rememberWren
import com.starwright.game.ui.battle.tierColor
import com.starwright.game.ui.fakeStrike
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * The animation tester: a stage of its own with any enemy and a board, and buttons for every word attack strength,
 * celestial tile strike, enemy move, Wren's clips, ailments and health moods, the title card and the walk to the next
 * fight. It runs on a throwaway battle, so nothing here touches the save.
 */
@Composable
fun AnimLabScreen(vm: GameViewModel) {
    val options by vm.debug.collectAsStateWithLifecycle()
    val shape by vm.boardShape.collectAsStateWithLifecycle()
    val random = remember { Random(7) }
    var enemyIndex by rememberSaveable { mutableIntStateOf(0) }
    var state by remember { mutableStateOf(sandbox(Campaign.battles[enemyIndex], shape, random)) }
    var stage by remember { mutableStateOf(Stage()) }
    var walkFrom by remember { mutableStateOf<Int?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val live = rememberWren()
    val anchors = remember { FxAnchors() }
    val open = options.open
    fun section(key: String) = "lab.$key" in open
    fun toggle(key: String) = vm.debugToggleSection("lab.$key")

    /** Runs [block] as the only animation playing, then leaves the stage idle. */
    fun play(block: suspend () -> Unit) {
        job?.cancel()
        stage = Stage()
        job = scope.launch { block(); stage = Stage() }
    }

    fun pickEnemy(i: Int, walk: Boolean = false) {
        val e = Campaign.battles.getOrNull(i) ?: return
        val from = Campaign.battles.getOrNull(enemyIndex)
        val chapter = Campaign.chapterOf(e)
        walkFrom = if (walk && from != null && Campaign.chapterOf(from) == chapter) chapter?.battles?.indexOfFirst { it.id == from.id } else null
        enemyIndex = i
        state = sandbox(e, shape, random, state.board)
    }

    /** A word with several celestial tiles, one per letter in order: two kinds fuse, more chain, all seven play the finale. */
    fun strikeWith(word: String, damage: Int, stars: List<StarKind>) = play {
        val s = fakeStrike(word, damage, stars) ?: return@play
        stage = Stage(busy = true, strike = s)
        delay(StrikeTiming.totalMs(s).toLong())
    }

    fun strike(word: String, damage: Int, star: StarKind? = null) = strikeWith(word, damage, listOfNotNull(star))

    fun enemyMove(move: EnemyMove) = play {
        val event = com.starwright.game.ui.sampleEvent(state, move, random)
        val timing = EnemyTiming.of(move)
        stage = Stage(busy = true, enemyAct = event)
        delay(timing.impactMs.toLong())
        if (event.hits.isNotEmpty() && (move is EnemyMove.Strike || move is EnemyMove.Flurry)) live.hit(false, AnimClock.now())
        delay((timing.totalMs - timing.impactMs).toLong())
    }

    BackHandler { vm.openDebug() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { com.starwright.game.ui.art.wren.FORM_OVERRIDE.clear() } }
    val strikeClock = rememberFxClock(stage.strike?.id, stage.strike?.let { StrikeTiming.totalMs(it) } ?: 0)
    val enemyClock = rememberFxClock(stage.enemyAct?.id, stage.enemyAct?.let { EnemyTiming.of(it.move).totalMs } ?: 0)
    DriveWren(live, state, stage, aim = null)
    com.starwright.game.ui.battle.StrikeHaptics(stage.strike, strikeClock)
    com.starwright.game.ui.battle.EnemyHaptics(stage.enemyAct, enemyClock, stage.beats, state.heroMaxHp)

    Box(Modifier.fillMaxSize().background(Palette.Night)) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val landscape = maxWidth > maxHeight
            val preview: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BackPill("Debug") { vm.openDebug() }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Animation tester", color = Palette.Gold, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(state.enemy.name + (Campaign.chapterOf(state.enemy)?.let { " · chapter ${it.number}" } ?: ""), color = Palette.Mist, fontSize = 12.sp)
                        }
                    }
                    BattleStage(
                        state = state, stage = stage, anchors = anchors, strikeMs = strikeClock.value, enemyMs = enemyClock.value,
                        aim = null, live = live, cleared = 0, walkFrom = walkFrom,
                        modifier = Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { anchors.scene = it.boundsInRoot(); anchors.sceneMode = SplitMode.STACKED },
                    )
                    // A small board under the stage, so hazards and stolen tiles have somewhere to land.
                    TileGrid(state, stage, enabled = false, anchors = anchors, actions = NO_ACTIONS, modifier = Modifier.fillMaxWidth().height(if (landscape) 120.dp else 150.dp).padding(8.dp))
                }
            }
            val controls: @Composable (Modifier) -> Unit = { m ->
                Column(m.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Collapsible("Enemy", section("enemy"), { toggle("enemy") }, summary = state.enemy.name) {
                        EnemyPicker(enemyIndex) { pickEnemy(it) }
                    }
                    Collapsible("Word attacks", section("words"), { toggle("words") }, summary = "Every strength, Plain to Supernova") {
                        SAMPLE_STRIKES.forEachIndexed { tier, list ->
                            Caption(TIER_LABELS[tier])
                            ButtonFlow { list.forEach { (w, d) -> DebugButton("$w · $d", tierColor(tier).copy(alpha = 0.35f)) { strike(w, d) } } }
                        }
                    }
                    Collapsible("Letter choreography", section("forms"), { toggle("forms") }, summary = "The attack board's three choreographies for each strength; a battle picks one per strike") {
                        var forms by remember { mutableStateOf(com.starwright.game.ui.art.wren.FORM_OVERRIDE.toMap()) }
                        com.starwright.game.ui.art.wren.FORMS.forEachIndexed { tier, options ->
                            Caption(TIER_LABELS[tier])
                            ButtonFlow {
                                DebugButton("Random", if (forms[tier] == null) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) {
                                    com.starwright.game.ui.art.wren.FORM_OVERRIDE.remove(tier); forms = com.starwright.game.ui.art.wren.FORM_OVERRIDE.toMap()
                                }
                                options.forEach { form ->
                                    DebugButton(FORM_NAMES[form] ?: form, if (forms[tier] == form) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) {
                                        com.starwright.game.ui.art.wren.FORM_OVERRIDE[tier] = form
                                        forms = com.starwright.game.ui.art.wren.FORM_OVERRIDE.toMap()
                                        SAMPLE_STRIKES[tier].last().let { (w, d) -> strike(w, d) }
                                    }
                                }
                            }
                        }
                    }
                    Collapsible("Celestial tile strikes", section("stars"), { toggle("stars") }, summary = "A word led by each kind of celestial tile") {
                        ButtonFlow { StarKind.entries.forEach { k -> DebugButton(k.label) { strike("STARLIT", 24, k) } } }
                    }
                    Collapsible("Star fusions", section("fusions"), { toggle("fusions") }, summary = "Two kinds of star fuse; more chain; all seven play Seven skies") {
                        var fusionTier by rememberSaveable { mutableIntStateOf(3) }
                        var picked by remember { mutableStateOf(listOf<StarKind>()) }
                        val (fusionWord, fusionDamage) = FUSION_WORDS[fusionTier]
                        fun cast(kinds: List<StarKind>) = strikeWith(fusionWord, fusionDamage, kinds.sortedBy { it.ordinal })
                        Caption("Strength · $fusionWord")
                        ButtonFlow {
                            (0..5).forEach { k -> DebugButton(TIER_LABELS[k], tierColor(k).copy(alpha = if (k == fusionTier) 0.7f else 0.2f)) { fusionTier = k } }
                        }
                        Caption("Pick star kinds, then cast")
                        ButtonFlow {
                            StarKind.entries.forEach { k ->
                                val on = k in picked
                                DebugButton(k.label + if (on) " ✓" else "", if (on) starColor(k).copy(alpha = 0.55f) else Palette.Dusk) { picked = if (on) picked - k else picked + k }
                            }
                            DebugButton(if (picked.size < 2) "Cast" else "Cast ${picked.size}", Palette.Teal.copy(alpha = 0.6f), enabled = picked.isNotEmpty()) { cast(picked) }
                            DebugButton("Clear", enabled = picked.isNotEmpty()) { picked = emptyList() }
                        }
                        Caption("Every fusion")
                        ButtonFlow {
                            StarBeats.FUSIONS.forEach { (pair, f) ->
                                val kinds = pair.sortedBy { it.ordinal }
                                DebugButton("${f.name} · ${kinds[0].label} + ${kinds[1].label}", starColor(kinds[0]).copy(alpha = 0.3f)) { cast(kinds) }
                            }
                            DebugButton(StarBeats.SEVEN_NAME + " · all seven", Palette.Gold.copy(alpha = 0.35f)) { cast(StarKind.entries.filter { it != StarKind.AURORA }) }
                        }
                    }
                    Collapsible("Enemy moves", section("moves"), { toggle("moves") }, summary = "Every kind of move, at the board below") {
                        ButtonFlow { SAMPLE_MOVES.forEach { m -> DebugButton(m.intent()) { enemyMove(m) } } }
                    }
                    Collapsible("Wren", section("wren"), { toggle("wren") }, summary = "Clips, charge, moods, ward and ailments") {
                        Caption("Clips")
                        ButtonFlow { WREN_CLIPS.forEach { (id, label) -> DebugButton(label) { live.play(id, AnimClock.now()) } } }
                        Caption("Gathering a word (charge by strength)")
                        ButtonFlow {
                            (0..5).forEach { k -> DebugButton(TIER_LABELS[k], tierColor(k).copy(alpha = 0.35f)) { live.aim(k, AnimClock.now()) } }
                            DebugButton("Let go") { live.aim(-1, AnimClock.now()) }
                        }
                        Caption("Mood by health")
                        ButtonFlow {
                            DebugButton("Composed") { live.setHp(1f, AnimClock.now()) }
                            DebugButton("Strained") { live.setHp(0.45f, AnimClock.now()) }
                            DebugButton("Fading") { live.setHp(0.15f, AnimClock.now()) }
                        }
                        Caption("Ward and ailments (tap again to clear)")
                        var toggles by remember { mutableStateOf(emptySet<String>()) }
                        ButtonFlow {
                            (listOf("ward") + com.starwright.game.ui.art.wren.AILS).forEach { id ->
                                val on = id in toggles
                                DebugButton(id.replaceFirstChar { it.uppercase() } + if (on) " ✓" else "", if (on) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) {
                                    toggles = if (on) toggles - id else toggles + id
                                    if (id == "ward") live.ward(!on, AnimClock.now()) else live.setAilment(id, !on, AnimClock.now())
                                }
                            }
                        }
                    }
                    Collapsible("Scenes", section("scenes"), { toggle("scenes") }, summary = "Title card, walking on, the win") {
                        ButtonFlow {
                            DebugButton("Title card") {
                                play {
                                    stage = Stage(busy = true, scene = Scene(SceneKind.INTRO, emptyList(), -1, "Animation tester"))
                                    delay(2200)
                                }
                            }
                            DebugButton("Walk to the next fight") {
                                val chapter = Campaign.chapterOf(state.enemy)
                                val place = chapter?.battles?.indexOfFirst { it.id == state.enemy.id } ?: -1
                                val next = chapter?.battles?.getOrNull(place + 1) ?: chapter?.battles?.firstOrNull()
                                if (next != null) {
                                    pickEnemy(Campaign.indexOf(next), walk = true)
                                    play {
                                        stage = Stage(busy = true, scene = Scene(SceneKind.INTRO, Story.of(next).intro, -1, "", walk = true))
                                        delay(WALK_PAN_MS + 300L)
                                    }
                                }
                            }
                            DebugButton("Victory") { play { stage = Stage(busy = true, scene = Scene(SceneKind.VICTORY, emptyList(), -1)); delay(1700) } }
                            DebugButton("Defeat") { play { stage = Stage(busy = true, scene = Scene(SceneKind.DEFEAT, emptyList(), -1)); delay(1400) } }
                            DebugButton("Reset the stage") {
                                job?.cancel(); stage = Stage(); walkFrom = null; state = sandbox(state.enemy, shape, random, state.board); live.reset(AnimClock.now())
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            if (landscape) Row(Modifier.fillMaxSize()) {
                preview(Modifier.weight(1.1f).fillMaxHeight())
                controls(Modifier.weight(1f).fillMaxHeight())
            } else Column(Modifier.fillMaxSize()) {
                preview(Modifier.fillMaxWidth().weight(1f))
                controls(Modifier.fillMaxWidth().weight(1f))
            }
        }
        FxLayer(
            strike = stage.strike,
            enemyAct = stage.enemyAct,
            dissolveKey = stage.scene?.takeIf { it.kind == SceneKind.VICTORY && it.index < 0 }?.kind,
            enemyLook = state.enemy.look,
            anchors = anchors,
            modifier = Modifier.fillMaxSize(),
        )
        stage.scene?.let { scene -> if (scene.index < 0 && scene.kind == SceneKind.INTRO) SceneOverlay(scene, state.enemy, anchors, {}, {}) }
    }
}

/** The attack board's names for the rig's letter choreographies. */
private val FORM_NAMES = mapOf(
    "line" to "Flick", "scoop" to "Scoop", "bat" to "Bat",
    "orbit" to "Orbit", "arc" to "Volley", "ribbon" to "Ribbon",
    "constellation" to "Constellation", "drill" to "Drill", "wing" to "Starwing",
    "halo" to "Halo barrage", "forge" to "Star forge", "cut" to "Chart cut",
    "twin" to "Twin orbits", "meteor" to "Meteor shower", "quick" to "Quickdraw",
    "sun" to "Supernova", "name" to "Name the sky", "galaxy" to "Galaxy",
)

/** A word for each strength that can hold all seven celestial tiles: (word, damage). Index = tier. */
private val FUSION_WORDS = listOf("TWILIGHT" to 6, "MOONRISE" to 12, "STARLIGHT" to 20, "LANTERNS" to 30, "NIGHTFALL" to 45, "STARGAZERS" to 70)

/** A throwaway battle against [enemy], keeping [board] when there is one. */
private fun sandbox(enemy: EnemyDef, shape: BoardShape, random: Random, board: com.starwright.game.logic.Board? = null): BattleState =
    BattleEngine.start(enemy, random, carriedBoard = board, shape = shape).copy(phase = Phase.PLAYER_TURN)

private val NO_ACTIONS = BoardActions(onTile = {}, onWordLetter = {}, onClear = {}, onCast = {}, onShuffle = {}, onNewLetters = {}, onItem = {})
