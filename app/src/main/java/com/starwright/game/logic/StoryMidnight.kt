package com.starwright.game.logic

/** Act II, Midnight: the dialogue of chapters 11–20. Generated from docs/ACT_*_CHAPTER_*.md by tools/story_script.py: edit those. */
internal object StoryMidnight {

    private fun n(t: String) = Line(Speaker.NARRATOR, t)
    private fun w(t: String) = Line(Speaker.WREN, t)
    private fun e(t: String) = Line(Speaker.ENEMY, t)

    val stories: Map<String, EnemyStory> = chapter11() + chapter12() + chapter13() + chapter14() + chapter15() + chapter16() + chapter17() + chapter18() + chapter19() + chapter20()

    /** The Deepwood */
    private fun chapter11() = mapOf(
        "hush_bat" to EnemyStory(
            intro = listOf(
                n("Two high notes. One low."),
                w("I can do that one!"),
                e("Shh!"),
                w("You called me!"),
                e("I was asleep."),
            ),
            victory = listOf(
                e("How am I supposed to sleep? I'm glowing!"),
                w("Close your eyes."),
                e("I have. My eyelids glow."),
            ),
        ),
        "bark_beetle" to EnemyStory(
            intro = listOf(
                w("Have you heard a little whistle?"),
                e("All night long. Right through my bedroom wall."),
                w("Which tree's yours?"),
                e("You're leaning on it."),
            ),
            victory = listOf(
                e("That's my house down there. See the little door?"),
                w("Yes."),
                e("Close it."),
            ),
        ),
        "night_heron" to EnemyStory(
            intro = listOf(
                e("If you hear a whistle, tell me. I've been trying to catch it."),
                w("That's a star. What do you want with it?"),
                e("It's small. That's all I need."),
                w("Well, you can't. I heard it first."),
            ),
            victory = listOf(
                e("Well. Look at all the things I could have eaten."),
            ),
        ),
        "hush_matron" to EnemyStory(
            intro = listOf(
                e("Do you have any idea how hard it is to get a hundred bats to settle?"),
                w("Have you tried lying down first? Works for me."),
                e("I've tried everything. Now I'm asking you very nicely to leave."),
            ),
            victory = listOf(
                e("Where's my boy?"),
                w("The cross one? Just below you."),
                e("His feet are cold. Put him under my wing."),
            ),
        ),
        "duskmouse" to EnemyStory(
            intro = listOf(
                e("Leave that little light alone. I found it."),
                w("What little light?"),
                e("The one I didn't tell you about."),
            ),
            victory = listOf(
                e("Oh! Can I keep this light?"),
                w("That's you."),
                e("Can I keep it?"),
            ),
        ),
        "bramble_knight" to EnemyStory(
            intro = listOf(
                e("No passage. His Grace has ordered me to guard this path."),
                w("How long have you been here?"),
                e("I've had a blackbird nest in my elbow six years running."),
            ),
            victory = listOf(
                e("Mind where you put me. My blackbird's due back any day."),
                w("I'll leave your elbow sticking out."),
            ),
        ),
        "voiceless_hart" to EnemyStory(
            intro = listOf(
                n("A hoof taps twice, then once."),
                w("You've heard it too? WHERE?"),
                n("The Hart flinches at the shout and lowers its antlers."),
            ),
            victory = listOf(
                n("The new star blinks twice, then once, right over Wren's feet."),
                w("Down there? Thank you. HELLO?"),
            ),
        ),
        "antlered_hush" to EnemyStory(
            intro = listOf(
                e("That sound will bring the hunters. I keep this wood quiet for my fawns."),
                w("It's only three notes."),
                e("And how far did you follow them?"),
                w("Ever so far. It's a very good tune."),
            ),
            victory = listOf(
                e("Listen. Can you hear my herd?"),
                w("No."),
                e("Good. Then at least that part still works."),
                n("Two high notes. One low. From under Wren's feet."),
                w("Hello down there!"),
                e("Quietly."),
                w("HELLO DOWN THERE. That was my quiet one."),
            ),
        ),
    )

    /** Glowcap Hollows */
    private fun chapter12() = mapOf(
        "glowcap_shambler" to EnemyStory(
            intro = listOf(
                w("Do any of these mushrooms whistle?"),
                e("We breathe through the little holes under our caps."),
                w("Is that a yes?"),
                e("Only when the wind's right."),
            ),
            victory = listOf(
                e("I've shaken spores all over the sky!"),
                w("Nobody'll notice. They look just like little stars."),
                e("Wait till they sprout."),
            ),
        ),
        "puffball_imp" to EnemyStory(
            intro = listOf(
                e("One puff and you'll have a garden growing out of your hood."),
                w("What sort of garden?"),
                e("Mushrooms."),
                w("Do I have to water them?"),
            ),
            victory = listOf(
                e("It's bone dry up here."),
                w("There's a cloud coming."),
                e("It's going round me!"),
            ),
        ),
        "spore_bat" to EnemyStory(
            intro = listOf(
                n("Two high squeaks. One enormous sneeze."),
                w("Oh. I was so sure this time."),
            ),
            victory = listOf(
                e("Oh, it's lovely up here. I can breathe agai…"),
                n("Achoo!"),
            ),
        ),
        "glowcap_herald" to EnemyStory(
            intro = listOf(
                e("All rise for the Mycelial Crown!"),
                w("I'm already standing."),
                e("Then rise higher!"),
            ),
            victory = listOf(
                e("I meant on tiptoe!"),
            ),
        ),
        "cave_slug" to EnemyStory(
            intro = listOf(
                w("Excuse me. There's something shining through your middle."),
                e("I ate the light out of a lamp."),
                w("Did it whistle?"),
                e("No. It sizzled."),
            ),
            victory = listOf(
                e("If you want that flame back, it'll be a day or two."),
                w("I'll keep looking, thank you."),
            ),
        ),
        "mine_wight" to EnemyStory(
            intro = listOf(
                e("A slug ate my flame. All I've got is the lamp."),
                w("The slug's up in the sky. I'll send you after it."),
                e("Just send the slug back!"),
            ),
            victory = listOf(
                e("Found the slug. When do I get my flame back?"),
                w("Give it a day or two."),
            ),
        ),
        "spore_queen" to EnemyStory(
            intro = listOf(
                e("Do you know how many mushrooms you're standing on?"),
                w("Two? One under each foot?"),
                e("Several thousand."),
            ),
            victory = listOf(
                e("Move your left foot, please."),
                w("You can see them from there?"),
                e("I can hear the complaints."),
            ),
        ),
        "mycelial_crown" to EnemyStory(
            intro = listOf(
                e("We hear everything that touches our threads."),
                w("Then you must know who's whistling."),
                e("A little star fell down a crack. We've been feeding it."),
                w("It's been calling for help. Let it out."),
                e("It's settling in. Hands off our roots."),
            ),
            victory = listOf(
                e("We said hands off the roots! You've brought the whole colony."),
                w("And there's the little one! Up you go, love. You do want to go up?"),
                n("A small, wobbly whistle."),
                e("She fell a very long way. She's afraid of heights."),
                w("My pocket's nice and low. Mind the hole. I lost a button through it."),
                n("The star slips into Wren's pocket. Two high notes. One low."),
                w("Button? You like that? Button it is."),
            ),
        ),
    )

    /** The Frost Fen */
    private fun chapter13() = mapOf(
        "frost_lynx" to EnemyStory(
            intro = listOf(
                e("There's something moving in your pocket."),
                w("That's Button."),
                e("She's coming out of the bottom."),
                w("I know. I need some thread. Stop drooling."),
            ),
            victory = listOf(
                e("I was only looking."),
                w("You can see much farther now."),
                e("I preferred close up."),
            ),
        ),
        "snow_midge" to EnemyStory(
            intro = listOf(
                w("Do you know who spins the finest thread here?"),
                e("Oh, yes. Half my family are stuck to it."),
            ),
            victory = listOf(
                e("Can you see me?"),
                w("Just."),
                e("I shall have to blink."),
            ),
        ),
        "rimeling" to EnemyStory(
            intro = listOf(
                e("I can seal that hole in your pocket."),
                w("With ice?"),
                e("It's held the pond together for years."),
                w("She'd freeze to the lining."),
            ),
            victory = listOf(
                e("There's a great big hole in my pond!"),
                w("Now we've both got one."),
            ),
        ),
        "hoarfang" to EnemyStory(
            intro = listOf(
                e("I can smell a star."),
                w("Can you smell a spider?"),
                e("Yes."),
                w("Where?"),
                e("Right behind you."),
                w("Very funny."),
            ),
            victory = listOf(
                e("Well, now I can see it too."),
                w("Is it still behind me?"),
                e("It's been behind you for quite some time."),
            ),
        ),
        "iceback_toad" to EnemyStory(
            intro = listOf(
                w("How do you keep warm?"),
                e("I sit on a hot rock till spring."),
            ),
            victory = listOf(
                e("My rock! Someone's sat on my rock!"),
            ),
        ),
        "fen_heron" to EnemyStory(
            intro = listOf(
                e("Hold still. You've a thread trailing behind you."),
                w("Oh, good. Is there much of it?"),
            ),
            victory = listOf(
                e("All the way across the fen. There's a spider on the other end."),
            ),
        ),
        "glass_mammoth" to EnemyStory(
            intro = listOf(
                w("What a lovely tail. Could I borrow one strand?"),
                e("It's spun glass. You'll cut yourself."),
            ),
            victory = listOf(
                e("Be careful where you put me. If I fall, I'll shatter."),
                w("Then I'll put you over a nice deep bit of snow."),
            ),
        ),
        "rime_widow" to EnemyStory(
            intro = listOf(
                e("Pull all you like. The more you struggle, the tighter it gets."),
                w("Oh, lovely. You've stitched my pocket shut."),
                e("I'm trying to eat you."),
                w("Could you do the other one first?"),
            ),
            victory = listOf(
                e("You've hung me by my own thread."),
                w("And I can't get my pocket open."),
                n("Two very muffled high notes."),
                w("Oh, just a minute!"),
                e("There's a bell at the bottom of the fen. Its edge will cut anything."),
                w("Even this?"),
                e("Especially this. That's how I lost half my web."),
            ),
            arrival = listOf(
                n("A frozen lark drops out of the web. Wren tucks it under her scarf until it thaws."),
                n("It wakes up and corrects her whistling."),
                w("I liked you better frozen."),
            ),
        ),
    )

    /** Sunken Bellhall */
    private fun chapter14() = mapOf(
        "drowned_bellringer" to EnemyStory(
            intro = listOf(
                e("Come to hear the bell?"),
                w("Just the edge. I need to cut my pocket open."),
                e("Hands off. I'm in the middle of a peal."),
            ),
            victory = listOf(
                e("It's so quiet up here. Where's my bell?"),
                w("Still down there."),
                e("Then who's going to ring it?"),
                w("Me, if you don't mind."),
            ),
        ),
        "bell_crab" to EnemyStory(
            intro = listOf(
                w("Would you snip this thread?"),
                e("I don't do alterations."),
            ),
            victory = listOf(
                e("My shell's down there."),
                w("I could send it up after you."),
                e("And have it shining at me? Leave it."),
            ),
        ),
        "lamp_eater_eel" to EnemyStory(
            intro = listOf(
                e("What's in the pocket?"),
                w("Lint."),
                n("Two high notes. One low."),
                w("Very musical lint."),
            ),
            victory = listOf(
                e("I can see a thousand dinners."),
                w("Best keep your mouth closed. They're neighbours."),
            ),
        ),
        "deep_ringer" to EnemyStory(
            intro = listOf(
                e("You can only reach the great bell at low tide."),
                w("When's that?"),
                e("Just missed it."),
                w("I'll wait. Have you got a cushion?"),
                e("You're not camping by my bell!"),
            ),
            victory = listOf(
                e("Hang on. The tide's going out again."),
                w("Already?"),
                e("Well, hurry up!"),
            ),
        ),
        "drowned_chorister" to EnemyStory(
            intro = listOf(
                e("I sing the note that sets the bell ringing."),
                w("Can you sing the note that makes it hold still?"),
            ),
            victory = listOf(
                e("I can't hear the others."),
                w("Listen downwards."),
                e("Oh. There they are. Still flat."),
            ),
        ),
        "silt_rimeling" to EnemyStory(
            intro = listOf(
                w("Is that the bell under all this mud?"),
                e("That's my ceiling."),
            ),
            victory = listOf(
                e("Nice view. No ceiling, though."),
            ),
        ),
        "ninth_bell" to EnemyStory(
            intro = listOf(
                e("Touch me and eight others answer."),
                w("You all live together?"),
                e("Unfortunately."),
            ),
            victory = listOf(
                e("At last. A room of my own."),
                n("Eight faint chimes."),
                e("Oh, for pity's sake."),
            ),
        ),
        "bell_below" to EnemyStory(
            intro = listOf(
                e("Nobody rings me without a very good reason."),
                w("I only need your edge for a minute. It's for my pocket."),
                e("I've had better reasons."),
            ),
            victory = listOf(
                n("The last silk thread snaps. Button whistles from the open pocket. Two high notes. One low."),
                w("Oh, Button. I missed that."),
                e("Did you keep the pocket?"),
                w("Most of it. The hole's still there."),
                e("Try the thicket. There's a finch there who can stitch it properly."),
                w("Does she eat people?"),
                e("Little seeds, mainly."),
            ),
        ),
    )

    /** Thicket of Thorns */
    private fun chapter15() = mapOf(
        "briar_knight" to EnemyStory(
            intro = listOf(
                e("No sharp points in the Duke's garden."),
                w("You're all sharp points."),
                e("Mine are official."),
            ),
            victory = listOf(
                e("Now look. That's five more points."),
                w("Are those official?"),
            ),
        ),
        "needle_finch" to EnemyStory(
            intro = listOf(
                w("Can you mend this pocket without sewing the star in?"),
                e("Hold still. One peck and it's done."),
                w("Ow!"),
                e("You moved."),
            ),
            victory = listOf(
                e("I hadn't bitten off the thread!"),
                w("Is that why my coat's riding up?"),
            ),
        ),
        "thorn_sow" to EnemyStory(
            intro = listOf(
                e("Keep off my seedlings."),
                w("I'm trying. That finch still has me on a string."),
            ),
            victory = listOf(
                e("Put me down before the piglets see."),
                w("Too late."),
                e("Oh. They all want a go."),
            ),
        ),
        "sir_thistle" to EnemyStory(
            intro = listOf(
                e("What have you done to the royal seamstress?"),
                w("The finch is up there. I'm still attached. Could you cut the thread?"),
                e("Not till you bring her back."),
            ),
            victory = listOf(
                e("I can reach the finch's thread from here. Shall I?"),
                w("Yes, please."),
                n("Snip."),
                w("Oh, that's better. Look, Button. She mended the hole!"),
            ),
        ),
        "sap_leech" to EnemyStory(
            intro = listOf(
                e("Spare a drop of sap for a traveller?"),
                w("Do I look like a tree?"),
                e("I've made mistakes before."),
            ),
            victory = listOf(
                e("Definitely not a tree."),
            ),
        ),
        "briar_shambler" to EnemyStory(
            intro = listOf(
                w("Oh, you're from the mushroom caves!"),
                e("I got a bit tangled coming through the hedge."),
            ),
            victory = listOf(
                e("My brambles! They've all come off!"),
                w("Better?"),
                e("I was growing rather fond of the spikes."),
            ),
        ),
        "rose_knight" to EnemyStory(
            intro = listOf(
                e("You may have one rose. Which do you fancy?"),
                w("The pink one on top."),
                e("That's my head."),
            ),
            victory = listOf(
                e("I'm a star!"),
                w("You're blushing."),
                e("I'm a rose."),
            ),
        ),
        "briar_duke" to EnemyStory(
            intro = listOf(
                e("I want the little light for my buttonhole."),
                w("She's called Button. She doesn't do up coats."),
                e("Name your price."),
                w("No. My pocket's cold without her."),
            ),
            victory = listOf(
                e("You've put me higher than my own rose."),
                w("It suits you."),
                n("A small, worried whistle from Wren's pocket."),
                w("Button doesn't like heights. Is there somewhere she could shine down here?"),
                e("The moths have a candle that won't light. Just beyond the wall."),
                w("Button? Shall we go and see?"),
            ),
        ),
    )

    /** Moth Cathedral */
    private fun chapter16() = mapOf(
        "moth_acolyte" to EnemyStory(
            intro = listOf(
                e("You must cover that light."),
                w("That's Button. She lives in my pocket."),
                e("There are six hundred moths in here."),
                w("She likes company."),
            ),
            victory = listOf(
                e("All six hundred moths are circling me!"),
                w("You're doing beautifully. Keep them busy."),
            ),
        ),
        "candle_moth" to EnemyStory(
            intro = listOf(
                e("Has the candle come back on?"),
                w("Not yet. How do you light it?"),
                e("Nobody knows. We're very good at putting it out."),
            ),
            victory = listOf(
                e("I'm on fire!"),
                w("You're shining."),
                e("I can tell the difference. I've had a lot of practice."),
            ),
        ),
        "belfry_bat" to EnemyStory(
            intro = listOf(
                n("Two high notes from Wren's pocket. One low."),
                e("Stop that whistling."),
                w("She's trying to find the other little lights."),
                e("Well, she can look somewhere else. I'm trying to sleep."),
            ),
            victory = listOf(
                e("Oh. A whole lot of little lights are whistling back."),
                w("Where?"),
                e("Down in the rookery."),
            ),
        ),
        "censer_moth" to EnemyStory(
            intro = listOf(
                e("Get back behind the smoke."),
                w("I can't see my hand. Out of the way."),
                e("Good. Then the flock can't see your pocket."),
            ),
            victory = listOf(
                e("My smoke's made a little ring round me."),
                w("Very fetching."),
                e("It's supposed to be down there."),
            ),
        ),
        "choir_wisp" to EnemyStory(
            intro = listOf(
                w("Could you sing something quiet? Button's trying to sleep."),
                e("This is a cathedral."),
                w("A little bit quiet?"),
            ),
            victory = listOf(
                e("Is this far enough away?"),
                w("Oh, don't stop. She likes it now."),
            ),
        ),
        "spire_gargoyle" to EnemyStory(
            intro = listOf(
                e("I'm holding this roof up."),
                w("All by yourself?"),
                e("Well, there's the one opposite. But he's mostly decorative."),
            ),
            victory = listOf(
                e("Oh, he's managing."),
                w("There you go."),
                e("Don't you dare tell him."),
            ),
        ),
        "pale_cantor" to EnemyStory(
            intro = listOf(
                e("You used to sing here."),
                w("I used to come for the biscuits."),
                e("We used to give you a biscuit to stop singing."),
            ),
            victory = listOf(
                e("I can still hear you."),
                w("I know. I'm on the second verse."),
            ),
        ),
        "moth_abbess" to EnemyStory(
            intro = listOf(
                e("You wish to give us a new flame?"),
                w("Just a little one. Could she sit on your candle?"),
                e("The flock needs to see her. Top of the great window. Forty feet up."),
                n("A faint whistle comes from inside Wren's pocket."),
                w("She's changed her mind."),
                e("But my flock needs a light to follow."),
                w("How do they feel about you?"),
            ),
            victory = listOf(
                e("Oh. My whole flock's coming up to meet me."),
                w("Shall I shoo them off?"),
                e("Leave them. It's been a long time since we were all together."),
                w("Where could Button live that's nice and low?"),
                e("The rooks have nests right down in the grass. Mind what you tell them. They write everything down."),
            ),
        ),
    )

    /** The Rookery */
    private fun chapter17() = mapOf(
        "ink_rook" to EnemyStory(
            intro = listOf(
                e("Name?"),
                w("Wren."),
                e("Species?"),
                w("I'm a girl."),
                e("That's what you all say till the feathers come in."),
            ),
            victory = listOf(
                e("What did you put down for me?"),
                w("Star."),
                e("In ink?"),
            ),
        ),
        "nest_guard" to EnemyStory(
            intro = listOf(
                e("No touching the eggs."),
                w("That one's shivering."),
                e("Of course it is. Somebody's stolen its star."),
                w("I've got a star."),
                e("I'll bet you have."),
            ),
            victory = listOf(
                e("I've got every nest under guard now."),
                w("See anybody stealing?"),
                e("Two carts full of stars. Heading for the mines."),
            ),
        ),
        "quill_chick" to EnemyStory(
            intro = listOf(
                e("Can I hold your little star?"),
                w("Only if she comes to you."),
                n("Two high notes. One low."),
                e("She said yes!"),
                w("That's also how she says no. Give her a minute."),
            ),
            victory = listOf(
                e("Mum! Look how far I flew!"),
                w("Do you want me to tell her how?"),
                e("No."),
            ),
        ),
        "black_magistrate" to EnemyStory(
            intro = listOf(
                e("You are charged with disturbing the peace."),
                w("Which time?"),
                e("You may find it easier to plead once for the whole evening."),
            ),
            victory = listOf(
                e("I sentence you to bring me down immediately."),
                w("Can I do it in the morning?"),
            ),
        ),
        "rook_parliament" to EnemyStory(
            intro = listOf(
                e("Miss Wren. State your business."),
                w("My friend Button needs a bed. She could help that cold egg hatch."),
                w("And would you mind putting that little owl down?"),
                e("Pip is the gavel."),
                w("He's got his eyes shut."),
                e("He knows what's coming."),
                w("Pip, duck."),
            ),
            phases = listOf(
                e("Second speaker. Strike “hatch” from the record. No verbs."),
                e("Third speaker. I object to “little.” No adjectives."),
                e("Fourth speaker. Kindly use words of five letters or more."),
                e("The Chair will hear no names. Give me a moment to recover."),
            ),
            victory = listOf(
                e("Where is our gavel?"),
                w("Pip's coming with me. He's had enough banging."),
                e("How are we to call for order?"),
                w("Try shouting."),
                n("Button hops out of Wren's pocket and settles beside the shivering egg in the bottom nest."),
                w("Button? Are you sure?"),
                n("Two high notes. One low. A tiny whistle answers from inside the egg."),
                e("We shall enter her as resident warmer. With leave to come and go."),
                w("Night night, Button."),
                w("Now. Who took your other stars?"),
                e("The Foreman of Rust. He claims everything that falls belongs to the mines."),
            ),
        ),
    )

    /** The Weeping Mines */
    private fun chapter18() = mapOf(
        "deep_wight" to EnemyStory(
            intro = listOf(
                e("Anything that falls down this shaft belongs to the Foreman."),
                w("What if I fall down it?"),
                e("He'd have to find you work."),
            ),
            victory = listOf(
                e("Am I still on the clock?"),
                w("I'd put in for night pay."),
            ),
        ),
        "ore_beetle" to EnemyStory(
            intro = listOf(
                w("Have you seen a cart full of stars?"),
                e("Full ones go by all night."),
                w("Where to?"),
                e("Foreman's strongroom. No visitors."),
            ),
            victory = listOf(
                e("I'm brighter than anything in those carts."),
                w("Don't tell the Foreman."),
            ),
        ),
        "mine_rook" to EnemyStory(
            intro = listOf(
                e("Keep your voice down. I told my family I was studying law."),
                w("Oh, I met them. Are you the clever one?"),
                e("They said that?"),
            ),
            victory = listOf(
                e("Don't let them see me!"),
                w("You're doing very well for yourself. You've got your own bit of sky."),
                e("They'll want seats in it."),
            ),
        ),
        "ore_wight" to EnemyStory(
            intro = listOf(
                e("Stars in the left bin. Anything else goes in the crusher."),
                w("Where do you go?"),
                e("I'm in charge of the bins."),
            ),
            victory = listOf(
                e("Left bin, I suppose."),
            ),
        ),
        "lantern_mole" to EnemyStory(
            intro = listOf(
                e("Leave your lamp. I'll bring it back at the end of the shift."),
                w("How long's a shift?"),
                e("Till the lamp goes out."),
            ),
            victory = listOf(
                e("How will I know when to stop?"),
                w("Go to bed when I do."),
                e("When's that?"),
                w("Believe me, I'm trying."),
            ),
        ),
        "pit_eel" to EnemyStory(
            intro = listOf(
                w("How come you're swimming in a mine?"),
                e("There's a lake upstairs."),
                w("Upstairs?"),
                e("Hear that drip? The bottom of the lake's giving way."),
            ),
            victory = listOf(
                e("Oh dear. There's a great big whirlpool in the lake."),
            ),
        ),
        "gilded_burrower" to EnemyStory(
            intro = listOf(
                e("I keep my valuables well hidden."),
                w("You sparkle every time you move."),
                e("Then don't look."),
            ),
            victory = listOf(
                e("Can you see me now?"),
                w("Yes."),
                e("Now?"),
                w("Especially now."),
            ),
        ),
        "foreman_of_rust" to EnemyStory(
            intro = listOf(
                e("Those stars fell down my shaft. That makes them mine."),
                w("What about things that fall up it?"),
                e("Nothing falls up it."),
                w("Oh, I've been sending things up all evening."),
            ),
            victory = listOf(
                e("The lake's coming through! There goes my strongbox!"),
                w("Is it falling down the shaft?"),
                e("Yes!"),
                w("Then it's yours."),
                e("The lid's come off! The stars are floating up into the lake!"),
                w("Good. I'll tell the rooks."),
                e("You don't know that lake."),
            ),
        ),
    )

    /** The Starless Lake */
    private fun chapter19() = mapOf(
        "still_water" to EnemyStory(
            intro = listOf(
                w("Have the rooks been for their stars?"),
                e("I sent them away. They were making ripples."),
                w("I'll just dip a finger in."),
                e("Don't you dare."),
            ),
            victory = listOf(
                e("At last. Not a ripple."),
                w("You twinkled."),
                e("I did not."),
            ),
        ),
        "mirror_carp" to EnemyStory(
            intro = listOf(
                e("No fishing."),
                w("I'm looking for some little lights."),
                e("Excellent bait. No fishing."),
            ),
            victory = listOf(
                e("Nobody can fish me up here."),
                w("I've got quite a long stick."),
            ),
        ),
        "lake_eel" to EnemyStory(
            intro = listOf(
                w("Tell me those aren't the rooks' stars in your tummy."),
                e("They're not."),
                w("Thank you."),
                e("You did tell me to say it."),
            ),
            victory = listOf(
                e("BURP. Pardon me. That was the last star."),
                w("Where'd it land?"),
                e("Back in the lake."),
            ),
        ),
        "undertow" to EnemyStory(
            intro = listOf(
                e("Come in. The water's lovely."),
                w("You first."),
                e("I am the water."),
            ),
            victory = listOf(
                e("Oh, I don't care for this. Which way is down?"),
                w("Down is where I am. Stop tugging."),
            ),
        ),
        "reed_ghost" to EnemyStory(
            intro = listOf(
                e("You."),
                w("Me?"),
                e("I heard about my cousin in the marsh."),
                w("He's very tall now."),
            ),
            victory = listOf(
                e("Don't put me beside my cousin. The ferry'll turn left at me."),
                w("Oh. You can stay over here."),
            ),
        ),
        "lake_heron" to EnemyStory(
            intro = listOf(
                w("Is that girl over there with you?"),
                e("The quiet one?"),
                w("The one copying me."),
                e("She was here before you were."),
            ),
            victory = listOf(
                e("That girl in the water's got both hands full of light. She's waiting for you to move."),
            ),
        ),
        "reflection_below" to EnemyStory(
            intro = listOf(
                e("Stop scratching your nose."),
                w("It itches."),
                e("Mine doesn't."),
            ),
            victory = listOf(
                e("How did you win? We did exactly the same thing."),
                w("You blinked."),
                e("So did you!"),
            ),
        ),
        "starless_lake" to EnemyStory(
            intro = listOf(
                w("You've swallowed the rooks' stars."),
                e("I used to hold a whole sky in my water. Then one night it was gone."),
                w("Oh. You miss yours too."),
                e("I'm keeping these."),
                w("Then I'm staying till you spit them out. I can nap anywhere."),
            ),
            victory = listOf(
                n("The lake spits out the nest stars. Down swoop the rooks, one for each light."),
                e("I'm up here. What's that down there?"),
                w("That's your water. It's got the sky in it again."),
                e("All of it?"),
                w("Count them."),
                e("There's an extra one."),
                w("Where?"),
                e("At the tip of Midnight Spire. It's falling. Another one's gone after it."),
            ),
        ),
    )

    /** Midnight Spire */
    private fun chapter20() = mapOf(
        "tower_gargoyle" to EnemyStory(
            intro = listOf(
                e("The Night Mother is putting her children to bed."),
                w("Oh, good. I'll wait."),
                e("She's on the fourth landing."),
                w("How many landings?"),
                e("Ninety."),
            ),
            victory = listOf(
                e("Up here I can see every floor."),
                w("How's she doing?"),
                e("Back on the third."),
            ),
        ),
        "midnight_sentry" to EnemyStory(
            intro = listOf(
                e("Password."),
                w("Please?"),
                e("Who told you?"),
            ),
            victory = listOf(
                e("You've made a hole in the guard."),
                w("Just for tonight."),
                e("It's been tonight for seven years."),
            ),
        ),
        "spire_acolyte" to EnemyStory(
            intro = listOf(
                w("You've got something on your chin."),
                e("I haven't been near the candles!"),
                w("It's still dripping."),
            ),
            victory = listOf(
                e("There's the Abbess! Hide me!"),
                w("Behind what?"),
            ),
        ),
        "spire_warden" to EnemyStory(
            intro = listOf(
                e("One step higher and you answer to me."),
                w("I'm too tired for these stairs. Could you carry me?"),
                e("I'm made of stone. I don't move."),
                w("Oh, I can move you."),
            ),
            victory = listOf(
                e("You've left me above the roof."),
                w("I'll swap if you like."),
                e("No, thank you. I remember those stairs."),
            ),
        ),
        "spire_widow" to EnemyStory(
            intro = listOf(
                e("I have a thread to every cradle in this tower. I feel every little stir."),
                w("Can you feel this?"),
                e("Kindly stop plucking the twins."),
            ),
            victory = listOf(
                e("Hush. They're both still asleep."),
                w("How can you tell?"),
                e("I took the threads with me."),
            ),
        ),
        "spire_knight" to EnemyStory(
            intro = listOf(
                e("Surrender your staff."),
                w("Can I lean on you instead?"),
                e("Just until you catch your breath. Then I take the staff."),
            ),
            victory = listOf(
                e("That was not catching your breath."),
                w("I feel much better, though."),
            ),
        ),
        "dark_herald" to EnemyStory(
            intro = listOf(
                e("Her Majesty will hear one request."),
                w("Tell her I keep seeing stars fall."),
                e("She knows."),
            ),
            victory = listOf(
                e("Please tell her I went up fighting."),
                w("You did."),
                e("Yes, but from here it looks like a promotion."),
            ),
        ),
        "fallen_astrologer" to EnemyStory(
            intro = listOf(
                e("I predicted the fall of every star in this tower."),
                w("Did you write any of it down?"),
                e("Yes. For the morning paper. We're still waiting."),
            ),
            victory = listOf(
                e("I didn't predict this."),
                w("Put it in tomorrow's."),
                e("Oh, I hope there's a tomorrow."),
            ),
        ),
        "night_mother" to EnemyStory(
            intro = listOf(
                e("I've been catching falling stars in my cloak."),
                w("Why not let them land?"),
                e("Every time one lands, somebody wakes up."),
                w("Is that why it's always midnight up here?"),
                e("I only meant to hold back morning till the little ones fell asleep."),
                w("My turn. Give me the cloak."),
                e("And have you drop the lot? No."),
            ),
            phases = listOf(
                e("Don't say their names. They'll think it's time to get up."),
            ),
            victory = listOf(
                e("At last. I can put my arms down."),
                w("I'll catch the next star."),
                e("It's far too heavy."),
                w("Then it can land on me. I'll be lying down."),
                e("Take the Cloud Stair. Some of the old stars are still loose above the storm."),
                w("Will you be all right?"),
                e("They're asleep. Please go before I start talking to you for company."),
                w("Night night. Don't wait up."),
            ),
        ),
    )
}
