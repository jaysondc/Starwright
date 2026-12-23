package com.starwright.game.ui.art.wren

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.starwright.game.ui.art.rememberFrameClock

/**
 * Wren on her own, outside battle: the whole figure standing on the bottom of the box (title, menus), or just her
 * head and scarf for portraits (dialogue, the logbook). [clip] is any of the rig's clips, looped. [talking] moves her mouth.
 */
@Composable
fun WrenFigure(modifier: Modifier = Modifier, clip: String = "composed", headOnly: Boolean = false, live: WrenLive? = null, skin: com.starwright.game.logic.StaffSkin? = null, talking: Boolean = false) {
    val clock = rememberFrameClock()
    val gfx = remember { Gfx() }
    WrenRig.ensure()
    val src = remember(clip, live, talking) {
        val base = live?.source ?: loopSource(CLIPS.getValue(clip))
        if (!talking) base else object : Source {
            override val cam = base.cam
            override fun frame(tA: Float): Frame = base.frame(tA).let { f -> Frame(f.pose.copy().apply { mouth = "chant" }, f.layers) }
        }
    }
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawIntoCanvas { c ->
            val g = gfx.on(c.nativeCanvas)
            if (headOnly) {
                val s = minOf(h, w) / 64f
                WrenRig.draw(g, w / 2, h / 2 + 76f * s, s, src, clock.value, 200f, headOnly = true)
            } else {
                val s = minOf(h / 132f, w / 96f)
                WrenRig.draw(g, w / 2 - 4f * s, h - 8f * s, s, src, clock.value, 200f, skin = skin)
            }
        }
    }
}
