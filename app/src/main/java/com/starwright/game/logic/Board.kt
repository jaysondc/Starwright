package com.starwright.game.logic

import kotlin.random.Random

/**
 * Bad tile states that enemies place. Each one fades after a few of your turns (the number on the tile),
 * and all of them end when the battle ends.
 */
enum class Hazard(val label: String, val effect: String, val endsWhen: String) {
    HOLLOWED("Hollowed", "The tile is worth 0 power.", "Fades after its countdown, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    ROOTED("Rooted", "The tile can't be selected.", "Fades after its countdown, or Lantern Oil."),
    DRIFTING("Drifting", "Its letter changes at the start of each of your turns.", "Fades after its countdown, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    SHROUDED("Shrouded", "The letter is hidden until you select the tile.", "Fades after its countdown, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    THORNED("Thorned", "Using it in a word costs Wren ${Board.THORN_DAMAGE} HP.", "Fades after its countdown, or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    BLIGHTED("Blighted", "Worth 0 power. At the end of your turn, the blight spreads to a plain tile next to it.", "Fades after its countdown (a spread tile fades with the one it came from), or ends when the tile is used, replaced or cleansed with Lantern Oil."),
    TETHERED("Tethered", "Tied to a partner tile: a word can use it only if it uses the partner too.", "Fades after its countdown, or ends when either tile is used, replaced or cleansed with Lantern Oil."),
}

data class Tile(
    val id: Long,
    val letter: Char,
    val star: StarKind? = null,
    val hazard: Hazard? = null,
    /** How many of your turns its hazard has left; it fades when this runs out. */
    val hazardTurns: Int = 0,
    /** A tethered tile's partner (its id), or -1. */
    val link: Long = -1,
) {
    val lit: Boolean get() = star != null

    /** Hollowed and blighted tiles are worth nothing. */
    val drained: Boolean get() = hazard == Hazard.HOLLOWED || hazard == Hazard.BLIGHTED

    val power: Int
        get() = if (drained) 0 else Letters.power(letter) + (star?.bonus ?: 0)

    val selectable: Boolean get() = hazard != Hazard.ROOTED
}

/** The 5 × 4 letter grid. Positions run left to right, top to bottom. */
data class Board(val tiles: List<Tile>, val nextId: Long) {

    init {
        require(tiles.size == SIZE) { "Board needs $SIZE tiles, got ${tiles.size}" }
    }

    operator fun get(position: Int): Tile = tiles[position]

    fun spell(positions: List<Int>): String = positions.joinToString("") { Letters.spelling(tiles[it].letter) }

    val vowelCount: Int get() = tiles.count { Letters.isVowel(it.letter) }

    /**
     * Replaces the tiles at [positions] with fresh letters; the first new tiles become the given [stars].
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
        val starSlots = order.shuffled(random).zip(stars).toMap()
        for (position in order) {
            val letter = drawBalanced(slots.filterNotNull(), random)
            slots[position] = Tile(id = id++, letter = letter, star = starSlots[position])
        }
        return Board(slots.map { it!! }, id).untieOrphans()
    }

    /** A tethered tile whose partner is gone (used or replaced) is free again. */
    fun untieOrphans(): Board {
        val ids = tiles.map { it.id }.toSet()
        if (tiles.none { it.hazard == Hazard.TETHERED && it.link !in ids }) return this
        return copy(tiles = tiles.map { t -> if (t.hazard == Hazard.TETHERED && t.link !in ids) t.copy(hazard = null, hazardTurns = 0, link = -1) else t })
    }

    /** Moves the same tiles to new places. Nothing changes but their positions. */
    fun shuffled(random: Random): Board {
        var order = tiles.shuffled(random)
        repeat(4) { if (order == tiles) order = tiles.shuffled(random) }
        return copy(tiles = order)
    }

    /**
     * Swaps every plain tile for a fresh letter. Star tiles and rooted tiles stay where they are;
     * other hazard tiles that aren't stars are replaced, which also clears them.
     */
    fun redrawPlain(random: Random, playable: (Board) -> Boolean = { true }): Board =
        refill(tiles.indices.filter { !tiles[it].lit && tiles[it].hazard != Hazard.ROOTED }, random, playable = playable)

    fun positionOf(id: Long): Int = tiles.indexOfFirst { it.id == id }

    /**
     * Puts [hazard] on the tiles at [positions] for [hazardTurns] of your turns. Tethers pair the positions in order
     * (first with second, third with fourth); an odd one out is left alone.
     */
    fun withHazard(positions: Collection<Int>, hazard: Hazard, hazardTurns: Int = HAZARD_TURNS): Board {
        if (hazard == Hazard.TETHERED) {
            val pairs = positions.toList().chunked(2).filter { it.size == 2 }
            val partner = pairs.flatMap { (a, b) -> listOf(a to tiles[b].id, b to tiles[a].id) }.toMap()
            return copy(tiles = tiles.mapIndexed { i, t ->
                partner[i]?.let { t.copy(hazard = hazard, hazardTurns = hazardTurns.coerceAtLeast(1), link = it) } ?: t
            })
        }
        // A new hazard on a tethered tile breaks its tether, so free the partner too.
        val broken = positions.mapNotNull { p -> tiles[p].takeIf { it.hazard == Hazard.TETHERED }?.link }.toSet()
        return copy(tiles = tiles.mapIndexed { i, t ->
            when {
                i in positions -> t.copy(hazard = hazard, hazardTurns = hazardTurns.coerceAtLeast(1), link = -1)
                t.id in broken -> t.copy(hazard = null, hazardTurns = 0, link = -1)
                else -> t
            }
        })
    }

    fun clearHazards(): Board = copy(tiles = tiles.map { it.copy(hazard = null, hazardTurns = 0, link = -1) })

    /** Cleanses just the tiles at [positions]; a tethered tile's partner is freed with it. */
    fun clearHazards(positions: Collection<Int>): Board {
        val partners = positions.mapNotNull { p -> tiles.getOrNull(p)?.takeIf { it.hazard == Hazard.TETHERED }?.link }.toSet()
        return copy(tiles = tiles.mapIndexed { i, t -> if (i in positions || t.id in partners) t.copy(hazard = null, hazardTurns = 0, link = -1) else t })
    }

    /** The position of a tethered tile's partner, or null. */
    fun partnerOf(position: Int): Int? = tiles[position].takeIf { it.hazard == Hazard.TETHERED }?.let { t -> positionOf(t.link).takeIf { it >= 0 } }

    /** The tiles next to [position] (up, down, left, right). */
    fun neighbors(position: Int): List<Int> {
        val row = position / COLUMNS
        val col = position % COLUMNS
        return listOfNotNull(
            (position - COLUMNS).takeIf { row > 0 },
            (position + COLUMNS).takeIf { row < ROWS - 1 },
            (position - 1).takeIf { col > 0 },
            (position + 1).takeIf { col < COLUMNS - 1 },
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

    val hazardPositions: List<Int> get() = tiles.indices.filter { tiles[it].hazard != null }

    fun withStar(position: Int, kind: StarKind?): Board =
        copy(tiles = tiles.mapIndexed { i, t -> if (i == position) t.copy(star = kind) else t })

    /** Kept for tests and debug tools: makes a tile lit. */
    fun light(position: Int): Board = withStar(position, StarKind.LIT)

    fun withLetter(position: Int, letter: Char): Board =
        copy(tiles = tiles.mapIndexed { i, t -> if (i == position) t.copy(letter = letter) else t })

    /** Counts every hazard down after the player's turn; one that reaches 0 fades from its tile. */
    fun tickHazards(): Board = copy(tiles = tiles.map { t ->
        when {
            t.hazard == null -> t
            t.hazardTurns <= 1 -> t.copy(hazard = null, hazardTurns = 0, link = -1)
            else -> t.copy(hazardTurns = t.hazardTurns - 1)
        }
    }).untieOrphans()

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
     * into vowels when the board has fewer than [BABBLE_VOWELS] vowels. Rare letters are never drawn.
     * Returns the board and the tiles changed.
     */
    fun babble(count: Int, random: Random): Pair<Board, List<Int>> {
        val toConsonants = vowelCount >= BABBLE_VOWELS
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
        const val COLUMNS = 5
        const val ROWS = 4
        const val SIZE = COLUMNS * ROWS
        const val MIN_VOWELS = 6
        const val MAX_VOWELS = 9
        const val MAX_SAME_VOWEL = 3
        const val MAX_SAME_CONSONANT = 2
        const val MAX_RARE = 2
        const val THORN_DAMAGE = 2
        /** How many of your turns a hazard lasts unless its move says otherwise (roots set their own). */
        const val HAZARD_TURNS = 3
        /** How many draws a board gets to become playable before the last one is accepted anyway. */
        const val PLAYABLE_TRIES = 6
        /** Babble takes vowels away from a board with at least this many, and adds them to one with fewer. */
        const val BABBLE_VOWELS = 7
        private val RARE = setOf('Q', 'Z', 'X', 'J')
        internal val STAR_CODES = mapOf(
            StarKind.LIT to 'L', StarKind.MOON to 'M', StarKind.TIDE to 'T', StarKind.COMET to 'C',
            StarKind.KINDLED to 'K', StarKind.FROST to 'F', StarKind.DEW to 'D',
        )

        fun decode(text: String?): Board? {
            if (text == null) return null
            // Older saves: one character per tile, lowercase = lit.
            if (text.length == SIZE && text.all { it.uppercaseChar() in 'A'..'Z' }) {
                return Board(text.mapIndexed { i, c -> Tile(i.toLong(), c.uppercaseChar(), if (c.isLowerCase()) StarKind.LIT else null) }, SIZE.toLong())
            }
            if (text.length != SIZE * 2) return null
            val tiles = (0 until SIZE).map { i ->
                val letter = text[i * 2]
                if (letter !in 'A'..'Z') return null
                val star = STAR_CODES.entries.firstOrNull { it.value == text[i * 2 + 1] }?.key
                Tile(i.toLong(), letter, star)
            }
            return Board(tiles, SIZE.toLong())
        }

        /** Builds a board from 20 letters (Q for Qu); used by the debug tools. */
        fun fromLetters(letters: String): Board? {
            val clean = letters.uppercase().filter { it in 'A'..'Z' }
            if (clean.length != SIZE) return null
            return Board(clean.mapIndexed { i, c -> Tile(i.toLong(), c) }, SIZE.toLong())
        }

        fun generate(random: Random, playable: (Board) -> Boolean = { true }): Board {
            val placeholder = Board(List(SIZE) { Tile(id = -1, letter = 'E') }, nextId = 0)
            return placeholder.refill((0 until SIZE).toList(), random, playable = playable)
        }

        /** Draws the next letter given the tiles already on the board. */
        internal fun drawBalanced(existing: List<Tile>, random: Random): Char {
            val vowels = existing.count { Letters.isVowel(it.letter) }
            val remainingSlots = SIZE - existing.size
            val vowelsNeeded = MIN_VOWELS - vowels
            val forceVowel: Boolean? = when {
                vowelsNeeded >= remainingSlots -> true
                vowels >= MAX_VOWELS -> false
                else -> null
            }
            val rareCount = existing.count { it.letter in RARE }
            var letter = Letters.draw(random, forceVowel)
            repeat(12) {
                val same = existing.count { it.letter == letter }
                val cap = if (Letters.isVowel(letter)) MAX_SAME_VOWEL else MAX_SAME_CONSONANT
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
