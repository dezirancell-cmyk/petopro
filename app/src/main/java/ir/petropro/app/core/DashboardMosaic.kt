package ir.petropro.app.core

import ir.petropro.app.domain.RoleTabs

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
 * - [نسخه‌ی ۰٫۱۳٫۴۸] کارت‌های آماری (stats-grid) از وبِ نسخه‌ی ۵۲۱ حذف شدند و داشبورد
 *   مربی هم موزاییکِ ورزشکار را نشان می‌دهد؛ این کاشی‌ها حالا در صفحه‌ی «بیشتر» می‌آیند.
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

/**
 * کاشی‌های صفحه‌ی «بیشتر» برای «مدیر» (sub_admin) وب (نسخه‌ی ۵۲۰):
 * ترتیب EXTRA_TAB_KEYS مدیر — همه‌ی امکاناتِ مدیرکل به‌جز یادگیری، بازرسی و تنظیمات —
 * با «آنالیز بدن» (زیرتب برنامه من) درست بعد از «ثبت حضور»، مثل مدیرکل.
 */
fun subAdminDashboardTiles(aiCoachEnabled: Boolean): List<CoachTile> {
    // ترتیب وب EXTRA_TAB_KEYS مدیر؛ برچسب/آیکن از TABS وب (RoleTabs).
    val order = listOf(
        "programs", "nutrition", "athletes_progress", "athlete_analysis",
        "recommendations", "ai_coach_assistant", "users", "library", "requests", "checkin", "injuries",
    )
    val tiles = order
        .filter { it != "ai_coach_assistant" || aiCoachEnabled }
        .mapNotNull { key -> RoleTabs.find(RoleTabs.SUB_ADMIN, key)?.let { CoachTile(it.key, it.label, it.icon) } }
        .filter { it.key in RoleTabs.IMPLEMENTED }
        .toMutableList()
    // «آنالیز بدن» (زیرتب برنامه من، ti-scan) درست بعد از «ثبت حضور».
    val bodyAnalysis = CoachTile("bodyanalysis", "آنالیز بدن", "scan", isSubtab = true)
    val checkinIdx = tiles.indexOfFirst { it.key == "checkin" }
    if (checkinIdx >= 0) tiles.add(checkinIdx + 1, bodyAnalysis) else tiles += bodyAnalysis
    return tiles
}

/**
 * اندازه‌های صفحه‌ی «بیشتر» وب (RENDERERS.more + ‎.dash-quicklinks در css.css:533):
 * گریدِ کاشی‌های آیکون+برچسب با همان قانونِ داشبوردِ ورزشکار. این صفحه زوم ندارد،
 * پس پیکسل‌های CSS مستقیم dp/sp می‌شوند.
 *
 * چرا برچسب‌ها در اندروید دو خطه می‌شدند (نسخه‌ی ۰٫۱۳٫۴۸): کاشی PetroCard با
 * padding یکنواختِ ۱۴dp بود و برچسب ۱۲sp — فضای متن ‎~۷۵dp‎ بود، در حالی که وب
 * با padding کناریِ ۶px و فونت ‎11.5px‎ حدود ‎۹۷px‎ جا دارد و «پیشرفت ورزشکاران»
 * در یک خط جا می‌شود.
 */
/** برچسب کاشی وب (.dash-quicklink-btn: ‏11.5px‏، وزن ۷۰۰، line-height 1.3). */
const val MORE_TILE_LABEL_FONT_SP: Float = 11.5f
/** ضریب line-height برچسب وب (.dash-quicklink-btn: ‏line-height:1.3‏). */
const val MORE_TILE_LABEL_LINE_HEIGHT_FACTOR: Float = 1.3f
/** آیکون کاشی وب (.dash-quicklink-btn i: ‏25px‏). */
const val MORE_TILE_ICON_DP: Int = 25
/** فاصله‌ی آیکون تا برچسب وب (.dash-quicklink-btn: ‏gap:8px‏). */
const val MORE_TILE_GAP_DP: Int = 8
/** حاشیه‌ی داخلی کاشی وب (.dash-quicklink-btn: ‏padding:16px 6px 13px‏). */
const val MORE_TILE_PADDING_TOP_DP: Int = 16
const val MORE_TILE_PADDING_SIDE_DP: Int = 6
const val MORE_TILE_PADDING_BOTTOM_DP: Int = 13
/** حاشیه‌ی کاشی وب (.dash-quicklink-btn: ‏border:1.5px‏). */
const val MORE_TILE_BORDER_DP: Float = 1.5f
/** فاصله‌ی کاشی‌ها وب (.dash-quicklinks: ‏gap:10px‏). */
const val MORE_GRID_GAP_DP: Int = 10
/** سربرگ صفحه وب (h2.section-title: ‏17px‏، آیکون هم‌اندازه). */
const val MORE_HEADER_FONT_SP: Float = 17f
const val MORE_HEADER_ICON_DP: Int = 17
/** فاصله‌ی سربرگ تا گرید وب (.toolbar: ‏margin-bottom:16px‏). */
const val MORE_HEADER_GAP_DP: Int = 16
/** حاشیه‌ی محتوای وب (.content: ‏padding:22px 6px 100px‏). */
const val MORE_CONTENT_SIDE_DP: Int = 6
const val MORE_CONTENT_TOP_DP: Int = 22

/** کاشی‌های صفحه‌ی «بیشتر» برای هر نقش؛ ورزشکار صفحه‌ی «بیشتر» ندارد (لیست خالی). */
fun moreScreenTiles(role: String?, aiCoachEnabled: Boolean): List<CoachTile> = when (role) {
    RoleTabs.COACH -> coachDashboardTiles(aiCoachEnabled)
    RoleTabs.ADMIN -> adminDashboardTiles(aiCoachEnabled)
    RoleTabs.SUB_ADMIN -> subAdminDashboardTiles(aiCoachEnabled)
    else -> emptyList()
}

/**
 * داشبورد مدیر وب (RENDERERS.dashboard + extraBtnsHtml + stats-grid):
 * - ردیف دکمه‌های اضافی: ترتیب EXTRA_TAB_KEYS مدیر (app_js.js:1371) با حذف کلیدهای
 *   AI وقتی AI خاموش است (app_js.js:1921)، و «آنالیز بدن» درست بعد از «ثبت حضور».
 *   در ورود زنده‌ی مدیر سیستم ۱۶ کاشی دیده شد (۲ کلید AI پنهان + ۱ زیرتب + ۳ میان‌بر).
 * - [نسخه‌ی ۰٫۱۳٫۴۸] کارت‌های آماری (stats-grid) از وبِ نسخه‌ی ۵۲۱ حذف شدند و داشبورد
 *   مدیر هم موزاییکِ ورزشکار را نشان می‌دهد؛ این کاشی‌ها حالا در صفحه‌ی «بیشتر» می‌آیند.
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
