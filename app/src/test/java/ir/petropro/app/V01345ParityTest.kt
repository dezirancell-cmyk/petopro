package ir.petropro.app

import ir.petropro.app.ui.components.PEX_LINE_HEIGHT_FACTOR
import ir.petropro.app.ui.components.PEX_MUSCLE_TAG_FONT_SIZE
import ir.petropro.app.ui.components.PEX_MUSCLE_TAG_PADDING
import ir.petropro.app.ui.components.PEX_NUM_FONT_SIZE
import ir.petropro.app.ui.components.PEX_STAT_LABEL_FONT_SIZE
import ir.petropro.app.ui.components.PEX_STAT_NUM_FONT_SIZE
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۵ — ارتفاع خط متن‌های کارت حرکت و وسط‌چین بودن آیکون Tabler:
 * ‏Text‏ اندروید اگر lineHeight نگیرد، ۲۴sp ثابت را از bodyLarge ماتریال۳ به ارث می‌برد —
 * تگ «شکم» ۷۰px بلند می‌شد (وب ۴۶px)، آیکون تاریخچه و «+» از وسط می‌افتادند و پایین «+»
 * در مودال ثبت ست بریده می‌شد (به شکل ⊥). وب line-height:normal دارد، یعنی ارتفاع خط
 * طبیعی فونت (Vazirmatn ‏1.5625×‏، Tabler ‏1em‏).
 */
class V01345ParityTest {

    @Test
    fun pexCardLineHeightsMatchWeb() {
        // ارتفاع خط طبیعی Vazirmatn (hhea ‏2100/-1100‏ روی ‏2048‏).
        assertEquals(1.5625f, PEX_LINE_HEIGHT_FACTOR, 0.0001f)
        // تگ عضله: خط ۸٫۵۵ × ۱٫۵۶۲۵ = ۱۳٫۳۶sp؛ پیل = خط + پدینگ ۹ + حاشیه ۲٫۷ = ۲۵٫۱dp (وب).
        assertEquals(13.36f, (PEX_MUSCLE_TAG_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR).value, 0.01f)
        val tagPillHeight = (PEX_MUSCLE_TAG_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR).value +
            PEX_MUSCLE_TAG_PADDING.calculateTopPadding().value +
            PEX_MUSCLE_TAG_PADDING.calculateBottomPadding().value + 2 * 1.35f
        assertEquals(25.06f, tagPillHeight, 0.05f)
        // برچسب و عدد کاشی آمار با همان ضریب طبیعی.
        assertEquals(13.36f, (PEX_STAT_LABEL_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR).value, 0.01f)
        assertEquals(25.31f, (PEX_STAT_NUM_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR).value, 0.01f)
        // شمارنده‌ی ست: خط ۱۱٫۷ × ۱٫۵۶۲۵ = ۱۸٫۲۸sp، زیر minHeight ‏20dp‏ نشان وب.
        assertEquals(18.28f, (PEX_NUM_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR).value, 0.01f)
    }
}
