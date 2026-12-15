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
            .withStar(0, StarKind.METEOR)
            .withStar(3, StarKind.HALO)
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
            board = state.board.withHazard(listOf(9, 10), Hazard.ROOTED, hazardTurns = 1).withStar(4, StarKind.MOON),
            luck = Luck().pick(Luck.DROPS, listOf(Item.DEWDROP to 1, Item.EMBER_VIAL to 1), { it.name }, Random(2)).second,
            eventCounter = 42,
        )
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

    /** The celestial tiles were renamed after these saves: COMET and MOON named other kinds then. */
    @Test
    fun savesFromBeforeTheRenameKeepEachTilesEffect() {
        val state = BattleEngine.start(enemies[0], Random(3))
        val new = BattleSave.encode(state.copy(stolenStars = listOf(StarKind.METEOR, StarKind.COMET)))
        fun load(text: String) = BattleSave.decode(text) { state.enemy }!!
        assertEquals(listOf(StarKind.METEOR, StarKind.COMET), load(new).stolenStars)
        val old = new.lines().filterNot { it.startsWith("takenStars") }.joinToString("\n") + "\nstolenStars=LIT,MOON,TIDE,COMET,KINDLED,FROST,DEW"
        assertEquals(StarKind.entries.toList(), load(old).stolenStars)
        val board = Board.decode("ALBMCTDCEKFFGDH-I-J-K-L-M-N-O-P-")!!
        assertEquals(StarKind.entries.toList(), board.tiles.mapNotNull { it.star })
        assertEquals(mapOf(Achievement.METEOR_RIDER to 2), Achievement.decode("COMET_RIDER:2"))
    }
}
