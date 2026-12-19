package com.starwright.game.ui.info

import com.starwright.game.logic.signature
import com.starwright.game.logic.explain
import com.starwright.game.logic.xp
import com.starwright.game.logic.tier
import com.starwright.game.logic.Role
import com.starwright.game.logic.BattleEngine
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Charm
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Charms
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

/**
 * Hints shown when the player holds (or hovers over) something. Kept short: one idea per line, key terms
 * highlighted (see [Markup]) and explained once in the glossary under the card. Obvious controls aren't explained.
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
            if (tile.glow) add("Glow · adjacent tiles gain 1, once per tile.")
            if (tile.glowBonus > 0) add("Includes +1 from Glow.")
            if (tile.resistant) add("Sealed · Oil and Wick cannot cleanse this hazard.")
            if (!wildcard && tile.letter == Letters.QU) add("Spells *2* letters.")
            tile.star?.let { add("${key(starKeyword(it))} {celestial tile}." + if (freshlyLit) " Just forged." else "") }
            tile.shining?.let { add(it.effect) }
            if (tile.suppressed) add("Shadow drains power, attack length, forge length and celestial effects.")
            tile.hazard?.let { hz ->
                val expiry = when (hz) {
                    Hazard.LURING -> "bursts"
                    Hazard.SMOULDERING -> "scorches"
                    else -> "fades"
                }
                add(key(hazardKeyword(hz)) + ": $expiry in *${tile.hazardTurns}* turn${if (tile.hazardTurns == 1) "" else "s"}.")
                if (hz == Hazard.SMOULDERING) add("Spend this coal to stop it. Smoke marks the next letter it will burn.")
                if (hz == Hazard.SHADOWED && !tile.resistant) add("Use or cleanse it to restore nearby power, attack length, forge length and bonuses.")
                if (hz == Hazard.LURING) lurePrices.takeIf { it.isNotEmpty() }?.let { p ->
                    add("Using it costs *${p.first()}* HP now" + (if (p.size > 1) ", then " + p.drop(1).joinToString(", ") { "*$it*" } else "") + ". If it bursts: *${p.last()}*.")
                }
                if (hz == Hazard.RIMED) add("Using it replaces every neighboring tile outside the word.")
                if (hz == Hazard.FROZEN) add("Cannot be selected. Use a neighboring tile or Lantern Oil to thaw it.")
                if (hz == Hazard.BLIGHTED) add("Each surviving Blight can spread to one neighbor. Its copies keep its timer.")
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
        Item.CLARITY_SALT -> "Cures {Scorched}, {Dazed} and {Muted}. No new ailments until your next turn."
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
        title = "${item.label}  ×$count",
        lines = buildList {
            add(itemLine(item, state))
            if (state != null) {
                val temporary = state.available(item) - state.inventory[item]
                if (temporary > 0) add("*$temporary* temporary. Used first and lost when this expedition ends.")
            }
            if (state?.guardianGear != false && item in Items.potions) add("{Free}. You can use multiple potions in a turn.")
            else add("{Free}. This item has a per-turn limit.")
            if (state != null) BattleEngine.whyNot(state, item)?.let { add("{Can't use}: $it") }
            if (state == null) add("Enemies sometimes drop items. Carry up to *${item.cap}*.")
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
            if (p.halved) add("{Thick Hide}: halved.")
            if (p.muffled) add("{Deaf}: it can't hear this word, so it deals half.")
            if (preview.echoes.isNotEmpty()) add("{Meteor}: strikes again for *${preview.echoes.joinToString(" + ")}*.")
            preview.info.partsOfSpeech.takeIf { it.isNotEmpty() }?.let { types ->
                add(types.joinToString(" · ") { "{${it.replaceFirstChar(Char::uppercase)}}" })
            }
            if (preview.cost > 0) add("Costs Wren *${preview.cost}* HP. {Ward} soaks it, and it can't knock her out.")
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

    fun shuffle(): InfoCard = InfoCard("Shuffle", listOf("Shows your letters in a new order, to help you spot words. {Free}.", "It's only a preview: your tiles stay where they are, and you go back to the board before you {Cast}."), subject = Keyword.SHUFFLE)

    fun backToBoard(): InfoCard = InfoCard("Back to board", listOf("Ends the {Shuffle} preview. Your word stays selected.", "The lit squares show where its tiles really are."))

    fun newLetters(enemyName: String, state: BattleState? = null): InfoCard = InfoCard(
        "New letters",
        listOf("Clears all hazards, including roots. Keeps {Celestial tiles} and replaces all other letters.", "{Ends turn}: $enemyName acts next.",
            "Voluntary redraw forfeits mastery for the entire expedition. Shuffle and automatic correction are safe.") +
            listOfNotNull(state?.charms?.firstOrNull { it == Charm.CLOUD_CAP || it == Charm.SKY_HELM }?.let {
                if (state.isEnhanced(it)) it.upgradedEffect else it.effect
            }),
        subject = Keyword.NEW_LETTERS,
    )

    fun clear(): InfoCard = InfoCard("Clear", listOf("Puts the whole word back. {Free}."))

    /** A move in hint markup, e.g. "Deals *3–4* {damage}." */
    fun move(move: EnemyMove): String {
        fun hits(d: Int) = if (d > 0) " Deals *$d*." else ""
        return when (move) {
            is EnemyMove.Strike -> "Deals *${move.min}–${move.max}* {damage}."
            is EnemyMove.Flurry -> "Hits *${move.hits}* times for *${move.min}–${move.max}* each."
            is EnemyMove.Hollow -> "{Hollowed|Hollows} *${move.tiles}* tiles.${hits(move.damage)}"
            is EnemyMove.Root -> "{Rooted|Roots} *${move.tiles}* tiles for *${move.turns}* turns.${hits(move.damage)}"
            is EnemyMove.Drift -> "Sets *${move.tiles}* tiles {Drifting}.${hits(move.damage)}"
            is EnemyMove.Shadow -> "{Shadowed|Shadows} *${move.tiles}* tiles: These letters and their neighbors lose power, length and celestial effects.${hits(move.damage)}"
            is EnemyMove.Lure -> "Makes *1* tile {Luring}: it costs more HP each turn, then bursts.${hits(move.damage)}"
            is EnemyMove.Rime -> "{Rimed|Rimes} *${move.tiles}* tiles: using one replaces its unused neighbors.${hits(move.damage)}"
            is EnemyMove.Smoulder -> "Plants *${move.tiles}* {Smouldering} coals. Spend them before they hit bottom.${hits(move.damage)}"
            is EnemyMove.Freeze -> "{Frozen|Freezes} *${move.tiles}* tiles. Use a neighboring tile to thaw one.${hits(move.damage)}"
            is EnemyMove.Thorn -> "{Thorned|Thorns} *${move.tiles}* tiles.${hits(move.damage)}"
            is EnemyMove.Brace -> "{Brace|Braces}: your next word deals *${move.amount}* less."
            is EnemyMove.Siphon -> "Drains *${move.amount}* HP and {heals} itself."
            EnemyMove.WindUp -> "{Wind Up|Winds up}: its next attack deals *double*."
            is EnemyMove.Scorch -> "{Scorched|Scorches} Wren for *${move.amount}*, halving each turn.${hits(move.damage)}"
            is EnemyMove.Daze -> "Deals *${move.damage}* and {Dazed|dazes} Wren: her next word *−${com.starwright.game.logic.Enemies.DAZE_PCT}%*."
            is EnemyMove.Mend -> "{Heal|Heals} itself *${move.amount}*."
            is EnemyMove.Harden -> "{Thick Hide|Hardens}: words under *${com.starwright.game.logic.Enemies.HARDEN_HIDE}* letters deal half for *${move.turns}* turns."
            is EnemyMove.Pilfer -> move.explain()
            is EnemyMove.Snuff -> "{Snuff|Puts out} *${move.stars}* {celestial tiles}.${hits(move.damage)}"
            is EnemyMove.Mute -> "{Muted|Mutes} Wren: no items for *${move.turns}* turns ({Lantern Oil} still works).${hits(move.damage)}"
            is EnemyMove.Blight -> "{Blighted|Blights} *${move.tiles}* tiles: using one costs ${com.starwright.game.logic.Board.THORN_PCT}% of max HP. Each can infect one neighbor per turn.${hits(move.damage)}"
            is EnemyMove.Barbs -> "{Barbs}: for *${com.starwright.game.logic.Enemies.BARBS_TURNS}* turns, each word costs Wren *${move.amount}* HP.${hits(move.damage)}"
            is EnemyMove.Babble -> "{Babble|Babbles}: *${move.tiles}* plain tiles swap vowels and consonants.${hits(move.damage)}"
            EnemyMove.Rest -> "No attack this turn."
        }
    }

    /** A move's short name, colored when it spoils tiles or braces so upcoming threats stand out. */
    fun moveTag(move: EnemyMove): String {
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
            is EnemyMove.Babble -> Keyword.BABBLE
            EnemyMove.Rest -> null
            else -> null
        }
        return keyword?.let { "{${it.label}|${move.intent()}}" } ?: move.intent()
    }

    fun moveDetails(enemy: EnemyDef, action: EnemyMove): String = when {
        action is EnemyMove.Brace && enemy.id in setOf("spore_queen", "gilded_burrower", "debt_collector") ->
            "Base guard ${action.amount}. ${enemy.blurb}"
        else -> move(action)
    }

    fun intent(state: BattleState): InfoCard = InfoCard(
        title = "Next: " + if (state.nextMove is EnemyMove.Brace && state.signature != null)
            state.enemy.attackName(state.nextMove) else state.enemy.namedIntent(state.nextMove),
        lines = listOfNotNull(
            if (state.nextMove is EnemyMove.Brace && state.signature != null)
                "This guard depends on what remains after your turn. It reduces damage from your next word."
            else move(state.nextMove),
            if (state.enemy.role == Role.ELITE || state.enemy.boss) state.enemy.blurb else null,
            state.signature,
            state.traits.deafTo?.let { "Words tagged only as ${it.plural} deal half this turn." },
            if (state.echo > 0) "+${state.echo} damage on the ${if (state.echoDelayed) "second" else "next"} attack." else null,
            if (state.windUp) "Wind Up doubles the next attack." else null,
            if (state.enemy.id == "hollow_wren") "Your next cast sets the following response."
            else "Then: " + state.upcomingMoves(4).drop(1).joinToString(" → ") { moveTag(it) },
        ),
    )

    /** The enemy's current stage of a multi-stage fight, for the chip in the top bar. */
    fun stage(state: BattleState): InfoCard = InfoCard(
        "Stage ${state.stage + 1} of ${state.enemy.phases.size + 1}",
        buildList {
            add(state.enemy.blurb)
            state.signature?.let { add(it) }
            add("Moves: " + state.pattern.joinToString(" → ") { moveTag(it) })
            addAll(state.traits.describe())
            state.enemy.phases.getOrNull(state.stage)?.let { add("At *${it.atPct}%* health it changes again.") }
        },
    )

    fun muted(turns: Int): InfoCard =
        InfoCard("Muted  $turns", listOf("Wren can't use items for *$turns* more turn${if (turns == 1) "" else "s"}.", "{Lantern Oil} still works, and cures it."), subject = Keyword.MUTED)

    fun barbs(enemyName: String, amount: Int, turns: Int): InfoCard =
        InfoCard("Barbs  $amount", listOf("Each word you cast costs Wren *$amount* HP, for *$turns* more turn${if (turns == 1) "" else "s"}.", "{Ward} soaks it, and it can't knock her out.", "$enemyName grew them."), subject = Keyword.BARBS)

    fun hushed(enemyName: String): InfoCard =
        InfoCard("Hushed", listOf("$enemyName will let its next move pass."), subject = Keyword.HUSHED)

    fun weakened(enemyName: String): InfoCard =
        InfoCard("Next hit ½", listOf("$enemyName's next hit deals half."), subject = Keyword.CHILLED)

    fun tide(state: BattleState): InfoCard = InfoCard(
        if (state.highTide) "High tide" else "Low tide",
        listOf(
            if (state.highTide) "Words under *${com.starwright.game.logic.Enemies.HIGH_TIDE_HIDE}* letters deal half." else "Words deal *+${com.starwright.game.logic.Enemies.LOW_TIDE_PCT}%*.",
            "The tide turns after every enemy turn.",
            "A {Moon} tile in your word pulls the tide out first.",
        ),
        subject = Keyword.TIDE_RHYTHM,
    )

    fun deaf(enemyName: String, type: com.starwright.game.logic.WordType): InfoCard =
        InfoCard("Deaf to ${type.plural}", listOf("Words that are only ${type.plural} deal half to $enemyName.", "A word that's also another type gets through."), subject = Keyword.DEAF)

    fun stolenStars(enemyName: String, stars: List<StarKind>): InfoCard = InfoCard(
        "Stolen stars",
        listOf("$enemyName took: " + stars.joinToString(", ") { key(starKeyword(it)) } + ".", "Beat it and they're forged back onto your board."),
        subject = Keyword.PILFER,
    )

    fun spoils(enemy: EnemyDef, state: BattleState? = null): String {
        val expanded = state?.expandedRoute ?: (Campaign.chapterOf(enemy)?.expanded == true)
        val chance = enemy.supplyChance(expanded, state == null || state.expeditionStats != null,
            state?.tier(Charm.BOTTLE_RACK) ?: 0)
        val table = if (state?.guardianGear == false) enemy.drops else enemy.drops.guardianSupplies()
        val extra = if (state?.tier(Charm.BOTTLE_RACK) == 3) " Extra supply chance 20%." else ""
        return "Supply drop · $chance% · ${table.describe()}$extra"
    }

    fun payout(enemy: EnemyDef, state: BattleState? = null): String {
        val chapter = Campaign.chapterOf(enemy) ?: return ""
        fun amount(first: Boolean) = if (state != null && !state.expandedRoute && chapter.expanded)
            Levels.xpForWin(chapter.number, enemy.role, first) else chapter.xp(enemy, first)
        val reward = when (enemy.role) {
            Role.ELITE -> "Optional. Earn a seal on first victory, a guaranteed supply and a Halo if space permits. Required for mastery."
            Role.MID_BOSS, Role.VETERAN -> "Required fight. The expedition continues after victory."
            Role.BOSS, Role.FINALE -> Charms.guardianReward[enemy.id]?.let { "First win grants ${it.label}." }.orEmpty()
            else -> "Required fight."
        }
        return "$reward First win ${amount(true)} XP · replay ${amount(false)} XP."
    }

    fun enemy(enemy: EnemyDef, hp: Int? = null, state: BattleState? = null): InfoCard = InfoCard(
        title = "${enemy.name} · ${enemy.role.label}",
        lines = buildList {
            add("*${hp?.let { "$it / " } ?: ""}${enemy.maxHp}* HP")
            add(enemy.blurb)
            state?.signature?.let { add(it) }
            add(payout(enemy, state))
            enemy.pattern.forEach { action -> add("${action.sigil} ${moveTag(action)} · ${moveDetails(enemy, action)}") }
            addAll((state?.traits ?: enemy.traits).describe())
            enemy.phases.forEach { p ->
                add("At *${p.atPct}%* health: " + p.pattern.joinToString(" → ") { moveTag(it) } + ".")
                addAll(p.traits.describe())
            }
            enemy.weakness?.let { add("Weak to ${themeTag(it)} words: *+${Themes.WEAKNESS_PCT}%*.") }
            Campaign.chapterOf(enemy)?.theme?.takeIf { it != enemy.weakness }?.let {
                add("{Bonus words}: ${themeTag(it)}, *+${Themes.REGION_PCT}%*.")
            }
            add(spoils(enemy, state))
        },
    )

    /** A theme's name in bonus-word color. */
    private fun themeTag(theme: WordTheme) = "{Bonus words|${theme.label.lowercase()}}"

    /** A chapter's bonus words, for the map and the word bar. */
    fun theme(theme: WordTheme, pct: Int = Themes.REGION_PCT): InfoCard = InfoCard(
        title = "Bonus words: ${theme.label}",
        lines = listOf(
            "Words about ${themeTag(theme)} deal *+$pct%* {damage} here.",
            "For example: " + theme.examples.joinToString(", ") { "*$it*" } + ".",
            "A tab on the word bar lights up when a word counts.",
        ),
        subject = Keyword.BONUS_WORDS,
    )

    fun hero(hp: Int, maxHp: Int, guard: Int = 0, focusPct: Int = 0): InfoCard = InfoCard(
        "Wren",
        buildList {
            add("*$hp / $maxHp* HP.")
            if (focusPct > 0) add("{Focus} *+$focusPct%*.")
            if (guard > 0) add("{Guard} *$guard*.")
            add("Fully {heal|healed} after every win.")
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
        InfoCard("Scorched  $amount", listOf("Wren takes *$amount* at the start of her next turn, then it halves.", "{Lantern Oil} cures it."), subject = Keyword.SCORCHED)

    fun dazed(): InfoCard =
        InfoCard("Dazed", listOf("Wren's next word deals *−${com.starwright.game.logic.Enemies.DAZE_PCT}%*.", "{Lantern Oil} cures it."), subject = Keyword.DAZED)

    fun hide(state: BattleState): InfoCard = InfoCard(
        "Thick Hide  ${state.thickHide}",
        buildList {
            add("Words under *${state.thickHide}* letters deal half to ${state.enemy.name}.")
            if (state.hardened > 0 && state.enemy.traits.thickHide < state.thickHide) add("From {Thick Hide|Harden}: *${state.hardened}* turn${if (state.hardened == 1) "" else "s"} left.")
        },
        subject = Keyword.THICK_HIDE,
    )

    fun familiar(charm: Charm, state: BattleState): InfoCard {
        val charge = state.familiarCharge
        val remaining = Charms.FAMILIAR_TURNS - charge
        val effect = if (charm == Charm.TANSY) {
            "This act, Tansy grants *${Charms.tansyWard(state.enemy)}* {Ward} every four turns after the enemy acts. " +
                "She also brings a {Dewdrop} if there’s room. Full bottles never block the Ward."
        } else charmEffect(charm)
        val timing = when {
            remaining > 0 -> "Acts in *$remaining* more turn${if (remaining == 1) "" else "s"}."
            charm == Charm.TANSY -> "Ready for the start of your next turn."
            else -> "Ready. Acts at the start of your next turn when needed."
        }
        return InfoCard("${charm.label}  $charge/${Charms.FAMILIAR_TURNS}", listOf(effect, timing), subject = Keyword.FAMILIAR)
    }

    fun escape(enemyName: String, turnsLeft: Int): InfoCard = InfoCard(
        "Escapes in $turnsLeft",
        listOf("$enemyName flies off after *$turnsLeft* more of your turn${if (turnsLeft == 1) "" else "s"}.", "If it gets away, the battle is lost. Try again any time."),
        subject = Keyword.ESCAPE,
    )

    fun burning(enemyName: String, amount: Int): InfoCard =
        InfoCard("Burning  $amount", listOf("$enemyName takes *$amount* before its next move, then the burn halves.", "Burning out wins the battle."), subject = Keyword.SCORCHED)

    fun echo(state: BattleState): InfoCard = InfoCard(
        "Echo +${state.echo}",
        listOf("${state.enemy.name} adds *${state.echo}* damage to the ${if (state.echoDelayed) "second" else "next"} attack.",
            state.enemy.blurb), subject = Keyword.ECHO)

    fun stolen(enemyName: String, items: List<Item>): InfoCard = InfoCard(
        "Stolen",
        listOf("$enemyName has: " + items.joinToString(", ") { it.label } + ".", "Win to recover them."),
        subject = Keyword.PILFER,
    )

    fun ward(amount: Int): InfoCard = InfoCard("Ward  $amount", listOf("Blocks the next *$amount* damage."), subject = Keyword.WARD)

    fun ember(): InfoCard = InfoCard("Ember Vial", listOf("Your next word deals *+${Items.EMBER_BOOST_PCT}%* {damage}."), subject = Keyword.EMBER_VIAL)

    fun braced(enemyName: String, amount: Int): InfoCard =
        InfoCard("Braced", listOf("$enemyName {Brace|braced}: your next word deals *$amount* less."), subject = Keyword.BRACE)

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
        return InfoCard("${charm.label} · Lv. $level", buildList {
            add(if (up) charm.upgradedEffect else charm.effect)
            if (up) add("◆ Upgraded slot · +1 level this expedition.")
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
            "−HP means health lost. +HP means healing. {Ward} blocks damage. A number with t counts turns. Tap a status group for details.",
            "Words with an effective length of *6* or more forge a {celestial tile} on a random replacement letter. Hollowed, Smouldering and shadow-drained tiles count as zero. Drifting counts as one without bonuses. Add letter bonuses, round up and cap at 12. Hold Cast to check the total.",
            "Each chapter's {bonus words} deal more. The map shows its theme.",
            "Next shows the enemy response. Inspect it for the move order. Some foes react to your cast.",
            "{Shuffle} only previews a new order. It and items are {Free}. {New letters} {Ends turn|ends your turn}.",
            "Pick two {charms} and an optional companion at the tent. Wren starts each fight at full HP.",
            "Mid-bosses are required. Elites are optional. Two revival stars cover the whole expedition.",
            "For mastery, defeat the optional elite and clear without retries or voluntary {New letters}. Three and ten diamonds upgrade the left and right slots.",
            "Tap the word to edit it. Choose a letter to return it and all later letters. Survivors fall after a cast.",
            "Tap an enemy health bar for its story and move list. Hold anything for details.",
        ),
    )
}
