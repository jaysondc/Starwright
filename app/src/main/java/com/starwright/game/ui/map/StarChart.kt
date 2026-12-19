package com.starwright.game.ui.map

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.starwright.game.ui.theme.CellLabel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
// Two inward-facing labels per bend leave a clear lane even on a 320dp cover display.
private val NODES = listOf(
    52f to 530f, 332f to 500f, 326f to 424f, 64f to 396f,
    58f to 322f, 336f to 296f, 330f to 220f, 62f to 194f,
    54f to 120f, 332f to 106f,
)

private enum class Mark { DONE, NOW, AHEAD, LOCKED }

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

    BoxWithConstraints(Modifier.fillMaxSize().background(Palette.Night).safeDrawingPadding()) {
        // The chart and chapter details share a page. A long path must not consume the action.
        val chartH = maxOf(510.dp, maxHeight - 340.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(chartH + 54.dp)) {
                val chartWidth = this@BoxWithConstraints.maxWidth
                val sx = with(density) { chartWidth.toPx() } / 390f
                val sy = with(density) { chartH.toPx() } / 600f
                fun at(i: Int) = NODES[i].let { (x, y) -> Offset(x * sx, y * sy + with(density) { 54.dp.toPx() }) }

                Canvas(Modifier.fillMaxWidth().offset(y = 54.dp).height(chartH)) { drawChart(sx, sy, clock * 60_000f, act, chapters.size) }

                // Header.
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(horizontal = 16.dp, vertical = 10.dp),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            fun chapterAt(delta: Int) = acts.getOrNull(acts.indexOf(act) + delta)?.let { a ->
                                Campaign.chapters.lastOrNull { it.act == a && Campaign.isChapterOpen(it, beaten) }
                            }
                            val prev = chapterAt(-1)
                            val next = chapterAt(1)
                            Box(Modifier.size(48.dp).clickable(enabled = prev != null, onClickLabel = "Previous act") {
                                prev?.let { onPickChapter(it.number) }
                            }, contentAlignment = Alignment.Center) { CellLabel("‹", if (prev != null) Palette.Gold else Palette.Mist, size = 24) }
                            CellLabel("Act ${roman(act.number)} · ${act.title}", Palette.GoldPale, Modifier.weight(1f).height(48.dp), lines = 2)
                            Box(Modifier.size(48.dp).clickable(enabled = next != null, onClickLabel = "Next act") {
                                next?.let { onPickChapter(it.number) }
                            }, contentAlignment = Alignment.Center) { CellLabel("›", if (next != null) Palette.Gold else Palette.Mist, size = 24) }
                        }
                        CellLabel("Wren's Star Chart", Palette.GoldPale, Modifier.fillMaxWidth().height(30.dp), size = 23)
                        CellLabel("✦ ${progress.relit.size} relit  ◆ ${progress.mastered.size} mastered  ·  Lv ${Levels.levelFor(history.xp)}",
                            Palette.Mist, Modifier.fillMaxWidth().height(20.dp), size = 12)
                    }
                    Box(Modifier.size(65.dp, 48.dp).background(Palette.NightHigh, RoundedCornerShape(22.dp))
                        .clickable(onClick = onCodex), contentAlignment = Alignment.Center) { CellLabel("Codex", Palette.Gold) }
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
                    Box(Modifier.offset(x = nodeX - 24.dp, y = nodeY - 24.dp).size(48.dp).alpha(if (open) 1f else 0.5f)) {
                        if (isCurrent) Box(Modifier.offset((-6).dp, (-6).dp).size(56.dp).graphicsLayer { val s = 1f + 0.12f * halo; scaleX = s; scaleY = s; alpha = 0.9f - 0.6f * halo }.border(2.dp, Palette.Gold, CircleShape))
                        Box(
                            Modifier.fillMaxSize()
                                .then(if (isPicked) Modifier.border(3.dp, Palette.GoldPale, CircleShape) else if (!isCurrent) Modifier.border(1.5.dp, Palette.Mist.copy(alpha = 0.45f), CircleShape) else Modifier)
                                .clickable { onPickChapter(c.number) }
                                .padding(if (isPicked) 3.dp else 0.dp)
                                .background(when { isCurrent -> Palette.Gold; relit -> Palette.Mint; isPicked -> Palette.Dusk; else -> Palette.NightHigh }, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(c.number.toString(), color = if (isCurrent || relit) Palette.Ink else Palette.Mist, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                    if (c.number in progress.mastered) Text(
                        "◆", color = Palette.Gold, fontSize = 14.sp,
                        modifier = Modifier.offset(nodeX + 9.dp, nodeY + 6.dp).background(Palette.Night, CircleShape).padding(horizontal = 3.dp),
                    )
                    val labelWidth = minOf(124.dp, chartWidth / 3 - 28.dp)
                    CellLabel(c.title, if (isCurrent || isPicked) Palette.GoldPale else Palette.Mist,
                        Modifier.offset(x = if (right) nodeX + 28.dp else nodeX - 28.dp - labelWidth, y = nodeY - 16.dp)
                            .size(labelWidth, 32.dp).background(Palette.Night.copy(alpha = .87f), RoundedCornerShape(10.dp)).alpha(if (open) 1f else 0.85f), lines = 2, size = 12)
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

            }
            ChapterSheet(
                chapter = selected, history = history, beaten = beaten, paused = paused, onArea = onArea, onResume = onResume,
                modifier = Modifier.fillMaxWidth(),
            )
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
    listOf(-60f to 40f, 80f to 0f, 195f to 0f, 310f to 0f, 450f to 40f).forEach { (x, y) -> drawLine(Palette.Gold.copy(alpha = 0.09f), c, Offset(x * sx, y * sy + with(density) { 54.dp.toPx() }), 1.dp.toPx()) }
    listOf(Triple(30f, 110f, 3000f), Triple(356f, 90f, 2400f), Triple(270f, 130f, 3600f), Triple(60f, 230f, 2800f), Triple(352f, 300f, 3300f), Triple(160f, 200f, 2200f), Triple(30f, 420f, 3900f), Triple(365f, 470f, 2600f)).forEachIndexed { i, (x, y, d) ->
        val a = 0.2f + 0.8f * (0.5f + 0.5f * sin((t / d + i * 0.37f) * 6.283f))
        drawCircle(Palette.GoldPale.copy(alpha = a), radius = 1.3f * sx, center = Offset(x * sx, y * sy + with(density) { 54.dp.toPx() }))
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

/** The chapter picked on the chart: its fights in order, its bonus words, and the way on. */
@Composable
private fun ChapterSheet(chapter: Chapter, history: ExpeditionHistory, beaten: Set<String>, paused: PausedBattle?, onArea: (Int) -> Unit, onResume: () -> Unit, modifier: Modifier) {
    val open = Campaign.isChapterOpen(chapter, beaten)
    val required = Campaign.required(chapter)
    val cleared = required.count { it.id in beaten }
    var recordsOpen by remember(chapter.number) { mutableStateOf(false) }
    if (recordsOpen) AreaDetails(chapter, history) { recordsOpen = false }
    val pausedHere = paused?.takeIf { p -> chapter.battles.any { it.id == p.state.enemy.id } }
    Column(
        modifier
            .background(Palette.NightHigh, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .border(1.5.dp, Palette.Gold.copy(alpha = 0.45f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("CHAPTER ${chapter.number}", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
                Text(chapter.title, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Palette.GoldPale, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.clickable { recordsOpen = true }.heightIn(min = 48.dp).padding(4.dp)) {
                Text(when {
                    chapter.number in history.progress.mastered -> "✦ Relit  ◆ Mastered"
                    chapter.number in history.progress.relit -> "✦ Relit  ◇"
                    open -> "Unlit  ◇"
                    else -> "Locked"
                }, color = if (open) Palette.Mint else Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Records ›", color = Palette.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        chapter.theme?.let { theme ->
            Row(Modifier.holdForInfo(card = { InfoText.theme(theme) }).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Bonus words: ", color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                Text(theme.label, color = Color(0xFFFF9AA5), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        } ?: if (chapter.setPiece) Text("A special trial awaits.", color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) else Unit
        if (open) {
            Text("${required.size} required" + (if (chapter.battles.any { it.role == Role.ELITE }) " · ◆ optional elite" else "") +
                " · Hold a foe for details", color = Palette.Mist, fontSize = 12.sp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                chapter.battles.chunked(if (chapter.battles.size in 6..8) 4 else 5).forEach { group ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        group.forEach { e -> FightDot(chapter.battles.indexOf(e), e, beaten, paused, Modifier.weight(1f)) }
                    }
                }
            }
            if (pausedHere != null) {
                Text("Restart area", color = Palette.Rose,
                    modifier = Modifier.clickable { onArea(chapter.number) }.heightIn(min = 48.dp).padding(6.dp))
            }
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
            Text(
                "Still dark on Wren's chart. Clear ${prev?.title ?: "the chapter before"} to light the way here.",
                color = Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp,
                modifier = Modifier.fillMaxWidth().background(Palette.Night, RoundedCornerShape(14.dp)).padding(14.dp),
            )
        }
    }
}

@Composable
private fun FightDot(place: Int, e: EnemyDef, beaten: Set<String>, paused: PausedBattle?, modifier: Modifier) {
    val index = Campaign.indexOf(e)
    val done = e.id in beaten
    val now = if (paused != null) paused.index == index else !done && place == 0
    val mark = when { now -> Mark.NOW; done -> Mark.DONE; else -> Mark.AHEAD }
    val elite = e.role == Role.ELITE
    Column(modifier.holdForInfo(card = { InfoText.enemy(e) }), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.size(48.dp)
                .then(when { now -> Modifier.border(3.dp, Palette.GoldPale, CircleShape); e.boss -> Modifier.border(2.dp, Palette.Rose, CircleShape); elite -> Modifier.border(2.dp, Color(0xFFFF9AA5), CircleShape); else -> Modifier })
                .padding(if (now) 3.dp else 0.dp)
                .background(when (mark) { Mark.DONE -> Palette.Mint; Mark.NOW -> Palette.Gold; else -> Palette.Dusk }, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                when { done -> "✓"; e.boss -> "Boss"; elite -> "◆"; e.role == Role.MID_BOSS -> "Mid"; else -> (place + 1).toString() },
                color = if (mark == Mark.DONE || mark == Mark.NOW) Palette.Ink else Palette.Mist,
                fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = if (e.boss && !done) 11.sp else 13.sp,
            )
        }
        Text(
            e.name.removePrefix("The "), color = if (mark == Mark.AHEAD || mark == Mark.LOCKED) Palette.Mist else Palette.GoldPale,
            fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 11.sp, textAlign = TextAlign.Center, maxLines = 2,
        )
    }
}

