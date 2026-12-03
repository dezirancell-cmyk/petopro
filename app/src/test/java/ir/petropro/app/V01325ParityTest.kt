package ir.petropro.app

import ir.petropro.app.core.COACH_ASSISTANT_DISCLAIMER
import ir.petropro.app.core.COACH_ASSISTANT_EMPTY_TEXT
import ir.petropro.app.core.COACH_ASSISTANT_PENDING_TEXT
import ir.petropro.app.core.COACH_ASSISTANT_SUGGESTED_PROMPTS
import ir.petropro.app.core.adminDashboardTiles
import ir.petropro.app.core.coachAssistantAppendAnswer
import ir.petropro.app.core.coachDashboardTiles
import ir.petropro.app.core.isCoachAssistantQuestionValid
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.AiHistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۵ — «دستیارِ هوشمندِ مربی» (RENDERERS.ai_coach_assistant در app_js.js:1609 +
 * POST /api/ai-coach/coach-chat و GET /api/ai-coach/coach-history در app_py.py:7165/7209):
 * چتِ جدا از AI Coach ورزشکار (Endpointِ جدا، Contextِ چندورزشکاری، جدولِ جدا) با همان
 * زبانِ بصری؛ سوال‌های پیشنهادی، متن‌های وب، اعتبارسنجی سوال، و جای کاشی در داشبورد مربی/مدیر.
 */
class V01325ParityTest {

    @Test
    fun coachSuggestedPromptsMatchWeb() {
        // AI_COACH_COACH_SUGGESTED_PROMPTS در app_js.js:1605 — عین سه جمله‌ی وب.
        assertEquals(
            listOf(
                "کدام ورزشکاران این هفته نیاز به بررسی دارند؟",
                "وضعیتِ کلیِ آمادگیِ ورزشکارانم چطور است؟",
                "کدام ورزشکاران درد گزارش کرده‌اند؟",
            ),
            COACH_ASSISTANT_SUGGESTED_PROMPTS,
        )
    }

    @Test
    fun coachAssistantWebTextsMatch() {
        // حبابِ در حالِ انتظار (app_js.js:1647)، حالتِ خالی (app_js.js:1636)،
        // و سلبِ مسئولیت (AI_COACH_DISCLAIMER در app_js.js:1535 — در هر دو چت یکی است).
        assertEquals("در حال بررسیِ ورزشکاران…", COACH_ASSISTANT_PENDING_TEXT)
        assertEquals("هنوز گفتگویی نداشتی.", COACH_ASSISTANT_EMPTY_TEXT)
        assertEquals(
            "پاسخ‌ها با هوشِ مصنوعی و فقط بر اساسِ داده‌های ثبت‌شده‌ی خودت تولید می‌شوند و جایگزینِ نظرِ مربی یا پزشک نیستند.",
            COACH_ASSISTANT_DISCLAIMER,
        )
    }

    @Test
    fun coachAssistantQuestionValidationMatchesWeb() {
        // وب سوالِ خالی (trim) را نمی‌فرستد و سرور >۵۰۰ نویسه را رد می‌کند (app_py.py:7174).
        assertFalse(isCoachAssistantQuestionValid(""))
        assertFalse(isCoachAssistantQuestionValid("   "))
        assertFalse(isCoachAssistantQuestionValid("س".repeat(501)))
        assertTrue(isCoachAssistantQuestionValid("س".repeat(500)))
        assertTrue(isCoachAssistantQuestionValid("  کدام ورزشکاران درد دارند؟  "))
    }

    @Test
    fun coachAssistantAppendAnswerMatchesWeb() {
        // وب حبابِ در حالِ انتظار را با پاسخ جایگزین می‌کند؛ در اندروید همان جفت به انتها اضافه می‌شود.
        val history = listOf(AiHistoryItem("سوالِ اول", "پاسخِ اول", "2026-12-02"))
        val updated = coachAssistantAppendAnswer(history, "سوالِ دوم", "پاسخِ دوم")
        assertEquals(2, updated.size)
        assertEquals("سوالِ اول", updated[0].question)
        assertEquals("سوالِ دوم", updated[1].question)
        assertEquals("پاسخِ دوم", updated[1].response)
    }

    @Test
    fun coachAssistantTabAndTilesMatchWeb() {
        // TABS وب (app_js.js:1332/1348): ['ai_coach_assistant','دستیارِ هوشمندِ مربی','ti-sparkles'].
        val coachTab = RoleTabs.find(RoleTabs.COACH, "ai_coach_assistant")
        assertEquals("دستیارِ هوشمندِ مربی", coachTab?.label)
        assertEquals("sparkles", coachTab?.icon)
        assertTrue("ai_coach_assistant" in RoleTabs.IMPLEMENTED)
        assertTrue(RoleTabs.available(RoleTabs.COACH).any { it.key == "ai_coach_assistant" })
        assertTrue(RoleTabs.available(RoleTabs.ADMIN).any { it.key == "ai_coach_assistant" })
        // ترتیب EXTRA_TAB_KEYS مربی (app_js.js:1372): … recommendations، ai_coach_assistant، athletes …
        val coachKeys = coachDashboardTiles(aiCoachEnabled = true).map { it.key }
        assertEquals(11, coachKeys.size)
        assertEquals(coachKeys.indexOf("recommendations") + 1, coachKeys.indexOf("ai_coach_assistant"))
        assertTrue("ai_coach_assistant" !in coachDashboardTiles(aiCoachEnabled = false).map { it.key })
        // ترتیب EXTRA_TAB_KEYS مدیر (app_js.js:1371): learning، ai_coach_assistant، ai_audit …
        val adminKeys = adminDashboardTiles(aiCoachEnabled = true).map { it.key }
        assertEquals(15, adminKeys.size)
        assertEquals(adminKeys.indexOf("learning") + 1, adminKeys.indexOf("ai_coach_assistant"))
        assertEquals(adminKeys.indexOf("ai_coach_assistant") + 1, adminKeys.indexOf("ai_audit"))
    }
}
