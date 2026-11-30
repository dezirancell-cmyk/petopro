package ir.petropro.app.domain

/** برچسب فارسی نوع و سبدِ پیشنهادهای هوشمند (کلیدها مطابق api_recommendations_pending در سرور) */
object RecLabels {
    fun type(type: String): String = when (type) {
        "increase_weight" -> "افزایش وزنه"
        "maintain" -> "حفظ وزنه"
        "maintain_or_reduce" -> "حفظ یا کاهش وزنه"
        "reduce_intensity_recovery" -> "کاهش شدت (ریکاوری پایین)"
        "review_required", "coach_review" -> "نیازمند بررسی"
        else -> type
    }

    fun bucket(bucket: String): String = when (bucket) {
        "ready" -> "آماده‌ی افزایش"
        "maintain" -> "حفظ"
        "recovery_low" -> "ریکاوری پایین"
        "need_review" -> "نیازمند بررسی"
        else -> bucket
    }
}
