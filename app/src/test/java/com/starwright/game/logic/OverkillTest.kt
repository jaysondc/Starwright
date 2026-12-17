package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OverkillTest {

    private val words = WordList(setOf("star", "lantern", "rats"))
    private val wisp = Campaign.chapter1.battles.first() // 24 HP
    private val king = Campaign.chapter1.battles.last() // 80 HP

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun spelled(text: String, enemy: EnemyDef, enemyHp: Int): BattleState {
        val start = BattleEngine.start(enemy, Random(1), Inventory()).copy(board = boardOf(text), enemyHp = enemyHp)
        return text.indices.fold(start) { s, p -> BattleEngine.toggleTile(s, p) }
    }

    @Test
    fun tiersUseExcessRegardlessOfEnemyHealth() {
        val thresholds = listOf(8, 13, 21, 33, 45, 61, 81)
        for (maxHp in listOf(8, 24, 80)) {
            assertNull(Overkill.grade(7, maxHp))
            OverkillGrade.entries.zip(thresholds).forEach { (grade, threshold) ->
                assertEquals(grade, Overkill.grade(threshold, maxHp))
                assertEquals(10 + threshold, Overkill.damageFor(grade, 10, maxHp))
                assertTrue((Overkill.grade(threshold - 1, maxHp)?.ordinal ?: -1) < grade.ordinal)
            }
        }
    }

    @Test
    fun previewKnowsLethalAndGrade() {
        // STAR = 5 damage.
        val notLethal = BattleEngine.preview(spelled("STAR", wisp, 6), words)
        assertFalse(notLethal.lethal)
        assertNull(notLethal.grade)
        val justEnough = BattleEngine.preview(spelled("STAR", wisp, 5), words)
        assertTrue(justEnough.lethal)
        assertNull(justEnough.grade)
        // LANTERN = 7 × 2.25 = 16; at 1 HP that's 15 past, which reaches Outshine.
        val big = BattleEngine.preview(spelled("LANTERN", wisp, 1), words)
        assertEquals(16, big.totalDamage)
        assertTrue(big.lethal)
        assertEquals(OverkillGrade.OUTSHINE, big.grade)
        // Not a word: never lethal.
        assertFalse(BattleEngine.preview(spelled("TSRA", wisp, 1), words).lethal)
    }

    @Test
    fun gradedFinishForgesAStarForTheNextBattle() {
        val after = BattleEngine.cast(spelled("LANTERN", wisp, 1), words, Random(3))
        assertEquals(Phase.VICTORY, after.phase)
        assertEquals(OverkillGrade.OUTSHINE, after.finish)
        assertEquals(OverkillGrade.OUTSHINE, after.lastStrike?.grade)
        // One Nebula from the 7-letter word, one from the overkill.
        assertEquals(2, after.board.tiles.count { it.star == StarKind.NEBULA })
        assertTrue(after.message.contains("Outshine"))
        // The new star is marked fresh so the board can animate it.
        val nebulaIds = after.board.tiles.filter { it.star == StarKind.NEBULA }.map { it.id }.toSet()
        assertEquals(nebulaIds, after.freshlyLit.intersect(nebulaIds))
    }

    @Test
    fun ungradedOrNonLethalWordsForgeNothingExtra() {
        // Lethal but only 0 past: no grade, no extra star.
        val exact = BattleEngine.cast(spelled("STAR", wisp, 5), words, Random(3))
        assertEquals(Phase.VICTORY, exact.phase)
        assertNull(exact.finish)
        assertEquals(0, exact.board.tiles.count { it.lit })
        // Not lethal at all.
        val chip = BattleEngine.cast(spelled("STAR", king, 50), words, Random(3))
        assertNull(chip.finish)
        assertNull(chip.lastStrike?.grade)
    }

    @Test
    fun forgingPrefersCleanTilesAndStopsWhenEveryTileIsStarred() {
        val last = Board.SIZE - 1
        var board = boardOf("STAR").withHazard((0 until last).toList(), Hazard.HOLLOWED)
        val (forged, at) = Overkill.forge(board, StarKind.STAR, Random(1))
        assertEquals(last, at)
        assertEquals(StarKind.STAR, forged[last].star)
        board = Board(board.tiles.map { it.copy(star = StarKind.STAR) }, board.nextId)
        val (same, none) = Overkill.forge(board, StarKind.METEOR, Random(1))
        assertNull(none)
        assertEquals(board, same)
    }

    @Test
    fun statsAndSavesKeepTheGrade() {
        val after = BattleEngine.cast(spelled("LANTERN", wisp, 1), words, Random(3))
        val stats = Stats().afterStrike(after.lastStrike!!)
        assertEquals(1, stats.overkills)
        assertEquals(OverkillGrade.OUTSHINE.ordinal, stats.bestOverkillGrade)
        val reread = Stats.decode(stats.encode())
        assertEquals(1, reread.overkills)
        assertEquals(OverkillGrade.OUTSHINE.ordinal, reread.bestOverkillGrade)
        assertEquals(-1, Stats.decode("wc=3").bestOverkillGrade)

        val saved = BattleSave.decode(BattleSave.encode(after)) { id -> Campaign.chapter1.battles.firstOrNull { it.id == id } }
        assertNotNull(saved)
        assertEquals(OverkillGrade.OUTSHINE, saved!!.finish)
    }
}
