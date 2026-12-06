package ir.petropro.app

import ir.petropro.app.core.adminDashboardTiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۰ — داشبورد مدیر وب (RENDERERS.dashboard + extraBtnsHtml + stats-grid
 * در app.js): ترتیب ردیف دکمه‌های اضافی (EXTRA_TAB_KEYS مدیر + «آنالیز بدن» بعد از
 * «ثبت حضور»).
 * مقادیر با ورود زنده‌ی مدیر سیستم در ۲۰۲۶-۱۲-۰۲ بررسی شد: ۳ ورزشکار، ۶ برنامه تمرینی،
 * ۲۴۴۰ حرکت در کتابخانه، ۲ مربی، ۲ درخواست بررسی‌نشده، ۰ گزارش آسیب بررسی‌نشده؛
 * ۱۶ کاشی در داشبورد (۲ کلید AI چون AI خاموش است پنهان‌اند).
 * [نسخه‌ی ۰٫۱۳٫۴۸] کارت‌های آماری از وبِ ۵۲۱ حذف شدند و داشبوردِ مدیر موزاییکِ ورزشکار
 * را نشان می‌دهد؛ این کاشی‌ها حالا در صفحه‌ی «بیشتر» می‌آیند و تست‌های کارت آماری
 * حذف شده‌اند.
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
}
