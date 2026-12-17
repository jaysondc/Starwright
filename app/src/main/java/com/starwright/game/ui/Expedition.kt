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
import androidx.compose.ui.unit.dp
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
            Text("The elite gives extra XP, a loot roll and a Halo if there’s room. Your first win also earns its seal. Once you choose it, you must beat it before the guardian. " +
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
    val stock = visit.profile.inventory
    fun select(next: ExpeditionSetup) { vm.tent.value = visit.select(next) }
    val threats = remember(visit.area) {
        chapter.battles.flatMap { it.pattern + it.phases.flatMap { p -> p.pattern } }
            .filter { BattleEngine.hazardTiles(it) > 0 || it is EnemyMove.Daze || it is EnemyMove.Mute ||
                it is EnemyMove.Scorch || it is EnemyMove.Barbs || it is EnemyMove.Snuff || it is EnemyMove.Pilfer }
            .map { it.intent().substringBefore(' ') }.distinct()
    }
    EquipmentDialog(chapter.title, { vm.tent.value = null }, vm::depart) {
        Text("Gear stays locked until the expedition ends.", color = Palette.GoldPale)
        chapter.theme?.let { Text("Bonus words · ${it.label}") }
        if (threats.isNotEmpty()) Text("Watch for ${threats.joinToString(", ")}.", color = Palette.Rose)
        Text("Items   ${gear.belt.size}/${capacity.itemSlots}", color = Palette.Gold)
        Slots(gear.belt.map { InfoCard(it.label, listOf(it.effect)) }, capacity.itemSlots, listOf(0, 3, 10))
        if (options.offersTemporaryDewdrop) Text("Pack Dewdrop for one free dose this run.", color = Palette.Mint)
        options.items.forEach { item ->
            val packed = item in gear.belt
            val count = if (item == Item.DEWDROP && options.offersTemporaryDewdrop) "1 temporary" else "×${stock[item]}"
            Choice("${item.label}  $count", item.effect, packed, gear.belt.size < capacity.itemSlots) {
                select(gear.copy(belt = if (packed) gear.belt - item else gear.belt + item))
            }
        }
        Text("Charms   ${gear.charms.size}/${capacity.charmSlots}", color = Palette.Gold)
        Slots(gear.charms.map(InfoText::charm), capacity.charmSlots, listOf(0, 1, 5), capacity.enhancedSlots)
        if (options.charms.isEmpty()) Text("Your first charm awaits on the shore.")
        options.charms.forEach { charm ->
            val worn = charm in gear.charms
            Choice(charm.label, charm.description, worn, gear.charms.size < capacity.charmSlots) {
                select(gear.copy(charms = if (worn) gear.charms - charm else gear.charms + charm))
            }
        }
        Text("Companion", color = Palette.Gold)
        if (capacity.companionSlots == 0) {
            Locked("Locked · Lighthouse", "Complete the Lighthouse to recruit Wick and open this slot.")
        } else {
            Choice("Travel alone", "Leave the companion slot empty.", gear.companion == null, true) {
                select(gear.copy(companion = null))
            }
            options.companions.forEach { friend ->
                Choice(friend.label, friend.effect, gear.companion == friend, true) {
                    select(gear.copy(companion = friend.takeUnless { it == gear.companion }))
                }
            }
        }
    }
}

// Dialogs have their own window. Measure both the pointer and the overlay in that window.
@Composable
private fun EquipmentDialog(title: String, close: () -> Unit, depart: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val info = remember { InfoController() }
        CompositionLocalProvider(LocalInfo provides info) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.matchParentSize().clickable(onClick = close))
                Surface(Modifier.safeDrawingPadding().padding(20.dp).widthIn(max = 420.dp),
                    shape = RoundedCornerShape(24.dp), color = Palette.NightHigh, contentColor = Palette.Mist) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = Palette.Gold)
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
private fun Choice(label: String, effect: String, selected: Boolean, room: Boolean, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().holdForInfo({ InfoCard(label, listOf(effect)) }, toggle, selected || room, label).padding(vertical = 4.dp)) {
        Text(if (selected) "✦  " else "◇  ", color = if (selected) Palette.Gold else Palette.Mist)
        Column {
            Text(label, color = if (selected) Palette.Mint else Palette.Mist)
            Text(effect, style = MaterialTheme.typography.bodySmall)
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
                    val card = slots.getOrNull(i) ?: InfoCard("Empty slot", listOf("Choose equipment from the list below."))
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
