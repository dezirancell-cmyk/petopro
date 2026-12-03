package ir.petropro.app.core

import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.DashboardStatsDto

/**
 * مدل خالص موزاییک داشبورد ورزشکار وب (RENDERERS.dashboard + ‎.stats-grid در css):
 * گرید ۴ ستونی با ردیف ۸۰dp؛ ترتیب دقیق وب (نسخه‌ی ۴۷۷):
 * ۱) آمادگی امروز (۲×۱) ۲) آنالیز بدن (۲×۲) ۳) برنامه من (۱×۲)
 * ۴) اشتراک پنل (۱×۲) ۵) اشتراک باشگاه (۲×۲) ۶) جلسه انجام‌شده (۲×۱).
 * چیدمان فیزیکی در گرید ltr وب: آمادگی سمت چپ، آنالیز بدن سمت راست.
 */
enum class MosaicTile(val key: String, val colSpan: Int, val rowSpan: Int) {
    READINESS("readiness", 2, 1),
    BODY_ANALYSIS("bodyanalysis", 2, 2),
    PROGRAMS("programs", 1, 2),
    PANEL_SUB("panelSub", 1, 2),
    MEMBERSHIP("membership", 2, 2),
    SESSIONS("sessions", 2, 1),
}

/** ترتیب کاشی‌های موزاییک ورزشکار، دقیقاً مثل وب. */
fun athleteMosaicOrder(): List<MosaicTile> = MosaicTile.values().toList()

/**
 * یک رینگ گیج «اشتراک باشگاه» (membershipGaugesHtml + ringGaugeCard):
 * فقط مقدار نمایش داده می‌شود، بدون «از کل»؛ درصد بریده‌شده در ۰..۱؛
 * مقدارِ ناموجود «—» است (مثل ringGaugeCard وب).
 */
data class GaugeDatum(val display: String, val pct: Float)

fun membershipGauge(value: Int?, total: Int?): GaugeDatum {
    val pct = if (value != null && total != null && total > 0) {
        (value.toFloat() / total).coerceIn(0f, 1f)
    } else {
        0f
    }
    return GaugeDatum(display = value?.toString() ?: "—", pct = pct)
}

/** کاشی عمودی «اشتراک پنل» (panelSubTileHtml): پرشدن از پایین + گرادیان + برچسب. */
enum class PanelFillVariant { UNLIMITED, NORMAL, LOW, EXPIRED }

data class PanelFill(
    val pct: Float,
    val variant: PanelFillVariant,
    val numText: String,
    val label: String,
)

fun panelSubFill(remaining: Int?, total: Int?): PanelFill {
    // وب: وقتی panel_sub_days ثبت نشده باشد، کاشی «نامحدود» سبز با ∞ است.
    if (remaining == null || total == null) {
        return PanelFill(1f, PanelFillVariant.UNLIMITED, "∞", "اشتراکِ پنل")
    }
    if (remaining <= 0) {
        return PanelFill(0.05f, PanelFillVariant.EXPIRED, "0", "اشتراکِ پنل تمام‌شده")
    }
    val pct = if (total > 0) (remaining.toFloat() / total).coerceIn(0.05f, 1f) else 0.05f
    return if (remaining <= 3) {
        PanelFill(pct, PanelFillVariant.LOW, remaining.toString(), "روزِ باقی‌مانده")
    } else {
        PanelFill(pct, PanelFillVariant.NORMAL, remaining.toString(), "روزِ باقی‌مانده")
    }
}

/**
 * زیرنویس کاشی آمادگی (RENDERERS.dashboard): وقتی ثبت شده «نمره/۱۰۰ — باند»،
 * وگرنه «هنوز ثبت نشده» — بدون پسوند «برای ثبت لمس کنید» (وب آن را ندارد).
 */
fun readinessDashSub(score: Int?, bandLabel: String?): String =
    if (score != null) "$score/100 — ${bandLabel.orEmpty()}" else "هنوز ثبت نشده"

/**
 * داشبورد مربی وب (RENDERERS.dashboard + extraBtnsHtml + stats-grid در app_js.js):
 * - ردیف دکمه‌های اضافی (dash-quicklinks؛ گرید خودکار minmax(96px,1fr) در css.css):
 *   ترتیب EXTRA_TAB_KEYS مربی (app_js.js:1372) با حذف «دستیار هوشمند مربی» وقتی
 *   AI خاموش است (app_js.js:1920)، و «آنالیز بدن» (زیرتب برنامه من) درست بعد از
 *   «ثبت حضور» (app_js.js:1930). در ورود زنده‌ی امید ۱۰ کاشی دیده شد — دستیار
 *   هوشمند چون AI خاموش بود در ردیف نیست.
 * - کارت‌های آماری (stats-grid، app_js.js:2037): «ورزشکار من» (ti-user، نارنجی)،
 *   «برنامه فعال» (ti-clipboard-list، آبی)، «گزارش آسیب بررسی‌نشده» (ti-bandage، قرمز).
 * فقط تب‌های پیاده‌سازی‌شده نمایش داده می‌شوند (از ۰٫۱۳٫۲۵ «دستیار هوشمند مربی» هم هست؛
 * وقتی AI خاموش است کاشی‌اش مثل وب پنهان می‌ماند).
 */
data class CoachTile(val key: String, val label: String, val icon: String, val isSubtab: Boolean = false)

fun coachDashboardTiles(aiCoachEnabled: Boolean): List<CoachTile> {
    // ترتیب وب EXTRA_TAB_KEYS مربی؛ برچسب/آیکن از TABS وب (RoleTabs).
    val order = listOf(
        "programs", "nutrition", "athletes_progress", "athlete_analysis",
        "recommendations", "ai_coach_assistant", "athletes", "library", "injuries", "checkin",
    )
    val tiles = order
        .filter { it != "ai_coach_assistant" || aiCoachEnabled }
        .mapNotNull { key -> RoleTabs.find(RoleTabs.COACH, key)?.let { CoachTile(it.key, it.label, it.icon) } }
        .filter { it.key in RoleTabs.IMPLEMENTED }
        .toMutableList()
    // «آنالیز بدن» (زیرتب برنامه من، ti-scan) درست بعد از «ثبت حضور»؛ چون ثبت حضور
    // هنوز پیاده نشده، در انتها می‌آید.
    tiles += CoachTile("bodyanalysis", "آنالیز بدن", "scan", isSubtab = true)
    return tiles
}

data class CoachStatCard(
    val value: Int?,
    val label: String,
    val icon: String,
    val colorHex: Long,
    val navKey: String? = null,
)

fun coachStatCards(stats: DashboardStatsDto?): List<CoachStatCard> = listOf(
    CoachStatCard(stats?.athletes, "ورزشکار من", "user", 0xFFFB923C),
    CoachStatCard(stats?.programs, "برنامه فعال", "clipboard-list", 0xFF60A5FA),
    CoachStatCard(stats?.pendingInjuries, "گزارش آسیب بررسی‌نشده", "bandage", 0xFFFF5C5C, navKey = "injuries"),
)

/**
 * داشبورد مدیر وب (RENDERERS.dashboard + extraBtnsHtml + stats-grid):
 * - ردیف دکمه‌های اضافی: ترتیب EXTRA_TAB_KEYS مدیر (app_js.js:1371) با حذف کلیدهای
 *   AI وقتی AI خاموش است (app_js.js:1921)، و «آنالیز بدن» درست بعد از «ثبت حضور».
 *   در ورود زنده‌ی مدیر سیستم ۱۶ کاشی دیده شد (۲ کلید AI پنهان + ۱ زیرتب + ۳ میان‌بر).
 * - کارت‌های آماری (stats-grid، app_js.js:2028): ۶ کارت با چیدمان گرید ۴ستونی —
 *   «ورزشکار» بلوک بلند ۲×۲، «برنامه تمرینی» و «حرکت در کتابخانه» افقی ۲×۱ در ستون
 *   راست، «مربی» و «درخواست بررسی‌نشده» افقی در ردیف سوم، «گزارش آسیب بررسی‌نشده»
 *   افقی تمام‌عرض در ردیف آخر.
 * فقط تب‌های پیاده‌سازی‌شده نمایش داده می‌شوند (از ۰٫۱۳٫۲۵ «دستیار هوشمند مربی» هم هست).
 */
fun adminDashboardTiles(aiCoachEnabled: Boolean): List<CoachTile> {
    // ترتیب وب EXTRA_TAB_KEYS مدیر؛ برچسب/آیکن از TABS وب (RoleTabs).
    val order = listOf(
        "programs", "nutrition", "athletes_progress", "athlete_analysis",
        "recommendations", "learning", "ai_coach_assistant", "ai_audit",
        "users", "library", "requests", "checkin", "injuries", "settings",
    )
    val tiles = order
        .filter { key -> aiCoachEnabled || (key != "ai_coach_assistant" && key != "ai_audit") }
        .mapNotNull { key -> RoleTabs.find(RoleTabs.ADMIN, key)?.let { CoachTile(it.key, it.label, it.icon) } }
        .filter { it.key in RoleTabs.IMPLEMENTED }
        .toMutableList()
    // «آنالیز بدن» (زیرتب برنامه من، ti-scan) درست بعد از «ثبت حضور».
    val bodyAnalysis = CoachTile("bodyanalysis", "آنالیز بدن", "scan", isSubtab = true)
    val checkinIdx = tiles.indexOfFirst { it.key == "checkin" }
    if (checkinIdx >= 0) tiles.add(checkinIdx + 1, bodyAnalysis) else tiles += bodyAnalysis
    return tiles
}

/** شکل کارت آماری مدیر در گرید وب (tile-block بلند / tile-h افقی / tile-h-full تمام‌عرض). */
enum class AdminStatShape { BLOCK, HORIZONTAL, FULL }

data class AdminStatCard(
    val value: Int?,
    val label: String,
    val icon: String,
    val colorHex: Long,
    val shape: AdminStatShape,
    val navKey: String? = null,
)

fun adminStatCards(stats: DashboardStatsDto?): List<AdminStatCard> = listOf(
    AdminStatCard(stats?.athletes, "ورزشکار", "user", 0xFFFB923C, AdminStatShape.BLOCK),
    AdminStatCard(stats?.programs, "برنامه تمرینی", "clipboard-list", 0xFF60A5FA, AdminStatShape.HORIZONTAL),
    AdminStatCard(stats?.exercises, "حرکت در کتابخانه", "barbell", 0xFFA78BFA, AdminStatShape.HORIZONTAL),
    AdminStatCard(stats?.coaches, "مربی", "users", 0xFF2DD4BF, AdminStatShape.HORIZONTAL),
    AdminStatCard(stats?.pendingRequests, "درخواست بررسی‌نشده", "inbox", 0xFFFFC857, AdminStatShape.HORIZONTAL, navKey = "requests"),
    AdminStatCard(stats?.pendingInjuries, "گزارش آسیب بررسی‌نشده", "bandage", 0xFFFF5C5C, AdminStatShape.FULL, navKey = "injuries"),
)
