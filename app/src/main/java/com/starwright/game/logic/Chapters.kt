package com.starwright.game.logic

import com.starwright.game.logic.EnemyMove.Brace
import com.starwright.game.logic.EnemyMove.Drift
import com.starwright.game.logic.EnemyMove.Hollow
import com.starwright.game.logic.EnemyMove.Root
import com.starwright.game.logic.EnemyMove.Shroud
import com.starwright.game.logic.EnemyMove.Siphon
import com.starwright.game.logic.EnemyMove.Strike
import com.starwright.game.logic.EnemyMove.WindUp

/**
 * Act I, Dusk: the chapters after the Dimming Shore (chapter 1 lives in [Campaign.chapter1]).
 * Numbers follow docs/EXPANSION.md §3b: regulars about 2.75 × the chapter's reference damage, elites 4.5×, bosses 7×,
 * with chapter 2 at ×0.85 as an on-ramp.
 */
object Chapters {

    private fun drops(vararg weights: Pair<Item, Int>, count: Int = 1) = DropTable(weights.toList(), count)

    val saltmarsh = Chapter(
        number = 2,
        title = "Saltmarsh Reach",
        subtitle = "Where the reeds remember the tide",
        theme = WordTheme.GROWING_THINGS,
        battles = listOf(
            EnemyDef(
                id = "reedling", name = "Reedling", maxHp = 36, look = EnemyLook.REEDLING,
                pattern = listOf(Strike(4, 6), Root(2, 2, 3), Strike(5, 7)),
                blurb = "A cattail that learned to hold a grudge.",
                drops = drops(Item.DEWDROP to 50, Item.LANTERN_OIL to 35, Item.EMBER_VIAL to 15),
            ),
            EnemyDef(
                id = "bog_lantern", name = "Bog Lantern", maxHp = 42, look = EnemyLook.BOG_LANTERN,
                pattern = listOf(Shroud(3, 3), Siphon(6), Strike(5, 7)),
                blurb = "A light that leads travelers the wrong way, on purpose.",
                drops = drops(Item.LANTERN_OIL to 50, Item.DEWDROP to 30, Item.EMBER_VIAL to 20),
            ),
            EnemyDef(
                id = "mire_toad", name = "Mire Toad", maxHp = 50, look = EnemyLook.MIRE_TOAD,
                pattern = listOf(Strike(5, 7), Hollow(2, 3), Strike(6, 8), Brace(5)),
                blurb = "It sits in the mud and waits for words to sink.",
                drops = drops(Item.DEWDROP to 45, Item.EMBER_VIAL to 35, Item.LANTERN_OIL to 20),
            ),
            EnemyDef(
                id = "old_snapjaw", name = "Old Snapjaw", maxHp = 70, look = EnemyLook.MIRE_TOAD,
                pattern = listOf(Strike(6, 8), Hollow(3, 3), WindUp, Strike(6, 7)),
                blurb = "The oldest toad in the reach. Short words bounce off his hide.",
                drops = drops(Item.EMBER_VIAL to 40, Item.DEWDROP to 40, Item.LANTERN_OIL to 20),
                role = Role.ELITE,
                traits = Traits(thickHide = 4),
            ),
            EnemyDef(
                id = "marsh_mother", name = "The Marsh Mother", maxHp = 96, look = EnemyLook.MARSH_MOTHER,
                pattern = listOf(Root(3, 2, 3), Strike(6, 8), Shroud(3, 3), Strike(7, 9), Drift(3, 3)),
                blurb = "The reeds grow wherever she walks, and they don't let go.",
                drops = drops(Item.DEWDROP to 40, Item.LANTERN_OIL to 40, Item.EMBER_VIAL to 20, count = 2),
                role = Role.BOSS,
                traits = Traits(regrowth = 4),
            ),
        ),
    )

    val actOne: List<Chapter> = listOf(saltmarsh)
}
