package com.starwright.game.ui.battle

import com.starwright.game.logic.*
import com.starwright.game.ui.info.Keyword
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class TipsTest {
    private val fresh = ExpeditionHistory(heard = setOf(Tutorial.KEY))
    private val old = ExpeditionHistory(progress = ExpeditionProgress(relit = setOf(1)))

    private fun fight(chapter: Int, hazard: Hazard? = null, star: StarKind? = null): BattleState {
        val state = BattleEngine.start(Campaign.chapter(chapter)!!.battles.first(), random = Random(4))
        val plain = state.board.tiles.map { it.copy(hazard = null, star = null) }
        return state.copy(board = state.board.copy(tiles = plain.mapIndexed { i, t ->
            if (i == 0 && hazard != null) t.copy(hazard = hazard, hazardTurns = 2) else if (i == 1 && star != null) t.copy(star = star) else t
        }))
    }

    @Test fun eachThingIsExplainedOnce() {
        val state = fight(1, Hazard.HOLLOWED, StarKind.COMET)
        var history = fresh
        val keys = generateSequence { Tips.next(state, history)?.key?.also { history = history.copy(heard = history.heard + it) } }.take(10).toList()
        assertEquals(listOf(Tips.key(Keyword.HOLLOWED), Tips.key(Keyword.COMET)), keys.take(2))
        assertEquals(keys.distinct(), keys)
        assertTrue(keys.size < 5)
        assertNull(Tips.next(state, history))
    }

    @Test fun thePracticeSparesItsOwnTips() {
        val taught = fresh.copy(heard = fresh.heard + Tips.taught)
        val key = Tips.next(fight(1, Hazard.ROOTED, StarKind.STAR), taught)?.key
        assertTrue(key.toString(), key == null || key.startsWith("tip.THEME"))
    }

    @Test fun playersFromBeforeThePracticeOnlyHearOfNewThreats() {
        assertTrue(Tips.veteran(old))
        assertNull(Tips.next(fight(2, star = StarKind.COMET), old))
        assertNull(Tips.next(fight(1, Hazard.HOLLOWED), old))
        assertEquals(Tips.key(Keyword.WILDFIRE), Tips.next(fight(2, Hazard.WILDFIRE), old)?.key)
    }

    /** They are saved in one comma-joined line. */
    @Test fun keysHoldNoCommas() = Keyword.entries.forEach { assertFalse(',' in Tips.key(it)) }
}
