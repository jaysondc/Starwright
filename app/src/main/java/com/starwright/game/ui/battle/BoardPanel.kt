package com.starwright.game.ui.battle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.BattleEngine
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Board
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.Goal
import com.starwright.game.logic.Item
import com.starwright.game.logic.Themes
import com.starwright.game.logic.WordTheme
import com.starwright.game.logic.Items
import com.starwright.game.logic.Letters
import com.starwright.game.logic.Phase
import com.starwright.game.logic.Reach
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Tool
import com.starwright.game.logic.Tile
import com.starwright.game.logic.WordPreview
import com.starwright.game.ui.ItemPick
import com.starwright.game.ui.Stage
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.KeyColors
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import com.starwright.game.ui.theme.Fonts

class BoardActions(
    val onTile: (Int) -> Unit,
    val onWordLetter: (Int) -> Unit,
    val onClear: () -> Unit,
    val onCast: () -> Unit,
    val onShuffle: () -> Unit,
    val onNewLetters: () -> Unit,
    val onItem: (Item) -> Unit,
    val onConfirmPick: () -> Unit = {},
    val onCancelPick: () -> Unit = {},
)

/**
 * Word bar, letter plates, items and turn buttons. Everything here can be held for an explanation.
 * Tall areas stack everything. Short, wide areas put the controls beside the grid: either side of it when there's room
 * (unfolded foldable, tabletop half: items left, turn buttons right), in one column on its right when not (landscape phone).
 */
@Composable
fun BoardPanel(
    state: BattleState,
    preview: WordPreview,
    stage: Stage,
    anchors: FxAnchors,
    actions: BoardActions,
    modifier: Modifier = Modifier,
    /** Kept for the first battle's hints; the empty bar always says how to spell now. */
    @Suppress("UNUSED_PARAMETER") showPrompt: Boolean = false,
) {
    val canAct = state.phase == Phase.PLAYER_TURN && !stage.busy
    // While Lantern Oil waits for its tiles, only the pick, its own button and cancel respond.
    val picking = stage.pick != null
    val free = canAct && !picking
    BoxWithConstraints(
        modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val wide = maxWidth > maxHeight * 1.3f
        val panelWidth = maxWidth
        val panelHeight = maxHeight
        // Big screens (tablets, an unfolded foldable) scale the bar, items and buttons up to use the room.
        val k = controlScale(maxWidth, maxHeight, wide)
        val gap = 8.dp * k
        if (wide) {
            // The grid is square and limited by height, so the controls take whatever width it leaves.
            val rows = state.board.rows; val cols = state.board.columns
            val gridH = panelHeight - 58.dp * k - 11.dp - gap
            val tileGap = if (minOf(panelWidth, gridH) > 520.dp) 14.dp else if (cols >= 5) 8.dp else 10.dp
            val tile = minOf((gridH - tileGap * (rows - 1)) / rows, 150.dp)
            val gridW = tile * cols + tileGap * (cols - 1)
            val spacing = 12.dp * k
            // With room for a column either side (an unfolded foldable, a tabletop half), the grid sits in the middle with
            // the items to its left and the turn buttons to its right. The grid may give up a little size for that.
            // Narrower panels (landscape phones) keep a single column beside the grid.
            val side = ((panelWidth - gridW) / 2 - spacing).coerceIn(MARGIN_MIN * k, MARGIN_MAX * k)
            val gridRoom = panelWidth - side * 2 - spacing * 2
            val margins = gridRoom >= gridW * 0.85f
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                WordBar(state, preview, free, anchors, actions, stage.pick, k)
                if (margins) Row(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.width(side)) {
                        ItemChips(state, canAct, actions.onItem, picking = picking, pickedItem = stage.pick?.item, k = k, vertical = true)
                    }
                    TileGrid(state, stage, canAct, anchors, actions, Modifier.width(minOf(gridRoom, gridW)).fillMaxHeight())
                    Column(Modifier.width(side), verticalArrangement = Arrangement.spacedBy(gap * 1.25f)) {
                        CastButton(state, preview, stage.shuffled != null, free, actions, Modifier.fillMaxWidth(), picking, k)
                        ShuffleButton(stage, free, actions, Modifier.fillMaxWidth(), k)
                        NewLettersButton(state, free, actions, Modifier.fillMaxWidth(), k)
                    }
                } else Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                    TileGrid(state, stage, canAct, anchors, actions, Modifier.weight(1f).fillMaxHeight())
                    Column(
                        Modifier.width((panelWidth - gridW - spacing).coerceIn(240.dp, 520.dp)).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(gap * 1.25f, Alignment.CenterVertically),
                    ) {
                        ItemChips(state, canAct, actions.onItem, picking = picking, pickedItem = stage.pick?.item, k = k)
                        CastButton(state, preview, stage.shuffled != null, free, actions, Modifier.fillMaxWidth(), picking, k)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                            ShuffleButton(stage, free, actions, Modifier.weight(1f), k)
                            NewLettersButton(state, free, actions, Modifier.weight(1f), k)
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                WordBar(state, preview, free, anchors, actions, stage.pick, k)
                TileGrid(state, stage, canAct, anchors, actions, Modifier.fillMaxWidth().weight(1f))
                ItemChips(state, canAct, actions.onItem, picking = picking, pickedItem = stage.pick?.item, k = k)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp * k), verticalAlignment = Alignment.CenterVertically) {
                    ShuffleButton(stage, free, actions, Modifier.width(92.dp * k), k)
                    CastButton(state, preview, stage.shuffled != null, free, actions, Modifier.weight(1f), picking, k)
                    NewLettersButton(state, free, actions, Modifier.width(92.dp * k), k)
                }
            }
        }
    }
}

/**
 * How much bigger than phone size the board's controls are drawn: 1 on phones, up to 1.45 on tablets and unfolded
 * foldables, picked from the room the panel has (by height beside the grid, by both ways when stacked under it).
 */
/** The narrowest and widest a margin column beside the grid gets, before [controlScale]. */
private val MARGIN_MIN = 150.dp
private val MARGIN_MAX = 260.dp

internal fun controlScale(width: Dp, height: Dp, wide: Boolean): Float {
    val k = if (wide) height / 400.dp else minOf(width / 390.dp, height / 560.dp)
    return k.coerceIn(1f, 1.45f)
}

// ---- Letter plates -------------------------------------------------------------------------

/** Plate rims by a letter's power: brass, bronze, silver, gold, starmetal. */
private val RIMS = listOf(Color(0xFFC9B98F), Color(0xFFC9B98F), Color(0xFFD08C55), Color(0xFFCFD6E6), Color(0xFFF2C14E), Color(0xFF9FF2FF))
private val RIM_DARK = listOf(Color(0xFF8E7F5A), Color(0xFF8E7F5A), Color(0xFF8F5A30), Color(0xFF7E879C), Color(0xFFB0831F), Color(0xFF4FB6C6))

internal fun rim(power: Int) = RIMS[power.coerceIn(1, 5)]
internal fun rimDark(power: Int) = RIM_DARK[power.coerceIn(1, 5)]

/** Each celestial tile kind's color, as engraved on its plate. */
internal fun starTint(kind: StarKind): Color = when (kind) {
    StarKind.STAR -> Color(0xFFF2C14E)
    StarKind.HALO -> Color(0xFFCFD6E6)
    StarKind.MOON -> Color(0xFF6FD3C7)
    StarKind.METEOR -> Color(0xFF9FF2FF)
    StarKind.FLARE -> Color(0xFFFF8A4C)
    StarKind.COMET -> Color(0xFFBFE6FF)
    StarKind.AURORA -> KeyColors.Aurora
    StarKind.NEBULA -> Color(0xFF8BE9A8)
}

/** The glyph engraved in each celestial tile (16-unit box). */
internal fun starGlyph(kind: StarKind): Pair<String, Boolean> = when (kind) {
    StarKind.STAR -> "M8 0L10 6L16 8L10 10L8 16L6 10L0 8L6 6Z" to true
    StarKind.HALO -> "M1 8a7 4 0 1 0 14 0a7 4 0 1 0 -14 0M8 1V4M8 12V15" to false
    StarKind.MOON -> "M10 1A7 7 0 1 0 15 11A6 6 0 0 1 10 1Z" to true
    StarKind.METEOR -> "M15 1L11 12L7 15L2 13L1 8L5 5L4 9L10 2L9 7Z" to true
    StarKind.FLARE -> "M8 0Q15 7 13 12Q8 18 3 12Q1 9 4 5L6 9Z" to true
    StarKind.COMET -> "M1 14L5 9M2 10L4 8M6 14L8 12M10 1V11M5 6H15M6 2L14 10M14 2L6 10" to false
    StarKind.AURORA -> "M2 11Q5 3 8 9Q11 15 14 5M2 14Q5 6 8 12Q11 18 14 8" to true
    StarKind.NEBULA -> "M14 8Q16 1 8 3Q1 5 3 11Q5 16 11 13Q15 10 10 7Q6 5 6 9L8 10" to false
}

private val glyphCache = HashMap<String, androidx.compose.ui.graphics.Path>()
internal fun svgPath(d: String): androidx.compose.ui.graphics.Path = glyphCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/** Draws a 16-unit glyph path into [box] at [alpha]. */
internal fun DrawScope.drawGlyph16(d: String, filled: Boolean, color: Color, topLeft: Offset, side: Float, stroke: Float = 1.6f) {
    val p = svgPath(d)
    translate(topLeft.x, topLeft.y) {
        scale(side / 16f, side / 16f, pivot = Offset.Zero) {
            if (filled) drawPath(p, color)
            drawPath(p, color, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
    }
}

/** Only identities introduced since the last committed grid can fall from above. */
internal class TileArrivals {
    private var previous: Board? = null
    fun commit(board: Board) {
        previous = board
    }
    fun enters(id: Long) = previous?.positionOf(id) == -1
}

/**
 * Tiles are laid out by identity, so a tile slides to its place in a shuffle preview and back, a new tile drops in from
 * above, and a cast tile lifts off the board. A preview is drawn as a sketch on a darker backdrop: only the places change,
 * and [actions] always hear the tile's real square. [forging] marks where the word's celestial tiles would land. Drag across tiles to spell (back over the last one to take it off); a dotted gold
 * line follows the word.
 */
@Composable
fun TileGrid(state: BattleState, stage: Stage, enabled: Boolean, anchors: FxAnchors, actions: BoardActions, modifier: Modifier = Modifier, forging: Map<Int, StarKind> = emptyMap()) {
    val density = LocalDensity.current
    val cue = LocalCue.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val columns = state.board.columns
        val rows = state.board.rows
        // Commit inside the same subcomposition as the keyed tiles, after their initial offsets.
        val arrivals = remember { TileArrivals() }
        SideEffect { arrivals.commit(state.board) }
        val gap = if (minOf(maxWidth, maxHeight) > 520.dp) 14.dp else if (columns >= 5) 8.dp else 10.dp
        val byWidth = (maxWidth - gap * (columns - 1)) / columns
        val byHeight = (maxHeight - gap * (rows - 1)) / rows
        // Plates are always square, whatever the screen or the board's size.
        val tileW = minOf(byWidth, byHeight, 150.dp)
        val tileH = tileW
        val gridW = tileW * columns + gap * (columns - 1)
        val gridH = tileH * rows + gap * (rows - 1)
        val stepX = with(density) { (tileW + gap).toPx() }
        val stepY = with(density) { (tileH + gap).toPx() }
        val tilePx = with(density) { tileW.toPx() } to with(density) { tileH.toPx() }
        // The tile shown in each place, and the place each tile is shown in.
        val shown = stage.shuffled?.takeIf { it.size == state.board.size }
        val sketch = shown != null
        val places = state.board.tiles.indices.map { shown?.indexOf(it) ?: it }
        // The preview sits a little smaller than the board, which leaves room for its label.
        val sheet by animateFloatAsState(if (sketch) 0.94f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "sheet")
        val currentShown = androidx.compose.runtime.rememberUpdatedState(shown)
        val currentState = androidx.compose.runtime.rememberUpdatedState(state)
        val currentEnabled = androidx.compose.runtime.rememberUpdatedState(enabled && stage.pick == null)

        Box(
            Modifier
                .size(gridW, gridH)
                .graphicsLayer { scaleX = sheet; scaleY = sheet; transformOrigin = TransformOrigin(0.5f, 1f) }
                .pointerInput(columns, rows, stepX, stepY) {
                    var last = -1
                    fun at(p: Offset): Int? {
                        val c = (p.x / stepX).toInt(); val r = (p.y / stepY).toInt()
                        if (c !in 0 until columns || r !in 0 until rows) return null
                        val lx = p.x - c * stepX; val ly = p.y - r * stepY
                        // Only the middle of a plate counts, so a diagonal drag doesn't clip a corner.
                        if (lx < tilePx.first * 0.14f || lx > tilePx.first * 0.86f || ly < tilePx.second * 0.14f || ly > tilePx.second * 0.86f) return null
                        val place = r * columns + c
                        return currentShown.value?.getOrNull(place) ?: place
                    }
                    detectDragGestures(
                        onDragStart = { p ->
                            last = at(p) ?: -1
                            val s = currentState.value
                            if (last >= 0 && currentEnabled.value && last !in s.selection) actions.onTile(last)
                        },
                        onDrag = { change, _ ->
                            if (!currentEnabled.value) return@detectDragGestures
                            val pos = at(change.position) ?: return@detectDragGestures
                            if (pos == last) return@detectDragGestures
                            val sel = currentState.value.selection
                            when {
                                sel.size >= 2 && sel[sel.size - 2] == pos -> actions.onTile(sel.last())
                                pos !in sel -> actions.onTile(pos)
                            }
                            last = pos
                            change.consume()
                        },
                    )
                },
        ) {
            if (sketch) SketchBackdrop(stage.shuffleTip, Modifier.matchParentSize())
            for (pos in 0 until state.board.size) {
                Box(
                    Modifier
                        .offset { IntOffset(((pos % columns) * stepX).roundToInt(), ((pos / columns) * stepY).roundToInt()) }
                        .size(tileW, tileH)
                        .onGloballyPositioned { anchors.slots[pos] = it.boundsInRoot().center },
                )
            }
            val pickState = stage.pick
            val picks = pickState?.picked
            // What the word would do to the tiles around it, shown on the real board only.
            val reach = if (sketch || !enabled) Reach() else state.board.reach(state.selection)
            val clock = plateClock(LocalTileSettings.current.motion == TileMotion.STILL)
            val clears = state.selectedTiles.any { it.shining == StarKind.HALO }
            val smoke = if (clears) emptySet() else state.board.smokeTargets(state.selection + reach.shattering)
            state.board.tiles.indices.forEach { pos ->
                val tile = state.board[pos]
                key(tile.id) {
                    val order = state.selection.indexOf(pos)
                    val place = places[pos]
                    val pick = when {
                        picks == null -> PickMark.NONE
                        pos in picks -> PickMark.PICKED
                        BattleEngine.canPick(state, pickState.item, pos) -> PickMark.CHOICE
                        else -> PickMark.DIMMED
                    }
                    AnimatedTile(
                        cued = cue?.tiles?.contains(pos) == true,
                        tile = state.displayTile(pos),
                        target = IntOffset(((place % columns) * stepX).roundToInt(), ((place / columns) * stepY).roundToInt()),
                        column = place % columns,
                        dropFrom = if (arrivals.enters(tile.id)) stepY * (rows + 0.5f) else 0f,
                        width = tileW,
                        height = tileH,
                        selectedOrder = if (order >= 0) order + 1 else null,
                        fresh = tile.id in state.freshlyLit,
                        launched = tile.id in stage.launched,
                        enabled = enabled && if (pickState != null) (pos in pickState.picked || BattleEngine.canPick(state, pickState.item, pos)) else (tile.selectable || order >= 0),
                        pick = pick,
                        price = when (tile.hazard) {
                            Hazard.LURING -> (tile.hazardTurns downTo 1).map { BattleEngine.lureCost(state, it) }
                            Hazard.THORNED, Hazard.BLIGHTED -> listOf(BattleEngine.thornCost(state))
                            Hazard.HEXED -> listOf(BattleEngine.hexCost(state))
                            else -> emptyList()
                        },
                        effects = state.board.plateEffects(pos, state.selection, reach, smoke, 100f * ((tileW + gap) / tileW)),
                        clock = clock,
                        sketch = sketch,
                        forging = if (sketch) null else forging[pos],
                        anchors = anchors,
                        onClick = { actions.onTile(pos) },
                    )
                }
            }
            // The word's path across the board.
            if (state.selection.size >= 2) Canvas(Modifier.matchParentSize()) {
                val pts = state.selection.map { places[it] }.map { p -> Offset((p % columns) * stepX + tilePx.first / 2, (p / columns) * stepY + tilePx.second / 2) }
                val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(path, Color(0x990b071f), style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx()))))
                drawPath(
                    path, Palette.Gold.copy(alpha = 0.95f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx()))),
                )
            }
        }
    }
}

@Composable
private fun AnimatedTile(
    tile: Tile,
    target: IntOffset,
    column: Int,
    dropFrom: Float,
    width: Dp,
    height: Dp,
    selectedOrder: Int?,
    fresh: Boolean,
    launched: Boolean,
    enabled: Boolean,
    anchors: FxAnchors,
    onClick: () -> Unit,
    pick: PickMark = PickMark.NONE,
    /** What a luring tile costs now, then on each turn it has left. */
    price: List<Int> = emptyList(),
    /** What the word being spelled would do to this tile. */
    effects: PlateEffects = PlateEffects(),
    clock: State<Float>? = null,
    sketch: Boolean = false,
    forging: StarKind? = null,
    /** The practice fight is pointing at it. */
    cued: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    // New tiles start above the grid and fall into place, staggered by column.
    val offset = remember(width, height) { Animatable(IntOffset(target.x, target.y - dropFrom.roundToInt()), IntOffset.VectorConverter) }
    LaunchedEffect(target) {
        if (offset.value == target) return@LaunchedEffect
        if (offset.value.y < target.y - 1) delay(column * 35L + (target.y / 8).toLong())
        offset.animateTo(target, tween(340, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    val selected = selectedOrder != null
    val pop = remember { Animatable(1f) }
    var wasSelected by remember { androidx.compose.runtime.mutableStateOf(selected) }
    LaunchedEffect(selected) {
        if (wasSelected == selected) return@LaunchedEffect
        wasSelected = selected
        if (selected) { pop.snapTo(0.9f); pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow)) }
        else { pop.snapTo(0.95f); pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) }
    }
    val lift by animateFloatAsState(if (selected) 1f else 0f, spring(stiffness = Spring.StiffnessMediumLow), label = "lift")
    // A cast tile lifts off the board and fades as its letter joins the attack.
    val gone by animateFloatAsState(if (launched) 1f else 0f, tween(if (launched) 260 else 0), label = "gone")

    Box(
        Modifier
            .offset { offset.value }
            .graphicsLayer {
                val s = pop.value * (1f + 0.04f * lift) * (1f - 0.25f * gone)
                scaleX = s; scaleY = s
                translationY = -lift * 4.dp.toPx() - gone * 26.dp.toPx()
                alpha = 1f - gone
            }
            .onGloballyPositioned { anchors.tiles[tile.id] = it.boundsInRoot().center }
            .cue(cued, width * .2f),
    ) {
        LetterTile(tile, width, height, selectedOrder, fresh, enabled, pick, price, effects, clock, sketch, forging) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onClick()
        }
    }
}

/** How a tile looks while Lantern Oil waits for its picks. */
enum class PickMark { NONE, CHOICE, PICKED, DIMMED }

/** Shared by the grid. Reading time only in draw/layer blocks avoids recomposing each frame. */
@Composable
internal fun plateClock(still: Boolean): State<Float> {
    if (still) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "plates").animateFloat(
        0f, 3600f, infiniteRepeatable(tween(3600000, easing = LinearEasing)), label = "seconds")
}

@Composable
fun LetterTile(
    tile: Tile,
    width: Dp,
    height: Dp = width,
    selectedOrder: Int? = null,
    fresh: Boolean = false,
    enabled: Boolean = true,
    pick: PickMark = PickMark.NONE,
    /** What a luring tile costs now, then on each turn it has left. */
    price: List<Int> = emptyList(),
    /** What the word being spelled would do to this tile. */
    effects: PlateEffects = PlateEffects(),
    clock: State<Float>? = null,
    /** Drawn as a sketch: the shuffle preview's copy of the tile. */
    sketch: Boolean = false,
    /** The celestial tile this square would get from the word. */
    forging: StarKind? = null,
    recap: Boolean = false,
    onClick: () -> Unit = {},
) {
    val density = LocalDensity.current
    val corner = minOf(width, height) * 0.19f
    val shape = RoundedCornerShape(corner)
    val selected = selectedOrder != null
    val wildcard = tile.shining == StarKind.AURORA && (selectedOrder == null || tile.letter == '?') && !recap
    val settings = LocalTileSettings.current
    val still = recap || settings.motion == TileMotion.STILL
    val animated = !still && (tile.glowBonus > 0 || tile.lit || tile.hazard != null || tile.suppressed || effects.frost || effects.smoke)
    val timer = clock ?: plateClock(!animated)
    val tremor = !still && (effects.frost || effects.smoke)
    val drift = !still && tile.hazard == Hazard.DRIFTING
    // Surviving tiles keep their identity through gravity, so resolve contact on the moving plate.
    var previous by remember(tile.id) { androidx.compose.runtime.mutableStateOf(tile) }
    val reaction = remember(tile.id) { Animatable(1f) }
    var tint by remember(tile.id) { androidx.compose.runtime.mutableStateOf(Color.Transparent) }
    LaunchedEffect(tile.id, tile.hazard, tile.suppressed, tile.glowBonus, still) {
        val old = previous
        previous = tile
        if (still) return@LaunchedEffect
        tint = when {
            old.hazard == Hazard.FROZEN && tile.hazard == null -> Color(0xFFB9F7FF)
            tile.hazard == Hazard.BLIGHTED && old.hazard != tile.hazard -> Color(0xFFADDE65)
            tile.hazard == Hazard.SMOULDERING && old.hazard != tile.hazard -> Color(0xFFFF983F)
            tile.hazard == Hazard.WILTED && old.hazard != tile.hazard -> Color(0xFFC7C49A)
            tile.hazard == Hazard.WILDFIRE && old.hazard != tile.hazard -> Color(0xFFFFD75A)
            old.suppressed != tile.suppressed -> Color(0xFFAC88FF)
            old.glowBonus < tile.glowBonus -> Palette.Gold
            else -> return@LaunchedEffect
        }
        reaction.snapTo(0f)
        reaction.animateTo(1f, tween(580, easing = LinearEasing))
    }
    val art = remember(tile, settings, effects) { PlateArt(tile, settings, effects) }
    Box(
        Modifier.size(width, height)
            .alpha(if (pick == PickMark.DIMMED) 0.35f else if (sketch) .62f else 1f)
            .graphicsLayer {
                if (tremor) {
                    translationX = size.width * .011f * wave(timer.value, 1.15f)
                    translationY = size.height * .004f * wave(timer.value, .575f)
                }
            }
            .drawBehind {
                val radius = CornerRadius(corner.toPx())
                if (!art.empty && !sketch) {
                    drawRoundRect(art.lip, Offset(0f, size.height * .04f), size, radius)
                }
                val choosing = pick == PickMark.CHOICE || pick == PickMark.PICKED
                if (selected || choosing) {
                    val gold = if (choosing) KeyColors.Star else Palette.Gold
                    val pad = size.width * .026f
                    val outer = Size(size.width + 2 * pad, size.height + 2 * pad)
                    val edge = Offset(-pad, -pad)
                    drawRoundRect(Color(0xAA100B24), edge, outer, radius, style = Stroke(pad * 1.6f))
                    val pulse = if (still || selected) 1f else .78f + .22f * wave(timer.value, 1.3f)
                    drawRoundRect(gold.copy(alpha = pulse), edge, outer, radius, style = Stroke(pad))
                }
            }
            .clip(shape)
            .then(if (recap) Modifier else Modifier.holdForInfo(card = { InfoText.tile(tile, fresh, price, wildcard) }, onTap = onClick, tapEnabled = enabled, tapLabel = if (wildcard) "Use Aurora wildcard" else "Use ${Letters.face(tile.letter)}")),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            art.paint(this, if (animated) timer.value else 0f, false, selected, sketch)
        }
        Text(
            text = if (wildcard) "?" else Letters.face(tile.letter),
            color = Color.Black,
            fontFamily = Fonts.heading,
            fontWeight = FontWeight.SemiBold,
            fontSize = with(density) { (minOf(width,height) * if (tile.letter == Letters.QU) .32f else .44f).toSp() },
            modifier = Modifier.graphicsLayer {
                if (drift) {
                    rotationZ = 4f * wave(timer.value, 1.9f)
                    translationX = size.width * .035f * wave(timer.value, 1.9f)
                }
            },
        )
        Canvas(Modifier.fillMaxSize()) {
            art.paint(this, if (animated) timer.value else 0f, true, selected, sketch)
            val p = reaction.value
            if (!still && p < 1f) {
                val radius = size.minDimension * (.23f + .38f * p)
                repeat(12) { i ->
                    val a = i * kotlin.math.PI / 6
                    val ray = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
                    drawLine(tint.copy(alpha = 1f - p), center + ray * radius, center + ray * (radius * 1.22f),
                        strokeWidth = size.minDimension * .035f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }
        if (tile.hazard != null) {
            Box(Modifier.align(Alignment.TopStart).padding(width * .04f).size(width * .25f)
                .background(Color(0xFF1D1734), androidx.compose.foundation.shape.CircleShape)
                .border(width * .014f, if (tile.sealed) Palette.Gold else Color.White, androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center) {
                Text(tile.hazardTurns.toString(), color = Color.White, fontWeight = FontWeight.Black,
                    fontSize = with(density) { (width * .145f).toSp() })
            }
        }
        if (forging != null) ForgeMark(forging, minOf(width, height) * 0.36f, Modifier.align(Alignment.TopEnd).padding(minOf(width, height) * 0.05f))
        if (pick == PickMark.PICKED) HazardBadge("✓", KeyColors.Star, minOf(width, height), Modifier.align(Alignment.TopEnd), Palette.Ink)
    }
}

/** On a square where the word will forge a celestial tile: that tile's glyph in a dark disc, pulsing. */
@Composable
private fun ForgeMark(kind: StarKind, size: Dp, modifier: Modifier) {
    val t by rememberInfiniteTransition(label = "forge").animateFloat(0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "f")
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        drawCircle(Palette.Night, radius = r)
        drawCircle(starTint(kind).copy(alpha = 0.55f + 0.45f * t), radius = r - 0.75.dp.toPx(), style = Stroke(width = 1.5.dp.toPx()))
        val side = r * 1.15f
        val (d, filled) = starGlyph(kind)
        drawGlyph16(d, filled, starTint(kind), Offset((this.size.width - side) / 2, (this.size.height - side) / 2), side)
    }
}

/** Behind the shuffle preview: a darker, dashed sheet that says what it is. */
@Composable
private fun SketchBackdrop(tip: Boolean, modifier: Modifier) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val o = 5.dp.toPx()
            val at = Offset(-o, -o); val sheet = Size(size.width + 2 * o, size.height + 2 * o); val cr = CornerRadius(18.dp.toPx())
            drawRoundRect(Color(0xFF060918).copy(alpha = 0.82f), at, sheet, cr)
            drawRoundRect(Palette.Teal.copy(alpha = 0.7f), at, sheet, cr, style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))))
        }
        Text(
            if (tip) "Preview only. Your tiles stay where they are." else "Preview",
            color = Palette.Ink, fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-20).dp).background(Palette.Teal, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

/** A small map of the real board, with the squares the word uses lit. */
@Composable
private fun BoardMap(state: BattleState, side: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(side * state.board.columns / state.board.rows, side)) {
        val cols = state.board.columns
        val step = size.height / state.board.rows
        val cell = step * 0.78f
        for (pos in 0 until state.board.size) {
            val at = Offset((pos % cols) * step + (step - cell) / 2, (pos / cols) * step + (step - cell) / 2)
            val used = pos in state.selection
            drawRoundRect(if (used) Palette.Gold else Palette.Mist.copy(alpha = 0.3f), at, Size(cell, cell), CornerRadius(cell * 0.25f))
        }
    }
}

@Composable
private fun HazardBadge(text: String, background: Color, tileSize: Dp, modifier: Modifier, color: Color = Color.White) {
    val density = LocalDensity.current
    Text(
        text = text,
        color = color,
        fontSize = with(density) { (tileSize * 0.16f).toSp() },
        lineHeight = with(density) { (tileSize * 0.18f).toSp() },
        fontWeight = FontWeight.ExtraBold,
        modifier = modifier.padding(tileSize * 0.06f).background(background, RoundedCornerShape(50)).padding(horizontal = tileSize * 0.06f),
    )
}

// ---- Word bar ------------------------------------------------------------------------------

/** Each damage tier's color: plain mist, then teal, gold, ember, lilac and rose. */
internal fun tierColor(tier: Int): Color = when (tier) {
    0 -> Palette.Mist
    1 -> Palette.Teal
    2 -> Palette.Gold
    3 -> Palette.Ember
    4 -> Palette.Lilac
    else -> Palette.Rose
}

internal val TIER_NAMES = listOf("damage", "Bright", "Brilliant", "Radiant", "Stellar", "Supernova")

/** Each tier's own icon (16-unit box), so strength never rides on color alone. */
internal val TIER_ICONS = listOf(
    "M8 6a2 2 0 1 0 0.01 0Z",
    "M8 1 L9.5 6.5 L15 8 L9.5 9.5 L8 15 L6.5 9.5 L1 8 L6.5 6.5 Z",
    "M6 3 L7.2 7.8 L12 9 L7.2 10.2 L6 15 L4.8 10.2 L0 9 L4.8 7.8 Z M12.5 0.5 L13.2 2.8 L15.5 3.5 L13.2 4.2 L12.5 6.5 L11.8 4.2 L9.5 3.5 L11.8 2.8 Z",
    "M8 4.5a3.5 3.5 0 1 0 0.01 0Z M8 0 L9 3 L7 3 Z M8 16 L7 13 L9 13 Z M0 8 L3 7 L3 9 Z M16 8 L13 9 L13 7 Z M2.3 2.3 L4.8 3.4 L3.4 4.8 Z M13.7 13.7 L11.2 12.6 L12.6 11.2 Z M13.7 2.3 L12.6 4.8 L11.2 3.4 Z M2.3 13.7 L3.4 11.2 L4.8 12.6 Z",
    "M8 0 L9.3 5 L13.7 2.3 L11 6.7 L16 8 L11 9.3 L13.7 13.7 L9.3 11 L8 16 L6.7 11 L2.3 13.7 L5 9.3 L0 8 L5 6.7 L2.3 2.3 L6.7 5 Z",
    "M8 0 L9 4.5 L12 1.1 L11.3 5.5 L15.5 4 L12.4 7.2 L16 9 L11.6 9.6 L14 13.4 L10 11.5 L9.3 16 L7.6 11.8 L4.6 15.2 L5.2 10.8 L1 12.2 L4 9 L0 7.1 L4.4 6.5 L2.1 2.6 L6.1 4.5 Z",
)

@Composable
internal fun TierIcon(tier: Int, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { scale(this.size.width / 16f, this.size.height / 16f, pivot = Offset.Zero) { drawPath(svgPath(TIER_ICONS[tier.coerceIn(0, 5)]), color) } }
}

@Composable
private fun WordBar(state: BattleState, preview: WordPreview, canAct: Boolean, anchors: FxAnchors, actions: BoardActions, pick: ItemPick? = null, k: Float = 1f) {
    if (pick != null) { Box(Modifier.padding(top = 10.dp)) { PickBar(pick, actions, k) }; return }
    val tier = if (preview.valid) preview.tier else -1
    val edge = if (preview.valid) tierColor(tier) else Palette.Mist.copy(alpha = 0.25f)
    val chapterTheme = com.starwright.game.logic.Campaign.chapterOf(state.enemy)?.theme
    Box(Modifier.fillMaxWidth().padding(top = if (chapterTheme != null) 11.dp else 0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(58.dp * k)
                .background(Palette.NightHigh, RoundedCornerShape(14.dp))
                .border(1.5.dp, edge, RoundedCornerShape(14.dp))
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                val count = state.selection.size
                val gap = if (count > 9) 2.dp else 4.dp
                val letterW = if (count == 0) 28.dp * k else ((maxWidth - gap * (count - 1)) / count).coerceIn(17.dp, 28.dp * k)
                val scroll = rememberScrollState()
                LaunchedEffect(count, scroll.maxValue) { scroll.animateScrollTo(scroll.maxValue) }
                Row(Modifier.horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                    if (count == 0) Text(
                        if (canAct) "Tap or drag across letters to spell." else if (state.phase == Phase.ENEMY_TURN) "${state.enemy.name} is moving…" else "",
                        color = Palette.Mist, fontSize = 12.5.sp * k, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    state.selection.forEachIndexed { i, position ->
                        val tile = state.displayTile(position)
                        key(tile.id) {
                            val pop = remember { Animatable(0.2f) }
                            LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium)) }
                            Box(
                                Modifier
                                    .size(letterW, 40.dp * k)
                                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = (1f - pop.value) * 25f }
                                    .drawBehind { drawRoundRect(Palette.BrassDark, topLeft = Offset(0f, 2.dp.toPx()), size = size, cornerRadius = CornerRadius(7.dp.toPx())) }
                                    .background(tile.star?.let { Brush.verticalGradient(listOf(Palette.Ivory, starTint(it).copy(alpha = 0.55f))) } ?: Brush.verticalGradient(listOf(Palette.Ivory, Palette.Ivory)), RoundedCornerShape(7.dp))
                                    .onGloballyPositioned { anchors.wordLetters[i] = it.boundsInRoot().center }
                                    .holdForInfo(card = { InfoText.tile(tile, false, wildcard = tile.letter == '?') }, onTap = { actions.onWordLetter(i) }, tapLabel = "Remove"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(Letters.face(tile.letter), color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = (if (tile.letter == Letters.QU) 13.sp else 18.sp) * k)
                            }
                        }
                    }
                }
            }
            when {
                preview.word.length < 3 -> Unit
                preview.valid -> Unit
                else -> Text("not a word", color = Palette.Rose, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (state.selection.isNotEmpty()) ClearButton(canAct, actions.onClear, k)
        }
        // An enemy whose weakness moves shows that instead; a word that hits either theme shows the one it hit.
        val shown = preview.theme?.takeIf { preview.valid } ?: state.weakness?.takeIf { state.enemy.shifts } ?: chapterTheme
        shown?.let { theme ->
            val hit = preview.valid && preview.theme != null
            val pct = preview.parts.boosts.firstOrNull { it.first == theme.label }?.second ?: if (theme == state.weakness) Themes.WEAKNESS_PCT else Themes.REGION_PCT
            ThemeTab(theme, pct, hit, Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = (-11).dp))
        }
        if (preview.valid) Row(Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = (-9).dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (preview.info.modern) BarTag("Modern", KeyColors.Aurora) { InfoText.modern(preview.word) }
            state.traits.deafTo?.takeIf { preview.parts.muffled }?.let { type ->
                BarTag("Deaf to ${type.plural}: ½", KeyColors.Guard) { InfoText.deaf(state.enemy.name, type) }
            }
        }
    }
}

/** A small pill on the word bar's top edge saying something about the word in it. */
@Composable
private fun BarTag(text: String, color: Color, card: () -> InfoCard) = Text(
    text, color = Palette.Ink, fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Black, maxLines = 1,
    modifier = Modifier.background(color, RoundedCornerShape(50)).holdForInfo(card = card).padding(horizontal = 7.dp, vertical = 2.dp),
)

/** "Sky and shore +50%", on the bar's top edge; it lights up when the word is one of the chapter's bonus words. */
@Composable
private fun ThemeTab(theme: WordTheme, pct: Int, hit: Boolean, modifier: Modifier) {
    val pop = remember(hit, theme) { Animatable(if (hit) 0.6f else 0.85f) }
    LaunchedEffect(hit, theme) { pop.animateTo(1f, spring(dampingRatio = 0.45f)) }
    Text(
        "${theme.label} +$pct%",
        color = if (hit) Palette.Ink else Palette.Mist,
        fontSize = 10.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
        modifier = modifier
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            .background(if (hit) Palette.Rose else Palette.Dusk, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .holdForInfo(card = { InfoText.theme(theme, pct) })
            .padding(horizontal = 9.dp, vertical = 1.dp),
    )
}

/** The damage box at the bar's end: the tier's icon and number, and its name underneath. */
@Composable
private fun ClearButton(enabled: Boolean, onClick: () -> Unit, k: Float = 1f) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(40.dp * k, 48.dp * k)
            .alpha(if (enabled) 1f else 0.4f)
            .holdForInfo(card = InfoText::clear, onTap = {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }, tapEnabled = enabled, tapLabel = "Clear"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(14.dp * k)) {
            val w = 2.dp.toPx()
            drawLine(Palette.Mist, Offset(size.width * 0.14f, size.height * 0.14f), Offset(size.width * 0.86f, size.height * 0.86f), strokeWidth = w, cap = StrokeCap.Round)
            drawLine(Palette.Mist, Offset(size.width * 0.86f, size.height * 0.14f), Offset(size.width * 0.14f, size.height * 0.86f), strokeWidth = w, cap = StrokeCap.Round)
        }
    }
}

// ---- Items ---------------------------------------------------------------------------------

/**
 * Items as chips over the turn buttons, and the familiar's countdown: one row that always fills the width and never
 * scrolls. Each chip shares the row evenly and says as much as fits (name and count, a short name, or just the count).
 * Held, each explains itself.
 */
@Composable
private fun ItemChips(state: BattleState, canAct: Boolean, onItem: (Item) -> Unit, picking: Boolean = false, pickedItem: Item? = null, k: Float = 1f, vertical: Boolean = false) {
    val shown = state.belt.filter { it in Items.potions || state.available(it) > 0 }
    val cue = LocalCue.current
    if (shown.isEmpty() && state.familiar == null) {
        // The practice brings the items in later: their room is kept, so the board doesn't change size.
        if (cue != null) Spacer(Modifier.height(42.dp * k))
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Every chip says the same amount: full names if they all fit, else first words, else just the counts.
        val cells = if (vertical) 1 else shown.size + (if (state.familiar != null) 1 else 0)
        val gap = (if (cells > 5) 3.dp else 6.dp) * k
        val room = (maxWidth - gap * (cells - 1)) / cells - 16.dp * k - 18.dp * k - 5.dp
        val style = androidx.compose.ui.text.TextStyle(fontSize = 12.5.sp * minOf(k, 1.12f), fontWeight = FontWeight.ExtraBold)
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val px = with(LocalDensity.current) { room.roundToPx() }
        fun fits(text: String) = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width <= px
        val level = when {
            shown.all { fits("${it.label} ×${state.available(it)}") } -> 0
            shown.all { fits("${it.label.substringBefore(' ')} ×${state.available(it)}") } -> 1
            else -> 2
        }
        // Stacked in a margin column beside the grid, or in a row under it.
        if (vertical) Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(gap * 1.5f)) {
            shown.forEach { item -> ItemChip(item, state, canAct, onItem, picking, pickedItem, Modifier.fillMaxWidth().cue(cue?.item == item), k, level) }
            state.familiar?.let { f -> FamiliarPill(f, state, Modifier.fillMaxWidth(), k) }
        } else Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically,
        ) {
            shown.forEach { item -> ItemChip(item, state, canAct, onItem, picking, pickedItem, Modifier.weight(1f).cue(cue?.item == item), k, level) }
            state.familiar?.let { f -> FamiliarPill(f, state, Modifier.weight(1f), k) }
        }
    }
}

/** The longest of [options] that fits [maxWidth] at [style]; the last one if none does. */
@Composable
private fun fitText(options: List<String>, maxWidth: Dp, style: androidx.compose.ui.text.TextStyle): String {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val px = with(LocalDensity.current) { maxWidth.roundToPx() }
    return options.firstOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= px } ?: options.last()
}

@Composable
private fun ItemChip(item: Item, state: BattleState, canAct: Boolean, onItem: (Item) -> Unit, picking: Boolean, pickedItem: Item?, modifier: Modifier, k: Float, level: Int) {
    val haptics = LocalHapticFeedback.current
    val count = state.available(item)
    val pickingThis = picking && pickedItem == item
    val usable = canAct && if (picking) pickingThis else BattleEngine.canUse(state, item)
    val active = (item == Item.EMBER_VIAL && state.emberReady) || pickingThis
    val bump = remember { Animatable(1f) }
    LaunchedEffect(count) { bump.snapTo(1.12f); bump.animateTo(1f, spring(dampingRatio = 0.4f)) }
    val hint = usable && !picking && item == state.belt.firstOrNull { candidate ->
        BattleEngine.canUse(state, candidate) && when (candidate) {
            Item.DEWDROP -> state.heroVitality <= .5f
            Item.CLARITY_SALT -> state.hasAilments
            Item.LANTERN_OIL -> state.board.cleanable.size >= 2 || state.board.cleanable.any { state.board[it].hazard == Hazard.SHADOWED }
            Item.QUIET_BELL -> state.windUp
            Item.EMBER_VIAL -> state.word.length >= 6
            Item.BLANK_PAGE -> false
            Item.STARSEED -> state.board.tiles.none { it.lit }
        }
    }
    val pulse = if (hint) rememberInfiniteTransition(label = "item").animateFloat(.35f, 1f,
        infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "halo").value else 0f
    val edge = when { hint -> Palette.Gold.copy(alpha = pulse); active -> Palette.Gold; usable -> Palette.Rose.copy(alpha = 0.85f); else -> Palette.Dusk }
    BoxWithConstraints(
        modifier
            .height(42.dp * k)
            .graphicsLayer { scaleX = bump.value; scaleY = bump.value }
            .background(if (active) Palette.Gold.copy(alpha = 0.16f) else Palette.NightHigh, RoundedCornerShape(50))
            .border(if (hint) 3.dp else 1.dp, edge, RoundedCornerShape(50))
            .holdForInfo(card = { InfoText.item(item, count, state) }, onTap = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onItem(item)
            }, tapEnabled = usable, tapLabel = "Use ${item.label}")
            .padding(horizontal = (if (level == 2) 3.dp else 8.dp) * k),
        contentAlignment = Alignment.Center,
    ) {
        val icon = minOf(18.dp * k, maxWidth * .38f)
        val style = androidx.compose.ui.text.TextStyle(fontSize = 12.5.sp * minOf(k, 1.12f), fontWeight = FontWeight.ExtraBold)
        val name = if (pickingThis) "Picking" else if (active) "Ready" else item.label
        val label = when (level) {
            0 -> "$name ×$count"
            1 -> "${name.substringBefore(' ')} ×$count"
            else -> "×$count"
        }.let { fitText(listOf(it, "×$count"), maxWidth - icon - 5.dp, style) }
        if (maxWidth < 50.dp * k) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(17.dp * k).alpha(if (count > 0) 1f else .35f)) { drawItemIcon(item) }
                Text("$count", style = style, color = if (usable || active) Palette.GoldPale else Palette.Mist, maxLines = 1)
            }
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(icon).alpha(if (count > 0) 1f else 0.35f)) { drawItemIcon(item) }
            Spacer(Modifier.width(5.dp))
            Text(label, style = style, color = if (usable || active) Palette.GoldPale else Palette.Mist.copy(alpha = 0.55f), maxLines = 1, softWrap = false)
        }
    }
}

/** "Wick · 1 of 4": a ring fills each turn, and the familiar acts when it's full. */
@Composable
private fun FamiliarPill(charm: com.starwright.game.logic.Charm, state: BattleState, modifier: Modifier, k: Float) {
    val charge = state.familiarCharge
    val turns = com.starwright.game.logic.Charms.FAMILIAR_TURNS
    BoxWithConstraints(
        modifier.height(42.dp * k)
            .alpha(if (state.stasis > 0) .6f else 1f)
            .background(Palette.NightHigh, RoundedCornerShape(50))
            .border(1.dp, (if (state.stasis > 0) StatusFamily.HOLD.color else Palette.Teal).copy(alpha = 0.7f), RoundedCornerShape(50))
            .holdForInfo(card = { InfoText.familiar(charm, state) })
            .padding(horizontal = 4.dp * k),
        contentAlignment = Alignment.Center,
    ) {
        val ring = minOf(16.dp * k, maxWidth * .30f)
        val style = androidx.compose.ui.text.TextStyle(fontSize = 12.5.sp * k, fontWeight = FontWeight.ExtraBold)
        val now = charge.coerceAtMost(turns)
        val label = fitText(if (state.stasis > 0) listOf("${charm.label} · asleep", "Asleep", "zz") else listOf("${charm.label} · $now of $turns", "${charm.label} $now/$turns", "$now/$turns"), maxWidth - ring - 6.dp, style)
        if (maxWidth < 52.dp * k) {
            Text(if (state.stasis > 0) "zz" else "$now/$turns", style = style, color = Palette.Teal, maxLines = 1)
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(ring)) {
                drawCircle(Palette.Dusk, style = Stroke(width = 2.5.dp.toPx()))
                drawArc(Palette.Teal, -90f, 360f * charge / turns, false, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            }
            Spacer(Modifier.width(6.dp))
            Text(label, style = style, color = Palette.GoldPale, maxLines = 1, softWrap = false)
        }
    }
}

// ---- Turn buttons --------------------------------------------------------------------------

@Composable
private fun CastButton(state: BattleState, preview: WordPreview, shuffled: Boolean, canAct: Boolean, actions: BoardActions, modifier: Modifier, picking: Boolean = false, k: Float = 1f) {
    val haptics = LocalHapticFeedback.current
    if (shuffled) {
        // Nothing can be cast from a preview; the map shows where the word's tiles really are.
        val shape = RoundedCornerShape(27.dp * k)
        Row(
            modifier
                .height(54.dp * k)
                .background(Palette.NightHigh, shape)
                .border(2.dp, Palette.Teal, shape)
                .holdForInfo(card = InfoText::backToBoard, onTap = { haptics.performHapticFeedback(HapticFeedbackType.ContextClick); actions.onCast() }, tapEnabled = canAct, tapLabel = "Back to board"),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            BoardMap(state, 40.dp * k)
            Spacer(Modifier.width(10.dp * k))
            Text("Back to board", color = Palette.Teal, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 17.sp * k, maxLines = 1)
        }
        return
    }
    val cue = LocalCue.current
    val enabled = canAct && preview.valid && cue?.lesson?.casts != false
    val label = when {
        state.phase == Phase.ENEMY_TURN -> "${state.enemy.name}…"
        picking -> "Picking tiles…"
        preview.valid -> "Cast ${preview.word}"
        else -> "Cast"
    }
    val pulse = if (enabled) {
        val t by rememberInfiniteTransition(label = "cast").animateFloat(0f, 1f, infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "b")
        t
    } else 0f
    val bg = when {
        enabled -> Palette.Gold
        else -> Color(0xFF5A5F86)
    }
    BoxWithConstraints(
        modifier
            .height(54.dp * k)
            .cue(cue?.control == Goal.CAST)
            .drawBehind {
                if (pulse > 0f) {
                    val spread = 5.dp.toPx() + 6.dp.toPx() * pulse
                    drawRoundRect(Brush.radialGradient(listOf(bg.copy(alpha = 0.55f * pulse), Color.Transparent), center = center, radius = size.width * 0.6f),
                        topLeft = Offset(-spread, -spread), size = Size(size.width + spread * 2, size.height + spread * 2), cornerRadius = CornerRadius(size.height))
                }
            }
            .background(bg, RoundedCornerShape(27.dp * k))
            .holdForInfo(card = { InfoText.cast(preview, state.enemy.name, state.enemyHp, state.enemy.maxHp) },
                onTap = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); actions.onCast() }, tapEnabled = enabled, tapLabel = label),
        contentAlignment = Alignment.Center,
    ) {
        // A long word in a narrow button (a phone, a margin column) shrinks a little before it would be cut off.
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val room = with(LocalDensity.current) { (maxWidth - 16.dp).roundToPx() }
        // Measured in the style it is drawn in: the theme's letter spacing doesn't shrink with the letters.
        val style = androidx.compose.material3.LocalTextStyle.current.merge(fontFamily = Fonts.heading, fontWeight = FontWeight.Bold)
        val fit = remember(label, room, k, style) {
            generateSequence(1f) { it - 0.04f }.first {
                it < 0.65f || measurer.measure(label, style.copy(fontSize = 19.sp * k * it), maxLines = 1, softWrap = false).size.width <= room
            }
        }
        Column(Modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold,
                fontSize = 19.sp * k * fit, lineHeight = 21.sp * k, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (enabled && preview.forges.isNotEmpty()) Text(preview.forge.summary, color = Palette.Ink,
                fontSize = 11.sp * k, lineHeight = 13.sp * k, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Shuffle and New letters: quiet outlined buttons either side of Cast. */
@Composable
private fun ShuffleButton(stage: Stage, enabled: Boolean, actions: BoardActions, modifier: Modifier, k: Float) =
    LessonTool(Tool.SHUFFLE, Goal.SHUFFLE, modifier) { m ->
        SideButton(if (stage.shuffled != null) "Shuffle again" else "Shuffle", enabled, { InfoText.shuffle() }, actions.onShuffle, m, k)
    }

@Composable
private fun NewLettersButton(state: BattleState, enabled: Boolean, actions: BoardActions, modifier: Modifier, k: Float) =
    LessonTool(Tool.NEW_LETTERS, Goal.NEW_LETTERS, modifier) { m ->
        SideButton("New letters", enabled, { InfoText.newLetters(state.enemy.name, state) }, actions.onNewLetters, m, k)
    }

/** A control that keeps its place but stays out of sight until the practice fight gets to it, then glows while it's the point. */
@Composable
private fun LessonTool(tool: Tool, goal: Goal, modifier: Modifier, control: @Composable (Modifier) -> Unit) {
    val cue = LocalCue.current
    if (cue?.shows(tool) == false) Box(modifier) else control(modifier.cue(cue?.control == goal))
}

@Composable
private fun SideButton(text: String, enabled: Boolean, info: () -> InfoCard, onClick: () -> Unit, modifier: Modifier, k: Float = 1f) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(14.dp * k)
    Box(
        modifier
            .height(50.dp * k)
            .background(Palette.NightHigh, shape)
            .border(1.dp, Palette.Mist.copy(alpha = if (enabled) 0.35f else 0.15f), shape)
            .holdForInfo(card = info, onTap = { haptics.performHapticFeedback(HapticFeedbackType.ContextClick); onClick() }, tapEnabled = enabled, tapLabel = text),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) Palette.GoldPale else Palette.Mist.copy(alpha = 0.45f), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp * k, lineHeight = 14.sp * k, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** The small corner icon for each celestial tile kind. */
fun DrawScope.drawStarIcon(kind: StarKind, c: Offset, r: Float) {
    when (kind) {
        StarKind.STAR -> drawPath(starPath(c.x, c.y, r, r * 0.4f), Color(0xFF8A5A00))
        StarKind.HALO -> {
            drawCircle(Color(0xFF4A5690), radius = r, center = c)
            drawCircle(Color(0xFFE9EDFF), radius = r * 0.85f, center = c + Offset(r * 0.45f, -r * 0.3f))
        }
        StarKind.MOON -> for (k in 0..1) {
            val y = c.y + (k - 0.5f) * r * 0.8f
            val wave = Path().apply { moveTo(c.x - r, y); quadraticTo(c.x - r * 0.5f, y - r * 0.5f, c.x, y); quadraticTo(c.x + r * 0.5f, y + r * 0.5f, c.x + r, y) }
            drawPath(wave, Color(0xFF1F4F8A), style = Stroke(width = r * 0.35f, cap = StrokeCap.Round))
        }
        StarKind.METEOR -> {
            drawLine(Color(0xFF8A3A10), c + Offset(-r * 1.3f, -r * 1.3f), c, strokeWidth = r * 0.5f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF8A3A10), radius = r * 0.6f, center = c)
        }
        StarKind.FLARE -> {
            // A small flame.
            val flame = Path().apply {
                moveTo(c.x, c.y - r * 1.2f)
                quadraticTo(c.x + r * 1.1f, c.y, c.x, c.y + r)
                quadraticTo(c.x - r * 1.1f, c.y, c.x, c.y - r * 1.2f)
                close()
            }
            drawPath(flame, Color(0xFF8A2A10))
            drawCircle(Color(0xFFFFD08A), radius = r * 0.3f, center = c + Offset(0f, r * 0.35f))
        }
        StarKind.COMET -> for (k in 0 until 3) {
            // A six-armed snowflake.
            rotate(k * 60f, pivot = c) { drawLine(Color(0xFF2A6A8A), c + Offset(0f, -r * 1.1f), c + Offset(0f, r * 1.1f), strokeWidth = r * 0.3f, cap = StrokeCap.Round) }
        }
        StarKind.AURORA -> {
            drawCircle(KeyColors.Aurora, radius = r, center = c, style = Stroke(r * 0.35f))
        }
        StarKind.NEBULA -> {
            val drop = Path().apply {
                moveTo(c.x, c.y - r * 1.1f)
                cubicTo(c.x + r * 0.4f, c.y - r * 0.4f, c.x + r * 0.9f, c.y, c.x + r * 0.9f, c.y + r * 0.35f)
                cubicTo(c.x + r * 0.9f, c.y + r * 1.0f, c.x - r * 0.9f, c.y + r * 1.0f, c.x - r * 0.9f, c.y + r * 0.35f)
                cubicTo(c.x - r * 0.9f, c.y, c.x - r * 0.4f, c.y - r * 0.4f, c.x, c.y - r * 1.1f)
                close()
            }
            drawPath(drop, Color(0xFF1E7A52))
        }
    }
}


/** Shown in place of the word while picking an item's tiles. */
@Composable
private fun PickBar(pick: ItemPick, actions: BoardActions, k: Float = 1f) {
    val picked = pick.picked.size
    val single = BattleEngine.pickLimit(pick.item) == 1
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp * k)
            .background(Palette.Dusk.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .border(1.5.dp, KeyColors.Star.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(22.dp)) { drawItemIcon(pick.item) }
        Spacer(Modifier.width(8.dp))
        Text(
            when (pick.item) {
                Item.BLANK_PAGE -> "Pick a plain tile for Aurora"
                Item.STARSEED -> "Pick a tile to light"
                else -> "Pick up to ${Items.LANTERN_TILES} hazards to cleanse"
            },
            color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 2, modifier = Modifier.weight(1f),
        )
        if (!single) Text(
            if (picked > 0) "Cleanse $picked" else "Cleanse",
            color = if (picked > 0) Palette.Ink else Palette.Mist.copy(alpha = 0.6f),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier
                .padding(start = 6.dp)
                .background(if (picked > 0) KeyColors.Star else Palette.Dusk, RoundedCornerShape(50))
                .clickable(enabled = picked > 0, onClick = actions.onConfirmPick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
        ClearButton(true, actions.onCancelPick)
    }
}


@Composable
fun StarGlyph(color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        drawPath(starPath(center.x, center.y, r, r * 0.36f), color)
    }
}


/** Small original icons for the three items. */
fun DrawScope.drawItemIcon(item: Item) {
    val w = size.width
    val h = size.height
    when (item) {
        Item.DEWDROP -> {
            val drop = Path().apply {
                moveTo(w * 0.5f, h * 0.05f)
                cubicTo(w * 0.62f, h * 0.3f, w * 0.88f, h * 0.48f, w * 0.88f, h * 0.66f)
                cubicTo(w * 0.88f, h * 0.88f, w * 0.7f, h * 0.98f, w * 0.5f, h * 0.98f)
                cubicTo(w * 0.3f, h * 0.98f, w * 0.12f, h * 0.88f, w * 0.12f, h * 0.66f)
                cubicTo(w * 0.12f, h * 0.48f, w * 0.38f, h * 0.3f, w * 0.5f, h * 0.05f)
                close()
            }
            drawPath(drop, Brush.verticalGradient(listOf(Color(0xFFB8F1EA), Palette.Teal)))
            drawCircle(Color.White.copy(alpha = 0.8f), radius = w * 0.08f, center = Offset(w * 0.38f, h * 0.62f))
        }
        Item.EMBER_VIAL -> {
            drawRect(Color(0xFF8FA0C8), topLeft = Offset(w * 0.4f, h * 0.02f), size = Size(w * 0.2f, h * 0.18f))
            val bottle = Path().apply {
                moveTo(w * 0.36f, h * 0.2f); lineTo(w * 0.64f, h * 0.2f); lineTo(w * 0.64f, h * 0.38f)
                cubicTo(w * 0.95f, h * 0.5f, w * 0.92f, h * 0.98f, w * 0.5f, h * 0.98f)
                cubicTo(w * 0.08f, h * 0.98f, w * 0.05f, h * 0.5f, w * 0.36f, h * 0.38f)
                close()
            }
            drawPath(bottle, Color(0xFFD5DCF2).copy(alpha = 0.35f))
            val c = Offset(w * 0.5f, h * 0.72f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE36E), Color(0xFFFF7A3D)), center = c, radius = w * 0.26f), radius = w * 0.24f, center = c)
        }
        Item.LANTERN_OIL -> {
            drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.6f), Color.Transparent)), radius = w * 0.5f)
            drawLine(Color(0xFF8A6A45), Offset(w * 0.32f, h * 0.18f), Offset(w * 0.68f, h * 0.18f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            drawRoundRect(Color(0xFF8A6A45), topLeft = Offset(w * 0.26f, h * 0.24f), size = Size(w * 0.48f, h * 0.66f), cornerRadius = CornerRadius(w * 0.08f))
            drawRoundRect(Palette.GoldPale, topLeft = Offset(w * 0.34f, h * 0.32f), size = Size(w * 0.32f, h * 0.5f), cornerRadius = CornerRadius(w * 0.06f))
        }
        Item.BLANK_PAGE -> {
            drawRoundRect(Palette.Ivory, topLeft = Offset(w * .24f, h * .12f),
                size = Size(w * .52f, h * .76f), cornerRadius = CornerRadius(w * .06f))
            drawPath(starPath(w * .50f, h * .49f, w * .17f, w * .07f), KeyColors.Aurora)
        }
        Item.STARSEED -> {
            // A seed with a star sprouting from it.
            drawOval(Brush.verticalGradient(listOf(Color(0xFFB07A44), Color(0xFF6E4520))), topLeft = Offset(w * 0.24f, h * 0.5f), size = Size(w * 0.52f, h * 0.44f))
            drawLine(Color(0xFF7CB866), Offset(w * 0.5f, h * 0.52f), Offset(w * 0.5f, h * 0.34f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.6f), Color.Transparent), center = Offset(w * 0.5f, h * 0.24f), radius = w * 0.3f), radius = w * 0.3f, center = Offset(w * 0.5f, h * 0.24f))
            drawPath(starPath(w * 0.5f, h * 0.24f, w * 0.2f, w * 0.08f), Palette.GoldPale)
        }
        Item.CLARITY_SALT -> {
            // A small jar of white crystals.
            drawRoundRect(Color(0xFF9FB0D8), topLeft = Offset(w * 0.3f, h * 0.06f), size = Size(w * 0.4f, h * 0.14f), cornerRadius = CornerRadius(w * 0.04f))
            drawRoundRect(Color(0xFFD5DCF2).copy(alpha = 0.35f), topLeft = Offset(w * 0.2f, h * 0.2f), size = Size(w * 0.6f, h * 0.76f), cornerRadius = CornerRadius(w * 0.14f))
            listOf(0.33f to 0.78f, 0.52f to 0.8f, 0.68f to 0.76f, 0.42f to 0.62f, 0.6f to 0.6f, 0.5f to 0.46f).forEach { (x, y) ->
                drawRect(Color.White, topLeft = Offset(w * x - w * 0.07f, h * y - w * 0.07f), size = Size(w * 0.14f, w * 0.14f))
            }
        }
        Item.QUIET_BELL -> {
            // A small silver handbell with a soft halo.
            drawCircle(Brush.radialGradient(listOf(KeyColors.Guard.copy(alpha = 0.45f), Color.Transparent)), radius = w * 0.5f)
            drawLine(Color(0xFF8A6A45), Offset(w * 0.5f, h * 0.04f), Offset(w * 0.5f, h * 0.22f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
            val bell = Path().apply {
                moveTo(w * 0.5f, h * 0.2f)
                cubicTo(w * 0.72f, h * 0.2f, w * 0.74f, h * 0.5f, w * 0.78f, h * 0.68f)
                lineTo(w * 0.86f, h * 0.8f)
                lineTo(w * 0.14f, h * 0.8f)
                lineTo(w * 0.22f, h * 0.68f)
                cubicTo(w * 0.26f, h * 0.5f, w * 0.28f, h * 0.2f, w * 0.5f, h * 0.2f)
                close()
            }
            drawPath(bell, Brush.verticalGradient(listOf(Color(0xFFF0F2FA), Color(0xFF9AA4C4))))
            drawCircle(Color(0xFF6A7494), radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.86f))
        }
    }
}

