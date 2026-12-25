package com.starwright.game.ui.title

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.starwright.game.logic.EnemyDef
import com.starwright.game.ui.art.CreaturePortrait
import com.starwright.game.ui.battle.svgPath
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starwright.game.BuildConfig
import com.starwright.game.R
import com.starwright.game.logic.Act
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Chapter
import com.starwright.game.logic.Levels
import com.starwright.game.ui.GameViewModel
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.art.Camp
import com.starwright.game.ui.art.CampPose
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.sin

/**
 * How far along the campaign is, for the title screen: everything it shows (the sky, the constellations, the Hollow at
 * the edges, the shore's lanterns, the words and the buttons) follows from this.
 */
internal data class TitleProgress(
    /** Chapters whose every required star is named, in campaign order. */
    val relit: List<Chapter>,
    /** The furthest chapter open. */
    val current: Chapter,
    /** Battles won (required ones), and how many there are. */
    val named: Int,
    val total: Int,
    val started: Boolean,
) {
    val chapters: Int get() = Campaign.chapters.size
    /** 0 at the very start, 1 with every chapter relit. */
    val fraction: Float get() = if (total == 0) 0f else named / total.toFloat()
    val finished: Boolean get() = relit.size == chapters
    val act: Act get() = if (finished) Campaign.chapters.last().act else current.act

    companion object {
        fun of(beaten: Set<String>): TitleProgress {
            val required = Campaign.chapters.flatMap { Campaign.required(it) }
            val current = Campaign.latestOpen(beaten)
            return TitleProgress(
                relit = Campaign.chapters.filter { Campaign.isRelit(it, beaten) },
                current = current,
                named = required.count { it.id in beaten },
                total = required.size,
                started = beaten.isNotEmpty(),
            )
        }
    }
}

/**
 * Home: the camp under a sky that follows the campaign (sunset through Act I, midnight through Act II, then toward
 * dawn, with the Hollow's dark at the edges receding and a lantern on the shore for each relit chapter). Over it, an
 * arc of every chapter (gold once relit, the current one ringed in teal), the name and where the story stands, then
 * one gold card for the next thing to do (Begin, Continue, or Resume with the paused foe's portrait) and three round
 * buttons: Chart, Codex, Settings. In debug builds a long press on the name opens the Debug screen. Wide screens put
 * the scene on the left and everything else on the right.
 */
@Composable
fun TitleScreen(vm: GameViewModel) {
    val words by vm.words.collectAsStateWithLifecycle()
    val beaten by vm.beaten.collectAsStateWithLifecycle()
    val xp by vm.xp.collectAsStateWithLifecycle()
    val paused by vm.paused.collectAsStateWithLifecycle()
    val progress = remember(beaten, xp) { TitleProgress.of(beaten).let { it.copy(started = it.started || xp > 0) } }
    val friend by vm.campFriend.collectAsStateWithLifecycle()
    val pose = remember(vm) { CampPose.entries[vm.nextCampPose()] }
    val ready = words != null
    val tw = rememberInfiniteTransition(label = "title")
    val clock by tw.animateFloat(0f, 1f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "clock")
    val pulse by tw.animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse")
    // Where the camp's ground sits on screen, so the sky's shore lines up with it.
    var horizon by remember { mutableFloatStateOf(-1f) }
    var settings by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Palette.Night)) {
        Canvas(Modifier.fillMaxSize()) { drawTitleSky(progress, clock * 60_000f, horizon.takeIf { it > 0f } ?: (size.height * 0.8f)) }
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val wide = maxWidth > maxHeight * 1.05f
            val screenH = maxHeight
            val camp: @Composable (Modifier) -> Unit = { m ->
                Camp(pose, friend, m.onGloballyPositioned { c ->
                    // The camp's ground line is about two thirds of the way down its stage.
                    horizon = c.positionInRoot().y + c.size.height * 0.66f
                })
            }
            // A phone on its side is short: a smaller name leaves room for the buttons.
            val short = wide && screenH < 480.dp
            val words: @Composable () -> Unit = { TitleWords(vm, progress, xp, when { short -> 210.dp; !wide && screenH < 600.dp -> 230.dp; else -> 340.dp }) }
            val actions: @Composable () -> Unit = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (short) 10.dp else 18.dp)) {
                    NextCard(vm, progress, paused, ready, pulse)
                    Row(horizontalArrangement = Arrangement.spacedBy(if (wide) 22.dp else 28.dp)) {
                        RoundButton("Chart", P_CHART, enabled = ready, onClick = vm::openMap)
                        RoundButton("Codex", P_CODEX, enabled = ready) { vm.openCodex() }
                        RoundButton("Settings", P_GEAR) { settings = true }
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1.1f).fillMaxHeight().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        ChapterArc(progress, Modifier.padding(top = 10.dp).widthIn(max = 460.dp).fillMaxWidth().height(minOf(100.dp, screenH * 0.26f)))
                        Spacer(Modifier.weight(1f))
                        camp(Modifier.widthIn(max = minOf(screenH * 1.1f, 520.dp)).fillMaxWidth())
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = if (short) 6.dp else 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (short) 8.dp else 16.dp, Alignment.CenterVertically),
                    ) {
                        words()
                        actions()
                        Credits()
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    ChapterArc(progress, Modifier.padding(top = 18.dp).widthIn(max = 420.dp).fillMaxWidth().height(minOf(120.dp, screenH * 0.14f)))
                    Column(
                        Modifier.heightIn(max = screenH * 0.42f).widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) { words() }
                    // With little room the camp gives way, never the name or the buttons.
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        if (maxHeight > 56.dp) camp(Modifier.widthIn(max = minOf(screenH * 0.46f, 520.dp, maxHeight * 2f)).fillMaxWidth())
                    }
                    Box(Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(top = 8.dp, bottom = 10.dp)) { actions() }
                    Credits()
                }
            }
        }
    }
    if (settings) com.starwright.game.ui.battle.TileSettingsDialog(vm::setTileSettings, vm::replayPractice) { settings = false }
}

/** The attribution the word list's licence asks for. */
@Composable
private fun Credits() = Text(
    "Word list: ENABLE (public domain) · word types: WordNet 3.1",
    color = Palette.Mist.copy(alpha = 0.55f), fontSize = 11.sp, textAlign = TextAlign.Center,
    modifier = Modifier.padding(bottom = 6.dp),
)

/**
 * Every chapter as a point on one arc: gold and joined once relit, the current chapter ringed in teal, the rest faint.
 */
@Composable
private fun ChapterArc(p: TitleProgress, modifier: Modifier) {
    val relit = remember(p.relit) { p.relit.map { it.number }.toSet() }
    val current = if (p.finished) -1 else p.current.number
    val n = p.chapters
    Canvas(modifier.semantics { contentDescription = "${p.relit.size} of $n chapters relit" }) {
        val u = density
        val pad = 12 * u
        val pts = List(n) { i ->
            val t = if (n < 2) 0.5f else i / (n - 1f)
            val x = pad + t * (size.width - 2 * pad)
            val y = size.height - pad - (size.height - 2.4f * pad) * (1 - (2 * t - 1) * (2 * t - 1))
            Offset(x, y)
        }
        val dim = Palette.Mist.copy(alpha = 0.25f)
        for (i in 0 until n - 1) {
            val lit = (i + 1) in relit && (i + 2) in relit
            drawLine(
                if (lit) Palette.Gold else dim, pts[i], pts[i + 1], strokeWidth = (if (lit) 1.6f else 1f) * u,
                pathEffect = if (lit) null else PathEffect.dashPathEffect(floatArrayOf(3 * u, 4 * u)),
            )
        }
        pts.forEachIndexed { i, pt ->
            val number = i + 1
            when {
                number in relit -> {
                    drawCircle(Palette.Gold.copy(alpha = 0.2f), 8 * u, pt)
                    drawCircle(Color(0xFFFFE08A), 4 * u, pt)
                }
                number == current -> {
                    drawCircle(Palette.Teal, 7 * u, pt, style = Stroke(2 * u))
                    drawCircle(Palette.Teal, 3 * u, pt)
                }
                else -> drawCircle(Color(0xFF565C90), 2.6f * u, pt)
            }
        }
    }
}

/** The logo (a long press opens Debug in debug builds), where the story stands, and three chips. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun TitleWords(vm: GameViewModel, p: TitleProgress, xp: Int, logo: Dp) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val name = Modifier.then(
            if (BuildConfig.DEBUG) Modifier.combinedClickable(onClickLabel = null, onLongClickLabel = "Open Debug", onLongClick = vm::openDebug, onClick = {})
            else Modifier,
        )
        Image(
            painterResource(R.drawable.logo_starwright), contentDescription = "Starwright",
            modifier = Modifier.widthIn(max = logo).fillMaxWidth().then(name), contentScale = ContentScale.FillWidth,
        )
    }
    val line = when {
        !p.started -> "Wren can't sleep without stars to count.\nShe'll have to make some more."
        p.finished -> "Every star has its name back.\nWren is fast asleep."
        else -> "${p.current.title} · ${p.current.subtitle.replaceFirstChar { it.lowercase() }}"
    }
    Text(line, color = Palette.GoldPale, fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.ExtraBold)
    if (p.started) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Act ${roman(p.act.number)} · ${p.act.title}", Palette.Ink, fill = Palette.Teal)
            Chip("✦ ${p.relit.size} of ${p.chapters} relit", Color(0xFFFFE08A), border = Palette.Gold.copy(alpha = 0.45f))
            Chip("Lv ${Levels.levelFor(xp)}", Palette.GoldPale, border = Palette.Mist.copy(alpha = 0.3f))
        }
    }
    if (BuildConfig.DEBUG) {
        val testAct by vm.testAct.collectAsStateWithLifecycle()
        if (testAct != 0) Chip("Test save · Act $testAct", Palette.Mist, border = Palette.Mist.copy(alpha = 0.4f), onClick = vm::openDebug)
    }
}

@Composable
private fun Chip(text: String, color: Color, fill: Color = Palette.Night.copy(alpha = 0.55f), border: Color? = null, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(50)
    Text(
        text, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
        modifier = Modifier.background(fill, shape)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 11.dp, vertical = 5.dp),
    )
}

/** One gold card for the next thing to do: Begin, Continue to the chart, Resume a paused expedition (with its foe), or the chart. */
@Composable
private fun NextCard(vm: GameViewModel, p: TitleProgress, paused: com.starwright.game.ui.PausedBattle?, ready: Boolean, pulse: Float) {
    val first = Campaign.chapters.first()
    data class Next(val title: String, val sub: String?, val foe: EnemyDef?, val action: () -> Unit)
    val next = when {
        !ready -> Next("Gathering words…", null, null) {}
        paused != null -> Next("Resume", "${paused.state.enemy.name} · turn ${paused.state.turn}", paused.state.enemy, vm::resumeBattle)
        // A foe shows only while an expedition is under way (Resume, above). Otherwise the next one is fight one of a
        // fresh expedition, so the card names the chapter, not a foe.
        !p.started -> Next("Begin", "Chapter 1 · ${first.title}", null) { vm.prepareArea(1) }
        p.finished -> Next("Open the Star Chart", "Replay any chapter", null, vm::openMap)
        else -> Next("Continue", "Star Chart · Ch ${p.current.number} · ${p.current.title}", null) {
            vm.showChapter(p.current.number)
            vm.openMap()
        }
    }
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier.fillMaxWidth()
            .background(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.18f + 0.18f * pulse), Color.Transparent)), RoundedCornerShape(30.dp))
            .padding(4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .background(if (ready) BrassShadow else Palette.NightHigh, shape)
                .padding(bottom = 4.dp)
                .clip(shape)
                .background(if (ready) Palette.Gold else Palette.Dusk)
                .clickable(enabled = ready, onClick = next.action)
                .heightIn(min = 72.dp)
                .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(Palette.Ink).border(3.dp, BrassShadow, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (next.foe != null) CreaturePortrait(next.foe, Modifier.size(44.dp))
                else Canvas(Modifier.size(24.dp)) { drawPath(starPath(size.width / 2, size.height / 2, size.width / 2, size.width / 4.5f), Palette.Gold) }
            }
            Column(Modifier.weight(1f)) {
                Text(next.title, color = if (ready) Palette.Ink else Palette.Mist, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 24.sp)
                next.sub?.let { Text(it, color = Palette.Ink.copy(alpha = 0.8f), fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2) }
            }
            if (ready) Canvas(Modifier.size(22.dp)) {
                scale(size.width / 24f, pivot = Offset.Zero) {
                    drawPath(svgPath("M9 5l7 7-7 7"), Palette.Ink, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

/** A round icon button with its label underneath. */
@Composable
private fun RoundButton(label: String, icon: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled = enabled, onClick = onClick).padding(4.dp)
            .alpha(if (enabled) 1f else 0.4f),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(56.dp)) {
            Box(Modifier.matchParentSize().offset(y = 3.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape))
            Box(
                Modifier.matchParentSize().background(Palette.NightHigh, CircleShape).border(1.5.dp, Palette.Mist.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(24.dp)) {
                    scale(size.width / 24f, pivot = Offset.Zero) {
                        drawPath(svgPath(icon), Palette.GoldPale, style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }
        Text(label, color = Palette.GoldPale, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

private val BrassShadow = Color(0xFFB0831F)
private const val P_CHART = "M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3Z M9 3v15 M15 6v15"
private const val P_CODEX = "M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2Z M4 19V5 M9 8h6"
internal const val P_GEAR = "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 0 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 0 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 0 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 0 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z"

private fun roman(n: Int) = listOf("", "I", "II", "III", "IV")[n.coerceIn(0, 4)]

// ---- The sky ---------------------------------------------------------------------------------

/** Sky colors (top, middle, low, horizon) at sunset, midnight and the edge of dawn. */
private val SUNSET = listOf(Color(0xFF0B1026), Color(0xFF252D63), Color(0xFF6B4B7E), Color(0xFFE39A72))
private val MIDNIGHT = listOf(Color(0xFF050817), Color(0xFF101741), Color(0xFF1E2558), Color(0xFF3B3F7A))
private val DAWN = listOf(Color(0xFF141B45), Color(0xFF3C3F86), Color(0xFFB0789A), Color(0xFFFFC98F))

/** The sky for how far the night has turned: sunset through Act I, midnight through Act II, then toward dawn. */
private fun skyFor(p: TitleProgress): List<Color> {
    val acts = Campaign.chapters.map { it.act }.distinct()
    val done = p.relit.size.toFloat() / p.chapters
    // Within the chapters built so far, the first half turns sunset to midnight and the rest midnight to dawn.
    val night = if (acts.size <= 1) done else done * 2f
    return if (night <= 1f) SUNSET.zip(MIDNIGHT) { a, b -> lerp(a, b, night) } else MIDNIGHT.zip(DAWN) { a, b -> lerp(a, b, (night - 1f).coerceIn(0f, 1f)) }
}

private fun hash(i: Int, s: Int): Float { val x = sin(i * 127.1 + s * 311.7) * 43758.5453; return (x - kotlin.math.floor(x)).toFloat() }

private fun DrawScope.drawTitleSky(p: TitleProgress, t: Float, horizon: Float) {
    val w = size.width; val h = size.height
    val sky = skyFor(p)
    drawRect(Brush.verticalGradient(0f to sky[0], 0.45f to sky[1], 0.75f to sky[2], 1f to sky[3], startY = 0f, endY = horizon))
    // A glow low on the horizon where the light is coming back.
    drawOval(sky[3].copy(alpha = 0.22f + 0.2f * p.fraction), topLeft = Offset(w * 0.1f, horizon - h * 0.06f), size = androidx.compose.ui.geometry.Size(w * 0.8f, h * 0.12f))

    // Background stars, twinkling.
    val u = minOf(w, h) / 400f
    for (i in 0 until 90) {
        val x = hash(i, 3) * w; val y = hash(i, 5) * horizon * 0.95f
        val a = 0.15f + 0.6f * (0.5f + 0.5f * sin(t / (2200f + hash(i, 7) * 2400f) * 6.283f + i))
        drawCircle(Palette.GoldPale.copy(alpha = a * (0.5f + 0.5f * hash(i, 9))), radius = (0.6f + hash(i, 11) * 1.1f) * u, center = Offset(x, y))
    }

    // The shore: two hills, with a lantern for each relit chapter.
    val back = Path().apply {
        moveTo(0f, horizon - h * 0.02f)
        cubicTo(w * 0.25f, horizon - h * 0.07f, w * 0.45f, horizon + h * 0.01f, w * 0.7f, horizon - h * 0.04f)
        cubicTo(w * 0.85f, horizon - h * 0.065f, w * 0.95f, horizon - h * 0.03f, w, horizon - h * 0.035f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(back, lerp(Color(0xFF1D1F45), Color(0xFF2A2E66), p.fraction))
    val front = Path().apply {
        moveTo(0f, horizon + h * 0.05f)
        cubicTo(w * 0.3f, horizon + h * 0.02f, w * 0.42f, horizon + h * 0.015f, w * 0.5f, horizon + h * 0.012f)
        cubicTo(w * 0.62f, horizon + h * 0.012f, w * 0.75f, horizon + h * 0.04f, w, horizon + h * 0.03f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(front, lerp(Color(0xFF151733), Color(0xFF3D3157), p.fraction))
    p.relit.forEachIndexed { k, _ ->
        val x = w * (0.06f + 0.88f * ((k * 0.618f) % 1f))
        val y = horizon - h * 0.02f + h * 0.03f * hash(k, 13)
        val flick = 0.75f + 0.25f * sin(t / 300f + k * 2.1f)
        drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.55f * flick), Color.Transparent), center = Offset(x, y), radius = 14 * u), radius = 14 * u, center = Offset(x, y))
        drawCircle(Palette.GoldPale, radius = 2.2f * u, center = Offset(x, y))
    }

    // The Hollow: a dark that eats the edges, and recedes as the stars get their names back.
    val hollow = (1f - p.fraction).coerceIn(0f, 1f)
    if (hollow > 0.01f) {
        val breathe = 0.04f * sin(t / 4000f * 6.283f)
        drawRect(Brush.radialGradient(
            (0.38f + 0.4f * p.fraction + breathe) to Color.Transparent,
            1f to Color(0xFF05030C).copy(alpha = 0.85f * hollow),
            center = Offset(w / 2, h * 0.45f), radius = maxOf(w, h) * 0.8f,
        ))
    }
}
