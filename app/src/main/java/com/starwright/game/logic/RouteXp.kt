package com.starwright.game.logic

private val Role.weight: Int get() = when (this) {
    Role.REGULAR -> 4
    Role.VETERAN -> 5
    Role.MID_BOSS, Role.ELITE -> 6
    Role.BOSS -> 12
    Role.FINALE -> 20
}

/** Split the original mandatory budget by cumulative weights so rounding never changes the sum. */
fun Chapter.xp(enemy: EnemyDef, first: Boolean): Int {
    val old = Campaign.route(number, true)
    val budget = Campaign.required(old).sumOf { Levels.xpForWin(number, it.role, true) }
    val full = when {
        enemy.role == Role.ELITE -> (budget + 4) / 8
        !expanded -> Levels.xpForWin(number, enemy.role, true)
        else -> {
            val required = Campaign.required(this)
            val total = required.sumOf { it.role.weight }
            val before = required.takeWhile { it.id != enemy.id }.sumOf { it.role.weight }
            fun share(weight: Int) = (budget * weight + total / 2) / total
            share(before + enemy.role.weight) - share(before)
        }
    }
    return if (first) full else (full + 1) / 2
}
