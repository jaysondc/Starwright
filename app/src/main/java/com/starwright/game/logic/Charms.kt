package com.starwright.game.logic

/** Equipment. Wren can wear up to [Loadout.SLOTS] charms; each changes the rules a little. */
/** Equipment. [familiar] charms act on their own every few turns instead of changing the rules. */
enum class Charm(val label: String, val effect: String, val flavor: String, val earnedBy: String, val familiar: Boolean = false) {
    FEATHER("Starling Feather", "Your first word in each battle deals +100% damage.", "Light enough to start anything.", "Defeat the Gloomwisp for the first time."),
    LENS("Namer's Lens", "Nouns deal +2 damage.", "Everything looks more like itself through it.", "Defeat the Murk Moth for the first time."),
    DEWCUP("Dew Cup", "Dewdrops heal ${Charms.DEWCUP_BONUS} more.", "It never quite empties.", "Defeat the Brine Lurker for the first time."),
    THIMBLE("Iron Thimble", "Each enemy hit deals 1 less damage (never below 1).", "Small armor for small hands.", "Defeat the Rust Owl for the first time."),
    QUILL("Wayfarer's Quill", "Verbs deal +${Charms.QUILL_PCT}% damage.", "It writes faster than it should.", "Defeat the Cinder Jackal for the first time."),
    SKYCHART("Sky Chart", "Words of 6+ letters forge one extra lit tile.", "A map of where the light wants to go.", "Defeat the Lampless King for the first time."),
    PRISM("Painter's Prism", "Adjectives heal Wren ${Charms.PRISM_HEAL} HP.", "Color is a kind of medicine.", "Achievement: Wordsmith (Bronze)."),
    BOOTS("Long-Road Boots", "Words of 7+ letters deal +${Charms.BOOTS_PCT}% damage.", "Made for the long way round.", "Achievement: Long Haul (Bronze)."),
    LODESTONE("Lodestone", "Words that use a power-4 or power-5 letter deal +${Charms.LODESTONE_FLAT} damage.", "It pulls toward the rare and heavy.", "Achievement: Rare Air (Bronze)."),
    PEBBLE("Lucky Pebble", "Enemies drop an extra item about one time in three.", "Smooth from a thousand thumbs.", "Achievement: Collector."),
    TWIN_BELL("Twin Bell", "Words with a double letter (like LL or EE) deal +${Charms.TWIN_BELL_PCT}% damage.", "Two notes, one ring.", "Defeat the Marsh Mother for the first time."),
    GLOVES("Gardener's Gloves", "Thorned tiles don't hurt Wren.", "Thick enough for any briar.", "Defeat the Candlemonger for the first time."),
    MOON_SHELL("Moon Shell", "Wren starts each battle warded for ${Charms.MOON_SHELL_PCT}% of her max HP.", "It hums the sea's lullaby.", "Defeat the Millstone Giant for the first time."),
    TINDER_BOX("Tinder Box", "About one word in ${Charms.TINDER_CHANCE} sets the enemy alight: it's Scorched for ${Charms.TINDER_PCT}% of the word's damage.", "A spark for every occasion.", "Defeat the Cinder Matriarch for the first time."),
    HOURGLASS("Hourglass", "Hazards on Wren's board last one turn less (never less than one).", "Turn it over and the dark runs out sooner.", "Defeat the Barrowwight for the first time."),
    WICK(
        "Wick", "Familiar. Every ${Charms.FAMILIAR_TURNS} of Wren's turns, cleanses ${Charms.WICK_CLEANSE} hazard tiles (rooted ones first).",
        "A moth that tends the lamps no one else remembers.", "Catch Wick at the Lighthouse.", familiar = true,
    ),
}

object Charms {
    const val QUILL_PCT = 30
    const val BOOTS_PCT = 30
    const val LENS_FLAT = 2
    const val LODESTONE_FLAT = 3
    const val PRISM_HEAL = 3
    const val DEWCUP_BONUS = 8
    const val FEATHER_PCT = 100
    const val PEBBLE_CHANCE = 3 // one in N
    const val TWIN_BELL_PCT = 25
    const val MOON_SHELL_PCT = 10
    const val TINDER_PCT = 30
    const val TINDER_CHANCE = 4 // one in N
    /** A familiar acts once every this many of Wren's turns. */
    const val FAMILIAR_TURNS = 4
    const val WICK_CLEANSE = 2

    /** A word with the same letter twice in a row (BELL, MOON). */
    fun hasDoubleLetter(word: String): Boolean = word.zipWithNext().any { (a, b) -> a == b }

    /** The charm awarded the first time each chapter 1 enemy is defeated. */
    val firstClearReward: Map<String, Charm> = mapOf(
        "gloomwisp" to Charm.FEATHER,
        "murk_moth" to Charm.LENS,
        "brine_lurker" to Charm.DEWCUP,
        "rust_owl" to Charm.THIMBLE,
        "cinder_jackal" to Charm.QUILL,
        "lampless_king" to Charm.SKYCHART,
        "marsh_mother" to Charm.TWIN_BELL,
        "candlemonger" to Charm.GLOVES,
        "millstone_giant" to Charm.MOON_SHELL,
        "cinder_matriarch" to Charm.TINDER_BOX,
        "barrowwight" to Charm.HOURGLASS,
        "wick" to Charm.WICK,
    )
}

/** Charms Wren owns and the ones she is wearing. */
data class Loadout(val owned: Set<Charm> = emptySet(), val equipped: List<Charm> = emptyList()) {

    fun has(charm: Charm) = charm in equipped

    fun give(charm: Charm): Loadout = copy(owned = owned + charm)

    /** Equips (if there is a free slot) or unequips a charm. */
    fun toggle(charm: Charm): Loadout = when {
        charm in equipped -> copy(equipped = equipped - charm)
        charm in owned && equipped.size < SLOTS -> copy(equipped = equipped + charm)
        else -> this
    }

    fun encode(): String = owned.joinToString(",") { it.name } + "|" + equipped.joinToString(",") { it.name }

    companion object {
        const val SLOTS = 3

        fun decode(text: String?): Loadout {
            if (text.isNullOrBlank()) return Loadout()
            val (own, eq) = (text.split("|") + "").let { it[0] to it[1] }
            fun parse(s: String) = s.split(",").mapNotNull { n -> Charm.entries.firstOrNull { it.name == n } }
            val owned = parse(own).toSet()
            return Loadout(owned, parse(eq).filter { it in owned }.distinct().take(SLOTS))
        }
    }
}
