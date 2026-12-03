package ir.petropro.app

import ir.petropro.app.core.dayDonePct
import ir.petropro.app.core.doneNumsForItem
import ir.petropro.app.core.nextSetNumber
import ir.petropro.app.core.setRecordValueText
import ir.petropro.app.core.toggleDoneKeys
import ir.petropro.app.core.weekDoneKey
import ir.petropro.app.core.weekEditBannerText
import ir.petropro.app.core.weekEditProgressTitle
import ir.petropro.app.core.weekPct
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۷ — ویرایش هفته (RENDERERS._myprogramTraining در حالت editWeekId در
 * app_js.js:7264 + POST /api/weeks/{id}/toggle در app_py.py:8458 + openSetRecordModal
 * در app_js.js:1003): بنر و عنوان کارت پیشرفت، کلیدهای doneSet، درصد هفته/روز،
 * شماره‌ی ست بعدی و متن «وزنه × تکرار» مودال سوابق ست.
 */
class V01327ParityTest {

    @Test
    fun bannerAndProgressTitleMatchWeb() {
        // بنر (app_js.js:7427) و عنوان کارت پیشرفت (app_js.js:7540) — شماره‌ی هفته لاتین است.
        assertEquals("در حال ویرایش هفته 3 — تغییرات بلافاصله ذخیره می‌شود", weekEditBannerText(3))
        assertEquals("پیشرفت هفته 3", weekEditProgressTitle(3))
    }

    @Test
    fun doneKeysAndToggleMatchWeb() {
        // کلید doneSet وب itemId:setNumber است (app_js.js:7671).
        assertEquals("12:3", weekDoneKey(12, 3))
        val keys = setOf("12:1", "12:2")
        assertEquals(setOf("12:1", "12:2", "12:3"), toggleDoneKeys(keys, "12:3"))
        assertEquals(setOf("12:2"), toggleDoneKeys(keys, "12:1"))
        // پیشوندِ itemId با «:» جدا می‌شود؛ ست‌های حرکت ۱۲ با حرکت ۱ قاطی نمی‌شوند،
        // ولی ستِ ۱۰ همان حرکت ۱۲ شمرده می‌شود (itemDoneNums وب: پیشوند + عدد، مرتب عددی).
        assertEquals(listOf(1, 2, 10), doneNumsForItem(setOf("12:1", "1:5", "12:2", "12:10"), 12))
        assertEquals(listOf(5), doneNumsForItem(setOf("12:1", "1:5", "12:2"), 1))
        assertEquals(emptyList<Int>(), doneNumsForItem(emptySet(), 7))
    }

    @Test
    fun weekPctMatchesServerPythonRound() {
        // فرمول سرور (app_py.py:8510): round(len(done_keys) / total_sets * 100).
        assertEquals(0, weekPct(0, 10))
        assertEquals(75, weekPct(3, 4))
        assertEquals(100, weekPct(10, 10))
        assertEquals(0, weekPct(5, 0))
        // گردکردنِ round-half-even پایتون: ۱۲٫۵ → ۱۲ و ۳۷٫۵ → ۳۸.
        assertEquals(12, weekPct(1, 8))
        assertEquals(38, weekPct(3, 8))
    }

    @Test
    fun dayDonePctMatchesWeb() {
        // dayTotals وب (app_js.js:7340): Math.round با سقف ۱۰۰؛ total صفر → صفر.
        assertEquals(0, dayDonePct(0, 0))
        assertEquals(33, dayDonePct(3, 1))
        assertEquals(67, dayDonePct(3, 2))
        assertEquals(100, dayDonePct(4, 4))
        assertEquals(100, dayDonePct(2, 5))
    }

    @Test
    fun nextSetNumberMatchesWeb() {
        // حلقه‌ی nextSetNum وب (app_js.js:7506): اولین شماره‌ی خالی از ۱.
        assertEquals(1, nextSetNumber(emptyList()))
        assertEquals(2, nextSetNumber(listOf(1)))
        assertEquals(1, nextSetNumber(listOf(2, 3)))
        assertEquals(4, nextSetNumber(listOf(1, 2, 3)))
    }

    @Test
    fun setRecordValueTextMatchesWeb() {
        // متن valTxt در openSetRecordModal (app_js.js:1003).
        assertEquals("50 کیلوگرم × 10 تکرار", setRecordValueText(50.0, 10))
        assertEquals("2.5 کیلوگرم × 8 تکرار", setRecordValueText(2.5, 8))
        assertEquals("12 تکرار", setRecordValueText(null, 12))
        assertEquals("20 کیلوگرم", setRecordValueText(20.0, null))
        assertEquals("—", setRecordValueText(null, null))
    }
}
