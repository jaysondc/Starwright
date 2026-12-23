package com.starwright.game.logic

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class ReactionsTest {
    private val words = WordList.parse(File("src/main/assets/words.txt").readLines().asSequence(), File("src/main/assets/themes.txt").readLines().asSequence())

    /** Common enough words, shortest first, with their letters counted. */
    private val pool = File("src/main/assets/words.txt").readLines().map { it.substringBefore(':').uppercase() }
        .filter { it.length in 3..8 && it.all { c -> c in 'A'..'Z' && c != 'Q' } }
        .let { all -> all.filterIndexed { i, w -> i % 12 == 0 || w.length == 3 } }

    private fun spell(s: BattleState, random: Random, spend: Boolean = true, fits: (Int) -> Boolean): List<Int>? {
        val open = s.board.tiles.indices.filter { s.board[it].selectable && s.board[it].star != StarKind.AURORA }.groupBy { s.board[it].letter }
        val from = random.nextInt(pool.size)
        for (k in pool.indices) {
            val w = pool[(from + k) % pool.size]
            if (!fits(w.length)) continue
            val used = mutableListOf<Int>()
            if (w.all { c -> open[c]?.sortedByDescending { s.board[it].lit == spend }?.firstOrNull { it !in used }?.let(used::add) == true }) return used
        }
        return null
    }

    private fun battle(id: String, random: Random = Random(4)) = BattleEngine.start(Campaign.byId(id)!!, random, Inventory())

    /** Plays [foe] over and over with random words until [done], keeping both sides standing so only the cues decide. */
    private fun play(foe: EnemyDef, done: () -> Boolean, turn: (BattleState) -> Unit = {}, word: (BattleState, BattleState) -> Unit = { _, _ -> }, move: (BattleState, BattleState) -> Unit = { _, _ -> }) {
        val random = Random(foe.id.hashCode())
        for (attempt in 0 until 12) {
            var s = battle(foe.id, random)
            for (n in 0 until 14) {
                if (done() || s.phase != Phase.PLAYER_TURN) break
                // The thieves get something to take, and every third fight starts in a later phase.
                s = s.copy(heroHp = s.heroMaxHp, enemyHp = maxOf(s.enemyHp, foe.maxHp * 9 / 10).coerceAtMost(foe.maxHp - 1), ward = if (attempt % 2 == 0) 0 else 60,
                    inventory = Inventory().addAll(listOf(Item.DEWDROP, Item.EMBER_VIAL)),
                    board = s.board.tiles.indices.firstOrNull { !s.board[it].lit && s.board[it].hazard == null }?.let { s.board.withStar(it, StarKind.STAR) } ?: s.board)
                if (foe.phases.isNotEmpty() && attempt % 3 > 0) s = s.copy(stage = minOf(attempt % 3, foe.phases.size))
                turn(s)
                val again = s.archive.lastOrNull()?.takeIf { n % 2 == 1 }?.map { c -> s.board.tiles.indexOfFirst { it.letter == c } }
                    ?.takeIf { p -> p.none { it < 0 } && p.distinct().size == p.size && p.all { s.board[it].selectable } }
                val picked = again ?: spell(s, random, attempt % 4 != 1) { if (n % 3 == 0) it >= 6 else it <= 4 } ?: spell(s, random) { true }
                if (picked == null) s = BattleEngine.newLetters(s, random) else {
                    val aimed = s.copy(selection = picked)
                    val cast = BattleEngine.cast(aimed, words, random)
                    if (cast === aimed) break
                    word(aimed, cast)
                    s = cast
                }
                while (s.phase == Phase.ENEMY_TURN) {
                    val after = BattleEngine.enemyTurn(s, random)
                    move(s, after)
                    s = after
                }
            }
        }
    }

    /** Every written cue really happens in its foe's fight. */
    @Test
    fun everyLineCanBeHeard() {
        val silent = Campaign.battles.flatMap { foe ->
            val waiting = ReactionLines.of(foe.id).map { it.second }.toMutableSet()
            assertTrue(foe.id, waiting.isNotEmpty())
            play(foe, waiting::isEmpty,
                word = { a, b -> b.lastStrike?.let { waiting -= setOfNotNull(Reactions.toWord(a, b, it)) } },
                move = { a, b -> b.lastEnemy?.let { waiting -= setOfNotNull(Reactions.toMove(a, b, it)) } })
            waiting.map { "${foe.id}: $it" }
        }
        assertEquals(emptyList<String>(), silent)
    }

    /** So does every warning. */
    @Test
    fun everyWarningCanBeHeard() {
        val waiting = Warnings.lines.toMutableSet()
        for (foe in Campaign.battles) play(foe, waiting::isEmpty,
            turn = { s -> waiting -= setOf(Warnings.of(s), Warnings.of(s.copy(heroHp = 1, ward = 0)), Warnings.of(s.copy(heroHp = s.heroMaxHp * 2 / 5, ward = 0)), Warnings.of(s.copy(heroMaxHp = 500, heroHp = 500, ward = 0))).filterNotNull().toSet() },
            word = { a, _ -> waiting -= setOfNotNull(Warnings.of(a, BattleEngine.preview(a, words))) })
        assertEquals(emptySet<String>(), waiting)
    }

    @Test
    fun linesAreShortAndInWrensTables() {
        assertEquals(231, ReactionLines.lines.values.sumOf { it.size })
        assertEquals(Campaign.battles.map { it.id }.toSet(), ReactionLines.lines.keys)
        ReactionLines.lines.values.flatten().map { it.second }.plus(Warnings.lines).forEach { assertTrue(it, it.length <= 42) }
    }

    @Test
    fun warningsComeFromTheScripts() {
        val docs = listOf(File("../docs"), File("docs")).first { it.isDirectory }
        val written = docs.listFiles()!!.filter { it.name.matches(Regex("ACT_I+_CHAPTER_\\d+.md")) }
            .flatMap { f -> Regex("“(.+?)”").findAll(f.readText().substringAfter("\n## Wren in battle").substringAfter("\n## Battle lines")).map { it.groupValues[1].trim() } }.toSet()
        Warnings.lines.forEach { assertTrue(it, it in written) }
    }

    @Test
    fun aKnockoutIsCalledBeforeAnythingElseAndProtectionQuietsIt() {
        val king = battle("lampless_king").copy(forcedMove = EnemyMove.Strike(9, 12), heroMaxHp = 60, heroHp = 12)
        assertEquals("That could knock me out!", Warnings.of(king))
        assertEquals(1, 13 - Warnings.forecast(king)!!.damage)
        assertEquals("Heads up!", Warnings.of(king.copy(heroHp = 13)))
        assertEquals("Heads up!", Warnings.of(king.copy(ward = 5)))
        assertNull(Warnings.of(king.copy(ward = 12)))
        assertNull(Warnings.of(king.copy(haloProtection = true)))
        assertNull(Warnings.of(king.copy(frozen = true)))
        assertNull(Warnings.of(king.copy(phase = Phase.ENEMY_TURN)))
        assertEquals("I can't take that hit.", Warnings.of(battle("reedling").copy(forcedMove = EnemyMove.Strike(9, 12), heroHp = 5)))
    }

    @Test
    fun aWordQuietsEveryWarningButAKnockout() {
        val fine = WordPreview("CAT", true, 6)
        val low = battle("lampless_king").copy(forcedMove = EnemyMove.Strike(9, 12), heroMaxHp = 60, heroHp = 12)
        assertEquals("That could knock me out!", Warnings.of(low, fine))
        assertNull(Warnings.of(low, fine.copy(lethal = true)))
        assertNull(Warnings.of(low, fine.copy(freezes = true)))
        // Its own cost can be what makes the next blow the last.
        assertNull(Warnings.of(low.copy(heroHp = 14), fine))
        assertEquals("That could knock me out!", Warnings.of(low.copy(heroHp = 14), fine.copy(cost = 3)))
        val heavy = battle("lampless_king").copy(forcedMove = EnemyMove.Strike(9, 12), heroMaxHp = 40, heroHp = 40)
        assertEquals("Heads up!", Warnings.of(heavy))
        assertNull(Warnings.of(heavy, fine))
    }

    @Test
    fun heavyMeansThirtyPercentOrHalfOfWhatIsLeft() {
        val s = battle("brine_lurker").copy(heroMaxHp = 40, heroHp = 40)
        assertEquals("This is going to hurt.", Warnings.of(s.copy(forcedMove = EnemyMove.Strike(6, 12))))
        assertNull(Warnings.of(s.copy(forcedMove = EnemyMove.Strike(6, 11))))
        assertEquals("This is going to hurt.", Warnings.of(s.copy(heroHp = 22, forcedMove = EnemyMove.Strike(6, 11))))
        assertNull(Warnings.of(s.copy(heroHp = 23, forcedMove = EnemyMove.Strike(6, 11))))
        assertNull(Warnings.of(s.copy(heroHp = 1, forcedMove = EnemyMove.Hollow(2, 0))))
    }

    @Test
    fun foesGetTheirOwnCalls() {
        fun at(id: String, move: EnemyMove, change: BattleState.() -> BattleState = { this }) = Warnings.of(battle(id).copy(heroMaxHp = 200, heroHp = 200, forcedMove = move).change())
        assertEquals("He's setting a trap.", at("lampless_king", EnemyMove.Lure(4)))
        assertNull(at("lampless_king", EnemyMove.Lure(4)) { copy(moveIndex = 7) })
        assertEquals("Watch those jaws!", at("old_snapjaw", EnemyMove.Strike(10, 11)) { copy(windUp = true) })
        assertEquals("One more try. Come here!", at("wick", EnemyMove.Shadow(1, 0)) { copy(turn = 8) })
        assertNull(at("wick", EnemyMove.Shadow(1, 0)) { copy(turn = 7) })
        val plain = battle("black_beacon").board.let { b -> b.copy(tiles = b.tiles.map { it.copy(star = null) }) }
        assertNull(at("black_beacon", EnemyMove.Snuff(2)) { copy(board = plain) })
        assertEquals("Use them before he does!", at("black_beacon", EnemyMove.Snuff(2)) { copy(board = plain.withStar(0, StarKind.STAR)) })
        assertEquals("That one's about to burst!", at("murk_moth", EnemyMove.Strike(1, 2)) { copy(board = plain.withHazard(listOf(2), Hazard.LURING, 1)) })
        assertEquals("That light's about to pop!", at("reedling", EnemyMove.Strike(1, 2)) { copy(board = plain.withHazard(listOf(2), Hazard.LURING, 1)) })
        assertEquals("Here come three!", at("hollow_wren", EnemyMove.Flurry(3, 10, 13)) { copy(mirrorVolley = true) })
    }

    @Test
    fun aForecastChangesNothingAndNeverUnderstates() {
        for (foe in Campaign.battles) repeat(3) { i ->
            val random = Random(i)
            var s = battle(foe.id, random)
            repeat(foe.pattern.size) {
                if (s.phase != Phase.PLAYER_TURN) return@repeat
                s = s.copy(heroHp = s.heroMaxHp)
                val copy = s.copy()
                val worst = Warnings.forecast(s)!!
                assertEquals(copy, s)
                val after = BattleEngine.enemyTurn(s.copy(phase = Phase.ENEMY_TURN), random)
                assertEquals(foe.id, after.lastEnemy!!.move, worst.move)
                assertTrue("${foe.id} ${worst.move}", after.lastEnemy!!.damage <= worst.damage)
                s = after
            }
        }
    }

    @Test
    fun generalRemarksUseTheAgreedNumbers() {
        val before = battle("gloomwisp").copy(heroMaxHp = 100, heroHp = 30, stage = 0)
        fun strike(word: String, tier: Int = 0, healed: Int = 0, killed: Boolean = false) = StrikeEvent(1, word, emptyList(), 5, emptyList(), DamageParts(0, 100), WordInfo(true), 0, healed, 0, emptyList(), killed, 0, tier = tier)
        assertEquals("I needed that.", Reactions.toWord(before, before, strike("CAT", healed = 4)))
        assertNull(Reactions.toWord(before.copy(heroHp = 31), before, strike("CAT", healed = 4)))
        assertEquals("Wait, I can fit the whole thing?", Reactions.toWord(before, before, strike("LANTERN")))
        assertNull(Reactions.toWord(before, before, strike("CANDLE")))
        assertEquals("Ooh!", Reactions.toWord(before, before, strike("CAT", tier = 3)))
        assertNull(Reactions.toWord(before, before, strike("LANTERN", tier = 5, killed = true)))
        assertEquals("I needed that.", Reactions.toItem(before, before.copy(heroHp = 40)))
        val bite = EnemyEvent(9, EnemyMove.Drift(1, 4), listOf(4), 4, 0, emptyList(), 0)
        assertEquals("I'm okay. I'm okay.", Reactions.toMove(before, before.copy(heroHp = 15), bite))
        assertNull(Reactions.toMove(before, before.copy(heroHp = 16), bite))
    }
}
