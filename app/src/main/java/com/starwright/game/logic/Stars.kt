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
        effect = "+1 power. Using it wards Wren: the next ${Stars.MOON_WARD} damage she takes is absorbed (${Stars.moonWard(11)} in Act II, ${Stars.moonWard(21)} in Act III).",
        forgedBy = "7-letter words.",
        flavor = "Cool light that settles like a shawl.",
    ),
    TIDE(
        label = "Tidal",
        bonus = 1,
        effect = "+1 power. Using it washes the move the enemy shows out of its plan, wind-up and all: it skips ahead to the move after.",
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
    KINDLED(
        label = "Kindled",
        bonus = 1,
        effect = "+1 power. Sets the enemy burning for ${Stars.KINDLED_PCT}% of the word's damage (it burns before its move, halving).",
        forgedBy = "Verbs of 6+ letters, with the Hearth Ring.",
        flavor = "A letter with a coal in it.",
    ),
    FROST(
        label = "Frostlit",
        bonus = 1,
        effect = "+1 power. Chills the enemy: its next hit deals half.",
        forgedBy = "Nouns of 6+ letters, with the Frost Pin.",
        flavor = "Rime on the edges, and the cold gets into whatever it touches.",
    ),
    DEW(
        label = "Dewlit",
        bonus = 1,
        effect = "+1 power. Heals Wren ${Stars.DEW_HEAL_PCT}% of her max HP.",
        forgedBy = "Adjectives of 6+ letters, with the Dew Locket.",
        flavor = "Cool and bright as the first drop of morning.",
    ),
}

object Stars {
    /** A Moonlit tile's ward in Act I. It grows by act, to about half of a typical enemy hit there. */
    const val MOON_WARD = 6

    /** A Moonlit tile's ward in chapter [chapter]: 6 in Act I, 10 in Act II, 14 in Act III. */
    fun moonWard(chapter: Int): Int = when {
        chapter <= 10 -> MOON_WARD
        chapter <= 20 -> 10
        else -> 14
    }
    /** A Kindled tile burns the enemy for this share of the word's damage (at least [KINDLED_MIN]). */
    const val KINDLED_PCT = 10
    const val KINDLED_MIN = 2
    /** A Dewlit tile heals this share of Wren's max HP. */
    const val DEW_HEAL_PCT = 12

    /** What a Dewlit tile heals for a hero with [maxHp] (at least 1). */
    fun dewHeal(maxHp: Int): Int = maxOf(1, maxHp * DEW_HEAL_PCT / 100)

    /** Which star tiles a word of this length forges (before charms). */
    fun forgedBy(length: Int): List<StarKind> = when {
        length >= 9 -> listOf(StarKind.COMET, StarKind.LIT)
        length == 8 -> listOf(StarKind.TIDE, StarKind.LIT)
        length == 7 -> listOf(StarKind.MOON)
        length == 6 -> listOf(StarKind.LIT)
        else -> emptyList()
    }
}
