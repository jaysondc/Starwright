package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Every kind of celestial tile does what its card says, played through a whole turn. */
class StarTilesTest {

    private val words = WordList.parse(sequenceOf("star:n", "stars:n", "tars"))
    /** Strike, Hollow, Strike: Comet cancels the strike. */
    private val moth = Campaign.battles.first { it.id == "murk_moth" }

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun battle(board: Board, enemy: EnemyDef = moth) = BattleEngine.start(enemy, Random(1)).copy(board = board, wordsCast = 1)
    private fun spell(state: BattleState) = (0..3).fold(state) { s, p -> BattleEngine.toggleTile(s, p) }
    private fun cast(state: BattleState) = BattleEngine.cast(spell(state), words, Random(1))

    @Test
    fun cometCancelsExactlyOneTurnIncludingWindUp() {
        val start = battle(boardOf("STAR").withStar(0, StarKind.COMET)).copy(windUp = true)
        assertTrue(BattleEngine.preview(spell(start), words).freezes)
        val after = cast(start)
        assertTrue(after.frozen)
        assertFalse(after.windUp)
        val turn = BattleEngine.enemyTurn(after, Random(1))
        assertEquals(start.heroHp, turn.heroHp)
        assertEquals(EnemyMove.Rest, turn.lastEnemy!!.move)
        assertFalse(turn.frozen)
        assertTrue(turn.nextMove is EnemyMove.Hollow)
    }

    @Test
    fun frozenWaveCombinesBothEffectsWithoutStackingFreeze() {
        val board = boardOf("STAR").withStar(0, StarKind.COMET).withStar(1, StarKind.MOON).withStar(2, StarKind.COMET)
        val after = cast(battle(board).copy(enemyHp = 100))
        assertTrue(after.frozen)
        assertEquals(2, after.moonTurns)
        val turn = BattleEngine.enemyTurn(after, Random(1))
        assertFalse(turn.frozen)
        assertEquals(1, turn.moonTurns)
    }

    @Test
    fun forgeUpgradesAndOverkillFollowTheSameOrder() {
        assertEquals(StarKind.MOON, Stars.nextTier(StarKind.NEBULA))
        assertEquals(StarKind.COMET, Stars.nextTier(StarKind.MOON))
        assertEquals(StarKind.FLARE, Stars.nextTier(StarKind.COMET))
        assertEquals(StarKind.MOON, OverkillGrade.ECLIPSE.star)
        assertEquals(StarKind.COMET, OverkillGrade.STARFALL.star)
    }

    @Test
    fun celestialTilesBoostDamage() {
        val plain = BattleEngine.preview((0..3).fold(battle(boardOf("STAR"))) { s, p -> BattleEngine.toggleTile(s, p) }, words)
        val lit = BattleEngine.preview((0..3).fold(battle(boardOf("STAR").withStar(0, StarKind.STAR))) { s, p -> BattleEngine.toggleTile(s, p) }, words)
        assertTrue(lit.damage > plain.damage)
    }

    @Test
    fun haloPurifiesAndProtectsForOneEnemyTurn() {
        val board = boardOf("STAR").withStar(1, StarKind.HALO).withHazard(listOf(15), Hazard.SHADOWED)
        val after = cast(battle(board).copy(scorch = 4, muted = 2))
        assertTrue(after.haloProtection)
        assertEquals(0, after.scorch)
        assertEquals(0, after.muted)
        assertTrue(after.board.hazardPositions.isEmpty())
        val turn = BattleEngine.enemyTurn(after.copy(forcedMove = EnemyMove.Strike(8, 8)), Random(1))
        assertEquals(after.heroHp, turn.heroHp)
        assertTrue(!turn.haloProtection)
    }

    @Test
    fun meteorDoublesBaseDamageAndRestoresSupplies() {
        val start = battle(boardOf("STAR").withStar(2, StarKind.METEOR)).copy(heroHp = 10)
        val after = cast(start)
        assertEquals(10, start.enemyHp - after.enemyHp)
        assertEquals(start.heroMaxHp, after.heroHp)
        for (item in listOf(Item.DEWDROP, Item.EMBER_VIAL, Item.LANTERN_OIL)) {
            assertEquals(start.inventory[item] + 1, after.inventory[item])
        }
    }

    @Test
    fun flareSetsItBurning() {
        val after = cast(battle(boardOf("STAR").withStar(0, StarKind.FLARE)))
        assertTrue(after.celestialBurn >= Stars.FLARE_MIN)
        // It burns before its move.
        val turn = BattleEngine.enemyTurn(after, Random(1))
        assertTrue(turn.enemyHp < after.enemyHp)
    }

    @Test
    fun moonHalvesDamageForTwoTurns() {
        val start = battle(boardOf("STAR")).copy(enemyHp = 100)
        val after = cast(start.copy(board = start.board.withStar(0, StarKind.MOON)))
        assertEquals(30, after.lastStrike!!.parts.boostPct)
        assertEquals(7, start.enemyHp - after.enemyHp)
        assertEquals(2, after.moonTurns)
        val turn = BattleEngine.enemyTurn(after.copy(forcedMove = EnemyMove.Strike(8, 8)), Random(1))
        assertEquals(after.heroHp - 4, turn.heroHp)
        assertEquals(1, turn.moonTurns)
        val second = BattleEngine.enemyTurn(turn.copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Strike(8, 8)), Random(1))
        assertEquals(turn.heroHp - 4, second.heroHp)
        assertEquals(0, second.moonTurns)
    }

    @Test
    fun nebulaHeals() {
        val after = cast(battle(boardOf("STAR").withStar(0, StarKind.NEBULA)).copy(heroHp = 10))
        assertEquals(10 + Stars.nebulaHeal(BattleEngine.HERO_MAX_HP), after.heroHp)
        assertEquals(6, Stars.nebulaHeal(50))
    }
}
