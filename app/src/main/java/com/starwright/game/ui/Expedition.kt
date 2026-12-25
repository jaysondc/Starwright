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
import com.starwright.game.ui.codex.drawMedallion
import com.starwright.game.ui.theme.Palette

@Composable
internal fun ExpeditionDialogs(vm: GameViewModel) {
    val pending by vm.tent.collectAsStateWithLifecycle()
    val replacement by vm.confirmArea.collectAsStateWithLifecycle()
    val fork by vm.atFork.collectAsStateWithLifecycle()
    if (replacement != null) ChartDialog(
        "Abandon this expedition?", { vm.confirmArea.value = null }, hue = Palette.Rose,
        emblem = { com.starwright.game.ui.art.wren.WrenFigure(Modifier.fillMaxSize().padding(2.dp), clip = "strained", headOnly = true) },
        actions = { ChartActions("Keep this run", { vm.confirmArea.value = null }, "Start over", vm::confirmReplacement) },
    ) {
        ChartText("Setting out again ends the paused expedition. You’ll restart at fight one, and spent items stay spent.")
        ChartText("Canceling preparation keeps your current run.", color = Palette.Mist)
    }
    val status by vm.expeditionStatus.collectAsStateWithLifecycle()
    if (fork) ChartDialog(
        "Choose your path", vm::pauseBattle, eyebrow = "The road splits", hue = Palette.Teal,
        emblem = { com.starwright.game.ui.art.wren.WrenFigure(Modifier.fillMaxSize().padding(2.dp), headOnly = true) },
        actions = { ChartButton("Pause and decide later", false, Modifier.fillMaxWidth(), vm::pauseBattle) },
    ) {
        val history by vm.history.collectAsStateWithLifecycle()
        val news = remember { com.starwright.game.ui.battle.Tips.FORK !in history.heard && !com.starwright.game.ui.battle.Tips.veteran(history) }
        if (news) {
            androidx.compose.runtime.LaunchedEffect(Unit) { vm.tipped(com.starwright.game.ui.battle.Tips.FORK) }
            ChartWell { ChartEyebrow("Your first fork"); ChartText("Every road has one elite: a harder fight you can skip. Your health is full again before each fight, so it only risks your revival stars.") }
        }
        ChartChoice(
            "Face the elite", "${status?.detour.orEmpty()} Win for extra XP, a guaranteed supply and a Halo if there’s room. Once chosen, it must be beaten before the guardian.",
            Palette.Rose, { drawFourPoint(it) },
        ) { vm.choosePath(true) }
        ChartChoice(
            "Go to the guardian", if (status?.eligible == true) "Straight on. This gives up mastery for this run." else "Straight on. ${status?.mastery.orEmpty()}.",
            Palette.Teal, { drawOnward(it) },
        ) { vm.choosePath(false) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            RevivalStars(status?.stars ?: 0)
            ChartText("Revival stars left: ${status?.stars ?: 0}", color = Palette.Mist)
        }
    }
    val treasure by vm.found.collectAsStateWithLifecycle()
    val stage by vm.stage.collectAsStateWithLifecycle()
    val entering = stage.scene?.let { it.kind == SceneKind.INTRO && it.index < 0 } == true
    treasure?.takeUnless { entering }?.let { charm ->
        val stow = { vm.found.value = null }
        ChartDialog(
            charm.label, stow, eyebrow = "Treasure found", hue = Palette.Gold, starlit = true,
            emblem = { Canvas(Modifier.fillMaxSize().padding(8.dp)) { drawMedallion(charm, true) } },
            actions = { ChartButton("Stow it away", true, Modifier.fillMaxWidth(), stow) },
        ) {
            ChartWell { ChartEyebrow("What it does"); ChartText(charm.description) }
            ChartText("Ready to wear when you next prepare at the tent.", Modifier.fillMaxWidth(), Palette.Mist, androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
    val visit = pending ?: return
    val chapter = requireNotNull(Campaign.chapter(visit.area))
    val staff by vm.staff.collectAsStateWithLifecycle()
    // The hazards to be ready for, by type: no foe is named, so they show before any is met.
    val threats = remember(visit.area) { chapterThreats(chapter) }
    TentScreen(visit, staff, threats, select = { vm.tent.value = visit.select(it) }, chooseStaff = vm::chooseStaff,
        close = { vm.tent.value = null }, depart = vm::depart,
        guide = remember { visit.profile.history.heard.let { com.starwright.game.logic.Tutorial.KEY in it && com.starwright.game.ui.battle.Tips.TENT !in it } },
        guided = { vm.tipped(com.starwright.game.ui.battle.Tips.TENT) })
}


/** A four-point star, for the harder road. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPoint(color: Color) =
    drawPath(com.starwright.game.ui.art.starPath(center.x, center.y, size.minDimension * .34f, size.minDimension * .13f), color)

/** An arrow straight on. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOnward(color: Color) {
    val r = size.minDimension * .24f
    val cap = androidx.compose.ui.graphics.StrokeCap.Round
    fun at(x: Float, y: Float) = center + androidx.compose.ui.geometry.Offset(x * r, y * r)
    val w = size.minDimension * .08f
    drawLine(color, at(-1f, 0f), at(1f, 0f), w, cap)
    drawLine(color, at(.3f, -.7f), at(1f, 0f), w, cap)
    drawLine(color, at(.3f, .7f), at(1f, 0f), w, cap)
}
