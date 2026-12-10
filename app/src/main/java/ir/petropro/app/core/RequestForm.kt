package ir.petropro.app.core

import kotlin.math.round

/**
 * منطق خالص فرم «درخواست برنامه» وب (RENDERERS.request در app_js.js:8957):
 * مقادیر پیش‌فرض، نگاشت‌های سطح فعالیت/هدف برای محاسبه‌ی آنالیز بدن،
 * رفتار انحصاری «بدون محدودیت» در گروه محدودیت‌ها، و قدم‌زننده‌ی عددی
 * (reqNumStep در app_js.js:8015).
 */

/** مقادیر پیش‌فرض فیلدهای فرم وب (همان valueهای اولیه‌ی inputهای HTML). */
const val REQ_DEFAULT_AGE = 25
const val REQ_DEFAULT_HEIGHT = 170.0
const val REQ_DEFAULT_WEIGHT = 65.0
const val REQ_DEFAULT_GENDER = "female"
const val REQ_DEFAULT_DAYS = 3
val REQ_DEFAULT_EQUIPMENT: Set<String> = setOf("full_gym")
const val REQ_DEFAULT_WAIST = 80.0
const val REQ_DEFAULT_NECK = 38.0
const val REQ_DEFAULT_HIP = 95.0

/**
 * گزینه‌های «فرم بدن» وب (همان فهرست BA_BODY_TYPES): سه‌تایی (کلیدِ شناسه، نام فایل، برچسب)؛
 * شناسه‌ی سرور خط زیر دارد (‏male_slightly_high‏) ولی نام فایل وب خط تیره دارد (‏slightly-high.webp‏).
 */
val REQ_BODY_TYPES = listOf(
    Triple("lean", "lean", "لاغر"), Triple("fit", "fit", "فرم"), Triple("average", "average", "متوسط"),
    Triple("slightly_high", "slightly-high", "کمی بالا"), Triple("high", "high", "بالا"), Triple("very_high", "very-high", "خیلی بالا"),
)

/**
 * نگاشت سطح فعالیت فرم (۱ تا ۵) به activity_level سرور برای محاسبه‌ی آنالیز بدن
 * (activityMap در app_js.js:9440؛ مقدار نامعتبر → 'sedentary').
 */
fun reqActivityLevel(activity: String): String = when (activity) {
    "1" -> "sedentary"
    "2" -> "light"
    "3" -> "moderate"
    "4" -> "active"
    "5" -> "very_active"
    else -> "sedentary"
}

/**
 * نگاشت هدف تغذیه‌ای فرم به goal_type سرور برای محاسبه‌ی آنالیز بدن
 * (goalMap در app_js.js:9441؛ مقدار نامعتبر → 'maintain').
 */
fun reqGoalType(dietGoal: String): String = when (dietGoal) {
    "cut" -> "lose_fat"
    "bulk" -> "build_muscle"
    "maintain" -> "maintain"
    "recomp" -> "recomposition"
    else -> "maintain"
}

/**
 * رفتار گروه محدودیت‌ها وب (reqWireCheckGroup با exclusiveValue='none'):
 * انتخاب «بدون محدودیت» بقیه را پاک می‌کند؛ انتخاب هر مورد دیگر «بدون محدودیت»
 * را برمی‌دارد؛ برداشتن تیک فقط همان مورد را حذف می‌کند.
 */
fun reqLimitationsToggle(current: Set<String>, toggled: String): Set<String> {
    if (current.contains(toggled)) return current - toggled
    return if (toggled == "none") setOf("none") else (current - "none") + toggled
}

/**
 * قدم‌زننده‌ی عددی وب (reqNumStep در app_js.js:8015): مقدار نامعتبر → ‏0 + dir*step؛
 * محدود به [min, max] و گرد به ۲ رقم اعشار.
 */
fun reqStepperNext(current: Double?, dir: Int, step: Double, min: Double, max: Double): Double {
    val raw = if (current == null) 0.0 + dir * step else current + dir * step
    val clamped = minOf(max, maxOf(min, raw))
    return round(clamped * 100.0) / 100.0
}


/** عکسِ reqActivityLevel برای پرکردن فرم از آنالیز قبلی (_reqActivityReverse وب) */
fun reqActivityReverse(level: String?): String = when (level) {
    "sedentary" -> "1"; "light" -> "2"; "moderate" -> "3"; "active" -> "4"; "very_active" -> "5"; else -> ""
}

/** عکسِ reqGoalType (_reqGoalReverse وب) */
fun reqGoalReverse(goal: String?): String = when (goal) {
    "lose_fat" -> "cut"; "build_muscle" -> "bulk"; "maintain" -> "maintain"; "recomposition" -> "recomp"; else -> ""
}
