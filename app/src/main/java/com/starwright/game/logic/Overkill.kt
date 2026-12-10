package com.starwright.game.logic

import kotlin.random.Random

/**
 * How far a finishing word went past the enemy's last HP, measured against the enemy's max HP so a grade
 * means the same thing against a 24-HP wisp and an 80-HP king. Each grade forges a star tile that carries
 * into the next battle.
 */
enum class OverkillGrade(val label: String, val minPct: Int, val star: StarKind) {
    OVERKILL("Overkill", 25, StarKind.LIT),
    OUTSHINE("Outshine", 50, StarKind.MOON),
    ECLIPSE("Eclipse", 100, StarKind.TIDE),
    STARFALL("Starfall", 150, StarKind.COMET),
}

object Overkill {
    /** Smaller excesses never grade, however small the enemy. */
    const val MIN_EXCESS = 5

    fun grade(excess: Int, enemyMaxHp: Int): OverkillGrade? {
        if (excess < MIN_EXCESS || enemyMaxHp <= 0) return null
        return OverkillGrade.entries.lastOrNull { excess * 100L >= it.minPct.toLong() * enemyMaxHp }
    }

    /** The least damage a word needs, against an enemy at [enemyHp], to reach [grade]. */
    fun damageFor(grade: OverkillGrade, enemyHp: Int, enemyMaxHp: Int): Int =
        enemyHp + maxOf(MIN_EXCESS, (grade.minPct * enemyMaxHp + 99) / 100)

    /**
     * Forges [star] on a random tile without a star, preferring tiles without hazards (hazards end with the
     * battle anyway). Returns the board and the position used, or the same board and null if every tile is starred.
     */
    fun forge(board: Board, star: StarKind, random: Random): Pair<Board, Int?> {
        val free = board.tiles.indices.filter { !board[it].lit }
        val (clean, hazarded) = free.partition { board[it].hazard == null }
        val position = clean.randomOrNull(random) ?: hazarded.randomOrNull(random) ?: return board to null
        return board.withStar(position, star) to position
    }
}
