package com.starwright.game.ui.theme

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

/** Fit the entire label inside a bounded cell, including at increased system font scale. */
@Composable
internal fun CellLabel(
    text: String, color: Color, modifier: Modifier = Modifier, lines: Int = 1,
    size: Int = 15, weight: FontWeight = FontWeight.Bold,
) {
    val density = LocalDensity.current
    // Scale the preferred size with system text, but leave the fit floor in physical dp.
    val preferred = with(density) { size.sp.toDp().value }.coerceIn(6f, size * 1.3f)
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
        BasicText(
            text, modifier, style = TextStyle(color = color, fontFamily = Fonts.body,
                fontWeight = weight, textAlign = TextAlign.Center),
            autoSize = TextAutoSize.StepBased(minFontSize = 5.sp, maxFontSize = preferred.sp, stepSize = .5.sp),
            maxLines = lines,
        )
    }
}
