package com.starwright.game.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.starwright.game.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Act II, Midnight: original vector drawings in the same hand as Act I, sized to whatever box they're given.

private const val TAU = (2 * PI).toFloat()

private fun mix(a: Float, b: Float, f: Float) = a + (b - a) * f

private val SIDES = listOf(-1f, 1f)

/** A pair of round eyes with pupils. */
private fun DrawScope.eyePair(c: Offset, gap: Float, r: Float, white: Color, pupil: Color, look: Float = 0f) {
    for (side in SIDES) {
        val e = Offset(c.x + side * gap, c.y)
        drawCircle(white, radius = r, center = e)
        drawCircle(pupil, radius = r * 0.5f, center = e + Offset(look * r * 0.4f, r * 0.1f))
    }
}

// ---- Chapter 11: The Deepwood -------------------------------------------------------------------

/** A bat with slow, silent wingbeats and one claw raised to its lips. The elite (the Hush Matron) is larger and silver-crested. */
internal fun DrawScope.drawHushBat(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val flap = sin(t * TAU * 2)
    val bob = sin(t * TAU) * h * 0.03f
    val fur = if (elite) listOf(Color(0xFF6E5E90), Color(0xFF2A2240)) else listOf(Color(0xFF4A4470), Color(0xFF1E1A34))
    val membrane = if (elite) Color(0xFF8A6A9A) else Color(0xFF5A4E80)
    val k = if (elite) 1.12f else 1f
    translate(top = bob) {
        val c = Offset(w * 0.5f, h * 0.48f)
        for (side in SIDES) {
            val tipY = c.y - h * (0.12f + 0.14f * flap) * k
            val wing = Path().apply {
                moveTo(c.x + side * w * 0.08f, c.y - h * 0.06f)
                lineTo(c.x + side * w * 0.45f * k, tipY)
                quadraticTo(c.x + side * w * 0.4f * k, c.y + h * 0.04f, c.x + side * w * 0.31f * k, c.y + h * 0.08f)
                quadraticTo(c.x + side * w * 0.25f * k, c.y + h * 0.02f, c.x + side * w * 0.19f * k, c.y + h * 0.1f)
                quadraticTo(c.x + side * w * 0.14f, c.y + h * 0.04f, c.x + side * w * 0.08f, c.y + h * 0.09f)
                close()
            }
            drawPath(wing, membrane)
            for (f in 0..2) {
                drawLine(fur[1], Offset(c.x + side * w * 0.08f, c.y - h * 0.05f),
                    Offset(c.x + side * w * (0.31f + f * 0.07f) * k, mix(c.y + h * 0.08f, tipY, f / 2f)), strokeWidth = w * 0.012f)
            }
        }
        drawOval(Brush.verticalGradient(fur, startY = c.y - h * 0.14f, endY = c.y + h * 0.2f), topLeft = Offset(c.x - w * 0.1f, c.y - h * 0.12f), size = Size(w * 0.2f, h * 0.32f))
        val head = Offset(c.x, c.y - h * 0.14f)
        for (side in SIDES) {
            drawPath(Path().apply {
                moveTo(head.x + side * w * 0.03f, head.y - h * 0.04f); lineTo(head.x + side * w * 0.1f, head.y - h * 0.18f); lineTo(head.x + side * w * 0.1f, head.y - h * 0.01f); close()
            }, fur[0])
        }
        drawCircle(fur[0], radius = w * 0.075f, center = head)
        // sleepy, half-lidded eyes
        for (side in SIDES) {
            val e = head + Offset(side * w * 0.03f, -h * 0.004f)
            drawCircle(Color(0xFFE8E0FF), radius = w * 0.019f, center = e)
            drawRect(fur[0], topLeft = e + Offset(-w * 0.022f, -w * 0.024f), size = Size(w * 0.044f, w * 0.022f))
        }
        // a claw raised to its lips: shh
        drawLine(fur[0], head + Offset(w * 0.07f, h * 0.13f), head + Offset(w * 0.006f, h * 0.035f), strokeWidth = w * 0.024f, cap = StrokeCap.Round)
        if (elite) drawPath(starPath(head.x, head.y - h * 0.09f, w * 0.035f, w * 0.014f), Color(0xFFDDE6FF))
    }
}

/** A tall grey heron in black water, neck curved, spear of a beak ready. */
internal fun DrawScope.drawNightHeron(t: Float) {
    val w = size.width; val h = size.height
    val dip = (sin(t * TAU) * 0.5f + 0.5f) * h * 0.03f
    // water and ripples
    drawOval(Color(0xFF1A2A40).copy(alpha = 0.8f), topLeft = Offset(w * 0.14f, h * 0.82f), size = Size(w * 0.72f, h * 0.1f))
    for (r in 0..1) {
        val q = (t + r * 0.5f) % 1f
        drawOval(Color(0xFF8AB0D8).copy(alpha = 0.5f * (1 - q)), topLeft = Offset(w * (0.42f - q * 0.2f), h * (0.85f - q * 0.02f)), size = Size(w * (0.16f + q * 0.4f), h * (0.04f + q * 0.03f)), style = Stroke(width = w * 0.008f))
    }
    // legs
    for (x in listOf(0.48f, 0.56f)) drawLine(Color(0xFFB8A060), Offset(w * x, h * 0.6f), Offset(w * x, h * 0.86f), strokeWidth = w * 0.016f)
    // body and folded wing
    drawOval(Brush.verticalGradient(listOf(Color(0xFFB8C0D0), Color(0xFF5A6478)), startY = h * 0.38f, endY = h * 0.66f), topLeft = Offset(w * 0.38f, h * 0.4f), size = Size(w * 0.34f, h * 0.24f))
    drawPath(Path().apply { moveTo(w * 0.52f, h * 0.44f); quadraticTo(w * 0.8f, h * 0.5f, w * 0.84f, h * 0.66f); quadraticTo(w * 0.66f, h * 0.6f, w * 0.5f, h * 0.58f); close() }, Color(0xFF6A7488))
    // S-neck up to the head
    translate(top = dip) {
        val neck = Path().apply { moveTo(w * 0.44f, h * 0.46f); cubicTo(w * 0.3f, h * 0.38f, w * 0.46f, h * 0.28f, w * 0.38f, h * 0.2f) }
        drawPath(neck, Color(0xFFC8D0DC), style = Stroke(width = w * 0.05f, cap = StrokeCap.Round))
        drawCircle(Color(0xFFD0D8E4), radius = w * 0.055f, center = Offset(w * 0.38f, h * 0.18f))
        drawLine(Color(0xFF2A3040), Offset(w * 0.4f, h * 0.13f), Offset(w * 0.5f, h * 0.1f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * 0.34f, h * 0.17f); lineTo(w * 0.12f, h * 0.22f); lineTo(w * 0.34f, h * 0.2f); close() }, Color(0xFFE8C860))
        drawCircle(Color(0xFFFF5A4A), radius = w * 0.014f, center = Offset(w * 0.37f, h * 0.17f))
    }
}

/** A knight of woven briars, leaves in its visor and a thorn sword. The elite (Sir Thistle) wears a purple thistle crest. */
internal fun DrawScope.drawBrambleKnight(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val sway = sin(t * TAU) * 2f
    val vine = if (elite) listOf(Color(0xFF6E8A4A), Color(0xFF2E3E22)) else listOf(Color(0xFF4E7A3E), Color(0xFF223A1E))
    rotate(sway, pivot = Offset(w * 0.5f, h * 0.9f)) {
        // legs, body, arms
        for (side in SIDES) drawRoundRect(vine[1], topLeft = Offset(w * 0.5f + side * w * 0.08f - w * 0.05f, h * 0.66f), size = Size(w * 0.1f, h * 0.24f), cornerRadius = CornerRadius(w * 0.03f))
        drawRoundRect(Brush.verticalGradient(vine, startY = h * 0.32f, endY = h * 0.7f), topLeft = Offset(w * 0.34f, h * 0.32f), size = Size(w * 0.32f, h * 0.38f), cornerRadius = CornerRadius(w * 0.08f))
        // woven bands
        for (k in 0..3) {
            val y = h * (0.38f + k * 0.08f)
            drawPath(Path().apply { moveTo(w * 0.36f, y); quadraticTo(w * 0.5f, y + h * 0.04f, w * 0.64f, y) }, vine[1], style = Stroke(width = w * 0.012f))
        }
        // thorns along the shoulders and arms
        for (k in 0 until 6) {
            val x = w * (0.33f + k * 0.068f)
            drawPath(Path().apply { moveTo(x - w * 0.015f, h * 0.33f); lineTo(x, h * 0.28f); lineTo(x + w * 0.015f, h * 0.33f); close() }, Color(0xFFD8C8A0))
        }
        drawLine(vine[0], Offset(w * 0.34f, h * 0.38f), Offset(w * 0.24f, h * 0.58f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
        drawLine(vine[0], Offset(w * 0.66f, h * 0.38f), Offset(w * 0.74f, h * 0.54f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
        // thorn sword
        drawLine(Color(0xFF5A3E22), Offset(w * 0.76f, h * 0.58f), Offset(w * 0.76f, h * 0.12f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
        for (k in 0..3) {
            val y = h * (0.18f + k * 0.1f)
            drawLine(Color(0xFFD8C8A0), Offset(w * 0.76f, y), Offset(w * 0.8f, y - h * 0.03f), strokeWidth = w * 0.01f, cap = StrokeCap.Round)
        }
        // helm with a leafy visor slit
        drawRoundRect(Brush.verticalGradient(vine), topLeft = Offset(w * 0.4f, h * 0.1f), size = Size(w * 0.2f, h * 0.22f), cornerRadius = CornerRadius(w * 0.08f))
        drawRect(Color(0xFF0E160C), topLeft = Offset(w * 0.43f, h * 0.18f), size = Size(w * 0.14f, h * 0.035f))
        drawRect(Color(0xFFB8F06A).copy(alpha = 0.6f + 0.4f * sin(t * TAU * 2)), topLeft = Offset(w * 0.45f, h * 0.19f), size = Size(w * 0.1f, h * 0.015f))
        for (side in SIDES) drawOval(Color(0xFF7CB866), topLeft = Offset(w * 0.5f + side * w * 0.1f - w * 0.04f, h * 0.08f), size = Size(w * 0.08f, h * 0.05f))
        if (elite) {
            drawCircle(Color(0xFF9A5AC8), radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.06f))
            for (k in -2..2) drawLine(Color(0xFFC88AE8), Offset(w * 0.5f, h * 0.06f), Offset(w * (0.5f + k * 0.025f), h * 0.0f), strokeWidth = w * 0.01f)
        }
    }
}

/** A great stag of moss and moonlight, antlers branching wide with pale lights at every tip. */
internal fun DrawScope.drawAntleredHush(t: Float) {
    val w = size.width; val h = size.height
    val glow = 0.6f + 0.4f * sin(t * TAU * 1.5f)
    val c = Offset(w * 0.5f, h * 0.5f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFDDE6FF).copy(alpha = 0.2f), Color.Transparent), center = c, radius = w * 0.55f), radius = w * 0.55f, center = c)
    // legs
    for (x in listOf(0.32f, 0.42f, 0.6f, 0.7f)) drawLine(Color(0xFF3A4A30), Offset(w * x, h * 0.62f), Offset(w * x, h * 0.88f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
    // body
    drawOval(Brush.verticalGradient(listOf(Color(0xFF6E8A5A), Color(0xFF2E3E26)), startY = h * 0.42f, endY = h * 0.7f), topLeft = Offset(w * 0.24f, h * 0.44f), size = Size(w * 0.54f, h * 0.24f))
    // moss tufts
    listOf(0.3f to 0.5f, 0.42f to 0.47f, 0.56f to 0.48f, 0.68f to 0.52f, 0.36f to 0.6f, 0.62f to 0.62f).forEach { (x, y) ->
        drawCircle(Color(0xFF8AB86A).copy(alpha = 0.6f), radius = w * 0.03f, center = Offset(w * x, h * y))
    }
    // neck and head
    drawLine(Color(0xFF4E6A40), Offset(w * 0.68f, h * 0.5f), Offset(w * 0.72f, h * 0.32f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    val head = Offset(w * 0.73f, h * 0.3f)
    drawOval(Color(0xFF5A7A48), topLeft = Offset(head.x - w * 0.07f, head.y - h * 0.05f), size = Size(w * 0.16f, h * 0.1f))
    drawCircle(Color(0xFFDDE6FF).copy(alpha = glow), radius = w * 0.014f, center = head + Offset(w * 0.02f, -h * 0.01f))
    // antlers
    for (side in SIDES) {
        val base = head + Offset(side * w * 0.03f - w * 0.01f, -h * 0.04f)
        val tip = base + Offset(side * w * 0.2f, -h * 0.2f)
        drawLine(Color(0xFFC8C0A0), base, tip, strokeWidth = w * 0.016f, cap = StrokeCap.Round)
        val tips = listOf(tip) + (1..3).map { k ->
            val from = Offset(mix(base.x, tip.x, k / 4f), mix(base.y, tip.y, k / 4f))
            val branch = from + Offset(side * w * 0.02f * (if (k % 2 == 0) -1 else 1), -h * 0.09f)
            drawLine(Color(0xFFC8C0A0), from, branch, strokeWidth = w * 0.011f, cap = StrokeCap.Round)
            branch
        }
        tips.forEachIndexed { i, p ->
            drawCircle(Color(0xFFDDE6FF).copy(alpha = 0.35f * glow), radius = w * 0.03f, center = p)
            drawCircle(Color(0xFFF4F6FF).copy(alpha = 0.6f + 0.4f * sin(t * TAU * 2 + i)), radius = w * 0.012f, center = p)
        }
    }
}

// ---- Chapter 12: Glowcap Hollows ----------------------------------------------------------------

/** A shambling heap of glowing mushrooms with eyes in its stalk and spores drifting up. The elite (the Herald) carries a trumpet-shaped cap. */
internal fun DrawScope.drawGlowcap(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val sway = sin(t * TAU) * 4f
    val glow = 0.7f + 0.3f * sin(t * TAU * 2)
    val capColor = if (elite) Color(0xFF8AF0C8) else Color(0xFFB8F06A)
    rotate(sway, pivot = Offset(w * 0.5f, h * 0.88f)) {
        // stubby feet and stalk body
        for (side in SIDES) drawOval(Color(0xFFCFC4A8), topLeft = Offset(w * 0.5f + side * w * 0.1f - w * 0.07f, h * 0.82f), size = Size(w * 0.14f, h * 0.08f))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE8E0C8), Color(0xFFA89C80)), startY = h * 0.42f, endY = h * 0.86f), topLeft = Offset(w * 0.38f, h * 0.42f), size = Size(w * 0.24f, h * 0.44f), cornerRadius = CornerRadius(w * 0.1f))
        eyePair(Offset(w * 0.5f, h * 0.56f), w * 0.045f, w * 0.03f, Color(0xFF1E2A14), capColor)
        // side caps
        for ((dx, y, r) in listOf(Triple(-0.2f, 0.5f, 0.1f), Triple(0.2f, 0.56f, 0.09f))) {
            drawLine(Color(0xFFD8CCB0), Offset(w * 0.5f, h * (y + 0.06f)), Offset(w * (0.5f + dx), h * (y + 0.02f)), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
            val cc = Offset(w * (0.5f + dx), h * y)
            drawCircle(capColor.copy(alpha = 0.3f * glow), radius = w * r * 1.6f, center = cc)
            drawArc(capColor, 180f, 180f, true, topLeft = Offset(cc.x - w * r, cc.y - w * r * 0.8f), size = Size(w * r * 2, w * r * 1.6f))
        }
        // the big cap (or the herald's trumpet)
        val top = Offset(w * 0.5f, h * 0.36f)
        drawCircle(capColor.copy(alpha = 0.3f * glow), radius = w * 0.3f, center = top)
        if (elite) {
            drawPath(Path().apply { moveTo(w * 0.44f, h * 0.42f); lineTo(w * 0.3f, h * 0.1f); quadraticTo(w * 0.5f, h * 0.04f, w * 0.7f, h * 0.1f); lineTo(w * 0.56f, h * 0.42f); close() }, capColor)
            drawOval(Color(0xFF2A5A44), topLeft = Offset(w * 0.32f, h * 0.06f), size = Size(w * 0.36f, h * 0.07f))
        } else {
            drawArc(capColor, 180f, 180f, true, topLeft = Offset(w * 0.24f, h * 0.22f), size = Size(w * 0.52f, h * 0.3f))
        }
        listOf(0.38f to 0.3f, 0.5f to 0.27f, 0.6f to 0.31f).forEach { (x, y) -> drawCircle(Color.White.copy(alpha = 0.6f), radius = w * 0.018f, center = Offset(w * x, h * y)) }
    }
    // spores drifting up
    for (k in 0 until 6) {
        val q = (t * 0.7f + k / 6f) % 1f
        drawCircle(capColor.copy(alpha = 0.7f * (1 - q)), radius = w * 0.012f, center = Offset(w * (0.3f + k * 0.08f + sin(q * TAU + k) * 0.03f), h * (0.3f - q * 0.28f)))
    }
}

/** A miner's ghost, see-through and pale blue, with a dead lamp on its helmet and a pick over its shoulder. The elite (the Ore Wight) is crusted with ore. */
internal fun DrawScope.drawMineWight(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val bob = sin(t * TAU) * h * 0.03f
    val body = if (elite) listOf(Color(0xFF9A8070), Color(0xFF3A2E2A)) else listOf(Color(0xFFA8C0D8).copy(alpha = 0.85f), Color(0xFF3E5068).copy(alpha = 0.2f))
    translate(top = bob) {
        val ghost = Path().apply {
            moveTo(w * 0.34f, h * 0.36f)
            quadraticTo(w * 0.5f, h * 0.24f, w * 0.66f, h * 0.36f)
            lineTo(w * 0.68f, h * 0.7f)
            for (k in 0..3) {
                val x0 = w * (0.68f - k * 0.09f)
                quadraticTo(x0 - w * 0.045f, h * (0.84f + 0.03f * sin(t * TAU * 2 + k)), x0 - w * 0.09f, h * 0.76f)
            }
            close()
        }
        drawPath(ghost, Brush.verticalGradient(body, startY = h * 0.26f, endY = h * 0.84f))
        if (elite) listOf(0.4f to 0.5f, 0.58f to 0.46f, 0.5f to 0.62f, 0.62f to 0.66f).forEach { (x, y) ->
            drawPath(Path().apply { moveTo(w * x, h * y - w * 0.03f); lineTo(w * x + w * 0.03f, h * y); lineTo(w * x, h * y + w * 0.03f); lineTo(w * x - w * 0.03f, h * y); close() }, Color(0xFFC8A070))
        }
        // hollow eyes and mouth
        for (side in SIDES) drawOval(Color(0xFF14202C), topLeft = Offset(w * 0.5f + side * w * 0.06f - w * 0.03f, h * 0.38f), size = Size(w * 0.06f, h * 0.06f))
        drawOval(Color(0xFF14202C), topLeft = Offset(w * 0.46f, h * 0.48f), size = Size(w * 0.08f, h * 0.05f))
        // helmet and dead lamp
        drawArc(Color(0xFF8A7A50), 180f, 180f, true, topLeft = Offset(w * 0.34f, h * 0.22f), size = Size(w * 0.32f, h * 0.18f))
        drawRect(Color(0xFF6A5A38), topLeft = Offset(w * 0.32f, h * 0.3f), size = Size(w * 0.36f, h * 0.025f))
        drawCircle(Color(0xFF2A2A30), radius = w * 0.035f, center = Offset(w * 0.5f, h * 0.25f))
        drawCircle(Color(0xFF7FC4FF).copy(alpha = 0.25f + 0.15f * sin(t * TAU * 3)), radius = w * 0.02f, center = Offset(w * 0.5f, h * 0.25f))
        // pick
        drawLine(Color(0xFF6E5A3A), Offset(w * 0.68f, h * 0.62f), Offset(w * 0.82f, h * 0.24f), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * 0.7f, h * 0.2f); quadraticTo(w * 0.82f, h * 0.2f, w * 0.92f, h * 0.3f); quadraticTo(w * 0.82f, h * 0.25f, w * 0.72f, h * 0.27f); close() }, Color(0xFFA8A8B8))
    }
}

/** A crown of mushrooms on a body of white threads that runs down into the ground in every direction. */
internal fun DrawScope.drawMycelialCrown(t: Float) {
    val w = size.width; val h = size.height
    val c = Offset(w * 0.5f, h * 0.36f)
    val glow = 0.7f + 0.3f * sin(t * TAU * 1.5f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFB8F06A).copy(alpha = 0.25f * glow), Color.Transparent), center = c, radius = w * 0.55f), radius = w * 0.55f, center = c)
    // threads into the ground
    for (k in 0 until 11) {
        val x = w * (0.1f + k * 0.08f)
        val wobble = sin(t * TAU + k) * w * 0.02f
        drawPath(Path().apply { moveTo(c.x, c.y + h * 0.1f); cubicTo(c.x + (x - c.x) * 0.3f + wobble, h * 0.6f, x - wobble, h * 0.7f, x, h * 0.9f) },
            Color(0xFFE8E4D8).copy(alpha = 0.7f), style = Stroke(width = w * 0.01f, cap = StrokeCap.Round))
    }
    // body knot of threads
    drawOval(Brush.verticalGradient(listOf(Color(0xFFF4F0E4), Color(0xFFB8B0A0)), startY = c.y - h * 0.08f, endY = c.y + h * 0.2f), topLeft = Offset(c.x - w * 0.14f, c.y - h * 0.06f), size = Size(w * 0.28f, h * 0.26f))
    eyePair(c + Offset(0f, h * 0.06f), w * 0.05f, w * 0.028f, Color(0xFF1E2A14), Color(0xFFB8F06A))
    // the crown: a ring of glowing mushrooms
    for (k in 0 until 5) {
        val x = c.x + (k - 2) * w * 0.07f
        val stem = c.y - h * 0.06f - (2 - kotlin.math.abs(k - 2)) * h * 0.03f
        drawLine(Color(0xFFE8E4D8), Offset(x, c.y - h * 0.04f), Offset(x, stem), strokeWidth = w * 0.018f)
        drawCircle(Color(0xFFB8F06A).copy(alpha = 0.35f * glow), radius = w * 0.06f, center = Offset(x, stem))
        drawArc(Color(0xFFB8F06A), 180f, 180f, true, topLeft = Offset(x - w * 0.045f, stem - h * 0.035f), size = Size(w * 0.09f, h * 0.07f))
    }
}

// ---- Chapter 13: The Frost Fen ------------------------------------------------------------------

/** A white lynx with black-tipped ear tufts and ice-blue eyes, breathing frost. The elite (Hoarfang) is bigger, with long fangs. */
internal fun DrawScope.drawFrostLynx(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val fur = if (elite) listOf(Color(0xFFE8F4FF), Color(0xFF8AA8C8)) else listOf(Color(0xFFF4F6FA), Color(0xFFB0BCD0))
    val tail = sin(t * TAU) * 10f
    // tail
    rotate(tail, pivot = Offset(w * 0.68f, h * 0.8f)) {
        drawLine(fur[1], Offset(w * 0.68f, h * 0.8f), Offset(w * 0.84f, h * 0.68f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
        drawCircle(Color(0xFF2A2E3A), radius = w * 0.03f, center = Offset(w * 0.84f, h * 0.68f))
    }
    // sitting body and paws
    drawOval(Brush.verticalGradient(fur, startY = h * 0.42f, endY = h * 0.9f), topLeft = Offset(w * 0.3f, h * 0.44f), size = Size(w * 0.4f, h * 0.44f))
    for (side in SIDES) drawOval(fur[0], topLeft = Offset(w * 0.5f + side * w * 0.08f - w * 0.06f, h * 0.84f), size = Size(w * 0.12f, h * 0.06f))
    // spots
    listOf(0.38f to 0.6f, 0.6f to 0.58f, 0.44f to 0.72f, 0.58f to 0.74f).forEach { (x, y) -> drawCircle(fur[1].copy(alpha = 0.6f), radius = w * 0.016f, center = Offset(w * x, h * y)) }
    // head with ruff and tufted ears
    val head = Offset(w * 0.5f, h * 0.34f)
    for (side in SIDES) {
        drawPath(Path().apply { moveTo(head.x + side * w * 0.06f, head.y - h * 0.06f); lineTo(head.x + side * w * 0.13f, head.y - h * 0.2f); lineTo(head.x + side * w * 0.15f, head.y - h * 0.04f); close() }, fur[0])
        drawLine(Color(0xFF2A2E3A), head + Offset(side * w * 0.13f, -h * 0.2f), head + Offset(side * w * 0.14f, -h * 0.26f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
        drawPath(Path().apply { moveTo(head.x + side * w * 0.1f, head.y); lineTo(head.x + side * w * 0.2f, head.y + h * 0.08f); lineTo(head.x + side * w * 0.08f, head.y + h * 0.09f); close() }, fur[0])
    }
    drawCircle(fur[0], radius = w * 0.13f, center = head)
    for (side in SIDES) {
        val e = head + Offset(side * w * 0.05f, -h * 0.01f)
        drawOval(Color(0xFF8AD8FF), topLeft = Offset(e.x - w * 0.028f, e.y - w * 0.02f), size = Size(w * 0.056f, w * 0.04f))
        drawOval(Palette.Ink, topLeft = Offset(e.x - w * 0.008f, e.y - w * 0.018f), size = Size(w * 0.016f, w * 0.036f))
    }
    drawPath(Path().apply { moveTo(head.x - w * 0.02f, head.y + h * 0.04f); lineTo(head.x + w * 0.02f, head.y + h * 0.04f); lineTo(head.x, head.y + h * 0.06f); close() }, Color(0xFFE08A9A))
    if (elite) for (side in SIDES) drawPath(Path().apply { moveTo(head.x + side * w * 0.03f, head.y + h * 0.07f); lineTo(head.x + side * w * 0.02f, head.y + h * 0.13f); lineTo(head.x + side * w * 0.01f, head.y + h * 0.07f); close() }, Color.White)
    // frost breath
    for (k in 0..2) {
        val q = (t * 1.2f + k / 3f) % 1f
        drawCircle(Color(0xFFDDF4FF).copy(alpha = 0.5f * (1 - q)), radius = w * (0.02f + q * 0.03f), center = Offset(head.x - w * (0.08f + q * 0.2f), head.y + h * 0.08f - q * h * 0.04f))
    }
}

/** A round little frost spirit on skates, with an icicle crown and a delighted face, gliding side to side. */
internal fun DrawScope.drawRimeling(t: Float) {
    val w = size.width; val h = size.height
    val glide = sin(t * TAU) * w * 0.08f
    // skate trails
    drawPath(Path().apply { moveTo(w * 0.18f, h * 0.88f); quadraticTo(w * 0.5f, h * 0.84f, w * 0.82f, h * 0.88f) }, Color(0xFFBDF4FF).copy(alpha = 0.5f), style = Stroke(width = w * 0.008f))
    translate(left = glide) {
        val c = Offset(w * 0.5f, h * 0.56f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFF4FCFF), Color(0xFF9ED0EA)), center = c - Offset(w * 0.06f, h * 0.06f), radius = w * 0.26f), radius = w * 0.22f, center = c)
        // icicle crown
        for (k in -2..2) {
            val x = c.x + k * w * 0.06f
            val len = h * (0.12f - kotlin.math.abs(k) * 0.025f)
            drawPath(Path().apply { moveTo(x - w * 0.025f, c.y - h * 0.17f); lineTo(x, c.y - h * 0.17f - len); lineTo(x + w * 0.025f, c.y - h * 0.17f); close() }, Color(0xFFDDF6FF))
        }
        eyePair(c + Offset(0f, -h * 0.02f), w * 0.07f, w * 0.04f, Color.White, Color(0xFF1E4A6A), look = sin(t * TAU))
        drawArc(Color(0xFF1E4A6A), 10f, 160f, false, topLeft = Offset(c.x - w * 0.06f, c.y + h * 0.02f), size = Size(w * 0.12f, h * 0.06f), style = Stroke(width = w * 0.014f, cap = StrokeCap.Round))
        // skates
        for (side in SIDES) {
            drawLine(Color(0xFF6E8AA8), Offset(c.x + side * w * 0.08f, c.y + h * 0.2f), Offset(c.x + side * w * 0.08f, c.y + h * 0.27f), strokeWidth = w * 0.02f)
            drawLine(Color(0xFFE8F0FF), Offset(c.x + side * w * 0.08f - w * 0.06f, c.y + h * 0.28f), Offset(c.x + side * w * 0.08f + w * 0.05f, c.y + h * 0.28f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
        }
    }
}

/** A spider of clear ice at the heart of a frozen web, legs folded and unfolding, a cluster of blue eyes. */
internal fun DrawScope.drawRimeWidow(t: Float) {
    val w = size.width; val h = size.height
    val c = Offset(w * 0.5f, h * 0.46f)
    // the web
    for (k in 0 until 8) {
        val a = k * TAU / 8
        drawLine(Color(0xFFDDF4FF).copy(alpha = 0.35f), c, c + Offset(cos(a) * w * 0.48f, sin(a) * h * 0.44f), strokeWidth = w * 0.006f)
    }
    for (ring in 1..3) {
        val path = Path()
        for (k in 0..8) {
            val a = k * TAU / 8
            val p = c + Offset(cos(a) * w * 0.14f * ring, sin(a) * h * 0.13f * ring)
            if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, Color(0xFFDDF4FF).copy(alpha = 0.3f), style = Stroke(width = w * 0.005f))
    }
    // legs, flexing
    for (side in SIDES) for (k in 0..3) {
        val flex = sin(t * TAU * 1.5f + k) * h * 0.02f
        val knee = c + Offset(side * w * (0.16f + k * 0.03f), -h * (0.12f - k * 0.07f) + flex)
        val foot = c + Offset(side * w * (0.3f + k * 0.02f), h * (-0.04f + k * 0.1f))
        drawLine(Color(0xFFB8E8FF), c + Offset(side * w * 0.04f, h * (k * 0.02f)), knee, strokeWidth = w * 0.018f, cap = StrokeCap.Round)
        drawLine(Color(0xFFB8E8FF), knee, foot, strokeWidth = w * 0.014f, cap = StrokeCap.Round)
    }
    // body and head
    drawOval(Brush.radialGradient(listOf(Color(0xFFF4FCFF), Color(0xFF7FC4E8)), center = c + Offset(0f, h * 0.08f), radius = w * 0.14f), topLeft = Offset(c.x - w * 0.11f, c.y), size = Size(w * 0.22f, h * 0.2f))
    drawCircle(Color(0xFFDDF6FF), radius = w * 0.07f, center = c)
    listOf(-0.03f to -0.01f, 0.03f to -0.01f, -0.015f to 0.02f, 0.015f to 0.02f).forEachIndexed { i, (x, y) ->
        drawCircle(Color(0xFF2A6AD8).copy(alpha = 0.7f + 0.3f * sin(t * TAU * 2 + i)), radius = w * 0.012f, center = c + Offset(w * x, h * y))
    }
    // a frost-white crown mark on the back
    drawPath(starPath(c.x, c.y + h * 0.11f, w * 0.04f, w * 0.015f, points = 6), Color.White.copy(alpha = 0.7f))
}

// ---- Chapter 14: Sunken Bellhall ----------------------------------------------------------------

/** A drowned ringer in a dripping hood, hauling a rope up into the dark; bubbles rise and a small bell swings above. The elite (the Deep Ringer) has a bigger bell. */
internal fun DrawScope.drawBellringer(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val pull = sin(t * TAU * 1.5f)
    // a bronze bell swinging on its yoke, with the rope hanging from it
    val r = if (elite) 0.12f else 0.085f
    val bellTop = h * 0.04f
    val bellBottom = bellTop + h * r * 2.2f
    rotate(pull * 12f, pivot = Offset(w * 0.6f, bellTop)) {
        drawLine(Color(0xFF5A4630), Offset(w * (0.6f - r * 1.4f), bellTop), Offset(w * (0.6f + r * 1.4f), bellTop), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * (0.6f - r * 0.45f), bellTop)
            lineTo(w * (0.6f + r * 0.45f), bellTop)
            cubicTo(w * (0.6f + r * 0.9f), bellTop + h * r * 0.4f, w * (0.6f + r * 0.8f), bellBottom - h * r * 0.6f, w * (0.6f + r * 1.25f), bellBottom)
            lineTo(w * (0.6f - r * 1.25f), bellBottom)
            cubicTo(w * (0.6f - r * 0.8f), bellBottom - h * r * 0.6f, w * (0.6f - r * 0.9f), bellTop + h * r * 0.4f, w * (0.6f - r * 0.45f), bellTop)
            close()
        }, Brush.horizontalGradient(listOf(Color(0xFF6A5028), Color(0xFFC8A060), Color(0xFF6A5028)), startX = w * (0.6f - r * 1.25f), endX = w * (0.6f + r * 1.25f)))
        drawLine(Color(0xFF6EC8A0).copy(alpha = 0.6f), Offset(w * (0.6f - r * 0.2f), bellTop + h * r * 0.5f), Offset(w * (0.6f - r * 0.3f), bellBottom - h * r * 0.3f), strokeWidth = w * 0.01f)
        drawCircle(Color(0xFF3A2A12), radius = w * r * 0.25f, center = Offset(w * 0.6f, bellBottom + w * r * 0.15f))
        drawLine(Color(0xFFB8A070), Offset(w * 0.6f, bellBottom), Offset(w * 0.6f, h * 0.24f), strokeWidth = w * 0.012f)
    }
    drawLine(Color(0xFFB8A070), Offset(w * 0.6f, h * 0.22f), Offset(w * 0.5f, h * (0.48f + pull * 0.03f)), strokeWidth = w * 0.012f)
    // hooded body
    val robe = Path().apply {
        moveTo(w * 0.42f, h * 0.36f)
        quadraticTo(w * 0.3f, h * 0.6f, w * 0.26f, h * 0.88f)
        lineTo(w * 0.66f, h * 0.88f)
        quadraticTo(w * 0.6f, h * 0.6f, w * 0.52f, h * 0.36f)
        close()
    }
    drawPath(robe, Brush.verticalGradient(listOf(Color(0xFF4E7A70), Color(0xFF1E3430)), startY = h * 0.36f, endY = h * 0.88f))
    drawCircle(Color(0xFF3E6A60), radius = w * 0.1f, center = Offset(w * 0.47f, h * 0.32f))
    drawCircle(Color(0xFF0E1A18), radius = w * 0.07f, center = Offset(w * 0.47f, h * 0.34f))
    for (side in SIDES) drawCircle(Color(0xFF9AF0D8).copy(alpha = 0.7f + 0.3f * sin(t * TAU * 2)), radius = w * 0.012f, center = Offset(w * 0.47f + side * w * 0.025f, h * 0.33f))
    // arms up on the rope
    drawLine(Color(0xFF3E6A60), Offset(w * 0.44f, h * 0.44f), Offset(w * 0.5f, h * (0.48f + pull * 0.03f)), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
    // bubbles
    for (k in 0..3) {
        val q = (t + k / 4f) % 1f
        drawCircle(Color(0xFFBDF4FF).copy(alpha = 0.6f * (1 - q)), radius = w * 0.015f, center = Offset(w * (0.3f + k * 0.12f), h * (0.86f - q * 0.7f)), style = Stroke(width = w * 0.006f))
    }
}

/** A long eel winding through dark water, its belly dotted with swallowed lights, jaw open. */
internal fun DrawScope.drawEel(t: Float) {
    val w = size.width; val h = size.height
    val ph = t * TAU
    val points = (0..12).map { k ->
        val f = k / 12f
        Offset(w * (0.16f + f * 0.7f), h * (0.52f + sin(ph + f * 6f) * 0.15f * (0.4f + f * 0.6f)))
    }
    val body = Path().apply { moveTo(points[0].x, points[0].y); points.drop(1).forEach { lineTo(it.x, it.y) } }
    drawPath(body, Color(0xFF2E3A2A), style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
    drawPath(body, Color(0xFF4E6040), style = Stroke(width = w * 0.11f, cap = StrokeCap.Round))
    // belly lights
    points.drop(3).dropLast(2).forEachIndexed { i, p ->
        drawCircle(Color(0xFFE0F07A).copy(alpha = 0.5f + 0.5f * sin(ph * 2 + i)), radius = w * 0.012f, center = p + Offset(0f, h * 0.02f))
    }
    // head and open jaw at the start of the body
    val head = points[0]
    drawCircle(Color(0xFF3E4E34), radius = w * 0.095f, center = head)
    val open = 0.5f + 0.5f * sin(ph * 2)
    drawPath(Path().apply { moveTo(head.x, head.y); lineTo(head.x - w * 0.12f, head.y - h * (0.02f + 0.05f * open)); lineTo(head.x - w * 0.1f, head.y); close() }, Color(0xFF3E4E34))
    drawPath(Path().apply { moveTo(head.x, head.y + h * 0.01f); lineTo(head.x - w * 0.11f, head.y + h * (0.03f + 0.04f * open)); lineTo(head.x - w * 0.08f, head.y + h * 0.01f); close() }, Color(0xFF2E3A2A))
    drawCircle(Color(0xFFE0F07A), radius = w * 0.016f, center = head + Offset(-w * 0.01f, -h * 0.025f))
    // fin
    drawPath(Path().apply { moveTo(points[4].x, points[4].y - h * 0.04f); lineTo(points[6].x, points[6].y - h * 0.1f); lineTo(points[8].x, points[8].y - h * 0.04f); close() }, Color(0xFF5A7048))
}

/** A huge drowned bell with a face in its bronze, swinging slowly as the water rises and falls around it. */
internal fun DrawScope.drawBellBelow(t: Float) {
    val w = size.width; val h = size.height
    val swing = sin(t * TAU * 0.8f) * 6f
    val water = h * (0.64f + 0.05f * sin(t * TAU * 0.5f))
    rotate(swing, pivot = Offset(w * 0.5f, h * 0.02f)) {
        drawLine(Color(0xFF6E5A3A), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h * 0.1f), strokeWidth = w * 0.03f)
        val bell = Path().apply {
            moveTo(w * 0.5f, h * 0.1f)
            cubicTo(w * 0.72f, h * 0.1f, w * 0.72f, h * 0.5f, w * 0.8f, h * 0.7f)
            quadraticTo(w * 0.86f, h * 0.78f, w * 0.9f, h * 0.8f)
            lineTo(w * 0.1f, h * 0.8f)
            quadraticTo(w * 0.14f, h * 0.78f, w * 0.2f, h * 0.7f)
            cubicTo(w * 0.28f, h * 0.5f, w * 0.28f, h * 0.1f, w * 0.5f, h * 0.1f)
            close()
        }
        drawPath(bell, Brush.horizontalGradient(listOf(Color(0xFF6A5028), Color(0xFFC8A060), Color(0xFF6A5028)), startX = w * 0.1f, endX = w * 0.9f))
        drawLine(Color(0xFF4A3818), Offset(w * 0.16f, h * 0.74f), Offset(w * 0.84f, h * 0.74f), strokeWidth = w * 0.015f)
        // verdigris streaks
        for (x in listOf(0.34f, 0.46f, 0.62f)) drawLine(Color(0xFF6EC8A0).copy(alpha = 0.5f), Offset(w * x, h * 0.3f), Offset(w * (x + 0.02f), h * 0.66f), strokeWidth = w * 0.012f)
        // face
        val glow = 0.6f + 0.4f * sin(t * TAU * 2)
        for (side in SIDES) {
            drawOval(Color(0xFF2A1E0E), topLeft = Offset(w * 0.5f + side * w * 0.1f - w * 0.05f, h * 0.36f), size = Size(w * 0.1f, h * 0.07f))
            drawCircle(Color(0xFF9AF0D8).copy(alpha = glow), radius = w * 0.018f, center = Offset(w * 0.5f + side * w * 0.1f, h * 0.395f))
        }
        drawOval(Color(0xFF1A1208), topLeft = Offset(w * 0.3f, h * 0.76f), size = Size(w * 0.4f, h * 0.06f))
        drawCircle(Color(0xFF3A2A12), radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.84f))
    }
    // the tide around it
    drawRect(Color(0xFF1E5A6A).copy(alpha = 0.35f), topLeft = Offset(0f, water), size = Size(w, h * 0.92f - water))
    drawPath(Path().apply {
        moveTo(0f, water)
        for (k in 0..8) {
            val x = w * k / 8f
            quadraticTo(x - w / 16f, water + h * 0.015f * sin(t * TAU * 2 + k), x, water)
        }
    }, Color(0xFFBDF4FF).copy(alpha = 0.6f), style = Stroke(width = w * 0.01f))
}

// ---- Chapter 15: Thicket of Thorns --------------------------------------------------------------

/** A huge sow in profile with a back full of briars, pawing the ground before a charge. */
internal fun DrawScope.drawThornSow(t: Float) {
    val w = size.width; val h = size.height
    val paw = sin(t * TAU * 2)
    val snort = (t * 1.5f) % 1f
    // legs
    for ((x, lift) in listOf(0.3f to 0f, 0.4f to 0f, 0.62f to 0f, 0.7f to 1f)) {
        drawLine(Color(0xFF7A4A4A), Offset(w * x, h * 0.66f), Offset(w * x - lift * w * 0.02f * paw, h * (0.86f - lift * 0.03f * kotlin.math.abs(paw))), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
    }
    // body
    drawOval(Brush.verticalGradient(listOf(Color(0xFFC88A80), Color(0xFF6A3E3A)), startY = h * 0.36f, endY = h * 0.74f), topLeft = Offset(w * 0.2f, h * 0.38f), size = Size(w * 0.58f, h * 0.34f))
    // briars along the back
    for (k in 0 until 8) {
        val x = w * (0.26f + k * 0.065f)
        val y = h * (0.41f - sin(k / 7f * PI.toFloat()) * 0.03f)
        drawPath(Path().apply { moveTo(x - w * 0.02f, y + h * 0.02f); lineTo(x + w * 0.01f, y - h * 0.07f); lineTo(x + w * 0.025f, y + h * 0.02f); close() }, Color(0xFF3E5A2E))
        drawLine(Color(0xFFD8C8A0), Offset(x + w * 0.005f, y - h * 0.02f), Offset(x + w * 0.02f, y - h * 0.05f), strokeWidth = w * 0.006f)
    }
    // head and snout
    drawCircle(Color(0xFFB87A72), radius = w * 0.13f, center = Offset(w * 0.78f, h * 0.5f))
    drawOval(Color(0xFFE0A8A0), topLeft = Offset(w * 0.84f, h * 0.5f), size = Size(w * 0.1f, h * 0.08f))
    for (dy in listOf(0.52f, 0.56f)) drawCircle(Color(0xFF6A3E3A), radius = w * 0.01f, center = Offset(w * 0.9f, h * dy))
    drawPath(Path().apply { moveTo(w * 0.72f, h * 0.4f); lineTo(w * 0.7f, h * 0.3f); lineTo(w * 0.78f, h * 0.38f); close() }, Color(0xFF9A5E58))
    drawLine(Palette.Ink, Offset(w * 0.78f, h * 0.44f), Offset(w * 0.83f, h * 0.46f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
    drawCircle(Color(0xFFFF5A4A), radius = w * 0.012f, center = Offset(w * 0.8f, h * 0.47f))
    drawPath(Path().apply { moveTo(w * 0.86f, h * 0.6f); quadraticTo(w * 0.88f, h * 0.66f, w * 0.84f, h * 0.68f) }, Color.White, style = Stroke(width = w * 0.012f, cap = StrokeCap.Round))
    // snort puffs
    drawCircle(Color.White.copy(alpha = 0.4f * (1 - snort)), radius = w * (0.02f + snort * 0.04f), center = Offset(w * (0.95f + snort * 0.04f), h * 0.56f))
}

/** The lord of the thicket in a robe of rose-briars, a crown of roses, a pale mask of a face and a rose scepter. */
internal fun DrawScope.drawBriarDuke(t: Float) {
    val w = size.width; val h = size.height
    val breathe = sin(t * TAU) * h * 0.008f
    translate(top = breathe) {
        val robe = Path().apply {
            moveTo(w * 0.5f, h * 0.26f)
            cubicTo(w * 0.28f, h * 0.32f, w * 0.18f, h * 0.7f, w * 0.12f, h * 0.92f)
            lineTo(w * 0.88f, h * 0.92f)
            cubicTo(w * 0.82f, h * 0.7f, w * 0.72f, h * 0.32f, w * 0.5f, h * 0.26f)
            close()
        }
        drawPath(robe, Brush.verticalGradient(listOf(Color(0xFF8A2A4A), Color(0xFF2A0E1A)), startY = h * 0.26f, endY = h * 0.92f))
        // briar vines across the robe, studded with roses
        for (k in 0..2) {
            val y = h * (0.46f + k * 0.14f)
            drawPath(Path().apply { moveTo(w * (0.24f - k * 0.03f), y); quadraticTo(w * 0.5f, y + h * 0.06f, w * (0.76f + k * 0.03f), y) }, Color(0xFF3E5A2E), style = Stroke(width = w * 0.014f))
            for (r in 0..2) {
                val rc = Offset(w * (0.34f + r * 0.16f), y + h * 0.03f)
                drawCircle(Color(0xFFE04A6A), radius = w * 0.022f, center = rc)
                drawCircle(Color(0xFF9A1E3A), radius = w * 0.01f, center = rc)
            }
        }
        // collar of thorns
        for (k in 0 until 7) {
            val x = w * (0.36f + k * 0.047f)
            drawPath(Path().apply { moveTo(x - w * 0.012f, h * 0.31f); lineTo(x, h * 0.25f); lineTo(x + w * 0.012f, h * 0.31f); close() }, Color(0xFF3E5A2E))
        }
        // pale mask
        drawOval(Color(0xFFF0E4DC), topLeft = Offset(w * 0.42f, h * 0.1f), size = Size(w * 0.16f, h * 0.18f))
        for (side in SIDES) drawOval(Color(0xFF2A0E1A), topLeft = Offset(w * 0.5f + side * w * 0.035f - w * 0.02f, h * 0.16f), size = Size(w * 0.04f, h * 0.025f))
        drawLine(Color(0xFF9A3A5A), Offset(w * 0.47f, h * 0.23f), Offset(w * 0.53f, h * 0.23f), strokeWidth = w * 0.01f, cap = StrokeCap.Round)
        // crown of roses
        for (k in -2..2) drawCircle(if (k % 2 == 0) Color(0xFFE04A6A) else Color(0xFFF08AA0), radius = w * 0.022f, center = Offset(w * 0.5f + k * w * 0.035f, h * (0.1f - (2 - kotlin.math.abs(k)) * 0.008f)))
        // rose scepter
        drawLine(Color(0xFF3E5A2E), Offset(w * 0.74f, h * 0.84f), Offset(w * 0.78f, h * 0.3f), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
        val bloom = Offset(w * 0.78f, h * 0.28f)
        drawCircle(Color(0xFFE04A6A).copy(alpha = 0.3f + 0.2f * sin(t * TAU * 2)), radius = w * 0.07f, center = bloom)
        drawCircle(Color(0xFFE04A6A), radius = w * 0.045f, center = bloom)
        drawCircle(Color(0xFF9A1E3A), radius = w * 0.02f, center = bloom)
    }
}

// ---- Chapter 16: Moth Cathedral -----------------------------------------------------------------

/** A moth in a hooded robe with feathery antennae poking out of the hood, hands folded. The elite (the Censer Moth) swings a smoking censer. */
internal fun DrawScope.drawMothAcolyte(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val hum = sin(t * TAU) * h * 0.01f
    translate(top = hum) {
        // folded wings behind, like a cape
        for (side in SIDES) {
            drawPath(Path().apply { moveTo(w * 0.5f, h * 0.34f); quadraticTo(w * (0.5f + side * 0.34f), h * 0.4f, w * (0.5f + side * 0.26f), h * 0.84f); lineTo(w * 0.5f, h * 0.8f); close() }, Color(0xFFB8A888))
            drawCircle(Color(0xFF6A5A48), radius = w * 0.03f, center = Offset(w * (0.5f + side * 0.2f), h * 0.6f))
        }
        // robe
        drawPath(Path().apply { moveTo(w * 0.5f, h * 0.3f); lineTo(w * 0.32f, h * 0.88f); lineTo(w * 0.68f, h * 0.88f); close() }, Brush.verticalGradient(listOf(Color(0xFF7A6E5E), Color(0xFF3A342A)), startY = h * 0.3f, endY = h * 0.88f))
        drawLine(Color(0xFFD8C8A0), Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.86f), strokeWidth = w * 0.01f)
        // hands folded
        drawOval(Color(0xFFD8CCB0), topLeft = Offset(w * 0.45f, h * 0.5f), size = Size(w * 0.1f, h * 0.05f))
        // hood and fuzzy face
        drawCircle(Color(0xFF5A5040), radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.27f))
        drawCircle(Color(0xFFE8DCC0), radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.29f))
        for (side in SIDES) drawCircle(Color(0xFF1E1A14), radius = w * 0.032f, center = Offset(w * 0.5f + side * w * 0.04f, h * 0.28f))
        // feathery antennae
        for (side in SIDES) {
            val tip = Offset(w * (0.5f + side * 0.16f), h * 0.06f)
            drawLine(Color(0xFFD8C8A0), Offset(w * 0.5f + side * w * 0.03f, h * 0.2f), tip, strokeWidth = w * 0.01f, cap = StrokeCap.Round)
            for (k in 1..4) {
                val p = Offset(mix(w * 0.5f + side * w * 0.03f, tip.x, k / 5f), mix(h * 0.2f, tip.y, k / 5f))
                drawLine(Color(0xFFD8C8A0), p, p + Offset(side * w * 0.025f, h * 0.01f), strokeWidth = w * 0.006f)
            }
        }
        if (elite) {
            val swing = sin(t * TAU * 1.2f) * 0.18f
            val censer = Offset(w * (0.62f + swing), h * 0.7f)
            drawLine(Color(0xFFC8A060), Offset(w * 0.54f, h * 0.52f), censer, strokeWidth = w * 0.008f)
            drawCircle(Color(0xFFC8A060), radius = w * 0.04f, center = censer)
            for (k in 0..3) {
                val q = (t + k / 4f) % 1f
                drawCircle(Color(0xFFB8B4C0).copy(alpha = 0.5f * (1 - q)), radius = w * (0.02f + q * 0.05f), center = censer + Offset(sin(q * TAU) * w * 0.03f, -q * h * 0.3f))
            }
        }
    }
}

/** A crouching stone gargoyle on a block, wings folded, horns, a wide stone grin. The elite (the Spire Warden) is cracked and mended all over. */
internal fun DrawScope.drawSpireGargoyle(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val stone = if (elite) listOf(Color(0xFF8A8AA0), Color(0xFF3A3A4E)) else listOf(Color(0xFFA8A8B8), Color(0xFF4E4E5E))
    // plinth
    drawRect(Color(0xFF3A3848), topLeft = Offset(w * 0.22f, h * 0.76f), size = Size(w * 0.56f, h * 0.14f))
    drawRect(Color(0xFF4E4C5E), topLeft = Offset(w * 0.18f, h * 0.74f), size = Size(w * 0.64f, h * 0.04f))
    // folded wings
    for (side in SIDES) drawPath(Path().apply {
        moveTo(w * (0.5f + side * 0.12f), h * 0.36f); lineTo(w * (0.5f + side * 0.38f), h * 0.18f); lineTo(w * (0.5f + side * 0.32f), h * 0.42f)
        lineTo(w * (0.5f + side * 0.36f), h * 0.5f); lineTo(w * (0.5f + side * 0.2f), h * 0.62f); close()
    }, stone[1])
    // crouched body and legs
    drawOval(Brush.verticalGradient(stone, startY = h * 0.36f, endY = h * 0.76f), topLeft = Offset(w * 0.3f, h * 0.38f), size = Size(w * 0.4f, h * 0.38f))
    for (side in SIDES) drawOval(stone[0], topLeft = Offset(w * 0.5f + side * w * 0.14f - w * 0.08f, h * 0.62f), size = Size(w * 0.16f, h * 0.14f))
    // head, horns, grin
    val head = Offset(w * 0.5f, h * 0.3f)
    for (side in SIDES) drawPath(Path().apply { moveTo(head.x + side * w * 0.06f, head.y - h * 0.06f); quadraticTo(head.x + side * w * 0.16f, head.y - h * 0.12f, head.x + side * w * 0.12f, head.y - h * 0.2f); lineTo(head.x + side * w * 0.1f, head.y - h * 0.06f); close() }, stone[1])
    drawCircle(stone[0], radius = w * 0.11f, center = head)
    val glare = 0.6f + 0.4f * sin(t * TAU * 1.5f)
    for (side in SIDES) drawOval(Color(0xFFFFB347).copy(alpha = glare), topLeft = Offset(head.x + side * w * 0.045f - w * 0.025f, head.y - h * 0.03f), size = Size(w * 0.05f, h * 0.025f))
    drawArc(Color(0xFF2A2834), 0f, 180f, true, topLeft = Offset(head.x - w * 0.07f, head.y + h * 0.0f), size = Size(w * 0.14f, h * 0.08f))
    for (k in -2..2) drawLine(Color(0xFFD8D8E4), Offset(head.x + k * w * 0.025f, head.y + h * 0.01f), Offset(head.x + k * w * 0.025f, head.y + h * 0.03f), strokeWidth = w * 0.01f)
    if (elite) {
        listOf(listOf(0.4f to 0.44f, 0.45f to 0.52f, 0.42f to 0.6f), listOf(0.58f to 0.46f, 0.55f to 0.56f), listOf(0.46f to 0.24f, 0.5f to 0.28f)).forEach { pts ->
            val crack = Path().apply { moveTo(w * pts[0].first, h * pts[0].second); pts.drop(1).forEach { (x, y) -> lineTo(w * x, h * y) } }
            drawPath(crack, Color(0xFFB8F06A).copy(alpha = 0.6f), style = Stroke(width = w * 0.01f, cap = StrokeCap.Round))
        }
    }
}

/** A great grey moth with eye-spotted wings spread wide, in a nun's wimple, crowned with a candle that burns cold and blue. */
internal fun DrawScope.drawMothAbbess(t: Float) {
    val w = size.width; val h = size.height
    val spread = 0.9f + 0.1f * sin(t * TAU)
    val c = Offset(w * 0.5f, h * 0.5f)
    for (side in SIDES) {
        val upper = Path().apply {
            moveTo(c.x, c.y - h * 0.08f)
            quadraticTo(c.x + side * w * 0.5f * spread, c.y - h * 0.42f, c.x + side * w * 0.46f * spread, c.y + h * 0.02f)
            quadraticTo(c.x + side * w * 0.2f, c.y + h * 0.02f, c.x, c.y)
            close()
        }
        drawPath(upper, Brush.verticalGradient(listOf(Color(0xFFC8C0B0), Color(0xFF6A6458)), startY = c.y - h * 0.4f, endY = c.y))
        val lower = Path().apply {
            moveTo(c.x, c.y)
            quadraticTo(c.x + side * w * 0.36f * spread, c.y + h * 0.06f, c.x + side * w * 0.26f * spread, c.y + h * 0.3f)
            quadraticTo(c.x + side * w * 0.1f, c.y + h * 0.18f, c.x, c.y + h * 0.1f)
            close()
        }
        drawPath(lower, Color(0xFF8A8274))
        // eye-spots
        val spot = Offset(c.x + side * w * 0.28f * spread, c.y - h * 0.12f)
        drawCircle(Color(0xFF2A2620), radius = w * 0.06f, center = spot)
        drawCircle(Color(0xFF7FC4FF).copy(alpha = 0.6f + 0.4f * sin(t * TAU * 2 + side)), radius = w * 0.03f, center = spot)
    }
    // body and wimple
    drawOval(Color(0xFF5A5448), topLeft = Offset(c.x - w * 0.06f, c.y - h * 0.12f), size = Size(w * 0.12f, h * 0.4f))
    drawCircle(Color(0xFFF0ECE4), radius = w * 0.09f, center = Offset(c.x, c.y - h * 0.16f))
    drawCircle(Color(0xFFE8DCC0), radius = w * 0.06f, center = Offset(c.x, c.y - h * 0.15f))
    for (side in SIDES) drawCircle(Color(0xFF1E1A14), radius = w * 0.022f, center = Offset(c.x + side * w * 0.025f, c.y - h * 0.155f))
    // candle crown with a cold blue flame
    drawRect(Color(0xFFF4F0E4), topLeft = Offset(c.x - w * 0.02f, c.y - h * 0.34f), size = Size(w * 0.04f, h * 0.1f))
    val flick = 0.8f + 0.2f * sin(t * TAU * 5)
    drawCircle(Color(0xFF7FC4FF).copy(alpha = 0.3f * flick), radius = w * 0.05f, center = Offset(c.x, c.y - h * 0.37f))
    drawOval(Color(0xFFBDE4FF), topLeft = Offset(c.x - w * 0.012f, c.y - h * 0.4f), size = Size(w * 0.024f, h * 0.05f * flick))
}

// ---- Chapter 17: The Rookery --------------------------------------------------------------------

/** One rook: glossy black, a pale beak, a bright eye with a gleam for anything shiny. */
private fun DrawScope.rook(c: Offset, s: Float, t: Float, holding: Boolean = false) {
    // tail and body
    drawPath(Path().apply { moveTo(c.x + s * 0.3f, c.y + s * 0.1f); lineTo(c.x + s * 0.7f, c.y + s * 0.3f); lineTo(c.x + s * 0.3f, c.y + s * 0.3f); close() }, Color(0xFF1E1A2A))
    drawOval(Brush.verticalGradient(listOf(Color(0xFF3A3450), Color(0xFF14121E)), startY = c.y - s * 0.3f, endY = c.y + s * 0.4f), topLeft = Offset(c.x - s * 0.35f, c.y - s * 0.25f), size = Size(s * 0.75f, s * 0.6f))
    drawPath(Path().apply { moveTo(c.x - s * 0.1f, c.y - s * 0.1f); quadraticTo(c.x + s * 0.35f, c.y - s * 0.05f, c.x + s * 0.4f, c.y + s * 0.2f); quadraticTo(c.x + s * 0.1f, c.y + s * 0.2f, c.x - s * 0.1f, c.y - s * 0.1f); close() }, Color(0xFF2A2440))
    // head and beak
    val head = c + Offset(-s * 0.3f, -s * 0.28f)
    drawCircle(Color(0xFF2A2440), radius = s * 0.2f, center = head)
    drawPath(Path().apply { moveTo(head.x - s * 0.12f, head.y - s * 0.05f); lineTo(head.x - s * 0.42f, head.y + s * 0.04f); lineTo(head.x - s * 0.12f, head.y + s * 0.08f); close() }, Color(0xFFB8B0A0))
    drawCircle(Color.White, radius = s * 0.05f, center = head + Offset(-s * 0.02f, -s * 0.04f))
    drawCircle(Palette.Ink, radius = s * 0.03f, center = head + Offset(-s * 0.03f, -s * 0.04f))
    if (holding) drawPath(starPath(head.x - s * 0.42f, head.y + s * 0.06f, s * 0.12f, s * 0.05f), Palette.GoldPale.copy(alpha = 0.7f + 0.3f * sin(t * TAU * 3)))
    // feet
    for (k in 0..1) drawLine(Color(0xFF8A8070), c + Offset(-s * 0.05f + k * s * 0.15f, s * 0.3f), c + Offset(-s * 0.05f + k * s * 0.15f, s * 0.45f), strokeWidth = s * 0.05f)
}

/** A single rook, clutching something shiny. */
internal fun DrawScope.drawRook(t: Float) {
    val w = size.width; val h = size.height
    val hop = kotlin.math.abs(sin(t * TAU * 1.5f)) * h * 0.04f
    translate(top = -hop) { rook(Offset(w * 0.55f, h * 0.56f), w * 0.5f, t, holding = true) }
}

/**
 * The Parliament: rooks on one long branch with a clockwork owlet (Pip) on a little stand as their gavel. [stage] is how
 * many rooks have been beaten; the one now speaking is in front, bobbing.
 */
internal fun DrawScope.drawRookParliament(t: Float, stage: Int) {
    val w = size.width; val h = size.height
    val left = (5 - stage).coerceIn(1, 5)
    val perch = h * 0.72f
    // the branch, and Pip's little post at the right end
    drawLine(Color(0xFF4A3A2A), Offset(w * 0.02f, perch + h * 0.02f), Offset(w * 0.98f, perch - h * 0.02f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
    drawLine(Color(0xFF4A3A2A), Offset(w * 0.62f, perch), Offset(w * 0.74f, h * 0.92f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
    drawLine(Color(0xFF5A4630), Offset(w * 0.9f, perch - h * 0.02f), Offset(w * 0.9f, h * 0.36f), strokeWidth = w * 0.025f)
    // Pip, the gavel, ticking on top of the post
    val pip = Offset(w * 0.9f, h * 0.3f)
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFE8C070), Color(0xFF8A6A30)), startY = pip.y - w * 0.07f, endY = pip.y + w * 0.07f), radius = w * 0.065f, center = pip)
    for (side in SIDES) {
        drawPath(Path().apply { moveTo(pip.x + side * w * 0.03f, pip.y - w * 0.05f); lineTo(pip.x + side * w * 0.055f, pip.y - w * 0.09f); lineTo(pip.x + side * w * 0.06f, pip.y - w * 0.035f); close() }, Color(0xFFC89A48))
        drawCircle(Color(0xFFFFF2C4), radius = w * 0.022f, center = pip + Offset(side * w * 0.024f, -w * 0.008f))
        drawCircle(Palette.Ink, radius = w * 0.01f, center = pip + Offset(side * w * 0.024f, -w * 0.008f))
    }
    drawPath(Path().apply { moveTo(pip.x - w * 0.012f, pip.y + w * 0.015f); lineTo(pip.x + w * 0.012f, pip.y + w * 0.015f); lineTo(pip.x, pip.y + w * 0.035f); close() }, Color(0xFF8A5A20))
    rotate(((t * 4f).toInt() % 2) * 24f - 12f, pivot = pip + Offset(0f, w * 0.03f)) {
        drawLine(Color(0xFF6A4A20), pip + Offset(0f, w * 0.03f), pip + Offset(0f, w * 0.055f), strokeWidth = w * 0.01f)
    }
    // the rooks still in session; the one speaking stands in front, bigger, bobbing
    for (k in left - 1 downTo 0) {
        val speaking = k == 0
        val s = w * if (speaking) 0.3f else 0.2f
        val x = if (speaking) w * 0.2f else w * (0.4f + (k - 1) * 0.14f)
        val bob = if (speaking) kotlin.math.abs(sin(t * TAU * 2)) * h * 0.04f else sin(t * TAU + k) * h * 0.006f
        translate(top = -bob) { rook(Offset(x, perch - s * 0.45f), s, t) }
    }
}

// ---- Chapter 18: The Weeping Mines --------------------------------------------------------------

/** A foreman of rust and rivets with a miner's helmet and a hammer, beside a strongbox leaking starlight. */
internal fun DrawScope.drawForeman(t: Float) {
    val w = size.width; val h = size.height
    val glow = 0.6f + 0.4f * sin(t * TAU * 2)
    // strongbox of stolen stars
    drawRect(Color(0xFF5A3A22), topLeft = Offset(w * 0.06f, h * 0.66f), size = Size(w * 0.28f, h * 0.22f))
    drawRect(Color(0xFF8A6A3A), topLeft = Offset(w * 0.06f, h * 0.66f), size = Size(w * 0.28f, h * 0.04f))
    drawCircle(Palette.GoldPale.copy(alpha = 0.4f * glow), radius = w * 0.12f, center = Offset(w * 0.2f, h * 0.66f))
    for (k in 0..2) drawPath(starPath(w * (0.12f + k * 0.08f), h * (0.64f - (k % 2) * 0.03f), w * 0.025f, w * 0.01f), Palette.GoldPale.copy(alpha = glow))
    // legs and riveted body
    for (side in SIDES) drawRoundRect(Color(0xFF6A3A22), topLeft = Offset(w * 0.6f + side * w * 0.08f - w * 0.05f, h * 0.66f), size = Size(w * 0.1f, h * 0.24f), cornerRadius = CornerRadius(w * 0.02f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFB8643A), Color(0xFF5A2A16)), startY = h * 0.3f, endY = h * 0.7f), topLeft = Offset(w * 0.42f, h * 0.3f), size = Size(w * 0.36f, h * 0.4f), cornerRadius = CornerRadius(w * 0.05f))
    for (r in 0..2) for (side in SIDES) drawCircle(Color(0xFFE0A070), radius = w * 0.012f, center = Offset(w * 0.6f + side * w * 0.14f, h * (0.36f + r * 0.1f)))
    // rust drips
    for (x in listOf(0.48f, 0.56f, 0.7f)) drawLine(Color(0xFF8A3A1A), Offset(w * x, h * 0.6f), Offset(w * x, h * (0.66f + 0.03f * sin(t * TAU + x * 10))), strokeWidth = w * 0.01f, cap = StrokeCap.Round)
    // head and helmet lamp
    drawRoundRect(Color(0xFFA8583A), topLeft = Offset(w * 0.5f, h * 0.14f), size = Size(w * 0.2f, h * 0.18f), cornerRadius = CornerRadius(w * 0.05f))
    drawArc(Color(0xFF8A7A50), 180f, 180f, true, topLeft = Offset(w * 0.48f, h * 0.08f), size = Size(w * 0.24f, h * 0.14f))
    drawCircle(Color(0xFFFFB347).copy(alpha = glow), radius = w * 0.03f, center = Offset(w * 0.6f, h * 0.12f))
    drawRect(Color(0xFF1A0E08), topLeft = Offset(w * 0.53f, h * 0.2f), size = Size(w * 0.14f, h * 0.03f))
    drawRect(Color(0xFFFFB347).copy(alpha = glow), topLeft = Offset(w * 0.55f, h * 0.208f), size = Size(w * 0.1f, h * 0.014f))
    // hammer arm
    drawLine(Color(0xFF8A4A2A), Offset(w * 0.76f, h * 0.38f), Offset(w * 0.86f, h * 0.56f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    drawLine(Color(0xFF6E5A3A), Offset(w * 0.86f, h * 0.56f), Offset(w * 0.86f, h * 0.24f), strokeWidth = w * 0.02f)
    drawRoundRect(Color(0xFF6A6A78), topLeft = Offset(w * 0.8f, h * 0.18f), size = Size(w * 0.14f, h * 0.08f), cornerRadius = CornerRadius(w * 0.015f))
}

// ---- Chapter 19: The Starless Lake --------------------------------------------------------------

/** A shape of standing water rising out of a pool, rippling, with two points of reflected light for eyes. The elite (the Undertow) is darker and swirls. */
internal fun DrawScope.drawStillWater(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val water = if (elite) listOf(Color(0xFF3A5A8A), Color(0xFF0E1A34)) else listOf(Color(0xFF8AC0E8), Color(0xFF1E4A7A))
    drawOval(water[1].copy(alpha = 0.8f), topLeft = Offset(w * 0.12f, h * 0.8f), size = Size(w * 0.76f, h * 0.12f))
    val shape = Path().apply {
        moveTo(w * 0.26f, h * 0.86f)
        for (k in 0..6) {
            val y = h * (0.86f - k * 0.1f)
            lineTo(w * (0.3f + 0.03f * sin(t * TAU * 2 + k)), y)
        }
        quadraticTo(w * 0.5f, h * 0.12f, w * (0.7f + 0.03f * sin(t * TAU * 2)), h * 0.26f)
        for (k in 6 downTo 0) {
            val y = h * (0.86f - k * 0.1f)
            lineTo(w * (0.72f + 0.03f * sin(t * TAU * 2 + k + 2)), y)
        }
        close()
    }
    drawPath(shape, Brush.verticalGradient(water, startY = h * 0.18f, endY = h * 0.86f))
    // shimmer
    for (k in 0..2) drawLine(Color.White.copy(alpha = 0.3f), Offset(w * (0.4f + k * 0.1f), h * 0.36f), Offset(w * (0.4f + k * 0.1f), h * (0.5f + 0.1f * sin(t * TAU + k))), strokeWidth = w * 0.008f, cap = StrokeCap.Round)
    if (elite) for (r in 1..3) {
        drawArc(Color(0xFFBDF4FF).copy(alpha = 0.4f), (t * 360f * r) % 360f, 220f, false, topLeft = Offset(w * 0.5f - w * 0.05f * r, h * 0.6f - h * 0.04f * r), size = Size(w * 0.1f * r, h * 0.08f * r), style = Stroke(width = w * 0.01f))
    }
    for (side in SIDES) {
        val e = Offset(w * 0.5f + side * w * 0.06f, h * 0.3f)
        drawCircle(Color.White.copy(alpha = 0.3f), radius = w * 0.03f, center = e)
        drawCircle(Color.White, radius = w * 0.012f, center = e)
    }
}

/** The whole lake rising as a dark wave, a thousand drowned stars glimmering inside it, two pale moons for eyes. */
internal fun DrawScope.drawStarlessLake(t: Float) {
    val w = size.width; val h = size.height
    val rise = sin(t * TAU * 0.6f) * h * 0.02f
    translate(top = rise) {
        val wave = Path().apply {
            moveTo(w * 0.04f, h * 0.9f)
            cubicTo(w * 0.1f, h * 0.4f, w * 0.4f, h * 0.06f, w * 0.7f, h * 0.12f)
            cubicTo(w * 0.94f, h * 0.18f, w * 0.96f, h * 0.36f, w * 0.82f, h * 0.38f)
            cubicTo(w * 0.86f, h * 0.56f, w * 0.96f, h * 0.7f, w * 0.96f, h * 0.9f)
            close()
        }
        drawPath(wave, Brush.verticalGradient(listOf(Color(0xFF1E3A6A), Color(0xFF060A1A)), startY = h * 0.08f, endY = h * 0.9f))
        // foam crest
        drawPath(Path().apply { moveTo(w * 0.36f, h * 0.14f); cubicTo(w * 0.5f, h * 0.07f, w * 0.8f, h * 0.08f, w * 0.88f, h * 0.24f) }, Color(0xFFDDF0FF).copy(alpha = 0.7f), style = Stroke(width = w * 0.02f, cap = StrokeCap.Round))
        // drowned stars
        val rnd = kotlin.random.Random(19)
        repeat(16) { k ->
            val x = w * (0.2f + rnd.nextFloat() * 0.66f)
            val y = h * (0.4f + rnd.nextFloat() * 0.45f)
            val tw = 0.4f + 0.6f * ((sin(t * TAU * 2 + k * 1.7f) + 1) / 2)
            drawPath(starPath(x, y, w * (0.012f + rnd.nextFloat() * 0.012f), w * 0.005f), Palette.GoldPale.copy(alpha = tw))
        }
        // moon eyes
        for (side in SIDES) {
            val e = Offset(w * 0.6f + side * w * 0.09f, h * 0.26f)
            drawCircle(Color(0xFFDDE6FF).copy(alpha = 0.3f), radius = w * 0.05f, center = e)
            drawCircle(Color(0xFFF2F4FF), radius = w * 0.03f, center = e)
            drawCircle(Color(0xFF0E1226), radius = w * 0.024f, center = e + Offset(side * w * 0.012f, -h * 0.004f))
        }
    }
}

// ---- Chapter 20: Midnight Spire -----------------------------------------------------------------

/**
 * The Night Mother: a tall figure whose cloak is the midnight sky, with a crown of dead stars. [awakened] (her second
 * phase) burns: violet-red stars in the cloak, cracks of light in the crown, eyes ablaze and her hair lifting.
 */
internal fun DrawScope.drawNightMother(t: Float, awakened: Boolean) {
    val w = size.width; val h = size.height
    val breathe = sin(t * TAU) * h * 0.008f
    val starTint = if (awakened) Color(0xFFFF7AB8) else Color(0xFFDDE6FF)
    if (awakened) {
        val c = Offset(w * 0.5f, h * 0.4f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB04AE8).copy(alpha = 0.3f), Color.Transparent), center = c, radius = w * 0.55f), radius = w * 0.55f, center = c)
    }
    translate(top = breathe) {
        // hair behind, flowing
        for (side in SIDES) {
            val lift = if (awakened) 0.1f + 0.04f * sin(t * TAU * 2 + side) else 0.02f * sin(t * TAU + side)
            drawPath(Path().apply {
                moveTo(w * 0.5f, h * 0.12f)
                quadraticTo(w * (0.5f + side * (0.3f + lift)), h * 0.2f, w * (0.5f + side * (0.24f + lift)), h * 0.6f)
                lineTo(w * (0.5f + side * 0.12f), h * 0.4f)
                close()
            }, Color(0xFF1A1438))
        }
        // the sky cloak
        val cloak = Path().apply {
            moveTo(w * 0.5f, h * 0.22f)
            cubicTo(w * 0.24f, h * 0.3f, w * 0.08f, h * 0.7f, w * 0.04f, h * 0.94f)
            lineTo(w * 0.96f, h * 0.94f)
            cubicTo(w * 0.92f, h * 0.7f, w * 0.76f, h * 0.3f, w * 0.5f, h * 0.22f)
            close()
        }
        drawPath(cloak, Brush.verticalGradient(listOf(Color(0xFF2A2060), Color(0xFF06061A)), startY = h * 0.22f, endY = h * 0.94f))
        val rnd = kotlin.random.Random(20)
        repeat(18) { k ->
            val y = h * (0.36f + rnd.nextFloat() * 0.54f)
            val spread = (y - h * 0.22f) / (h * 0.72f)
            val x = w * (0.5f + (rnd.nextFloat() - 0.5f) * 0.8f * spread)
            val tw = 0.3f + 0.7f * ((sin(t * TAU * 1.5f + k * 2.1f) + 1) / 2)
            drawCircle(starTint.copy(alpha = tw), radius = w * (0.006f + rnd.nextFloat() * 0.008f), center = Offset(x, y))
        }
        // face
        drawOval(Color(0xFFD8D4EC), topLeft = Offset(w * 0.43f, h * 0.12f), size = Size(w * 0.14f, h * 0.16f))
        val eye = if (awakened) Color(0xFFFF7AB8) else Color(0xFF8AA8FF)
        val glow = 0.7f + 0.3f * sin(t * TAU * 2)
        for (side in SIDES) {
            val e = Offset(w * 0.5f + side * w * 0.03f, h * 0.19f)
            drawCircle(eye.copy(alpha = (if (awakened) 0.6f else 0.3f) * glow), radius = w * (if (awakened) 0.03f else 0.018f), center = e)
            drawOval(Color(0xFF14102A), topLeft = Offset(e.x - w * 0.014f, e.y - w * 0.006f), size = Size(w * 0.028f, w * 0.012f))
        }
        drawLine(Color(0xFF6A5A8A), Offset(w * 0.48f, h * 0.245f), Offset(w * 0.52f, h * 0.245f), strokeWidth = w * 0.008f, cap = StrokeCap.Round)
        // crown of dead stars
        for (k in -3..3) {
            val x = w * 0.5f + k * w * 0.035f
            val y = h * (0.1f - (3 - kotlin.math.abs(k)) * 0.012f)
            drawPath(starPath(x, y, w * 0.022f, w * 0.009f), Color(0xFF5A5670))
            if (awakened && k % 2 == 0) drawPath(starPath(x, y, w * 0.012f, w * 0.005f), Color(0xFFFF7AB8).copy(alpha = glow))
        }
        // hands
        for (side in SIDES) drawOval(Color(0xFFD8D4EC), topLeft = Offset(w * 0.5f + side * w * 0.2f - w * 0.03f, h * 0.56f), size = Size(w * 0.06f, h * 0.05f))
    }
}
