package com.example.ui.components

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.roundToInt

/*
 * Haho in 3D, put together from loose pieces that were all rendered from the same spot
 * (docs/hari-ini/pieces.py). Clothes, arms, scarf and peci are laid on top of each other, and the scarf
 * is rendered once in grey and coloured here, so 6 outfits, 9 poses, 6 scarf patterns and 7 scarf colours
 * fit in about half a megabyte.
 * No eyes, nose, mouth, glasses or fingers, ever.
 */

/** Px of the rendered pieces for one unit of Haho. Units: feet at y = 0, up is negative, x centred. */
private const val SHEET_UNIT = 2.484f
private const val DIR = "haho/"

/** One piece: moved by [move] (in units), then coloured with the line called [tint]. */
internal class KidPart(val piece: String, val move: Matrix, val tint: String? = null)

private fun at(dx: Float = 0f, dy: Float = 0f) = Matrix().apply { setTranslate(dx, dy) }

/** Turned by [degrees] around a point on his middle line [pivotY] units up, then moved. */
private fun Matrix.turned(degrees: Float, pivotY: Float, dx: Float = 0f, dy: Float = 0f) = Matrix(this).apply {
    preTranslate(dx, dy)
    preRotate(degrees, 0f, pivotY)
}

private const val NECK = -186f
/** Where the peci turns. It sits on a head of 0.84 (HEAD in kid.py), so its lifts are that much smaller too. */
private const val PECI = -262f

/**
 * Head, scarf and peci. [set] is how they were rendered: n straight, d looking down, m marching.
 * [lift] moves the peci up off his head.
 */
private fun MutableList<KidPart>.head(
    look: HahoKidLook,
    set: String = "n",
    head: String = set,
    base: Matrix = at(),
    tilt: Float = 0f,
    drop: Float = 0f,
    scarfUp: Float = 0f,
    lift: Float = 0f,
    peciTurn: Float = 0f
) {
    val on = base.turned(tilt, NECK, dy = drop)
    this += KidPart("head_$head", on)
    val scarf = on.turned(0f, 0f, dy = -scarfUp)
    val color = scarfTint(look)
    val pattern = "scarf_${set}_${look.scarfPattern.id}"
    this += KidPart(pattern, scarf, color + "0")
    if (look.scarfPattern.twoColors) this += KidPart(pattern + "_2", scarf, color + "1")
    this += KidPart("peci_$set", on.turned(peciTurn, PECI, dy = -lift))
}

private val KidScarfPattern.twoColors: Boolean
    get() = this == KidScarfPattern.LINES || this == KidScarfPattern.DIAMOND || this == KidScarfPattern.ZIGZAG

/** The scarf that goes with each outfit has the same dye as one of the free colours. */
private fun scarfTint(look: HahoKidLook): String {
    val color = if (look.scarfColor != KidScarfColor.MATCH) look.scarfColor else when (look.outfit) {
        KidOutfit.SCHOOL -> KidScarfColor.RED
        KidOutfit.SKY -> KidScarfColor.BLUE
        KidOutfit.GARDEN -> KidScarfColor.GREEN
        KidOutfit.EID -> KidScarfColor.CREAM
        KidOutfit.BATIK -> KidScarfColor.WHITE
        KidOutfit.REEF -> KidScarfColor.CORAL
    }
    return color.id
}

/** The pieces of the whole figure, back to front. */
internal fun kidParts(look: HahoKidLook): List<KidPart> = buildList {
    val o = look.outfit.id
    fun piece(name: String, move: Matrix = at()) { add(KidPart("${o}_$name", move)) }
    fun body(vararg arms: String) {
        piece("legs_stand")
        piece("torso")
        arms.forEach { piece(it) }
    }
    when (look.pose) {
        KidPose.REST -> { body("arm_left", "arm_right"); head(look) }
        KidPose.RAISE, KidPose.PROUD -> {
            body("arm_up", "arm_right")
            add(KidPart("item_${look.item.id}", at()))
            head(look, scarfUp = if (look.pose == KidPose.PROUD) 4.2f else 0f)
        }
        KidPose.MARCH -> {
            piece("legs_march")
            piece("torso_march")
            piece("arms_march")
            head(look, set = "m")
        }
        KidPose.HAPPY -> {
            val up = at(dy = -25.4f)
            piece("legs_jump")
            piece("torso", up)
            piece("arms_cheer")
            head(look, base = up, tilt = -4f, scarfUp = 8.4f, lift = 6.7f, peciTurn = -6f)
        }
        KidPose.SAD -> { body("arms_sad"); head(look, set = "d", tilt = 7f, drop = 8f, lift = -3.4f, peciTurn = 3f) }
        KidPose.ANGRY -> { body("arms_hips"); head(look, set = "d", drop = 5f, lift = -5.9f) }
        KidPose.WOW -> { body("arms_wow"); head(look, head = "k", drop = -4f, lift = 43.7f, peciTurn = 8f) }
        KidPose.THINK -> {
            body("arm_left")
            head(look, tilt = -6f, peciTurn = 5f)
            piece("arm_think")
        }
    }
    // The little signs turn cream on dark stages so they stay visible.
    if (look.pose != KidPose.REST && look.pose != KidPose.RAISE && look.pose != KidPose.MARCH) {
        val dark = look.stage == KidStage.BLUE || look.stage == KidStage.PURPLE || look.stage == KidStage.NIGHT
        add(KidPart("sign_${look.pose.id}", at(), if (dark) "sign_cream" else "sign_blue"))
    }
}

/** Just the raised arm with its cuff and item, for close-ups. */
internal fun kidRaisedArm(look: HahoKidLook): List<KidPart> =
    listOf(KidPart("${look.outfit.id}_arm_up", at()), KidPart("item_${look.item.id}", at()))

/** Opens, colours and keeps the pieces. Pictures are small, so an old tablet can put them together at once. */
internal object KidPieces {
    private class Piece(val x: Float, val y: Float, val width: Int, val height: Int)
    private class Sheet(val pieces: Map<String, Piece>, val tints: Map<String, ColorMatrixColorFilter>, val feetX: Float, val feetY: Float)

    private var sheet: Sheet? = null
    private var opened: LruCache<String, Bitmap>? = null
    private val sizes = HashMap<String, IntSize>()

    private fun sheet(context: Context): Sheet = sheet ?: run {
        val pieces = HashMap<String, Piece>()
        val tints = HashMap<String, ColorMatrixColorFilter>()
        var feet = 0f to 0f
        context.assets.open(DIR + "index.txt").bufferedReader().forEachLine { line ->
            val f = line.split(' ')
            when (f[0]) {
                "feet" -> feet = f[1].toFloat() to f[2].toFloat()
                "piece" -> pieces[f[1]] = Piece(f[2].toFloat(), f[3].toFloat(), f[4].toInt(), f[5].toInt())
                // grey g becomes low + g * gain, for red, green and blue
                "tint" -> tints[f[1]] = ColorMatrixColorFilter(ColorMatrix(FloatArray(20).also { m ->
                    for (c in 0..2) {
                        val gain = f[3 + c * 2].toFloat() / 3
                        for (k in 0..2) m[c * 5 + k] = gain
                        m[c * 5 + 4] = f[2 + c * 2].toFloat()
                    }
                    m[18] = 1f
                }))
            }
        }
        Sheet(pieces, tints, feet.first, feet.second).also { sheet = it }
    }

    private fun open(context: Context, name: String, needW: Float, needH: Float): Bitmap {
        val file = sizes.getOrPut(name) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open("$DIR$name.webp").use { BitmapFactory.decodeStream(it, null, bounds) }
            IntSize(bounds.outWidth, bounds.outHeight)
        }
        val sample = pictureSample(file.width, file.height, needW.roundToInt(), needH.roundToInt())
        val kept = opened ?: run {
            val low = context.isLowRam()
            object : LruCache<String, Bitmap>(if (low) 2 shl 20 else 12 shl 20) {
                override fun sizeOf(key: String, value: Bitmap) = value.byteCount
            }.also { lru ->
                context.applicationContext.registerComponentCallbacks(object : ComponentCallbacks2 {
                    override fun onTrimMemory(level: Int) = PictureCache.trim(lru, level)
                    override fun onConfigurationChanged(newConfig: Configuration) = Unit
                    @Deprecated("Deprecated in Java")
                    override fun onLowMemory() = lru.evictAll()
                })
                opened = lru
            }
        }
        val key = "$name/$sample"
        return kept[key] ?: context.assets.open("$DIR$name.webp").use {
            requireNotNull(BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }))
        }.also { kept.put(key, it) }
    }

    /** Draws [parts] so that [box] (in units) fills a new picture, [fit] px for each unit. */
    @Synchronized
    fun paint(context: Context, parts: List<KidPart>, box: Rect, fit: Float): Bitmap {
        val sheet = sheet(context)
        val out = Bitmap.createBitmap(
            ceil(box.width * fit).toInt().coerceAtLeast(1), ceil(box.height * fit).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(out)
        canvas.scale(fit, fit)
        canvas.translate(-box.left, -box.top)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val place = Matrix()
        for (part in parts) {
            val piece = requireNotNull(sheet.pieces[part.piece]) { part.piece }
            // The files may hold more pixels than the sheet's units, so the file itself is measured.
            val bitmap = open(context, part.piece, piece.width * fit / SHEET_UNIT, piece.height * fit / SHEET_UNIT)
            place.setScale(piece.width.toFloat() / bitmap.width, piece.height.toFloat() / bitmap.height)
            place.postTranslate(piece.x - sheet.feetX, piece.y - sheet.feetY)
            place.postScale(1 / SHEET_UNIT, 1 / SHEET_UNIT)
            place.postConcat(part.move)
            paint.colorFilter = part.tint?.let { requireNotNull(sheet.tints[it]) { it } }
            canvas.drawBitmap(bitmap, place, paint)
        }
        return out
    }
}
