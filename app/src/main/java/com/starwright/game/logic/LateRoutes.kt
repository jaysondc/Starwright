package com.starwright.game.logic

import com.starwright.game.logic.EnemyMove.*

/** Midnight keeps the original opponents and promotes each former elite to the required path. */
object LateRoutes {
    val portraits = setOf(
        "voiceless_hart",
        "spore_queen",
        "glass_mammoth",
        "ninth_bell",
        "rose_knight",
        "pale_cantor",
        "black_magistrate",
        "gilded_burrower",
        "reflection_below",
        "fallen_astrologer",
        "storm_shepherd",
        "thunderhead",
        "thirteenth_hour",
        "astronomer_engine",
        "orchard_pyre",
        "ash_orchardist",
        "white_pursuer",
        "comet_hound_alpha",
        "fractured_saint",
        "falling_star",
        "debt_collector",
        "road_warden",
        "silver_double",
        "hollow_wren",
        "redactor",
        "unwritten",
        "broken_zodiac",
        "star-eater",
        "first_shadow",
        "hollow",
    )

    fun expand(old: Chapter): Chapter {
        val added = Route(old.number).midnight()
        val boss = old.battles.last()
        val path = if (old.setPiece) added else {
            val (first, second, third, middle) = old.battles
            val mid = middle.copy(role = Role.MID_BOSS, maxHp = if (middle.id == "censer_moth") 120 else middle.maxHp)
            listOf(first, added[0], second, mid, added[1], third) + added.drop(2)
        }
        return old.copy(battles = path + boss, expanded = true)
    }

    private class Route(val n: Int) {
        val h = when (n) {
            23 -> 17
            29, 30 -> 21
            else -> 9 + n / 2
        }
        val k = h / 2
        val strike = Strike(h, h + 5)

        fun foe(
            id: String, name: String, look: EnemyLook, role: Role, moves: List<EnemyMove>,
            hint: String = moves.first().explain(), traits: Traits = Traits(), phases: List<EnemyPhase> = emptyList(),
        ): EnemyDef {
            val turns = when (role) {
                Role.REGULAR -> 4
                Role.VETERAN -> 5
                Role.MID_BOSS -> 6
                Role.ELITE -> 7
                Role.BOSS -> 9
                Role.FINALE -> 12
            }
            // Board denial and repeated armor cost extra casts even when the hit itself is small.
            val pacing = when (id) {
                "glass_mammoth", "reflection_below" -> 0.60
                "dark_herald", "ink_rook", "reed_ghost", "orchard_pyre", "redactor" -> 0.68
                "charcoal_elder", "squall_kite", "echo_of_dawn" -> 0.73
                "star-eater" -> 0.66
                "hollow" -> 0.84
                "thunderhead" -> 0.85
                "astronomer_engine", "unwritten" -> 0.96
                "voiceless_hart" -> 0.75
                "ninth_bell", "black_magistrate", "gilded_burrower" -> 0.94
                "thirteenth_hour", "debt_collector" -> 1.17
                "fractured_saint", "white_pursuer" -> 1.06
                "first_shadow", "fallen_astrologer", "ash_orchardist" -> 0.79
                "silver_double" -> 1.12
                "hollow_wren" -> 1.12
                "broken_zodiac" -> 0.95
                else -> if (n <= 20) 0.81 else 0.87
            }
            val hp = (12.5 + 1.25 * n) * turns * pacing
            // Each Dawn route offers a farmable counter, with the rarer control items on harder fights.
            val special = when {
                n <= 20 -> emptyList()
                role == Role.ELITE -> listOf(Item.QUIET_BELL to 3)
                role == Role.BOSS || role == Role.FINALE -> listOf(Item.BLANK_PAGE to 1, Item.QUIET_BELL to 1)
                role == Role.VETERAN || role == Role.MID_BOSS -> listOf(Item.CLARITY_SALT to 3)
                else -> listOf(Item.STARSEED to 2)
            }
            val loot = DropTable(listOf(Item.DEWDROP to 5, Item.EMBER_VIAL to 3, Item.LANTERN_OIL to 2) + special,
                if (role == Role.BOSS || role == Role.FINALE) 2 else 1)
            return EnemyDef(id, name, hp.toInt(), look, moves, hint, loot, role, traits = traits, phases = phases)
        }

        fun chapter(title: String, subtitle: String, theme: WordTheme, encounters: Route.() -> List<EnemyDef>) =
            Chapter(n, title, subtitle, encounters(), Act.BEFORE_DAWN, theme, setPiece = n == 27, expanded = true)

        fun midnight() = when (n) {
            11 -> listOf(
                foe("bark_beetle", "Bark Beetle", EnemyLook.TOMB_BEETLE, Role.REGULAR,
                    listOf(Root(2, 1, h), strike)),
                foe("duskmouse", "Duskmouse", EnemyLook.JACKAL, Role.REGULAR,
                    listOf(Drift(2, h), strike)),
                foe("voiceless_hart", "The Voiceless Hart", EnemyLook.MOONHORN, Role.ELITE,
                    listOf(Mute(2, h), WindUp, Flurry(3, k, k + 2)),
                    "Lantern Oil and Clarity Salt work through Mute. Save protection for the doubled volley after Wind Up."),
            )
            12 -> listOf(
                foe("puffball_imp", "Puffball Imp", EnemyLook.POCKET_IMP, Role.REGULAR,
                    listOf(Blight(1, h), Venom(4, 3, h - 5))),
                foe("cave_slug", "Cave Slug", EnemyLook.LURKER, Role.REGULAR,
                    listOf(strike, Venom(4, 3, h)),
                    "Its venom bites at the start of each turn, and a second dose adds its turns to the first. Oil draws it out."),
                foe("spore_queen", "The Spore Queen", EnemyLook.MYCELIAL_CROWN, Role.ELITE,
                    listOf(Blight(2, h), Brace(4), Venom(5, 3, h - 4)),
                    "On growth turns she braces for 4 plus 4 per remaining Blighted tile. Clear the rot first."),
            )
            13 -> listOf(
                foe("snow_midge", "Snow Midge", EnemyLook.MOTH, Role.REGULAR,
                    listOf(Freeze(2, h), strike)),
                foe("iceback_toad", "Iceback Toad", EnemyLook.MIRE_TOAD, Role.REGULAR,
                    listOf(strike, Harden(1))),
                foe("glass_mammoth", "The Glass Mammoth", EnemyLook.MOONHORN, Role.ELITE,
                    listOf(Rime(3, h), strike, Flurry(2, k, k + 3)),
                    "Ice armor absorbs 8 every word. Use a Rimed tile to pierce it for that word."),
            )
            14 -> listOf(
                foe("bell_crab", "Bell Crab", EnemyLook.THORNBACK, Role.REGULAR,
                    listOf(Hollow(2, h), strike)),
                foe("drowned_chorister", "Drowned Chorister", EnemyLook.BELLRINGER, Role.REGULAR,
                    listOf(Mute(1, h), strike)),
                foe("ninth_bell", "The Ninth Bell", EnemyLook.BELL_BELOW, Role.ELITE,
                    listOf(strike, Brace(14), Drift(4, h)),
                    "Count three beats. The blow comes first, then a guard, then a tide of drifting letters."),
            )
            15 -> listOf(
                foe("needle_finch", "Needle Finch", EnemyLook.NIGHT_OWLET, Role.REGULAR,
                    listOf(Thorn(2, h), Wound(3, 2, h)),
                    "Its beak opens wounds that hurt more every turn. Spell with a shining tile to close one."),
                foe("sap_leech", "Sap Leech", EnemyLook.EEL, Role.REGULAR,
                    listOf(Siphon(h), Wound(5, 3, h - 4))),
                foe("rose_knight", "The Rose Knight", EnemyLook.BRAMBLE_KNIGHT, Role.ELITE,
                    listOf(Wound(5, 3, h), WindUp, strike),
                    "The wound grows every turn it stays open. Close it with a shining tile while the knight winds up."),
            )
            16 -> listOf(
                foe("candle_moth", "Candle Moth", EnemyLook.MOTH, Role.REGULAR,
                    listOf(Scorch(6, h), strike)),
                foe("choir_wisp", "Choir Wisp", EnemyLook.WISP, Role.REGULAR,
                    listOf(Babble(2, h), Scorch(9, h - 4))),
                foe("pale_cantor", "The Pale Cantor", EnemyLook.MOTH_ABBESS, Role.ELITE,
                    listOf(strike, Mute(1, h), strike, Babble(3, h)),
                    "Noun-only words deal half on beat one, verb-only on beat three. Beats two and four are open."),
            )
            17 -> listOf(
                foe("ink_rook", "Ink Rook", EnemyLook.ROOK, Role.REGULAR,
                    listOf(Hex(2, h), strike),
                    "It inks a hex on two letters. Spend one for full power now, and pay for it three turns later."),
                foe("nest_guard", "Nest Guard", EnemyLook.GATE_SENTINEL, Role.REGULAR,
                    listOf(strike, Brace(8))),
                foe("quill_chick", "Quill Chick", EnemyLook.NIGHT_OWLET, Role.REGULAR,
                    listOf(Babble(2, h), strike)),
                foe("black_magistrate", "The Black Magistrate", EnemyLook.ROOK_PARLIAMENT, Role.ELITE,
                    listOf(strike, WindUp, Mute(2, h), strike, WindUp, Hex(2, h), strike, WindUp, Flurry(2, k, k + 2)),
                    "Every third beat brings a doubled verdict. Silence, hexed letters and a double strike take turns."),
            )
            18 -> listOf(
                foe("ore_beetle", "Ore Beetle", EnemyLook.TOMB_BEETLE, Role.REGULAR,
                    listOf(strike, Harden(2))),
                foe("lantern_mole", "Lantern Mole", EnemyLook.POCKET_IMP, Role.REGULAR,
                    listOf(Pilfer(h), Scorch(9, h - 4))),
                foe("gilded_burrower", "The Gilded Burrower", EnemyLook.FOREMAN, Role.ELITE,
                    listOf(Pilfer(h, 2), Brace(6), strike),
                    "Each celestial tile held adds 6 to its next guard. Spend your stars before the theft."),
            )
            19 -> listOf(
                foe("mirror_carp", "Mirror Carp", EnemyLook.EEL, Role.REGULAR,
                    listOf(Reflect(2, 9), Drift(3, h), strike),
                    "Each word that hurts it breaks a mirror pane and returns 9. Two words clear the way, or one finishing blow."),
                foe("reed_ghost", "Reed Ghost", EnemyLook.REEDLING, Role.REGULAR,
                    listOf(Shadow(2, h), Venom(5, 3, h - 5))),
                foe("reflection_below", "The Reflection Below", EnemyLook.STILL_WATER, Role.ELITE,
                    listOf(strike, Shadow(1, h)),
                    "Each shining tile in your word sends 4 extra damage back on the next hit."),
            )
            20 -> listOf(
                foe("midnight_sentry", "Midnight Sentry", EnemyLook.GATE_SENTINEL, Role.REGULAR,
                    listOf(strike, Root(2, 2, h))),
                foe("spire_widow", "Spire Widow", EnemyLook.RIME_WIDOW, Role.REGULAR,
                    listOf(Rime(2, h), Venom(5, 3, h), strike)),
                foe("dark_herald", "Dark Herald", EnemyLook.WAX_WRAITH, Role.REGULAR,
                    listOf(Shadow(3, h), Venom(5, 3, h - 5))),
                foe("fallen_astrologer", "The Fallen Astrologer", EnemyLook.NIGHT_MOTHER, Role.ELITE,
                    listOf(Shadow(3, h), Pilfer(h, 2), WindUp, strike),
                    "Rescue shadowed stars first. Spend them before the theft, then prepare for a doubled hit."),
            )
            else -> error("Unknown Midnight chapter")
        }
    }

    val dawn = listOf(
        Route(21).chapter("The Cloud Stair", "Climb between the thunderclaps", WordTheme.WEATHER) {
            listOf(
                foe("stormkite", "Stormkite", EnemyLook.NIGHT_HERON, Role.REGULAR,
                    listOf(Drift(2, h), strike)),
                foe("cloud_ram", "Cloud Ram", EnemyLook.MOONHORN, Role.REGULAR,
                    listOf(strike, Root(2, 1, h))),
                foe("starling_swarm", "Starling Swarm", EnemyLook.ROOK, Role.REGULAR,
                    listOf(Flurry(3, k, k + 1), Wound(6, 3, h - 4))),
                foe("squall_kite", "Squall Kite", EnemyLook.NIGHT_HERON, Role.MID_BOSS,
                    listOf(Drift(3, h), strike),
                    "The wind gathers. End the fight before the fifth turn.",
                    traits = Traits(enrageTurn = 5)),
                foe("rain_sprite", "Rain Sprite", EnemyLook.WISP, Role.REGULAR,
                    listOf(Freeze(2, h), strike)),
                foe("brass_seraph", "Brass Seraph", EnemyLook.SPIRE_GARGOYLE, Role.REGULAR,
                    listOf(Scorch(10, h - 3), Harden(2))),
                foe("thunder_roc", "Thunder Roc", EnemyLook.OWL, Role.VETERAN,
                    listOf(WindUp, Flurry(2, k, k + 3), strike)),
                foe("storm_shepherd", "The Storm Shepherd", EnemyLook.MOONHORN, Role.ELITE,
                    listOf(strike, Drift(3, h), strike),
                    "Storm charge adds 3 per cast to the next hit, up to 15. Each shining tile spent drains 6."),
                foe("thunderhead", "The Thunderhead", EnemyLook.GORGE_CHOIR, Role.BOSS,
                    listOf(Drift(3, h), Flurry(3, k, k + 2), WindUp, strike),
                    "Race the storm. Its surges grow fiercer from turn seven.",
                    traits = Traits(enrageTurn = 7)),
            )
        },
        Route(22).chapter("Clockwork Observatory", "Find the letter that turns the sky", WordTheme.MEASURES) {
            listOf(
                foe("watch_seraph", "Watch Seraph", EnemyLook.SPIRE_GARGOYLE, Role.REGULAR,
                    listOf(strike, Brace(9))),
                foe("pendulum_spider", "Pendulum Spider", EnemyLook.RIME_WIDOW, Role.REGULAR,
                    listOf(Root(3, 1, h), Venom(6, 3, h - 6))),
                foe("gearmite", "Gearmite", EnemyLook.TOMB_BEETLE, Role.REGULAR,
                    listOf(Pilfer(h), strike)),
                foe("orrery_guard", "The Orrery Guard", EnemyLook.GATE_SENTINEL, Role.MID_BOSS,
                    listOf(Mute(2, h), strike, Harden(2))),
                foe("brass_finch", "Brass Finch", EnemyLook.NIGHT_OWLET, Role.REGULAR,
                    listOf(Flurry(2, k, k + 3), Wound(6, 3, h - 4))),
                foe("page_golem", "Page Golem", EnemyLook.GRIST_GOLEM, Role.REGULAR,
                    listOf(Babble(3, h), Babble(3, h + 3, reroll = true)),
                    "First it swaps vowels and consonants. Then it replaces three random plain letters."),
                foe("dial_knight", "Dial Knight", EnemyLook.BRAMBLE_KNIGHT, Role.VETERAN,
                    listOf(Stun(h), WindUp, strike),
                    "Its pommel costs Wren a turn, and the knight spends it winding up. A ward that takes the whole blow keeps her steady."),
                foe("thirteenth_hour", "The Thirteenth Hour", EnemyLook.KING, Role.ELITE,
                    listOf(Flurry(3, k + 2, k + 5), Babble(2, h + 5), Root(3, 2, h + 6), Root(1, 1, k + 3)),
                    "The clock stutters on beat four. Its third move repeats with a weaker snare."),
                foe("astronomer_engine", "The Astronomer Engine", EnemyLook.MILLSTONE_GIANT, Role.BOSS,
                    listOf(Babble(3, h), strike, Root(2, 1, h)),
                    "Use the named letter for 10 extra damage. Otherwise its armor absorbs 12. Check the letter again after each cast."),
            )
        },
        Route(23).chapter("The Ashen Orchard", "Pick the fruit before it burns", WordTheme.EATING) {
            listOf(
                foe("ash_dryad", "Ash Dryad", EnemyLook.REEDLING, Role.REGULAR,
                    listOf(Smoulder(2, h), strike)),
                foe("cinder_bee", "Cinder Bee", EnemyLook.MOTH, Role.REGULAR,
                    listOf(Scorch(6, h), strike)),
                foe("cinder_owl", "Cinder Owl", EnemyLook.OWL, Role.REGULAR,
                    listOf(Smoulder(3, h), strike)),
                foe("charcoal_elder", "The Charcoal Elder", EnemyLook.CINDER_MATRIARCH, Role.MID_BOSS,
                    listOf(Smoulder(2, h), Smoulder(1, h), Scorch(10, h - 4))),
                foe("ember_sapling", "Ember Sapling", EnemyLook.REEDLING, Role.REGULAR,
                    listOf(Wilt(1, h), strike),
                    "One letter wilts and loses its power. It waits a turn, then spreads. Spend it first."),
                foe("soot_gearmite", "Soot Gearmite", EnemyLook.TOMB_BEETLE, Role.REGULAR,
                    listOf(Pilfer(h), strike)),
                foe("furnace_boar", "Furnace Boar", EnemyLook.THORN_SOW, Role.VETERAN,
                    listOf(Wildfire(1, h), strike, Flurry(2, k, k + 3)),
                    "Oil can’t put out its wildfire. Spend the burning letter, or let a celestial tile hold it for a turn."),
                foe("orchard_pyre", "The Orchard Pyre", EnemyLook.SMOLDERING_HUSK, Role.ELITE,
                    listOf(Smoulder(2, h), Smoulder(2, h)),
                    "Fire alternates odd and even columns. Each remaining Smouldering tile adds 3 to its hit."),
                foe("ash_orchardist", "The Ash Orchardist", EnemyLook.CINDER_MATRIARCH, Role.BOSS,
                    listOf(Wildfire(1, h), Scorch(8, h), strike),
                    "The wildfire takes the whole bottom row if it lands. Spend it early and keep a cure for Scorch."),
            )
        },
        Route(24).chapter("Comet’s Wake", "Outrun the hunting pack", WordTheme.CONTESTS) {
            listOf(
                foe("comet_hound", "Comet Hound", EnemyLook.JACKAL, Role.REGULAR,
                    listOf(Flurry(2, k, k + 2), Wound(6, 3, h - 5))),
                foe("tail_sprite", "Tail Sprite", EnemyLook.WISP, Role.REGULAR,
                    listOf(Freeze(2, h), strike)),
                foe("wake_kite", "Wake Kite", EnemyLook.NIGHT_HERON, Role.REGULAR,
                    listOf(Drift(3, h), strike)),
                foe("tailfire", "Tailfire", EnemyLook.JACKAL, Role.MID_BOSS,
                    listOf(Flurry(3, k, k + 2), Scorch(7, h), strike)),
                foe("meteor_crab", "Meteor Crab", EnemyLook.THORNBACK, Role.REGULAR,
                    listOf(Thorn(3, h), Scorch(10, h - 4))),
                foe("silver_swarm", "Silver Swarm", EnemyLook.ROOK, Role.REGULAR,
                    listOf(Flurry(3, k, k + 1), strike)),
                foe("comet_rider", "Comet Rider", EnemyLook.MOONHORN, Role.VETERAN,
                    listOf(WindUp, Daze(h), strike)),
                foe("white_pursuer", "The White Pursuer", EnemyLook.FROST_LYNX, Role.ELITE,
                    listOf(Strike(k, h), Strike(h + 5, h + 10), Flurry(4, k + 3, k + 6)),
                    "Its speed builds to four hits, then resets. Save your guard for the flurry."),
                foe("comet_hound_alpha", "The Comet Hound Alpha", EnemyLook.JACKAL, Role.BOSS,
                    listOf(Daze(h), WindUp, Flurry(3, k, k + 1), strike),
                    "Cast your strongest word before Daze. The pack pounces after Wind Up."),
            )
        },
        Route(25).chapter("The Falling Star", "Crack the shell of a fallen sun", WordTheme.EVENTS) {
            listOf(
                foe("ink_phantom", "Ink Phantom", EnemyLook.WAX_WRAITH, Role.REGULAR,
                    listOf(Shadow(2, h), strike)),
                foe("glass_imp", "Glass Imp", EnemyLook.POCKET_IMP, Role.REGULAR,
                    listOf(Rime(2, h), strike)),
                foe("fallen_seraph", "Fallen Seraph", EnemyLook.SPIRE_GARGOYLE, Role.REGULAR,
                    listOf(strike, Brace(10))),
                foe("burning_page", "The Burning Page", EnemyLook.WAX_WRAITH, Role.MID_BOSS,
                    listOf(Scorch(9, h), Wildfire(1, h), strike)),
                foe("shardling", "Shardling", EnemyLook.RIMELING, Role.REGULAR,
                    listOf(Freeze(2, h), strike)),
                foe("ash_hound", "Ash Hound", EnemyLook.JACKAL, Role.REGULAR,
                    listOf(Wound(5, 2, h), Flurry(2, k, k + 3))),
                foe("star_husk", "Star Husk", EnemyLook.SMOLDERING_HUSK, Role.VETERAN,
                    listOf(Scorch(10, h - 4), WindUp, strike)),
                foe("fractured_saint", "The Fractured Saint", EnemyLook.BARROWWIGHT, Role.ELITE,
                    listOf(Harden(2), Flurry(2, h - 3, h)),
                    "At half health it clears poison, bleed and burns, then switches to a volley and a heavy strike.",
                    phases = listOf(EnemyPhase(50, listOf(Flurry(3, k + 4, k + 7), Strike(h + 4, h + 8)), Traits(steadfast = true), "The last shard falls. My wounds are gone."))),
                foe("falling_star", "The Falling Star", EnemyLook.BOG_LANTERN, Role.BOSS,
                    listOf(strike, Scorch(8, h), strike),
                    "The first three words meet 18, 12 and 6 armor. Every word after that gains 10 damage against the exposed core."),
            )
        },
        Route(26).chapter("The Sky Road", "Pay the toll in words", WordTheme.OWNING) {
            listOf(
                foe("road_gearmite", "Road Gearmite", EnemyLook.TOMB_BEETLE, Role.REGULAR,
                    listOf(Pilfer(h), strike)),
                foe("toll_raven", "Toll Raven", EnemyLook.ROOK, Role.REGULAR,
                    listOf(Pilfer(h, 1), Wound(6, 3, h - 5))),
                foe("void_moth", "Void Moth", EnemyLook.MOTH, Role.REGULAR,
                    listOf(Snuff(1, h), Venom(6, 3, h - 6))),
                foe("toll_keeper", "The Toll Keeper", EnemyLook.FOREMAN, Role.MID_BOSS,
                    listOf(Pilfer(h), Hex(2, h), strike),
                    "It steals now and bills later. A hexed letter costs 12% of max HP three turns after you use it."),
                foe("wind_thief", "Wind Thief", EnemyLook.POCKET_IMP, Role.REGULAR,
                    listOf(Drift(2, h), Pilfer(h))),
                foe("milestone_golem", "Milestone Golem", EnemyLook.GRIST_GOLEM, Role.REGULAR,
                    listOf(strike, Petrify, Root(2, 2, h), strike),
                    "Its stare costs Wren two turns, though stone skin halves the hits. Freeze or hush it before the second beat."),
                foe("roadbreaker", "Roadbreaker", EnemyLook.MILLSTONE_GIANT, Role.VETERAN,
                    listOf(WindUp, Hollow(3, h), strike)),
                foe("debt_collector", "The Debt Collector", EnemyLook.FOREMAN, Role.ELITE,
                    listOf(Pilfer(h + 7), Pilfer(h + 7, 1), Brace(6), Flurry(3, k + 3, k + 5)),
                    "The shield absorbs 6 plus 5 per captive item or star. A single word breaks it.", traits = Traits(steadfast = true)),
                foe("road_warden", "The Road Warden", EnemyLook.DUSK_WARDEN, Role.BOSS,
                    listOf(Pilfer(h, 2), Pilfer(h), Flurry(3, k, k + 2)),
                    "Spend supplies and stars before the toll. Victory returns the stolen goods."),
            )
        },
        Route(27).chapter("The Mirror Sky", "Face the other Wren", WordTheme.FEELINGS) {
            listOf(
                foe("pale_reflection", "Pale Reflection", EnemyLook.STILL_WATER, Role.REGULAR,
                    listOf(strike, Shadow(2, h))),
                foe("glasswing", "Glasswing", EnemyLook.MOTH, Role.REGULAR,
                    listOf(Rime(3, h), Wound(6, 3, h - 4))),
                foe("false_star", "False Star", EnemyLook.BOG_LANTERN, Role.REGULAR,
                    listOf(Lure(h), strike)),
                foe("silver_double", "The Silver Double", EnemyLook.STILL_WATER, Role.ELITE,
                    listOf(Reflect(3, 8), strike, Daze(h)),
                    "Each equipped battle charm adds 3 to its hits. Its three mirror panes each return 8, so make every word count."),
                foe("hollow_wren", "The Hollow Wren", EnemyLook.STILL_WATER, Role.BOSS,
                    listOf(strike),
                    "A word of six or more letters primes three hits of 10–13 for the following turn. Shorter words prime a strike. Watch the next response."),
            )
        },
        Route(28).chapter("The Unwritten Archive", "Give every page a different word", WordTheme.THINKING) {
            listOf(
                foe("archive_phantom", "Archive Phantom", EnemyLook.WAX_WRAITH, Role.REGULAR,
                    listOf(Shadow(3, h), strike)),
                foe("margin_imp", "Margin Imp", EnemyLook.POCKET_IMP, Role.REGULAR,
                    listOf(Babble(3, h), strike)),
                foe("index_golem", "Index Golem", EnemyLook.GRIST_GOLEM, Role.REGULAR,
                    listOf(Hollow(3, h), strike),
                    "For the first three turns only words of five or more letters deal direct damage."),
                foe("blank_librarian", "The Blank Librarian", EnemyLook.GRIST_GOLEM, Role.MID_BOSS,
                    listOf(Babble(4, h), Stasis(2, h), strike),
                    "It blanks your charms and companion for two turns. Oil, Salt or a Halo wakes them."),
                foe("ink_serpent", "Ink Serpent", EnemyLook.EEL, Role.REGULAR,
                    listOf(Wilt(2, h), Venom(7, 3, h - 6))),
                foe("paper_moth", "Paper Moth", EnemyLook.MOTH, Role.REGULAR,
                    listOf(Snuff(1, h), strike)),
                foe("bookbinder", "Bookbinder", EnemyLook.BARROWWIGHT, Role.VETERAN,
                    listOf(Root(3, 2, h), Stun(h), strike)),
                foe("redactor", "The Redactor", EnemyLook.WAX_WRAITH, Role.ELITE,
                    listOf(Shadow(2, h), strike),
                    "Spend shadowed letters. Each unused Shadowed tile worth 2 or more before hazards adds 5 to the hit."),
                foe("unwritten", "The Unwritten", EnemyLook.WAX_WRAITH, Role.BOSS,
                    listOf(Babble(3, h), Hollow(3, h), Venom(6, 3, h - 6)),
                    "Each repeat subtracts 25 percentage points from the damage multiplier, up to 75 points. Try a fresh spelling."),
            )
        },
        Route(29).chapter("The Last Constellation", "Call the missing stars home", WordTheme.PEOPLE) {
            listOf(
                foe("eclipse_serpent", "Eclipse Serpent", EnemyLook.EEL, Role.REGULAR,
                    listOf(Shadow(3, h), strike)),
                foe("fallen_starling", "Fallen Starling", EnemyLook.NIGHT_OWLET, Role.REGULAR,
                    listOf(Pilfer(h, 1), strike)),
                foe("dawnless_herald", "Dawnless Herald", EnemyLook.KING, Role.REGULAR,
                    listOf(Mute(1, h), strike)),
                foe("herald_of_ends", "The Herald of Ends", EnemyLook.KING, Role.MID_BOSS,
                    listOf(Snuff(2, h), Daze(h), strike)),
                foe("eclipse_bat", "Eclipse Bat", EnemyLook.HUSH_BAT, Role.REGULAR,
                    listOf(Shadow(2, h), Wound(7, 3, h - 5))),
                foe("astral_moth", "Astral Moth", EnemyLook.MOTH, Role.REGULAR,
                    listOf(Snuff(2, h), Scorch(12, h - 6))),
                foe("astral_knight", "Astral Knight", EnemyLook.BRAMBLE_KNIGHT, Role.VETERAN,
                    listOf(Barbs(5, h), WindUp, strike)),
                foe("broken_zodiac", "The Broken Zodiac", EnemyLook.MOONHORN, Role.ELITE,
                    listOf(Thorn(3, h + 8), Brace(18), Snuff(2, h + 8), Flurry(4, k + 4, k + 6)),
                    "Four signs cycle in order. Thorns, shield, star loss, then a volley.", traits = Traits(steadfast = true)),
                foe("star-eater", "The Star-Eater", EnemyLook.EEL, Role.BOSS,
                    listOf(Snuff(2, h), Shadow(2, h), WindUp, strike),
                    "Use stars before they go out. Watch for the doubled bite."),
            )
        },
        Route(30).chapter("The Hollow", "Write the first line of morning", WordTheme.TIME) {
            listOf(
                foe("echo_of_dusk", "Echo of Dusk", EnemyLook.DUSK_WARDEN, Role.REGULAR,
                    listOf(Root(3, 2, h), Hollow(3, h), strike)),
                foe("echo_of_midnight", "Echo of Midnight", EnemyLook.NIGHT_MOTHER, Role.REGULAR,
                    listOf(Mute(2, h), Blight(1, h), Venom(7, 3, h - 6))),
                foe("echo_of_dawn", "Echo of Dawn", EnemyLook.KING, Role.REGULAR,
                    listOf(Shadow(3, h), Snuff(2, h), strike)),
                foe("hollow_sentinel", "Hollow Sentinel", EnemyLook.GATE_SENTINEL, Role.VETERAN,
                    listOf(Stasis(2, h), WindUp, strike),
                    "It stills your charms, then winds up. The next hit meets Wren without them."),
                foe("first_shadow", "The First Shadow", EnemyLook.BARROW_SHADE, Role.ELITE,
                    listOf(Hollow(3, h), Blight(2, h), Shadow(3, h), Flurry(3, k, k + 2)),
                    "Three nights in four beats. Clear hollows, contain Blight, rescue stars, then brace."),
                foe("hollow", "The Hollow", EnemyLook.STARLESS_LAKE, Role.FINALE,
                    listOf(Root(3, 2, h), Hollow(3, h), Venom(5, 3, h)),
                    "Each part of the night fears different words. Watch its weakness change at 66% and 33% health, and spend stars before the final volley.",
                    phases = listOf(
                        EnemyPhase(66, listOf(Blight(2, h), Mute(2, h), Wound(5, 3, h)), Traits(), "Midnight. Even your voice belongs to me.", WordTheme.SPEAKING),
                        EnemyPhase(33, listOf(Shadow(2, h), Snuff(1, h), Flurry(3, k + 2, k + 5)), Traits(steadfast = true), "No more stars. No more dawn.", WordTheme.SKY_AND_SHORE),
                    )).copy(weakness = WordTheme.MADE_THINGS),
            )
        },
    )
}
