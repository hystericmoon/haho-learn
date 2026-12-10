package com.example.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp

/**
 * On tablet layouts nothing a child reads should drop below 14sp, and card body text should be
 * at least 16sp. This re-maps the small existing styles (bodySmall, bodyMedium, labelSmall,
 * labelMedium) one step up for [content] only, so call sites keep using the normal styles.
 */
@Composable
fun HahoTabletTypography(layout: HahoLayout, content: @Composable () -> Unit) {
    if (layout == HahoLayout.COMPACT) {
        content()
        return
    }
    val base = MaterialTheme.typography
    val bumped = base.copy(
        bodySmall = base.bodySmall.copy(fontSize = 16.sp, lineHeight = 22.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 23.sp),
        labelSmall = base.labelSmall.copy(fontSize = 14.sp, lineHeight = 19.sp),
        labelMedium = base.labelMedium.copy(fontSize = 14.sp, lineHeight = 19.sp)
    )
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = bumped,
        content = content
    )
}
