package com.starwright.game.ui.battle

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.starwright.game.logic.*
import com.starwright.game.ui.art.starPath
import kotlin.math.*

/** Read on the real board even when shuffle is showing the tiles in a different order. */
data class PlateEffects(
    val pitch: Float = 112f,
    val shadows: List<Int> = emptyList(),
    val frost: Boolean = false,
    val armed: Boolean = false,
    val thaw: Boolean = false,
    val smoke: Boolean = false,
)

internal fun Board.plateEffects(p: Int, used: List<Int>, reach: Reach, smoke: Set<Int>, pitch: Float): PlateEffects {
    val near = neighbors(p)
    return PlateEffects(
        pitch = pitch,
        shadows = near.filter { tiles[it].hazard == Hazard.SHADOWED }.map {
            when (it - p) { -columns -> 0; 1 -> 90; columns -> 180; else -> 270 }
        },
        frost = p !in used && near.any { tiles[it].hazard == Hazard.RIMED },
        armed = p in reach.shattering,
        thaw = p in reach.thawing,
        smoke = p in smoke,
    )
}

internal fun wave(t: Float, seconds: Float) = sin(t * (2 * PI).toFloat() / seconds)
private fun pulse(t: Float, seconds: Float) = .5f + .5f * wave(t, seconds)
private fun rgb(hex: Int) = Color(hex or 0xff000000.toInt())
private val middle = Offset(50f, 50f)
private val square = Size(100f, 100f)
private val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))

private class Finish(top: Int, mid: Int, bottom: Int, shade: Int) {
    val base = rgb(mid)
    val lip = rgb(shade)
    val paint = Brush.radialGradient(listOf(rgb(top), base, rgb(bottom)), Offset(50f, 16f), 100f)
}

private val ivory = Finish(0xfff9e7, 0xf6ecd4, 0xe9dabe, 0xb6a47c)
private val sky = mapOf(
    StarKind.STAR to Finish(0xffe98f, 0xfbc532, 0xeda211, 0xa8650a),
    StarKind.NEBULA to Finish(0x2b2166, 0x1a1446, 0x100c2e, 0x07051a),
    StarKind.COMET to Finish(0xa2f6ff, 0x34cadf, 0x1394b3, 0x086985),
    StarKind.MOON to Finish(0x7193da, 0x3457aa, 0x162e72, 0x2f4cb4),
    StarKind.FLARE to Finish(0xffa173, 0xf43c2f, 0xc4111f, 0x7f0812),
    StarKind.HALO to Finish(0xd5f4ff, 0x6a9eac, 0x446784, 0x446784),
    StarKind.METEOR to Finish(0xc8a2ff, 0x8048ec, 0x4c1eab, 0x2d0e75),
    StarKind.AURORA to Finish(0xff86b8, 0x86f0a6, 0x9f8cff, 0x5847bf),
)
private val hazards = mapOf(
    Hazard.SHADOWED to Finish(0x24114f, 0x000000, 0x24114f, 0x05020c),
    Hazard.ROOTED to Finish(0xa6825a, 0x87653f, 0x6a4c2c, 0x44301b),
    Hazard.FROZEN to Finish(0xf2fbff, 0xc8e9fa, 0xa1d3ef, 0x5f9cc3),
    Hazard.RIMED to Finish(0xfbfdff, 0xeaf3fa, 0xd6e6f2, 0x8fa9c2),
    Hazard.THORNED to Finish(0xf6bcc7, 0xde8d9e, 0xc56d81, 0x8a3449),
    Hazard.BLIGHTED to Finish(0x6f8428, 0x4b5d1b, 0x2e3c0f, 0x1a2407),
    Hazard.LURING to Finish(0x5f2536, 0x421624, 0x2b0c17, 0x15040a),
    Hazard.DRIFTING to Finish(0x6db8e6, 0x3a87c6, 0x2563a3, 0x173f6e),
    Hazard.SMOULDERING to Finish(0x433138, 0x211e29, 0x3e3239, 0x7d2c14),
    Hazard.HEXED to Finish(0xf1e2f7, 0xd9bfe8, 0xb58ccf, 0x5f3580),
    Hazard.WILTED to Finish(0xcfcdb4, 0xaaa88c, 0x7f7e65, 0x4b4a3a),
    Hazard.WILDFIRE to Finish(0xb8401c, 0x7a1a0e, 0x4a0c0a, 0x2a0505),
)
private val rainbow = listOf(0xff86b8, 0xffb36b, 0xffe46b, 0x86f0a6, 0x6fd2ff, 0x9f8cff, 0xff86b8).map(::rgb)

private fun DrawScope.light(at: Offset, radius: Float, color: Color) {
    drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), at, radius), radius, at)
}

private fun DrawScope.outline(color: Color, width: Float, inset: Float = 1f, dashed: Boolean = false) {
    drawRoundRect(color, Offset(inset, inset), Size(100 - 2*inset, 100 - 2*inset), CornerRadius(18f-inset),
        style = Stroke(width, pathEffect = if (dashed) dash else null))
}

/** Workshop coordinates are 100 units square. Two passes sandwich the Compose text. */
internal class PlateArt(private val tile: Tile, private val settings: TileSettings, private val fx: PlateEffects) {
    private val h = tile.hazard
    private val finish = sky[tile.star] ?: hazards[h] ?: ivory
    private val drained = tile.suppressed && h != Hazard.SHADOWED
    // Rotate from the source-above case. All four cuts share the source centre.
    private val shadowDisk = if (!drained) null else Path().apply {
        val r = fx.pitch + 39f
        val y = 50f - fx.pitch
        addOval(androidx.compose.ui.geometry.Rect(50f - r, y - r, 50f + r, y + r))
    }
    val empty = drained || h == Hazard.HOLLOWED
    val lip = finish.lip
    private val still = settings.motion == TileMotion.STILL
    private val full = settings.motion == TileMotion.FULL
    private val radius = settings.diameter / 2f
    private val seed = (tile.id % 17) * .737f
    private val pips = if (tile.selectable) tile.power else 0
    private val paleDots = finish.base.luminance() < .39f && tile.star != StarKind.AURORA

    fun paint(scope: DrawScope, t: Float, front: Boolean, selected: Boolean, sketch: Boolean) = with(scope) {
        scale(size.width / 100f, size.height / 100f, Offset.Zero) {
            if (front) {
                if (h == Hazard.FROZEN) cracks()
                if (h == Hazard.ROOTED) vines(true)
                if (fx.frost) snow(t)
                contact(t)
                if (fx.thaw) outline(rgb(0xffa448).copy(alpha = .65f + .35f * pulse(t, 1.1f)), 5f)
                repeat(pips) { i ->
                    val at = Offset(if (h == Hazard.LURING) 12f + i*7f else 88f - i*7f, 90f)
                    drawCircle(if (paleDots) Color(0xaa201529) else Color(0x99ffffff), 3.3f, at)
                    drawCircle(if (paleDots) rgb(0xfff9da) else rgb(0x251a32), 2.4f, at)
                }
                if (selected || sketch) {
                    outline(Color(0xaa16091b), 3.1f, 3f, true)
                    outline(rgb(0xfff8d9), 1.6f, 3f, true)
                }
            } else {
                if (empty) {
                    drawRect(Color(0x09ffffff), size = square)
                    outline(Color(0x77cdc4ff), 1.3f)
                    if (drained) eclipse(t)
                } else {
                    drawRect(finish.paint, size = square)
                    tile.star?.let { celestial(it, if (full) t + seed else 0f) }
                }
                hazard(t, selected)
                if (tile.glow) outline(rgb(0xffb525), 5f)
                if (tile.glowBonus > 0) drawPath(starPath(12f, 50f, 8f, 3f), rgb(0xffb525))
                if (fx.smoke) smoke(t)
                drawCircle(Color(0x2d000000), radius, Offset(50f, 51.3f))
                drawCircle(rgb(0xfffbf1).copy(alpha = settings.opacity / 100f), radius, middle)
                if (h == Hazard.ROOTED) vines(false)
            }
        }
    }

    // Keep the letter clear. Motion runs from the source edge toward the recipient.
    private fun DrawScope.contact(t: Float) {
        if (fx.shadows.isEmpty() && !fx.armed && !fx.thaw && !fx.smoke && tile.glowBonus == 0) return
        val phase = (t / 1.4f) % 1f
        val fade = sin(phase * PI.toFloat())
        for (angle in fx.shadows) rotate(angle.toFloat(), middle) {
            repeat(3) { i ->
                val p = (phase + i / 3f) % 1f
                val x = 28f + i * 22f
                drawLine(rgb(0x9d73ea).copy(alpha = .8f * sin(p * PI.toFloat())),
                    Offset(x, 1f), Offset(x, 4f + 13f * p), 3f, StrokeCap.Round)
            }
        }
        if (fx.armed || fx.thaw) {
            val color = if (fx.thaw) rgb(0xffb648) else rgb(0xbef6ff)
            repeat(8) { i -> rotate(i * 45f, middle) {
                val r = if (fx.thaw) 29f + 17f * phase else 46f - 15f * phase
                drawLine(color.copy(alpha = fade), Offset(50f, 50f - r), Offset(50f, 56f - r), 3f, StrokeCap.Round)
            } }
        }
        if (fx.smoke) repeat(5) { i ->
            val p = (phase + i * .2f) % 1f
            drawCircle(rgb(0xff792d).copy(alpha = sin(p * PI.toFloat())), 2f,
                Offset(16f + i * 17f + 3f * wave(p, 1f), 3f + 22f * p))
        }
        if (tile.glowBonus > 0) {
            drawCircle(rgb(0xffbe42).copy(alpha = fade), 5f + 9f * phase, Offset(12f, 50f), style = Stroke(1.8f))
        }
    }

    private fun DrawScope.eclipse(t: Float) {
        val disk = shadowDisk ?: return
        val beat = pulse(t, 2.4f)
        for (angle in fx.shadows) rotate(angle.toFloat(), middle) {
            clipPath(disk, ClipOp.Difference) {
                drawRect(finish.base.copy(alpha = .9f - .1f * beat), size = square)
            }
            drawRect(Brush.verticalGradient(listOf(Color(0xff0e0524).copy(alpha = beat), Color.Transparent), 0f, 24f), size = square)
        }
        outline(Color(0xff12092a).copy(alpha = beat), 3f)
    }

    private fun DrawScope.celestial(kind: StarKind, t: Float) {
        when (kind) {
            StarKind.STAR -> rotate(t * 360 / 26, middle) {
                repeat(12) { i -> rotate(i * 30f, middle) {
                    drawPath(svgPath("M47 50L41 -28H59L53 50Z"), Color(0x66fff8bf))
                } }
            }
            StarKind.MOON -> {
                light(middle, 49f, Color(0x77eaf1ff))
                repeat(3) { i ->
                    val f = (t / 3.3f + i / 3f) % 1
                    drawCircle(Color.White.copy(alpha = .8f * (1 - f)), 33f + 23*f, middle, style = Stroke(1.4f))
                }
            }
            StarKind.HALO -> {
                val r = 40f + 3f * wave(t, 3f)
                drawCircle(Color(0x44cfeeff), r, middle)
                drawCircle(Color(0xe6e4ffff), r, middle, style = Stroke(1.6f))
                drawArc(Color.White, 196f, 52f, false, Offset(14f,14f), Size(72f,72f), style = Stroke(3f, cap = StrokeCap.Round))
                repeat(4) { i ->
                    val f = (t / 3f + i / 4f) % 1
                    translate(if (i % 2 == 0) 15f else 85f, 97 - 67*f) {
                        drawPath(svgPath("M-1 -4H1V-1H4V1H1V4H-1V1H-4V-1H-1Z"), Color(0xff91ffdf).copy(alpha = sin(f * PI.toFloat())))
                    }
                }
            }
            StarKind.FLARE -> light(middle, 55f, rgb(0xffd36b).copy(alpha = .45f + .5f * pulse(t, 2.4f)))
            StarKind.NEBULA -> {
                light(Offset(18f, 32f + 13*wave(t, 7f)), 54f, Color(0xffe24ce5))
                light(Offset(80f, 72f + 12*wave(t, 6f)), 48f, Color(0xff16d8cc))
                repeat(26) { i -> drawCircle(Color(0xbbffffff), .65f, Offset(i*37f % 97, i*23f % 99)) }
            }
            StarKind.AURORA -> {
                val x = 90f * wave(t, 12f)
                drawRect(Brush.linearGradient(rainbow, Offset(-55f+x, 0f), Offset(155f+x, 95f), TileMode.Repeated), size = square)
            }
            StarKind.COMET, StarKind.METEOR -> {
                val meteor = kind == StarKind.METEOR
                repeat(if (meteor) 3 else 1) { i ->
                    val f = (t / 3.2f + i * .31f) % 1
                    val at = Offset(78f + wave(t, 3.2f)*9 - 27*i, 20f + (if (meteor) 92*f else 5*wave(t, 3f)))
                    val tail = if (meteor) Offset(25f,-48f) else Offset(-65f, 55f)
                    drawLine(Brush.linearGradient(listOf(Color.White, Color.Transparent), at, at+tail), at, at+tail, if (meteor) 5f else 13f)
                    light(at, 17f, Color.White)
                    drawCircle(Color.White, if (meteor) 4f else 7f, at)
                }
            }
        }
        if (full) {
            val x = (t % 4.4f) * 55f - 76f
            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color(0x77ffffff), Color.Transparent),
                Offset(x, 0f), Offset(x+24f, 9f)), size = square)
        }
        repeat(when (kind) { StarKind.FLARE -> 9; StarKind.NEBULA -> 6; else -> 2 }) { i ->
            val angle = i * 2.4f + .8f
            val at = middle + Offset(cos(angle), sin(angle)) * 41f
            val r = (if (kind == StarKind.FLARE) 8f else 5f) * (.25f + .75f*pulse(t + i*.37f, 2.8f))
            drawPath(starPath(at.x, at.y, r, r*.33f), Color.White)
        }
    }

    private fun DrawScope.hazard(t: Float, selected: Boolean) {
        when (h) {
            Hazard.SHADOWED -> {
                drawCircle(Brush.radialGradient(listOf(Color.Black, Color(0xff0a0519), Color.Transparent), middle, 60f), 60f, middle)
                repeat(3) { i ->
                    val f = (t/2.4f + i/3f) % 1
                    drawCircle(rgb(0x996bff).copy(alpha = 1-f), 22f+43*f, middle, style = Stroke(2.2f))
                }
                outline(rgb(0x7357e8).copy(alpha = 1-pulse(t,2.4f)), 2f)
            }
            Hazard.RIMED -> repeat(4) { side -> rotate(side * 90f, middle) {
                val edge = 50-radius
                for (i in -1..1) {
                    val x = 50+i*9f
                    val tip = if (i == 0) 1f else edge*.42f
                    val y = edge+3
                    rotate(i*10f, Offset(x,y)) {
                        val shard = Path().apply { moveTo(x-5,y); lineTo(x,tip); lineTo(x+5,y); close() }
                        drawPath(shard, rgb(0x6bb9e9))
                        drawPath(shard, Color.White.copy(alpha = .5f*pulse(t, if (selected) 1.1f else 2.2f)))
                        drawPath(Path().apply { moveTo(x-5,y); lineTo(x,tip); lineTo(x,y) }, Color.White)
                        drawPath(shard, rgb(0x3475ae), style = Stroke(.85f))
                    }
                }
            } }
            Hazard.ROOTED -> repeat(12) { i ->
                translate(i * 9f, 0f) {
                    drawPath(svgPath(if (i%2==0) "M0 -4q12 22 0 52t0 60" else "M0 -4q-12 22 0 52t0 60"),
                        Color(0x88433213), style = Stroke(if (i%3==0) 4f else 1.6f))
                    leaf(0f, if (i%2==0) 77f+i%4*4 else 7f+i%5*3, i*137f)
                }
            }
            Hazard.FROZEN -> {
                drawPath(svgPath("M0 30L66 36L100 10V0H51ZM0 99L56 62L94 53L100 75L48 99Z"), Color(0x55ffffff))
                if (full) {
                    val x = (t % 5.6f)*40 - 66
                    drawRect(Brush.linearGradient(listOf(Color.Transparent, Color(0xaaffffff), Color.Transparent),
                        Offset(x,0f), Offset(x+21,6f)), size = square)
                }
            }
            Hazard.THORNED -> repeat(2) { side -> scale(if (side==0) 1f else -1f, 1f, middle) {
                repeat(3) { i ->
                    val jab = ((t+i*.35f)%2.7f)/2.7f
                    val x = 2.6f * (1-abs(jab-.78f)/.12f).coerceAtLeast(0f)
                    translate(x, 32f+i*18f) {
                        scale(if (i==1) 1.23f else 1f, 1f, Offset.Zero) {
                            drawPath(svgPath("M-6 -9C6 -6 10 -3 13 -2Q8 2 -6 9Z"), rgb(0x6d1230))
                            drawPath(svgPath("M-6 -8Q5 -5 12 -2"), rgb(0xd64f70), style = Stroke(1f))
                        }
                    }
                }
            } }
            Hazard.LURING -> {
                val level = (4-tile.hazardTurns).coerceIn(1,3)
                val s = .66f + .64f*(level-1)
                translate(86f-3*level,93f) {
                    scale(s, s*(1+.06f*wave(t,.95f)), Offset.Zero) {
                        light(Offset(0f,-11f), 23f, rgb(0xff4b2b).copy(alpha = .54f+.4f*pulse(t,1.3f)))
                        rotate(3f*wave(t,.95f), Offset.Zero) {
                            val fire = svgPath("M0 0C-8.5 0-11-7-9-13C-7.5-17.5-4-19-3.5-24C-1-21 0-18.5-.5-15.5C1.5-19 3-24 1.5-30C7-25.5 10.5-19 10.5-11.5C10.5-4.5 6 0 0 0Z")
                            drawPath(fire, rgb(0xee2a1f))
                            drawPath(fire, rgb(0x7a0a12), style = Stroke(1f))
                            scale(.66f, Offset.Zero) { drawPath(fire, rgb(0xff7a1f)) }
                            scale(.4f, Offset.Zero) { drawPath(fire, rgb(0xffe27a)) }
                        }
                    }
                }
            }
            Hazard.BLIGHTED -> repeat(8) { i ->
                val at = middle + Offset(cos(i*2.4f), sin(i*2.4f))*43f
                val f = ((t+i*.39f)%2.8f)/2.8f
                val r = (4f+i%3*2)*(.4f+f)
                val opacity = .72f*sin(PI.toFloat()*f)
                drawCircle(rgb(0x98b54a).copy(alpha = opacity),r,at)
                drawCircle(rgb(0xccdc93).copy(alpha = opacity),r*.27f,at-Offset(r*.35f,r*.35f))
            }
            Hazard.DRIFTING -> repeat(5) { i ->
                translate(-18f+13*wave(t,5.2f)*(if (i%2==0) 1 else -1), 14f+i*18) {
                    drawPath(svgPath("M-8 0q4 -3.2 8 0"+"t8 0".repeat(18)), Color(0xbbd4f3ff), style = Stroke(1.8f))
                }
            }
            Hazard.SMOULDERING -> {
                val heat = pulse(t, 1.9f)
                light(Offset(50f,91f), 53f, rgb(0xff501c).copy(alpha = .4f+.55f*heat))
                val seams = svgPath("M38 0L27 20L8 26L0 21M27 20L44 32L20 56L0 51M44 32L71 22L80 0M71 22L86 33L100 40M86 33L78 66L100 74M78 66L48 82L26 77L20 56M26 77L9 93L0 85M21 82L37 100M67 73L82 100")
                drawPath(seams, rgb(0xff4716).copy(alpha = .22f+.35f*heat), style = Stroke(5f))
                drawPath(seams, rgb(0xffb52d).copy(alpha = .38f+.58f*heat), style = Stroke(2.1f))
            }
            Hazard.HEXED -> {
                // A turning sigil round the letter, with an open eye at its foot.
                val beat = pulse(t, 2.6f)
                light(Offset(50f, 88f), 34f, rgb(0xd13b9a).copy(alpha = .25f + .35f*beat))
                rotate(if (still) 0f else t * 14f, middle) {
                    drawPath(svgPath("M50 2L91.600 74H8.400Z"), rgb(0x7a2a86).copy(alpha = .75f), style = Stroke(1.8f))
                    drawPath(svgPath("M50 98L8.400 26H91.600Z"), rgb(0x7a2a86).copy(alpha = .75f), style = Stroke(1.8f))
                }
                repeat(6) { i -> rotate(i*60f + 30f, middle) {
                    drawCircle(rgb(0xd13b9a).copy(alpha = .4f + .6f*pulse(t + i*.4f, 2.4f)), 2.6f, Offset(50f, 5f))
                } }
                // It blinks now and then.
                val lid = if ((t + seed) % 4.2f < .18f) .15f else 1f
                translate(50f, 91f) { scale(1f, lid, Offset.Zero) {
                    drawPath(svgPath("M-12 0Q0 -9 12 0Q0 9 -12 0Z"), rgb(0x2a0c33))
                    drawCircle(rgb(0xff6fc4), 3.6f, Offset.Zero)
                    drawCircle(rgb(0x2a0c33), 1.500f, Offset.Zero)
                } }
            }
            Hazard.WILTED -> {
                // Bowed stems at both sides. Open flowers shed petals; a budding tile's are still closed.
                repeat(2) { side -> scale(if (side == 0) 1f else -1f, 1f, middle) {
                    rotate(2.500f*wave(t + side, 4.6f), Offset(12f, 100f)) {
                        drawPath(svgPath("M9 102C3 82 1 50 6 42C9 36 15 37 14 44"), rgb(0x3d4327), style = Stroke(3.200f, cap = StrokeCap.Round))
                        translate(14f, 43f) {
                            val open = if (tile.budding) .45f else 1f
                            for (a in listOf(-34f, 0f, 34f)) rotate(a*open, Offset.Zero) {
                                drawPath(svgPath("M0 0Q-6 9 0 17Q6 9 0 0Z"), rgb(if (tile.budding) 0x8c8f58 else 0x7d4a63))
                                drawPath(svgPath("M0 0Q-6 9 0 17Q6 9 0 0Z"), rgb(0x35202e), style = Stroke(.9f))
                            }
                        }
                        leaf(5f, 74f, 40f)
                    }
                } }
                if (!tile.budding) repeat(5) { i ->
                    val f = (t/4.400f + i*.2f) % 1
                    translate(12f + (i*41 % 78) + 7f*wave(t + i, 2.7f), 8f + 90f*f) {
                        rotate(t*50f + i*70f, Offset.Zero) {
                            drawPath(svgPath("M0 0Q5 -4 9 0Q5 4 0 0Z"), rgb(0x7d4a63).copy(alpha = .9f*sin(PI.toFloat()*f)))
                        }
                    }
                }
            }
            Hazard.WILDFIRE -> {
                // Tall tongues climb both edges and the floor; gold hearts, never a coal's cracks.
                light(Offset(50f, 100f), 70f, rgb(0xffb52d).copy(alpha = .4f + .3f*pulse(t, .9f)))
                repeat(9) { i ->
                    val x = 4f + i*11.500f
                    val edge = abs(i - 4) / 4f
                    val tall = (.75f + 1.500f*edge) * (.82f + .18f*wave(t + i*.61f, .7f + i%3*.17f))
                    translate(x, 102f) { scale(1.150f, tall, Offset.Zero) {
                        rotate(5f*wave(t + i*.3f, .9f), Offset.Zero) {
                            drawPath(svgPath("M0 0C-9 -2 -9 -12 -4 -19C-3 -14 -1 -14 1 -25C7 -17 9 -4 0 0Z"), rgb(0xff5a1c))
                            drawPath(svgPath("M0 0C-5 -1 -5 -8 -2 -12C-1 -9 0 -9 1 -16C4 -10 5 -2 0 0Z"), rgb(0xffd75a))
                        }
                    } }
                }
                repeat(6) { i ->
                    val f = (t/1.500f + i/6f) % 1
                    drawCircle(rgb(0xffe08a).copy(alpha = 1 - f), 1.900f, Offset(10f + i*16f + 5f*wave(t + i, .8f), 92f - 88f*f))
                }
            }
            Hazard.HOLLOWED, null -> Unit
        }
    }

    private fun DrawScope.smoke(t: Float) {
        repeat(10) { i ->
            val f = (t/3.6f + i*.1f) % 1
            val x = 10f + (i*37 % 80) + wave(f,1f)*6
            val y = 30f + (i*43 % 75) - f*46
            scale(1f,1.8f,Offset(x,y)) {
                light(Offset(x,y), 7f+f*7, rgb(0x514953).copy(alpha = .63f*sin(PI.toFloat()*f)))
            }
        }
    }

    private fun DrawScope.snow(t: Float) {
        repeat(5) { i ->
            val angle = .12f + i*1.25664f
            val at = middle + Offset(cos(angle),sin(angle))*39f
            val f = (t/(if (fx.armed) 2.6f else 3.5f) + i*.2f) % 1
            val a = if (still) .85f else min(1f, sin(PI.toFloat()*f)*1.35f)
            translate(at.x,at.y) {
                scale(a.coerceAtLeast(.05f), Offset.Zero) {
                    repeat(6) { j -> rotate(60f*j,Offset.Zero) {
                        val arm = svgPath("M0 0V-6M-2 -5L0 -3L2 -5")
                        drawPath(arm,rgb(0x205a96).copy(alpha = .65f*a),style = Stroke(2.4f))
                        drawPath(arm,Color.White.copy(alpha = a),style = Stroke(1.4f))
                    } }
                }
            }
        }
    }

    private fun DrawScope.cracks() {
        val fracture = svgPath("M66 36L77 25L89 20L108 12M66 36L83 44L95 55L110 61M66 36L58 51L51 64L45 81L41 106M66 36L52 32L37 34L21 26L-6 24M66 36L64 21L68 7L66 -6M51 64L35 72L25 87L17 106M83 44L93 34M37 34L30 46L17 52L-6 60")
        drawPath(fracture, Color(0xbb3475ae), style = Stroke(2.5f))
        translate(.9f,.65f) { drawPath(fracture,Color.White, style = Stroke(1.7f)) }
    }

    private fun DrawScope.leaf(x: Float, y: Float, angle: Float) = translate(x,y) {
        rotate(angle, Offset.Zero) {
            val leaf = svgPath("M0 0Q5 -7 10 0Q5 7 0 0")
            drawPath(leaf,rgb(0x61ad46))
            drawPath(leaf,rgb(0x1b4614),style = Stroke(.8f))
        }
    }

    private fun DrawScope.vines(front: Boolean) {
        fun strands() {
            for (strand in roots) {
                drawPath(strand,rgb(0x163c11),style = Stroke(3.9f))
                drawPath(strand,rgb(0x2f7d29),style = Stroke(2.5f))
                drawPath(strand,rgb(0xa3de78),style = Stroke(.8f))
            }
        }
        if (front) {
            clipRect(0f,0f,44f,100f) { strands() }
            clipRect(58f,0f,100f,100f) { strands() }
            leaf(25f,35f,215f)
            leaf(75f,33f,-40f)
        } else strands()
    }
}

private val roots = List(4) { n ->
    Path().apply {
        for (step in 0..80) {
            val f = step / 80f
            val x = -3f + f*106
            val y = (if (n < 2) 88f - 72*f else 14f + 76*f) + (if (n%2==0) 2.5f else -2.5f)*wave(f,.2f)
            if (step == 0) moveTo(x,y) else lineTo(x,y)
        }
    }
}
