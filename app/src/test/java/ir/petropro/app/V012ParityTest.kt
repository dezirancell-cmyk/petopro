package ir.petropro.app

import ir.petropro.app.core.Corrective
import ir.petropro.app.core.bodyTypeImagePath
import ir.petropro.app.core.bodyTypeLabel
import ir.petropro.app.core.evalBmi
import ir.petropro.app.core.evalBodyFat
import ir.petropro.app.core.evalIdealWeight
import ir.petropro.app.core.evalRmr
import ir.petropro.app.core.evalTdee
import ir.petropro.app.core.pathLabel
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.domain.RoleTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** نسخه ۰٫۱۲: فیلتر حرکات اصلاحی (همان regex وب)، ارزیابی حلقه‌های آنالیز بدن و سیم‌کشی تب‌ها/کش‌ها */
class V012ParityTest {

    @Test fun correctiveNames() {
        // نام‌هایی که وب اصلاحی می‌داند (CORRECTIVE_NAME_RE)
        assertTrue(Corrective.isCorrectiveName("Cat-Cow Stretch"))
        assertTrue(Corrective.isCorrectiveName("Face Pull"))
        assertTrue(Corrective.isCorrectiveName("Foam Roller Chest Opener"))
        assertTrue(Corrective.isCorrectiveName("Glute Bridge"))
        assertTrue(Corrective.isCorrectiveName("Thoracic Spine Mobility"))
        assertTrue(Corrective.isCorrectiveName("Downward Dog"))
        assertTrue(Corrective.isCorrectiveName("Chin Tuck"))
        assertTrue(Corrective.isCorrectiveName("Yoga Sun Salutation"))
        // نام‌های تمرینی عادی اصلاحی نیستند
        assertFalse(Corrective.isCorrectiveName("Barbell Bench Press"))
        assertFalse(Corrective.isCorrectiveName("Barbell Squat"))
        assertFalse(Corrective.isCorrectiveName("Deadlift"))
        assertFalse(Corrective.isCorrectiveName(null))
        assertFalse(Corrective.isCorrectiveName(""))
    }

    @Test fun bodyAnalysisEval() {
        assertEquals("وزن نرمال", evalBmi(22.0)!!.statusLabel)
        assertEquals("کمبود وزن", evalBmi(17.0)!!.statusLabel)
        assertEquals("اضافه‌وزن", evalBmi(27.5)!!.statusLabel)
        assertEquals("چاقی", evalBmi(31.0)!!.statusLabel)
        assertNull(evalBmi(null))
        assertEquals("نرمال", evalBodyFat(15.0, "male")!!.statusLabel)
        assertEquals("چربی بالا", evalBodyFat(25.0, "male")!!.statusLabel)
        assertEquals("چربی کم", evalBodyFat(5.0, "male")!!.statusLabel)
        assertEquals("نرمال", evalBodyFat(28.0, "female")!!.statusLabel)
        assertEquals("چربی بالا", evalBodyFat(40.0, "female")!!.statusLabel)
        assertEquals("در محدوده‌ی ایده‌آل", evalIdealWeight(70.0, 63.0, 78.0)!!.statusLabel)
        assertEquals("بیشتر از ایده‌آل", evalIdealWeight(90.0, 63.0, 78.0)!!.statusLabel)
        assertEquals("کمتر از ایده‌آل", evalIdealWeight(55.0, 63.0, 78.0)!!.statusLabel)
        val tdee = evalTdee(2500.0)!!
        assertTrue(tdee.pct in 0f..100f)
        assertEquals("نیاز روزانه (TDEE)", tdee.statusLabel)
        val rmr = evalRmr(1750.0)!!
        assertTrue(rmr.pct in 0f..100f)
        assertEquals("متابولیسم پایه", rmr.statusLabel)
    }

    @Test fun bodyTypeImagesAndPaths() {
        assertEquals("/static/body-types/male/fit.webp", bodyTypeImagePath("male", "male_fit"))
        assertEquals("/static/body-types/female/very-high.webp", bodyTypeImagePath("female", "female_very_high"))
        assertEquals("/static/body-types/male/lean.webp", bodyTypeImagePath(null, "male_lean"))
        assertNull(bodyTypeImagePath("male", null))
        assertNull(bodyTypeImagePath("male", "unknown_type"))
        assertEquals("فرم", bodyTypeLabel("male_fit"))
        assertEquals("خیلی بالا", bodyTypeLabel("female_very_high"))
        // برچسب مسیر وب (BA_PATH_LABELS در app_js.js:8095) ایموجی دارد — همان‌طور که در کارت «مسیر پیشنهادی» نمایش داده می‌شود.
        assertEquals("🔥 کاهش چربی (Fat Loss)", pathLabel("fat_loss"))
        assertEquals("💪 افزایش عضله (Muscle Gain)", pathLabel("muscle_gain"))
        assertEquals("🔄 ریکامپوزیشن بدن", pathLabel("recomposition"))
        assertEquals("⚖️ حفظ وضعیت فعلی", pathLabel("maintenance"))
    }

    @Test fun newTabsAndCachesWired() {
        assertTrue(RoleTabs.IMPLEMENTED.contains("requests"))
        assertTrue(RoleTabs.IMPLEMENTED.contains("athlete_analysis"))
        // «requests» در وب برای ورزشکار تب نیست (EXTRA_TAB_KEYS.athlete فقط ['ai_coach'] است)؛
        // فرم درخواست در وب و در اپ از «برنامه من» باز می‌شود (دکمه‌ی «درخواست برنامه جدید»)،
        // نه با کاشی داشبورد — پس ورزشکار آن را در available نمی‌بیند؛ ادمین تب آن را دارد.
        assertFalse(RoleTabs.available("athlete").any { it.key == "requests" })
        assertFalse(RoleTabs.available("pro_athlete").any { it.key == "requests" })
        assertTrue(RoleTabs.available("admin").any { it.key == "requests" })
        assertTrue(RoleTabs.available("admin").any { it.key == "athlete_analysis" })
        // کش‌های جدید در همگام‌سازی همه‌ی نقش‌ها هستند
        for (role in listOf("athlete", "pro_athlete", "coach", "admin")) {
            val keys = CacheKeys.forRole(role)
            assertTrue(keys.containsKey(CacheKeys.DASHBOARD))
            assertTrue(keys.containsKey(CacheKeys.ANALYTICS))
            assertTrue(keys.containsKey(CacheKeys.BODY_LATEST))
            assertTrue(keys.containsKey(CacheKeys.BODY_HISTORY))
            assertTrue(keys.containsKey(CacheKeys.REQUESTS))
            assertTrue(keys.containsKey(CacheKeys.MUSCLES_28))
            assertTrue(keys.containsKey(CacheKeys.MUSCLES_90))
        }
        assertEquals("api/dashboard", CacheKeys.pathOf(CacheKeys.DASHBOARD))
        assertEquals("api/progress/muscles?days=90", CacheKeys.pathOf(CacheKeys.MUSCLES_90))
        assertEquals("api/body-analysis/latest", CacheKeys.pathOf(CacheKeys.BODY_LATEST))
        assertEquals("api/program-requests", CacheKeys.pathOf(CacheKeys.REQUESTS))
    }
}
