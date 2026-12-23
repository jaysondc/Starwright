package com.starwright.game.ui.battle

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.core.FastOutSlowInEasing
import com.starwright.game.logic.EnemyEvent
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.*
import com.starwright.game.ui.Stage
import com.starwright.game.ui.SceneKind
import com.starwright.game.ui.battle.fx.EnemyTiming
import com.starwright.game.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.math.sin

internal fun Int.burnTurns() = Int.SIZE_BITS - countLeadingZeroBits()

@Composable
internal fun WordChime(aim: WordPreview?) {
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 26) }.getOrNull() }
    DisposableEffect(tone) { onDispose { tone?.release() } }
    LaunchedEffect(aim?.word) {
        if (aim != null) {
            delay(100)
            tone?.startTone(if (aim.tier >= 2) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, 135)
        }
    }
}

private fun reply(enemy: EnemyDef, move: EnemyMove) = when (move) {
    is EnemyMove.Thorn, is EnemyMove.Barbs -> "A pointed remark."
    is EnemyMove.Daze -> "Which of you said that?"
    is EnemyMove.Freeze, is EnemyMove.Rime -> "Cold letters!"
    is EnemyMove.Smoulder, is EnemyMove.Scorch -> "My sleeves!"
    is EnemyMove.Root -> "Mind the garden."
    is EnemyMove.Pilfer -> "That pocket was buttoned!"
    is EnemyMove.Shadow -> "I know where they shine."
    is EnemyMove.Mute -> "…!"
    is EnemyMove.Venom -> "That is not ink."
    is EnemyMove.Wound -> "Only a margin tear."
    is EnemyMove.Hex -> "I'll read the fine print."
    is EnemyMove.Wilt -> "Poor thing wanted water."
    is EnemyMove.Wildfire -> "Not the top shelf!"
    is EnemyMove.Reflect -> "I look tired in that one."
    is EnemyMove.Stasis -> "Wake up, you lot."
    is EnemyMove.Stun -> "Which way is up?"
    EnemyMove.Petrify -> "Can't… quite… move."
    else -> when (enemy.id) {
        "gloomwisp" -> "Quite a spark for a speck."
        "murk_moth" -> "Off the parchment!"
        "brine_lurker" -> "Salt in my ink again."
        "rust_owl" -> "I heard that hinge."
        "cinder_jackal" -> "Bad dog. Good aim."
        "lampless_king" -> "Mind your crown."
        else -> "A blot on my chart."
    }
}

@Composable
internal fun BoxScope.BattleFeedback(
    state: BattleState, stage: Stage, aim: WordPreview?, enemyMs: Float, walk: Float,
    loot: List<Item>, heroX: Float, enemyX: Float, ground: Float, onSkip: () -> Unit = {},
) {
    val victory = stage.scene?.kind == SceneKind.VICTORY
    val drop = remember(state.enemy.id) { Animatable(0f) }
    LaunchedEffect(victory) { if (victory) drop.animateTo(1f, tween(960)) }
    val progress = (walk * 1.8f).coerceAtMost(1f)
    val items = if (victory) state.drops else if (progress < 1f) loot else emptyList()
    items.forEachIndexed { i, item ->
        Canvas(Modifier.size(32.dp).graphicsLayer {
            val p = drop.value
            translationX = enemyX + (i - (items.size - 1) / 2f) * size.width -
                (if (victory) 0f else (enemyX - heroX) * progress) - size.width / 2
            translationY = ground - size.height - if (victory) ground * (.32f * (1-p) + .24f * sin(p * 3.14159f))
                else progress * progress * ground * .28f
            alpha = if (victory) (p * 4).coerceAtMost(1f) else 1-progress
        }) {
            drawCircle(Palette.NightHigh)
            drawItemIcon(item)
        }
    }
    val act = stage.enemyAct
    val landed = act != null && enemyMs >= EnemyTiming.of(act.move).impactMs
    val words = when {
        aim != null -> WrenCallouts.preview(state.enemy.id, state.turn, aim)
        landed && (state.turn + state.enemy.id.length) % 3 == 0 -> reply(state.enemy, act.move)
        else -> null
    }
    if (words != null && stage.scene == null) {
        // These are Wren's reactions, including her replies after a hit.
        Text(words, color = Palette.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart).graphicsLayer {
                translationX = (heroX - size.width / 2).coerceAtLeast(0f)
            }.background(Palette.GoldPale, RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 4.dp))
    }
    val speed = LocalTileSettings.current.speed
    stage.strike?.takeIf { it.id == state.lastStrike?.id }?.let { cast ->
        Beats(remember(cast.id, speed) { Pacing.strike(cast, speed) }, cast.id)
    }
    // A tap on the stage during the enemy's turn skips ahead to the settled board.
    if (stage.announce != null || stage.enemyAct != null) {
        Box(Modifier.matchParentSize().clickable(remember { MutableInteractionSource() }, indication = null, onClick = onSkip))
    }
    if (stage.announce != null || (act != null && !landed)) return
    // 2–3. What it did, one beat at a time.
    if (stage.beats.isNotEmpty()) Beats(stage.beats, stage.beatsId)
}

/** The enemy's move about to land: its badge and name, popped in. */
@Composable
internal fun MoveBanner(state: BattleState, event: EnemyEvent) {
    val pop = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) { pop.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
    val (glyph, family) = if (event.frozen) Glyph.FROZEN to StatusFamily.COLD else event.move.glyph()
    Row(
        Modifier.graphicsLayer { alpha = pop.value; val k = 0.85f + 0.15f * pop.value; scaleX = k; scaleY = k }
            .background(Palette.Night.copy(alpha = .94f), RoundedCornerShape(50))
            .border(1.5.dp, family.color.copy(alpha = .7f), RoundedCornerShape(50))
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusBadge(glyph, family, null, 30.dp)
        Text(when {
            event.frozen -> "Comet · Frozen"
            event.move == EnemyMove.Rest -> "Hushed · Skipped"
            else -> state.enemy.attackName(event.move).removePrefix("The ")
        }, color = Palette.GoldPale,
            fontFamily = com.starwright.game.ui.theme.Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
    }
}

/** Beats in their lanes: Wren's on the left, the enemy's on the right, each shown at its time for its read time. */
@Composable
private fun BoxScope.Beats(beats: List<Beat>, id: Long) {
    Column(Modifier.align(Alignment.CenterStart).padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        beats.filter { it.lane == Lane.HERO }.forEachIndexed { i, b -> BeatChip(b, id, i) }
    }
    Column(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        beats.filter { it.lane == Lane.ENEMY }.forEachIndexed { i, b -> BeatChip(b, id, i) }
    }
}

@Composable
private fun BeatChip(beat: Beat, id: Long, index: Int) {
    val opacity = remember(id, index) { Animatable(0f) }
    LaunchedEffect(id, index) {
        delay(beat.startMs.toLong())
        opacity.animateTo(1f, tween(120))
        delay((beat.holdMs - 120).coerceAtLeast(0).toLong())
        opacity.animateTo(0f, tween(Pacing.FADE_MS))
    }
    Row(
        Modifier.graphicsLayer {
            alpha = opacity.value
            translationY = (1 - opacity.value) * size.height * .4f
        }.background(Palette.Night.copy(alpha = .92f), RoundedCornerShape(50))
            .padding(start = if (beat.badge != null) 3.dp else 9.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        beat.badge?.let { (g, f) -> StatusBadge(g, f, null, 20.dp) }
        Text(beat.text, color = beat.color, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}
