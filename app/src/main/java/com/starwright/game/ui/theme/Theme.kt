package com.starwright.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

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
    onSurface = Color.White,
    surfaceVariant = Palette.Dusk,
    onSurfaceVariant = Palette.Mist,
    error = Palette.Rose,
)

private val typography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = 6.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    bodyMedium = TextStyle(fontSize = 15.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
)

@Composable
fun StarwrightTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
