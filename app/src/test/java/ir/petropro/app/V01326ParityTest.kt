package ir.petropro.app

import ir.petropro.app.core.Jalali
import ir.petropro.app.core.JalaliDateTimeParts
import ir.petropro.app.core.checkinRowToJalaliParts
import ir.petropro.app.core.formatCheckinRow
import ir.petropro.app.core.formatPanelPlanDays
import ir.petropro.app.core.formatPanelPlanPercent
import ir.petropro.app.core.formatPanelPlanPrice
import ir.petropro.app.core.jalaliPartsToUtcString
import ir.petropro.app.core.panelPercentFromPrice
import ir.petropro.app.core.panelPlanCanCustomize
import ir.petropro.app.core.panelPlanMode
import ir.petropro.app.core.panelPlanRoleFa
import ir.petropro.app.core.panelPlansNote
import ir.petropro.app.core.panelPriceFromPercent
import ir.petropro.app.core.panelSubEndDate
import ir.petropro.app.core.panelSubStatus
import ir.petropro.app.core.validateCoachPlanPrice
import ir.petropro.app.core.validatePanelPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۶ — مودال‌های اشتراک (openPanelPlansModal در app_js.js:336 +
 * GET /api/panel-plans در app_py.py:3931 و openCheckinHistoryModal در
 * app_js.js:4202 + /api/users/{uid}/checkins در app_py.py:4173):
 * فهرست طرح‌های اشتراک پنل (مدیر/مربی/ورزشکار)، بلوک وضعیت اشتراک، و
 * تاریخچه‌ی جلسات با رینگ‌های اشتراک و ویرایش مدیر.
 */
class V01326ParityTest {

    @Test
    fun panelPlanRoleLabelsAndModeMatchWeb() {
        // ROLE_OPTS در openPanelPlansModal (app_js.js:336) + نقش ناشناخته عین خودش.
        assertEquals("ورزشکار", panelPlanRoleFa("athlete"))
        assertEquals("ورزشکار پرو", panelPlanRoleFa("pro_athlete"))
        assertEquals("مربی", panelPlanRoleFa("coach"))
        assertEquals("admin", panelPlanRoleFa("admin"))
        assertEquals("admin", panelPlanMode("admin"))
        assertEquals("coach", panelPlanMode("coach"))
        assertEquals("athlete", panelPlanMode("athlete"))
        assertEquals("athlete", panelPlanMode("pro_athlete"))
        // مربی فقط طرح‌های ورزشکار/پرو را شخصی‌سازی می‌کند (can_customize سرور).
        assertTrue(panelPlanCanCustomize("athlete"))
        assertTrue(panelPlanCanCustomize("pro_athlete"))
        assertFalse(panelPlanCanCustomize("coach"))
    }

    @Test
    fun panelPlanPriceMathAndFormattingMatchWeb() {
        // درصد ↔ مبلغ (هندلر input در app_js.js:496): Math.round(base*(1+pct/100)) و
        // Math.round((av/base-1)*10000)/100.
        assertEquals(125000L, panelPriceFromPercent(100000L, 25.0))
        assertEquals(112500L, panelPriceFromPercent(100000L, 12.5))
        assertEquals(100000L, panelPriceFromPercent(100000L, 0.0))
        assertEquals(25.0, panelPercentFromPrice(100000L, 125000L), 0.0)
        assertEquals(12.5, panelPercentFromPrice(100000L, 112500L), 0.0)
        assertEquals(0.0, panelPercentFromPrice(0L, 5000L), 0.0)
        // نمایش وب: fmtPrice با fa-IR + « تومان»، روز با faNum، درصد با pctFa.
        assertEquals("۱٬۸۹۲٬۰۰۰ تومان", formatPanelPlanPrice(1892000L))
        assertEquals("۱۰۰٬۰۰۰ تومان", formatPanelPlanPrice(100000L))
        assertEquals("۳۰", formatPanelPlanDays(30))
        assertEquals("۱۲٫۵", formatPanelPlanPercent(12.5))
        assertEquals("۲۵", formatPanelPlanPercent(25.0))
    }

    @Test
    fun panelSubStatusMatchesWeb() {
        // panelSubStatusHtml وب (app_js.js:289): نامحدود / تمام‌شده / باقی‌مانده +
        // تاریخ پایان = شروع + کل روزها، به شمسی.
        val unlimited = panelSubStatus(null, null, null)
        assertEquals("نامحدود", unlimited.badge)
        assertEquals(1f, unlimited.pct)
        assertEquals("green", unlimited.colorKey)
        assertEquals("نامحدود", unlimited.endText)
        val expired = panelSubStatus(0, 30, "2026-08-04")
        assertEquals("تمام شده", expired.badge)
        assertEquals(0f, expired.pct)
        assertEquals("red", expired.colorKey)
        assertEquals("۱۲ شهریور ۱۴۰۵", expired.endText)
        val normal = panelSubStatus(61, 90, "2026-08-04")
        assertEquals("۶۱ روز باقی‌مانده", normal.badge)
        assertEquals(61f / 90f, normal.pct, 0.001f)
        assertEquals("green", normal.colorKey)
        assertEquals("۱۱ آبان ۱۴۰۵", normal.endText)
        val low = panelSubStatus(2, 30, null)
        assertEquals("۲ روز باقی‌مانده", low.badge)
        assertEquals("amber", low.colorKey)
        assertNull(low.endText)
        assertEquals("۱۱ آبان ۱۴۰۵", panelSubEndDate("2026-08-04", 90))
        assertNull(panelSubEndDate(null, 90))
    }

    @Test
    fun checkinRowFormatMatchesWeb() {
        // fmtCheckinRow وب (app_js.js:4178): «شنبه • 1405/06/07 • 12:50» با ارقام
        // لاتین و به‌وقت تهران (09:20 UTC یعنی 12:50 تهران؛ ۲۰۲۶-۰۸-۲۹ شنبه است).
        assertEquals("شنبه   •   1405/06/07   •   12:50", formatCheckinRow("2026-08-29 09:20:00"))
        assertEquals("شنبه   •   1405/06/07   •   12:50", formatCheckinRow("2026-08-29T09:20:00"))
        assertEquals("نامعتبر", formatCheckinRow("نامعتبر"))
        // رفت‌وبرگشت ویرایش مدیر: UTC → اجزای شمسی تهران → همان رشته‌ی UTC.
        assertEquals(
            JalaliDateTimeParts(1405, 6, 7, 12, 50),
            checkinRowToJalaliParts("2026-08-29 09:20:00"),
        )
        assertEquals(
            "2026-08-29 09:20:00",
            jalaliPartsToUtcString(JalaliDateTimeParts(1405, 6, 7, 12, 50)),
        )
        assertNull(checkinRowToJalaliParts("نامعتبر"))
    }

    @Test
    fun jalaliGregorianRoundTripMatchesWeb() {
        // toGregorian تازه (معکوس fromGregorian وب) باید رفت‌وبرگشت بدهد.
        val dates = listOf(
            Triple(2026, 8, 29), Triple(2026, 11, 2), Triple(2024, 2, 29),
            Triple(2000, 2, 29), Triple(2025, 3, 20), Triple(2025, 3, 21),
        )
        for ((y, m, d) in dates) {
            val (jy, jm, jd) = Jalali.fromGregorian(y, m, d)
            assertEquals(Triple(y, m, d), Jalali.toGregorian(jy, jm, jd))
        }
        // طول ماه شمسی (jalaliMonthLengthMain وب): اسفند همیشه ۲۹.
        assertEquals(31, Jalali.monthLength(1))
        assertEquals(31, Jalali.monthLength(6))
        assertEquals(30, Jalali.monthLength(7))
        assertEquals(30, Jalali.monthLength(11))
        assertEquals(29, Jalali.monthLength(12))
    }

    @Test
    fun panelPlanValidationAndNotesMatchWeb() {
        // پیام‌های saveRow وب (app_js.js:414 و ۴۲۶).
        assertEquals("نامِ اشتراک را بنویسید", validatePanelPlan("", "30"))
        assertEquals("تعدادِ روز را وارد کنید", validatePanelPlan("ماهانه", ""))
        assertNull(validatePanelPlan("ماهانه", "30"))
        assertEquals("درصدِ افزایش را وارد کنید", validateCoachPlanPrice("percent", "", "100000", 100000L))
        assertEquals(
            "درصدِ افزایش نمی‌تواند منفی باشد (مبلغ نباید کمتر از مبلغِ پایه شود)",
            validateCoachPlanPrice("percent", "-5", "", 100000L),
        )
        assertEquals("مبلغ را وارد کنید", validateCoachPlanPrice("price", "", "", 100000L))
        assertEquals(
            "مبلغ نمی‌تواند کمتر از مبلغِ پایه (۱۰۰٬۰۰۰ تومان) باشد",
            validateCoachPlanPrice("price", "", "90000", 100000L),
        )
        assertNull(validateCoachPlanPrice("price", "", "120000", 100000L))
        assertNull(validateCoachPlanPrice("percent", "25", "", 100000L))
        // یادداشت پایین مودال (plans-note وب) به‌ازای هر حالت.
        assertEquals(
            "مبلغِ ثبت‌شده در اینجا «مبلغِ پایه» است. مربی‌ها می‌توانند برایِ ورزشکارانِ خود مبلغِ بیشتر (نه کمتر) تعیین کنند؛ با تغییرِ مبلغِ پایه، مبلغِ مربی‌ها هم به همان نسبتِ درصدِ افزایش‌شان خودکار اصلاح می‌شود.",
            panelPlansNote("admin"),
        )
        assertEquals(
            "می‌توانید «درصدِ افزایش» یا «مبلغ» را بنویسید؛ دیگری خودکار محاسبه می‌شود. مبلغ فقط برایِ ورزشکارانِ شما نمایش داده می‌شود و نمی‌تواند کمتر از مبلغِ پایه (تعیین‌شده توسط مدیر) باشد. اگر مدیر مبلغِ پایه را تغییر دهد، مبلغِ شما با همان درصدِ افزایش اصلاح می‌شود. ایجادِ اشتراک فقط با مدیر است.",
            panelPlansNote("coach"),
        )
        assertEquals(
            "برای تمدید، اشتراک موردنظر را انتخاب و با مربیِ خود هماهنگ کنید.",
            panelPlansNote("athlete"),
        )
    }
}
