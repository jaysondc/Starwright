package com.starwright.game.ui.battle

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
    is EnemyMove.Freeze, is EnemyMove.Rime -> "I liked that star warm."
    is EnemyMove.Scorch -> "My sleeves!"
    is EnemyMove.Root -> "Mind the garden."
    is EnemyMove.Pilfer -> "That pocket was buttoned!"
    is EnemyMove.Shadow -> "I know where they shine."
    is EnemyMove.Mute -> "…!"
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
    loot: List<Item>, heroX: Float, enemyX: Float, ground: Float,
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
        aim != null -> when {
            aim.tier >= 3 -> "That belongs in the sky."
            aim.word.length >= 5 -> "A fine find!"
            else -> "That fits."
        }
        landed && (state.turn + state.enemy.id.length) % 3 == 0 -> reply(state.enemy, act.move)
        else -> null
    }
    if (words != null) Text(words, color = Palette.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 4.dp)
            .background(Palette.GoldPale, RoundedCornerShape(12.dp, 12.dp, 12.dp, 2.dp)).padding(horizontal = 9.dp, vertical = 4.dp))
    if (act != null) {
        val move = act.move
        val status = when (move) {
            is EnemyMove.Daze -> if (state.dazed) "DAZED" else "RESISTED"
            is EnemyMove.Scorch -> if (state.message.contains("salt")) "RESISTED" else "SCORCHED"
            is EnemyMove.Mute -> if (state.muted > 0) "MUTED" else "RESISTED"
            is EnemyMove.Barbs -> "BARBED"
            is EnemyMove.Brace -> "BRACED"
            is EnemyMove.Harden -> "HARDENED"
            else -> null
        }
        val self = move is EnemyMove.Brace || move is EnemyMove.Harden
        Text(if (landed && status != null) status else move.sigil + "  " + move.intent().substringBefore(" ·"),
            color = if (landed) Palette.Gold else Palette.GoldPale, fontSize = 15.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.align(if (landed && status != null && !self) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(12.dp).background(Palette.Night.copy(alpha = .89f), RoundedCornerShape(10.dp)).padding(8.dp))
    }
}
