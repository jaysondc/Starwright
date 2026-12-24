package com.starwright.game.logic

import kotlin.random.Random

enum class ExpeditionStage {
    PREPARATION, ENCOUNTER, RESULT, FORK, WALK, RETRY, DEFEAT, COMPLETE, ABANDONED,
}

data class ExpeditionSetup(
    val charms: List<Charm> = emptyList(),
    val belt: List<Item> = emptyList(),
    val companion: Charm? = null,
    val enhancedSlots: Int = 0,
)

data class ExpeditionRecords(
    val turns: Int = 0,
    val damageTaken: Int = 0,
    val itemsUsed: Int = 0,
    val longest: WordRecord? = null,
    val strongest: WordRecord? = null,
)

/**
 * One attempt. Campaign history controls access outside this model, never the cursor.
 * During WALK enemyId identifies the destination. RESULT still identifies the winner's foe.
 * During combat the live BattleState owns stock. Finish or abandon with that state to carry it out.
 */
@ConsistentCopyVisibility
data class Expedition private constructor(
    val area: Int,
    val enemyId: String,
    val stage: ExpeditionStage,
    val setup: ExpeditionSetup? = null,
    val start: BattleState? = null,
    /** Post-reward board held through results, the fork and the walk. */
    val carriedBoard: Board? = null,
    val luck: Luck = Luck(),
    val inventory: Inventory = Inventory(),
    val temporaryDewdrop: Boolean = false,
    val retriesLeft: Int = INITIAL_RETRIES,
    val eliteWon: Boolean = false,
    val usedNewLetters: Boolean = false,
    val records: ExpeditionRecords = ExpeditionRecords(),
    val history: ExpeditionHistory = ExpeditionHistory(),
    val bonusDewdrops: Int = 0,
    val bonusEmber: Boolean = false,
    val originalRoute: Boolean = false,
) {
    companion object {
        private const val INITIAL_RETRIES = 2

        /** Restore without re-running setup, encounter grants, board generation or settlement. */
        internal fun restore(
            area: Int, enemyId: String, stage: ExpeditionStage, setup: ExpeditionSetup?,
            start: BattleState?, carried: Board?, profile: CampaignSave.MapState, temporary: Boolean,
            retries: Int, elite: Boolean, redraw: Boolean, records: ExpeditionRecords, bonusDewdrops: Int = 0, bonusEmber: Boolean = false, originalRoute: Boolean = true,
        ): Expedition {
            val chapter = Campaign.route(area, originalRoute)
            require(chapter.battles.any { it.id == enemyId })
            require(retries in 0..INITIAL_RETRIES)
            require(stage == ExpeditionStage.PREPARATION || stage == ExpeditionStage.ABANDONED || setup != null)
            if (stage in listOf(ExpeditionStage.WALK, ExpeditionStage.FORK)) requireNotNull(carried)
            if (stage in listOf(ExpeditionStage.ENCOUNTER, ExpeditionStage.RETRY, ExpeditionStage.RESULT)) {
                require(start?.enemy?.id == enemyId)
            }
            return Expedition(area, enemyId, stage, setup, start, carried, profile.luck, profile.inventory,
                temporary, retries, elite, redraw, records, profile.history, bonusDewdrops, bonusEmber, originalRoute)
        }

        fun prepare(
            area: Int, inventory: Inventory = Inventory.STARTING, luck: Luck = Luck(),
            history: ExpeditionHistory = ExpeditionHistory(),
        ): Expedition {
            val originalRoute = !history.progress.guardianGear
            val chapter = Campaign.route(area, originalRoute)
            return Expedition(area, Campaign.required(chapter).first().id, ExpeditionStage.PREPARATION,
                inventory = inventory, luck = luck, history = history.backfillCampaignGear(), originalRoute = originalRoute)
        }
    }

    val chapter get() = Campaign.route(area, originalRoute)
    private val elite get() = chapter.battles.singleOrNull { it.role == Role.ELITE }

    val cleared: Boolean get() = stage == ExpeditionStage.COMPLETE ||
        (stage == ExpeditionStage.RESULT && enemyId == Campaign.required(chapter).last().id)

    /** During combat pass the live battle, including a resumed one. The opening snapshot
     * deliberately predates any voluntary redraws. Between fights finish has folded them in. */
    fun masteryEligible(current: BattleState? = null): Boolean {
        if (stage == ExpeditionStage.ENCOUNTER) {
            requireNotNull(current)
            requireSameEquipment(current)
            if (current.usedNewLetters || current.phase == Phase.DEFEAT) return false
        } else require(current == null)

        if (stage == ExpeditionStage.ABANDONED || stage == ExpeditionStage.DEFEAT) return false
        if (retriesLeft != INITIAL_RETRIES || usedNewLetters) return false
        // Reaching the guardian without the elite means the detour was declined.
        return elite == null || eliteWon || enemyId != Campaign.required(chapter).last().id
    }

    val earnedMastery: Boolean get() = cleared && masteryEligible()

    fun prepareAgain(): Expedition {
        check(stage == ExpeditionStage.DEFEAT)
        return prepare(area, inventory, luck, history)
    }

    fun depart(
        selection: ExpeditionSetup,
        random: Random,
        hero: HeroStats = history.hero,
        shape: BoardShape = BoardShape.DEFAULT,
        playable: (Board) -> Boolean = BattleEngine.ANY_BOARD,
    ): Expedition {
        check(stage == ExpeditionStage.PREPARATION)
        val equipment = ExpeditionEquipment(history.progress, history.owned, inventory)
        val locked = equipment.lock(selection)
        val ration = locked.charms.tier(Charm.TRAIL_RATION, locked.enhancedSlots)
        return copy(
            bonusDewdrops = ration.coerceAtMost(2),
            bonusEmber = ration == 3,
            setup = locked,
            temporaryDewdrop = equipment.offersTemporaryDewdrop && Item.DEWDROP in locked.belt,
        ).enter(random, hero, shape, playable)
    }

    /** Use current stats after settling the previous fight's XP. */
    fun arrive(
        random: Random,
        hero: HeroStats = history.hero,
        playable: (Board) -> Boolean = BattleEngine.ANY_BOARD,
    ): Expedition {
        check(stage == ExpeditionStage.WALK)
        return enter(random, hero, checkNotNull(carriedBoard).shape, playable)
    }

    /** Only fresh encounters run start. Retries never repeat entry effects or reroll tiles. */
    private fun enter(random: Random, hero: HeroStats, shape: BoardShape, playable: (Board) -> Boolean): Expedition {
        val gear = checkNotNull(setup)
        val opening = BattleEngine.start(
            enemy = chapter.battles.single { it.id == enemyId }, random = random,
            inventory = inventory, carriedBoard = carriedBoard, shape = shape,
            charms = gear.charms, enhancedSlots = gear.enhancedSlots, hero = hero, luck = luck, playable = playable,
        ).copy(
            damageBonusFifths = history.adaptive.active(area),
            belt = gear.belt, temporaryDewdrop = temporaryDewdrop,
            companion = gear.companion, enhancedCharmSlots = gear.enhancedSlots,
            guardianGear = history.progress.guardianGear,
            expandedRoute = !originalRoute && chapter.expanded,
            foxForm = if (gear.companion == Charm.MOSS_FOX) FoxForm.entries.random(random) else null,
        )
        val cloud = opening.tier(Charm.CLOUD_CAP)
        val equipped = opening.copy(bonusDewdrops = bonusDewdrops, bonusEmber = bonusEmber)
        val ready = if (carriedBoard == null && cloud > 0) equipped.copy(
            board = Overkill.forge(opening.board, if (cloud == 1) StarKind.STAR else StarKind.NEBULA, random).first,
            ward = opening.ward + if (cloud == 3) 5 else 0,
        ) else equipped
        val entered = history.enter(ready)
        return copy(stage = ExpeditionStage.ENCOUNTER, carriedBoard = null, history = entered,
            start = ready.copy(expeditionStats = entered.stats))
    }

    /** Transition and rewards settle together, before animation. */
    fun finish(battle: BattleState, eliteRewards: Map<String, Charm> = Charms.eliteRewards): Expedition {
        check(stage == ExpeditionStage.ENCOUNTER)
        require(battle.enemy.id == enemyId && battle.isOver)
        requireSameEquipment(battle)
        val won = battle.phase == Phase.VICTORY
        val movingOn = won && enemyId != Campaign.required(chapter).last().id
        val retry = !won && retriesLeft > 0
        val result = copy(
            stage = when {
                won -> ExpeditionStage.RESULT
                retry -> ExpeditionStage.RETRY
                else -> ExpeditionStage.DEFEAT
            },
            carriedBoard = if (movingOn) battle.board else null,
            luck = battle.luck,
            inventory = battle.inventory,
            bonusDewdrops = if (retry || movingOn) battle.bonusDewdrops else 0,
            bonusEmber = battle.bonusEmber && (retry || movingOn),
            temporaryDewdrop = battle.temporaryDewdrop && (retry || movingOn),
            retriesLeft = if (retry) retriesLeft - 1 else retriesLeft,
            eliteWon = eliteWon || (won && enemyId == elite?.id),
            usedNewLetters = usedNewLetters || battle.usedNewLetters,
            records = records.include(battle),
            history = history.leave(battle).copy(adaptive = history.adaptive.record(area, battle)),
        )
        return if (won) result.copy(history = result.history.victory(result, battle.enemy, eliteRewards)) else result
    }

    fun retry(): Expedition {
        check(stage == ExpeditionStage.RETRY)
        val opening = checkNotNull(start)
        return copy(stage = ExpeditionStage.ENCOUNTER, start = opening.copy(
            damageBonusFifths = history.adaptive.active(area),
            inventory = inventory, temporaryDewdrop = temporaryDewdrop, luck = luck,
            bonusDewdrops = bonusDewdrops, bonusEmber = bonusEmber,
            expeditionStats = history.stats,
        ))
    }

    fun leaveResult(): Expedition {
        check(stage == ExpeditionStage.RESULT)
        val required = Campaign.required(chapter)
        if (enemyId == required.last().id) return copy(stage = ExpeditionStage.COMPLETE)
        if (enemyId == elite?.id) return walkTo(required.last())
        val next = required[required.indexOfFirst { it.id == enemyId } + 1]
        return if (next == required.last() && elite != null) copy(stage = ExpeditionStage.FORK)
        else walkTo(next)
    }

    fun chooseRoute(fightElite: Boolean): Expedition {
        check(stage == ExpeditionStage.FORK)
        return walkTo(if (fightElite) checkNotNull(elite) else Campaign.required(chapter).last())
    }

    private fun walkTo(next: EnemyDef) =
        copy(stage = ExpeditionStage.WALK, enemyId = next.id, start = null)

    private fun requireSameEquipment(battle: BattleState) {
        val locked = checkNotNull(setup)
        // Legacy battle snapshots predate expedition statistics.
        battle.expeditionStats?.let { live ->
            require(live.battlesWon == history.stats.battlesWon && live.battlesLost == history.stats.battlesLost)
        }
        require(battle.enemy.id == enemyId && battle.charms == locked.charms && battle.belt == locked.belt)
        require(battle.companion == locked.companion && battle.enhancedCharmSlots == locked.enhancedSlots)
        require(!battle.temporaryDewdrop || temporaryDewdrop)
    }

    internal fun withAdaptive(on: Boolean): Expedition = copy(history = history.withAdaptive(on))

    /** Remembers a one-time story scene. */
    fun hear(scene: String): Expedition = copy(history = history.copy(heard = history.heard + scene))

    fun abandon(current: BattleState? = null): Expedition {
        check(!cleared && stage != ExpeditionStage.ABANDONED && stage != ExpeditionStage.DEFEAT)
        if (stage == ExpeditionStage.ENCOUNTER) {
            require(current != null && !current.isOver)
            requireSameEquipment(current)
        } else require(current == null)
        return copy(stage = ExpeditionStage.ABANDONED, start = null, carriedBoard = null, luck = current?.luck ?: luck,
            inventory = current?.inventory ?: inventory, temporaryDewdrop = false, bonusDewdrops = 0, bonusEmber = false,
            history = current?.let { history.leave(it) } ?: history)
    }
}
