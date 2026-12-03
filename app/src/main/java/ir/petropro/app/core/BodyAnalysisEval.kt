package ir.petropro.app.core

import androidx.compose.ui.graphics.Color

/**
 * منطق نمایش آنالیز بدن — کپی مستقیم از وب (app_js.js:8083-8345).
 * همه‌ی محاسبات (BMI، چربی Navy، BMR/TDEE، مسیر پیشنهادی) سمت سرور است؛
 * اینجا فقط ارزیابیِ نمایشیِ همان اعداد برای حلقه‌ها (Donut) و برچسب‌هاست.
 */

/** رنگ حلقه‌ها در وب: BA_RING_COLORS = {normal:'#3b82f6', high:'#ef4444', low:'#f5b301'} */
enum class BaStatus(val color: Color) {
    NORMAL(Color(0xFF3B82F6)),
    HIGH(Color(0xFFEF4444)),
    LOW(Color(0xFFF5B301)),
}

data class BaRing(
    val label: String,
    val valueText: String,
    val unit: String,
    /** درصد پر شدن حلقه (۰ تا ۱۰۰) */
    val pct: Float,
    val status: BaStatus,
    val statusLabel: String,
    val subText: String? = null,
)

private fun clampPct(v: Double): Float = v.coerceIn(0.0, 100.0).toFloat()

/** فرم‌های بدن وب: BA_BODY_TYPES — تصویر نمونه‌ی هر فرم در /static/body-types/{gender}/{file}.webp */
fun bodyTypeImagePath(gender: String?, bodyTypeId: String?): String? {
    if (bodyTypeId.isNullOrBlank()) return null
    val g = when {
        !gender.isNullOrBlank() -> gender
        bodyTypeId.startsWith("female_") -> "female"
        bodyTypeId.startsWith("male_") -> "male"
        else -> return null
    }
    val file = when (bodyTypeId.removePrefix("male_").removePrefix("female_")) {
        "lean" -> "lean"
        "fit" -> "fit"
        "average" -> "average"
        "slightly_high" -> "slightly-high"
        "high" -> "high"
        "very_high" -> "very-high"
        else -> return null
    }
    return "/static/body-types/$g/$file.webp"
}

fun bodyTypeLabel(bodyTypeId: String?): String? = when (bodyTypeId?.removePrefix("male_")?.removePrefix("female_")) {
    "lean" -> "لاغر"
    "fit" -> "فرم"
    "average" -> "متوسط"
    "slightly_high" -> "کمی بالا"
    "high" -> "بالا"
    "very_high" -> "خیلی بالا"
    else -> null
}

/** برچسب مسیر پیشنهادی: BA_PATH_LABELS (با همان ایموجی‌های وب) */
fun pathLabel(path: String?): String = when (path) {
    "fat_loss" -> "🔥 کاهش چربی (Fat Loss)"
    "muscle_gain" -> "💪 افزایش عضله (Muscle Gain)"
    "recomposition" -> "🔄 ریکامپوزیشن بدن"
    "maintenance" -> "⚖️ حفظ وضعیت فعلی"
    else -> path ?: "—"
}

/**
 * عکسِ نتیجه‌ی آنالیز وب (baAnalysisResultCore): اولویت با عکسی است که خودِ کاربر
 * آپلود کرده (photo_path)؛ اگر نباشد، تصویرِ نمونه‌ی فرمِ بدنِ انتخابی.
 */
fun baPhotoSource(photoPath: String?, gender: String?, bodyTypeId: String?): String? =
    photoPath?.takeIf { it.isNotBlank() } ?: bodyTypeImagePath(gender, bodyTypeId)

/** عدد لاتین وب برای حلقه‌ها (baRingTile مقدار را خام می‌گیرد): ۲ رقم اعشارِ بریده‌شده */
private fun rawNum(value: Double, digits: Int): String {
    val s = if (digits == 0) Math.round(value).toString()
    else String.format(java.util.Locale.US, "%.${digits}f", value).trimEnd('0').trimEnd('.')
    return s
}

fun evalBmi(bmi: Double?): BaRing? {
    if (bmi == null) return null
    val (status, label) = when {
        bmi < 18.5 -> BaStatus.LOW to "کمبود وزن"
        bmi < 25 -> BaStatus.NORMAL to "وزن نرمال"
        bmi < 30 -> BaStatus.HIGH to "اضافه‌وزن"
        else -> BaStatus.HIGH to "چاقی"
    }
    return BaRing("BMI (تیپ بدنی)", rawNum(bmi, 2), "", clampPct((bmi - 12) / (40 - 12) * 100), status, label)
}

fun evalBodyFat(bf: Double?, gender: String?): BaRing? {
    if (bf == null) return null
    val normalMin = if (gender == "female") 21.0 else 8.0
    val normalMax = if (gender == "female") 33.0 else 20.0
    val rangeMin = if (gender == "female") 10.0 else 3.0
    val rangeMax = if (gender == "female") 50.0 else 40.0
    val (status, label) = when {
        bf < normalMin -> BaStatus.LOW to "چربی کم"
        bf > normalMax -> BaStatus.HIGH to "چربی بالا"
        else -> BaStatus.NORMAL to "نرمال"
    }
    return BaRing("درصد چربی", rawNum(bf, 1), "%", clampPct((bf - rangeMin) / (rangeMax - rangeMin) * 100), status, label)
}

fun evalIdealWeight(weight: Double?, idealMin: Double?, idealMax: Double?): BaRing? {
    if (weight == null || idealMin == null || idealMax == null) return null
    val (status, label) = when {
        weight < idealMin -> BaStatus.LOW to "کمتر از ایده‌آل"
        weight > idealMax -> BaStatus.HIGH to "بیشتر از ایده‌آل"
        else -> BaStatus.NORMAL to "در محدوده‌ی ایده‌آل"
    }
    val span = maxOf((idealMax - idealMin) * 2, 6.0)
    val rangeMin = minOf(weight, idealMin) - span * 0.4
    val rangeMax = maxOf(weight, idealMax) + span * 0.4
    return BaRing(
        "وزن ایده‌آل", rawNum(weight, 1), "kg",
        clampPct((weight - rangeMin) / (rangeMax - rangeMin) * 100), status, label,
        "${rawNum(idealMin, 1)}–${rawNum(idealMax, 1)} kg",
    )
}

/** کالری و RMR ارزیابی «کم/زیاد» ندارند؛ همیشه آبی و صرفاً برای نمایش عدد. */
fun evalTdee(tdee: Double?): BaRing? {
    if (tdee == null) return null
    return BaRing("کالری روزانه", tdee.toInt().toString(), "kcal", clampPct((tdee - 1000) / (4000 - 1000) * 100), BaStatus.NORMAL, "نیاز روزانه (TDEE)")
}

fun evalRmr(bmr: Double?): BaRing? {
    if (bmr == null) return null
    return BaRing("RMR", bmr.toInt().toString(), "kcal", clampPct((bmr - 800) / (2800 - 800) * 100), BaStatus.NORMAL, "متابولیسم پایه")
}

/** سطوح فعالیت آنالیز بدن (ACTIVITY_LEVELS سرور) */
val BA_ACTIVITY_LEVELS: List<Pair<String, String>> = listOf(
    "sedentary" to "کم‌تحرک",
    "light" to "فعالیت سبک",
    "moderate" to "فعالیت متوسط",
    "active" to "فعالیت زیاد",
    "very_active" to "فعالیت خیلی زیاد",
)

/** انواع هدف آنالیز بدن (GOAL_TYPES سرور) */
val BA_GOAL_TYPES: List<Pair<String, String>> = listOf(
    "lose_fat" to "کاهش چربی",
    "build_muscle" to "افزایش عضله",
    "recomposition" to "ریکامپوزیشن (کاهش چربی + حفظ/افزایش عضله)",
    "maintain" to "حفظ وضعیت فعلی",
)

/** روش محاسبه‌ی درصد چربی (ba_row_to_dict) */
fun bodyFatMethodLabel(method: String?): String = when (method) {
    "navy" -> "روش نیروی دریایی آمریکا (اندازه‌گیری)"
    "body_image_estimate" -> "تخمین از روی فرم بدن"
    else -> "—"
}
