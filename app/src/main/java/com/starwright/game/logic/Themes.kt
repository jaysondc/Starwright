package com.starwright.game.logic

/**
 * A family of words a chapter's enemies (or one enemy) are weak to: bonus words. [categories] are WordNet 3.1
 * lexicographer files; `assets/themes.txt` lists the accepted words in each (built by `tools/wordnet_themes.py`).
 * A word counts when one of its two most common senses falls in the category. [examples] are shown in hints.
 */
enum class WordTheme(val label: String, val categories: List<String>, val examples: List<String>) {
    SKY_AND_SHORE("Sky and shore", listOf("noun.object"), listOf("STAR", "MOON", "SHORE", "STONE")),
    GROWING_THINGS("Growing things", listOf("noun.plant"), listOf("REED", "MOSS", "OAK", "FERN")),
    FOOD_AND_DRINK("Food and drink", listOf("noun.food"), listOf("BREAD", "PIE", "TEA", "HONEY")),
    MADE_THINGS("Made things", listOf("noun.artifact"), listOf("LAMP", "ROPE", "BOAT", "BELL")),
    WEATHER_AND_FIRE("Weather and fire", listOf("noun.phenomenon"), listOf("STORM", "SMOKE", "WIND", "RAIN")),
    THE_BODY("The body", listOf("noun.body"), listOf("HAND", "HEART", "BONE", "EYE")),
    CREATURES("Creatures", listOf("noun.animal"), listOf("OWL", "FOX", "MOTH", "WOLF")),
    SPEAKING("Speaking words", listOf("verb.communication"), listOf("SAY", "CALL", "SHOUT", "WHISPER")),
    TIME("Time", listOf("noun.time"), listOf("DUSK", "DAWN", "NIGHT", "HOUR")),
    MOVING("Moving words", listOf("verb.motion"), listOf("RUN", "SWIM", "LEAP", "CLIMB")),
    MATTER("Matter", listOf("noun.substance"), listOf("IRON", "SALT", "GLASS", "SAND")),
    CHANGE("Change words", listOf("verb.change"), listOf("MELT", "GROW", "FADE", "SHRINK")),
    SENSES("Sense words", listOf("verb.perception"), listOf("SEE", "HEAR", "SMELL", "LISTEN")),
    TOUCH("Touch words", listOf("verb.contact"), listOf("HIT", "GRAB", "TOUCH", "KNOCK")),
    FEELINGS("Feelings", listOf("noun.feeling"), listOf("FEAR", "JOY", "HOPE", "AWE")),
    MAKING("Making words", listOf("verb.creation"), listOf("BUILD", "FORGE", "PAINT", "WRITE")),
    PLACES("Places", listOf("noun.location"), listOf("TOWN", "NORTH", "FIELD", "HOME")),
    SHAPES("Shapes", listOf("noun.shape"), listOf("RING", "CIRCLE", "ARC", "CURVE")),
    WEATHER("Weather", listOf("verb.weather", "noun.phenomenon"), listOf("RAIN", "SNOW", "SLEET", "STORM")),
    MEASURES("Measures", listOf("noun.quantity"), listOf("INCH", "MILE", "TON", "DOZEN")),
    EATING("Eating words", listOf("verb.consumption"), listOf("EAT", "DRINK", "FEAST", "SIP")),
    CONTESTS("Contest words", listOf("verb.competition"), listOf("FIGHT", "WIN", "DUEL", "RACE")),
    EVENTS("Events", listOf("noun.event"), listOf("FLASH", "CRASH", "BLAST", "RACE")),
    OWNING("Owning words", listOf("verb.possession"), listOf("BUY", "SELL", "GIVE", "TRADE")),
    THINKING("Thinking words", listOf("noun.cognition", "verb.cognition"), listOf("IDEA", "DREAM", "THINK", "LEARN")),
    PEOPLE("People", listOf("noun.person"), listOf("KING", "QUEEN", "THIEF", "POET")),
}

object Themes {
    /** A chapter's theme words deal this much more to its enemies (it adds to other % boosts). */
    const val REGION_PCT = 25

    /** An enemy's personal weakness; when both apply, the larger counts. */
    const val WEAKNESS_PCT = 50

    /**
     * The theme boost a word gets against [enemy], if any: its personal weakness, or its chapter's theme, whichever
     * is larger. [weakness] is the one its current stage has (see [EnemyPhase.weakness]). Returns the theme and the percentage.
     */
    fun boost(enemy: EnemyDef, info: WordInfo, weakness: WordTheme? = enemy.weakness): Pair<WordTheme, Int>? {
        if (!info.valid) return null
        val weak = weakness?.takeIf { it in info.themes }?.let { it to WEAKNESS_PCT }
        val region = Campaign.chapterOf(enemy)?.theme?.takeIf { it in info.themes }?.let { it to REGION_PCT }
        return listOfNotNull(weak, region).maxByOrNull { it.second }
    }

    /**
     * Reads `themes.txt` (`category<TAB>word word …`) into a bitmask per word, one bit per [WordTheme] ordinal.
     * Lines starting with `#` are comments; unknown categories are skipped.
     */
    fun parse(lines: Sequence<String>): Map<String, Long> {
        val byCategory = WordTheme.entries.flatMap { t -> t.categories.map { it to t } }.groupBy({ it.first }, { it.second })
        val masks = HashMap<String, Long>(120_000)
        for (line in lines) {
            if (line.isBlank() || line.startsWith("#")) continue
            val tab = line.indexOf('\t')
            if (tab < 0) continue
            val themes = byCategory[line.substring(0, tab)] ?: continue
            val bits = themes.fold(0L) { m, t -> m or (1L shl t.ordinal) }
            line.substring(tab + 1).split(' ').forEach { w -> if (w.isNotEmpty()) masks[w] = (masks[w] ?: 0L) or bits }
        }
        return masks
    }

    fun fromMask(mask: Long): Set<WordTheme> =
        if (mask == 0L) emptySet() else WordTheme.entries.filter { mask and (1L shl it.ordinal) != 0L }.toSet()
}
