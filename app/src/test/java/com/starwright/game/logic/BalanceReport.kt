package com.starwright.game.logic

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * A balance report, not a rule test: a bot plays every campaign battle through the real engine as the reference
 * player of docs/EXPANSION.md §3b, and writes turns, damage and HP lost per battle to `app/build/balance.txt`.
 * It runs only when asked, because it takes a minute or two:
 *
 *     STARWRIGHT_BALANCE=1 ./gradlew testDebugUnitTest --tests '*BalanceReport*'
 *
 * Set `STARWRIGHT_BOARD=5x4` for the roomier board. The bot is `tools/balance_sim.py`'s search model: each turn it
 * finds two words (favoring short ones, obscure ones rarely) and casts whichever deals more, star tiles, bonus words
 * and traits included, plus a little for each marked tile it uses (that dodges a hazard). Its skill grows from Beginner at chapter 1 to Casual at chapter 10 and past it after; it has
 * the level the campaign gives, charms as a flat +15% (Act I) or +30% (Act II), and no items.
 */
class BalanceReport {

    private val words: WordList by lazy {
        WordList.parse(File("src/main/assets/words.txt").readLines().asSequence(), File("src/main/assets/themes.txt").readLines().asSequence())
    }

    /** Each word as tile letters (Q for Qu), with its tile counts and a letter mask for a quick reject. */
    private class Entry(val word: String, val tiles: String, val counts: IntArray, val mask: Int, val tagged: Boolean)

    private val entries: List<Entry> by lazy {
        File("src/main/assets/words.txt").readLines().mapNotNull { line ->
            val word = line.substringBefore(':').lowercase()
            if (word.length < 3 || !word.all { it in 'a'..'z' }) return@mapNotNull null
            val tiles = StringBuilder()
            var i = 0
            while (i < word.length) {
                if (word[i] == 'q') {
                    if (word.getOrNull(i + 1) != 'u') return@mapNotNull null
                    tiles.append('Q'); i += 2
                } else {
                    tiles.append(word[i].uppercaseChar()); i++
                }
            }
            if (tiles.length > 20) return@mapNotNull null
            val counts = IntArray(26)
            tiles.forEach { counts[it - 'A']++ }
            val mask = counts.indices.filter { counts[it] > 0 }.fold(0) { m, k -> m or (1 shl k) }
            Entry(word, tiles.toString(), counts, mask, line.contains(':'))
        }
    }

    private companion object {
        /** A hazard tile costs the searcher about 1.2 damage a turn for its two turns (tools/balance_sim.py). */
        const val DODGE_WORTH = 2
    }

    private fun skill(chapter: Int): Double = if (chapter <= 10) 0.65 + 0.30 * (chapter - 1) / 9 else 0.95 + 0.015 * (chapter - 10)

    /**
     * Picks tiles for [e]: star tiles first, then tiles marked for the enemy's next hazard (using one dodges it),
     * then clean ones; thorned, drained and tethered tiles last.
     */
    private fun place(board: Board, e: Entry, marked: Set<Int> = emptySet()): List<Int>? {
        val used = BooleanArray(board.size)
        return e.tiles.map { letter ->
            board.tiles.indices
                .filter { !used[it] && board[it].selectable && board[it].letter == letter }
                .maxByOrNull { p ->
                    val t = board[p]
                    (if (t.lit) 10 else 0) + (if (p in marked) 5 else 0) - (if (t.hazard == Hazard.THORNED) 3 else 0) - (if (t.drained) 4 else 0) -
                        (if (t.hazard == Hazard.TETHERED) 6 else 0)
                }
                ?.also { used[it] = true } ?: return null
        }
    }

    private fun chooseWord(state: BattleState, random: Random, g: Double): BattleState? {
        val have = IntArray(26)
        state.board.tiles.filter { it.selectable }.forEach { have[it.letter - 'A']++ }
        val haveMask = have.indices.filter { have[it] > 0 }.fold(0) { m, k -> m or (1 shl k) }
        val found = entries.filter { e -> e.mask and haveMask.inv() == 0 && e.counts.indices.all { e.counts[it] <= have[it] } }
        if (found.isEmpty()) return null
        val weights = found.map { g.pow(it.word.length - 3) * if (it.tagged) 1.0 else 0.15 }
        val total = weights.sum()
        fun sample(): Entry {
            var roll = random.nextDouble() * total
            found.forEachIndexed { i, e -> roll -= weights[i]; if (roll < 0) return e }
            return found.last()
        }
        // Each marked tile the word uses dodges a hazard, which the bot counts as worth [DODGE_WORTH] damage.
        val marked = state.markedPositions.toSet()
        repeat(6) {
            val options = List(2) { sample() }.mapNotNull { e ->
                val positions = place(state.board, e, marked) ?: return@mapNotNull null
                val spelled = positions.fold(state.copy(selection = emptyList())) { s, p -> BattleEngine.toggleTile(s, p) }
                val preview = BattleEngine.preview(spelled, words)
                if (preview.valid) spelled to preview.totalDamage + DODGE_WORTH * positions.count { it in marked } else null
            }
            options.maxByOrNull { it.second }?.let { return it.first }
        }
        return null
    }

    private data class Run(val won: Boolean, val turns: Int, val damage: Int, val hpLostPct: Int, val perEnemyTurnPct: Double)

    private fun play(enemy: EnemyDef, chapter: Int, shape: BoardShape, seed: Int): Run {
        val random = Random(seed)
        val level = (1 + 1.3 * (chapter - 1)).roundToInt().coerceIn(1, Levels.MAX)
        val hero = Levels.stats(level)
        val charms = if (chapter <= 10) 15 else 30
        var s = BattleEngine.start(enemy, random, Inventory(), hero = hero, playable = { words.isPlayable(it) }, shape = shape)
        s = s.copy(focusPct = s.focusPct + charms)
        var turns = 0
        var dealt = 0
        var lowest = s.heroHp
        var enemyTurns = 0
        while (!s.isOver && turns < 40) {
            s = when (s.phase) {
                Phase.PLAYER_TURN -> {
                    turns++
                    val spelled = chooseWord(s, random, skill(chapter))
                    if (spelled == null) BattleEngine.newLetters(s, random) { words.isPlayable(it) }
                    else {
                        val before = s.enemyHp
                        BattleEngine.cast(spelled, words, random) { words.isPlayable(it) }.also { dealt += (before - it.enemyHp).coerceAtLeast(0) }
                    }
                }
                Phase.ENEMY_TURN -> BattleEngine.enemyTurn(s, random).also { enemyTurns++ }
                else -> s
            }
            // A win heals Wren, so the low point is what the fight cost.
            if (!s.isOver) lowest = minOf(lowest, s.heroHp)
        }
        val won = s.phase == Phase.VICTORY
        val lost = if (won) (s.heroMaxHp - lowest) * 100 / s.heroMaxHp else 100
        return Run(won, turns, dealt, lost, (s.heroMaxHp - lowest) * 100.0 / s.heroMaxHp / maxOf(1, enemyTurns))
    }

    @Test
    fun report() {
        assumeTrue(System.getenv("STARWRIGHT_BALANCE") != null)
        val shape = if (System.getenv("STARWRIGHT_BOARD") == "5x4") BoardShape.WIDE else BoardShape.SQUARE
        val trials = System.getenv("STARWRIGHT_TRIALS")?.toIntOrNull() ?: 16
        val target = mapOf(Role.REGULAR to "~3 / 35%", Role.ELITE to "~5 / 55%", Role.BOSS to "~7 / 75%", Role.FINALE to "~9 / 100%")
        val out = StringBuilder("${shape.label} board, $trials runs per battle, no items\n")
        out.append(String.format("%-4s %-28s %-8s %4s %6s %8s %7s %6s %7s %6s  %s%n", "ch", "enemy", "role", "HP", "win%", "turns", "dmg/t", "Dref", "HPlost", "/turn", "target"))
        val byRole = mutableMapOf<Role, MutableList<Run>>()
        for (chapter in Campaign.chapters) for (enemy in chapter.battles) {
            val runs = (1..trials).map { play(enemy, chapter.number, shape, it * 7919 + chapter.number) }
            if (!chapter.setPiece) byRole.getOrPut(enemy.role) { mutableListOf() } += runs
            val dref = 12.5 + 1.25 * chapter.number
            out.append(String.format(
                "%-4d %-28s %-8s %4d %5d%% %8.1f %7.1f %6.1f %6d%% %5.1f%%  %s%n",
                chapter.number, enemy.name.take(28), enemy.role.name.lowercase(), enemy.maxHp,
                runs.count { it.won } * 100 / runs.size, runs.map { it.turns }.average(),
                runs.sumOf { it.damage }.toDouble() / runs.sumOf { it.turns }, dref, runs.map { it.hpLostPct }.average().roundToInt(),
                runs.map { it.perEnemyTurnPct }.average(),
                if (chapter.setPiece) "set piece" else target[enemy.role],
            ))
        }
        out.append("\nBy role (set pieces left out): win%, turns, HP lost, HP lost per enemy turn\n")
        byRole.forEach { (role, runs) ->
            out.append(String.format(
                "%-8s %3d%%  %4.1f  %3d%%  %4.1f%%%n", role.name.lowercase(), runs.count { it.won } * 100 / runs.size,
                runs.map { it.turns }.average(), runs.map { it.hpLostPct }.average().roundToInt(), runs.map { it.perEnemyTurnPct }.average(),
            ))
        }
        File("build/balance${if (shape == BoardShape.WIDE) "-5x4" else ""}.txt").writeText(out.toString())
        println(out)
    }
}
