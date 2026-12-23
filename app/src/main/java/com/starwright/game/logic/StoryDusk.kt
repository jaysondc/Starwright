package com.starwright.game.logic

/** Act I, Dusk: the dialogue of chapters 1–10. Generated from docs/ACT_*_CHAPTER_*.md by tools/story_script.py: edit those. */
internal object StoryDusk {

    private fun n(t: String) = Line(Speaker.NARRATOR, t)
    private fun w(t: String) = Line(Speaker.WREN, t)
    private fun e(t: String) = Line(Speaker.ENEMY, t)

    val stories: Map<String, EnemyStory> = chapter1() + chapter2() + chapter3() + chapter4() + chapter5() + chapter6() + chapter7() + chapter8() + chapter9() + chapter10()

    /** The Dimming Shore */
    private fun chapter1() = mapOf(
        "gloomwisp" to EnemyStory(
            opening = listOf(
                w("Ow."),
                w("Oh, no. All the names are gone from my chart."),
                w("No wonder the stars fell down."),
                w("I could start tomorrow."),
                w("What am I supposed to count?"),
                w("I suppose I'll have to make some more stars."),
            ),
            intro = listOf(
                w("Excuse me. Would you mind if I made you into a star?"),
                e("How big?"),
                w("Well, you're only little."),
                e("I want to be the one everybody wishes on."),
                w("Then hold still. People wish on the first one."),
                e("Bet you can't catch me."),
            ),
            victory = listOf(
                w("There. First star of the evening. You look like a Dottie."),
                e("Go on. Make a wish."),
                w("I wish I was back in bed."),
                e("Do I have to stay up here by myself?"),
                w("Oh, I can fix that."),
            ),
        ),
        "murk_moth" to EnemyStory(
            intro = listOf(
                e("How far away is that new star?"),
                w("Want a lift?"),
                e("I can fly, thank you."),
            ),
            victory = listOf(
                e("A little farther away, please."),
                w("I thought you wanted to be close."),
                e("Dottie keeps biting my wings."),
            ),
        ),
        "brine_lurker" to EnemyStory(
            intro = listOf(
                e("Put those lights out. The fish are meant to look at mine."),
                w("Hungry?"),
                e("I haven't had a nibble since you lit up the sky."),
                w("Have you tried a bit of bread?"),
            ),
            victory = listOf(
                e("What good's a bit of bread going to do me up here?"),
            ),
        ),
        "rust_owl" to EnemyStory(
            intro = listOf(
                e("Message for the Starwright."),
                w("That's me."),
                e("The stars are falling. Come at once."),
                w("When was this sent?"),
                e("Seven years ago. I knock every morning."),
                w("Oh, that was you. I thought we had a woodpecker."),
                w("All right, I've got the message. You can stop now."),
                e("Message for the Starwright."),
            ),
            victory = listOf(
                e("I still need a signature."),
                w("I wrote your name in my chart."),
                e("I need your signature."),
            ),
        ),
        "cinder_jackal" to EnemyStory(
            intro = listOf(
                w("Oh, look at those ears! Do you want to go up too?"),
                e("Rrrrrr."),
            ),
            victory = listOf(
                e("RRRRRRR!"),
                w("Sorry. I thought you were purring."),
            ),
        ),
        "wickless_knight" to EnemyStory(
            intro = listOf(
                e("Stay back. There's a drop here."),
                w("Shouldn't you have a lamp?"),
                e("I did. The king took the star out of it for his crown."),
                w("And left you here in the dark?"),
                e("Someone has to warn people."),
                w("Let me get you a light."),
            ),
            victory = listOf(
                e("I thought you meant a lamp."),
                w("Can you see the edge?"),
                e("Yes. Get your foot back."),
            ),
        ),
        "lampless_king" to EnemyStory(
            intro = listOf(
                e("I want those stars for my crown."),
                w("What happened to the ones you had?"),
                e("They burn out. I must be seen from every ship at sea."),
                w("Every ship?"),
                e("From here to the far side of the marsh."),
                w("I know a lovely high spot for you."),
            ),
            victory = listOf(
                e("I wanted a star in my crown!"),
                w("Well, you've got a crown on a star."),
                e("Are they looking?"),
                w("Everybody on the pier."),
                e("There's a boatful of people in the marsh. One's waving a nightshirt at me."),
                w("What are they doing up so late?"),
                e("They've passed the same reed three times."),
                w("Oh, sweetheart."),
                w("Dottie? Can I change my wish?"),
                w("I'd like them to get home to bed first."),
            ),
        ),
    )

    /** Saltmarsh Reach */
    private fun chapter2() = mapOf(
        "reedling" to EnemyStory(
            intro = listOf(
                w("Hello? I'm looking for a little boat."),
                e("The last ferry home to Lanternfair? Third time it's been past me tonight."),
                w("Could you bend down a bit? I can't see."),
                e("I've spent all summer getting this tall."),
            ),
            victory = listOf(
                e("What happened to my roots?"),
                w("You don't need them. You're a star now."),
                e("I had a very nice spot."),
            ),
        ),
        "bog_lantern" to EnemyStory(
            intro = listOf(
                e("This way, ferryman! Follow the light!"),
                w("Oh, good. Are you taking them home?"),
                e("Round the bend and straight into the mud."),
                w("What for?"),
                e("I eat what falls out."),
            ),
            victory = listOf(
                e("Get me down!"),
                w("Oh, no. I want you where I can see you."),
                e("How am I supposed to eat up here?"),
            ),
        ),
        "mire_toad" to EnemyStory(
            intro = listOf(
                e("That light up there. Is that the Bog Lantern?"),
                w("Mm-hm. He won't be bothering you anymore."),
                e("He owes me half a ham."),
                w("Oh, were you in on it too?"),
            ),
            victory = listOf(
                e("I can see the ham from here."),
                w("Where?"),
                e("I'm not telling you."),
            ),
        ),
        "old_snapjaw" to EnemyStory(
            intro = listOf(
                e("Who's been pulling up the reeds?"),
                w("One reed."),
                e("There's a bank of mud under there. His roots held it together."),
                w("Oh. Is that why the path's gone all squishy?"),
                e("That's my bed sliding into the river!"),
            ),
            victory = listOf(
                e("My bed's halfway to the sea."),
                w("I've given you a new one."),
                e("There's no mud in it."),
            ),
        ),
        "marsh_skater" to EnemyStory(
            intro = listOf(
                e("Two pennies to cross my water."),
                w("Fine."),
                e("Two more for the staff."),
                w("I'm carrying it!"),
                e("Then it's crossing too."),
            ),
            victory = listOf(
                e("Oh! I can skate on the sky!"),
                w("So we're even?"),
                e("You still owe me four pennies."),
            ),
        ),
        "grandmother_mire" to EnemyStory(
            intro = listOf(
                e("Poor lamb. Come lie down. I've warmed a bed of moss for you."),
                w("Even down by the feet?"),
                e("Especially there."),
                w("Wait. Aren't you the one who eats anybody who sleeps past noon?"),
                e("Who told you that?"),
                w("My mum. Most mornings."),
            ),
            victory = listOf(
                e("You can turn me into a star, dear. You can't make me shine."),
                w("You're glowing a little round the edges."),
                e("That's none of your business."),
            ),
        ),
        "marsh_mother" to EnemyStory(
            intro = listOf(
                e("The ferryman says you've been trying to help."),
                w("Did he tell you about the Bog Lantern?"),
                e("He asked me to give you a message."),
                w("Oh?"),
                e("“Please stop helping.”"),
                w("Well, how's he going to find his way home?"),
                e("Same way he always does. Turn left at the tall reed."),
                w("Oh."),
                e("Put that staff away."),
            ),
            victory = listOf(
                e("Did you just turn me into a star?"),
                w("I needed someone up there who knows the way."),
                e("You could have asked."),
                w("I was a little afraid you'd say no."),
                e("I would have."),
                w("Which way to the bend? I want to put the reed over his old spot. He liked it there."),
                e("A little to your left. There."),
                w("Ferryman! Turn left at the tall reed!"),
                n("A little bell rings. The ferry rounds the bend and pulls in at the jetty."),
                w("Oh! Are you going to Lanternfair? Could I get a lift?"),
                e("I'll pay."),
            ),
        ),
    )

    /** Lanternfair */
    private fun chapter3() = mapOf(
        "pocket_imp" to EnemyStory(
            intro = listOf(
                w("Wasn't that nice of her to pay my fare?"),
                e("Then you've still got your fare money. Which pocket?"),
                w("The right one, sweetheart. The left one's got a hole."),
            ),
            victory = listOf(
                e("All those lovely pockets!"),
                w("Can you reach?"),
                e("No."),
                w("Good."),
            ),
        ),
        "wax_wraith" to EnemyStory(
            intro = listOf(
                e("Candles! Get your candles here!"),
                w("What happened to all the street lamps?"),
                e("The Candlemonger had them put out."),
                w("Well, let's give these people a little light for free."),
            ),
            victory = listOf(
                e("They're putting the candles back."),
                w("There you are."),
                e("I work on commission."),
            ),
        ),
        "fair_lantern" to EnemyStory(
            intro = listOf(
                e("I'm running ever so low. Could you top me up?"),
                w("Oh, I'd love to."),
                e("There's a little door round the back."),
            ),
            victory = listOf(
                e("What was wrong with the little door?"),
            ),
        ),
        "fair_pickpocket" to EnemyStory(
            intro = listOf(
                e("Would you mind leaving this end of the square dark?"),
                w("Are you the one who took my purse?"),
                e("Green velvet? Little pearl button?"),
                w("Yes!"),
                e("No."),
            ),
            victory = listOf(
                e("I can see it from up here."),
                w("Where?"),
                e("On the cobbles. Right under your foot."),
                w("Oh. Sorry."),
                e("You should be. I only take the nice ones."),
            ),
        ),
        "ribbon_magpie" to EnemyStory(
            intro = listOf(
                e("That shiny little fellow. I want him."),
                w("The pickpocket?"),
                e("He'd look lovely in my nest."),
                w("Let's see how you look together."),
            ),
            victory = listOf(
                e("Oh, I'm much prettier than he is."),
                w("You are."),
                e("He's eyeing my ribbon."),
            ),
        ),
        "mask_collector" to EnemyStory(
            intro = listOf(
                e("I've been looking for that face all evening."),
                w("Mine?"),
                e("Every stall in Lanternfair has a little drawing of it."),
            ),
            victory = listOf(
                e("Oh, dear."),
                w("What?"),
                e("I should've read the writing under your picture."),
                w("What's it say?"),
                e("“Do not let her light anything.”"),
            ),
        ),
        "candlemonger" to EnemyStory(
            intro = listOf(
                e("Light's a penny an inch. How far are you going?"),
                w("Just across the square."),
                e("Two inches ought to do it. Three if you dawdle."),
                w("Did you put out every street lamp in town?"),
                e("Would you buy a candle if I hadn't?"),
                w("How tall are you?"),
            ),
            victory = listOf(
                e("You've made me a star!"),
                w("Five foot six, I'd say."),
                e("Sixty-six pennies' worth of light and nobody's paying!"),
                w("Every night."),
                e("I can see all the way up Old Mill Road. What's happened to the river?"),
                w("Why?"),
                e("There's a boy walking down the middle of it."),
                w("Is he all right?"),
                e("He's got a bucket. He keeps trying to fill it."),
                w("Which way's the mill?"),
            ),
            arrival = listOf(
                n("Tansy, from the cordial stall, hands Wren a little bottle."),
                w("Do I have to pay for this?"),
                n("Tansy says she'll come along and keep count."),
            ),
        ),
    )

    /** Old Mill Road */
    private fun chapter4() = mapOf(
        "grist_golem" to EnemyStory(
            intro = listOf(
                w("How long's that boy been down in the river?"),
                e("Since the water stopped."),
                w("Then why's the mill still going?"),
                e("I grind whatever comes down the chute."),
                w("Ever wonder what's up there?"),
            ),
            victory = listOf(
                e("I've found the top of the chute!"),
                w("What's up there?"),
                e("Wheat. Miles of it. I thought I was nearly finished."),
            ),
        ),
        "scarecrow_husk" to EnemyStory(
            intro = listOf(
                e("Would you ask that boy to go home? He's scaring off my crows."),
                w("I thought that was your job."),
                e("They come and sit with me at lunch."),
            ),
            victory = listOf(
                e("My field! Who's going to look after it?"),
                w("Look, your friends are coming up to see you."),
                e("That's nice. They've brought lunch."),
            ),
        ),
        "mill_wisp" to EnemyStory(
            intro = listOf(
                e("Want to see what's turning the wheel?"),
                w("Yes!"),
                e("So do I. Give me a leg up."),
            ),
            victory = listOf(
                e("Too far!"),
                w("Can you see anything?"),
                e("There's a star jammed in the axle. It's going round and round."),
                w("Oh, poor thing."),
            ),
        ),
        "millrace_golem" to EnemyStory(
            intro = listOf(
                w("Where's the water gone?"),
                e("I've been looking for it all evening."),
                w("Would a little height help?"),
            ),
            victory = listOf(
                e("Found the water!"),
                w("Is it yours?"),
                e("No. That's the sea. Mine was much smaller."),
            ),
        ),
        "straw_crow" to EnemyStory(
            intro = listOf(
                e("Nobody gets a grain past me."),
                w("Even in the dark?"),
                e("I never shut my eyes."),
            ),
            victory = listOf(
                e("I'm lighting up the whole field!"),
                w("See anybody?"),
                e("Every mouse in the county. They've noticed I can't get down."),
            ),
        ),
        "iron_miller" to EnemyStory(
            intro = listOf(
                e("I'll go to bed when that wheel stops."),
                w("It's turning without water."),
                e("I know."),
                w("How about I put you up for the night?"),
            ),
            victory = listOf(
                e("You said one night."),
            ),
        ),
        "millstone_giant" to EnemyStory(
            intro = listOf(
                w("How long's that star been going round in your wheel?"),
                e("Since the river dried up. It's the only thing keeping us going."),
                w("It must be awfully dizzy."),
                e("Six sacks left. Then you can have it."),
                w("I could wait."),
                e("Then why are you spelling something?"),
            ),
            victory = listOf(
                e("Oh, I do like it up here."),
                w("See?"),
                e("Put me back. The mill's stopped."),
                w("I've got the little star out. Where would you like it?"),
                e("In the axle."),
                w("Apart from there. I'll put it on your roof."),
                e("Can you get the water back?"),
                w("Can you see where it stops?"),
                e("Halfway down Ember Heath. It turns to steam."),
                w("Tell the boy to wait by the wheel. I'll fill that bucket."),
            ),
        ),
    )

    /** Ember Heath */
    private fun chapter5() = mapOf(
        "ember_hare" to EnemyStory(
            intro = listOf(
                w("Get out of the river! You're boiling it away!"),
                e("I'm trying to cool my feet."),
                w("Oh, I know somewhere lovely and cold."),
            ),
            victory = listOf(
                e("Where are my feet?"),
                w("Better already, then?"),
            ),
        ),
        "smoldering_husk" to EnemyStory(
            intro = listOf(
                w("Would you stand still a minute? You're setting fire to the grass."),
                e("I stood still for thirty years. I've only just learnt to walk."),
            ),
            victory = listOf(
                e("I've only been a star a minute and I miss my legs."),
                w("Where were you going?"),
                e("Across the road. I could see some friends of mine on the other side."),
            ),
        ),
        "heath_jackal" to EnemyStory(
            intro = listOf(
                e("Put that hare back."),
                w("Are you two friends?"),
                e("I've been chasing him since breakfast."),
                w("Oh, you must be tired."),
            ),
            victory = listOf(
                e("Can you put me a bit closer?"),
                w("How close?"),
                e("I'll tell you when."),
                w("Actually, I think I'll leave a gap."),
            ),
        ),
        "heath_blaze" to EnemyStory(
            intro = listOf(
                e("I can run from here to the river in six seconds."),
                w("Is that why it's boiling?"),
                e("Five if the wind's behind me."),
            ),
            victory = listOf(
                e("How long does it take to get round the sky?"),
                w("All night."),
                e("I'll do it in half."),
            ),
        ),
        "coal_salamander" to EnemyStory(
            intro = listOf(
                e("I was here first. Find your own pool."),
                w("There's a whole village waiting to drink that."),
                e("They can have it when I've finished my bath."),
            ),
            victory = listOf(
                e("It's freezing up here!"),
                w("Refreshing, isn't it?"),
                e("Send up my bath."),
            ),
        ),
        "ashen_stag" to EnemyStory(
            intro = listOf(
                e("You may cross my heath in peace."),
                w("Could I count the points on your antlers first? I'm ever so sleepy."),
                e("You may not."),
            ),
            victory = listOf(
                e("How many points did you get?"),
                w("Hold still. I've lost my place."),
            ),
        ),
        "cinder_matriarch" to EnemyStory(
            intro = listOf(
                e("Where are my little ones?"),
                w("See that row of stars?"),
                e("I told them to stay where I could see them."),
                w("Well, they have."),
                e("Bring them down."),
                w("They were boiling the river. There's a boy up the road with an empty bucket."),
                w("There's room for you up there too."),
                e("I beg your pardon?"),
                w("I left a gap in the middle."),
            ),
            victory = listOf(
                e("Oh, look at you all! Who put you in order of height?"),
                w("I had a little time while you were shouting."),
                w("Can you see the wheel down at the mill?"),
                e("It's turning again."),
                w("And the boy with the bucket?"),
                e("He's got it full to the brim. Oh, he's dropped it."),
                w("Oh, no!"),
                e("He's done it again. I think he likes filling it."),
                e("Wait. There's one missing. My littlest never came home."),
                w("Where is he?"),
                e("Over Barrow Downs. Somebody's got him stuck in a crown!"),
                w("Oh, I see him."),
                e("Go and get him."),
                w("I was going to."),
            ),
        ),
    )

    /** Barrow Downs */
    private fun chapter6() = mapOf(
        "barrow_shade" to EnemyStory(
            intro = listOf(
                w("Excuse me. Which of these kings is still up?"),
                e("They were all asleep till about a minute ago."),
                w("Was that when I shouted “HELLO”?"),
                e("Yes. Please don't do it again."),
            ),
            victory = listOf(
                e("I can see right through myself!"),
                w("You could do that before."),
                e("Yes, but now there's a little light on inside."),
            ),
        ),
        "tomb_beetle" to EnemyStory(
            intro = listOf(
                e("Nobody gets past this shell."),
                w("I only need to get to the other side of it."),
                e("Yes. That's past."),
            ),
            victory = listOf(
                e("Oh, come on. You can't just move the whole shell."),
            ),
        ),
        "thornback_badger" to EnemyStory(
            intro = listOf(
                w("Is this the way to the king's chamber?"),
                e("It was."),
                w("And now?"),
                e("It's my bedroom. Get out."),
            ),
            victory = listOf(
                e("I dug for three years to get away from the light."),
                w("Oh, I can put you behind a cloud."),
                e("One's just gone past. How do I get it back?"),
            ),
        ),
        "barrow_brock" to EnemyStory(
            intro = listOf(
                e("Who put my brother up there?"),
                w("Do you two get along?"),
                e("Why?"),
            ),
            victory = listOf(
                e("He wants my side of the cloud."),
                w("Well, take turns."),
                e("At our age?"),
            ),
        ),
        "bone_lantern" to EnemyStory(
            intro = listOf(
                e("Spare a little light? I can't find my way home."),
                w("Have you seen a little orange one? About the size of a pea?"),
                e("The king's got him stuck in his crown."),
                w("Right. Let's get you lit first."),
                e("Just a little!"),
            ),
            victory = listOf(
                e("I only needed enough to get home."),
            ),
        ),
        "bellkeeper" to EnemyStory(
            intro = listOf(
                e("I ring once every hundred years to wake the guard."),
                w("Every hundred years?"),
                e("To the minute."),
                w("How do I get on that list?"),
            ),
            victory = listOf(
                e("I'm too high up. They'll never hear me."),
                w("I think that's probably fine."),
            ),
        ),
        "barrowwight" to EnemyStory(
            intro = listOf(
                w("There's a little ember in your crown. His mum wants him back."),
                e("I need his heat to keep the frost out of my joints."),
                w("Your crown's made of ice. Have you tried taking it off?"),
                e("A king must wear his crown."),
                w("Well, I'm not going back to his mum empty-handed."),
            ),
            victory = listOf(
                e("My knees! Not a twinge."),
                w("How's the little fellow?"),
                e("He's tucked up with his mother. Warm as toast."),
                w("Did she say anything?"),
                e("Quite a bit."),
                e("She's counted her children twice. Still one short."),
                w("Another one?"),
                e("She thinks the flame in the lighthouse is hers. It's trying to get out."),
                w("I really ought to have counted them."),
            ),
        ),
    )

    /** The Lighthouse */
    private fun chapter7() = mapOf(
        "salt_gull" to EnemyStory(
            intro = listOf(
                w("Have you seen a little flame anywhere?"),
                e("There's something flapping about in the lighthouse."),
                w("How long's it been in there?"),
                e("Since I shut the window. It kept blinking at me."),
                w("Well, open it."),
                e("And have it start up again?"),
            ),
            victory = listOf(
                e("Where do I land?"),
                w("You can stop flapping."),
                e("Oh."),
                e("Oh, that's very nice."),
            ),
        ),
        "lantern_crab" to EnemyStory(
            intro = listOf(
                e("Keep your fingers out of my shell."),
                w("I'm looking for a light."),
                e("This one's mine. I lugged it all the way here."),
            ),
            victory = listOf(
                e("I'm the brightest thing up here!"),
                w("Very nearly."),
                e("Who's that?"),
                w("That's Dottie. She was first."),
            ),
        ),
        "black_beacon" to EnemyStory(
            intro = listOf(
                e("Give me the light you're carrying."),
                w("What did you do with the last one?"),
                e("Burnt it."),
                w("Then you can make your own light."),
            ),
            victory = listOf(
                e("How long do I have to keep this up?"),
                w("Till morning."),
                e("And tomorrow?"),
                w("You're getting the idea."),
            ),
        ),
        "wick" to EnemyStory(
            intro = listOf(
                w("There you are! Your mother's been looking for you."),
                e("My mother's a moth."),
                w("Oh. Wrong fire."),
                e("I'm the night keeper."),
                w("Then why are you trying to get out?"),
                e("I get one night off a week."),
                w("Who minds the lamp?"),
                e("First one to catch me."),
            ),
            victory = listOf(
                e("Oh! Am I the star over the lighthouse?"),
                w("Yes. Can you see your reflection in the big lens?"),
                e("It's shining all the way out to sea!"),
                w("Then your reflection can mind the lamp. You're off duty."),
                e("I'm coming with you."),
                w("You could go anywhere."),
                e("You know how to get people out of work."),
                e("That big flame up there wants me to tell you she's got them all."),
                w("Where was the missing one?"),
                e("She forgot to count the one she was cuddling."),
                n("From the trees beyond the lighthouse, two high whistles and one low."),
                w("Is that an owl?"),
                e("I hear it every night. Nobody ever answers."),
                w("Oh, I hate that."),
            ),
            escape = listOf(
                e("Time's up!"),
                w("Where do I find you for another go?"),
                e("Same lamp. Try not to be late."),
            ),
        ),
    )

    /** Owlery Wood */
    private fun chapter8() = mapOf(
        "night_owlet" to EnemyStory(
            intro = listOf(
                w("Was that you whistling?"),
                e("No."),
                w("Can you do it?"),
                e("I can do a mouse."),
            ),
            victory = listOf(
                e("Squeak."),
                w("Oh, that's good!"),
                e("It used to be. Now the mice just look up and laugh."),
            ),
        ),
        "hedgerow_badger" to EnemyStory(
            intro = listOf(
                e("I know you."),
                w("Have we met?"),
                e("I'm here about my brothers."),
            ),
            victory = listOf(
                e("I see you've given them a cloud."),
                w("A nice big one."),
                e("I'll have my own, please."),
            ),
        ),
        "mossling" to EnemyStory(
            intro = listOf(
                w("You remind me of a reed I know."),
                e("Tall chap? Went missing off the bend?"),
                w("He's a star now. Just above the bend."),
                e("Well, you're not doing that to me."),
            ),
            victory = listOf(
                e("Oh, there's the reed!"),
                w("Give him a wave."),
                e("He says he wants a word with you."),
            ),
        ),
        "old_hoot" to EnemyStory(
            intro = listOf(
                w("I'm looking for an owl that goes…"),
                n("From deep in the wood, two high whistles and one low."),
                e("Shh! This is a library."),
                w("That wasn't me. That's who I'm looking for."),
                e("Well, it's a dreadful owl."),
            ),
            victory = listOf(
                e("I can hear it much better up here."),
                w("Well?"),
                e("Still dreadful."),
            ),
        ),
        "acorn_sprite" to EnemyStory(
            intro = listOf(
                e("If you see anything coming down, duck."),
                w("Are you shooting acorns at the stars?"),
                e("I'm planting oaks on the moon."),
            ),
            victory = listOf(
                e("Oh, I'll make it easily from here."),
                w("You haven't got your slingshot."),
                e("Could you throw it up?"),
            ),
        ),
        "hollow_antler" to EnemyStory(
            intro = listOf(
                e("A star used to nest in each of my antlers."),
                w("Would you like another?"),
                e("Could I have two?"),
                w("I can start with you."),
                e("I said in my antlers!"),
            ),
            victory = listOf(
                e("There's only one of me."),
                w("I'll put a little star beside you for company."),
                e("And one on the other side, please."),
            ),
        ),
        "moonhorn" to EnemyStory(
            intro = listOf(
                e("Stop asking my owls to whistle."),
                w("I'm looking for the one that does two high notes and one low."),
                e("That's no owl. That's a lost star."),
                w("Can you see where it is?"),
                e("Not from this branch. There's a hill in the way."),
                w("I can get you higher."),
                e("I'm quite fond of this branch."),
            ),
            victory = listOf(
                e("I can see over the hill. And the next six. How do I get back to my tree?"),
                w("Is there a little light on any of them?"),
                e("No. The call's coming up through Whispering Gorge."),
                e("Whistle it back. Two high, one low. That tells it you're coming."),
                w("Will you tell me if I get it right?"),
                n("Two high notes. A little puff of air."),
                e("Nearly. Less puff."),
            ),
        ),
    )

    /** Whispering Gorge */
    private fun chapter9() = mapOf(
        "gorge_echo" to EnemyStory(
            intro = listOf(
                w("Is anybody there?"),
                e("Anybody there?"),
                w("Oh, I should have expected that."),
                e("You should have."),
            ),
            victory = listOf(
                e("How do I get down?"),
                w("Get down?"),
                e("Very funny."),
            ),
        ),
        "gorge_shade" to EnemyStory(
            intro = listOf(
                e("I've come all the way downriver to get some quiet."),
                w("From the barrows?"),
                e("Some idiot woke all the kings."),
                w("Terrible."),
            ),
            victory = listOf(
                e("There's the Barrowwight."),
                w("Tell him I said hello."),
                e("He's just told me who it was."),
            ),
        ),
        "gate_sentinel" to EnemyStory(
            intro = listOf(
                e("Nobody passes without an escort."),
                w("Come with me, then."),
                e("I can't leave my post."),
            ),
            victory = listOf(
                e("How am I supposed to escort you from up here?"),
                w("Just shout if I take a wrong turn."),
                e("You have."),
            ),
        ),
        "long_echo" to EnemyStory(
            intro = listOf(
                e("“Just five more minutes, Mum.”"),
                w("Where did you hear that?"),
                e("A little girl shouted it into the gorge years and years ago."),
                w("That was me! I'd found a lovely warm rock to lie on."),
            ),
            victory = listOf(
                e("Would you like to hear the rest?"),
                w("From up there? Everybody'll hear!"),
                e("“I'm perfectly capable of going to the toilet by myself!”"),
            ),
        ),
        "chime_bat" to EnemyStory(
            intro = listOf(
                w("Would you listen to my whistle?"),
                e("Go on."),
                n("Two high notes. A squeak."),
                e("Yes?"),
            ),
            victory = listOf(
                e("I can hear all my cousins from up here!"),
                w("What did that last note sound like?"),
                e("You just called every one of us by name."),
            ),
        ),
        "last_whisper" to EnemyStory(
            intro = listOf(
                e("Tell me a secret."),
                w("I sleep with a little bear."),
                e("Everyone knows that."),
                w("Do they? Well, I do miss him."),
            ),
            victory = listOf(
                e("I can see him on your pillow."),
                w("Is he under the covers?"),
                e("Up to his nose."),
            ),
        ),
        "gorge_choir" to EnemyStory(
            intro = listOf(
                e("You there. We need a low voice."),
                w("Oh, so do I!"),
                e("We'll give you the first two notes. Take a nice deep breath."),
                n("Two high notes."),
                w("I can't do it with all three of you looking at me."),
            ),
            victory = listOf(
                e("How are we supposed to sing together? You've put us miles apart."),
                w("Can you look away a minute?"),
                e("All right."),
                n("Two high whistles. One low."),
                w("There!"),
                n("Two high whistles. One low."),
                w("Was that you?"),
                e("No."),
                n("Two high whistles. One low. Then again, a little faster."),
                e("It's on the far side of the Dusk Gate."),
                w("I heard you! I'm coming!"),
            ),
        ),
    )

    /** The Dusk Gate */
    private fun chapter10() = mapOf(
        "gate_warder" to EnemyStory(
            intro = listOf(
                e("Gate closes at sunset."),
                w("When do you open?"),
                e("When the sun comes up."),
                w("If I lie down to wait, I won't be up till lunch."),
            ),
            victory = listOf(
                e("Who's going to lock up at sunset?"),
                w("Nobody. Lovely, isn't it?"),
            ),
        ),
        "dusk_wraith" to EnemyStory(
            intro = listOf(
                e("When I go out, the gate is sealed."),
                w("What if you stay on?"),
            ),
            victory = listOf(
                e("How long do stars last?"),
                w("Would you like the short answer?"),
                e("Please."),
                w("Ages."),
            ),
        ),
        "iron_beetle" to EnemyStory(
            intro = listOf(
                w("Are you the lock?"),
                e("I'm the key. Nobody turns me."),
            ),
            victory = listOf(
                e("That is not how you turn a key!"),
            ),
        ),
        "gatekeeper" to EnemyStory(
            intro = listOf(
                e("What's your business in the wood?"),
                w("Someone's lost in there."),
                e("Everyone in there is lost. That's why we put the gate up."),
            ),
            victory = listOf(
                e("I've found the way through the wood! Oh. It comes right back to the gate."),
            ),
        ),
        "bronze_raven" to EnemyStory(
            intro = listOf(
                e("No whistling. It brings the dogs."),
                w("There's a dog?"),
            ),
            victory = listOf(
                n("Wren whistles two high notes and one low. A dog barks nearby."),
                e("You did that on purpose."),
            ),
        ),
        "dusk_hound" to EnemyStory(
            intro = listOf(
                w("Hello, handsome. Want to help me find somebody?"),
                e("Rrrrr."),
                w("I know what that means now."),
            ),
            victory = listOf(
                e("Awooooo!"),
                w("Lovely. A bit higher on the first two."),
            ),
        ),
        "exiled_warden" to EnemyStory(
            intro = listOf(
                e("I let one girl through after hours and they took my keys."),
                w("What did she look like?"),
                e("Hood. Scarf. Star on a stick."),
                w("Did she have a gap in her front teeth?"),
            ),
            victory = listOf(
                e("I'd know that gap anywhere. Did you find your way home?"),
                w("Oh, yes. You left the gate open."),
                e("I did. That's how I lost my job. Now I get to look at it all night."),
            ),
        ),
        "dusk_warden" to EnemyStory(
            intro = listOf(
                e("Nothing crosses this gate while I'm on duty."),
                n("Two high notes. One low."),
                w("That's a little star. It's calling for help."),
                e("It's safe in the wood. There's a great deal out here that could harm it."),
                w("You mean me, don't you?"),
            ),
            phases = listOf(
                e("Very well."),
            ),
            victory = listOf(
                e("Your little star's gone under the trees."),
                w("How do I get through?"),
                e("Lift the latch as you push. It sticks."),
                w("Thank you."),
                e("If you find it, ask before you send it up here."),
                w("I always ask."),
                e("And wait for the answer."),
            ),
        ),
    )
}
