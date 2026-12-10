package com.starwright.game.logic

import kotlin.random.Random

/**
 * Consumable items. Enemies drop them when defeated and they are kept between battles.
 * Using one is a free action: the turn carries on.
 */
enum class Item(val label: String, val effect: String, val flavor: String) {
    DEWDROP(
        label = "Dewdrop",
        effect = "Restores ${Items.DEWDROP_HEAL} HP.",
        flavor = "Night air, caught where a star touched the grass.",
    ),
    EMBER_VIAL(
        label = "Ember Vial",
        effect = "Your next word deals +${Items.EMBER_BOOST_PCT}% damage.",
        flavor = "A coal that never learned to go out.",
    ),
    LANTERN_OIL(
        label = "Lantern Oil",
        effect = "Clears every hazard from the board (hollowed, rooted and drifting tiles).",
        flavor = "One drop and the shadows let go.",
    ),
}

object Items {
    const val DEWDROP_HEAL = 15
    const val EMBER_BOOST_PCT = 50
    const val CAP = 5
}

/** How many of each item Wren is carrying. */
data class Inventory(val counts: Map<Item, Int> = emptyMap()) {

    operator fun get(item: Item): Int = counts[item] ?: 0

    fun add(item: Item, amount: Int = 1): Inventory =
        copy(counts = counts + (item to minOf(Items.CAP, this[item] + amount)))

    fun remove(item: Item): Inventory =
        copy(counts = counts + (item to maxOf(0, this[item] - 1)))

    fun addAll(items: List<Item>): Inventory = items.fold(this) { inv, item -> inv.add(item) }

    /** Compact text for saving, e.g. `DEWDROP:2,EMBER_VIAL:1`. */
    fun encode(): String = Item.entries.joinToString(",") { "${it.name}:${this[it]}" }

    companion object {
        /** A new game starts with one of each so every item can be tried early. */
        val STARTING = Inventory(Item.entries.associateWith { 1 })

        fun decode(text: String?): Inventory? {
            if (text.isNullOrBlank()) return null
            val counts = text.split(",").mapNotNull { part ->
                val (name, n) = part.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
                val item = Item.entries.firstOrNull { it.name == name } ?: return@mapNotNull null
                item to (n.toIntOrNull() ?: 0).coerceIn(0, Items.CAP)
            }.toMap()
            return Inventory(counts)
        }
    }
}

/** What an enemy leaves behind: [count] items, each picked by [weights]. */
data class DropTable(val weights: List<Pair<Item, Int>>, val count: Int = 1) {
    fun roll(random: Random): List<Item> = List(count) {
        val total = weights.sumOf { it.second }
        var r = random.nextInt(total)
        weights.first { (_, w) -> r -= w; r < 0 }.first
    }

    /** Like [roll], but on the shared drops die in [luck], so no item stays away (or repeats) for long. */
    fun rollFair(luck: Luck, random: Random): Pair<List<Item>, Luck> {
        var l = luck
        val items = List(count) {
            val (item, next) = l.pick(Luck.DROPS, weights, { it.name }, random)
            l = next
            item
        }
        return items to l
    }

    /** Words for the info card: "often", "sometimes", "rarely". */
    fun describe(): String = weights.sortedByDescending { it.second }.joinToString(", ") { (item, w) ->
        val pct = w * 100 / weights.sumOf { it.second }
        val how = when {
            pct >= 50 -> "often"
            pct >= 25 -> "sometimes"
            else -> "rarely"
        }
        "${item.label} ($how)"
    } + if (count > 1) " · drops $count items" else ""
}
