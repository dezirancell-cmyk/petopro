package ir.petropro.app.core

/**
 * مدیریت کاربران (مدیر) — RENDERERS.users وب (app_js.js:3895) + openUserModal
 * (app_js.js:4413): فیلتر نقش (سمت سرور: GET /api/users?role=...)، دکمه‌های ردیف
 * جدول (با قانون نقش وب)، و کدام فیلدهای مودال برای این محدوده/نقش دیده می‌شوند.
 */

/** دکمه‌های ردیف کاربر در جدول وب. */
enum class UserRowAction { REMOTE, EDIT, ATTENDANCE, CHECKIN, DELETE }

/**
 * دکمه‌های هر ردیف (وب):
 * - ابزار ریموت: همه به‌جز مدیر (role!=='admin')
 * - ویرایش/حذف: همه
 * - سوابق حضور/ثبت حضور امروز: فقط ورزشکار/ورزشکار پرو
 */
fun userRowActions(role: String): Set<UserRowAction> = buildSet {
    if (role != "admin") add(UserRowAction.REMOTE)
    add(UserRowAction.EDIT)
    if (role == "athlete" || role == "pro_athlete") {
        add(UserRowAction.ATTENDANCE)
        add(UserRowAction.CHECKIN)
    }
    add(UserRowAction.DELETE)
}

/** گزینه‌های فیلتر نقش وب (select#roleFilter): خالی = همه نقش‌ها. */
data class UserRoleFilter(val key: String?, val label: String)

val userRoleFilters = listOf(
    UserRoleFilter(null, "همه نقش‌ها"),
    UserRoleFilter("coach", "مربی"),
    UserRoleFilter("athlete", "ورزشکار"),
    UserRoleFilter("pro_athlete", "ورزشکار پرو"),
    // [نسخه‌ی ۰٫۱۳٫۴۸] فیلتر «مدیر» (sub_admin) — مثل select#roleFilter وب.
    UserRoleFilter("sub_admin", "مدیر"),
)

/** کدام فیلدهای مودال کاربر (openUserModal) برای این محدوده/نقش نمایش داده می‌شوند. */
data class UserModalFields(
    val showRoleSelect: Boolean,
    val showCoachField: Boolean,
    val showMembershipFields: Boolean,
    val showSelfCheckin: Boolean,
    val showPanelSub: Boolean,
    val usernameEditable: Boolean,
    val showHistoryButton: Boolean,
    // [نسخه‌ی ۰٫۱۳٫۴۸] فیلد «مدیرِ این مربی»: فقط مدیرکل، فقط وقتی نقشِ انتخاب‌شده «مربی» است.
    val showManagerField: Boolean,
)

fun userModalFields(
    isAdmin: Boolean,
    isEdit: Boolean,
    existingRole: String?,
    selectedRole: String?,
    // [نسخه‌ی ۰٫۱۳٫۴۸] مدیرِ مجموعه (admin || sub_admin) هم مثل مدیرکل می‌تواند
    // نامِ کاربری/مربی/اشتراک/ثبتِ حضورِ کاربرِ مجموعه‌ی خودش را تغییر بدهد
    // (canEditUsername/canEditCoach وب)؛ تغییرِ نقش فقط با مدیرکل است.
    canManageUsers: Boolean = false,
): UserModalFields {
    // نقش فقط برای مدیر قابل‌تغییر است، و نه برای حسابِ خودِ مدیر
    // (canEditRole وب: admin && (!isEdit || u.role !== 'admin')).
    val canEditRole = isAdmin && (!isEdit || existingRole != "admin")
    val currentRole = if (canEditRole) selectedRole ?: "athlete" else existingRole ?: "athlete"
    val athleteRole = currentRole == "athlete" || currentRole == "pro_athlete"
    return UserModalFields(
        showRoleSelect = canEditRole,
        // مربی/اشتراک باشگاه/ثبتِ حضور توسط خودِ کاربر: مدیر و مدیرِ مجموعه، فقط برای ورزشکار
        showCoachField = canManageUsers && athleteRole,
        showMembershipFields = canManageUsers && athleteRole,
        showSelfCheckin = canManageUsers && athleteRole,
        // اشتراک پنل برای هر نقشی غیر از خودِ مدیر نمایش داده می‌شود.
        showPanelSub = currentRole != "admin",
        // نام کاربری در ویرایش فقط برای مدیر و مدیرِ مجموعه قابل‌تغییر است.
        usernameEditable = !isEdit || canManageUsers,
        // دکمه‌ی «تاریخچه جلسات» در مودال: ویرایش + مدیر/مدیرِ مجموعه + ورزشکار.
        showHistoryButton = isEdit && canManageUsers && athleteRole,
        showManagerField = canEditRole && currentRole == "coach",
    )
}

/** نقش پیش‌فرض در ساخت کاربر جدید (وب: اولین گزینه‌ی select نقش = مربی). */
fun defaultNewUserRole(isAdmin: Boolean): String = if (isAdmin) "coach" else "athlete"
