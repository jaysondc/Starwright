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
 * finds two words (favoring short ones, obscure ones rarely) and casts whichever deals more, celestial tiles, bonus words
 * and traits included. Its skill grows from Beginner at chapter 1 to Casual at chapter 10 and past it after; it has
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

    private fun skill(chapter: Int): Double = if (chapter <= 10) 0.65 + 0.30 * (chapter - 1) / 9 else 0.95 + 0.015 * (chapter - 10)

    /** How much enemy HP the reference player would give up to save one of Wren's. */
    private val hpWorth = 1.5

    /**
     * Picks tiles for [e], the way a player who reads the board does. Where a letter has several tiles: shining celestial
     * tiles first, then a lure (sooner is cheaper, and on its last turn it costs the same used or not), a shadow that
     * threatens a star, and a tile that thaws a frozen one; thorned, rimed and drained tiles last.
     */
    private fun place(board: Board, e: Entry): List<Int>? {
        val used = BooleanArray(board.size)
        fun appeal(p: Int): Int {
            val t = board[p]
            val around = board.neighbors(p)
            return (if (t.shining != null) 10 else 0) + (if (around.any { board[it].hazard == Hazard.FROZEN }) 3 else 0) + when (t.hazard) {
                Hazard.LURING -> 5
                Hazard.SHADOWED -> 6
                Hazard.BLIGHTED -> 2
                Hazard.HOLLOWED -> -4
                Hazard.THORNED -> -3
                Hazard.RIMED -> -2
                Hazard.FROZEN -> -2
                Hazard.SMOULDERING -> 8
                else -> 0
            }
        }
        return e.tiles.map { letter ->
            board.tiles.indices.filter { !used[it] && board[it].selectable && board[it].letter == letter }
                .maxByOrNull(::appeal)?.also { used[it] = true } ?: return null
        }
    }

    /** What a word is worth to the reference player: its damage, less what it costs now and what it leaves behind. */
    private fun worth(s: BattleState, preview: WordPreview): Double {
        if (preview.lethal) return 1000.0
        val reach = s.board.reach(s.selection)
        // A lure left alone costs more later: the step from this turn's price to the next one's.
        val waiting = s.board.tiles.indices.filter { it !in s.selection && s.board[it].hazard == Hazard.LURING && s.board[it].hazardTurns > 1 }
            .sumOf { BattleEngine.lureCost(s, s.board[it].hazardTurns - 1) }
        val shatterValue = reach.shattering.sumOf { position ->
            val tile = s.board[position]
            (if (tile.hazard != null) 3 else 0) - (if (tile.shining != null) 5 else 0)
        }
        val clearedSources = s.selection.count { s.board[it].hazard in setOf(Hazard.SHADOWED, Hazard.BLIGHTED) }
        return preview.totalDamage - hpWorth * (preview.cost + BattleEngine.lureBurst(s) + waiting * 0.5) +
            3 * clearedSources + shatterValue + 3 * reach.thawing.size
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
        // With a lure on the board, the player also looks for a word that uses it.
        val lured = state.board.tiles.filter { it.hazard == Hazard.LURING }.map { it.letter }.toSet()
        repeat(6) {
            val picks = List(2) { sample() } + listOfNotNull(if (lured.isEmpty()) null else (1..12).firstNotNullOfOrNull { sample().takeIf { e -> e.tiles.any { c -> c in lured } } })
            val options = picks.mapNotNull { e ->
                val positions = place(state.board, e) ?: return@mapNotNull null
                val spelled = positions.fold(state.copy(selection = emptyList())) { s, p -> BattleEngine.toggleTile(s, p) }
                val preview = BattleEngine.preview(spelled, words)
                if (preview.valid) spelled to worth(spelled, preview) else null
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
        val s = BattleEngine.start(enemy, random, Inventory(), hero = hero, playable = { words.isPlayable(it) }, shape = shape)
        return fight(s.copy(focusPct = s.focusPct + charms), chapter, random).first
    }

    private fun fight(opening: BattleState, chapter: Int, random: Random): Pair<Run, BattleState> {
        var s = opening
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
        val lost = (s.heroMaxHp - minOf(lowest, s.heroHp)) * 100 / s.heroMaxHp
        return Run(won, turns, dealt, lost, (s.heroMaxHp - lowest) * 100.0 / s.heroMaxHp / maxOf(1, enemyTurns)) to s
    }

    @Test
    fun report() {
        assumeTrue(System.getenv("STARWRIGHT_BALANCE") != null)
        val shape = if (System.getenv("STARWRIGHT_BOARD") == "5x4") BoardShape.WIDE else BoardShape.SQUARE
        val trials = System.getenv("STARWRIGHT_TRIALS")?.toIntOrNull() ?: 16
        val target = mapOf(Role.REGULAR to "~30%", Role.ELITE to "~50%", Role.BOSS to "~70%", Role.FINALE to "~85%")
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
        expeditions(shape, trials)
    }

    /** First visits with prior chapters cleared once, including elites. No synthetic focus or items. */
    private fun expeditions(shape: BoardShape, trials: Int) {
        val out = StringBuilder("area gear clears mastered retries / $trials attempts per row\n")
        for (area in (1..13).toList() + 20) {
            val prior = Campaign.chapters.filter { it.number < area }
            val xp = prior.sumOf { ch -> ch.battles.sumOf { Levels.xpForWin(ch.number, it.role, true) } }
            val progress = ExpeditionProgress(prior.map { it.number }.toSet(), guardianGear = true)
            val history = ExpeditionHistory(xp = xp, progress = progress).backfillCampaignGear()
            val available = listOf(Charm.STONE_SCRIPT, Charm.BRASS_SPURS, Charm.CLEAR_MIRROR, Charm.VESPER_CHIME,
                Charm.PAINTER_LEDGER, Charm.TRAIL_RATION).filter { it in history.owned }
            for (slots in if (area in 2..3) listOf(1, 2) else listOf(progress.capacity.charmSlots)) {
                val setup = ExpeditionSetup(available.take(slots), companion = listOf(Charm.MOTH_GUIDE, Charm.TANSY).firstOrNull { it in history.owned })
                var clears = 0
                var mastered = 0
                var retries = 0
                repeat(trials) { i ->
                    val random = Random((i + 1) * 7919 + area)
                    var run = Expedition.prepare(area, history = history).depart(setup, random, shape = shape, playable = words::isPlayable)
                    while (run.stage == ExpeditionStage.ENCOUNTER) {
                        val battle = fight(checkNotNull(run.start), area, random).second
                        check(battle.isOver)
                        run = run.finish(battle)
                        if (run.cleared || run.stage == ExpeditionStage.DEFEAT) break
                        if (run.stage == ExpeditionStage.RETRY) {
                            retries++
                            run = run.retry()
                        } else {
                            run = run.leaveResult()
                            if (run.stage == ExpeditionStage.FORK) run = run.chooseRoute(true)
                            run = run.arrive(random, playable = words::isPlayable)
                        }
                    }
                    if (run.cleared) clears++
                    if (run.earnedMastery) mastered++
                }
                out.appendLine("$area ${setup.charms.size} $clears $mastered $retries")
            }
        }
        File("build/expeditions-${shape.name}.txt").writeText(out.toString())
    }

    /** Paired starting boards against the same mix of hazards and celestial tiles. */
    @Test fun charmComparison() {
        assumeTrue(System.getenv("STARWRIGHT_CHARMS") != null)
        val out = File("build/charms.txt")
        out.writeText("shape skill charm damage HP-cost forged\n")
        for (shape in BoardShape.entries) for (skill in listOf(.65, .95, 1.25)) {
            val samples = (1..96).mapNotNull { seed ->
                val rng = Random(seed)
                val s = BattleEngine.start(Campaign.battles.first(), rng, shape = shape)
                val board = s.board.light(0).withStar(1, StarKind.METEOR).withHazard(listOf(2, 3), Hazard.THORNED)
                chooseWord(s.copy(board = board, plainStreak = seed % 2), rng, skill)
            }
            for (c in listOf(null, Charm.THREAD, Charm.CLASP, Charm.TELESCOPE, Charm.WAGER, Charm.GLOVES, Charm.SKYCHART)) {
                val casts = samples.map { BattleEngine.preview(it.copy(charms = listOfNotNull(c)), words) }
                out.appendText("$shape $skill $c " + listOf(casts.map { it.totalDamage }.average(),
                    casts.map { it.cost }.average(), casts.map { it.forges.size }.average()).joinToString(" ") { "%.3f".format(it) } + "\n")
            }
        }
    }
}
