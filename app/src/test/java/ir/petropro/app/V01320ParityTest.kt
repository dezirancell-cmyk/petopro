package ir.petropro.app

import ir.petropro.app.core.AdminStatShape
import ir.petropro.app.core.adminDashboardTiles
import ir.petropro.app.core.adminStatCards
import ir.petropro.app.network.DashboardStatsDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۰ — داشبورد مدیر وب (RENDERERS.dashboard + extraBtnsHtml + stats-grid
 * در app.js): ترتیب ردیف دکمه‌های اضافی (EXTRA_TAB_KEYS مدیر + «آنالیز بدن» بعد از
 * «ثبت حضور») و ۶ کارت آماری با چیدمان گرید ۴ستونی وب.
 * مقادیر با ورود زنده‌ی مدیر سیستم در ۲۰۲۶-۱۲-۰۲ بررسی شد: ۳ ورزشکار، ۶ برنامه تمرینی،
 * ۲۴۴۰ حرکت در کتابخانه، ۲ مربی، ۲ درخواست بررسی‌نشده، ۰ گزارش آسیب بررسی‌نشده؛
 * ۱۶ کاشی در داشبورد (۲ کلید AI چون AI خاموش است پنهان‌اند).
 */
class V01320ParityTest {

    @Test
    fun adminTilesOrderMatchesWeb() {
        // ترتیب وب EXTRA_TAB_KEYS مدیر؛ فقط تب‌های پیاده‌سازی‌شده + «آنالیز بدن» بعد از «ثبت حضور».
        // در ۰٫۱۳٫۲۳ «تنظیمات» هم پیاده شد (۱۳ کاشی)؛ در ۰٫۱۳٫۲۴ «بازرسیِ AI Coach» هم آمد (۱۴ کاشی)؛
        // در ۰٫۱۳٫۲۵ «دستیارِ هوشمندِ مربی» هم آمد (۱۵ کاشی).
        val keys = adminDashboardTiles(aiCoachEnabled = true).map { it.key }
        assertEquals(
            listOf(
                "programs", "nutrition", "athletes_progress", "athlete_analysis",
                "recommendations", "learning", "ai_coach_assistant", "ai_audit", "users", "library", "requests", "checkin", "bodyanalysis", "injuries",
                "settings",
            ),
            keys,
        )
    }

    @Test
    fun adminTilesLabelsAndIconsMatchWeb() {
        val tiles = adminDashboardTiles(aiCoachEnabled = true)
        assertEquals(
            listOf(
                "تمرین ورزشکاران", "تغذیه ورزشکاران", "پیشرفت ورزشکاران",
                "آنالیز ورزشکاران", "پیشنهادهای هوشمند", "یادگیریِ داده‌محور", "دستیارِ هوشمندِ مربی", "بازرسیِ AI Coach", "کاربران",
                "کتابخانه دستگاه‌ها", "درخواست‌های برنامه", "ثبت حضور", "آنالیز بدن", "آسیب‌دیدگی",
                "تنظیمات",
            ),
            tiles.map { it.label },
        )
        assertEquals(
            listOf(
                "clipboard-list", "apple", "chart-bar", "scan",
                "bulb", "chart-dots", "sparkles", "shield-check", "users", "barbell", "inbox", "door-enter", "scan", "bandage",
                "settings",
            ),
            tiles.map { it.icon },
        )
    }

    @Test
    fun adminTilesWithAiDisabledMatchLiveLogin() {
        // در ورود زنده‌ی مدیر سیستم کلیدهای AI در ردیف نبودند (AI خاموش)؛
        // یادگیری / کاربران / تنظیمات در اندروید پیاده شده‌اند و در ردیف هستند.
        val tiles = adminDashboardTiles(aiCoachEnabled = false)
        assertEquals(13, tiles.size)
        assertFalse(tiles.any { it.key == "ai_coach_assistant" })
        assertFalse(tiles.any { it.key == "ai_audit" })
        assertTrue(tiles.any { it.key == "learning" })
        assertTrue(tiles.any { it.key == "users" })
        assertTrue(tiles.any { it.key == "settings" })
    }

    @Test
    fun bodyAnalysisTileIsAfterCheckin() {
        val tiles = adminDashboardTiles(aiCoachEnabled = true)
        val checkinIdx = tiles.indexOfFirst { it.key == "checkin" }
        val bodyIdx = tiles.indexOfFirst { it.key == "bodyanalysis" }
        assertEquals(checkinIdx + 1, bodyIdx)
        assertTrue(tiles[bodyIdx].isSubtab)
        assertEquals("آنالیز بدن", tiles[bodyIdx].label)
        assertEquals("scan", tiles[bodyIdx].icon)
    }

    @Test
    fun adminStatCardsMatchWeb() {
        // مقادیر زنده‌ی مدیر سیستم: ۳ ورزشکار، ۶ برنامه تمرینی، ۲۴۴۰ حرکت، ۲ مربی،
        // ۲ درخواست بررسی‌نشده، ۰ گزارش آسیب بررسی‌نشده.
        val stats = DashboardStatsDto(
            athletes = 3, programs = 6, exercises = 2440,
            coaches = 2, pendingRequests = 2, pendingInjuries = 0,
        )
        val cards = adminStatCards(stats)
        assertEquals(listOf(3, 6, 2440, 2, 2, 0), cards.map { it.value })
        assertEquals(
            listOf(
                "ورزشکار", "برنامه تمرینی", "حرکت در کتابخانه",
                "مربی", "درخواست بررسی‌نشده", "گزارش آسیب بررسی‌نشده",
            ),
            cards.map { it.label },
        )
        assertEquals(
            listOf("user", "clipboard-list", "barbell", "users", "inbox", "bandage"),
            cards.map { it.icon },
        )
        assertEquals(
            listOf(0xFFFB923C, 0xFF60A5FA, 0xFFA78BFA, 0xFF2DD4BF, 0xFFFFC857, 0xFFFF5C5C),
            cards.map { it.colorHex },
        )
        assertEquals(
            listOf(
                AdminStatShape.BLOCK, AdminStatShape.HORIZONTAL, AdminStatShape.HORIZONTAL,
                AdminStatShape.HORIZONTAL, AdminStatShape.HORIZONTAL, AdminStatShape.FULL,
            ),
            cards.map { it.shape },
        )
        assertNull(cards[0].navKey)
        assertNull(cards[1].navKey)
        assertNull(cards[2].navKey)
        assertNull(cards[3].navKey)
        assertEquals("requests", cards[4].navKey)
        assertEquals("injuries", cards[5].navKey)
    }

    @Test
    fun adminStatCardsWithNullStatsShowDash() {
        val cards = adminStatCards(null)
        assertEquals(listOf(null, null, null, null, null, null), cards.map { it.value })
        assertEquals("ورزشکار", cards[0].label)
        assertEquals("گزارش آسیب بررسی‌نشده", cards[5].label)
        assertEquals(AdminStatShape.BLOCK, cards[0].shape)
        assertEquals(AdminStatShape.FULL, cards[5].shape)
    }
}
