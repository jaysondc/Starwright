package com.starwright.game.logic

/**
 * Celestial tiles: special tiles forged by long words. Each adds power, and some do more when used.
 * They survive Shuffle and New letters and carry into the next battle.
 */
enum class StarKind(val label: String, val bonus: Int, val effect: String, val forgedBy: String, val flavor: String) {
    STAR(
        label = "Star",
        bonus = 2,
        effect = "+2 power.",
        forgedBy = "6-letter words (and as a second star on 8+ letter words).",
        flavor = "A letter that remembers being a star.",
    ),
    HALO(
        label = "Halo",
        bonus = 1,
        effect = "+1 power. Using it wards Wren: the next ${Stars.HALO_WARD} damage she takes is absorbed (${Stars.haloWard(11)} in Act II, ${Stars.haloWard(21)} in Act III).",
        forgedBy = "7-letter words.",
        flavor = "Cool light that settles like a shawl.",
    ),
    MOON(
        label = "Moon",
        bonus = 1,
        effect = "+1 power. Using it washes the move the enemy shows out of its plan, wind-up and all: it skips ahead to the move after.",
        forgedBy = "8-letter words.",
        flavor = "The sky has tides too, and they pull at plans.",
    ),
    METEOR(
        label = "Meteor",
        bonus = 2,
        effect = "+2 power. The word strikes a second time for half its damage.",
        forgedBy = "Words of 9 or more letters.",
        flavor = "It never arrives alone.",
    ),
    FLARE(
        label = "Flare",
        bonus = 1,
        effect = "+1 power. Sets the enemy burning for ${Stars.FLARE_PCT}% of the word's damage (it burns before its move, halving).",
        forgedBy = "Verbs of 6+ letters, with the Hearth Ring.",
        flavor = "A letter with a coal in it.",
    ),
    COMET(
        label = "Comet",
        bonus = 1,
        effect = "+1 power. Chills the enemy: its next hit deals half.",
        forgedBy = "Nouns of 6+ letters, with the Frost Pin.",
        flavor = "Rime on the edges, and the cold gets into whatever it touches.",
    ),
    NEBULA(
        label = "Nebula",
        bonus = 1,
        effect = "+1 power. Heals Wren ${Stars.NEBULA_HEAL_PCT}% of her max HP.",
        forgedBy = "Adjectives of 6+ letters, with the Dew Locket.",
        flavor = "A soft bright cloud where tired things begin again.",
    ),
}

object Stars {
    /** A Halo tile's ward in Act I. It grows by act, to about half of a typical enemy hit there. */
    const val HALO_WARD = 6

    /** A Halo tile's ward in chapter [chapter]: 6 in Act I, 10 in Act II, 14 in Act III. */
    fun haloWard(chapter: Int): Int = when {
        chapter <= 10 -> HALO_WARD
        chapter <= 20 -> 10
        else -> 14
    }
    /** A Flare tile burns the enemy for this share of the word's damage (at least [FLARE_MIN]). */
    const val FLARE_PCT = 10
    const val FLARE_MIN = 2
    /** A Nebula tile heals this share of Wren's max HP. */
    const val NEBULA_HEAL_PCT = 12

    /** What a Nebula tile heals for a hero with [maxHp] (at least 1). */
    fun nebulaHeal(maxHp: Int): Int = maxOf(1, maxHp * NEBULA_HEAL_PCT / 100)

    /** Which celestial tiles a word of this length forges (before charms). */
    fun forgedBy(length: Int): List<StarKind> = when {
        length >= 9 -> listOf(StarKind.METEOR, StarKind.STAR)
        length == 8 -> listOf(StarKind.MOON, StarKind.STAR)
        length == 7 -> listOf(StarKind.HALO)
        length == 6 -> listOf(StarKind.STAR)
        else -> emptyList()
    }
}
