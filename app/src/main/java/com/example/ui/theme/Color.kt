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

// ============================================================================
// Clay + Glass (Sago Mini–inspired) tokens — Tab S2–safe (zero GPU blur)
// Used first on the Home page ("Hari Ini") & navigation chrome.
// ============================================================================
val ClayCreamCanvas = Color(0xFFFFF8F0)
val ClayGlassWhite = Color(0xEBFDFBF7)      // Frosted translucent cream-white
val ClayGlassBar = Color(0xE6FFFBF5)        // Slightly tinted glass rail/bar
val ClaySunnyYellow = Color(0xFFFFD54F)
val ClaySunnyLip = Color(0xFFE0AD24)
val ClayCoralPink = Color(0xFFFF8A80)
val ClayCoralLip = Color(0xFFE0655B)
val ClayCoralTint = Color(0xFFFFECEA)
val ClayCoralTintLip = Color(0xFFF0C9C5)
val ClaySkyBlue = Color(0xFF64B5F6)
val ClaySkyLip = Color(0xFF3E90D6)
val ClaySkyTint = Color(0xFFE6F3FE)
val ClaySkyTintLip = Color(0xFFC2DCF5)
val ClayMintGreen = Color(0xFF69E0AE)
val ClayMintLip = Color(0xFF3FBD88)
val ClayMintTint = Color(0xFFE5FAF0)
val ClayMintTintLip = Color(0xFFBAE8D3)
val ClaySunnyTint = Color(0xFFFFF1BF)
val ClaySunnyTintLip = Color(0xFFEBCE75)
val ClayLavenderTint = Color(0xFFEAE2FC)
val ClayLavenderTintLip = Color(0xFFCEBEF0)
val ClayPeachTint = Color(0xFFFFEADF)
val ClayPeachTintLip = Color(0xFFF0CBBA)
val ClayTealTint = Color(0xFFDFF4F2)
val ClayTealTintLip = Color(0xFFB3DDD9)
val ClayAmberTint = Color(0xFFFFF0D9)
val ClayAmberTintLip = Color(0xFFECD1A7)
val ClaySakuraTint = Color(0xFFFFEBF2)
val ClaySakuraTintLip = Color(0xFFF3C6D6)
val ClaySakuraAccent = Color(0xFFE06D94)
val ClayCocoa = Color(0xFF2D2A4A)           // Deep warm cocoa-navy (~13:1 on cream)
val ClayCocoaLip = Color(0xFF1A1730)
val ClayCardLip = Color(0xFFE8DDD0)
val ClayEmptyStar = Color(0xFF8C8194)       // Crisp muted cocoa-slate (~3.5:1 on pastel cards)
val ClayGlassRim = Color(0xB8FFFFFF)        // Crisp specular top glass highlight
val ClayGlassRimSoft = Color(0x66FFFFFF)
