package com.starwright.game.ui.battle.fx

import com.starwright.game.logic.StarKind
import com.starwright.game.logic.StarKind.COMET
import com.starwright.game.logic.StarKind.DEW
import com.starwright.game.logic.StarKind.LIT
import com.starwright.game.logic.StarKind.MOON
import com.starwright.game.logic.StarKind.TIDE
import com.starwright.game.ui.fakeStrike
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** When star fusions play, and that a strike lasts until they're over. */
class StarBeatsTest {

    private fun strike(vararg stars: StarKind) = fakeStrike("STARLIGHT", 30, stars.toList())!!

    @Test
    fun everyPairHasAFusion() {
        val kinds = StarKind.entries
        var pairs = 0
        for (a in kinds.indices) for (b in a + 1 until kinds.size) {
            val f = StarBeats.fusion(kinds[a], kinds[b])
            assertEquals(setOf(kinds[a], kinds[b]), f.at.keys)
            pairs++
        }
        assertEquals(21, pairs)
        assertEquals(21, StarBeats.FUSIONS.size)
        assertEquals(21, StarBeats.FUSIONS.values.map { it.name }.toSet().size)
    }

    @Test
    fun aLoneKindKeepsItsSignature() {
        val e = strike(COMET)
        assertTrue(StarBeats.beats(e).isEmpty())
        assertEquals(0, StarBeats.endMs(e))
        assertNull(StarBeats.cometMs(e))
        assertTrue(StrikeTiming.totalMs(e) >= StrikeTiming.impactMs(e) + StrikeTiming.SIGNATURE_MS)
        // Two tiles of the same kind are still one kind.
        assertTrue(StarBeats.beats(strike(LIT, LIT)).isEmpty())
    }

    @Test
    fun twoKindsPlayTheirFusionAfterTheImpact() {
        val e = strike(DEW, LIT)
        val beats = StarBeats.beats(e)
        assertEquals(1, beats.size)
        val b = beats.single()
        assertEquals(StarBeats.Kind.PAIR, b.kind)
        assertEquals("Rainbow", b.name)
        assertEquals(listOf(LIT, DEW), b.ids)
        assertEquals(StrikeTiming.impactMs(e) + StarBeats.leadMs(e), b.t0)
        assertEquals(StarBeats.pairMs(e.tier), b.dur)
        // The view model waits out the whole fusion before the enemy acts.
        assertTrue(StrikeTiming.totalMs(e) >= b.t0 + b.dur + StarBeats.TAIL_MS)
    }

    @Test
    fun kindsPairInOrderAndALeftoverPlaysAlone() {
        val e = strike(TIDE, MOON, LIT)
        val beats = StarBeats.beats(e)
        assertEquals(listOf(StarBeats.Kind.PAIR, StarBeats.Kind.SINGLE), beats.map { it.kind })
        assertEquals("Eclipse", beats[0].name)
        assertEquals(listOf(TIDE), beats[1].ids)
        assertEquals(beats[0].t0 + (beats[0].dur * 0.74f).toInt(), beats[1].t0)
        assertTrue(StrikeTiming.totalMs(e) >= beats[1].t0 + StrikeTiming.SIGNATURE_MS)
    }

    @Test
    fun allSevenPlaySevenSkies() {
        val e = strike(*StarKind.entries.toTypedArray())
        val beats = StarBeats.beats(e)
        assertEquals(1, beats.size)
        assertEquals(StarBeats.Kind.SEVEN, beats[0].kind)
        assertEquals(StarBeats.SEVEN_NAME, beats[0].name)
        assertTrue(StrikeTiming.totalMs(e) >= beats[0].t0 + StarBeats.SEVEN_MS)
    }

    @Test
    fun aFusedCometStrikesInsideItsFusion() {
        val e = strike(LIT, COMET)
        val b = StarBeats.beats(e).single()
        assertEquals("Sunfall", b.name)
        assertEquals(b.t0 + 720, StarBeats.cometMs(e))
        assertEquals(1, e.echoes.size)
    }

    @Test
    fun fusionsShakeTheScreenWhileTheyPlay() {
        val e = strike(LIT, MOON)
        val b = StarBeats.beats(e).single()
        assertEquals(0f, StarBeats.shakeDp(e, b.t0 - 1f), 0f)
        assertTrue(StarBeats.shakeDp(e, b.t0 + 730f) > 1f)
    }

    @Test
    fun aFakeStrikePutsOneStarOnEachLetter() {
        val e = fakeStrike("SEA", 5, listOf(LIT, MOON, TIDE, COMET))!!
        assertEquals(listOf(LIT, MOON, TIDE), e.letters.map { it.star })
    }
}
