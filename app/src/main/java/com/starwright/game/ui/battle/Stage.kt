package com.starwright.game.ui.battle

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where a battle sits in its chapter: "Chapter 1 · fight 4 of 6". */
internal fun placeLine(state: BattleState): String {
    val chapter = Campaign.chapterOf(state.enemy) ?: return ""
    val place = chapter.battles.indexOfFirst { it.id == state.enemy.id } + 1
    val what = when {
        state.enemy.role == Role.ELITE -> "elite"
        chapter.setPiece -> "trial"
        else -> "fight $place of ${chapter.battles.count { it.role != Role.ELITE }}"
    }
    return "Chapter ${chapter.number} · $what"
}

/** The battle's top bar: back to the chart (or the debug screen a test battle came from), where you are, and help. */
@Composable
internal fun BattleHeader(state: BattleState, onBack: () -> Unit, onDebug: () -> Unit, backLabel: String = "Map") {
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
            if (BuildConfig.DEBUG) Box(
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
        live.cast(s.tier, s.word, now, form, stars)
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
internal const val WALK_PAN_MS = 1600

/** A short toast over the stage, e.g. when Wren dodged a hazard. */
private fun dodgeText(state: BattleState): String? {
    val e = state.lastEnemy ?: return null
    if (e.dodged <= 0) return null
    val noun = when (e.move) {
        is EnemyMove.Root -> "root"; is EnemyMove.Hollow -> "hollow"; is EnemyMove.Drift -> "drift"; is EnemyMove.Shroud -> "shroud"
        is EnemyMove.Thorn -> "thorn"; is EnemyMove.Blight -> "blight"; is EnemyMove.Tether -> "tether"; else -> "hazard"
    }
    val hit = e.targets.size
    return when {
        hit == 0 && e.dodged >= 2 -> "Dodged every ${noun}!"
        hit == 0 -> "Dodged the $noun"
        else -> "Dodged ${e.dodged} · $hit tile${if (hit == 1) "" else "s"} hit"
    }
}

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
    walkFrom: Int?,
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
    val lights = remember(state.enemy.id) { Animatable(cleared.toFloat()) }
    LaunchedEffect(cleared) { lights.animateTo(cleared.toFloat(), tween(if (cleared >= (info?.stops?.size ?: 99)) 2600 else 1400, easing = FastOutSlowInEasing)) }
    // Walking on from the last fight: the camera pans from its stop to this one, and the next foe comes into view with
    // the scenery, standing at its own stop.
    val walk = remember(state.enemy.id) { Animatable(if (walkFrom != null) 0f else 1f) }
    LaunchedEffect(state.enemy.id) { if (walkFrom != null) walk.animateTo(1f, tween(WALK_PAN_MS, easing = FastOutSlowInEasing)) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.lastEnemy?.id) {
        toast = dodgeText(state)
        if (toast != null) { kotlinx.coroutines.delay(2400); toast = null }
    }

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
        val camTarget = info?.let { i -> cam0?.let { c -> i.stops[StripArt.stopIndex(i, place)] - (enemyX - w / 2) / c.scale } }
        val camFrom = info?.let { i -> cam0?.let { c -> walkFrom?.let { f -> i.stops[StripArt.stopIndex(i, f)] - (enemyX - w / 2) / c.scale } } }
        val walkDx = when {
            !walking -> 0f
            info != null && camTarget != null && camFrom != null ->
                camAt(info, camFrom + (camTarget - camFrom) * walk.value).tx - camAt(info, camTarget).tx
            // No painted strip yet: the foe simply comes in from the right as Wren walks.
            else -> (1f - walk.value) * w * 0.6f
        }
        val tell = rememberAimTell(aim)
        val boss = state.enemy.boss
        val enemySize = minOf(h * (if (boss) 0.58f else 0.48f), w * 0.46f)
        val enemyDx = base.enemyDx + walkDx + tell.dread * with(density) { 12.dp.toPx() } + tell.tremble.x * tell.dread * with(density) { 2.5f.dp.toPx() }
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
                    StripArt.draw(n, strip, camAt(info, camX), now, StripArt.tokens(info, lights.value))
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
        // Star fusions: the darkened sky and whatever rises behind the foe (a harvest moon, the tide) go under the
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
                    .graphicsLayer { clock.value; compositingStrategy = if (sfx.char > 0.005f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
                    .holdForInfo(card = { InfoText.enemy(state.enemy, state.enemyHp) }),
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
            HitPopup(state.enemyHit, skipId = remember(state.enemy.id) { state.enemyHit?.id }, modifier = Modifier.align(Alignment.Center))
            aim?.takeIf { it.lethal }?.let { a ->
                FinishTag(a.grade?.let { "${it.label} ✦ ${it.star.label}" } ?: "Finish", a.grade?.let { com.starwright.game.ui.battle.fx.starColor(it.star) } ?: Palette.Rose, Modifier.align(Alignment.BottomCenter))
            }
        }

        // Wren, drawn by her rig over the backdrop; call-outs and the screen flash come with her casts.
        Canvas(Modifier.fillMaxSize().then(shaken)) {
            val now = clock.value
            drawIntoCanvas { c ->
                val g = gfx.on(c.nativeCanvas)
                val fx = WrenRig.draw(g, heroX, ground, rigScale, live.source, now, edge)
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
                .holdForInfo(card = { InfoText.hero(state.heroHp, state.heroMaxHp, state.guard, state.focusPct) }),
        ) {
            HitPopup(state.heroHit, skipId = remember(state.enemy.id) { state.heroHit?.id }, modifier = Modifier.align(Alignment.Center))
        }

        // Health across the top; the enemy's next move under its bar.
        HealthOverlay(state, stage, aim, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp))

        toast?.let { t ->
            Text(
                t, color = Palette.GoldPale, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                    .background(Palette.NightHigh, RoundedCornerShape(14.dp)).border(1.5.dp, Color(0xFFFF9AA5), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun HealthOverlay(state: BattleState, stage: Stage, aim: WordPreview?, modifier: Modifier) {
    val hideIntent = state.isOver || stage.scene?.kind == SceneKind.INTRO || stage.scene?.kind == SceneKind.FLEE
    Row(modifier, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.width(150.dp)) {
            HealthBar("Wren", state.heroHp, state.heroMaxHp, Palette.Mint, info = { InfoText.hero(state.heroHp, state.heroMaxHp, state.guard, state.focusPct) })
            Row(Modifier.padding(top = 5.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) { StatusChips(state) }
        }
        Column(Modifier.width(158.dp), horizontalAlignment = Alignment.End) {
            HealthBar(
                state.enemy.name, state.enemyHp, state.enemy.maxHp, Palette.Rose,
                projected = aim?.totalDamage ?: 0, marks = state.enemy.phases.map { it.atPct },
                info = { InfoText.enemy(state.enemy, state.enemyHp) },
            )
            if (!hideIntent) IntentLine(state, aim)
        }
    }
}

/** A name, "hp / max" and a slim bar; the part a word being spelled would take blinks. */
@Composable
private fun HealthBar(name: String, hp: Int, maxHp: Int, color: Color, info: () -> com.starwright.game.ui.info.InfoCard, projected: Int = 0, marks: List<Int> = emptyList()) {
    val fraction = remember { Animatable(hp / maxHp.toFloat()) }
    LaunchedEffect(hp, maxHp) { fraction.animateTo(hp / maxHp.toFloat(), tween(400)) }
    val blink by rememberInfiniteTransition(label = "prev").animateFloat(0.35f, 1f, infiniteRepeatable(tween(400), RepeatMode.Reverse), label = "pb")
    Column(Modifier.fillMaxWidth().holdForInfo(card = info)) {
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
                val prev = (projected.coerceAtMost(hp) / maxHp.toFloat()).coerceIn(0f, f)
                val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                drawRoundRect(color, size = androidx.compose.ui.geometry.Size(size.width * (f - prev), size.height), cornerRadius = r)
                if (prev > 0f) drawRect(Palette.GoldPale.copy(alpha = blink), topLeft = Offset(size.width * (f - prev), 0f), size = androidx.compose.ui.geometry.Size(size.width * prev, size.height))
                marks.forEach { pct -> val x = size.width * pct / 100f; drawLine(Palette.Night, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx()) }
            }
        }
    }
}

/**
 * "Next: Root 2 marked tiles", with a small icon for the kind of move. While the spelled word holds a Tidal tile it
 * previews the wash ("~~Strike 6–10~~ → Hollow 2 tiles · 4"), and when that word lands the old move is swept off by a
 * wave and the new one comes in behind it.
 */
@Composable
private fun IntentLine(state: BattleState, aim: WordPreview?) {
    val move = state.nextMove
    val marked = BattleEngine.telegraphCount(move) > 0 && state.marked.isNotEmpty()
    var text = move.intent() + (if (state.windUp) " ×2" else "")
    if (marked) text = text.replace(Regex("(\\d+) tiles"), "$1 marked tiles").replace(Regex("(\\d+) pairs?"), "$1 marked pair" + if (state.marked.size > 2) "s" else "")
    val compass = com.starwright.game.logic.Charm.COMPASS in state.charms
    val hazard = marked || move is EnemyMove.Scorch || move is EnemyMove.Daze || move is EnemyMove.Mute || move is EnemyMove.Barbs
    val color = if (hazard) Color(0xFFFF9AA5) else Palette.GoldPale
    val tide = com.starwright.game.ui.info.KeyColors.Tide
    // The wash a Tidal word would make, unless it finishes the foe or moves it into a new stage (a new pattern).
    val wash = aim?.takeIf { it.valid && !it.lethal && it.tideSkips > 0 && state.enemy.stageAt(state.enemyHp - it.totalDamage) <= state.stage }
    val steadied = aim?.takeIf { a -> a.valid && !a.lethal && !a.ebb && a.tideSkips == 0 && state.traits.steadfast && !state.traits.tidalProof && state.selectedTiles.any { it.star == StarKind.TIDE } }
    val line = buildAnnotatedString {
        append("Next: ")
        when {
            wash != null -> {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = color.copy(alpha = 0.55f))) { append(text) }
                append(" → ")
                withStyle(SpanStyle(color = tide)) { append(state.washedTo(wash.tideSkips).intent()) }
                if (compass) append("  ›  " + state.washedTo(wash.tideSkips, 1).intent())
            }
            steadied != null -> {
                append(text)
                withStyle(SpanStyle(color = tide)) { append(" · half") }
            }
            else -> {
                append(text)
                if (compass) append("  ›  " + state.upcomingMoves(2).last().intent())
            }
        }
    }
    // A Tidal word just landed: the move it washed away is swept off, and the new one slides in behind the wave.
    val washedBy = state.lastStrike?.takeIf { it.washed.isNotEmpty() }
    val sweep = remember { Animatable(1f) }
    LaunchedEffect(washedBy?.id) { if (washedBy != null) { sweep.snapTo(0f); sweep.animateTo(1f, tween(1400, easing = LinearEasing)) } }
    val q = sweep.value
    val density = LocalDensity.current
    val iconMove = if (wash != null) state.washedTo(wash.tideSkips) else move
    Row(
        Modifier.padding(top = 5.dp).holdForInfo(card = { InfoText.intent(state) }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(14.dp)) { drawIntentIcon(iconMove, if (wash != null) tide else color) }
        Spacer(Modifier.width(5.dp))
        Box(contentAlignment = Alignment.CenterEnd) {
            if (washedBy != null && q < 1f) {
                val old = washedBy.washed.first().intent() + if (washedBy.washedCharge) " ×2" else ""
                val out = (q / 0.55f).coerceIn(0f, 1f)
                Text(
                    "Next: $old", color = color, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, textDecoration = TextDecoration.LineThrough,
                    modifier = Modifier.graphicsLayer { translationX = with(density) { 46.dp.toPx() } * out * out; alpha = 1f - out },
                )
            }
            val come = if (washedBy != null && q < 1f) ((q - 0.35f) / 0.5f).coerceIn(0f, 1f) else 1f
            Text(
                line, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, textAlign = TextAlign.End, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = come; translationX = with(density) { (-18).dp.toPx() } * (1f - come) },
            )
            if (washedBy != null && q < 1f) Canvas(Modifier.matchParentSize()) {
                // The wave: a crest of foam rolling left to right across the line, then draining away.
                val x = size.width * (-0.2f + 1.4f * q)
                val fade = 1f - ((q - 0.7f) / 0.3f).coerceIn(0f, 1f)
                val h = size.height
                val crest = Path().apply {
                    moveTo(x - h * 3.2f, h * 0.95f)
                    quadraticTo(x - h * 1.4f, h * 0.15f, x, h * 0.35f)
                    quadraticTo(x - h * 0.35f, h * 0.65f, x - h * 0.1f, h * 0.95f)
                    close()
                }
                drawPath(crest, tide.copy(alpha = 0.75f * fade))
                drawLine(Color.White.copy(alpha = 0.9f * fade), Offset(x - h * 2.6f, h * 0.7f), Offset(x - h * 0.3f, h * 0.36f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                drawRect(tide.copy(alpha = 0.18f * fade), topLeft = Offset(0f, h * 0.9f), size = androidx.compose.ui.geometry.Size(x.coerceIn(0f, size.width), h * 0.1f))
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
@Suppress("unused") private val keepStarKind = StarKind.LIT
@Suppress("unused") private fun keepPhase() = Phase.PLAYER_TURN
@Suppress("unused") private fun Float.wave() = sin(this)
@Suppress("unused") private val keepAlpha = Modifier.alpha(1f).fillMaxHeight()
