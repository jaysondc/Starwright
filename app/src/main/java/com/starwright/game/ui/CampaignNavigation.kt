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

    /** Until the first constellation is lit there's nothing to choose between, so Wren sets off without opening the tent. */
    val packsItself get() = area == 1 && 1 !in profile.history.progress.relit

    fun select(next: ExpeditionSetup) = copy(selection = equipment.lock(next))

    /** Wears what Wren owns in any charm slot left empty, in the order the charms are listed. */
    fun packed(): TentVisit {
        val spare = Charm.entries.filter { it in equipment.charms && it !in selection.charms }
        return select(selection.copy(charms = (selection.charms + spare).take(capacity.charmSlots)))
    }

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

/**
 * The tent's slot rule. [thing] goes into slot [i] of [list] (which has [slots] slots) and replaces what was there,
 * which goes back to the satchel: nothing is pushed or swapped into another slot. [from] is the slot [thing] was
 * picked up from (it empties), or null when it came from the satchel. Its own slot takes it off. The list stays
 * packed from the left, as the battle reads it.
 */
internal fun <T : Any> replaceSlot(list: List<T>, slots: Int, thing: T, from: Int?, i: Int): List<T> {
    val arr = MutableList<T?>(slots) { list.getOrNull(it) }
    if (from == i) arr[i] = null
    else {
        if (from != null) arr[from] = null
        arr[i] = thing
    }
    return arr.filterNotNull()
}

/**
 * What a chapter's foes do to the board and to Wren beyond plain hits, as keywords (Shadowed, Rimed, Dazed…), in the
 * order they first appear. Types only: no foe is named, so it can be shown before any of them is met.
 */
internal fun chapterThreats(chapter: Chapter): List<com.starwright.game.ui.info.Keyword> =
    chapter.battles.flatMap { it.pattern + it.phases.flatMap { p -> p.pattern } }
        .filter {
            BattleEngine.hazardTiles(it) > 0 || it is EnemyMove.Daze || it is EnemyMove.Mute || it is EnemyMove.Scorch ||
                it is EnemyMove.Barbs || it is EnemyMove.Snuff || it is EnemyMove.Pilfer || it is EnemyMove.Babble ||
                it is EnemyMove.Venom || it is EnemyMove.Wound || it is EnemyMove.Reflect || it is EnemyMove.Stasis ||
                it is EnemyMove.Stun || it == EnemyMove.Petrify
        }
        .mapNotNull { com.starwright.game.ui.info.Keyword.find(it.intent().substringBefore(' ')) }
        .distinct()
