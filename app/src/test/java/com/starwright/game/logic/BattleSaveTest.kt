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
            .withHazard(listOf(6), Hazard.SHADOWED)
            .withHazard(listOf(7), Hazard.THORNED)
            .withHazard(listOf(8), Hazard.LURING, hazardTurns = 1)
            .withHazard(listOf(9), Hazard.RIMED)
            .withHazard(listOf(3), Hazard.FROZEN)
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
        assertEquals(state, back)
    }

    @Test
    fun enemyTurnPhaseSurvivesSoItCanResume() {
        val state = BattleEngine.start(enemies[0], Random(1)).copy(phase = Phase.ENEMY_TURN)
        assertEquals(Phase.ENEMY_TURN, BattleSave.decode(BattleSave.encode(state), ::lookup)!!.phase)
    }

    @Test
    fun frozenWaveResumesOnceAndOldProtectionStillCountsDown() {
        val state = BattleEngine.start(enemies.first(), Random(1)).copy(
            phase = Phase.ENEMY_TURN, frozen = true, moonTurns = 2)
        val encoded = BattleSave.encode(state)
        val loaded = requireNotNull(BattleSave.decode(encoded, ::lookup))
        val after = BattleEngine.enemyTurn(loaded, Random(2))
        assertEquals(EnemyMove.Rest, after.lastEnemy!!.move)
        assertEquals(false, after.frozen)
        assertEquals(1, after.moonTurns)

        val legacy = encoded.replace("moonTurns=", "cometTurns=").replace("frozen=true", "")
        val old = requireNotNull(BattleSave.decode(legacy, ::lookup))
        assertEquals(false, old.frozen)
        assertEquals(2, old.moonTurns)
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
        assertEquals(StarKind.entries.filter { it != StarKind.AURORA }, load(old).stolenStars)
        val board = Board.decode("ALBMCTDCEKFFGDH-I-J-K-L-M-N-O-P-")!!
        assertEquals(StarKind.entries.filter { it != StarKind.AURORA }, board.tiles.mapNotNull { it.star })
        assertEquals(mapOf(Achievement.METEOR_RIDER to 2), Achievement.decode("COMET_RIDER:2"))
    }

    /** Shrouded (S) and tethered (K) tiles are gone from the game; a battle saved with them goes on without them. */
    @Test
    fun savesWithShroudedOrTetheredTilesLoadThemPlain() {
        val state = BattleEngine.start(enemies[0], Random(3))
        val board = "A-S2BLS1C-K3D-K3E-R2F--0G--0H--0I--0J--0K--0L--0M--0N--0O--0P--0"
        val old = BattleSave.encode(state).lines().joinToString("\n") { if (it.startsWith("board=")) "board=$board\ntethers=2:3" else it }
        val back = BattleSave.decode(old, ::lookup)!!
        assertEquals("ABCDEFGHIJKLMNOP", back.board.tiles.joinToString("") { it.letter.toString() })
        assertEquals(listOf(4), back.board.hazardPositions)
        assertEquals(StarKind.STAR, back.board[1].star)
        assertEquals(0, back.board[2].hazardTurns)
        // It plays on: the tiles that were tied can be used apart.
        assertEquals("C", BattleEngine.toggleTile(back, 2).word)
    }
}
