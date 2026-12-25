package com.starwright.game.ui.battle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Chapter
import com.starwright.game.logic.ExpeditionHistory
import com.starwright.game.logic.Tutorial
import com.starwright.game.ui.chapterThreats
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.Keyword
import com.starwright.game.ui.info.LocalInfo
import kotlinx.coroutines.delay

/** A card shown by itself the first time something turns up. [key] marks it as seen in the history. */
internal data class Tip(val key: String, val card: InfoCard)

/**
 * One-time tips: each hazard, ailment, celestial tile, chapter theme and companion explains itself once, on the first
 * of the player's turns it's there. The practice fight teaches the basics, so these pick up where it stops.
 */
internal object Tips {
    const val TENT = "tip.TENT"
    const val FORK = "tip.FORK"

    fun key(keyword: Keyword) = "tip.${keyword.name}"

    /** What a finished practice has already shown. */
    val taught = listOf(Keyword.ROOTED, Keyword.SCORCHED, Keyword.STAR, Keyword.NEBULA, Keyword.MOON, Keyword.AURORA).map(::key).toTypedArray()

    private val ailments = setOf(Keyword.SCORCHED, Keyword.DAZED, Keyword.MUTED, Keyword.BARBS, Keyword.VENOM, Keyword.WOUND,
        Keyword.STASIS, Keyword.STUNNED, Keyword.PETRIFIED, Keyword.HEXED)

    /** Relit the first chapter before there was a practice: this player knows the game, and only new threats are news. */
    fun veteran(history: ExpeditionHistory) = Tutorial.KEY !in history.heard && Campaign.chapter1.number in history.progress.relit

    /** The next tip due, most pressing first, or null. */
    fun next(state: BattleState, history: ExpeditionHistory): Tip? {
        val chapter = Campaign.chapterOf(state.enemy) ?: return null
        val threats = marks(state).filterIsInstance<Mark.Status>().map { it.card }.filter { it.subject in ailments } +
            state.board.tiles.mapNotNull { it.hazard }.distinct().map(InfoText::hazard)
        val old = veteran(history)
        val known = if (old) met(history) else emptySet()
        val due = buildList {
            threats.filter { it.subject !in known }.forEach { card -> add(Tip(key(card.subject!!), card)) }
            if (!old) {
                state.board.tiles.mapNotNull { it.shining }.distinct().forEach { add(Tip(key(InfoText.starKeyword(it)), InfoText.star(it))) }
                chapter.theme?.let { add(Tip("tip.THEME.${it.name}", InfoText.theme(it))) }
                state.familiar?.let { add(Tip("tip.COMPANION.${it.name}", InfoText.familiar(it, state))) }
            }
        }
        return due.firstOrNull { it.key !in history.heard }
    }

    private fun met(history: ExpeditionHistory): Set<Keyword> =
        Campaign.chapters.filter { it.number in history.progress.relit }.flatMap { c: Chapter -> chapterThreats(c) }.toSet()
}

/** Shows at most one due tip a turn, pinned until tapped away. [calm] is the player's turn with nothing else going on. */
@Composable
internal fun ShowTips(state: BattleState, history: ExpeditionHistory, calm: Boolean, seen: (String) -> Unit) {
    val info = LocalInfo.current
    var turn by remember(state.enemy.id) { mutableStateOf(-1) }
    LaunchedEffect(calm, state.turn, state.enemy.id) {
        if (!calm || turn == state.turn) return@LaunchedEffect
        delay(TIP_MS)
        if (info.card != null) return@LaunchedEffect
        val tip = Tips.next(state, history) ?: return@LaunchedEffect
        turn = state.turn
        info.show(tip.card, info.screenHeight, sticky = true)
        seen(tip.key)
    }
}

/** A breath after the turn starts, so the tip doesn't land on top of the last hit. */
private const val TIP_MS = 450L
