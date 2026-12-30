package com.example.ui.components

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

/*
 * The boy's shapes, in the same order and with the same numbers as the approved flat drawing.
 * No eyes, nose, mouth, glasses or fingers, ever.
 */

internal sealed class KidOp {
    class Fill(val path: Path, val color: Color) : KidOp()
    class Line(val path: Path, val color: Color, val stroke: Stroke) : KidOp()
    /** Filled, or stroked when [stroke] is set, with the batik tile. */
    class Batik(val path: Path, val stroke: Stroke?) : KidOp()
    /** Moved by [dx], [dy], then turned around [pivot]. */
    class Group(val dx: Float, val dy: Float, val degrees: Float, val pivot: Offset, val ops: List<KidOp>) : KidOp()
}

private val Skin = Color(0xFFF2B88A)
private val Hair = Color(0xFF2B2433)
private val PeciWhite = Color(0xFFFFFDF6)
private val PeciShade = Color(0xFFDFD3BD)
private val Sole = Color(0xFFF0AE4A)
private val Wood = Color(0xFFF3CE97)
private val SignBlue = Color(0xFF2070DC)
private val SignCream = Color(0xFFFFF6E8)

private const val BATIK_TILE = 26f
private const val BATIK_SHARP = 4
private val BatikBase = Color(0xFFF6E1B9)
private val BatikPetal = Color(0xFFA9602F)
private val BatikDot = Color(0xFF3B86D6)

/** The kawung tile, drawn once at four times its size and repeated. */
internal val KidBatikBrush: ShaderBrush by lazy {
    val px = (BATIK_TILE * BATIK_SHARP).toInt()
    val tile = ImageBitmap(px, px)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(tile), Size(px.toFloat(), px.toFloat())) {
        scale(BATIK_SHARP.toFloat(), Offset.Zero) {
            drawRect(BatikBase, size = Size(BATIK_TILE, BATIK_TILE))
            fun petal(x: Float, y: Float, rx: Float, ry: Float) =
                drawOval(BatikPetal, Offset(x - rx, y - ry), Size(rx * 2, ry * 2))
            petal(13f, 6f, 3.4f, 5.4f)
            petal(13f, 20f, 3.4f, 5.4f)
            petal(6f, 13f, 5.4f, 3.4f)
            petal(20f, 13f, 5.4f, 3.4f)
            for (x in listOf(0f, BATIK_TILE)) for (y in listOf(0f, BATIK_TILE)) drawCircle(BatikDot, 2.6f, Offset(x, y))
        }
    }
    val shader = ImageShader(tile, TileMode.Repeated, TileMode.Repeated)
    shader.setLocalMatrix(android.graphics.Matrix().apply { setScale(1f / BATIK_SHARP, 1f / BATIK_SHARP) })
    ShaderBrush(shader)
}

private class Cloth(
    val scarf: Color, val scarf2: Color, val koko: Color, val trim: Color, val placket: Color,
    val button: Color, val trousers: Color, val strap: Color, val bag: Color, val shoe: Color,
    val batik: Boolean = false
)

private fun rgb(value: Long) = Color(0xFF000000 or value)

private fun cloth(
    sc: Long, sc2: Long, ko: Long, trm: Long, pl: Long, btn: Long, tr: Long, strap: Long, bag: Long, sh: Long,
    batik: Boolean = false
) = Cloth(rgb(sc), rgb(sc2), rgb(ko), rgb(trm), rgb(pl), rgb(btn), rgb(tr), rgb(strap), rgb(bag), rgb(sh), batik)

private fun clothFor(look: HahoKidLook): Cloth {
    val c = when (look.outfit) {
        KidOutfit.SCHOOL -> cloth(0xEF5A48, 0xFFF1DC, 0xFBF6EA, 0xD8433A, 0xFBE0CF, 0xFF6B5A, 0xB63A38, 0x3F86D2, 0x2F6BB0, 0x8A5230)
        KidOutfit.SKY -> cloth(0x3F8AD6, 0xD9EEFB, 0xA9D8F5, 0x2F74B5, 0xE3F3FC, 0x4FA9F0, 0x2E5B8E, 0xFFC83D, 0xE3A51F, 0x8E4632)
        KidOutfit.GARDEN -> cloth(0x469C69, 0xDDF2D8, 0xA9D9A6, 0x33795A, 0xE1F3DB, 0x49B98A, 0x8A5F48, 0xFFC83D, 0xE3A51F, 0x33473F)
        KidOutfit.EID -> cloth(0xEBDDBF, 0x9C7BF2, 0xFBF4E6, 0x7A5CD0, 0xEBE1FB, 0x9C7BF2, 0x4C4088, 0x3DB8A8, 0x2A958A, 0x2D2A4A)
        KidOutfit.BATIK -> cloth(0xFFFDF6, 0xE6D6B6, 0xF6E1B9, 0x9A5A30, 0xFBEBCB, 0xC9793A, 0x4A4658, 0xD67D45, 0xB5622F, 0x5E3A26, batik = true)
        KidOutfit.REEF -> cloth(0xD4533B, 0xFFE3D6, 0xFF9F86, 0xC24E3E, 0xFFE0D4, 0x2FBFAE, 0x2F5288, 0x8F73E6, 0x7155C6, 0x26355A)
    }
    val (sc, sc2) = when (look.scarfColor) {
        KidScarfColor.MATCH -> return c
        KidScarfColor.RED -> 0xEF5A48L to 0xFFF1DCL
        KidScarfColor.CREAM -> 0xEBDDBFL to 0x9C7BF2L
        KidScarfColor.BLUE -> 0x3F8AD6L to 0xD9EEFBL
        KidScarfColor.GREEN -> 0x469C69L to 0xDDF2D8L
        KidScarfColor.WHITE -> 0xFFFDF6L to 0xE6D6B6L
        KidScarfColor.CORAL -> 0xD4533BL to 0xFFE3D6L
    }
    return Cloth(rgb(sc), rgb(sc2), c.koko, c.trim, c.placket, c.button, c.trousers, c.strap, c.bag, c.shoe, c.batik)
}

/** The scarf's own colour a step darker, for ribs and folds. Pale scarves turn warm, not grey. */
private fun shade(base: Color): Color {
    val r = (base.red * 255).roundToInt()
    val g = (base.green * 255).roundToInt()
    val b = (base.blue * 255).roundToInt()
    val pale = r + g + b > 640
    val t = if (pale) 0.3 else 0.2
    fun mix(a: Int, to: Int) = round(a * (1 - t) + to * t).toInt()
    return if (pale) Color(mix(r, 0x8A), mix(g, 0x74), mix(b, 0x48)) else Color(mix(r, 0x1B), mix(g, 0x10), mix(b, 0x30))
}

private fun svg(d: String): Path = PathParser().parsePathString(d).toPath()

private fun roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) =
    Path().apply { addRoundRect(RoundRect(Rect(x, y, x + w, y + h), CornerRadius(r, r))) }

private fun strokeOf(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

/**
 * Collects shapes in drawing order. With a [clip] each shape is cut to it here, once, so the screen never
 * has to clip: edges stay smooth on old tablets.
 */
private class Pen(private val clip: Path? = null, val ops: MutableList<KidOp> = mutableListOf()) {
    fun fill(path: Path, color: Color) {
        val shape = if (clip == null) path else Path.combine(PathOperation.Intersect, path, clip)
        if (!shape.isEmpty) ops += KidOp.Fill(shape, color)
    }

    fun fill(d: String, color: Color) = fill(svg(d), color)

    fun line(path: Path, color: Color, width: Float) {
        if (clip == null) {
            ops += KidOp.Line(path, color, strokeOf(width))
            return
        }
        val paint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val outline = Path()
        paint.getFillPath(path.asAndroidPath(), outline.asAndroidPath())
        fill(outline, color)
    }

    fun line(d: String, color: Color, width: Float) = line(svg(d), color, width)

    fun rect(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color) = fill(roundRect(x, y, w, h, r), color)

    fun circle(x: Float, y: Float, r: Float, color: Color) =
        fill(Path().apply { addOval(Rect(x - r, y - r, x + r, y + r)) }, color)

    /** The same pen, cut to [shape]. */
    fun inside(shape: Path, draw: Pen.() -> Unit) = Pen(shape, ops).draw()

    fun group(
        dx: Float = 0f, dy: Float = 0f, degrees: Float = 0f, px: Float = 0f, py: Float = 0f,
        draw: Pen.() -> Unit
    ) {
        ops += KidOp.Group(dx, dy, degrees, Offset(px, py), Pen().apply(draw).ops)
    }
}

/** What the scarf carries inside the box [x], [y], [w], [h]: a wrap, or the hanging end when [tail]. */
private fun Pen.weave(x: Float, y: Float, w: Float, h: Float, c: Cloth, pattern: KidScarfPattern, tt: Float, tail: Boolean) {
    val dk = shade(c.scarf)
    val cx = x + w / 2
    fun fold(side: Float, dip: Float) = Path().apply {
        moveTo(x, y + h)
        lineTo(x, y + h * side)
        quadraticTo(cx + tt, y + h * dip, x + w, y + h * side)
        lineTo(x + w, y + h)
        close()
    }
    when (pattern) {
        KidScarfPattern.PLAIN ->
            if (tail) rect(x, y + 16, w, 12f, 0f, dk) else fill(fold(0.62f, 1.06f), dk)

        KidScarfPattern.RIB -> {
            val n = max(3, round(w / 19).toInt())
            val step = w / n
            for (i in 0 until if (tail) n else n + 1) {
                val u = if (tail) x + step * (i + 0.5f) else x + step * i
                val q = if (tail) 0f else (u - cx) / w * 14
                line(Path().apply { moveTo(u + tt, y - 4); quadraticTo(u + tt + q, y + h / 2, u + tt, y + h + 4) }, dk, 5f)
            }
            if (!tail) fill(fold(0.74f, 1.1f), dk)
        }

        KidScarfPattern.KNIT -> {
            val step = w / round(w / 17)
            var yy = y + 6
            while (yy < y + h + 8) {
                for (i in 0 until round(w / step).toInt()) {
                    val u = x + step * (i + 0.5f) + tt
                    line(
                        Path().apply {
                            moveTo(u - step * 0.3f, yy - 5)
                            lineTo(u, yy + 3)
                            lineTo(u + step * 0.3f, yy - 5)
                        },
                        dk, 4f
                    )
                }
                yy += 12.5f
            }
        }

        KidScarfPattern.LINES ->
            if (tail) {
                rect(x, y + h - 34, w, 7f, 0f, c.scarf2)
                rect(x, y + h - 20, w, 7f, 0f, c.scarf2)
            } else {
                for (f in floatArrayOf(0.24f, 0.56f)) {
                    line(Path().apply { moveTo(x - 4, y + h * f); quadraticTo(cx + tt, y + h * f + 9, x + w + 4, y + h * f) }, c.scarf2, 6f)
                }
            }

        KidScarfPattern.DIAMOND -> {
            val step = w / round(w / 25)
            var n = 0
            for (row in y.toInt() + 12 until (y + h).toInt() + 10 step 17) {
                val yy = row.toFloat()
                for (i in -1..round(w / step).toInt()) {
                    val u = x + step * (i + 0.5f + (n % 2) * 0.5f) + tt
                    fill(
                        Path().apply { moveTo(u - 6, yy); lineTo(u, yy - 7); lineTo(u + 6, yy); lineTo(u, yy + 7); close() },
                        c.scarf2
                    )
                }
                n++
            }
        }

        // Zigzag is slanted bands, drawn by the head itself.
        KidScarfPattern.ZIGZAG -> Unit
    }
}

private class Head(
    val turn: Float = 0f,
    val peciX: Float = 0f, val peciY: Float = 0f, val peciTurn: Float = 0f,
    val scarf: Float = 0f,
    val tilt: Float = 0f, val drop: Float = 0f
)

private class Roll(val y: Float, val height: Float, val half: Float, val lean: Int)

/** The two scarf rolls, the upper one last. */
private val Rolls = listOf(Roll(-196f, 46f, 84f, 1), Roll(-230f, 48f, 90f, -1))

private fun Pen.head(c: Cloth, pattern: KidScarfPattern, h: Head) {
    val t = h.turn
    // With a blank face the peci sits lower and the scarf rides higher.
    val py = if (h.peciY > -20) h.peciY + 20 else h.peciY
    val lift = h.scarf + 14

    // Hanging end of the scarf.
    for (q in 0..3) rect(24 + q * 10.6f, -100f, 8.6f, 20f, 4f, c.scarf)
    if (pattern == KidScarfPattern.ZIGZAG) {
        rect(22f, -176f, 44f, 86f, 9f, c.scarf)
        rect(22f, -118f, 44f, 12f, 0f, c.scarf2)
    } else {
        val end = roundRect(22f, -176f, 44f, 86f, 9f)
        fill(end, c.scarf)
        inside(end) { weave(22f, -150f, 44f, 60f, c, pattern, 0f, tail = true) }
    }

    circle(-101 + t * 0.5f, -262f, 17f, Skin)
    if (t < 20) circle(101 - t * 0.9f, -262f, 17f, Skin)
    fill(
        if (py < -10) "M-98 -300C-98 -356 -70 -374 -40 -374H40C70 -374 98 -356 98 -300V-262C98 -240 92 -226 80 -214H-80C-92 -226 -98 -240 -98 -262Z"
        else "M-98 -290C-98 -320 -70 -330 -40 -330H40C70 -330 98 -320 98 -290V-262C98 -240 92 -226 80 -214H-80C-92 -226 -98 -240 -98 -262Z",
        Hair
    )
    fill(
        Path().apply {
            moveTo(-80 + t, -262f)
            cubicTo(-80 + t, -290f, -74 + t, -318f, -44 + t, -322f)
            lineTo(44 + t * 0.6f, -322f)
            cubicTo(74 + t * 0.6f, -318f, 80 + t * 0.6f, -290f, 80 + t * 0.6f, -262f)
            lineTo(80 + t * 0.6f, -212f)
            lineTo(-80 + t, -212f)
            close()
        },
        Skin
    )

    val tt = t * 0.5f
    for (r in Rolls) {
        val y = r.y - lift
        val roll = roundRect(-r.half, y, r.half * 2, r.height, r.height / 2)
        fill(roll, c.scarf)
        inside(roll) {
            if (pattern == KidScarfPattern.ZIGZAG) {
                for (q in floatArrayOf(-62f, 0f, 62f)) {
                    line(
                        Path().apply { moveTo(q - r.lean * 17 + tt, y - 6); lineTo(q + r.lean * 17 + tt, y + r.height + 6) },
                        c.scarf2, 13f
                    )
                }
            } else {
                weave(-r.half, y, r.half * 2, r.height, c, pattern, tt, tail = false)
            }
        }
    }

    // Peci.
    group(h.peciX, py) {
        group(degrees = h.peciTurn, py = -300f) {
            val cap = svg("M-104 -300C-106 -352 -92 -386 -62 -388H62C92 -386 106 -352 104 -300C70 -290 -70 -290 -104 -300Z")
            fill(cap, PeciWhite)
            inside(cap) {
                listOf(-370f, -351f, -332f).forEachIndexed { n, y ->
                    for (step in -110 + (n % 2) * 11 until 112 step 22) {
                        val x = step.toFloat()
                        fill(
                            Path().apply { moveTo(x - 6, y); lineTo(x, y - 7); lineTo(x + 6, y); lineTo(x, y + 7); close() },
                            PeciShade
                        )
                    }
                }
            }
            line("M-103 -315C-60 -305 60 -305 103 -315", PeciShade, 4f)
        }
    }
}

private enum class Grip { EMPTY, PENCIL, FLAG }

/** Elbow [ex], [ey] and wrist [hx], [hy]. */
private class Arm(val ex: Float, val ey: Float, val hx: Float, val hy: Float, val grip: Grip = Grip.EMPTY)

/** Round hand, no fingers. Wrist at 0,0, pointing up. */
private fun Pen.hand(grip: Grip, item: KidItem) {
    when (grip) {
        Grip.PENCIL -> {
            val (main, dark, band) = when (item) {
                KidItem.PENCIL_TEAL -> Triple(rgb(0x13A08E), rgb(0x0C7A6C), Color.White)
                KidItem.PENCIL_BLUE -> Triple(rgb(0x2070DC), rgb(0x164F9E), Color.White)
                KidItem.PENCIL_WHITE -> Triple(Color.White, rgb(0xDCE3EE), rgb(0xE2352B))
                else -> Triple(rgb(0xE2352B), rgb(0xB3241F), Color.White)
            }
            rect(-12f, -82f, 24f, 74f, 3f, main)
            rect(-4f, -82f, 8f, 74f, 0f, dark)
            rect(-12f, -37f, 24f, 7f, 0f, band)
            fill("M-12 -81L-2.5 -111Q0 -116 2.5 -111L12 -81Z", Wood)
            fill("M-5.5 -101.5L-2.5 -111Q0 -116 2.5 -111L5.5 -101.5Z", Hair)
            circle(0f, -13f, 19f, Skin)
        }
        Grip.FLAG -> {
            line("M0 4V-96", rgb(0x8A5F48), 7f)
            fill("M3 -98H58L44 -80L58 -62H3Z", rgb(0x2FBFAE))
            circle(0f, -15f, 18f, Skin)
        }
        Grip.EMPTY -> circle(0f, -13f, 17f, Skin)
    }
}

/** [side] -1 is the arm at the left of the picture. */
private fun Pen.arm(c: Cloth, side: Int, a: Arm, item: KidItem) {
    val path = Path().apply { moveTo(side * 52f, -140f); quadraticTo(a.ex, a.ey, a.hx, a.hy) }
    if (c.batik) ops += KidOp.Batik(path, strokeOf(40f)) else line(path, c.koko, 40f)
    // An empty hand turns with its forearm, a hand with an item stays upright.
    val degrees =
        if (a.grip == Grip.EMPTY) Math.toDegrees(atan2((a.hx - a.ex).toDouble(), -(a.hy - a.ey).toDouble())).toFloat() else 0f
    group(a.hx, a.hy, degrees) {
        group(dy = -14f) {
            hand(a.grip, item)
            rect(-21f, -3f, 42f, 9f, 4f, c.trim)
        }
    }
}

private enum class Legs { STAND, MARCH, JUMP, IN }

private val Sides = intArrayOf(-1, 1)

/** Standing shoe, or the side view for marching. Ankle at 0,-30. */
private fun Pen.shoe(c: Cloth, side: Boolean = false) {
    if (side) {
        fill("M-22 -8V-34H14C16 -26 40 -26 42 -8Z", c.shoe)
        rect(-24f, -10f, 68f, 10f, 5f, Sole)
    } else {
        fill("M-29 -7V-14C-29 -29 -18 -34 0 -34C18 -34 29 -29 29 -14V-7Z", c.shoe)
        rect(-31f, -10f, 62f, 10f, 5f, Sole)
    }
}

private fun Pen.legs(c: Cloth, legs: Legs) {
    when (legs) {
        Legs.STAND -> for (x in floatArrayOf(-29f, 29f)) {
            rect(x - 23, -84f, 46f, 60f, 8f, c.trousers)
            group(x) { shoe(c) }
        }
        Legs.MARCH -> {
            line("M-20 -74L-40 -52L-60 -44", c.trousers, 38f)
            group(-64f, -24f) { group(degrees = 42f, py = -20f) { shoe(c, side = true) } }
            line("M24 -76L58 -70L60 -46", c.trousers, 38f)
            group(62f, -14f) { group(degrees = -8f, py = -20f) { shoe(c, side = true) } }
        }
        Legs.JUMP -> for (s in Sides) {
            group(s * 30f) {
                group(degrees = -s * 24f, py = -70f) {
                    rect(-23f, -84f, 46f, 60f, 8f, c.trousers)
                    shoe(c)
                }
            }
        }
        Legs.IN -> for (s in Sides) {
            group(s * 26f) {
                group(degrees = s * 5f, py = -70f) {
                    rect(-22f, -84f, 44f, 60f, 8f, c.trousers)
                    shoe(c)
                }
            }
        }
    }
}

private val RestLeft = Arm(-76f, -122f, -80f, -88f)
private val RestRight = Arm(76f, -122f, 80f, -88f)

private fun raisedArm(item: KidItem) =
    Arm(-120f, -134f, -137f, -190f, if (item == KidItem.FLAG) Grip.FLAG else Grip.PENCIL)

/** The whole figure. [armsInFront] puts the left or right arm (-1, 1) over the body and head. */
private fun Pen.figure(
    c: Cloth,
    look: HahoKidLook,
    left: Arm = RestLeft,
    right: Arm = RestRight,
    legs: Legs = Legs.STAND,
    h: Head = Head(),
    lean: Float = 0f,
    armsInFront: Set<Int> = emptySet()
) {
    val t = h.turn
    rect(-90 - t * 1.1f, -164f, 180f, 100f, 30f, c.bag)
    legs(c, legs)
    group(degrees = lean, py = -60f) {
        if (-1 !in armsInFront) arm(c, -1, left, look.item)
        if (1 !in armsInFront) arm(c, 1, right, look.item)

        val body = svg("M-60 -168H60C68 -130 72 -100 74 -68C74 -58 68 -54 58 -54H-58C-68 -54 -74 -58 -74 -68C-72 -100 -68 -130 -60 -168Z")
        if (c.batik) ops += KidOp.Batik(body, null) else fill(body, c.koko)
        line("M-68 -66H68", c.trim, 8f)
        line("M-50 -160C-56 -130 -60 -110 -66 -78M50 -160C56 -130 60 -110 66 -78", c.strap, 13f)
        group(t * 0.55f) {
            rect(-15f, -170f, 30f, 84f, 5f, c.placket)
            line("M-15 -160V-86H15V-160", c.trim, 4f)
            circle(0f, -132f, 5.5f, c.button)
            circle(0f, -108f, 5.5f, c.button)
        }

        group(dy = h.drop) { group(degrees = h.tilt, py = -190f) { head(c, look.scarfPattern, h) } }
        if (-1 in armsInFront) arm(c, -1, left, look.item)
        if (1 in armsInFront) arm(c, 1, right, look.item)
    }
}

/** A four-point star. */
private fun Pen.star(x: Float, y: Float, r: Float, color: Color) {
    val i = r * 0.18f
    fill(
        Path().apply {
            moveTo(x, y - r)
            quadraticTo(x + i, y - i, x + r, y)
            quadraticTo(x + i, y + i, x, y + r)
            quadraticTo(x - i, y + i, x - r, y)
            quadraticTo(x - i, y - i, x, y - r)
            close()
        },
        color
    )
}

private fun Pen.pose(c: Cloth, look: HahoKidLook) {
    // The little signs turn cream on dark stages so they stay visible.
    val sign = when (look.stage) {
        KidStage.BLUE, KidStage.PURPLE, KidStage.NIGHT -> SignCream
        else -> SignBlue
    }
    when (look.pose) {
        KidPose.REST -> figure(c, look)
        KidPose.RAISE -> figure(c, look, left = raisedArm(look.item))
        KidPose.PROUD -> {
            figure(c, look, left = raisedArm(look.item), h = Head(scarf = 5f))
            star(146f, -330f, 22f, sign)
            star(132f, -376f, 12f, sign)
        }
        KidPose.MARCH -> figure(
            c, look,
            left = Arm(-74f, -116f, -92f, -88f),
            right = Arm(76f, -128f, 97f, -122f),
            legs = Legs.MARCH, h = Head(turn = 16f), lean = 2f
        )
        KidPose.HAPPY -> {
            group(dy = -26f) {
                figure(
                    c, look,
                    left = Arm(-114f, -138f, -128f, -190f),
                    right = Arm(114f, -138f, 128f, -190f),
                    legs = Legs.JUMP, h = Head(peciY = -8f, peciTurn = -6f, scarf = 12f, tilt = -4f)
                )
            }
            line("M-52 -3H52", Color(0x22000000), 7f)
            group(dy = -40f) {
                star(-160f, -296f, 18f, sign)
                star(160f, -306f, 24f, sign)
            }
        }
        KidPose.SAD -> {
            figure(
                c, look,
                left = Arm(-72f, -118f, -70f, -76f),
                right = Arm(72f, -118f, 70f, -76f),
                legs = Legs.IN, h = Head(peciY = 4f, peciTurn = 3f, tilt = 7f, drop = 8f)
            )
            group(dy = -478f) {
                fill("M-46 20A22 22 0 0 1 -42 -23A32 32 0 0 1 18 -32A28 28 0 0 1 48 20Z", sign)
                line("M-26 36L-31 50M2 36L-3 50M30 36L25 50", sign, 7f)
            }
        }
        KidPose.ANGRY -> {
            figure(
                c, look,
                left = Arm(-124f, -130f, -86f, -92f),
                right = Arm(124f, -130f, 86f, -92f),
                h = Head(peciY = 8f, drop = 5f), armsInFront = setOf(-1, 1)
            )
            for (s in Sides) {
                circle(s * 138f, -292f, 15f, sign)
                circle(s * 160f, -304f, 20f, sign)
                circle(s * 186f, -298f, 12f, sign)
            }
        }
        KidPose.WOW -> {
            figure(
                c, look,
                left = Arm(-84f, -122f, -106f, -140f),
                right = Arm(84f, -122f, 106f, -140f),
                h = Head(peciY = -34f, peciTurn = 8f, drop = -4f)
            )
            group(dy = -20f) {
                line("M-132 -372L-154 -392M-142 -340L-168 -346M132 -372L154 -392M142 -340L168 -346", sign, 9f)
            }
        }
        KidPose.THINK -> {
            figure(
                c, look,
                right = Arm(116f, -104f, 84f, -150f),
                h = Head(peciTurn = 5f, tilt = -6f), armsInFront = setOf(1)
            )
            line("M112 -392C112 -424 160 -424 160 -390C160 -366 136 -368 136 -342", sign, 13f)
            circle(136f, -316f, 8f, sign)
        }
    }
}

internal fun kidFigure(look: HahoKidLook): List<KidOp> = Pen().apply { pose(clothFor(look), look) }.ops

/** Just the raised arm with its cuff and item, for close-ups. */
internal fun kidRaisedArm(look: HahoKidLook): List<KidOp> =
    Pen().apply { arm(clothFor(look), -1, raisedArm(look.item), look.item) }.ops
