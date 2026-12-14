package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Haho Learn — Pop-Up Notebook Studio Palette (Paper, Ink & Crayon)
// 100% flat crisp colors + lightweight WebP grain for 60fps on Android 7.0 tablets
// ============================================================================

// Core canvases & paper tones
val SurfaceWhite = Color(0xFFFFFFFF)
val CanvasCream = Color(0xFFFEF9EB)
val CanvasParent = Color(0xFFF6F7FA)
val PaperWarm = Color(0xFFF7EFE0)
val PaperDot = Color(0xFFE6DFD1)
val PaperNotebookLine = Color(0xFFDCE7F2)
val PaperMarginRule = Color(0xFFF0C6C1)
val PaperCardstockEdge = Color(0xFFE7DEC9)
val SurfaceMuted = Color(0xFFF0F2F7)

// High-contrast fountain-pen & marker inks (WCAG AA/AAA)
val InkNavy = Color(0xFF13365A)      // 11.8:1 on white, plain solid logo & headings
val InkBlack = Color(0xFF111315)     // 18.6:1 on white, sharp cardstock ink pills
val InkMuted = Color(0xFF4E5B6B)     // >= 6.5:1 on white, secondary metadata on light surfaces
val InkSubtle = Color(0xFF7B8794)    // Decorative / large bold only

// Borders
val BorderWarm = Color(0xFFE6DFD1)
val BorderCool = Color(0xFFDCE2EC)

// Signature vibrant crayon & cut-paper blocks
val AquaPrimary = Color(0xFF74C0C0)     // Sunlit Aqua (Matematika, selected tile, Prespa river)
val AquaSeafoam = Color(0xFFA8DFDC)     // Light seafoam sky/water tint
val AquaDeep = Color(0xFF478E90)        // Deep teal accent
val TerracottaCoral = Color(0xFFCE4841) // Brick Terracotta (Bahasa Indonesia, warm emphasis)
val BunkyTangerine = Color(0xFFEB7940)  // Vibrant Tangerine (Google Sign-In, fraction bars)
val SunnyYellow = Color(0xFFFED84F)     // Sunny Yellow (Home hero band)
val MarigoldAmber = Color(0xFFF6AA3D)   // Marigold Crayon (Stars, Audio, IPAS)
val PeriwinkleBlue = Color(0xFF5C72C0)  // Periwinkle Ink (Child pill, Bahasa Arab, active node)
val ChartreuseLime = Color(0xFFDDE062)  // Chartreuse Lime (Celebration banner, map hills)
val BlushPeach = Color(0xFFF5C5A8)      // Soft Peach (Shoreline banks, gentle retry banner)
val SageMint = Color(0xFFC7DCC1)        // Soft Sage (Botanical accent)
val CrayonMint = Color(0xFF7ED4B4)      // Fresh crayon mint
val LavenderMist = Color(0xFFE2E4EF)    // Soft Periwinkle tint
val ForestTeal = Color(0xFF2B6F67)      // Deep botanical teal (PAI / Baina Yadaik)
val DeepBerry = Color(0xFF7B354B)       // Rich berry (Bahasa Inggris)

// Light opaque sticker-card tints (never semi-transparent over cardstock shadow)
val StickerTintSky = Color(0xFFE6F4F3)
val StickerTintMint = Color(0xFFEDF6E9)
val StickerTintPeach = Color(0xFFFDF0E6)
val StickerTintButter = Color(0xFFFFF8DF)

// Signature 5-color MY STELLA header divider stripe
val FiveStripeColors = listOf(
    AquaPrimary,
    TerracottaCoral,
    MarigoldAmber,
    PeriwinkleBlue,
    ChartreuseLime
)

// Semantic state colors (paired with icons + text, never color alone)
val FeedbackCorrectBg = ChartreuseLime
val FeedbackCorrectAccent = InkBlack
val FeedbackRetryBg = BlushPeach
val FeedbackRetryAccent = TerracottaCoral
val DisabledFill = Color(0xFFE9ECF2)
val DisabledInk = Color(0xFF7A8494)

// Backward-compatible aliases (mapped cleanly to the new studio palette)
val InkPurple = InkNavy
val InkPurpleMuted = InkMuted
val InkPurpleSubtle = InkSubtle
val PastelPeach = BlushPeach
val PastelSky = AquaSeafoam
val PastelPink = Color(0xFFF6C2BE)
val PastelMint = SageMint
val PastelLilac = LavenderMist
val PastelButter = SunnyYellow
val SunYellow = MarigoldAmber
val KomoGreen = AquaPrimary
val KomoOrange = BunkyTangerine
