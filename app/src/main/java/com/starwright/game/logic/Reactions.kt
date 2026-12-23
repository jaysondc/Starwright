package com.starwright.game.logic

/** What sets off one of Wren's battle lines. [ReactionLines] pairs each with a foe, from the chapter scripts. */
enum class Cue {
    // The foe's own moves, once they have worked.
    STRIKE, FLURRY, HOLLOW, ROOT, DRIFT, SHADOW, LURE, RIME, SMOULDER, FREEZE, THORN, BRACE, SIPHON, SCORCH, DAZE, MEND, HARDEN,
    PILFER, SNUFF, MUTE, BLIGHT, BARBS, BABBLE, VENOM, WOUND, HEX, WILT, WILDFIRE, STASIS, REST,
    // The same, with a condition.
    HEAVY_STRIKE, SECOND_STRIKE, HOLLOW_AN_O, ROOT_AGAIN, PILFER_STAR, STRONGER_BRACE, REGROWTH, ECHO_LANDS, STUN_BLOCKED, VOLLEY_PRIMED,
    // Set off by Wren's word.
    SHORT_WORD, GUARD_RAISED, LURE_BURST, WIND_UP_BROKEN, ARMOR_HOLDS, ARMOR_PIERCED, PANE_BREAKS, ECHO_STORED, CHARGE_DRAINED,
    MUTE_ENDS, SHELL_OPENS, WORD_REPEATED,
}

/** Wren's short lines after something happens in a fight. They never stop play, and the caller limits how often she speaks. */
object Reactions {
    /** Letters in a word she's proud of. */
    const val LONG_WORD = 7
    /** The call-out tier (see [Callouts]) of a word that surprises her. */
    const val BIG_HIT_TIER = 3
    /** At or below this share of her health, healing is a relief. */
    const val LOW_HP_PCT = 30
    /** Left at or below this share by a blow, she has had a narrow escape. */
    const val NARROW_PCT = 15

    private fun BattleState.below(pct: Int) = heroHp * 100 <= heroMaxHp * pct

    /** Her line about [strike], the word that took the fight from [before] (still selected) to [after]. */
    fun toWord(before: BattleState, after: BattleState, strike: StrikeEvent): String? {
        if (strike.killed) return null
        return ReactionLines.of(before.enemy.id).firstOrNull { (cue, _) -> cue.byWord(before, after, strike) }?.second ?: when {
            before.below(LOW_HP_PCT) && strike.healed > 0 -> HEALED
            strike.word.length >= LONG_WORD -> "Wait, I can fit the whole thing?"
            strike.tier >= BIG_HIT_TIER -> "Ooh!"
            else -> null
        }
    }

    /** Her line about [event], the move that took the fight from [before] to [after]. */
    fun toMove(before: BattleState, after: BattleState, event: EnemyEvent): String? {
        if (after.isOver) return null
        return ReactionLines.of(before.enemy.id).firstOrNull { (cue, _) -> cue.byMove(before, after, event) }?.second
            ?: "I'm okay. I'm okay.".takeIf { event.damage > 0 && after.below(NARROW_PCT) }
    }

    fun toItem(before: BattleState, after: BattleState): String? = HEALED.takeIf { before.below(LOW_HP_PCT) && after.heroHp > before.heroHp }

    const val HEALED = "I needed that."

    private fun Cue.byWord(before: BattleState, after: BattleState, strike: StrikeEvent): Boolean {
        val shining = strike.letters.any { it.star != null }
        return when (this) {
            Cue.SHORT_WORD -> strike.parts.halved || strike.parts.blocked
            Cue.GUARD_RAISED -> after.brace > 0
            Cue.LURE_BURST -> BattleEngine.lureBurst(before) > 0 && after.enemyHp > before.enemyHp - strike.totalDamage
            Cue.WIND_UP_BROKEN -> before.windUp && !after.windUp
            Cue.ARMOR_HOLDS -> before.wordArmor > 0
            Cue.ARMOR_PIERCED -> before.wordArmor == 0
            Cue.PANE_BREAKS -> strike.paneBroken
            Cue.ECHO_STORED -> after.echo > 0 && shining
            Cue.CHARGE_DRAINED -> before.stormCharge > 0 && shining
            Cue.MUTE_ENDS -> before.muted > 0 && after.muted == 0
            Cue.SHELL_OPENS -> before.wordsCast == 2
            Cue.WORD_REPEATED -> strike.word in before.archive
            else -> false
        }
    }

    private fun Cue.byMove(before: BattleState, after: BattleState, event: EnemyEvent): Boolean {
        val move = event.move
        val placed = event.targets.isNotEmpty() && !event.resisted
        val hurt = event.damage > 0
        return when (this) {
            Cue.STRIKE -> move is EnemyMove.Strike && hurt
            Cue.HEAVY_STRIKE -> move is EnemyMove.Strike && before.windUp && hurt
            Cue.SECOND_STRIKE -> move is EnemyMove.Strike && before.moveIndex % before.pattern.size == 1 && hurt
            Cue.FLURRY -> move is EnemyMove.Flurry && hurt
            Cue.HOLLOW -> move is EnemyMove.Hollow && placed
            Cue.HOLLOW_AN_O -> move is EnemyMove.Hollow && placed && event.targets.any { after.board[it].letter == 'O' }
            Cue.ROOT -> move is EnemyMove.Root && placed
            Cue.ROOT_AGAIN -> move is EnemyMove.Root && placed && before.moveIndex > 0 &&
                before.pattern[(before.moveIndex - 1) % before.pattern.size] is EnemyMove.Root
            Cue.DRIFT -> move is EnemyMove.Drift && placed
            Cue.SHADOW -> move is EnemyMove.Shadow && placed
            Cue.LURE -> move is EnemyMove.Lure && placed
            Cue.RIME -> move is EnemyMove.Rime && placed
            Cue.SMOULDER -> move is EnemyMove.Smoulder && placed
            Cue.FREEZE -> move is EnemyMove.Freeze && placed
            Cue.THORN -> move is EnemyMove.Thorn && placed
            Cue.BLIGHT -> move is EnemyMove.Blight && placed
            Cue.HEX -> move is EnemyMove.Hex && placed
            Cue.WILT -> move is EnemyMove.Wilt && placed
            Cue.WILDFIRE -> move is EnemyMove.Wildfire && placed
            Cue.BABBLE -> move is EnemyMove.Babble && event.targets.isNotEmpty()
            Cue.SNUFF -> move is EnemyMove.Snuff && event.targets.isNotEmpty()
            Cue.BRACE -> move is EnemyMove.Brace && after.brace > 0
            Cue.STRONGER_BRACE -> move is EnemyMove.Brace && after.brace > move.amount
            Cue.SIPHON -> move is EnemyMove.Siphon && event.healed > 0
            Cue.MEND -> move is EnemyMove.Mend && event.healed > 0
            Cue.REGROWTH -> before.traits.regrowth > 0 && event.healed > 0
            Cue.SCORCH -> move is EnemyMove.Scorch && !event.resisted
            Cue.DAZE -> move is EnemyMove.Daze && after.dazed
            Cue.MUTE -> move is EnemyMove.Mute && after.muted > 0
            Cue.VENOM -> move is EnemyMove.Venom && after.venomTurns > 0
            Cue.WOUND -> move is EnemyMove.Wound && after.woundTurns > 0
            Cue.STASIS -> move is EnemyMove.Stasis && after.stasis > 0
            Cue.BARBS -> move is EnemyMove.Barbs
            Cue.HARDEN -> move is EnemyMove.Harden
            Cue.REST -> move is EnemyMove.Rest
            Cue.PILFER -> move is EnemyMove.Pilfer && (after.stolen.size > before.stolen.size || after.stolenStars.size > before.stolenStars.size)
            Cue.PILFER_STAR -> move is EnemyMove.Pilfer && after.stolenStars.size > before.stolenStars.size
            Cue.ECHO_LANDS -> before.echo > 0 && !before.echoDelayed && hurt
            Cue.STUN_BLOCKED -> move is EnemyMove.Stun && event.absorbed > 0 && event.damage == 0
            Cue.VOLLEY_PRIMED -> after.mirrorVolley && !before.mirrorVolley
            else -> false
        }
    }
}
