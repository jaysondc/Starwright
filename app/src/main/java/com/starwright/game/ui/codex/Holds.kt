package com.starwright.game.ui.codex

import com.starwright.game.logic.Achievement
import com.starwright.game.logic.Act
import com.starwright.game.logic.Callouts
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Chapter
import com.starwright.game.logic.Charm
import com.starwright.game.logic.Charms
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.LevelReward
import com.starwright.game.logic.Role
import com.starwright.game.logic.Stats
import com.starwright.game.logic.WordRecord
import com.starwright.game.ui.CodexTab
import com.starwright.game.ui.battle.TIER_NAMES
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.Keyword

/** What the Codex says when something in it is held. Foes not met and charms not found keep their names to themselves. */
internal object Holds {
    fun tab(tab: CodexTab) = InfoCard(tab.label, listOf(when (tab) {
        CodexTab.CHARMS -> "Every {charm} and companion Wren has found, and hints for the rest."
        CodexTab.BESTIARY -> "Every creature Wren has met: its health, its moves in order and her notes."
        CodexTab.LOGBOOK -> "Wren's {level}, best words, totals and achievements."
        CodexTab.GUIDE -> "The rules: expeditions, supplies, {celestial tiles} and {hazards}."
    }))

    // ---- Charms ----

    fun charm(c: Charm, owned: Boolean) = if (owned) InfoCard(c.label, listOfNotNull(InfoText.charmEffect(c),
        Charms.upgrades.entries.firstOrNull { it.value == c }?.let { "Grew from ${it.key.label}." }, c.earnedBy), subject = if (c.familiar) Keyword.FAMILIAR else Keyword.CHARM,
        tag = if (c.familiar) "Companion" else "Lv ${c.baseLevel}")
    else InfoCard(if (c.familiar) "Unknown companion" else "Unknown charm", listOf("Find it to learn what it does.", CharmArt.of(c).hint))

    fun slot(c: Charm?, upgraded: Boolean) = if (c == null) InfoCard(if (upgraded) "Upgraded slot" else "Empty slot",
        listOfNotNull("Choose a {charm} for it at the tent.", "A charm here gains ^+1^ level.".takeIf { upgraded }))
    else InfoCard(c.label, listOfNotNull(if (upgraded) c.upgradedEffect else c.effect, "Upgraded slot: ^+1^ level.".takeIf { upgraded }),
        subject = Keyword.CHARM, tag = "Lv ${c.baseLevel + if (upgraded) 1 else 0}")

    fun filter(tag: CharmTag?) = InfoCard(tag?.label ?: "All", listOf(when (tag) {
        null -> "Shows every charm."
        CharmTag.WORDS -> "Charms that make words hit harder."
        CharmTag.GUARD -> "Charms that keep Wren safe."
        CharmTag.STARS -> "Charms that work with {celestial tiles}."
        CharmTag.HELP -> "Charms that help with supplies, hazards and the rest."
    }))

    fun mastery(count: Int) = InfoCard("Mastery", listOf(
        "Clear an expedition with its elite, no retries and no {New letters} to earn its diamond.",
        "*3* diamonds upgrade the left charm slot, *10* upgrade both.",
    ), tag = "$count / 30")

    // ---- Bestiary ----

    fun act(act: Act, stats: Stats, open: Boolean): InfoCard {
        val foes = Campaign.chapters.filter { it.act == act }.flatMap { it.battles }
        return InfoCard(act.title, listOf(if (open) "*${foes.count { it.id in stats.seen }}* of *${foes.size}* creatures noted." else "Relight the act before it to go there."), tag = "Act ${act.number}")
    }

    fun seals(stats: Stats, elites: List<EnemyDef>) = InfoCard("Elite seals",
        listOf("One for each elite beaten. Elites are the harder fights at a fork in the road."), tag = "${elites.count { (stats.defeated[it.id] ?: 0) > 0 }} / ${elites.size}")

    fun chapter(c: Chapter, open: Boolean) = when {
        !open -> InfoCard("Uncharted", listOf("Relight the chapter before it to see what lives here."), tag = "Ch ${c.number}")
        else -> c.theme?.let { InfoText.theme(it).copy(title = c.title, tag = "Ch ${c.number}") } ?: InfoCard(c.title, listOf("No {bonus words} here."), tag = "Ch ${c.number}")
    }

    fun creature(e: EnemyDef, seen: Boolean) = if (seen) InfoText.enemy(e) else InfoCard("Not yet met", listOf(when {
        e.boss -> "The guardian at the end of this chapter."
        e.role == Role.ELITE -> "The optional elite. Take the harder path at the fork to meet it."
        else -> "Fight it once to add it here."
    }))

    fun move(e: EnemyDef, m: EnemyMove) = InfoCard(e.attackName(m), listOf(InfoText.moveDetails(e, m)))

    fun health(e: EnemyDef) = InfoCard("Health", listOf("Deal *${e.maxHp}* {damage} to beat it."))
    fun defeated(wins: Int) = InfoCard("Defeated", listOf(if (wins == 0) "Wren hasn't beaten it yet." else "How many times Wren has beaten it."))
    fun xp(first: Int?) = InfoCard("First XP", listOf("The first win gives *${first ?: 0}* {XP}. Later wins give half."))

    // ---- Logbook ----

    fun reward(r: LevelReward, now: String) = InfoCard.of(when (r) {
        LevelReward.VIGOR -> Keyword.VIGOR
        LevelReward.FOCUS -> Keyword.FOCUS
        LevelReward.GUARD -> Keyword.GUARD
        LevelReward.MOONLIGHT -> Keyword.MOONLIGHT
    }).copy(tag = now, then = "Grows with Wren's {level}.")

    fun word(r: WordRecord): InfoCard {
        val tier = Callouts.tier(r.damage)
        return InfoCard(r.word, listOf("*${r.word.length}* letters for ^${r.damage}^ {damage}.",
            if (tier > 0) "*${TIER_NAMES[tier]}* is strength *$tier* of *${TIER_NAMES.lastIndex}*." else "Harder hits earn a name, from *${TIER_NAMES[1]}* to *${TIER_NAMES.last()}*."))
    }

    fun achievement(a: Achievement, reached: Int, stats: Stats): InfoCard {
        val (now, goal) = a.progress(stats)
        return InfoCard(a.title, a.goals.indices.map { t ->
            (if (t <= reached) "✓ " else "") + (if (a.isLadder) "*${a.tierLabel(t)}*: " else "") + a.describe(t) + (a.rewards[t]?.let { " Gives a {charm}." } ?: "")
        }, tag = if (reached == a.goals.lastIndex) "Done" else "${minOf(now, goal)} / $goal")
    }
}
