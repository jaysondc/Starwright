package com.starwright.game.ui.codex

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
import com.starwright.game.ui.art.drawEnemy
import com.starwright.game.ui.art.rememberIdlePhase
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.battle.LetterTile
import com.starwright.game.ui.battle.drawItemIcon
import com.starwright.game.ui.theme.Palette

@Composable
fun CodexScreen(vm: GameViewModel, tab: CodexTab) {
    val stats by vm.stats.collectAsStateWithLifecycle()
    val unlocked by vm.achievements.collectAsStateWithLifecycle()
    val loadout by vm.loadout.collectAsStateWithLifecycle()
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    BackHandler { vm.openMap() }

    Box(Modifier.fillMaxSize()) {
        Starfield(Modifier.fillMaxSize(), seed = 21, count = 70)
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("‹ Map", color = Palette.Mist, modifier = Modifier.clickable { vm.openMap() }.padding(vertical = 6.dp))
                Spacer(Modifier.weight(1f))
                Text("Codex", style = MaterialTheme.typography.headlineSmall, color = Palette.Gold)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CodexTab.entries.forEach { t ->
                    val on = t == tab
                    Text(
                        t.label,
                        color = if (on) Palette.Ink else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(if (on) Palette.Gold else Palette.NightHigh.copy(alpha = 0.85f), RoundedCornerShape(50))
                            .clickable { vm.openCodex(t) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 300.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (tab) {
                    CodexTab.RECORDS -> records(stats)
                    CodexTab.ACHIEVEMENTS -> items(Achievement.entries) { a -> AchievementCard(a, unlocked[a] ?: -1, stats) }
                    CodexTab.CHARMS -> {
                        header("Wear up to ${Loadout.SLOTS} charms. Tap one you own to put it on or take it off. (${loadout.equipped.size}/${Loadout.SLOTS} worn)")
                        // A charm that has been upgraded is listed as its upgrade only.
                        val shown = Charm.entries.filter { c -> com.starwright.game.logic.Charms.upgrades[c]?.let { it !in loadout.owned } ?: true }
                        items(shown) { c -> CharmCard(c, c in loadout.owned, c in loadout.equipped) { vm.toggleCharm(c) } }
                    }
                    CodexTab.ITEMS -> items(Item.entries) { i -> ItemCard(i, inventory[i]) }
                    CodexTab.STARS -> items(StarKind.entries) { k -> StarCard(k) }
                    CodexTab.HAZARDS -> items(Hazard.entries) { h -> HazardCard(h) }
                    CodexTab.BESTIARY -> items(Campaign.battles) { e ->
                        BestiaryCard(e, e.id in stats.seen, stats.defeated[e.id] ?: 0)
                    }
                }
            }
        }
    }
}

private fun LazyGridScope.header(text: String) = item(span = { GridItemSpan(maxLineSpan) }) {
    Text(text, color = Palette.Mist, modifier = Modifier.padding(4.dp))
}

@Composable
private fun Card(modifier: Modifier = Modifier, highlight: Color = Palette.Dusk, content: @Composable () -> Unit) {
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
                "Star tiles forged" to stats.starsForged, "Items used" to stats.itemsUsed, "Verbs cast" to stats.verbsCast,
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
private fun AchievementCard(a: Achievement, reached: Int, stats: com.starwright.game.logic.Stats) {
    val done = reached == a.goals.lastIndex
    val color = Palette.tier(reached, a.isLadder)
    Card(Modifier.alpha(if (reached >= 0) 1f else 0.8f), color) {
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
        a.rewards.forEach { (tier, charm) ->
            val prefix = if (a.isLadder) "${a.tierLabel(tier)} reward" else "Reward"
            Text("$prefix: ${charm.label}" + if (tier <= reached) " ✓" else "", color = Palette.Teal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** A round medallion icon for a charm. */
fun DrawScope.drawCharmIcon(charm: Charm, owned: Boolean) {
    val r = size.minDimension / 2
    drawCircle(if (owned) Palette.Gold else Palette.Dusk, radius = r)
    drawCircle(Palette.NightHigh, radius = r * 0.8f)
    val k = Charm.entries.indexOf(charm)
    drawPath(starPath(center.x, center.y, r * 0.55f, r * 0.2f, points = 4 + k % 4), if (owned) Palette.GoldPale else Palette.Mist.copy(alpha = 0.4f))
}

@Composable
private fun CharmCard(charm: Charm, owned: Boolean, worn: Boolean, onToggle: () -> Unit) {
    Card(Modifier.clickable(enabled = owned, onClick = onToggle).alpha(if (owned) 1f else 0.6f), if (worn) Palette.Teal else Palette.Dusk) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp)) { drawCharmIcon(charm, owned) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Title(if (owned) charm.label else "Unknown charm", if (worn) Palette.Teal else Color.White)
                Body(if (owned) charm.effect else "Earned by: ${charm.earnedBy}")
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
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp)) { drawItemIcon(item) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { Title(item.label); Body(item.effect) }
            Text("×$count", color = Palette.Gold, fontWeight = FontWeight.Bold)
        }
        Body("Free to use: it doesn't end your turn.")
        val droppers = Campaign.battles.filter { e -> e.drops.weights.any { it.first == item } }.sortedByDescending { e -> e.drops.weights.first { it.first == item }.second }
        Body("Dropped most by: " + droppers.take(3).joinToString(", ") { it.name })
        Text(item.flavor, color = Palette.Mist, fontStyle = FontStyle.Italic, fontSize = 13.sp)
    }
}

@Composable
private fun StarCard(kind: StarKind) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterTile(Tile(-1, 'S', star = kind), 56.dp, null, false, false) {}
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
        e.pattern.any { m ->
            when (hazard) {
                Hazard.HOLLOWED -> m is EnemyMove.Hollow
                Hazard.ROOTED -> m is EnemyMove.Root
                Hazard.DRIFTING -> m is EnemyMove.Drift
                Hazard.SHROUDED -> m is EnemyMove.Shroud
                Hazard.THORNED -> m is EnemyMove.Thorn
                Hazard.BLIGHTED -> m is EnemyMove.Blight
                Hazard.TETHERED -> m is EnemyMove.Tether
            }
        }
    }
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterTile(Tile(-1, 'R', hazard = hazard, hazardTurns = 2), 56.dp, null, false, false) {}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Title(hazard.label, Palette.Rose); Body(hazard.effect) }
        }
        Body("Ends: ${hazard.endsWhen}")
        if (users.isNotEmpty()) Body("Used by: " + users.joinToString(", ") { it.name })
    }
}

@Composable
private fun BestiaryCard(enemy: com.starwright.game.logic.EnemyDef, seen: Boolean, defeated: Int) {
    val t = rememberIdlePhase(2600)
    Card(highlight = if (defeated > 0) Palette.Teal else Palette.Dusk) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp)) {
                if (seen) Canvas(Modifier.fillMaxSize()) { drawEnemy(enemy.look, t, enemy.role == com.starwright.game.logic.Role.ELITE) }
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
            Body("Moves: " + enemy.pattern.joinToString(" → ") { it.intent() })
            Body((if (enemy.role.dropChance >= 100) "Drops: " else "Drops on ${enemy.role.dropChance}% of wins: ") + enemy.drops.describe())
        }
    }
}
