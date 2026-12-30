package com.example.ui

import android.graphics.BitmapFactory
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Checks that every bundled raster drawable is valid, listed in our sharpness table, and
 * large enough for the biggest target screen (phone 1080x2400 @ 3x, tablet 2560x1600,
 * tablet 3200x2136). Shortfalls are always printed; set HAHO_STRICT_PICTURES=1 to fail on them.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PictureSharpnessTest {

    private data class MinSize(val width: Int, val height: Int, val longEdgeOnly: Boolean = false)

    private fun requiredSizeFor(name: String): MinSize? = when {
        // Exempt non-screen or composite helper layers (still checked for valid decoding > 0 px).
        name.startsWith("ic_launcher_") -> EXEMPT
        name.startsWith("tex_") -> EXEMPT
        name.startsWith("sea_") && (
            name.contains("_cloud") || name.endsWith("_ship") ||
                name.endsWith("_rim") || name.endsWith("_water")
            ) -> EXEMPT

        name == "sea_wide_bg" -> MinSize(2560, 1600)
        name == "sea_tall_bg" -> MinSize(1080, 2400)
        name == "ill_map_bg" -> MinSize(3200, 1800)
        name == "ill_login_world" -> MinSize(2560, 1920)
        name == "ill_home_hero" -> MinSize(1152, 864)
        name.startsWith("ill_scene_") -> MinSize(2560, 1440)

        name.startsWith("clay_nav_") || name.startsWith("clay_ic_") -> MinSize(240, 240)
        name.startsWith("clay_subj_") || name.startsWith("clay_studio_") || name == "clay_juz30_puzzle" -> MinSize(512, 512)
        name == "clay_story_corner" || name.endsWith("_tile") -> MinSize(768, 768)
        name == "clay_peta_misi" -> MinSize(720, 600)
        name == "clay_stikerku" -> MinSize(720, 448)
        name == "clay_tumbleweed" -> MinSize(120, 120)

        name.startsWith("st_") -> MinSize(360, 360, longEdgeOnly = true)
        name.startsWith("logo_haho_") -> MinSize(1, 1)
        name.startsWith("story_scene_") -> MinSize(1600, 900)

        name.endsWith("_bg_land") || name == "lyg_bg_pantai_land" || name == "lyg_bg_senja_land" -> MinSize(2560, 1600)
        name.endsWith("_bg_port") -> MinSize(1600, 2560)
        name.endsWith("_wood") -> MinSize(2560, 1280)
        name.startsWith("batik_cloth_") -> MinSize(2560, 1600)
        name.startsWith("batik_tile_") -> MinSize(384, 384)

        name.startsWith("bkl_ball_") || name.startsWith("bkl_seed_") ||
            name.startsWith("cgk_seed_") || name.startsWith("dmd_piece_") ||
            name.startsWith("egk_gaco_") || name == "egk_flower" ||
            name.startsWith("klr_marble_") || name == "lyg_pinwheel" || name == "lyg_ring_pita" -> MinSize(256, 256)

        name == "egk_house" || name == "egk_sandal" || name == "lyg_spool" -> MinSize(384, 384)
        name == "lyg_cloud_soft" -> MinSize(640, 320)

        else -> null
    }

    @Test
    fun allRasterDrawables_decodeAndMeetSharpnessTable() {
        val baseDir = listOf(File("src/main/res"), File("app/src/main/res"))
            .firstOrNull { it.isDirectory }
            ?: error("Could not find app/src/main/res from ${File(".").absolutePath}")

        val rasterFiles = listOf("drawable-nodpi", "drawable")
            .map { File(baseDir, it) }
            .filter { it.isDirectory }
            .flatMap { dir -> dir.listFiles().orEmpty().filter { it.isFile && it.extension.lowercase() in RASTER_EXTS } }
            .sortedBy { it.nameWithoutExtension }

        assertTrue("Expected raster drawables in res/", rasterFiles.isNotEmpty())

        val broken = mutableListOf<String>()
        val unmapped = mutableListOf<String>()
        val shortfalls = mutableListOf<String>()

        for (file in rasterFiles) {
            val name = file.nameWithoutExtension
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val w = opts.outWidth
            val h = opts.outHeight
            if (w <= 0 || h <= 0) {
                broken += "${file.parentFile?.name}/${file.name} (${w}x$h)"
                continue
            }

            val req = requiredSizeFor(name)
            if (req == null) {
                unmapped += "${file.parentFile?.name}/${file.name} (${w}x$h)"
                continue
            }
            if (req === EXEMPT) continue

            val ok = if (req.longEdgeOnly) {
                maxOf(w, h) >= maxOf(req.width, req.height)
            } else {
                w >= req.width && h >= req.height
            }
            if (!ok) {
                val expect = if (req.longEdgeOnly) "long >= ${maxOf(req.width, req.height)}" else "${req.width}x${req.height}"
                shortfalls += "$name: ${w}x$h (expected $expect)"
            }
        }

        if (shortfalls.isNotEmpty()) {
            println("[PictureSharpnessTest] ${shortfalls.size} picture(s) below target sharpness:")
            shortfalls.forEach { println("[PictureSharpnessTest]   - $it") }
        } else {
            println("[PictureSharpnessTest] All ${rasterFiles.size} raster drawables meet target sharpness.")
        }

        assertTrue("Unreadable raster drawables: $broken", broken.isEmpty())
        assertTrue("Raster drawables missing from sharpness table: $unmapped", unmapped.isEmpty())

        if (System.getenv("HAHO_STRICT_PICTURES") == "1") {
            assertTrue("Pictures below target sharpness:\n${shortfalls.joinToString("\n")}", shortfalls.isEmpty())
        }
    }

    companion object {
        private val RASTER_EXTS = setOf("webp", "png", "jpg", "jpeg")
        private val EXEMPT = MinSize(0, 0)
    }
}
