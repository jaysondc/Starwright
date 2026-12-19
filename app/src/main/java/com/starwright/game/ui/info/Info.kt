package com.starwright.game.ui.info

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import com.starwright.game.ui.adaptive.LocalPosture
import com.starwright.game.ui.adaptive.Posture
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.ui.theme.Palette

/**
 * What a hold (or hover) explains: a title and a few short lines in hint [Markup].
 * Keywords the lines mention get a glossary box under the card, except the card's own [subject].
 */
data class InfoCard(val title: String, val lines: List<String>, val subject: Keyword? = null) {
    val glossary: List<Keyword>
        get() = lines.flatMap { Markup.keywords(it) }.distinct().filter { it != subject && it.definition != null }
            // The most specific terms first; Power, the most basic, last.
            .sortedBy { it == Keyword.POWER }.take(MAX_GLOSSARY)

    private companion object { const val MAX_GLOSSARY = 3 }
}

/** How long a press must last to count as a hold. Shorter than the system long-press so hints feel immediate. */
private const val HOLD_MS = 250L

/** Shows one info card at a time. Hold-cards hide on release; sticky cards stay until tapped away. */
@Stable
class InfoController {
    var inspecting by mutableStateOf(false)
    internal var highlighted by mutableStateOf<HintTarget?>(null)
    var card by mutableStateOf<InfoCard?>(null)
        private set
    var showAtBottom by mutableStateOf(false)
        private set
    var sticky by mutableStateOf(false)
        private set

    /** Pointer in window pixels, or null for a button or accessibility action. */
    var anchor by mutableStateOf<Offset?>(null)
        private set

    /** Height of the screen in px, so a card can avoid covering what is being held. */
    var screenHeight by mutableFloatStateOf(0f)

    fun show(card: InfoCard, anchorY: Float, sticky: Boolean = false, anchor: Offset? = null) {
        if (this.card != card) heldScroll = null
        this.card = card
        // Without an anchor, put the card on the half of the screen away from the finger.
        this.showAtBottom = screenHeight > 0f && anchorY < screenHeight / 2
        this.sticky = sticky
        this.anchor = anchor
    }

    // Compose sends moves to the original down target. Resolve other visible hints in this window.
    internal val targets = mutableSetOf<HintTarget>()

    internal fun targetAt(point: Offset): HintTarget? {
        // Prefer a nested icon over its enclosing row.
        var best: HintTarget? = null
        var area = Float.POSITIVE_INFINITY
        for (target in targets) {
            val bounds = target.bounds() ?: continue
            if (point in bounds && bounds.width * bounds.height < area) {
                best = target
                area = bounds.width * bounds.height
            }
        }
        return best
    }

    internal var heldScroll: ScrollState? = null

    // A large accessibility font may leave too little room for the full glossary.
    fun release() {
        val limit = heldScroll?.maxValue ?: 0
        if (limit in 1 until Int.MAX_VALUE) sticky = true else hide()
        heldScroll = null
    }

    fun hide() {
        highlighted = null
        if (!sticky) card = null
    }

    fun dismiss() {
        highlighted = null
        card = null
        sticky = false
    }
}

internal class HintTarget(
    val bounds: () -> androidx.compose.ui.geometry.Rect?,
    val card: () -> InfoCard,
)

val LocalInfo = staticCompositionLocalOf { InfoController() }

/**
 * Hold (or hover with a mouse or stylus) to see [card]; release to hide it.
 * A quick tap runs [onTap] when [tapEnabled]. Screen readers get "explain" as a long-click action.
 */
fun Modifier.holdForInfo(
    card: () -> InfoCard,
    onTap: (() -> Unit)? = null,
    tapEnabled: Boolean = true,
    tapLabel: String? = null,
): Modifier = composed {
    val info = LocalInfo.current
    val haptics = LocalHapticFeedback.current
    var anchorY by remember { mutableFloatStateOf(0f) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentCard by rememberUpdatedState(card)
    val currentTap by rememberUpdatedState(onTap)
    val currentTapEnabled by rememberUpdatedState(tapEnabled)

    val target = remember {
        HintTarget({ coordinates?.takeIf { it.isAttached }?.boundsInWindow() }, { currentCard() })
    }
    DisposableEffect(info, target) {
        info.targets.add(target)
        onDispose { info.targets.remove(target) }
    }

    var pressed by remember { mutableStateOf(false) }
    val tint = animateFloatAsState(if (pressed) .14f else 0f, tween(if (pressed) 80 else 120), label = "press")
    this
        .drawWithContent {
            drawContent()
            if (tint.value > 0f) drawRoundRect(Color.White.copy(alpha = tint.value), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
            if (info.highlighted === target) drawRoundRect(Palette.Gold, style = Stroke(3.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
        }
        .onGloballyPositioned {
            val b = it.boundsInWindow()
            anchorY = b.center.y
            coordinates = it
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var released = false
                pressed = true
                val beforeTimeout = try {
                    withTimeoutOrNull(minOf(HOLD_MS, viewConfiguration.longPressTimeoutMillis)) {
                        released = waitForUpOrCancellation() != null
                        true
                    }
                } finally {
                    pressed = false
                }
                if (beforeTimeout == null) {
                    // Held: explain until the finger lifts.
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    var selected = target
                    var shown = selected.card()
                    fun showAt(position: Offset) {
                        val point = coordinates?.takeIf { it.isAttached }?.localToWindow(position) ?: return
                        // Keep the last card through gaps so the overlay doesn't flicker.
                        val next = info.targetAt(point)
                        if (next != null && next !== selected) {
                            selected = next
                            shown = next.card()
                        }
                        info.highlighted = selected
                        info.show(shown, point.y, anchor = point)
                    }
                    showAt(currentEvent.changes.firstOrNull { it.id == down.id }?.position ?: down.position)
                    try {
                        // Own the gesture through lift, including moves over neighbouring plates.
                        do {
                            val event = awaitPointerEvent()
                            event.changes.firstOrNull { it.id == down.id && it.pressed }?.let { showAt(it.position) }
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        info.release()
                    } finally {
                        info.hide()
                    }
                } else if (released && currentTapEnabled) {
                    currentTap?.invoke()
                }
            }
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val type = event.changes.firstOrNull()?.type
                    if (info.sticky || type != PointerType.Mouse && type != PointerType.Stylus) continue
                    when (event.type) {
                        PointerEventType.Enter, PointerEventType.Move -> {
                            val point = coordinates?.takeIf { it.isAttached }?.localToWindow(event.changes.first().position) ?: continue
                            info.show(currentCard(), point.y, anchor = point)
                        }
                        PointerEventType.Exit -> info.hide()
                    }
                }
            }
        }
        .semantics {
            if (onTap != null && tapEnabled) onClick(label = tapLabel) { currentTap?.invoke(); true }
            onLongClick(label = "Explain") { info.show(currentCard(), anchorY, sticky = true); true }
        }
}

/** Put a held card in the opposite pane. Keep the dismiss scrim across the whole window. */
private fun Modifier.hintPane(anchor: Offset?) = composed {
    val posture = LocalPosture.current
    if (posture == Posture.Flat) return@composed this
    var origin by remember { mutableStateOf(Offset.Zero) }
    onGloballyPositioned { origin = it.positionInWindow() }.layout { child, bounds ->
        val width = bounds.maxWidth
        val height = bounds.maxHeight
        val horizontal = posture is Posture.Tabletop
        val range = when (posture) {
            is Posture.Book -> hintRange(width, posture.hinge.left - origin.x, posture.hinge.right - origin.x,
                anchor?.x?.minus(origin.x))
            is Posture.Tabletop -> hintRange(height, posture.hinge.top - origin.y, posture.hinge.bottom - origin.y,
                anchor?.y?.minus(origin.y))
            Posture.Flat -> 0 to width
        }
        val span = range.second - range.first
        val pane = child.measure(if (horizontal) bounds.copy(minHeight = span, maxHeight = span)
            else bounds.copy(minWidth = span, maxWidth = span))
        layout(width, height) { pane.place(if (horizontal) 0 else range.first, if (horizontal) range.first else 0) }
    }
}

/** Draws the current card. Place it last in a full-screen Box so it floats above everything. */
@Composable
fun InfoOverlay(modifier: Modifier = Modifier) {
    val info = LocalInfo.current
    if (info.sticky || info.inspecting) BackHandler {
        info.inspecting = false
        info.dismiss()
    }
    if (info.inspecting) {
        // A separate input surface prevents an inspection tap or drag from changing the board.
        var origin by remember { mutableStateOf(Offset.Zero) }
        Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }
            .border(3.dp, Palette.Gold)
            .pointerInput(info) {
                detectTapGestures { local ->
                    val point = origin + local
                    info.inspecting = false
                    info.targetAt(point)?.let { info.show(it.card(), point.y, sticky = true) }
                }
            })
        return
    }
    val card = info.card
    val anchor = info.anchor
    if (anchor != null && !info.sticky && card != null) {
        var origin by remember { mutableStateOf<Offset?>(null) }
        val scroll = rememberScrollState()
        androidx.compose.runtime.SideEffect { info.heldScroll = scroll }
        BoxWithConstraints(modifier.fillMaxSize().hintPane(anchor).safeDrawingPadding().padding(12.dp).onGloballyPositioned { origin = it.positionInWindow() }) {
            val wide = maxWidth >= 720.dp
            Layout(
                content = { Box(Modifier.verticalScroll(scroll)) { CardBlock(card, sticky = false, wide = wide) } },
                modifier = Modifier.fillMaxSize(),
            ) { measurables, constraints ->
                val point = anchor - (origin ?: Offset.Zero)
                val space = inspectionSpace(constraints.maxHeight, point.y.toInt(), 48.dp.roundToPx())
                val box = measurables.single().measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = space.available))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    if (origin != null) box.place(inspectionLeft(constraints.maxWidth, point.x.toInt(), box.width), space.top(box.height))
                }
            }
        }
        return
    }
    // Put dismissal on the parent so a tap inside a scrollable card closes it too.
    val scrim = if (info.sticky && card != null) Modifier
        .background(Color.Black.copy(alpha = 0.35f))
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { info.dismiss() }
    else Modifier
    BoxWithConstraints(modifier.fillMaxSize().then(scrim).hintPane(anchor).safeDrawingPadding().padding(12.dp), contentAlignment = if (info.showAtBottom) Alignment.BottomCenter else Alignment.TopCenter) {
        // Wide screens put the glossary beside the card; phones stack it underneath.
        val wide = maxWidth >= 720.dp
        AnimatedVisibility(visible = card != null, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
            val shown = card ?: return@AnimatedVisibility
            Box(Modifier.verticalScroll(rememberScrollState())) { CardBlock(shown, info.sticky, wide) }
        }
    }
}

/** A card with its glossary: beside it on wide screens, stacked underneath on phones. */
@Composable
private fun CardBlock(shown: InfoCard, sticky: Boolean, wide: Boolean) {
    val glossary = shown.glossary
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            MainCard(shown, sticky, Modifier.widthIn(max = 420.dp))
            if (glossary.isNotEmpty()) Column(Modifier.width(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                glossary.forEach { GlossaryBox(it, Modifier.fillMaxWidth()) }
            }
        }
    } else {
        Column(Modifier.widthIn(max = 420.dp).width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MainCard(shown, sticky, Modifier.fillMaxWidth())
            glossary.forEach { GlossaryBox(it, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun MainCard(card: InfoCard, sticky: Boolean, modifier: Modifier) {
    Column(
        modifier
            .background(Palette.NightHigh.copy(alpha = 0.97f), RoundedCornerShape(16.dp))
            .border(1.5.dp, Palette.Gold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(card.title, style = MaterialTheme.typography.titleMedium, color = card.subject?.color ?: Palette.Gold)
        if (sticky && card.title == "How to play") {
            val controller = LocalInfo.current
            androidx.compose.material3.TextButton(onClick = {
                controller.dismiss()
                controller.inspecting = true
            }) { Text("Inspect · Tap a target or Back to cancel") }
        }
        card.lines.forEach { line -> Text(Markup.render(line), fontSize = 15.sp, lineHeight = 20.sp) }
        if (sticky) Text("Tap anywhere to close", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
    }
}

/** One keyword's definition, in the keyword's color: the small box under (or beside) a card. */
@Composable
private fun GlossaryBox(keyword: Keyword, modifier: Modifier) {
    Column(
        modifier
            .background(Palette.Night.copy(alpha = 0.96f), RoundedCornerShape(12.dp))
            .border(1.dp, keyword.color.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(keyword.label, color = keyword.color, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(Markup.render(keyword.definition.orEmpty()), fontSize = 13.sp, lineHeight = 17.sp)
    }
}
