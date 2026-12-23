package com.starwright.game.ui.cutscene

import android.animation.ValueAnimator
import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.R
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Story
import com.starwright.game.ui.art.svg.StripArt
import com.starwright.game.ui.art.svg.StripInfo
import com.starwright.game.ui.art.svg.SvgDoc
import com.starwright.game.ui.art.wren.CLIPS
import com.starwright.game.ui.art.wren.Ease
import com.starwright.game.ui.art.wren.Gfx
import com.starwright.game.ui.art.wren.Source
import com.starwright.game.ui.art.wren.V
import com.starwright.game.ui.art.wren.WC
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.art.wren.hash
import com.starwright.game.ui.art.wren.lerp
import com.starwright.game.ui.art.wren.loopSource
import com.starwright.game.ui.art.wren.ramp
import com.starwright.game.ui.art.wren.rgba
import com.starwright.game.ui.cutscene.Bedroom.drawRoom
import com.starwright.game.ui.cutscene.Bedroom.drawStool
import com.starwright.game.ui.cutscene.Bedroom.drawWren
import com.starwright.game.ui.cutscene.Bedroom.patches
import com.starwright.game.ui.cutscene.Bedroom.sky
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A moment the player can tap forward to, and the picture that stands for it when animations are off. */
class Beat(val at: Float, val still: Float)

/** When a line of the script is on screen. */
class Cue(val line: Int, val from: Float, val to: Float)

/**
 * The game's opening, shot by shot, in ms: asleep, the gull and the vine, the blank chart, the stars on the beach, a
 * try at getting up, back to bed, and the title over the shore. The words come from docs/ACT_I_CHAPTER_01.md.
 */
object OpeningCut {
    const val SIT = 6500f; const val CHART = 8300f; const val BEACH = 12300f; const val EDGE = 15500f; const val BACK = 18300f
    const val FLING = 27500f; const val TITLE = 27850f; const val END = 31200f

    val beats = listOf(
        Beat(0f, 800f), Beat(4000f, 4950f), Beat(5000f, 5600f), Beat(SIT, 7100f), Beat(7300f, 8200f), Beat(CHART, 9200f), Beat(9300f, 10500f), Beat(10600f, 11900f),
        Beat(BEACH, 14300f), Beat(EDGE, 17000f), Beat(BACK, 19500f), Beat(20100f, 21000f), Beat(22600f, 23100f), Beat(24000f, 25800f), Beat(TITLE, 30000f),
    )
    val cues = listOf(
        Cue(0, 5000f, 6400f), Cue(1, 9300f, 12300f), Cue(2, 12700f, 15400f), Cue(3, 16500f, 18250f), Cue(4, 20300f, 22700f), Cue(5, 24700f, FLING),
    )

    fun cueAt(t: Float): Cue? = cues.firstOrNull { t >= it.from && t < it.to }
    /** Where a tap goes: the next beat, or null for the end. */
    fun after(t: Float): Float? = beats.firstOrNull { it.at > t }?.at
    fun stillAt(t: Float): Float = beats.last { it.at <= t }.still
}

/** Plays the opening. A tap moves on to the next moment and Skip leaves it; either way [onEnd] is called once. */
@Composable
fun OpeningCutscene(onEnd: () -> Unit) {
    val moving = remember { ValueAnimator.areAnimatorsEnabled() }
    var time by rememberSaveable { mutableFloatStateOf(0f) }
    val end by rememberUpdatedState(onEnd)
    val lines = remember { Story.of(Campaign.chapter1.battles.first()).opening }
    val ctx = LocalContext.current
    val info = remember { StripArt.info(ctx, 1) }
    val strip = remember { StripArt.doc(ctx, 1) }
    val logo = painterResource(R.drawable.logo_starwright)
    val gfx = remember { Gfx() }
    val walk = remember { WrenRig.ensure(); loopSource(CLIPS.getValue("composed")) }
    LaunchedEffect(Unit) {
        var last = withFrameMillis { it }
        // A long gap (the app was away) doesn't count, so the scene waits for the player.
        while (time < OpeningCut.END) withFrameMillis { time += (it - last).coerceIn(0L, 60L); last = it }
        end()
    }
    val cue by remember { derivedStateOf { OpeningCut.cueAt(time) } }
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Next") { OpeningCut.after(time)?.let { time = it } ?: run { time = OpeningCut.END } },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = time.coerceAtMost(OpeningCut.END - 1)
            OpeningFrame(this, if (moving) t else OpeningCut.stillAt(t), gfx, info, strip, logo, walk).draw()
        }
        // Shade behind the words, which can fall across the pale chart on a short screen.
        if (cue != null) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(190.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Palette.Night.copy(alpha = 0.85f)))))
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Text(
                cue?.let { lines[it.line].text }.orEmpty(),
                color = Palette.GoldPale, fontFamily = Fonts.body, fontSize = 23.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                style = androidx.compose.ui.text.TextStyle(shadow = Shadow(Palette.Night, Offset(0f, 3f), 14f)),
                modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 28.dp).padding(bottom = 24.dp).heightIn(min = 76.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            Text(
                "Skip ››", color = Palette.Mist, fontFamily = Fonts.body, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(24.dp)).background(Palette.Night.copy(alpha = 0.55f))
                    .clickable(onClickLabel = "Skip the opening") { time = OpeningCut.END }.padding(horizontal = 18.dp, vertical = 14.dp),
            )
        }
    }
}

/** One frame of the opening at [t]. Each shot has a 360 by 520 heart that every screen shows, and spills past it. */
private class OpeningFrame(val d: DrawScope, val t: Float, val g: Gfx, val info: StripInfo?, val strip: SvgDoc?, val logo: Painter, val wren: Source) {
    val w = d.size.width; val h = d.size.height
    val unit = min(w / 360f, h / 520f)

    fun draw() = with(d) {
        drawIntoCanvas { c ->
            g.on(c.nativeCanvas)
            when {
                t < OpeningCut.CHART -> bed()
                t < OpeningCut.BEACH -> chartStage()
                t < OpeningCut.EDGE -> stage(180f, 320f, 1.04f - 0.04f * ramp(t, OpeningCut.BEACH, OpeningCut.EDGE)) { beach() }
                t < OpeningCut.TITLE -> bed()
            }
        }
        if (t >= OpeningCut.TITLE) title()
        if (t >= OpeningCut.FLING) fling()
        // In from black, and out to the black the first title card opens on.
        val dark = max(1 - ramp(t, 0f, 700f), ramp(t, OpeningCut.END - 500, OpeningCut.END - 60))
        if (dark > 0f) drawRect(Color.Black.copy(alpha = dark))
    }

    private fun stage(cx: Float, cy: Float, zoom: Float, block: Gfx.() -> Unit) {
        g.save(); g.translate(w / 2, h / 2); g.scale(unit * zoom); g.translate(-cx, -cy); g.block(); g.restore()
    }

    // ---- the bedroom ---------------------------------------------------------------------------

    private class View(val at: Float, val x: Float, val y: Float, val zoom: Float)

    private fun bed() {
        val s = state(); val v = camera()
        stage(v.x, v.y, v.zoom) { drawRoom(s); drawWren(s); drawStool(s.chartHere) }
    }

    private fun state(): BedroomState {
        val c = OpeningCut
        return when {
            t < c.SIT -> {
                val awake = t >= 5000f
                BedroomState(
                    t, eyes = if (!awake) "closed" else if (t < 5350f) "wince" else "open", mouth = if (!awake) "soft" else if (t < 5700f) "o" else "flat", look = if (t > 5700f) -0.8f else 0f,
                    peck = if (t < 4000f) 0.12f + 0.12f * sin(t * 0.004f) else 1 - ramp(t, 5700f, 6000f), pull = Ease.o(ramp(t, 4500f, 4900f)) * (1 - ramp(t, 5700f, 6000f)),
                )
            }
            t < c.CHART -> BedroomState(t, BedPose.SITTING, eyes = "wide", mouth = if (t < 7300f) "flat" else "o", look = -1f, tilt = -0.08f, flown = ramp(t, c.SIT, c.SIT + 700))
            t < c.BACK -> {
                val sag = Ease.s(ramp(t, 15900f, 16400f))
                BedroomState(t, BedPose.EDGE, eyes = if (t < 16300f) "calm" else "squint", mouth = "flat", tilt = 0.16f * sag, look = 0.1f, flown = 1f, chartHere = false)
            }
            else -> {
                val eyes = when { t < 18900f -> "calm"; t < 20100f -> "closed"; t < 22600f -> "one"; else -> "calm" }
                // Along the window from one side to the other, looking for anything at all.
                val look = if (t < 20100f) 0f else if (t < 22600f) -0.7f else -1f + 0.5f * sin(ramp(t, 22600f, 24000f) * 6.28f)
                BedroomState(t, BedPose.LYING, eyes, if (t < 24000f) "flat" else "wince", look, covered = Ease.o(ramp(t, 24000f, 24450f)), flown = 1f, chartHere = false)
            }
        }
    }

    private fun camera(): View {
        val face = V(280f, 392f); val vine = Bedroom.alongVine(Ease.s(ramp(t, 1800f, 3500f)))
        val pot = Bedroom.alongVine(0f)
        val wide = View(0f, 180f, 320f, 1f)
        fun mix(a: View, b: View, u: Float) = View(0f, lerp(a.x, b.x, u), lerp(a.y, b.y, u), lerp(a.zoom, b.zoom, u))
        return when {
            t < 1800f -> mix(wide, View(0f, pot.x + 4, pot.y + 12, 2.5f), Ease.io(ramp(t, 900f, 1800f)))
            t < 3700f -> View(0f, vine.x + 4 * (1 - ramp(t, 1800f, 3500f)), vine.y + 12, 2.5f)
            t < 5000f -> mix(View(0f, 283f, 392f, 2.5f), View(0f, 165f, 275f, 1.75f), Ease.io(ramp(t, 3700f, 4150f)))
            t < OpeningCut.SIT -> View(0f, face.x - 20, face.y, 2.1f)
            t < OpeningCut.CHART -> mix(View(0f, 200f, 335f, 1.35f), View(0f, 150f, 190f, 1.7f), Ease.io(ramp(t, 7200f, 8000f)))
            t < OpeningCut.BACK -> View(0f, 196f, 420f, 1.25f)
            // The very first picture again.
            t < 20000f -> wide
            t < 22600f -> mix(wide, View(0f, face.x - 25, face.y, 2.1f), Ease.io(ramp(t, 20000f, 20350f)))
            t < 24000f -> { val u = ramp(t, 22600f, 23900f); mix(View(0f, 108f, 150f, 2.5f), View(0f, 168f, 140f, 2.5f), Ease.s(u)) }
            else -> mix(View(0f, 220f, 385f, 1.5f), View(0f, 220f, 385f, 1.6f), ramp(t, 24000f, OpeningCut.FLING))
        }
    }

    // ---- the chart -------------------------------------------------------------------------------

    /** The chart, kept clear of the words below it: on wide screens it sits higher, and shrinks if it has to. */
    private fun chartStage() {
        val high = h / unit; val words = 124f * d.density / unit
        val fit = min(1f, (high - words - 24f) / 416f)
        val zoom = fit * (1f + 0.04f * ramp(t, OpeningCut.CHART, OpeningCut.BEACH))
        stage(180f, max(320f, 518f - (high / 2 - words - 8f) / (fit * 1.04f)), zoom) { chart() }
    }

    private fun Gfx.chart() {
        rect(-900f, -900f, 2200f, 2600f, 0xFF231B3A.toInt())
        save(); alpha *= 0.4f; patches(-856f, -420f, 2072f, 1480f, 74f); restore()
        rect(-900f, -900f, 2200f, 2600f, 0x66140E2B)
        val open = Ease.b(ramp(t, 10600f, 11000f))
        // The top panel, three stars on it joined in ink; then the one folded under it.
        panel(118f, 0f)
        if (open > 0f) { save(); translate(0f, 318f); scale(1f, open); translate(0f, -318f); panel(318f, 1f); restore() }
        val low = 318f + 200f * open.coerceAtMost(1f)
        for (side in intArrayOf(-1, 1)) {
            val x = 180f + side * 158f; val y = low - 26 + 2 * sin(t * 0.002f + side)
            val a = begin(); a.moveTo(x + side * 570, y + 730); a.lineTo(x + side * 90, y + 130); a.quadTo(x + side * 34, y + 60, x + side * 3, y + 12); stroke(a, WC.hood, 40f); stroke(a, WC.robe, 36f)
            fill(circle(x, y, 19f), WC.skin); fill(ellipse(x - side * 11, y - 9, 7f, 9f), WC.skin); stroke(Path().apply { moveTo(x - side * 15, y - 2); quadTo(x - side * 9, y + 2, x - side * 4, y) }, 0xFFD9A988.toInt(), 1.6f)
        }
    }

    private fun Gfx.panel(top: Float, second: Float) {
        val sheet = Path(rrect(24f, top, 312f, 200f, 4f))
        fill(sheet, linear(0f, top, 0f, top + 200, 0f to 0xFFF6E8C4.toInt(), 0.86f to 0xFFEAD8AC.toInt(), 1f to 0xFFCDB887.toInt())); stroke(sheet, 0xFFB39A66.toInt(), 1.6f)
        rect(180f, top, 1.2f, 200f, 0x55A08752)
        stroke(rrect(33f, top + 9, 294f, 182f, 3f), 0x889C8250.toInt(), 1.2f)
        val stars = if (second == 0f) listOf(V(82f, 196f), V(180f, 176f), V(280f, 200f)) else listOf(V(70f, 372f), V(136f, 410f), V(212f, 372f), V(286f, 420f))
        val ink = 0xFF43386B.toInt()
        val p = begin(); stars.forEachIndexed { i, v -> if (i == 0) p.moveTo(v.x, v.y) else p.lineTo(v.x, v.y) }; stroke(p, rgba(ink, 0.75f), 2f)
        stars.forEach { v ->
            fill(star4(v.x, v.y, 15f, 5.4f, 0f), ink); fill(circle(v.x, v.y, 2.6f), 0xFFF6E8C4.toInt())
            // The little space for its name, with nothing in it.
            val box = rrect(v.x - 32, v.y + 24, 64f, 19f, 3f); fill(box, 0xFFFFF8E2.toInt()); stroke(box, rgba(ink, 0.55f), 1.2f)
        }
    }

    // ---- the beach -------------------------------------------------------------------------------

    private fun Gfx.beach() {
        rect(-900f, -900f, 2200f, 720f, 0xFF1B2050.toInt()); sky(-900f, -160f, 2200f, 340f)
        fill(begin().apply { addRect(-900f, 180f, 1300f, 460f, Path.Direction.CW) }, linear(0f, 180f, 0f, 420f, 0f to 0xFF8C6390.toInt(), 0.25f to 0xFF44508F.toInt(), 1f to 0xFF3F5297.toInt()))
        for (i in 0 until 30) { val y = 188f + i * i * 0.22f; rect(-300f + hash(i, 3) * 900 + 8 * sin(t * 0.001f + i), y, 24f + i * 1.6f, 1.2f + i * 0.05f, rgba(0xFFBFC4EE.toInt(), 0.4f)) }
        val inn = 0.5f - 0.5f * kotlin.math.cos((t - OpeningCut.BEACH) / 1600f * 3.14f)
        fun edge(x: Float, back: Float) = 372f + 44 * inn - back + 9 * sin(x * 0.021f + 1.2f) + 5 * sin(x * 0.053f + t * 0.0012f)
        fun foam(back: Float) = Path().apply { for (i in 0..176) { val x = -900f + i * 12.5f; if (i == 0) moveTo(x, edge(x, back)) else lineTo(x, edge(x, back)) } }
        rect(-900f, 330f, 2200f, 1300f, 0xFF9A7288.toInt())
        fill(begin().apply { addRect(-900f, 400f, 1300f, 1500f, Path.Direction.CW) }, linear(0f, 400f, 0f, 700f, 0f to 0x00000000, 1f to 0xAA2B2148.toInt()))
        // Wet sand, then water, then foam.
        val wet = Path(); wet.moveTo(-900f, 330f); for (i in 0..88) { val x = -900f + i * 25; wet.lineTo(x, 444f + 9 * sin(x * 0.021f + 1.2f)) }; wet.lineTo(1300f, 330f); wet.close(); fill(wet, 0xFF6E5580.toInt())
        fill(foam(0f).apply { lineTo(1300f, 300f); lineTo(-900f, 300f); close() }, linear(0f, 180f, 0f, 420f, 0f to 0xFF8C6390.toInt(), 0.25f to 0xFF44508F.toInt(), 1f to 0xFF3F5297.toInt())); stroke(foam(0f), 0xFFF1EDFF.toInt(), 7f); stroke(foam(15f), rgba(0xFFD6D6F7.toInt(), 0.55f), 3f)
        // Starlight: some already stranded on the sand, some still riding in.
        for (i in 0 until 26) {
            val x = -230f + 820f * hash(i, 11); val stranded = i % 3 != 0
            val y = if (stranded) 432f + 105f * hash(i, 12) else edge(x, 18 + 60 * hash(i, 13)); val r = 8f + 9 * hash(i, 14)
            val tw = 0.55f + 0.45f * sin(t * 0.004f + i * 2.1f); val rot = hash(i, 15) * 2 + if (stranded) 0f else 0.25f * sin(t * 0.002f + i)
            glow(x, y, r * 3.4f, WC.gold, 0.5f * tw)
            // Broken bits: a point or two of a star, not a whole one.
            save(); translate(x, y); rotate(rot)
            val p = begin(); p.moveTo(0f, -r * 1.3f); p.lineTo(r * 0.38f, -r * 0.2f); p.lineTo(r * (0.5f + 0.7f * hash(i, 16)), r * 0.12f); p.lineTo(0f, r * 0.45f); p.lineTo(-r * 0.4f, 0f); p.close()
            fill(p, WC.gold); val q = begin(); q.moveTo(0f, -r * 1.1f); q.lineTo(r * 0.2f, -r * 0.1f); q.lineTo(-r * 0.2f, 0f); q.close(); fill(q, WC.goldPale); restore()
        }
    }

    // ---- the quilt, and the title ------------------------------------------------------------------

    /** The quilt thrown at us: it fills the screen, then drops away. */
    private fun DrawScope.fling() {
        val u = ramp(t, OpeningCut.FLING, OpeningCut.TITLE); val off = Ease.i(ramp(t, OpeningCut.TITLE, OpeningCut.TITLE + 480))
        if (off >= 1f) return
        val big = max(w, h) * 1.6f; val k = lerp(0.12f, 1f, Ease.i(u))
        drawIntoCanvas { c ->
            g.on(c.nativeCanvas); g.save(); g.translate(w / 2, lerp(h * 0.62f, h / 2, u) + off * h * 1.5f); g.rotate(lerp(-0.9f, 0.1f, u) + off * 0.5f); g.scale(k)
            g.patches(-big / 2, -big / 2, big, big, big / 9); g.restore()
        }
    }

    private fun DrawScope.title() {
        val since = t - OpeningCut.TITLE
        drawIntoCanvas { c ->
            g.on(c.nativeCanvas); val n = c.nativeCanvas
            if (info != null && strip != null) {
                // The shore along the bottom, its sky carried on up to the top of the screen.
                val high = max(h * 0.5f, w * 0.5f)
                g.fill(g.begin().apply { addRect(0f, 0f, w, h - high + 4, Path.Direction.CW) }, SKY)
                val cam = StripArt.camera(info, w, high, 190f + 26f * ramp(since, 0f, 3300f)).let { StripArt.Camera(it.scale, it.tx, it.ty + h - high) }
                StripArt.draw(n, strip, cam, t, StripArt.tokens(info, 0f))
                val s = cam.scale * 0.42f
                WrenRig.draw(g, w * 0.3f, cam.toScreenY(info.groundY), s, wren, t, 200f)
            }
        }
        val p = Ease.b(ramp(since, 500f, 1050f)); val a = ramp(since, 500f, 800f)
        if (a <= 0f) return
        val lw = min(w * 0.86f, h * 0.9f); val lh = lw * 290f / 780f
        withTransform({ translate((w - lw) / 2, h * 0.28f - lh / 2 - (1 - p) * h * 0.06f) }) { with(logo) { draw(Size(lw, lh), alpha = a) } }
    }

    private companion object { const val SKY = 0xFF10163A.toInt() }
}
