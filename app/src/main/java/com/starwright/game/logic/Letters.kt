package com.starwright.game.logic

import kotlin.random.Random

/** Letter power, spawn weights and how a tile reads when it is spelled. */
object Letters {

    /** The tile shown as "Qu" is stored as 'Q'. */
    const val QU = 'Q'

    private val powerTable: Map<Char, Int> = buildMap {
        "AEIOUNRSTL".forEach { put(it, 1) }
        "DGHCMPB".forEach { put(it, 2) }
        "FWYVK".forEach { put(it, 3) }
        "XJ".forEach { put(it, 4) }
        "QZ".forEach { put(it, 5) }
    }

    /** Relative spawn weights (roughly English letter frequency, tuned so boards stay playable). */
    private val weights: List<Pair<Char, Double>> = listOf(
        'E' to 12.0, 'A' to 9.0, 'I' to 8.0, 'O' to 8.0, 'N' to 7.0, 'R' to 7.0, 'T' to 7.0,
        'S' to 6.0, 'L' to 5.0, 'U' to 4.0, 'D' to 4.0, 'G' to 3.0, 'H' to 3.0, 'C' to 3.0,
        'M' to 3.0, 'P' to 3.0, 'B' to 2.0, 'F' to 2.0, 'W' to 2.0, 'Y' to 2.0, 'V' to 1.5,
        'K' to 1.2, 'X' to 0.6, 'J' to 0.5, 'Q' to 0.5, 'Z' to 0.5,
    )

    val VOWELS: Set<Char> = setOf('A', 'E', 'I', 'O', 'U')

    fun power(letter: Char): Int = powerTable[letter] ?: error("Not a tile letter: $letter")

    fun forgeWeight(letter: Char): Int = when (letter) {
        in "BCFHMP" -> 1
        in "VWY" -> 2
        in "JK" -> 3
        in "XZ" -> 4
        QU -> 7
        else -> 0
    }

    fun isVowel(letter: Char): Boolean = letter in VOWELS

    /** What the tile contributes to the spelled word. */
    fun spelling(letter: Char): String = if (letter == QU) "QU" else letter.toString()

    /** Text printed on the tile face. */
    fun face(letter: Char): String = if (letter == QU) "Qu" else letter.toString()

    /** Draws a letter. [vowel] = true forces a vowel, false forces a consonant, null = any. */
    fun draw(random: Random, vowel: Boolean? = null): Char {
        val pool = when (vowel) {
            true -> weights.filter { it.first in VOWELS }
            false -> weights.filter { it.first !in VOWELS }
            null -> weights
        }
        val total = pool.sumOf { it.second }
        var roll = random.nextDouble() * total
        for ((letter, weight) in pool) {
            roll -= weight
            if (roll < 0) return letter
        }
        return pool.last().first
    }
}
