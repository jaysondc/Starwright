package com.starwright.game.logic

/**
 * Star tiles: special tiles forged by long words. Each adds power, and some do more when used.
 * They survive Shuffle and New letters and carry into the next battle.
 */
enum class StarKind(val label: String, val bonus: Int, val effect: String, val forgedBy: String, val flavor: String) {
    LIT(
        label = "Lit",
        bonus = 2,
        effect = "+2 power.",
        forgedBy = "6-letter words (and as a second star on 8+ letter words).",
        flavor = "A letter that remembers being a star.",
    ),
    MOON(
        label = "Moonlit",
        bonus = 1,
        effect = "+1 power. Using it wards Wren: the next ${Stars.MOON_WARD} damage she takes is absorbed.",
        forgedBy = "7-letter words.",
        flavor = "Cool light that settles like a shawl.",
    ),
    TIDE(
        label = "Tidal",
        bonus = 1,
        effect = "+1 power. Using it washes away the enemy's upcoming move; it uses the one after instead.",
        forgedBy = "8-letter words.",
        flavor = "The sky has tides too, and they pull at plans.",
    ),
    COMET(
        label = "Comet",
        bonus = 2,
        effect = "+2 power. The word strikes a second time for half its damage.",
        forgedBy = "Words of 9 or more letters.",
        flavor = "It never arrives alone.",
    ),
}

object Stars {
    const val MOON_WARD = 6

    /** Which star tiles a word of this length forges (before charms). */
    fun forgedBy(length: Int): List<StarKind> = when {
        length >= 9 -> listOf(StarKind.COMET, StarKind.LIT)
        length == 8 -> listOf(StarKind.TIDE, StarKind.LIT)
        length == 7 -> listOf(StarKind.MOON)
        length == 6 -> listOf(StarKind.LIT)
        else -> emptyList()
    }
}
