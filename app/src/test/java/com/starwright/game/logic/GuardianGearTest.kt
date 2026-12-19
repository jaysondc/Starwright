package com.starwright.game.logic

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GuardianGearTest {
    @Test fun guardiansAwardOnePieceOnlyAfterVictoryAndUpgradesReplaceIt() {
        val initial = CampaignSave.MapState().withGuardianGear().history
        assertEquals(setOf(Charm.TRAIL_RATION), initial.owned)
        assertEquals(2, initial.progress.capacity.charmSlots)
        assertEquals(0, initial.progress.capacity.enhancedSlots)
        val first = Campaign.required(Campaign.chapter1).last()
        val opening = BattleEngine.start(first, Random(1))
        assertFalse(Charm.BRASS_SPURS in initial.enter(opening).owned)
        val won = initial.copy(stats = Stats(defeated = mapOf(first.id to 1))).creditWin(first)
        assertTrue(Charm.BRASS_SPURS in won.owned)
        val oldProgress = ExpeditionProgress(relit = (1..20).toSet())
        val restored = CampaignSave.MapState(history = initial.copy(progress = oldProgress)).withGuardianGear()
        assertTrue(Charm.TANSY in restored.history.owned)
        assertTrue(Charm.WAYFARER_LEDGER in restored.history.owned)
        assertFalse(Charm.PAINTER_LEDGER in restored.history.owned)
        assertEquals(30, Charms.guardianReward.size)
    }

    @Test fun suppliesTravelAutomaticallyAndPurifyPreservesSeals() {
        val profile = CampaignSave.MapState(inventory = Inventory.STARTING.add(Item.DEWDROP)).withGuardianGear()
        val opening = profile.prepare(1).depart(profile.preselect(), Random(2)).start!!
        assertTrue(opening.guardianGear)
        assertEquals(Items.campaignItems, opening.belt)
        val board = opening.board.withHazard(listOf(0, 1, 2, 3), Hazard.ROOTED)
            .withHazard(listOf(4), Hazard.HOLLOWED, resistant = true)
        val hurt = opening.copy(heroHp = 10, board = board, muted = 2, scorch = 3)
        val purified = BattleEngine.useItem(hurt, Item.LANTERN_OIL)
        assertEquals(0, purified.muted)
        assertEquals(0, purified.scorch)
        assertEquals(listOf(4), purified.board.hazardPositions)
        val healed = BattleEngine.useItem(purified, Item.DEWDROP)
        assertEquals(18, healed.heroHp)
        val ember = BattleEngine.useItem(healed, Item.EMBER_VIAL)
        assertTrue(ember.emberReady)
    }

    @Test fun hollowResistancePreservesDirectDamageAndCompanionStateSaves() {
        val enemy = Campaign.chapter1.battles.first()
        val start = BattleEngine.start(enemy, Random(3), charms = listOf(Charm.STONE_SCRIPT))
            .copy(guardianGear = true, phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Hollow(3, 4),
                companion = Charm.TANSY, familiarCharge = Charms.FAMILIAR_TURNS)
        val turn = BattleEngine.enemyTurn(start, Random(4))
        assertTrue(turn.board.hazardPositions.isEmpty())
        assertEquals(start.heroHp - 4, turn.heroHp)
        assertEquals(start.inventory[Item.DEWDROP] + 1, turn.inventory[Item.DEWDROP])
        val restored = BattleSave.decode(BattleSave.encode(turn)) { enemy }!!
        assertTrue(restored.guardianGear)
        assertEquals(Charm.TANSY, restored.companion)
    }
}
