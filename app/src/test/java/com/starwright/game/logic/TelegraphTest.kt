package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Tile hazards are marked a turn ahead, and a marked tile used in a word dodges them. */
class TelegraphTest {

    private val words = WordList(setOf("cat", "star", "tars", "rats", "arts"))

    private val owl = Campaign.chapter1.battles.first { it.id == "rust_owl" }

    /** A fight against an enemy whose next move roots [tiles] tiles, on a board starting S T A R. */
    private fun rooting(tiles: Int = 2): BattleState {
        val letters = "STAR" + "EOTNRAISLDEO"
        val board = Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
        val enemy = owl.copy(pattern = listOf(EnemyMove.Root(tiles, 2, 3), EnemyMove.Strike(1, 1)))
        return BattleEngine.mark(BattleEngine.start(enemy, Random(3)).copy(board = board, marked = emptyList(), markedFor = null), Random(5))
    }

    private fun spell(state: BattleState, positions: List<Int>) = positions.fold(state) { s, p -> BattleEngine.toggleTile(s, p) }

    @Test
    fun hazardMovesMarkTheirTiles() {
        val s = rooting()
        assertEquals(2, s.marked.size)
        assertEquals(s.nextMove, s.markedFor)
        // A plain strike marks nothing.
        val strike = BattleEngine.mark(s.copy(moveIndex = 1), Random(1))
        assertTrue(strike.marked.isEmpty())
    }

    @Test
    fun unusedMarksAreHit() {
        val s = rooting()
        val marked = s.markedPositions.toSet()
        // Spell a word away from the marks, then let the enemy move.
        val away = (0 until s.board.size).filter { it !in marked }
        val cast = BattleEngine.cast(spell(s, pick(s, away)), words, Random(1))
        val after = BattleEngine.enemyTurn(cast, Random(2))
        assertEquals(0, after.lastEnemy!!.dodged)
        assertEquals(marked, after.lastEnemy!!.targets.toSet())
        assertTrue(marked.all { after.board[it].hazard == Hazard.ROOTED })
    }

    @Test
    fun usingAMarkedTileDodgesIt() {
        val s = rooting(tiles = 1)
        val target = s.markedPositions.single()
        // STAR, spelled through the marked tile (made an S if it isn't one of STAR's own tiles).
        val (state, positions) = if (target in 0..3) s to listOf(0, 1, 2, 3)
        else s.copy(board = s.board.copy(tiles = s.board.tiles.mapIndexed { i, t -> if (i == target) t.copy(letter = 'S') else t })) to listOf(target, 1, 2, 3)
        val cast = BattleEngine.cast(spell(state, positions), words, Random(1))
        val after = BattleEngine.enemyTurn(cast, Random(2))
        assertEquals(1, after.lastEnemy!!.dodged)
        assertTrue(after.lastEnemy!!.targets.isEmpty())
        assertTrue(after.board.tiles.none { it.hazard == Hazard.ROOTED })
        // The hit that comes with the move still lands.
        assertEquals(3, after.lastEnemy!!.damage)
    }

    @Test
    fun marksFollowTilesWhenShuffledAndStayPutForNewLetters() {
        val s = rooting()
        val ids = s.marked
        val shuffled = BattleEngine.shuffle(s, Random(8))
        assertEquals(ids, shuffled.marked)
        val positions = s.markedPositions
        val fresh = BattleEngine.newLetters(s, Random(8))
        assertEquals(positions, fresh.markedPositions)
    }

    @Test
    fun marksSurviveSaving() {
        val s = rooting()
        val loaded = BattleSave.decode(BattleSave.encode(s)) { id -> if (id == s.enemy.id) s.enemy else null }!!
        assertEquals(s.markedPositions, loaded.markedPositions)
        assertEquals(s.markedFor, loaded.markedFor)
    }

    /** Positions in [from] spelling one of the test words. */
    private fun pick(s: BattleState, from: List<Int>): List<Int> {
        for (w in listOf("STAR", "TARS", "RATS", "ARTS", "CAT")) {
            val used = mutableListOf<Int>()
            val ok = w.all { c -> from.firstOrNull { it !in used && s.board[it].letter == c }?.also { used += it } != null }
            if (ok) return used
        }
        error("no word away from the marks")
    }
}
