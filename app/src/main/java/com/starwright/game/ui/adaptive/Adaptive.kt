package com.starwright.game.ui.adaptive

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowLayoutInfo

/** How the device is being held, as far as the layout cares. Hinge bounds are in window pixels. */
sealed interface Posture {
    data object Flat : Posture

    /** Half-open with a horizontal hinge, like a laptop: top half and bottom half. */
    data class Tabletop(val hinge: Rect) : Posture

    /** Half-open with a vertical hinge, like a book (or a dual-screen device): left and right. */
    data class Book(val hinge: Rect) : Posture
}

val LocalPosture = compositionLocalOf<Posture> { Posture.Flat }

fun postureOf(info: WindowLayoutInfo?): Posture {
    val fold = info?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull() ?: return Posture.Flat
    val splits = fold.state == FoldingFeature.State.HALF_OPENED || fold.isSeparating
    if (!splits) return Posture.Flat
    val b = fold.bounds
    val hinge = Rect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
    return if (fold.orientation == FoldingFeature.Orientation.HORIZONTAL) Posture.Tabletop(hinge) else Posture.Book(hinge)
}

/** Which arrangement [AdaptiveSplit] picked. Exposed so children can tune themselves. */
enum class SplitMode { STACKED, SIDE_BY_SIDE, TABLETOP, BOOK }

/**
 * Lays out the battle scene ([first]) and the board ([second]):
 * - tabletop fold: split exactly at the hinge, scene on top;
 * - book fold: split at the hinge, scene on the left;
 * - wide windows (landscape phones, unfolded foldables, tablets): side by side;
 * - otherwise (portrait phones, folded outer screens): stacked.
 */
@Composable
fun AdaptiveSplit(
    modifier: Modifier = Modifier,
    first: @Composable (Modifier, SplitMode) -> Unit,
    second: @Composable (Modifier, SplitMode) -> Unit,
) {
    val posture = LocalPosture.current
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(modifier.onGloballyPositioned { origin = it.positionInWindow() }) {
        val boxWidth = maxWidth
        val boxHeight = maxHeight
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        // Hinge position relative to this box, if it actually crosses it.
        val tabletopTop = (posture as? Posture.Tabletop)?.hinge?.let { h ->
            val top = h.top - origin.y
            if (top > heightPx * 0.2f && top < heightPx * 0.8f) top to h.height else null
        }
        val bookLeft = (posture as? Posture.Book)?.hinge?.let { h ->
            val left = h.left - origin.x
            if (left > widthPx * 0.2f && left < widthPx * 0.8f) left to h.width else null
        }

        with(density) {
            when {
                tabletopTop != null -> Column(Modifier.fillMaxSize()) {
                    first(Modifier.fillMaxWidth().height(tabletopTop.first.toDp()), SplitMode.TABLETOP)
                    Spacer(Modifier.height(tabletopTop.second.toDp()))
                    second(Modifier.fillMaxWidth().weight(1f), SplitMode.TABLETOP)
                }

                bookLeft != null -> Row(Modifier.fillMaxSize()) {
                    first(Modifier.fillMaxHeight().width(bookLeft.first.toDp()), SplitMode.BOOK)
                    Spacer(Modifier.width(bookLeft.second.toDp()))
                    second(Modifier.fillMaxHeight().weight(1f), SplitMode.BOOK)
                }

                boxWidth > boxHeight * 1.1f && (boxWidth >= 600.dp || boxHeight < 480.dp) -> Row(Modifier.fillMaxSize()) {
                    // Short landscape phones give the board more room; big screens split closer to even.
                    val sceneShare = when {
                        boxHeight < 290.dp -> .515f
                        boxHeight < 365.dp -> .49f
                        else -> .45f
                    }
                    val topGap = if (boxHeight < 260.dp) 4.dp else 8.dp
                    first(Modifier.fillMaxHeight().weight(sceneShare).padding(top = topGap), SplitMode.SIDE_BY_SIDE)
                    second(Modifier.fillMaxHeight().weight(1f - sceneShare).padding(top = topGap), SplitMode.SIDE_BY_SIDE)
                }

                else -> Column(Modifier.fillMaxSize()) {
                    val sceneShare = minOf(.40f, maxOf(144.dp, boxHeight - 361.dp) / boxHeight)
                    first(Modifier.fillMaxWidth().weight(sceneShare), SplitMode.STACKED)
                    second(Modifier.fillMaxWidth().weight(1f - sceneShare), SplitMode.STACKED)
                }
            }
        }
    }
}
