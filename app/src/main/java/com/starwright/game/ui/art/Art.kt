package com.starwright.game.ui.art

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.starwright.game.logic.EnemyLook
import com.starwright.game.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// All drawings here are original vector art drawn in code, sized to whatever box they're given.

private const val TAU = (2 * PI).toFloat()

private data class Star(val x: Float, val y: Float, val r: Float, val phase: Float)

/** Night-sky backdrop with twinkling stars. */
@Composable
fun Starfield(modifier: Modifier = Modifier, seed: Int = 7, count: Int = 80) {
    val stars = remember(seed, count) {
        val rnd = Random(seed)
        List(count) { Star(rnd.nextFloat(), rnd.nextFloat(), 0.4f + rnd.nextFloat() * rnd.nextFloat() * 1.4f, rnd.nextFloat()) }
    }
    val t by rememberInfiniteTransition(label = "twinkle").animateFloat(
        0f, 1f, infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "t",
    )
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Palette.Night, Color(0xFF1A2050), Color(0xFF2B2452))))
        val unit = min(min(size.width, size.height) / 320f, 3.5f)
        stars.forEach { s ->
            val a = 0.25f + 0.75f * abs(sin((t + s.phase) * TAU))
            drawCircle(Color.White.copy(alpha = a), radius = s.r * unit, center = Offset(s.x * size.width, s.y * size.height))
        }
    }
}

fun starPath(cx: Float, cy: Float, outer: Float, inner: Float, points: Int = 4, spin: Float = 0f): Path = Path().apply {
    val steps = points * 2
    for (i in 0 until steps) {
        val r = if (i % 2 == 0) outer else inner
        val a = spin + i * TAU / steps - TAU / 4
        val x = cx + r * cos(a)
        val y = cy + r * sin(a)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Gentle 0..1..0 loop used for idle motion. */
@Composable
fun rememberIdlePhase(periodMs: Int = 2400): Float {
    val t by rememberInfiniteTransition(label = "idle").animateFloat(
        0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )
    return t
}

// ---- Hero: Wren, apprentice star-cartographer ----------------------------------------------

/**
 * Wren. [vitality] is health remaining (0..1): below 60% she starts to slump and her star dims;
 * below 30% she sags low and breathes fast.
 */
/**
 * Wren. [charge] (0–1) is how strong the word she's about to cast is: the staff rises, its star swells and
 * takes on [chargeColor], and motes of light circle it.
 */
fun DrawScope.drawHero(t: Float, vitality: Float = 1f, charge: Float = 0f, chargeColor: Color = Palette.Gold) {
    val w = size.width
    val h = size.height
    val lift = charge * h * 0.07f
    val weary = ((0.6f - vitality) / 0.6f).coerceIn(0f, 1f)
    val pace = if (vitality < 0.3f) 2f else 1f
    val bob = sin(t * TAU * pace) * h * (0.012f + 0.01f * weary) + weary * h * 0.04f
    val glow = (0.7f + 0.3f * sin(t * TAU * 2)) * (1f - 0.65f * weary)

    drawOval(Color.Black.copy(alpha = 0.35f), topLeft = Offset(w * 0.16f, h * 0.9f), size = Size(w * 0.62f, h * 0.07f))
    if (charge > 0f) {
        // A pool of light gathers at her feet.
        drawOval(chargeColor.copy(alpha = 0.28f * charge * (0.8f + 0.2f * sin(t * TAU * 4))), topLeft = Offset(w * 0.08f, h * 0.86f), size = Size(w * 0.78f, h * 0.11f))
    }

    translate(top = bob) { scale(scaleX = 1f, scaleY = 1f - 0.08f * weary, pivot = Offset(w * 0.45f, h * 0.92f)) {
        // staff behind the body
        drawLine(Color(0xFF8A6A45), Offset(w * 0.8f, h * 0.22f - lift), Offset(w * 0.75f, h * 0.93f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)

        // cloak
        val cloak = Path().apply {
            moveTo(w * 0.47f, h * 0.3f)
            cubicTo(w * 0.28f, h * 0.38f, w * 0.2f, h * 0.7f, w * 0.15f, h * 0.92f)
            lineTo(w * 0.72f, h * 0.92f)
            cubicTo(w * 0.69f, h * 0.7f, w * 0.64f, h * 0.38f, w * 0.47f, h * 0.3f)
            close()
        }
        drawPath(cloak, Brush.verticalGradient(listOf(Color(0xFF2F8794), Color(0xFF1A4256)), startY = h * 0.3f, endY = h * 0.92f))
        // cloak hem stars
        for (i in 0..3) {
            drawPath(starPath(w * (0.24f + i * 0.13f), h * 0.86f, w * 0.022f, w * 0.008f), Palette.Gold.copy(alpha = 0.8f))
        }
        // scarf
        drawRoundRect(Palette.Gold, topLeft = Offset(w * 0.34f, h * 0.33f), size = Size(w * 0.27f, h * 0.045f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.02f))
        drawRect(Palette.Gold, topLeft = Offset(w * 0.37f, h * 0.36f), size = Size(w * 0.05f, h * 0.12f))

        // arm reaching to the staff
        val hand = Offset(w * 0.775f, h * 0.5f - lift * 0.6f)
        drawLine(Color(0xFF256B78), Offset(w * 0.55f, h * 0.45f), hand, strokeWidth = w * 0.07f, cap = StrokeCap.Round)
        drawCircle(Color(0xFFE8C9A8), radius = w * 0.035f, center = hand)

        // hood and face
        drawCircle(Color(0xFF2F8794), radius = w * 0.15f, center = Offset(w * 0.47f, h * 0.24f))
        val hoodTip = Path().apply {
            moveTo(w * 0.36f, h * 0.17f); lineTo(w * 0.28f, h * 0.06f); lineTo(w * 0.46f, h * 0.11f); close()
        }
        drawPath(hoodTip, Color(0xFF2F8794))
        drawCircle(Color(0xFF101C2C), radius = w * 0.1f, center = Offset(w * 0.5f, h * 0.255f))
        drawCircle(Palette.GoldPale, radius = w * 0.016f, center = Offset(w * 0.47f, h * 0.25f))
        drawCircle(Palette.GoldPale, radius = w * 0.016f, center = Offset(w * 0.55f, h * 0.25f))

        // star atop the staff
        val sc = Offset(w * 0.8f, h * 0.17f - lift)
        val halo = w * (0.26f + 0.26f * charge)
        val haloColor = lerp(Palette.Gold, chargeColor, charge)
        drawCircle(Brush.radialGradient(listOf(haloColor.copy(alpha = (0.55f * glow + 0.35f * charge).coerceAtMost(0.95f)), Color.Transparent), center = sc, radius = halo), radius = halo, center = sc)
        val grow = 1f + 0.6f * charge
        drawPath(
            starPath(sc.x, sc.y, w * 0.085f * grow, w * 0.028f * grow, spin = t * TAU / 8 * (1f + 3f * charge)),
            lerp(Palette.GoldPale, Color.White, charge * 0.6f).copy(alpha = (0.45f + 0.55f * (1f - weary) + charge).coerceAtMost(1f)),
        )
        // Motes circle the star, more of them the stronger the word.
        val motes = (charge * 9f).toInt()
        for (i in 0 until motes) {
            val a = t * TAU * 3f + i * TAU / motes
            val r = w * (0.17f + 0.04f * sin(t * TAU * 2f + i))
            val p = sc + Offset(cos(a) * r, sin(a) * r * 0.6f)
            drawPath(starPath(p.x, p.y, w * 0.03f, w * 0.01f), chargeColor.copy(alpha = 0.85f))
        }
    } }
}

/**
 * Fear, when the word being spelled would finish the enemy: drops of sweat run down and it shivers at the
 * edges. [dread] (0–1) grows with the overkill grade.
 */
fun DrawScope.drawFear(dread: Float, t: Float) {
    if (dread <= 0f) return
    val w = size.width
    val h = size.height
    val drop = Color(0xFFCFE8FF)
    listOf(Offset(0.74f, 0.2f) to 0f, Offset(0.28f, 0.26f) to 0.45f).forEach { (at, phase) ->
        val q = (t * 3f + phase) % 1f
        val c = Offset(w * at.x, h * at.y + q * h * 0.1f)
        val r = w * 0.025f
        val a = dread * 0.9f * (1f - q)
        drawPath(Path().apply { moveTo(c.x, c.y - r * 2.2f); lineTo(c.x - r, c.y); lineTo(c.x + r, c.y); close() }, drop.copy(alpha = a))
        drawCircle(drop.copy(alpha = a), radius = r, center = c)
    }
    // Shiver marks on both sides, flickering.
    val flick = 0.5f + 0.5f * sin(t * TAU * 10f)
    for (side in listOf(-1f, 1f)) {
        for (k in 0 until 3) {
            val x = w * (0.5f + side * (0.44f + k * 0.035f))
            val y = h * (0.4f + k * 0.05f)
            drawArc(
                Color.White.copy(alpha = dread * 0.6f * flick),
                startAngle = if (side < 0) 120f else -60f, sweepAngle = 120f, useCenter = false,
                topLeft = Offset(x - w * 0.04f, y - h * 0.05f), size = Size(w * 0.08f, h * 0.1f),
                style = Stroke(width = w * 0.012f, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Damage shown on any enemy: below 60% health, cracks open and starlight leaks out of them;
 * below 30%, more cracks and motes of light drift off.
 */
fun DrawScope.drawWounds(vitality: Float, t: Float) {
    if (vitality >= 0.6f) return
    val w = size.width
    val h = size.height
    val severity = ((0.6f - vitality) / 0.6f).coerceIn(0f, 1f)
    val light = Palette.GoldPale.copy(alpha = 0.35f + 0.55f * severity)
    val crack = Path().apply {
        moveTo(w * 0.40f, h * 0.30f); lineTo(w * 0.48f, h * 0.42f); lineTo(w * 0.43f, h * 0.50f); lineTo(w * 0.53f, h * 0.63f)
        moveTo(w * 0.48f, h * 0.42f); lineTo(w * 0.58f, h * 0.39f)
    }
    drawPath(crack, light, style = Stroke(width = w * 0.014f, cap = StrokeCap.Round))
    if (vitality < 0.3f) {
        val crack2 = Path().apply {
            moveTo(w * 0.62f, h * 0.52f); lineTo(w * 0.56f, h * 0.60f); lineTo(w * 0.63f, h * 0.70f)
            moveTo(w * 0.34f, h * 0.58f); lineTo(w * 0.40f, h * 0.66f)
        }
        drawPath(crack2, light, style = Stroke(width = w * 0.012f, cap = StrokeCap.Round))
        for (i in 0 until 7) {
            val p = (t * 1.5f + i / 7f) % 1f
            val x = w * (0.35f + (i * 0.11f) % 0.32f) + sin((p + i) * TAU) * w * 0.02f
            drawCircle(Palette.GoldPale.copy(alpha = 1f - p), radius = w * 0.012f, center = Offset(x, h * (0.6f - p * 0.55f)))
        }
    }
}

// ---- Enemies -------------------------------------------------------------------------------

fun DrawScope.drawEnemy(look: EnemyLook, t: Float) {
    drawOval(Color.Black.copy(alpha = 0.35f), topLeft = Offset(size.width * 0.18f, size.height * 0.9f), size = Size(size.width * 0.64f, size.height * 0.07f))
    when (look) {
        EnemyLook.WISP -> drawWisp(t)
        EnemyLook.MOTH -> drawMoth(t)
        EnemyLook.LURKER -> drawLurker(t)
        EnemyLook.OWL -> drawOwl(t)
        EnemyLook.JACKAL -> drawJackal(t)
        EnemyLook.KING -> drawKing(t)
    }
}

private fun DrawScope.eyes(cx: Float, cy: Float, gap: Float, r: Float, white: Color = Color.White, pupil: Color = Palette.Ink, look: Float = -0.35f) {
    for (side in listOf(-1, 1)) {
        val c = Offset(cx + side * gap, cy)
        drawCircle(white, radius = r, center = c)
        drawCircle(pupil, radius = r * 0.5f, center = Offset(c.x + look * r, c.y + r * 0.1f))
    }
}

private fun DrawScope.drawWisp(t: Float) {
    val w = size.width; val h = size.height
    val bob = sin(t * TAU) * h * 0.03f
    translate(top = bob) {
        val c = Offset(w * 0.5f, h * 0.45f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8E6BFF).copy(alpha = 0.45f), Color.Transparent), center = c, radius = w * 0.45f), radius = w * 0.45f, center = c)
        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.45f)
            cubicTo(w * 0.24f, h * 0.18f, w * 0.76f, h * 0.18f, w * 0.76f, h * 0.45f)
            val wave = sin(t * TAU * 2) * w * 0.05f
            cubicTo(w * 0.76f, h * 0.62f, w * 0.66f + wave, h * 0.7f, w * 0.6f + wave, h * 0.86f)
            cubicTo(w * 0.52f, h * 0.74f, w * 0.48f - wave, h * 0.82f, w * 0.42f - wave, h * 0.72f)
            cubicTo(w * 0.32f, h * 0.68f, w * 0.24f, h * 0.6f, w * 0.24f, h * 0.45f)
            close()
        }
        drawPath(body, Brush.verticalGradient(listOf(Color(0xFF4B3A8F), Color(0xFF1C1640)), startY = h * 0.2f, endY = h * 0.86f))
        eyes(w * 0.5f, h * 0.4f, w * 0.09f, w * 0.055f)
        val mouth = Path().apply {
            moveTo(w * 0.42f, h * 0.53f); lineTo(w * 0.46f, h * 0.5f); lineTo(w * 0.5f, h * 0.535f); lineTo(w * 0.54f, h * 0.5f); lineTo(w * 0.58f, h * 0.53f)
        }
        drawPath(mouth, Palette.Ink, style = Stroke(width = w * 0.018f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawMoth(t: Float) {
    val w = size.width; val h = size.height
    val flap = 0.78f + 0.22f * abs(sin(t * TAU * 2))
    val body = Offset(w * 0.5f, h * 0.48f)
    scale(scaleX = flap, scaleY = 1f, pivot = body) {
        for (side in listOf(-1f, 1f)) {
            rotate(side * -28f, pivot = body) {
                drawOval(Brush.radialGradient(listOf(Color(0xFF7B6A8E), Color(0xFF3B3150)), center = Offset(body.x + side * w * 0.2f, body.y - h * 0.12f), radius = w * 0.25f),
                    topLeft = Offset(body.x + (if (side < 0) -w * 0.44f else w * 0.02f), body.y - h * 0.3f), size = Size(w * 0.42f, h * 0.32f))
            }
            rotate(side * 22f, pivot = body) {
                drawOval(Color(0xFF4A3E5E), topLeft = Offset(body.x + (if (side < 0) -w * 0.32f else w * 0.02f), body.y - h * 0.02f), size = Size(w * 0.3f, h * 0.24f))
            }
            // eye-spot on the upper wing
            drawCircle(Color(0xFFD9CFA0), radius = w * 0.05f, center = Offset(body.x + side * w * 0.24f, body.y - h * 0.15f))
            drawCircle(Color(0xFF2B2238), radius = w * 0.025f, center = Offset(body.x + side * w * 0.24f, body.y - h * 0.15f))
        }
    }
    drawOval(Color(0xFF2B2238), topLeft = Offset(w * 0.45f, h * 0.36f), size = Size(w * 0.1f, h * 0.36f))
    drawCircle(Color(0xFF3A2F4C), radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.33f))
    for (side in listOf(-1f, 1f)) {
        val antenna = Path().apply {
            moveTo(w * 0.5f + side * w * 0.03f, h * 0.28f)
            quadraticTo(w * 0.5f + side * w * 0.08f, h * 0.14f, w * 0.5f + side * w * 0.16f, h * 0.12f)
        }
        drawPath(antenna, Color(0xFF3A2F4C), style = Stroke(width = w * 0.015f, cap = StrokeCap.Round))
        drawCircle(Color(0xFFFFB347), radius = w * 0.018f, center = Offset(w * 0.5f + side * w * 0.03f, h * 0.32f))
    }
}

private fun DrawScope.drawLurker(t: Float) {
    val w = size.width; val h = size.height
    val rise = sin(t * TAU) * h * 0.02f
    translate(top = rise) {
        for (side in listOf(-1f, 1f)) {
            val sway = sin(t * TAU + side) * w * 0.05f
            val tentacle = Path().apply {
                moveTo(w * 0.5f + side * w * 0.18f, h * 0.7f)
                cubicTo(w * 0.5f + side * w * 0.38f, h * 0.62f, w * 0.5f + side * w * 0.3f + sway, h * 0.38f, w * 0.5f + side * w * 0.42f + sway, h * 0.3f)
            }
            drawPath(tentacle, Color(0xFF2E6E66), style = Stroke(width = w * 0.06f, cap = StrokeCap.Round))
        }
        val dome = Path().apply {
            moveTo(w * 0.22f, h * 0.78f)
            cubicTo(w * 0.22f, h * 0.3f, w * 0.78f, h * 0.3f, w * 0.78f, h * 0.78f)
            close()
        }
        drawPath(dome, Brush.verticalGradient(listOf(Color(0xFF3F8F84), Color(0xFF173D3E)), startY = h * 0.35f, endY = h * 0.78f))
        listOf(0.33f to 0.55f, 0.66f to 0.6f, 0.4f to 0.68f, 0.6f to 0.48f).forEach { (x, y) ->
            drawCircle(Color(0xFF5FB3A5).copy(alpha = 0.6f), radius = w * 0.022f, center = Offset(w * x, h * y))
        }
        val eye = Offset(w * 0.5f, h * 0.52f)
        drawCircle(Color(0xFFF4F1D0), radius = w * 0.1f, center = eye)
        drawCircle(Color(0xFFE2B33C), radius = w * 0.07f, center = Offset(eye.x - w * 0.02f, eye.y))
        drawOval(Palette.Ink, topLeft = Offset(eye.x - w * 0.033f, eye.y - w * 0.06f), size = Size(w * 0.025f, w * 0.12f))
    }
    for (i in 0..2) {
        val y = h * (0.76f + i * 0.05f)
        val water = Path().apply {
            moveTo(w * 0.08f, y)
            var x = w * 0.08f
            var up = true
            while (x < w * 0.92f) {
                val nx = x + w * 0.1f
                quadraticTo(x + w * 0.05f, y + (if (up) -1 else 1) * h * 0.025f + sin(t * TAU + i) * h * 0.008f, nx, y)
                x = nx; up = !up
            }
        }
        drawPath(water, Color(0xFF6FD3C7).copy(alpha = 0.55f - i * 0.12f), style = Stroke(width = w * 0.018f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawOwl(t: Float) {
    val w = size.width; val h = size.height
    val tilt = sin(t * TAU) * 4f
    rotate(tilt, pivot = Offset(w * 0.5f, h * 0.85f)) {
        for (side in listOf(-1f, 1f)) {
            val tuft = Path().apply {
                moveTo(w * 0.5f + side * w * 0.12f, h * 0.22f); lineTo(w * 0.5f + side * w * 0.26f, h * 0.08f); lineTo(w * 0.5f + side * w * 0.26f, h * 0.27f); close()
            }
            drawPath(tuft, Color(0xFF8A4A2A))
            drawOval(Color(0xFF6E3A22), topLeft = Offset(w * 0.5f + (if (side < 0) -w * 0.36f else w * 0.2f), h * 0.36f), size = Size(w * 0.16f, h * 0.44f))
        }
        drawOval(Brush.verticalGradient(listOf(Color(0xFFC0743F), Color(0xFF6E3A22)), startY = h * 0.18f, endY = h * 0.88f),
            topLeft = Offset(w * 0.22f, h * 0.18f), size = Size(w * 0.56f, h * 0.7f))
        drawOval(Color(0xFFD9A066), topLeft = Offset(w * 0.34f, h * 0.48f), size = Size(w * 0.32f, h * 0.34f))
        // chest gear
        val g = Offset(w * 0.5f, h * 0.65f)
        rotate(t * 360f, pivot = g) {
            for (i in 0 until 8) {
                rotate(i * 45f, pivot = g) {
                    drawRect(Color(0xFF8A5A2E), topLeft = Offset(g.x - w * 0.018f, g.y - w * 0.1f), size = Size(w * 0.036f, w * 0.05f))
                }
            }
            drawCircle(Color(0xFF8A5A2E), radius = w * 0.07f, center = g)
            drawCircle(Color(0xFFD9A066), radius = w * 0.025f, center = g)
        }
        // brass-ringed eyes
        for (side in listOf(-1f, 1f)) {
            val c = Offset(w * 0.5f + side * w * 0.12f, h * 0.36f)
            drawCircle(Color(0xFFE0B060), radius = w * 0.1f, center = c)
            drawCircle(Color(0xFF241A14), radius = w * 0.075f, center = c)
            drawCircle(Color(0xFFFF8A3D), radius = w * 0.035f, center = Offset(c.x - w * 0.015f, c.y))
        }
        val beak = Path().apply { moveTo(w * 0.46f, h * 0.43f); lineTo(w * 0.54f, h * 0.43f); lineTo(w * 0.5f, h * 0.51f); close() }
        drawPath(beak, Color(0xFFE0B060))
    }
}

private fun DrawScope.drawJackal(t: Float) {
    val w = size.width; val h = size.height
    // sparks drifting upward
    for (i in 0 until 9) {
        val p = (t + i / 9f) % 1f
        val x = w * (0.2f + (i * 37 % 60) / 100f) + sin((p + i) * TAU) * w * 0.03f
        val y = h * (0.85f - p * 0.8f)
        drawCircle(Color(0xFFFFB347).copy(alpha = 1f - p), radius = w * 0.012f, center = Offset(x, y))
    }
    val breathe = 1f + 0.02f * sin(t * TAU * 2)
    scale(breathe, pivot = Offset(w * 0.5f, h * 0.9f)) {
        val body = Path().apply {
            moveTo(w * 0.3f, h * 0.9f)
            cubicTo(w * 0.24f, h * 0.6f, w * 0.36f, h * 0.48f, w * 0.5f, h * 0.48f)
            cubicTo(w * 0.64f, h * 0.48f, w * 0.76f, h * 0.6f, w * 0.7f, h * 0.9f)
            close()
        }
        drawPath(body, Brush.verticalGradient(listOf(Color(0xFF3A2424), Color(0xFF1C1212)), startY = h * 0.48f, endY = h * 0.9f))
        // glowing cracks
        val crack = Path().apply {
            moveTo(w * 0.42f, h * 0.58f); lineTo(w * 0.46f, h * 0.68f); lineTo(w * 0.41f, h * 0.76f); lineTo(w * 0.45f, h * 0.86f)
            moveTo(w * 0.6f, h * 0.6f); lineTo(w * 0.56f, h * 0.7f); lineTo(w * 0.61f, h * 0.8f)
        }
        drawPath(crack, Color(0xFFFF7A3D), style = Stroke(width = w * 0.014f, cap = StrokeCap.Round))
        val head = Path().apply {
            moveTo(w * 0.5f, h * 0.58f)
            lineTo(w * 0.36f, h * 0.38f)
            lineTo(w * 0.3f, h * 0.1f)
            lineTo(w * 0.43f, h * 0.24f)
            lineTo(w * 0.57f, h * 0.24f)
            lineTo(w * 0.7f, h * 0.1f)
            lineTo(w * 0.64f, h * 0.38f)
            close()
        }
        drawPath(head, Brush.verticalGradient(listOf(Color(0xFFFF8C42), Color(0xFF8C2A1E)), startY = h * 0.1f, endY = h * 0.58f))
        for (side in listOf(-1f, 1f)) {
            val ear = Path().apply {
                moveTo(w * 0.5f + side * w * 0.17f, h * 0.15f); lineTo(w * 0.5f + side * w * 0.12f, h * 0.25f); lineTo(w * 0.5f + side * w * 0.09f, h * 0.24f); close()
            }
            drawPath(ear, Color(0xFF4A1A14))
            val eye = Path().apply {
                moveTo(w * 0.5f + side * w * 0.03f, h * 0.36f); lineTo(w * 0.5f + side * w * 0.11f, h * 0.32f); lineTo(w * 0.5f + side * w * 0.09f, h * 0.37f); close()
            }
            drawPath(eye, Color(0xFFFFE36E))
        }
        drawCircle(Palette.Ink, radius = w * 0.022f, center = Offset(w * 0.5f, h * 0.55f))
    }
}

private fun DrawScope.drawKing(t: Float) {
    val w = size.width; val h = size.height
    val c = Offset(w * 0.5f, h * 0.45f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF5A2C8C).copy(alpha = 0.55f), Color.Transparent), center = c, radius = w * 0.55f), radius = w * 0.55f, center = c)
    val sway = sin(t * TAU) * w * 0.015f
    val cape = Path().apply {
        moveTo(w * 0.5f, h * 0.3f)
        cubicTo(w * 0.2f + sway, h * 0.4f, w * 0.1f, h * 0.7f, w * 0.06f + sway, h * 0.92f)
        lineTo(w * 0.94f + sway, h * 0.92f)
        cubicTo(w * 0.9f, h * 0.7f, w * 0.8f - sway, h * 0.4f, w * 0.5f, h * 0.3f)
        close()
    }
    drawPath(cape, Brush.verticalGradient(listOf(Color(0xFF2A1F45), Color(0xFF0C0818)), startY = h * 0.3f, endY = h * 0.92f))
    drawPath(cape, Color(0xFF7A4FC0).copy(alpha = 0.6f), style = Stroke(width = w * 0.012f))
    // the dead lantern on a chain
    val lx = w * 0.24f + sway * 2
    drawLine(Color(0xFF6B6680), Offset(w * 0.32f, h * 0.5f), Offset(lx, h * 0.66f), strokeWidth = w * 0.01f)
    drawRoundRect(Color(0xFF3B3650), topLeft = Offset(lx - w * 0.05f, h * 0.66f), size = Size(w * 0.1f, h * 0.13f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.02f))
    drawRoundRect(Color(0xFF14111F), topLeft = Offset(lx - w * 0.032f, h * 0.68f), size = Size(w * 0.064f, h * 0.09f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.01f))
    // head
    drawCircle(Color(0xFF0E0A1A), radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.27f))
    val flicker = 0.6f + 0.4f * abs(sin(t * TAU * 3))
    for (side in listOf(-1f, 1f)) {
        drawOval(Color(0xFFE6E0FF).copy(alpha = flicker), topLeft = Offset(w * 0.5f + side * w * 0.055f - w * 0.03f, h * 0.25f), size = Size(w * 0.06f, h * 0.035f))
    }
    // crown of snuffed-out stars
    drawRect(Color(0xFF4B4566), topLeft = Offset(w * 0.37f, h * 0.13f), size = Size(w * 0.26f, h * 0.035f))
    for (i in 0..4) {
        val x = w * (0.38f + i * 0.06f)
        val y = h * (0.1f - if (i == 2) 0.03f else 0f)
        drawLine(Color(0xFF4B4566), Offset(x, h * 0.14f), Offset(x, y), strokeWidth = w * 0.012f)
        val lit = i == ((t * 5).toInt() % 5)
        drawPath(starPath(x, y, w * 0.03f, w * 0.011f), if (lit) Palette.Gold.copy(alpha = 0.5f) else Color(0xFF6E6888))
    }
}
