package com.starwright.game.logic

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExpeditionSaveTest {
    private val random = Random(107)
    private val disk = mutableMapOf<String, Any>()
    private fun store() = ExpeditionStore({ disk }) { disk[ExpeditionSave.KEY] = it; true }
    private fun reload(save: CampaignSave): CampaignSave {
        store().save(save)
        return store().load()
    }

    private fun begin(area: Int = 2, shape: BoardShape = BoardShape.DEFAULT): Expedition {
        val history = ExpeditionHistory(
            xp = 321, owned = setOf(Charm.FEATHER, Charm.WICK),
            progress = ExpeditionProgress((1..7).toSet(), setOf(1)),
            eliteClaims = mapOf("old_snapjaw" to Charm.GLOVES),
            areas = mapOf(1 to AreaRecords(3, 8, WordRecord("WREN", 17), WordRecord("QUIZ", 40), true, false)),
        )
        return Expedition.prepare(area, Inventory().add(Item.EMBER_VIAL), history = history).depart(
            ExpeditionSetup(listOf(Charm.FEATHER), listOf(Item.DEWDROP, Item.EMBER_VIAL), Charm.WICK),
            random, shape = shape)
    }

    private fun checkpoint(run: Expedition, live: BattleState? = null): Expedition {
        val save = CampaignSave.Active(run, live)
        val back = reload(save) as CampaignSave.Active
        assertEquals(save, back)
        return back.run
    }

    @Test fun liveAndOpeningStaySeparateAcrossProcessDeath() {
        for (shape in BoardShape.entries) {
            val run = begin(shape = shape)
            val opening = run.start!!
            val spent = BattleEngine.useItem(opening.copy(heroHp = 1), Item.DEWDROP)
            val drawn = BattleEngine.newLetters(spent, random)
            val live = BattleEngine.useItem(drawn.copy(phase = Phase.PLAYER_TURN, itemUsed = false), Item.EMBER_VIAL)
                .copy(moveIndex = 3, turn = 4, longestCast = WordRecord("LANTERN", 35), familiarCharge = 3,
                    board = drawn.board.withHazard(listOf(1), Hazard.ROOTED, 12), phase = Phase.ENEMY_TURN)
            val back = reload(CampaignSave.Active(run, live, paused = true)) as CampaignSave.Active
            assertTrue(back.paused)
            assertEquals(opening, back.run.start)
            assertEquals(live.copy(heroHit = null), back.battle)
            assertFalse(back.run.masteryEligible(back.battle))
            val loss = back.battle!!.copy(phase = Phase.DEFEAT, heroHp = 0)
            val retry = checkpoint(back.run.finish(loss), loss).retry()
            val resumed = checkpoint(retry, retry.start)
            assertEquals(opening.board, resumed.start!!.board)
            assertEquals(1, resumed.retriesLeft)
            assertFalse(resumed.temporaryDewdrop)
            assertEquals(0, resumed.inventory[Item.EMBER_VIAL])
            assertEquals(2, resumed.records.itemsUsed)
            assertTrue(resumed.usedNewLetters)
        }
    }

    @Test fun forkAndBothWalkDestinationsRoundTrip() {
        var run = begin()
        repeat(3) { i ->
            val victory = run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0)
            run = checkpoint(run.finish(victory), victory).leaveResult()
            if (i < 2) run = checkpoint(run).arrive(random)
        }
        assertEquals(ExpeditionStage.FORK, checkpoint(run).stage)
        for (elite in listOf(true, false)) {
            val walk = checkpoint(run.chooseRoute(elite))
            assertEquals(if (elite) Role.ELITE else Role.BOSS, walk.arrive(random).start!!.enemy.role)
        }
    }

    @Test fun interruptedSettlementRecoversWithoutPayingTwice() {
        val run = begin(7)
        val battle = run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0,
            drops = listOf(Item.DEWDROP), inventory = run.inventory.add(Item.DEWDROP))
        val pending = CampaignSave.Active(run, battle)
        var writes = 0
        val interrupted = ExpeditionStore({ disk }) {
            if (++writes == 2) false else { disk[ExpeditionSave.KEY] = it; true }
        }
        assertThrows(IllegalStateException::class.java) { interrupted.settle(pending) }
        val restored = store().load()
        assertEquals(pending, restored)
        val result = store().settle(restored) as CampaignSave.Active
        assertEquals(1, result.run.history.areas.getValue(7).completions)
        assertEquals(1, result.run.inventory[Item.DEWDROP])
        assertEquals(run.history.xp + Levels.xpForWin(7, Role.BOSS, true), result.run.history.xp)
        assertEquals(result, store().settle(store().load()))
        val map = result.copy(run = result.run.leaveResult()).toMap()
        assertEquals(map, reload(map))
    }

    @Test fun resultRestoresXpEquipmentAndAchievementDisplay() {
        val run = Expedition.prepare(1, history = ExpeditionHistory(xp = Levels.xpToReach(2) - 1)).depart(ExpeditionSetup(), random)
        val win = run.start!!.copy(phase = Phase.VICTORY, enemyHp = 0)
        store().settle(CampaignSave.Active(run, win))
        val saved = store().load() as CampaignSave.Active
        val rewards = requireNotNull(saved.rewards)
        assertEquals(10, rewards.xp)
        assertEquals(1, rewards.levelFrom)
        assertEquals(2, rewards.levelTo)
        assertEquals(setOf(Charm.FEATHER), rewards.equipment)
        assertEquals(0, rewards.achievements[Achievement.FIRST_LIGHT])
        assertSame(saved, saved.settle())
    }

    @Test fun oldWinsAreHistoryAndExcessGearRemainsOwned() {
        disk["chapter1_cleared"] = 3
        val gear = listOf(Charm.FEATHER, Charm.LENS, Charm.DEWCUP)
        disk["loadout"] = Loadout(gear.toSet(), gear).encode()
        val map = store().load() as CampaignSave.MapState
        assertEquals(30, map.history.xp)
        assertEquals(gear.toSet(), map.history.owned)
        assertEquals(gear.take(1), map.preselect().charms)
        assertTrue(map.history.progress.relit.isEmpty())
        assertEquals("gloomwisp", map.prepare(1).enemyId)
        disk["xp"] = 999
        assertEquals(map, store().load())
    }

    @Test fun migrationDerivesCapacityWithoutFabricatingRecords() {
        disk["beaten"] = Campaign.original.take(7).flatMap(Campaign::required).joinToString(",") { it.id }
        disk["xp"] = 1111
        disk["inventory"] = Inventory().add(Item.DEWDROP, 4).encode()
        disk["stats"] = Stats(longestWords = listOf(WordRecord("STARS", 23))).encode()
        val old = listOf(Charm.PIP, Charm.FEATHER, Charm.WICK)
        disk["loadout"] = Loadout(old.toSet(), old).encode()
        val map = store().load() as CampaignSave.MapState
        assertEquals(1111, map.history.xp)
        assertEquals(4, map.inventory[Item.DEWDROP])
        assertEquals("STARS", map.history.stats.longestWords.single().word)
        assertEquals(EquipmentCapacity(3, 2, 1, 0), map.history.progress.capacity)
        assertTrue(map.history.areas.isEmpty())
        assertTrue(map.history.progress.mastered.isEmpty())
        assertEquals(Charm.PIP, map.preselect().companion)
        assertEquals(listOf(Charm.FEATHER), map.preselect().charms)
        assertEquals(old.toSet(), map.history.owned)
    }

    @Test fun pausedLegacyBossCanFinishOnceWithOriginalSetup() {
        val chapter = Campaign.chapter1
        val boss = chapter.battles.last()
        val gear = listOf(Charm.WICK, Charm.PIP, Charm.FEATHER)
        val battle = BattleEngine.start(boss, random, charms = gear)
        disk["battle_in_progress"] = BattleSave.encode(battle).lines()
            .filterNot { it.startsWith("snapshot=") }.joinToString("\n")
        disk["battle_in_progress_stage"] = "index=5;paused=1"
        disk["beaten"] = chapter.battles.dropLast(1).joinToString(",") { it.id }
        disk["xp"] = 100
        val paused = store().load() as CampaignSave.Legacy
        assertEquals(gear, paused.battle.charms)
        val victory = paused.copy(battle = paused.battle.copy(phase = Phase.VICTORY, enemyHp = 0))
        val result = store().settle(victory) as CampaignSave.Legacy
        assertEquals(result, store().settle(store().load()))
        val map = result.toMap()
        assertEquals(140, map.history.xp)
        assertEquals(setOf(1), map.history.progress.relit)
        assertTrue(map.history.areas.isEmpty())
        assertEquals(map, reload(map))
    }

    @Test fun legacyResultMarkerPreventsDuplicateAward() {
        val win = begin(1).start!!.copy(phase = Phase.VICTORY, enemyHp = 0)
        disk["battle_in_progress"] = BattleSave.encode(win)
        disk["battle_in_progress_stage"] = "index=0;ended=VICTORY;xp=10"
        disk["xp"] = 10
        val result = store().settle(store().load()) as CampaignSave.Legacy
        assertEquals(10, result.toMap().history.xp)
        assertEquals(result, store().load())
    }

    @Test fun missingLegacyFieldsUseDefaultsAndUnknownVersionIsPreserved() {
        val fresh = store().load() as CampaignSave.MapState
        assertEquals(Inventory.STARTING, fresh.inventory)
        assertEquals(0, fresh.history.xp)
        disk[ExpeditionSave.KEY] = "version=99"
        assertThrows(IllegalArgumentException::class.java) { store().load() }
        assertEquals("version=99", disk[ExpeditionSave.KEY])
    }
}
