package com.starwright.game.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RulesTest {

    private val words = WordList(setOf("cat", "star", "storm", "quest", "lantern", "constellation", "tars", "rats"))

    private fun tile(letter: Char, lit: Boolean = false, hazard: Hazard? = null) =
        Tile(id = 0, letter = letter, star = if (lit) StarKind.STAR else null, hazard = hazard)

    /** A board whose first tiles spell [text] (Q stands for the Qu tile); the rest are filler. */
    private fun boardOf(text: String): Board {
        val letters = text.toList() + List(Board.SIZE - text.length) { "EOTNRAISLD"[it % 10] }
        return Board(letters.mapIndexed { i, c -> Tile(id = i.toLong(), letter = c) }, nextId = 100)
    }

    private val wisp = Campaign.chapter1.battles.first()

    private fun battleOn(board: Board, enemy: EnemyDef = wisp, inventory: Inventory = Inventory.STARTING) =
        BattleEngine.start(enemy, Random(1), inventory).copy(board = board)

    private fun spell(state: BattleState, positions: Iterable<Int>): BattleState =
        positions.fold(state) { s, p -> BattleEngine.toggleTile(s, p) }

    // ---- Letters and damage ---------------------------------------------------------------

    @Test
    fun quTileSpellsTwoLetters() {
        assertEquals("QU", Letters.spelling('Q'))
        assertEquals("QUEST", boardOf("QEST").spell(listOf(0, 1, 2, 3)))
    }

    @Test
    fun damageUsesIntegerMath() {
        // 6 letters of power 1 → 6 × 1.85 = 11.1 → 12, with no floating-point surprises.
        assertEquals(12, Damage.damage(List(6) { tile('E') }, 6))
        // CAT = 2 + 1 + 1 = 4 at ×1.0
        assertEquals(4, Damage.damage(listOf(tile('C'), tile('A'), tile('T')), 3))
        // STAR = 4 × 1.25 = 5
        assertEquals(5, Damage.damage(List(4) { tile('S') }, 4))
    }

    @Test
    fun litHollowEmberAndBrace() {
        val cat = listOf(tile('C', lit = true), tile('A'), tile('T', hazard = Hazard.HOLLOWED))
        // (2 + 2) + 1 + 0 = 5
        assertEquals(5, Damage.damage(cat, 3))
        // +40% → 7
        assertEquals(7, Damage.damage(cat, 3, boostPct = Items.EMBER_BOOST_PCT))
        assertEquals(1, Damage.damage(cat, 3, brace = 50))
        assertEquals(2, Damage.damage(cat, 3, brace = 3))
    }

    @Test
    fun lengthMultiplierKeepsGrowing() {
        val pcts = (3..12).map { Damage.lengthMultiplierPct(it) }
        assertEquals(pcts.sorted(), pcts)
        assertEquals(370, Damage.lengthMultiplierPct(10))
    }

    // ---- Board ----------------------------------------------------------------------------

    @Test
    fun generatedBoardsStayBalanced() {
        assertEquals(BoardShape.SQUARE, Board.generate(Random(1)).shape)
        assertEquals(Board.SIZE, BoardShape.DEFAULT.size)
        for (shape in BoardShape.entries) repeat(500) { seed ->
            val board = Board.generate(Random(seed), shape)
            assertEquals(shape, board.shape)
            assertEquals(shape.size, board.tiles.size)
            assertTrue("$shape seed $seed: ${board.vowelCount} vowels", board.vowelCount >= shape.minVowels)
            assertTrue(board.vowelCount <= shape.maxVowels)
            assertEquals(shape.size, board.tiles.map { it.id }.toSet().size)
        }
    }

    @Test
    fun boardsAvoidPilesOfTheSameLetter() = BoardShape.entries.forEach { shape ->
        val random = Random(21)
        var board = Board.generate(random, shape)
        repeat(1000) {
            board = board.refill(board.tiles.indices.shuffled(random).take(random.nextInt(3, 9)), random)
            val counts = board.tiles.groupingBy { it.letter }.eachCount()
            counts.forEach { (letter, n) ->
                val cap = when {
                    letter in "QZXJ" -> 1
                    Letters.isVowel(letter) -> shape.maxSameVowel
                    else -> Board.MAX_SAME_CONSONANT
                }
                assertTrue("$n × $letter on ${board.tiles.map { it.letter }}", n <= cap)
            }
            assertTrue(board.tiles.count { it.letter in "QZXJ" } <= Board.MAX_RARE)
        }
    }

    @Test
    fun refillKeepsVowelsUpAndGivesNewIds() = BoardShape.entries.forEach { shape ->
        val random = Random(7)
        var board = Board.generate(random, shape)
        repeat(300) {
            val used = board.tiles.indices.shuffled(random).take(random.nextInt(3, 9))
            val before = board.nextId
            board = board.refill(used, random)
            assertTrue(board.vowelCount >= shape.minVowels)
            assertTrue(used.all { board[it].id >= before })
        }
    }

    @Test
    fun aShufflePreviewShowsEveryTileOnceInANewOrder() {
        val board = Board.generate(Random(3)).light(2).withHazard(listOf(5), Hazard.ROOTED, 2)
        val home = board.tiles.indices.toList()
        var order: List<Int>? = null
        repeat(200) { seed ->
            val next = BattleEngine.previewOrder(board, Random(seed), order)
            assertEquals(home, next.sorted())
            assertNotEquals(home, next)
            assertNotEquals(order, next)
            order = next
        }
    }

    @Test
    fun aNewTileLandsInTheSquareItReplacesAndTheRestStayPut() {
        val state = spell(battleOn(boardOf("STAR")), 0..3)
        val after = BattleEngine.cast(state, words, Random(5))
        (4 until state.board.size).forEach { assertEquals(state.board[it], after.board[it]) }
        (0..3).forEach { assertNotEquals(state.board[it].id, after.board[it].id) }
    }

    @Test
    fun forgedTilesLandFromTheLastLetterBack() {
        assertEquals(
            mapOf(2 to StarKind.METEOR, 9 to StarKind.STAR),
            Board.forgeSquares(listOf(5, 1, 9, 2), listOf(StarKind.METEOR, StarKind.STAR)),
        )
        // Spelled from scattered squares, the Halo lands where the last letter was, whatever the dice say.
        val scrambled = boardOf("NRETNAL")
        repeat(20) { seed ->
            val state = spell(battleOn(scrambled), listOf(6, 5, 4, 3, 2, 1, 0))
            assertEquals("LANTERN", state.word)
            val after = BattleEngine.cast(state, words, Random(seed))
            assertEquals(StarKind.HALO, after.board[0].star)
            assertEquals(1, after.board.tiles.count { it.lit })
        }
    }

    @Test
    fun plainRefillAloneKeepsLitAndRootedTiles() {
        val board = Board.generate(Random(3)).light(2).withHazard(listOf(5), Hazard.ROOTED, 2).withHazard(listOf(7), Hazard.HOLLOWED)
        val redrawn = board.redrawPlain(Random(4))
        assertEquals(board[2], redrawn[2])
        assertEquals(board[5], redrawn[5])
        // Plain tiles, including the hollowed one, are replaced with fresh ones.
        assertTrue((0 until Board.SIZE).filter { it != 2 && it != 5 }.all { redrawn[it].id != board[it].id })
        assertNull(redrawn[7].hazard)
    }

    @Test
    fun rootsCountDownThenLetGo() {
        var board = Board.generate(Random(3)).withHazard(listOf(2), Hazard.ROOTED, hazardTurns = 2)
        board = board.tickHazards()
        assertEquals(Hazard.ROOTED, board[2].hazard)
        assertEquals(1, board[2].hazardTurns)
        board = board.tickHazards()
        assertEquals(null, board[2].hazard)
    }

    @Test
    fun boardSavesAndLoadsWithLitTiles() {
        val board = Board.generate(Random(9)).light(0).light(13)
        val loaded = Board.decode(board.encode())
        assertNotNull(loaded)
        assertEquals(board.tiles.map { it.letter to it.lit }, loaded!!.tiles.map { it.letter to it.lit })
        assertNull(Board.decode("TOO SHORT"))
    }

    @Test
    fun driftingTilesChangeLetterAtTurnStart() {
        val board = Board.generate(Random(11))
        val drifting = board.withHazard(listOf(0, 1, 2, 3, 4, 5), Hazard.DRIFTING)
        val drifted = drifting.drift(Random(12))
        assertNotEquals((0..5).map { drifting[it].letter }, (0..5).map { drifted[it].letter })
        assertTrue((0..5).all { Letters.isVowel(drifting[it].letter) == Letters.isVowel(drifted[it].letter) })
    }

    // ---- Battle ---------------------------------------------------------------------------

    @Test
    fun battlesStartAtFullHealthWithTheCarriedBoard() {
        val carried = boardOf("STAR").light(4).withHazard(listOf(1), Hazard.HOLLOWED)
        val state = BattleEngine.start(wisp, Random(1), Inventory.STARTING, carried)
        assertEquals(BattleEngine.HERO_MAX_HP, state.heroHp)
        assertEquals(carried.tiles.map { it.letter }, state.board.tiles.map { it.letter })
        assertTrue(state.board[4].lit)
        // Hazards end with the battle that made them.
        assertTrue(state.board.tiles.none { it.hazard != null })
    }

    @Test
    fun castingAValidWordDamagesAndPassesTheTurn() {
        val state = spell(battleOn(boardOf("STAR")), 0..3)
        assertEquals("STAR", state.word)
        val after = BattleEngine.cast(state, words, Random(2))
        assertEquals(wisp.maxHp - 5, after.enemyHp)
        assertEquals(Phase.ENEMY_TURN, after.phase)
        assertTrue(after.selection.isEmpty())
        assertTrue((0..3).all { after.board[it].id >= 100 })
    }

    @Test
    fun invalidWordsAreRefused() {
        val state = spell(battleOn(boardOf("STRA")), 0..3)
        assertFalse(BattleEngine.preview(state, words).valid)
        assertEquals(state, BattleEngine.cast(state, words, Random(2)))
    }

    @Test
    fun previewExplainsTheDamage() {
        // The first word of a battle would get the Starling Feather bonus; count one word already cast.
        val state = spell(battleOn(boardOf("STORM")).copy(emberReady = true, brace = 2, wordsCast = 1), 0..4)
        val p = BattleEngine.preview(state, words)
        assertEquals(6, p.parts.power)
        assertEquals(150, p.parts.lengthPct)
        assertEquals(Items.EMBER_BOOST_PCT, p.parts.boostPct)
        // 6 × 1.5 × 1.4 = 12.6 → 13, minus 2
        assertEquals(11, p.damage)
    }

    @Test
    fun tappingASelectedTileTakesItOut() {
        var state = spell(battleOn(boardOf("STAR")), 0..3)
        state = BattleEngine.toggleTile(state, 1)
        assertEquals("S", state.word)
        state = BattleEngine.removeLetter(state, 0)
        assertEquals("", state.word)
    }

    @Test
    fun rootedTilesCannotBeSelected() {
        val state = battleOn(boardOf("STAR").withHazard(listOf(0), Hazard.ROOTED, 2))
        assertTrue(BattleEngine.toggleTile(state, 0).selection.isEmpty())
    }

    @Test
    fun newLettersCostTheTurn() {
        val state = battleOn(boardOf("STAR").light(3))
        val after = BattleEngine.newLetters(state, Random(5))
        assertEquals(Phase.ENEMY_TURN, after.phase)
        assertEquals(state.board[3], after.board[3])
    }

    @Test
    fun longWordsForgeLitTiles() {
        val state = spell(battleOn(boardOf("LANTERN")), 0..6)
        val after = BattleEngine.cast(state, words, Random(5))
        // LANTERN has 7 letters: one halo tile.
        assertEquals(listOf(StarKind.HALO), after.board.tiles.mapNotNull { it.star })
        assertEquals(after.board.tiles.filter { it.lit }.map { it.id }.toSet(), after.freshlyLit)
    }

    @Test
    fun enemyFollowsItsPatternInOrder() {
        val moth = Campaign.chapter1.battles[1]
        var state = BattleEngine.start(moth, Random(9)).copy(phase = Phase.ENEMY_TURN)
        assertTrue(state.nextMove is EnemyMove.Strike)
        state = BattleEngine.enemyTurn(state, Random(9))
        assertEquals(Phase.PLAYER_TURN, state.phase)
        assertTrue(state.nextMove is EnemyMove.Hollow)
        state = BattleEngine.enemyTurn(state.copy(phase = Phase.ENEMY_TURN), Random(9))
        assertEquals(2, state.board.tiles.count { it.hazard == Hazard.HOLLOWED })
    }

    @Test
    fun hazardsSpareLitTilesWhenTheyCan() {
        var board = Board.generate(Random(2))
        listOf(0, 1, 2, 3).forEach { board = board.light(it) }
        repeat(50) { seed ->
            val targets = BattleEngine.pickTargets(board, 5, Random(seed))
            assertTrue(targets.none { board[it].lit })
        }
        // When only lit tiles are left, they can be hit.
        val allLit = board.tiles.indices.fold(board) { b, i -> b.light(i) }
        assertEquals(3, BattleEngine.pickTargets(allLit, 3, Random(1)).size)
    }

    @Test
    fun braceReducesTheNextWordOnly() {
        val state = spell(battleOn(boardOf("STORM")).copy(brace = 3), 0..4)
        // STORM = 1+1+1+1+2 = 6 × 1.5 = 9, minus 3
        val after = BattleEngine.cast(state, words, Random(1))
        assertEquals(wisp.maxHp - 6, after.enemyHp)
        assertEquals(0, after.brace)
    }

    @Test
    fun itemsAreSpentAndFree() {
        val base = battleOn(boardOf("STAR")).copy(heroHp = 30)

        // 30% of 50 max HP.
        val healed = BattleEngine.useItem(base, Item.DEWDROP)
        assertEquals(30 + 15, healed.heroHp)
        assertEquals(0, healed.inventory[Item.DEWDROP])
        assertEquals(Phase.PLAYER_TURN, healed.phase)
        assertEquals(listOf(Item.DEWDROP), healed.spent)
        // None left: can't use another.
        assertNotNull(BattleEngine.whyNot(healed, Item.DEWDROP))

        val ember = BattleEngine.useItem(base, Item.EMBER_VIAL)
        assertTrue(ember.emberReady)
        assertFalse(BattleEngine.canUse(ember.copy(inventory = ember.inventory.add(Item.EMBER_VIAL), itemUsed = false), Item.EMBER_VIAL))

        // Lantern Oil only works when there is something to clear; with three or fewer hazards it takes them all.
        assertFalse(BattleEngine.canUse(base, Item.LANTERN_OIL))
        val hazy = base.copy(board = base.board.withHazard(listOf(5, 6), Hazard.HOLLOWED))
        assertFalse(BattleEngine.lanternNeedsPick(hazy))
        val cleared = BattleEngine.useItem(hazy, Item.LANTERN_OIL)
        assertTrue(cleared.board.tiles.none { it.hazard != null })
        assertEquals(0, cleared.board.tiles.count { it.lit })
    }

    @Test
    fun dewdropCantOverheal() {
        val full = battleOn(boardOf("STAR"))
        assertFalse(BattleEngine.canUse(full, Item.DEWDROP))
        val nearly = BattleEngine.useItem(full.copy(heroHp = BattleEngine.HERO_MAX_HP - 4), Item.DEWDROP)
        assertEquals(BattleEngine.HERO_MAX_HP, nearly.heroHp)
    }

    @Test
    fun victoryDropsItems() {
        // A regular enemy drops its one item some of the time.
        val dropped = (1..40).map { seed ->
            val state = spell(battleOn(boardOf("STAR"), inventory = Inventory()).copy(enemyHp = 3), 0..3)
            val won = BattleEngine.cast(state, words, Random(seed))
            assertEquals(Phase.VICTORY, won.phase)
            assertTrue(won.drops.size <= 1)
            won.drops.forEach { assertEquals(1, won.inventory[it]) }
            won.drops.size
        }
        assertTrue(dropped.sum() in 1..39)

        // A boss always drops both of its items.
        val king = Campaign.chapter1.battles.last()
        val bossWon = BattleEngine.cast(spell(battleOn(boardOf("STAR"), king, Inventory()).copy(enemyHp = 3), 0..3), words, Random(1))
        assertEquals(2, bossWon.drops.size)
    }

    @Test
    fun inventorySavesAndCaps() {
        var inv = Inventory.STARTING
        repeat(10) { inv = inv.add(Item.DEWDROP); inv = inv.add(Item.EMBER_VIAL) }
        assertEquals(Item.DEWDROP.cap, inv[Item.DEWDROP])
        assertEquals(10, inv[Item.EMBER_VIAL])
        assertEquals(inv, Inventory.decode(inv.encode()))
        assertNull(Inventory.decode(null))
    }

    @Test
    fun dropTablesFavourTheirCommonItem() {
        val counts = List(1000) { wisp.drops.roll(Random(it)).single() }.groupingBy { it }.eachCount()
        assertTrue(counts.getValue(Item.DEWDROP) > counts.getValue(Item.LANTERN_OIL))
    }

    @Test
    fun siphonHealsTheEnemy() {
        val king = Campaign.chapter1.battles.last()
        val state = BattleEngine.start(king, Random(1)).copy(enemyHp = 50, moveIndex = 2, phase = Phase.ENEMY_TURN)
        val siphon = king.pattern[2] as EnemyMove.Siphon
        val after = BattleEngine.enemyTurn(state, Random(1))
        assertEquals(50 + siphon.amount, after.enemyHp)
        assertEquals(BattleEngine.HERO_MAX_HP - siphon.amount, after.heroHp)
    }

    @Test
    fun battlesEndInVictoryOrDefeat() {
        val state = spell(battleOn(boardOf("STAR")).copy(enemyHp = 3), 0..3)
        assertEquals(Phase.VICTORY, BattleEngine.cast(state, words, Random(1)).phase)

        val dying = battleOn(boardOf("STAR")).copy(heroHp = 1, phase = Phase.ENEMY_TURN)
        assertEquals(Phase.DEFEAT, BattleEngine.enemyTurn(dying, Random(1)).phase)
    }

    @Test
    fun wordListIgnoresCaseAndShortWords() {
        val list = WordList.parse(sequenceOf("Cat", "ox", "star\r", "naïve"))
        assertTrue(list.contains("CAT"))
        assertTrue(list.contains("star"))
        assertFalse(list.contains("ox"))
        assertEquals(2, list.size)
    }
}
