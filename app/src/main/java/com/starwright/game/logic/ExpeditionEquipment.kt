package com.starwright.game.logic

/** The tent reads current ownership each visit. Only the confirmed selection travels with Wren. */
class ExpeditionEquipment(
    progress: ExpeditionProgress,
    owned: Set<Charm>,
    private val inventory: Inventory,
) {
    private val capacity = progress.capacity
    val charms = owned.filterNot { it.familiar }.toSet()
    val companions = if (progress.wickUnlocked) owned.filter { it.familiar }.toSet() + Charm.WICK else emptySet()
    val items = Item.entries.filter { it == Item.DEWDROP || inventory[it] > 0 }
    val offersTemporaryDewdrop = inventory[Item.DEWDROP] == 0

    /** Preserve order, dropping unavailable choices without filling empty slots. */
    fun preselect(last: ExpeditionSetup = ExpeditionSetup()) = capacity.prepare(
        ExpeditionSetup(
            charms = last.charms.map { c -> Charms.upgrades[c]?.takeIf { it in charms } ?: c }
                .filter { it in charms }.distinct().take(capacity.charmSlots),
            belt = last.belt.filter { it in items }.distinct().take(capacity.itemSlots),
            companion = last.companion?.takeIf { it in companions },
        )
    )

    fun lock(selection: ExpeditionSetup): ExpeditionSetup {
        val valid = preselect(selection)
        require(capacity.prepare(selection) == valid) { "Unavailable or duplicate expedition equipment" }
        return valid
    }
}
