package com.starwright.game.logic

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class AuroraTest {
    private val enemy = Campaign.chapter1.battles.first()
    private val words = WordList(setOf("star", "quar", "lantern"))

    private fun battle(text: String): BattleState {
        val board = Board((text + "EEEEEEEEEEEEEEEE").take(Board.SIZE).mapIndexed { i, c ->
            Tile(i.toLong(), c)
        }, 100)
        return BattleEngine.start(enemy, Random(1), Inventory()).copy(board = board)
    }

    @Test fun threeDifferentShiningKindsForgeAuroraAlongsideLengthReward() {
        val state = battle("LANTERN")
        val board = state.board.withStar(0, StarKind.STAR).withStar(1, StarKind.NEBULA)
            .withStar(2, StarKind.COMET)
        val selected = state.copy(board = board, selection = (0..6).toList())
        assertEquals(listOf(StarKind.NEBULA, StarKind.AURORA), BattleEngine.preview(selected, words).forges)
        val after = BattleEngine.cast(selected, words, Random(3))
        assertEquals(1, after.board.tiles.count { it.star == StarKind.AURORA })
        assertEquals(listOf(StarKind.NEBULA),
            BattleEngine.preview(selected.copy(board = board.withStar(2, StarKind.AURORA),
                auroraLetters = mapOf(2 to 'N')), words).forges)
        assertTrue(BattleEngine.preview(selected.copy(board = board.withHazard(listOf(2), Hazard.FROZEN)), words).forges.isEmpty())
    }

    @Test fun blankPageWildcardChoiceAndSaveRoundTrip() {
        val state = battle("SXAR").copy(inventory = Inventory().add(Item.BLANK_PAGE))
        assertEquals(state, BattleEngine.useItem(state, Item.BLANK_PAGE))
        val forged = BattleEngine.useItem(state, Item.BLANK_PAGE, listOf(1))
        assertEquals(StarKind.AURORA, forged.board[1].star)
        assertEquals(0, forged.inventory[Item.BLANK_PAGE])
        assertTrue("star" in words.spellable(forged.board))
        assertEquals(StarKind.AURORA, Board.decode(forged.board.encode())!![1].star)
        val start = BattleEngine.toggleTile(forged, 0)
        assertEquals(start, BattleEngine.toggleTile(start, 1))
        val chosen = BattleEngine.toggleTile(start, 1, 'T')
        val selected = BattleEngine.toggleTile(BattleEngine.toggleTile(chosen, 2), 3)
        assertEquals("STAR", selected.word)
        assertEquals(0, selected.selectedTiles[1].power)
        assertTrue(BattleEngine.preview(selected, words).valid)
        val resumed = BattleSave.decode(BattleSave.encode(selected)) { enemy }!!
        assertEquals("STAR", resumed.word)
        assertEquals(emptyMap<Int, Char>(), BattleEngine.removeLetter(resumed, 1).auroraLetters)
    }
}
