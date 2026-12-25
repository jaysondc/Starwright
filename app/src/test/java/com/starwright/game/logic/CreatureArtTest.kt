package com.starwright.game.logic

import com.starwright.game.ui.art.svg.CreatureMotion
import com.starwright.game.ui.art.svg.rigName
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test

class CreatureArtTest {
    @Test fun everyRouteAndPhaseHasArt() {
        val assets = File("src/main/assets")
        val rig = CreatureMotion(assets.resolve("enemies.css").readText())
        val foes = Campaign.battles + Campaign.original.flatMap { it.battles } +
            Tutorial.foe.copy(pattern = TutorialStep.entries.map { it.move }.distinct())
        val portraits = assets.resolve("creatures").listFiles()!!.map { it.nameWithoutExtension }.toSet()
        assertEquals(230, portraits.size)
        assertEquals(foes.map { it.id }.toSet(), portraits)
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val missing = mutableSetOf<String>()
        val moves = mutableSetOf<String>()
        for (enemy in foes.distinct()) {
            val file = assets.resolve("creatures/${enemy.id}.svg")
            val root = xml.parse(file).documentElement
            assertTrue(root.getAttribute("class").startsWith("cr s-"))
            val groups = root.getElementsByTagName("g")
            val classes = (0 until groups.length).map {
                val group = groups.item(it) as org.w3c.dom.Element
                val classes = group.getAttribute("class")
                if (classes.isNotEmpty()) {
                    rig.bind(classes, root.getAttribute("class").substringAfter("s-"),
                        com.starwright.game.ui.art.svg.SvgArt.styleMap(group.getAttribute("style")))
                    if (classes.startsWith("fx fx-")) moves += classes.removePrefix("fx fx-")
                }
                classes
            }
            assertTrue("mv" in classes)
            assertTrue(classes.any { it.startsWith("idl idl-") })
            for (move in enemy.pattern + enemy.phases.flatMap { it.pattern }) {
                val gesture = move.rigName { "fx fx-$it" in classes }
                if ("fx fx-$gesture" !in classes) missing += "${enemy.id}/$gesture"
            }
        }
        assertEquals(25, moves.size)
        moves.forEach { assertTrue(it, rig.hasMove(it)) }
        assertTrue(missing.toString(), missing.isEmpty())
    }
}
