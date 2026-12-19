package com.starwright.game.ui.art.wren

import com.starwright.game.logic.Rarity
import com.starwright.game.logic.StaffSkin
import kotlin.math.cos
import kotlin.math.sin

/**
 * How each staff skin is drawn on the rig. Rarity sets how much the staff moves: Common is still, Rare glows softly,
 * Epic has something that orbits or trails, Legendary sends out rays.
 */
internal data class StaffLook(val wood: Int, val star: Int, val accent: Int) {
    companion object {
        fun of(skin: StaffSkin) = when (skin) {
            StaffSkin.WILLOW -> StaffLook(WC.wood, WC.gold, WC.goldPale)
            StaffSkin.DRIFTWOOD -> StaffLook(0xFF9A8B78.toInt(), 0xFFFFF4D6.toInt(), 0xFFE4F2FF.toInt())
            StaffSkin.LANTERN -> StaffLook(0xFF6B4A33.toInt(), WC.gold, 0xFFFF9A5C.toInt())
            StaffSkin.HALO -> StaffLook(0xFF5B4A7A.toInt(), WC.gold, 0xFF7FC8FF.toInt())
            StaffSkin.TIDEBELL -> StaffLook(0xFF3F6F73.toInt(), 0xFFBFE6FF.toInt(), 0xFFC9B98F.toInt())
            StaffSkin.CRESCENT -> StaffLook(0xFF2C3566.toInt(), 0xFFFFF4D6.toInt(), 0xFFCFD6E6.toInt())
            StaffSkin.COMET -> StaffLook(0xFF4A3B6E.toInt(), 0xFFF2C14E.toInt(), 0xFFC7A8FF.toInt())
            StaffSkin.DAWN -> StaffLook(0xFFB0683E.toInt(), 0xFFFFD27A.toInt(), 0xFFFFAC85.toInt())
            StaffSkin.STARWRIGHT -> StaffLook(0xFF1F2547.toInt(), 0xFFFFF4D6.toInt(), 0xFFF2C14E.toInt())
        }
    }
}

/** The skin's extra around the star at [s], drawn behind the star itself. [still] freezes the motion. */
internal fun Gfx.drawStaffFlourish(skin: StaffSkin, s: V, tA: Float, still: Boolean) {
    val look = StaffLook.of(skin)
    val t = if (still) 0f else tA
    when (skin.rarity) {
        Rarity.COMMON -> Unit
        Rarity.RARE -> glow(s.x, s.y, 20f, look.accent, 0.28f + 0.12f * sin(t * TAU / 2200))
        Rarity.EPIC -> glow(s.x, s.y, 22f, look.accent, 0.3f)
        Rarity.LEGENDARY -> {
            glow(s.x, s.y, 26f, look.accent, 0.4f)
            val spin = t * TAU / 9000
            for (i in 0 until 8) {
                val a = spin + i * TAU / 8
                val r0 = 12f; val r1 = if (i % 2 == 0) 22f else 17f
                line(s.x + cos(a) * r0, s.y + sin(a) * r0, s.x + cos(a) * r1, s.y + sin(a) * r1, rgba(look.accent, 0.8f), 1.4f)
            }
        }
    }
    when (skin) {
        StaffSkin.LANTERN -> {
            line(s.x, s.y + 6, s.x, s.y + 12, WC.goldPale, 0.8f)
            fill(rrect(s.x - 3.2f, s.y + 12, 6.4f, 7.5f, 1.6f), look.accent)
            glow(s.x, s.y + 15.5f, 7f, look.accent, 0.5f)
        }
        StaffSkin.HALO -> stroke(ellipse(s.x, s.y - 1, 12.5f, 3.6f), look.accent, 1.3f)
        StaffSkin.TIDEBELL -> {
            line(s.x, s.y + 6, s.x, s.y + 10, look.accent, 0.8f)
            val p = begin(); p.moveTo(s.x - 3.5f, s.y + 16); p.quadTo(s.x - 3.5f, s.y + 10, s.x, s.y + 10); p.quadTo(s.x + 3.5f, s.y + 10, s.x + 3.5f, s.y + 16); p.close()
            fill(p, look.accent)
        }
        StaffSkin.CRESCENT -> {
            begin(); ellipseArc(s.x, s.y, 13f, 13f, TAU * 0.15f, TAU * 0.85f)
            stroke(path, look.accent, 2.4f)
            orbit(s, t, look.accent, 2, 15f)
        }
        StaffSkin.COMET -> {
            for (k in 1..5) fill(circle(s.x - 4f * k, s.y + 3.2f * k, 4.2f - 0.6f * k), rgba(look.accent, 0.75f - 0.13f * k))
            orbit(s, t, look.accent, 3, 16f)
        }
        StaffSkin.STARWRIGHT -> fill(star4(s.x, s.y, 17f, 3f, t * TAU / 12000), rgba(look.accent, 0.55f))
        else -> Unit
    }
}

private fun Gfx.orbit(s: V, t: Float, color: Int, n: Int, r: Float) {
    for (i in 0 until n) {
        val a = t * TAU / 3200 + i * TAU / n
        fill(circle(s.x + cos(a) * r, s.y + sin(a) * r * 0.7f, 1.5f), color)
    }
}
