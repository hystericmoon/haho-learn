package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MathVisual
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Code-drawn crisp math manipulatives (per assets.md):
 * base-ten blocks, fraction bars, number line, analog clock, Indonesian coins, and bar charts.
 */
@Composable
fun MathVisualCard(
    visual: MathVisual,
    modifier: Modifier = Modifier,
    revealAnswer: Boolean = false,
    /** 1f = phone size. Tablet layouts pass ~2f so the visual fills the card. */
    scale: Float = 1f
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(PaperWarm, RoundedCornerShape(HahoTokens.RadiusMedium))
            .border(2.5.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusMedium))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        when (visual.kind) {
            "base_ten" -> if (visual.interactive) {
                InteractiveBaseTenVisual(initialValue = visual.value ?: 0, scale = scale)
            } else {
                BaseTenBlocksVisual(value = visual.value ?: 0, revealCounts = revealAnswer, scale = scale)
            }
            "fraction_bar" -> if (visual.interactive) {
                InteractiveFractionBarVisual(
                    initialNumerator = visual.numerator ?: 1,
                    denominator = (visual.denominator ?: 2).coerceAtLeast(1),
                    secondNumerator = visual.secondNumerator,
                    secondDenominator = visual.secondDenominator,
                    scale = scale
                )
            } else {
                FractionBarVisual(
                    numerator = visual.numerator ?: 1,
                    denominator = (visual.denominator ?: 2).coerceAtLeast(1),
                    secondNumerator = visual.secondNumerator,
                    secondDenominator = visual.secondDenominator,
                    scale = scale
                )
            }
            // Tick labels share one fixed line, so they stop growing before they run together.
            "number_line" -> CappedFontScale {
                NumberLineVisual(
                    start = visual.start ?: 0,
                    end = visual.end ?: 10,
                    mark = visual.mark ?: 0,
                    jump = visual.jump,
                    revealJump = revealAnswer,
                    scale = scale
                )
            }
            "clock" -> if (visual.interactive) {
                InteractiveClockVisual(
                    initialHour = visual.hour ?: 12,
                    initialMinute = visual.minute ?: 0,
                    scale = scale
                )
            } else {
                AnalogClockVisual(
                    hour = visual.hour ?: 12,
                    minute = visual.minute ?: 0,
                    scale = scale
                )
            }
            "coins" -> IndonesianCoinsVisual(values = visual.values.orEmpty(), scale = scale)
            "bar_chart" -> SimpleBarChartVisual(
                labels = visual.labels.orEmpty(),
                counts = visual.counts.orEmpty(),
                scale = scale
            )
            "geometry_shape" -> GeometryShapeVisual(
                shape = visual.shape ?: "segitiga",
                scale = scale
            )
            "science_diagram" -> ScienceDiagramVisual(
                diagram = visual.diagram ?: "bagian_tumbuhan",
                scale = scale
            )
            "vocab_visual" -> VocabVisualCard(
                swatchColor = visual.swatchColor,
                badgeText = visual.badgeText,
                subtitle = visual.subtitle
            )
            "step_flow" -> StepFlowVisual(
                steps = visual.steps.orEmpty()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BaseTenBlocksVisual(
    value: Int,
    modifier: Modifier = Modifier,
    revealCounts: Boolean = false,
    scale: Float = 1f
) {
    val safeVal = value.coerceIn(0, 599)
    val hundreds = safeVal / 100
    val tens = (safeVal % 100) / 10
    val ones = safeVal % 10

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = if (revealCounts) {
                    "Balok nilai tempat: $hundreds ratusan, $tens puluhan, $ones satuan"
                } else {
                    "Balok nilai tempat: ratusan, puluhan, dan satuan"
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy((12 * scale).dp),
            verticalArrangement = Arrangement.spacedBy((8 * scale).dp)
        ) {
            // Hundreds flats (Lilac)
            repeat(hundreds) {
                Canvas(modifier = Modifier.size((54 * scale).dp)) {
                    drawRoundRect(PastelLilac, cornerRadius = CornerRadius(6f, 6f))
                    val step = size.width / 5f
                    for (i in 1..4) {
                        drawLine(InkPurple.copy(alpha = 0.35f), Offset(i * step, 0f), Offset(i * step, size.height), 1.5f)
                        drawLine(InkPurple.copy(alpha = 0.35f), Offset(0f, i * step), Offset(size.width, i * step), 1.5f)
                    }
                    drawRoundRect(InkPurple, cornerRadius = CornerRadius(6f, 6f), style = Stroke(3f))
                }
            }

            // Tens rods (Sky)
            if (tens > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(tens) {
                        Canvas(modifier = Modifier.width((13 * scale).dp).height((54 * scale).dp)) {
                            drawRoundRect(PastelSky, cornerRadius = CornerRadius(4f, 4f))
                            val step = size.height / 5f
                            for (i in 1..4) {
                                drawLine(InkPurple.copy(alpha = 0.45f), Offset(0f, i * step), Offset(size.width, i * step), 1.4f)
                            }
                            drawRoundRect(InkPurple, cornerRadius = CornerRadius(4f, 4f), style = Stroke(2.6f))
                        }
                    }
                }
            }

            // Ones cubes (Peach)
            if (ones > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val topRow = ones.coerceAtMost(5)
                    val bottomRow = (ones - 5).coerceAtLeast(0)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(topRow) { UnitCube(scale) }
                    }
                    if (bottomRow > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(bottomRow) { UnitCube(scale) }
                        }
                    }
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hundreds > 0) LegendChip(color = PastelLilac, label = if (revealCounts) "$hundreds ratusan" else "ratusan", scale = scale)
            if (tens > 0) LegendChip(color = PastelSky, label = if (revealCounts) "$tens puluhan" else "puluhan", scale = scale)
            if (ones > 0) LegendChip(color = PastelPeach, label = if (revealCounts) "$ones satuan" else "satuan", scale = scale)
        }
    }
}

@Composable
private fun UnitCube(scale: Float) {
    Box(
        modifier = Modifier
            .size((16 * scale).dp)
            .background(PastelPeach, RoundedCornerShape(4.dp))
            .border(2.dp, InkPurple, RoundedCornerShape(4.dp))
    )
}

@Composable
private fun LegendChip(color: Color, label: String, scale: Float = 1f) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size((10 * scale).dp)
                .background(color, CircleShape)
                .border(1.5.dp, InkPurple, CircleShape)
        )
        Text(
            text = label,
            style = if (scale > 1f) MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, lineHeight = 22.sp)
            else MaterialTheme.typography.labelSmall,
            color = InkPurple
        )
    }
}

@Composable
fun FractionBarVisual(
    numerator: Int,
    denominator: Int,
    secondNumerator: Int? = null,
    secondDenominator: Int? = null,
    modifier: Modifier = Modifier,
    scale: Float = 1f
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Pita pecahan $numerator per $denominator" },
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SingleFractionBar(numerator = numerator, denominator = denominator, fillColor = PastelMint, scale = scale)
        if (secondNumerator != null && secondDenominator != null && secondDenominator > 0) {
            SingleFractionBar(numerator = secondNumerator, denominator = secondDenominator, fillColor = PastelPeach, scale = scale)
        }
    }
}

@Composable
private fun SingleFractionBar(numerator: Int, denominator: Int, fillColor: Color, scale: Float = 1f) {
    val safeDen = denominator.coerceIn(1, 12)
    val safeNum = numerator.coerceIn(0, safeDen)
    Canvas(
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .height((34 * scale).dp)
    ) {
        val segWidth = size.width / safeDen
        drawRoundRect(SurfaceWhite, cornerRadius = CornerRadius(12f, 12f))
        for (i in 0 until safeNum) {
            drawRect(
                color = fillColor,
                topLeft = Offset(i * segWidth + 2f, 2f),
                size = Size(segWidth - 2f, size.height - 4f)
            )
        }
        for (i in 1 until safeDen) {
            drawLine(
                color = InkPurple,
                start = Offset(i * segWidth, 0f),
                end = Offset(i * segWidth, size.height),
                strokeWidth = 3f
            )
        }
        drawRoundRect(
            color = InkPurple,
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = 4f)
        )
    }
}

@Composable
fun NumberLineVisual(
    start: Int,
    end: Int,
    mark: Int,
    jump: Int? = null,
    modifier: Modifier = Modifier,
    revealJump: Boolean = false,
    scale: Float = 1f
) {
    val safeEnd = if (end > start) end else start + 10
    val totalSteps = (safeEnd - start).coerceAtLeast(1)
    val labelStyle = if (scale > 1f) MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, lineHeight = 22.sp)
    else MaterialTheme.typography.labelMedium
    val tickLabelStyle = labelStyle.copy(
        fontSize = if (scale > 1f) 13.sp else 11.sp,
        fontWeight = FontWeight.Bold,
        color = InkPurpleMuted
    )
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Garis bilangan dari $start sampai $safeEnd" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height((76 * scale).dp)
                .padding(horizontal = 12.dp)
        ) {
            val yLine = size.height * 0.56f
            val padX = 20f
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val stepPx = usableW / totalSteps

            // Main horizontal line
            drawLine(
                color = InkPurple,
                start = Offset(padX, yLine),
                end = Offset(size.width - padX, yLine),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )

            // Ticks + clear numeric labels under major ticks
            val tickStep = if (totalSteps > 12) 2 else 1
            for (i in 0..totalSteps) {
                val x = padX + i * stepPx
                val isMajor = i % tickStep == 0 || i == totalSteps
                val halfTick = if (isMajor) 8f else 4.5f
                drawLine(
                    color = if (isMajor) InkPurple else InkPurpleMuted,
                    start = Offset(x, yLine - halfTick),
                    end = Offset(x, yLine + halfTick),
                    strokeWidth = if (isMajor) 3f else 2f,
                    cap = StrokeCap.Round
                )
                if (isMajor) {
                    val value = start + i
                    val measured = textMeasurer.measure(
                        text = "$value",
                        style = if (value == mark) {
                            tickLabelStyle.copy(color = InkPurple, fontWeight = FontWeight.ExtraBold)
                        } else {
                            tickLabelStyle
                        }
                    )
                    val labelX = (x - measured.size.width / 2f)
                        .coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f))
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(labelX, yLine + 12f)
                    )
                }
            }

            // Starting marker
            val markIdx = (mark - start).coerceIn(0, totalSteps)
            val markX = padX + markIdx * stepPx
            drawCircle(color = SunYellow, radius = 9f, center = Offset(markX, yLine))
            drawCircle(color = InkPurple, radius = 9f, center = Offset(markX, yLine), style = Stroke(3f))

            // Jump arc if provided
            if (revealJump && jump != null && jump != 0) {
                val targetIdx = (mark + jump - start).coerceIn(0, totalSteps)
                val targetX = padX + targetIdx * stepPx
                val midX = (markX + targetX) / 2f
                val arcPath = Path().apply {
                    moveTo(markX, yLine - 10f)
                    quadraticTo(midX, 4f, targetX, yLine - 10f)
                }
                val arcColor = if (jump > 0) KomoGreen else KomoOrange
                drawPath(arcPath, color = arcColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                drawCircle(color = arcColor, radius = 7f, center = Offset(targetX, yLine))
                drawCircle(color = InkPurple, radius = 7f, center = Offset(targetX, yLine), style = Stroke(2.5f))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "$start", style = labelStyle, color = InkPurple)
            if (jump != null) {
                val sign = if (jump > 0) "+$jump" else "$jump"
                Text(
                    text = if (revealJump) "Mulai $mark ($sign)" else "Mulai $mark",
                    style = labelStyle,
                    color = InkPurple
                )
            } else {
                Text(text = "Titik: $mark", style = labelStyle, color = InkPurple)
            }
            Text(text = "$safeEnd", style = labelStyle, color = InkPurple)
        }
    }
}

@Composable
fun AnalogClockVisual(
    hour: Int,
    minute: Int,
    modifier: Modifier = Modifier,
    scale: Float = 1f
) {
    val clockLabel = if (scale > 1f) MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, lineHeight = 22.sp)
    else MaterialTheme.typography.labelMedium
    Row(
        modifier = modifier.semantics { contentDescription = "Jam analog pukul $hour lewat $minute menit" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Canvas(modifier = Modifier.size((92 * scale).dp)) {
            val radius = size.minDimension / 2f - 4f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Hard shadow
            drawCircle(color = InkPurple, radius = radius, center = Offset(center.x + 4f, center.y + 4f))
            // Face
            drawCircle(color = SurfaceWhite, radius = radius, center = center)
            drawCircle(color = PastelButter, radius = radius * 0.88f, center = center)
            drawCircle(color = SurfaceWhite, radius = radius * 0.78f, center = center)
            drawCircle(color = InkPurple, radius = radius, center = center, style = Stroke(4f))

            // 12 hour markers
            for (h in 0 until 12) {
                val angle = (h * 30.0 - 90.0) * PI / 180.0
                val isCardinal = h % 3 == 0
                val inner = if (isCardinal) radius * 0.68f else radius * 0.76f
                val outer = radius * 0.88f
                drawLine(
                    color = InkPurple,
                    start = Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat()),
                    end = Offset(center.x + (cos(angle) * outer).toFloat(), center.y + (sin(angle) * outer).toFloat()),
                    strokeWidth = if (isCardinal) 4f else 2.2f,
                    cap = StrokeCap.Round
                )
            }

            // Hour hand (short, KomoOrange)
            val hourAngle = (((hour % 12) + minute / 60.0) * 30.0 - 90.0) * PI / 180.0
            drawLine(
                color = KomoOrange,
                start = center,
                end = Offset(
                    center.x + (cos(hourAngle) * radius * 0.48f).toFloat(),
                    center.y + (sin(hourAngle) * radius * 0.48f).toFloat()
                ),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )

            // Minute hand (long, InkPurple)
            val minAngle = (minute * 6.0 - 90.0) * PI / 180.0
            drawLine(
                color = InkPurple,
                start = center,
                end = Offset(
                    center.x + (cos(minAngle) * radius * 0.72f).toFloat(),
                    center.y + (sin(minAngle) * radius * 0.72f).toFloat()
                ),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )

            // Center pin
            drawCircle(color = SunYellow, radius = 5f, center = center)
            drawCircle(color = InkPurple, radius = 5f, center = center, style = Stroke(2.5f))
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Jarum pendek (oranye): jam",
                style = clockLabel,
                color = InkPurple
            )
            Text(
                text = "Jarum panjang (ungu): menit",
                style = clockLabel,
                color = InkPurple
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IndonesianCoinsVisual(
    values: List<Int>,
    modifier: Modifier = Modifier,
    scale: Float = 1f
) {
    FlowRow(
        modifier = modifier.semantics { contentDescription = "Koin uang Rupiah" },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        values.forEach { nominal ->
            val bg = when {
                nominal >= 5000 -> PastelPeach
                nominal >= 2000 -> PastelLilac
                nominal >= 1000 -> SunYellow
                nominal >= 500 -> PastelButter
                else -> PastelSky
            }
            val isNote = nominal >= 2000
            if (isNote) {
                Box(
                    modifier = Modifier
                        .background(bg, RoundedCornerShape(10.dp))
                        .border(2.5.dp, InkPurple, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Rp$nominal",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPurple
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size((56 * scale).dp)
                        .background(bg, CircleShape)
                        .border(2.5.dp, InkPurple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$nominal",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPurple
                    )
                }
            }
        }
    }
}

@Composable
fun SimpleBarChartVisual(
    labels: List<String>,
    counts: List<Int>,
    modifier: Modifier = Modifier,
    scale: Float = 1f
) {
    val maxVal = (counts.maxOrNull() ?: 1).coerceAtLeast(1)
    val palette = listOf(PastelSky, PastelMint, PastelPeach, PastelPink, PastelLilac)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height((92 * scale).dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        labels.zip(counts).forEachIndexed { idx, (label, count) ->
            val ratio = (count.toFloat() / maxVal).coerceIn(0.18f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPurple
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .width((34 * scale).dp)
                        .height((48 * scale * ratio).dp)
                        .background(palette[idx % palette.size], RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .border(2.dp, InkPurple, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    style = if (scale > 1f) MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, lineHeight = 22.sp)
                    else MaterialTheme.typography.labelSmall,
                    color = InkPurpleMuted
                )
            }
        }
    }
}
