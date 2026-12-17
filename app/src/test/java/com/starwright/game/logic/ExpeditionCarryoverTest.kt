package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExpeditionCarryoverTest {
    private val random = Random(104)
    private val hero = HeroStats(maxHp = 68, moonlight = 5)

    private fun begin(): Expedition {
        val prep = Expedition.prepare(2, history = ExpeditionHistory(progress = ExpeditionProgress(setOf(7))))
        val gear = ExpeditionSetup(belt = listOf(Item.DEWDROP), companion = Charm.WICK)
        return prep.depart(gear, random, hero = hero)
    }

    private fun Expedition.win() = finish(start!!.copy(phase = Phase.VICTORY, enemyHp = 0)).leaveResult()
    private fun Expedition.fail() = finish(start!!.copy(phase = Phase.DEFEAT, heroHp = 0))

    @Test fun victoryCarriesRewardedTilesAndRefreshesCombatState() {
        val run = begin()
        val board = run.start!!.board.withStar(1, StarKind.MOON).withHazard(listOf(3), Hazard.ROOTED)
        val victory = run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0, heroHp = 2,
            board = board, ward = 16, dazed = true, muted = 2, scorch = 3, familiarCharge = 3)
        val walk = run.finish(victory).leaveResult()
        val next = walk.arrive(random, hero.copy(maxHp = 75)).start!!
        assertEquals(75, next.heroHp)
        assertEquals(next.enemy.maxHp, next.enemyHp)
        assertFalse(next.hasAilments)
        assertEquals(5, next.ward)
        assertEquals(0, next.familiarCharge)
        assertEquals(Charm.WICK, next.familiar)
        assertEquals(board.clearHazards(), next.board)
    }

    @Test fun retryRestoresOpeningWithoutRestoringSpentItemsOrErasingHistory() {
        val run = begin()
        val opening = run.start!!
        val spent = BattleEngine.useItem(opening.copy(heroHp = 1), Item.DEWDROP)
        val loss = spent.copy(phase = Phase.DEFEAT, heroHp = 0, enemyHp = 1,
            board = spent.board.withStar(2, StarKind.FLARE), turn = 7, moveIndex = 3,
            ward = 0, familiarCharge = 3, muted = 3, hardened = 2, usedNewLetters = true)
        val totals = ExpeditionRecords(turns = 7, itemsUsed = 1)
        val retry = run.finish(loss).retry()
        assertEquals(opening.copy(inventory = spent.inventory, expeditionStats = retry.history.stats), retry.start)
        assertEquals(totals, retry.records)
        assertTrue(retry.usedNewLetters)
        assertEquals(0, retry.start!!.available(Item.DEWDROP))
        assertThrows(IllegalStateException::class.java) { retry.retry() }
    }

    @Test fun thirdFaintAcrossThreeEnemiesEndsArea() {
        val second = begin().fail().retry().win().arrive(random, hero)
        assertEquals(1, second.retriesLeft)
        val third = second.fail().retry().win().arrive(random, hero)
        assertEquals(0, third.retriesLeft)
        val lost = third.fail()
        assertEquals(ExpeditionStage.DEFEAT, lost.stage)
        assertThrows(IllegalStateException::class.java) { lost.retry() }
        val tent = lost.prepareAgain()
        assertEquals(ExpeditionStage.PREPARATION, tent.stage)
        assertEquals(begin().enemyId, tent.enemyId)
        assertEquals(2, tent.retriesLeft)
        assertNull(tent.start)
        assertNull(tent.carriedBoard)
        assertNull(tent.setup)
    }

    @Test fun preparingAgainKeepsSpendingAndRollsAFreshBoard() {
        val run = begin()
        val spent = BattleEngine.useItem(run.start!!.copy(heroHp = 1), Item.DEWDROP)
        val lost = run.finish(spent.copy(phase = Phase.DEFEAT)).retry().fail().retry().fail()
        val tent = lost.prepareAgain()
        val fresh = tent.depart(ExpeditionSetup(belt = listOf(Item.DEWDROP)), random)
        assertEquals(0, fresh.inventory[Item.DEWDROP])
        assertTrue(fresh.temporaryDewdrop)
        assertNotEquals(run.start!!.board, fresh.start!!.board)
        assertThrows(IllegalStateException::class.java) { lost.abandon() }
    }

    @Test fun burningEliteAwardsHaloOnceBeforeBossSnapshot() {
        val fork = begin().win().arrive(random, hero).win().arrive(random, hero).win()
        val elite = fork.chooseRoute(true).arrive(random, hero)
        val retry = elite.fail().retry()
        assertEquals(elite.enemyId, retry.enemyId)
        assertThrows(IllegalStateException::class.java) { retry.chooseRoute(false) }
        val victory = BattleEngine.enemyTurn(retry.start!!.copy(
            phase = Phase.ENEMY_TURN, enemyHp = 1, enemyScorch = 1, stolenStars = listOf(StarKind.COMET)
        ), random)
        val boss = retry.finish(victory).leaveResult().arrive(random, hero)
        val opening = boss.start!!
        assertEquals(Role.BOSS, opening.enemy.role)
        assertEquals(1, opening.board.tiles.count { it.star == StarKind.HALO })
        assertEquals(1, opening.board.tiles.count { it.star == StarKind.COMET })
        assertEquals(victory.inventory, opening.inventory)
        val again = boss.fail().retry()
        assertEquals(opening.copy(expeditionStats = again.history.stats), again.start)
        assertTrue(again.eliteWon)
        assertFalse(again.win().earnedMastery)
    }
}
