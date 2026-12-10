package com.example.ui

import androidx.compose.ui.unit.dp
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
import com.example.ui.components.hahoUseSplit
import org.junit.Assert.assertEquals
import org.junit.Test

class WindowLayoutTest {
    private fun layout(w: Int, h: Int) = hahoLayout(w.dp, h.dp)

    @Test
    fun classifiesTargetSizes() {
        assertEquals(HahoLayout.COMPACT, layout(360, 640))
        assertEquals(HahoLayout.COMPACT, layout(411, 891))
        assertEquals(HahoLayout.COMPACT, layout(891, 411))
        assertEquals(HahoLayout.TABLET_PORTRAIT, layout(673, 841))
        assertEquals(HahoLayout.TABLET_PORTRAIT, layout(600, 960))
        // 960x600 meets the numeric landscape rule (h >= 560), so it gets the tablet layout.
        assertEquals(HahoLayout.TABLET_LANDSCAPE, layout(960, 600))
        assertEquals(HahoLayout.TABLET_PORTRAIT, layout(768, 952))
        assertEquals(HahoLayout.TABLET_LANDSCAPE, layout(1024, 696))
        assertEquals(HahoLayout.TABLET_PORTRAIT, layout(800, 1280))
        assertEquals(HahoLayout.TABLET_LANDSCAPE, layout(1280, 800))
    }

    @Test
    fun splitKeepsOldBehaviourForWideCompact() {
        assertEquals(true, hahoUseSplit(layout(891, 411), 891.dp))
        assertEquals(true, hahoUseSplit(layout(960, 500), 960.dp))
        assertEquals(true, hahoUseSplit(layout(1024, 696), 1024.dp))
        assertEquals(false, hahoUseSplit(layout(411, 891), 411.dp))
        assertEquals(false, hahoUseSplit(layout(768, 952), 768.dp))
    }
}
