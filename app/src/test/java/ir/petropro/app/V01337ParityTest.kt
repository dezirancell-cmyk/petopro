package ir.petropro.app

import ir.petropro.app.core.baPhotoSource
import ir.petropro.app.core.pathLabel
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۳۷ — صفحه‌ی «آنالیز بدن» وب (baAnalysisResultCore در app_js.js:8348):
 * برچسب مسیر با همان ایموجی‌های BA_PATH_LABELS، و عکس نتیجه با اولویت عکس آپلودی
 * کاربر وگرنه تصویر نمونه‌ی فرم بدن.
 */
class V01337ParityTest {

    @Test
    fun pathLabelsMatchWebWithEmojis() {
        assertEquals("🔥 کاهش چربی (Fat Loss)", pathLabel("fat_loss"))
        assertEquals("💪 افزایش عضله (Muscle Gain)", pathLabel("muscle_gain"))
        assertEquals("🔄 ریکامپوزیشن بدن", pathLabel("recomposition"))
        assertEquals("⚖️ حفظ وضعیت فعلی", pathLabel("maintenance"))
        assertEquals("—", pathLabel(null))
        assertEquals("custom_path", pathLabel("custom_path"))
    }

    @Test
    fun photoSourcePrefersUploadedPhoto() {
        // عکس آپلودشده‌ی کاربر بر تصویر نمونه‌ی فرم بدن اولویت دارد.
        assertEquals(
            "/uploads/ba/photo123.jpg",
            baPhotoSource("/uploads/ba/photo123.jpg", "female", "female_fit"),
        )
        // بدون عکس آپلودی (یا رشته‌ی خالی) → تصویر نمونه‌ی فرم بدن.
        assertEquals(
            "/static/body-types/female/fit.webp",
            baPhotoSource(null, "female", "female_fit"),
        )
        assertEquals(
            "/static/body-types/female/fit.webp",
            baPhotoSource("   ", "female", "female_fit"),
        )
        assertEquals(null, baPhotoSource(null, "female", null))
    }
}
