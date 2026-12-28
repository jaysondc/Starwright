package com.starwright.game.ui

import android.app.Application
import android.content.Context
import com.starwright.game.ui.battle.TileSettings
import com.starwright.game.ui.battle.TileMotion
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.starwright.game.logic.*
import com.starwright.game.ui.art.wren.WrenRig
import kotlinx.coroutines.channels.Channel
import com.starwright.game.ui.battle.fx.EnemyTiming
import com.starwright.game.ui.battle.BossIntros
import com.starwright.game.ui.battle.KillBeat
import com.starwright.game.ui.battle.KillPlan
import com.starwright.game.ui.battle.finisher.FinisherShow
import com.starwright.game.ui.battle.finisher.Finishers
import com.starwright.game.ui.battle.KillingBlows
import com.starwright.game.ui.battle.WrenCallouts
import com.starwright.game.ui.battle.fx.AidEvent
import com.starwright.game.ui.battle.fx.AidTiming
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
 * [once] names a one-time scene among the lines, remembered when they have been read or skipped.
 * [met] shortens the intro of a boss Wren has faced before. [cutscene] is playing over everything now; [ahead] is one that
 * plays once the first [aheadAt] lines have been read or skipped.
 */
data class Scene(val kind: SceneKind, val lines: List<Line>, val index: Int = -1, val title: String = "", val walk: Boolean = false, val once: String? = null, val met: Boolean = false,
                 val cutscene: Cutscene? = null, val ahead: Cutscene? = null, val aheadAt: Int = 0) {
    val inDialog: Boolean get() = cutscene == null && index in lines.indices
    val done: Boolean get() = cutscene == null && ahead == null && index >= lines.size

    /** This scene at [index], or at the cutscene that comes first. */
    fun at(index: Int): Scene = if (ahead != null && index >= aheadAt) copy(index = aheadAt, cutscene = ahead, ahead = null) else copy(index = index)

    /** The cutscene is over: on to the lines after it. */
    fun afterCutscene(): Scene = copy(cutscene = null, index = index.coerceAtLeast(0))

    /** A victory with [cut] in its place: the catch comes before a word is said, the others after the first [at] lines. */
    fun with(cut: Cutscene?, at: Int): Scene = when (cut) { null -> this; Cutscene.CATCH -> copy(cutscene = cut); else -> copy(ahead = cut, aheadAt = at) }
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
    /** The enemy's move, named before it lands (see [com.starwright.game.ui.battle.Pacing]). */
    val announce: EnemyEvent? = null,
    /** What the move just did, read one beat at a time; [beatsId] restarts them. */
    val beats: List<com.starwright.game.ui.battle.Beat> = emptyList(),
    val beatsId: Long = 0,
    /** A companion taking its turn, or Lantern Oil being poured. */
    val aid: AidEvent? = null,
    val scene: Scene? = null,
    val rewards: Rewards = Rewards(),
    /** What Wren says about what just happened. It never holds up play. */
    val remark: String? = null,
    /** The cut-in before a killing blow, while it shows. */
    val kill: com.starwright.game.ui.battle.KillBeat? = null,
    /** The finisher playing now, over everything. */
    val finisher: FinisherShow? = null,
    /** A finisher took the foe: it's gone, and its star is already up. */
    val finished: Boolean = false,
    /** An item waiting for the player to pick its tiles (Lantern Oil, Starseed); null when not picking. */
    val pick: ItemPick? = null,
    /** The shuffle preview: which square's tile each place shows. Null while the real board is up. */
    val shuffled: List<Int>? = null,
    /** The first shuffle preview ever explains itself. */
    val shuffleTip: Boolean = false,
)

/** [move] as the debug tools play it: what it would really cost Wren, on a few tiles picked at random. */
internal fun sampleEvent(state: BattleState, move: EnemyMove, random: kotlin.random.Random): EnemyEvent {
    val hits = BattleEngine.incoming(state, move)?.low.orEmpty()
    return EnemyEvent(-System.nanoTime(), move, hits, hits.sum(), 0, state.board.tiles.indices.shuffled(random).take(3), 0)
}

/** The tiles picked so far for [item]. */
data class ItemPick(val item: Item, val picked: List<Int> = emptyList())

/** Debug-only options, and which sections of the debug screen and panel are open. */
data class DebugOptions(
    val skipScenes: Boolean = false,
    val panelOpen: Boolean = false,
    /** Shows the 🐞 button in ordinary battles too. Test battles always have it. */
    val battleMenu: Boolean = false,
    /** A cutscene playing over whatever is on screen, which it doesn't change. */
    val cutscene: Cutscene? = null,
    /** This battle was opened to try finishers: the panel leads with them and comes back after each one. */
    val finishers: Boolean = false,
    val open: Set<String> = emptySet(),
) {
    /** As a new battle starts: the panel's sections folded away, or just the finishers up when they're what it's for. */
    fun forBattle(finishers: Boolean) = copy(
        finishers = finishers, panelOpen = finishers,
        open = open.filterNot { it.startsWith("panel.") }.toSet() + if (finishers) setOf("panel.finish") else emptySet(),
    )
}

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

    private val store = ExpeditionStore(prefs)
    private val writes = Channel<() -> Unit>(Channel.UNLIMITED)
    private val testFile = app.getSharedPreferences("starwright_playtest", Context.MODE_PRIVATE)
    private val playtest = Playtest({ testFile.getString("campaign", null) }) { value ->
        check(testFile.edit().putString("campaign", value).commit())
    }
    private val _testAct = MutableStateFlow(0)
    val testAct = _testAct.asStateFlow()
    private var personal: CampaignSave? = null
    private val _expeditionStatus = MutableStateFlow<ExpeditionStatus?>(null)
    internal val expeditionStatus = _expeditionStatus.asStateFlow()
    private var checkpoint: CampaignSave = CampaignSave.MapState()
        set(value) {
            field = value.withAdaptive(_tileSettings.value.adaptive)
            _expeditionStatus.value = (field as? CampaignSave.Active)?.status()
        }
    private val active get() = checkpoint as? CampaignSave.Active
    private val _history = MutableStateFlow(ExpeditionHistory())
    val history = _history.asStateFlow()
    val campFriend = MutableStateFlow<Charm?>(null)
    private var campVisit = 0
    fun nextCampPose() = (campVisit++ % 3)
    private val _beaten = MutableStateFlow<Set<String>>(emptySet())
    val beaten: StateFlow<Set<String>> = _beaten.asStateFlow()

    /** The chapter the map is showing; it starts at the furthest one open. */
    private val _mapChapter = MutableStateFlow(Campaign.latestOpen(_beaten.value).number)
    val mapChapter: StateFlow<Int> = _mapChapter.asStateFlow()

    var newlyLit: Int? = null
        private set

    fun chartRevealed() { newlyLit = null }

    fun showChapter(number: Int) {
        // Any chapter can be picked on the chart; a dark one just says what lights the way to it.
        Campaign.chapter(number) ?: return
        _mapChapter.value = number
    }

    private val _battle = MutableStateFlow<BattleState?>(null)
    val battle: StateFlow<BattleState?> = _battle.asStateFlow()

    private val _stage = MutableStateFlow(Stage())
    val stage: StateFlow<Stage> = _stage.asStateFlow()

    private val _inventory = MutableStateFlow(Inventory.STARTING)
    val inventory: StateFlow<Inventory> = _inventory.asStateFlow()

    private val _loadout = MutableStateFlow(Loadout())
    val loadout: StateFlow<Loadout> = _loadout.asStateFlow()

    private val _stats = MutableStateFlow(Stats())
    val stats: StateFlow<Stats> = _stats.asStateFlow()

    /** Highest tier reached for each achievement (absent = none yet). */
    private val _achievements = MutableStateFlow(emptyMap<Achievement, Int>())
    val achievements: StateFlow<Map<Achievement, Int>> = _achievements.asStateFlow()

    /** Achievement tiers waiting to be announced by the banner. */
    private val _banners = MutableStateFlow<List<Unlock>>(emptyList())
    val banners: StateFlow<List<Unlock>> = _banners.asStateFlow()

    private val _xp = MutableStateFlow(0)
    val xp: StateFlow<Int> = _xp.asStateFlow()

    private val hero: HeroStats get() = Levels.stats(Levels.levelFor(_xp.value))

    /** Boards must give the player something to spell (checked against the word list once it's loaded). */
    private val playable: (Board) -> Boolean = { b -> _words.value?.isPlayable(b) ?: true }

    private val _debug = MutableStateFlow(DebugOptions(battleMenu = prefs.getBoolean(KEY_BATTLE_MENU, false)))
    val debug: StateFlow<DebugOptions> = _debug.asStateFlow()


    /** The board size new battles use: 4 × 4 unless the player picked 5 × 4. A paused battle keeps the board it had. */
    private val _tileSettings = MutableStateFlow(TileSettings(
        prefs.getInt("tileOpacity", 84).coerceIn(50, 100),
        prefs.getInt("tileDiameter", 58).coerceIn(50, 72),
        TileMotion.entries.find { it.name == prefs.getString("tileMotion", null) } ?: TileMotion.FULL,
        com.starwright.game.ui.battle.BattleSpeed.entries.find { it.name == prefs.getString("battleSpeed", null) }
            ?: com.starwright.game.ui.battle.BattleSpeed.RELAXED,
        vibration = prefs.getBoolean("vibration", true),
        adaptive = prefs.getBoolean("adaptive", true),
        modernWords = prefs.getBoolean("modernWords", true),
        storyDialogue = prefs.getBoolean("storyDialogue", false),
        battleBarks = prefs.getBoolean("battleBarks", true),
    ))
    val tileSettings = _tileSettings.asStateFlow()

    fun setTileSettings(value: TileSettings) {
        _tileSettings.value = value
        prefs.edit().putInt("tileOpacity", value.opacity).putInt("tileDiameter", value.diameter)
            .putString("tileMotion", value.motion.name).putString("battleSpeed", value.speed.name)
            .putBoolean("vibration", value.vibration).putBoolean("adaptive", value.adaptive)
            .putBoolean("modernWords", value.modernWords)
            .putBoolean("storyDialogue", value.storyDialogue).putBoolean("battleBarks", value.battleBarks).apply()
        useWords()
        // Before the save has loaded there is nothing to change: loading applies the setting.
        if (_words.value != null && checkpoint.profile.history.adaptive.enabled != value.adaptive) { publish(checkpoint); reflect() }
    }

    /** The main word list, and the same with the modern words added; the setting picks which one the game uses. */
    private var wordLists: Pair<WordList, WordList>? = null

    private fun useWords() {
        val (main, modern) = wordLists ?: return
        _words.value = if (_tileSettings.value.modernWords) modern else main
        // A word that's already spelled with an Aurora picks its letter again from the new list.
        _battle.value?.takeIf { it.phase == Phase.PLAYER_TURN && !_stage.value.busy && it.auroraLetters.isNotEmpty() }?.let(::setBattle)
    }

    private val _boardShape = MutableStateFlow(BoardShape.entries.firstOrNull { it.name == prefs.getString(KEY_BOARD_SHAPE, null) } ?: BoardShape.DEFAULT)
    val boardShape: StateFlow<BoardShape> = _boardShape.asStateFlow()

    fun setBoardShape(shape: BoardShape) {
        _boardShape.value = shape
        prefs.edit { putString(KEY_BOARD_SHAPE, shape.name) }
    }

    /** Fair-dice history for drops; it carries from battle to battle. */
    private var luck = Luck()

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
            left -= step(left)
        }
    }

    /** Waits a moment and returns how long really passed: on a busy phone a wait runs over, and the animations don't wait for it. */
    private suspend fun step(left: Long): Long {
        val start = android.os.SystemClock.uptimeMillis()
        delay(minOf(left, 40L))
        return (android.os.SystemClock.uptimeMillis() - start).coerceAtLeast(1L)
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            for (write in writes) write()
        }
        viewModelScope.launch {
            checkpoint = withContext(Dispatchers.IO) { store.load() }
            if (com.starwright.game.BuildConfig.DEBUG) {
                withContext(Dispatchers.IO) { playtest.load() }?.let { (act, campaign) ->
                    personal = checkpoint
                    _testAct.value = act
                    checkpoint = campaign
                }
            }
            wordLists = withContext(Dispatchers.IO) {
                val main = app.assets.open("themes.txt").bufferedReader().useLines { themes ->
                    app.assets.open("words.txt").bufferedReader().useLines { WordList.parse(it, themes) }
                }
                main to app.assets.open("modern.txt").bufferedReader().useLines(main::withModern)
            }
            useWords()
            restoreCampaign()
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

    internal val tent = MutableStateFlow<TentVisit?>(null)

    /** Wren's staff skin: a look only, kept with the other display settings. */
    private val _staff = MutableStateFlow(StaffSkin.WILLOW)
    val staff: StateFlow<StaffSkin> = _staff

    fun chooseStaff(skin: StaffSkin) {
        if (!skin.unlocked(checkpoint.profile.history)) return
        prefs.edit { putString(KEY_STAFF, skin.name) }
        _staff.value = skin
        WrenRig.skin = skin
    }
    val confirmArea = MutableStateFlow<Int?>(null)
    val atFork = MutableStateFlow(false)
    val found = MutableStateFlow<Charm?>(null)
    val trailXp = MutableStateFlow(0)
    val trailLoot = MutableStateFlow<List<Item>>(emptyList())

    private fun publish(save: CampaignSave) {
        checkpoint = save
        check(writes.trySend(playtest.pendingWrite(_testAct.value, checkpoint, store)).isSuccess)
    }

    private fun reflect() {
        val profile = checkpoint.profile.withGuardianGear()
        val h = profile.history
        campFriend.value = profile.lastSetup.companion
        _history.value = h
        _xp.value = h.xp
        _stats.value = h.stats
        _inventory.value = profile.inventory
        _achievements.value = h.achievements
        _loadout.value = Loadout(h.owned, profile.preselect().charms)
        _beaten.value = h.chartMarks()
        luck = profile.luck
        _staff.value = StaffSkin.resolve(prefs.getString(KEY_STAFF, null), h)
        WrenRig.skin = _staff.value
    }

    fun prepareArea(area: Int) {
        if (_screen.value is Screen.Battle || !checkpoint.profile.history.progress.isOpen(area)) return
        if (checkpoint !is CampaignSave.MapState) confirmArea.value = area
        else open((checkpoint as CampaignSave.MapState).withGuardianGear().visit(area))
    }

    /** Opens the tent for [visit], or sets straight off when there's nothing to choose yet. */
    private fun open(visit: TentVisit?) {
        if (visit?.packsItself == true) { tent.value = visit.packed(); depart() } else tent.value = visit
    }

    fun confirmReplacement() {
        val area = confirmArea.value ?: return
        confirmArea.value = null
        open(checkpoint.giveUp().withGuardianGear().visit(area, confirmed = true))
    }

    fun depart() {
        val visit = tent.value ?: return
        tent.value = null
        _paused.value = null
        _fromDebug.value = false
        showChapter(visit.area)
        launchEncounter(visit.depart(random, _boardShape.value, playable))
    }

    private fun launchEncounter(save: CampaignSave.Active, retry: Retry? = null) {
        val state = checkNotNull(save.run.start)
        // What Wren already has on (the Trail Ration, on her first road) needs no announcing.
        found.value = (save.run.history.owned - checkpoint.profile.history.owned - state.charms.toSet()).firstOrNull()
        publish(save)
        reflect()
        begin(state, retry)
    }

    fun continueRoute() {
        val save = active ?: return
        if (save.run.stage != ExpeditionStage.RESULT) return
        val next = save.run.leaveResult()
        when (next.stage) {
            ExpeditionStage.COMPLETE -> leaveBattle()
            ExpeditionStage.FORK -> {
                publish(save.copy(run = next))
                atFork.value = true
            }
            ExpeditionStage.WALK -> walk(next)
            else -> error("Unexpected result destination")
        }
    }

    fun choosePath(elite: Boolean) {
        val run = active?.run ?: return
        if (run.stage != ExpeditionStage.FORK) return
        atFork.value = false
        walk(run.chooseRoute(elite))
    }

    private fun walk(run: Expedition) {
        publish(CampaignSave.Active(run, null))
        val next = run.arrive(random, playable = playable)
        launchEncounter(CampaignSave.Active(next, next.start))
    }

    private fun begin(state: BattleState, retry: Retry? = null, finishers: Boolean = false) {
        _debug.update { it.forBattle(finishers) }
        val enemy = state.enemy
        val index = Campaign.indexOf(enemy)
        // Straight on from a won fight in the same chapter: the stage pans along the strip instead of cutting.
        val from = (_screen.value as? Screen.Battle)?.takeIf { _battle.value?.phase == Phase.VICTORY }?.let { Campaign.battles.getOrNull(it.index) }
        val chapter = Campaign.chapterOf(enemy)
        _walkFrom.value = from?.takeIf { Campaign.chapterOf(it) == chapter }?.let { prev -> chapter?.battles?.indexOfFirst { it.id == prev.id } }
        trailXp.value = _stage.value.rewards.xp
        trailLoot.value = if (_walkFrom.value != null) _battle.value?.drops.orEmpty() else emptyList()
        job?.cancel()
        _leaveAsk.value = false
        allowRemarks(enemy)
        _battle.value = state
        _screen.value = Screen.Battle(index)
        if (_debug.value.skipScenes || finishers) {
            _stage.value = Stage()
            settle(state)
            return
        }
        // The opening plays first and comes back here through [endCutscene].
        if (!_fromDebug.value && retry == null && practiceDue(enemy) && !Story.opensWith(enemy, checkpoint.profile.history)) { practice { begin(state) }; return }
        // Major encounters get their own title after the walk.
        val walking = _walkFrom.value != null
        val scene = entrance(enemy, retry).copy(title = introTitle(index), walk = walking)
        _stage.value = Stage(busy = true, scene = scene)
        settle(state)
        if (scene.cutscene != null) return
        job = viewModelScope.launch {
            if (walking) beat(WALK_MS)
            if (!walking || enemy.role != Role.REGULAR) {
                if (walking) _stage.update { it.copy(scene = it.scene?.copy(walk = false)) }
                // A major foe's card stays until it's tapped away: skipTitle goes on from here.
                if (enemy.role != Role.REGULAR) return@launch
                beat(INTRO_TITLE_MS)
            }
            arrive()
        }
    }

    /** [lines] of the story, or none when Settings has story dialogue off. */
    private fun told(lines: List<Line>): List<Line> = if (_tileSettings.value.storyDialogue) lines else emptyList()

    /** The title or the walk is over: on to the first line, or straight into the fight when nothing is said. */
    private fun arrive() {
        val scene = _stage.value.scene ?: return
        if (scene.lines.isEmpty()) { remember(scene); _stage.update { it.copy(busy = false, scene = null) } }
        else _stage.update { it.copy(scene = scene.copy(index = 0)) }
    }

    /** The foe's entrance, behind the game's opening the first time, or the short box when Wren is trying again. */
    private fun entrance(enemy: EnemyDef, retry: Retry? = null): Scene {
        val story = Story.of(enemy)
        return when {
            retry != null -> Scene(SceneKind.INTRO, told(Story.retry(retry)), met = true)
            !_fromDebug.value && Story.opensWith(enemy, checkpoint.profile.history) ->
                Scene(SceneKind.INTRO, told(story.intro), once = Story.OPENING, cutscene = Cutscene.OPENING)
            enemy.boss -> Scene(SceneKind.INTRO, told(story.intro), once = BossIntros.metKey(enemy.id), met = met(enemy))
            else -> Scene(SceneKind.INTRO, told(story.intro))
        }
    }

    /** Whether Wren has faced this boss before; test battles always show the whole intro. */
    private fun met(enemy: EnemyDef): Boolean = !_fromDebug.value &&
        (BossIntros.metKey(enemy.id) in checkpoint.profile.history.heard || enemy.id in _beaten.value)

    /** The last line said from each shared pool, so it isn't said twice running. */
    private var lastLoss: Line? = null
    private var lastRetreat: Line? = null

    /** Remembers a one-time scene once it has been read or skipped. */
    private fun remember(scene: Scene) {
        val once = scene.once ?: return
        val save = active ?: return
        publish(save.copy(run = save.run.hear(once)))
    }

    /** "Chapter 2 · Battle 3", "Chapter 2 · Elite" or "Chapter 2 · Boss". */
    private fun introTitle(index: Int): String {
        val enemy = Campaign.battles.getOrNull(index) ?: return ""
        val chapter = Campaign.chapterOf(enemy) ?: return ""
        val place = when (enemy.role) {
            Role.VETERAN, Role.MID_BOSS -> enemy.role.label
            Role.ELITE -> "Elite"
            Role.BOSS, Role.FINALE -> "Boss"
            Role.REGULAR -> "Battle ${chapter.battles.filter { it.role == Role.REGULAR }.indexOfFirst { it.id == enemy.id } + 1}"
        }
        return "Chapter ${chapter.number} · $place"
    }

    fun leaveBattle() {
        if (!_fromDebug.value) {
            val save = checkpoint
            if (save is CampaignSave.Active && save.run.cleared) showChapter(save.run.area + 1)
            when {
                save is CampaignSave.Active && !save.run.cleared && save.run.stage != ExpeditionStage.DEFEAT -> {
                    pauseBattle()
                    return
                }
                save is CampaignSave.Legacy && !save.settled -> {
                    pauseBattle()
                    return
                }
                save !is CampaignSave.MapState -> publish(save.giveUp())
            }
        }
        closeBattle()
        reflect()
    }

    private fun closeBattle() {
        job?.cancel()
        _leaveAsk.value = false
        atFork.value = false
        found.value = null
        _battle.value = null
        _walkFrom.value = null
        trailLoot.value = emptyList()
        _stage.value = Stage()
        _screen.value = home
        settled = null
        _fromDebug.value = false
    }

    /**
     * The map button (or Back) during a battle. After the result is in it simply leaves; mid-fight it asks
     * whether to pause or run away; while Wren is already running it skips to the map.
     */
    fun askLeave() {
        val scene = _stage.value.scene
        if (viewing != null) { stopViewing(); return }
        if (practicing) { _leaveAsk.value = !_leaveAsk.value; return }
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

    fun pauseBattle() {
        if (_fromDebug.value) { leaveBattle(); return }
        val index = (_screen.value as? Screen.Battle)?.index ?: return
        val state = settled ?: return
        saveBattle(paused = true)
        _paused.value = PausedBattle(index, state)
        closeBattle()
        reflect()
    }

    fun resumeBattle() {
        if (_paused.value == null) return
        _paused.value = null
        restoreCampaign(resuming = true)
    }

    fun runAway() {
        val state = settled ?: return
        if (state.isOver || !_leaveAsk.value) return
        job?.cancel()
        _leaveAsk.value = false
        if (!_fromDebug.value) publish(checkpoint.giveUp())
        settled = null
        _battle.value = state.copy(selection = emptyList(), message = "Wren runs for it!")
        val line = (Story.retreats - setOfNotNull(lastRetreat)).random(random)
        lastRetreat = line
        _stage.value = Stage(busy = true, scene = Scene(SceneKind.FLEE, told(listOf(line)), -1))
        job = viewModelScope.launch {
            beat(FLEE_RUN_MS)
            if (_debug.value.skipScenes || !_tileSettings.value.storyDialogue) finishFlee()
            else _stage.update { s -> s.scene?.let { s.copy(scene = it.copy(index = 0)) } ?: s }
        }
    }

    /** The last line of the escape is read: fade out, then the map. */
    private suspend fun finishFlee() {
        _stage.update { s -> s.scene?.let { s.copy(scene = it.copy(index = it.lines.size)) } ?: s }
        beat(FLEE_FADE_MS)
        leaveBattle()
    }

    fun retry() {
        val how = if (_battle.value?.escaped == true) Retry.ESCAPED else Retry.LOST
        if (_fromDebug.value) {
            val enemy = _battle.value?.enemy ?: return
            begin(debugOpening(enemy), how)
            return
        }
        val run = active?.run
        if (run?.stage == ExpeditionStage.RETRY) {
            val next = run.retry()
            launchEncounter(CampaignSave.Active(next, next.start), how)
        } else {
            val area = _battle.value?.enemy?.let(Campaign::chapterOf)?.number ?: return
            leaveBattle()
            if (run != null) prepareArea(area)
        }
    }

    // ---- The practice fight ----------------------------------------------------------------

    private val _tutorial = MutableStateFlow<Tutorial?>(null)
    /** The lesson being taught, or null outside the practice fight. */
    val tutorial: StateFlow<Tutorial?> = _tutorial.asStateFlow()
    private val practicing get() = _tutorial.value != null
    private var afterPractice: () -> Unit = {}

    private fun practiceDue(enemy: EnemyDef) = Tutorial.due(enemy, checkpoint.profile.history)

    /** Remembers a one-time marker, in or out of an expedition. */
    private fun hear(vararg keys: String) {
        when (val save = checkpoint) {
            is CampaignSave.Active -> publish(save.copy(run = keys.fold(save.run) { run, key -> run.hear(key) }))
            is CampaignSave.MapState -> publish(save.copy(history = save.history.copy(heard = save.history.heard + keys)))
            is CampaignSave.Legacy -> return
        }
        // An open tent holds its own copy of the history, which becomes the save when she sets out.
        tent.value = tent.value?.let { v -> v.copy(profile = v.profile.copy(history = v.profile.history.copy(heard = v.profile.history.heard + keys))) }
        _history.update { it.copy(heard = it.heard + keys) }
    }

    /** A one-time tip was shown. */
    fun tipped(key: String) = hear(key)

    /** From Settings: the practice again, then back to the title. */
    fun replayPractice() {
        if (_screen.value is Screen.Battle) return
        _fromDebug.value = false
        practice { closeBattle(); openTitle() }
    }

    private fun practice(then: () -> Unit) {
        job?.cancel()
        afterPractice = then
        settled = null
        remarksLeft = 0
        _leaveAsk.value = false
        _walkFrom.value = null
        trailLoot.value = emptyList()
        _tutorial.value = Tutorial()
        _battle.value = Tutorial.start()
        _stage.value = Stage(busy = true, scene = Scene(SceneKind.INTRO, told(Tutorial.story.intro), title = "Practice"))
        _screen.value = Screen.Battle(-1)
        job = viewModelScope.launch { beat(INTRO_TITLE_MS); arrive() }
    }

    /** The step is done ([met]) or tried again: its board, enemy and instruction come up. */
    private fun teach(met: Boolean = true, missed: Boolean = !met) {
        val now = _tutorial.value ?: return
        val state = _battle.value ?: return
        val step = if (met) now.step.next ?: return else now.step
        _tutorial.value = Tutorial(step, missed)
        val next = Tutorial.prepare(step, state, again = !met)
        _battle.value = next
        // A shuffle preview only makes sense for the board it was made from.
        _stage.update { it.copy(busy = false, shuffled = it.shuffled.takeIf { next.board == state.board }) }
    }

    /** Goes on to the next step after [readMs], if this step was waiting for [goal]. */
    private fun learned(goal: Goal, readMs: Long) {
        if (_tutorial.value?.step?.goal != goal) return
        _stage.update { it.copy(busy = true) }
        job?.cancel()
        job = viewModelScope.launch { beat(readMs); teach() }
    }

    /** After a word: the sheep takes its turn once the fight has turns, but not for a word that has to be tried again. */
    private suspend fun answer(step: TutorialStep, met: Boolean) {
        if (met && step >= TutorialStep.POWER) runEnemyTurn()
        teach(met)
    }

    /** The player held something and read its card. */
    fun heldForInfo() {
        if (_tutorial.value?.step?.goal == Goal.HOLD && canAct) teach()
    }

    fun skipPractice() { if (practicing) finishPractice(skipped = true) }

    private fun finishPractice(skipped: Boolean = false) {
        job?.cancel()
        _tutorial.value = null
        _leaveAsk.value = false
        _stage.value = Stage()
        // What the practice taught needs no tip on the road. Skipping it leaves the tips to do the teaching.
        hear(Tutorial.KEY, *(if (skipped) emptyArray() else com.starwright.game.ui.battle.Tips.taught))
        afterPractice()
    }

    // ---- Wren's battle reactions -----------------------------------------------------------

    /** How many more times she'll speak in this fight, and what she has said in it. */
    private var remarksLeft = 0
    private val remarked = mutableSetOf<String>()
    private var remarkJob: Job? = null

    /** One remark in an ordinary fight, and in rematches only half the time; two against anyone bigger. */
    private fun allowRemarks(enemy: EnemyDef) {
        remarked.clear()
        remarksLeft = when {
            enemy.role != Role.REGULAR -> 2
            _fromDebug.value || enemy.id !in _beaten.value || random.nextBoolean() -> 1
            else -> 0
        }
    }

    private fun remark(line: String?) {
        if (line == null || remarksLeft == 0 || !remarked.add(line)) return
        remarksLeft--
        remarkJob?.cancel()
        _stage.update { it.copy(remark = line) }
        remarkJob = viewModelScope.launch {
            beat(REMARK_MS)
            _stage.update { it.copy(remark = null) }
        }
    }

    // ---- The Debug scene viewer -----------------------------------------------------------

    /** Where the Debug screen was left: its foe and scroll position. */
    var debugEnemy = 0
    var debugScroll = 0

    /** Scenes still to play in the viewer, or null outside it. Nothing here is saved or counted. */
    private var viewing: ArrayDeque<StoryScene>? = null

    /** Plays [scenes] one after another with no fight between them, then goes back to Debug. */
    fun debugWatch(scenes: List<StoryScene>) {
        viewing = ArrayDeque(scenes)
        viewNext()
    }

    private fun viewNext() {
        val item = viewing?.removeFirstOrNull()
        if (item == null) { stopViewing(); return }
        job?.cancel()
        _fromDebug.value = true
        settled = null
        _walkFrom.value = null
        trailLoot.value = emptyList()
        val fresh = debugOpening(item.enemy)
        val index = Campaign.indexOf(item.enemy)
        val won = item.part == StoryPart.VICTORY || item.part == StoryPart.CUTSCENE || item.part == StoryPart.ARRIVAL
        _battle.value = when {
            won -> fresh.copy(enemyHp = 0, phase = Phase.VICTORY)
            item.part == StoryPart.LOSS -> fresh.copy(heroHp = 0, phase = Phase.DEFEAT)
            item.part == StoryPart.ESCAPE -> fresh.copy(phase = Phase.DEFEAT, escaped = true)
            item.stage > 0 -> fresh.copy(stage = item.stage, enemyHp = item.enemy.maxHp * item.enemy.phases[item.stage - 1].atPct / 100)
            else -> fresh
        }
        val kind = when (item.part) {
            StoryPart.OPENING, StoryPart.ENTRANCE, StoryPart.RETRY -> SceneKind.INTRO
            StoryPart.BOSS_LINE -> SceneKind.PHASE
            StoryPart.VICTORY, StoryPart.CUTSCENE, StoryPart.ARRIVAL -> SceneKind.VICTORY
            StoryPart.LOSS, StoryPart.ESCAPE -> SceneKind.DEFEAT
            StoryPart.RETREAT -> SceneKind.FLEE
        }
        val met = item.part == StoryPart.RETRY
        val cut = when (item.part) { StoryPart.OPENING -> Cutscene.OPENING; StoryPart.CUTSCENE -> Cutscene.after(item.enemy); else -> null }
        _stage.value = Stage(busy = true, scene = Scene(kind, item.lines, -1, introTitle(index), met = met, cutscene = cut))
        _screen.value = Screen.Battle(index)
        if (cut != null || (kind == SceneKind.INTRO && item.enemy.role != Role.REGULAR)) return
        job = viewModelScope.launch {
            beat(when (kind) {
                SceneKind.INTRO -> INTRO_TITLE_MS
                SceneKind.PHASE -> 500L
                SceneKind.VICTORY -> OUTRO_DISSOLVE_MS
                SceneKind.DEFEAT -> OUTRO_COLLAPSE_MS
                SceneKind.FLEE -> FLEE_RUN_MS
            })
            _stage.update { s -> s.scene?.let { s.copy(scene = it.copy(index = 0)) } ?: s }
        }
    }

    private fun stopViewing() {
        viewing = null
        closeBattle()
        reflect()
    }

    // ---- Story scenes ---------------------------------------------------------------------

    /** Next line of dialogue; past the last line, the scene ends (intro) or the result card shows. */
    fun advanceScene() {
        val scene = _stage.value.scene ?: return
        if (scene.index < 0) return
        if (scene.done) return
        if (scene.cutscene != null) return
        val next = scene.at(scene.index + 1)
        if (next.done && viewing != null) { viewNext(); return }
        if (next.done && practicing && scene.kind == SceneKind.VICTORY) { finishPractice(); return }
        if (next.done) remember(scene)
        when {
            next.done && scene.kind == SceneKind.INTRO -> _stage.value = _stage.value.copy(busy = false, scene = null)
            next.done && scene.kind == SceneKind.PHASE -> _stage.value = _stage.value.copy(scene = null)
            next.done && scene.kind == SceneKind.FLEE -> { job?.cancel(); job = viewModelScope.launch { finishFlee() } }
            else -> _stage.value = _stage.value.copy(scene = next)
        }
        saveBattle()
    }

    /** A cutscene has played or been skipped. After the opening comes the first foe; after a boss's, whatever is still to be said. */
    fun endCutscene() {
        val scene = _stage.value.scene?.takeIf { it.cutscene != null } ?: return
        if (viewing != null) { viewNext(); return }
        val enemy = _battle.value?.enemy ?: return
        if (scene.cutscene != Cutscene.OPENING) {
            val next = scene.afterCutscene()
            if (next.done) remember(scene)
            _stage.value = _stage.value.copy(scene = next)
            saveBattle()
            return
        }
        remember(scene)
        _stage.value = _stage.value.copy(scene = scene.copy(cutscene = null, once = null))
        job?.cancel()
        if (practiceDue(enemy)) { val first = _battle.value ?: return; practice { begin(first) }; return }
        if (enemy.role != Role.REGULAR) return
        job = viewModelScope.launch { beat(INTRO_TITLE_MS); arrive() }
    }

    /** Tapping a title card moves on to the foe's first line, or into the fight when it has none. */
    fun skipTitle() {
        val scene = _stage.value.scene ?: return
        if (scene.kind != SceneKind.INTRO || scene.index >= 0 || scene.walk || scene.cutscene != null) return
        job?.cancel()
        arrive()
        saveBattle()
    }

    /** Tapping during the walk to the next fight skips straight to the foe's first line. */
    fun skipWalk() {
        val next = _stage.value.afterWalkTap() ?: return
        job?.cancel()
        if (next.scene == null) _stage.value.scene?.let(::remember)
        _walkFrom.value = null
        _stage.value = next
        saveBattle()
    }

    fun skipScene() {
        val scene = _stage.value.scene ?: return
        if (viewing != null) { viewNext(); return }
        if (practicing && scene.kind == SceneKind.VICTORY) { finishPractice(); return }
        // Skipping the talk still leads to a cutscene that hasn't played, which has a Skip of its own.
        val next = scene.at(scene.lines.size)
        if (next.cutscene != null) { _stage.value = _stage.value.copy(scene = next); return }
        remember(scene)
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
            _walkFrom.value = null
            _stage.value = _stage.value.copy(busy = false, scene = null)
        } else {
            _stage.value = _stage.value.copy(scene = next)
        }
        saveBattle()
    }

    // ---- Battle input ---------------------------------------------------------------------

    private val canAct: Boolean get() = !_stage.value.busy && !_leaveAsk.value && _stage.value.pick == null && _battle.value?.phase == Phase.PLAYER_TURN

    /** Picking tiles for an item: the board is otherwise paused for input. */
    private val canPick: Boolean get() = _stage.value.pick != null && !_stage.value.busy && !_leaveAsk.value && _battle.value?.phase == Phase.PLAYER_TURN

    private fun syncInventory(state: BattleState?) {
        if (state != null && !practicing) _inventory.value = state.inventory
    }

    private fun setBattle(next: BattleState) {
        val state = _words.value?.let { BattleEngine.resolveAuroras(next, it) } ?: next
        _battle.value = state
        syncInventory(state)
        settle(state)
    }

    /** Records [state] as where the battle stands, and saves it. */
    private fun settle(state: BattleState) {
        // The practice fight isn't part of the campaign: nothing in it is saved.
        if (practicing) return
        settled = state
        saveBattle()
    }

    fun tapTile(position: Int) {
        if (canPick) { pickTile(position); return }
        if (!canAct) return
        val state = _battle.value ?: return
        setBattle(BattleEngine.toggleTile(state, position))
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
        if (pick.item == Item.LANTERN_OIL) pourOil(before, after) else setBattle(after)
    }

    fun cancelPick() { _stage.update { it.copy(pick = null) } }
    fun tapWordLetter(index: Int) { if (canAct) _battle.value?.let { setBattle(BattleEngine.removeLetter(it, index)) } }
    fun clearWord() { if (canAct) _battle.value?.let { setBattle(BattleEngine.clearSelection(it)) } }

    /** Shows the tiles in a new order, to help spot words. The board itself doesn't change. */
    fun shuffle() {
        if (!canAct || _tutorial.value?.shows(Tool.SHUFFLE) == false) return
        val state = _battle.value ?: return
        val first = !prefs.getBoolean(KEY_SHUFFLE_TIP, false)
        if (first) prefs.edit { putBoolean(KEY_SHUFFLE_TIP, true) }
        _stage.update { it.copy(shuffled = BattleEngine.previewOrder(state.board, random, it.shuffled), shuffleTip = it.shuffleTip || first) }
        state.expeditionStats?.let { setBattle(state.copy(expeditionStats = it.copy(shuffles = it.shuffles + 1))) }
        learned(Goal.SHUFFLE, LESSON_READ_MS)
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
        if (item == Item.LANTERN_OIL) { pourOil(before, after); return }
        setBattle(after)
        remark(Reactions.toItem(before, after))
        if (item == _tutorial.value?.step?.item) learned(Goal.ITEM, LESSON_ITEM_MS)
    }

    fun cast() {
        if (!canAct || _tutorial.value?.casts == false) return
        // Nothing is cast from a preview: the player sees where the word really sits first.
        if (_stage.value.shuffled != null) { backToBoard(); return }
        val words = _words.value ?: return
        val before = _battle.value ?: return
        val after = BattleEngine.cast(before, words, random, playable)
        if (after === before) return
        val strike = after.lastStrike ?: return
        settle(after)
        playStrike(strike, before.copy(selection = emptyList()), after, Reactions.toWord(before, after, strike))
    }

    private var lastKilling: String? = null
    /** What Wren says over a killing blow; nothing when Settings has battle barks off. */
    private fun killingLine(enemyId: String): String =
        if (_tileSettings.value.battleBarks) WrenCallouts.killingBlow(enemyId, lastKilling, random).also { lastKilling = it } else ""

    /** Plays a word attack: tiles fly, the hit lands at impact, then the enemy (or the ending) follows. */
    private fun playStrike(strike: StrikeEvent, during: BattleState?, after: BattleState?, reaction: String? = null, plan: KillPlan? = null) {
        job?.cancel()
        com.starwright.game.ui.art.wren.rollForm(strike.tier, strike.id)
        val finish = plan ?: after?.takeIf { it.phase == Phase.VICTORY }?.let { KillingBlows.plan(it.enemy, strike) } ?: KillPlan()
        _stage.update { it.copy(busy = true) }
        job = viewModelScope.launch {
            skipping = false
            val foe = (after ?: _battle.value)?.enemy
            if (finish.cutInMs > 0 && foe != null) cutIn(killingLine(foe.id), finish.cutInMs)
            if (finish.finisher) {
                playFinisher(FinisherShow(strike, strike.tier.coerceIn(0, 5), finish.gentle), during, after)
                remark(reaction)
                if (after?.phase == Phase.VICTORY) runEnding() else _stage.update { it.copy(busy = false) }
                return@launch
            }
            _stage.update { it.copy(strike = strike, launched = strike.letters.map { l -> l.tileId }.toSet()) }
            during?.let { _battle.value = it }
            beat(StrikeTiming.impactMs(strike).toLong())
            after?.let { setBattle(it) }
            _stage.update { it.copy(launched = emptySet()) }
            val feedback = com.starwright.game.ui.battle.Pacing.strike(strike, _tileSettings.value.speed)
            val readMs = com.starwright.game.ui.battle.Pacing.endMs(feedback)
            beat(maxOf(readMs, StrikeTiming.totalMs(strike) - StrikeTiming.impactMs(strike)).toLong())
            _stage.update { it.copy(strike = null) }
            skipping = false
            remark(reaction)
            when (after?.phase) {
                Phase.ENEMY_TURN -> {
                    // A finale that just passed into its second phase says its line before it acts.
                    if (strike.phaseShift) told(Story.of(after.enemy).phases).getOrNull(after.stage - 1)?.let { line ->
                        _stage.update { it.copy(scene = Scene(SceneKind.PHASE, listOf(line), 0)) }
                        _stage.first { it.scene == null }
                    }
                    val lesson = _tutorial.value
                    if (lesson != null && during != null) answer(lesson.step, lesson.met(during, strike, after)) else runEnemyTurn()
                }
                Phase.VICTORY -> runEnding()
                else -> _stage.update { it.copy(busy = false) }
            }
        }
    }

    /** Wren's eyes and her line before a killing blow; a tap ([skipAhead]) cuts it short. */
    private suspend fun cutIn(line: String, ms: Int) {
        _stage.update { it.copy(kill = KillBeat(line)) }
        pace(ms.toLong())
        _stage.update { it.copy(kill = null) }
        skipping = false
    }

    /** Plays [show] in place of the word's ordinary attack. The battle changes under it as the blow lands. */
    private suspend fun playFinisher(show: FinisherShow, during: BattleState?, after: BattleState?) {
        val length = if (android.animation.ValueAnimator.areAnimatorsEnabled()) Finishers.length(show.tier, show.gentle) else Finishers.Length(Finishers.STILL_MS / 2, Finishers.STILL_MS)
        _stage.update { it.copy(finisher = show) }
        during?.let { _battle.value = it }
        pace(length.hitMs.toLong())
        after?.let { setBattle(it) }
        pace((length.totalMs - length.hitMs).toLong())
        _stage.update { it.copy(finisher = null, finished = after?.phase == Phase.VICTORY) }
        skipping = false
    }

    fun newLetters() {
        val lesson = _tutorial.value
        if (!canAct || lesson?.redraws == false) return
        backToBoard()
        val after = BattleEngine.newLetters(_battle.value ?: return, random, playable)
            .let { if (lesson?.redraws == true) lesson.redrawn(it) else it }
        setBattle(after)
        _stage.update { it.copy(busy = true) }
        job?.cancel()
        job = viewModelScope.launch {
            beat(650)
            runEnemyTurn()
            if (lesson != null) teach(lesson.step == TutorialStep.REDRAW, missed = false)
        }
    }

    private suspend fun runEnemyTurn() {
        // The leave dialog holds the fight: the enemy doesn't act until it closes.
        if (_leaveAsk.value) _leaveAsk.first { !it }
        val before = _battle.value ?: return
        if (before.phase != Phase.ENEMY_TURN) { _stage.update { it.copy(busy = false) }; return }
        val turn = BattleEngine.enemyTurnSteps(before, random)
        val after = turn.after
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
        // A companion waits its turn: first the move and what it did, then the help, each on the board as it stood.
        val familiar = turn.familiar
        playEnemy(event) { if (familiar == null) setBattle(after) else _battle.value = turn.moved }
        if (familiar != null) playAid(AidEvent.of(familiar, turn.moved)) { setBattle(after) }
        when (after.phase) {
            Phase.DEFEAT -> runEnding()
            // Stunned or turned to stone, Wren loses her turn and the enemy moves again.
            Phase.ENEMY_TURN -> { beat(350); runEnemyTurn() }
            else -> {
                _stage.update { it.copy(busy = false) }
                // A warning about the next move matters more than a remark about the last one.
                if (Warnings.of(after) == null) remark(Reactions.toMove(before, after, event))
            }
        }
    }

    /**
     * The enemy's move as a queue: announce its name, play it, then let what it did be read one beat at a time. Only
     * once the queue is empty does the next intent show. A tap ([skipAhead]) jumps to the end.
     */
    private suspend fun playEnemy(event: EnemyEvent, atImpact: () -> Unit) {
        val speed = _tileSettings.value.speed
        val timing = EnemyTiming.of(event.move)
        skipping = false
        beat(250)
        _stage.update { it.copy(busy = true, announce = event) }
        pace(com.starwright.game.ui.battle.Pacing.announceMs(speed).toLong())
        _stage.update { it.copy(announce = null, enemyAct = event) }
        pace(timing.windupMs.toLong())
        atImpact()
        val beats = com.starwright.game.ui.battle.Pacing.enemy(event, speed)
        _stage.update { it.copy(beats = beats, beatsId = event.id) }
        pace(maxOf(timing.durationMs - timing.windupMs, com.starwright.game.ui.battle.Pacing.endMs(beats)).toLong())
        _stage.update { it.copy(enemyAct = null, announce = null, beats = emptyList()) }
        skipping = false
    }

    /** Help arriving, with the change to the board held back until it has been pointed out. A tap skips to the end. */
    private suspend fun playAid(aid: AidEvent, atImpact: () -> Unit) {
        skipping = false
        _stage.update { it.copy(busy = true, aid = aid) }
        pace(AidTiming.IMPACT_MS.toLong())
        atImpact()
        pace((AidTiming.TOTAL_MS - AidTiming.IMPACT_MS).toLong())
        _stage.update { it.copy(aid = null) }
        skipping = false
    }

    /** Lantern Oil is seen lighting each tile before the hazards burn away. The use is saved at once. */
    private fun pourOil(before: BattleState, after: BattleState) {
        val cleared = before.board.tiles.indices.filter { before.board[it].hazard != null && after.board[it].hazard == null }
        val cured = before.guardianGear && (before.hasAilments || before.barbTurns > 0)
        val note = listOfNotNull(
            "Clears ${cleared.size} tile${if (cleared.size == 1) "" else "s"}".takeIf { cleared.isNotEmpty() },
            "purifies Wren".takeIf { cured },
        ).joinToString(" and ").replaceFirstChar { it.uppercase() }
        settle(after)
        _stage.update { it.copy(busy = true) }
        job?.cancel()
        job = viewModelScope.launch {
            playAid(AidEvent(System.nanoTime(), Item.LANTERN_OIL.label, note, item = Item.LANTERN_OIL, tiles = cleared.map { before.board[it].id }, onHero = cured)) { setBattle(after) }
            _stage.update { it.copy(busy = false) }
            if (_tutorial.value?.step == TutorialStep.CURE) teach()
        }
    }

    @Volatile private var skipping = false

    /** A tap during the enemy's turn: skip to the settled board. */
    fun skipAhead() {
        val s = _stage.value
        if (s.announce != null || s.enemyAct != null || s.kill != null || s.aid != null || s.finisher?.skippable == true) skipping = true
    }

    /** Like [beat], but a skip ends it at once. */
    private suspend fun pace(ms: Long) {
        var left = ms
        while (left > 0 && !skipping) {
            if (!visible.value) visible.first { it }
            left -= step(left)
        }
    }

    /** Victory or defeat: record it, play the opening beat, then the dialogue, then the result card. */
    private suspend fun runEnding() {
        val state = _battle.value ?: return
        val won = state.phase == Phase.VICTORY
        if (practicing) {
            _stage.value = _stage.value.copy(busy = true, scene = Scene(SceneKind.VICTORY, told(Tutorial.story.victory)))
            beat(if (_stage.value.finished) OUTRO_FINISHED_MS else OUTRO_DISSOLVE_MS)
            if (_stage.value.scene?.lines?.isEmpty() == true) finishPractice()
            else _stage.update { s -> s.scene?.let { s.copy(scene = it.copy(index = 0)) } ?: s }
            return
        }
        val rewards = resultRewards()
        val scene = if (won) victoryScene(state.enemy, rewards) else defeatScene(state)
        _stage.value = _stage.value.copy(busy = true, scene = scene, rewards = rewards)
        saveBattle()
        // The catch takes the dissolve's place, and goes on from [endCutscene].
        if (scene.cutscene != null) return
        beat(if (_stage.value.finished) OUTRO_FINISHED_MS else if (won) OUTRO_DISSOLVE_MS else OUTRO_COLLAPSE_MS)
        // With nothing to say, this goes straight to a cutscene still to come, or to the result.
        val next = scene.at(if (_debug.value.skipScenes) scene.lines.size else 0)
        if (next.done) remember(scene)
        _stage.update { it.copy(scene = next) }
        saveBattle()
    }

    /** The new star's lines and any chapter close, then a new companion's arrival the first time. */
    private fun victoryScene(enemy: EnemyDef, rewards: Rewards): Scene {
        val story = Story.of(enemy)
        val joins = Story.arrivesWith(enemy, checkpoint.profile.history, rewards.charms.toSet())
        val victory = told(story.victory)
        return Scene(SceneKind.VICTORY, if (joins) victory + told(story.arrival) else victory, once = enemy.id.takeIf { joins })
            .with(Cutscene.after(enemy).takeIf { !_debug.value.skipScenes }, victory.size)
    }

    private fun defeatScene(state: BattleState): Scene {
        val away = Story.of(state.enemy).escape
        if (state.escaped && away.isNotEmpty()) return Scene(SceneKind.DEFEAT, told(away))
        val line = (Story.losses - setOfNotNull(lastLoss)).random(random)
        lastLoss = line
        return Scene(SceneKind.DEFEAT, told(listOf(line)))
    }

    private fun resultRewards(): Rewards {
        if (_fromDebug.value) return Rewards()
        val legacy = checkpoint as? CampaignSave.Legacy
        if (legacy != null && legacy.battle.phase == Phase.VICTORY) {
            val enemy = legacy.battle.enemy
            val history = legacy.profile.history
            val gained = Levels.xpForWin(requireNotNull(Campaign.chapterOf(enemy)).number,
                enemy.role, history.stats.defeated[enemy.id] == 1)
            return Rewards(xp = gained, levelFrom = Levels.levelFor((history.xp - gained).coerceAtLeast(0)),
                levelTo = history.hero.level)
        }
        val earned = active?.rewards ?: return Rewards()
        return Rewards(earned.equipment.toList(), earned.achievements.map { Unlock(it.key, it.value) },
            earned.xp, earned.levelFrom, earned.levelTo)
    }

    // ---- Progress -------------------------------------------------------------------------

    fun dismissBanner() { _banners.update { it.drop(1) } }

    fun resetProgress() {
        val previous = checkpoint.profile.history
        publish(CampaignSave.MapState(previous.copy(xp = 0, progress = ExpeditionProgress(), heard = emptySet())))
        reflect()
        _mapChapter.value = 1
        settled = null
        _paused.value = null
        prefs.edit { remove(KEY_SHUFFLE_TIP) }
    }

    // ---- Debug tools ----------------------------------------------------------------------

    fun debugToggleSkipScenes() = _debug.update { it.copy(skipScenes = !it.skipScenes) }
    fun debugToggleBattleMenu() {
        _debug.update { it.copy(battleMenu = !it.battleMenu) }
        prefs.edit { putBoolean(KEY_BATTLE_MENU, _debug.value.battleMenu) }
    }
    fun debugCutscene(cut: Cutscene?) = _debug.update { it.copy(cutscene = cut) }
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

    // Debug changes from the title must not replace a suspended campaign.
    private fun debugProfile(change: (CampaignSave.MapState) -> CampaignSave.MapState) {
        val map = checkpoint as? CampaignSave.MapState ?: return
        publish(change(map))
        reflect()
    }

    fun switchPlaytest(act: Int) {
        if (!com.starwright.game.BuildConfig.DEBUG || _screen.value != Screen.Debug || _words.value == null) return
        val next = if (act == 0) personal ?: return else Playtest.ready(act)
        if (_testAct.value == 0) personal = checkpoint
        closeBattle()
        _paused.value = null
        _banners.value = emptyList()
        tent.value = null
        confirmArea.value = null
        _testAct.value = act
        if (act == 0) {
            checkpoint = next
            personal = null
            check(writes.trySend { playtest.restore() }.isSuccess)
        } else publish(next)
        openMap()
        restoreCampaign()
    }

    fun debugUnlockAllBattles() = debugProfile { map ->
        val progress = map.history.progress.copy(relit = Campaign.chapters.map { it.number }.toSet())
        map.copy(history = map.history.copy(progress = progress))
    }

    /** Every chapter relit and mastered: both cord slots upgraded and every mastery reward. */
    fun debugMasterAll() = debugProfile { map ->
        val all = Campaign.chapters.map { it.number }.toSet()
        map.copy(history = map.history.copy(progress = map.history.progress.copy(relit = all, mastered = all)))
    }

    fun debugFillItems() {
        val inv = Item.entries.fold(_inventory.value) { i, item -> i.add(item, Items.CAP) }
        val battle = _battle.value
        if (battle != null) setBattle(battle.copy(inventory = inv))
        else debugProfile { it.copy(inventory = inv) }
    }

    fun debugAddXp(amount: Int) = debugProfile { map ->
        map.copy(history = map.history.copy(xp = (map.history.xp + amount).coerceIn(0, Levels.xpToReach(Levels.MAX))))
    }

    fun debugGiveAllCharms() = debugProfile { map ->
        val all = Charm.entries.fold(Loadout(map.history.owned)) { l, c -> l.give(c) }
        map.copy(history = map.history.copy(owned = all.owned))
    }

    fun debugResetStats() = debugProfile { map ->
        map.copy(history = map.history.copy(stats = Stats(), achievements = emptyMap()))
    }

    fun debugUnlockAchievements() = debugProfile { map ->
        val all = Achievement.everything()
        val rewards = all.keys.flatMap { it.rewards.values }
        map.copy(history = map.history.copy(achievements = all, owned = map.history.owned + rewards))
    }

    /** Starts any enemy with custom health and an optional custom board (16 or 20 letters, Q = Qu; that sets its size). */
    fun debugStartBattle(enemyIndex: Int, heroHp: Int, enemyHpPct: Int, letters: String, showcase: Board? = null) {
        val enemy = Campaign.battles.getOrNull(enemyIndex) ?: return
        val custom = Board.fromLetters(letters)
        _fromDebug.value = true
        val s = debugOpening(enemy)
        begin(s.copy(
            heroHp = heroHp.coerceIn(1, s.heroMaxHp),
            enemyHp = (enemy.maxHp * enemyHpPct / 100).coerceIn(1, enemy.maxHp),
            board = showcase ?: custom ?: s.board,
        ))
    }

    /** Straight to a foe with the finishers up, no scenes first. */
    fun debugTestFinishers(enemyIndex: Int) {
        val enemy = Campaign.battles.getOrNull(enemyIndex) ?: return
        debugEnemy = enemyIndex
        _fromDebug.value = true
        begin(debugOpening(enemy), finishers = true)
    }

    private fun debugOpening(enemy: EnemyDef) = BattleEngine.start(
        enemy, random, _inventory.value, charms = _loadout.value.equipped, hero = hero, luck = luck,
        playable = playable, shape = _boardShape.value,
    ).copy(belt = Items.campaignItems, guardianGear = true)

    private fun debugEdit(change: (BattleState) -> BattleState) {
        if (_stage.value.busy && _stage.value.scene == null) return
        _battle.value?.let { setBattle(change(it)) }
    }

    fun debugHeroHp(hp: Int) = debugEdit { it.copy(heroHp = hp.coerceIn(1, it.heroMaxHp)) }
    fun debugEnemyHp(hp: Int) = debugEdit { it.copy(enemyHp = hp.coerceIn(1, it.enemy.maxHp)) }
    fun debugToggleInvincible() = debugEdit { it.copy(invincible = !it.invincible) }
    fun debugForceMove(move: EnemyMove) = debugEdit { it.copy(forcedMove = move) }
    fun debugCompanion(charm: Charm) = debugEdit { it.copy(companion = charm, familiarCharge = Charms.FAMILIAR_TURNS) }
    fun debugClearHazards() = debugEdit { it.copy(board = it.board.clearHazards()) }

    /** Applies a star to the selected tiles, or to a random plain tile when nothing is selected. */
    fun debugStar(kind: StarKind?) = debugEdit { s ->
        val targets = s.selection.ifEmpty { listOfNotNull(s.board.tiles.indices.filter { !s.board[it].lit }.randomOrNull(random)) }
        s.copy(board = targets.fold(s.board) { b, p -> b.withStar(p, kind) }, selection = emptyList())
    }

    fun debugGlow() = debugEdit { s ->
        val positions = s.selection.ifEmpty { listOf(s.board.tiles.indices.random(random)) }
        s.copy(board = positions.fold(s.board) { board, p -> board.withGlow(p) }, selection = emptyList())
    }

    fun debugHazard(hazard: Hazard, resistant: Boolean = false) = debugEdit { s ->
        val targets = s.selection.ifEmpty { BattleEngine.pickTargets(s.board, 1, random, hazard) }.filterNot { s.board[it].lit }
        val turns = when (hazard) {
            Hazard.ROOTED -> 2
            Hazard.FROZEN -> Board.FREEZE_TURNS
            Hazard.HEXED -> Board.HEX_TURNS
            Hazard.WILTED -> Board.WILT_TURNS
            else -> Board.HAZARD_TURNS
        }
        s.copy(board = s.board.withHazard(targets, hazard, turns, resistant), selection = emptyList())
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

    /** Plays the cut-in by itself. */
    fun debugCutIn() = debugPlay { state -> cutIn(killingLine(state.enemy.id), KillingBlows.CUT_IN_MS); backToFinishers() }

    /** The finisher for a word of any strength, against the foe in front of Wren. The foe is left standing. */
    fun debugFinisher(word: String, damage: Int, gentle: Boolean) = debugPlay {
        val strike = fakeStrike(word, damage, null as StarKind?) ?: return@debugPlay
        playFinisher(FinisherShow(strike, strike.tier.coerceIn(0, 5), gentle), null, null)
        backToFinishers()
    }

    private fun backToFinishers() = _debug.update { if (it.finishers) it.copy(panelOpen = true) else it }

    /** A companion taking its turn, on tiles picked at random. */
    fun debugPlayCompanion(charm: Charm) = debugPlay { state ->
        val tiles = state.board.tiles.indices.shuffled(random).take(2)
        playAid(AidEvent.of(FamiliarEvent(-System.nanoTime(), charm, tiles, "Lends a hand"), state)) {}
    }

    /** The boss's title card again, whole or in the short form for a boss Wren has met. */
    fun debugBossIntro(met: Boolean) {
        val s = _battle.value ?: return
        if (_stage.value.busy) return
        job?.cancel()
        _stage.value = Stage(busy = true, scene = Scene(SceneKind.INTRO, emptyList(), -1, introTitle((_screen.value as? Screen.Battle)?.index ?: Campaign.indexOf(s.enemy)), met = met))
    }

    fun debugAdaptive(fifths: Int) = debugEdit { it.copy(damageBonusFifths = fifths.coerceIn(0, AdaptiveDamage.MAX_BONUS)) }

    /** Runs [block] as the only thing playing, and leaves the battle as it was. */
    private fun debugPlay(block: suspend (BattleState) -> Unit) {
        val state = _battle.value ?: return
        if (_stage.value.busy) return
        job?.cancel()
        _stage.update { it.copy(busy = true) }
        job = viewModelScope.launch {
            skipping = false
            block(state)
            skipping = false
            _stage.update { it.copy(busy = false) }
        }
    }

    /** Plays an enemy move animation without changing the battle. */
    fun debugPlayEnemyMove(move: EnemyMove) {
        val battle = _battle.value ?: return
        if (_stage.value.busy) return
        val event = sampleEvent(battle, move, random)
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
        if (s.enemy.role != Role.REGULAR) return
        job = viewModelScope.launch {
            beat(INTRO_TITLE_MS)
            _stage.update { st -> st.scene?.let { st.copy(scene = it.copy(index = 0)) } ?: st }
        }
    }

    // ---- Saving a battle in progress -------------------------------------------------------

    /** Checkpoint the logical state before animation. A closed screen never clears a suspended run. */
    private fun saveBattle(paused: Boolean = false) {
        if (_fromDebug.value || _screen.value !is Screen.Battle) return
        val state = settled ?: return
        when (val save = checkpoint) {
            is CampaignSave.Active -> {
                val live = save.copy(battle = state, paused = paused)
                if (live == save && !state.isOver) return
                if (live.run.stage == ExpeditionStage.ENCOUNTER && state.isOver) {
                    publish(live)
                    val result = live.settle()
                    if (live.run.area in result.profile.history.progress.relit &&
                        live.run.area !in save.profile.history.progress.relit
                    ) newlyLit = live.run.area
                    publish(result)
                    reflect()
                    result.rewards?.let { earned ->
                        _banners.update { it + earned.achievements.map { a -> Unlock(a.key, a.value) } }
                    }
                } else if (live != save) publish(live)
            }
            is CampaignSave.Legacy -> {
                if (save.settled) return
                val meta = save.metadata.split(';').filterNot { it.startsWith("paused=") || it.startsWith("intro=") }
                val live = save.copy(battle = state, metadata = (meta + "paused=${if (paused) 1 else 0}").joinToString(";"))
                publish(live.settle())
                reflect()
            }
            is CampaignSave.MapState -> Unit
        }
    }

    private fun restoreCampaign(resuming: Boolean = false) {
        reflect()
        _fromDebug.value = false
        val save = checkpoint
        if (save is CampaignSave.MapState) {
            showChapter(Campaign.latestOpen(_beaten.value).number)
            return
        }
        val state: BattleState
        val paused: Boolean
        var meta = emptyMap<String, String>()
        when (save) {
            is CampaignSave.Active -> {
                showChapter(save.run.area)
                when (save.run.stage) {
                    ExpeditionStage.WALK -> { walk(save.run); return }
                    ExpeditionStage.PREPARATION, ExpeditionStage.ABANDONED, ExpeditionStage.COMPLETE -> {
                        publish(save.toMap()); openMap(); return
                    }
                    else -> Unit
                }
                state = checkNotNull(save.battle)
                paused = save.paused
            }
            is CampaignSave.Legacy -> {
                state = save.battle
                showChapter(requireNotNull(Campaign.chapterOf(state.enemy)).number)
                meta = save.metadata.split(';').associate { it.substringBefore('=') to it.substringAfter('=') }
                paused = meta["paused"] == "1"
            }
            else -> return
        }
        val index = Campaign.indexOf(state.enemy)
        if (!resuming && paused) {
            _paused.value = PausedBattle(index, state)
            return
        }
        if (save is CampaignSave.Active && save.run.stage != ExpeditionStage.ENCOUNTER) {
            settled = state
            _battle.value = state
            _screen.value = Screen.Battle(index)
            val win = state.phase == Phase.VICTORY
            val rewards = resultRewards()
            // The recap comes straight back, but a companion still has to arrive if Wren hasn't met them yet.
            val joins = win && Story.arrivesWith(state.enemy, save.run.history, rewards.charms.toSet())
            _stage.value = Stage(scene = Scene(if (win) SceneKind.VICTORY else SceneKind.DEFEAT,
                if (joins) told(Story.of(state.enemy).arrival) else emptyList(), 0, once = state.enemy.id.takeIf { joins }), rewards = rewards)
            atFork.value = save.run.stage == ExpeditionStage.FORK
        } else {
            if (state.isOver) {
                settled = state
                _screen.value = Screen.Battle(index)
                saveBattle()
            }
            enterSaved(state, index, meta)
        }
        if (resuming) saveBattle()
    }

    /** True while an expedition's fight stands exactly where it started. */
    private fun untouched(state: BattleState): Boolean =
        active?.run?.start?.let { it.turn == state.turn && it.enemyHp == state.enemyHp } == true

    /** Puts a saved battle on screen: same board, health, turn and scene; a pending enemy turn plays out. */
    private fun enterSaved(saved: BattleState, index: Int, meta: Map<String, String>) {
        val state = _words.value?.let { BattleEngine.resolveAuroras(saved, it) } ?: saved
        job?.cancel()
        settled = state
        allowRemarks(state.enemy)
        _battle.value = state
        _screen.value = Screen.Battle(index)
        syncInventory(state)
        val story = Story.of(state.enemy)
        val ended = meta["ended"]?.let { k -> listOf(SceneKind.VICTORY, SceneKind.DEFEAT).firstOrNull { it.name == k } }
        when {
            ended != null -> {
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
                _stage.value = Stage(scene = Scene(ended, emptyList(), 0), rewards = rewards)
            }
            // The deciding word landed but the result wasn't recorded yet: play the ending now.
            state.isOver -> job = viewModelScope.launch { runEnding() }
            // Closed or paused partway through the game's opening: start it again.
            untouched(state) && Story.opensWith(state.enemy, checkpoint.profile.history) ->
                _stage.value = Stage(busy = true, scene = entrance(state.enemy).copy(title = introTitle(index)))
            untouched(state) && practiceDue(state.enemy) -> practice { begin(state) }
            meta["intro"] != null && told(story.intro).isNotEmpty() -> {
                val line = (meta["intro"]?.toIntOrNull() ?: 0).coerceIn(0, story.intro.lastIndex)
                _stage.value = Stage(busy = true, scene = Scene(SceneKind.INTRO, story.intro, line, introTitle(index), once = BossIntros.metKey(state.enemy.id).takeIf { state.enemy.boss }))
            }
            state.phase == Phase.ENEMY_TURN -> {
                _stage.value = Stage(busy = true)
                job = viewModelScope.launch { beat(RESUME_ENEMY_MS); runEnemyTurn() }
            }
            else -> _stage.value = Stage()
        }
    }

    private companion object {
        const val REMARK_MS = 2400L
        /** How long a practice step stays up after it's done, so what it did can be seen. */
        const val LESSON_READ_MS = 1500L
        const val LESSON_ITEM_MS = 900L
        const val RESUME_ENEMY_MS = 600L
        /** Wren's turn-and-run, then the fade to the map after the last line. */
        const val FLEE_RUN_MS = 1300L
        const val FLEE_FADE_MS = 650L
        const val KEY_SHUFFLE_TIP = "shuffle_tip"
        const val KEY_BATTLE_MENU = "debugBattleMenu"
        const val KEY_STAFF = "staffSkin"
        const val KEY_BOARD_SHAPE = "board_shape"
        const val INTRO_TITLE_MS = 2200L
        const val WALK_MS = 3400L
        const val OUTRO_DISSOLVE_MS = 1700L
        /** After a finisher the foe is gone already: just long enough to see the star. */
        const val OUTRO_FINISHED_MS = 700L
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
    val letters = word.uppercase().replace("QU", "Q").filter { it in 'A'..'Z' }.mapIndexed { i, c ->
        val star = stars.getOrNull(i)
        StrikeLetter(Letters.face(c), c, Letters.power(c), star, -1L - i)
    }
    if (letters.isEmpty()) return null
    val echoes = List(letters.count { it.star == StarKind.METEOR }) { (damage + 1) / 2 }
    return StrikeEvent(-System.nanoTime(), word.uppercase(), letters, damage, echoes,
        com.starwright.game.logic.DamageParts(0, 100), com.starwright.game.logic.WordInfo(true),
        0, 0, 0, emptyList(), false, 0, tier = StrikeTiming.tier(damage))
}
