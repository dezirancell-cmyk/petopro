package ir.petropro.app

import ir.petropro.app.core.DEFAULT_BODYWEIGHT_KG
import ir.petropro.app.core.estimateSetCalories
import ir.petropro.app.core.formatCalories
import ir.petropro.app.core.setLogDefaults
import ir.petropro.app.core.stationFillFraction
import ir.petropro.app.core.stationLeftFraction
import ir.petropro.app.core.stationValueAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۱۶ — مودال «ثبت ست» وب (openSetLogModal در app.js):
 * فرمول کالریِ تخمینی (estimateSetCalories)، پیش‌فرض‌های مودال، و ریاضیِ
 * نوارِ ایستگاهیِ RPE/درد. مقادیر کالری با همان فرمول وب (در پایتون) محاسبه شده‌اند.
 */
class V01316ParityTest {

    @Test
    fun liveScreenshotCaloriesMatch() {
        // اسکرین‌شات زنده‌ی وب (مودال ثبت ستِ حرکت کششی اصلاحی کیانا):
        // بدون وزنه و تکرار، زمان ست ۳۰، استراحت ۲۰، RPE ۵، وزن بدن ۵۰ → کالری 2.5.
        assertEquals(2.5, estimateSetCalories(null, null, 30, 5, 20, 50.0), 0.0)
    }

    @Test
    fun weightedSetCalories() {
        // وزنه ۲۰، ۱۲ تکرار، ۶۰ ثانیه، RPE ۸، استراحت ۶۰، وزن بدن ۸۰ → 9.0.
        assertEquals(9.0, estimateSetCalories(20.0, 12, 60, 8, 60, 80.0), 0.0)
    }

    @Test
    fun noRestFactorWhenRestIsUnknown() {
        // بدون استراحتِ تجویزشده ضریب تراکم ۱ است: ۱۵ تکرار بدون وزنه/زمان → 0.7.
        assertEquals(0.7, estimateSetCalories(null, 15, null, 5, null, 70.0), 0.0)
    }

    @Test
    fun zeroRepsAndZeroTimeIsZeroCalories() {
        assertEquals(0.0, estimateSetCalories(0.0, 0, 0, 5, 60, 70.0), 0.0)
    }

    @Test
    fun rpeMovesMetFrom35To60() {
        // RPE ۱ → MET ۳٫۵؛ RPE ۱۰ → MET ۶٫۰ (بقیه‌ی ورودی‌ها یکسان).
        assertEquals(3.4, estimateSetCalories(10.0, 10, 45, 1, 90, 70.0), 0.0)
        assertEquals(5.7, estimateSetCalories(10.0, 10, 45, 10, 90, 70.0), 0.0)
    }

    @Test
    fun missingBodyWeightFallsBackTo70() {
        assertEquals(3.8, estimateSetCalories(null, 10, 30, 5, 45, null), 0.0)
        assertEquals(DEFAULT_BODYWEIGHT_KG, 70.0, 0.0)
    }

    @Test
    fun missingRpeFallsBackTo5() {
        assertEquals(3.2, estimateSetCalories(5.0, 8, 30, null, 30, 65.0), 0.0)
    }

    @Test
    fun shortRestRaisesCaloriesLongRestDoesNot() {
        // استراحت ۰ → ضریب ۱٫۳؛ استراحت ۱۲۰ ثانیه → ضریب ۱ (سقف ۹۰ ثانیه).
        assertEquals(4.4, estimateSetCalories(10.0, 10, 30, 7, 0, 70.0), 0.0)
        assertEquals(3.4, estimateSetCalories(10.0, 10, 30, 7, 120, 70.0), 0.0)
    }

    @Test
    fun caloriesFormatDropsTrailingZero() {
        assertEquals("2.5", formatCalories(2.5))
        assertEquals("3", formatCalories(3.0))
        assertEquals("0", formatCalories(0.0))
    }

    @Test
    fun defaultsPreferPreviousSetOverProgram() {
        // آخرین ست: وزنه ۱۲٫۵، تکرار ۱۰، زمان ۴۵، RPE ۷ — بر برنامه ارجح است.
        val d = setLogDefaults(
            prevWeightKg = 12.5, prevRepsDone = 10, prevSetTimeSeconds = 45, prevRpe = 7,
            programWeightKg = 10.0, programReps = "12-15", programSetTimeSeconds = 30,
        )
        assertEquals(12.5, d.weightKg, 0.0)
        assertEquals(45, d.setTimeSeconds)
        assertEquals(10, d.repsDone)
        assertEquals(7, d.rpe)
    }

    @Test
    fun defaultsFallBackToProgramThenWebDefaults() {
        // بدون ستِ قبلی: وزنه و زمان از برنامه؛ تکرار «12-15» → ۱۲؛ RPE → ۵.
        val d = setLogDefaults(
            prevWeightKg = null, prevRepsDone = null, prevSetTimeSeconds = null, prevRpe = null,
            programWeightKg = 10.0, programReps = "12-15", programSetTimeSeconds = 30,
        )
        assertEquals(10.0, d.weightKg, 0.0)
        assertEquals(30, d.setTimeSeconds)
        assertEquals(12, d.repsDone)
        assertEquals(5, d.rpe)
        // بدون هیچ‌چیز: وزنه ۵ و زمان ۶۰ (پیش‌فرض‌های وب) و تکرار خالی.
        val e = setLogDefaults(null, null, null, null, null, null, null)
        assertEquals(5.0, e.weightKg, 0.0)
        assertEquals(60, e.setTimeSeconds)
        assertNull(e.repsDone)
        assertEquals(5, e.rpe)
    }

    @Test
    fun prevRpeIsClampedTo1Through10() {
        val d = setLogDefaults(null, null, null, 99, null, null, null)
        assertEquals(10, d.rpe)
        // وب RPE را با max(1, min(10, rpe)) می‌بُرد: صفر هم ۱ می‌شود، نه ۵.
        val e = setLogDefaults(null, null, null, 0, null, null, null)
        assertEquals(1, e.rpe)
    }

    @Test
    fun rpeStationGeometryMatchesWeb() {
        // RPE ۵ از ۱ تا ۱۰: پرشدن (۵-۱)/۹ ≈ ۰٫۴۴۴؛ ایستگاه ۱ راست‌ترین (۱٫۰)،
        // ایستگاه ۱۰ چپ‌ترین (۰٫۰)؛ لمسِ وسطِ نوار ≈ مقدار ۶ (وب dir=rtl است).
        assertEquals(4f / 9f, stationFillFraction(5, 1, 10), 0.001f)
        assertEquals(1.0f, stationLeftFraction(1, 1, 10), 0.001f)
        assertEquals(0.0f, stationLeftFraction(10, 1, 10), 0.001f)
        assertEquals(0.0f, stationFillFraction(1, 1, 10), 0.001f)
        assertEquals(1.0f, stationFillFraction(10, 1, 10), 0.001f)
        assertEquals(5, stationValueAt(0.556f, 1, 10))
        assertEquals(1, stationValueAt(1.0f, 1, 10))
        assertEquals(10, stationValueAt(0.0f, 1, 10))
    }

    @Test
    fun painStationGeometryMatchesWeb() {
        // شدت درد ۰ تا ۱۰ (۱۱ ایستگاه): مقدار ۰ → پرشدن ۰؛ لمسِ راست‌ترین نقطه → ۰.
        assertEquals(0.0f, stationFillFraction(0, 0, 10), 0.001f)
        assertEquals(1.0f, stationLeftFraction(0, 0, 10), 0.001f)
        assertEquals(0.0f, stationLeftFraction(10, 0, 10), 0.001f)
        assertEquals(0, stationValueAt(1.0f, 0, 10))
        assertEquals(10, stationValueAt(0.0f, 0, 10))
    }
}
