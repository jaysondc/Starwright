package com.starwright.game.ui.battle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Tile
import com.starwright.game.ui.ChartActions
import com.starwright.game.ui.ChartDialog
import com.starwright.game.ui.ChartEyebrow
import com.starwright.game.ui.ChartToggle
import com.starwright.game.ui.ChartWell
import com.starwright.game.ui.art.starPath
import com.starwright.game.ui.theme.Fonts
import com.starwright.game.ui.theme.Palette
import kotlin.math.roundToInt

enum class TileMotion(val label: String) { FULL("Full"), CALM("Calm"), STILL("Still") }

data class TileSettings(
    val opacity: Int = 84,
    val diameter: Int = 58,
    val motion: TileMotion = TileMotion.FULL,
    /** How long battle numbers and status words stay up (see [Pacing]). */
    val speed: BattleSpeed = BattleSpeed.RELAXED,
    /** The game's own vibration: words, casts, hits and hazards (see [HitHaptics]). */
    val vibration: Boolean = true,
    /** Enemies hit harder while Wren keeps winning with health to spare (see [com.starwright.game.logic.AdaptiveDamage]). */
    val adaptive: Boolean = true,
    /** Accept the words in `modern.txt` too: memes, slang, tech, games, food. */
    val modernWords: Boolean = true,
    /** The tap-through dialogue around fights and the captions over cutscenes. Off, the scenes play without words. */
    val storyDialogue: Boolean = false,
    /** Wren's bubbles in a fight: warnings, thoughts on a word, reactions, and her line over a killing blow. */
    val battleBarks: Boolean = true,
)

internal val LocalTileSettings = compositionLocalOf { TileSettings() }

@Composable
internal fun TileSettingsDialog(save: (TileSettings) -> Unit, practice: () -> Unit = {}, dismiss: () -> Unit) {
    val current = LocalTileSettings.current
    var draft by remember { mutableStateOf(current) }
    ChartDialog(
        "Settings", dismiss, hue = Palette.Mist,
        emblem = { BoxWithConstraints { com.starwright.game.ui.codex.Icon24(com.starwright.game.ui.title.P_GEAR, Palette.GoldPale, maxWidth * 0.52f) } },
        actions = { ChartActions("Save", { save(draft); dismiss() }, "Cancel", dismiss) },
    ) {
        CompositionLocalProvider(LocalTileSettings provides draft) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val side = minOf((maxWidth - 24.dp) / 4, 72.dp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    LetterTile(Tile(1, 'S', StarKind.MOON), side, enabled = false)
                    LetterTile(Tile(2, 'T', hazard = Hazard.RIMED, hazardTurns = 3), side, enabled = false)
                    LetterTile(Tile(3, 'A', StarKind.STAR), side, enabled = false, effects = PlateEffects(frost = true))
                    LetterTile(Tile(4, 'R', hazard = Hazard.LURING, hazardTurns = 1), side, enabled = false)
                }
            }
        }
        ChartWell {
            StarSlider("Circle opacity", draft.opacity, 50..100) { draft = draft.copy(opacity = it) }
            StarSlider("Circle diameter", draft.diameter, 50..72) { draft = draft.copy(diameter = it) }
        }
        Setting("Tile motion", "Calm keeps hazard warnings. Still pauses tile effects, and story lines appear whole.") {
            ChartToggle(TileMotion.entries, draft.motion, { it.label }) { draft = draft.copy(motion = it) }
        }
        Setting("Battle pace", "How long battle text stays up. Tap the battle to skip it.") {
            ChartToggle(BattleSpeed.entries, draft.speed, { it.label }) { draft = draft.copy(speed = it) }
        }
        Setting("Story dialogue", "Conversations around fights and words over cutscenes.") {
            OnOff(draft.storyDialogue) { draft = draft.copy(storyDialogue = it) }
        }
        Setting("Battle barks", "Wren's remarks on words and attacks, and her warnings of danger.") {
            OnOff(draft.battleBarks) { draft = draft.copy(battleBarks = it) }
        }
        val buzzer = rememberBuzzer(on = true)
        Setting("Vibration", "Words, hits and hazards you can feel.") {
            OnOff(draft.vibration) { draft = draft.copy(vibration = it); if (it) buzzer.play(HitHaptics.HIT) }
        }
        Setting("Adaptive difficulty", "Enemies hit harder while you keep winning easily.") {
            OnOff(draft.adaptive) { draft = draft.copy(adaptive = it) }
        }
        Setting("Modern words", "Accept words like YEET, SELFIE and RAMEN.") {
            OnOff(draft.modernWords) { draft = draft.copy(modernWords = it) }
        }
        Text("Replay the tutorial", color = Palette.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).clickable { save(draft); dismiss(); practice() }.padding(horizontal = 16.dp, vertical = 14.dp))
        Text("Restore defaults", color = Palette.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).clickable { draft = TileSettings() }.padding(horizontal = 16.dp, vertical = 14.dp))
    }
}

@Composable
private fun OnOff(on: Boolean, onChange: (Boolean) -> Unit) = ChartToggle(listOf(true, false), on, { if (it) "On" else "Off" }, onPick = onChange)

@Composable
private fun Setting(name: String, note: String, control: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
    ChartEyebrow(name)
    control()
    Text(note, color = Palette.Mist, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp)
}

/** A percentage on a thread of light, dragged by its star. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StarSlider(name: String, value: Int, range: IntRange, onChange: (Int) -> Unit) = Column {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ChartEyebrow(name, Modifier.weight(1f))
        Text("$value%", color = Palette.Gold, fontFamily = Fonts.heading, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
    Slider(
        value.toFloat(), { onChange(it.roundToInt()) }, valueRange = range.first.toFloat()..range.last.toFloat(),
        modifier = Modifier.semantics { contentDescription = name },
        thumb = {
            Canvas(Modifier.size(28.dp)) {
                drawCircle(Palette.BrassDark, size.minDimension / 2, center + Offset(0f, 2.dp.toPx()))
                drawCircle(Palette.IvoryLight)
                drawPath(starPath(center.x, center.y, size.minDimension * .38f, size.minDimension * .15f), Palette.Ink)
            }
        },
        track = {
            Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                val at = size.width * (value - range.first) / (range.last - range.first)
                val y = center.y
                drawLine(Palette.Dusk, Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
                if (at > 0f) drawLine(Palette.Gold, Offset(0f, y), Offset(at, y), size.height, StrokeCap.Round)
            }
        },
    )
}
