package com.starwright.game.ui

import com.starwright.game.logic.*
import com.starwright.game.ui.map.masteryRule
import com.starwright.game.ui.map.milestones
import com.starwright.game.ui.map.rows
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

/** Exercise the tent, checkpoint and chart together. Only the encounter outcomes are scripted. */
class ExpeditionIntegrationTest {
    private val random = Random(105)
    private fun migrated(through: Int) = migrateCampaign(mapOf(
        "beaten" to Campaign.chapters.take(through).flatMap(Campaign::required).joinToString(",") { it.id },
    )) as CampaignSave.MapState

    private fun CampaignSave.Active.reload() =
        ExpeditionSave.decode(ExpeditionSave.encode(this)) as CampaignSave.Active

    private fun CampaignSave.MapState.begin(area: Int, shape: BoardShape, wick: Boolean = false) =
        visit(area)!!.select(ExpeditionSetup(belt = listOf(Item.DEWDROP), companion = Charm.WICK.takeIf { wick }))
            .depart(random, shape, BattleEngine.ANY_BOARD)

    private fun CampaignSave.Active.victory(assisted: Boolean = false): CampaignSave.Active {
        val opening = checkNotNull(battle)
        val live = if (assisted) BattleEngine.useItem(opening.copy(heroHp = 1, damageTaken = 1), Item.DEWDROP) else opening
        val terminal = live.copy(phase = Phase.VICTORY, enemyHp = 0,
            bestWord = BestWord("NIGHT", 41), longestCast = WordRecord("STARLIGHT", 33))
        // Simulate interruption between the terminal write and the reward write, then a paused result.
        val paid = copy(battle = terminal).reload().settle()
        val resumed = paid.copy(paused = true).reload()
        assertEquals(paid.rewards, resumed.rewards)
        assertSame(resumed, resumed.settle())
        return resumed
    }

    private fun CampaignSave.Active.follow(elite: Boolean): CampaignSave.Active {
        val next = run.leaveResult()
        val walk = if (next.stage == ExpeditionStage.FORK) copy(run = next).reload().run.chooseRoute(elite) else next
        val arrived = CampaignSave.Active(walk, null).reload().run.arrive(random)
        return CampaignSave.Active(arrived, arrived.start)
    }

    private fun CampaignSave.Active.clear(elite: Boolean, assisted: Boolean = false): CampaignSave.MapState {
        var active = this
        while (true) {
            assertEquals(battle!!.board.shape, active.battle!!.board.shape)
            assertEquals(battle!!.companion, active.battle!!.companion)
            val result = active.victory(assisted && active === this)
            if (result.run.cleared) return result.giveUp()
            active = result.follow(elite)
        }
    }

    @Test fun freshAssistedMasteryAndLaterCleanClearOnBothBoards() {
        for (shape in BoardShape.entries) {
            val first = CampaignSave.MapState().begin(1, shape).clear(false, assisted = true)
            assertEquals(setOf(1), first.history.progress.mastered)
            val rows = first.history.areas.getValue(1).rows().map { it.second }
            assertEquals(listOf("1", "6", "NIGHT · 41 ATK", "STARLIGHT", "Not yet", "Not yet"), rows)
            val replay = first.begin(1, shape).clear(false)
            val best = replay.history.areas.getValue(1)
            assertTrue(best.flawless && best.unaided)
            assertEquals(2, best.completions)
            assertEquals(first.history.progress, replay.history.progress)
        }
    }

    @Test fun migratedFinaleThenActTwoSkipMasterAndReplay() {
        for (shape in BoardShape.entries) {
            val old = migrated(9)
            assertTrue(old.history.areas.isEmpty())
            assertTrue(old.history.progress.mastered.isEmpty())
            val finale = old.begin(10, shape, wick = true).clear(true)
            assertEquals(setOf(10), finale.history.progress.mastered)
            val missed = finale.begin(11, shape, wick = true).clear(false)
            assertTrue(11 in missed.history.progress.relit)
            assertFalse(11 in missed.history.progress.mastered)
            val mastered = missed.begin(11, shape, wick = true).clear(true)
            val replay = mastered.begin(11, shape).clear(false)
            assertEquals(setOf(10, 11), replay.history.progress.mastered)
            assertEquals(3, replay.history.areas.getValue(11).completions)
        }
    }

    @Test fun eliteAbandonmentAndExhaustedRetriesNeverPublishRecords() {
        for (shape in BoardShape.entries) {
            var fight = migrated(1).begin(2, shape)
            while (fight.battle!!.enemy.role != Role.ELITE) fight = fight.victory().follow(true)
            val abandoned = fight.victory().follow(true).giveUp()
            assertTrue(abandoned.history.areas.isEmpty())
            assertTrue(fight.run.enemyId in abandoned.history.stats.defeated)
            repeat(3) { attempt ->
                val loss = fight.copy(battle = fight.battle!!.copy(phase = Phase.DEFEAT, heroHp = 0)).settle().reload()
                if (attempt == 2) {
                    assertEquals(ExpeditionStage.DEFEAT, loss.run.stage)
                    assertTrue(loss.giveUp().history.areas.isEmpty())
                } else {
                    val retry = loss.run.retry()
                    assertEquals(fight.run.enemyId, retry.enemyId)
                    fight = CampaignSave.Active(retry, retry.start)
                }
            }
        }
    }

    @Test fun trialEscapeUsesExistingDefeatPathWithoutDamage() {
        for (shape in BoardShape.entries) {
            val trial = migrated(6).begin(7, shape)
            val live = trial.battle!!
            val escape = BattleEngine.enemyTurn(live.copy(phase = Phase.ENEMY_TURN, turn = live.enemy.traits.escapeTurn), random)
            assertTrue(escape.escaped)
            assertEquals(live.heroHp, escape.heroHp)
            val loss = trial.copy(battle = escape).settle().reload()
            assertFalse(loss.run.history.progress.wickUnlocked)
            assertFalse(Charm.WICK in loss.run.history.owned)
            val retry = loss.run.retry()
            val cleared = CampaignSave.Active(retry, retry.start).clear(false)
            assertTrue(cleared.history.progress.wickUnlocked)
            assertTrue(Charm.WICK in cleared.history.owned)
            assertFalse(7 in cleared.history.progress.mastered)
        }
    }

    @Test fun rookeryRecruitsPipOnlyOnVictoryWhileRegularBossTreasuresStillAppearOnEntry() {
        val trial = migrated(16).begin(17, BoardShape.SQUARE, wick = true)
        assertFalse(Charm.PIP in trial.giveUp().history.owned)
        assertTrue(Charm.PIP in trial.victory().rewards!!.equipment)
        var shore = CampaignSave.MapState().begin(1, BoardShape.SQUARE)
        while (!shore.battle!!.enemy.boss) shore = shore.victory().follow(false)
        assertTrue(Charm.SKYCHART in shore.run.history.owned)
    }

    @Test fun chartRequirementsAndThresholdsUsePermanentProgress() {
        for (chapter in Campaign.chapters) {
            assertEquals(chapter.battles.any { it.role == Role.ELITE }, "elite" in chapter.masteryRule())
        }
        assertEquals(listOf("0", "No record", "No record", "No record", "Not yet", "Not yet"),
            AreaRecords().rows().map { it.second })
        for (count in 0..20) {
            val areas = (1..count).toSet()
            val progress = ExpeditionProgress(areas, areas)
            assertEquals(listOf(1, 5).firstOrNull { it > count }, progress.nextCharm)
            assertEquals(listOf(3, 10).firstOrNull { it > count }, progress.nextItem)
            assertEquals(listOf(1, 8, 20).firstOrNull { it > count }, progress.nextEnhancement)
            assertEquals(count < 7, progress.milestones().any { "Companion" in it })
        }
    }

    @Test fun allActOneStopsSurviveCheckpointsAndOpenMidnight() {
        for (shape in BoardShape.entries) {
            var map = CampaignSave.MapState().withGuardianGear().begin(1, shape).victory().follow(false).giveUp()
            assertNull(map.visit(2))
            for (chapter in Campaign.chapters.take(10)) {
                val tent = map.visit(chapter.number)!!
                val gear = listOf(Charm.BRASS_SPURS, Charm.PRISM_CHAIN)
                    .filter { it in tent.equipment.charms }.take(tent.capacity.charmSlots)
                val setup = tent.equipment.preselect(ExpeditionSetup(charms = gear, companion = Charm.MOTH_GUIDE.takeIf { chapter.number > 7 }))
                var active = tent.select(setup).depart(random, shape, BattleEngine.ANY_BOARD)
                var lit = 0
                for (enemy in chapter.battles) {
                    val live = active.battle!!
                    assertEquals(enemy.id, live.enemy.id)
                    assertEquals(tent.capacity.prepare(setup), active.run.setup)
                    assertEquals(lit, com.starwright.game.ui.battle.routeLights(chapter, live, emptySet()))
                    val paid = active.victory()
                    if (enemy.role != Role.ELITE) lit++ else {
                        assertTrue(enemy.id in paid.run.history.chartMarks())
                        assertTrue(paid.run.history.eliteClaims.isEmpty())
                    }
                    assertEquals(lit, com.starwright.game.ui.battle.routeLights(chapter, paid.battle!!, emptySet()))
                    if (paid.run.cleared) map = paid.giveUp() else active = paid.follow(true)
                }
                assertTrue(chapter.number in map.history.progress.mastered)
                assertEquals(lit, com.starwright.game.ui.battle.routeLights(chapter, active.battle!!, map.history.chartMarks()))
            }
            val midnight = map.visit(11)!!
            assertEquals(Charm.BRASS_SPURS, midnight.selection.charms.first())
            assertEquals(11, midnight.depart(random, shape, BattleEngine.ANY_BOARD).run.area)
        }
    }
}
