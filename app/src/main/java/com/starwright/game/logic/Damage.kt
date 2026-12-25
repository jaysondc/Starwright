package com.starwright.game.logic

/** How a word's damage adds up, so the game can explain it. */
data class DamageParts(
    val power: Int,
    val lengthPct: Int,
    /** Percentage boosts with their source, e.g. "Ember Vial" to 50. */
    val boosts: List<Pair<String, Int>> = emptyList(),
    /** Flat additions with their source, e.g. "Namer's Lens" to 2. */
    val flats: List<Pair<String, Int>> = emptyList(),
    val brace: Int = 0,
    /** The enemy's Thick Hide halves this word (it's too short). */
    val halved: Boolean = false,
    /** The enemy is deaf to this word's only type: it deals half. */
    val muffled: Boolean = false,
    val blocked: Boolean = false,
) {
    val boostPct: Int get() = boosts.sumOf { it.second }
    val flat: Int get() = flats.sumOf { it.second }

    val total: Int
        get() {
            if (blocked || (power == 0 && flat == 0)) return 0
            val scaled = power.toLong() * lengthPct * (100 + boostPct)
            val full = maxOf(0, ((scaled + 9_999) / 10_000).toInt()) + flat
            val hidden = if (halved) (full + 1) / 2 else full
            val raw = if (muffled) (hidden + 1) / 2 else hidden
            return if (brace > 0) maxOf(1, raw - brace) else raw
        }
}

/** Word damage. All arithmetic is in integers (hundredths) so results never drift from rounding. */
object Damage {

    /** The label of the level bonus in a damage breakdown. */
    const val FOCUS = "Focus"
    const val DAZED = "Dazed"
    const val LOW_TIDE = "Low tide"

    /** Length multiplier × 100. */
    fun lengthMultiplierPct(length: Int): Int = when {
        length <= 3 -> 100
        length == 4 -> 125
        length == 5 -> 150
        length == 6 -> 185
        length == 7 -> 225
        length == 8 -> 270
        else -> 270 + 50 * (length - 8)
    }

    fun wordPower(tiles: List<Tile>): Int = tiles.sumOf { it.power }

    /** Plain damage with an optional percentage boost and brace (no charms). */
    fun damage(tiles: List<Tile>, wordLength: Int, boostPct: Int = 0, brace: Int = 0): Int =
        DamageParts(
            power = wordPower(tiles),
            lengthPct = lengthMultiplierPct(wordLength),
            boosts = celestialBoosts(tiles) + if (boostPct != 0) listOf("Boost" to boostPct) else emptyList(),
            brace = brace,
        ).total

    /** Full damage breakdown for a word, including items and charms. */
    fun parts(
        tiles: List<Tile>,
        wordLength: Int,
        info: WordInfo,
        charms: List<Charm>,
        ember: Boolean,
        firstWord: Boolean,
        brace: Int,
        focusPct: Int = 0,
        theme: Pair<WordTheme, Int>? = null,
        dazed: Boolean = false,
        halved: Boolean = false,
        secondWord: Boolean = false,
        previousWord: String = "",
        muffled: Boolean = false,
        lowTide: Boolean = false,
        context: BattleState? = null,
        forged: List<StarKind> = emptyList(),
        wager: Boolean = false,
    ): DamageParts {
        val spelled = tiles.joinToString("") { Letters.spelling(it.letter) }
        val boosts = buildList {
            if (context?.enemy?.id == "unwritten") {
                val repeats = context.archive.count { it == spelled }.coerceAtMost(3)
                if (repeats > 0) add("Repeated word" to -25 * repeats)
            }
            addAll(celestialBoosts(tiles, 10 * charms.tier(Charm.PRISM_CHAIN, context?.enhancedCharmSlots ?: 0)))
            if (context?.ledgerReady == true) add((if (Charm.WAYFARER_LEDGER in charms) Charm.WAYFARER_LEDGER else Charm.PAINTER_LEDGER).label to if (context.tier(Charm.PAINTER_LEDGER) == 3) 30 else 25)
            if (context?.mentorReady == true) add(Charm.LARK_MENTOR.label to 25)
            if (Charm.TWIN_KEY in charms && Charms.hasDoubleLetter(spelled)) add(Charm.TWIN_KEY.label to if (context?.isEnhanced(Charm.TWIN_KEY) == true) 50 else 25)
            if (Charm.TWIN_CROWN in charms && Charms.hasDoubleLetter(spelled)) add(Charm.TWIN_CROWN.label to if (context?.isEnhanced(Charm.TWIN_CROWN) == true) 65 else 50)
            if (spelled.lowercase() in Charms.languageWords) {
                if (Charm.LEXICON_SEAL in charms) add(Charm.LEXICON_SEAL.label to if (context?.isEnhanced(Charm.LEXICON_SEAL) == true) 50 else 30)
                if (Charm.LEXICON_CASE in charms) add(Charm.LEXICON_CASE.label to if (context?.isEnhanced(Charm.LEXICON_CASE) == true) 75 else 50)
            }
            if (focusPct > 0) add(FOCUS to focusPct)
            if (dazed) add(DAZED to -Enemies.DAZE_PCT)
            if (lowTide) add(LOW_TIDE to Enemies.LOW_TIDE_PCT)
            theme?.let { (t, pct) -> add(t.label to pct) }
            if (ember) add(Item.EMBER_VIAL.label to if (context?.guardianGear == true) Items.EMBER_BOOST_PCT else Items.LEGACY_EMBER_PCT)
            if (Charm.FEATHER in charms && firstWord) add(Charm.FEATHER.label to Charms.FEATHER_PCT)
            if (Charm.STARLING_WING in charms && firstWord) add(Charm.STARLING_WING.label to Charms.FEATHER_PCT)
            if (Charm.STARLING_WING in charms && secondWord) add(Charm.STARLING_WING.label to Charms.WING_SECOND_PCT)
            if (Charm.ECHO_SHELL in charms && previousWord.isNotEmpty() && spelled.firstOrNull() == previousWord.last()) add(Charm.ECHO_SHELL.label to Charms.ECHO_SHELL_PCT)
            if (Charm.QUILL in charms && info.verb) add(Charm.QUILL.label to Charms.QUILL_PCT)
            if (Charm.PILGRIM_QUILL in charms && info.verb) add(Charm.PILGRIM_QUILL.label to Charms.PILGRIM_QUILL_PCT)
            if (Charm.BOOTS in charms && wordLength >= 7) add(Charm.BOOTS.label to Charms.BOOTS_PCT)
            if (Charm.TWIN_BELL in charms && Charms.hasDoubleLetter(spelled)) add(Charm.TWIN_BELL.label to Charms.TWIN_BELL_PCT)
            if (Charm.WEDDING_BELLS in charms && Charms.hasDoubleLetter(spelled)) add(Charm.WEDDING_BELLS.label to Charms.WEDDING_BELLS_PCT)
        }
        val flats = buildList<Pair<String, Int>> {
            if (context?.enemy?.id == "astronomer_engine" && context.namedLetter in spelled) add("Named letter" to 10)
            if (context?.enemy?.id == "falling_star" && context.wordsCast >= 3) add("Exposed core" to 10)
            if (context?.enemy?.id == "bellkeeper" && context.pattern[context.moveIndex % context.pattern.size] == EnemyMove.Rest)
                add("Bell recovery" to 8)
            if (Charm.BRASS_SPURS in charms) add(Charm.BRASS_SPURS.label to if (context?.isEnhanced(Charm.BRASS_SPURS) == true) 3 else 1)
            if (Charm.CLOCK_ENGINE in charms) add(Charm.CLOCK_ENGINE.label to if (context?.isEnhanced(Charm.CLOCK_ENGINE) == true) 4 else 3)
            if (context?.activeFox == FoxForm.SPARK) add(Charm.MOSS_FOX.label to 2)
            if (Charm.THREAD in charms && tiles.isNotEmpty() && tiles.none { it.lit })
                add(Charm.THREAD.label to minOf(2, (context?.plainStreak ?: 0) + 1))
            if (Charm.CLASP in charms && tiles.count { it.shining != null } >= 2) add(Charm.CLASP.label to 3)
            if (Charm.WAGER in charms && wager) add(Charm.WAGER.label to 2)
            if (Charm.LENS in charms && info.noun) add(Charm.LENS.label to Charms.LENS_FLAT)
            if (Charm.NAMERS_LOUPE in charms && info.noun) add(Charm.NAMERS_LOUPE.label to Charms.LOUPE_FLAT)
            if ((Charm.LENS in charms || Charm.NAMERS_LOUPE in charms) && tiles.any { it.letter == 'S' && !it.drained }) add("Silver S" to tiles.count { it.letter == 'S' && !it.drained })
            if (Charm.LODESTONE in charms && tiles.any { it.letter != '?' && Letters.power(it.letter) >= 4 }) add(Charm.LODESTONE.label to Charms.LODESTONE_FLAT)
            if (Charm.GLASS_NEEDLE in charms && wordLength == 4) add(Charm.GLASS_NEEDLE.label to Charms.GLASS_NEEDLE_FLAT)
            if (Charm.HEARTH_RING in charms && tiles.any { it.shining == StarKind.FLARE }) add(Charm.HEARTH_RING.label to 2)
            if (Charm.FROST_PIN in charms && tiles.any { it.shining == StarKind.COMET }) add(Charm.FROST_PIN.label to 2)
            if (Charm.DEW_LOCKET in charms && tiles.any { it.shining == StarKind.NEBULA }) add(Charm.DEW_LOCKET.label to 2)
            if (Charm.SKYCHART in charms && tiles.count { it.shining != null } >= 2) add(Charm.SKYCHART.label to 2)
            if (Charm.TELESCOPE in charms && forged.isNotEmpty()) add(Charm.TELESCOPE.label to 1)
            if (context != null) for (charm in charms.take(context.enhancedCharmSlots)) {
                if (charm in Charms.campaignGear) continue
                val extra = when (charm) {
                    Charm.TELESCOPE -> if (forged.isNotEmpty()) 1 else 0
                    Charm.SKYCHART -> if (tiles.count { it.shining != null } >= 2) 1 else 0
                    Charm.HEARTH_RING -> if (tiles.any { it.shining == StarKind.FLARE }) 2 else 0
                    Charm.FROST_PIN -> if (tiles.any { it.shining == StarKind.COMET }) 2 else 0
                    Charm.DEW_LOCKET -> if (tiles.any { it.shining == StarKind.NEBULA }) 2 else 0
                    else -> if (boosts.any { it.first == charm.label } || any { it.first == charm.label } ||
                        (charm == Charm.LENS || charm == Charm.NAMERS_LOUPE) && any { it.first == "Silver S" }) 1 else 0
                }
                if (extra > 0) add("Enhanced ${charm.label}" to extra)
            }
        }
        return DamageParts(wordPower(tiles), lengthMultiplierPct(wordLength), boosts, flats, brace, halved, muffled,
            blocked = (context?.wordShieldTurns ?: 0) > 0 && spelled.length < 5 ||
                context?.traits?.auroraOnly == true && tiles.none { it.shining == StarKind.AURORA })
    }

    private fun celestialBoosts(tiles: List<Tile>, extraPct: Int = 0): List<Pair<String, Int>> =
        tiles.mapNotNull { tile -> tile.shining?.takeIf { it.damagePct > 0 }?.let { it.label to (it.damagePct + extraPct) } }
}
