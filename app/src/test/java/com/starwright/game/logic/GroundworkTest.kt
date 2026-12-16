package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Phase 1 of the expansion: fading hazards, the item rework, drops by role, levels, Guard and playable boards. */
class GroundworkTest {

    private val wisp = Campaign.chapter1.battles.first()
    private val king = Campaign.chapter1.battles.last()

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    // ---- Hazards fade --------------------------------------------------------------------

    @Test
    fun everyHazardFadesAfterItsCountdown() {
        var board = boardOf("STAR")
            .withHazard(listOf(0), Hazard.HOLLOWED)
            .withHazard(listOf(1), Hazard.THORNED)
            .withHazard(listOf(2), Hazard.ROOTED, hazardTurns = 2)
        assertEquals(Board.HAZARD_TURNS, board[0].hazardTurns)
        assertEquals(Board.HAZARD_TURNS, board[1].hazardTurns)
        assertEquals(2, board[2].hazardTurns)
        board = board.tickHazards()
        assertEquals(listOf(2, 2, 1), (0..2).map { board[it].hazardTurns })
        board = board.tickHazards()
        assertNull(board[2].hazard)
        assertEquals(Hazard.HOLLOWED, board[0].hazard)
        board = board.tickHazards()
        assertTrue((0..2).all { board[it].hazard == null && board[it].hazardTurns == 0 })
    }

    @Test
    fun enemyHazardsLastThreeOfYourTurnsAndRootsTheirOwn() {
        val moth = Campaign.chapter1.battles[1] // Strike · Hollow 2 · Strike
        val hollowed = BattleEngine.enemyTurn(BattleEngine.start(moth, Random(1)).copy(phase = Phase.ENEMY_TURN, moveIndex = 1), Random(2))
        val placed = hollowed.board.hazardPositions
        assertEquals(2, placed.size)
        assertTrue(placed.all { hollowed.board[it].hazardTurns == Board.HAZARD_TURNS })

        val owl = Campaign.chapter1.battles[3] // Root 2 for 2 turns first
        val rooted = BattleEngine.enemyTurn(BattleEngine.start(owl, Random(1)).copy(phase = Phase.ENEMY_TURN), Random(2))
        assertTrue(rooted.board.hazardPositions.all { rooted.board[it].hazard == Hazard.ROOTED && rooted.board[it].hazardTurns == 2 })
    }

    @Test
    fun savedCountdownsSurviveAndOldSavesGetAFreshOne() {
        val board = boardOf("STAR").withHazard(listOf(4), Hazard.DRIFTING, hazardTurns = 2)
        assertEquals(2, BattleSave.decodeBoard(BattleSave.encodeBoard(board))!![4].hazardTurns)
        // Before hazards faded, only roots stored a countdown; others saved "0".
        val old = BattleSave.encodeBoard(board).let { it.substring(0, 4 * 4 + 3) + "0" + it.substring(4 * 4 + 4) }
        assertEquals(Board.HAZARD_TURNS, BattleSave.decodeBoard(old)!![4].hazardTurns)
    }

    // ---- Items ---------------------------------------------------------------------------

    @Test
    fun oneItemPerTurn() {
        val start = BattleEngine.start(wisp, Random(1)).copy(heroHp = 20)
        val healed = BattleEngine.useItem(start, Item.DEWDROP)
        assertTrue(healed.itemUsed)
        assertNotNull(BattleEngine.whyNot(healed, Item.EMBER_VIAL))
        assertEquals(healed, BattleEngine.useItem(healed, Item.EMBER_VIAL))
        // The enemy's turn hands a new one back.
        val next = BattleEngine.enemyTurn(healed.copy(phase = Phase.ENEMY_TURN), Random(3))
        assertFalse(next.itemUsed)
        assertTrue(BattleEngine.canUse(next, Item.EMBER_VIAL))
    }

    @Test
    fun dewdropHealsAShareOfMaxHp() {
        val start = BattleEngine.start(wisp, Random(1), hero = Levels.stats(13)) // 70 max HP
        assertEquals(21, BattleEngine.dewdropHeal(start))
        assertEquals(15, Items.dewdropHeal(50))
        assertEquals(15 + Charms.DEWCUP_BONUS, BattleEngine.dewdropHeal(BattleEngine.start(wisp, Random(1), charms = listOf(Charm.DEWCUP))))
    }

    @Test
    fun lanternOilCleansesThreePickedTiles() {
        val hazards = listOf(1, 3, 5, 7, 9)
        val base = BattleEngine.start(wisp, Random(1)).copy(board = boardOf("STAR").withHazard(hazards, Hazard.HOLLOWED).withHazard(listOf(11), Hazard.ROOTED, 2))
        assertTrue(BattleEngine.lanternNeedsPick(base))
        // Picks that aren't hazards are ignored, and only three count.
        val cleansed = BattleEngine.useItem(base, Item.LANTERN_OIL, listOf(0, 3, 11, 7, 9))
        assertEquals(listOf(1, 5, 9), cleansed.board.hazardPositions)
        assertTrue(cleansed.message.contains("3 tiles"))
        // With no picks, roots go first.
        assertEquals(11, BattleEngine.lanternTargets(base, emptyList()).first())
    }

    @Test
    fun aLostBattleListsWhatWasSpent() {
        var state = BattleEngine.start(wisp, Random(1)).copy(heroHp = 10)
        state = BattleEngine.useItem(state, Item.DEWDROP)
        state = BattleEngine.enemyTurn(state.copy(phase = Phase.ENEMY_TURN), Random(1))
        state = BattleEngine.useItem(state, Item.EMBER_VIAL)
        assertEquals(listOf(Item.DEWDROP, Item.EMBER_VIAL), state.spent)
    }

    // ---- Roles and levels ----------------------------------------------------------------

    @Test
    fun rolesSetBossesAndDrops() {
        assertTrue(king.boss)
        assertEquals(Role.BOSS, king.role)
        assertFalse(wisp.boss)
        assertEquals(Role.REGULAR, wisp.role)
        assertEquals(Campaign.chapter1, Campaign.chapterOf(wisp))
        assertEquals(Act.DUSK, Campaign.chapter1.act)
    }

    @Test
    fun xpCurveMatchesTheDesign() {
        assertEquals(0, Levels.xpToReach(1))
        assertEquals(40, Levels.xpToReach(2))
        assertEquals(390, Levels.xpToReach(5))
        assertEquals(1410, Levels.xpToReach(10))
        assertEquals(14760, Levels.xpToReach(40))
        assertTrue((2..Levels.MAX).all { Levels.xpToReach(it) > Levels.xpToReach(it - 1) })
        assertEquals(1, Levels.levelFor(39))
        assertEquals(2, Levels.levelFor(40))
        assertEquals(Levels.MAX, Levels.levelFor(1_000_000))
        assertEquals(10 to 90, Levels.progress(50))
        assertEquals(0 to 0, Levels.progress(Levels.xpToReach(Levels.MAX)))
    }

    @Test
    fun levelRewardsRepeatEveryThreeLevels() {
        assertNull(Levels.reward(1))
        assertEquals(LevelReward.FOCUS, Levels.reward(2))
        assertEquals(LevelReward.MOONLIGHT, Levels.reward(3))
        assertEquals(LevelReward.VIGOR, Levels.reward(4))
        assertEquals(LevelReward.GUARD, Levels.reward(6))
        assertEquals(HeroStats(13, maxHp = 70, focusPct = 16, guard = 2, moonlight = 4), Levels.stats(13))
        assertEquals(HeroStats(40, maxHp = 115, focusPct = 52, guard = 6, moonlight = 14), Levels.stats(40))
        assertEquals(HeroStats.BASE, Levels.stats(1))
    }

    @Test
    fun ranksAndXpPerWin() {
        assertEquals("Pocket Comet I", Levels.rank(1))
        assertEquals("Wick Whisperer I", Levels.rank(5))
        assertEquals("Sky-reader IV", Levels.rank(36))
        assertEquals("Master Cartographer I", Levels.rank(37))
        assertEquals("Starwright", Levels.rank(40))
        assertEquals(10, Levels.xpForWin(1, Role.REGULAR, firstWin = true))
        assertEquals(5, Levels.xpForWin(1, Role.REGULAR, firstWin = false))
        assertEquals(40, Levels.xpForWin(1, Role.BOSS, firstWin = true))
        assertEquals(74, Levels.xpForWin(10, Role.ELITE, firstWin = true))
        assertEquals(37, Levels.xpForWin(10, Role.ELITE, firstWin = false))
    }

    @Test
    fun levelStatsShapeTheBattle() {
        val hero = Levels.stats(13)
        val start = BattleEngine.start(wisp, Random(1), hero = hero)
        assertEquals(70, start.heroMaxHp)
        assertEquals(70, start.heroHp)
        assertEquals(4, start.ward) // Moonlight
        assertEquals(2, start.guard)
        assertEquals(16, start.focusPct)

        // Focus is part of every word's damage, listed in the breakdown but not repeated in the message.
        val words = WordList(setOf("star"))
        val spelled = (0..3).fold(start.copy(board = boardOf("STAR"))) { s, p -> BattleEngine.toggleTile(s, p) }
        val preview = BattleEngine.preview(spelled, words)
        assertEquals(listOf(Damage.FOCUS to 16), preview.parts.boosts)
        assertEquals(6, preview.damage) // 5 × 1.16 → 6
        assertFalse(BattleEngine.cast(spelled, words, Random(1)).message.contains("Focus"))

        // Guard comes off every hit (never below 1): Gloomwisp strikes for 3–4.
        val hit = BattleEngine.enemyTurn(start.copy(phase = Phase.ENEMY_TURN, ward = 0), Random(4))
        assertTrue(hit.lastEnemy!!.hits.all { it in 1..2 })
    }

    // ---- Playable boards -----------------------------------------------------------------

    @Test
    fun playableBoardsNeedWordsAndOneLongOne() {
        val words = WordList(setOf("star", "rats", "arts", "tars", "tsar", "sat", "rat", "tar", "art", "stare", "quest", "queens"))
        val good = boardOf("STARE")
        assertTrue(words.isPlayable(good))
        assertFalse(words.isPlayable(good, minWords = 50))
        // No 5+ letter word possible without the E.
        assertFalse(words.isPlayable(boardOf("STARB").let { b -> Board(b.tiles.map { if (it.letter == 'E') it.copy(letter = 'B') else it }, b.nextId) }))
        // Qu is one tile spelling two letters.
        assertTrue(WordList(setOf("quest")).isPlayable(boardOf("QEST"), minWords = 1))
        assertFalse(WordList(setOf("qat")).isPlayable(boardOf("QAT"), minWords = 1, longWord = 3))
        // Rooted tiles don't count.
        val oneS = Board.fromLetters("STARCCCCCCCCCCCCCCCC")!!
        assertTrue(WordList(setOf("star")).isPlayable(oneS, minWords = 1, longWord = 4))
        assertFalse(WordList(setOf("star")).isPlayable(oneS.withHazard(listOf(0), Hazard.ROOTED), minWords = 1, longWord = 4))
    }

    @Test
    fun refillRedrawsUntilPlayable() {
        var calls = 0
        val board = Board.generate(Random(1)) { calls++; calls >= 3 }
        assertEquals(3, calls)
        assertEquals(Board.SIZE, board.tiles.size)
        // A check that never passes gives up after a few tries instead of looping.
        calls = 0
        Board.generate(Random(1)) { calls++; false }
        assertEquals(Board.PLAYABLE_TRIES, calls)
    }

    @Test
    fun savesKeepTheNewBattleFields() {
        val state = BattleEngine.start(wisp, Random(1), hero = Levels.stats(13)).let { BattleEngine.useItem(it.copy(heroHp = 20), Item.DEWDROP) }
        val back = BattleSave.decode(BattleSave.encode(state)) { id -> Campaign.chapter1.battles.firstOrNull { it.id == id } }!!
        assertTrue(back.itemUsed)
        assertEquals(listOf(Item.DEWDROP), back.spent)
        assertEquals(2, back.guard)
        assertEquals(16, back.focusPct)
        assertEquals(70, back.heroMaxHp)
    }
}
