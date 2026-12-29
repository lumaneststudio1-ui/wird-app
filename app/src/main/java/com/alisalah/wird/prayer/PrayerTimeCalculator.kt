package com.alisalah.wird.prayer

import com.alisalah.wird.data.model.AsrMadhab
import com.alisalah.wird.data.model.CalculationMethod
import com.alisalah.wird.data.model.DayPrayerTimes
import com.alisalah.wird.data.model.PrayerName
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object PrayerTimeCalculator {

    data class NextPrayerInfo(
        val prayer: PrayerName,
        val targetMinutesOfDay: Int,
        val remainingMinutes: Int,
        val isTomorrow: Boolean
    )

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timeZoneOffsetHours: Double,
        method: CalculationMethod = CalculationMethod.UMM_AL_QURA,
        asrMadhab: AsrMadhab = AsrMadhab.SHAFI
    ): DayPrayerTimes {
        val baseJd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        var fajr = 5.0 / 24.0
        var sunrise = 6.0 / 24.0
        var dhuhr = 12.0 / 24.0
        var asr = 15.0 / 24.0
        var maghrib = 18.0 / 24.0
        var isha = 19.5 / 24.0

        // Two astronomical refinement passes for sub-minute accuracy
        repeat(2) {
            val fajrH = sunAngleTime(baseJd + fajr, latitude, -method.fajrAngle, isMorning = true)
            val sunriseH = sunAngleTime(baseJd + sunrise, latitude, -0.8333, isMorning = true)
            val dhuhrH = midDay(baseJd + dhuhr)
            val asrH = asrTime(baseJd + asr, latitude, asrMadhab.shadowFactor)
            val maghribH = sunAngleTime(baseJd + maghrib, latitude, -0.8333, isMorning = false)
            val ishaH = if (method.ishaAngle != null) {
                sunAngleTime(baseJd + isha, latitude, -method.ishaAngle, isMorning = false)
            } else {
                maghribH + (method.ishaMinutesAfterMaghrib ?: 90) / 60.0
            }

            fajr = fajrH / 24.0
            sunrise = sunriseH / 24.0
            dhuhr = dhuhrH / 24.0
            asr = asrH / 24.0
            maghrib = maghribH / 24.0
            isha = ishaH / 24.0
        }

        val shift = timeZoneOffsetHours - longitude / 15.0

        fun toMinutes(dayFraction: Double): Int {
            val hours = fixHour(dayFraction * 24.0 + shift)
            return (hours * 60.0).roundToInt().coerceIn(0, 1439)
        }

        val fajrMin = toMinutes(fajr)
        val sunriseMin = toMinutes(sunrise)
        val dhuhrMin = toMinutes(dhuhr)
        val asrMin = toMinutes(asr)
        val maghribMin = toMinutes(maghrib)
        val ishaMin = if (method.ishaAngle == null && method.ishaMinutesAfterMaghrib != null) {
            (maghribMin + method.ishaMinutesAfterMaghrib) % 1440
        } else {
            toMinutes(isha)
        }

        return DayPrayerTimes(
            fajrMinutes = fajrMin,
            sunriseMinutes = sunriseMin,
            dhuhrMinutes = dhuhrMin,
            asrMinutes = asrMin,
            maghribMinutes = maghribMin,
            ishaMinutes = ishaMin
        )
    }

    fun calculateForZone(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId = ZoneId.systemDefault(),
        method: CalculationMethod = CalculationMethod.UMM_AL_QURA,
        asrMadhab: AsrMadhab = AsrMadhab.SHAFI
    ): DayPrayerTimes {
        val offsetSeconds = zoneId.rules.getOffset(date.atTime(12, 0)).totalSeconds
        return calculate(
            date = date,
            latitude = latitude,
            longitude = longitude,
            timeZoneOffsetHours = offsetSeconds / 3600.0,
            method = method,
            asrMadhab = asrMadhab
        )
    }

    fun nextPrayer(times: DayPrayerTimes, now: LocalTime = LocalTime.now()): NextPrayerInfo {
        val nowMin = now.hour * 60 + now.minute
        val ordered = listOf(
            PrayerName.FAJR to times.fajrMinutes,
            PrayerName.DHUHR to times.dhuhrMinutes,
            PrayerName.ASR to times.asrMinutes,
            PrayerName.MAGHRIB to times.maghribMinutes,
            PrayerName.ISHA to times.ishaMinutes
        )
        for ((prayer, target) in ordered) {
            if (target > nowMin) {
                return NextPrayerInfo(
                    prayer = prayer,
                    targetMinutesOfDay = target,
                    remainingMinutes = target - nowMin,
                    isTomorrow = false
                )
            }
        }
        val rem = (1440 - nowMin) + times.fajrMinutes
        return NextPrayerInfo(
            prayer = PrayerName.FAJR,
            targetMinutesOfDay = times.fajrMinutes,
            remainingMinutes = rem,
            isTomorrow = true
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private data class SunPosition(val declinationDeg: Double, val equationOfTimeHours: Double)

    private fun sunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sind(g) + 0.020 * sind(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(atan2d(cosd(e) * sind(l), cosd(l)) / 15.0)
        var eqt = q / 15.0 - ra
        if (eqt > 12.0) eqt -= 24.0
        if (eqt < -12.0) eqt += 24.0
        val decl = asind(sind(e) * sind(l))
        return SunPosition(decl, eqt)
    }

    private fun midDay(jd: Double): Double {
        val eqt = sunPosition(jd).equationOfTimeHours
        return fixHour(12.0 - eqt)
    }

    private fun sunAngleTime(jd: Double, latitude: Double, altitudeDeg: Double, isMorning: Boolean): Double {
        val pos = sunPosition(jd)
        val noon = fixHour(12.0 - pos.equationOfTimeHours)
        val num = sind(altitudeDeg) - sind(latitude) * sind(pos.declinationDeg)
        val den = cosd(latitude) * cosd(pos.declinationDeg)
        val ratio = (if (abs(den) < 1e-9) 0.0 else num / den).coerceIn(-1.0, 1.0)
        val t = acosd(ratio) / 15.0
        return if (isMorning) noon - t else noon + t
    }

    private fun asrTime(jd: Double, latitude: Double, shadowFactor: Int): Double {
        val pos = sunPosition(jd)
        val altitudeDeg = atand(1.0 / (shadowFactor + tand(abs(latitude - pos.declinationDeg))))
        return sunAngleTime(jd, latitude, altitudeDeg, isMorning = false)
    }

    private fun fixAngle(a: Double): Double {
        var r = a % 360.0
        if (r < 0.0) r += 360.0
        return r
    }

    private fun fixHour(h: Double): Double {
        var r = h % 24.0
        if (r < 0.0) r += 24.0
        return r
    }

    private fun sind(d: Double) = sin(Math.toRadians(d))
    private fun cosd(d: Double) = cos(Math.toRadians(d))
    private fun tand(d: Double) = tan(Math.toRadians(d))
    private fun asind(x: Double) = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun acosd(x: Double) = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun atand(x: Double) = Math.toDegrees(atan(x))
    private fun atan2d(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
}
