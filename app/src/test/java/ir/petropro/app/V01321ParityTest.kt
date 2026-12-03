package ir.petropro.app

import ir.petropro.app.core.UserRowAction
import ir.petropro.app.core.defaultNewUserRole
import ir.petropro.app.core.userModalFields
import ir.petropro.app.core.userRoleFilters
import ir.petropro.app.core.userRowActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۲۱ — مدیریت کاربران مدیر (RENDERERS.users + openUserModal در app.js):
 * دکمه‌های ردیف جدول با قانون نقش وب، فیلتر نقش، و کدام فیلدهای مودال برای
 * محدوده‌ی مربی/مدیر و نقشِ هدف نمایش داده می‌شوند.
 * مقادیر با ورود زنده‌ی مدیر سیستم در ۲۰۲۶-۱۲-۰۲ بررسی شد (۶ کاربر: سروناز رجایی،
 * اکرم صفاران، سینا، امید، کیانا، مدیر سیستم).
 */
class V01321ParityTest {

    @Test
    fun userRowActionsAthleteHasAllFive() {
        // ورزشکار/ورزشکار پرو: ریموت + ویرایش + سوابق حضور + ثبت حضور + حذف.
        assertEquals(
            setOf(
                UserRowAction.REMOTE, UserRowAction.EDIT, UserRowAction.ATTENDANCE,
                UserRowAction.CHECKIN, UserRowAction.DELETE,
            ),
            userRowActions("athlete"),
        )
        assertEquals(
            setOf(
                UserRowAction.REMOTE, UserRowAction.EDIT, UserRowAction.ATTENDANCE,
                UserRowAction.CHECKIN, UserRowAction.DELETE,
            ),
            userRowActions("pro_athlete"),
        )
    }

    @Test
    fun userRowActionsCoachHasNoAttendanceButtons() {
        // مربی: ریموت + ویرایش + حذف (بدون سوابق حضور/ثبت حضور).
        assertEquals(
            setOf(UserRowAction.REMOTE, UserRowAction.EDIT, UserRowAction.DELETE),
            userRowActions("coach"),
        )
    }

    @Test
    fun userRowActionsAdminHasOnlyEditAndDelete() {
        // حساب مدیر: فقط ویرایش + حذف (بدون ریموت و بدون دکمه‌های حضور).
        assertEquals(
            setOf(UserRowAction.EDIT, UserRowAction.DELETE),
            userRowActions("admin"),
        )
    }

    @Test
    fun userRoleFiltersMatchWeb() {
        assertEquals(
            listOf(null, "coach", "athlete", "pro_athlete"),
            userRoleFilters.map { it.key },
        )
        assertEquals(
            listOf("همه نقش‌ها", "مربی", "ورزشکار", "ورزشکار پرو"),
            userRoleFilters.map { it.label },
        )
    }

    @Test
    fun userModalFieldsCoachScope() {
        // مربی در حال ویرایش ورزشکار: بدون نقش/مربی/اشتراک باشگاه/ثبتِ حضور توسط خود؛
        // اشتراک پنل هست؛ نام کاربری در ویرایش غیرقابل‌تغییر؛ بدون دکمه‌ی تاریخچه.
        val fields = userModalFields(
            isAdmin = false, isEdit = true, existingRole = "athlete", selectedRole = "athlete",
        )
        assertFalse(fields.showRoleSelect)
        assertFalse(fields.showCoachField)
        assertFalse(fields.showMembershipFields)
        assertFalse(fields.showSelfCheckin)
        assertTrue(fields.showPanelSub)
        assertFalse(fields.usernameEditable)
        assertFalse(fields.showHistoryButton)
    }

    @Test
    fun userModalFieldsAdminCreate() {
        // مدیر در حال ساخت ورزشکار: همه‌ی فیلدهای مدیر + اشتراک پنل؛ نام کاربری قابل‌تغییر.
        val athlete = userModalFields(
            isAdmin = true, isEdit = false, existingRole = null, selectedRole = "athlete",
        )
        assertTrue(athlete.showRoleSelect)
        assertTrue(athlete.showCoachField)
        assertTrue(athlete.showMembershipFields)
        assertTrue(athlete.showSelfCheckin)
        assertTrue(athlete.showPanelSub)
        assertTrue(athlete.usernameEditable)
        assertFalse(athlete.showHistoryButton)
        // مدیر در حال ساخت مربی: مربی/اشتراک باشگاه/ثبتِ حضور توسط خود پنهان‌اند.
        val coach = userModalFields(
            isAdmin = true, isEdit = false, existingRole = null, selectedRole = "coach",
        )
        assertTrue(coach.showRoleSelect)
        assertFalse(coach.showCoachField)
        assertFalse(coach.showMembershipFields)
        assertFalse(coach.showSelfCheckin)
        assertTrue(coach.showPanelSub)
    }

    @Test
    fun userModalFieldsAdminEdit() {
        // مدیر در حال ویرایش ورزشکار: همه‌ی فیلدها + دکمه‌ی «تاریخچه جلسات».
        val athlete = userModalFields(
            isAdmin = true, isEdit = true, existingRole = "athlete", selectedRole = "athlete",
        )
        assertTrue(athlete.showRoleSelect)
        assertTrue(athlete.showCoachField)
        assertTrue(athlete.showMembershipFields)
        assertTrue(athlete.showSelfCheckin)
        assertTrue(athlete.showPanelSub)
        assertTrue(athlete.usernameEditable)
        assertTrue(athlete.showHistoryButton)
        // مدیر در حال ویرایش مربی: بدون فیلدهای ورزشکار و بدون تاریخچه.
        val coach = userModalFields(
            isAdmin = true, isEdit = true, existingRole = "coach", selectedRole = "coach",
        )
        assertTrue(coach.showRoleSelect)
        assertFalse(coach.showCoachField)
        assertFalse(coach.showMembershipFields)
        assertFalse(coach.showSelfCheckin)
        assertTrue(coach.showPanelSub)
        assertFalse(coach.showHistoryButton)
        // مدیر در حال ویرایش حسابِ خودِ مدیر: بدون نقش/مربی/اشتراک/پنل/تاریخچه؛
        // نام کاربری قابل‌تغییر است.
        val self = userModalFields(
            isAdmin = true, isEdit = true, existingRole = "admin", selectedRole = "admin",
        )
        assertFalse(self.showRoleSelect)
        assertFalse(self.showCoachField)
        assertFalse(self.showMembershipFields)
        assertFalse(self.showSelfCheckin)
        assertFalse(self.showPanelSub)
        assertTrue(self.usernameEditable)
        assertFalse(self.showHistoryButton)
    }

    @Test
    fun defaultNewUserRoleMatchesWeb() {
        // وب: اولین گزینه‌ی select نقش در ساخت = مربی (مدیر)؛ مربی فقط ورزشکار می‌سازد.
        assertEquals("coach", defaultNewUserRole(isAdmin = true))
        assertEquals("athlete", defaultNewUserRole(isAdmin = false))
    }
}
