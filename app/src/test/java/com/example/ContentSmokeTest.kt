package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CurriculumRepository
import com.example.data.local.HahoDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ContentSmokeTest {
    private val subjects = listOf("matematika", "bindonesia", "pancasila", "seni", "ipas", "binggris", "pai", "barab")

    @Test
    fun `every bundled topic file of every subject is present and non-empty json`() {
        val root = File("src/main/assets/content")
        var topics = 0
        for (s in subjects) {
            for (f in File(root, s).listFiles { x -> x.name.startsWith("fase_") }!!) {
                val j = org.json.JSONObject(f.readText())
                val els = j.getJSONArray("elements")
                for (i in 0 until els.length()) {
                    val ts = els.getJSONObject(i).getJSONArray("topics")
                    for (k in 0 until ts.length()) {
                        topics++
                        val file = File(File(root, s), ts.getJSONObject(k).getString("items_file"))
                        assertTrue("missing ${file.path}", file.exists() && file.length() > 10)
                    }
                }
            }
        }
        assertTrue(topics >= 100)
    }

    @Test
    fun `math fase C topic mat-C-bil-06 loads through the repository`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CurriculumRepository(context, HahoDatabase.getInstance(context).hahoDao())
        val topic = repo.loadMatematikaFase("C").elements.flatMap { it.topics }.first { it.id == "mat-C-bil-06" }
        val items = repo.loadTopicItems(topic.itemsFile)
        assertTrue(items.size >= 5)
        assertTrue(items.all { it.prompt.isNotBlank() && it.explanation.isNotBlank() })
    }
}
