package com.starwright.game.logic

import kotlin.random.Random

/**
 * Finds words on a board by the strength of the attack they'd make: a testing aid for the debug tools, so every tier's
 * choreography can be tried on the board in front of you.
 */
object WordFinder {
    /** The tile positions that spell [word] (lowercase; "qu" uses a Qu tile), taking each selectable tile once. */
    fun positions(board: Board, word: String): List<Int>? {
        val used = BooleanArray(board.size)
        val out = ArrayList<Int>(word.length)
        var i = 0
        while (i < word.length) {
            val c = word[i].uppercaseChar()
            val letter = if (c == 'Q') {
                if (i + 1 >= word.length || word[i + 1] != 'u') return null
                i += 2
                Letters.QU
            } else {
                i++
                c
            }
            // Prefer plain tiles, so a celestial tile is only spent when the word needs that letter twice.
            val pos = board.tiles.indices.filter { !used[it] && board[it].selectable && board[it].letter == letter }
                .minByOrNull { if (board[it].star != null) 1 else 0 } ?: return null
            used[pos] = true
            out += pos
        }
        return out
    }

    /**
     * For each call-out tier, 0 (plain) to 5 (Supernova), a word the board can cast at that tier right now, as tile
     * positions, or null when the board has none. [random] picks among the candidates, so asking again can give
     * another word.
     */
    fun byTier(state: BattleState, words: WordList, random: Random = Random): List<List<Int>?> {
        val found = List(6) { mutableListOf<List<Int>>() }
        for (w in words.spellable(state.board)) {
            val sel = positions(state.board, w) ?: continue
            val p = BattleEngine.preview(state.copy(selection = sel), words)
            if (!p.valid) continue
            found[p.tier.coerceIn(0, 5)] += sel
        }
        return found.map { it.randomOrNull(random) }
    }
}
