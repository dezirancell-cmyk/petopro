package ir.petropro.app

import ir.petropro.app.core.Captcha
import ir.petropro.app.core.PhoneFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** فرمت‌دهیِ شماره‌موبایل و کپچا، دقیقاً مثل وب (formatUsernamePhone و _regNewCaptcha در app.js). */
class PhoneFormatTest {

    @Test fun formatsFullNumber() {
        assertEquals("0912  345 6789", PhoneFormat.format("09123456789"))
    }

    @Test fun formatsPartialNumber() {
        assertEquals("0912", PhoneFormat.format("0912"))
        assertEquals("0912  3", PhoneFormat.format("09123"))
        assertEquals("0912  345", PhoneFormat.format("0912345"))
        assertEquals("0912  345 6", PhoneFormat.format("09123456"))
    }

    @Test fun stripsNonDigitsAndLimitsTo11() {
        assertEquals("0912  345 6789", PhoneFormat.format("0912-345-6789 extra"))
        assertEquals("0912  345 6789", PhoneFormat.format("091234567890123"))
        assertEquals("", PhoneFormat.format("abc"))
    }

    @Test fun convertsPersianDigits() {
        assertEquals("0912  345 6789", PhoneFormat.format("۰۹۱۲۳۴۵۶۷۸۹"))
    }

    @Test fun validatesMobile() {
        assertTrue(PhoneFormat.isValidMobile("09123456789"))
        assertTrue(PhoneFormat.isValidMobile("0912  345 6789"))
        assertFalse(PhoneFormat.isValidMobile("0912345678"))
        assertFalse(PhoneFormat.isValidMobile("08123456789"))
        assertFalse(PhoneFormat.isValidMobile("9123456789"))
        assertFalse(PhoneFormat.isValidMobile(""))
    }

    @Test fun typingReportedNumberKeyByKeyKeepsOrder() {
        // رگرسیونِ گزارشِ ۱ دسامبر: تایپِ «09169832500» رقم‌به‌رقم (هر بار الحاق در انتها + فرمت)
        // باید دقیقاً «0916  983 2500» بدهد و digitsOnly آن همان شماره‌ی تایپ‌شده باشد؛
        // نه «0916  325 0089» که از درجِ رقم‌ها در جایِ اشتباهِ کرسر به‌وجود می‌آمد.
        val typed = "09169832500"
        var shown = ""
        for (ch in typed) shown = PhoneFormat.format(shown + ch)
        assertEquals("0916  983 2500", shown)
        assertEquals(typed, PhoneFormat.digitsOnly(shown))
        assertTrue(PhoneFormat.isValidMobile(shown))
    }

    @Test fun captchaIsSumOfTwoNumbers1To20() {
        val random = Random(42)
        repeat(20) {
            val c = Captcha.new(random)
            assertTrue(c.a in 1..20)
            assertTrue(c.b in 1..20)
            assertEquals(c.a + c.b, c.answer)
            assertEquals("${c.a} + ${c.b} = ?", c.question)
        }
    }
}
