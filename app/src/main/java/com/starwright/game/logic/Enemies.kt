package com.starwright.game.logic

/** One step in an enemy's repeating move pattern. */
sealed interface EnemyMove {
    data class Strike(val min: Int, val max: Int) : EnemyMove
    data class Flurry(val hits: Int, val min: Int, val max: Int) : EnemyMove
    data class Hollow(val tiles: Int, val damage: Int) : EnemyMove
    data class Root(val tiles: Int, val turns: Int, val damage: Int) : EnemyMove
    data class Drift(val tiles: Int, val damage: Int) : EnemyMove
    data class Shroud(val tiles: Int, val damage: Int) : EnemyMove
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
    /** Takes Wren's most plentiful item (she gets it back when the battle ends). */
    data class Pilfer(val damage: Int = 0) : EnemyMove
    /** Puts out up to [stars] star tiles: they become plain letters. */
    data class Snuff(val stars: Int) : EnemyMove
}

/** Short text for the intent badge shown above the enemy. */
fun EnemyMove.intent(): String = when (this) {
    is EnemyMove.Strike -> "Strike $min–$max"
    is EnemyMove.Flurry -> "Flurry $hits × $min–$max"
    is EnemyMove.Hollow -> "Hollow $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Root -> "Root $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Drift -> "Drift $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Shroud -> "Shroud $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Thorn -> "Thorn $tiles tiles" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Brace -> "Brace $amount"
    is EnemyMove.Siphon -> "Siphon $amount"
    EnemyMove.WindUp -> "Wind Up"
    is EnemyMove.Scorch -> "Scorch $amount" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Daze -> "Daze · $damage"
    is EnemyMove.Mend -> "Mend $amount"
    is EnemyMove.Harden -> "Harden $turns"
    is EnemyMove.Pilfer -> "Pilfer" + if (damage > 0) " · $damage" else ""
    is EnemyMove.Snuff -> "Snuff $stars star${if (stars == 1) "" else "s"}"
}

/** A full sentence explaining the move, for the hold-for-info card. */
fun EnemyMove.explain(): String = when (this) {
    is EnemyMove.Strike -> "Hits Wren for $min–$max damage."
    is EnemyMove.Flurry -> "Hits Wren $hits times for $min–$max each."
    is EnemyMove.Hollow -> "Hollows $tiles tiles: they're worth 0 power until used or cleared" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Root -> "Roots $tiles tiles so they can't be used for $turns of your turns" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Drift -> "Sets $tiles tiles adrift: their letters change at the start of each of your turns" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Shroud -> "Shrouds $tiles tiles so their letters are hidden until selected" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Thorn -> "Grows thorns on $tiles tiles: using one costs Wren ${Board.THORN_DAMAGE} HP" +
        if (damage > 0) ", and hits Wren for $damage." else "."
    is EnemyMove.Brace -> "Braces: your next word deals $amount less damage."
    is EnemyMove.Siphon -> "Drains $amount HP from Wren and heals itself by the same amount."
    EnemyMove.WindUp -> "Gathers itself: its next attack deals double."
    is EnemyMove.Scorch -> "Scorches Wren: she takes $amount at the start of her turn, halving each turn" +
        if (damage > 0) ", and hits her for $damage." else "."
    is EnemyMove.Daze -> "Hits Wren for $damage and dazes her: her next word deals ${Enemies.DAZE_PCT}% less."
    is EnemyMove.Mend -> "Heals itself $amount."
    is EnemyMove.Harden -> "Hardens for $turns of your turns: words under ${Enemies.HARDEN_HIDE} letters deal half."
    is EnemyMove.Pilfer -> "Steals Wren's most plentiful item; she gets it back when the battle ends" +
        if (damage > 0) ", and hits her for $damage." else "."
    is EnemyMove.Snuff -> "Puts out $stars star tile${if (stars == 1) "" else "s"}: they become plain letters."
}

/** Shared numbers for enemy moves and traits. */
object Enemies {
    const val DAZE_PCT = 40
    const val HARDEN_HIDE = 5
    const val ENRAGE_PCT = 50
    /** No single enemy hit can take more than this share of Wren's max HP. */
    const val HIT_CAP_PCT = 40
}

/** Passive rules an enemy fights with. All of them are listed on its hint. */
data class Traits(
    /** Words shorter than this many letters deal half (0 = none). */
    val thickHide: Int = 0,
    /** Heals this much at the end of its turn. */
    val regrowth: Int = 0,
    /** Can't be made to skip a move; a skip weakens its next hit by half instead. */
    val steadfast: Boolean = false,
    /** From this turn on, its hits deal +50% (0 = never). */
    val enrageTurn: Int = 0,
    /** After each of Wren's words, its next attack adds this share (in %) of the word's damage. */
    val echoPct: Int = 0,
    /** Tidal tiles don't wash away its moves. */
    val tidalProof: Boolean = false,
    /** It flies off after this many of its turns (0 = never); escaping loses the battle. */
    val escapeTurn: Int = 0,
) {
    /** Short lines for the hint, in hint markup. */
    fun describe(): List<String> = buildList {
        if (thickHide > 0) add("{Thick Hide} *$thickHide*: words under *$thickHide* letters deal half.")
        if (regrowth > 0) add("{Regrowth} *$regrowth*: heals *$regrowth* after each of its turns.")
        if (steadfast) add("{Steadfast}: can't be made to skip a move; {Tidal} tiles halve its next hit instead.")
        if (enrageTurn > 0) add("{Enrage}: from turn *$enrageTurn*, its hits deal *+${Enemies.ENRAGE_PCT}%*.")
        if (echoPct > 0) add("{Echo}: its next attack adds *$echoPct%* of your last word's damage.")
        if (tidalProof) add("{Tidal} tiles don't wash away its moves.")
        if (escapeTurn > 0) add("{Escape}: flies off after *$escapeTurn* turns. Win before then.")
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
}

/**
 * An enemy's place in its chapter. It sets the XP a win is worth (× the chapter's base) and how often the enemy
 * drops items. Regulars are the plain fights, elites guard a side reward, bosses end a chapter, and finales end an act.
 */
enum class Role(val label: String, val xpMultiplier: Int, val dropChance: Int) {
    REGULAR("Regular", 1, 40),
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
    /** Words of this theme deal double to it (more than its chapter's theme). */
    val weakness: WordTheme? = null,
    val traits: Traits = Traits(),
    /** A creature you win over rather than defeat: beating it recruits it (it doesn't dissolve). */
    val companion: Boolean = false,
    /** A finale's second phase: below a share of its health it fights differently. */
    val secondPhase: EnemyPhase? = null,
) {
    val boss: Boolean get() = role == Role.BOSS || role == Role.FINALE
}

/** A boss's second phase: at or below [atPct]% of max HP it switches to [pattern] and [traits], saying [line]. */
data class EnemyPhase(val atPct: Int, val pattern: List<EnemyMove>, val traits: Traits, val line: String)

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
    /** A single special battle with its own format (chapter 7 of each act). */
    val setPiece: Boolean = false,
)

object Campaign {

    val chapter1 = Chapter(
        number = 1,
        title = "The Dimming Shore",
        subtitle = "Where the first stars went out",
        theme = WordTheme.SKY_AND_SHORE,
        battles = listOf(
            EnemyDef(
                id = "gloomwisp", name = "Gloomwisp", maxHp = 24, look = EnemyLook.WISP,
                pattern = listOf(EnemyMove.Strike(3, 4), EnemyMove.Strike(3, 5)),
                blurb = "A scrap of dusk that learned to bite.",
                drops = DropTable(listOf(Item.DEWDROP to 60, Item.EMBER_VIAL to 25, Item.LANTERN_OIL to 15)),
            ),
            EnemyDef(
                id = "murk_moth", name = "Murk Moth", maxHp = 30, look = EnemyLook.MOTH,
                pattern = listOf(EnemyMove.Strike(3, 5), EnemyMove.Hollow(2, 2), EnemyMove.Strike(4, 5)),
                blurb = "Its wingbeats wipe the shine off letters.",
                drops = DropTable(listOf(Item.LANTERN_OIL to 50, Item.DEWDROP to 30, Item.EMBER_VIAL to 20)),
            ),
            EnemyDef(
                id = "brine_lurker", name = "Brine Lurker", maxHp = 36, look = EnemyLook.LURKER,
                pattern = listOf(EnemyMove.Strike(4, 6), EnemyMove.Drift(3, 2), EnemyMove.Strike(4, 6)),
                blurb = "It stirs the tide until words won't hold still.",
                drops = DropTable(listOf(Item.DEWDROP to 40, Item.LANTERN_OIL to 40, Item.EMBER_VIAL to 20)),
            ),
            EnemyDef(
                id = "rust_owl", name = "Rust Owl", maxHp = 40, look = EnemyLook.OWL,
                pattern = listOf(EnemyMove.Root(2, 2, 3), EnemyMove.Strike(5, 7), EnemyMove.Brace(5)),
                blurb = "A clockwork sentry, wound tight and watching.",
                drops = DropTable(listOf(Item.EMBER_VIAL to 50, Item.DEWDROP to 30, Item.LANTERN_OIL to 20)),
            ),
            EnemyDef(
                id = "cinder_jackal", name = "Cinder Jackal", maxHp = 44, look = EnemyLook.JACKAL,
                pattern = listOf(EnemyMove.Flurry(2, 3, 4), EnemyMove.Thorn(2, 2), EnemyMove.Strike(5, 6), EnemyMove.Flurry(3, 2, 3)),
                blurb = "Quick, hungry, and made of yesterday's embers.",
                drops = DropTable(listOf(Item.DEWDROP to 50, Item.EMBER_VIAL to 30, Item.LANTERN_OIL to 20)),
            ),
            EnemyDef(
                id = "lampless_king", name = "The Lampless King", maxHp = 80, look = EnemyLook.KING,
                pattern = listOf(
                    EnemyMove.Strike(6, 8),
                    EnemyMove.Shroud(3, 3),
                    EnemyMove.Siphon(6),
                    EnemyMove.Hollow(3, 2),
                    EnemyMove.Root(2, 2, 2),
                    EnemyMove.Strike(7, 9),
                ),
                blurb = "He wears a crown of snuffed-out stars.",
                drops = DropTable(listOf(Item.DEWDROP to 40, Item.EMBER_VIAL to 40, Item.LANTERN_OIL to 20), count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    val chapters: List<Chapter> by lazy { listOf(chapter1) + Chapters.actOne }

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
    fun beatenFromCount(cleared: Int): Set<String> = chapter1.battles.take(cleared.coerceAtLeast(0)).map { it.id }.toSet()
}
