package com.starwright.game.logic

import com.starwright.game.ui.info.InfoText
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

    @Test fun allSuppliesTravelEvenWithAnOldBeltOrPausedSave() {
        val profile = CampaignSave.MapState(inventory = Inventory.STARTING.add(Item.BLANK_PAGE)).withGuardianGear()
        val visit = com.starwright.game.ui.TentVisit(1, profile)
        val old = visit.selection.copy(belt = Items.potions)
        assertEquals(Items.campaignItems, visit.select(old).selection.belt)
        val run = profile.prepare(1).depart(old, Random(2))
        val save = ExpeditionSave.encode(CampaignSave.Active(run, run.start, paused = true))
            .replace(Items.campaignItems.joinToString(","), Items.potions.joinToString(","))
        val restored = ExpeditionSave.decode(save) as CampaignSave.Active
        assertEquals(Items.campaignItems, restored.run.setup!!.belt)
        assertEquals(Items.campaignItems, restored.run.start!!.belt)
        assertEquals(1, restored.battle!!.available(Item.BLANK_PAGE))
    }

    @Test fun tansyScalesWithTheCurrentFightEvenAtTheDewdropCap() {
        for ((area, shield) in listOf(4 to 4, 10 to 4, 11 to 8, 20 to 8, 21 to 12, 30 to 12)) {
            val enemy = Campaign.chapter(area)!!.battles.first()
            val full = Inventory(mapOf(Item.DEWDROP to Item.DEWDROP.cap))
            val ready = BattleEngine.start(enemy, Random(3), full).copy(
                phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Strike(2, 2), ward = 5,
                companion = Charm.TANSY, familiarCharge = Charms.FAMILIAR_TURNS, guardianGear = true,
            )
            val turn = BattleEngine.enemyTurn(ready, Random(4))
            assertEquals(3 + shield, turn.ward)
            assertEquals(full, turn.inventory)
            assertEquals(0, turn.familiarCharge)
            assertTrue(turn.message.contains("$shield Ward"))
            assertTrue(InfoText.familiar(Charm.TANSY, turn).lines.first().contains("*$shield* {Ward}"))
            val resumed = BattleSave.decode(BattleSave.encode(turn), Campaign::byId)!!
            assertEquals(turn.ward, resumed.ward)
            assertEquals(0, resumed.familiarCharge)
        }
    }

    @Test fun tansyDoesNotShieldEarlyOrRescueALethalHit() {
        val enemy = Campaign.chapter(21)!!.battles.first()
        val opening = BattleEngine.start(enemy, Random(1)).copy(
            phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Strike(5, 5), ward = 0,
            companion = Charm.TANSY, familiarCharge = Charms.FAMILIAR_TURNS - 1,
        )
        val early = BattleEngine.enemyTurn(opening, Random(2))
        assertEquals(0, early.ward)
        assertEquals(opening.inventory, early.inventory)
        val lethal = BattleEngine.enemyTurn(opening.copy(heroHp = 1, familiarCharge = Charms.FAMILIAR_TURNS), Random(2))
        assertEquals(Phase.DEFEAT, lethal.phase)
        assertEquals(0, lethal.ward)
        assertEquals(opening.inventory, lethal.inventory)
    }

    @Test fun hollowResistancePreservesDirectDamageAndCompanionStateSaves() {
        val enemy = Campaign.chapter1.battles.first()
        val start = BattleEngine.start(enemy, Random(3), charms = listOf(Charm.STONE_SCRIPT))
            .copy(guardianGear = true, phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Hollow(3, 4),
                companion = Charm.TANSY, familiarCharge = Charms.FAMILIAR_TURNS)
        val turn = BattleEngine.enemyTurn(start, Random(4))
        assertTrue(turn.board.hazardPositions.isEmpty())
        assertEquals(start.heroHp - 4, turn.heroHp)
        assertEquals(4, turn.ward)
        assertEquals(start.inventory[Item.DEWDROP] + 1, turn.inventory[Item.DEWDROP])
        val restored = BattleSave.decode(BattleSave.encode(turn)) { enemy }!!
        assertTrue(restored.guardianGear)
        assertEquals(Charm.TANSY, restored.companion)
    }

    @Test fun campaignDropsReachTheAutomaticBeltAndSpecialsShareOneAction() {
        val rng = Random(48)
        val profile = CampaignSave.MapState().withGuardianGear()
        val opening = profile.prepare(1).depart(profile.preselect(), rng).start!!
        val drops = Campaign.battles.flatMap { enemy ->
            val state = opening.copy(enemy = enemy)
            List(100) { BattleEngine.rollDrops(state, rng).first }.flatten()
        }.toSet()
        assertEquals(Item.entries.toSet(), drops)
        val stock = opening.copy(inventory = Inventory().addAll(drops.toList()), heroHp = 1)
        val seeded = BattleEngine.useItem(stock, Item.STARSEED, listOf(0))
        assertEquals(StarKind.STAR, seeded.board[0].star)
        assertFalse(BattleEngine.canUse(seeded, Item.QUIET_BELL))
        assertTrue(BattleEngine.canUse(seeded, Item.DEWDROP))
        val again = BattleEngine.enemyTurn(seeded.copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Rest), rng)
        assertTrue(BattleEngine.canUse(again, Item.QUIET_BELL))
    }
}
