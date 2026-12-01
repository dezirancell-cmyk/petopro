package ir.petropro.app

import ir.petropro.app.core.MosaicTile
import ir.petropro.app.core.PanelFillVariant
import ir.petropro.app.core.athleteMosaicOrder
import ir.petropro.app.core.membershipGauge
import ir.petropro.app.core.panelSubFill
import ir.petropro.app.core.readinessDashSub
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۱۱ — داشبورد ورزشکار عین موزاییک وب (RENDERERS.dashboard نسخه‌ی ۴۷۷):
 * ترتیب و اندازه‌ی کاشی‌ها، رینگ‌های اشتراک باشگاه (فقط مقدار، بدون «از کل»)،
 * کاشی اشتراک پنل (پرشدن از پایین + برچسب) و زیرنویس کاشی آمادگی.
 */
class V01311ParityTest {

    @Test
    fun mosaicOrderAndSpansMatchWeb() {
        val tiles = athleteMosaicOrder()
        assertEquals(
            listOf("readiness", "bodyanalysis", "programs", "panelSub", "membership", "sessions"),
            tiles.map { it.key },
        )
        assertEquals(MosaicTile.READINESS, tiles[0])
        assertEquals(2 to 1, tiles[0].colSpan to tiles[0].rowSpan)
        assertEquals(2 to 2, tiles[1].colSpan to tiles[1].rowSpan)
        assertEquals(1 to 2, tiles[2].colSpan to tiles[2].rowSpan)
        assertEquals(1 to 2, tiles[3].colSpan to tiles[3].rowSpan)
        assertEquals(2 to 2, tiles[4].colSpan to tiles[4].rowSpan)
        assertEquals(2 to 1, tiles[5].colSpan to tiles[5].rowSpan)
    }

    @Test
    fun membershipGaugesShowValueOnly() {
        // اعداد اسکرین‌شات کیانا: ۷ جلسه از ۸، ۶۶- روز از ۳۰ — وب فقط مقدار را نشان می‌دهد.
        val sessions = membershipGauge(7, 8)
        assertEquals("7", sessions.display)
        assertEquals(0.875f, sessions.pct, 0.001f)
        val days = membershipGauge(-66, 30)
        assertEquals("-66", days.display)
        assertEquals(0f, days.pct, 0.001f)
        // مقدار ناموجود «—» است، نه «از کل».
        val missing = membershipGauge(null, null)
        assertEquals("—", missing.display)
        assertEquals(0f, missing.pct, 0.001f)
    }

    @Test
    fun panelSubFillMatchesWeb() {
        // ۶۲ روز باقی‌مانده‌ی کیانا (فرض کل ۹۰): پرشدن ~۰٫۶۸۹، برچسب «روزِ باقی‌مانده».
        val normal = panelSubFill(62, 90)
        assertEquals(62f / 90f, normal.pct, 0.001f)
        assertEquals(PanelFillVariant.NORMAL, normal.variant)
        assertEquals("62", normal.numText)
        assertEquals("روزِ باقی‌مانده", normal.label)
        // نامحدود (مقدار ثبت نشده): پر، سبز، ∞.
        val unlimited = panelSubFill(null, null)
        assertEquals(1f, unlimited.pct, 0.001f)
        assertEquals(PanelFillVariant.UNLIMITED, unlimited.variant)
        assertEquals("∞", unlimited.numText)
        assertEquals("اشتراکِ پنل", unlimited.label)
        // تمام‌شده: حداقل پرشدن ۰٫۰۵ و عدد ۰.
        val expired = panelSubFill(0, 30)
        assertEquals(0.05f, expired.pct, 0.001f)
        assertEquals(PanelFillVariant.EXPIRED, expired.variant)
        assertEquals("0", expired.numText)
        assertEquals("اشتراکِ پنل تمام‌شده", expired.label)
        // رو به اتمام (۳ روز یا کمتر): گرادیان قرمز-نارنجی.
        val low = panelSubFill(2, 30)
        assertEquals(PanelFillVariant.LOW, low.variant)
        assertEquals("روزِ باقی‌مانده", low.label)
    }

    @Test
    fun readinessSubMatchesWeb() {
        assertEquals("هنوز ثبت نشده", readinessDashSub(null, null))
        assertEquals("85/100 — عالی", readinessDashSub(85, "عالی"))
    }
}
