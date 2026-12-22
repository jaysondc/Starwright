package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ForgeTest {
    @Test fun previewAndRefillAgreeAcrossBothBoardsAndAllTiers() {
        val cases = listOf("TRAIN" to null, "STARK" to StarKind.STAR, "LANTERN" to StarKind.NEBULA,
            "TRAINERS" to StarKind.MOON, "RELATIONS" to StarKind.COMET, "TRANSLATOR" to StarKind.FLARE,
            "TRANSLATORS" to StarKind.HALO, "TRANSLATIONS" to StarKind.METEOR, "INTERNATIONAL" to StarKind.METEOR)
        val words = WordList(cases.map { it.first.lowercase() }.toSet())
        for (shape in BoardShape.entries) for ((word, kind) in cases) {
            val board = Board.fromLetters(word.padEnd(shape.size, 'E'))!!
            val state = BattleEngine.start(Campaign.chapter1.battles.first(), Random(1)).copy(
                board = board, enemyHp = 1000, selection = word.indices.toList())
            val expected = listOfNotNull(kind)
            assertEquals(word, expected, BattleEngine.preview(state, words).forges)
            repeat(10) { seed ->
                val after = BattleEngine.cast(state, words, Random(seed))
                assertEquals(word, expected, after.board.tiles.mapNotNull { it.star })
                assertEquals(word, expected, after.lastStrike!!.forged)
            }
        }
    }

    @Test fun fractionsAreSummedBeforeRoundingAndCappedAtMeteor() {
        val tiles = "CHARTS".mapIndexed { i, c -> Tile(i.toLong(), c) }
        val plan = Stars.plan(tiles)
        assertEquals("6½", plan.weightLabel)
        assertEquals(7, plan.length)
        assertEquals(listOf(StarKind.NEBULA), plan.rewards)
        assertEquals(11, Tile(0, Letters.QU).forgingWeight)
        assertEquals(12, Stars.plan(List(7) { Tile(it.toLong(), 'Z') }).length)
    }

    @Test fun celestialsKeepLetterWeightAndHazardsApplyTheirPenalties() {
        for (letter in 'A'..'Z') {
            val plain = Tile(0, letter)
            for (kind in StarKind.entries) assertEquals(plain.forgingWeight, plain.copy(star = kind).forgingWeight)
            for (h in Hazard.entries) {
                val expected = when (h) {
                    Hazard.SHADOWED, Hazard.HOLLOWED, Hazard.SMOULDERING, Hazard.WILDFIRE -> 0
                    Hazard.DRIFTING, Hazard.WILTED -> 4
                    else -> plain.forgingWeight
                }
                assertEquals("$letter with $h", expected, plain.copy(hazard = h).forgingWeight)
            }
            assertEquals(0, plain.copy(suppressed = true, glowBonus = 1).forgingWeight)
        }
    }

    @Test fun auroraUsesChosenLetterEvenThoughItHasNoPower() {
        val board = Board.fromLetters("STAREEEEEEEEEEEE")!!.withStar(4, StarKind.AURORA)
        val start = BattleEngine.start(Campaign.chapter1.battles.first(), Random(1)).copy(
            board = board, selection = (0..3).toList())
        val words = WordList(setOf("stare", "stark"))
        val selected = BattleEngine.toggleTile(start, 4)
        val easy = BattleEngine.preview(BattleEngine.resolveAuroras(selected, WordList(setOf("stare"))), words)
        val rare = BattleEngine.preview(BattleEngine.resolveAuroras(selected, words), words)
        assertEquals("STARK", rare.word)
        assertEquals(easy.damage, rare.damage)
        assertEquals(5, easy.forge.length)
        assertEquals(23, rare.forge.quarters)
        assertEquals(listOf(StarKind.STAR), rare.forges)
    }

    @Test fun overkillIsAnAdditionalRewardAfterGravity() {
        val board = Board.fromLetters("TRAINERSEEEEEEEE")!!
        val state = BattleEngine.start(Campaign.chapter1.battles.first(), Random(1)).copy(
            board = board, enemyHp = 1, selection = (0..7).toList())
        val words = WordList(setOf("trainers"))
        val preview = BattleEngine.preview(state, words)
        val after = BattleEngine.cast(state, words, Random(5))
        assertEquals(listOf(StarKind.MOON, preview.grade!!.star).groupingBy { it }.eachCount(),
            after.board.tiles.mapNotNull { it.star }.groupingBy { it }.eachCount())
    }
}
