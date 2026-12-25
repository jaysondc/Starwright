package com.starwright.game.ui.codex

import com.starwright.game.ui.info.Keyword
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.holdForInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Achievement
import com.starwright.game.logic.Callouts
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Inventory
import com.starwright.game.logic.Item
import com.starwright.game.logic.LevelReward
import com.starwright.game.logic.Letters
import com.starwright.game.logic.Levels
import com.starwright.game.logic.OverkillGrade
import com.starwright.game.logic.Stats
import com.starwright.game.logic.WordRecord
import com.starwright.game.ui.ChartActions
import com.starwright.game.ui.ChartDialog
import com.starwright.game.ui.ChartText
import com.starwright.game.ui.art.wren.WrenFigure
import com.starwright.game.ui.battle.TierIcon
import com.starwright.game.ui.battle.TIER_NAMES
import com.starwright.game.ui.battle.drawItemIcon
import com.starwright.game.ui.battle.rim
import com.starwright.game.ui.battle.rimDark
import com.starwright.game.ui.battle.tierColor
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import java.util.Locale

private fun n(v: Long) = String.format(Locale.US, "%,d", v)
private fun n(v: Int) = n(v.toLong())

/**
 * The Logbook: Wren herself (level, rank and what her levels give), her strongest and longest words, the night's
 * totals, what she spells and how she wins, her top words, achievements and satchel.
 */
@Composable
internal fun LogbookPage(
    stats: Stats,
    achievements: Map<Achievement, Int>,
    xp: Int,
    inventory: Inventory,
    beaten: Set<String>,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onReset: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }
    var longest by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        CodexHeader("Logbook", "Wren's stats and records", onBack, onHelp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            WrenCard(xp, beaten)
            BestWords(stats)
            Label("THE NIGHT SO FAR")
            val wins = stats.battlesWon
            Grid(listOf(
                Tally("M5 4h14v16H5Z M9 9h6 M9 13h6", Palette.Gold, n(stats.wordsCast), "Words cast", if (stats.wordsCast > 0) "${stats.totalDamage / stats.wordsCast} damage a word" else "none yet", "Every word Wren has cast."),
                Tally("M12 3v4 M12 17v4 M3 12h4 M17 12h4 M5.6 5.6l2.8 2.8 M15.6 15.6l2.8 2.8 M18.4 5.6l-2.8 2.8 M8.4 15.6l-2.8 2.8", Palette.Ember, n(stats.totalDamage), "Damage dealt", "best hit: ${stats.bestDamage}", "All her words' {damage} added up. Her best hit is one word."),
                Tally("M6 21V4 M6 4h11l-2 4 2 4H6", Palette.Mint, n(wins), "Battles won", "${stats.battlesLost} lost", "Fights won and lost, replays included."),
                Tally("M12 3 20 6v6c0 4.5-3.4 8-8 9-4.6-1-8-4.5-8-9V6Z M8.5 12l2.5 2.5 4.5-5", Color(0xFF7FB6FF), n(stats.flawlessWins), "Flawless wins", "no damage taken", "Fights won without losing any HP."),
                Tally("M12 3l2 6.5H21l-5.5 4 2 6.5-5.5-4-5.5 4 2-6.5L3 9.5h7Z", Palette.Gold, n(stats.starsForged), "Celestial tiles forged", "${stats.meteorsForged} of them meteors", "{Celestial tiles} earned with a forge length of *6* or more."),
                Tally("M14.5 3.5 20.5 9.5 9 21H3v-6Z M13 5l6 6", Palette.Lilac, n(stats.overkills), "Overkills", OverkillGrade.entries.getOrNull(stats.bestOverkillGrade)?.let { "best: ${it.label}" } ?: "none yet", "Finishing words that went well past the enemy's last HP. {Overkill} forges a tile for the next fight."),
                Tally("M8 4h8 M9 4v4l-4 10a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3L15 8V4", Palette.Rose, n(stats.itemsUsed), "Items used", "${stats.shuffles} shuffles", "Supplies used in fights. Neither they nor {Shuffle} cost a turn."),
                Tally("M4 7h16 M4 12h10 M4 17h13", Color(0xFFFF9AA5), n(stats.themeWords), "Bonus words", "chapter themes hit", "Words that matched a chapter's theme. {Bonus words} hit harder."),
            ))
            WhatYouSpell(stats)
            Label("HOW YOU WIN · ${n(wins)} WIN${if (wins == 1) "" else "S"}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WinTile(stats.quickWins, "Quick", "won within 3 turns", Palette.Teal, Modifier.weight(1f).holdForInfo({ InfoCard("Quick wins", listOf("Fights won in *3* turns or fewer.")) }))
                WinTile(stats.closeCallWins, "Close call", "won on 5 HP or less", Palette.Rose, Modifier.weight(1f).holdForInfo({ InfoCard("Close calls", listOf("Fights won with *5* HP or less left.")) }))
                WinTile(stats.steadyWins, "Steady", "no New letters used", Palette.Gold, Modifier.weight(1f).holdForInfo({ InfoCard("Steady wins", listOf("Fights won without using {New letters}.")) }))
            }
            TopWords(if (longest) stats.longestWords else stats.strongestWords, longest) { longest = it }
            Label("ACHIEVEMENTS")
            Achievement.entries.sortedByDescending { achievements[it] ?: -1 }.forEach { a -> AchievementCard(a, achievements[a] ?: -1, stats) }
            Label("SATCHEL")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Item.entries.filter { it.ordinal < 3 || inventory[it] > 0 }.forEach { item ->
                    Row(Modifier.height(36.dp).background(Palette.NightHigh, RoundedCornerShape(18.dp)).border(1.dp, Palette.Dusk, RoundedCornerShape(18.dp)).holdForInfo({ InfoText.item(item, inventory[item], null) }).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(18.dp)) { drawItemIcon(item) }
                        Spacer(Modifier.width(6.dp))
                        Text("${item.label} ×${inventory[item]}", color = Palette.GoldPale, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Text(
                "Reset progress", color = Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable { confirmReset = true }.padding(12.dp),
            )
        }
    }
    if (confirmReset) ChartDialog(
        "Reset progress?", { confirmReset = false }, hue = Palette.Rose,
        emblem = { WrenFigure(Modifier.fillMaxSize().padding(2.dp), clip = "strained", headOnly = true) },
        // Gold is the safe way out here.
        actions = { ChartActions("Keep my progress", { confirmReset = false }, "Reset") { onReset(); confirmReset = false } },
    ) {
        ChartText("Every battle will be locked again except the first, Wren goes back to level 1, and her items go back to one of each.")
        ChartText("This can't be undone.", color = Palette.Rose)
    }
}

@Composable
private fun Label(text: String) = Text(text, color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)

@Composable
private fun WrenCard(xp: Int, beaten: Set<String>) {
    val level = Levels.levelFor(xp)
    val (into, step) = Levels.progress(xp)
    val stats = Levels.stats(level)
    val next = ((level + 1)..Levels.MAX).firstNotNullOfOrNull { l -> Levels.reward(l) }
    val chapter = Campaign.latestOpen(beaten)
    Column(
        Modifier.fillMaxWidth().background(Palette.NightHigh, RoundedCornerShape(20.dp)).border(1.dp, Palette.Mist.copy(alpha = 0.18f), RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.holdForInfo({ InfoText.level(xp) }), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(92.dp).background(Palette.Gold, CircleShape).padding(3.dp).background(Palette.Dusk, CircleShape), contentAlignment = Alignment.Center) {
                WrenFigure(Modifier.size(80.dp), headOnly = true)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Wren", fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Palette.GoldPale)
                    Spacer(Modifier.width(8.dp))
                    Text("Chapter ${chapter.number} · ${chapter.title}", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(bottom = 3.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Lv $level", color = Palette.Ink, fontWeight = FontWeight.Black, fontSize = 13.sp, modifier = Modifier.background(Palette.Gold, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 2.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(Levels.rank(level), color = Palette.GoldPale, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                Box(Modifier.fillMaxWidth().height(7.dp).background(Palette.Night, RoundedCornerShape(50))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(if (step > 0) into / step.toFloat() else 1f).background(Palette.Gold, RoundedCornerShape(50)))
                }
                Row {
                    Text(if (step > 0) "$into / $step XP" else "Max level", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    next?.let { r -> Text("Next: ${r.label} ${shortReward(r)}", color = Palette.Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("♥\uFE0E", Palette.Mint, stats.maxHp.toString(), "Max HP", Modifier.weight(1f).holdForInfo({ Holds.reward(LevelReward.VIGOR, stats.maxHp.toString()) }))
            StatTile("★", Palette.Gold, "+${stats.focusPct}%", "Focus", Modifier.weight(1f).holdForInfo({ Holds.reward(LevelReward.FOCUS, "+${stats.focusPct}%") }))
            StatTile("◈", Color(0xFF7FB6FF), stats.guard.toString(), "Guard", Modifier.weight(1f).holdForInfo({ Holds.reward(LevelReward.GUARD, stats.guard.toString()) }))
            StatTile("☾", Palette.Silver, stats.moonlight.toString(), "Moonlight", Modifier.weight(1f).holdForInfo({ Holds.reward(LevelReward.MOONLIGHT, stats.moonlight.toString()) }))
        }
    }
}

private fun shortReward(r: LevelReward) = when (r) {
    LevelReward.VIGOR -> "+${Levels.VIGOR_HP} HP"
    LevelReward.FOCUS -> "+${Levels.FOCUS_PCT}%"
    LevelReward.GUARD -> "+1"
    LevelReward.MOONLIGHT -> "+${Levels.MOONLIGHT_WARD}"
}

/** A word as little letter plates, rimmed by each letter's worth. */
@Composable
private fun Plates(word: String, size: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        var i = 0
        while (i < word.length) {
            val qu = word[i] == 'Q' && word.getOrNull(i + 1) == 'U'
            val ch = word[i]
            val p = runCatching { Letters.power(ch) }.getOrDefault(1)
            Box(
                Modifier.size(size, size * 1.18f)
                    .drawBehind { drawRoundRect(rimDark(p), topLeft = Offset(0f, 2.dp.toPx()), size = this.size, cornerRadius = CornerRadius(6.dp.toPx())) }
                    .background(Palette.Ivory, RoundedCornerShape(6.dp)).border(if (p > 3) 2.dp else 1.5.dp, rim(p), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(if (qu) "Qu" else ch.toString(), color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.5f).sp) }
            i += if (qu) 2 else 1
        }
    }
}

@Composable
private fun TierChip(damage: Int) {
    val tier = Callouts.tier(damage)
    val c = tierColor(tier)
    Row(
        Modifier.height(28.dp).background(Palette.Night, RoundedCornerShape(10.dp)).border(1.dp, c, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TierIcon(tier, c, 12.dp)
        Spacer(Modifier.width(4.dp))
        Text(damage.toString(), color = c, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        if (tier > 0) { Spacer(Modifier.width(4.dp)); Text(TIER_NAMES[tier], color = c, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
private fun BestWords(stats: Stats) {
    val strongest = stats.strongestWords.firstOrNull()
    val longest = stats.longestWords.firstOrNull()
    Column(
        Modifier.fillMaxWidth().background(Palette.NightHigh, RoundedCornerShape(20.dp)).border(1.dp, Palette.Mist.copy(alpha = 0.18f), RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("STRONGEST WORD", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp, modifier = Modifier.weight(1f))
            strongest?.let { TierChip(it.damage) }
        }
        if (strongest != null) Box(Modifier.horizontalScroll(rememberScrollState()).holdForInfo({ Holds.word(strongest) })) { Plates(strongest.word, 30.dp) } else Text("Nothing cast yet.", color = Palette.Mist, fontSize = 13.sp)
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Mist.copy(alpha = 0.15f)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("LONGEST WORD", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp, modifier = Modifier.weight(1f))
            longest?.let { Text("${it.word.length} letters", color = Palette.GoldPale, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold) }
        }
        if (longest != null) Box(Modifier.horizontalScroll(rememberScrollState()).holdForInfo({ Holds.word(longest) })) { Plates(longest.word, 26.dp) }
    }
}

private class Tally(val icon: String, val color: Color, val value: String, val label: String, val sub: String, val about: String)

@Composable
private fun Grid(tallies: List<Tally>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tallies.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t ->
                    Row(Modifier.weight(1f).background(Palette.NightHigh, RoundedCornerShape(14.dp)).holdForInfo({ InfoCard(t.label, listOf(t.about), tag = t.value) }).padding(12.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(30.dp).background(t.color.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) { Icon24(t.icon, t.color, 18.dp) }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(t.value, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(t.label, color = Palette.GoldPale, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            Text(t.sub, color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WhatYouSpell(stats: Stats) {
    val total = stats.wordsCast.coerceAtLeast(1)
    Column(
        Modifier.fillMaxWidth().background(Palette.NightHigh, RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("WHAT YOU SPELL", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
        listOf(Triple("Nouns", stats.nounsCast, Color(0xFF7FB6FF)), Triple("Verbs", stats.verbsCast, Palette.Ember), Triple("Adjectives", stats.adjectivesCast, Palette.Lilac)).forEach { (label, count, c) ->
            Row(Modifier.holdForInfo({ InfoCard(label, listOf("*${count * 100 / total}%* of Wren's words could be ${label.lowercase()}. Some {charms} favor one kind of word."), tag = n(count)) })) {
                Text(label, color = Palette.GoldPale, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Text("$count · ${count * 100 / total}%", color = c, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(Modifier.fillMaxWidth().height(9.dp).background(Palette.Night, RoundedCornerShape(50))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth((count / total.toFloat()).coerceIn(0f, 1f)).background(c, RoundedCornerShape(50)))
            }
        }
        Text("Share of ${n(stats.wordsCast)} words. One word can be more than one type. ${stats.rareWords} used Qu or Z.", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
    }
}

@Composable
private fun WinTile(count: Int, title: String, sub: String, c: Color, modifier: Modifier) {
    Column(modifier.background(Palette.NightHigh, RoundedCornerShape(14.dp)).padding(12.dp)) {
        Text(count.toString(), color = c, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 24.sp)
        Text(title, color = Palette.GoldPale, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        Text(sub, color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 14.sp)
    }
}

@Composable
private fun TopWords(list: List<WordRecord>, longest: Boolean, onToggle: (Boolean) -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Palette.NightHigh, RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("TOP 10 WORDS", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp, modifier = Modifier.weight(1f))
            Row(Modifier.background(Palette.Night, RoundedCornerShape(20.dp)).padding(3.dp)) {
                listOf(false to "Strongest", true to "Longest").forEach { (v, label) ->
                    Text(label, color = if (v == longest) Palette.Ink else Palette.GoldPale, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.background(if (v == longest) Palette.Gold else Color.Transparent, RoundedCornerShape(17.dp)).clickable { onToggle(v) }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }
        if (list.isEmpty()) Text("Nothing yet. Go spell something!", color = Palette.Mist, fontSize = 13.sp)
        list.forEachIndexed { i, r ->
            Row(Modifier.fillMaxWidth().holdForInfo({ Holds.word(r) }).padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                val medal = when (i) { 0 -> Palette.Gold; 1 -> Palette.Silver; 2 -> Palette.Bronze; else -> Palette.Dusk }
                Box(Modifier.size(26.dp).background(medal, CircleShape), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = if (i < 3) Palette.Ink else Palette.GoldPale, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(12.dp))
                Text(r.word, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 17.sp, letterSpacing = 1.sp, modifier = Modifier.weight(1f), maxLines = 1)
                Text("${r.word.length} letters", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                TierChip(r.damage)
            }
        }
    }
}
