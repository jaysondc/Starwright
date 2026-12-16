package com.starwright.game.ui

import androidx.compose.foundation.*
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
    val pending by vm.preparing.collectAsStateWithLifecycle()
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
    val index = pending ?: return
    val foe = Campaign.battles[index]
    val chapter = Campaign.chapterOf(foe)
    val gear by vm.loadout.collectAsStateWithLifecycle()
    val belt by vm.packed.collectAsStateWithLifecycle()
    val stock by vm.inventory.collectAsStateWithLifecycle()
    val threats = remember(index) {
        chapter?.battles.orEmpty().flatMap { it.pattern + it.phases.flatMap { p -> p.pattern } }
            .filter { BattleEngine.hazardTiles(it) > 0 || it is EnemyMove.Daze || it is EnemyMove.Mute ||
                it is EnemyMove.Scorch || it is EnemyMove.Barbs || it is EnemyMove.Snuff || it is EnemyMove.Pilfer }
            .map { it.intent().substringBefore(' ') }.distinct()
    }
    AlertDialog(
        onDismissRequest = { vm.preparing.value = null },
        containerColor = Palette.NightHigh, titleContentColor = Palette.Gold, textContentColor = Palette.Mist,
        title = { Text(chapter?.title ?: foe.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${foe.role.label} · ${foe.name}", color = Palette.GoldPale)
                Text(foe.blurb)
                if (threats.isNotEmpty()) Text("Prepare for ${threats.joinToString(", ")} in this chapter.", color = Palette.Rose)
                Text("Items   ${belt.size}/3", color = Palette.Gold)
                Item.entries.forEach { item ->
                    Choice("${item.label}  ×${stock[item]}", item.effect, item in belt, belt.size < 3) { vm.pack(item) }
                }
                Text("Charms   ${gear.equipped.size}/3", color = Palette.Gold)
                if (gear.owned.isEmpty()) Text("Your first charm awaits on the shore.")
                gear.owned.forEach { charm ->
                    Choice(charm.label, charm.effect, gear.has(charm), gear.equipped.size < 3) { vm.toggleCharm(charm) }
                }
            }
        },
        dismissButton = { TextButton({ vm.preparing.value = null }) { Text("Back", color = Palette.Mist) } },
        confirmButton = { Button({ vm.depart(index) }) { Text("Set out") } },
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
