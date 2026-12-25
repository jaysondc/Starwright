package com.starwright.game.ui.battle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.intent
import com.starwright.game.ui.codex.drawCharmIcon
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.LocalInfo
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Palette

/**
 * What kind of trouble (or help) a status is. Each family is one hue, so a glance says what a badge does before its
 * icon says which one it is. Colour is never the only cue: every status has its own icon.
 */
enum class StatusFamily(val label: String, val color: Color) {
    HURT("Hurts over time", Palette.Rose),
    HOLD("Holds back", Palette.Lilac),
    COLD("Cold", Color(0xFFBDF4FF)),
    GUARD("Guard", Color(0xFF7FB6FF)),
    POWER("Power up", Palette.Ember),
    MEND("Mends", Palette.Mint),
}

/** Line icons on a 24 grid, drawn in ink on a badge (or in a colour inline in hints). */
enum class Glyph(val path: String) {
    SCORCHED("M12 21c-4 0-6.5-2.6-6.5-6 0-3.6 3-5.4 3.5-9 2 1.4 3 3.3 3 5 1-1 1.6-2.3 1.6-3.7 2.6 1.8 4.9 4.6 4.9 7.7 0 3.4-2.5 6-6.5 6Z"),
    BARBS("M3 17 21 7 M7 15l-1.5-4 M12 12.2l-1.4-4 M16.5 9.7l-1.3-4 M8.5 14.2l1.5 4 M13.5 11.4l1.4 4"),
    BLIGHTED("M12 21V11 M12 11c-5 0-7-3-7-7 4 0 7 2 7 7Z M12 13c4 0 6.5-2.4 6.5-6-3.6 0-6.5 2-6.5 6Z M7 17h.01 M17 16h.01 M15 20h.01"),
    MUTED("M4 5h16v10H10l-4 4v-4H4Z M8 8l8 4 M16 8l-8 4"),
    BABBLE("M4 5h16v10H10l-4 4v-4H4Z M7.5 10c1-1.5 2-1.5 3 0s2 1.5 3 0 2-1.5 3 0"),
    DEAF("M8 16c0 2 1.3 3.5 3.3 3.5S15 18 15 15.5c0-2 3-3 3-7A6 6 0 0 0 6 8.5 M9.5 9a2.5 2.5 0 0 1 5 0c0 1.4-1.5 1.8-1.5 3.3 M3 3l18 18"),
    DAZED("M12 12.5a1.2 1.2 0 1 1 1.2-1.2 3 3 0 0 1-3 3 4.6 4.6 0 0 1-4.6-4.6A6.3 6.3 0 0 1 12 3.5a8 8 0 0 1 8 8 9 9 0 0 1-9 9"),
    CHILLED("M12 3v18 M4.2 7.5l15.6 9 M4.2 16.5l15.6-9 M9.5 4.5 12 7l2.5-2.5 M9.5 19.5 12 17l2.5 2.5"),
    FROZEN("M5 7l7-4 7 4v10l-7 4-7-4Z M5 7l7 4 7-4 M12 11v10"),
    RIMED("M5 5h14v14H5Z M5 10l5-5 M14 5l5 5 M5 14l5 5 M19 14l-5 5 M12 10v4 M10 12h4"),
    WARD("M12 3 4.5 6v5.5c0 4.6 3.2 8 7.5 9.5 4.3-1.5 7.5-4.9 7.5-9.5V6Z"),
    BRACE("M12 3 4.5 6v5.5c0 4.6 3.2 8 7.5 9.5 4.3-1.5 7.5-4.9 7.5-9.5V6Z M12 8.5v7 M8.5 12h7"),
    THICK_HIDE("M4 9c2.6-3 5.3-3 8 0 2.7-3 5.4-3 8 0 M4 14c2.6-3 5.3-3 8 0 2.7-3 5.4-3 8 0 M4 19c2.6-3 5.3-3 8 0 2.7-3 5.4-3 8 0"),
    STEADFAST("M12 6.5a2 2 0 1 0 0-4 2 2 0 0 0 0 4Z M12 6.5V21 M8 10h8 M4.5 14.5c0 3.6 3.3 6.5 7.5 6.5s7.5-2.9 7.5-6.5"),
    HUSHED("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5Z"),
    CHARGED("M13.5 2.5 5 13.5h6l-1 8 8.5-11h-6Z"),
    ENRAGE("M4 8l5 3 M20 8l-5 3 M7 17c1.5-2 3.2-3 5-3s3.5 1 5 3"),
    WIND_UP("M4 12c0-2 1.5-3 3-3s3 1 3 3-1.5 3-3 3 M10 12c0-2 1.5-3 3-3s3 1 3 3-1.5 3-3 3 M16 12c0-2 1.5-3 3-3 M19 9l1.5-2 M19 9l2.4.6"),
    REGROWTH("M12 21v-8 M12 13c0-4.5-3-7-7.5-7 0 4.5 3 7 7.5 7Z M12 11c0-3.7 2.6-6 6.5-6 0 3.7-2.6 6-6.5 6Z"),
    MEND("M12 20s-7.5-4.3-7.5-10A4.2 4.2 0 0 1 12 7.5 4.2 4.2 0 0 1 19.5 10C19.5 15.7 12 20 12 20Z M12 10.5v5 M9.5 13h5"),
    ECHO("M7 12a5 5 0 0 1 5-5 M4 12a8 8 0 0 1 8-8 M17 12a5 5 0 0 1-5 5 M20 12a8 8 0 0 1-8 8 M12 12h.01"),
    STRIKE("M12 3l1.8 5.2 5.2-1.8-1.8 5.2L22 13.4l-5.4 1 .8 5.4-4.6-3-3.2 4.4-1-5.4-5.4.8 3-4.6L2 9.6l5.4-1-.8-5.4 4.6 3Z"),
    FLURRY("M4 18 12 6 M9 20 17 8 M14 20 21 10 M3 12l2-1"),
    SIPHON("M12 3c3 4 5 6.5 5 9a5 5 0 0 1-10 0c0-2.5 2-5 5-9Z M3 21h7 M7 18l3 3-3 3"),
    PILFER("M7 9h10l1.5 11h-13Z M9.5 9V7.5a2.5 2.5 0 0 1 5 0V9 M14 14l3 3 M17 14l-3 3"),
    SNUFF("M9 21h6 M10 21V11h4v10 M12 11V8 M12 5.5c-.8-.6-1.3-1.5-1-2.5 M16 4l3-1 M16 7.5l3.5.5"),
    LURE("M12 3v9a4 4 0 1 1-8 0 M4 12l-1.5-2 M12 3a2 2 0 1 0 0 .01 M17 15a3 3 0 1 0 0 .01"),
    HARDEN("M12 3l8 6-8 12-8-12Z M4 9h16 M9 9l3 12 3-12"),
    REST("M5 8h5l-5 6h5 M13 5h4l-4 4h4 M15 15h4l-4 5h4"),
    HOLLOW("M12 4a8 8 0 1 0 .01 0 M12 8.5a3.5 3.5 0 1 0 .01 0"),
    ROOT("M12 3v8 M12 11c-3 1-5 3-6 7 M12 11c3 1 5 3 6 7 M12 11v9 M8.5 14.5 5 15 M15.5 14.5l3.5.5"),
    DRIFT("M3 9c3-3 6 3 9 0s6 3 9 0 M3 15c3-3 6 3 9 0s6 3 9 0 M17 18l3-3-3-3"),
    SHADOW("M12 3a9 9 0 1 0 0 18Z M12 3a9 9 0 0 1 0 18"),
    SMOULDER("M5 18h14 M7 18c0-3 2-4 2-6 1.2 1 1.5 2 1.5 3 1-1.5 1.2-3 1-5 2.5 1.5 4.5 4 4.5 8"),
    THORN("M4 20c4-2 6-6 8-10s4-6 8-6 M8 15l-3-1 M11 10l-1-3 M15 7l1-3 M10 13l3 1"),
    VENOM("M5 3.5c0 5 1.2 8 3.4 10 1.8-3 2-6.500 1.600-10 M19 3.500c0 5-1.200 8-3.400 10-1.800-3-2-6.500-1.600-10 M12 14.500c1.800 2.200 2.600 3.300 2.600 4.400a2.600 2.600 0 0 1-5.200 0c0-1.100.8-2.200 2.600-4.400Z"),
    WOUND("M4 19C8 12 12 8 20 5 M7 11.500l4.500 4 M11 8l4.500 4 M15.500 5l3 3.500"),
    HEX("M3 5h18L12 21Z M8 9.500c2.200-2 5.800-2 8 0-2.200 2-5.800 2-8 0Z M12 9.500h.01"),
    WILTED("M9 21C9 13 9 7 14 7c2.600 0 3.500 1.600 3.500 3.500 M14 10.500c0 3 1.300 5 3.500 5s3.500-2 3.500-5c-2-1.300-5-1.300-7 0Z M9 15c-3-.4-4.600-2-5-4.800 3.200 0 5 1.800 5 4.800Z M16 19h.01 M19 20.500h.01"),
    WILDFIRE("M12 2.500c3.400 3.500 5.800 5.700 5.800 9a5.800 5.800 0 0 1-11.600 0c0-2.500 2.200-3.600 2.900-6 1.300.9 1.900 1.800 2 3 .9-1.500 1.200-3.500.9-6Z M7.500 18.500l4.500 3.500 4.500-3.500"),
    MIRROR("M12 2.500l7 9.500-7 9.500L5 12Z M9 12l4-5.500 M11 15.500l4-5.500"),
    STASIS("M6 3h12 M6 21h12 M7.500 3c0 5 3 6.500 4.500 9-1.500 2.500-4.500 4-4.500 9 M16.500 3c0 5-3 6.500-4.500 9 1.500 2.500 4.500 4 4.500 9 M10.500 18h3"),
    STUNNED("M12 2.500l1.500 3.800 4-.8-2.500 3.200 2.500 3.200-4-.8L12 15l-1.500-3.900-4 .8L9 8.700 6.500 5.500l4 .8Z M3 16.500c3.500 5 14.500 5 18 0"),
    PETRIFIED("M5 8l4-4.500h7l3.500 5v7.500L16 20.500H8L4.500 15Z M12 3.500L10.500 9l3.500 3-2.500 4 1 4.500 M14 12l5-1.500"),
    SHIFT("M4 9a8.500 8.500 0 0 1 15-2 M19.500 3v4.500H15 M20 15a8.500 8.500 0 0 1-15 2 M4.500 21v-4.500H9 M12 9.500l2.500 2.500-2.500 2.500L9.500 12Z"),
    // Not on the canvas sheet: Starwright-only states.
    ESCAPE("M4 12h11 M11 7l5 5-5 5 M19 4v16"),
    HALO("M12 7a9 4 0 1 0 .01 0 M12 13v8 M8 17h8"),
    VEIL("M16 4a8 8 0 1 0 4 14A7 7 0 0 1 16 4Z M3 21h18"),
    TIDE("M3 15c3-3 6 3 9 0s6 3 9 0 M3 20c3-3 6 3 9 0s6 3 9 0 M12 3v7 M9 7l3 3 3-3"),
    STAGE("M4 18h16 M5 18 4 8l5 4 3-7 3 7 5-4-1 10"),
    POISON("M9 3h6 M10 3v5l-5 10a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3L14 8V3 M8 15h8"),
    FLARE("M12 2v4 M12 18v4 M2 12h4 M18 12h4 M5 5l3 3 M16 16l3 3 M5 19l3-3 M16 8l3-3 M12 9a3 3 0 1 0 .01 0"),
    ;

    fun draw(scope: DrawScope, color: Color, stroke: Float = 2.1f) = with(scope) {
        scale(size.minDimension / 24f, pivot = Offset.Zero) {
            drawPath(svgPath(path), color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** One thing a badge row shows: a status (family fill, icon, an optional count), or a worn charm (a medallion). */
internal sealed interface Mark {
    val key: String
    val name: String
    val card: InfoCard

    data class Status(override val key: String, override val name: String, val glyph: Glyph, val family: StatusFamily, val count: String?, override val card: InfoCard) : Mark
    data class Charm(val charm: com.starwright.game.logic.Charm, val enhanced: Boolean, override val card: InfoCard, val charge: Float? = null, val asleep: Boolean = false) : Mark {
        override val key get() = "charm:" + charm.name
        override val name get() = charm.label
    }
}

/** A status in one line, for the cards that list what's in effect: its name, its count and what it does. */
internal fun Mark.Status.line(): String =
    (card.subject?.let { "{${it.label}|$name}" } ?: "*$name*") + (count?.let { " *$it*" } ?: "") + card.lines.firstOrNull()?.let { ": $it" }.orEmpty()

/** A round status badge: the family's colour, the status's icon in ink, and turns or stacks in a bubble. */
@Composable
internal fun StatusBadge(glyph: Glyph, family: StatusFamily, count: String?, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size)) {
        Canvas(Modifier.size(size)) {
            drawCircle(family.color)
            // The system's depth cue: a darker lip at the bottom.
            drawArc(Color.Black.copy(alpha = 0.22f), 20f, 140f, useCenter = false, style = Stroke(2.dp.toPx()),
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()), size = androidx.compose.ui.geometry.Size(this.size.width - 2.dp.toPx(), this.size.height - 2.dp.toPx()))
            val inset = this.size.width * 0.2f
            inset(inset) { glyph.draw(this, Palette.Ink, stroke = 2.3f) }
        }
        if (count != null) Text(
            count, color = Palette.GoldPale, fontSize = (size.value * 0.38f).sp, lineHeight = (size.value * 0.4f).sp, fontWeight = FontWeight.Black, maxLines = 1,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 5.dp, y = 4.dp)
                .widthIn(min = size * 0.55f).background(Palette.Night, RoundedCornerShape(50)).border(1.5.dp, family.color, RoundedCornerShape(50))
                .padding(horizontal = 3.dp, vertical = 0.5.dp),
        )
    }
}

/** A worn charm: a small medallion with a rim (a teal ring when its slot is upgraded), never mistaken for a status. */
@Composable
internal fun CharmMedal(mark: Mark.Charm, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val ring = if (mark.enhanced) Palette.Teal else Palette.Brass
        drawCircle(Palette.BrassDark, radius = this.size.minDimension / 2, center = center + Offset(0f, 1.5.dp.toPx()))
        drawCircle(ring, radius = this.size.minDimension / 2)
        inset(2.dp.toPx()) { drawCharmIcon(mark.charm, true) }
        if (mark.asleep) {
            // Stasis: the medallion greys over under a small hourglass.
            drawCircle(Palette.Night.copy(alpha = .68f), radius = this.size.minDimension / 2)
            inset(this.size.width * .24f) { Glyph.STASIS.draw(this, StatusFamily.HOLD.color, stroke = 2.6f) }
        }
        mark.charge?.let { c ->
            drawArc(Palette.Teal, -90f, 360f * c, useCenter = false, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/**
 * A row of marks: charms first, behind a divider, then statuses. It shows as many as fit and folds the rest into a
 * "+N" chip; holding any mark explains it, and the chip lists what it hides.
 */
@Composable
internal fun MarkRow(marks: List<Mark>, modifier: Modifier = Modifier, alignEnd: Boolean = false, size: Dp = 24.dp) {
    if (marks.isEmpty()) return
    val gap = 5.dp
    BoxWithConstraints(modifier, contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart) {
        val charms = marks.filterIsInstance<Mark.Charm>()
        val statuses = marks.filterIsInstance<Mark.Status>()
        val divider = if (charms.isNotEmpty() && statuses.isNotEmpty()) 9.dp else 0.dp
        val slot = size + gap
        val fit = (((maxWidth - divider + gap) / slot).toInt()).coerceAtLeast(1)
        val shown: List<Mark>
        val hidden: List<Mark>
        if (marks.size <= fit) { shown = marks; hidden = emptyList() }
        else {
            // Statuses change by the turn, so they keep their place and the charms fold away first.
            val kept = statuses.take(fit - 1)
            shown = charms.take(fit - 1 - kept.size) + kept
            hidden = statuses.drop(kept.size) + charms.drop(fit - 1 - kept.size)
        }
        val info = LocalInfo.current
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 4.dp, end = 4.dp)) {
            shown.forEachIndexed { i, mark ->
                if (i > 0 && mark is Mark.Status && shown[i - 1] is Mark.Charm) {
                    Box(Modifier.width(1.dp).height(size * 0.75f).background(Palette.Mist.copy(alpha = 0.3f)))
                }
                key(mark.key) {
                    val pop = remember { Animatable(1.25f) }
                    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                    Box(Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                        .semantics { contentDescription = mark.name + ((mark as? Mark.Status)?.count?.let { " $it" } ?: "") }
                        .holdForInfo(card = { mark.card }, onTap = { info.show(mark.card, 0f, sticky = true) }, tapLabel = "About ${mark.name}")) {
                        when (mark) {
                            is Mark.Status -> StatusBadge(mark.glyph, mark.family, mark.count, size)
                            is Mark.Charm -> CharmMedal(mark, size)
                        }
                    }
                }
            }
            if (hidden.isNotEmpty()) {
                val card = InfoCard("More", hidden.map { m -> if (m is Mark.Status) m.line() else "{${m.name}}" })
                Text("+${hidden.size}", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.background(Palette.Dusk, RoundedCornerShape(50))
                        .holdForInfo(card = { card }, onTap = { info.show(card, 0f, sticky = true) }, tapLabel = "Show ${hidden.size} more")
                        .padding(horizontal = 7.dp, vertical = 3.dp))
            }
        }
    }
}

/** The icon and family colour for each enemy move, so the intent, the banner and hints all agree. */
internal fun EnemyMove.glyph(): Pair<Glyph, StatusFamily> = when (this) {
    is EnemyMove.Strike -> Glyph.STRIKE to StatusFamily.HURT
    is EnemyMove.Flurry -> Glyph.FLURRY to StatusFamily.HURT
    is EnemyMove.Hollow -> Glyph.HOLLOW to StatusFamily.HOLD
    is EnemyMove.Root -> Glyph.ROOT to StatusFamily.HOLD
    is EnemyMove.Drift -> Glyph.DRIFT to StatusFamily.HOLD
    is EnemyMove.Shadow -> Glyph.SHADOW to StatusFamily.HOLD
    is EnemyMove.Lure -> Glyph.LURE to StatusFamily.HURT
    is EnemyMove.Rime -> Glyph.RIMED to StatusFamily.COLD
    is EnemyMove.Smoulder -> Glyph.SMOULDER to StatusFamily.HURT
    is EnemyMove.Freeze -> Glyph.FROZEN to StatusFamily.COLD
    is EnemyMove.Thorn -> Glyph.THORN to StatusFamily.HURT
    is EnemyMove.Brace -> Glyph.BRACE to StatusFamily.GUARD
    is EnemyMove.Siphon -> Glyph.SIPHON to StatusFamily.HURT
    EnemyMove.WindUp -> Glyph.WIND_UP to StatusFamily.POWER
    is EnemyMove.Scorch -> Glyph.SCORCHED to StatusFamily.HURT
    is EnemyMove.Daze -> Glyph.DAZED to StatusFamily.HOLD
    is EnemyMove.Mend -> Glyph.MEND to StatusFamily.MEND
    is EnemyMove.Harden -> Glyph.HARDEN to StatusFamily.GUARD
    is EnemyMove.Pilfer -> Glyph.PILFER to StatusFamily.HOLD
    is EnemyMove.Snuff -> Glyph.SNUFF to StatusFamily.HOLD
    is EnemyMove.Mute -> Glyph.MUTED to StatusFamily.HOLD
    is EnemyMove.Blight -> Glyph.BLIGHTED to StatusFamily.HURT
    is EnemyMove.Barbs -> Glyph.BARBS to StatusFamily.HURT
    is EnemyMove.Babble -> Glyph.BABBLE to StatusFamily.HOLD
    is EnemyMove.Venom -> Glyph.VENOM to StatusFamily.HURT
    is EnemyMove.Wound -> Glyph.WOUND to StatusFamily.HURT
    is EnemyMove.Hex -> Glyph.HEX to StatusFamily.HURT
    is EnemyMove.Wilt -> Glyph.WILTED to StatusFamily.HOLD
    is EnemyMove.Wildfire -> Glyph.WILDFIRE to StatusFamily.HURT
    is EnemyMove.Reflect -> Glyph.MIRROR to StatusFamily.GUARD
    is EnemyMove.Stasis -> Glyph.STASIS to StatusFamily.HOLD
    is EnemyMove.Stun -> Glyph.STUNNED to StatusFamily.HOLD
    EnemyMove.Petrify -> Glyph.PETRIFIED to StatusFamily.HOLD
    EnemyMove.Rest -> Glyph.REST to StatusFamily.HOLD
}

/** Whether the move hits Wren for HP, so its number reads in rose. */
internal fun EnemyMove.hurts(): Boolean = when (this) {
    is EnemyMove.Strike, is EnemyMove.Flurry, is EnemyMove.Siphon -> true
    is EnemyMove.Hollow -> damage > 0
    is EnemyMove.Root -> damage > 0
    is EnemyMove.Drift -> damage > 0
    is EnemyMove.Shadow -> damage > 0
    is EnemyMove.Lure -> damage > 0
    is EnemyMove.Rime -> damage > 0
    is EnemyMove.Smoulder -> damage > 0
    is EnemyMove.Freeze -> damage > 0
    is EnemyMove.Thorn -> damage > 0
    is EnemyMove.Scorch -> damage > 0
    is EnemyMove.Daze -> damage > 0
    is EnemyMove.Pilfer -> damage > 0
    is EnemyMove.Snuff -> damage > 0
    is EnemyMove.Mute -> damage > 0
    is EnemyMove.Blight -> damage > 0
    is EnemyMove.Barbs -> damage > 0
    is EnemyMove.Babble -> damage > 0
    is EnemyMove.Hex -> damage > 0
    is EnemyMove.Wilt -> damage > 0
    is EnemyMove.Wildfire -> damage > 0
    is EnemyMove.Stasis -> damage > 0
    is EnemyMove.Venom, is EnemyMove.Wound, is EnemyMove.Stun -> true
    else -> false
}

/** The move's numbers without its kind: "2 × 10–12", "3 tiles · 4", "4". Empty for moves with none. */
internal fun EnemyMove.numbers(): String =
    intent().substringAfter(' ', "").removePrefix("· ").trim().replace(Regex("""\b1 tiles\b"""), "1 tile")

/** The same, with the damage as it would land now ([incoming]) in place of the move's own numbers. */
internal fun EnemyMove.numbers(incoming: com.starwright.game.logic.IncomingHits?): String {
    val hits = incoming?.text() ?: return numbers()
    return when (this) {
        is EnemyMove.Strike, is EnemyMove.Flurry, is EnemyMove.Siphon, is EnemyMove.Daze, is EnemyMove.Stun -> hits
        else -> numbers().substringBeforeLast(" · ", "").let { if (it.isEmpty()) hits else "$it · $hits" }
    }
}

/** The move's short name with its damage as it would land: "Strike 20–24", "Root 2 tiles · 6". */
internal fun EnemyMove.intent(incoming: com.starwright.game.logic.IncomingHits?): String =
    if (incoming == null) intent() else "${intent().substringBefore(' ')} ${numbers(incoming)}"

/** "24", "20–24", "3 × 10–12", or the total when the hits differ: "3 hits · 34–40". */
internal fun com.starwright.game.logic.IncomingHits.text(): String {
    fun range(a: Int, b: Int) = if (a == b) "$a" else "$a–$b"
    return when {
        high.size == 1 -> range(low[0], high[0])
        low.distinct().size == 1 && high.distinct().size == 1 -> "${high.size} × ${range(low[0], high[0])}"
        else -> "${high.size} hits · ${range(low.sum(), high.sum())}"
    }
}
