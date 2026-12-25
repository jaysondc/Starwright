package com.starwright.game.logic

/**
 * A campaign owns its recent results. The last six percentages are integers, so dropping
 * the best leaves a mean exact to one fifth of a point. Store the bonus in those units.
 */
data class AdaptiveDamage(
    val recent: List<Int> = emptyList(),
    val bonusFifths: Int = 0,
    /** The player's setting. Off, hits get no bonus and results aren't recorded, so turning it back on picks up where it left off. */
    val enabled: Boolean = true,
) {
    init {
        require(recent.size <= WINDOW && recent.all { it in 0..100 })
        require(bonusFifths in 0..MAX_BONUS)
    }

    private fun cap(area: Int) = when {
        area <= 10 -> 100 * 5
        area <= 20 -> 150 * 5
        else -> MAX_BONUS
    }

    fun active(area: Int) = if (!enabled || area < 3) 0 else bonusFifths.coerceAtMost(cap(area))

    /** Called once for each settled attempt, before the next enemy or retry. */
    fun record(area: Int, battle: BattleState): AdaptiveDamage {
        require(battle.isOver)
        if (!enabled || area == 1) return this
        val remaining = if (battle.phase == Phase.DEFEAT) 0 else minOf(battle.heroHp, battle.lowestBeforeHeal)
        val pct = (100L * remaining / battle.heroMaxHp).toInt().coerceIn(0, 100)
        val next = (recent + pct).takeLast(WINDOW)
        if (recent.size < WINDOW) return copy(recent = next)
        val sum = next.sum() - next.max()
        val delta = when {
            sum > 75 * 5 -> ((sum - 70 * 5) / 5) * 5
            sum <= 50 * 5 -> 2 * (sum - 50 * 5)
            else -> 0
        }
        return copy(recent = next, bonusFifths = (bonusFifths + delta).coerceIn(0, cap(area)))
    }

    companion object {
        fun percent(fifths: Int) = "${fifths / 5}" + if (fifths % 5 == 0) "%" else ".${fifths % 5 * 2}%"

        private const val WINDOW = 6
        const val MAX_BONUS = 175 * 5

        /** One fifth of one percentage point is 1/500. Round only the added HP down. */
        internal fun extra(damage: Int, fifths: Int, powered: Boolean = false): Int =
            (damage.toLong() * fifths / if (powered) 1500 else 500).toInt()
    }
}
