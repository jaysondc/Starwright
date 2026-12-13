package com.starwright.game.ui.art

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis

/** One clock for the app's animations, in ms since it started (kept small so floats stay precise). */
object AnimClock {
    private val epoch = SystemClock.uptimeMillis()
    fun now(): Float = (SystemClock.uptimeMillis() - epoch).toFloat()
}

/** [AnimClock] as state that ticks every frame while composed. */
@Composable
fun rememberFrameClock(): State<Float> {
    val t = remember { mutableFloatStateOf(AnimClock.now()) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { t.floatValue = AnimClock.now() } }
    return t
}
