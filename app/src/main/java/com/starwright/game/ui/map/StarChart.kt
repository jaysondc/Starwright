package com.starwright.game.ui.map

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.starwright.game.logic.ExpeditionHistory
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Act
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Chapter
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.Levels
import com.starwright.game.logic.Role
import com.starwright.game.ui.PausedBattle
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where each of an act's ten chapters sits on the chart (390 × 600 design units), from the shore up to the gate. */
private val NODES = listOf(80f to 520f, 200f to 490f, 310f to 450f, 230f to 400f, 110f to 370f, 80f to 300f, 190f to 262f, 310f to 226f, 244f to 166f, 130f to 118f)

/**
 * Wren's Star Chart: the act's chapters as stars on a path climbing from the shore, with a landmark for some, Wren's
 * pin on the chapter she's in, and a sheet below for the chapter picked: its fights, its bonus words and the way on.
 */
@Composable
fun StarChart(
    beaten: Set<String>,
    shownChapter: Int,
    history: ExpeditionHistory,
    paused: PausedBattle?,
    onPickChapter: (Int) -> Unit,
    onArea: (Int) -> Unit,
    onResume: () -> Unit,
    onCodex: () -> Unit,
    onTitle: () -> Unit,
) {
    val selected = Campaign.chapter(shownChapter) ?: Campaign.chapters.first()
    val act = selected.act
    val chapters = Campaign.chapters.filter { it.act == act }
    val current = Campaign.latestOpen(beaten)
    val acts = Campaign.chapters.map { it.act }.distinct()
    val progress = history.progress
    val density = LocalDensity.current
    val tw = rememberInfiniteTransition(label = "chart")
    val halo by tw.animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "halo")
    val hop by tw.animateFloat(0f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "hop")
    val clock by tw.animateFloat(0f, 1f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "clock")

    BoxWithConstraints(Modifier.fillMaxSize().background(Palette.Night)) {
        // The sheet takes the height its chapter needs (up to most of the screen) and the chart fills the rest.
        // Side by side when the screen is wider than tall.
        val wide = maxWidth > maxHeight
        var sheetPx by remember { mutableIntStateOf(0) }
        var headerPx by remember { mutableIntStateOf(0) }
        val sheetH = with(density) { sheetPx.toDp() }.coerceAtLeast(160.dp)
        val chartW = if (wide) maxWidth - SIDE_SHEET else maxWidth
        val chartH = if (wide) maxHeight else maxHeight - sheetH + 24.dp
        val sx = with(density) { chartW.toPx() } / 390f
        // The header has its own band (status bar included), so no chapter or Wren's pin ever sits under it.
        val top = if (headerPx > 0) with(density) { headerPx.toDp() } else 120.dp
        val topPx = with(density) { top.toPx() }
        val sy = with(density) { (chartH - top).toPx() } / 600f
        fun at(i: Int) = NODES[i].let { (x, y) -> Offset(x * sx, y * sy + topPx) }

        // Acts: the arrows by the act's name, or a swipe across the chart. A dark act can be looked at; its chapters stay unnamed.
        val actIndex = acts.indexOf(act)
        fun goTo(a: Act) {
            val open = Campaign.chapters.lastOrNull { it.act == a && Campaign.isChapterOpen(it, beaten) }
            onPickChapter((open ?: Campaign.chapters.first { it.act == a }).number)
        }
        val prevAct = acts.getOrNull(actIndex - 1)
        val nextAct = acts.getOrNull(actIndex + 1)
        val swipe = with(density) { 72.dp.toPx() }
        Canvas(
            Modifier.offset(y = top).width(chartW).height(chartH - top).pointerInput(act, beaten) {
                var dx = 0f
                detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = {
                    if (dx < -swipe) nextAct?.let(::goTo) else if (dx > swipe) prevAct?.let(::goTo)
                }) { _, d -> dx += d }
            },
        ) { drawChart(sx, sy, clock * 60_000f, act, chapters.size) }

        // Header.
        Row(
            Modifier.width(chartW).onSizeChanged { headerPx = it.height }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Back to the title screen: a big round button, easy to hit.
            Box(
                Modifier.padding(end = 12.dp).size(48.dp).background(Palette.NightHigh, CircleShape).border(1.5.dp, Palette.Gold.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClickLabel = "Main menu", onClick = onTitle)
                    .semantics { contentDescription = "Main menu" },
                contentAlignment = Alignment.Center,
            ) { Canvas(Modifier.size(22.dp)) { drawHomeIcon(Palette.Gold) } }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (acts.size > 1) ActArrow(left = true, target = prevAct, onGo = ::goTo)
                    Text("ACT ${roman(act.number)} · ${act.title.uppercase()}", color = Palette.GoldPale, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, maxLines = 1)
                    if (acts.size > 1) ActArrow(left = false, target = nextAct, onGo = ::goTo)
                }
                Text("Wren's Star Chart", fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Palette.GoldPale)
                Text("✦ ${progress.relit.size} relit  ◆ ${progress.mastered.size} mastered  ·  Lv ${Levels.levelFor(history.xp)}", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "Codex", color = Palette.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                modifier = Modifier.height(44.dp).background(Palette.NightHigh, RoundedCornerShape(22.dp)).border(1.dp, Palette.Gold.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onCodex).padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        // The chapters.
        chapters.forEachIndexed { i, c ->
            val p = at(i.coerceAtMost(NODES.lastIndex))
            val open = Campaign.isChapterOpen(c, beaten)
            val relit = Campaign.isRelit(c, beaten)
            val isCurrent = c == current
            val isPicked = c == selected
            val right = NODES[i.coerceAtMost(NODES.lastIndex)].first < 200f
            val nodeX = with(density) { (p.x).toDp() }
            val nodeY = with(density) { (p.y).toDp() }
            Box(Modifier.offset(x = nodeX - 22.dp, y = nodeY - 22.dp).size(44.dp).alpha(if (open) 1f else 0.5f)) {
                if (isCurrent) Box(Modifier.offset((-6).dp, (-6).dp).size(56.dp).graphicsLayer { val s = 1f + 0.12f * halo; scaleX = s; scaleY = s; alpha = 0.9f - 0.6f * halo }.border(2.dp, Palette.Gold, CircleShape))
                Box(
                    Modifier.fillMaxSize()
                        .then(if (isPicked) Modifier.border(3.dp, Palette.GoldPale, CircleShape) else if (!isCurrent) Modifier.border(1.5.dp, Palette.Mist.copy(alpha = 0.45f), CircleShape) else Modifier)
                        .padding(if (isPicked) 3.dp else 0.dp)
                        .background(when { isCurrent -> Palette.Gold; relit -> Palette.Mint; isPicked -> Palette.Dusk; else -> Palette.NightHigh }, CircleShape)
                        .clickable { onPickChapter(c.number) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (open) c.number.toString() else "?", color = if (isCurrent || relit) Palette.Ink else Palette.Mist, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            if (c.number in progress.mastered) Text(
                "◆", color = Palette.Gold, fontSize = 14.sp,
                modifier = Modifier.offset(nodeX + 9.dp, nodeY + 6.dp).background(Palette.Night, CircleShape).padding(horizontal = 3.dp),
            )
            if (open) Text(
                c.title, color = if (isCurrent || isPicked) Palette.GoldPale else Palette.Mist, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 13.sp,
                textAlign = if (right) TextAlign.Start else TextAlign.End, maxLines = 2,
                modifier = Modifier.width(78.dp).offset(x = if (right) nodeX + 28.dp else nodeX - 106.dp, y = nodeY - 14.dp).alpha(if (open) 1f else 0.5f),
            )
        }
        // Wren's pin on the chapter she's in.
        val ci = chapters.indexOf(current)
        if (ci >= 0) {
            val p = at(ci.coerceAtMost(NODES.lastIndex))
            Canvas(Modifier.offset { IntOffset((p.x - 13.dp.toPx()).roundToInt(), (p.y - 60.dp.toPx() - hop * 5.dp.toPx()).roundToInt()) }.size(26.dp, 32.dp)) {
                val u = size.width / 26f
                val pin = Path().apply { moveTo(13 * u, 31 * u); lineTo(3 * u, 14 * u); arcTo(androidx.compose.ui.geometry.Rect(3 * u, 1 * u, 23 * u, 21 * u), 154f, 232f, false); close() }
                drawPath(pin, Color(0xFF2E3F8F)); drawPath(pin, Palette.Gold, style = Stroke(1.5f * u))
                drawCircle(Color(0xFFF4D3B8), radius = 5.5f * u, center = Offset(13 * u, 11 * u))
                drawPath(Path().apply { moveTo(7 * u, 11 * u); quadraticTo(8 * u, 4 * u, 13 * u, 4 * u); quadraticTo(18 * u, 4 * u, 19 * u, 11 * u); quadraticTo(16 * u, 7 * u, 13 * u, 7 * u); quadraticTo(10 * u, 7 * u, 7 * u, 11 * u); close() }, Color(0xFF24337A))
            }
        }

        ChapterSheet(
            chapter = selected, history = history, beaten = beaten, paused = paused, onArea = onArea, onResume = onResume,
            wide = wide,
            modifier = if (wide) Modifier.align(Alignment.TopEnd).width(SIDE_SHEET).fillMaxHeight()
                else Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = maxHeight * 0.5f).onSizeChanged { sheetPx = it.height },
        )
    }
}

private val SIDE_SHEET = 380.dp

/** A round arrow beside the act's name, to the act before or after; faded where there is none. */
@Composable
private fun ActArrow(left: Boolean, target: Act?, onGo: (Act) -> Unit) {
    val on = target != null
    Box(
        Modifier.size(34.dp).alpha(if (on) 1f else 0.35f).background(Palette.NightHigh, CircleShape).border(1.5.dp, Palette.Gold.copy(alpha = if (on) 0.7f else 0.3f), CircleShape)
            .clickable(enabled = on, onClickLabel = target?.let { "Act ${roman(it.number)}" }) { target?.let(onGo) }
            .semantics { contentDescription = if (left) "Previous act" else "Next act" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(14.dp)) {
            val w = size.width; val h = size.height
            val path = if (left) Path().apply { moveTo(w * 0.65f, h * 0.15f); lineTo(w * 0.3f, h * 0.5f); lineTo(w * 0.65f, h * 0.85f) }
                else Path().apply { moveTo(w * 0.35f, h * 0.15f); lineTo(w * 0.7f, h * 0.5f); lineTo(w * 0.35f, h * 0.85f) }
            drawPath(path, Palette.Gold, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

private fun roman(n: Int) = listOf("", "I", "II", "III", "IV")[n.coerceIn(0, 4)]

/** A small house: the way back to the title screen. */
private fun DrawScope.drawHomeIcon(color: Color) {
    val w = size.width; val h = size.height
    val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    drawPath(Path().apply { moveTo(w * 0.1f, h * 0.5f); lineTo(w * 0.5f, h * 0.14f); lineTo(w * 0.9f, h * 0.5f) }, color, style = stroke)
    drawPath(Path().apply { moveTo(w * 0.22f, h * 0.42f); lineTo(w * 0.22f, h * 0.88f); lineTo(w * 0.78f, h * 0.88f); lineTo(w * 0.78f, h * 0.42f) }, color, style = stroke)
    drawRect(color, topLeft = Offset(w * 0.42f, h * 0.6f), size = Size(w * 0.16f, h * 0.28f))
}

/** The chart itself: a night gradient, the chart's rings and rays, stars, drifting cloud, the shore, the path and landmarks. */
private fun DrawScope.drawChart(sx: Float, sy: Float, t: Float, act: Act, count: Int) {
    drawRect(Brush.radialGradient(listOf(Palette.Dusk, Palette.Night), center = Offset(size.width * 0.5f, size.height * 0.9f), radius = size.maxDimension * 0.9f))
    val c = Offset(195 * sx, 640 * sy)
    listOf(180f, 300f, 420f, 540f).forEach { r -> drawCircle(Palette.Gold.copy(alpha = 0.09f), radius = r * sx, center = c, style = Stroke(1.dp.toPx())) }
    listOf(-60f to 40f, 80f to 0f, 195f to 0f, 310f to 0f, 450f to 40f).forEach { (x, y) -> drawLine(Palette.Gold.copy(alpha = 0.09f), c, Offset(x * sx, y * sy), 1.dp.toPx()) }
    listOf(Triple(30f, 110f, 3000f), Triple(356f, 90f, 2400f), Triple(270f, 130f, 3600f), Triple(60f, 230f, 2800f), Triple(352f, 300f, 3300f), Triple(160f, 200f, 2200f), Triple(30f, 420f, 3900f), Triple(365f, 470f, 2600f)).forEachIndexed { i, (x, y, d) ->
        val a = 0.2f + 0.8f * (0.5f + 0.5f * sin((t / d + i * 0.37f) * 6.283f))
        drawCircle(Palette.GoldPale.copy(alpha = a), radius = 1.3f * sx, center = Offset(x * sx, y * sy))
    }
    listOf(Triple(180f, 46f, 38_000f), Triple(330f, 60f, 52_000f)).forEach { (y, rx, d) ->
        val x = -40f + ((t % d) / d) * 460f
        drawOval(Palette.Mist.copy(alpha = 0.22f), topLeft = Offset((x - rx) * sx, (y - 9) * sy), size = Size(rx * 2 * sx, 18 * sy))
    }
    val hills = Path().apply { moveTo(0f, 548 * sy); cubicTo(60 * sx, 528 * sy, 110 * sx, 556 * sy, 170 * sx, 540 * sy); cubicTo(230 * sx, 524 * sy, 290 * sx, 524 * sy, 390 * sx, 546 * sy); lineTo(390 * sx, 600 * sy); lineTo(0f, 600 * sy); close() }
    drawPath(hills, Color(0xFF1D1F45))
    val shore = Path().apply { moveTo(0f, 566 * sy); cubicTo(70 * sx, 556 * sy, 140 * sx, 572 * sy, 220 * sx, 562 * sy); cubicTo(300 * sx, 552 * sy, 330 * sx, 556 * sy, 390 * sx, 566 * sy); lineTo(390 * sx, 600 * sy); lineTo(0f, 600 * sy); close() }
    drawPath(shore, Color(0xFF2A2E66))
    val path = Path().apply { NODES.take(count.coerceIn(1, NODES.size)).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * sx, y * sy) else lineTo(x * sx, y * sy) } }
    drawPath(path, Palette.Gold.copy(alpha = 0.45f), style = Stroke(1.5f.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))))
    if (act != Act.DUSK) return
    // Landmarks of Act I: the shore's wave, the old mill, the lighthouse, the owlery's peaks and the Dusk Gate.
    val mist = Palette.Mist.copy(alpha = 0.5f)
    translate(14 * sx, 530 * sy) {
        drawPath(Path().apply { moveTo(0f, 14 * sy); quadraticTo(14 * sx, 4 * sy, 28 * sx, 14 * sy) }, Palette.Teal.copy(alpha = 0.6f), style = Stroke(1.5f.dp.toPx()))
        drawCircle(Palette.Teal.copy(alpha = 0.4f + 0.6f * (0.5f + 0.5f * sin(t / 2400f * 6.283f))), radius = 1.6f * sx, center = Offset(10 * sx, 20 * sy))
    }
    translate(272 * sx, 392 * sy) {
        drawRect(mist, topLeft = Offset(-7 * sx, 0f), size = Size(14 * sx, 14 * sy), style = Stroke(1.5f.dp.toPx()))
        rotate((t / 9000f * 360f) % 360f, pivot = Offset.Zero) {
            drawLine(mist, Offset(0f, -12 * sx), Offset(0f, 12 * sx), 1.5f.dp.toPx()); drawLine(mist, Offset(-12 * sx, 0f), Offset(12 * sx, 0f), 1.5f.dp.toPx())
        }
    }
    translate(148 * sx, 238 * sy) {
        drawPath(Path().apply { moveTo(-4 * sx, 22 * sy); lineTo(4 * sx, 22 * sy); lineTo(2 * sx, 0f); lineTo(-2 * sx, 0f); close() }, Color(0xFF3A3F6E))
        drawRect(Palette.Gold, topLeft = Offset(-3 * sx, -5 * sy), size = Size(6 * sx, 6 * sy))
        val swing = 30f * sin(t / 6000f * 6.283f)
        rotate(swing, pivot = Offset(0f, -2 * sy)) {
            drawPath(Path().apply { moveTo(0f, -2 * sy); lineTo(70 * sx, -14 * sy); lineTo(70 * sx, 10 * sy); close() },
                Brush.horizontalGradient(listOf(Palette.GoldPale.copy(alpha = 0.45f), Color.Transparent), startX = 0f, endX = 70 * sx))
        }
    }
    translate(338 * sx, 214 * sy) {
        val m = Palette.Mist.copy(alpha = 0.45f)
        drawPath(Path().apply { moveTo(0f, 18 * sy); lineTo(8 * sx, 0f); lineTo(16 * sx, 18 * sy); close() }, m)
        drawPath(Path().apply { moveTo(10 * sx, 18 * sy); lineTo(20 * sx, -4 * sy); lineTo(30 * sx, 18 * sy); close() }, m)
    }
    translate(60 * sx, 104 * sy) {
        val st = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
        drawPath(Path().apply { moveTo(0f, 22 * sy); lineTo(0f, 6 * sy); quadraticTo(18 * sx, -8 * sy, 36 * sx, 6 * sy); lineTo(36 * sx, 22 * sy) }, mist, style = st)
        drawPath(Path().apply { moveTo(10 * sx, 22 * sy); lineTo(10 * sx, 12 * sy); quadraticTo(18 * sx, 4 * sy, 26 * sx, 12 * sy); lineTo(26 * sx, 22 * sy) }, mist, style = st)
    }
}

/** The chapter picked on the chart: where Wren stands in it as one strip of stops, its bonus words, and the way on. */
@Composable
private fun ChapterSheet(chapter: Chapter, history: ExpeditionHistory, beaten: Set<String>, paused: PausedBattle?, onArea: (Int) -> Unit, onResume: () -> Unit, wide: Boolean, modifier: Modifier) {
    val open = Campaign.isChapterOpen(chapter, beaten)
    val required = Campaign.required(chapter)
    val cleared = required.count { it.id in beaten }
    var recordsOpen by remember(chapter.number) { mutableStateOf(false) }
    if (recordsOpen) AreaDetails(chapter, history) { recordsOpen = false }
    val pausedHere = paused?.takeIf { p -> chapter.battles.any { it.id == p.state.enemy.id } }
    val known: (EnemyDef) -> Boolean = { e -> e.id in history.stats.seen || e.id in beaten || e.id == pausedHere?.state?.enemy?.id }
    val sheetShape = if (wide) RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    Column(
        modifier
            .background(Palette.NightHigh, sheetShape)
            .border(1.5.dp, Palette.Gold.copy(alpha = 0.45f), sheetShape)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(if (wide) WindowInsetsSides.Vertical + WindowInsetsSides.End else WindowInsetsSides.Bottom))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (wide) 14.dp else 10.dp, if (wide) Alignment.CenterVertically else Alignment.Top),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).background(if (open) Palette.Gold else Palette.Night, CircleShape).border(1.5.dp, Palette.Mist.copy(alpha = if (open) 0f else .3f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(if (open) chapter.number.toString() else "?", color = if (open) Palette.Ink else Palette.Mist, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "CHAPTER ${chapter.number}" + when {
                        chapter.number in history.progress.mastered -> "  ·  ✦ RELIT  ◆ MASTERED"
                        chapter.number in history.progress.relit -> "  ·  ✦ RELIT"
                        else -> ""
                    },
                    color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp, maxLines = 1,
                )
                Text(if (open) chapter.title else "Uncharted", fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 23.sp,
                    color = if (open) Palette.GoldPale else Palette.Mist, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (open) Column(horizontalAlignment = Alignment.End, modifier = Modifier.heightIn(min = 44.dp).clickable { recordsOpen = true }.padding(start = 8.dp, top = 2.dp, bottom = 2.dp)) {
                Text("$cleared of ${required.size}", color = if (cleared == required.size) Palette.Mint else Palette.GoldPale, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                Text("Records ›", color = Palette.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (open) {
            chapter.theme?.let { theme ->
                Row(Modifier.holdForInfo(card = { InfoText.theme(theme) })) {
                    Text("Bonus words  ", color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Text(theme.label, color = Color(0xFFFF9AA5), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            } ?: if (chapter.setPiece) Text("A special trial awaits.", color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) else Unit
            val threats = remember(chapter.number) { com.starwright.game.ui.chapterThreats(chapter) }
            ThreatRow(threats)
            // Large text can outgrow the sheet: the strip scrolls, the way on stays in reach.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                ProgressStrip(chapter, stopStates(chapter, beaten, pausedHere?.state?.enemy?.id), known, labels = true)
            }
            if (pausedHere != null) Text("Restart area", color = Palette.Rose, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.heightIn(min = 40.dp).clickable { onArea(chapter.number) }.padding(horizontal = 6.dp, vertical = 10.dp))
            val label = when {
                pausedHere != null -> "Resume · ${pausedHere.state.enemy.name} · turn ${pausedHere.state.turn}"
                cleared == required.size -> "Replay area"
                else -> "Prepare for area"
            }
            Box(
                Modifier.fillMaxWidth().height(52.dp).background(Palette.Gold, RoundedCornerShape(26.dp))
                    .clickable { if (pausedHere != null) onResume() else onArea(chapter.number) },
                contentAlignment = Alignment.Center,
            ) { Text(label, color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 12.dp)) }
        } else {
            val prev = Campaign.chapters.getOrNull(Campaign.chapters.indexOf(chapter) - 1)
            val prevName = prev?.takeIf { Campaign.isChapterOpen(it, beaten) }?.title ?: "the chapter before"
            Text(
                "Still dark on Wren's chart. Clear $prevName to light the way here.",
                color = Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp,
                modifier = Modifier.fillMaxWidth().background(Palette.Night, RoundedCornerShape(14.dp)).padding(14.dp),
            )
        }
    }
}
