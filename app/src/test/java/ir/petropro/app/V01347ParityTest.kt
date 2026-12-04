package ir.petropro.app

import ir.petropro.app.core.REQ_BODY_TYPES
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۷ — تصاویر فرم بدن با تغییر جنسیت عوض می‌شوند و نام فایل‌ها مثل وب است:
 * ‏AssetImage‏ برچسب ImageView را با مسیر فایل به‌روز می‌کرد؛ وقتی جنسیت عوض می‌شد، مسیر
 * زودتر از بایت‌ها عوض می‌شد و وقتی بایت‌های تازه می‌رسیدند برچسب با مسیر برابر بود و
 * ‏Glide‏ دوباره بار نمی‌کرد — تصویر یک قدم عقب می‌ماند (با زن، تصاویر مرد). حالا برچسب
 * خودِ بایت‌هاست، پس هر بایت تازه‌ای بار می‌شود. همچنین نام فایل وب خط تیره دارد
 * (‏slightly-high.webp‏، ‏very-high.webp‏) در حالی که شناسه‌ی سرور خط زیر دارد.
 */
class V01347ParityTest {

    @Test
    fun bodyTypeImageFilesMatchWeb() {
        // نام فایل وب (BA_BODY_TYPES): ‏slightly-high‏ و ‏very-high‏ با خط تیره.
        val byKey = REQ_BODY_TYPES.associateBy { it.first }
        assertEquals("slightly-high", byKey.getValue("slightly_high").second)
        assertEquals("very-high", byKey.getValue("very_high").second)
        assertEquals("lean", byKey.getValue("lean").second)
        // شناسه‌ی سرور همان کلید با خط زیر می‌ماند (‏male_slightly_high‏).
        assertEquals("male_slightly_high", "male_" + byKey.getValue("slightly_high").first)
        assertEquals("female_very_high", "female_" + byKey.getValue("very_high").first)
        assertEquals(6, REQ_BODY_TYPES.size)
    }
}
