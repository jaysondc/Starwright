package com.starwright.game.logic

import kotlin.random.Random

/** The worst the foe's next move can do, after everything protecting Wren. */
data class Forecast(val move: EnemyMove, val hits: Int, val damage: Int, val knockout: Boolean, val heavy: Boolean, val powered: Boolean)

/** The least and most each hit of a move can take, after everything that scales it and everything on Wren but her Ward. */
data class IncomingHits(val low: List<Int>, val high: List<Int>)

/** Wren's call before a dangerous turn. The intent badge keeps the numbers; this only says to look at it. */
object Warnings {
    /** A turn is heavy when it could take this share of Wren's max HP, or this share of the HP she has left. */
    const val HEAVY_PCT = 30
    const val HEAVY_LEFT_PCT = 50

    /** Rolls the top of every damage range, so a forecast is the worst case. Everything else it draws stays ordinary. */
    private class HighRolls : Random() {
        private val plain = Random(1)
        override fun nextBits(bitCount: Int) = plain.nextBits(bitCount)
        override fun nextInt(from: Int, until: Int) = until - 1
    }

    /** Rolls the bottom of every damage range, for the least a move can do. */
    private class LowRolls : Random() {
        private val plain = Random(1)
        override fun nextBits(bitCount: Int) = plain.nextBits(bitCount)
        override fun nextInt(from: Int, until: Int) = from
    }

    /**
     * What the hits of the foe's next move would really take, played out on a copy of [state]: Wind Up, rage, echoes, the
     * Moon, Guard and the rest are all counted, only Ward isn't. A Moon in [aim], the word being spelled, counts too, and
     * so does what an echoing foe would send back. Null when the move doesn't hit, or the foe would fall before it moves.
     */
    fun incoming(state: BattleState, aim: WordPreview? = null): IncomingHits? {
        if (state.isOver) return null
        val moon = aim != null && state.selectedTiles.any { it.shining == StarKind.MOON }
        val turn = state.copy(
            phase = Phase.ENEMY_TURN,
            moonTurns = if (moon) maxOf(1, state.moonTurns) else state.moonTurns,
            echo = if (aim != null && state.traits.echoPct > 0) aim.totalDamage * state.traits.echoPct / 100 else state.echo,
        )
        fun hits(random: Random) = BattleEngine.enemyTurn(turn, random).lastEnemy?.takeIf { it.id != state.lastEnemy?.id }?.hits.orEmpty()
        val low = hits(LowRolls()); val high = hits(HighRolls())
        return if (high.isEmpty() || low.size != high.size) null else IncomingHits(low, high)
    }

    /**
     * Plays the foe's next turn on a copy of [state]. [aim] is the word being spelled: its costs, its guard against the
     * blow, and what an echoing foe would send back are counted. Without one, a lure about to burst still is.
     */
    fun forecast(state: BattleState, aim: WordPreview? = null): Forecast? {
        if (state.phase != Phase.PLAYER_TURN || aim?.lethal == true) return null
        val stars = if (aim == null) emptyList() else state.selectedTiles.mapNotNull { it.shining }
        val guarded = StarKind.HALO in stars
        val cost = if (guarded) 0 else (aim?.cost ?: if (state.barbTurns > 0) state.barbs else 0) +
            BattleEngine.lureBurst(state, if (aim == null) emptyList() else state.selection)
        val soaked = minOf(state.ward, cost)
        val turn = state.copy(
            phase = Phase.ENEMY_TURN,
            heroHp = maxOf(1, state.heroHp - if (state.invincible) 0 else cost - soaked),
            ward = state.ward - soaked,
            frozen = state.frozen || aim?.freezes == true,
            haloProtection = state.haloProtection || guarded,
            moonTurns = if (StarKind.MOON in stars) maxOf(1, state.moonTurns) else state.moonTurns,
            echo = if (aim != null && state.traits.echoPct > 0) aim.totalDamage * state.traits.echoPct / 100 else state.echo,
        )
        val after = BattleEngine.enemyTurn(turn, HighRolls())
        val event = after.lastEnemy?.takeIf { after !== turn && it.id != state.lastEnemy?.id } ?: return null
        return Forecast(event.move, event.hits.size, event.damage, after.heroHp == 0, event.damage > 0 && (event.damage * 100 >= state.heroMaxHp * HEAVY_PCT || event.damage * 100 >= turn.heroHp * HEAVY_LEFT_PCT), turn.windUp && event.damage > 0)
    }

    private class Call(val line: String, val foes: Set<String>, val chapter: Int, val on: (BattleState, Forecast) -> Boolean)

    private fun by(vararg ids: String, line: String, on: (BattleState, Forecast) -> Boolean) = Call(line, ids.toSet(), 0, on)
    private fun chapter(number: Int, line: String, on: (BattleState, Forecast) -> Boolean) = Call(line, emptySet(), number, on)

    private val windUp = { _: BattleState, f: Forecast -> f.powered }
    private val heavyFlurry = { _: BattleState, f: Forecast -> f.heavy && f.move is EnemyMove.Flurry }
    private val starTheft = { s: BattleState, f: Forecast -> s.lit && f.move is EnemyMove.Pilfer && f.move.stars > 1 }
    private val BattleState.lit get() = board.tiles.any { it.shining != null }

    /** Told apart from the foes' own calls because it outranks them. A burst can't be blocked by defeating the next move. */
    private val bursting = mapOf(2 to "That light's about to pop!", 3 to "That flame's getting big.", 6 to "That light's about to go!")

    /** The first that fits is said. Foes come before their chapter's general calls. */
    private val calls = listOf(
        by("cinder_jackal", line = "Watch it. Three this time.") { _, f -> f.heavy && f.hits == 3 },
        by("lampless_king", line = "He's setting a trap.") { s, f -> f.move is EnemyMove.Lure && s.moveIndex < s.pattern.size },
        by("lampless_king", line = "Heads up!") { _, f -> f.heavy && f.move is EnemyMove.Strike },
        chapter(1, "This is going to hurt.") { _, f -> f.heavy },
        by("old_snapjaw", line = "Watch those jaws!", on = windUp),
        chapter(2, "Hang on tight.") { _, f -> f.heavy },
        chapter(3, "Here it all comes!", heavyFlurry),
        by("iron_miller", line = "Quick, clear the roots!") { s, f -> f.powered && s.board.tiles.any { it.hazard == Hazard.ROOTED } },
        chapter(4, "Here comes the big swing!", windUp),
        by("ashen_stag", line = "There's more coming!") { s, f -> f.move is EnemyMove.Scorch && s.moveIndex % s.pattern.size == 1 },
        by("heath_blaze", line = "He's coming round again!", on = heavyFlurry),
        by("barrow_brock", line = "He's had enough!") { s, f -> s.enraged && f.damage > 0 },
        by("bellkeeper", line = "Here comes the ringing.") { _, f -> f.move is EnemyMove.Flurry && f.damage > 0 },
        by("black_beacon", line = "Use them before he does!") { s, f -> s.lit && f.move is EnemyMove.Snuff },
        by("black_beacon", line = "Mind that beam!") { s, f -> s.echo > 0 && f.damage > 0 },
        by("wick", line = "One more try. Come here!") { s, _ -> s.turnsToEscape == 1 },
        by("old_hoot", line = "Three in a row!", on = heavyFlurry),
        by("hollow_antler", line = "Use the shiny one!") { s, f -> s.lit && f.move is EnemyMove.Brace },
        by("moonhorn", line = "Here come the claws.", on = heavyFlurry),
        by("gate_sentinel", line = "That one's going to hurt!", on = windUp),
        by("last_whisper", line = "It's coming back at me.") { s, f -> s.echo > 0 && !s.echoDelayed && f.damage > 0 },
        by("dusk_warden", line = "Here come three!", on = heavyFlurry),
        by("gate_warder", "gatekeeper", "dusk_warden", line = "Watch the gate!", on = windUp),
        by("voiceless_hart", line = "Three hits. Get ready.", on = windUp),
        by("antlered_hush", line = "Watch those antlers!", on = windUp),
        by("spore_queen", line = "Keep that patch small!") { _, f -> f.move is EnemyMove.Blight },
        by("cave_slug", line = "Don't let it slime me twice.") { s, f -> f.move is EnemyMove.Venom && s.venomTurns > 0 },
        by("hoarfang", line = "Here comes the pounce!", on = windUp),
        by("glass_mammoth", line = "Use the ice!") { s, _ -> s.board.tiles.count { it.hazard == Hazard.RIMED } >= 3 },
        by("ninth_bell", line = "Get that word in now!") { _, f -> f.move is EnemyMove.Drift },
        by("bell_below", line = "Long one this time.") { s, _ -> s.highTide },
        by("rose_knight", line = "Look out for the point!", on = windUp),
        chapter(15, "Need a shining tile.") { s, _ -> s.woundTurns > 1 },
        by("spire_gargoyle", line = "Here comes the whole roof!", on = windUp),
        by("belfry_bat", line = "Both wings. Duck!", on = heavyFlurry),
        by("black_magistrate", line = "Here comes the verdict.", on = windUp),
        chapter(18, "Spend the stars!", starTheft),
        by("foreman_of_rust", line = "Get clear of that swing!", on = windUp),
        by("mirror_carp", line = "Watch the rebound!") { _, f -> f.move is EnemyMove.Reflect },
        chapter(19, "Two bites!") { _, f -> f.heavy && f.hits == 2 },
        by("fallen_astrologer", line = "Use those lights!", on = starTheft),
        chapter(20, "Here comes a big one!", windUp),
        by("thunder_roc", line = "Both wings. Get ready!", on = windUp),
        by("storm_shepherd", line = "Spend a shining one!") { s, _ -> s.stormCharge >= 9 && s.lit },
        by("thunderhead", line = "Here comes the thunder!", on = windUp),
        by("dial_knight", line = "Don't let that one through.") { s, f -> f.move is EnemyMove.Stun && s.steady == 0 },
        by("dial_knight", line = "Mind the big hand!", on = windUp),
        by("thirteenth_hour", line = "Here come the roots again.") { s, f -> f.move is EnemyMove.Root && s.moveIndex % s.pattern.size == 3 },
        by("astronomer_engine", line = "Use that letter while it's here.") { _, f -> f.move is EnemyMove.Babble },
        by("ash_orchardist", line = "Use it before it hits bottom!") { s, _ -> s.board.tiles.any { it.hazard == Hazard.WILDFIRE } },
        by("furnace_boar", line = "Here he comes!", on = heavyFlurry),
        by("comet_hound_alpha", line = "All three. Get ready!", on = windUp),
        by("white_pursuer", line = "Four this time!") { _, f -> f.move is EnemyMove.Flurry && f.damage > 0 },
        by("burning_page", "falling_star", line = "Mind the heat!") { _, f -> f.move is EnemyMove.Scorch },
        by("star_husk", line = "Big cold one coming!", on = windUp),
        by("milestone_golem", line = "Stop him before we turn to stone!") { s, f -> f.move is EnemyMove.Petrify && s.steady == 0 },
        chapter(26, "Spend them first!", starTheft),
        by("hollow_wren", line = "Here come three!") { s, f -> s.mirrorVolley && f.damage > 0 },
        by("silver_double", line = "Watch the glass!") { s, _ -> s.panes > 0 },
        by("bookbinder", line = "Don't let him finish that stitch!") { s, f -> f.move is EnemyMove.Stun && s.steady == 0 },
        by("blank_librarian", line = "Quick, use this word!") { _, f -> f.move is EnemyMove.Babble },
        by("star-eater", line = "That mouth's opening!", on = windUp),
        by("broken_zodiac", line = "Four in a row!") { _, f -> f.move is EnemyMove.Flurry && f.damage > 0 },
        by("first_shadow", "hollow", line = "Watch where it spreads!") { _, f -> f.move is EnemyMove.Blight && f.move.tiles > 1 },
        by("hollow", line = "Three more, then bed.") { _, f -> f.move is EnemyMove.Flurry && f.damage > 0 },
    )

    private const val REBOUND = "Easy. That'll come back."
    private const val HEAVY = "This is going to hurt."

    /** Every line she can say here. */
    internal val lines: List<String> = calls.map { it.line } + bursting.values + listOf("That one's about to burst!", "That could knock me out!", "I can't take that hit.", REBOUND, HEAVY)

    /**
     * What to call out now, or null. A possible knockout comes first, then a lure about to burst, then the move. While a
     * word is being spelled only a knockout or the word's own rebound still speaks: the rest has been said.
     */
    fun of(state: BattleState, aim: WordPreview? = null): String? {
        val f = forecast(state, aim) ?: return null
        val number = Campaign.chapterOf(state.enemy)?.number ?: 1
        return when {
            f.knockout -> if (number == 2 || number == 11) "I can't take that hit." else "That could knock me out!"
            aim != null -> REBOUND.takeIf { state.traits.echoPct > 0 && f.heavy && f.hits > 0 }
            BattleEngine.lureBurst(state, emptyList()) > 0 -> bursting[number] ?: "That one's about to burst!"
            else -> calls.firstOrNull { (state.enemy.id in it.foes || number == it.chapter) && it.on(state, f) }?.line ?: HEAVY.takeIf { f.heavy }
        }
    }
}
