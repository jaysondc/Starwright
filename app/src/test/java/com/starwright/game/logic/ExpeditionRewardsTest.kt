package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExpeditionRewardsTest {
    private val random = Random(106)
    private val catalog = mapOf("old_snapjaw" to Charm.GLOVES)

    private fun begin(area: Int, history: ExpeditionHistory = ExpeditionHistory()) =
        Expedition.prepare(area, Inventory(), history = history)
            .depart(ExpeditionSetup(belt = listOf(Item.DEWDROP)), random)

    private fun Expedition.win(turns: Int = 1) =
        finish(start!!.copy(phase = Phase.VICTORY, enemyHp = 0, turn = turns))

    private fun elite(history: ExpeditionHistory = ExpeditionHistory()): Expedition {
        var run = begin(2, history)
        repeat(2) { run = run.win().leaveResult().arrive(random) }
        return run.win().leaveResult().chooseRoute(true).arrive(random)
    }

    @Test fun awardsOnceAndUsesReplayRateAfterFlee() {
        val run = begin(1, ExpeditionHistory(xp = Levels.xpToReach(2) - 1))
        val victory = run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0)
        val settled = run.finish(victory)
        assertThrows(IllegalStateException::class.java) { settled.finish(victory) }
        val history = settled.history
        assertEquals(run.history.xp + 10, history.xp)
        assertEquals(2, history.hero.level)
        assertTrue(Charm.FEATHER in history.owned)
        assertEquals(0, history.achievements[Achievement.FIRST_LIGHT])
        val next = settled.leaveResult().arrive(random)
        assertEquals(history.hero.maxHp, next.start!!.heroHp)
        val fled = next.abandon(next.start)
        assertTrue(next.enemyId in fled.history.stats.seen)
        assertTrue(fled.history.areas.isEmpty())
        val replay = begin(1, fled.history)
        assertThrows(IllegalArgumentException::class.java) { replay.finish(victory) }
        val again = replay.win().history
        assertEquals(history.xp + 5, again.xp)
        assertEquals(2, again.stats.defeated[run.enemyId])
        assertEquals(history.owned, again.owned)
    }

    @Test fun eliteLootAndClaimSurviveBossDefeatWithoutAreaRecord() {
        var history = ExpeditionHistory()
        repeat(2) { attempt ->
            val run = elite(history)
            val win = BattleEngine.enemyTurn(run.start!!.copy(
                phase = Phase.ENEMY_TURN, enemyHp = 1, enemyScorch = 1), random)
            val settled = run.finish(win, catalog)
            assertEquals(if (attempt == 0) 26 else 13, settled.history.xp - run.history.xp)
            assertTrue(win.drops.isNotEmpty())
            assertEquals(run.inventory.addAll(win.drops), settled.inventory)
            assertTrue(settled.carriedBoard!!.tiles.any { it.star == StarKind.HALO })
            assertEquals(catalog, settled.history.eliteClaims)
            assertTrue(Charm.GLOVES in settled.history.owned)
            var boss = settled.leaveResult().arrive(random)
            assertTrue(Charm.TWIN_BELL in boss.history.owned)
            assertFalse(Charm.TWIN_BELL in boss.start!!.charms)
            repeat(3) { i ->
                boss = boss.finish(boss.start!!.copy(phase = Phase.DEFEAT, heroHp = 0))
                if (i < 2) boss = boss.retry()
            }
            history = boss.prepareAgain().history
            assertEquals(catalog, history.eliteClaims)
            assertTrue(history.areas.isEmpty())
        }
    }

    @Test fun missingContentCanBeDeliveredLaterWithoutAnotherWin() {
        val run = elite()
        val history = run.finish(run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0), emptyMap()).history
        assertTrue(history.eliteClaims.isEmpty())
        val delivered = history.claimElite("old_snapjaw", catalog)
        assertEquals(catalog, delivered.eliteClaims)
        assertSame(delivered, delivered.claimElite("old_snapjaw", catalog))
    }

    @Test fun retriesRedrawsAndTemporaryItemsCountAcrossTheWholeClear() {
        val run = begin(7)
        val healed = BattleEngine.useItem(run.start!!.copy(heroHp = 1, damageTaken = 4), Item.DEWDROP)
        val drawn = BattleEngine.newLetters(healed, random)
        val failed = run.finish(drawn.copy(phase = Phase.DEFEAT, escaped = true))
        val assisted = failed.retry().win(3).history
        assertEquals(1, assisted.stats.newLetters)
        assertEquals(1, assisted.stats.itemsUsed)
        assertEquals(AreaRecords(completions = 1, fewestTurns = 4), assisted.areas[7])
        val clean = begin(7, assisted).win(2).history
        val replay = begin(7, clean).win(6).history
        assertEquals(AreaRecords(completions = 3, fewestTurns = 2, flawless = true, unaided = true), replay.areas[7])
        assertEquals(setOf(7), replay.progress.mastered)
    }

    @Test fun eliteTurnsAndWordsContributeToCompletedArea() {
        val run = elite()
        val won = run.finish(run.start!!.copy(phase = Phase.VICTORY, turn = 5,
            longestCast = WordRecord("STARLIGHT", 20), bestWord = BestWord("QUIZ", 50)))
        val boss = won.leaveResult().arrive(random)
        val record = boss.win(3).history.areas.getValue(2)
        assertEquals(11, record.fewestTurns)
        assertEquals(WordRecord("STARLIGHT", 20), record.longest)
        assertEquals(WordRecord("QUIZ", 50), record.strongest)
    }

    @Test fun lifetimeStrikeHistoryAndAchievementsSurviveAbandonment() {
        val run = begin(1)
        val word = "STARLIGHT"
        val letters = run.start!!.board.tiles.mapIndexed { i, tile ->
            if (i < word.length) tile.copy(letter = word[i]) else tile
        }
        val state = run.start!!.copy(board = run.start!!.board.copy(tiles = letters),
            selection = word.indices.toList(), enemyHp = 500)
        val cast = BattleEngine.cast(state, WordList(setOf(word.lowercase())), random)
        val history = run.abandon(cast).history
        assertEquals(1, history.stats.wordsCast)
        assertEquals(cast.longestCast, history.stats.longestWords.single())
        assertTrue(Charm.BOOTS in history.owned)
        assertTrue(history.areas.isEmpty())
    }
}
