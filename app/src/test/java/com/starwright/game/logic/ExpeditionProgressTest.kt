package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExpeditionProgressTest {
    private val empty = ExpeditionProgress()

    private fun clear(area: Int, elite: Boolean = true, retries: Int = 0, redraw: Boolean = false): Expedition {
        var run = Expedition.prepare(area)
        run = run.depart(ExpeditionSetup(), Random(1))
        repeat(retries) {
            run = run.finish(run.start!!.copy(phase = Phase.DEFEAT)).retry()
        }
        var first = true
        while (true) {
            val victory = run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0, usedNewLetters = first && redraw)
            run = run.finish(victory.copy(spent = listOf(Item.DEWDROP)))
            if (run.cleared) return run
            assertEquals(empty, empty.record(run))
            run = run.leaveResult()
            if (run.stage == ExpeditionStage.FORK) run = run.chooseRoute(elite)
            run = run.arrive(Random(1), HeroStats.BASE)
            first = false
        }
    }

    @Test fun firstClearAndReplayUnlockOnlyOnce() {
        assertTrue(empty.isOpen(1))
        assertFalse(empty.isOpen(2))
        val win = clear(1)
        val progress = empty.record(win)
        assertEquals(setOf(1), progress.relit)
        assertEquals(setOf(1), progress.mastered)
        assertTrue(progress.isOpen(2))
        assertFalse(progress.isOpen(3))
        assertEquals(progress, progress.record(win.leaveResult()).record(clear(1, retries = 2)))
        assertEquals(progress, progress.record(Expedition.prepare(2).abandon()))
    }

    @Test fun masteryCannotCombineAttempts() {
        val assisted = empty.record(clear(2, retries = 2))
        assertEquals(setOf(2), assisted.relit)
        assertTrue(assisted.mastered.isEmpty())
        val skipped = assisted.record(clear(2, elite = false))
        assertEquals(assisted, skipped)
        assertEquals(skipped, skipped.record(clear(2, redraw = true)))
        assertEquals(skipped, skipped.record(clear(2, retries = 1)))
        val clean = skipped.record(clear(2))
        assertEquals(setOf(2), clean.mastered)
        assertEquals(clean, clean.record(clear(2, elite = false)))
    }

    @Test fun trialUnlocksWickEvenWithoutMastery() {
        assertFalse(ExpeditionProgress((1..8).toSet() - 7).wickUnlocked)
        val trial = empty.record(clear(7, redraw = true))
        assertTrue(trial.wickUnlocked)
        assertEquals(1, trial.capacity.companionSlots)
        assertTrue(trial.mastered.isEmpty())
        assertEquals(setOf(7), trial.record(clear(7)).mastered)
    }

    @Test fun capacitiesAtEveryBoundary() {
        var clean = empty
        var assisted = empty
        for (n in 0..30) {
            if (n > 0) {
                clean = clean.record(clear(n))
                assisted = assisted.record(clear(n, redraw = true))
            }
            val expected = EquipmentCapacity(
                when (n) { 0 -> 1; in 1..4 -> 2; else -> 3 },
                when (n) { in 0..2 -> 1; in 3..9 -> 2; else -> 3 },
                if (n < 7) 0 else 1,
                when (n) { 0 -> 0; in 1..7 -> 1; in 8..19 -> 2; else -> 3 },
            )
            assertEquals("area $n", expected, clean.capacity)
            assertEquals(expected.copy(enhancedSlots = 0), assisted.capacity)
        }
        assertFalse(clean.isOpen(31))
    }

    @Test fun enhancementFollowsPositionAndLocksOnDeparture() {
        val progress = empty.record(clear(1))
        fun depart(first: Charm, second: Charm): Expedition {
            val prep = Expedition.prepare(2, history = ExpeditionHistory(progress = progress, owned = setOf(first, second)))
            val setup = progress.capacity.prepare(ExpeditionSetup(charms = listOf(first, second)))
            return prep.depart(setup, Random(1))
        }
        val run = depart(Charm.FEATHER, Charm.LENS)
        assertTrue(run.start!!.isEnhanced(Charm.FEATHER))
        assertFalse(run.start!!.isEnhanced(Charm.LENS))
        val swapped = depart(Charm.LENS, Charm.FEATHER)
        assertTrue(swapped.start!!.isEnhanced(Charm.LENS))
        assertFalse(swapped.start!!.isEnhanced(Charm.FEATHER))
        assertFalse(swapped.start!!.isEnhanced(Charm.WICK))
        val walk = run.finish(run.start!!.copy(phase = Phase.VICTORY)).leaveResult()
        val next = walk.arrive(Random(1), HeroStats.BASE)
        assertTrue(next.start!!.isEnhanced(Charm.FEATHER))
        assertEquals(0, clear(1).start!!.enhancedCharmSlots)
    }
}
