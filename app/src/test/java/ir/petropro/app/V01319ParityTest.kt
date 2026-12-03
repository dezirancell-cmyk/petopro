package ir.petropro.app

import ir.petropro.app.core.filterUsersForCheckin
import ir.petropro.app.core.fmtMembership
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.UserDto
import ir.petropro.app.network.UserUpsertRequest
import ir.petropro.app.ui.components.formatCheckinAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۱۹ — «ورزشکاران من» + «ثبت حضور» مربی (RENDERERS.athletes و
 * RENDERERS.checkin در app.js): متن اشتراک باشگاه (fmtMembership)، جستجوی زنده،
 * تبدیل تاریخ/ساعت جلسات (UTC → تهران)، و حذفِ فیلدهای null از JSON ساخت/ویرایش
 * کاربر (مثل وب که فقط فیلدهای مجازِ هر نقش را می‌فرستد).
 */
class V01319ParityTest {

    @Test
    fun membershipTextMatchesLiveLogin() {
        // کیانا در صفحه‌ی ثبت حضور مربی: «−۶۷ روز / ۷ جلسه» (ارقام فارسی؛
        // Formatters.fa علامت منفی را لاتین نگه می‌دارد، مثل بقیه‌ی اپ).
        assertEquals("-۶۷ روز / ۷ جلسه", fmtMembership(-67, null, 7))
    }

    @Test
    fun membershipFallsBackToTotalDays() {
        assertEquals("۳۰ روز", fmtMembership(null, 30, null))
        assertEquals("۱۲ جلسه", fmtMembership(null, null, 12))
        assertEquals("—", fmtMembership(null, null, null))
        assertEquals("۶۱ روز", fmtMembership(61, 90, null))
    }

    @Test
    fun checkinSearchFiltersByNameAndUsername() {
        val users = listOf(
            UserDto(id = 1, username = "09123333333", fullName = "کیانا"),
            UserDto(id = 2, username = "09169832500", fullName = "سینا"),
        )
        assertEquals(listOf(1), filterUsersForCheckin(users, "کیان").map { it.id })
        assertEquals(listOf(2), filterUsersForCheckin(users, "0916983").map { it.id })
        assertEquals(listOf(1, 2), filterUsersForCheckin(users, "").map { it.id })
        assertEquals(listOf(1, 2), filterUsersForCheckin(users, "   ").map { it.id })
        assertTrue(filterUsersForCheckin(users, "اکرم").isEmpty())
    }

    @Test
    fun checkinAtConvertsUtcToTehranJalali() {
        // 2026-08-30 14:30 UTC = 18:00 تهران = ۱۴۰۵/۰۶/۰۸ ۱۸:۰۰.
        assertEquals("۱۴۰۵/۰۶/۰۸ ۱۸:۰۰", formatCheckinAt("2026-08-30 14:30:00"))
        assertEquals("۱۴۰۵/۰۶/۰۸ ۱۸:۰۰", formatCheckinAt("2026-08-30T14:30:00Z"))
        // ورودیِ نامعتبر همان رشته برمی‌گردد.
        assertEquals("not-a-date", formatCheckinAt("not-a-date"))
    }

    @Test
    fun editUserJsonOmitsNullFieldsLikeWeb() {
        // ویرایش توسط مربی: فقط full_name/active/panel_sub_days (+password اگر پر شده).
        val json = ApiJson.instance.encodeToString(
            UserUpsertRequest.serializer(),
            UserUpsertRequest(fullName = "کیانا", active = true, panelSubDays = 30),
        )
        assertTrue(json.contains("\"full_name\":\"کیانا\""))
        assertTrue(json.contains("\"panel_sub_days\":30"))
        assertFalse(json.contains("username"))
        assertFalse(json.contains("role"))
        assertFalse(json.contains("password"))
        assertFalse(json.contains("coach_id"))
        assertFalse(json.contains("membership_days"))
    }

    @Test
    fun createUserJsonHasRoleAthleteForCoach() {
        val json = ApiJson.instance.encodeToString(
            UserUpsertRequest.serializer(),
            UserUpsertRequest(username = "09123333333", role = "athlete", fullName = "کیانا", panelSubDays = 7, password = "secret"),
        )
        assertTrue(json.contains("\"role\":\"athlete\""))
        assertTrue(json.contains("\"panel_sub_days\":7"))
    }
}
