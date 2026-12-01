package ir.petropro.app

import ir.petropro.app.core.MuscleHeatmap
import ir.petropro.app.core.POSTURE_PROBLEMS
import ir.petropro.app.core.calcSuggestedTargets
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.domain.RoleTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** نسخه ۰٫۱۳: هیت‌مپ عضلانی، فرمول اهداف غذایی، مشکلات قامتی و تب‌های جدید */
class V013ParityTest {

    @Test fun heatmapArtUrls() {
        // استثنای نام فایل وب (MUSCLE_ART_FILENAME_OVERRIDES)
        assertEquals(
            "/static/muscle-heatmap/male/front/External oblique.webp",
            MuscleHeatmap.artUrl("front", "external-oblique", "male"),
        )
        assertEquals(
            "/static/muscle-heatmap/female/front/chest.webp",
            MuscleHeatmap.artUrl("front", "chest", "female"),
        )
        assertEquals(
            "/static/muscle-heatmap/female/base/back.webp",
            MuscleHeatmap.baseUrl("back", "female"),
        )
        assertEquals("male", MuscleHeatmap.genderKey(null))
        assertEquals("female", MuscleHeatmap.genderKey("female"))
        assertEquals(18, MuscleHeatmap.MUSCLE_FA.size)
        assertEquals("سینه", MuscleHeatmap.MUSCLE_FA["chest"])
        assertEquals("مایل خارجی", MuscleHeatmap.MUSCLE_FA["external-oblique"])
        assertEquals(13, MuscleHeatmap.ART_KEYS["front"]!!.size)
        assertEquals(8, MuscleHeatmap.ART_KEYS["back"]!!.size)
        assertEquals(18, MuscleHeatmap.ART_KEYS["side"]!!.size)
        assertEquals(0f, MuscleHeatmap.VIEW_ANGLES["front"]!!)
        assertEquals(90f, MuscleHeatmap.VIEW_ANGLES["side"]!!)
        assertEquals(180f, MuscleHeatmap.VIEW_ANGLES["back"]!!)
    }

    @Test fun heatmapTierSaturation() {
        // همان سه سطح وب (muscleTierColor)
        assertEquals(49f, MuscleHeatmap.tierSaturation(70f, 0.2f), 0.001f)
        assertEquals(66.5f, MuscleHeatmap.tierSaturation(70f, 0.5f), 0.001f)
        assertEquals(77f, MuscleHeatmap.tierSaturation(70f, 0.9f), 0.001f)
        assertEquals(35f, MuscleHeatmap.tierSaturation(10f, 0.1f), 0.001f)
        assertEquals(100f, MuscleHeatmap.tierSaturation(99f, 0.9f), 0.001f)
    }

    @Test fun heatmapRgbHsl() {
        val (h, s, l) = MuscleHeatmap.rgbToHsl(255, 0, 0)
        assertEquals(0f, h, 0.01f)
        assertEquals(100f, s, 0.01f)
        assertEquals(50f, l, 0.01f)
        val gray = MuscleHeatmap.rgbToHsl(128, 128, 128)
        assertEquals(0f, gray.second, 0.01f)
    }

    @Test fun heatmapMaskExtraction() {
        // تصویر ۵×۵ کاملاً قرمزِ مات: یک جزء ۲۵ پیکسلی (بالای حد ۱۵) می‌ماند
        val w = 5; val h = 5
        val art = IntArray(w * h) { 0xFFFF0000.toInt() }
        val base = IntArray(w * h) { 255 }
        val info = MuscleHeatmap.extractMask(art, w, h, base)
        assertTrue(info.mask.all { it })
        assertEquals(0f, info.hue, 0.5f)
        assertEquals(100f, info.sat, 0.5f)
        // یک پیکسل تنها (جزء ۱ پیکسلی) حذف می‌شود
        val art2 = IntArray(w * h) { 0 }
        art2[12] = 0xFFFF0000.toInt()
        val info2 = MuscleHeatmap.extractMask(art2, w, h, base)
        assertTrue(info2.mask.none { it })
        // پیکسل رنگی بیرون از سیلوئتِ پایه بریده می‌شود
        val base3 = IntArray(w * h) { 0 }
        val info3 = MuscleHeatmap.extractMask(art, w, h, base3)
        assertTrue(info3.mask.none { it })
    }

    @Test fun dietTargets() {
        // مرد ۷۰ کیلویی، ۱۷۵ سانت، ۳۰ ساله، فعالیت ۳، کات، ورزشکار
        val cut = calcSuggestedTargets(70.0, 175.0, 30, "male", 3, "cut", true, false)
        assertEquals(1649, cut.bmr)
        assertEquals(2556, cut.tdee)
        assertEquals(2156, cut.calories)
        assertEquals(140, cut.protein)
        assertEquals(63, cut.fat)
        assertEquals(257, cut.carbs)
        // همان مورد با کم‌کاری تیروئید (ضریب ۰٫۸۸)
        val thyr = calcSuggestedTargets(70.0, 175.0, 30, "male", 3, "cut", true, true)
        assertEquals(1897, thyr.calories)
        assertEquals(140, thyr.protein)
        // زن ۶۰ کیلویی، حجم‌گیری، فعالیت ۲
        val bulk = calcSuggestedTargets(60.0, 165.0, 28, "female", 2, "bulk", false, false)
        assertEquals(1330, bulk.bmr)
        assertEquals(1829, bulk.tdee)
        assertEquals(2179, bulk.calories)
        assertEquals(108, bulk.protein)
        assertEquals(60, bulk.fat)
        assertEquals(302, bulk.carbs)
        // کف کالری کات برای زن (۱۴۰۰)
        val floor = calcSuggestedTargets(45.0, 150.0, 40, "female", 1, "cut", false, false)
        assertEquals(1400, floor.calories)
    }

    @Test fun postureProblems() {
        assertEquals(15, POSTURE_PROBLEMS.size)
        assertEquals(15, POSTURE_PROBLEMS.map { it.first }.toSet().size)
        assertEquals("forward-head", POSTURE_PROBLEMS.first { it.first == "forward_head" }.second)
        assertEquals("سر به جلو", POSTURE_PROBLEMS.first { it.first == "forward_head" }.third)
        assertEquals("weak-glutes", POSTURE_PROBLEMS.first { it.first == "weak_glutes" }.second)
        assertEquals("ضعف باسن", POSTURE_PROBLEMS.first { it.first == "weak_glutes" }.third)
        assertEquals("scoliosis-mild", POSTURE_PROBLEMS.first { it.first == "scoliosis_mild" }.second)
    }

    @Test fun roleTabsV013() {
        assertTrue(RoleTabs.IMPLEMENTED.contains("programs"))
        assertTrue(RoleTabs.IMPLEMENTED.contains("nutrition"))
        assertTrue(RoleTabs.IMPLEMENTED.contains("athletes_progress"))
        assertTrue(RoleTabs.IMPLEMENTED.contains("requests"))
        assertTrue(RoleTabs.IMPLEMENTED.contains("athlete_analysis"))
        // کش بانک غذا برای همه‌ی نقش‌ها
        for (role in listOf("admin", "coach", "athlete", "pro_athlete")) {
            assertTrue(CacheKeys.forRole(role).contains(CacheKeys.FOODS))
        }
    }
}
