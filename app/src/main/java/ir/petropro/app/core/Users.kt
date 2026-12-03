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
)

fun userModalFields(
    isAdmin: Boolean,
    isEdit: Boolean,
    existingRole: String?,
    selectedRole: String?,
): UserModalFields {
    // نقش فقط برای مدیر قابل‌تغییر است، و نه برای حسابِ خودِ مدیر
    // (canEditRole وب: admin && (!isEdit || u.role !== 'admin')).
    val canEditRole = isAdmin && (!isEdit || existingRole != "admin")
    val currentRole = if (canEditRole) selectedRole ?: "athlete" else existingRole ?: "athlete"
    val athleteRole = currentRole == "athlete" || currentRole == "pro_athlete"
    return UserModalFields(
        showRoleSelect = canEditRole,
        // مربی/اشتراک باشگاه/ثبتِ حضور توسط خودِ کاربر: فقط مدیر، فقط برای ورزشکار
        showCoachField = isAdmin && athleteRole,
        showMembershipFields = isAdmin && athleteRole,
        showSelfCheckin = isAdmin && athleteRole,
        // اشتراک پنل برای هر نقشی غیر از خودِ مدیر نمایش داده می‌شود.
        showPanelSub = currentRole != "admin",
        // نام کاربری در ویرایش فقط برای مدیر قابل‌تغییر است.
        usernameEditable = !isEdit || isAdmin,
        // دکمه‌ی «تاریخچه جلسات» در مودال: ویرایش + مدیر + ورزشکار.
        showHistoryButton = isEdit && isAdmin && athleteRole,
    )
}

/** نقش پیش‌فرض در ساخت کاربر جدید (وب: اولین گزینه‌ی select نقش = مربی). */
fun defaultNewUserRole(isAdmin: Boolean): String = if (isAdmin) "coach" else "athlete"
