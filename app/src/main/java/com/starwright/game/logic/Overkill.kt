package com.starwright.game.logic

import kotlin.random.Random

/** One celestial reward for each tier of excess finishing damage. */
enum class OverkillGrade(val label: String, val minExcess: Int, val star: StarKind) {
    OVERKILL("Overkill", 8, StarKind.STAR),
    OUTSHINE("Outshine", 13, StarKind.NEBULA),
    ECLIPSE("Eclipse", 21, StarKind.MOON),
    STARFALL("Starfall", 33, StarKind.COMET),
    SOLAR_FLARE("Solar Flare", 45, StarKind.FLARE),
    CORONA("Corona", 61, StarKind.HALO),
    SUPERNOVA("Supernova", 81, StarKind.METEOR),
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
    fun grade(excess: Int, enemyMaxHp: Int): OverkillGrade? =
        OverkillGrade.entries.lastOrNull { excess >= it.minExcess && enemyMaxHp > 0 }

    fun damageFor(grade: OverkillGrade, enemyHp: Int, enemyMaxHp: Int): Int =
        enemyHp + grade.minExcess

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
