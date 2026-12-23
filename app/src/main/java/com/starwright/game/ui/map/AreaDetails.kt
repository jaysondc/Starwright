package com.starwright.game.ui.map

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.*
import com.starwright.game.ui.ChartButton
import com.starwright.game.ui.ChartDialog
import com.starwright.game.ui.ChartEyebrow
import com.starwright.game.ui.ChartText
import com.starwright.game.ui.ChartWell
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette

internal fun Chapter.masteryRule(): String = buildString {
    append("In one expedition, ")
    if (battles.any { it.role == Role.ELITE }) append("defeat the optional elite and ")
    append("clear the area without a defeat or New letters. Items and Shuffle are allowed.")
}

internal fun AreaRecords.rows() = listOf(
    "Clears" to completions.toString(),
    "Fewest turns" to (fewestTurns?.toString() ?: "No record"),
    "Strongest word" to (strongest?.let { "${it.word} · ${it.damage} ATK" } ?: "No record"),
    "Longest word" to (longest?.word ?: "No record"),
    "Flawless · no damage" to if (flawless) "Earned" else "Not yet",
    "Unaided · no items" to if (unaided) "Earned" else "Not yet",
)

internal fun ExpeditionProgress.milestones() = buildList {
    val slots = capacity
    nextCharm?.let { add("Charm slot ${slots.charmSlots + 1} · ${relit.size}/$it relit") }
    nextItem?.let { add("Item slot ${slots.itemSlots + 1} · ${relit.size}/$it relit") }
    if (!wickUnlocked) add("Companion · clear Chapter 3")
    nextEnhancement?.let { add("Enhanced slot ${slots.enhancedSlots + 1} · ${mastered.size}/$it mastered") }
    if (isEmpty()) add("All equipment milestones reached")
}

@Composable
internal fun AreaDetails(chapter: Chapter, history: ExpeditionHistory, close: () -> Unit) {
    val strip = com.starwright.game.ui.art.svg.StripArt.info(androidx.compose.ui.platform.LocalContext.current, chapter.number)
    val progress = history.progress
    val records = history.areas[chapter.number] ?: AreaRecords()
    val mastered = chapter.number in progress.mastered
    ChartDialog(
        chapter.title, close, eyebrow = "Chapter ${chapter.number} records", hue = Palette.Gold, starlit = mastered,
        emblem = { Text("${chapter.number}", color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 30.sp) },
        actions = { ChartButton("Back to the chart", true, Modifier.fillMaxWidth(), close) },
    ) {
        ChartWell {
            ChartEyebrow(if (mastered) "◆ Mastered" else "◇ How to master")
            ChartText(chapter.masteryRule())
            if (strip != null && chapter.number in progress.relit) {
                ChartText("✦ ${strip.constellation} · ${strip.stars} stars", color = Palette.Gold)
                chapter.battles.singleOrNull { it.role == Role.ELITE }?.let {
                    val lit = (history.stats.defeated[it.id] ?: 0) > 0
                    ChartText(if (lit) "◆ Hidden star · ${it.name}" else "◇ Hidden star · defeat ${it.name}", color = Palette.Mist)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChartEyebrow("Completed expeditions")
            for ((label, value) in records.rows()) {
                val empty = value == "No record" || value == "Not yet" || value == "0"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, Modifier.weight(1.2f), color = Palette.Mist, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(value, Modifier.weight(1f), color = if (empty) Palette.Mist else Palette.GoldPale, fontSize = 14.sp, textAlign = TextAlign.End, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        ChartWell {
            ChartEyebrow("Equipment milestones")
            if (progress.guardianGear && progress.mastered.isNotEmpty()) {
                ChartText("Diamond collection · ${progress.mastered.size}/30", color = Palette.Mint)
                for ((count, reward) in com.starwright.game.logic.Mastery.milestones) {
                    ChartText("${if (progress.mastered.size >= count) "◆" else "◇"} $count · $reward")
                }
            }
            for (line in progress.milestones()) ChartText(line)
        }
    }
}
