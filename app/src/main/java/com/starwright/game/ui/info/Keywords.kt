package com.starwright.game.ui.info

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.starwright.game.logic.Enemies
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.Levels
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Themes
import com.starwright.game.ui.theme.Palette
import com.starwright.game.ui.battle.Glyph
import com.starwright.game.ui.battle.StatusFamily
import com.starwright.game.ui.battle.StatusBadge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.em

/** Colors that say what kind of thing a highlighted term is, so a card can be read at a glance. */
object KeyColors {
    /** Core numbers: power and damage. */
    val Stat = Palette.Gold
    val Star = Color(0xFFFFD36B)
    val Halo = Color(0xFFDDE6FF)
    val Moon = Color(0xFF7FC4FF)
    val Meteor = Color(0xFFFF9A5C)
    val Flare = Color(0xFFFF7A4A)
    val Comet = Color(0xFFBDF4FF)
    val Aurora = Color(0xFFEDACFF)
    val Nebula = Color(0xFF9CF0C8)
    /** Status families (see [com.starwright.game.ui.battle.StatusFamily]): hurts over time. */
    val Hazard = Palette.Rose
    /** Holds back: takes something away (supplies, letters, a move, word power). */
    val Hold = Palette.Lilac
    /** Cold: slows or stops. */
    val Cold = Color(0xFFBDF4FF)
    /** Guard: blocks or shrinks damage. */
    val Guard = Color(0xFF7FB6FF)
    /** Power up: hits get bigger soon. */
    val Power = Palette.Ember
    /** A number you gain or deal. */
    val Gain = Palette.Gold
    /** A number you take. */
    val Take = Palette.Rose
    val Heal = Palette.Mint
    /** Free actions. */
    val Free = Palette.Teal
    /** Actions that end your turn. */
    val Cost = Color(0xFFFF9B8A)
    val WordType = Color(0xFFCDB0FF)
    /** Bonus words: the chapter's word theme. */
    val Theme = Color(0xFFFFB8D2)
    val Charm = Palette.Teal
    /** Plain body text and emphasized numbers. */
    val Body = Color(0xFFD9DCF0)
    val Emphasis = Color.White
}

/**
 * Terms that hints highlight. [definition] is the one-line glossary entry shown under a card that mentions the
 * term; null means the term is obvious from its name and only gets its color.
 */
enum class Keyword(val label: String, val color: Color, val definition: String? = null, val aliases: List<String> = emptyList()) {
    POWER("Power", KeyColors.Stat, "Each letter's strength, 1 to 5. Rarer letters have more."),
    DAMAGE("damage", KeyColors.Stat),
    CELESTIAL_TILE("Celestial tile", KeyColors.Star, "Forge length *6*+ earns one tile. Add bonuses before rounding up. Kept through {New letters}. Direct hazards miss these tiles, but nearby Shadow, Rime and Smouldering still affect them.", listOf("celestial tiles", "celestial tile")),
    STAR("Star", KeyColors.Star, StarKind.STAR.effect),
    HALO("Halo", KeyColors.Halo, StarKind.HALO.effect),
    MOON("Moon", KeyColors.Moon, StarKind.MOON.effect),
    METEOR("Meteor", KeyColors.Meteor, StarKind.METEOR.effect),
    FLARE("Flare", KeyColors.Flare, StarKind.FLARE.effect),
    COMET("Comet", KeyColors.Comet, StarKind.COMET.effect),
    NEBULA("Nebula", KeyColors.Nebula, StarKind.NEBULA.effect),
    AURORA("Aurora", KeyColors.Aurora, StarKind.AURORA.effect),
    OVERKILL(
        "Overkill", KeyColors.Stat,
        "Damage past the enemy's last HP. *8* or more excess damage forges a {celestial tile} for the next battle; more forges better ones.",
        listOf("Outshine", "Eclipse", "Starfall", "Solar Flare", "Corona", "Supernova"),
    ),
    HAZARD("Hazard", KeyColors.Hazard, "A tile spoiled by an enemy. Fades when the number on it runs out (it counts your turns), or with {Lantern Oil}.", listOf("hazards", "hazard")),
    HOLLOWED("Hollowed", KeyColors.Hold, Hazard.HOLLOWED.effect, listOf("Hollow")),
    ROOTED("Rooted", KeyColors.Hold, Hazard.ROOTED.effect, listOf("Root")),
    DRIFTING("Drifting", KeyColors.Hold, Hazard.DRIFTING.effect, listOf("Drift")),
    THORNED("Thorned", KeyColors.Hazard, Hazard.THORNED.effect, listOf("Thorn")),
    BLIGHTED("Blighted", KeyColors.Hazard, Hazard.BLIGHTED.effect, listOf("Blight")),
    SHADOWED("Shadowed", KeyColors.Hold, Hazard.SHADOWED.effect, listOf("Shadow")),
    LURING("Luring", KeyColors.Hazard, Hazard.LURING.effect, listOf("Lure")),
    RIMED("Rimed", KeyColors.Cold, Hazard.RIMED.effect, listOf("Rime")),
    SMOULDERING("Smouldering", KeyColors.Hazard, Hazard.SMOULDERING.effect, listOf("Smoulder")),
    FROZEN("Frozen", KeyColors.Cold, Hazard.FROZEN.effect, listOf("Freeze")),
    HEXED("Hexed", KeyColors.Hazard, Hazard.HEXED.effect, listOf("Hex", "hexes")),
    WILTED("Wilted", KeyColors.Hold, Hazard.WILTED.effect, listOf("Wilt", "wilts")),
    WILDFIRE("Wildfire", KeyColors.Hazard, Hazard.WILDFIRE.effect),
    WARD("Ward", KeyColors.Guard, "Blocks damage Wren would take, then fades."),
    BRACE("Brace", KeyColors.Guard, "Your next word deals less {damage}.", listOf("Braced")),
    HEAL("Heal", KeyColors.Heal, aliases = listOf("heal", "heals", "HP")),
    FREE("Free", KeyColors.Free),
    ENDS_TURN("Ends turn", KeyColors.Cost),
    CAST("Cast", KeyColors.Stat),
    SHUFFLE("Shuffle", KeyColors.Free),
    NEW_LETTERS("New letters", KeyColors.Cost, "Voluntary redraw ends your turn and forfeits mastery for this expedition. Automatic correction is safe."),
    NOUN("Noun", KeyColors.WordType, aliases = listOf("Nouns", "noun")),
    VERB("Verb", KeyColors.WordType, aliases = listOf("Verbs", "verb")),
    ADJECTIVE("Adjective", KeyColors.WordType, aliases = listOf("Adjectives", "adjective")),
    DEWDROP("Dewdrop", KeyColors.Heal, aliases = listOf("Dewdrops")),
    EMBER_VIAL("Ember Vial", KeyColors.Meteor),
    LANTERN_OIL("Lantern Oil", KeyColors.Star),
    BLANK_PAGE("Blank Page", KeyColors.Aurora),
    STARSEED("Starseed", KeyColors.Star),
    CLARITY_SALT("Clarity Salt", KeyColors.Heal),
    QUIET_BELL("Quiet Bell", KeyColors.Guard),
    SCORCHED("Scorched", KeyColors.Hazard, "Wren takes this much at the start of her turn, then it halves. It can't knock her out.", listOf("Scorch")),
    DAZED("Dazed", KeyColors.Hold, "Wren's next word deals *40%* less.", listOf("Daze")),
    MUTED("Muted", KeyColors.Hold, "Wren can't use items for a few turns. {Lantern Oil} and {Clarity Salt} still work.", listOf("Mute")),
    BARBS("Barbs", KeyColors.Hazard, "Each word Wren casts costs her some HP for a couple of turns. It can't knock her out."),
    VENOM("Venom", KeyColors.Hazard, "Damage at the start of each of Wren's turns. Another dose adds its turns to the queue, up to *${Enemies.QUEUE_CAP}*. It can't knock her out."),
    WOUND("Wound", KeyColors.Hazard, "Damage at the start of Wren's turn that grows by *${Enemies.WOUND_GROWTH}* each turn. Spend a shining celestial tile to close it. It can't knock her out."),
    REFLECT("Reflect", KeyColors.Guard, "Each word that hurts the enemy breaks one mirror pane and returns damage. The finishing word costs nothing.", listOf("Mirror")),
    STASIS("Stasis", KeyColors.Hold, "Wren's charms and companion do nothing for a few turns. {Lantern Oil}, {Clarity Salt} or a {Halo} wakes them."),
    STUNNED("Stunned", KeyColors.Hold, "Wren loses her next turn. A {Ward} that takes the whole hit prevents it.", listOf("Stun")),
    PETRIFIED("Petrified", KeyColors.Hold, "Wren loses *${Enemies.PETRIFY_TURNS}* turns and takes half damage until she wakes.", listOf("Petrify")),
    STEADY("Steady", KeyColors.Heal, "Wren can't be {Stunned} or {Petrified} for a few turns."),
    SHIFTING("Shifting weakness", KeyColors.Theme, "The words this enemy fears change as its health falls. The tab on the word bar always shows the current ones."),
    JUMBLE("Jumble", KeyColors.Hold, "Replaces random plain letters once. Celestial tiles and hazards stay intact."),
    BABBLE("Babble", KeyColors.Hold, "Plain tiles swap vowels for consonants, or the reverse when vowels are few."),
    HUSHED("Hushed", KeyColors.Hold, "The enemy skips its next move.", listOf("Hush")),
    CHILLED("Chilled", KeyColors.Cold, "The enemy's next hit deals half.", listOf("Chill")),
    DEAF("Deaf", KeyColors.Guard, "Words that are only that type (noun, verb or adjective) deal half."),
    TIDE_RHYTHM("Tide rhythm", KeyColors.Moon, "High tide: words under *6* letters deal half. Low tide: words *+25%*. It turns every turn; a {Moon} tile pulls it out."),
    WIND_UP("Wind Up", KeyColors.Power, "The enemy's next attack deals double."),
    THICK_HIDE("Thick Hide", KeyColors.Guard, "Words shorter than its number deal half.", listOf("Harden", "Hardened")),
    REGROWTH("Regrowth", KeyColors.Heal, "The enemy heals this much after each of its turns."),
    STEADFAST("Steadfast", KeyColors.Guard, "Hush halves its next hit. A Comet still freezes it."),
    ENRAGE("Enrage", KeyColors.Power, "From that turn on, its hits deal *+50%*."),
    ECHO("Echo", KeyColors.Power, "Stored damage strengthens a coming hit. Check the enemy’s intent."),
    PILFER("Pilfer", KeyColors.Hold, "Steals a supply or celestial tiles. Win to recover them."),
    SNUFF("Snuff", KeyColors.Hold, "Puts out celestial tiles: they become plain letters."),
    ESCAPE("Escape", KeyColors.Power, "The enemy flies off after a set number of turns, and the battle is lost."),
    FAMILIAR("Familiar", KeyColors.Charm, "A companion has a separate slot. Most act every four turns. Pip winds up differently each battle.", listOf("familiars")),
    CHARM("Charm", KeyColors.Charm, "Choose up to *2* in the tent. At *3* and *10* mastery diamonds, the left and right slots grant one extra level.", listOf("charms", "charm")),
    QU("Qu", KeyColors.Stat, "One tile that spells QU. Counts as *2* letters."),
    CANT_USE("Can't use", KeyColors.Hazard),
    BONUS_WORDS(
        "Bonus words", KeyColors.Theme,
        "Words in a chapter's theme deal *+${Themes.REGION_PCT}%* to its enemies. Some enemies take *+${Themes.WEAKNESS_PCT}%* from a theme of their own.",
        listOf("bonus word", "bonus words", "theme"),
    ),
    LEVEL("Level", KeyColors.Stat, "Each level gives {Vigor}, {Focus}, {Guard} or {Moonlight}, in a repeating cycle.", listOf("levels")),
    XP("XP", KeyColors.Stat, "Won in battle. First wins give full XP, replays half. Enough XP raises Wren's {Level}."),
    VIGOR("Vigor", KeyColors.Heal, "*+${Levels.VIGOR_HP}* max HP."),
    FOCUS("Focus", KeyColors.Stat, "Every word deals this much more {damage}."),
    GUARD("Guard", KeyColors.Guard, "Each enemy hit deals this much less, never below *1*."),
    MOONLIGHT("Moonlight", KeyColors.Halo, "{Ward} at the start of every battle."),
    ;

    companion object {
        private val byName: Map<String, Keyword> = buildMap {
            Keyword.entries.forEach { k -> put(k.label.lowercase(), k); k.aliases.forEach { put(it.lowercase(), k) } }
        }

        fun find(text: String): Keyword? = byName[text.trim().lowercase()]
    }
}

/** The badge a keyword wears in hints: the same icon and family colour as on the battle HUD. */
val Keyword.glyph: Pair<Glyph, StatusFamily>?
    get() = when (this) {
        Keyword.HOLLOWED -> Glyph.HOLLOW to StatusFamily.HOLD
        Keyword.ROOTED -> Glyph.ROOT to StatusFamily.HOLD
        Keyword.DRIFTING -> Glyph.DRIFT to StatusFamily.HOLD
        Keyword.SHADOWED -> Glyph.SHADOW to StatusFamily.HOLD
        Keyword.LURING -> Glyph.LURE to StatusFamily.HURT
        Keyword.RIMED -> Glyph.RIMED to StatusFamily.COLD
        Keyword.SMOULDERING -> Glyph.SMOULDER to StatusFamily.HURT
        Keyword.FROZEN -> Glyph.FROZEN to StatusFamily.COLD
        Keyword.THORNED -> Glyph.THORN to StatusFamily.HURT
        Keyword.BLIGHTED -> Glyph.BLIGHTED to StatusFamily.HURT
        Keyword.HEXED -> Glyph.HEX to StatusFamily.HURT
        Keyword.WILTED -> Glyph.WILTED to StatusFamily.HOLD
        Keyword.WILDFIRE -> Glyph.WILDFIRE to StatusFamily.HURT
        Keyword.VENOM -> Glyph.VENOM to StatusFamily.HURT
        Keyword.WOUND -> Glyph.WOUND to StatusFamily.HURT
        Keyword.REFLECT -> Glyph.MIRROR to StatusFamily.GUARD
        Keyword.STASIS -> Glyph.STASIS to StatusFamily.HOLD
        Keyword.STUNNED -> Glyph.STUNNED to StatusFamily.HOLD
        Keyword.PETRIFIED -> Glyph.PETRIFIED to StatusFamily.HOLD
        Keyword.STEADY -> Glyph.STEADFAST to StatusFamily.MEND
        Keyword.SHIFTING -> Glyph.SHIFT to StatusFamily.POWER
        Keyword.WARD -> Glyph.WARD to StatusFamily.GUARD
        Keyword.BRACE -> Glyph.BRACE to StatusFamily.GUARD
        Keyword.SCORCHED -> Glyph.SCORCHED to StatusFamily.HURT
        Keyword.DAZED -> Glyph.DAZED to StatusFamily.HOLD
        Keyword.MUTED -> Glyph.MUTED to StatusFamily.HOLD
        Keyword.BARBS -> Glyph.BARBS to StatusFamily.HURT
        Keyword.JUMBLE, Keyword.BABBLE -> Glyph.BABBLE to StatusFamily.HOLD
        Keyword.HUSHED -> Glyph.HUSHED to StatusFamily.HOLD
        Keyword.CHILLED -> Glyph.CHILLED to StatusFamily.COLD
        Keyword.DEAF -> Glyph.DEAF to StatusFamily.GUARD
        Keyword.WIND_UP -> Glyph.WIND_UP to StatusFamily.POWER
        Keyword.THICK_HIDE -> Glyph.THICK_HIDE to StatusFamily.GUARD
        Keyword.REGROWTH -> Glyph.REGROWTH to StatusFamily.MEND
        Keyword.STEADFAST -> Glyph.STEADFAST to StatusFamily.GUARD
        Keyword.ENRAGE -> Glyph.ENRAGE to StatusFamily.POWER
        Keyword.ECHO -> Glyph.ECHO to StatusFamily.POWER
        Keyword.PILFER -> Glyph.PILFER to StatusFamily.HOLD
        Keyword.SNUFF -> Glyph.SNUFF to StatusFamily.HOLD
        Keyword.ESCAPE -> Glyph.ESCAPE to StatusFamily.POWER
        Keyword.TIDE_RHYTHM -> Glyph.TIDE to StatusFamily.GUARD
        else -> null
    }

/**
 * Hint markup: `{Term}` is a [Keyword] (colored, and listed in the glossary under the card);
 * `{Term|Shown text}` shows other text in the term's color; `*text*` is an emphasized number or phrase;
 * `^text^` is a number you gain or deal (gold) and `~text~` one you take (rose). Bold is only for keywords and numbers.
 * With `icons`, a keyword with a badge shows it before its name (pass [inlineContent] to the Text).
 */
object Markup {

    fun keywords(line: String): List<Keyword> =
        Regex("\\{([^}|]+)(?:\\|[^}]*)?\\}").findAll(line).mapNotNull { Keyword.find(it.groupValues[1]) }.toList()

    fun plain(line: String): String = render(line).text

    fun render(line: String, base: Color = KeyColors.Body, icons: Boolean = false): AnnotatedString = buildAnnotatedString {
        var i = 0
        val marks = "{*^~"
        while (i < line.length) {
            val c = line[i]
            val close = when (c) { '{' -> line.indexOf('}', i); '*', '^', '~' -> line.indexOf(c, i + 1); else -> -1 }
            when {
                c == '{' && close > i -> {
                    val body = line.substring(i + 1, close)
                    val term = body.substringBefore('|')
                    val shown = if ('|' in body) body.substringAfter('|') else term
                    val keyword = Keyword.find(term)
                    val color = keyword?.color ?: KeyColors.Emphasis
                    keyword?.glyph?.takeIf { icons }?.let { (g, f) -> appendInlineContent("g:${g.name}:${f.name}", "•"); append("\u2009") }
                    withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(shown) }
                    i = close + 1
                }
                c in "*^~" && close > i -> {
                    val color = when (c) { '^' -> KeyColors.Gain; '~' -> KeyColors.Take; else -> KeyColors.Emphasis }
                    withStyle(SpanStyle(color = color, fontWeight = FontWeight.Black)) { append(line.substring(i + 1, close)) }
                    i = close + 1
                }
                else -> {
                    val next = marks.map { line.indexOf(it, i + 1) }.filter { it > i }.minOrNull() ?: line.length
                    withStyle(SpanStyle(color = base)) { append(line.substring(i, next)) }
                    i = next
                }
            }
        }
    }

    /** The badges [render] can place inline, sized to the text. */
    fun inlineContent(): Map<String, InlineTextContent> = buildMap {
        Keyword.entries.mapNotNull { it.glyph }.distinct().forEach { (g, f) ->
            put("g:${g.name}:${f.name}", InlineTextContent(Placeholder(1.15.em, 1.15.em, PlaceholderVerticalAlign.TextCenter)) {
                BoxWithConstraints { StatusBadge(g, f, null, maxWidth) }
            })
        }
    }
}
