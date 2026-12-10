package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/** Fair dice: long-run rates, shorter droughts and streaks, saving, and the drops that use them. */
class LuckTest {

    private val weights = listOf("common" to 60, "uncommon" to 25, "rare" to 15)

    private fun fairRolls(seed: Int, n: Int): List<String> {
        var luck = Luck()
        val random = Random(seed)
        return List(n) { val (pick, next) = luck.pick("test", weights, { it }, random); luck = next; pick }
    }

    private fun plainRolls(seed: Int, n: Int): List<String> {
        val random = Random(seed)
        return List(n) {
            var r = random.nextInt(100)
            weights.first { (_, w) -> r -= w; r < 0 }.first
        }
    }

    private fun longestDrought(rolls: List<String>, outcome: String): Int {
        var longest = 0; var since = 0
        rolls.forEach { if (it == outcome) since = 0 else longest = maxOf(longest, ++since) }
        return longest
    }

    private fun longestStreak(rolls: List<String>, outcome: String): Int {
        var longest = 0; var run = 0
        rolls.forEach { if (it == outcome) longest = maxOf(longest, ++run) else run = 0 }
        return longest
    }

    @Test
    fun keepsLongRunRatesCloseToTheWeights() {
        val rolls = (1..3).flatMap { fairRolls(it, 10_000) }
        weights.forEach { (name, w) ->
            val rate = rolls.count { it == name } / rolls.size.toDouble()
            assertTrue("$name rate $rate", abs(rate - w / 100.0) < 0.02)
        }
    }

    @Test
    fun shortensDroughtsAndStreaks() {
        val seeds = 1..5
        val fair = seeds.map { fairRolls(it, 10_000) }
        val plain = seeds.map { plainRolls(it, 10_000) }
        val fairDrought = fair.maxOf { longestDrought(it, "rare") }
        val plainDrought = plain.maxOf { longestDrought(it, "rare") }
        val fairStreak = fair.maxOf { longestStreak(it, "common") }
        val plainStreak = plain.maxOf { longestStreak(it, "common") }
        assertTrue("drought fair=$fairDrought plain=$plainDrought", fairDrought < plainDrought)
        assertTrue("streak fair=$fairStreak plain=$plainStreak", fairStreak < plainStreak)
        assertTrue("drought fair=$fairDrought", fairDrought <= 35)
    }

    @Test
    fun overdueOutcomesLeanUp() {
        val die = Luck.Die(rolls = 20, last = mapOf("common" to 20, "uncommon" to 19, "rare" to 1), before = mapOf("common" to 19, "uncommon" to 18))
        val leaned = die.leanedWeights(weights)
        assertEquals(15 * Luck.MAX_LEAN, leaned[2], 1e-9)
        assertTrue(leaned[0] < 60)
    }

    @Test
    fun savesAndLoads() {
        var luck = Luck()
        val random = Random(3)
        repeat(12) { luck = luck.pick(Luck.DROPS, weights, { it }, random).second }
        repeat(5) { luck = luck.oneIn(Luck.PEBBLE, 3, random).second }
        assertEquals(luck, Luck.decode(luck.encode()))
        assertEquals(Luck(), Luck.decode(null))
        assertEquals(Luck(), Luck.decode("garbage"))
    }

    @Test
    fun winningRollsDropsOnTheSavedDie() {
        // A boss always drops, so its chance die isn't rolled.
        val king = Campaign.chapter1.battles.last()
        val state = BattleEngine.start(king, Random(1)).copy(enemyHp = 0)
        val (drops, luck) = BattleEngine.rollDrops(state, Random(2))
        assertEquals(king.drops.count, drops.size)
        assertEquals(king.drops.count, luck.dice.getValue(Luck.DROPS).rolls)
        assertNull(luck.dice[Luck.DROP_CHANCE])
        // A regular rolls its chance first, on its own die.
        val wisp = Campaign.chapter1.battles.first()
        val (_, after) = BattleEngine.rollDrops(BattleEngine.start(wisp, Random(1)), Random(2))
        assertEquals(1, after.dice.getValue(Luck.DROP_CHANCE).rolls)
    }

    @Test
    fun regularsDropAboutTheirChance() {
        val wisp = Campaign.chapter1.battles.first()
        var state = BattleEngine.start(wisp, Random(1))
        val random = Random(5)
        var hits = 0
        val wins = 2000
        repeat(wins) {
            val (drops, luck) = BattleEngine.rollDrops(state, random)
            if (drops.isNotEmpty()) hits++
            state = state.copy(luck = luck)
        }
        val rate = hits / wins.toDouble()
        assertTrue("drop rate $rate", rate in 0.35..0.45)
    }

    @Test
    fun luckyPebbleAddsAnItemAboutOneTimeInThree() {
        // The boss always drops its two, so anything more is the pebble's.
        val wisp = Campaign.chapter1.battles.last()
        var state = BattleEngine.start(wisp, Random(1), charms = listOf(Charm.PEBBLE))
        val random = Random(7)
        var extras = 0
        val wins = 3000
        repeat(wins) {
            val (drops, luck) = BattleEngine.rollDrops(state, random)
            if (drops.size > wisp.drops.count) extras++
            state = state.copy(luck = luck)
        }
        val rate = extras / wins.toDouble()
        assertTrue("pebble rate $rate", rate in 0.28..0.38)
    }
}
