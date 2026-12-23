package com.starwright.game.ui.battle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultWordsTest {
    @Test fun aLongWordTakesOneRowWhenItFitsAndEvenRowsWhenItDoesNot() {
        assertEquals(10, tilesPerRow(10, 440f))
        assertEquals(6, tilesPerRow(12, 270f))
        for (width in listOf(270f, 360f, 440f)) for (letters in 1..20) {
            val per = tilesPerRow(letters, width)
            assertTrue(per * 27f <= width)
            val last = letters % per
            assertTrue(last == 0 || per <= 2 || last > 1)
        }
    }
}
