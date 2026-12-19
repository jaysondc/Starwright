package com.starwright.game.logic

import org.junit.Assert.*
import org.junit.Test

class StaffSkinsTest {
    @Test fun everyoneStartsWithTheWillowStaff() {
        assertEquals(listOf(StaffSkin.WILLOW), StaffSkin.owned(ExpeditionHistory()))
        assertEquals(StaffSkin.WILLOW, StaffSkin.resolve(null, ExpeditionHistory()))
        assertEquals(StaffSkin.WILLOW, StaffSkin.resolve("NOT_A_STAFF", ExpeditionHistory()))
    }

    @Test fun masteryUnlocksRareEpicAndLegendary() {
        fun at(mastered: Int) = ExpeditionHistory(progress = ExpeditionProgress((1..30).toSet(), (1..mastered).toSet()))
        assertFalse(StaffSkin.HALO.unlocked(at(4)))
        assertTrue(StaffSkin.HALO.unlocked(at(5)))
        assertTrue(StaffSkin.CRESCENT.unlocked(at(15)))
        assertFalse(StaffSkin.DAWN.unlocked(at(29)))
        assertTrue(StaffSkin.DAWN.unlocked(at(30)))
    }

    @Test fun aSavedStaffThatIsNoLongerOwnedFallsBack() {
        assertEquals(StaffSkin.WILLOW, StaffSkin.resolve(StaffSkin.DAWN.name, ExpeditionHistory()))
        val lit = ExpeditionHistory(progress = ExpeditionProgress(setOf(1)))
        assertEquals(StaffSkin.DRIFTWOOD, StaffSkin.resolve(StaffSkin.DRIFTWOOD.name, lit))
    }

    @Test fun rarityRisesAlongTheList() {
        assertEquals(StaffSkin.entries.map { it.rarity }.sorted(), StaffSkin.entries.map { it.rarity })
        assertTrue(Rarity.entries.all { r -> StaffSkin.entries.any { it.rarity == r } })
    }
}
