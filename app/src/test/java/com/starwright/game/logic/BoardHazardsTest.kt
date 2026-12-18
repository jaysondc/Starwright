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
        assertNull(after.board.tickHazards().tickHazards()[9].hazard)
    }

    @Test
    fun usingTheShadowSavesTheStar() {
        val board = clean.withHazard(listOf(1), Hazard.SHADOWED).withStar(5, StarKind.METEOR)
        assertEquals(StarKind.METEOR, cast(battle(board), 0, 1, 2, 3).board[5].star)
        // STAR with the other T leaves the shadow on the board.
        assertNull(cast(battle(board), 0, 6, 2, 3).board[5].shining)
    }

    @Test
    fun shadowDrainsTheSourceAndOrthogonalNeighborsOnly() {
        val board = clean.withHazard(listOf(5), Hazard.SHADOWED)
        for (position in listOf(1, 4, 5, 6, 9)) {
            assertEquals(0, board[position].power)
            assertEquals(0, board[position].forgingWeight)
            assertTrue(board[position].selectable)
        }
        assertTrue(board[0].power > 0)
        val preview = BattleEngine.preview(spell(battle(board), 0, 1, 2, 3), words)
        assertTrue(preview.valid)
        assertEquals(3, preview.scoringLength)
    }

    @Test
    fun shadowsPreferCleanPlainTilesOutsideAnExistingPatch() {
        val board = clean.withStar(0, StarKind.STAR).withHazard(listOf(5), Hazard.SHADOWED)
        val targets = BattleEngine.pickTargets(board, 2, Random(2), Hazard.SHADOWED)
        assertEquals(2, targets.size)
        assertTrue(targets.all { !board[it].lit && !board[it].shadowed })
    }

    @Test
    fun newLettersClearsShadowsBeforeTheyBite() {
        val board = clean.withHazard(listOf(9), Hazard.SHADOWED).withStar(10, StarKind.METEOR)
        assertEquals(StarKind.METEOR, BattleEngine.newLetters(battle(board), Random(3)).board[10].star)
    }

    // ---- Luring ----------------------------------------------------------------------------

    @Test
    fun aLureDoublesEachTurnAndScalesWithMaxHealth() {
        val night = Campaign.battles.first { it.id == "night_mother" }
        fun prices(s: BattleState) = (3 downTo 1).map { BattleEngine.lureCost(s, it) }
        assertEquals(listOf(2, 4, 8), prices(battle(clean)))
        assertEquals(listOf(3, 6, 12), prices(battle(clean, night).copy(heroMaxHp = 75)))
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
        // New letters clears lures before they burst, even on a celestial tile.
        assertEquals(s.heroHp, BattleEngine.newLetters(s, Random(1)).heroHp)
        val starred = s.copy(board = s.board.withStar(15, StarKind.STAR))
        assertEquals(s.heroHp, BattleEngine.newLetters(starred, Random(1)).heroHp)
        assertEquals(3, BattleEngine.newLetters(starred.copy(heroHp = 3), Random(1)).heroHp)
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
    fun usedRimeReplacesNeighborsIncludingHazardsAndUnspentStars() {
        val board = clean.withHazard(listOf(6), Hazard.RIMED)
            .withHazard(listOf(7), Hazard.LURING, 1).withStar(5, StarKind.METEOR)
            .withHazard(listOf(10), Hazard.ROOTED, resistant = true)
        val after = cast(battle(board), 0, 6, 2, 3)
        assertTrue(after.board.tiles.none { it.id in setOf(5L, 7L, 10L) })
        assertEquals(0, after.damageTaken)
        assertTrue(after.board.hazardPositions.isEmpty())
        val idle = cast(battle(clean.withHazard(listOf(15), Hazard.RIMED, 1)), 0, 1, 2, 3)
        assertTrue(idle.board.hazardPositions.isEmpty())
        assertTrue(idle.board.tiles.any { it.id == 15L })
    }

    @Test
    fun aFrozenLetterCannotBeSelectedUntilPurified() {
        val star = clean.withStar(1, StarKind.METEOR).withHazard(listOf(1), Hazard.FROZEN)
        val cold = battle(star)
        assertFalse(star[1].selectable)
        assertNull(star[1].shining)
        assertEquals(cold, BattleEngine.toggleTile(cold, 1))
        val purified = BattleEngine.useItem(cold, Item.LANTERN_OIL)
        assertTrue(purified.board[1].selectable)
        assertEquals(StarKind.METEOR, purified.board[1].shining)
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
    fun frostLocksAPlainTileEvenWhenNoStarIsPresent() {
        val freeze = battle(clean).copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Freeze(1, 3))
        val after = BattleEngine.enemyTurn(freeze, Random(1))
        val position = after.board.hazardPositions.single()
        assertFalse(after.board[position].selectable)
        assertEquals(Board.FREEZE_TURNS, after.board[position].hazardTurns)
        assertEquals(3, after.lastEnemy!!.damage)
        val mirror = BattleEngine.enemyTurn(freeze.copy(charms = listOf(Charm.CLEAR_MIRROR)), Random(1))
        assertEquals(Board.FREEZE_TURNS - 1, mirror.board[mirror.board.hazardPositions.single()].hazardTurns)
    }

    @Test
    fun hollowLosesForgingLengthAndDriftLosesPower() {
        val selected = spell(battle(clean.withHazard(listOf(0, 4), Hazard.HOLLOWED)), 0, 1, 2, 3, 4, 5, 6)
        assertTrue(BattleEngine.preview(selected, words).forges.isEmpty())
        for (seed in 0..15) {
            val drift = clean.withHazard(listOf(0, 2), Hazard.DRIFTING).drift(Random(seed))
            assertTrue(drift[0].letter in "BFGJKMPQVWXYZ")
            assertTrue(drift[2].letter in "IUO")
            assertEquals(0, drift[0].power)
        }
    }

    @Test
    fun lanternOilCleansesAllFour() {
        for (h in listOf(Hazard.SHADOWED, Hazard.LURING, Hazard.RIMED, Hazard.FROZEN)) {
            val s = battle(clean.withStar(8, StarKind.STAR).withHazard(listOf(8), h)).copy(inventory = Inventory().add(Item.LANTERN_OIL))
            assertTrue(BattleEngine.useItem(s, Item.LANTERN_OIL).board.hazardPositions.isEmpty())
        }
    }

    @Test
    fun coalsFollowSettledColumnsAndBurnThroughCelestials() {
        for (shape in BoardShape.entries) {
            val c = shape.columns
            val board = Board.generate(Random(9), shape).withHazard(listOf(0), Hazard.SMOULDERING)
                .withStar(2*c, StarKind.HALO)
            assertEquals(setOf(2*c), board.smokeTargets(listOf(c)))
            val fallen = board.settleColumns(listOf(c))
            assertEquals(2, fallen[c].hazardTurns)
            val saved = requireNotNull(BattleSave.restoreBoard(BattleSave.snapshot(fallen)))
            val (next, early) = saved.advanceCoals()
            assertEquals(0, early)
            assertEquals(Hazard.HOLLOWED, next[c].hazard)
            assertEquals(Hazard.SMOULDERING, next[2*c].hazard)
            assertNull(next[2*c].star)
            assertEquals(0, next[2*c].power)
            assertEquals(0, next[2*c].forgingWeight)
            val (floor, scorch) = next.advanceCoals()
            assertEquals(Board.COAL_SCORCH, scorch)
            assertEquals(Hazard.HOLLOWED, floor[3*c].hazard)
            assertEquals(0, floor.advanceCoals().second)
        }
    }

    @Test
    fun spendingCoalStopsItAndLeavingItCostsScorch() {
        val board = clean.withHazard(listOf(0), Hazard.SMOULDERING)
        assertTrue(board.smokeTargets(listOf(0)).isEmpty())
        assertTrue(cast(battle(board), 0, 1, 2, 3).board.hazardPositions.isEmpty())
        val floor = clean.withHazard(listOf(8), Hazard.SMOULDERING)
        val state = battle(floor).copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Strike(0, 0))
        val after = BattleEngine.enemyTurn(state, Random(1))
        assertEquals(Board.COAL_SCORCH, after.lastEnemy!!.scorchTaken)
        assertEquals(Hazard.HOLLOWED, after.board[12].hazard)
    }

    @Test
    fun directPlacementsStopAtTheLastNonCelestialTile() {
        val board = (1 until clean.size).fold(clean) { b, p -> b.light(p) }
        for (h in Hazard.entries) assertEquals(listOf(0), BattleEngine.pickTargets(board, 4, Random(5), h))
        val move = battle(board).copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Smoulder(2))
        val result = BattleEngine.enemyTurn(move, Random(2))
        assertEquals(listOf(0), result.board.hazardPositions)
        assertEquals(3, result.board[0].hazardTurns)
        assertEquals(Hazard.SMOULDERING, result.board[0].hazard)
    }
}
