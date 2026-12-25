package com.starwright.game.logic

/** The three word types WordNet tags (and enemies can be deaf to). */
enum class WordType(val label: String, val plural: String) {
    NOUN("Noun", "nouns"),
    VERB("Verb", "verbs"),
    ADJECTIVE("Adjective", "adjectives"),
}

/** What the word list knows about a word. Parts of speech come from WordNet tags. */
data class WordInfo(
    val valid: Boolean,
    val noun: Boolean = false,
    val verb: Boolean = false,
    val adjective: Boolean = false,
    /** The bonus-word themes the word belongs to (see [WordTheme]). */
    val themes: Set<WordTheme> = emptySet(),
    /** It comes from the modern list (`modern.txt`), not the main one. */
    val modern: Boolean = false,
) {
    val partsOfSpeech: List<String>
        get() = buildList {
            if (noun) add("noun")
            if (verb) add("verb")
            if (adjective) add("adjective")
        }

    val types: Set<WordType>
        get() = buildSet {
            if (noun) add(WordType.NOUN)
            if (verb) add(WordType.VERB)
            if (adjective) add(WordType.ADJECTIVE)
        }

    /** The word is [type] and nothing else (an enemy deaf to [type] can't hear it). */
    fun onlyType(type: WordType): Boolean = types == setOf(type)
}

/**
 * The accepted words (lowercase), with part-of-speech flags for the ones WordNet knows and, from `themes.txt`,
 * a bitmask of the [WordTheme]s each belongs to.
 */
class WordList(
    private val words: Set<String>,
    private val flags: Map<String, Int> = emptyMap(),
    private val themes: Map<String, Long> = emptyMap(),
    private val modern: Set<String> = emptySet(),
) {

    val size: Int get() = words.size

    fun contains(word: String): Boolean = word.length >= MIN_LENGTH && word.lowercase() in words

    /** Match an ordered tile pattern. The callback borrows the buffer for one match. */
    internal fun matchTiles(pattern: CharArray, accept: (CharArray) -> Unit) {
        val letters = pattern.copyOf()
        val blanks = pattern.indices.filter { pattern[it] == '?' }
        if (pattern.size + pattern.count { it == Letters.QU } + blanks.size < MIN_LENGTH) return
        // Direct dictionary lookups for common cases, bounded dictionary scan for many Auroras.
        if (blanks.size <= 2) {
            fun fill(i: Int) {
                if (i == blanks.size) {
                    if (contains(letters.concatToString().replace("Q", "QU"))) accept(letters)
                } else for (c in 'A'..'Z') {
                    letters[blanks[i]] = c
                    fill(i + 1)
                }
            }
            fill(0)
            return
        }
        outer@ for (word in words) {
            if (word.length !in pattern.size..pattern.size * 2) continue
            var j = 0
            for (i in pattern.indices) {
                if (j >= word.length) continue@outer
                val c = word[j++].uppercaseChar()
                if (pattern[i] != '?' && pattern[i] != c) continue@outer
                if (c == Letters.QU && word.getOrNull(j++) != 'u') continue@outer
                letters[i] = c
            }
            if (j == word.length) accept(letters)
        }
    }

    fun info(word: String): WordInfo {
        val w = word.lowercase()
        if (word.length < MIN_LENGTH || w !in words) return WordInfo(valid = false)
        val f = flags[w] ?: 0
        return WordInfo(
            valid = true, noun = f and NOUN != 0, verb = f and VERB != 0, adjective = f and ADJ != 0,
            themes = Themes.fromMask(themes[w] ?: 0L), modern = w in modern,
        )
    }

    /**
     * This list with the modern words of `modern.txt` added. Lines are `word:nva`, then (after a tab) the bonus-word
     * categories it belongs to. A word this list already has stays as it was.
     */
    fun withModern(lines: Sequence<String>): WordList {
        val rows = lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toList()
        val extra = parse(rows.asSequence().map { it.substringBefore('\t') })
        val added = extra.words - words
        val byCategory = rows.asSequence().filter { '\t' in it }.flatMap { row ->
            val word = row.substringBefore('\t').substringBefore(':')
            row.substringAfter('\t').split(' ').map { "$it\t$word" }
        }
        val marks = Themes.parse(byCategory).filterKeys { it in added }
        return WordList(words + added, flags + extra.flags.filterKeys { it in added }, themes + marks, added)
    }

    /**
     * Whether a board is worth playing: its selectable tiles (not rooted) can spell at least [minWords] words, one
     * of them [longWord]+ letters long. Stops as soon as that's settled, so it's quick on ordinary boards.
     */
    fun isPlayable(board: Board, minWords: Int = PLAYABLE_WORDS, longWord: Int = PLAYABLE_LONG): Boolean {
        val have = IntArray(26)
        val selectable = board.tiles.indices.map { board[it] }.filter { it.selectable }
        val wildcards = selectable.count { it.shining == StarKind.AURORA }
        selectable.filter { it.shining != StarKind.AURORA }.forEach { have[it.letter - 'A']++ }
        val need = IntArray(26)
        var found = 0
        var long = false
        for (w in words) {
            if (!canSpell(w, have, need, wildcards)) continue
            found++
            if (w.length >= longWord) long = true
            if (found >= minWords && long) return true
        }
        return false
    }

    /** Every word the board's selectable tiles can spell (in any order, since any tiles can be picked). */
    fun spellable(board: Board): List<String> {
        val have = IntArray(26)
        val selectable = board.tiles.indices.map { board[it] }.filter { it.selectable }
        val wildcards = selectable.count { it.shining == StarKind.AURORA }
        selectable.filter { it.shining != StarKind.AURORA }.forEach { have[it.letter - 'A']++ }
        val need = IntArray(26)
        return words.filter { canSpell(it, have, need, wildcards) }
    }

    /** Whether tile counts [have] (Q is the Qu tile) can spell [word]; [need] is scratch space. */
    private fun canSpell(word: String, have: IntArray, need: IntArray, wildcards: Int): Boolean {
        need.fill(0)
        var missing = 0
        var i = 0
        while (i < word.length) {
            val c = word[i]
            val k = if (c == 'q') {
                if (i + 1 >= word.length || word[i + 1] != 'u') return false
                i += 2
                'q' - 'a'
            } else {
                i++
                c - 'a'
            }
            if (k !in 0..25) return false
            need[k]++
            if (need[k] > have[k] && ++missing > wildcards) return false
        }
        return true
    }

    companion object {
        const val MIN_LENGTH = 3
        /** A playable board spells at least this many words… */
        const val PLAYABLE_WORDS = 8
        /** …and at least one this long. */
        const val PLAYABLE_LONG = 5
        const val NOUN = 1
        const val VERB = 2
        const val ADJ = 4

        /** Lines are `word` or `word:nva` (any of n, v, a). [themeLines] is `themes.txt`, if loaded. */
        fun parse(lines: Sequence<String>, themeLines: Sequence<String> = emptySequence()): WordList {
            val set = HashSet<String>(200_000)
            val flags = HashMap<String, Int>(120_000)
            for (raw in lines) {
                val line = raw.trim()
                val colon = line.indexOf(':')
                val w = (if (colon >= 0) line.substring(0, colon) else line).lowercase()
                if (w.length < MIN_LENGTH || !w.all { it in 'a'..'z' }) continue
                set.add(w)
                if (colon >= 0) {
                    var f = 0
                    for (c in line.substring(colon + 1)) {
                        f = f or when (c) { 'n' -> NOUN; 'v' -> VERB; 'a' -> ADJ; else -> 0 }
                    }
                    if (f != 0) flags[w] = f
                }
            }
            return WordList(set, flags, Themes.parse(themeLines))
        }
    }
}
