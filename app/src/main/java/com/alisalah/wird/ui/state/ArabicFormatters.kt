package com.alisalah.wird.ui.state

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField

object ArabicFormatters {

    private val HIJRI_MONTHS = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val GREGORIAN_MONTHS = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun todayDateKey(date: LocalDate = LocalDate.now()): String {
        return date.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    fun dayNameAr(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.SATURDAY -> "السبت"
        DayOfWeek.SUNDAY -> "الأحد"
        DayOfWeek.MONDAY -> "الإثنين"
        DayOfWeek.TUESDAY -> "الثلاثاء"
        DayOfWeek.WEDNESDAY -> "الأربعاء"
        DayOfWeek.THURSDAY -> "الخميس"
        DayOfWeek.FRIDAY -> "الجمعة"
    }

    fun formatHijriDate(date: LocalDate = LocalDate.now()): String {
        return try {
            val hijri = HijrahDate.from(date)
            val d = hijri.get(ChronoField.DAY_OF_MONTH)
            val m = (hijri.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
            val y = hijri.get(ChronoField.YEAR_OF_ERA)
            "${toArabicDigits(d)} ${HIJRI_MONTHS[m]} ${toArabicDigits(y)} هـ"
        } catch (_: Throwable) {
            formatGregorianDate(date)
        }
    }

    fun formatGregorianDate(date: LocalDate = LocalDate.now()): String {
        val m = (date.monthValue - 1).coerceIn(0, 11)
        return "${dayNameAr(date.dayOfWeek)}، ${toArabicDigits(date.dayOfMonth)} ${GREGORIAN_MONTHS[m]}"
    }

    fun formatShortDate(dateKey: String): String {
        return try {
            val d = LocalDate.parse(dateKey)
            val m = (d.monthValue - 1).coerceIn(0, 11)
            "${dayNameAr(d.dayOfWeek)} ${toArabicDigits(d.dayOfMonth)} ${GREGORIAN_MONTHS[m]}"
        } catch (_: Throwable) {
            dateKey
        }
    }

    fun formatMinutes12h(minutesOfDay: Int): String {
        val safe = ((minutesOfDay % 1440) + 1440) % 1440
        val h24 = safe / 60
        val min = safe % 60
        val period = if (h24 < 12) "ص" else "م"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "${toArabicDigits(h12)}:${toArabicDigits(min.toString().padStart(2, '0'))} $period"
    }

    fun formatHourMinute(hour: Int, minute: Int): String = formatMinutes12h(hour * 60 + minute)

    fun formatRemainingDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(1)
        val h = safe / 60
        val m = safe % 60
        return when {
            h == 0 -> "بعد ${toArabicDigits(m)} دقيقة"
            m == 0 -> "بعد ${hoursLabel(h)}"
            else -> "بعد ${hoursLabel(h)} و${toArabicDigits(m)} د"
        }
    }

    private fun hoursLabel(h: Int): String = when (h) {
        1 -> "ساعة"
        2 -> "ساعتين"
        in 3..10 -> "${toArabicDigits(h)} ساعات"
        else -> "${toArabicDigits(h)} ساعة"
    }

    fun toArabicDigits(value: Int): String = toArabicDigits(value.toString())
    fun toArabicDigits(value: Long): String = toArabicDigits(value.toString())

    fun toArabicDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(
                when (ch) {
                    '0' -> '٠'
                    '1' -> '١'
                    '2' -> '٢'
                    '3' -> '٣'
                    '4' -> '٤'
                    '5' -> '٥'
                    '6' -> '٦'
                    '7' -> '٧'
                    '8' -> '٨'
                    '9' -> '٩'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "٠ م.ب"
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb < 0.1) {
            "${toArabicDigits((bytes / 1024L).coerceAtLeast(1L))} ك.ب"
        } else {
            val formatted = String.format(java.util.Locale.US, "%.1f", mb)
            "${toArabicDigits(formatted)} م.ب"
        }
    }

    fun recommendedCategoryId(now: LocalTime = LocalTime.now()): String {
        val min = now.hour * 60 + now.minute
        return when {
            min in (3 * 60 + 30) until (14 * 60 + 45) -> "morning"
            min in (14 * 60 + 45) until (20 * 60 + 30) -> "evening"
            else -> "sleep"
        }
    }

    fun timeGreeting(now: LocalTime = LocalTime.now()): Pair<String, String> {
        val h = now.hour
        return when {
            h in 4..11 -> "صباح السكينة" to "ابدأ يومك بذكر الله وطمأنينة القلب"
            h in 12..16 -> "طاب يومك بالذكر" to "دقائق هادئة تملأ قلبك بركة وسلاماً"
            h in 17..20 -> "مساء الطمأنينة" to "حصّن مسائك بأذكار المساء والتسبيح"
            else -> "ليلة هانئة بذكر الله" to "اختم يومك بأذكار النوم وآية الكرسي"
        }
    }
}
