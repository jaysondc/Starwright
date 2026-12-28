package com.starwright.game.ui.cutscene

import android.animation.ValueAnimator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Cutscene
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.Line
import com.starwright.game.logic.Speaker
import com.starwright.game.logic.Story
import com.starwright.game.ui.art.svg.SvgArt
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.battle.CastBuzz
import com.starwright.game.ui.battle.LocalTileSettings
import com.starwright.game.ui.battle.follow
import com.starwright.game.ui.battle.rememberBuzzer
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.min

/** A moment the player can tap forward to, and the picture that stands for it when animations are off. */
class Beat(val at: Float, val still: Float)

/** When a line of the script is on screen. */
class Cue(val line: Int, val from: Float, val to: Float)

/** The timing of a cutscene, in ms: its moments, when each line is said, and what is felt in the hand. */
abstract class Cut(val length: Float) {
    abstract val beats: List<Beat>
    open val cues: List<Cue> = emptyList()
    open val buzzes: List<CastBuzz> = emptyList()

    fun cueAt(t: Float): Cue? = cues.firstOrNull { t >= it.from && t < it.to }
    /** Where a tap goes: the next beat, or null for the end. */
    fun after(t: Float): Float? = beats.firstOrNull { it.at > t }?.at
    fun stillAt(t: Float): Float = beats.last { it.at <= t }.still

    companion object {
        fun of(scene: Cutscene): Cut = when (scene) {
            Cutscene.OPENING -> OpeningCut; Cutscene.CATCH -> CatchCut; Cutscene.THUMB -> ThumbCut; Cutscene.ENDING -> EndingCut
        }
    }
}

/** Who a cutscene is about, and what is said over it. */
internal fun Cutscene.enemy(): EnemyDef = foe?.let { Campaign.byId(it) } ?: Campaign.chapter1.battles.first()
internal fun Cutscene.lines(): List<Line> = Story.of(enemy()).let { if (this == Cutscene.OPENING) it.opening else it.cutscene }

/** Plays [scene]. A tap moves on to the next moment and Skip leaves it; either way [onEnd] is called once. */
@Composable
fun CutscenePlayer(scene: Cutscene, onEnd: () -> Unit) = key(scene) {
    val cut = Cut.of(scene)
    val moving = remember { ValueAnimator.areAnimatorsEnabled() }
    val clock = rememberSaveable { mutableFloatStateOf(0f) }
    val end by rememberUpdatedState(onEnd)
    val enemy = remember { scene.enemy() }
    val lines = remember { scene.lines() }
    val gfx = remember { WrenRig.ensure(); Gfx() }
    val ctx = LocalContext.current
    val creature = remember { SvgArt.load(ctx, "creatures/${enemy.id}.svg") }
    val opening = if (scene == Cutscene.OPENING) rememberOpening() else null
    val buzzer = rememberBuzzer()
    LaunchedEffect(Unit) {
        var last = withFrameMillis { it }
        // A long gap (the app was away) doesn't count, so the scene waits for the player.
        while (clock.floatValue < cut.length) withFrameMillis { clock.floatValue += (it - last).coerceIn(0L, 60L); last = it }
        end()
    }
    LaunchedEffect(Unit) { buzzer.follow(cut.buzzes, clock) }
    // Without story dialogue the pictures speak for themselves.
    val captions = LocalTileSettings.current.storyDialogue
    val cue by remember(captions) { derivedStateOf { if (captions) cut.cueAt(clock.floatValue) else null } }
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Next") { clock.floatValue = cut.after(clock.floatValue) ?: cut.length },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val real = clock.floatValue.coerceAtMost(cut.length - 1)
            val t = if (moving) real else cut.stillAt(real)
            when (scene) {
                Cutscene.OPENING -> opening?.invoke(this, t, gfx)
                Cutscene.CATCH -> CatchFrame(this, t, gfx).draw()
                Cutscene.THUMB -> ThumbFrame(this, t, gfx, creature, captions).draw()
                Cutscene.ENDING -> EndingFrame(this, t, gfx).draw()
            }
        }
        // Shade behind the words, which can fall across something pale on a short screen.
        if (cue != null) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(190.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Palette.Night.copy(alpha = 0.85f)))))
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            val line = cue?.let { lines[it.line] }
            // Wren is alone in the opening; after that it matters who is talking.
            val who = line?.takeIf { scene != Cutscene.OPENING }?.let {
                when (it.speaker) { Speaker.WREN -> "Wren"; Speaker.ENEMY -> enemy.name; Speaker.GUEST -> it.guest?.label; else -> null }
            }
            Column(
                Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 28.dp).padding(bottom = 24.dp).heightIn(min = 76.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val shadow = TextStyle(shadow = Shadow(Palette.Night, Offset(0f, 3f), 14f))
                if (who != null) Text(who, color = Palette.Teal, fontFamily = Fonts.body, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, style = shadow)
                Text(
                    line?.text.orEmpty(), color = Palette.GoldPale, fontFamily = Fonts.body, fontSize = 23.sp, lineHeight = 30.sp,
                    fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, style = shadow,
                )
            }
            Text(
                "Skip ››", color = Palette.Mist, fontFamily = Fonts.body, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(24.dp)).background(Palette.Night.copy(alpha = 0.55f))
                    .clickable(onClickLabel = "Skip the scene") { clock.floatValue = cut.length }.padding(horizontal = 18.dp, vertical = 14.dp),
            )
        }
    }
}

/** One frame of a cutscene. Each shot has a 360 by 520 heart that every screen shows, and spills past it. */
internal abstract class CutFrame(val d: DrawScope, val t: Float, val g: Gfx) {
    val w = d.size.width; val h = d.size.height
    val unit = min(w / 360f, h / 520f)

    protected fun stage(cx: Float, cy: Float, zoom: Float, block: Gfx.() -> Unit) {
        g.save(); g.translate(w / 2, h / 2); g.scale(unit * zoom); g.translate(-cx, -cy); g.block(); g.restore()
    }
}
