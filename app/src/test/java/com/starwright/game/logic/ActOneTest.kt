package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Phase 3: the multi-chapter campaign, Act I enemy moves and traits, ailments, new items and chapter 2. */
class ActOneTest {

    private val wisp = Campaign.chapter1.battles.first()
    private val ch2 = Chapters.saltmarsh
    private val words = WordList(setOf("star", "rats", "lantern", "moon", "bell", "tars"))

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun battle(enemy: EnemyDef = wisp, board: Board = boardOf("STAR")) =
        BattleEngine.start(enemy, Random(1), Inventory.STARTING).copy(board = board, wordsCast = 1)

    private fun spell(state: BattleState, text: String) = text.indices.fold(state) { s, p -> BattleEngine.toggleTile(s, p) }

    /** The enemy's turn with a forced move. */
    private fun enemyDoes(state: BattleState, move: EnemyMove, seed: Int = 1) =
        BattleEngine.enemyTurn(state.copy(phase = Phase.ENEMY_TURN, forcedMove = move), Random(seed))

    // ---- Campaign --------------------------------------------------------------------------

    @Test
    fun chapterOneKeepsItsPlaceInTheCampaign() {
        assertEquals(listOf(1, 2), Campaign.chapters.take(2).map { it.number })
        assertEquals(Campaign.chapter1.battles, Campaign.battles.take(6))
        assertEquals(6, Campaign.indexOf(ch2.battles.first()))
        assertEquals(Campaign.battles.size, Campaign.battles.map { it.id }.toSet().size)
    }

    @Test
    fun chaptersOpenInOrderAndElitesAreOptional() {
        val shore = Campaign.chapter1.battles.map { it.id }.toSet()
        assertTrue(Campaign.isOpen(0, emptySet()))
        assertFalse(Campaign.isOpen(1, emptySet()))
        assertFalse(Campaign.isOpen(6, shore - "lampless_king"))
        assertTrue(Campaign.isOpen(6, shore))
        val regulars = setOf("reedling", "bog_lantern", "mire_toad")
        val eliteIndex = Campaign.indexOf(ch2.battles.first { it.role == Role.ELITE })
        val bossIndex = Campaign.indexOf(ch2.battles.last())
        assertFalse(Campaign.isOpen(bossIndex, shore + "reedling" + "bog_lantern"))
        // After the three regulars, the elite and the boss are both open; the boss doesn't need the elite.
        assertTrue(Campaign.isOpen(eliteIndex, shore + regulars))
        assertTrue(Campaign.isOpen(bossIndex, shore + regulars))
        assertTrue(Campaign.isRelit(ch2, shore + regulars + "marsh_mother"))
        assertEquals(ch2, Campaign.latestOpen(shore))
        assertEquals(Campaign.chapter1, Campaign.latestOpen(emptySet()))
    }

    @Test
    fun oldSavesMigrateTheirClearedCount() {
        assertEquals(setOf("gloomwisp", "murk_moth"), Campaign.beatenFromCount(2))
        assertEquals(emptySet<String>(), Campaign.beatenFromCount(0))
    }

    @Test
    fun chapterTwoIsAFullChapter() {
        assertEquals(WordTheme.GROWING_THINGS, ch2.theme)
        assertEquals(listOf(Role.REGULAR, Role.REGULAR, Role.REGULAR, Role.ELITE, Role.BOSS), ch2.battles.map { it.role })
        ch2.battles.forEach { e ->
            assertTrue("${e.id} story", Story.of(e).intro.size >= 2 && Story.of(e).flee.size == 2)
            assertTrue("${e.id} pattern", e.pattern.isNotEmpty())
        }
        assertEquals(Charm.TWIN_BELL, Charms.firstClearReward["marsh_mother"])
    }

    // ---- Moves ---------------------------------------------------------------------------

    @Test
    fun windUpDoublesTheNextAttack() {
        val wound = enemyDoes(battle(), EnemyMove.WindUp)
        assertTrue(wound.windUp)
        assertEquals(wound.heroMaxHp, wound.heroHp)
        val hit = enemyDoes(wound.copy(ward = 0), EnemyMove.Strike(5, 5))
        assertEquals(10, hit.lastEnemy!!.hits.single())
        assertFalse(hit.windUp)
    }

    @Test
    fun scorchBurnsHalvesAndCantFinishWren() {
        val scorched = enemyDoes(battle(), EnemyMove.Scorch(6))
        assertEquals(44, scorched.heroHp) // ticks at the start of Wren's turn
        assertEquals(3, scorched.scorch)
        val next = enemyDoes(scorched, EnemyMove.Brace(1))
        assertEquals(41, next.heroHp)
        assertEquals(1, next.scorch)
        // Ward soaks it, and it never takes the last HP.
        assertEquals(50, enemyDoes(battle().copy(ward = 10), EnemyMove.Scorch(6)).heroHp)
        val low = enemyDoes(battle().copy(heroHp = 3), EnemyMove.Scorch(8))
        assertEquals(1, low.heroHp)
        assertEquals(Phase.PLAYER_TURN, low.phase)
    }

    @Test
    fun dazeWeakensOneWord() {
        val dazed = enemyDoes(battle(), EnemyMove.Daze(3))
        assertTrue(dazed.dazed)
        val preview = BattleEngine.preview(spell(dazed, "STAR"), words)
        assertEquals(Damage.DAZED to -Enemies.DAZE_PCT, preview.parts.boosts.single())
        assertEquals(3, preview.damage) // 5 × 0.6
        assertFalse(BattleEngine.cast(spell(dazed, "STAR"), words, Random(1)).dazed)
    }

    @Test
    fun claritySaltCuresAndShields() {
        val ailing = battle().copy(scorch = 6, dazed = true, inventory = Inventory.STARTING.add(Item.CLARITY_SALT))
        assertNull(BattleEngine.whyNot(ailing, Item.CLARITY_SALT))
        val cured = BattleEngine.useItem(ailing, Item.CLARITY_SALT)
        assertEquals(0, cured.scorch)
        assertFalse(cured.dazed)
        assertTrue(cured.salted)
        val blocked = enemyDoes(cured, EnemyMove.Scorch(6))
        assertEquals(0, blocked.scorch)
        assertFalse(blocked.salted)
        // Nothing to cure and nothing coming: it isn't wasted.
        assertNotNull(BattleEngine.whyNot(battle().copy(inventory = Inventory.STARTING.add(Item.CLARITY_SALT)), Item.CLARITY_SALT))
    }

    @Test
    fun mendHardenAndPilfer() {
        val hurt = battle().copy(enemyHp = 10)
        assertEquals(18, enemyDoes(hurt, EnemyMove.Mend(8)).enemyHp)

        val hard = enemyDoes(battle(), EnemyMove.Harden(2))
        assertEquals(Enemies.HARDEN_HIDE, hard.thickHide)
        assertTrue(BattleEngine.preview(spell(hard, "STAR"), words).parts.halved)
        val afterOne = BattleEngine.cast(spell(hard, "STAR"), words, Random(1))
        assertEquals(1, afterOne.hardened)

        val rich = battle().copy(inventory = Inventory(mapOf(Item.DEWDROP to 1, Item.EMBER_VIAL to 3)))
        val robbed = enemyDoes(rich, EnemyMove.Pilfer())
        assertEquals(listOf(Item.EMBER_VIAL), robbed.stolen)
        assertEquals(2, robbed.inventory[Item.EMBER_VIAL])
        // A win gives it back.
        val won = BattleEngine.cast(spell(robbed.copy(enemyHp = 1), "STAR"), words, Random(1))
        assertTrue(won.inventory[Item.EMBER_VIAL] >= 3)
        assertEquals("finds nothing to pilfer", enemyDoes(battle().copy(inventory = Inventory()), EnemyMove.Pilfer()).message.substringAfter("Gloomwisp ").removeSuffix("."))
    }

    @Test
    fun noHitTakesMoreThanTheCap() {
        val huge = enemyDoes(battle(), EnemyMove.Strike(60, 60))
        assertEquals(50 * Enemies.HIT_CAP_PCT / 100, huge.lastEnemy!!.hits.single())
    }

    // ---- Traits --------------------------------------------------------------------------

    @Test
    fun thickHideHalvesShortWords() {
        val snapjaw = ch2.battles.first { it.id == "old_snapjaw" }
        val s = battle(snapjaw, boardOf("STARE"))
        assertEquals(4, s.thickHide)
        val three = BattleEngine.preview(s.copy(selection = listOf(0, 1, 2)).let { it }, WordList(setOf("sta", "star")))
        assertFalse(three.valid && !three.parts.halved)
        val four = BattleEngine.preview(spell(s, "STAR"), words)
        assertFalse(four.parts.halved)
        val rats = BattleEngine.preview(spell(battle(snapjaw, boardOf("RAT")), "RAT"), WordList(setOf("rat")))
        assertTrue(rats.parts.halved)
        assertEquals(2, rats.damage) // 3 → 2
    }

    @Test
    fun regrowthHealsAfterEachTurn() {
        val mother = ch2.battles.last()
        val s = battle(mother).copy(enemyHp = 50)
        assertEquals(50 + mother.traits.regrowth, enemyDoes(s, EnemyMove.Brace(1)).enemyHp)
        assertEquals(mother.maxHp, enemyDoes(s.copy(enemyHp = mother.maxHp - 1), EnemyMove.Brace(1)).enemyHp)
    }

    @Test
    fun steadfastAndTideProofResistTheTide() {
        val tide = boardOf("STAR").withStar(0, StarKind.TIDE)
        val steady = wisp.copy(traits = Traits(steadfast = true))
        val cast = BattleEngine.cast(spell(battle(steady, tide), "STAR"), words, Random(1))
        assertEquals(0, cast.moveIndex)
        assertTrue(cast.weakened)
        val hit = BattleEngine.enemyTurn(cast.copy(forcedMove = EnemyMove.Strike(8, 8)), Random(1))
        assertEquals(4, hit.lastEnemy!!.hits.single())

        val proof = wisp.copy(traits = Traits(tidalProof = true))
        val washed = BattleEngine.cast(spell(battle(proof, tide), "STAR"), words, Random(1))
        assertEquals(0, washed.moveIndex)
        assertFalse(washed.weakened)
    }

    @Test
    fun enrageAndEcho() {
        val angry = wisp.copy(traits = Traits(enrageTurn = 3))
        assertEquals(6, enemyDoes(battle(angry).copy(turn = 2), EnemyMove.Strike(6, 6)).lastEnemy!!.hits.single())
        assertEquals(9, enemyDoes(battle(angry).copy(turn = 3), EnemyMove.Strike(6, 6)).lastEnemy!!.hits.single())

        val echoing = wisp.copy(traits = Traits(echoPct = 40))
        val cast = BattleEngine.cast(spell(battle(echoing).copy(enemyHp = 30), "STAR"), words, Random(1))
        assertEquals(2, cast.echo) // 40% of 5
        val hit = BattleEngine.enemyTurn(cast.copy(forcedMove = EnemyMove.Strike(4, 4)), Random(1))
        assertEquals(6, hit.lastEnemy!!.hits.single())
        assertEquals(0, hit.echo)
    }

    // ---- Items and rewards ---------------------------------------------------------------

    @Test
    fun starseedLightsThePickedTile() {
        val s = battle().copy(inventory = Inventory.STARTING.add(Item.STARSEED))
        assertTrue(BattleEngine.needsPick(s, Item.STARSEED))
        assertEquals(1, BattleEngine.pickLimit(Item.STARSEED))
        assertFalse(BattleEngine.canPick(s.copy(board = s.board.withStar(3, StarKind.LIT)), Item.STARSEED, 3))
        val lit = BattleEngine.useItem(s, Item.STARSEED, listOf(7))
        assertEquals(StarKind.LIT, lit.board[7].star)
        assertEquals(setOf(lit.board[7].id), lit.freshlyLit)
    }

    @Test
    fun aBeatenEliteLeavesAMoonlitTile() {
        val snapjaw = ch2.battles.first { it.id == "old_snapjaw" }
        val won = BattleEngine.cast(spell(battle(snapjaw).copy(enemyHp = 1), "STAR"), words, Random(2))
        assertEquals(Phase.VICTORY, won.phase)
        assertEquals(1, won.board.tiles.count { it.star == StarKind.MOON })
    }

    @Test
    fun twinBellRingsForDoubleLetters() {
        assertTrue(Charms.hasDoubleLetter("BELL"))
        assertFalse(Charms.hasDoubleLetter("STAR"))
        val s = BattleEngine.start(wisp, Random(1), charms = listOf(Charm.TWIN_BELL)).copy(board = boardOf("BELL"), wordsCast = 1)
        assertEquals(listOf(Charm.TWIN_BELL.label to Charms.TWIN_BELL_PCT), BattleEngine.preview(spell(s, "BELL"), words).parts.boosts)
    }

    @Test
    fun newBattleFieldsSave() {
        val s = battle().copy(scorch = 3, dazed = true, windUp = true, hardened = 2, echo = 4, weakened = true, stolen = listOf(Item.DEWDROP), salted = true)
        val back = BattleSave.decode(BattleSave.encode(s)) { Campaign.byId(it) }!!
        assertEquals(listOf(3, 2, 4), listOf(back.scorch, back.hardened, back.echo))
        assertTrue(back.dazed && back.windUp && back.weakened && back.salted)
        assertEquals(listOf(Item.DEWDROP), back.stolen)
    }
}
