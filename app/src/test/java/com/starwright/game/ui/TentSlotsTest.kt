package com.starwright.game.ui

import com.starwright.game.logic.*
import org.junit.Assert.*
import org.junit.Test

class TentSlotsTest {
    @Test fun aNewThingReplacesTheOneInItsSlot() {
        // Picked from the satchel onto a worn slot: the old one leaves, nothing shifts along.
        assertEquals(listOf("a", "x", "c"), replaceSlot(listOf("a", "b", "c"), 3, "x", null, 1))
        // Onto an empty slot past the end: it joins the end.
        assertEquals(listOf("a", "x"), replaceSlot(listOf("a"), 3, "x", null, 2))
    }

    @Test fun movingAWornThingTakesTheSlotWithoutSwapping() {
        // From the first slot onto the third: the third's charm comes off rather than moving to the first.
        assertEquals(listOf("b", "a"), replaceSlot(listOf("a", "b", "c"), 3, "a", 0, 2))
        // Dropping a worn thing back on its own slot takes it off.
        assertEquals(listOf("a", "c"), replaceSlot(listOf("a", "b", "c"), 3, "b", 1, 1))
    }

    @Test fun everyChapterWithHazardsSaysWhichOnes() {
        for (chapter in Campaign.chapters) {
            val threats = chapterThreats(chapter)
            assertEquals("Ch ${chapter.number} repeats a threat", threats.distinct(), threats)
            val moves = chapter.battles.flatMap { it.pattern + it.phases.flatMap { p -> p.pattern } }
            if (moves.any { BattleEngine.hazardTiles(it) > 0 }) assertTrue("Ch ${chapter.number} hides its hazards", threats.isNotEmpty())
        }
    }
}
