package ir.petropro.app

import ir.petropro.app.ui.components.PEX_CARD_BORDER_WIDTH
import ir.petropro.app.ui.components.PEX_HIST_MARGIN_START
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۴ — تگ عضله، دکمه‌ی تاریخچه و دکمه‌ی «+» در کارت حرکت (css.css:1739-1789):
 * تگ در ۰٫۱۳٫۴۳ به اندازه‌ی وب رسید (فونت ۸٫۵۵، پدینگ ۱۲٫۶×۴٫۵)؛ این تست
 * حاشیه‌ی ۱٫۵px وب (× ۰٫۹) و فاصله‌ی اضافه‌ی دکمه‌ی تاریخچه از دکمه‌ی آسیب
 * (margin-left:3px در css.css:1742) را می‌سنجد.
 */
class V01344ParityTest {

    @Test
    fun pexTagHistoryAndAddButtonMatchWeb() {
        // حاشیه‌ی ۱٫۵px وب × ۰٫۹ برای تگ عضله، دکمه‌ی تاریخچه، دکمه‌ی «+» و تیک ست.
        assertEquals(1.35f, PEX_CARD_BORDER_WIDTH.value)
        // فاصله‌ی اضافه‌ی دکمه‌ی تاریخچه از دکمه‌ی آسیب: ‏margin-left:3px‏ × ۰٫۹.
        assertEquals(2.7f, PEX_HIST_MARGIN_START.value)
    }
}
