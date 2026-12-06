package ir.petropro.app

import ir.petropro.app.domain.RoleTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ساختار نقش‌ها باید با TABS/CORE_TAB_KEYS/EXTRA_TAB_KEYS در وب (نسخه‌ی ۵۲۱) یکی باشد. */
class RoleTabsTest {
    @Test fun tabCountsMatchWeb() {
        assertEquals(18, RoleTabs.allInWeb(RoleTabs.ADMIN).size)
        assertEquals(15, RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).size)
        assertEquals(14, RoleTabs.allInWeb(RoleTabs.COACH).size)
        assertEquals(5, RoleTabs.allInWeb(RoleTabs.ATHLETE).size)
        assertEquals(6, RoleTabs.allInWeb(RoleTabs.PRO_ATHLETE).size)
    }

    @Test fun proAthleteHasRecommendationsButAthleteDoesNot() {
        assertTrue(RoleTabs.allInWeb(RoleTabs.PRO_ATHLETE).any { it.key == "recommendations" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.ATHLETE).any { it.key == "recommendations" })
    }

    @Test fun managementTabsAreRoleSpecific() {
        assertTrue(RoleTabs.allInWeb(RoleTabs.ADMIN).any { it.key == "users" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.COACH).any { it.key == "users" })
        assertTrue(RoleTabs.allInWeb(RoleTabs.COACH).any { it.key == "athletes" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.ATHLETE).any { it.key == "athletes" })
        assertTrue(RoleTabs.allInWeb(RoleTabs.ADMIN).any { it.key == "settings" })
        // «مدیر» (sub_admin): کاربران و درخواست‌ها را دارد، ولی یادگیری/بازرسی/تنظیمات نه.
        assertTrue(RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).any { it.key == "users" })
        assertTrue(RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).any { it.key == "requests" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).any { it.key == "learning" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).any { it.key == "ai_audit" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).any { it.key == "settings" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).any { it.key == "athletes" })
    }

    @Test fun readinessIsAthleteOnly() {
        assertTrue(RoleTabs.allInWeb(RoleTabs.ATHLETE).any { it.key == "readiness" })
        assertTrue(RoleTabs.allInWeb(RoleTabs.PRO_ATHLETE).any { it.key == "readiness" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.COACH).any { it.key == "readiness" })
    }

    @Test fun onlyImplementedTabsAreShown() {
        for (role in listOf(RoleTabs.ADMIN, RoleTabs.SUB_ADMIN, RoleTabs.COACH, RoleTabs.ATHLETE, RoleTabs.PRO_ATHLETE)) {
            assertTrue(RoleTabs.available(role).all { it.key in RoleTabs.IMPLEMENTED })
            // هر تب در منوی پایین باید از بخش core وب باشد و هر تب دیگر در extras بیاید، بدون تکرار
            val keys = RoleTabs.core(role).map { it.key } + RoleTabs.extras(role).map { it.key }
            assertEquals(keys.size, keys.toSet().size)
        }
    }

    @Test fun athleteCoreOrderMatchesWeb() {
        // «progress» از مرحله‌ی ۲ پیاده‌سازی شده و جزو منوی اصلی وب است
        assertEquals(listOf("dashboard", "readiness", "myprogram", "progress"), RoleTabs.core(RoleTabs.ATHLETE).map { it.key })
        assertEquals(listOf("dashboard", "readiness", "myprogram", "progress"), RoleTabs.core(RoleTabs.PRO_ATHLETE).map { it.key })
        // [نسخه‌ی ۰٫۱۳٫۴۸] تبِ «بیشتر» در منوی شناورِ مربی/مدیر/مدیرکل است (وبِ ۵۲۰).
        assertEquals(listOf("dashboard", "myprogram", "progress", "more"), RoleTabs.core(RoleTabs.COACH).map { it.key })
        assertEquals(listOf("dashboard", "myprogram", "progress", "more"), RoleTabs.core(RoleTabs.ADMIN).map { it.key })
        assertEquals(listOf("dashboard", "myprogram", "progress", "more"), RoleTabs.core(RoleTabs.SUB_ADMIN).map { it.key })
    }

    @Test fun moreTabIsStaffOnly() {
        assertTrue(RoleTabs.allInWeb(RoleTabs.ADMIN).any { it.key == "more" })
        assertTrue(RoleTabs.allInWeb(RoleTabs.SUB_ADMIN).any { it.key == "more" })
        assertTrue(RoleTabs.allInWeb(RoleTabs.COACH).any { it.key == "more" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.ATHLETE).any { it.key == "more" })
        assertFalse(RoleTabs.allInWeb(RoleTabs.PRO_ATHLETE).any { it.key == "more" })
        assertEquals("بیشتر", RoleTabs.find(RoleTabs.ADMIN, "more")?.label)
        assertEquals("dots", RoleTabs.find(RoleTabs.ADMIN, "more")?.icon)
    }

    @Test fun unknownRoleFallsBackToAthlete() {
        assertEquals(RoleTabs.allInWeb(RoleTabs.ATHLETE), RoleTabs.allInWeb("something"))
        assertEquals(RoleTabs.allInWeb(RoleTabs.ATHLETE), RoleTabs.allInWeb(null))
    }
}
