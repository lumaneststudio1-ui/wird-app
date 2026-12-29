package com.alisalah.wird.data.content

import com.alisalah.wird.data.model.CityLocation
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object CityDirectory {
    val cities: List<CityLocation> = listOf(
        // الحرمين والسعودية
        CityLocation("مكة المكرمة", "السعودية", 21.4225, 39.8262),
        CityLocation("المدينة المنورة", "السعودية", 24.4672, 39.6112),
        CityLocation("الرياض", "السعودية", 24.7136, 46.6753),
        CityLocation("جدة", "السعودية", 21.4858, 39.1925),
        CityLocation("الدمام", "السعودية", 26.4207, 50.0888),
        CityLocation("أبها", "السعودية", 18.2164, 42.5053),
        // اليمن
        CityLocation("صنعاء", "اليمن", 15.3694, 44.1910),
        CityLocation("عدن", "اليمن", 12.7855, 45.0187),
        CityLocation("تعز", "اليمن", 13.5795, 44.0209),
        CityLocation("إب", "اليمن", 13.9667, 44.1667),
        CityLocation("الحديدة", "اليمن", 14.7978, 42.9545),
        CityLocation("المكلا", "اليمن", 14.5425, 49.1242),
        CityLocation("ذمار", "اليمن", 14.5426, 44.4051),
        // مصر والشام والعراق والخليج
        CityLocation("القاهرة", "مصر", 30.0444, 31.2357),
        CityLocation("الإسكندرية", "مصر", 31.2001, 29.9187),
        CityLocation("القدس", "فلسطين", 31.7683, 35.2137),
        CityLocation("غزة", "فلسطين", 31.5017, 34.4668),
        CityLocation("عمّان", "الأردن", 31.9454, 35.9284),
        CityLocation("دمشق", "سوريا", 33.5138, 36.2765),
        CityLocation("حلب", "سوريا", 36.2021, 37.1343),
        CityLocation("بيروت", "لبنان", 33.8938, 35.5018),
        CityLocation("بغداد", "العراق", 33.3152, 44.3661),
        CityLocation("البصرة", "العراق", 30.5085, 47.7804),
        CityLocation("الكويت", "الكويت", 29.3759, 47.9774),
        CityLocation("الدوحة", "قطر", 25.2854, 51.5310),
        CityLocation("المنامة", "البحرين", 26.2285, 50.5860),
        CityLocation("أبوظبي", "الإمارات", 24.4539, 54.3773),
        CityLocation("دبي", "الإمارات", 25.2048, 55.2708),
        CityLocation("مسقط", "عُمان", 23.5880, 58.3829),
        // المغرب العربي والسودان
        CityLocation("الخرطوم", "السودان", 15.5007, 32.5599),
        CityLocation("طرابلس", "ليبيا", 32.8872, 13.1913),
        CityLocation("تونس", "تونس", 36.8065, 10.1815),
        CityLocation("الجزائر", "الجزائر", 36.7538, 3.0588),
        CityLocation("الرباط", "المغرب", 34.0209, -6.8416),
        CityLocation("الدار البيضاء", "المغرب", 33.5731, -7.5898),
        CityLocation("نواكشوط", "موريتانيا", 18.0735, -15.9582),
        // مدن عالمية
        CityLocation("إسطنبول", "تركيا", 41.0082, 28.9784),
        CityLocation("كوالالمبور", "ماليزيا", 3.1390, 101.6869),
        CityLocation("جاكرتا", "إندونيسيا", -6.2088, 106.8456),
        CityLocation("لندن", "المملكة المتحدة", 51.5074, -0.1278),
        CityLocation("باريس", "فرنسا", 48.8566, 2.3522),
        CityLocation("برلين", "ألمانيا", 52.5200, 13.4050),
        CityLocation("نيويورك", "الولايات المتحدة", 40.7128, -74.0060),
        CityLocation("تورونتو", "كندا", 43.6532, -79.3832)
    )

    fun nearestCity(latitude: Double, longitude: Double): CityLocation {
        return cities.minBy { city -> haversineKm(latitude, longitude, city.latitude, city.longitude) }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
