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

    @Test fun aCompanionCleansesInATurnOfItsOwnAfterTheHazardsHaveLanded() {
        val start = ready(EnemyMove.Thorn(2, 6)).copy(
            companion = Charm.MOTH_GUIDE, familiarCharge = Charms.FAMILIAR_TURNS,
        )
        val turn = BattleEngine.enemyTurnSteps(start, Random(2))
        assertEquals(2, turn.moved.board.hazardPositions.size)
        assertEquals(turn.moved.board.hazardPositions.toSet(), requireNotNull(turn.familiar).tiles.toSet())
        assertTrue(turn.after.board.hazardPositions.isEmpty())
        assertEquals(turn.after, BattleEngine.enemyTurn(start, Random(2)))
        val beats = Pacing.enemy(requireNotNull(turn.after.lastEnemy), BattleSpeed.STANDARD).map { it.text }
        assertTrue("Thorned ×2" in beats)
        assertFalse(beats.any { it.startsWith("Cleansed") })
    }

    @Test fun aCompanionWithNothingToDoTakesNoTurn() {
        val start = ready(EnemyMove.Strike(5, 5)).copy(companion = Charm.WICK, familiarCharge = Charms.FAMILIAR_TURNS)
        val turn = BattleEngine.enemyTurnSteps(start, Random(2))
        assertNull(turn.familiar)
        assertTrue(turn.after.familiarCharge >= Charms.FAMILIAR_TURNS)
    }

    @Test fun thePreviewIsTheDamageThatLandsWindUpIncluded() {
        for (windUp in listOf(false, true)) {
            val start = ready(EnemyMove.Strike(7, 7)).copy(windUp = windUp, phase = Phase.PLAYER_TURN)
            val shown = requireNotNull(BattleEngine.incoming(start))
            // Ward is left for the player to set against it.
            assertEquals(shown, BattleEngine.incoming(start.copy(ward = 5)))
            val after = BattleEngine.enemyTurn(start.copy(phase = Phase.ENEMY_TURN), Random(4))
            assertEquals(listOf(start.heroHp - after.heroHp), shown.low)
            assertEquals(shown.low, shown.high)
            assertEquals(if (windUp) 14 else 7, shown.low.sum())
        }
    }

    @Test fun blockedDamageIsReportedBeforeWhatGotThrough() {
        val start = ready(EnemyMove.Strike(10, 10)).copy(ward = 4)
        val beats = Pacing.enemy(requireNotNull(BattleEngine.enemyTurn(start, Random(2)).lastEnemy), BattleSpeed.STANDARD).map { it.text }
        assertEquals(beats.toString(), 2, beats.size)
        assertTrue(beats.toString(), "4" in beats[0] && "6" in beats[1])
    }

    @Test fun protectionReportsPreventedDamageInsteadOfFalseMultiHitDamage() {
        val start = ready(EnemyMove.Flurry(3, 8, 8)).copy(haloProtection = true, guard = 1)
        val after = BattleEngine.enemyTurn(start, Random(2))
        assertEquals(start.heroHp, after.heroHp)
        val beats = Pacing.enemy(requireNotNull(after.lastEnemy), BattleSpeed.STANDARD).map { it.text }
        assertEquals(listOf("21 prevented"), beats)
    }

    @Test fun wardAndAilmentsReportOnlyActualLoss() {
        val start = ready(EnemyMove.Flurry(3, 4, 4)).copy(ward = 14, scorch = 5, venomTurns = 1, venom = 2)
        assertEquals(0..0, BattleEngine.directForecast(start))
        val end = BattleEngine.enemyTurn(start, Random(3))
        assertEquals(5, start.heroHp - end.heroHp)
        assertEquals(listOf("14 blocked", "Scorch −3", "Venom −2"),
            Pacing.enemy(end.lastEnemy!!, BattleSpeed.STANDARD).map { it.text })
    }

    @Test fun aKeeperShieldCanBlockOnlyTheLingeringDamage() {
        val start = ready(EnemyMove.Rest).copy(companion = Charm.LANTERN_KEEPER,
            haloProtection = true, venomTurns = 1, venom = 4)
        val end = BattleEngine.enemyTurn(start, Random(3))
        assertEquals(start.heroHp, end.heroHp)
        assertEquals("4 prevented", Pacing.enemy(end.lastEnemy!!, BattleSpeed.STANDARD).first().text)
    }

    @Test fun forecastCoversMovesAcrossAllStagesAndDefenses() {
        val random = Random(58)
        Campaign.battles.forEach { enemy ->
            val base = BattleEngine.start(enemy, random, hero = HeroStats(maxHp = 200))
            (listOf(enemy.pattern) + enemy.phases.map { it.pattern }).forEachIndexed { stage, moves ->
                for (i in moves.indices) for (variant in 0..3) {
                    val before = base.copy(stage = stage, moveIndex = i, phase = Phase.ENEMY_TURN,
                        guard = 3, ward = 8, damageBonusFifths = 450, windUp = variant == 1,
                        moonTurns = if (variant == 2) 1 else 0, weakened = variant == 3)
                    val forecast = BattleEngine.directForecast(before) ?: 0..0
                    val hit = BattleEngine.enemyTurn(before, random).lastEnemy!!.damage
                    assertTrue("${enemy.id} ${moves[i]} $hit outside $forecast", hit in forecast)
                }
            }
        }
    }
}
