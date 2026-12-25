package com.starwright.game.logic

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.pow
import kotlin.random.Random

/**
 * A balance report, not a rule test: a bot plays every campaign battle through the real engine as the reference
 * player of docs/EXPANSION.md §3b, and writes turns, damage and HP lost per battle to `app/build/balance.txt`.
 * The pressure report also counts resolved enemy damage, skipped hazard moves, placements and tiles surviving
 * enemy-turn resolution (including familiar cleanses).
 * It runs only when asked, because it takes a minute or two:
 *
 *     STARWRIGHT_BALANCE=1 ./gradlew testDebugUnitTest --tests '*BalanceReport*'
 *
 * Set `STARWRIGHT_BOARD=5x4` for the roomier board. The bot is `tools/balance_sim.py`'s search model: each turn it
 * finds two words (favoring short ones, obscure ones rarely) and casts whichever deals more, celestial tiles, bonus words
 * and traits included. Its skill grows from Beginner at chapter 1 to Casual at chapter 10 and past it after; it has
 * route-specific first-clear XP and guardian equipment. See docs/EXPEDITION_BASELINE.md.
 */
class BalanceReport {

    internal val words: WordList by lazy {
        WordList.parse(File("src/main/assets/words.txt").readLines().asSequence(), File("src/main/assets/themes.txt").readLines().asSequence())
            .let { if (modern) it.withModern(File("src/main/assets/modern.txt").readLines().asSequence()) else it }
    }

    /** The modern words are on by default. `STARWRIGHT_MODERN=0` plays without them, to compare. */
    private val modern = System.getenv("STARWRIGHT_MODERN") != "0"

    /** Each word as tile letters (Q for Qu), with its tile counts and a letter mask for a quick reject. */
    private class Entry(val word: String, val tiles: String, val counts: IntArray, val mask: Int, val tagged: Boolean)

    private val entries: List<Entry> by lazy {
        (File("src/main/assets/words.txt").readLines() + if (modern) File("src/main/assets/modern.txt").readLines() else emptyList()).mapNotNull { line ->
            val word = line.substringBefore('\t').substringBefore(':').lowercase()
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

    private val masks by lazy { IntArray(entries.size) { entries[it].mask } }

    // Intersect four letter-presence indexes, keeping original dictionary order and sampling weights.
    private val allowed by lazy {
        val index = masks
        Array(4) { group ->
            Array(if (group == 3) 32 else 128) { missing ->
                val forbidden = missing shl (7 * group)
                val bits = LongArray((index.size + 63) / 64)
                for (i in index.indices) if (index[i] and forbidden == 0)
                    bits[i / 64] = bits[i / 64] or (1L shl (i % 64))
                bits
            }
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
                Hazard.WILDFIRE -> 9
                Hazard.WILTED -> 4
                Hazard.HEXED -> -4
                else -> 0
            }
        }
        return e.tiles.map { letter ->
            board.tiles.indices.filter { !used[it] && board[it].selectable && (board[it].letter == letter || board[it].shining == StarKind.AURORA) }
                .maxByOrNull { if (board[it].shining == StarKind.AURORA) -100 else appeal(it) }?.also { used[it] = true } ?: return null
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
        val clearedSources = s.selection.count { s.board[it].hazard in setOf(Hazard.SHADOWED, Hazard.BLIGHTED, Hazard.WILTED, Hazard.WILDFIRE) }
        // A hex is paid later, and a shining tile is worth more while a wound is open.
        val closing = if (s.woundTurns > 0 && s.selectedTiles.any { it.shining != null }) s.wound * s.woundTurns else 0
        return preview.totalDamage - hpWorth * (preview.cost + preview.hex * 0.9 - closing + BattleEngine.lureBurst(s) + waiting * 0.5) +
            3 * clearedSources + shatterValue + 3 * reach.thawing.size
    }

    private data class Candidates(val entries: List<Entry>, val weights: DoubleArray, val total: Double)

    // Belt variants often see the same board. Cache only legal words, never a move or combat outcome.
    private val cache = ThreadLocal.withInitial {
        object : LinkedHashMap<String, Candidates>(512, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Candidates>?) = size > 512
        }
    }

    private fun candidates(have: IntArray, wild: Int, g: Double): Candidates {
        val absent = have.indices.filter { have[it] > 0 }.fold(0) { m, k -> m or (1 shl k) }.inv()
        val found = mutableListOf<Entry>()
        fun checkCounts(i: Int) {
            val e = entries[i]
            var missing = 0
            for (k in have.indices) {
                missing += (e.counts[k] - have[k]).coerceAtLeast(0)
                if (missing > wild) return
            }
            found += e
        }
        if (wild > 0) {
            for (i in masks.indices) if ((masks[i] and absent).countOneBits() <= wild) checkCounts(i)
        } else {
            val tables = allowed
            val a = tables[0][absent and 127]
            val b = tables[1][(absent ushr 7) and 127]
            val c = tables[2][(absent ushr 14) and 127]
            val d = tables[3][(absent ushr 21) and 31]
            for (block in a.indices) {
                var bits = a[block] and b[block] and c[block] and d[block]
                while (bits != 0L) {
                    checkCounts(block * 64 + bits.countTrailingZeroBits())
                    bits = bits and (bits - 1)
                }
            }
        }
        val weights = DoubleArray(found.size) { i ->
            val e = found[i]
            g.pow(e.word.length - 3) * if (e.tagged) 1.0 else 0.15
        }
        return Candidates(found, weights, weights.sum())
    }

    private fun options(board: Board, g: Double): Candidates {
        val have = IntArray(26)
        var wild = 0
        for (tile in board.tiles) if (tile.selectable) {
            if (tile.shining == StarKind.AURORA) wild++ else have[tile.letter - 'A']++
        }
        val key = buildString {
            for (count in have) append(count.toChar())
            append(wild.toChar())
            append(g)
        }
        return checkNotNull(cache.get()).getOrPut(key) { candidates(have, wild, g) }
    }

    @Test
    fun indexedCandidatesMatchGameDictionary() {
        assumeTrue(System.getenv("ACT3_STUDY") != null)
        val random = Random(2376)
        for (shape in BoardShape.entries) repeat(8) { i ->
            var board = Board.generate(random, shape).withLetter(1, 'Q')
            if (i % 2 == 1) board = board.withStar(0, StarKind.AURORA)
            if (i % 3 == 0) board = board.withHazard(listOf(3, 4), Hazard.ROOTED)
            val actual = options(board, 1.15).entries.map { it.word }
            check(actual.toSet() == words.spellable(board).toSet())
        }
    }

    private fun chooseWord(state: BattleState, random: Random, g: Double, huntThemes: Boolean = false): BattleState? {
        val (found, weights, total) = options(state.board, g)
        if (found.isEmpty()) return null
        fun sample(): Entry {
            var roll = random.nextDouble() * total
            found.forEachIndexed { i, e -> roll -= weights[i]; if (roll < 0) return e }
            return found.last()
        }
        // With a lure on the board, the player also looks for a word that uses it.
        val lured = state.board.tiles.filter { it.hazard == Hazard.LURING }.map { it.letter }.toSet()
        repeat(6) {
            val picks = List(2) { sample() } + listOfNotNull(if (lured.isEmpty()) null else (1..12).firstNotNullOfOrNull { sample().takeIf { e -> e.tiles.any { c -> c in lured } } })
            val bonus = if (!huntThemes) null else (1..8).firstNotNullOfOrNull {
                sample().takeIf { e -> Themes.boost(state.enemy, words.info(e.word), state.weakness) != null }
            }
            val options = (picks + listOfNotNull(bonus)).mapNotNull { e ->
                val positions = place(state.board, e) ?: return@mapNotNull null
                val selected = positions.fold(state.copy(selection = emptyList())) { s, p -> BattleEngine.toggleTile(s, p) }
                val spelled = BattleEngine.resolveAuroras(selected, words)
                val preview = BattleEngine.preview(spelled, words)
                if (preview.valid) spelled to worth(spelled, preview) else null
            }
            options.maxByOrNull { it.second }?.let { return it.first }
        }
        return null
    }

    internal data class Run(
        val won: Boolean,
        val turns: Int,
        val damage: Int,
        val hpLostPct: Int,
        val hazardMoves: Int,
        val skippedHazards: Int,
        val requested: Int,
        val placed: Int,
        val surviving: Int,
        val enemyDamage: Int,
        val enemyTurns: Int,
    )

    internal fun fight(
        opening: BattleState, chapter: Int, random: Random, supplies: Boolean,
        preference: Double = skill(chapter), turnLimit: Int = 40,
        suppressHush: Boolean = false, larkPeriod: Int = Charms.FAMILIAR_TURNS,
        observe: ((BattleState, BattleState) -> Unit)? = null,
        potionsOnly: Boolean = false, huntThemes: Boolean = false,
    ): Pair<Run, BattleState> {
        var s = opening
        var turns = 0
        var dealt = 0
        var lowest = s.heroHp
        var hazardMoves = 0
        var skippedHazards = 0
        var requested = 0
        var placed = 0
        var surviving = 0
        var enemyDamage = 0
        var enemyTurns = 0
        while (!s.isOver && turns < turnLimit) {
            val previous = s
            s = when (s.phase) {
                Phase.PLAYER_TURN -> {
                    turns++
                    if (supplies) {
                        fun use(item: Item) {
                            if (BattleEngine.canUse(s, item)) s = BattleEngine.useItem(s, item)
                        }
                        if (s.heroHp * 2 <= s.heroMaxHp) use(Item.DEWDROP)
                        if (!potionsOnly) {
                            val threat = BattleEngine.directForecast(s)?.last ?: 0
                            if (threat >= s.heroHp || threat * 4 >= s.heroMaxHp ||
                                s.nextMove is EnemyMove.Stun || s.nextMove == EnemyMove.Petrify) use(Item.QUIET_BELL)
                            use(Item.CLARITY_SALT)
                        }
                        if (s.board.tiles.count { it.hazard != null } >= 3 || s.venomTurns >= 2 || s.hexTurns == 1 || s.stasis > 1) use(Item.LANTERN_OIL)
                        if (turns == 1 && s.enemy.role != Role.REGULAR) use(Item.EMBER_VIAL)
                    }
                    if (supplies && !potionsOnly && turns == 1 && s.enemy.role in setOf(Role.BOSS, Role.FINALE) &&
                        BattleEngine.canUse(s, Item.BLANK_PAGE)) {
                        val target = s.board.tiles.indices.firstOrNull { BattleEngine.canPick(s, Item.BLANK_PAGE, it) }
                        if (target != null) s = BattleEngine.useItem(s, Item.BLANK_PAGE, listOf(target))
                    }
                    val spelled = chooseWord(s, random, preference, huntThemes)
                    if (spelled == null) BattleEngine.newLetters(s, random) { words.isPlayable(it) }
                    else {
                        val before = s.enemyHp
                        val seed = if (supplies && !potionsOnly && BattleEngine.canUse(spelled, Item.STARSEED) &&
                            !BattleEngine.preview(spelled, words).lethal)
                            spelled.selection.firstOrNull { BattleEngine.canPick(spelled, Item.STARSEED, it) } else null
                        val ready = if (seed == null) spelled else BattleEngine.useItem(spelled, Item.STARSEED, listOf(seed))
                        BattleEngine.cast(ready, words, random) { words.isPlayable(it) }.also { dealt += (before - it.enemyHp).coerceAtLeast(0) }
                    }
                }
                Phase.ENEMY_TURN -> {
                    val intended = s.pattern[s.moveIndex % s.pattern.size]
                    val count = BattleEngine.hazardTiles(intended)
                    // For cadence experiments hold charge below the trigger until the requested turn.
                    val acting = if (larkPeriod != Charms.FAMILIAR_TURNS && s.familiar == Charm.LARK_MENTOR &&
                        turns % larkPeriod != 0 && s.familiarCharge == Charms.FAMILIAR_TURNS)
                        s.copy(familiarCharge = Charms.FAMILIAR_TURNS - 1) else s
                    val resolved = BattleEngine.enemyTurn(acting, random)
                    // Counterfactual for the study only. Keep Lark's charge, boost and all other effects.
                    val next = if (suppressHush && resolved.familiar == Charm.LARK_MENTOR && resolved.mentorReady)
                        resolved.copy(hushed = false) else resolved
                    val event = next.lastEnemy?.takeIf { it.id != s.lastEnemy?.id }
                    if (event != null && next.phase != Phase.VICTORY) {
                        enemyTurns++
                        enemyDamage += event.damage + event.scorchTaken + event.venomTaken + event.woundTaken + event.hexTaken
                        if (count > 0 && (s.frozen || s.hushed)) skippedHazards++
                        val actual = BattleEngine.hazardTiles(event.move)
                        if (actual > 0) {
                            hazardMoves++
                            requested += actual
                            placed += event.targets.size
                            surviving += event.targets.count { next.board[it].hazard != null }
                        }
                    }
                    next
                }
                else -> s
            }
            observe?.invoke(previous, s)
            // A win heals Wren, so the low point is what the fight cost.
            if (!s.isOver) lowest = minOf(lowest, s.heroHp)
        }
        val won = s.phase == Phase.VICTORY
        val lost = (s.heroMaxHp - minOf(lowest, s.heroHp)) * 100 / s.heroMaxHp
        return Run(won, turns, dealt, lost, hazardMoves, skippedHazards, requested, placed, surviving, enemyDamage, enemyTurns) to s
    }

    @Test
    fun report() {
        assumeTrue(System.getenv("STARWRIGHT_BALANCE") != null)
        val shape = if (System.getenv("STARWRIGHT_BOARD") == "5x4") BoardShape.WIDE else BoardShape.SQUARE
        val trials = System.getenv("STARWRIGHT_TRIALS")?.toIntOrNull() ?: 16
        require(trials > 0)
        val rows = File("build/expeditions-${shape.name}.txt")
        val pressure = File("build/pressure-${shape.name}.txt")
        val fights = File("build/balance${if (shape == BoardShape.WIDE) "-5x4" else ""}.txt")
        pressure.printWriter().use { combat ->
            combat.println("area route supplies enemyTurns enemyDamage hazardMoves skippedHazards requested placed surviving")
            rows.printWriter().use { out ->
                fights.printWriter().use { details ->
                    out.println("area route supplies trials clears mastered retries turnsOnClears itemsUsed gear endingPotions cappedStacks")
                    details.println("area role reached wins meanTurns meanHpLostPct damagePerTurn enemy")
                    val pool = java.util.concurrent.Executors.newFixedThreadPool(4)
                    try {
                        Campaign.chapters.map { chapter ->
                            pool.submit<Triple<String, String, String>> { simulate(chapter, shape, trials) }
                        }.forEach { future ->
                            val (summary, battles, pressureRows) = future.get()
                            out.print(summary)
                            details.print(battles)
                            combat.print(pressureRows)
                            out.flush()
                        }
                    } finally {
                        pool.shutdownNow()
                    }
                }
            }
        }
    }

    private fun simulate(chapter: Chapter, shape: BoardShape, trials: Int): Triple<String, String, String> {
        val rows = StringBuilder()
        val fights = StringBuilder()
        val pressure = StringBuilder()
        val area = chapter.number
        val supplyModes = if (System.getenv("STARWRIGHT_SUPPLIED_ONLY") == "1") listOf(true) else listOf(false, true)
        for (elite in listOf(false, true)) for (supplies in supplyModes) {
            val prior = Campaign.chapters.filter { it.number < area }
            val xp = prior.sumOf { ch ->
                (if (elite) ch.battles else Campaign.required(ch)).sumOf { ch.xp(it, true) }
            }
            val cleared = prior.map { it.number }.toSet()
            val marks = if (System.getenv("STARWRIGHT_MASTERY") == "1") cleared else emptySet()
            val progress = ExpeditionProgress(cleared, marks, guardianGear = true)
            val history = ExpeditionHistory(xp = xp, progress = progress).backfillCampaignGear()
            val stock = System.getenv("STARWRIGHT_BUILD") == "stock"
            val preferred = if (stock) listOf(Charm.SUPPLY_CASE, Charm.BOTTLE_RACK, Charm.CLEAR_MIRROR) else emptyList()
            val gear = (preferred + listOf(Charm.CLOCK_ENGINE, Charm.BRASS_SPURS, Charm.PRISM_STAFF, Charm.PRISM_CHAIN,
                Charm.PAINTER_LEDGER, Charm.TRAIL_RATION)).filter { it in history.owned }.take(2)
            val companion = if (stock && Charm.TANSY in history.owned) Charm.TANSY else listOf(Charm.LARK_MENTOR, Charm.MOTH_GUIDE, Charm.TANSY).firstOrNull { it in history.owned }
            val setup = ExpeditionSetup(gear, belt = Items.potions, companion = companion)
            val results = mutableMapOf<EnemyDef, MutableList<Run>>()
            val encounters = mutableListOf<Run>()
            var clears = 0
            var mastered = 0
            var retries = 0
            var turnsOnClears = 0
            var items = 0
            var ending = 0
            var capped = 0
            repeat(trials) { i ->
                val random = Random((i + 1) * 7919 + area)
                var run = Expedition.prepare(area, history = history).depart(setup, random, shape = shape, playable = words::isPlayable)
                var turns = 0
                var retrying = false
                while (run.stage == ExpeditionStage.ENCOUNTER) {
                    val (stats, battle) = fight(checkNotNull(run.start), area, random, supplies)
                    check(battle.isOver)
                    encounters += stats
                    if (!retrying) results.getOrPut(battle.enemy) { mutableListOf() } += stats
                    turns += stats.turns
                    items += battle.spent.size
                    run = run.finish(battle)
                    if (run.cleared || run.stage == ExpeditionStage.DEFEAT) break
                    retrying = run.stage == ExpeditionStage.RETRY
                    if (retrying) {
                        retries++
                        run = run.retry()
                    } else {
                        run = run.leaveResult()
                        if (run.stage == ExpeditionStage.FORK) run = run.chooseRoute(elite)
                        run = run.arrive(random, playable = words::isPlayable)
                    }
                }
                check(run.cleared || run.stage == ExpeditionStage.DEFEAT)
                if (run.cleared) {
                    clears++
                    turnsOnClears += turns
                }
                if (run.earnedMastery) mastered++
                ending += Items.potions.sumOf { run.inventory[it] }
                capped += Items.potions.count { run.inventory[it] == it.cap }
            }
            val route = if (elite) "full" else "direct"
            rows.appendLine("$area $route $supplies $trials $clears $mastered $retries $turnsOnClears $items ${(gear + listOfNotNull(companion)).joinToString(",")} $ending $capped")
            val totals = listOf(
                encounters.sumOf { it.enemyTurns }, encounters.sumOf { it.enemyDamage },
                encounters.sumOf { it.hazardMoves }, encounters.sumOf { it.skippedHazards },
                encounters.sumOf { it.requested }, encounters.sumOf { it.placed }, encounters.sumOf { it.surviving },
            )
            pressure.appendLine("$area $route $supplies ${totals.joinToString(" ")}")
            if (elite && !supplies) for ((enemy, runs) in results) {
                fights.appendLine(String.format(java.util.Locale.ROOT, "%d %s %d %d %.2f %.2f %.2f %s",
                    area, enemy.role, runs.size, runs.count { it.won }, runs.map { it.turns }.average(),
                    runs.map { it.hpLostPct }.average(), runs.sumOf { it.damage }.toDouble() / runs.sumOf { it.turns }, enemy.name))
            }
        }
        return Triple(rows.toString(), fights.toString(), pressure.toString())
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
