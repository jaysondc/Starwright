package com.starwright.game.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.starwright.game.ui.info.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import com.starwright.game.ui.art.Camp
import com.starwright.game.ui.art.CampPose
import com.starwright.game.ui.battle.drawItemIcon
import com.starwright.game.ui.codex.drawMedallion
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starwright.game.logic.*
import com.starwright.game.ui.theme.Palette

@Composable
internal fun ExpeditionDialogs(vm: GameViewModel) {
    val pending by vm.tent.collectAsStateWithLifecycle()
    val replacement by vm.confirmArea.collectAsStateWithLifecycle()
    val fork by vm.atFork.collectAsStateWithLifecycle()
    if (replacement != null) AlertDialog(
        onDismissRequest = { vm.confirmArea.value = null },
        title = { Text("Abandon this expedition?") },
        text = { Text("Setting out again ends the paused expedition. You’ll restart at fight one. Spent items stay spent. Canceling preparation keeps your current run.") },
        confirmButton = { TextButton(vm::confirmReplacement) { Text("Prepare another run") } },
        dismissButton = { TextButton({ vm.confirmArea.value = null }) { Text("Cancel") } },
    )
    val status by vm.expeditionStatus.collectAsStateWithLifecycle()
    if (fork) AlertDialog(
        onDismissRequest = vm::pauseBattle,
        title = { Text("Choose your path") },
        text = {
            Text("${status?.detour.orEmpty()}\n\nThe elite gives extra XP, a loot roll and a Halo if there’s room. Once chosen, it must be beaten before the guardian. " +
                "You have ${status?.stars} revival stars left.\n\n" +
                if (status?.eligible == true) "Going straight to the guardian gives up mastery this run."
                else status?.mastery.orEmpty())
        },
        confirmButton = { TextButton({ vm.choosePath(true) }) { Text("Face elite") } },
        dismissButton = { TextButton({ vm.choosePath(false) }) { Text("Go to guardian") } },
    )
    val treasure by vm.found.collectAsStateWithLifecycle()
    val stage by vm.stage.collectAsStateWithLifecycle()
    val entering = stage.scene?.let { it.kind == SceneKind.INTRO && it.index < 0 } == true
    treasure?.takeUnless { entering }?.let { charm ->
        AlertDialog(
            onDismissRequest = { vm.found.value = null },
            title = { Text("Treasure found · ${charm.label}") },
            text = { Text("${charm.description}\n\nAvailable when you next prepare for battle.") },
            confirmButton = { TextButton({ vm.found.value = null }) { Text("Stow away") } },
        )
    }
    val visit = pending ?: return
    val chapter = requireNotNull(Campaign.chapter(visit.area))
    val gear = visit.selection
    val capacity = visit.capacity
    val options = visit.equipment
    fun select(next: ExpeditionSetup) { vm.tent.value = visit.select(next) }
    val threats = remember(visit.area) {
        chapter.battles.flatMap { it.pattern + it.phases.flatMap { p -> p.pattern } }
            .filter { BattleEngine.hazardTiles(it) > 0 || it is EnemyMove.Daze || it is EnemyMove.Mute ||
                it is EnemyMove.Scorch || it is EnemyMove.Barbs || it is EnemyMove.Snuff || it is EnemyMove.Pilfer }
            .map { it.intent().substringBefore(' ') }.distinct()
    }
    EquipmentDialog(chapter.title, { vm.tent.value = null }, vm::depart) {
        Camp(CampPose.PACK, gear.companion, Modifier.fillMaxWidth())
        chapter.theme?.let { Text("Bonus words · ${it.label}", color = Palette.Mint) }
        if (threats.isNotEmpty()) Text("Watch for ${threats.joinToString(", ")}", color = Palette.Rose)
        Text("Gear locks at departure. Hold and slide to compare gear.", style = MaterialTheme.typography.bodySmall)
        Text("Belt   ${gear.belt.size}/${capacity.itemSlots}", color = Palette.Gold)
        Slots(gear.belt.map { InfoCard(it.label, listOf(it.effect)) }, capacity.itemSlots, listOf(0, 3, 10))
        Text("Charm cord   ${gear.charms.size}/${capacity.charmSlots}", color = Palette.Gold)
        Slots(gear.charms.map(InfoText::charm), capacity.charmSlots, listOf(0, 1, 5), capacity.enhancedSlots)
        Text("Companion  ·  ${gear.companion?.label ?: "Travel alone"}", color = Palette.Gold)
        if (capacity.companionSlots == 0) {
            Locked("Locked · Lighthouse", "Complete the Lighthouse to recruit Wick and open this slot.")
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Charm.entries.filter { it.familiar }.forEach { c ->
                    val known = c in options.companions
                    Socket(c.label, known, known, gear.companion == c, if (known) InfoText.charm(c) else InfoCard("Companion", listOf(c.effect, c.earnedBy)),
                        Modifier.size(60.dp), icon = { drawMedallion(c, known) }) {
                        select(gear.copy(companion = c.takeUnless { gear.companion == it }))
                    }
                }
                TextButton({ select(gear.copy(companion = null)) }) { Text("Travel alone", color = Palette.Mist) }
            }
        }
        Text("Wren’s chest", color = Palette.Gold, style = MaterialTheme.typography.titleMedium)
        val stocked = chestItems.count { visit.profile.inventory[it] > 0 }
        Text("In stock · $stocked/${chestItems.size} items    Owned · ${options.charms.size} charms",
            color = Palette.Mint, style = MaterialTheme.typography.bodySmall)
        Text("Tap to equip or swap. ? means undiscovered.", style = MaterialTheme.typography.bodySmall)
        if (options.offersTemporaryDewdrop) Text("One free Dewdrop this run.", color = Palette.Mint)
        Chest(visit, ::select)
    }
}

@Composable
private fun Chest(visit: TentVisit, select: (ExpeditionSetup) -> Unit) {
    val gear = visit.selection
    val stock = visit.profile.inventory
    val options = visit.equipment
    var swap by remember { mutableStateOf<Pair<String, (Int) -> Unit>?>(null) }
    var targets by remember { mutableStateOf<List<String>>(emptyList()) }
    fun <T> toggle(value: T, label: String, current: List<T>, capacity: Int, name: (T) -> String, apply: (List<T>) -> Unit) {
        when {
            value in current -> apply(current - value)
            current.size < capacity -> apply(current + value)
            else -> {
                targets = current.map(name)
                swap = label to { index -> apply(current.toMutableList().also { it[index] = value }) }
            }
        }
    }
    swap?.let { (name, replace) ->
        AlertDialog(onDismissRequest = { swap = null }, title = { Text("Equip $name") },
            text = { Column { targets.forEachIndexed { i, target ->
                TextButton({ replace(i); swap = null }) { Text("Replace $target") }
            } } }, confirmButton = { TextButton({ swap = null }) { Text("Cancel") } })
    }
    val wood = RoundedCornerShape(15.dp)
    Column(Modifier.fillMaxWidth().background(Color(0xFF492832), wood).border(2.dp, Palette.Brass, wood).padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            chestItems.forEach { item ->
                val available = item in options.items
                val known = available || item in visit.profile.history.discovered
                val count = if (item == Item.DEWDROP && options.offersTemporaryDewdrop) "1★" else "×${stock[item]}"
                val card = InfoCard(if (known) item.label else "Unfound item",
                    if (known) listOf(item.effect, if (available) count else "Out of stock") else listOf(item.effect, "Find this in battle."))
                Socket(item.label, known, available, item in gear.belt, card, Modifier.weight(1f).aspectRatio(.84f),
                    count, { drawItemIcon(item) }) {
                    toggle(item, item.label, gear.belt, visit.capacity.itemSlots, Item::label) { select(gear.copy(belt = it)) }
                }
            }
        }
        HorizontalDivider(color = Palette.Brass)
        chestRows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { c ->
                    val retired = Charms.upgrades[c] in options.charms
                    val owned = c in options.charms
                    val card = when {
                        owned -> InfoCard(c.label, listOf(c.description, c.earnedBy), subject = com.starwright.game.ui.info.Keyword.CHARM)
                        retired -> InfoCard(c.label, listOf("Upgraded to ${Charms.upgrades[c]?.label}."))
                        else -> InfoCard("Unfound charm", listOf(c.effect, c.earnedBy))
                    }
                    Socket(c.label, owned || retired, owned, c in gear.charms, card, Modifier.weight(1f).aspectRatio(1f),
                        if (retired) "↑" else "", { drawMedallion(c, owned || retired) }) {
                        toggle(c, c.label, gear.charms, visit.capacity.charmSlots, Charm::label) { select(gear.copy(charms = it)) }
                    }
                }
                repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Socket(label: String, known: Boolean, available: Boolean, equipped: Boolean, card: InfoCard,
    modifier: Modifier, count: String = "", icon: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit, choose: () -> Unit) {
    val info = LocalInfo.current
    val shape = RoundedCornerShape(9.dp)
    Box(modifier.background(if (equipped) Color(0xFF195252) else Color(0xFF261926), shape)
        .border(if (equipped) 2.dp else 1.dp, if (equipped) Palette.Mint else Color(0xFF845045), shape)
        .holdForInfo({ card }, { if (available) choose() else info.show(card, 0f, sticky = true) },
            tapLabel = if (known) label else card.title), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth(.74f).aspectRatio(1f).graphicsLayer {
            alpha = when {
                available -> 1f
                known -> .42f
                else -> .22f
            }
        }, onDraw = icon)
        if (!known) Text("?", color = Palette.Mist, fontWeight = FontWeight.Bold)
        if (known && count.isNotEmpty()) Text(count, color = Palette.GoldPale, fontSize = 11.sp,
            modifier = Modifier.align(Alignment.BottomEnd).background(Palette.Night, shape).padding(horizontal = 3.dp))
        if (equipped) Text("✓", color = Palette.Night, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopStart).background(Palette.Mint, shape).padding(horizontal = 3.dp))
    }
}

// Dialogs have their own window. Measure both the pointer and the overlay in that window.
@Composable
private fun EquipmentDialog(title: String, close: () -> Unit, depart: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val info = remember { InfoController() }
        CompositionLocalProvider(LocalInfo provides info) {
            Box(Modifier.fillMaxSize().onSizeChanged { info.screenHeight = it.height.toFloat() }, contentAlignment = Alignment.Center) {
                Box(Modifier.matchParentSize().clickable(onClick = close))
                Surface(Modifier.safeDrawingPadding().padding(8.dp).widthIn(max = 540.dp),
                    shape = RoundedCornerShape(24.dp), color = Palette.NightHigh, contentColor = Palette.Mist) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Wren’s tent  ·  $title", style = MaterialTheme.typography.titleLarge, color = Palette.Gold)
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(close) { Text("Back", color = Palette.Mist) }
                            Button(depart) { Text("Set out") }
                        }
                    }
                }
                InfoOverlay()
            }
        }
    }
}

@Composable
private fun Slots(slots: List<InfoCard>, open: Int, milestones: List<Int>, enhanced: Int = 0) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        milestones.forEachIndexed { i, threshold ->
            Box(Modifier.weight(1f)) {
                if (i >= open) {
                    val count = if (threshold == 1) "1 area" else "$threshold areas"
                    Locked("Locked\n★ $threshold", "Relight $count to unlock slot ${i + 1}. Replaying an area doesn’t increase the count.")
                } else {
                    val bright = i < enhanced
                    val ink = if (bright) Palette.Gold else Palette.Mist
                    val card = slots.getOrNull(i) ?: InfoCard("Empty slot", listOf("Choose equipment from the chest."))
                    Text((if (bright) "✦ " else "") + (slots.getOrNull(i)?.title ?: "Empty"),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            .holdForInfo({ card })
                            .border(if (bright) 2.dp else 1.dp, ink, RoundedCornerShape(9.dp)).padding(6.dp),
                        color = ink, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun Locked(label: String, explanation: String) {
    val info = LocalInfo.current
    val card = InfoCard("Equipment slot", listOf(explanation))
    Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.Mist,
        modifier = Modifier.fillMaxWidth().background(Palette.Dusk, RoundedCornerShape(9.dp))
            .holdForInfo({ card }, { info.show(card, 0f, sticky = true) })
            .heightIn(min = 52.dp).padding(6.dp))
}
