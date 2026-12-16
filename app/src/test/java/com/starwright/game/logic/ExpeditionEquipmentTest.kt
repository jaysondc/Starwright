package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExpeditionEquipmentTest {
    private val dew = Item.DEWDROP
    private val vial = Item.EMBER_VIAL
    private val full = ExpeditionProgress((1..10).toSet(), setOf(1))
    private val owned = setOf(Charm.FEATHER, Charm.LENS, Charm.PIP)
    private val healing = ExpeditionSetup(belt = listOf(dew))

    private fun begin(stock: Inventory = Inventory(), gear: ExpeditionSetup = healing, area: Int = 1): Expedition {
        val prep = Expedition.prepare(area, stock, history = ExpeditionHistory(progress = full, owned = owned))
        return prep.depart(gear, Random(2))
    }

    private fun heal(state: BattleState) =
        BattleEngine.useItem(state.copy(heroHp = 1, itemUsed = false), dew)

    @Test fun preselectionKeepsValidOrderAndRefreshesEnhancements() {
        val tent = ExpeditionEquipment(full, owned, Inventory())
        val last = ExpeditionSetup(listOf(Charm.LENS, Charm.THIMBLE, Charm.FEATHER), listOf(vial, dew), Charm.PIP)
        val selected = tent.preselect(last)
        assertEquals(listOf(Charm.LENS, Charm.FEATHER), selected.charms)
        assertEquals(listOf(dew), selected.belt)
        assertEquals(Charm.PIP, selected.companion)
        assertEquals(1, selected.enhancedSlots)
        val swapped = selected.copy(charms = selected.charms.reversed(), companion = null)
        val run = begin(gear = swapped)
        assertTrue(run.start!!.isEnhanced(Charm.FEATHER))
        assertNull(run.start!!.familiar)
        assertEquals(swapped, tent.preselect(run.setup!!))
        assertThrows(IllegalArgumentException::class.java) {
            run.finish(run.start!!.copy(phase = Phase.VICTORY, charms = selected.charms))
        }
    }

    @Test fun rejectInvalidChoicesAndAllowEmptySlots() {
        val tent = ExpeditionEquipment(ExpeditionProgress(), owned, Inventory.STARTING)
        assertEquals(ExpeditionSetup(), tent.lock(ExpeditionSetup()))
        assertThrows(IllegalArgumentException::class.java) { tent.lock(healing.copy(belt = listOf(dew, vial))) }
        assertThrows(IllegalArgumentException::class.java) { tent.lock(healing.copy(companion = Charm.PIP)) }
        assertThrows(IllegalArgumentException::class.java) { begin(gear = healing.copy(belt = listOf(vial))) }
        assertThrows(IllegalArgumentException::class.java) { begin(gear = healing.copy(belt = listOf(dew, dew))) }
        assertThrows(IllegalArgumentException::class.java) { begin(gear = healing.copy(charms = listOf(Charm.THIMBLE))) }
        assertThrows(IllegalArgumentException::class.java) { begin(gear = healing.copy(companion = Charm.LENS)) }
        assertThrows(IllegalArgumentException::class.java) {
            begin(gear = healing.copy(charms = listOf(Charm.WICK), companion = Charm.PIP))
        }
    }

    @Test fun companionsUseTheirOwnSlot() {
        for (friend in listOf(Charm.WICK, Charm.PIP)) {
            val state = begin(gear = healing.copy(companion = friend)).start!!
            assertEquals(friend, state.familiar)
            assertTrue(state.charms.isEmpty())
            assertEquals(1, BattleEngine.newLetters(state, Random(1)).familiarCharge)
        }
    }

    @Test fun lastOwnedDewdropStaysSpentAfterFleeAndRetry() {
        val run = begin(Inventory.STARTING)
        val spent = heal(run.start!!)
        assertEquals(0, spent.available(dew))
        val fled = run.abandon(spent)
        assertEquals(0, fled.inventory[dew])
        assertTrue(begin(fled.inventory).temporaryDewdrop)
        val retry = run.finish(spent.copy(phase = Phase.DEFEAT)).retry()
        assertEquals(0, retry.start!!.available(dew))
    }

    @Test fun temporarySupplyIsOptionalAndNeverRefillsOnRetry() {
        assertFalse(begin(gear = ExpeditionSetup()).temporaryDewdrop)
        val run = begin()
        assertEquals(1, run.start!!.available(dew))
        val spent = heal(run.start!!)
        assertTrue(spent.itemUsed)
        assertEquals(listOf(dew), spent.spent)
        assertEquals(Inventory(), spent.inventory)
        val retry = run.finish(spent.copy(phase = Phase.DEFEAT)).retry()
        assertFalse(retry.temporaryDewdrop)
        assertEquals(0, retry.start!!.available(dew))
        assertFalse(run.abandon(run.start).temporaryDewdrop)
    }

    @Test fun dropsPersistButOnlyPackedTypesAreUsableAndFreeDoseGoesFirst() {
        val run = begin()
        val drops = listOf(dew, vial)
        val result = run.finish(run.start!!.copy(phase = Phase.VICTORY, drops = drops,
            inventory = Inventory().addAll(drops)))
        assertEquals(1, result.inventory[vial])
        val walk = result.leaveResult()
        val next = walk.arrive(Random(1), HeroStats.BASE)
        val active = next.start!!
        assertEquals(0, active.available(vial))
        assertEquals(2, active.available(dew))
        val spent = heal(active)
        assertEquals(1, spent.inventory[dew])
        assertEquals(0, heal(spent).inventory[dew])
        val fled = next.abandon(spent)
        assertFalse(begin(fled.inventory).temporaryDewdrop)
        assertTrue(vial in ExpeditionEquipment(full, owned, fled.inventory).items)
    }

    @Test fun unusedDoseExpiresOnVictoryOrDefeat() {
        val run = begin(area = 7)
        val won = run.finish(run.start!!.copy(phase = Phase.VICTORY)).leaveResult()
        assertFalse(won.temporaryDewdrop)
        assertEquals(Inventory(), won.inventory)
        var attempt = run
        repeat(2) { attempt = attempt.finish(attempt.start!!.copy(phase = Phase.DEFEAT)).retry() }
        assertTrue(attempt.temporaryDewdrop)
        val lost = attempt.finish(attempt.start!!.copy(phase = Phase.DEFEAT))
        assertFalse(lost.temporaryDewdrop)
        assertEquals(Inventory(), lost.inventory)
    }
}
