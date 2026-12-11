package com.starwright.game.logic

enum class Speaker { NARRATOR, WREN, ENEMY }

data class Line(val speaker: Speaker, val text: String)

/** What is said before and after a battle, and when Wren runs from it. */
data class EnemyStory(val intro: List<Line>, val victory: List<Line>, val defeat: List<Line>, val flee: List<Line>)

/** Starwright's own dialogue for chapter 1. */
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
                w("Not a chance. Let's see how you like a few words instead."),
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
                w("The Dimming Shore is bright again. On to the next stretch of sky."),
            ),
            defeat = listOf(e("Another lamp, snuffed.")),
            flee = listOf(e("Go. The dark will still be here."), w("So will I. Count on it.")),
        ),
        "reedling" to EnemyStory(
            intro = listOf(
                n("Reeds as tall as lampposts lean over the path, whispering to each other."),
                e("Mine. Mine. All the shallows are mine."),
                w("I'm only passing through. Probably."),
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
                w("Saltmarsh Reach is lit. On to the next stretch of sky."),
            ),
            defeat = listOf(e("Sleep in the reeds, little light.")),
            flee = listOf(e("Go, then. The marsh can wait."), w("So can I. I'll be back.")),
        ),
    )

    fun of(enemy: EnemyDef): EnemyStory = stories[enemy.id] ?: EnemyStory(
        intro = listOf(n("${enemy.name} blocks the way."), w("Let's get this over with.")),
        victory = listOf(w("That's one more star.")),
        defeat = listOf(e("Not today, scribe.")),
        flee = listOf(e("Run, scribe."), w("I'll be back!")),
    )
}
