package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class StoryTest {
    private val everyone = (Campaign.battles + Campaign.original.flatMap { it.battles }).distinctBy { it.id }

    private fun spoken(s: EnemyStory) = s.opening + s.intro + s.phases + s.victory + s.escape + s.arrival

    @Test
    fun everyFoeOnEitherRouteHasAScript() {
        assertEquals(229, Campaign.battles.size)
        everyone.forEach { foe ->
            val story = Story.of(foe)
            assertTrue(foe.id, story.intro.isNotEmpty() && story.victory.isNotEmpty())
            assertEquals("${foe.id} says one line per phase", foe.phases.size, story.phases.size)
            assertEquals("${foe.id} can get away", foe.traits.escapeTurn > 0, story.escape.isNotEmpty())
        }
    }

    @Test
    fun theViewerListsEveryWrittenLineOnce() {
        everyone.forEach { foe -> assertEquals(foe.id, spoken(Story.of(foe)).map { it.text }.sorted(), Story.scenes(foe).flatMap { it.lines }.map { it.text }.sorted()) }
        assertEquals(Story.losses + Story.retreats + Story.retry(Retry.LOST), Story.shared(everyone.first()).flatMap { it.lines })
        assertEquals(Story.retry(Retry.ESCAPED), Story.shared(Campaign.byId("wick")!!).last().lines)
    }

    @Test
    fun noWritersMarksReachThePlayer() {
        val cue = Regex("""^(Half health|\d+%)|\*|_|\]\(""")
        everyone.flatMap { spoken(Story.of(it)) }.plus(Story.losses + Story.retreats).forEach {
            assertFalse(it.text, cue.containsMatchIn(it.text))
            assertEquals(it.text, it.speaker == Speaker.GUEST, it.guest != null)
        }
    }

    /** The scripts in docs are the source. Compares their dialogue with what the game says, line by line. */
    @Test
    fun theGameMatchesTheChapterScripts() {
        val docs = listOf(File("../docs"), File("docs")).first { it.isDirectory }
        val box = Regex("""^> \*\*(.+?)\*\*\s+(.+?)\s*$""")
        val cue = Regex("""^(Half health|\d+%) · """)
        Campaign.chapters.forEach { chapter ->
            val file = docs.listFiles()!!.single { it.name.matches(Regex("ACT_I+_CHAPTER_%02d.md".format(chapter.number))) }
            // The drawn opening isn't in the game yet; its battlefield version is.
            val script = file.readText().replace(Regex("""(?s)## Game opening.*?(?=### Battlefield fallback)"""), "")
            val written = script.lines().mapNotNull { box.find(it) }.map { it.groupValues[2].replace(cue, "").replace("*", "") }
            val played = chapter.battles.flatMap { spoken(Story.of(it)) }.map { it.text }.toMutableList()
            if (chapter.number == 30) {
                // The words standing in for the last scene's pictures come from its battlefield version.
                assertTrue(played.remove("Later, at home. Wren is in bed. Hush is tucked behind the roof."))
                assertTrue(played.remove("Wren is fast asleep. The next star finishes for her."))
            }
            assertEquals(file.name, written.sorted(), played.sorted())
        }
    }

    @Test
    fun theOpeningPlaysOnceBeforeTheFirstFoe() {
        val first = Campaign.chapter1.battles.first()
        val fresh = ExpeditionHistory()
        assertTrue(Story.opensWith(first, fresh))
        assertFalse(Story.opensWith(first, fresh.copy(heard = setOf(Story.OPENING))))
        // Someone who relit the shore before the opening existed is replaying it.
        assertFalse(Story.opensWith(first, fresh.copy(progress = ExpeditionProgress(relit = setOf(1)))))
        assertTrue(Campaign.battles.drop(1).none { Story.opensWith(it, fresh) })
    }

    @Test
    fun companionsArriveOnceOnTheWinThatEarnsThem() {
        val arrivals = Campaign.battles.filter { Story.of(it).arrival.isNotEmpty() }
        assertEquals(listOf(Charm.TANSY, Charm.LARK_MENTOR, Charm.LANTERN_KEEPER, Charm.GLASS_CROW), arrivals.map { Charms.guardianReward[it.id] })
        arrivals.forEach { foe ->
            val gift = setOf(Charms.guardianReward.getValue(foe.id))
            assertTrue(foe.id, Story.arrivesWith(foe, ExpeditionHistory(), gift))
            assertFalse("${foe.id} replayed", Story.arrivesWith(foe, ExpeditionHistory(), emptySet()))
            assertFalse("${foe.id} resumed", Story.arrivesWith(foe, ExpeditionHistory(heard = setOf(foe.id)), gift))
        }
    }

    @Test
    fun retriesReplaceTheEntrance() {
        assertEquals(listOf("Let me have another go."), Story.retry(Retry.LOST).map { it.text })
        assertEquals(listOf(Speaker.ENEMY, Speaker.WREN), Story.retry(Retry.ESCAPED).map { it.speaker })
        assertEquals(6, Story.losses.distinct().size)
        assertEquals(6, Story.retreats.distinct().size)
    }

    @Test
    fun theEndingFinishesWithTheThirdStar() {
        val ending = Story.of(Campaign.battles.last()).victory
        assertEquals(setOf(Guest.DOTTIE, Guest.HUSH), ending.mapNotNull { it.guest }.toSet())
        assertEquals(Line(Speaker.NARRATOR, "Three."), ending.last())
        assertNull(ending.last().guest)
        Guest.entries.forEach { assertTrue(it.label, Campaign.byId(it.enemyId) != null) }
    }

    @Test
    fun heardScenesSurviveTheSaveAndOldSavesHaveNone() {
        val map = CampaignSave.MapState().withGuardianGear()
        val run = map.prepare(1).depart(ExpeditionSetup(), Random(3)).hear(Story.OPENING).hear("candlemonger")
        val text = ExpeditionSave.encode(CampaignSave.Active(run, run.start))
        assertEquals(setOf(Story.OPENING, "candlemonger"), (ExpeditionSave.decode(text) as CampaignSave.Active).run.history.heard)
        val old = text.lines().filterNot { it.startsWith("heard=") }.joinToString("\n")
        assertEquals(emptySet<String>(), (ExpeditionSave.decode(old) as CampaignSave.Active).run.history.heard)
    }
}
