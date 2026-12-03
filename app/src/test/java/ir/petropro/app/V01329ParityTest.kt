package ir.petropro.app

import ir.petropro.app.core.baHistoryValue
import ir.petropro.app.core.baHistoryVisible
import ir.petropro.app.core.dietRequestMeta
import ir.petropro.app.core.dietRequestTargets
import ir.petropro.app.core.injuryRowDate
import ir.petropro.app.core.programPctMap
import ir.petropro.app.core.programRequestMeta
import ir.petropro.app.core.programRequestSummaryText
import ir.petropro.app.core.programWeekMeta
import ir.petropro.app.core.programWeekNumbers
import ir.petropro.app.core.programWeekTitle
import ir.petropro.app.core.recommendationReasons
import ir.petropro.app.core.recommendationValueLine
import ir.petropro.app.core.visibleLibraries
import ir.petropro.app.network.DietRequestDto
import ir.petropro.app.network.LibraryDto
import ir.petropro.app.network.ProgramDto
import ir.petropro.app.network.ProgramProgressDto
import ir.petropro.app.network.ProgramRequestDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۹ — حسابرسیِ پنلِ مربی در برابر برداشتِ زنده‌ی امید و کد وب v513:
 * - کارت درخواست‌های برنامه/غذایی (loadProgramRequestsPanel در app_js.js:5878 و
 *   loadDietRequestsPanel در app_js.js:2825) + خلاصه‌ی درخواست (app_js.js:6838).
 * - کارت هفته‌ی برنامه (loadProgramsFor در app_js.js:6728): شماره‌ی هفته، درصدِ رینگ، متا.
 * - دلیلِ پیشنهادِ هوشمند: سرور آرایه برمی‌گرداند (app_py.py:7376).
 * - ردیف آسیب‌دیدگی (app_js.js:4741) و تاریخچه‌ی آنالیز (app_js.js:8418).
 * - انتخاب‌گر کتابخانه (app_js.js:4987 + app_py.py:4631).
 */
class V01329ParityTest {

    @Test
    fun programWeekNumbersAssignOldestFirst() {
        // وب: شماره‌ی هفته بر اساس ترتیب زمانیِ ساخت (قدیمی‌ترین = هفته‌ی ۱).
        val programs = listOf(
            ProgramDto(id = 3, title = "اصلاحی", createdAt = "2026-10-01T10:00:00"),
            ProgramDto(id = 1, title = "اول", createdAt = "2026-08-01T10:00:00"),
            ProgramDto(id = 2, title = "دوم", createdAt = "2026-09-01T10:00:00"),
        )
        val numbers = programWeekNumbers(programs)
        assertEquals(1, numbers[1])
        assertEquals(2, numbers[2])
        assertEquals(3, numbers[3])
        assertEquals("هفته 3 — اصلاحی", programWeekTitle(3, "اصلاحی"))
        assertEquals("3 روز تمرینی · فعال", programWeekMeta(3, true))
        assertEquals("3 روز تمرینی · غیرفعال", programWeekMeta(3, false))
    }

    @Test
    fun programPctMapFromProgressResponse() {
        val map = programPctMap(
            listOf(
                ProgramProgressDto(id = 1, pct = 28),
                ProgramProgressDto(id = 2, pct = 0),
            ),
        )
        assertEquals(28, map[1])
        assertEquals(0, map[2])
        assertNull(map[99])
    }

    @Test
    fun programRequestMetaAndSummaryMatchWeb() {
        val r = ProgramRequestDto(
            id = 7, athleteId = 5, athleteName = "اکرم صفاران",
            goal = "build_muscle", goalFa = "عضله‌سازی",
            experience = "3_years", experienceFa = "۳ سال",
            daysPerWeek = 4, sessionTimeFa = "۶۰ دقیقه",
            notes = "کف پای صاف",
        )
        assertEquals("۳ سال · 4 روز/هفته · عضله‌سازی · ۶۰ دقیقه", programRequestMeta(r))
        val summary = programRequestSummaryText(r)
        assertTrue(summary.startsWith("خلاصه درخواست ورزشکار:\nهدف: عضله‌سازی\nسابقه تمرینی: ۳ سال\nروز تمرین در هفته: 4\nزمان هر جلسه: ۶۰ دقیقه"))
        assertTrue(summary.endsWith("توضیحات تکمیلی: کف پای صاف"))
        // هدفِ «other» با توضیحِ اضافه (app_js.js:6838)
        val other = r.copy(goal = "other", goalFa = "سایر", goalOther = "توان‌بخشی")
        assertTrue(programRequestSummaryText(other).contains("هدف: سایر — توان‌بخشی"))
    }

    @Test
    fun dietRequestMetaAndTargetsMatchWeb() {
        // مشخصات کیانا از برداشت زنده (زن، ۳۰ سال، ۵۳kg، ۱۶۰cm، فعالیت ۳، کاهش وزن)
        val r = DietRequestDto(
            id = 3, athleteId = 5, athleteName = "کیانا",
            weight = 53.0, height = 160.0, age = 30, gender = "female",
            activity = "3", goal = "cut", isAthlete = false, hypothyroid = false,
        )
        assertEquals("زن · 30 سال · 53 kg · 160 cm · فعالیت متوسط · کاهش وزن", dietRequestMeta(r))
        // BMR میفلین: ۵۳۰+۱۰۰۰−۱۵۰−۱۶۱=۱۲۱۹؛ TDEE ‏×۱٫۵۵=۱۸۸۹؛ cut ‏−۴۰۰=۱۴۸۹؛
        // پروتئین ۲٫۰×۵۳=۱۰۶؛ چربی ۰٫۹×۵۳=۴۷٫۷→۴۸؛ کربو (۱۴۸۹−۴۲۴−۴۲۹)/۴≈۱۵۹
        val t = dietRequestTargets(r)
        assertEquals(1219, t.bmr)
        assertEquals(1889, t.tdee)
        assertEquals(1489, t.calories)
        assertEquals(106, t.protein)
        assertEquals(48, t.fat)
        assertEquals(159, t.carbs)
        // پرچم‌های وب در متا
        val flagged = r.copy(isAthlete = true, hypothyroid = true)
        assertTrue(dietRequestMeta(flagged).endsWith("کاهش وزن · ورزشکار · کم‌کاری تیروئید"))
    }

    @Test
    fun recommendationReasonIsListAndValueLineRule() {
        // سرور reason را آرایه می‌فرستد؛ رشته‌ی تکی و null هم تحمل می‌شوند
        val arr = Json.parseToJsonElement("""["درد گزارش شده", "جایگزینی حرکت"]""")
        assertEquals(listOf("درد گزارش شده", "جایگزینی حرکت"), recommendationReasons(arr))
        assertEquals(listOf("تکی"), recommendationReasons(JsonPrimitive("تکی")))
        assertEquals(emptyList<String>(), recommendationReasons(null))
        // خط مقدار فقط وقتی قدیم و پیشنهاد فرق دارند (app_js.js:1752)
        assertEquals("50kg ← 55kg", recommendationValueLine(JsonPrimitive(50), JsonPrimitive(55)))
        assertNull(recommendationValueLine(JsonPrimitive(55), JsonPrimitive(55)))
        assertNull(recommendationValueLine(null, JsonPrimitive(55)))
        assertNull(recommendationValueLine(JsonPrimitive(50), null))
    }

    @Test
    fun injuryDateAndBaHistoryFormatMatchWeb() {
        assertEquals("2026-09-14", injuryRowDate("2026-09-14T21:32:23"))
        // تاریخچه‌ی آنالیز وب: «YYYY-MM-DD — N kg · N٪ چربی»، فقط وقتی بیش از یک ردیف هست
        assertEquals("2026-08-30 — 53 kg · 31.4٪ چربی", "2026-08-30" + " — " + baHistoryValue(53.0, 31.4))
        assertEquals("53 kg", baHistoryValue(53.0, null))
        assertFalse(baHistoryVisible(1))
        assertTrue(baHistoryVisible(2))
    }

    @Test
    fun visibleLibrariesHideDisabledForCoach() {
        val libs = listOf(
            LibraryDto(key = "gif", labelFa = "GIF", count = 1112, enabled = true),
            LibraryDto(key = "dataset", labelFa = "Exercises Dataset", count = 1324, enabled = true),
            LibraryDto(key = "manual", labelFa = "دستی", count = 4, enabled = true, manual = true),
            LibraryDto(key = "old", labelFa = "قدیمی", count = 10, enabled = false),
        )
        assertEquals(3, visibleLibraries(libs, isAdmin = false).size)
        assertEquals(4, visibleLibraries(libs, isAdmin = true).size)
        assertEquals(listOf("gif", "dataset", "manual"), visibleLibraries(libs, isAdmin = false).map { it.key })
    }
}
