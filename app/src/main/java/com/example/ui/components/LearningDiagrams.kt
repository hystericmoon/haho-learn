package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.AquaSeafoam
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive Touch-and-Explore wrappers for Clock, Fraction Bar, and Base-Ten Blocks
 * plus 4 new 100%-inanimate diagram families:
 * - Geometry shapes & angles (`geometry_shape`)
 * - Science diagrams (`science_diagram`)
 * - Vocab / language visual cards (`vocab_visual`)
 * - Step-by-step concept flows (`step_flow`)
 *
 * Strictly zero eyes, zero faces, zero living beings with facial features, GPU-friendly Canvas.
 */
@Composable
fun InteractiveClockVisual(
    initialHour: Int,
    initialMinute: Int,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    var totalMinutes by remember(initialHour, initialMinute) {
        mutableIntStateOf(((initialHour % 12) * 60 + initialMinute).coerceAtLeast(0))
    }
    val curHour = ((totalMinutes / 60) % 12).let { if (it == 0) 12 else it }
    val curMinute = totalMinutes % 60
    val formatted = "%02d.%02d".format(curHour, curMinute)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnalogClockVisual(hour = curHour, minute = curMinute, scale = scale.coerceAtMost(1.35f))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HahoButton(
                text = "-30 mnt",
                onClick = { totalMinutes = (totalMinutes + 720 - 30) % 720 },
                fillColor = PastelPeach,
                textColor = InkNavy,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            )
            HahoStickerBadge(text = "Pukul $formatted", fillColor = PastelButter)
            HahoButton(
                text = "+30 mnt",
                onClick = { totalMinutes = (totalMinutes + 30) % 720 },
                fillColor = PastelMint,
                textColor = InkNavy,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun InteractiveFractionBarVisual(
    initialNumerator: Int,
    denominator: Int,
    secondNumerator: Int? = null,
    secondDenominator: Int? = null,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val safeDen = denominator.coerceIn(2, 8)
    var shaded by remember(initialNumerator, safeDen) {
        mutableIntStateOf(initialNumerator.coerceIn(0, safeDen))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height((42 * scale.coerceAtMost(1.3f)).dp)
                .border(2.5.dp, InkPurple, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
        ) {
            for (i in 0 until safeDen) {
                val isFilled = i < shaded
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((42 * scale.coerceAtMost(1.3f)).dp)
                        .background(if (isFilled) KomoGreen else SurfaceWhite)
                        .border(1.dp, InkPurple)
                        .clickable(role = Role.Button) {
                            shaded = if (i + 1 == shaded) i else i + 1
                        }
                        .semantics { contentDescription = "Bagian pecahan ke-${i + 1} dari $safeDen" }
                )
            }
        }
        Text(
            text = "Ketuk kotak untuk mewarnai: $shaded/$safeDen",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = InkNavy
        )
        if (secondNumerator != null && secondDenominator != null) {
            FractionBarVisual(
                numerator = secondNumerator,
                denominator = secondDenominator.coerceAtLeast(1),
                scale = 1f
            )
        }
    }
}

@Composable
fun InteractiveBaseTenVisual(
    initialValue: Int,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    var value by remember(initialValue) { mutableIntStateOf(initialValue.coerceIn(0, 299)) }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BaseTenBlocksVisual(value = value, revealCounts = true, scale = scale.coerceAtMost(1.25f))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HahoButton(
                text = "+10",
                onClick = { value = (value + 10).coerceAtMost(299) },
                fillColor = PastelSky,
                textColor = InkNavy,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            )
            HahoButton(
                text = "+1",
                onClick = { value = (value + 1).coerceAtMost(299) },
                fillColor = PastelMint,
                textColor = InkNavy,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            )
            HahoButton(
                text = "-1",
                onClick = { value = (value - 1).coerceAtLeast(0) },
                fillColor = PastelPeach,
                textColor = InkNavy,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun GeometryShapeVisual(
    shape: String,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val norm = shape.lowercase().trim()
    val caption = when (norm) {
        "segitiga" -> "Segitiga • 3 sisi & 3 sudut"
        "persegi" -> "Persegi • 4 sisi sama panjang"
        "persegi_panjang" -> "Persegi Panjang • 2 pasang sisi sejajar"
        "lingkaran" -> "Lingkaran • 1 sisi lengkung tanpa sudut"
        "kubus" -> "Kubus • 6 sisi persegi, 12 rusuk, 8 titik sudut"
        "balok" -> "Balok • 6 sisi, 12 rusuk, 8 titik sudut"
        "tabung" -> "Tabung • alas dan tutup berbentuk lingkaran"
        "kerucut" -> "Kerucut • alas lingkaran dengan 1 titik puncak"
        "sudut_lancip" -> "Sudut Lancip (< 90°)"
        "sudut_siku" -> "Sudut Siku-Siku (tepat 90°)"
        "sudut_tumpul" -> "Sudut Tumpul (> 90°)"
        else -> shape.replace("_", " ").replaceFirstChar { it.uppercase() }
    }
    val canvasSize = (96 * scale.coerceAtMost(1.4f)).dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Diagram bangun $caption" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Canvas(modifier = Modifier.size(canvasSize)) {
            val w = size.width
            val h = size.height
            val pad = w * 0.14f
            val stroke = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (norm) {
                "segitiga" -> {
                    val p = Path().apply {
                        moveTo(w * 0.5f, pad)
                        lineTo(w - pad, h - pad)
                        lineTo(pad, h - pad)
                        close()
                    }
                    drawPath(p, color = PastelMint)
                    drawPath(p, color = InkNavy, style = stroke)
                }
                "persegi" -> {
                    val side = w - pad * 2
                    drawRect(PastelSky, Offset(pad, pad), Size(side, side))
                    drawRect(InkNavy, Offset(pad, pad), Size(side, side), style = stroke)
                }
                "persegi_panjang" -> {
                    drawRect(PastelPeach, Offset(pad * 0.6f, pad * 1.4f), Size(w - pad * 1.2f, h - pad * 2.8f))
                    drawRect(InkNavy, Offset(pad * 0.6f, pad * 1.4f), Size(w - pad * 1.2f, h - pad * 2.8f), style = stroke)
                }
                "lingkaran" -> {
                    drawCircle(PastelButter, radius = (w - pad * 2) / 2f)
                    drawCircle(InkNavy, radius = (w - pad * 2) / 2f, style = stroke)
                }
                "kubus", "balok" -> {
                    val dx = w * 0.20f
                    val dy = h * 0.18f
                    val frontW = if (norm == "balok") w * 0.56f else w * 0.48f
                    val frontH = if (norm == "balok") h * 0.42f else h * 0.48f
                    val fx = pad
                    val fy = h - pad - frontH
                    drawRect(PastelSky, Offset(fx + dx, fy - dy), Size(frontW, frontH))
                    drawRect(InkNavy, Offset(fx + dx, fy - dy), Size(frontW, frontH), style = stroke)
                    drawRect(PastelMint, Offset(fx, fy), Size(frontW, frontH))
                    drawRect(InkNavy, Offset(fx, fy), Size(frontW, frontH), style = stroke)
                    drawLine(InkNavy, Offset(fx, fy), Offset(fx + dx, fy - dy), 4f)
                    drawLine(InkNavy, Offset(fx + frontW, fy), Offset(fx + frontW + dx, fy - dy), 4f)
                    drawLine(InkNavy, Offset(fx + frontW, fy + frontH), Offset(fx + frontW + dx, fy + frontH - dy), 4f)
                }
                "tabung" -> {
                    drawRect(PastelLilac, Offset(w * 0.22f, h * 0.24f), Size(w * 0.56f, h * 0.52f))
                    drawOval(PastelSky, Offset(w * 0.22f, h * 0.16f), Size(w * 0.56f, h * 0.18f))
                    drawOval(InkNavy, Offset(w * 0.22f, h * 0.16f), Size(w * 0.56f, h * 0.18f), style = stroke)
                    drawOval(PastelLilac, Offset(w * 0.22f, h * 0.66f), Size(w * 0.56f, h * 0.18f))
                    drawOval(InkNavy, Offset(w * 0.22f, h * 0.66f), Size(w * 0.56f, h * 0.18f), style = stroke)
                    drawLine(InkNavy, Offset(w * 0.22f, h * 0.25f), Offset(w * 0.22f, h * 0.75f), 4.5f)
                    drawLine(InkNavy, Offset(w * 0.78f, h * 0.25f), Offset(w * 0.78f, h * 0.75f), 4.5f)
                }
                "kerucut" -> {
                    val p = Path().apply {
                        moveTo(w * 0.5f, pad)
                        lineTo(w * 0.80f, h * 0.76f)
                        lineTo(w * 0.20f, h * 0.76f)
                        close()
                    }
                    drawPath(p, PastelPeach)
                    drawPath(p, InkNavy, style = stroke)
                    drawOval(PastelButter, Offset(w * 0.20f, h * 0.68f), Size(w * 0.60f, h * 0.16f))
                    drawOval(InkNavy, Offset(w * 0.20f, h * 0.68f), Size(w * 0.60f, h * 0.16f), style = stroke)
                }
                "sudut_lancip", "sudut_siku", "sudut_tumpul" -> {
                    val origin = Offset(if (norm == "sudut_tumpul") w * 0.50f else w * 0.22f, h * 0.78f)
                    val armLen = w * 0.56f
                    val endBase = Offset(origin.x + armLen * 0.85f, origin.y)
                    val angleDeg = when (norm) {
                        "sudut_lancip" -> -45.0
                        "sudut_siku" -> -90.0
                        else -> -130.0
                    }
                    val rad = angleDeg * PI / 180.0
                    val endTop = Offset(
                        origin.x + (cos(rad) * armLen * 0.85f).toFloat(),
                        origin.y + (sin(rad) * armLen * 0.85f).toFloat()
                    )
                    drawLine(InkNavy, origin, endBase, strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(KomoOrange, origin, endTop, strokeWidth = 5f, cap = StrokeCap.Round)
                    if (norm == "sudut_siku") {
                        val sq = w * 0.16f
                        drawRect(PastelButter, Offset(origin.x, origin.y - sq), Size(sq, sq))
                        drawRect(InkNavy, Offset(origin.x, origin.y - sq), Size(sq, sq), style = Stroke(3f))
                    } else {
                        drawArc(
                            color = PeriwinkleBlue,
                            startAngle = angleDeg.toFloat(),
                            sweepAngle = (-angleDeg).toFloat(),
                            useCenter = false,
                            topLeft = Offset(origin.x - w * 0.18f, origin.y - w * 0.18f),
                            size = Size(w * 0.36f, w * 0.36f),
                            style = Stroke(4f, cap = StrokeCap.Round)
                        )
                    }
                }
                else -> {
                    drawRoundRect(PastelMint, Offset(pad, pad), Size(w - pad * 2, h - pad * 2), CornerRadius(14f, 14f))
                    drawRoundRect(InkNavy, Offset(pad, pad), Size(w - pad * 2, h - pad * 2), CornerRadius(14f, 14f), style = stroke)
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = caption,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = InkNavy
            )
            Text(
                text = "Amati sisi dan sudutnya dengan teliti.",
                style = MaterialTheme.typography.bodySmall,
                color = InkPurpleMuted
            )
        }
    }
}

@Composable
fun ScienceDiagramVisual(
    diagram: String,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val norm = diagram.lowercase().trim()
    val (title, tags) = when (norm) {
        "bagian_tumbuhan" -> "Bagian Utama Tumbuhan" to listOf("Akar (serap air)", "Batang (penopang)", "Daun (fotosintesis)", "Bunga & Buah")
        "siklus_air" -> "Siklus Air di Alam" to listOf("1. Penguapan", "2. Pengembunan (Awan)", "3. Hujan Turun", "4. Mengalir ke Laut")
        "wujud_zat" -> "3 Wujud Benda" to listOf("Padat (bentuk tetap)", "Cair (ikuti wadah)", "Gas (mengisi ruang)")
        "tata_surya" -> "Susunan Tata Surya" to listOf("Matahari (pusat)", "Planet Dalam (4)", "Planet Luar (4)")
        "rangkaian_listrik" -> "Rangkaian Listrik" to listOf("Baterai (sumber)", "Kabel (penghantar)", "Sakelar & Lampu")
        "sifat_cahaya" -> "Sifat Cahaya" to listOf("Merambat lurus", "Menembus bening", "Dapat dipantulkan")
        else -> "Alam & Cuaca Sekitar" to listOf("Matahari (siang)", "Awan & Hujan", "Bulan & Bintang (malam)")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Diagram sains $title" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 100% inanimate crisp science sketch
        Canvas(modifier = Modifier.size((92 * scale.coerceAtMost(1.35f)).dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (norm) {
                "bagian_tumbuhan" -> {
                    // Soil band
                    drawRoundRect(PastelPeach, Offset(w * 0.08f, h * 0.68f), Size(w * 0.84f, h * 0.24f), CornerRadius(10f, 10f))
                    // Roots
                    drawLine(InkNavy, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.34f, h * 0.86f), 4f)
                    drawLine(InkNavy, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.66f, h * 0.86f), 4f)
                    drawLine(InkNavy, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.5f, h * 0.88f), 4f)
                    // Stem
                    drawLine(ForestTeal, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.5f, h * 0.22f), 7f, cap = StrokeCap.Round)
                    // Leaves (pure botanical shapes, zero faces)
                    drawOval(KomoGreen, Offset(w * 0.20f, h * 0.34f), Size(w * 0.28f, h * 0.16f))
                    drawOval(InkNavy, Offset(w * 0.20f, h * 0.34f), Size(w * 0.28f, h * 0.16f), style = stroke)
                    drawOval(ChartreuseLime, Offset(w * 0.52f, h * 0.28f), Size(w * 0.28f, h * 0.16f))
                    drawOval(InkNavy, Offset(w * 0.52f, h * 0.28f), Size(w * 0.28f, h * 0.16f), style = stroke)
                    // Sun rays
                    drawCircle(SunnyYellow, radius = w * 0.11f, center = Offset(w * 0.82f, h * 0.18f))
                }
                "siklus_air" -> {
                    drawRoundRect(AquaPrimary, Offset(w * 0.06f, h * 0.72f), Size(w * 0.88f, h * 0.20f), CornerRadius(10f, 10f))
                    // Cloud (pure cloud puffs)
                    drawCircle(PastelSky, w * 0.15f, Offset(w * 0.38f, h * 0.28f))
                    drawCircle(PastelSky, w * 0.18f, Offset(w * 0.54f, h * 0.24f))
                    drawCircle(PastelSky, w * 0.14f, Offset(w * 0.68f, h * 0.29f))
                    // Raindrops
                    listOf(0.40f, 0.54f, 0.66f).forEach { rx ->
                        drawLine(PeriwinkleBlue, Offset(w * rx, h * 0.44f), Offset(w * rx, h * 0.62f), 4f, cap = StrokeCap.Round)
                    }
                    // Sun
                    drawCircle(SunnyYellow, w * 0.11f, Offset(w * 0.18f, h * 0.20f))
                }
                "tata_surya" -> {
                    drawCircle(SunnyYellow, w * 0.18f, Offset(w * 0.20f, h * 0.50f))
                    drawCircle(InkNavy, w * 0.18f, Offset(w * 0.20f, h * 0.50f), style = stroke)
                    // Orbit arcs + planets
                    val planets = listOf(0.44f to TerracottaCoral, 0.62f to AquaPrimary, 0.82f to MarigoldAmber)
                    planets.forEachIndexed { i, (px, col) ->
                        drawCircle(col, radius = w * (0.06f + i * 0.015f), center = Offset(w * px, h * (0.34f + i * 0.15f)))
                        drawCircle(InkNavy, radius = w * (0.06f + i * 0.015f), center = Offset(w * px, h * (0.34f + i * 0.15f)), style = Stroke(2.5f))
                    }
                }
                "wujud_zat" -> {
                    // Solid cube, liquid beaker, gas puffs
                    drawRect(PastelPeach, Offset(w * 0.08f, h * 0.48f), Size(w * 0.24f, h * 0.30f))
                    drawRect(InkNavy, Offset(w * 0.08f, h * 0.48f), Size(w * 0.24f, h * 0.30f), style = stroke)
                    drawRoundRect(AquaSeafoam, Offset(w * 0.38f, h * 0.42f), Size(w * 0.24f, h * 0.36f), CornerRadius(8f, 8f))
                    drawRoundRect(InkNavy, Offset(w * 0.38f, h * 0.42f), Size(w * 0.24f, h * 0.36f), CornerRadius(8f, 8f), style = stroke)
                    drawCircle(PastelLilac, w * 0.10f, Offset(w * 0.78f, h * 0.36f))
                    drawCircle(PastelSky, w * 0.08f, Offset(w * 0.84f, h * 0.54f))
                }
                else -> {
                    // Sun & Moon split (100% inanimate)
                    drawCircle(SunnyYellow, w * 0.20f, Offset(w * 0.30f, h * 0.38f))
                    drawCircle(InkNavy, w * 0.20f, Offset(w * 0.30f, h * 0.38f), style = stroke)
                    drawCircle(PastelSky, w * 0.16f, Offset(w * 0.70f, h * 0.62f))
                    drawCircle(InkNavy, w * 0.16f, Offset(w * 0.70f, h * 0.62f), style = stroke)
                }
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = InkNavy
            )
            tags.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurple
                )
            }
        }
    }
}

@Composable
fun VocabVisualCard(
    swatchColor: String?,
    badgeText: String?,
    subtitle: String?,
    modifier: Modifier = Modifier
) {
    val bg = when (swatchColor?.lowercase()) {
        "red", "merah" -> TerracottaCoral
        "blue", "biru", "sky" -> PastelSky
        "yellow", "kuning", "butter" -> SunnyYellow
        "green", "hijau", "mint" -> PastelMint
        "peach", "orange" -> PastelPeach
        "lilac", "purple" -> PastelLilac
        else -> PastelButter
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Kartu visual ${badgeText.orEmpty()}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(bg, RoundedCornerShape(14.dp))
                .border(2.5.dp, InkNavy, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = (badgeText ?: "A").take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = InkNavy
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (!badgeText.isNullOrBlank()) {
                ScriptText(
                    text = badgeText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkNavy
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted
                )
            }
        }
    }
}

@Composable
fun StepFlowVisual(
    steps: List<String>,
    modifier: Modifier = Modifier
) {
    val pillColors = listOf(PastelMint, PastelSky, PastelButter, PastelPeach, PastelLilac)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Urutan langkah belajar" },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        steps.forEachIndexed { idx, step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pillColors[idx % pillColors.size], RoundedCornerShape(10.dp))
                    .border(2.dp, InkPurple, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(SurfaceWhite, CircleShape)
                        .border(1.5.dp, InkNavy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkNavy
                    )
                }
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = InkNavy,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
