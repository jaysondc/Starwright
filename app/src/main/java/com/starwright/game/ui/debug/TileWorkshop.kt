package com.starwright.game.ui.debug

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.starwright.game.logic.*
import com.starwright.game.ui.art.Starfield
import com.starwright.game.ui.battle.*
import com.starwright.game.ui.theme.Palette
import kotlin.random.Random

@Composable
internal fun TileWorkshop(initial: BoardShape, words: WordList?, back: () -> Unit, launch: (Board) -> Unit) {
    BackHandler(onBack = back)
    var board by remember { mutableStateOf(tileShowcase(initial)) }
    var used by remember { mutableStateOf(emptyList<Int>()) }
    var tool by remember { mutableStateOf("Spell") }
    var focus by remember { mutableIntStateOf(0) }
    var sketch by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    val current = LocalTileSettings.current
    var style by remember { mutableStateOf(current) }
    // Use the opening encounter for damage comparisons on the standalone board.
    val encounter = remember { BattleEngine.start(Campaign.chapter1.battles.first(), Random(0)) }
    val spell = remember(board, used, words) {
        val state = encounter.copy(board = board, selection = used)
        words?.let { BattleEngine.resolveAuroras(state, it) } ?: state
    }
    val forge = if (words?.contains(spell.word) == true) Stars.plan(spell.selectedTiles) else null
    val reach = board.reach(used)
    val halo = used.any { board[it].shining == StarKind.HALO }
    val smoke = if (halo) emptySet() else board.smokeTargets(used + reach.shattering)
    val shape = board.shape
    fun reset(next: Board) {
        board = next
        focus = 0
        used = emptyList()
    }
    fun paint(p: Int) {
        focus = p
        val tile = board.tiles[p]
        val hazard = Hazard.entries.find { it.label == tool }
        val star = StarKind.entries.find { it.label == tool }
        fun replace(next: Tile) = board.copy(tiles = board.tiles.toMutableList().apply { set(p, next) })
        if (tool == "Spell") {
            if (tile.selectable) used = if (p in used) used - p else used + p
            return
        }
        if (tool == "Inspect") return
        used = used - p
        board = when {
            star != null -> board.withStar(p, if (star == tile.star) null else star)
            hazard == tile.hazard && hazard != null -> board.clearHazards(listOf(p))
            hazard != null -> board.withHazard(listOf(p), hazard,
                if (hazard == Hazard.FROZEN) Board.FREEZE_TURNS else Board.HAZARD_TURNS)
            tool == "Seal" && tile.hazard != null -> replace(tile.copy(resistant = !tile.resistant))
            tool == "Glow" -> replace(tile.copy(glow = !tile.glow))
            tool == "Erase" -> replace(Tile(tile.id, tile.letter))
            else -> board
        }
    }
    CompositionLocalProvider(LocalTileSettings provides style) {
        if (settings) TileSettingsDialog({ style = it; settings = false }, dismiss = { settings = false })
        BoxWithConstraints(Modifier.fillMaxSize().background(Palette.Night).safeDrawingPadding()) {
            Starfield(Modifier.fillMaxSize(), seed = 11, count = 60)
            val side = minOf((maxWidth - 44.dp) / board.columns, maxHeight * .115f, 94.dp)
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = 540.dp).fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BackPill("Debug", back)
                    Spacer(Modifier.weight(1f))
                    Text("Tile showcase", color = Palette.Gold)
                    Spacer(Modifier.weight(1f))
                    DebugButton("Battle", Palette.Vine) { launch(board) }
                }
                val clock = plateClock(style.motion == TileMotion.STILL)
                repeat(board.rows) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(board.columns) { c ->
                            val p = r * board.columns + c
                            LetterTile(spell.displayTile(p), side, selectedOrder = used.indexOf(p).takeIf { it >= 0 }?.plus(1),
                                effects = board.plateEffects(p, used, reach, smoke, 100f * ((side + 6.dp) / side)), clock = clock, sketch = sketch) { paint(p) }
                        }
                    }
                }
                val tile = board[focus]
                Text("$tool  ·  " + if (used.isEmpty()) listOfNotNull(Letters.face(tile.letter), tile.star?.label,
                    tile.hazard?.label, "${tile.power} power").joinToString(" · ")
                    else "${spell.word}  ·  ${used.sumOf { board[it].power }} power", color = Palette.Mint)
                if (used.isNotEmpty()) Text(forge?.summary ?: "Not a word · no forge", color = Palette.Gold)
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    fun advance() {
                        val rng = Random.Default
                        val spent = used + reach.shattering
                        val refilled = board.refill(used, rng, forge?.rewards.orEmpty(), randomForge = true, shatter = reach.shattering)
                        val next = if (halo) refilled.clearHazards() else
                            refilled.clearHazards(reach.thawing).spreadBlight(rng).spreadWilt(rng).tickHazards()
                        reset(next.settleColumns(spent).advanceCoals().first.drift(rng))
                    }
                    ButtonFlow {
                        DebugButton("Tick", onClick = ::advance)
                        DebugButton("Clear word") { used = emptyList() }
                        DebugButton("Display") { settings = true }
                    }
                    Text("Choose a brush, then tap tiles. Hold a tile for details. Tick resolves board effects.", color = Palette.Mist)
                    @Composable fun brushes(labels: List<String>) {
                        ButtonFlow {
                            labels.forEach { label -> FilterChip(tool == label, { tool = label }, { Text(label) }) }
                        }
                    }
                    brushes(listOf("Spell", "Inspect", "Erase", "Glow", "Seal"))
                    Text("Celestial", color = Palette.Gold)
                    brushes(StarKind.entries.sortedBy { Stars.tierOf(it) }.map { it.label })
                    Text("Hazards", color = Palette.Gold)
                    brushes(Hazard.entries.map { it.label })
                    Text("Board", color = Palette.Gold)
                    ButtonFlow {
                        BoardShape.entries.forEach { size ->
                            FilterChip(shape == size, { reset(tileShowcase(size)) }, { Text(size.label) })
                        }
                        FilterChip(sketch, { sketch = !sketch }, { Text("Shuffle style") })
                    }
                    ButtonFlow {
                        DebugButton("Mixed") { reset(tileShowcase(shape)) }
                        DebugButton("Plain") { reset(board.copy(tiles = board.tiles.map { Tile(it.id, it.letter) })) }
                        DebugButton("Random") { reset(Board.generate(Random.Default, shape)) }
                        DebugButton("All celestial") {
                            reset(StarKind.entries.foldIndexed(Board.generate(Random.Default, shape)) { i, b, star -> b.withStar(i, star) })
                        }
                        DebugButton("All hazards") {
                            reset(Hazard.entries.foldIndexed(Board.generate(Random.Default, shape)) { i, b, h ->
                                b.withHazard(listOf(i), h, if (h == Hazard.FROZEN) Board.FREEZE_TURNS else Board.HAZARD_TURNS)
                            })
                        }
                    }
                }
            }
        }
    }
}
