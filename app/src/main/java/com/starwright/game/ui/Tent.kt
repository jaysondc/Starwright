package com.starwright.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Text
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
 * Wren's tent: a compact Charms page. The cord and the packed supplies at the top, staff below them, then the satchel,
 * the supplies and the companions. Tap something, then the slot it goes in; hold anything to read it. An upgraded charm
 * takes its base's cell and slot; mastery positions add a level, never a slot.
 */
@Composable
internal fun TentScreen(
    visit: TentVisit, staff: StaffSkin, threats: List<String>,
    select: (ExpeditionSetup) -> Unit, chooseStaff: (StaffSkin) -> Unit, close: () -> Unit, depart: () -> Unit,
) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val info = remember { InfoController() }
        var wardrobe by remember { mutableStateOf(false) }
        val tent = remember { TentState(visit, select) }.also { it.visit = visit }
        // Back puts down what's held first; the tent itself closes only when nothing is.
        BackHandler(enabled = tent.held != null) { tent.held = null }
        CompositionLocalProvider(LocalInfo provides info) {
            BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Palette.Night, Color(0xFF151B3D), Palette.Dusk)))
                .onSizeChanged { info.screenHeight = it.height.toFloat() }) {
                val wide = maxWidth > maxHeight && maxWidth >= 600.dp
                Column(Modifier.fillMaxSize()) {
                    val chapter = requireNotNull(Campaign.chapter(visit.area))
                    val diamonds = visit.profile.history.progress.mastered.size
                    CodexHeader("Wren’s tent", "Ch ${visit.area} · ${chapter.title} · ◆ $diamonds" + (if (diamonds >= 8) " ${Mastery.title(diamonds)}" else ""), close, null)
                    if (wide) Row(Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
                        Column(Modifier.width(360.dp).fillMaxHeight().padding(start = 16.dp, end = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                tent.CordPanel(diamonds)
                                tent.Belt()
                                tent.Kit(staff) { wardrobe = true }
                            }
                            // Set out stays in reach however short the screen is.
                            tent.Foot(chapter, threats, depart, targets = false)
                        }
                        tent.Satchel(Modifier.weight(1f), header = {}, bottom = 16.dp)
                    } else Box(Modifier.weight(1f)) {
                        tent.Satchel(Modifier.fillMaxSize(), bottom = 170.dp) {
                            full { tent.CordPanel(diamonds) }
                            full { tent.Belt() }
                            full { tent.Kit(staff) { wardrobe = true } }
                        }
                        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .background(Brush.verticalGradient(0f to Color.Transparent, 0.25f to Palette.Night))
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                            .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 12.dp)) {
                            // The slots come down to the foot while something is held, so the satchel can stay scrolled.
                            tent.Foot(chapter, threats, depart, targets = true)
                        }
                    }
                }
                if (wardrobe) Wardrobe(visit.profile.history, staff, chooseStaff) { wardrobe = false }
                InfoOverlay()
            }
        }
    }
}

/** What Wren has picked up in the tent: a charm or a supply, from the satchel or from one of her slots. */
private sealed interface Held {
    val from: Int?
    data class Worn(val charm: Charm, override val from: Int?) : Held
    data class Packed(val item: Item, override val from: Int?) : Held
}

private class TentState(first: TentVisit, val select: (ExpeditionSetup) -> Unit) {
    var visit by mutableStateOf(first)
    val gear get() = visit.selection
    val capacity get() = visit.capacity
    val options get() = visit.equipment
    var held by mutableStateOf<Held?>(null)
    var filter by mutableStateOf<CharmTag?>(null)

    /** One cell per charm family: the best version owned, or the base when neither is found yet. */
    val shown get() = tentCharms(options.charms)

    fun pick(c: Charm) {
        held = if ((held as? Held.Worn)?.charm == c) null else Held.Worn(c, gear.charms.indexOf(c).takeIf { it >= 0 })
    }

    fun pick(item: Item) {
        held = if ((held as? Held.Packed)?.item == item) null else Held.Packed(item, gear.belt.indexOf(item).takeIf { it >= 0 })
    }

    /** Put [thing] in slot [i]: what was there goes back to where [thing] came from, or into the satchel. */
    private fun <T : Any> place(list: List<T>, slots: Int, thing: T, from: Int?, i: Int): List<T> {
        val arr = MutableList<T?>(slots) { list.getOrNull(it) }
        if (from == i) { arr[i] = null; return arr.filterNotNull() }
        if (from != null) arr[from] = arr[i]
        arr[i] = thing
        return arr.filterNotNull()
    }

    fun tapCharmSlot(i: Int) {
        when (val h = held) {
            is Held.Worn -> { select(gear.copy(charms = place(gear.charms, capacity.charmSlots, h.charm, h.from, i))); held = null }
            is Held.Packed -> held = null
            null -> gear.charms.getOrNull(i)?.let { held = Held.Worn(it, i) }
        }
    }

    fun tapBeltSlot(i: Int) {
        when (val h = held) {
            is Held.Packed -> { select(gear.copy(belt = place(gear.belt, capacity.itemSlots, h.item, h.from, i))); held = null }
            is Held.Worn -> held = null
            null -> gear.belt.getOrNull(i)?.let { held = Held.Packed(it, i) }
        }
    }

    fun takeOff() {
        when (val h = held) {
            is Held.Worn -> select(gear.copy(charms = gear.charms - h.charm))
            is Held.Packed -> select(gear.copy(belt = gear.belt - h.item))
            null -> Unit
        }
        held = null
    }

    /** A worn charm's card says what it does at the level its slot gives it. */
    fun wornCard(c: Charm, i: Int): InfoCard {
        val up = i < capacity.enhancedSlots
        return InfoCard(c.label, tag = "Lv ${c.baseLevel + if (up) 1 else 0}", subject = Keyword.CHARM, lines = listOfNotNull(
            if (up) c.upgradedEffect else c.effect,
            if (up) "Upgraded slot: ^+1^ level this expedition." else null,
        ))
    }

    fun charmCard(c: Charm) = InfoCard(c.label, listOfNotNull(c.description, Charms.upgrades.entries.firstOrNull { it.value == c }?.let { "Grew from ${it.key.label}." }, c.earnedBy),
        subject = Keyword.CHARM, tag = "Lv ${c.baseLevel}")

    fun itemCard(item: Item): InfoCard {
        val have = visit.profile.inventory[item]
        val known = have > 0 || item in visit.profile.history.discovered
        return if (known) InfoText.item(item, have, null) else InfoCard("Unknown supply", listOf("Not found yet. Enemies sometimes drop supplies."))
    }

    @Composable
    fun CordPanel(diamonds: Int) {
        val picking = held is Held.Worn
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Cord(gear.charms, capacity.charmSlots, diamonds, capacity.enhancedSlots,
                picked = (held as? Held.Worn)?.from, inviting = picking,
                slotModifier = { i, c ->
                    Modifier.holdForInfo(
                        { if (c != null) wornCard(c, i) else InfoCard(if (i < capacity.enhancedSlots) "Upgraded slot" else "Empty slot",
                            listOf(if (i < capacity.enhancedSlots) "A charm here gains ^+1^ level." else "Tap a charm in the satchel, then this slot.")) },
                        { tapCharmSlot(i) }, tapLabel = c?.label ?: "Slot ${i + 1}",
                    )
                })
            Text(hint(), color = if (held != null) Palette.GoldPale else Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
        }
    }

    fun hint(): String = when (val h = held) {
        is Held.Worn -> if (h.from != null) "Tap another slot to move ${h.charm.label}, or the same slot to take it off." else "Tap a slot on the cord to wear ${h.charm.label}."
        is Held.Packed -> if (h.from != null) "Tap another pouch to move ${h.item.label}, or the same pouch to unpack it." else "Tap a pouch to pack ${h.item.label}."
        null -> "Tap a charm or supply, then its slot. Hold anything to read it."
    }

    /** The supplies Wren carries: three pouches under the cord. */
    @Composable
    fun Belt() {
        val picking = held is Held.Packed
        val pulse by rememberInfiniteTransition(label = "belt").animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "p")
        Column(Modifier.fillMaxWidth().background(Color(0xFF151B3D), RoundedCornerShape(18.dp)).border(1.dp, Palette.Mist.copy(alpha = .15f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row { Label("PACKED", Modifier.weight(1f)); Text("${gear.belt.size} / ${capacity.itemSlots}", color = Palette.Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(capacity.itemSlots) { i ->
                    val item = gear.belt.getOrNull(i)
                    val from = (held as? Held.Packed)?.from
                    val ring = when {
                        from == i -> Palette.Gold.copy(alpha = .6f + .4f * pulse)
                        picking -> Palette.Gold.copy(alpha = .3f + .5f * pulse)
                        item == null -> Palette.Mist.copy(alpha = .4f)
                        else -> Palette.Mist.copy(alpha = .25f)
                    }
                    Column(Modifier.width(76.dp).holdForInfo({ item?.let(::itemCard) ?: InfoCard("Empty pouch", listOf("Tap a supply, then this pouch.")) }, { tapBeltSlot(i) },
                        tapLabel = item?.label ?: "Pouch ${i + 1}"), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(60.dp).background(Palette.Night, RoundedCornerShape(18.dp)).border(if (from == i) 3.dp else 1.5.dp, ring, RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center) {
                            if (item != null) {
                                Canvas(Modifier.size(34.dp)) { drawItemIcon(item) }
                                CountTag(countOf(item), Modifier.align(Alignment.BottomEnd))
                            } else Text("+", color = Palette.Mist, fontSize = 18.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(item?.label ?: "Empty", color = if (item != null) Palette.GoldPale else Palette.Mist, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold,
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    fun countOf(item: Item): String = if (item == Item.DEWDROP && options.offersTemporaryDewdrop) "1" else "×${visit.profile.inventory[item]}"

    @Composable
    fun Kit(staff: StaffSkin, openWardrobe: () -> Unit) {
        KitTile("STAFF", staff.label, rarityColor(staff.rarity), Modifier.fillMaxWidth(), openWardrobe) {
            WrenFigure(Modifier.size(34.dp, 44.dp), skin = staff)
        }
    }

    @Composable
    fun Satchel(modifier: Modifier, bottom: androidx.compose.ui.unit.Dp, header: LazyGridScope.() -> Unit) {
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
                MedallionCell(c, true, c in gear.charms, grows = false, upgraded = c.baseLevel > 1, held = (held as? Held.Worn)?.charm == c,
                    interaction = Modifier.holdForInfo({ charmCard(c) }, { pick(c) }, tapLabel = c.label))
            }
            if (out.isNotEmpty()) {
                full { Row { Label("STILL OUT THERE", Modifier.weight(1f)); Label(out.size.toString()) } }
                // As in the Codex: an outline and where to look, nothing of what it does.
                items(out) { c ->
                    MedallionCell(c, false, worn = false, grows = false,
                        interaction = Modifier.holdForInfo({ InfoCard("Unknown charm", listOf("Only its outline shows. Find it to learn what it does.", CharmArt.of(c).hint)) }, null))
                }
            }
            full { Row { Label("SUPPLIES", Modifier.weight(1f)); Label("PACK ${capacity.itemSlots}") } }
            items(options.items) { item -> SupplyCell(item) }
            full { Row { Label("COMPANIONS", Modifier.weight(1f)); Label(if (capacity.companionSlots > 0) "ONE TRAVELS WITH YOU" else "LOCKED") } }
            if (capacity.companionSlots == 0) item {
                LockedCell("Clear Chapter 3’s guardian to travel with a friend.")
            } else {
                val friends = Charms.campaignGear.filter { it.familiar && it in options.companions }
                items(friends) { c ->
                    MedallionCell(c, true, gear.companion == c, grows = false,
                        interaction = Modifier.holdForInfo({ InfoCard(c.label, listOf(c.effect, c.earnedBy), subject = Keyword.CHARM, tag = "Companion") },
                            { select(gear.copy(companion = if (gear.companion == c) null else c)) }, tapLabel = c.label))
                }
                item {
                    Column(Modifier.fillMaxWidth().holdForInfo({ InfoCard("Travel alone", listOf("No companion this expedition.")) }, { select(gear.copy(companion = null)) }),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(60.dp).border(if (gear.companion == null) 3.dp else 1.5.dp, if (gear.companion == null) Palette.Mint else Palette.Mist.copy(alpha = .35f), CircleShape),
                            contentAlignment = Alignment.Center) { Text("–", color = Palette.Mist, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
                        Spacer(Modifier.height(4.dp))
                        Text("Alone", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                val unfound = Charms.campaignGear.count { it.familiar && it !in options.companions }
                if (unfound > 0) items(unfound) { LockedCell("A friend still out there.") }
            }
        }
    }

    /** One supply, sized like a charm cell: its icon, how many Wren has, and a check when it's packed. */
    @Composable
    fun SupplyCell(item: Item) {
        val have = visit.profile.inventory[item]
        val known = have > 0 || item in visit.profile.history.discovered
        val packed = item in gear.belt
        val isHeld = (held as? Held.Packed)?.item == item
        Column(Modifier.fillMaxWidth().holdForInfo({ itemCard(item) }, { if (known) pick(item) }, tapLabel = item.label), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(60.dp).background(Palette.Night, RoundedCornerShape(18.dp))
                    .border(if (isHeld) 3.dp else 1.5.dp, if (isHeld) Palette.Gold else Palette.Mist.copy(alpha = .25f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center) {
                    if (known) Canvas(Modifier.size(34.dp).alpha(if (have > 0 || countOf(item) == "1") 1f else .4f)) { drawItemIcon(item) }
                    else Text("?", color = Palette.Mist, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (known) CountTag(countOf(item), Modifier.align(Alignment.BottomEnd))
                if (packed) Box(Modifier.align(Alignment.TopEnd).size(22.dp).background(Palette.Night, CircleShape).padding(2.dp).background(Palette.Mint, CircleShape),
                    contentAlignment = Alignment.Center) { Text("✓", color = Palette.Ink, fontSize = 11.sp, fontWeight = FontWeight.Black) }
            }
            Spacer(Modifier.height(4.dp))
            Text(if (known) item.label else "Not found", color = if (known) Palette.GoldPale else Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                lineHeight = 14.sp, textAlign = TextAlign.Center, maxLines = 2)
        }
    }

    /** The foot of the tent: set out, or, while something is held in portrait, the slots it can go in. */
    @Composable
    fun Foot(chapter: Chapter, threats: List<String>, depart: () -> Unit, targets: Boolean) {
        val h = held
        if (targets && h != null) {
            Column(Modifier.fillMaxWidth().background(Palette.NightHigh, RoundedCornerShape(18.dp)).border(1.5.dp, Palette.Gold.copy(alpha = .5f), RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(hint(), color = Palette.GoldPale, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp, modifier = Modifier.weight(1f))
                    Text("Cancel", color = Palette.Gold, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.heightIn(min = 44.dp).clickable { held = null }.padding(horizontal = 10.dp, vertical = 12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    when (h) {
                        is Held.Worn -> repeat(capacity.charmSlots) { i ->
                            val c = gear.charms.getOrNull(i)
                            val up = i < capacity.enhancedSlots
                            Target(i == h.from, if (up) Palette.Mint else Palette.Mist, CircleShape, { tapCharmSlot(i) }, c?.label ?: "Slot ${i + 1}") {
                                if (c != null) Canvas(Modifier.fillMaxSize().padding(3.dp)) { drawMedallion(c, true) }
                                else Text(if (up) "+1" else "+", color = if (up) Palette.Mint else Palette.Mist, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        is Held.Packed -> repeat(capacity.itemSlots) { i ->
                            val item = gear.belt.getOrNull(i)
                            Target(i == h.from, Palette.Mist, RoundedCornerShape(14.dp), { tapBeltSlot(i) }, item?.label ?: "Pouch ${i + 1}") {
                                if (item != null) Canvas(Modifier.size(28.dp)) { drawItemIcon(item) } else Text("+", color = Palette.Mist, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (h.from != null) Text(if (h is Held.Worn) "Take off" else "Unpack", color = Palette.Rose, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.heightIn(min = 44.dp).clickable(onClick = ::takeOff).padding(horizontal = 8.dp, vertical = 12.dp))
                }
            }
        } else SetOut(chapter, threats, visit.profile.history.stats.seen, depart)
    }
}

@Composable
private fun Target(from: Boolean, ring: Color, shape: androidx.compose.ui.graphics.Shape, onClick: () -> Unit, label: String, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(48.dp).background(Palette.Night, shape).border(if (from) 3.dp else 1.5.dp, if (from) Palette.Gold else ring, shape)
        .clickable(onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center, content = content)
}

@Composable
private fun CountTag(text: String, modifier: Modifier) {
    Text(text, color = Palette.Ink, fontSize = 10.sp, fontWeight = FontWeight.Black, lineHeight = 12.sp,
        modifier = modifier.background(Palette.GoldPale, RoundedCornerShape(7.dp)).padding(horizontal = 5.dp))
}

@Composable
private fun LockedCell(why: String) {
    Column(Modifier.fillMaxWidth().holdForInfo({ InfoCard("Not yet", listOf(why)) }, null), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(60.dp).border(1.5.dp, Palette.Mist.copy(alpha = .3f), CircleShape), contentAlignment = Alignment.Center) {
            Text("?", color = Palette.Mist, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(4.dp))
        Text("Not found", color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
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
private fun SetOut(chapter: Chapter, threats: List<String>, seen: Set<String>, depart: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val notes = listOfNotNull(chapter.theme?.let { "Bonus · ${it.label}" }, threats.takeIf { it.isNotEmpty() }?.let { "Watch for ${it.joinToString(", ")}" })
        if (notes.isNotEmpty()) Text(notes.joinToString("  ·  "), color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 2)
        val boss = chapter.battles.lastOrNull()?.takeIf { it.id in seen }?.name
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
    BackHandler(onBack = close)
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
