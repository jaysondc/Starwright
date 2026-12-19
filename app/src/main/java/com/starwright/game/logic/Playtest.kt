package com.starwright.game.logic

/** The playtest file is independent of the expedition store. A null write selects the personal file. */
internal class Playtest(
    private val read: () -> String?,
    private val write: (String?) -> Unit,
) {
    fun load(): Pair<Int, CampaignSave>? = read()?.let { value ->
        val act = value.substringBefore('|').toIntOrNull()
        if (act != 2 && act != 3) return null
        runCatching { act to ExpeditionSave.decode(value.substringAfter('|')) }.getOrNull()
    }

    /** Freeze both the checkpoint and destination before the save worker can be delayed. */
    fun pendingWrite(act: Int, checkpoint: CampaignSave, personal: ExpeditionStore): () -> Unit =
        if (act == 0) ({ personal.save(checkpoint) }) else ({ save(act, checkpoint) })

    fun save(act: Int, checkpoint: CampaignSave) {
        require(act == 2 || act == 3)
        write("$act|" + ExpeditionSave.encode(checkpoint))
    }

    fun restore() = write(null)

    companion object {
        /** Five masteries per previous act. Grant one win per required fight and per mastered elite. */
        fun ready(act: Int): CampaignSave.MapState {
            require(act == 2 || act == 3)
            val prior = Campaign.chapters.filter { it.act.number < act }
            val cleared = prior.map { it.number }.toSet()
            val mastered = cleared.filter { (it - 1) % 10 < 5 }.toSet()
            val wins = prior.flatMap { c -> if (c.number in mastered) c.battles else Campaign.required(c) }
            val ids = wins.map { it.id }.toSet()
            val inventory = Inventory(Items.potions.associateWith { 5 } + if (act == 3) mapOf(Item.BLANK_PAGE to 1) else emptyMap())
            val stats = Stats(battlesWon = ids.size, defeated = ids.associateWith { 1 }, seen = ids).noteInventory(inventory)
            val history = ExpeditionHistory(
                xp = wins.sumOf { Campaign.chapterOf(it)!!.xp(it, true) },
                stats = stats,
                achievements = Achievement.newlyReached(stats, emptyMap()).associate { it.achievement to it.tier },
                progress = ExpeditionProgress(cleared, mastered, guardianGear = true),
                areas = cleared.associateWith { AreaRecords(completions = 1) },
                discovered = inventory.counts.keys,
            ).backfillCampaignGear()
            val setup = ExpeditionSetup(listOf(Charm.BRASS_SPURS, if (act == 2) Charm.PRISM_CHAIN else Charm.PRISM_STAFF),
                companion = if (act == 2) Charm.MOTH_GUIDE else Charm.LARK_MENTOR)
            return CampaignSave.MapState(history, inventory, lastSetup = setup)
        }
    }
}
