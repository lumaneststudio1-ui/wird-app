package com.alisalah.wird.data.model

data class DhikrCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val recommendedTime: String
)

data class DhikrItem(
    val id: String,
    val categoryId: String,
    val order: Int,
    val title: String,
    val bismillah: String,
    val text: String,
    val repeatCount: Int,
    val isQuran: Boolean,
    val source: String,
    val grade: String,
    val virtue: String,
    val audioUrl: String = ""
)

data class AdhkarCatalog(
    val version: Int,
    val methodology: String,
    val categories: List<DhikrCategory>,
    val items: List<DhikrItem>
) {
    val itemsById: Map<String, DhikrItem> = items.associateBy { it.id }
    val itemsByCategory: Map<String, List<DhikrItem>> =
        items.groupBy { it.categoryId }.mapValues { (_, list) -> list.sortedBy { it.order } }
    val categoriesById: Map<String, DhikrCategory> = categories.associateBy { it.id }
}

data class QuranAyah(
    val numberInSurah: Int,
    val text: String,
    val tafsir: String
)

data class QuranSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val surahNumber: Int,
    val fromAyah: Int,
    val toAyah: Int,
    val showBismillahHeader: Boolean,
    val virtue: String,
    val source: String,
    val grade: String,
    val timing: String,
    val ayahs: List<QuranAyah>
)

data class QuranCatalog(
    val version: Int,
    val source: String,
    val sections: List<QuranSection>
) {
    val sectionsById: Map<String, QuranSection> = sections.associateBy { it.id }
}

enum class WirdPalette(val key: String, val arabicName: String, val subtitle: String) {
    SAKINA("sakina", "سكينة", "زمردي هادئ مع ورق كريمي وفحمي ناعم"),
    MIDAD("midad", "مِداد", "حبر وورق فاخر بلمسة ذهبية خفيفة"),
    SAHAR("sahar", "سَحر", "أزرق ليلي هادئ مع درجات رملية دافئة");

    companion object {
        fun fromKey(key: String?): WirdPalette = entries.firstOrNull { it.key == key } ?: SAKINA
    }
}

enum class WirdThemeMode(val key: String, val arabicName: String) {
    SYSTEM("system", "تلقائي"),
    LIGHT("light", "فاتح"),
    DARK("dark", "داكن");

    companion object {
        fun fromKey(key: String?): WirdThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class ReciterOption(
    val id: String,
    val arabicName: String,
    val folder: String
) {
    ALAFASY("alafasy", "مشاري راشد العفاسي", "Alafasy_64kbps"),
    HUSARY("husary", "محمود خليل الحصري", "Husary_64kbps");

    fun ayahAudioUrl(surahNumber: Int, ayahNumber: Int): String {
        val s = surahNumber.toString().padStart(3, '0')
        val a = ayahNumber.toString().padStart(3, '0')
        return "https://everyayah.com/data/$folder/$s$a.mp3"
    }

    companion object {
        fun fromId(id: String?): ReciterOption = entries.firstOrNull { it.id == id } ?: ALAFASY
    }
}

enum class PrayerName(val key: String, val arabicName: String) {
    FAJR("fajr", "الفجر"),
    SUNRISE("sunrise", "الشروق"),
    DHUHR("dhuhr", "الظهر"),
    ASR("asr", "العصر"),
    MAGHRIB("maghrib", "المغرب"),
    ISHA("isha", "العشاء")
}

enum class CalculationMethod(
    val key: String,
    val arabicName: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int?
) {
    UMM_AL_QURA("umm_al_qura", "أم القرى (مكة المكرمة)", 18.5, null, 90),
    MWL("mwl", "رابطة العالم الإسلامي", 18.0, 17.0, null),
    EGYPT("egypt", "الهيئة المصرية للمساحة", 19.5, 17.5, null),
    KARACHI("karachi", "جامعة كراتشي", 18.0, 18.0, null),
    ISNA("isna", "الجمعية الإسلامية (ISNA)", 15.0, 15.0, null);

    companion object {
        fun fromKey(key: String?): CalculationMethod =
            entries.firstOrNull { it.key == key } ?: UMM_AL_QURA
    }
}

enum class AsrMadhab(val key: String, val arabicName: String, val shadowFactor: Int) {
    SHAFI("shafi", "الجمهور (الشافعي والمالكي والحنبلي)", 1),
    HANAFI("hanafi", "الحنفي", 2);

    companion object {
        fun fromKey(key: String?): AsrMadhab = entries.firstOrNull { it.key == key } ?: SHAFI
    }
}

data class CityLocation(
    val nameAr: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double
)

data class DayPrayerTimes(
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
) {
    fun minutesFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> fajrMinutes
        PrayerName.SUNRISE -> sunriseMinutes
        PrayerName.DHUHR -> dhuhrMinutes
        PrayerName.ASR -> asrMinutes
        PrayerName.MAGHRIB -> maghribMinutes
        PrayerName.ISHA -> ishaMinutes
    }
}
