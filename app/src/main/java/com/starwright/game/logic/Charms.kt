package com.starwright.game.logic

/** Equipment. Wren can wear up to [Loadout.SLOTS] charms; each changes the rules a little. */
/** Equipment. [familiar] charms act on their own every few turns instead of changing the rules. */
enum class Charm(val label: String, val effect: String, val flavor: String, val earnedBy: String, val familiar: Boolean = false) {
    THREAD("Linen Thread", "Spend no celestial tiles for +1 damage, then +2 on consecutive plain words.", "A patient stitch.", "Defeat Old Snapjaw."),
    CLASP("Orbit Clasp", "Spend two or more shining tiles for +3 damage once.", "Two lights in one orbit.", "Defeat the Fair's Pickpocket."),
    TELESCOPE("Telescope", "Forge as if one letter longer from five letters. Sky Chart still needs six.", "Tomorrow looks closer.", "Defeat the Millrace Golem."),
    WAGER("Briar Coin", "Gain +2 damage once when spent thorns or lures cost HP.", "Both sides have teeth.", "Defeat the Barrow Brock."),
    FEATHER("Starling Feather", "Your first word in each battle deals +100% damage.", "Light enough to start anything.", "Defeat the Gloomwisp for the first time."),
    LENS("Namer's Lens", "Nouns deal +2 damage. Each S adds 1 damage.", "Everything looks more like itself through it.", "Defeat the Murk Moth for the first time."),
    DEWCUP("Dew Cup", "Dewdrops heal ${Charms.DEWCUP_BONUS} more.", "It never quite empties.", "Defeat the Brine Lurker for the first time."),
    THIMBLE("Iron Thimble", "Each enemy hit deals 1 less damage (never below 1). 50% chance to resist Daze.", "Small armor for small hands.", "Defeat the Rust Owl for the first time."),
    QUILL("Wayfarer's Quill", "Verbs deal +${Charms.QUILL_PCT}% damage.", "It writes faster than it should.", "Defeat the Cinder Jackal for the first time."),
    SKYCHART("Sky Chart", "Words of 6+ letters forge one extra Star tile.", "A map of where the light wants to go.", "Encounter the Lampless King for the first time."),
    PRISM("Painter's Prism", "Adjectives heal Wren ${Charms.PRISM_HEAL} HP.", "Color is a kind of medicine.", "Achievement: Wordsmith (Bronze)."),
    BOOTS("Long-Road Boots", "Words of 7+ letters deal +${Charms.BOOTS_PCT}% damage.", "Made for the long way round.", "Achievement: Long Haul (Bronze)."),
    LODESTONE("Lodestone", "Words that use a power-4 or power-5 letter deal +${Charms.LODESTONE_FLAT} damage.", "It pulls toward the rare and heavy.", "Achievement: Rare Air (Bronze)."),
    PEBBLE("Lucky Pebble", "Enemies drop an extra item about one time in three.", "Smooth from a thousand thumbs.", "Achievement: Collector."),
    TWIN_BELL("Twin Bell", "Words with a double letter (like LL or EE) deal +${Charms.TWIN_BELL_PCT}% damage.", "Two notes, one ring.", "Encounter the Marsh Mother for the first time."),
    GLOVES("Gardener's Gloves", "Always resists thorn damage and stops blight spreading.", "Thick enough for any briar.", "Encounter the Candlemonger for the first time."),
    MOON_SHELL("Moon Shell", "Wren starts each battle warded for ${Charms.MOON_SHELL_PCT}% of her max HP.", "It hums the sea's lullaby.", "Encounter the Millstone Giant for the first time."),
    TINDER_BOX("Tinder Box", "About one word in ${Charms.TINDER_CHANCE} sets the enemy alight: it's Scorched for ${Charms.TINDER_PCT}% of the word's damage.", "A spark for every occasion.", "Encounter the Cinder Matriarch for the first time."),
    HOURGLASS("Hourglass", "Timed hazards on Wren's board last one turn less (never less than one). Luring tiles keep their clock and cost half.", "Turn it over and the dark runs out sooner.", "Encounter the Barrowwight for the first time."),
    WICK(
        "Wick", "Familiar. Every ${Charms.FAMILIAR_TURNS} of Wren's turns, cleanses ${Charms.WICK_CLEANSE} hazard tiles (rooted ones first).",
        "A moth that tends the lamps no one else remembers.", "Catch Wick at the Lighthouse.", familiar = true,
    ),
    ECHO_SHELL("Echo Shell", "A word that starts with the last letter of your previous word deals +${Charms.ECHO_SHELL_PCT}% damage.", "Say something into it and it answers.", "Encounter Moonhorn for the first time."),
    GLASS_NEEDLE("Glass Needle", "Words of exactly 4 letters deal +${Charms.GLASS_NEEDLE_FLAT} damage.", "Small, sharp and exactly the right length.", "Encounter the Gorge Choir for the first time."),
    STARLING_WING(
        "Starling Wing", "Upgrades the Starling Feather: your first word each battle deals +${Charms.FEATHER_PCT}% damage, and your second +${Charms.WING_SECOND_PCT}%.",
        "The feather grew into a wing.", "Encounter the Dusk Warden for the first time.",
    ),
    HEARTH_RING(
        "Hearth Ring", "Verbs of 6+ letters forge a Flare tile instead of a Star one (a 7-letter verb forges one as well as its Halo).",
        "Warm enough to set a word alight.", "Encounter the Antlered Hush for the first time.",
    ),
    SILVER_THIMBLE(
        "Silver Thimble", "Upgrades the Iron Thimble: each enemy hit deals ${Charms.SILVER_THIMBLE_GUARD} less damage (never below 1). Always resists Daze.",
        "Polished by a thousand near misses.", "Encounter the Mycelial Crown for the first time.",
    ),
    FROST_PIN(
        "Frost Pin", "Nouns of 6+ letters forge a Comet tile instead of a Star one (a 7-letter noun forges one as well as its Halo).",
        "Cold to the touch, and it keeps things still.", "Encounter the Rime Widow for the first time.",
    ),
    DEW_LOCKET(
        "Dew Locket", "Adjectives of 6+ letters forge a Nebula tile instead of a Star one (a 7-letter adjective forges one as well as its Halo).",
        "It holds one drop that never dries.", "Encounter the Bell Below for the first time.",
    ),
    PILGRIM_QUILL(
        "Pilgrim's Quill", "Upgrades the Wayfarer's Quill: verbs deal +${Charms.PILGRIM_QUILL_PCT}% damage.",
        "It has written its way across half the sky.", "Encounter the Briar Duke for the first time.",
    ),
    COMPASS(
        "Navigator's Compass", "Each Moon tile washes away ${Charms.COMPASS_SKIPS} of the enemy's moves, and the enemy's intent shows the move after next.",
        "It always points where the night is going.", "Encounter the Moth Abbess for the first time.",
    ),
    PIP(
        "Pip", "Familiar. Every ${Charms.FAMILIAR_TURNS} of Wren's turns, hushes the enemy: it skips its next move (a Steadfast enemy's next hit deals half).",
        "A clockwork owlet with a very loud tick.", "Win Pip back from the Rook Parliament.", familiar = true,
    ),
    NAMERS_LOUPE(
        "Namer's Loupe", "Upgrades the Namer's Lens: nouns deal +${Charms.LOUPE_FLAT} damage. Each S adds 1 damage.",
        "Close enough to read a star's own name.", "Encounter the Foreman of Rust for the first time.",
    ),
    WEDDING_BELLS(
        "Wedding Bells", "Upgrades the Twin Bell: words with a double letter (like LL or EE) deal +${Charms.WEDDING_BELLS_PCT}% damage.",
        "Two bells that learned to ring as one.", "Encounter the Lake That Drinks Stars for the first time.",
    ),
    LAST_LIGHT(
        "Last Light", "Once per battle, a hit that would knock Wren out leaves her at 1 HP instead.",
        "The last ember of midnight, kept for when it's needed.", "Encounter the Night Mother for the first time.",
    );

    val enhancement: String get() = when (this) {
        WICK, PIP -> ""
        DEWCUP -> "+4 more healing."
        PRISM -> "+2 more healing."
        MOON_SHELL -> "+5% starting ward."
        THIMBLE, SILVER_THIMBLE -> "Reduce hits by 1 more."
        GLOVES, HOURGLASS, PEBBLE -> "Start with 3 ward."
        LAST_LIGHT -> "Survive with 5 HP."
        TINDER_BOX -> "Burn for 40%."
        COMPASS -> "Wash away one more move."
        SKYCHART -> "+1 damage on words of 6+ letters."
        TELESCOPE -> "+1 damage on forging words."
        HEARTH_RING, FROST_PIN, DEW_LOCKET -> "+2 damage when forging its element."
        else -> "+1 damage when triggered."
    }
    val description get() = if (familiar) effect else "$effect Enhanced · $enhancement"
}

object Charms {
    val eliteRewards = mapOf(
        "old_snapjaw" to Charm.THREAD, "fair_pickpocket" to Charm.CLASP,
        "millrace_golem" to Charm.TELESCOPE, "barrow_brock" to Charm.WAGER,
    )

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
    const val ECHO_SHELL_PCT = 30
    const val GLASS_NEEDLE_FLAT = 5
    const val WING_SECOND_PCT = 50
    const val SILVER_THIMBLE_GUARD = 2
    const val PILGRIM_QUILL_PCT = 50
    const val LOUPE_FLAT = 6
    const val WEDDING_BELLS_PCT = 50
    const val COMPASS_SKIPS = 2

    /** Upgrades replace their base charm in the same slot (base → upgrade). */
    val upgrades: Map<Charm, Charm> = mapOf(
        Charm.FEATHER to Charm.STARLING_WING,
        Charm.THIMBLE to Charm.SILVER_THIMBLE,
        Charm.QUILL to Charm.PILGRIM_QUILL,
        Charm.LENS to Charm.NAMERS_LOUPE,
        Charm.TWIN_BELL to Charm.WEDDING_BELLS,
    )

    /** How much each enemy hit is reduced by the thimble Wren wears, if any. */
    fun thimble(charms: List<Charm>): Int = when {
        Charm.SILVER_THIMBLE in charms -> SILVER_THIMBLE_GUARD
        Charm.THIMBLE in charms -> 1
        else -> 0
    }

    /** The charm an upgrade replaces, if it is one. */
    fun baseOf(upgrade: Charm): Charm? = upgrades.entries.firstOrNull { it.value == upgrade }?.key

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
        "moonhorn" to Charm.ECHO_SHELL,
        "gorge_choir" to Charm.GLASS_NEEDLE,
        "dusk_warden" to Charm.STARLING_WING,
        "antlered_hush" to Charm.HEARTH_RING,
        "mycelial_crown" to Charm.SILVER_THIMBLE,
        "rime_widow" to Charm.FROST_PIN,
        "bell_below" to Charm.DEW_LOCKET,
        "briar_duke" to Charm.PILGRIM_QUILL,
        "moth_abbess" to Charm.COMPASS,
        "rook_parliament" to Charm.PIP,
        "foreman_of_rust" to Charm.NAMERS_LOUPE,
        "starless_lake" to Charm.WEDDING_BELLS,
        "night_mother" to Charm.LAST_LIGHT,
    )
}

/** Charms Wren owns and the ones she is wearing. */
data class Loadout(val owned: Set<Charm> = emptySet(), val equipped: List<Charm> = emptyList()) {

    fun has(charm: Charm) = charm in equipped

    /** Adds a charm. An upgrade replaces its base (in the same slot, if it was worn). */
    fun give(charm: Charm): Loadout {
        val base = Charms.baseOf(charm)
        if (base == null || base !in owned) return copy(owned = owned + charm)
        return copy(owned = owned - base + charm, equipped = equipped.map { if (it == base) charm else it })
    }

    /** Equips (if there is a free slot) or unequips a charm. */
    fun toggle(charm: Charm): Loadout = when {
        charm in equipped -> copy(equipped = equipped - charm)
        charm in owned && equipped.size < SLOTS -> copy(equipped = equipped + charm)
        else -> this
    }

    /** Puts [incoming] (owned, not worn) on the cord in [outgoing]'s slot. */
    fun swap(outgoing: Charm, incoming: Charm): Loadout {
        if (outgoing !in equipped || incoming !in owned || incoming in equipped) return this
        return copy(equipped = equipped.map { if (it == outgoing) incoming else it })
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
