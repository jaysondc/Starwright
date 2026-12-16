package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExpeditionRedrawTest {
    private val random = Random(105)
    private fun begin(area: Int = 1) = Expedition.prepare(area).depart(ExpeditionSetup(), random)
    private fun BattleState.win() = copy(phase = Phase.VICTORY, enemyHp = 0)

    @Test fun shuffleOnlyChangesThePreview() {
        val run = begin(7)
        val battle = run.start!!
        val home = battle.board.tiles.toList()
        val order = BattleEngine.previewOrder(battle.board, random)
        assertNotEquals(home.indices.toList(), order)
        assertEquals(home.indices.toList(), order.sorted())
        assertEquals(home, battle.board.tiles)
        assertEquals(1, battle.turn)
        assertTrue(run.masteryEligible(battle))
        assertTrue(run.finish(battle.win()).earnedMastery)
    }

    @Test fun automaticCorrectionAtArrivalKeepsTurnStarsAndEligibility() {
        val run = begin()
        val board = run.start!!.board.withStar(2, StarKind.MOON)
        val walk = run.finish(run.start!!.win().copy(board = board)).leaveResult()
        val next = walk.arrive(random, HeroStats.BASE) { candidate -> candidate[0].id != board[0].id }
        val corrected = next.start!!
        assertNotEquals(board[0].id, corrected.board[0].id)
        assertEquals(board[2], corrected.board[2])
        assertEquals(1, corrected.turn)
        assertEquals(Phase.PLAYER_TURN, corrected.phase)
        assertTrue(next.masteryEligible(corrected))
        assertEquals(1, Stats().afterBattle(corrected.win()).steadyWins)
    }

    @Test fun voluntaryRedrawDisqualifiesImmediatelyAndSurvivesResumeAndLaterFights() {
        val run = begin()
        val state = run.start!!.copy(muted = 2, selection = listOf(1))
        val drawn = BattleEngine.newLetters(state, random)
        assertTrue(drawn.selection.isEmpty())
        assertEquals(1, drawn.muted)
        assertEquals(Phase.ENEMY_TURN, drawn.phase)
        assertFalse(run.masteryEligible(drawn))
        assertSame(drawn, BattleEngine.newLetters(drawn, random))
        // Legacy BattleSave owns the redraw flag. Expedition stats travel separately.
        val decoded = checkNotNull(BattleSave.decode(BattleSave.encode(drawn), Campaign::byId))
        assertTrue(decoded.usedNewLetters)
        val resumed = decoded.copy(expeditionStats = drawn.expeditionStats)
        assertFalse(run.masteryEligible(resumed))
        val response = BattleEngine.enemyTurn(resumed, random)
        assertEquals(2, response.turn)
        assertTrue(response.heroHp < state.heroHp)
        assertSame(response, BattleEngine.enemyTurn(response, random))
        val win = response.win()
        assertEquals(0, Stats().afterBattle(win).steadyWins)
        val next = run.finish(win).leaveResult().arrive(random, HeroStats.BASE)
        assertFalse(next.masteryEligible(next.start))
        assertEquals(1, Stats().afterBattle(next.start!!.win()).steadyWins)
    }

    @Test fun redrawCleansEveryHazardBeforeRefillOnBothBoardSizes() {
        for (shape in BoardShape.entries) {
            val opening = BattleEngine.start(Campaign.chapter1.battles.first(), random, shape = shape)
            var board = opening.board
            Hazard.entries.forEachIndexed { i, hazard ->
                if (hazard != Hazard.ROOTED) board = board.withStar(i, StarKind.MOON)
                board = board.withHazard(listOf(i), hazard, 1)
            }
            val rootedStar = board.tiles.lastIndex
            board = board.withStar(rootedStar, StarKind.HALO).withHazard(listOf(rootedStar), Hazard.ROOTED)
            val drawn = BattleEngine.newLetters(opening.copy(board = board), random) { candidate ->
                assertTrue(candidate.tiles.all { it.hazard == null && it.hazardTurns == 0 })
                true
            }
            assertEquals(opening.heroHp, drawn.heroHp)
            board.tiles.forEachIndexed { i, old ->
                val tile = drawn.board[i]
                assertNull(tile.hazard)
                if (old.lit) assertEquals(old.copy(hazard = null, hazardTurns = 0), tile)
                else assertTrue(tile.id >= board.nextId)
            }
        }
    }

    @Test fun enemyCanApplyNewRootsAfterRedraw() {
        val opening = begin().start!!
        val drawn = BattleEngine.newLetters(opening.copy(
            board = opening.board.withHazard(listOf(1, 2), Hazard.ROOTED),
            forcedMove = EnemyMove.Root(1, 2, 0),
        ), random)
        assertTrue(drawn.board.tiles.none { it.hazard != null })
        val response = BattleEngine.enemyTurn(drawn, random)
        assertEquals(1, response.board.tiles.count { it.hazard == Hazard.ROOTED })
        assertEquals(2, response.turn)
    }

    @Test fun retryRestoresTheBoardButCannotUndoTheRedraw() {
        val run = begin(7)
        val drawn = BattleEngine.newLetters(run.start!!, random)
        val retry = run.finish(drawn.copy(phase = Phase.DEFEAT, heroHp = 0)).retry()
        assertEquals(run.start!!.board, retry.start!!.board)
        assertTrue(retry.usedNewLetters)
        assertFalse(retry.masteryEligible(retry.start))
        assertFalse(retry.finish(retry.start!!.win()).earnedMastery)
        val fresh = begin(7)
        assertTrue(fresh.masteryEligible(fresh.start))
    }

    @Test fun eligibilityEndsWhenTheEliteIsSkipped() {
        var run = begin(2)
        repeat(3) {
            run = run.finish(run.start!!.win()).leaveResult()
            if (run.stage == ExpeditionStage.WALK) run = run.arrive(random, HeroStats.BASE)
        }
        assertTrue(run.masteryEligible())
        assertTrue(run.chooseRoute(true).masteryEligible())
        assertFalse(run.chooseRoute(false).masteryEligible())
    }
}
