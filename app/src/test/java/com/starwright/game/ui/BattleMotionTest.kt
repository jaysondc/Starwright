package com.starwright.game.ui

import com.starwright.game.logic.*
import com.starwright.game.ui.art.wren.*
import com.starwright.game.ui.battle.TileArrivals
import com.starwright.game.ui.battle.fx.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class BattleMotionTest {
    @Test fun forgeOnlyDrawsTheBeamAfterTheSlugExitsTheBarrel() {
        val shape = CastShape(3, "forge", castPhases(3, "forge"))
        assertEquals(shape.tR, shape.launch, 0f)
        assertEquals(70f, shape.tI - shape.launch, 0f)
        for (entry in listOf(100f, 160f, 240f)) {
            val speed = (entry - 30f) / (shape.tI - shape.launch)
            for (ms in 0..shape.launch.toInt()) assertNull(forgeHead(ms - shape.launch, speed))
            assertNull(forgeHead(1f, speed))
            assertEquals(entry, forgeHead(shape.tI - shape.launch, speed)!!, .001f)
        }
    }

    @Test fun onlyNewIdentitiesDropAndARecreatedGridStartsSettled() {
        for (shape in BoardShape.entries) {
            val rng = Random(45)
            val board = Board.generate(rng, shape)
            val grid = TileArrivals()
            assertFalse(board.tiles.any { grid.enters(it.id) })
            grid.commit(board)
            assertFalse(board.tiles.shuffled(rng).any { grid.enters(it.id) })
            val refilled = board.refill(listOf(0, 4, 8), rng)
            assertEquals(3, refilled.tiles.count { grid.enters(it.id) })
            grid.commit(refilled)
            assertFalse(refilled.tiles.any { grid.enters(it.id) })
            val recreated = TileArrivals()
            assertFalse(refilled.tiles.any { recreated.enters(it.id) })
        }
    }

    @Test fun everyFormCompletesGatherAndSchedulesFusionsAfterImpact() {
        val strike = fakeStrike("QUARTERMASTERS", 31, listOf(StarKind.STAR, StarKind.HALO))!!
        assertEquals("QARTERMASTERS", strike.letters.map { it.letter }.joinToString(""))
        assertEquals("Qu", strike.letters.first().face)
        assertEquals(StarKind.HALO, strike.letters[1].star)
        assertEquals(18, FORMS.flatten().distinct().size)
        for ((tier, forms) in FORMS.withIndex()) for (form in forms) {
            val phases = castPhases(tier, form)
            val shape = CastShape(tier, form, phases)
            val target = V(75f, -38f)
            for (n in listOf(3, 7, 13, 20)) for (i in 0 until n) {
                val g = gatherAt(i, n, phases[0], phases[0], target)
                assertEquals(target.x, g[0], .001f)
                assertEquals(target.y, g[1], .001f)
            }
            if (form == "forge") {
                for (t in 0 until shape.launch.toInt()) assertTrue(shape.hidesTrail(t.toFloat()))
                assertFalse(shape.hidesTrail(shape.launch))
            }
            try {
                FORM_OVERRIDE[tier] = form
                val event = strike.copy(tier = tier)
                val beat = StarBeats.beats(event).single()
                assertTrue(beat.t0 > castImpact(tier, form))
                assertTrue(StrikeTiming.totalMs(event) >= StarBeats.endMs(event))
            } finally {
                FORM_OVERRIDE.remove(tier)
            }
        }
    }
}
