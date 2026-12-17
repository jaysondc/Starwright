package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class PhaseTwoTest {
    private val words = WordList.parse(sequenceOf("cat", "cats", "cast"))
    private val random = Random(91)
    private val initial = BattleEngine.start(Campaign.battles.first(), random).copy(
        board = Board.fromLetters("CATSEFGHIJKLMNOP")!!, selection = listOf(0, 1, 2),
    )
    private fun preview(state: BattleState) = BattleEngine.preview(state, words)
    private fun resume(s: BattleState) = BattleSave.decode(BattleSave.encode(s), Campaign::byId)!!

    @Test fun glowContactAndShadow() {
        for (shape in BoardShape.entries) {
            val b = Board.generate(random, shape).withGlow(0).withGlow(2).light(1)
            assertEquals(1, b[1].glowBonus)
            assertEquals(1, b[shape.columns].glowBonus)
            assertEquals(0, b[shape.columns + 1].glowBonus)
            assertEquals(0, b[0].glowBonus)
            val dim = b.withHazard(listOf(0), Hazard.SHADOWED)
            assertNull(dim[1].shining)
            assertEquals(Letters.power(dim[1].letter) + 1, dim[1].power)
            assertEquals(0, dim.withHazard(listOf(1), Hazard.BLIGHTED)[1].power)
            val moved = b.settleColumns(listOf(shape.columns))
            assertTrue(moved[shape.columns].glow)
            assertFalse(moved[0].glow)
            assertEquals(b, resume(initial.copy(board = b)).board)
        }
    }

    @Test fun resistantOilAndWick() {
        val b = initial.board.withHazard(listOf(3), Hazard.ROOTED, 2, resistant = true)
        val s = resume(initial.copy(board = b))
        assertFalse(BattleEngine.canUse(s, Item.LANTERN_OIL))
        assertEquals(s.inventory, BattleEngine.useItem(s, Item.LANTERN_OIL).inventory)
        assertTrue(s.board.tickHazards().tickHazards().cleanable.isEmpty())
        assertTrue(s.board.tickHazards().tickHazards()[3].selectable)
        val mixed = s.copy(board = b.withHazard(listOf(4), Hazard.THORNED))
        assertEquals(listOf(4), BattleEngine.lanternTargets(mixed, listOf(3, 4)))
        assertEquals(mixed, BattleEngine.useItem(mixed, Item.LANTERN_OIL, listOf(3)))
        val ready = s.copy(phase = Phase.ENEMY_TURN, companion = Charm.WICK, familiarCharge = 4)
        assertEquals(4, BattleEngine.enemyTurn(ready, random).familiarCharge)
        val cleaned = BattleEngine.enemyTurn(ready.copy(board = mixed.board), random)
        assertTrue(cleaned.board[3].resistant)
        assertNull(cleaned.board[4].hazard)
        assertEquals(0, cleaned.familiarCharge)
    }

    @Test fun previewMatchesMeteorResultAndResumes() {
        val s = initial.copy(board = initial.board.light(0).withStar(1, StarKind.METEOR).withGlow(2),
            charms = listOf(Charm.CLASP, Charm.THREAD), enhancedCharmSlots = 1, plainStreak = 2)
        assertEquals(4, preview(s).parts.flat)
        val result = resume(BattleEngine.cast(s, words, random))
        assertEquals(preview(s).totalDamage, result.bestWord!!.damage)
        assertEquals(s.selectedTiles, result.bestWord!!.faces)
        assertEquals(0, result.plainStreak)
    }

    @Test fun plainIsTwoTiersAndWagerRequiresHp() {
        val s = initial.copy(charms = listOf(Charm.THREAD, Charm.WAGER))
        assertEquals(1, preview(s).parts.flat)
        val after = resume(BattleEngine.cast(s, words, random))
        assertEquals(1, after.plainStreak)
        assertEquals(2, preview(s.copy(plainStreak = 2)).parts.flat)
        val risky = s.copy(board = s.board.withHazard(listOf(0, 1), Hazard.THORNED))
        assertEquals(3, preview(risky).parts.flat)
        assertEquals(1, preview(risky.copy(ward = 4)).parts.flat)
        assertEquals(1, preview(risky.copy(heroHp = 1)).parts.flat)
        assertEquals(1, preview(risky.copy(charms = risky.charms + Charm.GLOVES)).parts.flat)
    }

    @Test fun telescopeDoesNotLowerChart() {
        val gear = listOf(Charm.TELESCOPE, Charm.SKYCHART)
        assertTrue(Damage.starsForged(4, gear).isEmpty())
        assertEquals(listOf(StarKind.STAR), Damage.starsForged(5, gear))
        assertEquals(listOf(StarKind.HALO, StarKind.STAR), Damage.starsForged(6, gear))
    }

    @Test fun uniqueNamesAcrossBothActs() {
        val seen = mutableSetOf<String>()
        for (enemy in Campaign.battles) {
            for (move in (enemy.pattern + enemy.phases.flatMap { it.pattern }).distinct()) {
                val name = enemy.attackName(move)
                assertTrue(name, seen.add(name))
                assertTrue(enemy.namedIntent(move).contains(move.intent()))
            }
        }
        println("Unique attacks = ${seen.size}")
    }

    @Test fun priorWinsGrantEachRewardOnce() {
        assertEquals(Charm.entries.toSet(), com.starwright.game.ui.codex.CharmArt.looks.keys)
        val catalog = Charms.eliteRewards
        val old = ExpeditionHistory(stats = Stats(defeated = catalog.mapValues { 2 }))
        val credited = old.claimPastElites()
        assertEquals(catalog, credited.eliteClaims)
        assertEquals(catalog.values.toSet(), credited.owned)
        assertSame(credited, credited.claimPastElites())
    }

    @Test fun threeDistinctResultsKeepHighestCastAndOriginalFaces() {
        val s = initial.copy(bestWord = BestWord("CAST", 10),
            runnersUp = listOf(BestWord("CATS", 7), BestWord("CAT", 1)))
        val cast = BattleEngine.cast(s, words, random)
        val saved = resume(cast)
        val results = listOfNotNull(saved.bestWord) + saved.runnersUp
        assertEquals(listOf("CAST", "CATS", "CAT"), results.map { it.word })
        assertEquals(s.selectedTiles, results.last().faces)
        assertEquals(preview(s).totalDamage, results.last().damage)
    }

    @Test fun enhancementIsPositionalAndSurvivesResume() {
        val s = initial.copy(charms = listOf(Charm.THREAD, Charm.FEATHER), enhancedCharmSlots = 1)
        assertEquals(2, preview(resume(s)).parts.flat)
        assertEquals(3, preview(resume(s.copy(enhancedCharmSlots = 2))).parts.flat)
        val opening = BattleEngine.start(initial.enemy, random, charms = listOf(Charm.GLOVES, Charm.MOON_SHELL),
            enhancedSlots = 2)
        assertEquals(3 + opening.heroMaxHp * 15 / 100, opening.ward)
        assertEquals(opening.ward, resume(opening).ward)
        assertTrue(Charm.entries.filterNot { it.familiar }.all { it.enhancement.isNotBlank() })
    }

    @Test fun simultaneousDamageWardBurnAndRoots() {
        val s = initial.copy(phase = Phase.ENEMY_TURN, forcedMove = EnemyMove.Root(2, 2, 5),
            ward = 2, enemyScorch = 3)
        val after = BattleEngine.enemyTurn(s, random)
        val event = after.lastEnemy!!
        assertEquals(listOf(3, 2, 3, 2), listOf(event.damage, event.absorbed, event.burned, event.targets.size))
        assertEquals(s.heroHp - 3, after.heroHp)
        assertEquals(s.enemyHp - 3, after.enemyHp)
    }
}
