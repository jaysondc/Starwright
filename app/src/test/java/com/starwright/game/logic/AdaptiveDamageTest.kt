package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class AdaptiveDamageTest {
    private val random = Random(81)
    private val base = BattleEngine.start(Campaign.chapters.first().battles.first(), random,
        hero = HeroStats(maxHp = 100)).copy(guard = 4)

    private fun won(hp: Int) = base.copy(phase = Phase.VICTORY, heroHp = hp, enemyHp = 0)
    private fun history(pct: Int, bonus: Int = 0) = AdaptiveDamage(List(6) { pct }, bonus * 5)

    @Test fun warmupAndRollingHistory() {
        var state = AdaptiveDamage()
        assertEquals(state, state.record(1, won(95)))
        repeat(6) { state = state.record(2, won(85)) }
        assertEquals(0, state.bonusFifths)
        state = state.record(2, won(100))
        assertEquals(listOf(85, 85, 85, 85, 85, 100), state.recent)
        assertEquals(0, state.active(2))
        assertEquals(75, state.active(3))
        assertEquals(150, state.record(3, won(85)).bonusFifths)
    }

    @Test fun thresholdsCapsAndLosses() {
        for (pct in listOf(50, 65, 75)) assertEquals(100, history(pct, 20).record(3, won(pct)).bonusFifths)
        assertEquals(30, history(76).record(3, won(76)).bonusFifths)
        assertEquals(0, history(40, 10).record(3, won(40)).bonusFifths)
        assertEquals(50, history(40, 30).record(3, won(40)).bonusFifths)
        // One loss at 49% brings the trimmed mean to 39.2%, a 21.6 point reduction.
        val loss = history(49, 40).record(21, base.copy(phase = Phase.DEFEAT))
        assertEquals(0, loss.recent.last())
        assertEquals(92, loss.bonusFifths)
        for ((area, cap) in listOf(10 to 100, 11 to 150, 20 to 150, 21 to 175)) {
            assertEquals(cap * 5, history(100, cap - 1).record(area, won(100)).active(area))
        }
        assertEquals(500, history(100, 175).active(3))
    }

    private fun hit(move: EnemyMove, state: BattleState = base) = BattleEngine.enemyTurn(
        state.copy(phase = Phase.ENEMY_TURN, forcedMove = move, damageBonusFifths = 500), random)

    @Test fun scalesAfterGuardBeforeWardAndCapsEachHit() {
        val event = hit(EnemyMove.Flurry(3, 10, 10), base.copy(ward = 7)).lastEnemy!!
        assertEquals(listOf(12,12,12), event.hits)
        assertEquals(29, event.damage)
        assertEquals(50, hit(EnemyMove.Strike(50, 50)).lastEnemy!!.damage)
        assertEquals(0, hit(EnemyMove.Strike(10, 10), base.copy(invincible = true)).lastEnemy!!.damage)
        val siphon = hit(EnemyMove.Siphon(9), base.copy(enemyHp = 1))
        assertEquals(10, siphon.lastEnemy!!.damage)
        assertEquals(minOf(9, base.enemy.maxHp - 1), siphon.lastEnemy!!.healed)
        assertEquals(17, hit(EnemyMove.Strike(10, 10), base.copy(echo = 5)).lastEnemy!!.damage)
    }

    @Test fun powerUsesReducedBonusOnceAndWeakeningWins() {
        val move = EnemyMove.Strike(12, 12)
        assertEquals(24, hit(move, base.copy(windUp = true)).lastEnemy!!.damage)
        val rage = base.copy(enemy = base.enemy.copy(traits = Traits(enrageTurn = 1)))
        assertEquals(18, hit(move, rage).lastEnemy!!.damage)
        assertEquals(36, hit(move, rage.copy(windUp = true)).lastEnemy!!.damage)
        assertEquals(2, hit(move, base.copy(weakened = true)).lastEnemy!!.damage)
        assertEquals(listOf(2,16), hit(EnemyMove.Flurry(2,12,12), base.copy(weakened = true)).lastEnemy!!.hits)
    }

    @Test fun hazardCountAndOngoingDamageStayFixed() {
        val root = hit(EnemyMove.Root(2, 3, 10))
        assertEquals(12, root.lastEnemy!!.damage)
        assertEquals(2, root.board.tiles.count { it.hazard == Hazard.ROOTED && it.hazardTurns == 3 })
        val fire = hit(EnemyMove.Scorch(8, 10)).lastEnemy!!
        assertEquals(12, fire.damage)
        assertEquals(8, fire.scorchTaken)
        assertEquals(0, hit(EnemyMove.Mend(5)).lastEnemy!!.damage)
    }

    @Test fun preHealMinimumAndOldSaveDefaults() {
        val injured = base.copy(heroHp = 35, guardianGear = true, inventory = Inventory(mapOf(Item.DEWDROP to 3)),
            damageBonusFifths = 135)
        val healed = BattleEngine.useItem(BattleEngine.useItem(injured, Item.DEWDROP), Item.DEWDROP)
        assertEquals(35, healed.lowestBeforeHeal)
        val encoded = BattleSave.encode(healed)
        val live = BattleSave.decode(encoded) { base.enemy }!!
        assertEquals(135, live.damageBonusFifths)
        assertEquals(listOf(35), AdaptiveDamage().record(5, live.copy(phase = Phase.VICTORY)).recent)
        assertEquals(listOf(20), AdaptiveDamage().record(5, live.copy(phase = Phase.VICTORY, heroHp = 20)).recent)
        val old = encoded.lines().filterNot { it.startsWith("lowestBeforeHeal=") || it.startsWith("damageBonusFifths=") }
        val restored = BattleSave.decode(old.joinToString("\n")) { base.enemy }!!
        assertEquals(0, restored.damageBonusFifths)
        assertEquals(100, restored.lowestBeforeHeal)
        val oldMap = ExpeditionSave.encode(CampaignSave.MapState()).lines().filterNot {
            it.startsWith("recentHealth=") || it.startsWith("damageBonusFifths=")
        }
        assertEquals(AdaptiveDamage(), (ExpeditionSave.decode(oldMap.joinToString("\n")) as CampaignSave.MapState).history.adaptive)
    }

    @Test fun freshSeedCalibratesAndCarriesToNextChapter() {
        var map = Playtest.ready(3)
        assertEquals(0, map.history.adaptive.active(21))
        var run = map.prepare(21).depart(map.preselect(), random)
        var wins = 0
        while (true) {
            val opening = checkNotNull(run.start)
            assertEquals((wins - 6).coerceAtLeast(0) * 150, opening.damageBonusFifths)
            val result = run.finish(opening.copy(phase = Phase.VICTORY, enemyHp = 0))
            wins++
            if (result.cleared) {
                map = CampaignSave.MapState(result.history, result.inventory, result.luck, run.setup!!)
                break
            }
            var walk = result.leaveResult()
            if (walk.stage == ExpeditionStage.FORK) walk = walk.chooseRoute(true)
            run = walk.arrive(random)
        }
        assertEquals(9, wins)
        val restored = ExpeditionSave.decode(ExpeditionSave.encode(map)) as CampaignSave.MapState
        val next = restored.prepare(22).depart(restored.preselect(), random)
        assertEquals(450, next.start!!.damageBonusFifths)
    }

    @Test fun settlementSurvivesReloadAndRetryWithoutDoubleCounting() {
        val start = Playtest.ready(3)
        val map = start.copy(history = start.history.copy(adaptive = history(50, 40)))
        val run = map.prepare(21).depart(map.preselect(), random)
        val opening = checkNotNull(run.start)
        assertEquals(200, opening.damageBonusFifths)
        val terminal = CampaignSave.Active(run, opening.copy(phase = Phase.DEFEAT, heroHp = 0))
        val saved = ExpeditionSave.decode(ExpeditionSave.encode(terminal.settle())) as CampaignSave.Active
        val retry = saved.settle().run.retry()
        assertEquals(100, retry.start!!.damageBonusFifths)
        assertEquals(100, retry.history.adaptive.bonusFifths)
        assertEquals(1, retry.history.adaptive.recent.count { it == 0 })
        val abandoned = retry.abandon(retry.start)
        assertEquals(retry.history.adaptive, abandoned.history.adaptive)
    }

    @Test fun switchedOffItAddsNothingAndKeepsWhatItLearned() {
        val on = history(100, 40); val off = on.copy(enabled = false)
        assertEquals(200, on.active(21)); assertEquals(0, off.active(21))
        assertEquals(off, off.record(21, won(1)))
        assertEquals(on, off.copy(enabled = true))
    }

    @Test fun theSettingReachesAPausedFightAndIsSaved() {
        val start = Playtest.ready(3)
        val map = start.copy(history = start.history.copy(adaptive = history(100, 40)))
        val run = map.prepare(21).depart(map.preselect(), random)
        val live = CampaignSave.Active(run, run.start!!, paused = true)
        assertEquals(200, live.battle!!.damageBonusFifths)
        val off = live.withAdaptive(false) as CampaignSave.Active
        assertEquals(0, off.battle!!.damageBonusFifths)
        val saved = ExpeditionSave.decode(ExpeditionSave.encode(off)) as CampaignSave.Active
        assertEquals(false, saved.run.history.adaptive.enabled)
        assertEquals(200, (saved.withAdaptive(true) as CampaignSave.Active).battle!!.damageBonusFifths)
        // Every save from before the setting has it on.
        val old = ExpeditionSave.encode(map)
        assertEquals(false, old.contains("adaptiveOff"))
        assertEquals(true, (ExpeditionSave.decode(old) as CampaignSave.MapState).history.adaptive.enabled)
    }

    @Test fun forecastsCountTheBonusAndGiveOneOffsToTheAttackTheyLandOn() {
        val bare = base.copy(guard = 0)
        assertEquals(listOf(10), BattleEngine.incoming(bare, EnemyMove.Strike(10, 10))!!.low)
        assertEquals(listOf(20), BattleEngine.incoming(bare.copy(damageBonusFifths = 500), EnemyMove.Strike(10, 10))!!.low)
        val strike = EnemyMove.Strike(10, 10)
        val ahead = BattleEngine.incoming(bare, listOf(strike, EnemyMove.WindUp, strike, strike)).map { it?.low }
        assertEquals(listOf(listOf(10), null, listOf(20), listOf(10)), ahead)
    }
}
