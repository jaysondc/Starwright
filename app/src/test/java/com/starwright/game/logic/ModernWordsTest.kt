package com.starwright.game.logic

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class ModernWordsTest {
    private val lines = File("src/main/assets/modern.txt").readLines().filterNot { it.startsWith("#") }
    private val main = WordList.parse(File("src/main/assets/words.txt").readLines().asSequence(), File("src/main/assets/themes.txt").readLines().asSequence())
    private val both = main.withModern(lines.asSequence())

    @Test fun modernWordsAreAddedWithTheirTypesAndThemes() {
        assertFalse(main.info("RAMEN").valid)
        val ramen = both.info("RAMEN")
        assertTrue(ramen.valid && ramen.noun && ramen.modern)
        assertEquals(setOf(WordTheme.FOOD_AND_DRINK), ramen.themes)
        for (word in listOf("YEETED", "SELFIES", "VLOGGING", "HANGRIER", "GATEKEPT", "EMOJIS")) assertTrue(word, both.info(word).valid)
        assertTrue(both.info("YEET").verb)
        assertEquals(setOf(WordTheme.PEOPLE), both.info("BARISTA").themes)
    }

    @Test fun theMainListIsUntouched() {
        val star = both.info("STAR")
        assertFalse(star.modern)
        assertEquals(main.info("STAR"), star)
        assertEquals(main.size + lines.size, both.size)
        // Word types and themes already in the main list aren't overwritten by a modern entry.
        val small = WordList.parse(sequenceOf("simp:n")).withModern(sequenceOf("simp:v\tnoun.food"))
        assertEquals(WordInfo(true, noun = true), small.info("simp"))
    }

    @Test fun theAssetIsCleanAndSpellable() {
        assertEquals(lines.size, lines.map { it.substringBefore('\t').substringBefore(':') }.toSet().size)
        val known = WordTheme.entries.flatMap { it.categories }.toSet()
        lines.forEach { line ->
            assertTrue(line, Regex("[a-z]{3,16}(:[nva]+)?(\t[a-z. ]+)?").matches(line))
            assertFalse(line, Regex("q(?!u)").containsMatchIn(line.substringBefore('\t')))
            if ('\t' in line) line.substringAfter('\t').split(' ').forEach { assertTrue(line, it in known) }
        }
    }
}
