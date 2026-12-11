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
                Canvas(Modifier.size(heroSize * 0.9f, heroSize)) { drawHero(t) }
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
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    val loadout by vm.loadout.collectAsStateWithLifecycle()
    val paused by vm.paused.collectAsStateWithLifecycle()
    val xp by vm.xp.collectAsStateWithLifecycle()
    val chapter = Campaign.chapter(mapChapter) ?: Campaign.chapter1
    var confirmReset by remember { mutableStateOf(false) }
    // Another battle was tapped while one is paused: starting it gives the paused one up, so ask first.
    var confirmAbandon by remember { mutableStateOf<Int?>(null) }

    BackHandler { vm.openTitle() }

    Box(Modifier.fillMaxSize()) {
        Starfield(Modifier.fillMaxSize(), seed = 3, count = 90)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 280.dp),
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("‹ Title", color = Palette.Mist, modifier = Modifier.clickable { vm.openTitle() }.padding(vertical = 6.dp))
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { vm.openCodex() }) { Text("Codex", color = Palette.Teal, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                        TextButton(onClick = { confirmReset = true }) { Text("Reset progress", color = Palette.Mist, fontSize = 12.sp) }
                    }
                    if (Campaign.chapters.size > 1) {
                        ChapterTabs(chapter.number, beaten, vm::showChapter)
                        Spacer(Modifier.height(8.dp))
                    }
                    Text("Act ${"I".repeat(chapter.act.number)} · ${chapter.act.title} · Chapter ${chapter.number}", color = Palette.Teal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(chapter.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(chapter.subtitle, color = Palette.Mist)
                    chapter.theme?.let { theme ->
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.holdForInfo(card = { InfoText.theme(theme) }),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "✦ Bonus words",
                                color = Palette.Ink, fontSize = 12.sp, fontWeight = FontWeight.Black,
                                modifier = Modifier.background(KeyColors.Theme, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 2.dp),
                            )
                            Text(
                                "  ${theme.label}: " + theme.examples.take(3).joinToString(", ") + "…",
                                color = KeyColors.Theme, fontSize = 13.sp, maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LevelStrip(xp)
                    Spacer(Modifier.height(8.dp))
                    InventoryStrip(inventory)
                    Spacer(Modifier.height(6.dp))
                    CharmStrip(loadout) { vm.openCodex(CodexTab.CHARMS) }
                    Spacer(Modifier.height(6.dp))
                    val required = Campaign.required(chapter)
                    val relit = required.count { it.id in beaten }
                    Text(
                        when {
                            relit < required.size -> "Stars relit: $relit / ${required.size}"
                            chapter == Campaign.chapters.last() -> "Every star here is lit again. More of the sky is coming soon."
                            else -> "Every star here is lit again."
                        },
                        color = Palette.GoldPale,
                        fontSize = 14.sp,
                    )
                    paused?.let { p ->
                        Spacer(Modifier.height(10.dp))
                        PausedCard(p, onResume = vm::resumeBattle)
                    }
                }
            }
            itemsIndexed(chapter.battles) { place, enemy ->
                val index = Campaign.indexOf(enemy)
                BattleCard(
                    index = place,
                    enemy = enemy,
                    cleared = enemy.id in beaten,
                    open = Campaign.isOpen(index, beaten),
                    paused = paused?.index == index,
                    onClick = {
                        val p = paused
                        if (p != null && p.index != index) confirmAbandon = index else vm.startBattle(index)
                    },
                )
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress?") },
            text = {
                Text(
                    "Every battle will be locked again except the first, Wren goes back to level 1, and her items go back to one of each." +
                        if (paused != null) " The paused battle is given up." else "",
                )
            },
            confirmButton = { TextButton(onClick = { vm.resetProgress(); confirmReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }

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

/** The battle left with the map button, ready to pick up exactly where it stood. */
@Composable
private fun PausedCard(p: PausedBattle, onResume: () -> Unit) {
    val t = rememberIdlePhase(2600)
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(Palette.NightHigh.copy(alpha = 0.92f), shape)
            .border(1.5.dp, Palette.Gold, shape)
            .clickable(onClick = onResume)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(52.dp)) { drawEnemy(p.state.enemy.look, t, p.state.enemy.role == com.starwright.game.logic.Role.ELITE, p.state.stage) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            // Where it is: the chapter, and its place within the chapter.
            val chapter = Campaign.chapterOf(p.state.enemy)
            val place = chapter?.battles?.indexOfFirst { it.id == p.state.enemy.id }?.plus(1) ?: (p.index + 1)
            Text("PAUSED" + (chapter?.let { " · CHAPTER ${it.number}" } ?: ""), maxLines = 1, color = Palette.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text("$place. ${p.state.enemy.name} · Turn ${p.state.turn}", color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(
                buildAnnotatedString {
                    append("Wren ")
                    withStyle(SpanStyle(color = Palette.Teal, fontWeight = FontWeight.Bold)) { append("${p.state.heroHp}/${p.state.heroMaxHp}") }
                    append("  ·  Foe ")
                    withStyle(SpanStyle(color = Palette.Rose, fontWeight = FontWeight.Bold)) { append("${p.state.enemyHp}/${p.state.enemy.maxHp}") }
                },
                color = Palette.Mist, fontSize = 12.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        Button(onClick = onResume, shape = RoundedCornerShape(14.dp)) { Text("Resume") }
    }
}

/** One dot per chapter: relit ones carry a star, locked ones are dim. Tap an open one to show it. */
@Composable
private fun ChapterTabs(current: Int, beaten: Set<String>, onPick: (Int) -> Unit) {
    // One act's chapters at a time; with more than one act, pills above switch between them.
    val act = Campaign.chapter(current)?.act ?: Campaign.chapters.first().act
    val acts = Campaign.chapters.map { it.act }.distinct()
    if (acts.size > 1) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
            acts.forEach { a ->
                val open = Campaign.chapters.filter { it.act == a && Campaign.isChapterOpen(it, beaten) }
                val selected = a == act
                Text(
                    "Act ${"I".repeat(a.number)} · ${a.title}",
                    color = if (selected) Palette.Ink else if (open.isNotEmpty()) Palette.Teal else Palette.Mist,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .alpha(if (open.isNotEmpty()) 1f else 0.45f)
                        .background(if (selected) Palette.Teal else Palette.NightHigh.copy(alpha = 0.9f), RoundedCornerShape(50))
                        .border(1.dp, Palette.Teal.copy(alpha = if (selected) 0f else 0.5f), RoundedCornerShape(50))
                        .clickable(enabled = open.isNotEmpty() && !selected) { onPick(open.last().number) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Campaign.chapters.filter { it.act == act }.forEach { c ->
            val open = Campaign.isChapterOpen(c, beaten)
            val relit = Campaign.isRelit(c, beaten)
            val selected = c.number == current
            Box(
                Modifier
                    .size(30.dp)
                    .background(if (selected) Palette.Teal else Palette.NightHigh.copy(alpha = 0.9f), RoundedCornerShape(50))
                    .border(1.5.dp, if (relit) Palette.Gold else if (open) Palette.Teal.copy(alpha = 0.6f) else Palette.Dusk, RoundedCornerShape(50))
                    .alpha(if (open) 1f else 0.45f)
                    .clickable(enabled = open) { onPick(c.number) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (relit && !selected) "✦" else c.number.toString(),
                    color = if (selected) Palette.Ink else if (relit) Palette.Gold else Color.White,
                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Wren's level, rank and progress to the next level; hold for what it gives. */
@Composable
private fun LevelStrip(xp: Int) {
    val level = Levels.levelFor(xp)
    val (into, step) = Levels.progress(xp)
    Row(
        Modifier.fillMaxWidth().holdForInfo(card = { InfoText.level(xp) }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Lv $level",
            color = Palette.Ink, fontWeight = FontWeight.Black, fontSize = 13.sp,
            modifier = Modifier.background(Palette.Gold, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 2.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Levels.rank(level), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(if (step > 0) "$into / $step XP" else "Max level", color = Palette.Mist, fontSize = 11.sp)
            }
            Box(Modifier.padding(top = 3.dp).fillMaxWidth().height(5.dp).background(Palette.Dusk, RoundedCornerShape(50))) {
                Box(
                    Modifier
                        .fillMaxWidth(if (step > 0) into / step.toFloat() else 1f)
                        .height(5.dp)
                        .background(Palette.Gold, RoundedCornerShape(50)),
                )
            }
        }
    }
}

/** Charms Wren is wearing; tap to manage them in the codex. */
@Composable
private fun CharmStrip(loadout: Loadout, onManage: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Charms", color = Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (loadout.equipped.isEmpty()) {
            Text(
                if (loadout.owned.isEmpty()) "none yet: win battles to earn them" else "none worn: tap to equip",
                color = Palette.Mist.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.clickable(onClick = onManage),
            )
        }
        loadout.equipped.forEach { charm ->
            Row(
                Modifier
                    .background(Palette.NightHigh.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .border(1.dp, Palette.Teal.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .holdForInfo(card = { InfoText.charm(charm) }, onTap = onManage)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(16.dp)) { drawCharmIcon(charm, true) }
                Text(" ${charm.label}", color = Color.White, fontSize = 12.sp)
            }
        }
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

/** Items Wren is carrying; hold one to read what it does. */
@Composable
private fun InventoryStrip(inventory: Inventory) {
    // The first three items always show; later ones once Wren has some. The row scrolls if they don't all fit.
    val shown = Item.entries.filterIndexed { i, item -> i < 3 || inventory[item] > 0 }
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (shown.size > 5) 6.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Items", color = Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        shown.forEach { item ->
            Row(
                Modifier
                    .background(Palette.NightHigh.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .border(1.dp, Palette.Dusk, RoundedCornerShape(50))
                    .holdForInfo(card = { InfoText.item(item, inventory[item], null) })
                    .padding(horizontal = if (shown.size > 5) 7.dp else 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(18.dp)) { drawItemIcon(item) }
                Text(" ×${inventory[item]}", color = Palette.GoldPale, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BattleCard(index: Int, enemy: EnemyDef, cleared: Boolean, open: Boolean, paused: Boolean, onClick: () -> Unit) {
    val t = rememberIdlePhase(2600 + index * 200)
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (open) 1f else 0.45f)
            .background(Palette.NightHigh.copy(alpha = 0.88f), shape)
            .border(BorderStroke(1.5.dp, if (enemy.boss || paused) Palette.Gold else if (enemy.role == Role.ELITE) Palette.Rose.copy(alpha = 0.8f) else if (cleared) Palette.Teal else Palette.Dusk), shape)
            .holdForInfo(
                card = { if (open) InfoText.enemy(enemy) else InfoText.locked() },
                onTap = onClick,
                tapEnabled = open,
                tapLabel = if (paused) "Resume" else "Fight",
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(84.dp)) {
            if (open) Canvas(Modifier.fillMaxSize()) { drawEnemy(enemy.look, t, enemy.role == Role.ELITE) }
            else Text("?", color = Palette.Mist, fontSize = 36.sp, modifier = Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${index + 1}. " + if (open) enemy.name else "Unknown",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(if (open) enemy.blurb else "Relight the star before it to see what waits here.", color = Palette.Mist, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (open) Text("${enemy.maxHp} HP", color = Palette.Rose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                if (enemy.boss) Text(
                    when {
                        Campaign.chapterOf(enemy)?.setPiece == true -> "Trial"
                        enemy.role == Role.FINALE -> "Finale"
                        else -> "Boss"
                    },
                    color = Palette.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                )
                if (enemy.role == Role.ELITE) Text("Elite · optional", color = Palette.Rose, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (cleared) Text("✦ Relit", color = Palette.Teal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (paused) Text("Paused", color = Palette.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
