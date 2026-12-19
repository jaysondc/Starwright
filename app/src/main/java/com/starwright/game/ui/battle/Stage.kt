package com.starwright.game.ui.battle

import com.starwright.game.ui.theme.CellLabel

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import com.starwright.game.ui.info.KeyColors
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.BuildConfig
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.HitKind
import com.starwright.game.logic.Phase
import com.starwright.game.logic.Role
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.WordPreview
import com.starwright.game.logic.intent
import com.starwright.game.ui.SceneKind
import com.starwright.game.ui.Stage
import com.starwright.game.ui.art.AnimClock
import com.starwright.game.ui.art.drawCreature
import com.starwright.game.ui.art.drawFear
import com.starwright.game.ui.art.drawWounds
import com.starwright.game.ui.art.rememberCreature
import com.starwright.game.ui.art.rememberFrameClock
import com.starwright.game.ui.art.rememberIdlePhase
import com.starwright.game.ui.art.svg.StripArt
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.WrenLive
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.battle.fx.FxAnchors
import com.starwright.game.ui.battle.fx.drawStarBeats
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.LocalInfo
import com.starwright.game.ui.info.holdForInfo
import com.starwright.game.ui.theme.Palette
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where a battle sits in its chapter: "Chapter 1 · fight 4 of 6". */
internal fun placeLine(state: BattleState): String {
    val chapter = Campaign.chapterOf(state.enemy) ?: return ""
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
internal fun BattleHeader(state: BattleState, onBack: () -> Unit, onDebug: () -> Unit, backLabel: String = "Map",
    compact: Boolean = false, stage: Stage = Stage(), aim: WordPreview? = null,
) {
    val info = LocalInfo.current
    if (compact) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                CellLabel("‹ $backLabel", Palette.Gold)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (state.isOver || stage.scene != null) CellLabel(state.enemy.name, Palette.GoldPale, lines = 2)
                else IntentLine(state, aim, stage)
            }
            Box(Modifier.size(48.dp).clickable { info.show(InfoText.help(), 0f, sticky = true) },
                contentAlignment = Alignment.Center) { CellLabel("?", Palette.GoldPale, size = 18) }
        }
        return
    }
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
            CellLabel(Campaign.chapterOf(state.enemy)?.title ?: state.enemy.name, Palette.GoldPale, Modifier.height(24.dp), size = 16)
            CellLabel(placeLine(state) + " · turn ${state.turn}", Palette.Mist, Modifier.height(20.dp), size = 12)
        }
        Row(Modifier.widthIn(min = 96.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (BuildConfig.DEBUG) Box(
                Modifier.padding(end = 6.dp).size(48.dp).background(Palette.Dusk, CircleShape).clickable(onClick = onDebug),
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
    trailLoot: List<com.starwright.game.logic.Item> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val chapter = remember(state.enemy.id) { Campaign.chapterOf(state.enemy) }
    val place = remember(state.enemy.id) { chapter?.battles?.indexOfFirst { it.id == state.enemy.id } ?: 0 }
    val info = remember(chapter) { chapter?.let { StripArt.info(ctx, it.number) } }
    val strip = remember(chapter) { chapter?.let { StripArt.doc(ctx, it.number) } }
    val creature = rememberCreature(state.enemy)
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
        val boss = state.enemy.boss
        val enemySize = minOf(h * (if (boss) 0.58f else 0.48f), w * 0.46f)
        val enemyDx = base.enemyDx + walkDx + tell.dread * with(density) { 12.dp.toPx() } + tell.tremble.x * tell.dread * with(density) { 2.5f.dp.toPx() }
        androidx.compose.runtime.SideEffect {
            anchors.speakerDx = enemyDx + (sfx.shakeX + sfx.foeDx + sfx.foeX) * rigScale
        }
        val enemyDy = base.enemyDy + tell.tremble.y * tell.dread * with(density) { 1.5f.dp.toPx() }
        // The foe's near edge in Wren's units, where her letters aim.
        val edge = (enemyX + enemyDx - enemySize * 0.32f - heroX) / rigScale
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
        Canvas(Modifier.fillMaxSize().onGloballyPositioned { val p = it.positionInRoot(); origin[0] = p.x; origin[1] = p.y; anchors.stageTop = p.y }.then(shaken)) {
            stage.strike?.let { drawStarBeats(it, strikeMs, anchors, behind = true, origin = Offset(origin[0], origin[1])) }
        }

        // The enemy.
        val flick = if (state.enemyVitality < 0.3f && !state.isOver) {
            val f by rememberInfiniteTransition(label = "flicker").animateFloat(0.6f, 1f, infiniteRepeatable(tween(140, easing = LinearEasing), RepeatMode.Reverse), label = "f")
            f
        } else 1f
        val enemyDp = with(density) { enemySize.toDp() }
        Box(
            Modifier
                .offset { IntOffset((enemyX - enemySize / 2).roundToInt(), (ground - enemySize).roundToInt()) }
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
                    alpha = base.enemyAlpha * flick * sfx.foeAlpha
                },
        ) {
            Canvas(
                Modifier.fillMaxSize()
                    // Scorching darkens only the creature itself, so it is drawn on its own layer while it shows.
                    .graphicsLayer { clock.value; compositingStrategy = if (sfx.char > 0.005f) CompositingStrategy.Offscreen else CompositingStrategy.Auto },
            ) {
                fun body() {
                    drawCreature(creature, state.enemy, clock.value, idle, state.stage)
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
                if (sfx.char > 0.005f) drawRect(Color(0xFF260A02).copy(alpha = 0.55f * sfx.char), blendMode = BlendMode.SrcAtop)
                val fl = maxOf(base.enemyFlash, sfx.foeFlash)
                if (fl > 0f) drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.6f * fl), Color.Transparent), center = center, radius = size.minDimension / 2))
            }

        }

        // Wren, drawn by her rig over the backdrop; call-outs and the screen flash come with her casts.
        Canvas(Modifier.fillMaxSize().then(shaken)) {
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
                .onGloballyPositioned { val b = it.boundsInRoot(); anchors.hero = b.center; anchors.heroSize = b.height },
        )
        val initialEnemyHit = remember(state.enemy.id) { state.enemyHit?.id }
        val initialHeroHit = remember(state.enemy.id) { state.heroHit?.id }
        HitPopup(state.enemyHit, if (stage.enemyAct != null) state.enemyHit?.id else initialEnemyHit,
            Modifier.align(Alignment.TopEnd).fillMaxWidth(.48f))
        HitPopup(state.heroHit, if (stage.enemyAct != null || stage.strike != null) state.heroHit?.id else initialHeroHit,
            Modifier.align(Alignment.TopStart).fillMaxWidth(.48f))

        // Hit regions do not follow the artwork while it moves. The HP cells remain available
        // even when the compact scene cannot accommodate two separate targets.
        if (maxWidth >= 96.dp && maxHeight >= 48.dp) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight().holdForInfo(card = {
                    InfoText.hero(state.heroHp, state.heroMaxHp, state.guard, state.focusPct)
                }))
                Box(Modifier.weight(1f).fillMaxHeight().holdForInfo(card = {
                    InfoText.enemy(state.enemy, state.enemyHp, state)
                }))
            }
        }

        BattleFeedback(state, stage, aim, enemyMs, walk.value, trailLoot, heroX + anchors.heroDx, enemyX + enemyDx, ground)
    }
}

@Composable
internal fun HealthOverlay(state: BattleState, stage: Stage, aim: WordPreview?, status: com.starwright.game.ui.ExpeditionStatus?, compact: Boolean, modifier: Modifier) {
    val hideIntent = state.isOver || stage.scene?.kind == SceneKind.INTRO || stage.scene?.kind == SceneKind.FLEE
    val heroEffects = remember(state) { statusReadouts(state, false) }
    val enemyEffects = remember(state) { statusReadouts(state, true) }
    Column(modifier.semantics {
        liveRegion = LiveRegionMode.Polite
        if (!stage.busy) stateDescription = buildString {
            append("Wren ${state.heroHp} HP. ${state.enemy.name} ${state.enemyHp} HP.")
            if (!hideIntent) append(" Next: ${state.enemy.namedIntent(state.nextMove)}.")
        }
    }.background(Palette.Night.copy(alpha = .90f), RoundedCornerShape(12.dp))) {
        @Composable
        fun owner(enemy: Boolean, entries: List<Readout>, bounds: Modifier) {
            Row(bounds.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(if (entries.isEmpty()) Modifier.weight(1f) else Modifier.width(76.dp)) {
                    if (!enemy) {
                        HealthBar(status?.let { "Wren ${it.marks}" } ?: "Wren", state.heroHp, state.heroMaxHp, Palette.Mint, info = {
                            val hero = InfoText.hero(state.heroHp, state.heroMaxHp, state.guard, state.focusPct)
                            val last = state.lastEnemy?.let { listOf(it.summary()) }.orEmpty()
                            if (status == null) hero.copy(lines = last + hero.lines) else hero.copy(lines = last + hero.lines + listOf(
                                "★ ${status.stars} revival stars left this expedition.",
                                status.mastery,
                                "For mastery, defeat any optional elite and finish without a defeat or voluntary New letters.",
                                "Master 3 areas for the left upgraded charm slot and 10 for both. Each adds one effective level.",
                            ))
                        })
                    } else {
                        HealthBar(
                            state.enemy.name, state.enemyHp, state.enemy.maxHp, Palette.Rose,
                            marks = state.enemy.phases.map { it.atPct },
                            info = {
                                val card = InfoText.enemy(state.enemy, state.enemyHp, state)
                                val last = state.lastStrike ?: return@HealthBar card
                                card.copy(lines = listOf("Last cast · ${last.word} · ${last.totalDamage} damage") + card.lines)
                            },
                        )
                    }
                }
                if (entries.isNotEmpty()) StatusStrip(entries, Modifier.weight(1f))
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth / 2 >= 76.dp + 48.dp * maxOf(heroEffects.size, enemyEffects.size)) {
                Row {
                    owner(false, heroEffects, Modifier.weight(1f))
                    owner(true, enemyEffects, Modifier.weight(1f))
                }
            } else {
                Column {
                    owner(false, heroEffects, Modifier.fillMaxWidth())
                    owner(true, enemyEffects, Modifier.fillMaxWidth())
                }
            }
        }
        if (!hideIntent && !compact) IntentLine(state, aim, stage)
    }
}

/** A name, "hp / max" and a slim bar; only resolved hits change it. */
@Composable
private fun HealthBar(name: String, hp: Int, maxHp: Int, color: Color, info: () -> com.starwright.game.ui.info.InfoCard, marks: List<Int> = emptyList()) {
    val fraction = remember { Animatable(hp / maxHp.toFloat()) }
    LaunchedEffect(hp, maxHp) { fraction.animateTo(hp / maxHp.toFloat(), tween(400)) }
    val cards = com.starwright.game.ui.info.LocalInfo.current
    Column(Modifier.fillMaxWidth().height(48.dp).holdForInfo(card = info, onTap = {
        cards.show(info(), 0f, sticky = true)
    }, tapLabel = "About $name").padding(horizontal = 3.dp), verticalArrangement = Arrangement.Center) {
        CellLabel(name, Palette.GoldPale, Modifier.fillMaxWidth().height(18.dp), size = 14)
        CellLabel("$hp / $maxHp", color, Modifier.fillMaxWidth().height(17.dp), size = 13)
        Box(
            Modifier.padding(top = 3.dp).fillMaxWidth().height(7.dp)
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

@Composable
private fun IntentLine(state: BattleState, aim: WordPreview?, stage: Stage) {
    val move = stage.enemyAct?.move ?: state.nextMove
    val active = stage.enemyAct != null
    val name = state.enemy.attackName(move)
    // Keep the chosen consequence during the cast, until the resolver publishes its impact.
    val pending = stage.strike?.takeUnless { it.id == state.lastStrike?.id }
    val finishing = aim?.lethal == true || pending?.killed == true
    val skipped = stage.enemyAct?.frozen ?: (state.frozen || aim?.freezes == true ||
        pending?.letters?.any { it.star == StarKind.COMET } == true)
    val phaseChange = !active && !finishing && (pending?.phaseShift == true ||
        aim != null && state.enemy.stageAt(state.enemyHp - aim.totalDamage) > state.stage)
    val base = InfoText.intent(state)
    val card = when {
        active -> com.starwright.game.ui.info.InfoCard(name, listOf(InfoText.moveDetails(state.enemy, move)))
        finishing -> com.starwright.game.ui.info.InfoCard("Finishing cast", listOf("The enemy will not respond."))
        skipped -> base.copy(lines = listOf("Frozen · skips this action.") + base.lines)
        phaseChange -> com.starwright.game.ui.info.InfoCard("Next stage", listOf("The attack order changes after this cast."))
        else -> base
    }
    val info = LocalInfo.current
    val effect = when {
        stage.enemyAct != null && state.lastEnemy?.id == stage.enemyAct.id -> {
            val event = stage.enemyAct
            when {
                event.frozen -> "Frozen · skipped"
                event.resisted -> "Resisted"
                event.damage > 0 -> "−${event.damage} HP"
                event.hits.isNotEmpty() -> "Blocked"
                else -> move.intent()
            }
        }
        finishing -> "Finishing cast"
        skipped -> "Frozen · skips action"
        phaseChange -> "New stage · order changes"
        else -> state.intentEffect(aim)
    }
    val then = when {
        active || phaseChange || finishing || com.starwright.game.logic.Charm.COMPASS !in state.charms -> ""
        state.enemy.id == "hollow_wren" -> "Then · Depends on cast"
        else -> "Then · " + state.upcomingMoves(2).last().intent()
    }
    val tint = when { finishing -> Palette.Gold; skipped -> KeyColors.Comet; else -> move.effectColor() }
    Row(Modifier.fillMaxWidth().height(48.dp).background(Palette.NightHigh, RoundedCornerShape(12.dp))
        .holdForInfo({ card }, onTap = { info.show(card, 0f, sticky = true) }, tapLabel = "Attack order")
        .padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(14.dp)) { drawIntentIcon(move, tint) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            val cue = if (active) "Now" else "Turn ${state.turn} · Next"
            CellLabel(if (phaseChange) "Next stage" else if (finishing) "Your turn" else "$cue · $name", Palette.GoldPale, Modifier.heightIn(max = 21.dp), weight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                CellLabel(effect, tint, Modifier.weight(1f).heightIn(max = 24.dp), weight = FontWeight.ExtraBold)
                if (then.isNotEmpty()) CellLabel(then, Palette.Mist, Modifier.weight(.9f).heightIn(max = 24.dp), lines = 2, size = 13)
            }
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
