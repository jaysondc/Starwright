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
 * Word bar, letter grid, items and turn buttons. Everything here can be held for an explanation.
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
    /** Shows "tap letters to spell" in the empty word bar; only needed while learning (the first battle). */
    showPrompt: Boolean = false,
) {
    val canAct = state.phase == Phase.PLAYER_TURN && !stage.busy
    // While Lantern Oil waits for its tiles, only the pick, its own button and cancel respond.
    val picking = stage.pick != null
    val free = canAct && !picking
    BoxWithConstraints(
        modifier
            .background(
                Brush.verticalGradient(listOf(Palette.NightHigh.copy(alpha = 0.94f), Palette.Night.copy(alpha = 0.98f))),
                RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        val panelWidth = maxWidth
        val wide = maxWidth > maxHeight * 1.3f
        if (wide) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WordBar(state, preview, free, showPrompt, anchors, actions, stage.pick)
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TileGrid(state, stage, canAct, anchors, actions.onTile, Modifier.weight(1f).fillMaxHeight())
                    Column(
                        Modifier.width(if (panelWidth > 700.dp) 320.dp else 250.dp).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    ) {
                        ItemRow(state, canAct, actions.onItem, compact = true, picking = picking, pickedItem = stage.pick?.item)
                        CastButton(state, preview, free, actions, Modifier.fillMaxWidth(), picking)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShuffleButton(free, actions)
                            NewLettersButton(state, free, actions, Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WordBar(state, preview, free, showPrompt, anchors, actions, stage.pick)
                TileGrid(state, stage, canAct, anchors, actions.onTile, Modifier.fillMaxWidth().weight(1f))
                ItemRow(state, canAct, actions.onItem, picking = picking, pickedItem = stage.pick?.item)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShuffleButton(free, actions)
                    NewLettersButton(state, free, actions, Modifier.weight(1f))
                    CastButton(state, preview, free, actions, Modifier.weight(1.6f), picking)
                }
            }
        }
    }
}

// ---- Letter grid ---------------------------------------------------------------------------

/**
 * Tiles are laid out by identity, so a shuffled tile slides to its new place, a new tile drops in from
 * above, and a tile that was just cast vanishes as its glyph flies off.
 */
@Composable
fun TileGrid(state: BattleState, stage: Stage, enabled: Boolean, anchors: FxAnchors, onTile: (Int) -> Unit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val gap = 6.dp
        val columns = state.board.columns
        val rows = state.board.rows
        val byWidth = (maxWidth - gap * (columns - 1)) / columns
        val byHeight = (maxHeight - gap * (rows - 1)) / rows
        val tileSize = minOf(byWidth, byHeight, 96.dp)
        val gridW = tileSize * columns + gap * (columns - 1)
        val gridH = tileSize * rows + gap * (rows - 1)
        val stepPx = with(density) { (tileSize + gap).toPx() }

        Box(Modifier.size(gridW, gridH)) {
            // Fixed slots: faint wells under the tiles, and anchors for effects that target a position.
            for (pos in 0 until state.board.size) {
                Box(
                    Modifier
                        .offset { IntOffset(((pos % columns) * stepPx).roundToInt(), ((pos / columns) * stepPx).roundToInt()) }
                        .size(tileSize)
                        .background(Color.Black.copy(alpha = 0.18f), RoundedCornerShape(tileSize * 0.18f))
                        .onGloballyPositioned { anchors.slots[pos] = it.boundsInRoot().center },
                )
            }
            val pickState = stage.pick
            val picks = pickState?.picked
            val tethers = tetherColors(state.board)
            state.board.tiles.forEachIndexed { pos, tile ->
                key(tile.id) {
                    val order = state.selection.indexOf(pos)
                    // Picking for Lantern Oil: hazard tiles are the choices, the rest step back.
                    val pick = when {
                        picks == null -> PickMark.NONE
                        pos in picks -> PickMark.PICKED
                        BattleEngine.canPick(state, pickState.item, pos) -> PickMark.CHOICE
                        else -> PickMark.DIMMED
                    }
                    AnimatedTile(
                        tile = tile,
                        target = IntOffset(((pos % columns) * stepPx).roundToInt(), ((pos / columns) * stepPx).roundToInt()),
                        column = pos % columns,
                        dropFrom = stepPx * (rows + 0.5f),
                        size = tileSize,
                        selectedOrder = if (order >= 0) order + 1 else null,
                        fresh = tile.id in state.freshlyLit,
                        launched = tile.id in stage.launched,
                        enabled = enabled && if (pickState != null) (pos in pickState.picked || BattleEngine.canPick(state, pickState.item, pos)) else (tile.selectable || order >= 0),
                        pick = pick,
                        tether = tethers[tile.id],
                        anchors = anchors,
                        onClick = { onTile(pos) },
                    )
                }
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
    size: Dp,
    selectedOrder: Int?,
    fresh: Boolean,
    launched: Boolean,
    enabled: Boolean,
    anchors: FxAnchors,
    onClick: () -> Unit,
    pick: PickMark = PickMark.NONE,
    tether: Color? = null,
) {
    val haptics = LocalHapticFeedback.current
    // New tiles start above the grid and fall into place, staggered by column.
    val offset = remember { Animatable(IntOffset(target.x, target.y - dropFrom.roundToInt()), IntOffset.VectorConverter) }
    LaunchedEffect(target) {
        if (offset.value.y < target.y - 1) delay(column * 35L + (target.y / 8).toLong())
        offset.animateTo(target, spring(dampingRatio = 0.62f, stiffness = 420f))
    }
    val selected = selectedOrder != null
    // Selecting a tile squashes it and springs it back, with a ring of light.
    val pop = remember { Animatable(1f) }
    val ring = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            launch { ring.snapTo(0f); ring.animateTo(1f, tween(380)) }
            pop.snapTo(0.82f)
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
        } else {
            pop.snapTo(0.92f)
            pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
    }
    val lift by animateFloatAsState(if (selected) 1f else 0f, spring(stiffness = Spring.StiffnessMediumLow), label = "lift")
    val gone by animateFloatAsState(if (launched) 1f else 0f, tween(if (launched) 160 else 0), label = "gone")

    Box(
        Modifier
            .offset { offset.value }
            .graphicsLayer {
                val s = pop.value * (1f - 0.5f * gone)
                scaleX = s
                scaleY = s
                translationY = -lift * 6.dp.toPx()
                alpha = 1f - gone
                shadowElevation = lift * 10.dp.toPx()
                shape = RoundedCornerShape(size * 0.18f)
            }
            .onGloballyPositioned { anchors.tiles[tile.id] = it.boundsInRoot().center }
            .drawBehind {
                val q = ring.value
                if (q < 1f) drawRoundRect(
                    Palette.Teal.copy(alpha = 1f - q),
                    topLeft = Offset(-q * 10.dp.toPx(), -q * 10.dp.toPx()),
                    size = Size(this.size.width + q * 20.dp.toPx(), this.size.height + q * 20.dp.toPx()),
                    cornerRadius = CornerRadius(size.toPx() * 0.22f),
                    style = Stroke(width = 3.dp.toPx() * (1 - q) + 1),
                )
            },
    ) {
        LetterTile(tile, size, selectedOrder, fresh, enabled, pick, tether) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onClick()
        }
    }
}

private fun starFace(kind: StarKind): Brush = when (kind) {
    StarKind.LIT -> Brush.verticalGradient(listOf(Color(0xFFFFE9A8), Palette.Gold))
    StarKind.MOON -> Brush.verticalGradient(listOf(Color(0xFFF4F6FF), Color(0xFFB8C4EC)))
    StarKind.TIDE -> Brush.verticalGradient(listOf(Color(0xFFCDEBFF), Color(0xFF6FB4F0)))
    StarKind.COMET -> Brush.verticalGradient(listOf(Color(0xFFFFD8A8), Color(0xFFFF8A4D)))
    StarKind.KINDLED -> Brush.verticalGradient(listOf(Color(0xFFFFC9A0), Color(0xFFE8603A)))
    StarKind.FROST -> Brush.verticalGradient(listOf(Color(0xFFF0FCFF), Color(0xFF9EDDF0)))
    StarKind.DEW -> Brush.verticalGradient(listOf(Color(0xFFE6FFF2), Color(0xFF8FDCB4)))
}

/** A lone tethered tile's color (the Codex sample); on the board each pair gets its own, see [tetherColors]. */
internal fun tetherColor(tile: Tile): Color = TETHER_COLORS[(minOf(tile.id, tile.link).mod(TETHER_COLORS.size.toLong())).toInt()]

/** Each tethered pair on the board gets a different color, so partners are easy to spot. Keyed by tile id. */
internal fun tetherColors(board: Board): Map<Long, Color> =
    board.tiles.filter { it.hazard == Hazard.TETHERED }.map { minOf(it.id, it.link) }.distinct().sorted()
        .withIndex().associate { (i, key) -> key to TETHER_COLORS[i % TETHER_COLORS.size] }
        .let { byPair -> board.tiles.filter { it.hazard == Hazard.TETHERED }.associate { it.id to byPair.getValue(minOf(it.id, it.link)) } }

private val TETHER_COLORS = listOf(Color(0xFF4FC3F7), Color(0xFFFFB74D), Color(0xFFE26AD8), Color(0xFF8BE36A))

private fun starEdge(kind: StarKind): Color = when (kind) {
    StarKind.LIT -> Color(0xFFFFF2C4)
    StarKind.MOON -> Color.White
    StarKind.TIDE -> Color(0xFFDDF0FF)
    StarKind.COMET -> Color(0xFFFFE0B0)
    StarKind.KINDLED -> Color(0xFFFFD0B0)
    StarKind.FROST -> Color(0xFFF4FDFF)
    StarKind.DEW -> Color(0xFFE6FFF2)
}

/** How a tile looks while Lantern Oil waits for its picks. */
enum class PickMark { NONE, CHOICE, PICKED, DIMMED }

@Composable
fun LetterTile(tile: Tile, size: Dp, selectedOrder: Int?, fresh: Boolean, enabled: Boolean, pick: PickMark = PickMark.NONE, tether: Color? = null, onClick: () -> Unit) {
    val tieColor = tether ?: tetherColor(tile)
    val density = LocalDensity.current
    val shape = RoundedCornerShape(size * 0.18f)
    val selected = selectedOrder != null
    val shrouded = tile.hazard == Hazard.SHROUDED && !selected
    val face: Brush = when {
        tile.hazard == Hazard.HOLLOWED -> Brush.verticalGradient(listOf(Palette.Hollow, Color(0xFF262A40)))
        tile.hazard == Hazard.BLIGHTED -> Brush.verticalGradient(listOf(Color(0xFF6E7A4A), Color(0xFF3E4628)))
        shrouded -> Brush.verticalGradient(listOf(Color(0xFF5B5F78), Color(0xFF3B3F58)))
        tile.hazard == Hazard.DRIFTING -> Brush.verticalGradient(listOf(Color(0xFFD8E8FF), Palette.Drift))
        tile.star != null -> starFace(tile.star)
        tile.hazard == Hazard.THORNED -> Brush.verticalGradient(listOf(Color(0xFFF2D9D2), Color(0xFFD9A89A)))
        else -> Brush.verticalGradient(listOf(Palette.TileFace, Color(0xFFCFC8F0)))
    }
    // Star tiles shimmer; freshly forged ones pulse faster so you notice where they landed.
    val glow = if (tile.lit) {
        val t by rememberInfiniteTransition(label = "lit").animateFloat(
            0f, 1f, infiniteRepeatable(tween(if (fresh) 600 else 1600, easing = LinearEasing), RepeatMode.Reverse), label = "glow",
        )
        t
    } else 0f
    val choiceGlow = if (pick == PickMark.CHOICE) {
        val g by rememberInfiniteTransition(label = "pick").animateFloat(0.35f, 1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "pg")
        g
    } else 1f
    val edge = when {
        pick == PickMark.PICKED -> KeyColors.Lit
        pick == PickMark.CHOICE -> KeyColors.Lit.copy(alpha = choiceGlow)
        selected -> Palette.Teal
        tile.hazard == Hazard.TETHERED -> tieColor
        tile.star != null -> starEdge(tile.star).copy(alpha = 0.5f + 0.5f * glow)
        tile.hazard == Hazard.THORNED -> Color(0xFF8A3A2A)
        tile.hazard == Hazard.BLIGHTED -> Color(0xFFB8D060)
        else -> Palette.TileEdge.copy(alpha = 0.6f)
    }
    val letterColor = when (tile.hazard) {
        Hazard.HOLLOWED -> Color(0xFF8B90B0)
        Hazard.BLIGHTED -> Color(0xFFD8E0B0)
        else -> Palette.Ink
    }

    Box(
        Modifier
            .size(size)
            .alpha(if (selected) 0.5f else if (pick == PickMark.DIMMED) 0.35f else 1f)
            .background(face, shape)
            .border(BorderStroke(if (pick == PickMark.PICKED || pick == PickMark.CHOICE || tile.hazard == Hazard.TETHERED) 3.dp else if (selected || tile.lit) (if (fresh) 4.dp else 3.dp) else 1.5.dp, edge), shape)
            .clip(shape)
            .holdForInfo(card = { InfoText.tile(tile, fresh) }, onTap = onClick, tapEnabled = enabled, tapLabel = "Use ${Letters.face(tile.letter)}"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (shrouded) "?" else Letters.face(tile.letter),
            color = if (shrouded) Color(0xFFD6D9EA) else letterColor,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = with(density) { (size * if (tile.letter == Letters.QU && !shrouded) 0.4f else 0.5f).toSp() },
        )
        if (!shrouded) Text(
            text = tile.power.toString(),
            color = letterColor.copy(alpha = 0.7f),
            fontSize = with(density) { (size * 0.17f).toSp() },
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = size * 0.09f, bottom = size * 0.04f),
        )
        Canvas(Modifier.fillMaxSize()) { drawTileMarks(tile, shrouded, tieColor) }
        // Every hazard shows how many of your turns it has left.
        if (tile.hazard != null) Badge(tile.hazardTurns.toString(), if (tile.hazard == Hazard.ROOTED) Palette.Vine else Palette.Rose, Color.White, size, Modifier.align(Alignment.TopStart))
        if (selectedOrder != null) Badge(selectedOrder.toString(), Palette.Teal, Palette.Ink, size, Modifier.align(Alignment.TopEnd))
        if (pick == PickMark.PICKED) Badge("✓", KeyColors.Lit, Palette.Ink, size, Modifier.align(Alignment.TopEnd))
    }
}

/** Hazard and star markings drawn on a tile face. */
private fun DrawScope.drawTileMarks(tile: Tile, shrouded: Boolean, tieColor: Color) {
    val w = size.width
    when (tile.hazard) {
        Hazard.HOLLOWED -> {
            val crack = Path().apply { moveTo(w * 0.15f, w * 0.2f); lineTo(w * 0.38f, w * 0.42f); lineTo(w * 0.3f, w * 0.58f); lineTo(w * 0.55f, w * 0.85f) }
            drawPath(crack, Color(0xFF14172A), style = Stroke(width = w * 0.03f, cap = StrokeCap.Round))
        }
        Hazard.ROOTED -> for (k in 0..1) {
            val vine = Path().apply {
                moveTo(0f, w * (0.25f + k * 0.45f))
                cubicTo(w * 0.3f, w * (0.05f + k * 0.45f), w * 0.6f, w * (0.5f + k * 0.4f), w, w * (0.3f + k * 0.45f))
            }
            drawPath(vine, Palette.Vine, style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
        }
        Hazard.DRIFTING -> for (k in 0..1) {
            val y = w * (0.14f + k * 0.08f)
            val wave = Path().apply { moveTo(w * 0.08f, y); quadraticTo(w * 0.16f, y - w * 0.05f, w * 0.24f, y); quadraticTo(w * 0.32f, y + w * 0.05f, w * 0.4f, y) }
            drawPath(wave, Color(0xFF2A5DAA), style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))
        }
        Hazard.SHROUDED -> if (shrouded) for (k in 0..2) {
            drawCircle(Color.White.copy(alpha = 0.08f), radius = w * (0.22f + k * 0.06f), center = Offset(w * (0.3f + k * 0.2f), w * (0.75f - k * 0.1f)))
        }
        Hazard.THORNED -> for (k in 0 until 6) {
            val x = w * (0.12f + k * 0.15f)
            val spike = Path().apply { moveTo(x - w * 0.05f, 0f); lineTo(x, w * 0.12f); lineTo(x + w * 0.05f, 0f); close() }
            drawPath(spike, Color(0xFF8A3A2A))
            val bottom = Path().apply { moveTo(x - w * 0.05f, w); lineTo(x, w * 0.88f); lineTo(x + w * 0.05f, w); close() }
            drawPath(bottom, Color(0xFF8A3A2A))
        }
        Hazard.BLIGHTED -> listOf(0.22f to 0.7f, 0.74f to 0.28f, 0.7f to 0.76f, 0.3f to 0.3f).forEachIndexed { k, (x, y) ->
            drawCircle(Color(0xFFC8E070).copy(alpha = 0.55f), radius = w * (0.06f + 0.02f * (k % 2)), center = Offset(w * x, w * y))
        }
        Hazard.TETHERED -> {
            // Two linked rings in the pair's color, low on the tile.
            val c = tieColor
            drawCircle(c, radius = w * 0.08f, center = Offset(w * 0.17f, w * 0.83f), style = Stroke(width = w * 0.035f))
            drawCircle(c, radius = w * 0.08f, center = Offset(w * 0.29f, w * 0.83f), style = Stroke(width = w * 0.035f))
        }
        null -> Unit
    }
    if (tile.hazard == null || tile.hazard == Hazard.THORNED || tile.hazard == Hazard.TETHERED) tile.star?.let { drawStarIcon(it, Offset(w * 0.2f, w * 0.2f), w * 0.11f) }
}

/** The small corner icon for each star tile kind. */
fun DrawScope.drawStarIcon(kind: StarKind, c: Offset, r: Float) {
    when (kind) {
        StarKind.LIT -> drawPath(starPath(c.x, c.y, r, r * 0.4f), Color(0xFF8A5A00))
        StarKind.MOON -> {
            drawCircle(Color(0xFF4A5690), radius = r, center = c)
            drawCircle(Color(0xFFE9EDFF), radius = r * 0.85f, center = c + Offset(r * 0.45f, -r * 0.3f))
        }
        StarKind.TIDE -> for (k in 0..1) {
            val y = c.y + (k - 0.5f) * r * 0.8f
            val wave = Path().apply { moveTo(c.x - r, y); quadraticTo(c.x - r * 0.5f, y - r * 0.5f, c.x, y); quadraticTo(c.x + r * 0.5f, y + r * 0.5f, c.x + r, y) }
            drawPath(wave, Color(0xFF1F4F8A), style = Stroke(width = r * 0.35f, cap = StrokeCap.Round))
        }
        StarKind.COMET -> {
            drawLine(Color(0xFF8A3A10), c + Offset(-r * 1.3f, -r * 1.3f), c, strokeWidth = r * 0.5f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF8A3A10), radius = r * 0.6f, center = c)
        }
        StarKind.KINDLED -> {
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
        StarKind.FROST -> for (k in 0 until 3) {
            // A six-armed snowflake.
            rotate(k * 60f, pivot = c) { drawLine(Color(0xFF2A6A8A), c + Offset(0f, -r * 1.1f), c + Offset(0f, r * 1.1f), strokeWidth = r * 0.3f, cap = StrokeCap.Round) }
        }
        StarKind.DEW -> {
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

@Composable
private fun Badge(text: String, background: Color, color: Color, tileSize: Dp, modifier: Modifier) {
    val density = LocalDensity.current
    Text(
        text = text,
        color = color,
        fontSize = with(density) { (tileSize * 0.18f).toSp() },
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .padding(tileSize * 0.05f)
            .background(background, RoundedCornerShape(50))
            .padding(horizontal = tileSize * 0.06f),
    )
}

// ---- Word bar ------------------------------------------------------------------------------

internal fun tierColor(tier: Int): Color = when (tier) {
    0 -> Color(0xFFD9C9A8)
    1 -> Palette.Gold
    2 -> Color(0xFFFFB347)
    3 -> Color(0xFFFF8A5C)
    4 -> Color(0xFFFF7AE0)
    else -> Color(0xFFB0F0FF)
}

@Composable
private fun WordBar(state: BattleState, preview: WordPreview, canAct: Boolean, showPrompt: Boolean, anchors: FxAnchors, actions: BoardActions, pick: ItemPick? = null) {
    if (pick != null) { PickBar(pick, actions); return }
    // A real word lights the bar in its damage tier's color, brighter and quicker the stronger it is.
    val tier = if (preview.valid) preview.tier else -1
    val haptics = LocalHapticFeedback.current
    var lastTier by remember { mutableIntStateOf(-1) }
    LaunchedEffect(tier) {
        if (tier > lastTier && tier >= 1) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        lastTier = tier
    }
    val glowColor = if (preview.lethal) Color.White else tierColor(tier.coerceAtLeast(0))
    val beat = if (tier >= 1) {
        val b by rememberInfiniteTransition(label = "bar").animateFloat(0f, 1f, infiniteRepeatable(tween(maxOf(280, 900 - tier * 120)), RepeatMode.Reverse), label = "bb")
        b
    } else 0f
    // The bonus-word tab sits on the bar's top edge, so it never takes room from the letters.
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .drawBehind {
                    if (tier >= 1) {
                        val spread = (2 + tier).dp.toPx() * (0.6f + 0.4f * beat)
                        drawRoundRect(
                            glowColor.copy(alpha = (0.12f + 0.07f * tier) * (0.6f + 0.4f * beat)),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2, size.height + spread * 2),
                            cornerRadius = CornerRadius(14.dp.toPx() + spread),
                        )
                    }
                }
                .background(Palette.Dusk.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .then(if (tier >= 1) Modifier.border(1.5.dp, glowColor.copy(alpha = 0.35f + 0.1f * tier * beat), RoundedCornerShape(14.dp)) else Modifier)
                .padding(start = 8.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Letters shrink to fit long words; past the smallest size the bar scrolls to keep the newest letter in view.
            BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                val count = state.selection.size
                val gap = when {
                    count > 10 -> 2.dp
                    count > 8 -> 3.dp
                    else -> 4.dp
                }
                val letterBox = if (count == 0) WORD_LETTER_MAX else ((maxWidth - gap * (count - 1)) / count).coerceIn(WORD_LETTER_MIN, WORD_LETTER_MAX)
                val scroll = rememberScrollState()
                LaunchedEffect(count, scroll.maxValue) { scroll.animateScrollTo(scroll.maxValue) }
                Row(
                    Modifier.horizontalScroll(scroll),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (count == 0 && showPrompt && canAct) {
                        Text(
                            text = "Tap letters to spell. Hold anything for info.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    state.selection.forEachIndexed { i, position ->
                        val tile = state.board[position]
                        key(tile.id) {
                            // Each letter pops into the bar with a little overshoot.
                            val pop = remember { Animatable(0.2f) }
                            LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium)) }
                            Box(
                                Modifier
                                    .size(letterBox)
                                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = (1f - pop.value) * 25f }
                                    .background(tile.star?.let { starFace(it) } ?: Brush.verticalGradient(listOf(Palette.TileFace, Palette.TileFace)), RoundedCornerShape(letterBox * 0.2f))
                                    .onGloballyPositioned { anchors.wordLetters[i] = it.boundsInRoot().center }
                                    .holdForInfo(card = { InfoText.tile(tile, false) }, onTap = { actions.onWordLetter(i) }, tapLabel = "Remove"),
                                contentAlignment = Alignment.Center,
                            ) {
                                val density = LocalDensity.current
                                Text(
                                    Letters.face(tile.letter),
                                    color = Palette.Ink,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = with(density) { (letterBox * if (tile.letter == Letters.QU) 0.42f else 0.52f).toSp() },
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            when {
                preview.word.length < 3 -> Unit
                preview.valid -> DamageBadge(preview)
                preview.tetherBroken && preview.info.valid -> Text("needs its partner", color = Palette.Rose, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                else -> Text("not a word", color = Palette.Rose, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
            if (state.selection.isNotEmpty()) ClearButton(canAct, actions.onClear)
        }
        if (preview.valid && preview.theme != null) {
            val pct = preview.parts.boosts.firstOrNull { it.first == preview.theme.label }?.second ?: Themes.REGION_PCT
            ThemeTab(preview.theme, pct, Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = (-9).dp))
        }
        // The enemy is deaf to this word's only type: say so where the damage is.
        if (preview.valid && preview.parts.muffled) {
            state.traits.deafTo?.let { type ->
                Text(
                    "Deaf to ${type.plural}: ½",
                    color = Palette.Ink, fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Black, maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-12).dp, y = (-9).dp)
                        .background(KeyColors.Guard, RoundedCornerShape(50))
                        .holdForInfo(card = { InfoText.deaf(state.enemy.name, type) })
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** "Sky and shore +50%": the word being spelled is one of the chapter's bonus words. */
@Composable
private fun ThemeTab(theme: WordTheme, pct: Int, modifier: Modifier) {
    val pop = remember(theme) { Animatable(0.5f) }
    LaunchedEffect(theme) { pop.animateTo(1f, spring(dampingRatio = 0.45f)) }
    Text(
        "✦ ${theme.label} +$pct%",
        color = Palette.Ink,
        fontSize = 10.sp,
        lineHeight = 10.sp,
        fontWeight = FontWeight.Black,
        maxLines = 1,
        modifier = modifier
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            .background(KeyColors.Theme, RoundedCornerShape(50))
            .holdForInfo(card = { InfoText.theme(theme, pct) })
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** Shown in place of the word while picking an item's tiles. */
@Composable
private fun PickBar(pick: ItemPick, actions: BoardActions) {
    val picked = pick.picked.size
    val single = BattleEngine.pickLimit(pick.item) == 1
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(Palette.Dusk.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .border(1.5.dp, KeyColors.Lit.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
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
                .background(if (picked > 0) KeyColors.Lit else Palette.Dusk, RoundedCornerShape(50))
                .clickable(enabled = picked > 0, onClick = actions.onConfirmPick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
        ClearButton(true, actions.onCancelPick)
    }
}

private val WORD_LETTER_MAX = 36.dp
private val WORD_LETTER_MIN = 20.dp

/** Counts up to the word's damage, warming in color as it grows; bumps whenever the number changes. */
@Composable
private fun DamageBadge(preview: WordPreview) {
    val total = preview.totalDamage
    val shown by animateIntAsState(total, tween(260), label = "dmg")
    val bump = remember { Animatable(1f) }
    LaunchedEffect(total) { bump.snapTo(1.25f); bump.animateTo(1f, spring(dampingRatio = 0.35f)) }
    val tier = preview.tier
    val color = tierColor(tier)
    // Stronger words pulse harder and faster, and name their call-out.
    val pulse = if (tier >= 2) {
        val p by rememberInfiniteTransition(label = "badge").animateFloat(0f, 1f, infiniteRepeatable(tween(maxOf(260, 820 - tier * 110)), RepeatMode.Reverse), label = "bp")
        p
    } else 0f
    Column(
        Modifier
            .graphicsLayer { val s = bump.value * (1f + 0.025f * tier * pulse); scaleX = s; scaleY = s }
            .drawBehind {
                if (tier >= 2) drawRoundRect(
                    color.copy(alpha = 0.45f * pulse),
                    topLeft = Offset(-5.dp.toPx(), -5.dp.toPx()),
                    size = Size(size.width + 10.dp.toPx(), size.height + 10.dp.toPx()),
                    cornerRadius = CornerRadius(size.height),
                )
            }
            .background(color, RoundedCornerShape(50))
            .then(if (preview.lethal) Modifier.border(2.dp, Color.White, RoundedCornerShape(50)) else Modifier)
            .holdForInfo(card = { InfoText.damage(preview) })
            .padding(horizontal = 10.dp, vertical = if (tier >= 2) 3.dp else 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StarGlyph(Palette.Ink, 14.dp)
            Spacer(Modifier.width(4.dp))
            Text(shown.toString(), color = Palette.Ink, fontWeight = FontWeight.Black, fontSize = 18.sp, lineHeight = 18.sp)
            if (preview.parts.boosts.isNotEmpty() || preview.parts.flats.isNotEmpty() || preview.echoes.isNotEmpty()) {
                Text(" ✦", color = Palette.Ink, fontSize = 12.sp)
            }
        }
        if (tier >= 2) StrikeTiming.callout(tier)?.let {
            Text(it.trimEnd('!').uppercase(), color = Palette.Ink, fontSize = 8.sp, lineHeight = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
        }
    }
}

/** Puts the whole word back. A drawn cross, so it sits exactly in the middle of its circle. */
@Composable
private fun ClearButton(enabled: Boolean, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .padding(start = 6.dp)
            .size(38.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .background(Palette.NightHigh, RoundedCornerShape(50))
            .border(1.dp, Palette.Mist.copy(alpha = 0.5f), RoundedCornerShape(50))
            .holdForInfo(card = InfoText::clear, onTap = {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }, tapEnabled = enabled, tapLabel = "Clear"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(14.dp)) {
            val w = 2.2.dp.toPx()
            drawLine(Color.White, Offset.Zero, Offset(size.width, size.height), strokeWidth = w, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = w, cap = StrokeCap.Round)
        }
    }
}

/**
 * Rearranges the board. Free, so it wears the teal of free actions, and sits with the other board
 * controls at the bottom where a thumb reaches it. The icon is drawn so it is centered exactly.
 */
@Composable
private fun ShuffleButton(enabled: Boolean, actions: BoardActions) {
    val haptics = LocalHapticFeedback.current
    val swap = remember { Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val shape = RoundedCornerShape(14.dp)
    val tint = if (enabled) Palette.Teal else Palette.Mist.copy(alpha = 0.45f)
    Box(
        Modifier
            .size(width = 58.dp, height = 50.dp)
            .background(if (enabled) Palette.Teal.copy(alpha = 0.12f) else Color.Transparent, shape)
            .border(1.5.dp, if (enabled) Palette.Teal.copy(alpha = 0.85f) else Palette.Dusk, shape)
            .holdForInfo(card = InfoText::shuffle, onTap = {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                scope.launch { swap.snapTo(0f); swap.animateTo(1f, tween(380)) }
                actions.onShuffle()
            }, tapEnabled = enabled, tapLabel = "Shuffle"),
        contentAlignment = Alignment.Center,
    ) {
        // The two arrows flip over each other when tapped.
        Canvas(Modifier.size(26.dp).graphicsLayer { scaleY = kotlin.math.cos(swap.value * 2f * Math.PI.toFloat()) }) {
            drawShuffleIcon(tint)
        }
    }
}

/** Two crossing arrows on a 24-unit grid. */
private fun DrawScope.drawShuffleIcon(color: Color) {
    val u = size.minDimension / 24f
    val stroke = Stroke(width = 2.3f * u, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    val down = Path().apply { moveTo(2.5f * u, 6.5f * u); lineTo(6.5f * u, 6.5f * u); cubicTo(13f * u, 6.5f * u, 12f * u, 17.5f * u, 19f * u, 17.5f * u); lineTo(21f * u, 17.5f * u) }
    val up = Path().apply { moveTo(2.5f * u, 17.5f * u); lineTo(6.5f * u, 17.5f * u); cubicTo(13f * u, 17.5f * u, 12f * u, 6.5f * u, 19f * u, 6.5f * u); lineTo(21f * u, 6.5f * u) }
    drawPath(down, color, style = stroke)
    drawPath(up, color, style = stroke)
    for (y in listOf(6.5f, 17.5f)) {
        val head = Path().apply { moveTo(17.5f * u, (y - 3.5f) * u); lineTo(21.2f * u, y * u); lineTo(17.5f * u, (y + 3.5f) * u) }
        drawPath(head, color, style = stroke)
    }
}

// ---- Items ---------------------------------------------------------------------------------

@Composable
fun StarGlyph(color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        drawPath(starPath(center.x, center.y, r, r * 0.36f), color)
    }
}

@Composable
private fun ItemRow(state: BattleState, canAct: Boolean, onItem: (Item) -> Unit, compact: Boolean = false, picking: Boolean = false, pickedItem: Item? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        // The first three items always show; later ones appear once Wren has some. Crowded rows go compact.
        val shown = Item.entries.filter { it.ordinal < 3 || state.inventory[it] > 0 }
        shown.forEach { item -> ItemButton(item, state, canAct, onItem, compact || shown.size > 3, picking, pickedItem) }
    }
}

@Composable
private fun RowScope.ItemButton(item: Item, state: BattleState, canAct: Boolean, onItem: (Item) -> Unit, compact: Boolean, picking: Boolean = false, pickedItem: Item? = null) {
    val haptics = LocalHapticFeedback.current
    val count = state.inventory[item]
    // While picking, Lantern Oil's own button finishes (or cancels) the pick; the others wait.
    val pickingThis = picking && pickedItem == item
    val usable = canAct && if (picking) pickingThis else BattleEngine.canUse(state, item)
    val active = (item == Item.EMBER_VIAL && state.emberReady) || pickingThis
    val shape = RoundedCornerShape(12.dp)
    val bump = remember { Animatable(1f) }
    LaunchedEffect(count) { bump.snapTo(1.12f); bump.animateTo(1f, spring(dampingRatio = 0.4f)) }
    Row(
        Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .graphicsLayer { scaleX = bump.value; scaleY = bump.value }
            .border(1.dp, if (active) Palette.Gold else if (usable) Palette.Teal else Palette.Dusk, shape)
            .background(Palette.NightHigh.copy(alpha = 0.6f), shape)
            .holdForInfo(card = { InfoText.item(item, count, state) }, onTap = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onItem(item)
            }, tapEnabled = usable, tapLabel = "Use ${item.label}")
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(24.dp).alpha(if (count > 0) 1f else 0.35f)) { drawItemIcon(item) }
        Spacer(Modifier.width(5.dp))
        val countText: @Composable () -> Unit = {
            Text("×$count", fontSize = 12.sp, color = if (count > 0) Palette.Gold else Palette.Mist.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
        }
        // Narrow columns show icon and count only; holding the button names the item.
        if (compact) countText() else Column {
            Text(
                if (pickingThis) "Picking" else if (active) "Ready" else item.label,
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (usable || active) Color.White else Palette.Mist.copy(alpha = 0.55f),
            )
            countText()
        }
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

// ---- Turn buttons --------------------------------------------------------------------------

@Composable
private fun CastButton(state: BattleState, preview: WordPreview, canAct: Boolean, actions: BoardActions, modifier: Modifier, picking: Boolean = false) {
    val haptics = LocalHapticFeedback.current
    val enabled = canAct && preview.valid
    val label = when {
        state.phase == Phase.ENEMY_TURN -> "${state.enemy.name}'s turn…"
        picking -> "Picking tiles…"
        preview.valid && preview.grade != null -> "Overkill: ${preview.word}"
        preview.valid && preview.lethal -> "Finish: ${preview.word}"
        preview.valid -> "Cast ${preview.word}"
        else -> "Cast"
    }
    // A ready word makes the button breathe; stronger words breathe faster and glow in their tier's color.
    val tier = if (preview.valid) preview.tier else 0
    val breathe = if (enabled) {
        val t by rememberInfiniteTransition(label = "cast").animateFloat(0f, 1f, infiniteRepeatable(tween(maxOf(320, 900 - tier * 110)), RepeatMode.Reverse), label = "b")
        t
    } else 0f
    TurnButton(
        label, enabled, primary = true, glow = breathe * (1f + 0.25f * tier),
        glowColor = if (preview.lethal) Color.White else if (tier >= 2) tierColor(tier) else Palette.Gold,
        info = { InfoText.cast(preview, state.enemy.name, state.enemyHp, state.enemy.maxHp) },
        onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); actions.onCast() },
        modifier = modifier,
    )
}

@Composable
private fun NewLettersButton(state: BattleState, canAct: Boolean, actions: BoardActions, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    TurnButton(
        "New letters",
        enabled = canAct,
        primary = false,
        info = { InfoText.newLetters(state.enemy.name) },
        onClick = { haptics.performHapticFeedback(HapticFeedbackType.ContextClick); actions.onNewLetters() },
        modifier = modifier,
    )
}

@Composable
private fun TurnButton(text: String, enabled: Boolean, primary: Boolean, info: () -> InfoCard, onClick: () -> Unit, modifier: Modifier, glow: Float = 0f, glowColor: Color = Palette.Gold) {
    val shape = RoundedCornerShape(14.dp)
    val background = when {
        primary && enabled -> Palette.Gold
        primary -> Palette.Dusk.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val textColor = when {
        primary && enabled -> Palette.Ink
        enabled -> Color.White
        else -> Palette.Mist.copy(alpha = 0.5f)
    }
    Box(
        modifier
            .heightIn(min = 50.dp)
            .graphicsLayer { scaleX = 1f + glow * 0.025f; scaleY = 1f + glow * 0.025f }
            .drawBehind {
                if (glow > 0f) {
                    val spread = 6.dp.toPx() * minOf(1.6f, 0.7f + 0.3f * glow)
                    drawRoundRect(glowColor.copy(alpha = (0.35f * glow).coerceAtMost(0.8f)), topLeft = Offset(-spread, -spread),
                        size = Size(size.width + spread * 2, size.height + spread * 2), cornerRadius = CornerRadius(12.dp.toPx() + spread))
                }
            }
            .background(background, shape)
            .then(if (primary) Modifier else Modifier.border(1.dp, if (enabled) Palette.Mist else Palette.Dusk, shape))
            .holdForInfo(card = info, onTap = onClick, tapEnabled = enabled, tapLabel = text),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
    }
}
