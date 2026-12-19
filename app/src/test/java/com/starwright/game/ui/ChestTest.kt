package com.starwright.game.ui

import com.starwright.game.logic.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ChestTest {
    @Test fun oneHomeForEachPiece() {
        val charms = tentCharms(emptySet())
        assertEquals(Items.potions.toSet() + Item.BLANK_PAGE, Items.campaignItems.toSet())
        assertEquals(4, Items.campaignItems.size)
        assertEquals(Charms.campaignGear.filterNot { it.familiar || it in Charms.upgrades.values }.toSet(), charms.toSet())
        assertEquals(charms.size, charms.distinct().size)
    }

    @Test fun anUpgradeTakesItsBasesCellAndSlot() {
        val (base, upgrade) = Charms.upgrades.entries.first { it.key in Charms.campaignGear }.toPair()
        val shown = tentCharms(setOf(base, upgrade))
        assertTrue(upgrade in shown)
        assertFalse(base in shown)
        assertEquals(tentCharms(setOf(base)).indexOf(base), shown.indexOf(upgrade))
        assertEquals(tentCharms(emptySet()).size, shown.size)
        val history = ExpeditionHistory(progress = ExpeditionProgress((1..10).toSet(), setOf(1)), owned = setOf(base, upgrade))
        val visit = TentVisit(1, CampaignSave.MapState(history, lastSetup = ExpeditionSetup(listOf(base))))
        assertEquals(listOf(upgrade), visit.selection.charms)
    }

    @Test fun aSpentLastDoseStaysDiscovered() {
        val opening = BattleEngine.start(Campaign.battles.first(), Random(3))
        val history = ExpeditionHistory().leave(opening.copy(spent = listOf(Item.QUIET_BELL)))
        val save = CampaignSave.MapState(history)
        val loaded = ExpeditionSave.decode(ExpeditionSave.encode(save)) as CampaignSave.MapState
        assertTrue(Item.QUIET_BELL in loaded.history.discovered)
        assertFalse(Item.QUIET_BELL in TentVisit(1, loaded).equipment.items)
        assertFalse(Item.STARSEED in loaded.history.discovered)
    }

    @Test fun preDiscoveryCheckpointKeepsStockAndStartingItems() {
        val old = CampaignSave.MapState(inventory = Inventory().add(Item.STARSEED))
        val data = ExpeditionSave.encode(old).lines().filterNot { it.startsWith("discovered=") }.joinToString("\n")
        val migrated = ExpeditionSave.decode(data) as CampaignSave.MapState
        assertEquals(Inventory.STARTING.counts.keys + Item.STARSEED, migrated.history.discovered)
    }

    @Test fun fullCordSwapPreservesEnhancementAndCompanion() {
        val progress = ExpeditionProgress((1..10).toSet(), setOf(1))
        val history = ExpeditionHistory(progress = progress, owned = Charm.entries.toSet())
        val tent = TentVisit(1, CampaignSave.MapState(history))
        val packed = tent.select(ExpeditionSetup(listOf(Charm.THREAD, Charm.CLASP, Charm.WAGER),
            chestItems.take(3), Charm.WICK))
        val changed = packed.select(packed.selection.copy(charms = listOf(Charm.THREAD, Charm.TELESCOPE, Charm.WAGER),
            companion = Charm.PIP))
        val battle = changed.depart(Random(7), BoardShape.WIDE, BattleEngine.ANY_BOARD).battle!!
        assertTrue(battle.isEnhanced(Charm.THREAD))
        assertFalse(battle.isEnhanced(Charm.TELESCOPE))
        assertEquals(Charm.PIP, battle.companion)
        assertEquals(Charm.WICK, packed.selection.companion)
    }
}
