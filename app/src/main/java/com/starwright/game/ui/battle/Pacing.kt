package com.starwright.game.ui.battle

import androidx.compose.ui.graphics.Color
import com.starwright.game.logic.BattleEngine
import com.starwright.game.logic.Enemies
import com.starwright.game.logic.EnemyEvent
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.logic.StarKind
import com.starwright.game.ui.theme.Palette

/** How fast a battle reads. Every hold and gap in [Pacing] is multiplied by [factor]; animations keep their speed. */
enum class BattleSpeed(val label: String, val factor: Float) {
    RELAXED("Relaxed", 1.4f),
    STANDARD("Standard", 1f),
    BRISK("Brisk", 0.6f),
}

/** Which side of the stage a number or word shows on. */
enum class Lane { HERO, ENEMY }

/**
 * One thing to read during a turn: a number or a status word. It shows [startMs] after the move lands and holds for
 * [holdMs], long enough to read.
 */
data class Beat(
    val text: String,
    val color: Color,
    val lane: Lane,
    val startMs: Int,
    val holdMs: Int,
    val badge: Pair<Glyph, StatusFamily>? = null,
)

/**
 * A turn's events as a queue, so they're read one at a time instead of landing together:
 * 1. Announce: the enemy's move banner (icon and name) shows before anything lands.
 * 2. Hit: actual HP loss after defenses.
 * 3. Afflict: each status word in turn.
 * 4. Settle: the next intent fades in only once the queue is empty.
 * Inside a lane each beat starts [STAGGER_MS] after the one before, and holds for its read time.
 */
object Pacing {
    const val ANNOUNCE_MS = 1200
    const val STAGGER_MS = 600
    const val FADE_MS = 150

    /** How long a piece of text stays up: long enough to read, never shorter than 0.9 s. */
    fun readMs(text: String) = maxOf(900, 350 + 45 * text.length)

    fun announceMs(speed: BattleSpeed) = (ANNOUNCE_MS * speed.factor).toInt()

    /** The beats of an enemy move, timed from the moment it lands. */
    fun enemy(event: EnemyEvent, speed: BattleSpeed): List<Beat> {
        val move = event.move
        val f = speed.factor
        val hero = mutableListOf<Beat>()
        val foe = mutableListOf<Beat>()
        fun add(list: MutableList<Beat>, text: String, color: Color, badge: Pair<Glyph, StatusFamily>? = null) {
            val start = list.lastOrNull()?.let { it.startMs + (STAGGER_MS * f).toInt() } ?: 0
            list += Beat(text, color, if (list === hero) Lane.HERO else Lane.ENEMY, start, (readMs(text) * f).toInt(), badge)
        }
        // A ward absorbs hits in order. Never flash red numbers for blocked blows.
        val shield = StatusFamily.GUARD.color
        val wardBadge = Glyph.WARD to StatusFamily.GUARD
        val prevented = event.protectedDamage + event.protectedTicks
        if (prevented > 0) add(hero, "${event.protectionSource} blocked $prevented", shield, wardBadge)
        val ward = event.absorbed + event.wardOnTicks
        if (ward > 0) add(hero, "Ward blocked $ward", shield, wardBadge)
        if (event.damage > 0) {
            val label = when {
                event.moonlit && event.weakenedHit -> "Moon + weak"
                event.moonlit -> "Moon"
                event.weakenedHit -> "Weakened"
                event.hits.size > 1 -> "Flurry"
                else -> "♥"
            }
            add(hero, "$label −${event.damage}", Palette.Rose)
        }
        if (event.bloomHeal > 0) add(hero, "Pip +${event.bloomHeal}", Palette.Mint)
        status(event)?.let { (word, badge) ->
            if (self(move)) add(foe, word, badge.second.color, badge) else add(hero, word, badge.second.color, badge)
        }
        // Lost turns are said outright: the enemy is about to move again.
        if (event.stunned > 0) add(hero, if (event.stunned > 1) "${event.stunned} turns lost" else "Turn lost", StatusFamily.HOLD.color)
        if (event.scorchTaken > 0) add(hero, "Scorch −${event.scorchTaken}", Palette.Rose, Glyph.SCORCHED to StatusFamily.HURT)
        if (event.venomTaken > 0) add(hero, "Venom −${event.venomTaken}", Palette.Rose, Glyph.VENOM to StatusFamily.HURT)
        if (event.woundTaken > 0) add(hero, "Wound −${event.woundTaken}", Palette.Rose, Glyph.WOUND to StatusFamily.HURT)
        if (event.hexTaken > 0) add(hero, "Hex due −${event.hexTaken}", Palette.Rose, Glyph.HEX to StatusFamily.HURT)
        if (event.spared) add(hero, "Ailments stop at 1 HP", shield)
        if (event.fireHeld) add(hero, "Star holds the fire", StatusFamily.MEND.color, Glyph.WILDFIRE to StatusFamily.MEND)
        if (event.cleansedHazards > 0) add(hero, "Cleansed ×${event.cleansedHazards}", StatusFamily.MEND.color, Glyph.WARD to StatusFamily.MEND)
        event.companionAction?.let { add(hero, it, Palette.Mint) }
        if (event.burned > 0) add(foe, "${event.lingeringSources.joinToString(" + ")} −${event.burned}", Palette.Rose)
        if (event.retaliation > 0) add(foe, "Pip −${event.retaliation}", Palette.Rose)
        if (event.healed > 0) add(foe, "♥ +${event.healed}", Palette.Mint)
        return hero + foe
    }

    /** What Wren's own cast does to her (thorns, healing, ward), timed from its impact. */
    fun strike(event: StrikeEvent, speed: BattleSpeed): List<Beat> {
        val f = speed.factor
        val out = mutableListOf<Beat>()
        fun add(text: String, color: Color, badge: Pair<Glyph, StatusFamily>? = null, lane: Lane = Lane.HERO) {
            val start = out.lastOrNull { it.lane == lane }?.let { it.startMs + (STAGGER_MS * f).toInt() } ?: 0
            out += Beat(text, color, lane, start, (readMs(text) * f).toInt(), badge)
        }
        val source = event.costSources.joinToString(" + ").ifEmpty { "♥" }
        if (event.wardSpent > 0) add("Ward blocked ${event.wardSpent}", StatusFamily.GUARD.color)
        if (event.thornDamage > 0) add("$source −${event.thornDamage}", Palette.Rose)
        else if (event.costSources.isNotEmpty() && event.wardSpent == 0)
            add(if (event.letters.any { it.star == StarKind.HALO }) "Halo blocked $source" else "$source · 0 HP lost", StatusFamily.GUARD.color)
        if (event.healed > 0) add("♥ +${event.healed}", Palette.Mint)
        if (event.wardGained > 0) add("+${event.wardGained} ward", StatusFamily.GUARD.color, Glyph.WARD to StatusFamily.GUARD)
        if (event.woundClosed) add("Wound closed", StatusFamily.MEND.color, Glyph.WOUND to StatusFamily.MEND)
        if (event.hexed > 0) add("Hexed: ${event.hexed} due in ${Enemies.HEX_DELAY}", Palette.Rose, Glyph.HEX to StatusFamily.HURT)
        if (event.paneBroken) add("Pane broken", StatusFamily.GUARD.color, Glyph.MIRROR to StatusFamily.GUARD, Lane.ENEMY)
        event.opened?.let { add("Now weak: ${it.label}", StatusFamily.POWER.color, Glyph.SHIFT to StatusFamily.POWER, Lane.ENEMY) }
        return out
    }

    /** When the last beat has faded. */
    fun endMs(beats: List<Beat>) = beats.maxOfOrNull { it.startMs + it.holdMs + FADE_MS } ?: 0

    /** Moves that change the enemy itself, so their word shows on its side. */
    fun self(move: EnemyMove) = move is EnemyMove.Brace || move is EnemyMove.Harden || move is EnemyMove.WindUp || move is EnemyMove.Rest || move is EnemyMove.Reflect

    /** The status a move leaves, as a word with its badge, or null for a plain hit. */
    fun status(event: EnemyEvent): Pair<String, Pair<Glyph, StatusFamily>>? {
        if (event.resisted) return (if (event.move is EnemyMove.Stun || event.move == EnemyMove.Petrify) "Steady" else "Resisted") to (Glyph.WARD to StatusFamily.MEND)
        val move = event.move
        if (BattleEngine.hazardTiles(move) > 0 && event.targets.isEmpty())
            return "No eligible tiles" to (Glyph.WARD to StatusFamily.GUARD)
        return when (move) {
            is EnemyMove.Daze -> "Dazed" to (Glyph.DAZED to StatusFamily.HOLD)
            is EnemyMove.Scorch -> "Scorched" to (Glyph.SCORCHED to StatusFamily.HURT)
            is EnemyMove.Mute -> "Muted" to (Glyph.MUTED to StatusFamily.HOLD)
            is EnemyMove.Barbs -> "Barbs" to (Glyph.BARBS to StatusFamily.HURT)
            is EnemyMove.Brace -> "Braced" to (Glyph.BRACE to StatusFamily.GUARD)
            is EnemyMove.Harden -> "Thick Hide" to (Glyph.THICK_HIDE to StatusFamily.GUARD)
            EnemyMove.WindUp -> "Wind Up ×2" to (Glyph.WIND_UP to StatusFamily.POWER)
            EnemyMove.Rest -> if (event.frozen) "Frozen" to (Glyph.FROZEN to StatusFamily.COLD) else "Hushed" to (Glyph.HUSHED to StatusFamily.HOLD)
            is EnemyMove.Venom -> "Envenomed" to (Glyph.VENOM to StatusFamily.HURT)
            is EnemyMove.Wound -> "Wounded" to (Glyph.WOUND to StatusFamily.HURT)
            is EnemyMove.Stasis -> "Charms asleep" to (Glyph.STASIS to StatusFamily.HOLD)
            is EnemyMove.Reflect -> "Mirror ×${move.panes}" to (Glyph.MIRROR to StatusFamily.GUARD)
            is EnemyMove.Stun -> "Stunned" to (Glyph.STUNNED to StatusFamily.HOLD)
            EnemyMove.Petrify -> "Petrified" to (Glyph.PETRIFIED to StatusFamily.HOLD)
            is EnemyMove.Pilfer -> "Pilfered" to (Glyph.PILFER to StatusFamily.HOLD)
            else -> if (event.targets.isEmpty()) null else {
                val (glyph, family) = move.glyph()
                val kind = when (move) {
                    is EnemyMove.Hollow -> "Hollowed"
                    is EnemyMove.Root -> "Rooted"
                    is EnemyMove.Drift -> "Drifting"
                    is EnemyMove.Shadow -> "Shadowed"
                    is EnemyMove.Lure -> "Luring"
                    is EnemyMove.Rime -> "Rimed"
                    is EnemyMove.Smoulder -> "Smouldering"
                    is EnemyMove.Freeze -> "Frozen"
                    is EnemyMove.Thorn -> "Thorned"
                    is EnemyMove.Blight -> "Blighted"
                    is EnemyMove.Babble -> if (move.reroll) "Jumble" else "Babble"
                    is EnemyMove.Snuff -> "Snuffed"
                    is EnemyMove.Hex -> "Hexed"
                    is EnemyMove.Wilt -> "Wilted"
                    is EnemyMove.Wildfire -> "Wildfire"
                    else -> "Spoiled"
                }
                "$kind ×${event.targets.size}" to (glyph to family)
            }
        }
    }
}
