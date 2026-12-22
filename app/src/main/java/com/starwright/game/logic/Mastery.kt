package com.starwright.game.logic

object Mastery {
    val milestones = linkedMapOf(
        1 to "Diamond collection", 3 to "First upgraded slot", 5 to "Golden cord",
        8 to "Stargazer title and tent stars", 10 to "Second upgraded slot",
        15 to "Silver cord", 20 to "Celestial cord", 25 to "Victory starburst",
        30 to "Starwright Ascendant and dawn cord",
    )
    fun title(count: Int) = when {
        count >= 30 -> "Starwright Ascendant"
        count >= 8 -> "Stargazer"
        else -> "Mastery"
    }
}

/** Keep the original identity for saves, ownership and equipment checks. */
fun List<Charm>.tier(base: Charm, slots: Int): Int {
    val upgrade = Charms.upgrades[base]
    val index = indexOfFirst { it == base || it == upgrade }
    if (index < 0) return 0
    return (if (this[index] == base) 1 else 2) + if (index < slots) 1 else 0
}

val BattleState.healingPct get() = 100 + 25 * tier(Charm.SPRING_SCROLL)

fun BattleState.tier(base: Charm) = activeCharms.tier(base, enhancedCharmSlots)
