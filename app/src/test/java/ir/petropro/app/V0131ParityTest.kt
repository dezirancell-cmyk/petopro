package ir.petropro.app

import ir.petropro.app.core.DELOAD_SIGNAL_LABELS
import ir.petropro.app.core.READINESS_FIELDS
import ir.petropro.app.core.faWeekdayShort
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.DeloadResponse
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۱ — صفحه‌ی آمادگی عین وب (renderReadinessPage):
 * فیلدهای ۱ تا ۵ با آیکون/رنگ وب، حروف روز هفته‌ی روند ۱۴ روزه،
 * برچسب‌های سیگنال Deload و پارس پاسخ GET /api/deload-signal.
 */
class V0131ParityTest {

    @Test
    fun readinessFieldsMatchWeb() {
        assertEquals(5, READINESS_FIELDS.size)
        val byId = READINESS_FIELDS.associateBy { it.id }
        assertEquals("کیفیتِ خواب" to "star", byId["sleep_quality"]!!.label to byId["sleep_quality"]!!.icon)
        assertEquals("#8b7cf6", byId["sleep_quality"]!!.colorHex)
        assertEquals("انرژی" to "bolt", byId["energy"]!!.label to byId["energy"]!!.icon)
        assertEquals("#37c98f", byId["energy"]!!.colorHex)
        assertEquals("خستگی" to "battery-2", byId["fatigue"]!!.label to byId["fatigue"]!!.icon)
        assertEquals("#ff9f43", byId["fatigue"]!!.colorHex)
        assertEquals("استرس" to "cloud-storm", byId["stress"]!!.label to byId["stress"]!!.icon)
        assertEquals("#ffc107", byId["stress"]!!.colorHex)
        assertEquals("کوفتگیِ عضلانی" to "stretching", byId["soreness"]!!.label to byId["soreness"]!!.icon)
        assertEquals("#ff5c72", byId["soreness"]!!.colorHex)
        // ترتیب نمایش وب
        assertEquals(
            listOf("sleep_quality", "energy", "fatigue", "stress", "soreness"),
            READINESS_FIELDS.map { it.id },
        )
    }

    @Test
    fun faWeekdayShortMatchesWeb() {
        // FA_WEEKDAY_SHORT وب بر اساس getDay() که ۰=یکشنبه است
        assertEquals("س", faWeekdayShort("2026-12-01")) // سه‌شنبه
        assertEquals("ی", faWeekdayShort("2026-11-29")) // یکشنبه
        assertEquals("د", faWeekdayShort("2026-11-30")) // دوشنبه
        assertEquals("چ", faWeekdayShort("2026-12-02")) // چهارشنبه
        assertEquals("پ", faWeekdayShort("2026-12-03")) // پنجشنبه
        assertEquals("ج", faWeekdayShort("2026-12-04")) // جمعه
        assertEquals("ش", faWeekdayShort("2026-12-05")) // شنبه
        assertEquals("", faWeekdayShort("not-a-date"))
        assertEquals("", faWeekdayShort(""))
    }

    @Test
    fun deloadSignalLabelsMatchWeb() {
        assertEquals(6, DELOAD_SIGNAL_LABELS.size)
        assertEquals("افتِ عملکرد در چند حرکت", DELOAD_SIGNAL_LABELS["declining_performance"])
        assertEquals("افزایشِ RPE در چند حرکت", DELOAD_SIGNAL_LABELS["rising_rpe"])
        assertEquals("میانگینِ آمادگیِ پایین", DELOAD_SIGNAL_LABELS["low_recovery"])
        assertEquals("خستگیِ رو به افزایش", DELOAD_SIGNAL_LABELS["rising_fatigue"])
        assertEquals("کاهشِ تکمیلِ برنامه", DELOAD_SIGNAL_LABELS["declining_completion"])
        assertEquals("افزایشِ حجمِ تمرین", DELOAD_SIGNAL_LABELS["rising_training_load"])
    }

    @Test
    fun deloadSignalParsing() {
        val json = javaClass.classLoader!!.getResource("fixtures/deload_signal.json")!!.readText()
        val res = ApiJson.instance.decodeFromString<DeloadResponse>(json)
        assertTrue(res.ok)
        val d = res.deload!!
        assertTrue(d.recommended)
        assertEquals(3, d.activeCount)
        assertTrue(d.enoughData)
        assertEquals(62, d.avgRecovery)
        assertTrue(d.signals["declining_performance"] == true)
        assertTrue(d.signals["rising_rpe"] == false)
        assertTrue(d.signals["low_recovery"] == true)
        assertTrue(d.message!!.startsWith("3 نشانه"))
    }
}
