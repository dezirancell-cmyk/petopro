package ir.petropro.app

import ir.petropro.app.ui.components.PexNotchShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۱۳ — بریدگی گوشه‌ی بالا-چپ کارت حرکت وب (pexNotchClipPath در app.js):
 * نقاط منحنی بریدگی باید دقیقاً همان ۱۱۳ نقطه‌ی PEX_NOTCH_PTS وب باشند؛
 * از (66.7, 0) روی لبه‌ی بالا تا (0, 66.3) روی لبه‌ی چپ.
 */
class V01313ParityTest {

    @Test
    fun notchPointsMatchWeb() {
        val pts = PexNotchShape.notchPts
        assertEquals(113, pts.size)
        // نقطه‌ی اول روی لبه‌ی بالا، نقطه‌ی آخر روی لبه‌ی چپ.
        assertEquals(66.7f, pts.first().first, 0.01f)
        assertEquals(0f, pts.first().second, 0.01f)
        assertEquals(0f, pts.last().first, 0.01f)
        assertEquals(66.3f, pts.last().second, 0.01f)
        // منحنی یکنواخت به چپ-پایین می‌رود: x کم نمی‌شود به‌عقب، y زیاد نمی‌شود به‌عقب.
        for (i in 1 until pts.size) {
            assertTrue(pts[i].first <= pts[i - 1].first + 0.01f)
            assertTrue(pts[i].second >= pts[i - 1].second - 0.01f)
        }
        // بریدگی ~۶۷×۶۶ پیکسل CSS است — نه یک گوشه‌ی گرد کوچک.
        assertTrue(pts.first().first > 60f)
        assertTrue(pts.last().second > 60f)
    }
}
