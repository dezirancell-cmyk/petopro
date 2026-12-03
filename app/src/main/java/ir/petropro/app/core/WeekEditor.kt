package ir.petropro.app.core

import kotlin.math.roundToInt

/**
 * ویرایش هفته — RENDERERS._myprogramTraining در حالت editWeekId (app_js.js:7264):
 * ضربه روی کاشی هفته در «پیشرفت من» (data-edit-week در app_js.js:9834) ‏STATE.editWeekId
 * را می‌گذارد و نمای تمرین را در حالت ویرایش آن هفته باز می‌کند: همان کارت‌های تمرین
 * (همه‌ی برنامه‌های فعال، همه‌ی روزها)، ولی تیک‌ها و «+» به‌جای ستِ امروز، ست‌های همان
 * هفته را با POST /api/weeks/{id}/toggle تغییر می‌دهند (app_py.py:8458) و تغییرات
 * بلافاصله ذخیره می‌شوند — بدون دکمه‌ی «ثبت پیشرفت هفته» و بدون آفلاین.
 */

/** بنر بالای نمای ویرایش هفته (app_js.js:7427) — شماره‌ی هفته مثل وب لاتین است. */
fun weekEditBannerText(weekNumber: Int): String =
    "در حال ویرایش هفته $weekNumber — تغییرات بلافاصله ذخیره می‌شود"

/** عنوان کارت پیشرفت در حالت ویرایش هفته (app_js.js:7540) — شماره‌ی هفته لاتین است. */
fun weekEditProgressTitle(weekNumber: Int): String = "پیشرفت هفته $weekNumber"

/** کلید ست در doneSet وب (itemId:setNumber؛ app_js.js:7671 و app_py.py:8490). */
fun weekDoneKey(itemId: Int, setNumber: Int): String = "$itemId:$setNumber"

/**
 * درصد هفته از روی ست‌های تیک‌خورده (فرمول سرور در api_weeks_toggle، app_py.py:8510):
 * round(len(done_keys) / total_sets * 100) و اگر total_sets صفر باشد صفر.
 * گردکردنِ پایتون round-half-even است (مثل Math.rint) — ۱۲٫۵ → ۱۲ و ۳۷٫۵ → ۳۸.
 */
fun weekPct(doneCount: Int, totalSets: Int): Int =
    if (totalSets > 0) Math.rint(doneCount * 100.0 / totalSets).toInt().coerceIn(0, 100) else 0

/** درصد انجام‌شده‌ی یک روز (dayTotals در app_js.js:7340): Math.round با سقف ۱۰۰. */
fun dayDonePct(totalSets: Int, doneSets: Int): Int =
    if (totalSets > 0) (doneSets * 100.0 / totalSets).roundToInt().coerceIn(0, 100) else 0

/** تیک‌زدن/برداشتن یک ست در مجموعه‌ی کلیدهای done (مثل add/discard سرور در app_py.py:8492). */
fun toggleDoneKeys(keys: Set<String>, key: String): Set<String> =
    if (key in keys) keys - key else keys + key

/**
 * ست‌های انجام‌شده‌ی یک حرکت از روی کلیدها (itemDoneNums در app_js.js:7328)، مرتب.
 * پیشوند با «:» جدا می‌شود، پس ست‌های حرکت ۱۲ با حرکت ۱ قاطی نمی‌شوند.
 */
fun doneNumsForItem(doneKeys: Set<String>, itemId: Int): List<Int> {
    val prefix = "$itemId:"
    return doneKeys.filter { it.startsWith(prefix) }
        .mapNotNull { it.removePrefix(prefix).toIntOrNull() }.sorted()
}

/** شماره‌ی ستِ بعدیِ یک حرکت (حلقه‌ی nextSetNum در app_js.js:7506). */
fun nextSetNumber(doneNums: Collection<Int>): Int {
    var n = 1
    val done = doneNums.toSet()
    while (n in done) n++
    return n
}

/**
 * متن «وزنه × تکرار» در مودال سوابق ست (openSetRecordModal در app_js.js:1003):
 * هر دو هست → «X کیلوگرم × Y تکرار»؛ فقط تکرار؛ فقط وزنه؛ هیچ‌کدام → «—».
 */
fun setRecordValueText(weightKg: Double?, repsDone: Int?): String = when {
    weightKg != null && repsDone != null -> "${formatKg(weightKg)} کیلوگرم × $repsDone تکرار"
    repsDone != null -> "$repsDone تکرار"
    weightKg != null -> "${formatKg(weightKg)} کیلوگرم"
    else -> "—"
}

/** عنوان مودال سوابق ست وب (app_js.js:1011): «سوابق ست N» — شماره‌ی ست لاتین است. */
fun setRecordTitle(setNumber: Int): String = "سوابق ست $setNumber"

/**
 * ردیف «وضعیت: در صف همگام‌سازی» در مودال سوابق ست وب (app_js.js:1023):
 * فقط وقتی ست هنوز به سرور تأیید نشده (info.pending) نشان داده می‌شود — در
 * اندروید همان SetLogEntity.dirty است. ضربه روی تیک در نمای تمرین وب هم همین
 * مودال را باز می‌کند (app_js.js:7805)، نه برداشتنِ مستقیم ست.
 */
fun setRecordShowsPendingRow(dirty: Boolean): Boolean = dirty
