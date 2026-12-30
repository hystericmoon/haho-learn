package com.example.ui.components

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import android.util.TypedValue
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * Pictures are drawn far larger than most screens need, so every picture is opened at the size it is
 * drawn: sharp on a big tablet, small in the memory of a small one. One rule for the whole app.
 */

/** The largest 1, 2, 4... by which a picture can shrink and still have every pixel that gets drawn. */
internal fun pictureSample(srcW: Int, srcH: Int, needW: Int, needH: Int): Int {
    var sample = 1
    while (srcW / (sample * 2) >= max(needW, 1) && srcH / (sample * 2) >= max(needH, 1)) sample *= 2
    return sample
}

private const val SCREEN_PICTURE_BYTES = 8L * 1024 * 1024
private const val SMALL_SCREEN_PX = 800

/**
 * [pictureSample], except that on a weak device a picture that fills the screen and would take more
 * than 8 MB is opened one step smaller.
 */
internal fun screenPictureSample(
    srcW: Int, srcH: Int, needW: Int, needH: Int,
    screenW: Int, screenH: Int, lowRam: Boolean, bytesPerPixel: Int = 4
): Int {
    val sample = pictureSample(srcW, srcH, needW, needH)
    val weak = lowRam || min(screenW, screenH) < SMALL_SCREEN_PX
    // The system bars take a little off the window, so "fills the screen" allows for them.
    val fills = needW >= screenW * 0.9f && needH >= screenH * 0.9f
    val bytes = (srcW / sample).toLong() * (srcH / sample) * bytesPerPixel
    return if (weak && fills && bytes > SCREEN_PICTURE_BYTES) sample * 2 else sample
}

internal fun plog(r: Resources, id: Int, w: Int, h: Int) {
    val out = System.getenv("HAHO_PICTURE_LOG") ?: return
    val m = r.displayMetrics
    java.io.File(out).appendText("${m.widthPixels}x${m.heightPixels}@${m.densityDpi} ${r.getResourceEntryName(id)} $w $h\n")
}

private const val LOW_RAM_TOTAL_BYTES = 1536L * 1024 * 1024

internal fun Context.isLowRam(): Boolean {
    val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
    if (am.isLowRamDevice) return true
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    if (info.totalMem in 1L..LOW_RAM_TOTAL_BYTES) return true
    // Robolectric defaults memoryClass to 16 MB; avoid forcing lowRam on high-res test devices.
    return Build.FINGERPRINT != "robolectric" && am.memoryClass in 1..128
}

/** Pixels of the file itself. */
internal fun Resources.pictureSize(@DrawableRes id: Int): IntSize {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true; inScaled = false }
    BitmapFactory.decodeResource(this, id, bounds)
    return IntSize(bounds.outWidth, bounds.outHeight)
}

internal fun Resources.decodePictureSample(
    @DrawableRes id: Int,
    sample: Int,
    config: Bitmap.Config = Bitmap.Config.ARGB_8888
): Bitmap? = runCatching {
    BitmapFactory.decodeResource(this, id, BitmapFactory.Options().apply {
        inScaled = false
        inSampleSize = sample
        inPreferredConfig = config
    })
}.getOrNull()

/** Opens a picture that will be drawn [needW] x [needH] px. */
internal fun Resources.decodePicture(
    @DrawableRes id: Int,
    needW: Int,
    needH: Int,
    config: Bitmap.Config = Bitmap.Config.ARGB_8888,
    lowRam: Boolean = false
): Bitmap? {
    plog(this, id, needW, needH)
    val src = pictureSize(id)
    if (src.width <= 0 || src.height <= 0) return null
    val screen = displayMetrics
    val bytes = if (config == Bitmap.Config.RGB_565) 2 else 4
    val sample = screenPictureSample(
        src.width, src.height, needW, needH, screen.widthPixels, screen.heightPixels, lowRam, bytes
    )
    return decodePictureSample(id, sample, config)
}

/** Opens a background that covers the whole screen, held upright or sideways. */
internal fun Resources.decodeScreenPicture(
    @DrawableRes id: Int,
    isPortrait: Boolean,
    config: Bitmap.Config = Bitmap.Config.ARGB_8888,
    lowRam: Boolean = false
): Bitmap? {
    val src = pictureSize(id)
    if (src.width <= 0 || src.height <= 0) return null
    val long = max(displayMetrics.widthPixels, displayMetrics.heightPixels)
    val short = min(displayMetrics.widthPixels, displayMetrics.heightPixels)
    val screenW = if (isPortrait) short else long
    val screenH = if (isPortrait) long else short
    val cover = max(screenW.toFloat() / src.width, screenH.toFloat() / src.height)
    val needW = (src.width * cover).roundToInt()
    val needH = (src.height * cover).roundToInt()
    plog(this, id, needW, needH)
    val bytes = if (config == Bitmap.Config.RGB_565) 2 else 4
    val sample = screenPictureSample(src.width, src.height, needW, needH, screenW, screenH, lowRam, bytes)
    return decodePictureSample(id, sample, config)
}

/** One cache of opened pictures for the whole app, measured in bytes. */
internal object PictureCache {
    private var cache: LruCache<Int, Bitmap>? = null

    fun maxBytes(memoryClassMb: Int, lowRam: Boolean): Int {
        val bytes = memoryClassMb * 1024L * 1024L / if (lowRam) 10 else 8
        return min(bytes, 48L * 1024 * 1024).toInt()
    }

    @Synchronized
    fun of(context: Context): LruCache<Int, Bitmap> = cache ?: run {
        val app = context.applicationContext
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val made = object : LruCache<Int, Bitmap>(maxBytes(am?.memoryClass ?: 64, app.isLowRam())) {
            override fun sizeOf(key: Int, value: Bitmap) = value.allocationByteCount
        }
        app.registerComponentCallbacks(object : ComponentCallbacks2 {
            // Nothing is recycled: a picture on screen is still held by whoever draws it.
            override fun onTrimMemory(level: Int) = trim(made, level)
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            @Deprecated("Deprecated in Java")
            override fun onLowMemory() = made.evictAll()
        })
        made.also { cache = it }
    }

    /** Clears [cache] when the system asks to free memory or when the UI goes hidden. */
    @Suppress("DEPRECATION")
    fun trim(cache: LruCache<*, *>, level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            cache.evictAll()
        }
    }

    /** Keeps [bitmap] unless it exceeds the cache budget or a picture with more pixels is already there. */
    @Synchronized
    fun keep(cache: LruCache<Int, Bitmap>, id: Int, bitmap: Bitmap) {
        if (bitmap.allocationByteCount > cache.maxSize()) return
        val old = cache.get(id)
        if (old == null || old.width < bitmap.width) cache.put(id, bitmap)
    }
}

/** A picture's size as `painterResource` reports it, so that layouts stay where they are. */
private class PictureBounds(val file: IntSize, val shown: Size)

private fun Resources.pictureBounds(@DrawableRes id: Int): PictureBounds? {
    val value = TypedValue()
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openRawResource(id, value).use { BitmapFactory.decodeStream(it, null, options) }
    val w = options.outWidth
    val h = options.outHeight
    if (w <= 0 || h <= 0) return null
    // Pictures outside drawable-nodpi grow with the screen's density.
    val scale = if (value.density == TypedValue.DENSITY_NONE) 1f else {
        val from = if (value.density == TypedValue.DENSITY_DEFAULT) 160 else value.density
        displayMetrics.densityDpi.toFloat() / from
    }
    return PictureBounds(IntSize(w, h), Size((w * scale + 0.5f).toInt().toFloat(), (h * scale + 0.5f).toInt().toFloat()))
}

private const val AT_ONCE_PIXELS = 600_000

private class PicturePainter(
    private val id: Int,
    private val resources: Resources,
    private val bounds: PictureBounds,
    private val cache: LruCache<Int, Bitmap>,
    private val lowRam: Boolean,
    private val atOnce: Boolean,
    private val scope: CoroutineScope
) : Painter() {
    override val intrinsicSize: Size get() = bounds.shown

    private var held: Bitmap? = null
    private var heldSample = Int.MAX_VALUE
    private var loadingSample = 0
    /** Counts finished loads; reading it while drawing draws again when one arrives. */
    private var arrived by mutableStateOf(0)
    private var alpha = 1f
    private var tint: ColorFilter? = null

    override fun applyAlpha(alpha: Float): Boolean {
        this.alpha = alpha
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        tint = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        arrived // read, so that a finished load draws again
        val needW = size.width.roundToInt()
        val needH = size.height.roundToInt()
        if (needW <= 0 || needH <= 0) return
        plog(resources, id, needW, needH)
        val file = bounds.file
        val screen = resources.displayMetrics
        val sample = screenPictureSample(
            file.width, file.height, needW, needH, screen.widthPixels, screen.heightPixels, lowRam
        )
        val wanted = file.width / sample
        var bitmap = held
        if (bitmap == null || bitmap.width < wanted) {
            val kept = cache.get(id)
            if (kept != null && (bitmap == null || kept.width > bitmap.width)) {
                bitmap = kept
                held = kept
                if (kept.width >= wanted) heldSample = min(heldSample, sample)
            }
        }
        if (bitmap == null || (bitmap.width < wanted && heldSample > sample)) {
            if (atOnce || wanted.toLong() * (file.height / sample) <= AT_ONCE_PIXELS) {
                heldSample = sample
                resources.decodePictureSample(id, sample, Bitmap.Config.ARGB_8888)?.let {
                    PictureCache.keep(cache, id, it)
                    bitmap = it
                    held = it
                }
            } else if (loadingSample != sample) {
                loadingSample = sample
                scope.launch {
                    val loaded = withContext(Dispatchers.IO) {
                        cache.get(id)?.takeIf { it.width >= wanted }
                            ?: resources.decodePictureSample(id, sample, Bitmap.Config.ARGB_8888)
                    } ?: return@launch // keeps loadingSample, so a broken file is not tried every frame
                    PictureCache.keep(cache, id, loaded)
                    held = loaded
                    heldSample = sample
                    loadingSample = 0
                    arrived++
                }
            }
        }
        val shown = bitmap ?: return
        val shrink = needW.toFloat() / shown.width
        if (shrink < 0.7f && !shown.hasMipMap()) shown.setHasMipMap(true)
        drawImage(
            image = shown.asImageBitmap(),
            dstSize = IntSize(needW, needH),
            alpha = alpha,
            colorFilter = tint,
            filterQuality = if (shrink < 0.99f) FilterQuality.Medium else FilterQuality.Low
        )
    }
}

/**
 * [painterResource] for the app's pictures: the same size in the layout, but opened only as large as
 * it is drawn. Small ones are there at once; large ones are read off the main thread.
 */
@Composable
fun rememberPicture(@DrawableRes id: Int): Painter {
    val context = LocalContext.current
    val resources = context.resources
    val dpi = resources.displayMetrics.densityDpi
    val bounds = remember(id, resources, dpi) { resources.pictureBounds(id) }
        ?: return painterResource(id) // a drawing, not a picture
    // Previews and screenshot tests want the whole page in the first frame.
    val atOnce = LocalInspectionMode.current || Build.FINGERPRINT == "robolectric"
    val scope = rememberCoroutineScope()
    return remember(id, bounds, atOnce) {
        PicturePainter(id, resources, bounds, PictureCache.of(context), context.isLowRam(), atOnce, scope)
    }
}

/** A board's own sprites, each opened as large as the board draws it. */
internal class SpriteCache(private val resources: Resources) {
    private val kept = HashMap<Int, Pair<Int, ImageBitmap>>()

    /** [px] is the width and height the sprite is drawn at. */
    fun get(@DrawableRes id: Int, px: Int): ImageBitmap? {
        kept[id]?.takeIf { it.first >= px }?.let { return it.second }
        val bitmap = resources.decodePicture(id, px, px)?.asImageBitmap() ?: return null
        kept[id] = px to bitmap
        return bitmap
    }

    fun clear() = kept.clear()
}
