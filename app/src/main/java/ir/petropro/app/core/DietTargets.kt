package ir.petropro.app.core

import kotlin.math.roundToInt

/** اهداف غذایی پیشنهادی (calcSuggestedTargets وب، app_js.js:2670) — فقط سمت کاربر، endpoint ندارد */
data class SuggestedTargets(
    val bmr: Int,
    val tdee: Int,
    val calories: Int,
    val protein: Int,
    val fat: Int,
    val carbs: Int,
)

val DIET_GOALS = listOf(
    "cut" to "کاهش وزن",
    "bulk" to "افزایش وزن / حجم‌گیری",
    "maintain" to "حفظ وزن",
    "recomp" to "ریکامپوزیشن",
)

private val ACTIVITY_MULT = mapOf(1 to 1.2, 2 to 1.375, 3 to 1.55, 4 to 1.725, 5 to 1.9)

/** برچسب‌های سطح فعالیت ۱ تا ۵ (همان برچسب‌های وب در فرم درخواست غذایی) */
val DIET_ACTIVITY_LABELS = listOf(
    "۱ - کم‌تحرک",
    "۲ - سبک (۱ تا ۲ روز ورزش)",
    "۳ - متوسط (۳ تا ۵ روز)",
    "۴ - سنگین (۶ تا ۷ روز)",
    "۵ - فوق‌سنگین (حرفه‌ای)",
)

/**
 * محاسبه‌ی خودکار اهداف ماکرو از وزن/قد/سن/جنسیت/فعالیت/هدف — عین فرمول وب:
 * BMR با Mifflin-St Jeor، TDEE با ضریب فعالیت، کف کالری در cut (زن ۱۴۰۰ / مرد ۱۶۰۰)،
 * ضریب تیروئید ۰٫۸۸، پروتئین ۱٫۸/۲٫۰/۱٫۰ گرم به‌ازای کیلو (سقف ۲٫۲)، چربی ۱٫۰/۰٫۹ (کف ۰٫۶)،
 * کربوهیدرات = باقی‌مانده‌ی کالری.
 */
fun calcSuggestedTargets(
    weightKg: Double,
    heightCm: Double,
    age: Int,
    gender: String,
    activity: Int,
    goal: String,
    isAthlete: Boolean,
    hypothyroid: Boolean,
    thyroidCoef: Double = 0.88,
): SuggestedTargets {
    val bmr = if (gender == "female") 10 * weightKg + 6.25 * heightCm - 5 * age - 161
    else 10 * weightKg + 6.25 * heightCm - 5 * age + 5
    val tdee = bmr * (ACTIVITY_MULT[activity] ?: 1.55)
    var calories = when (goal) {
        "cut" -> tdee - 400
        "bulk" -> tdee + 350
        else -> tdee
    }
    if (goal == "cut") {
        val floor = if (gender == "female") 1400.0 else 1600.0
        if (calories < floor) calories = floor
    }
    if (hypothyroid) calories *= thyroidCoef
    val proteinPerKg = when {
        goal == "bulk" -> 1.8
        goal == "cut" || isAthlete -> 2.0
        else -> 1.0
    }
    val protein = minOf(proteinPerKg * weightKg, 2.2 * weightKg)
    val fatPerKg = if (goal == "bulk") 1.0 else 0.9
    val fat = maxOf(fatPerKg * weightKg, 0.6 * weightKg)
    val carbs = maxOf(0.0, (calories - protein * 4 - fat * 9) / 4)
    return SuggestedTargets(
        bmr = bmr.roundToInt(),
        tdee = tdee.roundToInt(),
        calories = calories.roundToInt(),
        protein = protein.roundToInt(),
        fat = fat.roundToInt(),
        carbs = carbs.roundToInt(),
    )
}
