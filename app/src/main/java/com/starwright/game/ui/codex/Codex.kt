package com.starwright.game.ui.codex

import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.holdForInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starwright.game.logic.Achievement
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Board
import com.starwright.game.logic.Charm
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.Item
import com.starwright.game.logic.Loadout
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Tile
import com.starwright.game.logic.WordRecord
import com.starwright.game.logic.intent
import com.starwright.game.ui.CodexTab
import com.starwright.game.ui.GameViewModel
import com.starwright.game.ui.art.Starfield
import com.starwright.game.ui.art.CreaturePortrait
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.battle.LetterTile
import com.starwright.game.ui.battle.drawItemIcon
import com.starwright.game.ui.theme.Palette
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale

@Composable
fun CodexScreen(vm: GameViewModel, tab: CodexTab) {
    val stats by vm.stats.collectAsStateWithLifecycle()
    val unlocked by vm.achievements.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val loadout by vm.loadout.collectAsStateWithLifecycle()
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    val beaten by vm.beaten.collectAsStateWithLifecycle()
    val xp by vm.xp.collectAsStateWithLifecycle()
    BackHandler { if (tab == CodexTab.GUIDE) vm.openCodex(CodexTab.CHARMS) else vm.openMap() }

    Column(Modifier.fillMaxSize().background(Palette.Night)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                CodexTab.CHARMS -> CharmsPage(loadout, history.progress, onBack = vm::openMap, onHelp = { vm.openCodex(CodexTab.GUIDE) })
                CodexTab.BESTIARY -> BestiaryPage(stats, beaten, onBack = vm::openMap, onHelp = { vm.openCodex(CodexTab.GUIDE) })
                CodexTab.LOGBOOK -> LogbookPage(stats, unlocked, xp, inventory, beaten, onBack = vm::openMap, onHelp = { vm.openCodex(CodexTab.GUIDE) }, onReset = vm::resetProgress)
                CodexTab.GUIDE -> GuidePage(inventory, history.progress, onBack = { vm.openCodex(CodexTab.CHARMS) })
            }
        }
        if (tab != CodexTab.GUIDE) CodexTabs(tab) { vm.openCodex(it) }
    }
}

/** The codex's top bar: back to the chart, the page's title and count, and help. */
@Composable
internal fun CodexHeader(title: String, subtitle: String, onBack: () -> Unit, onHelp: (() -> Unit)?, backLabel: String = "‹ Chart") {
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).height(56.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(backLabel, color = Palette.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.width(76.dp).clickable(onClick = onBack).padding(vertical = 12.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontFamily = com.starwright.game.ui.theme.Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Palette.GoldPale)
            Text(subtitle, color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Box(Modifier.width(76.dp), contentAlignment = Alignment.CenterEnd) {
            if (onHelp != null) Box(
                Modifier.size(40.dp).background(Palette.NightHigh, androidx.compose.foundation.shape.CircleShape).border(1.dp, Palette.Mist.copy(alpha = 0.4f), androidx.compose.foundation.shape.CircleShape).holdForInfo({ Holds.tab(CodexTab.GUIDE) }, onHelp, tapLabel = "Guide"),
                contentAlignment = Alignment.Center,
            ) { Text("?", color = Palette.GoldPale, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
        }
    }
}

private val TAB_ICONS = mapOf(
    CodexTab.CHARMS to "M12 1.8V4 M12 4a8.5 8.5 0 1 0 .01 0Z M12 8.2l1.2 2.6 2.6 1.2-2.6 1.2-1.2 2.6-1.2-2.6-2.6-1.2 2.6-1.2Z",
    CodexTab.BESTIARY to "M5 20.5c0-8.5 2.6-14.5 7-14.5s7 6 7 14.5l-2.3-1.6-2.4 1.6-2.3-1.6-2.3 1.6-2.4-1.6Z M10 12.4h.01 M14 12.4h.01",
    CodexTab.LOGBOOK to "M3 5.5c3-1 6-1 9 1 3-2 6-2 9-1V19c-3-1-6-1-9 1-3-2-6-2-9-1Z M12 6.5V20",
)

/** Charms, Bestiary and Logbook along the bottom. */
@Composable
private fun CodexTabs(tab: CodexTab, onPick: (CodexTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(Palette.NightHigh, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .border(1.dp, Palette.Gold.copy(alpha = 0.25f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(CodexTab.CHARMS, CodexTab.BESTIARY, CodexTab.LOGBOOK).forEach { t ->
            val on = t == tab
            val color = if (on) Palette.Gold else Palette.Mist
            Column(
                Modifier.weight(1f).height(56.dp).background(if (on) Palette.Gold.copy(alpha = 0.14f) else Color.Transparent, RoundedCornerShape(16.dp)).holdForInfo({ Holds.tab(t) }, { onPick(t) }, tapLabel = t.label),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Canvas(Modifier.size(24.dp)) {
                    scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
                        drawPath(medallionPath(TAB_ICONS.getValue(t)), color, style = androidx.compose.ui.graphics.drawscope.Stroke(1.8f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    }
                }
                Text(t.label, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** Items, celestial tiles and hazards: the rules reference, behind the help button. */
@Composable
private fun GuidePage(inventory: com.starwright.game.logic.Inventory, progress: com.starwright.game.logic.ExpeditionProgress, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        CodexHeader("Guide", "Expeditions, gear and board rules", onBack, null, backLabel = "‹ Codex")
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            header("EXPEDITIONS")
            item { Card(Modifier.holdForInfo({ InfoCard("Elite", listOf("An optional, harder fight at the fork.", "Win for a seal, extra {XP}, a sure supply and a {Halo} if there's room. It's needed for mastery.")) })) {
                Title("Choose your path")
                Body("Each of the 30 expeditions has one optional elite. Most full paths have seven fights at Dusk, eight at Midnight and nine Before Dawn.")
                Body("Mid-bosses and veterans are required. At a fork, take the optional elite for a seal, extra XP, a guaranteed supply and a Halo if space permits. Beat the guardian for equipment. Repeat wins pay half XP, rounded up.")
                Body("Start each battle at full health. Your board carries over without hazards. Two revival stars cover the whole expedition. A retry restores the opening but spent supplies stay spent.")
            } }
            item { Card(Modifier.holdForInfo({ InfoCard("Enemy moves", listOf("The move above an enemy comes next, with the damage it would do.", "Moves repeat in order. The Bestiary lists them for every creature Wren has met.")) })) {
                Title("Reading the late fights")
                Body("Hold an enemy or its next move for its rules. At Midnight, watch for changes in resistance and for guards that grow with Blight or stolen goods.")
                Body("Before Dawn, check the intent for the named letter, armor or storm charge. The mirror answers your previous cast. The archive weakens repeated words. The last guardian changes moves twice in one fight.")
            } }
            item { Card(Modifier.holdForInfo({ Holds.mastery(progress.mastered.size) })) {
                Title("Mastery · ◆ ${progress.mastered.size} / 30")
                Body("Clear in one expedition with the elite, no retries and no voluntary New letters. Items, Shuffle and automatic board correction are safe. Earn each diamond once, including on replays.")
                Body("Choose two charms and an optional companion in the tent. Guardian upgrades replace earlier forms. Upgraded positions add one level while equipped. Swap positions before departure.")
                com.starwright.game.logic.Mastery.milestones.forEach { (count, label) ->
                    Body("${if (progress.mastered.size >= count) "◆" else "◇"} $count · $label")
                }
            } }
            header("SUPPLIES")
            item { Card(Modifier.holdForInfo({ InfoCard("Supplies", listOf("Using one is {Free}: it doesn't end your turn.", "Enemies drop more. Hold any supply below to read about it.")) })) {
                Body("Stock travels automatically. Potions cost no turn. Ember Vials cannot stack. Temporary supplies are used first and expire at expedition end. Lantern Oil removes ailments and unsealed hazards even while muted.")
            } }
            items(com.starwright.game.logic.Items.campaignItems) { i -> ItemCard(i, inventory[i]) }
            header("CELESTIAL TILES")
            items(StarKind.entries) { k -> StarCard(k) }
            header("HAZARDS · CHECK EACH EFFECT AND HOW IT ENDS")
            items(Hazard.entries) { h -> HazardCard(h) }
        }
    }
}

private fun LazyGridScope.header(text: String) = item(span = { GridItemSpan(maxLineSpan) }) {
    Text(text, color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
}

@Composable
internal fun Card(modifier: Modifier = Modifier, highlight: Color = Palette.Dusk, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Palette.NightHigh.copy(alpha = 0.9f), RoundedCornerShape(16.dp))
            .border(1.dp, highlight, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) { content() }
}

@Composable
private fun Title(text: String, color: Color = Color.White) = Text(text, color = color, style = MaterialTheme.typography.titleMedium)

@Composable
private fun Body(text: String, color: Color = Palette.Mist) = Text(text, color = color, fontSize = 14.sp, lineHeight = 19.sp)

// ---- Records -------------------------------------------------------------------------------

private fun LazyGridScope.records(stats: com.starwright.game.logic.Stats) {
    item(span = { GridItemSpan(maxLineSpan) }) {
        Card {
            Title("Totals", Palette.Gold)
            val rows = listOf(
                "Words cast" to stats.wordsCast, "Total damage" to stats.totalDamage, "Battles won" to stats.battlesWon,
                "Battles lost" to stats.battlesLost, "Best hit" to stats.bestDamage, "Longest word" to stats.longestLength,
                "Celestial tiles forged" to stats.starsForged, "Items used" to stats.itemsUsed, "Verbs cast" to stats.verbsCast,
                "Nouns cast" to stats.nounsCast, "Adjectives cast" to stats.adjectivesCast, "Shuffles" to stats.shuffles,
                "New letters drawn" to stats.newLetters, "Flawless wins" to stats.flawlessWins,
                "Overkills" to stats.overkills,
                "Best overkill" to (com.starwright.game.logic.OverkillGrade.entries.getOrNull(stats.bestOverkillGrade)?.label ?: "—"),
            )
            rows.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth()) {
                    pair.forEach { (label, value) ->
                        Row(Modifier.weight(1f).padding(vertical = 2.dp)) {
                            Text(label, color = Palette.Mist, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(value.toString(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(end = 12.dp))
                        }
                    }
                }
            }
        }
    }
    item { RecordList("Longest words", stats.longestWords) }
    item { RecordList("Strongest words", stats.strongestWords) }
}

@Composable
private fun RecordList(title: String, list: List<WordRecord>) {
    Card {
        Title(title, Palette.Gold)
        if (list.isEmpty()) Body("Nothing yet. Go spell something!")
        list.forEachIndexed { i, r ->
            Row(Modifier.fillMaxWidth()) {
                Text("${i + 1}.", color = Palette.Mist, modifier = Modifier.width(28.dp))
                Text(r.word, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${r.word.length} letters · ${r.damage}", color = Palette.GoldPale, fontSize = 13.sp)
            }
        }
    }
}

// ---- Achievements and charms -------------------------------------------------------------

/**
 * One achievement: its highest tier so far, a pip per tier for ladders, the next goal with a progress bar,
 * and any charm a tier awards. [reached] is the highest tier index reached, or -1.
 */
@Composable
internal fun AchievementCard(a: Achievement, reached: Int, stats: com.starwright.game.logic.Stats) {
    val done = reached == a.goals.lastIndex
    val color = Palette.tier(reached, a.isLadder)
    Card(Modifier.alpha(if (reached >= 0) 1f else 0.8f).holdForInfo({ Holds.achievement(a, reached, stats) }), color) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(30.dp)) {
                val r = size.minDimension / 2
                drawPath(starPath(center.x, center.y, r, r * 0.38f), color)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Title(a.title, if (reached >= 0) color else Color.White)
                if (a.isLadder) Text(if (reached >= 0) a.tierLabel(reached) else "Not started", color = Palette.Mist, fontSize = 12.sp)
            }
            if (a.isLadder) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                a.goals.indices.forEach { t ->
                    Canvas(Modifier.size(14.dp)) {
                        val r = size.minDimension / 2
                        drawPath(starPath(center.x, center.y, r, r * 0.42f), if (t <= reached) Palette.tier(t) else Palette.Dusk)
                    }
                }
            }
        }
        val next = if (done) a.goals.lastIndex else reached + 1
        val label = a.tierLabel(next)
        Body(when {
            done && a.isLadder -> "Complete. ${a.describe(next)}"
            label.isEmpty() -> a.describe(next)
            else -> "$label: ${a.describe(next)}"
        })
        val (now, goal) = a.progress(stats)
        val frac = if (done) 1f else (now.toFloat() / goal).coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth().height(8.dp).background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(50))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(if (done) color else Palette.Teal, RoundedCornerShape(50)))
        }
        Text(if (done) (if (a.isLadder) "All tiers reached" else "Unlocked") else "${minOf(now, goal)} / $goal", color = Palette.Mist, fontSize = 12.sp)
    }
}

/** A charm's medallion, small (chips, cards, banners). */
fun DrawScope.drawCharmIcon(charm: Charm, owned: Boolean) = drawMedallion(charm, owned)

@Composable
private fun CharmCard(charm: Charm, owned: Boolean, worn: Boolean, onToggle: () -> Unit) {
    Card(Modifier.clickable(enabled = owned, onClick = onToggle).alpha(if (owned) 1f else 0.6f), if (worn) Palette.Teal else Palette.Dusk) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp)) { drawCharmIcon(charm, owned) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Title(if (owned) charm.label else "Unknown charm", if (worn) Palette.Teal else Color.White)
                Body(if (owned) charm.description else "Earned by: ${charm.earnedBy}")
            }
            if (owned) Text(if (worn) "Worn" else "Wear", color = if (worn) Palette.Ink else Color.White, fontWeight = FontWeight.Bold,
                modifier = Modifier.background(if (worn) Palette.Teal else Palette.Dusk, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp))
        }
        if (owned) Text(charm.flavor, color = Palette.Mist, fontStyle = FontStyle.Italic, fontSize = 13.sp)
    }
}

// ---- Libraries -----------------------------------------------------------------------------

@Composable
private fun ItemCard(item: Item, count: Int) {
    Card(Modifier.holdForInfo({ InfoText.item(item, count, null) })) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp)) { drawItemIcon(item) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { Title(item.label); Body(item.effect) }
            Text("×$count", color = Palette.Gold, fontWeight = FontWeight.Bold)
        }
        Body("Free to use: it doesn't end your turn.")
        val droppers = Campaign.battles.filter { e -> e.drops.weights.any { it.first == item } }.sortedByDescending { e -> e.drops.weights.first { it.first == item }.second }
        if (droppers.isNotEmpty()) Body("Possible drops include " + droppers.take(3).joinToString(", ") { it.name } + ".")
        Text(item.flavor, color = Palette.Mist, fontStyle = FontStyle.Italic, fontSize = 13.sp)
    }
}

@Composable
private fun StarCard(kind: StarKind) {
    Card(Modifier.holdForInfo({ InfoText.star(kind) })) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterTile(Tile(-1, 'S', star = kind), width = 56.dp, enabled = false)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Title(kind.label, Palette.Gold); Body(kind.effect) }
        }
        Body("Forged by: ${kind.forgedBy}")
        Text(kind.flavor, color = Palette.Mist, fontStyle = FontStyle.Italic, fontSize = 13.sp)
    }
}

@Composable
private fun HazardCard(hazard: Hazard) {
    val users = Campaign.battles.filter { e ->
        (e.pattern + e.phases.flatMap { it.pattern }).any { m ->
            when (hazard) {
                Hazard.HOLLOWED -> m is EnemyMove.Hollow
                Hazard.ROOTED -> m is EnemyMove.Root
                Hazard.DRIFTING -> m is EnemyMove.Drift
                Hazard.SHADOWED -> m is EnemyMove.Shadow
                Hazard.LURING -> m is EnemyMove.Lure
                Hazard.RIMED -> m is EnemyMove.Rime
                Hazard.SMOULDERING -> m is EnemyMove.Smoulder
                Hazard.FROZEN -> m is EnemyMove.Freeze
                Hazard.THORNED -> m is EnemyMove.Thorn
                Hazard.BLIGHTED -> m is EnemyMove.Blight
                Hazard.HEXED -> m is EnemyMove.Hex
                Hazard.WILTED -> m is EnemyMove.Wilt
                Hazard.WILDFIRE -> m is EnemyMove.Wildfire
            }
        }
    }
    Card(Modifier.holdForInfo({ InfoText.hazard(hazard) })) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterTile(Tile(-1, 'R', hazard = hazard, hazardTurns = if (hazard == Hazard.FROZEN) Board.FREEZE_TURNS else 2), width = 56.dp, enabled = false)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Title(hazard.label, Palette.Rose); Body(hazard.effect) }
        }
        Body("Ends: ${hazard.endsWhen}")
        if (users.isNotEmpty()) Body("Used by: " + users.joinToString(", ") { it.name })
    }
}

@Composable
private fun BestiaryCard(enemy: com.starwright.game.logic.EnemyDef, seen: Boolean, defeated: Int) {
    Card(highlight = if (defeated > 0) Palette.Teal else Palette.Dusk) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp)) {
                if (seen) CreaturePortrait(enemy, Modifier.fillMaxSize())
                else Text("?", color = Palette.Mist, fontSize = 32.sp, modifier = Modifier.align(Alignment.Center))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Title(if (seen) enemy.name else "Not yet met", if (enemy.boss && seen) Palette.Gold else Color.White)
                if (seen) Body(enemy.blurb)
            }
        }
        if (seen) {
            Body("Health ${enemy.maxHp} · Defeated $defeated time${if (defeated == 1) "" else "s"}")
            Body("Moves: " + enemy.pattern.joinToString(" → ") { enemy.namedIntent(it) })
            Body(com.starwright.game.ui.info.InfoText.spoils(enemy))
        }
    }
}
