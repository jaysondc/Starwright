package com.starwright.game.ui

import com.starwright.game.logic.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExpeditionStatusTest {
    private val random = Random(19)
    private fun start(map: CampaignSave.MapState = CampaignSave.MapState(), area: Int = 1) =
        map.visit(area)!!.depart(random, BoardShape.SQUARE, BattleEngine.ANY_BOARD)

    private fun CampaignSave.Active.resume() =
        ExpeditionSave.decode(ExpeditionSave.encode(copy(paused = true))) as CampaignSave.Active

    private fun CampaignSave.Active.win() =
        copy(battle = battle!!.copy(phase = Phase.VICTORY, enemyHp = 0)).settle()

    private fun CampaignSave.Active.lose() =
        copy(battle = battle!!.copy(phase = Phase.DEFEAT, heroHp = 0)).settle()

    private fun Expedition.enter() = arrive(random).let { CampaignSave.Active(it, it.start) }

    private fun fork(map: CampaignSave.MapState = CampaignSave.MapState(
        history = ExpeditionHistory(progress = ExpeditionProgress(setOf(1))),
    )): CampaignSave.Active {
        var result = start(map, 2).win()
        while (result.run.leaveResult().stage == ExpeditionStage.WALK) {
            assertTrue(result.status().onward!!.startsWith("Walk on"))
            result = result.run.leaveResult().enter().win()
        }
        assertEquals("Choose your path", result.status().onward)
        return result.copy(run = result.run.leaveResult()).resume()
    }

    @Test fun redrawWarningFollowsLiveEligibilityAcrossResume() {
        val active = start()
        assertEquals("★★ ◆", active.status().marks)
        val redraw = active.copy(battle = BattleEngine.newLetters(active.battle!!, random, BattleEngine.ANY_BOARD))
        assertFalse(redraw.status().eligible)
        assertTrue(redraw.resume().status().mastery.contains("New letters"))
        assertTrue(active.status().eligible)
    }

    @Test fun pausedRecapPreservesLootAndXpWithoutSettlingTwice() {
        val first = start()
        val live = first.battle!!
        val loot = listOf(Item.DEWDROP)
        val result = first.copy(battle = live.copy(drops = loot, inventory = live.inventory.addAll(loot))).win()
        val resumed = result.resume().settle()
        assertEquals(result.status(), resumed.status())
        assertEquals(result.rewards, resumed.rewards)
        assertTrue(resumed.rewards!!.xp > 0)
        assertEquals(loot, resumed.battle!!.drops)
        assertEquals(result.run.inventory, resumed.run.leaveResult().enter().run.inventory)
    }

    @Test fun skipOnlyAdvancesAnActualWalk() {
        val walk = Stage(busy = true, scene = Scene(SceneKind.INTRO, emptyList(), walk = true))
        assertEquals(Stage(), walk.afterWalkTap())
        val line = Line(Speaker.WREN, "Hello")
        val dialog = walk.copy(scene = walk.scene!!.copy(lines = listOf(line))).afterWalkTap()!!
        assertTrue(dialog.scene!!.inDialog)
        assertNull(dialog.afterWalkTap())
        assertNull(Stage(scene = Scene(SceneKind.VICTORY, emptyList(), 0)).afterWalkTap())
        assertEquals(ExpeditionStage.FORK, fork().run.stage)
    }

    @Test fun eliteRetryStaysOnRouteAndThirdLossEndsAtTentOrMap() {
        var fight = fork().run.chooseRoute(true).enter()
        assertEquals(Role.ELITE, fight.battle!!.enemy.role)
        repeat(2) { n ->
            val loss = fight.lose().resume()
            assertEquals(1 - n, loss.status().stars)
            assertFalse(loss.status().ended)
            assertNotNull(loss.status().defeat)
            val retry = loss.run.retry()
            assertEquals(fight.battle!!.enemy.id, retry.enemyId)
            fight = CampaignSave.Active(retry, retry.start)
            assertFalse(fight.status().eligible)
        }
        val defeat = fight.lose().resume()
        assertTrue(defeat.status().ended)
        assertEquals(Campaign.chapter(2)!!.battles.first().id, start(defeat.giveUp(), 2).run.enemyId)
        assertFalse(defeat.giveUp().history.progress.isOpen(3))
    }

    @Test fun finalRecapReturnsToMapAndReplayCannotEraseMastery() {
        val elite = fork().run.chooseRoute(true).enter().win()
        val final = elite.run.leaveResult().enter().win().resume()
        assertNull(final.status().onward)
        assertTrue(final.run.earnedMastery)
        val map = final.giveUp()
        assertTrue(map.history.progress.isOpen(3))
        val direct = fork(map).run.chooseRoute(false).enter()
        assertTrue(direct.status().mastery.contains("elite skipped"))
        val replay = direct.win()
        assertFalse(replay.run.earnedMastery)
        assertNull(replay.status().onward)
        assertEquals(setOf(2), replay.giveUp().history.progress.mastered)
    }

    @Test fun lighthouseTrialRelightsAndRecruitsBeforeLeavingRecap() {
        val map = CampaignSave.MapState(history = ExpeditionHistory(progress = ExpeditionProgress((1..6).toSet())))
        val trial = start(map, 7).win().resume()
        assertNull(trial.status().onward)
        assertTrue(trial.run.history.progress.wickUnlocked)
        assertTrue(trial.giveUp().visit(8)!!.equipment.companions.contains(Charm.WICK))
    }
}
