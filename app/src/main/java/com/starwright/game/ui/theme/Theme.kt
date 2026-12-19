package com.starwright.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.starwright.game.R

/** The redesign's type: Fredoka for headings, letters and call-outs; Nunito for everything else. */
@OptIn(ExperimentalTextApi::class)
object Fonts {
    private fun fredoka(w: Int) = Font(R.font.fredoka, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    val heading = FontFamily(fredoka(400), fredoka(500), fredoka(600), fredoka(700))
    val body = FontFamily(nunito(400), nunito(500), nunito(600), nunito(700), nunito(800), nunito(900))
}

object Palette {
    val Night = Color(0xFF0B1026)
    val NightHigh = Color(0xFF151B3D)
    val Dusk = Color(0xFF252D63)
    val Gold = Color(0xFFF2C14E)
    val GoldPale = Color(0xFFFFF4D6)
    val Teal = Color(0xFF6FD3C7)
    val Rose = Color(0xFFFF6B7A)
    val Mint = Color(0xFF8BE9A8)
    val Ink = Color(0xFF1A1530)
    val Mist = Color(0xFFB9BEDF)
    val TileFace = Color(0xFFE9E5FA)
    val TileEdge = Color(0xFFB7AEE0)
    val Hollow = Color(0xFF3A3F5C)
    val Vine = Color(0xFF4FA36B)
    val Drift = Color(0xFF7FB6FF)
    val Bronze = Color(0xFFD08C55)
    val Silver = Color(0xFFCFD6E6)
    val Platinum = Color(0xFF9FF2FF)
    /** Tile plates: ivory faces, and rims of brass, bronze, silver, gold and starmetal by a letter's power. */
    val Ivory = Color(0xFFF1E7CC)
    val IvoryLight = Color(0xFFFFFDF6)
    val IvoryDeep = Color(0xFFDCCBA2)
    val Brass = Color(0xFFC9B98F)
    val BrassDark = Color(0xFF8E7F5A)
    val Lilac = Color(0xFFC7A8FF)
    val Ember = Color(0xFFFF9A5C)
    val Sunset = Color(0xFFE39A72)

    /** Color of an achievement tier (0 = Bronze … 3 = Platinum); [ladder] false means a one-goal milestone. */
    fun tier(tier: Int, ladder: Boolean = true): Color = when {
        tier < 0 -> Dusk
        !ladder -> Gold
        else -> listOf(Bronze, Silver, Gold, Platinum)[tier.coerceIn(0, 3)]
    }
}

private val colors = darkColorScheme(
    primary = Palette.Gold,
    onPrimary = Palette.Ink,
    secondary = Palette.Teal,
    onSecondary = Palette.Ink,
    background = Palette.Night,
    onBackground = Color.White,
    surface = Palette.NightHigh,
    surfaceContainerLowest = Palette.Night,
    surfaceContainerLow = Palette.NightHigh,
    surfaceContainer = Palette.NightHigh,
    surfaceContainerHigh = Palette.NightHigh,
    surfaceContainerHighest = Palette.Dusk,
    secondaryContainer = Palette.Teal,
    onSecondaryContainer = Palette.Ink,
    outline = Palette.Mist.copy(alpha = .48f),
    onSurface = Color.White,
    surfaceVariant = Palette.Dusk,
    onSurfaceVariant = Palette.Mist,
    error = Palette.Rose,
)

private val body = TextStyle(fontFamily = Fonts.body, fontWeight = FontWeight.SemiBold)
private val heading = TextStyle(fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold)

private val typography = Typography(
    displayLarge = heading.copy(fontWeight = FontWeight.Bold, fontSize = 52.sp),
    displayMedium = heading.copy(fontWeight = FontWeight.Bold, fontSize = 44.sp),
    displaySmall = heading.copy(fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = 2.sp),
    headlineLarge = heading.copy(fontWeight = FontWeight.Bold, fontSize = 30.sp),
    headlineMedium = heading.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp),
    headlineSmall = heading.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = heading.copy(fontSize = 21.sp),
    titleMedium = heading.copy(fontSize = 18.sp),
    titleSmall = heading.copy(fontSize = 15.sp),
    bodyLarge = body.copy(fontSize = 16.sp),
    bodyMedium = body.copy(fontSize = 15.sp),
    bodySmall = body.copy(fontSize = 13.sp),
    labelLarge = body.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
    labelMedium = body.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelSmall = body.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
)

@Composable
fun StarwrightTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
