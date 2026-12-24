package com.starwright.game.logic

private val byLength = compareBy<WordRecord> { it.word.length }.thenBy { it.damage }
private val byPower = compareBy<WordRecord> { it.damage }.thenBy { it.word.length }

internal fun longer(a: WordRecord?, b: WordRecord?) = listOfNotNull(a, b).maxWithOrNull(byLength)

internal fun ExpeditionRecords.include(battle: BattleState): ExpeditionRecords {
    val best = battle.bestWord?.let { WordRecord(it.word, it.damage) }
    return copy(
        turns = turns + battle.turn,
        damageTaken = damageTaken + battle.damageTaken,
        itemsUsed = itemsUsed + battle.spent.size,
        longest = longer(longest, battle.longestCast ?: best),
        strongest = listOfNotNull(strongest, best).maxWithOrNull(byPower),
    )
}

data class AreaRecords(
    val completions: Int = 0,
    val fewestTurns: Int? = null,
    val longest: WordRecord? = null,
    val strongest: WordRecord? = null,
    val flawless: Boolean = false,
    val unaided: Boolean = false,
) {
    internal fun include(run: ExpeditionRecords) = AreaRecords(
        completions + 1,
        minOf(fewestTurns ?: run.turns, run.turns),
        longer(longest, run.longest),
        listOfNotNull(strongest, run.strongest).maxWithOrNull(byPower),
        flawless || run.damageTaken == 0,
        unaided || run.itemsUsed == 0,
    )
}

/** Permanent rewards travel with the attempt. Inventory and luck already live on Expedition. */
data class ExpeditionHistory(
    val xp: Int = 0,
    val stats: Stats = Stats(),
    val achievements: Map<Achievement, Int> = emptyMap(),
    val owned: Set<Charm> = emptySet(),
    val progress: ExpeditionProgress = ExpeditionProgress(),
    val areas: Map<Int, AreaRecords> = emptyMap(),
    val eliteClaims: Map<String, Charm> = emptyMap(),
    val discovered: Set<Item> = Inventory.STARTING.counts.keys,
    val adaptive: AdaptiveDamage = AdaptiveDamage(),
    /** One-time story scenes already played: [Story.OPENING], and companion arrivals by guardian id. */
    val heard: Set<String> = emptySet(),
) {
    val hero get() = Levels.stats(Levels.levelFor(xp))

    internal fun withAdaptive(on: Boolean) = if (adaptive.enabled == on) this else copy(adaptive = adaptive.copy(enabled = on))

    private fun give(charm: Charm?): ExpeditionHistory {
        if (charm == null || charm in owned || Charms.upgrades[charm] in owned) return this
        return copy(owned = Loadout(owned).give(charm).owned)
    }

    private fun update(next: Stats): ExpeditionHistory {
        val earned = Achievement.newlyReached(next, achievements)
        val tiers = achievements + earned.associate { it.achievement to it.tier }
        val updated = copy(stats = next, achievements = tiers)
        return if (progress.guardianGear) updated else earned.fold(updated) { h, unlock -> h.give(unlock.reward) }
    }

    internal fun enter(opening: BattleState): ExpeditionHistory {
        val enemy = opening.enemy
        val seen = stats.copy(seen = stats.seen + enemy.id)
            .noteLoadout(Loadout(owned, opening.charms)).noteInventory(opening.inventory)
        val history = update(seen)
        val treasure = Charms.firstClearReward[enemy.id]?.takeUnless { it.familiar }
        return if (!progress.guardianGear && enemy.boss) history.give(treasure) else history
    }

    internal fun leave(battle: BattleState): ExpeditionHistory {
        val live = battle.expeditionStats ?: stats
        val next = live.copy(itemsUsed = live.itemsUsed + battle.spent.size).noteInventory(battle.inventory)
        return update(if (battle.isOver) next.afterBattle(battle) else next).copy(
            discovered = discovered + battle.spent + battle.stolen + battle.drops +
                battle.inventory.counts.filterValues { it > 0 }.keys,
        )
    }

    /** Called only by the transition out of a won encounter. The battle already credited its drops. */
    internal fun victory(run: Expedition, enemy: EnemyDef, eliteRewards: Map<String, Charm>): ExpeditionHistory {
        var awarded = creditWin(enemy, run.chapter.takeUnless { run.originalRoute })
        if (!progress.guardianGear && enemy.role == Role.ELITE) awarded = awarded.claimElite(enemy.id, eliteRewards)
        if (!run.cleared) return awarded
        val best = (areas[run.area] ?: AreaRecords()).include(run.records)
        return awarded.copy(progress = progress.record(run), areas = areas + (run.area to best))
    }

    /** Legacy encounters also award XP and gear, but never count as whole expeditions. */
    internal fun creditWin(enemy: EnemyDef, route: Chapter? = null): ExpeditionHistory {
        val first = stats.defeated[enemy.id] == 1
        val gained = route?.xp(enemy, first) ?: Levels.xpForWin(requireNotNull(Campaign.chapterOf(enemy)).number, enemy.role, first)
        val result = copy(xp = xp + gained)
        return if (first) result.give((if (progress.guardianGear) Charms.guardianReward else Charms.firstClearReward)[enemy.id]) else result
    }

    fun backfillCampaignGear(): ExpeditionHistory =
        if (!progress.guardianGear) this else Campaign.chapters.fold(give(Charm.TRAIL_RATION)) { result, chapter ->
            val guardian = Campaign.required(chapter).last()
            if (chapter.number in progress.relit || (stats.defeated[guardian.id] ?: 0) > 0)
                result.give(Charms.guardianReward[guardian.id]) else result
        }

    fun claimPastElites(): ExpeditionHistory =
        Charms.eliteRewards.keys.fold(this) { history, id -> history.claimElite(id, Charms.eliteRewards) }

    /** Missing catalog entries remain claimable when content arrives, without replaying the fight. */
    fun claimElite(id: String, rewards: Map<String, Charm>): ExpeditionHistory {
        if (id in eliteClaims || Campaign.originalEnemy(id)?.role != Role.ELITE || (stats.defeated[id] ?: 0) == 0) return this
        val reward = rewards[id] ?: return this
        return give(reward).copy(eliteClaims = eliteClaims + (id to reward))
    }
}
