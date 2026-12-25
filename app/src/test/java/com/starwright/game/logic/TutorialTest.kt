package com.starwright.game.logic

import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class TutorialTest {
    private val main = WordList.parse(File("src/main/assets/words.txt").readLines().asSequence())
    private val words = main.withModern(File("src/main/assets/modern.txt").readLines().asSequence())

    /** Taps the suggested word as the guide lights it up, one letter at a time. */
    private fun spellHint(step: TutorialStep, start: BattleState, list: WordList = words): BattleState {
        var state = start
        val lesson = Tutorial(step)
        val order = step.hint.map { c -> lesson.hintTiles(state).first { p -> if (c == '?') state.board[p].shining == StarKind.AURORA else state.board[p].letter == c }
            .also { state = BattleEngine.resolveAuroras(BattleEngine.toggleTile(state, it), list) } }
        assertEquals(step.name, step.hint.length, order.toSet().size)
        assertTrue(lesson.hintTiles(state).isEmpty())
        return state
    }

    @Test fun everyLessonCanBeFinishedWithItsHint() {
        for (seed in 0 until 40) for (list in listOf(main, words)) {
            val random = Random(seed)
            var state = Tutorial.start()
            for (step in TutorialStep.entries) {
                val lesson = Tutorial(step)
                assertEquals(step.name, 16, state.board.size)
                when (step.goal) {
                    Goal.HOLD, Goal.SHUFFLE -> Unit
                    Goal.ITEM -> {
                        assertTrue(step.name, BattleEngine.canUse(state, step.item!!) && !BattleEngine.needsPick(state, step.item!!))
                        val after = BattleEngine.useItem(state, step.item!!)
                        assertNotSame(state, after)
                        state = after
                    }
                    Goal.NEW_LETTERS -> {
                        val dealt = lesson.redrawn(BattleEngine.newLetters(state, random))
                        state = BattleEngine.enemyTurn(dealt, random)
                    }
                    Goal.CAST -> {
                        if (step.item != null) state = BattleEngine.useItem(state, step.item!!)
                        val aimed = spellHint(step, state, list)
                        val after = BattleEngine.cast(aimed, list, random)
                        assertNotSame("${step.name} ${aimed.word}", aimed, after)
                        // Nothing forges before the lesson about it.
                        if (step < TutorialStep.FORGE) assertTrue(aimed.word, after.lastStrike!!.forged.isEmpty())
                        assertTrue("${step.name} ${aimed.word}", lesson.met(aimed, after.lastStrike!!, after))
                        state = if (step >= TutorialStep.POWER && after.phase == Phase.ENEMY_TURN) BattleEngine.enemyTurn(after, random) else after
                    }
                }
                val next = step.next
                if (next == null) assertEquals(Phase.VICTORY, state.phase) else {
                    assertFalse(step.name, state.isOver)
                    state = Tutorial.prepare(next, state)
                }
            }
        }
    }

    @Test fun lessonsShowWhatTheyTalkAbout() {
        var state = Tutorial.start()
        val hit = BattleEngine.enemyTurn(Tutorial.prepare(TutorialStep.POWER, state).copy(phase = Phase.ENEMY_TURN), Random(1))
        val hurt = Tutorial.prepare(TutorialStep.HEAL, hit)
        assertTrue("${hurt.heroHp}", hurt.heroHp in 15..25 && hurt.scorch > 0)
        assertEquals(3, hurt.board.tiles.count { !it.selectable })
        // The tangled letters are ones the suggested word needs, so the oil matters.
        assertTrue(Tutorial(TutorialStep.HEAL).hintTiles(hurt).isEmpty())
        val clean = BattleEngine.useItem(Tutorial.prepare(TutorialStep.CURE, hurt), Item.LANTERN_OIL)
        assertTrue(clean.scorch == 0 && clean.board.tiles.all { it.selectable })
        assertFalse(words.isPlayable(Tutorial.prepare(TutorialStep.REDRAW, clean).board, minWords = 1, longWord = 1))
        // The tile they forged is the one they get.
        state = Tutorial.prepare(TutorialStep.SPEND, state)
        assertEquals(StarKind.STAR, state.board[4].star)
    }

    @Test fun nothingButTheAuroraEndsIt() {
        val last = Tutorial.prepare(TutorialStep.FINISH, Tutorial.start())
        val plain = "TREES".fold(last) { s, c -> BattleEngine.toggleTile(s, s.board.tiles.indices.firstOrNull { it !in s.selection && !s.board[it].lit && s.board[it].letter == c } ?: return@fold s) }
        val after = BattleEngine.cast(plain, words, Random(1))
        assertEquals(last.enemyHp, after.enemyHp)
        assertFalse(Tutorial(TutorialStep.FINISH).met(plain, after.lastStrike!!, after))
        val again = Tutorial.prepare(TutorialStep.FINISH, after, again = true)
        assertEquals(TutorialStep.FINISH.hint.length, Tutorial(TutorialStep.FINISH).hintTiles(again).size)
    }

    @Test fun wrenNeverFallsHoweverOftenSheRedraws() {
        var state = Tutorial.prepare(TutorialStep.FORGE, Tutorial.start().copy(heroHp = 1))
        repeat(60) {
            val lesson = Tutorial(TutorialStep.FORGE)
            state = BattleEngine.enemyTurn(lesson.redrawn(BattleEngine.newLetters(state, Random(it))), Random(it))
            assertTrue(state.heroHp > 0)
            state = Tutorial.prepare(TutorialStep.FORGE, state, again = true)
            assertEquals(6, lesson.hintTiles(state).size)
        }
    }

    @Test fun itPlaysOnceBeforeTheFirstFightOnly() {
        val first = Campaign.battles.first()
        val fresh = ExpeditionHistory()
        assertTrue(Tutorial.due(first, fresh))
        assertFalse(Tutorial.due(Campaign.battles[1], fresh))
        assertFalse(Tutorial.due(first, fresh.copy(heard = setOf(Tutorial.KEY))))
        assertFalse(Tutorial.due(first, fresh.copy(progress = fresh.progress.copy(relit = setOf(1)))))
        assertTrue(Campaign.battles.none { it.id == Tutorial.FOE })
    }

    @Test fun toolsAppearWithTheirLessonAndStay() {
        val seen = TutorialStep.entries.map { s -> Tool.entries.filter { Tutorial(s).shows(it) }.toSet() }
        assertTrue(seen.first().isEmpty())
        assertEquals(Tool.entries.toSet(), seen.last())
        seen.zipWithNext().forEach { (a, b) -> assertTrue(b.containsAll(a)) }
    }
}
