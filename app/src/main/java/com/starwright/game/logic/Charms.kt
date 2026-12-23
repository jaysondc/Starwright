package com.starwright.game.logic

/** Equipment. Wren can wear up to [Loadout.SLOTS] charms; each changes the rules a little. */
/** Equipment. [familiar] charms act on their own every few turns instead of changing the rules. */
enum class Charm(val label: String, val effect: String, val flavor: String, val earnedBy: String, val familiar: Boolean = false) {
    TRAIL_RATION("Trail Ration", "Start each expedition with one temporary Dewdrop.", "", "Available from the start."),
    BRASS_SPURS("Brass Spurs", "Every word attack gains 1 damage.", "", "Defeat the Chapter 1 guardian."),
    PAINTER_LEDGER("Painter’s Ledger", "An adjective powers up the next word by 25%.", "", "Defeat the Chapter 2 guardian."),
    TANSY("Tansy", "Every four turns, gain 4 Ward in Act I, 8 in Act II or 12 in Act III, plus a Dewdrop if there’s room.", "", "Defeat the Chapter 3 guardian.", familiar = true),
    VESPER_CHIME("Vesper Chime", "Timed hero ailments last one fewer turn.", "", "Defeat the Chapter 4 guardian."),
    STEADY_BROOCH("Steady Brooch", "Wren always resists Daze.", "", "Defeat the Chapter 5 guardian."),
    PRISM_CHAIN("Prism Chain", "Celestial tiles add 10 more percentage points of damage and prolong poison and burn.", "", "Defeat the Chapter 6 guardian."),
    MOTH_GUIDE("Lantern Moth", "Every four turns, clears Wren’s ailments and the board’s unsealed hazards when needed.", "", "Defeat the Chapter 7 guardian.", familiar = true),
    CLOUD_CAP("Cloud Cap", "Start with a Star. New letters grants a random celestial tile reward.", "", "Defeat the Chapter 8 guardian."),
    CLEAR_MIRROR("Clear Mirror", "Upgrades Vesper Chime. Timed ailments and tile hazards last one fewer turn. Lure keeps its countdown.", "", "Defeat the Chapter 9 guardian."),
    BOTTLE_RACK("Bottle Rack", "Raises the chance an enemy drops a supply by 25 percentage points.", "", "Defeat the Chapter 10 guardian."),
    BRIAR_FANG("Briar Fang", "Word attacks have a 25% chance to make the enemy bleed for 2–4 damage per turn for two turns.", "", "Defeat the Chapter 11 guardian."),
    STONE_SCRIPT("Stone Script", "Wren’s tiles resist Hollow and its forging penalty.", "", "Defeat the Chapter 12 guardian."),
    LARK_MENTOR("Lark Mentor", "Every four turns, hushes the enemy and strengthens Wren’s next word by 25%.", "", "Defeat the Chapter 13 guardian.", familiar = true),
    WAYFARER_LEDGER("Wayfarer’s Ledger", "Upgrades Painter’s Ledger. A verb powers up the next word by 25%.", "", "Defeat the Chapter 14 guardian."),
    SPRING_SCROLL("Spring Scroll", "Healing is 25% stronger.", "", "Defeat the Chapter 15 guardian."),
    PRISM_STAFF("Prism Staff", "Upgrades Prism Chain. Celestial damage bonuses gain 20 percentage points and their poison and burn last longer.", "", "Defeat the Chapter 16 guardian."),
    // Shown as Pip, the rooks' gavel. The id stays MOSS_FOX because saves store it; [PIP] is the retired charm.
    MOSS_FOX("Pip", "Winds up differently each battle, granting healing, retaliation, ailment resistance, attack power, or defense.", "", "Defeat the Chapter 17 guardian.", familiar = true),
    WELL_ATLAS("Well Atlas", "Upgrades Spring Scroll. Healing is 50% stronger.", "", "Defeat the Chapter 18 guardian."),
    TWIN_KEY("Twin Key", "Words with adjacent double letters deal 25% more damage.", "", "Defeat the Chapter 19 guardian."),
    ANCHOR_SCRIPT("Anchor Script", "Upgrades Stone Script. Wren’s tiles resist Hollow and Root. Freeze and Rime still apply.", "", "Defeat the Chapter 20 guardian."),
    CLOCK_ENGINE("Clock Engine", "Upgrades Brass Spurs. Every word attack gains 3 damage.", "", "Defeat the Chapter 21 guardian."),
    THORN_RELIC("Thorn Relic", "Upgrades Briar Fang. Word attacks have a 50% chance to make the enemy bleed for 4–7 damage per turn for two turns.", "", "Defeat the Chapter 22 guardian."),
    LANTERN_KEEPER("Lantern Keeper", "Every four turns, clears Wren’s ailments and protects her from damage for one enemy turn.", "", "Defeat the Chapter 23 guardian.", familiar = true),
    SKY_HELM("Sky Helm", "Upgrades Cloud Cap. Start with a Nebula. New letters grants better random celestial rewards.", "", "Defeat the Chapter 24 guardian."),
    LEXICON_SEAL("Lexicon Seal", "Words about language deal 30% more damage.", "", "Defeat the Chapter 25 guardian."),
    LEXICON_CASE("Lexicon Case", "Upgrades Lexicon Seal. Words about language deal 50% more damage.", "", "Defeat the Chapter 26 guardian."),
    GLASS_CROW("Glass Crow", "Every four turns, upgrades the two highest eligible tiles by a celestial tier.", "", "Defeat the Chapter 27 guardian.", familiar = true),
    TWIN_CROWN("Twin Crown", "Upgrades Twin Key. Words with adjacent double letters deal 50% more damage.", "", "Defeat the Chapter 28 guardian."),
    SUPPLY_CASE("Supply Case", "Upgrades Bottle Rack. Raises supply drop chance by 50 percentage points.", "", "Defeat the Chapter 29 guardian."),
    TRAIL_TROPHY("Trail Trophy", "Upgrades Trail Ration. Start with two temporary Dewdrops.", "", "Defeat the Chapter 30 guardian."),

    THREAD("Linen Thread", "Spend no celestial tiles for +1 damage, then +2 on consecutive plain words.", "A patient stitch.", "Defeat Old Snapjaw."),
    CLASP("Orbit Clasp", "Spend two or more shining tiles for +3 damage once.", "Two lights in one orbit.", "Defeat the Fair's Pickpocket."),
    TELESCOPE("Telescope", "Words that forge a celestial tile deal +1 damage.", "Tomorrow looks closer.", "Defeat the Millrace Golem."),
    WAGER("Briar Coin", "Gain +2 damage once when spent thorns or lures cost HP.", "Both sides have teeth.", "Defeat the Barrow Brock."),
    FEATHER("Starling Feather", "Your first word in each battle deals +100% damage.", "Light enough to start anything.", "Defeat the Gloomwisp for the first time."),
    LENS("Namer's Lens", "Nouns deal +2 damage. Each S adds 1 damage.", "Everything looks more like itself through it.", "Defeat the Murk Moth for the first time."),
    DEWCUP("Dew Cup", "Dewdrops heal ${Charms.DEWCUP_BONUS} more.", "It never quite empties.", "Defeat the Brine Lurker for the first time."),
    THIMBLE("Iron Thimble", "Each enemy hit deals 1 less damage (never below 1). 50% chance to resist Daze.", "Small armor for small hands.", "Defeat the Rust Owl for the first time."),
    QUILL("Wayfarer's Quill", "Verbs deal +${Charms.QUILL_PCT}% damage.", "It writes faster than it should.", "Defeat the Cinder Jackal for the first time."),
    SKYCHART("Sky Chart", "Spend two or more shining celestial tiles in one word for +2 damage.", "A map of where the light wants to go.", "Encounter the Lampless King for the first time."),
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
        "Hearth Ring", "Spend a shining Flare for +2 damage once per word.",
        "Warm enough to set a word alight.", "Encounter the Antlered Hush for the first time.",
    ),
    SILVER_THIMBLE(
        "Silver Thimble", "Upgrades the Iron Thimble: each enemy hit deals ${Charms.SILVER_THIMBLE_GUARD} less damage (never below 1). Always resists Daze.",
        "Polished by a thousand near misses.", "Encounter the Mycelial Crown for the first time.",
    ),
    FROST_PIN(
        "Frost Pin", "Spend a shining Comet for +2 damage once per word.",
        "Cold to the touch, and it keeps things still.", "Encounter the Rime Widow for the first time.",
    ),
    DEW_LOCKET(
        "Dew Locket", "Spend a shining Nebula for +2 damage once per word.",
        "It holds one drop that never dries.", "Encounter the Bell Below for the first time.",
    ),
    PILGRIM_QUILL(
        "Pilgrim's Quill", "Upgrades the Wayfarer's Quill: verbs deal +${Charms.PILGRIM_QUILL_PCT}% damage.",
        "It has written its way across half the sky.", "Encounter the Briar Duke for the first time.",
    ),
    COMPASS(
        "Navigator's Compass", "Moon protection lasts one extra turn. Enemy intent also shows the move after next.",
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

    val baseLevel get() = if (this in Charms.upgrades.values) 2 else 1
    val upgradedEffect: String get() = when (this) {
        CLOCK_ENGINE -> "Every word attack gains 4 damage."
        WAYFARER_LEDGER -> "Verbs and adjectives power up the next word by 30%."
        CLEAR_MIRROR -> "$effect Start each battle with 4 extra Ward."
        STEADY_BROOCH -> "$effect Reduce the first incoming hit by 4 each battle."
        PRISM_STAFF -> "Celestial damage gains 30 percentage points. Keep longer poison and burn."
        SKY_HELM -> "$effect Gain 5 Ward at departure and on New letters."
        SUPPLY_CASE -> "$effect Also roll a 20% chance for an extra supply."
        THORN_RELIC -> "65% chance of heavy Bleed for two turns."
        ANCHOR_SCRIPT -> "Resist Hollow, Root and the first Freeze each battle."
        WELL_ATLAS -> "Healing is 75% stronger."
        TWIN_CROWN -> "Adjacent doubles deal 65% more damage."
        LEXICON_CASE -> "Language words deal 75% more damage."
        TRAIL_TROPHY -> "Start with two temporary Dewdrops and a temporary Ember Vial."
        else -> Charms.upgrades[this]?.effect?.removePrefix("Upgrades $label. ") ?: effect
    }

    val enhancement: String get() = when (this) {
        WICK, PIP -> ""
        DEWCUP -> "+4 more healing."
        PRISM -> "+2 more healing."
        MOON_SHELL -> "+5% starting ward."
        THIMBLE, SILVER_THIMBLE -> "Reduce hits by 1 more."
        GLOVES, HOURGLASS, PEBBLE -> "Start with 3 ward."
        LAST_LIGHT -> "Survive with 5 HP."
        TINDER_BOX -> "Burn for 40%."
        COMPASS -> "Moon protection lasts a fourth turn."
        SKYCHART -> "+1 more damage when triggered."
        TELESCOPE -> "+1 damage on forging words."
        HEARTH_RING, FROST_PIN, DEW_LOCKET -> "An extra +2 damage when spending its shining element."
        else -> "+1 damage when triggered."
    }
    val description get() = if (familiar) effect else if (this in Charms.campaignGear) "Lv. $baseLevel · $effect\n◆ Lv. ${baseLevel + 1} · $upgradedEffect" else "$effect Enhanced · $enhancement"
}

enum class FoxForm { EMBER, BLOOM, MIST, SPARK, STONE }

object Charms {
    fun bleedDamage(maxHp: Int, heavy: Boolean): Int =
        if (heavy) (maxHp / 40).coerceIn(4, 7) else (maxHp / 60).coerceIn(2, 4)

    fun tansyWard(enemy: EnemyDef): Int = 4 * (Campaign.chapterOf(enemy)?.act?.number ?: 1)

    val languageWords = setOf(
        "accent", "adjective", "adverb", "alphabet", "article", "clause", "comma", "consonant", "dialect",
        "dictionary", "grammar", "idiom", "letter", "lexicon", "noun", "phrase", "plural", "prefix",
        "pronoun", "prose", "punctuation", "rhyme", "sentence", "singular", "spelling", "suffix",
        "syllable", "synonym", "tense", "verb", "vocabulary", "vowel", "word",
    )
    val campaignGear: Set<Charm> = Charm.entries.take(31).toSet()
    val chapterGear: List<Charm> = campaignGear.filter { it != Charm.TRAIL_RATION }
    val eliteRewards = mapOf(
        "old_snapjaw" to Charm.THREAD, "fair_pickpocket" to Charm.CLASP,
        "millrace_golem" to Charm.TELESCOPE, "barrow_brock" to Charm.WAGER,
    )


    fun ailmentReduction(charms: List<Charm>): Int =
        if (Charm.VESPER_CHIME in charms || Charm.CLEAR_MIRROR in charms) 1 else 0

    val noEliteGear: Map<String, Charm> = emptyMap()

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

    /** Upgrades replace their base charm in the same slot (base → upgrade). */
    val upgrades: Map<Charm, Charm> = mapOf(
        Charm.BRASS_SPURS to Charm.CLOCK_ENGINE,
        Charm.PAINTER_LEDGER to Charm.WAYFARER_LEDGER,
        Charm.VESPER_CHIME to Charm.CLEAR_MIRROR,
        Charm.PRISM_CHAIN to Charm.PRISM_STAFF,
        Charm.CLOUD_CAP to Charm.SKY_HELM,
        Charm.BOTTLE_RACK to Charm.SUPPLY_CASE,
        Charm.BRIAR_FANG to Charm.THORN_RELIC,
        Charm.STONE_SCRIPT to Charm.ANCHOR_SCRIPT,
        Charm.SPRING_SCROLL to Charm.WELL_ATLAS,
        Charm.TWIN_KEY to Charm.TWIN_CROWN,
        Charm.LEXICON_SEAL to Charm.LEXICON_CASE,
        Charm.TRAIL_RATION to Charm.TRAIL_TROPHY,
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

    /** Only the guardian at the end of each chapter awards equipment. */
    val guardianReward: Map<String, Charm> by lazy {
        Campaign.chapters.mapNotNull { chapter ->
            chapterGear.getOrNull(chapter.number - 1)?.let {
                Campaign.required(chapter).last().id to it
            }
        }.toMap()
    }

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
