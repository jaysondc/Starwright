package com.starwright.game.ui.battle

import com.starwright.game.logic.WordPreview

/** The small bubble while spelling. A preview can change or be cancelled, so nothing has landed yet. */
internal object WrenCallouts {
    // One finishing thought per Dusk opponent, including the optional routes.
    private val finish = mapOf(
        // The Dimming Shore
        "gloomwisp" to "Hold still, little one.",
        "murk_moth" to "Up you go, sweetheart.",
        "brine_lurker" to "Let the fish be.",
        "rust_owl" to "Message received!",
        "cinder_jackal" to "Ears up!",
        "wickless_knight" to "A light for you, sir.",
        "lampless_king" to "Nice view up there.",
        // Saltmarsh Reach
        "reedling" to "Mind your roots.",
        "bog_lantern" to "My turn to lead.",
        "mire_toad" to "One big hop!",
        "old_snapjaw" to "Open wide.",
        "marsh_skater" to "Race you!",
        "grandmother_mire" to "Goodnight, Gran.",
        "marsh_mother" to "For the little ones.",
        // Lanternfair
        "pocket_imp" to "Hands where I can see!",
        "wax_wraith" to "Make a wish.",
        "fair_lantern" to "A little higher…",
        "fair_pickpocket" to "Empty your pockets.",
        "ribbon_magpie" to "Something shiny?",
        "mask_collector" to "Peekaboo.",
        "candlemonger" to "This one's free.",
        // Old Mill Road
        "grist_golem" to "Duck, everybody!",
        "scarecrow_husk" to "Shoo!",
        "mill_wisp" to "Out of the flour!",
        "millrace_golem" to "Here comes the tide!",
        "straw_crow" to "Off the wheat, you.",
        "iron_miller" to "My turn to wind up.",
        "millstone_giant" to "One last turn.",
        // Ember Heath
        "ember_hare" to "Hop to it!",
        "smoldering_husk" to "Stand back a bit.",
        "heath_jackal" to "Fetch!",
        "heath_blaze" to "Out you go!",
        "coal_salamander" to "Watch that tail.",
        "ashen_stag" to "Antlers down, please.",
        "cinder_matriarch" to "Save a spark for me.",
        // Barrow Downs
        "barrow_shade" to "Sweet dreams.",
        "tomb_beetle" to "Right under the shell…",
        "thornback_badger" to "I'll take this side.",
        "barrow_brock" to "Back to bed.",
        "bone_lantern" to "Give that light back.",
        "bellkeeper" to "Let them sleep.",
        "barrowwight" to "Lie down, Your Majesty.",
        // The Lighthouse
        "salt_gull" to "Go on, shoo!",
        "lantern_crab" to "Mind the pincers.",
        "black_beacon" to "Lights out.",
        "wick" to "Almost got you!",
        // Owlery Wood
        "night_owlet" to "Ready to fly?",
        "hedgerow_badger" to "Home you go.",
        "mossling" to "Just a little nudge.",
        "old_hoot" to "Who's sleepy now?",
        "acorn_sprite" to "Catch!",
        "hollow_antler" to "Right between those…",
        "moonhorn" to "Eyes on me.",
        // Whispering Gorge
        "gorge_echo" to "Say this back.",
        "gorge_shade" to "I can hear you.",
        "gate_sentinel" to "Coming through!",
        "long_echo" to "Still with me?",
        "chime_bat" to "Cover your ears.",
        "last_whisper" to "A little louder?",
        "gorge_choir" to "All together now!",
        // The Dusk Gate
        "gate_warder" to "Excuse me.",
        "dusk_wraith" to "There you are.",
        "iron_beetle" to "Found a gap.",
        "gatekeeper" to "Knock, knock.",
        "bronze_raven" to "Mind your feathers.",
        "dusk_hound" to "Stay.",
        "exiled_warden" to "Let me through.",
        "dusk_warden" to "Open up!",
    )

    private val short = listOf("That'll do.", "I know this one.", "Let's try it.", "Mm-hm.", "This one?")
    private val long = listOf("Oh, it all fits!", "Got every letter.", "I like this one.", "Ooh, look at that.")
    private val strong = listOf("You ready?", "Ooh, this'll do.", "Give me some room!", "Here goes!")

    fun preview(enemyId: String, turn: Int, aim: WordPreview): String? {
        if (!aim.valid) return null
        val lastLine = finish[enemyId] ?: return when {
            aim.tier >= 3 -> "That belongs in the sky."
            aim.word.length >= 5 -> "A fine find!"
            else -> "That fits."
        }
        if (aim.lethal) return lastLine
        when (aim.word.uppercase()) {
            "NAP", "BED", "SLEEP" -> return "Yes, please."
            "STAR", "STARS" -> return "I make those!"
            "WREN" -> return "That's me!"
            "YAWN" -> return "Oh, don't start…"
        }
        // Stable across recomposition and extensions within a band. Don't consume combat RNG.
        val lines = when {
            aim.tier >= 3 -> strong
            aim.word.length >= 5 -> long
            else -> short
        }
        return lines[((enemyId.hashCode() and Int.MAX_VALUE) % lines.size + turn) % lines.size]
    }
}
