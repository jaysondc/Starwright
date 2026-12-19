package com.starwright.game.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.EnemyLook
import com.starwright.game.logic.Role
import com.starwright.game.ui.art.svg.SvgArt
import com.starwright.game.ui.art.svg.SvgDoc
import com.starwright.game.ui.theme.Palette

/**
 * The redesigned creature portraits (from the menus canvas), for the enemies that have one. Others keep their
 * drawing from [drawEnemy] until they're redrawn.
 */
object Creatures {
    fun asset(look: EnemyLook, id: String? = null): String? =
        if (id in com.starwright.game.logic.DuskRoutes.portraits || id in com.starwright.game.logic.LateRoutes.portraits) id else when (look) {
        EnemyLook.WISP -> "gloomwisp"
        EnemyLook.MOTH -> "murkmoth"
        EnemyLook.LURKER -> "brinelurker"
        EnemyLook.OWL -> "rustowl"
        EnemyLook.JACKAL -> "cinderjackal"
        EnemyLook.KING -> "lamplessking"
        EnemyLook.REEDLING -> if (id == "mossling") null else "reedling"
        EnemyLook.BOG_LANTERN -> "boglantern"
        EnemyLook.MIRE_TOAD -> if (id == "old_snapjaw") "snapjaw" else "miretoad"
        EnemyLook.MARSH_MOTHER -> "marshmother"
        EnemyLook.POCKET_IMP -> "pocketimp"
        EnemyLook.WAX_WRAITH -> "waxwraith"
        else -> null
    }

    fun has(enemy: EnemyDef) = asset(enemy.look, enemy.id) != null
}

/** The creature's portrait document, or null when it has none yet. */
@Composable
fun rememberCreature(enemy: EnemyDef): SvgDoc? {
    val ctx = LocalContext.current
    return remember(enemy.id) { Creatures.asset(enemy.look, enemy.id)?.let { SvgArt.load(ctx, "creatures/$it.svg") } }
}

/**
 * Draws a creature portrait (120-unit viewBox) fitted to this scope, standing on its bottom edge. Elites carry a rose
 * aura. Falls back to the old drawing when there's no portrait.
 */
fun DrawScope.drawCreature(doc: SvgDoc?, enemy: EnemyDef, timeMs: Float, phaseT: Float, stage: Int = 0) {
    val elite = enemy.role == Role.ELITE
    if (doc == null) { drawEnemy(enemy.look, phaseT, elite, stage); return }
    val s = minOf(size.width, size.height) / 120f
    val ox = (size.width - 120f * s) / 2
    val oy = size.height - 120f * s
    if (elite) drawCircle(
        Brush.radialGradient(listOf(Palette.Rose.copy(alpha = 0.35f), Color.Transparent), center = Offset(size.width / 2, oy + 64f * s), radius = 62f * s),
        radius = 62f * s, center = Offset(size.width / 2, oy + 64f * s),
    )
    drawIntoCanvas { c ->
        val n = c.nativeCanvas
        val save = n.save()
        n.translate(ox, oy); n.scale(s, s)
        SvgArt.draw(n, doc, timeMs)
        n.restoreToCount(save)
    }
}

/** A creature portrait as a composable (bestiary, map, cards). */
@Composable
fun CreaturePortrait(enemy: EnemyDef, modifier: Modifier = Modifier) {
    val doc = rememberCreature(enemy)
    val clock = rememberFrameClock()
    val t = rememberIdlePhase()
    Canvas(modifier) { drawCreature(doc, enemy, clock.value, t) }
}
