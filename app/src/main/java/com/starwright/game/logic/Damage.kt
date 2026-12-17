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
) {
    val boostPct: Int get() = boosts.sumOf { it.second }
    val flat: Int get() = flats.sumOf { it.second }

    val total: Int
        get() {
            if (power == 0 && flat == 0) return 0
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
            boosts = if (boostPct != 0) listOf("Boost" to boostPct) else emptyList(),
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
            if (focusPct > 0) add(FOCUS to focusPct)
            if (dazed) add(DAZED to -Enemies.DAZE_PCT)
            if (lowTide) add(LOW_TIDE to Enemies.LOW_TIDE_PCT)
            theme?.let { (t, pct) -> add(t.label to pct) }
            if (ember) add(Item.EMBER_VIAL.label to Items.EMBER_BOOST_PCT)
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
            if (Charm.THREAD in charms && tiles.isNotEmpty() && tiles.none { it.lit })
                add(Charm.THREAD.label to minOf(2, (context?.plainStreak ?: 0) + 1))
            if (Charm.CLASP in charms && tiles.count { it.shining != null } >= 2) add(Charm.CLASP.label to 3)
            if (Charm.WAGER in charms && wager) add(Charm.WAGER.label to 2)
            if (Charm.LENS in charms && info.noun) add(Charm.LENS.label to Charms.LENS_FLAT)
            if (Charm.NAMERS_LOUPE in charms && info.noun) add(Charm.NAMERS_LOUPE.label to Charms.LOUPE_FLAT)
            if ((Charm.LENS in charms || Charm.NAMERS_LOUPE in charms) && tiles.any { it.letter == 'S' && !it.drained }) add("Silver S" to tiles.count { it.letter == 'S' && !it.drained })
            if (Charm.LODESTONE in charms && tiles.any { Letters.power(it.letter) >= 4 }) add(Charm.LODESTONE.label to Charms.LODESTONE_FLAT)
            if (Charm.GLASS_NEEDLE in charms && wordLength == 4) add(Charm.GLASS_NEEDLE.label to Charms.GLASS_NEEDLE_FLAT)
            if (context != null) for (charm in charms.take(context.enhancedCharmSlots)) {
                val extra = when (charm) {
                    Charm.TELESCOPE -> if (forged.isNotEmpty()) 1 else 0
                    Charm.SKYCHART -> if (wordLength >= 6) 1 else 0
                    Charm.HEARTH_RING -> if (StarKind.FLARE in forged) 2 else 0
                    Charm.FROST_PIN -> if (StarKind.COMET in forged) 2 else 0
                    Charm.DEW_LOCKET -> if (StarKind.NEBULA in forged) 2 else 0
                    else -> if (boosts.any { it.first == charm.label } || any { it.first == charm.label } ||
                        (charm == Charm.LENS || charm == Charm.NAMERS_LOUPE) && any { it.first == "Silver S" }) 1 else 0
                }
                if (extra > 0) add("Enhanced ${charm.label}" to extra)
            }
        }
        return DamageParts(wordPower(tiles), lengthMultiplierPct(wordLength), boosts, flats, brace, halved, muffled)
    }

    /**
     * Celestial tiles forged by a word of this length, including the Sky Chart's extra. The element charms redirect a
     * word type's forging: each one that applies turns the next Star into its star, or adds its star when the word
     * forges no Star (7 letters).
     */
    fun starsForged(wordLength: Int, charms: List<Charm>, info: WordInfo = WordInfo(false)): List<StarKind> {
        val base = Stars.forgedBy(if (Charm.TELESCOPE in charms && wordLength >= 5) wordLength + 1 else wordLength)
        var stars = if (wordLength >= 6 && Charm.SKYCHART in charms) base + StarKind.STAR else base
        if (stars.isEmpty() || !info.valid) return stars
        val elements = listOfNotNull(
            StarKind.FLARE.takeIf { Charm.HEARTH_RING in charms && info.verb },
            StarKind.COMET.takeIf { Charm.FROST_PIN in charms && info.noun },
            StarKind.NEBULA.takeIf { Charm.DEW_LOCKET in charms && info.adjective },
        )
        for (element in elements) {
            val at = stars.indexOf(StarKind.STAR)
            stars = if (at >= 0) stars.toMutableList().also { it[at] = element } else stars + element
        }
        return stars
    }
}
