package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class MasteryTest {
    private val rng = Random(143)
    private fun profile(n: Int): CampaignSave.MapState {
        val marks = (1..n).toSet()
        return CampaignSave.MapState(history = ExpeditionHistory(
            progress = ExpeditionProgress(marks, marks, guardianGear = true))).withGuardianGear()
    }

    @Test fun thresholdsAndEquippedOrderSurviveCheckpoints() {
        for ((n, slots) in listOf(0 to 0, 2 to 0, 3 to 1, 9 to 1, 10 to 2, 20 to 2)) {
            val map = profile(n)
            assertEquals(slots, map.history.progress.capacity.enhancedSlots)
        }
        val map = profile(3)
        val pair = listOf(Charm.BRASS_SPURS, Charm.PAINTER_LEDGER)
        for (order in listOf(pair, pair.reversed())) {
            val run = map.prepare(1).depart(ExpeditionSetup(order), rng)
            val save = CampaignSave.Active(run, run.start)
            val restored = ExpeditionSave.decode(ExpeditionSave.encode(save)) as CampaignSave.Active
            assertEquals(2, restored.battle!!.tier(order.first()))
            assertEquals(1, restored.battle!!.tier(order.last()))
            assertEquals(order, restored.run.setup!!.charms)
        }
    }

    @Test fun everyGuardianCharmHasAnExtraTier() {
        for (charm in Charms.campaignGear.filterNot { it.familiar }) {
            val base = Charms.baseOf(charm) ?: charm
            assertEquals(charm.baseLevel + 1, listOf(charm).tier(base, 1))
            assertNotEquals(charm.effect, charm.upgradedEffect)
        }
    }

    @Test fun suppliesExpireAndSpentRationsStaySpentOnRetry() {
        val run = profile(3).prepare(1).depart(ExpeditionSetup(listOf(Charm.TRAIL_RATION), belt = listOf(Item.DEWDROP)), rng)
        val opening = run.start!!
        assertEquals(3, opening.available(Item.DEWDROP))
        val used = BattleEngine.useItem(opening.copy(heroHp = 1), Item.DEWDROP)
        assertEquals(opening.inventory, used.inventory)
        val retry = run.finish(used.copy(phase = Phase.DEFEAT)).retry()
        assertEquals(2, retry.start!!.available(Item.DEWDROP))
        val paused = CampaignSave.Active(retry, retry.start)
        val restored = ExpeditionSave.decode(ExpeditionSave.encode(paused)) as CampaignSave.Active
        assertEquals(1, restored.run.bonusDewdrops)
        assertEquals(0, restored.run.abandon(restored.battle).bonusDewdrops)
    }

    @Test fun broochAndAnchorOnlyStopTheFirstHitAndFreeze() {
        val start = BattleEngine.start(Campaign.battles.first(), rng,
            charms = listOf(Charm.STEADY_BROOCH, Charm.ANCHOR_SCRIPT), enhancedSlots = 2)
        fun freeze(s: BattleState) = BattleEngine.enemyTurn(s.copy(phase = Phase.ENEMY_TURN,
            forcedMove = EnemyMove.Freeze(2, 7)), rng)
        val first = freeze(start)
        assertEquals(start.heroHp - 3, first.heroHp)
        assertTrue(first.board.hazardPositions.isEmpty())
        val second = freeze(BattleSave.decode(BattleSave.encode(first), Campaign::byId)!!)
        assertEquals(first.heroHp - 7, second.heroHp)
        assertEquals(2, second.board.hazardPositions.size)
    }

    @Test fun healingAndWardUseEffectiveLevel() {
        val s = BattleEngine.start(Campaign.battles.first(), rng,
            charms = listOf(Charm.WELL_ATLAS, Charm.CLEAR_MIRROR), enhancedSlots = 2).copy(guardianGear = true)
        assertEquals(14, BattleEngine.dewdropHeal(s))
        assertEquals(4, s.ward)
    }

    @Test fun offenseUsesTheSameEffectiveTierInPreviewAndCast() {
        val words = WordList.parse(sequenceOf("word:n", "good:a", "look:v"))
        fun select(charm: Charm, text: String): BattleState {
            val s = BattleEngine.start(Campaign.battles.first().copy(maxHp = 300), rng,
                charms = listOf(charm), enhancedSlots = 1)
            return s.copy(board = s.board.copy(tiles = s.board.tiles.mapIndexed { i, tile ->
                if (i < text.length) tile.copy(letter = text[i]) else tile
            }), selection = text.indices.toList())
        }
        for ((charm, amount) in listOf(Charm.BRASS_SPURS to 3, Charm.CLOCK_ENGINE to 4)) {
            val s = select(charm, "WORD")
            val hit = BattleEngine.preview(s, words)
            assertEquals(amount, hit.parts.flat)
            assertEquals(hit.totalDamage, s.enemyHp - BattleEngine.cast(s, words, rng).enemyHp)
        }
        assertEquals(75, BattleEngine.preview(select(Charm.LEXICON_CASE, "WORD"), words).parts.boostPct)
        assertEquals(65, BattleEngine.preview(select(Charm.TWIN_CROWN, "GOOD"), words).parts.boostPct)
        assertTrue(BattleEngine.cast(select(Charm.PAINTER_LEDGER, "LOOK"), words, rng).ledgerReady)
        assertTrue(BattleEngine.cast(select(Charm.WAYFARER_LEDGER, "GOOD"), words, rng).ledgerReady)
    }

    @Test fun cloudStartsOnceAndDoesNotExcuseRedraw() {
        val run = profile(10).prepare(1).depart(ExpeditionSetup(listOf(Charm.CLOUD_CAP)), rng)
        val s = run.start!!
        assertEquals(1, s.board.tiles.count { it.star == StarKind.NEBULA })
        assertFalse(run.masteryEligible(BattleEngine.newLetters(s, rng)))
        val carried = s.copy(phase = Phase.VICTORY, enemyHp = 0)
        val next = run.finish(carried).leaveResult().arrive(rng)
        assertEquals(s.board, next.start!!.board)
    }
}
