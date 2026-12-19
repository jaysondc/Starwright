package com.starwright.game.ui.info

/** All coordinates are pixels relative to the inset-safe overlay. */
internal data class InspectionSpace(val above: Int, val below: Int, val height: Int) {
    val available get() = maxOf(above, height - below)

    fun top(cardHeight: Int) = if (cardHeight <= above) above - cardHeight else below
}

internal fun inspectionSpace(height: Int, fingerY: Int, padding: Int) = InspectionSpace(
    (fingerY - padding).coerceIn(0, height),
    (fingerY + padding).coerceIn(0, height),
    height,
)

internal fun inspectionLeft(width: Int, fingerX: Int, cardWidth: Int) =
    (fingerX - cardWidth / 2).coerceIn(0, width - cardWidth)

/** Half-open pane bounds. A pinned hint without a finger uses the roomier side. */
internal fun hintRange(size: Int, start: Float, end: Float, finger: Float?): Pair<Int, Int> {
    if (start <= 0 || end >= size || end < start) return 0 to size
    val after = if (finger == null) size - end > start else finger < start
    return if (after) kotlin.math.ceil(end).toInt() to size else 0 to start.toInt()
}
