package ir.petropro.app.ui.screens

import androidx.compose.ui.graphics.Color
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.MuscleHeatmap
import ir.petropro.app.network.WeekDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** برابری صفحه‌ی «پیشرفت من» با وب زنده (اسکرین‌شات‌های سری ۳: هیت‌مپ بغل، کارت PR، موزاییک هفته‌ها) */
class V0132ParityTest {

    @Test
    fun faGroupedMatchesWeb() {
        // toLocaleString('fa-IR'): گروه‌بندی هزارگان با ٬ و اعشار با ٫
        assertEquals("۵۶", Formatters.faGrouped(56.0))
        assertEquals("۱٬۸۹۲", Formatters.faGrouped(1892.0))
        assertEquals("۵۶۰٫۵", Formatters.faGrouped(560.5))
        assertEquals("۰", Formatters.faGrouped(0.0))
        assertEquals("۵۱", Formatters.faGrouped(51))
    }

    @Test
    fun jalaliDatesMatchWeb() {
        // 2026-08-17 میلادی = ۲۶ مرداد ۱۴۰۵ (تاریخ رکورد و کاشی هفته در اسکرین‌شات)
        assertEquals("۰۵/۲۶", Formatters.isoToJalaliShort("2026-08-17T10:30:00"))
        assertEquals("۱۴۰۵/۵/۲۶", Formatters.isoToJalaliNumeric("2026-08-17"))
    }

    @Test
    fun tierNeutralColorMatchesWeb() {
        assertEquals(Color(0xFF3A4256), MuscleHeatmap.tierNeutralColor(0f))
        assertEquals(Color(0xFFE2E8F0), MuscleHeatmap.tierNeutralColor(0.2f))
        assertEquals(Color(0xFF94A3B8), MuscleHeatmap.tierNeutralColor(0.5f))
        assertEquals(Color(0xFF334155), MuscleHeatmap.tierNeutralColor(0.9f))
    }

    @Test
    fun weekMetricValuesMatchWeb() {
        // weekMetricValue وب: تناژ/عضلانی/رکورد/کالریِ صفر هم «داده» حساب می‌شوند
        val w = WeekDto(
            pct = null, totalTonnage = 0.0, bodyWeightKg = null,
            doneSets = 0, prCount = 0, totalCalories = 0.0,
        )
        assertNull(WeekMetric.PCT.value(w))
        assertEquals(0.0, WeekMetric.TONNAGE.value(w)!!, 0.0)
        assertNull(WeekMetric.WEIGHT.value(w))
        assertEquals(0.0, WeekMetric.MUSCLE.value(w)!!, 0.0)
        assertEquals(0.0, WeekMetric.RECORD.value(w)!!, 0.0)
        assertEquals(0.0, WeekMetric.CALORIES.value(w)!!, 0.0)
        val w2 = WeekDto(
            pct = 56, totalTonnage = 1892.0, bodyWeightKg = 51.0,
            doneSets = 27, prCount = 6, totalCalories = 23.0,
        )
        assertEquals(56.0, WeekMetric.PCT.value(w2)!!, 0.0)
        assertEquals(1892.0, WeekMetric.TONNAGE.value(w2)!!, 0.0)
        assertEquals(51.0, WeekMetric.WEIGHT.value(w2)!!, 0.0)
        assertEquals(27.0, WeekMetric.MUSCLE.value(w2)!!, 0.0)
        assertEquals(6.0, WeekMetric.RECORD.value(w2)!!, 0.0)
        assertEquals(23.0, WeekMetric.CALORIES.value(w2)!!, 0.0)
    }
}
