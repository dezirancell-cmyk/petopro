package ir.petropro.app.core

/** تبدیل تاریخ میلادی به شمسی (الگوریتم استاندارد jdf)؛ وب هم تاریخ را شمسی نمایش می‌دهد. */
object Jalali {
    private val GDM = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

    fun fromGregorian(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 + gd + GDM[gm - 1]
        var jy = -1595 + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + days / 31
            jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30
            jd = 1 + (days - 186) % 30
        }
        return Triple(jy, jm, jd)
    }

    /** «۱۴۰۵/۰۹/۰۴» با ارقام لاتین؛ نمایش فارسی با Formatters.fa */
    fun format(gy: Int, gm: Int, gd: Int): String {
        val (y, m, d) = fromGregorian(gy, gm, gd)
        return String.format(java.util.Locale.US, "%04d/%02d/%02d", y, m, d)
    }
}
