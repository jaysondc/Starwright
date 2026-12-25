package com.starwright.game.ui.info

import com.starwright.game.logic.signature
import com.starwright.game.logic.xp
import com.starwright.game.logic.tier
import com.starwright.game.logic.Role
import com.starwright.game.logic.BattleEngine
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.IncomingHits
import com.starwright.game.logic.fixedDamage
import com.starwright.game.logic.Charm
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Charms
import com.starwright.game.logic.Enemies
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.Item
import com.starwright.game.logic.Items
import com.starwright.game.logic.Letters
import com.starwright.game.logic.Levels
import com.starwright.game.logic.Stars
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Themes
import com.starwright.game.logic.Tile
import com.starwright.game.logic.WordTheme
import com.starwright.game.logic.Overkill
import com.starwright.game.logic.OverkillGrade
import com.starwright.game.logic.WordPreview
import com.starwright.game.logic.intent
import com.starwright.game.logic.sigil
import com.starwright.game.ui.battle.glyph
import com.starwright.game.ui.battle.intent
import com.starwright.game.ui.battle.numbers
import com.starwright.game.ui.battle.text

/**
 * Hints shown when the player holds (or hovers over) something. They say what is true right now: this tile's price, this
 * attack's damage, the turns left. A term's rule is explained once, by the glossary under the card or the card the term
 * opens, so lines never repeat it, and nothing that is the same in every battle gets a line of its own.
 */
object InfoText {

    fun starKeyword(kind: StarKind): Keyword = when (kind) {
        StarKind.STAR -> Keyword.STAR
        StarKind.HALO -> Keyword.HALO
        StarKind.MOON -> Keyword.MOON
        StarKind.METEOR -> Keyword.METEOR
        StarKind.FLARE -> Keyword.FLARE
        StarKind.COMET -> Keyword.COMET
        StarKind.AURORA -> Keyword.AURORA
        StarKind.NEBULA -> Keyword.NEBULA
    }

    fun hazardKeyword(hazard: Hazard): Keyword = when (hazard) {
        Hazard.HOLLOWED -> Keyword.HOLLOWED
        Hazard.ROOTED -> Keyword.ROOTED
        Hazard.DRIFTING -> Keyword.DRIFTING
        Hazard.SHADOWED -> Keyword.SHADOWED
        Hazard.LURING -> Keyword.LURING
        Hazard.RIMED -> Keyword.RIMED
        Hazard.SMOULDERING -> Keyword.SMOULDERING
        Hazard.FROZEN -> Keyword.FROZEN
        Hazard.THORNED -> Keyword.THORNED
        Hazard.BLIGHTED -> Keyword.BLIGHTED
        Hazard.HEXED -> Keyword.HEXED
        Hazard.WILTED -> Keyword.WILTED
        Hazard.WILDFIRE -> Keyword.WILDFIRE
    }

    private fun key(k: Keyword) = "{${k.label}}"

    fun result(word: com.starwright.game.logic.BestWord) = InfoCard(
        word.word, listOf("*${word.damage}* {damage}.", word.details).filter { it.isNotBlank() },
    )

    /** [lurePrices] are what a luring tile costs this turn and then on each turn it has left. */
    fun tile(tile: Tile, freshlyLit: Boolean, lurePrices: List<Int> = emptyList(), wildcard: Boolean = false): InfoCard {
        val lines = buildList {
            if (wildcard) add("*0* · Forge length uses the automatically matched letter.")
            else add("*${tile.power}* · *${Stars.formatWeight(tile.forgingWeight)}* forge length")
            if (tile.glow) add("Glow: *+1* to the tiles beside it.")
            if (tile.glowBonus > 0) add("Includes *+1* from Glow.")
            if (tile.resistant) add("Sealed: Oil and Wick can't cleanse it.")
            if (!wildcard && tile.letter == Letters.QU) add("Spells *2* letters.")
            tile.star?.let { star ->
                val name = key(starKeyword(star)) + if (freshlyLit) " (just forged)" else ""
                add(if (tile.shining != null) "$name: ${star.effect}" else name)
            }
            if (tile.suppressed) add("In a {Shadowed|shadow}: no power, length or effect.")
            tile.hazard?.let { hz ->
                val expiry = when (hz) {
                    Hazard.LURING -> "bursts"
                    Hazard.SMOULDERING, Hazard.WILDFIRE -> "scorches"
                    else -> "fades"
                }
                add(key(hazardKeyword(hz)) + " · $expiry in *${tile.hazardTurns}* turn${if (tile.hazardTurns == 1) "" else "s"}.")
                if (hz == Hazard.LURING) lurePrices.takeIf { it.isNotEmpty() }?.let { p ->
                    add("Costs ~${p.first()}~ HP now" + (if (p.size > 1) ", then " + p.drop(1).joinToString(", ") { "~$it~" } else "") + ". Bursts for ~${p.last()}~.")
                }
                if (hz == Hazard.WILTED && tile.budding) add("Won't spread this turn.")
                if (hz == Hazard.WILDFIRE && !tile.resistant) add("Oil and companions can't cleanse it.")
            }
        }
        val title = when {
            wildcard -> "Aurora"
            tile.letter == Letters.QU -> "Qu"
            else -> tile.letter.toString()
        }
        return InfoCard(title, lines, subject = if (!wildcard && tile.letter == Letters.QU) Keyword.QU else null)
    }

    private fun itemLine(item: Item, state: BattleState?): String = when (item) {
        Item.DEWDROP -> state?.let { "{Heal} *${BattleEngine.dewdropHeal(it)}* HP." }
            ?: "{Heal} *${Items.DEWDROP_HEAL}* HP."
        Item.EMBER_VIAL -> "Your next word deals *+${if (state?.guardianGear == false) Items.LEGACY_EMBER_PCT else Items.EMBER_BOOST_PCT}%* {damage}."
        Item.LANTERN_OIL -> if (state?.guardianGear == false) "Clears up to ${Items.LANTERN_TILES} unsealed {hazard} tiles you pick."
            else "Clears Wren’s ailments and every unsealed {hazard} tile."
        Item.BLANK_PAGE -> "Turns a plain tile you pick into an {Aurora} wildcard."
        Item.STARSEED -> "Turns a tile you pick into a {Star}, a {celestial tile}."
        Item.CLARITY_SALT -> "Cures every ailment, even {Venom}, a {Wound}, a {Hex} or {Stasis}. No new ones until your next turn, not even {Stunned}."
        Item.QUIET_BELL -> "{Hushed|Hushes} the enemy: it skips its next move ({Steadfast}: its next hit deals half)."
    }

    private fun itemKeyword(item: Item) = when (item) {
        Item.DEWDROP -> Keyword.DEWDROP
        Item.EMBER_VIAL -> Keyword.EMBER_VIAL
        Item.LANTERN_OIL -> Keyword.LANTERN_OIL
        Item.BLANK_PAGE -> Keyword.BLANK_PAGE
        Item.STARSEED -> Keyword.STARSEED
        Item.CLARITY_SALT -> Keyword.CLARITY_SALT
        Item.QUIET_BELL -> Keyword.QUIET_BELL
    }

    fun item(item: Item, count: Int, state: BattleState?): InfoCard = InfoCard(
        title = item.label,
        tag = "×$count",
        lines = buildList {
            add(itemLine(item, state))
            if (state != null) {
                val temporary = state.available(item) - state.inventory[item]
                if (temporary > 0) add("*$temporary* temporary. Used first and lost when this expedition ends.")
            }
            // The rule for how many can be used shows where items are packed, and in a fight only when it stops one.
            if (state != null) BattleEngine.whyNot(state, item)?.let { add("{Can't use}: $it") }
            else add((if (item in Items.potions) "{Free}. Any number a turn." else "{Free}. One special item a turn.") + " Carry up to *${item.cap}*.")
        },
        subject = itemKeyword(item),
    )

    private fun forgeDetail(preview: WordPreview): String {
        val plan = preview.forge
        val rounded = if (plan.quarters % 4 == 0) "" else " → *${plan.length}*"
        val reward = plan.rewards.joinToString(" + ") { key(starKeyword(it)) }.ifEmpty { "needs *6* for a tile" }
        return "Forge length *${plan.weightLabel}*$rounded · $reward."
    }

    fun damage(preview: WordPreview): InfoCard = InfoCard(
        title = "${preview.word}: ${preview.totalDamage} damage",
        lines = buildList {
            val p = preview.parts
            add("*${p.power}* {Power} × *${String.format(java.util.Locale.US, "%.2f", p.lengthPct / 100.0).trimEnd('0').trimEnd('.')}* for *${preview.scoringLength}* damage-counting letters.")
            p.boosts.forEach { (label, pct) -> add("$label *${if (pct > 0) "+" else ""}$pct%*.") }
            p.flats.forEach { (label, n) -> add("$label *+$n*.") }
            if (p.brace > 0) add("{Brace} *−${p.brace}*.")
            if (p.blocked) add("Its shield stops this word's direct damage.")
            if (p.halved) add("{Thick Hide}: halved.")
            if (p.muffled) add("{Deaf}: it can't hear this word, so it deals half.")
            if (preview.echoes.isNotEmpty()) add("{Meteor}: strikes again for *${preview.echoes.joinToString(" + ")}*.")
            preview.info.partsOfSpeech.takeIf { it.isNotEmpty() }?.let { types ->
                add(types.joinToString(" · ") { "{${it.replaceFirstChar(Char::uppercase)}}" })
            }
            if (preview.cost > 0) add("Costs Wren ~${preview.cost}~ HP.")
            if (preview.reflected > 0) add("{Reflect}: *${preview.reflected}* of that is the mirror's.")
            if (preview.hex > 0) add("{Hexed}: ~${preview.hex}~ more comes due in *${Enemies.HEX_DELAY}* turns.")
            if (preview.valid) add(forgeDetail(preview))
        },
    )

    fun cast(preview: WordPreview, enemyName: String, enemyHp: Int, enemyMaxHp: Int): InfoCard = InfoCard(
        title = "Cast",
        lines = buildList {
            when {
                preview.valid && preview.lethal -> add("Finishes $enemyName with *${preview.totalDamage}*.")
                preview.valid -> add("Strike $enemyName for *${preview.totalDamage}*. {Ends turn}.")
                preview.word.length >= 3 -> add("${preview.word} isn't in the word list.")
                else -> add("Spell a word of *3*+ letters. {Ends turn}.")
            }
            if (preview.valid) add(forgeDetail(preview))
            if (preview.valid && preview.lethal) {
                preview.grade?.let { g -> add("{${g.label}}: forges a {${g.star.label}} tile for the next battle.") }
                val next = OverkillGrade.entries.firstOrNull { it.ordinal > (preview.grade?.ordinal ?: -1) }
                next?.let { g ->
                    val more = Overkill.damageFor(g, enemyHp, enemyMaxHp) - preview.totalDamage
                    if (more > 0) add("*$more* more for {${g.label}}.")
                }
            }
        },
        subject = Keyword.CAST,
    )

    fun shuffle(): InfoCard = InfoCard("Shuffle", listOf("Shows your letters in a new order. The tiles themselves stay where they are."), subject = Keyword.SHUFFLE)

    fun backToBoard(): InfoCard = InfoCard("Back to board", listOf("Ends the {Shuffle} preview. Your word stays selected."))

    fun newLetters(enemyName: String, state: BattleState? = null): InfoCard = InfoCard(
        "New letters",
        listOf("Replaces every letter except {celestial tiles} and clears all hazards. {Ends turn}: $enemyName acts next.") +
            listOfNotNull(state?.charms?.firstOrNull { it == Charm.CLOUD_CAP || it == Charm.SKY_HELM }?.let {
                if (state.isEnhanced(it)) it.upgradedEffect else it.effect
            }),
        subject = Keyword.NEW_LETTERS,
    )

    /** A hazard, away from any one tile: what it does and how it ends. */
    fun hazard(hazard: Hazard): InfoCard = InfoCard(hazard.label, listOf(hazard.effect, hazard.endsWhen), subject = hazardKeyword(hazard))

    /** A celestial tile kind, away from any board: what it does and what forges it. */
    fun star(kind: StarKind): InfoCard = InfoCard(kind.label, listOf(kind.effect, "Forged by: ${kind.forgedBy.replaceFirstChar(Char::lowercase)}"), subject = starKeyword(kind))

    fun modern(word: String): InfoCard = InfoCard("Modern word", listOf("$word is from the modern word list. You can turn that list off in Settings, on the title screen."))

    fun clear(): InfoCard = InfoCard("Clear", listOf("Puts the whole word back. {Free}."))

    /**
     * A move in hint markup, e.g. "Hits for ~3–4~." Numbers Wren takes are rose. With [incoming], the damage is what would
     * land as things stand, before Ward. What a hazard or ailment does is left to its keyword.
     */
    fun move(move: EnemyMove, incoming: IncomingHits? = null): String {
        fun s(n: Int) = if (n == 1) "" else "s"
        val hits = incoming?.text() ?: when (move) {
            is EnemyMove.Strike, is EnemyMove.Flurry -> move.numbers()
            else -> move.fixedDamage.takeIf { it > 0 }?.toString()
        }
        val hit = hits?.let { "Hits for ~$it~." }
        val rest = when (move) {
            is EnemyMove.Strike, is EnemyMove.Flurry -> null
            is EnemyMove.Hollow -> "{Hollowed|Hollows} *${move.tiles}* tile${s(move.tiles)}."
            is EnemyMove.Root -> "{Rooted|Roots} *${move.tiles}* tile${s(move.tiles)} for *${turns(move.turns)}*."
            is EnemyMove.Drift -> "Sets *${move.tiles}* tile${s(move.tiles)} {Drifting}."
            is EnemyMove.Shadow -> "{Shadowed|Shadows} *${move.tiles}* tile${s(move.tiles)}."
            is EnemyMove.Lure -> "Makes *1* tile {Luring}."
            is EnemyMove.Rime -> "{Rimed|Rimes} *${move.tiles}* tile${s(move.tiles)}."
            is EnemyMove.Smoulder -> "Plants *${move.tiles}* {Smouldering} coal${s(move.tiles)}."
            is EnemyMove.Freeze -> "{Frozen|Freezes} *${move.tiles}* tile${s(move.tiles)}."
            is EnemyMove.Thorn -> "{Thorned|Thorns} *${move.tiles}* tile${s(move.tiles)}."
            is EnemyMove.Brace -> "{Brace|Braces}: your next word deals ~${move.amount}~ less."
            is EnemyMove.Siphon -> return "Drains ~$hits~ and {heals} itself."
            EnemyMove.WindUp -> "{Wind Up|Winds up}: its next attack deals ~double~."
            is EnemyMove.Scorch -> "{Scorched|Scorches} Wren for ~${move.amount}~."
            is EnemyMove.Daze -> "{Dazed|Dazes} Wren."
            is EnemyMove.Mend -> "{Heal|Heals} itself *${move.amount}*."
            is EnemyMove.Harden -> "{Thick Hide}: words under *${Enemies.HARDEN_HIDE}* letters deal half for *${turns(move.turns)}*."
            is EnemyMove.Pilfer -> if (move.stars > 0) "{Pilfer|Takes} up to *${move.stars}* {celestial tile|celestial tile${s(move.stars)}}, or a supply if there are none."
                else "{Pilfer|Steals} the supply Wren has most of."
            is EnemyMove.Snuff -> "{Snuff|Puts out} *${move.stars}* {celestial tile|celestial tile${s(move.stars)}}."
            is EnemyMove.Mute -> "{Muted|Mutes} Wren for *${turns(move.turns)}*."
            is EnemyMove.Blight -> "{Blighted|Blights} *${move.tiles}* tile${s(move.tiles)}."
            is EnemyMove.Barbs -> "{Barbs}: each word costs ~${move.amount}~ HP for *${turns(Enemies.BARBS_TURNS)}*."
            is EnemyMove.Babble -> if (move.reroll) "{Jumble|Jumbles} *${move.tiles}* letter${s(move.tiles)}." else "{Babble|Babbles} *${move.tiles}* tile${s(move.tiles)}."
            is EnemyMove.Venom -> "{Venom}: ~${move.amount}~ a turn for *${turns(move.turns)}*."
            is EnemyMove.Wound -> "{Wound}: ~${move.amount}~, then ~+${Enemies.WOUND_GROWTH}~ each turn, for *${turns(move.turns)}*."
            is EnemyMove.Hex -> "{Hexed|Hexes} *${move.tiles}* letter${s(move.tiles)}."
            is EnemyMove.Wilt -> "{Wilted|Wilts} *${move.tiles}* letter${s(move.tiles)}."
            is EnemyMove.Wildfire -> "Starts a {Wildfire}."
            is EnemyMove.Reflect -> "{Reflect|Raises} *${move.panes}* mirror panes that return ~${move.amount}~ each."
            is EnemyMove.Stasis -> "{Stasis} for *${turns(move.turns)}*."
            is EnemyMove.Stun -> "{Stunned|Stuns} Wren."
            EnemyMove.Petrify -> "{Petrified|Petrifies} Wren."
            EnemyMove.Rest -> "No attack this turn."
        }
        return listOfNotNull(rest, hit).joinToString(" ")
    }

    /** A move's short name with its damage, colored when it spoils tiles or braces so upcoming threats stand out. */
    fun moveTag(move: EnemyMove, incoming: IncomingHits? = null): String {
        val keyword = when (move) {
            is EnemyMove.Hollow -> Keyword.HOLLOWED
            is EnemyMove.Root -> Keyword.ROOTED
            is EnemyMove.Drift -> Keyword.DRIFTING
            is EnemyMove.Shadow -> Keyword.SHADOWED
            is EnemyMove.Lure -> Keyword.LURING
            is EnemyMove.Rime -> Keyword.RIMED
            is EnemyMove.Smoulder -> Keyword.SMOULDERING
            is EnemyMove.Freeze -> Keyword.FROZEN
            is EnemyMove.Thorn -> Keyword.THORNED
            is EnemyMove.Brace -> Keyword.BRACE
            EnemyMove.WindUp -> Keyword.WIND_UP
            is EnemyMove.Scorch -> Keyword.SCORCHED
            is EnemyMove.Daze -> Keyword.DAZED
            is EnemyMove.Harden -> Keyword.THICK_HIDE
            is EnemyMove.Pilfer -> Keyword.PILFER
            is EnemyMove.Snuff -> Keyword.SNUFF
            is EnemyMove.Mute -> Keyword.MUTED
            is EnemyMove.Blight -> Keyword.BLIGHTED
            is EnemyMove.Barbs -> Keyword.BARBS
            is EnemyMove.Babble -> if (move.reroll) Keyword.JUMBLE else Keyword.BABBLE
            is EnemyMove.Venom -> Keyword.VENOM
            is EnemyMove.Wound -> Keyword.WOUND
            is EnemyMove.Hex -> Keyword.HEXED
            is EnemyMove.Wilt -> Keyword.WILTED
            is EnemyMove.Wildfire -> Keyword.WILDFIRE
            is EnemyMove.Reflect -> Keyword.REFLECT
            is EnemyMove.Stasis -> Keyword.STASIS
            is EnemyMove.Stun -> Keyword.STUNNED
            EnemyMove.Petrify -> Keyword.PETRIFIED
            else -> null
        }
        val text = move.intent(incoming)
        return keyword?.let { "{${it.label}|$text}" } ?: text
    }

    /** Several moves in a row, each with the damage it would do when its turn comes. */
    private fun sequence(moves: List<EnemyMove>, hits: List<IncomingHits?>) = moves.indices.joinToString(" → ") { moveTag(moves[it], hits.getOrNull(it)) }

    fun moveDetails(enemy: EnemyDef, action: EnemyMove, incoming: IncomingHits? = null): String = when {
        action is EnemyMove.Brace && enemy.id in setOf("spore_queen", "gilded_burrower", "debt_collector") ->
            "{Brace|Braces}: *${action.amount}* or more."
        else -> move(action, incoming)
    }

    /**
     * The foe's next move with the damage it would do now, and the ones after it. The number counts everything in play but
     * Ward, so what goes into it isn't listed: each has its own badge.
     */
    fun intent(state: BattleState): InfoCard {
        val move = state.nextMove
        val guard = move is EnemyMove.Brace && state.signature != null
        val upcoming = state.upcomingMoves(4)
        val hits = BattleEngine.incoming(state, upcoming)
        val due = buildList {
            if (state.scorch > 0) add("Scorch ~${state.scorch}~")
            if (state.venomTurns > 0) add("Venom ~${state.venom}~")
            if (state.woundTurns > 0) add("Wound ~${state.wound}~")
            if (state.hexTurns == 1) add("Hex ~${state.hex}~")
        }
        return InfoCard(
            title = state.enemy.attackName(move),
            tag = "Next move",
            badge = move.glyph(),
            lines = listOfNotNull(
                when {
                    state.hushed || state.frozen -> "Move skipped."
                    guard -> "{Brace|Braces}: your next word deals less."
                    else -> move(move, hits.first())
                },
                if (due.isNotEmpty()) "Also due: ${due.joinToString(" + ")}." else null,
                state.signature,
            ),
            then = if (state.enemy.id == "hollow_wren") "Your next cast sets its answer."
                else sequence(upcoming.drop(1), hits.drop(1)),
        )
    }

    fun windUp(): InfoCard =
        InfoCard("Wind Up", listOf("Its next attack deals ~double~."), subject = Keyword.WIND_UP, tag = "1 attack")

    /** The enemy's current stage of a multi-stage fight, for the chip in the top bar. */
    fun stage(state: BattleState): InfoCard = InfoCard(
        "Stage ${state.stage + 1}",
        buildList {
            state.signature?.let { add(it) }
            add(sequence(state.pattern, BattleEngine.patternForecast(state)))
            addAll(state.traits.describe())
        },
        tag = "of ${state.enemy.phases.size + 1}",
        then = state.enemy.phases.getOrNull(state.stage)?.let { "Changes again at *${it.atPct}%* health." },
    )

    private fun turns(n: Int) = "$n turn${if (n == 1) "" else "s"}"

    fun muted(turns: Int): InfoCard =
        InfoCard("Muted", listOf("Wren can't use supplies."), subject = Keyword.MUTED, tag = turns(turns), then = "{Lantern Oil} and {Clarity Salt} still work, and cure it.")

    fun barbs(@Suppress("UNUSED_PARAMETER") enemyName: String, amount: Int, turns: Int): InfoCard =
        InfoCard("Barbs", listOf("Each word you cast costs Wren ~$amount~ HP."), subject = Keyword.BARBS, tag = turns(turns))

    fun venom(state: BattleState): InfoCard =
        InfoCard("Venom", listOf("Wren takes ~${state.venom}~ at the start of each turn."), subject = Keyword.VENOM, tag = turns(state.venomTurns), then = "{Lantern Oil}, {Clarity Salt} or a {Halo} draws it out.")

    fun wound(state: BattleState): InfoCard =
        InfoCard("Wound", listOf("Wren takes ~${state.wound}~ next turn, and ~${Enemies.WOUND_GROWTH}~ more each turn after."), subject = Keyword.WOUND, tag = turns(state.woundTurns), then = "Spell with any shining {celestial tile} to close it.")

    fun hex(state: BattleState): InfoCard =
        InfoCard("Hex", listOf("~${state.hex}~ HP comes due in *${turns(state.hexTurns)}*."), subject = Keyword.HEXED, tag = turns(state.hexTurns), then = "{Lantern Oil}, {Clarity Salt} or a {Halo} lifts it first.")

    fun stasis(turns: Int): InfoCard =
        InfoCard("Stasis", listOf("Wren's charms and companion are asleep."), subject = Keyword.STASIS, tag = turns(turns))

    fun stunned(turns: Int): InfoCard =
        InfoCard("Stunned", listOf("Wren loses her turn. The enemy moves again."), subject = Keyword.STUNNED, tag = turns(turns))

    fun petrified(turns: Int): InfoCard =
        InfoCard("Petrified", listOf("Wren is stone: she can't act, and hits deal ^half^."), subject = Keyword.PETRIFIED, tag = turns(turns))

    fun steady(turns: Int): InfoCard =
        InfoCard("Steady", listOf("Wren can't be stunned or petrified yet."), subject = Keyword.STEADY, tag = turns(turns))

    fun panes(state: BattleState): InfoCard =
        InfoCard("Mirror", listOf("Your next word that hurts it breaks a pane and returns ~${state.paneDamage}~."), subject = Keyword.REFLECT, tag = "${state.panes} left", then = "The finishing word costs nothing.")

    fun shift(state: BattleState): InfoCard = InfoCard(
        "Shifting weakness",
        listOfNotNull(
            state.weakness?.let { "Now weak to ${themeTag(it)}: ^+${Themes.WEAKNESS_PCT}%^. For example: " + it.examples.joinToString(", ") { w -> "*$w*" } + "." },
            state.enemy.phases.drop(state.stage).firstOrNull { it.weakness != null }?.let { "At *${it.atPct}%* health it changes to ${themeTag(it.weakness!!)}." },
        ),
        subject = Keyword.SHIFTING,
    )

    fun hushed(@Suppress("UNUSED_PARAMETER") enemyName: String): InfoCard =
        InfoCard("Hushed", listOf("It skips its next move."), subject = Keyword.HUSHED, tag = "1 turn")

    fun weakened(@Suppress("UNUSED_PARAMETER") enemyName: String): InfoCard =
        InfoCard("Chilled", listOf("Its next hit deals ^half^."), subject = Keyword.CHILLED, tag = "1 hit")

    fun tide(state: BattleState): InfoCard = InfoCard(
        if (state.highTide) "High tide" else "Low tide",
        listOf(
            if (state.highTide) "Words under *${com.starwright.game.logic.Enemies.HIGH_TIDE_HIDE}* letters deal ~half~." else "Words deal ^+${com.starwright.game.logic.Enemies.LOW_TIDE_PCT}%^.",
            "A {Moon} tile in your word pulls the tide out first.",
        ),
        subject = Keyword.TIDE_RHYTHM,
    )

    fun deaf(enemyName: String, type: com.starwright.game.logic.WordType): InfoCard =
        InfoCard("Deaf", listOf("Words that are only {${type.plural.replaceFirstChar { it.uppercase() }}} deal ~half~."), subject = Keyword.DEAF, tag = type.plural.replaceFirstChar { it.uppercase() },
            then = "A word that's also another type gets through.").also { enemyName.length }

    fun stolenStars(enemyName: String, stars: List<StarKind>): InfoCard = InfoCard(
        "Stolen stars",
        listOf("Has your " + stars.joinToString(", ") { key(starKeyword(it)) } + " until you win.").also { enemyName.length },
        subject = Keyword.PILFER,
    )

    fun spoils(enemy: EnemyDef, state: BattleState? = null): String {
        val expanded = state?.expandedRoute ?: (Campaign.chapterOf(enemy)?.expanded == true)
        val chance = enemy.supplyChance(expanded, state == null || state.expeditionStats != null,
            state?.tier(Charm.BOTTLE_RACK) ?: 0)
        val table = enemy.drops
        val extra = if (state?.tier(Charm.BOTTLE_RACK) == 3) " Extra supply chance 20%." else ""
        return "Supply drop · $chance% · ${table.describe()}$extra"
    }

    fun payout(enemy: EnemyDef, state: BattleState? = null): String {
        val chapter = Campaign.chapterOf(enemy) ?: return ""
        fun amount(first: Boolean) = if (state != null && !state.expandedRoute && chapter.expanded)
            Levels.xpForWin(chapter.number, enemy.role, first) else chapter.xp(enemy, first)
        val reward = when (enemy.role) {
            Role.ELITE -> "First win grants a seal, a supply and a Halo."
            Role.BOSS, Role.FINALE -> Charms.guardianReward[enemy.id]?.let { "First win grants ${it.label}." }.orEmpty()
            else -> ""
        }
        return "$reward First win ${amount(true)} XP · replay ${amount(false)} XP.".trim()
    }

    /** An enemy: what it does, its moves in order, what it's weak to, and what it pays. HP is on screen already. */
    @Suppress("UNUSED_PARAMETER")
    fun enemy(enemy: EnemyDef, hp: Int? = null, state: BattleState? = null): InfoCard = InfoCard(
        title = enemy.name,
        tag = enemy.role.label.takeIf { enemy.role != Role.REGULAR },
        lines = buildList {
            val weakness = if (state != null) state.weakness else enemy.weakness
            weakness?.let { add("${themeTag(it)} words ▲ ^+${Themes.WEAKNESS_PCT}%^") }
            enemy.phases.drop(state?.stage ?: 0).forEach { p -> p.weakness?.let { add("{Shifting weakness}: ${themeTag(it)} from *${p.atPct}%* health.") } }
            Campaign.chapterOf(enemy)?.theme?.takeIf { it != weakness }?.let { add("{Bonus words}: ${themeTag(it)} ▲ ^+${Themes.REGION_PCT}%^") }
            add(enemy.blurb)
            state?.signature?.let { add(it) }
            val pattern = state?.pattern ?: enemy.pattern
            val hits = state?.let { BattleEngine.patternForecast(it) }
            pattern.forEachIndexed { i, action -> add("*${i + 1}.* ${moveDetails(enemy, action, hits?.get(i))}") }
            addAll((state?.traits ?: enemy.traits).describe())
            // Stages already behind it are over: only what it can still change into.
            enemy.phases.withIndex().drop(state?.stage ?: 0).forEach { (i, p) ->
                val later = state?.copy(stage = i + 1, moveIndex = 0, windUp = false, weakened = false, echo = 0)
                add("At *${p.atPct}%*: " + sequence(p.pattern, later?.let { BattleEngine.patternForecast(it, p.pattern, 0) }.orEmpty()) + ".")
                addAll(p.traits.describe())
            }
        },
        then = payout(enemy, state).trim() + " " + spoils(enemy, state) + ".",
    )

    /** A theme's name in bonus-word color. */
    private fun themeTag(theme: WordTheme) = "{Bonus words|${theme.label.lowercase()}}"

    /** A chapter's bonus words, for the map and the word bar. */
    fun theme(theme: WordTheme, pct: Int = Themes.REGION_PCT): InfoCard = InfoCard(
        title = "Bonus words: ${theme.label}",
        lines = listOf(
            "Words about ${themeTag(theme)} deal *+$pct%* {damage} here.",
            "For example: " + theme.examples.joinToString(", ") { "*$it*" } + ".",
        ),
        subject = Keyword.BONUS_WORDS,
    )

    @Suppress("UNUSED_PARAMETER")
    fun hero(hp: Int, maxHp: Int, guard: Int = 0, focusPct: Int = 0): InfoCard = InfoCard(
        "Wren",
        buildList {
            if (focusPct > 0) add("{Focus} *+$focusPct%*.")
            if (guard > 0) add("{Guard} *$guard*.")
        },
    )

    /** Wren's level on the map: what it gives now and what the next level adds. */
    fun level(xp: Int): InfoCard {
        val level = Levels.levelFor(xp)
        val stats = Levels.stats(level)
        return InfoCard(
            "Level $level · ${Levels.rank(level)}",
            buildList {
                add("*${stats.maxHp}* max HP" + (if (stats.focusPct > 0) " · {Focus} *+${stats.focusPct}%*" else "") +
                    (if (stats.guard > 0) " · {Guard} *${stats.guard}*" else "") +
                    (if (stats.moonlight > 0) " · {Moonlight} *${stats.moonlight}*" else "") + ".")
                if (level < Levels.MAX) {
                    val (into, step) = Levels.progress(xp)
                    val next = Levels.reward(level + 1)
                    add("*${step - into}* {XP} to level *${level + 1}*" + (next?.let { ": {${it.label}}, ${it.describe()}." } ?: "."))
                } else add("The highest level.")
            },
            subject = Keyword.LEVEL,
        )
    }

    fun scorched(amount: Int): InfoCard =
        InfoCard("Scorched", listOf("Wren takes ~$amount~ at the start of her turn, then it halves."), subject = Keyword.SCORCHED, tag = "$amount HP", then = "{Lantern Oil} cures it.")

    fun dazed(): InfoCard =
        InfoCard("Dazed", listOf("Wren's next word deals ~−${com.starwright.game.logic.Enemies.DAZE_PCT}%~."), subject = Keyword.DAZED, tag = "1 word", then = "{Lantern Oil} cures it.")

    fun hide(state: BattleState): InfoCard = InfoCard(
        "Thick Hide",
        listOf("Words under *${state.thickHide}* letters deal ~half~."),
        subject = Keyword.THICK_HIDE,
        tag = if (state.hardened > 0 && state.enemy.traits.thickHide < state.thickHide) turns(state.hardened) else null,
    )

    fun familiar(charm: Charm, state: BattleState): InfoCard {
        val charge = state.familiarCharge
        val remaining = Charms.FAMILIAR_TURNS - charge
        val effect = if (charm == Charm.TANSY) {
            "Grants *${Charms.tansyWard(state.enemy)}* {Ward}, and a {Dewdrop} if there’s room."
        } else charmEffect(charm)
        val timing = when {
            remaining > 0 -> "Acts in *$remaining* more turn${if (remaining == 1) "" else "s"}."
            charm == Charm.TANSY -> "Ready for the start of your next turn."
            else -> "Ready. Acts at the start of your next turn when needed."
        }
        return InfoCard(charm.label, listOf(effect), subject = Keyword.FAMILIAR, tag = "$charge/${Charms.FAMILIAR_TURNS}", then = timing)
    }

    fun escape(enemyName: String, turnsLeft: Int): InfoCard = InfoCard(
        "Escape",
        listOf("$enemyName flies off after ~${turns(turnsLeft)}~ of yours."),
        subject = Keyword.ESCAPE, tag = turns(turnsLeft),
        then = "If it gets away, the battle is lost.",
    )

    fun burning(enemyName: String, amount: Int): InfoCard =
        InfoCard("Burning", listOf("Takes ^$amount^ before its next move, then the burn halves.").also { enemyName.length }, subject = Keyword.SCORCHED, tag = "$amount HP")

    fun echo(state: BattleState): InfoCard = InfoCard(
        "Echo",
        listOf("Adds ~${state.echo}~ to its ${if (state.echoDelayed) "second" else "next"} attack."), subject = Keyword.ECHO, tag = "+${state.echo}")

    fun stolen(enemyName: String, items: List<Item>): InfoCard = InfoCard(
        "Pilfered",
        listOf("Has your " + items.joinToString(", ") { it.label } + " until you win.").also { enemyName.length },
        subject = Keyword.PILFER,
    )

    fun ward(amount: Int): InfoCard = InfoCard("Ward", listOf("Blocks the next ^$amount^ damage."), subject = Keyword.WARD, tag = "$amount")

    fun ember(): InfoCard = InfoCard("Ember Vial", listOf("Your next word deals ^+${Items.EMBER_BOOST_PCT}%^."), subject = Keyword.EMBER_VIAL, tag = "1 word",
        badge = com.starwright.game.ui.battle.Glyph.CHARGED to com.starwright.game.ui.battle.StatusFamily.POWER)

    fun braced(enemyName: String, amount: Int): InfoCard =
        InfoCard("Brace", listOf("Your next word deals ~$amount~ less.").also { enemyName.length }, subject = Keyword.BRACE, tag = "1 word")

    fun charmEffect(charm: Charm): String = when (charm) {
        Charm.TRAIL_RATION, Charm.BRASS_SPURS, Charm.PAINTER_LEDGER, Charm.TANSY, Charm.VESPER_CHIME, Charm.STEADY_BROOCH, Charm.PRISM_CHAIN, Charm.MOTH_GUIDE, Charm.CLOUD_CAP, Charm.CLEAR_MIRROR, Charm.BOTTLE_RACK, Charm.BRIAR_FANG, Charm.STONE_SCRIPT, Charm.LARK_MENTOR, Charm.WAYFARER_LEDGER, Charm.SPRING_SCROLL, Charm.PRISM_STAFF, Charm.MOSS_FOX, Charm.WELL_ATLAS, Charm.TWIN_KEY, Charm.ANCHOR_SCRIPT, Charm.CLOCK_ENGINE, Charm.THORN_RELIC, Charm.LANTERN_KEEPER, Charm.SKY_HELM, Charm.LEXICON_SEAL, Charm.LEXICON_CASE, Charm.GLASS_CROW, Charm.TWIN_CROWN, Charm.SUPPLY_CASE, Charm.TRAIL_TROPHY, Charm.THREAD, Charm.CLASP, Charm.TELESCOPE, Charm.WAGER -> charm.effect
        Charm.FEATHER -> "Your first word each battle deals *+${Charms.FEATHER_PCT}%* {damage}."
        Charm.LENS -> "{Nouns} deal *+${Charms.LENS_FLAT}* {damage}."
        Charm.DEWCUP -> "{Dewdrops} {heal} *${Charms.DEWCUP_BONUS}* more."
        Charm.THIMBLE -> "Enemy hits deal *1* less (never below *1*)."
        Charm.QUILL -> "{Verbs} deal *+${Charms.QUILL_PCT}%* {damage}."
        Charm.SKYCHART -> "Spend two or more shining celestial tiles for *+2* damage."
        Charm.PRISM -> "{Adjectives} {heal} Wren *${Charms.PRISM_HEAL}* HP."
        Charm.BOOTS -> "Words of *7*+ letters deal *+${Charms.BOOTS_PCT}%* {damage}."
        Charm.LODESTONE -> "Words with a *4*- or *5*-{Power} letter deal *+${Charms.LODESTONE_FLAT}* {damage}."
        Charm.PEBBLE -> "Enemies drop an extra item *1* time in *${Charms.PEBBLE_CHANCE}*."
        Charm.TWIN_BELL -> "Words with a double letter (*LL*, *EE*) deal *+${Charms.TWIN_BELL_PCT}%* {damage}."
        Charm.GLOVES -> "{Thorned} tiles don't hurt Wren."
        Charm.MOON_SHELL -> "Start each battle with {Ward} for *${Charms.MOON_SHELL_PCT}%* of max HP."
        Charm.TINDER_BOX -> "*1* word in *${Charms.TINDER_CHANCE}* sets the enemy {Scorched|alight}: *${Charms.TINDER_PCT}%* of the word's {damage}, halving."
        Charm.HOURGLASS -> "{Hazards} last *1* turn less (never under *1*). {Luring} tiles cost half instead."
        Charm.ECHO_SHELL -> "A word starting with the last letter of your previous word deals *+${Charms.ECHO_SHELL_PCT}%* {damage}."
        Charm.GLASS_NEEDLE -> "Words of exactly *4* letters deal *+${Charms.GLASS_NEEDLE_FLAT}* {damage}."
        Charm.STARLING_WING -> "Your first word each battle *+${Charms.FEATHER_PCT}%*, your second *+${Charms.WING_SECOND_PCT}%* {damage}. Replaces the Starling Feather."
        Charm.WICK -> "{Familiar}: every *${Charms.FAMILIAR_TURNS}* of your turns, cleanses *${Charms.WICK_CLEANSE}* {hazard} tiles, {Rooted} first."
        Charm.HEARTH_RING -> "Spend a shining {Flare} for *+2* damage once per word."
        Charm.SILVER_THIMBLE -> "Enemy hits deal *${Charms.SILVER_THIMBLE_GUARD}* less (never below *1*). Replaces the Iron Thimble."
        Charm.FROST_PIN -> "Spend a shining {Comet} for *+2* damage once per word."
        Charm.DEW_LOCKET -> "Spend a shining {Nebula} for *+2* damage once per word."
        Charm.PILGRIM_QUILL -> "{Verbs} deal *+${Charms.PILGRIM_QUILL_PCT}%* {damage}. Replaces the Wayfarer's Quill."
        Charm.COMPASS -> "Moon protection lasts one extra turn. The intent shows the move after next."
        Charm.PIP -> "{Familiar}: every *${Charms.FAMILIAR_TURNS}* of your turns, {Hushed|hushes} the enemy: it skips its next move."
        Charm.NAMERS_LOUPE -> "{Nouns} deal *+${Charms.LOUPE_FLAT}* {damage}. Replaces the Namer's Lens."
        Charm.WEDDING_BELLS -> "Words with a double letter deal *+${Charms.WEDDING_BELLS_PCT}%* {damage}. Replaces the Twin Bell."
        Charm.LAST_LIGHT -> "Once per battle, a hit that would knock Wren out leaves her at *1* HP."
    }

    fun charm(charm: Charm, state: BattleState? = null): InfoCard {
        if (state == null || charm.familiar || charm !in Charms.campaignGear)
            return InfoCard(charm.label, listOf(charm.description), subject = Keyword.CHARM)
        val up = state.isEnhanced(charm)
        val level = charm.baseLevel + if (up) 1 else 0
        return InfoCard(charm.label, tag = "Lv $level", lines = buildList {
            if (state.stasis > 0) add("{Stasis}: asleep for *${turns(state.stasis)}*.")
            add(if (up) charm.upgradedEffect else charm.effect)
            if (charm == Charm.STEADY_BROOCH && up && state.broochUsed) add("First-hit protection spent.")
            if (charm == Charm.ANCHOR_SCRIPT && up && state.anchorUsed) add("Freeze protection spent.")
        }, subject = Keyword.CHARM)
    }

    fun locked(): InfoCard = InfoCard("Unknown", listOf("Win the battle before this one to reveal it."))

    fun help(): InfoCard = InfoCard(
        "How to play",
        listOf(
            "Spell a word of *3*+ letters from any tiles, then {Cast} it.",
            "Longer words and rarer letters deal more {damage}.",
            "A forge length of *6* or more earns a {celestial tile}. Hold Cast to see your word's.",
            "Each chapter's {bonus words} deal more. The map shows its theme.",
            "The enemy's next move shows above it, with the damage it would do. Moves repeat in order.",
            "{Shuffle} only previews a new order. It and items are {Free}. {New letters} {Ends turn|ends your turn}.",
            "Pick two {charms} and an optional companion at the tent. Wren starts each fight at full HP.",
            "Two revival stars cover the whole expedition. For mastery, beat the optional elite and use no retries or {New letters}.",
            "Tap a selected letter to return it and all later letters. Survivors fall after a cast.",
            "Hold anything for details.",
        ),
    )
}
