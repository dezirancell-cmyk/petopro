package ir.petropro.app

import androidx.compose.ui.unit.LayoutDirection
import ir.petropro.app.ui.components.HEATMAP_TOGGLE_FONT_SIZE
import ir.petropro.app.ui.components.PERIOD_TOGGLE_PADDING
import ir.petropro.app.ui.components.VIEW_TOGGLE_PADDING
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۲ — شش دکمه‌ی بالای هیت‌مپ عضلانی در «پیشرفت من» (css.css:342-353):
 * هر دو گروه 12px بولد با شعاع 9px؛ بازه‌ی زمانی padding عمودی 7px و افقی 6px،
 * نما 6px در همه‌ی جهت‌ها؛ فعالِ بازه گرادیانی و فعالِ نما Panel2 با حاشیه‌ی آبی است.
 */
class V01342ParityTest {

    @Test
    fun heatmapToggleSizesMatchWeb() {
        assertEquals(12f, HEATMAP_TOGGLE_FONT_SIZE.value)
        assertEquals(7f, PERIOD_TOGGLE_PADDING.calculateTopPadding().value)
        assertEquals(7f, PERIOD_TOGGLE_PADDING.calculateBottomPadding().value)
        assertEquals(6f, PERIOD_TOGGLE_PADDING.calculateLeftPadding(LayoutDirection.Ltr).value)
        assertEquals(6f, PERIOD_TOGGLE_PADDING.calculateRightPadding(LayoutDirection.Ltr).value)
        assertEquals(6f, VIEW_TOGGLE_PADDING.calculateTopPadding().value)
        assertEquals(6f, VIEW_TOGGLE_PADDING.calculateBottomPadding().value)
        assertEquals(6f, VIEW_TOGGLE_PADDING.calculateLeftPadding(LayoutDirection.Ltr).value)
        assertEquals(6f, VIEW_TOGGLE_PADDING.calculateRightPadding(LayoutDirection.Ltr).value)
    }
}
