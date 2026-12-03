package ir.petropro.app

import ir.petropro.app.core.adminDashboardTiles
import ir.petropro.app.core.aiAuditKindLabel
import ir.petropro.app.core.aiAuditResponseText
import ir.petropro.app.domain.RoleTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۴ — «بازرسیِ AI Coach» مدیر (RENDERERS.ai_audit در app.js:1666 +
 * GET /api/ai-coach/audit در app_py.py:7222): برچسب‌های نوع تعامل (KIND_LABELS)،
 * نمایش پاسخِ خالی به‌صورت «—»، و جای کاشی در داشبورد مدیر (بعد از «یادگیریِ داده‌محور»،
 * فقط وقتی AI فعال است).
 */
class V01324ParityTest {

    @Test
    fun aiAuditKindLabelsMatchWeb() {
        // KIND_LABELS در RENDERERS.ai_audit.
        assertEquals("چتِ ورزشکار", aiAuditKindLabel("chat"))
        assertEquals("توضیحِ پیشنهاد", aiAuditKindLabel("recommendation"))
        assertEquals("دستیارِ مربی", aiAuditKindLabel("coach_mode"))
    }

    @Test
    fun aiAuditUnknownKindFallsBackToRaw() {
        // وب: KIND_LABELS[a.kind] || a.kind — نوع ناشناخته عین خودش نشان داده می‌شود.
        assertEquals("other", aiAuditKindLabel("other"))
        assertEquals("", aiAuditKindLabel(""))
    }

    @Test
    fun aiAuditResponseFallbackMatchesWeb() {
        // وب: a.response || '—' — پاسخِ null یا خالی خط تیره می‌شود.
        assertEquals("—", aiAuditResponseText(null))
        assertEquals("—", aiAuditResponseText(""))
        assertEquals("پاسخِ نمونه", aiAuditResponseText("پاسخِ نمونه"))
    }

    @Test
    fun aiAuditTabDefMatchesWeb() {
        // TABS وب (app_js.js:1333): ['ai_audit','بازرسیِ AI Coach','ti-shield-check'].
        val tab = RoleTabs.find(RoleTabs.ADMIN, "ai_audit")
        assertEquals("بازرسیِ AI Coach", tab?.label)
        assertEquals("shield-check", tab?.icon)
        assertTrue("ai_audit" in RoleTabs.IMPLEMENTED)
        assertTrue(RoleTabs.available(RoleTabs.ADMIN).any { it.key == "ai_audit" })
    }

    @Test
    fun aiAuditTileComesAfterLearningWhenAiEnabled() {
        // ترتیب EXTRA_TAB_KEYS مدیر (app_js.js:1371): learning، ai_coach_assistant، ai_audit، users…
        // در ۰٫۱۳٫۲۵ دستیارِ مربی هم پیاده شد، پس ai_audit دو خانه بعد از learning می‌آید (۱۵ کاشی با AI فعال).
        val keys = adminDashboardTiles(aiCoachEnabled = true).map { it.key }
        assertEquals(15, keys.size)
        assertEquals(keys.indexOf("learning") + 2, keys.indexOf("ai_audit"))
        // با AI خاموش، کاشیِ بازرسی مثل وب پنهان است (app_js.js:1921).
        assertTrue("ai_audit" !in adminDashboardTiles(aiCoachEnabled = false).map { it.key })
    }
}
