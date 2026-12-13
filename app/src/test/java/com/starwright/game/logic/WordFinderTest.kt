package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WordFinderTest {
    private val words = WordList.parse(sequenceOf("cat", "cats", "scat", "act", "acts", "quiz", "quizzes", "zzz"))

    private fun board(text: String): Board = Board.fromLetters(text)!!

    private fun battle(board: Board) =
        BattleEngine.start(Campaign.battles.first(), Random(1), Inventory.STARTING, null).copy(board = board)

    @Test
    fun spellableUsesEachTileOnce() {
        val b = board("CATSEEEEEEEEEEEE")
        val found = words.spellable(b).toSet()
        assertTrue("cat" in found && "cats" in found && "scat" in found && "act" in found && "acts" in found)
        assertTrue("quiz" !in found && "zzz" !in found)
    }

    @Test
    fun positionsSpellTheWordAndHandleQu() {
        val b = board("QUIZEEEEEEEEEEEE")
        // "QUIZ" is the Qu tile, U, I, Z: the Qu tile covers "qu", so U is left unused.
        val pos = WordFinder.positions(b, "quiz")
        assertNotNull(pos)
        assertEquals("QUIZ", b.spell(pos!!))
        assertEquals(listOf(0, 2, 3), pos)
        assertNull(WordFinder.positions(b, "cat"))
    }

    @Test
    fun positionsSkipRootedTiles() {
        val b = board("CATSEEEEEEEEEEEE").withHazard(listOf(0), Hazard.ROOTED, hazardTurns = 2)
        assertNull(WordFinder.positions(b, "cat"))
    }

    @Test
    fun byTierFindsAPlainWordAndNothingStronger() {
        val state = battle(board("CATSEEEEEEEEEEEE"))
        val tiers = WordFinder.byTier(state, words, Random(3))
        assertEquals(6, tiers.size)
        val plain = tiers[0]
        assertNotNull(plain)
        assertTrue(BattleEngine.preview(state.copy(selection = plain!!), words).valid)
        (1..5).forEach { assertNull("tier $it", tiers[it]) }
    }
}
