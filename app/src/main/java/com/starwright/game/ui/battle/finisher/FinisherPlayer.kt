package com.starwright.game.ui.battle.finisher

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.ui.art.finaleTint
import com.starwright.game.ui.art.svg.SvgArt
import com.starwright.game.ui.battle.Buzz
import com.starwright.game.ui.battle.CastBuzz
import com.starwright.game.ui.battle.follow
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.battle.fx.newStarAt
import com.starwright.game.ui.battle.fx.starColor
import com.starwright.game.ui.battle.rememberBuzzer
import com.starwright.game.ui.battle.rememberSceneClock
import androidx.compose.ui.graphics.toArgb

/** A finisher on screen: the word that earned it, its strength, and whether the foe is let go rather than struck down. */
data class FinisherShow(val strike: StrikeEvent, val tier: Int, val gentle: Boolean) {
    /** A Supernova plays in full. */
    val skippable get() = tier < 5
}

object Finishers {
    /** How long each strength's finisher runs and when its blow lands, in ms on screen. */
    data class Length(val hitMs: Int, val totalMs: Int)

    /** With animations off in system settings one still frame stands in, for this long. */
    const val STILL_MS = 1500

    private val lengths = HashMap<Pair<Int, Boolean>, Length>()
    fun length(tier: Int, gentle: Boolean): Length = lengths.getOrPut(tier to gentle) {
        val kit = Kit(List(5) { "A" }, gentle); val f = kit.finisher(tier); val clock = kit.clockOf(f)
        Length(clock.whenAt(f.impact.t).toInt(), clock.total.toInt())
    }
}

internal fun Kit.finisher(tier: Int): Finisher = when (tier) {
    0 -> plain(); 1 -> bright(); 2 -> brilliant(); 3 -> radiant(); 4 -> stellar(); else -> supernova()
}

/** What the hand feels: a thump for each stop on the clock, and the blow itself longest and hardest. */
internal fun feelOf(f: Finisher, kit: Kit): List<CastBuzz> {
    val clock = kit.clockOf(f); val big = f.tier >= 3
    if (kit.gentle) return listOf(CastBuzz(clock.whenAt(f.impact.t).toFloat(), listOf(Buzz(260, 70), Buzz(420, 110), Buzz(300, 50))))
    val stops = f.hits.map { h ->
        val at = clock.whenAt(h.t).toFloat()
        // The frame's punch, then the blast as the clock comes free.
        if (h.frame != null) CastBuzz(at, listOf(Buzz(150, 255), Buzz((h.freeze + h.slow * 0.8 - 150).toInt().coerceAtLeast(60), 45), Buzz(if (big) 520 else 300, 255), Buzz(if (big) 420 else 200, 110)))
        else CastBuzz(at, listOf(Buzz(70, 230)))
    }
    return (stops + f.taps.map { CastBuzz(clock.whenAt(it).toFloat(), listOf(Buzz(55, 235))) }).sortedBy { it.at }
}

/** The foe drawn once, large enough for the impact frame. */
private fun picture(ctx: android.content.Context, foe: EnemyDef, stage: Int): FoeArt {
    val doc = SvgArt.load(ctx, "creatures/${foe.id}.svg"); val u = FoeArt.PER_UNIT
    val b = Bitmap.createBitmap((FoeArt.WIDE * u).toInt(), (FoeArt.TALL * u).toInt(), Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(b); c.scale(u.toFloat(), u.toFloat()); c.translate((FoeArt.LEFT - 100).toFloat(), (FoeArt.TOP - 186).toFloat())
    val tint = finaleTint(foe, stage); if (tint != null) c.saveLayer(null, tint)
    SvgArt.draw(c, doc, 0f, stage = stage); if (tint != null) c.restore()
    return FoeArt.of(b)
}

/** Plays [show] over the whole screen, starting and ending lined up with the battle under it. */
@Composable
internal fun FinisherLayer(show: FinisherShow, foe: EnemyDef, stage: Int, anchors: FxAnchors, onSkip: () -> Unit) {
    val ctx = LocalContext.current; val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) { if (show.skippable) onSkip() }) {
        val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val k = minOf(size.width / W, size.height / H).toFloat(); val ox = (size.width - W.toFloat() * k) / 2; val oy = (size.height - H.toFloat() * k) / 2
        val art = remember(foe.id, stage) { picture(ctx, foe, stage) }
        val kit = remember(show, size) {
            fun at(o: Offset) = P2((o.x - ox) / k.toDouble(), (o.y - oy) / k.toDouble())
            val s = anchors.spot; val gap = anchors.slots[1]?.let { b -> anchors.slots[0]?.let { a -> (b - a).getDistance() } } ?: (78.6f * k)
            val spot = if (s == null) BattleSpot() else {
                val hero = at(Offset(s.heroX, s.ground)); val star = with(density) { newStarAt(anchors) }
                BattleSpot(hero.v0, hero.v1, s.scale / k.toDouble(), at(Offset(s.foeX, s.ground)).v0, s.foeUnit / k.toDouble(),
                    show.strike.letters.mapNotNull { anchors.tiles[it.tileId] }.takeIf { it.size == show.strike.letters.size }?.map { at(it) } ?: emptyList(),
                    gap * 0.87 / k, at(star), with(density) { 16.dp.toPx() * 1.5 } / k)
            }
            val grade = show.strike.grade?.let { Kit.Grade(if (it.ordinal >= 2) "DECIMATED" else "VANQUISHED", "overkill ✦ ${it.star.label.lowercase()} tile forged", starColor(it.star).toArgb()) }
            Kit(show.strike.letters.map { it.face }, show.gentle, art, spot, RectF(-ox / k, -oy / k, (size.width - ox) / k, (size.height - oy) / k), grade)
        }
        val finisher = remember(kit) { kit.finisher(show.tier) }
        val pen = remember(kit) { Pen(kit.box!!) }
        val clock = rememberSceneClock(show, still = remember(finisher) { (kit.clockOf(finisher).whenAt(finisher.impact.t) + 60).toFloat() })
        val buzzer = rememberBuzzer()
        LaunchedEffect(show) { buzzer.follow(feelOf(finisher, kit), clock) }
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value.toDouble()
            drawIntoCanvas { c ->
                val n = c.nativeCanvas; val count = n.save()
                n.translate(ox, oy); n.scale(k, k)
                kit.render(n, pen, finisher, t)
                n.restoreToCount(count)
            }
        }
    }
}
