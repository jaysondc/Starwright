package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

/** A battle saved mid-fight comes back exactly as it was. */
class BattleSaveTest {

    private val enemies = Campaign.chapter1.battles
    private fun lookup(id: String) = enemies.firstOrNull { it.id == id }

    @Test
    fun boardKeepsStarsHazardsAndRoots() {
        val board = Board.generate(Random(4))
            .withStar(0, StarKind.COMET)
            .withStar(3, StarKind.MOON)
            .withHazard(listOf(5), Hazard.ROOTED, hazardTurns = 2)
            .withHazard(listOf(6), Hazard.SHROUDED)
            .withHazard(listOf(7), Hazard.THORNED)
        val back = BattleSave.decodeBoard(BattleSave.encodeBoard(board))!!
        assertEquals(board.tiles.map { listOf(it.letter, it.star, it.hazard, it.hazardTurns) }, back.tiles.map { listOf(it.letter, it.star, it.hazard, it.hazardTurns) })
    }

    @Test
    fun midBattleStateRoundTrips() {
        val rustOwl = enemies[3]
        var state = BattleEngine.start(rustOwl, Random(9), Inventory.STARTING, charms = listOf(Charm.FEATHER, Charm.BOOTS))
        state = state.copy(
            enemyHp = 17, heroHp = 31, moveIndex = 4, brace = 5, emberReady = true, ward = 6, turn = 5,
            selection = listOf(2, 0, 11), message = "Rust Owl braces. Your next word deals 5 less.",
            wordsCast = 4, bestWord = BestWord("LANTERN", 21), damageTaken = 19, usedNewLetters = true,
            board = state.board.withHazard(listOf(9, 10), Hazard.ROOTED, hazardTurns = 1).withStar(4, StarKind.TIDE),
            luck = Luck().pick(Luck.DROPS, listOf(Item.DEWDROP to 1, Item.EMBER_VIAL to 1), { it.name }, Random(2)).second,
            eventCounter = 42,
        )
        // Moving the pattern on changes the next move, so its marks are redone (a strike marks nothing).
        state = BattleEngine.mark(state, Random(1))
        val back = BattleSave.decode(BattleSave.encode(state), ::lookup)!!
        val clean = { s: BattleState -> s.copy(board = Board(s.board.tiles.mapIndexed { i, t -> t.copy(id = i.toLong()) }, Board.SIZE.toLong())) }
        assertEquals(clean(state), back)
    }

    @Test
    fun enemyTurnPhaseSurvivesSoItCanResume() {
        val state = BattleEngine.start(enemies[0], Random(1)).copy(phase = Phase.ENEMY_TURN)
        assertEquals(Phase.ENEMY_TURN, BattleSave.decode(BattleSave.encode(state), ::lookup)!!.phase)
    }

    @Test
    fun unreadableSavesAreIgnored() {
        assertNull(BattleSave.decode(null, ::lookup))
        assertNull(BattleSave.decode("enemy=nobody\nboard=xyz", ::lookup))
        val good = BattleSave.encode(BattleEngine.start(enemies[0], Random(1)))
        assertNull(BattleSave.decode(good.replace("enemy=gloomwisp", "enemy=missing"), ::lookup))
    }
}
