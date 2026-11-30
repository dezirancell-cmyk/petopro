package ir.petropro.app

import ir.petropro.app.core.Formatters
import ir.petropro.app.core.Jalali
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.WeekSaveRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JalaliAndWeekTest {
    @Test fun nowruzDatesMatchTheCalendar() {
        assertEquals(Triple(1403, 1, 1), Jalali.fromGregorian(2024, 3, 20))
        assertEquals(Triple(1404, 1, 1), Jalali.fromGregorian(2025, 3, 21))
        assertEquals(Triple(1405, 1, 1), Jalali.fromGregorian(2026, 3, 21))
        assertEquals(Triple(1404, 12, 29), Jalali.fromGregorian(2026, 3, 20))
    }

    @Test fun midYearDates() {
        assertEquals(Triple(1404, 10, 11), Jalali.fromGregorian(2026, 1, 1))
        assertEquals(Triple(1405, 9, 4), Jalali.fromGregorian(2026, 11, 25))
    }

    @Test fun isoFormattingUsesPersianDigits() {
        assertEquals("\u06F1\u06F4\u06F0\u06F5/\u06F0\u06F9/\u06F0\u06F4 \u06F1\u06F0:\u06F3\u06F0", Formatters.isoToJalali("2026-11-25T10:30:00"))
        assertEquals("\u06F1\u06F4\u06F0\u06F5/\u06F0\u06F9/\u06F0\u06F4", Formatters.isoToJalali("2026-11-25"))
    }

    @Test fun utcTimestampsAreShiftedToTehran() {
        // 21:00 UTC = 00:30 روز بعد به وقت تهران
        assertEquals(Formatters.isoToJalali("2026-11-26T00:30:00"), Formatters.isoToJalali("2026-11-25T21:00:00", utc = true))
    }

    @Test fun unparsableInputIsReturnedNotCrashing() {
        assertTrue(Formatters.isoToJalali("نامعتبر").isNotEmpty())
    }

    @Test fun weekSaveBodyMatchesServerContract() {
        val text = ApiJson.instance.encodeToString(WeekSaveRequest.serializer(), WeekSaveRequest(72.5))
        assertEquals("{\"body_weight_kg\":72.5}", text)
    }
}
