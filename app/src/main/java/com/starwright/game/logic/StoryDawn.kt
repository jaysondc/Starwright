package com.starwright.game.logic

/** Act III, Before Dawn: the dialogue of chapters 21–30. Generated from docs/ACT_*_CHAPTER_*.md by tools/story_script.py: edit those. */
internal object StoryDawn {

    private fun n(t: String) = Line(Speaker.NARRATOR, t)
    private fun w(t: String) = Line(Speaker.WREN, t)
    private fun e(t: String) = Line(Speaker.ENEMY, t)
    private fun guest(who: Guest, t: String) = Line(Speaker.GUEST, t, who)

    val stories: Map<String, EnemyStory> = chapter21() + chapter22() + chapter23() + chapter24() + chapter25() + chapter26() + chapter27() + chapter28() + chapter29() + chapter30()

    /** The Cloud Stair */
    private fun chapter21() = mapOf(
        "stormkite" to EnemyStory(
            intro = listOf(
                e("One way. Falling stars only."),
                w("I'm going up to catch one before it wakes anybody."),
            ),
            victory = listOf(
                e("You've sent me the wrong way up!"),
                w("I won't tell anyone."),
            ),
        ),
        "cloud_ram" to EnemyStory(
            intro = listOf(
                w("One sheep."),
                e("Ram."),
                w("One ram. Two…"),
                e("There's only one of me. Wake up!"),
            ),
            victory = listOf(
                e("Don't count me again."),
                w("All right. I'll count the steps."),
            ),
        ),
        "starling_swarm" to EnemyStory(
            intro = listOf(
                e("Follow me! No, follow ME!"),
                w("Which one of you's in front?"),
                e("I am! I AM!"),
            ),
            victory = listOf(
                e("Who's in front now?"),
                w("You're the handle."),
                e("The handle of what?"),
                w("I made a little saucepan."),
            ),
        ),
        "squall_kite" to EnemyStory(
            intro = listOf(
                n("Knock. Knock. From inside the big cloud."),
                w("What's in there?"),
                e("A star. Every time it sinks, I blow it back up."),
                w("Let me catch it."),
                e("You'd drop it."),
            ),
            victory = listOf(
                e("My string's gone slack!"),
                w("Give it a rest. My turn."),
            ),
        ),
        "rain_sprite" to EnemyStory(
            intro = listOf(
                e("Would you mind holding still?"),
                w("Would you mind raining on somebody else?"),
                e("It's my first shower. I want to see if it works."),
            ),
            victory = listOf(
                e("Did the rain get through?"),
                w("Right down to my toes."),
            ),
        ),
        "brass_seraph" to EnemyStory(
            intro = listOf(
                e("No higher, please. Lightning."),
                w("You're made of brass."),
                e("That's how I know."),
            ),
            victory = listOf(
                n("CRACK."),
                e("I did say."),
            ),
        ),
        "thunder_roc" to EnemyStory(
            intro = listOf(
                e("Who put a brass angel over my nest? She's drawing lightning!"),
                w("I can move you a bit further off."),
                e("Not me. Her!"),
            ),
            victory = listOf(
                e("My eggs! Oh, one's hatched. He's shouting at the angel."),
            ),
        ),
        "storm_shepherd" to EnemyStory(
            intro = listOf(
                e("I'm one ram short."),
                w("Woolly? Hates being counted?"),
                e("That's him. What have you done?"),
            ),
            victory = listOf(
                e("There's my ram! Right beside me."),
                w("Count him quietly."),
            ),
        ),
        "thunderhead" to EnemyStory(
            intro = listOf(
                e("Keep clear. I've got a belly full of stars."),
                w("Is that the knocking?"),
                e("That's one trying to get out."),
                w("Open wide. I want a look."),
            ),
            victory = listOf(
                e("Oh, that's a relief."),
                w("There's something falling out of you. It's huge!"),
                e("A little star. It's wearing all my hail."),
                w("It doesn't look very little."),
                e("You want the big telescope. Top of the stairs."),
                w("How many more steps?"),
                e("I wouldn't count them if I were you."),
            ),
        ),
    )

    /** Clockwork Observatory */
    private fun chapter22() = mapOf(
        "watch_seraph" to EnemyStory(
            intro = listOf(
                e("Viewing hours are over."),
                w("A star's falling. I need to see where it's going."),
                e("Come back at nine."),
            ),
            victory = listOf(
                e("I can see my house!"),
                w("Can you see the star?"),
                e("One moment, please. They've painted my door."),
            ),
        ),
        "pendulum_spider" to EnemyStory(
            intro = listOf(
                w("Could you stop swinging? I can't get past."),
                e("And wake the babies?"),
            ),
            victory = listOf(
                e("We're still swinging!"),
                w("I hung you somewhere breezy."),
                e("Oh, good. Eight little eyes shut. Eight to go."),
            ),
        ),
        "gearmite" to EnemyStory(
            intro = listOf(
                e("Loose change?"),
                w("Not a penny."),
                e("Then what's jingling? Let's have a look."),
                w("Get out of my satchel."),
            ),
            victory = listOf(
                e("Look at all this shiny change!"),
                w("Those are your neighbours."),
                e("Can I keep a few?"),
            ),
        ),
        "orrery_guard" to EnemyStory(
            intro = listOf(
                e("Step away from the planets."),
                w("That little one's going backwards."),
                e("I spent three years getting it to do that."),
            ),
            victory = listOf(
                e("Which way am I going?"),
                w("Backwards."),
                e("Oh, well done."),
            ),
        ),
        "brass_finch" to EnemyStory(
            intro = listOf(
                e("Tweet!"),
                w("Oh, you're the little bird who tells the hour!"),
                e("Tweet! Tweet!"),
                w("Do we have to go all the way to twelve?"),
            ),
            victory = listOf(
                e("…tweet?"),
                w("Go on, then. Just not before ten."),
            ),
        ),
        "page_golem" to EnemyStory(
            intro = listOf(
                e("Sign here for the telescope."),
                w("W. R. E…"),
                e("Too big. New page. Start again."),
            ),
            victory = listOf(
                e("You still haven't signed."),
                w("Where do I sign?"),
                e("At the bottom."),
                w("You're a bit high up."),
            ),
        ),
        "dial_knight" to EnemyStory(
            intro = listOf(
                e("The big hand is stuck. Stand clear."),
                w("Have you tried giving it a little shove?"),
                e("Keep your mitts off my clock."),
            ),
            victory = listOf(
                e("The hand's moving! Is that the time?"),
                w("Don't tell me."),
            ),
        ),
        "thirteenth_hour" to EnemyStory(
            intro = listOf(
                w("What a funny time to get up."),
                e("You asked for another hour."),
                w("When?"),
                e("Every morning for seven years."),
            ),
            victory = listOf(
                e("Where shall I go?"),
                w("Between the alarm and getting out of bed, please."),
            ),
        ),
        "astronomer_engine" to EnemyStory(
            intro = listOf(
                e("First letter of star's name?"),
                w("She hasn't got one. She's the one coming down."),
                e("First letter of star's name?"),
                w("Oh, I'll aim you myself."),
            ),
            victory = listOf(
                e("Lens focused. I see an apple."),
                w("An apple?"),
                e("Several hundred apples. Two rows of pears."),
                w("You're looking at the orchard. Look up a bit."),
                e("One small star. Inside a shell of hail, feathers and one brass weathercock."),
                w("It's been picking things up all the way down."),
                e("Update. Several hundred apples now in motion."),
                w("Is anybody underneath it?"),
                e("One orchardist."),
                w("Keep an eye on her. I'll be right down."),
            ),
        ),
    )

    /** The Ashen Orchard */
    private fun chapter23() = mapOf(
        "ash_dryad" to EnemyStory(
            intro = listOf(
                w("Where's the Orchardist?"),
                e("Counting windfalls. Nobody interrupts her."),
                w("I'm going to."),
            ),
            victory = listOf(
                e("There's the Orchardist, down the pear row. Still counting."),
                w("Has she looked up yet?"),
                e("Not once."),
            ),
        ),
        "cinder_bee" to EnemyStory(
            intro = listOf(
                e("No picking before harvest."),
                w("I haven't touched a thing. The apples are falling off by themselves."),
                e("Likely story."),
            ),
            victory = listOf(
                e("An apple just fell off the very top branch."),
                w("How d'you suppose I reached that one?"),
                e("Hm."),
            ),
        ),
        "cinder_owl" to EnemyStory(
            intro = listOf(
                w("Isn't this the pear row?"),
                e("It was."),
                w("Where are all the pears?"),
                e("I was cold."),
            ),
            victory = listOf(
                e("There's a whole other row of pears!"),
                w("Don't even look at it."),
            ),
        ),
        "charcoal_elder" to EnemyStory(
            intro = listOf(
                e("One spark burned this whole wood. Take your falling star elsewhere."),
                w("I'm trying to. Let me past."),
            ),
            victory = listOf(
                e("Keep that great big star away from me! It's trying to stop and it can't."),
            ),
        ),
        "ember_sapling" to EnemyStory(
            intro = listOf(
                e("When I grow up I'll be the tallest tree here."),
                w("I can help with that."),
                e("Bet you can't."),
            ),
            victory = listOf(
                e("Is this as tall as I'm going to get?"),
                w("You can see over all the grown-ups."),
                e("Oh, that's all I wanted."),
            ),
        ),
        "soot_gearmite" to EnemyStory(
            intro = listOf(
                e("This ladder's mine."),
                w("Can I have a go?"),
                e("No."),
            ),
            victory = listOf(
                e("There's a tree down there trying to catch a star."),
                w("What with?"),
                e("Her branches."),
            ),
        ),
        "furnace_boar" to EnemyStory(
            intro = listOf(
                w("You're going to get flattened! Run!"),
                e("I'm staying. There's an apple coming my way."),
            ),
            victory = listOf(
                e("I missed it."),
                w("How?"),
                e("It went right through me."),
            ),
        ),
        "orchard_pyre" to EnemyStory(
            intro = listOf(
                e("Let it fall. We burn the dead wood here."),
                w("There's a little star inside there."),
                e("How little?"),
            ),
            victory = listOf(
                e("As little as this?"),
                w("Smaller."),
                e("Oh. You'd better hurry."),
            ),
        ),
        "ash_orchardist" to EnemyStory(
            intro = listOf(
                w("Out of the way!"),
                e("It's all right. I've caught bigger."),
                w("Bigger than that?"),
                e("Bigger apples."),
                w("Right. Up you go."),
            ),
            victory = listOf(
                e("I nearly had it!"),
                w("Is it still falling?"),
                e("No. A dog's got it by the tail. Oh, good boy. Oh, no. He's bringing it back."),
            ),
            arrival = listOf(
                n("Someone with a lantern is going round the orchard, lighting the path."),
                w("Could you do that wherever I'm going?"),
            ),
        ),
    )

    /** Comet's Wake */
    private fun chapter24() = mapOf(
        "comet_hound" to EnemyStory(
            intro = listOf(
                w("Drop it."),
                e("Mmmf."),
                w("I'll throw you a biscuit."),
            ),
            victory = listOf(
                e("Where's the thing you threw?"),
                w("I may have thrown you."),
                e("Again!"),
            ),
        ),
        "tail_sprite" to EnemyStory(
            intro = listOf(
                e("I've got teeth marks from one end of me to the other."),
                w("Can you shake them off?"),
                e("I haven't got a free end."),
            ),
            victory = listOf(
                e("Ooh, I've got five ends!"),
            ),
        ),
        "wake_kite" to EnemyStory(
            intro = listOf(
                w("Am I gaining on the pack?"),
                e("Not with that biscuit weighing you down. Drop it."),
                w("Never."),
            ),
            victory = listOf(
                e("I said lose the biscuit, not me!"),
                w("I've had the biscuit longer."),
            ),
        ),
        "tailfire" to EnemyStory(
            intro = listOf(
                e("Nobody gets to the Alpha without going through me."),
                w("Would half a biscuit help?"),
                e("I'll have it off you on the way through."),
            ),
            victory = listOf(
                e("I can smell it but I can't reach it."),
                w("I'll save it for you."),
                e("You had better write that down."),
            ),
        ),
        "meteor_crab" to EnemyStory(
            intro = listOf(
                w("Give me a hand with these hounds."),
                e("These claws were my mother's. I'm not putting them near those teeth."),
            ),
            victory = listOf(
                e("You've sent my claws up too!"),
                w("Well out of reach of the hounds."),
                e("Oh. Mother will be pleased."),
            ),
        ),
        "silver_swarm" to EnemyStory(
            intro = listOf(
                e("Shiny! Big shiny! Ours!"),
                w("That's a baby."),
                e("Shiny baby! Ours!"),
            ),
            victory = listOf(
                e("We're shiny!"),
                w("You are."),
                e("OURS!"),
            ),
        ),
        "comet_rider" to EnemyStory(
            intro = listOf(
                e("Hop on. I don't stop till dawn."),
                w("I need to stop at the pack."),
                e("Nobody gets off early."),
            ),
            victory = listOf(
                e("I distinctly remember offering you a ride."),
            ),
        ),
        "white_pursuer" to EnemyStory(
            intro = listOf(
                e("I have never lost a race."),
                w("How fast can you get to the moon?"),
            ),
            victory = listOf(
                e("Second."),
                w("Who beat you?"),
                e("A little spark from the heath. I demand another go."),
            ),
        ),
        "comet_hound_alpha" to EnemyStory(
            intro = listOf(
                w("Listen to me. That's a baby star you've got there."),
                e("I know."),
                w("Then why are you pulling it back?"),
                e("She fell out of the sky. I'm putting her back."),
                w("You're hurting her. Let me get underneath."),
                e("And if you miss?"),
                w("Then you catch us both."),
            ),
            victory = listOf(
                e("She's loose!"),
                w("Stay right there. Tell me when I'm under her."),
                e("Left. Left. Good girl."),
                w("…Thank you."),
            ),
        ),
    )

    /** The Falling Star */
    private fun chapter25() = mapOf(
        "ink_phantom" to EnemyStory(
            intro = listOf(
                e("Somebody wrote HELP on the inside of this shell."),
                w("How long ago?"),
                e("The ink's still wet."),
            ),
            victory = listOf(
                e("Look! She can see me through the crack."),
                w("Write back. Tell her I'm here."),
            ),
        ),
        "glass_imp" to EnemyStory(
            intro = listOf(
                e("Don't touch that pane. It's holding the shell together."),
                w("Then that's the one I want."),
            ),
            victory = listOf(
                e("There's a hole in the shell!"),
                w("Is she all right?"),
                e("She's waving."),
            ),
        ),
        "fallen_seraph" to EnemyStory(
            intro = listOf(
                w("Can you carry her?"),
                e("I tried. I lost a wing."),
                w("You've got others."),
            ),
            victory = listOf(
                e("It's grown back!"),
                w("Can you slow her down?"),
                e("A little."),
            ),
        ),
        "burning_page" to EnemyStory(
            intro = listOf(
                e("Stand clear of the landing site."),
                w("Who's saying that?"),
                e("I'm the emergency instructions."),
                w("What do I do if there's someone inside?"),
                e("Turn over."),
            ),
            victory = listOf(
                e("I'm a star!"),
                w("What did it say on the back?"),
                e("Blank. I'm terribly sorry."),
            ),
        ),
        "shardling" to EnemyStory(
            intro = listOf(
                e("She won't let go of me."),
                w("She's scared. Can you be brave for a minute?"),
                e("One minute."),
            ),
            victory = listOf(
                e("Can she still see me?"),
                w("Yes."),
                e("I'll stay till she's out."),
            ),
        ),
        "ash_hound" to EnemyStory(
            intro = listOf(
                w("Let me through."),
                e("Those tooth marks on her tail. Was that my brother?"),
                w("He was trying to help."),
                e("Nobody goes near her till I've spoken to him."),
            ),
            victory = listOf(
                e("Where's my brother? I want a word."),
                w("He's the star next door. Shout."),
            ),
        ),
        "star_husk" to EnemyStory(
            intro = listOf(
                e("I keep the small one safe."),
                w("You're getting heavier. You're pulling her down."),
                e("I can't take myself off."),
            ),
            victory = listOf(
                e("She's let go of me."),
                w("Good. Which way's she falling?"),
                e("Yours."),
            ),
        ),
        "fractured_saint" to EnemyStory(
            intro = listOf(
                e("Give me your hands. I'll take the weight."),
                w("You're coming apart. Sit down."),
                e("Not while there's weight to hold."),
            ),
            phases = listOf(
                e("That's the last piece. I can move again."),
            ),
            victory = listOf(
                e("Oh. Nothing hurts."),
                w("Rest a minute."),
                e("A minute, then."),
            ),
        ),
        "falling_star" to EnemyStory(
            intro = listOf(
                e("Get out of the way!"),
                w("Aim for me. There are houses over there."),
                e("You're so little."),
                w("So are you, love. We'll manage."),
            ),
            victory = listOf(
                e("Did I hit you?"),
                w("A bit."),
                e("What's that up there?"),
                w("Your shell. Made a fine star, didn't it?"),
                e("You can let go now."),
                w("I have."),
                e("Oh. That's me holding on."),
                w("Would you like a lift home?"),
                e("Yes, please. Are we going up the Sky Road?"),
                w("We are now."),
                n("The little star crawls into Wren's sleeve and settles in the crook of her elbow."),
            ),
        ),
    )

    /** The Sky Road */
    private fun chapter26() = mapOf(
        "road_gearmite" to EnemyStory(
            intro = listOf(
                w("Is your foot caught in the gate?"),
                e("It's the brake. Take my foot out and the whole road drifts off."),
                w("Well, I can't leave you like that."),
            ),
            victory = listOf(
                e("The road's drifting off!"),
                w("I thought we were going faster."),
            ),
        ),
        "toll_raven" to EnemyStory(
            intro = listOf(
                e("One star per passenger. I'll take the one in your sleeve."),
                w("She's not the fare. She's a passenger."),
                e("Then two stars."),
                w("How do you usually get paid?"),
                e("People go back."),
            ),
            victory = listOf(
                e("Who's going to collect the toll now?"),
                w("How much is it again?"),
                e("One star per… oh."),
            ),
        ),
        "void_moth" to EnemyStory(
            intro = listOf(
                e("There's a bright patch under your cuff."),
                w("That's my friend."),
                e("I only want to sit near her."),
            ),
            victory = listOf(
                e("Why's she hiding?"),
                w("You might want to stop licking your lips."),
            ),
        ),
        "toll_keeper" to EnemyStory(
            intro = listOf(
                e("The lamps on this road don't light themselves."),
                w("How many do you need?"),
                e("One every mile."),
                w("I think I can manage that."),
            ),
            victory = listOf(
                e("I'm a mile from my booth!"),
                w("One lamp every mile, you said. You're the first."),
            ),
        ),
        "wind_thief" to EnemyStory(
            intro = listOf(
                e("Your scarf, miss."),
                w("Thank you. I didn't notice it had gone."),
                e("It hasn't. I was asking."),
            ),
            victory = listOf(
                e("The wind goes straight through me."),
                w("I know. I've got a nightdress like that."),
            ),
        ),
        "milestone_golem" to EnemyStory(
            intro = listOf(
                w("How far to the end?"),
                e("Fourteen miles."),
                w("That's what you said a mile ago."),
                e("I've been walking beside you."),
            ),
            victory = listOf(
                e("How's anybody going to know how far it is now?"),
                w("Try staying in one place."),
            ),
        ),
        "roadbreaker" to EnemyStory(
            intro = listOf(
                e("I'm pulling the old road up."),
                w("We're still on it!"),
                e("That's why I start at the other end."),
            ),
            victory = listOf(
                e("I can see a gap just ahead of you."),
                w("How big?"),
                e("About a mile. Sorry."),
            ),
        ),
        "debt_collector" to EnemyStory(
            intro = listOf(
                e("Four pennies owing to a Marsh Skater. Two for you, two for your staff."),
                w("My staff never touched his water."),
                e("He said you'd say that."),
            ),
            victory = listOf(
                e("The Skater's asking if you've paid."),
                w("Tell him I'm asleep."),
            ),
        ),
        "road_warden" to EnemyStory(
            intro = listOf(
                e("You owe this road a lamp for every mile."),
                w("Count the lights behind me."),
                e("One, two… Those are my men!"),
            ),
            victory = listOf(
                e("There's one dark mile left."),
                w("I saved it for you."),
                e("Where's the little star bound?"),
                w("Home. She says a girl who looks just like me knows the way."),
                e("Go through the Mirror Sky. But count how many of you come out."),
            ),
        ),
    )

    /** The Mirror Sky */
    private fun chapter27() = mapOf(
        "pale_reflection" to EnemyStory(
            intro = listOf(
                e("I know you. You eat soap."),
                w("Who told you that?"),
                e("Your bathroom mirror."),
                w("I'm having that down."),
            ),
            victory = listOf(
                e("Was it nice soap?"),
                w("The first bite was."),
            ),
        ),
        "glasswing" to EnemyStory(
            intro = listOf(
                e("The little one in your sleeve knows this place."),
                w("She's looking for a girl."),
                e("The girl who held her up?"),
            ),
            victory = listOf(
                e("I can see the whole fall in my wings."),
                w("Was anybody with her?"),
                e("You were. On the other side."),
            ),
        ),
        "false_star" to EnemyStory(
            intro = listOf(
                e("Come home, little one. I'm your sister."),
                w("What's her name?"),
                e("I was hoping you'd tell me."),
            ),
            victory = listOf(
                e("Now I'm a real one."),
                w("You still have to say sorry."),
                e("I'm sorry. I wanted a sister."),
            ),
        ),
        "silver_double" to EnemyStory(
            intro = listOf(
                e("I know everything you carry. Staff. Scarf. Half a biscuit."),
                w("Are you after the biscuit?"),
                e("Only its reflection."),
                w("No. That's mine too."),
            ),
            victory = listOf(
                e("I never got my biscuit."),
                w("Good."),
            ),
        ),
        "hollow_wren" to EnemyStory(
            intro = listOf(
                e("You took your time."),
                w("Is that you under there? The girl from the lake?"),
                e("I'm your reflection. I held that star up for seven years."),
                w("All by yourself?"),
                e("I did call. You rolled over."),
                w("It's a very comfortable bed."),
                e("Then I sneezed."),
                w("Well, I caught her."),
                e("Give her back. You'll only nod off."),
                w("No. She's snug where she is."),
            ),
            victory = listOf(
                e("Am I a star now?"),
                w("Yes. You can have a rest."),
                n("A little sigh from Wren's sleeve."),
                e("Can I keep being Wren?"),
                w("Do you like getting up in the morning?"),
                e("I love it."),
                w("Then you can do the mornings."),
                e("Look under Wren in the Archive. I wrote down the little one's address."),
                e("And sleep on your other side for a change."),
                w("No promises."),
            ),
            arrival = listOf(
                n("A splinter of mirror shakes itself, grows a beak and hops onto Wren's staff."),
                w("Don't tell me. You're me as well."),
            ),
        ),
    )

    /** The Unwritten Archive */
    private fun chapter28() = mapOf(
        "archive_phantom" to EnemyStory(
            intro = listOf(
                e("Readers may borrow one book at a time."),
                w("Do I owe you anything on a book about peas?"),
                e("How long have you had it?"),
                w("I haven't finished it."),
            ),
            victory = listOf(
                e("My book's under a flowerpot on your windowsill!"),
                w("Oh, good. I thought I'd lost it."),
            ),
        ),
        "margin_imp" to EnemyStory(
            intro = listOf(
                e("No writing in the margins."),
                w("Who drew that little bottom there?"),
                e("That's a peach."),
                w("Oh. It's very good."),
            ),
            victory = listOf(
                e("All this empty sky! Can I draw on it?"),
                w("Do a big peach."),
            ),
        ),
        "index_golem" to EnemyStory(
            intro = listOf(
                w("Wren, please."),
                e("Birds. Third shelf."),
                w("The Starwright."),
                e("Birds. Third shelf. The other Wren insisted."),
            ),
            victory = listOf(
                e("Where shall I file myself?"),
                w("Under S."),
                e("Stone?"),
                w("Star."),
            ),
        ),
        "blank_librarian" to EnemyStory(
            intro = listOf(
                e("You wrote “If lost, please return to Wren” in every star atlas."),
                w("I put that on everything."),
                e("You're barred."),
            ),
            victory = listOf(
                e("I can read your page now. Someone's cut out the address."),
                w("The one the other Wren wrote?"),
                e("That's the one."),
            ),
        ),
        "ink_serpent" to EnemyStory(
            intro = listOf(
                e("Don't bother writing the names back in. They keep vanishing."),
                w("Have you tried pencil?"),
                e("It's not the ink. They leave holes."),
            ),
            victory = listOf(
                e("I'm making a great black blot in your sky!"),
                w("You're glowing."),
                e("…Blast."),
            ),
        ),
        "paper_moth" to EnemyStory(
            intro = listOf(
                w("Did you eat the names?"),
                e("I only eat the glue."),
                w("Then what's holding the pages in?"),
            ),
            victory = listOf(
                e("Is the moon stuck on with glue?"),
                w("Don't you dare find out."),
            ),
        ),
        "bookbinder" to EnemyStory(
            intro = listOf(
                e("Hold still. I'm going to stitch you in."),
                w("You are not."),
                e("Somebody cut the names out of every page at once. I need a patch."),
            ),
            victory = listOf(
                e("You sewed me into the sky!"),
                w("See how you like it."),
            ),
        ),
        "redactor" to EnemyStory(
            intro = listOf(
                e("I crossed out everything that might upset a young reader."),
                w("You've crossed out the ending."),
                e("Some people get attached."),
            ),
            victory = listOf(
                e("That was rather abrupt."),
                w("Would you like another line?"),
                e("Yes."),
            ),
        ),
        "unwritten" to EnemyStory(
            intro = listOf(
                e("Give me one word I haven't got."),
                w("Wren."),
                e("Got two of those."),
                w("Dottie."),
                e("Got her."),
                w("What's the little one in my sleeve called?"),
                e("I have a space for her. No name."),
                w("Can she choose one?"),
                n("A little voice whispers in Wren's ear."),
                w("Peach."),
                e("Ooh. That's new. I'll keep it."),
                w("You will not."),
            ),
            victory = listOf(
                e("Hold the cover up to my light. The address left a mark on it!"),
                e("Peach. There she is. Last Constellation, third from the end."),
                w("And the person who took her name?"),
                e("I have the shape of a hand. It held the whole sky shut with one thumb."),
            ),
        ),
    )

    /** The Last Constellation */
    private fun chapter29() = mapOf(
        "eclipse_serpent" to EnemyStory(
            intro = listOf(
                e("No lights beyond this point."),
                w("I'm taking Peach home. She's in my sleeve."),
                e("The last one out there was swallowed whole."),
            ),
            victory = listOf(
                e("You've lit me up. That's as good as a dinner bell!"),
                w("Shout if anything bites. I might hear."),
            ),
        ),
        "fallen_starling" to EnemyStory(
            intro = listOf(
                w("Have you seen any stars like the one in my sleeve?"),
                e("I've seen what's eating them."),
                w("How big?"),
                e("I thought it was the horizon."),
            ),
            victory = listOf(
                e("It's definitely not the horizon. It just yawned."),
            ),
        ),
        "dawnless_herald" to EnemyStory(
            intro = listOf(
                e("By royal decree, morning is postponed."),
                w("Who said so?"),
                e("I did. I can't blow the trumpet in the dark. There might be somebody in front of it."),
            ),
            victory = listOf(
                n("PARP! Somebody yelps."),
                e("Ah. There was somebody in front of the trumpet."),
            ),
        ),
        "herald_of_ends" to EnemyStory(
            intro = listOf(
                e("This is the end."),
                w("Of what?"),
                e("Of the row. You'll have to count back from me."),
                w("Oh. Could you stay put?"),
            ),
            victory = listOf(
                e("I said count from me. I didn't say pin me here."),
                w("One. Two. There's your gap, Peach."),
                n("A very small “No” comes from Wren's sleeve."),
            ),
        ),
        "eclipse_bat" to EnemyStory(
            intro = listOf(
                e("Keep absolutely still."),
                w("Is it close?"),
                e("I'm listening for a heartbeat."),
                w("Mine?"),
                e("There's a whole crowd of them inside it."),
            ),
            victory = listOf(
                e("I can hear them better here. They're all singing different songs. It's awful."),
            ),
        ),
        "astral_moth" to EnemyStory(
            intro = listOf(
                e("Look. A light at the back of its throat."),
                w("Don't you dare."),
                e("But it's such a long way away. I'd have to get started now."),
            ),
            victory = listOf(
                e("You're holding me up!"),
                w("Yes. Stay there."),
            ),
        ),
        "astral_knight" to EnemyStory(
            intro = listOf(
                e("I'll go in after them."),
                w("How will you find the way out?"),
                e("I hadn't got that far."),
            ),
            victory = listOf(
                e("I was going to be the hero."),
                w("You can be my night light."),
                e("…Very well."),
            ),
        ),
        "broken_zodiac" to EnemyStory(
            intro = listOf(
                e("Twelve of us went in. Four came out."),
                w("Then we're getting eight back."),
            ),
            victory = listOf(
                e("Keep a space either side of us."),
                w("I've left eight."),
            ),
        ),
        "star-eater" to EnemyStory(
            intro = listOf(
                e("There's a star in your sleeve. Give it here."),
                w("No. She's napping."),
                e("Then I'll have the sleeve."),
                w("It's attached to me."),
                e("Then I'll have you."),
                w("Good luck. I'm all elbows."),
            ),
            victory = listOf(
                e("How did you turn me inside out?"),
                w("Elbows."),
                e("I've got all these little stars round me."),
                w("You had them before. How many now?"),
                e("All of them."),
                n("Peach wriggles out of Wren's sleeve and takes her place, third from the end."),
                n("A small voice from the third light asks if Wren can stay till she falls asleep."),
                w("Only if I can lie down."),
                n("For a while, nobody says anything."),
                e("There's a hand coming down over Peach."),
                w("Get your mouth open."),
                e("What for?"),
                w("Bite the thumb."),
                n("CHOMP. Something yelps. The hand pulls back into the dark."),
                w("Oh no you don't. I'm coming after you."),
            ),
        ),
    )

    /** The Hollow */
    private fun chapter30() = mapOf(
        "echo_of_dusk" to EnemyStory(
            intro = listOf(
                e("Nothing crosses this gate while I'm on duty."),
                w("I know. Lift the latch and push."),
                e("How did you know that?"),
                w("You told me."),
            ),
            victory = listOf(
                e("There's another me out here!"),
                w("Yes. Give him the night off."),
            ),
        ),
        "echo_of_midnight" to EnemyStory(
            intro = listOf(
                e("Don't wake the little ones."),
                w("I won't."),
                e("Don't wake the little ones."),
                w("It's all right. They're asleep."),
            ),
            victory = listOf(
                e("Oh, thank goodness. Can I stop saying it?"),
                w("You can stop."),
            ),
        ),
        "echo_of_dawn" to EnemyStory(
            intro = listOf(
                e("Higher."),
                w("Higher than what?"),
                e("I'm supposed to be coming up. Higher!"),
                w("It's far too early. Oh, all right."),
            ),
            victory = listOf(
                e("Too high!"),
                w("You did say."),
            ),
        ),
        "hollow_sentinel" to EnemyStory(
            intro = listOf(
                e("Shh. The Hollow's trying to sleep."),
                w("So was I, till it started grabbing."),
                e("Come back in a few years."),
                w("No. If I'm up, it's up."),
            ),
            victory = listOf(
                e("You've woken it up!"),
                w("Good."),
            ),
        ),
        "first_shadow" to EnemyStory(
            intro = listOf(
                e("I was here before the first light."),
                w("What was it like?"),
                e("Quiet. Then somebody started counting."),
                w("I couldn't sleep."),
            ),
            victory = listOf(
                e("How can I be a shadow if I'm shining?"),
                w("Look down by my feet."),
                e("Oh. There I am."),
            ),
        ),
        "hollow" to EnemyStory(
            intro = listOf(
                w("Oi. I've only just got Peach to sleep."),
                e("You had my thumb bitten."),
                w("You were grabbing."),
                e("She shines right in my eyes."),
                w("Did you take the names off my chart?"),
                e("I thought if I put the names away the lights would go out."),
                w("The stars fell everywhere."),
                e("I know. I heard."),
                w("What did you want the lights out for?"),
                e("I wanted to go to sleep."),
                w("…Oh."),
                e("One light through a hole in the curtain. Then another. Then the little one that blinks."),
                w("You could've asked me to move them."),
                e("I tried to wake you."),
            ),
            phases = listOf(
                e("I sent an owl. I sent an owl straight away."),
                e("Please. Just leave me one dark corner."),
            ),
            victory = listOf(
                e("I'm shining."),
                w("Only a little."),
                e("I've got all their old names here. What do I do with them?"),
                w("Give them back. Anyone who likes their new one can have two."),
                n("One by one, the old names fill the spaces on Wren's chart."),
                e("Do I get a new name too?"),
                w("How do you feel about Hush?"),
                e("I like it. Could I have somewhere dark?"),
                w("I know a spot where the morning sun won't get in your eyes."),
                e("Where?"),
                w("Right behind my roof."),
                e("Will you be there?"),
                w("Most of the time."),
                n("Later, at home. Wren is in bed. Hush is tucked behind the roof."),
                guest(Guest.DOTTIE, "The boat people went to bed hours ago."),
                w("And now me. That's two wishes."),
                guest(Guest.DOTTIE, "Don't tell anybody."),
                guest(Guest.HUSH, "There's a moth on my side of the roof."),
                w("Is she bothering you?"),
                guest(Guest.HUSH, "She's asking if I'm going to eat her wings."),
                w("Dottie used to nibble them. Nobody eats anybody till I'm up."),
                n("From the rookery, two high notes and one low. Then a very small cheep."),
                guest(Guest.HUSH, "Wren?"),
                w("Yes?"),
                guest(Guest.HUSH, "Goodnight."),
                w("One… two…"),
                n("Wren is fast asleep. The next star finishes for her."),
                n("Three."),
            ),
        ),
    )
}
