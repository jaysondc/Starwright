package com.starwright.game.logic

import kotlin.math.pow
import kotlin.math.roundToInt

/** What a level-up gives. The rewards repeat every three levels (see [Levels.reward]). */
enum class LevelReward(val label: String) {
    VIGOR("Vigor"),
    FOCUS("Focus"),
    GUARD("Guard"),
    MOONLIGHT("Moonlight"),
    ;

    fun describe(): String = when (this) {
        VIGOR -> "+${Levels.VIGOR_HP} max HP"
        FOCUS -> "+${Levels.FOCUS_PCT}% word damage"
        GUARD -> "+1 Guard: every enemy hit deals 1 less"
        MOONLIGHT -> "+${Levels.MOONLIGHT_WARD} ward at the start of every battle"
    }
}

/** Wren's battle stats at a level: everything levels add up to. */
data class HeroStats(
    val level: Int = 1,
    val maxHp: Int = Levels.BASE_HP,
    /** Extra word damage, in percent. */
    val focusPct: Int = 0,
    /** Taken off every enemy hit (never below 1). */
    val guard: Int = 0,
    /** Ward at the start of every battle. */
    val moonlight: Int = 0,
) {
    companion object {
        val BASE = HeroStats()
    }
}

/**
 * XP, levels and ranks. Wins give XP by chapter and enemy role; replays give half. Levels run 1–40 on a curve
 * that reaches about level 13 by chapter 10, 26 by chapter 20 and 40 at the end of the campaign on first clears.
 */
object Levels {
    const val MAX = 40
    const val BASE_HP = 50
    const val VIGOR_HP = 5
    const val FOCUS_PCT = 4
    const val MOONLIGHT_WARD = 2

    /** Total XP needed to reach [level]: 42 × (level − 1)^1.6, to the nearest 10. */
    fun xpToReach(level: Int): Int {
        if (level <= 1) return 0
        val l = level.coerceAtMost(MAX)
        return (42.0 * (l - 1).toDouble().pow(1.6) / 10).roundToInt() * 10
    }

    fun levelFor(xp: Int): Int = (1..MAX).last { xpToReach(it) <= xp }

    /** XP into the current level and the size of the step to the next (0 at the top level). */
    fun progress(xp: Int): Pair<Int, Int> {
        val level = levelFor(xp)
        if (level >= MAX) return 0 to 0
        return (xp - xpToReach(level)) to (xpToReach(level + 1) - xpToReach(level))
    }

    /**
     * What reaching [level] gives, repeating every three levels: Vigor (4, 7, 10, …), Focus (2, 5, 8, …),
     * then Guard on multiples of 6 and Moonlight on the other multiples of 3.
     */
    fun reward(level: Int): LevelReward? = when {
        level < 2 || level > MAX -> null
        level % 3 == 1 -> LevelReward.VIGOR
        level % 3 == 2 -> LevelReward.FOCUS
        level % 6 == 0 -> LevelReward.GUARD
        else -> LevelReward.MOONLIGHT
    }

    fun stats(level: Int): HeroStats = (2..level.coerceIn(1, MAX)).fold(HeroStats(level = level.coerceIn(1, MAX))) { s, l ->
        when (reward(l)) {
            LevelReward.VIGOR -> s.copy(maxHp = s.maxHp + VIGOR_HP)
            LevelReward.FOCUS -> s.copy(focusPct = s.focusPct + FOCUS_PCT)
            LevelReward.GUARD -> s.copy(guard = s.guard + 1)
            LevelReward.MOONLIGHT -> s.copy(moonlight = s.moonlight + MOONLIGHT_WARD)
            null -> s
        }
    }

    private val TITLES = listOf(
        "Pocket Comet", "Wick Whisperer", "Lantern Juggler", "Ink Alchemist", "Moon Doodler",
        "Apprentice Cartographer", "Journeyman Cartographer", "Cartographer", "Sky-reader",
    )
    private val GRADES = listOf("I", "II", "III", "IV")

    /** The rank title for [level]: nine titles of four grades, then Master Cartographer I–III, and Starwright at 40. */
    fun rank(level: Int): String = when {
        level >= MAX -> "Starwright"
        level >= 37 -> "Master Cartographer ${GRADES[level - 37]}"
        else -> {
            val i = (level.coerceAtLeast(1) - 1)
            "${TITLES[i / 4]} ${GRADES[i % 4]}"
        }
    }

    /** XP for a win: 10 + 3 per chapter after the first, × the enemy's role; half (rounded up) for replays. */
    fun xpForWin(chapter: Int, role: Role, firstWin: Boolean): Int {
        val full = (10 + 3 * (chapter.coerceAtLeast(1) - 1)) * role.xpMultiplier
        return if (firstWin) full else (full + 1) / 2
    }
}
