package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MengajiCatalog
import com.example.data.MengajiMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MengajiCatalogTest {

    @Before
    fun setup() {
        MengajiCatalog.clearCache()
    }

    @Test
    fun `madaniyyah and nooraniyyah catalogs load cleanly with sequential pages valid tiles and unique ids`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(MengajiMethod.MADANIYYAH, MengajiMethod.DEFAULT)

        val seenIds = mutableSetOf<String>()

        for (method in MengajiMethod.entries) {
            val pages = MengajiCatalog.loadPages(context, method)
            assertTrue("${method.label} catalog should not be empty", pages.isNotEmpty())
            assertEquals(
                "${method.label} should have sequential sections 1..${method.sectionCount}",
                (1..method.sectionCount).toList(),
                MengajiCatalog.lessonsIn(pages)
            )

            for (section in 1..method.sectionCount) {
                assertTrue(
                    "${method.label} section $section title must be non-blank",
                    MengajiCatalog.sectionTitle(method, section).isNotBlank()
                )
                val sectionPages = MengajiCatalog.pagesForLesson(pages, section)
                assertTrue(
                    "${method.label} section $section should have 1 to 3 pages, found ${sectionPages.size}",
                    sectionPages.size in 1..3
                )
                val pageNumbers = sectionPages.map { it.pageNumber }
                assertEquals(
                    "${method.label} section $section page numbers should be sequential 1..N",
                    (1..sectionPages.size).toList(),
                    pageNumbers
                )
            }

            for (page in pages) {
                assertTrue("Page id must be non-blank", page.id.isNotBlank())
                assertTrue("Duplicate page id across catalogs: ${page.id}", seenIds.add(page.id))
                assertEquals("Page ${page.id} method should match ${method.id}", method.id, page.method)
                assertTrue(
                    "Page ${page.id} lesson must be in 1..${method.sectionCount}",
                    page.lesson in 1..method.sectionCount
                )
                assertEquals("jilid alias should match lesson", page.lesson, page.jilid)
                assertTrue("Page ${page.id} title must be non-blank", page.title.isNotBlank())
                assertTrue("Page ${page.id} pokokBahasan must be non-blank", page.pokokBahasan.isNotBlank())
                assertTrue(
                    "Page ${page.id} should have 5 to 7 reading rows, found ${page.rows.size}",
                    page.rows.size in 5..7
                )

                for ((rowIdx, row) in page.rows.withIndex()) {
                    assertTrue("Page ${page.id} row $rowIdx must not be empty", row.isNotEmpty())
                    for ((colIdx, tile) in row.withIndex()) {
                        assertFalse(
                            "Page ${page.id} tile [$rowIdx,$colIdx] has blank arabic",
                            tile.arabic.isBlank()
                        )
                        assertFalse(
                            "Page ${page.id} tile [$rowIdx,$colIdx] has blank latin",
                            tile.latin.isBlank()
                        )
                        assertFalse(
                            "Page ${page.id} tile [$rowIdx,$colIdx] has blank audioText",
                            tile.audioText.isBlank()
                        )
                    }
                }
            }

            assertEquals(pages.size, MengajiCatalog.totalPages(context, method))
        }

        assertEquals(13, MengajiMethod.MADANIYYAH.sectionCount)
        assertEquals(17, MengajiMethod.NOORANIYYAH.sectionCount)
        assertEquals(seenIds.size, MengajiCatalog.totalPages(context))
        assertEquals(seenIds.size, MengajiCatalog.loadAllPages(context).size)
    }
}
