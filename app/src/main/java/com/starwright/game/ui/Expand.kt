package com.starwright.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette

/** A round chevron, 44dp across so it's easy to hit, that turns to show whether its section is open. */
@Composable
fun ExpandChevron(open: Boolean, modifier: Modifier = Modifier, size: Dp = 44.dp, color: Color = Palette.GoldPale) {
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    Canvas(
        modifier.size(size).background(Palette.Dusk.copy(alpha = 0.6f), CircleShape).border(1.dp, Palette.Mist.copy(alpha = 0.3f), CircleShape)
            .graphicsLayer { rotationZ = turn },
    ) {
        val w = 2.4.dp.toPx()
        val c = center
        val s = this.size.minDimension * 0.16f
        drawLine(color, Offset(c.x - s * 1.4f, c.y - s * 0.6f), Offset(c.x, c.y + s * 0.8f), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(color, Offset(c.x, c.y + s * 0.8f), Offset(c.x + s * 1.4f, c.y - s * 0.6f), strokeWidth = w, cap = StrokeCap.Round)
    }
}

/**
 * A section that folds away: a tall header row (the whole row toggles it, at least 56dp high) with a title, an
 * optional summary of what's inside, and a chevron; the content shows under it while [open].
 */
@Composable
fun Collapsible(
    title: String,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    accent: Color = Palette.Teal,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth()
            .background(Palette.NightHigh.copy(alpha = 0.92f), RoundedCornerShape(18.dp))
            .border(1.dp, if (open) accent.copy(alpha = 0.55f) else Palette.Mist.copy(alpha = 0.18f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp)
                .clickable(role = Role.Button, onClickLabel = if (open) "Collapse" else "Expand", onClick = onToggle)
                .semantics { contentDescription = title; stateDescription = if (open) "Expanded" else "Collapsed" }
                .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = if (open) accent else Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                summary?.let { Text(it, color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
            }
            Spacer(Modifier.width(8.dp))
            ExpandChevron(open)
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), content = content)
        }
    }
}
