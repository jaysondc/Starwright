package com.starwright.game.ui.map

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.*
import com.starwright.game.ui.PausedBattle
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun StarChart(
    beaten: Set<String>,
    shownChapter: Int,
    newlyLit: Int?,
    onRevealed: () -> Unit,
    history: ExpeditionHistory,
    paused: PausedBattle?,
    onPickChapter: (Int) -> Unit,
    onArea: (Int) -> Unit,
    onResume: () -> Unit,
    onCodex: () -> Unit,
    onTitle: () -> Unit,
) {
    val current = remember(beaten) { Campaign.latestOpen(beaten).number }
    val progress = history.progress
    val reveal = remember { newlyLit?.takeIf { it in progress.relit && current in it..it + 1 } }
    var preview by remember { mutableStateOf(false) }
    val selected = Campaign.chapter(shownChapter.coerceIn(1, minOf(30, current + 1)))!!
    BoxWithConstraints(Modifier.fillMaxSize().background(Palette.Night).safeDrawingPadding()) {
        val wide = maxWidth >= 740.dp
        val panel = 400.dp
        val initial = remember { if (reveal != null) current else minOf(current, shownChapter) }
        var focus by remember { mutableIntStateOf(initial) }
        val jumps = remember { kotlinx.coroutines.channels.Channel<Int>(kotlinx.coroutines.channels.Channel.CONFLATED) }
        fun jump(n: Int) { jumps.trySend(n) }
        fun pick(n: Int) {
            onPickChapter(n)
            preview = true
            jump(n)
        }
        BackHandler(enabled = preview) { preview = false }
        val header: @Composable () -> Unit = {
            Header(current, focus, progress.relit, onTitle, onCodex) {
                preview = false
                onPickChapter(it)
                jump(it)
            }
        }
        val sheet: @Composable (Modifier) -> Unit = { modifier ->
            key(selected.number) {
                ChapterSheet(selected, history, beaten, paused, onArea, onResume, wide, modifier) { pick(current) }
            }
        }
        Column(if (wide) Modifier.fillMaxSize().padding(end = panel) else Modifier.fillMaxSize()) {
            if (!wide) header()
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                val density = LocalDensity.current.density
                val scale = (maxWidth.value / 390f).coerceIn(.8f, 1.25f).coerceAtLeast(maxWidth.value / 910)
                val unit = density * scale
                val height = maxHeight.value / scale
                fun target(n: Int) = ((nodeY(n) - height * .52f) * unit).roundToInt()
                    .coerceIn(0, ((5020 - height) * unit).roundToInt().coerceAtLeast(0))
                val scroll = remember(unit, height) { ScrollState(target(initial)) }
                LaunchedEffect(scroll) {
                    for (n in jumps) kotlinx.coroutines.coroutineScope {
                        launch { scroll.animateScrollTo(target(n)) }
                    }
                }
                LaunchedEffect(scroll) {
                    snapshotFlow { ((4748 - scroll.value / unit - height * .52f) / 150).roundToInt() + 1 }
                        .collect { focus = it.coerceIn(1, current) }
                }
                World(current, progress.relit, reveal, { scroll.value / unit }, height, scale, onRevealed)
                // The world behind follows the scroll, not the stretch at its ends, so the markers mustn't stretch either.
                Box(Modifier.fillMaxSize().verticalScroll(scroll, overscrollEffect = null)) {
                    Box(Modifier.fillMaxWidth().height((5020 * scale).dp)) {
                        Campaign.chapters.take(current + 1).forEach { c ->
                            Marker(c, c.number > current, c.number in progress.relit, c.number in progress.mastered, scale) { pick(c.number) }
                        }
                    }
                }
                val lost by remember(scroll) {
                    derivedStateOf { nodeY(current) - scroll.value / unit !in -420f..(height + 420f) }
                }
                if (lost) Text("Find Wren", Modifier.align(Alignment.BottomCenter).padding(16.dp)
                    .background(Palette.Gold, CircleShape).clickable { jump(current) }.padding(18.dp, 12.dp),
                    color = Palette.Ink, fontWeight = FontWeight.Bold)
            }
        }
        if (wide) {
            Column(Modifier.align(Alignment.TopEnd).width(panel).fillMaxHeight()) {
                header()
                sheet(Modifier.weight(1f).fillMaxWidth())
            }
        } else if (preview) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .48f)).clickable { preview = false })
            sheet(Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = maxHeight * .82f))
        }
    }
}

@Composable
private fun Header(current: Int, focus: Int, lit: Set<Int>, back: () -> Unit, codex: () -> Unit, go: (Int) -> Unit) {
    Column(Modifier.background(Palette.NightHigh).padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(44.dp).background(Palette.Dusk, CircleShape).clickable(onClickLabel = "Main menu", onClick = back),
                contentAlignment = Alignment.Center) { Text("‹", color = Palette.GoldPale, fontSize = 28.sp) }
            Text("Star Chart", Modifier.weight(1f), fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, color = Palette.GoldPale, fontSize = 22.sp)
            Text("Codex", Modifier.clickable(onClick = codex).padding(vertical = 10.dp), color = Palette.Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Column(horizontalAlignment = Alignment.End) {
                Text("${lit.size} of 30 lit", color = Palette.GoldPale, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.width(80.dp).height(6.dp).background(Palette.Night, CircleShape)) {
                    Box(Modifier.fillMaxWidth(lit.size / 30f).fillMaxHeight().background(Palette.Gold, CircleShape))
                }
            }
        }
        Row(Modifier.background(Palette.Night, CircleShape).padding(4.dp)) {
            listOf("Dusk", "Midnight", "Dawn").forEachIndexed { i, title ->
                val range = (10 * i + 1)..(10 * i + 10)
                val open = current >= range.first
                Column(Modifier.weight(1f).background(if (focus in range) Palette.Dusk else Color.Transparent, CircleShape)
                    .clickable(enabled = open) { go(minOf(current, range.last)) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (open) title else "?", color = if (open) Palette.GoldPale else Palette.Mist, fontSize = 15.sp, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold)
                    Text(if (open) "${lit.count { it in range }} of 10" else "Still dark", color = Palette.Mist, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun Hero(chapter: Chapter, lit: Boolean) {
    val context = LocalContext.current
    val picture by produceState<ImageBitmap?>(null, chapter.number) {
        value = withContext(Dispatchers.IO) {
            context.assets.open("pictures/region_${chapter.number}.jpg").use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }
    }
    Box(Modifier.fillMaxWidth().aspectRatio(2.25f).clip(RoundedCornerShape(16.dp)).background(Palette.Night)) {
        picture?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (!lit) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f)))
    }
}

/** The chapter picked on the chart: where Wren stands in it as one strip of stops, its bonus words, and the way on. */
@Composable
private fun ChapterSheet(chapter: Chapter, history: ExpeditionHistory, beaten: Set<String>, paused: PausedBattle?, onArea: (Int) -> Unit, onResume: () -> Unit, wide: Boolean, modifier: Modifier, goToCurrent: () -> Unit) {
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (wide) 14.dp else 10.dp, if (wide) Alignment.CenterVertically else Alignment.Top),
    ) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (open) Hero(chapter, chapter.number in history.progress.relit)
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
                    Text(if (open) chapter.title else "Still dark on Wren's chart", fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 23.sp,
                        color = if (open) Palette.GoldPale else Palette.Mist, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (open) Column(horizontalAlignment = Alignment.End, modifier = Modifier.heightIn(min = 44.dp).clickable { recordsOpen = true }.padding(start = 8.dp, top = 2.dp, bottom = 2.dp)) {
                    Text("$cleared of ${required.size}", color = if (cleared == required.size) Palette.Mint else Palette.GoldPale, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                    Text("Records ›", color = Palette.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (open) {
                Text(chapter.subtitle, color = Palette.Mist, fontSize = 14.sp)
                chapter.theme?.let { theme ->
                    Row(Modifier.holdForInfo(card = { InfoText.theme(theme) })) {
                        Text("Bonus words  ", color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Text(theme.label, color = Color(0xFFFF9AA5), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } ?: if (chapter.setPiece) Text("A special trial awaits.", color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) else Unit
                val threats = remember(chapter.number) { com.starwright.game.ui.chapterThreats(chapter) }
                ThreatRow(threats)
                ProgressStrip(chapter, stopStates(chapter, beaten, pausedHere?.state?.enemy?.id), known, labels = true)
            }
        }
        if (open) {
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
                "The Hollow's smoke is sitting on this one. Relight $prevName and it will pull back.",
                color = Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp,
                modifier = Modifier.fillMaxWidth().background(Palette.Night, RoundedCornerShape(14.dp)).padding(14.dp),
            )
            Box(Modifier.fillMaxWidth().height(52.dp).background(Palette.Gold, CircleShape).clickable(onClick = goToCurrent),
                contentAlignment = Alignment.Center) {
                Text("Go to $prevName", color = Palette.Ink, fontWeight = FontWeight.Bold)
            }
        }
    }
}
