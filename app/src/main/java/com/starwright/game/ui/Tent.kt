package com.starwright.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.starwright.game.logic.*
import com.starwright.game.ui.art.wren.WrenFigure
import com.starwright.game.ui.battle.drawItemIcon
import com.starwright.game.ui.codex.*
import com.starwright.game.ui.info.*
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette

/**
 * Wren's tent: a compact Charms page. The cord and what's worn at the top, staff and companion below it, then the
 * satchel. An upgraded charm takes its base's cell and slot; mastery positions add a level, never a slot.
 */
@Composable
internal fun TentScreen(
    visit: TentVisit, staff: StaffSkin, threats: List<String>,
    select: (ExpeditionSetup) -> Unit, chooseStaff: (StaffSkin) -> Unit, close: () -> Unit, depart: () -> Unit,
) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val info = remember { InfoController() }
        var wardrobe by remember { mutableStateOf(false) }
        CompositionLocalProvider(LocalInfo provides info) {
            BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Palette.Night, Color(0xFF151B3D), Palette.Dusk)))
                .onSizeChanged { info.screenHeight = it.height.toFloat() }) {
                val wide = maxWidth > maxHeight && maxWidth >= 600.dp
                val tent = remember { TentState(visit, select) }.also { it.visit = visit }
                Column(Modifier.fillMaxSize()) {
                    val chapter = requireNotNull(Campaign.chapter(visit.area))
                    val diamonds = visit.profile.history.progress.mastered.size
                    CodexHeader("Wren’s tent", "Ch ${visit.area} · ${chapter.title} · ◆ $diamonds" + (if (diamonds >= 8) " ${Mastery.title(diamonds)}" else ""), close, null)
                    if (wide) Row(Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
                        Column(Modifier.width(360.dp).fillMaxHeight().padding(start = 16.dp, end = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                tent.CordPanel(diamonds)
                                tent.WornChips()
                                tent.Kit(staff) { wardrobe = true }
                            }
                            // Set out stays in reach however short the screen is.
                            SetOut(chapter, threats, depart)
                        }
                        tent.Satchel(Modifier.weight(1f), header = {}, bottom = 16.dp)
                    } else Box(Modifier.weight(1f)) {
                        tent.Satchel(Modifier.fillMaxSize(), bottom = 150.dp) {
                            full { tent.CordPanel(diamonds) }
                            full { tent.WornChips() }
                            full { tent.Kit(staff) { wardrobe = true } }
                        }
                        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .background(Brush.verticalGradient(0f to Color.Transparent, 0.25f to Palette.Night))
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                            .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 12.dp)) {
                            SetOut(chapter, threats, depart)
                        }
                    }
                }
                if (wardrobe) Wardrobe(visit.profile.history, staff, chooseStaff) { wardrobe = false }
                tent.SwapPrompt()
                InfoOverlay()
            }
        }
    }
}

private class TentState(first: TentVisit, val select: (ExpeditionSetup) -> Unit) {
    var visit by mutableStateOf(first)
    val gear get() = visit.selection
    val capacity get() = visit.capacity
    val options get() = visit.equipment
    var swap by mutableStateOf<Charm?>(null)
    var filter by mutableStateOf<CharmTag?>(null)

    /** One cell per charm family: the best version owned, or the base when neither is found yet. */
    val shown get() = tentCharms(options.charms)

    fun toggle(c: Charm) {
        val worn = gear.charms
        when {
            c in worn -> select(gear.copy(charms = worn - c))
            worn.size < capacity.charmSlots -> select(gear.copy(charms = worn + c))
            else -> swap = c
        }
    }

    @Composable
    fun SwapPrompt() {
        val c = swap ?: return
        AlertDialog(onDismissRequest = { swap = null }, title = { Text("Wear ${c.label}") },
            text = { Column { gear.charms.forEachIndexed { i, worn ->
                TextButton({ select(gear.copy(charms = gear.charms.toMutableList().also { it[i] = c })); swap = null }) { Text("In place of ${worn.label}") }
            } } }, confirmButton = { TextButton({ swap = null }) { Text("Cancel") } })
    }

    @Composable
    fun CordPanel(diamonds: Int) {
        Cord(gear.charms, capacity.charmSlots, diamonds, capacity.enhancedSlots) { select(gear.copy(charms = gear.charms - it)) }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    fun WornChips() {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            gear.charms.forEachIndexed { i, c ->
                val mastery = i < capacity.enhancedSlots
                WearChip(CharmArt.of(c).ink, "${c.label} · Lv ${c.baseLevel}${if (mastery) " → ${c.baseLevel + 1}" else ""}",
                    Palette.Gold, if (mastery) Palette.Mint else Palette.GoldPale, dashed = false)
            }
            repeat((capacity.charmSlots - gear.charms.size).coerceAtLeast(0)) { WearChip("M12 5v14 M5 12h14", "Empty slot", Palette.Mist, Palette.Mist, dashed = true) }
            if (gear.charms.size == 2 && capacity.enhancedSlots == 1) Text("⇄ Swap", color = Palette.Gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.height(30.dp).clickable { select(gear.copy(charms = gear.charms.reversed())) }.padding(horizontal = 8.dp, vertical = 7.dp))
        }
    }

    @Composable
    fun Kit(staff: StaffSkin, openWardrobe: () -> Unit) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KitTile("STAFF", staff.label, rarityColor(staff.rarity), Modifier.weight(1f), openWardrobe) {
                WrenFigure(Modifier.size(34.dp, 44.dp), skin = staff)
            }
            val friends = Charms.campaignGear.filter { it.familiar && it in options.companions }
            if (capacity.companionSlots == 0) KitTile("COMPANION", "Ch 3 guardian", Palette.Mist.copy(alpha = .5f), Modifier.weight(1f).alpha(.6f), null) {
                Text("?", color = Palette.Mist, fontWeight = FontWeight.ExtraBold)
            } else {
                val now = gear.companion
                // Tapping cycles through the companions, then travelling alone.
                val next = (friends + listOf<Charm?>(null)).let { it[(it.indexOf(now) + 1) % it.size] }
                KitTile("COMPANION", now?.label ?: "Travel alone", Palette.Teal, Modifier.weight(1f), { select(gear.copy(companion = next)) }) {
                    if (now != null) Canvas(Modifier.size(38.dp)) { drawMedallion(now, true) } else Text("–", color = Palette.Mist)
                }
            }
        }
    }

    @Composable
    fun Satchel(modifier: Modifier, bottom: androidx.compose.ui.unit.Dp, header: LazyGridScope.() -> Unit) {
        val info = LocalInfo.current
        val owned = shown.filter { it in options.charms && (filter == null || CharmArt.of(it).tag == filter) }
        val out = shown.filter { it !in options.charms && (filter == null || CharmArt.of(it).tag == filter) }
        LazyVerticalGrid(GridCells.Adaptive(76.dp), modifier,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottom),
            verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            header()
            full {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip("All", Palette.GoldPale, filter == null) { filter = null }
                    CharmTag.entries.forEach { t -> FilterChip(t.label, t.color, filter == t) { filter = t } }
                }
            }
            full { Row { Label("IN YOUR SATCHEL", Modifier.weight(1f)); Label("${options.charms.size} found") } }
            items(owned) { c ->
                val card = InfoCard(c.label, listOfNotNull(c.description, Charms.upgrades.entries.firstOrNull { it.value == c }?.let { "Grew from ${it.key.label}." }, c.earnedBy),
                    subject = Keyword.CHARM)
                MedallionCell(c, true, c in gear.charms, grows = false, upgraded = c.baseLevel > 1,
                    interaction = Modifier.holdForInfo({ card }, { toggle(c) }, tapLabel = c.label))
            }
            full { Row { Label("SUPPLIES", Modifier.weight(1f)); Label("COME ALONG ON THEIR OWN") } }
            full { Supplies() }
            if (out.isNotEmpty()) {
                full { Row { Label("STILL OUT THERE", Modifier.weight(1f)); Label(out.size.toString()) } }
                items(out) { c ->
                    val card = InfoCard("Unfound charm", listOf(c.effect, c.earnedBy))
                    MedallionCell(c, false, worn = false, grows = false, interaction = Modifier.holdForInfo({ card }, { info.show(card, 0f, sticky = true) }))
                }
            }
        }
    }

    @Composable
    fun Supplies() {
        val stock = visit.profile.inventory
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Items.campaignItems.forEach { item ->
                val have = stock[item]
                val known = have > 0 || item in visit.profile.history.discovered
                val count = if (item == Item.DEWDROP && options.offersTemporaryDewdrop) "1 free" else "×$have"
                val card = InfoCard(if (known) item.label else "Unfound supply", listOf(item.effect, if (have > 0) count else if (known) "Out of stock" else "Find this in battle."))
                Row(Modifier.height(36.dp).background(Palette.NightHigh, RoundedCornerShape(12.dp))
                    .border(1.dp, Palette.Mist.copy(alpha = .2f), RoundedCornerShape(12.dp))
                    .holdForInfo({ card }, null).padding(horizontal = 8.dp).alpha(if (have > 0 || count == "1 free") 1f else .4f),
                    verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(20.dp)) { drawItemIcon(item) }
                    Spacer(Modifier.width(4.dp))
                    Text(if (known) count else "?", color = Palette.GoldPale, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

private fun LazyGridScope.full(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) { content() }

internal fun rarityColor(r: Rarity) = when (r) {
    Rarity.COMMON -> Palette.Mist
    Rarity.RARE -> Color(0xFF7FC8FF)
    Rarity.EPIC -> Palette.Lilac
    Rarity.LEGENDARY -> Palette.Gold
}

@Composable
private fun KitTile(label: String, name: String, ring: Color, modifier: Modifier, onClick: (() -> Unit)?, icon: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(modifier.height(60.dp).background(Palette.NightHigh, shape).border(1.dp, Palette.Mist.copy(alpha = .2f), shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(Palette.Night, RoundedCornerShape(10.dp)).border(1.5.dp, ring, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Palette.Mist, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp)
            Text(name, color = Palette.GoldPale, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            if (onClick != null) Text("Change ›", color = Color(0xFF7FC8FF), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun SetOut(chapter: Chapter, threats: List<String>, depart: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val notes = listOfNotNull(chapter.theme?.let { "Bonus · ${it.label}" }, threats.takeIf { it.isNotEmpty() }?.let { "Watch for ${it.joinToString(", ")}" })
        if (notes.isNotEmpty()) Text(notes.joinToString("  ·  "), color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 2)
        val boss = chapter.battles.lastOrNull()?.name
        Box(Modifier.fillMaxWidth().height(52.dp).background(Palette.Gold, RoundedCornerShape(16.dp)).clickable(onClick = depart),
            contentAlignment = Alignment.Center) {
            Text(if (boss != null) "Set out · $boss" else "Set out", color = Palette.Ink, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

/** Staff skins, from the tent's Staff tile. Locked ones show as a silhouette and how to earn them. */
@Composable
private fun Wardrobe(history: ExpeditionHistory, worn: StaffSkin, choose: (StaffSkin) -> Unit, close: () -> Unit) {
    var looking by remember { mutableStateOf(worn) }
    Box(Modifier.fillMaxSize().background(Palette.Night.copy(alpha = .7f)).clickable(onClick = close)) {
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp).fillMaxWidth().fillMaxHeight(.82f)
            .background(Palette.NightHigh, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .clickable(enabled = false) {}
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val open = looking.unlocked(history)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(84.dp, 96.dp).background(Palette.Night, RoundedCornerShape(16.dp)).border(2.dp, rarityColor(looking.rarity), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center) { WrenFigure(Modifier.size(66.dp, 88.dp), skin = looking) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    RarityPill(looking.rarity)
                    Text(looking.label, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(if (open) looking.look else looking.earnedBy, color = Palette.Mist, fontSize = 13.sp)
                }
            }
            Box(Modifier.fillMaxWidth().height(44.dp)
                .background(if (open && looking != worn) Palette.Gold else Palette.Dusk, RoundedCornerShape(14.dp))
                .clickable(enabled = open && looking != worn) { choose(looking) }, contentAlignment = Alignment.Center) {
                Text(when { !open -> "Locked"; looking == worn -> "Carrying"; else -> "Carry this staff" },
                    color = if (open && looking != worn) Palette.Ink else Palette.Mist, fontWeight = FontWeight.ExtraBold)
            }
            Row { Label("STAFFS", Modifier.weight(1f)); Label("${StaffSkin.owned(history).size} of ${StaffSkin.entries.size} · LOOKS ONLY") }
            LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StaffSkin.entries) { skin ->
                    val have = skin.unlocked(history)
                    val ring = rarityColor(skin.rarity)
                    Column(Modifier.background(Palette.Night, RoundedCornerShape(14.dp))
                        .border(if (skin == looking) 2.dp else 1.dp, if (skin == looking) ring else ring.copy(alpha = .35f), RoundedCornerShape(14.dp))
                        .clickable { looking = skin }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(54.dp, 64.dp)) {
                            WrenFigure(Modifier.fillMaxSize().alpha(if (have) 1f else .2f), clip = "composed", skin = skin)
                            if (skin == worn) Box(Modifier.align(Alignment.TopEnd).size(18.dp).background(Palette.Gold, CircleShape), contentAlignment = Alignment.Center) {
                                Text("✓", color = Palette.Ink, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Text(if (have) skin.label else skin.earnedBy, color = if (have) Palette.GoldPale else Palette.Mist, fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
                        Text("◆".repeat(skin.rarity.gems), color = ring, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun RarityPill(r: Rarity) {
    Text(r.label.uppercase(), color = Palette.Ink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp,
        modifier = Modifier.background(rarityColor(r), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 2.dp))
}
