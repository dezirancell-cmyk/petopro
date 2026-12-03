package ir.petropro.app.core

/**
 * برابری «برنامه من» وب — تب‌های برنامه، سرِ روز و انتخاب برنامه (RENDERERS.myprogram
 * در app_js.js:8906 + render در app_js.js:7396).
 */

/** تب برنامه در «برنامه من» وب (planning-tab در app_js.js:7401). */
data class ProgramTab(val id: Int, val title: String, val active: Boolean)

/**
 * انتخاب برنامه‌ی فعال وب (app_js.js:7396): اگر شناسه‌ی انتخاب‌شده هنوز در فهرست
 * برنامه‌های فعال هست همان می‌ماند، وگرنه پیش‌فرض روی جدیدترین برنامه می‌رود —
 * چون سرور فهرست را با ORDER BY created_at DESC برمی‌گرداند، جدیدترین همیشه
 * اولین عضوِ آرایه است.
 */
fun resolveSelectedProgramId(programs: List<ProgramTab>, selectedId: Int?): Int? {
    if (selectedId != null && programs.any { it.id == selectedId && it.active }) return selectedId
    return programs.firstOrNull { it.active }?.id
}

/**
 * مجموع کالریِ روز وب (dayCalories در app_js.js:7327): جمع کالریِ ست‌های ثبت‌شده،
 * گرد به یک رقم اعشار.
 */
fun dayCaloriesSum(calories: List<Double?>): Double {
    val sum = calories.filterNotNull().sum()
    return Math.round(sum * 10) / 10.0
}

/** سرِ روز وب (.athlete-day-head در app_js.js:7456). */
data class TrainingDayHeader(
    /** درصد انجام‌شده‌ی روز (dayTotals در app_js.js:7320). */
    val pct: Int,
    /**
     * وب وقتی مجموع ست‌ها صفر است یا روز کامل شده، به‌جای نشان درصد دکمه‌ی
     * «امروز انجام شد» می‌گذارد.
     */
    val showCompleteButton: Boolean,
    /** مجموع کالریِ ست‌های ثبت‌شده‌ی روز (گرد به یک رقم اعشار). */
    val calories: Double,
)

fun trainingDayHeader(totalSets: Int, doneSets: Int, calories: Double): TrainingDayHeader {
    val pct = dayDonePct(totalSets, doneSets)
    return TrainingDayHeader(
        pct = pct,
        showCompleteButton = totalSets == 0 || pct >= 100,
        calories = Math.round(calories * 10) / 10.0,
    )
}
