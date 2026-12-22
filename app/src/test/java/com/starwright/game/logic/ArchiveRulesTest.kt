package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ArchiveRulesTest {
    private val words = WordList(setOf("star", "stare"))
    private val random = Random(721)

    private fun ready(id: String) = BattleEngine.start(Campaign.byId(id)!!, random).copy(
        board = Board.fromLetters("STARELNOMITBAPES")!!,
        selection = (0..3).toList(),
    )

    @Test fun jumbleReplacesOnlyPlainLettersOnceOnBothBoards() {
        for (shape in BoardShape.entries) {
            val board = Board.generate(random, shape).withStar(0, StarKind.AURORA)
                .withHazard(listOf(1), Hazard.ROOTED)
            val (changed, targets) = board.jumble(board.size, random)
            assertEquals((2 until board.size).toSet(), targets.toSet())
            assertEquals(board[0], changed[0])
            assertEquals(board[1], changed[1])
            assertTrue(targets.all { board[it].letter != changed[it].letter })
            assertEquals(changed, changed.drift(random))
        }
        val golem = ready("page_golem").copy(moveIndex = 1, phase = Phase.ENEMY_TURN, selection = emptyList())
        assertTrue((golem.nextMove as EnemyMove.Babble).reroll)
        assertEquals(3, BattleEngine.enemyTurn(golem, random).lastEnemy!!.targets.size)
    }

    @Test fun shieldBlocksShortWordsButAllowsTileEffectsAndExpiresAfterThreeTurns() {
        val start = ready("index_golem")
        val short = start.copy(board = start.board.withStar(0, StarKind.STAR), turn = 3)
        val cast = BattleEngine.cast(short, words, random)
        assertEquals(start.enemyHp, cast.enemyHp)
        assertEquals(2, cast.starPoisonTurns)
        assertTrue(BattleEngine.preview(start.copy(selection = (0..4).toList()), words).totalDamage > 0)
        val after = BattleEngine.enemyTurn(cast, random)
        assertEquals(start.enemyHp - start.poisonDamage, after.enemyHp)
        assertEquals(0, after.wordShieldTurns)
        assertTrue(BattleEngine.preview(start.copy(turn = after.turn), words).totalDamage > 0)
    }

    @Test fun saintPurifiesOnTransitionOnlyIncludingTheTriggeringWord() {
        val start = ready("fractured_saint")
        val afflicted = start.copy(enemyHp = start.enemyHp / 2 + 1, enemyScorch = 4,
            bleedPower = 3, bleedTurns = 2, celestialBurn = 5, celestialBurnTurns = 2,
            board = start.board.withStar(0, StarKind.STAR).withStar(1, StarKind.COMET))
        val shifted = BattleEngine.cast(afflicted, words, random)
        assertEquals(1, shifted.stage)
        assertTrue(shifted.frozen)
        assertEquals(0, shifted.starPoisonTurns + shifted.bleedPower + shifted.bleedTurns +
            shifted.celestialBurn + shifted.celestialBurnTurns + shifted.enemyScorch)
        assertTrue(BattleEngine.cast(afflicted.copy(stage = 1), words, random).starPoisonTurns > 0)
    }

    @Test fun debugRatePreservesFractionalBonuses() {
        assertEquals("0%", AdaptiveDamage.percent(0))
        assertEquals("24.6%", AdaptiveDamage.percent(123))
        assertEquals("175%", AdaptiveDamage.percent(875))
    }
}
