package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Chapters 8–10: the two-phase finale, and the Echo Shell, Glass Needle and Starling Wing. */
class FinaleTest {

    private val warden = Chapters.duskGate.battles.last()
    private val wisp = Campaign.chapter1.battles.first()
    private val words = WordList(setOf("star", "rats", "stare", "tars"))

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun spell(state: BattleState, text: String) = text.indices.fold(state.copy(board = boardOf(text))) { s, p -> BattleEngine.toggleTile(s, p) }

    @Test
    fun actOneEndsWithTheFinale() {
        assertEquals(10, Campaign.chapters.count { it.act == Act.DUSK })
        assertEquals(Role.FINALE, warden.role)
        assertNotNull(warden.secondPhase)
        assertTrue(listOf(Chapters.owleryWood, Chapters.whisperingGorge, Chapters.duskGate).all { Campaign.required(it).size == 4 })
        assertTrue(Chapters.owleryWood.battles.first().traits.tidalProof)
        assertTrue(Chapters.whisperingGorge.battles.first().traits.echoPct > 0)
    }

    @Test
    fun theWardenChangesAtHalfHealth() {
        val phase = warden.secondPhase!!
        val start = BattleEngine.start(warden, Random(1)).copy(wordsCast = 1, moveIndex = 2)
        assertEquals(warden.pattern, start.pattern)
        // A word that leaves it above half: nothing changes. (STAR deals 5.)
        val half = warden.maxHp / 2
        val above = BattleEngine.cast(spell(start.copy(enemyHp = half + 6), "STAR"), words, Random(1))
        assertFalse(above.stage2)
        assertFalse(above.lastStrike!!.phaseShift)
        // A word that takes it to half or below: second phase, its own moves from the start, its own traits.
        val shifted = BattleEngine.cast(spell(start.copy(enemyHp = half + 4), "STAR"), words, Random(1))
        assertTrue(shifted.stage2)
        assertTrue(shifted.lastStrike!!.phaseShift)
        assertEquals(0, shifted.moveIndex)
        assertEquals(phase.pattern, shifted.pattern)
        assertEquals(phase.pattern.first(), shifted.nextMove)
        assertEquals(4, shifted.thickHide)
        // It only happens once.
        val again = BattleEngine.cast(spell(shifted.copy(phase = Phase.PLAYER_TURN, enemyHp = 50), "STAR"), words, Random(1))
        assertFalse(again.lastStrike!!.phaseShift)
        // Saved and restored.
        assertTrue(BattleSave.decode(BattleSave.encode(shifted)) { Campaign.byId(it) }!!.stage2)
    }

    @Test
    fun echoShellRewardsChainedWords() {
        val s = BattleEngine.start(wisp, Random(1), charms = listOf(Charm.ECHO_SHELL)).copy(wordsCast = 1, enemyHp = 99)
        val first = BattleEngine.cast(spell(s, "STAR"), words, Random(1))
        assertEquals("STAR", first.lastWord)
        val chained = BattleEngine.preview(spell(first.copy(phase = Phase.PLAYER_TURN), "RATS"), words)
        assertEquals(listOf(Charm.ECHO_SHELL.label to Charms.ECHO_SHELL_PCT), chained.parts.boosts)
        val unchained = BattleEngine.preview(spell(first.copy(phase = Phase.PLAYER_TURN), "TARS"), words)
        assertTrue(unchained.parts.boosts.isEmpty())
    }

    @Test
    fun glassNeedlePricksFourLetterWords() {
        val s = BattleEngine.start(wisp, Random(1), charms = listOf(Charm.GLASS_NEEDLE)).copy(wordsCast = 1)
        assertEquals(listOf(Charm.GLASS_NEEDLE.label to Charms.GLASS_NEEDLE_FLAT), BattleEngine.preview(spell(s, "STAR"), words).parts.flats)
        assertTrue(BattleEngine.preview(spell(s, "STARE"), words).parts.flats.isEmpty())
    }

    @Test
    fun starlingWingUpgradesTheFeatherInPlace() {
        val worn = Loadout().give(Charm.LENS).give(Charm.FEATHER).toggle(Charm.LENS).toggle(Charm.FEATHER)
        val up = worn.give(Charm.STARLING_WING)
        assertFalse(Charm.FEATHER in up.owned)
        assertEquals(listOf(Charm.LENS, Charm.STARLING_WING), up.equipped)
        // Without the base, it's simply added.
        assertEquals(setOf(Charm.STARLING_WING), Loadout().give(Charm.STARLING_WING).owned)
        assertEquals(Charm.STARLING_WING, Charms.firstClearReward["dusk_warden"])

        val s = BattleEngine.start(wisp, Random(1), charms = listOf(Charm.STARLING_WING))
        assertEquals(listOf(Charm.STARLING_WING.label to Charms.FEATHER_PCT), BattleEngine.preview(spell(s, "STAR"), words).parts.boosts)
        assertEquals(listOf(Charm.STARLING_WING.label to Charms.WING_SECOND_PCT), BattleEngine.preview(spell(s.copy(wordsCast = 1), "STAR"), words).parts.boosts)
        assertTrue(BattleEngine.preview(spell(s.copy(wordsCast = 2), "STAR"), words).parts.boosts.isEmpty())
    }
}
