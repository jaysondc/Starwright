package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Celestial tiles, charms, word types, stats, achievements and story. */
class ExtrasTest {

    private val words = WordList.parse(sequenceOf("run:nv", "runs:nv", "storm:nv", "happy:a", "star:n", "quiz:nv", "stars:n", "tars", "lantern:n"))
    private val wisp = Campaign.chapter1.battles.first()

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun battle(board: Board, charms: List<Charm> = emptyList()) =
        BattleEngine.start(wisp, Random(1), Inventory.STARTING, null, charms).copy(board = board, wordsCast = 1)

    private fun spell(state: BattleState, positions: IntRange) = positions.fold(state) { s, p -> BattleEngine.toggleTile(s, p) }

    // ---- Word types ----------------------------------------------------------------------

    @Test
    fun wordListReadsPartsOfSpeech() {
        assertTrue(words.info("RUN").verb)
        assertTrue(words.info("run").noun)
        assertTrue(words.info("happy").adjective)
        assertFalse(words.info("tars").verb)
        assertTrue(words.info("tars").valid)
        assertFalse(words.info("nope").valid)
    }

    // ---- Charms --------------------------------------------------------------------------

    @Test
    fun quillBoostsVerbsAndLensBoostsNouns() {
        // RUNS: R1 U1 N1 S1 = 4 × 1.25 = 5
        val plain = BattleEngine.preview(spell(battle(boardOf("RUNS")), 0..3), words)
        assertEquals(5, plain.damage)
        val quill = BattleEngine.preview(spell(battle(boardOf("RUNS"), listOf(Charm.QUILL)), 0..3), words)
        assertEquals(7, quill.damage) // 5 × 1.3 = 6.5 → 7
        val lens = BattleEngine.preview(spell(battle(boardOf("RUNS"), listOf(Charm.LENS)), 0..3), words)
        assertEquals(6 + Charms.LENS_FLAT, lens.damage)
    }

    @Test
    fun featherDoublesOnlyTheFirstWord() {
        val first = battle(boardOf("STAR"), listOf(Charm.FEATHER)).copy(wordsCast = 0)
        assertEquals(10, BattleEngine.preview(spell(first, 0..3), words).damage)
        val later = first.copy(wordsCast = 1)
        assertEquals(5, BattleEngine.preview(spell(later, 0..3), words).damage)
    }

    @Test
    fun prismHealsOnAdjectives() {
        val s = spell(battle(boardOf("HAPPY"), listOf(Charm.PRISM)).copy(heroHp = 20), 0..4)
        val after = BattleEngine.cast(s, words, Random(1))
        assertEquals(20 + Charms.PRISM_HEAL, after.heroHp)
    }

    @Test
    fun thimbleSoftensEveryHit() {
        val s = battle(boardOf("STAR"), listOf(Charm.THIMBLE)).copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Flurry(3, 2, 2))
        val after = BattleEngine.enemyTurn(s, Random(1))
        assertEquals(BattleEngine.HERO_MAX_HP - 3, after.heroHp) // three hits of 2, each reduced to 1
    }

    @Test
    fun loadoutHasThreeSlotsAndSaves() {
        var l = Loadout()
        Charm.entries.forEach { l = l.give(it) }
        Charm.entries.forEach { l = l.toggle(it) }
        assertEquals(Loadout.SLOTS, l.equipped.size)
        assertEquals(l, Loadout.decode(l.encode()))
        assertEquals(Loadout(), Loadout.decode(null))
    }

    // ---- Celestial tiles ----------------------------------------------------------------------

    @Test
    fun starKindsAreForgedByLength() {
        assertEquals(listOf(StarKind.STAR), Stars.forgedBy(6))
        assertEquals(listOf(StarKind.NEBULA), Stars.forgedBy(7))
        assertEquals(listOf(StarKind.MOON), Stars.forgedBy(8))
        assertEquals(listOf(StarKind.COMET), Stars.forgedBy(9))
        assertEquals(listOf(StarKind.FLARE), Stars.forgedBy(10))
        assertEquals(6, Stars.effectiveLength("STARK".mapIndexed { i, c -> Tile(i.toLong(), c) }))
    }

    @Test
    fun haloProtectsAndCometFreezesAndMeteorRestores() {
        val board = boardOf("STAR").withStar(0, StarKind.HALO).withStar(1, StarKind.COMET).withStar(2, StarKind.METEOR)
        val s = spell(battle(board).copy(heroHp = 10), 0..3)
        val p = BattleEngine.preview(s, words)
        assertTrue(p.echoes.isEmpty())
        val after = BattleEngine.cast(s, words, Random(1))
        assertTrue(after.haloProtection)
        assertEquals(s.heroMaxHp, after.heroHp)
        assertEquals(s.inventory[Item.DEWDROP] + 1, after.inventory[Item.DEWDROP])
        assertTrue(after.frozen)
        assertEquals(p.damage + p.echoes.sum(), wisp.maxHp - after.enemyHp)

        // The ward soaks up the next hit.
        val hit = BattleEngine.enemyTurn(after.copy(forcedMove = EnemyMove.Strike(4, 4)), Random(1))
        assertEquals(BattleEngine.HERO_MAX_HP, hit.heroHp)
        assertFalse(hit.haloProtection)
    }

    @Test
    fun thornedTilesStingButNeverKill() {
        val board = boardOf("STAR").withHazard(listOf(0, 1), Hazard.THORNED)
        val after = BattleEngine.cast(spell(battle(board).copy(heroHp = 3), 0..3), words, Random(1))
        assertEquals(1, after.heroHp)
    }

    @Test
    fun newHazardMovesPlaceTiles() {
        val s = battle(Board.generate(Random(3))).copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Shadow(3, 0))
        val after = BattleEngine.enemyTurn(s, Random(4))
        assertEquals(3, after.board.tiles.count { it.hazard == Hazard.SHADOWED })
        assertEquals(3, after.lastEnemy!!.targets.size)
        // A forced move doesn't advance the pattern.
        assertEquals(s.moveIndex, after.moveIndex)
    }

    @Test
    fun boardSavesStarKinds() {
        val board = Board.generate(Random(5)).withStar(0, StarKind.METEOR).withStar(7, StarKind.HALO)
        val loaded = Board.decode(board.encode())
        assertNotNull(loaded)
        assertEquals(board.tiles.map { it.letter to it.star }, loaded!!.tiles.map { it.letter to it.star })
    }

    // ---- Stats, achievements and story ---------------------------------------------------

    @Test
    fun statsTrackRecordsAndSave() {
        var stats = Stats()
        val s = spell(battle(boardOf("LANTERN")), 0..6)
        val after = BattleEngine.cast(s, words, Random(1))
        stats = stats.afterStrike(after.lastStrike!!)
        assertEquals(1, stats.wordsCast)
        assertEquals("LANTERN", stats.longestWords.first().word)
        assertEquals(1, stats.starsForged)
        assertEquals(stats, Stats.decode(stats.encode()))
    }

    @Test
    fun achievementTiersUnlockFromStats() {
        val stats = Stats(battlesWon = 1, longestWords = listOf(WordRecord("STARLIGHTS", 40)))
        val reached = Achievement.newlyReached(stats, emptyMap())
        assertTrue(Unlock(Achievement.FIRST_LIGHT, 0) in reached)
        // A 10-letter word reaches Bronze (8) and Silver (10) of Long Haul at once, but not Gold (12).
        assertTrue(Unlock(Achievement.LONG_HAUL, 0) in reached)
        assertTrue(Unlock(Achievement.LONG_HAUL, 1) in reached)
        assertFalse(reached.any { it.achievement == Achievement.LONG_HAUL && it.tier == 2 })
        val record = reached.groupBy { it.achievement }.mapValues { (_, u) -> u.maxOf { it.tier } }
        assertTrue(Achievement.newlyReached(stats, record).isEmpty())
        assertEquals(record, Achievement.decode(Achievement.encode(record)))
        assertEquals("Long Haul · Silver", Unlock(Achievement.LONG_HAUL, 1).title)
        assertEquals(Charm.BOOTS, Unlock(Achievement.LONG_HAUL, 0).reward)
        assertEquals(10 to 12, Achievement.LONG_HAUL.progress(stats))
        assertEquals("Forge 1 meteor tile.", Achievement.METEOR_RIDER.describe(0))
        assertEquals("Forge 5 meteor tiles.", Achievement.METEOR_RIDER.describe(1))
        assertEquals("Cast 1,500 words.", Achievement.WORDSMITH.describe(2))
    }

    @Test
    fun milestonesHaveOneTier() {
        assertFalse(Achievement.DAWN_BREAKER.isLadder)
        assertEquals("", Achievement.DAWN_BREAKER.tierLabel(0))
        val won = Stats(defeated = mapOf("lampless_king" to 1))
        assertEquals(listOf(Unlock(Achievement.DAWN_BREAKER, 0)), Achievement.newlyReached(won, emptyMap()).filter { it.achievement == Achievement.DAWN_BREAKER })
    }

    @Test
    fun oldAchievementSavesLoadAsTiers() {
        val old = Achievement.decode("FIRST_LIGHT,WORDSMITH,LEXICON,LONG_HAUL,ENDLESS_NIGHT,SUPERNOVA,COLLECTOR,NOT_A_THING")
        assertEquals(0, old[Achievement.FIRST_LIGHT])
        assertEquals(1, old[Achievement.WORDSMITH])
        assertEquals(1, old[Achievement.LONG_HAUL])
        assertEquals(1, old[Achievement.HEAVY_HITTER])
        assertEquals(0, old[Achievement.COLLECTOR])
        assertEquals(5, old.size)
    }

    @Test
    fun originalShoreEnemiesKeepLegacyRewards() {
        Campaign.required(Campaign.chapter1).forEach { e ->
            val story = Story.of(e)
            assertTrue(story.intro.isNotEmpty() && story.victory.isNotEmpty() && story.defeat.isNotEmpty())
            assertNotNull(Charms.firstClearReward[e.id])
        }
    }
}
