package com.starwright.game.logic

import kotlin.random.Random

enum class Phase { PLAYER_TURN, ENEMY_TURN, VICTORY, DEFEAT }

enum class HitKind { DAMAGE, HEAL, WARD }

/** A number that pops over a combatant. [id] changes every time so the UI can animate each one. */
data class Hit(val id: Long, val amount: Int, val kind: HitKind)

data class BestWord(val word: String, val damage: Int, val details: String = "", val faces: List<Tile> = emptyList())

/** The word being spelled, whether it counts, and how its damage adds up. */
data class WordPreview(
    val word: String,
    val valid: Boolean,
    val damage: Int,
    val parts: DamageParts = DamageParts(0, 100),
    val info: WordInfo = WordInfo(false),
    /** Extra hits from meteor tiles in the word. */
    val echoes: List<Int> = emptyList(),
    /** Celestial tiles this word would forge. */
    val forge: ForgePlan = ForgePlan(0, emptyList()),
    /** The word would finish the enemy. */
    val lethal: Boolean = false,
    /** The overkill grade the finishing word would reach, if any. */
    val grade: OverkillGrade? = null,
    /** The bonus-word theme the word hits, if any. */
    val theme: WordTheme? = null,
    /** HP the word costs Wren before her ward: thorns, barbs and luring tiles. */
    val cost: Int = 0,
    /** A Moon tile in the word pulls a tide-rhythm enemy's tide out before the word lands. */
    val ebb: Boolean = false,
    /** Its call-out tier (see [Callouts]). */
    val tier: Int = 0,
    val freezes: Boolean = false,
    val scoringLength: Int = word.length,
) {
    val forges get() = forge.rewards
    val totalDamage: Int get() = damage + echoes.sum()
}

/** One letter of a cast word, as the attack animation needs it. */
data class StrikeLetter(val face: String, val letter: Char, val power: Int, val star: StarKind?, val tileId: Long)

/** Everything that happened when a word was cast, for animations, stats and achievements. */
data class StrikeEvent(
    val id: Long,
    val word: String,
    val letters: List<StrikeLetter>,
    val damage: Int,
    val echoes: List<Int>,
    val parts: DamageParts,
    val info: WordInfo,
    val wardGained: Int,
    val healed: Int,
    val thornDamage: Int,
    val forged: List<StarKind>,
    val killed: Boolean,
    val overkill: Int,
    /** The overkill grade, when the finishing word went far enough past the enemy's last HP. */
    val grade: OverkillGrade? = null,
    /** The bonus-word theme the word hit, if any. */
    val theme: WordTheme? = null,
    /** The word pushed the enemy into a later stage (a finale's second phase, the next rook). */
    val phaseShift: Boolean = false,
    /** Its call-out tier (see [Callouts]). */
    val tier: Int = 0,
) {
    val totalDamage: Int get() = damage + echoes.sum()
}

/** What the enemy just did, for animations. */
data class EnemyEvent(
    val id: Long,
    val move: EnemyMove,
    /** Damage per hit after charms, before the ward. */
    val hits: List<Int>,
    val damage: Int,
    val absorbed: Int,
    val targets: List<Int>,
    val healed: Int,
    val scorchTaken: Int = 0,
    val burned: Int = 0,
    val resisted: Boolean = false,
    val frozen: Boolean = false,
    val protectedDamage: Int = 0,
    val cleansedHazards: Int = 0,
)

data class BattleState(
    val enemy: EnemyDef,
    val enemyHp: Int,
    val heroHp: Int,
    val heroMaxHp: Int,
    val inventory: Inventory,
    val board: Board,
    val charms: List<Charm> = emptyList(),
    val selection: List<Int> = emptyList(),
    val auroraLetters: Map<Int, Char> = emptyMap(),
    val moveIndex: Int = 0,
    /** Set by debug tools: the enemy's next move, used once. */
    val forcedMove: EnemyMove? = null,
    val brace: Int = 0,
    val emberReady: Boolean = false,
    /** Damage Wren can absorb (from halo tiles). */
    val ward: Int = 0,
    val phase: Phase = Phase.PLAYER_TURN,
    val turn: Int = 1,
    val message: String = "",
    val enemyHit: Hit? = null,
    val heroHit: Hit? = null,
    val plainStreak: Int = 0,
    val wordsCast: Int = 0,
    val bestWord: BestWord? = null,
    val runnersUp: List<BestWord> = emptyList(),
    val drops: List<Item> = emptyList(),
    val freshlyLit: Set<Long> = emptySet(),
    val damageTaken: Int = 0,
    val usedNewLetters: Boolean = false,
    val lastStrike: StrikeEvent? = null,
    val lastEnemy: EnemyEvent? = null,
    /** Debug: Wren takes no damage. */
    val invincible: Boolean = false,
    /** Fair-dice history for drops and the Lucky Pebble; saved between battles. */
    val luck: Luck = Luck(),
    val eventCounter: Long = 0,
    /** How the battle was finished, for the result card: the overkill grade of the last word. */
    val finish: OverkillGrade? = null,
    /** An item was used this turn; only one per turn. */
    val itemUsed: Boolean = false,
    /** Items used this battle, so a lost battle can give them back. */
    val spent: List<Item> = emptyList(),
    /** From Wren's level: taken off every enemy hit (never below 1). */
    val guard: Int = 0,
    /** From Wren's level: extra word damage, in percent. */
    val focusPct: Int = 0,
    /** Wren is Scorched: she takes this much at the start of her turn, then it halves. */
    val scorch: Int = 0,
    /** Wren's next word deals 40% less. */
    val dazed: Boolean = false,
    /** Clarity Salt was used this turn: the enemy can't give Wren ailments until her next turn. */
    val salted: Boolean = false,
    /** The enemy wound up: its next attack deals double. */
    val windUp: Boolean = false,
    /** Wren's turns of Thick Hide 5 the enemy has left from Harden. */
    val hardened: Int = 0,
    /** Added to the enemy's next attack (Echo). */
    val echo: Int = 0,
    val echoDelayed: Boolean = false,
    val antlerInterrupted: Boolean = false,
    /** The enemy's next hit deals half (it shrugged off a skip). */
    val weakened: Boolean = false,
    /** Items the enemy took; Wren gets them back when the battle ends. */
    val stolen: List<Item> = emptyList(),
    /** The enemy is burning (Tinder Box): it takes this much before its next move, then it halves. */
    val enemyScorch: Int = 0,
    val celestialBurn: Int = 0,
    val celestialBurnTurns: Int = 0,
    val bleedTurns: Int = 0,
    val bleedPower: Int = 0,
    val ledgerReady: Boolean = false,
    val mentorReady: Boolean = false,
    val foxForm: FoxForm? = null,
    val guardianGear: Boolean = false,
    val starPoisonTurns: Int = 0,
    val moonTurns: Int = 0,
    val frozen: Boolean = false,
    val haloProtection: Boolean = false,
    /** Turns charged toward the familiar's next action (it acts at [Charms.FAMILIAR_TURNS]). */
    val familiarCharge: Int = 0,
    /** The battle was lost because the enemy escaped (it has an escape timer). */
    val escaped: Boolean = false,
    /** How many of the enemy's later stages it has passed into (0 = its first; see [EnemyDef.phases]). */
    val stage: Int = 0,
    /** The last word Wren cast (for the Echo Shell). */
    val lastWord: String = "",
    val archive: List<String> = emptyList(),
    val stormCharge: Int = 0,
    val mirrorVolley: Boolean = false,
    /** Wren can't use items (except Clarity Salt) for this many more of her turns. */
    val muted: Int = 0,
    /** For [barbTurns] more of Wren's turns, every word she casts costs her this much. */
    val barbs: Int = 0,
    val barbTurns: Int = 0,
    /** The enemy skips its next move (Quiet Bell, Pip). */
    val hushed: Boolean = false,
    /** A tide-rhythm enemy is at high tide (Thick Hide) rather than low tide (exposed). */
    val highTide: Boolean = false,
    /** Last Light has already saved Wren this battle. */
    val lastLightUsed: Boolean = false,
    /** Celestial tiles the enemy took; they're forged back onto the board when it's beaten. */
    val stolenStars: List<StarKind> = emptyList(),
    val belt: List<Item> = Item.entries,
    val enhancedCharmSlots: Int = 0,
    val companion: Charm? = null,
    val temporaryDewdrop: Boolean = false,
    val bonusDewdrops: Int = 0,
    val bonusEmber: Boolean = false,
    val expandedRoute: Boolean = false,
    val broochUsed: Boolean = false,
    val anchorUsed: Boolean = false,
    val longestCast: WordRecord? = null,
    /** Only expedition battles track lifetime strikes here. Legacy screens have their own stats path. */
    val expeditionStats: Stats? = null,
    val damageBonusFifths: Int = 0,
    val lowestBeforeHeal: Int = heroMaxHp,
) {
    fun available(item: Item): Int = when {
        item !in belt -> 0
        item == Item.DEWDROP -> inventory[item] + bonusDewdrops + if (temporaryDewdrop) 1 else 0
        item == Item.EMBER_VIAL && bonusEmber -> inventory[item] + 1
        else -> inventory[item]
    }

    fun isEnhanced(charm: Charm): Boolean =
        !charm.familiar && charms.indexOf(charm) in 0 until enhancedCharmSlots

    /** The stage the enemy is in, if it has passed into one. */
    val currentPhase: EnemyPhase? get() = if (stage > 0) enemy.phases.getOrNull(stage - 1) else null
    val stage2: Boolean get() = stage > 0

    /** The enemy's rules and moves right now: its current stage's. */
    val traits: Traits get() = when {
        enemy.id == "pale_cantor" -> enemy.traits.copy(deafTo = when (moveIndex % 4) {
            0 -> WordType.NOUN
            2 -> WordType.VERB
            else -> null
        })
        else -> currentPhase?.traits ?: enemy.traits
    }
    val pattern: List<EnemyMove> get() = if (enemy.id == "hollow_wren" && mirrorVolley) listOf(EnemyMove.Flurry(3, 10, 13))
        else currentPhase?.pattern ?: enemy.pattern

    /** Legacy battles still store a familiar in the charm list. */
    val familiar: Charm? get() = companion ?: charms.firstOrNull { it.familiar }

    /** How many more of Wren's turns before an escaping enemy flies off, or null if it never does. */
    val turnsToEscape: Int? get() = traits.escapeTurn.takeIf { it > 0 }?.let { (it - turn + 1).coerceAtLeast(0) }

    /** Words shorter than this deal half (the enemy's own hide, 5 while hardened, 6 at high tide). */
    val thickHide: Int get() = maxOf(baseHide, if (traits.tideRhythm && highTide) Enemies.HIGH_TIDE_HIDE else 0)
    /** Thick Hide without the tide. */
    val baseHide: Int get() = maxOf(traits.thickHide, if (hardened > 0) Enemies.HARDEN_HIDE else 0)
    val lowTide: Boolean get() = traits.tideRhythm && !highTide
    val enraged: Boolean get() = traits.enrageTurn in 1..turn
    val hasAilments: Boolean get() = scorch > 0 || dazed || muted > 0
    val nextMove: EnemyMove get() = if (frozen || hushed) EnemyMove.Rest else forcedMove ?: pattern[moveIndex % pattern.size]
    fun upcomingMoves(count: Int): List<EnemyMove> {
        val fromPattern = List(count) { pattern[(moveIndex + it) % pattern.size] }
        val upcoming = if (forcedMove != null) (listOf(forcedMove) + fromPattern).take(count) else fromPattern
        return if (frozen || hushed) (listOf(EnemyMove.Rest) + upcoming.drop(1)).take(count) else upcoming
    }
    fun displayTile(position: Int): Tile {
        val tile = board[position]
        if (position !in selection || tile.shining != StarKind.AURORA) return tile
        return tile.copy(letter = auroraLetters[position] ?: '?')
    }

    val word: String get() = selectedTiles.joinToString("") { Letters.spelling(it.letter) }
    val selectedTiles: List<Tile> get() = selection.map(::displayTile)
    val isOver: Boolean get() = phase == Phase.VICTORY || phase == Phase.DEFEAT
    val heroVitality: Float get() = heroHp / heroMaxHp.toFloat()
    val poisonDamage: Int get() = Stars.poisonDamage(enemy.maxHp)
    val enemyVitality: Float get() = enemyHp / enemy.maxHp.toFloat()
}

/** The battle rules. Every function is pure: it takes a state and returns the next one. */
object BattleEngine {

    const val HERO_MAX_HP = Levels.BASE_HP

    /** Accepts any board; the game passes a word-list check instead (see [WordList.isPlayable]). */
    val ANY_BOARD: (Board) -> Boolean = { true }

    /**
     * Starts a battle. Wren always begins at full health (a won battle fully heals her), with her level's
     * max HP, Focus, Guard and Moonlight ward from [hero].
     * [carriedBoard] is the board from the previous battle: its letters and celestial tiles carry over,
     * and any hazards end with the battle that caused them. A board that fails [playable] has its plain tiles redrawn.
     * The battle is played on a [shape] board; a carried board of the other shape brings only its celestial tiles.
     */
    fun start(
        enemy: EnemyDef,
        random: Random,
        inventory: Inventory = Inventory.STARTING,
        carriedBoard: Board? = null,
        charms: List<Charm> = emptyList(),
        hero: HeroStats = HeroStats.BASE,
        luck: Luck = Luck(),
        playable: (Board) -> Boolean = ANY_BOARD,
        shape: BoardShape = carriedBoard?.shape ?: BoardShape.DEFAULT,
        enhancedSlots: Int = 0,
    ): BattleState {
        val board = carriedBoard?.clearHazards()?.reshaped(shape, random, playable)?.let { if (playable(it)) it else it.redrawPlain(random, playable) }
            ?: Board.generate(random, shape, playable)
        return BattleState(
            enemy = enemy,
            enemyHp = enemy.maxHp,
            heroHp = hero.maxHp,
            heroMaxHp = hero.maxHp,
            inventory = inventory,
            board = board,
            charms = charms,
            enhancedCharmSlots = enhancedSlots,
            ward = hero.moonlight + (if (charms.tier(Charm.VESPER_CHIME, enhancedSlots) == 3) 4 else 0) + 3 * charms.take(enhancedSlots).count { it in listOf(Charm.GLOVES, Charm.HOURGLASS, Charm.PEBBLE) } +
                if (Charm.MOON_SHELL in charms) hero.maxHp * (if (Charm.MOON_SHELL in charms.take(enhancedSlots)) 15 else Charms.MOON_SHELL_PCT) / 100 else 0,
            guard = hero.guard,
            focusPct = hero.focusPct,
            luck = luck,
            highTide = enemy.traits.tideRhythm,
            message = "${enemy.name} emerges from the dark.",
        )
    }

    // ---- Hazards --------------------------------------------------------------------------

    /**
     * How many tiles a move puts a hazard on (0 for moves that don't). The intent names the move, but not its tiles:
     * they're picked when the enemy acts, so a hazard can't be dodged by spending the tiles it's about to hit.
     */
    fun hazardTiles(move: EnemyMove): Int = when (move) {
        is EnemyMove.Hollow -> move.tiles
        is EnemyMove.Root -> move.tiles
        is EnemyMove.Drift -> move.tiles
        is EnemyMove.Shadow -> move.tiles
        is EnemyMove.Lure -> 1
        is EnemyMove.Rime -> move.tiles
        is EnemyMove.Smoulder -> move.tiles
        is EnemyMove.Freeze -> move.tiles
        is EnemyMove.Thorn -> move.tiles
        is EnemyMove.Blight -> move.tiles
        else -> 0
    }

    private fun hazardDamage(state: BattleState, percent: Int): Int =
        ((state.heroMaxHp.toLong() * percent + 99) / 100).toInt()

    fun thornCost(state: BattleState): Int =
        if (Charm.GLOVES in state.charms) 0 else hazardDamage(state, Board.THORN_PCT)

    fun lureCost(state: BattleState, turnsLeft: Int): Int {
        val percent = Board.LURE_PCT shl (Board.HAZARD_TURNS - turnsLeft.coerceIn(1, Board.HAZARD_TURNS))
        return hazardDamage(state, if (Charm.HOURGLASS in state.charms) percent / 2 else percent)
    }

    /** What the luring tiles on their last turn will cost when this turn ends, leaving out the ones in [used]. */
    fun lureBurst(state: BattleState, used: Collection<Int> = state.selection + state.board.reach(state.selection).shattering): Int =
        state.board.tiles.indices.count { it !in used && state.board[it].hazard == Hazard.LURING && state.board[it].hazardTurns <= 1 } * lureCost(state, 1)

    /** The Hourglass shortens hazards by a turn, all but the luring ones (see [lureCost]). */
    private fun hazardTurns(state: BattleState, hazard: Hazard, turns: Int = Board.HAZARD_TURNS): Int =
        when {
            state.tier(Charm.VESPER_CHIME) >= 2 && hazard != Hazard.LURING -> (turns - 1).coerceAtLeast(0)
            Charm.HOURGLASS in state.charms && hazard != Hazard.LURING -> (turns - 1).coerceAtLeast(1)
            else -> turns
        }

    private fun resistsHazard(state: BattleState, hazard: Hazard): Boolean = when (hazard) {
        Hazard.HOLLOWED -> Charm.STONE_SCRIPT in state.charms || Charm.ANCHOR_SCRIPT in state.charms
        Hazard.ROOTED -> state.tier(Charm.STONE_SCRIPT) >= 2
        else -> false
    }

    private fun lureRaw(state: BattleState): Int = state.selectedTiles.filter { it.hazard == Hazard.LURING }.sumOf { lureCost(state, it.hazardTurns) }
    private fun thornRaw(state: BattleState): Int =
        state.selectedTiles.count { it.hazard == Hazard.THORNED || it.hazard == Hazard.BLIGHTED } * thornCost(state)

    private fun barbRaw(state: BattleState): Int = if (state.barbTurns > 0) state.barbs else 0

    private fun endTurn(state: BattleState, board: Board, reach: Reach, random: Random): Board {
        val thawed = board.clearHazards(reach.thawing)
        val spread = if (Charm.GLOVES in state.charms) thawed else thawed.spreadBlight(random)
        return spread.tickHazards()
    }

    // ---- Spelling -------------------------------------------------------------------------

    fun toggleTile(state: BattleState, position: Int): BattleState {
        if (state.phase != Phase.PLAYER_TURN) return state
        if (position in state.selection) return removeLetter(state, state.selection.indexOf(position))
        val tile = state.board.tiles.getOrNull(position) ?: return state
        if (!tile.selectable) return state
        return state.copy(selection = state.selection + position)
    }

    fun removeLetter(state: BattleState, index: Int): BattleState {
        if (state.phase != Phase.PLAYER_TURN || index !in state.selection.indices) return state
        val kept = state.selection.take(index)
        return state.copy(selection = kept, auroraLetters = state.auroraLetters.filterKeys { it in kept })
    }

    fun clearSelection(state: BattleState): BattleState = state.copy(selection = emptyList(), auroraLetters = emptyMap())

    /** Re-evaluate all wildcards together, including after backtracking or changing a bonus. */
    fun resolveAuroras(state: BattleState, words: WordList): BattleState {
        val wild = state.selection.filter { state.board[it].shining == StarKind.AURORA }
        if (wild.isEmpty()) return if (state.auroraLetters.isEmpty()) state else state.copy(auroraLetters = emptyMap())
        val pattern = state.selection.map { if (it in wild) '?' else state.board[it].letter }.toCharArray()
        val rank = compareBy<WordPreview> { it.damage }.thenBy { it.forge.quarters }.thenByDescending { it.word }
        var best: WordPreview? = null
        var result = state.copy(auroraLetters = emptyMap())
        words.matchTiles(pattern) { letters ->
            val candidate = state.copy(auroraLetters = wild.associateWith { letters[state.selection.indexOf(it)] })
            val score = preview(candidate, words)
            if (score.valid && (best == null || rank.compare(score, best!!) > 0)) {
                best = score
                result = candidate
            }
        }
        return result
    }

    fun preview(state: BattleState, words: WordList): WordPreview {
        val tiles = state.selectedTiles
        val word = tiles.joinToString("") { Letters.spelling(it.letter) }
        val missingChoice = state.selection.any { state.board[it].shining == StarKind.AURORA && it !in state.auroraLetters }
        val info = if (missingChoice || tiles.any { !it.selectable }) WordInfo(false) else words.info(word)
        val themed = Themes.boost(state.enemy, info)
        val traits = state.traits
        // At high tide, a Moon tile in the word pulls the tide out first: the word lands at low tide.
        val ebb = traits.tideRhythm && state.highTide && tiles.any { it.shining == StarKind.MOON }
        val hide = if (ebb) state.baseHide else state.thickHide
        val scoringLength = tiles.filterNot { it.shadowed }.sumOf { Letters.spelling(it.letter).length }
        val forge = if (info.valid) Stars.plan(tiles) else ForgePlan(0, emptyList())
        val parts = Damage.parts(
            tiles, scoringLength, info, state.charms, state.emberReady, state.wordsCast == 0, state.wordArmor, state.focusPct, themed,
            dazed = state.dazed, halved = word.isNotEmpty() && scoringLength < hide,
            secondWord = state.wordsCast == 1, previousWord = state.lastWord,
            muffled = traits.deafTo?.let { info.valid && info.onlyType(it) } == true,
            lowTide = state.lowTide || ebb,
            context = state, forged = forge.rewards,
            wager = Charm.WAGER in state.charms && !state.invincible && state.heroHp > 1 &&
                thornRaw(state) + lureRaw(state) > state.ward && tiles.none { it.shining == StarKind.HALO },
        )
        val valid = info.valid
        val main = if (word.isEmpty()) 0 else parts.total
        val echoes = emptyList<Int>()
        val total = main + echoes.sum()
        val lethal = valid && total >= state.enemyHp
        val grade = if (lethal) Overkill.grade(total - state.enemyHp, state.enemy.maxHp) else null
        return WordPreview(
            word, valid, main, parts, info, echoes, forge, lethal, grade, themed?.first,
            cost = if (tiles.any { it.shining == StarKind.HALO }) 0 else thornRaw(state) + barbRaw(state) + lureRaw(state), ebb = ebb, tier = if (valid) Callouts.tier(total, Callouts.scalePct(state.enemy)) else 0,
            freezes = valid && !lethal && tiles.any { it.shining == StarKind.COMET }, scoringLength = scoringLength,
        )
    }

    // ---- Player actions -------------------------------------------------------------------

    fun cast(state: BattleState, words: WordList, random: Random, playable: (Board) -> Boolean = ANY_BOARD): BattleState {
        if (state.phase != Phase.PLAYER_TURN) return state
        val preview = preview(state, words)
        if (!preview.valid) return state

        val tiles = state.selectedTiles
        val total = preview.totalDamage
        val enemyHp = maxOf(0, state.enemyHp - total)
        val won = enemyHp == 0
        val overkill = maxOf(0, total - state.enemyHp)

        // Celestial tile effects.
        val wardGained = 0
        val halo = tiles.any { it.shining == StarKind.HALO }
        val meteor = tiles.any { it.shining == StarKind.METEOR }
        val gifts = if (meteor) listOf(Item.DEWDROP, Item.EMBER_VIAL, Item.LANTERN_OIL) else emptyList()
        val traits = state.traits
        val moonDuration = when {
            tiles.none { it.shining == StarKind.MOON } -> 0
            state.isEnhanced(Charm.COMPASS) -> 4
            Charm.COMPASS in state.charms -> 3
            else -> 2
        }
        // Charm, star and hazard effects on Wren.
        val prism = if (Charm.PRISM in state.charms && preview.info.adjective) (if (state.isEnhanced(Charm.PRISM)) 5 else Charms.PRISM_HEAL) else 0
        val dew = tiles.count { it.shining == StarKind.NEBULA } * Stars.nebulaHeal(state.heroMaxHp)
        val healed = minOf(if (meteor) state.heroMaxHp else (prism + dew) * state.healingPct / 100, state.heroMaxHp - state.heroHp)
        // Lures left unused on their last turn burst, unless the word wins.
        val burst = if (won) 0 else lureBurst(state)
        val costs = if (halo) 0 else preview.cost + burst
        var ward = state.ward + wardGained
        val thornAbsorbed = minOf(ward, costs)
        ward -= thornAbsorbed
        val stung = if (state.invincible) 0 else costs - thornAbsorbed
        // Thorns, barbs and lures sting but can't finish Wren off.
        val heroHp = maxOf(1, minOf(state.heroMaxHp, state.heroHp + healed) - stung)
        val thorn = minOf(stung, state.heroHp + healed - 1).coerceAtLeast(0)

        val reach = state.board.reach(state.selection)
        val forged = preview.forges
        // A graded overkill forges one more star, anywhere on the board; it carries into the next battle.
        val grade = if (won) Overkill.grade(overkill, state.enemy.maxHp) else null
        val (overkilled, overkillAt) = state.board.refill(state.selection, random, forged, playable, randomForge = true, shatter = reach.shattering).let { b ->
            if (grade == null) b to null else Overkill.forge(b, grade.star, random)
        }
        // A beaten elite always leaves a halo tile behind, and a beaten thief gives back the stars it took.
        val (elited, eliteAt) = if (won && state.enemy.role == Role.ELITE) Overkill.forge(overkilled, StarKind.HALO, random) else overkilled to null
        val (refilled, returnedAt) = if (won) returnStars(elited, state.stolenStars, random) else elited to emptyList()
        val freshlyLit = (state.selection + listOfNotNull(overkillAt, eliteAt) + returnedAt).map { refilled[it] }.filter { it.lit }.map { it.id }.toSet()
        // What the word does to the tiles around it, read off the board it was spelled on. A win ends every hazard.
        val ended = (if (won || halo) refilled.clearHazards() else endTurn(state, refilled, reach, random)).settleColumns(state.selection + reach.shattering)
        val (drops, rolled) = if (won) rollDrops(state, random) else emptyList<Item>() to state.luck
        // Tinder Box: about one word in four sets the enemy burning, on its own fair die. Flare tiles always do.
        val (lit, tinderLuck) = if (!won && Charm.TINDER_BOX in state.charms) rolled.oneIn(Luck.TINDER, Charms.TINDER_CHANCE, random) else false to rolled
        val bleedChance = when (state.tier(Charm.BRIAR_FANG)) {
            3 -> 65
            2 -> 50
            1 -> 25
            else -> 0
        }
        val (bleeding, luck) = if (!won && bleedChance > 0)
            tinderLuck.chance("charm-bleed", bleedChance, random) else false to tinderLuck
        val gemBoost = 10 * state.tier(Charm.PRISM_CHAIN).coerceAtMost(2)
        val kindled = if (!won && tiles.any { it.shining == StarKind.FLARE })
            Stars.flareDamage(state.enemy.maxHp, total) else 0
        val alight = (if (lit) maxOf(2, total * (if (state.isEnhanced(Charm.TINDER_BOX)) 40 else Charms.TINDER_PCT) / 100) else 0)
        val castWord = BestWord(
            preview.word, total, buildList {
                add("${preview.parts.power} × ${preview.parts.lengthPct}%")
                if (preview.echoes.isNotEmpty()) add("Meteor +${preview.echoes.sum()}")
                tiles.forEach { t ->
                    if (t.glowBonus > 0) add("${Letters.face(t.letter)} · Glow +1")
                    t.star?.let { add("${Letters.face(t.letter)} · ${it.label}" + if (t.suppressed) " (dim)" else "") }
                    t.hazard?.let { add("${Letters.face(t.letter)} · ${it.label}") }
                }
                addAll(preview.parts.boosts.map { "${it.first} ${it.second}%" })
                addAll(preview.parts.flats.map { "${it.first} +${it.second}" })
                if (preview.parts.halved) add("Thick hide")
                if (preview.parts.muffled) add("Muffled")
                if (state.wordArmor > 0) add("Brace −${state.wordArmor}")
            }.joinToString("  /  "), tiles
        )
        val best = (listOfNotNull(state.bestWord) + state.runnersUp + castWord)
            .sortedByDescending { it.damage }.distinctBy { it.word }.take(3)

        val notes = buildList {
            // Focus applies to every word, so it isn't repeated in each message (the damage card lists it).
            preview.parts.boosts.filter { it.first != Damage.FOCUS }.forEach { (label, pct) -> add(if (pct >= 0) "$label +$pct%" else "$label −${-pct}%") }
            if (preview.ebb) add("the tide goes out")
            if (preview.parts.blocked) add("word shield blocks it")
            if (preview.parts.halved) add("thick hide halves it")
            if (preview.parts.muffled) add("it's deaf to ${traits.deafTo?.plural} and hears half")
            preview.parts.flats.forEach { (label, n) -> add("$label +$n") }
            if (state.wordArmor > 0) add("${state.wordArmor} braced")
            if (preview.echoes.isNotEmpty()) add("meteor ×${preview.echoes.size + 1}")
            if (wardGained > 0) add("ward +$wardGained")
            if (preview.freezes) add("freezes it for one turn")
            if (healed > 0) add("+$healed HP")
            if (alight + kindled > 0) add("sets it alight")
            if (halo) add("purifies and protects Wren")
            if (meteor) add("supplies restored")
            if (moonDuration > 0 && !won) add("halves its damage for $moonDuration turns")
            if (bleeding) add("makes it bleed")
            if (thorn > 0) add(
                when {
                    burst > 0 -> "the lure bursts"
                    lureRaw(state) > 0 -> "the lure bites"
                    barbRaw(state) > 0 -> "barbs"
                    else -> "thorns"
                } + " −$thorn",
            )
            if (reach.shattering.isNotEmpty()) add("the rime shatters")
            if (reach.thawing.isNotEmpty()) add("a star thaws")
            if (forged.isNotEmpty() && !won) add("${forged.size} celestial tile${if (forged.size > 1) "s" else ""} forged")
        }
        // A word that takes the enemy to a stage's threshold moves it on (only forward, and it can skip a stage).
        val newStage = if (won) state.stage else maxOf(state.stage, state.enemy.stageAt(enemyHp))
        val phaseShift = newStage > state.stage
        val finishNote = grade?.let { g -> " ${g.label}! A ${g.star.label.lowercase()} tile is forged for the next battle." }.orEmpty()
        var counter = state.eventCounter
        val strike = StrikeEvent(
            id = ++counter,
            word = preview.word,
            letters = tiles.map { StrikeLetter(Letters.face(it.letter), it.letter, it.power, it.shining, it.id) },
            damage = preview.damage,
            echoes = preview.echoes,
            parts = preview.parts,
            info = preview.info,
            wardGained = wardGained,
            healed = healed,
            thornDamage = thorn,
            forged = forged,
            killed = won,
            overkill = overkill,
            grade = grade,
            theme = preview.theme,
            phaseShift = phaseShift,
            tier = preview.tier,
        )
        val enemyHit = Hit(++counter, total, HitKind.DAMAGE)
        val heroHit = when {
            burst > 0 && thorn > 0 -> Hit(++counter, thorn, HitKind.DAMAGE)
            healed > 0 -> Hit(++counter, healed, HitKind.HEAL)
            wardGained > 0 -> Hit(++counter, wardGained, HitKind.WARD)
            thorn > 0 -> Hit(++counter, thorn, HitKind.DAMAGE)
            else -> state.heroHit
        }
        return state.copy(
            enemyHp = if (state.enemy.id == "grandmother_mire" && !halo && burst > 0)
                minOf(state.enemy.maxHp, enemyHp + 8 * (burst / lureCost(state, 1))) else enemyHp,
            heroHp = heroHp,
            board = ended,
            selection = emptyList(),
            auroraLetters = emptyMap(),
            moveIndex = if (phaseShift) 0 else state.moveIndex,
            forcedMove = if (phaseShift) null else state.forcedMove,
            frozen = preview.freezes,
            windUp = state.windUp && !preview.freezes && !(state.enemy.id == "iron_miller" &&
                (state.board.tiles.none { it.hazard == Hazard.ROOTED } || halo ||
                    state.selection.any { p -> state.board.neighbors(p).any { state.board[it].hazard == Hazard.ROOTED } })),
            antlerInterrupted = state.enemy.id == "hollow_antler" && tiles.any { it.shining != null },
            stage = newStage,
            lastWord = preview.word,
            archive = if (state.enemy.id == "unwritten") state.archive + preview.word else state.archive,
            stormCharge = if (state.enemy.id == "storm_shepherd")
                (state.stormCharge + 3 - 6 * tiles.count { it.shining != null }).coerceIn(0, 15) else 0,
            plainStreak = if (tiles.any { it.lit }) 0 else minOf(2, state.plainStreak + 1),
            highTide = state.highTide && !preview.ebb,
            muted = if (halo) 0 else (state.muted - 1).coerceAtLeast(0),
            barbTurns = if (halo) 0 else (state.barbTurns - 1).coerceAtLeast(0),
            barbs = if (!halo && state.barbTurns > 1) state.barbs else 0,
            stolenStars = if (won) emptyList() else state.stolenStars,
            brace = if (state.enemy.id == "wickless_knight" && total >= 15) 5 else 0,
            emberReady = false,
            ward = ward,
            phase = if (won) Phase.VICTORY else Phase.ENEMY_TURN,
            message = "${preview.word} hits for $total." + (if (notes.isEmpty()) "" else " (${notes.joinToString(", ")})") + finishNote,
            enemyHit = enemyHit,
            heroHit = heroHit,
            wordsCast = state.wordsCast + 1,
            bestWord = best.first(),
            longestCast = longer(state.longestCast, WordRecord(strike.word, strike.totalDamage)),
            expeditionStats = state.expeditionStats?.afterStrike(strike),
            runnersUp = best.drop(1),
            // A win also returns anything the enemy stole.
            inventory = state.inventory.addAll(gifts).addAll(drops).addAll(if (won) state.stolen else emptyList()),
            drops = drops,
            luck = luck,
            freshlyLit = freshlyLit,
            damageTaken = state.damageTaken + thorn,
            lastStrike = strike,
            eventCounter = counter,
            finish = grade,
            dazed = false,
            hardened = (state.hardened - 1).coerceAtLeast(0),
            echo = when {
                state.enemy.id == "reflection_below" -> 4 * tiles.count { it.shining != null }
                state.enemy.id == "last_whisper" && state.echo == 0 -> total * 40 / 100
                !won && traits.echoPct > 0 -> total * traits.echoPct / 100
                else -> state.echo
            },
            echoDelayed = state.enemy.id == "last_whisper" && (state.echo == 0 || state.echoDelayed),
            enemyScorch = state.enemyScorch + alight,
            celestialBurn = if (kindled > 0) maxOf(state.celestialBurn, kindled) else state.celestialBurn,
            celestialBurnTurns = if (kindled > 0) maxOf(state.celestialBurnTurns, 3 + gemBoost / 10) else state.celestialBurnTurns,
            bleedPower = if (bleeding) Charms.bleedDamage(state.enemy.maxHp, bleedChance >= 50) else state.bleedPower,
            bleedTurns = if (bleeding) 2 else state.bleedTurns,
            ledgerReady = when (state.tier(Charm.PAINTER_LEDGER)) {
                1 -> preview.info.adjective
                2 -> preview.info.verb
                3 -> preview.info.adjective || preview.info.verb
                else -> false
            },
            mentorReady = false,
            starPoisonTurns = if (tiles.any { it.shining == StarKind.STAR }) maxOf(state.starPoisonTurns, 2 + if (gemBoost > 0) 1 else 0) else state.starPoisonTurns,
            moonTurns = maxOf(moonDuration, state.moonTurns),
            haloProtection = (halo || state.haloProtection) && !won,
            salted = state.salted || halo,
            scorch = if (halo) 0 else state.scorch,
            familiarCharge = chargeFamiliar(state, won),
        ).let { result ->
            if (phaseShift && state.enemy.id == "fractured_saint") result.copy(
                starPoisonTurns = 0, bleedPower = 0, bleedTurns = 0,
                enemyScorch = 0, celestialBurn = 0, celestialBurnTurns = 0,
                message = result.message + " The Saint clears all lingering damage.",
            ) else result
        }
    }

    /**
     * What a defeated enemy leaves: its drop table on the fair drops die, plus one extra item about one
     * time in [Charms.PEBBLE_CHANCE] with the Lucky Pebble (on its own die).
     */
    fun rollDrops(state: BattleState, random: Random): Pair<List<Item>, Luck> {
        // Whether it drops at all depends on its role (regulars sometimes, bosses always), on its own fair die.
        val dropChance = state.enemy.supplyChance(state.expandedRoute, state.expeditionStats != null, state.tier(Charm.BOTTLE_RACK))
        val guaranteed = state.expeditionStats != null && state.enemy.role == Role.ELITE
        val table = if (state.guardianGear) state.enemy.drops.guardianSupplies() else state.enemy.drops
        val (drops0, luck0) = if (guaranteed) table.rollFair(state.luck, random)
        else state.luck.chance(Luck.DROP_CHANCE, dropChance, random).let { (hit, l) ->
            if (hit) table.rollFair(l, random) else emptyList<Item>() to l
        }
        var drops = drops0
        var luck = luck0
        if (state.tier(Charm.BOTTLE_RACK) == 3) {
            val (extra, rolled) = luck.chance("supply-case", 20, random)
            luck = rolled
            if (extra) {
                val (more, finalLuck) = table.copy(count = 1).rollFair(luck, random)
                drops = drops + more
                luck = finalLuck
            }
        }
        if (Charm.PEBBLE in state.charms) {
            val (extra, afterPebble) = luck.oneIn(Luck.PEBBLE, Charms.PEBBLE_CHANCE, random)
            luck = afterPebble
            if (extra) {
                val (more, afterExtra) = state.enemy.drops.copy(count = 1).rollFair(luck, random)
                drops = drops + more
                luck = afterExtra
            }
        }
        return drops to luck
    }

    /** Forges the stars an enemy took back onto the board, when it's beaten. */
    private fun returnStars(board: Board, stars: List<StarKind>, random: Random): Pair<Board, List<Int>> {
        var b = board
        val at = mutableListOf<Int>()
        stars.forEach { kind -> Overkill.forge(b, kind, random).let { (next, p) -> b = next; p?.let(at::add) } }
        return b to at
    }

    /**
     * A shuffle preview: which square's tile to show in each place. It's only a way of looking at [board], which never
     * changes, so it isn't part of the battle. Always a new arrangement: neither the board's own nor [current].
     */
    fun previewOrder(board: Board, random: Random, current: List<Int>? = null): List<Int> {
        val home = board.tiles.indices.toList()
        var order = home.shuffled(random)
        while (order == home || order == current) order = home.shuffled(random)
        return order
    }

    /** A voluntary redraw clears hazards before any end-of-turn effects, even on celestial tiles. */
    fun newLetters(state: BattleState, random: Random, playable: (Board) -> Boolean = ANY_BOARD): BattleState {
        if (state.phase != Phase.PLAYER_TURN) return state
        var redrawn = state.board.clearHazards().redrawPlain(random, playable)
        val roll = if (Charm.CLOUD_CAP in state.charms || Charm.SKY_HELM in state.charms) random.nextInt(100) else null
        val rewards = when {
            roll == null -> emptyList()
            roll >= 90 -> listOf(StarKind.FLARE)
            state.tier(Charm.CLOUD_CAP) >= 2 -> when {
                roll < 50 -> listOf(StarKind.STAR, StarKind.STAR)
                roll < 75 -> listOf(StarKind.NEBULA)
                else -> listOf(StarKind.NEBULA, StarKind.NEBULA)
            }
            roll < 50 -> listOf(StarKind.STAR)
            roll < 75 -> listOf(StarKind.STAR, StarKind.STAR)
            else -> listOf(StarKind.NEBULA)
        }
        val forged = mutableSetOf<Long>()
        for (kind in rewards) {
            val (board, position) = Overkill.forge(redrawn, kind, random)
            redrawn = board
            if (position != null) forged.add(board[position].id)
        }
        return state.copy(
            board = redrawn,
            ward = state.ward + if (state.tier(Charm.CLOUD_CAP) == 3) 5 else 0,
            hardened = (state.hardened - 1).coerceAtLeast(0),
            muted = (state.muted - 1).coerceAtLeast(0),
            barbTurns = (state.barbTurns - 1).coerceAtLeast(0),
            barbs = if (state.barbTurns > 1) state.barbs else 0,
            familiarCharge = chargeFamiliar(state, won = false),
            selection = emptyList(),
            auroraLetters = emptyMap(),
            phase = Phase.ENEMY_TURN,
            message = if (forged.isEmpty()) "New letters drawn. Hazards cleared. Celestial tiles stay."
                else "New letters drawn. Your charm forges ${forged.size} celestial tiles.",
            freshlyLit = forged,
            usedNewLetters = true,
            expeditionStats = state.expeditionStats?.let { it.copy(newLetters = it.newLetters + 1) },
        )
    }

    /** Each of Wren's turns charges her familiar one step, up to full. */
    private fun chargeFamiliar(state: BattleState, won: Boolean): Int =
        if (state.familiar != null && state.familiar != Charm.MOSS_FOX && !won) minOf(Charms.FAMILIAR_TURNS, state.familiarCharge + 1) else state.familiarCharge

    fun dewdropHeal(state: BattleState): Int = (if (state.guardianGear) minOf(state.heroMaxHp, Items.DEWDROP_HEAL) else Items.dewdropHeal(state.heroMaxHp)) * state.healingPct / 100 + if (Charm.DEWCUP in state.charms) (if (state.isEnhanced(Charm.DEWCUP)) 12 else Charms.DEWCUP_BONUS) else 0

    /** Why an item can't be used right now, or null if it can. */
    fun whyNot(state: BattleState, item: Item): String? = when {
        item !in state.belt -> "This supply is unavailable in this battle."
        state.available(item) == 0 -> "You don't have any. Defeated enemies sometimes drop items."
        state.phase == Phase.ENEMY_TURN -> "Wait for your turn."
        state.phase != Phase.PLAYER_TURN -> "The battle is over."
        state.itemUsed && !state.guardianGear -> "One item per turn. You can use another next turn."
        state.itemUsed && item !in Items.potions -> "An extra item was already used this turn."
        state.muted > 0 && item != Item.CLARITY_SALT && (!state.guardianGear || item != Item.LANTERN_OIL) -> "Wren is muted for ${state.muted} more turn${if (state.muted == 1) "" else "s"}. Purification still works."
        item == Item.DEWDROP && state.heroHp >= state.heroMaxHp -> "Wren's health is already full."
        item == Item.EMBER_VIAL && state.emberReady -> "An Ember Vial is already active for your next word."
        item == Item.LANTERN_OIL && state.board.cleanable.isEmpty() && (!state.guardianGear || (!state.hasAilments && state.barbTurns == 0)) -> "No hazards can be cleansed."
        item in listOf(Item.STARSEED, Item.BLANK_PAGE) && state.board.tiles.all { it.lit } -> "Every tile already has a star."
        item == Item.CLARITY_SALT && !state.hasAilments && !inflictsAilment(state.nextMove) -> "Wren has no ailments, and none are coming."
        item == Item.QUIET_BELL && state.hushed -> "${state.enemy.name} is already hushed."
        item == Item.QUIET_BELL && state.traits.steadfast && state.weakened -> "${state.enemy.name}'s next hit is already weakened."
        else -> null
    }

    private fun inflictsAilment(move: EnemyMove): Boolean = move is EnemyMove.Scorch || move is EnemyMove.Daze || move is EnemyMove.Mute

    /** Items whose use waits for the player to pick tiles. */
    fun needsPick(state: BattleState, item: Item): Boolean = when (item) {
        Item.LANTERN_OIL -> !state.guardianGear && lanternNeedsPick(state)
        Item.STARSEED, Item.BLANK_PAGE -> true
        else -> false
    }

    /** How many tiles an item's pick takes, and which tiles it may pick. */
    fun pickLimit(item: Item): Int = if (item == Item.STARSEED || item == Item.BLANK_PAGE) 1 else Items.LANTERN_TILES

    fun canPick(state: BattleState, item: Item, position: Int): Boolean = when (item) {
        Item.LANTERN_OIL -> position in state.board.cleanable
        Item.STARSEED, Item.BLANK_PAGE -> !state.board[position].lit
        else -> false
    }

    fun canUse(state: BattleState, item: Item): Boolean = whyNot(state, item) == null

    /**
     * The tiles a Lantern Oil would cleanse: the hazard tiles in [targets] (up to [Items.LANTERN_TILES]), or when
     * none are given, every hazard if there are few enough, else rooted tiles first.
     */
    fun lanternTargets(state: BattleState, targets: Collection<Int>): List<Int> {
        val hazards = state.board.cleanable
        val picked = targets.distinct().filter { it in hazards }
        if (targets.isNotEmpty()) return picked.take(Items.LANTERN_TILES)
        return hazards.sortedBy { if (state.board[it].hazard == Hazard.ROOTED) 0 else 1 }.take(Items.LANTERN_TILES)
    }

    /** Whether a Lantern Oil needs the player to pick tiles (there are more hazards than it can cleanse). */
    fun lanternNeedsPick(state: BattleState): Boolean = state.board.cleanable.size > Items.LANTERN_TILES

    /** Uses an item. It doesn't end the turn, but it's the only item this turn. [targets] are Lantern Oil's tiles. */
    fun useItem(state: BattleState, item: Item, targets: Collection<Int> = emptyList()): BattleState {
        if (!canUse(state, item)) return state
        if (item == Item.BLANK_PAGE && targets.none { it in state.board.tiles.indices && canPick(state, item, it) }) return state
        if (!state.guardianGear && item == Item.LANTERN_OIL && targets.isNotEmpty() && lanternTargets(state, targets).isEmpty()) return state
        val complimentary = item == Item.DEWDROP && state.temporaryDewdrop
        val spent = state.copy(
            bonusDewdrops = if (item == Item.DEWDROP && state.bonusDewdrops > 0) state.bonusDewdrops - 1 else state.bonusDewdrops,
            bonusEmber = state.bonusEmber && item != Item.EMBER_VIAL,
            inventory = if (complimentary || (item == Item.DEWDROP && state.bonusDewdrops > 0) ||
                (item == Item.EMBER_VIAL && state.bonusEmber)) state.inventory else state.inventory.remove(item),
            temporaryDewdrop = state.temporaryDewdrop && !complimentary,
            itemUsed = state.itemUsed || !state.guardianGear || item !in Items.potions,
            spent = state.spent + item,
        )
        return when (item) {
            Item.DEWDROP -> {
                val healed = minOf(dewdropHeal(state), state.heroMaxHp - state.heroHp)
                val id = state.eventCounter + 1
                spent.copy(lowestBeforeHeal = minOf(state.lowestBeforeHeal, state.heroHp),
                    heroHp = state.heroHp + healed, heroHit = Hit(id, healed, HitKind.HEAL), eventCounter = id, message = "A Dewdrop restores $healed HP.")
            }
            Item.EMBER_VIAL -> spent.copy(emberReady = true, message = "Embers gather. Your next word deals +${if (state.guardianGear) Items.EMBER_BOOST_PCT else Items.LEGACY_EMBER_PCT}% damage.")
            Item.LANTERN_OIL -> {
                val chosen = if (state.guardianGear) state.board.cleanable else lanternTargets(state, targets)
                spent.copy(
                    board = state.board.clearHazards(chosen),
                    scorch = if (state.guardianGear) 0 else state.scorch,
                    dazed = !state.guardianGear && state.dazed,
                    muted = if (state.guardianGear) 0 else state.muted,
                    barbs = if (state.guardianGear) 0 else state.barbs,
                    barbTurns = if (state.guardianGear) 0 else state.barbTurns,
                    message = if (state.guardianGear) "Lantern Oil purifies Wren and clears ${chosen.size} hazards."
                        else "Lantern Oil cleanses ${chosen.size} tiles.",
                )
            }
            Item.STARSEED, Item.BLANK_PAGE -> {
                val at = targets.firstOrNull { it in state.board.tiles.indices && !state.board[it].lit }
                    ?: state.board.tiles.indices.first { !state.board[it].lit }
                val prepared = if (item == Item.BLANK_PAGE && at in spent.selection)
                    removeLetter(spent, spent.selection.indexOf(at)) else spent
                prepared.copy(
                    board = state.board.withStar(at, if (item == Item.BLANK_PAGE) StarKind.AURORA else StarKind.STAR),
                    freshlyLit = setOf(state.board[at].id),
                    message = if (item == Item.BLANK_PAGE) "Blank Page forges an Aurora." else "The Starseed takes root: ${Letters.face(state.board[at].letter)} becomes a Star.",
                )
            }
            Item.CLARITY_SALT -> spent.copy(
                scorch = 0, dazed = false, muted = 0, salted = true,
                message = "Clarity Salt clears Wren's head. Nothing can stick to her this turn.",
            )
            Item.QUIET_BELL -> if (state.traits.steadfast) {
                spent.copy(weakened = true, message = "The Quiet Bell rings. ${state.enemy.name} won't be hushed, but its next hit deals half.")
            } else {
                spent.copy(hushed = true, message = "The Quiet Bell rings. ${state.enemy.name} will let its next move pass.")
            }
        }
    }

    // ---- Enemy turn -----------------------------------------------------------------------

    private fun indirectVictory(state: BattleState, amount: Int, message: String, random: Random): BattleState {
        val (drops, luck) = rollDrops(state, random)
        val id = state.eventCounter + 1
        val (rewarded, halo) = if (state.enemy.role == Role.ELITE)
            Overkill.forge(state.board, StarKind.HALO, random) else state.board to null
        val (board, returned) = returnStars(rewarded, state.stolenStars, random)
        return state.copy(
            phase = Phase.VICTORY,
            board = board,
            freshlyLit = (returned + listOfNotNull(halo)).map { board[it].id }.toSet(),
            stolenStars = emptyList(),
            enemyScorch = 0,
            celestialBurn = 0,
            starPoisonTurns = 0,
            moonTurns = 0,
            haloProtection = false,
            drops = drops,
            luck = luck,
            inventory = state.inventory.addAll(drops).addAll(state.stolen),
            enemyHit = Hit(id, amount, HitKind.DAMAGE),
            eventCounter = id,
            message = message,
        )
    }

    fun enemyTurn(start: BattleState, random: Random): BattleState {
        if (start.phase != Phase.ENEMY_TURN) return start
        // A burning enemy takes its burn before it moves, then the burn halves. Burning out ends the battle.
        val poison = if (start.starPoisonTurns > 0) start.poisonDamage else 0
        val burn = minOf(start.enemyScorch + start.celestialBurn + poison +
            (if (start.bleedTurns > 0) start.bleedPower else 0), start.enemyHp)
        val state = if (burn > 0) start.copy(
            enemyHp = start.enemyHp - burn,
            enemyScorch = start.enemyScorch / 2,
            celestialBurn = if (start.celestialBurnTurns > 1) maxOf(1, start.celestialBurn / 2) else 0,
            celestialBurnTurns = (start.celestialBurnTurns - 1).coerceAtLeast(0),
            bleedTurns = (start.bleedTurns - 1).coerceAtLeast(0),
            starPoisonTurns = (start.starPoisonTurns - 1).coerceAtLeast(0),
        ) else start
        if (burn > 0 && state.enemyHp == 0)
            return indirectVictory(state, burn, "${state.enemy.name} falls to lingering damage.", random)
        val name = state.enemy.name
        val traits = state.traits
        val move = state.nextMove
        val (cooled, coalScorch) = state.board.advanceCoals()
        var board = cooled
        var rawHits: List<Int> = emptyList()
        var enemyHeal = 0
        var brace = state.brace
        var anchorUsed = state.anchorUsed
        var targets: List<Int> = emptyList()
        var hazardResisted = false
        var windUp = state.windUp
        var hardened = state.hardened
        var inventory = state.inventory
        var stolen = state.stolen
        var scorch = state.scorch
        if (!state.salted) scorch += coalScorch shr Charms.ailmentReduction(state.charms)
        var dazed = state.dazed
        var muted = state.muted
        var barbs = state.barbs
        var barbTurns = state.barbTurns
        var stolenStars = state.stolenStars
        val action: String

        // A hazard picks its tiles as it lands, from the board Wren left behind.
        fun place(tiles: Int, hazard: Hazard, turns: Int = Board.HAZARD_TURNS) {
            val duration = hazardTurns(state, hazard, turns)
            if (resistsHazard(state, hazard) || duration == 0) {
                hazardResisted = true
                return
            }
            targets = when (state.enemy.id) {
                "orchard_pyre" -> pickTargets(board, board.size, random, hazard)
                    .filter { it % board.columns % 2 == state.moveIndex % 2 }.take(tiles)
                "redactor" -> pickTargets(board, board.size, random, hazard)
                    .sortedByDescending { board[it].power }.take(tiles)
                else -> pickTargets(board, tiles, random, hazard)
            }
            board = board.withHazard(targets, hazard, duration)
        }

        when (move) {
            is EnemyMove.Strike -> { rawHits = listOf(random.nextInt(move.min, move.max + 1)); action = "strikes" }
            is EnemyMove.Flurry -> { rawHits = List(move.hits) { random.nextInt(move.min, move.max + 1) }; action = "lashes out ${move.hits} times" }
            is EnemyMove.Hollow -> { place(move.tiles, Hazard.HOLLOWED); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "hollows ${targets.size} tiles" }
            is EnemyMove.Root -> { place(move.tiles, Hazard.ROOTED, move.turns); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "roots ${targets.size} tiles" }
            is EnemyMove.Drift -> { place(move.tiles, Hazard.DRIFTING); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "sets ${targets.size} tiles adrift" }
            is EnemyMove.Shadow -> { place(move.tiles, Hazard.SHADOWED); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "casts shadows on ${targets.size} tiles" }
            is EnemyMove.Lure -> { place(1, Hazard.LURING); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "sets a lure" }
            is EnemyMove.Rime -> { place(move.tiles, Hazard.RIMED); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "rimes ${targets.size} tiles" }
            is EnemyMove.Smoulder -> {
                place(move.tiles, Hazard.SMOULDERING)
                rawHits = listOfNotNull(move.damage.takeIf { it > 0 })
                action = "plants ${targets.size} burning coals"
            }
            is EnemyMove.Freeze -> {
                if (!anchorUsed && state.tier(Charm.STONE_SCRIPT) == 3) {
                    anchorUsed = true
                    hazardResisted = true
                }
                else place(move.tiles, Hazard.FROZEN, Board.FREEZE_TURNS)
                rawHits = listOfNotNull(move.damage.takeIf { it > 0 })
                action = "freezes ${targets.size} tiles"
            }
            is EnemyMove.Thorn -> { place(move.tiles, Hazard.THORNED); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "grows thorns on ${targets.size} tiles" }
            is EnemyMove.Brace -> {
                brace = when {
                    state.antlerInterrupted -> 0
                    state.enemy.id == "mask_collector" -> move.amount + 3 * state.stolen.size
                    else -> state.guardAmount(move.amount)
                }
                action = if (brace == 0) "loses its guard" else "braces for $brace"
            }
            is EnemyMove.Siphon -> {
                rawHits = listOf(move.amount)
                enemyHeal = minOf(move.amount, state.enemy.maxHp - state.enemyHp)
                action = "siphons"
            }
            EnemyMove.WindUp -> { windUp = true; action = "winds up" }
            is EnemyMove.Scorch -> {
                rawHits = listOfNotNull(move.damage.takeIf { it > 0 })
                if (!state.salted && !(state.foxForm == FoxForm.MIST && random.nextBoolean())) scorch += move.amount shr Charms.ailmentReduction(state.charms)
                action = if (state.salted) "tries to scorch Wren, but the salt holds" else "scorches Wren"
            }
            is EnemyMove.Daze -> {
                rawHits = listOf(move.damage)
                val resisted = Charm.STEADY_BROOCH in state.charms || Charms.ailmentReduction(state.charms) > 0 || Charm.SILVER_THIMBLE in state.charms || (Charm.THIMBLE in state.charms && random.nextBoolean())
                if (!state.salted && !resisted) dazed = true
                action = if (resisted) "strikes, but Wren resists Daze" else if (state.salted) "strikes, but the salt keeps Wren's head clear" else "dazes Wren"
            }
            is EnemyMove.Mend -> { enemyHeal = minOf(move.amount, state.enemy.maxHp - state.enemyHp); action = "mends" }
            is EnemyMove.Harden -> { hardened = move.turns; action = "hardens" }
            is EnemyMove.Snuff -> {
                rawHits = listOfNotNull(move.damage.takeIf { it > 0 })
                targets = board.tiles.indices.filter { board[it].lit }.shuffled(random).take(move.stars)
                board = targets.fold(board) { b, p -> b.withStar(p, null) }
                action = if (targets.isEmpty()) "finds no stars to snuff" else "snuffs ${targets.size} celestial tile${if (targets.size == 1) "" else "s"}"
            }
            is EnemyMove.Pilfer -> {
                rawHits = listOfNotNull(move.damage.takeIf { it > 0 })
                // A star thief takes the best stars first; with none on the board it settles for an item.
                val stars = if (move.stars > 0) board.tiles.indices.filter { board[it].lit }.sortedBy { STAR_WORTH.indexOf(board[it].star) }.take(move.stars) else emptyList()
                val item = state.belt.filter { inventory[it] > 0 }.maxByOrNull { inventory[it] }
                when {
                    stars.isNotEmpty() -> {
                        targets = stars
                        stolenStars = stolenStars + stars.mapNotNull { board[it].star }
                        board = stars.fold(board) { b, p -> b.withStar(p, null) }
                        action = "pilfers ${stars.size} celestial tile${if (stars.size == 1) "" else "s"}"
                    }
                    item != null -> {
                        inventory = inventory.remove(item)
                        stolen = stolen + item
                        action = "pilfers a ${item.label}"
                    }
                    else -> action = "finds nothing to pilfer"
                }
            }
            is EnemyMove.Mute -> {
                rawHits = listOfNotNull(move.damage.takeIf { it > 0 })
                if (!state.salted) muted = maxOf(muted, move.turns - Charms.ailmentReduction(state.charms))
                action = if (state.salted) "tries to mute Wren, but the salt holds" else "mutes Wren"
            }
            is EnemyMove.Blight -> { place(move.tiles, Hazard.BLIGHTED); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "blights ${targets.size} tiles" }
            is EnemyMove.Barbs -> {
                barbs = move.amount
                barbTurns = Enemies.BARBS_TURNS
                rawHits = listOfNotNull(move.damage.takeIf { it > 0 })
                action = "bristles with barbs"
            }
            is EnemyMove.Babble -> {
                val (babbled, changed) = if (move.reroll) board.jumble(move.tiles, random) else board.babble(move.tiles, random)
                board = babbled
                targets = changed
                rawHits = listOfNotNull(move.damage.takeIf { it > 0 })
                action = if (move.reroll) "jumbles ${changed.size} letters" else "babbles, and ${changed.size} letters change"
            }
            EnemyMove.Rest -> action = if (state.frozen) "is frozen and loses its turn" else "is hushed and lets its move pass"
        }

        // Shaping the hits: a wind-up doubles them, enrage adds half, an echo adds to the first, and a skip the enemy
        // shrugged off halves the first. Then the Thimble and Guard come off, and no hit may take more than the cap.
        var echo = if (state.enemy.id == "black_beacon" && move is EnemyMove.Snuff)
            6 * targets.size else state.echo
        var weakened = state.weakened
        val extra = state.lateHitBonus
        var shaped = if (rawHits.isEmpty() || extra == 0) rawHits else listOf(rawHits.first() + extra) + rawHits.drop(1)
        val powered = windUp || state.enraged
        val weakenedHit = weakened
        val hasEcho = echo > 0 && !state.echoDelayed
        if (shaped.isNotEmpty()) {
            // A powered attack gets a third of the bonus on its original strength, once.
            val original = shaped
            if (windUp && move != EnemyMove.WindUp) { shaped = shaped.map { it * 2 }; windUp = false }
            if (state.enraged) shaped = shaped.map { (it * (100 + Enemies.ENRAGE_PCT) + 99) / 100 }
            if (powered && state.damageBonusFifths > 0) shaped = shaped.mapIndexed { index, hit ->
                if (weakenedHit && index == 0) hit else hit + AdaptiveDamage.extra(original[index], state.damageBonusFifths, powered = true)
            }
            if (hasEcho) { shaped = listOf(shaped.first() + echo) + shaped.drop(1); echo = 0 }
            if (weakened) { shaped = listOf((shaped.first() + 1) / 2) + shaped.drop(1); weakened = false }
        }
        if (state.moonTurns > 0) shaped = shaped.map { (it + 1) / 2 }
        val thimble = (if (state.foxForm == FoxForm.STONE) 1 else 0) + Charms.thimble(state.charms) + if (state.isEnhanced(Charm.THIMBLE) || state.isEnhanced(Charm.SILVER_THIMBLE)) 1 else 0
        val cap = maxOf(1, state.heroMaxHp * Enemies.HIT_CAP_PCT / 100)
        val block = state.isEnhanced(Charm.STEADY_BROOCH) && !state.broochUsed &&
            shaped.isNotEmpty() && !state.invincible && !state.haloProtection
        val hits = shaped.mapIndexed { index, raw ->
            val defended = maxOf(1, raw - thimble - state.guard)
            // Echo is returned damage. Only the underlying direct strike earns a bonus.
            val eligible = when {
                powered || (weakenedHit && index == 0) -> 0
                hasEcho && index == 0 -> {
                    val direct = rawHits.first() + extra
                    val beforeGuard = if (state.moonTurns > 0) (direct + 1) / 2 else direct
                    maxOf(1, beforeGuard - thimble - state.guard)
                }
                else -> defended
            }
            val extraDamage = AdaptiveDamage.extra(eligible, state.damageBonusFifths)
            val hit = minOf(cap, defended + extraDamage)
            if (block && index == 0) (hit - 4).coerceAtLeast(0) else hit
        }
        val incoming = if (state.invincible || state.haloProtection) 0 else hits.sum()
        val absorbed = minOf(state.ward, incoming)
        val damage = incoming - absorbed

        // Regrowth after its move.
        if (traits.regrowth > 0) enemyHeal += minOf(traits.regrowth, state.enemy.maxHp - state.enemyHp - enemyHeal).coerceAtLeast(0)

        var heroHp = maxOf(0, state.heroHp - damage)
        if (heroHp > 0 && state.foxForm == FoxForm.BLOOM) {
            heroHp = minOf(state.heroMaxHp, heroHp + 2 * state.healingPct / 100)
        }
        // Last Light: once per battle, a knockout leaves Wren standing at 1.
        val lastLight = heroHp == 0 && Charm.LAST_LIGHT in state.charms && !state.lastLightUsed
        if (lastLight) heroHp = if (state.isEnhanced(Charm.LAST_LIGHT)) minOf(5, state.heroMaxHp) else 1
        var ward = state.ward - absorbed
        // Scorch burns at the start of Wren's turn (ward soaks it), then halves. It can't finish her.
        var scorchTaken = 0
        if (heroHp > 0 && scorch > 0) {
            if (!state.invincible && !state.haloProtection) {
                val soaked = minOf(ward, scorch)
                ward -= soaked
                scorchTaken = minOf(scorch - soaked, heroHp - 1)
                heroHp -= scorchTaken
            }
            scorch /= 2
        }
        val defeated = heroHp == 0
        // An escaping enemy flies off at the end of its last turn: the battle is lost.
        val retaliation = if (!defeated && hits.isNotEmpty() && state.foxForm == FoxForm.EMBER) 1 else 0
        val hpAfterMove = state.enemyHp + enemyHeal - retaliation
        val escaping = hpAfterMove > 0 && !defeated && traits.escapeTurn > 0 && state.turn >= traits.escapeTurn
        var finalBoard = if (defeated || escaping) board else board.drift(random)

        // A full familiar acts at the start of Wren's turn, if it has something to do; otherwise it waits, full.
        var familiarCharge = state.familiarCharge
        var familiarNote = ""
        var cleansedHazards = 0
        var hushed = false
        var weakenedAfter = weakened
        var mentorReady = state.mentorReady
        var protection = false
        if (hpAfterMove > 0 && !defeated && !escaping && familiarCharge >= Charms.FAMILIAR_TURNS) {
            when (state.familiar) {
                Charm.TANSY -> {
                    val shield = Charms.tansyWard(state.enemy)
                    val room = inventory[Item.DEWDROP] < Item.DEWDROP.cap
                    if (room) inventory = inventory.add(Item.DEWDROP)
                    ward += shield
                    familiarCharge = 0
                    familiarNote = " Tansy grants $shield Ward" + if (room) " and a Dewdrop." else ". Dewdrops full."
                }
                Charm.MOTH_GUIDE -> if (scorch > 0 || dazed || muted > 0 || barbTurns > 0 || finalBoard.cleanable.isNotEmpty()) {
                    cleansedHazards = finalBoard.cleanable.size
                    finalBoard = finalBoard.clearHazards(finalBoard.cleanable)
                    scorch = 0; dazed = false; muted = 0; barbs = 0; barbTurns = 0
                    familiarCharge = 0
                    familiarNote = " Lantern Moth purifies Wren and the board."
                }
                Charm.LARK_MENTOR -> {
                    if (traits.steadfast) weakenedAfter = true else hushed = true
                    mentorReady = true
                    familiarCharge = 0
                    familiarNote = " Lark Mentor interrupts the enemy and empowers your next word."
                }
                Charm.LANTERN_KEEPER -> {
                    scorch = 0; dazed = false; muted = 0; barbs = 0; barbTurns = 0
                    protection = true
                    familiarCharge = 0
                    familiarNote = " Lantern Keeper purifies and shields Wren."
                }
                Charm.GLASS_CROW -> {
                    val eligible = finalBoard.tiles.indices.filter {
                        finalBoard[it].star !in setOf(StarKind.METEOR, StarKind.AURORA)
                    }.sortedByDescending { Stars.tierOf(finalBoard[it].star) }.take(2)
                    if (eligible.isNotEmpty()) {
                        finalBoard = eligible.fold(finalBoard) { board, at ->
                            board.withStar(at, Stars.nextTier(board[at].star))
                        }
                        familiarCharge = 0
                        familiarNote = " Glass Crow upgrades celestial tiles."
                    }
                }
                Charm.PIP -> when {
                    traits.steadfast && !weakenedAfter -> {
                        weakenedAfter = true
                        familiarCharge = 0
                        familiarNote = " Pip hoots: ${name}'s next hit deals half."
                    }
                    !traits.steadfast -> {
                        hushed = true
                        familiarCharge = 0
                        familiarNote = " Pip hoots: $name will let its next move pass."
                    }
                    else -> Unit
                }
                Charm.WICK -> {
                    val hazards = finalBoard.cleanable.sortedBy { if (finalBoard[it].hazard == Hazard.ROOTED) 0 else 1 }.take(Charms.WICK_CLEANSE)
                    if (hazards.isNotEmpty()) {
                        cleansedHazards = hazards.size
                        finalBoard = finalBoard.clearHazards(hazards)
                        familiarCharge = 0
                        familiarNote = " Wick cleanses ${hazards.size} tile${if (hazards.size == 1) "" else "s"}."
                    }
                }
                else -> Unit
            }
        }

        val message = buildString {
            if (burn > 0) {
                if (poison > 0 || start.bleedTurns > 0) append("$name takes $burn lingering damage. ")
                else append("$name burns for $burn. ")
            }
            append("$name $action")
            if (damage > 0) append(" for $damage")
            if (absorbed > 0) append(" ($absorbed warded)")
            if (move is EnemyMove.Brace) append(". Your next word deals ${move.amount} less")
            if (enemyHeal > 0) append(" and heals $enemyHeal")
            if (retaliation > 0) append(". Moss Fox retaliates for $retaliation")
            append(".")
            if (scorchTaken > 0) append(" Scorch burns for $scorchTaken.")
            if (lastLight) append(" Last Light flares: Wren stands at 1 HP!")
            if (escaping) append(" $name escapes into the night!")
            append(familiarNote)
        }

        var counter = state.eventCounter
        val hurt = damage + scorchTaken
        val heroHit = when {
            hurt > 0 -> Hit(++counter, hurt, HitKind.DAMAGE)
            absorbed > 0 -> Hit(++counter, absorbed, HitKind.WARD)
            else -> state.heroHit
        }
        val enemyHit = when {
            enemyHeal > 0 -> Hit(++counter, enemyHeal, HitKind.HEAL)
            burn + retaliation > 0 -> Hit(++counter, burn + retaliation, HitKind.DAMAGE)
            else -> state.enemyHit
        }
        val event = EnemyEvent(++counter, move, hits, damage, absorbed, targets, enemyHeal,
            scorchTaken, burn, when (move) {
                is EnemyMove.Scorch, is EnemyMove.Mute -> state.salted
                is EnemyMove.Daze -> !dazed
                else -> hazardResisted
            }, frozen = state.frozen, protectedDamage = hits.sum() - incoming, cleansedHazards = cleansedHazards)

        val resolved = state.copy(
            anchorUsed = anchorUsed, broochUsed = state.broochUsed || block,
            heroHp = heroHp,
            enemyHp = hpAfterMove,
            board = finalBoard,
            brace = brace,
            ward = ward,
            mirrorVolley = state.enemy.id == "hollow_wren" && state.lastWord.length >= 6,
            moveIndex = if (state.forcedMove != null) state.moveIndex else state.moveIndex + 1,
            forcedMove = null,
            phase = if (defeated || escaping) Phase.DEFEAT else Phase.PLAYER_TURN,
            turn = if (defeated || escaping) state.turn else state.turn + 1,
            escaped = escaping,
            familiarCharge = familiarCharge,
            itemUsed = false,
            message = message,
            heroHit = heroHit,
            enemyHit = enemyHit,
            damageTaken = state.damageTaken + hurt,
            lastEnemy = event,
            eventCounter = counter,
            scorch = scorch,
            dazed = dazed,
            salted = false,
            windUp = windUp,
            hardened = hardened,
            echo = echo,
            echoDelayed = state.echoDelayed && shaped.isEmpty(),
            antlerInterrupted = false,
            weakened = weakenedAfter,
            moonTurns = (state.moonTurns - 1).coerceAtLeast(0),
            haloProtection = protection,
            mentorReady = mentorReady,
            inventory = inventory,
            stolen = stolen,
            muted = muted,
            barbs = barbs,
            barbTurns = barbTurns,
            stolenStars = stolenStars,
            frozen = false,
            hushed = hushed,
            highTide = if (traits.tideRhythm) !state.highTide else state.highTide,
            lastLightUsed = state.lastLightUsed || lastLight,
        )
        return if (hpAfterMove == 0)
            indirectVictory(resolved, retaliation, "Moss Fox defeats $name with its retaliation.", random)
        else resolved
    }

    /** Which stars a thief takes first: the most valuable. */
    private val STAR_WORTH = listOf(StarKind.AURORA, StarKind.METEOR, StarKind.COMET, StarKind.HALO, StarKind.FLARE, StarKind.MOON, StarKind.NEBULA, StarKind.STAR)

    /** Direct placements never target celestials. Neighbor effects resolve separately. */
    internal fun pickTargets(board: Board, count: Int, random: Random, hazard: Hazard? = null): List<Int> {
        return board.tiles.indices.filter {
            !board[it].lit && board[it].hazard == null && (hazard != Hazard.SHADOWED || !board[it].shadowed)
        }.shuffled(random).take(count)
    }
}
