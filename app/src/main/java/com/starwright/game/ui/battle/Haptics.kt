package com.starwright.game.ui.battle

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import com.starwright.game.logic.Board
import com.starwright.game.logic.EnemyEvent
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.logic.WordPreview
import com.starwright.game.ui.art.wren.castImpact
import com.starwright.game.ui.art.wren.castPhases
import com.starwright.game.ui.battle.fx.EnemyTiming
import com.starwright.game.ui.battle.fx.StrikeTiming
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.takeWhile

/** A stretch of vibration: [ms] long at [amp] (0 is a rest, 255 the strongest). */
data class Buzz(val ms: Int, val amp: Int)

/** A vibration that starts [at] ms into a cast and plays its [wave] without a break. */
data class CastBuzz(val at: Float, val wave: List<Buzz>) {
    val ms get() = wave.sumOf { it.ms }
}

/**
 * How a cast feels in the hand, from the same phases the choreography draws by. Letters that land one after another each
 * get a tap, the last the firmest. A single hit gets one long push. Attacks that keep going (the drill, the beam, the
 * falling sun, the black hole) rumble for as long as they last and end on their blow.
 */
object CastHaptics {
    /** The blast at the end of the biggest casts. */
    private val BLAST = listOf(Buzz(380, 255), Buzz(180, 170), Buzz(160, 80))

    fun of(tier: Int, form: String, letters: Int): List<CastBuzz> {
        val n = letters.coerceAtLeast(1)
        val p = castPhases(tier, form)
        val rs = p[0] + p[1]; val r = p[2]; val re = rs + r
        val hit = castImpact(tier, form)
        fun gap(most: Float, room: Float) = if (n > 1) minOf(most, room / (n - 1)) else 0f
        fun single(ms: Int, amp: Int) = listOf(CastBuzz(hit, listOf(Buzz(ms, amp))))
        fun taps(first: Float, gap: Float): List<CastBuzz> = if (n > 1 && gap < 30f) {
            // Too close together to tell apart: one rumble, then the last blow.
            listOf(CastBuzz(first, listOf(Buzz(((n - 1) * gap).toInt().coerceAtLeast(1), 170), Buzz(90, 255))))
        } else List(n) { i ->
            val last = i == n - 1
            CastBuzz(first + i * gap, listOf(if (last) Buzz(90, 255) else Buzz((gap * 0.55f).toInt().coerceIn(12, 45), (150 + 15 * tier).coerceAtMost(220))))
        }
        // Letters whose flights are staggered over the release: the last lands as it ends.
        fun volley(most: Float, share: Float): List<CastBuzz> = gap(most, r * share).let { taps(re - (n - 1) * it, it) }
        fun swell(from: Int, to: Int): List<Buzz> = List(8) { Buzz((r / 8).toInt(), from + (to - from) * it / 7) }
        return when (form) {
            "line" -> volley(90f, 0.5f)
            "scoop" -> volley(110f, 0.55f)
            "bat" -> volley(100f, 0.55f)
            "arc" -> volley(110f, 0.5f)
            "ribbon" -> volley(40f, 0.3f)
            "meteor" -> taps(rs + 300, gap(90f, r - 300))
            "cut" -> taps(rs + 15, gap(70f, r * 0.9f))
            "orbit" -> single(170, 220)
            "constellation" -> single(320, 235)
            "wing" -> single(220, 240)
            "drill" -> gap(95f, p[3] - 200).toInt().coerceAtLeast(20).let { g ->
                listOf(CastBuzz(re, List(n) { listOf(Buzz(g * 11 / 20, 235), Buzz(g - g * 11 / 20, 120)) }.flatten() + Buzz(150, 255)))
            }
            "sun" -> listOf(CastBuzz(rs, swell(60, 190)), CastBuzz(hit, BLAST))
            "galaxy" -> listOf(CastBuzz(rs, swell(40, 180)), CastBuzz(hit, BLAST))
            // The beam holds, surging at each of its four pulses.
            "name" -> {
                val surge = 130; val from = rs + r * 0.04f
                val wave = ArrayList<Buzz>(); var at = from
                for (pulse in listOf(0.2f, 0.38f, 0.56f, 0.74f)) {
                    val t = rs + r * pulse
                    wave += Buzz((t - at).toInt(), 130); wave += Buzz(surge, 255); at = t + surge
                }
                listOf(CastBuzz(from, wave + Buzz((r * 0.1f).toInt(), 110)))
            }
            else -> single(300, 255)
        }
    }

    /** A word that can be cast: a firm push, or two for a word in the higher tiers. */
    fun word(tier: Int): List<Buzz> = if (tier >= 2) listOf(Buzz(55, 190), Buzz(50, 0), Buzz(110, 255)) else listOf(Buzz(80, 200))
}

/** What Wren and the board feel: blows that land, blows her defences stop, and hazards appearing or costing her. */
object HitHaptics {
    /** An ordinary blow; [hit] scales it. */
    val HIT = listOf(Buzz(130, 230), Buzz(70, 90))
    val BLOCKED = listOf(Buzz(28, 130))
    /** The white frame of a finishing blow. */
    val FINISH = listOf(Buzz(200, 255), Buzz(120, 120))
    /** A hazard's price, or an ailment coming due: two quick stings. */
    val STING = listOf(Buzz(45, 210), Buzz(45, 0), Buzz(70, 235))

    /** A blow that costs [damage] of [maxHp]: longer the more it takes, with a hard end for the worst of them. */
    fun hit(damage: Int, maxHp: Int): List<Buzz> {
        val share = (damage / maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 0.4f) / 0.4f
        return listOf(Buzz((90 + 150 * share).toInt(), (190 + 65 * share).toInt()), Buzz((50 + 90 * share).toInt(), 90))
    }

    /** [tiles] hazards settling on the board: a crackle, one tap each up to five. */
    fun hazards(tiles: Int): List<Buzz> = List(tiles.coerceIn(1, 5)) { listOf(Buzz(24, 150 + 12 * it), Buzz(46, 0)) }.flatten().dropLast(1)

    /** An enemy's blows, timed on the clock its move is drawn by. Empty when it doesn't strike at all. */
    fun of(event: EnemyEvent, maxHp: Int): List<CastBuzz> {
        val stopped = event.absorbed + event.protectedDamage > 0
        if (event.damage == 0 && !stopped) return emptyList()
        val times = EnemyTiming.hitTimes(event.move, EnemyTiming.of(event.move))
        return times.map { at -> CastBuzz(at.toFloat(), if (event.damage > 0) hit(event.damage / times.size, maxHp) else BLOCKED) }
    }

    /** How long after the move lands each ailment comes due, with the number that shows it. */
    fun ticks(event: EnemyEvent, beats: List<Beat>): List<Int> {
        val due = listOf("Scorch" to event.scorchTaken, "Venom" to event.venomTaken, "Wound" to event.woundTaken, "Hex due" to event.hexTaken).filter { it.second > 0 }
        return beats.filter { b -> b.lane == Lane.HERO && due.any { (word, _) -> b.text.startsWith("$word −") } }.map { it.startMs }
    }

    /** A word that used thorns, blight or a lure (or let one burst) stings once its own blow has faded. */
    fun cost(strike: StrikeEvent, cast: List<CastBuzz>): CastBuzz? {
        if (strike.thornDamage == 0 && strike.costSources.isEmpty()) return null
        val clear = (cast.maxOfOrNull { it.at + it.ms } ?: 0f) + 110f
        return CastBuzz(maxOf(clear, StrikeTiming.impactMs(strike) + 250f).coerceAtMost(StrikeTiming.totalMs(strike) - 60f),
            if (strike.thornDamage > 0) STING else BLOCKED)
    }

    /** How many tiles carry a hazard they didn't have on [before], wherever they sit now. A coal burning through a letter counts. */
    fun fresh(before: Board, after: Board): Int {
        val had = before.tiles.associate { it.id to it.hazard }
        return after.tiles.count { it.hazard != null && it.hazard != had[it.id] }
    }
}

/** Compose's own ticks, silenced. */
internal object NoHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/**
 * Plays [Buzz]es on the phone's vibrator. They count as game effects (media), not touch feedback: many phones have touch
 * feedback turned down or off, and the game has its own switch. Silent where there is no vibrator, or when [on] is false.
 */
internal class Buzzer(context: Context, private val on: Boolean) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    }.getOrNull()?.takeIf { it.hasVibrator() }

    /** Whether this phone can vibrate at all. */
    val works get() = vibrator != null

    fun play(wave: List<Buzz>) {
        val v = vibrator?.takeIf { on } ?: return
        val parts = wave.filter { it.ms > 0 }
        if (parts.isEmpty()) return
        val effect = VibrationEffect.createWaveform(LongArray(parts.size) { parts[it].ms.toLong() }, IntArray(parts.size) { parts[it].amp }, -1)
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
            else @Suppress("DEPRECATION") v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
        }
    }
}

@Composable
internal fun rememberBuzzer(on: Boolean = LocalTileSettings.current.vibration): Buzzer {
    val context = LocalContext.current.applicationContext
    return remember(context, on) { Buzzer(context, on) }
}

/** Buzzes as soon as the letters spell a word that can be cast. */
@Composable
internal fun WordHaptics(aim: WordPreview?) {
    val buzzer = rememberBuzzer()
    LaunchedEffect(aim?.word) {
        if (aim != null) {
            // Clear of the tick the tile itself gives.
            delay(60)
            buzzer.play(CastHaptics.word(aim.tier))
        }
    }
}

/** Plays [strike]'s vibrations as its [clock] passes them, so they keep to the drawing through any slow motion. */
@Composable
internal fun StrikeHaptics(strike: StrikeEvent?, clock: State<Float>) {
    val buzzer = rememberBuzzer()
    LaunchedEffect(strike?.id) {
        if (strike == null) return@LaunchedEffect
        val cast = CastHaptics.of(strike.tier, StrikeTiming.form(strike), strike.letters.size)
        buzzer.follow(cast + listOfNotNull(HitHaptics.cost(strike, cast)), clock)
    }
}

/** Plays each buzz as [clock] passes it. */
internal suspend fun Buzzer.follow(buzzes: List<CastBuzz>, clock: State<Float>) {
    val due = ArrayDeque(buzzes)
    snapshotFlow { clock.value }.takeWhile { due.isNotEmpty() }.collect { t ->
        var now: CastBuzz? = null
        while (due.isNotEmpty() && t >= due.first().at) now = due.removeFirst()
        now?.let { play(it.wave) }
    }
}

/** An enemy's turn in the hand: its blows as they land, then each ailment as its number shows. */
@Composable
internal fun EnemyHaptics(event: EnemyEvent?, clock: State<Float>, beats: List<Beat>, maxHp: Int) {
    val buzzer = rememberBuzzer()
    LaunchedEffect(event?.id) {
        if (event == null) return@LaunchedEffect
        val blows = HitHaptics.of(event, maxHp)
        // A move played by the debug tools never touches the board, so its hazards are felt from here.
        val tiles = event.targets.size.takeIf { event.id < 0 } ?: 0
        val crackle = if (tiles > 0) listOf(CastBuzz(EnemyTiming.of(event.move).impactMs + 200f, HitHaptics.hazards(tiles))) else emptyList()
        buzzer.follow(blows + crackle, clock)
    }
    // Skipping the turn clears the beats, and the stings still to come with them.
    LaunchedEffect(event?.id, beats) {
        if (event == null) return@LaunchedEffect
        var at = 0
        for (tick in HitHaptics.ticks(event, beats)) {
            // Clear of the blow itself.
            val start = maxOf(tick, 260)
            delay((start - at).toLong().coerceAtLeast(0)); at = start
            buzzer.play(HitHaptics.STING)
        }
    }
}

/** Hazards settling on [board], whoever put them there. [struck] holds them back until the blow they came with has passed. */
@Composable
internal fun HazardHaptics(board: Board, fight: String, struck: Boolean) {
    val buzzer = rememberBuzzer()
    val seen = remember(fight) { arrayOf(board) }
    LaunchedEffect(board) {
        val fresh = HitHaptics.fresh(seen[0], board)
        seen[0] = board
        if (fresh == 0) return@LaunchedEffect
        if (struck) delay(280)
        buzzer.play(HitHaptics.hazards(fresh))
    }
}
