package com.starwright.game.logic

import com.starwright.game.ui.art.Creatures
import com.starwright.game.ui.info.InfoText
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class LateRoutesTest {
    private val rng = Random(21)
    private val words = WordList(setOf("star"))
    private fun ready(id: String): BattleState {
        val s = BattleEngine.start(Campaign.byId(id)!!, rng)
        val tiles = s.board.tiles.mapIndexed { i, t -> if (i < 4) t.copy(letter = "STAR"[i]) else t }
        return s.copy(board = s.board.copy(tiles = tiles), selection = (0..3).toList())
    }
    private fun cast(s: BattleState) = BattleEngine.cast(s, words, rng)
    private fun move(s: BattleState) = BattleEngine.enemyTurn(s.copy(phase = Phase.ENEMY_TURN), rng)

    @Test fun allPathsHaveAnEliteAndAReward() {
        assertEquals(229, Campaign.battles.size)
        assertEquals(30, LateRoutes.portraits.size)
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        var xp = 0
        for (c in Campaign.chapters) {
            val boss = c.battles.last()
            assertTrue(boss.boss)
            assertEquals(Charms.chapterGear[c.number - 1], Charms.guardianReward[boss.id])
            val elite = c.battles.single { it.role == Role.ELITE }
            assertEquals(elite, c.battles[c.battles.lastIndex - 1])
            xp += Campaign.required(c).sumOf { c.xp(it, true) }
            if (c.number <= 10) continue
            val count = when (c.number) {
                17, 27 -> 5
                20 -> 9
                30 -> 6
                else -> if (c.number < 20) 8 else 9
            }
            assertEquals(count, c.battles.size)
            for (e in c.battles) {
                assertTrue(e.id, e.maxHp in (c.number * 3)..(c.number * 20))
                assertTrue(InfoText.enemy(e).lines.contains(e.blurb))
                if (e.role == Role.ELITE || (e.boss && c.number > 20)) {
                    assertEquals(e.id, Creatures.asset(e.look, e.id))
                    val svg = xml.parse(File("src/main/assets/creatures/${e.id}.svg"))
                    assertEquals("0 0 120 120", svg.documentElement.getAttribute("viewBox"))
                }
            }
        }
        assertTrue(Levels.levelFor(xp) >= 39)
        assertEquals(listOf(66, 33), Campaign.byId("hollow")!!.phases.map { it.atPct })
    }

    @Test fun armorAndGuardMatchTheSelection() {
        val mammoth = ready("glass_mammoth")
        assertEquals(8, BattleEngine.preview(mammoth, words).parts.brace)
        val ice = mammoth.copy(board = mammoth.board.withHazard(listOf(1), Hazard.RIMED))
        assertEquals(0, BattleEngine.preview(ice, words).parts.brace)
        val star = ready("falling_star")
        assertEquals(listOf(18, 12, 6, 0), (0..3).map { star.copy(wordsCast = it).wordArmor })
        val engine = ready("astronomer_engine")
        assertEquals('S', engine.namedLetter)
        assertEquals(10, BattleEngine.preview(engine, words).parts.flat)
        assertEquals(12, engine.copy(selection = listOf(2)).wordArmor)
        assertTrue(InfoText.intent(engine).lines.contains(engine.signature))
        val spore = ready("spore_queen")
        assertEquals(12, move(spore.copy(moveIndex = 1, board = spore.board.withHazard(listOf(4, 5), Hazard.BLIGHTED))).brace)
        assertEquals(12, move(ready("gilded_burrower").copy(moveIndex = 1, stolenStars = listOf(StarKind.STAR))).brace)
        assertEquals(16, move(ready("debt_collector").copy(moveIndex = 2, stolenStars = listOf(StarKind.STAR), stolen = listOf(Item.DEWDROP))).brace)
    }

    @Test fun reactiveFightsRememberPreviousMoves() {
        fun resume(s: BattleState) = BattleSave.decode(BattleSave.encode(s), Campaign::byId)!!
        val archive = resume(cast(ready("unwritten")))
        assertEquals(listOf("STAR"), archive.archive)
        val repeated = ready("unwritten").copy(archive = archive.archive)
        assertTrue("Repeated word" to -25 in BattleEngine.preview(repeated, words).parts.boosts)
        val mirror = resume(move(ready("hollow_wren").copy(lastWord = "STARRY")))
        assertTrue(mirror.nextMove is EnemyMove.Flurry)
        assertTrue(move(mirror.copy(lastWord = "STAR")).nextMove is EnemyMove.Strike)
        val storm = ready("storm_shepherd").copy(stormCharge = 6)
        assertEquals(9, resume(cast(storm)).stormCharge)
        assertEquals(3, cast(storm.copy(board = storm.board.withStar(0, StarKind.STAR))).stormCharge)
        val cantor = ready("pale_cantor")
        assertEquals(listOf(WordType.NOUN, null, WordType.VERB, null), (0..3).map { cantor.copy(moveIndex = it).traits.deafTo })
        for (i in 0..1) {
            val after = move(ready("orchard_pyre").copy(moveIndex = i))
            val fires = after.board.tiles.indices.filter { after.board[it].hazard == Hazard.SMOULDERING }
            assertTrue(fires.isNotEmpty() && fires.all { it % after.board.columns % 2 == i })
        }
    }

    @Test fun oldMidnightCheckpointsKeepTheOriginalRoute() {
        val profile = Playtest.ready(2)
        val run = profile.prepare(11).depart(profile.preselect(), rng)
        val old = ExpeditionSave.encode(CampaignSave.Active(run, run.start))
            .lines().filterNot { it.startsWith("routeVersion=") }.joinToString("\n")
        val loaded = ExpeditionSave.decode(old) as CampaignSave.Active
        assertTrue(loaded.run.originalRoute)
        assertEquals(5, loaded.run.chapter.battles.size)
        assertEquals("night_heron", loaded.run.finish(loaded.battle!!.copy(phase = Phase.VICTORY, enemyHp = 0)).leaveResult().enemyId)
        assertEquals(8, run.chapter.battles.size)
    }

    @Test fun queuedSwitchesNeverWriteTestProgressToThePersonalFile() {
        val prefs = mutableMapOf<String, String>()
        val personal = ExpeditionStore({ prefs }) { prefs[ExpeditionSave.KEY] = it; true }
        var file: String? = null
        val test = Playtest({ file }) { file = it }
        val map = CampaignSave.MapState().withGuardianGear()
        val run = map.prepare(1).depart(map.preselect(), rng)
        val paused = CampaignSave.Active(run, run.start, paused = true)
        val pending = listOf(test.pendingWrite(0, paused, personal),
            test.pendingWrite(2, Playtest.ready(2), personal),
            test.pendingWrite(3, Playtest.ready(3), personal))
        pending.forEach { it() }
        assertEquals(3, test.load()?.first)
        test.restore()
        assertNull(file)
        assertEquals(paused, personal.load())
    }

    @Test fun debugCampaignsCanBeReplacedResumedAndRemoved() {
        var file: String? = null
        fun store() = Playtest({ file }) { file = it }
        for (act in 2..3) {
            val map = Playtest.ready(act)
            val opening = (act - 1) * 10 + 1
            val progress = map.history.progress
            assertEquals((1 until opening).toSet(), progress.relit)
            assertEquals((act - 1) * 5, progress.mastered.size)
            assertTrue(progress.isOpen(opening))
            assertFalse(progress.isOpen(opening + 1))
            assertEquals(act - 1, map.preselect().enhancedSlots)
            assertEquals(2, map.preselect().charms.size)
            assertNotNull(map.preselect().companion)
            store().save(act, map)
            assertEquals(act to map, store().load())
            val run = map.prepare(opening).depart(map.preselect(), rng)
            val paused = CampaignSave.Active(run, run.start, paused = true)
            store().save(act, paused)
            assertEquals(act to paused, store().load())
        }
        store().restore()
        assertNull(file)
        assertNull(store().load())
    }
}
