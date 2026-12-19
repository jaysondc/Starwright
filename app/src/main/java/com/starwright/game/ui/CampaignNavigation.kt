package com.starwright.game.ui

import com.starwright.game.logic.*
import kotlin.random.Random

/** An uncommitted tent visit. Canceling it never changes the suspended checkpoint. */
internal data class TentVisit(
    val area: Int,
    val profile: CampaignSave.MapState,
    val selection: ExpeditionSetup = profile.preselect(),
) {
    val capacity get() = profile.history.progress.capacity
    val equipment = ExpeditionEquipment(profile.history.progress, profile.history.owned, profile.inventory)

    fun select(next: ExpeditionSetup) = copy(selection = equipment.lock(next))

    fun depart(random: Random, shape: BoardShape, playable: (Board) -> Boolean): CampaignSave.Active {
        val run = profile.prepare(area).depart(selection, random, shape = shape, playable = playable)
        return CampaignSave.Active(run, run.start)
    }
}

internal val CampaignSave.profile: CampaignSave.MapState get() = when (this) {
    is CampaignSave.MapState -> this
    is CampaignSave.Active -> CampaignSave.MapState(run.history, battle?.inventory ?: run.inventory, run.luck, lastSetup)
    is CampaignSave.Legacy -> profile.copy(inventory = battle.inventory)
}

internal fun CampaignSave.giveUp(): CampaignSave.MapState = when (this) {
    is CampaignSave.MapState -> this
    is CampaignSave.Legacy -> if (settled) toMap() else {
        val live = battle.copy(spent = battle.spent.drop(previouslySpent))
        profile.copy(history = profile.history.leave(live), inventory = live.inventory, luck = live.luck)
    }
    is CampaignSave.Active -> when {
        run.cleared -> copy(run = if (run.stage == ExpeditionStage.RESULT) run.leaveResult() else run).toMap()
        run.stage == ExpeditionStage.DEFEAT -> toMap()
        else -> copy(run = run.abandon(battle.takeIf { run.stage == ExpeditionStage.ENCOUNTER }), battle = null).toMap()
    }
}

internal fun CampaignSave.visit(area: Int, confirmed: Boolean = false): TentVisit? {
    if (!profile.history.progress.isOpen(area)) return null
    if (this !is CampaignSave.MapState && !confirmed) return null
    return TentVisit(area, giveUp())
}

/** Never infer a chapter clear by combining wins from abandoned attempts. */
internal fun ExpeditionHistory.chartMarks(): Set<String> = Campaign.chapters.flatMap { chapter ->
    chapter.battles.filter { enemy ->
        if (enemy.role == Role.ELITE) enemy.id in stats.defeated
        else chapter.number in progress.relit
    }.map { it.id }
}.toSet()

// Stable slots independent of unlock order, upgrades and enum declaration order.
internal val chestItems = listOf(Item.DEWDROP, Item.EMBER_VIAL, Item.LANTERN_OIL, Item.STARSEED, Item.CLARITY_SALT, Item.QUIET_BELL, Item.BLANK_PAGE)
internal val chestRows = listOf(
    listOf(Charm.FEATHER, Charm.LENS, Charm.DEWCUP, Charm.THIMBLE, Charm.QUILL, Charm.SKYCHART),
    listOf(Charm.PRISM, Charm.BOOTS, Charm.LODESTONE, Charm.PEBBLE, Charm.TWIN_BELL, Charm.GLOVES),
    listOf(Charm.MOON_SHELL, Charm.TINDER_BOX, Charm.HOURGLASS, Charm.ECHO_SHELL, Charm.GLASS_NEEDLE, Charm.STARLING_WING),
    listOf(Charm.HEARTH_RING, Charm.SILVER_THIMBLE, Charm.FROST_PIN, Charm.DEW_LOCKET, Charm.PILGRIM_QUILL, Charm.COMPASS),
    listOf(Charm.NAMERS_LOUPE, Charm.WEDDING_BELLS, Charm.LAST_LIGHT, Charm.THREAD, Charm.CLASP, Charm.TELESCOPE),
    listOf(Charm.WAGER),
)

/**
 * The tent's satchel: one cell per charm family, holding the best version found. An upgrade takes its base's cell
 * (and, when the base was worn, its slot), so a base never shows beside its own upgrade. Unfound upgrades stay hidden.
 */
internal fun tentCharms(owned: Set<Charm>): List<Charm> = Charms.campaignGear
    .filter { !it.familiar && it !in Charms.upgrades.values }
    .map { base -> Charms.upgrades[base]?.takeIf { it in owned } ?: base }
