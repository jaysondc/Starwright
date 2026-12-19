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

data class TileSettings(val opacity: Int = 84, val diameter: Int = 58, val motion: TileMotion = TileMotion.FULL)

internal val LocalTileSettings = compositionLocalOf { TileSettings() }

@Composable
internal fun TileSettingsDialog(save: (TileSettings) -> Unit, dismiss: () -> Unit) {
    val current = LocalTileSettings.current
    var draft by remember { mutableStateOf(current) }
    var columns by remember { mutableIntStateOf(4) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Tile accessibility") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CompositionLocalProvider(LocalTileSettings provides draft) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (count in 4..5) FilterChip(columns == count, { columns = count }, { Text("Preview ${count}×4") })
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val side = (maxWidth - 8.dp * (columns - 1)) / columns
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (columns == 5) LetterTile(Tile(5, 'A'), side, enabled = false, recap = true)
                            LetterTile(Tile(1, 'S', StarKind.MOON), side, enabled = false, recap = true)
                            LetterTile(Tile(2, 'T', hazard = Hazard.RIMED, hazardTurns = 3), side, enabled = false, recap = true)
                            LetterTile(Tile(3, 'A', StarKind.STAR), side, enabled = false, recap = true, effects = PlateEffects(frost = true))
                            LetterTile(Tile(4, 'R', hazard = Hazard.LURING, hazardTurns = 1), side, enabled = false, recap = true)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("Circle opacity · ${draft.opacity}%")
                Slider(draft.opacity.toFloat(), { draft = draft.copy(opacity = it.roundToInt()) }, valueRange = 50f..100f)
                Text("Circle diameter · ${draft.diameter}%")
                Slider(draft.diameter.toFloat(), { draft = draft.copy(diameter = it.roundToInt()) }, valueRange = 50f..72f)
                Text("Tile motion")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TileMotion.entries.forEach { mode ->
                        FilterChip(draft.motion == mode, { draft = draft.copy(motion = mode) }, { Text(mode.label) })
                    }
                }
                Text("Calm keeps hazard warnings. Still pauses tile effects.")
                TextButton(onClick = { draft = TileSettings() }) { Text("Restore defaults") }
            }
        },
        confirmButton = { TextButton(onClick = { save(draft); dismiss() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}
