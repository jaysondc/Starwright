package com.starwright.game.ui.title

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
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starwright.game.BuildConfig
import com.starwright.game.logic.Act
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Chapter
import com.starwright.game.logic.Levels
import com.starwright.game.logic.Role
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
    /** The next fight to win in [current], if any. */
    val next: com.starwright.game.logic.EnemyDef?,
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
                next = current.battles.firstOrNull { it.role != Role.ELITE && it.id !in beaten },
                named = required.count { it.id in beaten },
                total = required.size,
                started = beaten.isNotEmpty(),
            )
        }
    }
}

/**
 * The title screen, which changes with the campaign: the sky runs from sunset (Act I) through midnight (Act II) toward
 * dawn as chapters are relit, each relit chapter's constellation shines in it (the rest wait as faint points), the
 * Hollow's dark at the edges recedes, and a lantern lights on the shore for every relit chapter. The words and buttons
 * follow too: Begin, Continue to the Star Chart, or Resume a paused fight.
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

    Box(Modifier.fillMaxSize().background(Palette.Night)) {
        Canvas(Modifier.fillMaxSize()) { drawTitleSky(progress, clock * 60_000f) }
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val wide = maxWidth > maxHeight * 1.05f
            val screenH = maxHeight
            val camp: @Composable (Modifier) -> Unit = { m ->
                Camp(pose, friend, m.widthIn(max = minOf(screenH * (if (wide) 1.25f else .52f), 600.dp)).fillMaxWidth())
            }
            val text: @Composable (Modifier) -> Unit = { m ->
                Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TitleWords(progress, xp)
                    Spacer(Modifier.height(4.dp))
                    Buttons(vm, progress, paused, ready, pulse)
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize().padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) { camp(Modifier.padding(bottom = screenH * 0.06f)) }
                    text(Modifier.weight(1f).widthIn(max = 460.dp).verticalScroll(rememberScrollState()))
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // The title sits under the arc of constellations.
                    Spacer(Modifier.weight(1.3f))
                    text(Modifier.widthIn(max = 440.dp).fillMaxWidth().heightIn(max = screenH * .65f).verticalScroll(rememberScrollState()))
                    Spacer(Modifier.weight(1f))
                    // Leave the arc of lanterns visible behind camp.
                    camp(Modifier.padding(bottom = screenH * 0.075f))
                }
            }
            Text(
                "Word list: ENABLE (public domain) · word types: WordNet 3.1",
                color = Palette.Mist.copy(alpha = 0.55f), fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
            )
        }
    }
}

/** The name, and a line that says where the story stands. */
@Composable
private fun TitleWords(p: TitleProgress, xp: Int) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text("STARWRIGHT", fontFamily = Fonts.heading, fontWeight = FontWeight.Bold,
            fontSize = minOf(44f, maxWidth.value / 7.4f).sp, letterSpacing = 2.sp, color = Palette.Gold)
    }
    val line = when {
        !p.started -> "The Hollow is eating the names of the stars.\nSpell them back into the sky."
        p.finished -> "Every star has its name back.\nMorning has come at last."
        else -> "${p.current.title}\n${p.current.subtitle}"
    }
    Text(line, color = Palette.GoldPale, fontSize = 16.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
    if (p.started) {
        val level = Levels.levelFor(xp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("Act ${roman(p.act.number)} · ${p.act.title}", Palette.Lilac)
            Pill("${p.relit.size} of ${p.chapters} relit", Palette.Gold)
            Pill("Level $level", Palette.Teal)
        }
        Text("${p.named} of ${p.total} stars named · ${Levels.rank(level)}", color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Text(
        text, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
        modifier = Modifier.background(Palette.Night.copy(alpha = 0.55f), RoundedCornerShape(50)).border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Begin / Continue / Resume, then the chart, the codex and (in debug builds) the debug screen. */
@Composable
private fun Buttons(vm: GameViewModel, p: TitleProgress, paused: com.starwright.game.ui.PausedBattle?, ready: Boolean, pulse: Float) {
    val (title, sub, action) = when {
        !ready -> Triple("Gathering words…", null, {})
        paused != null -> {
            val chapter = Campaign.chapterOf(paused.state.enemy)
            val progress = chapter?.let { "Ch. ${it.number} · " }.orEmpty()
            Triple("Resume", "$progress${paused.state.enemy.name} · turn ${paused.state.turn}", vm::resumeBattle)
        }
        !p.started -> Triple("Begin", "Chapter 1 · ${Campaign.chapters.first().title}", { vm.prepareArea(1) })
        p.finished -> Triple("Open the Star Chart", "Replay an area", vm::openMap)
        else -> Triple("Continue", "Star Chart · ${p.current.title}", {
            vm.showChapter(p.current.number)
            vm.openMap()
        })
    }
    Column(
        Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 64.dp)
            .background(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.25f + 0.2f * pulse), Color.Transparent)), RoundedCornerShape(32.dp))
            .padding(3.dp)
            .background(if (ready) Palette.Gold else Palette.Dusk, RoundedCornerShape(30.dp))
            .clickable(enabled = ready, onClick = action)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, color = if (ready) Palette.Ink else Palette.Mist, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        sub?.let { Text(it, color = Palette.Ink.copy(alpha = 0.75f), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (ready && (!p.finished || paused != null)) SecondaryButton("Star Chart", vm::openMap)
        SecondaryButton("Codex", { vm.openCodex() }, enabled = ready)
        if (BuildConfig.DEBUG) {
            val testAct by vm.testAct.collectAsStateWithLifecycle()
            SecondaryButton(if (testAct == 0) "Debug" else "Debug · Test save · Act $testAct", vm::openDebug, enabled = ready, color = Palette.Mist)
        }
    }
    val settings = remember { androidx.compose.runtime.mutableStateOf(false) }
    SecondaryButton("Accessibility", { settings.value = true }, color = Palette.Mist)
    if (settings.value) com.starwright.game.ui.battle.TileSettingsDialog(vm::setTileSettings) { settings.value = false }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true, color: Color = Palette.Teal) {
    Text(
        text, color = if (enabled) color else color.copy(alpha = 0.4f), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
        modifier = Modifier.heightIn(min = 48.dp).background(Palette.Night.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            .border(1.dp, color.copy(alpha = if (enabled) 0.5f else 0.2f), RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
    )
}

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

private fun DrawScope.drawTitleSky(p: TitleProgress, t: Float) {
    val w = size.width; val h = size.height
    val sky = skyFor(p)
    val horizon = h * 0.8f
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

    // One constellation per chapter: lit and joined once relit, faint points until then.
    val relit = p.relit.map { it.number }.toSet()
    Campaign.chapters.forEach { c -> drawConstellation(c.number, c.number in relit, w, horizon, u, t) }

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

/**
 * Chapter [n]'s constellation: a few stars in its own patch of sky, joined in gold once the chapter is relit. They sit
 * on an arc over the title, Act I's rising on the left and the later acts' over the top and down the right, so the
 * words stay clear.
 */
private fun DrawScope.drawConstellation(n: Int, lit: Boolean, w: Float, horizon: Float, u: Float, t: Float) {
    val total = Campaign.chapters.size.coerceAtLeast(2)
    val ang = Math.toRadians(178.0 + (n - 1) * 184.0 / (total - 1)).toFloat()
    val cx = w * 0.5f + w * 0.42f * kotlin.math.cos(ang) + (hash(n, 19) - 0.5f) * 14 * u
    val cy = horizon * 0.38f + horizon * 0.33f * sin(ang) + (hash(n, 23) - 0.5f) * 14 * u
    val count = 4 + n % 3
    val r = 20f * u
    val pts = List(count) { k ->
        val a = k * 6.283f / count + hash(n, k + 17) * 1.2f
        Offset(cx + kotlin.math.cos(a) * r * (0.5f + hash(n * 7, k) * 0.7f), cy + sin(a) * r * 0.7f * (0.5f + hash(n * 3, k) * 0.7f))
    }
    if (lit) {
        for (k in 0 until count - 1) drawLine(Palette.Gold.copy(alpha = 0.55f), pts[k], pts[k + 1], strokeWidth = 1.2f * u)
        pts.forEachIndexed { k, pt ->
            val tw = 0.7f + 0.3f * sin(t / 900f + k + n)
            drawCircle(Brush.radialGradient(listOf(Palette.GoldPale.copy(alpha = 0.6f * tw), Color.Transparent), center = pt, radius = 7 * u), radius = 7 * u, center = pt)
            drawPath(starPath(pt.x, pt.y, 3.2f * u * tw, 1.2f * u), Palette.GoldPale)
        }
    } else {
        pts.forEach { pt -> drawCircle(Palette.Mist.copy(alpha = 0.22f), radius = 1.3f * u, center = pt) }
    }
}
