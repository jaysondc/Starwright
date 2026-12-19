package com.starwright.game.logic

enum class Speaker { NARRATOR, WREN, ENEMY }

data class Line(val speaker: Speaker, val text: String)

/** What is said before and after a battle, and when Wren runs from it. */
data class EnemyStory(val intro: List<Line>, val victory: List<Line>, val defeat: List<Line>, val flee: List<Line>)

/** Starwright's own dialogue for Act I (Act II's is in [StoryActTwo]). */
object Story {

    private fun n(t: String) = Line(Speaker.NARRATOR, t)
    private fun w(t: String) = Line(Speaker.WREN, t)
    private fun e(t: String) = Line(Speaker.ENEMY, t)

    private val stories: Map<String, EnemyStory> = mapOf(
        "gloomwisp" to EnemyStory(
            intro = listOf(
                n("The shoreline is dark where the first star went out."),
                w("Something's moving between the tide pools."),
                e("Names... so many names. Give me yours."),
                w("You can have a word. Three letters, from anywhere."),
            ),
            victory = listOf(e("Too bright... too..."), w("One star back. A whole sky to go.")),
            defeat = listOf(e("Your name tastes like starlight.")),
            flee = listOf(e("Run, then. Your name will keep."), w("I'll be back with brighter words!")),
        ),
        "murk_moth" to EnemyStory(
            intro = listOf(
                n("Dust drifts down like ash, dimming every letter it touches."),
                e("Shine is wasted on words. Let me brush it off."),
                w("Then I'll just have to spell brighter."),
            ),
            victory = listOf(e("My wings... they're glowing..."), w("Maybe that's what they were for.")),
            defeat = listOf(e("Hush now. Dull and quiet is better.")),
            flee = listOf(e("Yes, go. Quiet suits you."), w("I need cleaner letters. Back soon!")),
        ),
        "brine_lurker" to EnemyStory(
            intro = listOf(
                n("The tide climbs the rocks, and the letters on the sand begin to wander."),
                e("Words float. Words sink. Words are mine."),
                w("Then I'll write them on something the sea can't reach."),
            ),
            victory = listOf(e("Back... to the deep..."), w("Stay there. The sea has enough to hold.")),
            defeat = listOf(e("Sink, little scribe.")),
            flee = listOf(e("The sea is patient, little scribe."), w("So am I. This isn't over!")),
        ),
        "rust_owl" to EnemyStory(
            intro = listOf(
                n("Gears tick somewhere overhead. An old brass watchtower blinks awake."),
                e("WHO. GOES. THERE."),
                w("Wren. Star-cartographer. Apprentice, technically."),
                e("UNSCHEDULED LETTERS WILL BE CONFISCATED."),
            ),
            victory = listOf(e("Wind... ing... down..."), w("Rest. I'll keep watch for a while.")),
            defeat = listOf(e("INTRUDER. FILED.")),
            flee = listOf(e("RETREAT. NOTED. FILED."), w("File this: I'm coming back!")),
        ),
        "cinder_jackal" to EnemyStory(
            intro = listOf(
                n("Embers skip across the dunes, far too warm for a night this cold."),
                e("Ha! A little lantern, all on its own."),
                w("I'm not on my own. I brought the whole alphabet."),
            ),
            victory = listOf(e("Burned out... already?"), w("Every fire does. Mine just started earlier.")),
            defeat = listOf(e("Ashes, ashes, all fall down!")),
            flee = listOf(e("Ha! Run, little lantern, run!"), w("Laugh now. I'll bring a bigger word.")),
        ),
        "lampless_king" to EnemyStory(
            intro = listOf(
                n("At the end of the shore, a throne of driftwood faces a sky with no stars at all."),
                e("Little scribe. Every light you carry, I have put out once already."),
                w("Then you know they come back."),
                e("Not this time. I will take the last name from your mouth."),
                w("You'll have to hear it first."),
            ),
            victory = listOf(
                e("Then... let them... shine..."),
                n("Above the shore, a constellation flickers back to life."),
                w("Six lamps! Every boat can find its way home."),
            ),
            defeat = listOf(e("Another lamp, snuffed.")),
            flee = listOf(e("Go. The dark will still be here."), w("So will I. Count on it.")),
        ),
        "reedling" to EnemyStory(
            intro = listOf(
                n("Reeds as tall as lampposts lean over the path, whispering to each other."),
                e("Mine. Mine. All the shallows are mine."),
                w("Growing things carry magic here. Even a little SEED."),
            ),
            victory = listOf(e("Snapped... at the stem..."), w("Grow back a little friendlier.")),
            defeat = listOf(e("Root and rest, little scribe.")),
            flee = listOf(e("Run! The reeds will remember you."), w("I'd honestly rather they didn't!")),
        ),
        "bog_lantern" to EnemyStory(
            intro = listOf(
                n("A pale light bobs over the black water, always just out of reach."),
                w("Is that someone with a lamp?"),
                e("This way! Follow me! It's perfectly safe!"),
            ),
            victory = listOf(e("Oh... out goes the light..."), w("Better a dark path than a wrong one.")),
            defeat = listOf(e("See? I told you it was this way.")),
            flee = listOf(e("Leaving so soon? It's this way!"), w("Every way is that way with you.")),
        ),
        "mire_toad" to EnemyStory(
            intro = listOf(
                n("The mud bubbles. Something large is breathing underneath it."),
                e("Grrrk. Words sink here. Yours will too."),
                w("Not if I keep them light on their feet."),
            ),
            victory = listOf(e("Grrrk... sinking..."), w("The mud can have you back.")),
            defeat = listOf(e("Grrrk. Glub.")),
            flee = listOf(e("Grrrk!"), w("Same to you!")),
        ),
        "old_snapjaw" to EnemyStory(
            intro = listOf(
                n("A toad the size of a cart opens one ancient eye."),
                e("Little words. Little bites. I don't feel little bites."),
                w("Then I'll bring big ones."),
            ),
            victory = listOf(e("A big word... at last..."), w("Sorry it took me so long.")),
            defeat = listOf(e("Too small. Always too small.")),
            flee = listOf(e("Hmph. Come back with longer words."), w("I'll bring the whole dictionary!")),
        ),
        "marsh_mother" to EnemyStory(
            intro = listOf(
                n("Where the reach meets the sea, the reeds part for a figure robed in moss."),
                e("Hush now, child. The marsh keeps whatever it catches."),
                w("It's not keeping the stars."),
                e("Then you will be its newest root."),
            ),
            victory = listOf(
                e("The tide... turns..."),
                n("A ribbon of stars rises out of the reeds."),
                w("Fireflies! I can follow them to the fair."),
            ),
            defeat = listOf(e("Sleep in the reeds, little light.")),
            flee = listOf(e("Go, then. The marsh can wait."), w("So can I. I'll be back.")),
        ),
        "pocket_imp" to EnemyStory(
            intro = listOf(n("Between the dark stalls, something small giggles and jingles."), e("Ooh, a satchel! What's in the satchel?"), w("Hands off! I'll want those back when we're done.")),
            victory = listOf(e("Fine! Fine! Keep your pockets!"), w("I will, thanks.")),
            defeat = listOf(e("Finders keepers!")),
            flee = listOf(e("Leaving already? Leave the satchel!"), w("Not a chance!")),
        ),
        "wax_wraith" to EnemyStory(
            intro = listOf(n("A figure of melted candles drifts down the row of empty booths."), e("So cold... the flame left me... so cold..."), w("Maybe a little warmth is what you need.")),
            victory = listOf(e("Warm... at last..."), w("Burn gently.")),
            defeat = listOf(e("Stay... and be wax with me...")),
            flee = listOf(e("Don't go... it's so cold..."), w("I'll bring a fire next time.")),
        ),
        "fair_lantern" to EnemyStory(
            intro = listOf(n("A lantern hangs from nothing at all, grinning."), e("Step right up! Every path is the right path!"), w("I've met your cousin. I'm not falling for it.")),
            victory = listOf(e("Show's... over..."), w("The fair needed fewer tricks anyway.")),
            defeat = listOf(e("And the crowd goes wild!")),
            flee = listOf(e("No refunds!"), w("I didn't pay anything!")),
        ),
        "fair_pickpocket" to EnemyStory(
            intro = listOf(n("He leans against a ticket booth, juggling things that aren't his."), e("Your pocket, my pocket. Pockets are pockets."), w("Give back what you took from this fair.")),
            victory = listOf(e("Here, here! Take it all back!"), w("Every last bead.")),
            defeat = listOf(e("Mine now. All mine.")),
            flee = listOf(e("Run, and I'll keep the change!"), w("I'll be back for it!")),
        ),
        "candlemonger" to EnemyStory(
            intro = listOf(n("At the center of the fair stands a stall piled high with unlit candles, and a tall shape made of wax behind it."), e("Light, little scribe? I sell it by the inch."), w("You took it from everyone here."), e("And now they'll pay to get it back.")),
            victory = listOf(e("My stock... melting..."), n("Lantern by lantern, the fair flickers back to life."), w("A turn on the wheel? Free of charge!")),
            defeat = listOf(e("Snuffed. Next customer!")),
            flee = listOf(e("Come back when you can afford the light."), w("I'll bring my own.")),
        ),
        "grist_golem" to EnemyStory(
            intro = listOf(n("Millstones grind against each other with nothing between them."), e("GRIND. GRIND. GRIND YOU FINE."), w("While you wind up, I've got time for a longer word.")),
            victory = listOf(e("Grind... stopped..."), w("Take a rest. You've earned it.")),
            defeat = listOf(e("FLOUR.")),
            flee = listOf(e("GRIND LATER."), w("Much later, hopefully!")),
        ),
        "scarecrow_husk" to EnemyStory(
            intro = listOf(n("A scarecrow stands in a field with no crows, turning its head to follow you."), e("Shoo. Shoo. Nothing grows here now."), w("Then let's change that.")),
            victory = listOf(e("Just... straw... after all..."), w("Stand guard over something better.")),
            defeat = listOf(e("Shoo, little bird.")),
            flee = listOf(e("Shoo! Shoo!"), w("Shooing myself, thanks!")),
        ),
        "mill_wisp" to EnemyStory(
            intro = listOf(n("A pale wisp floats out of a broken window, trailing flour."), e("Hungry... so hungry... and everything tastes like dust."), w("Then try a word instead.")),
            victory = listOf(e("Better... than flour..."), w("Glad to help.")),
            defeat = listOf(e("Dusty name. Still tasty.")),
            flee = listOf(e("Come back... I'm still hungry..."), w("That's exactly why I'm leaving!")),
        ),
        "millrace_golem" to EnemyStory(
            intro = listOf(n("The biggest stones on the road roll forward on a channel of dry stone."), e("NO WATER. NO MATTER. STILL TURNING."), w("Then I'll stop you myself.")),
            victory = listOf(e("Turning... slower..."), w("Rest easy, old wheel.")),
            defeat = listOf(e("STILL TURNING.")),
            flee = listOf(e("NOTHING STOPS THE WHEEL."), w("I'll find something that does!")),
        ),
        "millstone_giant" to EnemyStory(
            intro = listOf(n("At the end of the road, the great mill has stood up on legs of stacked stone."), e("Every star, ground to dust. Every name, ground to nothing."), w("Not mine, and not theirs."), e("Then onto the stone with you.")),
            victory = listOf(e("The wheel... breaks..."), n("Starlight spills from the cracked stones and climbs into the sky."), w("Hear that? Water on the old wheel again.")),
            defeat = listOf(e("Ground. Fine. Done.")),
            flee = listOf(e("The road will wait. The wheel always turns."), w("So does my luck. I'll be back.")),
        ),
        "ember_hare" to EnemyStory(
            intro = listOf(n("Sparks leap across the heather, and a hare made of embers races after them."), e("Can't catch me! Can't catch fire!"), w("I'd better use my best word before I get scorched.")),
            victory = listOf(e("Out of... breath..."), w("Even fire needs a rest.")),
            defeat = listOf(e("Too slow! Too slow!")),
            flee = listOf(e("Run, run! I'm faster!"), w("Not today, you aren't.")),
        ),
        "smoldering_husk" to EnemyStory(
            intro = listOf(n("A scarecrow walks through the heath, its straw glowing at the edges."), e("Burning. Always burning. It doesn't hurt anymore."), w("Let me help it stop.")),
            victory = listOf(e("Cool... at last..."), w("Rest.")),
            defeat = listOf(e("Burn with me.")),
            flee = listOf(e("Run from the fire. Everyone does."), w("I'll be back with water.")),
        ),
        "heath_jackal" to EnemyStory(
            intro = listOf(n("A jackal larger than any on the shore lopes out of the smoke."), e("The little lantern again. Your light smells delicious."), w("You'll have to come and get it.")),
            victory = listOf(e("Burnt... out..."), w("The heath is quieter without you.")),
            defeat = listOf(e("Crunchy.")),
            flee = listOf(e("Run, lantern, run!"), w("Only for now.")),
        ),
        "heath_blaze" to EnemyStory(
            intro = listOf(n("A streak of fire races through the heather, too fast to follow."), e("Catch me if you can! Nobody can!"), w("I'm not chasing you. You'll come to me.")),
            victory = listOf(e("Caught... how..."), w("Words are faster than feet.")),
            defeat = listOf(e("Nobody catches the blaze!")),
            flee = listOf(e("I knew it! Nobody can!"), w("Give me a moment!")),
        ),
        "cinder_matriarch" to EnemyStory(
            intro = listOf(n("In the middle of the heath, a great fox of living coals lifts her head."), e("My children say a little light is loose on my heath."), w("I'm here for the stars, not for a fight."), e("On my heath, those are the same thing.")),
            victory = listOf(e("My embers... cooling..."), n("Smoke clears, and a cluster of stars glows over the heath."), w("Ember Heath is lit. The fires can sleep.")),
            defeat = listOf(e("Hush now. Smolder.")),
            flee = listOf(e("Run to the cold, little light."), w("I'll be back, and I'll bring salt.")),
        ),
        "barrow_shade" to EnemyStory(
            intro = listOf(n("Between the burial mounds, a chill takes the shape of a person."), e("Lie down... the hills are soft... lie down..."), w("A daze would spoil my next word. Eyes open, Wren.")),
            victory = listOf(e("Back... to the stones..."), w("Sleep well.")),
            defeat = listOf(e("There. Rest.")),
            flee = listOf(e("Go... but you'll be back... everyone comes back..."), w("Yes, but standing up.")),
        ),
        "tomb_beetle" to EnemyStory(
            intro = listOf(n("A beetle the size of a shield clicks out of a barrow's mouth."), e("Click. Click. Small words, small scratches."), w("Then I'll spell big ones.")),
            victory = listOf(e("Cracked... shell..."), w("Long words win.")),
            defeat = listOf(e("Click.")),
            flee = listOf(e("Click click!"), w("Same to you!")),
        ),
        "thornback_badger" to EnemyStory(
            intro = listOf(n("Something has been digging through the barrows, and it has spines like briars."), e("Mine. Dug it. Mine."), w("Fine, but the stars aren't yours.")),
            victory = listOf(e("Hmph. Keep the stars."), w("Thank you.")),
            defeat = listOf(e("Back in the hole.")),
            flee = listOf(e("Hmph!"), w("Hmph yourself!")),
        ),
        "barrow_brock" to EnemyStory(
            intro = listOf(n("A badger as big as a barrow mound guards the deepest tomb, spiked like a thornbush."), e("Grrr. No one passes. No one."), w("I'm not passing. I'm relighting.")),
            victory = listOf(e("Grrr... fine... pass..."), w("Thank you, old brock.")),
            defeat = listOf(e("Grrrrr.")),
            flee = listOf(e("GRRR!"), w("Okay, okay, I'm going!")),
        ),
        "barrowwight" to EnemyStory(
            intro = listOf(n("On the highest hill, a crowned figure rises from a barrow lined with frost."), e("Who wakes a king who wished to sleep?"), w("A scribe who wants the stars back."), e("Then sleep beside me, and want nothing.")),
            victory = listOf(e("At last... I may rest..."), n("Frost lifts from the hills, and a crown of stars rises over the downs."), w("Sleep well, old king. I can see the lighthouse now.")),
            defeat = listOf(e("Lie still now.")),
            flee = listOf(e("Go, and the hills will remember you."), w("I hope they remember me fondly.")),
        ),
        "wick" to EnemyStory(
            intro = listOf(
                n("At the top of the lighthouse, one small flame flits from lamp to lamp, lighting each for a moment."),
                e("Oh! A visitor! Have you come to put me out too?"),
                w("No. I'm relighting the stars, and I could use a friend who knows lamps."),
                e("Then catch me first! Eight turns, before I'm out the window!"),
            ),
            victory = listOf(
                e("Caught! Fair and square."),
                e("I'll come along! Every fourth turn I'll clear two hazards. Roots first!"),
                n("Wick settles on Wren's shoulder, glowing softly. The lighthouse beam sweeps out across the sea."),
            ),
            defeat = listOf(e("Too slow! Come back and try again, star-scribe!")),
            flee = listOf(e("Leaving already? I was having fun!"), w("I'll be back to catch you.")),
        ),
        "night_owlet" to EnemyStory(
            intro = listOf(n("Round eyes blink open on every branch at once."), e("Who? Who? Who goes there?"), w("Wren. Let’s see how you like a little frost.")),
            victory = listOf(e("Who... was that..."), w("Still Wren.")),
            defeat = listOf(e("Whooo.")),
            flee = listOf(e("Who runs? Who runs?"), w("Me! I run!")),
        ),
        "hedgerow_badger" to EnemyStory(
            intro = listOf(n("The hedgerow rustles, and a badger the size of a bramble bush pushes through."), e("Hrmph. More visitors. Always more visitors."), w("Just the one, and I'll be quick.")),
            victory = listOf(e("Hrmph. Fine. Be quick, then."), w("Thank you.")),
            defeat = listOf(e("Hrmph. Back to bed.")),
            flee = listOf(e("Hrmph!"), w("Sorry for the bother!")),
        ),
        "mossling" to EnemyStory(
            intro = listOf(n("A reed sprite stands in the leaf litter, covered head to foot in moss."), e("Shh. The wood is sleeping. Words wake it."), w("Then it's time it woke up.")),
            victory = listOf(e("Awake... at last..."), w("Good morning, little moss.")),
            defeat = listOf(e("Shh. Sleep.")),
            flee = listOf(e("Shh! Shh! Go!"), w("Going quietly!")),
        ),
        "old_hoot" to EnemyStory(
            intro = listOf(n("On the highest branch sits an owlet so old its feathers have gone silver."), e("I have heard every word ever spoken in this wood."), w("Then here's one more.")),
            victory = listOf(e("That one... was new..."), w("I've got plenty more where it came from.")),
            defeat = listOf(e("Heard it before.")),
            flee = listOf(e("Run along. I'll remember you."), w("I'll be back with something you haven't heard.")),
        ),
        "moonhorn" to EnemyStory(
            intro = listOf(n("In the heart of Owlery Wood, a great owl spreads its wings, two crescent moons rising from its brow."), e("The night belongs to the owls. The stars are ours to hide."), w("You can share the night. Not the stars."), e("Then let us see whose sight is sharper.")),
            victory = listOf(e("My moons... dimming..."), n("Between the branches, a constellation opens like an eye."), w("Every last eye closed. I'll tiptoe out.")),
            defeat = listOf(e("Hide, little light. We see you.")),
            flee = listOf(e("Fly, little light. We'll be watching."), w("Watch for my return, then.")),
        ),
        "gorge_echo" to EnemyStory(
            intro = listOf(n("A face carved in the cliff wall opens its stone mouth."), e("Who goes there? Who goes there? Who goes there?"), w("The harder I hit, the louder the echo. Right?")),
            victory = listOf(e("Quiet... quiet... quiet..."), w("That's better.")),
            defeat = listOf(e("Gone... gone... gone...")),
            flee = listOf(e("Running... running... running..."), w("Yes, yes, yes.")),
        ),
        "gorge_shade" to EnemyStory(
            intro = listOf(n("A pale shape drifts down the river, cold as the barrows it came from."), e("So far from the hills... so cold here too..."), w("Then let me light the way back.")),
            victory = listOf(e("Home... at last..."), w("Rest easy.")),
            defeat = listOf(e("Stay... and be cold with me...")),
            flee = listOf(e("Go... the river remembers..."), w("So do I.")),
        ),
        "gate_sentinel" to EnemyStory(
            intro = listOf(n("A stone guard stands across the road, its halberd raised."), e("HALT. THE GATE IS CLOSED."), w("Then I'll knock.")),
            victory = listOf(e("THE GATE... IS... OPEN..."), w("Thank you kindly.")),
            defeat = listOf(e("HALTED.")),
            flee = listOf(e("RETREAT ACKNOWLEDGED."), w("I'll be back to knock again.")),
        ),
        "long_echo" to EnemyStory(
            intro = listOf(n("Deep in the gorge, a voice speaks from every stone at once."), e("Every word you say, I say back. Every word. Every word."), w("Then I'd better make them good.")),
            victory = listOf(e("Good words... good words... good..."), w("Glad you liked them.")),
            defeat = listOf(e("Said it. Said it. Said it.")),
            flee = listOf(e("Come back... come back... come back..."), w("I will, I will, I will.")),
        ),
        "gorge_choir" to EnemyStory(
            intro = listOf(n("Where the gorge narrows, three faces in the cliff begin to sing."), e("Sing with us, scribe. Sing until the stars forget their names."), w("I'd rather they remembered."), e("Then out-sing us, if you can.")),
            victory = listOf(e("Our song... ends..."), n("The gorge falls silent, and a chord of stars rings out above it."), w("Whispering Gorge is lit. Now, the Dusk Gate.")),
            defeat = listOf(e("Hush, little voice. Hush.")),
            flee = listOf(e("Run, and we'll sing you home."), w("Save me a verse.")),
        ),
        "gate_warder" to EnemyStory(
            intro = listOf(n("Sentinels line the last mile of road, each taller than the one before."), e("NONE PASS THE DUSK GATE."), w("Somebody has to.")),
            victory = listOf(e("PASSAGE... GRANTED..."), w("Thank you.")),
            defeat = listOf(e("NONE PASS.")),
            flee = listOf(e("RETREAT LOGGED."), w("Log my return, too.")),
        ),
        "dusk_wraith" to EnemyStory(
            intro = listOf(n("At the roadside, the last candle of the evening flickers in the wind."), e("So late... the light is almost gone..."), w("Not if I can help it.")),
            victory = listOf(e("The last flame... warm..."), w("Burn gently.")),
            defeat = listOf(e("Gone out... like me...")),
            flee = listOf(e("Leave me... the dark is coming..."), w("And I'll be back before it.")),
        ),
        "iron_beetle" to EnemyStory(
            intro = listOf(n("A beetle with a shell of black iron clanks across the gate road."), e("Clank. Clank. Small words, no dent."), w("Long words, then.")),
            victory = listOf(e("Dented... clank..."), w("Long words win again.")),
            defeat = listOf(e("Clank.")),
            flee = listOf(e("Clank clank!"), w("Clank to you too!")),
        ),
        "gatekeeper" to EnemyStory(
            intro = listOf(n("Before the gate stands the last sentinel, its armor older than the road."), e("SHORT WORDS DO NOT PASS. ONLY THE WORTHY."), w("Then I'll be worthy.")),
            victory = listOf(e("WORTHY... PASS..."), w("Thank you, old guard.")),
            defeat = listOf(e("UNWORTHY.")),
            flee = listOf(e("RETURN WHEN WORTHY."), w("I will.")),
        ),
        "dusk_warden" to EnemyStory(
            intro = listOf(n("The Dusk Gate stands at the edge of the world, and before it waits a warden cloaked in sunset."), e("Evening ends here, little scribe. Beyond this gate there is only night."), w("Then the night will need its stars."), e("Come and take them, if you can.")),
            victory = listOf(e("The gate... is yours..."), n("The gate swings open, and the whole evening sky lights up behind it, star by star."), w("I can see the road into Midnight. Here goes.")),
            defeat = listOf(e("The evening ends. So do you.")),
            flee = listOf(e("Go back to the evening, little light."), w("Only to come back stronger.")),
        ),
    )

    private val shortLines = mapOf(
        "voiceless_hart" to ("One more sound and the forest wakes." to "The trees are listening."),
        "spore_queen" to ("A single spore can inherit a kingdom." to "Save a patch of earth for me."),
        "glass_mammoth" to ("The fen has slept beneath this ice for a century." to "I can feel the water moving."),
        "ninth_bell" to ("Count with me until the sea comes in." to "The tenth note is yours."),
        "rose_knight" to ("Take a rose, if you dare." to "Mind the stem."),
        "pale_cantor" to ("Sing the names. Now sing the deeds." to "And in between, a breath."),
        "black_magistrate" to ("All rise. Three charges stand against the scribe." to "The court dismisses itself."),
        "gilded_burrower" to ("Every spark buys another coat of gold." to "Heavy stuff, gold."),
        "reflection_below" to ("What you throw into the lake comes back." to "A ripple reaches the shore."),
        "fallen_astrologer" to ("I charted the place where morning fell." to "Look up. The stair is still there."),
        "storm_shepherd" to ("I keep the thunder in a little flock." to "Off they go, over the hill."),
        "thunderhead" to ("Who climbs my stair in a storm?" to "A clear patch. Just big enough for a scribe."),
        "thirteenth_hour" to ("One hour left. One hour left." to "At last, a new minute."),
        "astronomer_engine" to ("Name the tooth that turns the heavens." to "The great wheel turns east."),
        "orchard_pyre" to ("Two rows for the fire, two rows for the smoke." to "Rain on the roots."),
        "ash_orchardist" to ("I planted this orchard with the seeds of a sun." to "Take the last apple for the road."),
        "white_pursuer" to ("Run. I like a head start." to "So that’s where the tail ends."),
        "comet_hound_alpha" to ("Every comet leaves a trail. So do you." to "Go on. I’ll call the pack home."),
        "fractured_saint" to ("Nothing hurts behind this glass." to "The air is cold on my face."),
        "falling_star" to ("Three shells to keep a wish safe." to "My wish was to come home."),
        "debt_collector" to ("I keep the accounts of the sky." to "Your balance is clear."),
        "road_warden" to ("You may keep one thing. Choose." to "A word. Of course."),
        "silver_double" to ("A fine pair of charms. May I try them?" to "They fit you better."),
        "hollow_wren" to ("I remember every word you almost said." to "Go on. Say the rest for both of us."),
        "redactor" to ("Whatever you leave in the margin is mine." to "A clean page."),
        "unwritten" to ("I have read the last line of every book but yours." to "There is room for one more chapter."),
        "broken_zodiac" to ("Four signs still answer when I call." to "Join the dots yourself."),
        "star-eater" to ("I have swallowed a thousand little suns." to "They were seeds all along."),
        "first_shadow" to ("I was here when the very first lamp went out." to "I remember the hand that lit it."),
        "hollow" to ("Leave the last page empty, Wren." to "What will you write?"),
        "wickless_knight" to ("Even without a flame, I keep my post." to "A light through the visor. At last."),
        "grandmother_mire" to ("Leave a little supper for the reeds." to "Not a crumb for the bog."),
        "mask_collector" to ("One bottle buys a new face." to "Take them. I forget which face was mine."),
        "iron_miller" to ("Hear the great wheel turn!" to "A twig between the teeth…"),
        "ashen_stag" to ("The heath still burns in my crown." to "Rain. I remember rain."),
        "bellkeeper" to ("One toll for the living. Two for the lost." to "Let the third be silence."),
        "black_beacon" to ("Your little stars will feed my lamp." to "Guide them home for me."),
        "hollow_antler" to ("My branches grow back harder." to "Spring has found the hollow."),
        "last_whisper" to ("What you send into the gorge comes back." to "Back… back…"),
        "exiled_warden" to ("I guarded this gate before the dusk." to "Beyond it waits the one who took my place."),
        "marsh_skater" to ("Catch the ripples!" to "Still water wins."),
        "ribbon_magpie" to ("A shiny thing for every bow!" to "Keep the ribbon."),
        "straw_crow" to ("The mill wants grain!" to "Scattered to the wind…"),
        "coal_salamander" to ("Warm your hands." to "Only ashes now."),
        "bone_lantern" to ("Lend me a spark." to "A little light goes far."),
        "salt_gull" to ("No landing here!" to "The gallery is yours."),
        "lantern_crab" to ("Mind the pincers." to "Back to the rock pools."),
        "acorn_sprite" to ("Duck!" to "Next year, an oak."),
        "chime_bat" to ("Sing into the dark." to "A clear note at last."),
        "bronze_raven" to ("Toll for the gate!" to "Paid in full."),
        "dusk_hound" to ("Turn back, traveler." to "The path is open."),
    )

    fun of(enemy: EnemyDef): EnemyStory = stories[enemy.id] ?: StoryActTwo.stories[enemy.id] ?: shortLines[enemy.id]?.let { (hello, farewell) ->
        EnemyStory(listOf(e(hello), n(enemy.blurb)),
            if (enemy.id == "hollow") listOf(e(farewell), w("Morning."),
                n("One word in gold. Below the last star, the first windows catch the sun. Wren closes her book."))
            else listOf(e(farewell)),
            listOf(w("I’ll watch the pattern more closely.")), listOf(n("Wren steps back."), w("I’ll return.")))
    } ?: EnemyStory(
        intro = listOf(n("${enemy.name} blocks the way."), n(enemy.blurb)),
        victory = listOf(w("That's one more star.")),
        defeat = listOf(e("Not today, scribe.")),
        flee = listOf(e("Run, scribe."), w("I'll be back!")),
    )
}
