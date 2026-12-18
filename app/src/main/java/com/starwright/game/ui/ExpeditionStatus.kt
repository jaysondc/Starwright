package com.starwright.game.ui

import com.starwright.game.logic.*

/** Derived from the settled checkpoint so resuming a recap cannot award anything twice. */
internal data class ExpeditionStatus(
    val stars: Int,
    val eligible: Boolean,
    val mastery: String,
    val onward: String?,
    val defeat: String?,
    val ended: Boolean,
    val detour: String? = null,
    val diamonds: Int = 0,
) {
    val marks get() = "★".repeat(stars) + "☆".repeat(2 - stars) + if (eligible) " ◆" else " ◇"
}

internal fun CampaignSave.Active.status(): ExpeditionStatus {
    val live = battle.takeIf { run.stage == ExpeditionStage.ENCOUNTER }
    val eligible = run.masteryEligible(live)
    val stars = run.retriesLeft
    val mastery = when {
        run.earnedMastery -> "◆ Area mastered"
        eligible -> "◆ Mastery possible"
        run.usedNewLetters || live?.usedNewLetters == true -> "◇ Mastery lost · New letters"
        stars < 2 || live?.phase == Phase.DEFEAT -> "◇ Mastery lost · failed encounter"
        else -> "◇ Mastery lost · elite skipped"
    }
    val onward = if (run.stage == ExpeditionStage.RESULT && !run.cleared) {
        val next = run.leaveResult()
        if (next.stage == ExpeditionStage.FORK) "Choose your path"
        else "Walk on · " + Campaign.battles.first { it.id == next.enemyId }.name
    } else null
    val defeat = when (run.stage) {
        ExpeditionStage.RETRY -> "Revival star spent · $stars left. Retry this fight at full health with the original board. Used items stay spent."
        ExpeditionStage.DEFEAT -> "Expedition over. No revival stars left. Prepare again to restart at fight one."
        else -> null
    }
    val detour = if (run.stage == ExpeditionStage.FORK) Campaign.chapter(run.area)?.battles
        ?.singleOrNull { it.role == Role.ELITE }?.let { elite ->
            val first = (run.history.stats.defeated[elite.id] ?: 0) == 0
            val prize = Charms.eliteRewards[elite.id]?.takeUnless { run.history.progress.guardianGear }?.let { " and ${it.label}" }.orEmpty()
            val preview = elite.namedIntent(elite.pattern.first())
            "${elite.name} opens with $preview." + if (first) " First win earns the seal$prize." else " Seal collected."
        } else null
    return ExpeditionStatus(stars, eligible, mastery, onward, defeat, run.stage == ExpeditionStage.DEFEAT, detour, run.history.progress.mastered.size)
}

/** A walk tap can only finish the pan after the destination is committed. */
internal fun Stage.afterWalkTap(): Stage? {
    val intro = scene ?: return null
    if (intro.kind != SceneKind.INTRO || !intro.walk || intro.index >= 0) return null
    return if (intro.lines.isEmpty()) copy(busy = false, scene = null)
    else copy(scene = intro.copy(index = 0, walk = false))
}
