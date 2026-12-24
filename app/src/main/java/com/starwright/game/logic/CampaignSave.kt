package com.starwright.game.logic

/** Presentation data that cannot be reconstructed from lifetime totals after a restart. */
data class PendingRewards(
    val xp: Int,
    val levelFrom: Int,
    val levelTo: Int,
    val equipment: Set<Charm>,
    val achievements: Map<Achievement, Int>,
)

/** One checkpoint owns all progression. A terminal live battle can be saved before settlement. */
sealed interface CampaignSave {
    data class MapState(
        val history: ExpeditionHistory = ExpeditionHistory(),
        val inventory: Inventory = Inventory.STARTING,
        val luck: Luck = Luck(),
        val lastSetup: ExpeditionSetup = ExpeditionSetup(),
    ) : CampaignSave {
        fun withGuardianGear(): MapState = copy(
            history = history.copy(progress = history.progress.copy(guardianGear = true)).backfillCampaignGear(),
        )

        fun prepare(area: Int) = Expedition.prepare(area, inventory, luck, history)

        fun preselect() = ExpeditionEquipment(history.progress, history.owned, inventory).preselect(lastSetup)
    }

    data class Active(
        val run: Expedition,
        val battle: BattleState?,
        val paused: Boolean = false,
        val lastSetup: ExpeditionSetup = run.setup ?: ExpeditionSetup(),
        val rewards: PendingRewards? = null,
    ) : CampaignSave {
        init {
            if (run.stage == ExpeditionStage.ENCOUNTER) {
                requireNotNull(battle)
                run.masteryEligible(battle) // validates live opponent and locked setup
            }
            if (run.stage in listOf(ExpeditionStage.RESULT, ExpeditionStage.RETRY, ExpeditionStage.DEFEAT)) {
                require(battle != null && battle.isOver && battle.enemy.id == run.enemyId)
                require((battle.phase == Phase.VICTORY) == (run.stage == ExpeditionStage.RESULT))
            }
        }

        /** RESULT/RETRY/DEFEAT are settlement markers. Never credit an already settled result. */
        fun settle(eliteRewards: Map<String, Charm> = Charms.eliteRewards): Active {
            if (run.stage != ExpeditionStage.ENCOUNTER || battle?.isOver != true) return this
            val finished = run.finish(battle, eliteRewards)
            val before = run.history
            val after = finished.history
            return copy(run = finished, rewards = PendingRewards(
                after.xp - before.xp, before.hero.level, after.hero.level,
                after.owned - before.owned,
                after.achievements.filter { (key, tier) -> before.achievements[key] != tier },
            ))
        }

        fun toMap(): MapState {
            require(run.stage in listOf(ExpeditionStage.COMPLETE, ExpeditionStage.DEFEAT,
                ExpeditionStage.ABANDONED, ExpeditionStage.PREPARATION))
            return MapState(run.history, run.inventory, run.luck, lastSetup)
        }
    }

    /** The last old-format fight stays independent of the chapter route. */
    data class Legacy(
        val profile: MapState,
        val battle: BattleState,
        val metadata: String,
        val settled: Boolean,
        val previouslySpent: Int = battle.spent.size,
    ) : CampaignSave {
        fun settle(): Legacy {
            if (settled || !battle.isOver) return this
            val won = battle.phase == Phase.VICTORY
            // Old saves already credited actions and spent items before the checkpoint.
            val inventory = if (won) battle.inventory else battle.inventory.addAll(battle.spent + battle.stolen)
            val result = battle.copy(inventory = inventory, spent = emptyList(), stolen = emptyList())
            var history = profile.history.leave(result.copy(spent = battle.spent.drop(previouslySpent)))
            if (won) history = history.creditWin(battle.enemy)
            val updated = profile.copy(history = history.withLegacyClears(), inventory = inventory, luck = battle.luck)
            return copy(profile = updated, battle = result, settled = true)
        }

        fun toMap(): MapState {
            check(settled)
            return profile
        }
    }
}

/** Applies the Adaptive difficulty setting, to a fight already under way too. */
internal fun CampaignSave.withAdaptive(on: Boolean): CampaignSave = when (this) {
    is CampaignSave.MapState -> copy(history = history.withAdaptive(on))
    is CampaignSave.Active -> if (run.history.adaptive.enabled == on) this else run.withAdaptive(on).let { next ->
        copy(run = next, battle = if (run.stage != ExpeditionStage.ENCOUNTER) battle
            else battle?.copy(damageBonusFifths = next.history.adaptive.active(next.area)))
    }
    is CampaignSave.Legacy -> copy(profile = profile.copy(history = profile.history.withAdaptive(on)))
}

private fun ExpeditionHistory.withLegacyClears(): ExpeditionHistory {
    val wins = stats.defeated.filterValues { it > 0 }.keys
    val cleared = Campaign.original.filter { Campaign.isRelit(it, wins) }.map { it.number }.toSet()
    return copy(progress = ExpeditionProgress(cleared))
}

internal fun migrateCampaign(old: Map<String, *>): CampaignSave {
    fun text(key: String) = old[key] as? String
    val loadout = Loadout.decode(text("loadout"))
    val beaten = text("beaten")?.split(',')?.filter { it.isNotBlank() }?.toSet()
        ?: Campaign.beatenFromCount(old["chapter1_cleared"] as? Int ?: 0)
    val stats = Stats.decode(text("stats"))
    val wins = stats.defeated.toMutableMap()
    beaten.forEach { wins[it] = maxOf(1, wins[it] ?: 0) }
    val xp = old["xp"] as? Int ?: wins.entries.sumOf { (id, count) ->
        val enemy = Campaign.originalEnemy(id) ?: return@sumOf 0
        val area = Campaign.chapterOf(enemy)?.number ?: return@sumOf 0
        if (count <= 0) 0 else Levels.xpForWin(area, enemy.role, true) +
            (count - 1) * Levels.xpForWin(area, enemy.role, false)
    }
    val history = ExpeditionHistory(
        xp, stats.copy(defeated = wins, seen = stats.seen + beaten),
        Achievement.decode(text("achievements")), loadout.owned,
    ).withLegacyClears().claimPastElites()
    val battle = BattleSave.decode(text("battle_in_progress"), Campaign::originalEnemy)
    val inventory = battle?.inventory ?: Inventory.decode(text("inventory")) ?: Inventory.STARTING
    val belt = text("packed")?.split(',')?.mapNotNull { name -> Item.entries.find { it.name == name } }
        ?: battle?.belt ?: Item.entries.take(3)
    val selection = ExpeditionSetup(loadout.equipped.filterNot { it.familiar }, belt,
        loadout.equipped.firstOrNull { it.familiar })
    val profile = CampaignSave.MapState(history.copy(discovered = history.discovered + inventory.counts.filterValues { it > 0 }.keys), inventory, Luck.decode(text("luck")),
        ExpeditionEquipment(history.progress, history.owned, inventory).preselect(selection))
    if (battle == null) return profile
    val meta = text("battle_in_progress_stage").orEmpty()
    val settled = battle.isOver && "ended=${battle.phase.name}" in meta.split(';')
    return CampaignSave.Legacy(profile, battle.copy(expeditionStats = history.stats), meta, settled)
}
