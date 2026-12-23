package com.starwright.game.logic

enum class Speaker { NARRATOR, WREN, ENEMY, GUEST }

/** Someone who speaks away from their own fight, by the name Wren gave them. The portrait is [enemyId]'s. */
enum class Guest(val label: String, val enemyId: String) {
    DOTTIE("Dottie", "gloomwisp"),
    HUSH("Hush", "hollow"),
}

data class Line(val speaker: Speaker, val text: String, val guest: Guest? = null)

/** Everything one foe's fight says. Losing and running away share [Story]'s pools. */
data class EnemyStory(
    val intro: List<Line>,
    /** After the win. A guardian's includes the chapter close, and the Hollow's the ending. */
    val victory: List<Line>,
    /** One line for each [EnemyDef.phases], said as it begins. */
    val phases: List<Line> = emptyList(),
    /** The start of the game, before the first foe's [intro]. */
    val opening: List<Line> = emptyList(),
    /** When the foe gets away. */
    val escape: List<Line> = emptyList(),
    /** The new companion's scene, after the first win only. */
    val arrival: List<Line> = emptyList(),
)

/** How Wren's last try at this fight ended. */
enum class Retry { LOST, ESCAPED }

/** Who says what, and when. The lines shared by every foe follow docs/STORY_PLAYBACK.md. */
object Story {
    /** Marks the opening in [ExpeditionHistory.heard]. Arrivals are marked by their guardian's id. */
    const val OPENING = "opening"

    private fun w(t: String) = Line(Speaker.WREN, t)
    private fun e(t: String) = Line(Speaker.ENEMY, t)

    private val stories = StoryDusk.stories + StoryMidnight.stories + StoryDawn.stories

    val losses = listOf(
        "Ow.", "Five more minutes.", "I meant to lie down.", "Nobody saw that.",
        "The ground's quite comfy, actually.", "All right. Again.",
    ).map(::w)

    val retreats = listOf(
        "Not tonight.", "I need a sit-down.", "Stay there. I'm not finished.", "I'm too tired for this one.",
        "I'll be back when I've had a nap.", "You can have this one.",
    ).map(::w)

    fun of(enemy: EnemyDef): EnemyStory = stories.getValue(enemy.id)

    /** What replaces the entrance when Wren tries the same fight again. */
    fun retry(how: Retry): List<Line> = when (how) {
        Retry.LOST -> listOf(w("Let me have another go."))
        Retry.ESCAPED -> listOf(e("You're late."), w("Hold still this time."))
    }

    /** The opening plays once, and never for a player who has already relit the shore. */
    fun opensWith(enemy: EnemyDef, history: ExpeditionHistory): Boolean =
        of(enemy).opening.isNotEmpty() && OPENING !in history.heard && Campaign.chapter1.number !in history.progress.relit

    /** A companion's scene plays once, on the win that [earned] it. */
    fun arrivesWith(enemy: EnemyDef, history: ExpeditionHistory, earned: Set<Charm>): Boolean =
        of(enemy).arrival.isNotEmpty() && enemy.id !in history.heard && Charms.guardianReward[enemy.id] in earned
}
