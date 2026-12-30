package com.example.ui.screens

import com.example.ui.components.isScreenTooTightForText
import com.example.ui.components.FitText
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.rememberPicture
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.InkMuted

/**
 * Inviting banner card inside Home / Studio to launch Pojok Cerita (12 interactive stories).
 */
@Composable
internal fun StoryCornerBannerCard(
    readCount: Int,
    totalCount: Int = 12,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val countBelow = isScreenTooTightForText(420.dp)
    val count: @Composable () -> Unit = {
        ClayGlassPill(
            text = "$readCount/$totalCount",
            fillColor = ClayGlassWhite,
            lipColor = ClaySunnyTintLip,
            textColor = ClayCocoa,
            icon = Icons.Rounded.Star
        )
    }
    ClayGlassCard(
        fillColor = ClaySunnyTint,
        lipColor = ClaySunnyLip,
        cornerRadius = 24.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("open_story_corner_cta")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clayGlassSurface(
                        fillColor = ClayGlassWhite,
                        lipColor = ClaySunnyTintLip,
                        cornerRadius = 18.dp,
                        lipHeight = 3.dp
                    )
            ) {
                Image(
                    painter = rememberPicture(R.drawable.clay_story_corner),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FitText(
                    text = "Pojok Cerita",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 1
                )
                FitText(
                    text = "12 kisah panjang Sirah, Sahabat & Ulama",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = InkMuted,
                    maxLines = 2
                )
                if (countBelow) count()
            }
            if (!countBelow) count()
        }
    }
}
