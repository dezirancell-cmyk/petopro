package ir.petropro.app

import ir.petropro.app.core.formatKg
import ir.petropro.app.core.isLearningValueValid
import ir.petropro.app.core.learningSampleTier
import ir.petropro.app.core.learningTierLabel
import ir.petropro.app.core.roundToStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۲ — یادگیریِ داده‌محور مدیر (RENDERERS.learning در app.js +
 * compute_learning_insights در app_py.py:1075): وضعیت داده (tier)، گردکردن مقدار
 * به نزدیک‌ترین گام، اعتبارسنجی بازه، و نمایش عدد کیلوگرم.
 * مقادیر با ورود زنده‌ی مدیر سیستم در ۲۰۲۶-۱۲-۰۲ بررسی شد (۰ نمونه، حداقلِ لازم ۲۰،
 * مقدارِ فعلی ۲٫۵، بازه ۰٫۵ تا ۱۰، گام ۰٫۵).
 */
class V01322ParityTest {

    @Test
    fun learningSampleTierMatchesServer() {
        // LEARNING_SAMPLE_TIERS: ناکافی <۱۰، در حال جمع‌آوری ۱۰–۱۹، قابل‌اعتماد ≥۲۰.
        assertEquals("insufficient", learningSampleTier(0))
        assertEquals("insufficient", learningSampleTier(9))
        assertEquals("gathering", learningSampleTier(10))
        assertEquals("gathering", learningSampleTier(19))
        assertEquals("reliable", learningSampleTier(20))
        assertEquals("reliable", learningSampleTier(100))
    }

    @Test
    fun learningTierLabelsMatchWeb() {
        assertEquals("داده‌ی ناکافی", learningTierLabel("insufficient"))
        assertEquals("در حالِ جمع‌آوری", learningTierLabel("gathering"))
        assertEquals("قابلِ‌اعتماد", learningTierLabel("reliable"))
    }

    @Test
    fun roundToStepMatchesServer() {
        // سرور: steps = round((value - min) / step)؛ value = min + steps * step.
        assertEquals(2.5, roundToStep(2.73, 0.5, 0.5), 0.0)
        assertEquals(3.0, roundToStep(2.8, 0.5, 0.5), 0.0)
        assertEquals(2.5, roundToStep(2.5, 0.5, 0.5), 0.0)
        assertEquals(0.5, roundToStep(0.74, 0.5, 0.5), 0.0)
        assertEquals(10.0, roundToStep(10.0, 0.5, 0.5), 0.0)
    }

    @Test
    fun learningValueValidationMatchesServer() {
        // سرور: مقدار باید بین min تا max باشد (بازه‌ی weight_increment_kg: ۰٫۵ تا ۱۰).
        assertTrue(isLearningValueValid(0.5, 0.5, 10.0))
        assertTrue(isLearningValueValid(10.0, 0.5, 10.0))
        assertTrue(isLearningValueValid(2.5, 0.5, 10.0))
        assertFalse(isLearningValueValid(0.4, 0.5, 10.0))
        assertFalse(isLearningValueValid(10.5, 0.5, 10.0))
    }

    @Test
    fun formatKgMatchesWeb() {
        // وب اعداد را خام (رقم لاتین) می‌نویسد؛ 2.0 → «2».
        assertEquals("2.5", formatKg(2.5))
        assertEquals("2", formatKg(2.0))
        assertEquals("0.5", formatKg(0.5))
        assertEquals("10", formatKg(10.0))
    }
}
