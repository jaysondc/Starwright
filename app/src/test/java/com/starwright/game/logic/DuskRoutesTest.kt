package com.starwright.game.logic

import com.starwright.game.ui.art.Creatures
import com.starwright.game.ui.info.InfoText
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class DuskRoutesTest {
    private val rng = Random(21)
    private val words = WordList(setOf("star"))
    private fun ready(id: String): BattleState {
        val s = BattleEngine.start(Campaign.byId(id)!!, rng)
        val tiles = s.board.tiles.mapIndexed { i, t -> if (i < 4) t.copy(letter = "STAR"[i]) else t }
        return s.copy(board = s.board.copy(tiles = tiles), selection = (0..3).toList())
    }
    private fun cast(s: BattleState) = BattleEngine.cast(s, words, rng)
    private fun move(s: BattleState) = BattleEngine.enemyTurn(s.copy(phase = Phase.ENEMY_TURN), rng)

    @Test fun portraitsAndRewardCardsMatchRoutes() {
        val chapters = Campaign.chapters.take(10)
        assertEquals(68, chapters.sumOf { it.battles.size })
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        for (ch in chapters) {
            val elite = ch.battles.single { it.role == Role.ELITE }
            assertEquals(ch.battles.lastIndex - 1, ch.battles.indexOf(elite))
            assertTrue(InfoText.spoils(elite).contains("100%"))
            assertTrue(InfoText.payout(elite).contains("${ch.xp(elite, true)} XP"))
            for (e in ch.battles.filter { Campaign.originalEnemy(it.id) == null }) {
                val portrait = Creatures.asset(e.look, e.id)
                assertEquals(e.id, portrait)
                val svg = xml.parse(File("src/main/assets/creatures/$portrait.svg"))
                assertEquals("0 0 120 120", svg.documentElement.getAttribute("viewBox"))
            }
        }
        assertEquals(21, DuskRoutes.portraits.size)
        assertTrue(InfoText.spoils(Campaign.battles.first()).contains("30%"))
        assertTrue(InfoText.spoils(Campaign.byId("old_snapjaw")!!).contains("70%"))
    }

    @Test fun countersForTheKnightMireAndMiller() {
        val knight = ready("wickless_knight")
        assertEquals(5, cast(knight.copy(focusPct = 200)).brace)
        val mire = ready("grandmother_mire").copy(enemyHp = 40)
        val burst = mire.copy(board = mire.board.withHazard(listOf(8), Hazard.LURING, 1))
        assertEquals(cast(mire).enemyHp + 8, cast(burst).enemyHp)
        val mill = ready("iron_miller").copy(windUp = true)
        assertFalse(cast(mill.copy(board = mill.board.withHazard(listOf(4), Hazard.ROOTED))).windUp)
        assertTrue(cast(mill.copy(board = mill.board.withHazard(listOf(15), Hazard.ROOTED))).windUp)
    }

    @Test fun guardInterruptAndRecovery() {
        val antler = ready("hollow_antler").copy(moveIndex = 2)
        assertEquals(12, move(cast(antler)).brace)
        val spending = cast(antler.copy(board = antler.board.withStar(0, StarKind.STAR)))
        assertEquals(0, move(BattleSave.decode(BattleSave.encode(spending), Campaign::byId)!!).brace)
        val mask = ready("mask_collector").copy(moveIndex = 1, stolen = listOf(Item.DEWDROP))
        assertEquals(7, move(mask).brace)
        val bell = ready("bellkeeper").copy(moveIndex = 2)
        assertEquals(8, BattleEngine.preview(bell, words).parts.flat)
    }

    @Test fun chargedAttacksSurviveResumeAndReleaseOnlyOnce() {
        val beacon = ready("black_beacon")
        assertEquals(0, move(beacon).echo)
        assertEquals(6, move(beacon.copy(board = beacon.board.withStar(0, StarKind.STAR))).echo)
        val stored = cast(ready("last_whisper"))
        assertTrue(stored.echoDelayed && stored.echo > 0)
        val pending = move(BattleSave.decode(BattleSave.encode(stored), Campaign::byId)!!)
        assertEquals(stored.echo, pending.echo)
        assertFalse(pending.echoDelayed)
        assertEquals(0, move(pending).echo)
    }
}
