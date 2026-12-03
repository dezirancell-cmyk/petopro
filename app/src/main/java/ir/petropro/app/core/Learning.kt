package ir.petropro.app.core

import kotlin.math.roundToLong

/**
 * یادگیریِ داده‌محور (مدیر) — RENDERERS.learning وب (app_js.js:1803) +
 * compute_learning_insights در app_py.py:1075: وضعیت داده (tier)، گردکردن مقدار
 * به نزدیک‌ترین گام، و اعتبارسنجی بازه (مثل سرور در /api/learning/apply).
 */

/** وضعیت داده‌ی یادگیری (LEARNING_SAMPLE_TIERS: ناکافی <۱۰، در حال جمع‌آوری ۱۰–۱۹، قابل‌اعتماد ≥۲۰). */
fun learningSampleTier(sampleSize: Int): String = when {
    sampleSize < 10 -> "insufficient"
    sampleSize <= 19 -> "gathering"
    else -> "reliable"
}

/** برچسب فارسی وضعیت داده (SAMPLE_TIER_LABELS_FA در app_py.py). */
fun learningTierLabel(tier: String): String = when (tier) {
    "gathering" -> "در حالِ جمع‌آوری"
    "reliable" -> "قابلِ‌اعتماد"
    else -> "داده‌ی ناکافی"
}

/**
 * گردکردن مقدار به نزدیک‌ترین گام از حداقل (مثل سرور در /api/learning/apply):
 * steps = round((value - min) / step)؛ value = min + steps * step.
 */
fun roundToStep(value: Double, min: Double, step: Double): Double {
    val steps = ((value - min) / step).roundToLong()
    return ((min + steps * step) * 10000.0).roundToLong() / 10000.0
}

/** اعتبارسنجی مقدار دستی (سرور: بین min تا max). */
fun isLearningValueValid(value: Double, min: Double, max: Double): Boolean = value in min..max

/**
 * نمایش عدد کیلوگرم مثل وب (عدد خام، رقم لاتین؛ 2.0 → «2» و 2.5 → «2.5»).
 * وب این مقادیر را به‌صورت عدد خام در HTML می‌نویسد، نه رقم فارسی.
 */
fun formatKg(value: Double): String {
    if (value.isNaN()) return "—"
    val rounded = ((value * 10000.0).roundToLong()) / 10000.0
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
}
