package com.starwright.game.ui.battle

import com.starwright.game.logic.Campaign
import com.starwright.game.logic.WordPreview
import org.junit.Assert.*
import org.junit.Test
import java.io.File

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

    @Test fun laterBossesUseTheirWrittenLinesAndOthersShare() {
        val docs = listOf(File("../docs"), File("docs")).first { it.isDirectory }
        val written = Regex("""^\| \d+ \| .+? \| "(.+?)" \|$""", RegexOption.MULTILINE)
            .findAll(File(docs, "CUTSCENES_AND_READINESS.md").readText().substringAfter("### Finishing lines")).map { it.groupValues[1] }.toList()
        val later = Campaign.chapters.drop(10)
        val bosses = later.map { c -> c.battles.last { it.boss } }
        fun last(id: String) = WrenCallouts.preview(id, 1, word.copy(lethal = true))!!
        assertEquals(written, bosses.map { last(it.id) })
        val shared = (later.flatMap { it.battles } - bosses.toSet()).map { foe ->
            assertEquals(last(foe.id), WrenCallouts.preview(foe.id, 5, word.copy(word = "lantern", tier = 4, lethal = true)))
            last(foe.id)
        }
        assertEquals(6, shared.distinct().size)
        assertTrue(shared.none { it in written })
    }

    @Test
    fun theKillingBlowRotatesItsLines() {
        val random = kotlin.random.Random(7)
        var last: String? = null
        val seen = mutableSetOf<String>()
        repeat(60) {
            val line = WrenCallouts.killingBlow("lampless_king", last, random)
            org.junit.Assert.assertNotEquals("never the same twice running", last, line)
            seen += line; last = line
        }
        org.junit.Assert.assertEquals(WrenCallouts.killing.toSet(), seen)
        org.junit.Assert.assertEquals("Night night.", WrenCallouts.killingBlow("hollow", null, random))
    }
}
