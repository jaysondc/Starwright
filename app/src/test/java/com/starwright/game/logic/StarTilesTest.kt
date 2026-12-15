package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Every kind of celestial tile does what its card says, played through a whole turn. */
class StarTilesTest {

    private val words = WordList.parse(sequenceOf("star:n", "stars:n", "tars"))
    /** Strike, Hollow, Strike: a Moon tile visibly changes what it does next. */
    private val moth = Campaign.battles.first { it.id == "murk_moth" }

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun battle(board: Board, enemy: EnemyDef = moth) = BattleEngine.start(enemy, Random(1)).copy(board = board, wordsCast = 1)
    private fun spell(state: BattleState) = (0..3).fold(state) { s, p -> BattleEngine.toggleTile(s, p) }
    private fun cast(state: BattleState) = BattleEngine.cast(spell(state), words, Random(1))

    @Test
    fun moonWashesAwayTheUpcomingMove() {
        val start = battle(boardOf("STAR").withStar(0, StarKind.MOON))
        assertTrue(start.nextMove is EnemyMove.Strike)
        // Spelling the word previews the wash: one move washed away, and what the enemy will show instead.
        val preview = BattleEngine.preview(spell(start), words)
        assertEquals(1, preview.moonSkips)
        assertTrue(start.washedTo(preview.moonSkips) is EnemyMove.Hollow)
        val after = cast(start)
        assertEquals(listOf(start.nextMove), after.lastStrike!!.washed)
        assertTrue(after.message.contains("the tide washes away Strike"))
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
    fun washingAChargedSwingWashesTheWindUpToo() {
        // Wind Up, Strike 8–10, Brace 5, Strike 6–8: here it has wound up and shows its doubled strike.
        val golem = Campaign.battles.first { it.name == "Grist Golem" }
        val charged = battle(boardOf("STAR").withStar(0, StarKind.MOON), golem).copy(moveIndex = 1, windUp = true)
        assertTrue(charged.nextMove is EnemyMove.Strike)
        val after = cast(charged)
        assertTrue(after.lastStrike!!.washedCharge)
        assertFalse(after.windUp)
        assertTrue(after.nextMove is EnemyMove.Brace)
        // Without the tide the charge waits for its next hit.
        assertTrue(cast(battle(boardOf("STAR"), golem).copy(moveIndex = 1, windUp = true)).windUp)
    }

    @Test
    fun aSteadfastEnemyIsOnlySlowedByTheTide() {
        val hoarfang = Campaign.battles.first { it.traits.steadfast && !it.traits.moonProof }
        val start = battle(boardOf("STAR").withStar(0, StarKind.MOON), hoarfang)
        assertEquals(0, BattleEngine.preview(spell(start), words).moonSkips)
        val after = cast(start)
        assertTrue(after.weakened)
        assertEquals(start.moveIndex, after.moveIndex)
    }

    @Test
    fun litAddsPower() {
        val plain = BattleEngine.preview((0..3).fold(battle(boardOf("STAR"))) { s, p -> BattleEngine.toggleTile(s, p) }, words)
        val lit = BattleEngine.preview((0..3).fold(battle(boardOf("STAR").withStar(0, StarKind.STAR))) { s, p -> BattleEngine.toggleTile(s, p) }, words)
        assertTrue(lit.damage > plain.damage)
    }

    @Test
    fun haloWardsMoreInLaterActs() {
        assertEquals(6, cast(battle(boardOf("STAR").withStar(1, StarKind.HALO))).ward)
        val actTwo = Campaign.battles.first { Campaign.chapterOf(it)!!.number == 11 }
        assertEquals(10, cast(battle(boardOf("STAR").withStar(1, StarKind.HALO), actTwo)).ward)
        assertEquals(listOf(6, 6, 10, 10, 14), listOf(1, 10, 11, 20, 21).map { Stars.haloWard(it) })
    }

    @Test
    fun meteorStrikesAgainForHalf() {
        val start = battle(boardOf("STAR").withStar(2, StarKind.METEOR))
        val p = BattleEngine.preview((0..3).fold(start) { s, q -> BattleEngine.toggleTile(s, q) }, words)
        assertEquals(listOf((p.damage + 1) / 2), p.echoes)
        assertEquals(p.damage + p.echoes.sum(), start.enemyHp - cast(start).enemyHp)
    }

    @Test
    fun flareSetsItBurning() {
        val after = cast(battle(boardOf("STAR").withStar(0, StarKind.FLARE)))
        assertTrue(after.enemyScorch >= Stars.FLARE_MIN)
        // It burns before its move.
        val turn = BattleEngine.enemyTurn(after, Random(1))
        assertTrue(turn.enemyHp < after.enemyHp)
    }

    @Test
    fun cometHalvesItsNextHit() {
        val after = cast(battle(boardOf("STAR").withStar(0, StarKind.COMET)))
        assertTrue(after.weakened)
        val turn = BattleEngine.enemyTurn(after.copy(forcedMove = EnemyMove.Strike(8, 8)), Random(1))
        assertEquals(after.heroHp - 4, turn.heroHp)
    }

    @Test
    fun nebulaHeals() {
        val after = cast(battle(boardOf("STAR").withStar(0, StarKind.NEBULA)).copy(heroHp = 10))
        assertEquals(10 + Stars.nebulaHeal(BattleEngine.HERO_MAX_HP), after.heroHp)
        assertEquals(6, Stars.nebulaHeal(50))
    }
}
