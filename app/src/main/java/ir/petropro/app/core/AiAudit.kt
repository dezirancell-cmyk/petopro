package ir.petropro.app.core

/**
 * «بازرسیِ AI Coach» (مدیر) — RENDERERS.ai_audit وب (app_js.js:1666) +
 * GET /api/ai-coach/audit در app_py.py:7222 (فقط مدیر؛ حداکثر ۵۰ ردیفِ اخیر،
 * مرتب‌شده بر اساس created_at نزولی). برچسب نوع تعامل و نمایش پاسخ.
 */

/** برچسب فارسی نوع تعامل (KIND_LABELS در RENDERERS.ai_audit)؛ نوع ناشناخته عین خودش برمی‌گردد. */
fun aiAuditKindLabel(kind: String): String = when (kind) {
    "chat" -> "چتِ ورزشکار"
    "recommendation" -> "توضیحِ پیشنهاد"
    "coach_mode" -> "دستیارِ مربی"
    else -> kind
}

/**
 * نمایش پاسخ مثل وب (a.response || '—'): پاسخِ خالی/‌null خط تیره می‌شود.
 * وب created_at را هم به‌صورت خام (رشته‌ی میلادی سرور) نشان می‌دهد.
 */
fun aiAuditResponseText(response: String?): String = if (response.isNullOrEmpty()) "—" else response
