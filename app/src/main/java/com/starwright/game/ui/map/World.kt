package com.starwright.game.ui.map

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Chapter
import com.starwright.game.ui.art.svg.*
import com.starwright.game.ui.art.wren.WrenFigure
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Exported world coordinates. Successive 150-unit bands alternate sides of the road.
internal fun nodeY(n: Int) = 4748 - 150 * (n - 1)
private fun nodeX(n: Int) = if (n % 2 == 1) 104 else 286
private fun wrenX(n: Int) = if (n % 2 == 1) 158 else 232

@Composable
private fun layer(name: String): SvgDoc? {
    val context = LocalContext.current
    return key(name) {
        produceState<SvgDoc?>(null) {
            value = withContext(Dispatchers.IO) { SvgArt.load(context, "map/$name.svg") }
        }
    }.value
}

@Composable
internal fun World(
    current: Int, relit: Set<Int>, reveal: Int?, top: () -> Float, height: Float,
    scale: Float, onRevealed: () -> Unit,
) {
    val finished = 30 in relit
    val previous = reveal ?: current
    val sky = layer("sky")
    val fog = if (!finished || reveal != null) layer("fog") else null
    val visible by remember(current, height) {
        derivedStateOf {
            (current downTo 1).filter { nodeY(it).toFloat() in (top() - 440f)..(top() + height + 320f) }
        }
    }
    val regions = visible.map { it to layer("region_$it") }
    val progress = remember { Animatable(if (reveal == null) 1f else 0f) }
    val ready = sky != null && (fog != null || finished && reveal == null) && regions.all { it.second != null }
    LaunchedEffect(ready) {
        if (ready && reveal != null) {
            progress.animateTo(1f, tween(1800, easing = androidx.compose.animation.core.LinearEasing))
            onRevealed()
        }
    }
    fun phase(duration: Int) = FastOutSlowInEasing.transform((progress.value * 1800 / duration).coerceAtMost(1f))
    val clock = com.starwright.game.ui.art.rememberFrameClock()
    Canvas(Modifier.fillMaxSize()) {
        val now = clock.value
        val canvas = drawContext.canvas.nativeCanvas
        val unit = scale.dp.toPx()
        val save = canvas.save()
        canvas.translate(size.width / 2 - 455 * unit, -top() * unit)
        canvas.scale(unit, unit)
        val light = phase(1600)
        val dawn = if (finished) light else 0f
        sky?.let { SvgArt.draw(canvas, it, now, Tokens { if (it == "dawn") dawn else 1f }) }
        for ((n, doc) in regions) {
            if (doc == null) continue
            val full = if (n !in relit) 0f else if (n == reveal) light else 1f
            val y = nodeY(n) - 168f
            canvas.translate(0f, y)
            SvgArt.draw(canvas, doc, now, Tokens {
                when (it) {
                    "full", "run" -> full
                    "dark" -> 1f - full
                    "veil" -> .42f * (1f - full)
                    "next" -> if (n < current) 1f else 0f
                    else -> 1f
                }
            })
            canvas.translate(0f, -y)
        }
        if (fog != null && dawn < 1f) {
            val edge = nodeY(previous) - 44 + (nodeY(current) - nodeY(previous)) * phase(1800)
            canvas.translate(0f, edge - 5220)
            SvgArt.draw(canvas, fog, now, alpha = 1f - dawn)
        }
        canvas.restoreToCount(save)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.offset {
            val t = phase(1400)
            val x = wrenX(previous) + (wrenX(current) - wrenX(previous)) * t
            val y = nodeY(previous) + (nodeY(current) - nodeY(previous)) * t
            androidx.compose.ui.unit.IntOffset(((x - 195) * scale).dp.roundToPx(), ((y - top() + 26) * scale).dp.roundToPx() - 59.dp.roundToPx())
        }.size(48.dp, 64.dp), contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.size(46.dp, 10.dp).background(Palette.Teal.copy(alpha = .65f), CircleShape))
            WrenFigure(Modifier.fillMaxSize())
        }
    }
}

@Composable
internal fun BoxScope.Marker(chapter: Chapter, locked: Boolean, lit: Boolean, mastered: Boolean, scale: Float, pick: () -> Unit) {
    val n = chapter.number
    val rim = when {
        locked -> Color(0xFF565C90)
        lit -> Color(0xFF8BE9A8)
        else -> Color(0xFFFFF4D6)
    }
    val fill = when {
        locked -> Color(0xFF20264B)
        lit -> Color(0xFF151B3D)
        else -> Palette.Gold
    }
    val diameter = if (locked) 56.dp else 52.dp
    Column(
        Modifier.align(Alignment.TopCenter).offset(((nodeX(n) - 195) * scale).dp, (nodeY(n) * scale).dp - diameter / 2)
            .width((198 * scale).dp).clickable(onClick = pick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
            Box(Modifier.offset(y = 4.dp).fillMaxSize().background(if (lit || locked) Palette.Night else Color(0xFFA8782A), CircleShape))
            Box(Modifier.fillMaxSize().background(fill, CircleShape).border(3.dp, rim, CircleShape), contentAlignment = Alignment.Center) {
                Text(if (locked) "?" else "$n", fontFamily = Fonts.heading, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = if (locked) Palette.Mist else if (lit) rim else Palette.Ink)
            }
            if (mastered && lit) Text("◆", Modifier.align(Alignment.TopEnd).offset(5.dp, (-6).dp), color = Color(0xFFC7A8FF), fontSize = 20.sp)
        }
        if (!locked) {
            Spacer(Modifier.height(7.dp))
            Column(Modifier.background(Color(0xD10B1026), RoundedCornerShape(14.dp)).padding(horizontal = 9.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(chapter.title, color = Palette.GoldPale, textAlign = TextAlign.Center, fontFamily = Fonts.heading,
                    fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 17.sp)
                chapter.theme?.let { Text(it.label, color = Color(0xFFFF9AA5), fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 14.sp) }
            }
        }
    }
}
