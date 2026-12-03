package ir.petropro.app.core

import kotlin.math.roundToInt

/**
 * مودال «ثبت ست» وب (openSetLogModal در app.js + estimateSetCalories):
 * وزنه / زمان ست / تکرار / کالریِ تخمینی / RPE (۱ تا ۱۰) / درد + توضیح.
 * همه‌ی فرمول‌ها و پیش‌فرض‌ها عین وب‌اند؛ نمونه‌ی زنده‌ی اسکرین‌شات وب:
 * حرکت کششی اصلاحی (بدون وزنه و تکرار، زمان ست ۳۰، استراحت ۲۰، RPE ۵، وزن بدن ۵۰)
 * → کالری 2.5.
 */

/** وزن بدنِ پیش‌فرض وقتی وزن واقعی کاربر هنوز در دسترس نیست (DEFAULT_BODYWEIGHT_KG در app.js) */
const val DEFAULT_BODYWEIGHT_KG = 70.0

/**
 * کالریِ تخمینیِ یک ست، عین estimateSetCalories در app.js:
 * - اگر تکرار و زمان ست هر دو صفر باشند → ۰.
 * - MET بر اساس RPE در بازه‌ی ۳٫۵ تا ۶٫۰ (RPE نامعتبر/خالی → ۵).
 * - بخش پایه: MET × ۳٫۵ × وزن بدن / ۲۰۰ × (زمان ست / ۶۰).
 * - بخش تکمیلی: بار مکانیکیِ جابه‌جاشده؛ حرکات بدون وزنه ≈ ۳۰٪ وزن بدن.
 * - ضریب تراکم از استراحتِ تجویزشده: هرچه استراحت کوتاه‌تر، تا ۳۰٪ بیشتر
 *   (فقط وقتی restSeconds داده شده باشد؛ استراحتِ ۹۰ ثانیه یا بیشتر → ضریب ۱).
 * - خروجی به یک رقم اعشار گرد می‌شود.
 */
fun estimateSetCalories(
    weightKg: Double?,
    repsDone: Int?,
    setTimeSec: Int?,
    rpe: Int?,
    restSeconds: Int?,
    bodyWeightKg: Double?,
): Double {
    val w = weightKg?.takeIf { !it.isNaN() }?.coerceAtLeast(0.0) ?: 0.0
    val reps = repsDone?.coerceAtLeast(0) ?: 0
    val time = setTimeSec?.coerceAtLeast(0) ?: 0
    val rpeVal = if (rpe != null && rpe > 0) rpe else 5
    val restSec = restSeconds?.coerceAtLeast(0)
    val bw = bodyWeightKg?.takeIf { !it.isNaN() && it > 0 } ?: DEFAULT_BODYWEIGHT_KG
    if (reps <= 0 && time <= 0) return 0.0
    val met = 3.5 + ((rpeVal - 1) / 9.0) * 2.5
    val baseKcal = met * 3.5 * bw / 200 * (time / 60.0)
    val effectiveWeight = if (w > 0) w else 0.3 * bw
    val loadKcal = (effectiveWeight / bw) * reps * 0.15 * bw / DEFAULT_BODYWEIGHT_KG
    val restFactor = if (restSec != null) {
        1 + maxOf(0.0, minOf(1.0, (90 - restSec) / 90.0)) * 0.3
    } else {
        1.0
    }
    val total = (baseKcal + loadKcal) * restFactor
    return maxOf(0.0, (total * 10).roundToInt() / 10.0)
}

/** نمایش کالری مثل مقدارِ ورودیِ وب: 2.5 می‌ماند «2.5»، عدد صحیح «3» می‌شود (نه «3.0»). */
fun formatCalories(kcal: Double): String = Formatters.weight((kcal * 10).roundToInt() / 10.0)

/** مقادیر پیش‌فرضِ مودال ثبت ست (openSetLogModal در app.js). */
data class SetLogDefaults(
    /** وزنه‌ی پیش‌فرض (کیلوگرم) */
    val weightKg: Double,
    /** زمان ستِ پیش‌فرض (ثانیه) */
    val setTimeSeconds: Int,
    /** تکرارِ پیش‌فرض (عدد اولِ تکرارِ تجویزشده؛ اگر نبود null) */
    val repsDone: Int?,
    /** RPE پیش‌فرض (۱ تا ۱۰) */
    val rpe: Int,
)

/**
 * پیش‌فرض‌های مودال، عین وب:
 * - وزنه: آخرین ستِ ثبت‌شده‌ی همین حرکت، وگرنه وزنه‌ی برنامه، وگرنه ۵.
 * - زمان ست: آخرین ستِ ثبت‌شده، وگرنه زمان ستِ برنامه، وگرنه ۶۰.
 * - تکرار: عدد اولِ تکرارِ آخرین ست (یا تکرارِ برنامه مثل «12-15» → ۱۲)؛ اگر عددی نبود خالی.
 * - RPE: RPE آخرین ست (بریده به ۱ تا ۱۰)، وگرنه ۵.
 * - درد همیشه خاموش شروع می‌شود (painDefault = 0 در وب).
 */
fun setLogDefaults(
    prevWeightKg: Double?,
    prevRepsDone: Int?,
    prevSetTimeSeconds: Int?,
    prevRpe: Int?,
    programWeightKg: Double?,
    programReps: String?,
    programSetTimeSeconds: Int?,
): SetLogDefaults = SetLogDefaults(
    weightKg = prevWeightKg ?: programWeightKg ?: 5.0,
    setTimeSeconds = prevSetTimeSeconds ?: programSetTimeSeconds ?: 60,
    repsDone = TimeUtils.firstInt(prevRepsDone?.toString() ?: programReps),
    rpe = prevRpe?.coerceIn(1, 10) ?: 5,
)

/** کسرِ پرشدنِ نوارِ ایستگاهی: (value-min)/(max-min)؛ مثل widthِ fill در وب. */
fun stationFillFraction(value: Int, min: Int, max: Int): Float =
    if (max > min) (value - min).toFloat() / (max - min) else 0f

/**
 * جای ایستگاهِ n روی نوار (کسر از چپ): (max-n)/(max-min)؛ عین left در وب
 * (n=1 راست‌ترین = ۱٫۰، n=max چپ‌ترین = ۰٫۰ — ورودیِ range وب dir=rtl است).
 */
fun stationLeftFraction(n: Int, min: Int, max: Int): Float =
    if (max > min) (max - n).toFloat() / (max - min) else 0f

/** مقدارِ ایستگاهی از روی نقطه‌ی لمس/کشیدن: کسر از چپ → نزدیک‌ترین پله، بریده به [min, max]. */
fun stationValueAt(fractionFromLeft: Float, min: Int, max: Int): Int =
    (max - fractionFromLeft * (max - min)).roundToInt().coerceIn(min, max)
