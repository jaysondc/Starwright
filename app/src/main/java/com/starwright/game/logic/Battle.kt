package com.starwright.game.logic

import kotlin.random.Random

enum class Phase { PLAYER_TURN, ENEMY_TURN, VICTORY, DEFEAT }

enum class HitKind { DAMAGE, HEAL, WARD }

/** A number that pops over a combatant. [id] changes every time so the UI can animate each one. */
data class Hit(val id: Long, val amount: Int, val kind: HitKind)

data class BestWord(val word: String, val damage: Int)

/** The word being spelled, whether it counts, and how its damage adds up. */
data class WordPreview(
    val word: String,
    val valid: Boolean,
    val damage: Int,
    val parts: DamageParts = DamageParts(0, 100),
    val info: WordInfo = WordInfo(false),
    /** Extra hits from comet tiles in the word. */
    val echoes: List<Int> = emptyList(),
    /** Star tiles this word would forge. */
    val forges: List<StarKind> = emptyList(),
    /** The word would finish the enemy. */
    val lethal: Boolean = false,
    /** The overkill grade the finishing word would reach, if any. */
    val grade: OverkillGrade? = null,
    /** The bonus-word theme the word hits, if any. */
    val theme: WordTheme? = null,
) {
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
    val tideSkips: Int,
    val forged: List<StarKind>,
    val killed: Boolean,
    val overkill: Int,
    /** The overkill grade, when the finishing word went far enough past the enemy's last HP. */
    val grade: OverkillGrade? = null,
    /** The bonus-word theme the word hit, if any. */
    val theme: WordTheme? = null,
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
    val moveIndex: Int = 0,
    /** Set by debug tools: the enemy's next move, used once. */
    val forcedMove: EnemyMove? = null,
    val brace: Int = 0,
    val emberReady: Boolean = false,
    /** Damage Wren can absorb (from moonlit tiles). */
    val ward: Int = 0,
    val phase: Phase = Phase.PLAYER_TURN,
    val turn: Int = 1,
    val message: String = "",
    val enemyHit: Hit? = null,
    val heroHit: Hit? = null,
    val wordsCast: Int = 0,
    val bestWord: BestWord? = null,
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
) {
    val nextMove: EnemyMove get() = forcedMove ?: enemy.pattern[moveIndex % enemy.pattern.size]
    fun upcomingMoves(count: Int): List<EnemyMove> {
        val fromPattern = List(count) { enemy.pattern[(moveIndex + it) % enemy.pattern.size] }
        return if (forcedMove != null) (listOf(forcedMove) + fromPattern).take(count) else fromPattern
    }
    val word: String get() = board.spell(selection)
    val selectedTiles: List<Tile> get() = selection.map { board[it] }
    val isOver: Boolean get() = phase == Phase.VICTORY || phase == Phase.DEFEAT
    val heroVitality: Float get() = heroHp / heroMaxHp.toFloat()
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
     * [carriedBoard] is the board from the previous battle: its letters and star tiles carry over,
     * and any hazards end with the battle that caused them. A board that fails [playable] has its plain tiles redrawn.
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
    ): BattleState {
        val board = carriedBoard?.clearHazards()?.let { if (playable(it)) it else it.redrawPlain(random, playable) }
            ?: Board.generate(random, playable)
        return BattleState(
            enemy = enemy,
            enemyHp = enemy.maxHp,
            heroHp = hero.maxHp,
            heroMaxHp = hero.maxHp,
            inventory = inventory,
            board = board,
            charms = charms,
            ward = hero.moonlight,
            guard = hero.guard,
            focusPct = hero.focusPct,
            luck = luck,
            message = "${enemy.name} emerges from the dark.",
        )
    }

    // ---- Spelling -------------------------------------------------------------------------

    fun toggleTile(state: BattleState, position: Int): BattleState {
        if (state.phase != Phase.PLAYER_TURN) return state
        if (position in state.selection) return state.copy(selection = state.selection - position)
        if (!state.board[position].selectable) return state
        return state.copy(selection = state.selection + position)
    }

    fun removeLetter(state: BattleState, index: Int): BattleState {
        if (state.phase != Phase.PLAYER_TURN || index !in state.selection.indices) return state
        return state.copy(selection = state.selection.filterIndexed { i, _ -> i != index })
    }

    fun clearSelection(state: BattleState): BattleState = state.copy(selection = emptyList())

    fun preview(state: BattleState, words: WordList): WordPreview {
        val word = state.word
        val tiles = state.selectedTiles
        val info = words.info(word)
        val themed = Themes.boost(state.enemy, info)
        val parts = Damage.parts(tiles, word.length, info, state.charms, state.emberReady, state.wordsCast == 0, state.brace, state.focusPct, themed)
        val main = if (word.isEmpty()) 0 else parts.total
        val echoes = List(tiles.count { it.star == StarKind.COMET }) { (main + 1) / 2 }
        val total = main + echoes.sum()
        val lethal = info.valid && total >= state.enemyHp
        val grade = if (lethal) Overkill.grade(total - state.enemyHp, state.enemy.maxHp) else null
        return WordPreview(word, info.valid, main, parts, info, echoes, Damage.starsForged(word.length, state.charms), lethal, grade, themed?.first)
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

        // Star tile effects.
        val wardGained = tiles.count { it.star == StarKind.MOON } * Stars.MOON_WARD
        val tideSkips = tiles.count { it.star == StarKind.TIDE }
        // Charm and hazard effects on Wren.
        val healed = if (Charm.PRISM in state.charms && preview.info.adjective) minOf(Charms.PRISM_HEAL, state.heroMaxHp - state.heroHp) else 0
        val thornRaw = tiles.count { it.hazard == Hazard.THORNED } * Board.THORN_DAMAGE
        var ward = state.ward + wardGained
        val thornAbsorbed = minOf(ward, thornRaw)
        ward -= thornAbsorbed
        val thorn = if (state.invincible) 0 else thornRaw - thornAbsorbed
        // Thorns sting but can't finish Wren off.
        val heroHp = maxOf(1, minOf(state.heroMaxHp, state.heroHp + healed) - thorn)

        val forged = preview.forges
        // A graded overkill forges one more star, anywhere on the board; it carries into the next battle.
        val grade = if (won) Overkill.grade(overkill, state.enemy.maxHp) else null
        val (refilled, overkillAt) = state.board.refill(state.selection, random, forged, playable).let { b ->
            if (grade == null) b to null else Overkill.forge(b, grade.star, random)
        }
        val freshlyLit = (state.selection + listOfNotNull(overkillAt)).map { refilled[it] }.filter { it.lit }.map { it.id }.toSet()
        val (drops, luck) = if (won) rollDrops(state, random) else emptyList<Item>() to state.luck
        val best = if (state.bestWord == null || total > state.bestWord.damage) BestWord(preview.word, total) else state.bestWord

        val notes = buildList {
            // Focus applies to every word, so it isn't repeated in each message (the damage card lists it).
            preview.parts.boosts.filter { it.first != Damage.FOCUS }.forEach { (label, pct) -> add("$label +$pct%") }
            preview.parts.flats.forEach { (label, n) -> add("$label +$n") }
            if (state.brace > 0) add("${state.brace} braced")
            if (preview.echoes.isNotEmpty()) add("comet ×${preview.echoes.size + 1}")
            if (wardGained > 0) add("ward +$wardGained")
            if (tideSkips > 0) add("tide")
            if (healed > 0) add("+$healed HP")
            if (thorn > 0) add("thorns −$thorn")
            if (forged.isNotEmpty() && !won) add("${forged.size} star tile${if (forged.size > 1) "s" else ""} forged")
        }
        val finishNote = grade?.let { g -> " ${g.label}! A ${g.star.label.lowercase()} tile is forged for the next battle." }.orEmpty()
        var counter = state.eventCounter
        val strike = StrikeEvent(
            id = ++counter,
            word = preview.word,
            letters = tiles.map { StrikeLetter(Letters.face(it.letter), it.letter, it.power, it.star, it.id) },
            damage = preview.damage,
            echoes = preview.echoes,
            parts = preview.parts,
            info = preview.info,
            wardGained = wardGained,
            healed = healed,
            thornDamage = thorn,
            tideSkips = tideSkips,
            forged = forged,
            killed = won,
            overkill = overkill,
            grade = grade,
            theme = preview.theme,
        )
        val enemyHit = Hit(++counter, total, HitKind.DAMAGE)
        val heroHit = when {
            healed > 0 -> Hit(++counter, healed, HitKind.HEAL)
            wardGained > 0 -> Hit(++counter, wardGained, HitKind.WARD)
            thorn > 0 -> Hit(++counter, thorn, HitKind.DAMAGE)
            else -> state.heroHit
        }
        return state.copy(
            enemyHp = enemyHp,
            heroHp = heroHp,
            board = refilled.tickHazards(),
            selection = emptyList(),
            moveIndex = state.moveIndex + tideSkips,
            forcedMove = if (tideSkips > 0) null else state.forcedMove,
            brace = 0,
            emberReady = false,
            ward = ward,
            phase = if (won) Phase.VICTORY else Phase.ENEMY_TURN,
            message = "${preview.word} hits for $total." + (if (notes.isEmpty()) "" else " (${notes.joinToString(", ")})") + finishNote,
            enemyHit = enemyHit,
            heroHit = heroHit,
            wordsCast = state.wordsCast + 1,
            bestWord = best,
            inventory = state.inventory.addAll(drops),
            drops = drops,
            luck = luck,
            freshlyLit = freshlyLit,
            damageTaken = state.damageTaken + thorn,
            lastStrike = strike,
            eventCounter = counter,
            finish = grade,
        )
    }

    /**
     * What a defeated enemy leaves: its drop table on the fair drops die, plus one extra item about one
     * time in [Charms.PEBBLE_CHANCE] with the Lucky Pebble (on its own die).
     */
    fun rollDrops(state: BattleState, random: Random): Pair<List<Item>, Luck> {
        // Whether it drops at all depends on its role (regulars sometimes, bosses always), on its own fair die.
        val (drops0, luck0) = state.luck.chance(Luck.DROP_CHANCE, state.enemy.role.dropChance, random).let { (hit, l) ->
            if (hit) state.enemy.drops.rollFair(l, random) else emptyList<Item>() to l
        }
        var drops = drops0
        var luck = luck0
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

    /** Rearranges the same tiles. Free: the turn carries on, and the word being spelled is kept. */
    fun shuffle(state: BattleState, random: Random): BattleState {
        if (state.phase != Phase.PLAYER_TURN) return state
        val ids = state.selection.map { state.board[it].id }
        val board = state.board.shuffled(random)
        return state.copy(
            board = board,
            selection = ids.map { board.positionOf(it) },
            message = "You shuffle the letters.",
            freshlyLit = emptySet(),
        )
    }

    /** Swaps every plain tile for a fresh letter; star tiles and rooted tiles stay. Costs the turn. */
    fun newLetters(state: BattleState, random: Random, playable: (Board) -> Boolean = ANY_BOARD): BattleState {
        if (state.phase != Phase.PLAYER_TURN) return state
        return state.copy(
            board = state.board.redrawPlain(random, playable).tickHazards(),
            selection = emptyList(),
            phase = Phase.ENEMY_TURN,
            message = "You draw new letters. Star tiles stay.",
            freshlyLit = emptySet(),
            usedNewLetters = true,
        )
    }

    fun dewdropHeal(state: BattleState): Int = Items.dewdropHeal(state.heroMaxHp) + if (Charm.DEWCUP in state.charms) Charms.DEWCUP_BONUS else 0

    /** Why an item can't be used right now, or null if it can. */
    fun whyNot(state: BattleState, item: Item): String? = when {
        state.inventory[item] == 0 -> "You don't have any. Defeated enemies sometimes drop items."
        state.phase == Phase.ENEMY_TURN -> "Wait for your turn."
        state.phase != Phase.PLAYER_TURN -> "The battle is over."
        state.itemUsed -> "One item per turn. You can use another next turn."
        item == Item.DEWDROP && state.heroHp >= state.heroMaxHp -> "Wren's health is already full."
        item == Item.EMBER_VIAL && state.emberReady -> "An Ember Vial is already active for your next word."
        item == Item.LANTERN_OIL && state.board.tiles.none { it.hazard != null } -> "There are no hazards on the board."
        else -> null
    }

    fun canUse(state: BattleState, item: Item): Boolean = whyNot(state, item) == null

    /**
     * The tiles a Lantern Oil would cleanse: the hazard tiles in [targets] (up to [Items.LANTERN_TILES]), or when
     * none are given, every hazard if there are few enough, else rooted tiles first.
     */
    fun lanternTargets(state: BattleState, targets: Collection<Int>): List<Int> {
        val hazards = state.board.hazardPositions
        val picked = targets.distinct().filter { it in hazards }
        if (picked.isNotEmpty()) return picked.take(Items.LANTERN_TILES)
        return hazards.sortedBy { if (state.board[it].hazard == Hazard.ROOTED) 0 else 1 }.take(Items.LANTERN_TILES)
    }

    /** Whether a Lantern Oil needs the player to pick tiles (there are more hazards than it can cleanse). */
    fun lanternNeedsPick(state: BattleState): Boolean = state.board.hazardPositions.size > Items.LANTERN_TILES

    /** Uses an item. It doesn't end the turn, but it's the only item this turn. [targets] are Lantern Oil's tiles. */
    fun useItem(state: BattleState, item: Item, targets: Collection<Int> = emptyList()): BattleState {
        if (!canUse(state, item)) return state
        val spent = state.copy(inventory = state.inventory.remove(item), itemUsed = true, spent = state.spent + item)
        return when (item) {
            Item.DEWDROP -> {
                val healed = minOf(dewdropHeal(state), state.heroMaxHp - state.heroHp)
                val id = state.eventCounter + 1
                spent.copy(heroHp = state.heroHp + healed, heroHit = Hit(id, healed, HitKind.HEAL), eventCounter = id, message = "A Dewdrop restores $healed HP.")
            }
            Item.EMBER_VIAL -> spent.copy(emberReady = true, message = "Embers gather. Your next word deals +${Items.EMBER_BOOST_PCT}% damage.")
            Item.LANTERN_OIL -> {
                val chosen = lanternTargets(state, targets)
                spent.copy(
                    board = state.board.clearHazards(chosen),
                    message = "Lantern Oil cleanses ${chosen.size} tile${if (chosen.size == 1) "" else "s"}.",
                )
            }
        }
    }

    // ---- Enemy turn -----------------------------------------------------------------------

    fun enemyTurn(state: BattleState, random: Random): BattleState {
        if (state.phase != Phase.ENEMY_TURN) return state
        val name = state.enemy.name
        val move = state.nextMove
        var board = state.board
        var rawHits: List<Int> = emptyList()
        var enemyHeal = 0
        var brace = state.brace
        var targets: List<Int> = emptyList()
        val action: String

        fun place(tiles: Int, hazard: Hazard, turns: Int = Board.HAZARD_TURNS) {
            targets = pickTargets(board, tiles, random)
            board = board.withHazard(targets, hazard, turns)
        }

        when (move) {
            is EnemyMove.Strike -> { rawHits = listOf(random.nextInt(move.min, move.max + 1)); action = "strikes" }
            is EnemyMove.Flurry -> { rawHits = List(move.hits) { random.nextInt(move.min, move.max + 1) }; action = "lashes out ${move.hits} times" }
            is EnemyMove.Hollow -> { place(move.tiles, Hazard.HOLLOWED); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "hollows ${targets.size} tiles" }
            is EnemyMove.Root -> { place(move.tiles, Hazard.ROOTED, move.turns); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "roots ${targets.size} tiles" }
            is EnemyMove.Drift -> { place(move.tiles, Hazard.DRIFTING); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "sets ${targets.size} tiles adrift" }
            is EnemyMove.Shroud -> { place(move.tiles, Hazard.SHROUDED); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "shrouds ${targets.size} tiles" }
            is EnemyMove.Thorn -> { place(move.tiles, Hazard.THORNED); rawHits = listOfNotNull(move.damage.takeIf { it > 0 }); action = "grows thorns on ${targets.size} tiles" }
            is EnemyMove.Brace -> { brace = move.amount; action = "braces" }
            is EnemyMove.Siphon -> {
                rawHits = listOf(move.amount)
                enemyHeal = minOf(move.amount, state.enemy.maxHp - state.enemyHp)
                action = "siphons"
            }
        }

        val thimble = if (Charm.THIMBLE in state.charms) 1 else 0
        val hits = rawHits.map { maxOf(1, it - thimble - state.guard) }
        val incoming = if (state.invincible) 0 else hits.sum()
        val absorbed = minOf(state.ward, incoming)
        val damage = incoming - absorbed

        val message = buildString {
            append("$name $action")
            if (damage > 0) append(" for $damage")
            if (absorbed > 0) append(" ($absorbed warded)")
            if (move is EnemyMove.Brace) append(". Your next word deals ${move.amount} less")
            if (enemyHeal > 0) append(" and heals $enemyHeal")
            append(".")
        }

        var counter = state.eventCounter
        val heroHit = when {
            damage > 0 -> Hit(++counter, damage, HitKind.DAMAGE)
            absorbed > 0 -> Hit(++counter, absorbed, HitKind.WARD)
            else -> state.heroHit
        }
        val enemyHit = if (enemyHeal > 0) Hit(++counter, enemyHeal, HitKind.HEAL) else state.enemyHit
        val heroHp = maxOf(0, state.heroHp - damage)
        val defeated = heroHp == 0
        val event = EnemyEvent(++counter, move, hits, damage, absorbed, targets, enemyHeal)

        return state.copy(
            heroHp = heroHp,
            enemyHp = state.enemyHp + enemyHeal,
            board = if (defeated) board else board.drift(random),
            brace = brace,
            ward = state.ward - absorbed,
            moveIndex = if (state.forcedMove != null) state.moveIndex else state.moveIndex + 1,
            forcedMove = null,
            phase = if (defeated) Phase.DEFEAT else Phase.PLAYER_TURN,
            turn = if (defeated) state.turn else state.turn + 1,
            itemUsed = false,
            message = message,
            heroHit = heroHit,
            enemyHit = enemyHit,
            damageTaken = state.damageTaken + damage,
            lastEnemy = event,
            eventCounter = counter,
        )
    }

    /** Random tiles with no hazard yet. Plain tiles are picked before star tiles, so stars are spared when possible. */
    internal fun pickTargets(board: Board, count: Int, random: Random): List<Int> {
        val (plain, starred) = board.tiles.indices.filter { board[it].hazard == null }.partition { !board[it].lit }
        return (plain.shuffled(random) + starred.shuffled(random)).take(count)
    }
}
