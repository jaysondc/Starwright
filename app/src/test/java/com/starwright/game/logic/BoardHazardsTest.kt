package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Shadowed, Luring, Rimed and Frozen: the hazards that work on the tiles around them. "Touching" is up, down, left, right. */
class BoardHazardsTest {

    private val words = WordList(setOf("cat", "star", "tars", "rats", "starlit"))

    /**
     * ```
     *  0 S   1 T   2 A   3 R
     *  4 L   5 I   6 T   7 E
     *  8 O   9 N  10 D  11 U
     * 12 G  13 M  14 O  15 E
     * ```
     */
    private val clean = Board("STARLITEONDUGMOE".mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    private val toad = Campaign.battles.first { it.id == "mire_toad" }

    private fun battle(board: Board, enemy: EnemyDef = toad) =
        BattleEngine.start(enemy.copy(maxHp = 500, traits = Traits()), Random(1)).copy(board = board)
    private fun spell(s: BattleState, vararg at: Int) = at.fold(s) { b, p -> BattleEngine.toggleTile(b, p) }
    private fun cast(s: BattleState, vararg at: Int) = BattleEngine.cast(spell(s, *at), words, Random(2))

    @Test
    fun aCastDropsSurvivorsAndTheirHazardsInBothLayouts() {
        for (shape in BoardShape.entries) {
            val n = shape.columns
            val tiles = List(shape.size) { i -> Tile(i.toLong(), when (i) {
                n -> 'C'
                n * 3 -> 'A'
                n + 1 -> 'T'
                else -> 'E'
            }) }
            val board = Board(tiles, 100).withStar(0, StarKind.HALO).withHazard(listOf(2*n), Hazard.THORNED)
            val result = cast(battle(board), n, 3*n, n+1).board
            assertEquals(0L, result[2*n].id)
            assertEquals(StarKind.HALO, result[2*n].star)
            assertEquals(Hazard.THORNED, result[3*n].hazard)
            assertEquals(1L, result[n+1].id)
            assertTrue(result[0].id >= 100 && result[n].id >= 100)
            assertEquals(shape.size, result.tiles.distinctBy { it.id }.size)
        }
    }

    @Test
    fun beltAndBestWordSurvivePause() {
        val state = battle(clean.withStar(0, StarKind.HALO).withHazard(listOf(1), Hazard.THORNED))
            .copy(belt = listOf(Item.LANTERN_OIL), inventory = Inventory.STARTING.add(Item.EMBER_VIAL))
        val result = cast(state, 0, 1, 2, 3)
        val saved = requireNotNull(BattleSave.decode(BattleSave.encode(result)) { state.enemy })
        assertEquals(state.belt, saved.belt)
        assertEquals(result.bestWord, saved.bestWord)
        assertTrue(saved.bestWord!!.details.contains("Thorned"))
        assertFalse(BattleEngine.canUse(saved.copy(phase = Phase.PLAYER_TURN), Item.EMBER_VIAL))
    }

    // ---- Shadowed --------------------------------------------------------------------------

    @Test
    fun anUnusedShadowSuppressesButPreservesStars() {
        val board = clean.withHazard(listOf(9), Hazard.SHADOWED).withStar(10, StarKind.METEOR).withStar(13, StarKind.HALO).withStar(14, StarKind.MOON)
        val after = cast(battle(board), 0, 1, 2, 3)
        assertNull(after.board[10].shining)
        assertEquals(StarKind.METEOR, after.board.clearHazards()[10].shining)
        assertNull(after.board[13].shining)
        // Diagonal isn't touching.
        assertEquals(StarKind.MOON, after.board[14].star)
        assertEquals(Hazard.SHADOWED, after.board.tickHazards().tickHazards().tickHazards()[9].hazard)
    }

    @Test
    fun usingTheShadowSavesTheStar() {
        val board = clean.withHazard(listOf(1), Hazard.SHADOWED).withStar(5, StarKind.METEOR)
        assertEquals(StarKind.METEOR, cast(battle(board), 0, 1, 2, 3).board[5].star)
        // STAR with the other T leaves the shadow on the board.
        assertNull(cast(battle(board), 0, 6, 2, 3).board[5].shining)
    }

    @Test
    fun aStarIsSafeOnTheTurnItsForged() {
        // STARLIT's Halo lands on its last letter's square (6), right beside the shadow.
        val board = clean.withHazard(listOf(10), Hazard.SHADOWED)
        val forged = cast(battle(board), 0, 1, 2, 3, 4, 5, 6)
        assertEquals(StarKind.HALO, forged.board[6].star)
        // The turn after, it isn't.
        assertEquals(setOf(6), forged.board.reach(emptyList()).goingOut)
    }

    @Test
    fun shadowsLandBesideStarsWhenTheyCan() {
        val board = clean.withStar(0, StarKind.STAR)
        repeat(30) { seed -> assertEquals(setOf(1, 4), BattleEngine.pickTargets(board, 2, Random(seed), Hazard.SHADOWED).toSet()) }
    }

    @Test
    fun newLettersClearsShadowsBeforeTheyBite() {
        val board = clean.withHazard(listOf(9), Hazard.SHADOWED).withStar(10, StarKind.METEOR)
        assertEquals(StarKind.METEOR, BattleEngine.newLetters(battle(board), Random(3)).board[10].star)
    }

    // ---- Luring ----------------------------------------------------------------------------

    @Test
    fun aLureDoublesEachTurnAndCostsMoreEachAct() {
        val night = Campaign.battles.first { it.id == "night_mother" }
        fun prices(s: BattleState) = (3 downTo 1).map { BattleEngine.lureCost(s, it) }
        assertEquals(listOf(2, 4, 8), prices(battle(clean)))
        assertEquals(listOf(3, 6, 12), prices(battle(clean, night)))
        // The Hourglass halves the price and leaves the countdown alone.
        val glass = battle(clean).copy(charms = listOf(Charm.HOURGLASS), phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Lure(0))
        assertEquals(listOf(1, 2, 4), prices(glass))
        assertEquals(listOf(3), BattleEngine.enemyTurn(glass, Random(1)).board.tiles.filter { it.hazard == Hazard.LURING }.map { it.hazardTurns })
        // Other hazards still fade a turn sooner.
        assertEquals(listOf(2, 2), BattleEngine.enemyTurn(glass.copy(forcedMove = EnemyMove.Rime(2, 0)), Random(1)).board.tiles.filter { it.hazard == Hazard.RIMED }.map { it.hazardTurns })
    }

    @Test
    fun usingALureCostsItsPriceThisTurn() {
        for ((turns, price) in listOf(3 to 2, 2 to 4, 1 to 8)) {
            val s = battle(clean.withHazard(listOf(0), Hazard.LURING, turns))
            assertEquals(price, BattleEngine.preview(spell(s, 0, 1, 2, 3), words).cost)
            assertEquals(s.heroHp - price, cast(s, 0, 1, 2, 3).heroHp)
        }
    }

    @Test
    fun anUnusedLureWaitsThenBursts() {
        val waiting = battle(clean.withHazard(listOf(15), Hazard.LURING, 2))
        assertEquals(waiting.heroHp, cast(waiting, 0, 1, 2, 3).heroHp)
        val last = battle(clean.withHazard(listOf(15), Hazard.LURING, 1))
        val after = cast(last, 0, 1, 2, 3)
        assertEquals(last.heroHp - 8, after.heroHp)
        assertEquals(8, after.damageTaken)
        assertNull(after.board[15].hazard)
    }

    @Test
    fun wardSoaksALureAndItCantFinishWren() {
        val s = battle(clean.withHazard(listOf(15), Hazard.LURING, 1))
        val warded = cast(s.copy(ward = 10), 0, 1, 2, 3)
        assertEquals(s.heroHp, warded.heroHp)
        assertEquals(2, warded.ward)
        assertEquals(1, cast(s.copy(heroHp = 3), 0, 1, 2, 3).heroHp)
        // New letters takes a plain lured tile away; one on a star stays, and bursts.
        assertEquals(s.heroHp, BattleEngine.newLetters(s, Random(1)).heroHp)
        val starred = s.copy(board = s.board.withStar(15, StarKind.STAR))
        assertEquals(s.heroHp - 8, BattleEngine.newLetters(starred, Random(1)).heroHp)
        assertEquals(1, BattleEngine.newLetters(starred.copy(heroHp = 3), Random(1)).heroHp)
    }

    @Test
    fun aWinStopsTheBurst() {
        val s = battle(clean.withHazard(listOf(15), Hazard.LURING, 1)).copy(enemyHp = 1)
        val after = cast(s, 0, 1, 2, 3)
        assertEquals(Phase.VICTORY, after.phase)
        assertEquals(s.heroHp, after.heroHp)
        assertTrue(after.board.hazardPositions.isEmpty())
    }

    // ---- Rimed -----------------------------------------------------------------------------

    @Test
    fun usedRimeHollowsWhatItTouchesOutsideTheWord() {
        // STAR with the second T (6): 5, 7 and 10 touch it outside the word; 2 is in the word; 7 already has a hazard.
        val board = clean.withHazard(listOf(6), Hazard.RIMED).withHazard(listOf(7), Hazard.THORNED)
        val after = cast(battle(board), 0, 6, 2, 3)
        assertEquals(setOf(5, 10), after.board.hazardPositions.filter { after.board[it].hazard == Hazard.HOLLOWED }.toSet())
        assertEquals(3, after.board[5].hazardTurns)
        assertEquals(Hazard.THORNED, after.board[7].hazard)
        // Left alone, it does nothing and fades.
        val idle = cast(battle(clean.withHazard(listOf(15), Hazard.RIMED, 1)), 0, 1, 2, 3)
        assertTrue(idle.board.hazardPositions.isEmpty())
    }

    // ---- Frozen ----------------------------------------------------------------------------

    @Test
    fun aFrozenStarIsJustItsLetter() {
        val star = clean.withStar(1, StarKind.METEOR)
        val bright = BattleEngine.preview(spell(battle(star), 0, 1, 2, 3), words)
        val cold = BattleEngine.preview(spell(battle(star.withHazard(listOf(1), Hazard.FROZEN)), 0, 1, 2, 3), words)
        val plain = BattleEngine.preview(spell(battle(clean), 0, 1, 2, 3), words)
        assertEquals(1, bright.echoes.size)
        assertTrue(cold.valid)
        assertEquals(plain.totalDamage, cold.totalDamage)
        // The other effects are cold too.
        val halo = battle(clean.withStar(1, StarKind.HALO).withHazard(listOf(1), Hazard.FROZEN))
        assertEquals(0, cast(halo, 0, 1, 2, 3).ward)
        val moon = battle(clean.withStar(1, StarKind.MOON).withHazard(listOf(1), Hazard.FROZEN))
        assertEquals(0, BattleEngine.preview(spell(moon, 0, 1, 2, 3), words).moonSkips)
    }

    @Test
    fun usingATileBesideItThawsIt() {
        val board = clean.withStar(5, StarKind.METEOR).withHazard(listOf(5), Hazard.FROZEN)
        val near = cast(battle(board), 0, 1, 2, 3)
        assertNull(near.board[5].hazard)
        assertEquals(StarKind.METEOR, near.board[5].star)
        val far = cast(battle(clean.withStar(13, StarKind.METEOR).withHazard(listOf(13), Hazard.FROZEN)), 0, 1, 2, 3)
        assertEquals(Hazard.FROZEN, far.board[13].hazard)
    }

    @Test
    fun frostOnlyTakesStarsAndLeavesWithThem() {
        val freeze = battle(clean).copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Freeze(1, 3))
        val none = BattleEngine.enemyTurn(freeze, Random(1))
        assertTrue(none.board.hazardPositions.isEmpty())
        assertEquals(3, none.lastEnemy!!.damage)
        val one = BattleEngine.enemyTurn(freeze.copy(board = clean.withStar(8, StarKind.HALO)), Random(1))
        assertEquals(listOf(8), one.board.hazardPositions)
        assertFalse(one.board.withStar(8, null).hazardPositions.contains(8))
    }

    @Test
    fun lanternOilCleansesAllFour() {
        for (h in listOf(Hazard.SHADOWED, Hazard.LURING, Hazard.RIMED, Hazard.FROZEN)) {
            val s = battle(clean.withStar(8, StarKind.STAR).withHazard(listOf(8), h)).copy(inventory = Inventory().add(Item.LANTERN_OIL))
            assertTrue(BattleEngine.useItem(s, Item.LANTERN_OIL).board.hazardPositions.isEmpty())
        }
    }
}
