package com.starwright.game.ui.battle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.BattleState
import com.starwright.game.ui.SceneKind
import com.starwright.game.logic.Goal
import com.starwright.game.logic.Item
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Tool
import com.starwright.game.logic.Tutorial
import com.starwright.game.logic.TutorialStep
import com.starwright.game.logic.WordPreview
import com.starwright.game.ui.ChartActions
import com.starwright.game.ui.ChartDialog
import com.starwright.game.ui.ChartText
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.Markup
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlinx.coroutines.delay

/** What the practice fight points at right now: a control, an item, or the letters of its suggested word. */
internal data class Cue(val lesson: Tutorial, val control: Goal? = null, val item: Item? = null, val tiles: Set<Int> = emptySet(), val stalled: Boolean = false) {
    fun shows(tool: Tool) = lesson.shows(tool)
}

/** Null outside the practice fight, where every control shows and nothing is pointed at. */
internal val LocalCue = compositionLocalOf<Cue?> { null }

/** How long the player looks for a word before its letters light up, and after a word that missed. */
private const val STALL_MS = 12_000L
private const val STALL_AGAIN_MS = 4_000L

@Composable
internal fun rememberCue(lesson: Tutorial?, state: BattleState, preview: WordPreview, idle: Boolean): Cue? {
    if (lesson == null) return null
    var stalled by remember(lesson) { mutableStateOf(false) }
    LaunchedEffect(lesson, idle) { if (idle && !stalled) { delay(if (lesson.missed) STALL_AGAIN_MS else STALL_MS); stalled = true } }
    if (!idle) return Cue(lesson)
    val step = lesson.step
    val lit = when {
        step.item != null && !(step == TutorialStep.BOOST && state.emberReady) -> return Cue(lesson, Goal.ITEM, step.item)
        step.goal != Goal.CAST -> return Cue(lesson, step.goal)
        stalled -> lesson.hintTiles(state).toSet()
        // The celestial tiles are the point, so they're marked from the start.
        else -> step.stars.keys.filter { it !in state.selection && state.board[it].lit }.toSet()
    }
    return Cue(lesson, Goal.CAST.takeIf { preview.valid && lit.isEmpty() }, tiles = lit, stalled = stalled)
}

/** A soft gold ring that breathes around whatever the lesson is about. */
internal fun Modifier.cue(on: Boolean, corner: Dp = 50.dp): Modifier = if (!on) this else composed {
    val still = LocalTileSettings.current.motion == TileMotion.STILL
    val t = if (still) 1f else rememberInfiniteTransition(label = "cue").animateFloat(0f, 1f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "c").value
    drawWithContent {
        drawContent()
        for ((out, alpha) in listOf(3.dp.toPx() to 1f, (5f + 3f * t).dp.toPx() to .35f * t)) drawRoundRect(
            Palette.GoldPale.copy(alpha = alpha * (.65f + .35f * t)), Offset(-out, -out), Size(size.width + 2 * out, size.height + 2 * out),
            CornerRadius(minOf(corner.toPx() + out, size.minDimension / 2 + out)), style = Stroke(3.dp.toPx()),
        )
    }
}

/** The lesson's instruction, in place of the battle's top bar. */
@Composable
internal fun LessonBar(lesson: Tutorial, state: BattleState, spelled: Boolean, scene: SceneKind?, stalled: Boolean, onSkip: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).heightIn(min = 118.dp)
            .background(Palette.NightHigh, shape).border(1.5.dp, Palette.Gold.copy(alpha = .55f), shape)
            .padding(start = 14.dp, end = 6.dp, bottom = 10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Lesson ${lesson.step.part} of ${Tutorial.PARTS}", color = Palette.Mist, fontFamily = Fonts.body, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp,
                    modifier = Modifier.padding(end = 4.dp))
                repeat(Tutorial.PARTS) { i ->
                    Box(Modifier.size(7.dp).background(if (i < lesson.step.part) Palette.Gold else Palette.Dusk, CircleShape))
                }
            }
            Box(Modifier.heightIn(min = 44.dp).clickable(onClick = onSkip).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Text("Skip", color = Palette.Gold, fontFamily = Fonts.body, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
        val words = if (scene == SceneKind.INTRO) "A little practice before the road." else if (scene != null) "That's all of it. On to the road." else lesson.words(state, spelled) + if (stalled && !spelled) " Try *${lesson.step.hint.replace("?", "★")}*." else ""
        AnimatedContent(words, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "lesson") { said ->
            Text(Markup.render(said, Palette.GoldPale), fontFamily = Fonts.body, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp,
                modifier = Modifier.fillMaxWidth().padding(end = 8.dp).semantics { liveRegion = LiveRegionMode.Polite })
        }
        if (scene == null && lesson.step == TutorialStep.FORGE) ForgeChart(Modifier.padding(top = 8.dp, end = 8.dp))
    }
}

/** Which celestial tile each word length forges. Each can be held. */
@Composable
private fun ForgeChart(modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    listOf(6 to StarKind.STAR, 7 to StarKind.NEBULA, 8 to StarKind.MOON, 9 to StarKind.COMET, 10 to StarKind.FLARE, 11 to StarKind.HALO, 12 to StarKind.METEOR).forEach { (length, kind) ->
        Row(
            Modifier.weight(1f).background(Palette.Night, RoundedCornerShape(50)).holdForInfo(card = { InfoText.star(kind) }).padding(vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (length == 12) "12+" else "$length", color = Palette.GoldPale, fontFamily = Fonts.body, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1, softWrap = false)
            Canvas(Modifier.size(13.dp)) { val (d, filled) = starGlyph(kind); drawGlyph16(d, filled, starTint(kind), Offset.Zero, size.minDimension) }
        }
    }
}

/** Back or Skip during the practice. */
@Composable
internal fun SkipPracticeDialog(onSkip: () -> Unit, onStay: () -> Unit) = ChartDialog(
    "Skip the practice?", onStay, hue = Palette.Gold,
    emblem = { CreatureBust(Tutorial.foe, 0, Modifier.fillMaxSize(), hop = { 0f }) },
    actions = { ChartActions("Keep practicing", onStay, "Skip", onSkip) },
) { ChartText("You can play it any time from Settings, on the title screen.") }
