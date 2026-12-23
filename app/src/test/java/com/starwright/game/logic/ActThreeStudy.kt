package com.starwright.game.logic

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.Executors
import kotlin.random.Random

/** Opt-in dynamic campaign study. Runs entirely in the test JVM, without emulator storage. */
class ActThreeStudy {
    private val bot = BalanceReport()
    private val start = Playtest.ready(3)
    private val out = File("build/act3")
    private val baseline = start.preselect()
    private val packed = baseline.copy(belt = Items.potions)

    private val mirror = packed.copy(charms = listOf(Charm.PRISM_STAFF, Charm.CLEAR_MIRROR))

    private class Trace {
        var connects = 0
        var light = 0
        var direct = 0
        var hitCount = 0
        var smallHits = 0
        var windups = 0
        var hushAttack = 0
        val moves = mutableMapOf<String, Int>()
        val hazards = IntArray(Hazard.entries.size)
        var strikeDamage = 0
        var boosted = 0
        var shushed = 0
        var stopped = 0
        var resisted = 0
        var absorbed = 0
        var cleansed = 0
        var protected = 0
        var armor = 0
        var starCasts = 0
        var themes = 0
        var lingering = 0
        var ticks = 0
        var forged = 0
        var casts = 0
        var letters = 0
        var shifts = 0
        var afflicted = 0
        var unsafe = 0
        fun observe(before: BattleState, after: BattleState) {
            if (before.phase == Phase.PLAYER_TURN) {
                if (before.hasAilments) afflicted++
                if (before.board.tiles.any { it.hazard != null }) unsafe++
                for (tile in before.board.tiles) tile.hazard?.let { hazards[it.ordinal]++ }
                after.lastStrike?.takeIf { it.id != before.lastStrike?.id }?.let {
                    casts++
                    forged += it.forged.size
                    if (it.theme != null) themes++
                    strikeDamage += it.totalDamage
                    if (it.parts.brace > 0 || it.parts.halved || it.parts.muffled) armor++
                    if (it.letters.any { letter -> letter.star != null }) starCasts++
                    if (it.parts.boosts.any { boost -> boost.first == Charm.LARK_MENTOR.label }) boosted++
                    letters += it.word.length
                }
            } else {
                lingering += minOf(before.enemyHp, before.enemyScorch + before.celestialBurn +
                    (if (before.starPoisonTurns > 0) before.poisonDamage else 0) +
                    (if (before.bleedTurns > 0) before.bleedPower else 0))
                after.lastEnemy?.takeIf { it.id != before.lastEnemy?.id }?.let {
                    ticks += it.scorchTaken + it.venomTaken + it.woundTaken + it.hexTaken
                    if (it.damage > 0) {
                        connects++
                        direct += it.damage
                        if (it.damage < 10) light++
                    }
                    hitCount += it.hits.size
                    smallHits += it.hits.count { hit -> hit in 1..9 }
                    if (it.move == EnemyMove.WindUp) windups++
                    if (before.hushed) {
                        shushed++
                        // Chapter 21 has just two non-attacking intents plus Rest.
                        if (!before.frozen && before.copy(hushed = false).nextMove.let { move ->
                                move !in listOf(EnemyMove.Rest, EnemyMove.WindUp) && move !is EnemyMove.Harden
                            }) hushAttack++
                    }
                    if (before.frozen) stopped++
                    if (it.resisted) resisted++
                    absorbed += it.absorbed
                    cleansed += it.cleansedHazards
                    protected += it.protectedDamage
                    val name = it.move.javaClass.simpleName
                    moves[name] = (moves[name] ?: 0) + 1
                }
            }
            if (after.stage > before.stage) shifts++
        }
    }

    private data class Scenario(val name: String, val gear: ExpeditionSetup,
        val elite: Boolean = true, val wide: Boolean = false, val g: Double? = null, val base: Boolean = false,
        val useItems: Boolean = true, val suppressHush: Boolean = false,
        val larkPeriod: Int = Charms.FAMILIAR_TURNS, val fixedDamage: Boolean = false)

    private class Log {
        val routes = StringBuilder()
        val fights = StringBuilder()
    }

    private fun attempt(map: CampaignSave.MapState, area: Int, case: Scenario, seed: Int,
                        trial: Int, restart: Int, log: Log, details: Boolean): Expedition {
        val profile = if (case.base) map.copy(history = map.history.copy(
            progress = map.history.progress.copy(mastered = emptySet()))) else map
        val setup = if (case.name == "matrix") case.gear else profile.copy(lastSetup = case.gear).preselect()
        val random = Random(seed)
        val shape = if (case.wide) BoardShape.WIDE else BoardShape.SQUARE
        var run = profile.prepare(area).depart(setup, random, shape = shape, playable = bot.words::isPlayable)
        val prefix = listOf(case.name, trial, area, restart).joinToString(",")
        var retries = 0
        var turns = 0
        var peak = 0
        var used = 0
        var placed = 0
        var survived = 0
        while (run.stage == ExpeditionStage.ENCOUNTER) {
            val trace = if (details) Trace() else null
            val opening = checkNotNull(run.start)
            val initial = if (case.fixedDamage) opening.copy(damageBonusFifths = 0) else opening
            val (stats, end) = bot.fight(initial, area, random, case.useItems,
                case.g ?: (0.95 + 0.015 * (area - 10)), 120, case.suppressHush, case.larkPeriod, trace?.let { it::observe }, potionsOnly = case.name == "three",
                huntThemes = case.name == "themes")
            check(end.isOver) { "Turn limit at ${end.enemy.id} in $prefix" }
            turns += stats.turns
            peak = maxOf(peak, stats.hpLostPct)
            used += end.spent.size
            placed += stats.placed
            survived += stats.surviving
            if (trace != null) {
                val moves = trace.moves.entries.joinToString("|") { "${it.key}:${it.value}" }
                log.fights.appendLine(listOf(prefix, end.enemy.id, end.enemy.role, stats.won, stats.turns,
                    stats.hpLostPct, stats.enemyTurns, stats.enemyDamage, stats.hazardMoves, stats.skippedHazards,
                    stats.requested, stats.placed, stats.surviving, trace.casts, trace.letters, trace.shifts,
                    trace.afflicted, trace.unsafe, trace.strikeDamage, trace.boosted, trace.shushed,
                    trace.stopped, trace.resisted, trace.absorbed, trace.cleansed, trace.protected, trace.armor,
                    trace.starCasts, end.damageTaken, trace.connects, trace.light, trace.direct, trace.hitCount,
                    trace.smallHits, trace.windups, trace.hushAttack, initial.heroMaxHp, initial.guard, initial.ward,
                    initial.damageBonusFifths / 5.0, moves, trace.hazards.joinToString(","), trace.themes, trace.forged, trace.lingering, trace.ticks, end.spent.joinToString("|")).joinToString(","))
            }
            run = run.finish(end)
            if (run.cleared || run.stage == ExpeditionStage.DEFEAT) break
            if (run.stage == ExpeditionStage.RETRY) {
                retries++
                run = run.retry()
            } else {
                run = run.leaveResult()
                if (run.stage == ExpeditionStage.FORK) run = run.chooseRoute(case.elite)
                run = run.arrive(random, playable = bot.words::isPlayable)
            }
        }
        log.routes.appendLine(listOf(prefix, seed, profile.history.xp, profile.history.hero.level,
            setup.enhancedSlots, setup.charms.joinToString("|"), setup.companion ?: "", setup.belt.joinToString("|"),
            run.cleared, run.earnedMastery, retries, turns, peak, used, placed, survived,
            Items.campaignItems.joinToString("|") { profile.inventory[it].toString() },
            Items.campaignItems.joinToString("|") { run.inventory[it].toString() }).joinToString(","))
        return run
    }

    private fun journey(case: Scenario, trial: Int, snapshots: MutableList<CampaignSave.MapState>? = null): Log {
        var map = start
        val log = Log()
        for (area in 21..30) {
            snapshots?.add(map)
            var restart = 0
            while (true) {
                val seed = 7919 * (trial + 1) + area + restart * 100003
                val run = attempt(map, area, case, seed, trial, restart, log, snapshots == null)
                map = CampaignSave.MapState(run.history, run.inventory, run.luck, checkNotNull(run.setup))
                if (run.cleared) break
                if (++restart >= 12) return log
            }
        }
        return log
    }

    private fun <T> subsets(list: List<T>, limit: Int): List<List<T>> = buildList {
        fun addFrom(from: Int, chosen: List<T>) {
            add(chosen)
            if (chosen.size < limit) for (i in from until list.size) addFrom(i + 1, chosen + list[i])
        }
        addFrom(0, emptyList())
    }

    private fun personal() = listOf(
        Scenario("mirror", mirror, useItems = false),
        Scenario("mirrorDirect", mirror, elite = false, useItems = false),
        Scenario("mirrorBoost", mirror, useItems = false, suppressHush = true),
        Scenario("mirrorSolo", mirror.copy(companion = null), useItems = false),
        Scenario("mirrorCasual", mirror, g = 0.95, useItems = false),
        Scenario("mirrorSkilled", mirror, g = 1.30, useItems = false),
        Scenario("mirrorItems", mirror),
        Scenario("noMirror", mirror.copy(charms = listOf(Charm.PRISM_STAFF)), useItems = false),
    )

    private fun timing() = listOf(
        Scenario("five", mirror, useItems = false, larkPeriod = 5),
        Scenario("six", mirror, useItems = false, larkPeriod = 6),
        Scenario("fiveSkilled", mirror, g = 1.30, useItems = false, larkPeriod = 5),
        Scenario("sixSkilled", mirror, g = 1.30, useItems = false, larkPeriod = 6),
        Scenario("soloSkilled", mirror.copy(companion = null), g = 1.30, useItems = false),
    )

    private fun anchors(): List<CampaignSave.MapState> {
        val snapshots = mutableListOf<CampaignSave.MapState>()
        journey(Scenario("anchor", packed), 0, snapshots)
        check(snapshots.size == 10)
        return snapshots
    }

    // Isolate one chapter at a time. No XP, supply or survivor bias between compared loadouts.
    private fun controls(trials: Int): Sequence<() -> Log> = sequence {
        for ((index, map) in anchors().withIndex()) {
            val area = index + 21
            val current = map.copy(lastSetup = packed).preselect()
            val variants = listOf(
                Scenario("packed", current), Scenario("seed", current.copy(belt = emptyList())),
                Scenario("baseSlots", current, base = true),
                Scenario("noCompanion", current.copy(companion = null)),
                Scenario("noEngine", current.copy(charms = listOf(Charm.PRISM_STAFF))),
                Scenario("noPrism", current.copy(charms = current.charms.take(1))),
                Scenario("direct", current, elite = false), Scenario("wide", current, wide = true),
                Scenario("skilled", current, g = 1.3), Scenario("casual", current, g = 0.95),
            )
            for (case in variants + personal()) yield {
                val log = Log()
                repeat(trials) { trial ->
                    attempt(map, area, case, 7919 * (trial + 1) + area, trial, 0, log, true)
                }
                log
            }
        }
    }

    private fun matrix(trials: Int): Sequence<() -> Log> = sequence {
        for ((index, map) in anchors().withIndex()) {
            val area = index + 21
            val gear = ExpeditionEquipment(map.history.progress, map.history.owned, map.inventory)
            val capacity = map.history.progress.capacity
            check(capacity.enhancedSlots == 2)
            val belts = subsets(gear.items, capacity.itemSlots)
            for (charms in subsets(gear.charms.sorted(), capacity.charmSlots)) {
                for (companion in gear.companions.sorted() + listOf<Charm?>(null)) {
                    yield {
                        val log = Log()
                        repeat(trials) { trial ->
                            for (belt in belts) {
                                val setup = gear.lock(ExpeditionSetup(charms, belt, companion))
                                val case = Scenario("matrix", setup)
                                attempt(map, area, case, 98731 * (trial + 1) + area, trial, 0, log, false)
                            }
                        }
                        log
                    }
                }
            }
        }
    }

    // Fresh profiles. Carry the actual inventory, mastery, earned gear and adaptive history through restarts.
    private fun campaign(name: String, trial: Int): Log {
        var map = CampaignSave.MapState().withGuardianGear()
        val log = Log()
        for (area in 1..30) {
            // Stress case for a player who replays until each unlocked stock is full.
            if (name == "farm") {
                val available = Campaign.chapters.take(area - 1).flatMap { it.battles }
                    .flatMap { it.drops.weights }.map { it.first }.toSet()
                map = map.copy(inventory = available.fold(map.inventory) { bag, item -> bag.add(item, item.cap) })
            }
            val owned = map.history.owned
            val preferred = if (name == "stock") listOf(Charm.SUPPLY_CASE, Charm.BOTTLE_RACK) else emptyList()
            val charms = (preferred + listOf(Charm.PRISM_STAFF, Charm.PRISM_CHAIN, Charm.CLEAR_MIRROR,
                Charm.BRASS_SPURS, Charm.PAINTER_LEDGER, Charm.TRAIL_RATION)).filter { it in owned }.take(2)
            val friends = when (name) {
                "keeper" -> listOf(Charm.GLASS_CROW, Charm.LANTERN_KEEPER, Charm.MOSS_FOX)
                "stock" -> listOf(Charm.TANSY)
                "solo" -> emptyList()
                else -> listOf(Charm.LARK_MENTOR, Charm.MOTH_GUIDE, Charm.TANSY)
            }
            val gear = ExpeditionSetup(charms, companion = friends.firstOrNull { it in owned })
            val case = Scenario(name, gear, elite = name != "direct", wide = name == "wide",
                useItems = name != "dry", fixedDamage = name == "fixed",
                g = when (name) {
                    "casual" -> .95
                    "skilled" -> 1.30
                    else -> if (area <= 10) .65 + (area - 1) / 30.0 else null
                })
            for (restart in 0 until 12) {
                val seed = 7919 * (trial + 1) + area + restart * 100003
                val run = attempt(map, area, case, seed, trial, restart, log, true)
                map = CampaignSave.MapState(run.history, run.inventory, run.luck, checkNotNull(run.setup))
                if (run.cleared) break
                if (restart == 11) return log
            }
        }
        return log
    }

    @Test fun study() {
        val mode = System.getenv("ACT3_STUDY").orEmpty()
        assumeTrue(mode in listOf("campaign", "journeys", "matrix", "controls", "focus", "scaling"))
        val trials = (System.getenv("ACT3_TRIALS") ?: "1").toInt()
        require(trials > 0)
        val cases = personal() + listOf(Scenario("seed", baseline), Scenario("packed", packed),
            Scenario("direct", packed, elite = false), Scenario("wide", packed, wide = true),
            Scenario("casual", packed, g = 0.95), Scenario("skilled", packed, g = 1.30),
            Scenario("baseSlots", packed, base = true), Scenario("noCompanion", packed.copy(companion = null)),
            Scenario("noCharms", packed.copy(charms = emptyList())),
            Scenario("bare", ExpeditionSetup(belt = Items.potions)))
        val jobs = when (mode) {
            "campaign" -> (System.getenv("CAMPAIGN_CASES") ?: "full,direct,wide,dry,fixed,casual,skilled,three,stock,keeper,solo,themes,farm")
                .split(",").asSequence().flatMap { name ->
                    (0 until trials).asSequence().map { i -> { campaign(name, i) } }
                }
            "scaling" -> listOf(
                Scenario("mirror", mirror, useItems = false),
                Scenario("mirrorSkilled", mirror, g = 1.30, useItems = false),
                Scenario("expert", mirror, g = 1.90, useItems = false),
                Scenario("packed", packed),
            ).flatMap { listOf(it, it.copy(name = it.name + "Fixed", fixedDamage = true)) }
                .asSequence().flatMap { case ->
                    (0 until trials).asSequence().map { i -> { journey(case, i) } }
                }
            "focus" -> (personal() + timing()).asSequence().flatMap { case ->
                (0 until trials).asSequence().map { trial ->
                    {
                        val log = Log()
                        attempt(start, 21, case, 7919 * (trial + 1) + 21, trial, 0, log, true)
                        log
                    }
                }
            }
            "matrix" -> matrix(trials)
            "controls" -> controls(trials)
            else -> cases.asSequence().flatMap { case ->
                (0 until trials).asSequence().map { i -> { journey(case, i) } }
            }
        }
        out.mkdirs()
        val pool = Executors.newFixedThreadPool(6)
        try {
            File(out, "$mode.csv").printWriter().use { routes ->
                File(out, "$mode-fights.csv").printWriter().use { fights ->
                    routes.println("case,trial,area,restart,seed,xp,level,slots,charms,companion,belt,clear,mastery,retries,turns,peakLoss,used,placed,surviving,stock,endStock")
                    fights.println("case,trial,area,restart,enemy,role,win,turns,loss,enemyTurns,damage,hazardMoves,skipped,requested,placed,surviving,casts,letters,shifts,afflicted,unsafe,strikeDamage,larkBoosts,hushed,frozenTurns,resisted,absorbed,cleansed,protected,armor,starCasts,taken,connects,light,direct,hitCount,smallHits,windups,hushAttack,maxHp,guard,ward,bonusPct,moves," + Hazard.entries.joinToString(",") + ",themes,forged,indirect,ticks,spent")
                    jobs.chunked(120).forEach { batch ->
                        for (task in batch.map { job -> pool.submit<Log> { job() } }) {
                            val log = task.get()
                            routes.print(log.routes)
                            fights.print(log.fights)
                        }
                        routes.flush()
                    }
                }
            }
        } finally {
            pool.shutdownNow()
        }
    }
}
