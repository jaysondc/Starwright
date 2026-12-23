package com.starwright.game.ui.battle

import com.starwright.game.logic.Campaign
import com.starwright.game.logic.WordPreview
import org.junit.Assert.*
import org.junit.Test

class WrenCalloutsTest {
    private val word = WordPreview("cat", true, 6)

    @Test fun everyDuskFoeHasItsOwnShortFinisher() {
        val foes = Campaign.chapters.take(10).flatMap { it.battles }
        val lines = foes.map { foe ->
            val line = WrenCallouts.preview(foe.id, 1, word.copy(lethal = true))!!
            assertTrue(foe.id, line.length <= 24)
            assertNotEquals(foe.id, WrenCallouts.preview(foe.id, 1, word), line)
            line
        }
        assertEquals(foes.size, lines.distinct().size)
    }

    @Test fun previewsStaySteadyUntilTheWordOrTurnMatters() {
        fun line(p: WordPreview, turn: Int = 1) = WrenCallouts.preview("reedling", turn, p)
        assertNull(line(word.copy(valid = false)))
        assertEquals(line(word), line(word.copy(word = "cats")))
        assertNotEquals(line(word), line(word, 2))
        assertNotEquals(line(word), line(word.copy(word = "catch")))
        assertNotEquals(line(word), line(word.copy(tier = 3)))
        assertEquals("Yes, please.", line(word.copy(word = "Nap")))
        assertEquals("Mind your roots.", line(word.copy(word = "NAP", lethal = true)))
    }

    @Test fun laterActsKeepTheirCurrentPreview() {
        for (foe in Campaign.chapters.drop(10).flatMap { it.battles }) {
            assertEquals("That fits.", WrenCallouts.preview(foe.id, 1, word.copy(lethal = true)))
            assertEquals("A fine find!", WrenCallouts.preview(foe.id, 1, word.copy(word = "sleep")))
            assertEquals("That belongs in the sky.", WrenCallouts.preview(foe.id, 1, word.copy(tier = 3)))
        }
    }
}
