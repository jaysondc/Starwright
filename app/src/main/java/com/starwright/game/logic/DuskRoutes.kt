package com.starwright.game.logic

import com.starwright.game.logic.EnemyMove.*
import com.starwright.game.logic.EnemyLook.*

/** Build new routes without mutating the definitions used by suspended expeditions. */
object DuskRoutes {
    private val supplies = DropTable(listOf(Item.DEWDROP to 40, Item.EMBER_VIAL to 35, Item.LANTERN_OIL to 25))

    private fun foe(id: String, name: String, hp: Int, look: EnemyLook, note: String, vararg moves: EnemyMove) =
        EnemyDef(id, name, hp, look, moves.toList(), note, supplies)

    private val approaches = mapOf(
        2 to listOf(foe("marsh_skater", "Marsh Skater", 35, LURKER, "Skims the water, scattering letters in its wake.",
            Drift(2, 5), Strike(8, 10))),
        3 to listOf(foe("ribbon_magpie", "Ribbon Magpie", 44, OWL, "A ribbon for a tail and an eye for full bottles.",
            Strike(9, 11), Pilfer(5), Flurry(2, 4, 6))),
        4 to listOf(foe("straw_crow", "Straw Crow", 49, SCARECROW, "It sheds a little straw with every dive.",
            Drift(2, 6), Strike(10, 13), Thorn(1, 5))),
        5 to listOf(foe("coal_salamander", "Coal Salamander", 53, EMBER_HARE, "The heat in its belly shows through the cracks.",
            Scorch(4, 4), Strike(10, 12), Flurry(2, 4, 6))),
        6 to listOf(foe("bone_lantern", "Bone Lantern", 59, BOG_LANTERN, "It borrows its glow from passing travelers.",
            Siphon(7), Strike(11, 13), Hollow(2, 6))),
        7 to listOf(
            foe("salt_gull", "Salt Gull", 51, NIGHT_OWLET, "A restless lookout circles the gallery.",
                Drift(2, 6), Strike(11, 14), Flurry(2, 5, 7)),
            foe("lantern_crab", "Lantern Crab", 61, TOMB_BEETLE, "It hides its light behind a polished shell.",
                Brace(5), Strike(12, 15), Shadow(1, 7))),
        8 to listOf(foe("acorn_sprite", "Acorn Sprite", 65, REEDLING, "A tiny forester with a very large slingshot.",
            Root(1, 2, 7), Strike(12, 15), Flurry(2, 6, 8))),
        9 to listOf(foe("chime_bat", "Chime Bat", 70, HUSH_BAT, "It sings back a little of what it hears.",
            Strike(10, 12), Hollow(2, 7), Strike(10, 13)).copy(traits = Traits(echoPct = 12))),
        10 to listOf(
            foe("bronze_raven", "Bronze Raven", 75, OWL, "It patrols the ramparts for unguarded stars.",
                Snuff(1, 7), Flurry(2, 6, 8), Strike(13, 15)),
            foe("dusk_hound", "Dusk Hound", 82, JACKAL, "A warning growl precedes the leap.",
                Shadow(1, 8), WindUp, Strike(9, 11), Thorn(2, 7))),
    )

    val elites = listOf(
        foe("wickless_knight", "The Wickless Knight", 62, GATE_SENTINEL,
            "A hit of 15 or more raises 5 Brace against your next word. Save a short word for the shield.",
            Strike(7, 9), Hollow(1, 5), Strike(8, 10)),
        foe("grandmother_mire", "Grandmother Mire", 82, MARSH_MOTHER,
            "Each Lure that bursts heals her for 8. Spend it early or purify it.",
            Lure(6), Strike(9, 12), Root(1, 2, 6), Strike(10, 13)),
        foe("mask_collector", "The Mask Collector", 90, POCKET_IMP,
            "Every stolen supply adds 3 Brace on top of its guard. Use supplies before theft or win them back.",
            Pilfer(8), Brace(4), Flurry(2, 6, 8), Strike(10, 13)),
        foe("iron_miller", "The Iron Miller", 105, MILLSTONE_GIANT,
            "During Wind Up, spell beside a Root or clear all Roots to cancel double damage.",
            Root(2, 3, 8), WindUp, Strike(14, 17), Flurry(2, 5, 7)),
        foe("ashen_stag", "The Ashen Stag", 113, MOONHORN,
            "Scorch rises from 4 to 8 before the charge. Save Oil for the second burn.",
            Scorch(4, 5), Scorch(8, 5), Strike(13, 16), Drift(2, 6)),
        foe("bellkeeper", "The Bellkeeper", 126, BARROWWIGHT,
            "After Daze and Siphon the bell falls silent. Your next word gains 8 damage during recovery.",
            Daze(12), Siphon(13), Rest, Flurry(3, 5, 7)),
        foe("black_beacon", "The Black Beacon", 121, BOG_LANTERN,
            "Each snuffed star adds 6 damage to the next strike. Spend your stars before the beam charges.",
            Snuff(2), Strike(11, 13), Shadow(2, 7), Strike(10, 13)),
        foe("hollow_antler", "The Hollow Antler", 146, MOONHORN,
            "Every third move raises 12 Brace unless your word spends a shining tile that turn.",
            Strike(14, 17), Thorn(2, 9), Brace(12), Flurry(2, 7, 10), Strike(15, 18), Brace(12)),
        foe("last_whisper", "The Last Whisper", 155, GORGE_ECHO,
            "Stores 40% of a word, then adds it to the second enemy attack. Open small and hit hard while it holds an echo.",
            Strike(9, 11), Hollow(2, 7), Strike(10, 12), Shadow(1, 7)),
        foe("exiled_warden", "The Exiled Warden", 170, DUSK_WARDEN,
            "Cycles through Root, Lure, Hollow, Scorch, Daze and Shadow. Save Oil for the overlapping effects.",
            Root(2, 2, 9), Lure(8), Hollow(2, 9), Scorch(5, 7), Daze(10), Shadow(2, 9), Flurry(3, 5, 7)),
    ).map { it.copy(role = Role.ELITE) }

    val portraits = (approaches.values.flatten() + elites).map { it.id }.toSet()

    fun expand(old: Chapter): Chapter {
        if (old.act != Act.DUSK) return old
        val route = buildList {
            for (enemy in old.battles.dropLast(1)) {
                add(if (enemy.role == Role.ELITE) enemy.copy(role = Role.MID_BOSS) else enemy)
            }
            addAll(approaches[old.number].orEmpty())
            add(elites[old.number - 1])
            val guardian = old.battles.last()
            add(if (guardian.id == "wick") guardian.copy(maxHp = 108) else guardian)
        }
        return old.copy(battles = route, expanded = true)
    }
}
