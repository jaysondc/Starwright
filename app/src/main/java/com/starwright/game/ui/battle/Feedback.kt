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
    is EnemyMove.Freeze, is EnemyMove.Rime -> "Cold letters!"
    is EnemyMove.Smoulder, is EnemyMove.Scorch -> "My sleeves!"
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
    if (words != null && stage.scene == null) {
        // These are Wren's reactions, including her replies after a hit.
        Text(words, color = Palette.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart).graphicsLayer {
                translationX = (heroX - size.width / 2).coerceAtLeast(0f)
            }.background(Palette.GoldPale, RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 4.dp))
    }
    stage.strike?.takeIf { it.id == state.lastStrike?.id }?.let { cast ->
        Column(Modifier.align(Alignment.CenterStart)) {
            if (cast.thornDamage > 0) Burst("♥ −${cast.thornDamage}", Palette.Rose, Alignment.CenterStart, cast.id)
            if (cast.healed > 0) Burst("♥ +${cast.healed}", Palette.Mint, Alignment.CenterStart, cast.id, 80)
            if (cast.wardGained > 0) Burst("◇ +${cast.wardGained} ward", Palette.Lilac, Alignment.CenterStart, cast.id, 160)
        }
    }
    if (act == null) return
    val move = act.move
    if (!landed) {
        Box(Modifier.align(Alignment.CenterEnd)) {
            Burst(if (act.frozen) "❄ Frozen" else move.sigil + "  " + state.enemy.attackName(move), Palette.GoldPale, Alignment.CenterEnd, act.id)
        }
        return
    }
    val status = if (act.resisted) "RESISTED" else when (move) {
        is EnemyMove.Daze -> "DAZED"
        is EnemyMove.Scorch -> "SCORCHED"
        is EnemyMove.Mute -> "MUTED"
        is EnemyMove.Barbs -> "BARBED"
        is EnemyMove.Brace -> "BRACED"
        is EnemyMove.Harden -> "HARDENED"
        is EnemyMove.WindUp -> "CHARGED ×2"
        is EnemyMove.Rest -> if (act.frozen) "FROZEN" else "HUSHED"
        is EnemyMove.Pilfer -> "PILFER"
        else -> if (act.targets.isEmpty()) null else move.intent().substringBefore(' ').uppercase() + " ×${act.targets.size}"
    }
    // Give each side a separate lane and stagger simultaneous effects inside it.
    val self = move is EnemyMove.Brace || move is EnemyMove.Harden || move is EnemyMove.WindUp || move is EnemyMove.Rest
    Column(Modifier.align(Alignment.CenterStart)) {
        val hurt = act.damage + act.scorchTaken
        if (hurt > 0) Burst("♥ −$hurt", Palette.Rose, Alignment.CenterStart, act.id)
        if (act.absorbed > 0) Burst("◇ ${act.absorbed} ward", Palette.Mint, Alignment.CenterStart, act.id, 85)
        if (!self && status != null) Burst("✧ $status", if (status == "RESISTED") Palette.Mint else Palette.Lilac,
            Alignment.CenterStart, act.id, 160)
    }
    Column(Modifier.align(Alignment.CenterEnd), horizontalAlignment = Alignment.End) {
        if (act.burned > 0) Burst("✹ −${act.burned}", Palette.Rose, Alignment.CenterEnd, act.id)
        if (act.healed > 0) Burst("♥ +${act.healed}", Palette.Mint, Alignment.CenterEnd, act.id, 80)
        if (self) Burst("◆ $status", Palette.Gold, Alignment.CenterEnd, act.id, 160)
    }
}

@Composable
private fun Burst(text: String, tint: androidx.compose.ui.graphics.Color, side: Alignment, id: Long, lag: Int = 0) {
    val opacity = remember(id, text) { Animatable(0f) }
    LaunchedEffect(id, text) {
        delay(lag.toLong())
        opacity.animateTo(1f, tween(120))
        delay(780)
        opacity.animateTo(0f, tween(150))
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp), contentAlignment = side) {
        Text(text, color = tint, fontSize = 13.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.graphicsLayer {
                alpha = opacity.value
                translationY = (1 - opacity.value) * size.height * .4f
            }.background(Palette.Night.copy(alpha = .92f), RoundedCornerShape(9.dp)).padding(horizontal = 7.dp, vertical = 3.dp))
    }
}
