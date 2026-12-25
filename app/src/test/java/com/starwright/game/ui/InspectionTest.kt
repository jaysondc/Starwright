package com.starwright.game.ui

import com.starwright.game.logic.*
import com.starwright.game.ui.info.*
import org.junit.Assert.*
import org.junit.Test

class InspectionTest {
    @Test fun cardsStayInsideSafeBoundsAndClearTheFingerEvenAtLargeFontSizes() {
        for ((w, h) in listOf(296 to 540, 760 to 320, 840 to 1180, 1180 to 840)) {
            for (x in listOf(-8, 0, w / 2, w, w + 8)) for (y in -8..h + 8 step 4) {
                val space = inspectionSpace(h, y, 48)
                for (naturalHeight in listOf(50, 220, 480, 1400)) {
                    val height = minOf(space.available, naturalHeight)
                    val width = minOf(w, if (w >= 720) 688 else 420)
                    val left = inspectionLeft(w, x, width)
                    val top = space.top(height)
                    assertTrue(left >= 0 && left + width <= w)
                    assertTrue(top >= 0 && top + height <= h)
                    assertTrue(top + height <= y - 48 || top >= y + 48)
                    if (naturalHeight <= y - 48) assertTrue(top < y)
                }
            }
        }
    }

    @Test fun castAndDamageShowTheSameRoundingAndReward() {
        val state = BattleEngine.start(Campaign.chapter1.battles.first(), kotlin.random.Random(1)).copy(
            board = Board.fromLetters("CHARTSEEEEEEEEEE")!!, selection = (0..5).toList())
        val preview = BattleEngine.preview(state, WordList(setOf("charts")))
        val cast = InfoText.cast(preview, state.enemy.name, state.enemyHp, state.enemy.maxHp)
        for (card in listOf(cast, InfoText.damage(preview))) {
            assertTrue(card.lines.any { "6½" in it && "*7*" in it && "Nebula" in it })
        }
    }

    @Test fun tileShowsValueAndBreakdownWithoutPowerLabel() {
        for (tile in listOf(Tile(1, 'A'), Tile(2, 'Q', star = StarKind.HALO))) {
            val card = InfoText.tile(tile, false)
            assertTrue(card.lines.first().startsWith("*${tile.power}*"))
            assertFalse(card.lines.first().contains("power", ignoreCase = true))
            if (tile.star != null) assertTrue(card.lines.any { it.contains("+50% damage") })
        }
    }

    @Test fun attackHintsShowTheScaledDamageAndNeverMentionScaling() = Campaign.battles.forEach { foe ->
        val state = BattleEngine.start(foe, kotlin.random.Random(1)).copy(damageBonusFifths = 500)
        val cards = listOf(InfoText.intent(state), InfoText.enemy(foe, state = state))
        cards.forEach { card -> assertFalse(foe.id, (card.lines + listOfNotNull(card.then)).any { "adaptive" in it.lowercase() || "scaling" in it.lowercase() }) }
        val hits = BattleEngine.incoming(state) ?: return@forEach
        if (state.hushed || state.frozen) return@forEach
        assertTrue("${foe.id}: ${cards[0].lines}", cards[0].lines.any { it.contains(hits.high.first().toString()) || it.contains(hits.high.sum().toString()) })
    }
}
