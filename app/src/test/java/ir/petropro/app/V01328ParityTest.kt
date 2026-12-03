package ir.petropro.app

import ir.petropro.app.core.builderFieldOrder
import ir.petropro.app.core.builderFieldsGapDp
import ir.petropro.app.core.builderMainGapDp
import ir.petropro.app.core.builderThumbBadgeHeightDp
import ir.petropro.app.core.builderThumbBadgeWidthDp
import ir.petropro.app.core.builderThumbHeightDp
import ir.petropro.app.core.builderThumbWidthDp
import ir.petropro.app.core.builderTopGapDp
import ir.petropro.app.core.setRecordShowsPendingRow
import ir.petropro.app.core.setRecordTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۸ — چیدمان کارت سازنده + تیکِ مودال سوابق ست در نمای تمرین:
 * .pex-top و .item-thumb در css.css:1424/1487 و drawItems در app_js.js:7020
 * (و baSuggest در app_js.js:8589)، و ضربه روی تیک در app_js.js:7805 با
 * openSetRecordModal در app_js.js:1003.
 */
class V01328ParityTest {

    @Test
    fun builderThumbSizeMatchesWeb() {
        // وب: عرض ۱۲۶px با نسبت ۱۱۲/۱۳۴ (css.css:1424)؛ با زوم ۰٫۹ کارت
        // (.pex-card-wrap در css.css:1736) می‌شود ۱۱۳dp — همان قرارداد PexImage.
        assertEquals(113, builderThumbWidthDp())
        assertEquals(135, builderThumbHeightDp(113))
        // نسبت حفظ می‌شود: ۱۱۳/۱۳۵ ≈ ۱۱۲/۱۳۴.
        assertEquals(112.0 / 134.0, 113.0 / builderThumbHeightDp(113), 0.01)
    }

    @Test
    fun builderGapsMatchWebZoom() {
        // .pex-top gap 10px (css.css:1487)، .item-main gap 8px (css.css:1488)،
        // .item-fields gap 6px (css.css:1447) — همه با زوم ۰٫۹ وب.
        assertEquals(9, builderTopGapDp())
        assertEquals(7, builderMainGapDp())
        assertEquals(5, builderFieldsGapDp())
    }

    @Test
    fun builderThumbBadgeMatchesWeb() {
        // نشان ویرایش روی تصویر (.item-thumb-edit-badge در css.css:1436):
        // ۲۸×۲۶px وب با زوم ۰٫۹ می‌شود ۲۵×۲۳dp.
        assertEquals(25, builderThumbBadgeWidthDp())
        assertEquals(23, builderThumbBadgeHeightDp())
    }

    @Test
    fun builderFieldOrderMatchesWeb() {
        // ترتیب فیلدهای .item-fields وب (app_js.js:7053 و app_js.js:8617):
        // ست، تکرار، وزنه، تایم‌ست — در RTL فرزند اول راست است، پس ردیف اول
        // «ست راست، تکرار چپ» و ردیف دوم «وزنه راست، تایم‌ست چپ».
        assertEquals(listOf("sets", "reps", "weight_kg", "set_time_seconds"), builderFieldOrder())
    }

    @Test
    fun setRecordModalTitleAndPendingRowMatchWeb() {
        // عنوان مودال وب (app_js.js:1011) و ردیف «در صف همگام‌سازی» که فقط
        // برای ستِ تأییدنشده (pending) می‌آید (app_js.js:1023).
        assertEquals("سوابق ست 3", setRecordTitle(3))
        assertTrue(setRecordShowsPendingRow(true))
        assertFalse(setRecordShowsPendingRow(false))
    }
}
