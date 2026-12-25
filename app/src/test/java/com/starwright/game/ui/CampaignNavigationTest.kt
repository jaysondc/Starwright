package com.starwright.game.ui

import com.starwright.game.logic.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class CampaignNavigationTest {
    private val map = CampaignSave.MapState()
    private fun TentVisit.go() = depart(Random(8), BoardShape.SQUARE, BattleEngine.ANY_BOARD)

    @Test fun firstVisitAndReplayAlwaysBeginAtFirstFight() {
        assertNull(map.visit(2))
        val run = map.visit(1)!!.go()
        assertEquals("gloomwisp", run.run.enemyId)
        val cleared = map.copy(history = ExpeditionHistory(progress = ExpeditionProgress(setOf(1))))
        assertEquals("gloomwisp", cleared.visit(1)!!.go().run.enemyId)
        assertEquals(Campaign.chapter(2)!!.battles.first().id, cleared.visit(2)!!.go().run.enemyId)
    }

    @Test fun chapterOnePacksItselfUntilItIsRelit() {
        val fresh = map.withGuardianGear()
        val first = fresh.visit(1)!!
        assertTrue(first.packsItself)
        // Nothing has been chosen yet, so Wren wears the one charm she owns.
        assertEquals(listOf(Charm.TRAIL_RATION), first.packed().selection.charms)
        assertEquals(listOf(Charm.TRAIL_RATION), first.packed().go().battle!!.charms)
        val relit = fresh.copy(history = fresh.history.copy(progress = fresh.history.progress.copy(relit = setOf(1)),
            owned = fresh.history.owned + Charm.BRASS_SPURS))
        assertFalse(relit.visit(1)!!.packsItself)
        assertFalse(relit.visit(2)!!.packsItself)
    }

    @Test fun lockedSlotsCannotBeSelected() {
        val visit = map.visit(1)!!
        assertThrows(IllegalArgumentException::class.java) {
            visit.select(ExpeditionSetup(belt = listOf(Item.DEWDROP, Item.EMBER_VIAL)))
        }
        assertThrows(IllegalArgumentException::class.java) { visit.select(ExpeditionSetup(companion = Charm.WICK)) }
        assertEquals(emptyList<Item>(), visit.go().battle!!.belt)
    }

    @Test fun replacementRequiresConsentAndCanceledVisitLeavesPauseIntact() {
        val profile = map.copy(history = ExpeditionHistory(progress = ExpeditionProgress(setOf(1))))
        val original = profile.visit(2)!!.select(ExpeditionSetup(belt = listOf(Item.DEWDROP))).go()
        val spent = BattleEngine.useItem(original.battle!!.copy(heroHp = 1), Item.DEWDROP)
        val paused = original.copy(battle = spent, paused = true)
        assertNull(paused.visit(2))
        assertNull(paused.visit(1))
        assertNull(paused.visit(3, confirmed = true))
        val tentative = paused.visit(1, confirmed = true)!!
        assertEquals(0, tentative.profile.inventory[Item.DEWDROP])
        assertTrue(tentative.equipment.offersTemporaryDewdrop)
        assertSame(spent, paused.battle)
        assertEquals(2, paused.run.area)
        assertEquals(1, tentative.go().run.area)
        assertTrue(tentative.go().battle!!.temporaryDewdrop)
    }

    @Test fun companionIsOptionalAndCannotBeChangedOnResume() {
        val progress = ExpeditionProgress((1..7).toSet(), setOf(1))
        val profile = map.copy(history = ExpeditionHistory(progress = progress, owned = setOf(Charm.FEATHER)),
            lastSetup = ExpeditionSetup(listOf(Charm.FEATHER), companion = Charm.WICK))
        val visit = profile.visit(7)!!
        val active = visit.go()
        val restored = ExpeditionSave.decode(ExpeditionSave.encode(active.copy(paused = true))) as CampaignSave.Active
        assertEquals(Charm.WICK, restored.battle!!.companion)
        assertTrue(restored.battle!!.isEnhanced(Charm.FEATHER))
        assertNull(restored.visit(7))
        val alone = restored.giveUp().visit(7)!!.select(visit.selection.copy(companion = null)).go()
        assertNull(alone.battle!!.companion)
    }

    @Test fun partialVictoriesCannotUnlockNextChapterOrSkipToBoss() {
        val active = map.visit(1)!!.go()
        val victory = active.copy(battle = active.battle!!.copy(phase = Phase.VICTORY, enemyHp = 0)).settle()
        val walk = victory.run.leaveResult()
        val second = walk.arrive(Random(2))
        val paused = CampaignSave.Active(second, second.start, paused = true)
        val fled = paused.giveUp()
        assertTrue(fled.history.stats.defeated.containsKey("gloomwisp"))
        assertEquals(1, Campaign.latestOpen(fled.history.chartMarks()).number)
        assertNull(fled.visit(2))
        assertEquals("gloomwisp", fled.visit(1)!!.go().run.enemyId)
    }

    @Test fun endingReturnsToMapWithRewardsAndWithoutStartingNextChapter() {
        val active = map.visit(1)!!.go()
        var run = active.run
        repeat(5) {
            run = run.finish(run.start!!.copy(phase = Phase.VICTORY)).leaveResult().arrive(Random(1))
        }
        val boss = CampaignSave.Active(run, run.start!!.copy(phase = Phase.VICTORY)).settle()
        val returned = boss.giveUp()
        assertTrue(returned.history.progress.isOpen(2))
        assertEquals(1, returned.history.areas.getValue(1).completions)
        assertEquals("gloomwisp", returned.visit(1)!!.go().run.enemyId)
    }
}
