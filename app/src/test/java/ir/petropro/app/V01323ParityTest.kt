package ir.petropro.app

import ir.petropro.app.core.SETTINGS_RESET_SECOND_CONFIRM
import ir.petropro.app.core.aiKeySourceSuffix
import ir.petropro.app.core.aiKeyStatusText
import ir.petropro.app.core.isBrandingLogoExtensionAllowed
import ir.petropro.app.core.settingsResetConfirmText
import ir.petropro.app.core.settingsResetCountLabel
import ir.petropro.app.core.settingsResetOptionsPath
import ir.petropro.app.core.settingsScopeText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۳ — تنظیمات عمومی مدیر (RENDERERS.settings در app_js.js:2308 +
 * endpointهای /api/settings در app_py.py:3442): متن‌های تأیید پاکسازی، وضعیت کلید AI،
 * پسوندهای مجاز لوگو، و آدرس گزینه‌های پاکسازی.
 */
class V01323ParityTest {

    @Test
    fun settingsScopeTextMatchesWeb() {
        // app_js.js:2578 — «برای همه‌ی ورزشکاران» / «برای N ورزشکار انتخاب‌شده».
        assertEquals("برای همه‌ی ورزشکاران", settingsScopeText("all", 0))
        assertEquals("برای همه‌ی ورزشکاران", settingsScopeText("all", 5))
        assertEquals("برای 1 ورزشکار انتخاب‌شده", settingsScopeText("selected", 1))
        assertEquals("برای 3 ورزشکار انتخاب‌شده", settingsScopeText("selected", 3))
    }

    @Test
    fun settingsResetConfirmTextMatchesWeb() {
        // app_js.js:2584 — تأیید اول با فهرست دسته‌ها و دامنه؛ تأیید دوم ثابت است.
        val labels = listOf("سوابق ست‌های ثبت‌شده (وزنه/تکرار/RPE روزانه)", "گزارش‌های پیشرفت هفتگی (تب پیشرفت من)")
        assertEquals(
            "با این کار، سوابق زیر برای همه‌ی ورزشکاران برای همیشه پاک می‌شود:\n\n" +
                "— سوابق ست‌های ثبت‌شده (وزنه/تکرار/RPE روزانه)\n" +
                "— گزارش‌های پیشرفت هفتگی (تب پیشرفت من)\n\n" +
                "این عمل غیرقابل بازگشت است. ادامه می‌دهید؟",
            settingsResetConfirmText(labels, "all", 0),
        )
        assertEquals(
            "با این کار، سوابق زیر برای 2 ورزشکار انتخاب‌شده برای همیشه پاک می‌شود:\n\n" +
                "— سوابق ست‌های ثبت‌شده (وزنه/تکرار/RPE روزانه)\n\n" +
                "این عمل غیرقابل بازگشت است. ادامه می‌دهید؟",
            settingsResetConfirmText(labels.take(1), "selected", 2),
        )
        assertEquals(
            "برای اطمینان کامل: همه‌ی موارد انتخاب‌شده همین الان و برای همیشه حذف شوند؟",
            SETTINGS_RESET_SECOND_CONFIRM,
        )
    }

    @Test
    fun settingsResetCountLabelMatchesWeb() {
        // app_js.js:2415 — «N مورد» با رقم لاتین.
        assertEquals("0 مورد", settingsResetCountLabel(0))
        assertEquals("7 مورد", settingsResetCountLabel(7))
        assertEquals("2440 مورد", settingsResetCountLabel(2440))
    }

    @Test
    fun aiKeyStatusTextMatchesWeb() {
        // app_js.js:2361 — وضعیت کلید با ۴ کاراکتر آخر و منبع (env/file).
        assertEquals("کلید هنوز تنظیم نشده", aiKeyStatusText(false, null, null))
        assertEquals("کلید تنظیم شده", aiKeyStatusText(true, null, "settings"))
        assertEquals("کلید تنظیم شده (••••abcd)", aiKeyStatusText(true, "••••abcd", "settings"))
        assertEquals(
            "کلید تنظیم شده (••••abcd) — از متغیرِ محیطیِ DEEPSEEK_API_KEY",
            aiKeyStatusText(true, "••••abcd", "env"),
        )
        assertEquals(
            "کلید تنظیم شده — از فایلِ deepseek_api_key.txt",
            aiKeyStatusText(true, null, "file"),
        )
        assertEquals(" — از متغیرِ محیطیِ DEEPSEEK_API_KEY", aiKeySourceSuffix("env"))
        assertEquals(" — از فایلِ deepseek_api_key.txt", aiKeySourceSuffix("file"))
        assertEquals("", aiKeySourceSuffix("settings"))
        assertEquals("", aiKeySourceSuffix(null))
    }

    @Test
    fun brandingLogoExtensionAndResetOptionsPathMatchServer() {
        // BRANDING_ALLOWED_EXT در app_py.py:83 — png، jpg، jpeg، webp، svg.
        assertTrue(isBrandingLogoExtensionAllowed("png"))
        assertTrue(isBrandingLogoExtensionAllowed("JPG"))
        assertTrue(isBrandingLogoExtensionAllowed("jpeg"))
        assertTrue(isBrandingLogoExtensionAllowed("webp"))
        assertTrue(isBrandingLogoExtensionAllowed("svg"))
        assertFalse(isBrandingLogoExtensionAllowed("gif"))
        assertFalse(isBrandingLogoExtensionAllowed("exe"))
        assertFalse(isBrandingLogoExtensionAllowed(""))
        // app_js.js:2540 — آدرس گزینه‌ها با فیلتر ورزشکاران.
        assertEquals("/api/settings/reset-options", settingsResetOptionsPath(emptyList()))
        assertEquals("/api/settings/reset-options?athlete_ids=3,5", settingsResetOptionsPath(listOf(3, 5)))
    }
}
