package com.starwright.game.ui

import com.starwright.game.logic.Campaign
import com.starwright.game.ui.battle.enemyScales
import org.junit.Assert.*
import org.junit.Test

class EnemyScaleTest {
    @Test fun everyEncounterFitsItsStage() {
        val foes = Campaign.battles + Campaign.original.flatMap { it.battles } + com.starwright.game.logic.Tutorial.foe
        assertEquals(foes.map { it.id }.toSet(), enemyScales.keys)
        for ((id, profile) in enemyScales) {
            for ((headroom, sideRoom) in listOf(150f to 100f, 108f to 75f, 220f to 80f)) {
                val unit = profile.pixelsPerUnit(100f, headroom, sideRoom)
                assertTrue(id, unit > 0f && unit.isFinite())
                assertTrue(id, profile.rise * unit <= headroom + .01f)
                assertTrue(id, profile.radius * unit <= sideRoom + .01f)
            }
        }
    }

    @Test fun largeFoesTowerOverWrenAndSmallOnesStayDistinct() {
        fun height(id: String) = enemyScales.getValue(id).run {
            rise * pixelsPerUnit(wrenHeight = 100f, headroom = 145f, sideRoom = 95f)
        }
        for (id in listOf("lampless_king", "millstone_giant", "glass_mammoth", "night_mother")) {
            assertTrue(id, height(id) > 130f)
        }
        assertTrue(height("rust_owl") < 100f)
        assertTrue(height("gate_sentinel") > height("rust_owl"))
    }
}
