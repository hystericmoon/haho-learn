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
    fun `both iqra and ummi catalogs load cleanly with jilid 1 to 6 and valid tiles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val seenIds = mutableSetOf<String>()

        for (method in MengajiMethod.entries) {
            val pages = MengajiCatalog.loadPages(context, method)
            assertTrue("${method.id} should contain drill pages", pages.isNotEmpty())
            assertEquals((1..6).toList(), MengajiCatalog.jilidsIn(pages))

            for (jilid in 1..6) {
                val jilidPages = MengajiCatalog.pagesForJilid(pages, jilid)
                assertTrue(
                    "${method.id} jilid $jilid should have 4 to 6 pages, found ${jilidPages.size}",
                    jilidPages.size in 4..6
                )
                val pageNumbers = jilidPages.map { it.pageNumber }
                assertEquals(
                    "${method.id} jilid $jilid page numbers should be sequential 1..N",
                    (1..jilidPages.size).toList(),
                    pageNumbers
                )
            }

            for (page in pages) {
                assertTrue("Page id must be non-blank", page.id.isNotBlank())
                assertTrue("Duplicate page id found: ${page.id}", seenIds.add(page.id))
                assertEquals("Page ${page.id} method mismatch", method.id, page.method)
                assertTrue("Page ${page.id} title must be non-blank", page.title.isNotBlank())
                assertTrue("Page ${page.id} pokokBahasan must be non-blank", page.pokokBahasan.isNotBlank())
                assertTrue("Page ${page.id} must have at least one reading row", page.rows.isNotEmpty())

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
        }

        assertEquals(seenIds.size, MengajiCatalog.totalPages(context))
    }
}
