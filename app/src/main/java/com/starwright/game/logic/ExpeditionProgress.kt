package com.starwright.game.logic

/** Permanent chapter marks. A replay only adds marks that were missing. */
data class ExpeditionProgress(
    val relit: Set<Int> = emptySet(),
    val mastered: Set<Int> = emptySet(),
) {
    init {
        require(relit.containsAll(mastered))
        require(relit.all { area -> Campaign.chapters.any { it.number == area } })
    }

    fun isOpen(area: Int): Boolean {
        val index = Campaign.chapters.indexOfFirst { it.number == area }
        return index == 0 || index > 0 && (area in relit || Campaign.chapters[index - 1].number in relit)
    }

    /** Safe to settle at victory and again after dismissing the final result. */
    fun record(run: Expedition): ExpeditionProgress {
        if (!run.cleared) return this
        return copy(
            relit = relit + run.area,
            mastered = if (run.earnedMastery) mastered + run.area else mastered,
        )
    }

    val wickUnlocked: Boolean get() = LIGHTHOUSE in relit

    val capacity: EquipmentCapacity get() = EquipmentCapacity(
        charmSlots = 1 + charmThresholds.count { relit.size >= it },
        itemSlots = 1 + itemThresholds.count { relit.size >= it },
        companionSlots = if (wickUnlocked) 1 else 0,
        enhancedSlots = enhancementThresholds.count { mastered.size >= it },
    )

    val nextCharm get() = charmThresholds.firstOrNull { it > relit.size }
    val nextItem get() = itemThresholds.firstOrNull { it > relit.size }
    val nextEnhancement get() = enhancementThresholds.firstOrNull { it > mastered.size }

    private companion object {
        val charmThresholds = listOf(1, 5)
        val itemThresholds = listOf(3, 10)
        val enhancementThresholds = listOf(1, 8, 20)
        const val LIGHTHOUSE = 7
    }
}

data class EquipmentCapacity(
    val charmSlots: Int,
    val itemSlots: Int,
    val companionSlots: Int,
    val enhancedSlots: Int,
) {
    /** Snapshot the unlocked positions at preparation. ExpeditionEquipment validates the selection. */
    fun prepare(selection: ExpeditionSetup) = selection.copy(enhancedSlots = enhancedSlots)
}
