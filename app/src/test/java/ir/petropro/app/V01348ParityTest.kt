package ir.petropro.app

import ir.petropro.app.core.athleteMosaicOrder
import ir.petropro.app.core.moreScreenTiles
import ir.petropro.app.core.subAdminDashboardTiles
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.DashboardResponse
import ir.petropro.app.network.UserDto
import ir.petropro.app.network.UserUpsertRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۸ — داشبوردِ یکسانِ وبِ ۵۲۱ + تبِ «بیشتر» و نقشِ «مدیر» (وبِ ۵۲۰):
 * - همه‌ی نقش‌ها همان موزاییکِ ورزشکار را می‌بینند (بدون کارت‌های آماری staff) و کاشی
 *   «برنامه من» از my_programs وب می‌خواند؛
 * - منوی شناورِ مربی/مدیر/مدیرکل «بیشتر» دارد و امکاناتِ اضافه در صفحه‌ی «بیشتر» است؛
 * - نقشِ sub_admin («مدیر») با برچسبِ «مدیر» و مدیرکل با «مدیرکل» (ROLE_FA وب).
 */
class V01348ParityTest {

    @Test fun subAdminTabsMatchWeb() {
        // TABS وب برای sub_admin (نسخه‌ی ۵۲۰): همه‌ی تب‌های مدیرکل به‌جز یادگیری/بازرسی/تنظیمات.
        assertEquals(
            listOf(
                "dashboard", "myprogram", "progress", "users", "library", "programs",
                "nutrition", "checkin", "athlete_analysis", "recommendations",
                "ai_coach_assistant", "requests", "injuries", "athletes_progress", "more",
            ),
            RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).map { it.key },
        )
        assertEquals(
            listOf("dashboard", "myprogram", "progress", "more"),
            RoleTabs.core(RoleTabs.SUB_ADMIN).map { it.key },
        )
        // EXTRA_TAB_KEYS وب برای مدیر — ولی extras() ترتیبِ TABS وب را برمی‌گرداند،
        // نه EXTRA_TAB_KEYS؛ ترتیبِ صفحه‌ی «بیشتر» در subAdminDashboardTiles تست می‌شود.
        assertEquals(
            listOf(
                "users", "library", "programs", "nutrition", "checkin", "athlete_analysis",
                "recommendations", "ai_coach_assistant", "requests", "injuries", "athletes_progress",
            ),
            RoleTabs.extras(RoleTabs.SUB_ADMIN).map { it.key },
        )
    }

    @Test fun staffCoreHasMoreButAthleteDoesNot() {
        for (role in listOf(RoleTabs.ADMIN, RoleTabs.SUB_ADMIN, RoleTabs.COACH)) {
            assertTrue(RoleTabs.core(role).map { it.key }.contains("more"))
        }
        for (role in listOf(RoleTabs.ATHLETE, RoleTabs.PRO_ATHLETE)) {
            assertFalse(RoleTabs.core(role).map { it.key }.contains("more"))
            assertFalse(RoleTabs.extras(role).map { it.key }.contains("more"))
        }
    }

    @Test fun subAdminMoreTilesOrderMatchesWeb() {
        // ترتیب وب EXTRA_TAB_KEYS مدیر + «آنالیز بدن» بعد از «ثبت حضور».
        val keys = subAdminDashboardTiles(aiCoachEnabled = true).map { it.key }
        assertEquals(
            listOf(
                "programs", "nutrition", "athletes_progress", "athlete_analysis",
                "recommendations", "ai_coach_assistant", "users", "library", "requests", "checkin", "bodyanalysis", "injuries",
            ),
            keys,
        )
        val tiles = subAdminDashboardTiles(aiCoachEnabled = true)
        assertEquals("کاربران", tiles.first { it.key == "users" }.label)
        assertEquals("users", tiles.first { it.key == "users" }.icon)
        assertEquals("درخواست‌های برنامه", tiles.first { it.key == "requests" }.label)
        val bodyIdx = tiles.indexOfFirst { it.key == "bodyanalysis" }
        assertEquals(tiles.indexOfFirst { it.key == "checkin" } + 1, bodyIdx)
        assertTrue(tiles[bodyIdx].isSubtab)
    }

    @Test fun subAdminMoreTilesWithoutAi() {
        val tiles = subAdminDashboardTiles(aiCoachEnabled = false)
        assertEquals(11, tiles.size)
        assertFalse(tiles.any { it.key == "ai_coach_assistant" })
        assertTrue(tiles.any { it.key == "users" })
        assertTrue(tiles.any { it.key == "requests" })
    }

    @Test fun moreScreenTilesPerRole() {
        assertTrue(moreScreenTiles(RoleTabs.COACH, true).isNotEmpty())
        assertTrue(moreScreenTiles(RoleTabs.ADMIN, true).isNotEmpty())
        assertTrue(moreScreenTiles(RoleTabs.SUB_ADMIN, true).isNotEmpty())
        // مدیرکل یادگیری/بازرسی/تنظیمات را دارد، «مدیر» نه.
        assertTrue(moreScreenTiles(RoleTabs.ADMIN, true).any { it.key == "learning" })
        assertTrue(moreScreenTiles(RoleTabs.ADMIN, true).any { it.key == "ai_audit" })
        assertTrue(moreScreenTiles(RoleTabs.ADMIN, true).any { it.key == "settings" })
        assertFalse(moreScreenTiles(RoleTabs.SUB_ADMIN, true).any { it.key == "learning" })
        assertFalse(moreScreenTiles(RoleTabs.SUB_ADMIN, true).any { it.key == "ai_audit" })
        assertFalse(moreScreenTiles(RoleTabs.SUB_ADMIN, true).any { it.key == "settings" })
        // ورزشکار صفحه‌ی «بیشتر» ندارد.
        assertTrue(moreScreenTiles(RoleTabs.ATHLETE, true).isEmpty())
        assertTrue(moreScreenTiles(RoleTabs.PRO_ATHLETE, true).isEmpty())
    }

    @Test fun dashboardMosaicIsTheSameForEveryRole() {
        // موزاییکِ یکسانِ وبِ ۵۲۱: همان ۶ کاشیِ ورزشکار برای همه‌ی نقش‌ها.
        assertEquals(
            listOf("readiness", "bodyanalysis", "programs", "panelSub", "membership", "sessions"),
            athleteMosaicOrder().map { it.key },
        )
    }

    @Test fun dashboardStatsParsesMyPrograms() {
        // /api/dashboard وبِ ۵۲۱ کلید my_programs را برای همه‌ی نقش‌ها برمی‌گرداند؛
        // کاشی «برنامه من» از آن می‌خواند، نه از programs (که برای staff شمارِ مجموعه است).
        val json = ApiJson.instance
        val resp = json.decodeFromString(
            DashboardResponse.serializer(),
            """{"ok":true,"stats":{"athletes":3,"programs":42,"my_programs":2,"sessions_done":7,"body_analyses_count":1}}""",
        )
        assertEquals(2, resp.stats?.myPrograms)
        assertEquals(42, resp.stats?.programs)
        assertEquals(7, resp.stats?.sessionsDone)
        assertEquals(1, resp.stats?.bodyAnalysesCount)
        // سرورِ قدیمی my_programs را ندارد → null و جایگزینِ محلی استفاده می‌شود.
        val legacy = json.decodeFromString(
            DashboardResponse.serializer(),
            """{"ok":true,"stats":{"programs":5}}""",
        )
        assertNull(legacy.stats?.myPrograms)
        assertEquals(5, legacy.stats?.programs)
    }

    @Test fun userUpsertRequestCarriesManagerId() {
        // [نسخه‌ی ۰٫۱۳٫۴۸] فیلد «مدیرِ این مربی» (manager_id) و invited_by کاربر.
        val encoded = ApiJson.instance.encodeToString(
            UserUpsertRequest.serializer(),
            UserUpsertRequest(role = "coach", managerId = 7),
        )
        assertTrue(encoded.contains("\"manager_id\":7"))
        val user = ApiJson.instance.decodeFromString(
            UserDto.serializer(),
            """{"id":3,"role":"coach","invited_by":7,"invited_by_name":"مدیر"}""",
        )
        assertEquals(7, user.invitedBy)
        assertEquals("مدیر", user.invitedByName)
    }
}
