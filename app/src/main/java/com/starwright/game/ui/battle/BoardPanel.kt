package com.starwright.game.ui.battle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.font.FontFamily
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
import com.starwright.game.logic.Item
import com.starwright.game.logic.Themes
import com.starwright.game.logic.WordTheme
import com.starwright.game.logic.Items
import com.starwright.game.logic.Letters
import com.starwright.game.logic.Phase
import com.starwright.game.logic.Reach
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Tile
import com.starwright.game.logic.WordPreview
import com.starwright.game.ui.ItemPick
import com.starwright.game.ui.Stage
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.battle.fx.StrikeTiming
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.RadialGradientShader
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
 * Tall areas stack everything; short, wide areas (tabletop half, landscape phone) put the controls beside the grid.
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
    // The squares where the word's celestial tiles would land, marked before the cast.
    val forging = if (preview.valid) {
        val columns = state.board.columns
        Board.forgeSquares(state.selection, preview.forges).mapKeys { (p, _) ->
            val col = p % columns
            col + columns * state.selection.count { it < p && it % columns == col }
        }
    } else emptyMap()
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
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                WordBar(state, preview, free, anchors, actions, stage.pick, k)
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp * k)) {
                    TileGrid(state, stage, canAct, anchors, actions, Modifier.weight(1f).fillMaxHeight(), forging)
                    // The grid is square and limited by height, so the controls take whatever width it leaves.
                    val rows = state.board.rows; val cols = state.board.columns
                    val gridH = panelHeight - 58.dp * k - 11.dp - gap
                    val tileGap = if (minOf(panelWidth, gridH) > 520.dp) 14.dp else if (cols >= 5) 8.dp else 10.dp
                    val tile = minOf((gridH - tileGap * (rows - 1)) / rows, 150.dp)
                    val gridW = tile * cols + tileGap * (cols - 1)
                    Column(
                        Modifier.width((panelWidth - gridW - 12.dp * k).coerceIn(240.dp, 520.dp)).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(gap * 1.25f, Alignment.CenterVertically),
                    ) {
                        ItemChips(state, canAct, actions.onItem, picking = picking, pickedItem = stage.pick?.item, k = k)
                        CastButton(state, preview, stage.shuffled != null, free, actions, Modifier.fillMaxWidth(), picking, k)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                            SideButton(if (stage.shuffled != null) "Shuffle again" else "Shuffle", free, { InfoText.shuffle() }, actions.onShuffle, Modifier.weight(1f), k)
                            SideButton("New letters", free, { InfoText.newLetters(state.enemy.name) }, actions.onNewLetters, Modifier.weight(1f), k)
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                WordBar(state, preview, free, anchors, actions, stage.pick, k)
                TileGrid(state, stage, canAct, anchors, actions, Modifier.fillMaxWidth().weight(1f), forging)
                ItemChips(state, canAct, actions.onItem, picking = picking, pickedItem = stage.pick?.item, k = k)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp * k), verticalAlignment = Alignment.CenterVertically) {
                    SideButton(if (stage.shuffled != null) "Shuffle again" else "Shuffle", free, { InfoText.shuffle() }, actions.onShuffle, Modifier.width(92.dp * k), k)
                    CastButton(state, preview, stage.shuffled != null, free, actions, Modifier.weight(1f), picking, k)
                    SideButton("New letters", free, { InfoText.newLetters(state.enemy.name) }, actions.onNewLetters, Modifier.width(92.dp * k), k)
                }
            }
        }
    }
}

/**
 * How much bigger than phone size the board's controls are drawn: 1 on phones, up to 1.45 on tablets and unfolded
 * foldables, picked from the room the panel has (by height beside the grid, by both ways when stacked under it).
 */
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
    StarKind.NEBULA -> Color(0xFF8BE9A8)
}

/** The glyph engraved in each celestial tile (16-unit box). */
internal fun starGlyph(kind: StarKind): Pair<String, Boolean> = when (kind) {
    StarKind.STAR -> "M8 4.6a3.4 3.4 0 1 0 0.01 0Z M8 0.8v2 M8 13.2v2 M0.8 8h2 M13.2 8h2 M2.9 2.9l1.4 1.4 M11.7 11.7l1.4 1.4 M13.1 2.9l-1.4 1.4 M4.3 11.7l-1.4 1.4" to true
    StarKind.HALO -> "M10.8 1.6A6.6 6.6 0 1 0 14.6 12.4A5.4 5.4 0 0 1 10.8 1.6Z" to true
    StarKind.MOON -> "M1 6.5Q4 2.5 7 6.5T13 6.5 M1 11.5Q4 7.5 7 11.5T13 11.5" to false
    StarKind.METEOR -> "M11 2.4a2.6 2.6 0 1 0 0.01 0Z M9.2 6.8L2 14 M10.6 8.2L5 13.8 M7.8 5.4L2.2 11" to true
    StarKind.FLARE -> "M8 1.2C9 4.2 12.4 5.6 12.4 9.6A4.4 4.4 0 0 1 3.6 9.6C3.6 7.4 4.8 6.2 5.8 5.2C5.8 6.8 6.6 7.8 7.4 7.8C7.4 5.8 6.8 3.8 8 1.2Z" to true
    StarKind.COMET -> "M8 1v14 M2 4.5l12 7 M14 4.5l-12 7 M6.4 2.2L8 3.6L9.6 2.2 M6.4 13.8L8 12.4L9.6 13.8" to false
    StarKind.NEBULA -> "M8 1.4C10.6 5 13 7.6 13 10.2A5 5 0 0 1 3 10.2C3 7.6 5.4 5 8 1.4Z" to true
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
                        tile = tile,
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
                        price = if (tile.hazard == Hazard.LURING) (tile.hazardTurns downTo 1).map { BattleEngine.lureCost(state, it) } else emptyList(),
                        mark = when (pos) {
                            in reach.goingOut -> ReachMark.GOING_OUT
                            in reach.hollowing -> ReachMark.HOLLOWING
                            in reach.thawing -> ReachMark.THAWING
                            else -> null
                        },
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
                drawPath(
                    path, Palette.Gold.copy(alpha = 0.85f),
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
    mark: ReachMark? = null,
    sketch: Boolean = false,
    forging: StarKind? = null,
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
            .onGloballyPositioned { anchors.tiles[tile.id] = it.boundsInRoot().center },
    ) {
        LetterTile(tile, width, height, selectedOrder, fresh, enabled, pick, price, mark, sketch, forging) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onClick()
        }
    }
}

/** The ivory of a plate, lit from the upper left. */
private val IVORY = object : ShaderBrush() {
    override fun createShader(size: Size) = RadialGradientShader(
        Offset(size.width * 0.3f, size.height * 0.22f), size.maxDimension * 0.95f,
        listOf(Palette.IvoryLight, Palette.Ivory, Palette.IvoryDeep), listOf(0f, 0.58f, 1f),
    )
}

/** A hollowed plate: a dark pit ringed in brass. */
private val HOLLOW = object : ShaderBrush() {
    override fun createShader(size: Size) = RadialGradientShader(
        Offset(size.width * 0.5f, size.height * 0.55f), size.maxDimension * 0.62f,
        listOf(Color(0xFF0B1026), Color(0xFF0B1026), Color(0xFF3A3F5C), Color(0xFFC9B98F), Palette.Ivory), listOf(0f, 0.3f, 0.62f, 0.64f, 0.8f),
    )
}

/** How a tile looks while Lantern Oil waits for its picks. */
enum class PickMark { NONE, CHOICE, PICKED, DIMMED }

/**
 * One letter plate: an ivory face in a brass rim with pips for the letter's worth, an
 * engraved glyph on celestial tiles, and a plate of its own for each hazard.
 */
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
    mark: ReachMark? = null,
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
    val power = Letters.power(tile.letter)
    val star = tile.star
    val glowT = if (tile.shining != null) {
        val t by rememberInfiniteTransition(label = "lit").animateFloat(0f, 1f, infiniteRepeatable(tween(if (fresh) 600 else 1600, easing = LinearEasing), RepeatMode.Reverse), label = "glow")
        t
    } else 0f
    val choiceGlow = if (pick == PickMark.CHOICE) {
        val g by rememberInfiniteTransition(label = "pick").animateFloat(0.35f, 1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "pg")
        g
    } else 1f

    // Face, ink, rim and the shadow under the plate.
    data class Look(val face: Brush, val ink: Color, val ring: Color, val ringW: Dp, val under: Color, val glow: Color?)
    val ivory = IVORY
    val look = when {
        tile.hazard == Hazard.ROOTED -> Look(Brush.linearGradient(listOf(Color(0xFF5C6B4A), Color(0xFF3D4A35))), Color(0xFFDDE8C8), Color(0xFF4FA36B), 2.dp, Color(0xFF2B3A25), null)
        tile.hazard == Hazard.HOLLOWED -> Look(HOLLOW, Color(0x8CB9BEDF), rim(1), 2.dp, rimDark(1), null)
        tile.hazard == Hazard.SHADOWED -> Look(Brush.linearGradient(listOf(Color(0xFF5A5286), Color(0xFF2A2648))), Color(0xFFD9D2FF), Color(0xFF8A7AC8), 2.dp, Color(0xFF1B1834), null)
        tile.hazard == Hazard.FROZEN -> Look(Brush.linearGradient(listOf(Color(0xFFE6F6FF), Color(0xFF9CC9E4))), Color(0xFF3A6580), Color(0xFFBFE6FF), 3.dp, Color(0xFF5F93B2), null)
        tile.hazard == Hazard.RIMED -> Look(ivory, Palette.Ink, Color(0xFF8FD0F0), 2.5.dp, Color(0xFF5F93B2), null)
        tile.hazard == Hazard.LURING -> Look(ivory, Color(0xFFA02A5A), LURE, 2.dp, Color(0xFF8A2A52), LURE)
        tile.hazard == Hazard.BLIGHTED -> Look(Brush.linearGradient(listOf(Color(0xFF6E7A4A), Color(0xFF3E4628))), Color(0xFFD8E0B0), Color(0xFFB8D060), 2.dp, Color(0xFF2B3A25), null)
        tile.hazard == Hazard.DRIFTING -> Look(ivory, Palette.Drift, Palette.Drift, 2.dp, rimDark(1), null)
        star != null -> Look(ivory, Palette.Ink, starTint(star), 2.dp, rimDark(1), starTint(star))
        else -> Look(ivory, Palette.Ink, RIMS[1], 2.dp, RIM_DARK[1], null)
    }
    val ring = when {
        pick == PickMark.PICKED -> KeyColors.Star
        pick == PickMark.CHOICE -> KeyColors.Star.copy(alpha = choiceGlow)
        selected -> Palette.Gold
        else -> look.ring
    }
    val ringW = if (selected || pick != PickMark.NONE) 3.dp else look.ringW
    val glow = when {
        selected -> Palette.Gold.copy(alpha = 0.6f)
        look.glow != null && tile.shining != null -> look.glow.copy(alpha = 0.35f + 0.25f * glowT)
        look.glow != null -> look.glow.copy(alpha = 0.47f)
        else -> null
    }

    Box(
        Modifier
            .size(width, height)
            .alpha(if (pick == PickMark.DIMMED) 0.35f else 1f)
            .drawBehind {
                if (sketch) return@drawBehind
                val cr = CornerRadius(corner.toPx())
                // The plate's thickness: a darker band under it, deeper while lifted.
                drawRoundRect(look.under, topLeft = Offset(0f, (if (selected) 7 else 4).dp.toPx()), size = size, cornerRadius = cr)
                glow?.let { g ->
                    val spread = (if (selected) 9 else 6).dp.toPx()
                    drawRoundRect(Brush.radialGradient(listOf(g, Color.Transparent), center = center, radius = size.maxDimension * 0.75f), topLeft = Offset(-spread, -spread), size = Size(size.width + spread * 2, size.height + spread * 2), cornerRadius = CornerRadius(cr.x + spread))
                }
            }
            .background(look.face, shape, alpha = if (sketch) (if (selected) 0.3f else 0.14f) else 1f)
            .then(if (sketch) Modifier.drawBehind {
                val w = (if (selected) 2.5.dp else 1.5.dp).toPx()
                drawRoundRect(ring.copy(alpha = if (selected) 1f else 0.75f), topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), cornerRadius = CornerRadius(corner.toPx()),
                    style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
            } else Modifier.border(BorderStroke(ringW, ring), shape))
            .clip(shape)
            .then(if (recap) Modifier else Modifier.holdForInfo(card = { InfoText.tile(tile, fresh, price) }, onTap = onClick, tapEnabled = enabled, tapLabel = "Use ${Letters.face(tile.letter)}")),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            if (tile.glow) drawCircle(Color(0x88FFB500), w * .43f)
            if (tile.glowBonus > 0) drawCircle(Color(0xFFFFB500), w * .055f, Offset(w * .15f, h * .5f))
            // Specks in the ivory.
            if (tile.hazard == null || tile.hazard == Hazard.THORNED || tile.hazard == Hazard.RIMED || tile.hazard == Hazard.LURING || tile.hazard == Hazard.DRIFTING) {
                drawCircle(Palette.Ink.copy(alpha = 0.22f), radius = 1.2.dp.toPx(), center = Offset(w * 0.78f, h * 0.24f))
                drawCircle(Palette.Ink.copy(alpha = 0.16f), radius = 1.dp.toPx(), center = Offset(w * 0.24f, h * 0.74f))
                drawCircle(Palette.Ink.copy(alpha = 0.12f), radius = 1.dp.toPx(), center = Offset(w * 0.6f, h * 0.82f))
            }
            star?.let { k ->
                if (tile.shining != null) drawCircle(Brush.radialGradient(listOf(starTint(k).copy(alpha = 0.4f), Color.Transparent), center = center, radius = minOf(w, h) * 0.6f), radius = minOf(w, h) * 0.6f)
                val side = minOf(w, h) * 0.64f
                val (d, filled) = starGlyph(k)
                drawGlyph16(d, filled, Palette.Ink.copy(alpha = 0.16f), Offset((w - side) / 2, (h - side) / 2), side)
            }
            drawHazardMarks(tile)
            if (tile.resistant) drawLine(Color(0xFFDA4674), Offset(.68f*w,.05f*h), Offset(.95f*w,.32f*h), .07f*w)
            mark?.let { drawReachMark(it) }
        }
        val fs = with(density) { (minOf(width, height * 1.16f) * if (tile.letter == Letters.QU) 0.32f else 0.4f).toSp() }
        Text(
            text = Letters.face(tile.letter),
            color = if (sketch) Palette.Ivory else look.ink,
            fontFamily = Fonts.heading,
            fontWeight = FontWeight.SemiBold,
            fontSize = fs,
            modifier = Modifier.alpha(if (selected && !sketch) 0.4f else 1f),
        )
        if (tile.hazard != Hazard.HOLLOWED) Text(
            text = "•".repeat(power),
            color = if (tile.hazard == Hazard.ROOTED || tile.hazard == Hazard.SHADOWED) look.ink else Color(0xFF8E7F5A),
            fontSize = with(density) { (minOf(width, height) * 0.13f).toSp() },
            letterSpacing = 1.sp,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = width * 0.09f, bottom = height * 0.04f),
        )
        // Every hazard shows how many of your turns it has left.
        if (tile.hazard != null) HazardBadge(if (tile.hazard == Hazard.SHADOWED) "∞" else tile.hazardTurns.toString(), if (tile.hazard == Hazard.ROOTED) Palette.Vine else Palette.Rose, minOf(width, height), Modifier.align(Alignment.TopStart))
        // A lure shows its price: what using it costs this turn.
        price.firstOrNull()?.let { HazardBadge("−$it HP", Color(0xFFA02A5A), minOf(width, height), Modifier.align(Alignment.BottomStart)) }
        if (forging != null) ForgeMark(forging, minOf(width, height) * 0.36f, Modifier.align(Alignment.TopEnd).padding(minOf(width, height) * 0.05f))
        if (pick == PickMark.PICKED) HazardBadge("✓", KeyColors.Star, minOf(width, height), Modifier.align(Alignment.TopEnd), Palette.Ink)
    }
}

/** How the word being spelled would change a tile it doesn't use. */
enum class ReachMark { GOING_OUT, HOLLOWING, THAWING }

private val LURE = Color(0xFFFF7AA8)

/** A dashed inner outline and a small icon in the top corner: a star about to go out, a tile rime will hollow, a star that will thaw. */
private fun DrawScope.drawReachMark(mark: ReachMark) {
    val w = size.width
    val (color, icon) = when (mark) {
        ReachMark.GOING_OUT -> Color(0xFF7A5CE0) to "M3.5 3.5L12.5 12.5 M12.5 3.5L3.5 12.5"
        ReachMark.HOLLOWING -> Color(0xFF2E8FC0) to "M8 3.2a4.8 4.8 0 1 0 0.01 0Z"
        ReachMark.THAWING -> Color(0xFFE08A20) to "M8 5a3 3 0 1 0 0.01 0Z M8 1v2 M8 13v2 M1 8h2 M13 8h2"
    }
    val o = w * 0.06f
    drawRoundRect(color, Offset(o, o), Size(w - 2 * o, size.height - 2 * o), CornerRadius(w * 0.14f), style = Stroke(width = w * 0.04f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.09f, w * 0.06f))))
    val r = w * 0.15f
    val c = Offset(w - r - w * 0.04f, r + w * 0.04f)
    drawCircle(color, r, c)
    drawGlyph16(icon, false, Color.White, c - Offset(r * 0.65f, r * 0.65f), r * 1.3f, stroke = 2.2f)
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

/** Hazard markings drawn on a plate. */
private fun DrawScope.drawHazardMarks(tile: Tile) {
    val w = size.width; val h = size.height
    when (tile.hazard) {
        Hazard.ROOTED -> {
            scale(w / 76f, h / 76f, pivot = Offset.Zero) {
                drawPath(svgPath("M4 70 C 18 52, 30 66, 38 46 S 58 30, 72 8 M14 72 C 24 60, 40 70, 52 56 S 66 52, 74 40"), Color(0xFF8BE9A8).copy(alpha = 0.85f), style = Stroke(width = 3f, cap = StrokeCap.Round))
                drawCircle(Color(0xFF8BE9A8), radius = 3f, center = Offset(38f, 46f))
                drawCircle(Color(0xFF8BE9A8), radius = 3f, center = Offset(52f, 56f))
            }
        }
        Hazard.THORNED -> {
            val rim = Color(0xFF931536)
            val o = w * .065f
            drawRoundRect(rim, Offset(o, o), Size(w - 2*o, h - 2*o), CornerRadius(w*.12f), style = Stroke(w*.055f))
            for (side in listOf(-1, 1)) for (k in 1..3) {
                val x = w/2 + side * (w/2 - o)
                val y = h * (.05f + k*.22f)
                val thorn = Path().apply {
                    moveTo(x, y-h*.075f)
                    lineTo(x-side*w*.135f, y+h*.038f)
                    lineTo(x, y+h*.075f)
                    close()
                }
                drawPath(thorn, Color(0xFFFF4764))
                drawPath(thorn, rim, style = Stroke(w*.018f))
            }
        }
        Hazard.DRIFTING -> for (k in 0..1) {
            val y = h * (0.16f + k * 0.08f)
            val wave = Path().apply { moveTo(w * 0.1f, y); quadraticTo(w * 0.18f, y - h * 0.05f, w * 0.26f, y); quadraticTo(w * 0.34f, y + h * 0.05f, w * 0.42f, y) }
            drawPath(wave, Palette.Drift, style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))
        }
        // Darkness seeping off the plate toward its neighbors.
        Hazard.SHADOWED -> listOf(Offset(w / 2, 0f), Offset(w / 2, h), Offset(0f, h / 2), Offset(w, h / 2)).forEach { at ->
            drawCircle(Brush.radialGradient(listOf(Color(0xFF0B0820).copy(alpha = 0.75f), Color.Transparent), center = at, radius = w * 0.3f), radius = w * 0.3f, center = at)
        }
        // A will-o'-the-wisp over the letter.
        Hazard.LURING -> drawGlyph16("M8 1.2C9 4.2 12.4 5.6 12.4 9.6A4.4 4.4 0 0 1 3.6 9.6C3.6 7.4 4.8 6.2 5.8 5.2C5.8 6.8 6.6 7.8 7.4 7.8C7.4 5.8 6.8 3.8 8 1.2Z", true, LURE, Offset(w * 0.7f, h * 0.06f), w * 0.24f)
        // Ice shards growing in from the corners.
        Hazard.RIMED -> scale(w / 76f, h / 76f, pivot = Offset.Zero) {
            val ice = svgPath("M0 0H30L20 7L14 20L7 15L0 32Z M76 0V26L69 17L58 12L50 0Z M76 76H44L56 69L61 56L69 60L76 46Z M0 76V50L8 58L18 64L26 76Z")
            drawPath(ice, Color(0xFF9FDBF5).copy(alpha = 0.75f)); drawPath(ice, Color(0xFF4E9CC4), style = Stroke(width = 1.2f))
        }
        // Cracked ice over the whole plate.
        Hazard.FROZEN -> scale(w / 76f, h / 76f, pivot = Offset.Zero) {
            drawPath(svgPath("M10 18L24 26L20 44L34 56 M24 26L42 18L60 24 M66 34L54 46L60 64 M54 46L40 42"), Color.White.copy(alpha = 0.9f), style = Stroke(width = 2f, cap = StrokeCap.Round))
        }
        Hazard.BLIGHTED -> listOf(0.22f to 0.7f, 0.74f to 0.28f, 0.7f to 0.76f, 0.3f to 0.3f).forEachIndexed { k, (x, y) ->
            drawCircle(Color(0xFFC8E070).copy(alpha = 0.55f), radius = w * (0.05f + 0.02f * (k % 2)), center = Offset(w * x, h * y))
        }
        else -> Unit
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
    val haptics = LocalHapticFeedback.current
    var lastTier by remember { mutableIntStateOf(-1) }
    LaunchedEffect(tier) {
        if (tier > lastTier && tier >= 1) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        lastTier = tier
    }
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
                        val tile = state.board[position]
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
                                    .holdForInfo(card = { InfoText.tile(tile, false) }, onTap = { actions.onWordLetter(i) }, tapLabel = "Remove"),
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
            if (preview.valid) Text("✓", color = Palette.Mint, fontSize = 22.sp)
        }
        chapterTheme?.let { theme ->
            val hit = preview.valid && preview.theme != null
            val pct = preview.parts.boosts.firstOrNull { it.first == theme.label }?.second ?: Themes.REGION_PCT
            ThemeTab(theme, pct, hit, Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = (-11).dp))
        }
        if (preview.valid && preview.parts.muffled) {
            state.traits.deafTo?.let { type ->
                Text(
                    "Deaf to ${type.plural}: ½",
                    color = Palette.Ink, fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Black, maxLines = 1,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = (-9).dp)
                        .background(KeyColors.Guard, RoundedCornerShape(50))
                        .holdForInfo(card = { InfoText.deaf(state.enemy.name, type) })
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** "Sky and shore +50%", on the bar's top edge; it lights up when the word is one of the chapter's bonus words. */
@Composable
private fun ThemeTab(theme: WordTheme, pct: Int, hit: Boolean, modifier: Modifier) {
    val pop = remember(hit) { Animatable(if (hit) 0.6f else 1f) }
    LaunchedEffect(hit) { pop.animateTo(1f, spring(dampingRatio = 0.45f)) }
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
private fun ItemChips(state: BattleState, canAct: Boolean, onItem: (Item) -> Unit, picking: Boolean = false, pickedItem: Item? = null, k: Float = 1f) {
    val shown = state.belt.take(3)
    if (shown.isEmpty() && state.familiar == null) return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Every chip says the same amount: full names if they all fit, else first words, else just the counts.
        val cells = shown.size + (if (state.familiar != null) 1 else 0)
        val gap = 6.dp * k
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
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically,
        ) {
            shown.forEach { item -> ItemChip(item, state, canAct, onItem, picking, pickedItem, Modifier.weight(1f), k, level) }
            state.familiar?.let { f -> FamiliarPill(f, state.familiarCharge, Modifier.weight(1f), k) }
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
            .padding(horizontal = 8.dp * k),
        contentAlignment = Alignment.Center,
    ) {
        val icon = 18.dp * k
        val style = androidx.compose.ui.text.TextStyle(fontSize = 12.5.sp * minOf(k, 1.12f), fontWeight = FontWeight.ExtraBold)
        val name = if (pickingThis) "Picking" else if (active) "Ready" else item.label
        val label = when (level) {
            0 -> "$name ×$count"
            1 -> "${name.substringBefore(' ')} ×$count"
            else -> "×$count"
        }.let { fitText(listOf(it, "×$count"), maxWidth - icon - 5.dp, style) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(icon).alpha(if (count > 0) 1f else 0.35f)) { drawItemIcon(item) }
            Spacer(Modifier.width(5.dp))
            Text(label, style = style, color = if (usable || active) Palette.GoldPale else Palette.Mist.copy(alpha = 0.55f), maxLines = 1, softWrap = false)
        }
    }
}

/** "Wick · 1 of 4": a ring fills each turn, and the familiar acts when it's full. */
@Composable
private fun FamiliarPill(charm: com.starwright.game.logic.Charm, charge: Int, modifier: Modifier, k: Float) {
    val turns = com.starwright.game.logic.Charms.FAMILIAR_TURNS
    BoxWithConstraints(
        modifier.height(42.dp * k)
            .background(Palette.NightHigh, RoundedCornerShape(50))
            .border(1.dp, Palette.Teal.copy(alpha = 0.7f), RoundedCornerShape(50))
            .holdForInfo(card = { InfoText.familiar(charm, charge) })
            .padding(horizontal = 8.dp * k),
        contentAlignment = Alignment.Center,
    ) {
        val ring = 16.dp * k
        val style = androidx.compose.ui.text.TextStyle(fontSize = 12.5.sp * k, fontWeight = FontWeight.ExtraBold)
        val now = charge.coerceAtMost(turns)
        val label = fitText(listOf("${charm.label} · $now of $turns", "${charm.label} $now/$turns", "$now/$turns"), maxWidth - ring - 6.dp, style)
        Row(verticalAlignment = Alignment.CenterVertically) {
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
    val enabled = canAct && preview.valid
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
    Box(
        modifier
            .height(54.dp * k)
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
        Text(label, color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 19.sp * k, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 12.dp))
    }
}

/** Shuffle and New letters: quiet outlined buttons either side of Cast. */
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
            if (pick.item == Item.STARSEED) "Pick a tile to light" else "Pick up to ${Items.LANTERN_TILES} hazards to cleanse",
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

