package com.starwright.game.logic

/** One step in an enemy's repeating move pattern. */
sealed interface EnemyMove {
    data class Strike(val min: Int, val max: Int) : EnemyMove
    data class Flurry(val hits: Int, val min: Int, val max: Int) : EnemyMove
    data class Hollow(val tiles: Int, val damage: Int) : EnemyMove
    data class Root(val tiles: Int, val turns: Int, val damage: Int) : EnemyMove
    data class Drift(val tiles: Int, val damage: Int) : EnemyMove
    /** Shadows [tiles] tiles: at the end of Wren's turn, celestial tiles touching an unused one go out. */
    data class Shadow(val tiles: Int, val damage: Int) : EnemyMove
    /** Puts a lure on one tile: using it costs HP, twice as much each turn, and it bursts if it's never used. */
    data class Lure(val damage: Int) : EnemyMove
    /** Rimes [tiles] tiles: a used one shatters and hollows the tiles around it. */
    data class Rime(val tiles: Int, val damage: Int) : EnemyMove
    data class Smoulder(val tiles: Int, val damage: Int = 0) : EnemyMove
    /** Locks non-celestial tiles until they thaw. */
    data class Freeze(val tiles: Int, val damage: Int) : EnemyMove
    data class Thorn(val tiles: Int, val damage: Int) : EnemyMove
    data class Brace(val amount: Int) : EnemyMove
    data class Siphon(val amount: Int) : EnemyMove
    /** Does nothing now; its next attack deals double. */
    data object WindUp : EnemyMove
    /** Scorches Wren: [amount] at the start of her turn, halving each turn. */
    data class Scorch(val amount: Int, val damage: Int = 0) : EnemyMove
    /** Hits, and Wren's next word deals 40% less. */
    data class Daze(val damage: Int) : EnemyMove
    data class Mend(val amount: Int) : EnemyMove
    /** Thick Hide 5 for [turns] of Wren's turns. */
    data class Harden(val turns: Int) : EnemyMove
    /**
     * Takes Wren's most plentiful item (she gets it back when the battle ends). With [stars] > 0 it takes that many
     * celestial tiles instead (the best first; they become plain and come back when it's beaten), or an item if there are none.
     */
    data class Pilfer(val damage: Int = 0, val stars: Int = 0) : EnemyMove
    /** Puts out up to [stars] celestial tiles: they become plain letters. */
    data class Snuff(val stars: Int, val damage: Int = 0) : EnemyMove
    /** Wren can't use items for [turns] of her turns (Clarity Salt still works, and cures it). */
    data class Mute(val turns: Int, val damage: Int = 0) : EnemyMove
    /** Blights [tiles] tiles: costs max HP to use, and the blight spreads to a neighbor at the end of Wren's turn. */
    data class Blight(val tiles: Int, val damage: Int = 0) : EnemyMove
    /** For [Enemies.BARBS_TURNS] of Wren's turns, every word she casts costs her [amount] HP. */
    data class Barbs(val amount: Int, val damage: Int = 0) : EnemyMove
    /** Turns [tiles] plain vowels into consonants, or consonants into vowels when vowels are few. */
    data class Babble(val tiles: Int, val damage: Int = 0, val reroll: Boolean = false) : EnemyMove
    /** Venom: [amount] at the start of each of Wren's turns for [turns] turns. Another dose adds its turns to the queue. */
    data class Venom(val amount: Int, val turns: Int, val damage: Int = 0) : EnemyMove
    /** An open wound: [amount] at the start of Wren's turn, growing each turn for [turns] turns. A shining tile closes it. */
    data class Wound(val amount: Int, val turns: Int, val damage: Int = 0) : EnemyMove
    /** Hexes [tiles] letters: they keep their power, but using one costs Wren dearly a few turns later. */
    data class Hex(val tiles: Int, val damage: Int = 0) : EnemyMove
    /** Wilts [tiles] letters: no power, and after a turn's grace the wilt spreads. */
    data class Wilt(val tiles: Int, val damage: Int = 0) : EnemyMove
    /** Starts [tiles] wildfires at the top of the board. Ordinary cleansing can't put them out. */
    data class Wildfire(val tiles: Int = 1, val damage: Int = 0) : EnemyMove
    /** Raises [panes] mirror panes: each word that hurts it breaks one and returns [amount] damage. */
    data class Reflect(val panes: Int, val amount: Int) : EnemyMove
    /** Wren's charms and companion sleep for [turns] of her turns. */
    data class Stasis(val turns: Int, val damage: Int = 0) : EnemyMove
    /** Hits, and Wren loses her next turn unless her ward takes the whole blow. */
    data class Stun(val damage: Int) : EnemyMove
    /** Turns Wren to stone: she loses two turns, but takes half damage meanwhile. */
    data object Petrify : EnemyMove
    /** Does nothing: what a hushed enemy does instead of its move. Never in a pattern. */
    data object Rest : EnemyMove
}

/** Short text for the intent badge shown above the enemy. */
fun EnemyMove.intent(): String = when (this) {
    is EnemyMove.Strike -> "Strike $min–$max"
    is EnemyMove.Flurry -> "Flurry $hits × $min–$max"
    is EnemyMove.Hollow -> "Hollow $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Root -> "Root $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Drift -> "Drift $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Shadow -> "Shadow $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Lure -> "Lure 1 tile" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Rime -> "Rime $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Smoulder -> "Smoulder $tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Freeze -> "Freeze $tiles tile${if (tiles == 1) "" else "s"}" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Thorn -> "Thorn $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Brace -> "Brace $amount"
    is EnemyMove.Siphon -> "Siphon $amount"
    EnemyMove.WindUp -> "Wind Up"
    is EnemyMove.Scorch -> "Scorch $amount" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Daze -> "Daze · $damage"
    is EnemyMove.Mend -> "Mend $amount"
    is EnemyMove.Harden -> "Harden $turns"
    is EnemyMove.Pilfer -> (if (stars > 0) "Pilfer $stars star${if (stars == 1) "" else "s"}" else "Pilfer") + if (damage > 0) " · $damage" else ""
    is EnemyMove.Snuff -> "Snuff $stars star${if (stars == 1) "" else "s"}" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Mute -> "Mute $turns" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Blight -> "Blight $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Barbs -> "Barbs $amount" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Babble -> (if (reroll) "Jumble $tiles" else "Babble $tiles") + if (damage > 0) " · $damage" else ""
    is EnemyMove.Venom -> "Venom $amount × $turns" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Wound -> "Wound $amount × $turns" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Hex -> "Hex $tiles tile${if (tiles == 1) "" else "s"}" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Wilt -> "Wilt $tiles tile${if (tiles == 1) "" else "s"}" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Wildfire -> "Wildfire $tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Reflect -> "Reflect $amount × $panes"
    is EnemyMove.Stasis -> "Stasis $turns" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Stun -> "Stun · $damage"
    EnemyMove.Petrify -> "Petrify 2"
    EnemyMove.Rest -> "Rest"
}

/** A full sentence explaining the move, for the hold-for-info card. */
fun EnemyMove.explain(): String = when (this) {
    is EnemyMove.Strike -> "Hits Wren for $min–$max damage."
    is EnemyMove.Flurry -> "Hits Wren $hits times for $min–$max each."
    is EnemyMove.Hollow -> "Hollows $tiles tiles: they give no power or forging length" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Root -> "Roots $tiles tiles so they can't be used for $turns of your turns" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Drift -> "Sets $tiles tiles adrift: they give no power and change to less common letters each turn" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Shadow -> "Shadows $tiles tiles: they and adjacent letters give no power, length, or celestial effect" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Lure -> "Puts a lure on 1 tile: using it costs ${Board.LURE_PCT}% of Wren’s max HP at first, doubling each turn, and it bursts if it's never used" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Rime -> "Rimes $tiles tiles: using one shatters all adjacent tiles outside the word" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Smoulder -> "Plants $tiles burning coals. Spend them before they reach the bottom." +
        if (damage > 0) " Hits Wren for $damage." else ""
    is EnemyMove.Freeze -> "Freezes $tiles tiles: locked until they thaw or you use a tile touching them" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Thorn -> "Grows thorns on $tiles tiles: using one costs Wren ${Board.THORN_PCT}% of her max HP" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Brace -> "Braces: your next word deals $amount less damage."
    is EnemyMove.Siphon -> "Drains $amount HP from Wren and heals itself by the same amount."
    EnemyMove.WindUp -> "Gathers itself: its next attack deals double."
    is EnemyMove.Scorch -> "Scorches Wren: she takes $amount at the start of her turn, halving each turn" +
        if (damage > 0) ", and hits her for $damage." else "."
    is EnemyMove.Daze -> "Hits Wren for $damage and dazes her: her next word deals ${Enemies.DAZE_PCT}% less."
    is EnemyMove.Mend -> "Heals itself $amount."
    is EnemyMove.Harden -> "Hardens for $turns of your turns: words under ${Enemies.HARDEN_HIDE} letters deal half."
    is EnemyMove.Pilfer -> (if (stars > 0) "Takes up to $stars celestial tiles or, if none remain, a supply" else "Steals Wren’s most plentiful supply") +
        (if (damage > 0) " and hits Wren for $damage." else ".") + " Win to recover the theft."
    is EnemyMove.Snuff -> "Puts out $stars celestial tile${if (stars == 1) "" else "s"}: they become plain letters" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Mute -> "Mutes Wren: she can't use items for $turns of her turns (Lantern Oil and Clarity Salt still work)" +
        if (damage > 0) ", and hits her for $damage." else "."
    is EnemyMove.Blight -> "Blights $tiles tiles: each costs ${Board.THORN_PCT}% of Wren’s max HP to use and can infect one plain neighbor per turn" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Barbs -> "Grows barbs: for ${Enemies.BARBS_TURNS} turns, every word you cast costs Wren $amount HP" +
        if (damage > 0) ", and hits her for $damage." else "."
    is EnemyMove.Babble -> (if (reroll) "Replaces $tiles plain letters once, leaving stars and hazards untouched"
        else "Babbles: $tiles plain tiles swap vowels for consonants (or the reverse when vowels are few)") +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Venom -> "Envenoms Wren: $amount at the start of each of her next $turns turns. Another dose adds its turns to the queue" +
        if (damage > 0) ", and this one hits her for $damage." else "."
    is EnemyMove.Wound -> "Opens a wound: $amount at the start of Wren's turn, and ${Enemies.WOUND_GROWTH} more each turn, for $turns turns. A shining tile closes it" +
        if (damage > 0) ". Also hits her for $damage." else "."
    is EnemyMove.Hex -> "Hexes $tiles letter${if (tiles == 1) "" else "s"}: full power, but using one costs ${Enemies.HEX_PCT}% of Wren’s max HP ${Enemies.HEX_DELAY} turns later unless she's purified first" +
        if (damage > 0) ". Hits Wren for $damage." else "."
    is EnemyMove.Wilt -> "Wilts $tiles letter${if (tiles == 1) "" else "s"}: no power, and after one turn's grace it spreads to a plain neighbor each turn" +
        if (damage > 0) ". Hits Wren for $damage." else "."
    is EnemyMove.Wildfire -> "Starts ${if (tiles == 1) "a wildfire" else "$tiles wildfires"} at the top of the board. Oil can't cleanse it. Spend it, or let a celestial tile hold it for a turn" +
        if (damage > 0) ". Hits Wren for $damage." else "."
    is EnemyMove.Reflect -> "Raises $panes mirror pane${if (panes == 1) "" else "s"}: each word that hurts it breaks one and returns $amount damage. A finishing word costs nothing."
    is EnemyMove.Stasis -> "Puts Wren's charms and companion to sleep for $turns of her turns" +
        if (damage > 0) ", and hits her for $damage." else "."
    is EnemyMove.Stun -> "Hits Wren for $damage and stuns her: she loses her next turn. A ward that takes the whole blow prevents it."
    EnemyMove.Petrify -> "Turns Wren to stone: she loses two turns and takes half damage until she wakes. Freeze or hush the enemy to stop it."
    EnemyMove.Rest -> "No attack this turn."
}

/** The hits a move deals before they're shaped (wind-up, enrage and so on), for moves with a fixed hit. */
val EnemyMove.fixedDamage: Int
    get() = when (this) {
        is EnemyMove.Siphon -> amount
        is EnemyMove.Hollow -> damage
        is EnemyMove.Root -> damage
        is EnemyMove.Drift -> damage
        is EnemyMove.Shadow -> damage
        is EnemyMove.Lure -> damage
        is EnemyMove.Rime -> damage
        is EnemyMove.Smoulder -> damage
        is EnemyMove.Freeze -> damage
        is EnemyMove.Thorn -> damage
        is EnemyMove.Scorch -> damage
        is EnemyMove.Daze -> damage
        is EnemyMove.Pilfer -> damage
        is EnemyMove.Snuff -> damage
        is EnemyMove.Mute -> damage
        is EnemyMove.Blight -> damage
        is EnemyMove.Barbs -> damage
        is EnemyMove.Babble -> damage
        is EnemyMove.Venom -> damage
        is EnemyMove.Wound -> damage
        is EnemyMove.Hex -> damage
        is EnemyMove.Wilt -> damage
        is EnemyMove.Wildfire -> damage
        is EnemyMove.Stasis -> damage
        is EnemyMove.Stun -> damage
        else -> 0
    }

/** Shared numbers for enemy moves and traits. */
object Enemies {
    const val DAZE_PCT = 40
    const val HARDEN_HIDE = 5
    const val ENRAGE_PCT = 50
    /** No single enemy hit can take more than this share of Wren's max HP. */
    const val HIT_CAP_PCT = 50
    /** How many of Wren's turns Barbs last. */
    const val BARBS_TURNS = 2
    /** A wound's bite grows by this much each turn. */
    const val WOUND_GROWTH = 2
    /** What a hexed letter costs when it comes due, as a share of Wren's max HP, and how many turns later. */
    const val HEX_PCT = 12
    const val HEX_DELAY = 3
    /** The most turns of venom, wound, star poison or bleed that can queue. */
    const val QUEUE_CAP = 6
    const val PETRIFY_TURNS = 2
    /** Turns Wren can't be stunned or petrified again after she recovers. */
    const val STEADY_TURNS = 2
    /** Thick Hide at high tide (tide rhythm). */
    const val HIGH_TIDE_HIDE = 6
    /** Extra word damage at low tide (tide rhythm). */
    const val LOW_TIDE_PCT = 25
}

/** Passive rules an enemy fights with. All of them are listed on its hint. */
data class Traits(
    /** Words shorter than this many letters deal half (0 = none). */
    val thickHide: Int = 0,
    /** Heals this much at the end of its turn. */
    val regrowth: Int = 0,
    /** Resists hush from items and companions. */
    val steadfast: Boolean = false,
    /** From this turn on, its hits deal +50% (0 = never). */
    val enrageTurn: Int = 0,
    /** After each of Wren's words, its next attack adds this share (in %) of the word's damage. */
    val echoPct: Int = 0,
    /** It flies off after this many of its turns (0 = never); escaping loses the battle. */
    val escapeTurn: Int = 0,
    /** Words that are only this type deal half (a word that is also another type gets through). */
    val deafTo: WordType? = null,
    /** High and low tide alternate each turn: Thick Hide at high tide, exposed at low tide. Moon tiles pull the tide out. */
    val tideRhythm: Boolean = false,
    /** Only words with a shining Aurora in them deal direct damage (the end of the practice fight). */
    val auroraOnly: Boolean = false,
) {
    /** Short lines for the hint, in hint markup. */
    fun describe(): List<String> = buildList {
        if (auroraOnly) add("{Thick Hide}: only a word with an {Aurora} in it gets through.")
        if (thickHide > 0) add("{Thick Hide} *$thickHide*: words under *$thickHide* letters deal half.")
        if (regrowth > 0) add("{Regrowth} *$regrowth*: heals *$regrowth* after each of its turns.")
        if (steadfast) add("{Steadfast}: hush halves its next hit instead. {Comet} still freezes it.")
        if (enrageTurn > 0) add("{Enrage}: from turn *$enrageTurn*, its hits deal *+${Enemies.ENRAGE_PCT}%*.")
        if (echoPct > 0) add("{Echo}: its next attack adds *$echoPct%* of your last word's damage.")
        if (escapeTurn > 0) add("{Escape}: flies off after *$escapeTurn* turns. Win before then.")
        deafTo?.let { add("{Deaf} to ${it.plural}: words that are only ${it.plural} deal half.") }
        if (tideRhythm) add("{Tide rhythm}: at high tide, words under *${Enemies.HIGH_TIDE_HIDE}* letters deal half; at low tide, words deal *+${Enemies.LOW_TIDE_PCT}%*. The tide turns every turn, and a {Moon} tile pulls it out.")
    }
}

/** Which original creature drawing to use. */
enum class EnemyLook {
    WISP, MOTH, LURKER, OWL, JACKAL, KING,
    REEDLING, BOG_LANTERN, MIRE_TOAD, MARSH_MOTHER,
    POCKET_IMP, WAX_WRAITH, CANDLEMONGER,
    GRIST_GOLEM, SCARECROW, MILLSTONE_GIANT, MILL_WISP,
    EMBER_HARE, CINDER_MATRIARCH, SMOLDERING_HUSK,
    BARROW_SHADE, TOMB_BEETLE, THORNBACK, BARROWWIGHT,
    WICK,
    NIGHT_OWLET, MOONHORN, GORGE_ECHO, GORGE_CHOIR, GATE_SENTINEL, DUSK_WARDEN,
    HUSH_BAT, NIGHT_HERON, BRAMBLE_KNIGHT, ANTLERED_HUSH,
    GLOWCAP, MINE_WIGHT, MYCELIAL_CROWN,
    FROST_LYNX, RIMELING, RIME_WIDOW,
    BELLRINGER, EEL, BELL_BELOW,
    THORN_SOW, BRIAR_DUKE,
    MOTH_ACOLYTE, SPIRE_GARGOYLE, MOTH_ABBESS,
    ROOK, ROOK_PARLIAMENT,
    FOREMAN,
    STILL_WATER, STARLESS_LAKE,
    NIGHT_MOTHER,
}

/**
 * An enemy's place in its chapter. It sets the XP a win is worth (× the chapter's base) and how often the enemy
 * drops items. Regulars are the plain fights, elites guard a side reward, bosses end a chapter, and finales end an act.
 */
enum class Role(val label: String, val xpMultiplier: Int, val dropChance: Int) {
    REGULAR("Regular", 1, 40),
    VETERAN("Veteran", 1, 50),
    MID_BOSS("Mid-boss", 2, 70),
    ELITE("Elite", 2, 80),
    BOSS("Boss", 4, 100),
    FINALE("Finale", 6, 100),
}

data class EnemyDef(
    val id: String,
    val name: String,
    val maxHp: Int,
    val look: EnemyLook,
    val pattern: List<EnemyMove>,
    val blurb: String,
    val drops: DropTable,
    val role: Role = Role.REGULAR,
    /** Words of this theme deal +50% to it (more than its chapter's theme). A phase can change it. */
    val weakness: WordTheme? = null,
    val traits: Traits = Traits(),
    /** A creature you win over rather than defeat: beating it recruits it (it doesn't dissolve). */
    val companion: Boolean = false,
    /**
     * Later stages, in order: as its health falls to each one's share it fights differently (a finale's second phase,
     * or the next rook of a parliament stepping up).
     */
    val phases: List<EnemyPhase> = emptyList(),
) {
    fun supplyChance(expanded: Boolean, expedition: Boolean = true, rackTier: Int = 0): Int {
        val base = when {
            expedition && role == Role.ELITE -> 100
            expanded && role == Role.REGULAR -> 30
            else -> role.dropChance
        }
        return minOf(100, base + 25 * rackTier.coerceAtMost(2))
    }

    val boss: Boolean get() = role == Role.BOSS || role == Role.FINALE
    val secondPhase: EnemyPhase? get() = phases.firstOrNull()

    /** Identical repeats are the same attack. Variants keep stable names across phases. */
    fun attackName(move: EnemyMove): String {
        val family = (pattern + phases.flatMap { it.pattern }).distinct().filter { it::class == move::class }
        val variant = family.indexOf(move)
        val suffix = when (move) {
            is EnemyMove.Strike -> "Fang"
            is EnemyMove.Flurry -> "Volley"
            is EnemyMove.Hollow -> "Void"
            is EnemyMove.Root -> "Snare"
            is EnemyMove.Drift -> "Drift"
            is EnemyMove.Shadow -> "Eclipse"
            is EnemyMove.Lure -> "Bait"
            is EnemyMove.Rime -> "Splinter"
            is EnemyMove.Smoulder -> "Cinders"
            is EnemyMove.Freeze -> "Lock"
            is EnemyMove.Thorn -> "Sting"
            is EnemyMove.Brace -> "Guard"
            is EnemyMove.Siphon -> "Drain"
            is EnemyMove.WindUp -> "Surge"
            is EnemyMove.Scorch -> "Pyre"
            is EnemyMove.Daze -> "Flash"
            is EnemyMove.Mend -> "Balm"
            is EnemyMove.Harden -> "Shell"
            is EnemyMove.Pilfer -> "Theft"
            is EnemyMove.Snuff -> "Dousing"
            is EnemyMove.Mute -> "Silence"
            is EnemyMove.Blight -> "Rot"
            is EnemyMove.Barbs -> "Hooks"
            is EnemyMove.Babble -> if (move.reroll) "Jumble" else "Riddle"
            is EnemyMove.Venom -> "Venom"
            is EnemyMove.Wound -> "Gash"
            is EnemyMove.Hex -> "Curse"
            is EnemyMove.Wilt -> "Withering"
            is EnemyMove.Wildfire -> "Wildfire"
            is EnemyMove.Reflect -> "Mirror"
            is EnemyMove.Stasis -> "Stasis"
            is EnemyMove.Stun -> "Concussion"
            is EnemyMove.Petrify -> "Petrifaction"
            is EnemyMove.Rest -> "Rest"
        }
        val prefix = attackThemes[id] ?: name
        return when (variant) {
            1 -> "$prefix $suffix Reprise"
            2 -> "$prefix $suffix Crescendo"
            3 -> "$prefix $suffix Finale"
            else -> "$prefix $suffix"
        }
    }

    fun namedIntent(move: EnemyMove) = "${attackName(move)} · ${move.intent()}"

    /** What it's weak to in [stage]: a phase can open a new weakness, or keep the one before it. */
    fun weaknessAt(stage: Int): WordTheme? = phases.take(stage).mapNotNull { it.weakness }.lastOrNull() ?: weakness

    /** Its weakness changes during the fight. */
    val shifts: Boolean get() = phases.any { it.weakness != null }

    /** The stage an enemy at [hp] has reached: how many phase thresholds its health is at or below. */
    fun stageAt(hp: Int): Int = phases.count { hp * 100 <= it.atPct * maxHp }
}

/**
 * A later stage: at or below [atPct]% of max HP it switches to [pattern] and [traits], saying [line]. With a [weakness]
 * its bonus words change too.
 */
data class EnemyPhase(val atPct: Int, val pattern: List<EnemyMove>, val traits: Traits, val weakness: WordTheme? = null)

/** The three acts of the night. Chapters are numbered across all of them (Act II starts at chapter 11). */
enum class Act(val number: Int, val title: String) {
    DUSK(1, "Dusk"),
    MIDNIGHT(2, "Midnight"),
    BEFORE_DAWN(3, "Before Dawn"),
}

/** A region with one constellation to relight. Words of its [theme] deal more to every enemy in it. */
data class Chapter(
    val number: Int,
    val title: String,
    val subtitle: String,
    val battles: List<EnemyDef>,
    val act: Act = Act.DUSK,
    val theme: WordTheme? = null,
    /** A shorter route with a special guardian (chapter 7 of each act). */
    val setPiece: Boolean = false,
    val expanded: Boolean = false,
)

object Campaign {

    private val shore = Chapter(
        number = 1,
        title = "The Dimming Shore",
        subtitle = "Where the first stars went out",
        theme = WordTheme.SKY_AND_SHORE,
        battles = listOf(
            EnemyDef(
                id = "gloomwisp", name = "Gloomwisp", maxHp = 20, look = EnemyLook.WISP,
                pattern = listOf(EnemyMove.Strike(4, 5), EnemyMove.Strike(4, 6)),
                blurb = "A scrap of dusk that learned to bite.",
                drops = DropTable(listOf(Item.DEWDROP to 60, Item.EMBER_VIAL to 25, Item.LANTERN_OIL to 15)),
            ),
            EnemyDef(
                id = "murk_moth", name = "Murk Moth", maxHp = 25, look = EnemyLook.MOTH,
                pattern = listOf(EnemyMove.Strike(6, 10), EnemyMove.Hollow(2, 4), EnemyMove.Strike(8, 10)),
                blurb = "Its wingbeats wipe the shine off letters.",
                drops = DropTable(listOf(Item.LANTERN_OIL to 50, Item.DEWDROP to 30, Item.EMBER_VIAL to 20)),
            ),
            EnemyDef(
                id = "brine_lurker", name = "Brine Lurker", maxHp = 30, look = EnemyLook.LURKER,
                pattern = listOf(EnemyMove.Strike(6, 10), EnemyMove.Drift(2, 3), EnemyMove.Strike(6, 10)),
                blurb = "It stirs the tide until words won't hold still.",
                drops = DropTable(listOf(Item.DEWDROP to 40, Item.LANTERN_OIL to 40, Item.EMBER_VIAL to 20)),
            ),
            EnemyDef(
                id = "rust_owl", name = "Rust Owl", maxHp = 33, look = EnemyLook.OWL,
                pattern = listOf(EnemyMove.Root(2, 2, 5), EnemyMove.Strike(8, 11), EnemyMove.Brace(4)),
                blurb = "A clockwork sentry, wound tight and watching.",
                drops = DropTable(listOf(Item.EMBER_VIAL to 50, Item.DEWDROP to 30, Item.LANTERN_OIL to 20)),
            ),
            EnemyDef(
                id = "cinder_jackal", name = "Cinder Jackal", maxHp = 36, look = EnemyLook.JACKAL,
                pattern = listOf(EnemyMove.Flurry(2, 4, 5), EnemyMove.Thorn(2, 2), EnemyMove.Strike(6, 7), EnemyMove.Flurry(3, 2, 4)),
                blurb = "Quick, hungry, and made of yesterday's embers.",
                drops = DropTable(listOf(Item.DEWDROP to 50, Item.EMBER_VIAL to 30, Item.LANTERN_OIL to 20)),
            ),
            EnemyDef(
                id = "lampless_king", name = "The Lampless King", maxHp = 66, look = EnemyLook.KING,
                pattern = listOf(
                    EnemyMove.Strike(8, 11),
                    EnemyMove.Lure(4),
                    EnemyMove.Siphon(8),
                    EnemyMove.Hollow(2, 2),
                    EnemyMove.Root(2, 2, 2),
                    EnemyMove.Strike(9, 12),
                ),
                blurb = "He wears a crown of snuffed-out stars.",
                drops = DropTable(listOf(Item.DEWDROP to 40, Item.EMBER_VIAL to 40, Item.LANTERN_OIL to 20), count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    // Old checkpoints keep the exact route and role definitions they started with.
    val original by lazy { listOf(shore) + Chapters.actOne + ActTwo.chapters + LateRoutes.dawn }
    val chapters: List<Chapter> by lazy { original.map {
        when (it.act) {
            Act.DUSK -> DuskRoutes.expand(it)
            Act.MIDNIGHT -> LateRoutes.expand(it)
            Act.BEFORE_DAWN -> it
        }
    } }
    val chapter1 get() = chapters.first()
    fun route(area: Int, originalRoute: Boolean) =
        (if (originalRoute) original else chapters).single { it.number == area }
    fun originalEnemy(id: String) = original.firstNotNullOfOrNull { ch -> ch.battles.find { it.id == id } }

    /** Every battle in campaign order. A battle's index in this list is how the game refers to it. */
    val battles: List<EnemyDef> by lazy { chapters.flatMap { it.battles } }

    /** The chapter an enemy belongs to. */
    fun chapterOf(enemy: EnemyDef): Chapter? = chapters.firstOrNull { c -> c.battles.any { it.id == enemy.id } }

    fun chapter(number: Int): Chapter? = chapters.firstOrNull { it.number == number }

    fun indexOf(enemy: EnemyDef): Int = battles.indexOfFirst { it.id == enemy.id }

    fun byId(id: String): EnemyDef? = battles.firstOrNull { it.id == id }

    /** The battles that relight a chapter: everything but its optional elite. */
    fun required(chapter: Chapter): List<EnemyDef> = chapter.battles.filter { it.role != Role.ELITE }

    fun isRelit(chapter: Chapter, beaten: Set<String>): Boolean = required(chapter).all { it.id in beaten }

    /**
     * Whether the battle at campaign [index] can be fought: the previous chapter is relit, and every required battle
     * before it in its own chapter is beaten. Elites open with the boss and never block anything.
     */
    fun isOpen(index: Int, beaten: Set<String>): Boolean {
        val enemy = battles.getOrNull(index) ?: return false
        val chapter = chapterOf(enemy) ?: return false
        val previous = chapters.getOrNull(chapters.indexOf(chapter) - 1)
        if (previous != null && !isRelit(previous, beaten)) return false
        return chapter.battles.takeWhile { it.id != enemy.id }.filter { it.role != Role.ELITE }.all { it.id in beaten }
    }

    fun isChapterOpen(chapter: Chapter, beaten: Set<String>): Boolean = isOpen(indexOf(chapter.battles.first()), beaten)

    /** The furthest chapter the player can play. */
    fun latestOpen(beaten: Set<String>): Chapter = chapters.last { isChapterOpen(it, beaten) }

    /** Saves from before chapters counted how many chapter 1 battles were cleared, in order. */
    fun beatenFromCount(cleared: Int): Set<String> = shore.battles.take(cleared.coerceAtLeast(0)).map { it.id }.toSet()
}

/** Small monochrome symbols shared by the move list and action captions. */
val EnemyMove.sigil: String get() = when (this) {
    is EnemyMove.Strike -> "↯"
    is EnemyMove.Flurry -> "≋"
    is EnemyMove.Root -> "♧"
    is EnemyMove.Hollow -> "○"
    is EnemyMove.Drift -> "↝"
    is EnemyMove.Shadow -> "◐"
    is EnemyMove.Lure -> "◎"
    is EnemyMove.Freeze, is EnemyMove.Rime -> "❄"
    is EnemyMove.Thorn, is EnemyMove.Barbs -> "♯"
    is EnemyMove.Brace, is EnemyMove.Harden -> "◆"
    is EnemyMove.Siphon -> "⇆"
    is EnemyMove.Smoulder, is EnemyMove.Scorch -> "♨"
    is EnemyMove.Daze -> "✧"
    is EnemyMove.Mend -> "✚"
    is EnemyMove.Pilfer -> "↶"
    is EnemyMove.Snuff -> "✕"
    is EnemyMove.Mute -> "×"
    is EnemyMove.Blight -> "☣"
    is EnemyMove.Babble -> "↭"
    EnemyMove.WindUp -> "↑"
    is EnemyMove.Venom -> "∴"
    is EnemyMove.Wound -> "⫽"
    is EnemyMove.Hex -> "✴"
    is EnemyMove.Wilt -> "❧"
    is EnemyMove.Wildfire -> "♨"
    is EnemyMove.Reflect -> "◇"
    is EnemyMove.Stasis -> "⧗"
    is EnemyMove.Stun -> "✸"
    EnemyMove.Petrify -> "▣"
    EnemyMove.Rest -> "◌"
}

private val attackThemes = mapOf(
    "restless_sheep" to "Static",
    "gloomwisp" to "Wisp",
    "murk_moth" to "Dust",
    "brine_lurker" to "Salt",
    "rust_owl" to "Rust",
    "cinder_jackal" to "Cinder",
    "lampless_king" to "Crown",
    "reedling" to "Reed",
    "bog_lantern" to "Bog",
    "mire_toad" to "Mire",
    "old_snapjaw" to "Snapjaw",
    "marsh_mother" to "Marsh",
    "pocket_imp" to "Pocket",
    "wax_wraith" to "Wax",
    "fair_lantern" to "Wick",
    "fair_pickpocket" to "Velvet",
    "candlemonger" to "Tallow",
    "grist_golem" to "Grist",
    "scarecrow_husk" to "Straw",
    "mill_wisp" to "Flour",
    "millrace_golem" to "Millrace",
    "millstone_giant" to "Granite",
    "ember_hare" to "Ember",
    "smoldering_husk" to "Smoke",
    "heath_jackal" to "Heath",
    "heath_blaze" to "Wildfire",
    "cinder_matriarch" to "Ash",
    "barrow_shade" to "Barrow",
    "tomb_beetle" to "Tomb",
    "thornback_badger" to "Thorn",
    "barrow_brock" to "Burrow",
    "barrowwight" to "Grave",
    "wick" to "Lantern",
    "night_owlet" to "Down",
    "hedgerow_badger" to "Hedge",
    "mossling" to "Moss",
    "old_hoot" to "Owl",
    "moonhorn" to "Moon",
    "gorge_echo" to "Gorge",
    "gorge_shade" to "Shade",
    "gate_sentinel" to "Gate",
    "long_echo" to "Echo",
    "gorge_choir" to "Choir",
    "gate_warder" to "Rampart",
    "dusk_wraith" to "Dusk",
    "iron_beetle" to "Iron",
    "gatekeeper" to "Key",
    "dusk_warden" to "Twilight",
    "hush_bat" to "Hush",
    "night_heron" to "Heron",
    "bramble_knight" to "Bramble",
    "hush_matron" to "Matron",
    "antlered_hush" to "Antler",
    "glowcap_shambler" to "Glowcap",
    "spore_bat" to "Spore",
    "mine_wight" to "Mine",
    "glowcap_herald" to "Fungus",
    "mycelial_crown" to "Mycelium",
    "frost_lynx" to "Frost",
    "rimeling" to "Rime",
    "fen_heron" to "Fen",
    "hoarfang" to "Hoarfang",
    "rime_widow" to "Widow",
    "drowned_bellringer" to "Bell",
    "lamp_eater_eel" to "Eel",
    "silt_rimeling" to "Silt",
    "deep_ringer" to "Depth",
    "bell_below" to "Abyss",
    "briar_knight" to "Briar",
    "thorn_sow" to "Tusk",
    "briar_shambler" to "Root",
    "sir_thistle" to "Thistle",
    "briar_duke" to "Duke",
    "moth_acolyte" to "Silk",
    "belfry_bat" to "Belfry",
    "spire_gargoyle" to "Stone",
    "censer_moth" to "Incense",
    "moth_abbess" to "Abbey",
    "rook_parliament" to "Rook",
    "deep_wight" to "Deep",
    "mine_rook" to "Coal",
    "pit_eel" to "Pit",
    "ore_wight" to "Ore",
    "foreman_of_rust" to "Furnace",
    "still_water" to "Mirror",
    "lake_eel" to "Lake",
    "lake_heron" to "Ripple",
    "undertow" to "Undertow",
    "starless_lake" to "Starless",
    "tower_gargoyle" to "Tower",
    "spire_acolyte" to "Spire",
    "spire_knight" to "Lance",
    "spire_warden" to "Watch",
    "night_mother" to "Midnight",
)
