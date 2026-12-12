package com.starwright.game.ui.debug

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.BoardShape
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.intent
import com.starwright.game.ui.GameViewModel
import com.starwright.game.ui.art.Starfield
import com.starwright.game.ui.theme.Palette

/** Sample boards for testing: rare letters, long words, and vowel-heavy layouts. */
/** Test boards for each board size: name to letters. */
private val PRESET_BOARDS = mapOf(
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

private val SAMPLE_MOVES = listOf(
    EnemyMove.Strike(4, 6), EnemyMove.Flurry(3, 2, 3), EnemyMove.Hollow(3, 2), EnemyMove.Root(2, 2, 2),
    EnemyMove.Drift(3, 1), EnemyMove.Shroud(3, 1), EnemyMove.Thorn(2, 1), EnemyMove.Brace(5), EnemyMove.Siphon(5),
    EnemyMove.WindUp, EnemyMove.Scorch(6), EnemyMove.Daze(3), EnemyMove.Mend(8), EnemyMove.Harden(2), EnemyMove.Pilfer(),
    EnemyMove.Snuff(1), EnemyMove.Mute(2), EnemyMove.Blight(2), EnemyMove.Tether(1), EnemyMove.Barbs(3), EnemyMove.Babble(3),
    EnemyMove.Pilfer(stars = 1),
)

/** Animation lab samples: (word, damage, star on the first letter). */
private val SAMPLE_STRIKES = listOf(
    Triple("CAT", 4, null), Triple("STORM", 12, null), Triple("BLAZING", 30, null), Triple("QUIZ", 22, null),
    Triple("JINX", 18, null), Triple("KVETCH", 26, null), Triple("WAFFLY", 20, null), Triple("ZEPHYR", 45, null),
    Triple("MOONLIT", 24, StarKind.MOON), Triple("UNDERTOW", 30, StarKind.TIDE), Triple("STARGAZERS", 65, StarKind.COMET),
)

@Composable
private fun Section(title: String) {
    Text(title.uppercase(), color = Palette.Teal, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
}

@Composable
private fun DebugButton(text: String, color: Color = Palette.Dusk, onClick: () -> Unit) {
    Text(
        text,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(color, RoundedCornerShape(10.dp))
            .border(1.dp, Palette.Mist.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    )
}

/** In-battle debug tools: health, endings, tiles, items, forced moves and the animation lab. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BattleDebugPanel(vm: GameViewModel, state: BattleState) {
    var letters by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.62f)
                .background(Palette.Night.copy(alpha = 0.97f), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .border(1.dp, Palette.Teal.copy(alpha = 0.5f), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Debug", color = Palette.Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.weight(1f))
                Text("Selected tiles: ${state.selection.size}", color = Palette.Mist, fontSize = 12.sp)
                Spacer(Modifier.padding(6.dp))
                DebugButton("Close") { vm.debugTogglePanel() }
            }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Section("Health")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DebugButton("Wren 1") { vm.debugHeroHp(1) }
                    DebugButton("Wren 12") { vm.debugHeroHp(12) }
                    DebugButton("Wren 25") { vm.debugHeroHp(25) }
                    DebugButton("Wren full") { vm.debugHeroHp(999) }
                    DebugButton("Enemy 1") { vm.debugEnemyHp(1) }
                    DebugButton("Enemy 25%") { vm.debugEnemyHp(state.enemy.maxHp / 4) }
                    DebugButton("Enemy 50%") { vm.debugEnemyHp(state.enemy.maxHp / 2) }
                    DebugButton("Enemy full") { vm.debugEnemyHp(999) }
                    DebugButton(if (state.invincible) "Invincible: ON" else "Invincible: off") { vm.debugToggleInvincible() }
                }
                Section("Endings & scenes")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DebugButton("Win now", Palette.Vine) { vm.debugTogglePanel(); vm.debugWin() }
                    DebugButton("Lose now", Color(0xFF8A3A4A)) { vm.debugTogglePanel(); vm.debugLose() }
                    DebugButton("Replay intro") { vm.debugTogglePanel(); vm.debugReplayIntro() }
                }
                Section("Star tiles (selected tiles, or a random one)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StarKind.entries.forEach { k -> DebugButton(k.label) { vm.debugStar(k) } }
                    DebugButton("Remove star") { vm.debugStar(null) }
                }
                Section("Hazards (selected tiles, or a random one)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Hazard.entries.forEach { h -> DebugButton(h.label) { vm.debugHazard(h) } }
                    DebugButton("Clear hazards") { vm.debugClearHazards() }
                }
                Section("Board")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PRESET_BOARDS.getValue(state.board.shape).forEach { (name, l) -> DebugButton(name) { vm.debugBoard(l) } }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(letters, { letters = it.uppercase().filter { c -> c in 'A'..'Z' }.take(20) }, label = { Text("16 or 20 letters (Q = Qu)") }, singleLine = true, modifier = Modifier.weight(1f))
                    Spacer(Modifier.padding(4.dp))
                    DebugButton("Set") { vm.debugBoard(letters) }
                }
                Section("Items & progress")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DebugButton("Fill items") { vm.debugFillItems() }
                    DebugButton("All charms") { vm.debugGiveAllCharms() }
                    DebugButton("Unlock achievements") { vm.debugUnlockAchievements() }
                }
                Section("Force the enemy's next move")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SAMPLE_MOVES.forEach { m -> DebugButton(m.intent()) { vm.debugForceMove(m) } }
                }
                Section("Animation lab: word attacks (no effect on the battle)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SAMPLE_STRIKES.forEach { (w, d, s) -> DebugButton("$w · $d") { vm.debugTogglePanel(); vm.debugPlayStrike(w, d, s) } }
                }
                Section("Animation lab: enemy moves")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SAMPLE_MOVES.forEach { m -> DebugButton(m.intent()) { vm.debugTogglePanel(); vm.debugPlayEnemyMove(m) } }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/** The debug screen from the title: start any battle with custom conditions, and progress tools. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebugScreen(vm: GameViewModel) {
    val options by vm.debug.collectAsStateWithLifecycle()
    val shape by vm.boardShape.collectAsStateWithLifecycle()
    var enemy by remember { mutableIntStateOf(0) }
    var heroHp by remember { mutableFloatStateOf(50f) }
    var enemyPct by remember { mutableFloatStateOf(100f) }
    var letters by remember { mutableStateOf("") }
    BackHandler { vm.openTitle() }
    Box(Modifier.fillMaxSize()) {
        Starfield(Modifier.fillMaxSize(), seed = 11, count = 60)
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹ Title", color = Palette.Mist, modifier = Modifier.clickable { vm.openTitle() }.padding(vertical = 6.dp))
                Spacer(Modifier.weight(1f))
                Text("Debug", color = Palette.Gold, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            }
            Section("Battle lab")
            Text("Enemy", color = Color.White)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.starwright.game.logic.Campaign.battles.forEachIndexed { i, e -> DebugButton(e.name, if (i == enemy) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) { enemy = i } }
            }
            Text("Wren's health: ${heroHp.toInt()}", color = Color.White, modifier = Modifier.padding(top = 8.dp))
            Slider(heroHp, { heroHp = it }, valueRange = 1f..50f)
            Text("Enemy health: ${enemyPct.toInt()}%", color = Color.White)
            Slider(enemyPct, { enemyPct = it }, valueRange = 1f..100f)
            Text("Board size (every new battle)", color = Color.White, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BoardShape.entries.forEach { s -> DebugButton(s.label, if (s == shape) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk) { vm.setBoardShape(s) } }
            }
            OutlinedTextField(letters, { letters = it.uppercase().filter { c -> c in 'A'..'Z' }.take(20) }, label = { Text("Custom board: 16 or 20 letters (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                PRESET_BOARDS.getValue(shape).forEach { (name, l) -> DebugButton(name) { letters = l } }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Switch(options.skipScenes, { vm.debugToggleSkipScenes() })
                Text("  Skip story scenes", color = Color.White)
            }
            Spacer(Modifier.height(8.dp))
            DebugButton("Start test battle", Palette.Vine) { vm.debugStartBattle(enemy, heroHp.toInt(), enemyPct.toInt(), letters) }
            Section("Progress")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DebugButton("Unlock all battles") { vm.debugUnlockAllBattles() }
                DebugButton("XP +100") { vm.debugAddXp(100) }
                DebugButton("XP +1000") { vm.debugAddXp(1000) }
                DebugButton("XP reset") { vm.debugAddXp(-1_000_000) }
                DebugButton("Fill items") { vm.debugFillItems() }
                DebugButton("All charms") { vm.debugGiveAllCharms() }
                DebugButton("Unlock achievements") { vm.debugUnlockAchievements() }
                DebugButton("Reset stats & achievements", Color(0xFF8A3A4A)) { vm.debugResetStats() }
                DebugButton("Reset progress", Color(0xFF8A3A4A)) { vm.resetProgress() }
            }
            Text(
                "In a battle, the 🐞 button opens tools for tiles, hazards, health, forced enemy moves and an animation lab.",
                color = Palette.Mist, fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp),
            )
        }
    }
}
