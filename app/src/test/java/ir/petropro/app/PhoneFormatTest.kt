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
