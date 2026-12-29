package com.alisalah.wird

import com.alisalah.wird.data.model.AsrMadhab
import com.alisalah.wird.data.model.CalculationMethod
import com.alisalah.wird.prayer.PrayerTimeCalculator
import com.alisalah.wird.prayer.QiblaCalculator
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerTimeCalculatorTest {

    @Test
    fun makkahWinterPrayerTimesAreOrderedAndAccurate() {
        // 2026-12-29 in Makkah (UTC+3)
        val times = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2026, 12, 29),
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneOffsetHours = 3.0,
            method = CalculationMethod.UMM_AL_QURA,
            asrMadhab = AsrMadhab.SHAFI
        )
        assertTrue("Fajr < Sunrise", times.fajrMinutes < times.sunriseMinutes)
        assertTrue("Sunrise < Dhuhr", times.sunriseMinutes < times.dhuhrMinutes)
        assertTrue("Dhuhr < Asr", times.dhuhrMinutes < times.asrMinutes)
        assertTrue("Asr < Maghrib", times.asrMinutes < times.maghribMinutes)
        assertTrue("Maghrib < Isha", times.maghribMinutes < times.ishaMinutes)

        // Expected Makkah Dec 29 ranges: Fajr ~05:35, Dhuhr ~12:23, Maghrib ~17:47, Isha = Maghrib + 90
        assertTrue("Fajr around 05:25-05:50, was ${times.fajrMinutes}", times.fajrMinutes in (5 * 60 + 25)..(5 * 60 + 50))
        assertTrue("Dhuhr around 12:15-12:32, was ${times.dhuhrMinutes}", times.dhuhrMinutes in (12 * 60 + 15)..(12 * 60 + 32))
        assertTrue("Maghrib around 17:35-17:58, was ${times.maghribMinutes}", times.maghribMinutes in (17 * 60 + 35)..(17 * 60 + 58))
        assertTrue("Umm al-Qura Isha = Maghrib + 90", times.ishaMinutes == times.maghribMinutes + 90)
    }

    @Test
    fun hanafiAsrIsLaterThanShafiAsr() {
        val date = LocalDate.of(2026, 6, 15)
        val shafi = PrayerTimeCalculator.calculate(date, 15.3694, 44.1910, 3.0, CalculationMethod.UMM_AL_QURA, AsrMadhab.SHAFI)
        val hanafi = PrayerTimeCalculator.calculate(date, 15.3694, 44.1910, 3.0, CalculationMethod.UMM_AL_QURA, AsrMadhab.HANAFI)
        assertTrue("Hanafi Asr should be later than Shafi Asr", hanafi.asrMinutes > shafi.asrMinutes + 25)
    }

    @Test
    fun qiblaBearingsMatchKnownGeography() {
        // Sana'a -> Kaaba is NNW (~326°)
        val sanaa = QiblaCalculator.bearingDegrees(15.3694, 44.1910)
        assertTrue("Sanaa Qibla ~326°, was $sanaa", sanaa in 320.0..332.0)

        // Cairo -> Kaaba is SE (~136°)
        val cairo = QiblaCalculator.bearingDegrees(30.0444, 31.2357)
        assertTrue("Cairo Qibla ~136°, was $cairo", cairo in 132.0..140.0)

        // Riyadh -> Kaaba is WSW (~244°)
        val riyadh = QiblaCalculator.bearingDegrees(24.7136, 46.6753)
        assertTrue("Riyadh Qibla ~244°, was $riyadh", riyadh in 240.0..248.0)
    }
}
