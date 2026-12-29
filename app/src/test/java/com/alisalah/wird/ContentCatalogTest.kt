package com.alisalah.wird

import com.alisalah.wird.data.content.ContentRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentCatalogTest {

    private fun assetFile(name: String): File {
        val candidates = listOf(
            File("src/main/assets/$name"),
            File("app/src/main/assets/$name")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun adhkarCatalogIsCompleteAndVerified() {
        val raw = assetFile("adhkar_wird.json").readText(Charsets.UTF_8)
        assertFalse("No UTF-8 BOM allowed", raw.contains('\uFEFF'))
        val catalog = ContentRepository.parseAdhkarJson(raw)

        assertEquals(8, catalog.categories.size)
        assertTrue("At least 75 verified adhkar", catalog.items.size >= 75)
        assertEquals("All IDs unique", catalog.items.size, catalog.itemsById.size)

        catalog.categories.forEach { cat ->
            val items = catalog.itemsByCategory[cat.id].orEmpty()
            assertTrue("Category ${cat.id} must not be empty", items.isNotEmpty())
        }

        catalog.items.forEach { item ->
            assertTrue("Non-empty text for ${item.id}", item.text.isNotBlank())
            assertTrue("Non-empty source for ${item.id}", item.source.isNotBlank())
            assertTrue("Non-empty grade for ${item.id}", item.grade.isNotBlank())
            assertTrue("Valid audioUrl for ${item.id}", item.audioUrl.startsWith("https://"))
            assertTrue("Valid repeatCount for ${item.id}", item.repeatCount >= 1)
        }
    }

    @Test
    fun quranCatalogIsCompleteWithUthmaniAndTafsir() {
        val raw = assetFile("quran_wird.json").readText(Charsets.UTF_8)
        assertFalse("No UTF-8 BOM allowed", raw.contains('\uFEFF'))
        val catalog = ContentRepository.parseQuranJson(raw)

        assertEquals(9, catalog.sections.size)
        val totalAyahs = catalog.sections.sumOf { it.ayahs.size }
        assertEquals(171, totalAyahs)

        catalog.sections.forEach { sec ->
            assertTrue("Section ${sec.id} has ayahs", sec.ayahs.isNotEmpty())
            sec.ayahs.forEach { ayah ->
                assertTrue("Ayah text non-empty in ${sec.id}:${ayah.numberInSurah}", ayah.text.isNotBlank())
                assertTrue("Tafsir non-empty in ${sec.id}:${ayah.numberInSurah}", ayah.tafsir.isNotBlank())
            }
        }
    }
}
