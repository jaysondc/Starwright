package com.starwright.game.logic

import com.starwright.game.logic.EnemyMove.Venom
import com.starwright.game.logic.EnemyMove.Wound
import com.starwright.game.logic.EnemyMove.Babble
import com.starwright.game.logic.EnemyMove.Barbs
import com.starwright.game.logic.EnemyMove.Blight
import com.starwright.game.logic.EnemyMove.Brace
import com.starwright.game.logic.EnemyMove.Daze
import com.starwright.game.logic.EnemyMove.Drift
import com.starwright.game.logic.EnemyMove.Flurry
import com.starwright.game.logic.EnemyMove.Harden
import com.starwright.game.logic.EnemyMove.Hollow
import com.starwright.game.logic.EnemyMove.Mend
import com.starwright.game.logic.EnemyMove.Mute
import com.starwright.game.logic.EnemyMove.Pilfer
import com.starwright.game.logic.EnemyMove.Root
import com.starwright.game.logic.EnemyMove.Freeze
import com.starwright.game.logic.EnemyMove.Lure
import com.starwright.game.logic.EnemyMove.Rime
import com.starwright.game.logic.EnemyMove.Shadow
import com.starwright.game.logic.EnemyMove.Siphon
import com.starwright.game.logic.EnemyMove.Snuff
import com.starwright.game.logic.EnemyMove.Strike
import com.starwright.game.logic.EnemyMove.Thorn
import com.starwright.game.logic.EnemyMove.WindUp

/**
 * Act II, Midnight: chapters 11–20. Numbers follow docs/EXPANSION.md §3b like Act I (regulars about 2.75 × the
 * chapter's reference damage by kind, elites 4.5×, bosses 7×, the finale 9×). Hits are a little softer than the curve,
 * as in Act I, because the new moves (Mute, Blight, Rime, Barbs, Babble, star theft) carry the pressure.
 */
object ActTwo {

    private fun drops(vararg weights: Pair<Item, Int>, count: Int = 1) = DropTable(weights.toList(), count)

    val deepwood = Chapter(
        number = 11,
        title = "The Deepwood",
        subtitle = "Where the trees walk when no one is looking",
        act = Act.MIDNIGHT,
        theme = WordTheme.MOVING,
        battles = listOf(
            EnemyDef(
                id = "hush_bat", name = "Hush Bat", maxHp = 58, look = EnemyLook.HUSH_BAT,
                pattern = listOf(Flurry(2, 10, 12), Mute(2, 7), Strike(17, 22)),
                blurb = "It flies without a sound, and it wants you quiet too.",
                drops = drops(Item.DEWDROP to 40, Item.CLARITY_SALT to 30, Item.EMBER_VIAL to 30),
            ),
            EnemyDef(
                id = "night_heron", name = "Night Heron", maxHp = 72, look = EnemyLook.NIGHT_HERON,
                pattern = listOf(Drift(2, 8), Strike(16, 19), Siphon(14)),
                blurb = "A grey heron that fishes for words in black water. It spears whatever floats up.",
                drops = drops(Item.LANTERN_OIL to 40, Item.DEWDROP to 35, Item.STARSEED to 25),
            ),
            EnemyDef(
                id = "bramble_knight", name = "Bramble Knight", maxHp = 87, look = EnemyLook.BRAMBLE_KNIGHT,
                pattern = listOf(Thorn(2, 6), Strike(13, 16), Brace(5), Strike(15, 16)),
                blurb = "A suit of armor grown out of briars. Something inside still remembers its oath.",
                drops = drops(Item.DEWDROP to 40, Item.EMBER_VIAL to 35, Item.STARSEED to 25),
            ),
            EnemyDef(
                id = "hush_matron", name = "The Hush Matron", maxHp = 118, look = EnemyLook.HUSH_BAT,
                pattern = listOf(Mute(3, 7), Flurry(3, 7, 9), Strike(16, 18), Shadow(1, 7)),
                blurb = "Mother of every bat in the Deepwood. Her silence is very loud.",
                drops = drops(Item.CLARITY_SALT to 35, Item.DEWDROP to 35, Item.STARSEED to 30),
                role = Role.ELITE,
            ),
            EnemyDef(
                id = "antlered_hush", name = "The Antlered Hush", maxHp = 184, look = EnemyLook.ANTLERED_HUSH,
                pattern = listOf(Mute(2, 7), Strike(14, 16), Root(2, 2, 6), WindUp, Strike(13, 15), Shadow(1, 6)),
                blurb = "A stag of moss and moonlight. Where it walks, the whole wood holds its breath.",
                drops = drops(Item.CLARITY_SALT to 35, Item.DEWDROP to 35, Item.LANTERN_OIL to 30, count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    val glowcapHollows = Chapter(
        number = 12,
        title = "Glowcap Hollows",
        subtitle = "Where the mushrooms glow and the ground breathes",
        act = Act.MIDNIGHT,
        theme = WordTheme.MATTER,
        battles = listOf(
            EnemyDef(
                id = "glowcap_shambler", name = "Glowcap Shambler", maxHp = 64, look = EnemyLook.GLOWCAP,
                pattern = listOf(Shadow(1, 7), Strike(20, 24), Strike(17, 22)),
                blurb = "A walking heap of glowing mushrooms. Its spores get into everything.",
                drops = drops(Item.LANTERN_OIL to 45, Item.DEWDROP to 35, Item.CLARITY_SALT to 20),
            ),
            EnemyDef(
                id = "spore_bat", name = "Spore Bat", maxHp = 60, look = EnemyLook.HUSH_BAT,
                pattern = listOf(Flurry(2, 10, 14), Blight(1, 10), Mute(2, 8)),
                blurb = "A hush bat that roosted in the glowcaps too long. Now it sneezes spores.",
                drops = drops(Item.LANTERN_OIL to 40, Item.CLARITY_SALT to 30, Item.DEWDROP to 30),
            ),
            EnemyDef(
                id = "mine_wight", name = "Mine Wight", maxHp = 76, look = EnemyLook.MINE_WIGHT,
                pattern = listOf(Siphon(11), Hollow(2, 6), Strike(12, 15)),
                blurb = "A miner's ghost with a lamp that gives no light. It drinks the warmth out of you.",
                drops = drops(Item.DEWDROP to 40, Item.LANTERN_OIL to 35, Item.STARSEED to 25),
            ),
            EnemyDef(
                id = "glowcap_herald", name = "The Glowcap Herald", maxHp = 124, look = EnemyLook.GLOWCAP,
                pattern = listOf(Blight(1, 6), Strike(14, 17), Mend(10), Strike(16, 18)),
                blurb = "The tallest glowcap in the hollows, trumpeting spores to wake the rest.",
                drops = drops(Item.LANTERN_OIL to 40, Item.STARSEED to 30, Item.DEWDROP to 30),
                role = Role.ELITE,
            ),
            EnemyDef(
                id = "mycelial_crown", name = "The Mycelial Crown", maxHp = 187, look = EnemyLook.MYCELIAL_CROWN,
                pattern = listOf(Blight(2, 9), Strike(14, 17), Venom(4, 3, 8), Siphon(14), Shadow(1, 7), Strike(15, 17)),
                blurb = "A crown of mushrooms on a body of threads that runs under the whole hollows. Use the blight before it spreads.",
                drops = drops(Item.LANTERN_OIL to 35, Item.DEWDROP to 35, Item.CLARITY_SALT to 30, count = 2),
                role = Role.BOSS,
                traits = Traits(regrowth = 3),
            ),
        ),
    )

    val frostFen = Chapter(
        number = 13,
        title = "The Frost Fen",
        subtitle = "Where the water froze in the middle of a word",
        act = Act.MIDNIGHT,
        theme = WordTheme.CHANGE,
        battles = listOf(
            EnemyDef(
                id = "frost_lynx", name = "Frost Lynx", maxHp = 63, look = EnemyLook.FROST_LYNX,
                pattern = listOf(Flurry(2, 10, 13), Rime(2, 10), Strike(19, 23)),
                blurb = "A white cat with ice in its whiskers. It breathes on your letters to watch them crack.",
                drops = drops(Item.DEWDROP to 40, Item.QUIET_BELL to 15, Item.LANTERN_OIL to 25, Item.EMBER_VIAL to 20),
            ),
            EnemyDef(
                id = "rimeling", name = "Rimeling", maxHp = 67, look = EnemyLook.RIMELING,
                pattern = listOf(Rime(2, 12), Strike(23, 27), Hollow(2, 14)),
                blurb = "A little frost spirit that skates the fen and leaves ice on every letter it likes.",
                drops = drops(Item.LANTERN_OIL to 40, Item.DEWDROP to 40, Item.STARSEED to 20),
            ),
            EnemyDef(
                id = "fen_heron", name = "Fen Heron", maxHp = 79, look = EnemyLook.NIGHT_HERON,
                pattern = listOf(Freeze(1, 7), Siphon(13), Strike(15, 17)),
                blurb = "A night heron gone white with frost, still fishing through the ice.",
                drops = drops(Item.DEWDROP to 40, Item.QUIET_BELL to 15, Item.LANTERN_OIL to 25, Item.CLARITY_SALT to 20),
            ),
            EnemyDef(
                id = "hoarfang", name = "Hoarfang", maxHp = 129, look = EnemyLook.FROST_LYNX,
                pattern = listOf(Flurry(2, 8, 10), Rime(2, 9), WindUp, Strike(14, 17)),
                blurb = "The fen's oldest lynx. Nothing hurries it, and nothing makes it skip a step.",
                drops = drops(Item.STARSEED to 35, Item.DEWDROP to 35, Item.LANTERN_OIL to 30),
                role = Role.ELITE,
                traits = Traits(steadfast = true),
            ),
            EnemyDef(
                id = "rime_widow", name = "The Rime Widow", maxHp = 202, look = EnemyLook.RIME_WIDOW,
                pattern = listOf(Rime(2, 8), Strike(15, 18), Mute(2, 8), Flurry(2, 8, 10), Freeze(1, 10), Siphon(13)),
                blurb = "A spider of ice who spins her frost across your letters.",
                drops = drops(Item.QUIET_BELL to 30, Item.LANTERN_OIL to 35, Item.DEWDROP to 35, count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    val sunkenBellhall = Chapter(
        number = 14,
        title = "Sunken Bellhall",
        subtitle = "Where the bells still ring under the water",
        act = Act.MIDNIGHT,
        theme = WordTheme.SENSES,
        battles = listOf(
            EnemyDef(
                id = "drowned_bellringer", name = "Drowned Bellringer", maxHp = 83, look = EnemyLook.BELLRINGER,
                pattern = listOf(Mute(2, 10), Strike(23, 26), Drift(2, 10)),
                blurb = "A ringer who went down with the bell tower and never stopped ringing.",
                drops = drops(Item.CLARITY_SALT to 35, Item.DEWDROP to 40, Item.QUIET_BELL to 25),
            ),
            EnemyDef(
                id = "lamp_eater_eel", name = "Lamp-eater Eel", maxHp = 66, look = EnemyLook.EEL,
                pattern = listOf(Flurry(2, 11, 12), Snuff(1, 11), Strike(20, 24)),
                blurb = "It swallows light whole. Keep your stars close.",
                drops = drops(Item.STARSEED to 35, Item.DEWDROP to 40, Item.EMBER_VIAL to 25),
            ),
            EnemyDef(
                id = "silt_rimeling", name = "Silt Rimeling", maxHp = 70, look = EnemyLook.RIMELING,
                pattern = listOf(Rime(2, 12), Strike(21, 25), Strike(19, 22)),
                blurb = "A rimeling that sank into the bellhall and grew a coat of silt.",
                drops = drops(Item.LANTERN_OIL to 40, Item.DEWDROP to 35, Item.QUIET_BELL to 25),
            ),
            EnemyDef(
                id = "deep_ringer", name = "The Deep Ringer", maxHp = 135, look = EnemyLook.BELLRINGER,
                pattern = listOf(Mute(3, 10), Brace(6), Strike(24, 28), Drift(2, 13)),
                blurb = "The head ringer. Its bell is so loud it drowns out everything you try to do.",
                drops = drops(Item.CLARITY_SALT to 35, Item.QUIET_BELL to 30, Item.STARSEED to 35),
                role = Role.ELITE,
            ),
            EnemyDef(
                id = "bell_below", name = "The Bell Below", maxHp = 193, look = EnemyLook.BELL_BELOW,
                pattern = listOf(Strike(16, 19), Drift(2, 11), Mute(2, 10), Strike(18, 21), Siphon(16)),
                blurb = "A great bell at the bottom of the hall. At high tide it's armored in water; at low tide it rings hollow.",
                drops = drops(Item.DEWDROP to 35, Item.QUIET_BELL to 30, Item.CLARITY_SALT to 35, count = 2),
                role = Role.BOSS,
                traits = Traits(tideRhythm = true),
            ),
        ),
    )

    val thicket = Chapter(
        number = 15,
        title = "Thicket of Thorns",
        subtitle = "Where every path has a price",
        act = Act.MIDNIGHT,
        theme = WordTheme.TOUCH,
        battles = listOf(
            EnemyDef(
                id = "briar_knight", name = "Briar Knight", maxHp = 103, look = EnemyLook.BRAMBLE_KNIGHT,
                pattern = listOf(Barbs(4), Strike(16, 19), Thorn(2, 7), Strike(15, 18)),
                blurb = "A bramble knight from the heart of the thicket. Touch it and it bites back.",
                drops = drops(Item.DEWDROP to 45, Item.EMBER_VIAL to 30, Item.QUIET_BELL to 25),
            ),
            EnemyDef(
                id = "thorn_sow", name = "Thorn Sow", maxHp = 100, look = EnemyLook.THORN_SOW,
                pattern = listOf(WindUp, Strike(15, 18), Thorn(2, 6)),
                blurb = "A sow the size of a cart with a back full of briars. It stares a long time, then charges.",
                drops = drops(Item.DEWDROP to 40, Item.QUIET_BELL to 25, Item.LANTERN_OIL to 35),
            ),
            EnemyDef(
                id = "briar_shambler", name = "Briar Shambler", maxHp = 73, look = EnemyLook.GLOWCAP,
                pattern = listOf(Blight(1, 10), Strike(23, 26), Barbs(4, 8)),
                blurb = "A glowcap shambler that wandered into the briars and came out spiked.",
                drops = drops(Item.LANTERN_OIL to 40, Item.DEWDROP to 35, Item.STARSEED to 25),
            ),
            EnemyDef(
                id = "sir_thistle", name = "Sir Thistle", maxHp = 141, look = EnemyLook.BRAMBLE_KNIGHT,
                pattern = listOf(Barbs(6), Strike(19, 22), Brace(6), Thorn(2, 10)),
                blurb = "The thicket's last true knight. His armor bites anyone who strikes it.",
                drops = drops(Item.DEWDROP to 35, Item.STARSEED to 35, Item.QUIET_BELL to 30),
                role = Role.ELITE,
            ),
            EnemyDef(
                id = "briar_duke", name = "The Briar Duke", maxHp = 219, look = EnemyLook.BRIAR_DUKE,
                pattern = listOf(Barbs(4, 9), Strike(17, 19), Thorn(2, 10), Wound(4, 3, 9), Barbs(5, 6), Strike(17, 21)),
                blurb = "Lord of the thicket, robed in rose-briars. Every word you throw at him costs you a little blood.",
                drops = drops(Item.DEWDROP to 40, Item.QUIET_BELL to 30, Item.LANTERN_OIL to 30, count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    val mothCathedral = Chapter(
        number = 16,
        title = "Moth Cathedral",
        subtitle = "Where the moths pray to a candle that went out",
        act = Act.MIDNIGHT,
        theme = WordTheme.FEELINGS,
        battles = listOf(
            EnemyDef(
                id = "moth_acolyte", name = "Moth Acolyte", maxHp = 90, look = EnemyLook.MOTH_ACOLYTE,
                pattern = listOf(Shadow(1, 10), Mend(8), Strike(24, 28)),
                blurb = "A moth in a hooded robe, humming hymns. It won't hear a word of action.",
                drops = drops(Item.LANTERN_OIL to 40, Item.DEWDROP to 35, Item.CLARITY_SALT to 25),
                traits = Traits(deafTo = WordType.VERB),
            ),
            EnemyDef(
                id = "belfry_bat", name = "Belfry Bat", maxHp = 71, look = EnemyLook.HUSH_BAT,
                pattern = listOf(Flurry(2, 12, 14), Mute(2, 10), Strike(22, 26)),
                blurb = "A hush bat that roosts in the cathedral's bell tower. It hates the noise you make.",
                drops = drops(Item.CLARITY_SALT to 35, Item.DEWDROP to 40, Item.EMBER_VIAL to 25),
            ),
            EnemyDef(
                id = "spire_gargoyle", name = "Spire Gargoyle", maxHp = 107, look = EnemyLook.SPIRE_GARGOYLE,
                pattern = listOf(Harden(2), Strike(19, 22), WindUp, Strike(19, 22)),
                blurb = "A stone watcher on the cathedral roof. It has no ear for names.",
                drops = drops(Item.EMBER_VIAL to 40, Item.DEWDROP to 35, Item.QUIET_BELL to 25),
                traits = Traits(deafTo = WordType.NOUN),
            ),
            EnemyDef(
                id = "censer_moth", name = "The Censer Moth", maxHp = 146, look = EnemyLook.MOTH_ACOLYTE,
                pattern = listOf(Shadow(1, 10), Mend(10), Strike(19, 22), Siphon(18)),
                blurb = "It swings a censer of grey smoke and mends itself with every prayer.",
                drops = drops(Item.LANTERN_OIL to 35, Item.STARSEED to 35, Item.CLARITY_SALT to 30),
                role = Role.ELITE,
                traits = Traits(deafTo = WordType.VERB),
            ),
            EnemyDef(
                id = "moth_abbess", name = "The Moth Abbess", maxHp = 227, look = EnemyLook.MOTH_ABBESS,
                pattern = listOf(Shadow(1, 8), Strike(18, 21), Venom(4, 3, 9), Mute(2, 10), Daze(13), Strike(18, 21)),
                blurb = "Keeper of the cold candle. She hears feelings, but not a single deed.",
                drops = drops(Item.CLARITY_SALT to 35, Item.LANTERN_OIL to 30, Item.DEWDROP to 35, count = 2),
                role = Role.BOSS,
                traits = Traits(deafTo = WordType.VERB),
            ),
        ),
    )

    /**
     * The set piece: a sequence boss. Five rooks share one health bar in five equal parts, and each rook that takes the
     * floor fights in its own way (a different deafness, then hide, then the Speaker with two traits). Damage past one
     * rook carries on to the next, and Wren isn't healed between them. Its health is about what the reference player
     * deals in ten turns; the rooks hit softer than a chapter's regulars to make up for the length.
     */
    val rookery = Chapter(
        number = 17,
        title = "The Rookery",
        subtitle = "Where the rooks hold court over the stolen stars",
        act = Act.MIDNIGHT,
        theme = WordTheme.SPEAKING,
        setPiece = true,
        battles = listOf(
            EnemyDef(
                id = "rook_parliament", name = "The Rook Parliament", maxHp = 320, look = EnemyLook.ROOK_PARLIAMENT,
                pattern = listOf(Strike(14, 16), Shadow(2, 9)),
                blurb = "Five rooks on one long perch, keeping a clockwork owlet as their gavel. Each takes the floor in turn.",
                drops = drops(Item.QUIET_BELL to 35, Item.STARSEED to 35, Item.CLARITY_SALT to 30, count = 2),
                role = Role.BOSS,
                traits = Traits(deafTo = WordType.NOUN),
                phases = listOf(
                    EnemyPhase(80, listOf(Flurry(2, 8, 10), Pilfer(10)), Traits(deafTo = WordType.VERB), "Next speaker! And this one has no ear for verbs."),
                    EnemyPhase(60, listOf(Strike(16, 19), Mute(2, 10)), Traits(deafTo = WordType.ADJECTIVE), "Order! Order! The third rook won't hear a single adjective."),
                    EnemyPhase(40, listOf(Brace(9), Strike(18, 21)), Traits(thickHide = 5), "The fourth rook puffs up its feathers. Short words won't get through."),
                    EnemyPhase(20, listOf(Daze(13), Strike(18, 21), Shadow(2, 11)), Traits(deafTo = WordType.NOUN, regrowth = 2), "The Speaker rises. It hears no names, and it mends as it talks."),
                ),
            ),
        ),
    )

    val weepingMines = Chapter(
        number = 18,
        title = "The Weeping Mines",
        subtitle = "Where the walls weep rust and the carts roll on their own",
        act = Act.MIDNIGHT,
        theme = WordTheme.MAKING,
        battles = listOf(
            EnemyDef(
                id = "deep_wight", name = "Deep Wight", maxHp = 96, look = EnemyLook.MINE_WIGHT,
                pattern = listOf(Pilfer(8, stars = 1), Siphon(15), Strike(16, 18)),
                blurb = "A mine wight from the lowest seam. It collects anything that shines, stars included.",
                drops = drops(Item.STARSEED to 40, Item.DEWDROP to 35, Item.LANTERN_OIL to 25),
            ),
            EnemyDef(
                id = "mine_rook", name = "Mine Rook", maxHp = 77, look = EnemyLook.ROOK,
                pattern = listOf(Flurry(2, 13, 14), Pilfer(0, stars = 1), Strike(24, 28)),
                blurb = "A rook that left the parliament for the mines, where the shiny things are.",
                drops = drops(Item.STARSEED to 35, Item.QUIET_BELL to 25, Item.DEWDROP to 40),
            ),
            EnemyDef(
                id = "pit_eel", name = "Pit Eel", maxHp = 78, look = EnemyLook.EEL,
                pattern = listOf(Snuff(1, 12), Flurry(2, 12, 16), Strike(23, 26)),
                blurb = "A lamp-eater that swam up the flooded shafts. It's still hungry.",
                drops = drops(Item.STARSEED to 35, Item.DEWDROP to 40, Item.EMBER_VIAL to 25),
            ),
            EnemyDef(
                id = "ore_wight", name = "The Ore Wight", maxHp = 157, look = EnemyLook.MINE_WIGHT,
                pattern = listOf(Pilfer(8, stars = 2), Strike(17, 20), Hollow(2, 8), Siphon(16)),
                blurb = "A wight in a crust of iron ore. Only long words crack it.",
                drops = drops(Item.STARSEED to 40, Item.QUIET_BELL to 30, Item.DEWDROP to 30),
                role = Role.ELITE,
                traits = Traits(thickHide = 5),
            ),
            EnemyDef(
                id = "foreman_of_rust", name = "The Foreman of Rust", maxHp = 245, look = EnemyLook.FOREMAN,
                pattern = listOf(Pilfer(8, stars = 2), WindUp, Strike(17, 19), Root(2, 2, 8), Brace(6), Flurry(2, 9, 12)),
                blurb = "He runs the mines and keeps every stolen star in his strongbox. Beat him and they're yours again.",
                drops = drops(Item.STARSEED to 35, Item.DEWDROP to 35, Item.QUIET_BELL to 30, count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    val starlessLake = Chapter(
        number = 19,
        title = "The Starless Lake",
        subtitle = "Where the stars sank and the water kept them",
        act = Act.MIDNIGHT,
        theme = WordTheme.PLACES,
        battles = listOf(
            EnemyDef(
                id = "still_water", name = "Still Water", maxHp = 100, look = EnemyLook.STILL_WATER,
                pattern = listOf(Babble(2, 8), Siphon(16), Strike(16, 18)),
                blurb = "A pool that stood up. It murmurs, and your letters forget what they were.",
                drops = drops(Item.LANTERN_OIL to 35, Item.DEWDROP to 40, Item.CLARITY_SALT to 25),
            ),
            EnemyDef(
                id = "lake_eel", name = "Lake Eel", maxHp = 80, look = EnemyLook.EEL,
                pattern = listOf(Flurry(2, 13, 16), Snuff(1, 13), Strike(26, 30)),
                blurb = "The biggest lamp-eater in the lake. Its belly glows with swallowed stars.",
                drops = drops(Item.STARSEED to 40, Item.DEWDROP to 35, Item.EMBER_VIAL to 25),
            ),
            EnemyDef(
                id = "lake_heron", name = "Lake Heron", maxHp = 100, look = EnemyLook.NIGHT_HERON,
                pattern = listOf(Drift(2, 13), Babble(2, 10), Strike(24, 28)),
                blurb = "A heron that wades the starless shallows, stirring the letters as it goes.",
                drops = drops(Item.LANTERN_OIL to 40, Item.DEWDROP to 35, Item.QUIET_BELL to 25),
            ),
            EnemyDef(
                id = "undertow", name = "The Undertow", maxHp = 163, look = EnemyLook.STILL_WATER,
                pattern = listOf(Siphon(13), Babble(2, 7), Siphon(13), Strike(14, 16)),
                blurb = "The current under the lake, given a shape. It pulls the strength right out of you.",
                drops = drops(Item.DEWDROP to 40, Item.STARSEED to 30, Item.CLARITY_SALT to 30),
                role = Role.ELITE,
            ),
            EnemyDef(
                id = "starless_lake", name = "The Lake That Drinks Stars", maxHp = 254, look = EnemyLook.STARLESS_LAKE,
                pattern = listOf(Snuff(2, 13), Babble(2, 12), Siphon(18), Strike(19, 22), Pilfer(12, stars = 1), Flurry(2, 9, 11)),
                blurb = "The whole lake, rising. Every star that fell tonight is somewhere in its depths.",
                drops = drops(Item.STARSEED to 35, Item.DEWDROP to 35, Item.LANTERN_OIL to 30, count = 2),
                role = Role.BOSS,
            ),
        ),
    )

    val midnightSpire = Chapter(
        number = 20,
        title = "Midnight Spire",
        subtitle = "Where the night stands tallest",
        act = Act.MIDNIGHT,
        theme = WordTheme.SHAPES,
        battles = listOf(
            EnemyDef(
                id = "tower_gargoyle", name = "Tower Gargoyle", maxHp = 124, look = EnemyLook.SPIRE_GARGOYLE,
                pattern = listOf(Harden(2), Strike(16, 18), WindUp, Strike(15, 17)),
                blurb = "The spire's gargoyles are bigger than the cathedral's, and just as deaf to names.",
                drops = drops(Item.EMBER_VIAL to 35, Item.DEWDROP to 35, Item.QUIET_BELL to 30),
                traits = Traits(deafTo = WordType.NOUN),
            ),
            EnemyDef(
                id = "spire_acolyte", name = "Spire Acolyte", maxHp = 103, look = EnemyLook.MOTH_ACOLYTE,
                pattern = listOf(Shadow(1, 13), Mend(10), Daze(16), Strike(26, 30)),
                blurb = "A moth acolyte who climbed the spire to be nearer the dark. It still won't hear a deed.",
                drops = drops(Item.CLARITY_SALT to 35, Item.LANTERN_OIL to 35, Item.DEWDROP to 30),
                traits = Traits(deafTo = WordType.VERB),
            ),
            EnemyDef(
                id = "spire_knight", name = "Spire Knight", maxHp = 124, look = EnemyLook.BRAMBLE_KNIGHT,
                pattern = listOf(Barbs(5), Strike(19, 22), Brace(6), Strike(18, 20)),
                blurb = "A bramble knight sworn to the Night Mother, its briars black as the sky.",
                drops = drops(Item.DEWDROP to 40, Item.QUIET_BELL to 30, Item.STARSEED to 30),
            ),
            EnemyDef(
                id = "spire_warden", name = "The Spire Warden", maxHp = 169, look = EnemyLook.SPIRE_GARGOYLE,
                pattern = listOf(Harden(2), Strike(22, 25), WindUp, Strike(20, 23)),
                blurb = "The gargoyle at the top of the stair. Its stone grows back as fast as you chip it.",
                drops = drops(Item.STARSEED to 35, Item.DEWDROP to 35, Item.QUIET_BELL to 30),
                role = Role.ELITE,
                traits = Traits(regrowth = 3),
            ),
            EnemyDef(
                id = "night_mother", name = "The Night Mother", maxHp = 338, look = EnemyLook.NIGHT_MOTHER,
                pattern = listOf(Mute(2, 12), Strike(20, 23), Blight(2, 12), Siphon(18), Lure(12), Strike(19, 21)),
                blurb = "The midnight itself, wearing a crown of dead stars. She won't hear deeds; at half her strength, she stops hearing names, and her weakness changes with her.",
                drops = drops(Item.DEWDROP to 30, Item.CLARITY_SALT to 30, Item.QUIET_BELL to 25, Item.BLANK_PAGE to 15, count = 2),
                role = Role.FINALE,
                weakness = WordTheme.SKY_AND_SHORE,
                traits = Traits(deafTo = WordType.VERB),
                phases = listOf(
                    EnemyPhase(
                        atPct = 50,
                        pattern = listOf(Babble(2, 12), Flurry(2, 11, 14), Barbs(5, 10), Strike(20, 23), Pilfer(12, stars = 1), Daze(14)),
                        traits = Traits(deafTo = WordType.NOUN),
                        line = "I have heard enough of your names, little scribe. I won't hear another.",
                        weakness = WordTheme.FEELINGS,
                    ),
                ),
            ),
        ),
    )

    val chapters: List<Chapter> = listOf(deepwood, glowcapHollows, frostFen, sunkenBellhall, thicket, mothCathedral, rookery, weepingMines, starlessLake, midnightSpire)
}
