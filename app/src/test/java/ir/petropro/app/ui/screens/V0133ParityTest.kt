package ir.petropro.app.ui.screens

import ir.petropro.app.core.DietGauges
import ir.petropro.app.core.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری 0.13.3 با وب — صفحه‌های غذایی (اسکرین‌شات‌های سری ۴: سازنده/پیشنهاد غذا + بانک غذا).
 * اعداد از اسکرین‌شات‌های وب زنده و macroBarHtml / drawMealItems / recalcDietItem وب گرفته شده‌اند.
 */
class V0133ParityTest {

    /** درصد حلقه‌های ماکرو عین macroBarHtml: گردِ (مقدار/هدف×۱۰۰) */
    @Test
    fun macroPctMatchesWeb() {
        assertEquals(104, DietGauges.macroPct(1252.0, 1200.0)) // کالری پیشنهاد: 1252 از 1200
        assertEquals(70, DietGauges.macroPct(74.0, 106.0)) // پروتئین: 74 از 106
        assertEquals(134, DietGauges.macroPct(159.0, 119.0)) // کربوهیدرات: 159 از 119
        assertEquals(124, DietGauges.macroPct(41.0, 33.0)) // چربی: 41 از 33
        assertEquals(0, DietGauges.macroPct(50.0, null))
        assertEquals(0, DietGauges.macroPct(50.0, 0.0))
    }

    /** زاویه‌ی پر شدن نیم‌حلقه: ۱۸۰ درجه کامل، با سقف ۱۰۰٪ */
    @Test
    fun gaugeSweepClampsAt100() {
        assertEquals(180f, DietGauges.gaugeSweepDeg(104), 0.001f)
        assertEquals(90f, DietGauges.gaugeSweepDeg(50), 0.001f)
        assertEquals(126f, DietGauges.gaugeSweepDeg(70), 0.001f)
        assertEquals(0f, DietGauges.gaugeSweepDeg(0), 0.001f)
        assertEquals(0f, DietGauges.gaugeSweepDeg(-5), 0.001f)
    }

    /** گرد کردن به ۱ رقم اعشار مثل Math.round(x*10)/10 وب */
    @Test
    fun round1MatchesWeb() {
        assertEquals(15.6, DietGauges.round1(15.55), 0.0001)
        assertEquals(6.1, DietGauges.round1(6.14), 0.0001)
        assertEquals(20.0, DietGauges.round1(20.0), 0.0001)
        assertEquals(0.5, DietGauges.round1(0.496), 0.0001)
    }

    /** ماکروی قلم غذا از روی per-100g و مقدار گرم — هلو ۱۵۵ گرم (اسکرین‌شات ۱) */
    @Test
    fun itemMacrosMatchScreenshot() {
        val m = DietGauges.itemMacros(39.35, 0.9, 10.0, 0.32, 155.0)
        assertEquals(61.0, m[0], 0.0001) // چیپ kcal 61
        assertEquals(1.4, m[1], 0.0001) // چیپ پ 1.4
        assertEquals(15.5, m[2], 0.0001) // چیپ ک 15.5
        assertEquals(0.5, m[3], 0.0001) // چیپ چ 0.5
        // شیر سویا ۱۸۵ گرم (اسکرین‌شات ۲): kcal 100، پ 6.1، ک 11.1، چ 3.3
        val m2 = DietGauges.itemMacros(54.05, 3.3, 6.0, 1.78, 185.0)
        assertEquals(100.0, m2[0], 0.0001)
        assertEquals(6.1, m2[1], 0.0001)
        assertEquals(11.1, m2[2], 0.0001)
        assertEquals(3.3, m2[3], 0.0001)
    }

    /** مجموع کالری وعده = گردِ جمع مقادیر قلم‌ها (نه جمع چیپ‌های گرد شده): میان‌وعده ۲۳۷ */
    @Test
    fun mealKcalSumsRawItemValues() {
        assertEquals(237, DietGauges.mealKcal(listOf(60.6, 176.5)))
        assertEquals(360, DietGauges.mealKcal(listOf(119.4, 121.5, 119.5)))
    }

    /** تعداد واحد و مقدار گرم در سازنده (dietItemUnitG و دکمه‌های ± تعداد) */
    @Test
    fun qtyAndAmountMathMatchesWeb() {
        assertEquals(100.0, DietGauges.unitG(null), 0.0001)
        assertEquals(100.0, DietGauges.unitG(0.0), 0.0001)
        assertEquals(1.55, DietGauges.qtyFor(155.0, 100.0), 0.0001)
        assertEquals(1.0, DietGauges.qtyFor(185.0, 185.0), 0.0001)
        assertEquals(255.0, DietGauges.amountForQty(2.55, 100.0), 0.0001)
        assertEquals(185.0, DietGauges.amountForQty(1.0, 185.0), 0.0001)
    }

    /** ورودیِ مقدار گرم در اسکرین‌شات‌های زنده ارقام فارسی نشان می‌دهد */
    @Test
    fun amountInputShowsPersianDigits() {
        assertEquals("۱۵۵", Formatters.fa(Formatters.weight(155.0)))
        assertEquals("۲۰", Formatters.fa(Formatters.weight(20.0)))
        assertEquals("۴۸۰", Formatters.fa(Formatters.weight(480.0)))
        assertEquals("۱۸۵", Formatters.fa(Formatters.weight(185.0)))
    }
}
