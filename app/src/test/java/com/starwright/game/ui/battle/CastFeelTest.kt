package com.starwright.game.ui.battle

import com.starwright.game.ui.art.wren.FORMS
import com.starwright.game.ui.art.wren.castImpact
import com.starwright.game.ui.art.wren.pickForm
import com.starwright.game.ui.art.wren.rollForm
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CastFeelTest {
    @Test fun attacksVaryAndRepeatLessThanChanceWould() {
        val random = Random(5)
        FORMS.forEachIndexed { tier, forms ->
            val seen = List(3000) { rollForm(tier, 1_000L + it, random) }
            forms.forEach { f -> assertTrue("$f ${seen.count { it == f }}", seen.count { it == f } in 850..1150) }
            val repeats = seen.zipWithNext().count { (a, b) -> a == b } / 2999.0
            assertTrue("tier $tier repeats $repeats", repeats in 0.16..0.24)
        }
    }

    @Test fun aStrikeKeepsTheAttackItRolled() = repeat(20) { val f = rollForm(1, 7L); assertEquals(f, pickForm(1, 7L)) }

    @Test fun everyAttackIsFeltAndEndsOnItsBlow() {
        FORMS.forEachIndexed { tier, forms -> for (form in forms) for (letters in listOf(3, 5, 9, 16)) {
            val buzzes = CastHaptics.of(tier, form, letters)
            assertTrue(form, buzzes.isNotEmpty() && buzzes.all { it.at >= 0 && it.ms > 0 })
            assertTrue(form, buzzes.flatMap { it.wave }.all { it.ms >= 0 && it.amp in 0..255 })
            buzzes.zipWithNext { a, b -> assertTrue("$form $letters overlaps", a.at + a.ms <= b.at + 1) }
            // A short word's cuts and meteors have all landed before the damage shows.
            if (form != "cut" && form != "meteor") assertTrue("$form $letters", buzzes.last().at + buzzes.last().ms >= castImpact(tier, form) - 1)
        } }
    }
}
