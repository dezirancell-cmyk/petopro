package ir.petropro.app.core

import ir.petropro.app.network.AiHistoryItem

/**
 * «دستیارِ هوشمندِ مربی» (مربی/مدیر) — RENDERERS.ai_coach_assistant وب (app_js.js:1609) +
 * POST /api/ai-coach/coach-chat و GET /api/ai-coach/coach-history در app_py.py:7165/7209.
 * همان زبانِ بصریِ چتِ ورزشکار (RENDERERS.ai_coach در app_js.js:1537) ولی رویِ خلاصه‌ی
 * چندورزشکاری و Endpointِ جدا (build_coach_ai_context، نه build_athlete_ai_context)؛
 * تاریخچه در جدولِ جدا (ai_coach_coach_interactions) ذخیره می‌شود و فقط ۲۰ ردیفِ اخیر
 * برمی‌گردد. سوال‌های پیشنهادی، متنِ در حالِ بررسی و حالتِ خالی عین وب‌اند.
 */

/** حداکثر طول سوال (maxlength="500" ورودی وب؛ سرور هم >۵۰۰ را رد می‌کند). */
const val COACH_ASSISTANT_MAX_QUESTION_LENGTH = 500

/** سوال‌های پیشنهادی وب (AI_COACH_COACH_SUGGESTED_PROMPTS در app_js.js:1605). */
val COACH_ASSISTANT_SUGGESTED_PROMPTS: List<String> = listOf(
    "کدام ورزشکاران این هفته نیاز به بررسی دارند؟",
    "وضعیتِ کلیِ آمادگیِ ورزشکارانم چطور است؟",
    "کدام ورزشکاران درد گزارش کرده‌اند؟",
)

/** سلب مسئولیتِ وب (AI_COACH_DISCLAIMER در app_js.js:1535) — در هر دو چتِ AI یکی است. */
const val COACH_ASSISTANT_DISCLAIMER =
    "پاسخ‌ها با هوشِ مصنوعی و فقط بر اساسِ داده‌های ثبت‌شده‌ی خودت تولید می‌شوند و جایگزینِ نظرِ مربی یا پزشک نیستند."

/** متنِ حبابِ در حالِ انتظار وب (به‌جای «در حال فکرکردن…» در چتِ ورزشکار). */
const val COACH_ASSISTANT_PENDING_TEXT = "در حال بررسیِ ورزشکاران…"

/** حالتِ خالیِ تاریخچه وب (renderMessages وقتی history خالی است). */
const val COACH_ASSISTANT_EMPTY_TEXT = "هنوز گفتگویی نداشتی."

/**
 * اعتبارسنجی سوال مثل وب + سرور: وب سوالِ خالی (trim‌شده) را اصلاً نمی‌فرستد
 * (sendQuestion با q خالی برمی‌گردد) و سرور «سوال نمی‌تواند خالی باشد» / بیش از ۵۰۰ نویسه را رد می‌کند.
 */
fun isCoachAssistantQuestionValid(question: String): Boolean {
    val q = question.trim()
    return q.isNotEmpty() && q.length <= COACH_ASSISTANT_MAX_QUESTION_LENGTH
}

/**
 * افزودنِ پرسش و پاسخِ تازه به تاریخچه (وب حبابِ در حالِ انتظار را با پاسخِ سرور جایگزین می‌کند؛
 * در اندروید همان جفت به انتهای فهرست اضافه می‌شود).
 */
fun coachAssistantAppendAnswer(
    history: List<AiHistoryItem>,
    question: String,
    answer: String,
): List<AiHistoryItem> = history + AiHistoryItem(question = question, response = answer, createdAt = "")
