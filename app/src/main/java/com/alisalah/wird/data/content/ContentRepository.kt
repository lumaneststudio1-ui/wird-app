package com.alisalah.wird.data.content

import android.content.Context
import com.alisalah.wird.data.model.AdhkarCatalog
import com.alisalah.wird.data.model.DhikrCategory
import com.alisalah.wird.data.model.DhikrItem
import com.alisalah.wird.data.model.QuranAyah
import com.alisalah.wird.data.model.QuranCatalog
import com.alisalah.wird.data.model.QuranSection
import org.json.JSONObject

class ContentRepository(private val context: Context) {

    @Volatile
    private var cachedAdhkar: AdhkarCatalog? = null

    @Volatile
    private var cachedQuran: QuranCatalog? = null

    fun getAdhkarCatalog(): AdhkarCatalog {
        return cachedAdhkar ?: synchronized(this) {
            cachedAdhkar ?: parseAdhkarJson(
                context.assets.open("adhkar_wird.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            ).also { cachedAdhkar = it }
        }
    }

    fun getQuranCatalog(): QuranCatalog {
        return cachedQuran ?: synchronized(this) {
            cachedQuran ?: parseQuranJson(
                context.assets.open("quran_wird.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            ).also { cachedQuran = it }
        }
    }

    companion object {
        fun parseAdhkarJson(raw: String): AdhkarCatalog {
            val root = JSONObject(raw)
            val version = root.optInt("version", 1)
            val methodology = root.optString("methodology", "")

            val catsArray = root.getJSONArray("categories")
            val categories = buildList(catsArray.length()) {
                for (i in 0 until catsArray.length()) {
                    val obj = catsArray.getJSONObject(i)
                    add(
                        DhikrCategory(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            subtitle = obj.optString("subtitle", ""),
                            icon = obj.optString("icon", "wb_sunny"),
                            recommendedTime = obj.optString("recommendedTime", "")
                        )
                    )
                }
            }

            val itemsArray = root.getJSONArray("items")
            val items = buildList(itemsArray.length()) {
                for (i in 0 until itemsArray.length()) {
                    val obj = itemsArray.getJSONObject(i)
                    add(
                        DhikrItem(
                            id = obj.getString("id"),
                            categoryId = obj.getString("categoryId"),
                            order = obj.optInt("order", i + 1),
                            title = obj.getString("title"),
                            bismillah = obj.optString("bismillah", ""),
                            text = obj.getString("text"),
                            repeatCount = obj.optInt("repeatCount", 1).coerceAtLeast(1),
                            isQuran = obj.optBoolean("isQuran", false),
                            source = obj.optString("source", ""),
                            grade = obj.optString("grade", ""),
                            virtue = obj.optString("virtue", ""),
                            audioUrl = obj.optString("audioUrl", "")
                        )
                    )
                }
            }

            return AdhkarCatalog(version, methodology, categories, items)
        }

        fun parseQuranJson(raw: String): QuranCatalog {
            val root = JSONObject(raw)
            val version = root.optInt("version", 1)
            val source = root.optString("source", "")
            val sectionsArray = root.getJSONArray("sections")
            val sections = buildList(sectionsArray.length()) {
                for (i in 0 until sectionsArray.length()) {
                    val obj = sectionsArray.getJSONObject(i)
                    val ayahsArr = obj.getJSONArray("ayahs")
                    val ayahs = buildList(ayahsArr.length()) {
                        for (j in 0 until ayahsArr.length()) {
                            val a = ayahsArr.getJSONObject(j)
                            add(
                                QuranAyah(
                                    numberInSurah = a.getInt("numberInSurah"),
                                    text = a.getString("text"),
                                    tafsir = a.optString("tafsir", "")
                                )
                            )
                        }
                    }
                    add(
                        QuranSection(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            subtitle = obj.optString("subtitle", ""),
                            surahNumber = obj.getInt("surahNumber"),
                            fromAyah = obj.getInt("fromAyah"),
                            toAyah = obj.getInt("toAyah"),
                            showBismillahHeader = obj.optBoolean("showBismillahHeader", false),
                            virtue = obj.optString("virtue", ""),
                            source = obj.optString("source", ""),
                            grade = obj.optString("grade", ""),
                            timing = obj.optString("timing", ""),
                            ayahs = ayahs
                        )
                    )
                }
            }
            return QuranCatalog(version, source, sections)
        }
    }
}
