package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R

// Measured on clay_hero_ship.webp, 513 x 640.
private const val SHIP_WIDTH = 513f
private const val SHIP_HEIGHT = 640f
/** Everything above the front rim: what is below it is hidden by the hull. */
private const val ABOVE_RIM = "M-200 -200H713V395L500 434L402 498L292 533L130 503L14 469L-200 440Z"
private const val KID_X = 262f
private const val KID_FEET_Y = 600f
private const val KID_SCALE = 0.9f

/** The boy as captain of the home screen's ship: he stands behind the front rim, never on the water. */
@Composable
fun HahoKidShip(look: HahoKidLook, contentDesc: String?, modifier: Modifier = Modifier) {
    val kid = remember(look) { kidFigure(look) }
    val rim: Path = remember { PathParser().parsePathString(ABOVE_RIM).toPath() }
    Box(modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.clay_hero_ship),
            contentDescription = contentDesc,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .aspectRatio(SHIP_WIDTH / SHIP_HEIGHT, matchHeightConstraintsFirst = true)
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val fit = size.width / SHIP_WIDTH
                    withTransform({ scale(fit, fit, Offset.Zero) }) {
                        clipPath(rim) {
                            withTransform({
                                translate(KID_X, KID_FEET_Y)
                                scale(KID_SCALE, KID_SCALE, Offset.Zero)
                            }) { drawKidOps(kid) }
                        }
                    }
                }
        )
    }
}
