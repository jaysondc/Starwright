package com.starwright.game.ui.battle

import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.logic.WordPreview
import com.starwright.game.ui.art.wren.castImpact
import com.starwright.game.ui.art.wren.castPhases
import com.starwright.game.ui.battle.fx.StrikeTiming
import kotlinx.coroutines.delay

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

/** Plays [Buzz]es on the phone's vibrator, under the system's touch feedback setting. Silent where there is none. */
internal class Buzzer(context: Context) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    }.getOrNull()?.takeIf { it.hasVibrator() }

    fun play(wave: List<Buzz>) {
        val v = vibrator ?: return
        val parts = wave.filter { it.ms > 0 }
        if (parts.isEmpty()) return
        val effect = VibrationEffect.createWaveform(LongArray(parts.size) { parts[it].ms.toLong() }, IntArray(parts.size) { parts[it].amp }, -1)
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
            else v.vibrate(effect)
        }
    }
}

@Composable
internal fun rememberBuzzer(): Buzzer {
    val context = LocalContext.current.applicationContext
    return remember(context) { Buzzer(context) }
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
        val due = ArrayDeque(CastHaptics.of(strike.tier, StrikeTiming.form(strike), strike.letters.size))
        snapshotFlow { clock.value }.collect { t ->
            var now: CastBuzz? = null
            while (due.isNotEmpty() && t >= due.first().at) now = due.removeFirst()
            now?.let { buzzer.play(it.wave) }
        }
    }
}
