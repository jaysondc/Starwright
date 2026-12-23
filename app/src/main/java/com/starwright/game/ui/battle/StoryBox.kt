package com.starwright.game.ui.battle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.Line
import com.starwright.game.logic.Speaker
import com.starwright.game.ui.Scene
import com.starwright.game.ui.SceneKind
import com.starwright.game.ui.adaptive.SplitMode
import com.starwright.game.ui.art.drawCreature
import com.starwright.game.ui.art.rememberCreature
import com.starwright.game.ui.art.rememberFrameClock
import com.starwright.game.ui.art.rememberIdlePhase
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.art.wren.WrenFigure
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import com.starwright.game.logic.Role as FoeRole

/*
 * The story box: a scrap of Wren's star chart that opens under the combatants whenever someone talks.
 *
 * - Whoever speaks looks out of a brass medallion on their own side of the box (Wren left, everyone else right), and
 *   their nameplate points up at them.
 * - A foe is rose while it's a foe. Once Wren has made it a star it speaks as one: pale gold, in a burst of light.
 * - Each line read lights the next star of a small constellation in the foot of the box.
 * - Skip has the foot's right end to itself. On the last line it turns into the way on.
 */

/** How a speaker looks in the box. */
internal data class StoryVoice(val name: String, val color: Color, val side: Side, val starlit: Boolean = false) {
    enum class Side { LEFT, RIGHT, NONE }

    companion object {
        fun of(line: Line, foe: EnemyDef, kind: SceneKind): StoryVoice = when (line.speaker) {
            Speaker.WREN -> StoryVoice("Wren", Palette.Teal, Side.LEFT)
            Speaker.GUEST -> StoryVoice(line.guest?.label.orEmpty(), Palette.GoldPale, Side.RIGHT, starlit = true)
            Speaker.NARRATOR -> StoryVoice("", Palette.Mist, Side.NONE)
            Speaker.ENEMY -> when {
                kind != SceneKind.VICTORY -> StoryVoice(foe.name, Palette.Rose, Side.RIGHT)
                // A companion is won over, not made into a star.
                foe.companion -> StoryVoice(foe.name, Palette.Mint, Side.RIGHT)
                else -> StoryVoice(foe.name, Palette.GoldPale, Side.RIGHT, starlit = true)
            }
        }
    }
}

/** What the box's button says on the last line, where there's nothing left to skip. */
internal fun lastLineLabel(kind: SceneKind): String = when (kind) {
    SceneKind.INTRO -> "To battle"
    SceneKind.PHASE -> "Fight on"
    SceneKind.VICTORY -> "Go on"
    SceneKind.DEFEAT -> "Get up"
    SceneKind.FLEE -> "Slip away"
}

/** How long the typewriter rests after showing [c]: a breath at a comma, a longer one when a sentence ends. */
internal fun typeDelayMs(c: Char, next: Char?): Long = when {
    next == null -> 0
    c == '…' -> 220
    c in ".!?" && next == ' ' -> 200
    c == ',' && next == ' ' -> 90
    else -> 22
}

/**
 * One scene's dialogue. Tap anywhere to finish the line, tap again to go on. The box keeps one size and place for the
 * whole scene: hung from the foot of the stage, under the combatants. Until the stage is measured it waits.
 */
@Composable
internal fun StoryDialogue(scene: Scene, enemy: EnemyDef, anchors: FxAnchors, stage: Int, onAdvance: () -> Unit, onSkip: () -> Unit) {
    val line = scene.lines[scene.index]
    val still = LocalTileSettings.current.motion == TileMotion.STILL
    var shown by remember(scene.kind, scene.index) { mutableIntStateOf(if (still) line.text.length else 0) }
    LaunchedEffect(scene.kind, scene.index) {
        while (shown < line.text.length) {
            val c = line.text[shown]
            shown++
            delay(typeDelayMs(c, line.text.getOrNull(shown)))
        }
    }
    val enter = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(280, easing = LinearOutSlowInEasing)) }

    val density = LocalDensity.current
    val rect = anchors.scene
    val anchored = rect.height > 0f
    Box(
        Modifier.fillMaxSize().drawBehind {
            // The board waits in the dark; the stage stays lit, but for a little shade behind the medallion.
            if (!anchored) return@drawBehind
            clipRect(rect.left, rect.top, rect.right, rect.bottom, ClipOp.Difference) {
                drawRect(Palette.Night.copy(alpha = 0.66f * enter.value))
            }
            val shade = 56.dp.toPx()
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Palette.Night.copy(alpha = 0.66f * enter.value)), rect.bottom - shade, rect.bottom),
                Offset(rect.left, rect.bottom - shade), Size(rect.width, shade),
            )
        },
    ) {
        // Tap anywhere to read on, except the battle's top bar, so Map, debug and help still work mid-scene.
        val headerBottom = with(density) { if (anchored) (rect.top + HEADER_H.toPx()).toDp() else 0.dp }
        Box(
            Modifier.fillMaxSize().padding(top = headerBottom)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Read on") {
                    if (shown < line.text.length) shown = line.text.length else onAdvance()
                },
        )
        if (!anchored) return@Box
        val stacked = anchors.sceneMode == SplitMode.STACKED || anchors.sceneMode == SplitMode.TABLETOP
        val beside = !stacked && with(density) { rect.height.toDp() } < SHORT_SCENE
        val speakerX = when (line.speaker) {
            Speaker.WREN -> anchors.hero.x + anchors.heroDx
            Speaker.ENEMY -> anchors.enemy.x + anchors.speakerDx
            Speaker.NARRATOR, Speaker.GUEST -> null
        }?.takeIf { it > 0f && !beside }
        val rise = Modifier.graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 24.dp.toPx() }
        val box: @Composable () -> Unit = {
            StoryBox(scene, line, enemy, stage, shown, speakerX, onSkip, rise.widthIn(max = 600.dp).fillMaxWidth())
        }
        with(density) {
            if (stacked) {
                // Scene above the board: the box hangs from the foot of the stage, the medallion just reaching into it.
                Box(Modifier.fillMaxWidth().padding(top = (rect.bottom - 14.dp.toPx()).toDp(), start = 12.dp, end = 12.dp), contentAlignment = Alignment.TopCenter) { box() }
            } else if (beside) {
                // A phone on its side: the scene is too short to share, so the box opens next to it, over the waiting board.
                Box(
                    Modifier.fillMaxSize().padding(start = rect.right.toDp()).safeDrawingPadding().padding(12.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) { box() }
            } else {
                // Scene beside the board: the box sits at the foot of the scene.
                Box(
                    Modifier.padding(start = rect.left.toDp(), top = rect.top.toDp()).size(rect.width.toDp(), rect.height.toDp()).padding(10.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) { box() }
            }
        }
    }
}

@Composable
private fun StoryBox(scene: Scene, line: Line, foe: EnemyDef, foeStage: Int, shown: Int, speakerX: Float?, onSkip: () -> Unit, modifier: Modifier) {
    val voice = StoryVoice.of(line, foe, scene.kind)
    val motion = LocalTileSettings.current.motion
    val clock = rememberFrameClock()
    val done = shown >= line.text.length
    // A guest brings their own portrait.
    val visitor = line.guest?.let { Campaign.byId(it.enemyId) }
    var left by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(modifier.onGloballyPositioned { left = it.boundsInRoot().left }) {
        val narrow = maxWidth < 340.dp
        val width = maxWidth
        val medal = if (narrow) 62.dp else 80.dp
        val style = LocalTextStyle.current.merge(TextStyle(
            color = Palette.GoldPale, fontFamily = Fonts.body, fontWeight = FontWeight.Bold,
            fontSize = if (narrow) 15.sp else 17.sp, lineHeight = if (narrow) 19.sp else 23.sp,
        ))
        val beside = EDGE + medal + 12.dp
        // Room for the scene's longest line, measured as it will wrap, so the box keeps one size from first to last.
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val textH = remember(scene.lines, maxWidth, density, style) {
            val tallest = scene.lines.maxOf { l ->
                val room = maxWidth - 20.dp - if (l.speaker == Speaker.NARRATOR) 20.dp else beside
                measurer.measure(l.text, style, constraints = Constraints(maxWidth = with(density) { room.roundToPx() })).size.height
            }
            with(density) { maxOf(tallest, measurer.measure("\n", style).size.height).toDp() + 1.dp }
        }

        Box(Modifier.fillMaxWidth().padding(top = OVERHANG)) {
            // The chart itself.
            val rim by animateFloatAsState(if (voice.starlit) 1f else 0f, tween(240), label = "rim")
            Box(
                Modifier.matchParentSize().clip(RoundedCornerShape(24.dp)).drawBehind {
                    drawChart(voice, EDGE.toPx() + medal.toPx() / 2, medal.toPx(), rim, scene.lines.size + foe.id.hashCode(), if (motion == TileMotion.FULL) clock.value else 0f)
                }.border(1.5.dp, voice.color.copy(alpha = 0.6f), RoundedCornerShape(24.dp)),
            )
            Column(Modifier.fillMaxWidth()) {
                Box(
                    Modifier.fillMaxWidth()
                        .padding(
                            top = 24.dp,
                            start = if (voice.side == StoryVoice.Side.LEFT) beside else 20.dp,
                            end = if (voice.side == StoryVoice.Side.RIGHT) beside else 20.dp,
                        )
                        .height(textH)
                        .clearAndSetSemantics {
                            contentDescription = if (voice.name.isEmpty()) line.text else "${voice.name}: ${line.text}"
                            liveRegion = LiveRegionMode.Polite
                        },
                    contentAlignment = if (voice.side == StoryVoice.Side.NONE) Alignment.Center else Alignment.TopStart,
                ) {
                    val align = if (voice.side == StoryVoice.Side.NONE) style.copy(textAlign = TextAlign.Center, color = Palette.Mist) else style
                    // The whole line is laid out unseen, so the typed part wraps where the finished line will.
                    val text = buildAnnotatedString {
                        append(line.text)
                        addStyle(SpanStyle(color = Color.Transparent), shown.coerceAtMost(line.text.length), line.text.length)
                    }
                    Text(text, style = align)
                }
                // The foot: how far through the scene, and the way out.
                Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReadingStars(scene, foe, done, clock, motion, Modifier.weight(1f).height(30.dp))
                    Spacer(Modifier.width(12.dp))
                    WayOn(scene, onSkip)
                }
            }
        }

        // Medallion and nameplate sit over the top edge, on the speaker's side.
        when (voice.side) {
            StoryVoice.Side.NONE -> Canvas(Modifier.align(Alignment.TopCenter).offset(y = OVERHANG - 11.dp).size(96.dp, 22.dp)) {
                // Nobody in particular is speaking: a star on the edge of the page.
                val c = center
                drawCircle(Palette.NightHigh, 11.dp.toPx(), c)
                drawPath(starPath(c.x, c.y, 10.dp.toPx(), 3.4.dp.toPx()), voice.color)
                for (s in listOf(-1, 1)) drawPath(starPath(c.x + s * 24.dp.toPx(), c.y, 4.dp.toPx(), 1.5.dp.toPx()), voice.color.copy(alpha = 0.8f))
            }
            else -> {
                val isLeft = voice.side == StoryVoice.Side.LEFT
                val who = visitor ?: foe
                Medallion(
                    line.speaker, who, if (visitor == null) foeStage else 0, voice, scene.kind, talking = !done && motion != TileMotion.STILL, clock,
                    Modifier.align(if (isLeft) Alignment.TopStart else Alignment.TopEnd).padding(horizontal = EDGE).size(medal),
                )
                NamePlate(
                    voice, pointerX = speakerX?.minus(left),
                    boxWidth = width, inset = beside - 4.dp, onLeft = isLeft,
                    modifier = Modifier.align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
                        .padding(start = if (isLeft) beside - 4.dp else 16.dp, end = if (isLeft) 16.dp else beside - 4.dp)
                        .offset(y = OVERHANG - PLATE_H / 2),
                )
            }
        }
    }
}

/** The chart behind the words: deepening night, faint orbits about the speaker and a scatter of stars. */
private fun DrawScope.drawChart(voice: StoryVoice, medalX: Float, medal: Float, starlit: Float, seed: Int, now: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1B2350), Palette.NightHigh, Color(0xFF0F1533))))
    val at = when (voice.side) {
        StoryVoice.Side.LEFT -> Offset(medalX, medal / 2 - OVERHANG.toPx())
        StoryVoice.Side.RIGHT -> Offset(size.width - medalX, medal / 2 - OVERHANG.toPx())
        StoryVoice.Side.NONE -> Offset(size.width / 2, 0f)
    }
    drawCircle(Brush.radialGradient(listOf(voice.color.copy(alpha = 0.16f + 0.12f * starlit), Color.Transparent), at, size.width * 0.5f), size.width * 0.5f, at)
    for (i in 1..4) drawCircle(voice.color.copy(alpha = 0.13f - 0.02f * i), medal * (0.5f + 0.42f * i), at, style = Stroke(1.dp.toPx()))
    for (i in 0 until 16) {
        val x = hash(i, seed) * size.width
        val y = hash(i, seed + 7) * size.height
        val tw = 0.5f + 0.5f * sin(now * 0.0021f + i * 1.9f)
        val r = (0.6f + hash(i, seed + 13) * 0.8f).dp.toPx()
        drawCircle(Palette.GoldPale.copy(alpha = 0.10f + 0.16f * tw), r, Offset(x, y))
    }
}

/** The speaker's portrait in a brass rim. A new star shines out from behind its own. */
@Composable
private fun Medallion(speaker: Speaker, who: EnemyDef, foeStage: Int, voice: StoryVoice, kind: SceneKind, talking: Boolean, clock: State<Float>, modifier: Modifier) {
    val pop = remember(voice) { Animatable(0f) }
    LaunchedEffect(voice) { pop.animateTo(1f, tween(180, easing = LinearOutSlowInEasing)) }
    Box(modifier.graphicsLayer { alpha = pop.value; val k = 0.92f + 0.08f * pop.value; scaleX = k; scaleY = k }) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            if (voice.starlit) {
                val spin = clock.value * 0.00012f
                drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.55f), Color.Transparent), center, r * 1.5f), r * 1.5f)
                drawPath(starPath(center.x, center.y, r * 1.2f, r * 0.94f, points = 12, spin = spin), Palette.Gold.copy(alpha = 0.75f))
            }
            // Lip, rim, engraved ring, night.
            drawCircle(Palette.BrassDark, r, center + Offset(0f, 3.dp.toPx()))
            drawCircle(Brush.verticalGradient(listOf(Palette.IvoryLight, Palette.Brass, Palette.BrassDark)), r)
            drawCircle(voice.color, r - 3.5.dp.toPx())
            drawCircle(Brush.radialGradient(listOf(Palette.Dusk, Palette.Night), Offset(center.x, center.y * 0.8f), r), r - 5.5.dp.toPx())
        }
        Box(Modifier.fillMaxSize().padding(5.5.dp).clip(CircleShape)) {
            if (speaker == Speaker.WREN) {
                WrenFigure(Modifier.fillMaxSize().padding(2.dp), clip = wrenMood(kind), headOnly = true, talking = talking)
            } else {
                CreatureBust(who, foeStage, Modifier.fillMaxSize(), hop = { if (talking) abs(sin(clock.value * 0.011f)) * 1.6f else 0f })
            }
        }
    }
}

/**
 * A creature sized by its body, not its artboard: close on the face for a medallion, or [whole] for a title card.
 * It matches the battle, so a finale in its second phase shows its second look. [hop] lifts it, in dp.
 */
@Composable
private fun CreatureBust(who: EnemyDef, foeStage: Int, modifier: Modifier, whole: Boolean = false, hop: () -> Float = { 0f }) {
    val creature = rememberCreature(who)
    val clock = rememberFrameClock()
    val idle = rememberIdlePhase()
    val body = enemyScales[who.id]
    Canvas(modifier) {
        val lift = hop().dp.toPx()
        if (creature == null || body == null) {
            inset(size.minDimension * 0.08f) { drawCreature(creature, who, clock.value, idle, foeStage) }
            return@Canvas
        }
        val d = size.minDimension
        val unit = if (whole) minOf(d * 0.92f / body.rise, d * 0.5f / body.radius) else minOf(d * 1.3f / body.rise, d * 0.56f / body.radius)
        val tall = body.rise * unit
        // Short creatures sit in the middle; tall ones show from the crown down.
        val top = maxOf((d - tall) / 2, d * 0.1f)
        translate(0f, top + tall - size.height - lift) { drawCreature(creature, who, clock.value, idle, foeStage, battleScale = unit) }
    }
}

private fun wrenMood(kind: SceneKind) = when (kind) {
    SceneKind.VICTORY -> "content"
    SceneKind.DEFEAT -> "fading"
    SceneKind.FLEE -> "strained"
    else -> "composed"
}

/** The speaker's name on a tag over the box's edge, with a point aimed up at them. */
@Composable
private fun NamePlate(voice: StoryVoice, pointerX: Float?, boxWidth: Dp, inset: Dp, onLeft: Boolean, modifier: Modifier) {
    Box(
        modifier.height(PLATE_H).drawBehind {
            if (pointerX != null) {
                val plateLeft = if (onLeft) inset.toPx() else boxWidth.toPx() - inset.toPx() - size.width
                val h = 8.dp.toPx()
                val x = (pointerX - plateLeft).coerceIn(PLATE_H.toPx() * 0.6f, maxOf(PLATE_H.toPx() * 0.6f, size.width - PLATE_H.toPx() * 0.6f))
                drawPath(Path().apply { moveTo(x - h, 2f); lineTo(x, -h); lineTo(x + h, 2f); close() }, voice.color)
            }
        }.background(voice.color, CircleShape).padding(horizontal = 13.dp).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(voice.name, color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The scene's lines as a constellation: each one read lights a star, and the line drawn to it. */
@Composable
private fun ReadingStars(scene: Scene, foe: EnemyDef, ready: Boolean, clock: State<Float>, motion: TileMotion, modifier: Modifier) {
    val n = scene.lines.size
    val reached by animateFloatAsState(scene.index.toFloat(), tween(if (motion == TileMotion.STILL) 0 else 320), label = "reached")
    Canvas(modifier.clearAndSetSemantics { contentDescription = "Line ${scene.index + 1} of $n" }) {
        val pad = 8.dp.toPx()
        val gap = if (n > 1) minOf(24.dp.toPx(), (size.width - 2 * pad) / (n - 1)) else 0f
        val seed = foe.id.hashCode() + scene.kind.ordinal
        fun at(i: Int) = Offset(pad + i * gap, center.y + (if (n == 1) 0f else (hash(i, seed) - 0.5f) * size.height * 0.56f))
        val fine = (gap / 24.dp.toPx()).coerceIn(0.55f, 1f).let { if (n == 1) 1f else it }
        for (i in 0 until n - 1) {
            val a = at(i); val b = at(i + 1)
            drawLine(Palette.Mist.copy(alpha = 0.22f), a, b, 1.dp.toPx())
            val p = (reached - i).coerceIn(0f, 1f)
            if (p > 0f) drawLine(Palette.Gold.copy(alpha = 0.75f), a, a + (b - a) * p, 1.5.dp.toPx(), StrokeCap.Round)
        }
        for (i in 0 until n) {
            val c = at(i)
            when {
                i == scene.index -> {
                    // The star being read swells once its line is out: tap to go on.
                    val beat = if (ready && motion != TileMotion.STILL) 0.5f + 0.5f * sin(clock.value * 0.0063f) else 0f
                    val r = (6.5f + 2f * beat).dp.toPx() * (0.5f + fine / 2)
                    if (ready) drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.6f), Color.Transparent), c, r * 1.9f), r * 1.9f, c)
                    drawPath(starPath(c.x, c.y, r, r * 0.38f), Palette.GoldPale)
                }
                i < scene.index -> { val r = 4.5.dp.toPx() * fine; drawPath(starPath(c.x, c.y, r, r * 0.4f), Palette.Gold) }
                else -> drawCircle(Palette.Mist.copy(alpha = 0.6f), 1.8.dp.toPx() * fine, c)
            }
        }
    }
}

/** Skip, or on the last line the gold way on. Same place, same size, same job: it ends the scene. */
@Composable
private fun WayOn(scene: Scene, onClick: () -> Unit) {
    val last = scene.index == scene.lines.lastIndex
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val ink = if (last) Palette.Ink else Palette.GoldPale
    Box(
        Modifier.height(48.dp).widthIn(min = 104.dp)
            .clickable(touch, indication = null, role = Role.Button, onClickLabel = if (last) lastLineLabel(scene.kind) else "Skip the scene", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.offset(y = if (pressed) 2.dp else 0.dp).height(34.dp).widthIn(min = 104.dp)
                .then(if (last) Modifier.background(Palette.Gold, CircleShape) else Modifier.background(Palette.Night.copy(alpha = 0.55f), CircleShape).border(1.2.dp, Palette.Mist.copy(alpha = 0.4f), CircleShape))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(if (last) lastLineLabel(scene.kind) else "Skip", color = ink, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
            Spacer(Modifier.width(7.dp))
            Canvas(Modifier.size(if (last) 6.dp else 12.dp, 10.dp)) {
                val w = 5.dp.toPx()
                repeat(if (last) 1 else 2) { i ->
                    val x = i * 6.dp.toPx() + 0.5.dp.toPx()
                    drawPath(Path().apply { moveTo(x, 0f); lineTo(x + w, size.height / 2); lineTo(x, size.height) }, ink, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

/**
 * The card before a fight: night closes in, the foe's name is written across it, and the stage opens. Elites, required
 * fights and guardians also show themselves, ringed by orbits, for long enough to read.
 */
@Composable
internal fun TitleCard(title: String, enemy: EnemyDef, onSkip: () -> Unit) {
    val major = enemy.role != FoeRole.REGULAR
    val curtain = remember { Animatable(1f) }
    val card = remember { Animatable(0f) }
    val clock = rememberFrameClock()
    val full = LocalTileSettings.current.motion == TileMotion.FULL
    LaunchedEffect(Unit) {
        card.animateTo(1f, tween(700, easing = LinearOutSlowInEasing))
        if (major) {
            // Held long enough to read the name and blurb; the view model's beat ends the card.
            delay(MAJOR_TITLE_HOLD_MS)
            card.animateTo(0f, tween(300))
            curtain.animateTo(0f, tween(400))
        } else curtain.animateTo(0.45f, tween(900))
    }
    val hue = if (major) Palette.Rose else Palette.Teal
    Box(
        Modifier.fillMaxSize().drawBehind {
            val a = curtain.value
            drawRect(Brush.verticalGradient(listOf(Palette.Night, Color(0xFF1B2350), Palette.Night)), alpha = a)
            for (i in 0 until 60) {
                val tw = 0.5f + 0.5f * sin((if (full) clock.value else 0f) * 0.002f + i * 1.7f)
                drawCircle(Palette.GoldPale.copy(alpha = a * (0.15f + 0.45f * tw)), (0.6f + hash(i, 31)).dp.toPx(), Offset(hash(i, 11) * size.width, hash(i, 23) * size.height))
            }
        }.clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Go on", onClick = onSkip),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 28.dp).widthIn(max = 520.dp).graphicsLayer { alpha = card.value; translationY = (1 - card.value) * 28.dp.toPx() },
        ) {
            if (major) {
                // Short landscape screens keep the words and give up some of the picture.
                val tall = LocalConfiguration.current.screenHeightDp >= 560
                val art = if (tall) 190.dp else 104.dp
                Box(Modifier.size(art), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2
                        drawCircle(Brush.radialGradient(listOf(hue.copy(alpha = 0.34f), Color.Transparent), center, r * 1.25f), r * 1.25f)
                        for (i in 0..2) {
                            val ring = r * (0.94f + 0.2f * i)
                            drawCircle(hue.copy(alpha = 0.34f - 0.1f * i), ring, style = Stroke(1.2.dp.toPx()))
                            val ang = (if (full) clock.value else 0f) * 0.0003f / (i + 1) + i * 2.1f
                            val s = center + Offset(cos(ang) * ring, sin(ang) * ring)
                            drawPath(starPath(s.x, s.y, 6.dp.toPx(), 2.2.dp.toPx()), Palette.GoldPale)
                        }
                    }
                    CreatureBust(enemy, 0, Modifier.size(art * 0.8f), whole = true)
                }
                Spacer(Modifier.height(if (tall) 34.dp else 16.dp))
                Text(
                    when { enemy.boss -> "Guardian of the chart"; enemy.role == FoeRole.ELITE -> "Elite"; else -> "${enemy.role.label} · required" },
                    color = Palette.Ink, fontFamily = Fonts.body, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                    modifier = Modifier.background(hue, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(10.dp))
            }
            if (title.isNotEmpty()) Text(title.uppercase(), color = Palette.Teal, fontFamily = Fonts.body, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            val big = when { enemy.name.length > 20 -> 31.sp; enemy.name.length > 14 -> 35.sp; else -> 40.sp }
            Text(enemy.name, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = big, lineHeight = big * 1.1f, textAlign = TextAlign.Center)
            // A line of the chart, drawn out from the middle as the name arrives.
            Canvas(Modifier.padding(vertical = 10.dp).size(200.dp, 14.dp)) {
                val half = size.width / 2 * card.value
                drawLine(Palette.Mist.copy(alpha = 0.5f), Offset(center.x - half, center.y), Offset(center.x + half, center.y), 1.2.dp.toPx())
                for (s in listOf(-1f, 1f)) drawCircle(Palette.Mist, 2.dp.toPx(), Offset(center.x + s * half, center.y))
                drawPath(starPath(center.x, center.y, 7.dp.toPx(), 2.6.dp.toPx()), Palette.GoldPale)
            }
            Text(enemy.blurb, color = Palette.Mist, fontFamily = Fonts.body, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
        }
    }
}

/** Wren thinking aloud during the fight: a small tag in her color, pointing up at her. [color] is rose for a warning. */
@Composable
internal fun WrenAside(words: String, modifier: Modifier = Modifier, color: Color = Palette.Teal) {
    Text(
        words, color = Palette.GoldPale, fontFamily = Fonts.body, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
        modifier = modifier.drawBehind {
            val h = 6.dp.toPx()
            val x = minOf(size.width / 2, size.width - 2 * h)
            drawPath(Path().apply { moveTo(x - h, 1f); lineTo(x, -h); lineTo(x + h, 1f); close() }, color)
        }.background(Palette.NightHigh.copy(alpha = 0.96f), CircleShape).border(1.5.dp, color.copy(alpha = 0.8f), CircleShape).padding(horizontal = 11.dp, vertical = 4.dp),
    )
}

/** The battle's top bar height (see BattleHeader), left free for taps during dialogue. */
private val HEADER_H = 60.dp

/** A side-by-side scene shorter than this can't fit the box under the characters. */
private val SHORT_SCENE = 460.dp

/** How far the medallion rises over the box's top edge. */
private val OVERHANG = 24.dp

/** The medallion's distance from the box's side. */
private val EDGE = 14.dp
private val PLATE_H = 28.dp
