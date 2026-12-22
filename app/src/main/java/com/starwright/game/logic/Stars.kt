package com.starwright.game.logic

/**
 * Celestial tiles: special tiles forged by long words. Each boosts damage and has an additional effect.
 * They survive New letters and carry into the next battle.
 */
enum class StarKind(val label: String, val damagePct: Int, val effect: String, val forgedBy: String, val flavor: String) {
    STAR(
        label = "Star",
        damagePct = 15,
        effect = "+15% damage. Poisons for 2–5 damage before each of the next two enemy turns, based on enemy max HP. More Stars queue more turns.",
        forgedBy = "Effective word length 6 or overkill.",
        flavor = "A letter that remembers being a star.",
    ),
    HALO(
        label = "Halo",
        damagePct = 50,
        effect = "+50% damage. Clears hazards and ailments and blocks damage until your next turn.",
        forgedBy = "Effective word length 11 or overkill.",
        flavor = "Cool light that settles like a shawl.",
    ),
    MOON(
        label = "Moon",
        damagePct = 30,
        effect = "+30% damage. Halves enemy damage for two turns.",
        forgedBy = "Effective word length 8 or overkill.",
        flavor = "The sky has tides too, and they pull at plans.",
    ),
    METEOR(
        label = "Meteor",
        damagePct = 100,
        effect = "+100% damage. Fully heals Wren and grants a Dewdrop, Ember Vial and Lantern Oil.",
        forgedBy = "Effective word length 12+ or overkill.",
        flavor = "It never arrives alone.",
    ),
    FLARE(
        label = "Flare",
        damagePct = 35,
        effect = "+35% damage. Burns for 4–16 damage based on enemy max HP and word damage, halving over three turns.",
        forgedBy = "Effective word length 10 or overkill.",
        flavor = "A letter with a coal in it.",
    ),
    COMET(
        label = "Comet",
        damagePct = 25,
        effect = "+25% damage. Freezes the enemy for one turn, cancelling its move and wind-up.",
        forgedBy = "Effective word length 9 or overkill.",
        flavor = "Rime on the edges, and the cold gets into whatever it touches.",
    ),
    NEBULA(
        label = "Nebula",
        damagePct = 20,
        effect = "+20% damage. Heals 12% of Wren’s max HP.",
        forgedBy = "Effective word length 7 or overkill.",
        flavor = "A soft bright cloud where tired things begin again.",
    ),
    AURORA(
        label = "Aurora",
        damagePct = 0,
        effect = "Automatically completes the highest-damage word in your tile order. Adds no letter power.",
        forgedBy = "Spend three different shining celestial kinds in one word, or use Blank Page.",
        flavor = "Every letter is hidden in its light.",
    ),
}

/** One calculation for previews, board rewards and workshop turns. */
data class ForgePlan(val quarters: Int, val rewards: List<StarKind>) {
    val length get() = Stars.roundLength(quarters)
    val weightLabel get() = Stars.formatWeight(quarters)
    val summary get() = "Forge $length · " + rewards.joinToString(" + ") { it.label }.ifEmpty { "none" }
}

object Stars {
    fun poisonDamage(maxHp: Int) = ((maxHp + 25) / 50).coerceIn(2, 5)

    fun flareDamage(maxHp: Int, wordDamage: Int) =
        maxOf(maxHp * 7 / 100, wordDamage * 15 / 100).coerceIn(FLARE_MIN, FLARE_MAX)

    const val FLARE_MIN = 4
    const val FLARE_MAX = 16

    /** A Nebula tile heals this share of Wren's max HP. */
    const val NEBULA_HEAL_PCT = 12

    /** What a Nebula tile heals for a hero with [maxHp] (at least 1). */
    fun nebulaHeal(maxHp: Int): Int = maxOf(1, maxHp * NEBULA_HEAL_PCT / 100)

    private val tiers = listOf(StarKind.STAR, StarKind.NEBULA, StarKind.MOON, StarKind.COMET, StarKind.FLARE, StarKind.HALO, StarKind.METEOR)

    fun tierOf(kind: StarKind?): Int = tiers.indexOf(kind)

    fun nextTier(kind: StarKind?): StarKind? = tiers.getOrNull(tierOf(kind) + 1)

    fun forgedBy(length: Int): List<StarKind> = listOfNotNull(tiers.getOrNull(length.coerceAtMost(12) - 6))

    fun plan(tiles: List<Tile>): ForgePlan {
        val quarters = tiles.sumOf { it.forgingWeight }
        val rewards = forgedBy(roundLength(quarters)) + listOfNotNull(StarKind.AURORA.takeIf { forgesAurora(tiles) })
        return ForgePlan(quarters, rewards)
    }

    fun forgesAurora(tiles: List<Tile>): Boolean =
        tiles.mapNotNull { it.shining }.filter { it != StarKind.AURORA }.distinct().size >= 3

    fun effectiveLength(tiles: List<Tile>): Int = roundLength(tiles.sumOf { it.forgingWeight })
    fun formatWeight(quarters: Int) = "${quarters / 4}" + when (quarters % 4) {
        1 -> "¼"
        2 -> "½"
        3 -> "¾"
        else -> ""
    }

    internal fun roundLength(quarters: Int) = ((quarters + 3) / 4).coerceAtMost(12)
}
