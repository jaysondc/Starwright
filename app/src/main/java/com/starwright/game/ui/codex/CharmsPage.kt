package com.starwright.game.ui.codex

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Charm
import com.starwright.game.logic.Charms
import com.starwright.game.logic.Loadout
import com.starwright.game.ui.art.wren.WrenFigure
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.sin

/** Charms Wren can wear, in the order the page lists them: an upgraded charm shows as its upgrade only. */
internal fun shownCharms(loadout: Loadout) = Charms.campaignGear.filter { c -> Charms.upgrades[c]?.let { it !in loadout.owned } ?: true }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CharmsPage(loadout: Loadout, progress: com.starwright.game.logic.ExpeditionProgress, onBack: () -> Unit, onHelp: () -> Unit) {
    var sel by remember { mutableStateOf<Charm?>(null) }
    var filter by remember { mutableStateOf<CharmTag?>(null) }
    val all = shownCharms(loadout)
    val owned = all.filter { it in loadout.owned && (filter == null || CharmArt.of(it).tag == filter) }
    val out = all.filter { it !in loadout.owned && (filter == null || CharmArt.of(it).tag == filter) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CodexHeader("Charms", "${all.count { it in loadout.owned }} of ${all.size} found · equip at the tent", onBack, onHelp)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 84.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                full {
                    Cord(loadout.equipped, 2, progress.mastered.size, progress.capacity.enhancedSlots) { sel = it }
                }
                full {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Label("LAST SETUP · ◆ ${progress.mastered.size} MASTERED")
                        Text("Three diamonds upgrade the left slot. Ten upgrade both. Each adds one charm level. Companions travel separately.", color = Palette.Mist, fontSize = 13.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            loadout.equipped.forEachIndexed { index, c ->
                                val level = c.baseLevel + if (index < progress.capacity.enhancedSlots) 1 else 0
                                WearChip(CharmArt.of(c).ink, "${c.label} · Lv. $level", Palette.Gold, Palette.GoldPale, dashed = false) }
                            repeat((2 - loadout.equipped.size).coerceAtLeast(0)) { WearChip("M12 5v14 M5 12h14", "Empty slot", Palette.Mist, Palette.Mist, dashed = true) }
                        }
                    }
                }
                full {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip("All", Palette.GoldPale, filter == null) { filter = null }
                        CharmTag.entries.forEach { t -> FilterChip(t.label, t.color, filter == t) { filter = t } }
                    }
                }
                full { Row { Label("IN YOUR SATCHEL", Modifier.weight(1f)); Label("${owned.size} of ${all.count { it in loadout.owned }}") } }
                items(owned) { c -> MedallionCell(c, true, c in loadout.equipped, grows = Charms.upgrades[c]?.let { it !in loadout.owned } ?: false, upgraded = c.baseLevel > 1) { sel = c } }
                if (out.isNotEmpty()) {
                    full { Row { Label("STILL OUT THERE", Modifier.weight(1f)); Label(out.size.toString()) } }
                    items(out) { c -> MedallionCell(c, false, worn = false, grows = false) { sel = c } }
                }
            }
        }

        val s = sel
        if (s != null) CharmSheet(s, loadout) { sel = null }
    }
}

private fun LazyGridScope.full(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
internal fun Label(text: String, modifier: Modifier = Modifier) =
    Text(text, color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp, modifier = modifier)

/** Wren's cord: her figure on the left and open slots hanging from a sagging cord. */
@Composable
internal fun Cord(worn: List<Charm>, slots: Int = Loadout.SLOTS, diamonds: Int = 0, upgraded: Int = 0, onSlot: (Charm) -> Unit) {
    val pulse by rememberInfiniteTransition(label = "cord").animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "p")
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(200.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF151B3D), Color(0xFF1D2552))), RoundedCornerShape(18.dp))
            .border(1.dp, Palette.Mist.copy(alpha = 0.15f), RoundedCornerShape(18.dp)),
    ) {
        val w = maxWidth
        val k = w.value / 358f
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 358f
            listOf(40f to 24f, 120f to 50f, 210f to 20f, 280f to 60f, 340f to 30f, 180f to 80f).forEachIndexed { i, (x, y) ->
                drawCircle(Palette.GoldPale.copy(alpha = 0.3f + 0.5f * ((i * 37 % 10) / 10f)), radius = 1.2f * u, center = Offset(x * u, y * u))
            }
            val cord = Path().apply { moveTo(104 * u, 70 * u); quadraticTo(200 * u, 112 * u, 345 * u, 64 * u) }
            val thread = when {
                diamonds >= 30 -> Color(0xFFFFAC85)
                diamonds >= 20 -> Palette.Mint
                diamonds >= 15 -> Color(0xFFE4F2FF)
                diamonds >= 5 -> Palette.Gold
                else -> Color(0xFFCFD6E6)
            }
            drawPath(cord, thread, style = Stroke((if (diamonds >= 5) 3f else 1.6f) * u))
            if (diamonds >= 8) repeat(5) { i ->
                val x = (160 + 31 * i) * u
                val y = (48 - (2 - kotlin.math.abs(i - 2)) * 5) * u
                drawLine(thread, Offset(x, y - 6*u), Offset(x, y + 6*u), 2*u)
                drawLine(thread, Offset(x - 4*u, y), Offset(x + 4*u, y), 2*u)
            }
            listOf(160f to 86f, 250f to 84f, 320f to 70f).forEach { (x, y) -> drawCircle(Palette.Gold.copy(alpha = 0.6f), radius = 1.6f * u, center = Offset(x * u, y * u)) }
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Palette.Dusk.copy(alpha = 0.5f))), topLeft = Offset(0f, size.height * 0.7f))
        }
        Text("ON WREN'S CORD", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp, modifier = Modifier.padding(start = 14.dp, top = 12.dp))
        Text("${worn.size} / $slots", color = Palette.Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 12.dp))
        WrenFigure(Modifier.offset(x = 6.dp, y = 50.dp).size(96.dp, 140.dp))
        val anchors = when (slots) {
            1 -> listOf(Triple(225f, 89f, .5f))
            2 -> listOf(Triple(177f, 88f, 0f), Triple(276f, 82f, 1f))
            else -> listOf(Triple(150f, 84f, 0f), Triple(228f, 89f, 0.5f), Triple(304f, 76f, 1f))
        }
        anchors.forEachIndexed { i, (x, y, d) ->
            val c = worn.getOrNull(i)
            val sway = sin((pulse + d) * 3.14f) * 2f
            Column(
                Modifier.offset(x = (x * k - 32).dp, y = (y * k - 2).dp).width(64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.size(64.dp, 16.dp)) {
                    drawCircle(Color(0xFFCFD6E6), radius = 3.dp.toPx(), center = Offset(size.width / 2, 3.5f.dp.toPx()), style = Stroke(1.6f.dp.toPx()))
                    drawLine(Color(0xFFCFD6E6), Offset(size.width / 2, 6.5f.dp.toPx()), Offset(size.width / 2, size.height), 1.6f.dp.toPx())
                }
                Box(
                    Modifier.size(64.dp).offset(x = sway.dp)
                        .then(if (i < upgraded) Modifier.border(2.dp, Palette.Mint, CircleShape) else Modifier)
                        .then(if (c == null) Modifier.border(2.dp, Palette.Mist.copy(alpha = 0.5f), CircleShape) else Modifier)
                        .clickable(enabled = c != null) { c?.let(onSlot) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (c != null) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawMedallion(c, true)
                        }
                    } else Text("+", color = Palette.Mist, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
internal fun WearChip(icon: String, text: String, iconColor: Color, ink: Color, dashed: Boolean) {
    Row(
        Modifier.height(30.dp)
            .background(Palette.NightHigh, RoundedCornerShape(15.dp))
            .then(if (dashed) Modifier.dashedPill(Palette.Mist.copy(alpha = 0.45f)) else Modifier.border(1.dp, Palette.Gold.copy(alpha = 0.4f), RoundedCornerShape(15.dp)))
            .padding(start = 7.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon24(icon, iconColor, 18.dp, 2f)
        Spacer(Modifier.width(6.dp))
        Text(text, color = ink, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

private fun Modifier.dashedPill(color: Color) = this.drawBehind {
    drawRoundRect(
        color, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2),
        style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
    )
}

/** A 24-unit line icon. */
@Composable
internal fun Icon24(d: String, color: Color, size: Dp, stroke: Float = 1.8f, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, pivot = Offset.Zero) {
            drawPath(medallionPath(d), color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
internal fun FilterChip(label: String, dot: Color, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.height(36.dp)
            .background(if (on) Palette.Gold else Palette.NightHigh, RoundedCornerShape(18.dp))
            .border(1.dp, if (on) Palette.Gold else Palette.Mist.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(if (on) Palette.Ink else dot, CircleShape))
        Spacer(Modifier.width(7.dp))
        Text(label, color = if (on) Palette.Ink else Palette.GoldPale, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** One medallion with its name; worn ones carry a check, ones that grow into an upgrade an arrow. */
@Composable
internal fun MedallionCell(charm: Charm, owned: Boolean, worn: Boolean, grows: Boolean, upgraded: Boolean = false, interaction: Modifier? = null, onClick: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().then(interaction ?: Modifier.clickable(onClick = onClick)), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(60.dp)) { drawMedallion(charm, owned) }
            // An upgrade sits in its base's cell: the tag says it grew, so the base never takes a second cell.
            if (upgraded) Text("↑ Lv ${charm.baseLevel}", color = Palette.Ink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.TopCenter).offset(y = (-4).dp).background(Palette.Mint, RoundedCornerShape(8.dp)).padding(horizontal = 6.dp))
            if (worn) Badge(Palette.Mint, Modifier.align(Alignment.TopEnd)) { drawPath(Path().apply { moveTo(2.5f, 6.2f); lineTo(5f, 8.6f); lineTo(9.5f, 3.6f) }, Palette.Ink, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            if (grows) Badge(Palette.Gold, Modifier.align(Alignment.BottomStart)) { drawPath(Path().apply { moveTo(6f, 10f); lineTo(6f, 2.5f); moveTo(2.8f, 5.6f); lineTo(6f, 2.4f); lineTo(9.2f, 5.6f) }, Palette.Ink, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
        Spacer(Modifier.height(4.dp))
        Text(if (owned) charm.label else "Not found", color = if (owned) Palette.GoldPale else Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 14.sp, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun Badge(bg: Color, modifier: Modifier, icon: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    Box(modifier.size(22.dp).background(Palette.Night, CircleShape).padding(2.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(12.dp)) { scale(size.width / 12f, size.height / 12f, pivot = Offset.Zero) { icon() } }
    }
}

/** A charm's page, rising from the bottom. */
@Composable
private fun CharmSheet(charm: Charm, loadout: Loadout, onClose: () -> Unit) {
    val look = CharmArt.of(charm)
    val has = charm in loadout.owned
    val worn = charm in loadout.equipped
    val up = Charms.upgrades[charm]?.takeIf { has && it !in loadout.owned }
    Box(Modifier.fillMaxSize().background(Palette.Night.copy(alpha = 0.6f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)) {
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Palette.NightHigh, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .border(1.5.dp, Palette.Gold.copy(alpha = 0.55f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).background(Palette.Mist.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(84.dp)) { drawMedallion(charm, has) }
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (has) charm.label else "Unknown charm", fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = Palette.GoldPale, lineHeight = 25.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SheetTag(if (has) look.tag.label else "Unknown", if (has) look.tag.color else Palette.Mist, bordered = true)
                        SheetTag(if (has) look.rim.label else "Not found yet", Palette.Mist, dot = if (has) look.rim.color else Color(0xFF565C90))
                    }
                    Text(if (worn) "On Wren's cord" else if (has) "In your satchel" else "Still out there", color = if (worn) Palette.Mint else Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Column(Modifier.fillMaxWidth().background(Palette.Night, RoundedCornerShape(14.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("WHAT IT DOES", color = Palette.Mist, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
                Text(if (has) highlightNumbers(charm.description) else buildAnnotatedString { append("Only its outline shows. Find it to learn what it does.") },
                    color = if (has) Palette.GoldPale else Palette.Mist, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 20.sp)
            }
            if (has && charm.flavor.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon24("M4 12.5 12 4.5h7.5V12l-8 8Z M15.5 8.5h.01", Palette.Brass, 18.dp)
                Spacer(Modifier.width(8.dp))
                Text("“${charm.flavor}”", color = Palette.Ivory, fontStyle = FontStyle.Italic, fontSize = 17.sp, lineHeight = 21.sp)
            }
            Row {
                Text(if (has) "Found  " else "Look  ", color = Palette.GoldPale, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (has) charm.earnedBy else look.hint, color = Palette.Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp)
            }
            if (up != null) Row(
                Modifier.fillMaxWidth().border(1.dp, Palette.Gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(38.dp)) { drawMedallion(charm, true) }
                Text("  →  ", color = Palette.Gold, fontWeight = FontWeight.Black)
                Canvas(Modifier.size(38.dp)) { drawMedallion(up, true) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("GROWS INTO", color = Palette.Gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                    Text(buildAnnotatedString {
                        append(up.label + "  ")
                        withStyle(SpanStyle(color = Palette.Gold, fontSize = 12.sp)) { append("Lv. 2") }
                    }, color = Palette.GoldPale, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(up.earnedBy, color = Palette.Mist, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            val label = if (has) "Equip at the tent · Close" else "Not found yet"
            Box(
                Modifier.fillMaxWidth().height(52.dp)
                    .background(when { !has -> Palette.Dusk; worn -> Color.Transparent; else -> Palette.Gold }, RoundedCornerShape(26.dp))
                    .border(1.5.dp, when { !has -> Palette.Dusk; worn -> Palette.Mist.copy(alpha = 0.5f); else -> Palette.Gold }, RoundedCornerShape(26.dp))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = when { !has -> Color(0xFF9298C2); worn -> Palette.GoldPale; else -> Palette.Ink }, fontFamily = Fonts.heading, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        }
    }
}

/** A charm's effect with its numbers picked out in gold. */
private fun highlightNumbers(text: String) = buildAnnotatedString {
    val re = Regex("[+−-]?\\d+%?( (less|more|HP|letters?|in \\d+))?")
    var at = 0
    re.findAll(text).forEach { m ->
        append(text.substring(at, m.range.first))
        withStyle(SpanStyle(color = Palette.Gold)) { append(m.value) }
        at = m.range.last + 1
    }
    append(text.substring(at))
}

@Composable
private fun SheetTag(text: String, color: Color, bordered: Boolean = false, dot: Color? = null) {
    Row(
        Modifier.height(24.dp).background(Palette.Night, RoundedCornerShape(12.dp))
            .then(if (bordered) Modifier.border(1.dp, color, RoundedCornerShape(12.dp)) else Modifier).padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) { Box(Modifier.size(8.dp).background(dot, CircleShape)); Spacer(Modifier.width(5.dp)) }
        Text(text, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
