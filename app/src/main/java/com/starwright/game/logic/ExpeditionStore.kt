package com.starwright.game.logic

import android.content.SharedPreferences

/** Call on the save worker. Keep the previous save keys intact for migration recovery. */
class ExpeditionStore internal constructor(
    private val read: () -> Map<String, *>,
    private val commit: (String) -> Boolean,
) {
    constructor(prefs: SharedPreferences) : this(
        { prefs.all },
        { value -> prefs.edit().putString(ExpeditionSave.KEY, value).commit() },
    )

    /** Never overwrite an unrecognized or damaged checkpoint with an older migration. */
    @Synchronized
    fun load(): CampaignSave {
        val values = read()
        if (ExpeditionSave.KEY in values) return ExpeditionSave.decode(values.getValue(ExpeditionSave.KEY) as String)
        return migrateCampaign(values).also(::save)
    }

    @Synchronized
    fun save(checkpoint: CampaignSave) {
        check(commit(ExpeditionSave.encode(checkpoint))) { "Campaign checkpoint was not committed" }
    }

    /** Persist the terminal battle first. If interrupted, repeat from that exact roll. */
    @Synchronized
    fun settle(checkpoint: CampaignSave, eliteRewards: Map<String, Charm> = Charms.eliteRewards): CampaignSave {
        val settled = when (checkpoint) {
            is CampaignSave.Active -> checkpoint.settle(eliteRewards)
            is CampaignSave.Legacy -> checkpoint.settle()
            is CampaignSave.MapState -> checkpoint
        }
        if (settled !== checkpoint) {
            save(checkpoint)
            save(settled)
        }
        return settled
    }
}
