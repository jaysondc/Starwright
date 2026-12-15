package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Hazards aren't shown ahead: a hazard move picks its tiles when the enemy acts, so no word can dodge it. */
class HazardTest {

    private val words = WordList(setOf("cat", "star", "tars", "rats", "arts"))

    private val owl = Campaign.chapter1.battles.first { it.id == "rust_owl" }

    /** A fight against an enemy whose next move roots [tiles] tiles, on a board starting S T A R. */
    private fun rooting(tiles: Int = 2): BattleState {
        val letters = "STAR" + "EOTNRAISLDEO"
        val board = Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
        val enemy = owl.copy(pattern = listOf(EnemyMove.Root(tiles, 2, 3), EnemyMove.Strike(1, 1)))
        return BattleEngine.start(enemy, Random(3)).copy(board = board)
    }

    private fun spell(state: BattleState, positions: List<Int>) = positions.fold(state) { s, p -> BattleEngine.toggleTile(s, p) }

    @Test
    fun theIntentCountsTilesButNothingIsPickedAhead() {
        assertEquals(2, BattleEngine.hazardTiles(EnemyMove.Root(2, 2, 3)))
        assertEquals(4, BattleEngine.hazardTiles(EnemyMove.Tether(2, 5)))
        assertEquals(0, BattleEngine.hazardTiles(EnemyMove.Strike(1, 1)))
        // Before the enemy acts the board is clean.
        assertTrue(rooting().board.tiles.none { it.hazard != null })
    }

    @Test
    fun theHazardLandsWhicheverTilesTheWordUsed() {
        // STAR spelled from the top row, or from the copy of its letters on the second row: the roots land either way.
        val twoStars = rooting().let { s -> s.copy(board = s.board.copy(tiles = s.board.tiles.mapIndexed { p, t -> if (p in 4..7) t.copy(letter = "STAR"[p - 4]) else t })) }
        for (positions in listOf(listOf(0, 1, 2, 3), listOf(4, 5, 6, 7))) {
            val s = twoStars
            val cast = BattleEngine.cast(spell(s, positions), words, Random(1))
            val after = BattleEngine.enemyTurn(cast, Random(2))
            val event = after.lastEnemy!!
            assertEquals(2, event.targets.size)
            assertTrue(event.targets.all { after.board[it].hazard == Hazard.ROOTED })
            assertEquals(2, after.board.tiles.count { it.hazard == Hazard.ROOTED })
            // The hit that comes with the move lands too.
            assertEquals(3, event.damage)
        }
    }

    @Test
    fun hazardsPickFromTheBoardLeftBehind() {
        // Every tile but two already carries a hazard when the enemy acts: the roots go on the two clean ones.
        val s = rooting()
        val crowded = s.copy(board = s.board.withHazard((2 until s.board.size).toList(), Hazard.SHROUDED))
        val after = BattleEngine.enemyTurn(crowded.copy(phase = Phase.ENEMY_TURN), Random(4))
        assertEquals(setOf(0, 1), after.lastEnemy!!.targets.toSet())
    }
}
