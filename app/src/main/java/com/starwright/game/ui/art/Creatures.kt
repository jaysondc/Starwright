package com.starwright.game.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.Role
import com.starwright.game.ui.art.svg.CreatureAction
import com.starwright.game.ui.art.svg.SvgArt
import com.starwright.game.ui.art.svg.SvgDoc

/** The handoff uses stable encounter ids, including alternate routes and companions. */
@Composable
fun rememberCreature(enemy: EnemyDef): SvgDoc? {
    val ctx = LocalContext.current
    return remember(enemy.id) { SvgArt.load(ctx, "creatures/${enemy.id}.svg") }
}

/** Rank scaling and shadows are in the SVG. Align all ranks on the same baseline. */
fun DrawScope.drawCreature(doc: SvgDoc?, enemy: EnemyDef, timeMs: Float, phaseT: Float, stage: Int = 0,
    action: CreatureAction? = null, battleScale: Float? = null) {
    if (doc == null) { drawEnemy(enemy.look, phaseT, enemy.role == Role.ELITE, stage); return }
    val box = doc.viewBox
    val s = battleScale ?: minOf(size.width / box.width(), size.height / box.height())
    val ox = size.width / 2 - (if (battleScale != null) 100f else box.centerX()) * s
    val oy = size.height - (if (battleScale != null) 186f else box.bottom) * s
    drawIntoCanvas { c ->
        val n = c.nativeCanvas
        val save = n.save()
        n.translate(ox, oy); n.scale(s, s)
        // Keep the two finale phase changes visible in dialogue as well as on stage.
        finaleTint(enemy, stage)?.let { n.saveLayer(null, it) }
        SvgArt.draw(n, doc, timeMs, action = action, stage = stage)
        n.restoreToCount(save)
    }
}

/** The colour a finale turns in its later phases, if it does. */
internal fun finaleTint(enemy: EnemyDef, stage: Int) = if (stage > 0) finaleTints[enemy.id] else null

private val finaleTints by lazy {
    fun tint(red: Float, green: Float, blue: Float) = android.graphics.Paint().apply {
        colorFilter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix().apply {
            setScale(red, green, blue, 1f)
        })
    }
    mapOf("dusk_warden" to tint(.62f, .78f, 1.25f), "night_mother" to tint(1.2f, .72f, 1.12f))
}

/** A creature portrait as a composable (bestiary, map, cards). */
@Composable
fun CreaturePortrait(enemy: EnemyDef, modifier: Modifier = Modifier) {
    val doc = rememberCreature(enemy)
    val clock = rememberFrameClock()
    val t = rememberIdlePhase()
    Canvas(modifier) { drawCreature(doc, enemy, clock.value, t) }
}
