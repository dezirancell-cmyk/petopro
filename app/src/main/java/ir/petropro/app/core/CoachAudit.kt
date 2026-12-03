package ir.petropro.app.core

import ir.petropro.app.network.DietRequestDto
import ir.petropro.app.network.LibraryDto
import ir.petropro.app.network.ProgramDto
import ir.petropro.app.network.ProgramProgressDto
import ir.petropro.app.network.ProgramRequestDto
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * مدل خالصِ حسابرسیِ پنلِ مربی (۰٫۱۳٫۲۹) — برگرفته از کد وب v513:
 * - شماره‌ی هفته‌ی برنامه‌ها (loadProgramsFor در app_js.js:6728): قدیمی‌ترین = هفته‌ی ۱.
 * - درصدِ تکمیلِ هر برنامه از GET /api/progress (programs_progress).
 * - کارتِ درخواست‌های برنامه/غذایی (loadProgramRequestsPanel در app_js.js:5878 و
 *   loadDietRequestsPanel در app_js.js:2825) + خلاصه‌ی متنیِ درخواست
 *   (programRequestSummaryText در app_js.js:6838).
 * - ردیف‌های آسیب‌دیدگی (RENDERERS.injuries در app_js.js:4741) و تاریخچه‌ی آنالیز
 *   (RENDERERS.bodyAnalysis در app_js.js:8418).
 * - پیشنهادهای هوشمند (RENDERERS.recommendations در app_js.js:1686): دلیلِ هر پیشنهاد
 *   در پاسخِ سرور یک آرایه است (app_py.py:7376 + compute_recommendation).
 * - انتخاب کتابخانه (renderLibrarySelector در app_js.js:4987 + GET /api/exercises/libraries
 *   در app_py.py:4631).
 * بدون وابستگی به Compose تا در تست واحد قابل‌بررسی باشد.
 */

/** شماره‌ی هفته‌ی هر برنامه بر اساس ترتیب زمانیِ ساخت (قدیمی‌ترین = هفته‌ی ۱). */
fun programWeekNumbers(programs: List<ProgramDto>): Map<Int, Int> {
    val byAge = programs.sortedWith(compareBy<ProgramDto> { it.createdAt }.thenBy { it.id })
    return byAge.mapIndexed { i, p -> p.id to (i + 1) }.toMap()
}

/** نگاشت شناسه‌ی برنامه ← درصدِ تکمیل (از programs_progress پاسخِ /api/progress). */
fun programPctMap(progress: List<ProgramProgressDto>): Map<Int, Int> =
    progress.associate { it.id to it.pct }

/** عنوان کارت برنامه در «تمرین ورزشکاران» وب: «هفته N — عنوان». */
fun programWeekTitle(weekNumber: Int, title: String): String = "هفته $weekNumber — $title"

/** متای کارت برنامه وب: «N روز تمرینی · فعال/غیرفعال» (عدد خام لاتین مثل وب). */
fun programWeekMeta(days: Int, active: Boolean): String =
    "$days روز تمرینی · ${if (active) "فعال" else "غیرفعال"}"

/** برچسب سطح فعالیت ۱ تا ۵ در ردیف درخواست غذایی وب (dietRequestRowHtml). */
fun dietActivityLabel(activity: String): String = when (activity.trim()) {
    "1" -> "کم‌تحرک"
    "2" -> "سبک"
    "3" -> "متوسط"
    "4" -> "سنگین"
    "5" -> "فوق‌سنگین"
    else -> activity
}

/** متای ردیف درخواست غذایی وب (dietRequestRowHtml در app_js.js:2845). */
fun dietRequestMeta(r: DietRequestDto): String {
    val genderFa = if (r.gender == "female") "زن" else "مرد"
    val goalLabel = DIET_GOALS.firstOrNull { it.first == r.goal }?.second ?: r.goal
    return listOf(
        genderFa,
        "${r.age} سال",
        "${Formatters.weight(r.weight)} kg",
        "${Formatters.weight(r.height)} cm",
        "فعالیت ${dietActivityLabel(r.activity)}",
        goalLabel,
    ).joinToString(" · ") +
        (if (r.isAthlete) " · ورزشکار" else "") +
        (if (r.hypothyroid) " · کم‌کاری تیروئید" else "")
}

/** اهدافِ پیشنهادیِ غذایی از روی مشخصاتِ درخواست (autoCalcFromRequest وب، app_js.js:2934). */
fun dietRequestTargets(r: DietRequestDto): SuggestedTargets =
    calcSuggestedTargets(
        r.weight, r.height, r.age, r.gender,
        r.activity.toIntOrNull() ?: 3, r.goal, r.isAthlete, r.hypothyroid,
    )

/** بنر سازنده‌ی غذایی وقتی از روی درخواست ساخته می‌شود (renderDietBuilder در app_js.js:2973). */
fun dietRequestBanner(r: DietRequestDto): String {
    val genderFa = if (r.gender == "female") "زن" else "مرد"
    val base = "این برنامه بر اساس درخواستِ ${r.athleteName ?: ""} ساخته می‌شود — " +
        "$genderFa · ${r.age} سال · ${Formatters.weight(r.weight)} kg · ${Formatters.weight(r.height)} cm" +
        (if (r.hypothyroid) " · کم‌کاری تیروئید" else "") +
        (if (r.isAthlete) " · ورزشکار" else "")
    return base + (r.notes?.takeIf { it.isNotBlank() }?.let { "\n«$it»" } ?: "")
}

/** متای ردیف درخواست تمرینی وب (programRequestRowHtml در app_js.js:5910). */
fun programRequestMeta(r: ProgramRequestDto): String {
    val goalTxt = (r.goalFa ?: r.goal) +
        (if (r.goal == "other" && !r.goalOther.isNullOrBlank()) " — ${r.goalOther}" else "")
    val parts = listOfNotNull(
        r.experienceFa?.takeIf { it.isNotBlank() },
        r.daysPerWeek?.let { "$it روز/هفته" },
        goalTxt.takeIf { it.isNotBlank() },
        r.sessionTimeFa?.takeIf { it.isNotBlank() },
    )
    return parts.joinToString(" · ")
}

/**
 * خلاصه‌ی متنیِ درخواست ورزشکار برای یادداشتِ برنامه‌ی ساخته‌شده از روی آن
 * (programRequestSummaryText وب، app_js.js:6838) — عین ترتیب و برچسب‌های وب.
 */
fun programRequestSummaryText(r: ProgramRequestDto): String {
    val lines = mutableListOf("خلاصه درخواست ورزشکار:")
    (r.goalFa ?: r.goal).takeIf { it.isNotBlank() }?.let {
        lines += "هدف: $it" + (if (r.goal == "other" && !r.goalOther.isNullOrBlank()) " — ${r.goalOther}" else "")
    }
    r.experienceFa?.takeIf { it.isNotBlank() }?.let { lines += "سابقه تمرینی: $it" }
    r.daysPerWeek?.let { lines += "روز تمرین در هفته: $it" }
    r.sessionTimeFa?.takeIf { it.isNotBlank() }?.let { lines += "زمان هر جلسه: $it" }
    r.trainingPriorityFa?.takeIf { it.isNotBlank() }?.let { lines += "اولویت تمرینی: $it" }
    r.movementPreferenceFa?.takeIf { it.isNotBlank() }?.let { lines += "ترجیح نوع حرکات: $it" }
    if (r.equipmentFa.isNotEmpty()) {
        lines += "امکانات/تجهیزات: ${r.equipmentFa.joinToString("، ")}" +
            (if (r.equipment.contains("other") && !r.equipmentOther.isNullOrBlank()) " — ${r.equipmentOther}" else "")
    }
    if (r.limitationsFa.isNotEmpty()) {
        lines += "محدودیت/آسیب‌دیدگی: ${r.limitationsFa.joinToString("، ")}" +
            (if (r.limitations.contains("other") && !r.limitationsOther.isNullOrBlank()) " — ${r.limitationsOther}" else "")
    }
    r.healthStatusFa?.takeIf { it.isNotBlank() }?.let {
        lines += "وضعیت سلامت: $it" +
            (if (r.healthStatus == "condition" && !r.healthStatusOther.isNullOrBlank()) " — ${r.healthStatusOther}" else "")
    }
    r.notes?.takeIf { it.isNotBlank() }?.let { lines += "توضیحات تکمیلی: $it" }
    return lines.joinToString("\n")
}

/** تاریخِ ردیف آسیب‌دیدگی وب: برشِ ۱۰ نویسه‌ی اولِ created_at (تاریخِ خامِ میلادی). */
fun injuryRowDate(createdAt: String): String = createdAt.take(10)

/** مقدارِ ردیفِ تاریخچه‌ی آنالیز وب: «N kg · N٪ چربی» (ارقام خام لاتین مثل وب). */
fun baHistoryValue(weightKg: Double?, bodyFatPercent: Double?): String {
    val w = weightKg?.let { "${Formatters.weight(it)} kg" } ?: "—"
    return w + (bodyFatPercent?.let { " · ${Formatters.weight(it)}٪ چربی" } ?: "")
}

/** بخشِ تاریخچه‌ی آنالیز وب فقط وقتی بیش از یک آنالیز هست نشان داده می‌شود. */
fun baHistoryVisible(historySize: Int): Boolean = historySize > 1

/**
 * دلیلِ پیشنهادِ هوشمند: سرور همیشه یک آرایه‌ی رشته برمی‌گرداند (گاهی هم رشته‌ی
 * تکی یا null)؛ وب آن را به‌صورت فهرست نشان می‌دهد (RENDERERS.recommendations).
 */
fun recommendationReasons(reason: JsonElement?): List<String> = when (reason) {
    is JsonArray -> reason.mapNotNull {
        (it as? JsonPrimitive)?.contentOrNull?.takeIf { s -> s.isNotBlank() }
    }
    is JsonPrimitive -> listOfNotNull(reason.contentOrNull?.takeIf { it.isNotBlank() })
    else -> emptyList()
}

/**
 * خطِ مقدارِ پیشنهاد وب: فقط وقتی هر دو مقدار هست و با هم فرق دارند،
 * «قدیمیkg ← پیشنهادیkg» با ارقام خام لاتین (RENDERERS.recommendations).
 */
fun recommendationValueLine(oldValue: JsonElement?, recommendedValue: JsonElement?): String? {
    val old = (oldValue as? JsonPrimitive)?.contentOrNull ?: return null
    val rec = (recommendedValue as? JsonPrimitive)?.contentOrNull ?: return null
    if (old == rec) return null
    fun num(s: String): String = s.toDoubleOrNull()?.let { Formatters.weight(it) } ?: s
    return "${num(old)}kg ← ${num(rec)}kg"
}

/** کتابخانه‌های قابل‌مشاهده: مربی/ورزشکار فقط فعال‌ها را می‌بینند؛ مدیر همه را. */
fun visibleLibraries(libraries: List<LibraryDto>, isAdmin: Boolean): List<LibraryDto> =
    if (isAdmin) libraries else libraries.filter { it.enabled }

/** متنِ «آخرین همگام‌سازی» کارت کتابخانه وب (renderLibrarySelector). */
fun librarySyncText(syncedAt: String?): String =
    if (syncedAt.isNullOrBlank()) "هنوز همگام‌سازی نشده"
    else "آخرین همگام‌سازی: ${Formatters.isoToJalali(syncedAt)}"
