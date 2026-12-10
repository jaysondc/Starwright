package com.starwright.game.logic

/** What the word list knows about a word. Parts of speech come from WordNet tags. */
data class WordInfo(
    val valid: Boolean,
    val noun: Boolean = false,
    val verb: Boolean = false,
    val adjective: Boolean = false,
) {
    val partsOfSpeech: List<String>
        get() = buildList {
            if (noun) add("noun")
            if (verb) add("verb")
            if (adjective) add("adjective")
        }
}

/** The accepted words (lowercase), with part-of-speech flags for the ones WordNet knows. */
class WordList(private val words: Set<String>, private val flags: Map<String, Int> = emptyMap()) {

    val size: Int get() = words.size

    fun contains(word: String): Boolean = word.length >= MIN_LENGTH && word.lowercase() in words

    fun info(word: String): WordInfo {
        val w = word.lowercase()
        if (word.length < MIN_LENGTH || w !in words) return WordInfo(valid = false)
        val f = flags[w] ?: 0
        return WordInfo(valid = true, noun = f and NOUN != 0, verb = f and VERB != 0, adjective = f and ADJ != 0)
    }

    companion object {
        const val MIN_LENGTH = 3
        const val NOUN = 1
        const val VERB = 2
        const val ADJ = 4

        /** Lines are `word` or `word:nva` (any of n, v, a). */
        fun parse(lines: Sequence<String>): WordList {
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
            return WordList(set, flags)
        }
    }
}
