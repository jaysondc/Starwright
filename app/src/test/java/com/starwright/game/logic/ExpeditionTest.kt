package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExpeditionTest {
    private val setup = ExpeditionSetup(belt = listOf(Item.DEWDROP))
    private fun begin(area: Int) = Expedition.prepare(area).depart(setup, Random(1))
    private fun Expedition.win() = finish(start!!.copy(phase = Phase.VICTORY, enemyHp = 0))
    private fun Expedition.lose() = finish(start!!.copy(phase = Phase.DEFEAT, heroHp = 0))
    private fun Expedition.arrive() = arrive(Random(1), HeroStats.BASE)

    private fun clear(area: Int, takeElite: Boolean): Expedition {
        val chapter = Campaign.chapters.single { it.number == area }
        val expected = chapter.battles.filter { takeElite || it.role != Role.ELITE }
        var run = CampaignSave.MapState().withGuardianGear().prepare(area).depart(ExpeditionSetup(), Random(1))
        var forks = 0
        for ((i, enemy) in expected.withIndex()) {
            assertEquals(enemy.id, run.enemyId)
            assertEquals(ExpeditionStage.ENCOUNTER, run.stage)
            val result = run.win()
            assertEquals(ExpeditionStage.RESULT, result.stage)
            run = result.leaveResult()
            if (run.stage == ExpeditionStage.FORK) {
                forks++
                assertTrue(enemy.role in listOf(Role.REGULAR, Role.VETERAN))
                assertTrue(expected[i + 1].role != Role.REGULAR)
                run = run.chooseRoute(takeElite)
            }
            if (i < expected.lastIndex) run = run.arrive()
        }
        assertEquals(chapter.battles.count { it.role == Role.ELITE }, forks)
        assertEquals(takeElite && forks == 1, run.eliteWon)
        assertEquals(ExpeditionStage.COMPLETE, run.stage)
        return run
    }

    @Test fun bothRoutesAcrossCampaign() {
        for (chapter in Campaign.chapters) {
            clear(chapter.number, false)
            clear(chapter.number, true)
        }
        assertEquals("lampless_king", clear(1, true).enemyId)
        assertEquals("wick", clear(7, false).enemyId)
        assertEquals(Role.FINALE, Campaign.byId(clear(20, true).enemyId)?.role)
    }

    @Test fun cannotSkipOrAdvanceTwice() {
        val prep = Expedition.prepare(1)
        val boss = BattleEngine.start(checkNotNull(Campaign.byId("lampless_king")), Random(1))
        assertEquals(prep.enemyId, prep.depart(setup, Random(1)).start!!.enemy.id)
        val fight = begin(1)
        assertThrows(IllegalArgumentException::class.java) { fight.finish(boss.copy(phase = Phase.VICTORY)) }
        assertThrows(IllegalArgumentException::class.java) { fight.finish(fight.start!!) }
        val result = fight.win()
        assertThrows(IllegalStateException::class.java) { result.win() }
        val walk = result.leaveResult()
        assertThrows(IllegalStateException::class.java) { walk.leaveResult() }
        assertNotEquals(boss.enemy.id, walk.arrive().start!!.enemy.id)
        assertThrows(IllegalStateException::class.java) { walk.arrive().arrive() }
        assertThrows(IllegalStateException::class.java) { walk.chooseRoute(true) }
    }

    @Test fun retriesAndAttemptHistorySurviveEliteChoice() {
        val fight = begin(2)
        val totals = ExpeditionRecords(turns = 4, itemsUsed = 1)
        var run = fight.finish(fight.start!!.copy(phase = Phase.DEFEAT, usedNewLetters = true, turn = 4, spent = listOf(Item.DEWDROP)))
        assertSame(fight.start, run.start)
        run = run.retry()
        repeat(3) { i ->
            run = run.win().leaveResult()
            if (i < 2) run = run.arrive()
        }
        run = run.chooseRoute(true).arrive().lose()
        assertEquals(0, run.retriesLeft)
        assertFalse(run.eliteWon)
        assertThrows(IllegalStateException::class.java) { run.chooseRoute(false) }
        val failed = run.retry().lose()
        assertEquals(ExpeditionStage.DEFEAT, failed.stage)
        assertTrue(failed.usedNewLetters)
        assertEquals(totals.copy(turns = 9), failed.records)
        assertThrows(IllegalStateException::class.java) { failed.retry() }
    }

    @Test fun departureLocksGearAndKeepsOnlyTheNewOpening() {
        val belt = mutableListOf(Item.DEWDROP)
        val prep = Expedition.prepare(1)
        val first = prep.depart(ExpeditionSetup(belt = belt), Random(1))
        belt.clear()
        assertEquals(setup, first.setup)
        assertThrows(IllegalArgumentException::class.java) {
            first.finish(first.start!!.copy(phase = Phase.VICTORY, belt = emptyList()))
        }
        val replay = Expedition.prepare(first.abandon(first.start).area)
        assertNotEquals(first.start!!.board, replay.depart(setup, Random(42)).start!!.board)
        assertEquals(2, replay.retriesLeft)
        assertEquals(ExpeditionRecords(), replay.records)
    }

    @Test fun replayAndAbandonmentRequireFreshPreparation() {
        val done = clear(2, true)
        assertThrows(IllegalStateException::class.java) { done.leaveResult() }
        val prep = Expedition.prepare(done.area)
        assertEquals(ExpeditionStage.PREPARATION, prep.stage)
        assertEquals(Campaign.chapters.single { it.number == 2 }.battles.first().id, prep.enemyId)
        assertNull(prep.start)
        assertNull(prep.setup)
        assertFalse(prep.eliteWon)
        val fled = begin(2).win().leaveResult().arrive().let { it.abandon(it.start) }
        assertEquals(ExpeditionStage.ABANDONED, fled.stage)
        assertThrows(IllegalStateException::class.java) { fled.depart(setup, Random(1)) }
        assertEquals(prep, Expedition.prepare(fled.area))
    }
}
