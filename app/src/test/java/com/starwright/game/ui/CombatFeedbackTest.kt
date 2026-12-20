package com.starwright.game.ui

import com.starwright.game.logic.*
import com.starwright.game.ui.battle.BattleSpeed
import com.starwright.game.ui.battle.Pacing
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CombatFeedbackTest {
    private fun ready(move: EnemyMove, charms: List<Charm> = emptyList()): BattleState =
        BattleEngine.start(Campaign.chapter1.battles.first(), Random(1), charms = charms)
            .copy(phase = Phase.ENEMY_TURN, forcedMove = move)

    @Test fun aResistedHazardStillDealsItsDirectDamage() {
        val start = ready(EnemyMove.Hollow(2, 6), listOf(Charm.STONE_SCRIPT))
        val after = BattleEngine.enemyTurn(start, Random(2))
        val event = requireNotNull(after.lastEnemy)
        assertEquals(start.heroHp - 6, after.heroHp)
        assertTrue(after.board.hazardPositions.isEmpty())
        assertEquals("Resisted", Pacing.status(event)?.first)
    }

    @Test fun aHazardWithNoEligibleTilesExplainsWhyItMissed() {
        val start = ready(EnemyMove.Root(2, 2, 6))
        val board = start.board.tiles.indices.fold(start.board) { b, p -> b.light(p) }
        val after = BattleEngine.enemyTurn(start.copy(board = board), Random(2))
        assertEquals("No eligible tiles", Pacing.status(requireNotNull(after.lastEnemy))?.first)
    }

    @Test fun immediateCompanionCleanseShowsBothTheHazardAndTheCleanse() {
        val start = ready(EnemyMove.Thorn(2, 6)).copy(
            companion = Charm.MOTH_GUIDE, familiarCharge = Charms.FAMILIAR_TURNS,
        )
        val after = BattleEngine.enemyTurn(start, Random(2))
        assertTrue(after.board.hazardPositions.isEmpty())
        val beats = Pacing.enemy(requireNotNull(after.lastEnemy), BattleSpeed.STANDARD).map { it.text }
        assertTrue("Thorned ×2" in beats)
        assertTrue("Cleansed ×2" in beats)
    }

    @Test fun protectionReportsPreventedDamageInsteadOfFalseMultiHitDamage() {
        val start = ready(EnemyMove.Flurry(3, 8, 8)).copy(haloProtection = true, guard = 1)
        val after = BattleEngine.enemyTurn(start, Random(2))
        assertEquals(start.heroHp, after.heroHp)
        val beats = Pacing.enemy(requireNotNull(after.lastEnemy), BattleSpeed.STANDARD).map { it.text }
        assertEquals(listOf("21 prevented"), beats)
    }
}
