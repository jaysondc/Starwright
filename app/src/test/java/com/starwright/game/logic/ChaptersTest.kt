package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Chapters 2–6 hold together, follow the balance curve, and the charms their bosses give work. */
class ChaptersTest {

    private val later = Campaign.chapters.drop(1)
    private val wisp = Campaign.chapter1.battles.first()
    private val words = WordList(setOf("star", "rats"))

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun spell(state: BattleState, text: String) = text.indices.fold(state) { s, p -> BattleEngine.toggleTile(s, p) }

    @Test
    fun actOneChaptersAreInOrder() {
        assertEquals((1..Campaign.chapters.size).toList(), Campaign.chapters.map { it.number })
        assertTrue(Campaign.chapters.all { it.theme != null })
        assertTrue(Campaign.chapters.take(10).all { it.act == Act.DUSK })
        assertEquals(Campaign.battles.size, Campaign.battles.map { it.id }.toSet().size)
    }

    @Test
    fun laterChaptersHaveOneOptionalEliteBeforeGuardian() {
        later.filter { !it.setPiece }.forEach { c ->
            val approach = if (c.expanded) listOf(Role.MID_BOSS, Role.REGULAR) else emptyList()
            val extra = when (c.act) {
                Act.DUSK -> List(if (c.number == 10) 1 else 0) { Role.REGULAR }
                Act.MIDNIGHT -> List(if (c.number == 20) 2 else 1) { Role.REGULAR }
                Act.BEFORE_DAWN -> listOf(Role.REGULAR, Role.VETERAN)
            }
            if (c.number == 30) {
                assertEquals(List(3) { Role.REGULAR } + listOf(Role.VETERAN, Role.ELITE, Role.FINALE), c.battles.map { it.role })
                return@forEach
            }
            assertEquals(c.title, List(3) { Role.REGULAR } + approach + extra + Role.ELITE, c.battles.dropLast(1).map { it.role })
            assertTrue(c.title, c.battles.last().boss) // a boss, or the act's finale
            val boss = c.battles.last()
            assertNotNull("${boss.id} gives a charm", Charms.guardianReward[boss.id])
            assertEquals(2, boss.drops.count)
        }
    }

    @Test
    fun everyEnemyHasAWholeStory() {
        Campaign.battles.forEach { e ->
            val story = Story.of(e)
            assertTrue("${e.id} intro", story.intro.size >= 2)
            assertTrue("${e.id} endings", story.victory.isNotEmpty() && story.defeat.isNotEmpty())
            assertEquals("${e.id} flee", 2, story.flee.size)
        }
    }

    @Test
    fun hitPointsFollowTheBalanceCurve() {
        // EXPANSION.md §3b: reference damage on the 4 × 4 board 12.5 + 1.25c; regulars 2.75× (by kind 0.8–1.2), elites 4.5×, bosses 7×;
        // chapter 2 at ×0.85. Bosses with Regrowth may sit a little lower.
        // Set pieces have their own formats (a race, a sequence…) and are balanced on their own terms.
        later.filter { !it.setPiece && it.act == Act.DUSK }.forEach { c ->
            val ref = (12.5 + 1.25 * c.number) * if (c.number == 2) 0.85 else 1.0
            c.battles.forEach { e ->
                val (low, high) = when (e.role) {
                    Role.REGULAR -> 2.75 * 0.78 to 2.75 * 1.22
                    Role.MID_BOSS -> 3.5 to 4.6
                    Role.VETERAN -> 3.0 to 4.0
                    Role.ELITE -> if (c.expanded) 5.5 to 7.0 else 4.5 * 0.95 to 4.5 * 1.05
                    Role.BOSS -> 7 * 0.85 to 7 * 1.05
                    Role.FINALE -> 9 * 0.9 to 9 * 1.05
                }
                assertTrue("${e.id} ${e.maxHp} HP vs ${"%.0f".format(ref * low)}–${"%.0f".format(ref * high)}", e.maxHp.toDouble() in ref * low..ref * high)
            }
        }
    }

    @Test
    fun newItemsStartDroppingInTheirChapters() {
        fun dropsIn(n: Int, item: Item) = Campaign.chapter(n)!!.battles.any { e -> e.drops.weights.any { it.first == item } }
        assertFalse(dropsIn(3, Item.STARSEED))
        assertTrue(dropsIn(4, Item.STARSEED))
        assertFalse(dropsIn(4, Item.CLARITY_SALT))
        assertTrue(dropsIn(5, Item.CLARITY_SALT))
    }

    // ---- The bosses' charms ---------------------------------------------------------------

    @Test
    fun glovesStopThorns() {
        val thorny = boardOf("STAR").withHazard(listOf(0), Hazard.THORNED)
        val bare = BattleEngine.cast(spell(BattleEngine.start(wisp, Random(1)).copy(board = thorny, enemyHp = 99), "STAR"), words, Random(1))
        assertEquals(48, bare.heroHp)
        val gloved = BattleEngine.cast(spell(BattleEngine.start(wisp, Random(1), charms = listOf(Charm.GLOVES)).copy(board = thorny, enemyHp = 99), "STAR"), words, Random(1))
        assertEquals(50, gloved.heroHp)
    }

    @Test
    fun moonShellStartsWarded() {
        assertEquals(5, BattleEngine.start(wisp, Random(1), charms = listOf(Charm.MOON_SHELL)).ward)
        assertEquals(7 + 4, BattleEngine.start(wisp, Random(1), charms = listOf(Charm.MOON_SHELL), hero = Levels.stats(13)).ward) // 10% of 70, plus Moonlight
    }

    @Test
    fun hourglassShortensHazards() {
        val moth = Campaign.chapter1.battles[1]
        val s = BattleEngine.start(moth, Random(1), charms = listOf(Charm.HOURGLASS)).copy(phase = Phase.ENEMY_TURN, moveIndex = 1)
        val after = BattleEngine.enemyTurn(s, Random(2))
        assertTrue(after.board.hazardPositions.all { after.board[it].hazardTurns == Board.HAZARD_TURNS - 1 })
        val owl = Campaign.chapter1.battles[3]
        val rooted = BattleEngine.enemyTurn(BattleEngine.start(owl, Random(1), charms = listOf(Charm.HOURGLASS)).copy(phase = Phase.ENEMY_TURN), Random(2))
        assertTrue(rooted.board.hazardPositions.all { rooted.board[it].hazardTurns == 1 })
    }

    @Test
    fun tinderBoxSetsAboutOneWordInFourAlight() {
        var lit = 0
        var luck = Luck()
        val random = Random(9)
        repeat(400) {
            val s = BattleEngine.start(wisp, Random(1), charms = listOf(Charm.TINDER_BOX), luck = luck).copy(board = boardOf("STAR"), enemyHp = 99)
            val after = BattleEngine.cast(spell(s, "STAR"), words, random)
            if (after.enemyScorch > 0) { lit++; assertEquals(2, after.enemyScorch) } // 30% of 5, at least 2
            luck = after.luck
        }
        assertTrue("lit $lit of 400", lit in 80..120)
    }

    @Test
    fun aBurningEnemyBurnsFirstAndCanBurnOut() {
        val burning = BattleEngine.start(wisp, Random(1)).copy(phase = Phase.ENEMY_TURN, enemyScorch = 6, enemyHp = 20)
        val after = BattleEngine.enemyTurn(burning, Random(1))
        assertEquals(14, after.enemyHp)
        assertEquals(3, after.enemyScorch)
        assertTrue(after.message.startsWith("Gloomwisp burns for 6."))

        val out = BattleEngine.enemyTurn(burning.copy(enemyHp = 4, stolen = listOf(Item.DEWDROP), inventory = Inventory()), Random(1))
        assertEquals(Phase.VICTORY, out.phase)
        assertEquals(0, out.enemyHp)
        assertTrue(out.inventory[Item.DEWDROP] >= 1)
        assertEquals(burning.heroHp, out.heroHp)
    }
}
