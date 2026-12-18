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
        val chosen = BattleEngine.toggleTile(start, 1)
        assertEquals("S?", chosen.word)
        val selected = BattleEngine.resolveAuroras(BattleEngine.toggleTile(BattleEngine.toggleTile(chosen, 2), 3), words)
        assertEquals("STAR", selected.word)
        assertEquals(0, selected.selectedTiles[1].power)
        assertTrue(BattleEngine.preview(selected, words).valid)
        val resumed = BattleSave.decode(BattleSave.encode(selected)) { enemy }!!
        assertEquals("STAR", resumed.word)
        assertEquals(emptyMap<Int, Char>(), BattleEngine.removeLetter(resumed, 1).auroraLetters)
    }

    @Test fun damageBeatsForgeWeightAndBacktrackingRecalculates() {
        val start = battle("STARXS")
        val state = start.copy(board = start.board.withStar(4, StarKind.AURORA), selection = (0..4).toList(),
            enemy = enemy.copy(traits = Traits(deafTo = WordType.NOUN)))
        val dictionary = WordList(setOf("stare", "stark", "starks"), mapOf("stark" to WordList.NOUN))
        val matched = BattleEngine.resolveAuroras(state, dictionary)
        assertEquals("STARE", matched.word)
        val longer = BattleEngine.resolveAuroras(BattleEngine.toggleTile(matched, 5), dictionary)
        assertEquals("STARKS", longer.word)
        assertEquals("STARE", BattleEngine.resolveAuroras(BattleEngine.removeLetter(longer, 5), dictionary).word)
        val missing = BattleEngine.resolveAuroras(longer, words)
        assertEquals("STAR?S", missing.word)
        assertFalse(BattleEngine.preview(missing.copy(charms = listOf(Charm.LODESTONE)), words).valid)
    }

    @Test fun multipleWildcardsMatchQuAsOneTileAndPreserveOrder() {
        val start = battle("XXXT")
        val board = (0..2).fold(start.board) { b, i -> b.withStar(i, StarKind.AURORA) }
        val selected = start.copy(board = board, selection = (0..3).toList())
        val dictionary = WordList(setOf("quiet", "qiat", "zips"))
        val result = BattleEngine.resolveAuroras(selected, dictionary)
        assertEquals("QUIET", result.word)
        assertEquals(mapOf(0 to 'Q', 1 to 'I', 2 to 'E'), result.auroraLetters)
    }
}
