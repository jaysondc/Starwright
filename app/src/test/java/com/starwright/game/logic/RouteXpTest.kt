package com.starwright.game.logic

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class RouteXpTest {
    @Test fun requiredBudgetsStayFixedAndElitesAddOneEighth() {
        for (chapter in Campaign.chapters) {
            val old = Campaign.required(Campaign.route(chapter.number, true))
            val budget = old.sumOf { Levels.xpForWin(chapter.number, it.role, true) }
            assertEquals(budget, Campaign.required(chapter).sumOf { chapter.xp(it, true) })
            for (e in chapter.battles) {
                val full = chapter.xp(e, true)
                if (e.role == Role.ELITE) assertEquals((budget + 4) / 8, full)
                assertEquals((full + 1) / 2, chapter.xp(e, false))
            }
        }
    }

    @Test fun missingRouteMarkerKeepsOriginalForkAndEquipment() {
        val rng = Random(12)
        val profile = CampaignSave.MapState().withGuardianGear()
        var run = profile.prepare(2).depart(profile.preselect(), rng)
        val old = ExpeditionSave.encode(CampaignSave.Active(run, run.start))
            .lines().filterNot { it.startsWith("originalRoute=") }.joinToString("\n")
        run = (ExpeditionSave.decode(old) as CampaignSave.Active).run
        assertTrue(run.originalRoute)
        repeat(3) {
            run = run.finish(run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0)).leaveResult()
            if (it < 2) run = run.arrive(rng)
        }
        assertEquals(ExpeditionStage.FORK, run.stage)
        run = run.chooseRoute(true).arrive(rng)
        assertEquals("old_snapjaw", run.enemyId)
        assertEquals(Role.ELITE, run.start!!.enemy.role)
        val saved = CampaignSave.Active(run, run.start)
        assertEquals(saved, ExpeditionSave.decode(ExpeditionSave.encode(saved)))
        assertEquals("marsh_mother", run.finish(run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0)).leaveResult().enemyId)
    }
}
