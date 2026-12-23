package com.starwright.game.ui.battle

import androidx.compose.ui.graphics.drawscope.inset
import com.starwright.game.ui.art.drawCreature

import androidx.compose.animation.core.Animatable
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.adaptive.SplitMode
import com.starwright.game.logic.Line
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.Speaker
import com.starwright.game.ui.Scene
import com.starwright.game.ui.SceneKind
import com.starwright.game.ui.art.drawEnemy
import com.starwright.game.ui.art.rememberIdlePhase
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.theme.Palette
import kotlinx.coroutines.delay

/** How long an elite, required fight or guardian's title card holds once it is in, before it fades. */
internal const val MAJOR_TITLE_HOLD_MS = 3200L

/** The story beats around a battle: title card, dialogue, the dark of defeat, and running away. */
@Composable
fun SceneOverlay(scene: Scene, enemy: EnemyDef, anchors: FxAnchors, onAdvance: () -> Unit, onSkip: () -> Unit, stage: Int = 0, onSkipWalk: () -> Unit = {}, onSkipTitle: () -> Unit = {}, onCutsceneEnd: () -> Unit = {}) {
    when {
        scene.cutscene -> com.starwright.game.ui.cutscene.OpeningCutscene(onCutsceneEnd)
        // Walking on from the last fight: no title card, the stage stays in view while it pans; a tap skips to the foe.
        scene.kind == SceneKind.INTRO && scene.index < 0 && scene.walk -> Box(
            Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onSkipWalk),
        )
        // A boss has an intro of its own in place of the card.
        scene.kind == SceneKind.INTRO && scene.index < 0 && BossIntros.of(enemy) != null ->
            BossIntroCard(scene.title, enemy, BossIntros.of(enemy)!!, scene.met, onSkipTitle)
        scene.kind == SceneKind.INTRO && scene.index < 0 -> TitleCard(scene.title, enemy, onSkipTitle)
        scene.kind == SceneKind.DEFEAT && scene.index < 0 -> Darken(to = 0.55f, ms = 1200)
        // Wren dashes off (drawn by the battle scene) while the edges dim.
        scene.kind == SceneKind.FLEE && scene.index < 0 -> Darken(to = 0.3f, ms = 1100)
        // The escape is over: fade to the night of the map.
        scene.kind == SceneKind.FLEE && scene.done -> {
            val fade = remember { Animatable(0.3f) }
            LaunchedEffect(Unit) { fade.animateTo(1f, tween(550)) }
            Box(Modifier.fillMaxSize().background(Palette.Night.copy(alpha = fade.value)))
        }
        scene.inDialog -> Dialogue(scene, enemy, anchors, onAdvance, onSkip, stage)
    }
}

@Composable
private fun Darken(to: Float, ms: Int) {
    val dark = remember { Animatable(0f) }
    LaunchedEffect(Unit) { dark.animateTo(to, tween(ms)) }
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .background(Color.Black.copy(alpha = dark.value)),
    )
}

@Composable
private fun TitleCard(title: String, enemy: EnemyDef, onSkip: () -> Unit) {
    val curtain = remember { Animatable(1f) }
    val card = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        card.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        if (enemy.role != com.starwright.game.logic.Role.REGULAR) {
            // Held long enough to read the name and blurb; the view model's beat ends the card.
            kotlinx.coroutines.delay(MAJOR_TITLE_HOLD_MS)
            card.animateTo(0f, tween(300))
            curtain.animateTo(0f, tween(400))
        } else curtain.animateTo(0.35f, tween(900))
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = curtain.value))
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onSkip), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { alpha = card.value; translationY = (1 - card.value) * 40.dp.toPx() },
        ) {
            if (enemy.role != com.starwright.game.logic.Role.REGULAR) {
                Text(if (enemy.boss) "✦   GUARDIAN OF THE CHART   ✦" else if (enemy.role == com.starwright.game.logic.Role.ELITE) "◆   ELITE ENCOUNTER   ◆" else "✦   ${enemy.role.label.uppercase()} · REQUIRED   ✦",
                    color = if (enemy.boss) Palette.Gold else Palette.Rose, fontWeight = FontWeight.Black)
                Spacer(Modifier.size(16.dp))
            }
            Text(title.uppercase(), color = Palette.Teal, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Spacer(Modifier.size(8.dp))
            Text(
                enemy.name,
                style = MaterialTheme.typography.displaySmall,
                color = if (enemy.boss) Palette.Gold else Color.White,
                letterSpacing = (2 + 6 * (1 - card.value)).sp,
            )
            Spacer(Modifier.size(6.dp))
            Text(enemy.blurb, color = Palette.Mist, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp))
        }
    }
}

/**
 * A dialogue box with a speaker portrait and typewriter text. Tap to finish the line, tap again to go on.
 * It is always the same size and in the same place: hung from the foot of the stage, right under the combatants,
 * pointing at whoever is speaking. Until the stage has been measured it waits rather than jump into place.
 */
@Composable
private fun Dialogue(scene: Scene, enemy: EnemyDef, anchors: FxAnchors, onAdvance: () -> Unit, onSkip: () -> Unit, stage: Int = 0) {
    val line = scene.lines[scene.index]
    var shown by remember(scene.kind, scene.index) { mutableIntStateOf(0) }
    LaunchedEffect(scene.kind, scene.index) {
        while (shown < line.text.length) { delay(24); shown++ }
    }
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)))),
    ) {
        val sceneRect = anchors.scene
        // On every screen the box stays with the characters: under the stage when it's above the board, at its foot
        // when it's beside it. Only before the stage has been measured does it fall back to the bottom of the screen.
        val anchored = sceneRect.height > 0f
        // Tap anywhere to read on, except the battle's top bar, so Map, debug and help still work mid-scene.
        val headerBottom = with(density) { if (anchored) (sceneRect.top + HEADER_H.toPx()).toDp() else 0.dp }
        Box(
            Modifier.fillMaxSize().padding(top = headerBottom)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    if (shown < line.text.length) shown = line.text.length else onAdvance()
                },
        )
        val speakerX = when (line.speaker) {
            Speaker.WREN -> anchors.hero.x + anchors.heroDx
            Speaker.ENEMY -> anchors.enemy.x + anchors.speakerDx
            Speaker.NARRATOR, Speaker.GUEST -> null
        }?.takeIf { it > 0f }
        when {
            !anchored -> Unit
            anchors.sceneMode == SplitMode.STACKED || anchors.sceneMode == SplitMode.TABLETOP -> {
                // Scene above the board: the box hangs from the foot of the stage, right under the characters.
                val top = with(density) { (sceneRect.bottom - 14.dp.toPx()).toDp() }
                Box(Modifier.fillMaxWidth().padding(top = top, start = 16.dp, end = 16.dp), contentAlignment = Alignment.TopCenter) {
                    DialogueBox(line, enemy, stage, shown, onSkip, pointerX = speakerX, modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth())
                }
            }
            else -> {
                // Scene beside the board: the box sits at the foot of the scene, under the combatants.
                with(density) {
                    Box(
                        Modifier
                            .padding(start = sceneRect.left.toDp(), top = sceneRect.top.toDp())
                            .size(sceneRect.width.toDp(), sceneRect.height.toDp())
                            .padding(12.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        DialogueBox(line, enemy, stage, shown, onSkip, pointerX = speakerX, modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogueBox(line: Line, foe: EnemyDef, foeStage: Int, shown: Int, onSkip: () -> Unit, pointerX: Float?, modifier: Modifier) {
    // A guest brings their own portrait and the name Wren gave them.
    val visitor = line.guest?.let { com.starwright.game.logic.Campaign.byId(it.enemyId) }
    val enemy = visitor ?: foe
    val stage = if (visitor == null) foeStage else 0
    val t = rememberIdlePhase()
    val blink by rememberInfiniteTransition(label = "more").animateFloat(0.3f, 1f, infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse), label = "blink")
    val nameColor = when (line.speaker) {
        Speaker.WREN -> Palette.Teal
        Speaker.ENEMY -> if (enemy.boss) Palette.Gold else Palette.Rose
        Speaker.GUEST -> Palette.Gold
        Speaker.NARRATOR -> Palette.Mist
    }
    var left by remember { mutableFloatStateOf(0f) }
    Row(
        modifier
            // One fixed size for every line, so the box never jumps: room for the longest line at full size.
            .height(DIALOGUE_H)
            .onGloballyPositioned { left = it.boundsInRoot().left }
            .drawBehind {
                // A small pointer on the top edge, aimed at the speaker.
                if (pointerX != null) {
                    val x = (pointerX - left).coerceIn(28.dp.toPx(), size.width - 28.dp.toPx())
                    val h = 11.dp.toPx()
                    val tip = Path().apply { moveTo(x - h, 1f); lineTo(x, -h); lineTo(x + h, 1f); close() }
                    drawPath(tip, nameColor.copy(alpha = 0.85f))
                }
            }
            .background(Palette.NightHigh.copy(alpha = 0.96f), RoundedCornerShape(20.dp))
            .border(1.5.dp, nameColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val creature = com.starwright.game.ui.art.rememberCreature(enemy)
        val clock = com.starwright.game.ui.art.rememberFrameClock()
        if (line.speaker == Speaker.WREN) {
            com.starwright.game.ui.art.wren.WrenFigure(Modifier.size(64.dp).background(Palette.Night, RoundedCornerShape(14.dp)), headOnly = true)
        } else Canvas(
            Modifier
                .size(64.dp)
                .background(Palette.Night, RoundedCornerShape(14.dp)),
        ) {
            when (line.speaker) {
                // The portrait matches the battle: a finale in its second phase shows its second look.
                Speaker.ENEMY, Speaker.GUEST -> if (creature != null) {
                    val pad = size.minDimension * 0.08f
                    inset(pad) { drawCreature(creature, enemy, clock.value, t, stage) }
                } else drawEnemy(enemy.look, t, enemy.role == com.starwright.game.logic.Role.ELITE, stage)
                else -> {
                    val r = size.minDimension * 0.28f
                    drawPath(starPath(center.x, center.y, r, r * 0.35f), Palette.GoldPale.copy(alpha = 0.6f + 0.4f * blink))
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (line.speaker) { Speaker.WREN -> "Wren"; Speaker.ENEMY -> enemy.name; Speaker.GUEST -> line.guest?.label.orEmpty(); Speaker.NARRATOR -> "" },
                    color = nameColor, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f),
                )
                Text(
                    "Skip ▸▸",
                    color = Palette.Mist,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(Palette.Dusk, RoundedCornerShape(50))
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // The whole line is laid out (invisibly) so the typed part wraps where the finished line will.
                val style = androidx.compose.ui.text.TextStyle(
                    color = if (line.speaker == Speaker.NARRATOR) Palette.Mist else Color.White,
                    fontStyle = if (line.speaker == Speaker.NARRATOR) FontStyle.Italic else FontStyle.Normal,
                    fontSize = 16.sp, lineHeight = 20.sp,
                )
                Text(line.text, style = style.copy(color = Color.Transparent), maxLines = 4)
                Text(line.text.take(shown), style = style, maxLines = 4)
                Text(
                    if (shown < line.text.length) " " else "▾",
                    color = Palette.Gold,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.BottomEnd).alpha(blink),
                )
            }
        }
    }
}

/** The battle's top bar height (see BattleHeader), left free for taps during dialogue. */
private val HEADER_H = 60.dp

/** Every dialogue box's height: a name row and four lines of text. */
private val DIALOGUE_H = 140.dp

/** A pulsing red edge when Wren is close to falling. */
@Composable
fun LowHealthVignette(vitality: Float, active: Boolean) {
    if (!active || vitality >= 0.3f) return
    val beat by rememberInfiniteTransition(label = "heart").animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "beat")
    // Two quick beats, then rest.
    val pulse = when {
        beat < 0.12f -> beat / 0.12f
        beat < 0.24f -> 1f - (beat - 0.12f) / 0.12f
        beat < 0.36f -> (beat - 0.24f) / 0.12f * 0.7f
        beat < 0.5f -> 0.7f * (1f - (beat - 0.36f) / 0.14f)
        else -> 0f
    }
    val strength = (0.3f - vitality) / 0.3f
    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            Brush.radialGradient(
                0.55f to Color.Transparent,
                1f to Palette.Rose.copy(alpha = (0.18f + 0.3f * pulse) * (0.5f + 0.5f * strength)),
                center = center,
                radius = size.maxDimension * 0.75f,
            ),
        )
    }
}
