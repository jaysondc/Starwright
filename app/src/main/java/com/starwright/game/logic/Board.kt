package com.starwright.game.logic

import kotlin.random.Random

/**
 * Bad tile states that enemies place. Most fade after a few of your turns (the number on the tile),
 * and all of them end when the battle ends.
 */
enum class Hazard(val label: String, val effect: String, val endsWhen: String) {
    HOLLOWED("Hollowed", "Worth 0 power and contributes nothing to forging.", "Fades, or ends when used, replaced, or purified."),
    ROOTED("Rooted", "The tile can't be selected.", "Fades, or ends when replaced or purified."),
    DRIFTING("Drifting", "Worth 0 power. Changes to a less common letter each turn.", "Fades, or ends when used, replaced, or purified."),
    THORNED("Thorned", "Using it costs ${Board.THORN_PCT}% of Wren’s max HP.", "Fades, or ends when used, replaced, or purified."),
    BLIGHTED("Blighted", "Using it costs ${Board.THORN_PCT}% of Wren’s max HP. Each unspent tile can infect one plain neighbor per turn.", "Copies share the original countdown. Spending or purifying a tile stops it spreading."),
    SHADOWED("Shadowed", "This tile and its four neighbors give no power, length, or celestial effects.", "Fades, or ends when the shadow is used, replaced, or purified."),
    LURING("Luring", "Costs ${Board.LURE_PCT}% of max HP at first, doubling each turn. Bursts at its final cost if unused.", "Bursts at expiry, or ends when used, replaced, or purified."),
    RIMED("Rimed", "Using it shatters and replaces every unused tile touching it.", "Fades, or ends when used, replaced, or purified."),
    SMOULDERING("Smouldering", "Zero power. Each enemy turn the coal burns through the letter below, even a celestial. At the bottom it inflicts ${Board.COAL_SCORCH} Scorch.", "Spend or cleanse the coal to stop it."),
    FROZEN("Frozen", "Locked for up to ${Board.FREEZE_TURNS} turns. Spend a neighboring tile to thaw it.", "Fades, or ends when a neighbor is used, the tile is shattered, or it is purified."),
    HEXED("Hexed", "Keeps its power. Using it hexes Wren: ${Enemies.HEX_PCT}% of her max HP comes due ${Enemies.HEX_DELAY} turns later.", "Fades slowly, or ends when used, replaced, or purified. Purifying Wren lifts a hex she already carries."),
    WILTED("Wilted", "Worth 0 power, though it still counts as a plain letter for forging. After one turn’s grace it spreads to a plain neighbor each turn.", "Copies share the countdown and wait a turn of their own. Spend or purify a tile to stop it spreading."),
    WILDFIRE("Wildfire", "Zero power. Burns down one letter each enemy turn. A celestial tile holds it for a turn and goes out. At the bottom it hollows the row and inflicts ${Board.COAL_SCORCH} Scorch.", "Spend it to put it out. Oil and companions can’t cleanse it. Halo or New letters can.");

    /** Fires that burn down their column. */
    val coal: Boolean get() = this == SMOULDERING || this == WILDFIRE
}

/** The tiles a word changes without using them: stars that shadows put out, tiles that shattering rime hollows, stars that thaw. */
data class Reach(val goingOut: Set<Int> = emptySet(), val shattering: Set<Int> = emptySet(), val thawing: Set<Int> = emptySet())

data class Tile(
    val id: Long,
    val letter: Char,
    val star: StarKind? = null,
    val hazard: Hazard? = null,
    /** How many of your turns its hazard has left; it fades when this runs out. */
    val hazardTurns: Int = 0,
    val suppressed: Boolean = false,
    val glow: Boolean = false,
    val resistant: Boolean = false,
    // Derived on read, never carried into a different square.
    val glowBonus: Int = 0,
    /** A wilted tile in its turn of grace: it won't spread yet. */
    val budding: Boolean = false,
) {
    val lit: Boolean get() = star != null

    /** The celestial tile whose bonus and effect it gives right now: none while it's frozen. */
    val shining: StarKind? get() = star.takeIf { !drained && hazard != Hazard.FROZEN }

    /** Hollow, Drift, Wilt, fire and Shadow erase the tile’s attack contribution. */
    val drained: Boolean get() = shadowed || hazard == Hazard.HOLLOWED || hazard?.coal == true ||
        hazard == Hazard.DRIFTING || hazard == Hazard.WILTED
    val shadowed: Boolean get() = suppressed || hazard == Hazard.SHADOWED
    val forgingWeight: Int get() = when {
        shadowed || hazard == Hazard.HOLLOWED || hazard?.coal == true -> 0
        hazard == Hazard.DRIFTING || hazard == Hazard.WILTED -> 4
        else -> 4 + Letters.forgeWeight(letter)
    }

    val power: Int
        get() = if (drained || shining == StarKind.AURORA) 0 else Letters.power(letter) + glowBonus

    val selectable: Boolean get() = hazard != Hazard.ROOTED && hazard != Hazard.FROZEN

    /** Oil, salt and companions can't lift a sealed hazard or a wildfire. */
    val sealed: Boolean get() = resistant || hazard == Hazard.WILDFIRE

    fun cleansed(): Tile = copy(hazard = null, hazardTurns = 0, resistant = false, budding = false)
}

/**
 * The board's layout and the letter rules that keep it playable. 4 × 4 is the standard board, and every enemy is
 * balanced for it (docs/EXPANSION.md §3). 5 × 4 is the roomier option: the same enemies with four more letters, so it
 * plays easier.
 */
enum class BoardShape(
    val columns: Int,
    val rows: Int,
    val label: String,
    /** A new board holds at least this many vowels… */
    val minVowels: Int,
    /** …and at most this many. */
    val maxVowels: Int,
    /** At most this many copies of one vowel. */
    val maxSameVowel: Int,
    /** Babble takes vowels away from a board with at least this many, and adds them to one with fewer. */
    val babbleVowels: Int,
) {
    // Two of a vowel at most: on 16 tiles, a spread of different vowels spells about a quarter more words.
    SQUARE(columns = 4, rows = 4, label = "4 × 4", minVowels = 5, maxVowels = 6, maxSameVowel = 2, babbleVowels = 6),
    WIDE(columns = 5, rows = 4, label = "5 × 4", minVowels = 6, maxVowels = 9, maxSameVowel = 3, babbleVowels = 7);

    val size: Int get() = columns * rows

    companion object {
        val DEFAULT = SQUARE

        fun ofSize(tiles: Int): BoardShape? = entries.firstOrNull { it.size == tiles }
    }
}

/** The letter grid ([BoardShape]: 4 × 4 or 5 × 4). Positions run left to right, top to bottom. */
data class Board(val tiles: List<Tile>, val nextId: Long) {

    /** Read from the number of tiles. */
    val shape: BoardShape = requireNotNull(BoardShape.ofSize(tiles.size)) { "No board has ${tiles.size} tiles" }
    val columns: Int get() = shape.columns
    val rows: Int get() = shape.rows
    val size: Int get() = tiles.size

    operator fun get(position: Int): Tile {
        val tile = tiles[position]
        val adjacent = neighbors(position)
        val dim = tile.shadowed || adjacent.any { tiles[it].hazard == Hazard.SHADOWED }
        val bonus = if (!dim && !tile.drained && adjacent.any { tiles[it].glow }) 1 else 0
        return if (!dim && bonus == 0) tile else tile.copy(suppressed = tile.suppressed || dim, glowBonus = bonus)
    }

    /** Resolve contact effects first. Each fresh tile enters above the survivors in its own column. */
    fun settleColumns(used: Collection<Int>): Board {
        val result = tiles.toMutableList()
        for (column in 0 until columns) {
            val cells = column until size step columns
            val source = cells.filter { it in used } + cells.filter { it !in used }
            cells.forEachIndexed { row, dest ->
                val tile = tiles[source[row]]
                result[dest] = if (tile.hazard?.coal == true) tile.copy(hazardTurns = coalTurns(dest)) else tile
            }
        }
        return copy(tiles = result)
    }

    fun spell(positions: List<Int>): String = positions.joinToString("") { Letters.spelling(tiles[it].letter) }

    val vowelCount: Int get() = tiles.count { Letters.isVowel(it.letter) }

    /**
     * Replaces the tiles at [positions] with fresh letters, with the given [stars] where [forgeSquares] puts them.
     * If the result fails [playable], the new letters are drawn again (a few times at most).
     */
    fun refill(positions: Collection<Int>, random: Random, stars: List<StarKind> = emptyList(), playable: (Board) -> Boolean = { true }, randomForge: Boolean = false, shatter: Set<Int> = emptySet()): Board {
        val forgeOrder = if (randomForge && stars.isNotEmpty()) positions.shuffled(random) else positions
        val starSlots = forgeSquares(forgeOrder, stars)
        val replaced = positions.toSet() + shatter
        var board = refillOnce(replaced, random, starSlots)
        var tries = 1
        while (!playable(board) && tries < PLAYABLE_TRIES) {
            board = refillOnce(replaced, random, starSlots)
            tries++
        }
        return board
    }

    private fun refillOnce(positions: Collection<Int>, random: Random, starSlots: Map<Int, StarKind>): Board {
        if (positions.isEmpty()) return this
        val replace = positions.toSet()
        val slots: MutableList<Tile?> = tiles.mapIndexed { i, t -> if (i in replace) null else t }.toMutableList()
        var id = nextId
        val order = replace.shuffled(random)
        for (position in order) {
            val letter = drawBalanced(slots.filterNotNull(), random, shape)
            slots[position] = Tile(id = id++, letter = letter, star = starSlots[position])
        }
        return Board(slots.map { it!! }, id)
    }

    /**
     * This board in another [shape]: its celestial tiles come along (hazards don't), placed at random, and the rest are
     * fresh letters. The same board if it's already that shape.
     */
    fun reshaped(shape: BoardShape, random: Random, playable: (Board) -> Boolean = { true }): Board {
        if (shape == this.shape) return this
        val stars = tiles.filter { it.lit }.take(shape.size).map { it.cleansed() }
        val slots = stars + List(shape.size - stars.size) { Tile(id = -1, letter = 'E') }
        return Board(slots, nextId).refill((stars.size until shape.size).toList(), random, playable = playable).shuffled(random)
    }

    /** Moves the same tiles to new places. Only for laying out a new board: casts use settleColumns. */
    private fun shuffled(random: Random): Board {
        var order = tiles.shuffled(random)
        repeat(4) { if (order == tiles) order = tiles.shuffled(random) }
        return copy(tiles = order)
    }

    /**
     * Swaps every plain tile for a fresh letter. Celestial tiles and rooted tiles stay where they are;
     * other hazard tiles that aren't stars are replaced, which also clears them.
     */
    fun redrawPlain(random: Random, playable: (Board) -> Boolean = { true }): Board =
        refill(tiles.indices.filter { !tiles[it].lit && tiles[it].hazard != Hazard.ROOTED }, random, playable = playable)

    fun positionOf(id: Long): Int = tiles.indexOfFirst { it.id == id }

    /** Puts [hazard] on the tiles at [positions] for [hazardTurns] of your turns. */
    fun withHazard(positions: Collection<Int>, hazard: Hazard, hazardTurns: Int = HAZARD_TURNS, resistant: Boolean = false): Board =
        copy(tiles = tiles.mapIndexed { i, t ->
            if (i !in positions) t else t.copy(
                hazard = hazard, resistant = resistant, budding = hazard == Hazard.WILTED,
                hazardTurns = if (hazard.coal) coalTurns(i) else hazardTurns.coerceAtLeast(1),
            )
        })

    fun clearHazards(): Board = copy(tiles = tiles.map { it.cleansed() })

    /** Cleanses just the tiles at [positions]. */
    fun clearHazards(positions: Collection<Int>): Board =
        copy(tiles = tiles.mapIndexed { i, t -> if (i in positions) t.cleansed() else t })

    /** The tiles next to [position] (up, down, left, right). */
    fun neighbors(position: Int): List<Int> {
        val row = position / columns
        val col = position % columns
        return listOfNotNull(
            (position - columns).takeIf { row > 0 },
            (position + columns).takeIf { row < rows - 1 },
            (position - 1).takeIf { col > 0 },
            (position + 1).takeIf { col < columns - 1 },
        )
    }

    /** Each surviving source can spread once. Copies join in on the next turn and inherit the countdown. */
    fun spreadBlight(random: Random): Board {
        var result = this
        val sources = tiles.indices.filter { tiles[it].hazard == Hazard.BLIGHTED && tiles[it].hazardTurns > 1 }.shuffled(random)
        for (source in sources) {
            val target = neighbors(source).filter { result.tiles[it].hazard == null && !result.tiles[it].lit }
                .randomOrNull(random) ?: continue
            result = result.withHazard(listOf(target), Hazard.BLIGHTED, tiles[source].hazardTurns)
        }
        return result
    }

    /**
     * Wilt waits out its turn of grace, then each source spreads to one plain neighbor a turn. Copies inherit the
     * countdown and wait a turn themselves.
     */
    fun spreadWilt(random: Random): Board {
        val sources = tiles.indices.filter { tiles[it].hazard == Hazard.WILTED && !tiles[it].budding && tiles[it].hazardTurns > 1 }.shuffled(random)
        var result = copy(tiles = tiles.map { if (it.budding) it.copy(budding = false) else it })
        for (source in sources) {
            val target = neighbors(source).filter { result.tiles[it].hazard == null && !result.tiles[it].lit }
                .randomOrNull(random) ?: continue
            result = result.withHazard(listOf(target), Hazard.WILTED, tiles[source].hazardTurns)
        }
        return result
    }

    /** What using the tiles at [used] does to the tiles around them; with none used, what the end of the turn does. */
    fun reach(used: Collection<Int>): Reach {
        val rest = tiles.indices.filter { it !in used }
        val rime = used.filter { tiles[it].hazard == Hazard.RIMED }
        return Reach(
            goingOut = rest.filter { p -> tiles[p].hazard != Hazard.SHADOWED && neighbors(p).any { it !in used && tiles[it].hazard == Hazard.SHADOWED } }.toSet(),
            shattering = rest.filter { p -> neighbors(p).any { it in rime } }.toSet(),
            thawing = rest.filter { p -> tiles[p].hazard == Hazard.FROZEN && neighbors(p).any { it in used } }.toSet(),
        )
    }

    val cleanable: List<Int> get() = hazardPositions.filterNot { tiles[it].sealed }

    fun withGlow(position: Int): Board =
        copy(tiles = tiles.mapIndexed { i, tile -> if (i == position) tile.copy(glow = true) else tile })

    val hazardPositions: List<Int> get() = tiles.indices.filter { tiles[it].hazard != null }

    /** Changes the celestial kind without changing existing hazards. */
    fun withStar(position: Int, kind: StarKind?): Board = copy(tiles = tiles.mapIndexed { i, t ->
        when {
            i != position -> t
            else -> t.copy(star = kind)
        }
    })

    /** Kept for tests and debug tools: makes a tile lit. */
    fun light(position: Int): Board = withStar(position, StarKind.STAR)

    fun withLetter(position: Int, letter: Char): Board =
        copy(tiles = tiles.mapIndexed { i, t -> if (i == position) t.copy(letter = letter) else t })

    private fun coalTurns(p: Int) = (rows - 1 - p / columns).coerceAtLeast(1)

    /** Read sources before writing destinations so adjoining coals advance exactly once. */
    fun advanceCoals(): Pair<Board, Int> {
        val sources = tiles.indices.filter { tiles[it].hazard?.coal == true }
        if (sources.isEmpty()) return this to 0
        val next = tiles.toMutableList()
        fun hollow(p: Int) {
            next[p] = tiles[p].copy(star = null, hazard = Hazard.HOLLOWED, hazardTurns = HAZARD_TURNS, resistant = false, budding = false)
        }
        // A celestial tile holds a wildfire back for a turn: the star is spent and the fire stays where it is.
        val (held, falling) = sources.partition { p ->
            tiles[p].hazard == Hazard.WILDFIRE && p + columns < size && tiles[p + columns].lit
        }
        falling.forEach(::hollow)
        held.forEach { next[it + columns] = tiles[it + columns].copy(star = null) }
        var scorch = 0
        for (p in falling) {
            val below = p + columns
            if (below >= size - columns) {
                if (below < size) hollow(below)
                // A wildfire takes the plain letters of the bottom row with it.
                if (tiles[p].hazard == Hazard.WILDFIRE) (size - columns until size)
                    .filter { next[it].hazard == null && !next[it].lit }.forEach(::hollow)
                scorch += COAL_SCORCH
            } else {
                next[below] = tiles[below].copy(star = null, hazard = tiles[p].hazard, budding = false,
                    hazardTurns = coalTurns(below), resistant = tiles[p].resistant)
            }
        }
        return copy(tiles = next) to scorch
    }

    /** Surviving letters immediately below a coal after used and shattered tiles fall away. */
    fun smokeTargets(removed: Collection<Int>): Set<Int> = buildSet {
        for (p in tiles.indices) {
            if (tiles[p].hazard?.coal != true || p in removed) continue
            ((p + columns) until tiles.size step columns).firstOrNull { it !in removed }?.let { add(it) }
        }
    }

    /**
     * Counts every hazard down after the player's turn; one that reaches 0 fades from its tile. A turn Wren loses
     * [holdLures], since she had no chance to answer them.
     */
    fun tickHazards(holdLures: Boolean = false): Board = copy(tiles = tiles.map { t ->
        when {
            t.hazard == null || t.hazard.coal || (holdLures && t.hazard == Hazard.LURING) -> t
            t.hazardTurns <= 1 -> t.cleansed()
            else -> t.copy(hazardTurns = t.hazardTurns - 1)
        }
    })

    /** Warp to a less common letter, preserving vowel/consonant balance. */
    fun drift(random: Random): Board = copy(tiles = tiles.map { tile ->
        if (tile.hazard != Hazard.DRIFTING) tile
        else {
            val pool = if (Letters.isVowel(tile.letter)) "IUO" else "BFGJKMPQVWXYZ"
            tile.copy(letter = pool.filter { it != tile.letter }.random(random))
        }
    })

    /** One draw per plain tile, with no ongoing effect or forced vowel swap. */
    fun jumble(count: Int, random: Random): Pair<Board, List<Int>> {
        val targets = tiles.indices.filter { tiles[it].star == null && tiles[it].hazard == null }
            .shuffled(random).take(count)
        var board = this
        for (p in targets) {
            val others = board.tiles.filterIndexed { index, _ -> index != p }
            var letter = drawBalanced(others, random, shape)
            if (letter == board[p].letter) {
                val pool = if (Letters.isVowel(letter)) "AEIOU" else "LNSTR"
                letter = pool.filter { it != board[p].letter }.random(random)
            }
            board = board.withLetter(p, letter)
        }
        return board to targets
    }

    /**
     * Babble: turns up to [count] plain tiles (no star, no hazard) from vowels into consonants, or from consonants
     * into vowels when the board has fewer than its shape's [BoardShape.babbleVowels]. Rare letters are never drawn.
     * Returns the board and the tiles changed.
     */
    fun babble(count: Int, random: Random): Pair<Board, List<Int>> {
        val toConsonants = vowelCount >= shape.babbleVowels
        val picked = tiles.indices
            .filter { tiles[it].star == null && tiles[it].hazard == null && Letters.isVowel(tiles[it].letter) == toConsonants }
            .shuffled(random).take(count)
        var board = this
        for (p in picked) {
            var letter = Letters.draw(random, vowel = !toConsonants)
            repeat(8) { if (letter in RARE) letter = Letters.draw(random, vowel = !toConsonants) }
            board = board.withLetter(p, letter)
        }
        return board to picked
    }

    /** Saved form: two characters per tile, the letter and its star (`-` for none). Hazards aren't saved. */
    fun encode(): String = tiles.joinToString("") { t -> "${t.letter}${t.star?.let { STAR_CODES[it] } ?: '-'}" }

    companion object {
        /** The standard board's size (4 × 4). */
        const val SIZE = 16
        const val MAX_SAME_CONSONANT = 2
        const val MAX_RARE = 2
        const val THORN_PCT = 4
        const val FREEZE_TURNS = 6
        const val COAL_SCORCH = 8
        /** How many of your turns a hazard lasts unless its move says otherwise (roots set their own). */
        const val HAZARD_TURNS = 3
        /** A hex waits several rounds for its letter to be used. */
        const val HEX_TURNS = 5
        /** Long enough for a wilt to spread twice after its turn of grace. */
        const val WILT_TURNS = 4
        const val LURE_PCT = 4
        /** How many draws a board gets to become playable before the last one is accepted anyway. */
        const val PLAYABLE_TRIES = 6
        private val RARE = setOf('Q', 'Z', 'X', 'J')
        /** Each kind's letter in saves. The letters come from the kinds' first names (Lit, Moonlit, Tidal…): never change them. */
        internal val STAR_CODES = mapOf(
            StarKind.AURORA to 'A',
            StarKind.STAR to 'L', StarKind.HALO to 'M', StarKind.MOON to 'T', StarKind.METEOR to 'C',
            StarKind.FLARE to 'K', StarKind.COMET to 'F', StarKind.NEBULA to 'D',
        )

        /**
         * Where a word's forged [stars] land: the first on the square of its last letter, the next on the letter before
         * it, and so on back. [used] is the word's squares in spelling order.
         */
        fun forgeSquares(used: Collection<Int>, stars: List<StarKind>): Map<Int, StarKind> = used.toList().asReversed().zip(stars).toMap()

        internal fun starOf(code: Char): StarKind? = STAR_CODES.entries.firstOrNull { it.value == code }?.key

        fun decode(text: String?): Board? {
            if (text == null) return null
            // Older saves (5 × 4 only): one character per tile, lowercase = lit.
            if (text.length == BoardShape.WIDE.size && text.all { it.uppercaseChar() in 'A'..'Z' }) {
                return Board(text.mapIndexed { i, c -> Tile(i.toLong(), c.uppercaseChar(), if (c.isLowerCase()) StarKind.STAR else null) }, text.length.toLong())
            }
            val size = BoardShape.ofSize(text.length / 2)?.size?.takeIf { text.length % 2 == 0 } ?: return null
            val tiles = (0 until size).map { i ->
                val letter = text[i * 2]
                if (letter !in 'A'..'Z') return null
                val star = starOf(text[i * 2 + 1])
                Tile(i.toLong(), letter, star)
            }
            return Board(tiles, size.toLong())
        }

        /** Builds a board from 16 or 20 letters (Q for Qu), which sets its shape; used by the debug tools. */
        fun fromLetters(letters: String): Board? {
            val clean = letters.uppercase().filter { it in 'A'..'Z' }
            if (BoardShape.ofSize(clean.length) == null) return null
            return Board(clean.mapIndexed { i, c -> Tile(i.toLong(), c) }, clean.length.toLong())
        }

        fun generate(random: Random, shape: BoardShape = BoardShape.DEFAULT, playable: (Board) -> Boolean = { true }): Board {
            val placeholder = Board(List(shape.size) { Tile(id = -1, letter = 'E') }, nextId = 0)
            return placeholder.refill((0 until shape.size).toList(), random, playable = playable)
        }

        /** Draws the next letter for a board of [shape], given the tiles already on it. */
        internal fun drawBalanced(existing: List<Tile>, random: Random, shape: BoardShape = BoardShape.DEFAULT): Char {
            val vowels = existing.count { Letters.isVowel(it.letter) }
            val remainingSlots = shape.size - existing.size
            val vowelsNeeded = shape.minVowels - vowels
            val forceVowel: Boolean? = when {
                vowelsNeeded >= remainingSlots -> true
                vowels >= shape.maxVowels -> false
                else -> null
            }
            val rareCount = existing.count { it.letter in RARE }
            var letter = Letters.draw(random, forceVowel)
            repeat(12) {
                val same = existing.count { it.letter == letter }
                val cap = if (Letters.isVowel(letter)) shape.maxSameVowel else MAX_SAME_CONSONANT
                val tooMany = same >= cap
                // At most one of each rare letter, and at most two rare letters on the board.
                val tooRare = letter in RARE && (rareCount >= MAX_RARE || same >= 1)
                if (!tooMany && !tooRare) return letter
                letter = Letters.draw(random, forceVowel)
            }
            return letter
        }
    }
}
