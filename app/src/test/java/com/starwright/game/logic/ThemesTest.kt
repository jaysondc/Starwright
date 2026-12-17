package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class ThemesTest {

    private val wisp = Campaign.chapter1.battles.first()

    private val themeLines = sequenceOf(
        "# comment",
        "noun.object\tmoon star stone",
        "noun.phenomenon\tstorm star",
        "verb.weather\tsnow",
        "noun.unknown\tstar",
    )

    private val words = WordList.parse(sequenceOf("star:nv", "storm:n", "rats:n", "moon:n", "snow:nv"), themeLines)

    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private fun spelled(text: String, enemy: EnemyDef = wisp): BattleState {
        val start = BattleEngine.start(enemy, Random(1), Inventory()).copy(board = boardOf(text), wordsCast = 1)
        return text.indices.fold(start) { s, p -> BattleEngine.toggleTile(s, p) }
    }

    @Test
    fun themesFileReadsIntoWordInfo() {
        assertEquals(setOf(WordTheme.SKY_AND_SHORE, WordTheme.WEATHER_AND_FIRE, WordTheme.WEATHER), words.info("star").themes)
        // Weather covers both the verb and the noun categories.
        assertEquals(setOf(WordTheme.WEATHER), words.info("snow").themes)
        assertEquals(emptySet<WordTheme>(), words.info("rats").themes)
        assertEquals(emptySet<WordTheme>(), words.info("zzz").themes)
        // Old lists without themes still load.
        assertTrue(WordList.parse(sequenceOf("star:n")).info("star").valid)
    }

    @Test
    fun theChaptersThemeBoostsItsWords() {
        assertEquals(WordTheme.SKY_AND_SHORE, Campaign.chapter1.theme)
        assertEquals(WordTheme.SKY_AND_SHORE to Themes.REGION_PCT, Themes.boost(wisp, words.info("star")))
        assertNull(Themes.boost(wisp, words.info("rats")))
        assertNull(Themes.boost(wisp, WordInfo(valid = false, themes = setOf(WordTheme.SKY_AND_SHORE))))
    }

    @Test
    fun aPersonalWeaknessOutweighsTheChapter() {
        val stormy = wisp.copy(weakness = WordTheme.WEATHER_AND_FIRE)
        assertEquals(WordTheme.WEATHER_AND_FIRE to Themes.WEAKNESS_PCT, Themes.boost(stormy, words.info("star")))
        assertEquals(WordTheme.WEATHER_AND_FIRE to Themes.WEAKNESS_PCT, Themes.boost(stormy, words.info("storm")))
        assertEquals(WordTheme.SKY_AND_SHORE to Themes.REGION_PCT, Themes.boost(stormy, words.info("moon")))
    }

    @Test
    fun themedWordsHitHarderAndAreCounted() {
        // RATS and STAR: 4 power × 1.25 = 5 plain; STAR is a sky word: +25% → 6.25 → 7.
        val plain = BattleEngine.preview(spelled("RATS"), words)
        assertNull(plain.theme)
        assertEquals(5, plain.damage)
        val themed = BattleEngine.preview(spelled("STAR"), words)
        assertEquals(WordTheme.SKY_AND_SHORE, themed.theme)
        assertEquals(listOf(WordTheme.SKY_AND_SHORE.label to Themes.REGION_PCT), themed.parts.boosts)
        assertEquals(7, themed.damage)

        val after = BattleEngine.cast(spelled("STAR"), words, Random(1))
        assertEquals(WordTheme.SKY_AND_SHORE, after.lastStrike?.theme)
        assertTrue(after.message.contains("Sky and shore +25%"))
        val stats = Stats().afterStrike(after.lastStrike!!)
        assertEquals(1, stats.themeWords)
        assertEquals(1, Stats.decode(stats.encode()).themeWords)
    }

    @Test
    fun theShippedThemesCoverEveryThemeAndItsExamples() {
        val file = File("src/main/assets/themes.txt")
        assertTrue("themes.txt is missing; run tools/wordnet_themes.py", file.exists())
        val byCategory = file.readLines().filter { !it.startsWith("#") && '\t' in it }
            .associate { it.substringBefore('\t') to it.substringAfter('\t').split(' ').toSet() }
        WordTheme.entries.forEach { theme ->
            theme.categories.forEach { assertTrue("${theme.name}: no $it in themes.txt", (byCategory[it]?.size ?: 0) > 100) }
            theme.examples.forEach { example ->
                assertTrue("${theme.name}: $example isn't one of its words", theme.categories.any { example.lowercase() in byCategory.getValue(it) })
            }
        }
        // Every themed word is an accepted word.
        val accepted = File("src/main/assets/words.txt").readLines().map { it.substringBefore(':') }.toSet()
        assertFalse(byCategory.values.flatten().any { it !in accepted })
    }
}
