package com.starwright.game.ui

import com.starwright.game.logic.Campaign
import com.starwright.game.ui.art.svg.StripArt
import com.starwright.game.ui.art.svg.StripInfo
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test

class ActOneArtTest {
    @Test fun paintedRoutesCoverEveryEncounterAndPanInsideBounds() {
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        for (chapter in Campaign.chapters) {
            val n = chapter.number
            val path = "src/main/assets/strips/ch$n"
            val json = File("$path.json").readText()
            val stops = json.substringAfter("\"stops\":[").substringBefore(']').split(',').map(String::toFloat)
            val elite = json.substringAfter("\"elite\":").substringBefore(',').toFloatOrNull()
            val width = json.substringAfter("\"width\":").substringBefore('}').toFloat()
            val info = StripInfo(n, "", "", 5, stops, 0f, emptyMap(), elite, width)
            assertEquals("0 0 ${width.toInt()} 200", xml.parse(File("$path.svg")).documentElement.getAttribute("viewBox"))
            assertTrue(File("src/main/assets/pictures/region_$n.jpg").length() > 0)
            for (asset in listOf("map/region_$n", "murk/ch$n")) {
                assertEquals("svg", xml.parse(File("src/main/assets/$asset.svg")).documentElement.tagName)
            }
            assertEquals("svg", xml.parse(File("$path.svg")).documentElement.tagName)
            assertEquals(Campaign.required(chapter).size, stops.size)
            assertEquals(chapter.battles.size, info.route.size)
            if (elite != null) assertEquals(elite, info.route[info.route.lastIndex - 1])
            val before = StripArt.tokens(info, stops.size - 1f, 1f)
            assertEquals(1f, before["ce"])
            assertEquals(0f, before["full"])
            val after = StripArt.tokens(info, stops.size.toFloat())
            assertEquals(1f, after["full"])
            if (n == 7) assertEquals(1f, after["c5"], .001f)
            for (w in listOf(600f, 1080f, 2076f, 2800f)) {
                val h = 650f
                val span = w / StripArt.camera(info, w, h, 0f).scale
                var last = info.focus(0, span)
                for (index in info.route.indices) {
                    val next = info.focus(index, span)
                    if (index > 0) assertTrue(next > last)
                    for (frame in 0..60) {
                        val cam = StripArt.camera(info, w, h, last + (next - last) * frame / 60)
                        assertTrue(cam.tx <= .01f && cam.toScreenX(info.width) >= w - .01f)
                    }
                    last = next
                    // The gloom hangs past the foe, never over it, however far the camera is clamped.
                    val cam = StripArt.camera(info, w, h, next)
                    assertTrue(StripArt.gloomX(info, cam, index, info.stop(index), w * .72f) >= w * .72f + 52f * cam.scale - .01f)
                }
            }
        }
    }
}
