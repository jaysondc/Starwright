package com.starwright.game.ui.info

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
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
    var card by mutableStateOf<InfoCard?>(null)
        private set
    var showAtBottom by mutableStateOf(false)
        private set
    var sticky by mutableStateOf(false)
        private set

    /** What is being held, in window pixels: a held card sits right beside it. Null for cards opened from a button. */
    var anchor by mutableStateOf<Rect?>(null)
        private set

    /** Height of the screen in px, so a card can avoid covering what is being held. */
    var screenHeight by mutableFloatStateOf(0f)

    fun show(card: InfoCard, anchorY: Float, sticky: Boolean = false, anchor: Rect? = null) {
        this.card = card
        // Without an anchor, put the card on the half of the screen away from the finger.
        this.showAtBottom = screenHeight > 0f && anchorY < screenHeight / 2
        this.sticky = sticky
        this.anchor = anchor
    }

    fun hide() {
        if (!sticky) card = null
    }

    fun dismiss() {
        card = null
        sticky = false
    }
}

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
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val currentCard by rememberUpdatedState(card)
    val currentTap by rememberUpdatedState(onTap)
    val currentTapEnabled by rememberUpdatedState(tapEnabled)

    this
        .onGloballyPositioned { val b = it.boundsInWindow(); anchorY = b.center.y; bounds = b }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var released = false
                val beforeTimeout = withTimeoutOrNull(minOf(HOLD_MS, viewConfiguration.longPressTimeoutMillis)) {
                    released = waitForUpOrCancellation() != null
                    true
                }
                if (beforeTimeout == null) {
                    // Held: explain until the finger lifts.
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    info.show(currentCard(), anchorY, anchor = bounds)
                    waitForUpOrCancellation()
                    info.hide()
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
                    if (type != PointerType.Mouse && type != PointerType.Stylus) continue
                    when (event.type) {
                        PointerEventType.Enter -> info.show(currentCard(), anchorY, anchor = bounds)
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

/** Draws the current card. Place it last in a full-screen Box so it floats above everything. */
@Composable
fun InfoOverlay(modifier: Modifier = Modifier) {
    val info = LocalInfo.current
    val card = info.card
    if (info.sticky && card != null) {
        // A sticky card (help, or opened by a screen reader) closes with a tap anywhere.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { info.dismiss() },
        )
    }
    val anchor = info.anchor
    if (anchor != null && !info.sticky) {
        // Held: the card sits right by what's held, above it when there's room (the finger comes from below),
        // otherwise under it, centered on it and kept on screen.
        var origin by remember { mutableStateOf(Offset.Zero) }
        BoxWithConstraints(modifier.fillMaxSize().safeDrawingPadding().padding(12.dp).onGloballyPositioned { origin = it.positionInWindow() }) {
            val wide = maxWidth >= 720.dp
            val gap = with(LocalDensity.current) { 10.dp.roundToPx() }
            Layout(
                content = {
                    AnimatedVisibility(visible = card != null, enter = fadeIn(), exit = fadeOut()) {
                        card?.let { CardBlock(it, sticky = false, wide = wide) }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) { measurables, constraints ->
                val placeable = measurables.firstOrNull()?.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    if (placeable == null) return@layout
                    val a = anchor.translate(-origin.x, -origin.y)
                    val above = a.top.toInt() - gap - placeable.height
                    val below = a.bottom.toInt() + gap
                    val y = when {
                        above >= 0 -> above
                        below + placeable.height <= constraints.maxHeight -> below
                        else -> (constraints.maxHeight - placeable.height).coerceAtLeast(0)
                    }
                    val x = (a.center.x.toInt() - placeable.width / 2).coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0))
                    placeable.place(x, y)
                }
            }
        }
        return
    }
    BoxWithConstraints(modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), contentAlignment = if (info.showAtBottom) Alignment.BottomCenter else Alignment.TopCenter) {
        // Wide screens put the glossary beside the card; phones stack it underneath.
        val wide = maxWidth >= 720.dp
        AnimatedVisibility(visible = card != null, enter = fadeIn(), exit = fadeOut()) {
            val shown = card ?: return@AnimatedVisibility
            CardBlock(shown, info.sticky, wide)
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
