package ir.petropro.app

import ir.petropro.app.core.REQ_DEFAULT_GENDER
import ir.petropro.app.ui.components.REQ_GENDER_TOGGLE_HEIGHT
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۶ — بلوک جنسیت/سن/قد/وزن فرم آنالیز بدن دقیقاً مثل وب
 * (‏RENDERERS.request‏، .req-grid در موبایل ۲ ستونه):
 * وب جنسیت را خانه‌ی چهارم گرید می‌گذارد (کنار وزن) با کلید دوگزینه‌ای ۴۲px و
 * پیش‌فرض زن؛ اندروید آن را بخش جداگانه با چیپ‌های لیمویی می‌داد و پیش‌فرضش مرد بود.
 */
class V01346ParityTest {

    @Test
    fun baGenderAgeHeightWeightMatchWeb() {
        // پیش‌فرض جنسیت وب: زن (دکمه‌ی زن selected و input مخفی rq_gender=female).
        assertEquals("female", REQ_DEFAULT_GENDER)
        // ارتفاع کلید دوگزینه‌ای جنسیت وب (.req-gender-toggle: ‏height:42px‏).
        assertEquals(42f, REQ_GENDER_TOGGLE_HEIGHT.value, 0.01f)
    }
}
