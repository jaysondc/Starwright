package com.starwright.game.logic

import kotlin.random.Random

/**
 * How far a finishing word went past the enemy's last HP, measured against the enemy's max HP so a grade
 * means the same thing against a 24-HP wisp and an 80-HP king. Each grade forges a celestial tile that carries
 * into the next battle.
 */
enum class OverkillGrade(val label: String, val minPct: Int, val star: StarKind) {
    OVERKILL("Overkill", 25, StarKind.STAR),
    OUTSHINE("Outshine", 50, StarKind.HALO),
    ECLIPSE("Eclipse", 100, StarKind.MOON),
    STARFALL("Starfall", 150, StarKind.METEOR),
}

/**
 * Call-out tiers for a word's damage (0 = none, 1 Bright … 5 Supernova). Act I uses fixed thresholds; from Act II
 * they grow with the chapter's reference damage (docs/EXPANSION.md §3b), so a late-game word still has to earn
 * its "Supernova".
 */
object Callouts {
    private val THRESHOLDS = listOf(8, 15, 25, 40, 60)

    /** The thresholds' scale in percent for a chapter: 100 through Act I, then reference damage ÷ chapter 10's. */
    fun scalePct(chapter: Int): Int = if (chapter <= 10) 100 else ((12.5 + 1.25 * chapter) * 100 / 25).toInt()

    fun scalePct(enemy: EnemyDef): Int = scalePct(Campaign.chapterOf(enemy)?.number ?: 1)

    fun tier(damage: Int, scalePct: Int = 100): Int = THRESHOLDS.count { damage * 100L >= it.toLong() * scalePct }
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
