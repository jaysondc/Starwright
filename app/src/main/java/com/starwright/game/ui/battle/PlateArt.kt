package com.starwright.game.ui.battle

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.starwright.game.logic.*
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.theme.Palette
import kotlin.math.sin

/** Work in a 100-unit square so the same inlays scale down to the victory rows. */
internal fun DrawScope.drawInlay(tile: Tile, phase: Float, sketch: Boolean) {
    val w = size.width
    val h = size.height
    val wave = sin(phase * 6.283f + tile.id % 7)
    val pulse = .7f + .25f * wave
    scale(w/100, h/100, pivot = Offset.Zero) {
        if (tile.glow) {
            val gold = Color(0xFFFFB525)
            drawCircle(Brush.radialGradient(listOf(Color.Transparent, gold.copy(alpha = .55f)), Offset(50f,50f),47f),47f,Offset(50f,50f))
            rotate(12f * wave, Offset(50f,50f)) {
                repeat(12) { i ->
                    rotate(i*30f, Offset(50f,50f)) {
                        drawPath(svgPath("M46 15L50 4L54 15L50 21Z"), gold.copy(alpha = pulse))
                    }
                }
            }
        }
        if (tile.glowBonus > 0) {
            drawCircle(Color(0xFF9C5516),8f,Offset(14f,50f))
            drawPath(starPath(14f,50f,7f+pulse,3f),Palette.GoldPale)
        }
        if (tile.suppressed) {
            drawPath(svgPath("M0 0H100V53Q83 31 70 38T41 26T0 43Z M0 68Q20 55 44 75T100 58V100H0Z"),
                Color(0xAA373060))
            repeat(4) { i ->
                translate(0f, i * 8f + wave * 2) {
                    drawPath(svgPath("M0 14Q24 -2 50 14T100 14"), Color(0x887C75AE), style = Stroke(3f))
                }
            }
        }
        tile.star?.let { kind ->
            val tint = if (tile.shining != null) starTint(kind) else Color(0xFF948BB0)
            val at = Offset(78f,22f)
            // Raised enamel inset, with a moving highlight on the active material.
            drawCircle(Color(0xFF89552D),16f,at)
            drawCircle(Color(0xFF232442),14f,at)
            val (glyph, solid) = starGlyph(kind)
            val dy = if (tile.shining == null) 0f else wave * 1.6f
            drawGlyph16(glyph,solid,tint,Offset(67f,11f+dy),22f)
            if (tile.shining != null) {
                drawCircle(Color.White.copy(alpha=pulse),2f,Offset(70f+3*wave,11f))
                drawPath(svgPath("M4 77Q20 65 28 78T66 86L53 99H4Z"),tint.copy(alpha=.45f))
            } else drawLine(Palette.Rose,Offset(66f,34f),Offset(90f,10f),3f)
        }
        val haze = Color(0xFFA79ACF)
        when (tile.hazard) {
            Hazard.HOLLOWED -> {
                drawCircle(Color(0xFF14142F),30f,Offset(50f,50f))
                drawCircle(haze.copy(alpha=pulse),32f+wave*2,Offset(50f,50f),style=Stroke(2f))
            }
            Hazard.SHADOWED -> repeat(4) { i ->
                rotate(i * 90f,Offset(50f,50f)) {
                    translate(0f,wave*3) {
                        drawPath(svgPath("M8 0Q31 18 39 11Q54 4 59 28Q66 10 95 0Z"),Color(0xDD14132F))
                    }
                }
            }
            Hazard.ROOTED -> translate(0f,wave*2) {
                drawPath(svgPath("M15 77Q8 55 26 55Q31 68 15 77M15 77Q35 64 39 78Q27 89 15 77"),Palette.Mint)
            }
            Hazard.BLIGHTED -> repeat(3) { i ->
                drawCircle(Color(0xFFA4C452).copy(alpha=pulse),4f+i,Offset(11f+i*9,81f-i*10-wave*4))
            }
            Hazard.FROZEN -> drawPath(svgPath("M5 40L23 16L77 6L96 38L75 20L31 31L11 77Z"),
                Color.White.copy(alpha=.28f+.2f*wave))
            Hazard.RIMED -> drawPath(starPath(16f,79f,7f+wave*3,2f),Color.White)
            Hazard.THORNED -> drawPath(svgPath("M7 47L24 53L7 57Z"),Palette.Rose.copy(alpha=pulse))
            Hazard.LURING -> drawCircle(Color(0xFFE04678).copy(alpha=pulse),4f,Offset(50f,14f+wave*3))
            Hazard.DRIFTING -> translate(wave*5,0f) {
                drawPath(svgPath("M14 77Q26 69 38 77T62 77L55 71M62 77L54 83"),Palette.Drift,style=Stroke(3f))
            }
            null -> Unit
        }
        if (tile.resistant) {
            // A wax seal with a closed padlock, separate from the countdown and star.
            drawPath(svgPath("M36 0H64V21L50 29L36 21Z"), Color(0xFF902643))
            drawPath(svgPath("M45 12V9A5 5 0 0 1 55 9V12"),Palette.GoldPale,style=Stroke(2.5f))
            drawPath(svgPath("M43 12H57V21H43Z"),Palette.GoldPale)
        }
        if (sketch) drawCircle(Palette.Night.copy(alpha=.52f),26f,Offset(50f,50f))
    }
}
