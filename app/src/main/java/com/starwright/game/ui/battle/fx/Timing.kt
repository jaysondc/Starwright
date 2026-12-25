package com.starwright.game.ui.battle.fx

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.StrikeEvent

/**
 * How long each part of a word attack takes. Shared by the ViewModel (to sequence turns)
 * and the effects layer (to draw them), so they always agree.
 */
object StrikeTiming {
    const val ECHO_MS = 650

    /** Which of its tier's three choreographies the strike plays (fixed by its id). */
    fun form(event: StrikeEvent): String = com.starwright.game.ui.art.wren.pickForm(event.tier, event.id)

    /** The cast's gather, charge, release and impact phases (ms), from the attack board. */
    fun phases(event: StrikeEvent): FloatArray = com.starwright.game.ui.art.wren.castPhases(event.tier, form(event))

    /** When the word's main hit lands on the enemy: usually as the release ends (see [com.starwright.game.ui.art.wren.castImpact]). */
    fun impactMs(event: StrikeEvent): Int = com.starwright.game.ui.art.wren.castImpact(event.tier, form(event)).toInt()

    /** When the cast itself is over, its impact phase played out. */
    private fun castEndMs(event: StrikeEvent): Int = maxOf(phases(event).sum().toInt(), impactMs(event) + 450)

    /** Every letter lands with the impact now that the letters fly together. */
    @Suppress("UNUSED_PARAMETER")
    fun arrivalMs(event: StrikeEvent, index: Int) = impactMs(event)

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

    /** How long a celestial tile's signature (Star's second sun, Comet's ice and the rest) plays after the impact. */
    const val SIGNATURE_MS = 1350

    /**
     * The whole strike, from the gather until the last effect is over. One kind of star plays its signature with the
     * impact; two or more play their fusions one after another ([StarBeats]), which takes longer.
     */
    fun slowMs(event: StrikeEvent) = if (event.grade != null) 390 else 0

    fun totalMs(event: StrikeEvent): Int {
        val kinds = StarBeats.kinds(event).size
        val base = maxOf(
            if (event.wardGained + event.healed + event.thornDamage > 0) impactMs(event) + 1250 else 0,
            castEndMs(event) + event.echoes.size * ECHO_MS,
            if (kinds == 1) impactMs(event) + SIGNATURE_MS else 0,
            StarBeats.endMs(event),
        )
        // A graded finish holds the moment long enough to read its name.
        return if (event.grade != null) maxOf(base, impactMs(event) + GRADE_DELAY_MS + GRADE_MS) + slowMs(event) else maxOf(base, impactMs(event) + 650)
    }
}

/** Letters with their own flourish when they fly. */
object Letters4 {
    private val bespoke = setOf('Z', 'X', 'Q', 'J', 'K', 'V', 'W', 'F', 'Y')
    fun isBespoke(c: Char) = c in bespoke
}

/** When an enemy move lands, and when its animation is over. */
data class EnemyTiming(val impactMs: Int, val totalMs: Int) {
    val windupMs get() = impactMs * 5 / 4
    val durationMs get() = windupMs + maxOf(1250, (totalMs - impactMs) * 3 / 2)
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
    var heroDx by mutableStateOf(0f)
    var speakerDx by mutableStateOf(0f)
    var enemy by mutableStateOf(Offset.Zero)
    var enemySize by mutableStateOf(0f)
    var hero by mutableStateOf(Offset.Zero)
    var heroSize by mutableStateOf(0f)
    /** Where the battle scene (combatants, names and health) sits on screen, and how the screen is split. */
    var scene by mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    /** The stage's own top on screen (under any header), so effects in the sky stay clear of the health bars. */
    var stageTop = 0f
    /** Where Wren and the foe stand on screen and how many pixels their units are, for a finisher to start and end on. */
    var spot: Spot? = null
    class Spot(val heroX: Float, val foeX: Float, val ground: Float, val scale: Float, val foeUnit: Float)
    var sceneMode by mutableStateOf(com.starwright.game.ui.adaptive.SplitMode.STACKED)
}
