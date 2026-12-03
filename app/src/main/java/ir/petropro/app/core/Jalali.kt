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

    /** تبدیل تاریخ شمسی به میلادی (معکوس fromGregorian؛ همان الگوریتم jdf که وب استفاده می‌کند). */
    fun toGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jy2 = jy + 1595
        var days = -355668 + 365 * jy2 + (jy2 / 33) * 8 + ((jy2 % 33) + 3) / 4 + jd +
            if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days--
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
        val gdm = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > gdm[gm]) {
            gd -= gdm[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    /**
     * حداکثر روزهای ماه شمسی (jalaliMonthLengthMain وب: ۱–۶ → ۳۱، ۷–۱۱ → ۳۰،
     * اسفند همیشه ۲۹ تا در سال‌های غیرکبیسه هم مقدار نامعتبر انتخاب نشود).
     */
    fun monthLength(jm: Int): Int = if (jm <= 6) 31 else if (jm <= 11) 30 else 29
}
