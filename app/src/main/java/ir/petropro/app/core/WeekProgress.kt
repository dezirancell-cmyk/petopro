package ir.petropro.app.core

import kotlin.math.roundToInt

/**
 * کارت «پیشرفت دوره» وب (.week-progress-card در صفحه‌ی «برنامه من»، app.js):
 * درصد کلیِ ست‌ها + روزهای تکمیل‌شده + نوار ۱۲ قسمتی. فرمول‌ها عین وب‌اند:
 * - overallPct و totalDone از GET /api/progress می‌آیند (overall_pct = ست‌های
 *   انجام‌شده / کل ست‌های برنامه‌های فعال، بدون گرم‌کردن؛ totalDone = تعداد
 *   جلسه‌های ثبت‌شده).
 * - totalDays = تعداد روزهای برنامه‌های فعال؛ daysDoneShown = min(totalDone, totalDays)
 *   (اگر totalDays صفر باشد، totalDone نشان داده می‌شود).
 * - filled = round(12 * pct / 100) و cycleDone یعنی pct >= 100.
 * نمونه‌ی زنده‌ی وب: pct=3، totalDone=2، totalDays=3 → «3٪» و «2 از 3 روز تکمیل‌شده».
 */
data class WeekProgress(
    /** درصد کلی (۰ تا ۱۰۰) */
    val pct: Int,
    /** روزهای تکمیل‌شده‌ی نمایشی (سقف‌خورده به تعداد روزها) */
    val daysDoneShown: Int,
    /** تعداد روزهای نمایشی */
    val totalDaysShown: Int,
    /** تعداد قسمت‌های پرِ نوار (۰ تا ۱۲) */
    val filledSegments: Int,
    /** چرخه کامل شده (pct >= 100): درصد و قسمت‌ها سبز می‌شوند */
    val cycleDone: Boolean,
)

/** تعداد قسمت‌های نوار پیشرفت وب (SEG_COUNT در app.js) */
const val WEEK_PROGRESS_SEGMENTS = 12

fun weekProgress(overallPct: Int, totalDone: Int, totalDays: Int): WeekProgress {
    val pct = overallPct.coerceIn(0, 100)
    val totalShown = if (totalDays > 0) totalDays else totalDone.coerceAtLeast(0)
    val doneShown = minOf(totalDone.coerceAtLeast(0), totalShown)
    return WeekProgress(
        pct = pct,
        daysDoneShown = doneShown,
        totalDaysShown = totalShown,
        filledSegments = (WEEK_PROGRESS_SEGMENTS * pct / 100.0).roundToInt().coerceIn(0, WEEK_PROGRESS_SEGMENTS),
        cycleDone = pct >= 100,
    )
}
