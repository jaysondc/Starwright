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

    @Test fun fractionsAreSummedBeforeRoundingAndRespectTileEffects() {
        val tiles = "CHARTS".mapIndexed { i, c -> Tile(i.toLong(), c) }
        val plan = Stars.plan(tiles)
        assertEquals("6½", plan.weightLabel)
        assertEquals(7, plan.length)
        assertEquals(listOf(StarKind.NEBULA), plan.rewards)
        assertEquals(11, Tile(0, Letters.QU).forgingWeight)
        assertEquals(4, Tile(0, Letters.QU, StarKind.AURORA).forgingWeight)
        assertEquals(4, Tile(0, 'Z', hazard = Hazard.DRIFTING).forgingWeight)
        for (h in listOf(Hazard.HOLLOWED, Hazard.SMOULDERING, Hazard.SHADOWED)) {
            assertEquals(0, Tile(0, 'Z', hazard = h).forgingWeight)
        }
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
