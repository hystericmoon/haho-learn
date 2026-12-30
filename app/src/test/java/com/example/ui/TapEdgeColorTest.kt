package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.components.TAP_EDGE_SOFT
import com.example.ui.components.TAP_EDGE_STRONG
import com.example.ui.components.tapEdgeColor
import com.example.ui.theme.*
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every pale button keeps a soft edge a child can still see on the cream page. */
class TapEdgeColorTest {
    private fun onCream(c: Color) = (ClayCreamCanvas.luminance() + 0.05f) / (c.luminance() + 0.05f)

    @Test
    fun `every light button colour has a soft visible edge and a strong one on request`() {
        listOf(
            ClayGlassWhite to ClayCardLip, SurfaceWhite to ClayCardLip.copy(alpha = 0.7f),
            ClaySunnyYellow to ClaySunnyLip, ClaySunnyTint to ClaySunnyTintLip,
            ClaySkyTint to ClaySkyTintLip, ClayMintGreen to ClayMintLip, ClayMintTint to ClayMintTintLip,
            ClayCoralTint to ClayCoralTintLip, ClayLavenderTint to ClayLavenderTintLip,
            ClayPeachTint to ClayPeachTintLip
        ).forEach { (fill, lip) ->
            val edge = tapEdgeColor(fill, lip)!!
            assertTrue("$fill edge ${onCream(edge)}", onCream(edge) in TAP_EDGE_SOFT..3f)
            val strong = tapEdgeColor(fill, lip, TAP_EDGE_STRONG)!!
            assertTrue("$fill strong edge ${onCream(strong)}", onCream(strong) >= TAP_EDGE_STRONG)
        }
    }

    @Test
    fun `dark buttons need no edge`() {
        assertNull(tapEdgeColor(ClayCocoa, ClayCocoaLip))
    }
}
