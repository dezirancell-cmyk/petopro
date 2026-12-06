package ir.petropro.app.core

import kotlin.math.roundToInt

/**
 * چیدمان کارت آیتم سازنده‌ی وب — drawItems در app_js.js:7020 و baSuggest در
 * app_js.js:8589 (.day-items .pex-card در css.css:1486):
 *
 *   <div class="pex-top">            (display:flex، gap 10px)
 *     <span class="item-thumb …">     (عرض ۱۲۶px، نسبت ۱۱۲/۱۳۴)
 *     <div class="item-main">         (flex:1؛ عنوان + نام انگلیسی + .item-fields)
 *       <div class="item-title-row">…</div>
 *       <span class="ex-title-en">…</span>
 *       <div class="item-fields">     (grid دو ستونه، gap 6px: ست/تکرار، وزنه/تایم‌ست)
 *
 * پس تصویر و شبکه‌ی استپرها کنار هم‌اند (تصویر راست، فیلدها چپِ آن)، نه استپرها
 * زیر تصویر. کارتِ سازنده داخل .pex-card-wrap است و zoom:.9 وب (css.css:1736)
 * روی همه‌ی اندازه‌های پیکسلی‌اش اعمال می‌شود — همان قرارداد PexImage در
 * ExerciseCards.kt (۱۱۲×۱۳۴ وب ← ۱۰۱×۱۲۱ dp).
 */

/** عرض تصویر حرکت در کارت سازنده‌ی وب (.pex-card .item-thumb در css.css:1424). */
const val BUILDER_THUMB_WIDTH_PX: Int = 126

/** نسبت تصویر وب (aspect-ratio:112/134 در css.css:1424). */
const val BUILDER_THUMB_ASPECT_W: Int = 112
const val BUILDER_THUMB_ASPECT_H: Int = 134

/** زوم وب روی کارت (.pex-card-wrap در css.css:1736). */
const val BUILDER_WEB_ZOOM: Float = 0.9f

/** عرض تصویر در اندروید: ۱۲۶ × ۰٫۹ = ۱۱۳٫۴ ← ۱۱۳dp. */
fun builderThumbWidthDp(): Int = (BUILDER_THUMB_WIDTH_PX * BUILDER_WEB_ZOOM).roundToInt()

/** ارتفاع تصویر از روی عرض و نسبت وب (۱۱۲/۱۳۴): ۱۱۳dp ← ۱۳۵dp. */
fun builderThumbHeightDp(widthDp: Int): Int =
    (widthDp * BUILDER_THUMB_ASPECT_H.toDouble() / BUILDER_THUMB_ASPECT_W).roundToInt()

/** فاصله‌ی تصویر تا ستون اصلی (.day-items .pex-top، gap 10px در css.css:1487). */
fun builderTopGapDp(): Int = (10 * BUILDER_WEB_ZOOM).roundToInt()

/** فاصله‌ی عمودی داخل ستون اصلی (.day-items .item-main، gap 8px در css.css:1488). */
fun builderMainGapDp(): Int = (8 * BUILDER_WEB_ZOOM).roundToInt()

/** فاصله‌ی استپرها در شبکه‌ی .item-fields (gap 6px در css.css:1447). */
fun builderFieldsGapDp(): Int = (6 * BUILDER_WEB_ZOOM).roundToInt()

/** نشان ویرایش روی تصویر (.item-thumb-edit-badge: ۲۸×۲۶px در css.css:1436). */
fun builderThumbBadgeWidthDp(): Int = (28 * BUILDER_WEB_ZOOM).roundToInt()
fun builderThumbBadgeHeightDp(): Int = (26 * BUILDER_WEB_ZOOM).roundToInt()

/**
 * ترتیب فیلدهای شبکه‌ی .item-fields وب (app_js.js:7053 و app_js.js:8617):
 * ست، تکرار، وزنه، تایم‌ست. گرید در صفحه‌ی RTL وب ستون اول را راست می‌گذارد،
 * پس ردیف اول «ست راست، تکرار چپ» و ردیف دوم «وزنه راست، تایم‌ست چپ» است —
 * در Row راست‌به‌چپِ Compose هم فرزند اول راست است، پس همین ترتیب می‌آید.
 */
fun builderFieldOrder(): List<String> = listOf("sets", "reps", "weight_kg", "set_time_seconds")

/**
 * اندازه‌های متنی کارت سازنده‌ی وب (نسخه‌ی ۰٫۱۳٫۴۹ — اسکرین‌شات‌های ۶ دسامبر: عنوان
 * و نام انگلیسی در اندروید دو خطه می‌شدند، در حالی که وب تک‌خط با «…» است).
 *
 * - عنوان حرکت (.ex-title در css.css:1445): ‏14px‏، وزن ۷۰۰، ‏white-space:nowrap‏ با
 *   ‏text-overflow:ellipsis‏ — با زوم ۰٫۹ می‌شود ‏12.6sp‏.
 * - نام انگلیسی (.ex-title-en در css.css:1446): ‏11px‏، وزن ۴۰۰، رنگ text-dim،
 *   تک‌خط با «…» — با زوم ۰٫۹ می‌شود ‏9.9sp‏.
 * - ردیف عنوان (.item-title-row در css.css:1491): ‏padding-left:44px‏ (‏39.6dp‏ با زوم)
 *   فقط برای ردیف عنوان است تا زیر دکمه‌ی حذفِ گوشه نرود؛ شبکه‌ی استپرها تا لبه‌ی
 *   کارت می‌رسد. در ۰٫۱۳٫۴۸ این تورفتگی روی کل ردیفِ کارت بود و فیلدها ‎36dp‎ باریک‌تر
 *   از وب می‌شدند. gap ردیف عنوان ‏8px‏ (‏7.2dp‏) است.
 */
fun builderTitleFontSp(): Float = 14f * BUILDER_WEB_ZOOM
fun builderTitleEnFontSp(): Float = 11f * BUILDER_WEB_ZOOM
fun builderTitleRowInsetDp(): Int = (44 * BUILDER_WEB_ZOOM).roundToInt()
fun builderTitleRowGapDp(): Int = (8 * BUILDER_WEB_ZOOM).roundToInt()

/**
 * اندازه‌های استپر وب (.item-req-number در css.css:1451): ورودی ‏16px‏ با وزن ۶۰۰،
 * دکمه‌های ± با عرض ‏24px‏ و آیکون ‏14.5px‏ (ti-minus/ti-plus)، گوشه‌ی ‏8px‏،
 * حاشیه‌ی ‏1px‏؛ ارتفاعِ کلِ فیلد ‏37px‏ است (‏16px‏ با line-height طبیعیِ Vazirmatn
 * ‏1.5625×‏ + ‏padding 5px‏ بالا/پایین + ‏border 1px‏).
 * مقیاس = زومِ بافتِ کارت: داخل .pex-card-wrap ‏0.9‏ است؛ نوار استراحتِ روز بیرونِ
 * کارت است و زوم ندارد (‏1.0‏) — همان کلاس، با همان پیکسل‌های خام.
 */
fun builderStepperValueFontSp(scale: Float = BUILDER_WEB_ZOOM): Float = 16f * scale
fun builderStepperBtnWidthDp(scale: Float = BUILDER_WEB_ZOOM): Int = (24 * scale).roundToInt()
fun builderStepperBtnIconDp(scale: Float = BUILDER_WEB_ZOOM): Int = (14.5f * scale).roundToInt()
fun builderStepperRadiusDp(scale: Float = BUILDER_WEB_ZOOM): Int = (8 * scale).roundToInt()
fun builderStepperHeightDp(scale: Float = BUILDER_WEB_ZOOM): Int = (37 * scale).roundToInt()
fun builderStepperBtnPadVDp(scale: Float = BUILDER_WEB_ZOOM): Int =
    ((builderStepperHeightDp(scale) - builderStepperBtnIconDp(scale)) / 2f).roundToInt()

/**
 * دکمه‌ی گرم‌کردن وب (.item-warmup-toggle در css.css:1472): ‏28px‏، آیکون ‏15px‏،
 * گوشه‌ی ‏8px‏ — با زوم ۰٫۹؛ وب آن را ‏5px‏ به چپ می‌کشد (‏left:5px‏ در css.css:1491).
 */
fun builderWarmupSizeDp(): Int = (28 * BUILDER_WEB_ZOOM).roundToInt()
fun builderWarmupIconDp(): Int = (15 * BUILDER_WEB_ZOOM).roundToInt()
fun builderWarmupRadiusDp(): Int = (8 * BUILDER_WEB_ZOOM).roundToInt()
fun builderWarmupNudgeDp(): Float = 5f * BUILDER_WEB_ZOOM

/** دکمه‌ی حذف دایره‌ای وب (.day-items .pex-card-wrap > .item-del در css.css:1499): ‏34px‏، آیکون ‏15px‏ — با زوم ۰٫۹. */
fun builderDeleteSizeDp(): Int = (34 * BUILDER_WEB_ZOOM).roundToInt()
fun builderDeleteIconDp(): Int = (15 * BUILDER_WEB_ZOOM).roundToInt()

/** آیکون جایگزین تصویر وب (.item-thumb .ti در css.css:1429): ‏42px‏، وسطِ تصویر — با زوم ۰٫۹. */
fun builderThumbFallbackIconDp(): Int = (42 * BUILDER_WEB_ZOOM).roundToInt()

/**
 * نوار استراحت روز وب (.day-rest-row در css.css:1422، بیرونِ .pex-card-wrap — بدون زوم):
 * برچسب ‏11.5px‏ با آیکون ساعتِ هم‌اندازه، استپر با عرضِ ثابت ‏110px‏.
 */
const val BUILDER_REST_LABEL_FONT_SP: Float = 11.5f
const val BUILDER_REST_ICON_DP: Int = 12
const val BUILDER_REST_STEPPER_WIDTH_DP: Int = 110

/**
 * بلوک روز وب (.day-block در css.css:1416): پس‌زمینه‌ی panel-2، گوشه‌ی ‏9px‏،
 * حاشیه‌ی داخلی ‏10px‏ عمودی و ‏4px‏ افقی؛ فاصله‌ی ردیف‌ها (سربرگ روز، نوار استراحت،
 * کارت‌ها) ‏10px‏ است.
 */
const val BUILDER_DAY_BLOCK_RADIUS_DP: Int = 9
const val BUILDER_DAY_BLOCK_PADDING_V_DP: Int = 10
const val BUILDER_DAY_BLOCK_PADDING_H_DP: Int = 4
const val BUILDER_DAY_BLOCK_GAP_DP: Int = 10

/**
 * فیلد نام روز وب (.day-head input در مودال سازنده، css.css:1417 + ‎.modal-box input
 * در css.css:954): ‏14px‏ با وزن ۷۰۰، ‏padding:9px 12px‏ → ارتفاع ‏42px‏.
 * دکمه‌ی «افزودن حرکت» وب (.btn.btn-ghost.btn-sm در css.css:85): ‏12.5px‏، ‏padding:6px 11px‏.
 * فیلدهای عنوان/یادداشت مودال وب (.modal-box label/input): برچسب بالای فیلد ‏12.5px‏،
 * ورودی ‏14px‏ با همان ‏padding‏ → ارتفاع ‏42px‏.
 */
const val BUILDER_DAY_NAME_FONT_SP: Float = 14f
const val BUILDER_DAY_NAME_HEIGHT_DP: Int = 42
const val BUILDER_ADD_BUTTON_FONT_SP: Float = 12.5f
const val BUILDER_ADD_BUTTON_PADDING_H_DP: Int = 11
const val BUILDER_ADD_BUTTON_PADDING_V_DP: Int = 6
const val BUILDER_TITLE_FIELD_FONT_SP: Float = 14f
const val BUILDER_TITLE_FIELD_HEIGHT_DP: Int = 42
const val BUILDER_FIELD_LABEL_FONT_SP: Float = 12.5f
