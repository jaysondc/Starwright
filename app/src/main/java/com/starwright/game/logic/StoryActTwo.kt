package com.starwright.game.logic

/** Starwright's own dialogue for Act II, Midnight (chapters 11–20). */
internal object StoryActTwo {

    private fun n(t: String) = Line(Speaker.NARRATOR, t)
    private fun w(t: String) = Line(Speaker.WREN, t)
    private fun e(t: String) = Line(Speaker.ENEMY, t)

    val stories: Map<String, EnemyStory> = mapOf(
        // ---- 11: The Deepwood -------------------------------------------------------------
        "hush_bat" to EnemyStory(
            intro = listOf(n("Past the Dusk Gate the night is deeper, and the Deepwood swallows every sound."), e("Shhhh."), w("I've only just got here."), e("Shhhhhhh.")),
            victory = listOf(e("...squeak."), w("There. Was that so hard?")),
            defeat = listOf(e("Shhh. Sleep now.")),
            flee = listOf(e("Shhh..."), w("Fine, I'm going! Quietly!")),
        ),
        "night_heron" to EnemyStory(
            intro = listOf(n("A grey heron stands in the black stream, one leg tucked up, watching the water."), e("Words float by here, sometimes. I spear them."), w("Try spearing mine.")),
            victory = listOf(e("A fine catch... for you."), w("Thanks for the fishing lesson.")),
            defeat = listOf(e("Speared.")),
            flee = listOf(e("The stream will carry you back."), w("It will. With better words.")),
        ),
        "bramble_knight" to EnemyStory(
            intro = listOf(n("A suit of briar armor steps out between the trees, its visor full of leaves."), e("Halt. I swore to guard this wood."), w("From me? I'm here to light it."), e("An oath is an oath.")),
            victory = listOf(e("My oath... is kept... the wood is lit..."), w("You kept it well.")),
            defeat = listOf(e("The wood stays dark.")),
            flee = listOf(e("Go. My post is here."), w("I'll be back to relieve you.")),
        ),
        "hush_matron" to EnemyStory(
            intro = listOf(n("Every bat in the Deepwood turns to face one great shape hanging from an oak."), e("You're the noisy one my children told me about."), w("I'm the one bringing back the stars."), e("Stars are loud. Hush.")),
            victory = listOf(e("Such a racket... such a lovely racket..."), w("Sorry about the noise.")),
            defeat = listOf(e("Silence suits you.")),
            flee = listOf(e("Shhh, little one, run along."), w("I'll be loud again soon.")),
        ),
        "antlered_hush" to EnemyStory(
            intro = listOf(n("In a clearing ringed with silent trees, a stag of moss and moonlight lowers its antlers."), e("..."), w("You don't talk, do you?"), n("The whole wood holds its breath.")),
            victory = listOf(n("The stag bows its great head, and its antlers fill with stars."), e("...thank you."), w("The Deepwood is lit. Onward, into the dark.")),
            defeat = listOf(n("The wood is silent again.")),
            flee = listOf(n("The stag watches you go without a sound."), w("I'll come back louder.")),
        ),

        // ---- 12: Glowcap Hollows ----------------------------------------------------------
        "glowcap_shambler" to EnemyStory(
            intro = listOf(n("Under the roots the ground glows green, and a heap of mushrooms heaves itself upright."), e("Spore and spread, spore and spread..."), w("Not on my letters, you don't.")),
            victory = listOf(e("Spore... and... settle..."), w("Use them before they spread. Got it.")),
            defeat = listOf(e("Spread.")),
            flee = listOf(e("We'll spread while you're gone."), w("Then I'll be quick.")),
        ),
        "spore_bat" to EnemyStory(
            intro = listOf(n("A bat drops from the cave roof in a puff of glowing dust."), e("Shh... ah... ahh... CHOO!"), w("Bless you. Now hold still.")),
            victory = listOf(e("Sniff..."), w("Get some fresh air.")),
            defeat = listOf(e("Ah-choo.")),
            flee = listOf(e("Shh... ahh..."), w("I'm going before you sneeze again!")),
        ),
        "mine_wight" to EnemyStory(
            intro = listOf(n("A miner's lamp bobs through the tunnel, but there's no light in it, only cold."), e("Warm... you're so warm... give it here."), w("Get your own.")),
            victory = listOf(e("Warm at last..."), w("Rest easy, miner.")),
            defeat = listOf(e("Cold now. Like me.")),
            flee = listOf(e("The cold follows you."), w("Then I'll bring a lantern.")),
        ),
        "glowcap_herald" to EnemyStory(
            intro = listOf(n("The tallest glowcap in the hollows lifts its cap like a trumpet."), e("HEAR YE! The Crown is waking!"), w("Then I'd better hurry.")),
            victory = listOf(e("hear... ye..."), w("Heard.")),
            defeat = listOf(e("The Crown is awake!")),
            flee = listOf(e("FLEEING! HEAR YE!"), w("You don't have to tell everyone.")),
        ),
        "mycelial_crown" to EnemyStory(
            intro = listOf(n("At the bottom of the hollows, threads of white rise from every wall and gather into a crown."), e("Every root, every spore, every hollow is me. Where will you strike?"), w("Wherever you're brightest."), e("Then the whole cave will strike back.")),
            victory = listOf(e("The threads... let go..."), n("The glowcaps dim, and above the hollows a ring of stars shines through the earth."), w("Glowcap Hollows is lit.")),
            defeat = listOf(e("Rest in the soil, scribe.")),
            flee = listOf(e("You can't outrun the roots."), w("Then I'll uproot them.")),
        ),

        // ---- 13: The Frost Fen -----------------------------------------------------------
        "frost_lynx" to EnemyStory(
            intro = listOf(n("The fen has frozen in the middle of a ripple. A white cat pads across the ice."), e("Ooh, letters. Let me tie a few together."), w("Please don't.")),
            victory = listOf(e("Mrrp. Fine. Untied."), w("Thank you.")),
            defeat = listOf(e("All knotted up.")),
            flee = listOf(e("Run, run. I'll keep your knots."), w("Untie them while I'm gone!")),
        ),
        "rimeling" to EnemyStory(
            intro = listOf(n("A little frost spirit skates in circles, leaving trails that freeze letters to each other."), e("Wheee! Stick! Stick!"), w("They're not meant to stick.")),
            victory = listOf(e("Melty..."), w("Skate gently.")),
            defeat = listOf(e("Stuck forever!")),
            flee = listOf(e("Come skate again!"), w("Maybe when it's warmer.")),
        ),
        "fen_heron" to EnemyStory(
            intro = listOf(n("A heron gone white with frost stands over a hole in the ice."), e("The fish froze. Now I fish for words."), w("You'll find mine sharp.")),
            victory = listOf(e("A good catch, scribe."), w("Stay warm.")),
            defeat = listOf(e("Speared through the ice.")),
            flee = listOf(e("The ice remembers you."), w("So do I.")),
        ),
        "hoarfang" to EnemyStory(
            intro = listOf(n("An old lynx with frost in its fangs sits on a frozen stump and does not move."), e("I don't hurry, little scribe. And I don't stop."), w("Neither do I.")),
            victory = listOf(e("Well run... well run..."), w("You too.")),
            defeat = listOf(e("Patience wins.")),
            flee = listOf(e("I'll wait."), w("I know you will.")),
        ),
        "rime_widow" to EnemyStory(
            intro = listOf(n("In the middle of the fen hangs a web of ice, and in its heart, a spider of frost."), e("Every letter you hold, I can tie to another. Every word you need, I can freeze."), w("Then I'll find words you can't tie."), e("Come into my web, then.")),
            victory = listOf(e("My threads... thawing..."), n("The web melts, and the frozen ripple of the fen begins to move, carrying a line of stars."), w("The Frost Fen is lit.")),
            defeat = listOf(e("Caught.")),
            flee = listOf(e("The web will be waiting."), w("So will my words.")),
        ),

        // ---- 14: Sunken Bellhall ---------------------------------------------------------
        "drowned_bellringer" to EnemyStory(
            intro = listOf(n("Beneath the water, a drowned hall still rings. A ringer hauls at a rope that goes up into the dark."), e("DONG. Can't hear you. DONG."), w("I said, stop ringing!")),
            victory = listOf(e("Dong... dong..."), w("Peace and quiet.")),
            defeat = listOf(e("DONG.")),
            flee = listOf(e("DONG DONG DONG!"), w("I'm going, I'm going!")),
        ),
        "lamp_eater_eel" to EnemyStory(
            intro = listOf(n("Something long and dark slides between the pillars, mouth open, a faint glow in its belly."), e("Light... I smell light..."), w("Keep your mouth off my stars.")),
            victory = listOf(e("Full... too full..."), w("Serves you right.")),
            defeat = listOf(e("Delicious.")),
            flee = listOf(e("Bring me more light!"), w("Not for you.")),
        ),
        "silt_rimeling" to EnemyStory(
            intro = listOf(n("A rimeling crusted with silt bumps along the drowned floor."), e("Stick... stick... blub."), w("Even down here?")),
            victory = listOf(e("Blub..."), w("Float on.")),
            defeat = listOf(e("Stuck. Blub.")),
            flee = listOf(e("Blub blub!"), w("Bye!")),
        ),
        "deep_ringer" to EnemyStory(
            intro = listOf(n("At the end of the hall, the head ringer stands under the biggest rope of all."), e("YOU WILL HEAR NOTHING BUT THE BELL."), w("I'll hear my own words, thanks.")),
            victory = listOf(e("The bell... rests..."), w("And so can you.")),
            defeat = listOf(e("ONLY THE BELL.")),
            flee = listOf(e("THE BELL WILL CALL YOU BACK."), w("I'll come when I'm ready.")),
        ),
        "bell_below" to EnemyStory(
            intro = listOf(n("At the bottom of the hall hangs a bell as big as a house, rising and falling with the tide."), e("When the tide is high, nothing reaches me. When it's low... well."), w("Then I'll wait for the low tide."), e("Or pull it out yourself, if you can.")),
            victory = listOf(e("BONNNG..."), n("The great bell rings once more, and the sound carries all the way up to the sky, where a constellation answers."), w("Sunken Bellhall is lit.")),
            defeat = listOf(e("The tide comes in.")),
            flee = listOf(e("The tide will turn."), w("So will I.")),
        ),

        // ---- 15: Thicket of Thorns -------------------------------------------------------
        "briar_knight" to EnemyStory(
            intro = listOf(n("The thicket closes in. A bramble knight stands in the only gap, thorns bristling."), e("Strike me if you dare. I bite back."), w("I'll take the scratches.")),
            victory = listOf(e("A brave strike..."), w("And a brave knight.")),
            defeat = listOf(e("Thorned.")),
            flee = listOf(e("Retreat is wise."), w("For now.")),
        ),
        "thorn_sow" to EnemyStory(
            intro = listOf(n("A sow the size of a cart blocks the path, staring, a back full of briars."), e("..."), w("Hello?"), e("...SNORT.")),
            victory = listOf(e("Snorf..."), w("Good pig. Big pig.")),
            defeat = listOf(e("SNORT.")),
            flee = listOf(e("Snort?"), w("Not today, pig.")),
        ),
        "briar_shambler" to EnemyStory(
            intro = listOf(n("A heap of mushrooms tangled in briars lurches across the path."), e("Spore and stab, spore and stab..."), w("That's worse than before.")),
            victory = listOf(e("Settle..."), w("Stay out of the briars.")),
            defeat = listOf(e("Stabbed and spored.")),
            flee = listOf(e("Spread while she's gone!"), w("I heard that!")),
        ),
        "sir_thistle" to EnemyStory(
            intro = listOf(n("In a ring of rose-briars waits a knight in thistle armor, sword planted in the ground."), e("I am Sir Thistle. Every blow you strike will cost you."), w("Then I'll make each one count.")),
            victory = listOf(e("Well struck, scribe. Pass."), w("Thank you, Sir Thistle.")),
            defeat = listOf(e("Yield.")),
            flee = listOf(e("Return when you are ready."), w("I will.")),
        ),
        "briar_duke" to EnemyStory(
            intro = listOf(n("At the heart of the thicket, on a throne of roses, sits a duke in a robe of thorns."), e("Every path in my thicket has a price, little scribe. Will you pay it?"), w("If that's what it costs to light your sky."), e("Then pay.")),
            victory = listOf(e("The price... is paid..."), n("The briars part, and the thicket's roses open under a ring of new stars."), w("Thicket of Thorns is lit.")),
            defeat = listOf(e("Too dear for you.")),
            flee = listOf(e("Come back with a fuller purse."), w("I'll come back with fuller words.")),
        ),

        // ---- 16: Moth Cathedral ----------------------------------------------------------
        "moth_acolyte" to EnemyStory(
            intro = listOf(n("Moths in hooded robes fill the pews of a ruined cathedral, humming."), e("Hush, sister. We pray to the candle. Deeds mean nothing here."), w("Then I'll tell you how I feel instead.")),
            victory = listOf(e("Such feeling..."), w("You should try it.")),
            defeat = listOf(e("Pray with us.")),
            flee = listOf(e("The candle forgives you."), w("I'll be back to light it.")),
        ),
        "belfry_bat" to EnemyStory(
            intro = listOf(n("A bat hangs upside down from the cathedral's broken bell."), e("SHHH! This is a holy place!"), w("You're the loudest thing in it.")),
            victory = listOf(e("Shh..."), w("Amen.")),
            defeat = listOf(e("Silence.")),
            flee = listOf(e("And stay quiet!"), w("No promises.")),
        ),
        "spire_gargoyle" to EnemyStory(
            intro = listOf(n("A stone gargoyle on the cathedral roof turns its head with a grinding sound."), e("Names are noise. I hear none of them."), w("Then I'll use other words.")),
            victory = listOf(e("...heard that."), w("Good.")),
            defeat = listOf(e("Nameless.")),
            flee = listOf(e("Grind."), w("Grind to you too.")),
        ),
        "censer_moth" to EnemyStory(
            intro = listOf(n("Grey smoke curls down the aisle from a censer swung by a great moth."), e("Breathe, child. Let the smoke mend what you break."), w("It mends you, not me.")),
            victory = listOf(e("The smoke... clears..."), w("Finally.")),
            defeat = listOf(e("Breathe deep.")),
            flee = listOf(e("Go in peace."), w("And come back in pieces? No thanks.")),
        ),
        "moth_abbess" to EnemyStory(
            intro = listOf(n("Before the altar, under a candle that went out long ago, the Moth Abbess spreads her grey wings."), e("We pray to the cold candle, child. Tell me your feelings. Your deeds I will not hear."), w("I feel like lighting that candle."), e("Then feel it with all your heart.")),
            victory = listOf(e("The candle... it's lit..."), n("A small flame catches on the old wick, and through the cathedral's rose window a constellation glows."), w("Moth Cathedral is lit.")),
            defeat = listOf(e("Kneel, and be still.")),
            flee = listOf(e("The candle waits."), w("So does the match.")),
        ),

        // ---- 17: The Rookery (set piece) -------------------------------------------------
        "rook_parliament" to EnemyStory(
            intro = listOf(
                n("High in a dead tree, five rooks sit on one long perch. Between them a clockwork owlet ticks, used as a gavel."),
                e("The Parliament is in session! The scribe wishes to speak?"),
                w("Let the owlet go, and give back the stars."),
                e("Motion denied! The first rook has the floor, and it hears no names."),
            ),
            victory = listOf(
                e("The Parliament... is dismissed..."),
                n("The rooks scatter into the night. The little owlet shakes itself, ticks twice, and hops onto Wren's shoulder."),
                w("Hello, Pip. Shall we go find some stars?"),
            ),
            defeat = listOf(e("Motion carried. The scribe is silenced.")),
            flee = listOf(e("The scribe yields the floor!"), w("Only for a recess.")),
        ),

        // ---- 18: The Weeping Mines -------------------------------------------------------
        "deep_wight" to EnemyStory(
            intro = listOf(n("Rust weeps down the walls of the mine. Something with a dead lamp crouches over a pile of shiny things."), e("Shiny... your stars are shiny... mine now."), w("Hands off.")),
            victory = listOf(e("My shinies..."), w("Not yours. Never were.")),
            defeat = listOf(e("All mine.")),
            flee = listOf(e("Leave the shinies!"), w("Not a chance.")),
        ),
        "mine_rook" to EnemyStory(
            intro = listOf(n("A rook hops along an ore cart, eyeing the stars on Wren's board."), e("Caw! The Parliament never paid this well!"), w("You're not getting paid in my stars.")),
            victory = listOf(e("Caw... fine..."), w("Find honest work.")),
            defeat = listOf(e("Caw caw! Rich!")),
            flee = listOf(e("Caw! Leave the shinies!"), w("Nope.")),
        ),
        "pit_eel" to EnemyStory(
            intro = listOf(n("A flooded shaft gurgles, and a lamp-eater slides out of it."), e("Light... down here... at last..."), w("Not for eating.")),
            victory = listOf(e("Burp..."), w("Ugh.")),
            defeat = listOf(e("Delicious.")),
            flee = listOf(e("Come back with more light!"), w("I'll come back with more words.")),
        ),
        "ore_wight" to EnemyStory(
            intro = listOf(n("In the deepest seam, a wight crusted in iron ore guards a heap of stolen stars."), e("Short words bounce off me. Your stars go in my pile."), w("Long words, then. And I'm taking that pile.")),
            victory = listOf(e("Cracked... my pile..."), w("Back to the sky they go.")),
            defeat = listOf(e("Mine.")),
            flee = listOf(e("My pile grows while you're gone."), w("And it'll shrink when I'm back.")),
        ),
        "foreman_of_rust" to EnemyStory(
            intro = listOf(n("At the bottom of the mine, beside a strongbox stuffed with stars, stands a foreman made of rust and rivets."), e("Every star that falls in my mine is mine. That's the rule."), w("Then I'm changing the rule."), e("Over my rusted body.")),
            victory = listOf(e("The box... it's open..."), n("The strongbox bursts, and a river of stars pours up the shafts and out into the sky."), w("The Weeping Mines are lit.")),
            defeat = listOf(e("Back to work, scribe.")),
            flee = listOf(e("Shift's not over!"), w("Mine is, for now.")),
        ),

        // ---- 19: The Starless Lake -------------------------------------------------------
        "still_water" to EnemyStory(
            intro = listOf(n("The lake is perfectly still. Then part of it stands up."), e("Murmur, murmur. Your letters forget themselves here."), w("Mine have good memories.")),
            victory = listOf(e("Murmur..."), w("Rest, still water.")),
            defeat = listOf(e("Forgotten.")),
            flee = listOf(e("Forget us..."), w("I won't.")),
        ),
        "lake_eel" to EnemyStory(
            intro = listOf(n("Something glows deep in the lake, and an eel rises with a belly full of swallowed stars."), e("Mmm. You have more. I can smell them."), w("You've had plenty.")),
            victory = listOf(e("Hic..."), n("A few swallowed stars float free and drift upward."), w("There you go.")),
            defeat = listOf(e("Delicious.")),
            flee = listOf(e("Bring more stars!"), w("Not for you.")),
        ),
        "lake_heron" to EnemyStory(
            intro = listOf(n("A heron wades the starless shallows, stirring the water with every step."), e("The letters here are mud. I stir them and see what floats."), w("Stir away. I'll spell anyway.")),
            victory = listOf(e("A good stir..."), w("A good fight.")),
            defeat = listOf(e("Sunk.")),
            flee = listOf(e("The mud keeps your footprints."), w("I'll walk back over them.")),
        ),
        "undertow" to EnemyStory(
            intro = listOf(n("Beneath the lake's skin a current pulls, and it rises into a shape that's all pull and no face."), e("Down. Come down. It's easy."), w("It's never easy.")),
            victory = listOf(e("Let... go..."), w("I'm staying up here.")),
            defeat = listOf(e("Down you go.")),
            flee = listOf(e("You'll come back down."), w("Only to pull you up.")),
        ),
        "starless_lake" to EnemyStory(
            intro = listOf(n("The whole lake rises in a dark wave, and deep inside it, a thousand drowned stars flicker."), e("They fell, and I caught them. They're mine to drink."), w("They're the sky's. Give them back."), e("Come and take them.")),
            victory = listOf(e("So... bright..."), n("The lake breaks like a mirror, and every drowned star rises at once, a whole constellation pouring upward."), w("The Starless Lake is lit.")),
            defeat = listOf(e("Sink, little star.")),
            flee = listOf(e("The lake will wait."), w("It won't have to wait long.")),
        ),

        // ---- 20: Midnight Spire ----------------------------------------------------------
        "tower_gargoyle" to EnemyStory(
            intro = listOf(n("The Midnight Spire rises out of the dark, its stair guarded by gargoyles the size of houses."), e("NAMES ARE NOISE."), w("You've said that before. Your little cousin did, anyway.")),
            victory = listOf(e("...HEARD."), w("Good.")),
            defeat = listOf(e("NAMELESS.")),
            flee = listOf(e("GRIND."), w("I'll be back up these stairs.")),
        ),
        "spire_acolyte" to EnemyStory(
            intro = listOf(n("A moth acolyte kneels on the spire stair, praying toward the top."), e("Turn back. Mother does not want visitors."), w("She's getting one anyway.")),
            victory = listOf(e("Forgive me, Mother..."), w("She'll understand.")),
            defeat = listOf(e("Mother will be pleased.")),
            flee = listOf(e("Mother sees all."), w("Then she'll see me coming back.")),
        ),
        "spire_knight" to EnemyStory(
            intro = listOf(n("A bramble knight with briars black as the sky bars the stair."), e("I am sworn to the Night Mother. Strike me and bleed."), w("I'll bleed a little. You'll fall.")),
            victory = listOf(e("My oath... broken..."), w("Swear a better one.")),
            defeat = listOf(e("For the Mother.")),
            flee = listOf(e("Flee, and live."), w("I'll do both.")),
        ),
        "spire_warden" to EnemyStory(
            intro = listOf(n("At the top of the stair crouches the biggest gargoyle of all, cracked and mended a hundred times."), e("Every crack you make, I mend. You will tire first."), w("Not if I hit hard enough.")),
            victory = listOf(e("Too many... cracks..."), w("Sorry. I had to.")),
            defeat = listOf(e("Mended.")),
            flee = listOf(e("I'll mend while you rest."), w("Then I'll rest fast.")),
        ),
        "night_mother" to EnemyStory(
            intro = listOf(
                n("At the top of the Midnight Spire, the night itself sits on a throne, wearing a crown of dead stars."),
                e("So you're the little scribe who's been relighting my sky."),
                w("It was never yours."),
                e("Every star goes dark in the end, child. I only hold them while they sleep. And I don't listen to what you do."),
                w("Then listen to this."),
            ),
            victory = listOf(
                e("You... you'd wake them all..."),
                n("The crown of dead stars shatters, and every one of them flies up to its place. The whole midnight sky blazes."),
                w("Midnight is lit. Now, before dawn, the last of the dark."),
            ),
            defeat = listOf(e("Sleep, child. Every light does.")),
            flee = listOf(e("Run down your little stair. The night is patient."), w("So am I.")),
        ),
    )
}
