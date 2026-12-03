package ir.petropro.app

import ir.petropro.app.core.coachDashboardTiles
import ir.petropro.app.core.coachStatCards
import ir.petropro.app.network.DashboardStatsDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۱۸ — داشبورد مربی وب (RENDERERS.dashboard + extraBtnsHtml + stats-grid
 * در app.js): ترتیب ردیف دکمه‌های اضافی (EXTRA_TAB_KEYS مربی + «آنالیز بدن» بعد از
 * «ثبت حضور») و ۳ کارت آماری (ورزشکار من / برنامه فعال / گزارش آسیب بررسی‌نشده).
 * مقادیر با ورود زنده‌ی امید (مربی) در ۲۰۲۶-۱۲-۰۲ بررسی شد: ۱ ورزشکار، ۴ برنامه فعال،
 * ۰ گزارش آسیب بررسی‌نشده؛ ۱۰ کاشی در ردیف اول (دستیار هوشمند چون AI خاموش بود نیست).
 */
class V01318ParityTest {

    @Test
    fun coachTilesOrderMatchesWeb() {
        // ترتیب وب EXTRA_TAB_KEYS مربی؛ فقط تب‌های پیاده‌سازی‌شده + «آنالیز بدن».
        // از ۰٫۱۳٫۱۹ «ورزشکاران من» و «ثبت حضور» هم پیاده شده‌اند؛ در ۰٫۱۳٫۲۵ «دستیار هوشمند مربی» هم آمد → ۱۱ کاشی.
        val keys = coachDashboardTiles(aiCoachEnabled = true).map { it.key }
        assertEquals(
            listOf(
                "programs", "nutrition", "athletes_progress", "athlete_analysis",
                "recommendations", "ai_coach_assistant", "athletes", "library", "injuries", "checkin", "bodyanalysis",
            ),
            keys,
        )
    }

    @Test
    fun coachTilesLabelsAndIconsMatchWeb() {
        val tiles = coachDashboardTiles(aiCoachEnabled = true)
        assertEquals(
            listOf(
                "تمرین ورزشکاران", "تغذیه ورزشکاران", "پیشرفت ورزشکاران",
                "آنالیز ورزشکاران", "پیشنهادهای هوشمند", "دستیارِ هوشمندِ مربی", "ورزشکاران من",
                "کتابخانه دستگاه‌ها", "آسیب‌دیدگی", "ثبت حضور", "آنالیز بدن",
            ),
            tiles.map { it.label },
        )
        assertEquals(
            listOf(
                "clipboard-list", "apple", "chart-bar", "scan",
                "bulb", "sparkles", "users", "barbell", "bandage", "door-enter", "scan",
            ),
            tiles.map { it.icon },
        )
    }

    @Test
    fun coachTilesWithAiDisabledMatchLiveLogin() {
        // در ورود زنده‌ی امید دستیار هوشمند در ردیف نبود (AI خاموش)؛
        // «ورزشکاران من» و «ثبت حضور» از ۰٫۱۳٫۱۹ پیاده شده‌اند و در ردیف هستند.
        val tiles = coachDashboardTiles(aiCoachEnabled = false)
        assertEquals(10, tiles.size)
        assertFalse(tiles.any { it.key == "ai_coach_assistant" })
        assertTrue(tiles.any { it.key == "athletes" })
        assertTrue(tiles.any { it.key == "checkin" })
    }

    @Test
    fun bodyAnalysisTileIsLastSubtab() {
        val last = coachDashboardTiles(aiCoachEnabled = true).last()
        assertEquals("bodyanalysis", last.key)
        assertEquals("آنالیز بدن", last.label)
        assertEquals("scan", last.icon)
        assertTrue(last.isSubtab)
    }

    @Test
    fun coachStatCardsMatchWeb() {
        // مقادیر زنده‌ی امید: ۱ ورزشکار من، ۴ برنامه فعال، ۰ گزارش آسیب بررسی‌نشده.
        val stats = DashboardStatsDto(athletes = 1, programs = 4, pendingInjuries = 0)
        val cards = coachStatCards(stats)
        assertEquals(listOf(1, 4, 0), cards.map { it.value })
        assertEquals(
            listOf("ورزشکار من", "برنامه فعال", "گزارش آسیب بررسی‌نشده"),
            cards.map { it.label },
        )
        assertEquals(listOf("user", "clipboard-list", "bandage"), cards.map { it.icon })
        assertEquals(listOf(0xFFFB923C, 0xFF60A5FA, 0xFFFF5C5C), cards.map { it.colorHex })
        assertNull(cards[0].navKey)
        assertNull(cards[1].navKey)
        assertEquals("injuries", cards[2].navKey)
    }

    @Test
    fun coachStatCardsWithNullStatsShowDash() {
        val cards = coachStatCards(null)
        assertEquals(listOf(null, null, null), cards.map { it.value })
        assertEquals("ورزشکار من", cards[0].label)
        assertEquals("گزارش آسیب بررسی‌نشده", cards[2].label)
    }
}
