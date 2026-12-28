package com.starwright.game.ui.cutscene

import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Cutscene
import com.starwright.game.logic.Line
import com.starwright.game.logic.Speaker
import com.starwright.game.logic.Story
import com.starwright.game.logic.StoryPart
import com.starwright.game.ui.Scene
import com.starwright.game.ui.SceneKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CutscenesTest {
    @Test fun everyLineIsShownOnceInOrderAndLongEnoughToRead() = Cutscene.entries.forEach { scene ->
        val cut = Cut.of(scene); val lines = scene.lines()
        assertEquals(scene.name, lines.indices.toList(), cut.cues.map { it.line })
        cut.cues.zipWithNext().forEach { (a, b) -> assertTrue("$scene ${b.line}", a.to <= b.from) }
        cut.cues.forEach {
            val words = lines[it.line].text.split(" ").size
            assertTrue(lines[it.line].text, it.to - it.from >= 900 + words * 200)
            assertTrue(it.to <= cut.length)
        }
    }

    @Test fun tappingAlwaysMovesOnAndEachStillBelongsToItsMoment() = Cutscene.entries.forEach { scene ->
        val cut = Cut.of(scene); var t: Float? = 0f; var taps = 0
        while (t != null) {
            val next = cut.after(t) ?: cut.length
            assertTrue("$scene $t", next > t && cut.stillAt(t) in t..next)
            // No tap skips a line without showing where it's said: a moment holds one line at most.
            assertTrue("$scene $t", cut.cues.count { it.from >= t!! - 1 && it.from < next } <= 1)
            t = cut.after(t); taps++
        }
        assertEquals(cut.beats.size, taps)
    }

    @Test fun withAnimationsOffEveryLineHasAPicture() = Cutscene.entries.forEach { scene ->
        val cut = Cut.of(scene)
        cut.cues.forEach { cue -> assertTrue("$scene ${cue.line}", cut.stillAt(cue.from + 1) in cue.from..cue.to) }
    }

    @Test fun lengthsMatchThePlan() {
        assertTrue(CatchCut.length in 10_000f..13_000f)
        assertTrue(ThumbCut.length in 12_000f..17_000f)
        assertTrue(EndingCut.length in 35_000f..45_000f)
    }

    @Test fun eachBelongsToItsBossAndNobodyElse() {
        assertEquals(listOf(Cutscene.CATCH, Cutscene.THUMB, Cutscene.ENDING), Campaign.battles.mapNotNull { Cutscene.after(it) })
        Campaign.battles.forEach { foe -> if (Cutscene.after(foe) == null) assertTrue(foe.id, Story.of(foe).cutscene.isEmpty()) }
        Cutscene.entries.forEach { assertEquals(it.lines(), Story.scene(it).lines) }
        val parts = { id: String -> Story.scenes(Campaign.byId(id)!!).map { it.part }.filter { it == StoryPart.VICTORY || it == StoryPart.CUTSCENE } }
        assertEquals(listOf(StoryPart.CUTSCENE, StoryPart.VICTORY), parts("falling_star"))
        assertEquals(listOf(StoryPart.VICTORY, StoryPart.CUTSCENE), parts("hollow"))
    }

    private val said = List(3) { Line(Speaker.WREN, "$it") }

    @Test fun theCatchComesBeforeTheFirstWord() {
        val start = Scene(SceneKind.VICTORY, said).with(Cutscene.CATCH, 3)
        assertEquals(Cutscene.CATCH, start.cutscene)
        assertFalse(start.inDialog || start.done)
        assertEquals(0, start.afterCutscene().index)
        assertTrue(start.afterCutscene().inDialog)
    }

    @Test fun theOthersComeAfterTheLastWordAndBeforeTheRecap() {
        val start = Scene(SceneKind.VICTORY, said).with(Cutscene.ENDING, 3).at(0)
        assertNull(start.cutscene)
        val playing = start.at(1).at(2).at(3)
        assertEquals(Cutscene.ENDING, playing.cutscene)
        assertFalse(playing.done)
        assertTrue(playing.afterCutscene().done)
        // Skipping the talk lands on the cutscene too, and only once.
        assertEquals(playing, start.at(said.size))
        assertNull(playing.afterCutscene().at(said.size).cutscene)
    }

    @Test fun withNothingToSayEveryCutsceneStillPlaysOnceAndLeadsToTheResult() {
        for (cut in listOf(Cutscene.CATCH, Cutscene.THUMB, Cutscene.ENDING)) {
            val start = Scene(SceneKind.VICTORY, emptyList()).with(cut, 0)
            val playing = if (start.cutscene == null) start.at(0) else start
            assertEquals(cut, playing.cutscene)
            assertFalse(playing.done || playing.inDialog)
            assertTrue(playing.afterCutscene().done)
        }
        assertTrue(Scene(SceneKind.VICTORY, emptyList()).at(0).done)
    }

    @Test fun storyIsOffAndBarksAreOnUntilThePlayerSaysOtherwise() {
        val fresh = com.starwright.game.ui.battle.TileSettings()
        assertFalse(fresh.storyDialogue)
        assertTrue(fresh.battleBarks)
    }

    @Test fun linesAfterACutsceneAreStillSaid() {
        val playing = Scene(SceneKind.VICTORY, said).with(Cutscene.THUMB, 2).at(3)
        assertEquals(2, playing.index)
        assertEquals("2", playing.afterCutscene().let { it.lines[it.index].text })
    }
}
