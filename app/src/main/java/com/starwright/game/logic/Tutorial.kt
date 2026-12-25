package com.starwright.game.logic

/** Parts of the battle screen that stay out of sight until their lesson. */
enum class Tool { HEALTH, SHUFFLE, ITEMS, NEW_LETTERS }

/** What finishes a step. */
enum class Goal { CAST, HOLD, SHUFFLE, ITEM, NEW_LETTERS }

/**
 * One thing to do in the practice fight. [say] is the instruction, and [ready] replaces it once a word is spelled or
 * the item is used. [again] is said when a word didn't meet the goal. [hint] is a word the step's board can spell, with
 * ? for an Aurora. A step without [letters] goes on with the board as it stands.
 */
enum class TutorialStep(
    val part: Int,
    val goal: Goal,
    val say: String,
    val ready: String = "",
    val again: String = "",
    val hint: String = "",
    val letters: String? = null,
    val item: Item? = null,
    /** The celestial tiles the board starts with, by square. */
    val stars: Map<Int, StarKind> = emptyMap(),
    /** The squares that start blocked. */
    val rooted: List<Int> = emptyList(),
    val move: EnemyMove = EnemyMove.Strike(2, 4),
) {
    SPELL(1, Goal.CAST, "Tap letters to spell a word. They don't have to touch.", ready = "That's a word. Tap *Cast*.",
        hint = "REST", letters = "PATESONLEIRDMUGH"),
    HOLD(1, Goal.HOLD, "Hold your finger on a letter to read about it. You can hold almost *anything* in the game for more info.",
        letters = "ANBOGETSLIRUHDPA"),
    SHUFFLE(1, Goal.SHUFFLE, "Stuck? *Shuffle* shows the same letters in a new order. The *×* beside your word clears it."),
    POWER(2, Goal.CAST, "That's its health, and under it what it does next. Longer words and rarer letters hit harder. Cast *five letters* or more.",
        ready = "Longer words hit harder. Tap *Cast*.", again = "It barely noticed. Try *five letters* or more.",
        hint = "TIRED", move = EnemyMove.Scorch(6, 20)),
    HEAL(3, Goal.ITEM, "All that static. It hit you, scorched you and tangled three letters. Drink a *Dewdrop* to heal.",
        item = Item.DEWDROP, hint = "TOAST", letters = "TEROMASULTINDCGE", rooted = listOf(0, 5, 6)),
    CURE(3, Goal.ITEM, "*Lantern Oil* burns away whatever ails you and frees every blocked letter.", item = Item.LANTERN_OIL, hint = "TOAST"),
    BOOST(3, Goal.CAST, "An *Ember Vial* makes your next word hit harder. Items are free: using one doesn't end your turn.",
        ready = "The ember is lit. Now cast a word.", again = "Light the *Ember Vial* first, then cast a word.", item = Item.EMBER_VIAL, hint = "TOAST"),
    REDRAW(4, Goal.NEW_LETTERS, "Nothing to spell here. *New letters* swaps the whole board, but the enemy gets its turn.",
        letters = "VKXJWBZVCFKBPGDW"),
    FORGE(5, Goal.CAST, "Long words forge *celestial tiles*. Cast *six letters* or more.", ready = "Six or more letters forge a tile. Tap *Cast*.",
        again = "Too short to forge a tile. Try *six letters* or more.", hint = "SILENT", letters = "SAOTDLIRNEUGMHEP"),
    SPEND(5, Goal.CAST, "There's your celestial tile. Use it in a word. Each kind does something different, so hold it to see what.",
        ready = "Now cast a word with the *celestial tile* in it.", again = "The shining letter wasn't in that word. Try again with it.",
        hint = "STARE", letters = "SONTALRIEUDBGMEP", stars = mapOf(4 to StarKind.STAR)),
    AURORA(6, Goal.CAST, "Three *different* celestial tiles in one word forge an *Aurora*. Use all three.",
        ready = "Are all three shining letters in it? Then cast.", again = "It takes all three shining letters in one word.",
        hint = "STONE", letters = "SAROTINLEUDHGMEP", stars = mapOf(0 to StarKind.STAR, 3 to StarKind.NEBULA, 6 to StarKind.MOON)),
    FINISH(6, Goal.CAST, "An Aurora can be *any letter*. The sheep has stopped listening to ordinary words, so use the Aurora to finish it.",
        ready = "Is the *Aurora* in your word? Then cast.", again = "Only a word with the *Aurora* gets through its wool now.",
        hint = "S?EEP", letters = "SAEOHTENRPILDUMG", stars = mapOf(4 to StarKind.AURORA));

    val next: TutorialStep? get() = entries.getOrNull(ordinal + 1)
}

/** Where the practice fight is. [missed] after a word that didn't meet the goal. */
data class Tutorial(val step: TutorialStep = TutorialStep.SPELL, val missed: Boolean = false) {
    fun shows(tool: Tool): Boolean = step >= when (tool) {
        Tool.SHUFFLE -> TutorialStep.SHUFFLE
        Tool.HEALTH -> TutorialStep.POWER
        Tool.ITEMS -> TutorialStep.HEAL
        Tool.NEW_LETTERS -> TutorialStep.REDRAW
    }

    /** Casting waits for a step that asks for a word. */
    val casts: Boolean get() = step.goal == Goal.CAST
    val redraws: Boolean get() = step.goal == Goal.NEW_LETTERS || casts && shows(Tool.NEW_LETTERS)

    /** What New letters deals here: the next lesson's board when it's what this step asked for, or this lesson's own again. */
    fun redrawn(after: BattleState): BattleState {
        val dealt = if (step == TutorialStep.REDRAW) TutorialStep.FORGE else step
        return after.copy(board = prepare(dealt, after, again = step != TutorialStep.REDRAW).board)
    }

    fun words(state: BattleState, spelled: Boolean): String = when {
        step == TutorialStep.BOOST -> if (state.emberReady) step.ready else if (missed) step.again else step.say
        spelled && step.ready.isNotEmpty() -> step.ready
        missed -> step.again
        else -> step.say
    }

    /** Whether [strike], cast from [before], is what this step asked for. */
    fun met(before: BattleState, strike: StrikeEvent, after: BattleState): Boolean = when (step) {
        TutorialStep.SPELL -> true
        TutorialStep.POWER -> strike.word.length >= 5
        TutorialStep.BOOST -> before.emberReady
        TutorialStep.FORGE -> strike.forged.isNotEmpty()
        TutorialStep.SPEND -> strike.letters.any { it.star != null }
        TutorialStep.AURORA -> StarKind.AURORA in strike.forged
        TutorialStep.FINISH -> after.phase == Phase.VICTORY
        else -> false
    }

    /** The squares that spell this step's [TutorialStep.hint] and aren't in the word yet; none when it can't be spelled. */
    fun hintTiles(state: BattleState): List<Int> {
        val left = state.board.tiles.indices.filter { state.board[it].selectable }.toMutableList()
        val picked = step.hint.map { c ->
            val at = left.filter { p -> val t = state.board[p]; if (c == '?') t.shining == StarKind.AURORA else t.shining != StarKind.AURORA && t.letter == c }
            // A shining letter is worth using, and one already in the word is the one meant.
            at.maxByOrNull { (if (it in state.selection) 2 else 0) + if (state.board[it].lit) 1 else 0 }?.also { left -= it } ?: return emptyList()
        }
        return picked - state.selection.toSet()
    }

    companion object {
        /** Marks the practice as done or skipped in [ExpeditionHistory.heard]. */
        const val KEY = "tutorial"
        const val PARTS = 6
        const val FOE = "restless_sheep"
        /** Kept above this until the last lesson, so no lesson's word can end the fight early. */
        const val FLOOR_HP = 70
        const val LAST_HP = 6
        /** Wren never starts a turn below this; nothing the sheep does by then takes as much. */
        const val HERO_FLOOR = 15

        val foe = EnemyDef(
            id = FOE, name = "Restless Sheep", maxHp = 99, look = EnemyLook.MOONHORN,
            pattern = listOf(EnemyMove.Strike(2, 4), EnemyMove.Scorch(6, 20)),
            blurb = "It won't hold still to be counted.", drops = DropTable(listOf(Item.DEWDROP to 1), count = 0),
        )

        val story = EnemyStory(
            intro = listOf(
                Line(Speaker.WREN, "One sheep."),
                Line(Speaker.ENEMY, "Wrong. I moved."),
                Line(Speaker.WREN, "Hold still. I'm trying to count you."),
                Line(Speaker.ENEMY, "Everyone tries numbers. Try words."),
            ),
            victory = listOf(
                Line(Speaker.WREN, "One."),
                Line(Speaker.ENEMY, "Well done. There are ninety-eight more."),
                Line(Speaker.WREN, "Absolutely not."),
            ),
        )

        /** It plays before the first fight, unless it's been played or skipped, or chapter 1 is already lit. */
        fun due(enemy: EnemyDef, history: ExpeditionHistory): Boolean =
            enemy.id == Campaign.battles.first().id && KEY !in history.heard && Campaign.chapter1.number !in history.progress.relit

        fun start(): BattleState = prepare(
            TutorialStep.SPELL,
            BattleState(enemy = foe, enemyHp = foe.maxHp, heroHp = BattleEngine.HERO_MAX_HP, heroMaxHp = BattleEngine.HERO_MAX_HP,
                inventory = Inventory(Items.potions.associateWith { 3 }), board = checkNotNull(Board.fromLetters(TutorialStep.SPELL.letters!!)), guardianGear = true),
        )

        /** [state] made ready for [step]. A step with a board of its own starts clean; the others keep what the last one left. */
        fun prepare(step: TutorialStep, state: BattleState, again: Boolean = false): BattleState {
            val shared = state.copy(
                enemy = foe.copy(pattern = listOf(step.move), traits = Traits(auroraOnly = step == TutorialStep.FINISH)),
                moveIndex = 0, phase = Phase.PLAYER_TURN, selection = emptyList(),
                inventory = Inventory(Items.potions.associateWith { maxOf(1, state.inventory[it]) }),
                belt = TutorialStep.entries.filter { it <= step }.mapNotNull { it.item }.distinct(),
            )
            // A word that missed leaves holes, so the lesson's own letters come back, without its hazards.
            val letters = step.letters ?: if (again) TutorialStep.entries.last { it < step && it.letters != null }.letters else null
            if (letters == null) return shared
            var board = checkNotNull(Board.fromLetters(letters))
            // New ids, so the letters are seen to change, unless New letters has just dealt them.
            board = if (step == TutorialStep.FORGE && !again && state.board.tiles.map { it.letter } == board.tiles.map { it.letter }) state.board else board.copy(tiles = board.tiles.map { it.copy(id = it.id + state.board.nextId) }, nextId = state.board.nextId + board.size)
            // The tile the player forged is the one they get to spend.
            val forged = state.lastStrike?.forged?.firstOrNull()?.takeIf { step == TutorialStep.SPEND && it != StarKind.AURORA }
            step.stars.forEach { (at, kind) -> board = board.withStar(at, forged ?: kind) }
            if (!again) board = board.withHazard(step.rooted, Hazard.ROOTED, 9)
            return BattleState(
                enemy = shared.enemy, heroMaxHp = state.heroMaxHp, inventory = shared.inventory, belt = shared.belt, board = board, guardianGear = true,
                enemyHp = if (step == TutorialStep.FINISH) minOf(LAST_HP, maxOf(1, state.enemyHp)) else maxOf(FLOOR_HP, state.enemyHp),
                heroHp = maxOf(HERO_FLOOR, state.heroHp), turn = state.turn, eventCounter = state.eventCounter,
                scorch = if (step == TutorialStep.HEAL) state.scorch else 0, lastStrike = state.lastStrike, lastEnemy = state.lastEnemy,
                enemyHit = state.enemyHit, heroHit = state.heroHit,
            )
        }
    }
}
