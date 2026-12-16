package com.starwright.game.ui

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.starwright.game.logic.Achievement
import com.starwright.game.logic.BattleEngine
import com.starwright.game.logic.BattleSave
import com.starwright.game.logic.BattleState
import com.starwright.game.logic.Board
import com.starwright.game.logic.BoardShape
import com.starwright.game.logic.Campaign
import com.starwright.game.logic.Charm
import com.starwright.game.logic.Charms
import com.starwright.game.logic.EnemyDef
import com.starwright.game.logic.EnemyEvent
import com.starwright.game.logic.EnemyMove
import com.starwright.game.logic.Hazard
import com.starwright.game.logic.HeroStats
import com.starwright.game.logic.Inventory
import com.starwright.game.logic.Item
import com.starwright.game.logic.Items
import com.starwright.game.logic.Letters
import com.starwright.game.logic.Levels
import com.starwright.game.logic.Line
import com.starwright.game.logic.Loadout
import com.starwright.game.logic.Luck
import com.starwright.game.logic.Phase
import com.starwright.game.logic.Role
import com.starwright.game.logic.Speaker
import com.starwright.game.logic.StarKind
import com.starwright.game.logic.Stats
import com.starwright.game.logic.Story
import com.starwright.game.logic.StrikeEvent
import com.starwright.game.logic.StrikeLetter
import com.starwright.game.logic.Unlock
import com.starwright.game.logic.WordList
import com.starwright.game.ui.battle.fx.EnemyTiming
import com.starwright.game.ui.battle.fx.StrikeTiming
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

sealed interface Screen {
    data object Title : Screen
    data object Map : Screen
    data class Battle(val index: Int) : Screen
    data class Codex(val tab: CodexTab = CodexTab.CHARMS) : Screen
    data object Debug : Screen
    /** Debug only: plays any of Wren's clips, word attacks and enemy moves on a stage of their own. */
    data object AnimLab : Screen
}

/** The codex's pages: three on its tab bar, and the guide (items, celestial tiles, hazards) behind its help button. */
enum class CodexTab(val label: String) {
    CHARMS("Charms"), BESTIARY("Bestiary"), LOGBOOK("Logbook"), GUIDE("Guide"),
}

/** FLEE is Wren running from a battle the player chose to give up; PHASE is a finale's line as it changes. */
enum class SceneKind { INTRO, VICTORY, DEFEAT, FLEE, PHASE }

/**
 * A story scene around a battle. [index] -1 is the opening beat (title card, dissolve or collapse);
 * 0 and up walk through [lines]; [lines].size means the scene is finished and rewards are showing.
 * An intro with [walk] set opens with Wren walking on from the last fight instead of a title card.
 */
data class Scene(val kind: SceneKind, val lines: List<Line>, val index: Int = -1, val title: String = "", val walk: Boolean = false) {
    val inDialog: Boolean get() = index in lines.indices
    val done: Boolean get() = index >= lines.size
}

/** A battle the player left from the map button, waiting to be resumed exactly where it stood. */
data class PausedBattle(val index: Int, val state: BattleState)

/** What a battle earned, shown on the result card: charms, achievements, XP and any levels gained, or items given back. */
data class Rewards(
    val charms: List<Charm> = emptyList(),
    val achievements: List<Unlock> = emptyList(),
    val xp: Int = 0,
    val levelFrom: Int = 0,
    val levelTo: Int = 0,
    /** Items used in a lost battle, returned to the satchel. */
    val refunded: List<Item> = emptyList(),
) {
    val leveledUp: Boolean get() = levelTo > levelFrom
}

/** Presentation state: what is animating, and whether the player can act. */
data class Stage(
    val busy: Boolean = false,
    val strike: StrikeEvent? = null,
    /** Tiles currently flying at the enemy; hidden on the board. */
    val launched: Set<Long> = emptySet(),
    val enemyAct: EnemyEvent? = null,
    val scene: Scene? = null,
    val rewards: Rewards = Rewards(),
    /** An item waiting for the player to pick its tiles (Lantern Oil, Starseed); null when not picking. */
    val pick: ItemPick? = null,
    /** The shuffle preview: which square's tile each place shows. Null while the real board is up. */
    val shuffled: List<Int>? = null,
    /** The first shuffle preview ever explains itself. */
    val shuffleTip: Boolean = false,
)

/** The tiles picked so far for [item]. */
data class ItemPick(val item: Item, val picked: List<Int> = emptyList())

/** Debug-only options, and which sections of the debug screen and panel are open. */
data class DebugOptions(
    val skipScenes: Boolean = false,
    val panelOpen: Boolean = false,
    val open: Set<String> = setOf("battle", "panel.words"),
)

/**
 * Holds the whole game session and sequences battles so animations play out before the next step.
 * Lives across folding, unfolding and rotation.
 */
class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("starwright", Context.MODE_PRIVATE)
    private val random = Random(System.nanoTime())
    private var job: Job? = null


    private val _words = MutableStateFlow<WordList?>(null)
    val words: StateFlow<WordList?> = _words.asStateFlow()

    private val _screen = MutableStateFlow<Screen>(Screen.Title)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    /** Ids of every battle won at least once. Saves from before chapters counted chapter 1's cleared battles. */
    private val _beaten = MutableStateFlow(
        prefs.getString(KEY_BEATEN, null)?.split(",")?.filter { it.isNotBlank() }?.toSet()
            ?: Campaign.beatenFromCount(prefs.getInt(KEY_CLEARED, 0)),
    )
    val beaten: StateFlow<Set<String>> = _beaten.asStateFlow()

    private fun setBeaten(ids: Set<String>) {
        _beaten.value = ids
        prefs.edit { putString(KEY_BEATEN, ids.joinToString(",")) }
    }

    /** The chapter the map is showing; it starts at the furthest one open. */
    private val _mapChapter = MutableStateFlow(Campaign.latestOpen(_beaten.value).number)
    val mapChapter: StateFlow<Int> = _mapChapter.asStateFlow()

    fun showChapter(number: Int) {
        // Any chapter can be picked on the chart; a dark one just says what lights the way to it.
        Campaign.chapter(number) ?: return
        _mapChapter.value = number
    }

    /** After a win at [index], whether the next battle in the campaign is open. */
    fun hasNextBattle(index: Int): Boolean = Campaign.isOpen(index + 1, _beaten.value)

    private val _battle = MutableStateFlow<BattleState?>(null)
    val battle: StateFlow<BattleState?> = _battle.asStateFlow()

    private val _stage = MutableStateFlow(Stage())
    val stage: StateFlow<Stage> = _stage.asStateFlow()

    private val _inventory = MutableStateFlow(Inventory.decode(prefs.getString(KEY_INVENTORY, null)) ?: Inventory.STARTING)
    val inventory: StateFlow<Inventory> = _inventory.asStateFlow()

    private val _loadout = MutableStateFlow(Loadout.decode(prefs.getString(KEY_LOADOUT, null)))
    val loadout: StateFlow<Loadout> = _loadout.asStateFlow()

    private val _stats = MutableStateFlow(Stats.decode(prefs.getString(KEY_STATS, null)))
    val stats: StateFlow<Stats> = _stats.asStateFlow()

    /** Highest tier reached for each achievement (absent = none yet). */
    private val _achievements = MutableStateFlow(Achievement.decode(prefs.getString(KEY_ACHIEVEMENTS, null)))
    val achievements: StateFlow<Map<Achievement, Int>> = _achievements.asStateFlow()

    /** Achievement tiers waiting to be announced by the banner. */
    private val _banners = MutableStateFlow<List<Unlock>>(emptyList())
    val banners: StateFlow<List<Unlock>> = _banners.asStateFlow()

    /** Lifetime XP; Wren's level and battle stats come from it. Saves from before levels earn it for wins already won. */
    private val _xp = MutableStateFlow(if (prefs.contains(KEY_XP)) prefs.getInt(KEY_XP, 0) else backfillXp(_stats.value).also { xp ->
        prefs.edit { putInt(KEY_XP, xp) }
    })

    /** XP for the wins recorded before levels existed: full for each enemy's first win, half for the rest. */
    private fun backfillXp(stats: Stats): Int = stats.defeated.entries.sumOf { (id, wins) ->
        val enemy = Campaign.byId(id) ?: return@sumOf 0
        val number = Campaign.chapterOf(enemy)?.number ?: 1
        if (wins <= 0) 0 else Levels.xpForWin(number, enemy.role, true) + (wins - 1) * Levels.xpForWin(number, enemy.role, false)
    }
    val xp: StateFlow<Int> = _xp.asStateFlow()

    private val hero: HeroStats get() = Levels.stats(Levels.levelFor(_xp.value))

    /** Boards must give the player something to spell (checked against the word list once it's loaded). */
    private val playable: (Board) -> Boolean = { b -> _words.value?.isPlayable(b) ?: true }

    private val _debug = MutableStateFlow(DebugOptions())
    val debug: StateFlow<DebugOptions> = _debug.asStateFlow()

    private var carriedBoard: Board? = Board.decode(prefs.getString(KEY_BOARD, null))

    /** The board size new battles use: 4 × 4 unless the player picked 5 × 4. A paused battle keeps the board it had. */
    private val _boardShape = MutableStateFlow(BoardShape.entries.firstOrNull { it.name == prefs.getString(KEY_BOARD_SHAPE, null) } ?: BoardShape.DEFAULT)
    val boardShape: StateFlow<BoardShape> = _boardShape.asStateFlow()

    fun setBoardShape(shape: BoardShape) {
        _boardShape.value = shape
        prefs.edit { putString(KEY_BOARD_SHAPE, shape.name) }
    }

    /** Fair-dice history for drops; it carries from battle to battle. */
    private var luck: Luck = Luck.decode(prefs.getString(KEY_LUCK, null))

    /** The battle as the rules left it, ahead of any animation still catching up. This is what gets saved. */
    private var settled: BattleState? = null

    /** The place (in its chapter) of the fight Wren just won, when she walks on from it to this one. */
    private val _walkFrom = MutableStateFlow<Int?>(null)
    val walkFrom: StateFlow<Int?> = _walkFrom.asStateFlow()

    private val _paused = MutableStateFlow<PausedBattle?>(null)
    val paused: StateFlow<PausedBattle?> = _paused.asStateFlow()

    /** True while the "Leave the battle?" dialog is open. The enemy's next turn waits for it to close. */
    private val _leaveAsk = MutableStateFlow(false)
    val leaveAsk: StateFlow<Boolean> = _leaveAsk.asStateFlow()

    /** False while the app is in the background: battle timing waits, as if paused. */
    private val visible = MutableStateFlow(true)

    fun setAppVisible(isVisible: Boolean) {
        visible.value = isVisible
        if (!isVisible) saveBattle()
    }

    /** Like [delay], but the clock stops while the app is in the background. */
    private suspend fun beat(ms: Long) {
        var left = ms
        while (left > 0) {
            if (!visible.value) visible.first { it }
            val step = minOf(left, 40L)
            delay(step)
            left -= step
        }
    }

    init {
        viewModelScope.launch {
            _words.value = withContext(Dispatchers.IO) {
                app.assets.open("themes.txt").bufferedReader().useLines { themes ->
                    app.assets.open("words.txt").bufferedReader().useLines { WordList.parse(it, themes) }
                }
            }
        }
    }

    // ---- Navigation -----------------------------------------------------------------------

    fun openMap() { _screen.value = Screen.Map }
    fun openTitle() { _screen.value = Screen.Title }
    fun openCodex(tab: CodexTab = CodexTab.CHARMS) { _screen.value = Screen.Codex(tab) }
    fun openDebug() { _screen.value = Screen.Debug }
    fun openAnimLab() { _screen.value = Screen.AnimLab }

    /** True while the battle on screen was started from the debug screen: leaving it goes back there, not to the map. */
    private val _fromDebug = MutableStateFlow(false)
    val fromDebug: StateFlow<Boolean> = _fromDebug.asStateFlow()

    /** Where leaving a battle goes: the debug screen for a test battle, otherwise the map. */
    private val home: Screen get() = if (_fromDebug.value) Screen.Debug else Screen.Map

    /** Starts a battle from the map. The paused battle's own card resumes it; any other gives it up. */
    val preparing = MutableStateFlow<Int?>(null)
    val packed = MutableStateFlow(prefs.getString("packed", null)?.split(",")
        ?.mapNotNull { n -> Item.entries.find { it.name == n } }?.distinct()?.take(3) ?: Item.entries.take(3))
    val found = MutableStateFlow<Charm?>(null)
    val trailLoot = MutableStateFlow<List<Item>>(emptyList())

    fun pack(item: Item) {
        val current = packed.value
        packed.value = when {
            item in current -> current - item
            current.size < 3 -> current + item
            else -> return
        }
        prefs.edit { putString("packed", packed.value.joinToString(",") { it.name }) }
    }

    fun depart(index: Int) {
        preparing.value = null
        begin(index, Campaign.battles[index])
    }

    fun startBattle(index: Int) {
        if (!Campaign.isOpen(index, _beaten.value)) return
        // From the map it's a real battle again; walking on (or retrying) from a test battle stays a test.
        if (_screen.value !is Screen.Battle) _fromDebug.value = false
        if (_paused.value?.index == index) { resumeBattle(); return }
        preparing.value = index
    }

    private fun begin(index: Int, enemy: EnemyDef, setup: (BattleState) -> BattleState = { it }) {
        // Straight on from a won fight in the same chapter: the stage pans along the strip instead of cutting.
        val from = (_screen.value as? Screen.Battle)?.takeIf { _battle.value?.phase == Phase.VICTORY }?.let { Campaign.battles.getOrNull(it.index) }
        val chapter = Campaign.chapterOf(enemy)
        _walkFrom.value = from?.takeIf { Campaign.chapterOf(it) == chapter }?.let { prev -> chapter?.battles?.indexOfFirst { it.id == prev.id } }
        trailLoot.value = if (_walkFrom.value != null) _battle.value?.drops.orEmpty() else emptyList()
        job?.cancel()
        abandonPaused()
        _leaveAsk.value = false
        _lastUnlocked = emptyList()
        val state = setup(BattleEngine.start(enemy, random, _inventory.value, carriedBoard, _loadout.value.equipped, hero = hero, luck = luck, playable = playable, shape = _boardShape.value).copy(belt = packed.value))
        found.value = Charms.firstClearReward[enemy.id]?.takeIf { enemy.boss && it !in _loadout.value.owned && !_fromDebug.value }
        found.value?.let { giveCharm(it) }
        _battle.value = state
        _screen.value = Screen.Battle(index)
        updateStats { it.copy(seen = it.seen + enemy.id) }
        if (_debug.value.skipScenes) {
            _stage.value = Stage()
            settle(state)
            return
        }
        // Major encounters get their own title after the walk.
        val walking = _walkFrom.value != null
        val lines = Story.of(enemy).intro
        _stage.value = Stage(busy = true, scene = Scene(SceneKind.INTRO, lines, -1, introTitle(index), walk = walking))
        settle(state)
        job = viewModelScope.launch {
            if (walking) beat(WALK_MS)
            if (!walking || enemy.role != Role.REGULAR) {
                if (walking) _stage.update { it.copy(scene = it.scene?.copy(walk = false)) }
                beat(INTRO_TITLE_MS)
            }
            if (lines.isEmpty()) _stage.update { it.copy(busy = false, scene = null) }
            else _stage.update { s -> s.scene?.let { s.copy(scene = it.copy(index = 0)) } ?: s }
        }
    }

    /** "Chapter 2 · Battle 3", "Chapter 2 · Elite" or "Chapter 2 · Boss". */
    private fun introTitle(index: Int): String {
        val enemy = Campaign.battles.getOrNull(index) ?: return ""
        val chapter = Campaign.chapterOf(enemy) ?: return ""
        val place = when (enemy.role) {
            Role.ELITE -> "Elite"
            Role.BOSS, Role.FINALE -> "Boss"
            Role.REGULAR -> "Battle ${chapter.battles.filter { it.role == Role.REGULAR }.indexOfFirst { it.id == enemy.id } + 1}"
        }
        return "Chapter ${chapter.number} · $place"
    }

    /** Back to the map once the battle is decided (or given up). Nothing is left to resume. */
    fun leaveBattle() {
        job?.cancel()
        _leaveAsk.value = false
        _battle.value = null
        _stage.value = Stage()
        _screen.value = home
        settled = null
        saveBattle()
    }

    /**
     * The map button (or Back) during a battle. After the result is in it simply leaves; mid-fight it asks
     * whether to pause or run away; while Wren is already running it skips to the map.
     */
    fun askLeave() {
        val scene = _stage.value.scene
        when {
            _leaveAsk.value -> _leaveAsk.value = false
            scene?.kind == SceneKind.VICTORY || scene?.kind == SceneKind.DEFEAT -> leaveBattle()
            scene?.kind == SceneKind.FLEE -> skipScene()
            // The deciding word is still flying: the ending is a moment away, so let it play.
            settled?.isOver == true -> Unit
            settled != null -> _leaveAsk.value = true
            else -> leaveBattle()
        }
    }

    fun cancelLeave() { _leaveAsk.value = false }

    /** Leaves for the map with the battle saved exactly as it stands; the map offers to resume it. */
    fun pauseBattle() {
        // Stop the held enemy turn before closing the dialog, or it would get to act on the way out.
        job?.cancel()
        _leaveAsk.value = false
        val index = (_screen.value as? Screen.Battle)?.index ?: return
        val state = settled ?: return
        saveBattle(paused = true)
        _paused.value = PausedBattle(index, state)
        _battle.value = null
        _stage.value = Stage()
        settled = null
        _screen.value = home
    }

    /** Back into the paused battle, at the same board, turn and story line. */
    fun resumeBattle() {
        if (_paused.value == null) return
        _paused.value = null
        val (state, index, meta) = readSave() ?: return
        enterSaved(state, index, meta)
        saveBattle()
    }

    /** Gives up the paused battle without playing it: the board carries on, items used stay used. */
    private fun abandonPaused() {
        val p = _paused.value ?: return
        _paused.value = null
        saveBoard(p.state.board)
        prefs.edit { remove(KEY_BATTLE); remove(KEY_BATTLE_STAGE) }
    }

    /**
     * Gives up the battle: Wren turns and runs, the enemy gets the last word, and the screen fades to the map.
     * Nothing is saved from here on, so closing the app mid-escape still ends on the map. The board carries
     * on to the next battle; items already used stay used.
     */
    fun runAway() {
        val state = settled ?: return
        if (state.isOver) return
        // As with pausing: cancel the held enemy turn first, so the enemy gets no parting hit.
        job?.cancel()
        _leaveAsk.value = false
        saveBoard(state.board)
        // Anything the enemy stole comes back with her.
        if (state.stolen.isNotEmpty()) {
            val inv = state.stolen.fold(_inventory.value) { i, item -> i.add(item) }
            _inventory.value = inv
            prefs.edit { putString(KEY_INVENTORY, inv.encode()) }
        }
        settled = null
        saveBattle()
        _battle.value = state.copy(selection = emptyList(), message = "Wren runs for it!")
        val lines = Story.of(state.enemy).flee
        _stage.value = Stage(busy = true, scene = Scene(SceneKind.FLEE, lines, -1))
        job = viewModelScope.launch {
            beat(FLEE_RUN_MS)
            if (_debug.value.skipScenes || lines.isEmpty()) finishFlee()
            else _stage.update { s -> s.scene?.let { s.copy(scene = it.copy(index = 0)) } ?: s }
        }
    }

    /** The last line of the escape is read: fade out, then the map. */
    private suspend fun finishFlee() {
        _stage.update { s -> s.scene?.let { s.copy(scene = it.copy(index = it.lines.size)) } ?: s }
        beat(FLEE_FADE_MS)
        leaveBattle()
    }

    fun retry() { (_screen.value as? Screen.Battle)?.let { startBattle(it.index) } }

    // ---- Story scenes ---------------------------------------------------------------------

    /** Next line of dialogue; past the last line, the scene ends (intro) or the result card shows. */
    fun advanceScene() {
        val scene = _stage.value.scene ?: return
        if (scene.index < 0) return
        if (scene.done) return
        val next = scene.copy(index = scene.index + 1)
        when {
            next.done && scene.kind == SceneKind.INTRO -> _stage.value = _stage.value.copy(busy = false, scene = null)
            next.done && scene.kind == SceneKind.PHASE -> _stage.value = _stage.value.copy(scene = null)
            next.done && scene.kind == SceneKind.FLEE -> { job?.cancel(); job = viewModelScope.launch { finishFlee() } }
            else -> _stage.value = _stage.value.copy(scene = next)
        }
        saveBattle()
    }

    /** Tapping during the walk to the next fight skips straight to the foe's first line. */
    fun skipWalk() {
        val scene = _stage.value.scene ?: return
        if (scene.kind != SceneKind.INTRO || !scene.walk || scene.index >= 0) return
        job?.cancel()
        if (scene.lines.isEmpty()) _stage.update { it.copy(busy = false, scene = null) }
        else _stage.update { it.copy(scene = scene.copy(index = 0)) }
        saveBattle()
    }

    fun skipScene() {
        val scene = _stage.value.scene ?: return
        if (scene.kind == SceneKind.FLEE) {
            if (!scene.done) { job?.cancel(); job = viewModelScope.launch { finishFlee() } }
            return
        }
        if (scene.kind == SceneKind.PHASE) {
            _stage.value = _stage.value.copy(scene = null)
            return
        }
        if (scene.kind == SceneKind.INTRO) {
            job?.cancel()
            _stage.value = _stage.value.copy(busy = false, scene = null)
        } else {
            _stage.value = _stage.value.copy(scene = scene.copy(index = scene.lines.size))
        }
        saveBattle()
    }

    // ---- Battle input ---------------------------------------------------------------------

    private val canAct: Boolean get() = !_stage.value.busy && !_leaveAsk.value && _stage.value.pick == null && _battle.value?.phase == Phase.PLAYER_TURN

    /** Picking tiles for an item: the board is otherwise paused for input. */
    private val canPick: Boolean get() = _stage.value.pick != null && !_stage.value.busy && !_leaveAsk.value && _battle.value?.phase == Phase.PLAYER_TURN

    private fun syncInventory(state: BattleState?) {
        val inv = state?.inventory ?: return
        if (inv != _inventory.value) {
            _inventory.value = inv
            prefs.edit { putString(KEY_INVENTORY, inv.encode()) }
            updateStats { it.noteInventory(inv) }
        }
    }

    private fun setBattle(state: BattleState) {
        _battle.value = state
        syncInventory(state)
        settle(state)
    }

    /** Records [state] as where the battle stands, and saves it. */
    private fun settle(state: BattleState) {
        settled = state
        saveBattle()
    }

    fun tapTile(position: Int) {
        if (canPick) { pickTile(position); return }
        if (canAct) _battle.value?.let { setBattle(BattleEngine.toggleTile(it, position)) }
    }

    /** Toggles a tile in the item's pick; reaching the item's limit uses it at once. */
    private fun pickTile(position: Int) {
        val state = _battle.value ?: return
        val pick = _stage.value.pick ?: return
        if (position !in pick.picked && !BattleEngine.canPick(state, pick.item, position)) return
        val next = if (position in pick.picked) pick.picked - position else pick.picked + position
        _stage.update { it.copy(pick = pick.copy(picked = next)) }
        if (next.size >= BattleEngine.pickLimit(pick.item)) confirmPick()
    }

    /** Uses the picking item on the tiles picked so far. */
    fun confirmPick() {
        val pick = _stage.value.pick ?: return
        if (pick.picked.isEmpty()) return
        _stage.update { it.copy(pick = null) }
        val before = _battle.value ?: return
        val after = BattleEngine.useItem(before, pick.item, pick.picked)
        if (after === before) return
        setBattle(after)
        updateStats { it.copy(itemsUsed = it.itemsUsed + 1) }
    }

    fun cancelPick() { _stage.update { it.copy(pick = null) } }
    fun tapWordLetter(index: Int) { if (canAct) _battle.value?.let { setBattle(BattleEngine.removeLetter(it, index)) } }
    fun clearWord() { if (canAct) _battle.value?.let { setBattle(BattleEngine.clearSelection(it)) } }

    /** Shows the tiles in a new order, to help spot words. The board itself doesn't change. */
    fun shuffle() {
        if (!canAct) return
        val state = _battle.value ?: return
        val first = !prefs.getBoolean(KEY_SHUFFLE_TIP, false)
        if (first) prefs.edit { putBoolean(KEY_SHUFFLE_TIP, true) }
        _stage.update { it.copy(shuffled = BattleEngine.previewOrder(state.board, random, it.shuffled), shuffleTip = it.shuffleTip || first) }
        updateStats { it.copy(shuffles = it.shuffles + 1) }
    }

    /** Ends the shuffle preview: the tiles go back to their squares, with the word still selected. */
    fun backToBoard() { _stage.update { it.copy(shuffled = null, shuffleTip = false) } }

    fun useItem(item: Item) {
        // A picking item's own button finishes (or cancels) the pick.
        _stage.value.pick?.let { pick ->
            if (pick.item == item) { if (pick.picked.isEmpty()) cancelPick() else confirmPick() }
            return
        }
        if (!canAct) return
        val before = _battle.value ?: return
        // Items that need tiles (Starseed, or Lantern Oil with more hazards than it can cleanse) wait for a pick.
        if (BattleEngine.canUse(before, item) && BattleEngine.needsPick(before, item)) {
            backToBoard()
            _stage.update { it.copy(pick = ItemPick(item)) }
            return
        }
        val after = BattleEngine.useItem(before, item)
        if (after === before) return
        // Whatever changes tiles is seen happening on the real board.
        if (after.board != before.board) backToBoard()
        setBattle(after)
        updateStats { it.copy(itemsUsed = it.itemsUsed + 1) }
    }

    fun cast() {
        if (!canAct) return
        // Nothing is cast from a preview: the player sees where the word really sits first.
        if (_stage.value.shuffled != null) { backToBoard(); return }
        val words = _words.value ?: return
        val before = _battle.value ?: return
        val after = BattleEngine.cast(before, words, random, playable)
        if (after === before) return
        val strike = after.lastStrike ?: return
        updateStats { it.afterStrike(strike) }
        settle(after)
        playStrike(strike, before.copy(selection = emptyList()), after)
    }

    /** Plays a word attack: tiles fly, the hit lands at impact, then the enemy (or the ending) follows. */
    private fun playStrike(strike: StrikeEvent, during: BattleState?, after: BattleState?) {
        job?.cancel()
        _stage.value = _stage.value.copy(busy = true, strike = strike, launched = strike.letters.map { it.tileId }.toSet())
        during?.let { _battle.value = it }
        job = viewModelScope.launch {
            beat(StrikeTiming.impactMs(strike).toLong())
            after?.let { setBattle(it) }
            _stage.update { it.copy(launched = emptySet()) }
            beat((StrikeTiming.totalMs(strike) - StrikeTiming.impactMs(strike)).toLong())
            _stage.update { it.copy(strike = null) }
            when (after?.phase) {
                Phase.ENEMY_TURN -> {
                    // A finale that just passed into its second phase says its line before it acts.
                    if (strike.phaseShift) after.currentPhase?.let { phase ->
                        _stage.update { it.copy(scene = Scene(SceneKind.PHASE, listOf(Line(Speaker.ENEMY, phase.line)), 0)) }
                        _stage.first { it.scene == null }
                    }
                    runEnemyTurn()
                }
                Phase.VICTORY -> runEnding()
                else -> _stage.update { it.copy(busy = false) }
            }
        }
    }

    fun newLetters() {
        if (!canAct) return
        backToBoard()
        val after = BattleEngine.newLetters(_battle.value ?: return, random, playable)
        setBattle(after)
        updateStats { it.copy(newLetters = it.newLetters + 1) }
        _stage.update { it.copy(busy = true) }
        job?.cancel()
        job = viewModelScope.launch {
            beat(650)
            runEnemyTurn()
        }
    }

    private suspend fun runEnemyTurn() {
        // The leave dialog holds the fight: the enemy doesn't act until it closes.
        if (_leaveAsk.value) _leaveAsk.first { !it }
        val before = _battle.value ?: return
        if (before.phase != Phase.ENEMY_TURN) { _stage.update { it.copy(busy = false) }; return }
        val after = BattleEngine.enemyTurn(before, random)
        // It burned out before it could move: the win plays without an attack.
        if (after.phase == Phase.VICTORY) {
            settle(after)
            setBattle(after)
            beat(500)
            runEnding()
            return
        }
        val event = after.lastEnemy ?: return
        settle(after)
        playEnemy(event) { setBattle(after) }
        if (after.phase == Phase.DEFEAT) runEnding() else _stage.update { it.copy(busy = false) }
    }

    private suspend fun playEnemy(event: EnemyEvent, atImpact: () -> Unit) {
        val timing = EnemyTiming.of(event.move)
        beat(250)
        _stage.update { it.copy(busy = true, enemyAct = event) }
        beat(timing.windupMs.toLong())
        atImpact()
        beat((timing.durationMs - timing.windupMs).toLong())
        _stage.update { it.copy(enemyAct = null) }
    }

    /** Victory or defeat: record it, play the opening beat, then the dialogue, then the result card. */
    private suspend fun runEnding() {
        val state = _battle.value ?: return
        val won = state.phase == Phase.VICTORY
        val rewards = recordResult(state)
        val story = Story.of(state.enemy)
        val scene = Scene(if (won) SceneKind.VICTORY else SceneKind.DEFEAT, if (won) story.victory else story.defeat, -1)
        _stage.value = _stage.value.copy(busy = true, scene = scene, rewards = rewards)
        saveBattle()
        beat(if (won) OUTRO_DISSOLVE_MS else OUTRO_COLLAPSE_MS)
        _stage.update { s -> s.scene?.let { s.copy(scene = it.copy(index = if (_debug.value.skipScenes) it.lines.size else 0)) } ?: s }
        saveBattle()
    }

    private fun recordResult(state: BattleState): Rewards {
        updateStats { it.afterBattle(state) }
        if (state.phase != Phase.VICTORY) return Rewards(refunded = refund(state))
        saveBoard(state.board)
        luck = state.luck
        prefs.edit { putString(KEY_LUCK, luck.encode()) }
        if (state.enemy.id !in _beaten.value) {
            setBeaten(_beaten.value + state.enemy.id)
            Campaign.chapterOf(state.enemy)?.let { c -> if (Campaign.isRelit(c, _beaten.value)) _mapChapter.value = Campaign.latestOpen(_beaten.value).number }
        }
        val firstClear = (_stats.value.defeated[state.enemy.id] ?: 0) == 1
        val charm = Charms.firstClearReward[state.enemy.id]?.takeIf { firstClear && it !in _loadout.value.owned }
        charm?.let { giveCharm(it) }
        val chapterNumber = Campaign.chapterOf(state.enemy)?.number ?: 1
        val gained = Levels.xpForWin(chapterNumber, state.enemy.role, firstClear)
        val levelFrom = Levels.levelFor(_xp.value)
        _xp.value += gained
        prefs.edit { putInt(KEY_XP, _xp.value) }
        return Rewards(
            charms = listOfNotNull(charm),
            achievements = _lastUnlocked.also { _lastUnlocked = emptyList() },
            xp = gained,
            levelFrom = levelFrom,
            levelTo = Levels.levelFor(_xp.value),
        )
    }

    /** A lost battle gives back the items used in it, so a hard fight can't drain the satchel. */
    private fun refund(state: BattleState): List<Item> {
        val back = state.spent + state.stolen
        if (back.isEmpty()) return emptyList()
        val inv = back.fold(_inventory.value) { i, item -> i.add(item) }
        _inventory.value = inv
        prefs.edit { putString(KEY_INVENTORY, inv.encode()) }
        // The saved battle carries the returned items too, so reopening on the result card doesn't undo them.
        settled = settled?.copy(inventory = inv, spent = emptyList(), stolen = emptyList())
        _battle.update { it?.copy(inventory = inv, spent = emptyList(), stolen = emptyList()) }
        return back
    }

    // ---- Progress -------------------------------------------------------------------------

    private var _lastUnlocked: List<Unlock> = emptyList()

    private fun updateStats(change: (Stats) -> Stats) {
        val stats = change(_stats.value)
        _stats.value = stats
        prefs.edit { putString(KEY_STATS, stats.encode()) }
        val fresh = Achievement.newlyReached(stats, _achievements.value)
        if (fresh.isEmpty()) return
        val all = _achievements.value + fresh.groupBy { it.achievement }.mapValues { (_, u) -> u.maxOf { it.tier } }
        _achievements.value = all
        prefs.edit { putString(KEY_ACHIEVEMENTS, Achievement.encode(all)) }
        // When several tiers of one ladder are reached at once, announce only the highest.
        val highest = fresh.groupBy { it.achievement }.map { (_, u) -> u.maxBy { it.tier } }
        _banners.update { it + highest }
        _lastUnlocked = _lastUnlocked + highest
        fresh.mapNotNull { it.reward }.forEach { giveCharm(it) }
    }

    fun dismissBanner() { _banners.update { it.drop(1) } }

    private fun giveCharm(charm: Charm) = setLoadout(_loadout.value.give(charm))

    /** Swaps [incoming] onto Wren's cord in [outgoing]'s place. */
    fun swapCharm(outgoing: Charm, incoming: Charm) {
        setLoadout(_loadout.value.swap(outgoing, incoming))
        updateStats { it.noteLoadout(_loadout.value) }
    }

    fun toggleCharm(charm: Charm) {
        setLoadout(_loadout.value.toggle(charm))
        updateStats { it.noteLoadout(_loadout.value) }
    }

    private fun setLoadout(loadout: Loadout) {
        _loadout.value = loadout
        prefs.edit { putString(KEY_LOADOUT, loadout.encode()) }
    }

    private fun saveBoard(board: Board) {
        val carried = board.clearHazards()
        carriedBoard = carried
        prefs.edit { putString(KEY_BOARD, carried.encode()) }
    }

    fun resetProgress() {
        setBeaten(emptySet())
        _mapChapter.value = 1
        _xp.value = 0
        packed.value = Item.entries.take(3)
        _inventory.value = Inventory.STARTING
        carriedBoard = null
        settled = null
        _paused.value = null
        prefs.edit {
            remove("packed")
            remove(KEY_CLEARED)
            putInt(KEY_XP, 0)
            putString(KEY_INVENTORY, Inventory.STARTING.encode())
            remove(KEY_BOARD)
            remove(KEY_SHUFFLE_TIP)
            remove(KEY_BATTLE)
            remove(KEY_BATTLE_STAGE)
        }
    }

    // ---- Debug tools ----------------------------------------------------------------------

    fun debugToggleSkipScenes() = _debug.update { it.copy(skipScenes = !it.skipScenes) }
    fun debugTogglePanel() = _debug.update { it.copy(panelOpen = !it.panelOpen) }
    fun debugToggleSection(key: String) = _debug.update { it.copy(open = if (key in it.open) it.open - key else it.open + key) }

    /** For each attack tier (0 plain to 5 Supernova), a word on the current board that casts at it, or null. */
    suspend fun debugWordsByTier(state: BattleState): List<List<Int>?> {
        val words = _words.value ?: return List(6) { null }
        return withContext(Dispatchers.Default) { com.starwright.game.logic.WordFinder.byTier(state, words, random) }
    }

    /** Selects [positions] as the word being spelled (replacing any word in progress). */
    fun debugSelect(positions: List<Int>) {
        if (!canAct) return
        val s = _battle.value ?: return
        if (positions.any { it !in s.board.tiles.indices || !s.board[it].selectable }) return
        setBattle(s.copy(selection = positions))
    }

    fun debugUnlockAllBattles() = setBeaten(Campaign.battles.map { it.id }.toSet())

    fun debugFillItems() {
        val inv = Item.entries.fold(_inventory.value) { i, item -> i.add(item, Items.CAP) }
        _inventory.value = inv
        prefs.edit { putString(KEY_INVENTORY, inv.encode()) }
        _battle.value?.let { setBattle(it.copy(inventory = inv)) }
        updateStats { it.noteInventory(inv) }
    }

    fun debugAddXp(amount: Int) {
        _xp.value = (_xp.value + amount).coerceIn(0, Levels.xpToReach(Levels.MAX))
        prefs.edit { putInt(KEY_XP, _xp.value) }
    }

    fun debugGiveAllCharms() = setLoadout(Charm.entries.fold(_loadout.value) { l, c -> l.give(c) })

    fun debugResetStats() {
        _stats.value = Stats(); _achievements.value = emptyMap()
        prefs.edit { remove(KEY_STATS); remove(KEY_ACHIEVEMENTS) }
    }

    fun debugUnlockAchievements() {
        val all = Achievement.everything()
        _achievements.value = all
        prefs.edit { putString(KEY_ACHIEVEMENTS, Achievement.encode(all)) }
        all.keys.flatMap { it.rewards.values }.forEach { giveCharm(it) }
    }

    /** Starts any enemy with custom health and an optional custom board (16 or 20 letters, Q = Qu; that sets its size). */
    fun debugStartBattle(enemyIndex: Int, heroHp: Int, enemyHpPct: Int, letters: String) {
        val enemy = Campaign.battles.getOrNull(enemyIndex) ?: return
        val custom = Board.fromLetters(letters)
        _fromDebug.value = true
        begin(enemyIndex, enemy) { s ->
            s.copy(
                heroHp = heroHp.coerceIn(1, s.heroMaxHp),
                enemyHp = (enemy.maxHp * enemyHpPct / 100).coerceIn(1, enemy.maxHp),
                board = custom ?: s.board,
            )
        }
    }

    private fun debugEdit(change: (BattleState) -> BattleState) {
        if (_stage.value.busy && _stage.value.scene == null) return
        _battle.value?.let { setBattle(change(it)) }
    }

    fun debugHeroHp(hp: Int) = debugEdit { it.copy(heroHp = hp.coerceIn(1, it.heroMaxHp)) }
    fun debugEnemyHp(hp: Int) = debugEdit { it.copy(enemyHp = hp.coerceIn(1, it.enemy.maxHp)) }
    fun debugToggleInvincible() = debugEdit { it.copy(invincible = !it.invincible) }
    fun debugForceMove(move: EnemyMove) = debugEdit { it.copy(forcedMove = move) }
    fun debugClearHazards() = debugEdit { it.copy(board = it.board.clearHazards()) }

    /** Applies a star to the selected tiles, or to a random plain tile when nothing is selected. */
    fun debugStar(kind: StarKind?) = debugEdit { s ->
        val targets = s.selection.ifEmpty { listOfNotNull(s.board.tiles.indices.filter { !s.board[it].lit }.randomOrNull(random)) }
        s.copy(board = targets.fold(s.board) { b, p -> b.withStar(p, kind) }, selection = emptyList())
    }

    fun debugHazard(hazard: Hazard) = debugEdit { s ->
        val free = if (hazard == Hazard.FROZEN) BattleEngine.pickTargets(s.board, 1, random, hazard) else s.board.tiles.indices.filter { s.board[it].hazard == null }.shuffled(random).take(1)
        val targets = s.selection.ifEmpty { free }.filter { hazard != Hazard.FROZEN || s.board[it].lit }
        s.copy(board = s.board.withHazard(targets, hazard, hazardTurns = if (hazard == Hazard.ROOTED) 2 else Board.HAZARD_TURNS), selection = emptyList())
    }

    fun debugBoard(letters: String) = debugEdit { s -> Board.fromLetters(letters)?.let { s.copy(board = it, selection = emptyList()) } ?: s }

    fun debugWin() {
        val s = _battle.value ?: return
        if (s.isOver || _stage.value.busy) return
        val (drops, after) = BattleEngine.rollDrops(s, random)
        setBattle(s.copy(enemyHp = 0, phase = Phase.VICTORY, drops = drops, luck = after, inventory = s.inventory.addAll(drops), selection = emptyList()))
        job = viewModelScope.launch { runEnding() }
    }

    fun debugLose() {
        val s = _battle.value ?: return
        if (s.isOver || _stage.value.busy) return
        setBattle(s.copy(heroHp = 0, phase = Phase.DEFEAT, selection = emptyList()))
        job = viewModelScope.launch { runEnding() }
    }

    /** Plays an attack animation for any word and damage without changing the battle. */
    fun debugPlayStrike(word: String, damage: Int, star: StarKind? = null) {
        if (_stage.value.busy || _battle.value == null) return
        val fake = fakeStrike(word, damage, star) ?: return
        playStrike(fake, null, null)
    }

    /** Plays an enemy move animation without changing the battle. */
    fun debugPlayEnemyMove(move: EnemyMove) {
        val battle = _battle.value ?: return
        if (_stage.value.busy) return
        val targets = battle.board.tiles.indices.shuffled(random).take(3)
        val event = EnemyEvent(-System.nanoTime(), move, listOf(3, 3, 3).take(if (move is EnemyMove.Flurry) move.hits else 1), 0, 0, targets, 0)
        job?.cancel()
        job = viewModelScope.launch {
            playEnemy(event) {}
            _stage.update { it.copy(busy = false) }
        }
    }

    fun debugReplayIntro() {
        val s = _battle.value ?: return
        val index = (_screen.value as? Screen.Battle)?.index ?: 0
        _stage.value = Stage(busy = true, scene = Scene(SceneKind.INTRO, Story.of(s.enemy).intro, -1, introTitle(index)))
        job?.cancel()
        job = viewModelScope.launch {
            beat(INTRO_TITLE_MS)
            _stage.update { st -> st.scene?.let { st.copy(scene = it.copy(index = 0)) } ?: st }
        }
    }

    // ---- Saving a battle in progress -------------------------------------------------------

    /**
     * Saves the battle (as the rules left it) and where its story scene is, so closing the app mid-fight and
     * reopening it continues exactly there. With no battle on screen, clears the save.
     */
    private fun saveBattle(paused: Boolean = false) {
        // A paused battle's save stays put while the player is elsewhere.
        if (_paused.value != null && _screen.value !is Screen.Battle) return
        val state = settled
        val index = (_screen.value as? Screen.Battle)?.index
        if (state == null || index == null) {
            prefs.edit { remove(KEY_BATTLE); remove(KEY_BATTLE_STAGE) }
            return
        }
        val stage = _stage.value
        val meta = buildList {
            add("index=$index")
            if (paused) add("paused=1")
            stage.scene?.let { scene ->
                when (scene.kind) {
                    SceneKind.INTRO -> add("intro=${scene.index.coerceAtLeast(0)}")
                    SceneKind.FLEE, SceneKind.PHASE -> Unit
                    SceneKind.VICTORY, SceneKind.DEFEAT -> {
                        add("ended=${scene.kind.name}")
                        add("charms=" + stage.rewards.charms.joinToString(",") { it.name })
                        add("unlocks=" + stage.rewards.achievements.joinToString(",") { "${it.achievement.name}:${it.tier}" })
                        add("xp=${stage.rewards.xp}")
                        add("levels=${stage.rewards.levelFrom}:${stage.rewards.levelTo}")
                        add("refunded=" + stage.rewards.refunded.joinToString(",") { it.name })
                    }
                }
            }
        }.joinToString(";")
        prefs.edit {
            putString(KEY_BATTLE, BattleSave.encode(state))
            putString(KEY_BATTLE_STAGE, meta)
        }
    }

    /** The battle saved by [saveBattle], its place in the chapter, and where its story scene was. */
    private fun readSave(): Triple<BattleState, Int, Map<String, String>>? {
        val state = BattleSave.decode(prefs.getString(KEY_BATTLE, null)) { id -> Campaign.byId(id) } ?: return null
        val meta = prefs.getString(KEY_BATTLE_STAGE, null).orEmpty().split(";")
            .mapNotNull { kv -> kv.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
        val index = meta["index"]?.toIntOrNull()?.takeIf { Campaign.battles.getOrNull(it)?.id == state.enemy.id }
            ?: Campaign.indexOf(state.enemy).takeIf { it >= 0 } ?: return null
        return Triple(state, index, meta)
    }

    /** At launch: a battle that was on screen reopens; one paused from the map waits there to be resumed. */
    private fun restoreBattle() {
        val (state, index, meta) = readSave() ?: return
        if (meta["paused"] == "1") _paused.value = PausedBattle(index, state)
        else enterSaved(state, index, meta)
    }

    /** Puts a saved battle on screen: same board, health, turn and scene; a pending enemy turn plays out. */
    private fun enterSaved(state: BattleState, index: Int, meta: Map<String, String>) {
        job?.cancel()
        settled = state
        _battle.value = state
        _screen.value = Screen.Battle(index)
        syncInventory(state)
        val story = Story.of(state.enemy)
        val ended = meta["ended"]?.let { k -> listOf(SceneKind.VICTORY, SceneKind.DEFEAT).firstOrNull { it.name == k } }
        when {
            ended != null -> {
                val lines = if (ended == SceneKind.VICTORY) story.victory else story.defeat
                val rewards = Rewards(
                    charms = meta["charms"].orEmpty().split(",").mapNotNull { n -> Charm.entries.firstOrNull { it.name == n } },
                    achievements = meta["unlocks"].orEmpty().split(",").mapNotNull { u ->
                        val (name, tier) = u.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
                        val a = Achievement.named(name) ?: return@mapNotNull null
                        tier.toIntOrNull()?.let { Unlock(a, it.coerceIn(a.goals.indices)) }
                    },
                    xp = meta["xp"]?.toIntOrNull() ?: 0,
                    levelFrom = meta["levels"]?.substringBefore(":")?.toIntOrNull() ?: 0,
                    levelTo = meta["levels"]?.substringAfter(":")?.toIntOrNull() ?: 0,
                    refunded = meta["refunded"].orEmpty().split(",").mapNotNull { n -> Item.entries.firstOrNull { it.name == n } },
                )
                _stage.value = Stage(scene = Scene(ended, lines, lines.size), rewards = rewards)
            }
            // The deciding word landed but the result wasn't recorded yet: play the ending now.
            state.isOver -> job = viewModelScope.launch { runEnding() }
            meta["intro"] != null && story.intro.isNotEmpty() -> {
                val line = (meta["intro"]?.toIntOrNull() ?: 0).coerceIn(0, story.intro.lastIndex)
                _stage.value = Stage(busy = true, scene = Scene(SceneKind.INTRO, story.intro, line, introTitle(index)))
            }
            state.phase == Phase.ENEMY_TURN -> {
                _stage.value = Stage(busy = true)
                job = viewModelScope.launch { beat(RESUME_ENEMY_MS); runEnemyTurn() }
            }
            else -> _stage.value = Stage()
        }
    }

    init {
        // Last, so every field above is ready before a restored battle starts playing.
        restoreBattle()
    }

    private companion object {
        const val KEY_BATTLE = "battle_in_progress"
        const val KEY_BATTLE_STAGE = "battle_in_progress_stage"
        const val RESUME_ENEMY_MS = 600L
        /** Wren's turn-and-run, then the fade to the map after the last line. */
        const val FLEE_RUN_MS = 1300L
        const val FLEE_FADE_MS = 650L
        /** Old saves: how many chapter 1 battles were cleared (read once, then replaced by [KEY_BEATEN]). */
        const val KEY_CLEARED = "chapter1_cleared"
        const val KEY_BEATEN = "beaten"
        const val KEY_INVENTORY = "inventory"
        const val KEY_BOARD = "board"
        /** Set once the shuffle preview has explained itself. */
        const val KEY_SHUFFLE_TIP = "shuffle_tip"
        const val KEY_BOARD_SHAPE = "board_shape"
        const val KEY_LOADOUT = "loadout"
        const val KEY_STATS = "stats"
        const val KEY_ACHIEVEMENTS = "achievements"
        const val KEY_LUCK = "luck"
        const val KEY_XP = "xp"
        const val INTRO_TITLE_MS = 2200L
        /** Walking on to the next fight: the camera's pan (Stage's WALK_PAN_MS) and a moment for the foe to settle. */
        const val WALK_MS = 1800L
        const val OUTRO_DISSOLVE_MS = 1700L
        const val OUTRO_COLLAPSE_MS = 1400L
    }
}

/**
 * A word attack for the animation tools: [word] landing for [damage], with [star] on its first letter. It changes
 * nothing in a battle; the effects just play.
 */
fun fakeStrike(word: String, damage: Int, star: StarKind? = null): StrikeEvent? = fakeStrike(word, damage, listOfNotNull(star))

/**
 * A word attack for the animation tools with several celestial tiles: [stars] go on the word's letters in order, one each
 * (two or more kinds fuse). A word shorter than the list keeps the first stars that fit.
 */
fun fakeStrike(word: String, damage: Int, stars: List<StarKind>): StrikeEvent? {
    val letters = word.uppercase().filter { it in 'A'..'Z' }.mapIndexed { i, c ->
        val star = stars.getOrNull(i)
        StrikeLetter(Letters.face(c), c, Letters.power(c) + (star?.bonus ?: 0), star, -1L - i)
    }
    if (letters.isEmpty()) return null
    val echoes = List(letters.count { it.star == StarKind.METEOR }) { (damage + 1) / 2 }
    return StrikeEvent(-System.nanoTime(), word.uppercase(), letters, damage, echoes,
        com.starwright.game.logic.DamageParts(0, 100), com.starwright.game.logic.WordInfo(true),
        0, 0, 0, 0, emptyList(), false, 0, tier = StrikeTiming.tier(damage))
}
