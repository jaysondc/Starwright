package com.starwright.game.logic

import com.starwright.game.logic.EnemyMove.Brace
import com.starwright.game.logic.EnemyMove.Daze
import com.starwright.game.logic.EnemyMove.Drift
import com.starwright.game.logic.EnemyMove.Flurry
import com.starwright.game.logic.EnemyMove.Harden
import com.starwright.game.logic.EnemyMove.Hollow
import com.starwright.game.logic.EnemyMove.Lure
import com.starwright.game.logic.EnemyMove.Mend
import com.starwright.game.logic.EnemyMove.Pilfer
import com.starwright.game.logic.EnemyMove.Root
import com.starwright.game.logic.EnemyMove.Scorch
import com.starwright.game.logic.EnemyMove.Shadow
import com.starwright.game.logic.EnemyMove.Siphon
import com.starwright.game.logic.EnemyMove.Snuff
import com.starwright.game.logic.EnemyMove.Strike
import com.starwright.game.logic.EnemyMove.Thorn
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
                id = "reedling", name = "Reedling", maxHp = 30, look = EnemyLook.REEDLING,
                pattern = listOf(Strike(8, 13), Root(2, 2, 6), Strike(10, 14)),
                blurb = "A cattail that learned to hold a grudge.",
                drops = drops(Item.DEWDROP to 50, Item.LANTERN_OIL to 35, Item.EMBER_VIAL to 15),
            ),
            EnemyDef(
                id = "bog_lantern", name = "Bog Lantern", maxHp = 35, look = EnemyLook.BOG_LANTERN,
                pattern = listOf(Lure(5), Siphon(10), Strike(8, 11)),
                blurb = "A light that leads travelers the wrong way, on purpose.",
                drops = drops(Item.LANTERN_OIL to 50, Item.DEWDROP to 30, Item.EMBER_VIAL to 20),
            ),
            EnemyDef(
                id = "mire_toad", name = "Mire Toad", maxHp = 41, look = EnemyLook.MIRE_TOAD,
                pattern = listOf(Strike(8, 11), Hollow(2, 5), Strike(9, 12), Brace(4)),
                blurb = "It sits in the mud and waits for words to sink.",
                drops = drops(Item.DEWDROP to 45, Item.EMBER_VIAL to 35, Item.LANTERN_OIL to 20),
            ),
            EnemyDef(
                id = "old_snapjaw", name = "Old Snapjaw", maxHp = 58, look = EnemyLook.MIRE_TOAD,
                pattern = listOf(Strike(10, 13), Hollow(2, 5), WindUp, Strike(10, 11)),
                blurb = "The oldest toad in the reach. Short words bounce off his hide.",
                drops = drops(Item.EMBER_VIAL to 40, Item.DEWDROP to 40, Item.LANTERN_OIL to 20),
                role = Role.ELITE,
                traits = Traits(thickHide = 4),
            ),
            EnemyDef(
                id = "marsh_mother", name = "The Marsh Mother", maxHp = 79, look = EnemyLook.MARSH_MOTHER,
                pattern = listOf(Root(2, 2, 4), Strike(6, 9), Lure(4), Strike(7, 10), Drift(2, 4)),
                blurb = "The reeds grow wherever she walks, and they don't let go.",
                drops = drops(Item.DEWDROP to 40, Item.LANTERN_OIL to 40, Item.EMBER_VIAL to 20, count = 2),
                role = Role.BOSS,
                traits = Traits(regrowth = 3),
            ),
        ),
    )

    val lanternfair = Chapter(
        number = 3,
        title = "Lanternfair",
        subtitle = "A night fair where every lantern has gone out",
        theme = WordTheme.FOOD_AND_DRINK,
        battles = listOf(
            EnemyDef(
                id = "pocket_imp", name = "Pocket Imp", maxHp = 36, look = EnemyLook.POCKET_IMP,
                pattern = listOf(Flurry(2, 5, 6), Pilfer(3), Flurry(2, 5, 8)),
                blurb = "Quick fingers, quicker feet, and pockets that go on forever.",
                drops = drops(Item.EMBER_VIAL to 40, Item.DEWDROP to 40, Item.LANTERN_OIL to 20),
            ),
            EnemyDef(
                id = "wax_wraith", name = "Wax Wraith", maxHp = 44, look = EnemyLook.WAX_WRAITH,
                pattern = listOf(Drift(2, 4), Strike(9, 11), Siphon(9)),
                blurb = "A candle's ghost, still dripping. Fire words make it run.",
                drops = drops(Item.DEWDROP to 45, Item.LANTERN_OIL to 35, Item.EMBER_VIAL to 20),
                weakness = WordTheme.WEATHER_AND_FIRE,
            ),
            EnemyDef(
                id = "fair_lantern", name = "Fair Lantern", maxHp = 44, look = EnemyLook.BOG_LANTERN,
                pattern = listOf(Lure(4), Strike(8, 10), Siphon(9), Strike(8, 10)),
                blurb = "A marsh light that followed the crowds to town and never left.",
                drops = drops(Item.LANTERN_OIL to 50, Item.DEWDROP to 30, Item.EMBER_VIAL to 20),
            ),
            EnemyDef(
                id = "fair_pickpocket", name = "The Fair's Pickpocket", maxHp = 73, look = EnemyLook.POCKET_IMP,
                pattern = listOf(Pilfer(4), Flurry(3, 4, 5), Pilfer(4), Strike(8, 11)),
                blurb = "Every stall at the fair has lost something to him. He's very proud of it.",
                drops = drops(Item.EMBER_VIAL to 40, Item.DEWDROP to 40, Item.LANTERN_OIL to 20),
                role = Role.ELITE,
            ),
            EnemyDef(
                id = "candlemonger", name = "The Candlemonger", maxHp = 114, look = EnemyLook.CANDLEMONGER,
                pattern = listOf(Strike(8, 10), Lure(3), Pilfer(5), Mend(8), Thorn(2, 3), Strike(9, 12)),
                blurb = "He sells light by the inch, and he's the one who put the lanterns out.",
                drops = drops(Item.DEWDROP to 40, Item.EMBER_VIAL to 35, Item.LANTERN_OIL to 25, count = 2),
                role = Role.BOSS,
                weakness = WordTheme.WEATHER_AND_FIRE,
            ),
        ),
    )

    val oldMillRoad = Chapter(
        number = 4,
        title = "Old Mill Road",
        subtitle = "Where the millwheels turn with no water",
        theme = WordTheme.MADE_THINGS,
        battles = listOf(
            EnemyDef(
                id = "grist_golem", name = "Grist Golem", maxHp = 58, look = EnemyLook.GRIST_GOLEM,
                pattern = listOf(WindUp, Strike(8, 10), Brace(5), Strike(6, 8)),
                blurb = "Two millstones and a grudge. It winds up slow and hits hard.",
                drops = drops(Item.DEWDROP to 40, Item.STARSEED to 15, Item.EMBER_VIAL to 30, Item.LANTERN_OIL to 15),
            ),
            EnemyDef(
                id = "scarecrow_husk", name = "Scarecrow Husk", maxHp = 41, look = EnemyLook.SCARECROW,
                pattern = listOf(Strike(13, 16), Brace(4), Thorn(2, 8), Strike(14, 18)),
                blurb = "Straw, sackcloth and splinters. Fire words go right through it.",
                drops = drops(Item.LANTERN_OIL to 40, Item.DEWDROP to 35, Item.STARSEED to 10, Item.EMBER_VIAL to 15),
                weakness = WordTheme.WEATHER_AND_FIRE,
            ),
            EnemyDef(
                id = "mill_wisp", name = "Mill Wisp", maxHp = 38, look = EnemyLook.MILL_WISP,
                pattern = listOf(Strike(10, 14), Lure(6), Flurry(2, 8, 10)),
                blurb = "A scrap of dusk that wandered into the flour and never got clean.",
                drops = drops(Item.DEWDROP to 45, Item.EMBER_VIAL to 30, Item.STARSEED to 10, Item.LANTERN_OIL to 15),
            ),
            EnemyDef(
                id = "millrace_golem", name = "Millrace Golem", maxHp = 79, look = EnemyLook.GRIST_GOLEM,
                pattern = listOf(WindUp, Strike(8, 11), Hollow(2, 5), Strike(10, 11)),
                blurb = "The biggest stones on the road. Nothing makes it skip a beat.",
                drops = drops(Item.STARSEED to 30, Item.DEWDROP to 40, Item.EMBER_VIAL to 30),
                role = Role.ELITE,
                traits = Traits(steadfast = true),
            ),
            EnemyDef(
                id = "millstone_giant", name = "The Millstone Giant", maxHp = 123, look = EnemyLook.MILLSTONE_GIANT,
                pattern = listOf(WindUp, Strike(9, 11), Root(2, 2, 4), Brace(5), WindUp, Flurry(2, 5, 6), Hollow(2, 3)),
                blurb = "It grinds the night into flour. Wash away its big swings with the tide.",
                drops = drops(Item.DEWDROP to 35, Item.STARSEED to 25, Item.EMBER_VIAL to 25, Item.LANTERN_OIL to 15, count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    val emberHeath = Chapter(
        number = 5,
        title = "Ember Heath",
        subtitle = "Where the heather smolders all night long",
        theme = WordTheme.WEATHER_AND_FIRE,
        battles = listOf(
            EnemyDef(
                id = "ember_hare", name = "Ember Hare", maxHp = 42, look = EnemyLook.EMBER_HARE,
                pattern = listOf(Flurry(3, 3, 6), Scorch(7), Strike(11, 14)),
                blurb = "It never stops running, and the heath catches wherever it lands.",
                drops = drops(Item.CLARITY_SALT to 30, Item.DEWDROP to 40, Item.EMBER_VIAL to 30),
            ),
            EnemyDef(
                id = "smoldering_husk", name = "Smoldering Husk", maxHp = 44, look = EnemyLook.SMOLDERING_HUSK,
                pattern = listOf(Scorch(5, 5), Strike(10, 13), Brace(4)),
                blurb = "A scarecrow that caught light and kept walking.",
                drops = drops(Item.CLARITY_SALT to 30, Item.LANTERN_OIL to 35, Item.DEWDROP to 35),
            ),
            EnemyDef(
                id = "heath_jackal", name = "Heath Jackal", maxHp = 42, look = EnemyLook.JACKAL,
                pattern = listOf(Flurry(2, 6, 7), Scorch(6), Flurry(3, 4, 6)),
                blurb = "Bigger than its shoreline cousins, and hungrier.",
                drops = drops(Item.DEWDROP to 45, Item.CLARITY_SALT to 25, Item.EMBER_VIAL to 30),
            ),
            EnemyDef(
                id = "heath_blaze", name = "Heath Blaze", maxHp = 85, look = EnemyLook.EMBER_HARE,
                pattern = listOf(Flurry(3, 2, 5), Scorch(5), Strike(8, 11), Flurry(2, 4, 5)),
                blurb = "The fastest fire on the heath. It leaves a trail of burning heather.",
                drops = drops(Item.CLARITY_SALT to 35, Item.DEWDROP to 35, Item.STARSEED to 30),
                role = Role.ELITE,
            ),
            EnemyDef(
                id = "cinder_matriarch", name = "The Cinder Matriarch", maxHp = 131, look = EnemyLook.CINDER_MATRIARCH,
                pattern = listOf(Scorch(5), Flurry(2, 4, 5), Strike(7, 9), Thorn(2, 3), Scorch(4, 3), Strike(6, 8)),
                blurb = "Mother of every ember on the heath. Bring salt.",
                drops = drops(Item.CLARITY_SALT to 35, Item.DEWDROP to 35, Item.EMBER_VIAL to 30, count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    val barrowDowns = Chapter(
        number = 6,
        title = "Barrow Downs",
        subtitle = "Where old kings sleep under the hills",
        theme = WordTheme.THE_BODY,
        battles = listOf(
            EnemyDef(
                id = "barrow_shade", name = "Barrow Shade", maxHp = 55, look = EnemyLook.BARROW_SHADE,
                pattern = listOf(Thorn(2, 6), Siphon(12), Daze(9)),
                blurb = "A chill in the shape of a person, drifting between the stones.",
                drops = drops(Item.CLARITY_SALT to 30, Item.DEWDROP to 40, Item.LANTERN_OIL to 30),
            ),
            EnemyDef(
                id = "tomb_beetle", name = "Tomb Beetle", maxHp = 66, look = EnemyLook.TOMB_BEETLE,
                pattern = listOf(Harden(2), Strike(13, 16), Strike(11, 14)),
                blurb = "Its shell turns short words aside. Spell long ones.",
                drops = drops(Item.EMBER_VIAL to 40, Item.DEWDROP to 35, Item.STARSEED to 25),
            ),
            EnemyDef(
                id = "thornback_badger", name = "Thornback Badger", maxHp = 66, look = EnemyLook.THORNBACK,
                pattern = listOf(Thorn(2, 5), Strike(10, 13), Strike(9, 10)),
                blurb = "It digs through barrows and doesn't like company.",
                drops = drops(Item.DEWDROP to 45, Item.LANTERN_OIL to 30, Item.CLARITY_SALT to 25),
            ),
            EnemyDef(
                id = "barrow_brock", name = "The Barrow Brock", maxHp = 90, look = EnemyLook.THORNBACK,
                pattern = listOf(Strike(9, 11), Thorn(2, 5), Strike(10, 12), Daze(7)),
                blurb = "A badger as big as a barrow mound. The longer you stay, the angrier it gets.",
                drops = drops(Item.DEWDROP to 35, Item.CLARITY_SALT to 35, Item.STARSEED to 30),
                role = Role.ELITE,
                traits = Traits(enrageTurn = 6),
            ),
            EnemyDef(
                id = "barrowwight", name = "The Barrowwight", maxHp = 140, look = EnemyLook.BARROWWIGHT,
                pattern = listOf(Daze(8), Harden(2), Siphon(10), Thorn(2, 5), Strike(11, 14), Lure(5)),
                blurb = "A king who would not stay buried, crowned in old frost.",
                drops = drops(Item.DEWDROP to 35, Item.CLARITY_SALT to 35, Item.STARSEED to 30, count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    /**
     * The set piece: a companion trial. Wick never hurts Wren; it snuffs celestial tiles and lays hazards, and flies off
     * after eight turns. Beating it in time recruits it as a familiar. Its health is about two-thirds of what the
     * reference player deals in eight turns: the balance bot (BalanceReport) catches it about 85% of the time.
     */
    val lighthouse = Chapter(
        number = 7,
        title = "The Lighthouse",
        subtitle = "Where one small light refuses to go out",
        theme = WordTheme.SKY_AND_SHORE,
        setPiece = true,
        battles = listOf(
            EnemyDef(
                id = "wick", name = "Wick", maxHp = 115, look = EnemyLook.WICK,
                pattern = listOf(Snuff(2), Shadow(1, 0), Hollow(2, 0), Snuff(1), Drift(2, 0), Root(2, 2, 0), Snuff(2), Shadow(1, 0)),
                blurb = "The lighthouse's last flame, a moth that flits from lamp to lamp. Catch it within eight turns and it might stay.",
                drops = drops(Item.STARSEED to 40, Item.LANTERN_OIL to 30, Item.CLARITY_SALT to 30, count = 2),
                role = Role.BOSS,
                traits = Traits(escapeTurn = 8),
                companion = true,
            ),
        ),
    )

    val owleryWood = Chapter(
        number = 8,
        title = "Owlery Wood",
        subtitle = "Where a thousand eyes watch from the branches",
        theme = WordTheme.CREATURES,
        battles = listOf(
            EnemyDef(
                id = "night_owlet", name = "Night Owlet", maxHp = 49, look = EnemyLook.NIGHT_OWLET,
                pattern = listOf(Shadow(1, 6), Flurry(2, 8, 10), Strike(13, 16)),
                blurb = "Small, silent and everywhere at once. The tide can't move it.",
                drops = drops(Item.DEWDROP to 40, Item.LANTERN_OIL to 35, Item.STARSEED to 25),
                traits = Traits(moonProof = true),
            ),
            EnemyDef(
                id = "hedgerow_badger", name = "Hedgerow Badger", maxHp = 74, look = EnemyLook.THORNBACK,
                pattern = listOf(Thorn(2, 5), Strike(12, 15), Strike(11, 12)),
                blurb = "A thornback that moved to the woods and only got bigger.",
                drops = drops(Item.DEWDROP to 45, Item.CLARITY_SALT to 25, Item.EMBER_VIAL to 30),
            ),
            EnemyDef(
                id = "mossling", name = "Mossling", maxHp = 53, look = EnemyLook.REEDLING,
                pattern = listOf(Root(2, 2, 7), Strike(13, 17), Strike(16, 19)),
                blurb = "A reedling that wandered into the woods and grew a coat of moss.",
                drops = drops(Item.LANTERN_OIL to 40, Item.DEWDROP to 40, Item.STARSEED to 20),
            ),
            EnemyDef(
                id = "old_hoot", name = "Old Hoot", maxHp = 101, look = EnemyLook.NIGHT_OWLET,
                pattern = listOf(Shadow(2, 4), Flurry(3, 4, 6), Daze(8), Strike(13, 16)),
                blurb = "The eldest owlet of the wood. It has seen every word before.",
                drops = drops(Item.STARSEED to 35, Item.DEWDROP to 35, Item.CLARITY_SALT to 30),
                role = Role.ELITE,
                traits = Traits(moonProof = true),
            ),
            EnemyDef(
                id = "moonhorn", name = "Moonhorn", maxHp = 158, look = EnemyLook.MOONHORN,
                pattern = listOf(Shadow(1, 4), Strike(11, 13), Flurry(3, 4, 5), Strike(11, 13), Drift(2, 4)),
                blurb = "A great owl crowned with two crescent moons. No tide can move it.",
                drops = drops(Item.DEWDROP to 35, Item.STARSEED to 35, Item.LANTERN_OIL to 30, count = 2),
                role = Role.BOSS,
                traits = Traits(moonProof = true),
            ),
        ),
    )

    val whisperingGorge = Chapter(
        number = 9,
        title = "Whispering Gorge",
        subtitle = "Where every word comes back twice",
        theme = WordTheme.SPEAKING,
        battles = listOf(
            EnemyDef(
                id = "gorge_echo", name = "Gorge Echo", maxHp = 65, look = EnemyLook.GORGE_ECHO,
                pattern = listOf(Strike(5, 7), Daze(4), Strike(6, 7)),
                blurb = "A stone face in the cliff that repeats whatever it hears, harder.",
                drops = drops(Item.CLARITY_SALT to 35, Item.DEWDROP to 40, Item.EMBER_VIAL to 25),
                traits = Traits(echoPct = 19),
            ),
            EnemyDef(
                id = "gorge_shade", name = "Gorge Shade", maxHp = 65, look = EnemyLook.BARROW_SHADE,
                pattern = listOf(Thorn(2, 6), Siphon(13), Shadow(1, 6)),
                blurb = "A chill that followed the river down from the barrows.",
                drops = drops(Item.DEWDROP to 40, Item.LANTERN_OIL to 35, Item.CLARITY_SALT to 25),
            ),
            EnemyDef(
                id = "gate_sentinel", name = "Gate Sentinel", maxHp = 78, look = EnemyLook.GATE_SENTINEL,
                pattern = listOf(Harden(2), WindUp, Strike(17, 22)),
                blurb = "A stone guard on the road to the gate. Slow to swing, hard to scratch.",
                drops = drops(Item.EMBER_VIAL to 40, Item.DEWDROP to 35, Item.STARSEED to 25),
            ),
            EnemyDef(
                id = "long_echo", name = "The Long Echo", maxHp = 107, look = EnemyLook.GORGE_ECHO,
                pattern = listOf(Strike(6, 7), Daze(4), Strike(6, 8), Mend(8)),
                blurb = "The oldest voice in the gorge. It never stops talking, and it never forgets.",
                drops = drops(Item.CLARITY_SALT to 35, Item.STARSEED to 35, Item.DEWDROP to 30),
                role = Role.ELITE,
                traits = Traits(echoPct = 25, regrowth = 2),
            ),
            EnemyDef(
                id = "gorge_choir", name = "The Gorge Choir", maxHp = 166, look = EnemyLook.GORGE_CHOIR,
                pattern = listOf(Daze(4), Flurry(3, 2, 4), Shadow(1, 3), Strike(6, 8), Drift(2, 3), Siphon(6)),
                blurb = "Three voices carved into one cliff, singing every word you say right back at you.",
                drops = drops(Item.CLARITY_SALT to 35, Item.DEWDROP to 35, Item.EMBER_VIAL to 30, count = 2),
                role = Role.BOSS,
                traits = Traits(echoPct = 20),
            ),
        ),
    )

    val duskGate = Chapter(
        number = 10,
        title = "The Dusk Gate",
        subtitle = "Where the evening ends and the night begins",
        theme = WordTheme.TIME,
        battles = listOf(
            EnemyDef(
                id = "gate_warder", name = "Gate Warder", maxHp = 82, look = EnemyLook.GATE_SENTINEL,
                pattern = listOf(Strike(13, 16), Harden(2), WindUp, Strike(11, 14)),
                blurb = "The sentinels grow taller the closer you get to the gate.",
                drops = drops(Item.DEWDROP to 40, Item.EMBER_VIAL to 35, Item.STARSEED to 25),
            ),
            EnemyDef(
                id = "dusk_wraith", name = "Dusk Wraith", maxHp = 69, look = EnemyLook.WAX_WRAITH,
                pattern = listOf(Drift(2, 6), Siphon(14), Daze(10)),
                blurb = "The last candle of the evening, guttering. Fire words make it run.",
                drops = drops(Item.CLARITY_SALT to 35, Item.LANTERN_OIL to 35, Item.DEWDROP to 30),
                weakness = WordTheme.WEATHER_AND_FIRE,
            ),
            EnemyDef(
                id = "iron_beetle", name = "Iron Beetle", maxHp = 82, look = EnemyLook.TOMB_BEETLE,
                pattern = listOf(Harden(2), Strike(14, 17), Strike(13, 16)),
                blurb = "A tomb beetle that crawled out of the barrows and into the gate's iron.",
                drops = drops(Item.EMBER_VIAL to 40, Item.DEWDROP to 35, Item.STARSEED to 25),
            ),
            EnemyDef(
                id = "gatekeeper", name = "The Gatekeeper", maxHp = 113, look = EnemyLook.GATE_SENTINEL,
                pattern = listOf(Strike(10, 12), WindUp, Strike(11, 13), Root(2, 2, 4)),
                blurb = "The last sentinel before the gate. Only long words get through its armor.",
                drops = drops(Item.STARSEED to 35, Item.EMBER_VIAL to 35, Item.DEWDROP to 30),
                role = Role.ELITE,
                traits = Traits(thickHide = 5),
            ),
            EnemyDef(
                id = "dusk_warden", name = "The Dusk Warden", maxHp = 225, look = EnemyLook.DUSK_WARDEN,
                pattern = listOf(Strike(12, 14), Shadow(1, 5), Siphon(9), WindUp, Strike(10, 13)),
                blurb = "Keeper of the gate between evening and night. At half its strength, it shows its true face.",
                drops = drops(Item.DEWDROP to 35, Item.CLARITY_SALT to 35, Item.STARSEED to 30, count = 2),
                role = Role.FINALE,
                phases = listOf(
                    EnemyPhase(
                        atPct = 50,
                        pattern = listOf(Daze(7), Flurry(3, 5, 6), Harden(2), Strike(13, 15), Scorch(6), Root(2, 2, 5)),
                        traits = Traits(thickHide = 4),
                        line = "The sun is gone, little scribe. Now you face the night itself.",
                    ),
                ),
            ),
        ),
    )

    val actOne: List<Chapter> = listOf(saltmarsh, lanternfair, oldMillRoad, emberHeath, barrowDowns, lighthouse, owleryWood, whisperingGorge, duskGate)
}
