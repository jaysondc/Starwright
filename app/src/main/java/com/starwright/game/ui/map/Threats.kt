package com.starwright.game.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.ui.battle.StatusBadge
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.Keyword
import com.starwright.game.ui.info.glyph
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Palette

/**
 * "Be ready for" and a chip for each hazard or ailment the chapter's foes use, with the battle HUD's badge for it.
 * Hold a chip to read what it does. Nothing shows when the chapter has none.
 */
@Composable
internal fun ThreatRow(threats: List<Keyword>, modifier: Modifier = Modifier) {
    if (threats.isEmpty()) return
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Be ready for", color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        threats.forEach { k ->
            Row(
                Modifier.height(28.dp).background(Palette.Night, RoundedCornerShape(14.dp)).border(1.dp, k.color.copy(alpha = .55f), RoundedCornerShape(14.dp))
                    .holdForInfo(card = { InfoCard.of(k) }).padding(start = 4.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                k.glyph?.let { (g, family) -> StatusBadge(g, family, null, size = 20.dp) } ?: Spacer(Modifier.width(6.dp))
                Spacer(Modifier.width(5.dp))
                Text(k.label, color = Palette.GoldPale, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}
