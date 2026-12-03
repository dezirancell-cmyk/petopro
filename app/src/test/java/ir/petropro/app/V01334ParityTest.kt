package ir.petropro.app

import ir.petropro.app.core.ProgramTab
import ir.petropro.app.core.dayCaloriesSum
import ir.petropro.app.core.resolveSelectedProgramId
import ir.petropro.app.core.trainingDayHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۳۴ — «برنامه من» وب (RENDERERS.myprogram در app_js.js:8906 + render در
 * app_js.js:7396): تب‌های برنامه، انتخاب برنامه‌ی پیش‌فرض، سرِ روز (کالری و درصد و
 * دکمه‌ی «امروز انجام شد») — مثل اسکرین‌شات وب کیانا (۳ برنامه، روز اول ۳۳٪ و 2.5 kcal).
 */
class V01334ParityTest {

    @Test
    fun selectionKeepsValidChoice() {
        // تبِ انتخاب‌شده وقتی هنوز در فهرست برنامه‌های فعال هست می‌ماند (app_js.js:7396).
        val programs = listOf(
            ProgramTab(3, "برنامه حرکات اصلاحی", true),
            ProgramTab(2, "برنامه جدید", true),
            ProgramTab(1, "3 روزه حجم", true),
        )
        assertEquals(2, resolveSelectedProgramId(programs, 2))
    }

    @Test
    fun selectionFallsBackToNewestActive() {
        // انتخابِ قبلی اگر دیگر در فهرست نیست (یا اصلاً انتخابی نشده)، پیش‌فرض روی
        // جدیدترین برنامه‌ی فعال می‌رود — اولین عضوِ فهرستِ مرتب‌شده‌ی سرور.
        val programs = listOf(
            ProgramTab(3, "برنامه حرکات اصلاحی", true),
            ProgramTab(2, "برنامه جدید", true),
            ProgramTab(1, "3 روزه حجم", true),
        )
        assertEquals(3, resolveSelectedProgramId(programs, 99))
        assertEquals(3, resolveSelectedProgramId(programs, null))
        // برنامه‌ی غیرفعالِ اولِ فهرست رد می‌شود.
        val withInactiveFirst = listOf(
            ProgramTab(4, "برنامه قدیمی", false),
            ProgramTab(3, "برنامه حرکات اصلاحی", true),
        )
        assertEquals(3, resolveSelectedProgramId(withInactiveFirst, null))
    }

    @Test
    fun selectionEmptyWhenNoActive() {
        assertNull(resolveSelectedProgramId(emptyList(), null))
        assertNull(resolveSelectedProgramId(listOf(ProgramTab(1, "قدیمی", false)), null))
    }

    @Test
    fun caloriesSumMatchesWeb() {
        // dayCalories وب (app_js.js:7327): جمع کالریِ ست‌های ثبت‌شده، گرد به یک رقم اعشار.
        assertEquals(2.5, dayCaloriesSum(listOf(2.5)), 0.0)
        assertEquals(2.5, dayCaloriesSum(listOf(1.0, 1.5)), 0.0)
        assertEquals(2.6, dayCaloriesSum(listOf(2.56)), 0.0)
        assertEquals(0.0, dayCaloriesSum(emptyList()), 0.0)
        assertEquals(1.0, dayCaloriesSum(listOf(null, 1.0)), 0.0)
    }

    @Test
    fun dayHeaderMatchesWeb() {
        // روز اولِ کیانا در وب: ۶ ست، ۲ ست انجام‌شده → ۳۳٪ + نشان کالری 2.5 kcal.
        val first = trainingDayHeader(totalSets = 6, doneSets = 2, calories = 2.5)
        assertEquals(33, first.pct)
        assertEquals(false, first.showCompleteButton)
        assertEquals(2.5, first.calories, 0.0)
        // روز کامل یا روزِ بدون ست: به‌جای نشان درصد، دکمه‌ی «امروز انجام شد».
        val done = trainingDayHeader(totalSets = 6, doneSets = 6, calories = 0.0)
        assertEquals(100, done.pct)
        assertEquals(true, done.showCompleteButton)
        val empty = trainingDayHeader(totalSets = 0, doneSets = 0, calories = 0.0)
        assertEquals(0, empty.pct)
        assertEquals(true, empty.showCompleteButton)
    }
}
