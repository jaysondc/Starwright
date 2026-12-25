package com.starwright.game.ui.codex

import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.logic.xp
import com.starwright.game.ui.info.InfoText

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Act
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Chapter
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Levels
import com.starwright.game.logic.Role
import com.starwright.game.logic.Stats
import com.starwright.game.logic.explain
import com.starwright.game.logic.intent
import com.starwright.game.ui.art.CreaturePortrait
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette

/** Wren's notes on the creatures she's met: what she'd tell herself before the next fight. */
private val NOTES = mapOf(
    "wickless_knight" to "I can use a braced turn to clear awkward letters.",
    "grandmother_mire" to "I spend the lure before the marsh can feed on it.",
    "mask_collector" to "I use an Ember Vial before the first theft. A full satchel makes a good shield.",
    "iron_miller" to "The roots won’t move. A letter touching one can still jam the mill.",
    "ashen_stag" to "I save my Oil until the taller flames catch.",
    "bellkeeper" to "I hold a big word for the silent beat.",
    "black_beacon" to "If I spend my stars now, its beam will be weaker.",
    "hollow_antler" to "I keep one shining letter for the guard turn.",
    "last_whisper" to "A little word first. Then a big one before the echo comes back.",
    "exiled_warden" to "If I can handle the lure, I can keep my Oil for Scorch and Daze.",
    "gloomwisp" to "It only bites. A safe place to try out long words.",
    "murk_moth" to "Hollowed tiles are worth nothing. Tuck them into a short word to clear them out.",
    "brine_lurker" to "Drifting letters change every turn. Use the good ones while they last.",
    "rust_owl" to "Rooted tiles won't budge for a few turns; Lantern Oil pulls them up. When it braces, cast something small and save the big word.",
    "cinder_jackal" to "Lots of little bites. Thorned tiles cost a share of my max HP, so step around them.",
    "lampless_king" to "Six moves, then he starts over. His Siphon heals him, so don't let it drag on.",
    "reedling" to "Roots again. Keep a Lantern Oil for it.",
    "bog_lantern" to "Its lure costs a little now, or a lot later. Spend that tile early.",
    "mire_toad" to "When it braces, a small word. Save the long one for after.",
    "old_snapjaw" to "Three-letter words barely tickle him. Go long, and brace for the hit after his Wind Up.",
    "marsh_mother" to "She heals a little every turn. Keep hitting and don't give her room to breathe.",
    "pocket_imp" to "He pockets whatever I have most of. I get it back after, but use it first if I need it.",
    "wax_wraith" to "Next time: weather words. It melts.",
)

/** A note for a creature without one of its own, from the trick it fights with. */
private fun noteFor(e: EnemyDef): String = NOTES[e.id] ?: when {
    e.id == "glass_mammoth" -> "If I save the ice for a big word, I can crack the armor and take its neighbors with me."
    e.id == "spore_queen" -> "Oil clears the rot before she counts it."
    e.id == "astronomer_engine" -> "Check the letter above the engine before building a word."
    e.id == "falling_star" -> "Save my Ember Vial for the fourth word."
    e.id == "unwritten" -> "An anagram is a fresh word here."
    e.id == "hollow_wren" -> "A short word now makes the next response simpler."
    e.id == "hollow" -> "Bring Oil for the middle of the fight. Save a Comet for the end."
    e.pattern.any { it is EnemyMove.Smoulder } -> "Spend the lowest coals first. They scorch me when they hit bottom."
    e.traits.thickHide > 0 -> "Short words bounce off. Go long."
    e.traits.regrowth > 0 -> "It heals after every turn. Keep the pressure on."
    e.traits.escapeTurn > 0 -> "It runs if I'm slow. Spell big, and early."
    e.shifts -> "What it fears changes as it weakens. Watch the tab on my word bar."
    e.pattern.any { it == EnemyMove.Petrify } -> "That stare costs me two turns. Save a Comet or the Quiet Bell for it."
    e.pattern.any { it is EnemyMove.Stun } -> "Raise a ward before the heavy blow, or I lose a turn."
    e.pattern.any { it is EnemyMove.Reflect } -> "Its mirrors answer every word that hurts. A few strong ones cost me less than many small ones."
    e.pattern.any { it is EnemyMove.Stasis } -> "My charms go to sleep here. Spell as if I'd packed none."
    e.pattern.any { it is EnemyMove.Wildfire } -> "Oil won't touch that fire. Spend the letter, or keep a star beneath it."
    e.pattern.any { it is EnemyMove.Wilt } -> "Wilt waits one turn before it spreads. That turn is mine."
    e.pattern.any { it is EnemyMove.Hex } -> "A hexed letter hits as hard as ever. The bill comes three turns later."
    e.pattern.any { it is EnemyMove.Wound } -> "The cut gets worse each turn. Any shining tile closes it."
    e.pattern.any { it is EnemyMove.Venom } -> "Its venom queues up. Oil draws out the lot."
    e.weakness != null -> "${e.weakness.label} words hurt it half again as much."
    e.pattern.any { it is EnemyMove.Blight } -> "Blight spreads from any tile I leave unused. Spend those first."
    e.pattern.any { it is EnemyMove.Freeze } -> "Ice locks a letter. Spell with the tile beside it, then use the star next time."
    e.pattern.any { it is EnemyMove.Rime } -> "Rime shatters when I use it. Spell its neighbors into the same word, or wait it out."
    e.pattern.any { it is EnemyMove.Lure } -> "A lure costs a little now, or a lot later. Spend that tile early."
    e.pattern.any { it is EnemyMove.Shadow } -> "Shadows drain their own tile and its neighbors. Clear the source before using a nearby star."
    e.pattern.any { it is EnemyMove.Root } -> "Rooted tiles won't budge for a few turns. Lantern Oil pulls them up."
    e.pattern.any { it is EnemyMove.Hollow } -> "Hollowed tiles are worth nothing. Tuck them into a short word."
    e.pattern.any { it is EnemyMove.Brace } -> "When it braces, a small word. Save the long one for after."
    e.pattern.any { it is EnemyMove.Siphon || it is EnemyMove.Mend } -> "It heals itself. Don't let the fight drag on."
    e.pattern.any { it is EnemyMove.WindUp } -> "After it winds up, the next hit lands double. Heal or ward first."
    else -> "Watch its next move and plan around it."
}

/** A chapter's backdrop behind its creatures: its sky, from the environment designs. */
private fun chapterSky(n: Int): Brush = when (n) {
    1 -> Brush.verticalGradient(0f to Color(0xFF252D63), 0.72f to Color(0xFF6B4B7E), 1f to Color(0xFFA8667A))
    2 -> Brush.verticalGradient(0f to Color(0xFF1C3046), 0.72f to Color(0xFF2D5554), 1f to Color(0xFF4C7656))
    3 -> Brush.verticalGradient(0f to Color(0xFF281D49), 0.7f to Color(0xFF5A2E5E), 1f to Color(0xFFA4573E))
    in 11..20 -> Brush.verticalGradient(listOf(Color(0xFF0E1433), Color(0xFF1A2150), Color(0xFF2B2A63)))
    else -> Brush.verticalGradient(listOf(Color(0xFF252D63), Color(0xFF3B2F63), Color(0xFF6B4B7E)))
}

/**
 * The Bestiary: an act at a time, each chapter's creatures as cards (met ones drawn, the rest a question mark), and a
 * page for each with its moves in order and Wren's note.
 */
@Composable
internal fun BestiaryPage(stats: Stats, beaten: Set<String>, onBack: () -> Unit, onHelp: () -> Unit) {
    val met = Campaign.battles.filter { it.id in stats.seen }
    var open by remember { mutableStateOf<EnemyDef?>(null) }
    val current = Campaign.latestOpen(beaten)
    var act by remember { mutableStateOf(current.act) }
    val expanded = remember { mutableStateOf(Campaign.chapters.filter { Campaign.isChapterOpen(it, beaten) }.map { it.number }.toSet()) }

    open?.let { e ->
        BestiaryEntry(e, stats, met, onBack = { open = null }, onPick = { open = it })
        return
    }
    Column(Modifier.fillMaxSize()) {
        CodexHeader("Bestiary", "${met.size} of ${Campaign.battles.size} creatures noted", onBack, onHelp)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Act.entries.filter { a -> Campaign.chapters.any { it.act == a } }.forEach { a ->
                val reachable = Campaign.chapters.any { it.act == a && Campaign.isChapterOpen(it, beaten) }
                val on = a == act
                val ink = if (on) Palette.Ink else if (reachable) Palette.GoldPale else Palette.Mist
                Row(
                    Modifier.heightIn(min = 36.dp).background(if (on) Palette.Teal else Palette.NightHigh, RoundedCornerShape(50))
                        .border(1.dp, if (on) Palette.Teal else Palette.Mist.copy(alpha = 0.3f), RoundedCornerShape(50))
                        .holdForInfo({ Holds.act(a, stats, reachable) }, { act = a }, tapEnabled = reachable, tapLabel = a.title).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!reachable) Icon24("M6 11V8a6 6 0 0 1 12 0v3 M5 11h14v10H5Z", ink, 15.dp, 2f)
                    Text("Act ${"I".repeat(a.number)} · ${a.title}", color = ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        val seals = Campaign.chapters.filter { it.act == act }.flatMap { it.battles }.filter { it.role == Role.ELITE }
        Text("Elite seals · " + seals.joinToString(" ") { if ((stats.defeated[it.id] ?: 0) > 0) "◆" else "◇" },
            color = Palette.Gold, modifier = Modifier.padding(horizontal = 16.dp).holdForInfo({ Holds.seals(stats, seals) }))
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(Campaign.chapters.filter { it.act == act }) { c ->
                val isOpen = Campaign.isChapterOpen(c, beaten)
                val folded = c.number !in expanded.value
                ChapterSection(c, stats, beaten, isOpen, c == current, folded = folded,
                    onToggle = { expanded.value = if (folded) expanded.value + c.number else expanded.value - c.number },
                    onPick = { open = it })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterSection(c: Chapter, stats: Stats, beaten: Set<String>, open: Boolean, current: Boolean, folded: Boolean, onToggle: () -> Unit, onPick: (EnemyDef) -> Unit) {
    val relit = Campaign.isRelit(c, beaten)
    val noted = c.battles.count { it.id in stats.seen }
    Column(
        Modifier.fillMaxWidth().background(Palette.NightHigh, RoundedCornerShape(20.dp))
            .border(1.dp, if (current) Palette.Gold.copy(alpha = 0.5f) else Palette.Mist.copy(alpha = 0.18f), RoundedCornerShape(20.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).holdForInfo({ Holds.chapter(c, open) }, onToggle, tapLabel = if (folded) "Expand" else "Collapse"), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(if (relit) Palette.Mint else if (open) Palette.Gold else Palette.Dusk, CircleShape), contentAlignment = Alignment.Center) {
                // The same tick as a worn charm's check, drawn rather than typed.
                if (relit) androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
                    scale(size.width / 12f, size.height / 12f, pivot = Offset.Zero) { drawCheck(Palette.Ink) }
                }
                else Text(c.number.toString(), color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                // An area not reached yet keeps its name and theme hidden, as on the chart.
                Text(if (open) c.title else "Uncharted", fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (open) Palette.GoldPale else Palette.Mist)
                Text("Ch ${c.number} · $noted of ${c.battles.size} noted" + (c.theme?.takeIf { open }?.let { " · ${it.label}" } ?: ""), color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            com.starwright.game.ui.ExpandChevron(open = !folded)
        }
        if (!folded) androidx.compose.foundation.layout.BoxWithConstraints {
            // Three across on a phone. A wider screen fits more rather than blowing the portraits up.
            val across = (maxWidth / 170.dp).toInt().coerceIn(3, 7)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = across) {
                c.battles.forEachIndexed { i, e -> CreatureCard(c, i, e, stats, Modifier.weight(1f), onPick) }
                repeat((across - c.battles.size % across) % across) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CreatureCard(c: Chapter, place: Int, e: EnemyDef, stats: Stats, modifier: Modifier, onPick: (EnemyDef) -> Unit) {
    val seen = e.id in stats.seen
    val wins = stats.defeated[e.id] ?: 0
    Column(modifier.holdForInfo({ Holds.creature(e, seen) }, { onPick(e) }, tapEnabled = seen, tapLabel = if (seen) e.name else "Not yet met")) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1.13f)
                .then(if (seen) Modifier.background(chapterSky(c.number), RoundedCornerShape(12.dp)).border(if (e.boss) 1.5.dp else 1.dp, if (e.boss) Palette.Gold else Palette.Mist.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                else Modifier.drawBehind { drawRoundRect(Palette.Mist.copy(alpha = 0.35f), cornerRadius = CornerRadius(12.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))) }),
        ) {
            if (seen) CreaturePortrait(e, Modifier.fillMaxSize().padding(top = 8.dp, bottom = 2.dp, start = 10.dp, end = 10.dp))
            else Text("?", color = Palette.Mist.copy(alpha = 0.6f), fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 28.sp, modifier = Modifier.align(Alignment.Center))
            if (wins > 0) Text("×$wins", color = Palette.GoldPale, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).background(Palette.Night.copy(alpha = 0.8f), RoundedCornerShape(9.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
            if (e.role != Role.REGULAR) Text(e.role.label, color = Palette.Ink, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.TopStart).padding(5.dp).background(if (e.boss) Color(0xFFFF9AA5) else Palette.Silver, RoundedCornerShape(9.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(if (seen) e.name.removePrefix("The ") else "Not yet met", color = if (seen) Palette.GoldPale else Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(
            if (seen) "${e.maxHp} HP" + if (wins == 0) " · unbeaten" else "" else if (e.boss) "Boss" else if (e.role != Role.REGULAR) e.role.label else "Fight ${place + 1}",
            color = Palette.Mist, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        )
    }
}

/** A creature's page: its portrait on its chapter's sky, numbers, moves in order, and Wren's note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BestiaryEntry(e: EnemyDef, stats: Stats, met: List<EnemyDef>, onBack: () -> Unit, onPick: (EnemyDef) -> Unit) {
    val chapter = Campaign.chapterOf(e)
    val place = chapter?.battles?.indexOfFirst { it.id == e.id } ?: 0
    val page = met.indexOf(e)
    val wins = stats.defeated[e.id] ?: 0
    var move by remember(e.id) { mutableIntStateOf(0) }
    androidx.activity.compose.BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing.only(androidx.compose.foundation.layout.WindowInsetsSides.Top + androidx.compose.foundation.layout.WindowInsetsSides.Horizontal))
                .padding(horizontal = 12.dp).height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹ Bestiary", color = Palette.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 12.dp))
            Text("PAGE ${page + 1} OF ${met.size}", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            RoundNav("‹", page > 0) { onPick(met[page - 1]) }
            Spacer(Modifier.width(8.dp))
            RoundNav("›", page < met.size - 1) { onPick(met[page + 1]) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(230.dp).background(chapterSky(chapter?.number ?: 1), RoundedCornerShape(20.dp))) {
                    CreaturePortrait(e, Modifier.align(Alignment.Center).size(170.dp).offset(y = (-6).dp).holdForInfo({ Holds.creature(e, true) }))
                    Text("Chapter ${chapter?.number ?: "?"} · " + when { e.boss -> "Boss"; e.role != Role.REGULAR -> e.role.label; else -> "Fight ${place + 1}" },
                        color = Palette.GoldPale, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(10.dp).background(Palette.Night.copy(alpha = 0.7f), RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 3.dp))
                    if (wins > 0) Text("Defeated ×$wins", color = Palette.Gold, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).background(Palette.Night.copy(alpha = 0.7f), RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 3.dp))
                }
                Text(
                    e.name.removePrefix("The "), color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 24.sp,
                    modifier = Modifier.align(Alignment.BottomCenter).offset(y = 20.dp)
                        .background(Brush.radialGradient(listOf(Palette.IvoryLight, Palette.Ivory, Palette.IvoryDeep)), RoundedCornerShape(14.dp))
                        .border(2.dp, if (e.boss) Palette.Gold else Palette.Brass, RoundedCornerShape(14.dp)).padding(horizontal = 22.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                (if (e.boss) "Chapter boss" else if (e.role == Role.ELITE) "Elite · optional fight" else e.role.label) + (chapter?.theme?.let { " · ${it.label} words hit harder here" } ?: ""),
                color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().then(chapter?.let { c -> Modifier.holdForInfo({ Holds.chapter(c, true) }) } ?: Modifier),
            )
            if (e.role == Role.ELITE && wins > 0) {
                Text("◆ ${e.name.removePrefix("The ")} seal", color = Palette.Gold)
            }
            Text(e.blurb, color = Palette.GoldPale, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("♥", Palette.Rose, e.maxHp.toString(), "Health", Modifier.weight(1f).holdForInfo({ Holds.health(e) }))
                StatTile("★", Palette.Gold, wins.toString(), "Defeated", Modifier.weight(1f).holdForInfo({ Holds.defeated(wins) }))
                StatTile("✦", Palette.Mint, chapter?.xp(e, true).toString(), "First XP", Modifier.weight(1f).holdForInfo({ Holds.xp(chapter?.xp(e, true)) }))
            }
            Text(if (e.id == "hollow_wren") "ITS OPENING MOVE · THEN IT COPIES YOU" else "ITS MOVES · IN THIS ORDER, THEN AGAIN", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                e.pattern.forEachIndexed { i, m ->
                    val on = i == move
                    Text(
                        e.attackName(m), color = Palette.GoldPale, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.height(36.dp).background(Palette.NightHigh, RoundedCornerShape(18.dp))
                            .border(if (on) 1.5.dp else 1.dp, if (on) Palette.Gold else Palette.Mist.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                            .holdForInfo({ Holds.move(e, m) }, { move = i }, tapLabel = e.attackName(m)).padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
            e.pattern.getOrNull(move)?.let { m ->
                Column(Modifier.fillMaxWidth().background(Palette.NightHigh, RoundedCornerShape(14.dp)).border(1.dp, Palette.Mist.copy(alpha = 0.2f), RoundedCornerShape(14.dp)).padding(12.dp)) {
                    Text("${move + 1} · ${e.namedIntent(m)}", color = Palette.Lilac, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(com.starwright.game.ui.info.Markup.render(InfoText.moveDetails(e, m)), color = Palette.GoldPale, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
                }
            }
            e.phases.forEach { phase ->
                Text("At ${phase.atPct}% HP", color = Palette.Mist)
                phase.pattern.forEach { m -> Text("${e.namedIntent(m)} · ${m.explain()}", color = Palette.GoldPale, modifier = Modifier.holdForInfo({ Holds.move(e, m) })) }
                phase.traits.describe().forEach { Text(com.starwright.game.ui.info.Markup.render(it), color = Palette.Mist) }
            }
            e.traits.describe().forEach { line ->
                val term = com.starwright.game.ui.info.Markup.keywords(line).firstOrNull { it.definition != null }
                Text(com.starwright.game.ui.info.Markup.render(line), fontSize = 13.sp, lineHeight = 18.sp, color = Palette.Mist,
                    modifier = if (term != null) Modifier.holdForInfo({ com.starwright.game.ui.info.InfoCard.of(term) }) else Modifier)
            }
            Text(InfoText.payout(e), color = Palette.Mint, fontSize = 13.sp, modifier = Modifier.holdForInfo({ com.starwright.game.ui.info.InfoCard.of(com.starwright.game.ui.info.Keyword.XP) }))
            Text(InfoText.spoils(e), color = Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            // Wren's note, taped in.
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, start = 6.dp, end = 6.dp)) {
                Column(
                    Modifier.fillMaxWidth().rotate(-1.2f)
                        .drawBehind { drawRoundRect(Color.Black.copy(alpha = 0.25f), topLeft = Offset(0f, 4.dp.toPx()), size = size, cornerRadius = CornerRadius(6.dp.toPx())) }
                        .background(Palette.Ivory, RoundedCornerShape(6.dp)).padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 14.dp),
                ) {
                    Text("Wren's note", color = Palette.BrassDark, fontSize = 14.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold)
                    Text(noteFor(e), color = Palette.Ink, fontSize = 18.sp, lineHeight = 23.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold)
                }
                Box(Modifier.align(Alignment.TopCenter).offset(y = (-6).dp).rotate(3f).size(70.dp, 18.dp).background(Palette.GoldPale.copy(alpha = 0.55f)))
            }
        }
    }
}

@Composable
private fun RoundNav(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).alpha(if (enabled) 1f else 0.35f).background(Palette.NightHigh, CircleShape).border(1.dp, Palette.Mist.copy(alpha = 0.4f), CircleShape).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Palette.GoldPale, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}

@Composable
internal fun StatTile(icon: String, iconColor: Color, value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Palette.NightHigh, RoundedCornerShape(14.dp)).padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = iconColor, fontSize = 14.sp)
            Spacer(Modifier.width(4.dp))
            Text(value, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1)
        }
        Text(label, color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

