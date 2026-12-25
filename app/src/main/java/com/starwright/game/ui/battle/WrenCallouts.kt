package com.starwright.game.ui.battle

import com.starwright.game.logic.WordPreview
import kotlin.random.Random

/** The small bubble while spelling. A preview can change or be cancelled, so nothing has landed yet. */
internal object WrenCallouts {
    // One finishing thought per Dusk opponent, including the optional routes, then one per later boss.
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
        // The bosses of Midnight and Before Dawn
        "antlered_hush" to "This'll only be loud for a second.",
        "mycelial_crown" to "Everybody up!",
        "rime_widow" to "Mind the thread.",
        "bell_below" to "Just the edge, please.",
        "briar_duke" to "Up you go, Your Grace.",
        "moth_abbess" to "They'll follow you anywhere.",
        "rook_parliament" to "All those in favour?",
        "foreman_of_rust" to "Going up.",
        "starless_lake" to "Spit them out.",
        "night_mother" to "Arms down, love.",
        "thunderhead" to "Open wide.",
        "astronomer_engine" to "Look up.",
        "ash_orchardist" to "Out from under there!",
        "comet_hound_alpha" to "Drop it!",
        "falling_star" to "Got you.",
        "road_warden" to "Last lamp.",
        "hollow_wren" to "My turn.",
        "unwritten" to "Here's one you haven't got.",
        "star-eater" to "Mind the elbows.",
        "hollow" to "Night night.",
    )

    /** For every later foe without a line of its own. */
    private val sharedFinish = listOf("One more for the sky.", "Hold still for me.", "Nearly there now.", "Off you pop.", "This ought to do it.", "Then it's bedtime.")

    private val short = listOf("That'll do.", "I know this one.", "Let's try it.", "Mm-hm.", "This one?")
    private val long = listOf("That's a nice long one.", "All of those, please.", "I like this one.", "Ooh, look at that.")
    private val strong = listOf("You ready?", "Ooh, this'll do.", "Give me some room!", "Here goes!")

    /** Her lines over the killing blow's cut-in. */
    val killing = listOf("It's time for bed!", "Last word's mine!", "Say goodnight!")

    /** The cut-in's line: any of [killing] but the [last] one shown. The last fight of the story keeps its own. */
    fun killingBlow(enemyId: String, last: String?, random: Random): String =
        if (enemyId == "hollow") finishing(enemyId) else (killing - setOfNotNull(last)).random(random)

    /** What she thinks as she spells the word that finishes this foe. */
    fun finishing(enemyId: String): String = finish[enemyId] ?: sharedFinish[(enemyId.hashCode() and Int.MAX_VALUE) % sharedFinish.size]

    fun preview(enemyId: String, turn: Int, aim: WordPreview): String? {
        if (!aim.valid) return null
        // Steady for each foe, so changing the word doesn't change the thought.
        if (aim.lethal) return finishing(enemyId)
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
