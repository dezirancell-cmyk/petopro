package ir.petropro.app.core

import kotlin.random.Random

/**
 * کپچای ریاضیِ ساده‌ی فرمِ ثبت‌نام وب: جمعِ دو عددِ تصادفیِ ۱ تا ۲۰، با دکمه‌ی رفرش.
 * جواب فقط در همین آبجکت نگه داشته می‌شود (نه در UI) و پیش از ارسال به سرور بررسی می‌شود.
 */
data class Captcha(val a: Int, val b: Int) {
    val answer: Int get() = a + b
    val question: String get() = "$a + $b = ?"

    companion object {
        fun new(random: Random = Random.Default): Captcha =
            Captcha(1 + random.nextInt(20), 1 + random.nextInt(20))
    }
}
