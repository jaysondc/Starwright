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
    CompositionLocalProvider(LocalInfo provides info) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Palette.Night)
                .onGloballyPositioned { info.screenHeight = it.size.height.toFloat() },
        ) {
            when (val s = screen) {
                Screen.Title -> TitleScreen(vm)
                Screen.Map -> MapScreen(vm)
                is Screen.Battle -> BattleScreen(vm)
                is Screen.Codex -> CodexScreen(vm, s.tab)
                Screen.Debug -> DebugScreen(vm)
            }
            AchievementBanner(vm)
            InfoOverlay()
        }
    }
}

// ---- Title ---------------------------------------------------------------------------------

@Composable
private fun TitleScreen(vm: GameViewModel) {
    val words by vm.words.collectAsStateWithLifecycle()
    val beaten by vm.beaten.collectAsStateWithLifecycle()
    val t = rememberIdlePhase(3000)

    Box(Modifier.fillMaxSize()) {
        Starfield(Modifier.fillMaxSize(), seed = 42, count = 120)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            val heroSize = minOf(maxHeight * 0.32f, maxWidth * 0.5f, 220.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                com.starwright.game.ui.art.wren.WrenFigure(Modifier.size(heroSize * 0.9f, heroSize))
                Text("STARWRIGHT", style = MaterialTheme.typography.displaySmall, color = Palette.Gold)
                Text(
                    "The Hollow is eating the names of the stars.\nSpell them back into the sky.",
                    color = Palette.Mist,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = vm::openMap,
                    enabled = words != null,
                    modifier = Modifier.width(220.dp).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        when {
                            words == null -> "Gathering words…"
                            beaten.isNotEmpty() -> "Continue"
                            else -> "Begin"
                        },
                        fontSize = 17.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { vm.openCodex() }, enabled = words != null) { Text("Codex", color = Palette.Teal) }
                    if (BuildConfig.DEBUG) TextButton(onClick = vm::openDebug, enabled = words != null) { Text("Debug", color = Palette.Mist) }
                }
                Text(
                    "Word list: ENABLE (public domain) · word types: WordNet 3.1",
                    color = Palette.Mist.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                )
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
    val xp by vm.xp.collectAsStateWithLifecycle()
    val chapter = Campaign.chapter(mapChapter) ?: Campaign.chapter1
    // Another battle was tapped while one is paused: starting it gives the paused one up, so ask first.
    var confirmAbandon by remember { mutableStateOf<Int?>(null) }

    BackHandler { vm.openTitle() }

    com.starwright.game.ui.map.StarChart(
        beaten = beaten,
        shownChapter = chapter.number,
        xp = xp,
        paused = paused,
        onPickChapter = vm::showChapter,
        onFight = { index ->
            val p = paused
            if (p != null && p.index != index) confirmAbandon = index else vm.startBattle(index)
        },
        onResume = vm::resumeBattle,
        onCodex = { vm.openCodex() },
        onTitle = vm::openTitle,
    )

    val abandonFor = confirmAbandon
    val pausedNow = paused
    if (abandonFor != null && pausedNow != null) {
        AlertDialog(
            onDismissRequest = { confirmAbandon = null },
            title = { Text("Give up the paused battle?") },
            text = {
                Text(
                    "Your fight with ${pausedNow.state.enemy.name} is paused. Starting ${Campaign.battles[abandonFor].name} gives it up " +
                        "for good. Items you used in it stay used.",
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmAbandon = null; vm.startBattle(abandonFor) }) { Text("Give it up", color = Palette.Rose) }
            },
            dismissButton = { TextButton(onClick = { confirmAbandon = null }) { Text("Cancel") } },
        )
    }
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
                .background(Palette.NightHigh, RoundedCornerShape(18.dp))
                .border(1.5.dp, Palette.Gold, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tierColor = Palette.tier(current.tier, current.achievement.isLadder)
            Canvas(Modifier.size(30.dp)) {
                val r = size.minDimension / 2
                drawPath(starPath(center.x, center.y, r, r * 0.38f), tierColor)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Achievement unlocked", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(current.title, color = tierColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(current.achievement.describe(current.tier), color = Palette.Mist, fontSize = 12.sp)
                current.reward?.let { Text("New charm: ${it.label}", color = Palette.Teal, fontSize = 12.sp) }
            }
        }
    }
}
