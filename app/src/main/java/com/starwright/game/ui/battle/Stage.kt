package com.starwright.game.ui.battle

import com.starwright.game.logic.signature
import com.starwright.game.logic.fixedDamage
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.BuildConfig
import com.starwright.game.logic.BattleEngine
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.HitKind
import com.starwright.game.logic.Phase
import com.starwright.game.logic.Role
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Tool
import com.starwright.game.logic.Tutorial
import com.starwright.game.logic.WordPreview
import com.starwright.game.logic.intent
import com.starwright.game.ui.SceneKind
import com.starwright.game.ui.Stage
import com.starwright.game.ui.art.AnimClock
import com.starwright.game.ui.art.svg.CreatureAction
import com.starwright.game.ui.art.svg.rigName
import com.starwright.game.ui.battle.fx.EnemyTiming
import com.starwright.game.ui.art.drawCreature
import com.starwright.game.ui.art.drawFear
import com.starwright.game.ui.art.drawWounds
import com.starwright.game.ui.art.rememberCreature
import com.starwright.game.ui.art.rememberFrameClock
import com.starwright.game.ui.art.rememberIdlePhase
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.starwright.game.ui.art.svg.SvgArt
import com.starwright.game.ui.art.svg.SvgDoc
import com.starwright.game.ui.art.svg.StripArt
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.WrenLive
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.battle.fx.drawStarBeats
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.LocalInfo
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where a battle sits in its chapter: "Chapter 1 · fight 4 of 6". */
internal fun placeLine(state: BattleState): String {
    val chapter = Campaign.chapterOf(state.enemy) ?: return "Practice"
    val place = Campaign.required(chapter).indexOfFirst { it.id == state.enemy.id } + 1
    val what = when {
        state.enemy.role == Role.ELITE -> "elite"
        chapter.setPiece && state.enemy.boss -> "trial"
        state.enemy.role == Role.MID_BOSS || state.enemy.role == Role.VETERAN -> state.enemy.role.label
        else -> "fight $place of ${chapter.battles.count { it.role != Role.ELITE }}"
    }
    return "Chapter ${chapter.number} · $what"
}

/** The battle's top bar: back to the chart (or the debug screen a test battle came from), where you are, and help. */
@Composable
internal fun BattleHeader(state: BattleState, onBack: () -> Unit, onDebug: (() -> Unit)?, backLabel: String = "Map") {
    val info = LocalInfo.current
    Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        // A big pill, easy to hit: the whole 48dp-tall shape is the button.
        Row(
            Modifier.widthIn(min = 96.dp).height(48.dp)
                .background(Palette.NightHigh, RoundedCornerShape(24.dp))
                .border(1.5.dp, Palette.Gold.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .clickable(onClick = onBack)
                .padding(start = 12.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Canvas(Modifier.size(16.dp)) {
                val w = 2.4.dp.toPx()
                drawLine(Palette.Gold, Offset(size.width * 0.68f, size.height * 0.14f), Offset(size.width * 0.28f, size.height * 0.5f), strokeWidth = w, cap = StrokeCap.Round)
                drawLine(Palette.Gold, Offset(size.width * 0.28f, size.height * 0.5f), Offset(size.width * 0.68f, size.height * 0.86f), strokeWidth = w, cap = StrokeCap.Round)
            }
            Spacer(Modifier.width(6.dp))
            Text(backLabel, color = Palette.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
        Column(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Campaign.chapterOf(state.enemy)?.title ?: state.enemy.name, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Palette.GoldPale, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(placeLine(state) + " · turn ${state.turn}", fontSize = 11.sp, color = Palette.Mist, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Row(Modifier.widthIn(min = 96.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (BuildConfig.DEBUG && onDebug != null) Box(
                Modifier.padding(end = 6.dp).size(44.dp).background(Palette.Dusk, CircleShape).clickable(onClick = onDebug),
                contentAlignment = Alignment.Center,
            ) { Text("🐞", fontSize = 17.sp) }
            Box(
                Modifier.size(48.dp).background(Palette.NightHigh, CircleShape).border(1.dp, Palette.Mist.copy(alpha = 0.4f), CircleShape)
                    .clickable { info.show(InfoText.help(), anchorY = 0f, sticky = true) },
                contentAlignment = Alignment.Center,
            ) { Text("?", color = Palette.GoldPale, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
        }
    }
}

/** Wren's animation director, kept for the life of the battle screen. */
@Composable
internal fun rememberWren(): WrenLive = remember { WrenLive() }

/**
 * Feeds battle events to Wren's rig: her health band, the word she's gathering, casts, hits, the ward, ailments and
 * the story beats around the fight.
 */
@Composable
internal fun DriveWren(live: WrenLive, state: BattleState, stage: Stage, aim: WordPreview?) {
    LaunchedEffect(state.heroHp, state.heroMaxHp) { live.setHp(state.heroHp / state.heroMaxHp.toFloat(), AnimClock.now()) }
    LaunchedEffect(aim?.tier, aim?.valid, stage.strike) { if (stage.strike == null) live.aim(aim?.takeIf { it.valid }?.tier ?: -1, AnimClock.now()) }
    LaunchedEffect(stage.strike?.id) {
        val s = stage.strike ?: return@LaunchedEffect
        val now = AnimClock.now()
        val form = com.starwright.game.ui.battle.fx.StrikeTiming.form(s)
        // Star letters show their element as they fly.
        val stars = IntArray(s.letters.size) { s.letters[it].star?.ordinal ?: -1 }
        // A Qu is a single plate. Index the glyphs and celestial effects by the same selection.
        live.cast(s.tier, s.letters.joinToString("") { it.letter.toString() }, now, form, stars)
        var after = now + live.lengthOf(com.starwright.game.ui.art.wren.castId(s.tier, form)) - 500
        // Under Barbs each cast pricks her hand once, as the word leaves.
        if (s.thornDamage > 0) { live.play("prick", after); after += live.lengthOf("prick") - 150 }
        if (s.wardGained > 0) live.play("moonshawl", after, "Ward ${s.wardGained}")
        else if (s.healed > 0) live.play("dewfall", after, "+${s.healed}")
    }
    LaunchedEffect(state.heroHit?.id) {
        val h = state.heroHit ?: return@LaunchedEffect
        val now = AnimClock.now()
        if (h.kind == HitKind.DAMAGE && stage.strike == null && !state.isOver) live.hit(h.amount * 100 >= state.heroMaxHp * 15, now)
    }
    LaunchedEffect(state.ward > 0) { live.ward(state.ward > 0, AnimClock.now()) }
    // A won fight leaves her pleased, not panting, however low she got.
    val won = state.phase == Phase.VICTORY || stage.scene?.kind == SceneKind.VICTORY
    LaunchedEffect(won) { live.content(won, AnimClock.now()) }
    LaunchedEffect(state.venomTurns > 0, state.woundTurns > 0, state.hexTurns > 0, state.stasis > 0, state.turnsLost > 0, state.petrified) {
        val now = AnimClock.now()
        live.setAilment("venom", state.venomTurns > 0, now)
        live.setAilment("wound", state.woundTurns > 0, now)
        live.setAilment("hexed", state.hexTurns > 0, now)
        live.setAilment("stasis", state.stasis > 0, now)
        live.setAilment("stunned", state.turnsLost > 0 && !state.petrified, now)
        live.setAilment("petrified", state.petrified, now)
    }
    LaunchedEffect(state.scorch > 0, state.dazed, state.muted > 0, state.barbTurns > 0) {
        val now = AnimClock.now()
        live.setAilment("scorched", state.scorch > 0, now)
        live.setAilment("dazed", state.dazed, now)
        live.setAilment("muted", state.muted > 0, now)
        live.setAilment("barbs", state.barbTurns > 0, now)
    }
    val scene = stage.scene
    LaunchedEffect(scene?.kind, scene != null && scene.index < 0) {
        if (scene?.walk != true || scene.index >= 0) live.stopWalk()
        val now = AnimClock.now()
        when {
            // Walking on from the last fight: she keeps walking in place while the strip pans past.
            scene?.kind == SceneKind.INTRO && scene.index < 0 && scene.walk -> live.play("walkOn", now)
            scene?.kind == SceneKind.INTRO && scene.index < 0 -> live.play("intro", now)
            scene?.kind == SceneKind.VICTORY && scene.index < 0 -> live.play("victory", now + 300)
            scene?.kind == SceneKind.DEFEAT && scene.index < 0 && !state.escaped -> live.play("defeat", now)
            scene?.kind == SceneKind.FLEE && scene.index < 0 -> live.play("flee", now)
        }
    }
}

/** How far past the foe's box its drawing layer reaches on every side, in lengths of the box: room for Galaxy's stretch. */
private const val FOE_SPILL = 1.3f

/** How long the camera takes to pan from one fight's stop to the next (matches the view model's walk beat). */
internal const val WALK_PAN_MS = 3100

/**
 * The painted stage: the chapter's strip behind (or a plain sky where there's none yet), Wren on the left drawn by her
 * rig, the enemy on the right, both health bars across the top, and the enemy's next move under its bar.
 */
@Composable
internal fun BattleStage(
    state: BattleState,
    stage: Stage,
    anchors: FxAnchors,
    strikeMs: Float,
    enemyMs: Float,
    aim: WordPreview?,
    live: WrenLive,
    cleared: Int,
    eliteLit: Boolean = false,
    walkFrom: Int?,
    status: com.starwright.game.ui.ExpeditionStatus? = null,
    trailLoot: List<com.starwright.game.logic.Item> = emptyList(),
    onSkip: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    // The practice fight stands where the first road starts.
    val chapter = remember(state.enemy.id) { Campaign.chapterOf(state.enemy) ?: Campaign.chapter1.takeIf { state.enemy.id == Tutorial.FOE } }
    val place = remember(state.enemy.id) { chapter?.battles?.indexOfFirst { it.id == state.enemy.id }?.coerceAtLeast(0) ?: 0 }
    val info = remember(chapter) { chapter?.let { StripArt.info(ctx, it.number) } }
    val art = androidx.compose.runtime.key(chapter) {
        produceState<Pair<SvgDoc, SvgDoc>?>(null) {
            if (info != null) value = withContext(Dispatchers.IO) {
                SvgArt.load(ctx, "strips/ch${info.chapter}.svg") to SvgArt.load(ctx, "murk/ch${info.chapter}.svg")
            }
        }
    }.value
    val strip = art?.first
    val smoke = remember(state.enemy.id) { Animatable(info?.stop(walkFrom ?: place) ?: 0f) }
    LaunchedEffect(state.enemy.id, state.phase, walkFrom) {
        if (info != null) {
            val next = if (state.phase == Phase.VICTORY) place + 1 else place
            smoke.animateTo(info.stop(next), tween(1600, easing = FastOutSlowInEasing))
        }
    }
    val creature = rememberCreature(state.enemy)
    val action = stage.enemyAct?.let {
        // Match the handoff's release to the battle clock, including accelerated turns.
        val timing = EnemyTiming.of(it.move)
        val progress = if (enemyMs <= timing.impactMs) 0.45f * enemyMs / timing.impactMs
            else 0.45f + 0.55f * (enemyMs - timing.impactMs) / (timing.totalMs - timing.impactMs)
        CreatureAction(it.move.rigName { g -> creature == null || g in creature.gestures }, progress.coerceIn(0f, 1f))
    }
    val clock = rememberFrameClock()
    val idle = rememberIdlePhase()
    val gfx = remember { Gfx() }
    // What Wren's cast does to the stage (shake, dim, the foe reeling), as her rig drew it last frame.
    val sfx = remember { com.starwright.game.ui.art.wren.StageFx() }
    // The strip's lights follow the chapter's progress, and a win lights the next one up.
    val hidden = remember(state.enemy.id) { Animatable(if (eliteLit) 1f else 0f) }
    LaunchedEffect(eliteLit) { hidden.animateTo(if (eliteLit) 1f else 0f, tween(1000)) }
    val lights = remember(state.enemy.id) { Animatable(cleared.toFloat()) }
    LaunchedEffect(cleared) { lights.animateTo(cleared.toFloat(), tween(if (cleared >= (info?.stops?.size ?: 99)) 2600 else 1400, easing = FastOutSlowInEasing)) }
    // Walking on from the last fight: the camera pans from its stop to this one, and the next foe comes into view with
    // the scenery, standing at its own stop.
    val walk = remember(state.enemy.id) { Animatable(if (walkFrom != null) 0f else 1f) }
    LaunchedEffect(state.enemy.id, walkFrom) { if (walkFrom == null) walk.snapTo(1f) else walk.animateTo(1f, tween(WALK_PAN_MS, easing = FastOutSlowInEasing)) }

    BoxWithConstraints(modifier.background(Palette.Night).clipToBounds()) {
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val enemyX = w * 0.72f
        val heroX = w * 0.26f
        val rigScale = minOf(h * 0.0037f, w * 0.0031f)
        // The strip is drawn a little past the stage's top and bottom so the shake never shows its edges.
        val pad = 16 * com.starwright.game.ui.art.wren.PX * 0.75f * rigScale
        fun camAt(i: com.starwright.game.ui.art.svg.StripInfo, x: Float) = StripArt.camera(i, w, h + 2 * pad, x).let { StripArt.Camera(it.scale, it.tx, it.ty - pad) }
        val cam0 = info?.let { camAt(it, 0f) }
        val ground = cam0?.let { it.toScreenY(info.groundY) } ?: h * 0.83f
        val distance = enemyX - heroX
        val walking = walk.value < 1f
        val base = rememberPoses(state, stage, strikeMs, enemyMs, distance, walking = walkFrom != null)
        // How far right of its spot the foe still is while the camera pans: it stands at its stop on the strip.
        val camTarget = info?.let { i -> cam0?.let { c -> i.focus(place, w / c.scale) } }
        val camFrom = info?.let { i -> cam0?.let { c -> walkFrom?.let { f -> i.focus(f, w / c.scale) } } }
        val walkDx = when {
            !walking -> 0f
            info != null && camTarget != null && camFrom != null ->
                maxOf((1f - walk.value) * w * .55f,
                    camAt(info, camFrom + (camTarget - camFrom) * walk.value).tx - camAt(info, camTarget).tx)
            // No painted strip yet: the foe simply comes in from the right as Wren walks.
            else -> (1f - walk.value) * w * 0.6f
        }
        val tell = rememberAimTell(aim)
        // Wren stands about 108 rig units tall. Keep the intent lane and the right edge clear.
        val profile = enemyScales.getValue(state.enemy.id)
        val hudHeight = minOf(h * .4f, with(density) { 82.dp.toPx() })
        val unit = profile.pixelsPerUnit(108f * rigScale, ground - hudHeight, w * .25f)
        val enemySize = profile.rise * unit
        val enemyWidth = 2f * profile.radius * unit
        val enemyDx = base.enemyDx + walkDx + tell.dread * with(density) { 12.dp.toPx() } + tell.tremble.x * tell.dread * with(density) { 2.5f.dp.toPx() }
        androidx.compose.runtime.SideEffect {
            anchors.speakerDx = enemyDx + (sfx.shakeX + sfx.foeDx + sfx.foeX) * rigScale
        }
        val enemyDy = base.enemyDy + tell.tremble.y * tell.dread * with(density) { 1.5f.dp.toPx() }
        // The foe's near edge in Wren's units, where her letters aim.
        val edge = (enemyX + enemyDx - enemyWidth * 0.34f - heroX) / rigScale
        // The cast shakes the stage: the scenery, the foe and Wren, but not the bars over them.
        val shaken = Modifier.graphicsLayer { clock.value; translationX = sfx.shakeX * rigScale; translationY = sfx.shakeY * 0.75f * rigScale }

        // The backdrop, the night a cast brings on, and the marks it leaves on the ground (under the foe).
        Canvas(Modifier.fillMaxSize().then(shaken)) {
            val now = clock.value
            drawIntoCanvas { c ->
                val n = c.nativeCanvas
                if (info != null && strip != null && cam0 != null && camTarget != null) {
                    val target = camTarget
                    val from = camFrom ?: target
                    val camX = from + (target - from) * walk.value
                    StripArt.draw(n, strip, camAt(info, camX), now, StripArt.tokens(info, lights.value, hidden.value))
                } else {
                    WrenRig.backdrop(gfx.on(n), w, h + pad, ground + 4 * rigScale, now, state.enemy.id.hashCode())
                }
            }
            val big = Size(w + 4 * pad, h + 4 * pad); val corner = Offset(-2 * pad, -2 * pad)
            if (sfx.veil > 0.005f) {
                val v = sfx.veil
                drawRect(Brush.verticalGradient(0f to Color(0xFF05040F).copy(alpha = 0.95f * v), 1f to Color(0xFF0B0920).copy(alpha = 0.75f * v), startY = 0f, endY = ground), corner, Size(big.width, ground + 2 * pad))
                for (k in 0 until 40) {
                    val x = com.starwright.game.ui.art.wren.hash(k, 61) * w; val y = com.starwright.game.ui.art.wren.hash(k, 62) * ground * 0.8f
                    val tw = 0.55f + 0.45f * kotlin.math.sin(now * 0.004f + k * 1.7f)
                    drawCircle(Color(0xFFFFF4D6).copy(alpha = v * tw), radius = (0.6f + com.starwright.game.ui.art.wren.hash(k, 63) * 1.1f) * rigScale * 0.7f, center = Offset(x, y))
                }
            }
            if (sfx.dim > 0.005f) drawRect(Color(0xFF0C0A1E).copy(alpha = sfx.dim), corner, big)
            drawIntoCanvas { c -> WrenRig.drawGround(gfx.on(c.nativeCanvas), heroX, ground, rigScale, live.source, now, edge) }
        }
        // Star fusions: the darkened sky and whatever rises behind the foe (a harvest halo, the tide) go under the
        // combatants; the rest of each fusion is drawn over everything by the effects layer.
        val origin = remember { floatArrayOf(0f, 0f) }
        Canvas(Modifier.fillMaxSize().onGloballyPositioned { val p = it.positionInRoot(); origin[0] = p.x; origin[1] = p.y; anchors.stageTop = p.y; anchors.spot = FxAnchors.Spot(p.x + heroX, p.x + enemyX, p.y + ground, rigScale, unit) }.then(shaken)) {
            stage.strike?.let { drawStarBeats(it, strikeMs, anchors, behind = true, origin = Offset(origin[0], origin[1])) }
        }

        // The enemy.
        val flick = if (state.enemyVitality < 0.3f && !state.isOver) {
            val f by rememberInfiniteTransition(label = "flicker").animateFloat(0.6f, 1f, infiniteRepeatable(tween(140, easing = LinearEasing), RepeatMode.Reverse), label = "f")
            f
        } else 1f
        val enemyDp = with(density) { androidx.compose.ui.unit.DpSize(enemyWidth.toDp(), enemySize.toDp()) }
        Box(
            Modifier
                .offset { IntOffset((enemyX - enemyWidth / 2).roundToInt(), (ground - enemySize).roundToInt()) }
                .size(enemyDp)
                .onGloballyPositioned { val b = it.boundsInRoot(); anchors.enemy = b.center; anchors.enemySize = b.height }
                .graphicsLayer {
                    clock.value
                    // It reels from each hit, squashes under a heavy one and is pulled about by Galaxy (Wren's units).
                    translationX = enemyDx + (sfx.shakeX + sfx.foeDx + sfx.foeX) * rigScale
                    translationY = enemyDy + (sfx.shakeY * 0.75f + sfx.foeY) * rigScale
                    val s = 1f - 0.07f * tell.dread
                    scaleX = s * (1 + (1 - sfx.squash) * 0.6f); scaleY = s * sfx.squash
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
        ) {
            // A faded or scorched foe is drawn on a layer of its own, and a layer cuts off whatever leaves it. So the layer
            // is much larger than the creature: Galaxy stretches it, and its mirror panes and limbs swing past its box.
            val spill = maxOf(enemyWidth, enemySize) * FOE_SPILL
            val roomy = with(density) { Modifier.requiredSize((enemyWidth + 2 * spill).toDp(), (enemySize + 2 * spill).toDp()) }
            // A finisher draws both of them itself, and leaves no foe behind.
            val foeGone = stage.finisher != null || stage.finished
            fun faded() = if (foeGone) 0f else base.enemyAlpha * flick * sfx.foeAlpha
            Box(Modifier.fillMaxSize().holdForInfo(card = { foeCard(state) }))
            Canvas(
                roomy.graphicsLayer {
                    clock.value
                    alpha = faded()
                    // Scorching darkens only the creature itself.
                    compositingStrategy = if (sfx.char > 0.005f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                },
            ) {
                inset(spill, spill, spill, spill) {
                    fun body() {
                        drawCreature(creature, state.enemy, clock.value, idle, state.stage, action, battleScale = unit)
                        if (creature == null && !state.enemy.companion) drawWounds(state.enemyVitality, idle)
                        drawFear(tell.dread, idle)
                    }
                    val ang = Math.toDegrees(sfx.stretchAng.toDouble()).toFloat()
                    withTransform({
                        // Galaxy stretches it toward the hole, then twists it in.
                        if (sfx.stretchA != 1f || sfx.stretchE != 1f || sfx.twist != 0f) {
                            rotate(ang + Math.toDegrees(sfx.twist.toDouble()).toFloat(), center)
                            scale(sfx.stretchA, sfx.stretchE, center)
                            rotate(-ang, center)
                        }
                    }) {
                        val cut = sfx.cut * com.starwright.game.ui.art.wren.PX * rigScale
                        if (cut > 0.05f) {
                            // Quickdraw's cut: the two halves slide apart along it, then knit back.
                            val ux = 0.764f; val uy = -0.645f; val r = size.maxDimension * 2
                            fun half(sign: Float) = Path().apply {
                                moveTo(center.x - ux * r, center.y - uy * r); lineTo(center.x + ux * r, center.y + uy * r)
                                lineTo(center.x + ux * r - uy * r * sign, center.y + uy * r + ux * r * sign); lineTo(center.x - ux * r - uy * r * sign, center.y - uy * r + ux * r * sign); close()
                            }
                            clipPath(half(1f)) { translate(-ux * cut, -uy * cut) { body() } }
                            clipPath(half(-1f)) { translate(ux * cut * 0.33f, uy * cut * 0.33f) { body() } }
                        } else body()
                    }
                }
                if (sfx.char > 0.005f) drawRect(Color(0xFF260A02).copy(alpha = 0.55f * sfx.char), blendMode = BlendMode.SrcAtop)
                val fl = maxOf(base.enemyFlash, sfx.foeFlash)
                if (fl > 0f) minOf(enemyWidth, enemySize).let { drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.6f * fl), Color.Transparent), center = center, radius = it / 2), it / 2) }
            }
            if (state.panes > 0 && !state.isOver) Canvas(roomy.graphicsLayer { clock.value; alpha = faded() }) {
                inset(spill, spill, spill, spill) { drawPanes(state.panes, clock.value / 1000f) }
            }
            HitPopup(state.enemyHit, skipId = if (stage.enemyAct != null) state.enemyHit?.id else remember(state.enemy.id) { state.enemyHit?.id }, modifier = Modifier.align(Alignment.Center))

        }

        if (info != null && art != null && camTarget != null) {
            Canvas(Modifier.fillMaxSize().then(shaken)) {
                val from = camFrom ?: camTarget
                val cam = camAt(info, from + (camTarget - from) * walk.value)
                val opacity = (info.stops.size - lights.value).coerceIn(0f, 1f)
                if (opacity > 0f) drawIntoCanvas { c ->
                    val canvas = c.nativeCanvas
                    val save = canvas.save()
                    canvas.translate(StripArt.gloomX(info, cam, place, smoke.value, enemyX), cam.ty)
                    canvas.scale(cam.scale, cam.scale)
                    SvgArt.draw(canvas, art.second, clock.value, alpha = opacity)
                    canvas.restoreToCount(save)
                }
            }
        }

        // Wren, drawn by her rig over the backdrop; call-outs and the screen flash come with her casts.
        if (stage.finisher == null) Canvas(Modifier.fillMaxSize().then(shaken)) {
            val now = clock.value
            drawIntoCanvas { c ->
                val g = gfx.on(c.nativeCanvas)
                val fx = WrenRig.draw(g, heroX, ground, rigScale, live.source, now, edge)
                anchors.heroDx = if (stage.scene?.inDialog == true || aim != null) fx.sk.rx * rigScale else 0f
                sfx.set(fx.stage)
                WrenRig.drawCallouts(g, fx.callouts, w / 2, h * 0.2f, h * 0.085f)
                if (fx.screen > 0.005f) drawRect(Color.White.copy(alpha = fx.screen), Offset(-2 * pad, -2 * pad), Size(w + 4 * pad, h + 4 * pad))
            }
        }
        // Wren's hit area (hold for her card) and anchors for effects and dialogue.
        val heroW = with(density) { (80 * rigScale).toDp() }
        val heroH = with(density) { (118 * rigScale).toDp() }
        Box(
            Modifier
                .offset { IntOffset((heroX - 40 * rigScale).roundToInt(), (ground - 112 * rigScale).roundToInt()) }
                .size(heroW, heroH)
                .onGloballyPositioned { val b = it.boundsInRoot(); anchors.hero = b.center; anchors.heroSize = b.height }
                .holdForInfo(card = { heroCard(state) }),
        ) {
            HitPopup(state.heroHit, skipId = if (stage.enemyAct != null || stage.strike != null) state.heroHit?.id else remember(state.enemy.id) { state.heroHit?.id }, modifier = Modifier.align(Alignment.Center))
        }

        // Health across the top; the enemy's next move under its bar.
        BattleFeedback(state, stage, aim, enemyMs, walk.value, trailLoot, heroX + anchors.heroDx, enemyX + enemyDx, ground, h, onSkip)
        if (LocalCue.current?.shows(Tool.HEALTH) != false) HealthOverlay(state, stage, enemyMs, aim, status, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

/** The enemy's standing mirror panes: they circle it, one for each word they'll still answer. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPanes(count: Int, t: Float) {
    val tall = size.minDimension * .2f
    repeat(count) { i ->
        val a = t * .7f + i * 6.2832f / count
        val at = center + Offset(kotlin.math.cos(a) * size.width * .44f, sin(a) * size.height * .1f)
        // Edge-on at the sides, broad in front; behind the enemy they dim.
        val wide = tall * (.22f + .28f * kotlin.math.abs(sin(a)))
        val alpha = if (sin(a) < 0) .45f else .95f
        val pane = Path().apply { moveTo(at.x, at.y - tall); lineTo(at.x + wide, at.y); lineTo(at.x, at.y + tall); lineTo(at.x - wide, at.y); close() }
        drawPath(pane, Brush.linearGradient(listOf(Color(0xFFEAF6FF), Color(0xFF7FB6FF), Color(0xFFDDEBFF)), at - Offset(wide, tall), at + Offset(wide, tall)), alpha = alpha * .6f)
        drawPath(pane, Color.White.copy(alpha = alpha), style = Stroke(width = 1.5.dp.toPx()))
        drawLine(Color.White.copy(alpha = alpha), at + Offset(-wide * .3f, tall * .1f), at + Offset(wide * .3f, -tall * .4f), strokeWidth = 1.5.dp.toPx())
    }
}

@Composable
private fun HealthOverlay(state: BattleState, stage: Stage, enemyMs: Float, aim: WordPreview?, status: com.starwright.game.ui.ExpeditionStatus?, modifier: Modifier) {
    val hideIntent = state.isOver || stage.scene?.kind == SceneKind.INTRO || stage.scene?.kind == SceneKind.FLEE
    // Bars on top; under them Wren's marks on the left and the enemy's intent on the right. The intent takes the
    // width its name needs (up to 70%) and Wren's marks fit what's left; the enemy's marks sit under its intent.
    BoxWithConstraints(modifier) {
        val intentMax = maxWidth * 0.7f
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                HealthBarBox(Modifier.weight(1f).widthIn(max = 200.dp)) {
                    HealthBar(status?.let { "Wren ${it.marks}" } ?: "Wren", state.heroHp, state.heroMaxHp, Palette.Mint, info = {
                        val hero = heroCard(state)
                        if (status == null) hero else hero.copy(lines = hero.lines + listOf(
                            "★ ${status.stars} revival stars left this expedition.",
                            status.mastery,
                            "For mastery, defeat any optional elite and finish without a defeat or voluntary New letters.",
                            "Master 3 areas for the left upgraded charm slot and 10 for both. Each adds one effective level.",
                        ))
                    })
                }
                Spacer(Modifier.weight(0.01f))
                HealthBarBox(Modifier.weight(1.1f).widthIn(max = 230.dp)) {
                    HealthBar(
                        state.enemy.name, state.enemyHp, state.enemy.maxHp, Palette.Rose,
                        marks = state.enemy.phases.map { it.atPct },
                        info = { foeCard(state) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f).padding(top = 6.dp, end = 10.dp)) { MarkRow(marks(state), Modifier.fillMaxWidth()) }
                if (!hideIntent) Box(Modifier.widthIn(max = intentMax)) {
                    // Reuse the intent lane so the banner leaves faces and crowns visible.
                    val named = stage.announce ?: stage.enemyAct?.takeIf { enemyMs < EnemyTiming.of(it.move).impactMs }
                    if (named != null) MoveBanner(state, named)
                    else IntentLine(state, aim, settled = stage.enemyAct == null)
                }
            }
            if (!hideIntent) Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                Box(Modifier.weight(1.1f).widthIn(max = 230.dp).padding(top = 6.dp)) {
                    MarkRow(marks(state, enemy = true), Modifier.fillMaxWidth(), alignEnd = true)
                }
            }
        }
    }
}

@Composable
private fun HealthBarBox(modifier: Modifier, content: @Composable () -> Unit) = Box(modifier) { content() }

/** A name, "hp / max" and a slim bar; only resolved hits change it. */
@Composable
private fun HealthBar(name: String, hp: Int, maxHp: Int, color: Color, info: () -> com.starwright.game.ui.info.InfoCard, marks: List<Int> = emptyList()) {
    val fraction = remember { Animatable(hp / maxHp.toFloat()) }
    LaunchedEffect(hp, maxHp) { fraction.animateTo(hp / maxHp.toFloat(), tween(400)) }
    val cards = com.starwright.game.ui.info.LocalInfo.current
    Column(Modifier.fillMaxWidth().holdForInfo(card = info, onTap = {
        cards.show(info(), 0f, sticky = true)
    }, tapLabel = "About $name")) {
        Row(Modifier.fillMaxWidth()) {
            Text(name, color = Palette.GoldPale, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("$hp / $maxHp", color = Palette.GoldPale, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Box(
            Modifier.padding(top = 3.dp).fillMaxWidth().height(10.dp)
                .background(Palette.Night.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                .border(1.dp, Palette.GoldPale.copy(alpha = 0.25f), RoundedCornerShape(6.dp)),
        ) {
            Canvas(Modifier.fillMaxSize().padding(1.dp)) {
                val f = fraction.value.coerceIn(0f, 1f)
                val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                drawRoundRect(color, size = androidx.compose.ui.geometry.Size(size.width * f, size.height), cornerRadius = r)
                marks.forEach { pct -> val x = size.width * pct / 100f; drawLine(Palette.Night, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx()) }
            }
        }
    }
}

/**
 * The enemy's next move on one line: its badge (a unique icon in the move's family colour), its name, and a chip with
 * its numbers as they would land now (rose when it hits Wren). Freezing it and the Compass's look-ahead show on the same line.
 * It fades in only once the enemy's turn has settled.
 */
@Composable
private fun IntentLine(state: BattleState, aim: WordPreview?, settled: Boolean) {
    val cast = aim?.takeIf { it.valid }
    val forecast = remember(state, cast) { BattleEngine.forecastState(state, cast) }
    val move = if (cast?.freezes == true) state.nextMove else forecast.nextMove
    val (glyph, family) = move.glyph()
    val freeze = state.frozen || cast?.freezes == true
    val incoming = remember(forecast) { BattleEngine.incoming(forecast) }
    val compass = com.starwright.game.logic.Charm.COMPASS in state.activeCharms && state.enemy.id != "hollow_wren"
    val name = state.enemy.attackName(move).removePrefix("The ")
    val numbers = if (state.signature != null && move is EnemyMove.Brace) "" else move.numbers(incoming)
    val fade = remember { Animatable(if (settled) 1f else 0f) }
    LaunchedEffect(settled, move, state.turn) { if (settled) fade.animateTo(1f, tween(320)) else fade.snapTo(0f) }
    Row(
        Modifier.padding(top = 6.dp).graphicsLayer { alpha = fade.value }
            .background(Palette.Night.copy(alpha = 0.72f), RoundedCornerShape(50))
            .holdForInfo(card = { InfoText.intent(forecast) })
            .padding(start = 3.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (freeze) StatusBadge(Glyph.FROZEN, StatusFamily.COLD, null, 26.dp) else StatusBadge(glyph, family, null, 26.dp)
        androidx.compose.foundation.text.BasicText(
            buildAnnotatedString {
                if (freeze && !state.frozen) withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = Palette.GoldPale.copy(alpha = .5f))) { append(name) }
                else if (freeze) withStyle(SpanStyle(color = com.starwright.game.ui.info.KeyColors.Cold)) { append("Frozen") }
                else append(name)
            },
            style = androidx.compose.ui.text.TextStyle(color = Palette.GoldPale, fontFamily = com.starwright.game.ui.theme.Fonts.heading,
                fontWeight = FontWeight.SemiBold),
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(10.sp, 14.sp, 0.5.sp),
        )
        if (!freeze || !state.frozen) {
            // The numbers already count everything but Ward; holding the line says what.
            val safe = cast?.lethal == true || freeze || state.hushed || (incoming != null && (forecast.haloProtection || forecast.invincible))
            val chip = when {
                cast?.lethal == true -> "Finisher"
                freeze || state.hushed -> "Skipped"
                safe -> "Protected"
                else -> numbers
            }
            if (chip.isNotBlank()) Text(
                chip, color = if (safe) Palette.Mint else if (move.hurts()) Palette.Rose else family.color, fontSize = 12.sp,
                fontWeight = FontWeight.Black, maxLines = 1,
                modifier = Modifier.background(Palette.NightHigh, RoundedCornerShape(50)).padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
        if (compass) {
            val after = forecast.upcomingMoves(2).last().glyph()
            Text("›", color = Palette.Mist, fontSize = 13.sp, fontWeight = FontWeight.Black)
            StatusBadge(after.first, after.second, null, 18.dp, Modifier.graphicsLayer { alpha = 0.8f })
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIntentIcon(move: EnemyMove, color: Color) {
    val u = size.minDimension / 14f
    val stroke = Stroke(width = 1.6f * u, cap = StrokeCap.Round)
    when (move) {
        is EnemyMove.Strike, is EnemyMove.Flurry -> for (k in 0..2) drawLine(color, Offset((3 + k * 3) * u, 12 * u), Offset((7 + k * 3) * u, 2 * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
        is EnemyMove.Brace, is EnemyMove.Harden -> drawPath(Path().apply { moveTo(7 * u, 1.5f * u); lineTo(12 * u, 3.5f * u); quadraticTo(12 * u, 10 * u, 7 * u, 12.5f * u); quadraticTo(2 * u, 10 * u, 2 * u, 3.5f * u); close() }, color, style = stroke)
        is EnemyMove.Siphon, is EnemyMove.Mend -> drawPath(Path().apply { moveTo(7 * u, 12 * u); cubicTo(0f, 7 * u, 3 * u, 1 * u, 7 * u, 4.5f * u); cubicTo(11 * u, 1 * u, 14 * u, 7 * u, 7 * u, 12 * u); close() }, color, style = stroke)
        else -> drawPath(Path().apply { moveTo(2 * u, 12 * u); cubicTo(4 * u, 6 * u, 8 * u, 8 * u, 7 * u, 2 * u); moveTo(7 * u, 7 * u); cubicTo(9 * u, 6 * u, 11 * u, 7 * u, 12 * u, 4 * u) }, color, style = stroke)
    }
}

/** Unused-variable guard for the star kind import in some builds. */
@Suppress("unused") private val keepStarKind = StarKind.STAR
@Suppress("unused") private fun keepPhase() = Phase.PLAYER_TURN
@Suppress("unused") private fun Float.wave() = sin(this)
@Suppress("unused") private val keepAlpha = Modifier.alpha(1f).fillMaxHeight()
