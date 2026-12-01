package ir.petropro.app.core

/**
 * فرمت‌دهیِ شماره‌موبایل، دقیقاً مثل وب (formatUsernamePhone در app.js):
 * فقط رقم، حداکثر ۱۱ رقم؛ «0912  345 6789» — دو فاصله بعد از رقمِ چهارم و یک فاصله بعد از رقمِ هفتم.
 * در اندروید، ارقامِ فارسی/عربیِ تایپ‌شده هم به لاتین تبدیل می‌شوند (وب آن‌ها را حذف می‌کرد؛
 * تبدیل‌کردن رفتارِ ورودیِ لاتین را عوض نمی‌کند و تایپ با کیبورد فارسی را ممکن می‌کند).
 */
object PhoneFormat {
    private val faDigits = mapOf(
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
    )

    /** فقط ارقامِ لاتین، حداکثر ۱۱ رقم. */
    fun digitsOnly(raw: String): String =
        raw.map { faDigits[it] ?: it }.filter { it in '0'..'9' }.take(11).joinToString("")

    /** «0912  345 6789»؛ ورودیِ خالی/ناقص هم به همان شکلِ ناقص برمی‌گردد. */
    fun format(raw: String): String {
        val d = digitsOnly(raw)
        return when {
            d.length > 7 -> d.substring(0, 4) + "  " + d.substring(4, 7) + " " + d.substring(7)
            d.length > 4 -> d.substring(0, 4) + "  " + d.substring(4)
            else -> d
        }
    }

    /** نام‌کاربریِ ثبت‌نام/ورود باید شماره‌موبایلِ معتبرِ ایران باشد (۰۹ + ۹ رقم). */
    fun isValidMobile(raw: String): Boolean = digitsOnly(raw).matches(Regex("^09\\d{9}$"))
}
