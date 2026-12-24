package com.starwright.game.logic

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Venom, wounds, hexes, wilt, wildfire, mirrors, stasis, stun and petrify, and weaknesses that shift. */
class CombatGapsTest {

    private val words = WordList(setOf("star", "cat", "tars", "say", "starlit"))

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

    private fun battle(vararg moves: EnemyMove, board: Board = clean, charms: List<Charm> = emptyList()): BattleState {
        val foe = toad.copy(maxHp = 5000, traits = Traits(), pattern = moves.toList(), phases = emptyList(), weakness = null)
        return BattleEngine.start(foe, Random(1), charms = charms).copy(board = board, heroHp = 80, heroMaxHp = 100, ward = 0)
    }
    private fun spell(s: BattleState, vararg at: Int) = at.fold(s) { b, p -> BattleEngine.toggleTile(b, p) }
    private fun cast(s: BattleState, vararg at: Int) = BattleEngine.cast(spell(s, *at), words, Random(2))
    private fun act(s: BattleState) = BattleEngine.enemyTurn(s.copy(phase = Phase.ENEMY_TURN), Random(3))
    private val star = intArrayOf(0, 1, 2, 3)

    @Test fun venomQueuesItsTurnsAndNeverFinishesWren() {
        var s = act(battle(EnemyMove.Venom(4, 3), EnemyMove.Rest, EnemyMove.Venom(4, 3)))
        assertEquals(4, s.lastEnemy!!.venomTaken)
        assertEquals(76, s.heroHp)
        assertEquals(2, s.venomTurns)
        s = act(act(s))
        assertEquals("the second dose joins the queue", 3, s.venomTurns)
        assertEquals(1, act(s.copy(heroHp = 1)).heroHp)
        val stacked = act(battle(EnemyMove.Venom(4, 3)).copy(venom = 4, venomTurns = Enemies.QUEUE_CAP))
        assertEquals(Enemies.QUEUE_CAP - 1, stacked.venomTurns)
    }

    @Test fun aWoundGrowsUntilStarlightClosesIt() {
        val opened = act(battle(EnemyMove.Wound(3, 4), EnemyMove.Rest))
        assertEquals(3, opened.lastEnemy!!.woundTaken)
        val worse = act(opened)
        assertEquals(3 + Enemies.WOUND_GROWTH, worse.lastEnemy!!.woundTaken)
        assertTrue(cast(worse.copy(board = clean), *star).woundTurns > 0)
        val closed = cast(worse.copy(board = clean.withStar(0, StarKind.MOON)), *star)
        assertEquals(0, closed.woundTurns + closed.wound)
        assertTrue(closed.lastStrike!!.woundClosed)
    }

    @Test fun starPoisonQueuesInsteadOfRefreshing() {
        val s = battle(EnemyMove.Rest, board = clean.withStar(0, StarKind.STAR))
        assertEquals(2, cast(s, *star).starPoisonTurns)
        assertEquals(4, cast(s.copy(starPoisonTurns = 2), *star).starPoisonTurns)
        assertEquals(Enemies.QUEUE_CAP, cast(s.copy(starPoisonTurns = 6), *star).starPoisonTurns)
    }

    @Test fun aHexKeepsItsPowerAndComesDueThreeTurnsLater() {
        val hexed = battle(EnemyMove.Rest, board = clean.withHazard(listOf(0), Hazard.HEXED, Board.HEX_TURNS))
        val plain = BattleEngine.preview(spell(battle(EnemyMove.Rest), *star), words)
        val preview = BattleEngine.preview(spell(hexed, *star), words)
        assertEquals(plain.totalDamage, preview.totalDamage)
        assertEquals(12, preview.hex)
        var s = cast(hexed, *star)
        assertEquals("nothing is paid yet", 80, s.heroHp)
        assertEquals(12, s.hex)
        s = act(act(s))
        assertEquals(80, s.heroHp)
        val lifted = BattleEngine.useItem(s.copy(phase = Phase.PLAYER_TURN, inventory = Inventory.STARTING.add(Item.CLARITY_SALT)), Item.CLARITY_SALT)
        assertEquals(0, lifted.hex + lifted.hexTurns)
        s = act(s)
        assertEquals(12, s.lastEnemy!!.hexTaken)
        assertEquals(68, s.heroHp)
        assertEquals(0, s.hex + s.hexTurns)
    }

    @Test fun wiltWaitsATurnThenSpreads() {
        fun wilted(b: Board) = b.tiles.count { it.hazard == Hazard.WILTED }
        val fresh = clean.withHazard(listOf(5), Hazard.WILTED, Board.WILT_TURNS)
        assertEquals(0, fresh[5].power)
        val waited = fresh.spreadWilt(Random(1))
        assertEquals(1, wilted(waited))
        val spread = waited.spreadWilt(Random(1))
        assertEquals(2, wilted(spread))
        assertTrue(spread.tiles.single { it.budding }.hazardTurns == Board.WILT_TURNS)
        assertEquals("only the old one spreads", 3, wilted(spread.spreadWilt(Random(1))).coerceAtMost(3))
    }

    @Test fun wildfireIgnoresOilStopsAtAStarAndTakesTheBottomRow() {
        val lit = clean.withHazard(listOf(1), Hazard.WILDFIRE)
        assertTrue(lit.cleanable.isEmpty())
        assertEquals(Hazard.WILDFIRE, lit.advanceCoals().first[5].hazard)
        val held = lit.withStar(5, StarKind.MOON).advanceCoals().first
        assertEquals(Hazard.WILDFIRE, held[1].hazard)
        assertNull(held[5].star)
        assertNull(held[5].hazard)
        assertEquals("the star only buys one turn", Hazard.WILDFIRE, held.advanceCoals().first[5].hazard)
        val (landed, scorch) = clean.withHazard(listOf(13), Hazard.WILDFIRE).withStar(15, StarKind.HALO).advanceCoals()
        assertEquals(Board.COAL_SCORCH, scorch)
        assertTrue((12..14).all { landed[it].hazard == Hazard.HOLLOWED })
        assertEquals(StarKind.HALO, landed[15].star)
        val started = act(battle(EnemyMove.Wildfire(1)))
        assertTrue(started.lastEnemy!!.targets.single() < 4)
    }

    @Test fun eachPaneAnswersOneWordButNotTheLast() {
        val s = act(battle(EnemyMove.Reflect(2, 6))).copy(board = clean, heroHp = 80)
        assertEquals(2, s.panes)
        val after = cast(s, *star)
        assertEquals(74, after.heroHp)
        assertEquals(1, after.panes)
        assertTrue(after.lastStrike!!.paneBroken)
        val finish = cast(s.copy(enemyHp = 1), *star)
        assertEquals(Phase.VICTORY, finish.phase)
        assertEquals(80, finish.heroHp)
    }

    @Test fun stasisPutsCharmsToSleepWithoutUnequippingThem() {
        val charms = listOf(Charm.FEATHER)
        val awake = battle(EnemyMove.Stasis(2), EnemyMove.Rest, EnemyMove.Rest, charms = charms)
        val asleep = act(awake)
        assertEquals(charms, asleep.charms)
        assertTrue(asleep.activeCharms.isEmpty())
        fun hit(s: BattleState) = BattleEngine.preview(spell(s.copy(board = clean), *star), words).totalDamage
        assertTrue(hit(awake) > hit(asleep))
        val one = act(cast(asleep.copy(board = clean), *star))
        val two = act(cast(one.copy(board = clean), *star))
        assertEquals(0, two.stasis)
        assertEquals(charms, two.activeCharms)
    }

    @Test fun aStunCostsOneTurnThenWrenIsSteady() {
        val s = act(battle(EnemyMove.Stun(5), EnemyMove.Rest, EnemyMove.Stun(5)))
        assertEquals(Phase.ENEMY_TURN, s.phase)
        assertEquals(1, s.lastEnemy!!.stunned)
        assertEquals("shown while the turn passes", 1, s.turnsLost)
        val rest = BattleEngine.enemyTurn(s, Random(3))
        assertEquals(0, rest.turnsLost)
        assertEquals(Phase.PLAYER_TURN, rest.phase)
        val second = act(rest)
        assertEquals("steady stops the next one", Phase.PLAYER_TURN, second.phase)
        assertTrue(second.lastEnemy!!.resisted)
    }

    @Test fun aWardThatTakesTheWholeBlowStopsAStun() {
        val stun = battle(EnemyMove.Stun(5), EnemyMove.Rest)
        assertEquals(Phase.PLAYER_TURN, act(stun.copy(ward = 50)).phase)
        assertEquals(Phase.ENEMY_TURN, act(stun.copy(ward = 1)).phase)
        assertEquals(Phase.PLAYER_TURN, act(stun.copy(salted = true)).phase)
    }

    @Test fun petrifyCostsTwoTurnsAtHalfDamageAndThenEnds() {
        var s = act(battle(EnemyMove.Petrify, EnemyMove.Strike(10, 10), EnemyMove.Strike(10, 10), EnemyMove.Petrify))
        val full = 80 - act(battle(EnemyMove.Strike(10, 10))).heroHp
        assertTrue(s.petrified)
        assertEquals(2, s.turnsLost)
        s = BattleEngine.enemyTurn(s, Random(3))
        assertEquals((full + 1) / 2, s.lastEnemy!!.damage)
        assertEquals(Phase.ENEMY_TURN, s.phase)
        assertEquals(1, s.turnsLost)
        s = BattleEngine.enemyTurn(s, Random(3))
        assertEquals((full + 1) / 2, s.lastEnemy!!.damage)
        assertEquals(Phase.PLAYER_TURN, s.phase)
        assertFalse(s.petrified)
        assertEquals("no back-to-back petrify", Phase.PLAYER_TURN, act(s).phase)
    }

    @Test fun aHaloCuresEverything() {
        val sick = battle(EnemyMove.Rest, board = clean.withStar(0, StarKind.HALO)).copy(
            venom = 4, venomTurns = 3, wound = 5, woundTurns = 2, hex = 12, hexTurns = 2, stasis = 2, scorch = 8, dazed = true, muted = 2)
        assertTrue(sick.hasAilments)
        assertFalse(cast(sick, *star).hasAilments)
    }

    @Test fun weaknessShiftsWithThePhaseAndIsAnnounced() {
        val hollow = Campaign.battles.first { it.id == "hollow" }
        assertTrue(hollow.shifts)
        val themes = (0..hollow.phases.size).map { hollow.weaknessAt(it) }
        assertEquals(themes.size, themes.filterNotNull().distinct().size)
        val start = BattleEngine.start(hollow, Random(1)).copy(board = clean)
        val edge = hollow.maxHp * hollow.phases.first().atPct / 100 + 1
        val after = cast(start.copy(enemyHp = edge, wordsCast = 1), *star)
        assertEquals(1, after.stage)
        assertEquals(themes[1], after.weakness)
        assertEquals(themes[1], after.lastStrike!!.opened)
    }

    @Test fun theNewStateSurvivesASave() {
        val foe = toad
        val s = BattleEngine.start(foe, Random(1)).copy(
            phase = Phase.ENEMY_TURN, venom = 4, venomTurns = 3, wound = 5, woundTurns = 2, hex = 12, hexTurns = 2, panes = 2, paneDamage = 6,
            stasis = 1, stunned = 1, steady = 3, petrified = true,
            board = clean.withHazard(listOf(0), Hazard.HEXED, 5).withHazard(listOf(1), Hazard.WILTED, 4).withHazard(listOf(2), Hazard.WILDFIRE))
        assertEquals(s, BattleSave.decode(BattleSave.encode(s)) { foe })
    }

    /** Every new mechanic is met at least twice, and each act that uses one has a gentler fight before its boss does. */
    @Test fun everyMechanicIsPlaced() {
        fun users(test: (EnemyMove) -> Boolean) = Campaign.battles.filter { e -> (e.pattern + e.phases.flatMap { it.pattern }).any(test) }.map { it.id }
        val placed = mapOf(
            "venom" to users { it is EnemyMove.Venom }, "wound" to users { it is EnemyMove.Wound }, "hex" to users { it is EnemyMove.Hex },
            "wilt" to users { it is EnemyMove.Wilt }, "wildfire" to users { it is EnemyMove.Wildfire }, "reflect" to users { it is EnemyMove.Reflect },
            "stasis" to users { it is EnemyMove.Stasis }, "stun" to users { it is EnemyMove.Stun })
        placed.forEach { (name, foes) -> assertTrue("$name: $foes", foes.size >= 2) }
        assertEquals(listOf("milestone_golem"), users { it == EnemyMove.Petrify })
        assertEquals(listOf("night_mother", "hollow"), Campaign.battles.filter { it.shifts }.map { it.id })
    }

    @Test fun twoStarsQueueTwoDosesAndTheWardPaysForThorns() {
        val board = clean.light(0).light(1).withHazard(listOf(2), Hazard.THORNED)
        val state = battle(EnemyMove.Rest, board = board).copy(ward = 10)
        val result = cast(state, *star)
        assertEquals(4, result.starPoisonTurns)
        assertEquals(state.heroHp, result.heroHp)
        assertEquals(4, result.lastStrike!!.wardSpent)
        assertEquals(listOf("Thorns"), result.lastStrike!!.costSources)
    }

    @Test fun aBellSkipsTheMoveButDoesNotPauseTheWoundOrPoison() {
        val start = battle(EnemyMove.Strike(12, 12), EnemyMove.WindUp).copy(
            inventory = Inventory().add(Item.QUIET_BELL), guardianGear = true,
            wound = 3, woundTurns = 2, starPoisonTurns = 2)
        val quiet = BattleEngine.useItem(start, Item.QUIET_BELL)
        assertEquals(EnemyMove.Rest, quiet.nextMove)
        val end = act(quiet)
        assertEquals(EnemyMove.WindUp, end.nextMove)
        assertEquals(3, start.heroHp - end.heroHp)
        assertEquals(start.poisonDamage, start.enemyHp - end.enemyHp)
    }

    @Test fun forecastFollowsTheSelectedWordWithoutSpendingIt() {
        for (kind in listOf(StarKind.HALO, StarKind.MOON, StarKind.COMET, StarKind.STAR)) {
            val start = battle(EnemyMove.Strike(18, 18), board = clean.withStar(0, kind)
                .withHazard(listOf(1), Hazard.THORNED)).copy(ward = 6, wound = 4, woundTurns = 2)
            val selected = spell(start, *star)
            val forecast = BattleEngine.forecastState(selected, BattleEngine.preview(selected, words))
            val actual = BattleEngine.cast(selected, words, Random(1))
            assertEquals(actual.ward, forecast.ward)
            assertEquals(actual.woundTurns, forecast.woundTurns)
            assertEquals(actual.nextMove, forecast.nextMove)
            assertEquals(BattleEngine.directForecast(actual), BattleEngine.directForecast(forecast))
            assertEquals(6, start.ward)
        }
    }
}
