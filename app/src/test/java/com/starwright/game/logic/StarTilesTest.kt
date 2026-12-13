package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Every kind of star tile does what its card says, played through a whole turn. */
class StarTilesTest {

    private val words = WordList.parse(sequenceOf("star:n", "stars:n", "tars"))
    /** Strike, Hollow, Strike: a Tidal tile visibly changes what it does next. */
    private val moth = Campaign.battles.first { it.id == "murk_moth" }

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun battle(board: Board) = BattleEngine.start(moth, Random(1)).copy(board = board, wordsCast = 1)
    private fun cast(state: BattleState) = BattleEngine.cast((0..3).fold(state) { s, p -> BattleEngine.toggleTile(s, p) }, words, Random(1))

    @Test
    fun tidalWashesAwayTheUpcomingMove() {
        val start = battle(boardOf("STAR").withStar(0, StarKind.TIDE))
        assertTrue(start.nextMove is EnemyMove.Strike)
        val after = cast(start)
        // The strike it showed is gone: it uses the move after it instead (Hollow, which hollows tiles and hits for
        // its own small damage). The rule never costs the enemy its turn.
        assertTrue(after.nextMove is EnemyMove.Hollow)
        val turn = BattleEngine.enemyTurn(after, Random(1))
        val hollow = turn.lastEnemy!!.move as EnemyMove.Hollow
        assertEquals(after.heroHp - hollow.damage, turn.heroHp)
        // Without the tide it strikes.
        val plain = cast(battle(boardOf("STAR")))
        val hit = BattleEngine.enemyTurn(plain, Random(1))
        assertTrue(hit.lastEnemy!!.move is EnemyMove.Strike)
        assertTrue(hit.heroHp < plain.heroHp)
    }

    @Test
    fun litAddsPower() {
        val plain = BattleEngine.preview((0..3).fold(battle(boardOf("STAR"))) { s, p -> BattleEngine.toggleTile(s, p) }, words)
        val lit = BattleEngine.preview((0..3).fold(battle(boardOf("STAR").withStar(0, StarKind.LIT))) { s, p -> BattleEngine.toggleTile(s, p) }, words)
        assertTrue(lit.damage > plain.damage)
    }

    @Test
    fun moonlitWards() {
        assertEquals(Stars.MOON_WARD, cast(battle(boardOf("STAR").withStar(1, StarKind.MOON))).ward)
    }

    @Test
    fun cometStrikesAgainForHalf() {
        val start = battle(boardOf("STAR").withStar(2, StarKind.COMET))
        val p = BattleEngine.preview((0..3).fold(start) { s, q -> BattleEngine.toggleTile(s, q) }, words)
        assertEquals(listOf((p.damage + 1) / 2), p.echoes)
        assertEquals(p.damage + p.echoes.sum(), start.enemyHp - cast(start).enemyHp)
    }

    @Test
    fun kindledSetsItBurning() {
        val after = cast(battle(boardOf("STAR").withStar(0, StarKind.KINDLED)))
        assertTrue(after.enemyScorch >= Stars.KINDLED_MIN)
        // It burns before its move.
        val turn = BattleEngine.enemyTurn(after, Random(1))
        assertTrue(turn.enemyHp < after.enemyHp)
    }

    @Test
    fun frostlitHalvesItsNextHit() {
        val after = cast(battle(boardOf("STAR").withStar(0, StarKind.FROST)))
        assertTrue(after.weakened)
        val turn = BattleEngine.enemyTurn(after.copy(forcedMove = EnemyMove.Strike(8, 8)), Random(1))
        assertEquals(after.heroHp - 4, turn.heroHp)
    }

    @Test
    fun dewlitHeals() {
        val after = cast(battle(boardOf("STAR").withStar(0, StarKind.DEW)).copy(heroHp = 10))
        assertEquals(10 + Stars.dewHeal(BattleEngine.HERO_MAX_HP), after.heroHp)
    }
}
