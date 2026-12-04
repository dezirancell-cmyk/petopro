package ir.petropro.app

import androidx.compose.ui.unit.LayoutDirection
import ir.petropro.app.ui.components.PEX_MUSCLE_TAG_FONT_SIZE
import ir.petropro.app.ui.components.PEX_MUSCLE_TAG_PADDING
import ir.petropro.app.ui.components.PEX_NUM_FONT_SIZE
import ir.petropro.app.ui.components.PEX_SETTICK_GAP
import ir.petropro.app.ui.components.PEX_STATS_GAP
import ir.petropro.app.ui.components.PEX_STAT_ICON_SIZE
import ir.petropro.app.ui.components.PEX_STAT_LABEL_FONT_SIZE
import ir.petropro.app.ui.components.PEX_STAT_NUM_FONT_SIZE
import ir.petropro.app.ui.components.PEX_TITLE_FONT_SIZE
import ir.petropro.app.ui.components.PEX_WARMUP_FONT_SIZE
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۳ — المان‌های کارت حرکت در «برنامه من» (css.css:1736-1790):
 * کارت وب `zoom:.9` دارد، پس همه‌ی اندازه‌های پیکسلی‌اش در ۰٫۹ ضرب شده‌اند؛
 * پیش از این چند اندازه با پیکسل خام وب آمده بود (عنوان ۱۶، تگ ۹٫۵، آیکون/عدد
 * کاشی ۲۳/۱۸) و کارت در اسکرین‌شات بلندتر بود و عنوانش زودتر بریده می‌شد.
 * فاصله‌ی تیک‌های ست هم مثل وب از فاصله‌ی دکمه‌ی «+» جداست (۵px در برابر ۷px).
 */
class V01343ParityTest {

    @Test
    fun pexCardElementsMatchWeb() {
        // عنوان (.pex-title ‏16px‏)، تگ عضله (.pex-muscle-tag ‏9.5px‏ + padding ‏5px 14px‏)،
        // گرم‌کردن (.pex-warmup-badge ‏9px‏).
        assertEquals(14.4f, PEX_TITLE_FONT_SIZE.value)
        assertEquals(8.55f, PEX_MUSCLE_TAG_FONT_SIZE.value)
        assertEquals(12.6f, PEX_MUSCLE_TAG_PADDING.calculateLeftPadding(LayoutDirection.Ltr).value)
        assertEquals(12.6f, PEX_MUSCLE_TAG_PADDING.calculateRightPadding(LayoutDirection.Ltr).value)
        assertEquals(4.5f, PEX_MUSCLE_TAG_PADDING.calculateTopPadding().value)
        assertEquals(4.5f, PEX_MUSCLE_TAG_PADDING.calculateBottomPadding().value)
        assertEquals(8.1f, PEX_WARMUP_FONT_SIZE.value)
        // کاشی آمار (.pex-stat: آیکون ‏23px‏، برچسب ‏9.5px‏، عدد ‏18px‏) و فاصله‌ی کاشی‌ها (‏5px‏).
        assertEquals(20.7f, PEX_STAT_ICON_SIZE.value)
        assertEquals(8.55f, PEX_STAT_LABEL_FONT_SIZE.value)
        assertEquals(16.2f, PEX_STAT_NUM_FONT_SIZE.value)
        assertEquals(4.5f, PEX_STATS_GAP.value)
        // شمارنده‌ی ست (.pex-num ‏13px‏) و فاصله‌ی تیک‌ها (.pex-setticks ‏5px‏).
        assertEquals(11.7f, PEX_NUM_FONT_SIZE.value)
        assertEquals(4.5f, PEX_SETTICK_GAP.value)
    }
}
