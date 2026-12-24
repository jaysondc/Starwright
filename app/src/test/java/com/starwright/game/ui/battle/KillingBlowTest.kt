package com.starwright.game.ui.battle

import com.starwright.game.logic.Campaign
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.OverkillGrade
import com.starwright.game.logic.Role
import com.starwright.game.ui.art.wren.CLIPS
import com.starwright.game.ui.art.wren.WrenRig
import com.starwright.game.ui.fakeStrike
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KillingBlowTest {
    private val foes = Campaign.battles
    private fun strike(tier: Int, grade: OverkillGrade? = null) = fakeStrike("STAR", 10)!!.copy(tier = tier, grade = grade)
    private fun plan(e: EnemyDef, tier: Int = 2, grade: OverkillGrade? = null) = KillingBlows.plan(e, strike(tier, grade))

    @Test fun bossesGetEverything() = foes.filter { it.boss && !it.companion }.forEach {
        val p = plan(it)
        assertEquals(it.id, KillingBlows.CUT_IN_MS, p.cutInMs)
        assertEquals(it.id, KillingBlows.SILENCE_MS, p.silenceMs)
        assertEquals(it.id, if (it.id in KillingBlows.gentle) KillMoment.SOFT_LIGHT else KillMoment.WHITE, p.landing)
    }

    @Test fun elitesAndRequiredFightsGetTheSilenceAndTheHit() = foes.filter { it.role != Role.REGULAR && !it.boss && !it.companion }.forEach {
        assertEquals(it.id, KillPlan(0, KillingBlows.SILENCE_MS, KillMoment.WHITE), plan(it, grade = OverkillGrade.SUPERNOVA))
    }

    @Test fun ordinaryFoesNeedABigOverkill() {
        val foe = foes.first { it.role == Role.REGULAR && !it.companion }
        assertEquals(KillPlan(), plan(foe))
        assertEquals(KillPlan(), plan(foe, grade = OverkillGrade.ECLIPSE))
        assertEquals(KillPlan(KillingBlows.CUT_IN_MS), plan(foe, grade = OverkillGrade.STARFALL))
    }

    @Test fun theLongestAttacksGetNoCutIn() = foes.forEach { assertEquals(it.id, 0, plan(it, tier = 5, grade = OverkillGrade.SUPERNOVA).cutInMs) }

    @Test fun theFreezeHoldsForThreeSecondsAndLittleElseIsAdded() = foes.filterNot { it.companion }.forEach {
        val plan = plan(it, grade = OverkillGrade.SUPERNOVA)
        assertTrue(it.id, plan.cutInMs == 0 || plan.cutInMs == 3000)
        assertTrue(it.id, plan.totalMs - plan.cutInMs <= 1000)
    }

    @Test fun aCompanionIsNeverStruckDown() = foes.filter { it.companion }.forEach { assertNull(it.id, plan(it).landing); assertEquals(0, plan(it).silenceMs) }

    @Test fun gentleFoesExist() = KillingBlows.gentle.forEach { id -> assertTrue(id, foes.any { it.id == id && it.boss }) }

    @Test fun everyBossAndNobodyElseHasAnIntro() {
        WrenRig.ensure()
        foes.forEach { foe ->
            val intro = BossIntros.of(foe)
            if (!foe.boss) { assertNull(foe.id, intro); return@forEach }
            assertNotNull(foe.id, intro)
            intro!!.clip?.let { assertTrue("${foe.id}: $it", it in CLIPS) }
            // The cards they replace ran 4.6 seconds, so no fight starts later than it did.
            assertTrue(foe.id, intro.fullMs <= 3000)
            assertTrue(foe.id, intro.fullMs > BossIntros.WREN_AT + BossIntros.OUT_MS - 1)
        }
        assertEquals(30, foes.count { it.boss })
    }

    @Test fun stillFramesShowEachPart() {
        for (total in foes.mapNotNull { BossIntros.of(it)?.fullMs }.toSet()) {
            assertTrue(stillAt(100f, false, total) < BossIntros.WHOLE_AT)
            assertTrue(stillAt(1000f, false, total) in BossIntros.NAME_AT.toFloat()..BossIntros.WREN_AT.toFloat())
            // One frame holds from Wren's panel to the end, before anything leaves.
            assertEquals(stillAt(1800f, false, total), stillAt(total.toFloat(), false, total), 0f)
            assertTrue(stillAt(total.toFloat(), false, total) <= total - BossIntros.OUT_MS)
        }
    }

    @Test fun aMetBossIsRememberedInTheSave() {
        val fresh = com.starwright.game.logic.ExpeditionHistory()
        val keys = foes.filter { it.boss }.map { BossIntros.metKey(it.id) }.toSet()
        // The save joins these with commas, one line each.
        assertTrue(keys.none { ',' in it || '\n' in it || '=' in it })
        val save = com.starwright.game.logic.CampaignSave.MapState(fresh.copy(heard = keys))
        val back = com.starwright.game.logic.ExpeditionSave.decode(com.starwright.game.logic.ExpeditionSave.encode(save))
        assertEquals(keys, (back as com.starwright.game.logic.CampaignSave.MapState).history.heard)
    }
}
