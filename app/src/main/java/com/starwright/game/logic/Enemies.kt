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
}

/** Which original creature drawing to use. */
enum class EnemyLook { WISP, MOTH, LURKER, OWL, JACKAL, KING }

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
) {
    val boss: Boolean get() = role == Role.BOSS || role == Role.FINALE
}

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

    val chapters: List<Chapter> = listOf(chapter1)

    /** The chapter an enemy belongs to (its first appearance). */
    fun chapterOf(enemy: EnemyDef): Chapter? = chapters.firstOrNull { c -> c.battles.any { it.id == enemy.id } }
}
