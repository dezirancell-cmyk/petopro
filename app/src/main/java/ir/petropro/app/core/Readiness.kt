package ir.petropro.app.core

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * ثابت‌های صفحه‌ی آمادگی وب (renderReadinessPage در app_js.js):
 * READINESS_FIELDS (app_js.js:774) با همان آیکون و رنگ، FA_WEEKDAY_SHORT (app_js.js:808)
 * و برچسب‌های فارسی سیگنال‌های Deload (app_js.js — بنر deload در renderReadinessPage).
 */

/** یک فیلد ۱ تا ۵ در فرم آمادگی وب */
data class ReadinessField(
    val id: String,
    val label: String,
    /** نام آیکون Tabler 2.47 وب */
    val icon: String,
    /** رنگ هگز وب برای دکمه‌ی انتخاب‌شده‌ی این ردیف */
    val colorHex: String,
)

/** همان READINESS_FIELDS وب، به همان ترتیب نمایش */
val READINESS_FIELDS = listOf(
    ReadinessField("sleep_quality", "کیفیتِ خواب", "star", "#8b7cf6"),
    ReadinessField("energy", "انرژی", "bolt", "#37c98f"),
    ReadinessField("fatigue", "خستگی", "battery-2", "#ff9f43"),
    ReadinessField("stress", "استرس", "cloud-storm", "#ffc107"),
    ReadinessField("soreness", "کوفتگیِ عضلانی", "stretching", "#ff5c72"),
)

/**
 * حرف کوتاه روز هفته‌ی فارسی وب (FA_WEEKDAY_SHORT، بر اساس Date.getDay() که ۰=یکشنبه است).
 * ورودی تاریخ «yyyy-MM-dd» است؛ خروجی حرف همان روز.
 */
fun faWeekdayShort(date: String): String {
    return try {
        when (LocalDate.parse(date).dayOfWeek) {
            DayOfWeek.SUNDAY -> "ی"
            DayOfWeek.MONDAY -> "د"
            DayOfWeek.TUESDAY -> "س"
            DayOfWeek.WEDNESDAY -> "چ"
            DayOfWeek.THURSDAY -> "پ"
            DayOfWeek.FRIDAY -> "ج"
            DayOfWeek.SATURDAY -> "ش"
        }
    } catch (e: Exception) {
        ""
    }
}

/** برچسب‌های فارسی ۶ سیگنال Deload وب (SIGNAL_LABELS در renderReadinessPage) */
val DELOAD_SIGNAL_LABELS = mapOf(
    "declining_performance" to "افتِ عملکرد در چند حرکت",
    "rising_rpe" to "افزایشِ RPE در چند حرکت",
    "low_recovery" to "میانگینِ آمادگیِ پایین",
    "rising_fatigue" to "خستگیِ رو به افزایش",
    "declining_completion" to "کاهشِ تکمیلِ برنامه",
    "rising_training_load" to "افزایشِ حجمِ تمرین",
)
