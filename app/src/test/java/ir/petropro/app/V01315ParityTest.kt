package ir.petropro.app

import ir.petropro.app.core.WEEK_PROGRESS_SEGMENTS
import ir.petropro.app.core.weekProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۱۵ — کارت «پیشرفت دوره» وب (.week-progress-card در صفحه‌ی «برنامه من»):
 * درصد کلیِ ست‌ها از GET /api/progress، روزهای تکمیل‌شده، و نوار ۱۲ قسمتی.
 * مقادیر زنده از اسکرین‌شات وب کیانا: «3٪» و «2 از 3 روز تکمیل‌شده».
 */
class V01315ParityTest {

    @Test
    fun liveWebValuesMatchScreenshot() {
        val w = weekProgress(overallPct = 3, totalDone = 2, totalDays = 3)
        assertEquals(3, w.pct)
        assertEquals(2, w.daysDoneShown)
        assertEquals(3, w.totalDaysShown)
        // round(12 * 3 / 100) = round(0.36) = 0 قسمت پر.
        assertEquals(0, w.filledSegments)
        assertFalse(w.cycleDone)
    }

    @Test
    fun halfProgressFillsSixSegments() {
        val w = weekProgress(overallPct = 50, totalDone = 1, totalDays = 3)
        assertEquals(6, w.filledSegments)
        assertFalse(w.cycleDone)
    }

    @Test
    fun fullProgressFillsAllSegmentsAndIsDone() {
        val w = weekProgress(overallPct = 100, totalDone = 3, totalDays = 3)
        assertEquals(WEEK_PROGRESS_SEGMENTS, w.filledSegments)
        assertTrue(w.cycleDone)
    }

    @Test
    fun daysDoneIsCappedAtTotalDays() {
        // totalDone جلسه‌های ثبت‌شده در همه‌ی زمان‌هاست و می‌تواند از روزهای
        // برنامه‌ی فعال بیشتر شود؛ وب آن را به تعداد روزها سقف می‌زند.
        val w = weekProgress(overallPct = 10, totalDone = 7, totalDays = 3)
        assertEquals(3, w.daysDoneShown)
        assertEquals(3, w.totalDaysShown)
    }

    @Test
    fun noDaysFallsBackToTotalDone() {
        val w = weekProgress(overallPct = 0, totalDone = 5, totalDays = 0)
        assertEquals(5, w.totalDaysShown)
        assertEquals(5, w.daysDoneShown)
        assertEquals(0, w.filledSegments)
    }
}
