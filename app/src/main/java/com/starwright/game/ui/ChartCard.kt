package com.starwright.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.starwright.game.ui.art.rememberFrameClock
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.battle.LocalTileSettings
import com.starwright.game.ui.battle.TileMotion
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.sin

/*
 * The chart card: the story box's look for everything that stops to ask or tell the player something. A scrap of
 * night sky, a brass medallion saying what it's about, the words, and the way on at the bottom right.
 */

/** Night deepening down the card, orbits of [hue] about [at], and a scatter of stars. [starlit] (0..1) warms it. */
internal fun DrawScope.drawChartGround(hue: Color, at: Offset, medal: Float, seed: Int, now: Float, starlit: Float = 0f) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1B2350), Palette.NightHigh, Color(0xFF0F1533))))
    val reach = maxOf(size.width * 0.5f, medal)
    drawCircle(Brush.radialGradient(listOf(hue.copy(alpha = 0.16f + 0.12f * starlit), Color.Transparent), at, reach), reach, at)
    for (i in 1..4) drawCircle(hue.copy(alpha = 0.13f - 0.02f * i), medal * (0.5f + 0.42f * i), at, style = Stroke(1.dp.toPx()))
    for (i in 0 until 16) {
        val tw = 0.5f + 0.5f * sin(now * 0.0021f + i * 1.9f)
        drawCircle(
            Palette.GoldPale.copy(alpha = 0.10f + 0.16f * tw), (0.6f + hash(i, seed + 13) * 0.8f).dp.toPx(),
            Offset(hash(i, seed) * size.width, hash(i, seed + 7) * size.height),
        )
    }
}

/** A brass rim around whatever [content] is shown in it. [starlit] sets a burst of light behind. */
@Composable
internal fun BrassMedallion(hue: Color, modifier: Modifier = Modifier, starlit: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val clock = rememberFrameClock()
    val full = LocalTileSettings.current.motion == TileMotion.FULL
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            if (starlit) {
                drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.55f), Color.Transparent), center, r * 1.5f), r * 1.5f)
                drawPath(starPath(center.x, center.y, r * 1.2f, r * 0.94f, points = 12, spin = if (full) clock.value * 0.00012f else 0f), Palette.Gold.copy(alpha = 0.75f))
            }
            // Lip, rim, engraved ring, night.
            drawCircle(Palette.BrassDark, r, center + Offset(0f, 3.dp.toPx()))
            drawCircle(Brush.verticalGradient(listOf(Palette.IvoryLight, Palette.Brass, Palette.BrassDark)), r)
            drawCircle(hue, r - 3.5.dp.toPx())
            drawCircle(Brush.radialGradient(listOf(Palette.Dusk, Palette.Night), Offset(center.x, center.y * 0.8f), r), r - 5.5.dp.toPx())
        }
        Box(Modifier.fillMaxSize().padding(5.5.dp).clip(CircleShape), contentAlignment = Alignment.Center, content = content)
    }
}

/** A star for cards with nobody in particular to show. */
@Composable
internal fun StarEmblem(color: Color = Palette.GoldPale) = Canvas(Modifier.fillMaxSize()) {
    drawPath(starPath(center.x, center.y, size.minDimension * 0.34f, size.minDimension * 0.13f), color)
}

/**
 * The card. [emblem] fills the medallion, which rises over the top edge, or sits beside the title when the screen is
 * short. Only the middle scrolls: the title and the [actions] always show.
 */
@Composable
internal fun ChartCard(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    hue: Color = Palette.Mist,
    starlit: Boolean = false,
    emblem: @Composable BoxScope.() -> Unit = { StarEmblem() },
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val clock = rememberFrameClock()
    val motion = LocalTileSettings.current.motion
    val enter = remember { Animatable(if (motion == TileMotion.STILL) 1f else 0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(280, easing = LinearOutSlowInEasing)) }
    BoxWithConstraints(modifier.widthIn(max = 460.dp).graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 32.dp.toPx() }) {
        val short = maxHeight < 480.dp
        val medal = if (short) 48.dp else 84.dp
        val over = if (short) 0.dp else medal / 2
        Box(Modifier.padding(top = over)) {
            Box(
                Modifier.matchParentSize().clip(SHAPE).drawBehind {
                    val at = if (short) Offset(18.dp.toPx() + medal.toPx() / 2, 14.dp.toPx() + medal.toPx() / 2) else Offset(size.width / 2, 0f)
                    drawChartGround(hue, at, medal.toPx(), title.length, if (motion == TileMotion.FULL) clock.value else 0f, if (starlit) 1f else 0f)
                }.border(1.5.dp, hue.copy(alpha = 0.6f), SHAPE),
            )
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = if (short) 14.dp else over + 12.dp, bottom = 16.dp)) {
                if (short) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BrassMedallion(hue, Modifier.size(medal), starlit, emblem)
                    Titles(title, eyebrow, TextAlign.Start, Modifier.weight(1f))
                } else Titles(title, eyebrow, TextAlign.Center, Modifier.fillMaxWidth())
                Column(
                    Modifier.weight(1f, fill = false).padding(top = 12.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp), content = content,
                )
                // Clear of the words above, always.
                Column(Modifier.fillMaxWidth().padding(top = 18.dp), content = actions)
            }
        }
        if (!short) BrassMedallion(hue, Modifier.align(Alignment.TopCenter).size(medal), starlit, emblem)
    }
}

@Composable
private fun Titles(title: String, eyebrow: String?, align: TextAlign, modifier: Modifier) = Column(modifier) {
    eyebrow?.let { ChartEyebrow(it, Modifier.fillMaxWidth(), align) }
    Text(title, Modifier.fillMaxWidth().semantics { heading() }, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold,
        fontSize = 23.sp, lineHeight = 27.sp, textAlign = align)
}

/** [ChartCard] over a dimmed screen. Tapping outside or going back is [onDismiss]. */
@Composable
internal fun ChartDialog(
    title: String,
    onDismiss: () -> Unit,
    eyebrow: String? = null,
    hue: Color = Palette.Mist,
    starlit: Boolean = false,
    emblem: @Composable BoxScope.() -> Unit = { StarEmblem() },
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(
            Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close", onClick = onDismiss).safeDrawingPadding().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            ChartCard(title, Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {}, eyebrow, hue, starlit, emblem, actions, content)
        }
    }
}

/** The way on, in gold at the bottom right, and beside it the way back. A card has one gold button. */
@Composable
internal fun ChartActions(primary: String, onPrimary: () -> Unit, secondary: String? = null, onSecondary: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        // Longer labels get more of the row.
        if (secondary != null) ChartButton(secondary, false, Modifier.weight(maxOf(7f, secondary.length.toFloat())), onSecondary)
        ChartButton(primary, true, Modifier.weight(maxOf(7f, primary.length.toFloat()) + 3f), onPrimary)
    }
}

/** A pill that sinks when pressed: gold for the thing to do next, outlined for the way back. */
@Composable
internal fun ChartButton(label: String, gold: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    Box(
        modifier.offset(y = if (pressed) 2.dp else 0.dp).heightIn(min = 50.dp)
            .then(if (gold) Modifier.background(Palette.Gold, RoundedCornerShape(25.dp)) else Modifier.background(Palette.Night.copy(alpha = 0.55f), RoundedCornerShape(25.dp)).border(1.2.dp, Palette.Mist.copy(alpha = 0.4f), RoundedCornerShape(25.dp)))
            .clickable(touch, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (gold) Palette.Ink else Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
    }
}

/** A choice with a consequence: a symbol, its name and what happens. */
@Composable
internal fun ChartChoice(title: String, body: String, hue: Color, icon: DrawScope.(Color) -> Unit, onClick: () -> Unit) {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().offset(y = if (pressed) 2.dp else 0.dp).background(Palette.Night.copy(alpha = 0.6f), shape).border(1.5.dp, hue.copy(alpha = 0.6f), shape)
            .clickable(touch, indication = null, role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrassMedallion(hue, Modifier.size(46.dp)) { Canvas(Modifier.fillMaxSize()) { icon(hue) } }
        Column(Modifier.weight(1f)) {
            Text(title, color = hue, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            Text(body, color = Palette.Mist, fontFamily = Fonts.body, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, lineHeight = 18.sp)
        }
    }
}

/** A sentence that matters, sunk into the card. */
@Composable
internal fun ChartWell(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().background(Palette.Night.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp), content = content,
)

@Composable
internal fun ChartText(text: String, modifier: Modifier = Modifier, color: Color = Palette.GoldPale, align: TextAlign? = null) =
    Text(text, modifier, color = color, fontFamily = Fonts.body, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 21.sp, textAlign = align)

@Composable
internal fun ChartEyebrow(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Text(text.uppercase(), modifier, color = Palette.Mist, fontFamily = Fonts.body, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, letterSpacing = 1.sp, textAlign = align)

/** Two or three options in a night pill. The chosen one is gold. */
@Composable
internal fun <T> ChartToggle(options: List<T>, chosen: T, label: (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Palette.Night.copy(alpha = 0.7f), RoundedCornerShape(24.dp)).padding(3.dp)) {
        options.forEach { o ->
            val on = o == chosen
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).background(if (on) Palette.Gold else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onPick(o) }.semantics { this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = on }.padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label(o), color = if (on) Palette.Ink else Palette.Mist, fontFamily = Fonts.body, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1) }
        }
    }
}

/** The run's two revival stars: lit while they're left. */
@Composable
internal fun RevivalStars(left: Int, size: Dp = 22.dp) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    repeat(2) { i ->
        Canvas(Modifier.size(size)) {
            val star = starPath(center.x, center.y, this.size.minDimension / 2, this.size.minDimension * 0.19f)
            if (i < left) drawPath(star, Palette.Gold) else drawPath(star, Palette.Mist.copy(alpha = 0.5f), style = Stroke(1.4.dp.toPx()))
        }
    }
}

private val SHAPE = RoundedCornerShape(24.dp)
