package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/** Narrower than this, the boy gets too small to read, so the name stands alone. */
private val BoyWideFrom = 280.dp

/** Name only: how wide it is compared with its height. */
private const val NameRatio = 600f / 379f

/**
 * The Haho Learn logo in the yellow of the Hari Ini tab (ClaySunnyYellow, edge ClaySunnyLip): the boy beside the name when there is room,
 * otherwise the name alone.
 *
 * @param nameHeight height of the logo when the name stands alone.
 * @param allowBoy false where a Haho already stands nearby, so he is not shown twice.
 */
@Composable
fun HahoLogo(nameHeight: Dp, modifier: Modifier = Modifier, allowBoy: Boolean = true) {
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val withBoy = allowBoy && maxWidth >= BoyWideFrom
        Image(
            painter = painterResource(if (withBoy) R.drawable.logo_haho_boy else R.drawable.logo_haho_name),
            contentDescription = "Haho Learn",
            contentScale = ContentScale.Fit,
            modifier = if (withBoy) {
                Modifier.widthIn(max = 300.dp).fillMaxWidth().testTag("haho_logo_boy")
            } else {
                Modifier.height(nameHeight).widthIn(max = nameHeight * NameRatio).testTag("haho_logo_name")
            }
        )
    }
}
