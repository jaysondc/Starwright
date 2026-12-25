package com.starwright.game.ui.battle

import com.starwright.game.logic.BattleEngine
import com.starwright.game.logic.Board
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.EnemyEvent
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Hazard
import com.starwright.game.ui.debug.SAMPLE_MOVES
import com.starwright.game.ui.sampleEvent
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HitHapticsTest {
    private fun event(move: EnemyMove, hits: List<Int>, damage: Int = hits.sum(), absorbed: Int = 0) = EnemyEvent(1, move, hits, damage, absorbed, emptyList(), 0)
    private fun weight(wave: List<Buzz>) = wave.sumOf { it.ms * it.amp }

    @Test fun biggerHitsFeelBigger() {
        val felt = listOf(1, 5, 10, 20).map { weight(HitHaptics.hit(it, 50)) }
        assertEquals(felt.sorted().distinct(), felt)
        assertTrue(weight(HitHaptics.BLOCKED) < felt.first())
        (0..200).forEach { hp -> HitHaptics.hit(hp, 50).forEach { assertTrue(it.amp in 0..255 && it.ms > 0) } }
    }

    @Test fun eachBlowIsFeltOnceAndAWardedOneIsOnlyATap() {
        val flurry = HitHaptics.of(event(EnemyMove.Flurry(3, 3, 3), listOf(3, 3, 3)), 50)
        assertEquals(3, flurry.size)
        assertEquals(flurry.map { it.at }.sorted(), flurry.map { it.at })
        assertEquals(listOf(HitHaptics.BLOCKED), HitHaptics.of(event(EnemyMove.Strike(4, 4), listOf(4), 0, 4), 50).map { it.wave })
        assertTrue(HitHaptics.of(event(EnemyMove.Brace(5), emptyList()), 50).isEmpty())
    }

    @Test fun onlyNewHazardsCrackle() {
        val board = Board.fromLetters("CHARTSEEEEEEEEEE")!!
        val rooted = board.withHazard(listOf(1, 4), Hazard.ROOTED, 2)
        assertEquals(2, HitHaptics.fresh(board, rooted))
        assertEquals(0, HitHaptics.fresh(rooted, rooted))
        assertEquals(0, HitHaptics.fresh(rooted, board))
        assertTrue(HitHaptics.hazards(16).size <= 9)
    }

    @Test fun movesPlayedFromTheTesterCarryTheirRealDamage() {
        val state = BattleEngine.start(Campaign.battles.first(), Random(1))
        SAMPLE_MOVES.forEach { move ->
            val e = sampleEvent(state, move, Random(2))
            assertEquals("$move", BattleEngine.incoming(state, move) != null, e.damage > 0)
            assertEquals("$move", e.damage > 0, HitHaptics.of(e, 50).isNotEmpty())
        }
    }
}
