package com.starwright.game.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
            Text("The elite gives extra XP, a loot roll and a Halo if there’s room. Once you choose it, you must beat it before the guardian. " +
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
            text = { Text("${charm.effect}\n\nAvailable when you next prepare for battle.") },
            confirmButton = { TextButton({ vm.found.value = null }) { Text("Stow away") } },
        )
    }
    val visit = pending ?: return
    val chapter = requireNotNull(Campaign.chapter(visit.area))
    val gear = visit.selection
    val capacity = visit.capacity
    val options = visit.equipment
    val stock = visit.profile.inventory
    var hint by remember(visit.area) { mutableStateOf<String?>(null) }
    fun select(next: ExpeditionSetup) { vm.tent.value = visit.select(next) }
    hint?.let { message ->
        AlertDialog(onDismissRequest = { hint = null }, title = { Text("Equipment slot") },
            text = { Text(message) }, confirmButton = { TextButton({ hint = null }) { Text("Got it") } })
    }
    val threats = remember(visit.area) {
        chapter.battles.flatMap { it.pattern + it.phases.flatMap { p -> p.pattern } }
            .filter { BattleEngine.hazardTiles(it) > 0 || it is EnemyMove.Daze || it is EnemyMove.Mute ||
                it is EnemyMove.Scorch || it is EnemyMove.Barbs || it is EnemyMove.Snuff || it is EnemyMove.Pilfer }
            .map { it.intent().substringBefore(' ') }.distinct()
    }
    AlertDialog(
        onDismissRequest = { vm.tent.value = null },
        containerColor = Palette.NightHigh, titleContentColor = Palette.Gold, textContentColor = Palette.Mist,
        title = { Text(chapter.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Gear stays locked until the expedition ends.", color = Palette.GoldPale)
                chapter.theme?.let { Text("Bonus words · ${it.label}") }
                if (threats.isNotEmpty()) Text("Watch for ${threats.joinToString(", ")}.", color = Palette.Rose)
                Text("Items   ${gear.belt.size}/${capacity.itemSlots}", color = Palette.Gold)
                Slots(gear.belt.map { it.label }, capacity.itemSlots, listOf(0, 3, 10)) { hint = it }
                if (options.offersTemporaryDewdrop) Text("Pack Dewdrop for one free dose this run.", color = Palette.Mint)
                options.items.forEach { item ->
                    val packed = item in gear.belt
                    val count = if (item == Item.DEWDROP && options.offersTemporaryDewdrop) "1 temporary" else "×${stock[item]}"
                    Choice("${item.label}  $count", item.effect, packed, gear.belt.size < capacity.itemSlots) {
                        select(gear.copy(belt = if (packed) gear.belt - item else gear.belt + item))
                    }
                }
                Text("Charms   ${gear.charms.size}/${capacity.charmSlots}", color = Palette.Gold)
                Slots(gear.charms.map { it.label }, capacity.charmSlots, listOf(0, 1, 5), capacity.enhancedSlots) { hint = it }
                if (options.charms.isEmpty()) Text("Your first charm awaits on the shore.")
                options.charms.forEach { charm ->
                    val worn = charm in gear.charms
                    Choice(charm.label, charm.effect, worn, gear.charms.size < capacity.charmSlots) {
                        select(gear.copy(charms = if (worn) gear.charms - charm else gear.charms + charm))
                    }
                }
                Text("Companion", color = Palette.Gold)
                if (capacity.companionSlots == 0) {
                    Locked("Locked · Lighthouse", "Complete the Lighthouse to recruit Wick and open this slot.") { hint = it }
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
        },
        dismissButton = { TextButton({ vm.tent.value = null }) { Text("Back", color = Palette.Mist) } },
        confirmButton = { Button({ vm.depart() }) { Text("Set out") } },
    )
}

@Composable
private fun Choice(label: String, effect: String, selected: Boolean, room: Boolean, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = selected || room, onClick = toggle).padding(vertical = 4.dp)) {
        Text(if (selected) "✦  " else "◇  ", color = if (selected) Palette.Gold else Palette.Mist)
        Column {
            Text(label, color = if (selected) Palette.Mint else Palette.Mist)
            Text(effect, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Slots(labels: List<String>, open: Int, milestones: List<Int>, enhanced: Int = 0, explain: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        milestones.forEachIndexed { i, threshold ->
            Box(Modifier.weight(1f)) {
                if (i >= open) {
                    val count = if (threshold == 1) "1 area" else "$threshold areas"
                    Locked("Locked\n★ $threshold", "Relight $count to unlock slot ${i + 1}. Replaying an area doesn’t increase the count.", explain)
                } else {
                    val bright = i < enhanced
                    val ink = if (bright) Palette.Gold else Palette.Mist
                    Text((if (bright) "✦ " else "") + (labels.getOrNull(i) ?: "Empty"),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            .border(if (bright) 2.dp else 1.dp, ink, RoundedCornerShape(9.dp)).padding(6.dp),
                        color = ink, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun Locked(label: String, explanation: String, explain: (String) -> Unit) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.Mist,
        modifier = Modifier.fillMaxWidth().background(Palette.Dusk, RoundedCornerShape(9.dp))
            .combinedClickable(onClick = { explain(explanation) }, onLongClick = { explain(explanation) })
            .heightIn(min = 52.dp).padding(6.dp))
}
