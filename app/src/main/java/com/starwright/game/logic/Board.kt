package com.starwright.game.logic

import kotlin.random.Random

/**
 * Bad tile states that enemies place. Most fade after a few of your turns (the number on the tile),
 * and all of them end when the battle ends.
 */
enum class Hazard(val label: String, val effect: String, val endsWhen: String) {
    HOLLOWED("Hollowed", "The tile is worth 0 power.", "Fades after its countdown, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    ROOTED("Rooted", "The tile can't be selected.", "Fades after its countdown. Lantern Oil or New letters clears it early."),
    DRIFTING("Drifting", "Its letter changes at the start of each of your turns.", "Fades after its countdown, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    THORNED("Thorned", "Using it in a word costs Wren ${Board.THORN_DAMAGE} HP.", "Fades after its countdown, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    BLIGHTED("Blighted", "Worth 0 power. At the end of your turn, the blight spreads to a plain tile next to it.", "Fades after its countdown (a spread tile fades with the one it came from), or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    SHADOWED("Shadowed", "Suppresses this and adjacent celestial tiles while the shadow remains.", "Use or replace the shadow, cleanse it, or finish the battle."),
    LURING("Luring", "Using it costs Wren HP, twice as much each turn. Left unused, it bursts for its last price.", "Bursts when its countdown ends, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    RIMED("Rimed", "When used, it shatters and hollows the tiles touching it that aren't in the word.", "Fades after its countdown, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    FROZEN("Frozen", "Lands on a celestial tile, which gives no bonus until it thaws. Using a tile touching it thaws it.", "Fades after its countdown, or ends when a tile touching it is used, or with Lantern Oil."),
}

/** The tiles a word changes without using them: stars that shadows put out, tiles that shattering rime hollows, stars that thaw. */
data class Reach(val goingOut: Set<Int> = emptySet(), val hollowing: Set<Int> = emptySet(), val thawing: Set<Int> = emptySet())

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
) {
    val lit: Boolean get() = star != null

    /** The celestial tile whose bonus and effect it gives right now: none while it's frozen. */
    val shining: StarKind? get() = star.takeIf { !suppressed && hazard != Hazard.FROZEN }

    /** Hollowed and blighted tiles are worth nothing. */
    val drained: Boolean get() = hazard == Hazard.HOLLOWED || hazard == Hazard.BLIGHTED

    val power: Int
        get() = if (drained) 0 else Letters.power(letter) + glowBonus + (shining?.bonus ?: 0)

    val selectable: Boolean get() = hazard != Hazard.ROOTED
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
        if (!tile.lit && tiles.none { it.glow }) return tile
        val adjacent = neighbors(position)
        val dim = tile.lit && (tile.hazard == Hazard.SHADOWED || adjacent.any { tiles[it].hazard == Hazard.SHADOWED })
        val bonus = if (!tile.drained && adjacent.any { tiles[it].glow }) 1 else 0
        return if (!dim && bonus == 0) tile else tile.copy(suppressed = tile.suppressed || dim, glowBonus = bonus)
    }

    /** Resolve contact effects first. Each fresh tile enters above the survivors in its own column. */
    fun settleColumns(used: Collection<Int>): Board {
        val result = tiles.toMutableList()
        for (column in 0 until columns) {
            val cells = column until size step columns
            val source = cells.filter { it in used } + cells.filter { it !in used }
            cells.forEachIndexed { row, dest -> result[dest] = tiles[source[row]] }
        }
        return copy(tiles = result)
    }

    fun spell(positions: List<Int>): String = positions.joinToString("") { Letters.spelling(tiles[it].letter) }

    val vowelCount: Int get() = tiles.count { Letters.isVowel(it.letter) }

    /**
     * Replaces the tiles at [positions] with fresh letters, with the given [stars] where [forgeSquares] puts them.
     * If the result fails [playable], the new letters are drawn again (a few times at most).
     */
    fun refill(positions: Collection<Int>, random: Random, stars: List<StarKind> = emptyList(), playable: (Board) -> Boolean = { true }): Board {
        var board = refillOnce(positions, random, stars)
        var tries = 1
        while (!playable(board) && tries < PLAYABLE_TRIES) {
            board = refillOnce(positions, random, stars)
            tries++
        }
        return board
    }

    private fun refillOnce(positions: Collection<Int>, random: Random, stars: List<StarKind>): Board {
        if (positions.isEmpty()) return this
        val replace = positions.toSet()
        val slots: MutableList<Tile?> = tiles.mapIndexed { i, t -> if (i in replace) null else t }.toMutableList()
        var id = nextId
        val order = replace.shuffled(random)
        val starSlots = forgeSquares(positions, stars)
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
        val stars = tiles.filter { it.lit }.take(shape.size).map { it.copy(hazard = null, hazardTurns = 0, resistant = false) }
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
        copy(tiles = tiles.mapIndexed { i, t -> if (i in positions) t.copy(hazard = hazard, resistant = resistant, hazardTurns = hazardTurns.coerceAtLeast(1)) else t })

    fun clearHazards(): Board = copy(tiles = tiles.map { it.copy(hazard = null, hazardTurns = 0, resistant = false) })

    /** Cleanses just the tiles at [positions]. */
    fun clearHazards(positions: Collection<Int>): Board =
        copy(tiles = tiles.mapIndexed { i, t -> if (i in positions) t.copy(hazard = null, hazardTurns = 0, resistant = false) else t })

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

    /**
     * The blight spreads: one blighted tile infects one plain neighbor (no hazard, no star). The new tile keeps the
     * countdown of the one it came from, so a patch fades together. At most one new tile per turn. Returns the board
     * and the tile infected, if any.
     */
    fun spreadBlight(random: Random): Pair<Board, Int?> {
        val sources = tiles.indices.filter { tiles[it].hazard == Hazard.BLIGHTED }.shuffled(random)
        for (s in sources) {
            val target = neighbors(s).filter { tiles[it].hazard == null && !tiles[it].lit }.randomOrNull(random) ?: continue
            return withHazard(listOf(target), Hazard.BLIGHTED, tiles[s].hazardTurns) to target
        }
        return this to null
    }

    /** What using the tiles at [used] does to the tiles around them; with none used, what the end of the turn does. */
    fun reach(used: Collection<Int>): Reach {
        val rest = tiles.indices.filter { it !in used }
        val rime = used.filter { tiles[it].hazard == Hazard.RIMED }
        return Reach(
            goingOut = rest.filter { p -> tiles[p].lit && neighbors(p).any { it !in used && tiles[it].hazard == Hazard.SHADOWED } }.toSet(),
            hollowing = rest.filter { p -> tiles[p].hazard == null && neighbors(p).any { it in rime } }.toSet(),
            thawing = rest.filter { p -> tiles[p].hazard == Hazard.FROZEN && neighbors(p).any { it in used } }.toSet(),
        )
    }

    val cleanable: List<Int> get() = hazardPositions.filterNot { tiles[it].resistant }

    fun withGlow(position: Int): Board =
        copy(tiles = tiles.mapIndexed { i, tile -> if (i == position) tile.copy(glow = true) else tile })

    val hazardPositions: List<Int> get() = tiles.indices.filter { tiles[it].hazard != null }

    /** Makes the tile at [position] a [kind] tile, or a plain one; with no star left there's nothing to keep frozen. */
    fun withStar(position: Int, kind: StarKind?): Board = copy(tiles = tiles.mapIndexed { i, t ->
        when {
            i != position -> t
            kind == null && t.hazard == Hazard.FROZEN -> t.copy(star = null, hazard = null, hazardTurns = 0, resistant = false)
            else -> t.copy(star = kind)
        }
    })

    /** Kept for tests and debug tools: makes a tile lit. */
    fun light(position: Int): Board = withStar(position, StarKind.STAR)

    fun withLetter(position: Int, letter: Char): Board =
        copy(tiles = tiles.mapIndexed { i, t -> if (i == position) t.copy(letter = letter) else t })

    /** Counts every hazard down after the player's turn; one that reaches 0 fades from its tile. */
    fun tickHazards(): Board = copy(tiles = tiles.map { t ->
        when {
            t.hazard == null || t.hazard == Hazard.SHADOWED -> t
            t.hazardTurns <= 1 -> t.copy(hazard = null, hazardTurns = 0, resistant = false)
            else -> t.copy(hazardTurns = t.hazardTurns - 1)
        }
    })

    /** Gives every drifting tile a new letter of the same kind (vowel stays vowel). */
    fun drift(random: Random): Board = copy(tiles = tiles.map { t ->
        if (t.hazard != Hazard.DRIFTING) t
        else {
            var next = Letters.draw(random, vowel = Letters.isVowel(t.letter))
            repeat(4) { if (next == t.letter) next = Letters.draw(random, vowel = Letters.isVowel(t.letter)) }
            t.copy(letter = next)
        }
    })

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
        const val THORN_DAMAGE = 2
        /** How many of your turns a hazard lasts unless its move says otherwise (roots set their own). */
        const val HAZARD_TURNS = 3
        /** What a fresh luring tile costs in Act I; one more each act (see [BattleEngine.lureCost]). */
        const val LURE_COST = 2
        /** How many draws a board gets to become playable before the last one is accepted anyway. */
        const val PLAYABLE_TRIES = 6
        private val RARE = setOf('Q', 'Z', 'X', 'J')
        /** Each kind's letter in saves. The letters come from the kinds' first names (Lit, Moonlit, Tidal…): never change them. */
        internal val STAR_CODES = mapOf(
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
