package com.starwright.game.ui.info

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
import com.starwright.game.ui.theme.Fonts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

/**
 * What a hold (or hover) explains, in the one shape every hint shares:
 * 1. a header: an icon badge ([badge], or the [subject]'s), the name, and at most one [tag] ("Elite", "3 turns");
 * 2. the rule: [lines] in hint [Markup], one idea each;
 * 3. [then]: what happens next, in mist (optional);
 * 4. linked terms: the keywords the card mentions, each with its one-line definition. On a pinned card, tapping one
 *    swaps the card in place, so cards never stack.
 * Never restate the type, numbers already on screen, or the name.
 */
data class InfoCard(
    val title: String,
    val lines: List<String>,
    val subject: Keyword? = null,
    val tag: String? = null,
    val then: String? = null,
    val badge: Pair<com.starwright.game.ui.battle.Glyph, com.starwright.game.ui.battle.StatusFamily>? = null,
) {
    val glossary: List<Keyword>
        get() = (lines + listOfNotNull(then)).flatMap { Markup.keywords(it) }.distinct()
            .filter { it != subject && it.definition != null && !explained(it) }
            // The most specific terms first; Power, the most basic, last.
            .sortedBy { it == Keyword.POWER }.take(MAX_GLOSSARY)

    /** A line that opens with a term and a colon already says what it means here, so the glossary leaves it out. */
    private fun explained(keyword: Keyword) = lines.any { line ->
        line.startsWith("{") && Markup.keywords(line).firstOrNull() == keyword && line.substringAfter('}').trimStart().let { rest ->
            ':' in rest && rest.substringBefore(':').length <= 14
        }
    }

    val icon get() = badge ?: subject?.glyph

    companion object {
        private const val MAX_GLOSSARY = 2

        /** A keyword's own card, for swapping in from a linked term. */
        fun of(keyword: Keyword) = InfoCard(keyword.label, listOf(keyword.definition.orEmpty()), subject = keyword)
    }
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
        if (!sticky) card = null
    }

    /** Replaces a pinned card with another in place (a linked term). */
    fun swap(next: InfoCard) {
        card = next
        sticky = true
    }

    fun dismiss() {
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

    this
        .onGloballyPositioned { val b = it.boundsInWindow(); anchorY = b.center.y; coordinates = it }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var released = false
                val beforeTimeout = withTimeoutOrNull(minOf(HOLD_MS, viewConfiguration.longPressTimeoutMillis)) {
                    released = waitForUpOrCancellation() != null
                    true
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

/** Draws the current card. Place it last in a full-screen Box so it floats above everything. */
@Composable
fun InfoOverlay(modifier: Modifier = Modifier) {
    val info = LocalInfo.current
    val card = info.card
    val anchor = info.anchor
    if (anchor != null && !info.sticky && card != null) {
        var origin by remember { mutableStateOf<Offset?>(null) }
        val scroll = rememberScrollState()
        androidx.compose.runtime.SideEffect { info.heldScroll = scroll }
        BoxWithConstraints(modifier.fillMaxSize().safeDrawingPadding().padding(12.dp).onGloballyPositioned { origin = it.positionInWindow() }) {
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
    // A pinned card is a pop-up: back closes it, never the screen behind. Composed only while shown, so it is the
    // newest back callback and wins over the screen's own.
    if (info.sticky && card != null) androidx.activity.compose.BackHandler { info.dismiss() }
    // Put dismissal on the parent so a tap inside a scrollable card closes it too.
    val scrim = if (info.sticky && card != null) Modifier
        .background(Color.Black.copy(alpha = 0.35f))
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { info.dismiss() }
    else Modifier
    BoxWithConstraints(modifier.fillMaxSize().then(scrim).safeDrawingPadding().padding(12.dp), contentAlignment = if (info.showAtBottom) Alignment.BottomCenter else Alignment.TopCenter) {
        // Wide screens put the glossary beside the card; phones stack it underneath.
        val wide = maxWidth >= 720.dp
        AnimatedVisibility(visible = card != null, enter = fadeIn(), exit = fadeOut()) {
            val shown = card ?: return@AnimatedVisibility
            Box(Modifier.verticalScroll(rememberScrollState())) { CardBlock(shown, info.sticky, wide) }
        }
    }
}

/** The card: one block whatever the screen width, so a hint never covers more than it has to. */
@Composable
private fun CardBlock(shown: InfoCard, sticky: Boolean, @Suppress("UNUSED_PARAMETER") wide: Boolean) {
    MainCard(shown, sticky, Modifier.widthIn(max = 380.dp).width(IntrinsicSize.Max))
}

@Composable
private fun MainCard(card: InfoCard, sticky: Boolean, modifier: Modifier) {
    val info = LocalInfo.current
    val inline = remember { Markup.inlineContent() }
    Column(
        modifier
            .background(Palette.NightHigh.copy(alpha = 0.97f), RoundedCornerShape(18.dp))
            .border(1.5.dp, Palette.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // 1. Header.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            card.icon?.let { (glyph, family) -> com.starwright.game.ui.battle.StatusBadge(glyph, family, null, 28.dp) }
            Text(card.title, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 22.sp,
                color = Palette.GoldPale, modifier = Modifier.weight(1f, fill = false))
            card.tag?.let {
                Spacer(Modifier.weight(0.001f))
                Text(it, color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                    modifier = Modifier.background(Palette.Dusk, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 4.dp))
            }
        }
        // 2. The rule.
        card.lines.filter { it.isNotBlank() }.forEach { line ->
            Text(Markup.render(line, base = Palette.GoldPale, icons = true), inlineContent = inline, fontSize = 14.5.sp, lineHeight = 20.sp)
        }
        // 3. Then.
        card.then?.let { then ->
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Mist.copy(alpha = 0.14f)))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFF8C92BC), fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, letterSpacing = 1.2.sp)) { append("THEN  ") }
                        append(Markup.render(then, base = Palette.Mist, icons = true))
                    },
                    inlineContent = inline, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        // 4. Linked terms.
        card.glossary.forEach { keyword ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TermChip(keyword, if (sticky) ({ info.swap(InfoCard.of(keyword)) }) else null)
                Text(Markup.render(keyword.definition.orEmpty(), base = Palette.Mist), fontSize = 12.5.sp, lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 4.dp).weight(1f))
            }
        }
        if (sticky) Text("Tap to close", color = Palette.Mist.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A keyword as a chip: its badge (or a dot in its colour) and its name. Tapping swaps the pinned card to it. */
@Composable
private fun TermChip(keyword: Keyword, onClick: (() -> Unit)?) {
    Row(
        Modifier.background(Palette.Dusk, RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        val icon = keyword.glyph
        if (icon != null) com.starwright.game.ui.battle.StatusBadge(icon.first, icon.second, null, 18.dp)
        else Box(Modifier.padding(start = 4.dp).size(8.dp).background(keyword.color, RoundedCornerShape(50)))
        Text(keyword.label.replaceFirstChar { it.uppercase() }, color = Palette.GoldPale, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
