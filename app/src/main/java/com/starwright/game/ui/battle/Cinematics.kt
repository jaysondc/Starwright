package com.starwright.game.ui.battle


import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.animation.core.Animatable
import com.starwright.game.ui.battle.fx.FxAnchors
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.starwright.game.logic.EnemyDef
import com.starwright.game.ui.Scene
import com.starwright.game.ui.SceneKind
import com.starwright.game.ui.theme.Palette

/** "Tap to go on", fading in [afterMs] after a card that waits for the player appears. */
@Composable
internal fun TapCue(afterMs: Int, modifier: Modifier = Modifier) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(afterMs.toLong()); shown.animateTo(1f, tween(400)) }
    val pulse by rememberInfiniteTransition(label = "cue").animateFloat(0.65f, 1f, infiniteRepeatable(tween(900), androidx.compose.animation.core.RepeatMode.Reverse), label = "p")
    androidx.compose.material3.Text(
        "Tap to go on", color = Palette.GoldPale, fontFamily = com.starwright.game.ui.theme.Fonts.heading,
        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 15.sp,
        modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 14.dp).graphicsLayer { alpha = shown.value * pulse }
            .background(Palette.Night.copy(alpha = 0.7f), CircleShape).padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

/** The story beats around a battle: title card, dialogue, the dark of defeat, and running away. */
@Composable
fun SceneOverlay(scene: Scene, enemy: EnemyDef, anchors: FxAnchors, onAdvance: () -> Unit, onSkip: () -> Unit, stage: Int = 0, onSkipWalk: () -> Unit = {}, onSkipTitle: () -> Unit = {}, onCutsceneEnd: () -> Unit = {}) {
    when {
        scene.cutscene != null -> com.starwright.game.ui.cutscene.CutscenePlayer(scene.cutscene, onCutsceneEnd)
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
        scene.inDialog -> StoryDialogue(scene, enemy, anchors, stage, onAdvance, onSkip)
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
