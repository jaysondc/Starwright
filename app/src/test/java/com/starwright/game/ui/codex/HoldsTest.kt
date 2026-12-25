package com.starwright.game.ui.codex

import com.starwright.game.logic.*
import com.starwright.game.ui.CodexTab
import com.starwright.game.ui.info.InfoCard
import com.starwright.game.ui.info.InfoText
import com.starwright.game.ui.info.Keyword
import org.junit.Assert.*
import org.junit.Test

class HoldsTest {
    private val stats = Stats()
    private val cards: List<InfoCard> get() = buildList {
        CodexTab.entries.forEach { add(Holds.tab(it)) }
        Charm.entries.forEach { c -> add(Holds.charm(c, true)); add(Holds.charm(c, false)); add(Holds.slot(c, true)); add(Holds.slot(c, false)) }
        add(Holds.slot(null, true)); add(Holds.slot(null, false)); add(Holds.filter(null)); CharmTag.entries.forEach { add(Holds.filter(it)) }
        add(Holds.mastery(4)); Act.entries.forEach { add(Holds.act(it, stats, true)); add(Holds.act(it, stats, false)) }
        Campaign.chapters.forEach { c -> add(Holds.chapter(c, true)); add(Holds.chapter(c, false)) }
        Campaign.battles.forEach { e -> add(Holds.creature(e, true)); add(Holds.creature(e, false)); e.pattern.forEach { add(Holds.move(e, it)) }; add(Holds.health(e)) }
        LevelReward.entries.forEach { add(Holds.reward(it, "1")) }
        add(Holds.word(WordRecord("STAR", 3))); add(Holds.word(WordRecord("QUIXOTIC", 90)))
        Achievement.entries.forEach { a -> add(Holds.achievement(a, -1, stats)); add(Holds.achievement(a, a.goals.lastIndex, stats)) }
        Hazard.entries.forEach { add(InfoText.hazard(it)) }; StarKind.entries.forEach { add(InfoText.star(it)) }
    }

    @Test fun everyCardSaysSomethingAndItsTermsExist() = cards.forEach { card ->
        assertTrue(card.title, card.title.isNotBlank() && card.lines.any { it.isNotBlank() })
        (card.lines + listOfNotNull(card.then)).forEach { line ->
            Regex("\\{([^}|]+)").findAll(line).forEach { assertNotNull("${card.title}: $line", Keyword.find(it.groupValues[1])) }
        }
    }

    @Test fun whatIsNotFoundStaysUnnamed() {
        Charm.entries.forEach { c -> assertFalse(c.label, c.label in Holds.charm(c, false).let { it.title + it.lines }) }
        Campaign.battles.forEach { e -> assertFalse(e.name, e.name in Holds.creature(e, false).let { it.title + it.lines }) }
        Campaign.chapters.forEach { c -> assertFalse(c.title, c.title in Holds.chapter(c, false).let { it.title + it.lines }) }
    }
}
