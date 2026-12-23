package com.starwright.game.ui.battle

import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Guest
import com.starwright.game.logic.Line
import com.starwright.game.logic.Speaker
import com.starwright.game.ui.SceneKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryBoxTest {
    private val foe = Campaign.battles.first { !it.companion }
    private val line = Line(Speaker.ENEMY, "Hello.")

    @Test fun aFoeSpeaksAsAStarOnlyOnceItIsOne() {
        SceneKind.entries.forEach { assertEquals(it == SceneKind.VICTORY, StoryVoice.of(line, foe, it).starlit) }
        val friend = Campaign.battles.first { it.companion }
        assertFalse(StoryVoice.of(line, friend, SceneKind.VICTORY).starlit)
    }

    @Test fun everyoneSpeaksFromTheirOwnSide() {
        assertEquals(StoryVoice.Side.LEFT, StoryVoice.of(Line(Speaker.WREN, "Ow."), foe, SceneKind.DEFEAT).side)
        assertEquals(StoryVoice.Side.RIGHT, StoryVoice.of(line, foe, SceneKind.INTRO).side)
        assertEquals(StoryVoice.Side.NONE, StoryVoice.of(Line(Speaker.NARRATOR, "Three."), foe, SceneKind.VICTORY).side)
        val hush = StoryVoice.of(Line(Speaker.GUEST, "Goodnight.", Guest.HUSH), foe, SceneKind.VICTORY)
        assertEquals("Hush", hush.name)
        assertTrue(hush.starlit)
    }

    @Test fun theTypewriterBreathesBetweenSentencesAndStopsAtTheEnd() {
        assertTrue(typeDelayMs('.', ' ') > typeDelayMs(',', ' '))
        assertTrue(typeDelayMs(',', ' ') > typeDelayMs('a', 'b'))
        assertEquals(0L, typeDelayMs('.', null))
    }
}
