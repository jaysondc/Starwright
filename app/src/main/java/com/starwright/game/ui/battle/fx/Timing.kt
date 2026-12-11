package com.starwright.game.ui.battle.fx

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.logic.StrikeLetter

/**
 * How long each part of a word attack takes. Shared by the ViewModel (to sequence turns)
 * and the effects layer (to draw them), so they always agree.
 */
object StrikeTiming {
    const val STAGGER_MS = 75
    const val ECHO_MS = 650

    /** Extra flight time for letters with bespoke effects: rarer letters take longer and land harder. */
    fun flightMs(letter: StrikeLetter): Int {
        val base = 520
        val rare = when {
            letter.power >= 6 -> 420
            Letters4.isBespoke(letter.letter) -> 380
            letter.power >= 3 -> 200
            else -> 0
        }
        return base + rare + if (letter.star != null) 120 else 0
    }

    fun launchMs(index: Int) = index * STAGGER_MS

    fun arrivalMs(event: StrikeEvent, index: Int) = launchMs(index) + flightMs(event.letters[index])

    fun impactMs(event: StrikeEvent): Int = event.letters.indices.maxOfOrNull { arrivalMs(event, it) } ?: 500

    /**
     * 0 = a tap, 5 = a huge hit. Drives shake, flash, particle count and the call-out. Words carry their own tier
     * ([com.starwright.game.logic.Callouts], scaled by chapter); this is the unscaled one, for debug previews.
     */
    fun tier(damage: Int): Int = com.starwright.game.logic.Callouts.tier(damage)

    fun callout(tier: Int): String? = when (tier) {
        5 -> "Supernova!"
        4 -> "Stellar!"
        3 -> "Radiant!"
        2 -> "Brilliant!"
        1 -> "Bright!"
        else -> null
    }

    /** When the overkill grade is called out, after the damage call-out has landed. */
    const val GRADE_DELAY_MS = 420
    const val GRADE_MS = 1100

    fun totalMs(event: StrikeEvent): Int {
        val base = impactMs(event) + 520 + event.tier * 150 + event.echoes.size * ECHO_MS
        // A graded finish holds the moment long enough to read its name.
        return if (event.grade != null) maxOf(base, impactMs(event) + GRADE_DELAY_MS + GRADE_MS) else base
    }
}

/** Letters with their own flourish when they fly. */
object Letters4 {
    private val bespoke = setOf('Z', 'X', 'Q', 'J', 'K', 'V', 'W', 'F', 'Y')
    fun isBespoke(c: Char) = c in bespoke
}

/** When an enemy move lands, and when its animation is over. */
data class EnemyTiming(val impactMs: Int, val totalMs: Int) {
    companion object {
        fun of(move: EnemyMove): EnemyTiming = when (move) {
            is EnemyMove.Strike -> EnemyTiming(620, 1050)
            is EnemyMove.Flurry -> EnemyTiming(420 + 230 * move.hits, 720 + 230 * move.hits)
            is EnemyMove.Brace -> EnemyTiming(520, 950)
            is EnemyMove.Siphon -> EnemyTiming(950, 1350)
            else -> EnemyTiming(950, 1350) // tile hazards: motes fly to the board
        }

        /** Time of each hit of a flurry (or the single hit of anything else). */
        fun hitTimes(move: EnemyMove, timing: EnemyTiming): List<Int> =
            if (move is EnemyMove.Flurry) List(move.hits) { 420 + 230 * (it + 1) } else listOf(timing.impactMs)
    }
}

/** Where things are on screen (root coordinates), so effects can fly between them. */
@Stable
class FxAnchors {
    val tiles = mutableStateMapOf<Long, Offset>()
    val slots = mutableStateMapOf<Int, Offset>()
    val wordLetters = mutableStateMapOf<Int, Offset>()
    var enemy by mutableStateOf(Offset.Zero)
    var enemySize by mutableStateOf(0f)
    var hero by mutableStateOf(Offset.Zero)
    var heroSize by mutableStateOf(0f)
    /** Where the battle scene (combatants, names and health) sits on screen, and how the screen is split. */
    var scene by mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    var sceneMode by mutableStateOf(com.starwright.game.ui.adaptive.SplitMode.STACKED)
}
