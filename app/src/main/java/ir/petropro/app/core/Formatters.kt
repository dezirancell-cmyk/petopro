package ir.petropro.app.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    fun bytes(value: Long): String {
        if (value < 0) return "-"
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024
        return when {
            value >= gb -> String.format(Locale.US, "%.1f GB", value / gb)
            value >= mb -> String.format(Locale.US, "%.1f MB", value / mb)
            value >= kb -> String.format(Locale.US, "%.0f KB", value / kb)
            else -> "$value B"
        }
    }

    fun dateTime(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(millis))

    /** ارقام فارسی/عربی و جداکننده‌ی اعشار فارسی را به ارقام لاتین تبدیل می‌کند تا toDouble() کار کند */
    fun normalizeDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(
                when (ch) {
                    in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
                    in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
                    '\u066B', '\u066C', ',' -> '.'
                    else -> ch
                }
            )
        }
        return sb.toString().trim()
    }

    fun weight(value: Double?): String =
        if (value == null) "" else if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

    /** فقط برای نمایش: ارقام لاتین را فارسی می‌کند (مثل toLocaleString('fa-IR') در وب) */
    fun fa(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) sb.append(if (ch in '0'..'9') ('\u06F0' + (ch - '0')) else ch)
        return sb.toString()
    }

    fun faNum(value: Double, digits: Int = 0): String {
        val s = if (digits == 0) Math.round(value).toString() else String.format(Locale.US, "%.${digits}f", value).trimEnd('0').trimEnd('.')
        return fa(s)
    }

    /**
     * مثل toLocaleString('fa-IR') وب: گروه‌بندی هزارگان با ٬ و اعشار با ٫ + ارقام فارسی
     * (مثلاً 1892 → «۱٬۸۹۲»؛ در نمودار هفتگی، جدول عضلات و کاشی‌های هفته استفاده می‌شود)
     */
    fun faGrouped(value: Double): String {
        val s = if (value % 1.0 == 0.0) String.format(Locale.US, "%,d", value.toLong())
        else String.format(Locale.US, "%,.1f", value).trimEnd('0').trimEnd('.')
        val sb = StringBuilder(s.length)
        for (ch in s) {
            sb.append(
                when (ch) {
                    in '0'..'9' -> '\u06F0' + (ch - '0')
                    ',' -> '٬'
                    '.' -> '٫'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun faGrouped(value: Int): String = faGrouped(value.toDouble())

    /** تاریخ شمسی عددی بدون صفرِ اضافه، مثل toLocaleDateString('fa-IR') وب: «۱۴۰۵/۵/۲۶» (تاریخ رکوردها) */
    fun isoToJalaliNumeric(iso: String): String {
        val (y, m, d) = parseIsoDate(iso) ?: return fa(iso)
        val (jy, jm, jd) = Jalali.fromGregorian(y, m, d)
        return fa("$jy/$jm/$jd")
    }

    /** ماه/روز شمسی با صفر، مثل toLocaleDateString('fa-IR', {day:'2-digit', month:'2-digit'}) وب: «۰۵/۲۶» (کاشی هفته) */
    fun isoToJalaliShort(iso: String): String {
        val (y, m, d) = parseIsoDate(iso) ?: return fa(iso)
        val (_, jm, jd) = Jalali.fromGregorian(y, m, d)
        return fa(String.format(Locale.US, "%02d/%02d", jm, jd))
    }

    private fun parseIsoDate(iso: String): Triple<Int, Int, Int>? {
        val s = iso.replace('T', ' ').trim()
        val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})").find(s) ?: return null
        val (ys, ms, ds) = m.destructured
        return Triple(ys.toInt(), ms.toInt(), ds.toInt())
    }

    /** تاریخ+ساعتِ شمسی به وقت تهران با ارقام فارسی (برای زمان‌های ذخیره‌شده به‌صورت میلی‌ثانیه) */
    fun jalaliDateTime(millis: Long): String {
        val z = java.time.Instant.ofEpochMilli(millis).atZone(TimeUtils.TEHRAN)
        return fa(Jalali.format(z.year, z.monthValue, z.dayOfMonth) + " " + String.format(Locale.US, "%02d:%02d", z.hour, z.minute))
    }

    /**
     * رشته‌ی ISO سرور («2026-11-25T10:30:00» یا «2026-11-25 10:30:00») → تاریخ/ساعت شمسی فارسی.
     * utc=true برای ستون‌هایی که سرور به UTC ذخیره می‌کند (اعلان‌ها): به وقت تهران تبدیل می‌شود.
     */
    fun isoToJalali(iso: String, utc: Boolean = false): String {
        val s = iso.replace('T', ' ').trim()
        val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})(?: (\\d{2}):(\\d{2}))?").find(s) ?: return fa(iso)
        val (ys, ms, ds, hs, mins) = m.destructured
        var y = ys.toInt(); var mo = ms.toInt(); var d = ds.toInt()
        var time = if (hs.isNotEmpty()) "$hs:$mins" else null
        if (utc && hs.isNotEmpty()) {
            val z = java.time.LocalDateTime.of(y, mo, d, hs.toInt(), mins.toInt()).atZone(java.time.ZoneOffset.UTC)
                .withZoneSameInstant(TimeUtils.TEHRAN)
            y = z.year; mo = z.monthValue; d = z.dayOfMonth
            time = String.format(Locale.US, "%02d:%02d", z.hour, z.minute)
        }
        return fa(Jalali.format(y, mo, d) + (if (time != null) " $time" else ""))
    }
}
