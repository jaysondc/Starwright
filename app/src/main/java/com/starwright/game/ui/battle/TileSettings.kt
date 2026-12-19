package com.starwright.game.ui.battle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Tile
import kotlin.math.roundToInt

enum class TileMotion(val label: String) { FULL("Full"), CALM("Calm"), STILL("Still") }

data class TileSettings(
    val opacity: Int = 84,
    val diameter: Int = 58,
    val motion: TileMotion = TileMotion.FULL,
    /** How long battle numbers and status words stay up (see [Pacing]). */
    val speed: BattleSpeed = BattleSpeed.STANDARD,
)

internal val LocalTileSettings = compositionLocalOf { TileSettings() }

@Composable
internal fun TileSettingsDialog(save: (TileSettings) -> Unit, dismiss: () -> Unit) {
    val current = LocalTileSettings.current
    var draft by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Settings") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CompositionLocalProvider(LocalTileSettings provides draft) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val side = (maxWidth - 24.dp) / 4
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LetterTile(Tile(1, 'S', StarKind.MOON), side, enabled = false)
                            LetterTile(Tile(2, 'T', hazard = Hazard.RIMED, hazardTurns = 3), side, enabled = false)
                            LetterTile(Tile(3, 'A', StarKind.STAR), side, enabled = false, effects = PlateEffects(frost = true))
                            LetterTile(Tile(4, 'R', hazard = Hazard.LURING, hazardTurns = 1), side, enabled = false)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("Circle opacity · ${draft.opacity}%")
                Slider(draft.opacity.toFloat(), { draft = draft.copy(opacity = it.roundToInt()) }, valueRange = 50f..100f)
                Text("Circle diameter · ${draft.diameter}%")
                Slider(draft.diameter.toFloat(), { draft = draft.copy(diameter = it.roundToInt()) }, valueRange = 50f..72f)
                Text("Tile motion")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TileMotion.entries.forEach { mode ->
                        FilterChip(draft.motion == mode, { draft = draft.copy(motion = mode) }, { Text(mode.label) })
                    }
                }
                Text("Calm keeps hazard warnings. Still pauses tile effects.")
                Spacer(Modifier.height(16.dp))
                Text("Battle pace")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BattleSpeed.entries.forEach { pace ->
                        FilterChip(draft.speed == pace, { draft = draft.copy(speed = pace) }, { Text(pace.label) })
                    }
                }
                Text("How long numbers and status words stay up. Tap the battle to skip ahead.")
                TextButton(onClick = { draft = TileSettings() }) { Text("Restore defaults") }
            }
        },
        confirmButton = { TextButton(onClick = { save(draft); dismiss() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}
