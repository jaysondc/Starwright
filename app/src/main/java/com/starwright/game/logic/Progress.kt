package com.starwright.game.logic

data class WordRecord(val word: String, val damage: Int)

/** Lifetime statistics. Everything achievements check lives here. */
data class Stats(
    val wordsCast: Int = 0,
    val totalDamage: Long = 0,
    val battlesWon: Int = 0,
    val battlesLost: Int = 0,
    val itemsUsed: Int = 0,
    val starsForged: Int = 0,
    val meteorsForged: Int = 0,
    val shuffles: Int = 0,
    val newLetters: Int = 0,
    val verbsCast: Int = 0,
    val nounsCast: Int = 0,
    val adjectivesCast: Int = 0,
    val rareWords: Int = 0,
    val flawlessWins: Int = 0,
    val closeCallWins: Int = 0,
    val quickWins: Int = 0,
    val steadyWins: Int = 0,
    val bestDamage: Int = 0,
    val maxOverkill: Int = 0,
    /** Finishing words that reached an overkill grade, and the best grade reached (-1 = none yet). */
    val overkills: Int = 0,
    val bestOverkillGrade: Int = -1,
    /** Words that hit a bonus-word theme. */
    val themeWords: Int = 0,
    val maxItemHeld: Int = 0,
    val maxCharmsEquipped: Int = 0,
    val longestWords: List<WordRecord> = emptyList(),
    val strongestWords: List<WordRecord> = emptyList(),
    val defeated: Map<String, Int> = emptyMap(),
    val seen: Set<String> = emptySet(),
) {
    val longestLength: Int get() = longestWords.maxOfOrNull { it.word.length } ?: 0

    fun afterStrike(e: StrikeEvent): Stats {
        val record = WordRecord(e.word, e.totalDamage)
        return copy(
            wordsCast = wordsCast + 1,
            totalDamage = totalDamage + e.totalDamage,
            starsForged = starsForged + e.forged.size,
            meteorsForged = meteorsForged + e.forged.count { it == StarKind.METEOR },
            verbsCast = verbsCast + if (e.info.verb) 1 else 0,
            nounsCast = nounsCast + if (e.info.noun) 1 else 0,
            adjectivesCast = adjectivesCast + if (e.info.adjective) 1 else 0,
            rareWords = rareWords + if (e.letters.any { it.letter == 'Q' || it.letter == 'Z' }) 1 else 0,
            bestDamage = maxOf(bestDamage, e.totalDamage),
            maxOverkill = maxOf(maxOverkill, e.overkill),
            overkills = overkills + if (e.grade != null) 1 else 0,
            themeWords = themeWords + if (e.theme != null) 1 else 0,
            bestOverkillGrade = maxOf(bestOverkillGrade, e.grade?.ordinal ?: -1),
            longestWords = top(longestWords + record, compareByDescending<WordRecord> { it.word.length }.thenByDescending { it.damage }),
            strongestWords = top(strongestWords + record, compareByDescending<WordRecord> { it.damage }.thenByDescending { it.word.length }),
        )
    }

    fun afterBattle(state: BattleState): Stats {
        val won = state.phase == Phase.VICTORY
        if (!won) return copy(battlesLost = battlesLost + 1, seen = seen + state.enemy.id)
        return copy(
            battlesWon = battlesWon + 1,
            flawlessWins = flawlessWins + if (state.damageTaken == 0) 1 else 0,
            closeCallWins = closeCallWins + if (state.heroHp <= 5) 1 else 0,
            quickWins = quickWins + if (state.turn <= 3) 1 else 0,
            steadyWins = steadyWins + if (!state.usedNewLetters) 1 else 0,
            defeated = defeated + (state.enemy.id to (defeated[state.enemy.id] ?: 0) + 1),
            seen = seen + state.enemy.id,
        )
    }

    fun noteInventory(inv: Inventory) = copy(maxItemHeld = maxOf(maxItemHeld, Item.entries.maxOf { inv[it] }))

    fun noteLoadout(loadout: Loadout) = copy(maxCharmsEquipped = maxOf(maxCharmsEquipped, loadout.equipped.size))

    fun encode(): String = buildList {
        add("wc=$wordsCast"); add("td=$totalDamage"); add("bw=$battlesWon"); add("bl=$battlesLost")
        add("iu=$itemsUsed"); add("sf=$starsForged"); add("cf=$meteorsForged"); add("sh=$shuffles"); add("nl=$newLetters")
        add("vc=$verbsCast"); add("nc=$nounsCast"); add("ac=$adjectivesCast"); add("rw=$rareWords")
        add("fw=$flawlessWins"); add("cw=$closeCallWins"); add("qw=$quickWins"); add("sw=$steadyWins")
        add("bd=$bestDamage"); add("mo=$maxOverkill"); add("ok=$overkills"); add("og=$bestOverkillGrade"); add("tw=$themeWords"); add("mi=$maxItemHeld"); add("mc=$maxCharmsEquipped")
        add("lw=" + longestWords.joinToString("|") { "${it.word}:${it.damage}" })
        add("st=" + strongestWords.joinToString("|") { "${it.word}:${it.damage}" })
        add("df=" + defeated.entries.joinToString("|") { "${it.key}:${it.value}" })
        add("se=" + seen.joinToString("|"))
    }.joinToString(";")

    companion object {
        const val RECORDS = 10

        private fun top(list: List<WordRecord>, order: Comparator<WordRecord>) =
            list.sortedWith(order).distinctBy { it.word }.take(RECORDS)

        fun decode(text: String?): Stats {
            if (text.isNullOrBlank()) return Stats()
            val m = text.split(";").mapNotNull { kv -> kv.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
            fun i(k: String) = m[k]?.toIntOrNull() ?: 0
            fun records(k: String) = m[k].orEmpty().split("|").mapNotNull { r ->
                r.split(":").takeIf { it.size == 2 }?.let { (w, d) -> d.toIntOrNull()?.let { WordRecord(w, it) } }
            }
            return Stats(
                wordsCast = i("wc"), totalDamage = m["td"]?.toLongOrNull() ?: 0, battlesWon = i("bw"), battlesLost = i("bl"),
                itemsUsed = i("iu"), starsForged = i("sf"), meteorsForged = i("cf"), shuffles = i("sh"), newLetters = i("nl"),
                verbsCast = i("vc"), nounsCast = i("nc"), adjectivesCast = i("ac"), rareWords = i("rw"),
                flawlessWins = i("fw"), closeCallWins = i("cw"), quickWins = i("qw"), steadyWins = i("sw"),
                bestDamage = i("bd"), maxOverkill = i("mo"), overkills = i("ok"), themeWords = i("tw"),
                bestOverkillGrade = (m["og"]?.toIntOrNull() ?: -1).coerceIn(-1, OverkillGrade.entries.lastIndex), maxItemHeld = i("mi"), maxCharmsEquipped = i("mc"),
                longestWords = records("lw"), strongestWords = records("st"),
                defeated = m["df"].orEmpty().split("|").mapNotNull { e -> e.split(":").takeIf { it.size == 2 }?.let { (k, v) -> v.toIntOrNull()?.let { k to it } } }.toMap(),
                seen = m["se"].orEmpty().split("|").filter { it.isNotBlank() }.toSet(),
            )
        }
    }
}

/** Achievement tiers, lowest first. Ladders use all four; milestones have a single goal. */
enum class Tier(val label: String) { BRONZE("Bronze"), SILVER("Silver"), GOLD("Gold"), PLATINUM("Platinum") }

/**
 * Achievements. A ladder has four goals (Bronze → Platinum) on one measure; a milestone has one.
 * [text] describes a goal: `{n}` stands for it, and `{s}` becomes "s" unless the goal is 1. [rewards] maps a tier index to the charm it awards.
 */
enum class Achievement(
    val title: String,
    val text: String,
    val goals: List<Int>,
    val rewards: Map<Int, Charm> = emptyMap(),
    val measure: (Stats) -> Int,
) {
    FIRST_LIGHT("First Light", "Win {n} battle{s}.", listOf(1, 10, 30, 75), measure = { it.battlesWon }),
    WORDSMITH("Wordsmith", "Cast {n} words.", listOf(100, 500, 1500, 5000), mapOf(0 to Charm.PRISM), { it.wordsCast }),
    LONG_HAUL("Long Haul", "Spell a word of {n} or more letters.", listOf(8, 10, 12, 14), mapOf(0 to Charm.BOOTS), { it.longestLength }),
    HEAVY_HITTER("Heavy Hitter", "Deal {n} damage with one word.", listOf(30, 60, 90, 120), measure = { it.bestDamage }),
    RARE_AIR("Rare Air", "Spell {n} word{s} using Qu or Z.", listOf(1, 10, 25, 60), mapOf(0 to Charm.LODESTONE), { it.rareWords }),
    UNTOUCHED("Untouched", "Win {n} battle{s} without losing any health.", listOf(1, 5, 15, 40), measure = { it.flawlessWins }),
    LAST_BREATH("Last Breath", "Win {n} battle{s} with 5 HP or less.", listOf(1, 3, 10, 25), measure = { it.closeCallWins }),
    QUICK_STUDY("Quick Study", "Win {n} battle{s} within 3 turns.", listOf(1, 5, 15, 40), measure = { it.quickWins }),
    STEADY_HAND("Steady Hand", "Win {n} battle{s} without using New letters.", listOf(5, 15, 40, 100), measure = { it.steadyWins }),
    STARFORGER("Starforger", "Forge {n} celestial tiles.", listOf(25, 100, 250, 600), measure = { it.starsForged }),
    METEOR_RIDER("Meteor Rider", "Forge {n} meteor tile{s}.", listOf(1, 5, 15, 40), measure = { it.meteorsForged }),
    OVERFLOW("Overflow", "Deal {n} more damage than an enemy had left.", listOf(20, 35, 50, 75), measure = { it.maxOverkill }),
    APOTHECARY("Apothecary", "Use {n} items.", listOf(25, 75, 200, 500), measure = { it.itemsUsed }),
    COLLECTOR("Collector", "Carry 5 of one item.", listOf(5), mapOf(0 to Charm.PEBBLE), { it.maxItemHeld }),
    CHARMED("Charmed", "Wear 3 charms at once.", listOf(3), measure = { it.maxCharmsEquipped }),
    DAWN_BREAKER("Dawn Breaker", "Defeat the Lampless King.", listOf(1), measure = { if ((it.defeated["lampless_king"] ?: 0) > 0) 1 else 0 }),
    SHORE_WARDEN("Shore Warden", "Defeat every enemy on the Dimming Shore.", listOf(Campaign.chapter1.battles.size), measure = { s ->
        Campaign.chapter1.battles.count { (s.defeated[it.id] ?: 0) > 0 }
    }),
    ;

    val isLadder: Boolean get() = goals.size > 1

    /** The goal of [tier] in words, e.g. "Cast 500 words." */
    fun describe(tier: Int): String {
        val goal = goals[tier.coerceIn(goals.indices)]
        return text.replace("{n}", String.format(java.util.Locale.US, "%,d", goal)).replace("{s}", if (goal == 1) "" else "s")
    }

    /** "Silver" for a ladder tier; empty for a milestone. */
    fun tierLabel(tier: Int): String = if (isLadder) Tier.entries[tier].label else ""

    /** Highest tier index whose goal is met, or -1 when none is. */
    fun tierReached(stats: Stats): Int = measure(stats).let { v -> goals.indexOfLast { v >= it } }

    /** (current value, goal of the next tier) for the codex bar; the top goal once everything is met. */
    fun progress(stats: Stats): Pair<Int, Int> {
        val v = measure(stats)
        return v to (goals.firstOrNull { v < it } ?: goals.last())
    }

    companion object {
        /** Every tier that [stats] reaches and [record] (achievement → highest tier recorded) doesn't have yet, lowest first. */
        fun newlyReached(stats: Stats, record: Map<Achievement, Int>): List<Unlock> = entries.flatMap { a ->
            ((record[a] ?: -1) + 1..a.tierReached(stats)).map { Unlock(a, it) }
        }

        fun encode(record: Map<Achievement, Int>) = record.entries.joinToString(",") { "${it.key.name}:${it.value}" }

        /**
         * Reads the saved record. Saves from before tiers listed plain names; those load as their first tier,
         * and the old second-step achievements (Lexicon, Endless Night, Supernova) as Silver of their ladder.
         */
        fun decode(text: String?): Map<Achievement, Int> {
            val record = mutableMapOf<Achievement, Int>()
            text.orEmpty().split(",").filter { it.isNotBlank() }.forEach { part ->
                val name = part.substringBefore(":")
                val tier = part.substringAfter(":", "").toIntOrNull()
                val (a, t) = LEGACY[name] ?: (named(name) ?: return@forEach) to 0
                val level = (tier ?: t).coerceIn(a.goals.indices)
                record[a] = maxOf(record[a] ?: -1, level)
            }
            return record
        }

        /** The achievement saved as [name], under its old name too (Meteor Rider was Comet Rider). */
        fun named(name: String): Achievement? = if (name == "COMET_RIDER") METEOR_RIDER else entries.firstOrNull { it.name == name }

        /** Every tier of every achievement, for debug tools. */
        fun everything(): Map<Achievement, Int> = entries.associateWith { it.goals.lastIndex }

        private val LEGACY = mapOf(
            "LEXICON" to (WORDSMITH to 1),
            "ENDLESS_NIGHT" to (LONG_HAUL to 1),
            "SUPERNOVA" to (HEAVY_HITTER to 1),
        )
    }
}

/** One tier of an achievement, as announced when it is reached. */
data class Unlock(val achievement: Achievement, val tier: Int) {
    val title: String get() = achievement.title + achievement.tierLabel(tier).let { if (it.isEmpty()) "" else " · $it" }
    val reward: Charm? get() = achievement.rewards[tier]
}
