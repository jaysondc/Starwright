package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The standard 4 × 4 board and the roomier 5 × 4 option. */
class BoardShapeTest {

    private val wisp = Campaign.chapter1.battles.first()

    @Test
    fun theStandardBoardIsFourByFour() {
        assertEquals(BoardShape.SQUARE, BoardShape.DEFAULT)
        assertEquals(16, BoardShape.SQUARE.size)
        assertEquals(20, BoardShape.WIDE.size)
        assertEquals(BoardShape.SQUARE, BattleEngine.start(wisp, Random(1)).board.shape)
        assertEquals(BoardShape.WIDE, BattleEngine.start(wisp, Random(1), shape = BoardShape.WIDE).board.shape)
        // The shape is read from the tile count; nothing else is a board.
        assertEquals(4, Board.generate(Random(2)).columns)
        assertEquals(5, Board.generate(Random(2), BoardShape.WIDE).columns)
        assertNull(BoardShape.ofSize(18))
    }

    @Test
    fun squareBoardsSpreadTheirVowels() {
        repeat(300) { seed ->
            val board = Board.generate(Random(seed))
            val vowels = board.tiles.filter { Letters.isVowel(it.letter) }.groupingBy { it.letter }.eachCount()
            assertTrue("seed $seed: $vowels", vowels.values.all { it <= 2 })
            assertTrue(board.vowelCount in 5..6)
        }
    }

    @Test
    fun neighborsFollowTheShape() {
        val square = Board.generate(Random(3))
        assertEquals(setOf(1, 4), square.neighbors(0).toSet())
        assertEquals(setOf(11, 14), square.neighbors(15).toSet())
        assertEquals(setOf(1, 4, 6, 9), square.neighbors(5).toSet())
        val wide = Board.generate(Random(3), BoardShape.WIDE)
        assertEquals(setOf(1, 5), wide.neighbors(0).toSet())
        assertEquals(setOf(14, 18), wide.neighbors(19).toSet())
    }

    @Test
    fun aCarriedBoardChangesShapeAndKeepsItsStars() {
        val wide = Board.generate(Random(4), BoardShape.WIDE)
            .withStar(0, StarKind.METEOR).withStar(7, StarKind.HALO).withStar(19, StarKind.STAR)
            .withHazard(listOf(7, 12), Hazard.HOLLOWED)
        val square = wide.reshaped(BoardShape.SQUARE, Random(5))
        assertEquals(BoardShape.SQUARE, square.shape)
        assertEquals(listOf(StarKind.STAR, StarKind.HALO, StarKind.METEOR), square.tiles.mapNotNull { it.star }.sortedBy { it.ordinal })
        assertTrue(square.tiles.none { it.hazard != null })
        assertEquals(16, square.tiles.map { it.id }.toSet().size)
        assertTrue(square.vowelCount >= BoardShape.SQUARE.minVowels)
        // The same shape is left alone.
        assertEquals(wide, wide.reshaped(BoardShape.WIDE, Random(5)))
        // The battle does the same with the board it carries in.
        val s = BattleEngine.start(wisp, Random(6), carriedBoard = wide, shape = BoardShape.SQUARE)
        assertEquals(3, s.board.tiles.count { it.lit })
        assertEquals(BoardShape.SQUARE, s.board.shape)
        // Without a shape, a carried board keeps its own.
        assertEquals(BoardShape.WIDE, BattleEngine.start(wisp, Random(6), carriedBoard = wide).board.shape)
    }

    @Test
    fun bothShapesSaveAndLoad() {
        for (shape in BoardShape.entries) {
            val board = Board.generate(Random(7), shape).withStar(2, StarKind.MOON).withHazard(listOf(3), Hazard.ROOTED, 2)
            val loaded = Board.decode(board.encode())!!
            assertEquals(shape, loaded.shape)
            assertEquals(board.tiles.map { it.letter to it.star }, loaded.tiles.map { it.letter to it.star })
            val saved = BattleSave.decodeBoard(BattleSave.encodeBoard(board))!!
            assertEquals(shape, saved.shape)
            assertEquals(Hazard.ROOTED, saved[3].hazard)
        }
        // The oldest saves (one character per tile, 5 × 4) still load.
        assertEquals(BoardShape.WIDE, Board.decode("STARlightEDNOVAWISPE")!!.shape)
        assertNull(Board.decode("STARLIGHTEDNOVAWISP"))
    }

    @Test
    fun customBoardsComeInEitherSize() {
        assertEquals(BoardShape.SQUARE, Board.fromLetters("STARLIGHTEDNOVAW")!!.shape)
        assertEquals(BoardShape.WIDE, Board.fromLetters("STARLIGHTEDNOVAWISPE")!!.shape)
        assertNull(Board.fromLetters("STARLIGHT"))
    }

    @Test
    fun babbleScalesWithTheBoard() {
        assertEquals(6, BoardShape.SQUARE.babbleVowels)
        assertEquals(7, BoardShape.WIDE.babbleVowels)
        // Six vowels on 16 tiles is plenty: babble takes some away.
        val rich = Board.fromLetters("AEIOUESTRNLDGHCM")!!
        val (dry, _) = rich.babble(2, Random(1))
        assertEquals(rich.vowelCount - 2, dry.vowelCount)
    }
}
