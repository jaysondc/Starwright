package com.starwright.game.logic

import kotlin.random.Random

/**
 * Consumable items. Enemies sometimes drop them when defeated, and they are kept between battles.
 * Using one doesn't end the turn, but only one item can be used per turn. [cap] is how many Wren can carry.
 */
enum class Item(val label: String, val effect: String, val flavor: String, val cap: Int) {
    DEWDROP(
        label = "Dewdrop",
        effect = "Restores ${Items.DEWDROP_HEAL} HP.",
        flavor = "Night air, caught where a star touched the grass.",
        cap = 10,
    ),
    EMBER_VIAL(
        label = "Ember Vial",
        effect = "Your next word deals +${Items.EMBER_BOOST_PCT}% damage.",
        flavor = "A coal that never learned to go out.",
        cap = 10,
    ),
    LANTERN_OIL(
        label = "Lantern Oil",
        effect = "Clears Wren’s ailments and all unsealed tile hazards.",
        flavor = "One drop and the shadows let go.",
        cap = 10,
    ),
    STARSEED(
        label = "Starseed",
        effect = "Forges a Star on a tile you pick.",
        flavor = "Plant it in a letter and it remembers the sky.",
        cap = 10,
    ),
    CLARITY_SALT(
        label = "Clarity Salt",
        effect = "Cures Wren's ailments (scorch, daze, mute), and the enemy can't give her new ones this turn.",
        flavor = "Sharp enough to clear any head.",
        cap = 10,
    ),
    QUIET_BELL(
        label = "Quiet Bell",
        effect = "The enemy skips its next move (a Steadfast enemy's next hit deals half instead).",
        flavor = "One soft ring, and everything listens.",
        cap = 10,
    ),
    BLANK_PAGE(
        label = "Blank Page",
        effect = "Turns a plain tile you pick into an Aurora wildcard.",
        flavor = "Room for one more letter.",
        cap = 2,
    ),
}

object Items {
    const val DEWDROP_HEAL = 8
    const val DEWDROP_HEAL_PCT = 30
    const val LEGACY_EMBER_PCT = 40
    val potions = listOf(Item.DEWDROP, Item.EMBER_VIAL, Item.LANTERN_OIL)
    val campaignItems = potions + Item.BLANK_PAGE
    const val EMBER_BOOST_PCT = 25
    const val LANTERN_TILES = 3
    /** The largest carry limit of any item. */
    val CAP: Int get() = Item.entries.maxOf { it.cap }

    /** What a Dewdrop restores for a hero with [maxHp] (15 at 50 HP), before charms. */
    fun dewdropHeal(maxHp: Int): Int = maxHp * DEWDROP_HEAL_PCT / 100
}

/** How many of each item Wren is carrying. */
data class Inventory(val counts: Map<Item, Int> = emptyMap()) {

    operator fun get(item: Item): Int = counts[item] ?: 0

    /** Two inventories are equal when they hold the same number of each item (missing counts as none). */
    override fun equals(other: Any?): Boolean = other is Inventory && Item.entries.all { this[it] == other[it] }

    override fun hashCode(): Int = Item.entries.map { this[it] }.hashCode()

    /** Adds up to the item's carry limit; never takes any away. */
    fun add(item: Item, amount: Int = 1): Inventory =
        copy(counts = counts + (item to maxOf(this[item], minOf(item.cap, this[item] + amount))))

    fun remove(item: Item): Inventory =
        copy(counts = counts + (item to maxOf(0, this[item] - 1)))

    fun addAll(items: List<Item>): Inventory = items.fold(this) { inv, item -> inv.add(item) }

    /** Compact text for saving, e.g. `DEWDROP:2,EMBER_VIAL:1`. */
    fun encode(): String = Item.entries.joinToString(",") { "${it.name}:${this[it]}" }

    companion object {
        /** A new game starts with one of each of the first three items so they can be tried early. */
        val STARTING = Inventory(listOf(Item.DEWDROP, Item.EMBER_VIAL, Item.LANTERN_OIL).associateWith { 1 })

        fun decode(text: String?): Inventory? {
            if (text.isNullOrBlank()) return null
            val counts = text.split(",").mapNotNull { part ->
                val (name, n) = part.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
                val item = Item.entries.firstOrNull { it.name == name } ?: return@mapNotNull null
                item to (n.toIntOrNull() ?: 0).coerceIn(0, item.cap)
            }.toMap()
            return Inventory(counts)
        }
    }
}

/**
 * What an enemy can leave behind: [count] items, each picked by [weights]. Whether it drops anything at all
 * depends on its role (see [Role.dropChance]).
 */
data class DropTable(val weights: List<Pair<Item, Int>>, val count: Int = 1) {
    fun guardianSupplies(): DropTable = copy(weights = weights.groupingBy { (item, _) ->
        when (item) {
            Item.STARSEED -> Item.EMBER_VIAL
            Item.CLARITY_SALT, Item.QUIET_BELL -> Item.LANTERN_OIL
            else -> item
        }
    }.fold(0) { total, (_, weight) -> total + weight }.toList())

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
