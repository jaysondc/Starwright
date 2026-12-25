package com.starwright.game.ui.battle

import com.starwright.game.ui.battle.finisher.FinisherShow
import com.starwright.game.ui.battle.finisher.Finishers
import com.starwright.game.ui.battle.finisher.Kit
import com.starwright.game.ui.battle.finisher.feelOf
import com.starwright.game.ui.battle.finisher.finisher
import com.starwright.game.ui.fakeStrike
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinisherTest {
    private val tiers = 0..5
    private fun kit(letters: Int = 5, gentle: Boolean = false) = Kit(List(letters) { "A" }, gentle)

    @Test fun strongerWordsGetLongerFinishers() {
        val ms = tiers.map { Finishers.length(it, false).totalMs }
        assertEquals(ms.sorted(), ms)
        assertTrue("$ms", ms.first() in 5_000..7_000 && ms.last() in 18_000..21_000)
    }

    @Test fun onlyASupernovaCannotBeSkipped() = tiers.forEach { assertEquals(it < 5, FinisherShow(fakeStrike("STAR", 10)!!, it, false).skippable) }

    @Test fun theClockStopsForEachImpactAndNeverRunsBack() = tiers.forEach { tier ->
        val f = kit().finisher(tier); val hit = f.impact
        assertEquals(1, f.hits.count { it.frame != null })
        var last = -1.0; var held = 0
        for (t in 0..f.clock.total.toInt() step 10) { val q = f.clock.at(t.toDouble()); assertTrue(q.s >= last); last = q.s; if (q.hit === hit) held += 10 }
        assertEquals(hit.freeze, held.toDouble(), 20.0)
        assertTrue(f.end < f.dur)
        assertTrue(Finishers.length(tier, false).hitMs < f.clock.total)
    }

    @Test fun theGentleVersionNeverStops() = tiers.forEach { tier ->
        val f = kit(gentle = true).finisher(tier)
        for (t in 0..f.soft.total.toInt() step 10) assertEquals(null, f.soft.at(t.toDouble()).hit)
        assertEquals(1, feelOf(f, kit(gentle = true)).size)
    }

    /** The whole of each one can be drawn for a word of any length. */
    @Test fun wordsOfAnyLengthFit() = (1..16).forEach { n ->
        tiers.forEach { tier -> kit(n).finisher(tier) }
        assertTrue((0 until 9).all { kit(n).spread(it) in 0 until n })
        assertEquals(n, kit(n).lanterns().count { it.own })
        assertEquals(kit(n).lanterns().size, kit(n).lanterns().map { it.i }.toSet().size)
    }

    @Test fun theHandFeelsEachBlowInOrder() = tiers.forEach { tier ->
        val k = kit(); val f = k.finisher(tier); val feel = feelOf(f, k)
        assertEquals(f.hits.size + f.taps.size, feel.size)
        feel.zipWithNext().forEach { (a, b) -> assertTrue("$tier", a.at + a.ms <= b.at + 1 || a.wave.size == 1) }
    }
}
