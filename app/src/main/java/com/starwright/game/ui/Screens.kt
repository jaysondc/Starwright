package com.starwright.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.Role
import com.starwright.game.logic.Inventory
import com.starwright.game.logic.Item
import com.starwright.game.logic.Levels
import com.starwright.game.ui.art.Starfield
import com.starwright.game.ui.art.drawEnemy
import com.starwright.game.ui.art.drawHero
import com.starwright.game.ui.art.rememberIdlePhase
import com.starwright.game.BuildConfig
import com.starwright.game.logic.Loadout
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.battle.BattleScreen
import com.starwright.game.ui.codex.CodexScreen
import com.starwright.game.ui.codex.drawCharmIcon
import com.starwright.game.ui.debug.DebugScreen
import com.starwright.game.ui.battle.drawItemIcon
import com.starwright.game.ui.info.InfoController
import com.starwright.game.ui.info.InfoOverlay
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.KeyColors
import com.starwright.game.ui.info.LocalInfo
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Palette

@Composable
fun StarwrightApp(vm: GameViewModel = viewModel()) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val info = remember { InfoController() }
    // In the background the battle waits, as if paused, and is saved in case the app is closed.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.setAppVisible(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.setAppVisible(false) }
    val tiles by vm.tileSettings.collectAsStateWithLifecycle()
    // With vibration off, the small ticks Compose plays itself go quiet too.
    val touch = androidx.compose.ui.platform.LocalHapticFeedback.current
    val haptics = if (tiles.vibration) touch else com.starwright.game.ui.battle.NoHaptics
    CompositionLocalProvider(LocalInfo provides info, com.starwright.game.ui.battle.LocalTileSettings provides tiles,
        androidx.compose.ui.platform.LocalHapticFeedback provides haptics) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Palette.Night)
                .onGloballyPositioned { info.screenHeight = it.size.height.toFloat() },
        ) {
            when (val s = screen) {
                Screen.Title -> com.starwright.game.ui.title.TitleScreen(vm)
                Screen.Map -> MapScreen(vm)
                is Screen.Battle -> BattleScreen(vm)
                is Screen.Codex -> CodexScreen(vm, s.tab)
                Screen.Debug -> DebugScreen(vm)
                Screen.AnimLab -> com.starwright.game.ui.debug.AnimLabScreen(vm)
            }
            AchievementBanner(vm)
            InfoOverlay()
            ExpeditionDialogs(vm)
            val debug by vm.debug.collectAsStateWithLifecycle()
            debug.cutscene?.let {
                androidx.activity.compose.BackHandler { vm.debugCutscene(null) }
                com.starwright.game.ui.cutscene.CutscenePlayer(it) { vm.debugCutscene(null) }
            }
        }
    }
}

// ---- Chapter map ---------------------------------------------------------------------------

@Composable
private fun MapScreen(vm: GameViewModel) {
    val beaten by vm.beaten.collectAsStateWithLifecycle()
    val mapChapter by vm.mapChapter.collectAsStateWithLifecycle()
    val paused by vm.paused.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val chapter = Campaign.chapter(mapChapter) ?: Campaign.chapter1
    BackHandler { vm.openTitle() }

    com.starwright.game.ui.map.StarChart(
        beaten = beaten,
        shownChapter = chapter.number,
        newlyLit = vm.newlyLit,
        onRevealed = vm::chartRevealed,
        history = history,
        paused = paused,
        onPickChapter = vm::showChapter,
        onArea = vm::prepareArea,
        onResume = vm::resumeBattle,
        onCodex = { vm.openCodex() },
        onTitle = vm::openTitle,
    )

}

/** Slides in from the top whenever an achievement unlocks. */
@Composable
private fun AchievementBanner(vm: GameViewModel) {
    val banners by vm.banners.collectAsStateWithLifecycle()
    val current = banners.firstOrNull() ?: return
    val slide = remember(current) { Animatable(0f) }
    LaunchedEffect(current) {
        slide.animateTo(1f, spring(dampingRatio = 0.6f))
        delay(2600)
        slide.animateTo(0f, tween(300))
        vm.dismissBanner()
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), contentAlignment = Alignment.TopCenter) {
        Row(
            Modifier
                .graphicsLayer { translationY = (slide.value - 1f) * 140.dp.toPx(); alpha = slide.value.coerceIn(0f, 1f) }
                .widthIn(max = 460.dp).clip(RoundedCornerShape(24.dp))
                .drawBehind { drawChartGround(Palette.Gold, Offset(36.dp.toPx(), size.height / 2), 48.dp.toPx(), 9, 0f, 0.6f) }
                .border(1.5.dp, Palette.Gold.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                .padding(start = 12.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tierColor = Palette.tier(current.tier, current.achievement.isLadder)
            BrassMedallion(tierColor, Modifier.size(48.dp), starlit = true) { StarEmblem(tierColor) }
            Spacer(Modifier.width(14.dp))
            Column {
                ChartEyebrow("Achievement unlocked")
                Text(current.title, color = tierColor, fontFamily = com.starwright.game.ui.theme.Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 21.sp)
                Text(current.achievement.describe(current.tier), color = Palette.Mist, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp)
                current.reward?.let { Text("New charm: ${it.label}", color = Palette.Teal, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            }
        }
    }
}
