package com.starwright.game.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebugOptionsTest {
    @Test fun everythingStartsFoldedAway() = assertTrue(DebugOptions().open.isEmpty())

    @Test fun aNewBattleFoldsThePanelAndLeavesTheDebugScreenAlone() {
        val next = DebugOptions(panelOpen = true, finishers = true, open = setOf("battle", "panel.words", "panel.finish")).forBattle(finishers = false)
        assertEquals(setOf("battle"), next.open)
        assertFalse(next.panelOpen || next.finishers)
    }

    @Test fun theFinisherTesterOpensOnlyTheFinishers() {
        val next = DebugOptions(open = setOf("panel.words")).forBattle(finishers = true)
        assertEquals(setOf("panel.finish"), next.open)
        assertTrue(next.panelOpen && next.finishers)
    }
}
