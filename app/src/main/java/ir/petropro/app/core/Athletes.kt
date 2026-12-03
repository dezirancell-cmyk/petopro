package ir.petropro.app.core

import ir.petropro.app.network.UserDto

/**
 * متن اشتراک باشگاه یک ورزشکار (fmtMembership در app_js.js:4036):
 * «N روز / N جلسه» با ارقام فارسی؛ روزِ باقی‌مانده در اولویت است و اگر نبود
 * «روز» کل می‌آید؛ نبود هر دو «—» است.
 * مثال زنده (کیانا در صفحه‌ی ثبت حضور مربی): «−۶۷ روز / ۷ جلسه».
 */
fun fmtMembership(daysRemaining: Int?, days: Int?, sessions: Int?): String {
    val parts = mutableListOf<String>()
    val remDays = daysRemaining ?: days
    if (remDays != null) parts += "${Formatters.fa(remDays.toString())} روز"
    if (sessions != null) parts += "${Formatters.fa(sessions.toString())} جلسه"
    return if (parts.isEmpty()) "—" else parts.joinToString(" / ")
}

fun fmtMembership(user: UserDto): String =
    fmtMembership(user.membershipDaysRemaining, user.membershipDays, user.membershipSessions)

/**
 * جستجوی زنده‌ی صفحه‌ی «ثبت حضور» مربی (RENDERERS.checkin): فیلتر بر اساس
 * نام کامل یا نام کاربری، بدون حساسیت به بزرگی/کوچکی حروف؛ پرس‌وجوی خالی
 * همه را برمی‌گرداند.
 */
fun filterUsersForCheckin(users: List<UserDto>, query: String): List<UserDto> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return users
    return users.filter {
        (it.fullName.orEmpty().lowercase().contains(q)) || it.username.lowercase().contains(q)
    }
}
