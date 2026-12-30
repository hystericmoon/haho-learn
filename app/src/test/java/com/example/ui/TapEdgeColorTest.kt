package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.components.tapEdgeColor
import com.example.ui.theme.*
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every pale button needs an edge a child can see on the cream page (WCAG 1.4.11, 3:1). */
class TapEdgeColorTest {
    private fun onCream(c: Color) = (ClayCreamCanvas.luminance() + 0.05f) / (c.luminance() + 0.05f)

    @Test
    fun `edge reaches 3 to 1 on cream for every light button colour`() {
        listOf(
            ClayGlassWhite to ClayCardLip, SurfaceWhite to ClayCardLip.copy(alpha = 0.7f),
            ClaySunnyYellow to ClaySunnyLip, ClaySunnyTint to ClaySunnyTintLip,
            ClaySkyTint to ClaySkyTintLip, ClayMintGreen to ClayMintLip, ClayMintTint to ClayMintTintLip,
            ClayCoralTint to ClayCoralTintLip, ClayLavenderTint to ClayLavenderTintLip,
            ClayPeachTint to ClayPeachTintLip
        ).forEach { (fill, lip) ->
            val edge = tapEdgeColor(fill, lip)!!
            assertTrue("$fill edge ${onCream(edge)}", onCream(edge) >= 3f)
        }
    }

    @Test
    fun `dark buttons need no edge`() {
        assertNull(tapEdgeColor(ClayCocoa, ClayCocoaLip))
    }
}
