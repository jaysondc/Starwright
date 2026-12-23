package com.starwright.game.ui.battle

import com.starwright.game.logic.EnemyDef

/** Where a boss breaks the shared intro. */
enum class IntroTwist {
    NONE,
    /** He rocks back a wave, then remembers himself. */
    WAVES_BACK,
    /** No drama: he crosses the frame too fast for the camera. */
    STREAK,
    /** The gate fills the frame, with Wren a dot at the bottom. */
    TOWERING,
    /** Every face stares back at her. */
    STARES_BACK,
    /** No shake and no speed lines. */
    SILENT,
    /** One slam for each rook, and the last is Pip. */
    PARLIAMENT,
    /** The slam comes in, she raises a finger to her lips, and it finishes in silence. */
    HUSHED,
    /** Straight from the eyes to the name to the fight. */
    NO_JOKE,
    /** The name slams in blank. */
    NAMELESS,
    /** Nothing but black, the name and a tired voice. */
    DARK,
}

/** Something in Wren's panel besides her. */
enum class PanelExtra { NONE, MUD, REFLECTION, APPLE }

/** A pair of eyes on a boss's drawing (SVG units): the middle, and how many units to show across the screen. */
data class Eyes(val x: Float, val y: Float, val across: Float = 95f)

/**
 * One boss's intro. [clip] is Wren's drawing (a clip of her rig), or null when she has no panel. [color] tints the
 * panel behind the boss.
 */
data class BossIntro(val eyes: Eyes, val clip: String?, val color: Long, val twist: IntroTwist = IntroTwist.NONE, val extra: PanelExtra = PanelExtra.NONE) {
    val fullMs: Int get() = when (twist) { IntroTwist.NO_JOKE -> 2200; IntroTwist.STREAK, IntroTwist.DARK -> 2600; else -> BossIntros.FULL_MS }
}

object BossIntros {
    const val FULL_MS = 3000
    /** Once a boss has been met, its intro is only this long. */
    const val SHORT_MS = 1000
    /** The panels snap away over the last of it. */
    const val OUT_MS = 400

    // When each part of the full version starts.
    const val WHOLE_AT = 800
    const val NAME_AT = 950
    const val WREN_AT = 1800

    private val table = mapOf(
        "lampless_king" to BossIntro(Eyes(90f, 60f), "wave", 0xFF3A2F66, IntroTwist.WAVES_BACK),
        "marsh_mother" to BossIntro(Eyes(93f, 57f), "wave", 0xFF1F5A45, extra = PanelExtra.MUD),
        "candlemonger" to BossIntro(Eyes(88f, 62f), "squint", 0xFF7A2638),
        "millstone_giant" to BossIntro(Eyes(92f, 44f, 75f), "counting", 0xFF6B5A33),
        "cinder_matriarch" to BossIntro(Eyes(35f, 63f), "wave", 0xFF8A3416),
        "barrowwight" to BossIntro(Eyes(94f, 57f), "yawn", 0xFF3F5A78),
        "wick" to BossIntro(Eyes(96f, 75f), null, 0xFF6B4668, IntroTwist.STREAK),
        "moonhorn" to BossIntro(Eyes(98f, 82f), "oneEye", 0xFF33357A),
        "gorge_choir" to BossIntro(Eyes(97f, 44f, 85f), "squint", 0xFF4A4F63, IntroTwist.STARES_BACK),
        "dusk_warden" to BossIntro(Eyes(87f, 61f), null, 0xFF46337A, IntroTwist.TOWERING),
        "antlered_hush" to BossIntro(Eyes(44f, 38f), "yawn", 0xFF333A5C, IntroTwist.SILENT),
        "mycelial_crown" to BossIntro(Eyes(86f, 53f), "squintDown", 0xFF4B2F73),
        "rime_widow" to BossIntro(Eyes(73f, 111f, 80f), "oneEye", 0xFF2F5878),
        "bell_below" to BossIntro(Eyes(97f, 87f), "counting", 0xFF1F5A5C),
        "briar_duke" to BossIntro(Eyes(94f, 58f), "squint", 0xFF6B2438),
        "moth_abbess" to BossIntro(Eyes(87f, 61f), "wave", 0xFF56407F),
        "rook_parliament" to BossIntro(Eyes(80f, 73f), "squint", 0xFF5C2733, IntroTwist.PARLIAMENT),
        "foreman_of_rust" to BossIntro(Eyes(99f, 53f), "yawn", 0xFF7A4322),
        "starless_lake" to BossIntro(Eyes(98f, 61f), "squint", 0xFF1D3370, extra = PanelExtra.REFLECTION),
        "night_mother" to BossIntro(Eyes(100f, 54f), "oneEye", 0xFF35296B, IntroTwist.HUSHED),
        "thunderhead" to BossIntro(Eyes(102f, 79f, 115f), "counting", 0xFF4A5A92),
        "astronomer_engine" to BossIntro(Eyes(92f, 44f, 80f), "squint", 0xFF2A4385),
        "ash_orchardist" to BossIntro(Eyes(98f, 115f, 80f), "biscuitAway", 0xFF7A3A1A, extra = PanelExtra.APPLE),
        "comet_hound_alpha" to BossIntro(Eyes(43f, 70f), "biscuit", 0xFF2C6A92),
        "falling_star" to BossIntro(Eyes(102f, 92f, 85f), null, 0xFF8A6414, IntroTwist.NO_JOKE),
        "road_warden" to BossIntro(Eyes(87f, 63f), "counting", 0xFF5C4626),
        "hollow_wren" to BossIntro(Eyes(100f, 58f), "asleep", 0xFF3B2A78),
        "unwritten" to BossIntro(Eyes(100f, 88f, 115f), "oneEye", 0xFF5B4A8A, IntroTwist.NAMELESS),
        "star-eater" to BossIntro(Eyes(32f, 63f), "biscuitClose", 0xFF3A2466),
        "hollow" to BossIntro(Eyes(100f, 42f), null, 0xFF000000, IntroTwist.DARK),
    )

    /** The five rooks, in the order they slam in: the clerks, then the judge, then the gavel (Pip). */
    val rooks = listOf(Eyes(-3f, 88f, 40f), Eyes(166f, 77f, 45f), Eyes(203f, 92f, 40f), Eyes(80f, 73f), Eyes(197f, 112f, 45f))

    fun of(enemy: EnemyDef): BossIntro? = table[enemy.id]

    /** Marks a boss as met among the scenes remembered in a save. */
    fun metKey(enemyId: String) = "met:$enemyId"

    fun lengthMs(enemy: EnemyDef, short: Boolean): Int? = of(enemy)?.let { if (short) SHORT_MS else it.fullMs }
}
