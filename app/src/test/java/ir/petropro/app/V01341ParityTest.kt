package ir.petropro.app

import ir.petropro.app.core.REQ_DEFAULT_AGE
import ir.petropro.app.core.REQ_DEFAULT_HEIGHT
import ir.petropro.app.core.REQ_DEFAULT_HIP
import ir.petropro.app.core.REQ_DEFAULT_NECK
import ir.petropro.app.core.REQ_DEFAULT_WAIST
import ir.petropro.app.core.REQ_DEFAULT_WEIGHT
import ir.petropro.app.core.reqStepperNext
import ir.petropro.app.ui.components.BA_BT_CARD_WIDTH
import ir.petropro.app.ui.components.BA_BT_IMAGE_HEIGHT
import ir.petropro.app.ui.components.BA_PX_IMAGE_HEIGHT
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۱ — فرم آنالیز بدن («برنامه من» → «آنالیز بدن»، که در وب همان
 * فرم درخواست با preset «bodyanalysis» است): فیلدهای عددی قدم‌زننده‌ی −/+ وب
 * (.req-number) هستند و کارت‌های اسلایدر تصویری اندازه‌ی وب در موبایل را دارند.
 */
class V01341ParityTest {

    @Test
    fun baFormStepperRangesMatchWeb() {
        // حدود قدم‌زننده‌های فرم وب: سن ۸–۱۰۰، قد ۱۰۰–۲۵۰، وزن ۳۰–۳۰۰،
        // دور کمر ۰–۲۰۰، دور گردن ۰–۸۰، دور باسن ۰–۲۰۰ (قدم همه ۱).
        assertEquals(8.0, reqStepperNext(8.0, -1, 1.0, 8.0, 100.0), 0.0)
        assertEquals(100.0, reqStepperNext(100.0, 1, 1.0, 8.0, 100.0), 0.0)
        assertEquals(100.0, reqStepperNext(100.0, -1, 1.0, 100.0, 250.0), 0.0)
        assertEquals(250.0, reqStepperNext(250.0, 1, 1.0, 100.0, 250.0), 0.0)
        assertEquals(30.0, reqStepperNext(30.0, -1, 1.0, 30.0, 300.0), 0.0)
        assertEquals(300.0, reqStepperNext(300.0, 1, 1.0, 30.0, 300.0), 0.0)
        assertEquals(0.0, reqStepperNext(0.0, -1, 1.0, 0.0, 200.0), 0.0)
        assertEquals(200.0, reqStepperNext(200.0, 1, 1.0, 0.0, 200.0), 0.0)
        assertEquals(0.0, reqStepperNext(0.0, -1, 1.0, 0.0, 80.0), 0.0)
        assertEquals(80.0, reqStepperNext(80.0, 1, 1.0, 0.0, 80.0), 0.0)
        assertEquals(200.0, reqStepperNext(200.0, 1, 1.0, 0.0, 200.0), 0.0)
        // مقادیر پیش‌فرضِ فرمِ تازه (بدون آنالیز قبلی) همان پیش‌فرض‌های وب‌اند.
        assertEquals(25, REQ_DEFAULT_AGE)
        assertEquals(170.0, REQ_DEFAULT_HEIGHT, 0.0)
        assertEquals(65.0, REQ_DEFAULT_WEIGHT, 0.0)
        assertEquals(80.0, REQ_DEFAULT_WAIST, 0.0)
        assertEquals(38.0, REQ_DEFAULT_NECK, 0.0)
        assertEquals(95.0, REQ_DEFAULT_HIP, 0.0)
    }

    @Test
    fun baCardImageHeightsMatchWeb() {
        // css.css:712 — .ba-bt-card در موبایل: عرض 130px، تصویر 185px؛
        // css.css:635 — .ba-bt-card.px-card در موبایل: عرض 130px، تصویر 205px.
        assertEquals(130f, BA_BT_CARD_WIDTH.value)
        assertEquals(185f, BA_BT_IMAGE_HEIGHT.value)
        assertEquals(205f, BA_PX_IMAGE_HEIGHT.value)
    }
}
