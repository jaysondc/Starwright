package com.starwright.game.ui.debug

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starwright.game.logic.Charm
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.BoardShape
import com.starwright.game.logic.Board
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Story
import com.starwright.game.logic.StoryPart
import com.starwright.game.logic.Cutscene
import com.starwright.game.ui.battle.CastHaptics
import com.starwright.game.ui.battle.HitHaptics
import com.starwright.game.ui.battle.rememberBuzzer
import com.starwright.game.logic.StoryScene
import com.starwright.game.logic.intent
import com.starwright.game.ui.Collapsible
import com.starwright.game.ui.GameViewModel
import com.starwright.game.ui.art.Starfield
import com.starwright.game.ui.battle.TierIcon
import com.starwright.game.ui.battle.tierColor
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette

/** The workshop layout, with the extra column covering the remaining celestial kinds. */
internal fun tileShowcase(shape: BoardShape): Board {
    val rows = listOf("STARB", "EIONY", "LDWMK", "GCHPU")
    val letters = rows.joinToString("") { it.take(shape.columns) }
    fun at(row: Int, col: Int) = row * shape.columns + col
    var board = requireNotNull(Board.fromLetters(letters))
        .withStar(0, StarKind.MOON)
        .withHazard(listOf(1), Hazard.SMOULDERING)
        .withStar(3, StarKind.HALO)
        .withHazard(listOf(at(1, 0)), Hazard.RIMED)
        .withStar(at(1, 1), StarKind.STAR)
        .withHazard(listOf(at(1, 2)), Hazard.LURING, 1)
        .withHazard(listOf(at(1, 3)), Hazard.ROOTED, 2)
        .withStar(at(2, 0), StarKind.NEBULA)
        .withHazard(listOf(at(2, 1)), Hazard.THORNED)
        .withStar(at(2, 2), StarKind.FLARE)
        .withHazard(listOf(at(2, 3)), Hazard.SHADOWED)
        .withHazard(listOf(at(3, 0)), Hazard.BLIGHTED)
        .withHazard(listOf(at(3, 1)), Hazard.DRIFTING)
        .withHazard(listOf(at(3, 2)), Hazard.FROZEN, Board.FREEZE_TURNS)
    if (shape == BoardShape.WIDE) {
        board = board.withStar(4, StarKind.COMET).withStar(9, StarKind.METEOR)
            .withHazard(listOf(14), Hazard.HOLLOWED).withStar(19, StarKind.AURORA)
    }
    return board
}

/** Test boards for each board size: name to letters. */
internal val PRESET_BOARDS = mapOf(
    BoardShape.SQUARE to listOf(
        "Rare letters" to "QZXJKVWFAEIOUSTR",
        "Long words" to "CONSTELLATIONSRD",
        "Starlight" to "STARLIGHTEDNOVAW",
    ),
    BoardShape.WIDE to listOf(
        "Rare letters" to "QZXJKVWFYAEIOUSTRNLE",
        "Long words" to "CONSTELATIOREDSMAPHG",
        "Starlight" to "STARLIGHTEDNOVAWISPE",
    ),
)

/** One of each enemy move, for forcing the next move and for the animation tools. */
internal val SAMPLE_MOVES = listOf(
    EnemyMove.Strike(4, 6), EnemyMove.Flurry(3, 2, 3), EnemyMove.Hollow(3, 2), EnemyMove.Root(2, 2, 2),
    EnemyMove.Drift(3, 1), EnemyMove.Shadow(2, 1), EnemyMove.Lure(1), EnemyMove.Rime(2, 1), EnemyMove.Smoulder(1), EnemyMove.Freeze(1, 1), EnemyMove.Thorn(2, 1), EnemyMove.Brace(5), EnemyMove.Siphon(5),
    EnemyMove.WindUp, EnemyMove.Scorch(6), EnemyMove.Daze(3), EnemyMove.Mend(8), EnemyMove.Harden(2), EnemyMove.Pilfer(),
    EnemyMove.Snuff(1), EnemyMove.Mute(2), EnemyMove.Blight(2), EnemyMove.Barbs(3), EnemyMove.Babble(3), EnemyMove.Babble(3, reroll = true),
    EnemyMove.Pilfer(stars = 1),
    EnemyMove.Venom(4, 3, 5), EnemyMove.Wound(4, 3, 5), EnemyMove.Hex(2), EnemyMove.Wilt(1), EnemyMove.Wildfire(), EnemyMove.Reflect(3, 6),
    EnemyMove.Stasis(2, 5), EnemyMove.Stun(6), EnemyMove.Petrify,
)

/** Word attacks for the animation tools, two for each call-out tier: (word, damage). Index = tier. */
internal val SAMPLE_STRIKES: List<List<Pair<String, Int>>> = listOf(
    listOf("CAT" to 4, "DUSK" to 6),
    listOf("STORM" to 12, "QUIZ" to 14),
    listOf("JINX" to 18, "BLAZING" to 20),
    listOf("KVETCH" to 28, "ZEPHYR" to 32),
    listOf("QUARTZ" to 45, "STARLIGHT" to 52),
    listOf("STARGAZERS" to 70, "CONSTELLATION" to 95),
)

// ---- Shared pieces ---------------------------------------------------------------------------

/** A debug action: at least 48dp tall, so it's easy to hit. */
@Composable
internal fun DebugButton(text: String, color: Color = Palette.Dusk, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .background(if (enabled) color else color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .border(1.dp, Palette.Mist.copy(alpha = if (enabled) 0.3f else 0.12f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) Color.White else Palette.Mist.copy(alpha = 0.6f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/** A row of buttons that wraps. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ButtonFlow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** A small caption over a group of buttons inside a section. */
@Composable
internal fun Caption(text: String) {
    Text(text.uppercase(), color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
}

/** A "‹ Back" pill for the top of debug screens: 48dp tall. */
@Composable
internal fun BackPill(label: String, onClick: () -> Unit) {
    Row(
        Modifier.heightIn(min = 48.dp).background(Palette.NightHigh, RoundedCornerShape(24.dp)).border(1.5.dp, Palette.Gold.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick).padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(16.dp)) {
            val w = 2.4.dp.toPx()
            drawLine(Palette.Gold, Offset(size.width * 0.68f, size.height * 0.14f), Offset(size.width * 0.28f, size.height * 0.5f), strokeWidth = w, cap = StrokeCap.Round)
            drawLine(Palette.Gold, Offset(size.width * 0.28f, size.height * 0.5f), Offset(size.width * 0.68f, size.height * 0.86f), strokeWidth = w, cap = StrokeCap.Round)
        }
        Spacer(Modifier.width(6.dp))
        Text(label, color = Palette.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

/**
 * Picks an enemy without a long list: acts, then chapters, then that chapter's fights. [selected] is an index into
 * [Campaign.battles].
 */
@Composable
internal fun EnemyPicker(selected: Int, onSelect: (Int) -> Unit) {
    val enemy = Campaign.battles.getOrNull(selected) ?: Campaign.battles.first()
    var chapterNo by rememberSaveable { mutableIntStateOf(Campaign.chapterOf(enemy)?.number ?: 1) }
    val chapter = Campaign.chapter(chapterNo) ?: Campaign.chapters.first()
    val acts = Campaign.chapters.map { it.act }.distinct()
    Caption("Act")
    ButtonFlow {
        acts.forEach { a ->
            DebugButton("Act ${a.number} · ${a.title}", if (a == chapter.act) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) {
                chapterNo = Campaign.chapters.first { it.act == a }.number
            }
        }
    }
    Caption("Chapter")
    ButtonFlow {
        Campaign.chapters.filter { it.act == chapter.act }.forEach { c ->
            DebugButton(c.number.toString(), if (c == chapter) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk, Modifier.widthIn(min = 52.dp)) { chapterNo = c.number }
        }
    }
    Caption("Chapter ${chapter.number} · ${chapter.title}")
    ButtonFlow {
        chapter.battles.forEach { e ->
            val i = Campaign.indexOf(e)
            val tag = when { e.boss -> " · boss"; e.role != com.starwright.game.logic.Role.REGULAR -> " · ${e.role.label}"; else -> "" }
            DebugButton(e.name + tag, if (i == selected) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) { onSelect(i) }
        }
    }
}

/** Plays any foe's scenes, or a whole chapter's, through the real dialogue box. */
@Composable
private fun ScenePicker(selected: Int, onSelect: (Int) -> Unit, onWatch: (List<StoryScene>) -> Unit) {
    Text("Tap a scene to watch it. Skip moves to the next one. Nothing is saved.", color = Palette.Mist, fontSize = 13.sp)
    EnemyPicker(selected, onSelect)
    val enemy = Campaign.battles.getOrNull(selected) ?: return
    Caption(enemy.name)
    ButtonFlow {
        Story.scenes(enemy).forEach { s ->
            val label = if (s.part == StoryPart.BOSS_LINE && enemy.phases.size > 1) "${s.part.label} ${s.stage}" else s.part.label
            DebugButton(label, Palette.Vine) { onWatch(listOf(s)) }
        }
    }
    Caption("Shared by every fight")
    ButtonFlow { Story.shared(enemy).forEach { s -> DebugButton(s.part.label) { onWatch(listOf(s)) } } }
    val chapter = Campaign.chapterOf(enemy) ?: return
    Spacer(Modifier.height(10.dp))
    DebugButton("Watch all of ${enemy.name}", Palette.Teal.copy(alpha = 0.7f), Modifier.fillMaxWidth()) { onWatch(Story.scenes(enemy)) }
    Spacer(Modifier.height(8.dp))
    DebugButton("Watch all of chapter ${chapter.number}", Palette.Teal.copy(alpha = 0.7f), Modifier.fillMaxWidth()) { onWatch(chapter.battles.flatMap(Story::scenes)) }
}

// ---- Things to feel and watch, for the debug screen and the panel ----------------------------------

/** Every vibration in the game by itself, whatever the player's setting says. */
@Composable
private fun VibrationButtons(on: Boolean) {
    val buzzer = rememberBuzzer(on = true)
    Text(
        when { !buzzer.works -> "This device says it has no vibrator."; !on -> "Vibration is off in Settings. These buttons still play."; else -> "Each plays once, at the strength it has in a fight." },
        color = Palette.Mist, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 6.dp),
    )
    ButtonFlow {
        listOf(
            "Word spelled" to CastHaptics.word(0), "Strong word" to CastHaptics.word(3), "Light hit" to HitHaptics.hit(3, 50), "Heavy hit" to HitHaptics.hit(20, 50),
            "Blocked" to HitHaptics.BLOCKED, "Hazard's price" to HitHaptics.STING, "1 hazard lands" to HitHaptics.hazards(1), "4 hazards land" to HitHaptics.hazards(4),
        ).forEach { (name, wave) -> DebugButton(name) { buzzer.play(wave) } }
    }
}

/** Each cutscene over whatever is on screen. Nothing is saved, and the battle underneath stays as it was. */
@Composable
private fun CutsceneButtons(onPlay: (Cutscene) -> Unit) = ButtonFlow { Cutscene.entries.forEach { DebugButton(it.label, Palette.Vine) { onPlay(it) } } }

// ---- The debug screen (from the title) -----------------------------------------------------

/** The debug screen from the title: start any battle with custom conditions, the animation tester, and progress tools. */
@Composable
fun DebugScreen(vm: GameViewModel) {
    val options by vm.debug.collectAsStateWithLifecycle()
    val shape by vm.boardShape.collectAsStateWithLifecycle()
    var enemy by rememberSaveable { mutableIntStateOf(vm.debugEnemy) }
    val scroll = rememberScrollState(vm.debugScroll)
    DisposableEffect(Unit) { onDispose { vm.debugEnemy = enemy; vm.debugScroll = scroll.value } }
    var heroHp by rememberSaveable { mutableFloatStateOf(50f) }
    var enemyPct by rememberSaveable { mutableFloatStateOf(100f) }
    var letters by rememberSaveable { mutableStateOf("") }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val testAct by vm.testAct.collectAsStateWithLifecycle()
    var replaceTest by remember { mutableIntStateOf(0) }
    if (replaceTest != 0) AlertDialog(
        onDismissRequest = { replaceTest = 0 },
        title = { Text("Replace the playtest campaign?") },
        text = { Text("The current test run will be discarded. Your personal campaign stays in its own file.") },
        confirmButton = { TextButton({ vm.switchPlaytest(replaceTest); replaceTest = 0 }) { Text("Start fresh") } },
        dismissButton = { TextButton({ replaceTest = 0 }) { Text("Cancel") } },
    )
    var workshop by rememberSaveable { mutableStateOf(false) }
    if (workshop) {
        val words by vm.words.collectAsStateWithLifecycle()
        TileWorkshop(shape, words, { workshop = false }) { board ->
            vm.debugStartBattle(enemy, heroHp.toInt(), enemyPct.toInt(), "", board)
        }
        return
    }
    val open = options.open
    fun section(key: String) = key in open
    BackHandler { vm.openTitle() }
    Box(Modifier.fillMaxSize()) {
        Starfield(Modifier.fillMaxSize(), seed = 11, count = 60)
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(scroll).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.widthIn(max = 760.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BackPill("Title") { vm.openTitle() }
                Spacer(Modifier.weight(1f))
                Text("Debug", color = Palette.Gold, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            }
            Caption(if (testAct == 0) "Personal save active" else "Act $testAct playtest active")
            Text("Separate test save · 5 diamonds per completed act. Restore returns to your original campaign, including a paused run. Settings are shared.",
                color = Palette.Mist, fontSize = 13.sp)
            ButtonFlow {
                for (act in 2..3) DebugButton(if (act == 2) "Act II ready" else "Act III ready") {
                    if (testAct == 0) vm.switchPlaytest(act) else replaceTest = act
                }
                if (testAct != 0) DebugButton("Restore my save", Palette.Vine) { vm.switchPlaytest(0) }
            }
            Row(Modifier.widthIn(max = 760.dp).fillMaxWidth().heightIn(min = 48.dp).clickable { vm.debugToggleBattleMenu() }, verticalAlignment = Alignment.CenterVertically) {
                Switch(options.battleMenu, { vm.debugToggleBattleMenu() })
                Text("  Show the 🐞 battle menu in campaign battles", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            DebugButton("Tile showcase · ${shape.label}", Palette.Vine, Modifier.fillMaxWidth()) {
                workshop = true
            }
            val picked = Campaign.battles.getOrNull(enemy)
            DebugButton("Finisher tester · ${picked?.name ?: "?"}", Palette.Vine, Modifier.fillMaxWidth()) { vm.debugTestFinishers(enemy) }
            Collapsible(
                "Test battle", section("battle"), { vm.debugToggleSection("battle") }, modifier = Modifier.widthIn(max = 760.dp),
                summary = "${picked?.name ?: "?"} · Wren ${heroHp.toInt()} HP · enemy ${enemyPct.toInt()}% · ${shape.label}",
            ) {
                EnemyPicker(enemy) { enemy = it }
                Caption("Health")
                Text("Wren: ${heroHp.toInt()}", color = Color.White, fontWeight = FontWeight.SemiBold)
                Slider(heroHp, { heroHp = it }, valueRange = 1f..50f)
                Text("Enemy: ${enemyPct.toInt()}%", color = Color.White, fontWeight = FontWeight.SemiBold)
                Slider(enemyPct, { enemyPct = it }, valueRange = 1f..100f)
                Caption("Board (every new battle)")
                ButtonFlow {
                    BoardShape.entries.forEach { s -> DebugButton(s.label, if (s == shape) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) { vm.setBoardShape(s) } }
                    PRESET_BOARDS.getValue(shape).forEach { (name, l) -> DebugButton(name, if (letters == l) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) { letters = if (letters == l) "" else l } }
                }
                OutlinedTextField(
                    letters, { letters = it.uppercase().filter { c -> c in 'A'..'Z' }.take(20) },
                    label = { Text("Custom board: 16 or 20 letters (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp).heightIn(min = 48.dp).clickable { vm.debugToggleSkipScenes() }) {
                    Switch(options.skipScenes, { vm.debugToggleSkipScenes() })
                    Text("  Skip story scenes", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                DebugButton("Start test battle", Palette.Vine, Modifier.fillMaxWidth()) { vm.debugStartBattle(enemy, heroHp.toInt(), enemyPct.toInt(), letters) }
                Text(
                    "Leaving a test battle comes back here. In battle, the 🐞 button opens tools for words by strength, health, tiles, " +
                        "forced enemy moves, finishing blows, vibration, cutscenes, adaptive damage and animations.",
                    color = Palette.Mist, fontSize = 12.5.sp, modifier = Modifier.padding(top = 8.dp),
                )
            }
            Collapsible("Story scenes", section("story"), { vm.debugToggleSection("story") }, modifier = Modifier.widthIn(max = 760.dp), summary = "Watch any scene without fighting") {
                ScenePicker(enemy, { enemy = it }, vm::debugWatch)
            }
            Collapsible("Cutscenes & vibration", section("feel"), { vm.debugToggleSection("feel") }, modifier = Modifier.widthIn(max = 760.dp), summary = "Play each one by itself") {
                Caption("Cutscenes")
                CutsceneButtons(vm::debugCutscene)
                Caption("Vibration")
                VibrationButtons(com.starwright.game.ui.battle.LocalTileSettings.current.vibration)
            }
            Collapsible("Animation tester", section("anim"), { vm.debugToggleSection("anim") }, modifier = Modifier.widthIn(max = 760.dp), summary = "Wren's clips, word attacks and enemy moves on a stage") {
                Text(
                    "Plays any animation on a stage of its own, with any enemy: every attack strength and celestial tile, every enemy move, " +
                        "Wren's clips, ailments and health moods, and the walk to the next fight. Nothing is saved.",
                    color = Palette.Mist, fontSize = 13.sp,
                )
                Spacer(Modifier.height(10.dp))
                DebugButton("Open the animation tester", Palette.Teal.copy(alpha = 0.7f), Modifier.fillMaxWidth()) { vm.openAnimLab() }
            }
            Collapsible("Progress", section("progress"), { vm.debugToggleSection("progress") }, modifier = Modifier.widthIn(max = 760.dp), summary = "Unlock battles, XP, items, charms, achievements") {
                Caption("Campaign")
                ButtonFlow { DebugButton("Unlock all battles") { vm.debugUnlockAllBattles() }; DebugButton("Master all") { vm.debugMasterAll() } }
                Caption("Experience")
                ButtonFlow {
                    DebugButton("XP +100") { vm.debugAddXp(100) }
                    DebugButton("XP +1000") { vm.debugAddXp(1000) }
                    DebugButton("XP reset") { vm.debugAddXp(-1_000_000) }
                }
                Caption("Satchel and cord")
                ButtonFlow {
                    DebugButton("Fill items") { vm.debugFillItems() }
                    DebugButton("All charms") { vm.debugGiveAllCharms() }
                    DebugButton("Unlock achievements") { vm.debugUnlockAchievements() }
                }
            }
            Collapsible("Reset", section("reset"), { vm.debugToggleSection("reset") }, modifier = Modifier.widthIn(max = 760.dp), summary = "Clear stats or all progress", accent = Palette.Rose) {
                Text("These can't be undone.", color = Palette.Mist, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
                ButtonFlow {
                    DebugButton("Reset stats & achievements", Color(0xFF8A3A4A)) { confirm = "Reset all stats and achievements?" to vm::debugResetStats }
                    DebugButton("Reset progress", Color(0xFF8A3A4A)) { confirm = "Reset all progress: battles won, XP and items?" to vm::resetProgress }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    confirm?.let { (question, action) ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(question) },
            text = { Text("This can't be undone.") },
            confirmButton = { TextButton(onClick = { confirm = null; action() }) { Text("Reset", color = Palette.Rose) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } },
        )
    }
}

// ---- In-battle debug panel -------------------------------------------------------------------

/**
 * In-battle debug tools, in a sheet over the board: quick endings up top, then sections that fold away (words by
 * strength, health, the enemy's next move, tiles, the board, animations, scenes and items). [onWrenClip] plays one
 * of Wren's clips by id.
 */
@Composable
fun BattleDebugPanel(vm: GameViewModel, state: BattleState, onWrenClip: (String) -> Unit = {}) {
    val options by vm.debug.collectAsStateWithLifecycle()
    var letters by rememberSaveable { mutableStateOf("") }
    var reroll by remember { mutableIntStateOf(0) }
    val open = options.open
    fun section(key: String) = "panel.$key" in open
    fun toggle(key: String) = vm.debugToggleSection("panel.$key")
    // Words for each strength, found on the board as it stands (again whenever it changes or on request).
    val byTier by produceState<List<List<Int>?>?>(null, state.board, state.enemyHp, state.charms, state.emberReady, state.brace, reroll) {
        value = null
        value = vm.debugWordsByTier(state.copy(selection = emptyList()))
    }
    val finishers = @Composable {
        Collapsible("Finishing blows", section("finish"), { toggle("finish") }, summary = "The cut-in, and a finisher for every strength. The enemy survives") {
            ButtonFlow { DebugButton("Cut-in") { vm.debugTogglePanel(); vm.debugCutIn() } }
            listOf("Finishers" to false, "In soft light, as the gentle three get them" to true).forEach { (title, gentle) ->
                Caption(title)
                ButtonFlow { SAMPLE_STRIKES.forEachIndexed { tier, list -> list.first().let { (w, d) -> DebugButton("${TIER_LABELS[tier]} · $w", tierColor(tier).copy(alpha = 0.35f)) { vm.debugTogglePanel(); vm.debugFinisher(w, d, gentle) } } } }
            }
        }
    }
    BackHandler { vm.debugTogglePanel() }
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .background(Palette.Night.copy(alpha = 0.97f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .border(1.dp, Palette.Teal.copy(alpha = 0.5f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Debug", color = Palette.Gold, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("Turn ${state.turn} · ${state.selection.size} tiles selected", color = Palette.Mist, fontSize = 12.sp)
                    val rate = com.starwright.game.logic.AdaptiveDamage.percent(state.damageBonusFifths)
                    Text("Adaptive damage +$rate · powered hits use ⅓", color = Palette.Teal, fontSize = 12.sp)
                }
                DebugButton("Close", Palette.Teal.copy(alpha = 0.6f)) { vm.debugTogglePanel() }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DebugButton("Win now", Palette.Vine, Modifier.weight(1f)) { vm.debugTogglePanel(); vm.debugWin() }
                DebugButton("Lose now", Color(0xFF8A3A4A), Modifier.weight(1f)) { vm.debugTogglePanel(); vm.debugLose() }
                DebugButton(if (state.invincible) "Invincible ✓" else "Invincible", if (state.invincible) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk, Modifier.weight(1f)) { vm.debugToggleInvincible() }
            }
            Column(Modifier.verticalScroll(key(state.enemy.id) { rememberScrollState() }), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (options.finishers) {
                    Collapsible("Change enemy", section("foe"), { toggle("foe") }, summary = state.enemy.name) {
                        EnemyPicker(Campaign.indexOf(state.enemy)) { vm.debugTestFinishers(it) }
                    }
                    finishers()
                }
                Collapsible("Words by strength", section("words"), { toggle("words") }, summary = "Highlight a word on this board for each attack tier") {
                    Text("Picks a word on the board that casts at that strength and spells it for you. Tap Cast to see it.", color = Palette.Mist, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 8.dp))
                    val found = byTier
                    if (found == null) Text("Searching the board…", color = Palette.Mist, fontSize = 13.sp)
                    else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0..5).forEach { tier -> TierWordButton(tier, found[tier], state) { sel -> vm.debugSelect(sel); vm.debugTogglePanel() } }
                        DebugButton("Pick other words", modifier = Modifier.fillMaxWidth()) { reroll++ }
                    }
                }
                Collapsible("Health", section("health"), { toggle("health") }, summary = "Wren ${state.heroHp}/${state.heroMaxHp} · ${state.enemy.name} ${state.enemyHp}/${state.enemy.maxHp}") {
                    Caption("Wren")
                    ButtonFlow {
                        DebugButton("1") { vm.debugHeroHp(1) }
                        DebugButton("25%") { vm.debugHeroHp(state.heroMaxHp / 4) }
                        DebugButton("50%") { vm.debugHeroHp(state.heroMaxHp / 2) }
                        DebugButton("Full") { vm.debugHeroHp(999) }
                    }
                    Caption(state.enemy.name)
                    ButtonFlow {
                        DebugButton("1") { vm.debugEnemyHp(1) }
                        DebugButton("25%") { vm.debugEnemyHp(state.enemy.maxHp / 4) }
                        DebugButton("50%") { vm.debugEnemyHp(state.enemy.maxHp / 2) }
                        DebugButton("Full") { vm.debugEnemyHp(999) }
                    }
                }
                Collapsible("Adaptive damage", section("adaptive"), { toggle("adaptive") }, summary = "Now +${com.starwright.game.logic.AdaptiveDamage.percent(state.damageBonusFifths)}, for this battle only") {
                    Text("Added to every enemy hit; powered hits use a third of it. Attack hints change to match.", color = Palette.Mist, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 6.dp))
                    ButtonFlow { listOf(0, 25, 50, 100, 150, 175).forEach { pct -> DebugButton("+$pct%", if (state.damageBonusFifths == pct * 5) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) { vm.debugAdaptive(pct * 5) } } }
                }
                if (!options.finishers) finishers()
                Collapsible("Vibration", section("feel"), { toggle("feel") }, summary = "Every buzz by itself") {
                    VibrationButtons(com.starwright.game.ui.battle.LocalTileSettings.current.vibration)
                }
                Collapsible("Enemy's next move", section("moves"), { toggle("moves") }, summary = "Force any move for the next enemy turn") {
                    ButtonFlow { SAMPLE_MOVES.forEach { m -> DebugButton(m.intent()) { vm.debugForceMove(m) } } }
                }
                Collapsible("Celestial tiles & hazards", section("tiles"), { toggle("tiles") }, summary = "On the selected tiles, or a random one") {
                    Caption("Celestial tiles")
                    ButtonFlow {
                        StarKind.entries.forEach { k -> DebugButton(k.label) { vm.debugStar(k) } }
                        DebugButton("Remove star") { vm.debugStar(null) }
                    }
                    Caption("Hazards")
                    ButtonFlow {
                        Hazard.entries.forEach { h -> DebugButton(h.label) { vm.debugHazard(h) } }
                        DebugButton("Glow") { vm.debugGlow() }
                        Hazard.entries.forEach { h -> DebugButton("Sealed ${h.label}") { vm.debugHazard(h, true) } }
                        DebugButton("Clear hazards") { vm.debugClearHazards() }
                    }
                }
                Collapsible("Board", section("board"), { toggle("board") }, summary = "Preset or custom letters") {
                    ButtonFlow { PRESET_BOARDS.getValue(state.board.shape).forEach { (name, l) -> DebugButton(name) { vm.debugBoard(l) } } }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        OutlinedTextField(letters, { letters = it.uppercase().filter { c -> c in 'A'..'Z' }.take(20) }, label = { Text("16 or 20 letters (Q = Qu)") }, singleLine = true, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        DebugButton("Set") { vm.debugBoard(letters) }
                    }
                }
                Collapsible("Play animations", section("anim"), { toggle("anim") }, summary = "No effect on the battle") {
                    Caption("Word attacks, by strength")
                    ButtonFlow {
                        SAMPLE_STRIKES.forEachIndexed { tier, list ->
                            list.forEach { (w, d) -> DebugButton("${TIER_LABELS[tier]} · $w", tierColor(tier).copy(alpha = 0.35f)) { vm.debugTogglePanel(); vm.debugPlayStrike(w, d) } }
                        }
                    }
                    Caption("Celestial tile strikes")
                    ButtonFlow { StarKind.entries.forEach { k -> DebugButton(k.label) { vm.debugTogglePanel(); vm.debugPlayStrike("STARLIT", 24, k) } } }
                    Caption("Enemy moves")
                    ButtonFlow { SAMPLE_MOVES.forEach { m -> DebugButton(m.intent()) { vm.debugTogglePanel(); vm.debugPlayEnemyMove(m) } } }
                    Caption("Wren")
                    // Defeat and Flee hold their last pose, so they stay out of a live battle (the tester has them).
                    ButtonFlow { WREN_CLIPS.filter { it.first != "defeat" && it.first != "flee" }.forEach { (id, label) -> DebugButton(label) { vm.debugTogglePanel(); onWrenClip(id) } } }
                }
                Collapsible("Scenes, items & charms", section("misc"), { toggle("misc") }) {
                    Caption("Cutscenes")
                    CutsceneButtons { vm.debugTogglePanel(); vm.debugCutscene(it) }
                    if (com.starwright.game.ui.battle.BossIntros.of(state.enemy) != null) {
                        Caption("${state.enemy.name}'s title card")
                        ButtonFlow {
                            DebugButton("First meeting") { vm.debugTogglePanel(); vm.debugBossIntro(met = false) }
                            DebugButton("Met before") { vm.debugTogglePanel(); vm.debugBossIntro(met = true) }
                        }
                    }
                    Caption("Battle")
                    ButtonFlow {
                        DebugButton("Replay intro") { vm.debugTogglePanel(); vm.debugReplayIntro() }
                        DebugButton("Fill items") { vm.debugFillItems() }
                        DebugButton("All charms") { vm.debugGiveAllCharms() }
                        DebugButton("Unlock achievements") { vm.debugUnlockAchievements() }
                    }
                    val companions = listOf(Charm.WICK, Charm.MOTH_GUIDE, Charm.PIP, Charm.TANSY, Charm.GLASS_CROW, Charm.LANTERN_KEEPER, Charm.LARK_MENTOR)
                    Caption("Play a companion's turn")
                    ButtonFlow { companions.forEach { c -> DebugButton(if (c == Charm.MOTH_GUIDE) "Wick (moth guide)" else c.label) { vm.debugTogglePanel(); vm.debugPlayCompanion(c) } } }
                    Caption("Companion, ready to act after the enemy's next move")
                    ButtonFlow { companions.forEach { c -> DebugButton(if (c == Charm.MOTH_GUIDE) "Wick (moth guide)" else c.label) { vm.debugCompanion(c) } } }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** Each call-out tier's name, for buttons. */
internal val TIER_LABELS = listOf("Plain", "Bright", "Brilliant", "Radiant", "Stellar", "Supernova")

/** Wren's one-shot clips for the animation tools: (clip id, label). */
internal val WREN_CLIPS = listOf(
    "intro" to "Intro", "walkOn" to "Walk on", "victory" to "Victory", "defeat" to "Defeat", "flee" to "Flee",
    "flinch" to "Flinch", "stagger" to "Stagger", "prick" to "Barbs prick", "moonshawl" to "Moonshawl (ward)", "dewfall" to "Dewfall (heal)",
)

/** "Bright · STORM · 12": a tier's word on this board; tapping spells it. Greyed out when the board has none. */
@Composable
private fun TierWordButton(tier: Int, positions: List<Int>?, state: BattleState, onPick: (List<Int>) -> Unit) {
    val color = tierColor(tier)
    val name = TIER_LABELS[tier]
    val word = positions?.let { state.board.spell(it) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .background(if (word != null) color.copy(alpha = 0.16f) else Palette.NightHigh, RoundedCornerShape(12.dp))
            .border(1.5.dp, color.copy(alpha = if (word != null) 0.8f else 0.25f), RoundedCornerShape(12.dp))
            .clickable(enabled = positions != null) { positions?.let(onPick) }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TierIcon(tier, color, 18.dp)
        Spacer(Modifier.width(10.dp))
        Text(name, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, modifier = Modifier.width(96.dp))
        Text(word ?: "none on this board", color = if (word != null) Color.White else Palette.Mist.copy(alpha = 0.6f), fontFamily = if (word != null) Fonts.heading else null, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}
