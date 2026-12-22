package com.starwright.game.logic

import com.starwright.game.logic.EnemyMove.Babble
import com.starwright.game.logic.EnemyMove.Barbs
import com.starwright.game.logic.EnemyMove.Mute
import com.starwright.game.logic.EnemyMove.Pilfer
import com.starwright.game.logic.EnemyMove.Strike
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Phase 4: Act II, Midnight. Its chapters, every new move and trait, the special bosses, and the new charms. */
class ActTwoTest {

    private val wisp = Campaign.chapter1.battles.first()
    private val words = WordList(setOf("star", "rats", "tars", "arts", "bell"))
    /** The same words with types: RATS only a noun, STAR a noun and a verb, TARS only a verb, ARTS untyped. */
    private val typed = WordList(
        setOf("star", "rats", "tars", "arts"),
        flags = mapOf("rats" to WordList.NOUN, "star" to (WordList.NOUN or WordList.VERB), "tars" to WordList.VERB),
    )

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun battle(enemy: EnemyDef = wisp, board: Board = boardOf("STAR")) =
        BattleEngine.start(enemy, Random(1), Inventory.STARTING).copy(board = board, wordsCast = 1)

    private fun spell(state: BattleState, text: String) = text.indices.fold(state) { s, p -> BattleEngine.toggleTile(s, p) }

    private fun enemyDoes(state: BattleState, move: EnemyMove, seed: Int = 1) =
        BattleEngine.enemyTurn(state.copy(phase = Phase.ENEMY_TURN, forcedMove = move), Random(seed))

    private fun byId(id: String) = Campaign.byId(id)!!

    // ---- The act -----------------------------------------------------------------------------

    @Test
    fun actTwoIsTenChaptersOfMidnight() {
        assertEquals((11..20).toList(), ActTwo.chapters.map { it.number })
        assertEquals(ActTwo.chapters, Campaign.original.drop(10).take(10))
        assertTrue(ActTwo.chapters.all { it.act == Act.MIDNIGHT && it.theme != null })
        assertEquals(46, ActTwo.chapters.sumOf { it.battles.size })
        assertTrue(ActTwo.rookery.setPiece)
        assertEquals(Role.FINALE, ActTwo.midnightSpire.battles.last().role)
        ActTwo.chapters.forEach { c -> assertNotNull(c.title, Charms.firstClearReward[c.battles.last().id]) }
        // Act II opens once the Dusk Warden falls.
        val actOne = Campaign.chapters.take(10).flatMap { Campaign.required(it) }.map { it.id }.toSet()
        assertFalse(Campaign.isChapterOpen(ActTwo.deepwood, actOne - "dusk_warden"))
        assertTrue(Campaign.isChapterOpen(ActTwo.deepwood, actOne))
    }

    @Test
    fun quietBellsDropFromTheFrostFen() {
        fun dropsIn(n: Int) = Campaign.chapter(n)!!.battles.any { e -> e.drops.weights.any { it.first == Item.QUIET_BELL } }
        assertTrue((1..12).none { dropsIn(it) })
        assertTrue(dropsIn(13))
    }

    // ---- Moves -------------------------------------------------------------------------------

    @Test
    fun muteBlocksItemsButNotSalt() {
        val muted = enemyDoes(battle(), Mute(2))
        assertEquals(2, muted.muted)
        assertTrue(BattleEngine.whyNot(muted.copy(heroHp = 10), Item.DEWDROP)!!.contains("muted"))
        val salty = muted.copy(inventory = Inventory.STARTING.add(Item.CLARITY_SALT))
        assertNull(BattleEngine.whyNot(salty, Item.CLARITY_SALT))
        assertEquals(0, BattleEngine.useItem(salty, Item.CLARITY_SALT).muted)
        // It counts down with Wren's turns.
        assertEquals(1, BattleEngine.cast(spell(muted, "STAR"), words, Random(1)).muted)
        // Salt used beforehand keeps it off.
        val shielded = BattleEngine.useItem(battle().copy(inventory = Inventory(mapOf(Item.CLARITY_SALT to 1))), Item.CLARITY_SALT)
        assertEquals(0, enemyDoes(shielded.copy(salted = true), Mute(2)).muted)
    }

    @Test
    fun blightKeepsPowerAndBranchesWithinOneCountdown() {
        val blighted = battle().copy(board = boardOf("STAR").withHazard(listOf(10), Hazard.BLIGHTED, 3))
        assertTrue(blighted.board[10].power > 0)
        // At the end of Wren's turn one plain neighbor catches it, and the patch fades together.
        val after = BattleEngine.cast(spell(blighted, "STAR"), words, Random(1))
        val patch = after.board.tiles.indices.filter { after.board[it].hazard == Hazard.BLIGHTED }
        assertEquals(2, patch.size)
        assertTrue(patch.all { after.board[it].hazardTurns == 2 })
        assertTrue((patch - 10).single() in after.board.neighbors(10))
        // The Gardener's Gloves stop the spread.
        val gloved = BattleEngine.cast(spell(blighted.copy(charms = listOf(Charm.GLOVES)), "STAR"), words, Random(1))
        assertEquals(1, gloved.board.tiles.count { it.hazard == Hazard.BLIGHTED })
        // Using the blighted tile ends it before it can spread.
        val seed = boardOf("STAR").withHazard(listOf(10), Hazard.BLIGHTED)
        val first = seed.spreadBlight(Random(8)).tickHazards()
        val second = first.spreadBlight(Random(8)).tickHazards()
        assertEquals(2, first.hazardPositions.size)
        assertEquals(4, second.hazardPositions.size)
        assertTrue(second.spreadBlight(Random(8)).tickHazards().hazardPositions.isEmpty())
        val used = battle().copy(board = boardOf("STAR").withHazard(listOf(0), Hazard.BLIGHTED, 3))
        assertEquals(0, BattleEngine.cast(spell(used, "STAR"), words, Random(1)).board.tiles.count { it.hazard == Hazard.BLIGHTED })
    }

    @Test
    fun barbsStingEachWordForTwoTurns() {
        val barbed = enemyDoes(battle(), Barbs(3))
        assertEquals(3, barbed.barbs)
        assertEquals(Enemies.BARBS_TURNS, barbed.barbTurns)
        val first = BattleEngine.cast(spell(barbed.copy(heroHp = 30), "STAR"), words, Random(1))
        assertEquals(27, first.heroHp)
        assertEquals(1, first.barbTurns)
        // Ward soaks them, and they never take the last HP.
        assertEquals(30, BattleEngine.cast(spell(barbed.copy(heroHp = 30, ward = 5), "STAR"), words, Random(1)).heroHp)
        assertEquals(1, BattleEngine.cast(spell(barbed.copy(heroHp = 2), "STAR"), words, Random(1)).heroHp)
        // They wear off.
        val worn = BattleEngine.cast(spell(first.copy(phase = Phase.PLAYER_TURN, board = boardOf("STAR")), "STAR"), words, Random(1))
        assertEquals(0, worn.barbTurns)
        assertEquals(0, worn.barbs)
    }

    @Test
    fun babbleSwapsVowelsAndConsonants() {
        val board = boardOf("STAR")
        assertTrue(board.vowelCount >= board.shape.babbleVowels)
        val (dry, changed) = board.babble(3, Random(2))
        assertEquals(3, changed.size)
        assertEquals(board.vowelCount - 3, dry.vowelCount)
        // With few vowels it hands out vowels instead.
        val sparse = Board.fromLetters("STRNLDGHCMPBTSRNLAEI")!!
        val (wet, _) = sparse.babble(2, Random(2))
        assertEquals(sparse.vowelCount + 2, wet.vowelCount)
        // As a move it targets the tiles it changed.
        val moved = enemyDoes(battle(), Babble(2))
        assertEquals(2, moved.lastEnemy!!.targets.size)
    }

    @Test
    fun starThievesTakeTheBestAndGiveItBack() {
        val starry = battle().copy(board = boardOf("STAR").withStar(5, StarKind.STAR).withStar(6, StarKind.METEOR))
        val robbed = enemyDoes(starry, Pilfer(stars = 1))
        assertEquals(listOf(StarKind.METEOR), robbed.stolenStars)
        assertNull(robbed.board[6].star)
        assertEquals(StarKind.STAR, robbed.board[5].star)
        assertTrue(robbed.inventory == starry.inventory)
        // Beating it forges them back.
        val won = BattleEngine.cast(spell(robbed.copy(enemyHp = 1), "STAR"), words, Random(1))
        assertEquals(Phase.VICTORY, won.phase)
        assertTrue(won.board.tiles.any { it.star == StarKind.METEOR })
        assertTrue(won.stolenStars.isEmpty())
        // With no stars on the board it settles for an item.
        assertTrue(enemyDoes(battle(), Pilfer(stars = 1)).stolen.isNotEmpty())
    }

    // ---- Traits and boss formats ------------------------------------------------------------

    @Test
    fun deafEnemiesHalveWordsOfOneType() {
        val gargoyle = byId("spire_gargoyle")
        assertEquals(WordType.NOUN, gargoyle.traits.deafTo)
        val s = battle(gargoyle, boardOf("RATS"))
        val rats = BattleEngine.preview(spell(s, "RATS"), typed)
        assertTrue(rats.parts.muffled)
        assertEquals(3, rats.damage) // 5, halved
        // A word that's also a verb gets through, and so does one with no type.
        assertFalse(BattleEngine.preview(spell(battle(gargoyle), "STAR"), typed).parts.muffled)
        assertFalse(BattleEngine.preview(spell(battle(gargoyle, boardOf("ARTS")), "ARTS"), typed).parts.muffled)
    }

    @Test
    fun theBellBelowFollowsTheTide() {
        val bell = byId("bell_below")
        val high = battle(bell)
        assertTrue(high.highTide)
        assertEquals(Enemies.HIGH_TIDE_HIDE, high.thickHide)
        assertTrue(BattleEngine.preview(spell(high, "STAR"), words).parts.halved)
        // The tide turns after its move: low tide, no hide, and words hit harder.
        val low = enemyDoes(high, Strike(1, 1))
        assertFalse(low.highTide)
        assertEquals(0, low.thickHide)
        val lowWord = BattleEngine.preview(spell(low, "STAR"), words)
        assertFalse(lowWord.parts.halved)
        assertTrue(Damage.LOW_TIDE to Enemies.LOW_TIDE_PCT in lowWord.parts.boosts)
        assertTrue(enemyDoes(low, Strike(1, 1)).highTide)
        // At high tide a Moon tile pulls the tide out for the word.
        val moon = high.copy(board = boardOf("STAR").withStar(0, StarKind.MOON))
        val ebb = BattleEngine.preview(spell(moon, "STAR"), words)
        assertTrue(ebb.ebb)
        assertFalse(ebb.parts.halved)
        val cast = BattleEngine.cast(spell(moon, "STAR"), words, Random(1))
        assertFalse(cast.highTide)
        assertEquals(moon.moveIndex, cast.moveIndex)
    }

    @Test
    fun theParliamentTakesTheFloorRookByRook() {
        val parliament = ActTwo.rookery.battles.single()
        assertEquals(4, parliament.phases.size)
        val s = battle(parliament)
        assertEquals(WordType.NOUN, s.traits.deafTo)
        // Past the first fifth of its health the second rook steps up, with its own moves and deafness. (STAR deals 5.)
        val second = BattleEngine.cast(spell(s.copy(enemyHp = parliament.maxHp * 4 / 5 + 4), "STAR"), words, Random(1))
        assertEquals(1, second.stage)
        assertTrue(second.lastStrike!!.phaseShift)
        assertEquals(WordType.VERB, second.traits.deafTo)
        assertEquals(0, second.moveIndex)
        assertEquals(parliament.phases[0].pattern.first(), second.nextMove)
        // A big enough word can skip a rook; stages never go back.
        val skipped = BattleEngine.cast(spell(s.copy(enemyHp = parliament.maxHp * 2 / 5 + 3), "STAR"), words, Random(1))
        assertEquals(3, skipped.stage)
        assertEquals(5, skipped.traits.thickHide)
        val healed = enemyDoes(skipped, EnemyMove.Mend(200))
        assertEquals(3, healed.stage)
        // Saved and restored.
        assertEquals(3, BattleSave.decode(BattleSave.encode(skipped)) { Campaign.byId(it) }!!.stage)
    }

    @Test
    fun theNightMotherStopsHearingNamesAtHalf() {
        val mother = byId("night_mother")
        assertEquals(WordType.VERB, mother.traits.deafTo)
        val shifted = BattleEngine.cast(spell(battle(mother).copy(enemyHp = mother.maxHp / 2 + 2), "STAR"), words, Random(1))
        assertTrue(shifted.stage2)
        assertEquals(WordType.NOUN, shifted.traits.deafTo)
    }

    @Test
    fun oldSavesOfASecondPhaseLoadAsStageOne() {
        val warden = Chapters.duskGate.battles.last()
        val text = BattleSave.encode(battle(warden).copy(stage = 1)).lines().filter { !it.startsWith("stage=") }.joinToString("\n")
        assertEquals(1, BattleSave.decode(text) { Campaign.byId(it) }!!.stage)
    }

    // ---- Items and familiars ---------------------------------------------------------------

    @Test
    fun aQuietBellHushesTheNextMove() {
        val bell = Inventory(mapOf(Item.QUIET_BELL to 1))
        val rung = BattleEngine.useItem(battle().copy(inventory = bell), Item.QUIET_BELL)
        assertTrue(rung.hushed)
        assertEquals(EnemyMove.Rest, rung.nextMove)
        assertNotNull(BattleEngine.whyNot(rung.copy(itemUsed = false, inventory = bell), Item.QUIET_BELL))
        val passed = BattleEngine.enemyTurn(rung.copy(phase = Phase.ENEMY_TURN), Random(1))
        assertEquals(rung.heroHp, passed.heroHp)
        assertFalse(passed.hushed)
        assertEquals(rung.moveIndex + 1, passed.moveIndex)
        // A steadfast enemy won't be hushed; its next hit is halved instead.
        val steady = BattleEngine.useItem(battle(byId("hoarfang")).copy(inventory = bell), Item.QUIET_BELL)
        assertFalse(steady.hushed)
        assertTrue(steady.weakened)
    }

    @Test
    fun pipHushesTheEnemyWhenCharged() {
        val ready = battle().copy(charms = listOf(Charm.PIP), familiarCharge = Charms.FAMILIAR_TURNS)
        val after = enemyDoes(ready, Strike(1, 1))
        assertTrue(after.hushed)
        assertEquals(0, after.familiarCharge)
        assertTrue(Charm.PIP.familiar)
        assertEquals(Charm.PIP, Charms.firstClearReward["rook_parliament"])
    }

    // ---- Charms and celestial tiles -------------------------------------------------------------

    @Test
    fun elementCharmsDoNotRedirectForging() {
        val base = battle().copy(board = boardOf("STAR").withStar(0, StarKind.FLARE))
        val geared = base.copy(charms = listOf(Charm.HEARTH_RING, Charm.FROST_PIN, Charm.DEW_LOCKET))
        val plainPreview = BattleEngine.preview(spell(base, "STAR"), words)
        val gearedPreview = BattleEngine.preview(spell(geared, "STAR"), words)
        assertEquals(plainPreview.forges, gearedPreview.forges)
        assertEquals(plainPreview.damage + 2, gearedPreview.damage)
    }

    @Test
    fun lingeringDamageScalesWithMaxHealthAndTicksIndependently() {
        val board = boardOf("STAR").withStar(0, StarKind.STAR).withStar(1, StarKind.FLARE)
        val start = battle(wisp.copy(maxHp = 200), board).copy(enemyHp = 100)
        val cast = BattleEngine.cast(spell(start, "STAR"), words, Random(1))
        assertEquals(4, cast.poisonDamage)
        assertEquals(14, cast.celestialBurn)
        val first = enemyDoes(cast.copy(bleedTurns = 2, bleedPower = 5), EnemyMove.Rest)
        val second = enemyDoes(first, EnemyMove.Rest)
        val third = enemyDoes(second, EnemyMove.Rest)
        assertEquals(cast.enemyHp - 23, first.enemyHp)
        assertEquals(first.enemyHp - 16, second.enemyHp)
        assertEquals(second.enemyHp - 3, third.enemyHp)
        assertEquals(third.enemyHp, enemyDoes(third, EnemyMove.Rest).enemyHp)
    }

    @Test
    fun lingeringDamageHasFloorsAndBossCaps() {
        assertEquals(2, Stars.poisonDamage(20))
        assertEquals(5, Stars.poisonDamage(600))
        assertEquals(12, Stars.flareDamage(100, 80))
        assertEquals(16, Stars.flareDamage(600, 200))
        assertEquals(2, Charms.bleedDamage(100, false))
        assertEquals(4, Charms.bleedDamage(600, false))
        assertEquals(5, Charms.bleedDamage(200, true))
        assertEquals(7, Charms.bleedDamage(600, true))
    }

    @Test
    fun elementStarsBurnShieldAndHeal() {
        val flare = BattleEngine.cast(spell(battle().copy(board = boardOf("STAR").withStar(0, StarKind.FLARE)), "STAR"), words, Random(1))
        assertEquals(4, flare.celestialBurn)
        assertEquals(2, BattleEngine.cast(spell(battle().copy(board = boardOf("STAR").withStar(0, StarKind.MOON)), "STAR"), words, Random(1)).moonTurns)
        val nebula = BattleEngine.cast(spell(battle().copy(heroHp = 20, board = boardOf("STAR").withStar(0, StarKind.NEBULA)), "STAR"), words, Random(1))
        assertEquals(20 + Stars.nebulaHeal(50), nebula.heroHp)
        // They survive the carried board's save.
        val board = boardOf("STAR").withStar(0, StarKind.FLARE).withStar(1, StarKind.COMET).withStar(2, StarKind.NEBULA)
        assertEquals(board.tiles.map { it.star }, Board.decode(board.encode())!!.tiles.map { it.star })
    }

    @Test
    fun theCompassExtendsMoonProtection() {
        val moon = battle().copy(charms = listOf(Charm.COMPASS), board = boardOf("STAR").withStar(0, StarKind.MOON))
        assertEquals(3, BattleEngine.cast(spell(moon, "STAR"), words, Random(1)).moonTurns)
    }

    @Test
    fun lastLightSavesWrenOnce() {
        val brink = battle().copy(heroHp = 3, charms = listOf(Charm.LAST_LIGHT))
        val saved = enemyDoes(brink, Strike(10, 10))
        assertEquals(1, saved.heroHp)
        assertEquals(Phase.PLAYER_TURN, saved.phase)
        assertTrue(saved.lastLightUsed)
        assertEquals(Phase.DEFEAT, enemyDoes(saved, Strike(10, 10)).phase)
    }

    @Test
    fun actTwoUpgradesReplaceTheirBase() {
        val worn = Loadout(setOf(Charm.THIMBLE, Charm.QUILL), listOf(Charm.THIMBLE, Charm.QUILL)).give(Charm.SILVER_THIMBLE).give(Charm.PILGRIM_QUILL)
        assertEquals(listOf(Charm.SILVER_THIMBLE, Charm.PILGRIM_QUILL), worn.equipped)
        assertFalse(Charm.THIMBLE in worn.owned)
        assertEquals(3, enemyDoes(battle().copy(charms = listOf(Charm.SILVER_THIMBLE)), Strike(5, 5)).lastEnemy!!.hits.single())
        val bell = "BELL".mapIndexed { i, c -> Tile(i.toLong(), c) }
        val parts = Damage.parts(bell, 4, WordInfo(true, noun = true, verb = true), listOf(Charm.PILGRIM_QUILL, Charm.NAMERS_LOUPE, Charm.WEDDING_BELLS), false, false, 0)
        assertTrue(Charm.PILGRIM_QUILL.label to Charms.PILGRIM_QUILL_PCT in parts.boosts)
        assertTrue(Charm.WEDDING_BELLS.label to Charms.WEDDING_BELLS_PCT in parts.boosts)
        assertTrue(Charm.NAMERS_LOUPE.label to Charms.LOUPE_FLAT in parts.flats)
    }

    // ---- Call-outs and saves -----------------------------------------------------------------

    @Test
    fun callOutsScaleFromActTwo() {
        assertEquals(100, Callouts.scalePct(1))
        assertEquals(100, Callouts.scalePct(10))
        assertEquals(105, Callouts.scalePct(11))
        assertEquals(150, Callouts.scalePct(20))
        assertEquals(5, Callouts.tier(60))
        assertTrue(Callouts.tier(60, Callouts.scalePct(20)) < 5)
        assertEquals(5, Callouts.tier(95, Callouts.scalePct(20)))
    }

    @Test
    fun actTwoBattleStateIsSaved() {
        val board = boardOf("STAR").withHazard(listOf(2, 7), Hazard.RIMED, 3).withHazard(listOf(9), Hazard.BLIGHTED, 2).withStar(12, StarKind.FLARE)
        val s = battle(byId("bell_below"), board).copy(
            muted = 2, barbs = 3, barbTurns = 1, hushed = true, highTide = false, lastLightUsed = true, stolenStars = listOf(StarKind.METEOR),
        )
        val back = BattleSave.decode(BattleSave.encode(s)) { Campaign.byId(it) }!!
        assertEquals(Hazard.RIMED, back.board[7].hazard)
        assertEquals(Hazard.BLIGHTED, back.board[9].hazard)
        assertEquals(StarKind.FLARE, back.board[12].star)
        assertEquals(2, back.muted)
        assertEquals(3, back.barbs)
        assertEquals(1, back.barbTurns)
        assertTrue(back.hushed)
        assertFalse(back.highTide)
        assertTrue(back.lastLightUsed)
        assertEquals(listOf(StarKind.METEOR), back.stolenStars)
    }
}
