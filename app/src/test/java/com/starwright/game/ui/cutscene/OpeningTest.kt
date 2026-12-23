package com.starwright.game.ui.cutscene

import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Speaker
import com.starwright.game.logic.Story
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpeningTest {
    private val lines = Story.of(Campaign.chapter1.battles.first()).opening

    @Test fun everyScriptLineIsShownOnceInOrder() {
        assertEquals(lines.indices.toList(), OpeningCut.cues.map { it.line })
        assertTrue(lines.all { it.speaker == Speaker.WREN })
        OpeningCut.cues.zipWithNext().forEach { (a, b) -> assertTrue(a.to <= b.from) }
    }

    @Test fun everyLineStaysLongEnoughToRead() = OpeningCut.cues.forEach {
        val words = lines[it.line].text.split(" ").size
        assertTrue(lines[it.line].text, it.to - it.from >= 900 + words * 200)
    }

    @Test fun tappingAlwaysMovesOnAndShowsEveryLine() {
        val seen = LinkedHashSet<Int>()
        var t: Float? = 0f; var taps = 0
        while (t != null) {
            // Every moment's still belongs to that moment, and shows the picture its line goes with.
            val next = OpeningCut.after(t) ?: OpeningCut.END
            assertTrue(next > t)
            assertTrue("still for $t", OpeningCut.stillAt(t) in t..next)
            OpeningCut.cues.filter { it.from >= t!! - 1 && it.from < next }.forEach { seen += it.line }
            t = OpeningCut.after(t); taps++
        }
        assertEquals(lines.size, seen.size)
        assertEquals(OpeningCut.beats.size, taps)
        assertNull(OpeningCut.after(OpeningCut.TITLE))
    }

    @Test fun itRunsAboutHalfAMinute() = assertTrue(OpeningCut.END in 25_000f..32_000f)
}
