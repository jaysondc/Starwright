package com.starwright.game.logic

/** The tent reads current ownership each visit. Only the confirmed selection travels with Wren. */
class ExpeditionEquipment(
    progress: ExpeditionProgress,
    owned: Set<Charm>,
    private val inventory: Inventory,
) {
    val guardianGear = progress.guardianGear
    private val capacity = progress.capacity
    val charms = owned.filter { !it.familiar && (!guardianGear || it in Charms.campaignGear) }.toSet()
    val companions = if (guardianGear) owned.filter { it.familiar && it in Charms.campaignGear }.toSet()
        else if (progress.wickUnlocked) owned.filter { it.familiar }.toSet() + Charm.WICK else emptySet()
    val items = if (guardianGear) Items.campaignItems else Item.entries.filter { it == Item.DEWDROP || inventory[it] > 0 }
    val offersTemporaryDewdrop = !guardianGear && inventory[Item.DEWDROP] == 0

    /** Preserve order, dropping unavailable choices without filling empty slots. A first campaign visit packs the first supplies. */
    fun preselect(last: ExpeditionSetup = ExpeditionSetup()) = normalize(last, fillBelt = guardianGear && last.belt.isEmpty() && last.charms.isEmpty())

    fun lock(selection: ExpeditionSetup): ExpeditionSetup {
        val valid = normalize(selection, fillBelt = false)
        require(capacity.prepare(selection) == valid) { "Unavailable or duplicate expedition equipment" }
        return valid
    }

    private fun normalize(last: ExpeditionSetup, fillBelt: Boolean) = capacity.prepare(
        ExpeditionSetup(
            charms = last.charms.map { c -> Charms.upgrades[c]?.takeIf { it in charms } ?: c }
                .filter { it in charms }.distinct().take(capacity.charmSlots),
            belt = (if (fillBelt) items else last.belt.filter { it in items }).distinct().take(capacity.itemSlots),
            companion = last.companion?.takeIf { it in companions },
        )
    )
}
