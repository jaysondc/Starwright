package com.starwright.game.logic

import kotlin.random.Random

/**
 * Fair dice: weighted picks that lean toward outcomes that are overdue and away from ones that just
 * came up. Players see fewer long droughts and fewer repeat streaks, while over many rolls each
 * outcome still lands close to its own weight.
 *
 * For an outcome with chance p (its weight over the total), the expected gap between hits is 1/p.
 * On each roll its weight is multiplied by a lean that compares the real gaps with that expectation:
 *
 *     lean = RECENT × (rolls since its last hit ÷ gap) + OLDER × (rolls since the hit before ÷ 2·gap)
 *
 * clamped to [MIN_LEAN, MAX_LEAN]. An outcome that has never come up counts from the die's first roll.
 *
 * Each die is kept under its own key (drops, the Lucky Pebble, …) so they don't affect one another.
 * [Luck] is immutable and saved between sessions with [encode] / [decode].
 */
data class Luck(val dice: Map<String, Die> = emptyMap()) {

    /** One die's history: how many times it was rolled, and the roll number of each outcome's last two hits. */
    data class Die(val rolls: Int = 0, val last: Map<String, Int> = emptyMap(), val before: Map<String, Int> = emptyMap()) {

        /** The adjusted weight of every outcome for the next roll. */
        fun leanedWeights(weights: List<Pair<String, Int>>): List<Double> {
            val total = weights.sumOf { it.second }.toDouble()
            val next = rolls + 1
            return weights.map { (name, w) ->
                if (w <= 0) return@map 0.0
                val gap = total / w
                val sinceLast = (next - (last[name] ?: 0)).toDouble()
                val sinceBefore = (next - (before[name] ?: 0)).toDouble()
                val lean = (RECENT * sinceLast / gap + OLDER * sinceBefore / (2 * gap)).coerceIn(MIN_LEAN, MAX_LEAN)
                w * lean
            }
        }

        fun after(hit: String): Die {
            val n = rolls + 1
            return Die(n, last + (hit to n), before + (hit to (last[hit] ?: 0)))
        }
    }

    /** Picks one of [outcomes] by weight on the die named [key]; returns the pick and the updated luck. */
    fun <T> pick(key: String, outcomes: List<Pair<T, Int>>, name: (T) -> String, random: Random): Pair<T, Luck> {
        require(outcomes.any { it.second > 0 }) { "No outcome has a positive weight" }
        val die = dice[key] ?: Die()
        val leaned = die.leanedWeights(outcomes.map { name(it.first) to it.second })
        var r = random.nextDouble() * leaned.sum()
        var index = leaned.indexOfLast { it > 0 }
        for (i in leaned.indices) {
            if (leaned[i] <= 0) continue
            r -= leaned[i]
            if (r < 0) { index = i; break }
        }
        val picked = outcomes[index].first
        return picked to copy(dice = dice + (key to die.after(name(picked))))
    }

    /** True about [percent]% of the time on the die named [key]. 100% or more is always true and rolls nothing. */
    fun chance(key: String, percent: Int, random: Random): Pair<Boolean, Luck> =
        if (percent >= 100) true to this
        else if (percent <= 0) false to this
        else pick(key, listOf(true to percent, false to 100 - percent), { if (it) "yes" else "no" }, random)

    /** True about one time in [inN], without long dry spells or long lucky streaks. */
    fun oneIn(key: String, inN: Int, random: Random): Pair<Boolean, Luck> =
        pick(key, listOf(true to 1, false to inN - 1), { if (it) "yes" else "no" }, random)

    /** Compact text for saving, e.g. `drops#3#DEWDROP@3@1,OIL@2@0;pebble#…`. */
    fun encode(): String = dice.entries.joinToString(";") { (key, d) ->
        val names = d.last.keys + d.before.keys
        "$key#${d.rolls}#" + names.joinToString(",") { "$it@${d.last[it] ?: 0}@${d.before[it] ?: 0}" }
    }

    companion object {
        const val RECENT = 0.7
        const val OLDER = 0.3
        const val MIN_LEAN = 0.4
        const val MAX_LEAN = 2.5

        const val DROPS = "drops"
        /** Whether a defeated enemy drops anything. */
        const val DROP_CHANCE = "drop_chance"
        const val PEBBLE = "pebble"
        const val TINDER = "tinder"

        fun decode(text: String?): Luck {
            if (text.isNullOrBlank()) return Luck()
            val dice = text.split(";").mapNotNull { part ->
                val fields = part.split("#")
                if (fields.size != 3) return@mapNotNull null
                val rolls = fields[1].toIntOrNull() ?: return@mapNotNull null
                val last = mutableMapOf<String, Int>()
                val before = mutableMapOf<String, Int>()
                fields[2].split(",").filter { it.isNotBlank() }.forEach { entry ->
                    val (name, l, b) = entry.split("@").takeIf { it.size == 3 } ?: return@forEach
                    l.toIntOrNull()?.let { last[name] = it.coerceIn(0, rolls) }
                    b.toIntOrNull()?.let { before[name] = it.coerceIn(0, rolls) }
                }
                fields[0] to Die(rolls, last, before)
            }.toMap()
            return Luck(dice)
        }
    }
}
