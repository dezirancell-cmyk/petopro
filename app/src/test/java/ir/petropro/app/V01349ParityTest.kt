package ir.petropro.app

import ir.petropro.app.core.BUILDER_ADD_BUTTON_FONT_SP
import ir.petropro.app.core.BUILDER_ADD_BUTTON_PADDING_H_DP
import ir.petropro.app.core.BUILDER_ADD_BUTTON_PADDING_V_DP
import ir.petropro.app.core.BUILDER_DAY_BLOCK_GAP_DP
import ir.petropro.app.core.BUILDER_DAY_BLOCK_PADDING_H_DP
import ir.petropro.app.core.BUILDER_DAY_BLOCK_PADDING_V_DP
import ir.petropro.app.core.BUILDER_DAY_BLOCK_RADIUS_DP
import ir.petropro.app.core.BUILDER_DAY_NAME_FONT_SP
import ir.petropro.app.core.BUILDER_DAY_NAME_HEIGHT_DP
import ir.petropro.app.core.BUILDER_FIELD_LABEL_FONT_SP
import ir.petropro.app.core.BUILDER_REST_LABEL_FONT_SP
import ir.petropro.app.core.BUILDER_REST_STEPPER_WIDTH_DP
import ir.petropro.app.core.BUILDER_TITLE_FIELD_FONT_SP
import ir.petropro.app.core.BUILDER_TITLE_FIELD_HEIGHT_DP
import ir.petropro.app.core.MORE_CONTENT_SIDE_DP
import ir.petropro.app.core.MORE_CONTENT_TOP_DP
import ir.petropro.app.core.MORE_GRID_GAP_DP
import ir.petropro.app.core.MORE_HEADER_FONT_SP
import ir.petropro.app.core.MORE_HEADER_GAP_DP
import ir.petropro.app.core.MORE_HEADER_ICON_DP
import ir.petropro.app.core.MORE_TILE_BORDER_DP
import ir.petropro.app.core.MORE_TILE_GAP_DP
import ir.petropro.app.core.MORE_TILE_ICON_DP
import ir.petropro.app.core.MORE_TILE_LABEL_FONT_SP
import ir.petropro.app.core.MORE_TILE_LABEL_LINE_HEIGHT_FACTOR
import ir.petropro.app.core.MORE_TILE_PADDING_BOTTOM_DP
import ir.petropro.app.core.MORE_TILE_PADDING_SIDE_DP
import ir.petropro.app.core.MORE_TILE_PADDING_TOP_DP
import ir.petropro.app.core.builderDeleteIconDp
import ir.petropro.app.core.builderDeleteSizeDp
import ir.petropro.app.core.builderStepperBtnIconDp
import ir.petropro.app.core.builderStepperBtnPadVDp
import ir.petropro.app.core.builderStepperBtnWidthDp
import ir.petropro.app.core.builderStepperHeightDp
import ir.petropro.app.core.builderStepperRadiusDp
import ir.petropro.app.core.builderStepperValueFontSp
import ir.petropro.app.core.builderThumbFallbackIconDp
import ir.petropro.app.core.builderTitleEnFontSp
import ir.petropro.app.core.builderTitleFontSp
import ir.petropro.app.core.builderTitleRowGapDp
import ir.petropro.app.core.builderTitleRowInsetDp
import ir.petropro.app.core.builderWarmupIconDp
import ir.petropro.app.core.builderWarmupNudgeDp
import ir.petropro.app.core.builderWarmupSizeDp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۴۹ — فونت و سایز فیلدهای دو صفحه‌ی «بیشتر» و ویرایش برنامه، عین وب:
 * - «بیشتر»: کاشی‌های .dash-quicklinks (css.css:533) با برچسبِ تک‌خطِ ‎11.5px‏؛
 * - کارت سازنده: عنوان/نام انگلیسیِ تک‌خط با «…» (.ex-title در css.css:1445)،
 *   استپرهای .item-req-number (css.css:1451) با زوم ۰٫۹، نوار استراحت بدون زوم،
 *   بلوک روز .day-block (css.css:1416) و فیلدهای مودال (.modal-box input).
 * همه‌ی اندازه‌ها از روی CSS وب‌اند؛ ارجاعِ هر ثابت در BuilderLayout.kt و
 * DashboardMosaic.kt آمده است.
 */
class V01349ParityTest {

    @Test
    fun moreTilesMatchWeb() {
        // کاشی وب (.dash-quicklink-btn): فونت 11.5px با وزن ۷۰۰ و line-height 1.3،
        // آیکون ۲۵px، gap ۸px، padding ‏16px 6px 13px‏، حاشیه‌ی ۱٫۵px.
        assertEquals(11.5f, MORE_TILE_LABEL_FONT_SP, 0.01f)
        assertEquals(1.3f, MORE_TILE_LABEL_LINE_HEIGHT_FACTOR, 0.01f)
        assertEquals(25, MORE_TILE_ICON_DP)
        assertEquals(8, MORE_TILE_GAP_DP)
        assertEquals(16, MORE_TILE_PADDING_TOP_DP)
        assertEquals(6, MORE_TILE_PADDING_SIDE_DP)
        assertEquals(13, MORE_TILE_PADDING_BOTTOM_DP)
        assertEquals(1.5f, MORE_TILE_BORDER_DP, 0.01f)
        // گرید وب (.dash-quicklinks): gap ‏10px‏؛ سربرگ h2.section-title ‏17px‏ با
        // فاصله‌ی ۱۶px تا گرید (.toolbar)؛ حاشیه‌ی محتوا ‏22px 6px‏ (.content).
        assertEquals(10, MORE_GRID_GAP_DP)
        assertEquals(17f, MORE_HEADER_FONT_SP, 0.01f)
        assertEquals(17, MORE_HEADER_ICON_DP)
        assertEquals(16, MORE_HEADER_GAP_DP)
        assertEquals(6, MORE_CONTENT_SIDE_DP)
        assertEquals(22, MORE_CONTENT_TOP_DP)
        // با این اندازه‌ها، فضای برچسب در کاشی ‎~۹۷dp‎ است و «پیشرفت ورزشکاران»
        // در یک خط جا می‌شود — همان‌طور که در وب است.
    }

    @Test
    fun builderTitleMatchesWeb() {
        // عنوان وب (.ex-title: ‏14px‏) و نام انگلیسی (.ex-title-en: ‏11px‏) با زوم ۰٫۹؛
        // تورفتگی ردیف عنوان ‏44px‏ و gap آن ‏8px‏ — هر دو با زوم ۰٫۹.
        assertEquals(12.6f, builderTitleFontSp(), 0.01f)
        assertEquals(9.9f, builderTitleEnFontSp(), 0.01f)
        assertEquals(40, builderTitleRowInsetDp())
        assertEquals(7, builderTitleRowGapDp())
    }

    @Test
    fun builderStepperMatchesWebZoom() {
        // استپر وب (.item-req-number): ورودی ‏16px‏ با وزن ۶۰۰، دکمه‌های ± ‏24px‏ با
        // آیکون ‏14.5px‏، گوشه‌ی ‏8px‏، ارتفاع ‏37px‏ — همه با زوم ۰٫۹ کارت.
        assertEquals(14.4f, builderStepperValueFontSp(0.9f), 0.01f)
        assertEquals(22, builderStepperBtnWidthDp(0.9f))
        assertEquals(13, builderStepperBtnIconDp(0.9f))
        assertEquals(7, builderStepperRadiusDp(0.9f))
        assertEquals(33, builderStepperHeightDp(0.9f))
        assertEquals(10, builderStepperBtnPadVDp(0.9f))
    }

    @Test
    fun builderRestStepperHasNoZoom() {
        // نوار استراحت روز بیرونِ .pex-card-wrap است و زوم ندارد: همان کلاس با
        // پیکسل‌های خام (‏16px‏، دکمه‌ی ‏24px‏، آیکون ‏14.5px‏، ارتفاع ‏37px‏) و
        // عرضِ ثابتِ ‏110px‏ (.day-rest-row .item-req-number در css.css:1423).
        assertEquals(16f, builderStepperValueFontSp(1f), 0.01f)
        assertEquals(24, builderStepperBtnWidthDp(1f))
        assertEquals(15, builderStepperBtnIconDp(1f))
        assertEquals(8, builderStepperRadiusDp(1f))
        assertEquals(37, builderStepperHeightDp(1f))
        assertEquals(11, builderStepperBtnPadVDp(1f))
        assertEquals(11.5f, BUILDER_REST_LABEL_FONT_SP, 0.01f)
        assertEquals(110, BUILDER_REST_STEPPER_WIDTH_DP)
    }

    @Test
    fun builderCardChromeMatchesWeb() {
        // دکمه‌ی گرم‌کردن وب (.item-warmup-toggle: ‏28px‏، آیکون ‏15px‏) با زوم ۰٫۹؛
        // دکمه‌ی حذف دایره‌ای (.item-del: ‏34px‏، آیکون ‏15px‏) با زوم ۰٫۹؛
        // آیکون جایگزین تصویر (.item-thumb .ti: ‏42px‏) با زوم ۰٫۹، وسطِ تصویر.
        assertEquals(25, builderWarmupSizeDp())
        assertEquals(14, builderWarmupIconDp())
        assertEquals(4.5f, builderWarmupNudgeDp(), 0.01f)
        assertEquals(31, builderDeleteSizeDp())
        assertEquals(14, builderDeleteIconDp())
        assertEquals(38, builderThumbFallbackIconDp())
    }

    @Test
    fun builderDayBlockAndFieldsMatchWeb() {
        // بلوک روز وب (.day-block): گوشه‌ی ‏9px‏، حاشیه‌ی داخلی ‏10px‏ عمودی و ‏4px‏
        // افقی، فاصله‌ی ردیف‌ها ‏10px‏.
        assertEquals(9, BUILDER_DAY_BLOCK_RADIUS_DP)
        assertEquals(10, BUILDER_DAY_BLOCK_PADDING_V_DP)
        assertEquals(4, BUILDER_DAY_BLOCK_PADDING_H_DP)
        assertEquals(10, BUILDER_DAY_BLOCK_GAP_DP)
        // فیلد نام روز (.day-head input): ‏14px‏ با وزن ۷۰۰، ارتفاع ‏42px‏؛
        // دکمه‌ی «افزودن حرکت» (.btn.btn-ghost.btn-sm): ‏12.5px‏ با ‏padding:6px 11px‏؛
        // فیلدهای مودال (.modal-box input/label): ورودی ‏14px‏ با ارتفاع ‏42px‏ و
        // برچسب بالای فیلد ‏12.5px‏.
        assertEquals(14f, BUILDER_DAY_NAME_FONT_SP, 0.01f)
        assertEquals(42, BUILDER_DAY_NAME_HEIGHT_DP)
        assertEquals(12.5f, BUILDER_ADD_BUTTON_FONT_SP, 0.01f)
        assertEquals(11, BUILDER_ADD_BUTTON_PADDING_H_DP)
        assertEquals(6, BUILDER_ADD_BUTTON_PADDING_V_DP)
        assertEquals(14f, BUILDER_TITLE_FIELD_FONT_SP, 0.01f)
        assertEquals(42, BUILDER_TITLE_FIELD_HEIGHT_DP)
        assertEquals(12.5f, BUILDER_FIELD_LABEL_FONT_SP, 0.01f)
    }
}
