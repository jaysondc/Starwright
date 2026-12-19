package com.starwright.game.ui

import com.starwright.game.logic.*
import com.starwright.game.ui.battle.*
import com.starwright.game.ui.info.KeyColors
import com.starwright.game.ui.info.hintRange
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class AstraReadoutTest {
    @Test fun heldCardsUseTheOppositePaneAndAvoidTheHinge() {
        assertEquals(420 to 800, hintRange(800, 390f, 420f, 50f))
        assertEquals(0 to 390, hintRange(800, 390f, 420f, 490f))
        assertEquals(0 to 390, hintRange(800, 390f, 420f, null))
        assertEquals(0 to 360, hintRange(360, 390f, 420f, 81f))
    }

    @Test fun statusStacksKeepAllEntriesAndHaveFingerSizedTargets() {
        for (width in listOf(144, 172, 208, 244, 284, 324, 524, 764)) {
            for (count in 1..20) {
                val entries = (0 until count).toList()
                val stacks = entries.chunked(statusDepth(count, width.toFloat()))
                assertEquals(entries, stacks.flatten())
                assertTrue(width / stacks.size >= 48)
            }
        }
    }

    @Test fun bothBoardsReportAllSimultaneousEffectsAndTheActualFlareDuration() {
        for (shape in BoardShape.entries) {
            val state = BattleEngine.start(Campaign.battles.first(), Random(7), shape = shape).copy(
                ward = 7, dazed = true, muted = 2, scorch = 8, barbTurns = 3, barbs = 2,
                windUp = true, brace = 4, moonTurns = 2, bleedPower = 3, bleedTurns = 1,
                celestialBurn = 1, celestialBurnTurns = 3, enemyScorch = 2, starPoisonTurns = 2,
            )
            val hero = statusReadouts(state, false)
            val enemy = statusReadouts(state, true)
            assertEquals(KeyColors.Guard, hero.single { it.text == "Ward 7" }.tint)
            assertEquals(KeyColors.Guard, enemy.single { it.text.startsWith("Brace") }.tint)
            for (name in listOf("Dazed", "Mute", "Burn", "Barbs")) assertTrue(hero.any { name in it.text })
            for (name in listOf("Flare 1 · 3t", "Moon", "Poison", "Bleed", "Burn", "×2"))
                assertTrue(name, enemy.any { name in it.text })
        }
    }

    @Test fun hazardDamageDoesNotCountAbsorbedHealthTwice() {
        val state = BattleEngine.start(Campaign.battles.first(), Random(2)).copy(
            forcedMove = EnemyMove.Root(2, 3, 10), ward = 3, moonTurns = 1,
        )
        assertTrue("−2 HP" in state.intentEffect(null))
        assertTrue("Blocked" in state.copy(haloProtection = true).intentEffect(null))
        assertTrue("−4 HP" in state.intentEffect(WordPreview("ACE", true, 3, cost = 2)))
    }

    @Test fun forecastUsesTheSameRoundingAsActualSingleAndMultiHitTurns() {
        for (move in listOf(EnemyMove.Strike(5, 5), EnemyMove.Flurry(3, 5, 5))) {
            for (ward in listOf(0, 3, 100)) for (moon in 0..1) for (charge in listOf(false, true)) {
                val start = BattleEngine.start(Campaign.battles.first(), Random(1)).copy(
                    phase = Phase.ENEMY_TURN, forcedMove = move, ward = ward, moonTurns = moon,
                    windUp = charge, echo = 2, weakened = true,
                )
                val actual = requireNotNull(BattleEngine.enemyTurn(start, Random(5)).lastEnemy)
                val expected = if (actual.damage == 0) "Blocked" else "−${actual.damage} HP"
                assertTrue(start.intentEffect(null), expected in start.intentEffect(null))
            }
        }
    }
}
