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
import androidx.compose.ui.geometry.CornerRadius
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

/**
 * Draws an enemy. [elite] adds a rose aura (and darker colors for creatures with an elite look). [stage] is how many of
 * its later stages it has reached: a finale's second phase, or how many rooks of the Parliament have fallen.
 */
fun DrawScope.drawEnemy(look: EnemyLook, t: Float, elite: Boolean = false, stage: Int = 0) {
    val awakened = stage > 0
    drawOval(Color.Black.copy(alpha = 0.35f), topLeft = Offset(size.width * 0.18f, size.height * 0.9f), size = Size(size.width * 0.64f, size.height * 0.07f))
    if (elite) {
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        val pulse = 0.85f + 0.15f * sin(t * TAU * 2)
        drawCircle(Brush.radialGradient(listOf(Palette.Rose.copy(alpha = 0.38f * pulse), Color.Transparent), center = c, radius = size.minDimension * 0.55f), radius = size.minDimension * 0.55f, center = c)
    }
    when (look) {
        EnemyLook.WISP -> drawWisp(t)
        EnemyLook.MOTH -> drawMoth(t)
        EnemyLook.LURKER -> drawLurker(t)
        EnemyLook.OWL -> drawOwl(t)
        EnemyLook.JACKAL -> drawJackal(t)
        EnemyLook.KING -> drawKing(t)
        EnemyLook.REEDLING -> drawReedling(t)
        EnemyLook.BOG_LANTERN -> drawBogLantern(t)
        EnemyLook.MIRE_TOAD -> drawMireToad(t, elite)
        EnemyLook.MARSH_MOTHER -> drawMarshMother(t)
        EnemyLook.POCKET_IMP -> drawPocketImp(t, elite)
        EnemyLook.WAX_WRAITH -> drawWaxWraith(t)
        EnemyLook.CANDLEMONGER -> drawCandlemonger(t)
        EnemyLook.GRIST_GOLEM -> drawGristGolem(t, elite)
        EnemyLook.SCARECROW -> drawScarecrow(t, burning = false)
        EnemyLook.SMOLDERING_HUSK -> drawScarecrow(t, burning = true)
        EnemyLook.MILLSTONE_GIANT -> drawMillstoneGiant(t)
        EnemyLook.MILL_WISP -> drawWisp(t, floury = true)
        EnemyLook.EMBER_HARE -> drawEmberHare(t, elite)
        EnemyLook.CINDER_MATRIARCH -> drawCinderMatriarch(t)
        EnemyLook.BARROW_SHADE -> drawBarrowShade(t)
        EnemyLook.TOMB_BEETLE -> drawTombBeetle(t)
        EnemyLook.THORNBACK -> drawThornback(t, elite)
        EnemyLook.BARROWWIGHT -> drawBarrowwight(t)
        EnemyLook.WICK -> drawWick(t)
        EnemyLook.NIGHT_OWLET -> drawNightOwlet(t, elite)
        EnemyLook.MOONHORN -> drawMoonhorn(t)
        EnemyLook.GORGE_ECHO -> drawGorgeEcho(t, elite)
        EnemyLook.GORGE_CHOIR -> drawGorgeChoir(t)
        EnemyLook.GATE_SENTINEL -> drawGateSentinel(t, elite)
        EnemyLook.DUSK_WARDEN -> drawDuskWarden(t, awakened)
        EnemyLook.HUSH_BAT -> drawHushBat(t, elite)
        EnemyLook.NIGHT_HERON -> drawNightHeron(t)
        EnemyLook.BRAMBLE_KNIGHT -> drawBrambleKnight(t, elite)
        EnemyLook.ANTLERED_HUSH -> drawAntleredHush(t)
        EnemyLook.GLOWCAP -> drawGlowcap(t, elite)
        EnemyLook.MINE_WIGHT -> drawMineWight(t, elite)
        EnemyLook.MYCELIAL_CROWN -> drawMycelialCrown(t)
        EnemyLook.FROST_LYNX -> drawFrostLynx(t, elite)
        EnemyLook.RIMELING -> drawRimeling(t)
        EnemyLook.RIME_WIDOW -> drawRimeWidow(t)
        EnemyLook.BELLRINGER -> drawBellringer(t, elite)
        EnemyLook.EEL -> drawEel(t)
        EnemyLook.BELL_BELOW -> drawBellBelow(t)
        EnemyLook.THORN_SOW -> drawThornSow(t)
        EnemyLook.BRIAR_DUKE -> drawBriarDuke(t)
        EnemyLook.MOTH_ACOLYTE -> drawMothAcolyte(t, elite)
        EnemyLook.SPIRE_GARGOYLE -> drawSpireGargoyle(t, elite)
        EnemyLook.MOTH_ABBESS -> drawMothAbbess(t)
        EnemyLook.ROOK -> drawRook(t)
        EnemyLook.ROOK_PARLIAMENT -> drawRookParliament(t, stage)
        EnemyLook.FOREMAN -> drawForeman(t)
        EnemyLook.STILL_WATER -> drawStillWater(t, elite)
        EnemyLook.STARLESS_LAKE -> drawStarlessLake(t)
        EnemyLook.NIGHT_MOTHER -> drawNightMother(t, awakened)
    }
}

// ---- Chapter 2: Saltmarsh Reach ----------------------------------------------------------------

/** A cattail sprite on a reed stalk, swaying, with leaf arms and root feet. */
private fun DrawScope.drawReedling(t: Float) {
    val w = size.width; val h = size.height
    val base = Offset(w * 0.5f, h * 0.88f)
    rotate(sin(t * TAU) * 5f, pivot = base) {
        // root feet
        for (k in -1..1) {
            val root = Path().apply { moveTo(w * 0.5f, h * 0.84f); quadraticTo(w * (0.5f + k * 0.08f), h * 0.9f, w * (0.5f + k * 0.16f), h * 0.9f) }
            drawPath(root, Color(0xFF5A3E22), style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))
        }
        // stalk
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF7CB866), Color(0xFF3F6E3A)), startY = h * 0.42f, endY = h * 0.86f),
            topLeft = Offset(w * 0.46f, h * 0.42f), size = Size(w * 0.08f, h * 0.44f), cornerRadius = CornerRadius(w * 0.04f))
        // leaf arms, waving
        for (side in listOf(-1f, 1f)) {
            val wave = sin(t * TAU * 2 + side) * h * 0.03f
            val leaf = Path().apply {
                moveTo(w * 0.5f, h * 0.62f)
                quadraticTo(w * (0.5f + side * 0.2f), h * 0.6f + wave, w * (0.5f + side * 0.34f), h * 0.4f + wave)
                quadraticTo(w * (0.5f + side * 0.22f), h * 0.56f + wave, w * 0.5f, h * 0.68f)
                close()
            }
            drawPath(leaf, Color(0xFF5FA35A))
        }
        // cattail head
        drawOval(Brush.verticalGradient(listOf(Color(0xFF9A6634), Color(0xFF5A3A1C)), startY = h * 0.1f, endY = h * 0.48f),
            topLeft = Offset(w * 0.35f, h * 0.1f), size = Size(w * 0.3f, h * 0.4f))
        drawLine(Color(0xFF7CB866), Offset(w * 0.5f, h * 0.1f), Offset(w * 0.52f, h * 0.02f), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
        for (k in 0..4) drawLine(Color(0xFF7A4E26), Offset(w * 0.38f, h * (0.18f + k * 0.065f)), Offset(w * 0.62f, h * (0.18f + k * 0.065f)), strokeWidth = w * 0.006f)
        eyes(w * 0.5f, h * 0.3f, w * 0.06f, w * 0.042f, look = 0.2f)
        drawLine(Palette.Ink, Offset(w * 0.46f, h * 0.38f), Offset(w * 0.54f, h * 0.37f), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
    }
}

/** A marsh light in a cage of twisted roots, bobbing, with wisps trailing below. */
private fun DrawScope.drawBogLantern(t: Float) {
    val w = size.width; val h = size.height
    val bob = sin(t * TAU) * h * 0.04f
    translate(top = bob) {
        val c = Offset(w * 0.5f, h * 0.45f)
        val flicker = 0.8f + 0.2f * sin(t * TAU * 5)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB8FF9A).copy(alpha = 0.55f * flicker), Color.Transparent), center = c, radius = w * 0.46f), radius = w * 0.46f, center = c)
        // wisps
        for (k in 0..2) {
            val x = w * (0.42f + k * 0.08f)
            val tail = Path().apply {
                moveTo(x, h * 0.62f)
                quadraticTo(x + sin(t * TAU * 2 + k) * w * 0.06f, h * 0.72f, x - w * 0.02f, h * (0.84f - k * 0.03f))
            }
            drawPath(tail, Color(0xFFB8FF9A).copy(alpha = 0.45f), style = Stroke(width = w * 0.02f, cap = StrokeCap.Round))
        }
        // root cage: the inner bars pass behind the light, the outer ones in front, so the face stays clear
        fun bar(k: Int, alpha: Float) {
            val path = Path().apply {
                moveTo(c.x + k * w * 0.02f, c.y - h * 0.24f)
                quadraticTo(c.x + k * w * 0.13f, c.y, c.x + k * w * 0.03f, c.y + h * 0.22f)
            }
            drawPath(path, Color(0xFF4A3420).copy(alpha = alpha), style = Stroke(width = w * 0.02f, cap = StrokeCap.Round))
        }
        bar(-1, 0.8f); bar(1, 0.8f)
        // the light
        drawCircle(Brush.radialGradient(listOf(Color(0xFFF2FFD8), Color(0xFF8FE07A)), center = c, radius = w * 0.17f), radius = w * 0.17f, center = c)
        eyes(c.x, c.y, w * 0.06f, w * 0.03f, white = Color(0xFF1E3A1E), pupil = Color(0xFFE8FF9A), look = 0f)
        val grin = Path().apply { moveTo(c.x - w * 0.06f, c.y + h * 0.06f); quadraticTo(c.x, c.y + h * 0.1f, c.x + w * 0.06f, c.y + h * 0.06f) }
        drawPath(grin, Color(0xFF1E3A1E), style = Stroke(width = w * 0.014f, cap = StrokeCap.Round))
        bar(-2, 1f); bar(2, 1f)
        // hook
        val hook = Path().apply { moveTo(c.x, c.y - h * 0.24f); cubicTo(c.x, c.y - h * 0.34f, c.x + w * 0.1f, c.y - h * 0.34f, c.x + w * 0.08f, c.y - h * 0.28f) }
        drawPath(hook, Color(0xFF4A3420), style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
    }
}

/** A squat, wide toad with a pulsing throat. The elite (Old Snapjaw) is darker, with a toothy jaw. */
private fun DrawScope.drawMireToad(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val breathe = 0.5f + 0.5f * sin(t * TAU * 1.5f)
    val skin = if (elite) listOf(Color(0xFF55603A), Color(0xFF262C18)) else listOf(Color(0xFF7D8C44), Color(0xFF3E4A22))
    // back legs
    for (side in listOf(-1f, 1f)) drawOval(skin[1], topLeft = Offset(w * 0.5f + (if (side < 0) -w * 0.44f else w * 0.2f), h * 0.66f), size = Size(w * 0.24f, h * 0.2f))
    // body
    drawOval(Brush.verticalGradient(skin, startY = h * 0.38f, endY = h * 0.9f), topLeft = Offset(w * 0.16f, h * 0.38f), size = Size(w * 0.68f, h * 0.5f))
    // throat sac
    drawOval(Color(0xFFC8C27A).copy(alpha = 0.85f), topLeft = Offset(w * (0.36f - 0.02f * breathe), h * (0.62f - 0.01f * breathe)), size = Size(w * (0.28f + 0.04f * breathe), h * (0.16f + 0.04f * breathe)))
    // mud spots
    listOf(0.28f to 0.52f, 0.7f to 0.5f, 0.24f to 0.66f, 0.76f to 0.68f, 0.6f to 0.44f).forEach { (x, y) ->
        drawCircle(Color(0xFF3A2E1C).copy(alpha = 0.55f), radius = w * 0.025f, center = Offset(w * x, h * y))
    }
    // eyes on top, with sideways pupils
    for (side in listOf(-1f, 1f)) {
        val e = Offset(w * 0.5f + side * w * 0.17f, h * 0.4f)
        drawCircle(skin[0], radius = w * 0.1f, center = e)
        drawCircle(if (elite) Color(0xFFFF8A5C) else Color(0xFFE8D25A), radius = w * 0.068f, center = e)
        drawOval(Palette.Ink, topLeft = Offset(e.x - w * 0.05f, e.y - w * 0.016f), size = Size(w * 0.1f, w * 0.032f))
    }
    // wide mouth
    val mouth = Path().apply { moveTo(w * 0.28f, h * 0.56f); quadraticTo(w * 0.5f, h * 0.62f, w * 0.72f, h * 0.56f) }
    drawPath(mouth, Palette.Ink, style = Stroke(width = w * 0.018f, cap = StrokeCap.Round))
    if (elite) for (k in 0..5) {
        val x = w * (0.33f + k * 0.07f)
        val y = h * 0.56f + (1 - abs((k - 2.5f) / 2.5f)) * h * 0.04f
        drawPath(Path().apply { moveTo(x - w * 0.018f, y); lineTo(x, y + h * 0.035f); lineTo(x + w * 0.018f, y); close() }, Color(0xFFF2EBD0))
    }
    // front feet
    for (side in listOf(-1f, 1f)) drawOval(skin[0], topLeft = Offset(w * 0.5f + side * w * 0.2f - w * 0.07f, h * 0.82f), size = Size(w * 0.14f, h * 0.07f))
}

/** A tall figure of reeds and moss with willow hair, glowing eyes and a cattail staff; fireflies circle her. */
private fun DrawScope.drawMarshMother(t: Float) {
    val w = size.width; val h = size.height
    val sway = sin(t * TAU) * 2.5f
    rotate(sway, pivot = Offset(w * 0.5f, h * 0.9f)) {
        // staff
        drawLine(Color(0xFF6E4A26), Offset(w * 0.76f, h * 0.16f), Offset(w * 0.72f, h * 0.9f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        drawOval(Color(0xFF7A4E26), topLeft = Offset(w * 0.72f, h * 0.06f), size = Size(w * 0.08f, h * 0.16f))
        // robe of reeds
        val robe = Path().apply {
            moveTo(w * 0.5f, h * 0.26f)
            cubicTo(w * 0.3f, h * 0.34f, w * 0.22f, h * 0.7f, w * 0.16f, h * 0.9f)
            lineTo(w * 0.84f, h * 0.9f)
            cubicTo(w * 0.78f, h * 0.7f, w * 0.7f, h * 0.34f, w * 0.5f, h * 0.26f)
            close()
        }
        drawPath(robe, Brush.verticalGradient(listOf(Color(0xFF4F7A46), Color(0xFF233A22)), startY = h * 0.26f, endY = h * 0.9f))
        for (k in 0..6) {
            val x = w * (0.24f + k * 0.087f)
            drawLine(Color(0xFF6E9A5E).copy(alpha = 0.5f), Offset(x, h * 0.88f), Offset(w * 0.5f + (x - w * 0.5f) * 0.5f, h * 0.42f), strokeWidth = w * 0.01f)
        }
        // moss collar
        drawOval(Color(0xFF7FA35A), topLeft = Offset(w * 0.36f, h * 0.3f), size = Size(w * 0.28f, h * 0.08f))
        // willow hair: strands part at the crown and sweep out past the shoulders, leaving the face clear
        for (k in 0..9) {
            val side = if (k < 5) -1f else 1f
            val spread = (k % 5) / 4f
            val x0 = w * (0.5f + side * (0.02f + spread * 0.08f))
            val drift = sin(t * TAU + k * 0.7f) * w * 0.02f
            val strand = Path().apply {
                moveTo(x0, h * 0.11f)
                quadraticTo(w * (0.5f + side * (0.16f + spread * 0.1f)), h * 0.14f, w * (0.5f + side * (0.2f + spread * 0.14f)) + drift, h * (0.42f + spread * 0.1f))
            }
            drawPath(strand, Color(0xFF8DB86A), style = Stroke(width = w * 0.012f, cap = StrokeCap.Round))
        }
        // a cap of moss over the crown
        drawArc(Color(0xFF5E8A4A), startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(w * 0.39f, h * 0.08f), size = Size(w * 0.22f, h * 0.1f))
        // face
        drawOval(Color(0xFF1A2A1C), topLeft = Offset(w * 0.41f, h * 0.13f), size = Size(w * 0.18f, h * 0.2f))
        val glow = 0.7f + 0.3f * sin(t * TAU * 2)
        for (side in listOf(-1f, 1f)) {
            val e = Offset(w * 0.5f + side * w * 0.045f, h * 0.22f)
            drawCircle(Color(0xFFB8FF9A).copy(alpha = 0.5f * glow), radius = w * 0.035f, center = e)
            drawCircle(Color(0xFFE8FFD0), radius = w * 0.016f, center = e)
        }
    }
    // fireflies
    for (k in 0..4) {
        val a = t * TAU + k * TAU / 5
        val p = Offset(w * 0.5f + cos(a) * w * 0.38f, h * 0.45f + sin(a * 1.3f) * h * 0.25f)
        drawCircle(Color(0xFFFFF4A0).copy(alpha = 0.5f + 0.5f * sin(t * TAU * 3 + k)), radius = w * 0.012f, center = p)
    }
}

private fun DrawScope.eyes(cx: Float, cy: Float, gap: Float, r: Float, white: Color = Color.White, pupil: Color = Palette.Ink, look: Float = -0.35f) {
    for (side in listOf(-1, 1)) {
        val c = Offset(cx + side * gap, cy)
        drawCircle(white, radius = r, center = c)
        drawCircle(pupil, radius = r * 0.5f, center = Offset(c.x + look * r, c.y + r * 0.1f))
    }
}

/** The wisp; [floury] is the Mill Wisp, pale with flour. */
private fun DrawScope.drawWisp(t: Float, floury: Boolean = false) {
    val w = size.width; val h = size.height
    val bob = sin(t * TAU) * h * 0.03f
    translate(top = bob) {
        val c = Offset(w * 0.5f, h * 0.45f)
        val glow = if (floury) Color(0xFFEDE6D2) else Color(0xFF8E6BFF)
        drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.45f), Color.Transparent), center = c, radius = w * 0.45f), radius = w * 0.45f, center = c)
        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.45f)
            cubicTo(w * 0.24f, h * 0.18f, w * 0.76f, h * 0.18f, w * 0.76f, h * 0.45f)
            val wave = sin(t * TAU * 2) * w * 0.05f
            cubicTo(w * 0.76f, h * 0.62f, w * 0.66f + wave, h * 0.7f, w * 0.6f + wave, h * 0.86f)
            cubicTo(w * 0.52f, h * 0.74f, w * 0.48f - wave, h * 0.82f, w * 0.42f - wave, h * 0.72f)
            cubicTo(w * 0.32f, h * 0.68f, w * 0.24f, h * 0.6f, w * 0.24f, h * 0.45f)
            close()
        }
        val shades = if (floury) listOf(Color(0xFFD9D1BE), Color(0xFF7E7664)) else listOf(Color(0xFF4B3A8F), Color(0xFF1C1640))
        drawPath(body, Brush.verticalGradient(shades, startY = h * 0.2f, endY = h * 0.86f))
        if (floury) for (k in 0..5) {
            val q = (t * 2f + k / 6f) % 1f
            drawCircle(Color.White.copy(alpha = 0.6f * (1 - q)), radius = w * 0.012f, center = Offset(w * (0.3f + k * 0.08f), h * (0.7f + q * 0.2f)))
        }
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


// ---- Chapter 3: Lanternfair ---------------------------------------------------------------------

/** A small grinning imp with big ears, a tail and a bulging sack. The elite (the Pickpocket) wears a top hat and carries more loot. */
private fun DrawScope.drawPocketImp(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val hop = abs(sin(t * TAU * 1.5f)) * h * 0.05f
    translate(top = -hop) {
        // tail
        val tail = Path().apply { moveTo(w * 0.62f, h * 0.74f); cubicTo(w * 0.84f, h * 0.8f, w * 0.86f, h * 0.56f, w * 0.76f, h * 0.54f) }
        drawPath(tail, Color(0xFF7A2E4A), style = Stroke(width = w * 0.03f, cap = StrokeCap.Round))
        drawPath(Path().apply { moveTo(w * 0.76f, h * 0.5f); lineTo(w * 0.72f, h * 0.57f); lineTo(w * 0.8f, h * 0.57f); close() }, Color(0xFF7A2E4A))
        // loot sack(s)
        val sacks = if (elite) listOf(0.18f to 0.66f, 0.26f to 0.76f) else listOf(0.22f to 0.72f)
        sacks.forEach { (x, y) ->
            drawCircle(Color(0xFF9C7A4A), radius = w * 0.11f, center = Offset(w * x, h * y))
            drawLine(Color(0xFF6E5230), Offset(w * x - w * 0.04f, h * y - h * 0.1f), Offset(w * x + w * 0.04f, h * y - h * 0.1f), strokeWidth = w * 0.02f)
            drawCircle(Palette.Gold, radius = w * 0.022f, center = Offset(w * x + w * 0.03f, h * y - h * 0.11f))
        }
        // body and feet
        drawOval(Brush.verticalGradient(listOf(Color(0xFFB0476E), Color(0xFF6E2240)), startY = h * 0.46f, endY = h * 0.86f), topLeft = Offset(w * 0.36f, h * 0.48f), size = Size(w * 0.3f, h * 0.36f))
        for (side in listOf(-1f, 1f)) drawOval(Color(0xFF6E2240), topLeft = Offset(w * 0.51f + side * w * 0.09f - w * 0.05f, h * 0.82f), size = Size(w * 0.1f, h * 0.06f))
        // head with long ears
        for (side in listOf(-1f, 1f)) {
            val ear = Path().apply { moveTo(w * 0.5f + side * w * 0.08f, h * 0.36f); lineTo(w * 0.5f + side * w * 0.3f, h * 0.24f); lineTo(w * 0.5f + side * w * 0.13f, h * 0.44f); close() }
            drawPath(ear, Color(0xFFB0476E))
        }
        drawCircle(Brush.radialGradient(listOf(Color(0xFFD06A90), Color(0xFF8E3458)), center = Offset(w * 0.5f, h * 0.38f), radius = w * 0.16f), radius = w * 0.15f, center = Offset(w * 0.51f, h * 0.4f))
        eyes(w * 0.51f, h * 0.37f, w * 0.055f, w * 0.035f, white = Color(0xFFFFE9A0), look = 0.3f)
        val grin = Path().apply { moveTo(w * 0.43f, h * 0.44f); quadraticTo(w * 0.51f, h * 0.52f, w * 0.59f, h * 0.44f) }
        drawPath(grin, Palette.Ink, style = Stroke(width = w * 0.016f, cap = StrokeCap.Round))
        if (elite) {
            drawRect(Color(0xFF2A2236), topLeft = Offset(w * 0.42f, h * 0.12f), size = Size(w * 0.18f, h * 0.14f))
            drawRect(Color(0xFF2A2236), topLeft = Offset(w * 0.36f, h * 0.25f), size = Size(w * 0.3f, h * 0.03f))
            drawRect(Palette.Gold, topLeft = Offset(w * 0.42f, h * 0.22f), size = Size(w * 0.18f, h * 0.02f))
        }
    }
}

/** A tall melted candle with hollow eyes and a pale, flickering wick flame; wax drips run down it. */
private fun DrawScope.drawWaxWraith(t: Float) {
    val w = size.width; val h = size.height
    val sway = sin(t * TAU) * w * 0.02f
    val flicker = 0.85f + 0.15f * sin(t * TAU * 6)
    val fc = Offset(w * 0.5f + sway, h * 0.12f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFBFD8FF).copy(alpha = 0.5f), Color.Transparent), center = fc, radius = w * 0.2f), radius = w * 0.2f, center = fc)
    drawPath(Path().apply { moveTo(fc.x, fc.y - h * 0.09f * flicker); quadraticTo(fc.x + w * 0.05f, fc.y, fc.x, fc.y + h * 0.04f); quadraticTo(fc.x - w * 0.05f, fc.y, fc.x, fc.y - h * 0.09f * flicker) }, Color(0xFFDDEBFF))
    drawLine(Palette.Ink, Offset(w * 0.5f + sway * 0.5f, h * 0.2f), Offset(w * 0.5f, h * 0.24f), strokeWidth = w * 0.012f)
    val body = Path().apply {
        moveTo(w * 0.36f, h * 0.24f)
        quadraticTo(w * 0.5f, h * 0.2f, w * 0.64f, h * 0.24f)
        cubicTo(w * 0.68f, h * 0.5f, w * 0.74f, h * 0.76f, w * 0.78f, h * 0.88f)
        lineTo(w * 0.22f, h * 0.88f)
        cubicTo(w * 0.26f, h * 0.76f, w * 0.32f, h * 0.5f, w * 0.36f, h * 0.24f)
        close()
    }
    drawPath(body, Brush.verticalGradient(listOf(Color(0xFFF4EBD8), Color(0xFFC9B894)), startY = h * 0.22f, endY = h * 0.88f))
    listOf(0.38f to 0.36f, 0.6f to 0.4f, 0.44f to 0.5f).forEach { (x, len) ->
        drawLine(Color(0xFFFFF8E8), Offset(w * x, h * 0.25f), Offset(w * x, h * len), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
    }
    val q = (t * 1.5f) % 1f
    drawCircle(Color(0xFFFFF8E8).copy(alpha = 1 - q), radius = w * 0.018f, center = Offset(w * 0.6f, h * (0.42f + q * 0.4f)))
    for (side in listOf(-1f, 1f)) drawOval(Color(0xFF3A3040), topLeft = Offset(w * 0.5f + side * w * 0.07f - w * 0.035f, h * 0.36f), size = Size(w * 0.07f, h * 0.09f))
    drawOval(Color(0xFF3A3040), topLeft = Offset(w * 0.46f, h * 0.5f), size = Size(w * 0.08f, h * 0.06f))
}

/** A tall shopkeeper made of candles: a long coat, a candle-stub head and an unlit lantern held out for sale. */
private fun DrawScope.drawCandlemonger(t: Float) {
    val w = size.width; val h = size.height
    val bob = sin(t * TAU) * h * 0.01f
    translate(top = bob) {
        rotate(sin(t * TAU) * 8f, pivot = Offset(w * 0.82f, h * 0.36f)) {
            drawLine(Color(0xFF6E4A26), Offset(w * 0.82f, h * 0.36f), Offset(w * 0.82f, h * 0.48f), strokeWidth = w * 0.012f)
            drawRoundRect(Color(0xFF8A6A45), topLeft = Offset(w * 0.76f, h * 0.48f), size = Size(w * 0.12f, h * 0.15f), cornerRadius = CornerRadius(w * 0.02f))
            drawRoundRect(Color(0xFF3A3040), topLeft = Offset(w * 0.785f, h * 0.505f), size = Size(w * 0.07f, h * 0.1f), cornerRadius = CornerRadius(w * 0.015f))
        }
        drawLine(Color(0xFF4A3224), Offset(w * 0.6f, h * 0.42f), Offset(w * 0.8f, h * 0.36f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
        val coat = Path().apply {
            moveTo(w * 0.5f, h * 0.3f)
            cubicTo(w * 0.34f, h * 0.36f, w * 0.28f, h * 0.7f, w * 0.24f, h * 0.9f)
            lineTo(w * 0.76f, h * 0.9f)
            cubicTo(w * 0.72f, h * 0.7f, w * 0.66f, h * 0.36f, w * 0.5f, h * 0.3f)
            close()
        }
        drawPath(coat, Brush.verticalGradient(listOf(Color(0xFF6A4630), Color(0xFF2E1E16)), startY = h * 0.3f, endY = h * 0.9f))
        for (k in 0..3) drawCircle(Palette.Gold.copy(alpha = 0.8f), radius = w * 0.012f, center = Offset(w * 0.5f, h * (0.46f + k * 0.1f)))
        listOf(0.36f to 0.3f, 0.64f to 0.28f, 0.32f to 0.36f).forEach { (x, y) ->
            drawRoundRect(Color(0xFFF2E6CC), topLeft = Offset(w * x - w * 0.025f, h * y - h * 0.1f), size = Size(w * 0.05f, h * 0.1f), cornerRadius = CornerRadius(w * 0.01f))
            drawLine(Palette.Ink, Offset(w * x, h * y - h * 0.1f), Offset(w * x, h * y - h * 0.12f), strokeWidth = w * 0.008f)
        }
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFF4DC), Color(0xFFD9C8A0))), topLeft = Offset(w * 0.42f, h * 0.12f), size = Size(w * 0.16f, h * 0.2f), cornerRadius = CornerRadius(w * 0.03f))
        val fc = Offset(w * 0.5f, h * 0.08f)
        drawCircle(Brush.radialGradient(listOf(Palette.Gold.copy(alpha = 0.6f), Color.Transparent), center = fc, radius = w * 0.12f), radius = w * 0.12f, center = fc)
        drawPath(Path().apply { moveTo(fc.x, fc.y - h * 0.06f); quadraticTo(fc.x + w * 0.04f, fc.y, fc.x, fc.y + h * 0.03f); quadraticTo(fc.x - w * 0.04f, fc.y, fc.x, fc.y - h * 0.06f) }, Color(0xFFFFE08A))
        eyes(w * 0.5f, h * 0.2f, w * 0.035f, w * 0.022f, look = 0.4f)
        drawLine(Palette.Ink, Offset(w * 0.46f, h * 0.26f), Offset(w * 0.54f, h * 0.255f), strokeWidth = w * 0.012f, cap = StrokeCap.Round)
    }
}

// ---- Chapter 4: Old Mill Road -------------------------------------------------------------------

private fun DrawScope.millstone(c: Offset, r: Float, face: Color, edge: Color, spin: Float) {
    drawCircle(edge, radius = r, center = c)
    drawCircle(face, radius = r * 0.9f, center = c)
    rotate(spin, pivot = c) {
        for (k in 0 until 6) {
            val a = k * TAU / 6
            drawLine(edge.copy(alpha = 0.6f), c + Offset(cos(a), sin(a)) * (r * 0.3f), c + Offset(cos(a + 0.4f), sin(a + 0.4f)) * (r * 0.85f), strokeWidth = r * 0.06f)
        }
    }
    drawCircle(Color(0xFF2A2430), radius = r * 0.18f, center = c)
}

/** Two millstones stacked into a body, with stone arms and amber eyes in the top stone. The elite is mossier. */
private fun DrawScope.drawGristGolem(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val face = if (elite) Color(0xFF7E8A78) else Color(0xFF9A9284)
    val edge = if (elite) Color(0xFF4A5446) else Color(0xFF5E584E)
    for (side in listOf(-1f, 1f)) {
        drawLine(edge, Offset(w * 0.5f + side * w * 0.2f, h * 0.5f), Offset(w * 0.5f + side * w * 0.36f, h * 0.72f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawCircle(face, radius = w * 0.07f, center = Offset(w * 0.5f + side * w * 0.37f, h * 0.76f))
    }
    millstone(Offset(w * 0.5f, h * 0.66f), w * 0.26f, face, edge, t * 360f)
    millstone(Offset(w * 0.5f, h * 0.32f), w * 0.19f, face, edge, -t * 360f)
    for (side in listOf(-1f, 1f)) {
        drawCircle(Color(0xFFFFB347).copy(alpha = 0.4f), radius = w * 0.05f, center = Offset(w * 0.5f + side * w * 0.08f, h * 0.28f))
        drawCircle(Color(0xFFFFD27A), radius = w * 0.025f, center = Offset(w * 0.5f + side * w * 0.08f, h * 0.28f))
    }
    if (elite) listOf(0.3f to 0.6f, 0.66f to 0.72f, 0.42f to 0.8f).forEach { (x, y) -> drawCircle(Color(0xFF6E9A5E), radius = w * 0.03f, center = Offset(w * x, h * y)) }
}

/** A scarecrow on its pole: sackcloth head, button eyes, a stitched grin, a straw hat. [burning] glows and smokes. */
private fun DrawScope.drawScarecrow(t: Float, burning: Boolean) {
    val w = size.width; val h = size.height
    val tilt = sin(t * TAU) * 3f
    rotate(tilt, pivot = Offset(w * 0.5f, h * 0.9f)) {
        drawLine(Color(0xFF6E4A26), Offset(w * 0.5f, h * 0.3f), Offset(w * 0.5f, h * 0.9f), strokeWidth = w * 0.04f)
        drawLine(Color(0xFF6E4A26), Offset(w * 0.18f, h * 0.44f), Offset(w * 0.82f, h * 0.44f), strokeWidth = w * 0.035f)
        val shirt = Path().apply { moveTo(w * 0.26f, h * 0.4f); lineTo(w * 0.74f, h * 0.4f); lineTo(w * 0.66f, h * 0.72f); lineTo(w * 0.34f, h * 0.72f); close() }
        drawPath(shirt, if (burning) Color(0xFF5A3A2A) else Color(0xFF7A5A8A))
        drawRect(if (burning) Color(0xFF3A2418) else Color(0xFFC79A4A), topLeft = Offset(w * 0.4f, h * 0.5f), size = Size(w * 0.1f, h * 0.1f))
        for (k in 0..4) {
            drawLine(Color(0xFFE0C46A), Offset(w * 0.2f, h * 0.44f), Offset(w * (0.12f + k * 0.01f), h * (0.4f + k * 0.03f)), strokeWidth = w * 0.01f)
            drawLine(Color(0xFFE0C46A), Offset(w * 0.8f, h * 0.44f), Offset(w * (0.88f - k * 0.01f), h * (0.4f + k * 0.03f)), strokeWidth = w * 0.01f)
            drawLine(Color(0xFFE0C46A), Offset(w * (0.38f + k * 0.06f), h * 0.72f), Offset(w * (0.37f + k * 0.065f), h * 0.79f), strokeWidth = w * 0.01f)
        }
        drawCircle(if (burning) Color(0xFFB08A60) else Color(0xFFD9BE8A), radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.27f))
        drawOval(Color(0xFFC9A04A), topLeft = Offset(w * 0.28f, h * 0.15f), size = Size(w * 0.44f, h * 0.06f))
        drawRoundRect(Color(0xFFC9A04A), topLeft = Offset(w * 0.4f, h * 0.06f), size = Size(w * 0.2f, h * 0.12f), cornerRadius = CornerRadius(w * 0.03f))
        for (side in listOf(-1f, 1f)) {
            drawCircle(Palette.Ink, radius = w * 0.025f, center = Offset(w * 0.5f + side * w * 0.05f, h * 0.26f))
            drawLine(Color(0xFFE8E0C8), Offset(w * 0.5f + side * w * 0.05f - w * 0.012f, h * 0.26f), Offset(w * 0.5f + side * w * 0.05f + w * 0.012f, h * 0.26f), strokeWidth = w * 0.006f)
        }
        val grin = Path().apply { moveTo(w * 0.43f, h * 0.31f); quadraticTo(w * 0.5f, h * 0.35f, w * 0.57f, h * 0.31f) }
        drawPath(grin, Palette.Ink, style = Stroke(width = w * 0.01f))
        for (k in 0..4) drawLine(Palette.Ink, Offset(w * (0.445f + k * 0.028f), h * 0.315f), Offset(w * (0.445f + k * 0.028f), h * 0.335f), strokeWidth = w * 0.006f)
        if (burning) {
            listOf(0.3f to 0.66f, 0.68f to 0.58f, 0.42f to 0.2f, 0.62f to 0.4f).forEach { (x, y) ->
                drawCircle(Color(0xFFFF8A4D).copy(alpha = 0.6f + 0.4f * sin(t * TAU * 4 + x * 10)), radius = w * 0.022f, center = Offset(w * x, h * y))
            }
            for (k in 0..2) {
                val q = (t + k / 3f) % 1f
                drawCircle(Color(0xFF6A6A78).copy(alpha = 0.4f * (1 - q)), radius = w * (0.04f + 0.05f * q), center = Offset(w * (0.5f + sin(q * 6f) * 0.06f), h * (0.08f - q * 0.1f)))
            }
        }
    }
}

/** A giant of stacked stone blocks with a millstone face and mill sails turning slowly on its back. */
private fun DrawScope.drawMillstoneGiant(t: Float) {
    val w = size.width; val h = size.height
    val hub = Offset(w * 0.5f, h * 0.3f)
    rotate(t * 90f, pivot = hub) {
        for (k in 0 until 4) {
            rotate(k * 90f, pivot = hub) {
                drawLine(Color(0xFF6E4A26), hub, hub + Offset(0f, -h * 0.3f), strokeWidth = w * 0.02f)
                drawRect(Color(0xFFE8DCC0).copy(alpha = 0.85f), topLeft = Offset(hub.x, hub.y - h * 0.3f), size = Size(w * 0.08f, h * 0.22f))
            }
        }
    }
    val stone = listOf(Color(0xFF8E8676), Color(0xFF7A7264), Color(0xFF9A9282))
    listOf(Triple(0.3f, 0.5f, 0.4f), Triple(0.24f, 0.62f, 0.52f), Triple(0.28f, 0.74f, 0.44f)).forEachIndexed { i, (x, y, wd) ->
        drawRoundRect(stone[i], topLeft = Offset(w * x, h * y), size = Size(w * wd, h * 0.13f), cornerRadius = CornerRadius(w * 0.02f))
    }
    for (side in listOf(-1f, 1f)) {
        drawRoundRect(stone[1], topLeft = Offset(w * 0.5f + side * w * 0.3f - w * 0.07f, h * 0.5f), size = Size(w * 0.14f, h * 0.3f), cornerRadius = CornerRadius(w * 0.03f))
        drawRoundRect(stone[2], topLeft = Offset(w * 0.5f + side * w * 0.14f - w * 0.07f, h * 0.86f), size = Size(w * 0.14f, h * 0.06f), cornerRadius = CornerRadius(w * 0.02f))
    }
    millstone(Offset(w * 0.5f, h * 0.34f), w * 0.17f, Color(0xFFA49C8C), Color(0xFF5E584E), 0f)
    for (side in listOf(-1f, 1f)) {
        drawCircle(Color(0xFFFFB347).copy(alpha = 0.45f), radius = w * 0.04f, center = Offset(w * 0.5f + side * w * 0.07f, h * 0.31f))
        drawCircle(Color(0xFFFFE0A0), radius = w * 0.02f, center = Offset(w * 0.5f + side * w * 0.07f, h * 0.31f))
    }
}

// ---- Chapter 5: Ember Heath ---------------------------------------------------------------------

/** A hare of embers mid-leap, ears glowing, sparks trailing. The elite (Heath Blaze) burns brighter with flames on its back. */
private fun DrawScope.drawEmberHare(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val leap = abs(sin(t * TAU * 1.5f)) * h * 0.06f
    for (k in 0..5) {
        val q = (t * 2f + k / 6f) % 1f
        drawCircle(Color(0xFFFFC27A).copy(alpha = 0.8f * (1 - q)), radius = w * 0.012f, center = Offset(w * (0.2f - q * 0.1f + k * 0.03f), h * (0.7f - q * 0.2f)))
    }
    translate(top = -leap) {
        val fur = if (elite) listOf(Color(0xFFFFB347), Color(0xFFC0401E)) else listOf(Color(0xFFFF8A4D), Color(0xFF8A2E1A))
        drawOval(fur[1], topLeft = Offset(w * 0.22f, h * 0.66f), size = Size(w * 0.3f, h * 0.14f))
        drawOval(Brush.verticalGradient(fur, startY = h * 0.44f, endY = h * 0.82f), topLeft = Offset(w * 0.26f, h * 0.46f), size = Size(w * 0.44f, h * 0.32f))
        drawCircle(Brush.radialGradient(fur, center = Offset(w * 0.68f, h * 0.42f), radius = w * 0.16f), radius = w * 0.13f, center = Offset(w * 0.7f, h * 0.44f))
        for (k in 0..1) {
            val ear = Path().apply {
                moveTo(w * (0.64f + k * 0.06f), h * 0.36f)
                quadraticTo(w * (0.58f + k * 0.08f), h * 0.12f, w * (0.62f + k * 0.08f), h * 0.08f)
                quadraticTo(w * (0.7f + k * 0.06f), h * 0.18f, w * (0.7f + k * 0.06f), h * 0.36f)
                close()
            }
            drawPath(ear, fur[0])
            drawCircle(Color(0xFFFFE6A0).copy(alpha = 0.7f + 0.3f * sin(t * TAU * 4 + k)), radius = w * 0.025f, center = Offset(w * (0.625f + k * 0.08f), h * 0.1f))
        }
        drawCircle(Color(0xFF2A1410), radius = w * 0.025f, center = Offset(w * 0.74f, h * 0.42f))
        drawCircle(Color(0xFFFFE6A0), radius = w * 0.01f, center = Offset(w * 0.745f, h * 0.415f))
        listOf(0.36f to 0.56f, 0.5f to 0.6f, 0.44f to 0.68f).forEach { (x, y) ->
            drawLine(Color(0xFFFFE08A).copy(alpha = 0.7f), Offset(w * x, h * y), Offset(w * (x + 0.05f), h * (y + 0.03f)), strokeWidth = w * 0.01f, cap = StrokeCap.Round)
        }
        drawOval(fur[1], topLeft = Offset(w * 0.6f, h * 0.74f), size = Size(w * 0.14f, h * 0.07f))
        if (elite) for (k in 0..2) {
            val fx = w * (0.36f + k * 0.1f)
            val flame = Path().apply { moveTo(fx - w * 0.04f, h * 0.48f); quadraticTo(fx, h * (0.34f - 0.04f * sin(t * TAU * 5 + k)), fx + w * 0.04f, h * 0.48f); close() }
            drawPath(flame, Color(0xFFFFD27A))
        }
    }
}

/** A great fox of coals: a long, low charcoal body with glowing cracks, a bushy flame-tipped tail, ember eyes. */
private fun DrawScope.drawCinderMatriarch(t: Float) {
    val w = size.width; val h = size.height
    val breathe = sin(t * TAU) * h * 0.01f
    val glow = 0.6f + 0.4f * sin(t * TAU * 2)
    // coals glowing beneath her
    drawOval(Brush.radialGradient(listOf(Color(0xFFFF6A2E).copy(alpha = 0.5f * glow), Color.Transparent), center = Offset(w * 0.5f, h * 0.86f), radius = w * 0.42f),
        topLeft = Offset(w * 0.08f, h * 0.76f), size = Size(w * 0.84f, h * 0.2f))
    // bushy tail sweeping up behind her
    val tail = Path().apply {
        moveTo(w * 0.3f, h * 0.7f)
        cubicTo(w * 0.02f, h * 0.7f, w * 0.0f, h * 0.38f, w * 0.15f, h * 0.28f)
        cubicTo(w * 0.16f, h * 0.44f, w * 0.22f, h * 0.58f, w * 0.36f, h * 0.6f)
        close()
    }
    drawPath(tail, Brush.verticalGradient(listOf(Color(0xFF5A463A), Color(0xFF221A16)), startY = h * 0.28f, endY = h * 0.72f))
    val tip = Offset(w * 0.15f, h * 0.27f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD27A), Color(0xFFFF6A2E).copy(alpha = 0f)), center = tip, radius = w * 0.13f), radius = w * 0.13f, center = tip)
    drawPath(Path().apply { moveTo(tip.x - w * 0.04f, tip.y + h * 0.03f); quadraticTo(tip.x, tip.y - h * (0.09f + 0.02f * glow), tip.x + w * 0.04f, tip.y + h * 0.03f); close() }, Color(0xFFFFE08A))
    translate(top = breathe) {
        // legs, then a long low body
        listOf(0.3f, 0.4f, 0.6f, 0.7f).forEach { x ->
            drawRoundRect(Color(0xFF241C18), topLeft = Offset(w * x - w * 0.03f, h * 0.7f), size = Size(w * 0.06f, h * 0.18f), cornerRadius = CornerRadius(w * 0.025f))
        }
        drawOval(Brush.verticalGradient(listOf(Color(0xFF46382F), Color(0xFF1C1512)), startY = h * 0.48f, endY = h * 0.8f), topLeft = Offset(w * 0.2f, h * 0.5f), size = Size(w * 0.58f, h * 0.28f))
        // chest ruff
        drawOval(Color(0xFF5E4A3E), topLeft = Offset(w * 0.6f, h * 0.48f), size = Size(w * 0.16f, h * 0.2f))
        // glowing cracks
        listOf(listOf(0.3f to 0.58f, 0.38f to 0.62f, 0.36f to 0.7f), listOf(0.5f to 0.54f, 0.56f to 0.62f, 0.64f to 0.63f), listOf(0.44f to 0.68f, 0.5f to 0.74f)).forEach { pts ->
            val crack = Path().apply { moveTo(w * pts[0].first, h * pts[0].second); pts.drop(1).forEach { (x, y) -> lineTo(w * x, h * y) } }
            drawPath(crack, Color(0xFFFFA04D).copy(alpha = glow), style = Stroke(width = w * 0.016f, cap = StrokeCap.Round))
        }
        // head: tall ears lit from inside, then a long muzzle
        val head = Offset(w * 0.72f, h * 0.38f)
        for (k in listOf(-1f, 1f)) {
            val base = head.x + k * w * 0.06f
            drawPath(Path().apply { moveTo(base - w * 0.05f, head.y - h * 0.05f); lineTo(base + k * w * 0.02f, head.y - h * 0.24f); lineTo(base + w * 0.05f, head.y - h * 0.04f); close() }, Color(0xFF46382F))
            drawPath(Path().apply { moveTo(base - w * 0.025f, head.y - h * 0.06f); lineTo(base + k * w * 0.015f, head.y - h * 0.19f); lineTo(base + w * 0.025f, head.y - h * 0.05f); close() }, Color(0xFFFF8A3D).copy(alpha = 0.55f * glow))
        }
        drawOval(Color(0xFF46382F), topLeft = Offset(head.x - w * 0.12f, head.y - h * 0.09f), size = Size(w * 0.22f, h * 0.18f))
        val muzzle = Path().apply {
            moveTo(head.x + w * 0.04f, head.y - h * 0.03f)
            lineTo(head.x + w * 0.23f, head.y + h * 0.04f)
            quadraticTo(head.x + w * 0.2f, head.y + h * 0.09f, head.x + w * 0.02f, head.y + h * 0.08f)
            close()
        }
        drawPath(muzzle, Color(0xFF5A463A))
        drawCircle(Color(0xFF120E0C), radius = w * 0.022f, center = Offset(head.x + w * 0.225f, head.y + h * 0.045f))
        for (side in listOf(-1f, 1f)) {
            val e = Offset(head.x - w * 0.01f + side * w * 0.045f, head.y - h * 0.015f)
            drawOval(Color(0xFFFFB347).copy(alpha = 0.5f), topLeft = Offset(e.x - w * 0.035f, e.y - h * 0.022f), size = Size(w * 0.07f, h * 0.044f))
            drawOval(Color(0xFFFFE6A0), topLeft = Offset(e.x - w * 0.02f, e.y - h * 0.01f), size = Size(w * 0.04f, h * 0.02f))
        }
    }
}

// ---- Chapter 6: Barrow Downs --------------------------------------------------------------------

/** A pale chill in the shape of a person, long-armed, fading out below the waist. */
private fun DrawScope.drawBarrowShade(t: Float) {
    val w = size.width; val h = size.height
    val drift = sin(t * TAU) * h * 0.03f
    translate(top = drift) {
        val c = Offset(w * 0.5f, h * 0.4f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB8D0E8).copy(alpha = 0.35f), Color.Transparent), center = c, radius = w * 0.45f), radius = w * 0.45f, center = c)
        val sway = sin(t * TAU * 2) * w * 0.03f
        val body = Path().apply {
            moveTo(w * 0.5f, h * 0.14f)
            cubicTo(w * 0.7f, h * 0.14f, w * 0.72f, h * 0.4f, w * 0.68f, h * 0.56f)
            cubicTo(w * 0.64f, h * 0.7f, w * 0.58f + sway, h * 0.82f, w * 0.5f, h * 0.86f)
            cubicTo(w * 0.42f - sway, h * 0.82f, w * 0.36f, h * 0.7f, w * 0.32f, h * 0.56f)
            cubicTo(w * 0.28f, h * 0.4f, w * 0.3f, h * 0.14f, w * 0.5f, h * 0.14f)
            close()
        }
        drawPath(body, Brush.verticalGradient(listOf(Color(0xFFDDE8F2).copy(alpha = 0.9f), Color(0xFF8AA0BA).copy(alpha = 0f)), startY = h * 0.14f, endY = h * 0.86f))
        for (side in listOf(-1f, 1f)) {
            val reach = sin(t * TAU + side) * h * 0.03f
            val arm = Path().apply { moveTo(w * 0.5f + side * w * 0.16f, h * 0.38f); quadraticTo(w * 0.5f + side * w * 0.34f, h * 0.44f, w * 0.5f + side * w * 0.38f, h * 0.6f + reach) }
            drawPath(arm, Color(0xFFCBD8E8).copy(alpha = 0.7f), style = Stroke(width = w * 0.035f, cap = StrokeCap.Round))
        }
        for (side in listOf(-1f, 1f)) drawOval(Color(0xFF2A3446), topLeft = Offset(w * 0.5f + side * w * 0.07f - w * 0.04f, h * 0.27f), size = Size(w * 0.08f, h * 0.1f))
        drawOval(Color(0xFF2A3446), topLeft = Offset(w * 0.47f, h * 0.41f), size = Size(w * 0.06f, h * 0.06f))
    }
}

/** A shield-sized beetle: a domed, glossy shell split down the middle, six legs and small mandibles. */
private fun DrawScope.drawTombBeetle(t: Float) {
    val w = size.width; val h = size.height
    val step = sin(t * TAU * 2) * w * 0.015f
    for (k in 0..2) for (side in listOf(-1f, 1f)) {
        val y = h * (0.56f + k * 0.1f)
        val leg = Path().apply { moveTo(w * 0.5f + side * w * 0.2f, y); lineTo(w * 0.5f + side * w * 0.34f, y - h * 0.04f + (if (k % 2 == 0) step else -step)); lineTo(w * 0.5f + side * w * 0.42f, y + h * 0.06f) }
        drawPath(leg, Color(0xFF1E2A22), style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
    }
    drawOval(Color(0xFF223028), topLeft = Offset(w * 0.4f, h * 0.24f), size = Size(w * 0.2f, h * 0.16f))
    for (side in listOf(-1f, 1f)) {
        val jaw = Path().apply { moveTo(w * 0.5f + side * w * 0.05f, h * 0.26f); quadraticTo(w * 0.5f + side * w * 0.12f, h * 0.16f, w * 0.5f + side * w * 0.03f, h * 0.14f) }
        drawPath(jaw, Color(0xFF1A221C), style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))
        drawCircle(Color(0xFFB8E0A0), radius = w * 0.018f, center = Offset(w * 0.5f + side * w * 0.05f, h * 0.31f))
    }
    drawOval(Brush.radialGradient(listOf(Color(0xFF3E6A52), Color(0xFF12241A)), center = Offset(w * 0.44f, h * 0.5f), radius = w * 0.36f), topLeft = Offset(w * 0.24f, h * 0.36f), size = Size(w * 0.52f, h * 0.5f))
    drawLine(Color(0xFF0A140E), Offset(w * 0.5f, h * 0.37f), Offset(w * 0.5f, h * 0.85f), strokeWidth = w * 0.012f)
    val sheen = t % 1f
    drawOval(Color.White.copy(alpha = 0.18f), topLeft = Offset(w * (0.3f + sheen * 0.3f), h * 0.42f), size = Size(w * 0.08f, h * 0.2f))
}

/** A badger with a striped face and a back bristling with thorns. The elite (the Barrow Brock) is darker, with red eyes. */
private fun DrawScope.drawThornback(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val sniff = sin(t * TAU * 2) * w * 0.01f
    val coat = if (elite) listOf(Color(0xFF5E5A66), Color(0xFF2A2830)) else listOf(Color(0xFF8E8A96), Color(0xFF4A4652))
    drawOval(Brush.verticalGradient(coat, startY = h * 0.44f, endY = h * 0.86f), topLeft = Offset(w * 0.14f, h * 0.46f), size = Size(w * 0.6f, h * 0.36f))
    for (k in 0..3) drawRoundRect(coat[1], topLeft = Offset(w * (0.2f + k * 0.14f), h * 0.76f), size = Size(w * 0.08f, h * 0.12f), cornerRadius = CornerRadius(w * 0.03f))
    for (k in 0..7) {
        val x = w * (0.2f + k * 0.065f)
        val top = h * (0.34f - (1 - abs(k - 3.5f) / 3.5f) * 0.06f)
        drawPath(Path().apply { moveTo(x - w * 0.025f, h * 0.5f); lineTo(x, top); lineTo(x + w * 0.025f, h * 0.5f); close() }, if (elite) Color(0xFF8A3A3A) else Color(0xFF6E4A3A))
    }
    val head = Offset(w * 0.76f + sniff, h * 0.58f)
    drawOval(Color(0xFFE8E4EC), topLeft = Offset(head.x - w * 0.12f, head.y - h * 0.1f), size = Size(w * 0.24f, h * 0.18f))
    for (side in listOf(-1f, 1f)) drawOval(Color(0xFF1E1C22), topLeft = Offset(head.x - w * 0.12f, head.y - h * 0.1f + side * h * 0.035f + h * 0.035f), size = Size(w * 0.16f, h * 0.045f))
    drawCircle(Color(0xFF1E1C22), radius = w * 0.025f, center = Offset(head.x + w * 0.11f, head.y))
    drawCircle(if (elite) Color(0xFFFF8A5C) else Palette.Ink, radius = w * 0.016f, center = Offset(head.x + w * 0.02f, head.y - h * 0.025f))
}

/** A crowned king risen from his barrow: a dark cloak, a frost-pale face with glowing eyes, a sword held point-down. */
private fun DrawScope.drawBarrowwight(t: Float) {
    val w = size.width; val h = size.height
    val hover = sin(t * TAU) * h * 0.015f
    for (k in 0..6) {
        val q = (t + k / 7f) % 1f
        drawCircle(Color(0xFFDDEEFF).copy(alpha = 0.7f * (1 - q)), radius = w * 0.01f, center = Offset(w * (0.2f + k * 0.1f), h * (0.86f - q * 0.5f)))
    }
    translate(top = hover) {
        drawLine(Color(0xFFB8C8D8), Offset(w * 0.74f, h * 0.44f), Offset(w * 0.74f, h * 0.88f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
        drawLine(Color(0xFF6E5A3A), Offset(w * 0.68f, h * 0.46f), Offset(w * 0.8f, h * 0.46f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        val cloak = Path().apply {
            moveTo(w * 0.5f, h * 0.26f)
            cubicTo(w * 0.3f, h * 0.32f, w * 0.22f, h * 0.7f, w * 0.18f, h * 0.9f)
            lineTo(w * 0.82f, h * 0.9f)
            cubicTo(w * 0.78f, h * 0.7f, w * 0.7f, h * 0.32f, w * 0.5f, h * 0.26f)
            close()
        }
        drawPath(cloak, Brush.verticalGradient(listOf(Color(0xFF2E3A52), Color(0xFF12161E)), startY = h * 0.26f, endY = h * 0.9f))
        drawLine(Color(0xFF8AA0C0).copy(alpha = 0.6f), Offset(w * 0.5f, h * 0.32f), Offset(w * 0.5f, h * 0.88f), strokeWidth = w * 0.01f)
        drawCircle(Color(0xFF5A6A82), radius = w * 0.04f, center = Offset(w * 0.74f, h * 0.5f))
        drawOval(Brush.verticalGradient(listOf(Color(0xFFDDE8F2), Color(0xFF9AB0C8))), topLeft = Offset(w * 0.41f, h * 0.14f), size = Size(w * 0.18f, h * 0.2f))
        val glow = 0.7f + 0.3f * sin(t * TAU * 2)
        for (side in listOf(-1f, 1f)) {
            val e = Offset(w * 0.5f + side * w * 0.04f, h * 0.23f)
            drawCircle(Color(0xFF7FC4FF).copy(alpha = 0.5f * glow), radius = w * 0.03f, center = e)
            drawCircle(Color(0xFFE8F4FF), radius = w * 0.013f, center = e)
        }
        val crown = Path().apply {
            moveTo(w * 0.4f, h * 0.15f); lineTo(w * 0.42f, h * 0.06f); lineTo(w * 0.46f, h * 0.12f); lineTo(w * 0.5f, h * 0.04f)
            lineTo(w * 0.54f, h * 0.12f); lineTo(w * 0.58f, h * 0.06f); lineTo(w * 0.6f, h * 0.15f); close()
        }
        drawPath(crown, Brush.verticalGradient(listOf(Color(0xFFE8F4FF), Color(0xFF9AB8D8))))
    }
}


// ---- Chapter 7: The Lighthouse ------------------------------------------------------------------

/** Wick, the Lamplighter Moth: a small round moth whose wings glow like lantern glass, holding a lamplighter's pole. */
fun DrawScope.drawWick(t: Float) {
    val w = size.width; val h = size.height
    val flutter = 0.75f + 0.25f * abs(sin(t * TAU * 3))
    val bob = sin(t * TAU) * h * 0.04f
    translate(top = bob) {
        val body = Offset(w * 0.5f, h * 0.48f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD27A).copy(alpha = 0.4f), Color.Transparent), center = body, radius = w * 0.48f), radius = w * 0.48f, center = body)
        // wings like panes of lantern glass
        scale(scaleX = flutter, scaleY = 1f, pivot = body) {
            for (side in listOf(-1f, 1f)) {
                val upper = Path().apply {
                    moveTo(body.x, body.y - h * 0.04f)
                    quadraticTo(body.x + side * w * 0.2f, body.y - h * 0.34f, body.x + side * w * 0.4f, body.y - h * 0.18f)
                    quadraticTo(body.x + side * w * 0.36f, body.y + h * 0.02f, body.x, body.y + h * 0.02f)
                    close()
                }
                drawPath(upper, Brush.radialGradient(listOf(Color(0xFFFFF2C4), Color(0xFFFFB347)), center = Offset(body.x + side * w * 0.2f, body.y - h * 0.14f), radius = w * 0.26f))
                drawPath(upper, Color(0xFF8A5A2A), style = Stroke(width = w * 0.012f))
                drawLine(Color(0xFF8A5A2A).copy(alpha = 0.6f), Offset(body.x + side * w * 0.04f, body.y - h * 0.03f), Offset(body.x + side * w * 0.3f, body.y - h * 0.2f), strokeWidth = w * 0.008f)
                val lower = Path().apply {
                    moveTo(body.x, body.y + h * 0.02f)
                    quadraticTo(body.x + side * w * 0.3f, body.y + h * 0.04f, body.x + side * w * 0.22f, body.y + h * 0.22f)
                    quadraticTo(body.x + side * w * 0.08f, body.y + h * 0.18f, body.x, body.y + h * 0.08f)
                    close()
                }
                drawPath(lower, Color(0xFFE89A4A))
            }
        }
        // fuzzy body and head
        drawOval(Brush.verticalGradient(listOf(Color(0xFFB07A44), Color(0xFF6E4520))), topLeft = Offset(body.x - w * 0.07f, body.y - h * 0.08f), size = Size(w * 0.14f, h * 0.26f))
        drawCircle(Color(0xFFC88E52), radius = w * 0.09f, center = Offset(body.x, body.y - h * 0.12f))
        eyes(body.x, body.y - h * 0.13f, w * 0.035f, w * 0.028f, look = 0.1f)
        val smile = Path().apply { moveTo(body.x - w * 0.025f, body.y - h * 0.08f); quadraticTo(body.x, body.y - h * 0.06f, body.x + w * 0.025f, body.y - h * 0.08f) }
        drawPath(smile, Palette.Ink, style = Stroke(width = w * 0.01f, cap = StrokeCap.Round))
        // antennae tipped with tiny flames
        for (side in listOf(-1f, 1f)) {
            val tip = Offset(body.x + side * w * 0.12f, body.y - h * 0.3f)
            drawPath(Path().apply { moveTo(body.x + side * w * 0.03f, body.y - h * 0.19f); quadraticTo(body.x + side * w * 0.05f, body.y - h * 0.28f, tip.x, tip.y) }, Color(0xFF6E4520), style = Stroke(width = w * 0.01f, cap = StrokeCap.Round))
            drawCircle(Color(0xFFFFE08A).copy(alpha = 0.6f + 0.4f * sin(t * TAU * 5 + side)), radius = w * 0.022f, center = tip)
        }
        // the lamplighter's pole, with its little flame
        drawLine(Color(0xFF8A6A45), Offset(body.x + w * 0.06f, body.y + h * 0.06f), Offset(body.x + w * 0.3f, body.y + h * 0.34f), strokeWidth = w * 0.018f, cap = StrokeCap.Round)
        val flame = Offset(body.x + w * 0.31f, body.y + h * 0.36f)
        drawCircle(Color(0xFFFFD27A).copy(alpha = 0.5f), radius = w * 0.04f, center = flame)
        drawCircle(Color(0xFFFFF2C4), radius = w * 0.015f, center = flame)
    }
}


// ---- Chapter 8: Owlery Wood ---------------------------------------------------------------------

/** A small round owl of deep blue feathers with huge golden eyes. The elite (Old Hoot) has gone silver with age. */
private fun DrawScope.drawNightOwlet(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val tilt = sin(t * TAU * 0.5f) * 8f
    val blink = if ((t * 3f) % 1f > 0.93f) 0.15f else 1f
    val plume = if (elite) listOf(Color(0xFFC8CCD8), Color(0xFF6E7488)) else listOf(Color(0xFF3E4E8A), Color(0xFF1C2244))
    // branch
    drawLine(Color(0xFF5A3E22), Offset(w * 0.12f, h * 0.84f), Offset(w * 0.88f, h * 0.8f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
    rotate(tilt, pivot = Offset(w * 0.5f, h * 0.78f)) {
        drawOval(Brush.verticalGradient(plume, startY = h * 0.28f, endY = h * 0.84f), topLeft = Offset(w * 0.28f, h * 0.3f), size = Size(w * 0.44f, h * 0.52f))
        drawOval(plume[1].copy(alpha = 0.7f), topLeft = Offset(w * 0.24f, h * 0.46f), size = Size(w * 0.12f, h * 0.3f))
        drawOval(plume[1].copy(alpha = 0.7f), topLeft = Offset(w * 0.64f, h * 0.46f), size = Size(w * 0.12f, h * 0.3f))
        // ear tufts
        for (side in listOf(-1f, 1f)) drawPath(Path().apply { moveTo(w * 0.5f + side * w * 0.1f, h * 0.34f); lineTo(w * 0.5f + side * w * 0.2f, h * 0.22f); lineTo(w * 0.5f + side * w * 0.2f, h * 0.36f); close() }, plume[0])
        // chest speckles
        listOf(0.44f to 0.62f, 0.56f to 0.62f, 0.5f to 0.7f, 0.42f to 0.72f, 0.58f to 0.72f).forEach { (x, y) -> drawCircle(Color.White.copy(alpha = 0.35f), radius = w * 0.012f, center = Offset(w * x, h * y)) }
        // big eyes
        for (side in listOf(-1f, 1f)) {
            val e = Offset(w * 0.5f + side * w * 0.09f, h * 0.44f)
            drawCircle(Color(0xFFFFE08A), radius = w * 0.085f, center = e)
            drawOval(Palette.Ink, topLeft = Offset(e.x - w * 0.04f, e.y - w * 0.04f * blink), size = Size(w * 0.08f, w * 0.08f * blink))
        }
        drawPath(Path().apply { moveTo(w * 0.47f, h * 0.5f); lineTo(w * 0.53f, h * 0.5f); lineTo(w * 0.5f, h * 0.55f); close() }, Color(0xFFE8B04A))
        // talons on the branch
        for (side in listOf(-1f, 1f)) drawLine(Color(0xFFE8B04A), Offset(w * 0.5f + side * w * 0.07f, h * 0.8f), Offset(w * 0.5f + side * w * 0.07f, h * 0.84f), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
    }
}

/** A great horned owl in silver and night-blue, with two crescent moons rising from its brow and wings half spread. */
private fun DrawScope.drawMoonhorn(t: Float) {
    val w = size.width; val h = size.height
    val spread = 0.85f + 0.15f * sin(t * TAU)
    val c = Offset(w * 0.5f, h * 0.52f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFDDE6FF).copy(alpha = 0.25f), Color.Transparent), center = c, radius = w * 0.5f), radius = w * 0.5f, center = c)
    // wings
    for (side in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(c.x + side * w * 0.12f, c.y - h * 0.12f)
            quadraticTo(c.x + side * w * 0.46f * spread, c.y - h * 0.16f, c.x + side * w * 0.46f * spread, c.y + h * 0.2f)
            quadraticTo(c.x + side * w * 0.3f, c.y + h * 0.12f, c.x + side * w * 0.14f, c.y + h * 0.24f)
            close()
        }
        drawPath(wing, Brush.verticalGradient(listOf(Color(0xFF4A5A8A), Color(0xFF1A2040)), startY = c.y - h * 0.16f, endY = c.y + h * 0.24f))
        for (k in 0..3) drawLine(Color(0xFF8A98C8).copy(alpha = 0.5f), Offset(c.x + side * w * (0.18f + k * 0.07f), c.y - h * 0.08f), Offset(c.x + side * w * (0.2f + k * 0.07f), c.y + h * 0.14f), strokeWidth = w * 0.008f)
    }
    // body
    drawOval(Brush.verticalGradient(listOf(Color(0xFF9AA8D0), Color(0xFF3E4A72)), startY = h * 0.26f, endY = h * 0.88f), topLeft = Offset(w * 0.3f, h * 0.28f), size = Size(w * 0.4f, h * 0.58f))
    drawOval(Color(0xFFC8D0E8).copy(alpha = 0.6f), topLeft = Offset(w * 0.38f, h * 0.52f), size = Size(w * 0.24f, h * 0.3f))
    // crescent-moon horns
    for (side in listOf(-1f, 1f)) {
        val moonC = Offset(c.x + side * w * 0.14f, h * 0.18f)
        drawCircle(Color(0xFFF2F4FF), radius = w * 0.08f, center = moonC)
        drawCircle(Color(0xFF0E1226), radius = w * 0.068f, center = moonC + Offset(side * w * 0.035f, -h * 0.012f))
    }
    // face disk and eyes
    drawOval(Color(0xFFB8C4E4), topLeft = Offset(w * 0.36f, h * 0.3f), size = Size(w * 0.28f, h * 0.2f))
    val glow = 0.7f + 0.3f * sin(t * TAU * 2)
    for (side in listOf(-1f, 1f)) {
        val e = Offset(c.x + side * w * 0.065f, h * 0.39f)
        drawCircle(Color(0xFFFFE08A).copy(alpha = 0.4f * glow), radius = w * 0.06f, center = e)
        drawCircle(Color(0xFFFFE08A), radius = w * 0.045f, center = e)
        drawCircle(Palette.Ink, radius = w * 0.022f, center = e)
    }
    drawPath(Path().apply { moveTo(w * 0.47f, h * 0.44f); lineTo(w * 0.53f, h * 0.44f); lineTo(w * 0.5f, h * 0.5f); close() }, Color(0xFFE8B04A))
}

// ---- Chapter 9: Whispering Gorge ----------------------------------------------------------------

private fun DrawScope.stoneFace(c: Offset, r: Float, t: Float, open: Float, tint: Color) {
    drawOval(Brush.verticalGradient(listOf(tint, Color(0xFF4A4458)), startY = c.y - r, endY = c.y + r), topLeft = Offset(c.x - r * 0.8f, c.y - r), size = Size(r * 1.6f, r * 2f))
    // cracks
    drawLine(Color(0xFF2E2A38).copy(alpha = 0.5f), Offset(c.x - r * 0.5f, c.y - r * 0.7f), Offset(c.x - r * 0.3f, c.y - r * 0.3f), strokeWidth = r * 0.05f)
    // hollow eyes with a faint light
    for (side in listOf(-1f, 1f)) {
        drawOval(Color(0xFF1A1622), topLeft = Offset(c.x + side * r * 0.32f - r * 0.18f, c.y - r * 0.32f), size = Size(r * 0.36f, r * 0.24f))
        drawCircle(Color(0xFFCDB0FF).copy(alpha = 0.6f + 0.4f * sin(t * TAU * 2 + side)), radius = r * 0.06f, center = Offset(c.x + side * r * 0.32f, c.y - r * 0.2f))
    }
    // singing mouth
    drawOval(Color(0xFF1A1622), topLeft = Offset(c.x - r * 0.22f, c.y + r * 0.2f), size = Size(r * 0.44f, r * (0.2f + 0.3f * open)))
}

/** A stone face from the cliff wall, mouth open, rings of sound spreading out from it. */
private fun DrawScope.drawGorgeEcho(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val c = Offset(w * 0.5f, h * 0.46f)
    val open = 0.5f + 0.5f * sin(t * TAU * 2)
    for (k in 0..2) {
        val q = (t * 1.5f + k / 3f) % 1f
        drawArc(Color(0xFFCDB0FF).copy(alpha = 0.5f * (1 - q)), startAngle = -50f, sweepAngle = 100f, useCenter = false,
            topLeft = Offset(c.x - w * (0.2f + q * 0.3f), c.y - h * (0.2f + q * 0.3f)), size = Size(w * (0.4f + q * 0.6f), h * (0.4f + q * 0.6f)),
            style = Stroke(width = w * 0.015f))
        drawArc(Color(0xFFCDB0FF).copy(alpha = 0.5f * (1 - q)), startAngle = 130f, sweepAngle = 100f, useCenter = false,
            topLeft = Offset(c.x - w * (0.2f + q * 0.3f), c.y - h * (0.2f + q * 0.3f)), size = Size(w * (0.4f + q * 0.6f), h * (0.4f + q * 0.6f)),
            style = Stroke(width = w * 0.015f))
    }
    stoneFace(c, w * 0.26f, t, open, if (elite) Color(0xFFB8A8C8) else Color(0xFF8A8298))
    if (elite) for (k in 0..2) drawLine(Color(0xFF6E9A5E), Offset(c.x - w * 0.18f + k * w * 0.1f, c.y - h * 0.26f), Offset(c.x - w * 0.2f + k * w * 0.1f, c.y - h * 0.1f), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
}

/** Three stone faces carved into one cliff, singing together, with notes of sound rising between them. */
private fun DrawScope.drawGorgeChoir(t: Float) {
    val w = size.width; val h = size.height
    // the cliff
    drawPath(Path().apply { moveTo(w * 0.12f, h * 0.9f); lineTo(w * 0.2f, h * 0.12f); lineTo(w * 0.8f, h * 0.1f); lineTo(w * 0.88f, h * 0.9f); close() }, Brush.verticalGradient(listOf(Color(0xFF5E566E), Color(0xFF2A2634))))
    listOf(Triple(0.5f, 0.3f, 0.16f), Triple(0.32f, 0.62f, 0.13f), Triple(0.68f, 0.62f, 0.13f)).forEachIndexed { i, (x, y, r) ->
        stoneFace(Offset(w * x, h * y), w * r, t, 0.5f + 0.5f * sin(t * TAU * 2 + i * 2.1f), Color(0xFF9A92A8))
    }
    for (k in 0..3) {
        val q = (t + k / 4f) % 1f
        val x = w * (0.3f + k * 0.13f)
        drawCircle(Color(0xFFCDB0FF).copy(alpha = 0.7f * (1 - q)), radius = w * 0.018f, center = Offset(x, h * (0.5f - q * 0.45f)))
        drawLine(Color(0xFFCDB0FF).copy(alpha = 0.7f * (1 - q)), Offset(x + w * 0.016f, h * (0.5f - q * 0.45f)), Offset(x + w * 0.016f, h * (0.43f - q * 0.45f)), strokeWidth = w * 0.008f)
    }
}

// ---- Chapter 10: The Dusk Gate ------------------------------------------------------------------

/** A stone guard with a halberd and a plain helm; glowing slits for eyes. The elite (the Gatekeeper) is bronzed and crested. */
private fun DrawScope.drawGateSentinel(t: Float, elite: Boolean) {
    val w = size.width; val h = size.height
    val stone = if (elite) listOf(Color(0xFFB08A5A), Color(0xFF5A4226)) else listOf(Color(0xFF9A9AA8), Color(0xFF4A4A58))
    val shift = sin(t * TAU) * h * 0.008f
    translate(top = shift) {
        // halberd
        drawLine(Color(0xFF6E5A3A), Offset(w * 0.76f, h * 0.1f), Offset(w * 0.76f, h * 0.9f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        drawPath(Path().apply { moveTo(w * 0.76f, h * 0.12f); quadraticTo(w * 0.9f, h * 0.18f, w * 0.86f, h * 0.3f); lineTo(w * 0.76f, h * 0.26f); close() }, Color(0xFFC8CCD8))
        // legs, body, shoulders
        for (side in listOf(-1f, 1f)) drawRoundRect(stone[1], topLeft = Offset(w * 0.5f + side * w * 0.09f - w * 0.06f, h * 0.68f), size = Size(w * 0.12f, h * 0.22f), cornerRadius = CornerRadius(w * 0.02f))
        drawRoundRect(Brush.verticalGradient(stone, startY = h * 0.3f, endY = h * 0.72f), topLeft = Offset(w * 0.32f, h * 0.32f), size = Size(w * 0.36f, h * 0.4f), cornerRadius = CornerRadius(w * 0.05f))
        for (side in listOf(-1f, 1f)) drawCircle(stone[0], radius = w * 0.08f, center = Offset(w * 0.5f + side * w * 0.2f, h * 0.36f))
        drawLine(stone[1], Offset(w * 0.68f, h * 0.4f), Offset(w * 0.76f, h * 0.5f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
        // helm with eye slit
        drawRoundRect(Brush.verticalGradient(stone), topLeft = Offset(w * 0.39f, h * 0.12f), size = Size(w * 0.22f, h * 0.22f), cornerRadius = CornerRadius(w * 0.08f))
        drawRect(Color(0xFF1A1622), topLeft = Offset(w * 0.42f, h * 0.2f), size = Size(w * 0.16f, h * 0.035f))
        drawRect(Color(0xFFFFB347).copy(alpha = 0.6f + 0.4f * sin(t * TAU * 2)), topLeft = Offset(w * 0.44f, h * 0.208f), size = Size(w * 0.12f, h * 0.02f))
        if (elite) drawPath(Path().apply { moveTo(w * 0.44f, h * 0.13f); quadraticTo(w * 0.5f, h * 0.0f, w * 0.6f, h * 0.06f); quadraticTo(w * 0.54f, h * 0.08f, w * 0.56f, h * 0.13f); close() }, Palette.Rose)
    }
}

/** The warden of the gate: a tall armored figure in a sunset cloak with a shield bearing a setting sun. [awakened] (its second phase) turns to night: dark cloak, cracked armor glowing blue, eyes ablaze. */
private fun DrawScope.drawDuskWarden(t: Float, awakened: Boolean) {
    val w = size.width; val h = size.height
    val breathe = sin(t * TAU) * h * 0.008f
    val cloakColors = if (awakened) listOf(Color(0xFF2A2A5A), Color(0xFF0E0E22)) else listOf(Color(0xFFE8804A), Color(0xFF6A2A4A))
    val armor = if (awakened) listOf(Color(0xFF4A4E66), Color(0xFF1E2030)) else listOf(Color(0xFFB8A890), Color(0xFF5E5040))
    if (awakened) {
        val c = Offset(w * 0.5f, h * 0.45f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF7FC4FF).copy(alpha = 0.3f), Color.Transparent), center = c, radius = w * 0.5f), radius = w * 0.5f, center = c)
    }
    translate(top = breathe) {
        // cloak
        val cloak = Path().apply {
            moveTo(w * 0.5f, h * 0.24f)
            cubicTo(w * 0.26f, h * 0.3f, w * 0.14f, h * 0.7f, w * 0.1f, h * 0.92f)
            lineTo(w * 0.9f, h * 0.92f)
            cubicTo(w * 0.86f, h * 0.7f, w * 0.74f, h * 0.3f, w * 0.5f, h * 0.24f)
            close()
        }
        drawPath(cloak, Brush.verticalGradient(cloakColors, startY = h * 0.24f, endY = h * 0.92f))
        // breastplate and pauldrons
        drawRoundRect(Brush.verticalGradient(armor, startY = h * 0.3f, endY = h * 0.7f), topLeft = Offset(w * 0.36f, h * 0.3f), size = Size(w * 0.28f, h * 0.38f), cornerRadius = CornerRadius(w * 0.06f))
        for (side in listOf(-1f, 1f)) drawOval(armor[0], topLeft = Offset(w * 0.5f + side * w * 0.17f - w * 0.09f, h * 0.27f), size = Size(w * 0.18f, h * 0.1f))
        if (awakened) {
            listOf(listOf(0.42f to 0.36f, 0.47f to 0.46f, 0.44f to 0.56f), listOf(0.58f to 0.4f, 0.54f to 0.52f, 0.58f to 0.62f)).forEach { pts ->
                val crack = Path().apply { moveTo(w * pts[0].first, h * pts[0].second); pts.drop(1).forEach { (x, y) -> lineTo(w * x, h * y) } }
                drawPath(crack, Color(0xFF9FD4FF).copy(alpha = 0.7f + 0.3f * sin(t * TAU * 3)), style = Stroke(width = w * 0.014f, cap = StrokeCap.Round))
            }
        }
        // shield with a setting sun (or a moon, once awakened)
        val sc = Offset(w * 0.26f, h * 0.56f)
        drawCircle(armor[1], radius = w * 0.15f, center = sc)
        drawCircle(armor[0], radius = w * 0.13f, center = sc)
        if (awakened) {
            drawCircle(Color(0xFFDDE6FF), radius = w * 0.06f, center = sc)
            drawCircle(armor[0], radius = w * 0.05f, center = sc + Offset(w * 0.025f, -h * 0.01f))
        } else {
            drawArc(Color(0xFFFFB347), startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(sc.x - w * 0.07f, sc.y - h * 0.05f), size = Size(w * 0.14f, h * 0.1f))
            drawLine(Color(0xFFFFB347), Offset(sc.x - w * 0.1f, sc.y + h * 0.005f), Offset(sc.x + w * 0.1f, sc.y + h * 0.005f), strokeWidth = w * 0.012f)
        }
        // sword held point-down
        drawLine(Color(0xFFD8DCE8), Offset(w * 0.74f, h * 0.44f), Offset(w * 0.74f, h * 0.88f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
        drawLine(armor[1], Offset(w * 0.68f, h * 0.46f), Offset(w * 0.8f, h * 0.46f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        // helm
        drawRoundRect(Brush.verticalGradient(armor), topLeft = Offset(w * 0.4f, h * 0.08f), size = Size(w * 0.2f, h * 0.2f), cornerRadius = CornerRadius(w * 0.07f))
        drawPath(Path().apply { moveTo(w * 0.44f, h * 0.09f); quadraticTo(w * 0.5f, h * -0.02f, w * 0.62f, h * 0.04f); quadraticTo(w * 0.56f, h * 0.06f, w * 0.56f, h * 0.09f); close() }, if (awakened) Color(0xFF5A5AA8) else Color(0xFFE8804A))
        val eyeColor = if (awakened) Color(0xFF9FD4FF) else Color(0xFFFFD27A)
        val glow = 0.7f + 0.3f * sin(t * TAU * 2)
        for (side in listOf(-1f, 1f)) {
            val e = Offset(w * 0.5f + side * w * 0.04f, h * 0.17f)
            drawCircle(eyeColor.copy(alpha = (if (awakened) 0.6f else 0.35f) * glow), radius = w * (if (awakened) 0.04f else 0.025f), center = e)
            drawCircle(Color.White, radius = w * 0.01f, center = e)
        }
    }
}
