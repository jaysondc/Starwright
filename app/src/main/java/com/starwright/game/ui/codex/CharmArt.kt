package com.starwright.game.ui.codex

import androidx.compose.ui.graphics.Color
import com.starwright.game.logic.Charm
import com.starwright.game.logic.Charms
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

/*
 * How each charm looks on the Charms page: its medallion's rim (where it came from), its category, a short label for
 * chips, and its engraved icon (24-unit paths: an accent fill, an optional second fill, and the ink line). Taken from
 * the "Starwright menus" design canvas.
 */

/** A medallion's rim says where the charm came from. */
enum class Rim(val color: Color, val dark: Color, val label: String, val glows: Boolean) {
    START(Color(0xFFD08C55), Color(0xFF8F5A30), "Starting gear", false),
    FIGHT(Color(0xFFD08C55), Color(0xFF8F5A30), "Bronze rim · won in battle", false),
    FEAT(Color(0xFFCFD6E6), Color(0xFF7E879C), "Silver rim · an achievement", false),
    UPGRADE(Color(0xFFF2C14E), Color(0xFFB0831F), "Gold rim · an upgrade", true),
    FAMILIAR(Color(0xFF6FD3C7), Color(0xFF2F8A80), "Living rim · a familiar", true),
    FINALE(Color(0xFF9FF2FF), Color(0xFF4FB6C6), "Starmetal rim · act finale", true),
}

/** The Charms page's filters. */
enum class CharmTag(val label: String, val color: Color) {
    WORDS("Words", Color(0xFFFF9A5C)),
    GUARD("Guard", Color(0xFF7FB6FF)),
    STARS("Stars", Color(0xFFF2C14E)),
    HELP("Helpers", Color(0xFF8BE9A8)),
}

data class CharmLook(
    val rim: Rim,
    val tag: CharmTag,
    val short: String,
    /** Where it's found, as a hint for one not found yet. */
    val hint: String,
    val fill: String,
    val ink: String,
    val accent: Color?,
    val fill2: String?,
    val accent2: Color?,
)

object CharmArt {
    private val legacyLooks: Map<Charm, CharmLook> = mapOf(
        Charm.THREAD to CharmLook(Rim.FIGHT, CharmTag.WORDS, "Plain streak +1 / +2", Charm.THREAD.earnedBy,
            "M7 6H17V18H7Z", "M5 5H19 M5 19H19 M7 5V19 M17 5V19 M7 10L17 7 M7 14L17 11 M7 18L17 15L21 20",
            Color(0xFFF3BB83), null, null),
        Charm.CLASP to CharmLook(Rim.FIGHT, CharmTag.STARS, "Two lights +3", Charm.CLASP.earnedBy,
            "M8 5L10 9L14 10L10 11L8 15L6 11L2 10L6 9Z",
            "M8 5L10 9L14 10L10 11L8 15L6 11L2 10L6 9Z M16 9L18 13L22 14L18 15L16 19L14 15L10 14L14 13Z",
            Color(0xFFF2C14E), "M16 9L18 13L22 14L18 15L16 19L14 15L10 14L14 13Z", Color(0xFF8DD6ED)),
        Charm.TELESCOPE to CharmLook(Rim.FIGHT, CharmTag.STARS, "Forging words +1", Charm.TELESCOPE.earnedBy,
            "M3 12L18 3L21 10L5 15Z", "M3 12L18 3L21 10L5 15Z M13 6L16 12 M11 13L7 21 M11 13L16 21",
            Color(0xFF84B3DE), null, null),
        Charm.WAGER to CharmLook(Rim.FIGHT, CharmTag.WORDS, "Pay HP for +2", Charm.WAGER.earnedBy,
            "M12 3a9 9 0 1 0 .01 0Z", "M12 3a9 9 0 1 0 .01 0Z M6 16L17 8 M9 14L8 9L12 12 M13 11L16 15L16 9",
            Color(0xFFFF927B), null, null),
        Charm.FEATHER to CharmLook(Rim.FIGHT, CharmTag.WORDS, "1st word +100%", "First win over the Gloomwisp · Chapter 1",
            "M19 3.5C12.5 4.5 7.6 9.4 6.6 16.4l2.6.6C14.2 15.4 18.6 10.6 19 3.5Z",
            "M19 3.5C12.5 4.5 7.6 9.4 6.6 16.4l2.6.6C14.2 15.4 18.6 10.6 19 3.5Z M4 20.5 15.5 8.5 M10.6 13l-2.2-.4 M13 10.6l-1.6-1.2",
            Color(0xFF6FD3C7), null, null),
        Charm.LENS to CharmLook(Rim.FIGHT, CharmTag.WORDS, "Nouns +2", "First win over the Murk Moth · Chapter 1",
            "M10 4a6 6 0 1 0 .01 0Z",
            "M10 4a6 6 0 1 0 .01 0Z M14.4 14.4l5.6 5.6 M7.4 8.6a3 3 0 0 1 2.6-1.8",
            Color(0xFFBFE6FF), null, null),
        Charm.DEWCUP to CharmLook(Rim.FIGHT, CharmTag.GUARD, "Dewdrops +8", "First win over the Brine Lurker · Chapter 1",
            "M5.7 11.2 6.6 17q5.4 2.4 10.8 0l.9-5.8Q12 13 5.7 11.2Z M12 1.2c1.4 1.9 2.1 3 2.1 3.8a2.1 2.1 0 0 1-4.2 0c0-.8.7-1.9 2.1-3.8Z",
            "M5 9.2 6.6 17q5.4 2.4 10.8 0L19 9.2 M5 9.2q7 3 14 0 M5 9.2q7-2.6 14 0 M12 1.2c1.4 1.9 2.1 3 2.1 3.8a2.1 2.1 0 0 1-4.2 0c0-.8.7-1.9 2.1-3.8Z M10 19.5V21h4v-1.5",
            Color(0xFF8FD3F0), null, null),
        Charm.THIMBLE to CharmLook(Rim.FIGHT, CharmTag.GUARD, "Hits −1", "First win over the Rust Owl · Chapter 1",
            "M7 19v-7.5Q7 4.5 12 4.5T17 11.5V19Z",
            "M7 19v-7.5Q7 4.5 12 4.5T17 11.5V19 M5.5 19.5h13 M10 9h.01 M12 7.8h.01 M14 9h.01 M9.6 12h.01 M12 11h.01 M14.4 12h.01 M9.6 15h.01 M12 14h.01 M14.4 15h.01",
            Color(0xFFAEB6CC), null, null),
        Charm.QUILL to CharmLook(Rim.FIGHT, CharmTag.WORDS, "Verbs +30%", "First win over the Cinder Jackal · Chapter 1",
            "M20.5 3C14.5 3.4 10 7.4 9 13l2.4 2.4C17 14.4 21 9.4 20.5 3Z",
            "M20.5 3C14.5 3.4 10 7.4 9 13l2.4 2.4C17 14.4 21 9.4 20.5 3Z M10.2 14.2 4 20.5 M15.6 8.4l-3.4 3.4 M2.5 9.5h3 M2 13h2.5",
            Color(0xFFFF9A5C), null, null),
        Charm.SKYCHART to CharmLook(Rim.FIGHT, CharmTag.STARS, "Spend 2+ lights for +2", "Meet the Lampless King · Chapter 1",
            "M12 8.3l1 2.5 2.6.2-2 1.7.6 2.6-2.2-1.4-2.2 1.4.6-2.6-2-1.7 2.6-.2Z",
            "M3.5 6 9 4l6 2 5.5-2v14L15 20l-6-2-5.5 2Z M9 4v14 M15 6v14",
            Color(0xFFF2C14E), null, null),
        Charm.PRISM to CharmLook(Rim.FEAT, CharmTag.GUARD, "Adjectives heal 3", "Achievement · Wordsmith, Bronze",
            "M12 4.5 19.5 18h-15Z",
            "M12 4.5 19.5 18h-15Z M1.5 13 8.2 11.3 M15.5 10.8l7-2.6 M16.5 12.6h6 M17.5 14.4l5 2",
            Color(0xFFC7A8FF), null, null),
        Charm.BOOTS to CharmLook(Rim.FEAT, CharmTag.WORDS, "7+ letters +30%", "Achievement · Long Haul, Bronze",
            "M7 3.5h6V13l6.4 2.6c1 .4 1.6 1.3 1.6 2.4V20H7Z",
            "M7 3.5h6V13l6.4 2.6c1 .4 1.6 1.3 1.6 2.4V20H7Z M7 17.5h14 M9.5 7H13 M9.5 10H13",
            Color(0xFFC9743F), null, null),
        Charm.LODESTONE to CharmLook(Rim.FEAT, CharmTag.WORDS, "Rare letters +3", "Achievement · Rare Air, Bronze",
            "M5.5 4H10v8.5a2 2 0 0 0 4 0V4h4.5v8.5a6.5 6.5 0 0 1-13 0Z",
            "M5.5 4H10v8.5a2 2 0 0 0 4 0V4h4.5v8.5a6.5 6.5 0 0 1-13 0Z M5.5 7.5H10 M14 7.5h4.5 M2.5 2.5 4 4 M21.5 2.5 20 4",
            Color(0xFFFF6B7A), null, null),
        Charm.PEBBLE to CharmLook(Rim.FEAT, CharmTag.HELP, "Extra drops", "Achievement · Collector: carry 5 of one item",
            "M4.5 14c0-4.6 4-7.5 8.5-7.5 4.6 0 7 3.2 7 7 0 3.4-3.4 5-8 5-4.6 0-7.5-1.4-7.5-4.5Z",
            "M4.5 14c0-4.6 4-7.5 8.5-7.5 4.6 0 7 3.2 7 7 0 3.4-3.4 5-8 5-4.6 0-7.5-1.4-7.5-4.5Z M8.2 11.6q1.4-2.2 3.8-2.6 M18.5 2.5V6 M16.75 4.25h3.5",
            Color(0xFF9CC9BF), null, null),
        Charm.TWIN_BELL to CharmLook(Rim.FIGHT, CharmTag.WORDS, "Double letters +25%", "Meet the Marsh Mother · Chapter 2",
            "M3.5 16c0-6 2-8.5 5-8.5s5 2.5 5 8.5Z M10.5 17c0-6 2-8.5 5-8.5s5 2.5 5 8.5Z",
            "M3.5 16c0-6 2-8.5 5-8.5s5 2.5 5 8.5Z M10.5 17c0-6 2-8.5 5-8.5s5 2.5 5 8.5Z M8.5 18.2h.01 M15.5 19.2h.01 M8.5 7.5V4.5h7v4",
            Color(0xFFF2C14E), null, null),
        Charm.GLOVES to CharmLook(Rim.FIGHT, CharmTag.GUARD, "Thorn-proof", "Meet the Candlemonger · Chapter 3",
            "M7 21v-9L4.9 9.4c-.7-.9-.5-1.9.3-2.3.8-.4 1.6 0 2.1.8L8 9V5c0-1.1.9-2 2-2h4.5C16.4 3 18 4.6 18 6.5V15c0 2.5-1.2 4.6-3 6Z",
            "M7 21v-9L4.9 9.4c-.7-.9-.5-1.9.3-2.3.8-.4 1.6 0 2.1.8L8 9V5c0-1.1.9-2 2-2h4.5C16.4 3 18 4.6 18 6.5V15c0 2.5-1.2 4.6-3 6Z M11.2 3.2V9 M14.4 3.1V9 M7 17.5h11",
            Color(0xFF8BE9A8), null, null),
        Charm.MOON_SHELL to CharmLook(Rim.FIGHT, CharmTag.GUARD, "Start warded 10%", "Somewhere on Old Mill Road · Chapter 4",
            "M4 15C6.5 6 17.5 6 20 15q-8 4.5-16 0Z",
            "M4 15C6.5 6 17.5 6 20 15q-8 4.5-16 0Z M12 7.4v9.8 M8.6 8.4l1.6 8.6 M15.4 8.4l-1.6 8.6 M5.8 11 8 16.4 M18.2 11 16 16.4 M10 17.6l1 2.4h2l1-2.4",
            Color(0xFFE6DDF7), null, null),
        Charm.TINDER_BOX to CharmLook(Rim.FIGHT, CharmTag.WORDS, "Sets foes alight", "Somewhere on Ember Heath · Chapter 5",
            "M12 1.5c1.5 2.5 4 4 4 7a4 4 0 0 1-8 0c0-1.7 1-2.7 1.8-3.5 0 1.3.6 2.2 1.3 2.2 0-1.7-.3-3.6.9-5.7Z",
            "M12 1.5c1.5 2.5 4 4 4 7a4 4 0 0 1-8 0c0-1.7 1-2.7 1.8-3.5 0 1.3.6 2.2 1.3 2.2 0-1.7-.3-3.6.9-5.7Z M4 13h16v7H4Z M4 15.5h16 M11 17.8h2",
            Color(0xFFFF8A4C), null, null),
        Charm.HOURGLASS to CharmLook(Rim.FIGHT, CharmTag.GUARD, "Hazards −1 turn", "Somewhere on the Barrow Downs · Chapter 6",
            "M8.4 19.6Q12 16 15.6 19.6Z M9.2 6.5h5.6L12 10Z",
            "M6 3h12 M6 21h12 M7.5 3c0 5 3.5 6.5 3.5 9s-3.5 4-3.5 9 M16.5 3c0 5-3.5 6.5-3.5 9s3.5 4 3.5 9",
            Color(0xFFE8C27A), null, null),
        Charm.WICK to CharmLook(Rim.FAMILIAR, CharmTag.HELP, "Cleans 2 hazards", "Somewhere near the Lighthouse · Chapter 7",
            "M12 9C8.5 3.5 3.2 4 3.6 9c.4 4 4.4 4.2 8.4 2Z M12 9c3.5-5.5 8.8-5 8.4 0-.4 4-4.4 4.2-8.4 2Z M12 12c-2.8 1.8-5.4 4.4-4.6 6.6 1.2 1.6 3.6-1.4 4.6-4.2Z M12 12c2.8 1.8 5.4 4.4 4.6 6.6-1.2 1.6-3.6-1.4-4.6-4.2Z",
            "M12 9C8.5 3.5 3.2 4 3.6 9c.4 4 4.4 4.2 8.4 2Z M12 9c3.5-5.5 8.8-5 8.4 0-.4 4-4.4 4.2-8.4 2Z M12 12c-2.8 1.8-5.4 4.4-4.6 6.6 1.2 1.6 3.6-1.4 4.6-4.2Z M12 12c2.8 1.8 5.4 4.4 4.6 6.6-1.2 1.6-3.6-1.4-4.6-4.2Z M12 7.5V17 M12 7.5Q10.6 4 9 3.2 M12 7.5Q13.4 4 15 3.2",
            Color(0xFFFFD27A), null, null),
        Charm.ECHO_SHELL to CharmLook(Rim.FIGHT, CharmTag.WORDS, "Chained words +30%", "Somewhere in Owlery Wood · Chapter 8",
            "M4 19 8.6 6.5C11 4 16 3.6 18.6 6.8c2.6 3.2 1.6 7.2-1.6 9.2Z",
            "M4 19 8.6 6.5C11 4 16 3.6 18.6 6.8c2.6 3.2 1.6 7.2-1.6 9.2Z M8.6 6.5c2.6 2.6 5.4 6 8.4 9.5 M11.2 5.1c1 3.4 3.6 6.6 6.9 8.7 M20.5 18.5q1.6-1.6 1.2-4 M18.5 20.5q2.4.2 3.6-1.6",
            Color(0xFFFFB0B9), null, null),
        Charm.GLASS_NEEDLE to CharmLook(Rim.FIGHT, CharmTag.WORDS, "4-letter words +5", "Somewhere in Whispering Gorge · Chapter 9",
            "M18.4 3.6 20.4 5.6 7.2 18.8 4 20l1.2-3.2Z",
            "M18.4 3.6 20.4 5.6 7.2 18.8 4 20l1.2-3.2Z M16.8 6.4l.9.9 M17.2 6.8C21 9 19.5 13 16.5 15.4S14 19.5 17.6 20.2",
            Color(0xFFC8EEFF), null, null),
        Charm.STARLING_WING to CharmLook(Rim.UPGRADE, CharmTag.WORDS, "1st +100%, 2nd +50%", "Defeat the Dusk Warden · Chapter 10",
            "M3 15C6 8 13 4 21 4c-1 5-4 9-9 11.5-3 1.5-6 1.5-9-.5Z",
            "M3 15C6 8 13 4 21 4c-1 5-4 9-9 11.5-3 1.5-6 1.5-9-.5Z M7.2 14.6 10 10.4 M10.8 14 14 8.8 M14.4 12.4l3.2-5.2",
            Color(0xFF6FD3C7), null, null),
        Charm.HEARTH_RING to CharmLook(Rim.FIGHT, CharmTag.STARS, "Spend Flare for +2", "Somewhere past the Dusk Gate · Act II",
            "M12 2c1.2 2 3.2 3.2 3.2 5.6a3.2 3.2 0 0 1-6.4 0c0-1.4.8-2.2 1.4-2.8 0 1 .5 1.7 1 1.7 0-1.3-.2-2.8.8-4.5Z",
            "M12 2c1.2 2 3.2 3.2 3.2 5.6a3.2 3.2 0 0 1-6.4 0c0-1.4.8-2.2 1.4-2.8 0 1 .5 1.7 1 1.7 0-1.3-.2-2.8.8-4.5Z M12 11a5 5 0 1 0 .01 0Z M12 13.6a2.4 2.4 0 1 0 .01 0Z",
            Color(0xFFFF8A4C), "M12 11a5 5 0 1 0 .01 0Z M12 13.6a2.4 2.4 0 1 0 .01 0Z", Color(0xFFF2C14E)),
        Charm.SILVER_THIMBLE to CharmLook(Rim.UPGRADE, CharmTag.GUARD, "Hits −2", "Somewhere past the Dusk Gate · Act II",
            "M7 19v-7.5Q7 4.5 12 4.5T17 11.5V19Z",
            "M7 19v-7.5Q7 4.5 12 4.5T17 11.5V19 M5.5 19.5h13 M10 9h.01 M12 7.8h.01 M14 9h.01 M9.6 12h.01 M12 11h.01 M14.4 12h.01 M9.6 15h.01 M12 14h.01 M14.4 15h.01 M19.5 1.5v3 M18 3h3",
            Color(0xFFE8EDF7), null, null),
        Charm.FROST_PIN to CharmLook(Rim.FIGHT, CharmTag.STARS, "Spend Comet for +2", "Somewhere past the Dusk Gate · Act II",
            "M12 2.5a5.5 5.5 0 1 0 .01 0Z",
            "M12 2.5a5.5 5.5 0 1 0 .01 0Z M12 4.6v6.8 M9 6.3l6 3.4 M15 6.3l-6 3.4 M12 13.5v8",
            Color(0xFFC8EEFF), null, null),
        Charm.DEW_LOCKET to CharmLook(Rim.FIGHT, CharmTag.STARS, "Spend Nebula for +2", "Somewhere past the Dusk Gate · Act II",
            "M12 6.5c4.4 0 6 3.4 6 6.8 0 4-2.6 7.2-6 7.2s-6-3.2-6-7.2c0-3.4 1.6-6.8 6-6.8Z",
            "M12 6.5c4.4 0 6 3.4 6 6.8 0 4-2.6 7.2-6 7.2s-6-3.2-6-7.2c0-3.4 1.6-6.8 6-6.8Z M7 2.5q5 4.4 10 0 M12 10.4c1.4 2 2.2 3.2 2.2 4.2a2.2 2.2 0 0 1-4.4 0c0-1 .8-2.2 2.2-4.2Z",
            Color(0xFF8BE9A8), null, null),
        Charm.PILGRIM_QUILL to CharmLook(Rim.UPGRADE, CharmTag.WORDS, "Verbs +50%", "Somewhere past the Dusk Gate · Act II",
            "M20.5 3C14.5 3.4 10 7.4 9 13l2.4 2.4C17 14.4 21 9.4 20.5 3Z",
            "M20.5 3C14.5 3.4 10 7.4 9 13l2.4 2.4C17 14.4 21 9.4 20.5 3Z M10.2 14.2 4 20.5 M15.6 8.4l-3.4 3.4 M5 3v3.4 M3.3 4.7h3.4",
            Color(0xFFFFB27A), null, null),
        Charm.COMPASS to CharmLook(Rim.FIGHT, CharmTag.STARS, "Moon lasts 3 turns", "Somewhere past the Dusk Gate · Act II",
            "M12 5.5 14 12l-2 6.5L10 12Z",
            "M12 2.5a9.5 9.5 0 1 0 .01 0Z M12 5.5 14 12l-2 6.5L10 12Z M10 12h4 M12 3.6v1 M12 19.4v1 M3.6 12h1 M19.4 12h1",
            Color(0xFFFF6B7A), "M12 2.5a9.5 9.5 0 1 0 .01 0Z", Color(0xFFFFF4D6)),
        Charm.PIP to CharmLook(Rim.FAMILIAR, CharmTag.HELP, "Hushes the foe", "Somewhere past the Dusk Gate · Act II",
            "M6 20c-1.5-6-1-12.5 6-13 7 .5 7.5 7 6 13Z",
            "M6 20c-1.5-6-1-12.5 6-13 7 .5 7.5 7 6 13Z M7.6 8.4 6.2 4.4 10 7 M16.4 8.4l1.4-4L14 7 M9.6 9.6a1.9 1.9 0 1 0 .01 0Z M14.4 9.6a1.9 1.9 0 1 0 .01 0Z M12 13l-1 1.4h2Z M18.4 15h3.1 M21.5 13.5v3",
            Color(0xFFD08C55), null, null),
        Charm.NAMERS_LOUPE to CharmLook(Rim.UPGRADE, CharmTag.WORDS, "Nouns +6", "Somewhere past the Dusk Gate · Act II",
            "M10 3.5a6.5 6.5 0 1 0 .01 0Z",
            "M10 3.5a6.5 6.5 0 1 0 .01 0Z M14.8 14.8l5.2 5.2 M10 6.8l.9 2.3 2.3.9-2.3.9-.9 2.3-.9-2.3-2.3-.9 2.3-.9Z",
            Color(0xFFBFE6FF), null, null),
        Charm.WEDDING_BELLS to CharmLook(Rim.UPGRADE, CharmTag.WORDS, "Double letters +50%", "Somewhere past the Dusk Gate · Act II",
            "M3.5 16c0-6 2-8.5 5-8.5s5 2.5 5 8.5Z M10.5 17c0-6 2-8.5 5-8.5s5 2.5 5 8.5Z",
            "M3.5 16c0-6 2-8.5 5-8.5s5 2.5 5 8.5Z M10.5 17c0-6 2-8.5 5-8.5s5 2.5 5 8.5Z M8.5 18.2h.01 M15.5 19.2h.01 M8.5 7.5 12 4.6l3.5 3.9 M12 4.6 9.4 2.6 M12 4.6l2.6-2",
            Color(0xFFFFE08A), null, null),
        Charm.LAST_LIGHT to CharmLook(Rim.FINALE, CharmTag.GUARD, "Survive at 1 HP", "Somewhere past the Dusk Gate · Act II",
            "M12 9.6c1.2 1.6 2 2.6 2 3.6a2 2 0 0 1-4 0c0-1 .8-2 2-3.6Z",
            "M12 2l2.6 6.6 6.9.4-5.3 4.4 1.8 6.8-6-3.8-6 3.8 1.8-6.8L2.5 9l6.9-.4Z M12 9.6c1.2 1.6 2 2.6 2 3.6a2 2 0 0 1-4 0c0-1 .8-2 2-3.6Z",
            Color(0xFFFF8A4C), "M12 2l2.6 6.6 6.9.4-5.3 4.4 1.8 6.8-6-3.8-6 3.8 1.8-6.8L2.5 9l6.9-.4Z", Color(0xFFFFE3A8)),
    )

    val looks = legacyLooks + Charms.campaignGear.zip(listOf(
        Charm.THREAD, Charm.LODESTONE, Charm.PRISM, Charm.PIP, Charm.HOURGLASS, Charm.THIMBLE,
        Charm.CLASP, Charm.WICK, Charm.TELESCOPE, Charm.NAMERS_LOUPE, Charm.PEBBLE, Charm.TINDER_BOX,
        Charm.GLOVES, Charm.PIP, Charm.QUILL, Charm.DEWCUP, Charm.SKYCHART, Charm.PIP, Charm.DEW_LOCKET,
        Charm.TWIN_BELL, Charm.SILVER_THIMBLE, Charm.STARLING_WING, Charm.HEARTH_RING, Charm.WICK,
        Charm.COMPASS, Charm.LENS, Charm.PILGRIM_QUILL, Charm.PIP, Charm.WEDDING_BELLS,
        Charm.MOON_SHELL, Charm.LAST_LIGHT,
    )).associate { (charm, template) ->
        charm to legacyLooks.getValue(template).copy(
            rim = when {
                charm == Charm.TRAIL_RATION -> Rim.START
                charm.familiar -> Rim.FAMILIAR
                charm.baseLevel == 2 -> Rim.UPGRADE
                charm == Charm.BOTTLE_RACK -> Rim.FINALE
                else -> Rim.FIGHT
            },
            tag = when (Charms.baseOf(charm) ?: charm) {
                Charm.VESPER_CHIME, Charm.STEADY_BROOCH, Charm.STONE_SCRIPT, Charm.SPRING_SCROLL -> CharmTag.GUARD
                Charm.CLOUD_CAP, Charm.PRISM_CHAIN -> CharmTag.STARS
                Charm.TRAIL_RATION, Charm.BOTTLE_RACK -> CharmTag.HELP
                else -> if (charm.familiar) CharmTag.HELP else CharmTag.WORDS
            },
            short = charm.label,
            hint = charm.earnedBy,
        )
    }

    fun of(charm: Charm): CharmLook = looks.getValue(charm)
}

/**
 * A charm's medallion filling this scope: an ivory face, a rim in its source's metal (with a glow for the rare ones),
 * and its engraved icon. One not found yet is a dim outline.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMedallion(charm: Charm, owned: Boolean, ringWidth: Float = size.minDimension * 0.05f) {
    val look = CharmArt.of(charm)
    val r = size.minDimension / 2 - ringWidth
    val c = center
    if (owned) {
        drawCircle(look.rim.dark, radius = r + ringWidth, center = c + androidx.compose.ui.geometry.Offset(0f, ringWidth * 1.3f))
        if (look.rim.glows) drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(look.rim.color.copy(alpha = 0.4f), Color.Transparent), center = c, radius = r * 1.5f), radius = r * 1.5f, center = c)
        drawCircle(look.rim.color, radius = r + ringWidth, center = c)
        drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(com.starwright.game.ui.theme.Palette.IvoryLight, com.starwright.game.ui.theme.Palette.Ivory, com.starwright.game.ui.theme.Palette.IvoryDeep),
                center = c + androidx.compose.ui.geometry.Offset(-r * 0.36f, -r * 0.48f), radius = r * 1.9f,
            ), radius = r, center = c,
        )
        drawCircle(Color(0x478E7F5A), radius = r * 0.86f, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.03f))
    } else {
        drawCircle(Color(0xFF10153A), radius = r + ringWidth, center = c + androidx.compose.ui.geometry.Offset(0f, ringWidth))
        drawCircle(Color(0xFF363C6B), radius = r + ringWidth, center = c)
        drawCircle(Color(0xFF20264B), radius = r, center = c)
    }
    val side = r * 1.2f
    val ink = if (owned) Color(0xFF1A1530) else Color(0xFF565C90)
    translate(c.x - side / 2, c.y - side / 2) {
        scale(side / 24f, side / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            look.fill2?.let { drawPath(medallionPath(it), if (owned) (look.accent2 ?: Color.Transparent) else Color(0xFF3B4172)) }
            drawPath(medallionPath(look.fill), if (owned) (look.accent ?: Color.Transparent) else Color(0xFF3B4172))
            drawPath(medallionPath(look.ink), ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.7f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

private val medallionPaths = HashMap<String, androidx.compose.ui.graphics.Path>()
internal fun medallionPath(d: String) = medallionPaths.getOrPut(d) { androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toPath() }
