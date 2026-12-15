package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Chapter 7: Wick's companion trial (Snuff, the escape timer) and familiars. */
class SetPieceTest {

    private val lighthouse = Chapters.lighthouse
    private val wick = lighthouse.battles.single()
    private val wisp = Campaign.chapter1.battles.first()
    private val words = WordList(setOf("star"))

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    @Test
    fun theLighthouseIsASinglePieceThatRecruitsWick() {
        assertTrue(lighthouse.setPiece)
        assertEquals(7, lighthouse.number)
        assertTrue(wick.companion)
        assertEquals(8, wick.traits.escapeTurn)
        assertEquals(Charm.WICK, Charms.firstClearReward["wick"])
        assertTrue(Charm.WICK.familiar)
        // Wick never hurts Wren: no move deals damage.
        assertTrue(wick.pattern.none { it is EnemyMove.Strike || it is EnemyMove.Flurry || it is EnemyMove.Siphon })
        var s = BattleEngine.start(wick, Random(1))
        repeat(7) { s = BattleEngine.enemyTurn(s.copy(phase = Phase.ENEMY_TURN), Random(it)) }
        assertEquals(s.heroMaxHp, s.heroHp)
    }

    @Test
    fun wickEscapesAfterItsEighthTurn() {
        val start = BattleEngine.start(wick, Random(1))
        assertEquals(8, start.turnsToEscape)
        val seventh = BattleEngine.enemyTurn(start.copy(phase = Phase.ENEMY_TURN, turn = 7), Random(1))
        assertEquals(Phase.PLAYER_TURN, seventh.phase)
        assertEquals(1, seventh.turnsToEscape)
        val gone = BattleEngine.enemyTurn(seventh.copy(phase = Phase.ENEMY_TURN), Random(1))
        assertEquals(Phase.DEFEAT, gone.phase)
        assertTrue(gone.escaped)
        assertTrue(gone.message.endsWith("escapes into the night!"))
        assertEquals(gone.heroMaxHp, gone.heroHp)
        // Enemies without the trait never escape.
        assertNull(BattleEngine.start(wisp, Random(1)).turnsToEscape)
    }

    @Test
    fun snuffPutsOutStars() {
        val starry = boardOf("STAR").withStar(0, StarKind.STAR).withStar(5, StarKind.METEOR).withStar(9, StarKind.HALO)
        val s = BattleEngine.start(wisp, Random(1)).copy(board = starry, phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Snuff(2))
        val after = BattleEngine.enemyTurn(s, Random(3))
        assertEquals(1, after.board.tiles.count { it.lit })
        assertEquals(2, after.lastEnemy!!.targets.size)
        val none = BattleEngine.enemyTurn(s.copy(board = boardOf("STAR")), Random(3))
        assertTrue(none.message.contains("finds no stars to snuff"))
    }

    @Test
    fun familiarsChargeEachTurnAndActWhenFull() {
        var s = BattleEngine.start(wisp, Random(1), charms = listOf(Charm.WICK)).copy(board = boardOf("STAR"), enemyHp = 999)
        assertEquals(Charm.WICK, s.familiar)
        repeat(3) {
            s = BattleEngine.cast((0..3).fold(s.copy(board = boardOf("STAR"))) { st, p -> BattleEngine.toggleTile(st, p) }, words, Random(it))
            s = BattleEngine.enemyTurn(s.copy(forcedMove = EnemyMove.Brace(1)), Random(it))
        }
        assertEquals(3, s.familiarCharge)
        // The fourth turn fills it; it acts at the start of the next turn, cleansing two hazards (rooted first).
        s = BattleEngine.newLetters(s, Random(9))
        assertEquals(4, s.familiarCharge)
        val hazy = s.copy(board = s.board.withHazard(listOf(1, 2, 3), Hazard.HOLLOWED).withHazard(listOf(7), Hazard.ROOTED, 2))
        val acted = BattleEngine.enemyTurn(hazy.copy(forcedMove = EnemyMove.Brace(1)), Random(1))
        assertEquals(0, acted.familiarCharge)
        assertEquals(2, acted.board.hazardPositions.size)
        assertNull(acted.board[7].hazard)
        assertTrue(acted.message.contains("Wick cleanses 2 tiles."))
    }

    @Test
    fun aFullFamiliarWaitsUntilItHasWork() {
        val s = BattleEngine.start(wisp, Random(1), charms = listOf(Charm.WICK)).copy(board = boardOf("STAR"), familiarCharge = 4, phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Brace(1))
        val idle = BattleEngine.enemyTurn(s, Random(1))
        assertEquals(4, idle.familiarCharge)
        assertFalse(idle.message.contains("Wick"))
        // Without a familiar, nothing charges.
        val plain = BattleEngine.newLetters(BattleEngine.start(wisp, Random(1)), Random(1))
        assertEquals(0, plain.familiarCharge)
    }

    @Test
    fun trialStateSaves() {
        val s = BattleEngine.start(wick, Random(1), charms = listOf(Charm.WICK)).copy(familiarCharge = 3, escaped = true)
        val back = BattleSave.decode(BattleSave.encode(s)) { Campaign.byId(it) }!!
        assertEquals(3, back.familiarCharge)
        assertTrue(back.escaped)
    }
}
