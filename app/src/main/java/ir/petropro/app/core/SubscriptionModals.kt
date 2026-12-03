package ir.petropro.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

/**
 * مودال‌های اشتراک — «تمدید اشتراک پنل» (openPanelPlansModal در app_js.js:336 +
 * GET /api/panel-plans در app_py.py:3931) و «تاریخچه جلسات» (openCheckinHistoryModal
 * در app_js.js:4202 + /api/users/{uid}/checkins در app_py.py:4173).
 *
 * نکته‌ی رقم‌ها: جدول طرح‌ها در وب با toLocaleString('fa-IR') نمایش داده می‌شود
 * (روز و مبلغ با ارقام فارسی و جداکننده‌ی هزارگان)، ولی ورودی‌های عددی و ردیف‌های
 * تاریخچه با ارقام لاتین‌اند — هر تابع همان رفتار وب را برای همان‌جا پیاده می‌کند.
 */

/** گزینه‌های نقش طرح (ROLE_OPTS در openPanelPlansModal). */
val PANEL_PLAN_ROLES: List<Pair<String, String>> = listOf(
    "athlete" to "ورزشکار",
    "pro_athlete" to "ورزشکار پرو",
    "coach" to "مربی",
)

/** برچسب فارسی نقش طرح؛ نقش ناشناخته عین خودش برمی‌گردد (roleFa وب). */
fun panelPlanRoleFa(role: String): String =
    PANEL_PLAN_ROLES.firstOrNull { it.first == role }?.second ?: role

/** حالت مودال طرح‌ها از روی نقش کاربر جاری (admin / coach / athlete). */
fun panelPlanMode(role: String): String = when (role) {
    "admin" -> "admin"
    "coach" -> "coach"
    else -> "athlete"
}

/** مربی فقط طرح‌های ورزشکار/ورزشکار پرو را می‌تواند شخصی‌سازی کند (can_customize سرور). */
fun panelPlanCanCustomize(role: String): Boolean = role == "athlete" || role == "pro_athlete"

/** مبلغ نمایشی وب (fmtPrice): ارقام فارسی با جداکننده‌ی هزارگان + « تومان». */
fun formatPanelPlanPrice(price: Long): String = Formatters.faGrouped(price.toDouble()) + " تومان"

/** روز نمایشی وب (faNum): ارقام فارسی. */
fun formatPanelPlanDays(days: Int): String = Formatters.fa(days.toString())

/** درصد افزایش نمایشی مربی (pctFa وب: حداکثر ۲ رقم اعشار، ارقام فارسی با ٫). */
fun formatPanelPlanPercent(percent: Double): String {
    val s = if (percent % 1.0 == 0.0) percent.toLong().toString()
    else String.format(java.util.Locale.US, "%.2f", percent).trimEnd('0').trimEnd('.')
    return Formatters.fa(s.replace('.', '٫'))
}

/**
 * مبلغ از روی درصد افزایش (وب: Math.round(base * (1 + pct/100))؛
 * ورودی درصد در وب خالی می‌شود وقتی پایه صفر است).
 */
fun panelPriceFromPercent(base: Long, percent: Double): Long =
    (base * (1 + percent / 100.0)).roundToLong()

/** درصد افزایش از روی مبلغ (وب: Math.round((av/base-1)*10000)/100). */
fun panelPercentFromPrice(base: Long, price: Long): Double =
    if (base <= 0) 0.0 else ((price.toDouble() / base - 1) * 10000).roundToLong() / 100.0

/** یادداشت پایین مودال طرح‌ها (plans-note وب) به‌ازای حالت. */
fun panelPlansNote(mode: String): String = when (mode) {
    "admin" -> "مبلغِ ثبت‌شده در اینجا «مبلغِ پایه» است. مربی‌ها می‌توانند برایِ ورزشکارانِ خود مبلغِ بیشتر (نه کمتر) تعیین کنند؛ با تغییرِ مبلغِ پایه، مبلغِ مربی‌ها هم به همان نسبتِ درصدِ افزایش‌شان خودکار اصلاح می‌شود."
    "coach" -> "می‌توانید «درصدِ افزایش» یا «مبلغ» را بنویسید؛ دیگری خودکار محاسبه می‌شود. مبلغ فقط برایِ ورزشکارانِ شما نمایش داده می‌شود و نمی‌تواند کمتر از مبلغِ پایه (تعیین‌شده توسط مدیر) باشد. اگر مدیر مبلغِ پایه را تغییر دهد، مبلغِ شما با همان درصدِ افزایش اصلاح می‌شود. ایجادِ اشتراک فقط با مدیر است."
    else -> "برای تمدید، اشتراک موردنظر را انتخاب و با مربیِ خود هماهنگ کنید."
}

/**
 * اعتبارسنجی ردیف مدیر (saveRow وب): پیام Toast خطا یا null.
 * قیمت خالی سمت سرور صفر می‌شود و فقط سرور اعتبارسنجی‌اش می‌کند.
 */
fun validatePanelPlan(name: String, daysText: String): String? =
    if (name.trim().isEmpty()) "نامِ اشتراک را بنویسید"
    else if (daysText.trim().isEmpty()) "تعدادِ روز را وارد کنید"
    else null

/**
 * اعتبارسنجی قیمت مربی (saveRow حالت coach وب)؛ last یعنی آخرین فیلدی که
 * تایپ شده («percent» یا «price») — فقط همان اعتبارسنجی می‌شود.
 */
fun validateCoachPlanPrice(last: String, percentText: String, priceText: String, base: Long): String? {
    if (last == "percent") {
        if (percentText.trim().isEmpty() || percentText.trim().toDoubleOrNull() == null) return "درصدِ افزایش را وارد کنید"
        if (percentText.trim().toDouble() < 0) return "درصدِ افزایش نمی‌تواند منفی باشد (مبلغ نباید کمتر از مبلغِ پایه شود)"
    } else {
        if (priceText.trim().isEmpty()) return "مبلغ را وارد کنید"
        val price = priceText.trim().toLongOrNull() ?: return "مبلغ را وارد کنید"
        if (price < base) return "مبلغ نمی‌تواند کمتر از مبلغِ پایه (${formatPanelPlanPrice(base)}) باشد"
    }
    return null
}

/** نام‌های ماه شمسی (MONTHS در panelSubStatusHtml وب). */
val JALALI_MONTHS: List<String> = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)

/**
 * تاریخ پایان اشتراک پنل (panelSubStatusHtml وب): شروع + کل روزها، به شمسی
 * «روز ماه سال» با ارقام فارسی؛ بدون تاریخ شروع → null (وب خط پایان را نشان نمی‌دهد).
 */
fun panelSubEndDate(startIso: String?, totalDays: Int): String? {
    if (startIso.isNullOrBlank() || totalDays <= 0) return null
    val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})").find(startIso.trim()) ?: return null
    val (ys, ms, ds) = m.destructured
    val end = runCatching {
        LocalDate.of(ys.toInt(), ms.toInt(), ds.toInt()).plusDays(totalDays.toLong())
    }.getOrNull() ?: return null
    val (jy, jm, jd) = Jalali.fromGregorian(end.year, end.monthValue, end.dayOfMonth)
    return "${Formatters.fa(jd.toString())} ${JALALI_MONTHS[jm - 1]} ${Formatters.fa(jy.toString())}"
}

/** وضعیت بلوک بالای مودال تمدید (panelSubStatusHtml وب، app_js.js:289). */
data class PanelSubStatus(
    /** «نامحدود» / «تمام شده» / «N روز باقی‌مانده» (ارقام فارسی). */
    val badge: String,
    /** کسری پرشدن نوار (۰ تا ۱). */
    val pct: Float,
    /** رنگ نشان و نوار: green / amber / red. */
    val colorKey: String,
    /** «پایانِ اشتراک: …» یا null (نامحدود → «نامحدود»، بدون شروع → null). */
    val endText: String?,
)

/** بلوک «اشتراکِ پنلِ شما» بالای مودال تمدید؛ برای مدیر وب اصلاً نشان داده نمی‌شود. */
fun panelSubStatus(remaining: Int?, total: Int?, startIso: String?): PanelSubStatus {
    val hasVal = total != null
    val rem = remaining ?: total ?: 0
    val tot = total ?: 0
    return when {
        !hasVal -> PanelSubStatus("نامحدود", 1f, "green", "نامحدود")
        rem <= 0 -> PanelSubStatus("تمام شده", 0f, "red", panelSubEndDate(startIso, tot))
        else -> {
            val pct = if (tot > 0) (rem * 100f / tot).coerceIn(0f, 100f) / 100f else 0f
            val color = if (rem <= 3) "amber" else "green"
            PanelSubStatus("${Formatters.fa(rem.toString())} روز باقی‌مانده", pct, color, panelSubEndDate(startIso, tot))
        }
    }
}

/** نام‌های کامل روزهای هفته (FA_WEEKDAYS_FULL وب، app_js.js:4055؛ یکشنبه = ۰). */
val CHECKIN_WEEKDAYS_FA: List<String> = listOf(
    "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه",
)

private fun pad2(n: Int): String = String.format(java.util.Locale.US, "%02d", n)

/**
 * یک ردیف تاریخچه‌ی جلسات (fmtCheckinRow وب، app_js.js:4178):
 * «شنبه   •   1405/06/07   •   12:50» — روز هفته + تاریخ شمسی + ساعت،
 * با ارقام لاتین و به‌وقت تهران؛ رشته‌ی نامعتبر عین خودش برمی‌گردد.
 */
fun formatCheckinRow(raw: String): String {
    val normalized = raw.trim().replace(' ', 'T').let {
        if (it.endsWith('Z') || it.matches(Regex(".*[+-]\\d{2}:?\\d{2}$"))) it else "${it}Z"
    }
    val instant = runCatching { Instant.parse(normalized) }.getOrNull() ?: return raw
    val z = instant.atZone(ZoneId.of("Asia/Tehran"))
    val (jy, jm, jd) = Jalali.fromGregorian(z.year, z.monthValue, z.dayOfMonth)
    val wd = CHECKIN_WEEKDAYS_FA[z.dayOfWeek.value % 7]
    return "$wd   •   $jy/${pad2(jm)}/${pad2(jd)}   •   ${pad2(z.hour)}:${pad2(z.minute)}"
}

/** سال/ماه/روز شمسی + ساعت:دقیقه‌ی تهران برای ویرایش مدیر یک جلسه (utcRowToTehranJalaliParts وب). */
data class JalaliDateTimeParts(val jy: Int, val jm: Int, val jd: Int, val hh: Int, val mi: Int)

/** رشته‌ی UTC سرور («YYYY-MM-DD HH:mm:ss») → اجزای شمسی تهران؛ نامعتبر → null. */
fun checkinRowToJalaliParts(raw: String): JalaliDateTimeParts? {
    val normalized = raw.trim().replace(' ', 'T').let {
        if (it.endsWith('Z') || it.matches(Regex(".*[+-]\\d{2}:?\\d{2}$"))) it else "${it}Z"
    }
    val instant = runCatching { Instant.parse(normalized) }.getOrNull() ?: return null
    val z = instant.atZone(ZoneId.of("Asia/Tehran"))
    val (jy, jm, jd) = Jalali.fromGregorian(z.year, z.monthValue, z.dayOfMonth)
    return JalaliDateTimeParts(jy, jm, jd, z.hour, z.minute)
}

/**
 * اجزای شمسی تهران → رشته‌ی UTC برای سرور (tehranJalaliPartsToUTCString وب:
 * تهران +۳:۳۰ بدون ساعت تابستانی، پس ۲۱۰ دقیقه کم می‌شود).
 */
fun jalaliPartsToUtcString(p: JalaliDateTimeParts): String {
    val (gy, gm, gd) = Jalali.toGregorian(p.jy, p.jm, p.jd)
    val utc = LocalDateTime.of(gy, gm, gd, p.hh, p.mi)
        .atZone(ZoneOffset.UTC).minusMinutes(210)
    return utc.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", java.util.Locale.US))
}

/** محدوده‌ی مجاز هر فیلد استپر ویرایش جلسه (wireJSteppers وب). */
fun jalaliStepperMinMax(field: String, month: Int): Pair<Int, Int> = when (field) {
    "d" -> 1 to Jalali.monthLength(month)
    "m" -> 1 to 12
    "y" -> 1405 to 1435
    "h" -> 0 to 23
    else -> 0 to 59
}
