package com.starwright.game.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import com.starwright.game.ui.info.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
            Text("${status?.detour.orEmpty()}\n\nThe elite gives extra XP, a guaranteed supply and a Halo if there’s room. Once chosen, it must be beaten before the guardian. " +
                "You have ${status?.stars} revival stars left.\n\n" +
                if (status?.eligible == true) "Going straight to the guardian gives up mastery this run."
                else status?.mastery.orEmpty(), modifier = Modifier.verticalScroll(rememberScrollState()))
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
    val staff by vm.staff.collectAsStateWithLifecycle()
    // Only what Wren has seen: foes not met yet keep their moves hidden.
    val threats = remember(visit.area) {
        chapter.battles.filter { it.id in visit.profile.history.stats.seen }.flatMap { it.pattern + it.phases.flatMap { p -> p.pattern } }
            .filter { BattleEngine.hazardTiles(it) > 0 || it is EnemyMove.Daze || it is EnemyMove.Mute ||
                it is EnemyMove.Scorch || it is EnemyMove.Barbs || it is EnemyMove.Snuff || it is EnemyMove.Pilfer }
            .map { it.intent().substringBefore(' ') }.distinct()
    }
    TentScreen(visit, staff, threats, select = { vm.tent.value = visit.select(it) }, chooseStaff = vm::chooseStaff,
        close = { vm.tent.value = null }, depart = vm::depart)
}

