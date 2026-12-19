package com.starwright.game.logic

/** How hard a staff skin was to earn. Shown by frame colour, gem count and how much the staff moves. */
enum class Rarity(val label: String, val gems: Int) { COMMON("Common", 1), RARE("Rare", 2), EPIC("Epic", 3), LEGENDARY("Legendary", 4) }

/** Wren's staff skins. Looks only: a skin never changes a number. */
enum class StaffSkin(val label: String, val rarity: Rarity, val earnedBy: String, val look: String) {
    WILLOW("Willow Staff", Rarity.COMMON, "Wren starts with it.", "Willow wood and a gold star."),
    DRIFTWOOD("Driftwood Staff", Rarity.COMMON, "Relight the Dimming Shore.", "Sea-worn wood and a pale star."),
    LANTERN("Lantern Staff", Rarity.COMMON, "Relight 10 chapters.", "A little lantern swings under the star."),
    HALO("Halo Staff", Rarity.RARE, "Master 5 chapters.", "A thin ring circles the star."),
    TIDEBELL("Tidebell Staff", Rarity.RARE, "Relight 20 chapters.", "Sea-green wood, an ice star and a brass bell."),
    CRESCENT("Crescent Staff", Rarity.EPIC, "Master 15 chapters.", "A silver moon cups the star."),
    COMET("Comet Staff", Rarity.EPIC, "Beat 10 elites.", "The star trails a lilac tail."),
    DAWN("Dawn Staff", Rarity.LEGENDARY, "Master all 30 chapters.", "Sunrise wood and rays of dawn."),
    STARWRIGHT("Starwright's Staff", Rarity.LEGENDARY, "Relight all 30 chapters.", "Night wood and a four-pointed star.");

    fun unlocked(history: ExpeditionHistory): Boolean {
        val p = history.progress
        return when (this) {
            WILLOW -> true
            DRIFTWOOD -> 1 in p.relit
            LANTERN -> p.relit.size >= 10
            HALO -> p.mastered.size >= 5
            TIDEBELL -> p.relit.size >= 20
            CRESCENT -> p.mastered.size >= 15
            COMET -> history.eliteClaims.size >= 10
            DAWN -> p.mastered.size >= 30
            STARWRIGHT -> p.relit.size >= 30
        }
    }

    companion object {
        fun owned(history: ExpeditionHistory) = entries.filter { it.unlocked(history) }

        /** A saved choice that is no longer owned (or unknown) falls back to the Willow Staff. */
        fun resolve(saved: String?, history: ExpeditionHistory): StaffSkin =
            entries.find { it.name == saved }?.takeIf { it.unlocked(history) } ?: WILLOW
    }
}
