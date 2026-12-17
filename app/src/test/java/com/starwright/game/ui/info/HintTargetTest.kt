package com.starwright.game.ui.info

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.*
import org.junit.Test

class HintTargetTest {
    @Test fun moveUsesVisibleTargetInTheSameWindow() {
        val info = InfoController()
        val row = HintTarget({ Rect(0f, 0f, 100f, 40f) }) { InfoCard("Row", emptyList()) }
        var visible: Rect? = Rect(50f, 0f, 80f, 40f)
        val icon = HintTarget({ visible }) { InfoCard("Lens", emptyList()) }
        info.targets.addAll(listOf(row, icon))
        assertSame(row, info.targetAt(Offset(10f, 10f)))
        val point = Offset(60f, 10f)
        assertSame(icon, info.targetAt(point))
        assertNull(InfoController().targetAt(point))
        visible = null
        assertSame(row, info.targetAt(point))
        info.targets.remove(row)
        assertNull(info.targetAt(point))
    }
}
