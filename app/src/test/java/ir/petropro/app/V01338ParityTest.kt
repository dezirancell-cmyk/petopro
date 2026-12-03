package ir.petropro.app

import ir.petropro.app.core.REQ_DEFAULT_AGE
import ir.petropro.app.core.REQ_DEFAULT_DAYS
import ir.petropro.app.core.REQ_DEFAULT_EQUIPMENT
import ir.petropro.app.core.REQ_DEFAULT_GENDER
import ir.petropro.app.core.REQ_DEFAULT_HEIGHT
import ir.petropro.app.core.REQ_DEFAULT_HIP
import ir.petropro.app.core.REQ_DEFAULT_NECK
import ir.petropro.app.core.REQ_DEFAULT_WAIST
import ir.petropro.app.core.REQ_DEFAULT_WEIGHT
import ir.petropro.app.core.reqActivityLevel
import ir.petropro.app.core.reqGoalType
import ir.petropro.app.core.reqLimitationsToggle
import ir.petropro.app.core.reqStepperNext
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۳۸ — فرم «درخواست برنامه» وب (RENDERERS.request در app_js.js:8957):
 * مقادیر پیش‌فرض، نگاشت‌های محاسبه‌ی آنالیز بدن، رفتار انحصاری «بدون محدودیت»
 * و قدم‌زننده‌ی عددی.
 */
class V01338ParityTest {

    @Test
    fun defaultsMatchWeb() {
        assertEquals(25, REQ_DEFAULT_AGE)
        assertEquals(170.0, REQ_DEFAULT_HEIGHT, 0.0)
        assertEquals(65.0, REQ_DEFAULT_WEIGHT, 0.0)
        assertEquals("female", REQ_DEFAULT_GENDER)
        assertEquals(3, REQ_DEFAULT_DAYS)
        assertEquals(setOf("full_gym"), REQ_DEFAULT_EQUIPMENT)
        assertEquals(80.0, REQ_DEFAULT_WAIST, 0.0)
        assertEquals(38.0, REQ_DEFAULT_NECK, 0.0)
        assertEquals(95.0, REQ_DEFAULT_HIP, 0.0)
    }

    @Test
    fun activityAndGoalMappingsMatchWeb() {
        assertEquals("sedentary", reqActivityLevel("1"))
        assertEquals("light", reqActivityLevel("2"))
        assertEquals("moderate", reqActivityLevel("3"))
        assertEquals("active", reqActivityLevel("4"))
        assertEquals("very_active", reqActivityLevel("5"))
        assertEquals("sedentary", reqActivityLevel(""))
        assertEquals("lose_fat", reqGoalType("cut"))
        assertEquals("build_muscle", reqGoalType("bulk"))
        assertEquals("maintain", reqGoalType("maintain"))
        assertEquals("recomposition", reqGoalType("recomp"))
        assertEquals("maintain", reqGoalType(""))
    }

    @Test
    fun limitationsNoneIsExclusive() {
        assertEquals(setOf("none"), reqLimitationsToggle(emptySet(), "none"))
        assertEquals(setOf("low_back"), reqLimitationsToggle(setOf("none"), "low_back"))
        assertEquals(setOf("none"), reqLimitationsToggle(setOf("low_back", "knee"), "none"))
        assertEquals(emptySet<String>(), reqLimitationsToggle(setOf("low_back"), "low_back"))
        assertEquals(setOf("low_back", "knee"), reqLimitationsToggle(setOf("low_back"), "knee"))
    }

    @Test
    fun stepperNextMatchesWeb() {
        // مقدار نامعتبر → ‏0 + dir*step و سپس محدود به حداقل.
        assertEquals(8.0, reqStepperNext(null, 1, 1.0, 8.0, 100.0), 0.0)
        assertEquals(26.0, reqStepperNext(25.0, 1, 1.0, 8.0, 100.0), 0.0)
        assertEquals(100.0, reqStepperNext(100.0, 1, 1.0, 8.0, 100.0), 0.0)
        assertEquals(8.0, reqStepperNext(8.0, -1, 1.0, 8.0, 100.0), 0.0)
        assertEquals(66.0, reqStepperNext(65.0, 1, 1.0, 30.0, 300.0), 0.0)
        // 170.0 + 0.1 در دودویی 170.10000000000002 است؛ وب آن را به 170.1 گرد می‌کند.
        assertEquals(170.1, reqStepperNext(170.0, 1, 0.1, 100.0, 250.0), 0.0)
    }
}
